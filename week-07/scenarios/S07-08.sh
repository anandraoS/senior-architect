#!/usr/bin/env bash
# Scenario ID      : S07-08
# Title            : A cancelled order ignores late events when the cancellation is seen first, and the redelivery order decides when it is not
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Events travel at their own pace. The customer cancels while billing is still down; later billing recovers and the old
#                    OrderConfirmed event is delivered to it. PART A shows the designed behaviour: when billing sees the cancellation first (the
#                    OrderCancelled event is redelivered before the OrderConfirmed event), the late OrderConfirmed is IGNORED and COUNTED: no
#                    invoice, no shipment, the order stays CANCELLED, the stock stays released. PART B shows the HAZARD of known defect 18 (brief
#                    section 11): because the armed billing listener failed BOTH deliveries (OrderConfirmed and OrderCancelled), the generic
#                    recovery POST /lab/redeliver-failed re-delivers the OLDEST failed delivery first, OrderConfirmed, before billing ever heard
#                    of the cancellation: billing issues an invoice for a CANCELLED order, and the consistency report (invariant: no CANCELLED
#                    order has an invoice or a shipment) answers consistent=false. Eventual consistency is only safe when consumers also check
#                    the order state, or when redelivery preserves per-order ordering. PART B documents a flaw, it does not endorse it.
# Prerequisites    : Java 21, curl, the modular jar built (bash scripts/build.sh modular). Port 20701 free. The scenario starts the modular app itself
#                    and stops it in its EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-08   or   bash scenarios/S07-08.sh)
# Commands         : start_app modular ; PART A: lab_reset ; lab_fail billing ; std_order ; GET /api/v1/stock/P1 ; POST /api/v1/orders/ORD-000001/cancel ;
#                    GET /api/v1/stock/P1 ; GET /lab/events ; GET /lab/consistency ; lab_fail none ; POST /lab/redeliver?eventId=EVT-000002 ; POST
#                    /lab/redeliver?eventId=EVT-000001 ; GET /api/v1/invoices ; GET /api/v1/shipments ; GET /api/v1/invoices/ORD-000001 ; GET
#                    /api/v1/shipments/ORD-000001 ; GET /api/v1/orders/ORD-000001 ; GET /api/v1/stock/P1 ; GET /lab/consistency. PART B: lab_reset ;
#                    lab_fail billing ; std_order ; POST .../ORD-000001/cancel ; lab_fail none ; POST /lab/redeliver-failed ; GET
#                    /api/v1/invoices/ORD-000001 ; GET /lab/consistency ; GET /api/v1/orders/ORD-000001 ; GET /api/v1/stock/P1
# Configuration key to change : the cancelled-order sets and the state checks of the subscribers (billing.internal.BillingSubscriber,
#                    fulfilment.internal.FulfilmentSubscriber, inventory.internal.InventorySubscriber, ordering.internal.OrderSubscriber) and the
#                    order in which platform.bus.InProcessEventBus.redeliverFailed re-delivers (oldest first).
# Assertions       : 35 fixed assertions = PART A 25 + PART B 10. PART A, armed order (3): the order answers 201 (1) and is CONFIRMED (1); P1 reserved
#                    is 2 (1). Cancel (4): the cancel answers 200 (1) with status CANCELLED (1); afterwards P1 reserved is 0 (1) and available 5 (1).
#                    Event log (3): exactly two events (1); the raw body contains "eventId":"EVT-000001","type":"OrderConfirmed" (1) and
#                    "eventId":"EVT-000002","type":"OrderCancelled" (1). Late events, cancellation first (2): redelivery of EVT-000002 answers 200
#                    (1) and then redelivery of EVT-000001 answers 200 (1). Afterwards (13): GET /api/v1/invoices is exactly {"invoices":[]} (1);
#                    GET /api/v1/shipments is exactly {"shipments":[]} (1); GET /api/v1/invoices/ORD-000001 answers 404 (1) and GET
#                    /api/v1/shipments/ORD-000001 answers 404 (1); the order is still CANCELLED (1); P1 onHand 5 (1), reserved 0 (1) and
#                    available 5 (1); consistency says true (1), the raw body contains "violations":[] (1) and stuckOrders 0 (1); the billing
#                    duplicate counter grew (1) and the fulfilment duplicate counter grew (1). PART B, the hazard of known defect 18 (10): the
#                    order answers 201 (1) and is CONFIRMED (1); the cancel answers 200 (1) with status CANCELLED (1); redeliver-failed answers 200
#                    (1); GET /api/v1/invoices/ORD-000001 answers 200 (1) (an invoice for a cancelled order, PREDICTED hazard); consistency says
#                    consistent false (1) and its raw body has a violation text that mentions ORD-000001 (1); the order is still CANCELLED (1);
#                    P1 reserved is 0 (1).
# Predicted outcome (PREDICTED, not measured): PART A: no invoice and no shipment ever exist for ORD-000001, the order stays CANCELLED, stock stays on
#                    hand 5 and reserved 0, the billing and fulfilment duplicate counters grew. PART B (known defect 18, OPEN): the recovery in
#                    event order invoices the cancelled order and the consistency report flags it; fixing it is the exercise (make billing check
#                    the order state, or redeliver per order with the cancellation first).
# Diagnostic hypotheses: PART A: an invoice for the cancelled order means billing does not remember cancelled orders before acting on the late
#                    OrderConfirmed; a shipment means fulfilment shipped for an order that was already cancelled; P1 reserved above 0 or available
#                    below 5 means the release was lost or applied twice; counters that did not grow mean the late events were dropped silently
#                    (right behaviour, wrong metric). PART B: if the invoice is NOT issued and consistency stays true, defect 18 was fixed in the
#                    code (the scenario then needs the new expectation: update this header and the two Part B expectations together).
# Fix              : keep a cancelled-order set in billing and fulfilment and check it BEFORE acting; make recovery safe by redelivering per order in
#                    causal order (the cancellation first), or by letting the consumer ask the order module for the current state.
# Rollback         : n/a (the lab reset restores the fixture, clears the event log and every processed or cancelled set; this script disarms billing).
# Cleanup          : the trap stops the modular app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
# Production adaptation: put the order version or state in the event and let consumers compare it, redeliver per aggregate in order, and keep a dead-letter view for support.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
[ -f "$(jar_rel modular)" ] || { echo "S07-08 precondition failed: $(jar_rel modular) is missing. Build first: bash scripts/build.sh modular" >&2; exit 2; }
OUT="$(result_file S07-08)"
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
  # to_min <value>: the value when it is an unsigned integer, else a huge number so that the later assert_ge fails loudly.
  to_min() { if is_uint "${1:-}"; then printf '%s' "$1"; else printf '1000000000'; fi; }

  echo "== S07-08 cancelled orders and late events (modular app) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1 (part A): place an order while billing is armed, then cancel it --"
  begin_app modular
  lab_reset modular
  lab_fail modular billing
  std_order modular
  O_CODE="$HTTP_CODE"
  O_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "order: HTTP $O_CODE $HTTP_BODY"
  api modular GET /api/v1/stock/P1
  O_RES="$(json_val "$HTTP_BODY" reserved)"
  api modular POST /api/v1/orders/ORD-000001/cancel
  X_CODE="$HTTP_CODE"
  X_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "cancel: HTTP $X_CODE $HTTP_BODY"
  api modular GET /api/v1/stock/P1
  X_STOCK="$HTTP_BODY"
  echo "stock after the cancel: $X_STOCK"
  api modular GET /lab/events
  EV_BODY="$HTTP_BODY"
  echo "events: $EV_BODY"
  api modular GET /lab/consistency
  BILL0="$(to_min "$(json_val "$HTTP_BODY" billing)")"
  FULF0="$(to_min "$(json_val "$HTTP_BODY" fulfilment)")"
  echo "duplicates ignored before the late events: billing=$BILL0 fulfilment=$FULF0"
  lab_fail modular none
  assert_eq "A: the order is accepted (201) with billing armed" "201" "$O_CODE"
  assert_eq "A: the order is CONFIRMED" "CONFIRMED" "$O_STATUS"
  assert_eq "A: P1 reserved is 2 for the confirmed order" "2" "$O_RES"
  assert_eq "A: the cancel answers 200" "200" "$X_CODE"
  assert_eq "A: the cancel returns status CANCELLED" "CANCELLED" "$X_STATUS"
  assert_eq "A: after the cancel P1 reserved is 0" "0" "$(json_val "$X_STOCK" reserved)"
  assert_eq "A: after the cancel P1 available is 5" "5" "$(json_val "$X_STOCK" available)"
  assert_eq "A: the log holds exactly two events" "2" "$(count_of "$EV_BODY" '"eventId":"EVT-')"
  assert_contains "A: EVT-000001 is the OrderConfirmed event" "$EV_BODY" '"eventId":"EVT-000001","type":"OrderConfirmed"'
  assert_contains "A: EVT-000002 is the OrderCancelled event" "$EV_BODY" '"eventId":"EVT-000002","type":"OrderCancelled"'

  echo
  echo "-- step 2 (part A): billing is back; the cancellation arrives first, then the late OrderConfirmed --"
  api modular POST "/lab/redeliver?eventId=EVT-000002"
  L2_CODE="$HTTP_CODE"
  echo "redelivery of EVT-000002 (OrderCancelled): HTTP $L2_CODE $HTTP_BODY"
  api modular POST "/lab/redeliver?eventId=EVT-000001"
  L1_CODE="$HTTP_CODE"
  echo "redelivery of EVT-000001 (OrderConfirmed): HTTP $L1_CODE $HTTP_BODY"
  assert_eq "A: redelivery of the OrderCancelled answers 200" "200" "$L2_CODE"
  assert_eq "A: redelivery of the late OrderConfirmed answers 200" "200" "$L1_CODE"

  echo
  echo "-- step 3 (part A): nothing happened to the cancelled order --"
  api modular GET /api/v1/invoices
  INV_LIST="$HTTP_BODY"
  api modular GET /api/v1/shipments
  SHP_LIST="$HTTP_BODY"
  api modular GET /api/v1/invoices/ORD-000001
  INV_CODE="$HTTP_CODE"
  api modular GET /api/v1/shipments/ORD-000001
  SHP_CODE="$HTTP_CODE"
  api modular GET /api/v1/orders/ORD-000001
  ORD_STATUS="$(json_val "$HTTP_BODY" status)"
  api modular GET /api/v1/stock/P1
  S_BODY="$HTTP_BODY"
  api modular GET /lab/consistency
  K_BODY="$HTTP_BODY"
  BILL1="$(json_val "$K_BODY" billing)"
  FULF1="$(json_val "$K_BODY" fulfilment)"
  echo "invoices=$INV_LIST shipments=$SHP_LIST order=$ORD_STATUS stock=$S_BODY"
  echo "consistency: $K_BODY"
  assert_eq "A: no invoice exists" '{"invoices":[]}' "$INV_LIST"
  assert_eq "A: no shipment exists" '{"shipments":[]}' "$SHP_LIST"
  assert_eq "A: GET /api/v1/invoices/ORD-000001 answers 404" "404" "$INV_CODE"
  assert_eq "A: GET /api/v1/shipments/ORD-000001 answers 404" "404" "$SHP_CODE"
  assert_eq "A: the order is still CANCELLED" "CANCELLED" "$ORD_STATUS"
  assert_eq "A: P1 onHand is 5" "5" "$(json_val "$S_BODY" onHand)"
  assert_eq "A: P1 reserved is 0" "0" "$(json_val "$S_BODY" reserved)"
  assert_eq "A: P1 available is 5" "5" "$(json_val "$S_BODY" available)"
  assert_eq "A: consistency says consistent" "true" "$(json_val "$K_BODY" consistent)"
  assert_contains "A: consistency lists no violation" "$K_BODY" '"violations":\[\]'
  assert_eq "A: no order is stuck" "0" "$(json_val "$K_BODY" stuckOrders)"
  assert_ge "A: the billing duplicate counter grew" "$((BILL0 + 1))" "$BILL1"
  assert_ge "A: the fulfilment duplicate counter grew" "$((FULF0 + 1))" "$FULF1"

  echo
  echo "-- step 4 (part B, known defect 18): the same steps, but recovery by redeliver-failed (oldest event first) --"
  lab_reset modular
  lab_fail modular billing
  std_order modular
  P_CODE="$HTTP_CODE"
  P_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "order: HTTP $P_CODE $HTTP_BODY"
  api modular POST /api/v1/orders/ORD-000001/cancel
  Q_CODE="$HTTP_CODE"
  Q_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "cancel: HTTP $Q_CODE $HTTP_BODY"
  lab_fail modular none
  api modular POST /lab/redeliver-failed
  RF_CODE="$HTTP_CODE"
  echo "redeliver-failed: HTTP $RF_CODE $HTTP_BODY"
  api modular GET /api/v1/invoices/ORD-000001
  B_INV="$HTTP_CODE"
  echo "invoice of the cancelled order: HTTP $B_INV $HTTP_BODY"
  api modular GET /lab/consistency
  B_CONS="$HTTP_BODY"
  echo "consistency: $B_CONS"
  api modular GET /api/v1/orders/ORD-000001
  B_STATUS="$(json_val "$HTTP_BODY" status)"
  api modular GET /api/v1/stock/P1
  B_RES="$(json_val "$HTTP_BODY" reserved)"
  note "PART B documents known defect 18 (OPEN): an invoice for a CANCELLED order and consistent=false are the PREDICTED hazard, not the desired behaviour."
  assert_eq "B: the order is accepted (201) with billing armed" "201" "$P_CODE"
  assert_eq "B: the order is CONFIRMED" "CONFIRMED" "$P_STATUS"
  assert_eq "B: the cancel answers 200" "200" "$Q_CODE"
  assert_eq "B: the cancel returns status CANCELLED" "CANCELLED" "$Q_STATUS"
  assert_eq "B: redeliver-failed answers 200" "200" "$RF_CODE"
  assert_eq "B: HAZARD, the cancelled order now has an invoice (200)" "200" "$B_INV"
  assert_eq "B: HAZARD, consistency reports consistent false" "false" "$(json_val "$B_CONS" consistent)"
  assert_contains "B: HAZARD, a violation text mentions ORD-000001" "$B_CONS" '"violations":\[".*ORD-000001'
  assert_eq "B: the order itself is still CANCELLED" "CANCELLED" "$B_STATUS"
  assert_eq "B: P1 reserved is 0 (the stock was released by the cancel)" "0" "$B_RES"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
