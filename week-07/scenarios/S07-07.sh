#!/usr/bin/env bash
# Scenario ID      : S07-07
# Title            : A failing listener heals by redelivery in the modular app, and leaves a stuck order in the baseline
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The billing step breaks for ten minutes (a bug, a restart, a full disk). In the MODULAR app the order is still accepted (201):
#                    the stock is reserved and OrderConfirmed is published, the failing delivery is recorded FAILED, the consistency report shows
#                    one STUCK order but no violation, and once billing works again POST /lab/redeliver-failed re-delivers only the failed
#                    deliveries and the order moves on to INVOICED and SHIPPED by itself: eventual consistency. In the tightly coupled BASELINE
#                    the same failure happens in the middle of one synchronous call chain: the customer gets 500 order_failed, the order stays
#                    CONFIRMED with its stock reserved, nothing can redeliver (the lab endpoints answer 404), and the only way out is a manual
#                    cancel (and for an order stuck INVOICED after a fulfilment failure not even that: 409).
# Prerequisites    : Java 21, curl, the two jars built (bash scripts/build.sh all). Ports 20701 and 20702 free. The scenario starts both apps itself
#                    and stops them in its EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-07   or   bash scenarios/S07-07.sh)
# Commands         : start_app modular ; start_app baseline ; modular: lab_reset ; lab_fail billing ; std_order ; GET /api/v1/stock/P1 ; GET
#                    /lab/consistency ; GET /api/v1/invoices/ORD-000001 ; GET /lab/events ; GET /lab/info ; lab_fail none ; GET /api/v1/orders/ORD-000001
#                    ; POST /lab/redeliver-failed (twice) ; GET /api/v1/invoices/ORD-000001 ; GET /api/v1/shipments/ORD-000001 ; GET /api/v1/stock/P1 ;
#                    then a second stuck order with billing armed again and POST /lab/redeliver-failed while it is still armed and after disarming.
#                    baseline: lab_reset ; lab_fail billing ; std_order ; GET /api/v1/orders/ORD-000001 ; GET /api/v1/stock/P1 ; GET /lab/consistency ;
#                    POST /lab/redeliver-failed ; GET /lab/events ; POST /lab/fail?listener=inventory ; lab_fail none ; POST .../cancel ;
#                    lab_fail fulfilment ; std_order ; GET /api/v1/orders/ORD-000002 ; POST .../ORD-000002/cancel
# Configuration key to change : the failure switch (platform.bus.FailureSwitch in the modular app; the baseline's own failure flag), and the lab
#                    redelivery (platform.bus.InProcessEventBus.redeliverFailed).
# Assertions       : 50 fixed assertions = modular part 30 + baseline part 20. MODULAR part A, billing armed (10): the order answers 201 (1) and is
#                    CONFIRMED (1); P1 reserved is 2 (1); consistency says consistent true (1), the raw body contains "violations":[] (1) and
#                    stuckOrders 1 (1); GET /api/v1/invoices/ORD-000001 answers 404 (1); GET /lab/events shows "subscriber":"billing","status":
#                    "FAILED" (1); /lab/info reports failingListener billing (1); lab_fail none answers failingListener none (1). Part B,
#                    redelivery (13): the order is still CONFIRMED after disarming (1) (nothing heals by itself); redeliver-failed answers 200
#                    (1), redelivered at least 1 (1) and stillFailing 0 (1); the order is SHIPPED (1); the invoice is INV-000001 (1); the
#                    shipment is SHP-000001 (1); P1 onHand 3 (1) and reserved 0 (1); consistency true (1) and stuckOrders 0 (1); a second
#                    redeliver-failed reports redelivered 0 (1) and stillFailing 0 (1). Part C, sticky failure (7): with billing armed a second
#                    standard order answers 201 (1) and is CONFIRMED (1); redeliver-failed while still armed reports stillFailing at least 1 (1);
#                    the order is still CONFIRMED (1); after lab_fail none and one more redeliver-failed the order is SHIPPED (1), consistency
#                    is true (1) and P1 onHand is 1 (1) (two shipped orders of 2 from a stock of 5). 10 + 13 + 7 = 30. BASELINE (20): billing armed:
#                    the order answers 500 (1) with error order_failed (1); the order ORD-000001 is CONFIRMED (1); GET /api/v1/orders holds
#                    exactly one order (1); P1 reserved is 2 (1); consistency says consistent true (1) and stuckOrders 1 (1); POST
#                    /lab/redeliver-failed answers 404 (1) with error not_found (1); GET /lab/events answers 404 (1); POST
#                    /lab/fail?listener=inventory answers 400 (1) with error invalid_request (1); after lab_fail none the order is still
#                    CONFIRMED (1) (nothing heals it); the manual cancel answers 200 (1) with status CANCELLED (1) and P1 reserved is 0 (1);
#                    with fulfilment armed a new standard order answers 500 (1), is stored INVOICED (1), P1 reserved is 2 (1), and its cancel
#                    answers 409 (1) (a stuck INVOICED order cannot even be cancelled).
# Predicted outcome (PREDICTED, not measured): modular: 201 CONFIRMED, one stuck order, no violation, redelivery moves it to SHIPPED with invoice
#                    INV-000001 and shipment SHP-000001, the failure is sticky until disarmed; baseline: 500 order_failed, a CONFIRMED order that
#                    holds stock, 404 on every redelivery endpoint, a manual cancel releases the stock, and an INVOICED order refuses to be cancelled.
# Diagnostic hypotheses: a 500 on the modular app means the failure reached the publisher (the bus must isolate subscriber failures); stuckOrders 0
#                    right after the armed order means billing was not armed or the failure fired after the work; stillFailing 0 while armed
#                    means the failure switch is not sticky for redelivery; an order that stays CONFIRMED after redelivery means the failed
#                    delivery was not recorded or redeliver-failed skipped it; on the baseline a 201 with billing armed means the failure
#                    switch is not wired into BillingService.issueInvoice.
# Fix              : isolate every subscriber delivery in the bus, record FAILED with the exception class name only, make redelivery re-run exactly
#                    the failed deliveries, and keep consumers idempotent (S07-06).
# Rollback         : n/a (the lab reset restores the fixture and clears the failure switch; this script also disarms it).
# Cleanup          : the trap stops both apps. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
# Production adaptation: persist undelivered events (an outbox), redeliver automatically with backoff, alert on stuck orders instead of waiting for a customer call.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-07 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-07)"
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

  echo "== S07-07 listener failure: redelivery in the modular app, a stuck order in the baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app modular
  begin_app baseline

  echo
  echo "-- step 2: modular, billing armed --"
  lab_reset modular
  lab_fail modular billing
  std_order modular
  A_CODE="$HTTP_CODE"
  A_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "order: HTTP $A_CODE $HTTP_BODY"
  api modular GET /api/v1/stock/P1
  A_RES="$(json_val "$HTTP_BODY" reserved)"
  api modular GET /lab/consistency
  A_CONS="$HTTP_BODY"
  echo "consistency: $A_CONS"
  api modular GET /api/v1/invoices/ORD-000001
  A_INV="$HTTP_CODE"
  api modular GET /lab/events
  A_EVENTS="$HTTP_BODY"
  echo "events: $A_EVENTS"
  api modular GET /lab/info
  A_INFO="$(json_val "$HTTP_BODY" failingListener)"
  lab_fail modular none
  A_DISARM="$(json_val "$HTTP_BODY" failingListener)"
  assert_eq "modular: the order is accepted (201) although billing fails" "201" "$A_CODE"
  assert_eq "modular: the order is CONFIRMED" "CONFIRMED" "$A_STATUS"
  assert_eq "modular: P1 reserved is 2" "2" "$A_RES"
  assert_eq "modular: consistency says consistent (a stuck order is not a violation)" "true" "$(json_val "$A_CONS" consistent)"
  assert_contains "modular: consistency lists no violation" "$A_CONS" '"violations":\[\]'
  assert_eq "modular: one order is stuck" "1" "$(json_val "$A_CONS" stuckOrders)"
  assert_eq "modular: no invoice exists yet (404)" "404" "$A_INV"
  assert_contains "modular: the billing delivery is recorded FAILED" "$A_EVENTS" '"subscriber":"billing","status":"FAILED"'
  assert_eq "modular: /lab/info reports the armed listener" "billing" "$A_INFO"
  assert_eq "modular: lab_fail none answers failingListener none" "none" "$A_DISARM"

  echo
  echo "-- step 3: modular, redelivery of the failed delivery --"
  api modular GET /api/v1/orders/ORD-000001
  B_STILL="$(json_val "$HTTP_BODY" status)"
  api modular POST /lab/redeliver-failed
  B_CODE="$HTTP_CODE"
  B_REDELIVERED="$(json_val "$HTTP_BODY" redelivered)"
  B_STILLFAIL="$(json_val "$HTTP_BODY" stillFailing)"
  echo "redeliver-failed: HTTP $B_CODE $HTTP_BODY"
  api modular GET /api/v1/orders/ORD-000001
  B_STATUS="$(json_val "$HTTP_BODY" status)"
  api modular GET /api/v1/invoices/ORD-000001
  B_INV="$(json_val "$HTTP_BODY" invoiceId)"
  api modular GET /api/v1/shipments/ORD-000001
  B_SHP="$(json_val "$HTTP_BODY" shipmentId)"
  api modular GET /api/v1/stock/P1
  B_STOCK="$HTTP_BODY"
  api modular GET /lab/consistency
  B_CONS="$HTTP_BODY"
  api modular POST /lab/redeliver-failed
  B2_REDELIVERED="$(json_val "$HTTP_BODY" redelivered)"
  B2_STILLFAIL="$(json_val "$HTTP_BODY" stillFailing)"
  echo "order=$B_STATUS invoice=${B_INV:-?} shipment=${B_SHP:-?} stock=$B_STOCK consistency=$B_CONS"
  assert_eq "modular: nothing heals by itself, the order is still CONFIRMED after disarming" "CONFIRMED" "$B_STILL"
  assert_eq "modular: redeliver-failed answers 200" "200" "$B_CODE"
  assert_ge "modular: redeliver-failed redelivered at least one delivery" 1 "$B_REDELIVERED"
  assert_eq "modular: nothing is still failing" "0" "$B_STILLFAIL"
  assert_eq "modular: the order reached SHIPPED through INVOICED" "SHIPPED" "$B_STATUS"
  assert_eq "modular: the invoice exists" "INV-000001" "$B_INV"
  assert_eq "modular: the shipment exists" "SHP-000001" "$B_SHP"
  assert_eq "modular: P1 onHand is 3" "3" "$(json_val "$B_STOCK" onHand)"
  assert_eq "modular: P1 reserved is 0" "0" "$(json_val "$B_STOCK" reserved)"
  assert_eq "modular: consistency says consistent" "true" "$(json_val "$B_CONS" consistent)"
  assert_eq "modular: no order is stuck any more" "0" "$(json_val "$B_CONS" stuckOrders)"
  assert_eq "modular: a second redeliver-failed redelivers nothing" "0" "$B2_REDELIVERED"
  assert_eq "modular: a second redeliver-failed has nothing still failing" "0" "$B2_STILLFAIL"

  echo
  echo "-- step 4: modular, the failure is sticky until it is disarmed --"
  lab_fail modular billing
  std_order modular
  C_CODE="$HTTP_CODE"
  C_STATUS="$(json_val "$HTTP_BODY" status)"
  C_ID="$(json_val "$HTTP_BODY" orderId)"
  echo "second order with billing armed: HTTP $C_CODE $HTTP_BODY"
  api modular POST /lab/redeliver-failed
  C_STILLFAIL="$(json_val "$HTTP_BODY" stillFailing)"
  echo "redeliver-failed while armed: HTTP $HTTP_CODE $HTTP_BODY"
  api modular GET "/api/v1/orders/$C_ID"
  C_STILL="$(json_val "$HTTP_BODY" status)"
  lab_fail modular none
  api modular POST /lab/redeliver-failed
  echo "redeliver-failed after disarming: HTTP $HTTP_CODE $HTTP_BODY"
  api modular GET "/api/v1/orders/$C_ID"
  C_FINAL="$(json_val "$HTTP_BODY" status)"
  api modular GET /lab/consistency
  C_CONS="$HTTP_BODY"
  api modular GET /api/v1/stock/P1
  C_STOCK="$HTTP_BODY"
  assert_eq "modular: the second order is accepted (201) with billing armed" "201" "$C_CODE"
  assert_eq "modular: the second order is CONFIRMED" "CONFIRMED" "$C_STATUS"
  assert_ge "modular: redeliver-failed while billing is still armed leaves at least one delivery failing" 1 "$C_STILLFAIL"
  assert_eq "modular: the second order is still CONFIRMED while armed" "CONFIRMED" "$C_STILL"
  assert_eq "modular: after disarming and redelivery the second order is SHIPPED" "SHIPPED" "$C_FINAL"
  assert_eq "modular: consistency says consistent after the second heal" "true" "$(json_val "$C_CONS" consistent)"
  assert_eq "modular: P1 onHand is 1 after two shipped orders of 2" "1" "$(json_val "$C_STOCK" onHand)"

  echo
  echo "-- step 5: baseline, billing armed --"
  lab_reset baseline
  lab_fail baseline billing
  std_order baseline
  D_CODE="$HTTP_CODE"
  D_ERR="$(json_val "$HTTP_BODY" error)"
  echo "order: HTTP $D_CODE $HTTP_BODY"
  api baseline GET /api/v1/orders/ORD-000001
  D_STATUS="$(json_val "$HTTP_BODY" status)"
  api baseline GET /api/v1/orders
  D_ORDERS="$(printf '%s' "$HTTP_BODY" | grep -oE '"orderId"' | wc -l | tr -d ' ' || true)"
  api baseline GET /api/v1/stock/P1
  D_RES="$(json_val "$HTTP_BODY" reserved)"
  api baseline GET /lab/consistency
  D_CONS="$HTTP_BODY"
  echo "order=$D_STATUS orders=$D_ORDERS reserved=${D_RES:-?} consistency=$D_CONS"
  api baseline POST /lab/redeliver-failed
  D_RF_CODE="$HTTP_CODE"
  D_RF_ERR="$(json_val "$HTTP_BODY" error)"
  api baseline GET /lab/events
  D_EV_CODE="$HTTP_CODE"
  api baseline POST "/lab/fail?listener=inventory"
  D_INV_CODE="$HTTP_CODE"
  D_INV_ERR="$(json_val "$HTTP_BODY" error)"
  lab_fail baseline none
  api baseline GET /api/v1/orders/ORD-000001
  D_STILL="$(json_val "$HTTP_BODY" status)"
  echo "redeliver-failed: HTTP $D_RF_CODE ${D_RF_ERR:-?} ; events: HTTP $D_EV_CODE ; inventory listener: HTTP $D_INV_CODE ${D_INV_ERR:-?}"
  assert_eq "baseline: the order fails with 500" "500" "$D_CODE"
  assert_eq "baseline: the error code is order_failed" "order_failed" "$D_ERR"
  assert_eq "baseline: the order is stored CONFIRMED (the flaw)" "CONFIRMED" "$D_STATUS"
  assert_eq "baseline: exactly one order exists" "1" "$D_ORDERS"
  assert_eq "baseline: P1 stays reserved for the failed order" "2" "$D_RES"
  assert_eq "baseline: consistency says consistent (the report cannot see the flaw as a violation)" "true" "$(json_val "$D_CONS" consistent)"
  assert_eq "baseline: one order is stuck" "1" "$(json_val "$D_CONS" stuckOrders)"
  assert_eq "baseline: there is no redelivery (404)" "404" "$D_RF_CODE"
  assert_eq "baseline: redelivery error code" "not_found" "$D_RF_ERR"
  assert_eq "baseline: there is no event log (404)" "404" "$D_EV_CODE"
  assert_eq "baseline: the inventory listener cannot be armed (400)" "400" "$D_INV_CODE"
  assert_eq "baseline: the inventory listener error code" "invalid_request" "$D_INV_ERR"
  assert_eq "baseline: after disarming the order is still CONFIRMED (nothing heals it)" "CONFIRMED" "$D_STILL"

  echo
  echo "-- step 6: baseline, the manual way out and the order that cannot even be cancelled --"
  api baseline POST /api/v1/orders/ORD-000001/cancel
  E_CODE="$HTTP_CODE"
  E_STATUS="$(json_val "$HTTP_BODY" status)"
  api baseline GET /api/v1/stock/P1
  E_RES="$(json_val "$HTTP_BODY" reserved)"
  lab_fail baseline fulfilment
  std_order baseline
  F_CODE="$HTTP_CODE"
  echo "order with fulfilment armed: HTTP $F_CODE $HTTP_BODY"
  lab_fail baseline none
  api baseline GET /api/v1/orders/ORD-000002
  F_STATUS="$(json_val "$HTTP_BODY" status)"
  api baseline GET /api/v1/stock/P1
  F_RES="$(json_val "$HTTP_BODY" reserved)"
  api baseline POST /api/v1/orders/ORD-000002/cancel
  F_CANCEL="$HTTP_CODE"
  echo "cancel of the INVOICED order: HTTP $F_CANCEL $HTTP_BODY"
  assert_eq "baseline: the manual cancel answers 200" "200" "$E_CODE"
  assert_eq "baseline: the manual cancel returns CANCELLED" "CANCELLED" "$E_STATUS"
  assert_eq "baseline: the cancel released the stock (P1 reserved 0)" "0" "$E_RES"
  assert_eq "baseline: with fulfilment armed the order fails with 500" "500" "$F_CODE"
  assert_eq "baseline: the order is stored INVOICED" "INVOICED" "$F_STATUS"
  assert_eq "baseline: P1 stays reserved for the INVOICED order" "2" "$F_RES"
  assert_eq "baseline: an INVOICED order cannot be cancelled (409)" "409" "$F_CANCEL"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
