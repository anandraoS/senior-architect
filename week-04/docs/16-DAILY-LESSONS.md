# 16 - Daily Lessons (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED, ESTIMATE or UNVERIFIED; where a command depends on macOS, curl, `openssl`, `keytool`, JDK output formats or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java behaviour it is marked "verify on the Mac". Measurement tables are blank. No sentence here says that REST or gRPC, platform threads, virtual threads or WebFlux is faster; where a direction is given it is a PREDICTION with its reasoning and the circumstances in which it would be wrong. Learning mastery is a separate status from generation (see [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md)); nothing here is complete until you have done the work. The 35 known items (12 FIXED, 23 OPEN) are in [17-VERIFICATION.md](17-VERIFICATION.md) section 8; they are cited as "17 section 8 item N".

Six sessions of 90 minutes plus one optional revision day. Every session has the same five blocks:

| Block | Minutes | Purpose |
|---|---|---|
| Concepts | 20 | Specific reading, then say the idea in your own words (with the kid-friendly picture) |
| Design | 20 | A paper or Markdown exercise that produces an artefact |
| Code | 30 | Exact commands and file reading in this repository |
| Failure simulation | 10 | A bounded, safe fault and its diagnosis |
| Communication and interview | 10 | Speak the answer aloud; use [13-QUESTIONS.md](13-QUESTIONS.md) |

## How to use this file

1. Working directory is `week-04` for every command unless stated. The parent folder name (`senior -architect`) contains a space, so quote any path you type that includes it.
2. Core work is exactly the five blocks (90 minutes). Optional extended exercises are listed separately at the end of each day. They are NOT part of the 90 minutes: scenarios restart the application, wait for it, run load and shut down again, which takes minutes each, and the first Maven build needs internet and time.
3. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on the `PATH` (never export `JAVA_HOME` for this project), Maven 3.9.x, curl, `keytool` (comes with the JDK), optional `openssl` and `grpcurl`, a first successful `bash scripts/build.sh` and a first `bash scripts/test.sh` (330 test executions predicted from 330 declared tests in 40 classes; see [10-TESTING.md](10-TESTING.md) and checks C-01 to C-20 in [17-VERIFICATION.md](17-VERIFICATION.md)). If the first build has not been done, do it before the session: the first Maven run downloads Spring, Tomcat, Netty, grpc-java and `protoc` and can take longer than a session block (verify on the Mac).
4. Only one tracking runtime runs at a time, plus the courier simulator. Ports 20401 (REST), 20402 (gRPC), 20403 (TLS, Day 3 only), 20404 (WebFlux, Days 5 and 6) and 20405 (courier simulator) must be free or already belong to this project. Everything is bound to 127.0.0.1. End every day with `bash scripts/stop.sh`.
5. `.run/` holds logs, results, the per-start courier token and the local TLS keystore. Treat it as sensitive; `bash scripts/reset.sh --yes` is DESTRUCTIVE (it deletes `.run/`) and appears only on the Revision day.
6. Never put the courier token or the keystore password on a command line. The helpers below read the token from `.run/courier-token` through curl's stdin configuration. The one literal token-like value in this file, `not-the-token`, is a fixed fake used to show a 401; it is not a secret.
7. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next.
8. Every number printed here is a PREDICTION or ILLUSTRATIVE arithmetic. Replace each with your own observation, or write "not run". Never write a result you did not see.
9. State is in memory (17 section 8 item 1): a restart re-creates the fixture of 100 parcels (30 CREATED, 40 IN_TRANSIT, 30 DELIVERED) and 383 events. With lab mode on, `bash scripts/seed.sh` (or `POST /lab/reset`) does the same without a restart. Start every session with `bash scripts/start.sh --lab` unless the day says otherwise; every lab command here assumes lab mode.

Helpers used on several days (copy into your terminal, not into a file; verify on the Mac that sourcing `scripts/lib.sh` inside `bash -c` behaves as written):

```bash
BASE=http://127.0.0.1:20401
GRPC=127.0.0.1:20402
# one courier event through the token-protected endpoint: courier_post PARCEL 'JSON'   (prints "HTTP_CODE BODY")
courier_post() { bash -c '. scripts/lib.sh; courier_event "$1" "$2"; echo "$HTTP_CODE $HTTP_BODY"' _ "$@"; }
flat()          { curl -sS "$BASE/lab/stats?format=flat"; }          # one path=value per line
reset_lab()     { curl -sS -X POST "$BASE/lab/reset"; echo; }        # {"status":"reset","parcels":100,"events":383}
stats_zero()    { curl -sS -X POST "$BASE/lab/stats/reset" -o /dev/null; }
courier_stats() { bash scripts/courier.sh stats; }
grpc()          { bash scripts/grpc.sh "$@"; }                       # grpc --method GetTracking --parcel PP-000050
```

Reading references that exist outside this repository (look them up; they are standard): RFC 9110 (HTTP semantics) and RFC 9113 (HTTP/2) for methods, status codes, multiplexing and streams; RFC 8446 (TLS 1.3) and RFC 7301 (ALPN); the gRPC documentation pages on deadlines, cancellation and status codes; the Protocol Buffers language guide (field numbers, `reserved`, unknown fields); Google's API design guide chapter on compatibility; John Little's law as taught in any queueing text; the Spring and Tomcat reference pages for the properties used in [07-CONFIGURATION.md](07-CONFIGURATION.md); the JEP text for virtual threads (JEP 444).

## Scenario integration map

The twelve labs S04-01 to S04-12 are spread over the six days, two per day. Each day has a core part that fits the 90 minutes (mostly by hand, with a handful of short commands) and an optional part (the full scripted scenario). The durations are ESTIMATES for a first run on the Mac, including application restarts; no scenario has been run. A scenario passing means its scripted assertions held on that run on that machine; it is not a performance claim.

| Scenario | Topic | Day | Core part (inside the 90 minutes) | Optional full scenario (outside) | Estimated full run |
|---|---|---|---|---|---|
| S04-01 | REST and gRPC return the same result | Day 1 | Read both adapters; run `parity` over all 100 parcels by hand | `bash scripts/run-scenario.sh S04-01` (11 assertions) | 10 to 30 seconds |
| S04-02 | Invalid ids and payloads rejected on both protocols | Day 1 | Six of the twelve bad inputs by hand | `bash scripts/run-scenario.sh S04-02` (32 assertions) | 10 to 20 seconds |
| S04-03 | Pagination without gaps or duplicates | Day 2 | Walk PP-000050 in three pages; tamper with a cursor | `bash scripts/run-scenario.sh S04-03` (16 assertions) | 5 to 10 seconds |
| S04-04 | Courier updates, transitions, duplicate suppression | Day 2 | Replay, id reuse, impossible transition, wrong token | `bash scripts/run-scenario.sh S04-04` (24 assertions) | about 5 seconds |
| S04-07 | New connection per request versus keep-alive versus h2c | Day 3 | `connbench` in three modes and the port proxy | `bash scripts/run-scenario.sh S04-07` (8 assertions) | 15 to 40 seconds |
| S04-08 | Local TLS | Day 3 | `tls-setup.sh`, `--tls`, curl with and without the PEM | Full scenario (10 assertions plus 1 conditional; restarts the application) | 1 to 3 minutes |
| S04-05 | Bounded timeout versus the unbounded baseline | Day 4 | One 504 and one hanging baseline request by hand | Full scenario (12 assertions; two restarts) | 1 to 3 minutes |
| S04-06 | Deadlines propagate, cancellation reaches the courier | Day 4 | gRPC deadline, gRPC cancel, REST abort | `bash scripts/run-scenario.sh S04-06` (7 assertions) | about 20 to 40 seconds |
| S04-09 | REST versus gRPC overhead | Day 5 | `serbench` bytes; `grpcbench` and `connbench` timings (REPORT ONLY) | `bash scripts/run-scenario.sh S04-09` (9 assertions) | 30 to 90 seconds |
| S04-10 | Platform versus virtual versus WebFlux under a slow courier | Day 5 | One runtime at a time with `slowload` | Full scenario (9 assertions; three restarts) | 2 to 5 minutes |
| S04-11 | Backward-compatible contract evolution | Day 6 | `contract` with and without `--mutate` on both runtimes | Full scenario (8 assertions plus 1 conditional with `--with-tests`) | 1 to 2 minutes |
| S04-12 | Courier outage and recovery | Day 6 | Stop and start the simulator, restart the application | Full scenario (12 assertions; two restarts) | 1 to 3 minutes |

Dependent scenarios (S04-01, S04-02, S04-03, S04-04, S04-06, S04-07, S04-09) use the runtime that is already running and exit with status 2 (nothing asserted) when it is unreachable or in the wrong mode: S04-01, S04-06 and S04-09 need an mvc runtime (gRPC exists only there). Self-restarting scenarios (S04-05, S04-08, S04-10, S04-11, S04-12) stop and start the application themselves and restore the default mode (`bash scripts/start.sh --lab`) at the end.

Question numbers and topics refer to [13-QUESTIONS.md](13-QUESTIONS.md). Decision numbers refer to [adr/README.md](adr/README.md) and [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

## Day 1

Goal: follow one request from your keyboard to the code and back, and see that REST and gRPC are two doors into the same room. Theme: client-server, DNS, TCP, HTTP, REST resources, Protobuf and gRPC, the uniform error model. Scenarios S04-01 and S04-02.

### Concepts (20 minutes)

1. Picture: the post office. A client is a person posting a letter; a server is the house that answers. The IP address is the street, the port is the flat number (20401 is the front door for REST, 20402 the side door for gRPC), DNS is the phone book that turns a name like `localhost` into a street (`127.0.0.1`, the street that only leads back to your own house). TCP is the polite "hello, hello, ready?" before any letter is read: three messages (SYN, SYN-ACK, ACK), one round trip before the first byte of the request can be sent.
2. Read [04-CONCEPTS.md](04-CONCEPTS.md) on client-server, DNS, TCP and HTTP/1.1 (headings first). Say aloud: what a request line, a header and a body are; why the status code families matter (2xx done, 4xx "you wrote the address wrong, fixing it is your job", 5xx "the post office has a problem, trying again later may help").
3. Read [adr/ADR-003-rest-json-primary-contract.md](adr/ADR-003-rest-json-primary-contract.md) and [adr/ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md). Say the difference in one breath each: REST names things by address (`/parcels/PP-000050/tracking`) and uses verbs; gRPC names actions (`GetTracking`), sends a compact binary message defined by a schema (the `.proto` file) and carries deadlines and cancellation natively.
4. Say why one `TrackingService` sits behind both doors: the rule "the same parcel gives the same answer" must be true by construction and proved by a test over all 100 parcels (S04-01), not promised.
5. Say why the error body has three keys and a stable `error` code: clients write code against the code, never against the message text (17 section 8 item 18).

### Design (20 minutes)

Artefact: `notes/day1-request-trace.md` (your own file, not in the repository).

1. Write the journey of `GET /api/v1/parcels/PP-000050/tracking` as numbered hops: name lookup, TCP connect, request line and headers, Tomcat accept, filters (request id, body limit, stats), controller, `RequestValidation.parcelId`, `TrackingService.tracking`, JSON writer, response headers (`X-Request-Id`, `Cache-Control: no-store`). Compare with the files in the Code block afterwards.
2. List the 21 error codes (see the list in 17 section 8.3) grouped by status (400, 401, 404, 405, 409, 411, 413, 415, 500, 502, 503, 504) and write next to each what a client should do: fix the request, retry later, call support, or alert.
3. Draw the REST-to-gRPC mapping table from memory: `invalid_*` to INVALID_ARGUMENT, `parcel_not_found` to NOT_FOUND, `already_delivered` to FAILED_PRECONDITION, `deadline_exceeded` to DEADLINE_EXCEEDED, `courier_unavailable` to UNAVAILABLE, `internal_error` to INTERNAL. Check it against `GrpcErrors`.
4. Decide, with a reason, why `PP-000000` (matches the pattern `^PP-[0-9]{6}$`) answers 404 `parcel_not_found` and not 400.

### Code (30 minutes)

Read (10 minutes): `backend/core/src/main/java/com/senior/parcelpath/core/api/RequestValidation.java`, `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/TrackingController.java`, `backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java` (the `serve` method), `GrpcErrors.java`, and the proto file `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`. Note that `limit` 0 in the proto means "use the default 20" and that an absent REST `null` becomes an empty string in proto.

Run (20 minutes). Start the default runtime with lab endpoints and look around:

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash scripts/health.sh
curl -sS -i "$BASE/api/v1/parcels/PP-000050/tracking"
```

PREDICTED: `start.sh` prints one line `started runtime=mvc-platform rest=http://127.0.0.1:20401 grpc=127.0.0.1:20402 tls=off courier=http://127.0.0.1:20405 lab=true`; `health.sh` prints `runtime=mvc-platform`, `rest=UP`, `grpc=UP`, `courier=UP`, `tls=off`; the tracking answer is `HTTP/1.1 200`, with `X-Request-Id` (a UUID, because you sent none), `Cache-Control: no-store` and a body starting `{"parcelId":"PP-000050","status":"IN_TRANSIT","origin":"Southgate","destination":"Lakeside","weightGrams":2050,"eventCount":45,"lastEvent":{"seq":45,"status":"IN_TRANSIT","location":"Kestrel Hub","note":"Scanned at hub","occurredAt":"2026-01-04T00:00:00Z"},"courierId":"CR-01","estimatedDelivery":"2026-01-06T01:00:00Z"}`. The numbers follow the fixture formulas of the brief (verify on the Mac; they are derived by hand).

```bash
curl -sS -i -H 'X-Request-Id: day1-demo-0001' "$BASE/api/v1/parcels/PP-000001/tracking" | grep -iE '^(HTTP|x-request-id)'
curl -sS "$BASE/api/v1/parcels/PP-000100/tracking"; echo
curl -sS "$BASE/api/v1/parcels?status=IN_TRANSIT&limit=3"; echo
grpc --method GetTracking --parcel PP-000050
```

PREDICTED: the first prints `HTTP/1.1 200` and `X-Request-Id: day1-demo-0001` (an id of 1 to 64 characters of `A-Za-z0-9_-` is echoed); PP-000100 shows `"status":"DELIVERED"` and `"estimatedDelivery":null` (the property stays, with `null`: C-03); the list page shows `PP-000031`, `PP-000032`, `PP-000033` and a `nextCursor` of the form base64url of `l1:PP-000033`; the gRPC call prints `grpc_status=OK`, an empty `error_code`, and a one-line `body=` JSON equal in shape to the REST body (the status is spelled `IN_TRANSIT` by the tool, as in REST). Then the parity run over the whole fixture (the S04-01 core):

```bash
bash -c '. scripts/lib.sh; run_lab parity --rest "http://127.0.0.1:20401" --grpc "127.0.0.1:20402" --parcels 100'
```

PREDICTED: `parcels_checked=100`, `tracking_mismatches=0`, `history_mismatches=0`, `rest_errors=0`, `grpc_errors=0`, `parity_ok=true`, then `result=done`. If a `mismatch=` line appears it names one field: that is the interesting output (S04-01 header lists the usual causes).

### Failure simulation (10 minutes)

Safe fault: send hostile input. Nothing here changes any parcel.

```bash
curl -sS -i "$BASE/api/v1/parcels/PP-12/tracking" | sed -n '1p;$p'
curl -sS "$BASE/api/v1/parcels/PP-000999/tracking"; echo
curl -sS "$BASE/api/v1/parcels/PP-000000/tracking"; echo
curl -sS "$BASE/api/v1/parcels/PP-000050/history?limit=0"; echo
curl -sS "$BASE/api/v1/parcels/PP-000050/history?limit="  | head -c 60; echo
grpc --method GetTracking --parcel PP-12
```

PREDICTED: `400` with `{"status":400,"error":"invalid_parcel_id","message":"..."}`; `404` `parcel_not_found` for PP-000999 and for PP-000000; `400 invalid_limit` for `limit=0`; the empty `limit=` is NOT an error: it means the default 20 and the answer is `200` with `"limit":20` (item 34 records the test that expected the opposite); the gRPC call prints `grpc_status=INVALID_ARGUMENT` and `error_code=invalid_parcel_id` (the tool accepts the identifier-shaped `PP-12` so the server can refuse it: item 25). No body contains `Exception`, a package name or a stack trace: that is what S04-02 asserts. Messages differ between runtimes (item 18), so compare `status` and `error`, never `message`.

### Communication and interview (10 minutes)

Answer aloud in 90 seconds each: the questions on REST versus gRPC, on what a status code is for, and on how you would prove two protocols return the same thing (use [13-QUESTIONS.md](13-QUESTIONS.md)). Practise the one-line statement: "One service layer, two thin adapters, and a parity test over the whole fixture."

### Questions to answer without notes

1. Why is `localhost` a name and `127.0.0.1` a number, and who translates one into the other? (DNS or the hosts file; the TLS certificate of Day 3 must name `localhost` because clients check the name they typed.)
2. How many round trips before the first byte of a request on a new TCP connection? (One for TCP; HTTP/1.1 sends the request right after; TLS adds more on Day 3.)
3. Why does `PP-000000` answer 404 and `PP-12` answer 400? (Shape wrong versus shape right but nothing there.)
4. What does gRPC carry that a plain REST call does not? (A deadline, cancellation and a typed status, natively.)

### Worked examples by difficulty tier (numbers ILLUSTRATIVE)

Tier 1, foundation.
1. Decode a status: a client sees `404`. Which side must change? The request or the data, not the server code; the body says `parcel_not_found`. Which retry policy? None: repeating cannot help.
2. Read a URL: in `http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20`, the scheme is `http`, the host `127.0.0.1`, the port 20401, the path `/api/v1/parcels/PP-000050/history`, the query `limit=20`.

Tier 2, applied.
1. Cost of a connection: with an ASSUMED 40 ms round trip, one new TCP connection costs 40 ms before the request; 100 calls on 100 new connections spend 4 s of waiting; on one reused connection 40 ms. (Day 3 measures the shape.)
2. Choose a code: a partner posts a body with an unknown property. Which status and code? `400 invalid_request` (the strict reader, item 12). A partner posts to a missing parcel: `404 parcel_not_found`. A partner has no token: `401 unauthorized`.

Tier 3, stretch.
1. Parity test design: what would you compare for list pages, and why does the lab tool compare tracking and history only? (The brief's same-result rule names `GetTracking` and `ListHistory`; the list endpoint exists only in REST.)
2. Error mapping hazard: why must `deadline_exceeded` map to DEADLINE_EXCEEDED and not to INTERNAL? A client library retries INTERNAL differently; the status is part of the contract.

### Expected learning

- You can trace one request through the layers and name where each status code can be produced.
- You can explain REST versus gRPC in terms of naming, encoding, deadlines and status.
- You can say what the parity test proves and what it cannot (anything outside the 100 parcels).

### Homework (45 to 60 minutes, outside the session)

1. Read `contracts/openapi-v1.yaml` for the tracking resource and list which fields are nullable.
2. Run `bash scripts/run-scenario.sh S04-01` and `S04-02` (optional extended below) and compare your hand results.
3. Write the three differences between the MVC and the reactive error texts you would expect (17 section 8 item 18) and verify them on Day 5 when the reactive runtime runs.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S04-01` then `S04-02` (the assertions are listed in the scenario headers; PASS means the stated assertions held, nothing more).
- Run the optional `grpcurl` call of check C-18 if you installed the tool.

## Day 2

Goal: page through a growing list without losing your place, and accept a scanner's messages exactly once. Theme: keyset pagination, idempotent ingest by event id, the state machine, strict validation order. Scenarios S04-03 and S04-04.

### Concepts (20 minutes)

1. Picture: a bookmark versus a page number. Imagine a library book whose pages keep being added at the end (appends). "Page 3" moves if pages are added in front; a bookmark that says "continue after sequence 20" never moves. That is a keyset cursor: opaque to the client, the server decodes `h1:20` (base64url `aDE6MjA`) and returns events with a sequence greater than 20.
2. Read [adr/ADR-006-keyset-cursor-pagination.md](adr/ADR-006-keyset-cursor-pagination.md). Say the costs: no random page access, no total count, and a list cursor by id assumes nothing is ever deleted (item 10).
3. Picture: the elevator button. Pressing it twice does not call two elevators. A courier scanner on a bad mobile network sends the same scan twice; the server recognises the `eventId` and answers 200 `replayed:true` without appending again. A different scan reusing the id is a mistake: 409 `event_id_reused`.
4. Read [adr/ADR-014-idempotent-courier-events-by-event-id.md](adr/ADR-014-idempotent-courier-events-by-event-id.md). Say the state machine: CREATED goes to IN_TRANSIT; IN_TRANSIT goes to IN_TRANSIT or DELIVERED; DELIVERED goes nowhere; posting the status name CREATED is a valid name that may never follow anything (409), while `LOST` is not a name at all (400).
5. Say the order of checks and why it matters: the body filter first (411 without Content-Length, 413 above 16384 bytes: it needs no knowledge of the parcel), then authorisation (503 or 401), then the id (400), then the media type (415), then body parsing, then field rules, then the transition (17 section 8 item 33). A wrong token must never learn whether a parcel exists. Tokens are compared in constant time: a guard who says "wrong" after the first wrong digit tells a thief how far they got.

### Design (20 minutes)

Artefact: `notes/day2-event-rules.md`.

1. Write the decision table of `POST /events`: rows are the twelve things that can be wrong (no token, bad id, unknown parcel, chunked body, 16385 bytes, wrong media type, malformed JSON, unknown property, missing field, bad field value, bad status name, impossible transition), columns the status and code. Fill it from memory, then from the tests of `CourierEventApiTest` (23 tests, read the "Proves:" comments).
2. For the history of PP-000050 (45 events, limit 20) write the three pages by sequence range and the three cursors you expect (`h1:20`, `h1:40`, none).
3. Work the interleaving: page 1 is fetched, an event (seq 46) is appended, page 2 is fetched. What does page 2 start with, and where does event 46 show up? (21, and on the last page, which now has six events.) Contrast with offset paging: what would a page of `offset=20` return if an event had been inserted at the front?
4. Decide what replay means after a restart: the idempotency record is in memory (item 1), so a replay after a restart is a new append.

### Code (30 minutes)

Read (10 minutes): `core/domain/Cursor.java`, the history method of `TrackingService` (`history`, `addEvent`), `ParcelStatus.canBeFollowedBy`, `tracking-mvc/api/CourierEventController.java` (the order of checks, the strict mapper, the constant-time comparison) and `BodyLimitFilter.java`.

Run (20 minutes). Walk PP-000050 page by page with a bash loop (no JSON tool needed):

```bash
# working directory: week-04; the application runs with lab endpoints
reset_lab
cur=""; page=1
while : ; do
  body="$(curl -sS "$BASE/api/v1/parcels/PP-000050/history?limit=20${cur:+&cursor=$cur}")"
  echo "page $page: $(printf '%s' "$body" | grep -o '"seq":' | wc -l | tr -d ' ') events, first cursor part: ${cur:-none}"
  cur="$(printf '%s' "$body" | sed -n 's/.*"nextCursor":"\([^"]*\)".*/\1/p')"
  [ -n "$cur" ] || break
  page=$((page + 1))
done
```

PREDICTED: three lines, `page 1: 20 events`, `page 2: 20 events` and `page 3: 5 events`, the last body ending `"nextCursor":null,"limit":20}`; the loop stops because no cursor string is found. Tamper with a cursor:

```bash
curl -sS "$BASE/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6MjA*"; echo
curl -sS "$BASE/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6MjA" | head -c 80; echo
```

PREDICTED: the first answers `400` `invalid_cursor` (the character `*` is not in the base64url alphabet; appending a letter instead would give `h1:201`, a VALID cursor past the end: the scenario header explains this deviation); the second returns page 2, starting at `"seq":21`. Now the courier events (the token never appears on the command line):

```bash
EID="day2-$(date +%s)-a"
BODY="{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"note\":\"day 2\"}"
courier_post PP-000030 "$BODY"
courier_post PP-000030 "$BODY"
courier_post PP-000030 "{\"eventId\":\"$EID\",\"status\":\"IN_TRANSIT\",\"location\":\"Birch Depot\",\"note\":\"day 2\"}"
courier_post PP-000100 "{\"eventId\":\"$EID-b\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}"
curl -sS -o /dev/null -w '%{http_code}\n' -X POST "$BASE/api/v1/parcels/PP-000030/events" -H 'Content-Type: application/json' -H 'X-Courier-Token: not-the-token' --data "$BODY"
curl -sS "$BASE/api/v1/parcels/PP-000030/tracking" | grep -o '"status":"[A-Z_]*","origin"\|"eventCount":[0-9]*'
```

PREDICTED, in order: `201` with `"replayed":false` and the stored event with seq 2; `200` with `"replayed":true` (same id, same content, nothing appended); `409` `event_id_reused` (same id, another location); `409` `invalid_transition` for the delivered parcel PP-000100; `401` for the fake token; the final tracking shows `"status":"IN_TRANSIT"` and `"eventCount":2` for PP-000030 (it started CREATED with one event). The 201 includes the new event's `occurredAt` from the service clock; verify its format on the Mac.

### Failure simulation (10 minutes)

Safe fault: break the order of checks and the size rules on purpose.

```bash
curl -sS -o /dev/null -w '%{http_code}\n' -X POST "$BASE/api/v1/parcels/PP-000031/events" -H 'Content-Type: application/json' -H 'Transfer-Encoding: chunked' -H 'Expect:' --data '{"eventId":"day2-chunked-0001"}'
bash -c '. scripts/lib.sh; courier_event PP-000031 "{\"eventId\":\"day2-bad-0001\",\"status\":\"LOST\",\"location\":\"Aster Hub\"}"; echo "$HTTP_CODE $HTTP_BODY"'
bash -c '. scripts/lib.sh; courier_event PP-000031 "{\"eventId\":\"day2-bad-0002\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\",\"colour\":\"red\"}"; echo "$HTTP_CODE $HTTP_BODY"'
reset_lab
```

PREDICTED: `411` (no `Content-Length`: the filter refuses before the token check, so even a request without a token learns nothing else; item 33 documents the order); `400 invalid_status` for `LOST`; `400 invalid_request` for the unknown property `colour` (the strict reader: a courier firmware typo is found instead of ignored; the cost is item 12). The reset forgets the day's events.

### Communication and interview (10 minutes)

Answer aloud: the questions on idempotency and exactly-once, on pagination versus offsets, and on validation order (see [13-QUESTIONS.md](13-QUESTIONS.md)). Practise: "Same id and same content replays, same id with other content is a conflict, and the append happens only after every rule passed."

### Questions to answer without notes

1. Why can a client not jump to page 5? (The cursor is a position, not a number; see ADR-006.)
2. What happens to an `eventId` after a restart? (Forgotten: item 1; a durable store would use a unique key.)
3. Why is a wrong token answered before the transition rule? (So nobody learns state without credentials.)
4. What is the difference between 409 `event_id_reused` and 200 `replayed:true`? (Content differs or not.)

### Worked examples by difficulty tier (numbers ILLUSTRATIVE)

Tier 1, foundation.
1. Count pages: 45 events at limit 20 give ceil(45 / 20) = 3 pages of 20, 20, 5. At limit 100, one page.
2. Pick the code: `status` `ARRIVED` gives `400 invalid_status`; `status` `DELIVERED` on a CREATED parcel gives `409 invalid_transition`.

Tier 2, applied.
1. Page and append: events 1..45, cursor `h1:20`, then seq 46 is appended; page 2 is 21..40, page 3 is 41..46 (six events). With offset paging and an insert at position 1, page 2 would repeat the last event of page 1.
2. Limits: the body limit is 16384 bytes. A note of 200 characters is about 200 bytes; to exceed the limit a client needs about 80 times a maximal note: oversized bodies are attacks or bugs, never real scans.

Tier 3, stretch.
1. Idempotency window: with keys that never expire and one 80-byte record per event (ASSUMPTION), 10 million events would hold about 800 MB in memory: the reason a production design needs a durable store with expiry.
2. Strict versus tolerant: a scanner fleet adds a `battery` field in firmware 2.0; with the strict reader every new-firmware event is `400 invalid_request` until the server is updated. Decide which side should absorb the change and write the rollout order (item 12).

### Expected learning

- You can state the cursor contract and walk a history without gaps or duplicates.
- You can state the idempotency contract and the order of checks.
- You can say what the in-memory design costs (item 1) and how a durable one would change it.

### Homework (45 to 60 minutes, outside the session)

1. Write the cursor encoder by hand for `h1:40` and check it equals `aDE6NDA`.
2. Read `CourierEventApiTest` names and group them under the twelve rows of your decision table.
3. Predict S04-03's interleaved walk: how many events does it read in total and in which page sizes? (46; 20, 20, 6 in the re-walk.)

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S04-03` then `bash scripts/run-scenario.sh S04-04`.
- Read `core` tests `CursorTest` and `TrackingServiceTest` for edge cases you did not think of.

## Day 3

Goal: see what a connection costs and what encryption adds, then see why reuse matters. Theme: TCP and TLS handshakes, HTTP/1.1 keep-alive, HTTP/2 multiplexing and h2c, ALPN, certificates, local TLS. Scenarios S04-07 and S04-08.

### Concepts (20 minutes)

1. Picture: a phone call. A new connection is dialling and waiting for "hello" every time; keep-alive is staying on the line for several questions; HTTP/2 is one line with several conversations interleaved (multiplexing) so a slow question does not block the others on that line. In HTTP/1.1 one connection carries one request at a time.
2. Read [04-CONCEPTS.md](04-CONCEPTS.md) on TCP handshakes, TLS, ALPN and HTTP/2. Say: TCP costs one round trip; TLS 1.3 adds one more, TLS 1.2 two more (protocol facts); ALPN is how client and server agree on `h2` or `http/1.1` during the TLS handshake; h2c is HTTP/2 without TLS, started by an upgrade or by prior knowledge.
3. Picture: the identity check. A certificate is an ID card. The client checks that the name matches (`localhost`), that someone it trusts signed it and that it has not expired. A self-signed certificate is a home-made ID: it is trusted only if you put it on your own list (the PEM file passed with `--cacert`). `-k` (skip verification) is "do not look at the ID": the encryption stays, the authentication is gone.
4. Read [adr/ADR-010-http2-and-connection-reuse-policy.md](adr/ADR-010-http2-and-connection-reuse-policy.md) and [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md). Say the server policy: keep-alive idle 5 s, at most 100 requests per connection, h2c on the same port 20401.
5. Say why `distinctRemotePorts` is a proxy, not a counter (17 section 8 item 8): a closed connection's port can be reused, and IPv6 or NAT blur the picture.

### Design (20 minutes)

Artefact: `notes/day3-connection-cost.md`.

1. Fill a table of the six client modes (`h1-new`, `h1-keepalive`, `h2c`, `tls-h1-new`, `tls-h1`, `tls-h2`) with: connections for 100 requests (predicted: about 100, 1, 1, about 100, 1, 1), handshakes (TCP, TLS), and what you would expect to be slowest and why (new connection with TLS; reasoning, not a number).
2. With an ASSUMED 40 ms round trip compute the set-up time before the first byte for TCP, TCP plus TLS 1.3 and TCP plus TLS 1.2 (40, 80, 120 ms) and the amortised cost per request over 100 requests on one connection (0.4, 0.8, 1.2 ms). Mark every cell ILLUSTRATIVE.
3. List what a correct TLS client checks and what each failure looks like in curl (exit 60 for an untrusted certificate, exit 35 or 56 when the server does not speak TLS).
4. Write why the lab certificate expires after 30 days and why that is a feature (item 6).

### Code (30 minutes)

Read (10 minutes): `tracking-mvc/config/TlsConnectorConfig.java` (second connector, TLS 1.3 and 1.2, `Http2Protocol`, PKCS12), `scripts/tls-setup.sh` (keytool with `-storepass:file`, SAN, 30 days), `lab-tools/ConnBenchCommand.java` (the six modes).

Run (20 minutes). Part A, reuse in the default runtime (S04-07 core):

```bash
# working directory: week-04; the application runs with lab endpoints
bash -c '. scripts/lib.sh
  for mode in h1-new h1-keepalive h2c; do
    curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset -o /dev/null
    run_lab connbench --mode "$mode" --base http://127.0.0.1:20401 --requests 50 | grep -E "^(mode|ok|errors|http_version_seen|p50_ms|p95_ms)="
    curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep "connections.distinctRemotePorts"
  done'
```

PREDICTED: every mode prints `ok=50`, `errors=0`; `connections.distinctRemotePorts` is about 60 for `h1-new` (50 measured requests plus the 10 warm-up requests the server also counts; less if the operating system reuses a source port), 1 for `h1-keepalive` and 1 for `h2c` (`http_version_seen` shows the HTTP/2 value, the exact text UNVERIFIED, C-04). Timings are REPORT ONLY: write them in your notebook, do not draw conclusions from a loopback run of 50 requests (item 9: JIT warm-up, a simple timed loop). Part B, TLS (needs a restart; S04-08 core):

```bash
bash scripts/tls-setup.sh
bash scripts/start.sh --lab --tls
curl -sS --cacert .run/tls/parcelpath-localhost.pem -o /dev/null -w 'with PEM: %{http_code} %{http_version}\n' https://localhost:20403/api/v1/parcels/PP-000001/tracking
curl -sS -o /dev/null https://localhost:20403/api/v1/parcels/PP-000001/tracking; echo "without PEM: exit=$?"
curl -sS -o /dev/null -w 'plain http to the TLS port: %{http_code}\n' http://127.0.0.1:20403/api/v1/parcels/PP-000001/tracking; echo "exit=$?"
```

PREDICTED: `tls-setup.sh` prints one fingerprint line and creates `.run/tls/keystore.p12`, `keystore.pass` (never printed) and the PEM; `start.sh` prints `tls=https://localhost:20403`; with the PEM `200 2` (or `200 1.1` on a curl build without HTTP/2); without the PEM `curl: (60) SSL certificate problem` and `exit=60`; plain HTTP to the TLS port gets no valid answer (`exit=52` or `56`, or a 400 from the TLS-aware connector: S04-08 only requires "not 200"). Then the TLS benchmark modes:

```bash
bash -c '. scripts/lib.sh
  for m in tls-h1-new tls-h1 tls-h2; do
    run_lab connbench --mode "$m" --base https://localhost:20403 --cacert .run/tls/parcelpath-localhost.pem --requests 50 | grep -E "^(mode|ok|errors|http_version_seen|p50_ms|p95_ms)="
  done'
bash scripts/stop.sh
```

PREDICTED: `ok=50` each; `tls-h1-new` is expected to be the slowest per request (a full handshake each time) and `tls-h1` and `tls-h2` close to cleartext keep-alive; on loopback the differences are small and noisy, so nothing is asserted. The prediction would be wrong if the handshake cost on this machine is negligible next to the work of the request. Verify on the Mac (C-05, C-06, C-07).

### Failure simulation (10 minutes)

Safe fault: an expired or mismatched certificate behaves like an untrusted one. You cannot wait 30 days, so reason it through: `curl` prints `certificate has expired` and exits 60 even with the right PEM; the fix is `bash scripts/tls-setup.sh --force` and a restart, which replaces keystore, password and PEM together. Optional, if your `openssl` supports the flag: `echo | openssl s_client -connect localhost:20403 -tls1_1 2>&1 | head -n 5` (start with `--tls` first) should fail the handshake because only TLS 1.3 and 1.2 are enabled (PREDICTED; the flag may not exist in the local `openssl`: then skip, as the scenario does).

### Communication and interview (10 minutes)

Answer aloud: the questions on keep-alive and connection pooling, on HTTP/2 multiplexing and on certificate verification (see [13-QUESTIONS.md](13-QUESTIONS.md)). Practise: "Reuse amortises the handshake; `-k` keeps the lock and removes the identity check."

### Questions to answer without notes

1. What does HTTP/2 multiplexing remove that HTTP/1.1 keep-alive does not? (Waiting for the previous request on the same connection to finish.)
2. Why does a client need the PEM for the lab certificate? (Self-signed: nobody it already trusts signed it.)
3. Why is the number of distinct client ports only a proxy? (Reuse after close, IPv6, NAT.)
4. What does ALPN decide? (`h2` or `http/1.1`, inside the TLS handshake.)

### Worked examples by difficulty tier (numbers ILLUSTRATIVE)

Tier 1, foundation.
1. Count connections: 100 requests, a new connection each: 100 TCP handshakes. One keep-alive connection: 1 (the server closes it after 100 requests, so the 101st opens a second: check C-14).
2. Read a curl exit code: 60 means the certificate was not trusted; 28 means timeout; 7 means connection refused.

Tier 2, applied.
1. Amortisation: set-up of 80 ms (ASSUMED TLS 1.3 at 40 ms round trip) over 20 requests is 4 ms each; over 200 requests 0.4 ms each.
2. Idle timeout: a client pauses 10 s between bursts; the server closes idle connections after 5 s, so every burst pays a new handshake. The fix is a client pool whose idle timeout is shorter than the server's, or a longer server timeout (more idle sockets held).

Tier 3, stretch.
1. Port exhaustion: a client opening 1,000 connections per second and closing them leaves sockets in TIME_WAIT; with an ASSUMED 60 s hold, 60,000 sockets accumulate against an ephemeral range of about 16,000 to 28,000 ports (ASSUMPTION, depends on the OS): `h1-new` at scale fails with connection errors, which is the diagnostic hypothesis of S04-07.
2. Proxy idle timeouts: a load balancer with a 60 s idle timeout in front of a service with a 75 s keep-alive is the safe order (the balancer closes first, the service never closes a connection the balancer still reuses); the reverse (service 30 s, balancer 60 s) lets the service close a connection the balancer thinks is open and the next request on it is reset. Rule: the server's idle timeout must be longer than the proxy's, and clients must retry idempotent requests once on a reset.

### Expected learning

- You can compare the six client modes by connections and handshakes and say which numbers are protocol facts and which are ASSUMPTIONS.
- You can verify a TLS server correctly and explain exit 60.
- You can say why the benchmark numbers are indicative only (item 9).

### Homework (45 to 60 minutes, outside the session)

1. Fill the blank results table for `connbench` in [11-PERFORMANCE.md](11-PERFORMANCE.md) with your own numbers or write "not run".
2. Read [12-SECURITY.md](12-SECURITY.md) on TLS and list the three things this lab does not demonstrate (gRPC over TLS, mutual TLS, rotation: items 5 and 6).
3. Read the properties of [07-CONFIGURATION.md](07-CONFIGURATION.md) for keep-alive and write down which one you would change first for a client that bursts every 10 seconds.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S04-07` (needs the default runtime with `--lab`), then `bash scripts/run-scenario.sh S04-08` (restarts the runtime with TLS and restores the default).
- Compare `h1-new` and `tls-h1-new` over 200 requests three times each and record the spread, not only one number.

## Day 4

Goal: make a slow dependency harmless, and see what a cancelled call really does. Theme: timeouts, the budget idea, 504 versus 502, cancellation, the unbounded baseline, Little's law for threads. Scenarios S04-05 and S04-06.

### Concepts (20 minutes)

1. Picture: ordering a pizza. You say "I can wait 30 minutes". The shop takes 5 minutes to make it, so only 25 are left for delivery; the driver must not promise 30 again. A deadline is a budget that shrinks at every hop. Here: the caller gives `X-Deadline-Ms: 500`; the service keeps 50 ms back to write its own answer and gives the courier `max(1, 500 - 50) = 450` ms.
2. Picture: hanging up. A timeout without cancellation is like saying "forget it" but leaving the receiver off the hook: the other side keeps working and holding the line. Cancellation closes the call so the downstream stops too. On MVC REST a client that leaves is NOT noticed (item 7); gRPC and WebFlux do notice.
3. Read [adr/ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md) and [adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md](adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md). Say: refused or reset or non-2xx or malformed courier answers are 502 `courier_unavailable`; a timeout is 504 `deadline_exceeded`; the connect timeout is 200 ms; there are no retries on purpose.
4. Say Little's law for a thread pool: threads in use = arrival rate x time per request. With 200 threads and 3 s per ETA call the service tops out near 67 ETA requests per second (ILLUSTRATIVE); once every thread waits, even the cheap tracking calls queue behind them. That is how one slow dependency becomes an outage: the unbounded client turns it into thread, connection and memory exhaustion.
5. Say why the budget starts when the handler starts, not when the connection arrives (requests waiting for a Tomcat thread do not consume it), and what that hides (queueing time is invisible to the budget).

### Design (20 minutes)

Artefact: `notes/day4-budget-table.md`.

1. Fill a table of budgets: header 1, 50, 51, 500, 1000, 5000, 5001, 0, `abc` with the result (1 gives a courier timeout of 1 ms and almost certainly a 504; 50 gives 1 ms; 51 gives 1 ms... careful: `max(1, 51 - 50) = 1`; 500 gives 450; 1000 gives 950; 5000 gives 4950; 5001, 0 and `abc` give `400 invalid_deadline`). Note the extra 25 ms the handler thread waits beyond the courier timeout (`CourierClient.awaitEta`).
2. Draw the timeline of S04-05 part A: t = 0 request arrives, t = 0 courier call starts with a 450 ms timeout, t about 450 ms the HTTP client times out, t about 450 to 550 ms the 504 is written (PREDICTED); the courier is still sleeping until 3000 ms, then writes into a closed connection if the exchange was closed (C-09).
3. Write the order of timeouts you would require in production: caller above gateway above service budget above dependency timeout, and why a gateway timeout below the service budget leaves orphaned work.
4. Decide what the ETA screen shows when the answer is 504 or 502 (product decision): "ETA unavailable" with the tracking data still shown.

### Code (30 minutes)

Read (10 minutes): `core/deadline/DeadlineBudget.java`, `tracking-mvc/api/EtaController.java`, `tracking-mvc/courier/CourierClient.java` (`etaAsync`, `awaitEta`, the cancel propagation), the `eta` method of `ParcelTrackingGrpcService` (the context listener), `StartupChecks` (the unbounded option is refused without lab mode).

Run (20 minutes). Part A, bounded (S04-05 core):

```bash
# working directory: week-04
bash scripts/start.sh --lab --courier-delay-ms 3000
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}s\n' "$BASE/api/v1/parcels/PP-000050/eta"
curl -sS -w '\n%{http_code} %{time_total}s\n' "$BASE/api/v1/parcels/PP-000050/tracking" | tail -n 1
flat | grep -E '^courier\.'
```

PREDICTED: the ETA answers `504` with `{"status":504,"error":"deadline_exceeded","message":"..."}` after about 0.45 to 0.55 s (the first call after a start may be slower: JIT, first connection); tracking answers `200` in a few milliseconds; `courier.calls=1`, `courier.timeouts=1`. Part B, the flawed baseline (lab only; this is the experiment, never a configuration):

```bash
bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000
curl -sS -H 'X-Deadline-Ms: 500' -w '\n%{http_code} %{time_total}s\n' "$BASE/api/v1/parcels/PP-000050/eta"
curl -sS "$BASE/lab/config"; echo
bash scripts/start.sh --lab
```

PREDICTED: the same request now answers `200` with `{"parcelId":"PP-000050","courierId":"CR-01","etaMinutes":35,"source":"courier"}` after about 3.0 s: the deadline header is ignored; `/lab/config` shows the unbounded flag as true (so a lab run is never mistaken for a safe one); the last command restores the default. Part C, deadlines and cancellation over gRPC and the REST defect (S04-06 core):

```bash
bash scripts/courier.sh delay 3000
stats_zero; bash scripts/courier.sh reset
grpc --method GetEta --parcel PP-000050 --deadline-ms 300
grpc --method GetEta --parcel PP-000050 --cancel-after-ms 200
sleep 4
courier_stats; flat | grep -E '^(courier\.|grpc\.)'
```

PREDICTED: the first call prints `grpc_status=DEADLINE_EXCEEDED` after about 300 ms; the second `grpc_status=CANCELLED` after about 200 ms; after the courier's 3 s the simulator shows `"aborted":2` or at least 1 (it writes into a connection that was closed); the lab stats show `courier.cancelled=1` (the explicit cancel) and `courier.timeouts` at least 1 (the deadline call ends as a courier TIMEOUT about 50 ms before the gRPC deadline, item 35: never expect `cancelled` after a deadline). The `sleep 4` is a manual fixed offset acceptable for a hand drill (the scenario polls instead). Now the MVC REST client abort:

```bash
courier_stats | head -c 0; bash scripts/courier.sh reset; stats_zero
bash -c '. scripts/lib.sh; run_lab abort --base "http://127.0.0.1:20401" --requests 3 --abort-after-ms 300 --deadline-ms 5000'
sleep 4
courier_stats; flat | grep -E '^courier\.'
bash scripts/courier.sh delay 0
```

PREDICTED (item 7, OPEN): `requests=3` and `aborted=3` are the CLIENT side (sockets closed after 300 ms); the simulator still shows `"aborted":0` and `"completed":3` because the MVC handlers kept waiting and the courier's answers were written successfully, and `courier.cancelled=0`: the client's departure was not propagated. The deadline is 5000 ms on purpose: with the default 1000 ms the handler would time out and close the courier exchange itself. If `aborted` is above 0 here, the defect is fixed and scenario S04-06 and the item need updating.

### Failure simulation (10 minutes)

Safe fault: send an out-of-range budget and a refused connection.

```bash
curl -sS -H 'X-Deadline-Ms: 0' -w '\n%{http_code}\n' "$BASE/api/v1/parcels/PP-000050/eta"
curl -sS -H 'X-Deadline-Ms: 5001' -w '\n%{http_code}\n' "$BASE/api/v1/parcels/PP-000050/eta"
curl -sS -w '\n%{http_code}\n' "$BASE/api/v1/parcels/PP-000100/eta"
bash scripts/courier.sh stop
curl -sS -w '\n%{http_code} %{time_total}s\n' "$BASE/api/v1/parcels/PP-000050/eta"
bash scripts/courier.sh start
```

PREDICTED: `400 invalid_deadline` twice; `409 already_delivered` for PP-000100 before any courier call; with the simulator stopped the connection is refused at once, so `502 courier_unavailable` in a few milliseconds (a 504 here would mean the connect hung: the 200 ms connect timeout then decides); after `courier.sh start` the next call works again without restarting the application (S04-12 asserts this).

### Communication and interview (10 minutes)

Answer aloud: the questions on timeouts and deadline propagation, on retries and retry storms, and on cancellation (see [13-QUESTIONS.md](13-QUESTIONS.md)). Practise: "A timeout without cancellation leaks work; a deadline is a budget that shrinks at every hop; retries belong inside the budget."

### Questions to answer without notes

1. Why does the courier get 450 ms for a 500 ms budget? (A 50 ms reserve to write the answer.)
2. Why 502 for a refused connection and 504 for a timeout? (Broken versus slow; clients retry them differently.)
3. Why did `courier.cancelled` stay 0 after a gRPC deadline? (The courier call ended as a timeout first; only an explicit cancel is counted as cancelled.)
4. Why is item 7 acceptable in a lab and not in production? (The budget bounds the waste here; under load the waste is an outage.)

### Worked examples by difficulty tier (numbers ILLUSTRATIVE)

Tier 1, foundation.
1. Budget subtraction: caller budget 800 ms, reserve 50 ms: the courier timeout is 750 ms. A budget of 40 ms gives `max(1, -10) = 1` ms.
2. Pick the status: a courier that answers 500 gives `502 courier_unavailable`; a courier that takes 5 s against a 1 s budget gives `504 deadline_exceeded`.

Tier 2, applied.
1. Threads: 200 Tomcat threads, courier 3 s: at most 200 / 3 = 67 ETA requests per second; a client sending 100 per second grows a backlog of about 33 per second without a budget; with a 1 s budget each thread is released after about 1 s, so 200 per second can be answered (as 504s).
2. Waves: 20 threads, 500 ms courier, 60 simultaneous requests: three waves, about 1.5 s for the last one (Day 5 compares the runtimes).

Tier 3, stretch.
1. Retry multiplication: a client retries 3 times and a gateway also retries 3 times; a failing courier sees up to 9 calls for one user action. Write the retry budget rule: retry only idempotent calls, only inside the remaining budget, at one layer, with jitter.
2. Orphaned work: gateway timeout 1 s in front of a service budget of 5 s; the caller gets 504 at 1 s while the service keeps the thread and the courier call for up to 4.95 s more. State the ordering rule that prevents it and name the check in this repository that shows the effect on a small scale (S04-06 baseline).

### Expected learning

- You can compute a courier timeout from a budget and explain every number in the 504 timeline.
- You can state the difference between a timeout and a cancellation and name which runtime does which.
- You can explain how an unbounded client turns a slow dependency into an outage (Little's law).

### Homework (45 to 60 minutes, outside the session)

1. Read [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) on the slow courier incident and write its first three diagnostic commands from memory.
2. Compute the thread ceiling for 50, 200 and 500 threads at courier latencies of 0.2, 1 and 3 s (ILLUSTRATIVE; nine cells).
3. Predict S04-06 for the reactive runtime after you read `ReactiveCancellationTest`; verify with C-12 on Day 5.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S04-05` (two restarts), then `bash scripts/start.sh --lab` and `bash scripts/run-scenario.sh S04-06`.
- Repeat the 500 ms budget request five times and write down the spread (check C-20); never turn a REPORT ONLY number into an assertion.

## Day 5

Goal: put numbers next to the claims "gRPC is faster" and "virtual threads solve waiting", then see that the honest answer is "it depends, and measure". Theme: serialization cost JSON versus Protobuf, microbenchmark caveats, platform threads versus virtual threads versus WebFlux, Little's law, bulkheads. Scenarios S04-09 and S04-10.

### Concepts (20 minutes)

1. Picture: shorthand. JSON writes every field name in full on every record ("seq", "status", "location"); Protobuf replaces the names by small numbers agreed in the schema and writes numbers in a compact form. Smaller and quicker to encode mostly because of the schema and the binary form; the gain depends on the workload (a response of a few hundred bytes behind a keep-alive connection gains little) and must be measured.
2. Read [adr/ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md) again with the proto file open. Say the evolution rules (never reuse or renumber a field, add new numbers only, `reserved` for removals, unknown fields are kept).
3. Picture: the restaurant. Platform threads are waiters, one per table, and you have 20 of them: with a kitchen that needs half a second, 20 tables are served per half second. Virtual threads are very many cheap waiters who all stand waiting for the kitchen. WebFlux is one waiter who takes an order, goes away and comes back when the dish is ready. None of them makes the kitchen (the courier) faster: it still cooks 60 dishes.
4. Read [adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md). Say when WebFlux does not help (a blocking call inside a handler starves the few event-loop threads) and when virtual threads do not help (pinning, CPU-bound work, a bounded downstream connection pool).
5. Say why microbenchmarks mislead (item 9): JIT warm-up, garbage collection, clock resolution, loopback with no real network, one machine running client and server. The assertions of S04-09 and S04-10 are therefore only about bytes, counts and thread kinds.

### Design (20 minutes)

Artefact: `notes/day5-prediction-sheet.md`.

1. Write your PREDICTIONS before running anything: bytes of 20 history events as JSON versus Protobuf (direction: Protobuf smaller; hand-count of one event: about 114 versus about 53 bytes ESTIMATE), gzip sizes (gap narrows), and the order of latency for REST keep-alive, gRPC reused channel, gRPC new channel per call (direction: new channel slowest; reasoning: connection and HTTP/2 set-up per call). Write when each prediction would be wrong.
2. Predict S04-10: platform with 20 threads needs ceil(60 / 20) = 3 waves of 500 ms (about 1.5 s plus overhead), virtual and reactive about one wait (0.6 to 1 s); `maxInFlight` about 20, 60, 60. State what none of them changes: the courier receives 60 calls in every run.
3. Draw the three request flows as boxes: thread per request blocks on the courier future; virtual thread blocks cheaply; reactive handler returns a `Mono` and the event loop continues.
4. Write the bulkhead rule you would add to protect the courier: a semaphore of N concurrent calls, with the excess answered at once as 503 or 504 (not implemented here).

### Code (30 minutes)

Read (10 minutes): `lab-tools/SerBenchCommand.java` (what is measured and the gzip lengths), `GrpcBenchCommand.java`, `SlowLoadCommand.java` (the status classification), `tracking-mvc/config/GrpcServerLifecycle.java` (the executor choice per mode), `tracking-reactive/courier/CourierWebClient.java` (the dedicated pool).

Run (20 minutes). Part A, payload and protocol (S04-09 core; the default runtime must run):

```bash
# working directory: week-04
bash scripts/start.sh --lab
bash -c '. scripts/lib.sh
  run_lab serbench --events 20
  run_lab grpcbench --target 127.0.0.1:20402 --mode reuse --requests 100 | grep -E "^(mode|ok|errors|p50_ms|p95_ms|throughput_per_s)="
  run_lab grpcbench --target 127.0.0.1:20402 --mode new-channel --requests 100 | grep -E "^(mode|ok|errors|p50_ms|p95_ms|throughput_per_s)="
  run_lab connbench --mode h1-keepalive --base http://127.0.0.1:20401 --requests 100 | grep -E "^(mode|ok|errors|p50_ms|p95_ms|throughput_per_s)="'
```

PREDICTED: `serbench` prints `events=20`, `json_bytes` clearly larger than `protobuf_bytes` (direction asserted by S04-09, the sizes themselves are measurements to record), `json_gzip_bytes` and `protobuf_gzip_bytes` closer to each other, `json_ns_per_op` and `protobuf_ns_per_op` with the `note=` microbenchmark caveat; the three load runs print `ok=100`, `errors=0`; the order of `p95_ms` is PREDICTED as new-channel slowest, the other two close, and the prediction is wrong if connection set-up on loopback is cheaper than the work in a call. Record the numbers as measurements of one run, not conclusions. Part B, the thread models (S04-10 core; one runtime at a time):

```bash
bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500
bash -c '. scripts/lib.sh; lab_stats_reset; run_lab slowload --base http://127.0.0.1:20401 --requests 60 --concurrency 60 --deadline-ms 2000 | grep -E "^(requests|ok_200|deadline_504|errors|p50_ms|p95_ms|max_ms|elapsed_ms)="'
flat | grep -E '^(runtime\.(mode|tomcatMaxThreads)|requests\.maxInFlight|threads\.)'
bash scripts/start.sh --lab --runtime mvc-virtual --tomcat-threads 20 --courier-delay-ms 500
bash -c '. scripts/lib.sh; lab_stats_reset; run_lab slowload --base http://127.0.0.1:20401 --requests 60 --concurrency 60 --deadline-ms 2000 | grep -E "^(requests|ok_200|errors|elapsed_ms)="'
flat | grep -E '^(runtime\.(mode|virtualThreads)|requests\.maxInFlight|threads\.)'
bash scripts/start.sh --lab --runtime reactive --courier-delay-ms 500
RB=http://127.0.0.1:20404
curl -sS -X POST "$RB/lab/stats/reset" -o /dev/null
bash -c '. scripts/lib.sh; run_lab slowload --base http://127.0.0.1:20404 --requests 60 --concurrency 60 --deadline-ms 2000 | grep -E "^(requests|ok_200|errors|elapsed_ms)="'
curl -sS "$RB/lab/stats?format=flat" | grep -E '^(runtime\.mode|requests\.maxInFlight|threads\.)'
bash scripts/start.sh --lab
```

PREDICTED: in every runtime `ok_200=60`, `errors=0` (the 2000 ms budget starts when a handler starts, so queueing for a Tomcat thread does not spend it); platform: `runtime.tomcatMaxThreads=20`, `requests.maxInFlight` about 20, `threads.distinctHandlerThreads` up to 20, `elapsed_ms` about 1500 to 2000; virtual: `runtime.virtualThreads=true`, `maxInFlight` about 60, `threads.virtualHandlerThreads` at least 1, `elapsed_ms` about 600 to 1000; reactive: `maxInFlight` about 60, `threads.distinctHandlerThreads` a handful of `reactor-http` names (at most max(4, CPU cores): item 32), `elapsed_ms` about 600 to 1000. These durations are PREDICTED shapes from the waves model and are REPORT ONLY; the predictions would be wrong if a blocking call sits inside the reactive handler or if the machine is busy. The last command restores the default.

### Failure simulation (10 minutes)

Safe fault: shrink the platform pool to 2 threads and watch the waves grow, then reason about what would break first at scale.

```bash
bash scripts/start.sh --lab --tomcat-threads 2 --courier-delay-ms 500
bash -c '. scripts/lib.sh; run_lab slowload --base http://127.0.0.1:20401 --requests 10 --concurrency 10 --deadline-ms 2000 | grep -E "^(ok_200|deadline_504|errors|elapsed_ms)="'
curl -sS -w '\n%{http_code} %{time_total}s\n' "$BASE/api/v1/parcels/PP-000001/tracking" | tail -n 1
bash scripts/start.sh --lab
```

PREDICTED: with 2 threads and 500 ms waits the ten requests need five waves, `elapsed_ms` about 2500; because the budget starts when a handler starts, the late requests still succeed (`ok_200=10`) although the client waited 2.5 s: queueing time is invisible to the budget, which is the lesson of concept 5 on Day 4. A tracking call issued while the pool is saturated would queue behind the ETA calls: run it from a second terminal during the load to see it (PREDICTED slow, not measured).

### Communication and interview (10 minutes)

Answer aloud: the questions on REST versus gRPC with the honest caveats, on platform versus virtual versus reactive threads, and on how you would benchmark fairly (see [13-QUESTIONS.md](13-QUESTIONS.md)). Practise: "Smaller and cheaper to encode by schema and binary form, but measure with your payloads; threads cost waiting, not the dependency."

### Questions to answer without notes

1. Why is a protobuf message smaller than the same JSON? (Field numbers instead of names, no quotes or separators, varints; the string values are the same.)
2. Why does gzip narrow the gap? (Repeated field names compress well.)
3. Why does the courier still see 60 calls with virtual threads? (They remove the thread pool bottleneck, not the dependency.)
4. When is the prediction "WebFlux is faster" wrong? (Blocking calls in handlers, CPU-bound work, many cores with little waiting.)

### Worked examples by difficulty tier (numbers ILLUSTRATIVE)

Tier 1, foundation.
1. Wave count: 60 requests, 20 threads: 3 waves; 10 requests, 2 threads: 5 waves.
2. Size reading: if `json_bytes` is 2,300 and `protobuf_bytes` 1,050 (invented), protobuf is about 46 percent of the JSON size.

Tier 2, applied.
1. Thread ceiling: 20 threads and 500 ms give 40 requests per second; 200 threads give 400 per second; for 150 requests per second at 500 ms you need at least 75 concurrent waits.
2. Fair comparison checklist: same machine, same fixture (reset first), same courier delay, a warm-up run discarded, three repetitions, report the spread; write what you would also record (JDK, CPU count, background load).

Tier 3, stretch.
1. Memory: 60,000 blocked requests would need 60,000 platform threads (about 60 GB of reserved stack at an ASSUMED 1 MB each) against 60,000 virtual threads on the heap; the downstream still limits throughput, so the real fix is a bulkhead and admission control (Week 15 of the roadmap treats the full model: [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)).
2. Pinning: a virtual thread that blocks inside a `synchronized` block can pin its carrier thread (JDK 21 behaviour; verify), so a handler that calls a blocking client inside a lock loses the benefit. State what you would grep for in this code base (none is expected, UNVERIFIED).

### Expected learning

- You can state the robust and the workload-dependent parts of "gRPC is smaller and faster".
- You can predict the shape of the thread-model comparison from Little's law and say what would falsify it.
- You can name what none of the three models changes: the dependency's capacity.

### Homework (45 to 60 minutes, outside the session)

1. Fill the blank tables of [11-PERFORMANCE.md](11-PERFORMANCE.md) for serialization and thread models with your own numbers, or write "not run".
2. Read [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) and recompute its thread and connection budget for your own machine's core count.
3. Compare the MVC and reactive error texts you predicted on Day 1 (item 18) by sending the same bad request to ports 20401 and 20404 while the reactive runtime runs.

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S04-09` (default runtime running), then `bash scripts/run-scenario.sh S04-10` (three restarts).
- Run check C-08 and C-13 to see whether the virtual-thread switch and the port proxy behave as read.

## Day 6

Goal: change an API without breaking anyone, survive a dependency outage, and defend the week. Theme: tolerant readers, consumer-driven contracts, proto compatibility, additive evolution, outage and recovery, health versus degradation, the honest gaps. Scenarios S04-11 and S04-12.

### Concepts (20 minutes)

1. Picture: a restaurant menu. Adding a new dish never upsets a customer who orders the old ones; renaming "soup" to "broth" without telling anyone does. Additive changes keep old clients working; renames, removals and type changes do not. A tolerant reader ignores what it does not know.
2. Read [adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md) and `contracts/README.md`. Say the contract format (a list of fields and types the consumer reads, dotted keys, `items[]`, `nullable-string`) and why the v1.1 fields are not in it.
3. Say the proto rules and the unknown-field behaviour: an old reader keeps fields 8 and 9 as unknown fields and survives a re-serialisation; an unknown enum number parses as UNRECOGNIZED without an exception (`ProtoCompatibilityTest`, 8 tests).
4. Picture: a power cut in one room. A dependency outage should switch off one room (the ETA), not the whole house (tracking, history). Fail fast with a clear 502, keep unrelated endpoints independent, recover without a restart. State is in memory, so an application restart loses courier events (item 1).
5. Read the honest gaps of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) and [17-VERIFICATION.md](17-VERIFICATION.md) section 8: 35 items, 12 FIXED (24-35) and 23 OPEN (1-23). Say which three you would fix first and why.

### Design (20 minutes)

Artefact: `notes/day6-defence-sheet.md`.

1. Classify ten changes as additive or breaking: add `carrierName` to tracking (additive); rename `status` to `state` (breaking); change `eventCount` from integer to string (breaking); add a new enum value `RETURNED` (risky: tolerant consumers cope, strict ones fail; announce first); tighten `limit` max from 100 to 50 (breaking for clients that ask 100); change timestamp format (breaking); add an optional request header (additive); add a required request property (breaking, and with the strict reader every old client breaks); reuse proto field number 5 (breaking); add proto field 10 (additive).
2. Write the sunset process for a breaking change: announce, add `/api/v2` next to `/api/v1`, run both, watch usage, remove v1 after a date.
3. Build a table of the outage behaviours: courier down, courier slow, application restart, courier restart; expected status, what still works, what is lost.
4. Choose one ADR and prepare a five-minute defence with a measurable reversal trigger ([15-LEADERSHIP.md](15-LEADERSHIP.md) section on ADR defence).

### Code (30 minutes)

Read (10 minutes): `core/contract/ContractChecker.java` (type names, dotted keys, failure texts), `contracts/consumer-v1-tracking.json` and `consumer-v1-history.json`, `lab-tools/ContractCommand.java` (the `--mutate` option renames only the top-level `status`), `backend/grpc-contract/.../ProtoCompatibilityTest.java` (names only).

Run (20 minutes). Part A, contracts on both runtimes (S04-11 core):

```bash
# working directory: week-04; the default runtime runs with lab endpoints
bash -c '. scripts/lib.sh
  run_lab contract --base http://127.0.0.1:20401 --contracts contracts
  run_lab contract --base http://127.0.0.1:20401 --contracts contracts --mutate'
bash scripts/start.sh --lab --runtime reactive
bash -c '. scripts/lib.sh
  run_lab contract --base http://127.0.0.1:20404 --contracts contracts
  run_lab contract --base http://127.0.0.1:20404 --contracts contracts --mutate'
bash scripts/start.sh --lab
```

PREDICTED: on both runtimes the first command prints `checks` of at least 1, `failures=0`, `contract_ok=true` although the responses carry extra properties (`courierId`, `estimatedDelivery`, `weightGrams`): that is the tolerant reader; the `--mutate` run prints the same lines plus `mutation_detected=true` (the tool renames the top-level `status` to `state` in memory and requires the checker to report at least one failure; the failure texts of that mutated check are NOT printed and are NOT counted in `failures`, so `failures=0` and `contract_ok=true` remain; the checker can fail, so a green result means something). A difference between the runtimes would be a parity defect (a real failure shows as `failure=` lines; property order is not part of the contract, null handling is).

```bash
bash scripts/test.sh --module core
```

PREDICTED (optional, runs Maven): `tests_run=` a number that includes the 95 core tests and the upstream modules Maven builds with `-am` (core has none upstream), `failures=0 errors=0`, `maven_exit_status=0`; `ContractCheckerTest` (14 tests) proves removed field, renamed field, wrong type and missing `nextCursor` are detected. Part B, outage and recovery (S04-12 core):

```bash
reset_lab
bash scripts/courier.sh stop
curl -sS -w '\n%{http_code} %{time_total}s\n' "$BASE/api/v1/parcels/PP-000050/eta"
curl -sS -o /dev/null -w 'tracking: %{http_code}\n' "$BASE/api/v1/parcels/PP-000050/tracking"
curl -sS -o /dev/null -w 'history: %{http_code}\n' "$BASE/api/v1/parcels/PP-000050/history"
flat | grep -E '^courier\.'
bash scripts/courier.sh start
curl -sS -w '\n%{http_code}\n' "$BASE/api/v1/parcels/PP-000050/eta"
```

PREDICTED: with the simulator stopped the ETA answers `502 courier_unavailable` in a few milliseconds (connection refused), tracking and history answer `200`, `courier.unavailable` is at least 1; after `courier.sh start` the next ETA is `200` with `"etaMinutes":35` and no application restart. Part C, what a restart loses:

```bash
courier_post PP-000030 "{\"eventId\":\"day6-$(date +%s)-a\",\"status\":\"IN_TRANSIT\",\"location\":\"Aster Hub\"}"
curl -sS "$BASE/api/v1/parcels/PP-000030/tracking" | grep -o '"eventCount":[0-9]*'
bash scripts/start.sh --lab
curl -sS "$BASE/api/v1/parcels/PP-000030/tracking" | grep -o '"status":"[A-Z_]*","origin"\|"eventCount":[0-9]*'
```

PREDICTED: the event is accepted (`201`), `"eventCount":2`; after the restart PP-000030 is CREATED again with `"eventCount":1`: the courier event is gone (item 1, shown on purpose).

### Failure simulation (10 minutes)

Safe fault, on paper plus one command: make a breaking change in your head and let the contract tool catch it. Suppose `TrackingView` renamed `eventCount` to `count`. Write which consumer contract keys fail (`eventCount`), how many failures `ContractChecker` reports (one per broken key), and which scenario and unit test would turn red (S04-11 and `ContractSuiteTest`). Then run `run_lab contract --base "$BASE" --contracts contracts --mutate` once more and read `mutation_detected=true`; the tool does not print the mutated check's failure texts, so read the text format in `ContractChecker.java` instead (for a missing field it has the shape `[partner-v1-tracking] status: missing field (expected string)`, PREDICTED from the code): it is the template of the message your producer team would see before release. Finally, state the protection that does NOT exist: the request side (item 12) and any consumer not in `contracts/` (nobody tests for them).

### Communication and interview (10 minutes)

Answer aloud: the questions on API evolution and versioning, on resilience to a failing dependency, and the senior defence questions (see [13-QUESTIONS.md](13-QUESTIONS.md)). Practise a five-minute defence of one ADR with the structure of [15-LEADERSHIP.md](15-LEADERSHIP.md), and the answer to "you have not run any of this" from [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

### Questions to answer without notes

1. Which change types are safe for old clients? (Adding optional response fields, new endpoints, new proto field numbers.)
2. Why is renumbering a proto field breaking when the name stays? (The wire format carries numbers, not names.)
3. Why does the ETA fail alone when the courier is down? (Separate dependency, fail fast, tracking and history never call the courier.)
4. What is lost at a restart and what would prevent it? (Courier events; a durable store with a unique key on `eventId`.)

### Worked examples by difficulty tier (numbers ILLUSTRATIVE)

Tier 1, foundation.
1. Classify: adding `carrierName` to the tracking response is additive; removing `origin` is breaking (a v1 consumer reads it).
2. Read a contract: `"nextCursor":"nullable-string"` means the property must be present and be a string or `null`; an absent property fails.

Tier 2, applied.
1. Count failures: a response that lost `lastEvent` entirely breaks 5 keys of the tracking contract (`lastEvent` and its four dotted keys), but `ContractChecker` reports ONE failure for it (`lastEvent: missing field (expected object)`: a removed object is reported once, by its own declared key, not once per dotted key); a response with only `status` renamed gives 1 failure.
2. Outage matrix: courier stopped for 2 minutes; at 20 ETA calls per second about 2,400 calls end as 502 within a few milliseconds each (ILLUSTRATIVE), tracking is unaffected; with a circuit breaker (not implemented) the courier would not even be called.

Tier 3, stretch.
1. Compatibility window: three partners, one slow to migrate; the producer keeps v1 for 6 months (ASSUMPTION), measures per-partner usage and removes v1 only when it is zero or the sunset date has passed; write the message you send at T-90, T-30 and T-7 days.
2. Strict reader policy: decide between rejecting unknown request properties (typo detection, non-additive request evolution) and ignoring-and-logging them; write the measurable trigger that makes you switch (item 12): for example more than two request-side field additions per quarter.

### Expected learning

- You can classify any change as additive or breaking and prove it with the contract tool.
- You can describe the outage behaviour of the ETA and the cost of the in-memory state.
- You can defend one ADR and name the honest gaps by item number and status.

### Homework (45 to 60 minutes, outside the session)

1. Write a `consumer-v2-tracking.json` for a new consumer that needs `courierId` and `estimatedDelivery` (on paper; do not edit the repository) and say why it is a new file.
2. Read [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) and list the triggers that would make you add a database.
3. Write the three questions you would ask before putting a service like this behind a gateway or a service mesh ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)).

### Optional extended exercises (not in the 90 minutes)

- `bash scripts/run-scenario.sh S04-11` and `bash scripts/run-scenario.sh S04-12`; `bash scenarios/S04-11.sh --with-tests` runs the optional unit step (item 20: `run-scenario.sh` cannot pass the flag).
- `bash scripts/test.sh` for all 330 tests (predicted green, never run).

## Revision day (optional)

A full review session without new material. Allow 2 to 3 hours; none of it is part of the six 90-minute sessions.

1. Re-run the safety properties end to end with the scripts (each restarts the application as needed):

```bash
# working directory: week-04
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh all
```

PREDICTED: a table of PASS, FAIL and SKIPPED and a final line `passed=12 failed=0 skipped=0 total=12` (no scenario uses the SKIPPED convention: item 21). A FAIL is information, not a mistake of yours: read the result file under `.run/results/` and the scenario header's diagnostic hypotheses. `all` can take 15 to 30 minutes on a first run (ESTIMATE); it starts the default runtime before each scenario and stops everything at the end.

2. Run the whole test suite once: `bash scripts/test.sh` (330 executions predicted; the line `tests_run=330 failures=0 errors=0 skipped=0`).
3. Re-answer all questions of [13-QUESTIONS.md](13-QUESTIONS.md) aloud with a timer: 2 minutes for debugging, 3 for design, 5 for coding on paper, 2 for scenario questions.
4. Walk the review exercises of [15-LEADERSHIP.md](15-LEADERSHIP.md) and find, without reading the answers, the defect in each fragment.
5. Pick six items from the honest-gaps table of [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) and explain them to someone who has not seen the project.
6. Fill the blank measurement tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) with your own numbers, or write "not run".
7. Cleanup (DESTRUCTIVE, optional, only when you are finished): `bash scripts/stop.sh`, then `bash scripts/reset.sh --yes` deletes `.run/` (the courier token, the TLS keystore and password, logs and results go with it); sources and `target/` stay.

## Mastery rubric

Score yourself honestly after each day and again after the revision day: 0 (cannot), 1 (with notes), 2 (without notes and with an example), 3 (can teach it and name the failure mode and the cost). A day is mastered only when every row is 2 or more and the evidence column is something you produced, not something you read. Evidence is your own notes or your own observed command output, never the predictions in this file.

| Skill | Day | Evidence you must hold | 0-3 |
|---|---|---|---|
| Trace a request through DNS, TCP, HTTP and the layers of the code | 1 | `day1-request-trace.md` compared with the files | |
| Explain REST versus gRPC (naming, encoding, deadlines, status) and the same-result rule | 1 | Your spoken answer and the parity output (or "not run") | |
| Pick the right status and code for hostile input, and say which text to ignore | 1 | Your table of the 21 codes with client reactions | |
| Write and walk a keyset cursor and explain its costs | 2 | Your three pages, your cursor encoding by hand | |
| State the idempotency contract and the order of checks for courier events | 2 | `day2-event-rules.md` and your own `courier_post` outputs (or "not run") | |
| Explain keep-alive, HTTP/2 multiplexing, h2c and ALPN with the cost arithmetic | 3 | `day3-connection-cost.md`, every cell labelled ILLUSTRATIVE | |
| Verify a TLS server correctly and explain exit 60 | 3 | Your curl results and the explanation of `-k` | |
| Compute a courier timeout from a budget and explain the 504 timeline | 4 | `day4-budget-table.md` with your corrections | |
| Tell a timeout from a cancellation and name which runtime does which | 4 | Your S04-06 hand results and the item 7 explanation | |
| Explain how an unbounded client turns a slow dependency into an outage | 4 | Your Little's law table, nine cells | |
| State what JSON versus Protobuf measurements can and cannot show | 5 | Your recorded `serbench` output and its caveats | |
| Predict and explain the platform, virtual and reactive shapes under a slow courier | 5 | `day5-prediction-sheet.md` next to your own `slowload` output (or "not run") | |
| Say what no thread model changes (the dependency) and name a bulkhead | 5 | Your bulkhead rule on paper | |
| Classify changes as additive or breaking and prove one with the contract tool | 6 | `day6-defence-sheet.md` and your `--mutate` output | |
| Describe outage behaviour of ETA and the cost of in-memory state | 6 | Your outage table and the restart observation | |
| Defend one ADR in five minutes with a measurable reversal trigger | 6 | A timed spoken defence | |
| State the honest gaps: 35 items, 12 FIXED and 23 OPEN, and what each status means | 6 | Six rows of the gaps table explained | |
| Run an incident-style diagnosis from `lab/stats` and `courier.sh stats` | 4 to 6 | Your notes from the failure simulations | |
| Use Little's law for threads, pools and waves | 4 and 5 | Your homework tables, every cell labelled ILLUSTRATIVE | |
| Explain why measurements here are indicative only (item 9) | 3 and 5 | Your list of caveats | |

Total possible: 20 skills times 3 = 60. Under 32 means repeat the days that scored low before moving on; 32 to 47 means revisit the weak rows; 48 or more means ready for the mock interview. These thresholds are ESTIMATES of a study plan, not a certification, and generating this document counts for none of it.
