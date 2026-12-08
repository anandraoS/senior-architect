#!/usr/bin/env bash
# Scenario ID      : S02-01
# Title            : Healthy flash sale - ten shoppers, three phones
# Business impact  : A limited drop of 3 phones meets 10 simultaneous buyers. The shop must sell exactly 3, tell the other 7 "out of
#                    stock" cleanly, and never promise a phone it does not have. Overselling means refunds, support tickets and
#                    reputational damage; underselling means lost revenue.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free
#                    (20202 may already be this project's own database container).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-01   or   bash scenarios/S02-01.sh)
# Commands         : bash scripts/start.sh --checkout-max-wait-ms 5000   (starts the database if needed, then the app on 20201)
#                    warm-up (throwaway shopper S900: cart, reserve, confirm), then bash scripts/seed.sh --stock 3   (fixture reset)
#                    PUT /carts/S001..S010/items/PHONE-001     (ten cart adds: they must NOT touch stock)
#                    java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique
#                    bash scripts/db.sh invariants             (INV-STOCK computed in SQL)
# Configuration key to change : phonerush.fixture.stock (reset to N with scripts/seed.sh --stock N); phonerush.reservation.mode=atomic.
# Predicted outcome (PREDICTED, not measured): 10 cart adds succeed, available stays 3 until checkout; then exactly 3 reservations
#                    (201) and 7 out_of_stock (409); inventory available=0 reserved=3 confirmed=0 reconciled=true; INV-STOCK holds
#                    and oversold=false. The assertions below are correctness properties, not performance numbers.
# Diagnostic hypotheses: if reserved > 3 the conditional UPDATE is not atomic; if reserved < 3 something rejected valid buyers
#                    (admission lane too small, pool exhaustion). Evidence: the client counters, GET /inventory, db.sh invariants.
# Fix              : n/a (this scenario verifies the intended behaviour; defects would be fixed in AtomicCheckoutStrategy).
# Rollback         : bash scripts/seed.sh --stock 3 resets the fixture.
# Cleanup          : the scenario stops the app (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: put the same conditional UPDATE behind an idempotency key, shed load at the edge, reconcile
#                    available + reserved + confirmed = total with a scheduled job and alert on any drift.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-01)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S02-01 healthy flash sale: 10 shoppers, stock 3 (normal instance, atomic checkout) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  # --checkout-max-wait-ms 5000: the very first concurrent checkouts on a cold JVM can be slow, and a short admission wait
  # would turn that into a misleading 503; the larger wait only gives them time (admission stays bounded).
  bash scripts/start.sh --checkout-max-wait-ms 5000 || { echo "start.sh failed"; exit 1; }
  refresh_urls
  ensure_classes
  # warm-up with a throwaway shopper (S900: cart, reserve, confirm), then a fixture reset back to stock 3
  warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }

  echo
  echo "-- step 1: ten cart adds (no stock must be reserved) --"
  carts_ok_curl=0
  n=1
  while [ "$n" -le 10 ]; do
    cart_put "$BASE_URL" "$(shopper_id "$n")"
    if [ "$HTTP_CODE" = "200" ]; then carts_ok_curl=$((carts_ok_curl + 1)); fi
    n=$((n + 1))
  done
  echo "carts_ok_curl=$carts_ok_curl"
  INV0="$(api_get "$BASE_URL/inventory/$SKU")" || INV0=""
  echo "inventory after carts: $INV0"

  echo
  echo "-- step 2: ten concurrent reserves (FlashSaleClient, unique idempotency key per shopper) --"
  CLIENT_RC=0
  CLIENT_OUT="$(run_client --shoppers 10 --stock-check --key-mode unique --base "$BASE_URL")" || CLIENT_RC=$?
  echo "$CLIENT_OUT"
  echo "client_exit_status=$CLIENT_RC"

  echo
  echo "-- step 3: state after the sale --"
  INV1="$(api_get "$BASE_URL/inventory/$SKU")" || INV1=""
  echo "inventory: $INV1"
  INVS="$(db_invariants phonerush)" || INVS=""
  echo "$INVS"
  reserve_as "$BASE_URL" "$(shopper_id 10)" "s0201-late-$(date +%s)"
  LATE_CODE="$HTTP_CODE"
  LATE_BODY="$HTTP_BODY"
  echo "late reserve by S010 with a new key: HTTP $LATE_CODE $LATE_BODY"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "ten cart adds succeeded" "10" "$carts_ok_curl"
  assert_eq "cart adds did not touch stock: available still 3" "3" "$(json_num "$INV0" available)"
  assert_eq "FlashSaleClient exit status" "0" "$CLIENT_RC"
  assert_eq "client: carts_ok" "10" "$(kv "$CLIENT_OUT" carts_ok)"
  assert_eq "client: exactly 3 reservations" "3" "$(kv "$CLIENT_OUT" reserved)"
  assert_eq "client: 7 out_of_stock" "7" "$(kv "$CLIENT_OUT" out_of_stock)"
  assert_eq "client: no other outcome" "0" "$(kv "$CLIENT_OUT" other)"
  assert_eq "inventory total" "3" "$(json_num "$INV1" total)"
  assert_eq "inventory available" "0" "$(json_num "$INV1" available)"
  assert_eq "inventory reserved" "3" "$(json_num "$INV1" reserved)"
  assert_eq "inventory confirmed" "0" "$(json_num "$INV1" confirmed)"
  assert_eq "inventory reconciled" "true" "$(json_val "$INV1" reconciled)"
  assert_eq "SQL invariant INV-STOCK holds" "true" "$(kv "$INVS" inv_stock_ok)"
  assert_eq "SQL: not oversold" "false" "$(kv "$INVS" oversold)"
  assert_eq "SQL: 3 phones reserved" "3" "$(kv "$INVS" reserved)"
  assert_eq "SQL: available is 0" "0" "$(kv "$INVS" available)"
  assert_eq "late reserve is refused with 409" "409" "$LATE_CODE"
  assert_contains "late reserve error is out_of_stock or already_reserved" "$LATE_BODY" '"error":"(out_of_stock|already_reserved)"'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
