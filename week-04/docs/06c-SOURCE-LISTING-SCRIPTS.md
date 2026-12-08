# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-04` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S04-01.sh` | 96 | `3921198c1b6a70c8e5f7252cb892ceebf74392f1f7e46e0666c5b4eab7b65e69` |
| 2 | `scenarios/S04-02.sh` | 147 | `debd082a3913640aab0eed98fdc2be9294d88edfdb1e703cc65e4ac302fbf23d` |
| 3 | `scenarios/S04-03.sh` | 162 | `0f6510a14e41adaa82e5f81566ebe5233a23b3e564366b4a64538748ad30557c` |
| 4 | `scenarios/S04-04.sh` | 173 | `339a8669ebfa58fdbda637602b866029efede8771f8ac584081e1464c2f26aef` |
| 5 | `scenarios/S04-05.sh` | 121 | `40e14ae8d3eab5d3ce737fa96cf74fac1ec113380d5eccd606495acd2c7b86e7` |
| 6 | `scenarios/S04-06.sh` | 150 | `90dd70b754f317bfc3eec7dbddfb47be5d1c2739a01496a70667733640dda7f1` |
| 7 | `scenarios/S04-07.sh` | 116 | `c6e9cdf69c1830eade01571a4d7a8ce369fb3fefca5c3f48de58d25fa4f07ce4` |
| 8 | `scenarios/S04-08.sh` | 165 | `87f7aae8f561416cc4533ac2942f2f6cc5c20355fa578356eda0dbf8fb9abc07` |
| 9 | `scenarios/S04-09.sh` | 102 | `46c77014fe50c34a97133414e647e3fad592f13424e8bcf8593733fd8a8ecb67` |
| 10 | `scenarios/S04-10.sh` | 120 | `c9b7651b0aca543b27e6fd6285ddb40e4a7c30d9a42c53133e8baa2f915f2fbe` |
| 11 | `scenarios/S04-11.sh` | 125 | `7815fc4c15f490284512cb83d54ba47c2da79214d61b8314b67928249ed8ccab` |
| 12 | `scenarios/S04-12.sh` | 133 | `21c0a54dbe5cf5f430625fc780edd94a8e024e2134748e01a97ec51997c2bd3c` |
| 13 | `scripts/build.sh` | 50 | `7e8a8a4ad5eb07b66443dae8c0d408f13052d8a90c75ae6a2462ce9472fcb1bc` |
| 14 | `scripts/courier.sh` | 78 | `e229a9ed3d63850b780ebdaeff037c0113e9663b8e12dd4473ec1bd130fae0fa` |
| 15 | `scripts/grpc.sh` | 25 | `568a2cbe76c92ee738059908640c904e61740ebe44e52d716219d5bced19e768` |
| 16 | `scripts/health.sh` | 75 | `a7ebbc3934ca0002e353712634ec8f110fe3ebae2c6107edde7aabaa5398ec5b` |
| 17 | `scripts/lib.sh` | 906 | `2e1d94ed0e64570480e7c11bda339b3fa6a1bc4cdcb54bc97172c63af83fbc08` |
| 18 | `scripts/reset.sh` | 41 | `3f2243c97e884c123e161220425beb6f26ee96320250296b3db5185d86304ed9` |
| 19 | `scripts/run-scenario.sh` | 151 | `56b33c6ac82c9d44d56fbb6874721b805ae8b590819d6c01e0ebabf654deb6e5` |
| 20 | `scripts/seed.sh` | 36 | `a1a5929ca625a0cf6abf168d0317dc1979fe8ad1d041f005ef4ccf1d3f4053d7` |
| 21 | `scripts/start.sh` | 293 | `075314fe8db70fb4c0b48b0598cba6c45483aaf3fa8507d113d597431d3f6fbb` |
| 22 | `scripts/stop.sh` | 33 | `3384adaafe60399b7c15b2e59142f975dbcbeb0b8c5cd77e133cb368cc5ae688` |
| 23 | `scripts/test.sh` | 69 | `a45f906780bfdb0e46f253f904b414506b2802823289dfe51aa686c848165e6e` |
| 24 | `scripts/tls-setup.sh` | 79 | `5f07c22c017ae1856918d0fab8d9f733a036f1571e342eacb08932c9fa5274d9` |

## `scenarios/S04-01.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-01
# Title            : REST and gRPC return the same tracking result
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A partner system reads parcel tracking over REST today and wants to move to gRPC. If the two protocols ever disagree
#                    (a status mapped differently, a missing last event, a different page boundary) the partner shows customers the wrong
#                    parcel state and support cannot tell which protocol to believe. One shared service layer behind two thin adapters is
#                    meant to make that impossible; this scenario proves it over the whole fixture instead of a few samples.
# Prerequisites    : The application is already running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Runtime mvc-platform or mvc-virtual (gRPC exists only in tracking-mvc), Java 21 (lab tools), Maven for the first build,
#                    ports 20401, 20402, 20405 free. If the application is not reachable, lab mode is off or the runtime has no gRPC, the
#                    scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-01   or   bash scenarios/S04-01.sh)
# Commands         : POST /lab/reset  (re-creates the fixture, so earlier courier events cannot disturb the comparison)
#                    run_lab parity --rest $BASE_URL --grpc $GRPC_TARGET --parcels 100
#                    GET /api/v1/parcels?status=CREATED|IN_TRANSIT|DELIVERED&limit=100 and GET /api/v1/parcels?limit=100
#                    (the number of "parcelId" occurrences in each body is the number of parcels in the page)
# Configuration key to change : parcelpath.grpc.enabled / parcelpath.grpc.port (start.sh --grpc-off turns gRPC off: the scenario then exits 2).
# Assertions       : 11 fixed assertions: lab reset answers 200 (1), parity keys parcels_checked, tracking_mismatches, history_mismatches,
#                    rest_errors, grpc_errors, parity_ok (6), fixture counts CREATED, IN_TRANSIT, DELIVERED and the unfiltered page (4).
# Predicted outcome (PREDICTED, not measured): parcels_checked=100, both mismatch counters 0, both error counters 0, parity_ok=true; the status
#                    filter returns 30 CREATED, 40 IN_TRANSIT and 30 DELIVERED parcels and limit=100 returns all 100 in one page.
# Diagnostic hypotheses: tracking_mismatches > 0 with lines 'mismatch=...' naming one field means the gRPC mapper converts that field differently
#                    (the enum string, the empty-string-for-null rule of estimated_delivery, last_event); history_mismatches > 0 usually means a
#                    different effective limit or an off-by-one in next_cursor; grpc_errors > 0 means 20402 is not serving (check .run/logs/tracking.log);
#                    wrong status counts mean the fixture generator or the list filter changed.
# Fix              : keep the REST and gRPC adapters thin and let both call TrackingService with the same arguments; map enums in exactly one place.
# Rollback         : n/a (read only after the reset); bash scripts/seed.sh re-creates the fixture at any time.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 10 to 30 seconds (200 tracking calls and 100 history calls; the first call includes the lab tools build).
# Production adaptation: run a parity job like this one in the pipeline for every API that is exposed on two protocols, against production-shaped
#                    data, and make a mismatch block the release; generate both adapters from one contract where possible.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-01 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_runtime mvc-platform mvc-virtual
OUT="$(result_file S04-01)"
status=0
# count_of <text> <fixed string>: number of occurrences, 0 when none (grep exits 1 then; '|| true' keeps pipefail quiet).
count_of() { printf '%s' "$1" | grep -o "$2" | wc -l | tr -d ' ' || true; }
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-01 REST and gRPC return the same tracking result (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: re-create the fixture (POST /lab/reset) --"
  http_call POST "$BASE_URL/lab/reset"
  RESET_CODE="$HTTP_CODE"
  echo "lab reset: HTTP $RESET_CODE $HTTP_BODY"

  echo
  echo "-- step 2: parity of tracking and history over 100 parcels, REST against gRPC --"
  PARITY="$(run_lab parity --rest "$BASE_URL" --grpc "$GRPC_TARGET" --parcels 100)" || true
  echo "$PARITY"

  echo
  echo "-- step 3: fixture counts through the status filter (limit=100, one page) --"
  http_call GET "$BASE_URL/api/v1/parcels?status=CREATED&limit=100"
  N_CREATED="$(count_of "$HTTP_BODY" '"parcelId"')"
  http_call GET "$BASE_URL/api/v1/parcels?status=IN_TRANSIT&limit=100"
  N_TRANSIT="$(count_of "$HTTP_BODY" '"parcelId"')"
  http_call GET "$BASE_URL/api/v1/parcels?status=DELIVERED&limit=100"
  N_DELIVERED="$(count_of "$HTTP_BODY" '"parcelId"')"
  http_call GET "$BASE_URL/api/v1/parcels?limit=100"
  N_ALL="$(count_of "$HTTP_BODY" '"parcelId"')"
  echo "CREATED=$N_CREATED IN_TRANSIT=$N_TRANSIT DELIVERED=$N_DELIVERED all=$N_ALL"

  echo
  echo "== Assertions =="
  assert_eq "lab reset answers 200" "200" "$RESET_CODE"
  assert_eq "parity: parcels_checked" "100" "$(kv "$PARITY" parcels_checked)"
  assert_eq "parity: tracking_mismatches" "0" "$(kv "$PARITY" tracking_mismatches)"
  assert_eq "parity: history_mismatches" "0" "$(kv "$PARITY" history_mismatches)"
  assert_eq "parity: rest_errors" "0" "$(kv "$PARITY" rest_errors)"
  assert_eq "parity: grpc_errors" "0" "$(kv "$PARITY" grpc_errors)"
  assert_eq "parity: parity_ok" "true" "$(kv "$PARITY" parity_ok)"
  assert_eq "fixture: 30 CREATED parcels" "30" "$N_CREATED"
  assert_eq "fixture: 40 IN_TRANSIT parcels" "40" "$N_TRANSIT"
  assert_eq "fixture: 30 DELIVERED parcels" "30" "$N_DELIVERED"
  assert_eq "fixture: limit=100 returns all 100 parcels in one page" "100" "$N_ALL"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-02.sh`

`````bash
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
`````

## `scenarios/S04-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-03
# Title            : Pagination walks a 45-event history without gaps or duplicates
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : A partner downloads the full event history of a parcel page by page while couriers keep scanning it. With offset paging
#                    (page=3) a new event shifts every later row: the partner sees duplicates or silently misses events. Keyset cursors
#                    ("continue after sequence number N") are stable for appends. A tampered or foreign cursor must be refused, not guessed.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab   (any runtime, REST only),
#                    curl, and the courier token file .run/courier-token. Otherwise the scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-03   or   bash scenarios/S04-03.sh)
# Commands         : POST /lab/reset ; walk GET /api/v1/parcels/PP-000050/history?limit=20 by following nextCursor with curl (PP-000050 has 45 events:
#                    pages of 20, 20 and 5) ; tampered cursor ; a cursor of the wrong kind (a parcel LIST cursor used on a history) ;
#                    page 1, then one courier event on PP-000050 through courier_event (seq 46), then page 2 and page 3 ; a final re-walk.
#                    NOTE (deviation from the first plan 'append x to the cursor'): the page-1 cursor is base64url("h1:20") = aDE6MjA; appending
#                    one letter such as x gives aDE6MjAx, which decodes to "h1:201" and is a VALID cursor (an empty page past the end), so the
#                    tampering here appends the character '*', which is not in the base64url alphabet.
# Configuration key to change : the history page size (query parameter limit, 1..100, default 20) and Limits.MAX_LIMIT in core; the cursor format
#                    (Cursor.encodeSeq / decodeSeq) in core.
# Assertions       : 16 fixed assertions: lab reset 200 (1); clean walk: three pages, sizes '20 20 5', seq list equals 1..45, final nextCursor null (4);
#                    tampered cursor: 400 and invalid_cursor (2); list cursor on history: 400 and invalid_cursor (2); interleaved walk: event append
#                    answers 201, page 2 starts at seq 21, no duplicate seq, the walk covers exactly 1..46 (4); final re-walk: three pages, sizes
#                    '20 20 6', 46 events (3).
# Predicted outcome (PREDICTED, not measured): the clean walk returns 20 + 20 + 5 events, the concatenated seq list is exactly 1..45 with no gap and no
#                    duplicate, the last page has "nextCursor":null. A cursor with a '*' appended and a list cursor both give 400 invalid_cursor.
#                    In the interleaved walk the append of seq 46 between page 1 and page 2 changes nothing for the cursor: page 2 starts at 21,
#                    nothing repeats, and the new event simply shows up at the end of the last page (41..46, six events). A fresh walk afterwards
#                    reads 46 events in pages of 20, 20 and 6.
# Diagnostic hypotheses: a page 2 that starts at 20 or 22 means the cursor is off by one (inclusive instead of exclusive); a duplicate after the append
#                    means the cursor is an offset, not a sequence number; a missing seq 46 in the interleaved walk means the cursor pinned a snapshot;
#                    200 for the tampered cursor means the decoder accepts garbage; 500 means the decode error is not mapped.
# Fix              : keep the cursor an opaque, validated, exclusive "after seq N" value; never expose page numbers or offsets for data that grows.
# Rollback         : the scenario ends with POST /lab/reset (PP-000050 back to 45 events); bash scripts/seed.sh does the same at any time.
# Cleanup          : no application restart, nothing left running. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 5 to 10 seconds.
# Production adaptation: sign or encrypt cursors if they must not be forged, expire them, cap the page size, and index the sort key; add a total
#                    count only if the product needs it, because it costs a scan and is stale a moment later.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S04-03 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
OUT="$(result_file S04-03)"
status=0
# seqs_of <history page json>: every "seq":N of the page as 'N ' (each number followed by a space); empty when none.
seqs_of() { printf '%s' "$1" | grep -Eo '"seq":[0-9]+' | cut -d: -f2 | tr '\n' ' ' || true; }
# words_of <text>: number of blank separated words.
words_of() { printf '%s' "$1" | wc -w | tr -d ' '; }
# walk_history: follows nextCursor from the first page of PP-000050 with limit=20 (at most 6 pages). Sets WALK_SEQS (all seq values, each followed
# by a space), WALK_PAGES, WALK_SIZES (page sizes separated by a space), WALK_LAST (nextCursor of the last page) and WALK_FIRST_CURSOR.
walk_history() {
  local cur="" url body page n guard=0
  WALK_SEQS=""
  WALK_PAGES=0
  WALK_SIZES=""
  WALK_LAST=""
  WALK_FIRST_CURSOR=""
  while [ "$guard" -lt 6 ]; do
    url="$BASE_URL/api/v1/parcels/PP-000050/history?limit=20"
    if [ -n "$cur" ]; then url="$url&cursor=$cur"; fi
    http_call GET "$url"
    body="$HTTP_BODY"
    page="$(seqs_of "$body")"
    n="$(words_of "$page")"
    WALK_SEQS="$WALK_SEQS$page"
    if [ -z "$WALK_SIZES" ]; then WALK_SIZES="$n"; else WALK_SIZES="$WALK_SIZES $n"; fi
    cur="$(json_val "$body" nextCursor)"
    if [ "$guard" -eq 0 ]; then WALK_FIRST_CURSOR="$cur"; fi
    guard=$((guard + 1))
    WALK_PAGES=$guard
    WALK_LAST="$cur"
    if [ -z "$cur" ] || [ "$cur" = "null" ]; then break; fi
  done
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-03 pagination over the 45-event history of PP-000050 (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  EXPECT45="$(seq 1 45 | tr '\n' ' ')"
  EXPECT46="$(seq 1 46 | tr '\n' ' ')"

  echo
  echo "-- step 1: re-create the fixture, then walk the clean history --"
  http_call POST "$BASE_URL/lab/reset"
  RESET_CODE="$HTTP_CODE"
  echo "lab reset: HTTP $RESET_CODE $HTTP_BODY"
  walk_history
  A_SEQS="$WALK_SEQS"; A_PAGES="$WALK_PAGES"; A_SIZES="$WALK_SIZES"; A_LAST="$WALK_LAST"; A_FIRST="$WALK_FIRST_CURSOR"
  echo "pages=$A_PAGES sizes=$A_SIZES final nextCursor=$A_LAST"
  echo "seq list: $A_SEQS"

  echo
  echo "-- step 2: tampered cursor and a cursor of the wrong kind --"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=${A_FIRST}*"
  T_CODE="$HTTP_CODE"; T_BODY="$HTTP_BODY"
  echo "tampered cursor (page-1 cursor plus '*'): HTTP $T_CODE $T_BODY"
  http_call GET "$BASE_URL/api/v1/parcels?limit=20"
  LIST_CURSOR="$(json_val "$HTTP_BODY" nextCursor)"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=$LIST_CURSOR"
  W_CODE="$HTTP_CODE"; W_BODY="$HTTP_BODY"
  echo "list cursor used on a history: HTTP $W_CODE $W_BODY"

  echo
  echo "-- step 3: page 1, then a courier event (seq 46), then page 2 and page 3 --"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20"
  P1_SEQS="$(seqs_of "$HTTP_BODY")"
  P1_CURSOR="$(json_val "$HTTP_BODY" nextCursor)"
  EID="$(event_id s0403 1)"
  courier_event PP-000050 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"appended between pages\"}"
  APPEND_CODE="$HTTP_CODE"
  echo "append between pages: HTTP $APPEND_CODE $HTTP_BODY"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=$P1_CURSOR"
  P2_SEQS="$(seqs_of "$HTTP_BODY")"
  P2_CURSOR="$(json_val "$HTTP_BODY" nextCursor)"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20&cursor=$P2_CURSOR"
  P3_SEQS="$(seqs_of "$HTTP_BODY")"
  B_SEQS="$P1_SEQS$P2_SEQS$P3_SEQS"
  P2_FIRST="${P2_SEQS%% *}"
  DUPS="$(printf '%s' "$B_SEQS" | tr ' ' '\n' | grep -v '^$' | sort | uniq -d | wc -l | tr -d ' ' || true)"
  echo "page 2 first seq=$P2_FIRST duplicates=$DUPS"
  echo "seq list: $B_SEQS"

  echo
  echo "-- step 4: final re-walk (the history now has 46 events) --"
  walk_history
  C_SEQS="$WALK_SEQS"; C_PAGES="$WALK_PAGES"; C_SIZES="$WALK_SIZES"
  echo "pages=$C_PAGES sizes=$C_SIZES events=$(words_of "$C_SEQS")"

  echo
  echo "-- restoring the fixture (POST /lab/reset) --"
  http_call POST "$BASE_URL/lab/reset"
  echo "lab reset: HTTP $HTTP_CODE"

  echo
  echo "== Assertions =="
  assert_eq "lab reset answers 200" "200" "$RESET_CODE"
  assert_eq "clean walk: three pages" "3" "$A_PAGES"
  assert_eq "clean walk: page sizes" "20 20 5" "$A_SIZES"
  assert_eq "clean walk: concatenated seq list is exactly 1..45" "$EXPECT45" "$A_SEQS"
  assert_eq "clean walk: the last page has nextCursor null" "null" "$A_LAST"
  assert_eq "tampered cursor: status" "400" "$T_CODE"
  assert_eq "tampered cursor: error code" "invalid_cursor" "$(json_val "$T_BODY" error)"
  assert_eq "list cursor on a history: status" "400" "$W_CODE"
  assert_eq "list cursor on a history: error code" "invalid_cursor" "$(json_val "$W_BODY" error)"
  assert_eq "courier event between the pages answers 201" "201" "$APPEND_CODE"
  assert_eq "interleaved walk: page 2 starts at seq 21" "21" "$P2_FIRST"
  assert_eq "interleaved walk: no duplicate seq" "0" "$DUPS"
  assert_eq "interleaved walk: covers exactly 1..46 (the new event is not skipped)" "$EXPECT46" "$B_SEQS"
  assert_eq "re-walk: three pages" "3" "$C_PAGES"
  assert_eq "re-walk: page sizes" "20 20 6" "$C_SIZES"
  assert_eq "re-walk: 46 events" "46" "$(words_of "$C_SEQS")"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-04
# Title            : Courier updates, transitions and duplicate suppression
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Couriers' handheld scanners post status events over flaky mobile networks, so the same scan is often sent twice. The service
#                    must apply it once (idempotent by eventId), refuse a different scan that reuses the id, refuse impossible state changes
#                    (a delivered parcel cannot go back in transit) and refuse anyone without the courier token. Otherwise customers see
#                    duplicated scans, parcels that "un-deliver" themselves, or forged statuses.
# Prerequisites    : The application is running in its default mode with lab endpoints (the scenario resets the fixture): bash scripts/start.sh --lab
#                    (any runtime, REST only), curl, and the courier token file .run/courier-token. Otherwise it prints how to start it and exits 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-04   or   bash scenarios/S04-04.sh)
# Commands         : POST /lab/reset ; tracking of PP-000030 (CREATED, 1 event) ;
#                    courier_event PP-000030 IN_TRANSIT (new eventId) -> 201 ; the same request again -> 200 replayed ; the same eventId with another
#                    location -> 409 event_id_reused ; courier_event PP-000100 (DELIVERED) IN_TRANSIT -> 409 invalid_transition ;
#                    courier_event PP-000031 (IN_TRANSIT) DELIVERED -> 201, then IN_TRANSIT again -> 409 invalid_transition ;
#                    http_call POST with the header 'X-Courier-Token: not-the-token' (a fixed fake value, not a secret) -> 401 unauthorized ;
#                    GET tracking after every step (status and eventCount).
# Configuration key to change : ParcelStatus.canBeFollowedBy (the transition table) and the event id rule in core; parcelpath.courier-token.
# Assertions       : 24 fixed assertions: lab reset (1); initial state of PP-000030 (2); first event: 201, replayed false, status, count (4); replay: 200,
#                    replayed true, count (3); id reuse: 409, code, count (3); delivered parcel: 409, code, status stays (3); PP-000031: 201, status
#                    DELIVERED, then 409 and code (4); wrong token: 401, code, count unchanged (3); plus the final state of PP-000030 once more (1).
# Predicted outcome (PREDICTED, not measured): PP-000030 goes CREATED -> IN_TRANSIT with eventCount 1 -> 2 on the first post; the replay answers 200
#                    with replayed true and the count stays 2; the same eventId with another location answers 409 event_id_reused and the count
#                    stays 2; the delivered parcel PP-000100 refuses IN_TRANSIT with 409 invalid_transition and stays DELIVERED; PP-000031 accepts
#                    DELIVERED (201) and then refuses IN_TRANSIT (409); the wrong token answers 401 unauthorized and appends nothing.
# Diagnostic hypotheses: 201 for the replay means the idempotency lookup is missing or per-request; a replay count of 3 means the duplicate was
#                    appended before it was recognised; 200 for the id reuse means only the eventId is compared, not the content; 409 instead of
#                    401 for the wrong token means the authorisation check runs after the transition check (wrong order); a counter that moves
#                    after a refusal means the append is not atomic with the validation.
# Fix              : validate everything, then append and record the eventId in one atomic step; compare the stored content on a repeated eventId;
#                    check the token first.
# Rollback         : the scenario ends with POST /lab/reset; bash scripts/seed.sh does the same at any time.
# Cleanup          : no application restart, nothing left running. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 5 seconds.
# Production adaptation: make the idempotency record durable and shared (database unique key on the eventId), expire old ids deliberately, use one
#                    credential per courier with rotation, and alert on bursts of refused transitions (a sign of a buggy scanner firmware).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
refresh_urls
if ! wait_ready 10; then
  echo "S04-04 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
OUT="$(result_file S04-04)"
status=0
# ev_body <eventId> <status> <location> <note>: the JSON body of one courier event (all values are plain words and numbers, nothing to escape).
ev_body() { printf '{"eventId":"%s","status":"%s","location":"%s","note":"%s"}' "$1" "$2" "$3" "$4"; }
# track <parcel id>: GET tracking; sets TR_STATUS (status) and TR_COUNT (eventCount).
track() {
  http_call GET "$BASE_URL/api/v1/parcels/$1/tracking"
  TR_STATUS="$(json_val "$HTTP_BODY" status)"
  TR_COUNT="$(json_num "$HTTP_BODY" eventCount)"
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-04 courier updates, transitions and duplicate suppression (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 0: fixture and initial state of PP-000030 --"
  http_call POST "$BASE_URL/lab/reset"
  RESET_CODE="$HTTP_CODE"
  echo "lab reset: HTTP $RESET_CODE $HTTP_BODY"
  track PP-000030
  S0_STATUS="$TR_STATUS"; S0_COUNT="$TR_COUNT"
  echo "PP-000030 before: status=$S0_STATUS eventCount=$S0_COUNT"

  echo
  echo "-- step 1: first event CREATED -> IN_TRANSIT on PP-000030 --"
  E1="$(event_id s0404 1)"
  BODY1="$(ev_body "$E1" IN_TRANSIT "Aster Hub" "picked up")"
  courier_event PP-000030 "$BODY1"
  C1="$HTTP_CODE"; B1="$HTTP_BODY"
  echo "first post: HTTP $C1 $B1"
  track PP-000030
  S1_STATUS="$TR_STATUS"; S1_COUNT="$TR_COUNT"
  echo "PP-000030 after: status=$S1_STATUS eventCount=$S1_COUNT"

  echo
  echo "-- step 2: the same request again (a replay) --"
  courier_event PP-000030 "$BODY1"
  C2="$HTTP_CODE"; B2="$HTTP_BODY"
  echo "replay: HTTP $C2 $B2"
  track PP-000030
  S2_COUNT="$TR_COUNT"
  echo "eventCount after replay: $S2_COUNT"

  echo
  echo "-- step 3: the same eventId with a different location --"
  courier_event PP-000030 "$(ev_body "$E1" IN_TRANSIT "Birch Depot" "picked up")"
  C3="$HTTP_CODE"; B3="$HTTP_BODY"
  echo "id reuse: HTTP $C3 $B3"
  track PP-000030
  S3_COUNT="$TR_COUNT"
  echo "eventCount after id reuse: $S3_COUNT"

  echo
  echo "-- step 4: IN_TRANSIT on the delivered parcel PP-000100 --"
  E4="$(event_id s0404 4)"
  courier_event PP-000100 "$(ev_body "$E4" IN_TRANSIT "Cedar Hub" "should be refused")"
  C4="$HTTP_CODE"; B4="$HTTP_BODY"
  echo "delivered parcel: HTTP $C4 $B4"
  track PP-000100
  S4_STATUS="$TR_STATUS"
  echo "PP-000100 status: $S4_STATUS"

  echo
  echo "-- step 5: DELIVERED on PP-000031 (IN_TRANSIT), then IN_TRANSIT again --"
  E5="$(event_id s0404 5)"
  courier_event PP-000031 "$(ev_body "$E5" DELIVERED "Southgate" "handed over")"
  C5="$HTTP_CODE"; B5="$HTTP_BODY"
  echo "delivered post: HTTP $C5 $B5"
  track PP-000031
  S5_STATUS="$TR_STATUS"
  echo "PP-000031 status: $S5_STATUS"
  E6="$(event_id s0404 6)"
  courier_event PP-000031 "$(ev_body "$E6" IN_TRANSIT "Dune Depot" "after delivery")"
  C6="$HTTP_CODE"; B6="$HTTP_BODY"
  echo "in transit after delivered: HTTP $C6 $B6"

  echo
  echo "-- step 6: wrong token on PP-000030 (a fresh eventId, so only the token can be the reason) --"
  E7="$(event_id s0404 7)"
  http_call POST "$BASE_URL/api/v1/parcels/PP-000030/events" -H 'X-Courier-Token: not-the-token' -H 'Content-Type: application/json' \
    --data "$(ev_body "$E7" IN_TRANSIT "Elm Hub" "forged")"
  C7="$HTTP_CODE"; B7="$HTTP_BODY"
  echo "wrong token: HTTP $C7 $B7"
  track PP-000030
  S7_COUNT="$TR_COUNT"
  S7_STATUS="$TR_STATUS"
  echo "PP-000030: status=$S7_STATUS eventCount=$S7_COUNT"

  echo
  echo "-- restoring the fixture (POST /lab/reset) --"
  http_call POST "$BASE_URL/lab/reset"
  echo "lab reset: HTTP $HTTP_CODE"

  echo
  echo "== Assertions =="
  assert_eq "lab reset answers 200" "200" "$RESET_CODE"
  assert_eq "PP-000030 starts CREATED" "CREATED" "$S0_STATUS"
  assert_eq "PP-000030 starts with 1 event" "1" "$S0_COUNT"
  assert_eq "first event answers 201" "201" "$C1"
  assert_eq "first event: replayed is false" "false" "$(json_val "$B1" replayed)"
  assert_eq "first event: PP-000030 is IN_TRANSIT" "IN_TRANSIT" "$S1_STATUS"
  assert_eq "first event: eventCount 2" "2" "$S1_COUNT"
  assert_eq "replay answers 200" "200" "$C2"
  assert_eq "replay: replayed is true" "true" "$(json_val "$B2" replayed)"
  assert_eq "replay: eventCount unchanged (2)" "2" "$S2_COUNT"
  assert_eq "same eventId, different location answers 409" "409" "$C3"
  assert_eq "same eventId, different location: error code" "event_id_reused" "$(json_val "$B3" error)"
  assert_eq "id reuse: eventCount unchanged (2)" "2" "$S3_COUNT"
  assert_eq "IN_TRANSIT on a delivered parcel answers 409" "409" "$C4"
  assert_eq "IN_TRANSIT on a delivered parcel: error code" "invalid_transition" "$(json_val "$B4" error)"
  assert_eq "the delivered parcel PP-000100 stays DELIVERED" "DELIVERED" "$S4_STATUS"
  assert_eq "DELIVERED on PP-000031 answers 201" "201" "$C5"
  assert_eq "PP-000031 is DELIVERED" "DELIVERED" "$S5_STATUS"
  assert_eq "IN_TRANSIT after DELIVERED answers 409" "409" "$C6"
  assert_eq "IN_TRANSIT after DELIVERED: error code" "invalid_transition" "$(json_val "$B6" error)"
  assert_eq "wrong token answers 401" "401" "$C7"
  assert_eq "wrong token: error code" "unauthorized" "$(json_val "$B7" error)"
  assert_eq "wrong token: eventCount of PP-000030 unchanged (2)" "2" "$S7_COUNT"
  assert_eq "wrong token: PP-000030 is still IN_TRANSIT" "IN_TRANSIT" "$S7_STATUS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-05
# Title            : A delayed courier triggers a bounded timeout; the unbounded baseline hangs
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The ETA comes from a separate courier-planning service. When that service slows down (here: 3 seconds per call) a service
#                    without a timeout budget keeps every caller waiting, holds a thread per caller and eventually stops answering even the
#                    cheap tracking requests. With a deadline budget the slow dependency is cut off in about the time the caller agreed to
#                    wait (504 deadline_exceeded) and everything else keeps working. This is the smallest model of a retry storm / cascading failure.
# Prerequisites    : Java 21, Maven (first build), curl, ports 20401 (or 20404), 20405 free. The scenario RESTARTS the application itself, twice
#                    (bash scripts/start.sh --lab --courier-delay-ms 3000, then the same with --unbounded-courier) and restores the default
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-05   or   bash scenarios/S04-05.sh)
# Commands         : restart_runtime --lab --courier-delay-ms 3000 ;
#                    PART A (bounded, the default): GET /api/v1/parcels/PP-000050/eta with 'X-Deadline-Ms: 500' in the background and, in the same
#                    period, GET /api/v1/parcels/PP-000050/tracking ; HTTP_TIME_MS of both (curl's time_total in whole milliseconds)
#                    PART B (BASELINE, FLAWED ON PURPOSE): restart_runtime --lab --unbounded-courier --courier-delay-ms 3000 ; the same ETA request
#                    twice; GET /courier/stats of the simulator.
#                    Isolated baseline command (run it alone to see the flaw):
#                      bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
#                      curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
#                      (then restore with: bash scripts/start.sh --lab)
# Configuration key to change : the request header X-Deadline-Ms (1..5000, default 1000), parcelpath.deadline.default-ms / max-ms / reserve-ms,
#                    parcelpath.courier.connect-timeout-ms; the flaw is parcelpath.lab.unbounded-courier=true (start.sh --unbounded-courier, lab only).
# Assertions       : 12 fixed assertions: part A: ETA answers 504, error code deadline_exceeded, ETA under 1500 ms, tracking 200, tracking under 500 ms,
#                    lab courier.timeouts >= 1 (6); part B (the flawed baseline): ETA answers 200, etaMinutes 35, ETA at least 2500 ms, second ETA
#                    answers 200, simulator requests >= 2, runtime.unboundedCourier is true (6). A failed restart aborts the scenario with status 1.
# Predicted outcome (PREDICTED, not measured): part A: the courier call gets max(1, 500 - 50) = 450 ms, the answer is 504 deadline_exceeded after about
#                    500 ms (PREDICTED within budget + 150 ms; asserted at 1500 ms to leave slack on a busy laptop); tracking answers 200 in a few
#                    milliseconds although the ETA request is still in flight. Part B: the deadline header is ignored, the request returns 200 only
#                    after the courier answered, about 3000 ms (asserted at least 2500 ms), with etaMinutes 35 for PP-000050 (15 + (50 * 7) % 165).
# Diagnostic hypotheses: a 504 that takes about 3 s means the budget is not applied to the courier call (the baseline code path is active, check
#                    /lab/config unboundedCourier); a 502 means the courier is down or the base URL is wrong; a slow tracking answer during part A
#                    means handler threads are exhausted (not expected with 200 Tomcat threads and one request); part B returning 504 means the
#                    unbounded flag did not reach the runtime.
# Fix              : give every outbound call a timeout derived from the caller's remaining budget (request deadline minus a reserve), propagate the
#                    remaining budget in a header, map the timeout to 504 and the connection failure to 502, never use an unbounded wait.
# Rollback         : bash scripts/start.sh --lab  (the default runtime); bash scripts/courier.sh delay 0 resets the simulator delay while running.
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes (two application starts; the timed requests themselves take about 0.5 s and 6 s).
# Production adaptation: budget = client deadline - reserve, propagated across hops (gRPC does this natively); add a circuit breaker and a bulkhead
#                    around the dependency, shed load when the budget is already spent, and alert on the timeout rate, not on the average latency.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
OUT="$(result_file S04-05)"
status=0
# Timing uses HTTP_TIME_MS of http_call (curl's time_total in whole milliseconds): no GNU date, no date +%s%N (macOS date has no nanoseconds).
# A failed request has the code 000 and the time 0, but every timing assertion below is paired with an assertion on the status code.
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-05 delayed courier: bounded timeout versus the unbounded baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."
  mkdir -p .run/results

  echo
  echo "-- PART A: bounded runtime (default behaviour), courier delay 3000 ms --"
  RESTARTED=1
  restart_runtime --lab --courier-delay-ms 3000 || { echo "restart_runtime --lab --courier-delay-ms 3000 failed"; exit 1; }
  refresh_urls
  echo "runtime mode: $RUNTIME_MODE   base: $BASE_URL"
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }
  ETA_FILE=".run/results/s0405-$$-eta.txt"
  : > "$ETA_FILE"
  # the ETA request runs in the background; the three lines of the file are HTTP code, body, curl time
  ( http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta" -H 'X-Deadline-Ms: 500'; printf '%s\n%s\n%s\n' "$HTTP_CODE" "$HTTP_BODY" "$HTTP_TIME_MS" > "$ETA_FILE" ) &
  ETA_PID=$!
  BG_PIDS="$BG_PIDS $ETA_PID"
  # tracking while the ETA request is still waiting for the slow courier (it started a few milliseconds ago)
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/tracking"
  TR_CODE="$HTTP_CODE"; TR_MS="$HTTP_TIME_MS"
  wait "$ETA_PID" || true
  A_CODE="$(sed -n '1p' "$ETA_FILE")"
  A_BODY="$(sed -n '2p' "$ETA_FILE")"
  A_MS="$(sed -n '3p' "$ETA_FILE")"
  A_TIMEOUTS="$(lab_stat courier.timeouts || true)"
  echo "bounded ETA (X-Deadline-Ms: 500): HTTP $A_CODE $A_BODY in ${A_MS:-?} ms"
  echo "tracking during the same period: HTTP $TR_CODE in ${TR_MS:-?} ms"
  echo "lab courier.timeouts: ${A_TIMEOUTS:-?}"

  echo
  echo "-- PART B: BASELINE (FLAWED ON PURPOSE): --unbounded-courier ignores the deadline and waits for the courier --"
  restart_runtime --lab --unbounded-courier --courier-delay-ms 3000 || { echo "restart_runtime --lab --unbounded-courier failed"; exit 1; }
  refresh_urls
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta" -H 'X-Deadline-Ms: 500'
  B_CODE="$HTTP_CODE"; B_BODY="$HTTP_BODY"; B_MS="$HTTP_TIME_MS"
  echo "BASELINE (FLAWED) ETA (X-Deadline-Ms: 500 is ignored): HTTP $B_CODE $B_BODY in ${B_MS:-?} ms"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000051/eta" -H 'X-Deadline-Ms: 500'
  B2_CODE="$HTTP_CODE"; B2_MS="$HTTP_TIME_MS"
  echo "BASELINE (FLAWED) second ETA (PP-000051): HTTP $B2_CODE in ${B2_MS:-?} ms"
  COURIER_REQ="$(courier_stat requests || true)"
  echo "courier simulator requests: ${COURIER_REQ:-?}"
  RUNTIME_B="$(lab_stat runtime.unboundedCourier || true)"
  echo "runtime.unboundedCourier: ${RUNTIME_B:-?}"

  echo
  echo "== Assertions =="
  assert_eq "bounded: ETA with a 500 ms budget answers 504" "504" "$A_CODE"
  assert_eq "bounded: error code" "deadline_exceeded" "$(json_val "$A_BODY" error)"
  assert_lt "bounded: the 504 arrives in under 1500 ms" "1500" "$A_MS"
  assert_eq "bounded: tracking answers 200 while the ETA is waiting" "200" "$TR_CODE"
  assert_lt "bounded: tracking answers in under 500 ms" "500" "$TR_MS"
  assert_ge "bounded: lab courier.timeouts counted the timeout" "1" "$A_TIMEOUTS"
  assert_eq "baseline (flawed): the ETA request waits for the courier and answers 200" "200" "$B_CODE"
  assert_eq "baseline (flawed): etaMinutes of PP-000050" "35" "$(json_num "$B_BODY" etaMinutes)"
  assert_ge "baseline (flawed): the answer needs at least 2500 ms (the deadline was ignored)" "2500" "$B_MS"
  assert_eq "baseline (flawed): the second ETA also answers 200" "200" "$B2_CODE"
  assert_ge "baseline (flawed): the courier simulator received at least 2 requests" "2" "$COURIER_REQ"
  assert_eq "baseline runtime: unboundedCourier is true in /lab/stats" "true" "$RUNTIME_B"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-06
# Title            : Deadlines propagate and cancellation reaches the courier
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : When a caller gives up (its deadline passed, the user closed the app) the work done on its behalf is waste: a slow courier call
#                    that nobody waits for still holds a connection and a thread, and under load that waste becomes an outage. gRPC carries the
#                    caller's deadline and cancellation to the server, which can stop the downstream call. A plain REST handler on a blocking
#                    thread does not notice that the client left and keeps waiting. This scenario shows both behaviours side by side.
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab
#                    Runtime mvc-platform or mvc-virtual (gRPC exists only in tracking-mvc), Java 21 (grpc-call and abort lab tools), curl.
#                    Otherwise the scenario prints how to start it and exits with status 2. The scenario sets the courier delay to 3000 ms and
#                    sets it back to 0 at the end (also on failure or Ctrl-C).
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-06   or   bash scenarios/S04-06.sh)
# Commands         : courier_set_delay 3000 ; lab_stats_reset ; courier_stats_reset ;
#                    grpc_call --method GetEta --parcel PP-000050 --deadline-ms 300            -> grpc_status DEADLINE_EXCEEDED
#                    grpc_call --method GetEta --parcel PP-000050 --cancel-after-ms 200        -> grpc_status CANCELLED
#                    bounded poll (10 x 0.5 s) until lab courier.cancelled >= 1 and courier aborted >= 1 ;
#                    REST client abort on MVC (the FLAWED baseline, known defect 7): courier_stats_reset ; lab_stats_reset ;
#                    run_lab abort --base $BASE_URL --requests 3 --abort-after-ms 300 --deadline-ms 5000 ; poll until the courier finished all
#                    three calls ; courier aborted and lab courier.cancelled stay 0 ; courier_set_delay 0.
#                    Isolated baseline command: bash scripts/courier.sh delay 3000 ; java lab tool 'abort' as above ; bash scripts/courier.sh stats
#                    (the REST deadline is set to 5000 ms on purpose: with the default 1000 ms the handler would time out and close the courier
#                    exchange itself, and the courier would count an abort that has nothing to do with the client leaving).
# Configuration key to change : the gRPC client deadline (--deadline-ms), the courier delay (courier.sh delay N, start.sh --courier-delay-ms),
#                    parcelpath.deadline.* ; the cancellation listener lives in GrpcServerLifecycle / ParcelTrackingGrpcService.
# Assertions       : 7 fixed assertions: gRPC deadline gives DEADLINE_EXCEEDED (1); gRPC cancel gives CANCELLED (1); lab courier.cancelled >= 1 (1);
#                    courier aborted >= 1 (1); REST abort: client side aborted = 3 (1), courier aborted = 0 (1, 'documents a limitation'),
#                    lab courier.cancelled = 0 (1, 'documents a limitation').
# Predicted outcome (PREDICTED, not measured): the 300 ms gRPC deadline ends with DEADLINE_EXCEEDED after about 300 ms and the 200 ms client cancel
#                    ends with CANCELLED; the server cancels the in-flight HttpClient call (CompletableFuture.cancel(true)), so lab courier.cancelled
#                    reaches at least 1, and the simulator sees an IOException when it finally writes its answer (about 3 s after the request
#                    arrived), so its aborted counter reaches at least 1 within the 5 s poll. For REST on MVC the three clients disconnect after 300 ms
#                    but the handler threads keep waiting for the courier (3 s), the courier writes its three answers successfully, so its aborted
#                    counter stays 0 and lab courier.cancelled stays 0: the client disconnect was not propagated (known defect 7, OPEN).
# Diagnostic hypotheses: courier.cancelled stays 0 after the gRPC cancel means the context listener is not registered or runs after the future
#                    completed; aborted stays 0 while cancelled >= 1 means the HttpClient cancel did not close the exchange (check C-09) or the
#                    simulator did not register the failed write (check C-11); REST aborted > 0 means the MVC handler now propagates disconnects
#                    (defect 7 fixed: update the assertions and the register of defects).
# Fix              : register a cancellation listener on the gRPC context and cancel the downstream future; for blocking REST handlers use async
#                    handlers with a disconnect callback, or keep the budget short so the waste is bounded; WebFlux cancels on disconnect natively.
# Rollback         : bash scripts/courier.sh delay 0 (the scenario does this itself at the end and in its trap).
# Cleanup          : the trap sets the courier delay back to 0 and kills background jobs; the application is not restarted.
# Expected runtime (ESTIMATE): about 20 to 40 seconds (courier calls of 3 s, two polls, a few JVM starts for the lab tools).
# Production adaptation: always propagate deadlines and cancellation across hops, cap the work a disconnected caller can still cause, and measure
#                    "work done for callers that were already gone" as a metric; a bounded server-side timeout is the safety net when the client
#                    protocol cannot signal cancellation.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-06 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
require_runtime mvc-platform mvc-virtual
OUT="$(result_file S04-06)"
status=0
{
  scenario_cleanup() {
    kill_background_jobs
    # subshell: courier_set_delay calls die (exit) when the simulator does not answer, which must not abort the trap
    ( courier_set_delay 0 ) >/dev/null 2>&1 || true
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-06 deadlines and cancellation reach the courier (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: courier delay 3000 ms, counters at zero --"
  # these three helpers call die (exit 1) with a clear message when the answer is not 200
  courier_set_delay 3000
  lab_stats_reset
  courier_stats_reset

  echo
  echo "-- step 2: gRPC GetEta with a 300 ms deadline, then with a client cancel after 200 ms --"
  G1="$(grpc_call --method GetEta --parcel PP-000050 --deadline-ms 300)" || true
  echo "$G1"
  G2="$(grpc_call --method GetEta --parcel PP-000050 --cancel-after-ms 200)" || true
  echo "$G2"

  echo
  echo "-- step 3: bounded poll (at most 10 x 0.5 s) for lab courier.cancelled >= 1 and courier aborted >= 1 --"
  i=0
  CANCELLED=""
  ABORTED=""
  while [ "$i" -lt 10 ]; do
    CANCELLED="$(lab_stat courier.cancelled || true)"
    ABORTED="$(courier_stat aborted || true)"
    if is_uint "$CANCELLED" && is_uint "$ABORTED" && [ "$CANCELLED" -ge 1 ] && [ "$ABORTED" -ge 1 ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  echo "after $i polls: lab courier.cancelled=${CANCELLED:-?} courier aborted=${ABORTED:-?}"

  echo
  echo "-- step 4: let every courier call of the gRPC part finish (inFlight 0), then reset the counters --"
  i=0
  while [ "$i" -lt 10 ]; do
    INFLIGHT="$(courier_stat inFlight || true)"
    if [ "$INFLIGHT" = "0" ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  echo "courier inFlight=${INFLIGHT:-?} after $i polls"
  courier_stats_reset || { echo "courier stats reset failed"; exit 1; }
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }

  echo
  echo "-- step 5: BASELINE (FLAWED, known defect 7): REST client aborts on MVC, 3 requests, abort after 300 ms, handler budget 5000 ms --"
  ABORT_OUT="$(run_lab abort --base "$BASE_URL" --requests 3 --abort-after-ms 300 --deadline-ms 5000)" || true
  echo "$ABORT_OUT"
  # The courier delay is 3 s, so the three courier answers are written about 3 s after the requests started. Poll (at most 12 x 0.5 s = 6 s)
  # until the courier has finished all three calls (completed + aborted >= 3) instead of sleeping a fixed time.
  i=0
  R_COMPLETED=""
  R_ABORTED=""
  while [ "$i" -lt 12 ]; do
    R_COMPLETED="$(courier_stat completed || true)"
    R_ABORTED="$(courier_stat aborted || true)"
    if is_uint "$R_COMPLETED" && is_uint "$R_ABORTED" && [ $((R_COMPLETED + R_ABORTED)) -ge 3 ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  R_CANCELLED="$(lab_stat courier.cancelled || true)"
  echo "after $i polls: courier completed=${R_COMPLETED:-?} aborted=${R_ABORTED:-?}   lab courier.cancelled=${R_CANCELLED:-?}"
  echo "PREDICTED (known defect 7): the MVC handlers wait for the courier although the clients are gone, so aborted stays 0 and cancelled stays 0."

  echo
  echo "-- restoring the courier delay (0 ms) --"
  ( courier_set_delay 0 ) || echo "could not reset the courier delay (the exit trap tries again)"

  echo
  echo "== Assertions =="
  assert_eq "gRPC GetEta with a 300 ms deadline" "DEADLINE_EXCEEDED" "$(kv "$G1" grpc_status)"
  assert_eq "gRPC GetEta cancelled by the client after 200 ms" "CANCELLED" "$(kv "$G2" grpc_status)"
  assert_ge "lab courier.cancelled counted the cancelled courier call" "1" "$CANCELLED"
  assert_ge "courier simulator saw an aborted exchange" "1" "$ABORTED"
  assert_eq "REST abort: the lab tool closed 3 sockets" "3" "$(kv "$ABORT_OUT" aborted)"
  assert_eq "documents a limitation (known defect 7): REST client abort on MVC leaves courier aborted at 0" "0" "$R_ABORTED"
  assert_eq "documents a limitation (known defect 7): REST client abort on MVC leaves lab courier.cancelled at 0" "0" "$R_CANCELLED"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-07
# Title            : Connection reuse: new connection per request vs keep-alive vs HTTP/2
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Every new TCP connection costs a handshake (and a TLS handshake on top when encrypted), a socket on the server and a slot in
#                    the accept queue. A partner integration that opens a fresh connection per call multiplies that cost by its call rate.
#                    Keep-alive (HTTP/1.1) and multiplexing (HTTP/2) reuse one connection for many requests. The number of distinct client
#                    ports the server saw is a cheap, deterministic proxy for "how many connections were opened".
# Prerequisites    : The application is running in its default mode with lab endpoints: bash scripts/start.sh --lab   (any runtime), Java 21
#                    (connbench lab tool), curl. Otherwise the scenario prints how to start it and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-07   or   bash scenarios/S04-07.sh)
# Commands         : for each mode h1-new, h1-keepalive, h2c: lab_stats_reset ;
#                    run_lab connbench --mode MODE --base $BASE_URL --requests 100 ; lab_stat connections.distinctRemotePorts
#                    (optional, only when the runtime was started with --tls: the three TLS modes; otherwise the note 'tls modes in S04-08')
# Configuration key to change : server.tomcat.keep-alive-timeout (5s), server.tomcat.max-keep-alive-requests (100), server.http2.enabled (true);
#                    the client side mode (--mode).
# Assertions       : 8 fixed assertions: per mode (h1-new, h1-keepalive, h2c) ok = 100 and errors = 0 (6); keepalive distinctRemotePorts >= 1 (1);
#                    h1-new distinctRemotePorts >= 10 x the keep-alive value (1). Timings are REPORT ONLY (no assertion on time).
# Predicted outcome (PREDICTED, not measured): all 300 requests answer 200. h1-new opens about one connection per request, so distinctRemotePorts is
#                    about 110 (100 measured requests plus the 10 warm-up requests the server also counts;the proxy can be lower when the operating system reuses a source port after the close, known defect 8);
#                    h1-keepalive uses one connection (or two when the server's 100-requests-per-connection limit is reached), h2c uses one
#                    connection: distinctRemotePorts 1 or 2. Timings: h1-new is expected to be the slowest per request, but the difference on
#                    loopback is small and noisy; no claim is made and nothing is asserted about it.
# Diagnostic hypotheses: errors in h1-new mean the accept queue or the ephemeral ports are exhausted (TIME_WAIT); a keep-alive port count near 100
#                    means the client did not really reuse the connection (the lab tool shares one HttpClient in this mode) or the server closes
#                    after every request; h2c ending with 100 ports means the upgrade failed and the client fell back to HTTP/1.1 per request
#                    (http_version_seen in the connbench output tells; check C-04).
# Fix              : keep one shared client (connection pool) per target, enable keep-alive and HTTP/2 end to end, and size the server's keep-alive
#                    timeout to the client's call pattern.
# Rollback         : n/a (read only; the lab stats counters are only reset); bash scripts/start.sh --lab restarts the default runtime.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 15 to 40 seconds (three benchmarks of 100 requests, plus the lab tools build on the first call).
# Production adaptation: pool connections in every client library, set idle timeouts below the load balancer's idle timeout, prefer HTTP/2 between
#                    gateway and service, and watch connection churn (new connections per second) as a first-class metric.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-07 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
OUT="$(result_file S04-07)"
status=0
# bench_mode <mode>: resets the lab counters, runs connbench in that mode with 100 requests and prints the output. Sets B_OUT (the connbench
# output) and B_PORTS (connections.distinctRemotePorts seen by the server during the run).
bench_mode() {
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }
  B_OUT="$(run_lab connbench --mode "$1" --base "$BASE_URL" --requests 100)" || true
  echo "$B_OUT"
  B_PORTS="$(lab_stat connections.distinctRemotePorts || true)"
  echo "server side: connections.distinctRemotePorts=${B_PORTS:-?}"
}
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-07 connection reuse (runtime $RUNTIME_MODE, base $BASE_URL) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- mode h1-new: a new TCP connection for every request --"
  bench_mode h1-new
  NEW_OUT="$B_OUT"; NEW_PORTS="$B_PORTS"

  echo
  echo "-- mode h1-keepalive: one HTTP/1.1 connection reused --"
  bench_mode h1-keepalive
  KA_OUT="$B_OUT"; KA_PORTS="$B_PORTS"

  echo
  echo "-- mode h2c: HTTP/2 over cleartext, one multiplexed connection --"
  bench_mode h2c
  H2_OUT="$B_OUT"; H2_PORTS="$B_PORTS"

  echo
  echo "-- REPORT ONLY (no assertion on time; microbenchmark caveats: known defect 9) --"
  for pair in "h1-new:$NEW_OUT" "h1-keepalive:$KA_OUT" "h2c:$H2_OUT"; do
    m="${pair%%:*}"
    o="${pair#*:}"
    echo "REPORT mode=$m elapsed_ms=$(kv "$o" elapsed_ms) p50_ms=$(kv "$o" p50_ms) p95_ms=$(kv "$o" p95_ms) throughput_per_s=$(kv "$o" throughput_per_s) http_version_seen=$(kv "$o" http_version_seen)"
  done

  if [ "${TLS_ENABLED:-false}" = "true" ]; then
    echo
    echo "-- optional: TLS comparison (the runtime was started with --tls), REPORT ONLY --"
    PEM=".run/tls/parcelpath-localhost.pem"
    for m in tls-h1-new tls-h1 tls-h2; do
      T_OUT="$(run_lab connbench --mode "$m" --base "$TLS_URL" --cacert "$PEM" --requests 100)" || true
      echo "REPORT mode=$m ok=$(kv "$T_OUT" ok) errors=$(kv "$T_OUT" errors) elapsed_ms=$(kv "$T_OUT" elapsed_ms) p50_ms=$(kv "$T_OUT" p50_ms) p95_ms=$(kv "$T_OUT" p95_ms)"
    done
  else
    echo "note tls modes in S04-08"
  fi

  # threshold for the h1-new proxy: 10 x the keep-alive value (0 when the keep-alive value is missing, which fails its own assertion)
  if is_uint "$KA_PORTS"; then THRESHOLD=$((10 * KA_PORTS)); else THRESHOLD=0; fi

  echo
  echo "== Assertions =="
  assert_eq "h1-new: ok" "100" "$(kv "$NEW_OUT" ok)"
  assert_eq "h1-new: errors" "0" "$(kv "$NEW_OUT" errors)"
  assert_eq "h1-keepalive: ok" "100" "$(kv "$KA_OUT" ok)"
  assert_eq "h1-keepalive: errors" "0" "$(kv "$KA_OUT" errors)"
  assert_eq "h2c: ok" "100" "$(kv "$H2_OUT" ok)"
  assert_eq "h2c: errors" "0" "$(kv "$H2_OUT" errors)"
  assert_ge "h1-keepalive: the server saw at least one client port" "1" "$KA_PORTS"
  assert_ge "h1-new opened at least 10 times more connections than keep-alive (distinctRemotePorts proxy)" "$THRESHOLD" "$NEW_PORTS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-08
# Title            : Local TLS
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac. The programmatic
#                    TLS connector, ALPN and the curl/openssl behaviour are UNVERIFIED (checks C-05, C-06, C-07).
# Business impact  : Tracking data and courier tokens must not cross a network in clear text. TLS gives confidentiality, integrity and server
#                    authentication, but only if clients really verify the certificate: a client that skips verification "to make it work" gets
#                    the encryption without the authentication. This scenario shows what a correct client sees (trust the PEM explicitly), what
#                    a client without the trust anchor sees (a verification failure, not a silent success) and that plain HTTP to the TLS port is
#                    not served. It also measures what the handshake costs (REPORT ONLY).
# Prerequisites    : Java 21, a JDK with keytool, curl, optional openssl, Maven (first build), ports 20401, 20402, 20403, 20405 free. The scenario
#                    creates the local keystore with bash scripts/tls-setup.sh when .run/tls/keystore.p12 is missing (non-destructive: an existing
#                    keystore is kept), RESTARTS the application with 'bash scripts/start.sh --lab --tls' and restores the default runtime
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C. The keystore password stays in .run/tls/keystore.pass
#                    and is never printed or passed on a command line.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-08   or   bash scenarios/S04-08.sh)
# Commands         : bash scripts/tls-setup.sh (only when the keystore is missing) ; restart_runtime --lab --tls ;
#                    curl --cacert .run/tls/parcelpath-localhost.pem https://localhost:20403/api/v1/parcels/PP-000001/tracking
#                    curl https://localhost:20403/...   (no trust anchor: the exit code must be non-zero, PREDICTED 60)
#                    curl http://127.0.0.1:20403/...    (plain HTTP to the TLS port)
#                    curl --http2 --cacert ... -w '%{http_version}'   (ALPN)
#                    openssl s_client -connect localhost:20403 -tls1_1   (only when the local openssl supports the flag)
#                    run_lab connbench --mode tls-h1-new|tls-h1|tls-h2 --base https://localhost:20403 --cacert PEM --requests 100
#                    run_lab connbench --mode h1-new --base $BASE_URL --requests 100   (cleartext reference, REPORT ONLY)
# Configuration key to change : parcelpath.tls.enabled / port / keystore-path / key-alias, the PB_TLS_KEYSTORE_PASSWORD environment variable
#                    (generated by start.sh, never written to a file of the project), the enabled protocols (TLS 1.3 and 1.2) of the connector.
# Assertions       : 10 fixed assertions plus 1 conditional: HTTPS with the PEM answers 200 (1); curl without the PEM fails (non-zero exit) (1);
#                    plain HTTP to 20403 is not answered with 200 (1); the negotiated HTTP version is one of 2 or 1.1 (1); connbench tls-h1-new,
#                    tls-h1 and tls-h2 each ok = 100 and errors = 0 (6); conditional: when the local openssl supports -tls1_1, the TLS 1.1
#                    handshake does not complete (1; otherwise a note says it was skipped). Timings are REPORT ONLY.
# Predicted outcome (PREDICTED, not measured): the PEM-trusting request answers 200; without --cacert curl exits with 60 (certificate not trusted,
#                    self-signed); plain HTTP to the TLS port gets no valid answer (connection closed, or a 400 from the TLS-aware connector);
#                    '%{http_version}' prints 2 because the connector offers ALPN h2 (asserted as one of 2 or 1.1 because curl builds differ);
#                    the TLS 1.1 handshake fails (only TLS 1.3 and 1.2 are enabled). The three TLS benchmarks complete with 100 ok. Handshake cost:
#                    tls-h1-new is expected to be clearly slower per request than cleartext h1-new, tls-h1 and tls-h2 close to cleartext keep-alive;
#                    on loopback the numbers are small and noisy, so nothing is asserted about them.
# Diagnostic hypotheses: curl exit 35 or 56 means the connector is not speaking TLS (check the connector config and .run/logs/tracking.log);
#                    exit 60 for the request WITH --cacert means the PEM does not match the keystore certificate or the SAN lacks localhost
#                    (recreate with scripts/tls-setup.sh after removing .run/tls); http_version 1.1 means ALPN h2 is not offered (check C-05);
#                    an expired certificate (30 days validity) shows as exit 60 with 'certificate has expired' in curl's message.
# Fix              : trust the certificate through a PEM or truststore (never --insecure / -k), keep certificates short-lived and rotate them,
#                    enable only TLS 1.2 and 1.3, offer h2 through ALPN.
# Rollback         : bash scripts/start.sh --lab (the default runtime without TLS); delete .run/tls to create a fresh keystore.
# Cleanup          : the trap restores the default runtime (restore_default_runtime). The keystore stays in .run/tls (mode 700 and 600).
# Expected runtime (ESTIMATE): 1 to 3 minutes (one keystore creation when missing, two application starts, three benchmarks).
# Production adaptation: certificates from a real CA with automated renewal (ACME or an internal PKI), TLS terminated at a managed edge or by the
#                    service with a secret store for the key, HSTS for browsers, mutual TLS for service-to-service calls, and an expiry alert.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
OUT="$(result_file S04-08)"
status=0
PEM=".run/tls/parcelpath-localhost.pem"
{
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-08 local TLS =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: keystore (created only when missing) and restart with --tls --"
  if [ ! -f .run/tls/keystore.p12 ]; then
    echo "keystore missing: running bash scripts/tls-setup.sh"
    bash scripts/tls-setup.sh || { echo "tls-setup.sh failed"; exit 1; }
  else
    echo "keystore exists: kept as it is"
  fi
  if [ ! -f "$PEM" ]; then echo "certificate PEM missing: $PEM"; exit 1; fi
  RESTARTED=1
  restart_runtime --lab --tls || { echo "restart_runtime --lab --tls failed"; exit 1; }
  refresh_urls
  echo "runtime mode: $RUNTIME_MODE   cleartext base: $BASE_URL   TLS base: $TLS_URL"
  TRACK_PATH="/api/v1/parcels/PP-000001/tracking"

  echo
  echo "-- step 2: HTTPS with the certificate PEM as the trust anchor --"
  http_call GET "$TLS_URL$TRACK_PATH" --cacert "$PEM"
  T_CODE="$HTTP_CODE"
  echo "https with --cacert: HTTP $T_CODE $HTTP_BODY"

  echo
  echo "-- step 3: HTTPS without a trust anchor (curl must refuse; no -k) --"
  # http_call records curl's exit status in HTTP_CURL_EXIT (and HTTP_CODE 000 when no HTTP answer came back)
  http_call GET "$TLS_URL$TRACK_PATH" --max-time 10
  NOCA_RC="$HTTP_CURL_EXIT"
  echo "curl without --cacert: exit code $NOCA_RC (HTTP code $HTTP_CODE)"
  echo "PREDICTED: exit code 60 (certificate not trusted)"

  echo
  echo "-- step 4: plain HTTP to the TLS port --"
  http_call GET "http://127.0.0.1:$TLS_PORT$TRACK_PATH" --max-time 10
  PLAIN_CODE="$HTTP_CODE"
  echo "plain http to $TLS_PORT: HTTP $PLAIN_CODE (000 means no valid HTTP answer; curl exit $HTTP_CURL_EXIT)"

  echo
  echo "-- step 5: ALPN, the negotiated HTTP version --"
  HTTP_VER="$(curl --http2 --cacert "$PEM" -sS -o /dev/null -w '%{http_version}' --max-time 10 "$TLS_URL$TRACK_PATH" 2>/dev/null)" || true
  echo "negotiated http version: ${HTTP_VER:-none}"
  echo "PREDICTED: 2 (ALPN h2)"

  echo
  echo "-- step 6: TLS 1.1 must be refused (only when the local openssl supports the flag) --"
  TLS11_CHECKED="no"
  TLS11_OUT=""
  OPENSSL_HELP=""
  if command -v openssl >/dev/null 2>&1; then OPENSSL_HELP="$(openssl s_client -help 2>&1 || true)"; fi
  # (the help text is captured first: 'openssl ... | grep -q' can end with SIGPIPE, which pipefail would turn into a false negative)
  case "$OPENSSL_HELP" in
    *-tls1_1*) TLS11_SUPPORTED="yes" ;;
    *) TLS11_SUPPORTED="no" ;;
  esac
  if [ "$TLS11_SUPPORTED" = "yes" ]; then
    TLS11_CHECKED="yes"
    TLS11_OUT="$(openssl s_client -connect localhost:20403 -tls1_1 </dev/null 2>&1)" || true
    echo "openssl s_client -tls1_1 finished; output below is truncated to the lines that matter"
    printf '%s\n' "$TLS11_OUT" | grep -E -i 'protocol|cipher|alert|error|handshake' | head -n 6 || true
  else
    echo "note openssl is missing or does not support -tls1_1: the TLS 1.1 check is skipped"
  fi

  echo
  echo "-- step 7: connection benchmarks (REPORT ONLY for time; ok and errors are asserted) --"
  C1="$(run_lab connbench --mode tls-h1-new --base "$TLS_URL" --cacert "$PEM" --requests 100)" || true
  echo "$C1"
  C2="$(run_lab connbench --mode tls-h1 --base "$TLS_URL" --cacert "$PEM" --requests 100)" || true
  echo "$C2"
  C3="$(run_lab connbench --mode tls-h2 --base "$TLS_URL" --cacert "$PEM" --requests 100)" || true
  echo "$C3"
  C0="$(run_lab connbench --mode h1-new --base "$BASE_URL" --requests 100)" || true
  echo "$C0"
  for pair in "cleartext-h1-new:$C0" "tls-h1-new:$C1" "tls-h1:$C2" "tls-h2:$C3"; do
    m="${pair%%:*}"
    o="${pair#*:}"
    echo "REPORT mode=$m elapsed_ms=$(kv "$o" elapsed_ms) p50_ms=$(kv "$o" p50_ms) p95_ms=$(kv "$o" p95_ms) throughput_per_s=$(kv "$o" throughput_per_s) http_version_seen=$(kv "$o" http_version_seen)"
  done

  echo
  echo "== Assertions =="
  assert_eq "https with the certificate PEM answers 200" "200" "$T_CODE"
  assert_ne "curl without the PEM fails certificate verification (exit code is not 0)" "0" "$NOCA_RC"
  assert_ne "plain HTTP to the TLS port is not answered with 200" "200" "${PLAIN_CODE:-}"
  assert_one_of "ALPN: the negotiated HTTP version is 2 or 1.1" "2 1.1" "${HTTP_VER:-}"
  assert_eq "tls-h1-new: ok" "100" "$(kv "$C1" ok)"
  assert_eq "tls-h1-new: errors" "0" "$(kv "$C1" errors)"
  assert_eq "tls-h1: ok" "100" "$(kv "$C2" ok)"
  assert_eq "tls-h1: errors" "0" "$(kv "$C2" errors)"
  assert_eq "tls-h2: ok" "100" "$(kv "$C3" ok)"
  assert_eq "tls-h2: errors" "0" "$(kv "$C3" errors)"
  if [ "$TLS11_CHECKED" = "yes" ]; then
    # a failed handshake prints a TLS alert or 'Cipher is (NONE)' / 'Cipher : 0000'; a completed one prints a real cipher name. (The 'Protocol'
    # line is NOT used: openssl prints the requested version there even when the handshake failed.)
    assert_contains "TLS 1.1 handshake does not complete (alert or no cipher in the openssl output)" "$TLS11_OUT" '[Aa]lert|\(NONE\)|: 0000|[Ff]ailure|no protocols|[Uu]nsupported|wrong version'
  fi
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-09
# Title            : REST vs gRPC overhead
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : "gRPC is faster than REST" is repeated everywhere and is only half true. What is robustly true is smaller payloads (binary
#                    protobuf instead of text JSON) and cheaper parsing; what depends on the setup is latency, because connection reuse, TLS
#                    and the work behind the endpoint usually dominate. Before a partner is asked to migrate, the team needs a measurement of its
#                    own payloads and its own call pattern, and the confirmation that both protocols answer the same thing.
# Prerequisites    : The application is running in its default mode: bash scripts/start.sh   (lab mode is fine too). Runtime mvc-platform or
#                    mvc-virtual (gRPC exists only in tracking-mvc), Java 21 (lab tools), curl. Otherwise the scenario prints how to start it
#                    and exits with status 2.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-09   or   bash scenarios/S04-09.sh)
# Commands         : run_lab parity --rest $BASE_URL --grpc $GRPC_TARGET --parcels 100
#                    run_lab serbench --events 20                       (bytes of the same 20-event history as JSON and as protobuf, REPORT of ns/op)
#                    run_lab grpcbench --target $GRPC_TARGET --mode reuse --requests 200        (one channel for all calls)
#                    run_lab grpcbench --target $GRPC_TARGET --mode new-channel --requests 200  (a new channel, hence a new connection, per call)
#                    run_lab connbench --mode h1-keepalive --base $BASE_URL --requests 200      (the REST counterpart: one reused connection)
# Configuration key to change : parcelpath.grpc.enabled / port / max-inbound-message-bytes, server.tomcat.keep-alive-timeout; the client side
#                    mode (--mode) and request count.
# Assertions       : 9 fixed assertions: parity_ok (1); serbench protobuf_bytes strictly smaller than json_bytes (1); grpcbench reuse and new-channel
#                    each ok = 200 and errors = 0 (4); connbench h1-keepalive ok = 200 and errors = 0 (2); the same-result rule: tracking and history
#                    mismatches both 0 (1, from the parity run). Latencies, throughput and ns/op are REPORT ONLY (no assertion on time).
# Predicted outcome (PREDICTED, not measured): the parity run reports no mismatch; the protobuf encoding of 20 events is clearly smaller than the JSON
#                    encoding (field names are numbers on the wire, enums are varints); both protocols serve 200 calls without error. Latency: gRPC
#                    with a reused channel and REST with keep-alive are expected to be in the same range on loopback; a gRPC channel created per call
#                    is expected to be slower than both (connection and HTTP/2 setup per call). Gzip narrows the size gap (reported as json_gzip_bytes
#                    and protobuf_gzip_bytes). All timings are indicative only (microbenchmark caveats, known defect 9).
# Diagnostic hypotheses: protobuf_bytes >= json_bytes means the benchmark compares the wrong objects (for example an empty history) or the JSON was
#                    minified differently from production; errors in new-channel mean the process ran out of ephemeral ports or the server
#                    limits concurrent connections; a mismatch in parity means the adapters diverged (see S04-01).
# Fix              : n/a (a measurement scenario). The remedy for slow clients is connection reuse and deadlines, not a protocol switch.
# Rollback         : n/a (read only); the lab counters are not touched.
# Cleanup          : no application restart, nothing left running by the scenario. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): about 30 to 90 seconds (the serialization loop of 20000 iterations, 600 calls, the lab tools build on the first call).
# Production adaptation: benchmark with JMH or a load tool against production-shaped payloads and a realistic network, include TLS and the
#                    gateway, compare p99 not the average, and decide on the contract and tooling benefits (schema, codegen, streaming), not on
#                    a loopback microbenchmark.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-09 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh      then run this scenario again" >&2
  exit 2
fi
require_runtime mvc-platform mvc-virtual
OUT="$(result_file S04-09)"
status=0
{
  scenario_cleanup() { kill_background_jobs; }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-09 REST versus gRPC overhead (runtime $RUNTIME_MODE) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced. Timings are REPORT ONLY."

  echo
  echo "-- step 1: parity (both protocols return the same result) --"
  PARITY="$(run_lab parity --rest "$BASE_URL" --grpc "$GRPC_TARGET" --parcels 100)" || true
  echo "$PARITY"

  echo
  echo "-- step 2: serialization size of a 20-event history --"
  SER="$(run_lab serbench --events 20)" || true
  echo "$SER"
  JSON_BYTES="$(kv "$SER" json_bytes)"
  PROTO_BYTES="$(kv "$SER" protobuf_bytes)"
  if is_uint "$JSON_BYTES"; then JSON_LIMIT="$JSON_BYTES"; else JSON_LIMIT=0; fi

  echo
  echo "-- step 3: gRPC with one reused channel, gRPC with a new channel per call, REST with keep-alive (200 calls each) --"
  GR="$(run_lab grpcbench --target "$GRPC_TARGET" --mode reuse --requests 200)" || true
  echo "$GR"
  GN="$(run_lab grpcbench --target "$GRPC_TARGET" --mode new-channel --requests 200)" || true
  echo "$GN"
  RK="$(run_lab connbench --mode h1-keepalive --base "$BASE_URL" --requests 200)" || true
  echo "$RK"

  echo
  echo "-- REPORT ONLY (no assertion on time; known defect 9: not JMH, warm-up and GC apply) --"
  echo "REPORT serialization json_bytes=$JSON_BYTES protobuf_bytes=$PROTO_BYTES json_gzip_bytes=$(kv "$SER" json_gzip_bytes) protobuf_gzip_bytes=$(kv "$SER" protobuf_gzip_bytes) json_ns_per_op=$(kv "$SER" json_ns_per_op) protobuf_ns_per_op=$(kv "$SER" protobuf_ns_per_op)"
  echo "REPORT grpc-reuse       p50_ms=$(kv "$GR" p50_ms) p95_ms=$(kv "$GR" p95_ms) throughput_per_s=$(kv "$GR" throughput_per_s) elapsed_ms=$(kv "$GR" elapsed_ms)"
  echo "REPORT grpc-new-channel p50_ms=$(kv "$GN" p50_ms) p95_ms=$(kv "$GN" p95_ms) throughput_per_s=$(kv "$GN" throughput_per_s) elapsed_ms=$(kv "$GN" elapsed_ms)"
  echo "REPORT rest-keepalive   p50_ms=$(kv "$RK" p50_ms) p95_ms=$(kv "$RK" p95_ms) throughput_per_s=$(kv "$RK" throughput_per_s) elapsed_ms=$(kv "$RK" elapsed_ms)"

  echo
  echo "== Assertions =="
  assert_eq "parity: parity_ok" "true" "$(kv "$PARITY" parity_ok)"
  assert_lt "payload size: protobuf_bytes is strictly smaller than json_bytes" "$JSON_LIMIT" "$PROTO_BYTES"
  assert_eq "grpc reuse: ok" "200" "$(kv "$GR" ok)"
  assert_eq "grpc reuse: errors" "0" "$(kv "$GR" errors)"
  assert_eq "grpc new-channel: ok" "200" "$(kv "$GN" ok)"
  assert_eq "grpc new-channel: errors" "0" "$(kv "$GN" errors)"
  assert_eq "rest keep-alive: ok" "200" "$(kv "$RK" ok)"
  assert_eq "rest keep-alive: errors" "0" "$(kv "$RK" errors)"
  assert_eq "same result rule: tracking and history mismatches are both 0" "0:0" "$(kv "$PARITY" tracking_mismatches):$(kv "$PARITY" history_mismatches)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-10
# Title            : Thread models under a slow courier: platform vs virtual vs WebFlux
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac. Virtual-thread
#                    activation through the Boot property and the WebFlux thread names are UNVERIFIED (checks C-08, C-13, C-20).
# Business impact  : A service that waits on a slow dependency spends most of its time idle. With one platform thread per request the thread
#                    pool is the capacity limit (20 threads and a 500 ms dependency allow about 40 requests per second, however fast the CPU
#                    is); virtual threads and a non-blocking stack make waiting cheap, so the same 60 simultaneous callers are served in about
#                    one wait instead of three. None of them adds capacity to the slow dependency itself: the courier still sees every call.
#                    The scenario puts numbers next to that sentence (REPORT ONLY) and asserts only what is deterministic.
# Prerequisites    : Java 21, Maven (first build), curl, ports 20401, 20402, 20404, 20405 free. The scenario RESTARTS the application three times
#                    (mvc-platform with 20 Tomcat threads, mvc-virtual, reactive; courier delay 500 ms each time) and restores the default runtime
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-10   or   bash scenarios/S04-10.sh)
# Commands         : restart_runtime --lab --tomcat-threads 20 --courier-delay-ms 500                       (mvc-platform)
#                    restart_runtime --lab --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500 (mvc-virtual)
#                    restart_runtime --lab --runtime reactive --courier-delay-ms 500                         (WebFlux; no Tomcat flag)
#                    for each: lab_stats_reset ; run_lab slowload --base $BASE_URL --requests 60 --concurrency 60 --deadline-ms 2000 ;
#                    lab_stat requests.maxInFlight, threads.distinctHandlerThreads, threads.virtualHandlerThreads
# Configuration key to change : server.tomcat.threads.max (start.sh --tomcat-threads), spring.threads.virtual.enabled (start.sh --runtime mvc-virtual),
#                    the runtime itself (tracking-reactive), the courier delay (--courier-delay-ms), the request deadline (--deadline-ms).
# Assertions       : 9 fixed assertions: per runtime (mvc-platform, mvc-virtual, reactive) ok_200 = 60 and errors = 0 (6); reactive distinct handler
#                    threads <= max(4, CPU cores) (1); mvc-virtual virtual handler threads >= 1 (1); mvc-platform distinct handler threads <= 20 (1).
#                    Durations, percentiles and maxInFlight are REPORT ONLY.
# Predicted outcome (PREDICTED, not measured): every request answers 200 in every runtime (the 2000 ms budget starts when a handler starts, so
#                    requests waiting for a Tomcat thread do not consume it). mvc-platform: at most 20 requests are in the handler at once
#                    (maxInFlight about 20), the 60 requests need about three waves of 500 ms, elapsed about 1.5 to 2 s, distinct handler threads
#                    up to 20. mvc-virtual: maxInFlight about 60, elapsed about 0.6 to 1 s, handler threads are virtual (virtualHandlerThreads >= 1,
#                    one per request, so the distinct count can approach 60). reactive: maxInFlight about 60, elapsed about 0.6 to 1 s, a handful
#                    of reactor-http threads (about the number of CPU cores, at most max(4, cores) asserted). The courier receives 60 calls in each run.
# Diagnostic hypotheses: platform elapsed about 0.5 s means the Tomcat thread flag was not applied (check /lab/config tomcatMaxThreads); virtual
#                    elapsed about 1.5 s or virtualHandlerThreads 0 means the property did not switch the Tomcat executor (C-08); reactive
#                    distinct threads above the core count or an elapsed time of about 1.5 s means something blocks an event-loop thread (a Thread.sleep or a
#                    blocking client inside a handler); 503 busy answers mean the accept queue overflowed (not expected at concurrency 60).
# Fix              : size thread pools from the dependency's latency and capacity (Little's law: threads = rate x latency), prefer virtual threads
#                    or a non-blocking stack for waiting-heavy services, and bound concurrent calls to the slow dependency with a bulkhead.
# Rollback         : bash scripts/start.sh --lab (the default runtime); bash scripts/courier.sh delay 0 resets the simulator delay while running.
# Cleanup          : the trap kills background jobs and restores the default runtime (restore_default_runtime). Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 2 to 5 minutes (three application starts of 20 to 60 seconds, three load runs of a few seconds each).
# Production adaptation: virtual threads remove the thread pool as the bottleneck but not the dependency, a connection pool, a database or memory;
#                    always add timeouts, per-dependency concurrency limits and load shedding, and load test with the real dependency latencies.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
need_cmd java
OUT="$(result_file S04-10)"
status=0
# measure <tag>: restarts nothing; resets the lab counters, runs slowload against $BASE_URL, reads the thread and in-flight gauges and prints
# them. Sets M_OUT (slowload output), M_MAX_INFLIGHT, M_DISTINCT and M_VIRTUAL. The asserts of ok_200 and errors are made by the caller.
measure() {
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }
  M_OUT="$(run_lab slowload --base "$BASE_URL" --requests 60 --concurrency 60 --deadline-ms 2000)" || true
  echo "$M_OUT"
  M_MAX_INFLIGHT="$(lab_stat requests.maxInFlight || true)"
  M_DISTINCT="$(lab_stat threads.distinctHandlerThreads || true)"
  M_VIRTUAL="$(lab_stat threads.virtualHandlerThreads || true)"
  echo "REPORT $1 p50_ms=$(kv "$M_OUT" p50_ms) p95_ms=$(kv "$M_OUT" p95_ms) elapsed_ms=$(kv "$M_OUT" elapsed_ms) maxInFlight=${M_MAX_INFLIGHT:-?} distinctHandlerThreads=${M_DISTINCT:-?} virtualHandlerThreads=${M_VIRTUAL:-?}"
}
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-10 thread models under a slow courier (60 requests, concurrency 60, courier delay 500 ms) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced. Durations are REPORT ONLY."
  RESTARTED=1

  echo
  echo "-- runtime 1 of 3: mvc-platform with 20 Tomcat threads --"
  restart_runtime --lab --tomcat-threads 20 --courier-delay-ms 500 || { echo "restart of mvc-platform failed"; exit 1; }
  refresh_urls
  echo "mode: $RUNTIME_MODE   base: $BASE_URL"
  measure mvc-platform
  P_OUT="$M_OUT"; P_MAX="$M_MAX_INFLIGHT"; P_DISTINCT="$M_DISTINCT"

  echo
  echo "-- runtime 2 of 3: mvc-virtual (virtual threads) --"
  restart_runtime --lab --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500 || { echo "restart of mvc-virtual failed"; exit 1; }
  refresh_urls
  echo "mode: $RUNTIME_MODE   base: $BASE_URL"
  measure mvc-virtual
  V_OUT="$M_OUT"; V_MAX="$M_MAX_INFLIGHT"; V_VIRTUAL="$M_VIRTUAL"

  echo
  echo "-- runtime 3 of 3: reactive (WebFlux, non-blocking courier client) --"
  restart_runtime --lab --runtime reactive --courier-delay-ms 500 || { echo "restart of reactive failed"; exit 1; }
  refresh_urls
  echo "mode: $RUNTIME_MODE   base: $BASE_URL"
  measure reactive
  R_OUT="$M_OUT"; R_MAX="$M_MAX_INFLIGHT"; R_DISTINCT="$M_DISTINCT"

  echo
  echo "-- the courier saw every call in every runtime: no extra capacity was created behind the slow dependency --"
  echo "PREDICTED: platform, virtual and reactive all send 60 calls to the courier; they only differ in how long the callers waited."

  echo
  echo "== Assertions =="
  assert_eq "mvc-platform: ok_200" "60" "$(kv "$P_OUT" ok_200)"
  assert_eq "mvc-platform: errors" "0" "$(kv "$P_OUT" errors)"
  assert_eq "mvc-virtual: ok_200" "60" "$(kv "$V_OUT" ok_200)"
  assert_eq "mvc-virtual: errors" "0" "$(kv "$V_OUT" errors)"
  assert_eq "reactive: ok_200" "60" "$(kv "$R_OUT" ok_200)"
  assert_eq "reactive: errors" "0" "$(kv "$R_OUT" errors)"
  assert_le "mvc-platform: distinct handler threads do not exceed the 20 Tomcat threads" "20" "$P_DISTINCT"
  assert_ge "mvc-virtual: at least one handler ran on a virtual thread" "1" "$V_VIRTUAL"
  # The event-loop bound is the number of CPU cores (at least 4): a larger fixed number would fail on small machines, a smaller one on big ones.
  CORES="$( (getconf _NPROCESSORS_ONLN 2>/dev/null || nproc 2>/dev/null || echo 16) | head -n 1)"
  case "$CORES" in ''|*[!0-9]*) CORES=16 ;; esac
  [ "$CORES" -ge 4 ] || CORES=4
  assert_le "reactive: at most $CORES distinct handler threads (about one per CPU core: event loop, not thread per request)" "$CORES" "$R_DISTINCT"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-11.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-11
# Title            : Backward-compatible contract evolution
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : Partners integrate against the response shape, not against your source code. Adding a field must never break them; renaming or
#                    removing one does. Consumer-driven contracts record the fields each partner really depends on, so the producing team can
#                    change everything else freely and finds out BEFORE release when a change would break a consumer. The same service runs in
#                    two runtimes (MVC and WebFlux): both must satisfy the same contracts.
# Prerequisites    : The application is running with lab endpoints (the scenario restarts it into the reactive runtime and back): bash scripts/start.sh --lab
#                    Java 21 (contract lab tool), curl, the folder contracts/ (consumer-v1-tracking.json, consumer-v1-history.json). Maven only for the
#                    optional unit-test step. Otherwise the scenario prints how to start it and exits with status 2. The scenario RESTARTS the application
#                    once (--runtime reactive) and restores the default runtime (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C.
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-11   or   bash scenarios/S04-11.sh [--with-tests])
# Commands         : run_lab contract --base $BASE_URL --contracts contracts            (runtime 1: the one that is running, normally mvc-platform)
#                    run_lab contract --base $BASE_URL --contracts contracts --mutate   (renames status to state in the actual response: must be detected)
#                    restart_runtime --lab --runtime reactive ; the same two commands against the reactive runtime ;
#                    optional, only with the argument --with-tests (off by default because it runs Maven): bash scripts/test.sh --module core
#                    (the unit tests of the contract checker and of additive evolution; the proto unknown-field tolerance is covered by the gRPC
#                    contract tests, bash scripts/test.sh --module grpc-contract)
# Configuration key to change : contracts/consumer-v1-*.json (what the consumers depend on), the response records in core (EventView, TrackingView,
#                    HistoryPage), contracts/openapi-v1.yaml. The additive v1.1 fields (courierId, estimatedDelivery, weightGrams) are NOT in the contracts.
# Assertions       : 8 fixed assertions plus 1 conditional: per runtime (default, reactive): checks >= 1, failures = 0, contract_ok = true,
#                    mutation_detected = true (8); conditional (only with --with-tests): the core unit tests exit with 0 (1).
# Predicted outcome (PREDICTED, not measured): both runtimes satisfy both consumer contracts (failures 0, contract_ok true) although their responses
#                    carry extra fields the consumers never asked for (tolerant reader); the mutated response (status renamed to state) is
#                    reported as a violation in both runtimes (mutation_detected true), which proves that the checker can fail.
# Diagnostic hypotheses: failures > 0 with a text naming a field means a response lost or renamed a required field or changed its type (read the
#                    'failure=' lines of the tool output); mutation_detected false means the checker is too lax (for example it only checks
#                    presence of the object, not of its fields); a difference between the two runtimes means the WebFlux adapter serializes a
#                    record differently (property order is not part of the contract, null handling is).
# Fix              : evolve additively (new optional fields, new endpoints, new enum values announced in advance), never rename or retype in v1,
#                    and run the consumer contracts of every known partner in the producer's build.
# Rollback         : n/a (read only); the application is restored to the default runtime by the trap.
# Cleanup          : the trap restores the default runtime (restore_default_runtime) and kills background jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 2 minutes without --with-tests (one application restart); 3 to 6 minutes with it (Maven).
# Production adaptation: publish the consumer contracts from each partner (Pact-style) to a broker, verify them in the provider's pipeline, document a
#                    deprecation window for any breaking change, and version the API (v2) instead of mutating v1.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

WITH_TESTS=0
for arg in "$@"; do
  case "$arg" in
    --with-tests) WITH_TESTS=1 ;;
    *) echo "S04-11: unknown argument '$arg' (only --with-tests is supported)" >&2; exit 2 ;;
  esac
done
need_cmd curl
need_cmd java
refresh_urls
if ! wait_ready 10; then
  echo "S04-11 precondition failed: the application is not reachable at $BASE_URL." >&2
  echo "  start it with:  bash scripts/start.sh --lab      then run this scenario again" >&2
  exit 2
fi
require_lab
if [ ! -f contracts/consumer-v1-tracking.json ] || [ ! -f contracts/consumer-v1-history.json ]; then
  echo "S04-11 precondition failed: contracts/consumer-v1-tracking.json or contracts/consumer-v1-history.json is missing." >&2
  exit 2
fi
OUT="$(result_file S04-11)"
status=0
CONTRACTS_DIR="$(pwd)/contracts"
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit), which must not end this trap early
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-11 backward-compatible contract evolution =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- runtime 1: $RUNTIME_MODE (the runtime that was running) --"
  MODE1="$RUNTIME_MODE"
  C1="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR")" || true
  echo "$C1"
  M1="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR" --mutate)" || true
  echo "$M1"

  echo
  echo "-- runtime 2: reactive (restart) --"
  RESTARTED=1
  restart_runtime --lab --runtime reactive || { echo "restart_runtime --lab --runtime reactive failed"; exit 1; }
  refresh_urls
  MODE2="$RUNTIME_MODE"
  echo "mode: $MODE2   base: $BASE_URL"
  C2="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR")" || true
  echo "$C2"
  M2="$(run_lab contract --base "$BASE_URL" --contracts "$CONTRACTS_DIR" --mutate)" || true
  echo "$M2"

  TESTS_RC=""
  if [ "$WITH_TESTS" = "1" ]; then
    echo
    echo "-- optional: unit tests of the core module (contract checker, additive evolution); runs Maven --"
    TESTS_RC=0
    bash scripts/test.sh --module core || TESTS_RC=$?
    echo "scripts/test.sh --module core exit code: $TESTS_RC"
  else
    echo
    echo "note unit tests skipped: pass --with-tests to run bash scripts/test.sh --module core (needs Maven)"
  fi

  echo
  echo "== Assertions =="
  assert_ge "runtime 1 ($MODE1): the contract run evaluated at least one check" "1" "$(kv "$C1" checks)"
  assert_eq "runtime 1 ($MODE1): failures" "0" "$(kv "$C1" failures)"
  assert_eq "runtime 1 ($MODE1): contract_ok" "true" "$(kv "$C1" contract_ok)"
  assert_eq "runtime 1 ($MODE1): the breaking mutation (status renamed to state) is detected" "true" "$(kv "$M1" mutation_detected)"
  assert_ge "runtime 2 ($MODE2): the contract run evaluated at least one check" "1" "$(kv "$C2" checks)"
  assert_eq "runtime 2 ($MODE2): failures" "0" "$(kv "$C2" failures)"
  assert_eq "runtime 2 ($MODE2): contract_ok" "true" "$(kv "$C2" contract_ok)"
  assert_eq "runtime 2 ($MODE2): the breaking mutation (status renamed to state) is detected" "true" "$(kv "$M2" mutation_detected)"
  if [ "$WITH_TESTS" = "1" ]; then
    assert_eq "core unit tests (contract checker, additive evolution) pass" "0" "$TESTS_RC"
  fi
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S04-12.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S04-12
# Title            : Courier outage and recovery
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run on the Mac.
# Business impact  : The ETA depends on a separate planning service that WILL be down sometimes. The tracking API must degrade, not collapse:
#                    the ETA answers a fast, honest 502 courier_unavailable, while the core features (tracking, history) keep working, and the ETA
#                    comes back by itself when the dependency returns. The second half of the scenario shows the other kind of outage: the
#                    application itself restarts and, because state lives only in memory (ADR-002, known defect 1), a courier event accepted
#                    before the restart is gone. That is acceptable for a lab and a serious defect for a product.
# Prerequisites    : Java 21, Maven (first build), curl, ports 20401 (or 20404), 20402, 20405 free, and the courier token that start.sh generates.
#                    The scenario RESTARTS the application itself (bash scripts/start.sh --lab, twice) and restores the default runtime
#                    (bash scripts/start.sh --lab) at the end, also on failure or Ctrl-C. The courier simulator is stopped and started by the scenario
#                    (bash scripts/courier.sh stop, then start).
# Working directory: week-04   (run: bash scripts/run-scenario.sh S04-12   or   bash scenarios/S04-12.sh)
# Commands         : restart_runtime --lab ; lab_stats_reset ; bash scripts/courier.sh stop ;
#                    GET eta of PP-000050 (HTTP_TIME_MS), tracking and history of PP-000050, lab_stat courier.unavailable ;
#                    bash scripts/courier.sh start ; GET eta again (bounded retry, at most 10 x 0.5 s) ;
#                    courier_event PP-000030 IN_TRANSIT (201, eventCount 2) ; restart_runtime --lab ; tracking of PP-000030 (eventCount back to 1)
# Configuration key to change : parcelpath.courier.base-url, parcelpath.courier.connect-timeout-ms (200), parcelpath.deadline.* ;
#                    the in-memory store is ADR-002 (a durable store is the fix for the second half).
# Assertions       : 12 fixed assertions: outage: ETA answers 502, error code courier_unavailable, ETA in under 1000 ms, tracking 200, history 200,
#                    lab courier.unavailable >= 1 (6); recovery: ETA answers 200 within the bounded retry, etaMinutes 35 (2); restart: the event was
#                    accepted (201) and eventCount was 2, after the restart eventCount is 1 again and PP-000030 is CREATED again (4).
# Predicted outcome (PREDICTED, not measured): with the simulator stopped the connection is refused immediately, so the ETA answers 502
#                    courier_unavailable in a few milliseconds (well under 1 s), while tracking and history are unaffected (200) and the lab counter
#                    courier.unavailable is at least 1. After the simulator is started again the next ETA answers 200 with etaMinutes 35 (15 +
#                    (50 * 7) % 165); no restart of the application is needed (the HttpClient opens a new connection per attempt). After the
#                    application restart the fixture is re-created: PP-000030 is CREATED with 1 event again, the accepted event is lost.
# Diagnostic hypotheses: a 504 instead of 502 means the connection attempt hung instead of being refused (a firewall drop or a wrong host; the
#                    connect timeout of 200 ms then decides); a 502 that persists after the courier restarted means the ETA path caches a failure
#                    or the simulator did not come back (bash scripts/courier.sh stats); a surviving event after the restart means state is
#                    persisted somewhere unexpected (not the case in this project).
# Fix              : first half: classify dependency failures (refused -> 502, timeout -> 504), fail fast, keep unrelated endpoints independent,
#                    add retries with a budget and a circuit breaker; second half: persist the events (database or log) and make restarts safe.
# Rollback         : bash scripts/courier.sh start (when the simulator was left stopped), bash scripts/start.sh --lab (default runtime).
# Cleanup          : the trap restores the default runtime (restore_default_runtime), which also starts the courier simulator, and kills background
#                    jobs. Full cleanup: bash scripts/reset.sh --yes
# Expected runtime (ESTIMATE): 1 to 3 minutes (two application starts, a few seconds for the outage and recovery steps).
# Production adaptation: health-check dependencies separately from the service's own liveness, degrade features (ETA) rather than the whole API,
#                    use a circuit breaker with half-open probes for recovery, and keep durable state so that a restart or a deploy never loses
#                    accepted business events.
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

need_cmd curl
OUT="$(result_file S04-12)"
status=0
{
  BG_PIDS=""
  RESTARTED=0
  scenario_cleanup() {
    kill_background_jobs $BG_PIDS
    # subshell: restore_default_runtime may call die (exit). It stops and starts everything, including a courier simulator left stopped.
    if [ "$RESTARTED" = "1" ]; then ( restore_default_runtime ) >/dev/null 2>&1 || true; fi
  }
  trap scenario_cleanup EXIT
  trap 'exit 130' INT TERM HUP
  echo "== S04-12 courier outage and recovery =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: fresh default runtime with lab endpoints --"
  RESTARTED=1
  restart_runtime --lab || { echo "restart_runtime --lab failed"; exit 1; }
  refresh_urls
  echo "runtime mode: $RUNTIME_MODE   base: $BASE_URL"
  lab_stats_reset || { echo "lab stats reset failed"; exit 1; }

  echo
  echo "-- step 2: courier outage (bash scripts/courier.sh stop) --"
  bash scripts/courier.sh stop || { echo "courier.sh stop failed"; exit 1; }
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta"
  O_CODE="$HTTP_CODE"; O_BODY="$HTTP_BODY"; O_MS="$HTTP_TIME_MS"
  echo "ETA during the outage: HTTP $O_CODE $O_BODY in ${O_MS:-?} ms"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/tracking"
  OT_CODE="$HTTP_CODE"
  echo "tracking during the outage: HTTP $OT_CODE"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000050/history?limit=20"
  OH_CODE="$HTTP_CODE"
  echo "history during the outage: HTTP $OH_CODE"
  UNAVAILABLE="$(lab_stat courier.unavailable || true)"
  echo "lab courier.unavailable: ${UNAVAILABLE:-?}"

  echo
  echo "-- step 3: recovery (bash scripts/courier.sh start), bounded retry of the ETA (at most 10 x 0.5 s) --"
  bash scripts/courier.sh start || { echo "courier.sh start failed"; exit 1; }
  i=0
  R_CODE=""
  R_BODY=""
  while [ "$i" -lt 10 ]; do
    http_call GET "$BASE_URL/api/v1/parcels/PP-000050/eta"
    R_CODE="$HTTP_CODE"; R_BODY="$HTTP_BODY"
    if [ "$R_CODE" = "200" ]; then break; fi
    i=$((i + 1))
    sleep 0.5
  done
  echo "ETA after the restart of the courier (after $i retries): HTTP $R_CODE $R_BODY"

  echo
  echo "-- step 4: in-memory state (known defect 1): add an event on PP-000030, then restart the application --"
  EID="$(event_id s0412 1)"
  courier_event PP-000030 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"before the restart\"}"
  E_CODE="$HTTP_CODE"
  echo "event before the restart: HTTP $E_CODE $HTTP_BODY"
  http_call GET "$BASE_URL/api/v1/parcels/PP-000030/tracking"
  B_COUNT="$(json_num "$HTTP_BODY" eventCount)"
  echo "PP-000030 before the restart: eventCount=${B_COUNT:-?}"
  restart_runtime --lab || { echo "restart_runtime --lab failed"; exit 1; }
  refresh_urls
  http_call GET "$BASE_URL/api/v1/parcels/PP-000030/tracking"
  A_COUNT="$(json_num "$HTTP_BODY" eventCount)"
  A_STATUS="$(json_val "$HTTP_BODY" status)"
  echo "PP-000030 after the restart: status=${A_STATUS:-?} eventCount=${A_COUNT:-?}"
  echo "PREDICTED: the event is gone (known defect 1: state is in memory, ADR-002)."

  echo
  echo "== Assertions =="
  assert_eq "outage: ETA answers 502" "502" "$O_CODE"
  assert_eq "outage: ETA error code" "courier_unavailable" "$(json_val "$O_BODY" error)"
  assert_lt "outage: ETA fails fast (under 1000 ms)" "1000" "$O_MS"
  assert_eq "outage: tracking still answers 200" "200" "$OT_CODE"
  assert_eq "outage: history still answers 200" "200" "$OH_CODE"
  assert_ge "outage: lab courier.unavailable counted the failure" "1" "$UNAVAILABLE"
  assert_eq "recovery: ETA answers 200 after the courier is back (bounded retry)" "200" "$R_CODE"
  assert_eq "recovery: etaMinutes of PP-000050" "35" "$(json_num "$R_BODY" etaMinutes)"
  assert_eq "restart test: the courier event was accepted (201)" "201" "$E_CODE"
  assert_eq "restart test: eventCount of PP-000030 was 2 before the restart" "2" "$B_COUNT"
  assert_eq "restart test: documents a limitation (known defect 1): eventCount of PP-000030 is 1 again after the restart" "1" "$A_COUNT"
  assert_eq "restart test: documents a limitation (known defect 1): PP-000030 is CREATED again after the restart" "CREATED" "$A_STATUS"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/build.sh`

`````bash
#!/usr/bin/env bash
# build.sh - builds every module once: mvn -q -Dmaven.test.skip=true package (from the project root).
#
# Usage (from week-04):  bash scripts/build.sh
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies. No Maven Wrapper is committed.
# Expected artefacts (printed, and checked after the build):
#   backend/tracking-mvc/target/tracking-mvc-1.0.0.jar          Spring Boot repackaged jar (REST 20401, gRPC 20402, TLS 20403)
#   backend/tracking-reactive/target/tracking-reactive-1.0.0.jar  Spring Boot repackaged jar (WebFlux REST 20404)
#   backend/courier-sim/target/classes                           courier simulator (java -cp, main class CourierSimMain)
#   backend/lab-tools/target/classes + backend/lab-tools/target/lib/*   lab tools (java -cp, main class Cli)
# Idempotent: running it again rebuilds only what Maven finds changed. The artefacts are touched afterwards so that lib.sh ensure_built
# (which compares source and pom.xml times with the artefacts) does not rebuild an unchanged tree.
# Tests are neither compiled nor run here (-Dmaven.test.skip=true, so a broken test source never blocks the lab); run them with: bash scripts/test.sh
# Exit status: 0 built and all artefacts present; 1 build failed or an artefact is missing.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

require_java21
need_cmd mvn

log "building all modules: mvn -q -Dmaven.test.skip=true package   (in $PROJECT_DIR)"
if ! ( cd "$PROJECT_DIR" && mvn -q -Dmaven.test.skip=true package ); then
  die "Maven build failed; see the output above (first run: internet access is needed; check C-01 and C-02 in docs/17-VERIFICATION.md)"
fi

missing=0
while IFS= read -r art; do
  if [ -e "$art" ]; then
    touch "$art"
    log "artefact ok:      ${art#"$PROJECT_DIR"/}"
  else
    log "artefact MISSING: ${art#"$PROJECT_DIR"/}"
    missing=1
  fi
done < <(build_artefacts)
if [ -d "$PROJECT_DIR/$LAB_LIB_REL" ] && [ -n "$(find "$PROJECT_DIR/$LAB_LIB_REL" -maxdepth 1 -name '*.jar' 2>/dev/null | head -n 1 || true)" ]; then
  log "artefact ok:      $LAB_LIB_REL/ (dependency jars)"
else
  log "artefact MISSING: $LAB_LIB_REL/*.jar"
  missing=1
fi
[ "$missing" -eq 0 ] || die "the build finished but some artefacts are missing (see above)"
log "build complete"
`````

## `scripts/courier.sh`

`````bash
#!/usr/bin/env bash
# courier.sh - standalone control of the courier simulator (the slow downstream, 127.0.0.1:20405). Uses the same pid file
# (.run/courier.pid), log (.run/logs/courier.log) and curl calls as start.sh and stop.sh.
#
# Usage (from week-04):
#   bash scripts/courier.sh start [--delay-ms N]   start the simulator (default delay 0..10000 ms); a healthy one that already runs is
#                                                  kept, its delay is set and its counters are reset
#   bash scripts/courier.sh stop                   stop it (SIGTERM, 10 s, then SIGKILL of that pid tree); idempotent
#   bash scripts/courier.sh delay N                set the default delay of the running simulator (POST /courier/config?delayMs=N)
#   bash scripts/courier.sh stats                  print GET /courier/stats (requests, completed, aborted, inFlight, maxInFlight, ...)
#   bash scripts/courier.sh reset                  zero the counters (POST /courier/stats/reset)
#   bash scripts/courier.sh status                 print courier=UP|DOWN (and the pid); exit 0 when UP, 1 when DOWN
# The simulator is a lab tool: loopback only, no token, it only records the X-Deadline-Ms header and never obeys it.
# Exit status: 0 done; 1 failure (not running, request failed, usage error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

CMD="${1:-}"
if [ $# -gt 0 ]; then shift; fi

need_running() {
  if ! courier_healthy; then
    die "the courier simulator is not running (start it with: bash scripts/courier.sh start)"
  fi
}

case "$CMD" in
  start)
    DELAY="0"
    while [ $# -gt 0 ]; do
      case "$1" in
        --delay-ms) need_val "$@"; DELAY="$2"; shift 2 ;;
        *) die "unknown option for start: $1" ;;
      esac
    done
    range_check "--delay-ms" "$DELAY" 0 10000
    require_java21
    start_courier "$DELAY" || die "the courier simulator could not be started (see above)"
    echo "courier=http://127.0.0.1:$COURIER_PORT delay_ms=$DELAY"
    ;;
  stop)
    stop_courier
    ;;
  delay)
    [ $# -eq 1 ] || die "usage: bash scripts/courier.sh delay N   (N = 0..10000 milliseconds)"
    need_running
    courier_set_delay "$1"
    echo "$HTTP_BODY"
    ;;
  stats)
    need_running
    http_call GET "$COURIER_URL/courier/stats"
    [ "$HTTP_CODE" = "200" ] || die "stats failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"
    echo "$HTTP_BODY"
    ;;
  reset)
    need_running
    courier_stats_reset
    echo "$HTTP_BODY"
    ;;
  status)
    if courier_healthy; then
      echo "courier=UP pid=$(courier_pid || echo unknown) url=http://127.0.0.1:$COURIER_PORT"
    else
      echo "courier=DOWN"
      exit 1
    fi
    ;;
  -h|--help|'')
    usage_of "$0"
    if [ -z "$CMD" ]; then exit 1; fi
    ;;
  *)
    usage_of "$0" >&2
    die "unknown command: $CMD"
    ;;
esac
`````

## `scripts/grpc.sh`

`````bash
#!/usr/bin/env bash
# grpc.sh - calls the gRPC server of the running tracking-mvc runtime (127.0.0.1:20402, plaintext) through the lab tool grpc-call.
#
# Usage (from week-04):
#   bash scripts/grpc.sh --method GetTracking --parcel PP-000050
#   bash scripts/grpc.sh --method ListHistory --parcel PP-000050 [--limit 20] [--cursor C]
#   bash scripts/grpc.sh --method GetEta --parcel PP-000050 [--deadline-ms 300] [--cancel-after-ms 200]
# Every argument is forwarded to:  run_lab grpc-call --target 127.0.0.1:20402 <your arguments>
# (builds the lab tools first when they are missing or stale; run_lab is defined in scripts/lib.sh).
# Output: key=value lines: grpc_status (OK, NOT_FOUND, INVALID_ARGUMENT, DEADLINE_EXCEEDED, CANCELLED, ...), error_code, body (one-line
# JSON equal in shape to the REST body), then result=done. Exit status: the tool's.
#
# Optional equivalent with grpcurl (NOT required, not installed by any script; UNVERIFIED, check C-18; the server has no reflection service,
# so the proto file is passed explicitly; run it from week-04):
#   grpcurl -plaintext -import-path backend/grpc-contract/src/main/proto -proto parcelpath/v1/parcel_tracking.proto \
#     -d '{"parcel_id":"PP-000050"}' 127.0.0.1:20402 parcelpath.v1.ParcelTracking/GetTracking
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  ''|-h|--help) usage_of "$0"; if [ "${1:-}" = "" ]; then exit 1; else exit 0; fi ;;
esac

require_java21
run_lab grpc-call --target 127.0.0.1:20402 "$@"
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of what is running: the tracking runtime (REST, gRPC, TLS) and the courier simulator.
#
# Usage (from week-04):  bash scripts/health.sh
# Output (one key=value per line):
#   runtime=<mvc-platform|mvc-virtual|reactive|none>
#   rest=UP|DOWN       GET /actuator/health of the running runtime (port from .run/port: 20401 or 20404) answers {"status":"UP"}
#   grpc=UP|DOWN|off   TCP connect to 127.0.0.1:20402 (off when the runtime has no gRPC server: reactive or --grpc-off)
#   courier=UP|DOWN    GET http://127.0.0.1:20405/courier/health
#   tls=UP|DOWN|off    GET https://localhost:20403/actuator/health with --cacert .run/tls/parcelpath-localhost.pem (off without --tls)
# Exit status: 0 when everything that is running is UP; 1 when something that is running (or recorded as running) is DOWN;
#              2 when nothing is started (no tracking runtime and no courier simulator in .run/).
# A courier simulator that was never started (start.sh --no-courier) is printed as courier=DOWN but does not make the exit status 1.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
T_RECORDED="false"; C_RECORDED="false"
[ -f "$TRACKING_PID_FILE" ] && T_RECORDED="true"
[ -f "$COURIER_PID_FILE" ] && C_RECORDED="true"
T_ALIVE="false"; C_ALIVE="false"
if tracking_pid >/dev/null 2>&1; then T_ALIVE="true"; fi
if courier_pid >/dev/null 2>&1; then C_ALIVE="true"; fi

up_body() { # body -> true when it contains "status":"UP"
  printf '%s' "$1" | grep -Eq '"status" *: *"UP"'
}

BAD=0
REST="DOWN"; GRPC="off"; TLS="off"; COURIER="DOWN"

if [ "$T_RECORDED" = "true" ] || [ "$T_ALIVE" = "true" ]; then
  if up_body "$(curl -sS --max-time 3 "$BASE_URL/actuator/health" 2>/dev/null || true)"; then REST="UP"; else REST="DOWN"; BAD=1; fi
  if [ "$GRPC_ENABLED" = "true" ]; then
    if port_in_use "$GRPC_PORT"; then GRPC="UP"; else GRPC="DOWN"; BAD=1; fi
  fi
  if [ "$TLS_ENABLED" = "true" ]; then
    if up_body "$(curl -sS --max-time 3 --cacert "$RUN_DIR/tls/parcelpath-localhost.pem" "$TLS_URL/actuator/health" 2>/dev/null || true)"; then
      TLS="UP"
    else
      TLS="DOWN"; BAD=1
    fi
  fi
fi

if courier_healthy; then
  COURIER="UP"
else
  COURIER="DOWN"
  if [ "$C_RECORDED" = "true" ]; then BAD=1; fi
fi

echo "runtime=$RUNTIME_MODE"
echo "rest=$REST"
echo "grpc=$GRPC"
echo "courier=$COURIER"
echo "tls=$TLS"

if [ "$T_RECORDED" = "false" ] && [ "$T_ALIVE" = "false" ] && [ "$C_RECORDED" = "false" ] && [ "$C_ALIVE" = "false" ] && [ "$COURIER" = "DOWN" ]; then
  echo "nothing is started (start it with: bash scripts/start.sh --lab)" >&2
  exit 2
fi
if [ "$BAD" -ne 0 ]; then
  echo "UNHEALTHY: something that is running is DOWN (logs: .run/logs/tracking.log, .run/logs/courier.log)" >&2
  exit 1
fi
echo "HEALTHY"
exit 0
`````

## `scripts/lib.sh`

`````bash
#!/usr/bin/env bash
# lib.sh - shared helpers for the Week 04 (ParcelPath) scripts and scenarios. SOURCED, never executed directly:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md, checks C-16, C-17). Nothing here needs sudo or touches
# anything outside the project folder, and no secret is ever stored in a script or placed on a command line: the courier token and
# the TLS keystore password travel through files with mode 600 under .run/, environment variables of the JVM (set inside a subshell,
# never through the argument list of 'env'), keytool's -storepass:file and curl's stdin configuration (-K -) only.
#
# Processes (at most one tracking runtime plus the courier simulator):
#   .run/tracking.pid  .run/courier.pid  .run/mode  .run/port  .run/lab  .run/tls-enabled  .run/grpc  .run/courier-token
# (the flag file is .run/tls-enabled, NOT .run/tls: .run/tls/ is the directory of the keystore, password and certificate)
#   .run/logs/tracking.log  .run/logs/courier.log  .run/results/  .run/tls/{keystore.p12,keystore.pass,parcelpath-localhost.pem}
# (.run/grpc is an addition of this library: true|false, so that health.sh knows whether port 20402 is expected.)
# Ports are fixed: 20401 REST, 20402 gRPC, 20403 TLS, 20404 WebFlux REST, 20405 courier simulator (all 127.0.0.1).

if [ -n "${PARCELPATH_LIB_LOADED:-}" ]; then
  return 0
fi
PARCELPATH_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Files created from here on (.run/, tokens, passwords, logs, result files) are readable by this user only. This umask also applies
# to the sourcing script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

REST_PORT="20401"
GRPC_PORT="20402"
TLS_PORT="20403"
REACTIVE_PORT="20404"
COURIER_PORT="20405"

# Build artefacts (relative to the project root), see GENERATION_BRIEF section 2.
MVC_JAR_REL="backend/tracking-mvc/target/tracking-mvc-1.0.0.jar"
REACTIVE_JAR_REL="backend/tracking-reactive/target/tracking-reactive-1.0.0.jar"
COURIER_CLASSES_REL="backend/courier-sim/target/classes"
COURIER_CLASS_REL="backend/courier-sim/target/classes/com/senior/parcelpath/courier/CourierSimMain.class"
LAB_CLASSES_REL="backend/lab-tools/target/classes"
LAB_CLASS_REL="backend/lab-tools/target/classes/com/senior/parcelpath/lab/Cli.class"
LAB_LIB_REL="backend/lab-tools/target/lib"

TRACKING_PID_FILE="$RUN_DIR/tracking.pid"
COURIER_PID_FILE="$RUN_DIR/courier.pid"
TRACKING_LOG="$RUN_DIR/logs/tracking.log"
COURIER_LOG="$RUN_DIR/logs/courier.log"
COURIER_TOKEN_FILE="$RUN_DIR/courier-token"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""
COURIER_REUSED="false"
# One tag per sourcing shell (seconds since the epoch followed by the shell's pid), fixed at load time so that two calls of event_id
# made through $(...) with the same arguments print the SAME id. Distinct scenario runs get distinct tags.
RUNTAG="$(date +%s)$$"

# ------------------------------------------------------------------------------------------------ basics

log() { printf '[parcelpath] %s\n' "$*" >&2; }
die() { printf '[parcelpath] ERROR: %s\n' "$*" >&2; exit 1; }
note() { printf 'NOTE  %s\n' "$*"; }
need_cmd() { command -v "$1" >/dev/null 2>&1 || die "required command not found: $1"; }

# Strict signed integer: only -?[0-9]+ and at most 18 characters (so test(1) can never overflow).
is_int() {
  case "${1:-}" in
    ''|-|*[!0-9-]*|?*-*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# Strict unsigned integer.
is_uint() {
  case "${1:-}" in
    ''|*[!0-9]*) return 1 ;;
  esac
  [ "${#1}" -le 18 ]
}

# TCP port 1024..65535.
is_port() {
  is_uint "${1:-}" || return 1
  [ "$1" -ge 1024 ] && [ "$1" -le 65535 ]
}

# Plain decimal number (optional sign and fraction).
is_num() {
  printf '%s' "${1:-}" | grep -Eq '^-?[0-9]+(\.[0-9]+)?$'
}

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

# range_check <name> <value> <min> <max>: dies unless value is an integer within the range.
range_check() {
  is_int "$2" || die "$1 must be an integer"
  { [ "$2" -ge "$3" ] && [ "$2" -le "$4" ]; } || die "$1 must be between $3 and $4"
}

# ------------------------------------------------------------------------------------------------- .env

# Only these keys (the ones documented in env.example) are read from ".env". The file is parsed line by line and NEVER sourced, so it
# cannot execute code. A value must consist of letters, digits, dot, underscore or dash. A variable that is already exported in the
# environment always wins over the file. Secrets are never read from it (the courier token and the keystore password are generated).
ENV_KEYS="PARCELPATH_HEAP PARCELPATH_TOMCAT_THREADS"
# Keys whose value was taken from ".env" (not from the real environment); start.sh prints the source of every setting.
ENV_FROM_FILE=""

# load_env_file: reads the documented keys from .env into the environment (never overriding an exported variable).
# Sets ENV_FROM_FILE. Prints nothing except a log line for an ignored value.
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

# --------------------------------------------------------------------------------- URLs, mode and requirements

# refresh_urls: sets BASE_URL (REST of the running runtime, port from .run/port, default 20401), TLS_URL, GRPC_TARGET, COURIER_URL,
# RUNTIME_MODE (mvc-platform|mvc-virtual|reactive, or "none" when no .run/mode exists), LAB_ENABLED, TLS_ENABLED and GRPC_ENABLED
# (true|false) from the files start.sh wrote. The files exist only while a runtime is started, so they always win.
refresh_urls() {
  local p m v
  p="$(read_first_line "$RUN_DIR/port")"
  is_port "$p" || p="$REST_PORT"
  BASE_URL="http://127.0.0.1:$p"
  TLS_URL="https://localhost:$TLS_PORT"
  GRPC_TARGET="127.0.0.1:$GRPC_PORT"
  COURIER_URL="http://127.0.0.1:$COURIER_PORT"
  m="$(read_first_line "$RUN_DIR/mode")"
  case "$m" in
    mvc-platform|mvc-virtual|reactive) ;;
    *) m="none" ;;
  esac
  RUNTIME_MODE="$m"
  v="$(read_first_line "$RUN_DIR/lab")"
  if [ "$v" = "true" ]; then LAB_ENABLED="true"; else LAB_ENABLED="false"; fi
  v="$(read_first_line "$RUN_DIR/tls-enabled")"
  if [ "$v" = "true" ]; then TLS_ENABLED="true"; else TLS_ENABLED="false"; fi
  v="$(read_first_line "$RUN_DIR/grpc")"
  if [ "$v" = "true" ]; then GRPC_ENABLED="true"; else GRPC_ENABLED="false"; fi
  return 0
}
refresh_urls

# Requires Java 21 on PATH. Never reads or changes JAVA_HOME (the user's rule: use whatever 'java' and 'mvn' are on PATH).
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

# require_lab: exit 2 (precondition missing) unless a runtime is running with the lab endpoints on.
require_lab() {
  refresh_urls
  if ! tracking_pid >/dev/null 2>&1; then
    echo "precondition failed: no tracking runtime is running. Start one with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  if [ "$LAB_ENABLED" != "true" ]; then
    echo "precondition failed: the lab endpoints are off. Restart with: bash scripts/start.sh --lab" >&2
    exit 2
  fi
  return 0
}

# require_runtime <MODE...>: exit 2 unless a runtime is running and its mode is one of the arguments.
require_runtime() {
  local m
  refresh_urls
  if ! tracking_pid >/dev/null 2>&1; then
    echo "precondition failed: no tracking runtime is running. Start one with: bash scripts/start.sh --runtime $1 --lab" >&2
    exit 2
  fi
  for m in "$@"; do
    if [ "$RUNTIME_MODE" = "$m" ]; then return 0; fi
  done
  echo "precondition failed: the running mode is '$RUNTIME_MODE', this scenario needs one of: $*. Start it with: bash scripts/start.sh --runtime $1 --lab" >&2
  exit 2
}

# ---------------------------------------------------------------------------------------------- processes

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

# tracking_pid: pid of the running tracking runtime (either jar), or return 1. courier_pid: pid of the courier simulator.
tracking_pid() { live_pid "$TRACKING_PID_FILE" "tracking-mvc-1.0.0.jar" "tracking-reactive-1.0.0.jar"; }
courier_pid() { live_pid "$COURIER_PID_FILE" "CourierSimMain"; }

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

# wait_tcp <port> [seconds]: bounded wait until 127.0.0.1:<port> accepts connections. Returns 1 after the bound.
wait_tcp() {
  local port="$1" limit="${2:-30}" deadline
  deadline=$(( $(date +%s) + limit ))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if port_in_use "$port"; then return 0; fi
    sleep 0.5
  done
  return 1
}

# _scrub_environment: for use INSIDE a subshell right before 'exec java': unsets every exported variable except PATH, HOME, LANG and
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, PARCELPATH_*, PB_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
# This is 'env -i' without putting anything on a command line (a secret exported afterwards stays out of every argument list).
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

# _cp_sep: the Java class path separator of this platform (':' on macOS and Linux, ';' under Git Bash on Windows).
_cp_sep() {
  case "$(uname -s 2>/dev/null || true)" in
    MINGW*|MSYS*|CYGWIN*) printf ';' ;;
    *) printf ':' ;;
  esac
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
  curl -sS -o /dev/null -w '%{http_code}' --max-time "${2:-10}" "$1" 2>/dev/null || true
}

# api_get <url>: prints the body of a GET; fails (non-zero) on an HTTP error or a connection failure.
api_get() { curl -fsS --max-time 20 "$1"; }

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

# http_call <METHOD> <URL> [extra curl args...]: sets HTTP_CODE (000 on connection failure or TLS refusal), HTTP_BODY, HTTP_TIME,
# HTTP_TIME_MS, HTTP_HEADERS (the response header block, CR removed; with redirects or interim responses the blocks follow each other)
# and HTTP_CURL_EXIT (curl's exit status, 60 = certificate not trusted, 28 = timeout). Always returns 0.
# The default total timeout is 30 s; an extra '--max-time N' wins because curl keeps the last one. Standard input is passed on to
# curl, so a caller can feed '-K -' (see courier_event): http_call POST URL -K - < <(courier_token_config)
http_call() {
  local method="$1" url="$2" raw hdr rc=0
  shift 2
  hdr="$(mktemp "${TMPDIR:-/tmp}/parcelpath-hdr.XXXXXX")" || die "could not create a temporary file"
  if [ "$method" = "HEAD" ]; then
    # -I would print the headers on standard output: discard them there (-D keeps them in the header file).
    raw="$(curl -sS --max-time 30 -I -o /dev/null -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
  else
    raw="$(curl -sS --max-time 30 -X "$method" -D "$hdr" -w '\n%{http_code} %{time_total}' "$url" "$@" 2>/dev/null)" || rc=$?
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

# courier_token_config: prints the curl configuration line that carries the courier token (read from .run/courier-token). Use it ONLY as
# standard input of 'curl -K -' (process substitution), so the token never appears in a process argument list.
courier_token_config() {
  local token
  [ -s "$COURIER_TOKEN_FILE" ] || die "no courier token file ($COURIER_TOKEN_FILE): start the runtime with 'bash scripts/start.sh' first"
  token="$(cat "$COURIER_TOKEN_FILE")"
  printf 'header = "X-Courier-Token: %s"\n' "$token"
}

# wait_ready [seconds]: bounded wait (default 60) until GET /actuator/health of the running runtime answers UP. Returns 1 at once when
# no runtime is started or its JVM died; start.sh records the pid of a subshell that only BECOMES java a moment later (exec), so a live
# recorded pid is accepted for the first 5 seconds even when its command line does not match yet.
wait_ready() {
  local limit="${1:-60}" start deadline body rec
  refresh_urls
  start="$(date +%s)"
  deadline=$((start + limit))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if ! tracking_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$TRACKING_PID_FILE")"
      if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
    fi
    body="$(curl -sS --max-time 2 "$BASE_URL/actuator/health" 2>/dev/null || true)"
    if printf '%s' "$body" | grep -Eq '"status" *: *"UP"'; then return 0; fi
    sleep 0.5
  done
  return 1
}

# courier_healthy: true when GET /courier/health of the simulator answers UP.
courier_healthy() {
  local body
  body="$(curl -sS --max-time 2 "http://127.0.0.1:$COURIER_PORT/courier/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"'
}

# wait_courier [seconds]: bounded wait for courier_healthy; returns 1 when the process died or the bound passed.
wait_courier() {
  local limit="${1:-30}" start deadline rec
  start="$(date +%s)"
  deadline=$((start + limit))
  while [ "$(date +%s)" -lt "$deadline" ]; do
    if ! courier_pid >/dev/null 2>&1; then
      rec="$(read_first_line "$COURIER_PID_FILE")"
      if ! is_uint "$rec" || ! kill -0 "$rec" 2>/dev/null || [ $(( $(date +%s) - start )) -ge 5 ]; then return 1; fi
    fi
    if courier_healthy; then return 0; fi
    sleep 0.5
  done
  return 1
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

pass() { PASS_COUNT=$((PASS_COUNT + 1)); printf 'PASS  %s\n' "$1"; }
fail() { FAIL_COUNT=$((FAIL_COUNT + 1)); printf 'FAIL  %s\n' "$1"; }

assert_eq() { # description expected actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted; expected '$2')"
  elif [ "$2" = "$3" ]; then
    pass "$1 (= $3)"
  else
    fail "$1 (expected '$2', got '$3')"
  fi
}

assert_ne() { # description unwanted actual
  if [ -z "$3" ]; then
    fail "$1 (no value extracted)"
  elif [ "$2" != "$3" ]; then
    pass "$1 ($3 != $2)"
  else
    fail "$1 (value must differ from '$2')"
  fi
}

assert_ge() { # description minimum actual (integers)
  if is_int "$3" && [ "$3" -ge "$2" ]; then pass "$1 ($3 >= $2)"; else fail "$1 (expected >= $2, got '$3')"; fi
}

assert_le() { # description maximum actual (integers)
  if is_int "$3" && [ "$3" -le "$2" ]; then pass "$1 ($3 <= $2)"; else fail "$1 (expected <= $2, got '$3')"; fi
}

assert_lt() { # description limit actual (integers): actual < limit
  if is_int "$3" && [ "$3" -lt "$2" ]; then pass "$1 ($3 < $2)"; else fail "$1 (expected < $2, got '$3')"; fi
}

assert_float_ge() { # description actual threshold (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 >= b + 0) }'; then
    pass "$1 ($2 >= $3)"
  else
    fail "$1 (expected >= $3, got '$2')"
  fi
}

assert_float_le() { # description actual limit (decimal numbers)
  if is_num "$2" && is_num "$3" && awk -v a="$2" -v b="$3" 'BEGIN { exit !(a + 0 <= b + 0) }'; then
    pass "$1 ($2 <= $3)"
  else
    fail "$1 (expected <= $3, got '$2')"
  fi
}

assert_one_of() { # description "allowed values separated by spaces" actual
  if [ -n "$3" ] && case " $2 " in *" $3 "*) true ;; *) false ;; esac; then
    pass "$1 ($3 in: $2)"
  else
    fail "$1 (expected one of: $2; got '$3')"
  fi
}

assert_contains() { # description text extended-regex
  if [ -n "$2" ] && grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern not found: $3)"; fi
}

assert_not_contains() { # description text extended-regex (the text must be non-empty)
  if [ -n "$2" ] && ! grep -Eq -- "$3" <<<"$2"; then pass "$1"; else fail "$1 (pattern present or no text: $3)"; fi
}

assert_file_contains() { # description file extended-regex
  if [ -f "$2" ] && grep -Eq -- "$3" "$2"; then pass "$1"; else fail "$1 (pattern not found in $2: $3)"; fi
}

assert_status() { # description expected-status url (GET)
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

# result_file <name>: prints the path of a new timestamped result file under .run/results.
result_file() {
  case "$1" in
    ''|*[!A-Za-z0-9_-]*) die "invalid result name: $1" ;;
  esac
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  printf '%s/results/%s-%s.txt' "$RUN_DIR" "$1" "$(date +%Y%m%d-%H%M%S)"
}

# ------------------------------------------------------------------------------------------- building

# sources_newer_than <artefact>: true when the artefact is missing, or any runtime source (backend/*/src/main) or any pom.xml is newer.
# Tests (src/test) are deliberately NOT compared: they do not end up in a jar or in the lab tools (Week 03 lesson: counting them made
# Maven run again on every call). One module's change can affect every artefact (core is shared), so all modules are compared.
sources_newer_than() {
  local art="$1" d p n
  [ -e "$art" ] || return 0
  for d in "$PROJECT_DIR"/backend/*/src/main; do
    [ -d "$d" ] || continue
    n="$(find "$d" -type f -newer "$art" 2>/dev/null | head -n 1 || true)"
    if [ -n "$n" ]; then return 0; fi
  done
  for p in "$PROJECT_DIR/pom.xml" "$PROJECT_DIR"/backend/*/pom.xml; do
    [ -f "$p" ] || continue
    if [ "$p" -nt "$art" ]; then return 0; fi
  done
  return 1
}

# build_artefacts: prints the artefact files that build.sh must produce and ensure_built checks, one absolute path per line.
build_artefacts() {
  printf '%s\n' "$PROJECT_DIR/$MVC_JAR_REL" "$PROJECT_DIR/$REACTIVE_JAR_REL" "$PROJECT_DIR/$COURIER_CLASS_REL" "$PROJECT_DIR/$LAB_CLASS_REL"
}

# ensure_built: runs scripts/build.sh when an artefact (the two jars, the courier-sim and lab-tools classes, the lab-tools lib folder) is
# missing, or a pom.xml or a source file is newer than it. Call it once BEFORE a timed window: Maven must never run inside a
# measurement. The build output goes to standard error so that callers can capture the standard output of a tool.
ensure_built() {
  local need="false" a jars
  while IFS= read -r a; do
    if [ ! -e "$a" ] || sources_newer_than "$a"; then need="true"; fi
  done < <(build_artefacts)
  jars="$(find "$PROJECT_DIR/$LAB_LIB_REL" -maxdepth 1 -name '*.jar' 2>/dev/null | head -n 1 || true)"
  if [ -z "$jars" ]; then need="true"; fi
  if [ "$need" = "true" ]; then
    log "an artefact is missing or stale: building (needs JDK 21, Maven and, on the first run, internet access)"
    bash "$PROJECT_DIR/scripts/build.sh" 1>&2 || die "build failed; see the Maven output above"
  fi
  while IFS= read -r a; do
    [ -e "$a" ] || die "build did not produce $a"
  done < <(build_artefacts)
  return 0
}

# lab_classpath: the class path of the lab tools (relative to the project root; run_lab changes into the project root first).
lab_classpath() {
  local s
  s="$(_cp_sep)"
  printf '%s' "$LAB_CLASSES_REL$s$LAB_LIB_REL/*"
}

# run_lab <ARGS...>: builds when needed, then runs java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*"
# com.senior.parcelpath.lab.Cli ARGS from the project root. Standard output is the tool's output (key=value lines, last line result=done);
# the exit status is the tool's.
run_lab() {
  ensure_built
  ( cd "$PROJECT_DIR" && exec java -cp "$(lab_classpath)" com.senior.parcelpath.lab.Cli "$@" )
}

# grpc_call <ARGS...>: run_lab grpc-call --target <127.0.0.1:20402> ARGS (for example --method GetTracking --parcel PP-000001).
grpc_call() {
  refresh_urls
  run_lab grpc-call --target "$GRPC_TARGET" "$@"
}

# -------------------------------------------------------------------------------------- courier simulator

# start_courier [delay ms]: starts the courier simulator in the background (or, when a healthy one already runs, keeps it, sets its
# default delay and zeroes its counters; COURIER_REUSED=true then). Records .run/courier.pid, logs to .run/logs/courier.log.
# Returns 0 when it answers GET /courier/health, 1 otherwise (and stops what it started). Never uses sudo.
start_courier() {
  local delay="${1:-0}" cp
  if ! { is_uint "$delay" && [ "$delay" -le 10000 ]; }; then
    log "ERROR: courier delay must be 0..10000 ms"
    return 1
  fi
  ensure_built
  mkdir -p "$RUN_DIR/logs"
  chmod 700 "$RUN_DIR" "$RUN_DIR/logs" 2>/dev/null || true
  COURIER_REUSED="false"
  if courier_pid >/dev/null 2>&1 && courier_healthy; then
    COURIER_REUSED="true"
    http_call POST "http://127.0.0.1:$COURIER_PORT/courier/config?delayMs=$delay"
    http_call POST "http://127.0.0.1:$COURIER_PORT/courier/stats/reset"
    log "courier simulator already running (pid $(courier_pid)): default delay set to $delay ms, counters reset"
    return 0
  fi
  if courier_pid >/dev/null 2>&1; then
    stop_process "courier simulator (not answering)" "$COURIER_PID_FILE" 10 "CourierSimMain"
  fi
  rm -f "$COURIER_PID_FILE"
  if port_in_use "$COURIER_PORT"; then
    log "ERROR: port $COURIER_PORT is already in use by a process that is not ours (no matching .run/courier.pid):"
    port_owner_hint "$COURIER_PORT"
    return 1
  fi
  cp="$COURIER_CLASSES_REL"
  # Subshell: scrub the environment, then exec the JVM, so $! is the pid of the courier itself. No secret is involved.
  export -n PROJECT_DIR COURIER_LOG COURIER_PORT delay cp   # our own variables must survive the scrub (see start.sh)
  (
    cd "$PROJECT_DIR"
    _scrub_environment
    exec nohup java -cp "$cp" com.senior.parcelpath.courier.CourierSimMain --port "$COURIER_PORT" --delay-ms "$delay" \
      >> "$COURIER_LOG" 2>&1 < /dev/null
  ) &
  echo "$!" > "$COURIER_PID_FILE"
  if wait_courier 30; then
    log "courier simulator ready: http://127.0.0.1:$COURIER_PORT (pid $(read_first_line "$COURIER_PID_FILE"), default delay $delay ms)"
    return 0
  fi
  log "ERROR: the courier simulator did not become ready within 30 seconds (or exited); last log lines:"
  tail -n 30 "$COURIER_LOG" >&2 || true
  stop_process "courier simulator" "$COURIER_PID_FILE" 5 "CourierSimMain"
  return 1
}

# stop_courier: stops the courier simulator (idempotent).
stop_courier() { stop_process "courier simulator" "$COURIER_PID_FILE" 10 "CourierSimMain"; }

# ------------------------------------------------------------------------------- ParcelPath scenario helpers
# None of these prints a secret: the courier token is read from .run/courier-token and sent through curl's stdin configuration only.

# event_id <prefix> <n>: prints a unique event id '<prefix>-<RUNTAG>-<n>' of 8..64 characters from [A-Za-z0-9._-] (the courier event
# id rule). The prefix is sanitised (other characters become '-') and cut to 24 characters; n must be an unsigned integer. RUNTAG is
# fixed per sourcing shell, so the same arguments print the same id within one run and never collide with an earlier run.
event_id() {
  local p="${1:-evt}" n="${2:-0}"
  is_uint "$n" || die "event_id: n must be an unsigned integer, got '$n'"
  p="$(printf '%s' "$p" | tr -c 'A-Za-z0-9._-' '-')"
  p="${p:0:24}"
  [ -n "$p" ] || p="evt"
  printf '%s-%s-%s' "$p" "$RUNTAG" "$n"
}

# courier_event <PARCEL_ID> <JSON_BODY> [extra curl args...]: POST $BASE_URL/api/v1/parcels/<id>/events with the courier token (from
# .run/courier-token, delivered through 'curl -K -' on standard input) and Content-Type application/json (omitted when an extra
# '-H Content-Type: ...' is given, so a test can send another media type). Sets HTTP_* (see http_call). Always returns 0.
courier_event() {
  local parcel="$1" body="$2" a
  local ctype="yes"
  shift 2
  refresh_urls
  # checked here (not inside the process substitution) so that a missing token file stops the scenario with a clear message
  [ -s "$COURIER_TOKEN_FILE" ] || die "no courier token file ($COURIER_TOKEN_FILE): start the runtime with 'bash scripts/start.sh' first"
  for a in "$@"; do
    case "$a" in
      [Cc]ontent-[Tt]ype:*) ctype="no" ;;
    esac
  done
  if [ "$ctype" = "yes" ]; then
    http_call POST "$BASE_URL/api/v1/parcels/$parcel/events" -H 'Content-Type: application/json' --data "$body" -K - "$@" < <(courier_token_config)
  else
    http_call POST "$BASE_URL/api/v1/parcels/$parcel/events" --data "$body" -K - "$@" < <(courier_token_config)
  fi
}

# lab_stat <KEY>: prints the value of KEY (for example courier.cancelled, requests.total, runtime.mode) from
# GET $BASE_URL/lab/stats?format=flat; prints nothing when the request fails or the value is null/absent.
lab_stat() {
  refresh_urls
  http_call GET "$BASE_URL/lab/stats?format=flat"
  if [ "$HTTP_CODE" = "200" ]; then kv "$HTTP_BODY" "$1"; fi
  return 0
}

# lab_stats_reset: POST /lab/stats/reset (counters, ports, thread sets). Dies unless the answer is 200.
lab_stats_reset() {
  refresh_urls
  http_call POST "$BASE_URL/lab/stats/reset"
  if [ "$HTTP_CODE" != "200" ]; then die "lab stats reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is the runtime running with --lab?)"; fi
  return 0
}

# courier_stat <KEY>: prints the integer KEY of GET $COURIER_URL/courier/stats (requests, completed, aborted, inFlight, maxInFlight,
# defaultDelayMs, lastDeadlineHeaderMs); prints nothing when the simulator does not answer.
courier_stat() {
  refresh_urls
  http_call GET "$COURIER_URL/courier/stats"
  if [ "$HTTP_CODE" = "200" ]; then json_num "$HTTP_BODY" "$1"; fi
  return 0
}

# courier_stats_reset: POST /courier/stats/reset. Dies unless the answer is 200.
courier_stats_reset() {
  refresh_urls
  http_call POST "$COURIER_URL/courier/stats/reset"
  if [ "$HTTP_CODE" != "200" ]; then die "courier stats reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# courier_set_delay <MS>: POST /courier/config?delayMs=MS (0..10000), the default delay of the simulator. Dies unless the answer is 200.
courier_set_delay() {
  local ms="${1:-}"
  is_uint "$ms" && [ "$ms" -le 10000 ] || die "courier_set_delay: MS must be 0..10000, got '$ms'"
  refresh_urls
  http_call POST "$COURIER_URL/courier/config?delayMs=$ms"
  if [ "$HTTP_CODE" != "200" ]; then die "courier delay change failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}"; fi
  return 0
}

# restart_runtime <start.sh flags...>: stop.sh (ignored when nothing runs), then bash scripts/start.sh <flags>, then refresh_urls.
# Returns start.sh's status (a failed start returns 1 instead of exiting, so 'if restart_runtime ...' works). stop.sh also stops the
# courier simulator, so the new start brings up a fresh one with the delay given by --courier-delay-ms (default 0).
restart_runtime() {
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  if ! bash "$PROJECT_DIR/scripts/start.sh" "$@"; then
    log "start.sh failed (flags: $*)"
    refresh_urls
    return 1
  fi
  refresh_urls
  return 0
}

# restore_default_runtime: the documented default state of every scenario: bash scripts/start.sh --lab (mvc-platform, lab endpoints on,
# courier delay 0). Scenarios that restart the runtime call it from their EXIT trap.
restore_default_runtime() {
  restart_runtime --lab
}
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - DESTRUCTIVE (local only): stops the tracking runtime and the courier simulator and deletes the .run folder (pid files, logs,
# courier token, TLS keystore, password and certificate, results). Opt-in only.
#
# Usage (from week-04):  bash scripts/reset.sh --yes
# Safety: without --yes nothing happens (exit 1). The folder to delete must be a real directory (not a symbolic link) whose real path,
# resolved with 'pwd -P', equals <project>/.run exactly, and the working copy must look like this project (pom.xml and backend/ exist); any
# other location is refused. target/ (the build) and the sources are kept; nothing outside .run is touched. There is no database and
# no container in this project.
# Exit status: 0 done (or nothing to delete); 1 refused or failed.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

if [ "${1:-}" != "--yes" ]; then
  usage_of "$0" >&2
  echo "Refusing without --yes. This would stop the runtime and the courier simulator and delete: $RUN_DIR" >&2
  exit 1
fi
if [ ! -f "$PROJECT_DIR/pom.xml" ] || [ ! -d "$PROJECT_DIR/backend" ]; then
  die "$PROJECT_DIR does not look like the week-04 project folder (pom.xml or backend/ missing); refusing to delete anything"
fi
if [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR is a symbolic link; refusing to delete it"
fi

bash "$PROJECT_DIR/scripts/stop.sh" || true

if [ ! -e "$RUN_DIR" ]; then
  log "no .run folder to delete"
  exit 0
fi
if [ ! -d "$RUN_DIR" ]; then
  die "$RUN_DIR is not a directory; refusing to delete it"
fi
REAL="$(cd "$RUN_DIR" && pwd -P)"
EXPECTED="$(cd "$PROJECT_DIR" && pwd -P)/.run"
if [ "$REAL" != "$EXPECTED" ]; then
  die "refusing to delete unexpected path: $REAL (expected $EXPECTED)"
fi
rm -rf -- "$REAL"
log "removed $REAL"
`````

## `scripts/run-scenario.sh`

`````bash
#!/usr/bin/env bash
# run-scenario.sh - runs one Week 04 scenario, lists them, or runs them all in sequence.
#
# Usage (from week-04):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S04-07       run a single scenario (ids S04-01 .. S04-12): bash scenarios/S04-07.sh
#   bash scripts/run-scenario.sh all          run every scenarios/S04-*.sh in order and print a PASS / FAIL / SKIPPED table
#
# A single run uses the runtime that is ALREADY running: the scenarios that need lab mode or the default runtime exit 2 ("precondition
# not met", nothing asserted) when it is not reachable or in the wrong mode; start the default first with: bash scripts/start.sh --lab
# Scenarios that need another mode (S04-05, S04-08, S04-10, S04-11, S04-12 and others as their header says) restart the runtime
# themselves and restore the default (bash scripts/start.sh --lab) in their EXIT trap.
# 'all' prepares every scenario the same way: it stops what runs, starts the default (start.sh --lab), runs the scenario, keeps going
# after a failure, and stops everything at the end. The table reads the last line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all').
# A SKIPPED scenario is listed as SKIPPED, never as PASS, and does not make 'all' fail. Exit status of 'all': 1 when any scenario failed,
# else 0. A PASS means the scripted assertions held on that run on that machine; it is not a performance claim. Output of every run is
# kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"

# title_of <file>: the text after '# Title' in the scenario header (same header layout as the Week 03 scenarios).
title_of() {
  awk '/^# Title/ { sub(/^# Title[ ]*:[ ]*/, ""); print; exit }' "$1"
}

list_scenarios() {
  local f id found=0
  for f in "$PROJECT_DIR"/scenarios/S04-[0-9][0-9].sh; do
    [ -f "$f" ] || continue
    found=1
    id="$(basename "$f" .sh)"
    printf '%s  %s\n' "$id" "$(title_of "$f")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S04-01.sh .. S04-12.sh)" >&2; fi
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
  line="${line#scenario_result=* }"
  printf '%s' "$line"
}

LAST_CAPTURE=""

# run_one <id>: runs the scenario script and tees its output to .run/results/last-<id>.txt (LAST_CAPTURE). Returns the scenario's status.
run_one() {
  local id="$1" status=0
  printf '%s' "$id" | grep -Eq '^S04-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S04-01 .. S04-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Most scenarios need the default runtime already running:  bash scripts/start.sh --lab"
      echo "      or let 'bash scripts/run-scenario.sh all' prepare every scenario."
    } >&2
  fi
  return "$status"
}

# prepare_default <id>: stops everything and starts the default runtime (start.sh --lab). Returns 1 on failure.
prepare_default() {
  bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  echo "---- $1: starting the default runtime (bash scripts/start.sh --lab) ----"
  if bash "$PROJECT_DIR/scripts/start.sh" --lab && wait_ready 60; then
    refresh_urls
    return 0
  fi
  echo "---- $1: the runtime did not start or did not become healthy; the scenario is not run ----" >&2
  return 1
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
    for f in "$PROJECT_DIR"/scenarios/S04-[0-9][0-9].sh; do
      [ -f "$f" ] || continue
      id="$(basename "$f" .sh)"
      COUNT=$((COUNT + 1))
      rc=0
      prep="ok"
      prepare_default "$id" || prep="failed"
      word=""
      counts=""
      if [ "$prep" = "ok" ]; then
        run_one "$id" || rc=$?
        word="$(result_word "$LAST_CAPTURE")"
        counts="$(result_counts "$LAST_CAPTURE")"
      fi
      if [ "$prep" != "ok" ]; then
        verdict="FAIL"; counts="(runtime did not start)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "SKIPPED" ]; then
        verdict="SKIPPED"
        SKIPPED=$((SKIPPED + 1))
      elif [ "$rc" -eq 0 ] && [ "$word" = "PASS" ]; then
        verdict="PASS"
        PASSED=$((PASSED + 1))
      elif [ "$rc" -eq 2 ]; then
        verdict="FAIL"; counts="(exit 2: precondition missing)"
        FAILED=$((FAILED + 1))
      elif [ "$rc" -eq 0 ]; then
        verdict="FAIL"; counts="(exit 0 but no scenario_result line)"
        FAILED=$((FAILED + 1))
      else
        verdict="FAIL"
        FAILED=$((FAILED + 1))
      fi
      SUMMARY="$SUMMARY$id  $verdict  $counts  $(title_of "$f")
"
    done
    bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
    [ "$COUNT" -gt 0 ] || die "no scenarios found under scenarios/"
    echo
    echo "================ summary ================"
    printf '%s' "$SUMMARY"
    echo "passed=$PASSED failed=$FAILED skipped=$SKIPPED total=$COUNT"
    [ "$FAILED" -eq 0 ]
    ;;
  *)
    status=0
    run_one "$ARG" || status=$?
    exit "$status"
    ;;
esac
`````

## `scripts/seed.sh`

`````bash
#!/usr/bin/env bash
# seed.sh - re-creates the fixture (100 parcels PP-000001..PP-000100, 383 events) in the running runtime.
#
# Usage (from week-04):  bash scripts/seed.sh
# With the lab endpoints on (bash scripts/start.sh --lab) it calls POST /lab/reset on the running runtime, which forgets every courier
# event and rebuilds the fixture, and prints the JSON answer ({"status":"reset","parcels":100,"events":383}).
# Without lab mode the state is in memory only (ADR-002): the fixture is created at every start and a restart re-creates it; the script
# says so and exits 2.
# Exit status: 0 reset done (HTTP 200); 1 the reset call failed; 2 nothing to do (lab mode is off or nothing is running).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac

refresh_urls
if ! tracking_pid >/dev/null 2>&1; then
  echo "nothing is running: start a runtime first (bash scripts/start.sh --lab); the fixture is created at every start" >&2
  exit 2
fi
if [ "$LAB_ENABLED" != "true" ]; then
  echo "lab mode is off: the fixture lives in memory and a restart re-creates it (bash scripts/stop.sh, then bash scripts/start.sh)."
  echo "For POST /lab/reset without a restart, start with: bash scripts/start.sh --lab"
  exit 2
fi

http_call POST "$BASE_URL/lab/reset"
if [ "$HTTP_CODE" != "200" ]; then
  echo "reset failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>}" >&2
  exit 1
fi
echo "$HTTP_BODY"
`````

## `scripts/start.sh`

`````bash
#!/usr/bin/env bash
# start.sh - starts the courier simulator and ONE ParcelPath tracking runtime in the background (loopback only).
#
# Usage (from week-04):
#   bash scripts/start.sh [--runtime mvc-platform|mvc-virtual|reactive] [--tomcat-threads N] [--lab] [--tls]
#                         [--unbounded-courier] [--courier-delay-ms N] [--no-courier] [--grpc-off] [--heap 512m]
#
#   --runtime X          mvc-platform (default: tracking-mvc, platform threads, REST 20401, gRPC 20402), mvc-virtual (tracking-mvc with
#                        spring.threads.virtual.enabled=true) or reactive (tracking-reactive, WebFlux REST 20404, no gRPC, no TLS)
#   --tomcat-threads N   Tomcat worker threads, 1..500 (default PARCELPATH_TOMCAT_THREADS or 200). Ignored by the reactive runtime.
#   --lab                enable the /lab/* endpoints and the lab-only options (parcelpath.lab.enabled=true)
#   --tls                add the TLS connector on 20403 (mvc runtimes only; needs: bash scripts/tls-setup.sh)
#   --unbounded-courier  flawed baseline: the ETA call waits without any timeout or deadline (needs --lab)
#   --courier-delay-ms N default delay of the courier simulator, 0..10000 (default 0)
#   --no-courier         do not start the courier simulator (a healthy one that already runs is left alone)
#   --grpc-off           do not start the gRPC server on 20402 (mvc runtimes only)
#   --heap 512m          -Xmx of the JVM (default PARCELPATH_HEAP or 512m)
# There is no --port: the ports are fixed (20401 REST, 20402 gRPC, 20403 TLS, 20404 WebFlux, 20405 courier simulator).
#
# What it does, in order: validates, builds when an artefact is missing or stale, stops a running tracking runtime (the courier simulator
# is kept and reused when it is healthy), refuses to start when a needed port is in use by a process that is not ours, starts the courier
# simulator, generates a NEW courier token into .run/courier-token (mode 600, 48 hex characters) at EVERY start, starts the runtime
# and waits at most 60 seconds for REST (GET /actuator/health), gRPC (TCP connect), TLS (GET with the local certificate) and the
# courier (GET /courier/health). On success it prints one line:
#   started runtime=<mode> rest=<url> grpc=<host:port|off> tls=<url|off> courier=<url|off> lab=<true|false>
# and records .run/tracking.pid, mode, port (20401 or 20404), lab, tls-enabled, grpc, courier.pid. On failure it prints the last 30 log lines,
# stops what it started and exits 1. Exit status: 0 started, 1 any failure.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient SPRING_*,
# SERVER_*, PARCELPATH_*, PB_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by unsetting everything else
# inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java', because a value after 'env' would sit
# on a command line. Only non-secret flags are program arguments or system properties.
# SECRETS: the courier token goes to the JVM ONLY as environment variable PB_COURIER_TOKEN and the TLS keystore password ONLY as
# PB_TLS_KEYSTORE_PASSWORD (read from .run/tls/keystore.pass); neither is on a command line or printed. Same-user visibility through
# 'ps eww' and the files under .run/ (mode 600) is an accepted local-lab residual risk (known defect 11, check C-17).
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
HEAP="${PARCELPATH_HEAP:-}"
THREADS="${PARCELPATH_TOMCAT_THREADS:-}"
HEAP_SRC="script default"
THREADS_SRC="application default (200)"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src PARCELPATH_HEAP)"; else HEAP="512m"; fi
if [ -n "$THREADS" ]; then THREADS_SRC="$(env_src PARCELPATH_TOMCAT_THREADS)"; fi
RUNTIME="mvc-platform"
LAB="false"
TLS="false"
UNBOUNDED="false"
DELAY="0"
NO_COURIER="false"
GRPC_OFF="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --runtime) need_val "$@"; RUNTIME="$2"; shift 2 ;;
    --tomcat-threads) need_val "$@"; THREADS="$2"; THREADS_SRC="flag --tomcat-threads"; shift 2 ;;
    --lab) LAB="true"; shift ;;
    --tls) TLS="true"; shift ;;
    --unbounded-courier) UNBOUNDED="true"; shift ;;
    --courier-delay-ms) need_val "$@"; DELAY="$2"; shift 2 ;;
    --no-courier) NO_COURIER="true"; shift ;;
    --grpc-off) GRPC_OFF="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20401 REST, 20402 gRPC, 20403 TLS, 20404 WebFlux, 20405 courier simulator)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation (before anything is built or stopped)
case "$RUNTIME" in
  mvc-platform|mvc-virtual|reactive) ;;
  *) die "--runtime must be mvc-platform, mvc-virtual or reactive" ;;
esac
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 512m or 2g"
if [ -n "$THREADS" ]; then range_check "--tomcat-threads" "$THREADS" 1 500; fi
range_check "--courier-delay-ms" "$DELAY" 0 10000
if [ "$UNBOUNDED" = "true" ] && [ "$LAB" != "true" ]; then
  die "--unbounded-courier is the flawed lab baseline (no timeout, no deadline): it is refused without --lab"
fi
if [ "$RUNTIME" = "reactive" ] && [ "$TLS" = "true" ]; then
  die "--tls is supported by the mvc runtimes only (the WebFlux variant has no TLS connector, known defect 4); use --runtime mvc-platform or mvc-virtual"
fi
if [ "$RUNTIME" = "reactive" ] && [ "$GRPC_OFF" = "true" ]; then
  die "--grpc-off is only meaningful for the mvc runtimes (the WebFlux variant has no gRPC server)"
fi
if [ "$TLS" = "true" ]; then
  if [ ! -f "$RUN_DIR/tls/keystore.p12" ] || [ ! -s "$RUN_DIR/tls/keystore.pass" ] || [ ! -f "$RUN_DIR/tls/parcelpath-localhost.pem" ]; then
    log "TLS needs a local keystore, its password file and the certificate in .run/tls/ (none exists yet). Create them with:"
    log "  bash scripts/tls-setup.sh"
    exit 1
  fi
fi
if [ "$RUNTIME" = "reactive" ] && [ -n "$THREADS" ]; then
  log "note: --tomcat-threads / PARCELPATH_TOMCAT_THREADS has no effect on the reactive runtime (Netty event loops); it is not passed"
fi
if [ "$NO_COURIER" = "true" ] && [ "$DELAY" != "0" ]; then
  log "note: --courier-delay-ms is ignored with --no-courier"
fi

require_java21
need_cmd curl
ensure_built

# ---- 3. scrub the ambient environment of THIS script (exported variables only); the JVM gets a cleaned environment anyway
SCRUBBED=""
for _prefix in PARCELPATH_ SPRING_ SERVER_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      PARCELPATH_HEAP|PARCELPATH_TOMCAT_THREADS) ;;   # consumed above as tunable defaults, not "ignored"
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

# ---- 4. derived settings
case "$RUNTIME" in
  reactive) REST_P="$REACTIVE_PORT"; JAR_REL="$REACTIVE_JAR_REL"; GRPC="off" ;;
  *) REST_P="$REST_PORT"; JAR_REL="$MVC_JAR_REL"; GRPC="on"; if [ "$GRPC_OFF" = "true" ]; then GRPC="off"; fi ;;
esac
REST_URL="http://127.0.0.1:$REST_P"
COURIER_BASE="http://127.0.0.1:$COURIER_PORT"
TLS_CERT="$RUN_DIR/tls/parcelpath-localhost.pem"

mkdir -p "$RUN_DIR/logs"
chmod 700 "$RUN_DIR" "$RUN_DIR/logs" 2>/dev/null || true

# ---- 5. stop a running tracking runtime (the healthy courier simulator is kept and reused), check the ports
bash "$PROJECT_DIR/scripts/stop.sh" --keep-courier || true
check_port_free() { # port label
  if port_in_use "$1"; then
    log "ERROR: port $1 ($2) is already in use by a process that is not ours (it has no matching .run pid file). Stop that process or free the port:"
    port_owner_hint "$1"
    exit 1
  fi
}
check_port_free "$REST_P" "REST of the $RUNTIME runtime"
if [ "$GRPC" = "on" ]; then check_port_free "$GRPC_PORT" "gRPC"; fi
if [ "$TLS" = "true" ]; then check_port_free "$TLS_PORT" "TLS"; fi

# ---- 6. report: effective settings and their source
log "effective runtime         = $RUNTIME"
log "effective lab endpoints   = $LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
if [ "$RUNTIME" = "reactive" ]; then
  log "effective tomcat threads  = n/a (reactive)"
elif [ -n "$THREADS" ]; then
  log "effective tomcat threads  = $THREADS  (source: $THREADS_SRC)"
else
  log "effective tomcat threads  = $THREADS_SRC"
fi
log "effective grpc / tls      = $GRPC / $(if [ "$TLS" = "true" ]; then echo on; else echo off; fi)"
log "effective unbounded ETA   = $UNBOUNDED"
if [ "$NO_COURIER" = "true" ]; then
  log "effective courier         = not started by this call (--no-courier)"
else
  log "effective courier delay   = $DELAY ms"
fi
if [ -n "$SCRUBBED" ]; then
  log "ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment):$SCRUBBED"
else
  log "ignored inherited variables: none"
fi

# ---- 7. courier simulator
COURIER_STARTED_NOW="false"
if [ "$NO_COURIER" = "false" ]; then
  if ! start_courier "$DELAY"; then
    die "the courier simulator could not be started (see above)"
  fi
  if [ "$COURIER_REUSED" = "false" ]; then COURIER_STARTED_NOW="true"; fi
fi

# abort_start <message>: prints the message and the last 30 log lines, stops what this call started, exits 1.
abort_start() {
  log "$1"
  if [ -f "$TRACKING_LOG" ]; then
    log "last 30 lines of .run/logs/tracking.log:"
    tail -n 30 "$TRACKING_LOG" >&2 || true
  fi
  if [ "$COURIER_STARTED_NOW" = "true" ]; then
    bash "$PROJECT_DIR/scripts/stop.sh" >/dev/null 2>&1 || true
  else
    bash "$PROJECT_DIR/scripts/stop.sh" --keep-courier >/dev/null 2>&1 || true
  fi
  exit 1
}

# ---- 8. secrets of this start: a NEW courier token every time (48 hex characters from /dev/urandom), the keystore password from .run/tls/
TOKEN="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
[ "${#TOKEN}" -eq 48 ] || abort_start "could not generate the courier token"
printf '%s' "$TOKEN" > "$COURIER_TOKEN_FILE"
chmod 600 "$COURIER_TOKEN_FILE"
TLSPW=""
if [ "$TLS" = "true" ]; then
  TLSPW="$(cat "$RUN_DIR/tls/keystore.pass")"
  [ -n "$TLSPW" ] || abort_start "empty .run/tls/keystore.pass: run 'bash scripts/tls-setup.sh --force'"
fi

# ---- 9. the JVM command: only non-secret flags (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JVM_OPTS=("-Xmx$HEAP")
APP_ARGS=("--parcelpath.lab.enabled=$LAB" "--parcelpath.courier.base-url=$COURIER_BASE")
if [ "$RUNTIME" != "reactive" ]; then
  if [ "$RUNTIME" = "mvc-virtual" ]; then
    APP_ARGS+=("--spring.threads.virtual.enabled=true")
  else
    APP_ARGS+=("--spring.threads.virtual.enabled=false")
  fi
  if [ -n "$THREADS" ]; then APP_ARGS+=("--server.tomcat.threads.max=$THREADS"); fi
  if [ "$GRPC" = "off" ]; then APP_ARGS+=("--parcelpath.grpc.enabled=false"); fi
  if [ "$TLS" = "true" ]; then
    APP_ARGS+=("--parcelpath.tls.enabled=true" "--parcelpath.tls.keystore-path=$RUN_DIR/tls/keystore.p12")
  fi
fi
if [ "$UNBOUNDED" = "true" ]; then APP_ARGS+=("--parcelpath.lab.unbounded-courier=true"); fi

: > "$TRACKING_LOG"
rm -f "$TRACKING_PID_FILE"
# If an ambient exported variable happens to have the name of one of this script's variables (TOKEN, TLSPW, JAR_REL ...), a plain
# assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java starts.
# 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n TOKEN TLSPW JAR_REL JVM_OPTS APP_ARGS PROJECT_DIR TRACKING_LOG
# The environment is assembled inside a subshell that then exec's java, so the secrets live only in that process's environment (never in
# an argument list). $! is the pid of the subshell, which becomes the JVM a moment later.
(
  cd "$PROJECT_DIR"
  _scrub_environment
  export PB_COURIER_TOKEN="$TOKEN"
  if [ -n "$TLSPW" ]; then export PB_TLS_KEYSTORE_PASSWORD="$TLSPW"; fi
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_REL" "${APP_ARGS[@]}" >> "$TRACKING_LOG" 2>&1 < /dev/null
) &
TPID="$!"
echo "$TPID" > "$TRACKING_PID_FILE"
unset TOKEN TLSPW

printf '%s\n' "$RUNTIME" > "$RUN_DIR/mode"
printf '%s\n' "$REST_P" > "$RUN_DIR/port"
printf '%s\n' "$LAB" > "$RUN_DIR/lab"
printf '%s\n' "$TLS" > "$RUN_DIR/tls-enabled"   # not ".run/tls": that name is the keystore directory
if [ "$GRPC" = "on" ]; then printf 'true\n' > "$RUN_DIR/grpc"; else printf 'false\n' > "$RUN_DIR/grpc"; fi

# ---- 10. bounded wait (60 s): REST UP, gRPC port open, TLS answering with the local certificate, courier UP
ready_all() {
  local body
  body="$(curl -sS --max-time 2 "$REST_URL/actuator/health" 2>/dev/null || true)"
  printf '%s' "$body" | grep -Eq '"status" *: *"UP"' || return 1
  if [ "$GRPC" = "on" ]; then port_in_use "$GRPC_PORT" || return 1; fi
  if [ "$TLS" = "true" ]; then
    body="$(curl -sS --max-time 2 --cacert "$TLS_CERT" "https://localhost:$TLS_PORT/actuator/health" 2>/dev/null || true)"
    printf '%s' "$body" | grep -Eq '"status" *: *"UP"' || return 1
  fi
  if [ "$NO_COURIER" = "false" ]; then courier_healthy || return 1; fi
  return 0
}

START_TS="$(date +%s)"
DEADLINE=$((START_TS + 60))
READY="false"
while [ "$(date +%s)" -lt "$DEADLINE" ]; do
  if ! tracking_pid >/dev/null 2>&1; then
    # the recorded pid is the subshell that becomes java; accept it for the first 5 seconds, then insist on the jar name
    if ! kill -0 "$TPID" 2>/dev/null || [ $(( $(date +%s) - START_TS )) -ge 5 ]; then break; fi
  fi
  if ready_all; then READY="true"; break; fi
  sleep 0.5
done

if [ "$READY" != "true" ]; then
  abort_start "the runtime did not become ready within 60 seconds (or exited); runtime=$RUNTIME"
fi

if [ "$GRPC" = "on" ]; then GRPC_OUT="127.0.0.1:$GRPC_PORT"; else GRPC_OUT="off"; fi
if [ "$TLS" = "true" ]; then TLS_OUT="https://localhost:$TLS_PORT"; else TLS_OUT="off"; fi
if courier_healthy; then COURIER_OUT="$COURIER_BASE"; else COURIER_OUT="off"; fi
log "pid $TPID, log .run/logs/tracking.log, courier token file .run/courier-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)"
printf 'started runtime=%s rest=%s grpc=%s tls=%s courier=%s lab=%s\n' "$RUNTIME" "$REST_URL" "$GRPC_OUT" "$TLS_OUT" "$COURIER_OUT" "$LAB"
exit 0
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the ParcelPath tracking runtime and the courier simulator recorded in .run/. Idempotent.
#
# Usage (from week-04):
#   bash scripts/stop.sh                 stop the tracking runtime, then the courier simulator
#   bash scripts/stop.sh --keep-courier  stop only the tracking runtime (start.sh uses this when it restarts the runtime)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in its
# pid file after checking that the process really is one of ours (jar name or CourierSimMain in the command line; guards against pid
# reuse). It never uses pkill or killall and never signals anything else. Removes .run/tracking.pid, courier.pid (unless kept), mode,
# port, lab, tls-enabled and grpc (the .run/tls/ keystore folder is never touched). The courier token file is left in place (mode 600) until: bash scripts/reset.sh --yes
# Exit status: 0 always (nothing running is not an error).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

KEEP_COURIER="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --keep-courier) KEEP_COURIER="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

stop_process "tracking runtime" "$TRACKING_PID_FILE" 10 "tracking-mvc-1.0.0.jar" "tracking-reactive-1.0.0.jar"
rm -f "$RUN_DIR/mode" "$RUN_DIR/port" "$RUN_DIR/lab" "$RUN_DIR/tls-enabled" "$RUN_DIR/grpc"

if [ "$KEEP_COURIER" = "true" ]; then
  log "courier simulator: left running (--keep-courier)"
else
  stop_courier
fi
exit 0
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - runs the unit and integration tests with Maven and prints a short summary.
#
# Usage (from week-04):
#   bash scripts/test.sh                       mvn -q test         (all modules)
#   bash scripts/test.sh --module NAME         mvn -q -pl backend/NAME -am test
#       NAME is one of: core, grpc-contract, tracking-mvc, tracking-reactive, courier-sim, lab-tools
#
# The Spring tests (tracking-mvc, tracking-reactive) start their OWN servers on ephemeral ports (server.port=0, gRPC and TLS port 0) with
# a fake courier on an ephemeral port, so they need NO running lab and do not collide with ports 20401-20405. A lab that is running does
# not matter for them.
# Every ambient setting that Spring would read from the process environment (PARCELPATH_*, SPRING_*, SERVER_*, MANAGEMENT_*, PB_*)
# is removed first: a leftover value from .env, a start.sh experiment or your shell would silently change what the
# tests expect. The first run needs internet access so Maven can download the pinned dependencies. Output is also saved under
# .run/results/ (it contains no secret). The exit status is Maven's. Tests only prove what they assert; see docs/17-VERIFICATION.md.
# Exit status: 0 all tests passed; non-zero Maven's status; 1 usage error.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

MODULE=""
while [ $# -gt 0 ]; do
  case "$1" in
    --module) need_val "$@"; MODULE="$2"; shift 2 ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done
case "$MODULE" in
  ''|core|grpc-contract|tracking-mvc|tracking-reactive|courier-sim|lab-tools) ;;
  *) die "--module must be one of: core, grpc-contract, tracking-mvc, tracking-reactive, courier-sim, lab-tools" ;;
esac

require_java21
need_cmd mvn

for _prefix in PARCELPATH_ SPRING_ SERVER_ MANAGEMENT_ PB_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

log "note: the Spring tests start their own servers on ephemeral ports and need no running lab (a running lab is not touched)"
OUT="$(result_file test)"
status=0
if [ -n "$MODULE" ]; then
  log "running: mvn -q -pl backend/$MODULE -am test"
  ( cd "$PROJECT_DIR" && mvn -q -pl "backend/$MODULE" -am test ) 2>&1 | tee "$OUT" || status=$?
else
  log "running: mvn -q test   (all modules)"
  ( cd "$PROJECT_DIR" && mvn -q test ) 2>&1 | tee "$OUT" || status=$?
fi

echo
echo "== Surefire summary (module reports under backend/*/target/surefire-reports; quiet mode prints only failures above) =="
REPORTS="$(find "$PROJECT_DIR/backend" -path '*/target/surefire-reports/*.txt' -type f 2>/dev/null || true)"
if [ -n "$MODULE" ]; then
  REPORTS="$(printf '%s\n' "$REPORTS" | grep -F "/backend/$MODULE/" || true)"
fi
if [ -n "$REPORTS" ]; then
  printf '%s\n' "$REPORTS" | while IFS= read -r f; do grep -h '^Tests run:' "$f" || true; done | awk '
    { for (i = 1; i <= NF; i++) {
        if ($i == "run:") r += $(i + 1) + 0
        if ($i == "Failures:") f += $(i + 1) + 0
        if ($i == "Errors:") e += $(i + 1) + 0
        if ($i == "Skipped:") s += $(i + 1) + 0 } }
    END { printf "tests_run=%d failures=%d errors=%d skipped=%d\n", r, f, e, s }'
else
  echo "no surefire report files found"
fi
echo "maven_exit_status=$status"
exit "$status"
`````

## `scripts/tls-setup.sh`

`````bash
#!/usr/bin/env bash
# tls-setup.sh - creates the local self-signed TLS material for the optional TLS connector (start.sh --tls, port 20403).
#
# Usage (from week-04):  bash scripts/tls-setup.sh [--force]
# Creates .run/tls/ (mode 700) containing
#   keystore.p12                PKCS12 keystore, alias parcelpath, RSA 2048, CN=localhost, SAN DNS:localhost and IP:127.0.0.1, valid 30 days
#   keystore.pass               random 32-character password (mode 600, NEVER printed, never on a command line: keytool reads it with
#                               -storepass:file and -keypass:file; the JVM gets it later as PB_TLS_KEYSTORE_PASSWORD)
#   parcelpath-localhost.pem    the certificate in PEM form: the trust anchor for 'curl --cacert' and for the lab tools '--cacert'
# It refuses to overwrite an existing keystore unless --force (which replaces keystore, password and certificate together). It prints
# the SHA-256 fingerprint line of the new certificate: compare it with 'openssl x509 -in .run/tls/parcelpath-localhost.pem -noout
# -fingerprint -sha256' if you want to be sure the file you trust is the one that was created.
# The certificate is self-signed and is trusted only where you pass the PEM explicitly (known defect 6); it expires after 30 days.
# UNVERIFIED (check C-06): keytool options -storepass:file, -keypass:file, -ext SAN=... and -exportcert -rfc on the macOS JDK 21; if keytool
# rejects an option, the symptom is its usage text and this script removes the partial files and exits 1.
# Exit status: 0 created; 1 refused (keystore exists) or keytool failed.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

FORCE="false"
while [ $# -gt 0 ]; do
  case "$1" in
    --force) FORCE="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

need_cmd keytool
TLS_DIR="$RUN_DIR/tls"
KEYSTORE="$TLS_DIR/keystore.p12"
PASSFILE="$TLS_DIR/keystore.pass"
PEM="$TLS_DIR/parcelpath-localhost.pem"

if [ -e "$KEYSTORE" ] && [ "$FORCE" != "true" ]; then
  log "a keystore already exists: ${KEYSTORE#"$PROJECT_DIR"/}. Nothing was changed. Use --force to replace it (new password, new certificate)."
  exit 1
fi
if [ -L "$TLS_DIR" ] || [ -L "$RUN_DIR" ]; then
  die "$RUN_DIR or $TLS_DIR is a symbolic link; refusing to write key material there"
fi

mkdir -p "$TLS_DIR"
chmod 700 "$RUN_DIR" "$TLS_DIR"
rm -f "$KEYSTORE" "$PASSFILE" "$PEM"

# 32 random characters (hex) from /dev/urandom; written with the umask 077 and then chmod 600; never echoed.
od -An -N24 -tx1 /dev/urandom | tr -d ' \n' | cut -c1-32 > "$PASSFILE"
chmod 600 "$PASSFILE"
[ "$(wc -c < "$PASSFILE" | tr -d ' ')" -ge 32 ] || { rm -f "$PASSFILE"; die "could not generate the keystore password"; }

cleanup_partial() { rm -f "$KEYSTORE" "$PASSFILE" "$PEM"; }

log "generating the key pair and the self-signed certificate (valid 30 days)"
if ! keytool -genkeypair -alias parcelpath -keyalg RSA -keysize 2048 -validity 30 \
    -dname "CN=localhost" -ext "SAN=dns:localhost,ip:127.0.0.1" \
    -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" -keypass:file "$PASSFILE" >/dev/null; then
  cleanup_partial
  die "keytool -genkeypair failed (UNVERIFIED options, check C-06); partial files removed"
fi
chmod 600 "$KEYSTORE"

log "exporting the certificate as PEM"
if ! keytool -exportcert -rfc -alias parcelpath -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" -file "$PEM" >/dev/null; then
  cleanup_partial
  die "keytool -exportcert failed (UNVERIFIED options, check C-06); partial files removed"
fi
chmod 600 "$PEM"

FINGERPRINT="$(keytool -list -alias parcelpath -storetype PKCS12 -keystore "$KEYSTORE" -storepass:file "$PASSFILE" 2>/dev/null | grep -E 'SHA-?256' | sed -n '1p' || true)"
echo "created ${KEYSTORE#"$PROJECT_DIR"/}  (password in ${PASSFILE#"$PROJECT_DIR"/}, mode 600, not printed)"
echo "created ${PEM#"$PROJECT_DIR"/}  (trust anchor for curl --cacert and lab tools --cacert)"
if [ -n "$FINGERPRINT" ]; then
  echo "$FINGERPRINT"
else
  echo "fingerprint line not found in 'keytool -list' output; compare with: openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -fingerprint -sha256"
fi
echo "next: bash scripts/start.sh --tls --lab"
`````

