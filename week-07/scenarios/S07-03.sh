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
