#!/usr/bin/env bash
# Scenario ID      : S08-04
# Title            : A stale expectedVersion is rejected and parallel redeems cannot overdraw the wallet (the baseline accepts a stale writer)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Two writers that both read version 2 must not both write version 3. The event-sourced app compares the client's
#                    expectedVersion (the version it believes the stream is at) with the stream's real version and answers 409 version_conflict
#                    when they differ; the right version is accepted. Without an expectedVersion the app re-reads and re-decides up to 3 times
#                    when the store reports a concurrent append; a 4th conflict is a 409. Twelve parallel redeems of 30 points from a balance of
#                    100 therefore end with at most 3 successes, every other answer is 422 insufficient_points or 409 version_conflict, the balance
#                    never goes below 0, the stored versions are contiguous 1..n and replaying the stored events gives the reported balance.
#                    The CRUD baseline validates expectedVersion and ignores it: a stale value is accepted (pinned flaw).
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap, kills its background
#                    requests and removes its temporary folder. The parallel burst is released together through a barrier file (bounded wait,
#                    no sleep decides the result).
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-04   or   bash scenarios/S08-04.sh)
# Commands         : start_app eventsourced ; start_app crud ; eventsourced: lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; GET wallet ;
#                    earn c-0003 10 with expectedVersion 5 and 0 ; GET wallet ; earn c-0003 10 with expectedVersion 2 ; GET wallet ; lab_reset ;
#                    earn c-0100 100 ; 12 parallel redeems r-001..r-012 of 30 ; GET wallet ; GET /lab/events?member=M1 ; GET /lab/reconcile ;
#                    crud: lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; earn c-0003 10 with expectedVersion 5 ; GET wallet
# Assertions       : 22 fixed assertions = 9 (stale version) + 10 (parallel redeems) + 3 (CRUD).
#                    Stale version (9): the stream is at version 2 (1); expectedVersion 5 answers 409 (1) version_conflict (1) and the message
#                    names the current version 2 (1); expectedVersion 0 answers 409 (1); nothing was appended, wallet version still 2 (1); the
#                    right expectedVersion 2 answers 201 (1) with version 3 (1) and balance 80 (1).
#                    Parallel redeems (10): the setup earn answers 201 (1); the number of 201 answers is at least 1 (1) and at most 3 (1); every
#                    one of the 12 answers is 201, 422 insufficient_points or 409 version_conflict (1); no answer is a 5xx (1); the wallet balance
#                    equals 100 - 30 x (number of 201) (1) and is not below 0 (1); the stored versions are exactly 1..(1 + number of 201) (1); the
#                    number of stored PointsRedeemed events equals the number of 201 (1); /lab/reconcile replayBalance (a full replay) equals the
#                    wallet balance (1).
#                    CRUD (3): the earn with the stale expectedVersion 5 answers 201 (1) and its version is 3 (1); wallet balance 80 (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the stale writers get 409 version_conflict, the right one gets version 3; of the 12 parallel
#                    redeems between 1 and 3 succeed (exactly 3 when no retry budget is exhausted), the rest are 422 or 409, the balance is 100
#                    minus 30 per success and never negative; the baseline takes the stale write.
# Diagnostic hypotheses: more than 3 successes means the append is not atomic with the version check (a lost update: two writers appended the
#                    same version, or the balance was decided from a stale read); a 5xx with a store message in .run/eventsourced.log means the
#                    store reported an unexpected failure instead of Conflict; non-contiguous versions mean positions or versions were taken
#                    outside the store's lock; a replay balance different from the wallet means the wallet read a stale snapshot.
# Fix              : append with the loaded version as the expected version, let the store decide atomically, retry only on Conflict and only
#                    when the client sent no expectedVersion, and keep the balance rule inside the aggregate.
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap kills background requests, stops both apps and removes the temporary files. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts, 12 parallel requests).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-04 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-04 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-04)"
status=0
{
  STARTED=""
  TMPD=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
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
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/coinledger-s0804.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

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
  # fire <OUTFILE> <APP> <MEMBER> <COMMANDID> <POINTS>: waits (bounded: 20 s) for the barrier file, redeems once, writes "<status>:<error>".
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    redeem "$2" "$3" "$4" "$5"
    printf '%s:%s\n' "$HTTP_CODE" "$(json_val "$HTTP_BODY" error)" > "$1"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a line that matches.
  count_codes() { cat "$TMPD/$1".*.res 2>/dev/null | grep -Ec "$2" || true; }

  echo "== S08-04 stale expectedVersion and parallel redeems =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  echo
  echo "-- step 2: eventsourced, a stale expectedVersion --"
  A=eventsourced
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  redeem "$A" M1 c-0002 30
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: the stream is at version 2" "2" "$(json_val "$HTTP_BODY" version)"
  earn "$A" M1 c-0003 10 ',"expectedVersion":5'
  echo "earn with expectedVersion 5: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: expectedVersion 5 on a stream at version 2 answers 409" "409" "$HTTP_CODE"
  assert_eq "$A: expectedVersion 5 error code" "version_conflict" "$(json_val "$HTTP_BODY" error)"
  assert_contains "$A: the message names the current version 2" "$HTTP_BODY" '"message":"[^"]*[^0-9]2([^0-9][^"]*)?"'
  earn "$A" M1 c-0003 10 ',"expectedVersion":0'
  echo "earn with expectedVersion 0: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: expectedVersion 0 on a stream at version 2 answers 409" "409" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: the refused commands appended nothing, version is still 2" "2" "$(json_val "$HTTP_BODY" version)"
  earn "$A" M1 c-0003 10 ',"expectedVersion":2'
  echo "earn with expectedVersion 2: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the right expectedVersion answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the accepted event is version 3" "3" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: the balance after the accepted event" "80" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 3: eventsourced, 12 parallel redeems of 30 from a balance of 100 --"
  lab_reset "$A"
  earn "$A" M1 c-0100 100
  assert_eq "$A: the setup earn answers 201" "201" "$HTTP_CODE"
  rm -f "$TMPD/go"
  i=1
  while [ "$i" -le 12 ]; do
    fire "$TMPD/b1.$i.res" "$A" M1 "$(printf 'r-%03d' "$i")" 30 &
    i=$((i + 1))
  done
  touch "$TMPD/go"
  wait
  C201="$(count_codes b1 '^201:')"
  C422="$(count_codes b1 '^422:insufficient_points$')"
  C409="$(count_codes b1 '^409:version_conflict$')"
  C5XX="$(count_codes b1 '^5[0-9][0-9]:')"
  OTHER=$((12 - C201 - C422 - C409))
  api "$A" GET /api/v1/members/M1/wallet
  WAL="$HTTP_BODY"
  BAL="$(json_val "$WAL" balance)"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  EXP_BAL=$((100 - 30 * C201))
  echo "burst: created=$C201 insufficient=$C422 version_conflict=$C409 other=$OTHER server_errors=$C5XX wallet=$WAL"
  echo "versions: $(all_vals "$EV" version)"
  assert_ge "$A: at least one parallel redeem succeeded" 1 "$C201"
  assert_le "$A: at most three parallel redeems succeeded (100 / 30)" 3 "$C201"
  assert_eq "$A: every answer is 201, 422 insufficient_points or 409 version_conflict (answers outside that set)" "0" "$OTHER"
  assert_eq "$A: no 5xx answer" "0" "$C5XX"
  assert_eq "$A: the balance is 100 minus 30 per success" "$EXP_BAL" "$BAL"
  assert_ge "$A: the balance is never below 0" 0 "$BAL"
  assert_eq "$A: the stored versions are contiguous from 1" "$(seq_csv $((1 + C201)))" "$(all_vals "$EV" version)"
  assert_eq "$A: stored PointsRedeemed events equal the successes" "$C201" "$(count_of "$EV" '"type":"PointsRedeemed"')"
  assert_eq "$A: a full replay (reconcile replayBalance) equals the wallet balance" "$BAL" "$(json_val "$REC" replayBalance)"

  echo
  echo "-- step 4: crud, a stale expectedVersion is accepted (the pinned flaw) --"
  A=crud
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  redeem "$A" M1 c-0002 30
  earn "$A" M1 c-0003 10 ',"expectedVersion":5'
  echo "earn with expectedVersion 5: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the stale expectedVersion 5 is accepted (201)" "201" "$HTTP_CODE"
  assert_eq "$A: the stale write became transaction 3" "3" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: wallet balance after the stale write" "80" "$(json_val "$HTTP_BODY" balance)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
