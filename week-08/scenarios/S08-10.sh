#!/usr/bin/env bash
# Scenario ID      : S08-10
# Title            : PostgreSQL parity and durability: the same story on jdbc storage, events and checkpoint survive a restart, unique constraints decide the races
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run. The PostgreSQL behaviour
#                    (unique violations translated to Conflict and Duplicate, the advisory lock) is UNVERIFIED until this scenario has run on a
#                    machine with the database (check IDs C-14 and C-15).
# Purpose          : The event store is a port with two adapters. With --storage jdbc the events, the read model and the projector checkpoint live
#                    in PostgreSQL 16. This scenario proves four things from the outside: (1) parity: the story of M1 (earn 100, redeem 30) gives
#                    the same bodies, ids and balances as in memory; (2) durability: after a stop and a start of the application the wallet, the
#                    events (EV-000001, EV-000002), the read model and the checkpoint are intact, nothing is projected a second time (the
#                    in-memory counters of the new process show applied 0 and duplicatesIgnored 0) and the history has no duplicate row; (3)
#                    the unique constraints (member, version) and (member, command_id), together with the serialised append, answer concurrent
#                    commands without a duplicate version or a duplicate command: four parallel copies of one command give exactly one 201
#                    and three 200 replays, eight parallel redeems never overdraw and leave contiguous versions; (4) POST /lab/reset empties the
#                    tables and restarts the position at 1.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); the database up (bash scripts/db-up.sh:
#                    127.0.0.1:20805 accepts connections and .run/db-password exists) or the scenario exits with status 2; port 20801 free (a
#                    running instance is stopped first). The scenario starts the app itself (start_app eventsourced --storage jdbc, always --lab),
#                    restarts it once, and stops it in its EXIT trap. The database container is never touched. The password is read by start.sh
#                    from .run/db-password and reaches the JVM only through the environment; this scenario never reads, prints or passes it.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-10   or   bash scenarios/S08-10.sh)
# Commands         : start_app eventsourced --storage jdbc ; lab_reset ; GET /lab/info ; earn c-0001 100 ; redeem c-0002 30 ; await_projection M1 2 ;
#                    GET wallet/balance/history ; POST /lab/projection/step ; GET /lab/projection/status ; stop and start_app eventsourced --storage
#                    jdbc (no reset) ; GET /lab/info ; GET wallet ; GET /lab/events?member=M1 ; GET /lab/projection/status ; GET balance ; GET history ;
#                    earn c-0003 20 ; await_projection M1 3 ; 4 parallel earns with the same commandId c-0009 ; 8 parallel redeems r-001..r-008 ;
#                    lab_reset ; GET /lab/events ; GET /api/v1/members ; GET /lab/projection/status ; GET balance ; earn c-0001 100
# Assertions       : 51 fixed assertions.
#                    Parity (14): /lab/info storage jdbc (1); the earn answers 201 (1) with the exact body {"memberId":"M1","eventId":"EV-000001",
#                    "version":1,"type":"PointsEarned","points":100,"balance":100} (1); the redeem answers 201 (1) with the body EV-000002 version 2
#                    PointsRedeemed 30 balance 70 (1); the read model catches up (1); /wallet balance 70 (1) and version 2 (1); /balance balance
#                    70 (1), asOfVersion 2 (1), stale false (1); history balanceAfter 100,70 (1); a step after the catch-up applies 0 (1) and the
#                    status checkpoint is 2 (1). Durability (14) after the restart: /lab/info storage jdbc (1); /wallet balance 70 (1) and version
#                    2 (1); 2 events (1) with the ids EV-000001,EV-000002 (1); status checkpoint 2 (1), headPosition 2 (1), lagEvents 0 (1), applied
#                    0 (1) and duplicatesIgnored 0 (1); /balance balance 70 (1), asOfVersion 2 (1), stale false (1); history balanceAfter 100,70
#                    (1) (no duplicate row). Continue after the restart (6): the earn c-0003 answers 201 (1) with eventId EV-000003 (1); the read
#                    model catches up to version 3 (1); /balance balance 90 (1); history balanceAfter 100,70,90 (1); the stored versions are 1,2,3
#                    (1). Same command in parallel (4): exactly one 201 (1) and exactly three 200 (1) among four copies of c-0009, no 5xx (1) and
#                    exactly one stored event carries c-0009 (1); the balance is then 95 and the stream is at version 4. Parallel redeems (6): 8
#                    redeems of 30 from balance 95: at least 1 (1) and at most 3 (1) answer 201; every answer is 201, 422 insufficient_points or
#                    409 version_conflict (1); no 5xx (1); the wallet balance equals 95 - 30 x successes (1); the stored versions are exactly
#                    1..(4 + successes) (1). Reset (7): /lab/events is empty (1); /api/v1/members is {"members":[]} (1); status checkpoint 0 (1)
#                    and headPosition 0 (1); /balance of M1 answers 404 (1) with error member_not_found (1); a new earn is EV-000001 again, the
#                    position restarted (1). Sum: 14 + 14 + 6 + 4 + 6 + 7 = 51.
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool, jar or database).
# Predicted outcome (PREDICTED, not measured): identical bodies to the memory run; after the restart the same wallet, events and checkpoint with no
#                    re-projection; exactly one winner among the identical commands, between 1 and 3 winners among the redeems, contiguous versions;
#                    the reset leaves empty tables and the position counter at 1.
# Diagnostic hypotheses: a start failure with a database message in .run/eventsourced.log means the schema script or the credentials failed
#                    (do not paste the log without checking it for secrets); applied above 0 after the restart means the checkpoint was not
#                    persisted or was reset at startup; two 201 for one commandId means the (member_id, command_id) unique constraint or its
#                    translation to Duplicate is missing; a 5xx in a burst means a unique violation was not translated (or was translated inside the
#                    aborted transaction); non-contiguous versions mean appends were not serialised or a rollback left a gap in the VERSION (gaps
#                    in the POSITION are harmless and may appear in event ids).
# Fix              : keep the unique constraints as the last line of defence, take pg_advisory_xact_lock first in the append transaction, translate
#                    DuplicateKeyException after the transaction has ended and decide Duplicate or Conflict with a fresh read, and persist the
#                    checkpoint in the same store as the read model.
# Rollback         : n/a (the lab reset empties the tables; nothing outside .run/ and the lab database is written).
# Cleanup          : the trap kills background requests, stops the app and removes the temporary files. The database stays up (bash scripts/db-down.sh).
# Expected runtime (ESTIMATE): 1 to 3 minutes (two JVM starts against PostgreSQL, 12 parallel requests).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-10 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-10 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
require_db
OUT="$(result_file S08-10)"
status=0
{
  STARTED=""
  TMPD=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing, database down? bash scripts/build.sh all ; bash scripts/db-up.sh)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/coinledger-s0810.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }
  # seq_csv <n>: 1,2,...,n
  seq_csv() {
    local k=1 out=""
    while [ "$k" -le "$1" ]; do
      if [ -z "$out" ]; then out="$k"; else out="$out,$k"; fi
      k=$((k + 1))
    done
    printf '%s' "$out"
  }
  # field_of <APP> <METHOD> <PATH> <FIELD>: one request, then one field of the answer.
  field_of() {
    api "$1" "$2" "$3"
    json_val "$HTTP_BODY" "$4"
  }
  # fire <OUTFILE> <earn|redeem> <APP> <MEMBER> <COMMANDID> <POINTS>: waits (bounded: 20 s) for the barrier file, sends one command,
  # writes "<status>:<error>".
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    if [ "$2" = "earn" ]; then earn "$3" "$4" "$5" "$6"; else redeem "$3" "$4" "$5" "$6"; fi
    printf '%s:%s\n' "$HTTP_CODE" "$(json_val "$HTTP_BODY" error)" > "$1"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a line that matches.
  count_codes() { cat "$TMPD/$1".*.res 2>/dev/null | grep -Ec "$2" || true; }

  A=eventsourced
  echo "== S08-10 PostgreSQL parity and durability =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start on jdbc storage, the story --"
  begin_app "$A" --storage jdbc
  lab_reset "$A"
  assert_eq "$A: /lab/info storage" "jdbc" "$(field_of "$A" GET /lab/info storage)"
  earn "$A" M1 c-0001 100
  E_CODE="$HTTP_CODE"
  E_BODY="$HTTP_BODY"
  echo "earn 100: HTTP $E_CODE $E_BODY"
  redeem "$A" M1 c-0002 30
  R_CODE="$HTTP_CODE"
  R_BODY="$HTTP_BODY"
  echo "redeem 30: HTTP $R_CODE $R_BODY"
  assert_eq "$A: the earn answers 201" "201" "$E_CODE"
  assert_contains "$A: earn body is the same as in memory" "$E_BODY" '^\{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100\}$'
  assert_eq "$A: the redeem answers 201" "201" "$R_CODE"
  assert_contains "$A: redeem body is the same as in memory" "$R_BODY" '^\{"memberId":"M1","eventId":"EV-000002","version":2,"type":"PointsRedeemed","points":30,"balance":70\}$'
  if await_projection "$A" M1 2; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 2 (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance balance" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /balance asOfVersion" "2" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: /balance is not stale" "false" "$(json_val "$HTTP_BODY" stale)"
  api "$A" GET /api/v1/members/M1/history
  echo "history: $HTTP_BODY"
  assert_eq "$A: history balanceAfter values" "100,70" "$(all_vals "$HTTP_BODY" balanceAfter)"
  # The step takes the projector lock: when it answers, a pass of the worker that was still running has finished and the checkpoint is final.
  assert_eq "$A: a step after the catch-up applies nothing" "0" "$(field_of "$A" POST /lab/projection/step applied)"
  assert_eq "$A: the checkpoint is at position 2 before the restart" "2" "$(field_of "$A" GET /lab/projection/status checkpoint)"

  echo
  echo "-- step 2: stop and start again WITHOUT a reset: what survives --"
  begin_app "$A" --storage jdbc
  assert_eq "$A: /lab/info storage after the restart" "jdbc" "$(field_of "$A" GET /lab/info storage)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet after the restart: $HTTP_BODY"
  assert_eq "$A: wallet balance survived the restart" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version survived the restart" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  echo "events after the restart: $EV"
  assert_eq "$A: both events survived the restart" "2" "$(count_of "$EV" '"eventId":"EV-[0-9]{6}"')"
  assert_eq "$A: the event ids are unchanged" "EV-000001,EV-000002" "$(all_vals "$EV" eventId)"
  api "$A" GET /lab/projection/status
  S_BODY="$HTTP_BODY"
  echo "status after the restart: $S_BODY"
  assert_eq "$A: the checkpoint survived the restart" "2" "$(json_val "$S_BODY" checkpoint)"
  assert_eq "$A: headPosition after the restart" "2" "$(json_val "$S_BODY" headPosition)"
  assert_eq "$A: lagEvents after the restart" "0" "$(json_val "$S_BODY" lagEvents)"
  assert_eq "$A: the new process applied no event (nothing was projected again)" "0" "$(json_val "$S_BODY" applied)"
  assert_eq "$A: the new process ignored no duplicate" "0" "$(json_val "$S_BODY" duplicatesIgnored)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance after the restart: $HTTP_BODY"
  assert_eq "$A: the read model balance survived" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: the read model asOfVersion survived" "2" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: the read model is not stale" "false" "$(json_val "$HTTP_BODY" stale)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history has no duplicate row after the restart" "100,70" "$(all_vals "$HTTP_BODY" balanceAfter)"

  echo
  echo "-- step 3: carry on after the restart --"
  earn "$A" M1 c-0003 20
  echo "earn 20: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the earn after the restart answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the earn after the restart continues the position sequence" "EV-000003" "$(json_val "$HTTP_BODY" eventId)"
  if await_projection "$A" M1 3; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 3 (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/balance
  assert_eq "$A: /balance balance after the new event" "90" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: history balanceAfter values after the new event" "100,70,90" "$(all_vals "$HTTP_BODY" balanceAfter)"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: the stored versions are 1,2,3" "1,2,3" "$(all_vals "$HTTP_BODY" version)"

  echo
  echo "-- step 4: four parallel copies of ONE command --"
  rm -f "$TMPD/go"
  i=1
  while [ "$i" -le 4 ]; do
    fire "$TMPD/dup.$i.res" earn "$A" M1 c-0009 5 &
    i=$((i + 1))
  done
  touch "$TMPD/go"
  wait
  D201="$(count_codes dup '^201:')"
  D200="$(count_codes dup '^200:')"
  D5XX="$(count_codes dup '^5[0-9][0-9]:')"
  api "$A" GET "/lab/events?member=M1"
  D_EV="$HTTP_BODY"
  echo "same command x4: created=$D201 replayed=$D200 server_errors=$D5XX"
  assert_eq "$A: exactly one of the four copies was created (201)" "1" "$D201"
  assert_eq "$A: the other three were replays (200)" "3" "$D200"
  assert_eq "$A: no 5xx answer" "0" "$D5XX"
  assert_eq "$A: exactly one stored event carries c-0009" "1" "$(count_of "$D_EV" '"commandId":"c-0009"')"

  echo
  echo "-- step 5: eight parallel redeems of 30 from a balance of 95 --"
  rm -f "$TMPD/go"
  i=1
  while [ "$i" -le 8 ]; do
    fire "$TMPD/red.$i.res" redeem "$A" M1 "$(printf 'r-%03d' "$i")" 30 &
    i=$((i + 1))
  done
  touch "$TMPD/go"
  wait
  C201="$(count_codes red '^201:')"
  C422="$(count_codes red '^422:insufficient_points$')"
  C409="$(count_codes red '^409:version_conflict$')"
  C5XX="$(count_codes red '^5[0-9][0-9]:')"
  OTHER=$((8 - C201 - C422 - C409))
  api "$A" GET /api/v1/members/M1/wallet
  BAL="$(json_val "$HTTP_BODY" balance)"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  EXP_BAL=$((95 - 30 * C201))
  echo "burst: created=$C201 insufficient=$C422 version_conflict=$C409 other=$OTHER server_errors=$C5XX balance=$BAL"
  echo "versions: $(all_vals "$EV" version)"
  assert_ge "$A: at least one parallel redeem succeeded" 1 "$C201"
  assert_le "$A: at most three parallel redeems succeeded (95 / 30)" 3 "$C201"
  assert_eq "$A: every answer is 201, 422 insufficient_points or 409 version_conflict (answers outside that set)" "0" "$OTHER"
  assert_eq "$A: no 5xx answer" "0" "$C5XX"
  assert_eq "$A: the balance is 95 minus 30 per success" "$EXP_BAL" "$BAL"
  assert_eq "$A: the stored versions are contiguous, no duplicate version" "$(seq_csv $((4 + C201)))" "$(all_vals "$EV" version)"

  echo
  echo "-- step 6: reset empties the tables --"
  lab_reset "$A"
  api "$A" GET /lab/events
  echo "events after the reset: $HTTP_BODY"
  assert_eq "$A: no event after the reset" '{"events":[]}' "$HTTP_BODY"
  api "$A" GET /api/v1/members
  assert_eq "$A: no member after the reset" '{"members":[]}' "$HTTP_BODY"
  api "$A" GET /lab/projection/status
  echo "status after the reset: $HTTP_BODY"
  assert_eq "$A: the checkpoint is 0 after the reset" "0" "$(json_val "$HTTP_BODY" checkpoint)"
  assert_eq "$A: headPosition is 0 after the reset" "0" "$(json_val "$HTTP_BODY" headPosition)"
  api "$A" GET /api/v1/members/M1/balance
  assert_eq "$A: the read model of M1 is gone (404)" "404" "$HTTP_CODE"
  assert_eq "$A: the read model of M1 error code" "member_not_found" "$(json_val "$HTTP_BODY" error)"
  earn "$A" M1 c-0001 100
  echo "earn after the reset: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the position counter restarted at 1" "EV-000001" "$(json_val "$HTTP_BODY" eventId)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
