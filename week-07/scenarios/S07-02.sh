#!/usr/bin/env bash
# Scenario ID      : S07-02
# Title            : Invalid requests are refused the same way by the modular app and the baseline, and the lab guard holds on both
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Client teams write one error handler. If the modular shop answers a malformed order with 400 and the baseline with 422, or one
#                    of them leaks a framework error page, every client needs special cases and a later structural migration silently changes the
#                    API. The shared contract fixes status and error code for every kind of invalid request and an error body of exactly three
#                    fields (status, error, message, in that order). The lab endpoints (reset, failure injection) can destroy the shop state, so
#                    every /lab/** request must also pass the lab guard: a Host header of 127.0.0.1:PORT or localhost:PORT (else 403
#                    forbidden_host; this stops DNS rebinding) and, for POST, the custom header X-OrderTown-Lab: 1 (else 400 lab_header_required;
#                    a custom header forces a CORS preflight, which no endpoint answers; this stops simple cross-origin POSTs).
# Prerequisites    : Java 21, curl, the two jars built (bash scripts/build.sh all). Ports 20701 and 20702 free. The scenario starts both apps itself
#                    and stops them in its EXIT trap. A missing jar makes it exit with status 2 (one explanatory line).
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-02   or   bash scenarios/S07-02.sh)
# Commands         : start_app modular ; start_app baseline ; per app: lab_reset ; the 39 requests of the table below ; GET /api/v1/stock/P1 ;
#                    GET /api/v1/stock/P2 ; GET /api/v1/orders ; then 7 refused lab requests and 2 accepted ones (Host header and X-OrderTown-Lab
#                    header variations sent with curl through http_call)
# Configuration key to change : the strict JSON reading (shared.web.ApiJson in the modular app, its copy in the baseline), the error mapping
#                    (platform.web.ApiExceptionHandler), the lab guard (platform.web.LabGuardFilter); the port in the Host header is the app's port.
# Assertions       : 294 fixed assertions = 2 apps x 146 + 2 parity assertions. Per app (146): 39 table cases x 3 = 117 (HTTP status (1), error code
#                    (1), the raw body matches {"status":<code>,"error":"<code>","message":"..."} exactly (1)); after the table P1 reserved 0 (1),
#                    P2 reserved 0 (1) and GET /api/v1/orders is exactly {"orders":[]} (1) (no invalid request created or reserved anything) = 3;
#                    lab guard: 7 refused requests x 3 = 21 and 2 accepted requests x 2 = 4 (/lab/info through Host localhost:PORT answers 200 (1)
#                    and names the app (1); POST /lab/reset with the header and Host localhost:PORT answers 200 (1) and status reset (1)) = 25;
#                    117 + 3 + 25 = 145, plus one assertion that GET /lab/info through the plain api helper answers 200 = 146. Parity (2, executed
#                    once, for the second app): the list of 39 (status:error) pairs and the list of 7 guard (status:error) pairs equal the first
#                    app's.
#                    The 39 table cases (status error): 01 GET products/NOPE, 02 products/bad_id, 03 stock/NOPE (404 product_not_found); 04 orders/
#                    ORD-999999, 05 orders/notanid (404 order_not_found); 06 invoices/ORD-999999 (404 invoice_not_found); 07 shipments/ORD-999999
#                    (404 shipment_not_found); 08 POST orders/ORD-999999/cancel (404 order_not_found); 09 malformed JSON, 10 trailing tokens, 11
#                    unknown property, 12 unknown property inside a line, 13 duplicate property, 14 quantity as a string, 15 quantity with a
#                    fraction, 16 quantity beyond the int range, 17 missing customerId, 18 missing lines, 19 empty body, 20 customerId that does
#                    not match its regex, 21 productId that does not match its regex, 22 lines that is not an array, 23 a JSON array instead of an
#                    object (all 400 invalid_request); 24 empty lines, 25 six lines, 26 the same productId twice (422 invalid_lines); 27 quantity 0,
#                    28 quantity 101, 29 quantity -1 (422 invalid_quantity); 30 unknown product P9 (404 product_not_found); 31 P2 x 2 above the
#                    stock of 1 (422 insufficient_stock); 32 text/plain, 33 application/json with charset ISO-8859-1 (415
#                    unsupported_media_type); 34 unknown path (404 not_found); 35 DELETE /api/v1/orders, 36 POST /api/v1/products (405
#                    method_not_allowed); 37 duplicate productId together with a bad quantity (422 invalid_lines: lines are judged before
#                    quantities); 38 unknown product with quantity 0 (422 invalid_quantity: quantities before existence); 39 insufficient P2 line
#                    followed by an unknown product (404 product_not_found: existence before stock).
#                    The 7 refused lab requests: Host evil.example:PORT (403 forbidden_host); Host 127.0.0.1:1 (403 forbidden_host); POST /lab/reset
#                    without the header (400 lab_header_required); POST /lab/reset with X-OrderTown-Lab: 0 (400 lab_header_required); POST
#                    /lab/reset with the header but Host evil.example:PORT (403 forbidden_host); POST /lab/fail?listener=bogus (400 invalid_request);
#                    GET /lab/nothing (404 not_found).
# Predicted outcome (PREDICTED, not measured): both apps answer every case identically with the status and code listed; no order, reservation or
#                    invoice exists afterwards; the guard refuses the five hostile or incomplete lab requests and accepts the two well-formed ones.
# Diagnostic hypotheses: a 500 or an HTML body for cases 09 to 23 means an app relies on the framework's lenient JSON conversion instead of the
#                    strict reader; 422 instead of 400 for case 21 means the id pattern is checked after the line rules; a different code for cases
#                    37 to 39 means the order of checks differs between the apps (media type, shape and patterns, lines, quantities, product
#                    existence, stock); 200 for the Host evil.example request means the guard is missing or reads the wrong header; a 500 for case
#                    34 or 35 means the framework 404 or 405 is not mapped to the contract body.
# Fix              : read POST bodies as a JsonNode tree with a strict mapper, check types from the tree, run the checks in the documented order,
#                    map every framework exception to the one error body in one handler, and run the lab guard before any lab logic.
# Rollback         : n/a (the scenario creates nothing; the final lab reset of the guard step restores the fixture).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 3 minutes (two JVM starts, about 2 x 50 requests).
# Production adaptation: generate this table from the API specification and run it as a consumer-driven contract test in the pipeline; put a real
#                    authentication layer in front of any administrative endpoint instead of relying on loopback and a custom header.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-02 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-02)"
status=0
# ob <customer> <lines json>: a well-formed order body.
ob() { printf '{"customerId":"%s","lines":%s}' "$1" "$2"; }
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

  # expect <label> <status> <error>: three assertions on the last HTTP result; the (status:error) pair is appended to SIG.
  expect() {
    assert_eq "$A: $1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$A: $1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
    assert_contains "$A: $1, body is exactly status, error, message" "$HTTP_BODY" "^\{\"status\":$2,\"error\":\"$3\",\"message\":\".*\"\}\$"
    SIG="$SIG|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
  }

  echo "== S07-02 validation and error parity, lab guard, modular and baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app modular
  begin_app baseline
  FIRST_SIG=""
  FIRST_GSIG=""
  ONE='[{"productId":"P1","quantity":1}]'

  N=0
  for A in modular baseline; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A (39 invalid requests) --"
    lab_reset "$A"
    URL="$(url_of "$A")"
    PORT="$(port_of "$A")"
    SIG=""

    api "$A" GET /api/v1/products/NOPE
    expect "01 unknown product" 404 product_not_found
    api "$A" GET /api/v1/products/bad_id
    expect "02 product id that does not match the regex" 404 product_not_found
    api "$A" GET /api/v1/stock/NOPE
    expect "03 stock of an unknown product" 404 product_not_found
    api "$A" GET /api/v1/orders/ORD-999999
    expect "04 unknown order" 404 order_not_found
    api "$A" GET /api/v1/orders/notanid
    expect "05 order id that does not match the regex" 404 order_not_found
    api "$A" GET /api/v1/invoices/ORD-999999
    expect "06 invoice of an unknown order" 404 invoice_not_found
    api "$A" GET /api/v1/shipments/ORD-999999
    expect "07 shipment of an unknown order" 404 shipment_not_found
    api "$A" POST /api/v1/orders/ORD-999999/cancel
    expect "08 cancel of an unknown order" 404 order_not_found
    api "$A" POST /api/v1/orders '{"customerId":"C-100","lines":'
    expect "09 malformed JSON" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob C-100 "$ONE") {}"
    expect "10 trailing tokens" 400 invalid_request
    api "$A" POST /api/v1/orders '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1}],"extra":1}'
    expect "11 unknown property" 400 invalid_request
    api "$A" POST /api/v1/orders '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1,"extra":1}]}'
    expect "12 unknown property inside a line" 400 invalid_request
    api "$A" POST /api/v1/orders '{"customerId":"C-100","customerId":"C-100","lines":[{"productId":"P1","quantity":1}]}'
    expect "13 duplicate property" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":"2"}]')"
    expect "14 quantity as a string" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":2.5}]')"
    expect "15 quantity with a fraction" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":99999999999}]')"
    expect "16 quantity beyond the int range" 400 invalid_request
    api "$A" POST /api/v1/orders '{"lines":[{"productId":"P1","quantity":1}]}'
    expect "17 missing customerId" 400 invalid_request
    api "$A" POST /api/v1/orders '{"customerId":"C-100"}'
    expect "18 missing lines" 400 invalid_request
    http_call POST "$URL/api/v1/orders" -H 'Content-Type: application/json' --data-raw ''
    expect "19 empty body" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob 'bad id!' "$ONE")"
    expect "20 customerId that does not match its regex" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"bad_id","quantity":1}]')"
    expect "21 productId that does not match its regex" 400 invalid_request
    api "$A" POST /api/v1/orders '{"customerId":"C-100","lines":"P1"}'
    expect "22 lines is not an array" 400 invalid_request
    api "$A" POST /api/v1/orders '[]'
    expect "23 a JSON array instead of an object" 400 invalid_request
    api "$A" POST /api/v1/orders "$(ob C-100 '[]')"
    expect "24 empty lines" 422 invalid_lines
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":1},{"productId":"P2","quantity":1},{"productId":"P3","quantity":1},{"productId":"P4","quantity":1},{"productId":"P5","quantity":1},{"productId":"P6","quantity":1}]')"
    expect "25 six lines" 422 invalid_lines
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":1},{"productId":"P1","quantity":1}]')"
    expect "26 the same productId twice" 422 invalid_lines
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":0}]')"
    expect "27 quantity 0" 422 invalid_quantity
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":101}]')"
    expect "28 quantity 101" 422 invalid_quantity
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":-1}]')"
    expect "29 quantity -1" 422 invalid_quantity
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P9","quantity":1}]')"
    expect "30 unknown product P9" 404 product_not_found
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P2","quantity":2}]')"
    expect "31 P2 x 2 above the stock of 1" 422 insufficient_stock
    http_call POST "$URL/api/v1/orders" -H 'Content-Type: text/plain' --data-raw "$(ob C-100 "$ONE")"
    expect "32 text/plain" 415 unsupported_media_type
    http_call POST "$URL/api/v1/orders" -H 'Content-Type: application/json; charset=ISO-8859-1' --data-raw "$(ob C-100 "$ONE")"
    expect "33 charset other than UTF-8" 415 unsupported_media_type
    api "$A" GET /api/v1/nothing-here
    expect "34 unknown path" 404 not_found
    api "$A" DELETE /api/v1/orders
    expect "35 DELETE on /api/v1/orders" 405 method_not_allowed
    api "$A" POST /api/v1/products "$(ob C-100 "$ONE")"
    expect "36 POST on /api/v1/products" 405 method_not_allowed
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P1","quantity":0},{"productId":"P1","quantity":1}]')"
    expect "37 duplicate productId with a bad quantity (lines first)" 422 invalid_lines
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P9","quantity":0}]')"
    expect "38 unknown product with quantity 0 (quantity first)" 422 invalid_quantity
    api "$A" POST /api/v1/orders "$(ob C-100 '[{"productId":"P2","quantity":2},{"productId":"P9","quantity":1}]')"
    expect "39 insufficient line then unknown product (existence first)" 404 product_not_found
    TABLE_SIG="$SIG"

    api "$A" GET /api/v1/stock/P1
    R1="$(json_val "$HTTP_BODY" reserved)"
    api "$A" GET /api/v1/stock/P2
    R2="$(json_val "$HTTP_BODY" reserved)"
    api "$A" GET /api/v1/orders
    O_LIST="$HTTP_BODY"
    echo "after the table: P1 reserved=${R1:-?} P2 reserved=${R2:-?} orders=$O_LIST"
    assert_eq "$A: no invalid request reserved P1" "0" "$R1"
    assert_eq "$A: no invalid request reserved P2" "0" "$R2"
    assert_eq "$A: no invalid request created an order" '{"orders":[]}' "$O_LIST"

    echo
    echo "-- step 3.$N: $A lab guard --"
    SIG=""
    http_call GET "$URL/lab/info" -H "Host: evil.example:$PORT"
    expect "G1 Host evil.example" 403 forbidden_host
    http_call GET "$URL/lab/info" -H 'Host: 127.0.0.1:1'
    expect "G2 Host with the wrong port" 403 forbidden_host
    http_call POST "$URL/lab/reset"
    expect "G3 POST without X-OrderTown-Lab" 400 lab_header_required
    http_call POST "$URL/lab/reset" -H 'X-OrderTown-Lab: 0'
    expect "G4 POST with X-OrderTown-Lab: 0" 400 lab_header_required
    http_call POST "$URL/lab/reset" -H 'X-OrderTown-Lab: 1' -H "Host: evil.example:$PORT"
    expect "G5 POST with the header but Host evil.example" 403 forbidden_host
    api "$A" POST "/lab/fail?listener=bogus"
    expect "G6 unknown failing listener" 400 invalid_request
    api "$A" GET /lab/nothing
    expect "G7 unknown lab path" 404 not_found
    GUARD_SIG="$SIG"
    http_call GET "$URL/lab/info" -H "Host: localhost:$PORT"
    G_CODE="$HTTP_CODE"
    G_APP="$(json_val "$HTTP_BODY" application)"
    http_call POST "$URL/lab/reset" -H 'X-OrderTown-Lab: 1' -H "Host: localhost:$PORT"
    R_CODE="$HTTP_CODE"
    R_STATUS="$(json_val "$HTTP_BODY" status)"
    api "$A" GET /lab/info
    P_CODE="$HTTP_CODE"
    echo "accepted: /lab/info via localhost $G_CODE ${G_APP:-?}, /lab/reset via localhost $R_CODE ${R_STATUS:-?}, /lab/info plain $P_CODE"
    assert_eq "$A: /lab/info through Host localhost:$PORT answers 200" "200" "$G_CODE"
    assert_eq "$A: /lab/info names the application" "$A" "$G_APP"
    assert_eq "$A: POST /lab/reset with header and Host localhost:$PORT answers 200" "200" "$R_CODE"
    assert_eq "$A: POST /lab/reset answers status reset" "reset" "$R_STATUS"
    assert_eq "$A: /lab/info through the plain helper answers 200" "200" "$P_CODE"

    if [ "$N" -eq 1 ]; then
      FIRST_SIG="$TABLE_SIG"
      FIRST_GSIG="$GUARD_SIG"
    else
      assert_eq "$A: the 39 (status:error) pairs equal the first app's" "$FIRST_SIG" "$TABLE_SIG"
      assert_eq "$A: the 7 guard (status:error) pairs equal the first app's" "$FIRST_GSIG" "$GUARD_SIG"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
