#!/usr/bin/env bash
# Scenario ID      : S03-02
# Title            : 200 mixed transfers, 10 at a time, preserve the total (default strategy)
# Business impact  : On a busy evening thousands of customers pay each other at once, in both directions between the same pair of
#                    accounts. The bank must never create or destroy money: the sum of all balances stays INR 20,000.00, no balance goes
#                    negative, every transfer has its DEBIT and CREDIT, and the auditor's reconciliation says ok.
# Prerequisites    : The application is already running in its default mode: bash scripts/start.sh   (lab mode is fine too).
#                    Java 21 (TransferClient runs from target/classes; the first call may compile), Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-02   or   bash scenarios/S03-02.sh)
# Commands         : warm-up transfers, then fixture_reset (ACC-A 1000000, ACC-B 1000000)
#                    TransferClient --transfers 200 --concurrency 10 --mode mixed --amount 50000 --expected-total 2000000
#                    (concurrency 10 = the Hikari pool size, so no request can fail with db_busy because of pool queueing; all requests
#                    still contend for the same two account rows, in both directions; 17 section 8 item 79, same fix as item 71)
#                    GET /accounts, GET /audit/reconciliation, bash scripts/db.sh invariants
# Configuration key to change : pocketbank.transfer.strategy (start.sh --strategy), Hikari pool size (start.sh --pool N),
#                    pocketbank.retry.max-attempts (start.sh --max-attempts N).
# Assertions       : 11 fixed assertions (client total_ok, total balance, tally of 200, at least one commit, reconciliation, SQL
#                    invariants (two), no negative balance, ledger entries = 2 x committed, no unpaired transfer).
# Predicted outcome (PREDICTED, not measured): every transfer is committed (A to B and B to A at 50000 each leave both accounts far from
#                    zero), try_again and insufficient are 0, total_ok=true, total 2000000, reconciliation ok, ledger entries = 2 x committed.
#                    The assertions accept some insufficient/try_again outcomes: they only require that committed + insufficient + try_again
#                    accounts for all 200 requests (nothing lost, nothing duplicated).
# Diagnostic hypotheses: total <> 2000000 means a lost update (non-atomic read-modify-write); reconcile ok=false with total ok means the
#                    ledger and the projection diverged (INV-LEDGER); a tally below 200 means db_busy/deadline/other answers (pool too
#                    small or a slow statement). Evidence: the client counters printed below and 'bash scripts/db.sh invariants'.
# Fix              : n/a (verifies the intended behaviour; the correct implementation is the conditional UPDATE with ordered locks).
# Rollback         : fixture_reset at the start; bash scripts/seed.sh resets it again.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 20 seconds (more when the lab tools must be compiled first).
# Production adaptation: apply the same invariant checks continuously in production (sum of balances against the opening balances), and
#                    load-test with opposite-direction traffic, because that is where lock ordering mistakes show up.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-02 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-02)"
status=0
# kvn <text> <key>: the value as an unsigned integer, 0 when absent or not a number (safe inside $(( )) under set -e).
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-02 200 mixed transfers (10 threads = pool size, A to B and B to A, 50000 minor units each) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up (class loading, first connections, JIT) BEFORE the concurrent burst; the reset below discards its effect.
  w=1
  while [ "$w" -le 5 ]; do
    transfer_as "$(idem_key s0302-warm "$w")" ACC-A ACC-B 100
    w=$((w + 1))
  done
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }

  echo
  echo "-- step 1: the concurrent burst --"
  CLIENT_OUT="$(run_client --base "$BASE_URL" --transfers 200 --concurrency 10 --mode mixed --accounts 2 --amount 50000 \
    --seed 302 --key-prefix "s0302-$RUN_ID" --expected-total 2000000)" || true
  echo "$CLIENT_OUT"

  echo
  echo "-- step 2: state after the burst --"
  ACCOUNTS="$(api_get "$BASE_URL/accounts")" || ACCOUNTS=""
  echo "accounts: $ACCOUNTS"
  RECON="$(api_get "$BASE_URL/audit/reconciliation")" || RECON=""
  echo "reconciliation: $RECON"
  RECON_OK="$(reconcile_ok)" || true
  TOTAL="$(total_balance)" || true
  echo "reconcile_ok=$RECON_OK total_balance=$TOTAL"
  INVS="$(db_invariants 2>/dev/null || true)"
  echo "$INVS"
  COMMITTED="$(kvn "$CLIENT_OUT" committed)"
  INSUFFICIENT="$(kvn "$CLIENT_OUT" insufficient)"
  TRY_AGAIN="$(kvn "$CLIENT_OUT" try_again)"
  ACCOUNTED=$((COMMITTED + INSUFFICIENT + TRY_AGAIN))
  echo "committed=$COMMITTED insufficient=$INSUFFICIENT try_again=$TRY_AGAIN accounted=$ACCOUNTED of 200"

  echo
  echo "== Assertions =="
  assert_eq "client: total_ok (total balance equals the expected 2000000)" "true" "$(kv "$CLIENT_OUT" total_ok)"
  assert_eq "client: total_balance_minor" "2000000" "$(kv "$CLIENT_OUT" total_balance_minor)"
  assert_eq "committed + insufficient + try_again accounts for all 200 requests" "200" "$ACCOUNTED"
  assert_ge "at least one transfer committed" 1 "$COMMITTED"
  assert_eq "GET /accounts total (sum of balances)" "2000000" "$TOTAL"
  assert_eq "reconciliation ok" "true" "$RECON_OK"
  assert_not_contains "no negative balance" "$ACCOUNTS" '"balanceMinor":-'
  assert_eq "ledger entries = 2 x committed (one DEBIT and one CREDIT each)" "$((COMMITTED * 2))" "$(json_num "$RECON" ledgerEntries)"
  assert_eq "no unpaired transfer (INV-PAIRED)" "0" "$(json_num "$RECON" unpairedTransfers)"
  assert_contains "SQL invariants: every *_ok check is true" "$INVS" '_ok=true'
  assert_not_contains "SQL invariants: no *_ok check is false" "$INVS" '_ok=false'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
