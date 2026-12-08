#!/usr/bin/env bash
# Scenario ID      : S05-04
# Title            : Provider failure: fail fast, or fail over only when nothing was charged
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A card provider goes down during a sale. Without a second provider every card payment fails (acceptable if it fails fast
#                    and honestly). With a second provider the gateway can fail over, BUT only when the first provider certainly did nothing
#                    (NOT_PROCESSED). If the first provider timed out, it may have charged: trying the second one risks a double charge. A declined
#                    card is a business answer, not a failure: never retried elsewhere. This scenario shows all three situations.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21, curl, port 20501 free. Part B RESTARTS the application with zenpay
#                    (bash scripts/start.sh --lab --providers cardco,upinet,walletly,zenpay) and restores the default runtime in the EXIT trap.
#                    Not reachable, lab mode off or legacy engine: exit status 2 with the start command.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-04   or   bash scenarios/S05-04.sh)
# Commands         : part A: lab_reset ; vendor_mode cardco DOWN ; pay (O1, CARD, tok_card_ok_001) with routing BY_METHOD ; vendor_stat cardco charges ;
#                    part B: restart_runtime --lab --providers cardco,upinet,walletly,zenpay ; for each case lab_reset, set_routing FAILOVER, then
#                    (1) vendor_mode cardco DOWN + tok_card_ok_001, (2) tok_card_late_001, (3) tok_card_decline_001 ; vendor_stat cardco|zenpay
#                    charges ; lab_stat bus.byType.payment.failover (the event bus counter behind the audit trail)
# Configuration key to change : POST /lab/config?routing=FAILOVER, POST /lab/vendors/{name}/mode?mode=DOWN, payplay.provider.timeout-ms (default 800),
#                    payplay.providers.enabled (zenpay is the second card provider).
# Assertions       : 15 fixed assertions: part A (no failover possible): 201 FAILED (1), a failureCode is present (1), cardco charges 0 (1);
#                    part B1 (cardco DOWN, FAILOVER): 201 SUCCEEDED (1), provider zenpay (1), cardco charges 0 (1), zenpay charges 1 (1), failover
#                    events >= 1 (1); B2 (late card, FAILOVER): 202 UNKNOWN (1), zenpay charges 0 (1), cardco charges 1 (1), failover events 0 (1);
#                    B3 (declined card, FAILOVER): 201 DECLINED (1), zenpay charges 0 (1), failover events 0 (1).
# Predicted outcome (PREDICTED, not measured): A: the vendor refuses the connection, the adapter answers NOT_PROCESSED, there is no second candidate,
#                    so the payment is FAILED at once with the vendor's code; nothing was charged. B1: cardco is NOT_PROCESSED, the next candidate by
#                    name is zenpay, which approves; one payment.failover event; cardco 0 and zenpay 1 charges. B2: tok_card_late_001 records the
#                    charge at CardCo and answers after 1500 ms, the 800 ms guard returns UNKNOWN, the payment is UNKNOWN and NEVER fails over:
#                    zenpay 0, cardco 1 (a charge exists that the gateway does not yet know about; S05-05 resolves it). B3: DECLINED is final.
# Diagnostic hypotheses: zenpay charges 1 in B2 means the failover rule treats UNKNOWN like NOT_PROCESSED (the double-charge defect); FAILED in
#                    B1 means routing is not FAILOVER or zenpay is not enabled (check /lab/config); cardco charges 0 in B2 means the late
#                    vendor does not record before sleeping; failover events > 0 in B3 means a decline is mistaken for a failure.
# Fix              : classify provider outcomes (approved, declined, not processed, unknown), fail over on NOT_PROCESSED only, treat UNKNOWN as an
#                    explicit state resolved by reconciliation, and make every vendor call idempotent by merchantRef.
# Rollback         : bash scripts/start.sh --lab  (default runtime); POST /lab/reset resets vendor modes and the routing mode.
# Cleanup          : the trap kills background jobs and restores the default runtime after part B. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 2 minutes (one application start; the late-card request takes about 0.8 s).
# Production adaptation: add health-based circuit breakers per provider, per-provider timeouts from measured latency, an alert on UNKNOWN payments
#                    older than a threshold, and an automatic reconciliation job; never retry a charge without an idempotency key at the vendor.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S05-04 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-04)"
status=0
# bus_count <event type>: counter of the event bus from /lab/stats (flat path bus.byType.<type>), 0 when the type was never published.
bus_count() { local v; v="$(lab_stat "bus.byType.$1" 2>/dev/null || true)"; printf '%s' "${v:-0}"; }
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime / lab_reset may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then
      ( restore_default_runtime ) >/dev/null 2>&1 || true
    else
      # no restart yet: a failure in part A must not leave cardco DOWN in the default runtime (lab reset sets every vendor UP)
      ( lab_reset ) >/dev/null 2>&1 || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-04 provider failure: fail fast, fail over only when nothing was charged =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- part A: cardco DOWN, routing BY_METHOD (one candidate, no failover possible) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  vendor_mode cardco DOWN || { echo "vendor_mode cardco DOWN failed"; exit 1; }
  pay "$(idem_key s0504 1)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  A_CODE="$HTTP_CODE"; A_BODY="$HTTP_BODY"
  A_CHARGES="$(vendor_stat cardco charges || true)"
  echo "payment: HTTP $A_CODE $A_BODY"
  echo "cardco charges=${A_CHARGES:-?}"

  echo
  echo "-- part B: restart with zenpay enabled, routing FAILOVER (cardco first, then zenpay) --"
  RESTARTED=1
  restart_runtime --lab --providers cardco,upinet,walletly,zenpay || { echo "restart with zenpay failed"; exit 1; }
  refresh_urls

  echo "B1: cardco DOWN, card tok_card_ok_001"
  lab_reset || { echo "lab reset failed"; exit 1; }
  set_routing FAILOVER || { echo "set_routing FAILOVER failed"; exit 1; }
  vendor_mode cardco DOWN || { echo "vendor_mode cardco DOWN failed"; exit 1; }
  pay "$(idem_key s0504 2)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  B1_CODE="$HTTP_CODE"; B1_BODY="$HTTP_BODY"
  B1_CARDCO="$(vendor_stat cardco charges || true)"; B1_ZENPAY="$(vendor_stat zenpay charges || true)"
  B1_FAILOVER="$(bus_count payment.failover)"
  echo "  HTTP $B1_CODE $B1_BODY"
  echo "  cardco charges=${B1_CARDCO:-?} zenpay charges=${B1_ZENPAY:-?} payment.failover events=$B1_FAILOVER"

  echo "B2: cardco up, card tok_card_late_001 (the charge is recorded, the answer is late)"
  lab_reset || { echo "lab reset failed"; exit 1; }
  set_routing FAILOVER || { echo "set_routing FAILOVER failed"; exit 1; }
  pay "$(idem_key s0504 3)" "$(pay_json O1 99900 CARD tok_card_late_001)"
  B2_CODE="$HTTP_CODE"; B2_BODY="$HTTP_BODY"
  B2_CARDCO="$(vendor_stat cardco charges || true)"; B2_ZENPAY="$(vendor_stat zenpay charges || true)"
  B2_FAILOVER="$(bus_count payment.failover)"
  echo "  HTTP $B2_CODE $B2_BODY"
  echo "  cardco charges=${B2_CARDCO:-?} zenpay charges=${B2_ZENPAY:-?} payment.failover events=$B2_FAILOVER"

  echo "B3: declined card tok_card_decline_001"
  lab_reset || { echo "lab reset failed"; exit 1; }
  set_routing FAILOVER || { echo "set_routing FAILOVER failed"; exit 1; }
  pay "$(idem_key s0504 4)" "$(pay_json O1 99900 CARD tok_card_decline_001)"
  B3_CODE="$HTTP_CODE"; B3_BODY="$HTTP_BODY"
  B3_ZENPAY="$(vendor_stat zenpay charges || true)"
  B3_FAILOVER="$(bus_count payment.failover)"
  echo "  HTTP $B3_CODE $B3_BODY"
  echo "  zenpay charges=${B3_ZENPAY:-?} payment.failover events=$B3_FAILOVER"

  echo
  echo "== Assertions =="
  assert_eq "A: cardco down, no second provider: 201 FAILED" "201 FAILED" "$A_CODE $(json_val "$A_BODY" status)"
  assert_ne "A: the payment carries the vendor's failure code" "null" "$(json_val "$A_BODY" failureCode)"
  assert_eq "A: nothing was charged at cardco" "0" "$A_CHARGES"
  assert_eq "B1: cardco down, FAILOVER: 201 SUCCEEDED" "201 SUCCEEDED" "$B1_CODE $(json_val "$B1_BODY" status)"
  assert_eq "B1: the payment was completed by zenpay" "zenpay" "$(json_val "$B1_BODY" provider)"
  assert_eq "B1: cardco charges" "0" "$B1_CARDCO"
  assert_eq "B1: zenpay charges" "1" "$B1_ZENPAY"
  assert_ge "B1: a payment.failover event was published (audit trail)" "1" "$B1_FAILOVER"
  assert_eq "B2: late card: 202 UNKNOWN (explicit unknown state)" "202 UNKNOWN" "$B2_CODE $(json_val "$B2_BODY" status)"
  assert_eq "B2: NO failover after a timeout: zenpay charges" "0" "$B2_ZENPAY"
  assert_eq "B2: the charge exists at cardco although the gateway does not know" "1" "$B2_CARDCO"
  assert_eq "B2: no payment.failover event" "0" "$B2_FAILOVER"
  assert_eq "B3: declined card: 201 DECLINED" "201 DECLINED" "$B3_CODE $(json_val "$B3_BODY" status)"
  assert_eq "B3: a decline never fails over: zenpay charges" "0" "$B3_ZENPAY"
  assert_eq "B3: no payment.failover event" "0" "$B3_FAILOVER"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
