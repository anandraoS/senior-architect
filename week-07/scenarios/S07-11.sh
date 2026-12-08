#!/usr/bin/env bash
# Scenario ID      : S07-11
# Title            : A backward-compatible contract evolution: the service adds a field and the monolith, a tolerant reader, keeps working
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : The fulfilment team ships a new version of its service that adds estimatedDeliveryDays to every shipment. If the monolith's
#                    client rejected unknown fields (a strict reader), every order would fail the moment the service is deployed: a breaking
#                    change disguised as an addition, and the two teams would have to deploy in lock step. HttpFulfilmentPort is a TOLERANT
#                    READER: it ignores unknown JSON fields and checks only the fields it needs. This scenario switches the service to the
#                    EVOLVED mode, shows the extra field on the service's own responses (always appended after status), and shows that the
#                    monolith keeps shipping orders: the same SHIPPED order, the same invoice, and a shipment view of the monolith that does NOT
#                    carry the unknown field (the published language of the monolith did not change).
# Prerequisites    : Java 21, curl, the modular and the fulfilment-service jars built (bash scripts/build.sh all). Ports 20701 and 20703 free. The
#                    scenario starts both apps itself (modular in remote mode) and stops them in its EXIT trap. A missing jar makes it exit with
#                    status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-11   or   bash scenarios/S07-11.sh)
# Commands         : start_app fulfilment ; start_app modular --fulfilment-mode remote ; lab_reset fulfilment ; POST service /api/v1/shipments
#                    (ORD-000900, mode NORMAL) ; lab_reset fulfilment ; lab_mode EVOLVED ; POST service /api/v1/shipments (ORD-000901) ; GET service
#                    /api/v1/shipments/ORD-000901 ; lab_reset fulfilment ; lab_mode EVOLVED ; lab_reset modular ; std_order ; GET
#                    /api/v1/invoices/ORD-000001 ; GET /api/v1/shipments/ORD-000001 ; GET service /api/v1/shipments/ORD-000001 ; GET /api/v1/stock/P1 ;
#                    GET /lab/consistency
# Configuration key to change : the lab mode of the service (POST /lab/mode?name=EVOLVED) and the tolerant JSON reading of
#                    fulfilment.internal.remote.HttpFulfilmentPort (unknown fields ignored, required fields checked).
# Assertions       : 17 fixed assertions. NORMAL shape of the service (3): a direct POST for ORD-000900 answers 201 (1); the raw body has no
#                    estimatedDeliveryDays (1); the raw body is exactly {"shipmentId":"SHP-000001","orderId":"ORD-000900","carrier":"SIMPOST",
#                    "trackingCode":"TRK-000001","status":"SHIPPED"} in that field order (1). EVOLVED shape of the service (4): a direct POST for
#                    ORD-000901 answers 201 (1); the raw body is exactly the five fields followed by "estimatedDeliveryDays":2 (1); json value
#                    estimatedDeliveryDays is 2 (1); GET /api/v1/shipments/ORD-000901 carries the field too (1). The monolith against the EVOLVED
#                    service (10): the standard order answers 201 (1) and is SHIPPED (1); the invoice totalMinor is 59000 (1); the monolith's
#                    GET /api/v1/shipments/ORD-000001 answers 200 (1) with shipmentId SHP-000001 (1); its raw body has no estimatedDeliveryDays
#                    (1) and is exactly the six contract fields (shipmentId, orderId, carrier, trackingCode, status, shippedAt) in that order
#                    (1); the service's own record of ORD-000001 has estimatedDeliveryDays 2 (1); P1 onHand is 3 (1); consistency says true (1).
# Predicted outcome (PREDICTED, not measured): the service adds the field only in EVOLVED mode, always after status; the monolith keeps working:
#                    order SHIPPED, invoice 59000, shipment SHP-000001, and its own shipment view stays at six fields; the service's record keeps
#                    the extra field.
# Diagnostic hypotheses: an order that stays INVOICED with the service in EVOLVED mode means the client is a strict reader (it fails on the unknown
#                    field: read .run/modular.log for a deserialisation message); estimatedDeliveryDays inside the monolith's shipment body means
#                    the field leaked through the module boundary (the view record must not carry it); a field order other than the pinned one in
#                    the service means its JSON is built from an alphabetically sorting mapper.
# Fix              : make the client ignore unknown fields and check only required ones; add fields only at the end and never rename or remove one
#                    in the same version; keep the module's own view records independent from the wire format.
# Rollback         : n/a (the lab resets restore both fixtures and set the service back to NORMAL; the EXIT trap stops both apps).
# Cleanup          : the trap stops both apps. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
# Production adaptation: publish the contract with consumer-driven tests, deprecate in two releases (add, migrate consumers, remove) and version the API when a break is unavoidable.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular fulfilment; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-11 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-11)"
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
  DIRECT_ORDER_1='{"orderId":"ORD-000900","lines":[{"productId":"P1","quantity":1}]}'
  DIRECT_ORDER_2='{"orderId":"ORD-000901","lines":[{"productId":"P1","quantity":1}]}'

  echo "== S07-11 contract evolution: EVOLVED service, tolerant monolith =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the service and the modular app in remote mode --"
  begin_app fulfilment
  begin_app modular --fulfilment-mode remote

  echo
  echo "-- step 2: the service in NORMAL mode (the contract of version 1) --"
  lab_reset fulfilment
  api fulfilment POST /api/v1/shipments "$DIRECT_ORDER_1"
  N_CODE="$HTTP_CODE"
  N_BODY="$HTTP_BODY"
  echo "NORMAL: HTTP $N_CODE $N_BODY"
  assert_eq "NORMAL: a direct shipment request answers 201" "201" "$N_CODE"
  assert_not_contains "NORMAL: the body has no estimatedDeliveryDays" "$N_BODY" 'estimatedDeliveryDays'
  assert_contains "NORMAL: the body is exactly the five fields in the contract order" "$N_BODY" '^\{"shipmentId":"SHP-000001","orderId":"ORD-000900","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED"\}$'

  echo
  echo "-- step 3: the service in EVOLVED mode (the contract of version 2) --"
  lab_reset fulfilment
  lab_mode EVOLVED
  api fulfilment POST /api/v1/shipments "$DIRECT_ORDER_2"
  E_CODE="$HTTP_CODE"
  E_BODY="$HTTP_BODY"
  echo "EVOLVED: HTTP $E_CODE $E_BODY"
  api fulfilment GET /api/v1/shipments/ORD-000901
  G_BODY="$HTTP_BODY"
  echo "EVOLVED, GET: $G_BODY"
  assert_eq "EVOLVED: a direct shipment request answers 201" "201" "$E_CODE"
  assert_contains "EVOLVED: the body is the five fields followed by estimatedDeliveryDays" "$E_BODY" '^\{"shipmentId":"SHP-000001","orderId":"ORD-000901","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED","estimatedDeliveryDays":2\}$'
  assert_eq "EVOLVED: estimatedDeliveryDays is 2" "2" "$(json_val "$E_BODY" estimatedDeliveryDays)"
  assert_contains "EVOLVED: GET carries estimatedDeliveryDays too" "$G_BODY" '"status":"SHIPPED","estimatedDeliveryDays":2\}$'

  echo
  echo "-- step 4: the monolith against the EVOLVED service --"
  lab_reset fulfilment
  lab_mode EVOLVED
  lab_reset modular
  std_order modular
  O_CODE="$HTTP_CODE"
  O_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "order: HTTP $O_CODE $HTTP_BODY"
  api modular GET /api/v1/invoices/ORD-000001
  I_TOTAL="$(json_val "$HTTP_BODY" totalMinor)"
  api modular GET /api/v1/shipments/ORD-000001
  M_CODE="$HTTP_CODE"
  M_BODY="$HTTP_BODY"
  echo "the monolith's shipment view: HTTP $M_CODE $M_BODY"
  api fulfilment GET /api/v1/shipments/ORD-000001
  V_BODY="$HTTP_BODY"
  echo "the service's own record: $V_BODY"
  api modular GET /api/v1/stock/P1
  S_ON="$(json_val "$HTTP_BODY" onHand)"
  api modular GET /lab/consistency
  K_BODY="$HTTP_BODY"
  assert_eq "monolith: the order answers 201 although the service evolved" "201" "$O_CODE"
  assert_eq "monolith: the order is SHIPPED" "SHIPPED" "$O_STATUS"
  assert_eq "monolith: the invoice total" "59000" "$I_TOTAL"
  assert_eq "monolith: GET /api/v1/shipments/ORD-000001 answers 200" "200" "$M_CODE"
  assert_eq "monolith: the shipmentId" "SHP-000001" "$(json_val "$M_BODY" shipmentId)"
  assert_not_contains "monolith: its own shipment view does not carry the unknown field" "$M_BODY" 'estimatedDeliveryDays'
  assert_contains "monolith: its shipment view is exactly the six contract fields in order" "$M_BODY" '^\{"shipmentId":"SHP-000001","orderId":"ORD-000001","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED","shippedAt":"[^"]+"\}$'
  assert_eq "service: its own record keeps estimatedDeliveryDays" "2" "$(json_val "$V_BODY" estimatedDeliveryDays)"
  assert_eq "monolith: P1 onHand is 3" "3" "$S_ON"
  assert_eq "monolith: consistency says consistent" "true" "$(json_val "$K_BODY" consistent)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
