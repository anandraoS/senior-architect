#!/usr/bin/env bash
# Scenario ID      : S04-05
# Title            : A delayed courier triggers a bounded timeout; the unbounded baseline hangs
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The ETA comes from a separate courier-planning service. When that service slows down (here: 3 seconds per call) a service
#                    without a timeout budget keeps every caller waiting, holds a thread per caller and eventually stops answering even the
#                    cheap tracking requests. With a deadline budget the slow dependency is cut off in about the time the caller agreed to
#                    wait (504 deadline_exceeded) and everything else keeps working. This is the smallest model of a retry storm / cascading failure.
# Prerequisites    : Java 21, Maven (first build), curl, ports 20401 (or 20404), 20405 free. The scenario RESTARTS the application itself, twice
#                    (bash scripts/start.sh --lab --courier-delay-ms 3000, then the same with --unbounded-courier) and restores the default
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-05   or   bash scenarios/S04-05.sh)
# Commands         : restart_runtime --lab --courier-delay-ms 3000 ;
#                    PART A (bounded, the default): GET /api/v1/parcels/PP-000050/eta with 'X-Deadline-Ms: 500' in the background and, in the same
#                    period, GET /api/v1/parcels/PP-000050/tracking ; HTTP_TIME_MS of both (curl's time_total in whole milliseconds)
#                    PART B (BASELINE, FLAWED ON PURPOSE): restart_runtime --lab --unbounded-courier --courier-delay-ms 3000 ; the same ETA request
#                    twice; GET /courier/stats of the simulator.
#                    Isolated baseline command (run it alone to see the flaw):
#                      bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
#                      curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
#                      (then restore with: bash scripts/start.sh --lab)
# Configuration key to change : the request header X-Deadline-Ms (1..5000, default 1000), parcelpath.deadline.default-ms / max-ms / reserve-ms,
#                    parcelpath.courier.connect-timeout-ms; the flaw is parcelpath.lab.unbounded-courier=true (start.sh --unbounded-courier, lab only).
# Assertions       : 12 fixed assertions: part A: ETA answers 504, error code deadline_exceeded, ETA under 1500 ms, tracking 200, tracking under 500 ms,
#                    lab courier.timeouts >= 1 (6); part B (the flawed baseline): ETA answers 200, etaMinutes 35, ETA at least 2500 ms, second ETA
#                    answers 200, simulator requests >= 2, runtime.unboundedCourier is true (6). A failed restart aborts the scenario with status 1.
# Predicted outcome (PREDICTED, not measured): part A: the courier call gets max(1, 500 - 50) = 450 ms, the answer is 504 deadline_exceeded after about
#                    500 ms (PREDICTED within budget + 150 ms; asserted at 1500 ms to leave slack on a busy laptop); tracking answers 200 in a few
#                    milliseconds although the ETA request is still in flight. Part B: the deadline header is ignored, the request returns 200 only
#                    after the courier answered, about 3000 ms (asserted at least 2500 ms), with etaMinutes 35 for PP-000050 (15 + (50 * 7) % 165).
# Diagnostic hypotheses: a 504 that takes about 3 s means the budget is not applied to the courier call (the baseline code path is active, check
#                    /lab/config unboundedCourier); a 502 means the courier is down or the base URL is wrong; a slow tracking answer during part A
#                    means handler threads are exhausted (not expected with 200 Tomcat threads and one request); part B returning 504 means the
#                    unbounded flag did not reach the runtime.
# Fix              : give every outbound call a timeout derived from the caller's remaining budget (request deadline minus a reserve), propagate the
#                    remaining budget in a header, map the timeout to 504 and the connection failure to 502, never use an unbounded wait.
# Rollback         : bash scripts/start.sh --lab  (the default runtime); bash scripts/courier.sh delay 0 resets the simulator delay while running.
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes (two application starts; the timed requests themselves take about 0.5 s and 6 s).
# Production adaptation: budget = client deadline - reserve, propagated across hops (gRPC does this natively); add a circuit breaker and a bulkhead
#                    around the dependency, shed load when the budget is already spent, and alert on the timeout rate, not on the average latency.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
OUT="$(result_file S04-05)"
status=0
# Timing uses HTTP_TIME_MS of http_call (curl's time_total in whole milliseconds): no GNU date, no date +%s%N (macOS date has no nanoseconds).
# A failed request has the code 000 and the time 0, but every timing assertion below is paired with an assertion on the status code.
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-05 delayed courier: bounded timeout versus the unbounded baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  mkdir -p .run/results

  echo
  echo "-- PART A: bounded runtime (default behaviour), courier delay 3000 ms --"
  RESTARTED=1
  restart_runtime --lab --courier-delay-ms 3000 || { echo "restart_runtime --lab --courier-delay-ms 3000 failed"; exit 1; }
  refresh_urls
  echo "runtime mode: $RUNTIME_MODE   base: $BASE_URL"
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }
  ETA_FILE=".run/results/s0405-$$-eta.txt"
  : > "$ETA_FILE"
  # the ETA request runs in the background; the three lines of the file are HTTP code, body, curl time
  ( http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta" -H 'X-Deadline-Ms: 500'; printf '%s\n%s\n%s\n' "$HTTP_CODE" "$HTTP_BODY" "$HTTP_TIME_MS" > "$ETA_FILE" ) &
  ETA_PID=$!
  BG_PIDS="$BG_PIDS $ETA_PID"
  # tracking while the ETA request is still waiting for the slow courier (it started a few milliseconds ago)
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/tracking"
  TR_CODE="$HTTP_CODE"; TR_MS="$HTTP_TIME_MS"
  wait "$ETA_PID" || true
  A_CODE="$(sed -n '1p' "$ETA_FILE")"
  A_BODY="$(sed -n '2p' "$ETA_FILE")"
  A_MS="$(sed -n '3p' "$ETA_FILE")"
  A_TIMEOUTS="$(lab_stat courier.timeouts || true)"
  echo "bounded ETA (X-Deadline-Ms: 500): HTTP $A_CODE $A_BODY in ${A_MS:-?} ms"
  echo "tracking during the same period: HTTP $TR_CODE in ${TR_MS:-?} ms"
  echo "lab courier.timeouts: ${A_TIMEOUTS:-?}"

  echo
  echo "-- PART B: BASELINE (FLAWED ON PURPOSE): --unbounded-courier ignores the deadline and waits for the courier --"
  restart_runtime --lab --unbounded-courier --courier-delay-ms 3000 || { echo "restart_runtime --lab --unbounded-courier failed"; exit 1; }
  refresh_urls
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta" -H 'X-Deadline-Ms: 500'
  B_CODE="$HTTP_CODE"; B_BODY="$HTTP_BODY"; B_MS="$HTTP_TIME_MS"
  echo "BASELINE (FLAWED) ETA (X-Deadline-Ms: 500 is ignored): HTTP $B_CODE $B_BODY in ${B_MS:-?} ms"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000051/eta" -H 'X-Deadline-Ms: 500'
  B2_CODE="$HTTP_CODE"; B2_MS="$HTTP_TIME_MS"
  echo "BASELINE (FLAWED) second ETA (PP-000051): HTTP $B2_CODE in ${B2_MS:-?} ms"
  COURIER_REQ="$(courier_stat requests || true)"
  echo "courier simulator requests: ${COURIER_REQ:-?}"
  RUNTIME_B="$(lab_stat runtime.unboundedCourier || true)"
  echo "runtime.unboundedCourier: ${RUNTIME_B:-?}"

  echo
  echo "== Assertions =="
  assert_eq "bounded: ETA with a 500 ms budget answers 504" "504" "$A_CODE"
  assert_eq "bounded: error code" "deadline_exceeded" "$(json_val "$A_BODY" error)"
  assert_lt "bounded: the 504 arrives in under 1500 ms" "1500" "$A_MS"
  assert_eq "bounded: tracking answers 200 while the ETA is waiting" "200" "$TR_CODE"
  assert_lt "bounded: tracking answers in under 500 ms" "500" "$TR_MS"
  assert_ge "bounded: lab courier.timeouts counted the timeout" "1" "$A_TIMEOUTS"
  assert_eq "baseline (flawed): the ETA request waits for the courier and answers 200" "200" "$B_CODE"
  assert_eq "baseline (flawed): etaMinutes of PP-000050" "35" "$(json_num "$B_BODY" etaMinutes)"
  assert_ge "baseline (flawed): the answer needs at least 2500 ms (the deadline was ignored)" "2500" "$B_MS"
  assert_eq "baseline (flawed): the second ETA also answers 200" "200" "$B2_CODE"
  assert_ge "baseline (flawed): the courier simulator received at least 2 requests" "2" "$COURIER_REQ"
  assert_eq "baseline runtime: unboundedCourier is true in /lab/stats" "true" "$RUNTIME_B"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
