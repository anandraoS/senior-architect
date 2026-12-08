#!/usr/bin/env bash
# Scenario ID      : S07-09
# Title            : Extracting fulfilment into a service changes nothing for the customer: remote mode equals in-process mode, field by field
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The fulfilment module hides behind the explicit interface FulfilmentPort. With ordertown.fulfilment.mode=remote the module calls the
#                    separate fulfilment-service over HTTP (HttpFulfilmentPort) instead of the in-process LocalFulfilmentPort, with no change to
#                    FulfilmentSubscriber, the events or any other module. The customer must not notice: the same order, the same invoice, the same
#                    shipment id and tracking code, the same stock. This scenario places the standard order in both modes and compares every field,
#                    then checks that the shipment exists in BOTH processes with the same id (the monolith's view and the service's own record).
#                    What the extraction costs is operational (a second process, latency, timeouts), not functional: S07-10 shows that side.
# Prerequisites    : Java 21, curl, the modular and the fulfilment-service jars built (bash scripts/build.sh all). Ports 20701 and 20703 free. The
#                    scenario starts the apps itself (modular in-process first, then fulfilment-service and modular in remote mode against it, with
#                    the default URL http://127.0.0.1:20703) and stops them in its EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-09   or   bash scenarios/S07-09.sh)
# Commands         : start_app modular --fulfilment-mode in-process ; lab_reset ; std_order ; GET invoices, shipments, stock, consistency ; stop_app
#                    modular ; start_app fulfilment ; lab_reset fulfilment ; start_app modular --fulfilment-mode remote ; GET /lab/info ; lab_reset ;
#                    std_order ; GET invoices, shipments, stock, consistency ; GET http://127.0.0.1:20703/api/v1/shipments/ORD-000001
# Configuration key to change : ordertown.fulfilment.mode (in-process|remote) and ordertown.fulfilment.url (modular); the shipment rules exist twice
#                    on purpose (fulfilment.internal.local.LocalFulfilmentPort and the service's ShipmentRules), so this scenario is the drift alarm.
# Assertions       : 30 fixed assertions. In-process run (4): the order answers 201 (1) and is SHIPPED (1); the invoice totalMinor is 59000 (1); the
#                    shipmentId is SHP-000001 (1). Remote run (5): /lab/info reports fulfilmentMode remote (1); the order answers 201 (1) and is
#                    SHIPPED (1); the invoice totalMinor is 59000 (1); the shipmentId is SHP-000001 (1). Field-by-field parity (18): order orderId,
#                    customerId, status, totalMinor, currency (5); invoice invoiceId, orderId, subtotalMinor, taxMinor, totalMinor, currency (6);
#                    shipment shipmentId, orderId, carrier, trackingCode, status (5); the stock bodies are equal (1); the consistency bodies are equal
#                    (1). The shipment in both processes (3): the service answers GET /api/v1/shipments/ORD-000001 with 200 (1), the same shipmentId
#                    as the monolith's view (1) and the same trackingCode (1).
# Predicted outcome (PREDICTED, not measured): both runs give the same order ORD-000001 SHIPPED, the same invoice INV-000001 (59000, tax 9000) and the
#                    same shipment SHP-000001 with tracking code TRK-000001; the service holds the shipment too, with the same id.
# Diagnostic hypotheses: a start failure of the modular app in remote mode means the service is not up (the check is at call time, not at startup) or
#                    the mode value is refused (see .run/modular.log); an order that stays INVOICED in the remote run means the HTTP call failed
#                    (read GET /lab/events: fulfilment FAILED, and .run/fulfilment.log); a different shipmentId means the two implementations
#                    number their shipments differently (both must start at SHP-000001 after a reset); a different trackingCode means the tracking
#                    rule (TRK- plus the six digits of the shipment id) drifted in one copy.
# Fix              : keep the two implementations of the shipment rules identical (or share a contract test, ShipmentContract), and keep the
#                    FulfilmentPort contract the only thing the subscriber knows.
# Rollback         : n/a (the lab resets restore the fixtures of both processes).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (three JVM starts).
# Production adaptation: run the same comparison in staging with the real service behind the port before every switch of a module to its own process.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular fulfilment; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-09 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-09)"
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
  # norm <json>: the body with every timestamp replaced by a constant, so that two runs can be compared.
  norm() { printf '%s' "$1" | sed -E 's/"(createdAt|issuedAt|shippedAt|occurredAt)":"[^"]*"/"\1":"T"/g'; }
  # same_field <label> <body1> <body2> <field>: one assertion that a field has the same value in both bodies.
  same_field() {
    assert_eq "parity, $1 $4" "$(json_val "$2" "$4")" "$(json_val "$3" "$4")"
  }

  echo "== S07-09 fulfilment in-process versus remote =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: in-process run (modular alone) --"
  begin_app modular --fulfilment-mode in-process
  lab_reset modular
  std_order modular
  L_CODE="$HTTP_CODE"
  L_ORDER="$HTTP_BODY"
  echo "order: HTTP $L_CODE $L_ORDER"
  api modular GET /api/v1/invoices/ORD-000001
  L_INVOICE="$HTTP_BODY"
  api modular GET /api/v1/shipments/ORD-000001
  L_SHIPMENT="$HTTP_BODY"
  api modular GET /api/v1/stock/P1
  L_STOCK="$(norm "$HTTP_BODY")"
  api modular GET /lab/consistency
  L_CONS="$(norm "$HTTP_BODY")"
  echo "invoice: $L_INVOICE"
  echo "shipment: $L_SHIPMENT"
  assert_eq "in-process: the order answers 201" "201" "$L_CODE"
  assert_eq "in-process: the order is SHIPPED" "SHIPPED" "$(json_val "$L_ORDER" status)"
  assert_eq "in-process: the invoice total" "59000" "$(json_val "$L_INVOICE" totalMinor)"
  assert_eq "in-process: the shipmentId" "SHP-000001" "$(json_val "$L_SHIPMENT" shipmentId)"
  stop_app modular

  echo
  echo "-- step 2: remote run (fulfilment-service plus modular in remote mode) --"
  begin_app fulfilment
  lab_reset fulfilment
  begin_app modular --fulfilment-mode remote
  api modular GET /lab/info
  R_MODE="$(json_val "$HTTP_BODY" fulfilmentMode)"
  lab_reset modular
  std_order modular
  R_CODE="$HTTP_CODE"
  R_ORDER="$HTTP_BODY"
  echo "order: HTTP $R_CODE $R_ORDER"
  api modular GET /api/v1/invoices/ORD-000001
  R_INVOICE="$HTTP_BODY"
  api modular GET /api/v1/shipments/ORD-000001
  R_SHIPMENT="$HTTP_BODY"
  api modular GET /api/v1/stock/P1
  R_STOCK="$(norm "$HTTP_BODY")"
  api modular GET /lab/consistency
  R_CONS="$(norm "$HTTP_BODY")"
  echo "invoice: $R_INVOICE"
  echo "shipment: $R_SHIPMENT"
  api fulfilment GET /api/v1/shipments/ORD-000001
  S_CODE="$HTTP_CODE"
  S_BODY="$HTTP_BODY"
  echo "the service's own record: HTTP $S_CODE $S_BODY"
  assert_eq "remote: /lab/info reports the remote fulfilment mode" "remote" "$R_MODE"
  assert_eq "remote: the order answers 201" "201" "$R_CODE"
  assert_eq "remote: the order is SHIPPED" "SHIPPED" "$(json_val "$R_ORDER" status)"
  assert_eq "remote: the invoice total" "59000" "$(json_val "$R_INVOICE" totalMinor)"
  assert_eq "remote: the shipmentId" "SHP-000001" "$(json_val "$R_SHIPMENT" shipmentId)"

  echo
  echo "-- step 3: field-by-field parity of the two runs --"
  same_field order "$L_ORDER" "$R_ORDER" orderId
  same_field order "$L_ORDER" "$R_ORDER" customerId
  same_field order "$L_ORDER" "$R_ORDER" status
  same_field order "$L_ORDER" "$R_ORDER" totalMinor
  same_field order "$L_ORDER" "$R_ORDER" currency
  same_field invoice "$L_INVOICE" "$R_INVOICE" invoiceId
  same_field invoice "$L_INVOICE" "$R_INVOICE" orderId
  same_field invoice "$L_INVOICE" "$R_INVOICE" subtotalMinor
  same_field invoice "$L_INVOICE" "$R_INVOICE" taxMinor
  same_field invoice "$L_INVOICE" "$R_INVOICE" totalMinor
  same_field invoice "$L_INVOICE" "$R_INVOICE" currency
  same_field shipment "$L_SHIPMENT" "$R_SHIPMENT" shipmentId
  same_field shipment "$L_SHIPMENT" "$R_SHIPMENT" orderId
  same_field shipment "$L_SHIPMENT" "$R_SHIPMENT" carrier
  same_field shipment "$L_SHIPMENT" "$R_SHIPMENT" trackingCode
  same_field shipment "$L_SHIPMENT" "$R_SHIPMENT" status
  assert_eq "parity, the stock bodies are equal" "$L_STOCK" "$R_STOCK"
  assert_eq "parity, the consistency bodies are equal" "$L_CONS" "$R_CONS"

  echo
  echo "-- step 4: the shipment exists in both processes --"
  assert_eq "the service answers GET /api/v1/shipments/ORD-000001 with 200" "200" "$S_CODE"
  assert_eq "the service holds the same shipmentId as the monolith's view" "$(json_val "$R_SHIPMENT" shipmentId)" "$(json_val "$S_BODY" shipmentId)"
  assert_eq "the service holds the same trackingCode as the monolith's view" "$(json_val "$R_SHIPMENT" trackingCode)" "$(json_val "$S_BODY" trackingCode)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
