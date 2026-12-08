#!/usr/bin/env bash
# Scenario ID      : S03-01
# Title            : Healthy transfer - INR 500.00 from Asha to Bala, ledger, idempotent replay, reconciliation
# Business impact  : The most basic promise of a bank: money leaves one account and arrives in the other, exactly once, with a
#                    ledger trail the auditor can read. A customer who taps "pay" twice (or whose phone retries after a dropped
#                    connection) must not be charged twice. If this scenario fails, nothing else in the week can be trusted.
# Prerequisites    : The application is already running in its default mode: bash scripts/start.sh   (lab mode is fine too).
#                    Java 21, Docker with the compose plugin, Maven (the first start builds), ports 20301 and 20302 free.
#                    If the application is not reachable the scenario prints how to start it and exits with status 2.
# Working directory: week-03   (run: bash scripts/run-scenario.sh S03-01   or   bash scenarios/S03-01.sh)
# Commands         : POST /admin/fixture/reset (through fixture_reset)   -> ACC-A 1000000, ACC-B 1000000 (minor units, paise)
#                    POST /transfers  Idempotency-Key K  {"from":"ACC-A","to":"ACC-B","amountMinor":50000}
#                    GET /accounts/ACC-A/ledger, GET /accounts/ACC-B/ledger, GET /audit/reconciliation
#                    POST /transfers  with the SAME key and body (the replay)
# Configuration key to change : none (default strategy pocketbank.transfer.strategy=CONDITIONAL_UPDATE).
# Assertions       : 25 fixed assertions (HTTP codes, JSON fields, balances, ledger direction counts, replay, reconciliation).
# Predicted outcome (PREDICTED, not measured): first call 201 replayed=false attempts=1, balances 950000 / 1050000 (INR 9,500.00 /
#                    10,500.00); ACC-A ledger holds one DEBIT of 50000, ACC-B ledger one CREDIT of 50000; the replay is 200 with
#                    replayed=true and the SAME transferId, balances unchanged, 2 ledger entries in total; reconciliation ok=true and
#                    the total stays 2000000 (INR 20,000.00).
# Diagnostic hypotheses: balances changed by the replay means the idempotency key is not unique-constrained (INV-ONCE); a missing
#                    CREDIT or DEBIT means the ledger insert is outside the transaction (INV-PAIRED); total <> 2000000 means one leg
#                    of the money movement was lost (INV-TOTAL). Evidence: the ledger bodies and the reconciliation body printed below.
# Fix              : n/a (this scenario verifies the intended behaviour; defects would be fixed in the engine behind TransferEngine).
# Rollback         : the scenario resets the fixture first; bash scripts/seed.sh resets it again at any time.
# Cleanup          : no application restart; background jobs (none here) are killed by the trap. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 seconds.
# Production adaptation: put the Idempotency-Key on every money-moving call, keep the key store durable and unique-constrained, and run the
#                    reconciliation as a scheduled job that pages on any drift.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd docker
refresh_urls
if ! wait_ready 10; then
  echo "S03-01 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S03-01)"
status=0
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell where BG_PIDS is visible).
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S03-01 healthy transfer: ACC-A to ACC-B, INR 500.00 = 50000 minor units =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  fixture_reset >/dev/null || { echo "fixture reset failed"; exit 1; }
  ACCOUNTS0="$(api_get "$BASE_URL/accounts")" || ACCOUNTS0=""
  echo "accounts before: $ACCOUNTS0"

  echo
  echo "-- step 1: the transfer --"
  KEY="$(idem_key s0301-pay 1)"
  transfer_as "$KEY" ACC-A ACC-B 50000
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"
  echo "transfer: HTTP $T_CODE $T_BODY"
  A_BAL="$(acct_balance ACC-A)" || true
  B_BAL="$(acct_balance ACC-B)" || true
  echo "balances after: ACC-A=$A_BAL ACC-B=$B_BAL"
  LEDGER_A="$(api_get "$BASE_URL/accounts/ACC-A/ledger?limit=20")" || LEDGER_A=""
  LEDGER_B="$(api_get "$BASE_URL/accounts/ACC-B/ledger?limit=20")" || LEDGER_B=""
  echo "ledger ACC-A: $LEDGER_A"
  echo "ledger ACC-B: $LEDGER_B"

  echo
  echo "-- step 2: the replay (same key, same body) --"
  transfer_as "$KEY" ACC-A ACC-B 50000
  R_CODE="$HTTP_CODE"; R_BODY="$HTTP_BODY"
  echo "replay: HTTP $R_CODE $R_BODY"
  A_BAL2="$(acct_balance ACC-A)" || true
  B_BAL2="$(acct_balance ACC-B)" || true
  echo "balances after the replay: ACC-A=$A_BAL2 ACC-B=$B_BAL2"

  echo
  echo "-- step 3: reconciliation --"
  RECON="$(api_get "$BASE_URL/audit/reconciliation")" || RECON=""
  echo "reconciliation: $RECON"
  RECON_OK="$(reconcile_ok)" || true
  TOTAL="$(total_balance)" || true
  echo "reconcile_ok=$RECON_OK total_balance=$TOTAL"

  echo
  echo "== Assertions =="
  assert_eq "fixture: both accounts open at 1000000" "2" "$(count_of "$ACCOUNTS0" '"balanceMinor":1000000')"
  assert_eq "transfer answers 201" "201" "$T_CODE"
  assert_eq "transfer: replayed is false" "false" "$(json_val "$T_BODY" replayed)"
  assert_eq "transfer: one attempt" "1" "$(json_num "$T_BODY" attempts)"
  assert_eq "transfer: amountMinor echoed" "50000" "$(json_num "$T_BODY" amountMinor)"
  assert_eq "transfer: fromBalanceMinor" "950000" "$(json_num "$T_BODY" fromBalanceMinor)"
  assert_eq "transfer: toBalanceMinor" "1050000" "$(json_num "$T_BODY" toBalanceMinor)"
  assert_contains "transfer: transferId is a UUID" "$T_BODY" '"transferId":"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}"'
  assert_eq "ACC-A balance is INR 9,500.00" "950000" "$A_BAL"
  assert_eq "ACC-B balance is INR 10,500.00" "1050000" "$B_BAL"
  assert_eq "ACC-A ledger: exactly one DEBIT" "1" "$(count_of "$LEDGER_A" '"direction":"DEBIT"')"
  assert_eq "ACC-A ledger: no CREDIT" "0" "$(count_of "$LEDGER_A" '"direction":"CREDIT"')"
  assert_eq "ACC-A ledger: DEBIT amount" "50000" "$(json_num "$LEDGER_A" amountMinor)"
  assert_eq "ACC-A ledger: balance after the debit" "950000" "$(json_num "$LEDGER_A" balanceAfterMinor)"
  assert_eq "ACC-B ledger: exactly one CREDIT" "1" "$(count_of "$LEDGER_B" '"direction":"CREDIT"')"
  assert_eq "ACC-B ledger: no DEBIT" "0" "$(count_of "$LEDGER_B" '"direction":"DEBIT"')"
  assert_eq "ACC-B ledger: balance after the credit" "1050000" "$(json_num "$LEDGER_B" balanceAfterMinor)"
  assert_eq "replay answers 200" "200" "$R_CODE"
  assert_eq "replay: replayed is true" "true" "$(json_val "$R_BODY" replayed)"
  assert_eq "replay: same transferId as the first call" "$(json_val "$T_BODY" transferId)" "$(json_val "$R_BODY" transferId)"
  assert_eq "replay moved no money: ACC-A" "950000" "$A_BAL2"
  assert_eq "replay moved no money: ACC-B" "1050000" "$B_BAL2"
  assert_eq "reconciliation ok" "true" "$RECON_OK"
  assert_eq "total balance is INR 20,000.00" "2000000" "$TOTAL"
  assert_eq "ledger holds exactly 2 entries (one pair)" "2" "$(json_num "$RECON" ledgerEntries)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
