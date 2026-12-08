#!/usr/bin/env bash
# Scenario ID      : S02-02
# Title            : Duplicate idempotency key - one decrement only
# Business impact  : A shopper double-clicks "Reserve", or a mobile app retries after a timeout. Without an idempotency key the
#                    retry takes a second phone (or fails confusingly); with one, the retry returns the SAME reservation and stock
#                    moves exactly once. Re-using one key for a different shopper must be refused, never replayed.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-02   or   bash scenarios/S02-02.sh)
# Commands         : bash scripts/start.sh --checkout-max-wait-ms 5000 ; warm-up with throwaway shopper S900 (cart, reserve, confirm) ;
#                    bash scripts/seed.sh --stock 3
#                    POST /checkout/S001/reserve twice with the same Idempotency-Key (sequential)
#                    POST /checkout/S002/reserve with the key of S001 (key re-use by another shopper)
#                    six concurrent curl POSTs for S002 with ONE key (concurrent duplicate)
#                    java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 5 --key-mode same
#                    bash scripts/db.sh invariants
# Configuration key to change : the Idempotency-Key header (8-64 chars [A-Za-z0-9_-]); unique constraint on reservations.idempotency_key.
# Predicted outcome (PREDICTED, not measured): first call 201 replayed=false; second call 200 replayed=true with the SAME reservationId;
#                    available 3 -> 2 (one decrement); the same key for S002 -> 422 idempotency_key_reused, stock unchanged;
#                    six concurrent duplicates -> exactly one 201, the rest 200 (replays), one more decrement (available 1);
#                    five shoppers sharing one key (FlashSaleClient --key-mode same, after a reset) -> reserved=1, key_reused=4.
# Diagnostic hypotheses: a second decrement means the key lookup and the insert are not covered by the unique constraint; a 500 or
#                    503 on the concurrent duplicate means the duplicate-key violation was not mapped to a replay.
# Fix              : n/a (this scenario verifies the intended behaviour; defects would be fixed in CheckoutService).
# Rollback         : bash scripts/seed.sh --stock 3 resets the fixture.
# Cleanup          : the scenario kills its background jobs and stops the app (trap inside the output group); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: expire stored keys after a retention window, scope keys per tenant, store a hash of the request so a
#                    key re-used with a different body is also detected, and return the stored response byte for byte.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-02)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell where the background curls are visible): it
  # kills every background job of the group and then stops what the scenario started. The exit status is not changed by it.
  scenario_cleanup() { kill_background_jobs; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-02 duplicate idempotency key: sequential, key re-use, concurrent =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  # --checkout-max-wait-ms 5000: the first concurrent checkouts on a cold JVM must not be turned into 503 by a short admission wait
  bash scripts/start.sh --checkout-max-wait-ms 5000 || { echo "start.sh failed"; exit 1; }
  refresh_urls
  ensure_classes
  # warm-up with a throwaway shopper (S900: cart, reserve, confirm), then a fixture reset back to stock 3
  warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
  mkdir -p .run/results
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  KEY1="s0202-a-$RUN_ID"
  KEY2="s0202-b-$RUN_ID"
  cart_put "$BASE_URL" S001; C1="$HTTP_CODE"
  cart_put "$BASE_URL" S002; C2="$HTTP_CODE"

  echo
  echo "-- part A: sequential duplicate (same shopper, same key) --"
  reserve_as "$BASE_URL" S001 "$KEY1"
  A1_CODE="$HTTP_CODE"; A1_BODY="$HTTP_BODY"
  echo "first : HTTP $A1_CODE $A1_BODY"
  reserve_as "$BASE_URL" S001 "$KEY1"
  A2_CODE="$HTTP_CODE"; A2_BODY="$HTTP_BODY"
  echo "second: HTTP $A2_CODE $A2_BODY"
  INV_A="$(api_get "$BASE_URL/inventory/$SKU")" || INV_A=""
  echo "inventory after A: $INV_A"

  echo
  echo "-- part B: the key of S001 used by another shopper (S002) --"
  reserve_as "$BASE_URL" S002 "$KEY1"
  B_CODE="$HTTP_CODE"; B_BODY="$HTTP_BODY"
  echo "S002 with S001's key: HTTP $B_CODE $B_BODY"
  INV_B="$(api_get "$BASE_URL/inventory/$SKU")" || INV_B=""
  echo "inventory after B: $INV_B"

  echo
  echo "-- part C: six concurrent duplicates (S002, one key) --"
  i=1
  while [ "$i" -le 6 ]; do
    curl -sS --max-time 30 -w '\n%{http_code}' -X POST "$BASE_URL/checkout/S002/reserve" \
      -H "Idempotency-Key: $KEY2" --data-binary '' > ".run/results/s0202-conc-$i.txt" 2>/dev/null &
    i=$((i + 1))
  done
  wait
  n201=0; n200=0; n409=0; nother=0; IDS=""
  i=1
  while [ "$i" -le 6 ]; do
    f=".run/results/s0202-conc-$i.txt"
    code=""; body=""
    if [ -s "$f" ]; then code="$(tail -n 1 "$f")"; body="$(sed '$d' "$f")"; fi
    echo "duplicate $i: HTTP ${code:-none} $body"
    case "$code" in
      201) n201=$((n201 + 1)) ;;
      200) n200=$((n200 + 1)) ;;
      409) n409=$((n409 + 1)) ;;
      *) nother=$((nother + 1)) ;;
    esac
    rid="$(json_val "$body" reservationId)"
    if [ -n "$rid" ]; then IDS="$IDS$rid"$'\n'; fi
    i=$((i + 1))
  done
  DISTINCT="$(printf '%s' "$IDS" | sort -u | grep -c . || true)"
  echo "concurrent_201=$n201 concurrent_200=$n200 concurrent_409=$n409 concurrent_other=$nother distinct_reservation_ids=$DISTINCT"
  INV_C="$(api_get "$BASE_URL/inventory/$SKU")" || INV_C=""
  INVS_C="$(db_invariants phonerush)" || INVS_C=""
  echo "inventory after C: $INV_C"
  echo "$INVS_C"

  echo
  echo "-- part D: five shoppers sharing ONE key (after a fixture reset) --"
  fixture_reset 3 || { echo "fixture reset failed"; exit 1; }
  D_RC=0
  D_OUT="$(run_client --shoppers 5 --key-mode same --stock-check --base "$BASE_URL")" || D_RC=$?
  echo "$D_OUT"
  echo "client_exit_status=$D_RC"
  INVS_D="$(db_invariants phonerush)" || INVS_D=""
  echo "$INVS_D"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "cart add S001" "200" "$C1"
  assert_eq "cart add S002" "200" "$C2"
  assert_eq "A first call is 201 Created" "201" "$A1_CODE"
  assert_eq "A first call is not a replay" "false" "$(json_val "$A1_BODY" replayed)"
  assert_eq "A second call (same key) is 200" "200" "$A2_CODE"
  assert_eq "A second call is a replay" "true" "$(json_val "$A2_BODY" replayed)"
  assert_eq "A replay returns the SAME reservation id" "$(json_val "$A1_BODY" reservationId)" "$(json_val "$A2_BODY" reservationId)"
  assert_eq "A one decrement only: available 2" "2" "$(json_num "$INV_A" available)"
  assert_eq "B key re-use by another shopper is 422" "422" "$B_CODE"
  assert_eq "B error code" "idempotency_key_reused" "$(json_val "$B_BODY" error)"
  assert_eq "B stock unchanged: available 2" "2" "$(json_num "$INV_B" available)"
  assert_eq "C no outcome other than 200, 201 or 409 among the 6 concurrent duplicates (409 count printed above)" "0" "$nother"
  assert_eq "C exactly one 201 among the 6 concurrent duplicates" "1" "$n201"
  assert_eq "C one reservation id only" "1" "$DISTINCT"
  assert_eq "C one more decrement only: available 1" "1" "$(json_num "$INV_C" available)"
  assert_eq "C SQL invariant INV-STOCK holds" "true" "$(kv "$INVS_C" inv_stock_ok)"
  assert_eq "C SQL: two active reservations (S001, S002)" "2" "$(kv "$INVS_C" reservations_active)"
  assert_eq "D FlashSaleClient exit status" "0" "$D_RC"
  assert_eq "D shared key: exactly one reservation" "1" "$(kv "$D_OUT" reserved)"
  assert_eq "D shared key: four refused as key re-use (422)" "4" "$(kv "$D_OUT" key_reused)"
  assert_eq "D SQL: one reservation, INV-STOCK holds" "true" "$(kv "$INVS_D" inv_stock_ok)"
  assert_eq "D SQL: reserved quantity is 1" "1" "$(kv "$INVS_D" reserved)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
