#!/usr/bin/env bash
# Scenario ID      : S08-08
# Title            : Snapshots are an optimisation, never a source of truth: taken at the interval, deletable without effect, a corrupted one is flagged and healed
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Replaying a long stream on every command gets slower with every event. A snapshot (member, version, balance) lets the app
#                    load "snapshot plus the events after it". The app starts with --snapshot-every 5, so the fifth event of a member creates a
#                    snapshot at version 5 (and every fifth after it replaces it). The principle: the events stay the truth. Deleting all
#                    snapshots must not change any answer; a snapshot that disagrees with the replay at its own version is a defect that
#                    GET /lab/reconcile reports (it is NOT validated on every load, only by the version check and by reconciliation) and that
#                    deleting the snapshot heals. The scenario deliberately does not assert the wallet while the corrupted snapshot sits at
#                    the head version: the strong read trusts a snapshot that is not above the head (known defect 10), which is exactly why
#                    reconcile exists.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself (start_app eventsourced --snapshot-every 5, always --lab) and stops it
#                    in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-08   or   bash scenarios/S08-08.sh)
# Commands         : start_app eventsourced --snapshot-every 5 ; lab_reset ; GET /lab/info ; four commands ; GET /lab/snapshot?member=M1 ; the fifth
#                    command ; GET /lab/snapshot ; await_projection M1 5 ; GET /lab/reconcile ; GET wallet ; POST /lab/snapshot/delete?member=all ;
#                    GET wallet ; POST /lab/snapshot/take?member=M1 ; POST /lab/snapshot/corrupt?member=M1&balance=999 ; GET /lab/reconcile ; POST
#                    /lab/snapshot/delete?member=all ; GET /lab/reconcile ; GET wallet ; five more earns ; GET /lab/snapshot ; GET wallet ; POST
#                    /lab/snapshot/delete?member=all ; GET wallet ; await_projection M1 10 ; GET /lab/reconcile
# Assertions       : 37 fixed assertions.
#                    Start (1): /lab/info snapshotEvery 5 (1). Before the fifth event (3): the four commands (earn 100, earn 100, redeem 30, earn
#                    50) answer 201 four times (1); GET /lab/snapshot answers 404 (1) with error snapshot_not_found (1). The fifth event (8): the
#                    redeem of 20 answers 201 (1); GET /lab/snapshot answers 200 (1) with version 5 (1) and balance 200 (1); the read model catches
#                    up to version 5 (1); reconcile replayBalance equals the snapshot balance (1), consistent true (1) and snapshotVersion 5 (1).
#                    Deleting does not change the answers (5): /wallet balance 200 (1) and version 5 (1); delete ?member=all answers deleted 1 (1);
#                    GET /lab/snapshot answers 404 (1); the /wallet body is identical to the one before the deletion (1). Corrupted snapshot (10):
#                    take answers version 5 (1) and balance 200 (1); corrupt answers balance 999 (1); reconcile consistent false (1), "ok":false
#                    (1), snapshotBalance 999 (1) and a non-empty problems list (1); delete answers deleted 1 (1); reconcile consistent true (1);
#                    /wallet balance 200 (1). More events (10): five earns of 10 answer 201 five times (1); GET /lab/snapshot answers version 10
#                    (1) and balance 250 (1) (the interval replaced or recreated it); /wallet balance 250 (1) and version 10 (1) with the
#                    snapshot; delete answers deleted 1 (1); the /wallet body without the snapshot is identical to the body with it (1); the read
#                    model catches up to version 10 (1); reconcile consistent true (1) and snapshotVersion null (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): no snapshot before the fifth event, one at version 5 with balance 200 after it; deleting snapshots changes
#                    no wallet body; a corrupted snapshot makes reconcile report 999 against a replay of 200 and is healed by deleting it; the tenth
#                    event writes a snapshot at version 10 with balance 250.
# Diagnostic hypotheses: a snapshot before the fifth event means the interval check is wrong (version % every); a wallet that differs after the
#                    deletion means a snapshot was a hidden source of truth (for example a tail that skips events); reconcile consistent with a
#                    corrupted snapshot means the snapshot is compared at the wrong version or not at all; no snapshot at version 10 means the
#                    command handler does not call maybeSnapshot after a successful append.
# Fix              : snapshot only at version % every == 0 after a successful append, load snapshot plus tail with a fallback to a full replay,
#                    compare snapshot balance with the replay at the snapshot's version in reconcile, and never fail a command on a snapshot error.
# Rollback         : n/a (the lab reset restores an empty ledger and removes snapshots).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-08 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-08 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-08)"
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
  echo "== S08-08 snapshots (--snapshot-every 5) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start with a snapshot interval of 5 --"
  begin_app "$A" --snapshot-every 5
  lab_reset "$A"
  api "$A" GET /lab/info
  echo "info: $HTTP_BODY"
  assert_eq "$A: /lab/info snapshotEvery" "5" "$(json_val "$HTTP_BODY" snapshotEvery)"

  echo
  echo "-- step 2: four events, no snapshot yet --"
  earn "$A" M1 c-0001 100
  K1="$HTTP_CODE"
  earn "$A" M1 c-0002 100
  K2="$HTTP_CODE"
  redeem "$A" M1 c-0003 30
  K3="$HTTP_CODE"
  earn "$A" M1 c-0004 50
  K4="$HTTP_CODE"
  echo "write answers: $K1 $K2 $K3 $K4 (last body: $HTTP_BODY)"
  assert_eq "$A: the four commands answer 201" "201,201,201,201" "$K1,$K2,$K3,$K4"
  api "$A" GET "/lab/snapshot?member=M1"
  echo "snapshot after four events: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: no snapshot exists before the fifth event (404)" "404" "$HTTP_CODE"
  assert_eq "$A: no snapshot error code" "snapshot_not_found" "$(json_val "$HTTP_BODY" error)"

  echo
  echo "-- step 3: the fifth event creates a snapshot at version 5 --"
  redeem "$A" M1 c-0005 20
  echo "fifth command: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the fifth command answers 201" "201" "$HTTP_CODE"
  api "$A" GET "/lab/snapshot?member=M1"
  SN="$HTTP_BODY"
  echo "snapshot: HTTP $HTTP_CODE $SN"
  assert_eq "$A: the snapshot answers 200" "200" "$HTTP_CODE"
  assert_eq "$A: the snapshot version" "5" "$(json_val "$SN" version)"
  assert_eq "$A: the snapshot balance" "200" "$(json_val "$SN" balance)"
  if await_projection "$A" M1 5; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 5 (bounded wait)" "caught up" "$P"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile: $REC"
  assert_eq "$A: the snapshot balance equals the full replay" "$(json_val "$SN" balance)" "$(json_val "$REC" replayBalance)"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$REC" consistent)"
  assert_eq "$A: reconcile reports the snapshot version" "5" "$(json_val "$REC" snapshotVersion)"

  echo
  echo "-- step 4: deleting all snapshots changes nothing --"
  api "$A" GET /api/v1/members/M1/wallet
  W1="$HTTP_BODY"
  echo "wallet with the snapshot: $W1"
  assert_eq "$A: wallet balance" "200" "$(json_val "$W1" balance)"
  assert_eq "$A: wallet version" "5" "$(json_val "$W1" version)"
  api "$A" POST "/lab/snapshot/delete?member=all"
  echo "delete all: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: delete all removed one snapshot" "1" "$(json_val "$HTTP_BODY" deleted)"
  api "$A" GET "/lab/snapshot?member=M1"
  assert_eq "$A: the snapshot is gone (404)" "404" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet without the snapshot: $HTTP_BODY"
  assert_eq "$A: the wallet body is identical without the snapshot" "$W1" "$HTTP_BODY"

  echo
  echo "-- step 5: a corrupted snapshot is flagged by reconcile and healed by deleting it --"
  api "$A" POST "/lab/snapshot/take?member=M1"
  echo "take: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: take answers the current version" "5" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: take answers the replay balance" "200" "$(json_val "$HTTP_BODY" balance)"
  api "$A" POST "/lab/snapshot/corrupt?member=M1&balance=999"
  echo "corrupt: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: corrupt answers the new snapshot balance" "999" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (corrupted snapshot): $REC"
  assert_eq "$A: reconcile says NOT consistent" "false" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is not ok" "$REC" '"ok":false'
  assert_eq "$A: reconcile shows the corrupted snapshotBalance" "999" "$(json_val "$REC" snapshotBalance)"
  assert_not_contains "$A: the problems list is not empty" "$REC" '"problems":\[\]'
  api "$A" POST "/lab/snapshot/delete?member=all"
  echo "delete all: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the corrupted snapshot is deleted" "1" "$(json_val "$HTTP_BODY" deleted)"
  api "$A" GET /lab/reconcile
  echo "reconcile (healed): $HTTP_BODY"
  assert_eq "$A: reconcile says consistent after deleting the snapshot" "true" "$(json_val "$HTTP_BODY" consistent)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: the wallet balance is correct after healing" "200" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 6: five more events, with and without the snapshot --"
  G1=""
  i=6
  while [ "$i" -le 10 ]; do
    earn "$A" M1 "$(printf 'c-%04d' "$i")" 10
    if [ -z "$G1" ]; then G1="$HTTP_CODE"; else G1="$G1,$HTTP_CODE"; fi
    i=$((i + 1))
  done
  echo "write answers: $G1"
  assert_eq "$A: the five earns of 10 answer 201" "201,201,201,201,201" "$G1"
  api "$A" GET "/lab/snapshot?member=M1"
  SN="$HTTP_BODY"
  echo "snapshot: HTTP $HTTP_CODE $SN"
  assert_eq "$A: the snapshot is at version 10 (the interval created it)" "10" "$(json_val "$SN" version)"
  assert_eq "$A: the snapshot balance at version 10" "250" "$(json_val "$SN" balance)"
  api "$A" GET /api/v1/members/M1/wallet
  W2="$HTTP_BODY"
  echo "wallet with the snapshot: $W2"
  assert_eq "$A: wallet balance with the snapshot" "250" "$(json_val "$W2" balance)"
  assert_eq "$A: wallet version with the snapshot" "10" "$(json_val "$W2" version)"
  api "$A" POST "/lab/snapshot/delete?member=all"
  echo "delete all: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: delete all removed the snapshot at version 10" "1" "$(json_val "$HTTP_BODY" deleted)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet without the snapshot: $HTTP_BODY"
  assert_eq "$A: the wallet body without the snapshot equals the body with it" "$W2" "$HTTP_BODY"
  if await_projection "$A" M1 10; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 10 (bounded wait)" "caught up" "$P"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile: $REC"
  assert_eq "$A: reconcile says consistent at the end" "true" "$(json_val "$REC" consistent)"
  assert_eq "$A: reconcile shows no snapshot at the end" "null" "$(json_val "$REC" snapshotVersion)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
