#!/usr/bin/env bash
# Scenario ID      : S08-07
# Title            : A corrupted read model is found by reconciliation and healed by a rebuild; the CRUD baseline can detect drift but cannot say which side is right
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : In an event-sourced system the events are the truth and every other table is derived. If the read model is damaged (a bug, a
#                    bad deployment, a hand edit) there is a way back: GET /lab/reconcile compares each member's read model with a FULL replay of
#                    the stream and flags the difference; POST /lab/projection/rebuild clears the read model and the checkpoint and replays the
#                    whole event store; the history rows (derived from the same events) are never touched by the corruption. In the CRUD
#                    baseline the history is a mutable list next to a mutable balance: after a "fix it in the database" edit of one history row
#                    (POST /lab/edit-transaction) GET /lab/consistency reports the drift (balance differs from the signed sum of the rows), but
#                    nothing records which of the two is right, and there is no rebuild: any repair is a guess.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-07   or   bash scenarios/S08-07.sh)
# Commands         : start_app eventsourced ; start_app crud ; eventsourced: lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; earn c-0003 20 ;
#                    await_projection M1 3 ; GET /lab/reconcile ; GET history ; POST /lab/projection/corrupt?member=M1&balance=999 ; GET balance ;
#                    GET /lab/reconcile ; GET history ; POST /lab/projection/rebuild ; GET /lab/reconcile ; GET balance ; GET history ; GET
#                    /lab/projection/status ; POST /lab/projection/corrupt?member=M9&balance=1 ; crud: lab_reset ; earn c-0001 100 ; redeem
#                    c-0002 30 ; GET /lab/consistency ; POST /lab/edit-transaction?member=M1&version=1&points=500 ; GET history ; GET wallet ;
#                    GET /lab/consistency ; POST /lab/projection/rebuild
# Assertions       : 31 fixed assertions = 21 (event-sourced) + 10 (CRUD).
#                    Event-sourced (21): the three commands answer 201,201,201 (1); the read model catches up to version 3 (1); reconcile before:
#                    consistent true (1), the member row has "ok":true (1) and "problems":[] (1); history balanceAfter values 100,70,90 (1);
#                    corrupt answers balance 999 (1); /balance now shows 999 (1); reconcile after the corruption: consistent false (1), "ok":false
#                    (1), replayBalance 90 (1), projectionBalance 999 (1), the problems list is not empty (1); the history is unchanged by the
#                    corruption (1); rebuild answers replayed 3 (1) and members 1 (1); reconcile after the rebuild: consistent true (1); /balance
#                    shows 90 again (1); the history is unchanged by the rebuild (1); status rebuilds 1 (1); corrupt of the unknown member M9
#                    answers 404 (1).
#                    CRUD (10): the two commands answer 201,201 (1); /lab/consistency before: consistent true (1) and "violations":[] (1);
#                    edit-transaction answers points 500 (1); the history now lists the points 500,30 (1) while the wallet balance is still 70
#                    (1); /lab/consistency now says consistent false (1), lists at least one violation (1) that names M1 (1); POST
#                    /lab/projection/rebuild answers 404 (1) (there is no rebuild: nothing can repair the drift).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): reconcile flags the corrupted balance (999 against a replay of 90) while the history stays intact; the
#                    rebuild replays 3 events for 1 member and reconcile is consistent again; the baseline reports the drift after the edit, the
#                    wallet keeps 70, the history shows 500, and there is no endpoint that could decide which is right.
# Diagnostic hypotheses: reconcile consistent after the corruption means the replay balance is taken from the read model or the comparison is only
#                    done when lagging; a history that changes after the corruption means the corrupt operation touched the history rows; a
#                    rebuild that replays 0 events means it read from the checkpoint instead of from position 0; a baseline consistency that stays
#                    true after the edit means the check compares the wrong sides.
# Fix              : compute replayBalance from the event stream alone, compare it only when the projection is at the head version, and make
#                    rebuild start from the beginning of the store under the projector lock.
# Rollback         : n/a (the lab reset restores an empty ledger; the rebuild heals the corruption).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-07 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-07 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-07)"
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

  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }

  echo "== S08-07 rebuild and reconciliation (event-sourced) against drift without a way back (CRUD) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  echo
  echo "-- step 2: eventsourced, a healthy stream --"
  A=eventsourced
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  C2="$HTTP_CODE"
  earn "$A" M1 c-0003 20
  C3="$HTTP_CODE"
  echo "write answers: $C1 $C2 $C3 (last body: $HTTP_BODY)"
  assert_eq "$A: the three commands answer 201" "201,201,201" "$C1,$C2,$C3"
  if await_projection "$A" M1 3; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 3 (bounded wait)" "caught up" "$P"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (healthy): $REC"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is ok" "$REC" '"ok":true'
  assert_contains "$A: the member row has no problem" "$REC" '"problems":\[\]'
  api "$A" GET /api/v1/members/M1/history
  H0="$HTTP_BODY"
  echo "history: $H0"
  assert_eq "$A: history balanceAfter values" "100,70,90" "$(all_vals "$H0" balanceAfter)"

  echo
  echo "-- step 3: eventsourced, corrupt the read model, reconcile finds it --"
  api "$A" POST "/lab/projection/corrupt?member=M1&balance=999"
  echo "corrupt: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: corrupt answers the new balance" "999" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance now shows the corrupted value" "999" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (corrupted): $REC"
  assert_eq "$A: reconcile says NOT consistent" "false" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is not ok" "$REC" '"ok":false'
  assert_eq "$A: replayBalance is the truth from the events" "90" "$(json_val "$REC" replayBalance)"
  assert_eq "$A: projectionBalance is the corrupted value" "999" "$(json_val "$REC" projectionBalance)"
  assert_not_contains "$A: the problems list is not empty" "$REC" '"problems":\[\]'
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history is unchanged by the corruption" "$(all_vals "$H0" balanceAfter)" "$(all_vals "$HTTP_BODY" balanceAfter)"

  echo
  echo "-- step 4: eventsourced, rebuild heals --"
  api "$A" POST /lab/projection/rebuild
  echo "rebuild: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: rebuild replayed every event" "3" "$(json_val "$HTTP_BODY" replayed)"
  assert_eq "$A: rebuild covered one member" "1" "$(json_val "$HTTP_BODY" members)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (rebuilt): $REC"
  assert_eq "$A: reconcile says consistent after the rebuild" "true" "$(json_val "$REC" consistent)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance is 90 again" "90" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history is unchanged by the rebuild" "$(all_vals "$H0" balanceAfter)" "$(all_vals "$HTTP_BODY" balanceAfter)"
  api "$A" GET /lab/projection/status
  echo "status: $HTTP_BODY"
  assert_eq "$A: status counts one rebuild" "1" "$(json_val "$HTTP_BODY" rebuilds)"
  api "$A" POST "/lab/projection/corrupt?member=M9&balance=1"
  echo "corrupt of an unknown member: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: corrupt of a member without a wallet row answers 404" "404" "$HTTP_CODE"

  echo
  echo "-- step 5: crud, drift is detectable but not repairable --"
  A=crud
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  C2="$HTTP_CODE"
  assert_eq "$A: the two commands answer 201" "201,201" "$C1,$C2"
  api "$A" GET /lab/consistency
  K="$HTTP_BODY"
  echo "consistency (before the edit): $K"
  assert_eq "$A: consistency says consistent before the edit" "true" "$(json_val "$K" consistent)"
  assert_contains "$A: no violation before the edit" "$K" '"violations":\[\]'
  api "$A" POST "/lab/edit-transaction?member=M1&version=1&points=500"
  echo "edit-transaction: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: edit-transaction rewrote the points of row 1" "500" "$(json_val "$HTTP_BODY" points)"
  api "$A" GET /api/v1/members/M1/history
  echo "history: $HTTP_BODY"
  assert_eq "$A: the history now lists the edited points" "500,30" "$(all_vals "$HTTP_BODY" points)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: the balance was not touched by the edit" "70" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /lab/consistency
  K="$HTTP_BODY"
  echo "consistency (after the edit): $K"
  assert_eq "$A: consistency says NOT consistent after the edit" "false" "$(json_val "$K" consistent)"
  assert_not_contains "$A: at least one violation is listed" "$K" '"violations":\[\]'
  assert_contains "$A: the violation names the member" "$K" '"violations":\[.*M1'
  api "$A" POST /lab/projection/rebuild
  echo "rebuild on the baseline: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: there is no rebuild to repair the drift (404)" "404" "$HTTP_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
