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
