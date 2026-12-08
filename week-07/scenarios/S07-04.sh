#!/usr/bin/env bash
# Scenario ID      : S07-04
# Title            : The order lifecycle: a shipped order cannot be cancelled, a cancelled order cannot be cancelled again, and a cancel releases the stock
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : An order moves CONFIRMED -> INVOICED -> SHIPPED, or CONFIRMED -> CANCELLED, and nothing else. A customer who cancels a parcel that
#                    already left the warehouse, or who cancels twice and so releases the same stock twice, corrupts the stock the next customer
#                    sees. The state machine is the same in both structures (409 invalid_transition, 404 order_not_found). To get a CANCELLED
#                    order on the MODULAR app a listener failure is armed (POST /lab/fail?listener=billing): the order is stored CONFIRMED and the
#                    downstream events fail, so the order can still be cancelled; on the BASELINE the same lab call makes the synchronous call
#                    chain throw after the stock was reserved, which leaves a CONFIRMED order behind (the documented baseline flaw, brief section
#                    5): the client gets 500 order_failed, and the order is cancelled by hand.
# Prerequisites    : Java 21, curl, the two jars built (bash scripts/build.sh all). Ports 20701 and 20702 free. The scenario starts both apps itself
#                    and stops them in its EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-04   or   bash scenarios/S07-04.sh)
# Commands         : start_app modular ; start_app baseline ; per app: lab_reset ; std_order (ORD-000001, SHIPPED) ; POST .../ORD-000001/cancel ;
#                    lab_fail billing ; std_order (ORD-000002, stuck CONFIRMED) ; lab_fail none ; GET /api/v1/orders/ORD-000002 ; GET
#                    /api/v1/stock/P1 ; POST .../ORD-000002/cancel (twice) ; POST .../ORD-999999/cancel ; POST .../notanid/cancel ; GET
#                    /api/v1/invoices/ORD-000002 ; GET /api/v1/shipments/ORD-000002 ; GET /lab/consistency
# Configuration key to change : the transition table (modular: ordering.internal.OrderStatus.canMoveTo; baseline: OrderService), the lab failure
#                    switch (POST /lab/fail?listener=billing).
# Assertions       : 52 fixed assertions = 2 apps x 26. Per app (26): the standard order answers 201 (1) and is SHIPPED (1); cancel of the shipped
#                    order answers 409 (1) with error invalid_transition (1), the order is still SHIPPED (1), P1 onHand is 3 (1) and reserved 0
#                    (1); with billing armed the standard order answers the app's expected status (modular 201, baseline 500) (1) and the
#                    expected marker (modular status CONFIRMED, baseline error order_failed) (1); GET /api/v1/orders/ORD-000002 shows CONFIRMED
#                    (1); P1 reserved is 2 (1); cancel of ORD-000002 answers 200 (1) with status CANCELLED (1); P1 reserved is 0 (1) and
#                    available 3 (1); a second cancel answers 409 (1) with error invalid_transition (1); the order is still CANCELLED (1);
#                    GET /api/v1/invoices/ORD-000002 answers 404 (1) and GET /api/v1/shipments/ORD-000002 answers 404 (1); cancel of the unknown
#                    ORD-999999 answers 404 (1) with error order_not_found (1); cancel of the malformed id notanid answers 404 (1);
#                    /lab/consistency says consistent true (1), the raw body contains "violations":[] (1) and stuckOrders 0 (1).
# Predicted outcome (PREDICTED, not measured): the shipped order refuses to be cancelled, the stuck order is cancelled once and releases its
#                    reservation (P1 reserved 2 -> 0), the second cancel is a 409, no invoice or shipment exists for the cancelled order, and the
#                    consistency report is consistent with no stuck order on both apps.
# Diagnostic hypotheses: 200 on the cancel of the shipped order means the transition check is missing (the stock of a shipped order would be
#                    released although it left); P1 reserved above 0 after the cancel means the release is not wired (modular: the inventory
#                    subscriber did not handle OrderCancelled; baseline: the service did not release); P1 available 5 after the second cancel
#                    means a double release; on the modular app status INVOICED for ORD-000002 means billing was not armed (check /lab/info).
# Fix              : keep the transition table in the order aggregate only (canMoveTo), release the reservation exactly once per cancelled order
#                    (idempotent per order), and map invalid transitions to 409 in one place.
# Rollback         : n/a (the lab reset restores the fixture; the failing listener is set back to none by this script and by the reset).
# Cleanup          : the trap stops both apps. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
# Production adaptation: cancellation is a business decision with money attached: model refunds and carrier recalls as further states instead of widening cancel.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-04 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-04)"
status=0
{
  STARTED=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  echo "== S07-04 order lifecycle on the modular app and the baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app modular
  begin_app baseline

  N=0
  for A in modular baseline; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A --"
    lab_reset "$A"

    std_order "$A"
    S_CODE="$HTTP_CODE"
    S_STATUS="$(json_val "$HTTP_BODY" status)"
    echo "standard order: HTTP $S_CODE $HTTP_BODY"
    api "$A" POST /api/v1/orders/ORD-000001/cancel
    X1_CODE="$HTTP_CODE"
    X1_ERR="$(json_val "$HTTP_BODY" error)"
    echo "cancel of the shipped order: HTTP $X1_CODE $HTTP_BODY"
    api "$A" GET /api/v1/orders/ORD-000001
    X1_STATUS="$(json_val "$HTTP_BODY" status)"
    api "$A" GET /api/v1/stock/P1
    X1_STOCK="$HTTP_BODY"
    echo "stock after the refused cancel: $X1_STOCK"
    assert_eq "$A: the standard order answers 201" "201" "$S_CODE"
    assert_eq "$A: the standard order is SHIPPED" "SHIPPED" "$S_STATUS"
    assert_eq "$A: cancel of a SHIPPED order answers 409" "409" "$X1_CODE"
    assert_eq "$A: cancel of a SHIPPED order error code" "invalid_transition" "$X1_ERR"
    assert_eq "$A: the shipped order is still SHIPPED" "SHIPPED" "$X1_STATUS"
    assert_eq "$A: P1 onHand is 3 after the refused cancel" "3" "$(json_val "$X1_STOCK" onHand)"
    assert_eq "$A: P1 reserved is 0 after the refused cancel" "0" "$(json_val "$X1_STOCK" reserved)"

    echo
    echo "-- step 3.$N: $A, a stuck CONFIRMED order (billing armed) --"
    lab_fail "$A" billing
    std_order "$A"
    F_CODE="$HTTP_CODE"
    if [ "$A" = "modular" ]; then
      EXP_CODE="201"
      EXP_MARK="CONFIRMED"
      F_MARK="$(json_val "$HTTP_BODY" status)"
    else
      EXP_CODE="500"
      EXP_MARK="order_failed"
      F_MARK="$(json_val "$HTTP_BODY" error)"
    fi
    echo "standard order with billing armed: HTTP $F_CODE $HTTP_BODY"
    lab_fail "$A" none
    api "$A" GET /api/v1/orders/ORD-000002
    F_STATUS="$(json_val "$HTTP_BODY" status)"
    api "$A" GET /api/v1/stock/P1
    F_STOCK="$HTTP_BODY"
    echo "ORD-000002: $F_STATUS ; stock: $F_STOCK"
    assert_eq "$A: the order with billing armed answers $EXP_CODE" "$EXP_CODE" "$F_CODE"
    assert_eq "$A: the order with billing armed shows $EXP_MARK" "$EXP_MARK" "$F_MARK"
    assert_eq "$A: ORD-000002 is stored as CONFIRMED" "CONFIRMED" "$F_STATUS"
    assert_eq "$A: P1 reserved is 2 for the stuck order" "2" "$(json_val "$F_STOCK" reserved)"

    echo
    echo "-- step 4.$N: $A, cancel the stuck order, twice --"
    api "$A" POST /api/v1/orders/ORD-000002/cancel
    C1_CODE="$HTTP_CODE"
    C1_STATUS="$(json_val "$HTTP_BODY" status)"
    echo "first cancel: HTTP $C1_CODE $HTTP_BODY"
    api "$A" GET /api/v1/stock/P1
    C1_STOCK="$HTTP_BODY"
    echo "stock after the cancel: $C1_STOCK"
    api "$A" POST /api/v1/orders/ORD-000002/cancel
    C2_CODE="$HTTP_CODE"
    C2_ERR="$(json_val "$HTTP_BODY" error)"
    echo "second cancel: HTTP $C2_CODE $HTTP_BODY"
    api "$A" GET /api/v1/orders/ORD-000002
    C2_STATUS="$(json_val "$HTTP_BODY" status)"
    api "$A" GET /api/v1/invoices/ORD-000002
    INV_CODE="$HTTP_CODE"
    api "$A" GET /api/v1/shipments/ORD-000002
    SHP_CODE="$HTTP_CODE"
    assert_eq "$A: the first cancel answers 200" "200" "$C1_CODE"
    assert_eq "$A: the first cancel returns status CANCELLED" "CANCELLED" "$C1_STATUS"
    assert_eq "$A: after the cancel P1 reserved is 0 (stock released)" "0" "$(json_val "$C1_STOCK" reserved)"
    assert_eq "$A: after the cancel P1 available is 3" "3" "$(json_val "$C1_STOCK" available)"
    assert_eq "$A: the second cancel answers 409" "409" "$C2_CODE"
    assert_eq "$A: the second cancel error code" "invalid_transition" "$C2_ERR"
    assert_eq "$A: the order is still CANCELLED" "CANCELLED" "$C2_STATUS"
    assert_eq "$A: the cancelled order has no invoice (404)" "404" "$INV_CODE"
    assert_eq "$A: the cancelled order has no shipment (404)" "404" "$SHP_CODE"

    echo
    echo "-- step 5.$N: $A, unknown orders and the final consistency --"
    api "$A" POST /api/v1/orders/ORD-999999/cancel
    U_CODE="$HTTP_CODE"
    U_ERR="$(json_val "$HTTP_BODY" error)"
    api "$A" POST /api/v1/orders/notanid/cancel
    M_CODE="$HTTP_CODE"
    api "$A" GET /lab/consistency
    K_BODY="$HTTP_BODY"
    echo "unknown: HTTP $U_CODE ${U_ERR:-?} ; malformed id: HTTP $M_CODE ; consistency: $K_BODY"
    assert_eq "$A: cancel of an unknown order answers 404" "404" "$U_CODE"
    assert_eq "$A: cancel of an unknown order error code" "order_not_found" "$U_ERR"
    assert_eq "$A: cancel of a malformed order id answers 404" "404" "$M_CODE"
    assert_eq "$A: consistency says consistent" "true" "$(json_val "$K_BODY" consistent)"
    assert_contains "$A: consistency lists no violation" "$K_BODY" '"violations":\[\]'
    assert_eq "$A: no order is stuck" "0" "$(json_val "$K_BODY" stuckOrders)"
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
