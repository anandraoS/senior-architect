#!/usr/bin/env bash
# Scenario ID      : S06-02
# Title            : A failure in the middle of a transfer leaves no trace, in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : If the system fails after taking INR 100.00 from Asha but before giving it to Bala (or after both sides were written but
#                    before the commit), the bank must not lose or invent money and must not leave half a transfer behind. Each architecture
#                    puts the transaction boundary in a different place (service annotation, use case port, decorator, unit of work); the
#                    customer-visible result must be the same: HTTP 500 transfer_failed, both balances unchanged, no transfer, no ledger
#                    entry, and a retry with the SAME idempotency key (after the failure is cleared) succeeds.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all), a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant supports only jdbc; clean, hexagonal and onion run with memory (snapshot rollback). Ports 20601..20604
#                    free. The scenario starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-02   or   bash scenarios/S06-02.sh)
# Commands         : start_variant V (x4) ; per variant and per failure point (AFTER_DEBIT, AFTER_CREDIT): lab_reset ; lab_failure V AT ;
#                    POST /api/v1/transfers ; GET /api/v1/accounts/{id} ; GET /api/v1/transfers/TRF-000001 ; GET /api/v1/audit/summary ;
#                    lab_failure V NONE ; POST /api/v1/transfers (same key) ; GET /api/v1/accounts/{id}
# Configuration key to change : the FaultPoint seam (ADR-011), POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT.
# Assertions       : 88 fixed assertions = 4 variants x 2 failure points x 11. Per run (11): the failed transfer answers 500 (1), error code
#                    transfer_failed (1), the body shows no exception class, package or file name (1), ACC-A still 100000 (1), ACC-B still
#                    100000 (1), GET /api/v1/transfers/TRF-000001 answers 404 (1), audit transfers 0 (1), audit ledgerEntries 0 (1), the retry
#                    with the same key after NONE answers 201 (1), then ACC-A 90000 (1) and ACC-B 110000 (1).
# Predicted outcome (PREDICTED, not measured): every variant rolls back completely at both points (memory: snapshot restore; jdbc: database
#                    transaction); the retry succeeds because the key was rolled back together with the transfer.
# Diagnostic hypotheses: balances changed after the 500 means the exception was swallowed inside the transaction scope or the snapshot was not
#                    restored; ledgerEntries above 0 with unchanged balances means the ledger write sits outside the unit of work; a retry that
#                    answers 200 or 422 means the idempotency key survived the rollback; an exception name in the body is a mapping defect.
# Fix              : let the exception propagate out of the transaction scope, map it once in the web layer to transfer_failed, and keep the
#                    idempotency record inside the same transaction as the money movement.
# Rollback         : n/a (the lab reset restores the fixture; the failure point is set back to NONE by each run and by the reset).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts).
# Production adaptation: fault injection at named seams in a staging environment, plus a database-level test that kills the connection mid-transaction.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-02 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-02)"
status=0
{
  STARTED=""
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
  echo "== S06-02 rollback on an injected failure, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done

  N=0
  for V in $VARIANTS; do
    for AT in AFTER_DEBIT AFTER_CREDIT; do
      N=$((N + 1))
      echo
      echo "-- step 2.$N: $V, failure at $AT --"
      lab_reset "$V"
      lab_failure "$V" "$AT"
      KEY="$(idem_key s0602 "$N")"
      transfer "$V" "$KEY" ACC-A ACC-B 10000
      F_CODE="$HTTP_CODE"
      F_BODY="$HTTP_BODY"
      echo "failed transfer: HTTP $F_CODE $F_BODY"
      R_A="$(balance "$V" ACC-A || true)"
      R_B="$(balance "$V" ACC-B || true)"
      echo "balances after the failure: ACC-A=${R_A:-?} ACC-B=${R_B:-?}"
      api "$V" GET /api/v1/transfers/TRF-000001
      L_CODE="$HTTP_CODE"
      api "$V" GET /api/v1/audit/summary
      AUD_BODY="$HTTP_BODY"
      echo "audit after the failure: $AUD_BODY"
      lab_failure "$V" NONE
      transfer "$V" "$KEY" ACC-A ACC-B 10000
      Y_CODE="$HTTP_CODE"
      echo "retry with the same key: HTTP $Y_CODE $HTTP_BODY"
      Y_A="$(balance "$V" ACC-A || true)"
      Y_B="$(balance "$V" ACC-B || true)"
      echo "balances after the retry: ACC-A=${Y_A:-?} ACC-B=${Y_B:-?}"

      assert_eq "$V/$AT: the failed transfer answers 500" "500" "$F_CODE"
      assert_eq "$V/$AT: error code" "transfer_failed" "$(json_val "$F_BODY" error)"
      assert_not_contains "$V/$AT: the body shows no exception class or file name" "$F_BODY" 'Exception|com\.senior|\.java'
      assert_eq "$V/$AT: ACC-A is unchanged" "100000" "$R_A"
      assert_eq "$V/$AT: ACC-B is unchanged" "100000" "$R_B"
      assert_eq "$V/$AT: no transfer row exists (TRF-000001 answers 404)" "404" "$L_CODE"
      assert_eq "$V/$AT: audit counts no transfer" "0" "$(json_val "$AUD_BODY" transfers)"
      assert_eq "$V/$AT: audit counts no ledger entry" "0" "$(json_val "$AUD_BODY" ledgerEntries)"
      assert_eq "$V/$AT: the retry with the same key answers 201" "201" "$Y_CODE"
      assert_eq "$V/$AT: after the retry ACC-A" "90000" "$Y_A"
      assert_eq "$V/$AT: after the retry ACC-B" "110000" "$Y_B"
    done
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
