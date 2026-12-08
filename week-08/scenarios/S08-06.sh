#!/usr/bin/env bash
# Scenario ID      : S08-06
# Title            : The projector tolerates duplicate and out-of-order delivery: a gap is held, a replay is ignored, the read model still equals the replay
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : A projector fed by a broker, a retry or an operator can see an event twice, or see version 3 before version 2. The read model
#                    must still end up equal to a replay of the stream. The rule is per member and per version: an event whose version is not above
#                    the last projected version is a DUPLICATE (ignored, counted); an event that skips ahead is HELD in memory (counted) and applied
#                    automatically as soon as its predecessors have been applied; the next expected version is applied. The scenario pauses the
#                    automatic worker, writes three events and delivers them through POST /lab/projection/inject in a hostile order: EV-000003
#                    (held), EV-000001 (applied), EV-000002 (applied, and the held EV-000003 drains), EV-000001 again (duplicate). Injected events do
#                    not move the checkpoint, so the scenario never steps or resumes afterwards (a later step would re-read and ignore them).
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself (always --lab, automatic projection) and stops it in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-06   or   bash scenarios/S08-06.sh)
# Commands         : start_app eventsourced ; lab_reset ; POST /lab/projection/pause ; earn c-0001 100 ; earn c-0002 50 ; redeem c-0003 30 ;
#                    GET /lab/events?member=M1 ; GET /lab/projection/status ; POST /lab/projection/inject?eventId=EV-000003, EV-000001, EV-000002,
#                    EV-000001, EV-000099 and EV-1 ; GET balance ; GET history ; GET wallet ; GET /lab/reconcile
# Assertions       : 31 fixed assertions.
#                    Setup (5): pause answers paused true (1); the three commands answer 201,201,201 (1); /lab/events holds 3 events (1) with the
#                    ids EV-000001,EV-000002,EV-000003 (1); status lagEvents 3 (1). Inject EV-000003 first (5): outcome HELD_OUT_OF_ORDER (1);
#                    status heldNow 1 (1) and outOfOrderHeld 1 (1); /balance asOfVersion 0 (1) and stale true (1). Inject EV-000001 (3): outcome
#                    APPLIED (1); /balance asOfVersion 1 (1) and balance 100 (1). Inject EV-000002 (5): outcome APPLIED (1); the held event drained:
#                    /balance asOfVersion 3 (1), balance 120 (1), stale false (1) and status heldNow 0 (1). Inject EV-000001 again (3): outcome
#                    DUPLICATE_IGNORED (1); status duplicatesIgnored 1 (1) and outOfOrderHeld 1 (1). Read model against replay (4): history
#                    balanceAfter values 100,150,120 (1) and versions 1,2,3 (1); /wallet (strong) balance equals /balance balance (1) and /wallet
#                    version equals /balance asOfVersion (1). Reconcile (3): consistent true (1), the member row has "ok":true (1) and
#                    "lagging":false (1). Errors (3): inject of the unknown EV-000099 answers 404 (1) with error event_not_found (1); inject of the
#                    malformed id EV-1 answers 400 (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the four deliveries answer HELD_OUT_OF_ORDER, APPLIED, APPLIED, DUPLICATE_IGNORED; the counters read
#                    duplicatesIgnored 1, outOfOrderHeld 1, heldNow 0; the read model shows balance 120 at version 3 with the history 100, 150, 120 and
#                    reconcile reports the wallet consistent.
# Diagnostic hypotheses: APPLIED for EV-000003 as the first delivery means the version gap is not detected (balance would be wrong); heldNow 1 after
#                    EV-000002 means the held event is not drained; a 500 on the duplicate means the read model's primary key (member, version) was
#                    hit instead of the version check; a wrong balanceAfter for version 3 means the drained event was computed from the wrong base.
# Fix              : decide by version (<= last is a duplicate, == last + 1 is applied, above is held), compute balanceAfter from the projected
#                    wallet row, drain held events of the member after every applied event, all under the one projector lock.
# Rollback         : n/a (the lab reset restores an empty ledger, clears held events and counters).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-06 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-06 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-06)"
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

  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }
  # field_of <APP> <METHOD> <PATH> <FIELD>: one request, then one field of the answer.
  field_of() {
    api "$1" "$2" "$3"
    json_val "$HTTP_BODY" "$4"
  }

  A=eventsourced
  echo "== S08-06 duplicate and out-of-order delivery at the projector =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start, pause the worker, write three events --"
  begin_app "$A"
  lab_reset "$A"
  assert_eq "$A: pause answers paused true" "true" "$(field_of "$A" POST /lab/projection/pause paused)"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  earn "$A" M1 c-0002 50
  C2="$HTTP_CODE"
  redeem "$A" M1 c-0003 30
  C3="$HTTP_CODE"
  echo "write answers: $C1 $C2 $C3 (last body: $HTTP_BODY)"
  assert_eq "$A: the three commands answer 201" "201,201,201" "$C1,$C2,$C3"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  assert_eq "$A: three events are stored" "3" "$(count_of "$EV" '"eventId":"EV-[0-9]{6}"')"
  assert_eq "$A: the event ids are positions 1 to 3" "EV-000001,EV-000002,EV-000003" "$(all_vals "$EV" eventId)"
  assert_eq "$A: status lagEvents is 3 (paused, nothing projected)" "3" "$(field_of "$A" GET /lab/projection/status lagEvents)"

  echo
  echo "-- step 2: inject EV-000003 first (a gap) --"
  assert_eq "$A: EV-000003 first is held" "HELD_OUT_OF_ORDER" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000003" outcome)"
  api "$A" GET /lab/projection/status
  echo "status: $HTTP_BODY"
  assert_eq "$A: status heldNow" "1" "$(json_val "$HTTP_BODY" heldNow)"
  assert_eq "$A: status outOfOrderHeld" "1" "$(json_val "$HTTP_BODY" outOfOrderHeld)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance asOfVersion is still 0 (a held event is not applied)" "0" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: /balance is stale" "true" "$(json_val "$HTTP_BODY" stale)"

  echo
  echo "-- step 3: inject EV-000001 --"
  assert_eq "$A: EV-000001 is applied" "APPLIED" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000001" outcome)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance asOfVersion after EV-000001" "1" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: /balance balance after EV-000001" "100" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 4: inject EV-000002 (the held EV-000003 drains) --"
  assert_eq "$A: EV-000002 is applied" "APPLIED" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000002" outcome)"
  api "$A" GET /api/v1/members/M1/balance
  BAL="$HTTP_BODY"
  echo "balance: $BAL"
  assert_eq "$A: /balance asOfVersion after the drain" "3" "$(json_val "$BAL" asOfVersion)"
  assert_eq "$A: /balance balance after the drain" "120" "$(json_val "$BAL" balance)"
  assert_eq "$A: /balance is not stale after the drain" "false" "$(json_val "$BAL" stale)"
  assert_eq "$A: status heldNow is 0 after the drain" "0" "$(field_of "$A" GET /lab/projection/status heldNow)"

  echo
  echo "-- step 5: inject EV-000001 again (a duplicate) --"
  assert_eq "$A: the second EV-000001 is ignored" "DUPLICATE_IGNORED" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000001" outcome)"
  api "$A" GET /lab/projection/status
  echo "status: $HTTP_BODY"
  assert_eq "$A: status duplicatesIgnored" "1" "$(json_val "$HTTP_BODY" duplicatesIgnored)"
  assert_eq "$A: status outOfOrderHeld" "1" "$(json_val "$HTTP_BODY" outOfOrderHeld)"

  echo
  echo "-- step 6: the read model equals the replay --"
  api "$A" GET /api/v1/members/M1/history
  echo "history: $HTTP_BODY"
  assert_eq "$A: history balanceAfter values" "100,150,120" "$(all_vals "$HTTP_BODY" balanceAfter)"
  assert_eq "$A: history versions are contiguous, no duplicate row" "1,2,3" "$(all_vals "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/wallet
  W="$HTTP_BODY"
  api "$A" GET /api/v1/members/M1/balance
  BAL="$HTTP_BODY"
  echo "wallet: $W ; balance: $BAL"
  assert_eq "$A: /wallet balance equals the read model balance" "$(json_val "$W" balance)" "$(json_val "$BAL" balance)"
  assert_eq "$A: /wallet version equals the read model asOfVersion" "$(json_val "$W" version)" "$(json_val "$BAL" asOfVersion)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile: $REC"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is ok" "$REC" '"ok":true'
  assert_contains "$A: the member row is not lagging" "$REC" '"lagging":false'

  echo
  echo "-- step 7: inject refusals --"
  api "$A" POST "/lab/projection/inject?eventId=EV-000099"
  echo "unknown event: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: inject of an unknown event answers 404" "404" "$HTTP_CODE"
  assert_eq "$A: inject of an unknown event error code" "event_not_found" "$(json_val "$HTTP_BODY" error)"
  api "$A" POST "/lab/projection/inject?eventId=EV-1"
  echo "malformed id: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: inject of a malformed event id answers 400" "400" "$HTTP_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
