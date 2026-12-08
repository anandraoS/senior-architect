#!/usr/bin/env bash
# Scenario ID      : S06-01
# Title            : The standard transfer gives the same result in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Asha Rao (ACC-A) sends INR 100.00 to Bala Iyer (ACC-B). Whatever architecture a team picks (layered, clean, hexagonal,
#                    onion), the customer must see the same money movement: 1000.00 and 1000.00 before, 900.00 and 1100.00 after, the bank
#                    total unchanged at 2000.00, an audit that says "balanced", and a ledger with one DEBIT on the sender and one CREDIT on the
#                    receiver. This scenario drives the SAME HTTP calls against four independent applications and compares the outcomes.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and a running PostgreSQL (bash scripts/db-up.sh), because the
#                    layered variant supports only the jdbc adapter (brief section 1, ADR-003); clean, hexagonal and onion run with memory.
#                    Ports 20601..20604 free. The scenario starts the four variants itself (bash scripts/start.sh --variant V --lab, through
#                    start_variant) and stops them again in its EXIT trap, also on failure or Ctrl-C. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-01   or   bash scenarios/S06-01.sh)
# Commands         : start_variant V (x4) ; per variant: lab_reset ; GET /api/v1/accounts/{id} ; POST /api/v1/transfers (ACC-A to ACC-B, 10000) ;
#                    GET /api/v1/accounts/{id} ; GET /api/v1/audit/summary ; GET /api/v1/accounts/{id}/ledger
# Configuration key to change : pocketbank.persistence (jdbc|memory) per variant; the transfer amount (10000 minor units) in this script.
# Assertions       : 58 fixed assertions = 4 variants x 13 + 6 parity assertions. Per variant (13): before ACC-A 100000 (1), before ACC-B 100000
#                    (1), transfer answers 201 (1), transferId is TRF-000001 after the reset (1), status COMPLETED (1), after ACC-A 90000 (1),
#                    after ACC-B 110000 (1), total of both accounts 200000 (1), audit balanced true (1), audit transfers 1 (1), audit
#                    ledgerEntries 2 (1), ACC-A ledger has exactly one DEBIT (1), ACC-B ledger has exactly one CREDIT (1). Parity (6): for each of
#                    the three variants after the first, the transfer signature (status, amount, both balances, id) equals the first variant's (1)
#                    and the audit body equals the first variant's (1).
# Predicted outcome (PREDICTED, not measured): all four variants answer 201 with transferId TRF-000001, balances 90000 and 110000, audit
#                    {"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":1,"ledgerEntries":2}.
# Diagnostic hypotheses: a variant start failure means a missing jar (bash scripts/build.sh all) or a busy port; transferId other than TRF-000001
#                    means /lab/reset did not restart the sequence; ledger counts of 0 mean the ledger entries were not written in the same
#                    unit of work; a parity failure names the first variant that differs: compare its TransferService/Interactor/Policy code.
# Fix              : keep the transfer rules in one place per variant and the contract (brief section 3) identical; re-run the contract suite.
# Rollback         : n/a (the lab reset restores the fixture; nothing outside .run/ is written).
# Cleanup          : the trap stops every variant this scenario started (stop_variant). Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts).
# Production adaptation: run the same black-box calls against each candidate service in a staging environment before a migration between styles.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-01 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-01)"
status=0
# count_of <text> <extended regex>: number of matches, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
{
  STARTED=""
  # begin_variant <V> [persistence]: stop a leftover instance, remember it for the trap, start it (lab mode on).
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S06-01 the standard transfer on all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done
  set -- $VARIANTS
  FIRST_V="$1"
  FIRST_SIG=""
  FIRST_AUDIT=""

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V --"
    lab_reset "$V"
    B_A="$(balance "$V" ACC-A || true)"
    B_B="$(balance "$V" ACC-B || true)"
    echo "before: ACC-A=${B_A:-?} ACC-B=${B_B:-?}"
    transfer "$V" "$(idem_key s0601 "$N")" ACC-A ACC-B 10000
    T_CODE="$HTTP_CODE"
    T_BODY="$HTTP_BODY"
    T_ID="$(json_val "$T_BODY" transferId)"
    T_STATUS="$(json_val "$T_BODY" status)"
    echo "transfer: HTTP $T_CODE $T_BODY"
    A_A="$(balance "$V" ACC-A || true)"
    A_B="$(balance "$V" ACC-B || true)"
    echo "after : ACC-A=${A_A:-?} ACC-B=${A_B:-?}"
    if is_int "$A_A" && is_int "$A_B"; then TOTAL=$((A_A + A_B)); else TOTAL=""; fi
    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    echo "audit : $AUD_BODY"
    api "$V" GET /api/v1/accounts/ACC-A/ledger
    L_DEBIT="$(count_of "$HTTP_BODY" '"direction" *: *"DEBIT"')"
    echo "ledger ACC-A: $HTTP_BODY"
    api "$V" GET /api/v1/accounts/ACC-B/ledger
    L_CREDIT="$(count_of "$HTTP_BODY" '"direction" *: *"CREDIT"')"
    echo "ledger ACC-B: $HTTP_BODY"
    SIG="$T_CODE|$T_STATUS|$(json_val "$T_BODY" amountMinor)|$(json_val "$T_BODY" fromBalanceMinor)|$(json_val "$T_BODY" toBalanceMinor)|$T_ID"

    assert_eq "$V: before, ACC-A balance" "100000" "$B_A"
    assert_eq "$V: before, ACC-B balance" "100000" "$B_B"
    assert_eq "$V: the transfer answers 201" "201" "$T_CODE"
    assert_eq "$V: transferId after a lab reset" "TRF-000001" "$T_ID"
    assert_eq "$V: transfer status" "COMPLETED" "$T_STATUS"
    assert_eq "$V: after, ACC-A balance" "90000" "$A_A"
    assert_eq "$V: after, ACC-B balance" "110000" "$A_B"
    assert_eq "$V: the total of both accounts is unchanged" "200000" "$TOTAL"
    assert_eq "$V: audit says balanced" "true" "$(json_val "$AUD_BODY" balanced)"
    assert_eq "$V: audit counts one transfer" "1" "$(json_val "$AUD_BODY" transfers)"
    assert_eq "$V: audit counts two ledger entries" "2" "$(json_val "$AUD_BODY" ledgerEntries)"
    assert_eq "$V: the ACC-A ledger has exactly one DEBIT" "1" "$L_DEBIT"
    assert_eq "$V: the ACC-B ledger has exactly one CREDIT" "1" "$L_CREDIT"
    if [ "$V" = "$FIRST_V" ]; then
      FIRST_SIG="$SIG"
      FIRST_AUDIT="$AUD_BODY"
    else
      assert_eq "$V: transfer signature equals $FIRST_V" "$FIRST_SIG" "$SIG"
      assert_eq "$V: audit body equals $FIRST_V" "$FIRST_AUDIT" "$AUD_BODY"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
