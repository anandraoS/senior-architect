#!/usr/bin/env bash
# Scenario ID      : S03-05
# Title            : Injected failure rolls back both legs - AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER
# Business impact  : A crash half way through a transfer (after the debit but before the credit, after both balances but before the
#                    ledger rows) must leave NO trace: no money gone, no half-written ledger. Customers lose trust the first time
#                    money disappears into the gap between two writes. All legs must live in ONE transaction.
# Prerequisites    : The application is already running IN LAB MODE: bash scripts/start.sh --lab
#                    (the failAt option exists only on POST /lab/transfers). Java 21, Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable or lab mode is off, the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-05   or   bash scenarios/S03-05.sh)
# Commands         : fixture_reset ; stats_reset
#                    POST /lab/transfers with "failAt":"AFTER_DEBIT" | "AFTER_CREDIT" | "AFTER_LEDGER"   (one request each)
#                    after each: both balances and the ledger entry count ; then the same Idempotency-Key WITHOUT failAt
#                    GET /audit/reconciliation, GET /admin/stats (injectedFailures), bash scripts/db.sh invariants
# Configuration key to change : the request field failAt (lab mode only; pocketbank.lab.enabled=true via start.sh --lab).
# Assertions       : 25 fixed assertions (5 per failure point = 15, then the injected-failure counter, reconciliation after the failures,
#                    the retry of the first key (code, replayed flag, both balances), final reconciliation, total, SQL invariants (2)).
# Predicted outcome (PREDICTED, not measured): every injected failure answers 500 injected_failure, both balances stay at 1000000 and the
#                    ledger stays empty (0 entries), the reconciliation stays ok, the injectedFailures counter is 3. The transfer row is
#                    rolled back too, so the SAME Idempotency-Key used without failAt now commits (201, replayed=false) and the balances
#                    become 950000 / 1050000.
# Diagnostic hypotheses: a changed balance after a failure means the legs are not in one transaction (JDBC autocommit, or the JPA flush
#                    outside the transaction); ledger entries > 0 with unchanged balances means the ledger insert is outside it;
#                    a replayed=true answer for the retried key means the transfers row survived the rollback.
# Fix              : keep debit, credit, transfers row and both ledger rows inside one TransactionTemplate callback; roll back on any exception.
# Rollback         : bash scripts/seed.sh resets the fixture.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 seconds.
# Production adaptation: add the same fault injection (feature flagged and never reachable from the public edge) to pre-production, and keep a
#                    reconciliation job: a failure path that was never tested is a failure path that will lose money.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-05 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it in lab mode with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
http_call "$BASE_URL/lab/persistence"
if [ "$HTTP_CODE" != "200" ]; then
  echo "S03-05 precondition failed: GET /lab/persistence answered HTTP $HTTP_CODE (lab mode is off)." >&2
  echo "  restart in lab mode with:  bash scripts/stop.sh ; bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
OUT="$(result_file S03-05)"
status=0
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-05 injected failure at AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER (persistence=$PERSISTENCE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up: one ordinary lab transfer pays the first-request costs, then the fixture is reset again
  lab_transfer "$(idem_key s0305-warm 1)" ACC-A ACC-B 100 '"gapMs":0'
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  stats_reset || { echo "stats reset failed"; exit 1; }

  # one failure point per round; results are stored as variables F_<n>_*
  n=0
  FIRST_KEY=""
  for POINT in AFTER_DEBIT AFTER_CREDIT AFTER_LEDGER; do
    n=$((n + 1))
    KEY="$(idem_key s0305-fail "$n")"
    if [ -z "$FIRST_KEY" ]; then FIRST_KEY="$KEY"; fi
    echo
    echo "-- failure point $POINT --"
    lab_transfer "$KEY" ACC-A ACC-B 50000 "\"failAt\":\"$POINT\""
    eval "F_${n}_CODE=\$HTTP_CODE"
    eval "F_${n}_ERR=\$(json_val \"\$HTTP_BODY\" error)"
    echo "HTTP $HTTP_CODE $HTTP_BODY"
    eval "F_${n}_A=\$(acct_balance ACC-A || true)"
    eval "F_${n}_B=\$(acct_balance ACC-B || true)"
    RC_BODY="$(api_get "$BASE_URL/audit/reconciliation")" || RC_BODY=""
    eval "F_${n}_LEDGER=\$(json_num \"\$RC_BODY\" ledgerEntries)"
    eval "echo \"balances: ACC-A=\$F_${n}_A ACC-B=\$F_${n}_B ledger entries=\$F_${n}_LEDGER\""
  done
  RECON_AFTER_FAILURES="$(reconcile_ok)" || true
  INJECTED="$(stat injectedFailures)" || true
  echo "reconcile_ok after the three failures: $RECON_AFTER_FAILURES ; injectedFailures counter: $INJECTED"

  echo
  echo "-- retry of the first key WITHOUT failAt (the failed attempt must not have consumed the key) --"
  lab_transfer "$FIRST_KEY" ACC-A ACC-B 50000 '"gapMs":0'
  RETRY_CODE="$HTTP_CODE"; RETRY_BODY="$HTTP_BODY"
  echo "retry: HTTP $RETRY_CODE $RETRY_BODY"
  A_FINAL="$(acct_balance ACC-A)" || true
  B_FINAL="$(acct_balance ACC-B)" || true
  RECON_FINAL="$(reconcile_ok)" || true
  TOTAL="$(total_balance)" || true
  echo "ACC-A=$A_FINAL ACC-B=$B_FINAL reconcile_ok=$RECON_FINAL total=$TOTAL"
  INVS="$(db_invariants 2>/dev/null || true)"
  echo "$INVS"

  echo
  echo "== Assertions =="
  n=1
  for POINT in AFTER_DEBIT AFTER_CREDIT AFTER_LEDGER; do
    assert_eq "[$POINT] answers 500" "500" "$(eval "printf '%s' \"\${F_${n}_CODE:-}\"")"
    assert_eq "[$POINT] error code is injected_failure" "injected_failure" "$(eval "printf '%s' \"\${F_${n}_ERR:-}\"")"
    assert_eq "[$POINT] ACC-A balance unchanged" "1000000" "$(eval "printf '%s' \"\${F_${n}_A:-}\"")"
    assert_eq "[$POINT] ACC-B balance unchanged" "1000000" "$(eval "printf '%s' \"\${F_${n}_B:-}\"")"
    assert_eq "[$POINT] ledger still empty (0 entries)" "0" "$(eval "printf '%s' \"\${F_${n}_LEDGER:-}\"")"
    n=$((n + 1))
  done
  assert_eq "injectedFailures counter is 3" "3" "$INJECTED"
  assert_eq "reconciliation ok after the three failures" "true" "$RECON_AFTER_FAILURES"
  assert_eq "retry of the first key answers 201 (key not consumed)" "201" "$RETRY_CODE"
  assert_eq "retry: replayed is false (the money moved now, once)" "false" "$(json_val "$RETRY_BODY" replayed)"
  assert_eq "after the retry: ACC-A 950000" "950000" "$A_FINAL"
  assert_eq "after the retry: ACC-B 1050000" "1050000" "$B_FINAL"
  assert_eq "final reconciliation ok" "true" "$RECON_FINAL"
  assert_eq "total balance is 2000000" "2000000" "$TOTAL"
  assert_contains "SQL invariants: every *_ok check is true" "$INVS" '_ok=true'
  assert_not_contains "SQL invariants: no *_ok check is false" "$INVS" '_ok=false'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
