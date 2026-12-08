# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-07` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S07-01.sh` | 146 | `e42ecad273bca3ed83399d27ddc9d0a81fee29fecaf16620e225ff152a7ccc41` |
| 2 | `scenarios/S07-02.sh` | 250 | `f303c246564dd56d25df077d465307354c8e7e5bbe28d8dc57bdfaeb318222fc` |
| 3 | `scenarios/S07-03.sh` | 206 | `cd8d17ddcc06619a5d0a911e33af99b6a7c6a39923319af424ccb54b78d08942` |
| 4 | `scenarios/S07-04.sh` | 179 | `f570ed1707d7f3b8f827c19831bb1fe57f0d61816898fe21995110e53b383b4f` |
| 5 | `scenarios/S07-05.sh` | 83 | `cf904747c2e1ac91ce47faa6da627efd8f17abcb1d2d02edf6637943892c4e35` |
| 6 | `scenarios/S07-06.sh` | 179 | `c2f61ce0dcd25cfc49a8ac3ae9b146de2b93dec3929ef6131cc8c9e6b35d8bed` |
| 7 | `scenarios/S07-07.sh` | 261 | `a39ff1b9b02ff4b89a7f96321aca37a78a3181578ec1b4eb838c1080761e5e8c` |
| 8 | `scenarios/S07-08.sh` | 206 | `a592d007d8b336ebe24925c526046074c940731b042ba5d8633a4718dd2d091c` |
| 9 | `scenarios/S07-09.sh` | 159 | `3d76f88bac6469cd9292e4f6a4618ba4f39880e8bc6329cfa8ad8fb12799a56b` |
| 10 | `scenarios/S07-10.sh` | 211 | `ea53ae0f6a05f35cd940ebb8c78c619ec4a9740bca14400cf72dc8ce4ccc32b5` |
| 11 | `scenarios/S07-11.sh` | 142 | `25dfe0ea6c46f958780cbec19b7b1a8ee0546bc68148d2bd09d48dd9e8c78427` |
| 12 | `scenarios/S07-12.sh` | 273 | `e246f325b37f2fa05b91633e0796a7de6ede2d8596f0d70974f4ad36dcc6bf0f` |
| 13 | `scripts/build.sh` | 55 | `9f9b87c0e3a9aaea07b11ff43505bf068bc7317f1d2e8f02fda1b81feb008ff3` |
| 14 | `scripts/compare.sh` | 29 | `a8d68f5d6ec155e649560050b7de2eefe65e6d757a092e0532cc894b1b7b1b0f` |
| 15 | `scripts/health.sh` | 50 | `4f71712feb8b203d4ccc117ef3742a55efd58f2057c1f2e6c77ee23e703f3cd0` |
| 16 | `scripts/lib.sh` | 816 | `66498eb5afc604349c7493a7b996bbf0f65561dccec26b96fe9992351ace7667` |
| 17 | `scripts/reset.sh` | 48 | `f7125f9bb933a85aae6888a016bde9b7111d2e844628324ecc5dcd43df51c128` |
| 18 | `scripts/run-scenario.sh` | 157 | `f09b696a87993c5fd0fdc974d7bb804a2f2d6fe8537c996aa056647b96d57b63` |
| 19 | `scripts/start.sh` | 214 | `2e82eda57fc0b944b95e8eab5019d93217ec2b686ba7a42e21dd2bf8fd644fa2` |
| 20 | `scripts/stop.sh` | 25 | `7bb7baa4cebe9d8c3fdec3ae7db632ad411933a7cbf4ce1f1df57d9e59aaf537` |
| 21 | `scripts/test.sh` | 138 | `353620f2140ba9d1d9dfd57623981e9882e00a5383da2467055c803cacfd1b8d` |
| 22 | `scripts/tool.sh` | 20 | `401095e0f69296a2c4a9d40e89d99bf77888d84dce8e20643423cf7660def25d` |

## `scenarios/S07-01.sh`

`````bash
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
`````

## `scenarios/S07-02.sh`

`````bash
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
`````

## `scenarios/S07-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S07-03
# Title            : The inventory invariant holds: nothing is reserved on a rejection, two lines are all-or-nothing, and a race for the last unit has one winner
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A shop that sells the same last Desk Lamp to two customers, or that keeps stock reserved for an order it refused, loses money and
#                    trust. The rule is the same in both structures: an order is reserved ALL OR NOTHING, a rejected order leaves no reservation
#                    and no order behind, and when ten customers fire at the single P2 unit at the same moment exactly one gets it. The modular
#                    app keeps the rule inside the inventory module (one lock, an atomic reserve); the baseline keeps it inside a shared
#                    repository. The /lab/consistency report must stay consistent on both: it recomputes the stock from the orders.
# Prerequisites    : Java 21, curl, the two jars built (bash scripts/build.sh all). Ports 20701 and 20702 free. The scenario starts both apps itself
#                    and stops them in its EXIT trap, and removes its temporary folder. A missing jar makes it exit with status 2. The two bursts
#                    are released together through a barrier file (bounded wait, no sleep decides the result).
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-03   or   bash scenarios/S07-03.sh)
# Commands         : start_app modular ; start_app baseline ; per app: lab_reset ; POST /api/v1/orders (P2 x 2) ; GET /api/v1/stock/P2 ; POST
#                    /api/v1/orders (P1 x 6) ; GET /api/v1/stock/P1 ; lab_reset ; POST /api/v1/orders (P1 x 1 and P2 x 2) ; GET /api/v1/stock/P1 ;
#                    GET /api/v1/stock/P2 ; GET /api/v1/orders ; GET /lab/consistency ; lab_reset ; burst 1: 10 x POST /api/v1/orders (P2 x 1)
#                    in parallel ; GET /api/v1/stock/P2 ; GET /api/v1/orders ; GET /lab/consistency ; lab_reset ; burst 2: 8 x POST /api/v1/orders
#                    (P1 x 1) in parallel ; GET /api/v1/stock/P1 ; GET /lab/consistency
# Configuration key to change : the reservation rule (modular: inventory.internal.InMemoryInventory.reserve; baseline: the inventory repository
#                    and OrderService), the fixture stock (P1 5, P2 1).
# Assertions       : 54 fixed assertions = 2 apps x 27. Per app (27): step A, one line too many (7): P2 x 2 answers 422 (1) with error
#                    insufficient_stock (1), P2 onHand 1 (1), reserved 0 (1), available 1 (1); P1 x 6 answers 422 (1), P1 reserved 0 (1); step B,
#                    all or nothing (6): the order with lines P1 x 1 and P2 x 2 answers 422 (1) with error insufficient_stock (1), P1 reserved 0
#                    (1) (the first line was NOT kept), P2 reserved 0 (1), GET /api/v1/orders is exactly {"orders":[]} (1), consistency says
#                    consistent (1); burst 1, ten parallel orders for the one P2 unit (8): exactly one 201 (1), exactly nine
#                    422:insufficient_stock (1), no 5xx answer (1), P2 onHand 0 (1), P2 reserved 0 (1), consistent true (1), the raw consistency
#                    body contains "violations":[] (1), exactly one order exists (1); burst 2, eight parallel orders of one P1 against a stock of
#                    5 (6): exactly five 201 (1), exactly three 422:insufficient_stock (1), no 5xx answer (1), P1 onHand 0 (1), P1 reserved 0 (1),
#                    consistent true (1). Total per app 7 + 6 + 8 + 6 = 27.
# Predicted outcome (PREDICTED, not measured): every rejection leaves stock and orders untouched; each burst has exactly the predicted winners and
#                    P2 and P1 end at on hand 0, reserved 0 (the winners were shipped synchronously); consistency stays true.
# Diagnostic hypotheses: P1 reserved 1 after step B means the reserve applied line 1 before failing on line 2 (no atomicity); two 201 in burst 1 or
#                    nine winners in burst 2 means a check-then-act race on the stock (no lock around read and update); a 5xx during a burst with
#                    a lock message in .run/NAME.log means a deadlock or an unhandled exception in the reservation; consistent false means the
#                    reserved counter drifted from the orders (an update was lost or a rollback was missed).
# Fix              : check every line and apply them under ONE lock (or one atomic section), release nothing twice, and keep the stock rule in
#                    exactly one class that every caller uses.
# Rollback         : n/a (the lab reset restores the fixture).
# Cleanup          : the trap kills background requests, stops both apps and removes the temporary files. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 3 minutes (two JVM starts, 2 x 18 parallel requests).
# Production adaptation: scale the burst with a load tool, and enforce the invariant in the database (a constraint such as reserved <= on_hand) too.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-03 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-03)"
status=0
{
  STARTED=""
  TMPD=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/ordertown-s0703.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # fire <APP> <CUSTOMER> <LINES_JSON> <OUTFILE>: waits (bounded: 20 s) for the barrier file, places one order, writes "<status>:<error>".
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    place_order "$1" "$2" "$3"
    printf '%s:%s\n' "$HTTP_CODE" "$(json_val "$HTTP_BODY" error)" > "$4"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a line that matches.
  count_codes() { cat "$TMPD/$1".*.res 2>/dev/null | grep -Ec "$2" || true; }
  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # stock_field <APP> <PRODUCT> <FIELD>: one field of GET /api/v1/stock/PRODUCT.
  stock_field() {
    api "$1" GET "/api/v1/stock/$2"
    json_val "$HTTP_BODY" "$3"
  }

  echo "== S07-03 the inventory invariant on the modular app and the baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app modular
  begin_app baseline

  N=0
  for A in modular baseline; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A, one line too many --"
    lab_reset "$A"
    place_order "$A" C-100 '[{"productId":"P2","quantity":2}]'
    A1_CODE="$HTTP_CODE"
    A1_ERR="$(json_val "$HTTP_BODY" error)"
    echo "P2 x 2: HTTP $A1_CODE $HTTP_BODY"
    api "$A" GET /api/v1/stock/P2
    A1_P2="$HTTP_BODY"
    echo "stock P2: $A1_P2"
    place_order "$A" C-100 '[{"productId":"P1","quantity":6}]'
    A2_CODE="$HTTP_CODE"
    echo "P1 x 6: HTTP $A2_CODE $HTTP_BODY"
    A2_RES="$(stock_field "$A" P1 reserved)"
    assert_eq "$A: P2 x 2 above the stock of 1 answers 422" "422" "$A1_CODE"
    assert_eq "$A: P2 x 2 error code" "insufficient_stock" "$A1_ERR"
    assert_eq "$A: P2 onHand is still 1" "1" "$(json_val "$A1_P2" onHand)"
    assert_eq "$A: P2 reserved is still 0" "0" "$(json_val "$A1_P2" reserved)"
    assert_eq "$A: P2 available is still 1" "1" "$(json_val "$A1_P2" available)"
    assert_eq "$A: P1 x 6 above the stock of 5 answers 422" "422" "$A2_CODE"
    assert_eq "$A: P1 reserved is still 0" "0" "$A2_RES"

    echo
    echo "-- step 3.$N: $A, all or nothing across two lines --"
    lab_reset "$A"
    place_order "$A" C-100 '[{"productId":"P1","quantity":1},{"productId":"P2","quantity":2}]'
    B_CODE="$HTTP_CODE"
    B_ERR="$(json_val "$HTTP_BODY" error)"
    echo "P1 x 1 and P2 x 2: HTTP $B_CODE $HTTP_BODY"
    B_P1="$(stock_field "$A" P1 reserved)"
    B_P2="$(stock_field "$A" P2 reserved)"
    api "$A" GET /api/v1/orders
    B_ORDERS="$HTTP_BODY"
    api "$A" GET /lab/consistency
    B_CONS="$HTTP_BODY"
    echo "reserved P1=${B_P1:-?} P2=${B_P2:-?} orders=$B_ORDERS consistency=$B_CONS"
    assert_eq "$A: the two-line order answers 422" "422" "$B_CODE"
    assert_eq "$A: the two-line order error code" "insufficient_stock" "$B_ERR"
    assert_eq "$A: P1 reserved is 0 (the first line was not kept)" "0" "$B_P1"
    assert_eq "$A: P2 reserved is 0" "0" "$B_P2"
    assert_eq "$A: no order was stored" '{"orders":[]}' "$B_ORDERS"
    assert_eq "$A: consistency says consistent" "true" "$(json_val "$B_CONS" consistent)"

    echo
    echo "-- step 4.$N: $A, burst 1: ten parallel orders for the single P2 unit --"
    lab_reset "$A"
    rm -f "$TMPD/go"
    i=1
    while [ "$i" -le 10 ]; do
      fire "$A" "$(printf 'C-R%03d' "$i")" '[{"productId":"P2","quantity":1}]' "$TMPD/$A-b1.$i.res" &
      i=$((i + 1))
    done
    touch "$TMPD/go"
    wait
    C1_201="$(count_codes "$A-b1" '^201:')"
    C1_422="$(count_codes "$A-b1" '^422:insufficient_stock$')"
    C1_5XX="$(count_codes "$A-b1" '^5[0-9][0-9]:')"
    api "$A" GET /api/v1/stock/P2
    C1_P2="$HTTP_BODY"
    api "$A" GET /api/v1/orders
    C1_ORDERS="$(count_of "$HTTP_BODY" '"orderId"')"
    api "$A" GET /lab/consistency
    C1_CONS="$HTTP_BODY"
    echo "burst 1: created=$C1_201 rejected=$C1_422 server_errors=$C1_5XX stock=$C1_P2 orders=$C1_ORDERS consistency=$C1_CONS"
    assert_eq "$A: burst 1, exactly one order was created (201)" "1" "$C1_201"
    assert_eq "$A: burst 1, exactly nine orders were rejected with insufficient_stock" "9" "$C1_422"
    assert_eq "$A: burst 1, no 5xx answer" "0" "$C1_5XX"
    assert_eq "$A: burst 1, P2 onHand is 0 (the winner was shipped, never below 0)" "0" "$(json_val "$C1_P2" onHand)"
    assert_eq "$A: burst 1, P2 reserved is 0" "0" "$(json_val "$C1_P2" reserved)"
    assert_eq "$A: burst 1, consistency says consistent" "true" "$(json_val "$C1_CONS" consistent)"
    assert_contains "$A: burst 1, consistency lists no violation" "$C1_CONS" '"violations":\[\]'
    assert_eq "$A: burst 1, exactly one order exists" "1" "$C1_ORDERS"

    echo
    echo "-- step 5.$N: $A, burst 2: eight parallel orders of one P1 against a stock of 5 --"
    lab_reset "$A"
    rm -f "$TMPD/go"
    i=1
    while [ "$i" -le 8 ]; do
      fire "$A" "$(printf 'C-S%03d' "$i")" '[{"productId":"P1","quantity":1}]' "$TMPD/$A-b2.$i.res" &
      i=$((i + 1))
    done
    touch "$TMPD/go"
    wait
    C2_201="$(count_codes "$A-b2" '^201:')"
    C2_422="$(count_codes "$A-b2" '^422:insufficient_stock$')"
    C2_5XX="$(count_codes "$A-b2" '^5[0-9][0-9]:')"
    api "$A" GET /api/v1/stock/P1
    C2_P1="$HTTP_BODY"
    api "$A" GET /lab/consistency
    C2_CONS="$HTTP_BODY"
    echo "burst 2: created=$C2_201 rejected=$C2_422 server_errors=$C2_5XX stock=$C2_P1 consistency=$C2_CONS"
    assert_eq "$A: burst 2, exactly five orders were created (201)" "5" "$C2_201"
    assert_eq "$A: burst 2, exactly three orders were rejected with insufficient_stock" "3" "$C2_422"
    assert_eq "$A: burst 2, no 5xx answer" "0" "$C2_5XX"
    assert_eq "$A: burst 2, P1 onHand is 0" "0" "$(json_val "$C2_P1" onHand)"
    assert_eq "$A: burst 2, P1 reserved is 0" "0" "$(json_val "$C2_P1" reserved)"
    assert_eq "$A: burst 2, consistency says consistent" "true" "$(json_val "$C2_CONS" consistent)"
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S07-04.sh`

`````bash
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
`````

## `scenarios/S07-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S07-05
# Title            : Module boundaries are enforced by tests: the rules pass on the production classes and every violation probe is caught
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : A modular monolith stays modular only while someone notices the first wrong import. Under deadline a developer calls
#                    billing.internal from ordering, or lets two modules depend on each other, and the boundary is gone without any test failing.
#                    The modular app carries executable rules (ArchUnit, called from plain JUnit tests): ModuleBoundaryTest checks the production
#                    classes (nobody uses another module's internal package, no cycles between modules, only the declared dependencies, a
#                    framework-free shared kernel, java.net.http only in the remote fulfilment adapter, no module depends on platform, controllers
#                    live in web packages), and ModuleBoundaryViolationProbeTest feeds each rule a deliberately violating TEST-ONLY class and
#                    requires the rule to FAIL, so a rule that silently checks nothing is caught too. This scenario runs both classes and requires
#                    them to be green, not skipped and not empty.
# Prerequisites    : Java 21 and Maven on PATH (the first run needs internet access to download dependencies, UNVERIFIED C-01..C-03). No running app
#                    and no network afterwards. The scenario runs bash scripts/test.sh modular --tests ModuleBoundaryTest and then bash
#                    scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest, and parses the line 'app=modular tests_run=N failures=N
#                    errors=N skipped=N' of each run (the Spring-free ArchUnit tests need no port). Without mvn or java the scenario exits with
#                    status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-05   or   bash scenarios/S07-05.sh)
# Commands         : bash scripts/test.sh modular --tests ModuleBoundaryTest ; bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest
# Configuration key to change : the rule factories in apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java and the
#                    probe classes under the packages named probe (for example billing.internal.probe.BillingTouchesOrderingInternal).
# Assertions       : 10 fixed assertions = 2 test classes x 5. Per class (5): scripts/test.sh exits 0 (1); tests_run is at least the documented
#                    minimum (1); failures 0 (1); errors 0 (1); skipped 0 (1). DOCUMENTED ASSUMED MINIMA, not the exact declared counts (the test
#                    author decides those and the documents recount them, check C-19): ModuleBoundaryTest at least 8 tests (one per rule MR1..MR8,
#                    plus guard tests that each selection is non-empty), ModuleBoundaryViolationProbeTest at least 7 tests (one per probe class of
#                    brief section 4.5: BillingTouchesOrderingInternal, CatalogDependsOnOrdering, SharedKernelUsesSpring, OrderingApiLeaksInternal,
#                    OrderingUsesHttpClient, InventoryDependsOnPlatform, FulfilmentDependsOnBilling).
# Predicted outcome (PREDICTED, not measured): every rule passes on the production classes, and every probe makes its rule throw an AssertionError,
#                    so both classes are green with no failures, no errors and no skipped tests.
# Diagnostic hypotheses: tests_run=0 means the class name differs from the contract (ModuleBoundaryTest, ModuleBoundaryViolationProbeTest) or the
#                    run stopped before the test phase (see the Maven output above and .run/results/test-modular-*.txt); errors with a class-file
#                    exception usually mean ArchUnit cannot read Java 21 class files (check C-02); a failing ModuleBoundaryTest names the violated
#                    rule and the offending class: repair the production dependency, not the rule; a failing probe test means a rule does not
#                    detect the violation it claims to detect: read the probe class header to see which rule it targets, and remember that a rule
#                    that judges the accessed side only sees classes the test imported (both ends must be imported).
# Fix              : repair the production dependency when ModuleBoundaryTest fails; strengthen the rule (or import both ends in the probe test) when a
#                    probe is not caught.
# Rollback         : n/a (nothing is changed; the target/ folder is rebuilt by Maven).
# Manual experiment (documented, NOT executed by this script): in apps/modular/src/main/java/com/senior/ordertown/billing/internal add the line
#                    "import com.senior.ordertown.ordering.internal.OrderService;" to any billing class and use the type once, then run
#                    bash scripts/test.sh modular --tests ModuleBoundaryTest. Expected: the test class FAILS and names the module-internal rule
#                    and the billing class. Remove the import again and re-run: green. This is exactly what the probe classes automate.
# Cleanup          : nothing is left running. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 2 to 6 minutes (two Maven test runs; the first run downloads dependencies).
# Production adaptation: run the same rules in the pipeline on every commit and fail the build on a violation; see Spring Modulith as the framework route.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd mvn
require_cmd java
OUT="$(result_file S07-05)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # run_class <TestClass> <minimum tests>: runs one test class of the modular app through test.sh and asserts five things about it.
  run_class() {
    local cls="$1" min="$2" rc=0 txt line
    txt="$(bash scripts/test.sh modular --tests "$cls" 2>&1)" || rc=$?
    printf '%s\n' "$txt" | tail -n 12
    line="$(printf '%s\n' "$txt" | grep -E '(^|[[:space:]])app=modular[[:space:]]' | grep 'tests_run=' | tail -n 1 || true)"
    assert_eq "modular/$cls: scripts/test.sh exits 0" "0" "$rc"
    assert_ge "modular/$cls: ran at least $min tests (documented minimum)" "$min" "$(kv "$line" tests_run)"
    assert_eq "modular/$cls: failures" "0" "$(kv "$line" failures)"
    assert_eq "modular/$cls: errors" "0" "$(kv "$line" errors)"
    assert_eq "modular/$cls: skipped" "0" "$(kv "$line" skipped)"
  }

  echo "== S07-05 module boundary rules and violation probes =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: ModuleBoundaryTest (the rules on the production classes) --"
  run_class ModuleBoundaryTest 8
  echo
  echo "-- step 2: ModuleBoundaryViolationProbeTest (each rule must catch its probe) --"
  run_class ModuleBoundaryViolationProbeTest 7
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S07-06.sh`

`````bash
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
`````

## `scenarios/S07-07.sh`

`````bash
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
`````

## `scenarios/S07-08.sh`

`````bash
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
`````

## `scenarios/S07-09.sh`

`````bash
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
`````

## `scenarios/S07-10.sh`

`````bash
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
`````

## `scenarios/S07-11.sh`

`````bash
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
`````

## `scenarios/S07-12.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S07-12
# Title            : The Coupling tool measures the difference, and the shop refuses unsafe configuration, hides its lab by default and guards it when on
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Two claims of the week must be checked from the outside. (1) "The modular app is less coupled than the baseline" is only a
#                    slogan until a tool counts it: the Coupling tool (tools/Coupling.java, JDK only) reads both source trees and reports area
#                    cycles, bidirectional area pairs and references into another module's internals; the PREDICTED direction is zero for the
#                    modular app and above zero for the baseline (the numbers are indicative, known defect 14). (2) A shop that starts with a
#                    typo in its fulfilment mode, with a remote fulfilment URL that points to a stranger's machine, with a timeout of 5 ms or
#                    bound to every network interface fails later and in a confusing place; failing fast at startup with a message that names
#                    the property is cheaper, and the lab endpoints (reset, failure injection) must answer 404 unless explicitly enabled and
#                    must be guarded by a Host check and a custom header when enabled.
# Prerequisites    : Java 21, curl, the modular and baseline jars built (bash scripts/build.sh all). Ports 20701 and 20702 free. No Maven run. The
#                    scenario starts apps itself (through scripts/start.sh, also WITHOUT --lab) and starts refusal cases directly with java -jar
#                    (port 0, loopback, ambient SPRING_*, SERVER_*, MANAGEMENT_*, ORDERTOWN_*, FULFILMENT_*, OT_* and JAVA_TOOL_OPTIONS variables
#                    removed, lab off), each bounded by 60 s. Everything is stopped by the EXIT trap. A missing jar makes it exit with status 2.
# Working directory: week-07   (run: bash scripts/run-scenario.sh S07-12   or   bash scenarios/S07-12.sh)
# Commands         : bash scripts/compare.sh --format flat ; bash scripts/start.sh --app modular --fulfilment-mode bogus --lab ; bash scripts/start.sh
#                    --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703 ; java -jar apps/modular/target/
#                    ordertown-modular.jar with --ordertown.fulfilment.mode=bogus, --ordertown.fulfilment.read-timeout-ms=5, --server.address=0.0.0.0,
#                    and mode remote with a URL that has a path ; bash scripts/start.sh --app modular (no --lab) and --app baseline (no --lab) :
#                    GET /lab/info, POST /lab/reset, POST /lab/fail?listener=none, GET /lab/events, GET /lab/consistency, GET /actuator/health,
#                    GET /api/v1/products ; start_app modular : the five hostile or incomplete lab requests and two accepted ones
# Configuration key to change : ordertown.fulfilment.mode, ordertown.fulfilment.url, ordertown.fulfilment.read-timeout-ms, server.address
#                    (platform.config.StartupChecks), ordertown.lab.enabled (platform.web.LabController and the filter order), the guard
#                    (platform.web.LabGuardFilter); the tool options (scripts/compare.sh, tools/Coupling.java).
# Assertions       : 53 fixed assertions. Coupling tool (9): compare.sh exits 0 (1); modular classes at least 1 (1) and baseline classes at least 1
#                    (1) (the tool really read both trees); area_cycles is 0 for modular (1) and at least 1 for baseline (1);
#                    cross_area_internal_refs is 0 for modular (1) and at least 1 for baseline (1); bidirectional_area_pairs is 0 for modular (1)
#                    and at least 1 for baseline (1). Refusals (12 = 6 x 2): start.sh with --fulfilment-mode bogus exits at least 1 (1) and its
#                    message names --fulfilment-mode (1); start.sh with remote mode and the non-loopback URL http://192.0.2.10:20703 exits at least
#                    1 (1) and .run/modular.log names ordertown.fulfilment.url (1); java with --ordertown.fulfilment.mode=bogus exits at least 1
#                    (1) and the output names ordertown.fulfilment.mode (1); java with --ordertown.fulfilment.read-timeout-ms=5 exits at least 1
#                    (1) and the output names ordertown.fulfilment.read-timeout-ms (1); java with --server.address=0.0.0.0 exits at least 1 (1)
#                    and the output names server.address (1); java with remote mode and the URL http://127.0.0.1:20703/evil (a path) exits at
#                    least 1 (1) and the output names ordertown.fulfilment.url (1). Lab off (13): modular without --lab: GET /lab/info answers 404
#                    (1) with error not_found (1); POST /lab/reset 404 (1); POST /lab/fail?listener=none 404 (1); GET /lab/events 404 (1); GET
#                    /lab/consistency 404 (1); GET /lab/info with Host evil.example:20701 still 404 (1) (the flag is checked before the guard); GET
#                    /actuator/health 200 (1); GET /api/v1/products 200 (1); baseline without --lab: GET /lab/info 404 (1), POST /lab/reset 404
#                    (1), GET /lab/info with Host evil.example:20702 404 (1), GET /actuator/health 200 (1). Lab guard on (19): five refused requests
#                    x 3 = 15 (HTTP status (1), error code (1), body exactly {"status":N,"error":"...","message":"..."} (1)): Host
#                    evil.example:20701 (403 forbidden_host); Host 127.0.0.1:1 (403 forbidden_host); POST /lab/reset without the header (400
#                    lab_header_required); POST /lab/reset with X-OrderTown-Lab: 0 (400 lab_header_required); POST /lab/reset with the header but
#                    Host evil.example:20701 (403 forbidden_host); two accepted requests x 2 = 4 (GET /lab/info with Host localhost:20701 answers
#                    200 (1) and names modular (1); POST /lab/reset with the header and Host localhost:20701 answers 200 (1) and status reset (1)).
#                    9 + 12 + 13 + 19 = 53.
# Predicted outcome (PREDICTED, not measured): the tool reports area_cycles 0, cross_area_internal_refs 0 and bidirectional_area_pairs 0 for the
#                    modular app and values above 0 for the baseline; all six refusals exit non-zero with a message that names the property; with the
#                    lab off every /lab/** call answers 404 not_found while health and the API work; with the lab on the guard answers 403 or 400
#                    to the five unsafe requests and 200 to the two well-formed ones.
# Diagnostic hypotheses: a modular area_cycles above 0 or internal references above 0 means a real cross-area reference in src/main/java (the tool
#                    counts reference metrics from src/main only, so the test-only probe classes under src/test/java, which violate the rules on
#                    purpose, never count; look for the offending import with grep); a refusal that times out (exit status
#                    -1) means the application started although it must not (StartupChecks missing or too late); output without the property name
#                    means a bare stack trace instead of a clear message; /lab/info answering 200 with the lab off means the gate is missing; 200
#                    for the Host evil.example request means the guard is missing or reads the wrong header.
# Fix              : validate every property in StartupChecks with a message that names it, gate LabController on ordertown.lab.enabled BEFORE the
#                    guard, run the guard (Host, then header) before any lab logic, and keep the tool's area rules documented next to its numbers.
# Rollback         : n/a (nothing is changed; the final lab reset of the guard step restores the fixture).
# Cleanup          : the trap kills any refusal JVM still alive, stops every app this scenario started and removes the temporary folder. Full cleanup:
#                    bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 2 to 5 minutes (a few seconds of tool run, two refused starts through start.sh, four refused JVM attempts, three app starts).
# Production adaptation: add the same startup checks to the deployment pipeline (a smoke start with a broken configuration must fail), run the coupling
#                    report on every merge and watch the trend, and put authentication in front of any administrative endpoint.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

require_cmd curl
require_cmd java
for j in modular baseline; do
  [ -f "$(jar_rel "$j")" ] || { echo "S07-12 precondition failed: $(jar_rel "$j") is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
done
OUT="$(result_file S07-12)"
status=0
{
  STARTED=""
  TMPD=""
  REFUSE_PIDS=""
  scenario_cleanup() {
    kill_background_jobs $REFUSE_PIDS
    local sa
    for sa in $STARTED; do ( stop_app "$sa" ) >/dev/null 2>&1 || true; done
    if [ -n "$TMPD" ] && [ -d "$TMPD" ]; then
      rm -f "$TMPD"/* 2>/dev/null || true
      rmdir "$TMPD" 2>/dev/null || true
    fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/ordertown-s0712.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # refuse_run <java args...>: starts the modular jar in the background with the ambient settings removed (port 0, loopback, lab off), waits at
  # most 60 s for it to exit and sets REFUSE_RC (the exit status, or -1 when it was still running and had to be killed) and REFUSE_LOG (its output).
  refuse_run() {
    local logf pid i=0 rc=0 jarf
    jarf="$(jar_rel modular)"
    logf="$TMPD/refuse-$$-$RANDOM.log"
    (
      for ev in $(compgen -A export || true); do
        case "$ev" in
          SPRING_*|SERVER_*|MANAGEMENT_*|ORDERTOWN_*|FULFILMENT_*|OT_*|JDK_JAVA_OPTIONS|JAVA_TOOL_OPTIONS|_JAVA_OPTIONS) unset "$ev" 2>/dev/null || true ;;
        esac
      done
      exec java -Xmx256m -jar "$jarf" --server.port=0 --server.address=127.0.0.1 "$@"
    ) >"$logf" 2>&1 &
    pid=$!
    REFUSE_PIDS="$pid"
    while kill -0 "$pid" 2>/dev/null && [ "$i" -lt 120 ]; do
      sleep 0.5
      i=$((i + 1))
    done
    if kill -0 "$pid" 2>/dev/null; then
      kill_tree "$pid"
      wait "$pid" 2>/dev/null || true
      REFUSE_RC="-1"
    else
      wait "$pid" || rc=$?
      REFUSE_RC="$rc"
    fi
    REFUSE_PIDS=""
    REFUSE_LOG="$(cat "$logf" 2>/dev/null || true)"
    rm -f "$logf"
  }
  # expect <label> <status> <error>: three assertions on the last HTTP result (the lab guard step uses it with A=modular).
  expect() {
    assert_eq "$A: $1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$A: $1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
    assert_contains "$A: $1, body is exactly status, error, message" "$HTTP_BODY" "^\{\"status\":$2,\"error\":\"$3\",\"message\":\".*\"\}\$"
  }

  echo "== S07-12 coupling numbers, startup refusal, lab off and lab guard =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: the Coupling tool on both trees (bash scripts/compare.sh --format flat) --"
  CMP_RC=0
  CMP="$(bash scripts/compare.sh --format flat)" || CMP_RC=$?
  printf '%s\n' "$CMP" | sed -n '1,40p'
  echo "compare.sh exit status $CMP_RC"
  assert_eq "compare.sh exits 0" "0" "$CMP_RC"
  assert_ge "the tool read the modular tree (classes at least 1)" 1 "$(kv "$CMP" app.modular.classes)"
  assert_ge "the tool read the baseline tree (classes at least 1)" 1 "$(kv "$CMP" app.baseline.classes)"
  assert_eq "modular: area_cycles" "0" "$(kv "$CMP" app.modular.area_cycles)"
  assert_ge "baseline: area_cycles at least 1" 1 "$(kv "$CMP" app.baseline.area_cycles)"
  assert_eq "modular: cross_area_internal_refs" "0" "$(kv "$CMP" app.modular.cross_area_internal_refs)"
  assert_ge "baseline: cross_area_internal_refs at least 1" 1 "$(kv "$CMP" app.baseline.cross_area_internal_refs)"
  assert_eq "modular: bidirectional_area_pairs" "0" "$(kv "$CMP" app.modular.bidirectional_area_pairs)"
  assert_ge "baseline: bidirectional_area_pairs at least 1" 1 "$(kv "$CMP" app.baseline.bidirectional_area_pairs)"

  echo
  echo "-- step 2: refused starts through scripts/start.sh --"
  stop_app modular
  STARTED="$STARTED modular"
  R1_RC=0
  R1_TXT="$(bash scripts/start.sh --app modular --fulfilment-mode bogus --lab 2>&1)" || R1_RC=$?
  printf '%s\n' "$R1_TXT" | tail -n 3
  assert_ge "start.sh with --fulfilment-mode bogus exits with a failure status" 1 "$R1_RC"
  assert_contains "start.sh names --fulfilment-mode in its message" "$R1_TXT" 'fulfilment-mode'
  stop_app modular
  R2_RC=0
  R2_TXT="$(bash scripts/start.sh --app modular --lab --fulfilment-mode remote --fulfilment-url http://192.0.2.10:20703 2>&1)" || R2_RC=$?
  printf '%s\n' "$R2_TXT" | tail -n 3
  R2_LOG="$(cat "$RUN_DIR/modular.log" 2>/dev/null || true)"
  echo "start.sh exit status $R2_RC; the application log names: $(printf '%s\n' "$R2_LOG" | grep -m 1 'ordertown.fulfilment.url' || echo '(nothing)')"
  assert_ge "start.sh with a non-loopback fulfilment URL exits with a failure status" 1 "$R2_RC"
  assert_contains "the application log names ordertown.fulfilment.url" "$R2_LOG" 'ordertown\.fulfilment\.url'
  stop_app modular

  echo
  echo "-- step 3: refused starts of the jar itself (each at most 60 s) --"
  refuse_run --ordertown.fulfilment.mode=bogus
  echo "bogus mode: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'ordertown\.fulfilment\.mode' | head -n 2 || true
  assert_ge "bogus fulfilment mode: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "bogus fulfilment mode: the output names ordertown.fulfilment.mode" "$REFUSE_LOG" 'ordertown\.fulfilment\.mode'
  refuse_run --ordertown.fulfilment.read-timeout-ms=5
  echo "read timeout 5 ms: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'read-timeout-ms' | head -n 2 || true
  assert_ge "read timeout of 5 ms: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "read timeout of 5 ms: the output names ordertown.fulfilment.read-timeout-ms" "$REFUSE_LOG" 'ordertown\.fulfilment\.read-timeout-ms'
  refuse_run --server.address=0.0.0.0
  echo "bind to every interface: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'server\.address' | head -n 2 || true
  assert_ge "server.address 0.0.0.0: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "server.address 0.0.0.0: the output names server.address" "$REFUSE_LOG" 'server\.address'
  refuse_run --ordertown.fulfilment.mode=remote --ordertown.fulfilment.url=http://127.0.0.1:20703/evil
  echo "remote URL with a path: exit status $REFUSE_RC"
  printf '%s\n' "$REFUSE_LOG" | grep -iE 'ordertown\.fulfilment\.url' | head -n 2 || true
  assert_ge "remote URL with a path: the JVM exits with a failure status" 1 "$REFUSE_RC"
  assert_contains "remote URL with a path: the output names ordertown.fulfilment.url" "$REFUSE_LOG" 'ordertown\.fulfilment\.url'

  echo
  echo "-- step 4: lab disabled (the default), modular and baseline --"
  stop_app modular
  STARTED="$STARTED baseline"
  bash scripts/start.sh --app modular || { echo "start of modular failed (see .run/modular.log)"; exit 1; }
  api modular GET /lab/info
  L1_CODE="$HTTP_CODE"
  L1_ERR="$(json_val "$HTTP_BODY" error)"
  api modular POST /lab/reset
  L2_CODE="$HTTP_CODE"
  api modular POST "/lab/fail?listener=none"
  L3_CODE="$HTTP_CODE"
  api modular GET /lab/events
  L4_CODE="$HTTP_CODE"
  api modular GET /lab/consistency
  L5_CODE="$HTTP_CODE"
  api modular GET /lab/info '' -H 'Host: evil.example:20701'
  L6_CODE="$HTTP_CODE"
  api modular GET /actuator/health
  H_CODE="$HTTP_CODE"
  api modular GET /api/v1/products
  P_CODE="$HTTP_CODE"
  echo "modular, lab off: info $L1_CODE ${L1_ERR:-?}, reset $L2_CODE, fail $L3_CODE, events $L4_CODE, consistency $L5_CODE, evil host $L6_CODE, health $H_CODE, products $P_CODE"
  assert_eq "modular: GET /lab/info answers 404 when the lab is off" "404" "$L1_CODE"
  assert_eq "modular: GET /lab/info error code" "not_found" "$L1_ERR"
  assert_eq "modular: POST /lab/reset answers 404 when the lab is off" "404" "$L2_CODE"
  assert_eq "modular: POST /lab/fail answers 404 when the lab is off" "404" "$L3_CODE"
  assert_eq "modular: GET /lab/events answers 404 when the lab is off" "404" "$L4_CODE"
  assert_eq "modular: GET /lab/consistency answers 404 when the lab is off" "404" "$L5_CODE"
  assert_eq "modular: a hostile Host on /lab/info still answers 404 (flag before guard)" "404" "$L6_CODE"
  assert_eq "modular: the health endpoint still answers 200" "200" "$H_CODE"
  assert_eq "modular: the products API still answers 200" "200" "$P_CODE"
  stop_app modular
  bash scripts/start.sh --app baseline || { echo "start of baseline failed (see .run/baseline.log)"; exit 1; }
  api baseline GET /lab/info
  B1_CODE="$HTTP_CODE"
  api baseline POST /lab/reset
  B2_CODE="$HTTP_CODE"
  api baseline GET /lab/info '' -H 'Host: evil.example:20702'
  B3_CODE="$HTTP_CODE"
  api baseline GET /actuator/health
  B4_CODE="$HTTP_CODE"
  echo "baseline, lab off: info $B1_CODE, reset $B2_CODE, evil host $B3_CODE, health $B4_CODE"
  assert_eq "baseline: GET /lab/info answers 404 when the lab is off" "404" "$B1_CODE"
  assert_eq "baseline: POST /lab/reset answers 404 when the lab is off" "404" "$B2_CODE"
  assert_eq "baseline: a hostile Host on /lab/info still answers 404 (flag before guard)" "404" "$B3_CODE"
  assert_eq "baseline: the health endpoint still answers 200" "200" "$B4_CODE"
  stop_app baseline

  echo
  echo "-- step 5: lab enabled, the guard answers --"
  A=modular
  begin_app() {
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  begin_app modular
  api modular GET /lab/info '' -H 'Host: evil.example:20701'
  expect "G1 Host evil.example" 403 forbidden_host
  api modular GET /lab/info '' -H 'Host: 127.0.0.1:1'
  expect "G2 Host with the wrong port" 403 forbidden_host
  API_OMIT_LAB_HEADER=true api modular POST /lab/reset
  expect "G3 POST without X-OrderTown-Lab" 400 lab_header_required
  api modular POST /lab/reset '' -H 'X-OrderTown-Lab: 0'
  expect "G4 POST with X-OrderTown-Lab: 0" 400 lab_header_required
  api modular POST /lab/reset '' -H 'Host: evil.example:20701'
  expect "G5 POST with the header but Host evil.example" 403 forbidden_host
  api modular GET /lab/info '' -H 'Host: localhost:20701'
  G_CODE="$HTTP_CODE"
  G_APP="$(json_val "$HTTP_BODY" application)"
  api modular POST /lab/reset '' -H 'Host: localhost:20701'
  R_CODE="$HTTP_CODE"
  R_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "accepted: /lab/info via localhost $G_CODE ${G_APP:-?}, /lab/reset via localhost $R_CODE ${R_STATUS:-?}"
  assert_eq "modular: /lab/info through Host localhost:20701 answers 200" "200" "$G_CODE"
  assert_eq "modular: /lab/info names the application" "modular" "$G_APP"
  assert_eq "modular: POST /lab/reset with header and Host localhost:20701 answers 200" "200" "$R_CODE"
  assert_eq "modular: POST /lab/reset answers status reset" "reset" "$R_STATUS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/build.sh`

`````bash
#!/usr/bin/env bash
# build.sh - builds one or all OrderTown apps: mvn -q -f apps/<dir>/pom.xml -Dmaven.test.skip=true package
#
# Usage (from week-07):  bash scripts/build.sh [modular|baseline|fulfilment|all]      (default: all)
# The service is named 'fulfilment', its directory is apps/fulfilment-service.
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies (UNVERIFIED, checks C-01 and C-02: Spring Boot 4.0.0, ArchUnit 1.4.1).
# Every app is its OWN Maven build (own pom.xml, own target/, no parent POM shared, no aggregation); the loop below runs independent
# builds and keeps going after a failed one, so one broken app does not hide the state of the others.
# Expected artefact per app (printed, and checked after the build):
#   apps/modular/target/ordertown-modular.jar   apps/baseline/target/ordertown-baseline.jar
#   apps/fulfilment-service/target/fulfilment-service.jar
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab jars); run them with:
#   bash scripts/test.sh
# The jars are touched after the build so that lib.sh ensure_built (which compares source and pom.xml times with the jar) does not
# rebuild an unchanged tree.
# Exit status: 0 every selected app built and its jar is present; 1 a build failed or a jar is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (modular|baseline|fulfilment|all)"

SELECTED="$(apps_of "${1:-all}")"

require_java21
need_cmd mvn

FAILED=""
for a in $SELECTED; do
  dir="$(app_dir_of "$a")"
  pom="$PROJECT_DIR/$dir/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  log "$a: mvn -q -f $dir/pom.xml -Dmaven.test.skip=true package"
  if ! ( cd "$PROJECT_DIR" && mvn -q -f "$pom" -Dmaven.test.skip=true package ); then
    log "$a: Maven build FAILED (first run: internet access is needed; check C-01 in docs/17-VERIFICATION.md)"
    FAILED="$FAILED $a"
    continue
  fi
  art="$PROJECT_DIR/$(jar_rel "$a")"
  if [ -e "$art" ]; then
    touch "$art"
    log "$a: artefact ok:      $(jar_rel "$a")"
  else
    log "$a: artefact MISSING: $(jar_rel "$a")"
    FAILED="$FAILED $a"
  fi
done

if [ -n "$FAILED" ]; then
  die "build failed for:$FAILED (see the output above)"
fi
log "build complete: $SELECTED"
`````

## `scripts/compare.sh`

`````bash
#!/usr/bin/env bash
# compare.sh - runs the Coupling tool over the modular app and the baseline:
#   java tools/Coupling.java --app modular=apps/modular:package --app baseline=apps/baseline:name --format <flat|table>
#
# Usage (from week-07):  bash scripts/compare.sh [--format flat|table]       (default: flat)
# The tool (tools/Coupling.java, JDK only, single-file source program, no build step) scans src/main/java and src/test/java of each app
# and prints per app: classes, areas_with_classes, area_edges, bidirectional_area_pairs, area_cycles, fan_out_max, fan_out_avg_x100,
# cross_area_internal_refs, main_files, main_lines, test_files, test_methods, tests_plain, tests_with_spring. The modular app is
# read with area style 'package' (the module packages), the baseline with area style 'name' (class name keywords). It counts imports
# and word matches after stripping comments and strings, so the numbers are indicative (known defect 14); it never writes a file and
# makes no judgement. For other arguments use: bash scripts/tool.sh ...
# Exit status: the tool's (0 ran, 1 an unreadable source file, 2 usage error); 1 for a bad --format given to this script.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FORMAT="flat"
while [ $# -gt 0 ]; do
  case "$1" in
    --format) need_val "$@"; FORMAT="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$FORMAT" in
  flat|table) ;;
  *) die "--format must be flat or table" ;;
esac

run_tool --app modular=apps/modular:package --app baseline=apps/baseline:name --format "$FORMAT"
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of one or all OrderTown apps.
#
# Usage (from week-07):  bash scripts/health.sh [modular|baseline|fulfilment|all]      (default: all)
# Output, one line per app (the mode and lab values are the ones recorded at start in .run/):
#   app=<n> port=<p> status=UP|DOWN mode=<in-process|remote|service|none> lab=<true|false|none>
# Exit status: 0 every app that is started (pid file or live process) answers {"status":"UP"} and at least one is started;
#              1 a started app does not answer UP (log: .run/<app>.log);
#              2 nothing selected is running. An unknown app name exits 1.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (modular|baseline|fulfilment|all)"

STARTED=0
UNHEALTHY=0
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  recorded="false"
  alive="false"
  [ -f "$RUN_DIR/$a.pid" ] && recorded="true"
  if app_pid "$a" >/dev/null 2>&1; then alive="true"; fi
  status="DOWN"
  if [ "$recorded" = "true" ] || [ "$alive" = "true" ]; then
    STARTED=$((STARTED + 1))
    if printf '%s' "$(curl -sS --max-time 3 "$(url_of "$a")/actuator/health" 2>/dev/null || true)" | grep -Eq '"status" *: *"UP"'; then
      status="UP"
    else
      UNHEALTHY=$((UNHEALTHY + 1))
    fi
  fi
  mode="$(read_first_line "$RUN_DIR/$a.mode")"
  lab="$(read_first_line "$RUN_DIR/$a.lab")"
  echo "app=$a port=$(port_of "$a") status=$status mode=${mode:-none} lab=${lab:-none}"
done

if [ "$STARTED" -eq 0 ]; then
  echo "not running (start one with: bash scripts/start.sh --app <name> --lab)" >&2
  exit 2
fi
if [ "$UNHEALTHY" -gt 0 ]; then
  echo "UNHEALTHY: $UNHEALTHY started app(s) do not answer UP (logs: .run/<app>.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 07 (OrderTown modular shop) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the
# project folder. There is NO database, NO container, NO password and NO token in this week: nothing secret is read, stored, passed
# on a command line or printed by any script.
#
# Three independent applications, all on 127.0.0.1 (cleartext HTTP, no authentication, lab only):
#   modular     apps/modular              jar ordertown-modular.jar          port 20701
#   baseline    apps/baseline             jar ordertown-baseline.jar         port 20702
#   fulfilment  apps/fulfilment-service   jar fulfilment-service.jar         port 20703
# Files under .run/ (folder mode 700, files mode 600):
#   <app>.pid  <app>.log  <app>.lab  <app>.mode  results/
#
# Function index (every function is documented where it is defined):
#   basics        log die note need_cmd require_cmd is_int is_uint is_port is_num read_first_line usage_of need_val
#   .env          load_env_file require_java21
#   apps          is_app port_of url_of app_dir_of jar_name_of jar_rel apps_of app_pid running_apps
#   processes     port_in_use port_owner_hint _scrub_environment descendants_of kill_tree kill_background_jobs stop_process live_pid
#   HTTP          http_status http_call http_header api place_order std_order
#   extraction    json_num json_val kv kv_or_zero
#   assertions    pass fail assert_eq assert_ne assert_ge assert_le assert_contains assert_not_contains assert_status
#                 finish_assertions skip_scenario
#   results       result_file
#   build         sources_newer_than ensure_built run_tool
#   scenario      lab_reset lab_fail lab_mode app_up require_app start_app stop_app restore_default_runtime wait_ready

if [ -n "${ORDERTOWN_LIB_LOADED:-}" ]; then
  return 0
fi
ORDERTOWN_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Everything created from here on (.run/, logs, result files) is readable by this user only. The umask also applies to the sourcing
# script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

# The application names. Scenarios and scripts use exactly these three.
APPS="modular baseline fulfilment"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""

# ------------------------------------------------------------------------------------------------ basics

# log <text...>: one line "[ordertown] text" on standard error (progress and hints; standard output stays clean for results).
log() { printf '[ordertown] %s\n' "$*" >&2; }

# die <text...>: prints "[ordertown] ERROR: text" on standard error and exits the running script (or subshell) with status 1.
die() { printf '[ordertown] ERROR: %s\n' "$*" >&2; exit 1; }

# note <text...>: one "NOTE  text" line on standard output (scenario narration, not an assertion).
note() { printf 'NOTE  %s\n' "$*"; }

# need_cmd <command>: dies (status 1) unless the command exists on PATH. For scripts; scenarios use require_cmd (status 2).
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# require_cmd <command>: exit 2 (precondition missing) with one explanatory line unless the command exists on PATH. In a scenario
# call it directly (never inside $(...), where exit would only end the subshell).
require_cmd() {
  if ! command -v "$1" >/dev/null 2>&1; then
    echo "precondition failed: required command not found on PATH: $1" >&2
    exit 2
  fi
  return 0
}

# is_int <text>: strict signed integer, only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# is_uint <text>: strict unsigned integer, at most 18 characters.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# is_port <text>: TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# is_num <text>: plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

# read_first_line <file>: prints the first line of the file; prints nothing when the file is missing.
read_first_line() { if [ -f "$1" ]; then sed -n '1p' "$1"; fi; }

# usage_of <script>: prints the header comment of a script (everything between the shebang and the first 'set -euo pipefail' line)
# without the leading '# '.
usage_of() {
  awk 'NR > 1 && /^set -euo pipefail/ { exit } NR > 1 { sub(/^# ?/, ""); print }' "$1"
}

# need_val <option> [value...]: the option needs a value that does not look like another option. Call it as: need_val "$@"
need_val() {
  [ "$#" -ge 2 ] && [ "${2#--}" = "$2" ] || die "$1 needs a value"
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and NEVER sourced, so it
# cannot execute code. A value must consist of letters, digits, dot, underscore or dash. A variable that is already exported in the
# environment always wins over the file. There is no secret in this week and none is ever read from it.
ENV_KEYS="OT_HEAP"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable). Runs at load time.
load_env_file() {
  local file="$PROJECT_DIR/.env" line key value current
  [ -f "$file" ] || return 0
  while IFS= read -r line || [ -n "$line" ]; do
    case "$line" in
      ''|'#'*) continue ;;
    esac
    case "$line" in
      *=*) ;;
      *) continue ;;
    esac
    key="${line%%=*}"
    value="${line#*=}"
    key="$(printf '%s' "$key" | tr -d ' \t')"
    case " $ENV_KEYS " in
      *" $key "*) ;;
      *) continue ;;
    esac
    value="${value%\"}"
    value="${value#\"}"
    case "$value" in
      ''|*[!A-Za-z0-9._-]*)
        log "ignoring .env value for $key (empty or unsupported characters)"
        continue
        ;;
    esac
    current="${!key:-}"
    if [ -z "$current" ]; then
      export "$key=$value"
      ENV_FROM_FILE="$ENV_FROM_FILE $key"
    fi
  done < "$file"
  return 0
}
load_env_file

# require_java21: dies unless the 'java' on PATH is Java 21. Never reads or changes JAVA_HOME.
require_java21() {
  need_cmd java
  local out first major
  out="$(java -version 2>&1 || true)"
  # first line that carries the version (an ambient JAVA_TOOL_OPTIONS makes java print a "Picked up ..." line before it)
  first="$(printf '%s\n' "$out" | grep -m 1 ' version "' || true)"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ -z "$major" ]; then
    die "could not parse 'java -version' output: $first"
  fi
  if [ "$major" != "21" ]; then
    die "Java 21 is required but found major version $major ($first). Select a Java 21 JDK on PATH and retry."
  fi
}

# ---------------------------------------------------------------------------------------------------- apps

# is_app <name>: true for modular, baseline or fulfilment.
is_app() {
  case "${1:-}" in
    modular|baseline|fulfilment) return 0 ;;
  esac
  return 1
}

# port_of <app>: prints 20701 (modular), 20702 (baseline) or 20703 (fulfilment); dies for an unknown name.
port_of() {
  case "${1:-}" in
    modular) printf '20701' ;;
    baseline) printf '20702' ;;
    fulfilment) printf '20703' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# url_of <app>: prints http://127.0.0.1:<port>
url_of() { printf 'http://127.0.0.1:%s' "$(port_of "${1:-}")"; }

# app_dir_of <app>: the Maven project directory relative to the project root (the fulfilment app lives in apps/fulfilment-service).
app_dir_of() {
  case "${1:-}" in
    modular) printf 'apps/modular' ;;
    baseline) printf 'apps/baseline' ;;
    fulfilment) printf 'apps/fulfilment-service' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# jar_name_of <app>: the file name of the repackaged jar (ordertown-modular.jar, ordertown-baseline.jar, fulfilment-service.jar).
# It is also the pattern that identifies our own process in a command line.
jar_name_of() {
  case "${1:-}" in
    modular) printf 'ordertown-modular.jar' ;;
    baseline) printf 'ordertown-baseline.jar' ;;
    fulfilment) printf 'fulfilment-service.jar' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# jar_rel <app>: the repackaged jar, relative to the project root (apps/<dir>/target/<jar>).
jar_rel() { printf '%s/target/%s' "$(app_dir_of "$1")" "$(jar_name_of "$1")"; }

# apps_of <selector>: prints the apps a script argument selects: 'all' (or empty) means every app, a name means that one; dies otherwise.
apps_of() {
  case "${1:-all}" in
    all|'') printf '%s' "$APPS" ;;
    modular|baseline|fulfilment) printf '%s' "$1" ;;
    *) die "unknown app '$1' (expected one of: $APPS all)" ;;
  esac
}

# --------------------------------------------------------------------------------------------- processes

# _cmd_matches <command line> <pattern...>: true when the command line contains one of the patterns.
_cmd_matches() {
  local cmd="$1" pat
  shift
  for pat in "$@"; do
    case "$cmd" in
      *"$pat"*) return 0 ;;
    esac
  done
  return 1
}

# live_pid <pidfile> <pattern...>: prints the pid and returns 0 when the pid file names a live process whose command line contains one
# of the patterns (guards against a pid reused by an unrelated process after a reboot); returns 1 otherwise.
live_pid() {
  local f="$1" pid cmd
  shift
  [ -f "$f" ] || return 1
  pid="$(sed -n '1p' "$f")"
  is_uint "$pid" || return 1
  kill -0 "$pid" 2>/dev/null || return 1
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  _cmd_matches "$cmd" "$@" || return 1
  printf '%s' "$pid"
}

# app_pid <app>: pid of the running application (java -jar <jar>), or return 1.
app_pid() { live_pid "$RUN_DIR/$1.pid" "$(jar_name_of "$1")"; }

# running_apps: prints the apps that have a pid file (started by start.sh), space separated.
running_apps() {
  local a out=""
  for a in $APPS; do
    if [ -f "$RUN_DIR/$a.pid" ]; then out="$out $a"; fi
  done
  printf '%s' "${out# }"
}

# port_in_use <port>: true when something accepts TCP connections on 127.0.0.1:<port> (bash /dev/tcp, no extra tools).
port_in_use() {
  ( exec 3<>"/dev/tcp/127.0.0.1/$1" ) 2>/dev/null
}

# port_owner_hint <port>: prints (stderr) which process listens on the port when lsof exists. Never kills anything.
port_owner_hint() {
  if command -v lsof >/dev/null 2>&1; then
    lsof -nP -iTCP:"$1" -sTCP:LISTEN 2>/dev/null | sed -n '1,3p' >&2 || true
  fi
  return 0
}

# _scrub_environment: for use INSIDE a subshell right before 'exec java': unsets every exported variable except PATH, HOME, LANG and
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, ORDERTOWN_*, FULFILMENT_*, OT_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other
# ambient setting. This is 'env -i' without putting anything on a command line.
_scrub_environment() {
  local v
  for v in $(compgen -A export || true); do
    case " PATH HOME LANG TMPDIR " in
      *" $v "*) continue ;;
    esac
    unset "$v" 2>/dev/null || true
  done
  return 0
}

# descendants_of <pid>: prints the pids of every descendant of <pid> (children, grandchildren, ...), one per line, found with
# 'ps -A -o pid= -o ppid=' only (no pkill, no killall). At most 8 generations.
descendants_of() {
  local table frontier next p kids depth=0
  table="$(ps -A -o pid= -o ppid= 2>/dev/null || true)"
  frontier="$1"
  while [ -n "$frontier" ] && [ "$depth" -lt 8 ]; do
    next=""
    for p in $frontier; do
      kids="$(awk -v p="$p" '$2 == p { print $1 }' <<<"$table")"
      if [ -n "$kids" ]; then
        printf '%s\n' "$kids"
        next="$next $(printf '%s' "$kids" | tr '\n' ' ')"
      fi
    done
    frontier="$next"
    depth=$((depth + 1))
  done
}

# _signal_tree <SIGNAL> <pid>: sends the signal (TERM, KILL, ...) to <pid> and to all of its descendants, nothing else.
_signal_tree() {
  local sig="$1" root="${2:-}" p
  is_uint "$root" || return 0
  for p in $root $(descendants_of "$root"); do
    kill "-$sig" "$p" 2>/dev/null || true
  done
  return 0
}

# kill_tree <pid>: SIGTERM to <pid> and to all of its descendants (a background 'bash scripts/x.sh' has java and tee below it).
kill_tree() { _signal_tree TERM "${1:-}"; }

# kill_background_jobs [extra pids...]: kill_tree for every background job of THIS shell and for each extra pid given. Tolerates empty
# or already finished pids. Scenarios call it from the cleanup trap inside their { ... } group.
kill_background_jobs() {
  local p list
  list="$(jobs -p 2>/dev/null || true)"
  for p in $list "$@"; do
    case "$p" in
      ''|*[!0-9]*) continue ;;
    esac
    kill_tree "$p"
  done
  return 0
}

# stop_process <label> <pidfile> <wait seconds> <pattern...>: idempotent stop of the process named by the pid file. SIGTERM (graceful),
# a bounded wait, then SIGKILL of that pid tree only. Refuses to signal a pid whose command line does not contain one of the patterns.
# Removes the pid file. Always returns 0.
stop_process() {
  local label="$1" pf="$2" wait_s="$3" pid cmd i=0 limit
  shift 3
  if [ ! -f "$pf" ]; then
    log "$label: not running (no pid file)"
    return 0
  fi
  pid="$(sed -n '1p' "$pf")"
  if ! is_uint "$pid"; then
    rm -f "$pf"
    log "$label: removed an invalid pid file"
    return 0
  fi
  if ! kill -0 "$pid" 2>/dev/null; then
    rm -f "$pf"
    log "$label: not running (stale pid file removed)"
    return 0
  fi
  cmd="$(ps -p "$pid" -o command= 2>/dev/null || true)"
  if ! _cmd_matches "$cmd" "$@"; then
    rm -f "$pf"
    log "$label: pid $pid is not the expected process; refusing to signal it, pid file removed"
    return 0
  fi
  log "$label: stopping pid $pid (SIGTERM)"
  kill -TERM "$pid" 2>/dev/null || true
  limit=$((wait_s * 2))
  while [ "$i" -lt "$limit" ]; do
    kill -0 "$pid" 2>/dev/null || break
    i=$((i + 1))
    sleep 0.5
  done
  if kill -0 "$pid" 2>/dev/null; then
    log "$label: still running after $wait_s s: SIGKILL of its process tree"
    _signal_tree KILL "$pid"
    i=0
    while [ "$i" -lt 10 ] && kill -0 "$pid" 2>/dev/null; do
      i=$((i + 1))
      sleep 0.5
    done
  fi
  rm -f "$pf"
  log "$label: stopped"
  return 0
}

# ------------------------------------------------------------------------------------------------ HTTP

# http_status <url> [max seconds]: prints the HTTP status code, or 000 when the connection fails.
http_status() {
  curl -sS -g -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# _http_parse <raw>: raw is "<body>\n<code> <time_total>" as produced by curl -w '\n%{http_code} %{time_total}'.
# Sets HTTP_CODE, HTTP_BODY, HTTP_TIME (seconds, as curl prints it) and HTTP_TIME_MS (integer milliseconds).
_http_parse() {
  local raw="$1" last
  if [ -z "$raw" ]; then
    HTTP_CODE="000"; HTTP_BODY=""; HTTP_TIME="0"; HTTP_TIME_MS="0"
    return 0
  fi
  last="${raw##*$'\n'}"
  HTTP_CODE="${last%% *}"
  HTTP_TIME="${last#* }"
  if [ "$last" = "$raw" ]; then HTTP_BODY=""; else HTTP_BODY="${raw%$'\n'*}"; fi
  if is_num "$HTTP_TIME"; then
    HTTP_TIME_MS="$(awk -v t="$HTTP_TIME" 'BEGIN { printf "%d", t * 1000 + 0.5 }')"
  else
    HTTP_TIME_MS="0"
  fi
  return 0
}

# http_call <METHOD> <URL> [extra curl args...]: sets HTTP_CODE (000 on connection failure), HTTP_BODY, HTTP_TIME, HTTP_TIME_MS,
# HTTP_HEADERS (the response header block, CR removed) and HTTP_CURL_EXIT (curl's exit status, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one. URL globbing is off (-g).
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/ordertown-hdr.XXXXXX")" || die "could not create a temporary file"
  if [ "$method" = "HEAD" ]; then
    # -I would print the headers on standard output: discard them there (-D keeps them in the header file).
    raw="$(curl -sS -g --max-time 30 -I -o /dev/null -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  else
    raw="$(curl -sS -g --max-time 30 -X "$method" -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  fi
  HTTP_HEADERS="$(tr -d '\r' < "$hdr" 2>/dev/null || true)"
  rm -f "$hdr"
  HTTP_CURL_EXIT="$rc"
  _http_parse "$raw"
  return 0
}

# http_header <NAME>: prints the value of a header of the last http_call (case-insensitive, last occurrence), empty when absent.
http_header() {
  awk -v n="$(printf '%s' "$1" | tr 'A-Z' 'a-z')" '
    { k = $0; sub(/:.*/, "", k); if (tolower(k) == n) { v = $0; sub(/^[^:]*:[ \t]*/, "", v); last = v } }
    END { print last }' <<<"$HTTP_HEADERS"
}

# _has_header <header name> <args...>: true when one of the curl arguments is a header line with that name (then api does not add its
# own, so a scenario can send another media type or another lab header value: curl would otherwise send both headers).
_has_header() {
  local name a lname
  name="$(printf '%s' "$1" | tr 'A-Z' 'a-z')"
  shift
  for a in "$@"; do
    lname="$(printf '%s' "$a" | tr 'A-Z' 'a-z')"
    case "$lname" in
      "$name":*) return 0 ;;
    esac
  done
  return 1
}

# _json_escape <text>: backslash and double quote escaped, for a value that goes into a JSON string built by a helper.
_json_escape() {
  printf '%s' "$1" | sed -e 's/\\/\\\\/g' -e 's/"/\\"/g'
}

# api <APP> <METHOD> <PATH> [BODY] [extra curl args...]: one request to url_of APP + PATH. PATH starts with '/' and is relative to
# the host root (callers pass /api/v1/products, /lab/info, /actuator/health). BODY empty or absent = no body; otherwise it is sent
# with --data-raw and 'Content-Type: application/json' (unless an extra '-H Content-Type: ...' is given, which wins). A POST to a
# /lab/ path also carries 'X-OrderTown-Lab: 1' (unless an extra '-H X-OrderTown-Lab: ...' is given, or API_OMIT_LAB_HEADER=true is set
# for that call, so a scenario can prove lab_header_required: API_OMIT_LAB_HEADER=true api modular POST /lab/reset). A scenario that
# needs a hostile Host header passes  -H 'Host: evil.example:20701'. To pass extra curl args without a body give BODY as ''.
# Sets HTTP_CODE (000 when no connection), HTTP_BODY, HTTP_HEADERS (see http_call). Returns 0.
api() {
  local a="${1:-}" method="${2:-}" path="${3:-}" body="${4:-}" url
  local -a args
  [ "$#" -ge 3 ] || die "api: usage: api APP METHOD PATH [BODY] [curl args...]"
  # validated here, not only inside port_of: a die inside $(url_of ...) would end the subshell and leave a wrong URL behind
  is_app "$a" || die "api: unknown app '$a' (expected one of: $APPS)"
  case "$path" in
    /*) ;;
    *) die "api: PATH must start with '/', got '$path'" ;;
  esac
  url="$(url_of "$a")$path"
  if [ "$#" -ge 4 ]; then shift 4; else shift "$#"; fi
  args=()
  if [ -n "$body" ]; then
    if ! _has_header "content-type" "$@"; then args+=(-H 'Content-Type: application/json'); fi
    args+=(--data-raw "$body")
  fi
  if [ "$method" = "POST" ] && [ "${path#/lab/}" != "$path" ] && [ "${API_OMIT_LAB_HEADER:-}" != "true" ]; then
    if ! _has_header "x-ordertown-lab" "$@"; then args+=(-H 'X-OrderTown-Lab: 1'); fi
  fi
  http_call "$method" "$url" ${args[@]+"${args[@]}"} "$@"
  return 0
}

# place_order <APP> <CUSTOMER> <LINES_JSON>: POST /api/v1/orders with the body {"customerId":"CUSTOMER","lines":LINES_JSON}. CUSTOMER
# is plain text (quoted and escaped here); LINES_JSON is a raw JSON array text, for example '[{"productId":"P1","quantity":2}]'.
# Sets HTTP_CODE, HTTP_BODY, HTTP_HEADERS.
place_order() {
  local a="${1:-}" customer="${2:-}" lines="${3:-}"
  [ "$#" -eq 3 ] || die "place_order: usage: place_order APP CUSTOMER LINES_JSON"
  api "$a" POST /api/v1/orders "$(printf '{"customerId":"%s","lines":%s}' "$(_json_escape "$customer")" "$lines")"
  return 0
}

# std_order <APP>: the standard order of the story: place_order APP C-100 '[{"productId":"P1","quantity":2}]'
std_order() {
  place_order "${1:-}" "C-100" '[{"productId":"P1","quantity":2}]'
}

# ------------------------------------------------------------------------------------------ extraction

# json_num <json> <field>: the first integer value of "field":<number>, empty when absent.
json_num() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (match(s, /^-?[0-9]+/)) { print substr(s, 1, RLENGTH); exit }
    }
  }' <<<"$1"
}

# json_val <json> <field>: the first value of "field": - a quoted string without its quotes, or a bare token such as
# true, false, null or a number. Empty when the field is absent. Does not understand escapes or nested objects.
json_val() {
  awk -v k="\"$2\":" '{
    i = index($0, k)
    if (i > 0) {
      s = substr($0, i + length(k))
      sub(/^[ \t]+/, "", s)
      if (substr(s, 1, 1) == "\"") {
        s = substr(s, 2)
        j = index(s, "\"")
        print substr(s, 1, j - 1)
        exit
      }
      j = match(s, /[,}\]]/)
      if (j > 0) s = substr(s, 1, j - 1)
      print s
      exit
    }
  }' <<<"$1"
}

# kv <text> <key>: the value of the first "key=value" token (space or newline separated), empty when absent.
kv() {
  awk -v k="$2" '{
    n = length(k) + 1
    for (i = 1; i <= NF; i++) {
      if (substr($i, 1, n) == k "=") { print substr($i, n + 1); exit }
    }
  }' <<<"$1"
}

# kv_or_zero <text> <key>: like kv, but prints 0 when the key is absent.
kv_or_zero() {
  local v
  v="$(kv "$1" "$2")"
  if [ -z "$v" ]; then v="0"; fi
  printf '%s' "$v"
}

# ------------------------------------------------------------------------------------------- assertions
# Every helper returns 0 so 'set -e' never aborts a scenario half way; failures are counted and reported at the end.
# An empty ACTUAL value is always a failure: it means the extraction (a key name, a JSON field) did not work, and an
# assertion must never pass just because both sides are empty.

# pass <description>: counts and prints a PASS line.
pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }

# fail <description>: counts and prints a FAIL line.
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

# assert_eq <description> <expected> <actual>: strings equal; an empty actual value fails.
assert_eq() {
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

# assert_ne <description> <unwanted> <actual>: strings differ; an empty actual value fails.
assert_ne() {
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

# assert_ge <description> <minimum> <actual>: integers, actual >= minimum.
assert_ge() {
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

# assert_le <description> <maximum> <actual>: integers, actual <= maximum.
assert_le() {
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

# assert_contains <description> <text> <extended-regex>: the (non-empty) text matches the pattern.
assert_contains() {
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

# assert_not_contains <description> <text> <extended-regex>: the text is non-empty and does NOT match the pattern.
assert_not_contains() {
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

# assert_status <description> <expected-status> <url>: a GET of the URL answers the status.
assert_status() {
  local actual
  actual="$(http_status "$3" 15)"
  assert_eq "$1" "$2" "$actual"
}

# finish_assertions: prints  scenario_result=PASS|FAIL assertions=N failed=M  and returns 0 only for PASS.
finish_assertions() {
  local total=$((PASS_COUNT + FAIL_COUNT)) verdict="FAIL"
  if [ "$FAIL_COUNT" -eq 0 ] && [ "$total" -gt 0 ]; then verdict="PASS"; fi
  printf '\nscenario_result=%s assertions=%s failed=%s\n' "$verdict" "$total" "$FAIL_COUNT"
  [ "$verdict" = "PASS" ]
}

# skip_scenario <reason>: prints the reason and scenario_result=SKIPPED assertions=0 failed=0, then exits the scenario with status 0.
skip_scenario() {
  printf 'SKIPPED  %s\n' "$*"
  printf '\nscenario_result=SKIPPED assertions=0 failed=0\n'
  exit 0
}

# --------------------------------------------------------------------------------------------- results

# result_file <name>: prints the path of a new timestamped result file under .run/results (for example S07-01 gives
# .run/results/S07-01-20260101-120000.txt). The name may contain letters, digits, underscore and dash only.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# sources_newer_than <artefact> <app>: true when the artefact is missing, or any runtime source (src/main) or the pom.xml of the app is
# newer. Tests (src/test) and the shared contract sources are deliberately NOT compared: they do not end up in the jar (counting
# them made Maven run again on every call in an earlier week).
sources_newer_than() {
  local art="$1" a="$2" dir n
  dir="$PROJECT_DIR/$(app_dir_of "$a")"
  [ -e "$art" ] || return 0
  if [ -d "$dir/src/main" ]; then
    n="$(find "$dir/src/main" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  fi
  if [ -f "$dir/pom.xml" ] && [ "$dir/pom.xml" -nt "$art" ]; then return 0; fi
  return 1
}

# ensure_built [app|all]: runs scripts/build.sh for each selected app (default all) whose jar is missing, or whose pom.xml or a main
# source file is newer than it. Call it once BEFORE a timed window: Maven must never run inside a measurement. The build output goes
# to standard error so that callers can capture the standard output of a tool.
ensure_built() {
  local as a art rebuild
  as="$(apps_of "${1:-all}")"
  for a in $as; do
    art="$PROJECT_DIR/$(jar_rel "$a")"
    rebuild="false"
    if [ ! -e "$art" ] || sources_newer_than "$art" "$a"; then rebuild="true"; fi
    if [ "$rebuild" = "true" ]; then
      log "$a: the jar is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
      bash "$PROJECT_DIR/scripts/build.sh" "$a" 1>&2 || die "build of $a failed; see the Maven output above"
    fi
    [ -e "$art" ] || die "build did not produce $(jar_rel "$a")"
  done
  return 0
}

# run_tool <ARGS...>: runs the Coupling tool from the project root:  java tools/Coupling.java ARGS  (JDK only, single-file source
# program, no build step; the same as: bash scripts/tool.sh ARGS). Standard output is the tool's output; the exit status is the
# tool's (0 ran, 1 unreadable source, 2 usage error).
run_tool() {
  require_java21
  [ -f "$PROJECT_DIR/tools/Coupling.java" ] || die "tools/Coupling.java not found"
  ( cd "$PROJECT_DIR" && exec java tools/Coupling.java "$@" )
}

# ------------------------------------------------------------------------------ OrderTown scenario helpers

# lab_reset <APP>: POST /lab/reset (with the lab header). Dies unless the answer is 200 (is the app running with --lab?).
lab_reset() {
  api "$1" POST /lab/reset
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# lab_fail <APP> <LISTENER>: POST /lab/fail?listener=LISTENER with LISTENER one of billing, fulfilment, inventory, ordering, none.
# Dies unless the answer is 200 (the baseline answers 400 for inventory and ordering: use api directly to see that answer).
lab_fail() {
  case "${2:-}" in
    billing|fulfilment|inventory|ordering|none) ;;
    *) die "lab_fail: LISTENER must be billing, fulfilment, inventory, ordering or none, got '${2:-}'" ;;
  esac
  api "$1" POST "/lab/fail?listener=$2"
  if [ "$HTTP_CODE" != "200" ]; then die "lab fail of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# lab_mode <MODE>: POST /lab/mode?name=MODE against the fulfilment service (NORMAL, FAIL, SLOW or EVOLVED). Dies unless 200.
lab_mode() {
  case "${1:-}" in
    NORMAL|FAIL|SLOW|EVOLVED) ;;
    *) die "lab_mode: MODE must be NORMAL, FAIL, SLOW or EVOLVED, got '${1:-}'" ;;
  esac
  api fulfilment POST "/lab/mode?name=$1"
  if [ "$HTTP_CODE" != "200" ]; then die "lab mode of fulfilment failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# app_up <APP>: returns 0 when GET /actuator/health answers 200.
app_up() {
  is_app "${1:-}" || die "app_up: unknown app '${1:-}' (expected one of: $APPS)"
  [ "$(http_status "$(url_of "$1")/actuator/health" 3)" = "200" ]
}

# require_app <APP>: exit 2 (precondition missing) with a hint unless the app answers health and was started with --lab. Call it
# directly in a scenario, not inside $(...).
require_app() {
  local a="${1:-}" lab
  is_app "$a" || die "require_app: unknown app '$a'"
  lab="$(read_first_line "$RUN_DIR/$a.lab")"
  if ! app_up "$a" || { [ -n "$lab" ] && [ "$lab" != "true" ]; }; then
    echo "precondition failed: app $a is not running with the lab endpoints. Start it with: bash scripts/start.sh --app $a --lab" >&2
    exit 2
  fi
  return 0
}

# start_app <APP> [extra start.sh options]: stops a running instance of APP (a scenario needs the configuration it asks for), then
# runs  bash scripts/start.sh --app APP --lab [options]  (for example --fulfilment-mode remote, --fulfilment-url URL, --heap 256m).
# start.sh prints its 'started app=...' line on standard output. Returns start.sh's status (non-zero when the start failed or was
# refused), so 'if start_app ...' works.
start_app() {
  local a="${1:-}" rc=0
  is_app "$a" || die "start_app: unknown app '$a'"
  shift
  stop_app "$a"
  bash "$PROJECT_DIR/scripts/start.sh" --app "$a" --lab "$@" || rc=$?
  if [ "$rc" -ne 0 ]; then log "start.sh failed (app=$a, exit $rc)"; fi
  return "$rc"
}

# stop_app <APP>: bash scripts/stop.sh APP (idempotent; nothing running is not an error).
stop_app() {
  is_app "${1:-}" || die "stop_app: unknown app '${1:-}'"
  bash "$PROJECT_DIR/scripts/stop.sh" "$1" >/dev/null 2>&1 || true
  return 0
}

# restore_default_runtime: the documented final state of a scenario that started apps: nothing is left running
# (bash scripts/stop.sh all). Scenarios call it from their EXIT trap.
restore_default_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
  return 0
}

# wait_ready [APP] [SECONDS]: bounded wait (default 60) until GET /actuator/health answers UP, for the named app or, without one, for
# every app that has a pid file. The arguments may come in any order (a known app name, an unsigned integer). Returns 1 at once for an
# app whose JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec), so a live recorded pid is
# accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit=60 sel="" arg as a start deadline body rec
  for arg in "$@"; do
    if is_app "$arg"; then sel="$arg"
    elif is_uint "$arg"; then limit="$arg"
    else die "wait_ready: unexpected argument '$arg'"
    fi
  done
  if [ -n "$sel" ]; then as="$sel"; else as="$(running_apps)"; fi
  [ -n "$as" ] || return 1
  for a in $as; do
    start="$(date +%s)"
    deadline=$((start + limit))
    while :; do
      [ "$(date +%s)" -lt "$deadline" ] || return 1
      if ! app_pid "$a" >/dev/null 2>&1; then
        rec="$(read_first_line "$RUN_DIR/$a.pid")"
        if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
      fi
      body="$(curl -sS --max-time 2 "$(url_of "$a")/actuator/health" 2>/dev/null || true)"
      if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then break; fi
      sleep 0.5
    done
  done
  return 0
}
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - resets the lab state of running apps: POST /lab/reset with the header X-OrderTown-Lab: 1. Needs the app started with --lab.
#
# Usage (from week-07):  bash scripts/reset.sh [modular|baseline|fulfilment|all]      (default: all)
# What a lab reset does inside the app (brief section 3): modular and baseline restore the fixture (P1 stock 5, P2 stock 1), delete
# all orders, invoices, shipments, the event log, the processed-event and cancelled-order sets, restart every sequence and clear the
# failing listener; the fulfilment service clears its shipments, its sequence and sets the mode NORMAL. Nothing else is touched (no
# file, no other app).
# Output, one line per selected app:
#   app=<n> reset=ok | reset=skipped (not running) | reset=failed http=<code>
# Exit status: 0 every app that was reset answered 200 (for 'all', apps that are not running are skipped; at least one must have been
# reset); 1 a reset failed (for example 404: the app runs without --lab); 2 a NAMED app is not running, or for 'all' none is.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (modular|baseline|fulfilment|all)"

DONE=0
FAILED=0
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  if ! app_up "$a"; then
    echo "app=$a reset=skipped (not running)"
    continue
  fi
  api "$a" POST /lab/reset
  if [ "$HTTP_CODE" = "200" ]; then
    echo "app=$a reset=ok"
    DONE=$((DONE + 1))
  else
    echo "app=$a reset=failed http=$HTTP_CODE"
    FAILED=$((FAILED + 1))
  fi
done

if [ "$FAILED" -gt 0 ]; then
  echo "a reset failed: the app must run with --lab (bash scripts/start.sh --app <name> --lab)" >&2
  exit 1
fi
if [ "$DONE" -eq 0 ]; then
  echo "nothing was reset: no selected app is running (bash scripts/start.sh --app <name> --lab)" >&2
  exit 2
fi
exit 0
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 07 scenario, lists them, or runs all twelve in sequence.
#
# Usage (from week-07):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S07-07       run a single scenario (ids S07-01 .. S07-12): bash scenarios/S07-07.sh
#   bash scripts/run-scenario.sh all          run S07-01 .. S07-12 in order and print a table plus totals
#
# A single run uses what is ALREADY running. A scenario whose precondition is missing (an app that is not running, no mvn) prints one
# explanatory line and exits 2, with nothing asserted; start what it names first, for example
#   bash scripts/start.sh --app modular --lab
# Scenarios that need another configuration start and stop apps themselves and leave nothing running when they finish.
# 'all' NEVER builds or starts anything on its own account: only what each scenario starts itself. It gives every scenario a clean
# slate by stopping all apps before each scenario and after the last one (stopping is not starting). It keeps going after a failure.
# The table reads the last line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all'
# because nothing was proven; a missing scenario script counts as FAIL too, so the total is always 12). A SKIPPED scenario is listed
# as SKIPPED, never as PASS, and does not make 'all' fail. 'all' prints one row per scenario of the form
#   S07-NN  scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M  <title>
# and then  passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B  and exits 1 when any scenario failed, else 0.
# A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
# Output of every run is kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
# Exit status of a single run: the scenario's (0, 1, 2); 1 for an invalid id.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"
IDS="S07-01 S07-02 S07-03 S07-04 S07-05 S07-06 S07-07 S07-08 S07-09 S07-10 S07-11 S07-12"

# title_of <file>: the text after '# Title' in the scenario header (same header layout as the earlier weeks); empty for a missing file.
title_of() {
  if [ -f "$1" ]; then
    awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
  fi
}

# list_scenarios: one line per existing scenario script: id, two spaces, title.
list_scenarios() {
  local id found=0
  for id in $IDS; do
    [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || continue
    found=1
    printf '%s  %s\n' "$id" "$(title_of "$PROJECT_DIR/scenarios/$id.sh")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S07-01.sh .. S07-12.sh)" >&2; fi
  return 0
}

# result_word <capture file>: PASS, FAIL or SKIPPED from the last scenario_result= line, empty when there is none.
result_word() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  line="${line#scenario_result=}"
  printf '%s' "${line%% *}"
}

# result_counts <capture file>: 'assertions=N failed=M' from the last scenario_result= line.
result_counts() {
  local line
  line="$(grep '^scenario_result=' "$1" 2>/dev/null | tail -n 1 || true)"
  case "$line" in
    *" "*) line="${line#scenario_result=* }" ;;
    *) line="" ;;
  esac
  printf '%s' "$line"
}

LAST_CAPTURE=""

# run_one <id>: runs the scenario script and tees its output to .run/results/last-<id>.txt (LAST_CAPTURE). Returns the scenario's status.
run_one() {
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S07-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S07-01 .. S07-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Start what it names (an app: bash scripts/start.sh --app <name> --lab)."
    } >&2
  fi
  return "$status"
}

case "$ARG" in
  -h|--help) usage_of "$0" ;;
  list) list_scenarios ;;
  all)
    SUMMARY=""
    FAILED=0
    SKIPPED=0
    PASSED=0
    COUNT=0
    SUM_ASSERT=0
    SUM_FAILED_ASSERT=0
    for id in $IDS; do
      COUNT=$((COUNT + 1))
      rc=0
      word=""
      counts=""
      ran="no"
      if [ -f "$PROJECT_DIR/scenarios/$id.sh" ]; then
        # clean slate: nothing of an earlier scenario may be left running
        bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
        run_one "$id" || rc=$?
        ran="yes"
        word="$(result_word "$LAST_CAPTURE")"
        counts="$(result_counts "$LAST_CAPTURE")"
        n="$(kv_or_zero "$counts" assertions)"
        m="$(kv_or_zero "$counts" failed)"
        if is_uint "$n" && is_uint "$m"; then
          SUM_ASSERT=$((SUM_ASSERT + n))
          SUM_FAILED_ASSERT=$((SUM_FAILED_ASSERT + m))
        fi
      fi
      if [ "$ran" = "no" ]; then
        verdict="FAIL"; counts="assertions=0 failed=0 (scenario script missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "SKIPPED" ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "PASS" ]; then
        verdict="PASS"
        PASSED=$((PASSED + 1))
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL"; counts="assertions=0 failed=0 (exit 2: precondition missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="FAIL"; counts="assertions=0 failed=0 (exit 0 but no scenario_result line)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        if [ -z "$counts" ]; then counts="assertions=0 failed=0 (exit $rc, no scenario_result line)"; fi
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  scenario_result=$verdict $counts  $(title_of "$PROJECT_DIR/scenarios/$id.sh")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" all >/dev/null 2>&1 || true
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "passed=$PASSED failed=$FAILED skipped=$SKIPPED total=$COUNT assertions=$SUM_ASSERT assertion_failures=$SUM_FAILED_ASSERT"
    [ "$FAILED" -eq 0 ]
    ;;
  *)
    status=0
    run_one "$ARG" || status=$?
    exit "$status"
    ;;
esac
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts ONE OrderTown application in the background (127.0.0.1 only, cleartext HTTP). The three apps may run together.
#
# Usage (from week-07):
#   bash scripts/start.sh --app modular|baseline|fulfilment [--fulfilment-mode in-process|remote] [--fulfilment-url URL]
#                         [--lab] [--heap 256m]
#
#   --app NAME             required: modular (port 20701), baseline (20702) or fulfilment (20703, the extracted service, jar
#                          apps/fulfilment-service/target/fulfilment-service.jar)
#   --fulfilment-mode M    modular ONLY: in-process (default) or remote (the module fulfilment calls the service through HttpFulfilmentPort);
#                          passed as --ordertown.fulfilment.mode=M. Any other app or value is refused (exit 1)
#   --fulfilment-url URL   modular ONLY and only together with --fulfilment-mode remote: passed as --ordertown.fulfilment.url=URL
#                          (default of the app: http://127.0.0.1:20703). The URL is on the command line, which is fine: it holds no secret.
#                          Only the characters of a plain URL are accepted here; WHETHER the URL is acceptable (loopback only) is decided
#                          by the application itself (StartupChecks), so a non-loopback URL makes the JVM exit and this script exit 1
#   --lab                  enable the /lab/** endpoints (--ordertown.lab.enabled=true for modular and baseline,
#                          --fulfilment.lab.enabled=true for the service); without it /lab/** answers 404
#   --heap 256m            -Xmx of the JVM (default OT_HEAP from the environment or .env, else 256m)
# There is no --port: the ports are fixed.
#
# What it does, in order: validates every option (before anything is built or stopped); REFUSES (exit 1) when a live pid file of this
# app exists (stop it first: bash scripts/stop.sh NAME) or when the port is already used by a process that is not ours; builds the
# app's jar when it is missing or stale (ensure_built); starts  java -jar apps/<dir>/target/<jar>  with the settings as spring arguments
# (--server.port, --server.address=127.0.0.1, the lab flag, the fulfilment mode); records .run/NAME.pid, NAME.log, NAME.lab and
# NAME.mode (mode: in-process or remote for modular, in-process for baseline, service for fulfilment); waits at most 60 seconds for
# GET /actuator/health and prints one line:
#   started app=<n> mode=<m> lab=<true|false> url=http://127.0.0.1:<port>
# On failure it prints the last 30 log lines, stops what it started and exits 1. Exit status: 0 started, 1 any failure or refusal.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient
# SPRING_*, SERVER_*, ORDERTOWN_*, FULFILMENT_*, OT_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by
# unsetting everything else inside a subshell right before exec (the effect of 'env -i'). No secret exists in this week.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

env_src() { # ENV_VAR_NAME -> ".env (NAME)" or "environment (NAME)" (the variable is known to be set)
  case " $ENV_FROM_FILE " in
    *" $1 "*) printf '.env (%s)' "$1" ;;
    *) printf 'environment (%s)' "$1" ;;
  esac
}

# ---- 1. tunable defaults from the environment or .env (read BEFORE the scrub), then the flags
HEAP="${OT_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src OT_HEAP)"; else HEAP="256m"; fi
OPT_APP=""
OPT_MODE=""
OPT_URL=""
OPT_LAB="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --app) need_val "$@"; OPT_APP="$2"; shift 2 ;;
    --fulfilment-mode) need_val "$@"; OPT_MODE="$2"; shift 2 ;;
    --fulfilment-url) need_val "$@"; OPT_URL="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20701, 20702, 20703)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
[ -n "$OPT_APP" ] || { usage_of "$0" >&2; die "--app is required (one of: $APPS)"; }
is_app "$OPT_APP" || die "unknown app '$OPT_APP': --app must be one of: $APPS"
APP="$OPT_APP"
PORT="$(port_of "$APP")"
JAR_NAME="$(jar_name_of "$APP")"

MODE="in-process"
if [ "$APP" = "fulfilment" ]; then MODE="service"; fi
if [ -n "$OPT_MODE" ]; then
  [ "$APP" = "modular" ] || die "--fulfilment-mode is only valid for --app modular (got --app $APP)"
  case "$OPT_MODE" in
    in-process|remote) MODE="$OPT_MODE" ;;
    *) die "unknown fulfilment mode '$OPT_MODE': --fulfilment-mode must be in-process or remote" ;;
  esac
fi
if [ -n "$OPT_URL" ]; then
  [ "$APP" = "modular" ] || die "--fulfilment-url is only valid for --app modular (got --app $APP)"
  [ "$MODE" = "remote" ] || die "--fulfilment-url needs --fulfilment-mode remote"
  printf '%s' "$OPT_URL" | grep -Eq '^[A-Za-z][A-Za-z0-9+.-]*://[A-Za-z0-9._:@/%-]{1,200}$' \
    || die "--fulfilment-url must look like a plain URL (scheme://host:port, letters, digits and . _ : @ / % - only)"
fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 256m or 2g"

require_java21
need_cmd curl

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true
VLOG="$RUN_DIR/$APP.log"
VPID="$RUN_DIR/$APP.pid"

# ---- 3. refuse to start twice: a live pid file of this app, or a port used by something that is not ours (nothing is stopped here)
if LIVE="$(live_pid "$VPID" "$JAR_NAME")"; then
  die "app $APP is already running (pid $LIVE): stop it first with: bash scripts/stop.sh $APP"
fi
rm -f "$VPID"
if port_in_use "$PORT"; then
  log "ERROR: port $PORT is already in use by a process that is not ours (it has no live .run/$APP.pid). Stop that process or free the port:"
  port_owner_hint "$PORT"
  exit 1
fi

ensure_built "$APP"

# ---- 4. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in OT_ ORDERTOWN_ FULFILMENT_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      OT_HEAP) ;;   # consumed above as a tunable default, not "ignored"
      *) SCRUBBED="$SCRUBBED $_v" ;;
    esac
    unset "$_v"
  done
done
for _v in JAVA_TOOL_OPTIONS JDK_JAVA_OPTIONS _JAVA_OPTIONS; do
  if [ -n "${!_v:-}" ]; then
    SCRUBBED="$SCRUBBED $_v"
    unset "$_v"
  fi
done

# ---- 5. report: effective settings
log "effective app             = $APP"
log "effective fulfilment mode = $MODE"
if [ -n "$OPT_URL" ]; then log "effective fulfilment url  = $OPT_URL"; fi
log "effective lab endpoints   = $OPT_LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT (127.0.0.1 only, cleartext HTTP)"
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$VLOG" ]; then
    log "last 30 lines of .run/$APP.log:"
    tail -n 30 "$VLOG" >&2 || true
  fi
  bash "$PROJECT_DIR/scripts/stop.sh" "$APP" >/dev/null 2>&1 || true
  exit 1
}

# ---- 6. the JVM command (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JAR_FILE="$(jar_rel "$APP")"
JVM_OPTS=("-Xmx$HEAP")
APP_ARGS=("--server.port=$PORT" "--server.address=127.0.0.1")
case "$APP" in
  modular)
    APP_ARGS+=("--ordertown.lab.enabled=$OPT_LAB" "--ordertown.fulfilment.mode=$MODE")
    if [ -n "$OPT_URL" ]; then APP_ARGS+=("--ordertown.fulfilment.url=$OPT_URL"); fi
    ;;
  baseline)
    APP_ARGS+=("--ordertown.lab.enabled=$OPT_LAB")
    ;;
  fulfilment)
    APP_ARGS+=("--fulfilment.lab.enabled=$OPT_LAB")
    ;;
esac

: > "$VLOG"
rm -f "$VPID" "$RUN_DIR/$APP.mode" "$RUN_DIR/$APP.lab"
# If an ambient exported variable happens to have the name of one of this script's variables (APP, MODE, JAR_FILE ...), a plain
# assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java
# starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n APP PORT MODE JAR_NAME JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR LIB_DIR RUN_DIR VLOG VPID HEAP HEAP_SRC OPT_APP OPT_MODE OPT_URL OPT_LAB LIVE SCRUBBED
# The environment is assembled inside a subshell that then exec's java. $! is the pid of the subshell, which becomes the JVM a moment
# later (exec nohup java is the same process).
(
  cd "$PROJECT_DIR"
  _scrub_environment
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_FILE" "${APP_ARGS[@]}" >> "$VLOG" 2>&1 < /dev/null
) &
PID_NEW="$!"
echo "$PID_NEW" > "$VPID"

printf '%s\n' "$MODE" > "$RUN_DIR/$APP.mode"
printf '%s\n' "$OPT_LAB" > "$RUN_DIR/$APP.lab"

# ---- 7. bounded wait (60 s): GET /actuator/health answers UP
ready_now() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$PORT/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! app_pid "$APP" >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$PID_NEW" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_now; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "app $APP did not become ready within 60 seconds (or exited); mode=$MODE"
fi

log "pid $PID_NEW, log .run/$APP.log (stop with: bash scripts/stop.sh $APP)"
printf 'started app=%s mode=%s lab=%s url=http://127.0.0.1:%s\n' "$APP" "$MODE" "$OPT_LAB" "$PORT"
exit 0
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the OrderTown app(s) recorded in .run/<app>.pid. Idempotent.
#
# Usage (from week-07):  bash scripts/stop.sh [modular|baseline|fulfilment|all]      (default: all)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the
# pid file after checking that the process really is ours (the jar name ordertown-modular.jar, ordertown-baseline.jar or
# fulfilment-service.jar in the command line; guards against pid reuse). It never uses pkill or killall and never signals anything
# else. Removes .run/<app>.pid, .mode and .lab. The logs stay in place.
# Exit status: 0 always (nothing running is not an error), except 1 for an unknown app name.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (modular|baseline|fulfilment|all)"

# assigned first: a die inside $(...) in a 'for' list would be swallowed, an assignment stops the script (set -e)
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  stop_process "$a" "$RUN_DIR/$a.pid" 10 "$(jar_name_of "$a")"
  rm -f "$RUN_DIR/$a.mode" "$RUN_DIR/$a.lab"
done
exit 0
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - runs the tests of one or all OrderTown apps with Maven and prints a short summary per app and in total.
#
# Usage (from week-07):
#   bash scripts/test.sh [modular|baseline|fulfilment|all] [--tests PATTERN] [--offline] [-- <maven arguments>]
#     (no app = all)  mvn -q -f apps/<dir>/pom.xml test
#   bash scripts/test.sh modular --tests '*PlainTest'               only the plain tests of the modular app
#   bash scripts/test.sh modular --tests ModuleBoundaryTest         only the module boundary rules (-Dtest=ModuleBoundaryTest)
#   bash scripts/test.sh all --tests 'ModularContractTest,BaselineContractTest,ServiceContractTest'
#   --tests PATTERN   becomes -Dtest=PATTERN and -Dsurefire.failIfNoSpecifiedTests=false (an app may have no test that matches: it then
#                     shows tests_run=0). PATTERN may contain letters, digits and . _ * # , ! | only.
#   --offline         adds Maven's -o (use only when every dependency and plugin is already in ~/.m2; by default Maven may download).
# The Maven arguments after '--' are limited to -Dname=value properties and the flags -q -B -e -o (nothing that could point Maven at
# another pom or settings file).
#
# "Offline" in the sense of this lab: no running app, no database and no network service is needed. The Spring tests start their OWN
# server on a random port, so they do not collide with ports 20701..20703 and a running app is not touched. Every ambient setting that
# Spring would read from the process environment (SPRING_*, SERVER_*, MANAGEMENT_*, ORDERTOWN_*, FULFILMENT_*) is removed first. The
# first run needs internet access for the dependencies (UNVERIFIED, C-01, C-02, C-03). Output of every app is also saved under
# .run/results/ (it contains no secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (apps/<dir>/target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as:
#   app=NAME tests_run=N failures=N errors=N skipped=N
#   app=NAME maven_exit_status=N
#   total tests_run=N failures=N errors=N skipped=N
# Exit status: 0 every selected app's Maven run succeeded and no test failed or errored; 1 otherwise (a failing test, a compile error,
# a Maven failure); 2 usage error (unknown argument, refused Maven argument, bad pattern).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SEL=""
PATTERN=""
OFFLINE="false"
EXTRA=()
while [ $# -gt 0 ]; do
  case "$1" in
    --tests)
      if [ "$#" -lt 2 ] || [ "${2#--}" != "$2" ]; then echo "--tests needs a pattern" >&2; exit 2; fi
      PATTERN="$2"; shift 2 ;;
    --offline) OFFLINE="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    --) shift; if [ $# -gt 0 ]; then EXTRA=("$@"); fi; break ;;
    modular|baseline|fulfilment|all)
      [ -z "$SEL" ] || { usage_of "$0" >&2; echo "only one app selector is accepted" >&2; exit 2; }
      SEL="$1"; shift ;;
    *) usage_of "$0" >&2; echo "unknown argument: $1" >&2; exit 2 ;;
  esac
done
[ -n "$SEL" ] || SEL="all"

if [ -n "$PATTERN" ]; then
  printf '%s' "$PATTERN" | grep -Eq '^[A-Za-z0-9_.*#,!|]{1,200}$' || { echo "refused test pattern (letters, digits and . _ * # , ! | only): $PATTERN" >&2; exit 2; }
fi

# Maven arguments: only -Dname=value (letters, digits and . _ - * # , ! | in the value) or one of -q -B -e -o.
HAS_TEST_FILTER="false"
if [ -n "$PATTERN" ]; then HAS_TEST_FILTER="true"; fi
if [ "${#EXTRA[@]}" -gt 0 ]; then
  for arg in "${EXTRA[@]}"; do
    case "$arg" in
      -q|-B|-e|-o) ;;
      -D*)
        printf '%s' "$arg" | grep -Eq '^-D[A-Za-z][A-Za-z0-9_.-]*(=[A-Za-z0-9_.*#,!|-]*)?$' || { echo "refused Maven argument: $arg" >&2; exit 2; }
        case "$arg" in -Dtest=*|-Dtest) HAS_TEST_FILTER="true" ;; esac
        ;;
      *) echo "refused Maven argument (only -Dname=value, -q, -B, -e, -o are accepted): $arg" >&2; exit 2 ;;
    esac
  done
fi

require_java21
need_cmd mvn

# Ambient settings that would change what the tests expect.
for _prefix in SPRING_ SERVER_ MANAGEMENT_ ORDERTOWN_ FULFILMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

mkdir -p "$RUN_DIR/results"
chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
MARKER="$RUN_DIR/results/.test-marker"
touch "$MARKER"
# one second of margin for file systems with a coarse time stamp: every report of this run is written well after the marker
sleep 1

# sum_reports <reports dir>: prints "run failures errors skipped" added up over the *.txt reports newer than the marker.
sum_reports() {
  local dir="$1" reports f
  reports=""
  if [ -d "$dir" ]; then
    reports="$(find "$dir" -name '*.txt' -type f -newer "$MARKER" 2>/dev/null || true)"
  fi
  if [ -z "$reports" ]; then
    echo "0 0 0 0"
    return 0
  fi
  { printf '%s\n' "$reports" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done; } | awk '
    { for (i = 1; i <= NF; i++) {
        if ($i == "run:") r += $(i + 1) + 0
        if ($i == "Failures:") f += $(i + 1) + 0
        if ($i == "Errors:") e += $(i + 1) + 0
        if ($i == "Skipped:") s += $(i + 1) + 0 } }
    END { printf "%d %d %d %d\n", r, f, e, s }'
}

TOTAL_R=0; TOTAL_F=0; TOTAL_E=0; TOTAL_S=0
OVERALL=0
SELECTED="$(apps_of "$SEL")"
for a in $SELECTED; do
  dir="$(app_dir_of "$a")"
  pom="$PROJECT_DIR/$dir/pom.xml"
  [ -f "$pom" ] || die "missing $pom"
  OUT="$(result_file "test-$a")"
  MVN_ARGS=(-q -f "$pom" test)
  if [ "$OFFLINE" = "true" ]; then MVN_ARGS+=(-o); fi
  if [ -n "$PATTERN" ]; then MVN_ARGS+=("-Dtest=$PATTERN"); fi
  if [ "${#EXTRA[@]}" -gt 0 ]; then MVN_ARGS+=("${EXTRA[@]}"); fi
  if [ "$HAS_TEST_FILTER" = "true" ]; then MVN_ARGS+=("-Dsurefire.failIfNoSpecifiedTests=false"); fi
  log "$a: mvn ${MVN_ARGS[*]}"
  status=0
  ( cd "$PROJECT_DIR" && mvn "${MVN_ARGS[@]}" ) 2>&1 | tee "$OUT" || status=$?

  echo "== $a: surefire summary (reports newer than the start of this run; quiet mode prints only failures above) =="
  counts="$(sum_reports "$PROJECT_DIR/$dir/target/surefire-reports")"
  set -- $counts
  r="$1"; f="$2"; e="$3"; s="$4"
  if [ "$r" -eq 0 ] && [ "$status" -eq 0 ]; then
    echo "note: no surefire report files from this run were found for $a (no test matched?)"
  fi
  echo "app=$a tests_run=$r failures=$f errors=$e skipped=$s"
  echo "app=$a maven_exit_status=$status"
  TOTAL_R=$((TOTAL_R + r)); TOTAL_F=$((TOTAL_F + f)); TOTAL_E=$((TOTAL_E + e)); TOTAL_S=$((TOTAL_S + s))
  if [ "$status" -ne 0 ] || [ "$f" -ne 0 ] || [ "$e" -ne 0 ]; then OVERALL=1; fi
done
rm -f "$MARKER"

echo "total tests_run=$TOTAL_R failures=$TOTAL_F errors=$TOTAL_E skipped=$TOTAL_S"
exit "$OVERALL"
`````

## `scripts/tool.sh`

`````bash
#!/usr/bin/env bash
# tool.sh - runs the Coupling tool (tools/Coupling.java) with the arguments you give:
#   java tools/Coupling.java ARGS      (JDK 21 only, single-file source program: no build step)
#
# Usage (from week-07):  bash scripts/tool.sh --app NAME=PATH:STYLE [--app ...] [--format flat|table]
# Examples:
#   bash scripts/tool.sh --app modular=apps/modular:package
#   bash scripts/tool.sh --app modular=apps/modular:package --app baseline=apps/baseline:name --format table
# PATH is an app directory relative to the project root; STYLE is 'package' or 'name'. The working directory of the tool is the project
# root, so the relative paths work from anywhere. Standard output is the tool's output; the tool never writes files. For the default
# invocation use: bash scripts/compare.sh
# Exit status: the tool's (0 ran, 1 an unreadable source file, 2 usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac

run_tool "$@"
`````

