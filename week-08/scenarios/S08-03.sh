#!/usr/bin/env bash
# Scenario ID      : S08-03
# Title            : A duplicate command is ignored by the event-sourced app and earns twice on the CRUD baseline (the pinned flaw)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : A mobile client that times out retries the same command. With an idempotency key (commandId) the retry must not earn the
#                    points twice. The event-sourced app keeps (member, commandId) unique in its event store: the same command again answers 200
#                    with the header Idempotent-Replay: true and the SAME body as the first answer (rebuilt from the stored event: its version,
#                    its id, the balance AT THAT VERSION, even after later events), nothing is appended; the same commandId with other points or
#                    another command type is 409 command_conflict. The CRUD baseline validates the commandId and ignores it: the retry earns
#                    again (balance 200 after two earns of 100 with the same commandId). That contrast is the point of the scenario.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-03   or   bash scenarios/S08-03.sh)
# Commands         : start_app eventsourced ; start_app crud ; eventsourced: lab_reset ; earn c-0001 100 twice ; GET wallet ; GET /lab/events ;
#                    redeem c-0002 30 ; earn c-0001 100 again ; earn c-0001 200 ; redeem c-0001 100 ; GET wallet ; GET /lab/events ;
#                    crud: lab_reset ; earn c-0001 100 twice ; GET wallet ; earn c-0001 50 ; GET wallet
# Assertions       : 26 fixed assertions = 18 (event-sourced) + 8 (CRUD).
#                    Event-sourced (18): the first earn answers 201 (1) without an Idempotent-Replay header (1); the second identical earn
#                    answers 200 (1) with the header Idempotent-Replay: true (1) and a body equal to the first answer (1); wallet balance 100
#                    (1) and version 1 (1); exactly 1 event is stored (1); the redeem c-0002 answers 201 (1); the replay of c-0001 after the
#                    redeem answers 200 (1) and its body still equals the FIRST answer, balance 100 and version 1, not the current balance (1);
#                    the same commandId with 200 points answers 409 (1) command_conflict (1); the same commandId as a redeem of 100 points
#                    answers 409 (1) command_conflict (1); wallet balance 70 (1) and version 2 (1); exactly 2 events are stored (1).
#                    CRUD (8): the first earn answers 201 (1) without an Idempotent-Replay header (1); the identical second earn answers 201
#                    (1) without the header (1); wallet balance 200 (1) and version 2 (1); the same commandId with 50 points answers 201, no
#                    command_conflict exists (1); wallet balance 250 (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the event-sourced app stores one event for c-0001 and replays it as often as asked; the baseline
#                    adds 100 for every call and ends at 250.
# Diagnostic hypotheses: a 201 instead of 200 on the second earn means the replay check is missing or keyed on the wrong pair; 409 instead of
#                    a replay for identical points means the comparison uses the wrong field; a replay body with the CURRENT balance means the
#                    balance was not recomputed as of the event's version (stateAsOf); two events for one commandId means the unique
#                    constraint or the in-memory check is missing.
# Fix              : check (member, commandId) before deciding, append atomically with the uniqueness guard, and rebuild the replay answer from
#                    the stored event.
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-03 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-03 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-03)"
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

  echo "== S08-03 duplicate command: ignored by the event-sourced app, earned twice by the baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  echo
  echo "-- step 2: eventsourced, the same command twice --"
  A=eventsourced
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  F_CODE="$HTTP_CODE"
  F_BODY="$HTTP_BODY"
  F_HEADERS="$HTTP_HEADERS"
  echo "first earn: HTTP $F_CODE $F_BODY"
  assert_eq "$A: the first earn answers 201" "201" "$F_CODE"
  assert_not_contains "$A: the first answer has no Idempotent-Replay header" "$F_HEADERS" '[Ii]dempotent-[Rr]eplay'
  earn "$A" M1 c-0001 100
  echo "second earn (same commandId): HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the identical second earn answers 200 (replay)" "200" "$HTTP_CODE"
  assert_contains "$A: the replay carries Idempotent-Replay: true" "$HTTP_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
  assert_eq "$A: the replay body equals the first answer" "$F_BODY" "$HTTP_BODY"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance is 100, not 200" "100" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version is 1" "1" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: exactly one event is stored" "1" "$(count_of "$HTTP_BODY" '"eventId":"EV-[0-9]{6}"')"

  echo
  echo "-- step 3: eventsourced, replay after a later event, and conflicting reuse of the commandId --"
  redeem "$A" M1 c-0002 30
  echo "redeem 30: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the redeem c-0002 answers 201" "201" "$HTTP_CODE"
  earn "$A" M1 c-0001 100
  echo "replay of c-0001 after the redeem: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the replay after a later event answers 200" "200" "$HTTP_CODE"
  assert_eq "$A: the replay body is still the FIRST answer (balance as of version 1)" "$F_BODY" "$HTTP_BODY"
  earn "$A" M1 c-0001 200
  echo "c-0001 with other points: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: same commandId with other points answers 409" "409" "$HTTP_CODE"
  assert_eq "$A: same commandId with other points error code" "command_conflict" "$(json_val "$HTTP_BODY" error)"
  redeem "$A" M1 c-0001 100
  echo "c-0001 as a redeem: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: same commandId as another command type answers 409" "409" "$HTTP_CODE"
  assert_eq "$A: same commandId as another command type error code" "command_conflict" "$(json_val "$HTTP_BODY" error)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance is 70 after all that" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version is 2 after all that" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: exactly two events are stored" "2" "$(count_of "$HTTP_BODY" '"eventId":"EV-[0-9]{6}"')"

  echo
  echo "-- step 4: crud, the same command twice (the pinned flaw) --"
  A=crud
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  echo "first earn: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the first earn answers 201" "201" "$HTTP_CODE"
  assert_not_contains "$A: the first answer has no Idempotent-Replay header" "$HTTP_HEADERS" '[Ii]dempotent-[Rr]eplay'
  earn "$A" M1 c-0001 100
  echo "second earn (same commandId): HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the identical second earn answers 201 (the commandId is ignored)" "201" "$HTTP_CODE"
  assert_not_contains "$A: the second answer has no Idempotent-Replay header" "$HTTP_HEADERS" '[Ii]dempotent-[Rr]eplay'
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance is 200 (earned twice)" "200" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version is 2" "2" "$(json_val "$HTTP_BODY" version)"
  earn "$A" M1 c-0001 50
  echo "c-0001 with other points: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the same commandId with other points answers 201, there is no command_conflict" "201" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: wallet balance is 250" "250" "$(json_val "$HTTP_BODY" balance)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
