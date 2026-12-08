#!/usr/bin/env bash
# Scenario ID      : S06-03
# Title            : Idempotency behaves identically in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A mobile app retries a transfer after a lost response. The bank must answer the retry with the ORIGINAL result and move no
#                    money a second time (200 plus the header Idempotent-Replay: true), and must refuse a DIFFERENT request that reuses the same
#                    key (422 idempotency_key_reused). The four architectures keep the fingerprint check in different layers; the customer must
#                    not be able to tell.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all), a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant supports only jdbc; clean, hexagonal and onion run with memory. Ports 20601..20604 free. The scenario
#                    starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-03   or   bash scenarios/S06-03.sh)
# Commands         : start_variant V (x4) ; per variant: lab_reset ; POST /api/v1/transfers (key K, ACC-A to ACC-B, 10000) twice ;
#                    POST (key K, amount 20000) ; POST (key K, ACC-B to ACC-A, 10000) ; GET /api/v1/accounts/{id} ; GET /api/v1/audit/summary
# Configuration key to change : the request fingerprint SHA-256 of from|to|amount (ADR-012) in each variant's hasher.
# Assertions       : 55 fixed assertions = 4 variants x 13 + 3 parity assertions. Per variant (13): the first request answers 201 (1) and has no
#                    Idempotent-Replay header (1); the replay answers 200 (1), carries Idempotent-Replay: true (1) and has the same body as the
#                    first answer (1); ACC-A 90000 (1) and ACC-B 110000 (1) after the replay; the same key with amount 20000 answers 422 (1) with
#                    idempotency_key_reused (1); the same key with the accounts swapped answers 422 (1) with idempotency_key_reused (1); ACC-A
#                    still 90000 after both refusals (1); audit transfers 1 (1). Parity (3): for each variant after the first, the signature
#                    (replay status, reuse status and code, swapped status and code) equals the first variant's.
# Predicted outcome (PREDICTED, not measured): 201, 200 with the replay header and an identical body, 422 idempotency_key_reused twice, balances
#                    90000 and 110000, one transfer in the audit.
# Diagnostic hypotheses: a second movement of money (ACC-A 80000) means the replay path re-executed the transfer; a replay body that differs
#                    only in createdAt means the body is rebuilt instead of read from the stored transfer; 201 instead of 422 for the swapped
#                    accounts means the fingerprint ignores the account order.
# Fix              : compare the stored request hash inside the same transaction before any account is touched, and answer a replay from the
#                    stored transfer row.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (four JVM starts).
# Production adaptation: scope keys per caller and endpoint, give them an expiry, and store the full original response.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-03 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-03)"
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
  echo "== S06-03 idempotency parity, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done
  set -- $VARIANTS
  FIRST_V="$1"
  FIRST_SIG=""

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V --"
    lab_reset "$V"
    KEY="$(idem_key s0603 "$N")"
    transfer "$V" "$KEY" ACC-A ACC-B 10000
    F_CODE="$HTTP_CODE"
    F_BODY="$HTTP_BODY"
    F_HEADERS="$HTTP_HEADERS"
    echo "first request : HTTP $F_CODE $F_BODY"
    transfer "$V" "$KEY" ACC-A ACC-B 10000
    R_CODE="$HTTP_CODE"
    R_BODY="$HTTP_BODY"
    R_HEADERS="$HTTP_HEADERS"
    echo "replay        : HTTP $R_CODE $R_BODY"
    P_A="$(balance "$V" ACC-A || true)"
    P_B="$(balance "$V" ACC-B || true)"
    echo "balances after the replay: ACC-A=${P_A:-?} ACC-B=${P_B:-?}"
    transfer "$V" "$KEY" ACC-A ACC-B 20000
    K_CODE="$HTTP_CODE"
    K_ERR="$(json_val "$HTTP_BODY" error)"
    echo "same key, amount 20000: HTTP $K_CODE error=${K_ERR:-?}"
    transfer "$V" "$KEY" ACC-B ACC-A 10000
    S_CODE="$HTTP_CODE"
    S_ERR="$(json_val "$HTTP_BODY" error)"
    echo "same key, accounts swapped: HTTP $S_CODE error=${S_ERR:-?}"
    U_A="$(balance "$V" ACC-A || true)"
    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    echo "audit: $AUD_BODY"
    SIG="$R_CODE|$K_CODE:$K_ERR|$S_CODE:$S_ERR"

    assert_eq "$V: the first request answers 201" "201" "$F_CODE"
    assert_not_contains "$V: the first answer has no Idempotent-Replay header" "$F_HEADERS" '^[Ii]dempotent-[Rr]eplay:'
    assert_eq "$V: the replay answers 200" "200" "$R_CODE"
    assert_contains "$V: the replay carries Idempotent-Replay: true" "$R_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
    assert_eq "$V: the replay body equals the first body" "$F_BODY" "$R_BODY"
    assert_eq "$V: ACC-A after the replay" "90000" "$P_A"
    assert_eq "$V: ACC-B after the replay" "110000" "$P_B"
    assert_eq "$V: the same key with another amount answers 422" "422" "$K_CODE"
    assert_eq "$V: error code for another amount" "idempotency_key_reused" "$K_ERR"
    assert_eq "$V: the same key with swapped accounts answers 422" "422" "$S_CODE"
    assert_eq "$V: error code for swapped accounts" "idempotency_key_reused" "$S_ERR"
    assert_eq "$V: ACC-A is still 90000 after both refusals" "90000" "$U_A"
    assert_eq "$V: audit counts one transfer" "1" "$(json_val "$AUD_BODY" transfers)"
    if [ "$V" = "$FIRST_V" ]; then
      FIRST_SIG="$SIG"
    else
      assert_eq "$V: idempotency signature equals $FIRST_V" "$FIRST_SIG" "$SIG"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
