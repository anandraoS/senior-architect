#!/usr/bin/env bash
# Scenario ID      : S08-11
# Title            : The comparison table, with numbers read from both apps: what event sourcing buys over a CRUD ledger and what it costs in code
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : The week's argument as a table the reader can check. The same five questions are put to the CRUD baseline and to the
#                    event-sourced app and the answers are read from the running apps, not from the documents: (1) can it answer the balance as of
#                    version 1 (time travel); (2) does it detect a duplicate command; (3) does it detect a stale writer; (4) can it prove that
#                    history equals balance, and can it repair a difference (reconcile and rebuild against consistency and nothing); (5) how many
#                    lines of main source each app needs (wc -l of src/main/**/*.java). The line counts are a PREDICTED direction only: the
#                    event-sourced app is expected to need more code than the baseline for the same HTTP contract; no performance claim is made
#                    (the event-sourced app does more work per command: an append plus an asynchronous projection). Event sourcing is not free,
#                    and for a domain this small the baseline is simpler (known defect 1, ADR-016).
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); the main source folders apps/eventsourced/src/main and
#                    apps/crud/src/main exist; ports 20801 and 20802 free (a running instance of either app is stopped first). The scenario starts
#                    both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-11   or   bash scenarios/S08-11.sh)
# Commands         : start_app eventsourced ; start_app crud ; per app: lab_reset ; GET /lab/info ; earn c-0001 100 ; redeem c-0002 30 ;
#                    await_projection M1 2 ; GET wallet?asOfVersion=1 ; earn c-0001 100 (again) ; GET wallet ; earn c-0003 10 with expectedVersion 0 ;
#                    eventsourced: POST /lab/projection/corrupt?member=M1&balance=999 ; GET /lab/reconcile ; POST /lab/projection/rebuild ; GET
#                    /lab/reconcile ; crud: POST /lab/edit-transaction?member=M1&version=1&points=500 ; GET /lab/consistency ; POST
#                    /lab/projection/rebuild ; find ... -name '*.java' -exec cat {} + | wc -l for both apps
# Assertions       : 23 fixed assertions = 2 apps x 10 + 3 (code size).
#                    Per app (10): /lab/info names the application (1); the read model catches up to version 2 (1); time travel to version 1:
#                    event-sourced 200 (1) with balance 100 (1), CRUD 501 (1) with error not_supported (1); the same earn again: event-sourced
#                    answers 200 (a replay) (1) and the wallet balance stays 70 (1), CRUD answers 201 (1) and the balance becomes 170 (1); an earn
#                    with expectedVersion 0 on a stream that is further along: event-sourced 409 (1) version_conflict (1), CRUD 201 (1) and its
#                    transaction number is 4 (1); drift: event-sourced, after a corrupted read model reconcile says consistent false (1) and
#                    after a rebuild consistent true (1); CRUD, after an edited history row consistency says consistent false (1) and
#                    POST /lab/projection/rebuild answers 404 (1) (nothing repairs it). Code size (3): lines of main Java source of the
#                    event-sourced app at least 1 (1); of the CRUD baseline at least 1 (1); the event-sourced app has at least as many lines as
#                    the baseline (1) (the predicted direction).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool, jar or source folder).
# Predicted outcome (PREDICTED, not measured): the table reads: time travel yes / no (501); duplicate detected yes / no (earned twice); stale writer
#                    detected yes / no (accepted); drift detected and repaired yes / detected only; main code lines larger for the event-sourced app.
# Diagnostic hypotheses: a CRUD 200 on the repeated earn means the baseline was "improved" (the flaw is pinned by CrudFlawTest); an event-sourced 201
#                    on the repeated earn means idempotency is missing; a line count of 0 means the source folder is empty or the find ran from
#                    the wrong directory.
# Fix              : none needed when the table matches; a mismatch means one app drifted from the pinned contract (brief sections 3 and 5).
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-11 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-11 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
# need_src <app dir>: exit 2 unless the main source folder exists.
need_src() {
  [ -d "apps/$1/src/main" ] || { echo "S08-11 precondition failed: apps/$1/src/main is missing (the line count needs the sources)" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_tool find
need_tool wc
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
need_src eventsourced
need_src crud
OUT="$(result_file S08-11)"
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

  # loc_of <app dir>: lines of main Java source (a single number).
  loc_of() {
    find "apps/$1/src/main" -type f -name '*.java' -exec cat {} + 2>/dev/null | wc -l | tr -d ' ' || true
  }

  echo "== S08-11 the comparison table, read from both apps =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  # table cells, filled per app
  ES_TT=""; ES_DUP=""; ES_STALE=""; ES_DRIFT=""
  CR_TT=""; CR_DUP=""; CR_STALE=""; CR_DRIFT=""

  N=0
  for A in eventsourced crud; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A --"
    lab_reset "$A"
    api "$A" GET /lab/info
    assert_eq "$A: /lab/info names the application" "$A" "$(json_val "$HTTP_BODY" application)"
    earn "$A" M1 c-0001 100
    redeem "$A" M1 c-0002 30
    echo "story written: last answer HTTP $HTTP_CODE $HTTP_BODY"
    if await_projection "$A" M1 2; then P="caught up"; else P="timeout"; fi
    assert_eq "$A: the read model catches up to version 2 (bounded wait)" "caught up" "$P"

    # (1) time travel
    api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=1"
    T_CODE="$HTTP_CODE"
    T_BODY="$HTTP_BODY"
    echo "balance as of version 1: HTTP $T_CODE $T_BODY"
    # (2) the same command again
    earn "$A" M1 c-0001 100
    D_CODE="$HTTP_CODE"
    echo "the same earn again: HTTP $D_CODE $HTTP_BODY"
    api "$A" GET /api/v1/members/M1/wallet
    D_BAL="$(json_val "$HTTP_BODY" balance)"
    # (3) a stale writer
    earn "$A" M1 c-0003 10 ',"expectedVersion":0'
    S_CODE="$HTTP_CODE"
    S_BODY="$HTTP_BODY"
    echo "earn with expectedVersion 0: HTTP $S_CODE $S_BODY"

    if [ "$A" = "eventsourced" ]; then
      assert_eq "$A: time travel to version 1 answers 200" "200" "$T_CODE"
      assert_eq "$A: the balance as of version 1" "100" "$(json_val "$T_BODY" balance)"
      assert_eq "$A: the same earn again is a replay (200)" "200" "$D_CODE"
      assert_eq "$A: the wallet balance stays 70" "70" "$D_BAL"
      assert_eq "$A: a stale expectedVersion is refused (409)" "409" "$S_CODE"
      assert_eq "$A: a stale expectedVersion error code" "version_conflict" "$(json_val "$S_BODY" error)"
      ES_TT="yes (balance $(json_val "$T_BODY" balance) as of version 1)"
      ES_DUP="yes (HTTP $D_CODE, balance $D_BAL)"
      ES_STALE="yes (HTTP $S_CODE $(json_val "$S_BODY" error))"
      # (4) history against balance: corrupt the derived data, detect with reconcile, repair with a rebuild
      api "$A" POST "/lab/projection/corrupt?member=M1&balance=999"
      api "$A" GET /lab/reconcile
      echo "reconcile after the corruption: $HTTP_BODY"
      R1="$(json_val "$HTTP_BODY" consistent)"
      R1_REPLAY="$(json_val "$HTTP_BODY" replayBalance)"
      assert_eq "$A: reconcile detects the corrupted read model" "false" "$R1"
      api "$A" POST /lab/projection/rebuild
      api "$A" GET /lab/reconcile
      echo "reconcile after the rebuild: $HTTP_BODY"
      R2="$(json_val "$HTTP_BODY" consistent)"
      assert_eq "$A: a rebuild repairs it" "true" "$R2"
      ES_DRIFT="detected (consistent=$R1, the replay says $R1_REPLAY) and repaired by rebuild (consistent=$R2)"
    else
      assert_eq "$A: time travel answers 501" "501" "$T_CODE"
      assert_eq "$A: time travel error code" "not_supported" "$(json_val "$T_BODY" error)"
      assert_eq "$A: the same earn again is accepted (201)" "201" "$D_CODE"
      assert_eq "$A: the wallet balance became 170 (earned twice)" "170" "$D_BAL"
      assert_eq "$A: a stale expectedVersion is accepted (201)" "201" "$S_CODE"
      assert_eq "$A: the stale write became transaction 4" "4" "$(json_val "$S_BODY" version)"
      CR_TT="no (HTTP $T_CODE $(json_val "$T_BODY" error))"
      CR_DUP="no (HTTP $D_CODE, balance $D_BAL)"
      CR_STALE="no (HTTP $S_CODE, accepted)"
      # (4) history against balance: edit one history row, consistency sees the drift, nothing can say which side is right
      api "$A" POST "/lab/edit-transaction?member=M1&version=1&points=500"
      api "$A" GET /lab/consistency
      echo "consistency after the edit: $HTTP_BODY"
      K1="$(json_val "$HTTP_BODY" consistent)"
      assert_eq "$A: consistency detects the edited history row" "false" "$K1"
      api "$A" POST /lab/projection/rebuild
      echo "rebuild on the baseline: HTTP $HTTP_CODE $HTTP_BODY"
      assert_eq "$A: there is no rebuild (404): the drift cannot be repaired" "404" "$HTTP_CODE"
      CR_DRIFT="detected (consistent=$K1) but not repairable (no rebuild, no source of truth)"
    fi
  done

  echo
  echo "-- step 3: lines of main source (wc -l of src/main/**/*.java; PREDICTED direction only, no performance claim) --"
  ES_LOC="$(loc_of eventsourced)"
  CR_LOC="$(loc_of crud)"
  echo "main Java lines: eventsourced=$ES_LOC crud=$CR_LOC"
  assert_ge "eventsourced: the main source has at least 1 line" 1 "$ES_LOC"
  assert_ge "crud: the main source has at least 1 line" 1 "$CR_LOC"
  assert_ge "eventsourced has at least as many main lines as crud (predicted direction)" "$CR_LOC" "$ES_LOC"

  echo
  echo "== comparison table (values read from the two running apps in this run) =="
  printf '%-34s | %-46s | %s\n' "question" "crud (baseline)" "eventsourced"
  printf '%-34s | %-46s | %s\n' "balance as of version 1" "$CR_TT" "$ES_TT"
  printf '%-34s | %-46s | %s\n' "duplicate command detected" "$CR_DUP" "$ES_DUP"
  printf '%-34s | %-46s | %s\n' "stale writer detected" "$CR_STALE" "$ES_STALE"
  printf '%-34s | %-46s | %s\n' "history equals balance, repairable" "$CR_DRIFT" "$ES_DRIFT"
  printf '%-34s | %-46s | %s\n' "main Java lines (wc -l)" "$CR_LOC" "$ES_LOC"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
