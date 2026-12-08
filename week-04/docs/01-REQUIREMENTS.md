# 01 - Requirements (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code; nothing here was
observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED. Evidence columns say where evidence will
be recorded, not that it exists: every evidence cell in this file is "pending: run on the Mac".

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) |
[04 Concepts](04-CONCEPTS.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) |
[17 Verification](17-VERIFICATION.md) | [ADR index](adr/README.md) | repository files:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md),
[SCENARIO_COVERAGE (repository)](../../00-foundation/SCENARIO_COVERAGE.md), [SCENARIO_COVERAGE (week)](../SCENARIO_COVERAGE.md),
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

Identifier scheme used in this file:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-14 |
| FR-nn | Functional requirement | FR-01 .. FR-32 |
| NFR-nn | Non-functional requirement | NFR-01 .. NFR-14 |
| INV-NAME | Invariant (must hold for every committed state of the in-memory model, tested or asserted); named, not numbered | 9 invariants, section 6 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-24 |
| AS-nn | Assumption | AS-01 .. AS-12 |
| S04-nn | Scenario | S04-01 .. S04-12 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below are written with a short prefix: `core/` is `backend/core/src/main/java/com/senior/parcelpath/core/`, `mvc/` is
`backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/`, `reactive/` is
`backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/`, `courier/` is
`backend/courier-sim/src/main/java/com/senior/parcelpath/courier/`, `lab/` is
`backend/lab-tools/src/main/java/com/senior/parcelpath/lab/`, and `proto` is
`backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`. Test classes are written by simple name; they live under
`backend/<module>/src/test/java/com/senior/parcelpath/` (the module is named in the matrix). "Known defect N" means
"[17 section 8](17-VERIFICATION.md) item N" (the numbered list reproduced from the generation brief).

## 1. Business context and purpose

ParcelPath is the tracking API of a fictional courier company. Customers and partner systems read where a parcel is; couriers post
status events; an ETA is fetched from a separate, slow courier-planning service. The mandatory fixture is 100 synthetic parcels
`PP-000001` .. `PP-000100` with 383 events (30 CREATED, 40 IN_TRANSIT, 30 DELIVERED parcels; 30 + 203 + 150 events), re-created at
every start. The system must:

- answer the same tracking and history on REST and on gRPC, for every parcel;
- refuse every bad request with a stable status and error code and a body without internals (no class name, no stack trace);
- page a history without gaps or duplicates even while events are being appended (keyset cursors);
- accept a courier event exactly once per `eventId` however often the courier retries;
- never let a slow courier block tracking and history, and bound the ETA call by the caller's deadline;
- stop wasted work for a caller that gave up where the protocol allows it (gRPC, WebFlux), and say plainly where it does not (MVC REST);
- serve the same REST contract from three thread models (Tomcat platform threads, Tomcat virtual threads, Netty event loops) so
  they can be compared on evidence;
- offer a local TLS endpoint that is verified correctly (explicit trust anchor, never `curl -k`);
- grow additively: old consumers keep working when fields are added, and a breaking rename is detected by a contract check.

The week is a study of the network and API layer: connections, HTTP/1.1 and HTTP/2, TLS, REST versus gRPC, serialization cost,
timeouts, deadlines and cancellation, threading models, pagination, idempotency and contract evolution. It is not a study of
logistics. Business purpose of the engineering: protect correctness and honest failure answers first, then protect capacity
(bounded waits, bulkheads by endpoint), then speed; and prove each claim with evidence instead of folklore. Every parcel, courier,
city and hub is invented; there is no external system, no personal data and no secret in any file.

## 2. Actors

| Actor | Kind | Goal | Interface |
|---|---|---|---|
| Customer or partner system | Untrusted reader | Look up tracking, page the history, list parcels, ask for an ETA | `GET /api/v1/parcels/{id}/tracking`, `/history`, `/parcels`, `/eta`; gRPC `GetTracking`, `ListHistory`, `GetEta` |
| Courier (scanner app) | Semi-trusted writer holding the per-start token | Post a status event once, retry safely | `POST /api/v1/parcels/{id}/events` with `X-Courier-Token` |
| Lab operator (the learner) | Trusted human on the same machine | Start runtimes, run scenarios, inject a slow or stopped courier, compare protocols and thread models | `scripts/*.sh`, `/lab/*`, the lab tools `Cli`, `curl`, `grpcurl` (optional) |
| Lab tools | Programs | Compare protocols, bench connections, generate bounded slow load, abort clients, check contracts, call gRPC | `Cli` commands `parity`, `connbench`, `grpcbench`, `serbench`, `slowload`, `abort`, `contract`, `grpc-call` (loopback only) |
| Courier planning service | Supporting system, SIMULATED by `courier-sim` on 20405 | Answer the ETA after a configurable delay | `GET /courier/{courierId}/eta?parcel=...`, `/courier/health`, `/courier/stats`, `POST /courier/config`, `POST /courier/stats/reset` |
| Consumer contract (v1 partner) | Document | State what the v1 partner reads | `contracts/consumer-v1-tracking.json`, `contracts/consumer-v1-history.json` |
| Real carrier, real DNS, real CA, real gateway | None | Not used | not applicable (everything is `127.0.0.1` or `localhost`) |

Trust boundaries and abuse cases are in [12 Security](12-SECURITY.md).

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative and failure flows |
|---|---|---|---|---|
| UC-01 | Track a parcel | Customer or partner | `GET .../tracking` returns status, route, weight, event count, last event, courier, estimate | 400 `invalid_parcel_id`, 404 `parcel_not_found`; `estimatedDelivery` is `null` for DELIVERED |
| UC-02 | Read the history page by page | Customer or partner | `GET .../history?limit=20`, follow `nextCursor` until it is `null` | 400 `invalid_limit`, `invalid_cursor`; an appended event never duplicates or skips an item |
| UC-03 | List parcels by status | Partner | `GET /api/v1/parcels?status=IN_TRANSIT&limit=100&cursor=...` | 400 `invalid_status`, `invalid_limit`, `invalid_cursor` |
| UC-04 | Post a courier event | Courier | `POST .../events` with token, 201 for a new event | 401, 503, 400 (several codes), 404, 409 `invalid_transition`, 411, 413, 415 |
| UC-05 | Retry a courier event | Courier | Same body again gives 200 `replayed:true`, nothing appended | Same `eventId` with other content gives 409 `event_id_reused` |
| UC-06 | Ask for an ETA | Customer or partner | `GET .../eta` (optional `X-Deadline-Ms`), courier answers within the budget | 504 `deadline_exceeded`, 502 `courier_unavailable`, 409 `already_delivered`, 400 `invalid_deadline` |
| UC-07 | Use gRPC instead of REST | Partner | `GetTracking`, `ListHistory`, `GetEta` return the same values as REST | `INVALID_ARGUMENT`, `NOT_FOUND`, `FAILED_PRECONDITION`, `DEADLINE_EXCEEDED`, `UNAVAILABLE`, `CANCELLED`; REST code in trailer `error-code` |
| UC-08 | Call over TLS | Partner | HTTPS on 20403 with the PEM as trust anchor, ALPN `h2` | Verification failure without the PEM; plain HTTP to the TLS port is not served |
| UC-09 | Compare thread models | Lab operator | Start `mvc-platform`, `mvc-virtual`, `reactive`; run `slowload` against each | `--tomcat-threads` bounds the platform pool; the reactive runtime has no gRPC and no TLS |
| UC-10 | Reproduce the flawed baseline | Lab operator | `start.sh --lab --unbounded-courier --courier-delay-ms 3000`; the ETA waits for the courier | Refused without lab mode (startup error) |
| UC-11 | Observe and reset | Lab operator | `GET /lab/stats`, `POST /lab/stats/reset`, `POST /lab/reset`, `GET /lab/config` | 404 `not_found` when lab mode is off |
| UC-12 | Break and heal the courier | Lab operator | `courier.sh stop` gives ETA 502 while tracking stays 200; `courier.sh start` restores ETA | A runtime restart re-creates the fixture |
| UC-13 | Evolve the contract | Maintainer | Add a response field; the v1 consumer contracts still pass | Renaming `status` to `state` is reported by `contract --mutate` and `ContractChecker` |
| UC-14 | Check health and stop | Lab operator | `health.sh`, `stop.sh`, `reset.sh --yes` | `health.sh` exit 1 when something that should run is DOWN, 2 when nothing runs |

## 4. Functional requirements

| ID | Requirement |
|---|---|
| FR-01 | The fixture is deterministic: parcels 1..100 (`PP-` plus six digits), statuses 1-30 CREATED, 31-70 IN_TRANSIT, 71-100 DELIVERED, 383 events (30 + 203 + 150), `PP-000050` has 45 events (pages of 20, 20, 5); `TrackingService.reset()` and the constructor produce exactly this |
| FR-02 | `GET /api/v1/parcels/{id}/tracking` returns `parcelId, status, origin, destination, weightGrams, eventCount, lastEvent, courierId, estimatedDelivery` in this order; nulls are written as `null` |
| FR-03 | `GET .../history?limit&cursor` returns events oldest first, `nextCursor` (null on the last page, no empty trailing page) and the effective `limit` |
| FR-04 | `GET /api/v1/parcels?status&limit&cursor` returns summaries in ascending id; `limit=100` returns all 100 in one page; the status filter gives 30, 40, 30 |
| FR-05 | Validation: the id must match `^PP-[0-9]{6}$` (400 `invalid_parcel_id` before any 404; `PP-000000` is valid and gives 404); `limit` 1..100, null or empty means 20; `status` exact upper-case name; `X-Deadline-Ms` 1..5000 (plain digits only), default 1000 |
| FR-06 | `POST .../events` accepts only IN_TRANSIT or DELIVERED; legal moves CREATED to IN_TRANSIT, IN_TRANSIT to IN_TRANSIT or DELIVERED, DELIVERED is final; an illegal move is 409 `invalid_transition`; an unknown status name is 400 `invalid_status` |
| FR-07 | Field rules: `eventId` `^[A-Za-z0-9._-]{8,64}$`, `location` `^[A-Za-z0-9 .,'-]{1,60}$`, `note` optional, at most 200 characters, no control characters, null stored as the empty string; `occurredAt` is the service clock truncated to seconds, taken under the parcel lock |
| FR-08 | Idempotency: the same `eventId` with the same status, location and note is 200 `replayed:true` and appends nothing; with different content 409 `event_id_reused`; ids are scoped per parcel; concurrent posts of one id append exactly once |
| FR-09 | Courier authentication: the token comes from the environment (`PB_COURIER_TOKEN`); unset gives 503 `courier_updates_disabled`; missing or wrong gives 401 `unauthorized`; comparison is constant time (`MessageDigest.isEqual`) |
| FR-10 | Strict request reading: `Content-Type` must be `application/json` (UTF-8 charset only) else 415; no `Content-Length` is 411, a declared length above 16384 is 413 (decided from the header before any byte is read); malformed JSON, trailing tokens and duplicate keys are 400 `malformed_json`; a wrong shape, wrong type, missing field or unknown property is 400 `invalid_request` |
| FR-11 | Order of checks for events on MVC: body-size filter (411, 413) then courier token (503, 401) then parcel id (400) then media type (415) then body syntax and shape (400) then, inside `TrackingService.addEvent`, parcel exists (404), `eventId`, `status`, `location`, `note`, idempotency, transition (409) |
| FR-12 | ETA: the budget is `X-Deadline-Ms` (default 1000, at most 5000) and starts when the handler starts; the courier call gets connect timeout 200 ms and total timeout `max(1, remaining - 50)` ms and carries `X-Request-Id` and `X-Deadline-Ms: <remaining>`; 404 and 409 `already_delivered` are decided before any courier traffic |
| FR-13 | ETA failures: timeout is 504 `deadline_exceeded` (PREDICTED within budget plus 150 ms, check C-20); connection refused or reset, non-2xx, or a body that is not the expected JSON shape (ids must match, `etaMinutes` a non-negative integer) is 502 `courier_unavailable`; tracking and history never call the courier |
| FR-14 | Every REST failure has the body `{"status","error","message"}` with one of the 21 codes of the OpenAPI `ErrorBody.error` enum; unknown path is 404 `not_found`, wrong method 405 `method_not_allowed`, any other framework 400 `invalid_request`, an unexpected exception 500 `internal_error`; no internals in any body |
| FR-15 | Every response carries `X-Request-Id`: an incoming value of 1-64 characters `[A-Za-z0-9_-]` is echoed, anything else is replaced by a UUID; tracking and history (and list and ETA) carry `Cache-Control: no-store` |
| FR-16 | gRPC service `parcelpath.v1.ParcelTracking` on 20402 with `GetTracking`, `ListHistory`, `GetEta`; `limit` 0 means 20; the server accepts at most 65536 inbound bytes (`RESOURCE_EXHAUSTED` above) |
| FR-17 | Same-result rule: for every parcel `GetTracking` equals REST `tracking` (status enum mapped to the REST string, `last_event` equal to `lastEvent`, empty string where REST has `null`) and `ListHistory` returns the same items, `next_cursor` (empty where REST has `null`) and effective limit; the cursor strings are identical |
| FR-18 | Error mapping: `invalid_*` to `INVALID_ARGUMENT`, `parcel_not_found` to `NOT_FOUND`, `already_delivered` to `FAILED_PRECONDITION`, `deadline_exceeded` to `DEADLINE_EXCEEDED`, `courier_unavailable` to `UNAVAILABLE`, `internal_error` to `INTERNAL`; the REST code string is sent as trailer `error-code`; no internals in the description |
| FR-19 | gRPC `GetEta` budget: the call deadline when present (at least 1 ms, at most 5000 ms), otherwise the server default 1000 ms; when the client cancels, a context listener cancels the in-flight courier future (counted `courier.cancelled`); with a client deadline the courier call normally ends as a courier TIMEOUT about 50 ms before the context deadline (counted `courier.timeouts`); both close the HTTP exchange so the simulator sees an abort |
| FR-20 | REST cancellation behaviour: on MVC a client disconnect is NOT propagated (the handler waits until the courier answers or the budget ends, known defect 7, shown on purpose); on WebFlux a disconnect cancels the subscription and the `WebClient` call (counted `courier.cancelled`, request recorded as 499 in the stats) |
| FR-21 | Local TLS: with `--tls` an additional Tomcat connector on 127.0.0.1:20403 speaks TLS 1.3 and 1.2 only, offers ALPN `h2` and `http/1.1`, uses the PKCS12 keystore created by `tls-setup.sh`, and serves exactly the same REST routes; the certificate is self-signed, valid 30 days, trusted only when the PEM is passed explicitly |
| FR-22 | Cleartext HTTP/2: `server.http2.enabled=true` lets the REST port answer HTTP/1.1 and h2c; the content is identical across HTTP versions |
| FR-23 | The WebFlux runtime (`tracking-reactive`, 20404) implements the same REST contract by reusing `core`; it has no gRPC and no TLS (known defect 4); its `WebClient` uses a dedicated pool (512 connections, 1024 pending, 10 s acquire, 10 s idle) so 60 concurrent ETA calls do not queue |
| FR-24 | Virtual-thread mode: `start.sh --runtime mvc-virtual` sets `spring.threads.virtual.enabled=true` (Tomcat executor) and runs gRPC handlers on a virtual-thread-per-task executor; the contract and the budget are unchanged |
| FR-25 | Lab endpoints exist only with `parcelpath.lab.enabled=true`: `/lab/stats` (JSON, `?format=flat`, `?format=json`), `/lab/stats/reset`, `/lab/reset` (200 `{"status":"reset","parcels":100,"events":383}`), `/lab/config`; otherwise every method on `/lab/**` is 404 `not_found`; the lab endpoints are not counted in the stats |
| FR-26 | The flawed baseline `parcelpath.lab.unbounded-courier=true` (`start.sh --unbounded-courier`, needs `--lab`) makes the ETA call wait without timeout or deadline; startup refuses it without lab mode (`IllegalStateException`); `runtime.unboundedCourier` is reported by the stats |
| FR-27 | The courier simulator answers `etaMinutes = 15 + (parcelIndex * 7) % 165` after `delayMs` (0..10000) or the default delay, serves `health`, `stats` (`requests, completed, aborted, inFlight, maxInFlight, defaultDelayMs, lastDeadlineHeaderMs`), `config`, `stats/reset`; counts `aborted` when the response write raises an `IOException`; records but never obeys `X-Deadline-Ms`; runs on a virtual-thread executor |
| FR-28 | Lab tools: eight commands in one `Cli` with `key=value` output ending in `result=done`; exit 0 when the tool ran, 2 for a usage error, 3 for an unexpected exception; loopback targets only; `grpc-call` accepts any identifier-shaped `--parcel` (1..64 of `A-Za-z0-9._-`) and waits at most 3 s for the channel to be READY before its deadline and cancel timers start |
| FR-29 | Scripts: `lib`, `build`, `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, `tls-setup`, `courier`, `grpc`, `reset`; bash 3.2; bounded waits; no `sudo`; secrets only through files with mode 600, JVM environment, `keytool -storepass:file` and `curl -K -` on stdin; `reset.sh` needs `--yes` |
| FR-30 | Consumer-driven contracts: `ContractChecker.check(contractJson, actualJson)` reports one failure per missing, renamed or wrongly typed required field, tolerates extra properties, never throws; the v1 files do not require the v1.1 additions; `contract --mutate` and S04-11 prove a rename is detected |
| FR-31 | Proto evolution: field numbers and enum numbers never change, only new numbers are added; a v1.0 reader keeps the v1.1 fields as unknown fields 8 and 9; an unknown enum number parses as unrecognized (`ProtoCompatibilityTest`) |
| FR-32 | `GET /actuator/health` answers `{"status":"UP"}` without details; only `health` and `metrics` are exposed |

## 5. Non-functional requirements

| ID | Requirement | How it is met |
|---|---|---|
| NFR-01 | Loopback only: every listener is bound to `127.0.0.1` | `server.address=127.0.0.1`, gRPC `InetSocketAddress("127.0.0.1", ...)`, TLS connector `address=127.0.0.1`, courier simulator loopback; ADR-013 |
| NFR-02 | Secure defaults | Courier updates 503 while no token; `/lab/**` 404 unless lab; strict reader; no internals in bodies; actuator `health,metrics` only with `show-details=never`; unbounded baseline refuses to start without lab; TLS 1.3 and 1.2 only |
| NFR-03 | No secrets in code, configs, logs, tests, examples | The token and the keystore password are generated per run into `.run/` (mode 600) and travel through the JVM environment, `-storepass:file`, `curl -K -`; `ParcelPathProperties.toString()` masks both; known defect 11 (`ps eww`) is stated |
| NFR-04 | Bounded waits everywhere except the labelled flawed baseline | Courier connect 200 ms, total `max(1, remaining - 50)`, handler wait at most `courierTimeout + 25` ms, Tomcat `connection-timeout=10s` and `keep-alive-timeout=5s`, gRPC graceful shutdown 2 s, reactive pool acquire 10 s, 60 s startup wait in `start.sh` |
| NFR-05 | Correctness assertions are separated from performance experiments | Scenario timing is REPORT ONLY except generous bounds (504 under 1500 ms for a 500 ms budget; baseline at least 2500 ms) |
| NFR-06 | Determinism of tests and fixture | Fixed fixture, no randomness; tests use ephemeral ports, a fake courier, bounded polling (`Waits`) instead of sleeps where counters are read; counters publish the total last (known defect 31) |
| NFR-07 | Bounded memory | Body limit 16384 bytes, gRPC inbound limit 65536 bytes, cursor length at most 128, remote-port and thread-name sets capped at 100000, note 200 characters, page size at most 100 |
| NFR-08 | Capacity arithmetic stated, not claimed | Little's law for the Tomcat pool and the courier wait in [11 Performance](11-PERFORMANCE.md) and [19 Capacity planning](19-CAPACITY-PLANNING.md); ILLUSTRATIVE numbers only; see [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) |
| NFR-09 | Portability to macOS Apple Silicon with the system bash 3.2 | Scripts avoid associative arrays, `mapfile`, `${var,,}` and empty-array expansion under `set -u`; check C-16 |
| NFR-10 | Observability without a metrics stack | `/lab/stats` (in-flight gauge, status histogram, distinct remote ports, handler threads, courier and gRPC counters), `courier.sh stats`, logs in `.run/logs/`, `X-Request-Id` forwarded to the courier |
| NFR-11 | Honest documentation | Status line `GENERATED / NOT EXECUTED` on every document, labelled numbers, blank measurement tables, check IDs for every unverified fact |
| NFR-12 | Isolation of the week | Everything lives inside `week-04/`; no run-time reference to another week; one tracking runtime at a time plus the simulator |
| NFR-13 | Recoverability | State is in memory (ADR-002): a restart re-creates the fixture; a stopped courier recovers without restarting the application (S04-12); `stop.sh` is idempotent and `reset.sh --yes` is the only destructive command |
| NFR-14 | Compatibility policy | Additive-only response and proto evolution, breaking change only under a new version path (`contracts/README.md`, ADR-012); request-side strictness is a known trade-off (known defect 12) |

## 6. Invariants

| Name | Statement | Where enforced | Where checked |
|---|---|---|---|
| INV-COUNT | After a reset the model has exactly 100 parcels and 383 events (30/40/30 by status) | `core/service/Fixture.java`, `TrackingService.reset` | `FixtureTest`, `RestApiTest`, S04-01, `POST /lab/reset` answer |
| INV-SEQ | Within a parcel, `seq` is contiguous from 1 and never repeats, also under concurrent appends | `ParcelState.append` under one `ReentrantLock` per parcel | `TrackingServiceTest#concurrentAppendsGiveContiguousUniqueSequenceNumbers` |
| INV-STATUS | A parcel's status is that of its last event; moves follow the transition table; DELIVERED is final; `estimatedDelivery` is null exactly when DELIVERED | `ParcelStatus.canBeFollowedBy`, `ParcelState.append` | `TrackingServiceTest#deliveringClearsTheEstimateAndBlocksFurtherEvents`, `CourierEventApiTest` |
| INV-ONCE | An `eventId` appends at most one event per parcel, whatever the retries or concurrency | `ParcelState.eventIds` map checked inside the lock | `TrackingServiceTest#concurrentPostsOfTheSameEventIdAppendExactlyOnce`, S04-04 |
| INV-PAGE | Walking a history or list with cursors returns every item exactly once, in order, even when items are appended between pages | Keyset cursors `h1:<seq>`, `l1:<id>` | `TrackingServiceTest#anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped`, `PaginationApiTest`, S04-03 |
| INV-PARITY | REST and gRPC return the same values for every parcel | One `TrackingService`; `GrpcMapper` | `ProtocolParityTest`, `parity` tool, S04-01 |
| INV-BOUND | Every wait on the courier is bounded by the budget, except in the labelled flawed baseline | `DeadlineBudget.courierTimeoutMs`, `CourierClient`, `CourierWebClient` | `EtaTimeoutTest`, `ReactiveEtaTest`, S04-05 |
| INV-NOLEAK | No error body or gRPC description contains a class name, package, stack trace or file path | `ApiExceptionHandler`, `GrpcErrors.internal`, fixed messages | `SecureDefaultsTest`, `ReactiveSecureDefaultsTest`, S04-02 |
| INV-LOOPBACK | No listener of the project accepts a non-loopback connection | Listener addresses (NFR-01) | `SecureDefaultsTest#theServerIsBoundToTheLoopbackAddress`, `lsof` check on the Mac (pending) |

## 7. Acceptance criteria

| ID | Criterion | Source |
|---|---|---|
| AC-01 | The fixture has 100 parcels and 383 events; `limit=100` returns all 100 in one page with `nextCursor` null; the status filter gives 30, 40, 30 | FR-01, FR-04; INV-COUNT |
| AC-02 | `PP-000050` has 45 events; `limit=20` gives pages of 20, 20 and 5 with `seq` 1..45 and a final `nextCursor` null; a tampered cursor is 400 `invalid_cursor`; an event appended between pages creates no duplicate and no gap | FR-03; INV-PAGE; S04-03 |
| AC-03 | For all 100 parcels REST and gRPC tracking and history are equal (`tracking_mismatches=0`, `history_mismatches=0`, `rest_errors=0`, `grpc_errors=0`) | FR-17; INV-PARITY; S04-01 |
| AC-04 | Twelve bad REST inputs (bad id, unknown id, bad limit, bad cursor, bad status, bad deadline, malformed JSON, unknown property, oversize body, missing Content-Length, wrong media type, missing token) give the exact status and `error`; the same bad ids on gRPC give `INVALID_ARGUMENT` or `NOT_FOUND`; no body contains `Exception`, `org.`, `java.` or `at com.` | FR-05, FR-10, FR-14, FR-18; INV-NOLEAK; S04-02 |
| AC-05 | A valid CREATED to IN_TRANSIT event is 201 `replayed:false`; the replay is 200 `replayed:true` and the count is unchanged; the same `eventId` with other content is 409; IN_TRANSIT after DELIVERED is 409; a wrong token is 401 | FR-06..FR-09; INV-ONCE; S04-04 |
| AC-06 | With the courier delayed by 3000 ms, an ETA with `X-Deadline-Ms: 500` answers 504 `deadline_exceeded` in under 1500 ms (PREDICTED within 650 ms) and tracking stays 200 and fast; the unbounded baseline answers only after the courier (at least 2500 ms) | FR-12, FR-13, FR-26; INV-BOUND; S04-05 |
| AC-07 | gRPC `GetEta` with `--deadline-ms 300` gives `DEADLINE_EXCEEDED`; with `--cancel-after-ms 200` gives `CANCELLED`, `courier.cancelled` and the simulator's `aborted` are both at least 1; REST client aborts on MVC leave `aborted` at 0 (documents defect 7). `courier.cancelled >= 1` is asserted only after an explicit client cancel, never after a deadline | FR-19, FR-20; S04-06; known defect 35 |
| AC-08 | `h1-new` shows at least 10 times the `distinctRemotePorts` of `h1-keepalive`; all requests are 200 in every mode; timings are REPORT ONLY | FR-22; S04-07 |
| AC-09 | HTTPS with the PEM answers 200; without the PEM `curl` fails verification (PREDICTED exit 60); plain HTTP to 20403 is not answered with 200; ALPN gives HTTP/2 or 1.1 (PREDICTED 2); TLS 1.1 is refused where the local `openssl` supports the flag | FR-21; S04-08 |
| AC-10 | Protobuf is strictly smaller than JSON for the same history page (`protobuf_bytes < json_bytes`); latency and throughput are REPORT ONLY | S04-09; known defect 9 |
| AC-11 | 60 concurrent ETA calls (courier delay 500 ms, deadline 2000 ms) are all 200 in `mvc-platform` (20 threads), `mvc-virtual` and `reactive`; reactive distinct handler threads are at most `max(4, CPU cores)`; `mvc-virtual` shows at least 1 virtual handler thread; `mvc-platform` shows at most 20 handler threads | FR-23, FR-24; S04-10; known defect 32 |
| AC-12 | The v1 consumer contracts hold on the default and the reactive runtime with `failures=0`; `--mutate` is detected; the proto compatibility tests pass | FR-30, FR-31; S04-11 |
| AC-13 | With the courier stopped the ETA is 502 `courier_unavailable` in under 1000 ms while tracking and history are 200; after the courier restarts the ETA is 200 with `etaMinutes` 35; a runtime restart re-creates the fixture | FR-13, NFR-13; S04-12 |
| AC-14 | `/lab/**` is 404 `not_found` without lab mode, for every method; `unbounded-courier=true` without lab mode stops the startup | FR-25, FR-26; NFR-02 |
| AC-15 | `POST` without `Content-Length` is 411 and a body of 16385 bytes is 413 on both runtimes; a body of exactly 16384 bytes is read | FR-10 |
| AC-16 | Every response carries `X-Request-Id`; a 65-character or illegal-character value is replaced | FR-15 |
| AC-17 | `GET /lab/stats` has the sections `runtime, requests, connections, threads, courier, grpc`; `?format=flat` is `text/plain` with `path=value` lines; reading the stats does not change them | FR-25 |
| AC-18 | The courier simulator returns `etaMinutes = 15 + (index * 7) % 165`, counts aborted writes, rejects bad ids and delays with 400 and ignores `X-Deadline-Ms` | FR-27 |
| AC-19 | `start.sh` refuses `--unbounded-courier` without `--lab`, `--tls` with `--runtime reactive`, `--tomcat-threads` outside 1..500 and any `--port`; `reset.sh` does nothing without `--yes` | FR-29 |
| AC-20 | Every document carries the status `GENERATED / NOT EXECUTED` and every measurement table is blank until filled by the learner | NFR-11 |
| AC-21 | `bash scripts/test.sh` is predicted to run 330 declared tests (95 core, 8 grpc-contract, 130 tracking-mvc, 49 tracking-reactive, 15 courier-sim, 33 lab-tools) | [10 Testing](10-TESTING.md) |
| AC-22 | The reactive runtime answers 404 `not_found` for an unknown path under `/api/v1` for every method; MVC answers 405 for a POST (known defect 17) | FR-14, FR-23 |
| AC-23 | The gRPC server rejects an inbound message above 65536 bytes with `RESOURCE_EXHAUSTED` | FR-16 |
| AC-24 | The courier token and the keystore password never appear in a command line, a log line or a response body | NFR-03 |

## 8. Acceptance matrix: requirement to file to scenario to test to evidence

Every row names implementation files, a scenario (or "none" with a reason), the automated tests and where evidence would be
recorded. Evidence status for every row: **pending: run on the Mac**. "Result file" means `.run/results/<scenario>-<timestamp>.txt`;
"Surefire" means `backend/<module>/target/surefire-reports/` and `.run/results/test-<timestamp>.txt`. Test classes by module:
`core` (`ParcelIdTest`, `CursorTest`, `FixtureTest`, `TrackingServiceTest`, `RequestValidationTest`, `DeadlineBudgetTest`, `ContractCheckerTest`), `grpc-contract` (`ProtoCompatibilityTest`), `mvc` (tracking-mvc), `reactive`
(tracking-reactive), `courier-sim` (`CourierSimTest`), `lab-tools`.

| Requirement | Implementation file(s) | Scenario | Test(s) | Evidence |
|---|---|---|---|---|
| FR-01 fixture | `core/service/Fixture.java`, `core/service/TrackingService.java` | S04-01, S04-03 | core `FixtureTest` (11), `TrackingServiceTest#trackingOfTheSpecialParcel`, mvc `RestApiTest` (PP-000001, PP-000050, counts), mvc `RequestStatsTest` (`/lab/reset` totals) | pending: run on the Mac (Surefire, result file) |
| FR-02 tracking | `core/service/TrackingService.java#tracking`, `mvc/api/TrackingController.java`, `reactive/api/TrackingController.java` | S04-01, S04-11 | `TrackingServiceTest`, mvc `RestApiTest`, reactive `ReactiveRestApiTest` | pending: run on the Mac |
| FR-03 history | `core/service/TrackingService.java#history`, `core/domain/Cursor.java` | S04-03 | `TrackingServiceTest` (history tests), `CursorTest` (8), mvc `PaginationApiTest` (5), reactive `ReactiveRestApiTest` | pending: run on the Mac |
| FR-04 list | `core/service/TrackingService.java#list` | S04-01 (counts), S04-03 | `TrackingServiceTest` (list tests), mvc `PaginationApiTest`, mvc `RestApiTest` | pending: run on the Mac |
| FR-05 validation | `core/api/RequestValidation.java`, `core/domain/ParcelId.java` | S04-02 | `RequestValidationTest` (11), `ParcelIdTest` (6), mvc `ValidationTest` (11), reactive `ReactiveValidationTest` (14) | pending: run on the Mac |
| FR-06 transitions | `core/domain/ParcelStatus.java`, `core/service/TrackingService.java#addEvent` | S04-04 | `TrackingServiceTest#invalidTransitionsAreRejectedAndNothingIsAppended`, mvc `CourierEventApiTest` (23) | pending: run on the Mac |
| FR-07 field rules | `core/service/TrackingService.java#addEvent` | S04-02 | `TrackingServiceTest` (`addEventValidatesTheEventId`, `addEventValidatesTheStatus`, `addEventValidatesTheLocation`, `addEventValidatesTheNote`), mvc `CourierEventApiTest` (inclusive bounds) | pending: run on the Mac |
| FR-08 idempotency | `core/service/TrackingService.java` (`ParcelState.append`) | S04-04 | `TrackingServiceTest` (replay, reuse, concurrent), mvc `CourierEventApiTest`, reactive `ReactiveValidationTest` | pending: run on the Mac |
| FR-09 courier token | `mvc/api/CourierEventController.java#authorize`, `reactive/api/CourierEventController.java` | S04-02, S04-04 | mvc `CourierEventApiTest` (401 cases), mvc `SecureDefaultsTest` (503), reactive `ReactiveSecureDefaultsTest`, `ReactiveValidationTest` | pending: run on the Mac; known defect 3 |
| FR-10 strict reading | `mvc/api/CourierEventController.java`, `mvc/api/BodyLimitFilter.java`, `reactive/api/RequestFilters.java`, `reactive/api/CourierEventController.java` | S04-02 | mvc `CourierEventApiTest` (411, 413, 415, malformed, unknown property), reactive `ReactiveValidationTest` | pending: run on the Mac; checks C-03, C-15; known defects 12, 23 |
| FR-11 order of checks | as FR-09, FR-10 and `TrackingService#addEvent` | S04-02 | `TrackingServiceTest#validationOrderIsParcelThenEventIdThenStatusThenLocationThenNoteThenTransition`, mvc `CourierEventApiTest` (order tests) | pending: run on the Mac |
| FR-12 ETA budget | `core/deadline/DeadlineBudget.java`, `mvc/api/EtaController.java`, `mvc/courier/CourierClient.java`, `reactive/courier/CourierWebClient.java` | S04-05 | `DeadlineBudgetTest` (7), mvc `EtaTimeoutTest` (10), reactive `ReactiveEtaTest` (7), mvc `VirtualThreadModeTest` | pending: run on the Mac; check C-20 |
| FR-13 ETA failures | `mvc/courier/CourierClient.java`, `reactive/courier/CourierWebClient.java#classify` | S04-05, S04-12 | mvc `EtaTimeoutTest` (502 cases), reactive `ReactiveEtaTest` | pending: run on the Mac |
| FR-14 error model | `core/api/ErrorBody.java`, `core/api/ParcelPathException.java`, `mvc/api/ApiExceptionHandler.java`, `reactive/api/ApiExceptionHandler.java`, `reactive/api/GlobalErrorWebExceptionHandler.java`, `contracts/openapi-v1.yaml` | S04-02 | mvc `ValidationTest#validationErrorsOfAllKindsUseTheSameBodyShape`, mvc `RestApiTest` (404, 405), reactive `ReactiveRestApiTest`, mvc `ContractSuiteTest` and `ReactiveRestApiTest` (both run the core `HttpContractSuite`) | pending: run on the Mac; known defects 16, 17, 18 |
| FR-15 request id, no-store | `mvc/api/RequestIdFilter.java`, `reactive/api/RequestFilters.java` | S04-02 (indirect) | mvc `RestApiTest` (id echo, no-store), reactive `ReactiveRestApiTest` | pending: run on the Mac |
| FR-16 gRPC service | `proto`, `mvc/grpc/ParcelTrackingGrpcService.java`, `mvc/config/GrpcServerLifecycle.java` | S04-01, S04-02 | mvc `GrpcApiTest` (11), `ProtoCompatibilityTest#theServiceHasExactlyTheThreeDocumentedMethods` | pending: run on the Mac; checks C-02, C-10 |
| FR-17 same result | `mvc/grpc/GrpcMapper.java` | S04-01, S04-09 | mvc `ProtocolParityTest` (4), lab-tools `ParityCommand` (no dedicated test class) | pending: run on the Mac |
| FR-18 error mapping | `mvc/grpc/GrpcErrors.java` | S04-02 | mvc `GrpcApiTest`, `ProtocolParityTest#theErrorsOfBothProtocolsAgree` (INVALID_ARGUMENT, NOT_FOUND) | pending: run on the Mac |
| FR-19 gRPC deadline, cancel | `mvc/grpc/ParcelTrackingGrpcService.java#eta`, `mvc/courier/CourierClient.java` | S04-06 | mvc `GrpcDeadlineAndCancelTest` (4) | pending: run on the Mac; checks C-09, C-10, C-11; known defects 30, 35 |
| FR-20 REST cancel behaviour | `mvc/api/EtaController.java`, `reactive/courier/CourierWebClient.java` | S04-06 | mvc `RestDisconnectIsNotCancelledTest`, reactive `ReactiveCancellationTest` (2) | pending: run on the Mac; check C-12; known defect 7 |
| FR-21 TLS | `mvc/config/TlsConnectorConfig.java`, `scripts/tls-setup.sh` | S04-08 | mvc `TlsTest` (9) | pending: run on the Mac; checks C-05, C-06, C-07; known defects 5, 6 |
| FR-22 h2c | `backend/tracking-mvc/src/main/resources/application.properties` (`server.http2.enabled`) | S04-07 | mvc `Http2CleartextTest` (2), mvc `ConnectionReuseTest` (2) | pending: run on the Mac; check C-04; known defect 14 |
| FR-23 WebFlux runtime | `reactive/*`, `backend/tracking-reactive/src/main/resources/application.properties` | S04-10, S04-11 | reactive tests (49), `ReactiveNonBlockingTest` | pending: run on the Mac; check C-13; known defect 4, 28, 29 |
| FR-24 virtual threads | `mvc/config/GrpcServerLifecycle.java`, `scripts/start.sh` (`--runtime mvc-virtual`) | S04-10 | mvc `VirtualThreadModeTest` (4) | pending: run on the Mac; check C-08 |
| FR-25 lab endpoints | `mvc/api/LabController.java`, `mvc/api/LabDisabledController.java`, `mvc/stats/ServiceStats.java`, `reactive/api/LabController.java`, `reactive/stats/ReactiveStats.java` | S04-01, S04-06, S04-07 | mvc `RequestStatsTest` (10), mvc `SecureDefaultsTest` (lab 404), reactive `ReactiveStatsTest` (6) | pending: run on the Mac; known defects 8, 13 |
| FR-26 flawed baseline | `mvc/config/StartupChecks.java`, `mvc/courier/CourierClient.java`, `reactive/config/StartupChecks.java` | S04-05 | mvc `UnboundedBaselineTest` (4), reactive `ReactiveSecureDefaultsTest` | pending: run on the Mac |
| FR-27 courier simulator | `courier/CourierSimMain.java`, `courier/CourierHandlers.java`, `courier/CourierStats.java` | S04-05, S04-06, S04-12 | courier-sim `CourierSimTest` (15) | pending: run on the Mac; check C-11; known defect 15 |
| FR-28 lab tools | `lab/*.java` | S04-01, S04-06, S04-07, S04-09, S04-10, S04-11 | lab-tools `ArgsTest`, `CliDispatchTest`, `ConnBenchHttpTest`, `ContractMutationTest`, `PercentilesTest`, `SerBenchTest`, `SlowLoadTest` (33 in total); `ParityCommand`, `GrpcCallCommand`, `GrpcBenchCommand`, `AbortCommand` have no dedicated test class (verify against `CliDispatchTest` when recounting) | pending: run on the Mac; known defect 9, 25, 26 |
| FR-29 scripts | `scripts/*.sh`, `scenarios/*.sh` | all | none: no shell test framework; `bash -n` syntax check in [02 Setup](02-SETUP.md) | pending: run on the Mac; check C-16; known defects 19, 20, 21, 24, 27 |
| FR-30 contract checker | `core/contract/ContractChecker.java`, `core/contract/HttpContractSuite.java`, `contracts/*` | S04-11 | `ContractCheckerTest` (14), mvc `ContractSuiteTest` (6), lab-tools `ContractMutationTest` (3) | pending: run on the Mac; known defect 22 |
| FR-31 proto evolution | `proto` | S04-11 (unit test part) | `ProtoCompatibilityTest` (8) | pending: run on the Mac; check C-02 |
| FR-32 health | actuator, `backend/*/src/main/resources/application.properties` | all (readiness) | mvc `RestApiTest#theHealthEndpointIsUp`, mvc `SecureDefaultsTest` (details never, no other endpoint), reactive tests | pending: run on the Mac |
| NFR-01 loopback | listener configuration in `application.properties`, `GrpcServerLifecycle`, `TlsConnectorConfig`, `CourierSimMain` | S04-01 (health) | mvc `SecureDefaultsTest` (loopback tests), reactive `ReactiveSecureDefaultsTest` | pending: run on the Mac (`lsof -nP -iTCP -sTCP:LISTEN`) |
| NFR-02 secure defaults | `mvc/config/StartupChecks.java`, `LabDisabledController`, `application.properties` | S04-02 | `SecureDefaultsTest` (7), `ReactiveSecureDefaultsTest` (9) | pending: run on the Mac |
| NFR-03 no secrets | `scripts/start.sh`, `scripts/tls-setup.sh`, `scripts/lib.sh`, `mvc/config/ParcelPathProperties.java` | none: static property | `SecureDefaultsTest` (response side only) | pending: run on the Mac; check C-17; known defect 11 |
| NFR-04 bounded waits | `application.properties`, `CourierClient`, `CourierWebClient`, `scripts/start.sh` | S04-05, S04-12 | `EtaTimeoutTest`, `ReactiveEtaTest`, `DeadlineBudgetTest` | pending: run on the Mac |
| NFR-06 determinism | `mvc` test support (`FakeCourier`, `Waits`, `StandaloneApp`), `RawHttp` | none | the support classes used by the Spring tests | pending: run on the Mac; known defect 31 |
| NFR-13 recoverability | `scripts/courier.sh`, `scripts/stop.sh`, `scripts/reset.sh` | S04-12 | `EtaTimeoutTest` (courier refused), `CourierSimTest` | pending: run on the Mac |
| INV-SEQ, INV-ONCE, INV-STATUS | `core/service/TrackingService.java` | S04-04 | `TrackingServiceTest` (concurrency tests) | pending: run on the Mac |
| INV-PAGE | `core/domain/Cursor.java`, `core/service/TrackingService.java` | S04-03 | `TrackingServiceTest`, `PaginationApiTest` | pending: run on the Mac |
| Slow downstream (AC-06) | `EtaController`, `CourierClient`, `courier-sim` | S04-05 | `EtaTimeoutTest`, `UnboundedBaselineTest` | pending: run on the Mac |
| Connection reuse (AC-08) | `RequestStatsFilter`, `ServiceStats`, `lab/ConnBenchCommand.java` | S04-07 | `ConnectionReuseTest` (2), `ConnBenchHttpTest` (3) | pending: run on the Mac; known defect 8 |
| REST vs gRPC (AC-10) | `lab/SerBenchCommand.java`, `lab/GrpcBenchCommand.java`, `lab/ConnBenchCommand.java` | S04-09 | `SerBenchTest` (3) | pending: run on the Mac; known defect 9 |

Coverage audit (static): every FR has an implementation file. FR-29 (scripts) has no automated test because there is no shell
test framework; `ParityCommand`, `GrpcCallCommand`, `GrpcBenchCommand` and `AbortCommand` have no dedicated test class (they are
exercised by the scenarios and, for the same behaviour, by `ProtocolParityTest` and `GrpcDeadlineAndCancelTest`); TLS
and virtual-thread behaviour depend on framework behaviour that was never run (checks C-05, C-08). The test count (330 declared
`@Test` in 40 classes, 330 predicted executions) was recounted by reading the sources and matches the generation brief.

### 8.1 Case coverage required by the specification

| Case | Where covered |
|---|---|
| Happy path | S04-01, S04-03, S04-04, S04-07, S04-09; `RestApiTest`, `GrpcApiTest` |
| Invalid input | S04-02; `ValidationTest`, `CourierEventApiTest`, `ReactiveValidationTest`, `GrpcApiTest` |
| Concurrency | `TrackingServiceTest` (concurrent appends, concurrent duplicate id), S04-10 (60 concurrent ETA calls), `EtaTimeoutTest` (eight concurrent ETA calls) |
| Dependency failure | S04-05 (slow), S04-12 (stopped), `EtaTimeoutTest` (500, bad JSON, refused) |
| Recovery | S04-12 (courier restart, application restart), `courier.sh start` |
| Duplicate | S04-04; `CourierEventApiTest`, `TrackingServiceTest` |
| Visibility (what an operator can see) | `/lab/stats`, `courier.sh stats`, `.run/logs/`, `X-Request-Id` |
| Compatibility | S04-11; `ContractCheckerTest`, `ProtoCompatibilityTest`, `ContractSuiteTest` |
| Security basics | S04-02, S04-08; `SecureDefaultsTest`, `TlsTest` |

## 9. Assumptions

| ID | Assumption | If it is wrong |
|---|---|---|
| AS-01 | The machine is an Apple Silicon Mac (M1, 16 GB) with JDK 21, Maven 3.9.x, curl and keytool on `PATH` | Versions and output formats differ: see [02 Setup](02-SETUP.md) and check C-16 |
| AS-02 | The first build has internet access to Maven Central | The build fails at dependency resolution (checks C-01, C-02) |
| AS-03 | Spring Boot 4.0.0 resolves with the starters `spring-boot-starter-webmvc`, `-webflux`, `-actuator` | Compile errors in imports or starter names (check C-01) |
| AS-04 | grpc-java 1.71.0, protobuf-java 3.25.5 and the `io.github.ascopes` protobuf Maven plugin resolve `protoc` and the gRPC plugin for macOS arm64 | Stub generation fails; use the documented fallback plugin (check C-02) |
| AS-05 | Ports 20401..20405 are free on `127.0.0.1` | `start.sh` refuses to start and prints the owner hint |
| AS-06 | Loopback latency is small, so timing bounds of 150 ms slack are generous on an M1 | A 504 arriving outside budget plus 150 ms points to C-20 before the code |
| AS-07 | The JDK `HttpClient` closes the exchange when its `sendAsync` future is cancelled and the JDK `HttpServer` raises an `IOException` on a write after a client abort | S04-06 `aborted` stays 0 (checks C-09, C-11) |
| AS-08 | Tomcat 11 serves h2c with `server.http2.enabled=true` and offers ALPN `h2` on a programmatic additional connector | `http_version` is 1.1 instead of 2 (checks C-04, C-05) |
| AS-09 | The clock is monotonic for budgets (`System.nanoTime`) and UTC for `occurredAt` | Not applicable for budgets; event timestamps follow the system clock |
| AS-10 | One tracking runtime runs at a time; the scenarios restart the runtime themselves | Two runtimes would fight for the courier and the fixture |
| AS-11 | The learner reads the `.run/` files as the same OS user and accepts the `ps eww` residual risk (known defect 11) | Do not run the lab on a shared machine |
| AS-12 | A tracking number is not secret in this lab (sequential ids, unauthenticated reads, known defect 2) | A real service needs unguessable numbers and rate limits |

## 10. Scope and exclusions

In scope: REST and gRPC over one in-memory service; keyset pagination; idempotent event ingest; the ETA call with a deadline budget,
cancellation and a flawed baseline; local TLS with ALPN; cleartext HTTP/2; three thread models; consumer-driven contract checks and
proto evolution; the courier simulator; command line tools; twelve scenarios; 330 declared tests.

Out of scope (and why):

| Exclusion | Why | Where it is discussed |
|---|---|---|
| A database or any durable storage | The week is about the network layer; state is in memory (ADR-002, known defect 1) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) |
| gRPC over TLS and mutual TLS | The TLS demonstration is REST; gRPC TLS needs another trust setup (known defect 5) | [12 Security](12-SECURITY.md), [14 Cloud mapping](14-CLOUD-MAPPING.md) |
| gRPC and TLS in the WebFlux runtime | The comparison is REST over HTTP only (known defect 4) | ADR-015 |
| Real DNS, a real CA, ACME, certificate rotation, revocation | Everything is `localhost`; the certificate is self-signed for 30 days (known defect 6) | [14 Cloud mapping](14-CLOUD-MAPPING.md) |
| Authentication of readers, per-courier identity, token rotation, rate limiting | One shared lab token, unauthenticated reads (known defects 2, 3) | [12 Security](12-SECURITY.md) |
| A gateway, a load balancer, a service mesh, a circuit breaker library, retries with backoff in the client | Out of scope for one process pair; the budget and the timeout are shown without a library | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md), [21](21-MIGRATION-AND-EVOLUTION.md) |
| Streaming gRPC, server push, WebSocket, GraphQL | Only unary calls are used | [18](18-TECHNOLOGY-COMPARISONS.md) |
| Statistical benchmarking (JMH, warm-up control, confidence intervals) | The tools are simple timed loops (known defect 9) | [11 Performance](11-PERFORMANCE.md) |
| The full million-user model | Week 04 is not a listed week; items 1 and 3 appear in miniature (S04-05, S04-06, S04-10); Week 15 hosts the model | [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md), [19](19-CAPACITY-PLANNING.md) |
| An R2DBC or other nonblocking database dependency | The nonblocking dependency of the WebFlux comparison is the courier HTTP call through `WebClient` (the architecture catalog also names R2DBC for this week; the code does not use it) | [18](18-TECHNOLOGY-COMPARISONS.md), ADR-015 |

## 11. Requirement-to-specification trace

Authority: [Senior_Architect_Claude_Master_Prompt_v3.md](../../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

### 11.1 Section 4 and 4A, Week 04 (ParcelPath)

| Spec statement | Where satisfied |
|---|---|
| Week 04 topics: client-server, DNS, TCP, TLS, HTTP/1.1 and HTTP/2, REST, gRPC, pagination, contracts | FR-02..FR-04, FR-16, FR-21, FR-22, FR-30; [04 Concepts](04-CONCEPTS.md) (DNS and TCP are explained, only `localhost` is used) |
| Scenarios: slow upstream, connection reuse, timeout budgets, malformed payload, version compatibility, local TLS, REST versus gRPC benchmark | S04-05, S04-07, S04-05/S04-06, S04-02, S04-11, S04-08, S04-09 |
| Business workflow: customers track parcels; couriers post events; a partner reads over REST or gRPC; ETA from a separate slow service | UC-01..UC-07; FR-02..FR-13 |
| Fixture: 100 parcels, 383 events, deterministic | FR-01; INV-COUNT; AC-01 |

### 11.2 Sections 5, 7 and 7A.A to 7A.E

| Spec statement | Where satisfied |
|---|---|
| The 22 documents and the ADR set per week (section 5) | This folder: README, `docs/01` .. `docs/22`, `docs/adr/` with ADR-001 .. ADR-016 |
| Scripts `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, guarded `reset`; bounded waits; no sudo; macOS-compatible | FR-29; `scripts/`; NFR-04, NFR-09 |
| Intentionally flawed baseline, isolated and marked | FR-26; `parcelpath.lab.unbounded-courier`; lab mode only |
| Acceptance matrix with happy path, invalid input, concurrency, dependency failure, recovery, duplicate, visibility | Sections 8 and 8.1 |
| Deterministic tests, separation of performance experiments from correctness assertions | NFR-05, NFR-06 |
| 7A.C row 04: REST versus gRPC; Spring MVC platform and virtual threads versus WebFlux with a genuinely nonblocking dependency; slow downstream, deadlines, cancellation, serialization overhead | FR-12..FR-24; S04-05, S04-06, S04-09, S04-10; ADR-004, ADR-008, ADR-015 |
| Scenario ID, business impact, prerequisites, commands, expected symptoms (predicted), hypotheses, fix, rollback, cleanup, production adaptation (7A.A) | Every `scenarios/S04-nn.sh` header; [09 Scenarios](09-SCENARIOS.md) |
| Blank measured-result tables, illustrative calculations labelled | [11 Performance](11-PERFORMANCE.md); NFR-05, NFR-11 |
| Technology comparisons, capacity planning, incidents, migration, decision defence (7A.B) | [18](18-TECHNOLOGY-COMPARISONS.md), [19](19-CAPACITY-PLANNING.md), [20](20-INCIDENTS-AND-RCA.md), [21](21-MIGRATION-AND-EVOLUTION.md), [22](22-DECISION-DEFENSE.md) |
| 7A.D item 3 (bounded admission, deadlines, cancellation, protected capacity) and item 1 (virtual threads add no downstream capacity) in miniature | S04-05, S04-06, S04-10; Week 15 hosts the full model |
| 7A.E completion gates and coverage audit | [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md); [17 Verification](17-VERIFICATION.md) |

## 12. Traceability pointers

- Scenario detail: [09 Scenarios](09-SCENARIOS.md). Test detail: [10 Testing](10-TESTING.md). Week map: [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md).
- Check definitions and the known-defects list: [17 Verification](17-VERIFICATION.md) (sections 4 and 8).
- Decisions: [ADR index](adr/README.md); ADR-002 (INV-COUNT, NFR-13), ADR-003 (FR-02..FR-04), ADR-004 (FR-16..FR-18),
  ADR-006 (FR-03, INV-PAGE), ADR-007 (FR-05, FR-14), ADR-008 (FR-12, FR-13, INV-BOUND), ADR-009 (FR-12, FR-19, FR-20),
  ADR-010 (FR-22), ADR-011 (FR-21), ADR-012 (FR-30, FR-31, NFR-14), ADR-013 (NFR-01, FR-25), ADR-014 (FR-08, INV-ONCE),
  ADR-015 (FR-23), ADR-016 (FR-29).
- Concepts behind each requirement: [04 Concepts](04-CONCEPTS.md); architecture: [03 Architecture](03-ARCHITECTURE.md).
