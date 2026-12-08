#!/usr/bin/env bash
# Scenario ID      : S06-04
# Title            : Invalid requests are refused the same way in all four architectures
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Business impact  : Client teams write one error handler. If the layered service answers a bad idempotency key with 400 and the onion service with
#                    422, or one variant leaks a framework error page, every client needs special cases. The shared contract fixes status and
#                    error code for 34 kinds of invalid request and an error body of exactly three fields (status, error, message, in that
#                    order). This scenario sends the same table of bad requests to each variant and checks status, code, body shape, and that no
#                    money moved.
# Prerequisites    : Java 21, curl, the four jars built (bash scripts/build.sh all), a running PostgreSQL (bash scripts/db-up.sh) because the
#                    layered variant supports only jdbc; clean, hexagonal and onion run with memory. Ports 20601..20604 free. The scenario
#                    starts and stops the four variants itself. Without the database it exits with status 2.
# Working directory: week-06   (run: bash scripts/run-scenario.sh S06-04   or   bash scenarios/S06-04.sh)
# Commands         : start_variant V (x4) ; per variant: lab_reset ; the 34 requests of the table below (GET account, ledger, transfer lookups,
#                    POST /api/v1/transfers with bad key, bad JSON, bad amount, unknown account, wrong media type, unknown path, wrong method,
#                    POST /lab/failure?at=BOGUS) ; GET /api/v1/audit/summary ; GET /api/v1/accounts/ACC-A
# Configuration key to change : the error mapping (ApiExceptionHandler) and the strict JSON reading of each variant's web adapter (ADR-013).
# Assertions       : 419 fixed assertions = 4 variants x 104 + 3 parity assertions. Per variant: 34 cases x 3 (HTTP status (1), error code (1),
#                    body is exactly {"status":<code>,"error":"<code>","message":"..."} (1)) = 102, plus audit transfers 0 (1) and ACC-A still
#                    100000 (1). Parity (3): for each variant after the first, the concatenated list of (status:error) of all 34 cases equals
#                    the first variant's.
#                    The 34 cases (status error): 1 account id bad_id (400 invalid_account_id); 2 account ACC-ZZ (404 account_not_found); 3 ledger
#                    of bad_id (400 invalid_account_id); 4 ledger of ACC-ZZ (404 account_not_found); 5 transfer TRF-999999 (404
#                    transfer_not_found); 6 transfer id notanid (404 transfer_not_found); 7 key header missing (400 idempotency_key_required);
#                    8 key too short (400 invalid_idempotency_key); 9 key with spaces (400 invalid_idempotency_key); 10 key of 65 characters (400
#                    invalid_idempotency_key); 11 malformed JSON; 12 trailing tokens; 13 unknown property; 14 duplicate property; 15 amount as a
#                    string; 16 amount with a fraction; 17 amount with an exponent; 18 amount beyond the long range; 19 missing field; 20 empty
#                    body (all 400 invalid_request); 21 bad key AND bad body (400 invalid_request, the body is judged first); 22 amount 0; 23
#                    amount -5; 24 amount 100000001 (422 invalid_amount); 25 same account (422 same_account); 26 unknown sender; 27 unknown
#                    receiver; 28 account id bad_id (404 account_not_found); 29 amount 100001 above the balance (422 insufficient_funds);
#                    30 text/plain (415 unsupported_media_type); 31 application/json with charset ISO-8859-1 (415 unsupported_media_type);
#                    32 unknown path (404 not_found); 33 DELETE /api/v1/accounts (405 method_not_allowed); 34 lab failure point BOGUS (400
#                    invalid_request).
# Predicted outcome (PREDICTED, not measured): all four variants answer every case identically; the audit still counts 0 transfers.
# Diagnostic hypotheses: a 500 or an HTML body for cases 11 to 20 means the variant relies on the framework's lenient JSON conversion instead of
#                    the strict reader; 400 instead of 404 in case 28 means the account regex is applied in the wrong place for POST; 200 in
#                    case 17 or 18 means the amount is read through a double or truncated; a body with a fourth field or another field order
#                    means the error record is not the single ApiError.
# Fix              : read POST bodies as a JsonNode tree with a strict mapper, check types from the tree, and map every framework exception to
#                    the one error body in one handler.
# Rollback         : n/a (the scenario moves no money).
# Cleanup          : the trap stops every variant this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 3 minutes (four JVM starts, 4 x 34 requests).
# Production adaptation: generate this table from the API specification and run it as a consumer-driven contract test in the pipeline.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

command -v curl >/dev/null 2>&1 || { echo "S06-04 precondition failed: curl was not found on PATH." >&2; exit 2; }
require_db
OUT="$(result_file S06-04)"
status=0
# tb <from> <to> <amount>: a well-formed transfer body.
tb() { printf '{"fromAccount":"%s","toAccount":"%s","amountMinor":%s}' "$1" "$2" "$3"; }
{
  STARTED=""
  begin_variant() {
    stop_variant "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_variant "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  }
  scenario_cleanup() {
    kill_background_jobs
    local sv
    for sv in $STARTED; do ( stop_variant "$sv" ) >/dev/null 2>&1 || true; done
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP

  # expect <label> <status> <error>: three assertions on the last HTTP result, and the (status:error) pair is appended to SIG.
  expect() {
    assert_eq "$V: $1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$V: $1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
    assert_contains "$V: $1, body is exactly status, error, message" "$HTTP_BODY" "^\{\"status\":$2,\"error\":\"$3\",\"message\":\".*\"\}\$"
    SIG="$SIG|$HTTP_CODE:$(json_val "$HTTP_BODY" error)"
  }

  echo "== S06-04 validation and error parity, all four variants =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start the four variants --"
  for V in $VARIANTS; do begin_variant "$V"; done
  set -- $VARIANTS
  FIRST_V="$1"
  FIRST_SIG=""
  LONGKEY="$(printf '%065d' 0)"

  N=0
  for V in $VARIANTS; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $V (34 invalid requests) --"
    lab_reset "$V"
    GK="$(idem_key s0604 "$N")"
    URL="$(url_of "$V")"
    SIG=""

    api "$V" GET /api/v1/accounts/bad_id
    expect "01 account id bad_id" 400 invalid_account_id
    api "$V" GET /api/v1/accounts/ACC-ZZ
    expect "02 unknown account" 404 account_not_found
    api "$V" GET /api/v1/accounts/bad_id/ledger
    expect "03 ledger of bad_id" 400 invalid_account_id
    api "$V" GET /api/v1/accounts/ACC-ZZ/ledger
    expect "04 ledger of an unknown account" 404 account_not_found
    api "$V" GET /api/v1/transfers/TRF-999999
    expect "05 unknown transfer" 404 transfer_not_found
    api "$V" GET /api/v1/transfers/notanid
    expect "06 malformed transfer id" 404 transfer_not_found
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" ""
    expect "07 Idempotency-Key header missing" 400 idempotency_key_required
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" "short"
    expect "08 key too short" 400 invalid_idempotency_key
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" "has space in it"
    expect "09 key with spaces" 400 invalid_idempotency_key
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100)" "$LONGKEY"
    expect "10 key of 65 characters" 400 invalid_idempotency_key
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A",' "$GK"
    expect "11 malformed JSON" 400 invalid_request
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100) {}" "$GK"
    expect "12 trailing tokens" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100,"extra":1}' "$GK"
    expect "13 unknown property" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100}' "$GK"
    expect "14 duplicate property" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":"100"}' "$GK"
    expect "15 amount as a string" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":100.5}' "$GK"
    expect "16 amount with a fraction" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":1e2}' "$GK"
    expect "17 amount with an exponent" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":99999999999999999999}' "$GK"
    expect "18 amount beyond the long range" 400 invalid_request
    api "$V" POST /api/v1/transfers '{"fromAccount":"ACC-A","amountMinor":100}' "$GK"
    expect "19 missing field" 400 invalid_request
    http_call POST "$URL/api/v1/transfers" -H "Idempotency-Key: $GK" -H 'Content-Type: application/json' --data-raw ''
    expect "20 empty body" 400 invalid_request
    api "$V" POST /api/v1/transfers '{bad' "short"
    expect "21 bad key and bad body (body judged first)" 400 invalid_request
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 0)" "$GK"
    expect "22 amount 0" 422 invalid_amount
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B -5)" "$GK"
    expect "23 amount -5" 422 invalid_amount
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100000001)" "$GK"
    expect "24 amount 100000001" 422 invalid_amount
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-A 100)" "$GK"
    expect "25 same account" 422 same_account
    api "$V" POST /api/v1/transfers "$(tb ACC-ZZ ACC-B 100)" "$GK"
    expect "26 unknown sender" 404 account_not_found
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-ZZ 100)" "$GK"
    expect "27 unknown receiver" 404 account_not_found
    api "$V" POST /api/v1/transfers "$(tb bad_id ACC-B 100)" "$GK"
    expect "28 account id that does not match the regex" 404 account_not_found
    api "$V" POST /api/v1/transfers "$(tb ACC-A ACC-B 100001)" "$GK"
    expect "29 amount above the balance" 422 insufficient_funds
    http_call POST "$URL/api/v1/transfers" -H "Idempotency-Key: $GK" -H 'Content-Type: text/plain' --data-raw "$(tb ACC-A ACC-B 100)"
    expect "30 text/plain" 415 unsupported_media_type
    http_call POST "$URL/api/v1/transfers" -H "Idempotency-Key: $GK" -H 'Content-Type: application/json; charset=ISO-8859-1' --data-raw "$(tb ACC-A ACC-B 100)"
    expect "31 charset other than UTF-8" 415 unsupported_media_type
    api "$V" GET /api/v1/nothing-here
    expect "32 unknown path" 404 not_found
    api "$V" DELETE /api/v1/accounts
    expect "33 wrong method" 405 method_not_allowed
    api "$V" POST "/lab/failure?at=BOGUS"
    expect "34 lab failure point BOGUS" 400 invalid_request

    api "$V" GET /api/v1/audit/summary
    AUD_BODY="$HTTP_BODY"
    A_A="$(balance "$V" ACC-A || true)"
    echo "audit: $AUD_BODY   ACC-A=${A_A:-?}"
    assert_eq "$V: no invalid request moved money (audit transfers)" "0" "$(json_val "$AUD_BODY" transfers)"
    assert_eq "$V: ACC-A is still 100000" "100000" "$A_A"
    if [ "$V" = "$FIRST_V" ]; then
      FIRST_SIG="$SIG"
    else
      assert_eq "$V: the 34 (status:error) pairs equal $FIRST_V" "$FIRST_SIG" "$SIG"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
