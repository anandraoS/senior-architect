#!/usr/bin/env bash
# Scenario ID      : S08-09
# Title            : Schema evolution without losing history: legacy v1 events are upcast on read, the stored rows never change, even across a rebuild
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Events are immutable, but their shape changes over time. Schema v1 stored PointsEarned {"points":N} and PointsRedeemed
#                    {"amount":N}; schema v2 (current) stores {"points":N,"reason":"..."} for both. The app never rewrites old rows: it UPCASTS on
#                    read (v1 to v2: reason LEGACY, and for PointsRedeemed the field amount becomes points). The scenario writes two current events,
#                    then two legacy events through POST /lab/append-legacy (a lab-only way to produce rows an old version of the app would have
#                    written), and shows that the raw rows keep schemaVersion 1 and the old field names in /lab/events, while the wallet, the
#                    history (reason LEGACY), the time-travel read and a REBUILT projection all include the legacy events, and the stored rows
#                    are byte-for-byte unchanged by the rebuild. The invariants hold for history written through the lab too.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself (always --lab, in-memory storage, automatic projection) and stops it
#                    in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-09   or   bash scenarios/S08-09.sh)
# Commands         : start_app eventsourced ; lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; POST /lab/append-legacy?member=M1&type=PointsEarned&
#                    amount=50 ; ...type=PointsRedeemed&amount=25 ; refused legacy appends (amount 5000, amount 0, type Bogus) ; GET wallet ; GET
#                    /lab/events?member=M1 ; await_projection M1 4 ; GET history ; GET wallet?asOfVersion=3 ; POST /lab/projection/rebuild ; GET
#                    history ; GET wallet ; GET /lab/events?member=M1 ; GET /lab/reconcile
# Assertions       : 30 fixed assertions.
#                    Current events (1): the two commands answer 201,201 (1). Legacy earn (4): append-legacy answers 201 (1) with eventId EV-000003
#                    (1), version 3 (1) and schemaVersion 1 (1). Legacy redeem (3): 201 (1), version 4 (1), schemaVersion 1 (1). Refused legacy
#                    appends (4): amount 5000 (more than the balance 95) answers 422 (1) with error insufficient_points (1); amount 0 answers 422
#                    invalid_points (1); type Bogus answers 400 (1). Wallet (2): balance 95 (1) and version 4 (1). Raw events (5): 4 events are
#                    stored (1) (the refusals appended nothing); schemaVersion values 2,2,1,1 (1); the raw earned payload is {"points":50} (1);
#                    the raw redeemed payload is {"amount":25} (1); no stored payload was renamed to {"points":25 (1). Read model (4): the read
#                    model catches up to version 4 (1); history reason values UNSPECIFIED,UNSPECIFIED,LEGACY,LEGACY (1); history points 100,30,50,25
#                    (1); history balanceAfter 100,70,120,95 (1). Time travel (1): wallet?asOfVersion=3 balance 120 (1). Rebuild (6): rebuild
#                    answers replayed 4 (1) and members 1 (1); the history body after the rebuild equals the one before (1); the wallet body
#                    equals the one before (1); the /lab/events body after the rebuild equals the one before (1); reconcile says consistent (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the raw rows show schemaVersion 1 with points or amount, the read side shows reason LEGACY and points 50 and
#                    25 (the rename), the balance is 95 at version 4 and 120 at version 3, and a rebuild changes neither the rows nor the read side.
# Diagnostic hypotheses: a history without the legacy rows or a balance of 70 means the upcaster dropped or mis-read v1 events (the field rename of
#                    PointsRedeemed is the usual culprit); schemaVersion 2 in /lab/events after append-legacy means the legacy path wrote the current
#                    schema; a changed /lab/events body after the rebuild means the rebuild rewrote stored rows; an unknown-event error in
#                    .run/eventsourced.log means an unrecognised type or version reached the serde.
# Fix              : keep the upcast chain in one place (EventSerde.toDomain), apply it on every read path (command handling, wallet, projector,
#                    rebuild), never write back, and reject unknown types or versions loudly.
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-09 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-09 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-09)"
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

  A=eventsourced
  echo "== S08-09 schema evolution: upcasting on read, rows never rewritten =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: two current (schema v2) events --"
  begin_app "$A"
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  C2="$HTTP_CODE"
  echo "write answers: $C1 $C2 (last body: $HTTP_BODY)"
  assert_eq "$A: the two commands answer 201" "201,201" "$C1,$C2"

  echo
  echo "-- step 2: two legacy (schema v1) events through the lab --"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsEarned&amount=50"
  echo "legacy earn: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the legacy earn answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the legacy earn eventId" "EV-000003" "$(json_val "$HTTP_BODY" eventId)"
  assert_eq "$A: the legacy earn is version 3" "3" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: the legacy earn has schemaVersion 1" "1" "$(json_val "$HTTP_BODY" schemaVersion)"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsRedeemed&amount=25"
  echo "legacy redeem: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the legacy redeem answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the legacy redeem is version 4" "4" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: the legacy redeem has schemaVersion 1" "1" "$(json_val "$HTTP_BODY" schemaVersion)"

  echo
  echo "-- step 3: the lab path keeps the invariants --"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsRedeemed&amount=5000"
  echo "legacy redeem of 5000: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: a legacy redeem above the balance answers 422" "422" "$HTTP_CODE"
  assert_eq "$A: a legacy redeem above the balance error code" "insufficient_points" "$(json_val "$HTTP_BODY" error)"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsEarned&amount=0"
  echo "legacy earn of 0: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: a legacy amount of 0 answers 422 invalid_points" "invalid_points" "$(json_val "$HTTP_BODY" error)"
  api "$A" POST "/lab/append-legacy?member=M1&type=Bogus&amount=5"
  echo "legacy bogus type: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: a legacy append of an unknown type answers 400" "400" "$HTTP_CODE"

  echo
  echo "-- step 4: wallet and raw stored rows --"
  api "$A" GET /api/v1/members/M1/wallet
  W0="$HTTP_BODY"
  echo "wallet: $W0"
  assert_eq "$A: wallet balance includes the legacy events" "95" "$(json_val "$W0" balance)"
  assert_eq "$A: wallet version includes the legacy events" "4" "$(json_val "$W0" version)"
  api "$A" GET "/lab/events?member=M1"
  EV0="$HTTP_BODY"
  echo "events: $EV0"
  assert_eq "$A: four events are stored (the refusals appended nothing)" "4" "$(count_of "$EV0" '"eventId":"EV-[0-9]{6}"')"
  assert_eq "$A: schemaVersion values are 2,2,1,1" "2,2,1,1" "$(all_vals "$EV0" schemaVersion)"
  assert_contains "$A: the raw legacy earn payload is {\"points\":50}" "$EV0" '"payload":\{"points":50\}'
  assert_contains "$A: the raw legacy redeem payload is {\"amount\":25}" "$EV0" '"payload":\{"amount":25\}'
  assert_not_contains "$A: no stored payload was renamed to points 25" "$EV0" '\{"points":25'

  echo
  echo "-- step 5: the read side upcasts --"
  if await_projection "$A" M1 4; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 4 (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/history
  H0="$HTTP_BODY"
  echo "history: $H0"
  assert_eq "$A: history reasons (legacy events show LEGACY)" "UNSPECIFIED,UNSPECIFIED,LEGACY,LEGACY" "$(all_vals "$H0" reason)"
  assert_eq "$A: history points (the amount of the legacy redeem became points)" "100,30,50,25" "$(all_vals "$H0" points)"
  assert_eq "$A: history balanceAfter values" "100,70,120,95" "$(all_vals "$H0" balanceAfter)"
  api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=3"
  echo "as of version 3: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: time travel to version 3 (through the legacy earn)" "120" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 6: a rebuilt projection includes the legacy events and the rows stay unchanged --"
  api "$A" POST /lab/projection/rebuild
  echo "rebuild: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: rebuild replayed four events" "4" "$(json_val "$HTTP_BODY" replayed)"
  assert_eq "$A: rebuild covered one member" "1" "$(json_val "$HTTP_BODY" members)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history after the rebuild equals the history before" "$H0" "$HTTP_BODY"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: the wallet after the rebuild equals the wallet before" "$W0" "$HTTP_BODY"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: the stored rows after the rebuild are unchanged" "$EV0" "$HTTP_BODY"
  api "$A" GET /lab/reconcile
  echo "reconcile: $HTTP_BODY"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$HTTP_BODY" consistent)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
