#!/usr/bin/env bash
# Scenario ID      : S04-06
# Title            : Deadlines propagate and cancellation reaches the courier
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : When a caller gives up (its deadline passed, the user closed the app) the work done on its behalf is waste: a slow courier call
#                    that nobody waits for still holds a connection and a thread, and under load that waste becomes an outage. gRPC carries the
#                    caller's deadline and cancellation to the server, which can stop the downstream call. A plain REST handler on a blocking
#                    thread does not notice that the client left and keeps waiting. This scenario shows both behaviours side by side.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Runtime mvc-platform or mvc-virtual (gRPC exists only in tracking-mvc), Java 21 (grpc-call and abort lab tools), curl.
#                    Otherwise the scenario prints how to start it and exits with status 2. The scenario sets the courier delay to 3000 ms and
#                    sets it back to 0 at the end (also on failure or Ctrl-C).
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-06   or   bash scenarios/S04-06.sh)
# Commands         : courier_set_delay 3000 ; lab_stats_reset ; courier_stats_reset ;
#                    grpc_call --method GetEta --parcel PP-000050 --deadline-ms 300            -> grpc_status DEADLINE_EXCEEDED
#                    grpc_call --method GetEta --parcel PP-000050 --cancel-after-ms 200        -> grpc_status CANCELLED
#                    bounded poll (10 x 0.5 s) until lab courier.cancelled >= 1 and courier aborted >= 1 ;
#                    REST client abort on MVC (the FLAWED baseline, known defect 7): courier_stats_reset ; lab_stats_reset ;
#                    run_lab abort --base $BASE_URL --requests 3 --abort-after-ms 300 --deadline-ms 5000 ; poll until the courier finished all
#                    three calls ; courier aborted and lab courier.cancelled stay 0 ; courier_set_delay 0.
#                    Isolated baseline command: bash scripts/courier.sh delay 3000 ; java lab tool 'abort' as above ; bash scripts/courier.sh stats
#                    (the REST deadline is set to 5000 ms on purpose: with the default 1000 ms the handler would time out and close the courier
#                    exchange itself, and the courier would count an abort that has nothing to do with the client leaving).
# Configuration key to change : the gRPC client deadline (--deadline-ms), the courier delay (courier.sh delay N, start.sh --courier-delay-ms),
#                    parcelpath.deadline.* ; the cancellation listener lives in GrpcServerLifecycle / ParcelTrackingGrpcService.
# Assertions       : 7 fixed assertions: gRPC deadline gives DEADLINE_EXCEEDED (1); gRPC cancel gives CANCELLED (1); lab courier.cancelled >= 1 (1);
#                    courier aborted >= 1 (1); REST abort: client side aborted = 3 (1), courier aborted = 0 (1, 'documents a limitation'),
#                    lab courier.cancelled = 0 (1, 'documents a limitation').
# Predicted outcome (PREDICTED, not measured): the 300 ms gRPC deadline ends with DEADLINE_EXCEEDED after about 300 ms and the 200 ms client cancel
#                    ends with CANCELLED; the server cancels the in-flight HttpClient call (CompletableFuture.cancel(true)), so lab courier.cancelled
#                    reaches at least 1, and the simulator sees an IOException when it finally writes its answer (about 3 s after the request
#                    arrived), so its aborted counter reaches at least 1 within the 5 s poll. For REST on MVC the three clients disconnect after 300 ms
#                    but the handler threads keep waiting for the courier (3 s), the courier writes its three answers successfully, so its aborted
#                    counter stays 0 and lab courier.cancelled stays 0: the client disconnect was not propagated (known defect 7, OPEN).
# Diagnostic hypotheses: courier.cancelled stays 0 after the gRPC cancel means the context listener is not registered or runs after the future
#                    completed; aborted stays 0 while cancelled >= 1 means the HttpClient cancel did not close the exchange (check C-09) or the
#                    simulator did not register the failed write (check C-11); REST aborted > 0 means the MVC handler now propagates disconnects
#                    (defect 7 fixed: update the assertions and the register of defects).
# Fix              : register a cancellation listener on the gRPC context and cancel the downstream future; for blocking REST handlers use async
#                    handlers with a disconnect callback, or keep the budget short so the waste is bounded; WebFlux cancels on disconnect natively.
# Rollback         : bash scripts/courier.sh delay 0 (the scenario does this itself at the end and in its trap).
# Cleanup          : the trap sets the courier delay back to 0 and kills background jobs; the application is not restarted.
# Expected runtime (ESTIMATE): about 20 to 40 seconds (courier calls of 3 s, two polls, a few JVM starts for the lab tools).
# Production adaptation: always propagate deadlines and cancellation across hops, cap the work a disconnected caller can still cause, and measure
#                    "work done for callers that were already gone" as a metric; a bounded server-side timeout is the safety net when the client
#                    protocol cannot signal cancellation.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-06 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_runtime mvc-platform mvc-virtual
OUT="$(result_file S04-06)"
status=0
{
  scenario_cleanup() {
    kill_background_jobs
    # subshell: courier_set_delay calls die (exit) when the simulator does not answer, which must not abort the trap
    ( courier_set_delay 0 ) >/dev/null 2>&1 || true
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-06 deadlines and cancellation reach the courier (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: courier delay 3000 ms, counters at zero --"
  # these three helpers call die (exit 1) with a clear message when the answer is not 200
  courier_set_delay 3000
  lab_stats_reset
  courier_stats_reset

  echo
  echo "-- step 2: gRPC GetEta with a 300 ms deadline, then with a client cancel after 200 ms --"
  G1="$(grpc_call --method GetEta --parcel PP-000050 --deadline-ms 300)" || true
  echo "$G1"
  G2="$(grpc_call --method GetEta --parcel PP-000050 --cancel-after-ms 200)" || true
  echo "$G2"

  echo
  echo "-- step 3: bounded poll (at most 10 x 0.5 s) for lab courier.cancelled >= 1 and courier aborted >= 1 --"
  i=0
  CANCELLED=""
  ABORTED=""
  while [ "$i" -lt 10 ]; do
    CANCELLED="$(lab_stat courier.cancelled || true)"
    ABORTED="$(courier_stat aborted || true)"
    if is_uint "$CANCELLED" && is_uint "$ABORTED" && [ "$CANCELLED" -ge 1 ] && [ "$ABORTED" -ge 1 ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  echo "after $i polls: lab courier.cancelled=${CANCELLED:-?} courier aborted=${ABORTED:-?}"

  echo
  echo "-- step 4: let every courier call of the gRPC part finish (inFlight 0), then reset the counters --"
  i=0
  while [ "$i" -lt 10 ]; do
    INFLIGHT="$(courier_stat inFlight || true)"
    if [ "$INFLIGHT" = "0" ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  echo "courier inFlight=${INFLIGHT:-?} after $i polls"
  courier_stats_reset || { echo "courier stats reset failed"; exit 1; }
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }

  echo
  echo "-- step 5: BASELINE (FLAWED, known defect 7): REST client aborts on MVC, 3 requests, abort after 300 ms, handler budget 5000 ms --"
  ABORT_OUT="$(run_lab abort --base "$BASE_URL" --requests 3 --abort-after-ms 300 --deadline-ms 5000)" || true
  echo "$ABORT_OUT"
  # The courier delay is 3 s, so the three courier answers are written about 3 s after the requests started. Poll (at most 12 x 0.5 s = 6 s)
  # until the courier has finished all three calls (completed + aborted >= 3) instead of sleeping a fixed time.
  i=0
  R_COMPLETED=""
  R_ABORTED=""
  while [ "$i" -lt 12 ]; do
    R_COMPLETED="$(courier_stat completed || true)"
    R_ABORTED="$(courier_stat aborted || true)"
    if is_uint "$R_COMPLETED" && is_uint "$R_ABORTED" && [ $((R_COMPLETED + R_ABORTED)) -ge 3 ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  R_CANCELLED="$(lab_stat courier.cancelled || true)"
  echo "after $i polls: courier completed=${R_COMPLETED:-?} aborted=${R_ABORTED:-?}   lab courier.cancelled=${R_CANCELLED:-?}"
  echo "PREDICTED (known defect 7): the MVC handlers wait for the courier although the clients are gone, so aborted stays 0 and cancelled stays 0."

  echo
  echo "-- restoring the courier delay (0 ms) --"
  ( courier_set_delay 0 ) || echo "could not reset the courier delay (the exit trap tries again)"

  echo
  echo "== Assertions =="
  assert_eq "gRPC GetEta with a 300 ms deadline" "DEADLINE_EXCEEDED" "$(kv "$G1" grpc_status)"
  assert_eq "gRPC GetEta cancelled by the client after 200 ms" "CANCELLED" "$(kv "$G2" grpc_status)"
  assert_ge "lab courier.cancelled counted the cancelled courier call" "1" "$CANCELLED"
  assert_ge "courier simulator saw an aborted exchange" "1" "$ABORTED"
  assert_eq "REST abort: the lab tool closed 3 sockets" "3" "$(kv "$ABORT_OUT" aborted)"
  assert_eq "documents a limitation (known defect 7): REST client abort on MVC leaves courier aborted at 0" "0" "$R_ABORTED"
  assert_eq "documents a limitation (known defect 7): REST client abort on MVC leaves lab courier.cancelled at 0" "0" "$R_CANCELLED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
