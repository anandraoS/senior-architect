#!/usr/bin/env bash
# Scenario ID      : S03-04
# Title            : Insufficient funds - 30 transfers of 50000 (10 at a time) from an account holding 100000
# Business impact  : Thirty payments arrive at the same instant against an account that can pay only two of them. The bank must pay
#                    exactly two, refuse the other 28 cleanly (422 insufficient_funds, nothing written) and never let the balance go
#                    below zero, even for a moment. Letting a third payment through is an overdraft the bank never agreed to.
# Prerequisites    : The application is already running in its default mode: bash scripts/start.sh   (lab mode is fine too).
#                    Java 21 (TransferClient), Docker, Maven, ports 20301/20302 free.
#                    If the application is not reachable the scenario prints how to start it and exits with status 2.
#                    The SQL-invariant assertions (db_invariants) read the PostgreSQL tables, so they need the persistence adapter jdbc or jpa (not mongo).
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-04   or   bash scenarios/S03-04.sh)
# Commands         : fixture_reset 100000 2   (ACC-A 100000, ACC-B 100000: INR 1,000.00 each)
#                    TransferClient --transfers 30 --concurrency 10 --mode same-direction --amount 50000 --expected-total 200000
#                    (concurrency 10 = the Hikari pool size, so no request can fail with db_busy because of pool queueing; the 30
#                    requests still contend for the same account row, 10 at a time, which is what the scenario is about)
#                    one more sequential transfer of 50000 (must be refused), GET /audit/reconciliation, bash scripts/db.sh invariants
# Configuration key to change : the conditional UPDATE (balance_minor >= :amount) in the engine; Hikari pool size (start.sh --pool N).
# Assertions       : 15 fixed assertions (committed = 2, insufficient = 28, balances, total, ledger entries, reconciliation,
#                    SQL invariants, the sequential refusal and its error body).
# Predicted outcome (PREDICTED, not measured): exactly 2 transfers commit (201), 28 get 422 insufficient_funds, ACC-A ends at 0 and ACC-B at
#                    200000, ledger entries = 4, reconciliation ok, the extra sequential transfer is also 422 and changes nothing.
#                    The balance can never be observed below zero because the funds check and the debit are ONE conditional statement.
# Diagnostic hypotheses: committed > 2 means the funds check is separate from the debit (check-then-act race); committed < 2 means a valid
#                    transfer was rejected (pool exhaustion shows up as db_busy in the client counters, not as insufficient).
# Fix              : n/a (verifies the intended behaviour; the defect would be a read followed by a write instead of the conditional UPDATE).
# Rollback         : bash scripts/seed.sh resets the fixture to the default balances.
# Cleanup          : no application restart; the trap kills leftover background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 seconds.
# Production adaptation: always make "enough money?" and "take the money" one atomic statement or hold a lock across both; map the refusal to a
#                    stable error code (insufficient_funds) so clients can show the right message and never retry it.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-04 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-04)"
status=0
kvn() { local v; v="$(kv "$1" "$2")"; if is_uint "$v"; then printf '%s' "$v"; else printf '0'; fi; }
{
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-04 insufficient funds: 30 transfers of 50000 from ACC-A (balance 100000), 10 at a time =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  # warm-up (tiny transfers), then the real fixture for this scenario
  w=1
  while [ "$w" -le 5 ]; do
    transfer_as "$(idem_key s0304-warm "$w")" ACC-A ACC-B 10
    w=$((w + 1))
  done
  fixture_reset 100000 2 >/dev/null || { echo "fixture reset (100000, 2 accounts) failed"; exit 1; }
  echo "ACC-A before: $(acct_balance ACC-A || true)   ACC-B before: $(acct_balance ACC-B || true)"

  echo
  echo "-- step 1: 30 transfers of 50000, all ACC-A to ACC-B, 10 at a time (concurrency = pool size 10, so a refusal can only be a business refusal, not a pool timeout) --"
  CLIENT_OUT="$(run_client --base "$BASE_URL" --transfers 30 --concurrency 10 --mode same-direction --accounts 2 --amount 50000 \
    --seed 304 --key-prefix "s0304-$RUN_ID" --expected-total 200000)" || true
  echo "$CLIENT_OUT"
  A_BAL="$(acct_balance ACC-A)" || true
  B_BAL="$(acct_balance ACC-B)" || true
  TOTAL="$(total_balance)" || true
  echo "ACC-A=$A_BAL ACC-B=$B_BAL total=$TOTAL"
  RECON1="$(api_get "$BASE_URL/audit/reconciliation")" || RECON1=""

  echo
  echo "-- step 2: one more sequential transfer (must be refused, nothing written) --"
  transfer_as "$(idem_key s0304-late 1)" ACC-A ACC-B 50000
  L_CODE="$HTTP_CODE"; L_BODY="$HTTP_BODY"
  echo "late transfer: HTTP $L_CODE $L_BODY"
  A_BAL2="$(acct_balance ACC-A)" || true
  RECON2="$(api_get "$BASE_URL/audit/reconciliation")" || RECON2=""
  RECON_OK="$(reconcile_ok)" || true
  echo "reconciliation: $RECON2"
  INVS="$(db_invariants 2>/dev/null || true)"
  echo "$INVS"

  echo
  echo "== Assertions =="
  assert_eq "exactly 2 transfers committed" "2" "$(kv "$CLIENT_OUT" committed)"
  assert_eq "28 transfers refused with insufficient funds (422)" "28" "$(kv "$CLIENT_OUT" insufficient)"
  assert_eq "no try_again answers" "0" "$(kvn "$CLIENT_OUT" try_again)"
  assert_eq "client: total_ok (sum of balances is 200000)" "true" "$(kv "$CLIENT_OUT" total_ok)"
  assert_eq "ACC-A ends at 0 (never below zero)" "0" "$A_BAL"
  assert_eq "ACC-B ends at 200000" "200000" "$B_BAL"
  assert_eq "total balance unchanged" "200000" "$TOTAL"
  assert_eq "ledger entries = 4 (two committed transfers, two entries each)" "4" "$(json_num "$RECON1" ledgerEntries)"
  assert_eq "late transfer answers 422" "422" "$L_CODE"
  assert_eq "late transfer error code" "insufficient_funds" "$(json_val "$L_BODY" error)"
  assert_eq "late transfer changed nothing: ACC-A still 0" "0" "$A_BAL2"
  assert_eq "refusals wrote nothing: ledger entries still 4" "4" "$(json_num "$RECON2" ledgerEntries)"
  assert_eq "reconciliation ok" "true" "$RECON_OK"
  assert_contains "SQL invariants: every *_ok check is true" "$INVS" '_ok=true'
  assert_not_contains "SQL invariants: no *_ok check is false" "$INVS" '_ok=false'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
