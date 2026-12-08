#!/usr/bin/env bash
# Scenario ID      : S07-01
# Title            : The standard order gives the same result in the modular app and in the tightly coupled baseline
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Customer C-100 orders 2 x P1 "Notebook" (INR 250.00 each). Whatever the internal structure of the shop (five modules that talk
#                    through events, or one tangled call chain), the customer must see the same business result: an order of 50000 minor units that
#                    ends SHIPPED, an invoice of 50000 + 9000 tax = 59000, the shipment SHP-000001, and stock that went from on hand 5 to on hand 3
#                    with nothing left reserved. This scenario drives the SAME HTTP calls against both applications and compares the outcomes.
#                    Equal behaviour is what makes the structural comparison of the rest of the week fair.
# Prerequisites    : Java 21, curl, the two jars built (bash scripts/build.sh modular ; bash scripts/build.sh baseline, or build.sh all). Ports 20701
#                    and 20702 free. The scenario starts both apps itself (bash scripts/start.sh --app NAME --lab, through start_app) and stops them
#                    again in its EXIT trap, also on failure or Ctrl-C. A missing jar makes it exit with status 2 (one explanatory line).
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-01   or   bash scenarios/S07-01.sh)
# Commands         : start_app modular ; start_app baseline ; per app: lab_reset ; GET /lab/info ; GET /api/v1/stock/P1 ; POST /api/v1/orders
#                    (std_order: C-100, 2 x P1) ; GET /api/v1/invoices/ORD-000001 ; GET /api/v1/shipments/ORD-000001 ; GET /api/v1/stock/P1 ;
#                    GET /lab/consistency
# Configuration key to change : the order lines (std_order in scripts/lib.sh), the fixture (shared.Fixture in the modular app, the baseline's own copy).
# Assertions       : 50 fixed assertions = 2 apps x 23 + 4 parity assertions. Per app (23): /lab/info application equals the app name (1); before the
#                    order P1 onHand 5 (1) and reserved 0 (1); the order answers 201 (1), orderId ORD-000001 (1), status SHIPPED (1), totalMinor
#                    50000 (1), and the raw body keeps the contract field order orderId, customerId, status, lines, totalMinor, currency, createdAt
#                    (1); the invoice answers 200 (1), invoiceId INV-000001 (1), subtotalMinor 50000 (1), taxMinor 9000 (1), totalMinor 59000 (1);
#                    the shipment answers 200 (1), shipmentId SHP-000001 (1), trackingCode TRK-000001 (1), carrier SIMPOST (1); after the order P1
#                    onHand 3 (1), reserved 0 (1), available 3 (1); /lab/consistency has consistent true (1), the raw body contains "violations":[]
#                    (1) and stuckOrders 0 (1). Parity (4, executed once, for the second app): the order body, the invoice body, the shipment body
#                    (each with its timestamp replaced by a constant) and the consistency body are equal to those of the first app.
# Predicted outcome (PREDICTED, not measured): both apps answer 201 with ORD-000001 SHIPPED, invoice INV-000001 59000 (tax 9000), shipment SHP-000001
#                    with tracking code TRK-000001, stock onHand 3 reserved 0 available 3, and the consistency report says consistent with no
#                    violations and no stuck order.
# Diagnostic hypotheses: a start failure means a missing jar or a busy port (see .run/NAME.log); an order that stays CONFIRMED or INVOICED means a
#                    downstream step did not run (modular: a subscriber failed, read GET /lab/events; baseline: the call chain stopped); a changed
#                    invoice total means the tax rule (subtotal * 18 + 50) / 100 differs between the apps; a parity failure names the body that
#                    differs: compare the field order of the records on both sides.
# Fix              : keep the contract of the brief (section 3) identical in both apps and re-run the shared contract suite (bash scripts/test.sh all).
# Rollback         : n/a (the lab reset restores the fixture; nothing outside .run/ is written).
# Cleanup          : the trap stops every app this scenario started (stop_app). Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
# Production adaptation: run the same black-box calls against the old and the new implementation in staging before every structural migration.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-01 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-01)"
status=0
# norm <json>: the body with every timestamp replaced by a constant, so that two runs can be compared.
norm() { printf '%s' "$1" | sed -E 's/"(createdAt|issuedAt|shippedAt|occurredAt)":"[^"]*"/"\1":"T"/g'; }
{
  STARTED=""
  # begin_app <NAME> [start.sh options]: stop a leftover instance, remember it for the trap, start it (lab mode on).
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
  echo "== S07-01 the standard order on the modular app and on the baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app modular
  begin_app baseline
  FIRST_ORDER=""
  FIRST_INVOICE=""
  FIRST_SHIPMENT=""
  FIRST_CONSISTENCY=""

  N=0
  for A in modular baseline; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A --"
    lab_reset "$A"
    api "$A" GET /lab/info
    INFO_APP="$(json_val "$HTTP_BODY" application)"
    api "$A" GET /api/v1/stock/P1
    B_ON="$(json_val "$HTTP_BODY" onHand)"
    B_RES="$(json_val "$HTTP_BODY" reserved)"
    echo "before: P1 onHand=${B_ON:-?} reserved=${B_RES:-?}"
    std_order "$A"
    O_CODE="$HTTP_CODE"
    O_BODY="$HTTP_BODY"
    echo "order: HTTP $O_CODE $O_BODY"
    api "$A" GET /api/v1/invoices/ORD-000001
    I_CODE="$HTTP_CODE"
    I_BODY="$HTTP_BODY"
    echo "invoice: HTTP $I_CODE $I_BODY"
    api "$A" GET /api/v1/shipments/ORD-000001
    S_CODE="$HTTP_CODE"
    S_BODY="$HTTP_BODY"
    echo "shipment: HTTP $S_CODE $S_BODY"
    api "$A" GET /api/v1/stock/P1
    A_BODY="$HTTP_BODY"
    echo "stock after: $A_BODY"
    api "$A" GET /lab/consistency
    C_BODY="$HTTP_BODY"
    echo "consistency: $C_BODY"

    assert_eq "$A: /lab/info names the application" "$A" "$INFO_APP"
    assert_eq "$A: before, P1 onHand" "5" "$B_ON"
    assert_eq "$A: before, P1 reserved" "0" "$B_RES"
    assert_eq "$A: the order answers 201" "201" "$O_CODE"
    assert_eq "$A: orderId after a lab reset" "ORD-000001" "$(json_val "$O_BODY" orderId)"
    assert_eq "$A: order status is the state reached after all synchronous work" "SHIPPED" "$(json_val "$O_BODY" status)"
    assert_eq "$A: order totalMinor (no tax)" "50000" "$(json_val "$O_BODY" totalMinor)"
    assert_contains "$A: order fields keep the contract order" "$O_BODY" '^\{"orderId":"ORD-000001","customerId":"C-100","status":"SHIPPED","lines":\[\{"productId":"P1","quantity":2,"unitPriceMinor":25000,"lineTotalMinor":50000\}\],"totalMinor":50000,"currency":"INR","createdAt":"[^"]+"\}$'
    assert_eq "$A: the invoice answers 200" "200" "$I_CODE"
    assert_eq "$A: invoiceId" "INV-000001" "$(json_val "$I_BODY" invoiceId)"
    assert_eq "$A: invoice subtotalMinor" "50000" "$(json_val "$I_BODY" subtotalMinor)"
    assert_eq "$A: invoice taxMinor (18 percent)" "9000" "$(json_val "$I_BODY" taxMinor)"
    assert_eq "$A: invoice totalMinor" "59000" "$(json_val "$I_BODY" totalMinor)"
    assert_eq "$A: the shipment answers 200" "200" "$S_CODE"
    assert_eq "$A: shipmentId" "SHP-000001" "$(json_val "$S_BODY" shipmentId)"
    assert_eq "$A: shipment trackingCode" "TRK-000001" "$(json_val "$S_BODY" trackingCode)"
    assert_eq "$A: shipment carrier" "SIMPOST" "$(json_val "$S_BODY" carrier)"
    assert_eq "$A: after, P1 onHand" "3" "$(json_val "$A_BODY" onHand)"
    assert_eq "$A: after, P1 reserved" "0" "$(json_val "$A_BODY" reserved)"
    assert_eq "$A: after, P1 available" "3" "$(json_val "$A_BODY" available)"
    assert_eq "$A: consistency says consistent" "true" "$(json_val "$C_BODY" consistent)"
    assert_contains "$A: consistency lists no violation" "$C_BODY" '"violations":\[\]'
    assert_eq "$A: no order is stuck" "0" "$(json_val "$C_BODY" stuckOrders)"
    if [ "$N" -eq 1 ]; then
      FIRST_ORDER="$(norm "$O_BODY")"
      FIRST_INVOICE="$(norm "$I_BODY")"
      FIRST_SHIPMENT="$(norm "$S_BODY")"
      FIRST_CONSISTENCY="$(norm "$C_BODY")"
    else
      assert_eq "$A: order body equals the first app's (timestamps ignored)" "$FIRST_ORDER" "$(norm "$O_BODY")"
      assert_eq "$A: invoice body equals the first app's (timestamps ignored)" "$FIRST_INVOICE" "$(norm "$I_BODY")"
      assert_eq "$A: shipment body equals the first app's (timestamps ignored)" "$FIRST_SHIPMENT" "$(norm "$S_BODY")"
      assert_eq "$A: consistency body equals the first app's" "$FIRST_CONSISTENCY" "$(norm "$C_BODY")"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
