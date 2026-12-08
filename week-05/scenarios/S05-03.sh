#!/usr/bin/env bash
# Scenario ID      : S05-03
# Title            : Duplicate payment produces one charge
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A shopper double-clicks "Pay", a mobile client retries after a lost response, two browser tabs pay the same order. Each of these
#                    arrives as several requests within milliseconds. If every request is a new payment the shopper is charged twice and support
#                    refunds by hand. Two guards stop it: the Idempotency-Key (the same request answered again, never executed again) and the
#                    order-level guard (a different request for an order that is already paid or being paid is refused). This scenario fires
#                    20 truly concurrent requests of each kind and counts the charges at the VENDOR, which is the only count that matters.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Java 21 (lab tools: run_tool duplicates releases all requests together through a latch), curl, port 20501 free.
#                    Not reachable, lab mode off or legacy engine: the scenario prints how to start it and exits with status 2.
# Working directory: week-05   (run: bash scripts/run-scenario.sh S05-03   or   bash scenarios/S05-03.sh)
# Commands         : lab_reset ; run_tool duplicates --base $BASE_URL --order O1 --count 20 --mode same-key ; vendor_stat cardco charges ;
#                    lab_reset ; run_tool duplicates ... --mode different-keys ; GET /api/v1/payments?orderId=O1 ; vendor_stat cardco charges ;
#                    lab_reset ; pay (201), the same pay again (200 replay, header Idempotent-Replay: true), the same key with another order
#                    and amount (422)
# Configuration key to change : payplay.idempotency.wait-ms (how long a duplicate waits for the first request, default 3000), the fingerprint
#                    (orderId|amount|currency|method|instrument|providerHint) in IdempotencyRegistry, the order guard in PaymentService.
# Assertions       : 15 fixed assertions: same key x 20: exactly 1 created (201 or 202) (1), 19 replays (200) (1), no other status (1), 1 distinct
#                    payment id (1), vendor charges 1 (1); different keys x 20: exactly 1 created (1), 19 conflicts 409 (1), exactly 1 SUCCEEDED
#                    payment for O1 (1), vendor charges 1 (1); sequential: first 201 (1), replay 200 (1), replay header (1), same payment id (1),
#                    the same key with another order and amount answers 422 (1) with error idempotency_key_reused (1).
# Predicted outcome (PREDICTED, not measured): same key: the claim is atomic, so one request creates and charges, the other 19 wait for its result
#                    and answer 200 with the same payment id (distinct_payment_ids=1), cardco charges=1. Different keys: one request wins the order
#                    guard and pays (201); the others get 409 payment_in_progress (while the winner is working) or order_already_paid (after);
#                    nothing is created for them, cardco charges=1. The key-reuse check compares fingerprints, so another order and amount under
#                    the same key is refused 422 idempotency_key_reused (an amount that differs from the order total alone would be refused
#                    earlier with 422 amount_mismatch, because validation precedes the claim; the other order O2 passes validation).
# Diagnostic hypotheses: charges > 1 with replay_200 < 19 means the claim is not atomic (check-then-act race in IdempotencyRegistry); charges 1 but
#                    503 request_in_progress in 'other' means payplay.idempotency.wait-ms is shorter than the payment; created_201 > 1 in the
#                    different-keys run means the per-order lock does not cover the check and the creation together; a 409 count below 19 with
#                    a second SUCCEEDED payment is the double charge this scenario exists to catch.
# Fix              : atomic claim (putIfAbsent) before any side effect, a per-order lock around check-and-create (never around the provider
#                    call), and idempotency in the vendor call as the last line of defence (merchantRef = payment id).
# Rollback         : n/a (the scenario only creates payments in memory); POST /lab/reset or bash scripts/seed.sh clears them.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 to 30 seconds (three 20-request bursts; the first call includes the lab tools build).
# Production adaptation: store keys durably with expiry (a database unique constraint), give the key a scope per merchant and endpoint, return the
#                    original response for a replay, and run the same burst against a staging environment with real providers in the pipeline.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S05-03 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_engine refactored
OUT="$(result_file S05-03)"
status=0
# count_of <text> <fixed string>: number of occurrences, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S05-03 duplicate payment produces one charge =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: 20 concurrent requests with the SAME idempotency key --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  DUP_A="$(run_tool duplicates --base "$BASE_URL" --order O1 --count 20 --mode same-key --method CARD --instrument tok_card_ok_001)" || true
  echo "$DUP_A"
  A_CREATED=$(( $(kv_or_zero "$DUP_A" created_201) + $(kv_or_zero "$DUP_A" accepted_202) ))
  A_CHARGES="$(vendor_stat cardco charges || true)"
  echo "created (201+202)=$A_CREATED   cardco charges=${A_CHARGES:-?}"

  echo
  echo "-- step 2: 20 concurrent requests with DIFFERENT keys for the same order --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  DUP_B="$(run_tool duplicates --base "$BASE_URL" --order O1 --count 20 --mode different-keys --method CARD --instrument tok_card_ok_001)" || true
  echo "$DUP_B"
  B_CREATED=$(( $(kv_or_zero "$DUP_B" created_201) + $(kv_or_zero "$DUP_B" accepted_202) ))
  http_call GET "$BASE_URL/api/v1/payments?orderId=O1"
  B_SUCCEEDED="$(count_of "$HTTP_BODY" '"status":"SUCCEEDED"')"
  B_CHARGES="$(vendor_stat cardco charges || true)"
  echo "created (201+202)=$B_CREATED   SUCCEEDED payments for O1=$B_SUCCEEDED   cardco charges=${B_CHARGES:-?}"

  echo
  echo "-- step 3: sequential replay after success, and key reuse with a different request --"
  lab_reset || { echo "lab reset failed"; exit 1; }
  KEY="$(idem_key s0503 1)"
  pay "$KEY" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  F_CODE="$HTTP_CODE"; F_ID="$(json_val "$HTTP_BODY" paymentId)"
  echo "first request : HTTP $F_CODE payment=${F_ID:-?}"
  pay "$KEY" "$(pay_json O1 99900 CARD tok_card_ok_001)"
  R_CODE="$HTTP_CODE"; R_ID="$(json_val "$HTTP_BODY" paymentId)"; R_HEADERS="$HTTP_HEADERS"
  echo "second request: HTTP $R_CODE payment=${R_ID:-?}"
  pay "$KEY" "$(pay_json O2 250000 CARD tok_card_ok_001)"
  K_CODE="$HTTP_CODE"; K_ERR="$(json_val "$HTTP_BODY" error)"
  echo "same key, order O2 and amount 250000: HTTP $K_CODE error=${K_ERR:-?}"

  echo
  echo "== Assertions =="
  assert_eq "same key: exactly 1 request created the payment" "1" "$A_CREATED"
  assert_eq "same key: 19 requests answered as replay (200)" "19" "$(kv_or_zero "$DUP_A" replay_200)"
  assert_eq "same key: no other status" "0" "$(kv_or_zero "$DUP_A" other)"
  assert_eq "same key: one distinct payment id" "1" "$(kv "$DUP_A" distinct_payment_ids)"
  assert_eq "same key: the vendor charged once" "1" "$A_CHARGES"
  assert_eq "different keys: exactly 1 request created a payment" "1" "$B_CREATED"
  assert_eq "different keys: 19 requests refused with 409" "19" "$(kv_or_zero "$DUP_B" conflict_409)"
  assert_eq "different keys: exactly 1 SUCCEEDED payment for O1" "1" "$B_SUCCEEDED"
  assert_eq "different keys: the vendor charged once" "1" "$B_CHARGES"
  assert_eq "sequential: the first request answers 201" "201" "$F_CODE"
  assert_eq "sequential: the replay answers 200" "200" "$R_CODE"
  assert_contains "sequential: the replay carries Idempotent-Replay: true" "$R_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
  assert_eq "sequential: the replay returns the same payment id" "$F_ID" "$R_ID"
  assert_eq "key reuse with another order and amount answers 422" "422" "$K_CODE"
  assert_eq "key reuse: error code" "idempotency_key_reused" "$K_ERR"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
