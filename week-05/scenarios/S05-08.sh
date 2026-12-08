#!/usr/bin/env bash
# Scenario ID      : S05-08
# Title            : Invalid refunds are rejected
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A refund moves money OUT. The merchant (or an attacker with a stolen session, or a buggy client that retries) must never be able
#                    to refund a payment that did not succeed, refund more than was captured, or refund the same amount twice because a request
#                    was repeated. The rules live in the payment aggregate (status and remaining amount) and in the idempotency registry (a
#                    repeated request is answered, not executed again). This scenario tries every wrong refund and checks the vendor's own
#                    refund ledger, not only the HTTP answers.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    curl, port 20501 free. Not reachable, lab mode off or legacy engine (the legacy engine has the over-refund defect on purpose):
#                    the scenario prints how to start it and exits with status 2.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-08   or   bash scenarios/S05-08.sh)
# Commands         : lab_reset ; pay UPI never001@payplay on O1 (stays PENDING) and CARD tok_card_decline_001 on O2 (DECLINED) ; refund_pay on both ;
#                    lab_reset ; pay CARD tok_card_ok_001 on O1 ; refund_pay amounts 0, 100000, 30000, 69900, 100 ; replay of the 30000 request with
#                    the same key ; vendor_stat cardco refundedTotal ; GET /api/v1/payments/{id} ; refund_pay of PAY-999999
# Configuration key to change : refund rules in Payment.addRefund (status, refundable = amount - refundedAmount), the reason length 1..100 and the
#                    amount check in PaymentService.refund; idempotency scope "refund" in IdempotencyRegistry.
# Assertions       : 15 fixed assertions: refund of a PENDING payment 409 invalid_refund_state (1) and of a DECLINED payment the same (1); amount 0
#                    400 invalid_refund_amount (1); amount 100000 above the captured 99900: 422 refund_exceeds_captured (1); partial 30000: 201
#                    PARTIALLY_REFUNDED (1) with refundedAmount 30000 (1); the rest 69900: 201 REFUNDED (1) with refundedAmount 99900 (1); a
#                    further refund 409 invalid_refund_state (1); vendor refund total 99900 (1); replay of the 30000 request answers 200 (1) with
#                    Idempotent-Replay: true (1) and the vendor refund total is unchanged (1); the gateway refundedAmount is not above the
#                    amount (1); refund of an unknown payment 404 payment_not_found (1).
# Predicted outcome (PREDICTED, not measured): a PENDING or DECLINED payment accepts no refund (409). Amount 0 fails validation (400) before any
#                    state check; 100000 > refundable 99900 is 422. 30000 gives PARTIALLY_REFUNDED with refundedAmount 30000; 69900 brings the total
#                    to 99900 and the payment to REFUNDED (terminal); the next refund is 409. The replay of the first refund (same key, same body)
#                    returns the stored result (200) although the payment is REFUNDED now, because the idempotency claim precedes the state check;
#                    the vendor's refundedTotal stays 99900. An unknown but well-formed id is 404.
# Diagnostic hypotheses: refundedTotal above 99900 means a repeated request refunded again (the claim does not cover the refund) or the cumulative
#                    check uses the original amount only (the legacy defect); a 409 for the replay means the state check runs before the idempotency
#                    claim; 201 for the further refund means REFUNDED is not terminal; a 502 for a normal refund means the vendor refund failed
#                    (check vendor mode); amount 0 answering 422 means validation runs after the lookups.
# Fix              : keep refundable money in the aggregate and check it under the payment lock, claim the idempotency key before any provider call,
#                    send the vendor a refund reference derived from the gateway's own id (idempotent at the vendor), and record only confirmed refunds.
# Rollback         : n/a (in-memory payments only); POST /lab/reset clears them.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 5 to 15 seconds.
# Production adaptation: require a second approver above a threshold, rate-limit refunds per operator, reconcile refund ledgers with the provider
#                    daily, and keep a separate permission for refunds so that creating payments does not imply refunding them.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S05-08 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-08)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-08 invalid refunds are rejected =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: refunds before success (PENDING and DECLINED payments) --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0508 1)" "$(pay_json O1 99900 UPI never001@payplay)"
  PEND_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "pending payment: HTTP $HTTP_CODE id=${PEND_ID:-?} status=$(json_val "$HTTP_BODY" status)"
  pay "$(idem_key s0508 2)" "$(pay_json O2 250000 CARD tok_card_decline_001)"
  DECL_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "declined payment: HTTP $HTTP_CODE id=${DECL_ID:-?} status=$(json_val "$HTTP_BODY" status)"
  refund_pay "$PEND_ID" "$(idem_key s0508 3)" 1000 damaged
  R_PEND="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  refund_pay "$DECL_ID" "$(idem_key s0508 4)" 1000 damaged
  R_DECL="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "refund of the pending payment: $R_PEND   refund of the declined payment: $R_DECL"

  echo
  echo "-- step 2: a succeeded payment of 99900 and wrong or partial refunds --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  pay "$(idem_key s0508 5)" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "payment: HTTP $HTTP_CODE id=${ID:-?} status=$(json_val "$HTTP_BODY" status)"
  refund_pay "$ID" "$(idem_key s0508 6)" 0 damaged
  R_ZERO="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  refund_pay "$ID" "$(idem_key s0508 7)" 100000 damaged
  R_OVER="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "amount 0: $R_ZERO   amount 100000: $R_OVER"
  KEY1="$(idem_key s0508 8)"
  refund_pay "$ID" "$KEY1" 30000 damaged
  R1_CODE="$HTTP_CODE"; R1_STATUS="$(json_val "$HTTP_BODY" paymentStatus)"; R1_TOTAL="$(json_num "$HTTP_BODY" refundedAmount)"
  echo "refund 30000: HTTP $R1_CODE $HTTP_BODY"
  refund_pay "$ID" "$(idem_key s0508 9)" 69900 damaged
  R2_CODE="$HTTP_CODE"; R2_STATUS="$(json_val "$HTTP_BODY" paymentStatus)"; R2_TOTAL="$(json_num "$HTTP_BODY" refundedAmount)"
  echo "refund 69900: HTTP $R2_CODE $HTTP_BODY"
  refund_pay "$ID" "$(idem_key s0508 10)" 100 damaged
  R_MORE="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "a further refund of 100: $R_MORE"
  V_BEFORE="$(vendor_stat cardco refundedTotal || true)"
  echo "vendor refundedTotal before the replay: ${V_BEFORE:-?}"

  echo
  echo "-- step 3: replay of the first refund request, unknown payment --"
  refund_pay "$ID" "$KEY1" 30000 damaged
  RP_CODE="$HTTP_CODE"; RP_HEADERS="$HTTP_HEADERS"
  echo "replay (same key, same body): HTTP $RP_CODE"
  V_AFTER="$(vendor_stat cardco refundedTotal || true)"
  echo "vendor refundedTotal after the replay: ${V_AFTER:-?}"
  http_call GET "$BASE_URL/api/v1/payments/$ID"
  G_REFUNDED="$(json_num "$HTTP_BODY" refundedAmount)"
  echo "gateway: payment $ID refundedAmount=${G_REFUNDED:-?} status=$(json_val "$HTTP_BODY" status)"
  refund_pay PAY-999999 "$(idem_key s0508 11)" 1000 damaged
  R_UNKNOWN="$HTTP_CODE $(json_val "$HTTP_BODY" error)"
  echo "unknown payment: $R_UNKNOWN"

  echo
  echo "== Assertions =="
  assert_eq "refund of a PENDING payment is refused" "409 invalid_refund_state" "$R_PEND"
  assert_eq "refund of a DECLINED payment is refused" "409 invalid_refund_state" "$R_DECL"
  assert_eq "refund amount 0 is refused" "400 invalid_refund_amount" "$R_ZERO"
  assert_eq "refund above the captured amount is refused" "422 refund_exceeds_captured" "$R_OVER"
  assert_eq "partial refund 30000: 201 PARTIALLY_REFUNDED" "201 PARTIALLY_REFUNDED" "$R1_CODE $R1_STATUS"
  assert_eq "partial refund: refundedAmount" "30000" "$R1_TOTAL"
  assert_eq "refund of the rest 69900: 201 REFUNDED" "201 REFUNDED" "$R2_CODE $R2_STATUS"
  assert_eq "refund of the rest: refundedAmount equals the captured amount" "99900" "$R2_TOTAL"
  assert_eq "a further refund of a REFUNDED payment is refused" "409 invalid_refund_state" "$R_MORE"
  assert_eq "vendor refund total equals the captured amount" "99900" "$V_BEFORE"
  assert_eq "replay of the first refund answers 200" "200" "$RP_CODE"
  assert_contains "replay carries Idempotent-Replay: true" "$RP_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
  assert_eq "replay did not refund again at the vendor" "99900" "$V_AFTER"
  assert_le "gateway refunded total never exceeds the captured amount" "99900" "$G_REFUNDED"
  assert_eq "refund of an unknown payment" "404 payment_not_found" "$R_UNKNOWN"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
