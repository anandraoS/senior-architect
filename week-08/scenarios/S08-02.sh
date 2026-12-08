#!/usr/bin/env bash
# Scenario ID      : S08-02
# Title            : Invalid requests are refused the same way by the event-sourced app and the CRUD baseline, and the lab guard holds on both
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Client teams write one error handler. If the event-sourced wallet answers a malformed command with 400 and the baseline with
#                    422, or one of them leaks a framework error page, every client needs special cases and a later migration silently changes
#                    the API. The shared contract fixes status and error code for every kind of invalid request, the ORDER of the checks (media
#                    type, JSON shape and patterns, points range, member existence) and an error body of exactly three fields (status, error,
#                    message, in that order). The lab endpoints can destroy the ledger, so every /lab/** request also passes the lab guard: a
#                    Host header of 127.0.0.1:PORT or localhost:PORT (else 403 forbidden_host; stops DNS rebinding) and, for POST, the custom
#                    header X-CoinLedger-Lab: 1 (else 400 lab_header_required; a custom header forces a CORS preflight that nothing answers).
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-02   or   bash scenarios/S08-02.sh)
# Commands         : start_app eventsourced ; start_app crud ; per app: lab_reset ; the 38 requests of the table below ; GET /api/v1/members ;
#                    7 refused lab requests and 3 accepted ones (Host and X-CoinLedger-Lab variations sent with http_call)
# Assertions       : 284 fixed assertions = 2 apps x 141 + 2 parity assertions. Per app (141): 38 table cases x 3 = 114 (HTTP status (1), error
#                    code (1), the raw body matches {"status":<code>,"error":"<code>","message":"..."} exactly (1)); after the table GET
#                    /api/v1/members is exactly {"members":[]} (1) (no invalid request created a stream); lab guard: 7 refused requests x 3 = 21
#                    and 5 further assertions (/lab/info through Host localhost:PORT answers 200 (1) and names the app (1); POST /lab/reset with
#                    the header and Host localhost:PORT answers 200 (1) and status reset (1); /lab/info through the plain api helper answers 200
#                    (1)). 114 + 1 + 21 + 5 = 141. Parity (2, executed once, for the second app): the list of 38 (status:error) pairs and the
#                    list of 7 guard (status:error) pairs equal the first app's.
#                    The 38 table cases (status error), M1 has no events at that moment: 01 GET wallet of M1, 02 wallet of a malformed id (bad),
#                    03 balance of M1, 04 history of M1 (all 404 member_not_found); earn bodies: 05 malformed JSON, 06 trailing tokens, 07
#                    unknown property, 08 duplicate property, 09 points as a string, 10 points with a fraction, 11 points beyond the long range,
#                    12 missing commandId, 13 missing points, 14 empty body, 15 commandId that does not match its regex, 16 commandId of 65
#                    characters, 17 reason that does not match its regex, 18 reason of 41 characters, 19 expectedVersion as a string, 20
#                    expectedVersion with a fraction, 21 a JSON array instead of an object, 22 member id X1, 23 member id M1234567, 24 a body
#                    above 16 KiB, 25 a bad commandId together with points 0 (shape before points) (all 400 invalid_request); 26 points 0, 27
#                    points 1000001, 28 points -5 (422 invalid_points); 29 redeem of points 0 for an unknown member (422 invalid_points: points
#                    before member); 30 redeem of 10 for the unknown member M9 (404 member_not_found); 31 text/plain, 32 application/json with
#                    charset ISO-8859-1 (415 unsupported_media_type); 33 unknown path, 34 unknown sub path of a member (404 not_found); 35 DELETE
#                    on .../earn, 36 GET on .../earn, 37 POST on /api/v1/members, 38 POST on .../wallet (405 method_not_allowed).
#                    The 7 refused lab requests: Host evil.example:PORT (403 forbidden_host); Host 127.0.0.1:1 (403 forbidden_host); POST
#                    /lab/reset without the header (400 lab_header_required); POST /lab/reset with X-CoinLedger-Lab: 0 (400
#                    lab_header_required); POST /lab/reset with the header but Host evil.example:PORT (403 forbidden_host); GET /lab/nothing and
#                    POST /lab/nothing with the header (404 not_found).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): both apps answer every case identically with the status and code listed; no stream exists
#                    afterwards; the guard refuses the hostile or incomplete lab requests and accepts the well-formed ones.
# Diagnostic hypotheses: a 500 or an HTML body for cases 05 to 25 means an app relies on the framework's lenient JSON conversion instead of the
#                    strict reader; 422 instead of 400 for case 25 means the points range is checked before the commandId pattern; 404 instead
#                    of 422 for case 29 means the member lookup runs before the points range; a 500 for case 33 or 35 means the framework 404
#                    or 405 is not mapped to the contract body; 200 for the Host evil.example request means the guard is missing or reads the
#                    wrong header.
# Fix              : read POST bodies as a JsonNode tree with a strict mapper, run the checks in the documented order, map every framework
#                    exception to the one error body in one handler, and run the lab guard before any lab logic.
# Rollback         : n/a (the scenario creates nothing; the final lab reset of the guard step restores an empty ledger).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 3 minutes (two JVM starts, about 2 x 50 requests).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-02 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-02 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-02)"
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

  # expect <label> <status> <error>: three assertions on the last HTTP result; the (status:error) pair is appended to SIG.
  expect() {
    assert_eq "$A: $1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$A: $1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
    assert_contains "$A: $1, body is exactly status, error, message" "$HTTP_BODY" "^\{\"status\":$2,\"error\":\"$3\",\"message\":\".*\"\}\$"
    SIG="$SIG|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
  }

  echo "== S08-02 validation and error parity, lab guard, event-sourced app and CRUD baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud
  FIRST_SIG=""
  FIRST_GSIG=""
  BIG="$(head -c 20000 /dev/zero | tr '\0' 'a')"
  E=/api/v1/members/M1/earn

  N=0
  for A in eventsourced crud; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A (38 invalid requests) --"
    lab_reset "$A"
    URL="$(url_of "$A")"
    PORT="$(port_of "$A")"
    SIG=""

    api "$A" GET /api/v1/members/M1/wallet
    expect "01 wallet of a member without events" 404 member_not_found
    api "$A" GET /api/v1/members/bad/wallet
    expect "02 wallet of a malformed member id" 404 member_not_found
    api "$A" GET /api/v1/members/M1/balance
    expect "03 balance of a member without events" 404 member_not_found
    api "$A" GET /api/v1/members/M1/history
    expect "04 history of a member without events" 404 member_not_found
    api "$A" POST "$E" '{"commandId":"c-1","points":'
    expect "05 malformed JSON" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":10} {}'
    expect "06 trailing tokens" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":10,"extra":1}'
    expect "07 unknown property" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","commandId":"c-1","points":10}'
    expect "08 duplicate property" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":"100"}'
    expect "09 points as a string" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":2.5}'
    expect "10 points with a fraction" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":99999999999999999999}'
    expect "11 points beyond the long range" 400 invalid_request
    api "$A" POST "$E" '{"points":10}'
    expect "12 missing commandId" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1"}'
    expect "13 missing points" 400 invalid_request
    http_call POST "$URL$E" -H 'Content-Type: application/json' --data-raw ''
    expect "14 empty body" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"bad id!","points":10}'
    expect "15 commandId that does not match its regex" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"12345678901234567890123456789012345678901234567890123456789012345","points":10}'
    expect "16 commandId of 65 characters" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":10,"reason":"bad;reason"}'
    expect "17 reason that does not match its regex" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":10,"reason":"12345678901234567890123456789012345678901"}'
    expect "18 reason of 41 characters" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":10,"expectedVersion":"1"}'
    expect "19 expectedVersion as a string" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":10,"expectedVersion":1.5}'
    expect "20 expectedVersion with a fraction" 400 invalid_request
    api "$A" POST "$E" '[]'
    expect "21 a JSON array instead of an object" 400 invalid_request
    api "$A" POST /api/v1/members/X1/earn '{"commandId":"c-1","points":10}'
    expect "22 member id X1" 400 invalid_request
    api "$A" POST /api/v1/members/M1234567/earn '{"commandId":"c-1","points":10}'
    expect "23 member id with seven digits" 400 invalid_request
    api "$A" POST "$E" "$(printf '{"commandId":"c-1","points":10,"reason":"%s"}' "$BIG")"
    expect "24 body above 16 KiB" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"bad id!","points":0}'
    expect "25 bad commandId together with points 0 (shape first)" 400 invalid_request
    api "$A" POST "$E" '{"commandId":"c-1","points":0}'
    expect "26 points 0" 422 invalid_points
    api "$A" POST "$E" '{"commandId":"c-1","points":1000001}'
    expect "27 points 1000001" 422 invalid_points
    api "$A" POST "$E" '{"commandId":"c-1","points":-5}'
    expect "28 points -5" 422 invalid_points
    api "$A" POST /api/v1/members/M9/redeem '{"commandId":"c-1","points":0}'
    expect "29 redeem of points 0 for an unknown member (points first)" 422 invalid_points
    api "$A" POST /api/v1/members/M9/redeem '{"commandId":"c-1","points":10}'
    expect "30 redeem for an unknown member" 404 member_not_found
    http_call POST "$URL$E" -H 'Content-Type: text/plain' --data-raw '{"commandId":"c-1","points":10}'
    expect "31 text/plain" 415 unsupported_media_type
    http_call POST "$URL$E" -H 'Content-Type: application/json; charset=ISO-8859-1' --data-raw '{"commandId":"c-1","points":10}'
    expect "32 charset other than UTF-8" 415 unsupported_media_type
    api "$A" GET /api/v1/nothing-here
    expect "33 unknown path" 404 not_found
    api "$A" GET /api/v1/members/M1/nothing-here
    expect "34 unknown sub path of a member" 404 not_found
    api "$A" DELETE "$E"
    expect "35 DELETE on earn" 405 method_not_allowed
    api "$A" GET "$E"
    expect "36 GET on earn" 405 method_not_allowed
    api "$A" POST /api/v1/members '{"commandId":"c-1","points":10}'
    expect "37 POST on /api/v1/members" 405 method_not_allowed
    api "$A" POST /api/v1/members/M1/wallet '{"commandId":"c-1","points":10}'
    expect "38 POST on wallet" 405 method_not_allowed
    TABLE_SIG="$SIG"

    api "$A" GET /api/v1/members
    M_LIST="$HTTP_BODY"
    echo "after the table: members=$M_LIST"
    assert_eq "$A: no invalid request created a stream" '{"members":[]}' "$M_LIST"

    echo
    echo "-- step 3.$N: $A lab guard --"
    SIG=""
    http_call GET "$URL/lab/info" -H "Host: evil.example:$PORT"
    expect "G1 Host evil.example" 403 forbidden_host
    http_call GET "$URL/lab/info" -H 'Host: 127.0.0.1:1'
    expect "G2 Host with the wrong port" 403 forbidden_host
    http_call POST "$URL/lab/reset"
    expect "G3 POST without X-CoinLedger-Lab" 400 lab_header_required
    http_call POST "$URL/lab/reset" -H 'X-CoinLedger-Lab: 0'
    expect "G4 POST with X-CoinLedger-Lab: 0" 400 lab_header_required
    http_call POST "$URL/lab/reset" -H 'X-CoinLedger-Lab: 1' -H "Host: evil.example:$PORT"
    expect "G5 POST with the header but Host evil.example" 403 forbidden_host
    api "$A" GET /lab/nothing
    expect "G6 unknown lab path (GET)" 404 not_found
    api "$A" POST /lab/nothing
    expect "G7 unknown lab path (POST with the header)" 404 not_found
    GUARD_SIG="$SIG"
    http_call GET "$URL/lab/info" -H "Host: localhost:$PORT"
    G_CODE="$HTTP_CODE"
    G_APP="$(json_val "$HTTP_BODY" application)"
    http_call POST "$URL/lab/reset" -H 'X-CoinLedger-Lab: 1' -H "Host: localhost:$PORT"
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
      assert_eq "$A: the 38 (status:error) pairs equal the first app's" "$FIRST_SIG" "$TABLE_SIG"
      assert_eq "$A: the 7 guard (status:error) pairs equal the first app's" "$FIRST_GSIG" "$GUARD_SIG"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
