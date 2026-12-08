#!/usr/bin/env bash
# Scenario ID      : S03-03
# Title            : Lost update baseline - read-modify-write at READ COMMITTED versus REPEATABLE READ, SERIALIZABLE and the corrected default
# Business impact  : "Read the balance, compute the new balance in the application, write it back" looks harmless and passes every
#                    single-user test. Under concurrency two transfers read the same balance and the second write silently overwrites
#                    the first: money appears or disappears and the ledger no longer explains the balances. This scenario shows the
#                    flaw (flawed baseline, lab only) and the three ways it ends correctly: stronger isolation plus retry, and the
#                    conditional UPDATE that is the default.
# Prerequisites    : Java 21, Docker, Maven, ports 20301/20302 free. The scenario RESTARTS the application in lab mode itself
#                    (bash scripts/stop.sh then start.sh --lab) and restarts it in the default mode at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-03   or   bash scenarios/S03-03.sh)
# Commands         : restart_app --lab
#                    round 1..5: fixture_reset ; TransferClient --transfers 16 --concurrency 8 --mode mixed
#                                --lab-json '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":150'   (stops at the first broken reconciliation)
#                    then the same load with isolation REPEATABLE_READ, with SERIALIZABLE, and with the default strategy
#                    GET /audit/reconciliation, bash scripts/db.sh invariants
# Configuration key to change : the request fields strategy / isolation / gapMs of POST /lab/transfers (lab mode only; the defaults
#                    pocketbank.transfer.strategy and pocketbank.transfer.isolation refuse the unsafe strategy outside lab mode).
# Assertions       : 16 fixed assertions: the lab endpoint lists UNSAFE_READ_MODIFY_WRITE (1); for each of the three CORRECT runs
#                    (REPEATABLE_READ, SERIALIZABLE, default) total_ok, reconcile_ok and the SQL invariants (3 x 4 = 12, the default run
#                    also checks its tally and its ledger count: +2); and the restart of the default mode afterwards (+1).
#                    The unsafe READ COMMITTED run is NOT asserted: it is a printed finding (timing dependent), see below.
# Predicted outcome (PREDICTED, not measured): with 8 threads reading both balances, sleeping 150 ms and then writing absolute values, at
#                    least one pair of transfers overlaps in almost every round; the reconciliation reports ok=false (INV-LEDGER, and
#                    often INV-TOTAL) and the scenario prints "lost_update_baseline=reproduced". If five rounds all happen to stay
#                    consistent the line says "not reproduced" and a NOTE explains that the flaw is probabilistic (limitation 14). If the
#                    reconciliation endpoint was unavailable (failed request) in a round and no round showed ok=false, the line says
#                    "inconclusive": only a definite "ok":false (reconcile_state = false) ever counts as "reproduced".
#                    At REPEATABLE_READ and SERIALIZABLE PostgreSQL aborts the second writer with 40001, the service retries, and some
#                    requests may exhaust their attempts (503 try_again, money NOT moved): the run still ends consistent.
# Diagnostic hypotheses: a broken REPEATABLE_READ/SERIALIZABLE/default run means isolation did not reach PostgreSQL (check C-05), the
#                    40001 mapping failed (check C-06) or the default strategy is not one atomic conditional UPDATE. Evidence: the client
#                    counters, GET /audit/reconciliation, db.sh invariants.
# Fix              : use CONDITIONAL_UPDATE (default) or a stronger isolation level with retry; never write absolute values computed from
#                    an unlocked read.
# Rollback         : fixture_reset at the start of every round; bash scripts/seed.sh resets it again.
# Cleanup          : the trap restarts the application in default mode (restart_app) and kills background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 4 minutes (two application restarts of about 20-60 seconds each, up to 5 unsafe rounds, three correct runs).
# Production adaptation: never ship a read-modify-write on money without a lock, a version check or a conditional UPDATE; add the
#                    reconciliation as a continuous check so a regression is caught the same day.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-03)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
setv() { eval "$1=\$2"; }
getv() { eval "printf '%s' \"\${$1:-}\""; }
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restart_app calls die (exit), which must not end this trap before the other cleanup is done
    if [ "$RESTARTED" = "1" ]; then ( restart_app ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-03 lost update baseline (UNSAFE_READ_MODIFY_WRITE, lab mode) and the correct runs =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  RESTARTED=1
  restart_app --lab || { echo "restart_app --lab failed"; exit 1; }
  refresh_urls
  wait_ready 60 || { echo "application is not ready after the restart"; exit 1; }
  http_call "$BASE_URL/lab/persistence"
  LABP="$HTTP_BODY"
  echo "lab/persistence: HTTP $HTTP_CODE $LABP"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up with the CORRECT default strategy (this also compiles the lab tool before any timed window), then reset
  run_client --base "$BASE_URL" --transfers 6 --concurrency 3 --mode mixed --accounts 2 --amount 100 \
    --seed 1 --key-prefix "s0303-warm-$RUN_ID" >/dev/null || true

  echo
  echo "-- part A: UNSAFE_READ_MODIFY_WRITE at READ COMMITTED, gapMs 150 (up to 5 rounds, stop at the first broken reconciliation) --"
  REPRODUCED="not reproduced"
  ROUNDS_RUN=0
  UNAVAILABLE_ROUNDS=0
  round=1
  while [ "$round" -le 5 ]; do
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    CO="$(run_client --base "$BASE_URL" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 \
      --seed "$round" --key-prefix "s0303-u$round-$RUN_ID" --expected-total 2000000 \
      --lab-json '"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":150')" || true
    # reconcile_state (true | false | unavailable): only a definite "ok":false counts as "reproduced"; a failed or empty answer
    # (HTTP 500, connection error) is "unavailable" and must never be reported as a reproduced lost update.
    RC="$(reconcile_state)" || true
    TB="$(total_balance)" || true
    ROUNDS_RUN="$round"
    echo "round $round: committed=$(kv "$CO" committed) try_again=$(kv "$CO" try_again) other=$(kv "$CO" other) total_ok=$(kv "$CO" total_ok) total_balance=$TB reconcile_state=$RC"
    if [ "$RC" = "false" ]; then
      REPRODUCED="reproduced"
      echo "broken reconciliation: $(api_get "$BASE_URL/audit/reconciliation" || true)"
      break
    fi
    if [ "$RC" != "true" ]; then
      UNAVAILABLE_ROUNDS=$((UNAVAILABLE_ROUNDS + 1))
      echo "NOTE: round $round: GET /audit/reconciliation was unavailable (failed request or no report), so this round proves nothing."
    fi
    round=$((round + 1))
  done
  if [ "$REPRODUCED" != "reproduced" ] && [ "$UNAVAILABLE_ROUNDS" -gt 0 ]; then
    REPRODUCED="inconclusive"
  fi
  echo "lost_update_baseline=$REPRODUCED after $ROUNDS_RUN round(s)"
  if [ "$REPRODUCED" = "inconclusive" ]; then
    echo "NOTE: the reconciliation endpoint was unavailable in $UNAVAILABLE_ROUNDS of $ROUNDS_RUN round(s) and no round showed ok=false: the baseline result is INCONCLUSIVE (not 'not reproduced'). Check the application log in .run/logs."
  elif [ "$REPRODUCED" != "reproduced" ]; then
    echo "NOTE: the lost update was not observed in 5 rounds. The flaw is timing dependent (limitation 14); it is a finding, not a failure."
  fi

  # run_correct <label> <extra lab-json fields, may be empty>: one correct run, results stored in variables <label>_*
  run_correct() {
    local label="$1" fields="$2" co invs recon
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    if [ -n "$fields" ]; then
      co="$(run_client --base "$BASE_URL" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 \
        --seed 7 --key-prefix "s0303-$label-$RUN_ID" --expected-total 2000000 --lab-json "$fields")" || true
    else
      co="$(run_client --base "$BASE_URL" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 \
        --seed 7 --key-prefix "s0303-$label-$RUN_ID" --expected-total 2000000)" || true
    fi
    echo "$co"
    recon="$(api_get "$BASE_URL/audit/reconciliation")" || recon=""
    echo "reconciliation: $recon"
    invs="$(db_invariants 2>/dev/null || true)"
    echo "$invs"
    setv "${label}_TOTALOK" "$(kv "$co" total_ok)"
    setv "${label}_RECON" "$(reconcile_ok)" || true
    setv "${label}_SQLTRUE" "$(count_of "$invs" '_ok=true')"
    setv "${label}_SQLFALSE" "$(count_of "$invs" '_ok=false')"
    setv "${label}_COMMITTED" "$(kvn "$co" committed)"
    setv "${label}_ACCOUNTED" "$(( $(kvn "$co" committed) + $(kvn "$co" insufficient) + $(kvn "$co" try_again) ))"
    setv "${label}_LEDGER" "$(json_num "$recon" ledgerEntries)"
  }

  echo
  echo "-- part B: the same load, UNSAFE strategy at REPEATABLE_READ (PostgreSQL aborts the second writer with 40001; the service retries) --"
  run_correct RR '"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"REPEATABLE_READ","gapMs":150'
  echo
  echo "-- part C: the same load, UNSAFE strategy at SERIALIZABLE --"
  run_correct SER '"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"SERIALIZABLE","gapMs":150'
  echo
  echo "-- part D: the same load with the corrected default strategy (CONDITIONAL_UPDATE at READ COMMITTED) --"
  run_correct DEF ''

  echo
  echo "-- restoring the default application mode --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app ); then
    RESTARTED=0
    refresh_urls
    echo "default mode restored"
    RESTORED="ok"
  else
    echo "restart_app failed; start the application yourself: bash scripts/start.sh"
    RESTORED="failed"
  fi

  echo
  echo "== Finding (not an assertion) =="
  echo "lost_update_baseline=$REPRODUCED (UNSAFE_READ_MODIFY_WRITE, READ COMMITTED, gapMs 150, $ROUNDS_RUN round(s))"
  echo
  echo "== Assertions =="
  assert_contains "lab endpoint lists UNSAFE_READ_MODIFY_WRITE as supported" "$LABP" 'UNSAFE_READ_MODIFY_WRITE'
  for L in RR SER DEF; do
    assert_eq "[$L] client total_ok (sum of balances is 2000000)" "true" "$(getv "${L}_TOTALOK")"
    assert_eq "[$L] reconciliation ok" "true" "$(getv "${L}_RECON")"
    assert_ge "[$L] SQL invariants: at least one *_ok check reported true" 1 "$(getv "${L}_SQLTRUE")"
    assert_eq "[$L] SQL invariants: no *_ok check is false" "0" "$(getv "${L}_SQLFALSE")"
  done
  assert_eq "[DEF] committed + insufficient + try_again accounts for all 16 requests" "16" "$(getv DEF_ACCOUNTED)"
  assert_eq "[DEF] ledger entries = 2 x committed" "$(( $(getv DEF_COMMITTED) * 2 ))" "$(getv DEF_LEDGER)"
  assert_eq "default application mode restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
