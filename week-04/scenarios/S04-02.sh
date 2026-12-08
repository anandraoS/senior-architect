#!/usr/bin/env bash
# Scenario ID      : S04-02
# Title            : Invalid ids and payloads are rejected, on both protocols
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Anything that reaches the service from outside is hostile or broken until proven otherwise: typos in tracking numbers,
#                    truncated JSON, a body the size of a movie, a client that streams without announcing a length. The service must answer
#                    each of them with a precise status and a stable machine-readable error code, must never write anything, and must never
#                    leak a stack trace or a class name (which tell an attacker the framework and its version).
# Prerequisites    : The application is running in its default mode: bash scripts/start.sh   (lab mode is fine too). Runtime mvc-platform or
#                    mvc-virtual (the gRPC half needs tracking-mvc), Java 21 (grpc-call lab tool), curl, and the courier token file .run/courier-token
#                    that start.sh generates. Otherwise the scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-02   or   bash scenarios/S04-02.sh)
# Commands         : twelve REST requests (http_call and courier_event, token only through curl's stdin configuration), then four gRPC calls
#                    through grpc_call (GetTracking and ListHistory with bad ids and a bad cursor):
#                     1 GET  /api/v1/parcels/PP-12/tracking                         -> 400 invalid_parcel_id
#                     2 GET  /api/v1/parcels/PP-000999/tracking                     -> 404 parcel_not_found
#                     3 GET  /api/v1/parcels/PP-000050/history?limit=0              -> 400 invalid_limit
#                     4 GET  /api/v1/parcels/PP-000050/history?cursor=not-a-cursor  -> 400 invalid_cursor
#                     5 GET  /api/v1/parcels?status=LOST                            -> 400 invalid_status
#                     6 GET  /api/v1/parcels/PP-000050/eta with X-Deadline-Ms: 0    -> 400 invalid_deadline
#                     7 POST events with the body {"eventId":     (truncated JSON)  -> 400 malformed_json
#                     8 POST events with an extra property "colour"                 -> 400 invalid_request
#                     9 POST events, 16385 bytes                                    -> 413 payload_too_large
#                    10 POST events sent chunked (no Content-Length)                -> 411 length_required
#                    11 POST events with Content-Type text/plain                    -> 415 unsupported_media_type
#                    12 POST events without the X-Courier-Token header              -> 401 unauthorized
#                    The oversize body (9) is sent as a VALID JSON document whose "note" string value is 16385 characters long, so the whole
#                    body is larger than the limit of 16384 bytes (raw non-JSON bytes would also do: the size check runs before parsing).
#                    The missing Content-Length (10) is produced with the header 'Transfer-Encoding: chunked' (curl then sends no Content-Length).
# Configuration key to change : Limits.MAX_BODY_BYTES (16384) in core, BodyLimitFilter / RequestFilters; parcelpath.courier-token (start.sh
#                    generates a new token per start).
# Assertions       : 32 fixed assertions: twelve REST cases with status AND error code (24), four gRPC calls (GetTracking bad id: status and
#                    error_code, GetTracking unknown id: status and error_code, ListHistory bad id: status, ListHistory bad cursor: status = 6),
#                    and two leak checks (no 'Exception', 'org.', 'java.', 'at com.' in any REST body, and none in any gRPC output = 2).
# Predicted outcome (PREDICTED, not measured): every case answers exactly the status and code listed above, every error body has the shape
#                    {"status":N,"error":"code","message":"text"}, gRPC answers INVALID_ARGUMENT (bad id, bad cursor) or NOT_FOUND (unknown id),
#                    and no body contains a class or package name. No case changes any parcel (no event is appended).
# Diagnostic hypotheses: 500 internal_error instead of 400 means an exception was not mapped (check ApiExceptionHandler); 400 with a framework
#                    message instead of the contract code means the framework default handler answered before the contract handler; 401 instead of
#                    411/413/415 means the order of checks changed (the size and length filter answers 411/413 first, then authorisation, then id and type); 201 for case 8 means the strict
#                    reader is off (spring.jackson.deserialization.fail-on-unknown-properties, check C-03); a missing 411 usually means the servlet
#                    container buffered the chunked body before the filter looked at it (check C-15).
# Fix              : map every framework exception to the contract error body in one handler, validate in a fixed order (size and length, authorisation, id,
#                    media type, body, fields, state), and keep error messages free of internals.
# Rollback         : n/a (nothing is written); bash scripts/seed.sh or a restart re-creates the fixture.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 to 20 seconds (the gRPC calls start a JVM each).
# Production adaptation: put the same size, media-type and unknown-field limits at the edge (gateway) as well as in the service, return one error
#                    envelope everywhere, log the request id with the rejection (never the body), and rate-limit repeated rejections per client.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-02 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
require_runtime mvc-platform mvc-virtual
if [ ! -s .run/courier-token ]; then
  echo "S04-02 precondition failed: .run/courier-token is missing (start.sh creates it)." >&2
  echo "  start the application with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
OUT="$(result_file S04-02)"
status=0
ALL_REST=""
ALL_GRPC=""
# check_rest <label> <status> <error code>: reads HTTP_CODE and HTTP_BODY of the call just made, prints them, collects the body for the leak
# check and asserts the exact status AND the exact error code (two assertions).
check_rest() {
  echo "  $1: HTTP $HTTP_CODE $HTTP_BODY"
  ALL_REST="$ALL_REST $HTTP_BODY"
  assert_eq "$1: status $2" "$2" "$HTTP_CODE"
  assert_eq "$1: error code $3" "$3" "$(json_val "$HTTP_BODY" error)"
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-02 invalid ids and payloads on REST and gRPC (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  EID="$(event_id s0402 1)"
  # a VALID event body for PP-000031 (IN_TRANSIT): the rejection cases below break exactly one rule each
  VALID="{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"scenario S04-02\"}"
  # 16385 'a' characters (NUL bytes from /dev/zero mapped to 'a'), used as the VALUE of the note property
  BIG="$(head -c 16385 /dev/zero | LC_ALL=C tr '\0' 'a')"
  echo "oversize note length: ${#BIG} characters"

  echo
  echo "-- REST: twelve bad inputs --"
  http_call GET "$BASE_URL/api/v1/parcels/PP-12/tracking"
  check_rest "1 bad parcel id" 400 invalid_parcel_id
  http_call GET "$BASE_URL/api/v1/parcels/PP-000999/tracking"
  check_rest "2 unknown parcel id" 404 parcel_not_found
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=0"
  check_rest "3 bad limit" 400 invalid_limit
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?cursor=not-a-cursor"
  check_rest "4 bad cursor" 400 invalid_cursor
  http_call GET "$BASE_URL/api/v1/parcels?status=LOST"
  check_rest "5 bad status filter" 400 invalid_status
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta" -H 'X-Deadline-Ms: 0'
  check_rest "6 bad deadline header" 400 invalid_deadline
  courier_event PP-000031 '{"eventId":'
  check_rest "7 malformed JSON" 400 malformed_json
  courier_event PP-000031 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"x\",\"colour\":\"red\"}"
  check_rest "8 unknown property" 400 invalid_request
  courier_event PP-000031 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"$BIG\"}"
  check_rest "9 oversize body (16385 character note inside valid JSON)" 413 payload_too_large
  # 'Expect:' with an empty value switches off curl's 100-continue wait for chunked uploads (otherwise up to a second is lost)
  courier_event PP-000031 "$VALID" -H 'Transfer-Encoding: chunked' -H 'Expect:'
  check_rest "10 missing Content-Length (chunked upload)" 411 length_required
  # courier_event omits its own Content-Type when an extra '-H Content-Type: ...' is given, so exactly one media type is sent
  courier_event PP-000031 "$VALID" -H 'Content-Type: text/plain'
  check_rest "11 wrong media type text/plain" 415 unsupported_media_type
  http_call POST "$BASE_URL/api/v1/parcels/PP-000031/events" -H 'Content-Type: application/json' --data "$VALID"
  check_rest "12 missing courier token" 401 unauthorized

  echo
  echo "-- gRPC: the same bad ids --"
  G1="$(grpc_call --method GetTracking --parcel PP-12)" || true
  echo "$G1"
  G2="$(grpc_call --method GetTracking --parcel PP-000999)" || true
  echo "$G2"
  G3="$(grpc_call --method ListHistory --parcel PP-12)" || true
  echo "$G3"
  G4="$(grpc_call --method ListHistory --parcel PP-000050 --cursor not-a-cursor)" || true
  echo "$G4"
  ALL_GRPC="$G1 $G2 $G3 $G4"

  echo
  echo "== Assertions =="
  # the twelve REST cases (24 assertions) were evaluated above by check_rest
  assert_eq "grpc GetTracking bad id: grpc_status" "INVALID_ARGUMENT" "$(kv "$G1" grpc_status)"
  assert_eq "grpc GetTracking bad id: error_code" "invalid_parcel_id" "$(kv "$G1" error_code)"
  assert_eq "grpc GetTracking unknown id: grpc_status" "NOT_FOUND" "$(kv "$G2" grpc_status)"
  assert_eq "grpc GetTracking unknown id: error_code" "parcel_not_found" "$(kv "$G2" error_code)"
  assert_eq "grpc ListHistory bad id: grpc_status" "INVALID_ARGUMENT" "$(kv "$G3" grpc_status)"
  assert_eq "grpc ListHistory bad cursor: grpc_status" "INVALID_ARGUMENT" "$(kv "$G4" grpc_status)"
  assert_not_contains "no REST error body contains a stack trace or class name" "$ALL_REST" 'Exception|org\.|java\.|at com\.'
  assert_not_contains "no gRPC output contains a stack trace or class name" "$ALL_GRPC" 'Exception|org\.|java\.|at com\.'
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
