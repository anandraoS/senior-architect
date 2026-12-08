#!/usr/bin/env bash
# Scenario ID      : S07-10
# Title            : A failing or slow fulfilment service leaves the order INVOICED within a bounded time, and redelivery ships it without a duplicate
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Once fulfilment is a separate process, it can be down or slow, and the monolith must neither hang nor lose the order. The remote
#                    client (HttpFulfilmentPort) has a connect timeout of 500 ms and a read timeout of 2000 ms (the defaults of this lab, no retry):
#                    when the service answers 503, or answers after 4 seconds, the call becomes a FulfilmentUnavailableException, the delivery is
#                    recorded FAILED, the customer still gets 201 with the order INVOICED (invoice issued, parcel not yet shipped), and the
#                    request returns within a bound (well under 10 seconds) instead of hanging. When the service is healthy again, one
#                    POST /lab/redeliver-failed ships the stuck orders. The service is idempotent per orderId, so a request that timed out on the
#                    client but still completed on the service does not create a second shipment when it is redelivered.
# Prerequisites    : Java 21, curl, the modular and the fulfilment-service jars built (bash scripts/build.sh all). Ports 20701 and 20703 free. The
#                    scenario starts both apps itself (modular in remote mode with the DEFAULT client timeouts, service with the default slow-ms of
#                    4000 and mode NORMAL) and stops them in its EXIT trap. A missing jar makes it exit with status 2. Maven never runs inside the
#                    timed request: the jars are built (or checked) before the first start.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-10   or   bash scenarios/S07-10.sh)
# Commands         : start_app fulfilment ; start_app modular --fulfilment-mode remote ; lab_reset (both) ; lab_mode FAIL ; std_order ; GET
#                    /api/v1/invoices/ORD-000001 ; GET /api/v1/shipments/ORD-000001 ; GET /api/v1/stock/P1 ; GET /lab/consistency ; GET /lab/events ;
#                    GET service /actuator/health ; GET service /api/v1/shipments/ORD-000001 ; lab_mode SLOW ; std_order (timed) ; GET /actuator/health ;
#                    GET /lab/consistency ; GET service /api/v1/shipments/ORD-000002 (polled, bounded) ; lab_mode NORMAL ; POST /lab/redeliver-failed
#                    (twice) ; GET /api/v1/orders/ORD-00000N ; GET /api/v1/shipments ; GET /api/v1/shipments/ORD-00000N ; GET service
#                    /api/v1/shipments/ORD-00000N ; POST service /api/v1/shipments (replay of ORD-000002) ; GET /api/v1/stock/P1
# Configuration key to change : ordertown.fulfilment.connect-timeout-ms (500) and ordertown.fulfilment.read-timeout-ms (2000) of the modular app,
#                    fulfilment.lab.slow-ms (4000) of the service; the lab mode of the service (POST /lab/mode?name=NORMAL|FAIL|SLOW|EVOLVED).
# Assertions       : 37 fixed assertions. FAIL mode (11): the order answers 201 (1) and is INVOICED (1); GET /api/v1/invoices/ORD-000001 answers 200
#                    (1); GET /api/v1/shipments/ORD-000001 answers 404 (1); P1 reserved is 2 (1); consistency says consistent true (1) and
#                    stuckOrders 1 (1); GET /lab/events shows "subscriber":"fulfilment","status":"FAILED" (1); the service health answers 200 (1)
#                    (the lab mode does not touch it); the service answers GET /api/v1/shipments/ORD-000001 with 503 (1) and error
#                    service_unavailable (1). SLOW mode (7): the second order answers 201 (1) and is INVOICED (1); the elapsed time of that POST
#                    is at least 1500 ms (1) (the delay was real) and at most 9999 ms (1) (the bound: under 10 seconds); the modular health still
#                    answers 200 (1); consistency says consistent true (1) and stuckOrders 2 (1). Recovery (19): redeliver-failed answers 200 (1),
#                    redelivered at least 2 (1) and stillFailing 0 (1); both orders are SHIPPED (2); consistency true (1) and stuckOrders 0 (1);
#                    GET /api/v1/shipments lists exactly two shipments (1); the service answers 200 for both orders (2) and holds the same
#                    shipmentId as the monolith's view for both (2); the two shipmentIds differ (1); a direct replay POST of ORD-000002 to the
#                    service answers 200 (1) with the header Idempotent-Replay: true (1) and the same shipmentId (1) (no duplicate shipment); a
#                    second redeliver-failed redelivers 0 (1); P1 onHand is 1 (1) and reserved 0 (1) (two orders of 2 from a stock of 5).
# Predicted outcome (PREDICTED, not measured): FAIL mode and SLOW mode both give 201 with INVOICED; the SLOW request returns after about 2 seconds
#                    (the read timeout), not after 4; after NORMAL one redeliver-failed ships both orders, each exists once in the service, and the
#                    consistency report is true with no stuck order.
# Diagnostic hypotheses: a 5xx on the order in FAIL or SLOW mode means the remote failure reached the HTTP client of the customer (the bus must
#                    isolate it); an elapsed time near or above 4000 ms means the read timeout is not applied (default 2000) or the client waits for
#                    the body without a request timeout; status SHIPPED in SLOW mode means the client waited the full delay (timeout too high); an
#                    order that stays INVOICED after redelivery means the service still fails (check GET service /lab/info) or the failed delivery
#                    was not recorded; a replay that answers 201 means the service created a second shipment for the same order (not idempotent).
# Fix              : bound every remote call (connect and read timeout), convert every remote failure into one unavailable exception, record the
#                    failed delivery, redeliver later, and make the callee idempotent per business key (the orderId).
# Rollback         : n/a (the lab resets restore both fixtures and set the service back to NORMAL; this script also sets NORMAL before it ends).
# Cleanup          : the trap stops both apps. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts, one 2-second timeout, up to 12 seconds of polling).
# Production adaptation: add retries with backoff and a circuit breaker only after the timeouts are right, alert on the age of the oldest INVOICED order.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular fulfilment; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-10 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-10)"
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

  echo "== S07-10 remote fulfilment: failure, timeout, recovery =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the service and the modular app in remote mode (default client timeouts) --"
  begin_app fulfilment
  begin_app modular --fulfilment-mode remote
  lab_reset fulfilment
  lab_reset modular

  echo
  echo "-- step 2: service in FAIL mode --"
  lab_mode FAIL
  std_order modular
  F_CODE="$HTTP_CODE"
  F_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "order: HTTP $F_CODE $HTTP_BODY"
  api modular GET /api/v1/invoices/ORD-000001
  F_INV="$HTTP_CODE"
  api modular GET /api/v1/shipments/ORD-000001
  F_SHP="$HTTP_CODE"
  api modular GET /api/v1/stock/P1
  F_RES="$(json_val "$HTTP_BODY" reserved)"
  api modular GET /lab/consistency
  F_CONS="$HTTP_BODY"
  echo "consistency: $F_CONS"
  api modular GET /lab/events
  F_EVENTS="$HTTP_BODY"
  api fulfilment GET /actuator/health
  F_HEALTH="$HTTP_CODE"
  api fulfilment GET /api/v1/shipments/ORD-000001
  F_SVC="$HTTP_CODE"
  F_SVC_ERR="$(json_val "$HTTP_BODY" error)"
  echo "service in FAIL mode: health HTTP $F_HEALTH, shipments HTTP $F_SVC ${F_SVC_ERR:-?}"
  assert_eq "FAIL: the order is still accepted (201)" "201" "$F_CODE"
  assert_eq "FAIL: the order stays INVOICED" "INVOICED" "$F_STATUS"
  assert_eq "FAIL: the invoice exists (200)" "200" "$F_INV"
  assert_eq "FAIL: no shipment exists in the monolith (404)" "404" "$F_SHP"
  assert_eq "FAIL: P1 reserved is 2" "2" "$F_RES"
  assert_eq "FAIL: consistency says consistent" "true" "$(json_val "$F_CONS" consistent)"
  assert_eq "FAIL: one order is stuck" "1" "$(json_val "$F_CONS" stuckOrders)"
  assert_contains "FAIL: the fulfilment delivery is recorded FAILED" "$F_EVENTS" '"subscriber":"fulfilment","status":"FAILED"'
  assert_eq "FAIL: the service health is unaffected by the mode (200)" "200" "$F_HEALTH"
  assert_eq "FAIL: the service answers its shipments API with 503" "503" "$F_SVC"
  assert_eq "FAIL: the service error code" "service_unavailable" "$F_SVC_ERR"

  echo
  echo "-- step 3: service in SLOW mode (4000 ms delay against a 2000 ms read timeout) --"
  lab_mode SLOW
  std_order modular
  S_CODE="$HTTP_CODE"
  S_STATUS="$(json_val "$HTTP_BODY" status)"
  S_ID="$(json_val "$HTTP_BODY" orderId)"
  S_MS="$HTTP_TIME_MS"
  echo "order: HTTP $S_CODE $HTTP_BODY (elapsed ${S_MS:-?} ms)"
  api modular GET /actuator/health
  S_HEALTH="$HTTP_CODE"
  api modular GET /lab/consistency
  S_CONS="$HTTP_BODY"
  echo "consistency: $S_CONS"
  assert_eq "SLOW: the order is still accepted (201)" "201" "$S_CODE"
  assert_eq "SLOW: the order stays INVOICED (the client gave up)" "INVOICED" "$S_STATUS"
  assert_ge "SLOW: the request waited for the timeout (elapsed ms at least 1500)" 1500 "$S_MS"
  assert_le "SLOW: the request returned within the bound (elapsed ms at most 9999)" 9999 "$S_MS"
  assert_eq "SLOW: the modular app is still healthy" "200" "$S_HEALTH"
  assert_eq "SLOW: consistency says consistent" "true" "$(json_val "$S_CONS" consistent)"
  assert_eq "SLOW: two orders are stuck" "2" "$(json_val "$S_CONS" stuckOrders)"

  echo
  echo "-- step 4: let the abandoned slow request finish on the service (bounded polling), then NORMAL --"
  k=0
  while [ "$k" -lt 3 ]; do
    k=$((k + 1))
    api fulfilment GET "/api/v1/shipments/$S_ID"
    echo "poll $k: service holds a shipment for $S_ID? HTTP $HTTP_CODE"
    if [ "$HTTP_CODE" = "200" ]; then break; fi
  done
  lab_mode NORMAL
  api modular POST /lab/redeliver-failed
  R_CODE="$HTTP_CODE"
  R_REDELIVERED="$(json_val "$HTTP_BODY" redelivered)"
  R_STILL="$(json_val "$HTTP_BODY" stillFailing)"
  echo "redeliver-failed: HTTP $R_CODE $HTTP_BODY"
  api modular GET /api/v1/orders/ORD-000001
  R_ST1="$(json_val "$HTTP_BODY" status)"
  api modular GET "/api/v1/orders/$S_ID"
  R_ST2="$(json_val "$HTTP_BODY" status)"
  api modular GET /lab/consistency
  R_CONS="$HTTP_BODY"
  api modular GET /api/v1/shipments
  R_LIST="$(count_of "$HTTP_BODY" '"shipmentId"')"
  api modular GET /api/v1/shipments/ORD-000001
  M1_ID="$(json_val "$HTTP_BODY" shipmentId)"
  api modular GET "/api/v1/shipments/$S_ID"
  M2_ID="$(json_val "$HTTP_BODY" shipmentId)"
  api fulfilment GET /api/v1/shipments/ORD-000001
  V1_CODE="$HTTP_CODE"
  V1_ID="$(json_val "$HTTP_BODY" shipmentId)"
  api fulfilment GET "/api/v1/shipments/$S_ID"
  V2_CODE="$HTTP_CODE"
  V2_ID="$(json_val "$HTTP_BODY" shipmentId)"
  echo "orders: $R_ST1 $R_ST2 ; shipments in the monolith: $R_LIST ($M1_ID, $M2_ID) ; in the service: $V1_CODE $V1_ID, $V2_CODE $V2_ID"
  api fulfilment POST /api/v1/shipments "$(printf '{"orderId":"%s","lines":[{"productId":"P1","quantity":2}]}' "$S_ID")"
  P_CODE="$HTTP_CODE"
  P_HEADERS="$HTTP_HEADERS"
  P_ID="$(json_val "$HTTP_BODY" shipmentId)"
  echo "direct replay of $S_ID to the service: HTTP $P_CODE $HTTP_BODY"
  api modular POST /lab/redeliver-failed
  R2_REDELIVERED="$(json_val "$HTTP_BODY" redelivered)"
  api modular GET /api/v1/stock/P1
  R_STOCK="$HTTP_BODY"
  assert_eq "NORMAL: redeliver-failed answers 200" "200" "$R_CODE"
  assert_ge "NORMAL: redeliver-failed redelivered at least 2 deliveries" 2 "$R_REDELIVERED"
  assert_eq "NORMAL: nothing is still failing" "0" "$R_STILL"
  assert_eq "NORMAL: the first order is SHIPPED" "SHIPPED" "$R_ST1"
  assert_eq "NORMAL: the second order is SHIPPED" "SHIPPED" "$R_ST2"
  assert_eq "NORMAL: consistency says consistent" "true" "$(json_val "$R_CONS" consistent)"
  assert_eq "NORMAL: no order is stuck any more" "0" "$(json_val "$R_CONS" stuckOrders)"
  assert_eq "NORMAL: the monolith lists exactly two shipments" "2" "$R_LIST"
  assert_eq "NORMAL: the service holds a shipment for the first order (200)" "200" "$V1_CODE"
  assert_eq "NORMAL: the service holds a shipment for the second order (200)" "200" "$V2_CODE"
  assert_eq "NORMAL: first order, the service and the monolith agree on the shipmentId" "$M1_ID" "$V1_ID"
  assert_eq "NORMAL: second order, the service and the monolith agree on the shipmentId" "$M2_ID" "$V2_ID"
  assert_ne "NORMAL: the two orders have different shipments" "$M1_ID" "$M2_ID"
  assert_eq "NORMAL: a direct replay to the service answers 200, not 201" "200" "$P_CODE"
  assert_contains "NORMAL: the replay carries Idempotent-Replay: true" "$P_HEADERS" '[Ii]dempotent-[Rr]eplay: true'
  assert_eq "NORMAL: the replay returns the existing shipmentId (no duplicate shipment)" "$M2_ID" "$P_ID"
  assert_eq "NORMAL: a second redeliver-failed redelivers nothing" "0" "$R2_REDELIVERED"
  assert_eq "NORMAL: P1 onHand is 1" "1" "$(json_val "$R_STOCK" onHand)"
  assert_eq "NORMAL: P1 reserved is 0" "0" "$(json_val "$R_STOCK" reserved)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
