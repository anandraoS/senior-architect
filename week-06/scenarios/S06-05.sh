#!/usr/bin/env bash
# Scenario ID      : S06-05
# Title            : A real PostgreSQL transaction rolls back, in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The memory adapter proves the idea; the database proves the promise. With persistence=jdbc each variant must move the money
#                    in ONE database transaction: an exception after the debit or after the credit must roll back rows in accounts, transfers
#                    and ledger_entries together, and a restart of the application must find the committed transfer still there. The four
#                    architectures put the transaction boundary in different places (declarative @Transactional, TransactionBoundary port,
#                    decorator, UnitOfWork), the database result must be identical.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all) and PostgreSQL running (bash scripts/db-up.sh: Compose project
#                    pocketbank-w06 on 127.0.0.1:20605, password generated into .run/db-password and passed to the JVM only through the
#                    environment variable PB_DB_PASSWORD by start.sh). Ports 20601..20604 free. Without the database the scenario exits with status 2.
#                    The scenario starts ONE variant at a time with --persistence jdbc --lab, restarts it once, and stops it again.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-05   or   bash scenarios/S06-05.sh)
# Commands         : per variant: start_variant V jdbc ; lab_reset ; POST /api/v1/transfers ; lab_failure AFTER_DEBIT ; POST ; lab_failure
#                    AFTER_CREDIT ; POST ; lab_failure NONE ; GET /api/v1/audit/summary ; GET /lab/info ; stop_variant V ; start_variant V jdbc ;
#                    GET /api/v1/accounts/{id} ; GET /api/v1/transfers/TRF-000001 ; GET /api/v1/audit/summary
# Configuration key to change : pocketbank.persistence=jdbc, the JDBC URL parameter currentSchema (pb_<variant>), the role pocketbank_app.
# Assertions       : 72 fixed assertions = 4 variants x 18. Per variant (18): transfer answers 201 (1), ACC-A 90000 (1), ACC-B 110000 (1); failure
#                    AFTER_DEBIT: 500 (1), error transfer_failed (1), ACC-A 90000 (1), ACC-B 110000 (1); failure AFTER_CREDIT: 500 (1), error
#                    transfer_failed (1), ACC-A 90000 (1), ACC-B 110000 (1); audit balanced true (1) and transfers 1 (1); /lab/info persistence
#                    jdbc (1); after a restart of the variant (no lab reset): ACC-A 90000 (1), ACC-B 110000 (1), GET /api/v1/transfers/TRF-000001
#                    answers 200 (1), audit transfers still 1 (1).
# Predicted outcome (PREDICTED, not measured): the database holds exactly one transfer and two ledger entries; both injected failures leave the
#                    balances at 90000 and 110000; the data survives the restart because the schema script is idempotent and the fixture is only
#                    inserted when missing.
# Diagnostic hypotheses: a start failure means the database is not up, the password file is missing or the role cannot create its schema objects;
#                    balances changed after a 500 means the transaction did not span both account updates (a second connection, or the exception
#                    was caught inside the transactional method); data missing after the restart means the startup initializer re-seeded the
#                    fixture unconditionally.
# Fix              : one transaction around lock, check, both updates, transfer row and ledger rows; seed the fixture with insert-if-missing only.
# Rollback         : n/a (the lab reset restores the fixture rows; bash scripts/db-down.sh removes the database).
# Cleanup          : the trap stops the variant in flight. The database keeps running; stop it with bash scripts/db-down.sh when finished.
# Expected runtime (ESTIMATE): 2 to 4 minutes (eight JVM starts).
# Production adaptation: run the same checks against a managed PostgreSQL of the same major version and kill the connection mid-transaction as well.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-05 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-05)"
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
  echo "== S06-05 PostgreSQL run: transfer, rollback, restart, audit =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step $N: $V with --persistence jdbc --"
    begin_variant "$V" jdbc
    lab_reset "$V"
    transfer "$V" "$(idem_key s0605 "$((N * 10 + 1))")" ACC-A ACC-B 10000
    T_CODE="$HTTP_CODE"
    echo "transfer: HTTP $T_CODE $HTTP_BODY"
    T_A="$(balance "$V" ACC-A || true)"
    T_B="$(balance "$V" ACC-B || true)"

    lab_failure "$V" AFTER_DEBIT
    transfer "$V" "$(idem_key s0605 "$((N * 10 + 2))")" ACC-A ACC-B 10000
    D_CODE="$HTTP_CODE"
    D_ERR="$(json_val "$HTTP_BODY" error)"
    echo "AFTER_DEBIT : HTTP $D_CODE error=${D_ERR:-?}"
    D_A="$(balance "$V" ACC-A || true)"
    D_B="$(balance "$V" ACC-B || true)"

    lab_failure "$V" AFTER_CREDIT
    transfer "$V" "$(idem_key s0605 "$((N * 10 + 3))")" ACC-A ACC-B 10000
    C_CODE="$HTTP_CODE"
    C_ERR="$(json_val "$HTTP_BODY" error)"
    echo "AFTER_CREDIT: HTTP $C_CODE error=${C_ERR:-?}"
    C_A="$(balance "$V" ACC-A || true)"
    C_B="$(balance "$V" ACC-B || true)"

    lab_failure "$V" NONE
    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    echo "audit: $AUD_BODY"
    api "$V" GET /lab/info
    INFO_PERSISTENCE="$(json_val "$HTTP_BODY" persistence)"
    echo "lab info: $HTTP_BODY"

    echo "restarting $V (no lab reset: the data must survive)"
    stop_variant "$V" >/dev/null 2>&1 || true
    start_variant "$V" jdbc || { echo "restart of $V failed (see .run/$V.log)"; exit 1; }
    S_A="$(balance "$V" ACC-A || true)"
    S_B="$(balance "$V" ACC-B || true)"
    api "$V" GET /api/v1/transfers/TRF-000001
    S_CODE="$HTTP_CODE"
    api "$V" GET /api/v1/audit/summary
    S_AUD="$HTTP_BODY"
    echo "after restart: ACC-A=${S_A:-?} ACC-B=${S_B:-?} transfer lookup HTTP $S_CODE audit $S_AUD"

    assert_eq "$V: the transfer answers 201" "201" "$T_CODE"
    assert_eq "$V: ACC-A after the transfer" "90000" "$T_A"
    assert_eq "$V: ACC-B after the transfer" "110000" "$T_B"
    assert_eq "$V: AFTER_DEBIT answers 500" "500" "$D_CODE"
    assert_eq "$V: AFTER_DEBIT error code" "transfer_failed" "$D_ERR"
    assert_eq "$V: AFTER_DEBIT left ACC-A at 90000 (database rollback)" "90000" "$D_A"
    assert_eq "$V: AFTER_DEBIT left ACC-B at 110000 (database rollback)" "110000" "$D_B"
    assert_eq "$V: AFTER_CREDIT answers 500" "500" "$C_CODE"
    assert_eq "$V: AFTER_CREDIT error code" "transfer_failed" "$C_ERR"
    assert_eq "$V: AFTER_CREDIT left ACC-A at 90000 (database rollback)" "90000" "$C_A"
    assert_eq "$V: AFTER_CREDIT left ACC-B at 110000 (database rollback)" "110000" "$C_B"
    assert_eq "$V: audit says balanced" "true" "$(json_val "$AUD_BODY" balanced)"
    assert_eq "$V: audit counts exactly one transfer" "1" "$(json_val "$AUD_BODY" transfers)"
    assert_eq "$V: /lab/info persistence" "jdbc" "$INFO_PERSISTENCE"
    assert_eq "$V: after the restart ACC-A" "90000" "$S_A"
    assert_eq "$V: after the restart ACC-B" "110000" "$S_B"
    assert_eq "$V: after the restart the committed transfer is found (200)" "200" "$S_CODE"
    assert_eq "$V: after the restart the audit still counts one transfer" "1" "$(json_val "$S_AUD" transfers)"
    stop_variant "$V" >/dev/null 2>&1 || true
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
