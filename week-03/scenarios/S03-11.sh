#!/usr/bin/env bash
# Scenario ID      : S03-11
# Title            : JDBC versus JPA - the same contract, the same invariants, counters side by side (REPORT ONLY)
# Business impact  : The team debates "plain SQL or an ORM for the money path?". The business rule does not care: a transfer must be
#                    atomic, idempotent, refuse overdrafts, roll back on failure and keep the books balanced, whichever adapter runs.
#                    This scenario runs the SAME checks against both adapters and prints their counters next to each other, so the
#                    discussion is about evidence (and about what each adapter cannot do), not taste. No performance claim is made.
# Prerequisites    : Java 21, Docker, Maven, ports 20301/20302 free. The scenario RESTARTS the application twice in lab mode (--lab --persistence jdbc,
#                    then --lab --persistence jpa) and restarts it in the default mode (jdbc, no lab) at the end (also on failure or Ctrl-C).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-11   or   bash scenarios/S03-11.sh)
# Commands         : for P in jdbc jpa: restart_app --lab --persistence $P, then the contract subset:
#                    healthy transfer (201), replay (200 replayed=true), insufficient funds (422), injected failure AFTER_LEDGER (500, rolled back),
#                    TransferClient --transfers 100 --concurrency 10 --mode mixed (default strategy), and the workloads
#                    OPTIMISTIC and PESSIMISTIC (random-pairs over 10 accounts, 100 transfers, 10 threads), bash scripts/db.sh invariants
# Configuration key to change : pocketbank.persistence (start.sh --persistence jdbc|jpa); the strategy per request (lab mode).
# Assertions       : 2 x 22 + 1 = 45 fixed assertions (22 per adapter, the same list for both, the labels carry the adapter name; the last
#                    one checks that the default mode was restored). All assert correctness and invariants, none a counter or a time.
# Predicted outcome (PREDICTED, not measured): both adapters pass the same contract subset and every invariant check; the counters differ in
#                    detail only (JPA flushes through Hibernate, @Version replaces the hand-written version predicate, PESSIMISTIC_WRITE replaces
#                    SELECT ... FOR UPDATE). UNSAFE_READ_MODIFY_WRITE is not offered by the JPA adapter (400 unsupported_option) and is not part of
#                    this scenario. Statement counts per adapter (pg_stat_statements or SQL logging) are NOT collected here: compare them by enabling
#                    SQL logging by hand (see docs), or read the counters below.
# Diagnostic hypotheses: a contract difference between adapters (for example a replay that is not a replay, or a refusal that writes a row) means
#                    one adapter does not honour the TransferEngine port contract; a broken invariant only on jpa usually points at a flush or
#                    transaction boundary problem (check C-12).
# Fix              : n/a (a comparison). A divergence is fixed in the adapter that deviates from the TransferEngine contract.
# Rollback         : fixture_reset before every sub-run; bash scripts/seed.sh resets it again.
# Cleanup          : the trap restarts the application in default mode (restart_app) and kills background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 3 to 6 minutes (three application starts of about 20-60 seconds each plus six workloads).
# Production adaptation: put the business contract in a test suite that runs against every adapter, keep money-moving SQL reviewable (one class), and
#                    compare adapters on correctness first, throughput second, on production-like data.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
OUT="$(result_file S03-11)"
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
  echo "== S03-11 JDBC versus JPA: the same contract subset and workloads (lab mode) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"

  # run_adapter <jdbc|jpa>: restarts the application with that adapter and stores every result in variables <P>_*.
  run_adapter() {
    local P="$1" co invs recon w strat tag
    echo
    echo "================ adapter: $P ================"
    RESTARTED=1
    restart_app --lab --persistence "$P" || { echo "restart_app --lab --persistence $P failed"; exit 1; }
    refresh_urls
    wait_ready 60 || { echo "application is not ready after the restart ($P)"; exit 1; }
    http_call "$BASE_URL/lab/persistence"
    echo "lab/persistence: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_ACTIVE" "$(json_val "$HTTP_BODY" persistence)"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    # warm-up (class loading, first connections, Hibernate metadata), then the contract subset on a clean fixture
    w=1
    while [ "$w" -le 3 ]; do
      transfer_as "$(idem_key "s0311-$P-warm" "$w")" ACC-A ACC-B 100
      w=$((w + 1))
    done

    echo "-- [$P] healthy transfer and replay --"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    transfer_as "$(idem_key "s0311-$P-pay" 1)" ACC-A ACC-B 50000
    echo "transfer: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_HEALTH_CODE" "$HTTP_CODE"
    setv "${P}_HEALTH_REPLAYED" "$(json_val "$HTTP_BODY" replayed)"
    setv "${P}_HEALTH_A" "$(acct_balance ACC-A || true)"
    setv "${P}_HEALTH_B" "$(acct_balance ACC-B || true)"
    transfer_as "$(idem_key "s0311-$P-pay" 1)" ACC-A ACC-B 50000
    echo "replay: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_REPLAY_CODE" "$HTTP_CODE"
    setv "${P}_REPLAY_FLAG" "$(json_val "$HTTP_BODY" replayed)"
    setv "${P}_REPLAY_A" "$(acct_balance ACC-A || true)"

    echo "-- [$P] insufficient funds --"
    fixture_reset 100000 2 >/dev/null || { echo "fixture reset failed"; exit 1; }
    transfer_as "$(idem_key "s0311-$P-poor" 1)" ACC-A ACC-B 150000
    echo "overdraft attempt: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_INS_CODE" "$HTTP_CODE"
    setv "${P}_INS_ERR" "$(json_val "$HTTP_BODY" error)"
    setv "${P}_INS_A" "$(acct_balance ACC-A || true)"
    setv "${P}_INS_LEDGER" "$(json_num "$(api_get "$BASE_URL/audit/reconciliation" || true)" ledgerEntries)"

    echo "-- [$P] injected failure AFTER_LEDGER rolls back --"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    lab_transfer "$(idem_key "s0311-$P-fail" 1)" ACC-A ACC-B 50000 '"failAt":"AFTER_LEDGER"'
    echo "injected failure: HTTP $HTTP_CODE $HTTP_BODY"
    setv "${P}_INJ_CODE" "$HTTP_CODE"
    setv "${P}_INJ_ERR" "$(json_val "$HTTP_BODY" error)"
    setv "${P}_INJ_A" "$(acct_balance ACC-A || true)"
    setv "${P}_INJ_B" "$(acct_balance ACC-B || true)"
    setv "${P}_INJ_RECON" "$(reconcile_ok)" || true

    echo "-- [$P] 100 concurrent mixed transfers (default strategy) --"
    fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
    stats_reset || { echo "stats reset failed"; exit 1; }
    co="$(run_client --base "$BASE_URL" --transfers 100 --concurrency 10 --mode mixed --accounts 2 --amount 50000 \
      --seed 311 --key-prefix "s0311-$P-mx-$RUN_ID" --expected-total 2000000)" || true
    echo "$co"
    setv "${P}_MIX_TOTALOK" "$(kv "$co" total_ok)"
    setv "${P}_MIX_RECON" "$(reconcile_ok)" || true
    setv "${P}_MIX_ACCOUNTED" "$(( $(kvn "$co" committed) + $(kvn "$co" insufficient) + $(kvn "$co" try_again) ))"
    setv "${P}_MIX_COMMITTED" "$(kvn "$co" committed)"
    setv "${P}_MIX_ELAPSED" "$(kv "$co" elapsed_ms)"
    setv "${P}_MIX_RETRIES" "$(stat retries || true)"

    for strat in OPTIMISTIC PESSIMISTIC; do
      tag="$(printf '%s' "$strat" | cut -c1-3)"   # OPT / PES
      echo "-- [$P] workload $strat (random-pairs, 10 accounts, 100 transfers, 10 threads) --"
      fixture_reset 1000000 10 >/dev/null || { echo "fixture reset failed"; exit 1; }
      stats_reset || { echo "stats reset failed"; exit 1; }
      co="$(run_client --base "$BASE_URL" --transfers 100 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 \
        --seed 311 --key-prefix "s0311-$P-$tag-$RUN_ID" --expected-total 10000000 \
        --lab-json "\"strategy\":\"$strat\"")" || true
      echo "$co"
      setv "${P}_${tag}_TOTALOK" "$(kv "$co" total_ok)"
      setv "${P}_${tag}_RECON" "$(reconcile_ok)" || true
      setv "${P}_${tag}_COMMITTED" "$(kvn "$co" committed)"
      setv "${P}_${tag}_RETRIES" "$(stat retries || true)"
      setv "${P}_${tag}_CONFLICTS" "$(stat versionConflicts || true)"
      setv "${P}_${tag}_EXHAUSTED" "$(stat exhausted || true)"
      setv "${P}_${tag}_ELAPSED" "$(kv "$co" elapsed_ms)"
    done
    invs="$(db_invariants 2>/dev/null || true)"
    echo "$invs"
    setv "${P}_SQLTRUE" "$(count_of "$invs" '_ok=true')"
    setv "${P}_SQLFALSE" "$(count_of "$invs" '_ok=false')"
  }

  run_adapter jdbc
  run_adapter jpa

  echo
  echo "-- restoring the default application mode --"
  # subshell: restart_app calls die (exit) on failure; inside ( ) the failure becomes a non-zero status that reaches the else branch
  if ( restart_app ); then
    RESTARTED=0
    refresh_urls
    RESTORED="ok"
    echo "default mode restored"
  else
    RESTORED="failed"
    echo "restart_app failed; start the application yourself: bash scripts/start.sh"
  fi

  echo
  echo "== Report: side by side (REPORT ONLY, no performance claim: one laptop, one run each) =="
  printf '%-34s %12s %12s\n' "metric" "jdbc" "jpa"
  for m in MIX_COMMITTED MIX_ELAPSED MIX_RETRIES OPT_COMMITTED OPT_RETRIES OPT_CONFLICTS OPT_EXHAUSTED OPT_ELAPSED \
           PES_COMMITTED PES_RETRIES PES_CONFLICTS PES_EXHAUSTED PES_ELAPSED; do
    printf '%-34s %12s %12s\n' "$m" "$(getv "jdbc_$m")" "$(getv "jpa_$m")"
  done
  echo "MIX = 100 mixed transfers, 2 accounts, default strategy; OPT / PES = OPTIMISTIC / PESSIMISTIC over 10 random pairs. elapsed values are milliseconds."
  echo "Statement counts are not collected by this scenario (no pg_stat_statements assumption)."

  echo
  echo "== Assertions =="
  for P in jdbc jpa; do
    echo "-- adapter $P --"
    assert_eq "[$P] the active adapter is $P" "$P" "$(getv "${P}_ACTIVE")"
    assert_eq "[$P] healthy transfer answers 201" "201" "$(getv "${P}_HEALTH_CODE")"
    assert_eq "[$P] healthy transfer: replayed is false" "false" "$(getv "${P}_HEALTH_REPLAYED")"
    assert_eq "[$P] healthy transfer: ACC-A 950000" "950000" "$(getv "${P}_HEALTH_A")"
    assert_eq "[$P] healthy transfer: ACC-B 1050000" "1050000" "$(getv "${P}_HEALTH_B")"
    assert_eq "[$P] replay answers 200" "200" "$(getv "${P}_REPLAY_CODE")"
    assert_eq "[$P] replay: replayed is true" "true" "$(getv "${P}_REPLAY_FLAG")"
    assert_eq "[$P] replay moved no money (ACC-A still 950000)" "950000" "$(getv "${P}_REPLAY_A")"
    assert_eq "[$P] overdraft answers 422" "422" "$(getv "${P}_INS_CODE")"
    assert_eq "[$P] overdraft error code" "insufficient_funds" "$(getv "${P}_INS_ERR")"
    assert_eq "[$P] overdraft wrote nothing (ledger 0, ACC-A 100000)" "0:100000" "$(getv "${P}_INS_LEDGER"):$(getv "${P}_INS_A")"
    assert_eq "[$P] injected failure answers 500" "500" "$(getv "${P}_INJ_CODE")"
    assert_eq "[$P] injected failure error code" "injected_failure" "$(getv "${P}_INJ_ERR")"
    assert_eq "[$P] injected failure rolled back both balances" "1000000:1000000" "$(getv "${P}_INJ_A"):$(getv "${P}_INJ_B")"
    assert_eq "[$P] reconciliation ok after the injected failure" "true" "$(getv "${P}_INJ_RECON")"
    assert_eq "[$P] concurrent mixed: client total_ok" "true" "$(getv "${P}_MIX_TOTALOK")"
    assert_eq "[$P] concurrent mixed: reconciliation ok" "true" "$(getv "${P}_MIX_RECON")"
    assert_eq "[$P] concurrent mixed: committed + insufficient + try_again accounts for all 100" "100" "$(getv "${P}_MIX_ACCOUNTED")"
    assert_eq "[$P] OPTIMISTIC workload: total_ok and reconciliation ok" "true:true" "$(getv "${P}_OPT_TOTALOK"):$(getv "${P}_OPT_RECON")"
    assert_eq "[$P] PESSIMISTIC workload: total_ok and reconciliation ok" "true:true" "$(getv "${P}_PES_TOTALOK"):$(getv "${P}_PES_RECON")"
    assert_ge "[$P] SQL invariants: at least one *_ok check reported true" 1 "$(getv "${P}_SQLTRUE")"
    assert_eq "[$P] SQL invariants: no *_ok check is false" "0" "$(getv "${P}_SQLFALSE")"
  done
  assert_eq "default application mode restored" "ok" "$RESTORED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
