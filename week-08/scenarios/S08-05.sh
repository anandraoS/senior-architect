#!/usr/bin/env bash
# Scenario ID      : S08-05
# Title            : A delayed projection is visibly stale and then catches up (automatic worker paused, and manual mode driven by step)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : CQRS splits writing from reading: a command appends an event, a separate projector (pull based, with a checkpoint) builds the
#                    read model later. Between the two the read model is STALE by design. The contract makes that visible instead of hiding it:
#                    GET /wallet is strongly consistent (snapshot plus tail events, it already shows the new balance), while GET /balance comes
#                    from the read model and says so with asOfVersion, headVersion and stale. Part A pauses the automatic worker, writes, sees
#                    stale true and lagEvents above 0, resumes and waits (bounded) for the catch-up. Part B starts the app with --projection manual
#                    (no worker thread exists): nothing is projected until POST /lab/projection/step, which also works while paused.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself twice (always --lab; first the default automatic projection, then
#                    --projection manual) and stops it in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-05   or   bash scenarios/S08-05.sh)
# Commands         : start_app eventsourced ; lab_reset ; GET /lab/info ; POST /lab/projection/pause ; earn c-0001 100 ; GET wallet ; GET balance ;
#                    GET /lab/projection/status ; POST /lab/projection/resume ; await_projection M1 1 ; POST /lab/projection/step ; start_app
#                    eventsourced --projection manual ; lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; GET balance/wallet/status ; POST
#                    /lab/projection/step?max=1 and without max ; POST pause ; earn c-0003 10 ; step ; POST resume
# Assertions       : 43 fixed assertions = 17 (part A, automatic) + 26 (part B, manual).
#                    Part A (17): /lab/info projectionMode auto (1); pause answers paused true (1); the earn answers 201 (1); /wallet balance 100
#                    (1) and version 1 (1) (strong); /balance balance 0 (1), asOfVersion 0 (1), headVersion 1 (1), stale true (1) (the read model
#                    has not seen the event); /lab/projection/status lagEvents is at least 1 (1) and paused true (1); resume answers paused false
#                    (1); the read model catches up within the bounded wait (1); /balance balance 100 (1) and stale false (1); a projector step
#                    after the catch-up applies 0 events (1) (it takes the same lock as the worker, so the worker's pass is finished: no sleep);
#                    status lagEvents 0 (1).
#                    Part B (26): /lab/info projectionMode manual (1); earn answers 201 (1) and redeem answers 201 (1); /balance asOfVersion 0 (1)
#                    and stale true (1) although two events exist; /wallet balance 70 (1) and version 2 (1); status mode manual (1) and lagEvents 2
#                    (1); step?max=1 applies 1 (1), checkpoint 1 (1), headPosition 2 (1); /balance asOfVersion 1 (1), balance 100 (1), stale true
#                    (1); a step without max applies 1 (1); /balance balance 70 (1), asOfVersion 2 (1), stale false (1); status lagEvents 0 (1);
#                    a further step applies 0 (1); pause answers paused true (1); an earn while paused answers 201 (1); a step while paused applies
#                    1 (1); /balance balance 80 (1); resume answers paused false (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): while paused or in manual mode /balance shows the old balance with stale true and the wallet shows the
#                    new one; after resume or step the read model equals the wallet and lagEvents is 0.
# Diagnostic hypotheses: /balance already 100 while paused means pause does not stop the worker (or the worker applied the event before the pause
#                    flag was read); stale false with asOfVersion 0 means stale is computed from the wrong versions; a manual-mode app that projects
#                    by itself means a worker thread exists in manual mode; a step that applies 0 events right after a write means the step reads
#                    from the wrong checkpoint; lagEvents never reaching 0 means the checkpoint is not advanced after a delivery.
# Fix              : compute stale as asOfVersion < headVersion, advance the checkpoint to the last delivered position under the projector lock,
#                    start the worker only in auto mode, and let the lab step bypass the paused flag.
# Rollback         : n/a (the lab reset restores an empty ledger and clears the paused flag).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-05 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-05 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-05)"
status=0
{
  STARTED=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  A=eventsourced
  # field_of <APP> <METHOD> <PATH> <FIELD>: one request, then one field of the answer (the answer stays in HTTP_*).
  field_of() {
    api "$1" "$2" "$3"
    json_val "$HTTP_BODY" "$4"
  }

  echo "== S08-05 delayed projection: stale, then caught up =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- part A step 1: automatic projection, worker paused --"
  begin_app "$A"
  lab_reset "$A"
  assert_eq "$A: /lab/info projectionMode" "auto" "$(field_of "$A" GET /lab/info projectionMode)"
  assert_eq "$A: pause answers paused true" "true" "$(field_of "$A" POST /lab/projection/pause paused)"
  earn "$A" M1 c-0001 100
  echo "earn while paused: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the earn answers 201" "201" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet (strong): $HTTP_BODY"
  assert_eq "$A: /wallet already shows the new balance" "100" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /wallet version" "1" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance (read model): $B_BODY"
  assert_eq "$A: /balance still shows 0 (nothing projected)" "0" "$(json_val "$B_BODY" balance)"
  assert_eq "$A: /balance asOfVersion" "0" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance headVersion" "1" "$(json_val "$B_BODY" headVersion)"
  assert_eq "$A: /balance is stale" "true" "$(json_val "$B_BODY" stale)"
  api "$A" GET /lab/projection/status
  S_BODY="$HTTP_BODY"
  echo "status: $S_BODY"
  assert_ge "$A: status lagEvents is above 0" 1 "$(json_val "$S_BODY" lagEvents)"
  assert_eq "$A: status says paused" "true" "$(json_val "$S_BODY" paused)"

  echo
  echo "-- part A step 2: resume and catch up --"
  assert_eq "$A: resume answers paused false" "false" "$(field_of "$A" POST /lab/projection/resume paused)"
  if await_projection "$A" M1 1; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance after the catch-up: $HTTP_BODY"
  assert_eq "$A: /balance balance after the catch-up" "100" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /balance is not stale after the catch-up" "false" "$(json_val "$HTTP_BODY" stale)"
  # The step takes the projector lock, so a pass of the worker that is still running has finished when it answers.
  assert_eq "$A: a step after the catch-up applies nothing" "0" "$(field_of "$A" POST /lab/projection/step applied)"
  assert_eq "$A: status lagEvents is 0" "0" "$(field_of "$A" GET /lab/projection/status lagEvents)"

  echo
  echo "-- part B step 1: manual projection, nothing projects by itself --"
  begin_app "$A" --projection manual
  lab_reset "$A"
  assert_eq "$A: /lab/info projectionMode" "manual" "$(field_of "$A" GET /lab/info projectionMode)"
  earn "$A" M1 c-0001 100
  assert_eq "$A: the earn answers 201" "201" "$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  assert_eq "$A: the redeem answers 201" "201" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance (manual, before any step): $B_BODY"
  assert_eq "$A: /balance asOfVersion is 0 although two events exist" "0" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance is stale" "true" "$(json_val "$B_BODY" stale)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet (strong): $HTTP_BODY"
  assert_eq "$A: /wallet balance" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /wallet version" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /lab/projection/status
  S_BODY="$HTTP_BODY"
  echo "status: $S_BODY"
  assert_eq "$A: status mode" "manual" "$(json_val "$S_BODY" mode)"
  assert_eq "$A: status lagEvents" "2" "$(json_val "$S_BODY" lagEvents)"

  echo
  echo "-- part B step 2: step by step --"
  api "$A" POST "/lab/projection/step?max=1"
  T_BODY="$HTTP_BODY"
  echo "step max=1: $T_BODY"
  assert_eq "$A: step max=1 applies one event" "1" "$(json_val "$T_BODY" applied)"
  assert_eq "$A: step max=1 checkpoint" "1" "$(json_val "$T_BODY" checkpoint)"
  assert_eq "$A: step max=1 headPosition" "2" "$(json_val "$T_BODY" headPosition)"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance after one step: $B_BODY"
  assert_eq "$A: /balance asOfVersion after one step" "1" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance balance after one step" "100" "$(json_val "$B_BODY" balance)"
  assert_eq "$A: /balance is still stale after one step" "true" "$(json_val "$B_BODY" stale)"
  assert_eq "$A: a step without max applies the remaining event" "1" "$(field_of "$A" POST /lab/projection/step applied)"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance after the second step: $B_BODY"
  assert_eq "$A: /balance balance after the second step" "70" "$(json_val "$B_BODY" balance)"
  assert_eq "$A: /balance asOfVersion after the second step" "2" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance is not stale after the second step" "false" "$(json_val "$B_BODY" stale)"
  assert_eq "$A: status lagEvents is 0" "0" "$(field_of "$A" GET /lab/projection/status lagEvents)"
  assert_eq "$A: a further step applies nothing" "0" "$(field_of "$A" POST /lab/projection/step applied)"

  echo
  echo "-- part B step 3: a step is allowed while paused --"
  assert_eq "$A: pause answers paused true" "true" "$(field_of "$A" POST /lab/projection/pause paused)"
  earn "$A" M1 c-0003 10
  echo "earn while paused: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the earn while paused answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: a step while paused applies the new event" "1" "$(field_of "$A" POST /lab/projection/step applied)"
  assert_eq "$A: /balance balance after the step while paused" "80" "$(field_of "$A" GET /api/v1/members/M1/balance balance)"
  assert_eq "$A: resume answers paused false" "false" "$(field_of "$A" POST /lab/projection/resume paused)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
