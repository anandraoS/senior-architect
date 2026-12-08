# Source listing C - scripts and scenarios

Status: GENERATED / NOT EXECUTED. Produced by `00-foundation/shared/tools/gen-source-listing.sh` from the files on disk; do not hand-edit.
Regenerate after any source change: `bash 00-foundation/shared/tools/gen-source-listing.sh week-08` (run from the repository root).

Every shell script, scenario script and scenario fixture.

Every file is shown completely. The sha256 lets you check that a copy of the file is identical to the one listed.

## Index

| # | File | Lines | sha256 |
|---|---|---|---|
| 1 | `scenarios/S08-01.sh` | 172 | `556cb6ae19da2d1e10aa91f111de2c255aa4bb4587bf2f05af22de6626b5ace7` |
| 2 | `scenarios/S08-02.sh` | 242 | `3c2b3ef58a5b496d354c2924d718cbf844eefc51ea9de79c4752e7387fa62496` |
| 3 | `scenarios/S08-03.sh` | 154 | `f62b3af11adc2f97ccfe741c52cc717bcefcae5c5cdd49b0f9c72336f6216e11` |
| 4 | `scenarios/S08-04.sh` | 197 | `e2edc082161164bc4815ff5451d81a886d4234898310763eae0d920939a6d6e3` |
| 5 | `scenarios/S08-05.sh` | 185 | `00b6659b18f5e332b6d6d2aed8f50538076666b4f2ca7a822c1124441baa28d1` |
| 6 | `scenarios/S08-06.sh` | 179 | `95505af47da64c4abe1bfdbd3ee83b1872a02208df0479329235c6aa8e638bad` |
| 7 | `scenarios/S08-07.sh` | 193 | `4623ee157367dbe28bc61b6f923489efd879678737c362bd2d5473e20e4eda61` |
| 8 | `scenarios/S08-08.sh` | 208 | `9047591dc14ddb0b767bdc78692fbd73a0c916c68470e938f2d3a4ba3ba2d3ca` |
| 9 | `scenarios/S08-09.sh` | 172 | `733334a095c1e21767fa3d549364a8242ec4eb1cfa99d906a585af593b35ebad` |
| 10 | `scenarios/S08-10.sh` | 287 | `a83c9fc28283b6b68094fb50121f326098ab699c858679a587bd3f1fa12b285b` |
| 11 | `scenarios/S08-11.sh` | 197 | `558f1e779daab0cfe3f14f7d216e8381b66a4272e45bf781676cab0836706a37` |
| 12 | `scenarios/S08-12.sh` | 285 | `3e9651e13a5d0563210ad433696dba3f74c03790436ecdafe63268bace748e1a` |
| 13 | `scripts/build.sh` | 54 | `d6b71aa1046c1b645af07b675b09040d17b2caac6f102902a3e502dd8eba4243` |
| 14 | `scripts/db-down.sh` | 34 | `4c140228408f5f7a4cad17930f23c8c3f5fccb6d61ce3dc7cb8a902adafeefc1` |
| 15 | `scripts/db-up.sh` | 80 | `d2c8c61dece1950ef0ea9df44306192195d7e7809d6a8e4bd865a32bce12c2eb` |
| 16 | `scripts/health.sh` | 50 | `ac0af04fd7597cac7542831ca9132fda347be0248938f83885bb97eee7094e2f` |
| 17 | `scripts/lib.sh` | 941 | `a65dbdf3b8c11dae8148ba77d2fe97d124cbc8fef7c599c55eb73caf51eea87b` |
| 18 | `scripts/reset.sh` | 48 | `5425070c958d98fa4a46bcef5c4bf7fdb71eeadbc6279a190ac6a4babe0fb8a6` |
| 19 | `scripts/run-scenario.sh` | 165 | `64aca2db2c1bda01b6b2d3aa2c839f6bfab8c1f46381bdb453b2fabc7b2a3ca6` |
| 20 | `scripts/start.sh` | 240 | `0423ef8a9094a3c1965996bf71e3ca9a1a20110a95d8b63a4765158dce7e0d7e` |
| 21 | `scripts/stop.sh` | 25 | `6cc0e8d60142b60b6c75b9dddddef1416c56ed9b1aeb06a092da4996a42cf00f` |
| 22 | `scripts/test.sh` | 162 | `e719e48bec06014d9c36d459d3b613194479190c75e6569d72e779d2e41abd00` |

## `scenarios/S08-01.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-01
# Title            : The story on both apps: earn 100, redeem 30, balance 70; the event-sourced app can also replay the past, the CRUD baseline cannot
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Member M1 earns 100 points (version 1) and redeems 30 (version 2). Whatever the internal structure of the wallet (an append-only
#                    event stream with an asynchronous read model, or one mutable balance row), the member must see the same business result:
#                    wallet balance 70 at version 2, a history of two entries with balanceAfter 100 and 70, and a /balance read that reaches
#                    70 / asOfVersion 2 / stale false (the event-sourced read model catches up asynchronously, the baseline is always current).
#                    Only the event-sourced app can answer "what was the balance as of version 1" (100) and "as of version 0" (0); the baseline
#                    answers 501 not_supported. /lab/events shows exactly two stored events with the current (schema v2) payloads.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself through start_app (always --lab, in-memory storage,
#                    automatic projection) and stops them again in its EXIT trap, also on failure or Ctrl-C.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-01   or   bash scenarios/S08-01.sh)
# Commands         : start_app eventsourced ; start_app crud ; per app: lab_reset ; GET /lab/info ; POST /api/v1/members/M1/earn (c-0001, 100) ;
#                    POST .../redeem (c-0002, 30) ; GET .../wallet ; await_projection M1 2 ; GET .../balance ; GET .../history ;
#                    eventsourced: GET /lab/events, GET .../wallet?asOfVersion=1 and =0 ; crud: GET .../wallet?asOfVersion=1
# Assertions       : 38 fixed assertions = 2 apps x 13 + 9 (event-sourced extras) + 2 (crud extras) + 1 (parity).
#                    Per app (13): /lab/info names the application (1); the earn answers 201 (1) and its raw body is exactly
#                    {"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100} (1; on the baseline the
#                    eventId is only checked against TX-nnnnnn); the redeem answers 201 (1) with the body EV-000002 (baseline TX-nnnnnn), version 2,
#                    PointsRedeemed, 30, balance 70 (1); /wallet balance 70 (1) and version 2
#                    (1); the read model catches up to version 2 within the bounded wait (1); /balance balance 70 (1), asOfVersion 2 (1), stale
#                    false (1); /history balanceAfter values are 100,70 (1) and the types in order are PointsEarned,PointsRedeemed (1).
#                    Event-sourced extras (9): /lab/events holds exactly 2 events (1); the raw payloads are {"points":100,"reason":"UNSPECIFIED"}
#                    (1) and {"points":30,"reason":"UNSPECIFIED"} (1); both schemaVersion values are 2 (1); wallet?asOfVersion=1 answers 200 (1)
#                    with balance 100 (1) and version 1 (1); wallet?asOfVersion=0 gives balance 0 (1) and version 0 (1). CRUD extras (2):
#                    wallet?asOfVersion=1 answers 501 (1) with error not_supported (1). Parity (1, for the second app): the raw /wallet body of
#                    the baseline equals the one of the event-sourced app.
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): both apps give balance 70 at version 2 with identical /wallet bodies; the event-sourced app also
#                    answers 100 for version 1 and 0 for version 0 and holds exactly two v2 events; the baseline refuses time travel with 501.
# Diagnostic hypotheses: balance 0 / stale true for a long time on the event-sourced app means the projection worker is not running (see
#                    .run/eventsourced.log and GET /lab/projection/status); a 201 with another eventId means the lab reset did not restart the
#                    position counter; a wrong balanceAfter means the projector computed the balance from the wrong base.
# Fix              : keep the HTTP contract of the brief (section 3) identical in both apps and re-run the shared contract suites (scripts/test.sh).
# Rollback         : n/a (the lab reset restores an empty ledger; nothing outside .run/ is written).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-01 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-01 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-01)"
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
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }

  echo "== S08-01 the story on the event-sourced app and on the CRUD baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  FIRST_WALLET=""
  N=0
  for A in eventsourced crud; do
    N=$((N + 1))
    # The exact event ids are only pinned for the event-sourced app (EV-000001, EV-000002); the baseline numbers its transactions
    # TX-nnnnnn from its own counter, so there only the pattern is asserted.
    if [ "$A" = "eventsourced" ]; then ID1="EV-000001"; ID2="EV-000002"; else ID1="TX-[0-9]{6}"; ID2="TX-[0-9]{6}"; fi
    echo
    echo "-- step 2.$N: $A --"
    lab_reset "$A"
    api "$A" GET /lab/info
    assert_eq "$A: /lab/info names the application" "$A" "$(json_val "$HTTP_BODY" application)"

    earn "$A" M1 c-0001 100
    E_CODE="$HTTP_CODE"
    E_BODY="$HTTP_BODY"
    echo "earn 100: HTTP $E_CODE $E_BODY"
    redeem "$A" M1 c-0002 30
    R_CODE="$HTTP_CODE"
    R_BODY="$HTTP_BODY"
    echo "redeem 30: HTTP $R_CODE $R_BODY"
    assert_eq "$A: the earn answers 201" "201" "$E_CODE"
    assert_contains "$A: earn body keeps the contract field order and values" "$E_BODY" "^\{\"memberId\":\"M1\",\"eventId\":\"$ID1\",\"version\":1,\"type\":\"PointsEarned\",\"points\":100,\"balance\":100\}\$"
    assert_eq "$A: the redeem answers 201" "201" "$R_CODE"
    assert_contains "$A: redeem body keeps the contract field order and values" "$R_BODY" "^\{\"memberId\":\"M1\",\"eventId\":\"$ID2\",\"version\":2,\"type\":\"PointsRedeemed\",\"points\":30,\"balance\":70\}\$"

    # /wallet is strongly consistent: it is right at once, even on the event-sourced app (snapshot plus tail, never the read model).
    api "$A" GET /api/v1/members/M1/wallet
    W_BODY="$HTTP_BODY"
    echo "wallet: HTTP $HTTP_CODE $W_BODY"
    assert_eq "$A: wallet balance" "70" "$(json_val "$W_BODY" balance)"
    assert_eq "$A: wallet version" "2" "$(json_val "$W_BODY" version)"

    # /balance and /history come from the read model: eventually consistent on the event-sourced app, so wait (bounded 5 s).
    if await_projection "$A" M1 2; then P="caught up"; else P="timeout"; fi
    assert_eq "$A: the read model catches up to version 2 (bounded wait)" "caught up" "$P"
    api "$A" GET /api/v1/members/M1/balance
    B_BODY="$HTTP_BODY"
    echo "balance: HTTP $HTTP_CODE $B_BODY"
    assert_eq "$A: balance from the read model" "70" "$(json_val "$B_BODY" balance)"
    assert_eq "$A: balance asOfVersion" "2" "$(json_val "$B_BODY" asOfVersion)"
    assert_eq "$A: balance is not stale" "false" "$(json_val "$B_BODY" stale)"
    api "$A" GET /api/v1/members/M1/history
    H_BODY="$HTTP_BODY"
    echo "history: HTTP $HTTP_CODE $H_BODY"
    assert_eq "$A: history balanceAfter values in version order" "100,70" "$(all_vals "$H_BODY" balanceAfter)"
    assert_eq "$A: history types in version order" "PointsEarned,PointsRedeemed" "$(all_vals "$H_BODY" type)"

    if [ "$A" = "eventsourced" ]; then
      echo
      echo "-- step 3: eventsourced, the stored events and time travel --"
      api "$A" GET "/lab/events?member=M1"
      EV_BODY="$HTTP_BODY"
      echo "events: HTTP $HTTP_CODE $EV_BODY"
      assert_eq "$A: exactly two events are stored" "2" "$(count_of "$EV_BODY" '"eventId":"EV-[0-9]{6}"')"
      assert_contains "$A: the first raw payload is a v2 PointsEarned" "$EV_BODY" '"payload":\{"points":100,"reason":"UNSPECIFIED"\}'
      assert_contains "$A: the second raw payload is a v2 PointsRedeemed" "$EV_BODY" '"payload":\{"points":30,"reason":"UNSPECIFIED"\}'
      assert_eq "$A: both events carry schemaVersion 2" "2,2" "$(all_vals "$EV_BODY" schemaVersion)"
      api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=1"
      T1_CODE="$HTTP_CODE"
      T1_BODY="$HTTP_BODY"
      echo "as of version 1: HTTP $T1_CODE $T1_BODY"
      assert_eq "$A: time travel to version 1 answers 200" "200" "$T1_CODE"
      assert_eq "$A: balance as of version 1" "100" "$(json_val "$T1_BODY" balance)"
      assert_eq "$A: version as of version 1" "1" "$(json_val "$T1_BODY" version)"
      api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=0"
      T0_BODY="$HTTP_BODY"
      echo "as of version 0: HTTP $HTTP_CODE $T0_BODY"
      assert_eq "$A: balance as of version 0" "0" "$(json_val "$T0_BODY" balance)"
      assert_eq "$A: version as of version 0" "0" "$(json_val "$T0_BODY" version)"
      FIRST_WALLET="$W_BODY"
    else
      echo
      echo "-- step 3: crud, no time travel and the same wallet --"
      api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=1"
      echo "as of version 1: HTTP $HTTP_CODE $HTTP_BODY"
      assert_eq "$A: time travel answers 501" "501" "$HTTP_CODE"
      assert_eq "$A: time travel error code" "not_supported" "$(json_val "$HTTP_BODY" error)"
      assert_eq "$A: the wallet body equals the event-sourced app's" "$FIRST_WALLET" "$W_BODY"
    fi
  done
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-02.sh`

`````bash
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
`````

## `scenarios/S08-03.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-03
# Title            : A duplicate command is ignored by the event-sourced app and earns twice on the CRUD baseline (the pinned flaw)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : A mobile client that times out retries the same command. With an idempotency key (commandId) the retry must not earn the
#                    points twice. The event-sourced app keeps (member, commandId) unique in its event store: the same command again answers 200
#                    with the header Idempotent-Replay: true and the SAME body as the first answer (rebuilt from the stored event: its version,
#                    its id, the balance AT THAT VERSION, even after later events), nothing is appended; the same commandId with other points or
#                    another command type is 409 command_conflict. The CRUD baseline validates the commandId and ignores it: the retry earns
#                    again (balance 200 after two earns of 100 with the same commandId). That contrast is the point of the scenario.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-03   or   bash scenarios/S08-03.sh)
# Commands         : start_app eventsourced ; start_app crud ; eventsourced: lab_reset ; earn c-0001 100 twice ; GET wallet ; GET /lab/events ;
#                    redeem c-0002 30 ; earn c-0001 100 again ; earn c-0001 200 ; redeem c-0001 100 ; GET wallet ; GET /lab/events ;
#                    crud: lab_reset ; earn c-0001 100 twice ; GET wallet ; earn c-0001 50 ; GET wallet
# Assertions       : 26 fixed assertions = 18 (event-sourced) + 8 (CRUD).
#                    Event-sourced (18): the first earn answers 201 (1) without an Idempotent-Replay header (1); the second identical earn
#                    answers 200 (1) with the header Idempotent-Replay: true (1) and a body equal to the first answer (1); wallet balance 100
#                    (1) and version 1 (1); exactly 1 event is stored (1); the redeem c-0002 answers 201 (1); the replay of c-0001 after the
#                    redeem answers 200 (1) and its body still equals the FIRST answer, balance 100 and version 1, not the current balance (1);
#                    the same commandId with 200 points answers 409 (1) command_conflict (1); the same commandId as a redeem of 100 points
#                    answers 409 (1) command_conflict (1); wallet balance 70 (1) and version 2 (1); exactly 2 events are stored (1).
#                    CRUD (8): the first earn answers 201 (1) without an Idempotent-Replay header (1); the identical second earn answers 201
#                    (1) without the header (1); wallet balance 200 (1) and version 2 (1); the same commandId with 50 points answers 201, no
#                    command_conflict exists (1); wallet balance 250 (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the event-sourced app stores one event for c-0001 and replays it as often as asked; the baseline
#                    adds 100 for every call and ends at 250.
# Diagnostic hypotheses: a 201 instead of 200 on the second earn means the replay check is missing or keyed on the wrong pair; 409 instead of
#                    a replay for identical points means the comparison uses the wrong field; a replay body with the CURRENT balance means the
#                    balance was not recomputed as of the event's version (stateAsOf); two events for one commandId means the unique
#                    constraint or the in-memory check is missing.
# Fix              : check (member, commandId) before deciding, append atomically with the uniqueness guard, and rebuild the replay answer from
#                    the stored event.
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-03 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-03 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-03)"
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

  echo "== S08-03 duplicate command: ignored by the event-sourced app, earned twice by the baseline =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  echo
  echo "-- step 2: eventsourced, the same command twice --"
  A=eventsourced
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  F_CODE="$HTTP_CODE"
  F_BODY="$HTTP_BODY"
  F_HEADERS="$HTTP_HEADERS"
  echo "first earn: HTTP $F_CODE $F_BODY"
  assert_eq "$A: the first earn answers 201" "201" "$F_CODE"
  assert_not_contains "$A: the first answer has no Idempotent-Replay header" "$F_HEADERS" '[Ii]dempotent-[Rr]eplay'
  earn "$A" M1 c-0001 100
  echo "second earn (same commandId): HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the identical second earn answers 200 (replay)" "200" "$HTTP_CODE"
  assert_contains "$A: the replay carries Idempotent-Replay: true" "$HTTP_HEADERS" '^[Ii]dempotent-[Rr]eplay: *true'
  assert_eq "$A: the replay body equals the first answer" "$F_BODY" "$HTTP_BODY"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance is 100, not 200" "100" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version is 1" "1" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: exactly one event is stored" "1" "$(count_of "$HTTP_BODY" '"eventId":"EV-[0-9]{6}"')"

  echo
  echo "-- step 3: eventsourced, replay after a later event, and conflicting reuse of the commandId --"
  redeem "$A" M1 c-0002 30
  echo "redeem 30: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the redeem c-0002 answers 201" "201" "$HTTP_CODE"
  earn "$A" M1 c-0001 100
  echo "replay of c-0001 after the redeem: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the replay after a later event answers 200" "200" "$HTTP_CODE"
  assert_eq "$A: the replay body is still the FIRST answer (balance as of version 1)" "$F_BODY" "$HTTP_BODY"
  earn "$A" M1 c-0001 200
  echo "c-0001 with other points: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: same commandId with other points answers 409" "409" "$HTTP_CODE"
  assert_eq "$A: same commandId with other points error code" "command_conflict" "$(json_val "$HTTP_BODY" error)"
  redeem "$A" M1 c-0001 100
  echo "c-0001 as a redeem: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: same commandId as another command type answers 409" "409" "$HTTP_CODE"
  assert_eq "$A: same commandId as another command type error code" "command_conflict" "$(json_val "$HTTP_BODY" error)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance is 70 after all that" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version is 2 after all that" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: exactly two events are stored" "2" "$(count_of "$HTTP_BODY" '"eventId":"EV-[0-9]{6}"')"

  echo
  echo "-- step 4: crud, the same command twice (the pinned flaw) --"
  A=crud
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  echo "first earn: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the first earn answers 201" "201" "$HTTP_CODE"
  assert_not_contains "$A: the first answer has no Idempotent-Replay header" "$HTTP_HEADERS" '[Ii]dempotent-[Rr]eplay'
  earn "$A" M1 c-0001 100
  echo "second earn (same commandId): HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the identical second earn answers 201 (the commandId is ignored)" "201" "$HTTP_CODE"
  assert_not_contains "$A: the second answer has no Idempotent-Replay header" "$HTTP_HEADERS" '[Ii]dempotent-[Rr]eplay'
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance is 200 (earned twice)" "200" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version is 2" "2" "$(json_val "$HTTP_BODY" version)"
  earn "$A" M1 c-0001 50
  echo "c-0001 with other points: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the same commandId with other points answers 201, there is no command_conflict" "201" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: wallet balance is 250" "250" "$(json_val "$HTTP_BODY" balance)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-04.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-04
# Title            : A stale expectedVersion is rejected and parallel redeems cannot overdraw the wallet (the baseline accepts a stale writer)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Two writers that both read version 2 must not both write version 3. The event-sourced app compares the client's
#                    expectedVersion (the version it believes the stream is at) with the stream's real version and answers 409 version_conflict
#                    when they differ; the right version is accepted. Without an expectedVersion the app re-reads and re-decides up to 3 times
#                    when the store reports a concurrent append; a 4th conflict is a 409. Twelve parallel redeems of 30 points from a balance of
#                    100 therefore end with at most 3 successes, every other answer is 422 insufficient_points or 409 version_conflict, the balance
#                    never goes below 0, the stored versions are contiguous 1..n and replaying the stored events gives the reported balance.
#                    The CRUD baseline validates expectedVersion and ignores it: a stale value is accepted (pinned flaw).
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap, kills its background
#                    requests and removes its temporary folder. The parallel burst is released together through a barrier file (bounded wait,
#                    no sleep decides the result).
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-04   or   bash scenarios/S08-04.sh)
# Commands         : start_app eventsourced ; start_app crud ; eventsourced: lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; GET wallet ;
#                    earn c-0003 10 with expectedVersion 5 and 0 ; GET wallet ; earn c-0003 10 with expectedVersion 2 ; GET wallet ; lab_reset ;
#                    earn c-0100 100 ; 12 parallel redeems r-001..r-012 of 30 ; GET wallet ; GET /lab/events?member=M1 ; GET /lab/reconcile ;
#                    crud: lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; earn c-0003 10 with expectedVersion 5 ; GET wallet
# Assertions       : 22 fixed assertions = 9 (stale version) + 10 (parallel redeems) + 3 (CRUD).
#                    Stale version (9): the stream is at version 2 (1); expectedVersion 5 answers 409 (1) version_conflict (1) and the message
#                    names the current version 2 (1); expectedVersion 0 answers 409 (1); nothing was appended, wallet version still 2 (1); the
#                    right expectedVersion 2 answers 201 (1) with version 3 (1) and balance 80 (1).
#                    Parallel redeems (10): the setup earn answers 201 (1); the number of 201 answers is at least 1 (1) and at most 3 (1); every
#                    one of the 12 answers is 201, 422 insufficient_points or 409 version_conflict (1); no answer is a 5xx (1); the wallet balance
#                    equals 100 - 30 x (number of 201) (1) and is not below 0 (1); the stored versions are exactly 1..(1 + number of 201) (1); the
#                    number of stored PointsRedeemed events equals the number of 201 (1); /lab/reconcile replayBalance (a full replay) equals the
#                    wallet balance (1).
#                    CRUD (3): the earn with the stale expectedVersion 5 answers 201 (1) and its version is 3 (1); wallet balance 80 (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the stale writers get 409 version_conflict, the right one gets version 3; of the 12 parallel
#                    redeems between 1 and 3 succeed (exactly 3 when no retry budget is exhausted), the rest are 422 or 409, the balance is 100
#                    minus 30 per success and never negative; the baseline takes the stale write.
# Diagnostic hypotheses: more than 3 successes means the append is not atomic with the version check (a lost update: two writers appended the
#                    same version, or the balance was decided from a stale read); a 5xx with a store message in .run/eventsourced.log means the
#                    store reported an unexpected failure instead of Conflict; non-contiguous versions mean positions or versions were taken
#                    outside the store's lock; a replay balance different from the wallet means the wallet read a stale snapshot.
# Fix              : append with the loaded version as the expected version, let the store decide atomically, retry only on Conflict and only
#                    when the client sent no expectedVersion, and keep the balance rule inside the aggregate.
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap kills background requests, stops both apps and removes the temporary files. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts, 12 parallel requests).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-04 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-04 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-04)"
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
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/coinledger-s0804.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }
  # seq_csv <n>: 1,2,...,n
  seq_csv() {
    local k=1 out=""
    while [ "$k" -le "$1" ]; do
      if [ -z "$out" ]; then out="$k"; else out="$out,$k"; fi
      k=$((k + 1))
    done
    printf '%s' "$out"
  }
  # fire <OUTFILE> <APP> <MEMBER> <COMMANDID> <POINTS>: waits (bounded: 20 s) for the barrier file, redeems once, writes "<status>:<error>".
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    redeem "$2" "$3" "$4" "$5"
    printf '%s:%s\n' "$HTTP_CODE" "$(json_val "$HTTP_BODY" error)" > "$1"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a line that matches.
  count_codes() { cat "$TMPD/$1".*.res 2>/dev/null | grep -Ec "$2" || true; }

  echo "== S08-04 stale expectedVersion and parallel redeems =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  echo
  echo "-- step 2: eventsourced, a stale expectedVersion --"
  A=eventsourced
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  redeem "$A" M1 c-0002 30
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: the stream is at version 2" "2" "$(json_val "$HTTP_BODY" version)"
  earn "$A" M1 c-0003 10 ',"expectedVersion":5'
  echo "earn with expectedVersion 5: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: expectedVersion 5 on a stream at version 2 answers 409" "409" "$HTTP_CODE"
  assert_eq "$A: expectedVersion 5 error code" "version_conflict" "$(json_val "$HTTP_BODY" error)"
  assert_contains "$A: the message names the current version 2" "$HTTP_BODY" '"message":"[^"]*[^0-9]2([^0-9][^"]*)?"'
  earn "$A" M1 c-0003 10 ',"expectedVersion":0'
  echo "earn with expectedVersion 0: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: expectedVersion 0 on a stream at version 2 answers 409" "409" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: the refused commands appended nothing, version is still 2" "2" "$(json_val "$HTTP_BODY" version)"
  earn "$A" M1 c-0003 10 ',"expectedVersion":2'
  echo "earn with expectedVersion 2: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the right expectedVersion answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the accepted event is version 3" "3" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: the balance after the accepted event" "80" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 3: eventsourced, 12 parallel redeems of 30 from a balance of 100 --"
  lab_reset "$A"
  earn "$A" M1 c-0100 100
  assert_eq "$A: the setup earn answers 201" "201" "$HTTP_CODE"
  rm -f "$TMPD/go"
  i=1
  while [ "$i" -le 12 ]; do
    fire "$TMPD/b1.$i.res" "$A" M1 "$(printf 'r-%03d' "$i")" 30 &
    i=$((i + 1))
  done
  touch "$TMPD/go"
  wait
  C201="$(count_codes b1 '^201:')"
  C422="$(count_codes b1 '^422:insufficient_points$')"
  C409="$(count_codes b1 '^409:version_conflict$')"
  C5XX="$(count_codes b1 '^5[0-9][0-9]:')"
  OTHER=$((12 - C201 - C422 - C409))
  api "$A" GET /api/v1/members/M1/wallet
  WAL="$HTTP_BODY"
  BAL="$(json_val "$WAL" balance)"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  EXP_BAL=$((100 - 30 * C201))
  echo "burst: created=$C201 insufficient=$C422 version_conflict=$C409 other=$OTHER server_errors=$C5XX wallet=$WAL"
  echo "versions: $(all_vals "$EV" version)"
  assert_ge "$A: at least one parallel redeem succeeded" 1 "$C201"
  assert_le "$A: at most three parallel redeems succeeded (100 / 30)" 3 "$C201"
  assert_eq "$A: every answer is 201, 422 insufficient_points or 409 version_conflict (answers outside that set)" "0" "$OTHER"
  assert_eq "$A: no 5xx answer" "0" "$C5XX"
  assert_eq "$A: the balance is 100 minus 30 per success" "$EXP_BAL" "$BAL"
  assert_ge "$A: the balance is never below 0" 0 "$BAL"
  assert_eq "$A: the stored versions are contiguous from 1" "$(seq_csv $((1 + C201)))" "$(all_vals "$EV" version)"
  assert_eq "$A: stored PointsRedeemed events equal the successes" "$C201" "$(count_of "$EV" '"type":"PointsRedeemed"')"
  assert_eq "$A: a full replay (reconcile replayBalance) equals the wallet balance" "$BAL" "$(json_val "$REC" replayBalance)"

  echo
  echo "-- step 4: crud, a stale expectedVersion is accepted (the pinned flaw) --"
  A=crud
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  redeem "$A" M1 c-0002 30
  earn "$A" M1 c-0003 10 ',"expectedVersion":5'
  echo "earn with expectedVersion 5: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the stale expectedVersion 5 is accepted (201)" "201" "$HTTP_CODE"
  assert_eq "$A: the stale write became transaction 3" "3" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: wallet balance after the stale write" "80" "$(json_val "$HTTP_BODY" balance)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-05.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-05
# Title            : A delayed projection is visibly stale and then catches up (automatic worker paused, and manual mode driven by step)
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : CQRS splits writing from reading: a command appends an event, a separate projector (pull based, with a checkpoint) builds the
#                    read model later. Between the two the read model is STALE by design. The contract makes that visible instead of hiding it:
#                    GET /wallet is strongly consistent (snapshot plus tail events, it already shows the new balance), while GET /balance comes
#                    from the read model and says so with asOfVersion, headVersion and stale. Part A pauses the automatic worker, writes, sees
#                    stale true and lagEvents above 0, resumes and waits (bounded) for the catch-up. Part B starts the app with --projection manual
#                    (no worker thread exists): nothing is projected until POST /lab/projection/step, which also works while paused.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself twice (always --lab; first the default automatic projection, then
#                    --projection manual) and stops it in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-05   or   bash scenarios/S08-05.sh)
# Commands         : start_app eventsourced ; lab_reset ; GET /lab/info ; POST /lab/projection/pause ; earn c-0001 100 ; GET wallet ; GET balance ;
#                    GET /lab/projection/status ; POST /lab/projection/resume ; await_projection M1 1 ; POST /lab/projection/step ; start_app
#                    eventsourced --projection manual ; lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; GET balance/wallet/status ; POST
#                    /lab/projection/step?max=1 and without max ; POST pause ; earn c-0003 10 ; step ; POST resume
# Assertions       : 43 fixed assertions = 17 (part A, automatic) + 26 (part B, manual).
#                    Part A (17): /lab/info projectionMode auto (1); pause answers paused true (1); the earn answers 201 (1); /wallet balance 100
#                    (1) and version 1 (1) (strong); /balance balance 0 (1), asOfVersion 0 (1), headVersion 1 (1), stale true (1) (the read model
#                    has not seen the event); /lab/projection/status lagEvents is at least 1 (1) and paused true (1); resume answers paused false
#                    (1); the read model catches up within the bounded wait (1); /balance balance 100 (1) and stale false (1); a projector step
#                    after the catch-up applies 0 events (1) (it takes the same lock as the worker, so the worker's pass is finished: no sleep);
#                    status lagEvents 0 (1).
#                    Part B (26): /lab/info projectionMode manual (1); earn answers 201 (1) and redeem answers 201 (1); /balance asOfVersion 0 (1)
#                    and stale true (1) although two events exist; /wallet balance 70 (1) and version 2 (1); status mode manual (1) and lagEvents 2
#                    (1); step?max=1 applies 1 (1), checkpoint 1 (1), headPosition 2 (1); /balance asOfVersion 1 (1), balance 100 (1), stale true
#                    (1); a step without max applies 1 (1); /balance balance 70 (1), asOfVersion 2 (1), stale false (1); status lagEvents 0 (1);
#                    a further step applies 0 (1); pause answers paused true (1); an earn while paused answers 201 (1); a step while paused applies
#                    1 (1); /balance balance 80 (1); resume answers paused false (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): while paused or in manual mode /balance shows the old balance with stale true and the wallet shows the
#                    new one; after resume or step the read model equals the wallet and lagEvents is 0.
# Diagnostic hypotheses: /balance already 100 while paused means pause does not stop the worker (or the worker applied the event before the pause
#                    flag was read); stale false with asOfVersion 0 means stale is computed from the wrong versions; a manual-mode app that projects
#                    by itself means a worker thread exists in manual mode; a step that applies 0 events right after a write means the step reads
#                    from the wrong checkpoint; lagEvents never reaching 0 means the checkpoint is not advanced after a delivery.
# Fix              : compute stale as asOfVersion < headVersion, advance the checkpoint to the last delivered position under the projector lock,
#                    start the worker only in auto mode, and let the lab step bypass the paused flag.
# Rollback         : n/a (the lab reset restores an empty ledger and clears the paused flag).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-05 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-05 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-05)"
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

  A=eventsourced
  # field_of <APP> <METHOD> <PATH> <FIELD>: one request, then one field of the answer (the answer stays in HTTP_*).
  field_of() {
    api "$1" "$2" "$3"
    json_val "$HTTP_BODY" "$4"
  }

  echo "== S08-05 delayed projection: stale, then caught up =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- part A step 1: automatic projection, worker paused --"
  begin_app "$A"
  lab_reset "$A"
  assert_eq "$A: /lab/info projectionMode" "auto" "$(field_of "$A" GET /lab/info projectionMode)"
  assert_eq "$A: pause answers paused true" "true" "$(field_of "$A" POST /lab/projection/pause paused)"
  earn "$A" M1 c-0001 100
  echo "earn while paused: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the earn answers 201" "201" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet (strong): $HTTP_BODY"
  assert_eq "$A: /wallet already shows the new balance" "100" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /wallet version" "1" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance (read model): $B_BODY"
  assert_eq "$A: /balance still shows 0 (nothing projected)" "0" "$(json_val "$B_BODY" balance)"
  assert_eq "$A: /balance asOfVersion" "0" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance headVersion" "1" "$(json_val "$B_BODY" headVersion)"
  assert_eq "$A: /balance is stale" "true" "$(json_val "$B_BODY" stale)"
  api "$A" GET /lab/projection/status
  S_BODY="$HTTP_BODY"
  echo "status: $S_BODY"
  assert_ge "$A: status lagEvents is above 0" 1 "$(json_val "$S_BODY" lagEvents)"
  assert_eq "$A: status says paused" "true" "$(json_val "$S_BODY" paused)"

  echo
  echo "-- part A step 2: resume and catch up --"
  assert_eq "$A: resume answers paused false" "false" "$(field_of "$A" POST /lab/projection/resume paused)"
  if await_projection "$A" M1 1; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance after the catch-up: $HTTP_BODY"
  assert_eq "$A: /balance balance after the catch-up" "100" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /balance is not stale after the catch-up" "false" "$(json_val "$HTTP_BODY" stale)"
  # The step takes the projector lock, so a pass of the worker that is still running has finished when it answers.
  assert_eq "$A: a step after the catch-up applies nothing" "0" "$(field_of "$A" POST /lab/projection/step applied)"
  assert_eq "$A: status lagEvents is 0" "0" "$(field_of "$A" GET /lab/projection/status lagEvents)"

  echo
  echo "-- part B step 1: manual projection, nothing projects by itself --"
  begin_app "$A" --projection manual
  lab_reset "$A"
  assert_eq "$A: /lab/info projectionMode" "manual" "$(field_of "$A" GET /lab/info projectionMode)"
  earn "$A" M1 c-0001 100
  assert_eq "$A: the earn answers 201" "201" "$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  assert_eq "$A: the redeem answers 201" "201" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance (manual, before any step): $B_BODY"
  assert_eq "$A: /balance asOfVersion is 0 although two events exist" "0" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance is stale" "true" "$(json_val "$B_BODY" stale)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet (strong): $HTTP_BODY"
  assert_eq "$A: /wallet balance" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /wallet version" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /lab/projection/status
  S_BODY="$HTTP_BODY"
  echo "status: $S_BODY"
  assert_eq "$A: status mode" "manual" "$(json_val "$S_BODY" mode)"
  assert_eq "$A: status lagEvents" "2" "$(json_val "$S_BODY" lagEvents)"

  echo
  echo "-- part B step 2: step by step --"
  api "$A" POST "/lab/projection/step?max=1"
  T_BODY="$HTTP_BODY"
  echo "step max=1: $T_BODY"
  assert_eq "$A: step max=1 applies one event" "1" "$(json_val "$T_BODY" applied)"
  assert_eq "$A: step max=1 checkpoint" "1" "$(json_val "$T_BODY" checkpoint)"
  assert_eq "$A: step max=1 headPosition" "2" "$(json_val "$T_BODY" headPosition)"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance after one step: $B_BODY"
  assert_eq "$A: /balance asOfVersion after one step" "1" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance balance after one step" "100" "$(json_val "$B_BODY" balance)"
  assert_eq "$A: /balance is still stale after one step" "true" "$(json_val "$B_BODY" stale)"
  assert_eq "$A: a step without max applies the remaining event" "1" "$(field_of "$A" POST /lab/projection/step applied)"
  api "$A" GET /api/v1/members/M1/balance
  B_BODY="$HTTP_BODY"
  echo "balance after the second step: $B_BODY"
  assert_eq "$A: /balance balance after the second step" "70" "$(json_val "$B_BODY" balance)"
  assert_eq "$A: /balance asOfVersion after the second step" "2" "$(json_val "$B_BODY" asOfVersion)"
  assert_eq "$A: /balance is not stale after the second step" "false" "$(json_val "$B_BODY" stale)"
  assert_eq "$A: status lagEvents is 0" "0" "$(field_of "$A" GET /lab/projection/status lagEvents)"
  assert_eq "$A: a further step applies nothing" "0" "$(field_of "$A" POST /lab/projection/step applied)"

  echo
  echo "-- part B step 3: a step is allowed while paused --"
  assert_eq "$A: pause answers paused true" "true" "$(field_of "$A" POST /lab/projection/pause paused)"
  earn "$A" M1 c-0003 10
  echo "earn while paused: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the earn while paused answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: a step while paused applies the new event" "1" "$(field_of "$A" POST /lab/projection/step applied)"
  assert_eq "$A: /balance balance after the step while paused" "80" "$(field_of "$A" GET /api/v1/members/M1/balance balance)"
  assert_eq "$A: resume answers paused false" "false" "$(field_of "$A" POST /lab/projection/resume paused)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-06.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-06
# Title            : The projector tolerates duplicate and out-of-order delivery: a gap is held, a replay is ignored, the read model still equals the replay
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : A projector fed by a broker, a retry or an operator can see an event twice, or see version 3 before version 2. The read model
#                    must still end up equal to a replay of the stream. The rule is per member and per version: an event whose version is not above
#                    the last projected version is a DUPLICATE (ignored, counted); an event that skips ahead is HELD in memory (counted) and applied
#                    automatically as soon as its predecessors have been applied; the next expected version is applied. The scenario pauses the
#                    automatic worker, writes three events and delivers them through POST /lab/projection/inject in a hostile order: EV-000003
#                    (held), EV-000001 (applied), EV-000002 (applied, and the held EV-000003 drains), EV-000001 again (duplicate). Injected events do
#                    not move the checkpoint, so the scenario never steps or resumes afterwards (a later step would re-read and ignore them).
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself (always --lab, automatic projection) and stops it in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-06   or   bash scenarios/S08-06.sh)
# Commands         : start_app eventsourced ; lab_reset ; POST /lab/projection/pause ; earn c-0001 100 ; earn c-0002 50 ; redeem c-0003 30 ;
#                    GET /lab/events?member=M1 ; GET /lab/projection/status ; POST /lab/projection/inject?eventId=EV-000003, EV-000001, EV-000002,
#                    EV-000001, EV-000099 and EV-1 ; GET balance ; GET history ; GET wallet ; GET /lab/reconcile
# Assertions       : 31 fixed assertions.
#                    Setup (5): pause answers paused true (1); the three commands answer 201,201,201 (1); /lab/events holds 3 events (1) with the
#                    ids EV-000001,EV-000002,EV-000003 (1); status lagEvents 3 (1). Inject EV-000003 first (5): outcome HELD_OUT_OF_ORDER (1);
#                    status heldNow 1 (1) and outOfOrderHeld 1 (1); /balance asOfVersion 0 (1) and stale true (1). Inject EV-000001 (3): outcome
#                    APPLIED (1); /balance asOfVersion 1 (1) and balance 100 (1). Inject EV-000002 (5): outcome APPLIED (1); the held event drained:
#                    /balance asOfVersion 3 (1), balance 120 (1), stale false (1) and status heldNow 0 (1). Inject EV-000001 again (3): outcome
#                    DUPLICATE_IGNORED (1); status duplicatesIgnored 1 (1) and outOfOrderHeld 1 (1). Read model against replay (4): history
#                    balanceAfter values 100,150,120 (1) and versions 1,2,3 (1); /wallet (strong) balance equals /balance balance (1) and /wallet
#                    version equals /balance asOfVersion (1). Reconcile (3): consistent true (1), the member row has "ok":true (1) and
#                    "lagging":false (1). Errors (3): inject of the unknown EV-000099 answers 404 (1) with error event_not_found (1); inject of the
#                    malformed id EV-1 answers 400 (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the four deliveries answer HELD_OUT_OF_ORDER, APPLIED, APPLIED, DUPLICATE_IGNORED; the counters read
#                    duplicatesIgnored 1, outOfOrderHeld 1, heldNow 0; the read model shows balance 120 at version 3 with the history 100, 150, 120 and
#                    reconcile reports the wallet consistent.
# Diagnostic hypotheses: APPLIED for EV-000003 as the first delivery means the version gap is not detected (balance would be wrong); heldNow 1 after
#                    EV-000002 means the held event is not drained; a 500 on the duplicate means the read model's primary key (member, version) was
#                    hit instead of the version check; a wrong balanceAfter for version 3 means the drained event was computed from the wrong base.
# Fix              : decide by version (<= last is a duplicate, == last + 1 is applied, above is held), compute balanceAfter from the projected
#                    wallet row, drain held events of the member after every applied event, all under the one projector lock.
# Rollback         : n/a (the lab reset restores an empty ledger, clears held events and counters).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-06 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-06 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-06)"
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
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }
  # field_of <APP> <METHOD> <PATH> <FIELD>: one request, then one field of the answer.
  field_of() {
    api "$1" "$2" "$3"
    json_val "$HTTP_BODY" "$4"
  }

  A=eventsourced
  echo "== S08-06 duplicate and out-of-order delivery at the projector =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start, pause the worker, write three events --"
  begin_app "$A"
  lab_reset "$A"
  assert_eq "$A: pause answers paused true" "true" "$(field_of "$A" POST /lab/projection/pause paused)"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  earn "$A" M1 c-0002 50
  C2="$HTTP_CODE"
  redeem "$A" M1 c-0003 30
  C3="$HTTP_CODE"
  echo "write answers: $C1 $C2 $C3 (last body: $HTTP_BODY)"
  assert_eq "$A: the three commands answer 201" "201,201,201" "$C1,$C2,$C3"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  assert_eq "$A: three events are stored" "3" "$(count_of "$EV" '"eventId":"EV-[0-9]{6}"')"
  assert_eq "$A: the event ids are positions 1 to 3" "EV-000001,EV-000002,EV-000003" "$(all_vals "$EV" eventId)"
  assert_eq "$A: status lagEvents is 3 (paused, nothing projected)" "3" "$(field_of "$A" GET /lab/projection/status lagEvents)"

  echo
  echo "-- step 2: inject EV-000003 first (a gap) --"
  assert_eq "$A: EV-000003 first is held" "HELD_OUT_OF_ORDER" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000003" outcome)"
  api "$A" GET /lab/projection/status
  echo "status: $HTTP_BODY"
  assert_eq "$A: status heldNow" "1" "$(json_val "$HTTP_BODY" heldNow)"
  assert_eq "$A: status outOfOrderHeld" "1" "$(json_val "$HTTP_BODY" outOfOrderHeld)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance asOfVersion is still 0 (a held event is not applied)" "0" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: /balance is stale" "true" "$(json_val "$HTTP_BODY" stale)"

  echo
  echo "-- step 3: inject EV-000001 --"
  assert_eq "$A: EV-000001 is applied" "APPLIED" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000001" outcome)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance asOfVersion after EV-000001" "1" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: /balance balance after EV-000001" "100" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 4: inject EV-000002 (the held EV-000003 drains) --"
  assert_eq "$A: EV-000002 is applied" "APPLIED" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000002" outcome)"
  api "$A" GET /api/v1/members/M1/balance
  BAL="$HTTP_BODY"
  echo "balance: $BAL"
  assert_eq "$A: /balance asOfVersion after the drain" "3" "$(json_val "$BAL" asOfVersion)"
  assert_eq "$A: /balance balance after the drain" "120" "$(json_val "$BAL" balance)"
  assert_eq "$A: /balance is not stale after the drain" "false" "$(json_val "$BAL" stale)"
  assert_eq "$A: status heldNow is 0 after the drain" "0" "$(field_of "$A" GET /lab/projection/status heldNow)"

  echo
  echo "-- step 5: inject EV-000001 again (a duplicate) --"
  assert_eq "$A: the second EV-000001 is ignored" "DUPLICATE_IGNORED" "$(field_of "$A" POST "/lab/projection/inject?eventId=EV-000001" outcome)"
  api "$A" GET /lab/projection/status
  echo "status: $HTTP_BODY"
  assert_eq "$A: status duplicatesIgnored" "1" "$(json_val "$HTTP_BODY" duplicatesIgnored)"
  assert_eq "$A: status outOfOrderHeld" "1" "$(json_val "$HTTP_BODY" outOfOrderHeld)"

  echo
  echo "-- step 6: the read model equals the replay --"
  api "$A" GET /api/v1/members/M1/history
  echo "history: $HTTP_BODY"
  assert_eq "$A: history balanceAfter values" "100,150,120" "$(all_vals "$HTTP_BODY" balanceAfter)"
  assert_eq "$A: history versions are contiguous, no duplicate row" "1,2,3" "$(all_vals "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/wallet
  W="$HTTP_BODY"
  api "$A" GET /api/v1/members/M1/balance
  BAL="$HTTP_BODY"
  echo "wallet: $W ; balance: $BAL"
  assert_eq "$A: /wallet balance equals the read model balance" "$(json_val "$W" balance)" "$(json_val "$BAL" balance)"
  assert_eq "$A: /wallet version equals the read model asOfVersion" "$(json_val "$W" version)" "$(json_val "$BAL" asOfVersion)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile: $REC"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is ok" "$REC" '"ok":true'
  assert_contains "$A: the member row is not lagging" "$REC" '"lagging":false'

  echo
  echo "-- step 7: inject refusals --"
  api "$A" POST "/lab/projection/inject?eventId=EV-000099"
  echo "unknown event: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: inject of an unknown event answers 404" "404" "$HTTP_CODE"
  assert_eq "$A: inject of an unknown event error code" "event_not_found" "$(json_val "$HTTP_BODY" error)"
  api "$A" POST "/lab/projection/inject?eventId=EV-1"
  echo "malformed id: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: inject of a malformed event id answers 400" "400" "$HTTP_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-07.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-07
# Title            : A corrupted read model is found by reconciliation and healed by a rebuild; the CRUD baseline can detect drift but cannot say which side is right
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : In an event-sourced system the events are the truth and every other table is derived. If the read model is damaged (a bug, a
#                    bad deployment, a hand edit) there is a way back: GET /lab/reconcile compares each member's read model with a FULL replay of
#                    the stream and flags the difference; POST /lab/projection/rebuild clears the read model and the checkpoint and replays the
#                    whole event store; the history rows (derived from the same events) are never touched by the corruption. In the CRUD
#                    baseline the history is a mutable list next to a mutable balance: after a "fix it in the database" edit of one history row
#                    (POST /lab/edit-transaction) GET /lab/consistency reports the drift (balance differs from the signed sum of the rows), but
#                    nothing records which of the two is right, and there is no rebuild: any repair is a guess.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of
#                    either app is stopped first). The scenario starts both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-07   or   bash scenarios/S08-07.sh)
# Commands         : start_app eventsourced ; start_app crud ; eventsourced: lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; earn c-0003 20 ;
#                    await_projection M1 3 ; GET /lab/reconcile ; GET history ; POST /lab/projection/corrupt?member=M1&balance=999 ; GET balance ;
#                    GET /lab/reconcile ; GET history ; POST /lab/projection/rebuild ; GET /lab/reconcile ; GET balance ; GET history ; GET
#                    /lab/projection/status ; POST /lab/projection/corrupt?member=M9&balance=1 ; crud: lab_reset ; earn c-0001 100 ; redeem
#                    c-0002 30 ; GET /lab/consistency ; POST /lab/edit-transaction?member=M1&version=1&points=500 ; GET history ; GET wallet ;
#                    GET /lab/consistency ; POST /lab/projection/rebuild
# Assertions       : 31 fixed assertions = 21 (event-sourced) + 10 (CRUD).
#                    Event-sourced (21): the three commands answer 201,201,201 (1); the read model catches up to version 3 (1); reconcile before:
#                    consistent true (1), the member row has "ok":true (1) and "problems":[] (1); history balanceAfter values 100,70,90 (1);
#                    corrupt answers balance 999 (1); /balance now shows 999 (1); reconcile after the corruption: consistent false (1), "ok":false
#                    (1), replayBalance 90 (1), projectionBalance 999 (1), the problems list is not empty (1); the history is unchanged by the
#                    corruption (1); rebuild answers replayed 3 (1) and members 1 (1); reconcile after the rebuild: consistent true (1); /balance
#                    shows 90 again (1); the history is unchanged by the rebuild (1); status rebuilds 1 (1); corrupt of the unknown member M9
#                    answers 404 (1).
#                    CRUD (10): the two commands answer 201,201 (1); /lab/consistency before: consistent true (1) and "violations":[] (1);
#                    edit-transaction answers points 500 (1); the history now lists the points 500,30 (1) while the wallet balance is still 70
#                    (1); /lab/consistency now says consistent false (1), lists at least one violation (1) that names M1 (1); POST
#                    /lab/projection/rebuild answers 404 (1) (there is no rebuild: nothing can repair the drift).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): reconcile flags the corrupted balance (999 against a replay of 90) while the history stays intact; the
#                    rebuild replays 3 events for 1 member and reconcile is consistent again; the baseline reports the drift after the edit, the
#                    wallet keeps 70, the history shows 500, and there is no endpoint that could decide which is right.
# Diagnostic hypotheses: reconcile consistent after the corruption means the replay balance is taken from the read model or the comparison is only
#                    done when lagging; a history that changes after the corruption means the corrupt operation touched the history rows; a
#                    rebuild that replays 0 events means it read from the checkpoint instead of from position 0; a baseline consistency that stays
#                    true after the edit means the check compares the wrong sides.
# Fix              : compute replayBalance from the event stream alone, compare it only when the projection is at the head version, and make
#                    rebuild start from the beginning of the store under the projector lock.
# Rollback         : n/a (the lab reset restores an empty ledger; the rebuild heals the corruption).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-07 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-07 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-07)"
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

  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }

  echo "== S08-07 rebuild and reconciliation (event-sourced) against drift without a way back (CRUD) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  echo
  echo "-- step 2: eventsourced, a healthy stream --"
  A=eventsourced
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  C2="$HTTP_CODE"
  earn "$A" M1 c-0003 20
  C3="$HTTP_CODE"
  echo "write answers: $C1 $C2 $C3 (last body: $HTTP_BODY)"
  assert_eq "$A: the three commands answer 201" "201,201,201" "$C1,$C2,$C3"
  if await_projection "$A" M1 3; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 3 (bounded wait)" "caught up" "$P"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (healthy): $REC"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is ok" "$REC" '"ok":true'
  assert_contains "$A: the member row has no problem" "$REC" '"problems":\[\]'
  api "$A" GET /api/v1/members/M1/history
  H0="$HTTP_BODY"
  echo "history: $H0"
  assert_eq "$A: history balanceAfter values" "100,70,90" "$(all_vals "$H0" balanceAfter)"

  echo
  echo "-- step 3: eventsourced, corrupt the read model, reconcile finds it --"
  api "$A" POST "/lab/projection/corrupt?member=M1&balance=999"
  echo "corrupt: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: corrupt answers the new balance" "999" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance now shows the corrupted value" "999" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (corrupted): $REC"
  assert_eq "$A: reconcile says NOT consistent" "false" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is not ok" "$REC" '"ok":false'
  assert_eq "$A: replayBalance is the truth from the events" "90" "$(json_val "$REC" replayBalance)"
  assert_eq "$A: projectionBalance is the corrupted value" "999" "$(json_val "$REC" projectionBalance)"
  assert_not_contains "$A: the problems list is not empty" "$REC" '"problems":\[\]'
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history is unchanged by the corruption" "$(all_vals "$H0" balanceAfter)" "$(all_vals "$HTTP_BODY" balanceAfter)"

  echo
  echo "-- step 4: eventsourced, rebuild heals --"
  api "$A" POST /lab/projection/rebuild
  echo "rebuild: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: rebuild replayed every event" "3" "$(json_val "$HTTP_BODY" replayed)"
  assert_eq "$A: rebuild covered one member" "1" "$(json_val "$HTTP_BODY" members)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (rebuilt): $REC"
  assert_eq "$A: reconcile says consistent after the rebuild" "true" "$(json_val "$REC" consistent)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance is 90 again" "90" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history is unchanged by the rebuild" "$(all_vals "$H0" balanceAfter)" "$(all_vals "$HTTP_BODY" balanceAfter)"
  api "$A" GET /lab/projection/status
  echo "status: $HTTP_BODY"
  assert_eq "$A: status counts one rebuild" "1" "$(json_val "$HTTP_BODY" rebuilds)"
  api "$A" POST "/lab/projection/corrupt?member=M9&balance=1"
  echo "corrupt of an unknown member: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: corrupt of a member without a wallet row answers 404" "404" "$HTTP_CODE"

  echo
  echo "-- step 5: crud, drift is detectable but not repairable --"
  A=crud
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  C2="$HTTP_CODE"
  assert_eq "$A: the two commands answer 201" "201,201" "$C1,$C2"
  api "$A" GET /lab/consistency
  K="$HTTP_BODY"
  echo "consistency (before the edit): $K"
  assert_eq "$A: consistency says consistent before the edit" "true" "$(json_val "$K" consistent)"
  assert_contains "$A: no violation before the edit" "$K" '"violations":\[\]'
  api "$A" POST "/lab/edit-transaction?member=M1&version=1&points=500"
  echo "edit-transaction: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: edit-transaction rewrote the points of row 1" "500" "$(json_val "$HTTP_BODY" points)"
  api "$A" GET /api/v1/members/M1/history
  echo "history: $HTTP_BODY"
  assert_eq "$A: the history now lists the edited points" "500,30" "$(all_vals "$HTTP_BODY" points)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: the balance was not touched by the edit" "70" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /lab/consistency
  K="$HTTP_BODY"
  echo "consistency (after the edit): $K"
  assert_eq "$A: consistency says NOT consistent after the edit" "false" "$(json_val "$K" consistent)"
  assert_not_contains "$A: at least one violation is listed" "$K" '"violations":\[\]'
  assert_contains "$A: the violation names the member" "$K" '"violations":\[.*M1'
  api "$A" POST /lab/projection/rebuild
  echo "rebuild on the baseline: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: there is no rebuild to repair the drift (404)" "404" "$HTTP_CODE"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-08.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-08
# Title            : Snapshots are an optimisation, never a source of truth: taken at the interval, deletable without effect, a corrupted one is flagged and healed
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Replaying a long stream on every command gets slower with every event. A snapshot (member, version, balance) lets the app
#                    load "snapshot plus the events after it". The app starts with --snapshot-every 5, so the fifth event of a member creates a
#                    snapshot at version 5 (and every fifth after it replaces it). The principle: the events stay the truth. Deleting all
#                    snapshots must not change any answer; a snapshot that disagrees with the replay at its own version is a defect that
#                    GET /lab/reconcile reports (it is NOT validated on every load, only by the version check and by reconciliation) and that
#                    deleting the snapshot heals. The scenario deliberately does not assert the wallet while the corrupted snapshot sits at
#                    the head version: the strong read trusts a snapshot that is not above the head (known defect 10), which is exactly why
#                    reconcile exists.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself (start_app eventsourced --snapshot-every 5, always --lab) and stops it
#                    in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-08   or   bash scenarios/S08-08.sh)
# Commands         : start_app eventsourced --snapshot-every 5 ; lab_reset ; GET /lab/info ; four commands ; GET /lab/snapshot?member=M1 ; the fifth
#                    command ; GET /lab/snapshot ; await_projection M1 5 ; GET /lab/reconcile ; GET wallet ; POST /lab/snapshot/delete?member=all ;
#                    GET wallet ; POST /lab/snapshot/take?member=M1 ; POST /lab/snapshot/corrupt?member=M1&balance=999 ; GET /lab/reconcile ; POST
#                    /lab/snapshot/delete?member=all ; GET /lab/reconcile ; GET wallet ; five more earns ; GET /lab/snapshot ; GET wallet ; POST
#                    /lab/snapshot/delete?member=all ; GET wallet ; await_projection M1 10 ; GET /lab/reconcile
# Assertions       : 37 fixed assertions.
#                    Start (1): /lab/info snapshotEvery 5 (1). Before the fifth event (3): the four commands (earn 100, earn 100, redeem 30, earn
#                    50) answer 201 four times (1); GET /lab/snapshot answers 404 (1) with error snapshot_not_found (1). The fifth event (8): the
#                    redeem of 20 answers 201 (1); GET /lab/snapshot answers 200 (1) with version 5 (1) and balance 200 (1); the read model catches
#                    up to version 5 (1); reconcile replayBalance equals the snapshot balance (1), consistent true (1) and snapshotVersion 5 (1).
#                    Deleting does not change the answers (5): /wallet balance 200 (1) and version 5 (1); delete ?member=all answers deleted 1 (1);
#                    GET /lab/snapshot answers 404 (1); the /wallet body is identical to the one before the deletion (1). Corrupted snapshot (10):
#                    take answers version 5 (1) and balance 200 (1); corrupt answers balance 999 (1); reconcile consistent false (1), "ok":false
#                    (1), snapshotBalance 999 (1) and a non-empty problems list (1); delete answers deleted 1 (1); reconcile consistent true (1);
#                    /wallet balance 200 (1). More events (10): five earns of 10 answer 201 five times (1); GET /lab/snapshot answers version 10
#                    (1) and balance 250 (1) (the interval replaced or recreated it); /wallet balance 250 (1) and version 10 (1) with the
#                    snapshot; delete answers deleted 1 (1); the /wallet body without the snapshot is identical to the body with it (1); the read
#                    model catches up to version 10 (1); reconcile consistent true (1) and snapshotVersion null (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): no snapshot before the fifth event, one at version 5 with balance 200 after it; deleting snapshots changes
#                    no wallet body; a corrupted snapshot makes reconcile report 999 against a replay of 200 and is healed by deleting it; the tenth
#                    event writes a snapshot at version 10 with balance 250.
# Diagnostic hypotheses: a snapshot before the fifth event means the interval check is wrong (version % every); a wallet that differs after the
#                    deletion means a snapshot was a hidden source of truth (for example a tail that skips events); reconcile consistent with a
#                    corrupted snapshot means the snapshot is compared at the wrong version or not at all; no snapshot at version 10 means the
#                    command handler does not call maybeSnapshot after a successful append.
# Fix              : snapshot only at version % every == 0 after a successful append, load snapshot plus tail with a fallback to a full replay,
#                    compare snapshot balance with the replay at the snapshot's version in reconcile, and never fail a command on a snapshot error.
# Rollback         : n/a (the lab reset restores an empty ledger and removes snapshots).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-08 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-08 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-08)"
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

  A=eventsourced
  echo "== S08-08 snapshots (--snapshot-every 5) =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start with a snapshot interval of 5 --"
  begin_app "$A" --snapshot-every 5
  lab_reset "$A"
  api "$A" GET /lab/info
  echo "info: $HTTP_BODY"
  assert_eq "$A: /lab/info snapshotEvery" "5" "$(json_val "$HTTP_BODY" snapshotEvery)"

  echo
  echo "-- step 2: four events, no snapshot yet --"
  earn "$A" M1 c-0001 100
  K1="$HTTP_CODE"
  earn "$A" M1 c-0002 100
  K2="$HTTP_CODE"
  redeem "$A" M1 c-0003 30
  K3="$HTTP_CODE"
  earn "$A" M1 c-0004 50
  K4="$HTTP_CODE"
  echo "write answers: $K1 $K2 $K3 $K4 (last body: $HTTP_BODY)"
  assert_eq "$A: the four commands answer 201" "201,201,201,201" "$K1,$K2,$K3,$K4"
  api "$A" GET "/lab/snapshot?member=M1"
  echo "snapshot after four events: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: no snapshot exists before the fifth event (404)" "404" "$HTTP_CODE"
  assert_eq "$A: no snapshot error code" "snapshot_not_found" "$(json_val "$HTTP_BODY" error)"

  echo
  echo "-- step 3: the fifth event creates a snapshot at version 5 --"
  redeem "$A" M1 c-0005 20
  echo "fifth command: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the fifth command answers 201" "201" "$HTTP_CODE"
  api "$A" GET "/lab/snapshot?member=M1"
  SN="$HTTP_BODY"
  echo "snapshot: HTTP $HTTP_CODE $SN"
  assert_eq "$A: the snapshot answers 200" "200" "$HTTP_CODE"
  assert_eq "$A: the snapshot version" "5" "$(json_val "$SN" version)"
  assert_eq "$A: the snapshot balance" "200" "$(json_val "$SN" balance)"
  if await_projection "$A" M1 5; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 5 (bounded wait)" "caught up" "$P"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile: $REC"
  assert_eq "$A: the snapshot balance equals the full replay" "$(json_val "$SN" balance)" "$(json_val "$REC" replayBalance)"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$REC" consistent)"
  assert_eq "$A: reconcile reports the snapshot version" "5" "$(json_val "$REC" snapshotVersion)"

  echo
  echo "-- step 4: deleting all snapshots changes nothing --"
  api "$A" GET /api/v1/members/M1/wallet
  W1="$HTTP_BODY"
  echo "wallet with the snapshot: $W1"
  assert_eq "$A: wallet balance" "200" "$(json_val "$W1" balance)"
  assert_eq "$A: wallet version" "5" "$(json_val "$W1" version)"
  api "$A" POST "/lab/snapshot/delete?member=all"
  echo "delete all: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: delete all removed one snapshot" "1" "$(json_val "$HTTP_BODY" deleted)"
  api "$A" GET "/lab/snapshot?member=M1"
  assert_eq "$A: the snapshot is gone (404)" "404" "$HTTP_CODE"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet without the snapshot: $HTTP_BODY"
  assert_eq "$A: the wallet body is identical without the snapshot" "$W1" "$HTTP_BODY"

  echo
  echo "-- step 5: a corrupted snapshot is flagged by reconcile and healed by deleting it --"
  api "$A" POST "/lab/snapshot/take?member=M1"
  echo "take: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: take answers the current version" "5" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: take answers the replay balance" "200" "$(json_val "$HTTP_BODY" balance)"
  api "$A" POST "/lab/snapshot/corrupt?member=M1&balance=999"
  echo "corrupt: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: corrupt answers the new snapshot balance" "999" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile (corrupted snapshot): $REC"
  assert_eq "$A: reconcile says NOT consistent" "false" "$(json_val "$REC" consistent)"
  assert_contains "$A: the member row is not ok" "$REC" '"ok":false'
  assert_eq "$A: reconcile shows the corrupted snapshotBalance" "999" "$(json_val "$REC" snapshotBalance)"
  assert_not_contains "$A: the problems list is not empty" "$REC" '"problems":\[\]'
  api "$A" POST "/lab/snapshot/delete?member=all"
  echo "delete all: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the corrupted snapshot is deleted" "1" "$(json_val "$HTTP_BODY" deleted)"
  api "$A" GET /lab/reconcile
  echo "reconcile (healed): $HTTP_BODY"
  assert_eq "$A: reconcile says consistent after deleting the snapshot" "true" "$(json_val "$HTTP_BODY" consistent)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: the wallet balance is correct after healing" "200" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 6: five more events, with and without the snapshot --"
  G1=""
  i=6
  while [ "$i" -le 10 ]; do
    earn "$A" M1 "$(printf 'c-%04d' "$i")" 10
    if [ -z "$G1" ]; then G1="$HTTP_CODE"; else G1="$G1,$HTTP_CODE"; fi
    i=$((i + 1))
  done
  echo "write answers: $G1"
  assert_eq "$A: the five earns of 10 answer 201" "201,201,201,201,201" "$G1"
  api "$A" GET "/lab/snapshot?member=M1"
  SN="$HTTP_BODY"
  echo "snapshot: HTTP $HTTP_CODE $SN"
  assert_eq "$A: the snapshot is at version 10 (the interval created it)" "10" "$(json_val "$SN" version)"
  assert_eq "$A: the snapshot balance at version 10" "250" "$(json_val "$SN" balance)"
  api "$A" GET /api/v1/members/M1/wallet
  W2="$HTTP_BODY"
  echo "wallet with the snapshot: $W2"
  assert_eq "$A: wallet balance with the snapshot" "250" "$(json_val "$W2" balance)"
  assert_eq "$A: wallet version with the snapshot" "10" "$(json_val "$W2" version)"
  api "$A" POST "/lab/snapshot/delete?member=all"
  echo "delete all: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: delete all removed the snapshot at version 10" "1" "$(json_val "$HTTP_BODY" deleted)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet without the snapshot: $HTTP_BODY"
  assert_eq "$A: the wallet body without the snapshot equals the body with it" "$W2" "$HTTP_BODY"
  if await_projection "$A" M1 10; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 10 (bounded wait)" "caught up" "$P"
  api "$A" GET /lab/reconcile
  REC="$HTTP_BODY"
  echo "reconcile: $REC"
  assert_eq "$A: reconcile says consistent at the end" "true" "$(json_val "$REC" consistent)"
  assert_eq "$A: reconcile shows no snapshot at the end" "null" "$(json_val "$REC" snapshotVersion)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-09.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-09
# Title            : Schema evolution without losing history: legacy v1 events are upcast on read, the stored rows never change, even across a rebuild
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : Events are immutable, but their shape changes over time. Schema v1 stored PointsEarned {"points":N} and PointsRedeemed
#                    {"amount":N}; schema v2 (current) stores {"points":N,"reason":"..."} for both. The app never rewrites old rows: it UPCASTS on
#                    read (v1 to v2: reason LEGACY, and for PointsRedeemed the field amount becomes points). The scenario writes two current events,
#                    then two legacy events through POST /lab/append-legacy (a lab-only way to produce rows an old version of the app would have
#                    written), and shows that the raw rows keep schemaVersion 1 and the old field names in /lab/events, while the wallet, the
#                    history (reason LEGACY), the time-travel read and a REBUILT projection all include the legacy events, and the stored rows
#                    are byte-for-byte unchanged by the rebuild. The invariants hold for history written through the lab too.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); port 20801 free (a running instance
#                    is stopped first). The scenario starts the app itself (always --lab, in-memory storage, automatic projection) and stops it
#                    in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-09   or   bash scenarios/S08-09.sh)
# Commands         : start_app eventsourced ; lab_reset ; earn c-0001 100 ; redeem c-0002 30 ; POST /lab/append-legacy?member=M1&type=PointsEarned&
#                    amount=50 ; ...type=PointsRedeemed&amount=25 ; refused legacy appends (amount 5000, amount 0, type Bogus) ; GET wallet ; GET
#                    /lab/events?member=M1 ; await_projection M1 4 ; GET history ; GET wallet?asOfVersion=3 ; POST /lab/projection/rebuild ; GET
#                    history ; GET wallet ; GET /lab/events?member=M1 ; GET /lab/reconcile
# Assertions       : 30 fixed assertions.
#                    Current events (1): the two commands answer 201,201 (1). Legacy earn (4): append-legacy answers 201 (1) with eventId EV-000003
#                    (1), version 3 (1) and schemaVersion 1 (1). Legacy redeem (3): 201 (1), version 4 (1), schemaVersion 1 (1). Refused legacy
#                    appends (4): amount 5000 (more than the balance 95) answers 422 (1) with error insufficient_points (1); amount 0 answers 422
#                    invalid_points (1); type Bogus answers 400 (1). Wallet (2): balance 95 (1) and version 4 (1). Raw events (5): 4 events are
#                    stored (1) (the refusals appended nothing); schemaVersion values 2,2,1,1 (1); the raw earned payload is {"points":50} (1);
#                    the raw redeemed payload is {"amount":25} (1); no stored payload was renamed to {"points":25 (1). Read model (4): the read
#                    model catches up to version 4 (1); history reason values UNSPECIFIED,UNSPECIFIED,LEGACY,LEGACY (1); history points 100,30,50,25
#                    (1); history balanceAfter 100,70,120,95 (1). Time travel (1): wallet?asOfVersion=3 balance 120 (1). Rebuild (6): rebuild
#                    answers replayed 4 (1) and members 1 (1); the history body after the rebuild equals the one before (1); the wallet body
#                    equals the one before (1); the /lab/events body after the rebuild equals the one before (1); reconcile says consistent (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): the raw rows show schemaVersion 1 with points or amount, the read side shows reason LEGACY and points 50 and
#                    25 (the rename), the balance is 95 at version 4 and 120 at version 3, and a rebuild changes neither the rows nor the read side.
# Diagnostic hypotheses: a history without the legacy rows or a balance of 70 means the upcaster dropped or mis-read v1 events (the field rename of
#                    PointsRedeemed is the usual culprit); schemaVersion 2 in /lab/events after append-legacy means the legacy path wrote the current
#                    schema; a changed /lab/events body after the rebuild means the rebuild rewrote stored rows; an unknown-event error in
#                    .run/eventsourced.log means an unrecognised type or version reached the serde.
# Fix              : keep the upcast chain in one place (EventSerde.toDomain), apply it on every read path (command handling, wallet, projector,
#                    rebuild), never write back, and reject unknown types or versions loudly.
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap stops the app. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 minute (one JVM start).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-09 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-09 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
OUT="$(result_file S08-09)"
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
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }

  A=eventsourced
  echo "== S08-09 schema evolution: upcasting on read, rows never rewritten =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: two current (schema v2) events --"
  begin_app "$A"
  lab_reset "$A"
  earn "$A" M1 c-0001 100
  C1="$HTTP_CODE"
  redeem "$A" M1 c-0002 30
  C2="$HTTP_CODE"
  echo "write answers: $C1 $C2 (last body: $HTTP_BODY)"
  assert_eq "$A: the two commands answer 201" "201,201" "$C1,$C2"

  echo
  echo "-- step 2: two legacy (schema v1) events through the lab --"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsEarned&amount=50"
  echo "legacy earn: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the legacy earn answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the legacy earn eventId" "EV-000003" "$(json_val "$HTTP_BODY" eventId)"
  assert_eq "$A: the legacy earn is version 3" "3" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: the legacy earn has schemaVersion 1" "1" "$(json_val "$HTTP_BODY" schemaVersion)"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsRedeemed&amount=25"
  echo "legacy redeem: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the legacy redeem answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the legacy redeem is version 4" "4" "$(json_val "$HTTP_BODY" version)"
  assert_eq "$A: the legacy redeem has schemaVersion 1" "1" "$(json_val "$HTTP_BODY" schemaVersion)"

  echo
  echo "-- step 3: the lab path keeps the invariants --"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsRedeemed&amount=5000"
  echo "legacy redeem of 5000: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: a legacy redeem above the balance answers 422" "422" "$HTTP_CODE"
  assert_eq "$A: a legacy redeem above the balance error code" "insufficient_points" "$(json_val "$HTTP_BODY" error)"
  api "$A" POST "/lab/append-legacy?member=M1&type=PointsEarned&amount=0"
  echo "legacy earn of 0: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: a legacy amount of 0 answers 422 invalid_points" "invalid_points" "$(json_val "$HTTP_BODY" error)"
  api "$A" POST "/lab/append-legacy?member=M1&type=Bogus&amount=5"
  echo "legacy bogus type: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: a legacy append of an unknown type answers 400" "400" "$HTTP_CODE"

  echo
  echo "-- step 4: wallet and raw stored rows --"
  api "$A" GET /api/v1/members/M1/wallet
  W0="$HTTP_BODY"
  echo "wallet: $W0"
  assert_eq "$A: wallet balance includes the legacy events" "95" "$(json_val "$W0" balance)"
  assert_eq "$A: wallet version includes the legacy events" "4" "$(json_val "$W0" version)"
  api "$A" GET "/lab/events?member=M1"
  EV0="$HTTP_BODY"
  echo "events: $EV0"
  assert_eq "$A: four events are stored (the refusals appended nothing)" "4" "$(count_of "$EV0" '"eventId":"EV-[0-9]{6}"')"
  assert_eq "$A: schemaVersion values are 2,2,1,1" "2,2,1,1" "$(all_vals "$EV0" schemaVersion)"
  assert_contains "$A: the raw legacy earn payload is {\"points\":50}" "$EV0" '"payload":\{"points":50\}'
  assert_contains "$A: the raw legacy redeem payload is {\"amount\":25}" "$EV0" '"payload":\{"amount":25\}'
  assert_not_contains "$A: no stored payload was renamed to points 25" "$EV0" '\{"points":25'

  echo
  echo "-- step 5: the read side upcasts --"
  if await_projection "$A" M1 4; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 4 (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/history
  H0="$HTTP_BODY"
  echo "history: $H0"
  assert_eq "$A: history reasons (legacy events show LEGACY)" "UNSPECIFIED,UNSPECIFIED,LEGACY,LEGACY" "$(all_vals "$H0" reason)"
  assert_eq "$A: history points (the amount of the legacy redeem became points)" "100,30,50,25" "$(all_vals "$H0" points)"
  assert_eq "$A: history balanceAfter values" "100,70,120,95" "$(all_vals "$H0" balanceAfter)"
  api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=3"
  echo "as of version 3: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: time travel to version 3 (through the legacy earn)" "120" "$(json_val "$HTTP_BODY" balance)"

  echo
  echo "-- step 6: a rebuilt projection includes the legacy events and the rows stay unchanged --"
  api "$A" POST /lab/projection/rebuild
  echo "rebuild: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: rebuild replayed four events" "4" "$(json_val "$HTTP_BODY" replayed)"
  assert_eq "$A: rebuild covered one member" "1" "$(json_val "$HTTP_BODY" members)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history after the rebuild equals the history before" "$H0" "$HTTP_BODY"
  api "$A" GET /api/v1/members/M1/wallet
  assert_eq "$A: the wallet after the rebuild equals the wallet before" "$W0" "$HTTP_BODY"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: the stored rows after the rebuild are unchanged" "$EV0" "$HTTP_BODY"
  api "$A" GET /lab/reconcile
  echo "reconcile: $HTTP_BODY"
  assert_eq "$A: reconcile says consistent" "true" "$(json_val "$HTTP_BODY" consistent)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-10.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-10
# Title            : PostgreSQL parity and durability: the same story on jdbc storage, events and checkpoint survive a restart, unique constraints decide the races
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run. The PostgreSQL behaviour
#                    (unique violations translated to Conflict and Duplicate, the advisory lock) is UNVERIFIED until this scenario has run on a
#                    machine with the database (check IDs C-14 and C-15).
# Purpose          : The event store is a port with two adapters. With --storage jdbc the events, the read model and the projector checkpoint live
#                    in PostgreSQL 16. This scenario proves four things from the outside: (1) parity: the story of M1 (earn 100, redeem 30) gives
#                    the same bodies, ids and balances as in memory; (2) durability: after a stop and a start of the application the wallet, the
#                    events (EV-000001, EV-000002), the read model and the checkpoint are intact, nothing is projected a second time (the
#                    in-memory counters of the new process show applied 0 and duplicatesIgnored 0) and the history has no duplicate row; (3)
#                    the unique constraints (member, version) and (member, command_id), together with the serialised append, answer concurrent
#                    commands without a duplicate version or a duplicate command: four parallel copies of one command give exactly one 201
#                    and three 200 replays, eight parallel redeems never overdraw and leave contiguous versions; (4) POST /lab/reset empties the
#                    tables and restarts the position at 1.
# Preconditions    : Java 21 and curl on PATH; the eventsourced jar built (bash scripts/build.sh eventsourced); the database up (bash scripts/db-up.sh:
#                    127.0.0.1:20805 accepts connections and .run/db-password exists) or the scenario exits with status 2; port 20801 free (a
#                    running instance is stopped first). The scenario starts the app itself (start_app eventsourced --storage jdbc, always --lab),
#                    restarts it once, and stops it in its EXIT trap. The database container is never touched. The password is read by start.sh
#                    from .run/db-password and reaches the JVM only through the environment; this scenario never reads, prints or passes it.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-10   or   bash scenarios/S08-10.sh)
# Commands         : start_app eventsourced --storage jdbc ; lab_reset ; GET /lab/info ; earn c-0001 100 ; redeem c-0002 30 ; await_projection M1 2 ;
#                    GET wallet/balance/history ; POST /lab/projection/step ; GET /lab/projection/status ; stop and start_app eventsourced --storage
#                    jdbc (no reset) ; GET /lab/info ; GET wallet ; GET /lab/events?member=M1 ; GET /lab/projection/status ; GET balance ; GET history ;
#                    earn c-0003 20 ; await_projection M1 3 ; 4 parallel earns with the same commandId c-0009 ; 8 parallel redeems r-001..r-008 ;
#                    lab_reset ; GET /lab/events ; GET /api/v1/members ; GET /lab/projection/status ; GET balance ; earn c-0001 100
# Assertions       : 51 fixed assertions.
#                    Parity (14): /lab/info storage jdbc (1); the earn answers 201 (1) with the exact body {"memberId":"M1","eventId":"EV-000001",
#                    "version":1,"type":"PointsEarned","points":100,"balance":100} (1); the redeem answers 201 (1) with the body EV-000002 version 2
#                    PointsRedeemed 30 balance 70 (1); the read model catches up (1); /wallet balance 70 (1) and version 2 (1); /balance balance
#                    70 (1), asOfVersion 2 (1), stale false (1); history balanceAfter 100,70 (1); a step after the catch-up applies 0 (1) and the
#                    status checkpoint is 2 (1). Durability (14) after the restart: /lab/info storage jdbc (1); /wallet balance 70 (1) and version
#                    2 (1); 2 events (1) with the ids EV-000001,EV-000002 (1); status checkpoint 2 (1), headPosition 2 (1), lagEvents 0 (1), applied
#                    0 (1) and duplicatesIgnored 0 (1); /balance balance 70 (1), asOfVersion 2 (1), stale false (1); history balanceAfter 100,70
#                    (1) (no duplicate row). Continue after the restart (6): the earn c-0003 answers 201 (1) with eventId EV-000003 (1); the read
#                    model catches up to version 3 (1); /balance balance 90 (1); history balanceAfter 100,70,90 (1); the stored versions are 1,2,3
#                    (1). Same command in parallel (4): exactly one 201 (1) and exactly three 200 (1) among four copies of c-0009, no 5xx (1) and
#                    exactly one stored event carries c-0009 (1); the balance is then 95 and the stream is at version 4. Parallel redeems (6): 8
#                    redeems of 30 from balance 95: at least 1 (1) and at most 3 (1) answer 201; every answer is 201, 422 insufficient_points or
#                    409 version_conflict (1); no 5xx (1); the wallet balance equals 95 - 30 x successes (1); the stored versions are exactly
#                    1..(4 + successes) (1). Reset (7): /lab/events is empty (1); /api/v1/members is {"members":[]} (1); status checkpoint 0 (1)
#                    and headPosition 0 (1); /balance of M1 answers 404 (1) with error member_not_found (1); a new earn is EV-000001 again, the
#                    position restarted (1). Sum: 14 + 14 + 6 + 4 + 6 + 7 = 51.
# Exit codes       : 0 all assertions passed; 1 an assertion failed or the app did not start; 2 a precondition is missing (tool, jar or database).
# Predicted outcome (PREDICTED, not measured): identical bodies to the memory run; after the restart the same wallet, events and checkpoint with no
#                    re-projection; exactly one winner among the identical commands, between 1 and 3 winners among the redeems, contiguous versions;
#                    the reset leaves empty tables and the position counter at 1.
# Diagnostic hypotheses: a start failure with a database message in .run/eventsourced.log means the schema script or the credentials failed
#                    (do not paste the log without checking it for secrets); applied above 0 after the restart means the checkpoint was not
#                    persisted or was reset at startup; two 201 for one commandId means the (member_id, command_id) unique constraint or its
#                    translation to Duplicate is missing; a 5xx in a burst means a unique violation was not translated (or was translated inside the
#                    aborted transaction); non-contiguous versions mean appends were not serialised or a rollback left a gap in the VERSION (gaps
#                    in the POSITION are harmless and may appear in event ids).
# Fix              : keep the unique constraints as the last line of defence, take pg_advisory_xact_lock first in the append transaction, translate
#                    DuplicateKeyException after the transaction has ended and decide Duplicate or Conflict with a fresh read, and persist the
#                    checkpoint in the same store as the read model.
# Rollback         : n/a (the lab reset empties the tables; nothing outside .run/ and the lab database is written).
# Cleanup          : the trap kills background requests, stops the app and removes the temporary files. The database stays up (bash scripts/db-down.sh).
# Expected runtime (ESTIMATE): 1 to 3 minutes (two JVM starts against PostgreSQL, 12 parallel requests).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-10 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-10 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
require_db
OUT="$(result_file S08-10)"
status=0
{
  STARTED=""
  TMPD=""
  begin_app() {
    stop_app "$1" >/dev/null 2>&1 || true
    STARTED="$STARTED $1"
    start_app "$@" || { echo "start of $1 failed (see .run/$1.log; jar missing, database down? bash scripts/build.sh all ; bash scripts/db-up.sh)"; exit 1; }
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
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/coinledger-s0810.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }

  # count_of <text> <extended regex>: number of matches, 0 when none.
  count_of() { printf '%s' "$1" | grep -oE "$2" | wc -l | tr -d ' ' || true; }
  # all_vals <json> <field>: every value of "field":value in document order, comma separated, without quotes.
  all_vals() {
    printf '%s' "$1" | grep -oE "\"$2\":(\"[^\"]*\"|-?[0-9]+|true|false|null)" | sed -E "s/^\"$2\"://; s/\"//g" | tr '\n' ',' | sed -E 's/,$//' || true
  }
  # seq_csv <n>: 1,2,...,n
  seq_csv() {
    local k=1 out=""
    while [ "$k" -le "$1" ]; do
      if [ -z "$out" ]; then out="$k"; else out="$out,$k"; fi
      k=$((k + 1))
    done
    printf '%s' "$out"
  }
  # field_of <APP> <METHOD> <PATH> <FIELD>: one request, then one field of the answer.
  field_of() {
    api "$1" "$2" "$3"
    json_val "$HTTP_BODY" "$4"
  }
  # fire <OUTFILE> <earn|redeem> <APP> <MEMBER> <COMMANDID> <POINTS>: waits (bounded: 20 s) for the barrier file, sends one command,
  # writes "<status>:<error>".
  fire() {
    local w=0
    while [ ! -e "$TMPD/go" ] && [ "$w" -lt 400 ]; do
      sleep 0.05
      w=$((w + 1))
    done
    if [ "$2" = "earn" ]; then earn "$3" "$4" "$5" "$6"; else redeem "$3" "$4" "$5" "$6"; fi
    printf '%s:%s\n' "$HTTP_CODE" "$(json_val "$HTTP_BODY" error)" > "$1"
  }
  # count_codes <prefix> <regex>: how many result files of the burst contain a line that matches.
  count_codes() { cat "$TMPD/$1".*.res 2>/dev/null | grep -Ec "$2" || true; }

  A=eventsourced
  echo "== S08-10 PostgreSQL parity and durability =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start on jdbc storage, the story --"
  begin_app "$A" --storage jdbc
  lab_reset "$A"
  assert_eq "$A: /lab/info storage" "jdbc" "$(field_of "$A" GET /lab/info storage)"
  earn "$A" M1 c-0001 100
  E_CODE="$HTTP_CODE"
  E_BODY="$HTTP_BODY"
  echo "earn 100: HTTP $E_CODE $E_BODY"
  redeem "$A" M1 c-0002 30
  R_CODE="$HTTP_CODE"
  R_BODY="$HTTP_BODY"
  echo "redeem 30: HTTP $R_CODE $R_BODY"
  assert_eq "$A: the earn answers 201" "201" "$E_CODE"
  assert_contains "$A: earn body is the same as in memory" "$E_BODY" '^\{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100\}$'
  assert_eq "$A: the redeem answers 201" "201" "$R_CODE"
  assert_contains "$A: redeem body is the same as in memory" "$R_BODY" '^\{"memberId":"M1","eventId":"EV-000002","version":2,"type":"PointsRedeemed","points":30,"balance":70\}$'
  if await_projection "$A" M1 2; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 2 (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet: $HTTP_BODY"
  assert_eq "$A: wallet balance" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance: $HTTP_BODY"
  assert_eq "$A: /balance balance" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: /balance asOfVersion" "2" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: /balance is not stale" "false" "$(json_val "$HTTP_BODY" stale)"
  api "$A" GET /api/v1/members/M1/history
  echo "history: $HTTP_BODY"
  assert_eq "$A: history balanceAfter values" "100,70" "$(all_vals "$HTTP_BODY" balanceAfter)"
  # The step takes the projector lock: when it answers, a pass of the worker that was still running has finished and the checkpoint is final.
  assert_eq "$A: a step after the catch-up applies nothing" "0" "$(field_of "$A" POST /lab/projection/step applied)"
  assert_eq "$A: the checkpoint is at position 2 before the restart" "2" "$(field_of "$A" GET /lab/projection/status checkpoint)"

  echo
  echo "-- step 2: stop and start again WITHOUT a reset: what survives --"
  begin_app "$A" --storage jdbc
  assert_eq "$A: /lab/info storage after the restart" "jdbc" "$(field_of "$A" GET /lab/info storage)"
  api "$A" GET /api/v1/members/M1/wallet
  echo "wallet after the restart: $HTTP_BODY"
  assert_eq "$A: wallet balance survived the restart" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: wallet version survived the restart" "2" "$(json_val "$HTTP_BODY" version)"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  echo "events after the restart: $EV"
  assert_eq "$A: both events survived the restart" "2" "$(count_of "$EV" '"eventId":"EV-[0-9]{6}"')"
  assert_eq "$A: the event ids are unchanged" "EV-000001,EV-000002" "$(all_vals "$EV" eventId)"
  api "$A" GET /lab/projection/status
  S_BODY="$HTTP_BODY"
  echo "status after the restart: $S_BODY"
  assert_eq "$A: the checkpoint survived the restart" "2" "$(json_val "$S_BODY" checkpoint)"
  assert_eq "$A: headPosition after the restart" "2" "$(json_val "$S_BODY" headPosition)"
  assert_eq "$A: lagEvents after the restart" "0" "$(json_val "$S_BODY" lagEvents)"
  assert_eq "$A: the new process applied no event (nothing was projected again)" "0" "$(json_val "$S_BODY" applied)"
  assert_eq "$A: the new process ignored no duplicate" "0" "$(json_val "$S_BODY" duplicatesIgnored)"
  api "$A" GET /api/v1/members/M1/balance
  echo "balance after the restart: $HTTP_BODY"
  assert_eq "$A: the read model balance survived" "70" "$(json_val "$HTTP_BODY" balance)"
  assert_eq "$A: the read model asOfVersion survived" "2" "$(json_val "$HTTP_BODY" asOfVersion)"
  assert_eq "$A: the read model is not stale" "false" "$(json_val "$HTTP_BODY" stale)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: the history has no duplicate row after the restart" "100,70" "$(all_vals "$HTTP_BODY" balanceAfter)"

  echo
  echo "-- step 3: carry on after the restart --"
  earn "$A" M1 c-0003 20
  echo "earn 20: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the earn after the restart answers 201" "201" "$HTTP_CODE"
  assert_eq "$A: the earn after the restart continues the position sequence" "EV-000003" "$(json_val "$HTTP_BODY" eventId)"
  if await_projection "$A" M1 3; then P="caught up"; else P="timeout"; fi
  assert_eq "$A: the read model catches up to version 3 (bounded wait)" "caught up" "$P"
  api "$A" GET /api/v1/members/M1/balance
  assert_eq "$A: /balance balance after the new event" "90" "$(json_val "$HTTP_BODY" balance)"
  api "$A" GET /api/v1/members/M1/history
  assert_eq "$A: history balanceAfter values after the new event" "100,70,90" "$(all_vals "$HTTP_BODY" balanceAfter)"
  api "$A" GET "/lab/events?member=M1"
  assert_eq "$A: the stored versions are 1,2,3" "1,2,3" "$(all_vals "$HTTP_BODY" version)"

  echo
  echo "-- step 4: four parallel copies of ONE command --"
  rm -f "$TMPD/go"
  i=1
  while [ "$i" -le 4 ]; do
    fire "$TMPD/dup.$i.res" earn "$A" M1 c-0009 5 &
    i=$((i + 1))
  done
  touch "$TMPD/go"
  wait
  D201="$(count_codes dup '^201:')"
  D200="$(count_codes dup '^200:')"
  D5XX="$(count_codes dup '^5[0-9][0-9]:')"
  api "$A" GET "/lab/events?member=M1"
  D_EV="$HTTP_BODY"
  echo "same command x4: created=$D201 replayed=$D200 server_errors=$D5XX"
  assert_eq "$A: exactly one of the four copies was created (201)" "1" "$D201"
  assert_eq "$A: the other three were replays (200)" "3" "$D200"
  assert_eq "$A: no 5xx answer" "0" "$D5XX"
  assert_eq "$A: exactly one stored event carries c-0009" "1" "$(count_of "$D_EV" '"commandId":"c-0009"')"

  echo
  echo "-- step 5: eight parallel redeems of 30 from a balance of 95 --"
  rm -f "$TMPD/go"
  i=1
  while [ "$i" -le 8 ]; do
    fire "$TMPD/red.$i.res" redeem "$A" M1 "$(printf 'r-%03d' "$i")" 30 &
    i=$((i + 1))
  done
  touch "$TMPD/go"
  wait
  C201="$(count_codes red '^201:')"
  C422="$(count_codes red '^422:insufficient_points$')"
  C409="$(count_codes red '^409:version_conflict$')"
  C5XX="$(count_codes red '^5[0-9][0-9]:')"
  OTHER=$((8 - C201 - C422 - C409))
  api "$A" GET /api/v1/members/M1/wallet
  BAL="$(json_val "$HTTP_BODY" balance)"
  api "$A" GET "/lab/events?member=M1"
  EV="$HTTP_BODY"
  EXP_BAL=$((95 - 30 * C201))
  echo "burst: created=$C201 insufficient=$C422 version_conflict=$C409 other=$OTHER server_errors=$C5XX balance=$BAL"
  echo "versions: $(all_vals "$EV" version)"
  assert_ge "$A: at least one parallel redeem succeeded" 1 "$C201"
  assert_le "$A: at most three parallel redeems succeeded (95 / 30)" 3 "$C201"
  assert_eq "$A: every answer is 201, 422 insufficient_points or 409 version_conflict (answers outside that set)" "0" "$OTHER"
  assert_eq "$A: no 5xx answer" "0" "$C5XX"
  assert_eq "$A: the balance is 95 minus 30 per success" "$EXP_BAL" "$BAL"
  assert_eq "$A: the stored versions are contiguous, no duplicate version" "$(seq_csv $((4 + C201)))" "$(all_vals "$EV" version)"

  echo
  echo "-- step 6: reset empties the tables --"
  lab_reset "$A"
  api "$A" GET /lab/events
  echo "events after the reset: $HTTP_BODY"
  assert_eq "$A: no event after the reset" '{"events":[]}' "$HTTP_BODY"
  api "$A" GET /api/v1/members
  assert_eq "$A: no member after the reset" '{"members":[]}' "$HTTP_BODY"
  api "$A" GET /lab/projection/status
  echo "status after the reset: $HTTP_BODY"
  assert_eq "$A: the checkpoint is 0 after the reset" "0" "$(json_val "$HTTP_BODY" checkpoint)"
  assert_eq "$A: headPosition is 0 after the reset" "0" "$(json_val "$HTTP_BODY" headPosition)"
  api "$A" GET /api/v1/members/M1/balance
  assert_eq "$A: the read model of M1 is gone (404)" "404" "$HTTP_CODE"
  assert_eq "$A: the read model of M1 error code" "member_not_found" "$(json_val "$HTTP_BODY" error)"
  earn "$A" M1 c-0001 100
  echo "earn after the reset: HTTP $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: the position counter restarted at 1" "EV-000001" "$(json_val "$HTTP_BODY" eventId)"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-11.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-11
# Title            : The comparison table, with numbers read from both apps: what event sourcing buys over a CRUD ledger and what it costs in code
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : The week's argument as a table the reader can check. The same five questions are put to the CRUD baseline and to the
#                    event-sourced app and the answers are read from the running apps, not from the documents: (1) can it answer the balance as of
#                    version 1 (time travel); (2) does it detect a duplicate command; (3) does it detect a stale writer; (4) can it prove that
#                    history equals balance, and can it repair a difference (reconcile and rebuild against consistency and nothing); (5) how many
#                    lines of main source each app needs (wc -l of src/main/**/*.java). The line counts are a PREDICTED direction only: the
#                    event-sourced app is expected to need more code than the baseline for the same HTTP contract; no performance claim is made
#                    (the event-sourced app does more work per command: an append plus an asynchronous projection). Event sourcing is not free,
#                    and for a domain this small the baseline is simpler (known defect 1, ADR-016).
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); the main source folders apps/eventsourced/src/main and
#                    apps/crud/src/main exist; ports 20801 and 20802 free (a running instance of either app is stopped first). The scenario starts
#                    both apps itself and stops them in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-11   or   bash scenarios/S08-11.sh)
# Commands         : start_app eventsourced ; start_app crud ; per app: lab_reset ; GET /lab/info ; earn c-0001 100 ; redeem c-0002 30 ;
#                    await_projection M1 2 ; GET wallet?asOfVersion=1 ; earn c-0001 100 (again) ; GET wallet ; earn c-0003 10 with expectedVersion 0 ;
#                    eventsourced: POST /lab/projection/corrupt?member=M1&balance=999 ; GET /lab/reconcile ; POST /lab/projection/rebuild ; GET
#                    /lab/reconcile ; crud: POST /lab/edit-transaction?member=M1&version=1&points=500 ; GET /lab/consistency ; POST
#                    /lab/projection/rebuild ; find ... -name '*.java' -exec cat {} + | wc -l for both apps
# Assertions       : 23 fixed assertions = 2 apps x 10 + 3 (code size).
#                    Per app (10): /lab/info names the application (1); the read model catches up to version 2 (1); time travel to version 1:
#                    event-sourced 200 (1) with balance 100 (1), CRUD 501 (1) with error not_supported (1); the same earn again: event-sourced
#                    answers 200 (a replay) (1) and the wallet balance stays 70 (1), CRUD answers 201 (1) and the balance becomes 170 (1); an earn
#                    with expectedVersion 0 on a stream that is further along: event-sourced 409 (1) version_conflict (1), CRUD 201 (1) and its
#                    transaction number is 4 (1); drift: event-sourced, after a corrupted read model reconcile says consistent false (1) and
#                    after a rebuild consistent true (1); CRUD, after an edited history row consistency says consistent false (1) and
#                    POST /lab/projection/rebuild answers 404 (1) (nothing repairs it). Code size (3): lines of main Java source of the
#                    event-sourced app at least 1 (1); of the CRUD baseline at least 1 (1); the event-sourced app has at least as many lines as
#                    the baseline (1) (the predicted direction).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool, jar or source folder).
# Predicted outcome (PREDICTED, not measured): the table reads: time travel yes / no (501); duplicate detected yes / no (earned twice); stale writer
#                    detected yes / no (accepted); drift detected and repaired yes / detected only; main code lines larger for the event-sourced app.
# Diagnostic hypotheses: a CRUD 200 on the repeated earn means the baseline was "improved" (the flaw is pinned by CrudFlawTest); an event-sourced 201
#                    on the repeated earn means idempotency is missing; a line count of 0 means the source folder is empty or the find ran from
#                    the wrong directory.
# Fix              : none needed when the table matches; a mismatch means one app drifted from the pinned contract (brief sections 3 and 5).
# Rollback         : n/a (the lab reset restores an empty ledger).
# Cleanup          : the trap stops every app this scenario started. Full cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 1 to 2 minutes (two JVM starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-11 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-11 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
# need_src <app dir>: exit 2 unless the main source folder exists.
need_src() {
  [ -d "apps/$1/src/main" ] || { echo "S08-11 precondition failed: apps/$1/src/main is missing (the line count needs the sources)" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_tool find
need_tool wc
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
need_src eventsourced
need_src crud
OUT="$(result_file S08-11)"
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

  # loc_of <app dir>: lines of main Java source (a single number).
  loc_of() {
    find "apps/$1/src/main" -type f -name '*.java' -exec cat {} + 2>/dev/null | wc -l | tr -d ' ' || true
  }

  echo "== S08-11 the comparison table, read from both apps =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start both apps --"
  begin_app eventsourced
  begin_app crud

  # table cells, filled per app
  ES_TT=""; ES_DUP=""; ES_STALE=""; ES_DRIFT=""
  CR_TT=""; CR_DUP=""; CR_STALE=""; CR_DRIFT=""

  N=0
  for A in eventsourced crud; do
    N=$((N + 1))
    echo
    echo "-- step 2.$N: $A --"
    lab_reset "$A"
    api "$A" GET /lab/info
    assert_eq "$A: /lab/info names the application" "$A" "$(json_val "$HTTP_BODY" application)"
    earn "$A" M1 c-0001 100
    redeem "$A" M1 c-0002 30
    echo "story written: last answer HTTP $HTTP_CODE $HTTP_BODY"
    if await_projection "$A" M1 2; then P="caught up"; else P="timeout"; fi
    assert_eq "$A: the read model catches up to version 2 (bounded wait)" "caught up" "$P"

    # (1) time travel
    api "$A" GET "/api/v1/members/M1/wallet?asOfVersion=1"
    T_CODE="$HTTP_CODE"
    T_BODY="$HTTP_BODY"
    echo "balance as of version 1: HTTP $T_CODE $T_BODY"
    # (2) the same command again
    earn "$A" M1 c-0001 100
    D_CODE="$HTTP_CODE"
    echo "the same earn again: HTTP $D_CODE $HTTP_BODY"
    api "$A" GET /api/v1/members/M1/wallet
    D_BAL="$(json_val "$HTTP_BODY" balance)"
    # (3) a stale writer
    earn "$A" M1 c-0003 10 ',"expectedVersion":0'
    S_CODE="$HTTP_CODE"
    S_BODY="$HTTP_BODY"
    echo "earn with expectedVersion 0: HTTP $S_CODE $S_BODY"

    if [ "$A" = "eventsourced" ]; then
      assert_eq "$A: time travel to version 1 answers 200" "200" "$T_CODE"
      assert_eq "$A: the balance as of version 1" "100" "$(json_val "$T_BODY" balance)"
      assert_eq "$A: the same earn again is a replay (200)" "200" "$D_CODE"
      assert_eq "$A: the wallet balance stays 70" "70" "$D_BAL"
      assert_eq "$A: a stale expectedVersion is refused (409)" "409" "$S_CODE"
      assert_eq "$A: a stale expectedVersion error code" "version_conflict" "$(json_val "$S_BODY" error)"
      ES_TT="yes (balance $(json_val "$T_BODY" balance) as of version 1)"
      ES_DUP="yes (HTTP $D_CODE, balance $D_BAL)"
      ES_STALE="yes (HTTP $S_CODE $(json_val "$S_BODY" error))"
      # (4) history against balance: corrupt the derived data, detect with reconcile, repair with a rebuild
      api "$A" POST "/lab/projection/corrupt?member=M1&balance=999"
      api "$A" GET /lab/reconcile
      echo "reconcile after the corruption: $HTTP_BODY"
      R1="$(json_val "$HTTP_BODY" consistent)"
      R1_REPLAY="$(json_val "$HTTP_BODY" replayBalance)"
      assert_eq "$A: reconcile detects the corrupted read model" "false" "$R1"
      api "$A" POST /lab/projection/rebuild
      api "$A" GET /lab/reconcile
      echo "reconcile after the rebuild: $HTTP_BODY"
      R2="$(json_val "$HTTP_BODY" consistent)"
      assert_eq "$A: a rebuild repairs it" "true" "$R2"
      ES_DRIFT="detected (consistent=$R1, the replay says $R1_REPLAY) and repaired by rebuild (consistent=$R2)"
    else
      assert_eq "$A: time travel answers 501" "501" "$T_CODE"
      assert_eq "$A: time travel error code" "not_supported" "$(json_val "$T_BODY" error)"
      assert_eq "$A: the same earn again is accepted (201)" "201" "$D_CODE"
      assert_eq "$A: the wallet balance became 170 (earned twice)" "170" "$D_BAL"
      assert_eq "$A: a stale expectedVersion is accepted (201)" "201" "$S_CODE"
      assert_eq "$A: the stale write became transaction 4" "4" "$(json_val "$S_BODY" version)"
      CR_TT="no (HTTP $T_CODE $(json_val "$T_BODY" error))"
      CR_DUP="no (HTTP $D_CODE, balance $D_BAL)"
      CR_STALE="no (HTTP $S_CODE, accepted)"
      # (4) history against balance: edit one history row, consistency sees the drift, nothing can say which side is right
      api "$A" POST "/lab/edit-transaction?member=M1&version=1&points=500"
      api "$A" GET /lab/consistency
      echo "consistency after the edit: $HTTP_BODY"
      K1="$(json_val "$HTTP_BODY" consistent)"
      assert_eq "$A: consistency detects the edited history row" "false" "$K1"
      api "$A" POST /lab/projection/rebuild
      echo "rebuild on the baseline: HTTP $HTTP_CODE $HTTP_BODY"
      assert_eq "$A: there is no rebuild (404): the drift cannot be repaired" "404" "$HTTP_CODE"
      CR_DRIFT="detected (consistent=$K1) but not repairable (no rebuild, no source of truth)"
    fi
  done

  echo
  echo "-- step 3: lines of main source (wc -l of src/main/**/*.java; PREDICTED direction only, no performance claim) --"
  ES_LOC="$(loc_of eventsourced)"
  CR_LOC="$(loc_of crud)"
  echo "main Java lines: eventsourced=$ES_LOC crud=$CR_LOC"
  assert_ge "eventsourced: the main source has at least 1 line" 1 "$ES_LOC"
  assert_ge "crud: the main source has at least 1 line" 1 "$CR_LOC"
  assert_ge "eventsourced has at least as many main lines as crud (predicted direction)" "$CR_LOC" "$ES_LOC"

  echo
  echo "== comparison table (values read from the two running apps in this run) =="
  printf '%-34s | %-46s | %s\n' "question" "crud (baseline)" "eventsourced"
  printf '%-34s | %-46s | %s\n' "balance as of version 1" "$CR_TT" "$ES_TT"
  printf '%-34s | %-46s | %s\n' "duplicate command detected" "$CR_DUP" "$ES_DUP"
  printf '%-34s | %-46s | %s\n' "stale writer detected" "$CR_STALE" "$ES_STALE"
  printf '%-34s | %-46s | %s\n' "history equals balance, repairable" "$CR_DRIFT" "$ES_DRIFT"
  printf '%-34s | %-46s | %s\n' "main Java lines (wc -l)" "$CR_LOC" "$ES_LOC"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scenarios/S08-12.sh`

`````bash
#!/usr/bin/env bash
# Scenario ID      : S08-12
# Title            : Startup safety and the lab guard: unsafe configuration is refused with a message that names the property and never a value, the lab is off by default and guarded when on
# Status           : GENERATED / NOT EXECUTED. Every predicted value below is a prediction until the scenario has run.
# Purpose          : A ledger that starts with a typo in its storage mode, a snapshot interval of ten million, a bind to every network interface
#                    or a database URL that points to a stranger's machine fails later and in a confusing place, or worse starts and leaks.
#                    Failing fast at startup with a message that names the PROPERTY (never its value, which may be a secret or a hostile string)
#                    is cheaper. Three layers are checked from the outside: (1) scripts/start.sh refuses a bad option value before it builds,
#                    stops or starts anything; (2) the application itself (StartupChecks, a BeanFactoryPostProcessor that runs before any other
#                    bean) refuses bad properties when its jar is started directly (start.sh always passes a loopback address, so those cases run
#                    java -jar with a bounded wait of 60 s each, the ambient environment scrubbed, port 0): the exit status is non-zero, the output
#                    names the property, does not echo the value and contains no database password; (3) the lab endpoints answer 404 not_found
#                    unless explicitly enabled (the flag is checked BEFORE the guard), and when enabled the guard answers 403 forbidden_host for a
#                    wrong Host and 400 lab_header_required for a POST without the custom header; no CORS header is ever sent; no password appears
#                    in the process list or in the application log. The database password used by three cases is a dummy generated at run time
#                    (never a literal, never on a command line); no real database or password is needed or read for a check, only compared against.
# Preconditions    : Java 21 and curl on PATH; both jars built (bash scripts/build.sh all); ports 20801 and 20802 free (a running instance of either
#                    app is stopped first); no database needed. The scenario starts apps itself (through scripts/start.sh, also WITHOUT --lab) and
#                    starts refusal cases directly with java -jar, and stops everything in its EXIT trap.
# Working directory: week-08   (run: bash scripts/run-scenario.sh S08-12   or   bash scenarios/S08-12.sh)
# Commands         : bash scripts/start.sh with a bad --storage, --projection, --snapshot-every (twice) and with crud and --storage jdbc or
#                    --projection manual (all refused) ; java -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=0 with
#                    --coinledger.storage=<bad>, --coinledger.projection.mode=<bad>, --coinledger.snapshot.every=<not a number>,
#                    --coinledger.projection.poll-ms=<out of range>, --coinledger.projection.batch=<not a number>, --server.address=<non-loopback>,
#                    --coinledger.storage=jdbc (no password), and with a dummy password: a non-loopback URL, a URL of another database kind and
#                    a URL with user info ; bash scripts/start.sh --app eventsourced and --app crud (no --lab): GET /actuator/health, GET
#                    /lab/info, POST /lab/reset (with and without the header), GET /lab/info with a hostile Host ; start_app eventsourced: refused
#                    guard requests, one accepted request, an OPTIONS preflight, ps and the application log
# Assertions       : 72 fixed assertions = 13 (start.sh refusals) + 40 (10 JVM refusals x 4) + 8 (lab off) + 11 (lab on).
#                    start.sh (13): eventsourced with --storage nosuch-storage exits with a failure status (1) and its message names --storage (1);
#                    --projection nosuch-mode exits non-zero (1) and names --projection (1); --snapshot-every abc-x exits non-zero (1) and names
#                    --snapshot-every (1); --snapshot-every 1001 exits non-zero (1) and names --snapshot-every (1); crud with --storage jdbc exits
#                    non-zero (1) and names --storage (1); crud with --projection manual exits non-zero (1); nothing was started: neither
#                    eventsourced (1) nor crud (1) answers health.
#                    JVM refusals (10 cases x 4 = 40): per case the JVM exits on its own with a failure status within the bound (1) (a start
#                    that succeeds or hangs is a failure); the output names the property or variable (1); the output does not echo the configured
#                    value (1); no generated or dummy database password appears in the output (1). The ten cases (property named, value that must
#                    not appear): 01 coinledger.storage=bogus-store; 02 coinledger.projection.mode=bogus-mode; 03 coinledger.snapshot.every=
#                    notanumber-snap; 04 coinledger.projection.poll-ms=31415926; 05 coinledger.projection.batch=notanumber-batch; 06
#                    server.address=203.0.113.9; 07 storage jdbc without CL_DB_PASSWORD (names CL_DB_PASSWORD; the default URL must not be echoed);
#                    08 jdbc with the URL jdbc:postgresql://203.0.113.9:5432/coinledger (coinledger.db.url; 203.0.113.9 must not appear); 09 jdbc
#                    with jdbc:mysql://127.0.0.1:3306/coinledger; 10 jdbc with jdbc:postgresql://uinfo-marker@127.0.0.1:20805/coinledger (user
#                    info; uinfo-marker must not appear).
#                    Lab off (8): eventsourced without --lab: /actuator/health answers 200 (1); GET /lab/info answers 404 (1) with error not_found
#                    (1); POST /lab/reset with the header answers 404 (1); POST /lab/reset without the header answers 404 (1); GET /lab/info with
#                    Host evil.example:20801 still answers 404 (1) (the flag is checked before the guard); crud without --lab: GET /lab/info 404
#                    (1) and POST /lab/reset 404 (1).
#                    Lab on (11): eventsourced with --lab: Host evil.example answers 403 (1) forbidden_host (1); POST /lab/reset without the header
#                    answers 400 (1) lab_header_required (1); POST /lab/reset with X-CoinLedger-Lab: 0 answers 400 (1) lab_header_required (1);
#                    /lab/info through Host localhost:20801 answers 200 (1); an OPTIONS preflight to /lab/reset carries no Access-Control-Allow-*
#                    header (1); the process list line of the JVM contains no PASSWORD (1); the application log contains no password assignment
#                    (1) and none of the generated database password if one exists (1).
# Exit codes       : 0 all assertions passed; 1 an assertion failed or an app did not start; 2 a precondition is missing (tool or jar).
# Predicted outcome (PREDICTED, not measured): every refusal exits non-zero within seconds with a message that names the property and does not repeat
#                    the value; with the lab off every /lab/** call answers 404 while health works; with the lab on the guard answers 403 and 400
#                    to the unsafe requests; no password shows up anywhere.
# Diagnostic hypotheses: a hung case (bounded 60 s, then killed) means the application started although it must not (StartupChecks missing, too
#                    late, or the property is not checked); output without the property name means a bare stack trace instead of a clear
#                    message; a value in the output means the message concatenated it (or a binding error from the properties record came before
#                    StartupChecks); 200 for the hostile Host with the lab on means the guard reads the wrong header; 403 instead of 404 for the
#                    hostile Host with the lab off means the guard runs before the flag check.
# Fix              : validate every property in StartupChecks with a message that names it and never prints a value, run it as a
#                    BeanFactoryPostProcessor so that it precedes every other bean, gate the lab controllers on the flag BEFORE the guard, and run
#                    the guard (Host, then header) before any lab logic.
# Rollback         : n/a (nothing is changed; the lab apps are stopped by the trap).
# Cleanup          : the trap kills any refusal JVM still alive, stops every app this scenario started and removes the temporary folder. Full
#                    cleanup: bash scripts/stop.sh all
# Expected runtime (ESTIMATE): 2 to 5 minutes (ten refused JVM starts of a few seconds, three app starts).
set -euo pipefail
cd "$(dirname "${BASH_SOURCE[0]}")/.."
. scripts/lib.sh

# need_tool <command>: exit 2 (precondition missing) with one explanatory line unless the command exists.
need_tool() {
  command -v "$1" >/dev/null 2>&1 || { echo "S08-12 precondition failed: required command not found on PATH: $1" >&2; exit 2; }
}
# need_jar <app dir> <jar name>: exit 2 unless the built jar exists.
need_jar() {
  [ -f "apps/$1/target/$2" ] || { echo "S08-12 precondition failed: apps/$1/target/$2 is missing. Build first: bash scripts/build.sh all" >&2; exit 2; }
}
need_tool curl
need_tool java
require_java_major 21
need_jar eventsourced coinledger-eventsourced.jar
need_jar crud coinledger-crud.jar
OUT="$(result_file S08-12)"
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
  TMPD="$(mktemp -d "${TMPDIR:-/tmp}/coinledger-s0812.XXXXXX")" || { echo "could not create a temporary directory"; exit 1; }
  # A dummy "password" for the cases that must get past the password check: random at run time, kept in a file (mode 600 through the
  # umask of lib.sh), never a literal, never on a command line. It is NOT a secret; it only lets the scenario prove that no password
  # value is ever echoed.
  printf 'dummy-%s' "$(od -An -N12 -tx1 /dev/urandom | tr -d ' \n')" > "$TMPD/dummy-pw"

  # start_refused <start.sh options...>: runs scripts/start.sh, sets R_RC (its exit status) and R_TXT (its output). Nothing may start.
  start_refused() {
    R_RC=0
    R_TXT="$(bash scripts/start.sh "$@" 2>&1)" || R_RC=$?
    printf '%s\n' "$R_TXT" | tail -n 2
  }

  # refuse_run <yes|no> <java args...>: starts the event-sourced jar in the background with the ambient environment removed (port 0), the
  # dummy password in CL_DB_PASSWORD when the first argument is yes, waits at most 60 s for it to exit and sets REFUSE_RC (its exit status,
  # or -1 when it was still running and had to be killed), REFUSE_LOG (its output) and REFUSE_LEAK (clean or leaked: whether the dummy
  # password, or the generated database password when .run/db-password exists, occurs in the output; compared through grep -f, so no
  # password is ever on a command line).
  refuse_run() {
    local withpw="$1" logf pid i=0 rc=0 jarf pwv=""
    shift
    jarf="apps/eventsourced/target/coinledger-eventsourced.jar"
    logf="$TMPD/refuse-$$-$RANDOM.log"
    if [ "$withpw" = "yes" ]; then pwv="$(cat "$TMPD/dummy-pw")"; fi
    export -n withpw logf jarf pwv TMPD RUN_DIR
    (
      for ev in $(compgen -A export || true); do
        case " PATH HOME LANG TMPDIR " in
          *" $ev "*) continue ;;
        esac
        unset "$ev" 2>/dev/null || true
      done
      if [ "$withpw" = "yes" ]; then export CL_DB_PASSWORD="$pwv"; fi
      exec java -Xmx256m -jar "$jarf" --server.port=0 "$@"
    ) >"$logf" 2>&1 &
    pid=$!
    REFUSE_PIDS="$pid"
    while kill -0 "$pid" 2>/dev/null && [ "$i" -lt 120 ]; do
      sleep 0.5
      i=$((i + 1))
    done
    if kill -0 "$pid" 2>/dev/null; then
      kill_background_jobs "$pid"
      wait "$pid" 2>/dev/null || true
      REFUSE_RC="-1"
    else
      wait "$pid" || rc=$?
      REFUSE_RC="$rc"
    fi
    REFUSE_PIDS=""
    REFUSE_LEAK="clean"
    if [ -s "$TMPD/dummy-pw" ] && grep -Fqf "$TMPD/dummy-pw" "$logf"; then REFUSE_LEAK="leaked"; fi
    if [ -s "$RUN_DIR/db-password" ] && grep -Fqf "$RUN_DIR/db-password" "$logf"; then REFUSE_LEAK="leaked"; fi
    REFUSE_LOG="$(cat "$logf" 2>/dev/null || true)"
    rm -f "$logf"
  }

  # refuse_case <label> <yes|no> <names regex> <value regex> <java args...>: four assertions on one refused start.
  refuse_case() {
    local label="$1" pw="$2" names="$3" value="$4" state
    shift 4
    refuse_run "$pw" "$@"
    if [ "$REFUSE_RC" = "-1" ]; then state="hung"; elif [ "$REFUSE_RC" = "0" ]; then state="started"; else state="refused"; fi
    echo "$label: exit status $REFUSE_RC ($state); first lines naming it:"
    printf '%s\n' "$REFUSE_LOG" | grep -E "$names" | head -n 2 || true
    assert_eq "$label: the JVM exits on its own with a failure status (not started, not hung)" "refused" "$state"
    assert_contains "$label: the output names the property" "$REFUSE_LOG" "$names"
    assert_not_contains "$label: the output does not echo the configured value" "$REFUSE_LOG" "$value"
    assert_eq "$label: no database password appears in the output" "clean" "$REFUSE_LEAK"
  }

  # expect2 <label> <status> <error>: two assertions on the last HTTP result.
  expect2() {
    assert_eq "$1, HTTP status" "$2" "$HTTP_CODE"
    assert_eq "$1, error code" "$3" "$(json_val "$HTTP_BODY" error)"
  }

  echo "== S08-12 startup safety, lab off by default, lab guard =="
  echo "Expectations are PREDICTIONS; the measured values below are what this run produced."

  echo
  echo "-- step 1: start.sh refuses bad option values before it starts anything --"
  stop_app eventsourced
  stop_app crud
  STARTED="$STARTED eventsourced crud"
  start_refused --app eventsourced --storage nosuch-storage --lab
  assert_ge "start.sh with a bad --storage exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --storage in its message" "$R_TXT" '--storage'
  start_refused --app eventsourced --projection nosuch-mode --lab
  assert_ge "start.sh with a bad --projection exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --projection in its message" "$R_TXT" '--projection'
  start_refused --app eventsourced --snapshot-every abc-x --lab
  assert_ge "start.sh with a non-numeric --snapshot-every exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --snapshot-every in its message (not a number)" "$R_TXT" '--snapshot-every'
  start_refused --app eventsourced --snapshot-every 1001 --lab
  assert_ge "start.sh with --snapshot-every 1001 exits with a failure status" 1 "$R_RC"
  assert_contains "start.sh names --snapshot-every in its message (above 1000)" "$R_TXT" '--snapshot-every'
  start_refused --app crud --storage jdbc --lab
  assert_ge "start.sh refuses --storage jdbc for crud" 1 "$R_RC"
  assert_contains "start.sh names --storage in its message for crud" "$R_TXT" '--storage'
  start_refused --app crud --projection manual --lab
  assert_ge "start.sh refuses --projection for crud" 1 "$R_RC"
  if app_up eventsourced; then U1="up"; else U1="down"; fi
  if app_up crud; then U2="up"; else U2="down"; fi
  assert_eq "nothing was started: eventsourced does not answer health" "down" "$U1"
  assert_eq "nothing was started: crud does not answer health" "down" "$U2"

  echo
  echo "-- step 2: the jar refuses unsafe properties by itself (each case at most 60 s) --"
  refuse_case "01 storage" no 'coinledger\.storage' 'bogus-store' --coinledger.storage=bogus-store
  refuse_case "02 projection mode" no 'coinledger\.projection\.mode' 'bogus-mode' --coinledger.projection.mode=bogus-mode
  refuse_case "03 snapshot interval (not a number)" no 'coinledger\.snapshot\.every' 'notanumber-snap' --coinledger.snapshot.every=notanumber-snap
  refuse_case "04 poll interval (out of range)" no 'coinledger\.projection\.poll-ms' '31415926' --coinledger.projection.poll-ms=31415926
  refuse_case "05 batch size (not a number)" no 'coinledger\.projection\.batch' 'notanumber-batch' --coinledger.projection.batch=notanumber-batch
  refuse_case "06 server.address (not loopback)" no 'server\.address' '203\.0\.113\.9' --server.address=203.0.113.9
  refuse_case "07 jdbc without CL_DB_PASSWORD" no 'CL_DB_PASSWORD' 'jdbc:postgresql://127\.0\.0\.1:20805' --coinledger.storage=jdbc
  refuse_case "08 jdbc URL not on loopback" yes 'coinledger\.db\.url' '203\.0\.113\.9' --coinledger.storage=jdbc --coinledger.db.url=jdbc:postgresql://203.0.113.9:5432/coinledger
  refuse_case "09 jdbc URL of another database kind" yes 'coinledger\.db\.url' 'jdbc:mysql' --coinledger.storage=jdbc --coinledger.db.url=jdbc:mysql://127.0.0.1:3306/coinledger
  refuse_case "10 jdbc URL with user info" yes 'coinledger\.db\.url' 'uinfo-marker' --coinledger.storage=jdbc --coinledger.db.url=jdbc:postgresql://uinfo-marker@127.0.0.1:20805/coinledger

  echo
  echo "-- step 3: lab disabled (the default), eventsourced and crud --"
  A=eventsourced
  URL="$(url_of "$A")"
  PORT="$(port_of "$A")"
  bash scripts/start.sh --app "$A" || { echo "start of $A failed (see .run/$A.log)"; exit 1; }
  api "$A" GET /actuator/health
  L0="$HTTP_CODE"
  api "$A" GET /lab/info
  L1_CODE="$HTTP_CODE"
  L1_ERR="$(json_val "$HTTP_BODY" error)"
  api "$A" POST /lab/reset
  L2_CODE="$HTTP_CODE"
  http_call POST "$URL/lab/reset"
  L3_CODE="$HTTP_CODE"
  http_call GET "$URL/lab/info" -H "Host: evil.example:$PORT"
  L4_CODE="$HTTP_CODE"
  echo "eventsourced, lab off: health $L0, info $L1_CODE ${L1_ERR:-?}, reset $L2_CODE, reset without header $L3_CODE, evil host $L4_CODE"
  assert_eq "$A: the health endpoint still answers 200" "200" "$L0"
  assert_eq "$A: GET /lab/info answers 404 when the lab is off" "404" "$L1_CODE"
  assert_eq "$A: GET /lab/info error code" "not_found" "$L1_ERR"
  assert_eq "$A: POST /lab/reset with the header answers 404 when the lab is off" "404" "$L2_CODE"
  assert_eq "$A: POST /lab/reset without the header answers 404 (the flag comes before the guard)" "404" "$L3_CODE"
  assert_eq "$A: a hostile Host on /lab/info still answers 404 (the flag comes before the guard)" "404" "$L4_CODE"
  stop_app "$A"
  A=crud
  bash scripts/start.sh --app "$A" || { echo "start of $A failed (see .run/$A.log)"; exit 1; }
  api "$A" GET /lab/info
  B1_CODE="$HTTP_CODE"
  api "$A" POST /lab/reset
  B2_CODE="$HTTP_CODE"
  echo "crud, lab off: info $B1_CODE, reset $B2_CODE"
  assert_eq "$A: GET /lab/info answers 404 when the lab is off" "404" "$B1_CODE"
  assert_eq "$A: POST /lab/reset answers 404 when the lab is off" "404" "$B2_CODE"
  stop_app "$A"

  echo
  echo "-- step 4: lab enabled, the guard answers, nothing leaks --"
  A=eventsourced
  STARTED="$STARTED eventsourced"
  start_app "$A" || { echo "start of $A failed (see .run/$A.log; jar missing? bash scripts/build.sh all)"; exit 1; }
  http_call GET "$URL/lab/info" -H "Host: evil.example:$PORT"
  expect2 "G1 Host evil.example" 403 forbidden_host
  http_call POST "$URL/lab/reset"
  expect2 "G2 POST without X-CoinLedger-Lab" 400 lab_header_required
  http_call POST "$URL/lab/reset" -H 'X-CoinLedger-Lab: 0'
  expect2 "G3 POST with X-CoinLedger-Lab: 0" 400 lab_header_required
  http_call GET "$URL/lab/info" -H "Host: localhost:$PORT"
  echo "accepted: /lab/info via localhost $HTTP_CODE $HTTP_BODY"
  assert_eq "$A: /lab/info through Host localhost:$PORT answers 200" "200" "$HTTP_CODE"
  http_call OPTIONS "$URL/lab/reset" -H 'Origin: http://evil.example' -H 'Access-Control-Request-Method: POST'
  echo "preflight: HTTP $HTTP_CODE"
  assert_not_contains "$A: an OPTIONS preflight gets no Access-Control-Allow-* header (no CORS anywhere)" "$HTTP_HEADERS" '[Aa]ccess-[Cc]ontrol-[Aa]llow'
  PS_OURS="$(ps -A -o command= 2>/dev/null | grep 'coinledger-eventsourced.jar' | grep -v grep || true)"
  APP_LOG="$(cat "$RUN_DIR/eventsourced.log" 2>/dev/null || true)"
  LOG_LEAK="clean"
  if [ -s "$RUN_DIR/db-password" ] && grep -Fqf "$RUN_DIR/db-password" "$RUN_DIR/eventsourced.log" 2>/dev/null; then LOG_LEAK="leaked"; fi
  assert_not_contains "$A: the process list line of the JVM contains no PASSWORD" "$PS_OURS" 'PASSWORD'
  assert_not_contains "$A: the application log contains no password assignment" "$APP_LOG" '[Pp][Aa][Ss][Ss][Ww][Oo][Rr][Dd]=[^ ]'
  assert_eq "$A: the application log contains no generated database password" "clean" "$LOG_LEAK"
  finish_assertions
} 2>&1 | tee "$OUT" || status=$?
exit "$status"
`````

## `scripts/build.sh`

`````bash
#!/usr/bin/env bash
# build.sh - builds one or all CoinLedger apps: mvn -q -f apps/<name>/pom.xml -Dmaven.test.skip=true package
#
# Usage (from week-08):  bash scripts/build.sh [eventsourced|crud|all]      (default: all)
# Needs JDK 21 and Maven (whatever 'java' and 'mvn' are on PATH; JAVA_HOME is never read or changed) and, on the first run, internet
# access so Maven can download the pinned dependencies (UNVERIFIED, checks C-01, C-02 and C-03: Spring Boot 4.0.0, the build-helper
# plugin, the PostgreSQL driver).
# Every app is its OWN Maven build (own pom.xml, own target/, no parent POM shared, no aggregation); the loop below runs independent
# builds and keeps going after a failed one, so one broken app does not hide the state of the others.
# Expected artefact per app (printed, and checked after the build):
#   apps/eventsourced/target/coinledger-eventsourced.jar     apps/crud/target/coinledger-crud.jar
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
[ "$#" -le 1 ] || die "at most one argument is accepted (eventsourced|crud|all)"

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

## `scripts/db-down.sh`

`````bash
#!/usr/bin/env bash
# db-down.sh - stops and removes the PostgreSQL container of this project (docker compose -p coinledger-w08 down). Idempotent.
#
# Usage (from week-08):  bash scripts/db-down.sh [--volumes]
#   (default)   the container and its network are removed, the data volume coinledger-w08-pgdata is KEPT: the next db-up.sh starts
#               with the same data and the same passwords (.run/db-password and .run/db-admin-password are kept as well)
#   --volumes   also removes the volume coinledger-w08-pgdata: all event data of this lab is lost and the next db-up.sh runs the init
#               script again (role and schema are recreated with the password in .run/db-password)
# Only this Compose project is addressed (-p coinledger-w08); nothing here prunes or removes any other container, image, network or
# volume, and the running applications are not touched (stop them with: bash scripts/stop.sh all).
# Exit status: 0 done; 1 refused or failed.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

VOLUMES="false"
case "${1:-}" in
  '') ;;
  --volumes) VOLUMES="true" ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac
[ "$#" -le 1 ] || die "at most one option is accepted"

need_docker
[ -f "$PROJECT_DIR/compose.yaml" ] || die "compose.yaml not found in $PROJECT_DIR"

if [ "$VOLUMES" = "true" ]; then
  log "removing the container AND the volume coinledger-w08-pgdata (all database data of this lab is deleted)"
  dc down --volumes >/dev/null || die "docker compose down --volumes failed (see the message above)"
else
  log "removing the container (the volume coinledger-w08-pgdata is kept)"
  dc down >/dev/null || die "docker compose down failed (see the message above)"
fi
log "done"
`````

## `scripts/db-up.sh`

`````bash
#!/usr/bin/env bash
# db-up.sh - starts the PostgreSQL 16 container of this project (127.0.0.1:20805) and waits until it is healthy. Idempotent.
#
# Usage (from week-08):  bash scripts/db-up.sh
# What it does:
#   1. needs docker and the 'docker compose' v2 plugin
#   2. generates .run/db-password (the application role coinledger_app) and .run/db-admin-password (the container superuser
#      coinledger_admin): 48 hex characters each (openssl rand -hex 24, else od on /dev/urandom), mode 600, ONLY when they do not
#      exist yet; they are reused until the files are deleted
#   3. hands both to Compose through the ENVIRONMENT only (CL_DB_PASSWORD, CL_DB_ADMIN_PASSWORD; never a command line, never printed)
#   4. docker compose -p coinledger-w08 -f compose.yaml up -d
#   5. waits at most 90 seconds for the container health check, then proves that the application role can log in with its password
#      and that the schema coinledger exists and is owned by it (psql INSIDE the container against the compose service name 'db', a
#      non-loopback address, so pg_hba asks for the password; the password is set inside the container from its own environment,
#      nothing secret is on any command line)
# It refuses to start when 127.0.0.1:20805 is already used by something that is not this project's container.
#
# SECURITY: the container environment (and therefore 'docker inspect coinledger-w08-db') shows both passwords to anyone who can run
# docker on this machine; treat .run/ as sensitive. That is acceptable for a local laboratory and wrong for production (known defect 17).
# The init script db/init/10-roles-and-schemas.sh only runs on the FIRST start with an empty volume: if you delete .run/ by hand but keep
# the volume, the new passwords will not match and the login check fails. Remedy: bash scripts/db-down.sh --volumes, then db-up again.
set -euo pipefail
umask 077
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  '') ;;
  -h|--help) usage_of "$0"; exit 0 ;;
  *) usage_of "$0" >&2; die "unknown option: $1" ;;
esac
[ "$#" -le 1 ] || die "no arguments are accepted"

need_docker
[ -f "$PROJECT_DIR/compose.yaml" ] || die "compose.yaml not found in $PROJECT_DIR"
mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true

ensure_secret_file "$DB_ADMIN_PASSWORD_FILE"
ensure_secret_file "$DB_PASSWORD_FILE"

if [ "$(db_container_running)" != "true" ]; then
  if port_in_use "$DB_PORT"; then
    die "port $DB_PORT on 127.0.0.1 is already in use by something that is not the $DB_CONTAINER container. Free it (for example stop the other PostgreSQL) and retry."
  fi
fi

log "starting the database: docker compose -p $COMPOSE_PROJECT up -d"
dc up -d >/dev/null || die "docker compose up failed (see the message above; is Docker running?)"

# wait_healthy <seconds>: returns when the container health check reports healthy; dies when it stops or never gets healthy.
wait_healthy() {
  local limit="$1" i=0 h=""
  while [ "$i" -lt "$limit" ]; do
    h="$(docker inspect --format '{{.State.Health.Status}}' "$DB_CONTAINER" 2>/dev/null || true)"
    if [ "$h" = "healthy" ]; then return 0; fi
    if [ "$(db_container_running)" = "false" ]; then
      docker logs --tail 20 "$DB_CONTAINER" >&2 || true
      die "the container $DB_CONTAINER stopped during start-up (log above)"
    fi
    i=$((i + 1))
    sleep 1
  done
  docker logs --tail 20 "$DB_CONTAINER" >&2 || true
  die "the container $DB_CONTAINER did not become healthy within $limit seconds (last status: ${h:-none})"
}
wait_healthy 90

# login_check: the application role logs in over a non-loopback address and sees its own schema. The SQL goes through standard
# input; PGPASSWORD is set inside the container from the container's own CL_DB_PASSWORD, for that one psql process only.
# Returns 0 only when exactly one schema named coinledger owned by coinledger_app exists.
login_check() {
  local n
  n="$(printf '%s\n' "SELECT count(*) FROM pg_namespace n JOIN pg_roles r ON r.oid = n.nspowner WHERE n.nspname = 'coinledger' AND r.rolname = 'coinledger_app';" \
    | dc exec -T db sh -c 'PGPASSWORD="$CL_DB_PASSWORD" psql -h db -U coinledger_app -d coinledger -At -v ON_ERROR_STOP=1 -f -' 2>/dev/null)" || return 1
  [ "$n" = "1" ]
}
if ! bounded 30 login_check; then
  die "the database is healthy but the application role could not log in with .run/db-password, or the schema coinledger is missing, or the check timed out. Either db/init/10-roles-and-schemas.sh failed on the first start (see: docker logs $DB_CONTAINER), or the volume is stale and was initialised with older passwords. Remedy: bash scripts/db-down.sh --volumes, then bash scripts/db-up.sh."
fi
log "database ready: 127.0.0.1:$DB_PORT database coinledger (container $DB_CONTAINER, role coinledger_app, schema coinledger; secrets in .run/, never printed)"
`````

## `scripts/health.sh`

`````bash
#!/usr/bin/env bash
# health.sh - prints the health of one or all CoinLedger apps.
#
# Usage (from week-08):  bash scripts/health.sh [eventsourced|crud|all]      (default: all)
# Output, one line per app (the storage and lab values are the ones recorded at start in .run/):
#   app=<n> port=<p> status=UP|DOWN storage=<memory|jdbc|none> lab=<true|false|none>
# Exit status: 0 every app that is started (pid file or live process) answers {"status":"UP"} and at least one is started;
#              1 a started app does not answer UP (log: .run/<app>.log);
#              2 nothing selected is running. An unknown app name exits 1.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
need_cmd curl

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (eventsourced|crud|all)"

STARTED=0
UNHEALTHY=0
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  recorded="false"
  alive="false"
  if [ -f "$RUN_DIR/$a.pid" ]; then recorded="true"; fi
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
  storage="$(read_first_line "$RUN_DIR/$a.storage")"
  lab="$(read_first_line "$RUN_DIR/$a.lab")"
  echo "app=$a port=$(port_of "$a") status=$status storage=${storage:-none} lab=${lab:-none}"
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
# lib.sh - shared helpers for the Week 08 (CoinLedger event-sourced loyalty wallet) scripts and scenarios. SOURCED, never executed:
#   . "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"
#
# Written for macOS bash 3.2 (no associative arrays, no mapfile, no ${var,,}; no empty-array expansion under set -u).
# GENERATED / NOT EXECUTED: verify on the Mac (docs/17-VERIFICATION.md). Nothing here needs sudo or touches anything outside the project
# folder (and the one Compose project coinledger-w08). No secret is stored in a script or placed on a command line: the database
# passwords travel through files with mode 600 under .run/ and through ENVIRONMENT variables only (CL_DB_PASSWORD to the JVM, to Maven
# and to Compose; CL_DB_ADMIN_PASSWORD to Compose), never through an argument list, a URL or a log.
#
# Two independent applications, both on 127.0.0.1 (cleartext HTTP, no authentication, lab only), and one PostgreSQL 16 container:
#   eventsourced   apps/eventsourced   jar coinledger-eventsourced.jar   port 20801   (memory or jdbc storage)
#   crud           apps/crud           jar coinledger-crud.jar           port 20802   (memory only)
#   database       container coinledger-w08-db (Compose project coinledger-w08)       127.0.0.1:20805
# Files under .run/ (folder mode 700, files mode 600):
#   <app>.pid  <app>.log  <app>.lab  <app>.storage  db-password  db-admin-password  results/
#
# Function index (every function is documented where it is defined):
#   basics        log die note need_cmd require_cmd is_int is_uint is_port is_num read_first_line usage_of need_val
#   .env          load_env_file require_java21 require_java_major
#   apps          is_app port_of url_of app_dir_of jar_name_of jar_rel apps_of app_pid running_apps
#   processes     port_in_use port_owner_hint _scrub_environment descendants_of kill_tree kill_background_jobs stop_process live_pid
#   HTTP          http_status http_call http_header api earn redeem
#   extraction    json_num json_val kv kv_or_zero
#   assertions    pass fail assert_eq assert_ne assert_ge assert_le assert_contains assert_not_contains assert_status
#                 finish_assertions skip_scenario
#   results       result_file
#   build         sources_newer_than ensure_built
#   scenario      lab_reset await_projection app_up require_app require_db start_app stop_app restore_default_runtime wait_ready
#   database      need_docker random_hex48 ensure_secret_file dc bounded db_container_running

if [ -n "${COINLEDGER_LIB_LOADED:-}" ]; then
  return 0
fi
COINLEDGER_LIB_LOADED=1

LIB_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(cd "$LIB_DIR/.." && pwd)"
RUN_DIR="$PROJECT_DIR/.run"
# Everything created from here on (.run/, secrets, logs, result files) is readable by this user only. The umask also applies to the
# sourcing script and to the programs it starts (Maven output, the JVMs' logs).
umask 077
if [ -d "$RUN_DIR" ] && [ ! -L "$RUN_DIR" ]; then chmod 700 "$RUN_DIR" 2>/dev/null || true; fi

# The application names. Scenarios and scripts use exactly these two.
APPS="eventsourced crud"
DB_PORT="20805"
COMPOSE_PROJECT="coinledger-w08"
DB_CONTAINER="coinledger-w08-db"
DB_PASSWORD_FILE="$RUN_DIR/db-password"
DB_ADMIN_PASSWORD_FILE="$RUN_DIR/db-admin-password"

PASS_COUNT=0
FAIL_COUNT=0
HTTP_CODE=""
HTTP_BODY=""
HTTP_TIME=""
HTTP_TIME_MS=""
HTTP_HEADERS=""
HTTP_CURL_EXIT=""

# ------------------------------------------------------------------------------------------------ basics

# log <text...>: one line "[coinledger] text" on standard error (progress and hints; standard output stays clean for results).
log() { printf '[coinledger] %s\n' "$*" >&2; }

# die <text...>: prints "[coinledger] ERROR: text" on standard error and exits the running script (or subshell) with status 1.
die() { printf '[coinledger] ERROR: %s\n' "$*" >&2; exit 1; }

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
# environment always wins over the file. Secrets are never read from it (the database passwords are generated into .run/).
ENV_KEYS="CL_HEAP"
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

# require_java_major <N>: exit 2 (precondition missing, one explanatory line) unless the 'java' on PATH reports major version N. For
# scenarios, which promise exit status 2 for a missing precondition (require_java21 above dies with status 1, which is right for
# scripts). Call it directly, never inside $(...). Never reads or changes JAVA_HOME.
require_java_major() {
  local want="${1:-21}" out first major
  out="$(java -version 2>&1 || true)"
  first="$(printf '%s\n' "$out" | grep -m 1 ' version "' || true)"
  major="$(printf '%s\n' "$first" | sed -n 's/.*version "\([0-9][0-9]*\).*/\1/p')"
  if [ "$major" != "$want" ]; then
    echo "precondition failed: Java $want is required on PATH (found: ${first:-no parsable 'java -version' output})" >&2
    exit 2
  fi
  return 0
}

# ---------------------------------------------------------------------------------------------------- apps

# is_app <name>: true for eventsourced or crud.
is_app() {
  case "${1:-}" in
    eventsourced|crud) return 0 ;;
  esac
  return 1
}

# port_of <app>: prints 20801 (eventsourced) or 20802 (crud); dies for an unknown name.
port_of() {
  case "${1:-}" in
    eventsourced) printf '20801' ;;
    crud) printf '20802' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# url_of <app>: prints http://127.0.0.1:<port>
url_of() { printf 'http://127.0.0.1:%s' "$(port_of "${1:-}")"; }

# app_dir_of <app>: the Maven project directory relative to the project root.
app_dir_of() {
  case "${1:-}" in
    eventsourced) printf 'apps/eventsourced' ;;
    crud) printf 'apps/crud' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# jar_name_of <app>: the file name of the repackaged jar. It is also the pattern that identifies our own process in a command line.
jar_name_of() {
  case "${1:-}" in
    eventsourced) printf 'coinledger-eventsourced.jar' ;;
    crud) printf 'coinledger-crud.jar' ;;
    *) die "unknown app '${1:-}' (expected one of: $APPS)" ;;
  esac
}

# jar_rel <app>: the repackaged jar, relative to the project root (apps/<name>/target/<jar>).
jar_rel() { printf '%s/target/%s' "$(app_dir_of "$1")" "$(jar_name_of "$1")"; }

# apps_of <selector>: prints the apps a script argument selects: 'all' (or empty) means every app, a name means that one; dies otherwise.
apps_of() {
  case "${1:-all}" in
    all|'') printf '%s' "$APPS" ;;
    eventsourced|crud) printf '%s' "$1" ;;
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
# TMPDIR, so the JVM inherits no SPRING_*, SERVER_*, COINLEDGER_*, CL_*, JAVA_TOOL_OPTIONS, JDK_JAVA_OPTIONS or other ambient setting.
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
  hdr="$(mktemp "${TMPDIR:-/tmp}/coinledger-hdr.XXXXXX")" || die "could not create a temporary file"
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
# own, so a scenario can send another media type, another lab header value or another Host: curl would otherwise send both headers).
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

# _id_safe <name> <value>: dies unless the value is made of [A-Za-z0-9._-] only (ids and keys that go into a URL or a JSON string).
_id_safe() {
  case "$2" in
    ''|*[!A-Za-z0-9._-]*) die "$1 must consist of letters, digits, dot, underscore and dash only" ;;
  esac
  return 0
}

# api <APP> <METHOD> <PATH> [BODY] [extra curl args...]: one request to url_of APP + PATH. PATH starts with '/' and is relative to the
# host root (callers pass /api/v1/members/M1/wallet, /lab/info, /actuator/health). BODY empty or absent = no body; otherwise it is sent
# with --data-raw and 'Content-Type: application/json' (unless an extra '-H Content-Type: ...' is given, which wins). A POST to a
# /lab/ path also carries 'X-CoinLedger-Lab: 1' (unless an extra '-H X-CoinLedger-Lab: ...' is given, or the environment variable
# API_OMIT_LAB_HEADER=true is set for that call, so a scenario can prove lab_header_required:
#   API_OMIT_LAB_HEADER=true api eventsourced POST /lab/reset
# The environment variable API_HOST_OVERRIDE, when non-empty, is sent as the Host header (for example API_HOST_OVERRIDE=evil.example:20801
# api eventsourced GET /lab/info proves forbidden_host); an extra '-H Host: ...' argument wins over it. To pass extra curl args without
# a body give BODY as ''. Sets HTTP_CODE (000 when no connection), HTTP_BODY, HTTP_HEADERS (see http_call). Returns 0.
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
    if ! _has_header "x-coinledger-lab" "$@"; then args+=(-H 'X-CoinLedger-Lab: 1'); fi
  fi
  if [ -n "${API_HOST_OVERRIDE:-}" ]; then
    if ! _has_header "host" "$@"; then args+=(-H "Host: ${API_HOST_OVERRIDE}"); fi
  fi
  http_call "$method" "$url" ${args[@]+"${args[@]}"} "$@"
  return 0
}

# _post_command <APP> <MEMBER> <earn|redeem> <COMMAND_ID> <POINTS> <EXTRA>: POST /api/v1/members/MEMBER/earn|redeem with the body
# {"commandId":"COMMAND_ID","points":POINTS<EXTRA>}. MEMBER and COMMAND_ID must consist of [A-Za-z0-9._-] (a scenario that needs a
# hostile id builds the request with api). POINTS is inserted VERBATIM as a JSON value token (100, -5, 1.5, "100" with quotes: letters,
# digits and - . + " only, at most 40 characters) so that a scenario can send a wrong type on purpose. EXTRA is empty or a raw JSON
# fragment that starts with a comma, for example ',"expectedVersion":2' or ',"reason":"BONUS"'. Sets HTTP_CODE, HTTP_BODY, HTTP_HEADERS.
_post_command() {
  local a="${1:-}" member="${2:-}" action="${3:-}" cmd="${4:-}" points="${5:-}" extra="${6:-}" body
  _id_safe member "$member"
  _id_safe commandId "$cmd"
  printf '%s' "$points" | grep -Eq '^[-0-9A-Za-z".+]{1,40}$' || die "$action: POINTS must be a plain JSON token (digits, letters, - . + and \" only)"
  case "$extra" in
    ''|,*) ;;
    *) die "$action: EXTRA_JSON_FIELDS must be empty or start with a comma" ;;
  esac
  body="$(printf '{"commandId":"%s","points":%s%s}' "$cmd" "$points" "$extra")"
  api "$a" POST "/api/v1/members/$member/$action" "$body"
  return 0
}

# earn <APP> <MEMBER> <COMMAND_ID> <POINTS> [EXTRA_JSON_FIELDS]: POST /api/v1/members/MEMBER/earn (see _post_command).
earn() {
  [ "$#" -ge 4 ] && [ "$#" -le 5 ] || die "earn: usage: earn APP MEMBER COMMAND_ID POINTS [EXTRA_JSON_FIELDS]"
  _post_command "$1" "$2" earn "$3" "$4" "${5:-}"
}

# redeem <APP> <MEMBER> <COMMAND_ID> <POINTS> [EXTRA_JSON_FIELDS]: POST /api/v1/members/MEMBER/redeem (see _post_command).
redeem() {
  [ "$#" -ge 4 ] && [ "$#" -le 5 ] || die "redeem: usage: redeem APP MEMBER COMMAND_ID POINTS [EXTRA_JSON_FIELDS]"
  _post_command "$1" "$2" redeem "$3" "$4" "${5:-}"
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

# result_file <name>: prints the path of a new timestamped result file under .run/results (for example S08-01 gives
# .run/results/S08-01-20260101-120000.txt). The name may contain letters, digits, underscore and dash only.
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

# ------------------------------------------------------------------------------ CoinLedger scenario helpers
# None of these prints a secret; nothing here needs one (the HTTP API has no credentials, known defect 5).

# lab_reset <APP>: POST /lab/reset (with the lab header). Dies unless the answer is 200 (is the app running with --lab?).
lab_reset() {
  api "$1" POST /lab/reset
  if [ "$HTTP_CODE" != "200" ]; then die "lab reset of $1 failed: HTTP $HTTP_CODE ${HTTP_BODY:-<no body>} (is it running with --lab?)"; fi
  return 0
}

# await_projection <APP> <MEMBER> <VERSION>: polls GET /api/v1/members/MEMBER/balance until asOfVersion >= VERSION and stale is false,
# bounded to about 5 seconds (50 polls, 0.1 s apart, and never longer than 6 clock seconds). Returns 0 on success, 1 on timeout. The
# last poll's answer stays in HTTP_CODE, HTTP_BODY and HTTP_HEADERS. Never dies for a timeout: the scenario decides what a timeout means.
await_projection() {
  local a="${1:-}" member="${2:-}" want="${3:-}" i=0 start asof stale
  [ "$#" -eq 3 ] || die "await_projection: usage: await_projection APP MEMBER VERSION"
  is_app "$a" || die "await_projection: unknown app '$a'"
  _id_safe member "$member"
  is_uint "$want" || die "await_projection: VERSION must be an unsigned integer, got '$want'"
  start="$(date +%s)"
  while [ "$i" -lt 50 ] && [ $(( $(date +%s) - start )) -le 5 ]; do
    api "$a" GET "/api/v1/members/$member/balance"
    if [ "$HTTP_CODE" = "200" ]; then
      asof="$(json_val "$HTTP_BODY" asOfVersion)"
      stale="$(json_val "$HTTP_BODY" stale)"
      if is_uint "$asof" && [ "$asof" -ge "$want" ] && [ "$stale" = "false" ]; then return 0; fi
    fi
    i=$((i + 1))
    sleep 0.1
  done
  return 1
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

# require_db: exit 2 (precondition missing) unless 127.0.0.1:20805 accepts a TCP connection and .run/db-password exists.
require_db() {
  if ! port_in_use "$DB_PORT" || [ ! -s "$DB_PASSWORD_FILE" ]; then
    echo "precondition failed: the database is not available (127.0.0.1:$DB_PORT closed or .run/db-password missing). Start it with: bash scripts/db-up.sh" >&2
    exit 2
  fi
  return 0
}

# start_app <APP> [extra start.sh options]: stops a running instance of APP (a scenario needs the configuration it asks for), then
# runs  bash scripts/start.sh --app APP --lab [options]  (for example --storage jdbc, --projection manual, --snapshot-every 5,
# --heap 256m). start.sh prints its 'started app=...' line on standard output. Returns start.sh's status (non-zero when the start
# failed or was refused), so 'if start_app ...' works.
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

# ------------------------------------------------------------------------------------ database (Compose)

# need_docker: docker and the 'docker compose' v2 plugin must exist.
need_docker() {
  need_cmd docker
  docker compose version >/dev/null 2>&1 || die "the 'docker compose' v2 plugin is required (docker compose version failed)"
}

# random_hex48: 48 hex characters (24 random bytes) from openssl when present, else from /dev/urandom through od. Never printed here.
random_hex48() {
  local s=""
  if command -v openssl >/dev/null 2>&1; then
    s="$(openssl rand -hex 24 2>/dev/null | tr -d '\n\r ' || true)"
  fi
  if [ "${#s}" -ne 48 ]; then
    s="$(od -An -N24 -tx1 /dev/urandom | tr -d ' \n')"
  fi
  printf '%s' "$s"
}

# ensure_secret_file <file>: creates the file with a new random 48 hex character secret (mode 600) ONLY when it is missing or empty.
ensure_secret_file() {
  local f="$1" s
  if [ -s "$f" ]; then
    chmod 600 "$f"
    return 0
  fi
  s="$(random_hex48)"
  [ "${#s}" -eq 48 ] || die "could not generate a random secret (got ${#s} characters)"
  mkdir -p "$RUN_DIR"
  chmod 700 "$RUN_DIR" 2>/dev/null || true
  printf '%s' "$s" > "$f"
  chmod 600 "$f"
  log "generated $(basename "$f") (mode 600; never printed)"
}

# dc <docker compose args...>: docker compose for THIS project only (-p coinledger-w08, this compose.yaml). The two passwords are
# exported for the command inside a subshell (environment only). compose.yaml refuses to be read without them (the ':?' form), so
# for commands that never use them (down, ps, logs) a non-secret placeholder stands in when the files are missing; 'up' is refused then.
dc() {
  local a="" p=""
  if [ -s "$DB_ADMIN_PASSWORD_FILE" ]; then a="$(cat "$DB_ADMIN_PASSWORD_FILE")"; fi
  if [ -s "$DB_PASSWORD_FILE" ]; then p="$(cat "$DB_PASSWORD_FILE")"; fi
  if [ -z "$a" ] || [ -z "$p" ]; then
    case " $* " in
      *" up "*) die "the database secrets are missing: run bash scripts/db-up.sh (it generates them), not docker compose directly" ;;
    esac
    [ -n "$a" ] || a="unused-placeholder-not-a-secret"
    [ -n "$p" ] || p="unused-placeholder-not-a-secret"
  fi
  (
    export CL_DB_ADMIN_PASSWORD="$a" CL_DB_PASSWORD="$p"
    exec docker compose -p "$COMPOSE_PROJECT" -f "$PROJECT_DIR/compose.yaml" "$@"
  )
}

# bounded <seconds> <command...>: runs the command (a function or a program) in the background and abandons it after <seconds>, so a
# hung 'docker compose exec' can never block a script for ever. Output is discarded. Returns the command's status, or 1 on timeout.
bounded() {
  local limit="$1" pid i=0
  shift
  ( "$@" >/dev/null 2>&1 ) &
  pid=$!
  while kill -0 "$pid" 2>/dev/null; do
    if [ "$i" -ge "$limit" ]; then
      kill "$pid" 2>/dev/null || true
      wait "$pid" 2>/dev/null || true
      return 1
    fi
    i=$((i + 1))
    sleep 1
  done
  wait "$pid"
}

# db_container_running: prints true or false for the container of this project (never touches another container).
db_container_running() {
  local s
  s="$(docker inspect --format '{{.State.Running}}' "$DB_CONTAINER" 2>/dev/null || true)"
  if [ "$s" = "true" ]; then printf 'true'; else printf 'false'; fi
}
`````

## `scripts/reset.sh`

`````bash
#!/usr/bin/env bash
# reset.sh - resets the lab state of running apps: POST /lab/reset with the header X-CoinLedger-Lab: 1. Needs the app started with --lab.
#
# Usage (from week-08):  bash scripts/reset.sh [eventsourced|crud|all]      (default: all)
# What a lab reset does inside the app (brief section 3.3): eventsourced clears the events (the global position restarts at 1), the
# snapshots, the read model, the checkpoint, the counters, the held events, the paused flag and the dedupe state (in jdbc mode it
# truncates the tables and restarts the sequence); crud clears every member and restarts its transaction counter. Nothing else is
# touched (no file, no other app, no other container).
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
[ "$#" -le 1 ] || die "at most one argument is accepted (eventsourced|crud|all)"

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
# run-scenario.sh - runs one Week 08 scenario, lists them, or runs all twelve in sequence.
#
# Usage (from week-08):
#   bash scripts/run-scenario.sh              (no argument) one line per scenario: id and title
#   bash scripts/run-scenario.sh list         the same
#   bash scripts/run-scenario.sh S08-07       run a single scenario (ids S08-01 .. S08-12): bash scenarios/S08-07.sh
#   bash scripts/run-scenario.sh all          run S08-01 .. S08-12 in order and print a table plus totals
#
# A single run uses what is ALREADY running. A scenario whose precondition is missing (an app that is not running, no database, no
# java) prints one explanatory line and exits 2, with nothing asserted; start what it names first, for example
#   bash scripts/start.sh --app eventsourced --lab        or        bash scripts/db-up.sh
# Scenarios that need another configuration start and stop apps themselves and leave nothing running when they finish.
# 'all' NEVER builds or starts anything on its own account: only what each scenario starts itself. It gives every scenario a clean
# slate by stopping all apps before each scenario and after the last one (stopping is not starting; the database container is never
# touched). It keeps going after a failure.
# The table reads the last line of each run,
#   scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M
# together with the exit status (0 pass or skipped, 1 an assertion failed, 2 a precondition is missing and counts as FAIL in 'all'
# because nothing was proven; a missing scenario script counts as FAIL too, so the total is always 12). A SKIPPED scenario is listed
# as SKIPPED, never as PASS, and does not make 'all' fail. 'all' prints one row per scenario of the form
#   S08-NN  scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M  <title>
# and then  passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B  and exits 1 when any scenario failed, else 0.
# A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
# Output of every run is kept in .run/results/last-<id>.txt and (by the scenario itself) in .run/results/<id>-<timestamp>.txt.
# Exit status of a single run: the scenario's (0, 1, 2); 1 for an invalid id.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

ARG="${1:-list}"
[ "$#" -le 1 ] || die "at most one argument is accepted (list, all or a scenario id S08-01 .. S08-12)"
IDS="S08-01 S08-02 S08-03 S08-04 S08-05 S08-06 S08-07 S08-08 S08-09 S08-10 S08-11 S08-12"

# title_of <file>: the text after '# Title:' (or '# Purpose:') in the scenario header; when neither exists, the first comment line
# after the shebang. Empty for a missing file.
title_of() {
  local t=""
  if [ -f "$1" ]; then
    t="$(awk '/^# *(Title|TITLE|Purpose|PURPOSE) *:/ { sub(/^# *[A-Za-z]+ *: */, ""); print; exit }' "$1")"
    if [ -z "$t" ]; then
      t="$(sed -n '2s/^# *//p' "$1")"
    fi
  fi
  printf '%s' "$t"
}

# list_scenarios: one line per existing scenario script: id, two spaces, title.
list_scenarios() {
  local id found=0
  for id in $IDS; do
    [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || continue
    found=1
    printf '%s  %s\n' "$id" "$(title_of "$PROJECT_DIR/scenarios/$id.sh")"
  done
  if [ "$found" -eq 0 ]; then echo "no scenarios found under scenarios/ (S08-01.sh .. S08-12.sh)" >&2; fi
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
  printf '%s' "$id" | grep -Eq '^S08-(0[1-9]|1[0-2])$' || die "invalid scenario id: $id (expected S08-01 .. S08-12)"
  [ -f "$PROJECT_DIR/scenarios/$id.sh" ] || die "no such scenario script: scenarios/$id.sh"
  mkdir -p "$RUN_DIR/results"
  chmod 700 "$RUN_DIR" "$RUN_DIR/results" 2>/dev/null || true
  LAST_CAPTURE="$RUN_DIR/results/last-$id.txt"
  echo "================ $id: $(title_of "$PROJECT_DIR/scenarios/$id.sh") ================"
  ( cd "$PROJECT_DIR" && bash "scenarios/$id.sh" ) 2>&1 | tee "$LAST_CAPTURE" || status=$?
  if [ "$status" -eq 2 ]; then
    {
      echo "HINT: $id exited with status 2: a precondition is not met (nothing was asserted, this is not a FAIL of the scenario itself)."
      echo "      Read the message above. Start what it names (an app: bash scripts/start.sh --app <name> --lab; the database: bash scripts/db-up.sh)."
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
# start.sh - starts ONE CoinLedger application in the background (127.0.0.1 only, cleartext HTTP). The two apps may run together.
#
# Usage (from week-08):
#   bash scripts/start.sh --app eventsourced|crud [--storage memory|jdbc] [--projection auto|manual] [--snapshot-every N]
#                         [--lab] [--heap 256m]
#
#   --app NAME            required: eventsourced (port 20801, jar apps/eventsourced/target/coinledger-eventsourced.jar) or
#                         crud (port 20802, jar apps/crud/target/coinledger-crud.jar)
#   --storage S           eventsourced ONLY: memory (default of the app) or jdbc (PostgreSQL 16 on 127.0.0.1:20805); passed as
#                         --coinledger.storage=S. jdbc needs the database (bash scripts/db-up.sh) and .run/db-password. For crud only
#                         memory is accepted (it has no database); jdbc is refused
#   --projection M        eventsourced ONLY: auto (a worker thread projects) or manual (nothing projects until a lab 'step');
#                         passed as --coinledger.projection.mode=M
#   --snapshot-every N    eventsourced ONLY: snapshot interval 0..1000 (0 turns snapshots off); passed as
#                         --coinledger.snapshot.every=N
#   --lab                 enable the /lab/** endpoints (--coinledger.lab.enabled=true); without it /lab/** answers 404
#   --heap 256m           -Xmx of the JVM (default CL_HEAP from the environment or .env, else 256m)
# There is no --port: the ports are fixed. Options that are not given are NOT passed: the application's own defaults apply.
#
# What it does, in order: validates every option VALUE (before anything is built, stopped or started; a bad value exits 1 at once);
# for jdbc requires .run/db-password (created by scripts/db-up.sh) and a database answering on 127.0.0.1:20805; REFUSES (exit 1) when
# a live pid file of this app exists (stop it first: bash scripts/stop.sh NAME) or when the port is already used by a process that is
# not ours; builds the app's jar when it is missing or stale (ensure_built); starts  java -jar apps/<name>/target/<jar>  with the
# settings as spring arguments; records .run/NAME.pid, NAME.log, NAME.lab and NAME.storage (memory or jdbc); waits at most 60 seconds
# for GET /actuator/health and prints one line:
#   started app=<n> storage=<memory|jdbc> lab=<true|false> url=http://127.0.0.1:<port>
# On failure it prints the last 30 log lines, stops what it started and exits 1. Exit status: 0 started, 1 any failure or refusal.
#
# ENVIRONMENT HYGIENE: the JVM starts with a cleaned environment: only PATH, HOME, LANG and TMPDIR are inherited, so no ambient
# SPRING_*, SERVER_*, COINLEDGER_*, CL_*, JAVA_TOOL_OPTIONS or JDK_JAVA_OPTIONS can change the behaviour. This is done by unsetting
# everything else inside a subshell right before exec (the effect of 'env -i') instead of 'env -i NAME=value java', because a value
# after 'env' would sit on a command line. Only non-secret settings are program arguments.
# SECRET: the database password goes to the JVM ONLY as the environment variable CL_DB_PASSWORD (read from .run/db-password), and only
# when the storage is jdbc. It is on no command line, in no URL and is never printed or logged. Same-user visibility through
# 'ps eww' and through the files under .run/ (mode 600) is an accepted local-lab residual risk (known defect 17, check C-17).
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
HEAP="${CL_HEAP:-}"
HEAP_SRC="script default"
if [ -n "$HEAP" ]; then HEAP_SRC="$(env_src CL_HEAP)"; else HEAP="256m"; fi
OPT_APP=""
OPT_STORAGE=""
OPT_PROJECTION=""
OPT_SNAPSHOT=""
OPT_LAB="false"

while [ $# -gt 0 ]; do
  case "$1" in
    --app) need_val "$@"; OPT_APP="$2"; shift 2 ;;
    --storage) need_val "$@"; OPT_STORAGE="$2"; shift 2 ;;
    --projection) need_val "$@"; OPT_PROJECTION="$2"; shift 2 ;;
    --snapshot-every) need_val "$@"; OPT_SNAPSHOT="$2"; shift 2 ;;
    --lab) OPT_LAB="true"; shift ;;
    --heap) need_val "$@"; HEAP="$2"; HEAP_SRC="flag --heap"; shift 2 ;;
    --port|--port=*) die "--port is not offered: the ports are fixed (20801, 20802)" ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    *) usage_of "$0" >&2; die "unknown option: $1" ;;
  esac
done

# ---- 2. validation of every value (before anything is built, stopped or started)
[ -n "$OPT_APP" ] || { usage_of "$0" >&2; die "--app is required (one of: $APPS)"; }
is_app "$OPT_APP" || die "unknown app '$OPT_APP': --app must be one of: $APPS"
APP="$OPT_APP"
PORT="$(port_of "$APP")"
JAR_NAME="$(jar_name_of "$APP")"

STORAGE="memory"
if [ -n "$OPT_STORAGE" ]; then
  case "$OPT_STORAGE" in
    memory) STORAGE="memory" ;;
    jdbc)
      [ "$APP" = "eventsourced" ] || die "--storage jdbc is only valid for --app eventsourced (crud has no database)"
      STORAGE="jdbc"
      ;;
    *) die "--storage must be memory or jdbc (got: $OPT_STORAGE)" ;;
  esac
fi
if [ -n "$OPT_PROJECTION" ]; then
  [ "$APP" = "eventsourced" ] || die "--projection is only valid for --app eventsourced (got --app $APP)"
  case "$OPT_PROJECTION" in
    auto|manual) ;;
    *) die "--projection must be auto or manual (got: $OPT_PROJECTION)" ;;
  esac
fi
if [ -n "$OPT_SNAPSHOT" ]; then
  [ "$APP" = "eventsourced" ] || die "--snapshot-every is only valid for --app eventsourced (got --app $APP)"
  is_uint "$OPT_SNAPSHOT" || die "--snapshot-every must be an unsigned integer 0..1000 (got: $OPT_SNAPSHOT)"
  [ "$OPT_SNAPSHOT" -le 1000 ] || die "--snapshot-every must be at most 1000 (got: $OPT_SNAPSHOT)"
fi
printf '%s' "$HEAP" | grep -Eq '^[0-9]{1,5}[mMgG]$' || die "--heap must look like 256m or 2g"

DB_PW=""
if [ "$STORAGE" = "jdbc" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "storage jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  chmod 600 "$DB_PASSWORD_FILE" 2>/dev/null || true
  DB_PW="$(cat "$DB_PASSWORD_FILE")"
  printf '%s' "$DB_PW" | grep -Eq '^[A-Za-z0-9._-]{16,128}$' || die ".run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)"
  port_in_use "$DB_PORT" || die "storage jdbc needs the database on 127.0.0.1:$DB_PORT, which does not answer: bash scripts/db-up.sh"
fi

require_java21
need_cmd curl

mkdir -p "$RUN_DIR"
chmod 700 "$RUN_DIR" 2>/dev/null || true
VLOG="$RUN_DIR/$APP.log"
VPID="$RUN_DIR/$APP.pid"

# ---- 3. refuse to start twice: a live pid file of this app, or a port used by something that is not ours (nothing is stopped here)
LIVE=""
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
for _prefix in CL_ COINLEDGER_ SPRING_ SERVER_ MANAGEMENT_; do
  for _v in $(compgen -A export "$_prefix" || true); do
    case "$_v" in
      CL_HEAP) ;;   # consumed above as a tunable default, not "ignored"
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

# ---- 5. report: effective settings (never a secret)
log "effective app             = $APP"
log "effective storage         = $STORAGE"
if [ -n "$OPT_PROJECTION" ]; then log "effective projection mode = $OPT_PROJECTION"; elif [ "$APP" = "eventsourced" ]; then log "effective projection mode = application default"; fi
if [ -n "$OPT_SNAPSHOT" ]; then log "effective snapshot every  = $OPT_SNAPSHOT"; elif [ "$APP" = "eventsourced" ]; then log "effective snapshot every  = application default"; fi
log "effective lab endpoints   = $OPT_LAB"
log "effective heap            = $HEAP  (source: $HEAP_SRC)"
log "effective port            = $PORT (127.0.0.1 only, cleartext HTTP)"
if [ "$STORAGE" = "jdbc" ]; then
  log "database password         = from .run/db-password, handed to the JVM as environment variable CL_DB_PASSWORD only (never printed)"
fi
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

# ---- 6. the JVM command: only non-secret settings (arrays are never empty: bash 3.2 fails on an empty array under set -u)
JAR_FILE="$(jar_rel "$APP")"
JVM_OPTS=("-Xmx$HEAP")
APP_ARGS=("--server.port=$PORT" "--server.address=127.0.0.1" "--coinledger.lab.enabled=$OPT_LAB")
if [ "$APP" = "eventsourced" ]; then
  APP_ARGS+=("--coinledger.storage=$STORAGE")
  if [ -n "$OPT_PROJECTION" ]; then APP_ARGS+=("--coinledger.projection.mode=$OPT_PROJECTION"); fi
  if [ -n "$OPT_SNAPSHOT" ]; then APP_ARGS+=("--coinledger.snapshot.every=$OPT_SNAPSHOT"); fi
fi

: > "$VLOG"
rm -f "$VPID" "$RUN_DIR/$APP.storage" "$RUN_DIR/$APP.lab"
# If an ambient exported variable happens to have the name of one of this script's variables (APP, DB_PW, JAR_FILE, STORAGE ...), a
# plain assignment keeps it exported and the scrub in the subshell would unset it, so 'set -u' would then kill the subshell before java
# starts. 'export -n' drops the export attribute of OUR variables (their values stay) so that only foreign variables are scrubbed.
export -n APP PORT STORAGE JAR_NAME JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR LIB_DIR RUN_DIR VLOG VPID HEAP HEAP_SRC DB_PW OPT_APP OPT_STORAGE OPT_PROJECTION OPT_SNAPSHOT OPT_LAB LIVE SCRUBBED
# The environment is assembled inside a subshell that then exec's java, so the password lives only in that process's environment (never
# in an argument list). $! is the pid of the subshell, which becomes the JVM a moment later (exec nohup java is the same process).
(
  cd "$PROJECT_DIR"
  _scrub_environment
  if [ "$STORAGE" = "jdbc" ]; then
    export CL_DB_PASSWORD="$DB_PW"
  fi
  exec nohup java "${JVM_OPTS[@]}" -jar "$JAR_FILE" "${APP_ARGS[@]}" >> "$VLOG" 2>&1 < /dev/null
) &
PID_NEW="$!"
echo "$PID_NEW" > "$VPID"
DB_PW=""
unset DB_PW

printf '%s\n' "$STORAGE" > "$RUN_DIR/$APP.storage"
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
  abort_start "app $APP did not become ready within 60 seconds (or exited); storage=$STORAGE"
fi

log "pid $PID_NEW, log .run/$APP.log (stop with: bash scripts/stop.sh $APP)"
printf 'started app=%s storage=%s lab=%s url=http://127.0.0.1:%s\n' "$APP" "$STORAGE" "$OPT_LAB" "$PORT"
exit 0
`````

## `scripts/stop.sh`

`````bash
#!/usr/bin/env bash
# stop.sh - stops the CoinLedger app(s) recorded in .run/<app>.pid. Idempotent.
#
# Usage (from week-08):  bash scripts/stop.sh [eventsourced|crud|all]      (default: all)
#
# Each process gets SIGTERM (graceful), a bounded wait of 10 seconds, then SIGKILL of that pid tree only, and only for the pid in the
# pid file after checking that the process really is ours (the jar name coinledger-eventsourced.jar or coinledger-crud.jar in the
# command line; guards against pid reuse). It never uses pkill or killall and never signals anything else. Removes .run/<app>.pid,
# .storage and .lab. The logs stay in place. The database container is NOT touched (bash scripts/db-down.sh).
# Exit status: 0 always (nothing running is not an error), except 1 for an unknown app name.
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

case "${1:-}" in
  -h|--help) usage_of "$0"; exit 0 ;;
esac
[ "$#" -le 1 ] || die "at most one argument is accepted (eventsourced|crud|all)"

# assigned first: a die inside $(...) in a 'for' list would be swallowed, an assignment stops the script (set -e)
SELECTED="$(apps_of "${1:-all}")"
for a in $SELECTED; do
  stop_process "$a" "$RUN_DIR/$a.pid" 10 "$(jar_name_of "$a")"
  rm -f "$RUN_DIR/$a.storage" "$RUN_DIR/$a.lab"
done
exit 0
`````

## `scripts/test.sh`

`````bash
#!/usr/bin/env bash
# test.sh - runs the tests of one or all CoinLedger apps with Maven and prints a short summary per app and in total.
#
# Usage (from week-08):
#   bash scripts/test.sh [eventsourced|crud|all] [--with-db] [--tests PATTERN] [--offline] [-- <maven arguments>]
#     (no app = all)  mvn -q -f apps/<name>/pom.xml test
#   bash scripts/test.sh eventsourced --tests '*PlainTest'          only the plain tests of the event-sourced app
#   bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'
#   --tests PATTERN   becomes -Dtest=PATTERN and -Dsurefire.failIfNoSpecifiedTests=false (an app may have no test that matches: it then
#                     shows tests_run=0). PATTERN may contain letters, digits and . _ * # , ! | only.
#   --with-db         hands .run/db-password to the Maven process of the eventsourced app as the environment variable CL_DB_PASSWORD
#                     (environment only, never a command line) so that the database tests (*AdapterTest, *JdbcBehaviourTest) run; they
#                     also need the database: bash scripts/db-up.sh. This option REQUIRES the database to be up and the password file
#                     to exist (otherwise exit 1 before Maven starts). WITHOUT this flag every ambient CL_DB_PASSWORD is removed, so a
#                     default run needs no database and the database-gated tests count as skipped.
#   --offline         adds Maven's -o (use only when every dependency and plugin is already in ~/.m2; by default Maven may download).
# The Maven arguments after '--' are limited to -Dname=value properties and the flags -q -B -e -o (nothing that could point Maven at
# another pom or settings file).
#
# "Offline" in the sense of this lab: no running app, no database and no network service is needed. The Spring tests start their OWN
# server on a random port, so they do not collide with ports 20801 and 20802 and a running app is not touched. Every ambient setting
# that Spring would read from the process environment (SPRING_*, SERVER_*, MANAGEMENT_*, COINLEDGER_*, CL_*) is removed first. The
# first run needs internet access for the dependencies (UNVERIFIED, C-01, C-02, C-03). Output of every app is also saved under
# .run/results/ (it contains no secret).
# Summary: before Maven starts a marker file is created; afterwards only the surefire report files NEWER than the marker
# (apps/<name>/target/surefire-reports/*.txt written by THIS run, never a stale one) are added up and printed as:
#   app=NAME tests_run=N failures=N errors=N skipped=N
#   app=NAME maven_exit_status=N
#   total tests_run=N failures=N errors=N skipped=N
# Exit status: 0 every selected app's Maven run succeeded and no test failed or errored; 1 otherwise (a failing test, a compile error,
# a Maven failure, --with-db without the database); 2 usage error (unknown argument, refused Maven argument, bad pattern).
set -euo pipefail
. "$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)/lib.sh"

SEL=""
PATTERN=""
OFFLINE="false"
WITH_DB="false"
EXTRA=()
while [ $# -gt 0 ]; do
  case "$1" in
    --tests)
      if [ "$#" -lt 2 ] || [ "${2#--}" != "$2" ]; then echo "--tests needs a pattern" >&2; exit 2; fi
      PATTERN="$2"; shift 2 ;;
    --offline) OFFLINE="true"; shift ;;
    --with-db) WITH_DB="true"; shift ;;
    -h|--help) usage_of "$0"; exit 0 ;;
    --) shift; if [ $# -gt 0 ]; then EXTRA=("$@"); fi; break ;;
    eventsourced|crud|all)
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

# Ambient settings that would change what the tests expect (this also removes an ambient CL_DB_PASSWORD and CL_DB_ADMIN_PASSWORD).
for _prefix in SPRING_ SERVER_ MANAGEMENT_ COINLEDGER_ CL_; do
  for _v in $(compgen -A export "$_prefix" || true); do unset "$_v"; done
done

# The password is read into an UNEXPORTED variable and exported only inside the one subshell that runs Maven below.
DB_PW=""
if [ "$WITH_DB" = "true" ]; then
  [ -s "$DB_PASSWORD_FILE" ] || die "--with-db needs .run/db-password: start the database first with: bash scripts/db-up.sh"
  port_in_use "$DB_PORT" || die "--with-db needs the database on 127.0.0.1:$DB_PORT: bash scripts/db-up.sh"
  DB_PW="$(cat "$DB_PASSWORD_FILE")"
  printf '%s' "$DB_PW" | grep -Eq '^[A-Za-z0-9._-]{16,128}$' || die ".run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)"
fi
export -n DB_PW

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
  (
    cd "$PROJECT_DIR"
    # only the event-sourced app has database-gated tests; the crud app never receives the password
    if [ "$WITH_DB" = "true" ] && [ "$a" = "eventsourced" ]; then
      export CL_DB_PASSWORD="$DB_PW"
    fi
    exec mvn "${MVN_ARGS[@]}"
  ) 2>&1 | tee "$OUT" || status=$?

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
DB_PW=""

echo "total tests_run=$TOTAL_R failures=$TOTAL_F errors=$TOTAL_E skipped=$TOTAL_S"
exit "$OVERALL"
`````

