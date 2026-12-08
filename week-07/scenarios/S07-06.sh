#!/usr/bin/env bash
# Scenario ID      : S07-06
# Title            : A duplicate event does not duplicate the invoice, the shipment or the stock movement (idempotent consumers)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Domain events are delivered at least once: a broker, a retry or an operator replaying a log delivers the same event again. If
#                    the billing module issued a second invoice for the same OrderConfirmed, the customer would be charged twice; if inventory
#                    committed a second OrderShipped, the shelf would show two units fewer than were shipped. Every subscriber of the modular app
#                    is an idempotent consumer: it remembers the events it processed and checks the state of the order, so a redelivered event is
#                    ignored and counted (duplicateEventsIgnored) instead of applied. The lab endpoint POST /lab/redeliver re-delivers a recorded
#                    event to EVERY subscriber that handles its type, including those that already processed it.
# Prerequisites    : Java 21, curl, the modular jar built (bash scripts/build.sh modular). Port 20701 free. The scenario starts the modular app itself
#                    (in-process fulfilment) and stops it in its EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-06   or   bash scenarios/S07-06.sh)
# Commands         : start_app modular ; lab_reset ; std_order (events EVT-000001 OrderConfirmed, EVT-000002 InvoiceIssued, EVT-000003
#                    OrderShipped) ; GET /lab/events ; GET /lab/consistency ; POST /lab/redeliver?eventId=EVT-000001 (twice) ; GET
#                    /api/v1/invoices ; GET /api/v1/shipments ; POST /lab/redeliver?eventId=EVT-00000N for N=1..3 (the whole log once) ; GET
#                    /api/v1/stock/P1 ; POST /lab/redeliver?eventId=EVT-999999 ; POST /lab/redeliver?eventId=bogus
# Configuration key to change : the processed-event sets and the state checks of the subscribers (billing.internal.BillingSubscriber,
#                    inventory.internal.InventorySubscriber, ordering.internal.OrderSubscriber, fulfilment.internal.FulfilmentSubscriber).
# Assertions       : 31 fixed assertions. The order (2): the standard order answers 201 (1) and is SHIPPED (1). The event log (4): exactly three events
#                    (1); the raw body contains "eventId":"EVT-000001","type":"OrderConfirmed" (1), "eventId":"EVT-000002","type":"InvoiceIssued"
#                    (1) and "eventId":"EVT-000003","type":"OrderShipped" (1). Two redeliveries of OrderConfirmed (4): the first answers 200 (1),
#                    names eventId EVT-000001 (1) and reports deliveries 4 (1) (every subscriber receives every envelope: billing, fulfilment,
#                    inventory, ordering; those that do not handle the type ignore it); the second
#                    answers 200 (1). After the two (6): GET /api/v1/invoices holds exactly one invoice (1); consistency says consistent true (1);
#                    the billing duplicate counter is at least 2 (1); the total duplicate counter grew by at least 2 compared with before (1); the
#                    order is still SHIPPED (1); GET /api/v1/shipments holds exactly one shipment (1). The whole log redelivered once (12): three
#                    redeliveries each answer 200 (3); still exactly one invoice (1), one shipment (1); the order is still SHIPPED (1);
#                    consistency true (1); the total duplicate counter grew again by at least 1 (1); P1 onHand is still 3 (1) and reserved 0 (1)
#                    (inventory did not commit OrderShipped twice); the inventory duplicate counter is at least 1 (1) and the ordering
#                    duplicate counter at least 1 (1). Errors (3): redeliver of EVT-999999 answers 404 (1) with error event_not_found (1);
#                    redeliver of the malformed id bogus answers 400 (1).
# Predicted outcome (PREDICTED, not measured): invoices stay 1, shipments stay 1, the order stays SHIPPED, stock stays on hand 3 and reserved 0, and
#                    the duplicate counters grow (billing at least 2 after the two OrderConfirmed redeliveries, inventory and ordering at least 1
#                    after the whole log); the consistency report stays true.
# Diagnostic hypotheses: two invoices mean billing neither remembers the eventId nor checks that the order already has an invoice; P1 onHand 1 means
#                    inventory committed the redelivered OrderShipped again (no per-event or per-state guard); an order status other than SHIPPED
#                    means ordering applied a late InvoiceIssued backwards; counters that do not grow mean the duplicate is dropped silently (the
#                    behaviour is right but the metric is wrong); a deliveries value other than 4 means the lab redelivery did not reach every subscriber.
# Fix              : make every subscriber an idempotent consumer: remember processed eventIds AND check the business state, count what is ignored,
#                    and keep the processed sets in the subscriber (not in the bus).
# Rollback         : n/a (the lab reset restores the fixture, clears the event log, the processed-event sets and the counters).
# Cleanup          : the trap stops the modular app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
# Production adaptation: store processed event ids in the same transaction as the state change (or use a natural idempotency key) and alert on a rising ignored counter.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
[ -f "$(jar_rel modular)" ] || { echo "S07-06 precondition failed: $(jar_rel modular) is missing. Build first: bash scripts/build.sh modular" >&2; exit 2; }
OUT="$(result_file S07-06)"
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
  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # dup_total <consistency body>: the sum of the four duplicateEventsIgnored counters (empty when one is missing).
  dup_total() {
    local b f i o
    b="$(json_val "$1" billing)"; f="$(json_val "$1" fulfilment)"; i="$(json_val "$1" inventory)"; o="$(json_val "$1" ordering)"
    if is_uint "$b" && is_uint "$f" && is_uint "$i" && is_uint "$o"; then printf '%s' "$((b + f + i + o))"; fi
  }

  echo "== S07-06 duplicate events on the modular app =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the modular app and place the standard order --"
  begin_app modular
  lab_reset modular
  std_order modular
  O_CODE="$HTTP_CODE"
  O_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "order: HTTP $O_CODE $HTTP_BODY"
  api modular GET /lab/events
  EV_BODY="$HTTP_BODY"
  echo "events: $EV_BODY"
  api modular GET /lab/consistency
  DUP0="$(dup_total "$HTTP_BODY")"
  echo "duplicates ignored so far: ${DUP0:-?}"
  assert_eq "the standard order answers 201" "201" "$O_CODE"
  assert_eq "the standard order is SHIPPED" "SHIPPED" "$O_STATUS"
  assert_eq "the log holds exactly three events" "3" "$(count_of "$EV_BODY" '"eventId":"EVT-')"
  assert_contains "EVT-000001 is the OrderConfirmed event" "$EV_BODY" '"eventId":"EVT-000001","type":"OrderConfirmed"'
  assert_contains "EVT-000002 is the InvoiceIssued event" "$EV_BODY" '"eventId":"EVT-000002","type":"InvoiceIssued"'
  assert_contains "EVT-000003 is the OrderShipped event" "$EV_BODY" '"eventId":"EVT-000003","type":"OrderShipped"'
  # the starting value of the counters for the later comparisons; a missing value becomes a huge number so that the assert_ge below fails loudly
  if ! is_uint "$DUP0"; then DUP0="1000000000"; fi

  echo
  echo "-- step 2: redeliver OrderConfirmed (EVT-000001) twice --"
  api modular POST "/lab/redeliver?eventId=EVT-000001"
  R1_CODE="$HTTP_CODE"
  R1_ID="$(json_val "$HTTP_BODY" eventId)"
  R1_DEL="$(json_val "$HTTP_BODY" deliveries)"
  echo "first redelivery: HTTP $R1_CODE $HTTP_BODY"
  api modular POST "/lab/redeliver?eventId=EVT-000001"
  R2_CODE="$HTTP_CODE"
  echo "second redelivery: HTTP $R2_CODE $HTTP_BODY"
  api modular GET /api/v1/invoices
  INV_COUNT="$(count_of "$HTTP_BODY" '"invoiceId"')"
  api modular GET /api/v1/shipments
  SHP_COUNT="$(count_of "$HTTP_BODY" '"shipmentId"')"
  api modular GET /api/v1/orders/ORD-000001
  ORD_STATUS="$(json_val "$HTTP_BODY" status)"
  api modular GET /lab/consistency
  K1_BODY="$HTTP_BODY"
  DUP1="$(dup_total "$K1_BODY")"
  BILL1="$(json_val "$K1_BODY" billing)"
  echo "invoices=$INV_COUNT shipments=$SHP_COUNT order=$ORD_STATUS duplicates total=${DUP1:-?} billing=${BILL1:-?}"
  assert_eq "the first redelivery answers 200" "200" "$R1_CODE"
  assert_eq "the first redelivery names the event" "EVT-000001" "$R1_ID"
  assert_eq "the first redelivery reached all four subscribers (billing, fulfilment, inventory, ordering)" "4" "$R1_DEL"
  assert_eq "the second redelivery answers 200" "200" "$R2_CODE"
  assert_eq "after two redeliveries there is still exactly one invoice" "1" "$INV_COUNT"
  assert_eq "after two redeliveries consistency says consistent" "true" "$(json_val "$K1_BODY" consistent)"
  assert_ge "the billing duplicate counter is at least 2" 2 "$BILL1"
  assert_ge "the total duplicate counter grew by at least 2" "$((DUP0 + 2))" "$DUP1"
  assert_eq "after two redeliveries the order is still SHIPPED" "SHIPPED" "$ORD_STATUS"
  assert_eq "after two redeliveries there is still exactly one shipment" "1" "$SHP_COUNT"

  echo
  echo "-- step 3: redeliver the whole log once (EVT-000001..EVT-000003) --"
  for N in 1 2 3; do
    api modular POST "/lab/redeliver?eventId=EVT-00000$N"
    echo "redelivery of EVT-00000$N: HTTP $HTTP_CODE $HTTP_BODY"
    assert_eq "redelivery of EVT-00000$N answers 200" "200" "$HTTP_CODE"
  done
  api modular GET /api/v1/invoices
  INV_COUNT3="$(count_of "$HTTP_BODY" '"invoiceId"')"
  api modular GET /api/v1/shipments
  SHP_COUNT3="$(count_of "$HTTP_BODY" '"shipmentId"')"
  api modular GET /api/v1/orders/ORD-000001
  ORD_STATUS3="$(json_val "$HTTP_BODY" status)"
  api modular GET /api/v1/stock/P1
  STOCK3="$HTTP_BODY"
  api modular GET /lab/consistency
  K3_BODY="$HTTP_BODY"
  DUP3="$(dup_total "$K3_BODY")"
  echo "invoices=$INV_COUNT3 shipments=$SHP_COUNT3 order=$ORD_STATUS3 stock=$STOCK3 duplicates total=${DUP3:-?}"
  echo "consistency: $K3_BODY"
  assert_eq "after the whole log there is still exactly one invoice" "1" "$INV_COUNT3"
  assert_eq "after the whole log there is still exactly one shipment" "1" "$SHP_COUNT3"
  assert_eq "after the whole log the order is still SHIPPED" "SHIPPED" "$ORD_STATUS3"
  assert_eq "after the whole log consistency says consistent" "true" "$(json_val "$K3_BODY" consistent)"
  assert_ge "the total duplicate counter grew again by at least 1" "$((DUP1 + 1))" "$DUP3"
  assert_eq "inventory did not commit OrderShipped twice: P1 onHand" "3" "$(json_val "$STOCK3" onHand)"
  assert_eq "inventory did not commit OrderShipped twice: P1 reserved" "0" "$(json_val "$STOCK3" reserved)"
  assert_ge "the inventory duplicate counter is at least 1" 1 "$(json_val "$K3_BODY" inventory)"
  assert_ge "the ordering duplicate counter is at least 1" 1 "$(json_val "$K3_BODY" ordering)"

  echo
  echo "-- step 4: unknown and malformed event ids --"
  api modular POST "/lab/redeliver?eventId=EVT-999999"
  U_CODE="$HTTP_CODE"
  U_ERR="$(json_val "$HTTP_BODY" error)"
  api modular POST "/lab/redeliver?eventId=bogus"
  M_CODE="$HTTP_CODE"
  echo "unknown: HTTP $U_CODE ${U_ERR:-?} ; malformed: HTTP $M_CODE"
  assert_eq "redelivery of an unknown event answers 404" "404" "$U_CODE"
  assert_eq "redelivery of an unknown event error code" "event_not_found" "$U_ERR"
  assert_eq "redelivery of a malformed event id answers 400" "400" "$M_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
