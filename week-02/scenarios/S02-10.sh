#!/usr/bin/env bash
# Scenario ID      : S02-10
# Title            : Context propagation and cancellation - lost request id, deadline cancels a query, a disconnect does not
# Business impact  : Three production surprises in one scenario. (1) A request id (or user, or trace id) stored in a thread-local silently
#                    disappears when work moves to another thread, so the logs of that work cannot be correlated. (2) Without a
#                    deadline a slow query keeps its connection long after the caller lost interest; a deadline that reaches the database
#                    cancels it. (3) A client that disconnects does NOT cancel the server-side query: the work, and the connection,
#                    continue until the statement ends.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1 minute.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-10   or   bash scenarios/S02-10.sh)
# Commands         : bash scripts/start.sh --lab
#                    curl http://127.0.0.1:20201/lab/context                                  (request id on three threads)
#                    curl 'http://127.0.0.1:20201/lab/slow?ms=3000&deadlineMs=300'            (deadline: 504 deadline_exceeded)
#                    bash scripts/db.sh activity                                               (is a pg_sleep session still running?)
#                    curl --max-time 1 'http://127.0.0.1:20201/lab/slow?ms=3000'               (client gives up after 1 s, no deadline)
#                    bash scripts/db.sh activity                                               (the query may still be running)
# Configuration key to change : the X-Deadline-Ms header / deadlineMs parameter, spring.jdbc.template.query-timeout (2 s default),
#                    RequestContext.wrap for executor hand-offs; /lab/slow?ms= is capped at 5000.
# Predicted outcome (PREDICTED, not measured): /lab/context shows the request id on the request thread, NOT on the naively spawned thread,
#                    and again on the thread that used RequestContext.wrap. The deadline call returns 504 deadline_exceeded after
#                    about 0.3 s (far below 3 s) and no pg_sleep session remains. After the 1-second client disconnect the server-side
#                    query is PREDICTED to still be active shortly after (no cancellation on disconnect); it ends by itself within
#                    seconds. The "still active" observation is a soft check (timing); the other checks are assertions.
# Diagnostic hypotheses: (1) thread-local lost on a thread hand-off (naive executor); (2) missing deadline or statement timeout;
#                    (3) disconnect not propagated to the database. Evidence: the three request ids, the 504 and its elapsed time,
#                    db.sh activity (state active, query text contains pg_sleep) before and after.
# Fix              : propagate context explicitly (wrap executors, or ScopedValue on newer Java), pass a deadline down to every blocking
#                    call and to the statement timeout, treat client disconnects as best-effort only and keep statement timeouts.
# Rollback         : restart without --lab (the lab endpoints disappear).
# Cleanup          : the scenario stops the app (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: use the platform's context propagation (Micrometer context-propagation, OpenTelemetry), set statement_timeout and
#                    lock_timeout on the database role as a backstop, and test cancellation explicitly.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-10)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S02-10 context propagation and cancellation (lab endpoints) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  bash scripts/start.sh --lab || { echo "start.sh failed"; exit 1; }
  refresh_urls

  echo
  echo "-- part A: request id across threads (GET /lab/context) --"
  http_call "$BASE_URL/lab/context"
  CTX_CODE="$HTTP_CODE"; CTX="$HTTP_BODY"
  echo "HTTP $CTX_CODE $CTX"
  # LabController returns {"requestThread","naivePlatform","wrappedPlatform","naiveVirtual","wrappedVirtual"}; the value is the
  # request id seen on that kind of thread, or "none" when the ThreadLocal did not reach it.
  REQ_ID="$(json_val "$CTX" requestThread)"
  NAIVE_ID="$(json_val "$CTX" naivePlatform)"
  WRAPPED_ID="$(json_val "$CTX" wrappedPlatform)"
  NAIVE_VT_ID="$(json_val "$CTX" naiveVirtual)"
  WRAPPED_VT_ID="$(json_val "$CTX" wrappedVirtual)"
  echo "extracted: request_thread_id=${REQ_ID:-<none>} naive_platform_id=${NAIVE_ID:-<none>} wrapped_platform_id=${WRAPPED_ID:-<none>} naive_virtual_id=${NAIVE_VT_ID:-<none>} wrapped_virtual_id=${WRAPPED_VT_ID:-<none>}"

  echo
  echo "-- part B: deadline cancels the query (GET /lab/slow?ms=3000&deadlineMs=300) --"
  http_call "$BASE_URL/lab/slow?ms=3000&deadlineMs=300"
  DL_CODE="$HTTP_CODE"; DL_BODY="$HTTP_BODY"; DL_TIME="$HTTP_TIME"
  echo "HTTP $DL_CODE in ${DL_TIME}s $DL_BODY"
  if wait_no_pg_sleep 8; then
    DL_SLEEPERS="0"
  else
    DL_SLEEPERS="${SLEEPERS:-unknown}"
  fi
  echo "pg_sleep sessions after the deadline call: $DL_SLEEPERS"

  echo
  echo "-- part C: the client disconnects after 1 s (curl --max-time 1, no deadline) --"
  DISCONNECT_RC=0
  curl -sS --max-time 1 -o /dev/null "$BASE_URL/lab/slow?ms=3000" 2>/dev/null || DISCONNECT_RC=$?
  echo "curl exit status after the disconnect: $DISCONNECT_RC (28 = timed out, as intended)"
  AFTER="$(bash scripts/db.sh activity 2>/dev/null || true)"
  SURVIVORS="$(kv "$AFTER" pg_sleep_sessions)"
  echo "$AFTER" | sed -n '/pg_sleep_sessions=/p;/app_connections=/p'
  echo "pg_sleep sessions shortly after the disconnect: ${SURVIVORS:-unknown}"
  survived="false"
  if is_uint "${SURVIVORS:-}" && [ "$SURVIVORS" -ge 1 ]; then survived="true"; fi
  echo "server_side_query_survived_disconnect=$survived (PREDICTED true: a disconnect does not cancel the statement)"
  if [ "$survived" != "true" ]; then
    echo "NOTE: no pg_sleep session was visible right after the disconnect (timing, or the server cancelled it). Re-run; record it as measured."
  fi
  if wait_no_pg_sleep 12; then
    FINAL_SLEEPERS="0"
  else
    FINAL_SLEEPERS="${SLEEPERS:-unknown}"
  fi
  echo "pg_sleep sessions after waiting for the statement to end: $FINAL_SLEEPERS"
  http_call "$BASE_URL/products/$SKU"
  AFTER_CODE="$HTTP_CODE"
  echo "service still answers: GET /products/$SKU -> HTTP $AFTER_CODE"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "GET /lab/context answers 200" "200" "$CTX_CODE"
  assert_ne "the request id was extracted from /lab/context" "none-extracted" "${REQ_ID:-none-extracted}"
  assert_ne "the request thread has a real request id (not none)" "none" "${REQ_ID:-none}"
  assert_eq "the naive platform executor thread does NOT see the request id" "none" "${NAIVE_ID:-extraction-failed}"
  assert_eq "the platform thread that used RequestContext.wrapSupplier sees the SAME request id" "$REQ_ID" "${WRAPPED_ID:-extraction-failed}"
  assert_eq "the naive virtual thread does NOT see the request id" "none" "${NAIVE_VT_ID:-extraction-failed}"
  assert_eq "the virtual thread that used RequestContext.wrapSupplier sees the SAME request id" "$REQ_ID" "${WRAPPED_VT_ID:-extraction-failed}"
  assert_eq "the deadline call is 504" "504" "$DL_CODE"
  assert_eq "the deadline call error code" "deadline_exceeded" "$(json_val "$DL_BODY" error)"
  assert_float_le "the deadline call returned long before the 3000 ms statement could finish (seconds)" "$DL_TIME" "2.5"
  assert_eq "after the deadline no pg_sleep session remains (the query was cancelled)" "0" "$DL_SLEEPERS"
  assert_eq "the disconnecting client really gave up (curl exit status 28)" "28" "$DISCONNECT_RC"
  assert_eq "the abandoned statement ends by itself (no pg_sleep session left)" "0" "$FINAL_SLEEPERS"
  assert_eq "the service still answers after the abandoned request" "200" "$AFTER_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
