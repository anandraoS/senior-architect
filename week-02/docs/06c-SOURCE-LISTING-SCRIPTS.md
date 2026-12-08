# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-02` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S02-01.sh` | 102 | `d5a0942f3bf2338d217526037f3fb2d489fdcf0e9f0ed8353f9e5094e9a84e44` |
| 2 | `scenarios/S02-02.sh` | 148 | `2b5ad533873c12be334897dc16e791ef490902b367f84478ea1fcfa05731803d` |
| 3 | `scenarios/S02-03.sh` | 110 | `9cb9a7b69a5941af33683139f51879143f403d7ac5e5ed677fdf4938b49cb549` |
| 4 | `scenarios/S02-04.sh` | 180 | `dc4cb3ab7f68dbd2df7d955c86f042e6420eda4625b2f881c1f9d343cd39b1e2` |
| 5 | `scenarios/S02-05.sh` | 147 | `f04ea07ec85848850e5160dfb6d929220250ca64cceec009ad3d91f15c95b183` |
| 6 | `scenarios/S02-06.sh` | 131 | `e9571191f4b54d2ecb2c1a097a1a26f5f80efa05022c45adede1f9c5467e4e54` |
| 7 | `scenarios/S02-07.sh` | 172 | `9115bb48f66878b966e5c20bef90c68d5091807b3bc66a0e28fd03224efb8826` |
| 8 | `scenarios/S02-08.sh` | 174 | `a4eb81990b3010a794f87ac2de8e95dcea1274c9ca60822212ebf2c1cc03014d` |
| 9 | `scenarios/S02-09.sh` | 156 | `cc7a783d9baf104a14ccf236ae28bab020fab60ca6308de798b288b96f68a31f` |
| 10 | `scenarios/S02-10.sh` | 121 | `f1e309bba84b149226cf7c63dfc054ba35398c11dcc3830d5a21f5f6de902396` |
| 11 | `scripts/_mvn.sh` | 21 | `c78d0cf633055fc5882b78918c04d136b2817c850fe6baa6b4f2c6a20c1ba012` |
| 12 | `scripts/db-up.sh` | 100 | `973949673f659f9fd250a83501d9c2fc54ab2744f86a4280c15fe08eaf188d0c` |
| 13 | `scripts/db.sh` | 156 | `003ffb0ebe3ba462e149d04c768ba3160057eb9e9e6c2ca7c242631b0bd51847` |
| 14 | `scripts/health.sh` | 42 | `e65a73e0cc700ac15f8e2c204026891777af2dfd2fac8bf77490062ac3fd5138` |
| 15 | `scripts/jfr.sh` | 99 | `3326a44631a99328c38c6d68054e7fda622ffb9744fe69cffd0d0be4de72d353` |
| 16 | `scripts/lib.sh` | 747 | `9ff942d72a00c763de3e9b6b20f136aff55e520c1ed6bad59b27454ae71e824e` |
| 17 | `scripts/load.sh` | 38 | `a7e200e6fa35bdd7efe1ebacd9eb2e2cd3ac98b6626a03a80ed94645e8ab34c8` |
| 18 | `scripts/reset.sh` | 51 | `763f844f231305ce6bd60bfc4241c7dc5844641a12adb9853ae4cfe7bbb8c316` |
| 19 | `scripts/run-scenario.sh` | 65 | `acdf297f1a98ff627b7d5600a4574278bb080149fc42e55c8fdb5625b55fc049` |
| 20 | `scripts/seed.sh` | 44 | `f0fb13d02c82fca6b80afd4443da212bed4ae2c55d06b4b7e91297a204ec2900` |
| 21 | `scripts/start.sh` | 248 | `0e60993ea9f1855b6b2a3fc84f5fbb4ecfc07d1b50d3630ac93eb5e7fedbc6b4` |
| 22 | `scripts/stop.sh` | 89 | `f5a099b3b873c0ad98b84955799e675f0a5ccfd2b8866cee192a77d1a6316009` |
| 23 | `scripts/test.sh` | 35 | `48a3f4f430d7dbbe0f19627b62f714200e5993ac8f8ea9219ecd9c417654c56f` |
| 24 | `scripts/thread-dump.sh` | 82 | `6085bba47f154e13c75f7991109366d86d8c07bba67c86da59766a5884493cae` |

## `scenarios/S02-01.sh`

`````bash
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
`````

## `scenarios/S02-02.sh`

`````bash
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
`````

## `scenarios/S02-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-03
# Title            : Unsafe read-modify-write baseline versus atomic conditional UPDATE
# Business impact  : "Read the stock, check it, write stock-1" looks correct in a single-user test and silently oversells under
#                    concurrency (lost update): 3 phones, 5 or 10 promises. The atomic conditional UPDATE does the check and the
#                    decrement in one statement, so the database serialises the buyers. This scenario shows both side by side.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201, 20202 and 20203 free.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-03   or   bash scenarios/S02-03.sh)
# Commands         : bash scripts/start.sh --checkout-max-wait-ms 5000  (atomic instance, 20201, schema phonerush)
#                    bash scripts/start.sh --baseline --gap-ms 50 --checkout-max-wait-ms 5000   (FLAWED lab instance, 20203, schema baseline, unsafe strategy)
#                    warm-up of both (throwaway shopper S900: cart, reserve, confirm), then
#                    bash scripts/seed.sh --stock 3 ; bash scripts/seed.sh --baseline --stock 3
#                    java -cp target/classes com.senior.phonerush.lab.FlashSaleClient --shoppers 10 --stock-check --key-mode unique --base URL
#                    bash scripts/db.sh invariants phonerush ; bash scripts/db.sh invariants baseline
# Configuration key to change : phonerush.reservation.mode (atomic|unsafe; unsafe needs phonerush.lab.enabled=true);
#                    phonerush.lab.unsafe-gap-ms widens the race window (an amplifier only: the race exists without it).
# Predicted outcome (PREDICTED, not measured): atomic instance reserved=3, out_of_stock=7, inv_stock_ok=true. FLAWED baseline: the
#                    ten buyers read the same stock and each writes "read - 1" (absolute value), so reserved is usually above 3 and/or
#                    inv_stock_ok=false (available + reserved + confirmed no longer equals total). A race is PROBABILISTIC: the baseline
#                    result is reported as baseline_race_observed=true|false and does NOT fail the scenario when it is not observed.
# Diagnostic hypotheses: lost update (read-modify-write without a lock) versus a missing CHECK constraint versus retry duplicates.
#                    Evidence: db.sh invariants (reserved > total, inv_stock_ok=false) and stock_events rows with reason UNSAFE_RESERVE.
# Fix              : AtomicCheckoutStrategy: UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty.
# Rollback         : restart without --baseline; the baseline schema is only reset, never shared with the normal one.
# Cleanup          : the scenario stops both instances (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: prefer one conditional UPDATE, or SELECT ... FOR UPDATE, or optimistic locking with a version column and a
#                    bounded retry; add a reconciliation job; never rely on a CHECK constraint alone to catch lost updates.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-03)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S02-03 flawed read-modify-write (baseline, port 20203) versus atomic UPDATE (port 20201) =="
  echo "Expectations are PREDICTIONS. The baseline race is probabilistic: a miss is reported, not failed."
  # --checkout-max-wait-ms 5000: the first concurrent checkouts on a cold JVM must not be turned into 503 by a short admission wait
  bash scripts/start.sh --checkout-max-wait-ms 5000 || { echo "start.sh failed (atomic instance)"; exit 1; }
  bash scripts/start.sh --baseline --gap-ms 50 --checkout-max-wait-ms 5000 || { echo "start.sh failed (baseline instance)"; exit 1; }
  refresh_urls
  ensure_classes
  # warm-up of both instances with a throwaway shopper (S900: cart, reserve, confirm), each ending in a fixture reset to stock 3
  warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed (atomic)"; exit 1; }
  warm_up "$BASELINE_URL" 3 baseline || { echo "warm-up or fixture reset failed (baseline)"; exit 1; }

  echo
  echo "-- ATOMIC instance ($BASE_URL, schema phonerush) --"
  A_RC=0
  A_OUT="$(run_client --shoppers 10 --stock-check --key-mode unique --base "$BASE_URL")" || A_RC=$?
  echo "$A_OUT"
  A_INV="$(db_invariants phonerush)" || A_INV=""
  echo "$A_INV"

  echo
  echo "-- BASELINE instance: FLAWED unsafe read-modify-write, LAB ONLY ($BASELINE_URL, schema baseline, gap 50 ms) --"
  B_MODE="$(read_first_line .run/baseline.mode)"
  echo "baseline instance mode: $B_MODE"
  B_RC=0
  B_OUT="$(run_client --shoppers 10 --stock-check --key-mode unique --base "$BASELINE_URL")" || B_RC=$?
  echo "$B_OUT"
  B_INV="$(db_invariants baseline)" || B_INV=""
  echo "$B_INV"

  echo
  echo "-- the atomic schema must be unaffected by the baseline run --"
  A_INV2="$(db_invariants phonerush)" || A_INV2=""
  echo "$A_INV2"
  bash scripts/stop.sh

  b_reserved="$(kv "$B_INV" reserved)"
  b_ok="$(kv "$B_INV" inv_stock_ok)"
  b_client_reserved="$(kv "$B_OUT" reserved)"
  race="false"
  if is_int "$b_reserved" && [ "$b_reserved" -gt 3 ]; then race="true"; fi
  if is_int "$b_client_reserved" && [ "$b_client_reserved" -gt 3 ]; then race="true"; fi
  if [ "$b_ok" = "false" ]; then race="true"; fi

  echo
  echo "== BASELINE RESULT (flawed lab instance, mode=unsafe; PREDICTED: reserved > 3 or inv_stock_ok=false) =="
  echo "baseline_client_reserved=${b_client_reserved:-unknown} baseline_db_reserved=${b_reserved:-unknown} baseline_inv_stock_ok=${b_ok:-unknown} baseline_oversold=$(kv "$B_INV" oversold)"
  echo "baseline_race_observed=$race"
  if [ "$race" != "true" ]; then
    echo "WARNING: the race was not observed on this run (it is probabilistic). Re-run: bash scripts/run-scenario.sh S02-03"
    echo "         or widen the window: bash scripts/start.sh --baseline --gap-ms 200 (then repeat the commands above by hand)."
  fi

  echo
  echo "== Assertions =="
  assert_eq "atomic: FlashSaleClient exit status" "0" "$A_RC"
  assert_eq "atomic: exactly 3 reserved (client)" "3" "$(kv "$A_OUT" reserved)"
  assert_eq "atomic: 7 out_of_stock (client)" "7" "$(kv "$A_OUT" out_of_stock)"
  assert_eq "atomic: SQL reserved quantity is 3" "3" "$(kv "$A_INV" reserved)"
  assert_eq "atomic: INV-STOCK holds" "true" "$(kv "$A_INV" inv_stock_ok)"
  assert_eq "atomic: not oversold" "false" "$(kv "$A_INV" oversold)"
  assert_eq "atomic schema unaffected by the baseline run: INV-STOCK still holds" "true" "$(kv "$A_INV2" inv_stock_ok)"
  assert_eq "atomic schema unaffected by the baseline run: reserved still 3" "3" "$(kv "$A_INV2" reserved)"
  assert_eq "baseline instance is clearly the flawed one (reservation mode)" "unsafe" "$(kv "$B_MODE" reservation)"
  assert_eq "baseline instance listens on its own port" "20203" "$(kv "$B_MODE" port)"
  assert_eq "baseline: FlashSaleClient completed" "0" "$B_RC"
  assert_eq "baseline: ten carts were added (the run really happened)" "10" "$(kv "$B_OUT" carts_ok)"
  assert_eq "baseline: invariant query read the baseline schema" "baseline" "$(kv "$B_INV" schema)"
  assert_eq "baseline: fixture total is 3" "3" "$(kv "$B_INV" total)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-04
# Title            : Reservation expiry - the sweep returns exactly one unit; confirm versus expire is mutually exclusive
# Business impact  : A shopper who reserves a phone and walks away must not hold it forever, otherwise the shop sells out to ghosts.
#                    The sweep must give back exactly the reserved unit (once), a late payment must be refused after expiry, and
#                    a payment that races with the sweep must end in exactly one of CONFIRMED or EXPIRED, never both.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 30 seconds (it waits for a 6-second time to live twice).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-04   or   bash scenarios/S02-04.sh)
# Commands         : bash scripts/start.sh --ttl-seconds 6 --no-worker     (the worker is off: the scenario sweeps with POST /admin/expire)
#                    bash scripts/seed.sh --stock 3 ; PUT carts ; POST /checkout/S001/reserve ; POST /checkout/S002/reserve
#                    POST /reservations/{id}/confirm ; POST /admin/expire ; bash scripts/db.sh invariants
# Configuration key to change : phonerush.reservation.ttl-seconds (start.sh --ttl-seconds N), phonerush.expiry.worker-enabled
#                    (start.sh --no-worker), phonerush.expiry.interval-ms and batch for the worker.
# Predicted outcome (PREDICTED, not measured): a sweep before the TTL expires 0; S002 confirms (200 CONFIRMED) before the TTL; after the TTL
#                    the sweep expires exactly 1 (S001), available goes 1 -> 2 and stays 2 on a second sweep; confirming S001 now gives
#                    409 reservation_expired; in the race part every reservation ends CONFIRMED (confirm 200) or EXPIRED (confirm 409),
#                    never both, and INV-STOCK holds. Which side wins near the boundary is timing dependent and is only reported.
# Diagnostic hypotheses: double release (stock above total) means the sweep is not guarded by status; a confirmed AND expired row
#                    means confirm and expire are not mutually exclusive. Evidence: GET /reservations/{id}, db.sh invariants.
# Fix              : the two guarded UPDATEs (status = 'RESERVED' AND expires_at > :now for confirm, <= :now for expiry).
# Rollback         : bash scripts/seed.sh --stock 3 resets the fixture.
# Cleanup          : the scenario kills any background curls and stops the app (trap inside the output group); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: sweep in small batches with SKIP LOCKED, expose the oldest-due age as a metric, take time from one clock
#                    source (here the injected Clock; clock skew between replicas is an ADR 006 trade-off).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-04)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
TTL=6
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where BG_PIDS and the background jobs are
  # visible): it kills the recorded background pids (with their children) and then stops the app. The exit status is unchanged.
  BG_PIDS=""
  scenario_cleanup() { kill_background_jobs $BG_PIDS; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-04 reservation expiry (ttl ${TTL}s, worker off, sweeps by POST /admin/expire) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  bash scripts/start.sh --ttl-seconds "$TTL" --no-worker || { echo "start.sh failed"; exit 1; }
  refresh_urls
  fixture_reset 3 || { echo "fixture reset failed"; exit 1; }
  mkdir -p .run/results
  RUN_ID="$(date +%Y%m%d%H%M%S)"
  cart_put "$BASE_URL" S001
  cart_put "$BASE_URL" S002

  echo
  echo "-- part A: two reservations, confirm one, sweep too early --"
  reserve_as "$BASE_URL" S001 "s0204-a-$RUN_ID"
  R1_CODE="$HTTP_CODE"; R1_ID="$(json_val "$HTTP_BODY" reservationId)"
  reserve_as "$BASE_URL" S002 "s0204-b-$RUN_ID"
  R2_CODE="$HTTP_CODE"; R2_ID="$(json_val "$HTTP_BODY" reservationId)"
  echo "reserve S001: HTTP $R1_CODE id=$R1_ID ; reserve S002: HTTP $R2_CODE id=$R2_ID"
  confirm_as "$BASE_URL" "${R2_ID:-none}"
  CONF2_CODE="$HTTP_CODE"; CONF2_BODY="$HTTP_BODY"
  echo "confirm S002 before expiry: HTTP $CONF2_CODE $CONF2_BODY"
  admin_call POST "$BASE_URL/admin/expire"
  EARLY_CODE="$HTTP_CODE"; EARLY_EXPIRED="$(json_num "$HTTP_BODY" expired)"
  echo "sweep before the TTL: HTTP $EARLY_CODE expired=$EARLY_EXPIRED"
  INV_A="$(api_get "$BASE_URL/inventory/$SKU")" || INV_A=""
  echo "inventory: $INV_A"

  echo
  echo "-- part B: wait past the TTL, sweep, confirm too late, sweep again --"
  sleep $((TTL + 1))
  admin_call POST "$BASE_URL/admin/expire"
  SW1_CODE="$HTTP_CODE"; SW1_EXPIRED="$(json_num "$HTTP_BODY" expired)"
  echo "sweep after the TTL: HTTP $SW1_CODE expired=$SW1_EXPIRED"
  INV_B="$(api_get "$BASE_URL/inventory/$SKU")" || INV_B=""
  echo "inventory: $INV_B"
  confirm_as "$BASE_URL" "${R1_ID:-none}"
  LATE_CODE="$HTTP_CODE"; LATE_BODY="$HTTP_BODY"
  echo "confirm S001 after expiry: HTTP $LATE_CODE $LATE_BODY"
  admin_call POST "$BASE_URL/admin/expire"
  SW2_CODE="$HTTP_CODE"; SW2_EXPIRED="$(json_num "$HTTP_BODY" expired)"
  echo "second sweep: HTTP $SW2_CODE expired=$SW2_EXPIRED"
  INV_B2="$(api_get "$BASE_URL/inventory/$SKU")" || INV_B2=""
  echo "inventory: $INV_B2"
  INVS_B="$(db_invariants phonerush)" || INVS_B=""
  echo "$INVS_B"

  echo
  echo "-- part C: confirm versus sweep around the expiry boundary (5 reservations, stock 5) --"
  fixture_reset 5 || { echo "fixture reset failed"; exit 1; }
  RACE_IDS=""
  i=1
  while [ "$i" -le 5 ]; do
    cart_put "$BASE_URL" "$(shopper_id "$i")"
    reserve_as "$BASE_URL" "$(shopper_id "$i")" "s0204-r$i-$RUN_ID"
    rid="$(json_val "$HTTP_BODY" reservationId)"
    echo "reserve $(shopper_id "$i"): HTTP $HTTP_CODE id=$rid"
    RACE_IDS="$RACE_IDS$rid "
    i=$((i + 1))
  done
  N_IDS="$(printf '%s\n' $RACE_IDS | grep -c . || true)"
  # Confirms are staggered from 5.0 s to 6.6 s after the last reserve (the TTL is 6 s from each reserve), while a sweeper calls
  # /admin/expire every 0.1 s from 5 s to 8 s: some confirms land before their reservation is due, some after.
  TOKEN="$(admin_token)"
  i=1
  for rid in $RACE_IDS; do
    delay="$(awk -v i="$i" 'BEGIN { printf "%.1f", 5 + (i - 1) * 0.4 }')"
    ( sleep "$delay"; curl -sS --max-time 20 -w '\n%{http_code}' -X POST "$BASE_URL/reservations/$rid/confirm" \
        -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}' > ".run/results/s0204-confirm-$i.txt" 2>/dev/null ) &
    BG_PIDS="$BG_PIDS $!"
    i=$((i + 1))
  done
  (
    sleep 5
    j=0
    while [ "$j" -lt 30 ]; do
      curl_with_token "$TOKEN" -sS --max-time 5 -X POST "$BASE_URL/admin/expire" >/dev/null 2>&1 || true
      sleep 0.1
      j=$((j + 1))
    done
  ) &
  BG_PIDS="$BG_PIDS $!"
  unset TOKEN
  wait
  BG_PIDS=""
  admin_call POST "$BASE_URL/admin/expire"
  echo "final sweep: HTTP $HTTP_CODE expired=$(json_num "$HTTP_BODY" expired)"
  bad=0; c200=0; c409=0; st_confirmed=0; st_expired=0; st_other=0; i=1
  for rid in $RACE_IDS; do
    f=".run/results/s0204-confirm-$i.txt"
    ccode=""
    if [ -s "$f" ]; then ccode="$(tail -n 1 "$f")"; fi
    http_call "$BASE_URL/reservations/$rid"
    st="$(json_val "$HTTP_BODY" status)"
    echo "reservation $i: confirm HTTP ${ccode:-none}, final status ${st:-unknown}"
    case "$ccode" in 200) c200=$((c200 + 1)) ;; 409) c409=$((c409 + 1)) ;; *) bad=$((bad + 1)) ;; esac
    case "$st" in
      CONFIRMED) st_confirmed=$((st_confirmed + 1)); if [ "$ccode" != "200" ]; then bad=$((bad + 1)); fi ;;
      EXPIRED) st_expired=$((st_expired + 1)); if [ "$ccode" != "409" ]; then bad=$((bad + 1)); fi ;;
      *) st_other=$((st_other + 1)) ;;
    esac
    i=$((i + 1))
  done
  mixed="false"
  if [ "$st_confirmed" -gt 0 ] && [ "$st_expired" -gt 0 ]; then mixed="true"; fi
  echo "race_confirmed=$st_confirmed race_expired=$st_expired race_other=$st_other confirm_200=$c200 confirm_409=$c409 race_boundary_mixed=$mixed"
  if [ "$mixed" != "true" ]; then echo "NOTE: every reservation fell on the same side of the boundary this time; that is allowed (timing dependent)."; fi
  INVS_C="$(db_invariants phonerush)" || INVS_C=""
  echo "$INVS_C"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "reserve S001" "201" "$R1_CODE"
  assert_eq "reserve S002" "201" "$R2_CODE"
  assert_eq "confirm S002 before the TTL" "200" "$CONF2_CODE"
  assert_eq "confirmed reservation status" "CONFIRMED" "$(json_val "$CONF2_BODY" status)"
  assert_eq "sweep before the TTL answers 200" "200" "$EARLY_CODE"
  assert_eq "sweep before the TTL expires nothing" "0" "$EARLY_EXPIRED"
  assert_eq "before expiry: available 1 (3 - 2 reserved)" "1" "$(json_num "$INV_A" available)"
  assert_eq "sweep after the TTL expires exactly one reservation" "1" "$SW1_EXPIRED"
  assert_eq "after the sweep: available 2 (exactly one unit returned)" "2" "$(json_num "$INV_B" available)"
  assert_eq "confirm after expiry is 409" "409" "$LATE_CODE"
  assert_eq "confirm after expiry: error code" "reservation_expired" "$(json_val "$LATE_BODY" error)"
  assert_eq "second sweep expires nothing (idempotent)" "0" "$SW2_EXPIRED"
  assert_eq "second sweep: available still 2" "2" "$(json_num "$INV_B2" available)"
  assert_eq "SQL INV-STOCK after part B" "true" "$(kv "$INVS_B" inv_stock_ok)"
  assert_eq "SQL: one CONFIRMED unit after part B" "1" "$(kv "$INVS_B" confirmed)"
  assert_eq "race: all 5 reservations were created (ids captured)" "5" "$N_IDS"
  assert_eq "race: every confirm answered 200 or 409 and matched the final status" "0" "$bad"
  assert_eq "race: no reservation left RESERVED or unknown" "0" "$st_other"
  assert_eq "race: confirm 200 count equals CONFIRMED count" "$st_confirmed" "$c200"
  assert_eq "race: SQL INV-STOCK holds" "true" "$(kv "$INVS_C" inv_stock_ok)"
  assert_eq "race: SQL reserved quantity is 0" "0" "$(kv "$INVS_C" reserved)"
  assert_eq "race: SQL confirmed equals the CONFIRMED count" "$st_confirmed" "$(kv "$INVS_C" confirmed)"
  assert_eq "race: available = 5 - confirmed" "$((5 - st_confirmed))" "$(kv "$INVS_C" available)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-05
# Title            : Platform threads versus virtual threads on a database-bound read workload (pool size 2)
# Business impact  : "Switch on virtual threads and the service scales" is a popular claim. When the bottleneck is a small database
#                    connection pool, more threads only mean more requests WAITING for a connection. The database capacity is still
#                    pool-size / hold-time (Little's Law), so the extra concurrency shows up as queueing, timeouts or rejections.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1.5 minutes (two phases of about 17 seconds plus start-up).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-05   or   bash scenarios/S02-05.sh)
# Commands         : bash scripts/start.sh --lab --pool 2                  (platform threads)   then   ... --lab --pool 2 --vthreads
#                    bash scripts/load.sh --name s0205-LABEL -- --base URL --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0205-LABEL
#                    bash scripts/db.sh activity (sampled during the load) ; GET /admin/stats ; POST /checkout/S001/reserve during the load
#                    java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 2 --hold-ms 200
# Configuration key to change : spring.threads.virtual.enabled (start.sh --vthreads), spring.datasource.hikari.maximum-pool-size
#                    (start.sh --pool N), hold time via /lab/hold?ms= (0..5000), the read admission lane (4 permits, queue 8, wait 500 ms).
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): /lab/hold keeps one connection for 200 ms, so with pool 2 at most
#                    2 / 0.2 s = 10 successful holds per second whichever thread model serves the requests. Most of the 50 virtual
#                    users get 503 (admission_rejected or db_busy), quickly. The virtual-thread phase does NOT beat the platform phase by
#                    a meaningful factor. The checkout (own lane) is attempted during the saturation.
# Diagnostic hypotheses: (1) database-bound (pool) versus (2) thread-bound (Tomcat) versus (3) CPU-bound. Evidence: DB sessions never
#                    exceed the pool size, successful holds per second stay at or below the bound, threads are not the limit.
# Fix              : none for the physics: size the pool from the database, shed load early (bounded admission), shorten the transaction.
# Rollback         : restart without --vthreads / --pool (defaults: platform threads, pool 10).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: size pools from the database's capacity, not from the thread count; keep timeouts and admission limits in
#                    front of the pool; measure queue wait (hikaricp.connections.pending / usage) rather than thread count.
#
# Assertions are correctness and safety properties plus a mathematical ceiling; they are NOT performance claims. The measured numbers are printed
# for you to record (docs/11-PERFORMANCE.md); the predicted-direction comparison is reported, never failed.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-05)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
POOL=2
HOLD_MS=200
PLAT_RPS=""
VT_RPS=""
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-05 platform versus virtual threads, pool $POOL, 50 virtual users on /lab/hold?ms=$HOLD_MS =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."
  BOUND="$(awk -v p="$POOL" -v h="$HOLD_MS" 'BEGIN { printf "%.1f", p * 1000 / h }')"
  LIMIT="$(awk -v b="$BOUND" 'BEGIN { printf "%.1f", b * 1.5 }')"
  echo "-- Little's Law ceiling (ILLUSTRATIVE) --"
  run_tool LittleLaw --pool "$POOL" --hold-ms "$HOLD_MS" || echo "(LittleLaw tool failed; the bound is $BOUND holds per second by arithmetic)"
  echo "ceiling_holds_per_second=$BOUND (assertion tolerance: 1.5 x = $LIMIT)"

  run_phase() { # label expected-virtualThreads extra start flags...
    local label="$1" vt="$2"
    shift 2
    echo
    echo "-- phase: $label (expect virtualThreads=$vt) --"
    bash scripts/start.sh --lab --pool "$POOL" "$@" || { echo "start.sh failed"; exit 1; }
    refresh_urls
    ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
    # warm-up with a throwaway shopper (S900) so the checkout during the saturation is not the first request on a cold JVM, then reset
    warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
    mkdir -p .run/results
    cart_put "$BASE_URL" S001
    local loadfile=".run/results/s0205-$label-load.txt" samplefile=".run/results/s0205-$label-sample.txt"
    rm -f "$loadfile" "$samplefile"
    bash scripts/load.sh --name "s0205-$label" -- --base "$BASE_URL" --path "/lab/hold?ms=$HOLD_MS" --users 50 \
      --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label "s0205-$label" > "$loadfile" 2>&1 &
    LOAD_PID=$!
    # wait until the load really holds a connection (bounded 10 s), then 2 s more so the sampling starts after the warm-up
    wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
    sleep 2
    sample_db_max 5 1 "$samplefile" &
    SAMPLER_PID=$!
    sleep 1
    reserve_as "$BASE_URL" S001 "s0205-$label-$(date +%s)"
    local co_code="$HTTP_CODE" co_body="$HTTP_BODY" co_time="$HTTP_TIME"
    local stats
    stats="$(admin_get "$BASE_URL/admin/stats")"
    wait "$LOAD_PID" || true
    LOAD_PID=""
    wait "$SAMPLER_PID" || true
    SAMPLER_PID=""
    local load sample inv
    load="$(cat "$loadfile")"
    sample="$(cat "$samplefile" 2>/dev/null || true)"
    inv="$(db_invariants phonerush)" || inv=""
    bash scripts/stop.sh
    echo "-- load generator output --"
    echo "$load"
    echo "-- DB sessions sampled during the load: $sample"
    echo "-- checkout during saturation: HTTP $co_code in ${co_time}s $co_body"
    echo "-- /admin/stats during the load: $stats"
    echo "-- invariants after the load --"
    echo "$inv"

    local ok secs okrps
    ok="$(load_ok "$load")"
    secs="$(kv "$load" measured_seconds)"
    okrps="$(rate_of "$ok" "$secs")"
    echo "$label: successful_holds=$ok measured_seconds=${secs:-unknown} successful_holds_per_second=${okrps:-unknown} p95_ms=$(kv "$load" p95_ms) p99_ms=$(kv "$load" p99_ms) status_503=$(kv_or_zero "$load" status_503) ceiling=$BOUND"
    case "$label" in platform) PLAT_RPS="$okrps" ;; *) VT_RPS="$okrps" ;; esac

    echo "-- assertions for phase $label --"
    assert_ge "$label: the load generator completed requests" 1 "$(kv "$load" measured_completed)"
    assert_ge "$label: at least one hold succeeded (the service kept working)" 1 "$ok"
    assert_eq "$label: no response outside {200, 503}" "none" "$(load_unexpected_statuses "$load" "200 503")"
    assert_eq "$label: generator reports no unexpected status" "0" "$(kv "$load" unexpected)"
    assert_eq "$label: no connection errors" "0" "$(kv "$load" connection_errors)"
    assert_float_le "$label: successful holds per second stay under 1.5 x the Little's Law ceiling" "$okrps" "$LIMIT"
    assert_ge "$label: DB sampling produced data" 1 "$(kv "$sample" ok_samples)"
    assert_le "$label: DB sessions of the application never exceed the pool size ($POOL)" "$POOL" "$(kv "$sample" max_app_connections)"
    assert_eq "$label: /admin/stats reports virtualThreads=$vt" "$vt" "$(json_val "$stats" virtualThreads)"
    assert_one_of "$label: checkout during read saturation is 201 or a clean 503/504" "201 503 504" "$co_code"
    if [ "$co_code" = "503" ]; then
      assert_ne "$label: a refused checkout is never admission_rejected (reads cannot consume checkout permits)" "admission_rejected" "$(json_val "$co_body" error)"
    fi
    assert_eq "$label: SQL INV-STOCK holds" "true" "$(kv "$inv" inv_stock_ok)"
    assert_eq "$label: SQL not oversold" "false" "$(kv "$inv" oversold)"
  }

  run_phase platform false
  run_phase virtual true --vthreads

  echo
  echo "== Comparison (PREDICTED direction, reported only) =="
  echo "platform_successful_holds_per_second=${PLAT_RPS:-unknown} virtual_successful_holds_per_second=${VT_RPS:-unknown} ceiling=$BOUND"
  gain="unknown"
  if is_num "${PLAT_RPS:-}" && is_num "${VT_RPS:-}"; then
    gain="$(awk -v p="$PLAT_RPS" -v v="$VT_RPS" 'BEGIN { if (v + 0 <= (p + 0) * 1.5) print "true"; else print "false" }')"
  fi
  echo "predicted_vt_adds_no_database_capacity=$gain"
  if [ "$gain" = "false" ]; then echo "NOTE: virtual threads looked faster than predicted on this run; record it and re-check the pool size and hold time."; fi

  echo
  echo "== Assertions summary =="
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-06
# Title            : HikariCP pool size sweep (2, 5, 10) under the same hold time
# Business impact  : Pool size is the single knob that sets how many requests the database works on at once. Too small and the
#                    service queues and rejects while the database is idle; too big and the database drowns in concurrent sessions
#                    (and, across many replicas, in connections). The right number comes from measurement and arithmetic, not from habit.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 2 minutes (three phases of about 14 seconds plus start-up).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-06   or   bash scenarios/S02-06.sh)
# Commands         : for N in 2 5 10:  bash scripts/start.sh --lab --unbounded --pool N
#                    bash scripts/load.sh --name s0206-poolN -- --base URL --path '/lab/hold?ms=200' --users 50 --duration 12 --warmup 2
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0206-poolN
#                    bash scripts/db.sh activity (sampled during the load)
#                    java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool N --hold-ms 200
#                    --unbounded switches the admission lanes off so that ONLY the pool limits concurrency (with the default read lane
#                    of 4 permits, pools of 5 and 10 could never be used by /lab/hold, which is itself a lesson in layered limits).
# Configuration key to change : spring.datasource.hikari.maximum-pool-size (start.sh --pool N), connection-timeout (1000 ms),
#                    hold time via /lab/hold?ms=. Illustrative bound: successful holds per second <= pool / hold time.
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): ceilings 10, 25 and 50 successful holds per second for pools 2, 5 and 10;
#                    measured throughput rises with the pool and stays at or under each ceiling; the share of 503 db_busy answers falls as
#                    the pool grows; DB sessions of the application equal the pool size at most. Only the safety properties are asserted.
# Diagnostic hypotheses: pool too small (requests wait for a connection: hikaricp pending > 0, db_busy 503) versus database slow
#                    (statement time grows with the pool size, so the extra connections only add contention). Evidence: the sessions
#                    sampled from pg_stat_activity, the rate of successful holds, the 503 share.
# Fix              : size the pool to the database (rule of thumb: a small multiple of the core count, then measure), not to the thread count.
# Rollback         : restart without --pool (default 10).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: total connections = replicas x pool must stay under max_connections (here 100) with head-room for
#                    migrations and monitoring; put a pooler (PgBouncer) in front before adding replicas.
#
# Assertions are correctness and safety properties plus a mathematical ceiling; they are NOT performance claims. The measured numbers are printed
# for you to record; the predicted-direction check is reported, never failed.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-06)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
HOLD_MS=200
SWEEP=""
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-06 pool size sweep 2, 5, 10: 50 virtual users on /lab/hold?ms=$HOLD_MS, admission unbounded =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."

  run_pool() { # pool size
    local pool="$1" bound limit
    bound="$(awk -v p="$pool" -v h="$HOLD_MS" 'BEGIN { printf "%.1f", p * 1000 / h }')"
    limit="$(awk -v b="$bound" 'BEGIN { printf "%.1f", b * 1.5 }')"
    echo
    echo "-- phase: pool $pool (Little's Law ceiling $bound successful holds per second, ILLUSTRATIVE) --"
    run_tool LittleLaw --pool "$pool" --hold-ms "$HOLD_MS" || echo "(LittleLaw tool failed; the ceiling is $bound by arithmetic)"
    bash scripts/start.sh --lab --unbounded --pool "$pool" || { echo "start.sh failed"; exit 1; }
    refresh_urls
    ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
    mkdir -p .run/results
    local loadfile=".run/results/s0206-pool$pool-load.txt" samplefile=".run/results/s0206-pool$pool-sample.txt"
    rm -f "$loadfile" "$samplefile"
    bash scripts/load.sh --name "s0206-pool$pool" -- --base "$BASE_URL" --path "/lab/hold?ms=$HOLD_MS" --users 50 \
      --duration 12 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label "s0206-pool$pool" > "$loadfile" 2>&1 &
    LOAD_PID=$!
    # wait until the load really holds a connection (bounded 10 s), then 2 s more so the sampling starts after the warm-up
    wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
    sleep 2
    sample_db_max 4 1 "$samplefile" &
    SAMPLER_PID=$!
    wait "$LOAD_PID" || true
    LOAD_PID=""
    wait "$SAMPLER_PID" || true
    SAMPLER_PID=""
    local load sample
    load="$(cat "$loadfile")"
    sample="$(cat "$samplefile" 2>/dev/null || true)"
    bash scripts/stop.sh
    echo "-- load generator output --"
    echo "$load"
    echo "-- DB sessions sampled during the load: $sample"

    local ok secs okrps total s503 share
    ok="$(load_ok "$load")"
    secs="$(kv "$load" measured_seconds)"
    okrps="$(rate_of "$ok" "$secs")"
    total="$(kv "$load" measured_completed)"
    s503="$(kv_or_zero "$load" status_503)"
    share=""
    if is_uint "$total" && [ "$total" -gt 0 ] && is_uint "$s503"; then
      share="$(awk -v a="$s503" -v t="$total" 'BEGIN { printf "%.2f", a / t }')"
    fi
    echo "pool=$pool successful_holds=$ok successful_holds_per_second=${okrps:-unknown} ceiling=$bound status_503=$s503 share_503=${share:-unknown} p95_ms=$(kv "$load" p95_ms) p99_ms=$(kv "$load" p99_ms)"
    SWEEP="$SWEEP$pool ${okrps:-nan}
"

    echo "-- assertions for pool $pool --"
    assert_ge "pool $pool: the load generator completed requests" 1 "$total"
    assert_ge "pool $pool: at least one hold succeeded (the service kept working)" 1 "$ok"
    assert_eq "pool $pool: no response outside {200, 503}" "none" "$(load_unexpected_statuses "$load" "200 503")"
    assert_eq "pool $pool: generator reports no unexpected status" "0" "$(kv "$load" unexpected)"
    assert_eq "pool $pool: no connection errors" "0" "$(kv "$load" connection_errors)"
    assert_float_le "pool $pool: successful holds per second stay under 1.5 x the Little's Law ceiling" "$okrps" "$limit"
    assert_ge "pool $pool: DB sampling produced data" 1 "$(kv "$sample" ok_samples)"
    assert_le "pool $pool: DB sessions of the application never exceed the pool size" "$pool" "$(kv "$sample" max_app_connections)"
  }

  run_pool 2
  run_pool 5
  run_pool 10

  echo
  echo "== Sweep summary (PREDICTED direction, reported only) =="
  printf '%s' "$SWEEP" | sed 's/^/pool_and_successful_holds_per_second: /'
  monotone="$(printf '%s' "$SWEEP" | awk 'NF == 2 && $2 != "nan" { v[++n] = $2 + 0 } END { if (n < 3) { print "unknown"; exit } ok = (v[1] <= v[2] * 1.1 && v[2] <= v[3] * 1.1) ? "true" : "false"; print ok }')"
  echo "predicted_throughput_rises_with_pool=${monotone:-unknown}"
  if [ "$monotone" != "true" ]; then
    echo "NOTE: throughput did not rise with the pool on this run (the database, the host or the generator may be the limit). Record it as measured."
  fi

  echo
  echo "== Assertions summary =="
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-07
# Title            : Bounded versus unbounded admission under overload - rejection, tail latency, protected checkout
# Business impact  : During a flash sale the product page is hammered by browsers and bots. If every request is allowed to queue for
#                    the database, latency explodes for everybody INCLUDING the few people trying to pay. A bounded admission lane
#                    rejects the excess in milliseconds ("503, retry in 1 s") and keeps capacity for checkout.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1.5 minutes (two phases of about 17 seconds plus start-up).
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-07   or   bash scenarios/S02-07.sh)
# Commands         : bash scripts/start.sh --lab --pool 10                (bounded lanes: 4 permits, queue 8, wait 500 ms)
#                    bash scripts/start.sh --lab --pool 10 --unbounded    (lanes off, only the pool limits)
#                    bash scripts/load.sh --name s0207-LABEL -- --base URL --path '/lab/hold?ms=200' --users 100 --duration 15 --warmup 2
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0207-LABEL
#                    POST /checkout/S001/reserve during the load ; GET /admin/stats twice during the load ; bash scripts/db.sh activity
# Configuration key to change : phonerush.admission.mode (bounded|unbounded; unbounded needs lab), phonerush.admission.read.max-concurrent /
#                    max-queue / max-wait-ms, spring.datasource.hikari.maximum-pool-size, connection-timeout.
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): bounded phase: most of the 100 users are rejected quickly with 503
#                    admission_rejected, the p95 latency stays low, and the checkout succeeds (201). Unbounded phase: the 100 users queue
#                    for the pool, many wait the full connection timeout (1 s) and fail with 503 db_busy, the tail latency is much higher,
#                    and the checkout competes for the same pool (slower or db_busy). Only safety properties are asserted.
# Diagnostic hypotheses: queueing in front of the pool (unbounded) versus a slow database. Evidence: the 503 mix, p95/p99, the pool and
#                    lane counters in /admin/stats, DB sessions never above the pool size, and how the checkout fared.
# Fix              : bounded admission lanes (bulkhead) with a short wait, Retry-After on rejection, separate lanes for checkout and reads.
# Rollback         : restart without --unbounded (bounded is the default).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: put the same limits at the gateway as well, export rejected/queued counters, alert on queue wait, and keep the
#                    reject path cheaper than the work it protects.
#
# Assertions are correctness and safety properties; they are NOT performance claims. The measured numbers are printed for you to record;
# the predicted-direction checks are reported, never failed.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-07)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
POOL=10
B_P95=""; U_P95=""; B_SHARE=""; U_SHARE=""; B_CO=""; U_CO=""
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-07 bounded versus unbounded admission: 100 virtual users on /lab/hold?ms=200, pool $POOL =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."

  run_phase() { # label bounded|unbounded extra start flags...
    local label="$1" mode="$2"
    shift 2
    echo
    echo "-- phase: $label ($mode admission) --"
    bash scripts/start.sh --lab --pool "$POOL" "$@" || { echo "start.sh failed"; exit 1; }
    refresh_urls
    ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
    # warm-up with a throwaway shopper (S900) so the checkout during the overload is not the first request on a cold JVM, then reset
    warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
    mkdir -p .run/results
    cart_put "$BASE_URL" S001
    local loadfile=".run/results/s0207-$label-load.txt" samplefile=".run/results/s0207-$label-sample.txt"
    rm -f "$loadfile" "$samplefile"
    bash scripts/load.sh --name "s0207-$label" -- --base "$BASE_URL" --path '/lab/hold?ms=200' --users 100 \
      --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label "s0207-$label" > "$loadfile" 2>&1 &
    LOAD_PID=$!
    # wait until the load really holds a connection (bounded 10 s), then 2 s more so the sampling starts after the warm-up
    wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
    sleep 2
    sample_db_max 5 1 "$samplefile" &
    SAMPLER_PID=$!
    sleep 1
    reserve_as "$BASE_URL" S001 "s0207-$label-$(date +%s)"
    local co_code="$HTTP_CODE" co_body="$HTTP_BODY" co_time="$HTTP_TIME"
    local stats1 stats2
    stats1="$(admin_get "$BASE_URL/admin/stats")"
    sleep 2
    stats2="$(admin_get "$BASE_URL/admin/stats")"
    wait "$LOAD_PID" || true
    LOAD_PID=""
    wait "$SAMPLER_PID" || true
    SAMPLER_PID=""

    echo "-- recovery: polling GET /products/$SKU for up to 15 s after the load --"
    local k=0 rec_code="" deadline
    deadline=$(( $(date +%s) + 25 ))   # overall bound: one slow GET (up to 30 s) cannot stretch the poll
    while [ "$k" -lt 15 ] && [ "$(date +%s)" -lt "$deadline" ]; do
      http_call "$BASE_URL/products/$SKU"
      rec_code="$HTTP_CODE"
      if [ "$rec_code" = "200" ]; then break; fi
      k=$((k + 1))
      sleep 1
    done
    local load sample inv
    load="$(cat "$loadfile")"
    sample="$(cat "$samplefile" 2>/dev/null || true)"
    inv="$(db_invariants phonerush)" || inv=""
    bash scripts/stop.sh
    echo "-- load generator output --"
    echo "$load"
    echo "-- DB sessions sampled during the load: $sample"
    echo "-- checkout during overload: HTTP $co_code in ${co_time}s $co_body"
    echo "-- /admin/stats during the load (first): $stats1"
    echo "-- /admin/stats during the load (about 2 s later): $stats2"
    echo "-- recovery: GET /products/$SKU -> HTTP $rec_code after $k extra seconds"
    echo "-- invariants after the load --"
    echo "$inv"

    local ok total s503 share
    ok="$(load_ok "$load")"
    total="$(kv "$load" measured_completed)"
    s503="$(kv_or_zero "$load" status_503)"
    share=""
    if is_uint "$total" && [ "$total" -gt 0 ] && is_uint "$s503"; then
      share="$(awk -v a="$s503" -v t="$total" 'BEGIN { printf "%.2f", a / t }')"
    fi
    echo "$label: admission=$mode successful_holds=$ok status_503=$s503 rejection_rate=${share:-unknown} p50_ms=$(kv "$load" p50_ms) p95_ms=$(kv "$load" p95_ms) p99_ms=$(kv "$load" p99_ms) max_ms=$(kv "$load" max_ms) checkout_http=$co_code checkout_seconds=$co_time"
    case "$mode" in
      bounded) B_P95="$(kv "$load" p95_ms)"; B_SHARE="$share"; B_CO="$co_time" ;;
      *) U_P95="$(kv "$load" p95_ms)"; U_SHARE="$share"; U_CO="$co_time" ;;
    esac

    echo "-- assertions for phase $label --"
    assert_ge "$label: the load generator completed requests" 1 "$total"
    assert_ge "$label: at least one hold succeeded (the service kept working)" 1 "$ok"
    assert_eq "$label: no response outside {200, 503}" "none" "$(load_unexpected_statuses "$load" "200 503")"
    assert_eq "$label: generator reports no unexpected status" "0" "$(kv "$load" unexpected)"
    assert_eq "$label: no connection errors" "0" "$(kv "$load" connection_errors)"
    assert_ge "$label: DB sampling produced data" 1 "$(kv "$sample" ok_samples)"
    assert_le "$label: DB sessions of the application never exceed the pool size ($POOL)" "$POOL" "$(kv "$sample" max_app_connections)"
    assert_one_of "$label: checkout during overload is 201 or a clean 503/504" "201 503 504" "$co_code"
    if [ "$co_code" = "503" ]; then
      assert_ne "$label: a refused checkout is never admission_rejected (reads cannot consume checkout permits)" "admission_rejected" "$(json_val "$co_body" error)"
    fi
    if [ "$mode" = "bounded" ]; then
      assert_eq "$label: bounded lanes protect checkout capacity: the checkout succeeds during the read overload (PREDICTED design guarantee)" "201" "$co_code"
    fi
    assert_eq "$label: the service recovers after the load (GET /products answers 200)" "200" "$rec_code"
    assert_eq "$label: SQL INV-STOCK holds" "true" "$(kv "$inv" inv_stock_ok)"
    assert_eq "$label: SQL not oversold" "false" "$(kv "$inv" oversold)"
  }

  run_phase bounded bounded
  run_phase unbounded unbounded --unbounded

  echo
  echo "== Comparison (PREDICTED direction, reported only) =="
  echo "bounded:   rejection_rate=${B_SHARE:-unknown} p95_ms=${B_P95:-unknown} checkout_seconds=${B_CO:-unknown}"
  echo "unbounded: rejection_rate=${U_SHARE:-unknown} p95_ms=${U_P95:-unknown} checkout_seconds=${U_CO:-unknown}"
  lower="unknown"
  if is_num "${B_P95:-}" && is_num "${U_P95:-}"; then
    lower="$(awk -v b="$B_P95" -v u="$U_P95" 'BEGIN { if (b + 0 < u + 0) print "true"; else print "false" }')"
  fi
  echo "predicted_bounded_p95_lower_than_unbounded=$lower"
  slower="unknown"
  if is_num "${B_CO:-}" && is_num "${U_CO:-}"; then
    slower="$(awk -v b="$B_CO" -v u="$U_CO" 'BEGIN { if (u + 0 > b + 0) print "true"; else print "false" }')"
  fi
  echo "predicted_unbounded_checkout_slower_than_bounded=$slower"
  if [ "$lower" = "false" ] || [ "$slower" = "false" ]; then
    echo "NOTE: a predicted direction did not show on this run; record the numbers as measured and re-run before drawing conclusions."
  fi

  echo
  echo "== Assertions summary =="
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-08
# Title            : Slow SQL and pool timeout - the pool saturates, db_busy, pg_stat_activity evidence, recovery
# Business impact  : One slow query pattern (a report, a missing index, a lock wait) holds database connections for seconds. With a
#                    small pool every connection ends up held, new requests wait for one, give up after the connection timeout and
#                    the user sees "service busy". The pool, not the CPU, is what runs out - and the evidence is in the database.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1 minute.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-08   or   bash scenarios/S02-08.sh)
# Commands         : bash scripts/start.sh --lab --pool 2               (pool 2, connection timeout 1000 ms, statement timeout 2 s)
#                    bash scripts/load.sh --name s0208 -- --base URL --path '/lab/hold?ms=1500' --users 8 --duration 12 --warmup 1
#                        --timeout-ms 10000 --expect-statuses 200,503 --label s0208
#                    GET /products/PHONE-001 six times and POST /checkout/S001/reserve DURING the load
#                    bash scripts/db.sh activity (sampled during the load: pg_sleep sessions, app connections) ; bash scripts/db.sh locks
#                    after the load: poll GET /products/PHONE-001, then a checkout
# Configuration key to change : spring.datasource.hikari.maximum-pool-size (start.sh --pool N), spring.datasource.hikari.connection-timeout
#                    (1000 ms), spring.jdbc.template.query-timeout (2 s), hold time via /lab/hold?ms= (0..5000).
# Predicted outcome (PREDICTED, not measured): 2 connections are held by /lab/hold (each 1.5 s); the rest of the callers wait up to 1 s
#                    for a connection and get 503 db_busy (or admission_rejected from the read lane); pg_stat_activity shows 1-2 active
#                    sessions running pg_sleep and never more than 2 application sessions; a checkout during the saturation either
#                    succeeds (201) or is refused cleanly with 503 db_busy, NEVER with admission_rejected (the checkout lane is separate
#                    from the read lane); after the load everything recovers (GET 200, checkout 201).
# Diagnostic hypotheses: (1) slow SQL holding connections, (2) pool too small, (3) connection leak. Evidence: pg_stat_activity (state active,
#                    wait_event PgSleep, query text), hikaricp pending/active, the db_busy 503 count, recovery once the holders finish
#                    (a leak would NOT recover).
# Fix              : find and fix the slow statement (index, query shape), shorten transactions, set statement timeouts, size the pool
#                    deliberately and keep a bounded wait.
# Rollback         : restart without --pool (default 10).
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: alert on pool pending > 0 for more than a few seconds, log slow statements (log_min_duration_statement is 250 ms
#                    in compose.yaml), use pg_stat_statements to rank them, and set a statement timeout shorter than the request deadline.
#
# Assertions are correctness and safety properties; they are NOT performance claims. Counts of db_busy are printed and reported.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-08)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
POOL=2
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID, SAMPLER_PID and the background
  # jobs are visible): it kills the background load and sampler (with their children) and then stops the app. Exit status unchanged.
  LOAD_PID=""
  SAMPLER_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID" "$SAMPLER_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-08 slow SQL and pool timeout: pool $POOL, 8 virtual users holding a connection for 1500 ms each =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  bash scripts/start.sh --lab --pool "$POOL" || { echo "start.sh failed"; exit 1; }
  refresh_urls
  ensure_classes   # Maven must never run inside the timed window: the background load below starts java from target/classes
  # warm-up with a throwaway shopper (S900) so the checkout during the saturation is not the first request on a cold JVM, then reset
  warm_up "$BASE_URL" 3 || { echo "warm-up or fixture reset failed"; exit 1; }
  mkdir -p .run/results
  cart_put "$BASE_URL" S001
  LOADFILE=".run/results/s0208-load.txt"
  SAMPLEFILE=".run/results/s0208-sample.txt"
  rm -f "$LOADFILE" "$SAMPLEFILE"
  bash scripts/load.sh --name s0208 -- --base "$BASE_URL" --path '/lab/hold?ms=1500' --users 8 \
    --duration 12 --warmup 1 --timeout-ms 10000 --expect-statuses 200,503 --label s0208 > "$LOADFILE" 2>&1 &
  LOAD_PID=$!
  # wait until the load really holds a connection (bounded 10 s), then 1 s more so the sampling starts after the warm-up
  wait_load_running "$BASE_URL" 10 || echo "NOTE: /admin/stats never showed an active connection within 10 s; continuing"
  sleep 1
  sample_db_max 5 1 "$SAMPLEFILE" &
  SAMPLER_PID=$!

  echo
  echo "-- during saturation: six GET /products/$SKU (read lane, needs a connection) --"
  bad_reads=0; busy_seen=0; read_codes=""
  i=1
  while [ "$i" -le 6 ]; do
    http_call "$BASE_URL/products/$SKU"
    err="$(json_val "$HTTP_BODY" error)"
    echo "read $i: HTTP $HTTP_CODE ${err:+error=$err} in ${HTTP_TIME}s"
    read_codes="$read_codes$HTTP_CODE "
    case "$HTTP_CODE" in
      200) ;;
      503)
        case "$err" in
          db_busy) busy_seen=$((busy_seen + 1)) ;;
          admission_rejected) ;;
          *) bad_reads=$((bad_reads + 1)) ;;
        esac
        ;;
      *) bad_reads=$((bad_reads + 1)) ;;
    esac
    i=$((i + 1))
  done
  echo "-- during saturation: one checkout (own admission lane) --"
  reserve_as "$BASE_URL" S001 "s0208-co-$(date +%s)"
  CO_CODE="$HTTP_CODE"; CO_BODY="$HTTP_BODY"; CO_TIME="$HTTP_TIME"
  echo "checkout: HTTP $CO_CODE error=$(json_val "$CO_BODY" error) in ${CO_TIME}s $CO_BODY"
  echo "-- database evidence: db.sh locks --"
  bash scripts/db.sh locks || echo "(db.sh locks failed)"
  STATS="$(admin_get "$BASE_URL/admin/stats")"
  echo "/admin/stats during the load: $STATS"

  wait "$LOAD_PID" || true
  LOAD_PID=""
  wait "$SAMPLER_PID" || true
  SAMPLER_PID=""
  LOAD="$(cat "$LOADFILE")"
  SAMPLE="$(cat "$SAMPLEFILE" 2>/dev/null || true)"
  echo
  echo "-- load generator output --"
  echo "$LOAD"
  echo "-- DB sessions sampled during the load: $SAMPLE"
  S503="$(kv_or_zero "$LOAD" status_503)"
  echo "status_503_during_load=$S503 db_busy_seen_in_probe_reads=$busy_seen"
  # the headline claim of this scenario: the pool really saturated (a 503 during the load, or db_busy in a probe read)
  SATURATION_COUNT="$busy_seen"
  if is_uint "$S503"; then SATURATION_COUNT=$((S503 + busy_seen)); fi
  echo "saturation_signals=$SATURATION_COUNT max_pg_sleep_sessions=$(kv "$SAMPLE" max_pg_sleep_sessions)"
  if { is_uint "$S503" && [ "$S503" -gt 0 ]; } || [ "$busy_seen" -gt 0 ]; then
    echo "db_busy_or_rejection_observed=true"
  else
    echo "db_busy_or_rejection_observed=false"
    echo "NOTE: no 503 was seen on this run; the pool may not have saturated (check that the app really started with --pool $POOL and --lab)."
  fi

  echo
  echo "-- recovery: polling GET /products/$SKU for up to 20 s after the load --"
  k=0; REC_CODE=""
  deadline=$(( $(date +%s) + 30 ))   # overall bound: one slow GET (up to 30 s) cannot stretch the poll
  while [ "$k" -lt 20 ] && [ "$(date +%s)" -lt "$deadline" ]; do
    http_call "$BASE_URL/products/$SKU"
    REC_CODE="$HTTP_CODE"
    if [ "$REC_CODE" = "200" ]; then break; fi
    k=$((k + 1))
    sleep 1
  done
  echo "recovery: GET -> HTTP $REC_CODE after $k extra seconds"
  wait_no_pg_sleep 10 && POST_SLEEPERS="0" || POST_SLEEPERS="${SLEEPERS:-unknown}"
  echo "pg_sleep sessions after the load: $POST_SLEEPERS"
  # a second fixture reset gives the post-recovery checkout a clean slate (the checkout during saturation may have reserved S001)
  fixture_reset 3 || { echo "fixture reset failed"; exit 1; }
  cart_put "$BASE_URL" S002
  reserve_as "$BASE_URL" S002 "s0208-post-$(date +%s)"
  POST_CODE="$HTTP_CODE"
  echo "checkout after recovery: HTTP $POST_CODE"
  INV="$(db_invariants phonerush)" || INV=""
  echo "$INV"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_ge "the load generator completed requests" 1 "$(kv "$LOAD" measured_completed)"
  assert_eq "no response outside {200, 503} in the load" "none" "$(load_unexpected_statuses "$LOAD" "200 503")"
  assert_eq "generator reports no unexpected status" "0" "$(kv "$LOAD" unexpected)"
  assert_eq "no connection errors" "0" "$(kv "$LOAD" connection_errors)"
  assert_ge "DB sampling produced data" 1 "$(kv "$SAMPLE" ok_samples)"
  assert_ge "pool saturation was observed (503 during load or db_busy in probe reads)" 1 "$SATURATION_COUNT"
  assert_ge "pg_stat_activity showed at least one pg_sleep session during the load (the slow SQL is visible in the database)" 1 "$(kv "$SAMPLE" max_pg_sleep_sessions)"
  assert_le "DB sessions of the application never exceed the pool size ($POOL)" "$POOL" "$(kv "$SAMPLE" max_app_connections)"
  assert_eq "probe reads: only 200, db_busy 503 or admission_rejected 503" "0" "$bad_reads"
  assert_one_of "checkout during saturation is 201 or a clean 503/504" "201 503 504" "$CO_CODE"
  if [ "$CO_CODE" = "503" ]; then
    assert_ne "a refused checkout is never admission_rejected (the read overload cannot consume checkout permits)" "admission_rejected" "$(json_val "$CO_BODY" error)"
  fi
  assert_eq "recovery: GET /products answers 200 once the holders finish" "200" "$REC_CODE"
  assert_eq "recovery: no pg_sleep session remains (no connection leak)" "0" "$POST_SLEEPERS"
  assert_eq "recovery: a checkout succeeds after the saturation" "201" "$POST_CODE"
  assert_eq "SQL INV-STOCK holds" "true" "$(kv "$INV" inv_stock_ok)"
  assert_eq "SQL not oversold" "false" "$(kv "$INV" oversold)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-09
# Title            : synchronized pinning of virtual threads on Java 21 versus ReentrantLock (small carrier pool)
# Business impact  : Virtual threads are cheap only while they can unmount from their carrier thread when they block. On Java 21 a
#                    blocking call inside a synchronized block PINS the virtual thread: it keeps its carrier, and with a small carrier
#                    pool a handful of such requests stalls everything else. The symptom is latency with idle CPU after "just turning on
#                    virtual threads". The same wait written with a ReentrantLock does not pin.
# Prerequisites    : Java 21 on PATH with jcmd and jfr, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202
#                    free. Runtime about 1 minute.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-09   or   bash scenarios/S02-09.sh)
# Commands         : bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned
#                    bash scripts/load.sh --name s0209-nopin -- --base URL --path '/lab/nopin?ms=300' --users 20 --requests 20 --duration 30
#                        --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-nopin      (and the same with /lab/pin)
#                    bash scripts/thread-dump.sh --json (while /lab/pin is loaded) ; bash scripts/jfr.sh dump .run/s0209-dump.jfr ;
#                    bash scripts/jfr.sh pinned .run/s0209-dump.jfr
#                    --unbounded switches the admission lanes off so that rejections cannot confound the timing (it changes nothing
#                    if the pin endpoints bypass the lanes).
# Configuration key to change : spring.threads.virtual.enabled (--vthreads); -Djdk.virtualThreadScheduler.parallelism and maxPoolSize
#                    (--carriers N); the endpoints /lab/pin?ms= (synchronized) and /lab/nopin?ms= (ReentrantLock), ms capped at 5000.
# Predicted outcome (PREDICTED, ILLUSTRATIVE, not measured): with 2 carriers and 20 simultaneous requests that each wait 300 ms, /lab/nopin
#                    finishes in about 0.3-0.6 s (waiting virtual threads unmount) while /lab/pin needs about 20 x 0.3 s / 2 = 3 s
#                    (each waiting request keeps a carrier). JFR shows jdk.VirtualThreadPinned events whose stack contains the lab
#                    controller. Timing is only REPORTED; the assertions are about correctness and the evidence being produced.
# Diagnostic hypotheses: pinning (synchronized or native frame) versus a saturated downstream versus too few carriers. Evidence: the
#                    thread dump (carrier threads parked inside the pinned frames), JFR jdk.VirtualThreadPinned, -Djdk.tracePinnedThreads.
# Fix              : replace synchronized around blocking calls with java.util.concurrent locks; upgrade to a JDK without monitor pinning
#                    (JDK 24 and later, JEP 491); never shrink the carrier pool to "protect" something.
# Rollback         : restart without --vthreads / --carriers.
# Cleanup          : the scenario stops the app and the background load (trap); the database keeps running. JFR files may contain
#                    sensitive data: delete .run/ with bash scripts/reset.sh --yes
# Production adaptation: scan code for synchronized blocks around I/O, watch jdk.VirtualThreadPinned in continuous JFR, alert on carrier
#                    starvation (low CPU, rising latency), and keep the default scheduler sizes unless you can prove a need.
#
# Assertions are correctness and evidence-production checks; they are NOT performance claims. Timing and the JFR event count are reported only.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
need_cmd jcmd
need_cmd jfr
OUT="$(result_file S02-09)"
trap 'bash scripts/stop.sh >/dev/null 2>&1 || true' EXIT   # safety net for the main shell; the real cleanup is inside the group below
status=0
{
  # The cleanup trap lives INSIDE this group (a pipeline runs it in a subshell, where LOAD_PID and the background job are
  # visible): it kills the background load (with its children) and then stops the app. The exit status is unchanged.
  LOAD_PID=""
  scenario_cleanup() { kill_background_jobs "$LOAD_PID"; bash scripts/stop.sh >/dev/null 2>&1 || true; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S02-09 pinning: /lab/pin (synchronized) versus /lab/nopin (ReentrantLock), 2 carriers, 20 concurrent requests of 300 ms =="
  echo "Expectations are PREDICTIONS (ILLUSTRATIVE); the measured values below are what this run produced."
  rm -f .run/s0209.jfr .run/s0209-dump.jfr
  bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned || { echo "start.sh failed"; exit 1; }
  refresh_urls
  ensure_classes   # Maven must never run inside a timed or loaded window: the load tools start java from target/classes
  mkdir -p .run/results
  MODE="$(read_first_line .run/mode)"
  echo "instance mode: $MODE"
  STATS="$(admin_get "$BASE_URL/admin/stats")"
  echo "/admin/stats: $STATS"

  echo
  echo "-- warm-up (not measured) --"
  bash scripts/load.sh --name s0209-warm -- --base "$BASE_URL" --path '/lab/nopin?ms=50' --users 5 --requests 10 --duration 15 \
    --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-warm >/dev/null 2>&1 || echo "(warm-up failed; continuing)"

  echo
  echo "-- measured: /lab/nopin (ReentrantLock) --"
  NOPIN="$(bash scripts/load.sh --name s0209-nopin -- --base "$BASE_URL" --path '/lab/nopin?ms=300' --users 20 --requests 20 \
    --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-nopin)" || NOPIN=""
  echo "$NOPIN"
  echo
  echo "-- measured: /lab/pin (synchronized) --"
  PIN="$(bash scripts/load.sh --name s0209-pin -- --base "$BASE_URL" --path '/lab/pin?ms=300' --users 20 --requests 20 \
    --duration 30 --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-pin)" || PIN=""
  echo "$PIN"

  echo
  echo "-- evidence run: /lab/pin under load for 6 s, thread dump after 2 s --"
  EVFILE=".run/results/s0209-evidence-load.txt"
  bash scripts/load.sh --name s0209-evidence -- --base "$BASE_URL" --path '/lab/pin?ms=300' --users 20 --duration 6 \
    --warmup 0 --timeout-ms 20000 --expect-statuses 200 --label s0209-evidence > "$EVFILE" 2>&1 &
  LOAD_PID=$!
  sleep 2
  DUMP_RC=0
  DUMP_OUT="$(bash scripts/thread-dump.sh --json)" || DUMP_RC=$?
  echo "$DUMP_OUT"
  DUMP_FILE="$(kv "$DUMP_OUT" thread_dump_file)"
  wait "$LOAD_PID" || true
  LOAD_PID=""

  echo
  echo "-- JFR evidence: dump the running recording, then count pinned events --"
  JFR_RC=0
  JFR_DUMP="$(bash scripts/jfr.sh dump .run/s0209-dump.jfr)" || JFR_RC=$?
  echo "$JFR_DUMP"
  PINNED_OUT=""
  if [ "$JFR_RC" -eq 0 ]; then
    PINNED_OUT="$(bash scripts/jfr.sh pinned .run/s0209-dump.jfr)" || PINNED_OUT=""
  fi
  echo "$PINNED_OUT"
  TRACED="$(grep -c 'onPinned' .run/logs/phonerush.log 2>/dev/null || true)"
  echo "trace_pinned_log_lines=${TRACED:-0} (jdk.tracePinnedThreads output in .run/logs/phonerush.log; cumulative over runs)"
  bash scripts/stop.sh

  pin_max="$(kv "$PIN" max_ms)"
  nopin_max="$(kv "$NOPIN" max_ms)"
  echo
  echo "== Comparison (PREDICTED direction, reported only) =="
  echo "nopin: measured_seconds=$(kv "$NOPIN" measured_seconds) p50_ms=$(kv "$NOPIN" p50_ms) max_ms=${nopin_max:-unknown}"
  echo "pin:   measured_seconds=$(kv "$PIN" measured_seconds) p50_ms=$(kv "$PIN" p50_ms) max_ms=${pin_max:-unknown}"
  slower="unknown"
  if is_num "${pin_max:-}" && is_num "${nopin_max:-}"; then
    slower="$(awk -v p="$pin_max" -v n="$nopin_max" 'BEGIN { if (p + 0 > n + 0) print "true"; else print "false" }')"
  fi
  echo "predicted_pin_slower_than_nopin=$slower"
  if [ "$slower" != "true" ]; then
    echo "NOTE: /lab/pin was not slower on this run (is the JVM really on Java 21 with --carriers 2? is the endpoint's monitor shared?). Record it as measured."
  fi
  pinned_events="$(kv "$PINNED_OUT" virtual_thread_pinned_events)"
  echo "jfr_pinned_events=${pinned_events:-unknown} (PREDICTED >= 1 on Java 21)"
  if is_uint "${pinned_events:-}" && [ "$pinned_events" -ge 1 ]; then
    echo "jfr_pinned_event_observed=true"
  else
    echo "jfr_pinned_event_observed=false"
    echo "NOTE: no jdk.VirtualThreadPinned event was found; check C-06 (event name, threshold 20 ms, JDK version) before drawing conclusions."
  fi
  if [ -n "${DUMP_FILE:-}" ] && [ -f "$DUMP_FILE" ] && grep -q 'LabController' "$DUMP_FILE"; then
    echo "thread_dump_mentions_lab_controller=true"
  else
    echo "thread_dump_mentions_lab_controller=false (Thread.print does not list virtual threads; open the JSON dump for those)"
  fi

  echo
  echo "== Assertions =="
  assert_eq "instance really runs 2 carrier threads (mode file)" "2" "$(kv "$MODE" carriers)"
  assert_eq "instance really runs virtual threads (mode file)" "true" "$(kv "$MODE" vthreads)"
  assert_eq "/admin/stats reports virtualThreads=true" "true" "$(json_val "$STATS" virtualThreads)"
  assert_ge "nopin: the load generator completed requests" 1 "$(kv "$NOPIN" measured_completed)"
  assert_ge "pin: the load generator completed requests" 1 "$(kv "$PIN" measured_completed)"
  assert_eq "nopin: all 20 requests answered 200" "20" "$(kv "$NOPIN" status_200)"
  assert_eq "pin: all 20 requests answered 200" "20" "$(kv "$PIN" status_200)"
  assert_eq "nopin: generator reports no unexpected status" "0" "$(kv "$NOPIN" unexpected)"
  assert_eq "pin: generator reports no unexpected status" "0" "$(kv "$PIN" unexpected)"
  assert_eq "thread-dump.sh exit status" "0" "$DUMP_RC"
  assert_file_contains "the thread dump file is a real jcmd Thread.print output" "${DUMP_FILE:-/nonexistent}" 'Full thread dump'
  assert_eq "jfr.sh dump exit status" "0" "$JFR_RC"
  assert_eq "jfr.sh dump reported the recording file" ".run/s0209-dump.jfr" "$(kv "$JFR_DUMP" jfr_file)"
  assert_ge "jfr.sh pinned produced a count (even 0 is a valid count)" 0 "$(kv "$PINNED_OUT" virtual_thread_pinned_events)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S02-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S02-10
# Title            : Context propagation and cancellation - lost request id, deadline cancels a query, a disconnect does not
# Business impact  : Three production surprises in one scenario. (1) A request id (or user, or trace id) stored in a thread-local silently
#                    disappears when work moves to another thread, so the logs of that work cannot be correlated. (2) Without a
#                    deadline a slow query keeps its connection long after the caller lost interest; a deadline that reaches the database
#                    cancels it. (3) A client that disconnects does NOT cancel the server-side query: the work, and the connection,
#                    continue until the statement ends.
# Prerequisites    : Java 21 on PATH, Docker with the compose plugin, Maven (the first run builds), ports 20201 and 20202 free.
#                    Runtime about 1 minute.
# Working directory: week-02   (run: bash scripts/run-scenario.sh S02-10   or   bash scenarios/S02-10.sh)
# Commands         : bash scripts/start.sh --lab
#                    curl http://127.0.0.1:20201/lab/context                                  (request id on three threads)
#                    curl 'http://127.0.0.1:20201/lab/slow?ms=3000&deadlineMs=300'            (deadline: 504 deadline_exceeded)
#                    bash scripts/db.sh activity                                               (is a pg_sleep session still running?)
#                    curl --max-time 1 'http://127.0.0.1:20201/lab/slow?ms=3000'               (client gives up after 1 s, no deadline)
#                    bash scripts/db.sh activity                                               (the query may still be running)
# Configuration key to change : the X-Deadline-Ms header / deadlineMs parameter, spring.jdbc.template.query-timeout (2 s default),
#                    RequestContext.wrap for executor hand-offs; /lab/slow?ms= is capped at 5000.
# Predicted outcome (PREDICTED, not measured): /lab/context shows the request id on the request thread, NOT on the naively spawned thread,
#                    and again on the thread that used RequestContext.wrap. The deadline call returns 504 deadline_exceeded after
#                    about 0.3 s (far below 3 s) and no pg_sleep session remains. After the 1-second client disconnect the server-side
#                    query is PREDICTED to still be active shortly after (no cancellation on disconnect); it ends by itself within
#                    seconds. The "still active" observation is a soft check (timing); the other checks are assertions.
# Diagnostic hypotheses: (1) thread-local lost on a thread hand-off (naive executor); (2) missing deadline or statement timeout;
#                    (3) disconnect not propagated to the database. Evidence: the three request ids, the 504 and its elapsed time,
#                    db.sh activity (state active, query text contains pg_sleep) before and after.
# Fix              : propagate context explicitly (wrap executors, or ScopedValue on newer Java), pass a deadline down to every blocking
#                    call and to the statement timeout, treat client disconnects as best-effort only and keep statement timeouts.
# Rollback         : restart without --lab (the lab endpoints disappear).
# Cleanup          : the scenario stops the app (trap); the database keeps running. Full cleanup: bash scripts/reset.sh --yes
# Production adaptation: use the platform's context propagation (Micrometer context-propagation, OpenTelemetry), set statement_timeout and
#                    lock_timeout on the database role as a backstop, and test cancellation explicitly.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_java21
need_cmd curl
need_cmd docker
OUT="$(result_file S02-10)"
cleanup() { bash scripts/stop.sh >/dev/null 2>&1 || true; }
trap cleanup EXIT
status=0
{
  echo "== S02-10 context propagation and cancellation (lab endpoints) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  bash scripts/start.sh --lab || { echo "start.sh failed"; exit 1; }
  refresh_urls

  echo
  echo "-- part A: request id across threads (GET /lab/context) --"
  http_call "$BASE_URL/lab/context"
  CTX_CODE="$HTTP_CODE"; CTX="$HTTP_BODY"
  echo "HTTP $CTX_CODE $CTX"
  # LabController returns {"requestThread","naivePlatform","wrappedPlatform","naiveVirtual","wrappedVirtual"}; the value is the
  # request id seen on that kind of thread, or "none" when the ThreadLocal did not reach it.
  REQ_ID="$(json_val "$CTX" requestThread)"
  NAIVE_ID="$(json_val "$CTX" naivePlatform)"
  WRAPPED_ID="$(json_val "$CTX" wrappedPlatform)"
  NAIVE_VT_ID="$(json_val "$CTX" naiveVirtual)"
  WRAPPED_VT_ID="$(json_val "$CTX" wrappedVirtual)"
  echo "extracted: request_thread_id=${REQ_ID:-<none>} naive_platform_id=${NAIVE_ID:-<none>} wrapped_platform_id=${WRAPPED_ID:-<none>} naive_virtual_id=${NAIVE_VT_ID:-<none>} wrapped_virtual_id=${WRAPPED_VT_ID:-<none>}"

  echo
  echo "-- part B: deadline cancels the query (GET /lab/slow?ms=3000&deadlineMs=300) --"
  http_call "$BASE_URL/lab/slow?ms=3000&deadlineMs=300"
  DL_CODE="$HTTP_CODE"; DL_BODY="$HTTP_BODY"; DL_TIME="$HTTP_TIME"
  echo "HTTP $DL_CODE in ${DL_TIME}s $DL_BODY"
  if wait_no_pg_sleep 8; then
    DL_SLEEPERS="0"
  else
    DL_SLEEPERS="${SLEEPERS:-unknown}"
  fi
  echo "pg_sleep sessions after the deadline call: $DL_SLEEPERS"

  echo
  echo "-- part C: the client disconnects after 1 s (curl --max-time 1, no deadline) --"
  DISCONNECT_RC=0
  curl -sS --max-time 1 -o /dev/null "$BASE_URL/lab/slow?ms=3000" 2>/dev/null || DISCONNECT_RC=$?
  echo "curl exit status after the disconnect: $DISCONNECT_RC (28 = timed out, as intended)"
  AFTER="$(bash scripts/db.sh activity 2>/dev/null || true)"
  SURVIVORS="$(kv "$AFTER" pg_sleep_sessions)"
  echo "$AFTER" | sed -n '/pg_sleep_sessions=/p;/app_connections=/p'
  echo "pg_sleep sessions shortly after the disconnect: ${SURVIVORS:-unknown}"
  survived="false"
  if is_uint "${SURVIVORS:-}" && [ "$SURVIVORS" -ge 1 ]; then survived="true"; fi
  echo "server_side_query_survived_disconnect=$survived (PREDICTED true: a disconnect does not cancel the statement)"
  if [ "$survived" != "true" ]; then
    echo "NOTE: no pg_sleep session was visible right after the disconnect (timing, or the server cancelled it). Re-run; record it as measured."
  fi
  if wait_no_pg_sleep 12; then
    FINAL_SLEEPERS="0"
  else
    FINAL_SLEEPERS="${SLEEPERS:-unknown}"
  fi
  echo "pg_sleep sessions after waiting for the statement to end: $FINAL_SLEEPERS"
  http_call "$BASE_URL/products/$SKU"
  AFTER_CODE="$HTTP_CODE"
  echo "service still answers: GET /products/$SKU -> HTTP $AFTER_CODE"
  bash scripts/stop.sh

  echo
  echo "== Assertions =="
  assert_eq "GET /lab/context answers 200" "200" "$CTX_CODE"
  assert_ne "the request id was extracted from /lab/context" "none-extracted" "${REQ_ID:-none-extracted}"
  assert_ne "the request thread has a real request id (not none)" "none" "${REQ_ID:-none}"
  assert_eq "the naive platform executor thread does NOT see the request id" "none" "${NAIVE_ID:-extraction-failed}"
  assert_eq "the platform thread that used RequestContext.wrapSupplier sees the SAME request id" "$REQ_ID" "${WRAPPED_ID:-extraction-failed}"
  assert_eq "the naive virtual thread does NOT see the request id" "none" "${NAIVE_VT_ID:-extraction-failed}"
  assert_eq "the virtual thread that used RequestContext.wrapSupplier sees the SAME request id" "$REQ_ID" "${WRAPPED_VT_ID:-extraction-failed}"
  assert_eq "the deadline call is 504" "504" "$DL_CODE"
  assert_eq "the deadline call error code" "deadline_exceeded" "$(json_val "$DL_BODY" error)"
  assert_float_le "the deadline call returned long before the 3000 ms statement could finish (seconds)" "$DL_TIME" "2.5"
  assert_eq "after the deadline no pg_sleep session remains (the query was cancelled)" "0" "$DL_SLEEPERS"
  assert_eq "the disconnecting client really gave up (curl exit status 28)" "28" "$DISCONNECT_RC"
  assert_eq "the abandoned statement ends by itself (no pg_sleep session left)" "0" "$FINAL_SLEEPERS"
  assert_eq "the service still answers after the abandoned request" "200" "$AFTER_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/_mvn.sh`

`````bash
#!/usr/bin/env bash
# _mvn.sh - runs Maven inside the project folder, preferring a Maven Wrapper when one has been generated.
#
# Usage (from week-02):  bash scripts/_mvn.sh <maven arguments>
#   bash scripts/_mvn.sh -q -Dmaven.test.skip=true package     (also skips test COMPILATION; lib.sh uses exactly this)
#
# No wrapper is committed (binary wrapper files are never fabricated). Generate it once on the Mac, after checking
# 'mvn -v' prints Maven 3.9.x on Java 21:  mvn -N wrapper:wrapper -Dmaven=3.9.9   (see docs/02-SETUP.md).
set -euo pipefail
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$PROJECT_DIR"
if [ -f "./mvnw" ]; then
  echo "[phonerush] using the Maven Wrapper ./mvnw" >&2
  exec bash ./mvnw "$@"
fi
if ! command -v mvn >/dev/null 2>&1; then
  echo "[phonerush] ERROR: Maven (mvn) was not found on PATH and there is no ./mvnw" >&2
  exit 1
fi
echo "[phonerush] using installed Maven: $(command -v mvn)" >&2
exec mvn "$@"
`````

## `scripts/db-up.sh`

`````bash
#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project and waits until it is healthy. Idempotent.
#
# Usage (from week-02):  bash scripts/db-up.sh
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-admin-password and .run/db-app-password (32 random letters and digits, mode 600) ONLY when they
#      do not exist yet; they are reused until 'bash scripts/reset.sh --yes'
#   3. exports PHONERUSH_DB_ADMIN_PASSWORD and PHONERUSH_DB_PASSWORD for compose (environment only, never a command line)
#   4. docker compose -p phonerush-w02 -f compose.yaml up -d db
#   5. waits at most 90 seconds for the container health check, then proves the application role can log in over TCP
# It fails clearly when port 20202 is already used by something that is not this project's database container.
#
# SECURITY: the container environment (and therefore 'docker inspect phonerush-w02-db') shows both passwords to anyone who can run
# docker on this machine. Treat .run/ as sensitive. The init script only runs on the FIRST start with an empty volume: if you
# delete .run/ by hand but keep the volume, the new passwords will not match and step 5 fails - use reset.sh --yes instead.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) sed -n '2,16p' "$0"; exit 0 ;;
  *) sed -n '2,16p' "$0" >&2; die "unknown option: $1" ;;
esac

need_docker
mkdir -p "$RUN_DIR"

# random_secret: 32 letters and digits. 'head' closes the pipe early, which kills 'tr' with SIGPIPE; under 'pipefail' that
# would abort the script, so the pipeline runs in a subshell with pipefail switched off.
random_secret() {
  ( set +o pipefail; LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 32 )
}

ensure_secret_file() { # file
  local f="$1" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  s="$(random_secret)"
  [ "${#s}" -eq 32 ] || die "could not generate a random password (got ${#s} characters)"
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}
ensure_secret_file "$RUN_DIR/db-admin-password"
ensure_secret_file "$RUN_DIR/db-app-password"
load_db_passwords

RUNNING="$(db_container_running)"
if [ "$RUNNING" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d db"
dc up -d db >/dev/null || die "docker compose up failed (see the message above; is Docker Desktop running?)"

i=0
HEALTH=""
while [ "$i" -lt 90 ]; do
  HEALTH="$(docker inspect --format '{{.State.Health.Status}}' "$DB_CONTAINER" 2>/dev/null || true)"
  if [ "$HEALTH" = "healthy" ]; then break; fi
  if [ "$(db_container_running)" = "false" ]; then
    docker logs --tail 20 "$DB_CONTAINER" >&2 || true
    die "the database container stopped during start-up (log above)"
  fi
  i=$((i + 1))
  sleep 1
done
if [ "$HEALTH" != "healthy" ]; then
  docker logs --tail 20 "$DB_CONTAINER" >&2 || true
  die "the database did not become healthy within 90 seconds (last status: ${HEALTH:-none})"
fi

# Login check over TCP (-h 127.0.0.1 inside the container): the image's default pg_hba trusts the unix socket, but TCP uses SCRAM.
# It runs in the background and is abandoned after 30 seconds, so a hung 'docker compose exec' cannot block this script for ever.
# (The password is set inside the container by the sh -c wrapper in lib.sh; nothing secret is on a command line.)
login_check() {
  local pid i=0
  ( dc_exec_psql -q -At -c 'SELECT 1' >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge 30 ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}
if ! login_check; then
  die "the database is healthy but the application role could not log in with .run/db-app-password (or the check timed out). Either the init script db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/reset.sh --yes, then start again."
fi
log "database ready: 127.0.0.1:$DB_PORT database phonerush (container $DB_CONTAINER, schemas phonerush, baseline, phonerush_test)"
`````

## `scripts/db.sh`

`````bash
#!/usr/bin/env bash
# db.sh - looks into the PhoneRush database through psql INSIDE the project's own container.
#
# Usage (from week-02):
#   bash scripts/db.sh psql [--schema NAME] [-- <psql arguments>]
#                                                    psql as role phonerush_app on database phonerush; with no arguments and a
#                                                    terminal it is interactive; SQL can also be piped in or given with -- -c '...'.
#                                                    The session search_path is set to NAME (phonerush | baseline | phonerush_test;
#                                                    default phonerush), so unqualified table names resolve in that schema.
#   bash scripts/db.sh activity                      pg_stat_activity of database phonerush (pid, application, state, wait event,
#                                                    running time, first 80 characters of the query) plus the keys
#                                                    app_connections=N active_sessions=N pg_sleep_sessions=N
#                                                    (application sessions only: psql sessions, the 'backend' of this script, are excluded)
#   bash scripts/db.sh invariants [SCHEMA]           INV-STOCK of PHONE-001 in SCHEMA (phonerush | baseline | phonerush_test; default
#                                                    phonerush). Output keys: schema, inv_stock_ok=true|false, total, available, reserved,
#                                                    confirmed, reservations_active, oversold=true|false
#   bash scripts/db.sh plan [SCHEMA]                 EXPLAIN (ANALYZE, BUFFERS) of the checkout UPDATE and of the expiry sweep queries,
#                                                    each inside a transaction that is rolled back (nothing changes)
#   bash scripts/db.sh locks                         pg_locks joined with pg_stat_activity (database phonerush, other sessions only)
#
# SECURITY: nothing here puts the database password on a command line or in the host environment. The script runs 'sh -c' INSIDE the
# database container through 'docker compose exec'; there psql gets PGPASSWORD from the container's own PHONERUSH_DB_PASSWORD (set by
# compose.yaml) for that one process, and PGOPTIONS=-csearch_path=<validated schema>. psql connects over TCP (-h 127.0.0.1 inside the
# container) so the password is genuinely verified. Every docker command uses -p phonerush-w02.
# Reading other sessions' SQL needs the pg_monitor role that db/init/10-roles-and-schemas.sh grants to phonerush_app.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { sed -n '2,25p' "$0"; }
SUB="${1:-}"
case "$SUB" in
  ''|-h|--help) usage; [ -n "$SUB" ] && exit 0; exit 1 ;;
  psql|activity|invariants|plan|locks) shift ;;
  *) usage >&2; die "unknown subcommand: $SUB" ;;
esac

need_docker
load_db_passwords
[ "$(db_container_running)" = "true" ] || die "the database container $DB_CONTAINER is not running: bash scripts/db-up.sh"

schema_arg() { # optional schema argument -> SCHEMA (whitelisted: it is interpolated into SQL)
  SCHEMA="${1:-phonerush}"
  case "$SCHEMA" in
    phonerush|baseline|phonerush_test) ;;
    *) die "schema must be one of: phonerush, baseline, phonerush_test" ;;
  esac
}

DB_SCHEMA="phonerush"   # search_path of the psql session (the environment is ignored); only 'psql --schema NAME' changes it

case "$SUB" in
  psql)
    if [ "${1:-}" = "--schema" ]; then
      [ $# -ge 2 ] || die "--schema needs a value: phonerush, baseline or phonerush_test"
      schema_arg "$2"
      DB_SCHEMA="$SCHEMA"
      shift 2
    fi
    if [ "${1:-}" = "--" ]; then shift; fi
    if [ $# -eq 0 ] && [ -t 0 ] && [ -t 1 ]; then DB_INTERACTIVE=1; fi
    dc_exec_psql "$@"
    ;;

  activity)
    dc_exec_psql -q <<'EOSQL'
\pset footer off
SELECT pid, application_name AS app, state, wait_event_type, wait_event,
       now() - query_start AS running_for, left(query, 80) AS query
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND pid <> pg_backend_pid() AND backend_type = 'client backend'
 ORDER BY query_start NULLS LAST;
\pset format unaligned
\pset tuples_only on
SELECT 'app_connections=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND usename = 'phonerush_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend';
SELECT 'active_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND usename = 'phonerush_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND state = 'active';
SELECT 'pg_sleep_sessions=' || count(*)
  FROM pg_stat_activity
 WHERE datname = 'phonerush' AND usename = 'phonerush_app' AND application_name <> 'psql'
   AND pid <> pg_backend_pid() AND backend_type = 'client backend' AND state = 'active'
   AND query ILIKE '%pg_sleep%' AND query NOT ILIKE '%pg_stat_activity%';
EOSQL
    ;;

  invariants)
    schema_arg "${1:-}"
    # The SQL goes into a variable first (read -d ''), because a here-document containing quotes and parentheses inside $( )
    # is parsed badly by macOS bash 3.2.
    IFS= read -r -d '' SQL <<EOSQL || true
SELECT total, available, reserved, confirmed, active,
       ((available + reserved + confirmed = total) AND available >= 0 AND available <= total),
       (reserved + confirmed > total OR available < 0)
  FROM (
    SELECT i.total, i.available,
           COALESCE((SELECT sum(r.qty) FROM $SCHEMA.reservations r WHERE r.sku = i.sku AND r.status = 'RESERVED'), 0) AS reserved,
           COALESCE((SELECT sum(r.qty) FROM $SCHEMA.reservations r WHERE r.sku = i.sku AND r.status = 'CONFIRMED'), 0) AS confirmed,
           (SELECT count(*) FROM $SCHEMA.reservations r WHERE r.sku = i.sku AND r.status IN ('RESERVED', 'CONFIRMED')) AS active
      FROM $SCHEMA.inventory i
     WHERE i.sku = 'PHONE-001'
  ) x;
EOSQL
    ROW="$(printf '%s\n' "$SQL" | dc_exec_psql -q -At -F '|')" || die "the invariant query failed (is the schema initialised? start the app once so schema.sql runs)"
    [ -n "$ROW" ] || die "no inventory row for PHONE-001 in schema $SCHEMA: start the app (or the baseline instance) once, then seed it"
    IFS='|' read -r TOTAL AVAILABLE RESERVED CONFIRMED ACTIVE OKFLAG OVERFLAG <<<"$ROW"
    is_int "$TOTAL" && is_int "$AVAILABLE" && is_int "$RESERVED" && is_int "$CONFIRMED" && is_int "$ACTIVE" || die "unexpected query result: $ROW"
    case "$OKFLAG" in t) OKFLAG="true" ;; f) OKFLAG="false" ;; *) die "unexpected query result: $ROW" ;; esac
    case "$OVERFLAG" in t) OVERFLAG="true" ;; f) OVERFLAG="false" ;; *) die "unexpected query result: $ROW" ;; esac
    echo "schema=$SCHEMA"
    echo "inv_stock_ok=$OKFLAG"
    echo "total=$TOTAL"
    echo "available=$AVAILABLE"
    echo "reserved=$RESERVED"
    echo "confirmed=$CONFIRMED"
    echo "reservations_active=$ACTIVE"
    echo "oversold=$OVERFLAG"
    ;;

  plan)
    schema_arg "${1:-}"
    echo "== EXPLAIN (ANALYZE, BUFFERS) in schema $SCHEMA; every statement runs inside BEGIN ... ROLLBACK, nothing is kept =="
    echo "== Tables with a handful of rows use sequential scans; the plans only become informative on a larger data set. =="
    IFS= read -r -d '' SQL <<EOSQL || true
\echo -- 1. checkout: the atomic conditional UPDATE
BEGIN;
EXPLAIN (ANALYZE, BUFFERS) UPDATE $SCHEMA.inventory SET available = available - 1 WHERE sku = 'PHONE-001' AND available >= 1;
ROLLBACK;
\echo -- 2. expiry: the sweep query that finds due reservations
BEGIN;
EXPLAIN (ANALYZE, BUFFERS) SELECT id FROM $SCHEMA.reservations WHERE status = 'RESERVED' AND expires_at <= now() ORDER BY expires_at LIMIT 50;
ROLLBACK;
\echo -- 3. expiry: the guarded UPDATE of one reservation (the id below does not exist; the plan is what matters)
BEGIN;
EXPLAIN (ANALYZE, BUFFERS) UPDATE $SCHEMA.reservations SET status = 'EXPIRED', updated_at = now() WHERE id = '00000000-0000-0000-0000-000000000000'::uuid AND status = 'RESERVED' AND expires_at <= now();
ROLLBACK;
EOSQL
    printf '%s\n' "$SQL" | dc_exec_psql -q
    ;;

  locks)
    dc_exec_psql -q <<'EOSQL'
SELECT a.pid, l.locktype, l.mode, l.granted,
       COALESCE(l.relation::regclass::text, '-') AS relation,
       a.state, a.wait_event_type, a.wait_event, left(a.query, 60) AS query
  FROM pg_locks l
  JOIN pg_stat_activity a ON a.pid = l.pid
 WHERE a.datname = 'phonerush' AND a.pid <> pg_backend_pid()
   AND l.locktype IN ('relation', 'transactionid', 'tuple', 'advisory')
 ORDER BY l.granted, a.pid;
EOSQL
    ;;
esac
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of a running PhoneRush; exits non-zero when it is not healthy.
#
# Usage (from week-02):  bash scripts/health.sh [--baseline]
#   default     the normal instance (port from PHONERUSH_PORT, else .run/port, else 20201)
#   --baseline  the flawed baseline instance (port from .run/baseline.port, else 20203)
# Output keys: health=UP|DOWN, base_url=..., database_container=true|false|absent, then a few sample responses.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

KIND="app"
case "${1:-}" in
  '') ;;
  --baseline) KIND="baseline" ;;
  -h|--help) sed -n '2,7p' "$0"; exit 0 ;;
  *) sed -n '2,7p' "$0" >&2; die "unknown option: $1" ;;
esac

URL="$(url_of "$KIND")"
echo "kind=$KIND"
echo "base_url=$URL"
if command -v docker >/dev/null 2>&1; then
  STATE="$(db_container_running)"
  echo "database_container=${STATE:-absent}"
fi
HEALTH="$(curl -sS --max-time 5 "$URL/actuator/health" 2>/dev/null || true)"
echo "GET /actuator/health -> ${HEALTH:-<no response>}"
case "$HEALTH" in
  *'"status":"UP"'*) echo "health=UP" ;;
  *) echo "health=DOWN"; echo "UNHEALTHY: PhoneRush ($KIND) is not answering on $URL (start it with: bash scripts/start.sh)" >&2; exit 1 ;;
esac
PRODUCT="$(curl -sS --max-time 10 "$URL/products/$SKU" 2>/dev/null || true)"
echo "GET /products/$SKU -> ${PRODUCT:-<no response>}"
echo "GET /inventory/$SKU -> $(curl -sS --max-time 10 "$URL/inventory/$SKU" 2>/dev/null || echo '<no response>')"
if [ -s "$RUN_DIR/admin-token" ]; then
  echo "GET /admin/stats -> $(admin_get "$URL/admin/stats")"
fi
case "$PRODUCT" in
  *'"sku"'*) echo "HEALTHY" ;;
  *) echo "UNHEALTHY: the sample product lookup did not return a product" >&2; exit 1 ;;
esac
`````

## `scripts/jfr.sh`

`````bash
#!/usr/bin/env bash
# jfr.sh - Java Flight Recorder helper for a running PhoneRush instance and for recordings (JDK tools jcmd and jfr).
#
# Usage (from week-02):
#   bash scripts/jfr.sh start FILE.jfr [--baseline]    jcmd PID JFR.start name=phonerush settings=profile filename=FILE
#   bash scripts/jfr.sh dump FILE.jfr [--baseline]     jcmd PID JFR.dump name=phonerush filename=FILE   (recording keeps running)
#   bash scripts/jfr.sh pinned FILE.jfr                count jdk.VirtualThreadPinned events and show the most common stacks
#   bash scripts/jfr.sh summary FILE.jfr               'jfr summary' (event counts per type)
#   FILE must be a path under .run/ ending in .jfr (letters, digits, . _ / - only, no '..'). The recording name "phonerush" is
#   also what 'start.sh --jfr FILE' uses, so 'dump' works for both ways of starting a recording.
# Output keys: jfr_file=PATH (start, dump), virtual_thread_pinned_events=N (pinned).
#
# SECURITY: recordings can contain the process environment and therefore the admin token and the database password. start.sh
# disables the environment event for --jfr recordings, but 'jfr.sh start' on a RUNNING JVM uses the plain "profile" settings and
# does not. Treat every .jfr as sensitive, never share or commit one, and delete .run/ when finished (bash scripts/reset.sh --yes).
# The text layout of 'jfr print' (a line 'stackTrace = [' followed by one frame per line, closed by ']') is parsed with awk and is
# JDK-version dependent: UNVERIFIED on the Mac (check C-06, C-20); if it differs, run 'jfr print' by hand.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SUB="${1:-}"
case "$SUB" in
  -h|--help|'') sed -n '2,17p' "$0"; [ -n "$SUB" ] && exit 0; exit 1 ;;
  start|dump|pinned|summary) shift ;;
  *) sed -n '2,17p' "$0" >&2; die "unknown subcommand: $SUB" ;;
esac

FILE=""
KIND="app"
while [ $# -gt 0 ]; do
  case "$1" in
    --baseline) KIND="baseline"; shift ;;
    -*) die "unknown option: $1" ;;
    *)
      [ -z "$FILE" ] || die "only one FILE may be given"
      FILE="$1"
      shift
      ;;
  esac
done
[ -n "$FILE" ] || die "FILE.jfr is required"
printf '%s' "$FILE" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "FILE must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
case "$FILE" in *..*) die "FILE must not contain '..'" ;; esac

cd "$PROJECT_DIR"
mkdir -p "$RUN_DIR"

case "$SUB" in
  start|dump)
    PID="$(app_pid "$KIND" || true)"
    [ -n "$PID" ] || die "PhoneRush ($KIND) is not running"
    need_cmd jcmd
    if [ "$SUB" = "start" ]; then
      jcmd "$PID" JFR.start name=phonerush settings=profile "filename=$FILE"
    else
      jcmd "$PID" JFR.dump name=phonerush "filename=$FILE"
    fi
    echo "jfr_file=$FILE"
    ;;
  summary)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    jfr summary "$FILE"
    ;;
  pinned)
    [ -f "$FILE" ] || die "no such recording: $FILE"
    need_cmd jfr
    TMP="$RUN_DIR/results/jfr-pinned-$$.txt"
    mkdir -p "$RUN_DIR/results"
    trap 'rm -f "$TMP"' EXIT
    jfr print --stack-depth 64 --events jdk.VirtualThreadPinned "$FILE" > "$TMP"
    EVENTS="$(grep -c '^jdk.VirtualThreadPinned' "$TMP" || true)"
    echo "virtual_thread_pinned_events=$EVENTS"
    if [ "$EVENTS" = "0" ]; then
      echo "no jdk.VirtualThreadPinned events in $FILE (no pinned blocking longer than the event threshold, the event is disabled, or the app was not started with --vthreads)"
      exit 0
    fi
    # Per event: the first three frames form a signature; count identical signatures.
    AWK_PROGRAM='
      /stackTrace = \[/ { inStack = 1; n = 0; sig = ""; next }
      inStack {
        line = $0
        gsub(/^[ \t]+/, "", line)
        if (line == "]") {
          if (sig != "") count[sig]++
          inStack = 0
          next
        }
        if (line == "") next
        sub(/ line:.*/, "", line)
        n++
        if (n <= 3) sig = (sig == "" ? line : sig " <- " line)
      }
      END { for (s in count) printf "%7d  %s\n", count[s], s }'
    echo
    echo "== most common pinned stacks (top 3 frames), most events first =="
    ( set +o pipefail; awk "$AWK_PROGRAM" "$TMP" | sort -rn | head -n 10 )
    ;;
esac
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 02 (PhoneRush) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no ${var,,}, no mapfile). GENERATED / NOT EXECUTED: verify on the Mac
# (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project folder, and no secret is ever
# stored in a script or placed on a command line (tokens and passwords travel through environment variables, files with
# mode 600 under .run/, and curl's stdin configuration only).
#
# Two application instances can exist at the same time, identified by a "kind":
#   app       port 20201 (or --port / PHONERUSH_PORT), files .run/phonerush.pid  .run/port           .run/mode
#   baseline  port 20203 (flawed instance),            files .run/baseline.pid   .run/baseline.port  .run/baseline.mode

if [ -n "${PHONERUSH_LIB_LOADED:-}" ]; then
  return 0
fi
PHONERUSH_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, passwords, tokens, logs, result files) are readable by this user only. This umask also
# applies to the sourcing script and to the programs it starts (Maven output, the JVM's logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi
COMPOSE_PROJECT="phonerush-w02"
DB_CONTAINER="phonerush-w02-db"
DB_PORT="20202"
SKU="PHONE-001"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[phonerush] %s\n' "$*" >&2; }
die() { printf '[phonerush] ERROR: %s\n' "$*" >&2; exit 1; }
note() { printf 'NOTE  %s\n' "$*"; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# Strict signed integer: only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# Strict unsigned integer.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# Plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

# shopper_id N -> S001 .. S010
shopper_id() { printf 'S%03d' "$1"; }

read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and
# NEVER sourced, so it cannot execute code. A value must consist of letters, digits, dot, underscore or dash.
# A variable that is already exported in the environment always wins over the file. Secrets are never read from it.
ENV_KEYS="PHONERUSH_PORT PHONERUSH_HEAP PHONERUSH_POOL_SIZE PHONERUSH_TOMCAT_THREADS PHONERUSH_TTL_SECONDS"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints this so a leaking default is visible.
ENV_FROM_FILE=""
# KNOWN LIMITATION: values from ".env" (for example PHONERUSH_POOL_SIZE) also apply to scenarios that do not pass the flag
# themselves, which can change a scenario's result. start.sh prints the effective values and their source on every start.

load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
      ENV_FROM_FILE="$ENV_FROM_FILE $key"
    fi
  done < "$file"
}
load_env_file

# ----------------------------------------------------------------------------------------- instances and URLs

pid_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/baseline.pid"; else printf '%s' "$RUN_DIR/phonerush.pid"; fi; }
port_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/baseline.port"; else printf '%s' "$RUN_DIR/port"; fi; }
mode_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/baseline.mode"; else printf '%s' "$RUN_DIR/mode"; fi; }
log_file() { if [ "$1" = "baseline" ]; then printf '%s' "$RUN_DIR/logs/baseline.log"; else printf '%s' "$RUN_DIR/logs/phonerush.log"; fi; }

# kind_port <kind>: the app port is PHONERUSH_PORT, else the value start.sh persisted in .run/port, else 20201.
# The baseline port is the value start.sh persisted in .run/baseline.port, else 20203.
# (This fixes the Week 01 problem where 'start.sh --port N' was forgotten by every other script.)
kind_port() {
  local p=""
  if [ "$1" = "baseline" ]; then
    p="$(read_first_line "$RUN_DIR/baseline.port")"
    is_port "$p" || p="20203"
  else
    p="${PHONERUSH_PORT:-}"
    if ! is_port "$p"; then p="$(read_first_line "$RUN_DIR/port")"; fi
    is_port "$p" || p="20201"
  fi
  printf '%s' "$p"
}

url_of() { printf 'http://127.0.0.1:%s' "$(kind_port "$1")"; }

refresh_urls() {
  BASE_URL="$(url_of app)"
  BASELINE_URL="$(url_of baseline)"
}
refresh_urls

# ------------------------------------------------------------------------------------------------- Java

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (see docs/02-SETUP.md for the Mac commands).
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  first="$(printf '%s\n' "$out" | sed -n '1p')"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# ------------------------------------------------------------------------------------------ app process

# app_pid [kind]: prints the pid of the running instance and returns 0, or returns 1. The process command line must contain
# phonerush.jar (the same check stop.sh makes), so a pid reused by an unrelated process after a reboot is not taken for the app.
app_pid() {
  local f pid cmd
  f="$(pid_file "${1:-app}")"
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  case "$pid" in
    ''|*[!0-9]*) return 1 ;;
  esac
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$cmd" in
    *phonerush.jar*) ;;
    *) return 1 ;;
  esac
  printf '%s' "$pid"
}

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

admin_token() {
  local f="$RUN_DIR/admin-token"
  [ -f "$f" ] || die "no admin token file ($f): start the app with 'bash scripts/start.sh' first"
  cat "$f"
}

# curl_with_token <token> <curl args...>: the header goes to curl through a configuration read from standard
# input (-K -), so the token never appears in a process argument list (visible to 'ps').
curl_with_token() {
  local token="$1"
  shift
  printf 'header = "X-Admin-Token: %s"\n' "$token" | curl -K - "$@"
}

# Prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# wait_ready [seconds] [kind]: bounded wait for /actuator/health UP. Returns 1 at once when the JVM died.
wait_ready() {
  local limit="${1:-60}" kind="${2:-app}" i=0 body url rec
  url="$(url_of "$kind")"
  while [ "$i" -lt "$limit" ]; do
    # the JVM died right after launch (bad option, port clash, database refused the login): stop waiting at once.
    # start.sh records the pid of a subshell that only BECOMES the java process a moment later (exec), and app_pid insists
    # on phonerush.jar in the command line, so for the first 5 seconds a live recorded pid is accepted as it is.
    if ! app_pid "$kind" >/dev/null 2>&1; then
      rec="$(read_first_line "$(pid_file "$kind")")"
      if [ "$i" -ge 5 ] || ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$url/actuator/health" 2>/dev/null || true)"
    case "$body" in
      *'"status":"UP"'*) return 0 ;;
    esac
    i=$((i + 1))
    sleep 1
  done
  return 1
}

api_get() { curl -fsS --max-time 20 "$1"; }

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  return 0
}

# http_call <curl args...>: sets HTTP_CODE (000 on connection failure), HTTP_BODY and HTTP_TIME (seconds). Always returns 0.
http_call() {
  local raw
  raw="$(curl -sS --max-time 30 -w '\n%{http_code} %{time_total}' "$@" 2>/dev/null || true)"
  _http_parse "$raw"
}

# http_call_token <token> <curl args...>: the same, with the admin header delivered through curl's stdin configuration.
http_call_token() {
  local token="$1" raw
  shift
  raw="$(curl_with_token "$token" -sS --max-time 30 -w '\n%{http_code} %{time_total}' "$@" 2>/dev/null || true)"
  _http_parse "$raw"
}

# admin_call <METHOD> <URL> [extra curl args]: http_call_token with the token read from .run/admin-token.
admin_call() {
  local method="$1" url="$2" token
  shift 2
  token="$(admin_token)"
  http_call_token "$token" -X "$method" "$url" "$@"
}

# admin_get <URL>: prints the body of an authenticated GET (empty when it fails).
admin_get() {
  local token
  token="$(admin_token)"
  curl_with_token "$token" -sS --max-time 20 "$1" 2>/dev/null || true
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# json_val <json> <field>: the first value of "field": - a quoted string without its quotes, or a bare token such as
# true, false, null or a number. Empty when the field is absent. Does not understand escapes or nested objects.
json_val() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (substr(s, 1, 1) == "\"") {
        s = substr(s, 2)
        j = index(s, "\"")
        print substr(s, 1, j - 1)
        exit
      }
      j = match(s, /[,}\]]/)
      if (j > 0) s = substr(s, 1, j - 1)
      print s
      exit
    }
  }' <<<"$1"
}

# json_val_any <json> <field...>: the first non-empty json_val among the given field names.
json_val_any() {
  local json="$1" f v
  shift
  for f in "$@"; do
    v="$(json_val "$json" "$f")"
    if [ -n "$v" ]; then printf '%s' "$v"; return 0; fi
  done
  return 0
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent (status_<code> keys are only printed when seen).
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# uuids <text>: every UUID found in the text, one per line.
uuids() {
  grep -Eo '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}' <<<"$1" || true
}

# rate_of <count> <seconds>: count / seconds with one decimal; empty when the inputs are not numbers or seconds is 0.
rate_of() {
  if ! is_num "${1:-}" || ! is_num "${2:-}"; then return 0; fi
  awk -v a="$1" -v s="$2" 'BEGIN { if (s + 0 > 0) printf "%.1f", a / s }'
}

# load_unexpected_statuses <load output> <allowed codes separated by spaces>: prints the status_* keys that occurred
# but are NOT in the allowed list, or the word none.
load_unexpected_statuses() {
  local res
  res="$(awk -v allowed=" $2 " '
    /^status_/ {
      split($0, p, "=")
      cnt = p[2] + 0
      code = p[1]
      sub(/^status_/, "", code)
      if (cnt > 0 && index(allowed, " " code " ") == 0) printf "%s ", p[1]
    }' <<<"$1")"
  if [ -z "$res" ]; then printf 'none'; else printf '%s' "$res"; fi
}

# ------------------------------------------------------------------------------------------- assertions
# Every helper returns 0 so 'set -e' never aborts a scenario half way; failures are counted and reported at the end.
# An empty ACTUAL value is always a failure: it means the extraction (a key name, a JSON field) did not work, and an
# assertion must never pass just because both sides are empty.

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

assert_ne() { # description unwanted actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_lt() { # description limit actual (integers): actual < limit
  if is_int "$3" && [ "$3" -lt "$2" ]; then pass "$1 ($3 < $2)"; else fail "$1 (expected < $2, got '$3')"; fi
}

assert_float_ge() { # description actual threshold (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_float_le() { # description actual limit (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 <= b + 0) }'; then
    pass "$1 ($2 <= $3)"
  else
    fail "$1 (expected <= $3, got '$2')"
  fi
}

assert_one_of() { # description "allowed values separated by spaces" actual
  if [ -n "$3" ] && case " $2 " in *" $3 "*) true ;; *) false ;; esac; then
    pass "$1 ($3 in: $2)"
  else
    fail "$1 (expected one of: $2; got '$3')"
  fi
}

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

# finish_assertions: prints  scenario_result=PASS|FAIL assertions=N failed=M  and returns 0 only for PASS.
finish_assertions() {
  local total=$((PASS_COUNT + FAIL_COUNT)) verdict="FAIL"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$total" -gt 0 ]; then verdict="PASS"; fi
  printf '\nscenario_result=%s assertions=%s failed=%s\n' "$verdict" "$total" "$FAIL_COUNT"
  [ "$verdict" = "PASS" ]
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# is_stale <artefact> [with-pom]: true when a RUNTIME source file (src/main/java, src/main/resources) is newer than the artefact;
# with a second argument "pom" also when pom.xml is newer. Tests (src/test) are deliberately NOT compared: they do not end up in
# the jar or in the lab tools, and counting them made Maven run again on every call (delaying background load starts).
is_stale() {
  local newer="" d
  for d in "$PROJECT_DIR/src/main/java" "$PROJECT_DIR/src/main/resources"; do
    [ -d "$d" ] || continue
    newer="$(find "$d" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
    [ -z "$newer" ] || return 0
  done
  if [ "${2:-}" = "pom" ] && [ -f "$PROJECT_DIR/pom.xml" ]; then
    newer="$(find "$PROJECT_DIR/pom.xml" -type f -newer "$1" 2>/dev/null | head -n 1 || true)"
    [ -z "$newer" ] || return 0
  fi
  return 1
}

warn_if_stale() { # artefact [pom]
  if is_stale "$@"; then
    log "WARNING: a source file is newer than $1 - you may be measuring OLD code. Rebuild: bash scripts/_mvn.sh -q -Dmaven.test.skip=true package"
  fi
}

# ensure_jar: builds target/phonerush.jar when it is missing or older than src/main or pom.xml, then touches it so an unchanged
# tree is not rebuilt on the next call. -Dmaven.test.skip=true skips test COMPILATION as well, so a broken test source cannot
# block start.sh or a scenario. Call it once BEFORE a timed window: Maven must never run inside a measurement.
ensure_jar() {
  local jar="$PROJECT_DIR/target/phonerush.jar"
  if [ ! -f "$jar" ] || is_stale "$jar" pom; then
    log "target/phonerush.jar is missing or stale: building it (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true package ) || die "build failed; see the Maven output above"
    [ -f "$jar" ] && touch "$jar"
  fi
  [ -f "$jar" ] || die "build did not produce $jar"
  warn_if_stale "$jar" pom
}

# ensure_classes: compiles target/classes when the lab tools are missing or stale (the tools run from target/classes), then
# touches the marker class. A scenario that starts a background load calls it once, quietly, before its timed window.
ensure_classes() {
  local marker="$PROJECT_DIR/target/classes/com/senior/phonerush/lab/LoadGenerator.class"
  if [ ! -f "$marker" ] || is_stale "$marker" pom; then
    log "compiled classes are missing or stale: compiling (needs Maven and, on the first run, internet access)"
    ( cd "$PROJECT_DIR" && bash scripts/_mvn.sh -q -Dmaven.test.skip=true compile ) || die "compile failed; see the Maven output above"
    [ -f "$marker" ] && touch "$marker"
  fi
  [ -f "$marker" ] || die "compile did not produce $marker"
  warn_if_stale "$marker" pom
}

# run_tool <ClassName in com.senior.phonerush.lab> <args...>: runs one of the command-line lab tools.
run_tool() {
  local cls="$1"
  shift
  ensure_classes
  ( cd "$PROJECT_DIR" && java -cp target/classes "com.senior.phonerush.lab.$cls" "$@" )
}

run_load() { run_tool LoadGenerator "$@"; }
run_client() { run_tool FlashSaleClient "$@"; }

# --------------------------------------------------------------------------------------------- database

# dc <docker compose args...>: ALWAYS scoped to this project (-p phonerush-w02) and this compose file.
dc() { docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"; }

need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "'docker compose' (the Compose v2 plugin) is required but not available"
}

# load_db_passwords: exports the generated passwords from .run/ so compose can interpolate compose.yaml (it requires both
# variables, also for 'exec'). Nothing is printed. PGPASSWORD is deliberately NOT exported on the host: psql gets it only
# inside the container (see dc_exec_psql).
load_db_passwords() {
  local a="$RUN_DIR/db-admin-password" p="$RUN_DIR/db-app-password"
  [ -f "$a" ] && [ -f "$p" ] || die "no database password files in .run/: start the database with 'bash scripts/db-up.sh'"
  PHONERUSH_DB_ADMIN_PASSWORD="$(cat "$a")"
  PHONERUSH_DB_PASSWORD="$(cat "$p")"
  [ -n "$PHONERUSH_DB_ADMIN_PASSWORD" ] && [ -n "$PHONERUSH_DB_PASSWORD" ] || die "empty database password file in .run/"
  export PHONERUSH_DB_ADMIN_PASSWORD PHONERUSH_DB_PASSWORD
}

# load_db_passwords_for_teardown: stop/down only need compose to be able to PARSE compose.yaml (it requires both variables).
# When the password files are gone, a non-secret marker string is exported purely to satisfy the interpolation.
load_db_passwords_for_teardown() {
  if [ -f "$RUN_DIR/db-admin-password" ] && [ -f "$RUN_DIR/db-app-password" ]; then
    load_db_passwords
  else
    PHONERUSH_DB_ADMIN_PASSWORD="placeholder-compose-parse-only"
    PHONERUSH_DB_PASSWORD="placeholder-compose-parse-only"
    export PHONERUSH_DB_ADMIN_PASSWORD PHONERUSH_DB_PASSWORD
  fi
}

# db_container_running: prints true or false (empty when the container does not exist).
db_container_running() {
  docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true
}

# dc_exec_psql <psql args...>: runs psql inside the database container as the application role over TCP (so the password is
# really checked). It does NOT rely on how Compose resolves 'exec -e NAME' from the host environment: a small 'sh -c' wrapper
# runs INSIDE the container, where compose.yaml has already put PHONERUSH_DB_PASSWORD, and sets PGPASSWORD from it just for the
# psql process. No password is on any host or container command line, and the host never exports PGPASSWORD.
# The search_path comes from DB_SCHEMA (default phonerush; only phonerush, baseline or phonerush_test are accepted) and is
# handed to the wrapper as its first positional parameter, which becomes PGOPTIONS=-csearch_path=<schema>; it is never built
# from unvalidated input. Reads SQL from standard input when given. DB_INTERACTIVE=1 keeps a TTY (only db.sh psql sets it).
dc_exec_psql() {
  local schema="${DB_SCHEMA:-phonerush}"
  case "$schema" in
    phonerush|baseline|phonerush_test) ;;
    *) die "DB_SCHEMA must be one of: phonerush, baseline, phonerush_test" ;;
  esac
  if [ "${DB_INTERACTIVE:-0}" = "1" ]; then
    dc exec db sh -c 'schema="$1"; shift; PGPASSWORD="$PHONERUSH_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h 127.0.0.1 -U phonerush_app -d phonerush -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  else
    dc exec -T db sh -c 'schema="$1"; shift; PGPASSWORD="$PHONERUSH_DB_PASSWORD" PGOPTIONS="-csearch_path=$schema" exec psql -h 127.0.0.1 -U phonerush_app -d phonerush -X -v ON_ERROR_STOP=1 "$@"' sh "$schema" "$@"
  fi
}

# sample_db_max <samples 1..60> <interval seconds 1..10> <outfile>: polls 'db.sh activity' a bounded number of times and
# writes one line: ok_samples=N max_app_connections=N max_active_sessions=N max_pg_sleep_sessions=N
sample_db_max() {
  local n="$1" gap="$2" out="$3" i=0 ok=0 max_conn=0 max_act=0 max_sleep=0 res c a s
  while [ "$i" -lt "$n" ]; do
    res="$(bash "$PROJECT_DIR/scripts/db.sh" activity 2>/dev/null || true)"
    c="$(kv "$res" app_connections)"
    a="$(kv "$res" active_sessions)"
    s="$(kv "$res" pg_sleep_sessions)"
    if is_uint "$c" && is_uint "$a" && is_uint "$s"; then
      ok=$((ok + 1))
      if [ "$c" -gt "$max_conn" ]; then max_conn="$c"; fi
      if [ "$a" -gt "$max_act" ]; then max_act="$a"; fi
      if [ "$s" -gt "$max_sleep" ]; then max_sleep="$s"; fi
    fi
    i=$((i + 1))
    sleep "$gap"
  done
  printf 'ok_samples=%s max_app_connections=%s max_active_sessions=%s max_pg_sleep_sessions=%s\n' \
    "$ok" "$max_conn" "$max_act" "$max_sleep" > "$out"
}

# wait_no_pg_sleep <tries 1..30>: polls 'db.sh activity' once a second until it reports pg_sleep_sessions=0.
# Sets SLEEPERS to the last value read. Returns 0 when zero was seen, 1 otherwise.
SLEEPERS=""
wait_no_pg_sleep() {
  local tries="$1" i=0 out deadline
  deadline=$(( $(date +%s) + tries + 10 ))   # overall bound in seconds, so slow 'db.sh activity' calls cannot stretch the wait
  while [ "$i" -lt "$tries" ] && [ "$(date +%s)" -lt "$deadline" ]; do
    out="$(bash "$PROJECT_DIR/scripts/db.sh" activity 2>/dev/null || true)"
    SLEEPERS="$(kv "$out" pg_sleep_sessions)"
    if [ "$SLEEPERS" = "0" ]; then return 0; fi
    i=$((i + 1))
    sleep 1
  done
  return 1
}

# ------------------------------------------------------------------------------------ scenario conveniences

# fixture_reset <stock> [kind]: POST /admin/fixture/reset through scripts/seed.sh.
fixture_reset() {
  if [ "${2:-app}" = "baseline" ]; then
    bash "$PROJECT_DIR/scripts/seed.sh" --stock "$1" --baseline
  else
    bash "$PROJECT_DIR/scripts/seed.sh" --stock "$1"
  fi
}

# cart_put, reserve_as and confirm_as are defined below; warm_up (next) only calls them at run time.

# warm_up <base-url> <stock> [kind]: pays the one-off first-request costs (class loading, JIT, first connections, prepared
# statements) with a throwaway shopper S900 BEFORE a timed or concurrent burst: one cart PUT, one reserve, one confirm, then a
# fixture reset to <stock> so the stock and every table return to the intended state (the reset deletes S900's rows).
# Failures of the warm-up calls themselves are ignored; only a failed reset is reported (return 1).
warm_up() {
  local base="$1" stock="$2" kind="${3:-app}" rid
  cart_put "$base" S900
  reserve_as "$base" S900 "warmup-$(date +%s)"
  rid="$(json_val "$HTTP_BODY" reservationId)"
  if [ -n "$rid" ]; then confirm_as "$base" "$rid"; fi
  fixture_reset "$stock" "$kind" >/dev/null
}

# descendants_of <pid>: prints the pids of every descendant of <pid> (children, grandchildren, ...), one per line, found with
# 'ps -A -o pid= -o ppid=' only (no pkill, no killall). At most 8 generations.
descendants_of() {
  local table frontier next p kids depth=0
  table="$(ps -A -o pid= -o ppid= 2>/dev/null || true)"
  frontier="$1"
  while [ -n "$frontier" ] && [ "$depth" -lt 8 ]; do
    next=""
    for p in $frontier; do
      kids="$(awk -v p="$p" '$2 == p { print $1 }' <<<"$table")"
      if [ -n "$kids" ]; then
        printf '%s\n' "$kids"
        next="$next $(printf '%s' "$kids" | tr '\n' ' ')"
      fi
    done
    frontier="$next"
    depth=$((depth + 1))
  done
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/load.sh' has java and tee below it).
kill_tree() {
  local root="${1:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "$p" 2>/dev/null || true
  done
  return 0
}

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell ('kill $(jobs -p)' style) and for each
# extra pid given. Tolerates empty or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
kill_background_jobs() {
  local p list
  list="$(jobs -p 2>/dev/null || true)"
  for p in $list "$@"; do
    case "$p" in
      ''|*[!0-9]*) continue ;;
    esac
    kill_tree "$p"
  done
  return 0
}

# wait_load_running <base-url> [max seconds]: polls GET /admin/stats once a second until the Hikari pool reports active >= 1,
# i.e. a background load really holds a connection (instead of trusting a fixed sleep). Returns 0 when seen, 1 after the bound.
wait_load_running() {
  local base="$1" limit="${2:-10}" deadline stats act
  deadline=$(( $(date +%s) + limit ))   # an overall deadline: one slow answer cannot stretch the wait
  while [ "$(date +%s)" -lt "$deadline" ]; do
    stats="$(admin_get "$base/admin/stats")"
    act="$(json_num "$stats" active)"
    if is_uint "$act" && [ "$act" -ge 1 ]; then return 0; fi
    sleep 1
  done
  return 1
}

# prop_default <key>: the default of a key in src/main/resources/application.properties, or "unknown".
prop_default() {
  local v=""
  if [ -f "$PROJECT_DIR/src/main/resources/application.properties" ]; then
    v="$(grep -E "^$1=" "$PROJECT_DIR/src/main/resources/application.properties" 2>/dev/null | head -n 1 | cut -d= -f2- || true)"
  fi
  if [ -n "$v" ]; then printf '%s' "$v"; else printf 'unknown'; fi
}

# cart_put <base-url> <shopper>: PUT one PHONE-001 into the cart. Sets HTTP_CODE / HTTP_BODY.
cart_put() {
  http_call -X PUT "$1/carts/$2/items/$SKU" -H 'Content-Type: application/json' --data '{"qty":1}'
}

# reserve_as <base-url> <shopper> <idempotency-key>: POST the checkout. Sets HTTP_CODE / HTTP_BODY / HTTP_TIME.
reserve_as() {
  http_call -X POST "$1/checkout/$2/reserve" -H "Idempotency-Key: $3" --data-binary ''
}

# confirm_as <base-url> <reservation-id>: POST the confirm with the simulated successful payment.
confirm_as() {
  http_call -X POST "$1/reservations/$2/confirm" -H 'Content-Type: application/json' --data '{"paymentMethod":"SIMULATED_OK"}'
}

# db_invariants [schema]: prints the key=value lines of 'db.sh invariants'.
db_invariants() { bash "$PROJECT_DIR/scripts/db.sh" invariants "${1:-phonerush}"; }

# heap-independent helper for the scenarios: ok count of a LoadGenerator output = status_200 (absent key means 0).
load_ok() { kv_or_zero "$1" status_200; }
`````

## `scripts/load.sh`

`````bash
#!/usr/bin/env bash
# load.sh - thin wrapper over the bounded Java load generator (loopback targets only); saves the output under .run/results/.
#
# Usage (from week-02):
#   bash scripts/load.sh [--name NAME] -- <LoadGenerator arguments>
#   bash scripts/load.sh [--name NAME] <LoadGenerator arguments>      (the '--' is optional when the first argument is a tool option)
# Examples:
#   bash scripts/load.sh --name reads -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2
#   bash scripts/load.sh --name open  -- --base http://127.0.0.1:20201 --path /products/PHONE-001 --rate 50 --duration 15
# NAME (letters, digits, _ and -; default "load") only names the result file .run/results/load-NAME-<timestamp>.txt.
# LoadGenerator options: --base URL --path /p [--method GET|POST|PUT] [--header Name=Value]... [--body T] [--content-type T]
#   [--token-env NAME] [--users 1..200 | --rate 1..2000 [--max-inflight 1..1024]] [--duration 1..120] [--warmup 0..60]
#   [--requests 1..1000000] [--timeout-ms 100..60000] [--label T] [--expect-statuses 200,503]
# The output (key=value lines) is printed AND saved; the exit status is the tool's. Never run more than 200 users locally.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

NAME="load"
if [ "${1:-}" = "--name" ]; then
  [ $# -ge 2 ] || die "--name needs a value"
  NAME="$2"
  shift 2
fi
case "$NAME" in
  ''|*[!A-Za-z0-9_-]*) die "--name may only contain letters, digits, _ and -" ;;
esac
if [ "${1:-}" = "--" ]; then shift; fi
if [ $# -eq 0 ]; then
  sed -n '2,14p' "$0" >&2
  die "no LoadGenerator arguments given"
fi

OUT="$(result_file "load-$NAME")"
status=0
run_load "$@" 2>&1 | tee "$OUT" || status=$?
echo "load_result_file=${OUT#"$PROJECT_DIR"/}"
exit "$status"
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE: stops both application instances and the database container, removes THIS project's Compose containers,
# network and the data volume phonerush-w02-pgdata ('docker compose -p phonerush-w02 down -v'), and deletes the .run folder (logs, pid
# files, admin token, generated database passwords, JFR files, dumps, results). Opt-in only.
#
# Usage (from week-02):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens. Docker is only ever addressed with -p phonerush-w02 (never 'docker system prune', never another
# container, image, volume or network). The folder to delete is resolved with 'pwd -P' and must equal <project>/.run exactly; symbolic
# links and any other location are refused. target/ and the sources are kept. If 'down -v' FAILS, nothing is deleted (exit 1), because the
# volume would otherwise outlive the passwords stored in .run; without docker installed the .run folder is simply deleted.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  sed -n "2,10p" "$0" >&2
  echo "Refusing without --yes. This would remove the $COMPOSE_PROJECT containers and volume and delete: $RUN_DIR" >&2
  exit 1
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" --with-db || true

if command -v docker >/dev/null 2>&1 && docker compose version >/dev/null 2>&1; then
  load_db_passwords_for_teardown
  log "removing the $COMPOSE_PROJECT containers, network and volume (docker compose -p $COMPOSE_PROJECT down -v)"
  if ! dc down -v; then
    # Deleting .run now would destroy the database passwords while the data volume (initialised with them) survives: the next
    # db-up.sh would generate NEW passwords that the old volume does not accept. So stop here and leave .run untouched.
    log "ERROR: 'docker compose -p $COMPOSE_PROJECT down -v' failed (see above); .run/ was NOT deleted."
    log "Fix the cause (is Docker Desktop running?) and run 'bash scripts/reset.sh --yes' again, or remove the leftovers by hand"
    log "  docker compose -p $COMPOSE_PROJECT -f compose.yaml down -v   (and/or: docker volume rm $COMPOSE_PROJECT-pgdata)"
    log "and only then delete the .run folder."
    exit 1
  fi
else
  log "docker compose is not available: containers and volume were not touched"
fi

if [ ! -e "$RUN_DIR" ]; then
  log "no .run folder to delete"
  exit 0
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
rm -rf -- "$REAL"
log "removed $REAL"
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 02 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-02):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S02-07       run a single scenario (ids S02-01 .. S02-10)
#   bash scripts/run-scenario.sh all          run S02-01 .. S02-10 sequentially and print a PASS/FAIL table
#
# Scenarios start and stop their own application instance(s) through scripts/start.sh and scripts/stop.sh and are bounded by their
# own durations; the database container is started by scripts/db-up.sh and left running. Only one scenario runs at a time.
# A scenario exits 0 for PASS and non-zero for FAIL and prints a final line
#   scenario_result=PASS|FAIL assertions=N failed=M
# A PASS here means the scripted assertions held on that run on that machine; it is not a performance claim. Output is saved
# under .run/results/.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"

title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id
  for f in "$PROJECT_DIR"/scenarios/S02-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
}

run_one() { # id -> exit status of the scenario
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S02-(0[1-9]|10)$' || die "invalid scenario id: $id (expected S02-01 .. S02-10)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  bash "$PROJECT_DIR/scenarios/$id.sh" || status=$?
  return "$status"
}

case "$ARG" in
  -h|--help) sed -n '2,15p' "$0" ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    for f in "$PROJECT_DIR"/scenarios/S02-[0-9][0-9].sh; do
      id="$(basename "$f" .sh)"
      rc=0
      run_one "$id" || rc=$?
      bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
      if [ "$rc" -eq 0 ]; then verdict="PASS"; else verdict="FAIL"; FAILED=$((FAILED + 1)); fi
      SUMMARY="$SUMMARY$id  $verdict  $(title_of "$f")
"
    done
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "failed=$FAILED"
    [ "$FAILED" -eq 0 ]
    ;;
  *) run_one "$ARG" ;;
esac
`````

## `scripts/seed.sh`

`````bash
#!/usr/bin/env bash
# seed.sh - resets the fixture of a RUNNING instance: stock back to N, all carts, reservations and stock events of THAT
# instance's schema deleted (POST /admin/fixture/reset?stock=N&confirm=RESET-PHONERUSH).
#
# Usage (from week-02):
#   bash scripts/seed.sh [--stock N] [--baseline] [--port N]
#     --stock N    new stock, 0..1000 (default 3: the flash-sale fixture)
#     --baseline   target the flawed baseline instance (schema "baseline") instead of the normal one
#     --port N     target an instance on another port (1024..65535); default is read from .run/ like every other script
# Output keys: seed_instance=app|baseline  seed_url=URL  seed_stock=N  then the server's JSON answer.
# The admin token is read from .run/admin-token and sent through curl's stdin configuration, never on a command line.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

STOCK="3"
KIND="app"
PORT=""
while [ $# -gt 0 ]; do
  case "$1" in
    --stock) [ $# -ge 2 ] || die "--stock needs a value"; STOCK="$2"; shift 2 ;;
    --baseline) KIND="baseline"; shift ;;
    --port) [ $# -ge 2 ] || die "--port needs a value"; PORT="$2"; shift 2 ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) sed -n '2,11p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
is_int "$STOCK" || die "--stock must be an integer"
{ [ "$STOCK" -ge 0 ] && [ "$STOCK" -le 1000 ]; } || die "--stock must be between 0 and 1000"
if [ -n "$PORT" ]; then is_port "$PORT" || die "--port must be a number between 1024 and 65535"; fi
need_cmd curl

if [ -n "$PORT" ]; then URL="http://127.0.0.1:$PORT"; else URL="$(url_of "$KIND")"; fi
[ "$(http_status "$URL/actuator/health" 5)" != "000" ] || die "no PhoneRush answers on $URL: start it first (bash scripts/start.sh$([ "$KIND" = "baseline" ] && echo ' --baseline'))"

admin_call POST "$URL/admin/fixture/reset?stock=$STOCK&confirm=RESET-PHONERUSH"
if [ "$HTTP_CODE" != "200" ]; then
  die "fixture reset on $URL failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
fi
GOT="$(json_num "$HTTP_BODY" stock)"
[ "$GOT" = "$STOCK" ] || die "fixture reset answered without the expected stock ($STOCK): $HTTP_BODY"
echo "seed_instance=$KIND"
echo "seed_url=$URL"
echo "seed_stock=$GOT"
echo "$HTTP_BODY"
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts PhoneRush in the background (loopback only), after making sure the database container is up.
#
# Usage (from week-02):
#   bash scripts/start.sh [--heap 512m] [--vthreads [--carriers N]] [--lab [--unbounded] [--gap-ms N]]
#                         [--pool N] [--tomcat-threads N] [--ttl-seconds N] [--checkout-max-wait-ms N] [--no-worker]
#                         [--baseline] [--port N] [--jfr .run/FILE.jfr] [--trace-pinned]
#
#   --heap 512m        -Xms and -Xmx (default PHONERUSH_HEAP or 512m)
#   --vthreads         serve requests on Java 21 virtual threads (-Dspring.threads.virtual.enabled=true)
#   --carriers N       with --vthreads: -Djdk.virtualThreadScheduler.parallelism=N and ...maxPoolSize=N (1..64)
#   --lab              enable the /lab/* endpoints (PHONERUSH_LAB_ENABLED=true)
#   --unbounded        admission lanes unbounded (PHONERUSH_ADMISSION_MODE=unbounded); requires --lab
#   --gap-ms N         widen the unsafe read-modify-write window (PHONERUSH_LAB_UNSAFE_GAP_MS, 0..5000); requires --lab
#   --pool N           HikariCP maximum-pool-size AND minimum-idle (SPRING_DATASOURCE_HIKARI_..., 1..100)
#   --tomcat-threads N SERVER_TOMCAT_THREADS_MAX (1..1000)
#   --ttl-seconds N    reservation time to live (PHONERUSH_RESERVATION_TTL_SECONDS, 1..86400)
#   --checkout-max-wait-ms N   how long a checkout may wait for an admission permit (PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS,
#                      100..60000; application default 500). Scenarios with a first burst of concurrent checkouts use 5000.
#   --no-worker        disable the background expiry worker (PHONERUSH_EXPIRY_WORKER_ENABLED=false); scenarios call /admin/expire
#   --baseline         start the SECOND, flawed instance: port 20203, schema "baseline", PHONERUSH_RESERVATION_MODE=unsafe,
#                      implies --lab, own pid/log/port files (.run/baseline.*). It can run next to the normal instance.
#   --port N           port of this instance (1024..65535; default PHONERUSH_PORT or 20201; baseline default 20203)
#   --jfr FILE         record with Java Flight Recorder (recording named "phonerush"); FILE must start with .run/ and end in .jfr
#   --trace-pinned     add -Djdk.tracePinnedThreads=short (prints a line when a virtual thread blocks while pinned)
#
# KNOWN LIMITATION: PHONERUSH_POOL_SIZE, PHONERUSH_TOMCAT_THREADS and PHONERUSH_TTL_SECONDS from the environment or from .env also
# apply to scenarios that do not pass the flag themselves. Every start therefore prints one line each (pool, tomcat threads, ttl,
# checkout wait) with the effective value and where it came from: flag, environment, .env or application default.
#
# The chosen port and mode are persisted to .run/port + .run/mode (baseline: .run/baseline.port + .run/baseline.mode), and every other
# script reads them, so a non-default --port is not forgotten (Week 01 defect). If PHONERUSH_PORT is exported it overrides .run/port.
#
# SECURITY: a random admin token is generated for every run of the first instance into .run/admin-token (mode 600), and REUSED by
# the second instance while the first is still running (both must accept the same token file). The token goes to the JVM ONLY
# through the environment variable PHONERUSH_ADMIN_TOKEN, the database password ONLY through PHONERUSH_DB_PASSWORD (read from
# .run/db-app-password); neither is on a command line and neither is printed. JFR event jdk.InitialEnvironmentVariable is switched
# off for --jfr recordings so the environment is not written to the file (UNVERIFIED option syntax, check C-17/C-20), but heap
# dumps and 'ps eww' can still show it: treat .run/ as sensitive and delete it with: bash scripts/reset.sh --yes
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

HEAP="${PHONERUSH_HEAP:-512m}"
POOL="${PHONERUSH_POOL_SIZE:-}"
TOMCAT="${PHONERUSH_TOMCAT_THREADS:-}"
TTL="${PHONERUSH_TTL_SECONDS:-}"
CHECKOUT_WAIT="${PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS:-}"
# where each tunable came from (printed at start): flag | environment | .env | (empty = application default)
POOL_SRC=""; TOMCAT_SRC=""; TTL_SRC=""; CHECKOUT_WAIT_SRC=""
env_src() { # ENV_VAR_NAME -> "environment" or ".env" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}
if [ -n "$POOL" ]; then POOL_SRC="$(env_src PHONERUSH_POOL_SIZE)"; fi
if [ -n "$TOMCAT" ]; then TOMCAT_SRC="$(env_src PHONERUSH_TOMCAT_THREADS)"; fi
if [ -n "$TTL" ]; then TTL_SRC="$(env_src PHONERUSH_TTL_SECONDS)"; fi
if [ -n "$CHECKOUT_WAIT" ]; then CHECKOUT_WAIT_SRC="environment (PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS)"; fi
VTHREADS="false"
CARRIERS=""
LAB="false"
UNBOUNDED="false"
GAP=""
NOWORKER="false"
BASELINE="false"
PORT=""
JFR=""
TRACE_PINNED="false"

usage() { sed -n '2,39p' "$0"; }
need_val() { # option, then the argument list from the caller: the value must exist and must not look like an option
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}

while [ $# -gt 0 ]; do
  case "$1" in
    --heap) need_val "$@"; HEAP="$2"; shift 2 ;;
    --vthreads) VTHREADS="true"; shift ;;
    --carriers) need_val "$@"; CARRIERS="$2"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --unbounded) UNBOUNDED="true"; shift ;;
    --gap-ms) need_val "$@"; GAP="$2"; shift 2 ;;
    --pool) need_val "$@"; POOL="$2"; POOL_SRC="flag --pool"; shift 2 ;;
    --tomcat-threads) need_val "$@"; TOMCAT="$2"; TOMCAT_SRC="flag --tomcat-threads"; shift 2 ;;
    --ttl-seconds) need_val "$@"; TTL="$2"; TTL_SRC="flag --ttl-seconds"; shift 2 ;;
    --checkout-max-wait-ms) need_val "$@"; CHECKOUT_WAIT="$2"; CHECKOUT_WAIT_SRC="flag --checkout-max-wait-ms"; shift 2 ;;
    --no-worker) NOWORKER="true"; shift ;;
    --baseline) BASELINE="true"; shift ;;
    --port) need_val "$@"; PORT="$2"; shift 2 ;;
    --jfr) need_val "$@"; JFR="$2"; shift 2 ;;
    --trace-pinned) TRACE_PINNED="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    *) usage >&2; die "unknown option: $1" ;;
  esac
done

range_check() { # name value min max
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

KIND="app"
if [ "$BASELINE" = "true" ]; then KIND="baseline"; LAB="true"; fi
if [ -z "$PORT" ]; then
  if [ "$KIND" = "baseline" ]; then PORT="20203"; else PORT="${PHONERUSH_PORT:-20201}"; fi
fi

printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
is_port "$PORT" || die "--port must be a number between 1024 and 65535"
[ "$PORT" != "20202" ] || die "port 20202 is the database port"
if [ -n "$CARRIERS" ]; then
  range_check "--carriers" "$CARRIERS" 1 64
  [ "$VTHREADS" = "true" ] || die "--carriers only makes sense with --vthreads"
fi
if [ -n "$GAP" ]; then
  range_check "--gap-ms" "$GAP" 0 5000
  [ "$LAB" = "true" ] || die "--gap-ms is a lab-only amplifier: add --lab"
fi
if [ -n "$POOL" ]; then range_check "--pool" "$POOL" 1 100; fi
if [ -n "$TOMCAT" ]; then range_check "--tomcat-threads" "$TOMCAT" 1 1000; fi
if [ -n "$TTL" ]; then range_check "--ttl-seconds" "$TTL" 1 86400; fi
if [ -n "$CHECKOUT_WAIT" ]; then range_check "--checkout-max-wait-ms" "$CHECKOUT_WAIT" 100 60000; fi
if [ "$UNBOUNDED" = "true" ] && [ "$LAB" != "true" ]; then die "--unbounded is a lab-only flawed baseline: add --lab"; fi
if [ -n "$JFR" ]; then
  printf '%s' "$JFR" | grep -Eq '^\.run/[A-Za-z0-9._/-]+\.jfr$' || die "--jfr must be a path under .run/ ending in .jfr, using only letters, digits, . _ / -"
  case "$JFR" in *..*) die "--jfr must not contain '..'" ;; esac
fi

require_java21
need_cmd curl
mkdir -p "$RUN_DIR/logs"

if pid="$(app_pid "$KIND")"; then
  die "the $KIND instance is already running (pid $pid). Stop it first: bash scripts/stop.sh --only $KIND"
fi
rm -f "$(pid_file "$KIND")" "$(port_file "$KIND")" "$(mode_file "$KIND")"
if port_in_use "$PORT"; then
  die "port $PORT on 127.0.0.1 is already in use by something else. Pick another with --port N"
fi

bash "$PROJECT_DIR/scripts/db-up.sh" || die "the database could not be started (see above)"
ensure_jar

# Admin token: new one when nothing is running; reused when the other instance is still up (it was started with that token).
OTHER="baseline"
if [ "$KIND" = "baseline" ]; then OTHER="app"; fi
TOKEN=""
if app_pid "$OTHER" >/dev/null 2>&1 && [ -s "$RUN_DIR/admin-token" ]; then
  TOKEN="$(cat "$RUN_DIR/admin-token")"
else
  new_token() {
    if command -v openssl >/dev/null 2>&1; then
      openssl rand -hex 24
    else
      od -An -N24 -tx1 /dev/urandom | tr -d ' \n'
    fi
  }
  TOKEN="$(new_token)"
  [ -n "$TOKEN" ] || die "could not generate an admin token"
  printf '%s' "$TOKEN" > "$RUN_DIR/admin-token"
  chmod 600 "$RUN_DIR/admin-token"
fi
DBPW="$(cat "$RUN_DIR/db-app-password")"
[ -n "$DBPW" ] || die "empty .run/db-app-password: run 'bash scripts/reset.sh --yes' and start again"

JVM_OPTS=("-Xms$HEAP" "-Xmx$HEAP" "-XX:+UseG1GC")
if [ "$VTHREADS" = "true" ]; then JVM_OPTS+=("-Dspring.threads.virtual.enabled=true"); fi
if [ -n "$CARRIERS" ]; then
  JVM_OPTS+=("-Djdk.virtualThreadScheduler.parallelism=$CARRIERS" "-Djdk.virtualThreadScheduler.maxPoolSize=$CARRIERS")
fi
if [ "$TRACE_PINNED" = "true" ]; then JVM_OPTS+=("-Djdk.tracePinnedThreads=short"); fi
if [ -n "$JFR" ]; then
  JVM_OPTS+=("-XX:StartFlightRecording=name=phonerush,filename=$JFR,settings=profile,dumponexit=true,jdk.InitialEnvironmentVariable#enabled=false")
fi
APP_ARGS=("--server.port=$PORT")

DB_URL="jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush"
RESERVATION_MODE="atomic"
if [ "$KIND" = "baseline" ]; then
  DB_URL="jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=baseline"
  RESERVATION_MODE="unsafe"
fi
ADMISSION="bounded"
if [ "$UNBOUNDED" = "true" ]; then ADMISSION="unbounded"; fi

LOG="$(log_file "$KIND")"
cd "$PROJECT_DIR"
# One line per tunable: effective value and where it came from (a default from .env or the environment can leak into a scenario).
effective_line() { # label value source application-property-key
  if [ -n "$2" ]; then
    log "effective $1 = $2  (source: $3)"
  else
    log "effective $1 = $(prop_default "$4")  (source: application default, application.properties)"
  fi
}
effective_line "hikari pool size      " "$POOL" "$POOL_SRC" "spring.datasource.hikari.maximum-pool-size"
effective_line "tomcat threads max    " "$TOMCAT" "$TOMCAT_SRC" "server.tomcat.threads.max"
effective_line "reservation ttl (s)   " "$TTL" "$TTL_SRC" "phonerush.reservation.ttl-seconds"
effective_line "checkout max wait (ms)" "$CHECKOUT_WAIT" "$CHECKOUT_WAIT_SRC" "phonerush.admission.checkout.max-wait-ms"
log "starting $KIND: heap=$HEAP vthreads=$VTHREADS carriers=${CARRIERS:-default} lab=$LAB admission=$ADMISSION reservation=$RESERVATION_MODE pool=${POOL:-default} tomcat-threads=${TOMCAT:-default} ttl=${TTL:-default} checkout-wait-ms=${CHECKOUT_WAIT:-default} worker=$([ "$NOWORKER" = "true" ] && echo off || echo on) port=$PORT"

# The environment is assembled inside a subshell that then exec's java, so values live only in that process's environment
# (never in the argument list of 'env' or of anything else). $! is the pid of the subshell, which becomes the JVM.
(
  export PHONERUSH_ADMIN_TOKEN="$TOKEN"
  export PHONERUSH_DB_PASSWORD="$DBPW"
  export PHONERUSH_DB_URL="$DB_URL"
  export PHONERUSH_RESERVATION_MODE="$RESERVATION_MODE"
  export PHONERUSH_ADMISSION_MODE="$ADMISSION"
  unset PHONERUSH_DB_ADMIN_PASSWORD PGPASSWORD PHONERUSH_PORT
  if [ "$LAB" = "true" ]; then export PHONERUSH_LAB_ENABLED="true"; fi
  if [ -n "$GAP" ]; then export PHONERUSH_LAB_UNSAFE_GAP_MS="$GAP"; fi
  if [ -n "$TTL" ]; then export PHONERUSH_RESERVATION_TTL_SECONDS="$TTL"; fi
  if [ "$NOWORKER" = "true" ]; then export PHONERUSH_EXPIRY_WORKER_ENABLED="false"; fi
  if [ -n "$POOL" ]; then
    export SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE="$POOL"
    export SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE="$POOL"
  fi
  if [ -n "$TOMCAT" ]; then export SERVER_TOMCAT_THREADS_MAX="$TOMCAT"; fi
  if [ -n "$CHECKOUT_WAIT" ]; then export PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS="$CHECKOUT_WAIT"; fi
  exec nohup java "${JVM_OPTS[@]}" -jar target/phonerush.jar "${APP_ARGS[@]}" >> "$LOG" 2>&1 < /dev/null
) &
echo "$!" > "$(pid_file "$KIND")"
unset TOKEN DBPW

printf '%s\n' "$PORT" > "$(port_file "$KIND")"
printf 'kind=%s port=%s heap=%s vthreads=%s carriers=%s lab=%s admission=%s reservation=%s pool=%s tomcat_threads=%s gap_ms=%s ttl_seconds=%s checkout_wait_ms=%s worker=%s jfr=%s\n' \
  "$KIND" "$PORT" "$HEAP" "$VTHREADS" "${CARRIERS:-none}" "$LAB" "$ADMISSION" "$RESERVATION_MODE" "${POOL:-default}" "${TOMCAT:-default}" \
  "${GAP:-0}" "${TTL:-default}" "${CHECKOUT_WAIT:-default}" "$([ "$NOWORKER" = "true" ] && echo off || echo on)" "${JFR:-none}" > "$(mode_file "$KIND")"

if [ "$KIND" = "app" ]; then
  if [ -n "${PHONERUSH_PORT:-}" ] && [ "$PHONERUSH_PORT" != "$PORT" ]; then
    log "WARNING: PHONERUSH_PORT=$PHONERUSH_PORT is exported and differs from --port $PORT; other scripts prefer PHONERUSH_PORT. Unset it or set it to $PORT."
  fi
  PHONERUSH_PORT="$PORT"
fi

if wait_ready 90 "$KIND"; then
  log "ready: http://127.0.0.1:$PORT  ($KIND, pid $(sed -n '1p' "$(pid_file "$KIND")"), log ${LOG#"$PROJECT_DIR"/})"
  log "admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)"
  exit 0
fi
log "the $KIND instance did not become ready within 90 seconds (or exited); last log lines:"
tail -n 25 "$LOG" >&2 || true
bash "$PROJECT_DIR/scripts/stop.sh" --only "$KIND" >/dev/null 2>&1 || true
exit 1
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the PhoneRush instances recorded in .run/ (normal and baseline). Idempotent. The database keeps running.
#
# Usage (from week-02):
#   bash scripts/stop.sh                  stop both application instances, leave the database container running
#   bash scripts/stop.sh --only app       stop only the normal instance   (or: --only baseline)
#   bash scripts/stop.sh --with-db        also stop the database container (docker compose -p phonerush-w02 stop; data is kept)
#
# Each instance gets SIGTERM (graceful: lets a JFR recording finish dumping), a bounded wait of 25 seconds, then SIGKILL, and only
# for the pid in its pid file after checking that the process really is phonerush.jar (guards against pid reuse). It never uses pkill
# or killall, and docker is only ever addressed with -p phonerush-w02 (never prune, never another container).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ONLY=""
WITH_DB="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --only)
      [ $# -ge 2 ] || die "--only needs app or baseline"
      ONLY="$2"
      shift 2
      ;;
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) sed -n '2,11p' "$0"; exit 0 ;;
    *) sed -n '2,11p' "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$ONLY" in ''|app|baseline) ;; *) die "--only must be app or baseline" ;; esac

clear_files() { rm -f "$(pid_file "$1")" "$(port_file "$1")" "$(mode_file "$1")"; }

stop_one() { # kind
  local kind="$1" pf pid cmd i j
  pf="$(pid_file "$kind")"
  if [ ! -f "$pf" ]; then
    log "$kind: not running (no pid file)"
    clear_files "$kind"
    return 0
  fi
  pid="$(sed -n '1p' "$pf")"
  case "$pid" in
    ''|*[!0-9]*) clear_files "$kind"; log "$kind: removed an invalid pid file"; return 0 ;;
  esac
  if ! kill -0 "$pid" 2>/dev/null; then
    clear_files "$kind"
    log "$kind: not running (stale pid file removed)"
    return 0
  fi
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  case "$cmd" in
    *phonerush.jar*) ;;
    *) clear_files "$kind"; log "$kind: pid $pid is not a phonerush.jar process; refusing to signal it, files removed"; return 0 ;;
  esac
  log "$kind: stopping pid $pid (SIGTERM)"
  kill -TERM "$pid" 2>/dev/null || true
  i=0
  while [ "$i" -lt 25 ]; do
    kill -0 "$pid" 2>/dev/null || break
    i=$((i + 1))
    sleep 1
  done
  if kill -0 "$pid" 2>/dev/null; then
    log "$kind: still running after 25 s: SIGKILL"
    kill -KILL "$pid" 2>/dev/null || true
    j=0
    while [ "$j" -lt 5 ] && kill -0 "$pid" 2>/dev/null; do
      j=$((j + 1))
      sleep 1
    done
  fi
  clear_files "$kind"
  log "$kind: stopped"
}

if [ -z "$ONLY" ] || [ "$ONLY" = "app" ]; then stop_one app; fi
if [ -z "$ONLY" ] || [ "$ONLY" = "baseline" ]; then stop_one baseline; fi

if [ "$WITH_DB" = "true" ]; then
  if ! command -v docker >/dev/null 2>&1 || ! docker compose version >/dev/null 2>&1; then
    log "docker compose is not available: the database container was not touched"
  elif [ -z "$(db_container_running)" ]; then
    log "database container $DB_CONTAINER does not exist: nothing to stop"
  else
    load_db_passwords_for_teardown
    log "stopping the database container (docker compose -p $COMPOSE_PROJECT stop; the volume and its data are kept)"
    dc stop || log "docker compose stop failed (see above)"
  fi
fi
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - starts the Compose database, runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-02):  bash scripts/test.sh
# The tests need a REAL PostgreSQL (never H2): this script runs 'bash scripts/db-up.sh' first, then exports
#   PHONERUSH_TEST_JDBC_URL = jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test   (a fixed value)
#   PHONERUSH_DB_PASSWORD   = the generated application password (environment only, never a command line)
# and nothing else: every other PHONERUSH_* variable, and every SERVER_* and SPRING_* variable, is removed from the environment
# first, because Spring reads the process environment (relaxed binding) and a leftover value from .env, a start.sh experiment or
# your shell would silently change what the tests expect. An unreachable database makes the tests FAIL loudly (never skip).
# The first run needs internet access so Maven can download the pinned dependencies. The exit status is Maven's. Output is also
# saved under .run/results/ (it contains no secret: the password is only in the environment).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
require_java21

bash "$PROJECT_DIR/scripts/db-up.sh" || die "the test database could not be started (see above)"
TEST_PASSWORD="$(cat "$RUN_DIR/db-app-password")"
[ -n "$TEST_PASSWORD" ] || die "empty .run/db-app-password"

for _prefix in PHONERUSH_ SERVER_ SPRING_; do
  for _v in $(compgen -v "$_prefix" || true); do unset "$_v"; done
done
export PHONERUSH_TEST_JDBC_URL="jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test"
export PHONERUSH_DB_PASSWORD="$TEST_PASSWORD"
unset TEST_PASSWORD

OUT="$(result_file test)"
status=0
bash "$PROJECT_DIR/scripts/_mvn.sh" test 2>&1 | tee "$OUT" || status=$?
echo
echo "== Surefire summary (from $OUT) =="
grep -E 'Tests run:|BUILD (SUCCESS|FAILURE)|ERROR\]' "$OUT" | tail -n 15 || true
echo "maven_exit_status=$status"
exit "$status"
`````

## `scripts/thread-dump.sh`

`````bash
#!/usr/bin/env bash
# thread-dump.sh - captures a thread dump of a running PhoneRush instance with the JDK's jcmd.
#
# Usage (from week-02):  bash scripts/thread-dump.sh [PID] [--json] [--baseline] [--any-pid]
#   default    jcmd PID Thread.print            -> .run/dumps/threads-<timestamp>.txt (platform threads only)
#   PID        an explicit PID is accepted ONLY when it is the PhoneRush app or baseline pid recorded under .run/ (and still a
#              phonerush.jar process); anything else is refused unless --any-pid is given
#   --any-pid  allow ANY PID of this user. A warning is printed: this dumps the threads of a process that may have nothing to do with
#              PhoneRush, and a thread dump can expose that process's class names, thread names and sometimes data in stack frames.
#              --json is never allowed together with --any-pid for an unrecorded PID.
#   --json     also jcmd PID Thread.dump_to_file -format=json .run/dumps/threads-<timestamp>.json
#              (the JSON dump also lists VIRTUAL threads, which Thread.print does not; the relative path is resolved by the
#              target JVM, which scripts/start.sh launches with week-02 as its working directory, so --json is allowed ONLY for
#              the PhoneRush pid recorded in .run/)
#   --baseline target the baseline instance instead of the normal one (when no PID is given)
# Output keys: thread_dump_file=PATH, thread_dump_json_file=PATH (with --json), blocked_threads=N, runnable_threads=N,
#              waiting_threads=N.
# All arguments are validated BEFORE jcmd is run. Thread dumps contain thread names and stack traces only (no heap contents),
# but still treat them as internal data.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

usage() { sed -n '2,19p' "$0"; }
PID=""
JSON="false"
KIND="app"
ANY_PID="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --json) JSON="true"; shift ;;
    --baseline) KIND="baseline"; shift ;;
    --any-pid) ANY_PID="true"; shift ;;
    -h|--help) usage; exit 0 ;;
    -*) usage >&2; die "unknown option: $1" ;;
    *)
      [ -z "$PID" ] || die "only one PID may be given"
      PID="$1"
      shift
      ;;
  esac
done
if [ -z "$PID" ]; then
  PID="$(app_pid "$KIND" || true)"
  [ -n "$PID" ] || die "PhoneRush ($KIND) is not running and no PID was given"
fi
printf '%s' "$PID" | grep -Eq '^[0-9]{1,9}$' || die "PID must be a number"
kill -0 "$PID" 2>/dev/null || die "no process with pid $PID"
RECORDED_APP="$(app_pid app || true)"
RECORDED_BASELINE="$(app_pid baseline || true)"
RECORDED="false"
if { [ -n "$RECORDED_APP" ] && [ "$PID" = "$RECORDED_APP" ]; } || { [ -n "$RECORDED_BASELINE" ] && [ "$PID" = "$RECORDED_BASELINE" ]; }; then
  RECORDED="true"
fi
if [ "$RECORDED" != "true" ]; then
  if [ "$ANY_PID" != "true" ]; then
    die "pid $PID is not a PhoneRush process recorded under .run/ (app or baseline). Refusing. Use --any-pid to dump an unrelated process (not recommended)."
  fi
  log "WARNING: --any-pid: dumping the threads of pid $PID, which is NOT a recorded PhoneRush process. The dump may expose that process's internals and data."
  [ "$JSON" != "true" ] || die "--json is allowed only for a PhoneRush process started by scripts/start.sh (the JVM writes the file relative to its own working directory)"
fi
need_cmd jcmd


mkdir -p "$RUN_DIR/dumps"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$RUN_DIR/dumps/threads-$STAMP.txt"
jcmd "$PID" Thread.print > "$OUT"
JSON_FILE=""
if [ "$JSON" = "true" ]; then
  if jcmd "$PID" Thread.dump_to_file -format=json ".run/dumps/threads-$STAMP.json" >/dev/null; then
    JSON_FILE=".run/dumps/threads-$STAMP.json"
  else
    log "JSON dump failed (needs Java 21 jcmd and the same working directory)"
  fi
fi

count() { grep -c "$1" "$OUT" || true; }
echo "thread_dump_file=.run/dumps/threads-$STAMP.txt"
if [ -n "$JSON_FILE" ]; then echo "thread_dump_json_file=$JSON_FILE"; fi
echo "blocked_threads=$(count 'java.lang.Thread.State: BLOCKED')"
echo "runnable_threads=$(count 'java.lang.Thread.State: RUNNABLE')"
echo "waiting_threads=$(count 'java.lang.Thread.State: .*WAITING')"
`````

