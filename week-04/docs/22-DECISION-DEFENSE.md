# 22 - Decision Defense (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Nothing was compiled, tested, started or measured when this was written. All numbers are PREDICTED, ILLUSTRATIVE, ASSUMPTION, ESTIMATE or counted by reading; line counts are `wc -l` counts of the generated files and may be off by one for files without a trailing newline. Measurement tables are blank. No claim is made that REST or gRPC, platform threads, virtual threads or WebFlux is universally better, no claim is made that anything passed, and no benchmark favours any option before it was measured: where a direction is stated it is PREDICTED, with its reasoning and the circumstances in which it would be wrong.

Purpose: a senior architect is paid to make decisions that survive hostile questions. This document prepares the defence of each Week 04 decision and of every known defect: the stakeholder question, the 30-second answer, the quantified trade-off, the competing proposal and why it lost for now, the cost in code and complexity, the evidence status, and the measurable condition that would reverse it. The decisions themselves are recorded in [adr/README.md](adr/README.md) and ADR-001 to ADR-016; this file is the rehearsal room, not the record. Counts used throughout: 35 known items in 17 section 8, of which 12 FIXED (24-35, static, not executed) and 23 OPEN (1-23).

Related: [13-QUESTIONS.md](13-QUESTIONS.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (how to run a defence), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in the checks section, known defects and limitations in the section that lists items 1 to 35), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [../contracts/README.md](../contracts/README.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-07 threading model and D-08 REST or gRPC), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) (entry 4.9, gateway and load balancer).

## 1. Decision register

| ADR | Decision | Status of evidence | Cheapest alternative that lost | Reversal cost (ESTIMATE) |
|---|---|---|---|---|
| [001](adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md) | Java 21 and Spring Boot 4.0.0; Spring MVC is the default runtime (platform or virtual threads), WebFlux is a second runtime for comparison | Builds UNVERIFIED (C-01, C-03, C-08); 17 section 8 items 4 and 18 | Boot 3.5.x, MVC only | Medium: one parent line plus Jackson 3 and Tomcat 11 API names |
| [002](adr/ADR-002-in-memory-store-no-database.md) | State in memory, no database, a restart re-creates the fixture | Design; 17 section 8 item 1, S04-12 shows the loss | H2 or PostgreSQL | Low to add a store behind `TrackingService`; high for durability semantics |
| [003](adr/ADR-003-rest-json-primary-contract.md) | REST with JSON under `/api/v1` is the primary contract; OpenAPI describes it | `RestApiTest` and `HttpContractSuite` written, NOT EXECUTED | gRPC only | High: every partner |
| [004](adr/ADR-004-grpc-protobuf-second-protocol.md) | gRPC with Protobuf as a second protocol on 20402 over the same `TrackingService` | `GrpcApiTest`, `ProtocolParityTest`, S04-01 NOT EXECUTED; items 5 and 19 | REST only | Low: delete the adapter and the proto module |
| [005](adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md) | grpc-java 1.71.0 and protobuf 3.25.5 with the `io.github.ascopes` Maven plugin, started by a `SmartLifecycle`, no Spring gRPC starter | Versions and plugin UNVERIFIED (C-02) | A Spring gRPC starter | Medium: the lifecycle class and the module POM |
| [006](adr/ADR-006-keyset-cursor-pagination.md) | Keyset cursors (`h1:<seq>`, `l1:<id>`, base64url) instead of page numbers | `CursorTest` 8, `PaginationApiTest` 5, S04-03 NOT EXECUTED; item 10 | Offset and page number | Medium: a client-visible change |
| [007](adr/ADR-007-uniform-error-model-and-input-validation.md) | One error body `{"status","error","message"}`, 21 stable codes, strict validation in a fixed order | `ValidationTest` 11, `RequestValidationTest` 11, S04-02 NOT EXECUTED; items 16 to 18, 23 | Framework default errors | Medium: clients key off codes |
| [008](adr/ADR-008-deadline-header-and-timeout-budget.md) | `X-Deadline-Ms` 1..5000 (default 1000) is a budget; the courier call gets `max(1, remaining - 50)` ms; 504 for timeout, 502 for failure | `EtaTimeoutTest` 10, `DeadlineBudgetTest` 7, S04-05 NOT EXECUTED; C-20 | A fixed per-call timeout | Low: properties and one method |
| [009](adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md) | JDK `HttpClient` (`sendAsync`, cancellable) in MVC, `WebClient` with a dedicated pool in WebFlux | S04-06, S04-10 NOT EXECUTED; C-09, C-12, C-13; item 28 | Apache HttpClient, RestClient | Low to medium: one class per runtime |
| [010](adr/ADR-010-http2-and-connection-reuse-policy.md) | HTTP/1.1 keep-alive (5 s idle, 100 requests) and h2c enabled; clients must reuse connections | `ConnectionReuseTest` 2, `Http2CleartextTest` 2, S04-07 NOT EXECUTED; C-04, C-14; items 8 and 14 | HTTP/1.1 only | Very low: properties |
| [011](adr/ADR-011-local-tls-with-self-signed-keystore.md) | A programmatic extra Tomcat connector on 20403, self-signed 30-day certificate, TLS 1.3 and 1.2, ALPN `h2` | `TlsTest` 9, S04-08 NOT EXECUTED; C-05, C-06, C-07; item 6 | A reverse proxy for TLS | Low: delete the connector class |
| [012](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md) | Additive-only evolution, consumer contracts for the fields partners read, strict request reader | `ContractCheckerTest` 14, `ProtoCompatibilityTest` 8, S04-11 NOT EXECUTED; items 12 and 22 | Version every change | Low: tests and files |
| [013](adr/ADR-013-loopback-token-and-lab-endpoints.md) | Loopback binding, one random courier token per start, lab endpoints that do not exist unless the lab flag is on | `SecureDefaultsTest` 7, `ReactiveSecureDefaultsTest` 9 NOT EXECUTED; C-17, C-19; items 3, 11, 13 | Per-courier identity, a separate admin deployable | Medium: a new component |
| [014](adr/ADR-014-idempotent-courier-events-by-event-id.md) | Courier events are idempotent by `eventId` (replay 200, reuse 409) | `CourierEventApiTest` 23, S04-04 NOT EXECUTED; item 1 | Server-generated ids, no idempotency | Medium: replay rules |
| [015](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md) | A WebFlux runtime exists because the courier dependency is genuinely nonblocking, to compare with platform and virtual threads | S04-10, `ReactiveNonBlockingTest` NOT EXECUTED; C-12, C-13; items 4, 17, 18, 23, 28 | MVC only with virtual threads | Very low: delete a module |
| [016](adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md) | Six Maven modules, no wrapper, runtime modes selected by `start.sh --runtime`, one runtime at a time | Scripts NOT EXECUTED; C-16; items 19 to 21, 27 | One module with profiles | Medium: build layout |

## 2. Shared numbers used in the defences

All values derive from reading the code or from stated ASSUMPTIONS. They are not measurements; each carries the assumption that produced it, and a measured value must replace it before any decision uses it. Other documents of this week may quote the same numbers; if a value there differs, the derivation here is the reference for this file.

| ID | Quantity | Derivation | Label |
|---|---|---|---|
| N1 | Fixture | 100 parcels (30 CREATED, 40 IN_TRANSIT, 30 DELIVERED), 383 events (30 + 203 + 150); PP-000050 has 45 events: pages of 20, 20, 5; `limit=20` over the list gives five pages | counted from `Fixture` and the brief |
| N2 | ETA budget arithmetic | Budget = `X-Deadline-Ms` (1..5000, default 1000); courier call timeout = `max(1, remaining - 50)`: 500 gives 450, 1000 gives 950, 5000 gives 4950; a budget of 50 or less gives 1 ms and nearly always a 504; connect timeout 200 ms | counted from `DeadlineBudget`, `CourierClient` |
| N3 | Handler wait | The handler thread waits for the courier future at most `courierTimeout + 25` ms; with a slow courier the `HttpClient` timeout fires first, so the 504 is written at about the budget minus 50 ms plus a few ms: 450 to 550 ms for a 500 ms budget | PREDICTED (C-20) |
| N4 | Threads and Little's law | threads = rate x latency. 20 Tomcat threads and a 500 ms courier allow 20 / 0.5 = 40 requests per second; the default 200 threads allow 400 per second at 500 ms and about 67 per second at 3 s | ILLUSTRATIVE |
| N5 | Waves in S04-10 | 60 simultaneous requests, 20 threads, 500 ms: ceil(60 / 20) = 3 waves, about 1.5 s plus overhead; virtual threads or WebFlux: all 60 wait together, about 0.5 s plus overhead; the courier receives 60 calls in every runtime | PREDICTED shape, durations REPORT ONLY |
| N6 | Unbounded baseline | With no timeout each ETA request holds a thread until the courier answers (its own cap is 10 s). At 3 s per call and 200 threads the service completes about 67 requests per second; an offered 100 per second grows the backlog by about 33 per second, so tracking requests behind them wait too | ILLUSTRATIVE (S04-05 part B shows one request) |
| N7 | Connection set-up | A new TCP connection costs one round trip; TLS 1.3 adds one more, TLS 1.2 two more. With an assumed 40 ms round trip a fresh TLS 1.3 connection costs about 80 ms before the first request; amortised over 100 requests on one connection that is 0.8 ms each. On loopback the round trip is tiny and S04-07 and S04-08 only report | ASSUMPTION (the 40 ms), the round-trip counts are protocol facts |
| N8 | Payload size | One history event as JSON, hand-counted: `{"seq":1,"status":"IN_TRANSIT","location":"Aster Hub","note":"Scanned at hub","occurredAt":"2026-01-01T00:30:00Z"}` is 114 bytes; as Protobuf (field numbers and varints) about 53 bytes plus 2 bytes of framing per item: roughly half, mostly because of field names and quotes; the 20-character timestamp string is the same in both; gzip narrows the gap because field names repeat. Real numbers come from `serbench` | ESTIMATE (hand count, not measured) |
| N9 | Page and body limits | Page limit 1..100 (default 20): a full page of 100 events is about 11.5 KB of JSON (ESTIMATE from N8); request body limit 16384 bytes (411 without Content-Length, 413 above); gRPC inbound message limit 65536 bytes | counted from `Limits` and the properties |
| N10 | Contracts | Consumer tracking contract: 10 keys (`parcelId`, `status`, `origin`, `destination`, `eventCount`, `lastEvent` and its four fields); history contract: 7 keys; the v1.1 additions (`courierId`, `estimatedDelivery`, `weightGrams`) are in neither | counted from `contracts/*.json` |
| N11 | Error model | 21 error codes: `invalid_parcel_id`, `invalid_limit`, `invalid_cursor`, `invalid_status`, `invalid_deadline`, `invalid_request`, `malformed_json`, `unauthorized`, `parcel_not_found`, `not_found`, `method_not_allowed`, `invalid_transition`, `event_id_reused`, `already_delivered`, `length_required`, `payload_too_large`, `unsupported_media_type`, `internal_error`, `courier_unavailable`, `courier_updates_disabled`, `deadline_exceeded` | counted by reading (17 section 8.3) |
| N12 | Retry multiplication | The project has no retries on purpose. If a client retries 3 times and a gateway also retries 3 times, one user action can become 9 courier calls; a courier that is 100 percent slow then sees 9 times the offered load exactly when it is weakest | ILLUSTRATIVE |
| N13 | Memory of thread models | A platform thread reserves stack address space (ASSUMPTION about 1 MB each); 200 threads reserve about 200 MB of address space, committed lazily. A virtual thread's stack lives on the heap and grows with use; 60 blocked virtual threads cost far less than 60 platform threads. The default heap here is 512 MB | ASSUMPTION |
| N14 | Certificate | RSA 2048, validity 30 days, SAN `DNS:localhost,IP:127.0.0.1`, TLS 1.3 and 1.2, ALPN `h2` and `http/1.1` | counted from `tls-setup.sh` and `TlsConnectorConfig` |
| N15 | Test counts (recounted by reading) | 330 declared `@Test` methods in 40 classes, no skipped or parameterised test, so 330 PREDICTED executions: core 95, grpc-contract 8, tracking-mvc 130, tracking-reactive 49, courier-sim 15, lab-tools 33; 12 scenarios with 158 fixed assertions plus 2 conditional | counted |
| N16 | Code sizes (lines, counted) | `TrackingService` 358, `CourierClient` 263, `ParcelTrackingGrpcService` 159, `GrpcServerLifecycle` 124, `TlsConnectorConfig` 85, `ApiExceptionHandler` 106 (MVC) and 115 (reactive), `CourierWebClient` 185, `HttpContractSuite` 589, `ContractChecker` 241, `CourierHandlers` 280, `ConnBenchCommand` 286, `scripts/lib.sh` 906, `scripts/start.sh` 293, `openapi-v1.yaml` 760, the proto file 85; 75 main Java files; 12 scripts 1,836 lines; 12 scenarios 1,610 lines | counted |
| N17 | ETA values | `etaMinutes = 15 + (parcelIndex * 7) % 165`, so 15 to 179 minutes; PP-000050 gives 35 | counted from the simulator |
| N18 | Ports | 20401 REST (HTTP/1.1 and h2c), 20402 gRPC, 20403 REST over TLS, 20404 WebFlux, 20405 courier simulator, all 127.0.0.1 | stated by the code |

Example consequence of N2 and N6: the budget, not the thread model, decides how long a caller waits for a slow dependency; a thread model decides how many callers can wait at the same time (N4, N5). Every proposal below is judged against that split.

## 3. Competing proposals

The proposals a sceptical reviewer will bring. Each entry follows the same shape: who proposes it and why it is attractive, the 30-second answer, the quantified trade-off, cost and complexity, evidence status, and what would reverse the decision.

### 3.1 gRPC everywhere

Stakeholder question: "gRPC is faster and typed. Drop REST."

30-second answer: what is robustly true is a smaller payload and cheaper encoding; what is workload dependent is latency, because connection reuse, TLS and the work behind the endpoint usually dominate. Browsers, curl-based support tooling, caches and most partners speak REST; gRPC brings deadlines and cancellation natively and a strict contract. The repository serves both from one `TrackingService` and proves they return the same values (S04-01), so the choice is per consumer, not per company.
Quantified trade-off (N8, N7): about half the bytes per event (ESTIMATE, hand count), which matters when a payload is large or the link is slow, and little when the response is a few hundred bytes behind a keep-alive connection. A gRPC channel created per call pays the connection and HTTP/2 set-up every time (`grpcbench --mode new-channel` against `--mode reuse`; PREDICTED slower, not measured). PREDICTED direction: gRPC with a reused channel and REST with keep-alive are in the same latency range on loopback; the prediction is wrong if serialisation cost dominates, for example with large histories.
Cost and complexity: a proto module, a code generator that must run on every platform (C-02), a plaintext-only server here (item 5), no reflection service, a second error mapping (`GrpcErrors`).
Evidence status: argument plus `ProtocolParityTest`, S04-01 and S04-09, NOT EXECUTED; protocol overhead numbers are blank on purpose.
Reversal condition: a measured need (payload bytes or CPU in the encoder above an agreed share of the request cost), streaming requirements, or all consumers being internal services with protobuf tooling. Action: make gRPC the primary contract for those consumers and keep REST as a gateway projection.

### 3.2 REST only, no second protocol

Stakeholder question: "Two protocols double the surface. Why keep gRPC?"

30-second answer: because the week is about comparing them on one domain, and because deadlines and cancellation propagation are native in gRPC and have to be built by hand in REST. The cost of the second protocol is a thin adapter (`ParcelTrackingGrpcService` 159 lines, `GrpcMapper` 85, `GrpcErrors` 82) over unchanged business rules, plus a parity test over all 100 parcels.
Quantified trade-off: one more port (20402), one more error mapping with the REST code carried as trailer metadata `error-code`, one more thing to secure (plaintext only: item 5). Benefit: one of the two runtimes in the lab (with WebFlux) in which a client cancel reaches the courier call by construction (S04-06), next to the MVC defect (item 7).
Cost and complexity: the reactive runtime has no gRPC (item 4), so the comparison is partial.
Evidence status: design; S04-06 NOT EXECUTED (C-09, C-10).
Reversal condition: no consumer uses gRPC for two consecutive quarters, or the parity job fails repeatedly. Action: remove the adapter and the proto module (ADR-004 is the record).

### 3.3 GraphQL or a backend-for-frontend

Stakeholder question: "Let partners ask for exactly the fields they need."

30-second answer: partners already depend on a small, stable subset (N10) and the consumer-contract checker tests exactly that subset; GraphQL moves the same governance problem into a schema and a query cost problem. A BFF is a team decision, not a protocol decision.
Quantified trade-off: GraphQL removes over-fetching (the tracking view has 9 fields) but adds query depth and cost limits, caching difficulty (no URL per resource, POST by default) and a new error model. With resources that small the saving is a few hundred bytes per call (ESTIMATE).
Cost and complexity: a schema, resolvers, depth limiting, a new contract test style; none exists here.
Evidence status: none in this repository.
Reversal condition: many consumers each needing a different projection of many resources, with measured over-fetching cost. Action: a BFF or GraphQL gateway in front, the REST services unchanged.

### 3.4 WebFlux everywhere

Stakeholder question: "Waiting is the problem, so go reactive end to end."

30-second answer: a nonblocking stack makes waiting cheap only if every dependency on the request path is nonblocking; here the courier call is, and the tracking and history calls are in-memory and CPU-only. The WebFlux runtime is kept as a measured comparison (ADR-015), not as the default: the programming model is harder to read and to debug, and one blocking call inside a handler starves the few event-loop threads.
Quantified trade-off (N4, N5, N13): PREDICTED, not measured: for 60 simultaneous 500 ms waits, WebFlux and virtual threads both finish in about one wait, platform threads with a 20-thread pool in about three. The reactive S04-10 assertion is only that distinct handler threads stay at most max(4, CPU cores) (item 32): a handful of event-loop threads served all 60 calls. PREDICTED direction would be wrong if the machine has many cores and the handler does CPU work, or if a blocking call sneaks in.
Cost and complexity: a second runtime (14 main files), parity work (item 29), differences in error text (item 18), a different disconnect behaviour (it cancels, MVC does not: item 7), the UTF-16 and UTF-32 acceptance (item 23).
Evidence status: `ReactiveNonBlockingTest` (1) and S04-10 NOT EXECUTED (C-12, C-13).
Reversal condition: streaming or fan-out workloads, or a team already fluent in Reactor, with a measured benefit over virtual threads. Action: promote WebFlux for that service only.

### 3.5 Virtual threads everywhere

Stakeholder question: "Just flip `spring.threads.virtual.enabled` and forget thread pools."

30-second answer: virtual threads remove the thread pool as the bottleneck for blocking waits; they do not add capacity to the dependency, to a connection pool, to a database or to memory. In this lab the courier still receives every call (60 of 60 in S04-10), and the handler still waits its budget. They are a good default for blocking code on Java 21; the switch is one property (check C-08 decides whether it really reaches the Tomcat executor).
Quantified trade-off (N4, N5, N13): PREDICTED: about 3 times shorter wall time than 20 platform threads for 60 waits of 500 ms; nothing changes for CPU-bound work. Risks to name: pinning inside `synchronized` blocks around blocking calls (not present in this code, UNVERIFIED), unbounded concurrency into a slow dependency unless a bulkhead exists (none here: the gap is shown by the unbounded baseline of S04-05 and by item 7), thread dumps with very many threads.
Cost and complexity: a property and a test (`VirtualThreadModeTest`, 4); the gRPC server gets an explicit virtual executor in `mvc-virtual` mode.
Evidence status: C-08 UNVERIFIED; S04-10 NOT EXECUTED.
Reversal condition: pinning shown by a thread dump under load, or the need for per-dependency concurrency limits that the thread pool used to provide implicitly. Action: platform threads with an explicit bounded pool, or a semaphore bulkhead around the courier call.

### 3.6 Long timeouts plus retries

Stakeholder question: "Make the timeout 30 seconds and retry three times. Then it almost always works."

30-second answer: that converts a slow dependency into a thread, connection and memory problem and multiplies load (N6, N12). A budget the caller chose, shrinking across hops, bounds the damage: the caller learns early (504), the thread is released, the cancellation reaches the dependency where the protocol supports it. Retries belong inside the budget, for idempotent calls only, with a limit and with jitter; this project deliberately has none.
Quantified trade-off: with a 3 s courier and a 30 s timeout, 200 threads serve about 67 requests per second (N4) while the rest queue; with a 1 s budget the same threads serve about 200 per second of 504 answers (ILLUSTRATIVE) and recover as soon as the courier does. A timeout without cancellation still leaks work at the courier: item 7 is exactly that case on MVC.
Cost and complexity: callers must handle 504 and 502; product must define what the ETA screen shows without an ETA.
Evidence status: S04-05 NOT EXECUTED (part A bounded against part B flawed), C-20.
Reversal condition: a dependency whose p99 exceeds the user's patience by design (a report generation): then use an asynchronous job with a status endpoint, not a longer timeout.

### 3.7 Offset pagination (page and size)

Stakeholder question: "Partners know `page=3&size=20`. Why an opaque cursor?"

30-second answer: with data that grows, offset paging shows duplicates or skips rows when something is appended between two page fetches, and the database or list must walk past the offset every time. A keyset cursor says "continue after sequence N", is stable for appends and costs the same for every page. S04-03 appends an event between pages and walks 1..46 without gap or duplicate.
Quantified trade-off: PP-000050 has 45 events (20, 20, 5); with offset paging an insert before the offset shifts rows by one; with the cursor the 46th event simply appears on the last page. Costs: no random access, no total count, a cursor that must be validated (a tampered one gives 400 `invalid_cursor`), and a list cursor that assumes ids are never deleted (item 10).
Cost and complexity: `Cursor` (encode and decode, strict), tests (8), a documented opaque format.
Evidence status: `CursorTest`, `PaginationApiTest`, S04-03 NOT EXECUTED.
Reversal condition: a product need for jumping to page N or showing "page 3 of 9". Action: offer a bounded, clearly stale total and a `page` parameter for small collections only.

### 3.8 Version everything, or a schema registry, instead of additive-only

Stakeholder question: "Never trust additive changes. Give every change a new version."

30-second answer: version numbers cost every consumer a migration for harmless changes. Additive-only evolution with consumer contracts lets the producer change everything the partners do not read, and tells the producer before release when a change would break someone (S04-11: the renamed `status` is detected, once per broken field). A breaking change still gets a new major version next to the old one.
Quantified trade-off (N10): 10 and 7 keys are the whole protected surface; any change outside it needs no coordination. The price is discipline: never rename, retype or remove a listed field; tolerant readers on the consumer side; and the strict request reader (item 12) that makes request-side evolution non-additive.
Cost and complexity: two JSON files, a 241-line checker, an OpenAPI file of 760 lines kept in step by hand (item 22 shows the suite's fresh-fixture assumption).
Evidence status: `ContractCheckerTest` (14), `ContractSuiteTest` (6), `ProtoCompatibilityTest` (8), S04-11 NOT EXECUTED.
Reversal condition: consumers that are not tolerant readers and cannot be fixed, or a breaking change that cannot be expressed additively. Action: version in the URL (`/api/v2`) and run both until the sunset date.

### 3.9 TLS and authentication at a gateway or mesh only

Stakeholder question: "Terminate TLS and enforce deadlines in the service mesh. The application should not care."

30-second answer: a gateway or mesh is the right place for TLS termination, mutual TLS, rate limits and coarse timeouts in production, and the cloud mapping says so ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)). It does not know the business meaning of a budget, cannot cancel work inside a handler, and cannot fix an unbounded client in your code. The local TLS connector exists to teach what a correct client does (trust the PEM, never `-k`) and what the handshake costs.
Quantified trade-off (N7): a gateway timeout of 60 seconds in front of a service with a 1 second budget changes nothing for the caller; a gateway timeout shorter than the service budget makes the service keep working for a caller that has already been answered with a 504. Timeouts must be ordered: caller above gateway above service above dependency.
Cost and complexity: coordination between the owners of the layers; none of it exists locally (item 5 for gRPC TLS, item 6 for the certificate).
Evidence status: design; `TlsTest` (9) and S04-08 NOT EXECUTED.
Reversal condition: a platform team that provides deadline propagation, mutual TLS and certificate rotation as a service. Action: drop the TLS connector from the application and keep the budget in the code.

## 4. ADR-by-ADR defence

### 4.1 ADR-001: Java 21 and Spring Boot 4.0.0, MVC default with a WebFlux variant ([ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md](adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md))

Stakeholder questions: "Why a framework line nobody has verified?" and "Why MVC by default if waiting is the problem?"
30-second answer: the curriculum targets Boot 4.x, pinned in the parent POM; the first-build risks are checks (C-01 artifacts, C-03 Jackson 3, C-05 Tomcat 11 TLS API, C-08 virtual threads). MVC on platform threads is the readable baseline; virtual threads and WebFlux are the comparison (S04-10), selected by `start.sh --runtime`, so the default is not a verdict.
Quantified trade-off: 75 main files, of which the Spring-free `core` has 22; the Spring-dependent surface is the controllers, filters and configuration (N16). A framework surprise is contained in two web layers.
Competing proposal: pin Boot 3.5.x. Case for: lower first-build risk. Case against: later weeks assume 4.x. Mitigation: verify first, record any fallback.
Cost and complexity: two runtimes to keep in parity (items 17, 18, 23, 29).
Evidence status: UNVERIFIED; the largest single unknown (C-01, C-03).
Reversal condition: C-01 fails, or a dependency drops Java 21.

### 4.2 ADR-002: in-memory store, no database ([ADR-002-in-memory-store-no-database.md](adr/ADR-002-in-memory-store-no-database.md))

Stakeholder questions: "A tracking service without a database?" and "What happens at a restart?"
30-second answer: Week 04 is about the wire, not storage; an in-memory `TrackingService` makes every scenario deterministic and fast and keeps the network behaviour as the only variable. The price is stated everywhere: a restart forgets courier events and re-creates the fixture (item 1), shown on purpose in S04-12 (an event accepted before the restart is gone).
Quantified trade-off: 100 parcels and 383 events fit in a few hundred kilobytes (ESTIMATE); no I/O means the ETA call is the only slow thing, so the timeout experiments are clean.
Competing proposal: PostgreSQL with Testcontainers. Rejected for this week: storage latency would mix into every timing, and Week 03 already teaches it.
Cost and complexity: none; `TrackingService.reset()` is a lab convenience behind the lab flag.
Evidence status: design; S04-12 NOT EXECUTED.
Reversal condition: the service has to survive a restart or run twice. Action: a repository port with a database behind it; idempotency by a unique key on `eventId`.

### 4.3 ADR-003: REST with JSON as the primary contract ([ADR-003-rest-json-primary-contract.md](adr/ADR-003-rest-json-primary-contract.md))

Stakeholder questions: "Why REST first?" and "Why not just RPC?"
30-second answer: resources named by URL, standard verbs and status codes, a body anybody can read with curl, cacheable in principle (here `Cache-Control: no-store` because tracking data changes), and a machine-readable contract (`openapi-v1.yaml`). The gRPC contract is the same domain in a second form.
Quantified trade-off: five endpoints under `/api/v1` (tracking, history, list, events, ETA) plus health; 21 stable error codes (N11); JSON costs more bytes than Protobuf (N8) and more parsing, which only matters at volume.
Competing proposal: gRPC first (section 3.1). Rejected because most consumers are not internal services.
Cost and complexity: an OpenAPI file of 760 lines kept consistent by hand; the contract suite (589 lines) checks it against both runtimes.
Evidence status: `RestApiTest` (17), `ReactiveRestApiTest` (10), `ContractSuiteTest` (6) NOT EXECUTED.
Reversal condition: most traffic becomes service-to-service with measured encoding cost.

### 4.4 ADR-004: gRPC with Protobuf as a second protocol ([ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md))

Stakeholder questions: "Is the second protocol worth it?" and "How do you know both say the same thing?"
30-second answer: parity is a test, not a promise: `parity` compares tracking and history for all 100 parcels (S04-01), and the mapper converts the enum in exactly one place. The proto file follows the additive rules (never reuse a number, `reserved` for removals).
Quantified trade-off: three RPCs, nine fields in `TrackingReply` (fields 8 and 9 added in v1.1), the same 21 codes carried as `error-code` trailers, status mapping `invalid_*` to INVALID_ARGUMENT and so on.
Competing proposal: REST only (section 3.2).
Cost and complexity: plaintext only (item 5), no reflection, health through a TCP connect only (item 19), no gRPC in the reactive runtime (item 4).
Evidence status: `GrpcApiTest` (11), `ProtocolParityTest` (4), `ProtoCompatibilityTest` (8) NOT EXECUTED.
Reversal condition: no consumer after two quarters, or repeated parity failures.

### 4.5 ADR-005: grpc-java and the protoc Maven plugin without Spring gRPC ([ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md](adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md))

Stakeholder questions: "Why not the Spring gRPC starter?" and "Why a plugin nobody on the team knows?"
30-second answer: the plain grpc-java server in a `SmartLifecycle` shows exactly what a deadline, a `Context` and a cancellation listener are, without a framework abstraction in between, and avoids a dependency whose Boot 4 compatibility is unknown. The plugin `io.github.ascopes:protobuf-maven-plugin` (3.3.0) downloads `protoc` and the gRPC plugin per platform, so no manual install is needed on the Mac.
Quantified trade-off: the lifecycle class is 124 lines; pinned versions are grpc-java 1.71.0 and protobuf-java 3.25.5 (they must match: C-02).
Competing proposal: the classic xolstice plugin with `os-maven-plugin`; Spring gRPC. Kept as fallbacks (C-02 names the switch).
Cost and complexity: no health service, no reflection, no interceptors for metrics; Spring Boot does not manage the server's shutdown order beyond the lifecycle's graceful shutdown of 2 s.
Evidence status: UNVERIFIED (C-02).
Reversal condition: C-02 fails, or a supported Spring gRPC release gives deadlines and cancellation with less code.

### 4.6 ADR-006: keyset cursor pagination ([ADR-006-keyset-cursor-pagination.md](adr/ADR-006-keyset-cursor-pagination.md))

Stakeholder questions: "Why can I not jump to page 5?" and "Can I forge a cursor?"
30-second answer: see section 3.7. The cursor is base64url of `h1:<seq>` (history) or `l1:<parcelId>` (list); a wrong prefix, bad encoding or non-positive number gives 400 `invalid_cursor`; a cursor of the wrong kind is refused (S04-03). A forged cursor can only point at a different valid position: it exposes nothing that the listing does not already expose, because reads are unauthenticated (item 2).
Quantified trade-off: constant cost per page; no total count; stable for appends (S04-03 interleaved walk covers exactly 1..46).
Competing proposal: offset paging (section 3.7); signed cursors (not needed while reads are public and cheap).
Cost and complexity: `Cursor` and its eight tests; the list cursor by id assumes ids are never deleted (item 10).
Evidence status: NOT EXECUTED.
Reversal condition: deletions appear, or cursors must not be forgeable (signed or encrypted cursor).

### 4.7 ADR-007: uniform error model and input validation ([ADR-007-uniform-error-model-and-input-validation.md](adr/ADR-007-uniform-error-model-and-input-validation.md))

Stakeholder questions: "Why so many error codes?" and "Why does the message differ between runtimes?"
30-second answer: clients write code against `status` and `error`, never against `message`; 21 stable codes let a client react precisely (retry a 504, never retry a 400). Validation runs in a fixed order: size and length (411, 413), authorisation (503, 401), id, media type (415), body, fields, state (S04-02, 17 section 8 item 33). No body contains a class or package name.
Quantified trade-off: 12 hostile inputs on REST and 4 on gRPC give exact statuses and codes (S04-02: 32 assertions); the price is two implementations of the handler (MVC and WebFlux) whose message texts differ for 401, 405, 413, 503 and unknown property (item 18), and container-level rejections on MVC that bypass it (item 16).
Competing proposal: framework default errors. Rejected: they leak internals and change between versions.
Cost and complexity: two exception handlers (106 and 115 lines), a global handler for the reactive runtime, a contract suite.
Evidence status: `ValidationTest` (11), `ReactiveValidationTest` (14), `SecureDefaultsTest` (7) NOT EXECUTED.
Reversal condition: a standard problem-details format (RFC 9457 style) is required by consumers. Action: add `type` and `title` additively, keep the three existing keys.

### 4.8 ADR-008: deadline header and timeout budget ([ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md))

Stakeholder questions: "Why a header and not a fixed timeout?" and "Why 50 ms of reserve?"
30-second answer: the caller knows how long the answer is worth; the service converts that into a budget that shrinks as it crosses hops. The courier call gets `max(1, remaining - 50)` so that the service still has time to write a clean 504 (N2, N3). 1 to 5000 ms is accepted (default 1000); everything else is 400 `invalid_deadline`. gRPC uses the client deadline directly, capped at 5000.
Quantified trade-off: PREDICTED 504 within budget plus 150 ms (asserted loosely at 1500 ms for 500 ms in S04-05, C-20); budgets below about 60 ms leave 1 ms for the courier and fail by design; the 5000 ms cap bounds how long one request can hold a thread.
Competing proposal: a fixed per-call timeout (simpler, wrong when the caller is more impatient than the timeout); no timeout (section 3.6).
Cost and complexity: a `DeadlineBudget` class (7 tests) and discipline in every handler; the reserve is a guess (ASSUMPTION) to be tuned by measurement.
Evidence status: `EtaTimeoutTest` (10), `DeadlineBudgetTest` (7), `GrpcDeadlineAndCancelTest` (4), S04-05 and S04-06 NOT EXECUTED.
Reversal condition: measured 504 latency above budget plus 150 ms (raise the reserve), or many legitimate callers needing more than 5 seconds (asynchronous job instead).

### 4.9 ADR-009: JDK HttpClient and WebClient for courier calls ([ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md](adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md))

Stakeholder questions: "Why not RestTemplate or Apache HttpClient?" and "Why a dedicated pool in WebFlux?"
30-second answer: the JDK client has `sendAsync` with a cancellable future and a per-request timeout, no extra dependency, and speaks HTTP/1.1 to the simulator (forced version); the WebClient is the natural nonblocking client for the reactive runtime. The reactive client uses its own pool (512 connections, 1024 pending, 10 s acquire, 10 s idle) because the default pool queued 60 concurrent ETA calls and spent their budget waiting (item 28, FIXED, static).
Quantified trade-off: 263 and 185 lines of client code; both classify failures the same way (timeout 504, refused or non-2xx or bad shape 502) and verify that the reply's ids match the request (item 29).
Competing proposal: Apache HttpClient 5 (richer pooling, more dependencies); RestClient (blocking by default).
Cost and complexity: two clients to keep in parity; no circuit breaker, no bulkhead, no retries (N12).
Evidence status: C-09 and C-12 UNVERIFIED; tests with a fake courier NOT EXECUTED.
Reversal condition: C-09 shows that cancelling the future does not close the connection (then switch client or add explicit close), or a need for connection-level controls the JDK client lacks.

### 4.10 ADR-010: HTTP/2 and connection reuse policy ([ADR-010-http2-and-connection-reuse-policy.md](adr/ADR-010-http2-and-connection-reuse-policy.md))

Stakeholder questions: "Why enable h2c?" and "Why 5 seconds of keep-alive?"
30-second answer: reuse is the policy: a client pool per target, HTTP/1.1 keep-alive on the server (5 s idle, at most 100 requests per connection) and HTTP/2 multiplexing available as cleartext on the same port. The lab statistic `distinctRemotePorts` makes reuse visible (item 8 states that it is a proxy).
Quantified trade-off (N7): a connection per request multiplies handshakes by the request count; 100 requests give about 100 connections against 1 for keep-alive or h2c (S04-07 asserts at least 10 times). Server cost: idle sockets for 5 seconds each, bounded by `max-connections` 2000.
Competing proposal: HTTP/1.1 only (simpler, but no multiplexing); a long idle timeout (more sockets held by idle clients).
Cost and complexity: h2c depends on the client sending an upgrade or prior knowledge, and the HTTP/2 limits are defaults (item 14).
Evidence status: C-04, C-14 UNVERIFIED; S04-07 NOT EXECUTED.
Reversal condition: connection churn or idle sockets measured above an agreed share; align idle timeouts with the load balancer in front (the service's idle timeout above the balancer's, so that the balancer closes first).

### 4.11 ADR-011: local TLS with a self-signed keystore ([ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md))

Stakeholder questions: "Self-signed in a tutorial teaches people to use `-k`." and "Why not TLS on gRPC too?"
30-second answer: the scenario teaches the opposite: a client with the PEM trusts it, a client without it fails (exit 60), and plain HTTP to the TLS port is not served. The password is random and lives in a mode-600 file read by keytool with `-storepass:file`; the certificate lives 30 days (item 6) and expires on purpose.
Quantified trade-off (N7, N14): TLS 1.3 and 1.2 only, ALPN `h2`; handshake cost is reported by `connbench` tls modes and not asserted. gRPC over TLS and mutual TLS are not demonstrated (item 5): that is a scope cut, not an endorsement of plaintext.
Competing proposal: a TLS-terminating proxy (more moving parts locally); a local CA (more to explain).
Cost and complexity: `TlsConnectorConfig` (85 lines) using Tomcat internals that may differ in 11.0.x (C-05), `tls-setup.sh`, no rotation drill.
Evidence status: `TlsTest` (9), S04-08 NOT EXECUTED; C-05, C-06, C-07.
Reversal condition: any non-loopback use (then a real certificate chain and rotation) or a requirement for mutual TLS.

### 4.12 ADR-012: additive-only evolution with consumer contract tests ([ADR-012-additive-only-evolution-with-consumer-contract-tests.md](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md))

Stakeholder questions: "What stops a developer renaming a field?" and "Why is the request reader strict if you preach tolerance?"
30-second answer: consumer contracts name the fields partners read; the checker fails once per broken field, and a mutation demo proves it can fail (S04-11). The strict request reader is a deliberate trade-off: it finds typos in courier scanner firmware, at the price of request-side evolution being non-additive for clients that send new fields to an old server (item 12).
Quantified trade-off (N10): 10 plus 7 protected keys; the v1.1 fields do not appear in them; proto fields 8 and 9 were added without renumbering, and an old reader keeps them as unknown fields 8 and 9 (`ProtoCompatibilityTest`).
Competing proposal: version every change (section 3.8); lenient request reader (accepts typos silently).
Cost and complexity: contract files written by hand; the contract suite assumes a fresh fixture (item 22).
Evidence status: NOT EXECUTED.
Reversal condition: partners that cannot be made tolerant, or request-side evolution becomes frequent: then ignore unknown request properties and log them.

### 4.13 ADR-013: loopback binding, one courier token, lab endpoints ([ADR-013-loopback-token-and-lab-endpoints.md](adr/ADR-013-loopback-token-and-lab-endpoints.md))

Stakeholder questions: "One shared token for all couriers?" and "Lab endpoints without authentication?"
30-second answer: everything binds to 127.0.0.1; the token is 48 random hex characters per start, kept in a mode-600 file, passed as an environment variable of the JVM and sent to curl through stdin configuration; with no token configured the endpoint answers 503 `courier_updates_disabled` (secure default); the lab endpoints and the unbounded baseline do not exist unless `parcelpath.lab.enabled=true`, and the unbounded option is refused at startup without it.
Quantified trade-off: the token is compared in constant time; there is no per-courier identity, rotation or expiry (item 3), the token is visible to the same OS user through `ps eww` (item 11, C-17), `/lab/**` has no token and Host is not validated (item 13).
Competing proposal: per-courier credentials with rotation (mTLS or signed tokens); a separate admin deployable.
Cost and complexity: `StartupChecks` in both runtimes, the 404 controller for `/lab/**`.
Evidence status: `SecureDefaultsTest` (7), `ReactiveSecureDefaultsTest` (9), `UnboundedBaselineTest` (4) NOT EXECUTED.
Reversal condition: any non-loopback exposure or more than one courier organisation: identity per courier, a secret store, short-lived tokens.

### 4.14 ADR-014: idempotent courier events by event id ([ADR-014-idempotent-courier-events-by-event-id.md](adr/ADR-014-idempotent-courier-events-by-event-id.md))

Stakeholder questions: "What if a scanner sends the same scan twice?" and "What if two different scans use one id?"
30-second answer: the scanner generates `eventId` (8 to 64 characters of `A-Za-z0-9._-`); the same id with the same content replays (200, `replayed` true, nothing appended); the same id with different content is 409 `event_id_reused`; an impossible transition (DELIVERED then IN_TRANSIT) is 409 `invalid_transition`. Validation runs before the append and the append records the id in one step.
Quantified trade-off: the idempotency record lives in memory (item 1: it is forgotten at a restart, so a replay after a restart is a new append); keys never expire.
Competing proposal: server-generated ids (retries would duplicate); a database unique key (the production answer, out of scope).
Cost and complexity: 23 tests in `CourierEventApiTest` cover rules, bounds and order of checks.
Evidence status: S04-04 NOT EXECUTED.
Reversal condition: durable storage is added: then a unique constraint on `eventId` replaces the in-memory set.

### 4.15 ADR-015: WebFlux variant for a nonblocking courier dependency ([ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md))

Stakeholder questions: "Why a second runtime nobody asked for?" and "Is the comparison fair?"
30-second answer: the spec asks for platform threads, virtual threads and WebFlux compared on a genuinely nonblocking dependency; one runtime per mode at a time keeps the comparison fair (same fixture, same courier delay, same load), and none of the three adds capacity to the courier. The comparison asserts only deterministic facts (every request answers 200, thread-kind facts), never speed.
Quantified trade-off (N5): PREDICTED about 1.5 s for platform threads (20) and 0.6 to 1 s for the other two; the fairness caveats are real: the reactive runtime has no gRPC and no TLS (item 4), different message texts (item 18) and a dedicated pool that had to be added after a review (item 28).
Competing proposal: MVC with virtual threads only.
Cost and complexity: 14 main files, 49 tests, parity maintenance.
Evidence status: S04-10 NOT EXECUTED.
Reversal condition: C-12 or C-13 fails in a way that makes the comparison meaningless, or the team never operates the reactive stack: delete the module.

### 4.16 ADR-016: multi-module Maven and script-driven runtime modes ([ADR-016-multi-module-maven-and-script-driven-runtime-modes.md](adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md))

Stakeholder questions: "Why six modules and 12 shell scripts for a demo?" and "Why no Maven wrapper?"
30-second answer: `core` is shared by both runtimes and the tools, so the business rules exist once; the proto module isolates code generation; the lab tools run in one JVM command. The scripts are the product's operating interface (bash 3.2 compatible, secrets never on a command line, one runtime at a time, fixed ports). No wrapper because binary wrapper files are never fabricated.
Quantified trade-off: 12 scripts, 1,836 lines, of which `lib.sh` is 906; `bash scripts/build.sh` builds once with tests skipped so that a broken test never blocks the lab.
Competing proposal: one module with Maven profiles (less structure, more `if`s in code).
Cost and complexity: environment scrub, pid-file protocol, `run-scenario.sh` that restarts runtimes (items 19 to 21, 27).
Evidence status: C-16 NOT EXECUTED.
Reversal condition: a CI system that already owns builds and starts: then keep the scripts as thin wrappers and drop the pid-file logic.

## 5. Stakeholder question bank

Short answers to the questions people actually ask. Each points to where the full answer lives.

| # | Question | Short answer | Where |
|---|---|---|---|
| 1 | Is gRPC faster than REST? | PREDICTED smaller payloads; latency depends on connection reuse, TLS and the work behind the call; nothing was measured | section 3.1, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) |
| 2 | Why does my ETA call take exactly the deadline I sent? | The budget is the contract; the courier gets `remaining - 50` ms and a 504 follows | ADR-008, S04-05 |
| 3 | Why 502 and 504 for ETA? | Timeout is 504, refused or malformed or non-2xx is 502, so a client can tell slow from broken | ADR-007, S04-12 |
| 4 | What happens to the courier call when I disconnect? | gRPC and WebFlux cancel it; Spring MVC REST does not (item 7) | S04-06, C-09, C-12 |
| 5 | Do virtual threads make the courier faster? | No; they remove the thread pool as the bottleneck, the courier still gets every call | section 3.5, S04-10 |
| 6 | Why is my history page missing an event I just posted? | It appears on the last page; the cursor continues after the sequence number | ADR-006, S04-03 |
| 7 | I posted the same scan twice. Is that a problem? | No: the second answer is 200 with `replayed` true | ADR-014, S04-04 |
| 8 | Can I add a field to the response? | Yes, additively; never rename or retype a listed one | ADR-012, S04-11 |
| 9 | Why was my request with a new field rejected? | The request reader is strict: send documented properties only (item 12) | ADR-012 |
| 10 | Why does the error text differ between runtimes? | Rely on status and code only (item 18) | ADR-007 |
| 11 | Is the TLS here production grade? | No: self-signed, 30 days, loopback; it teaches verification and cost | ADR-011, items 5 and 6 |
| 12 | Can parcels be enumerated? | Yes, ids are sequential and reads are unauthenticated (item 2) | [12-SECURITY.md](12-SECURITY.md) |
| 13 | What does a restart lose? | Courier events (item 1) | S04-12, ADR-002 |
| 14 | How do you know it works? | Statically reviewed; nothing was run; C-01 to C-20 decide it | [17-VERIFICATION.md](17-VERIFICATION.md) |
| 15 | What is the first thing to check when ETA calls are slow? | `GET /lab/stats` courier counters, then `bash scripts/courier.sh stats`, then the thread counters | [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [08-RUNBOOK.md](08-RUNBOOK.md) |
| 16 | Why no retries? | Retries multiply load on a weak dependency; they belong inside a budget, for idempotent calls, with a limit | N12, section 3.6 |
| 17 | Why is the first call after a start slower? | JIT, class loading and the first connection; a measurement must discard a warm-up | item 9, [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| 18 | Does a page size of 100 hurt? | About 11.5 KB of JSON per full page (ESTIMATE); the cap bounds memory and time per call | N9 |
| 19 | Can I send a big body? | No: 16384 bytes, 411 without a length, 413 above | ADR-007, S04-02 |
| 20 | Why is there a lab flag? | The flawed baseline and the counters must never exist in a normal run | ADR-013 |

## 6. Cost and complexity summary

| Decision | New code (lines, counted) | New concepts a newcomer must learn | Operational burden |
|---|---|---|---|
| Two protocols (ADR-003, 004) | `ParcelTrackingGrpcService` 159, `GrpcMapper` 85, `GrpcErrors` 82, proto 85, OpenAPI 760 | Status mapping, trailers, same-result rule | Two contracts, parity job |
| gRPC server (ADR-005) | `GrpcServerLifecycle` 124, module POM | Deadlines, `Context`, graceful shutdown | Versions of grpc-java and protobuf must match |
| Keyset cursors (ADR-006) | `Cursor` in core, 8 tests | Opaque cursor, exclusive continuation | Cursor format is a contract |
| Error model (ADR-007) | `ApiExceptionHandler` 106 and 115, `BodyLimitFilter` 81, `RequestFilters` 139 | Fixed order of checks, stable codes | Two handlers to keep equal |
| Budget (ADR-008) | `DeadlineBudget`, `EtaController` 73 and 59 | Budget, reserve, 504 versus 502 | Tuning the reserve |
| Courier clients (ADR-009) | `CourierClient` 263, `CourierWebClient` 185 | Cancellable futures, pools | Pool settings (reactive) |
| Connection policy (ADR-010) | properties only | Keep-alive, h2c, multiplexing | Idle timeout against the proxy in front |
| TLS (ADR-011) | `TlsConnectorConfig` 85, `tls-setup.sh` 79 | PKCS12, SAN, ALPN | Certificate expiry every 30 days |
| Contracts (ADR-012) | `ContractChecker` 241, two JSON files, `HttpContractSuite` 589 | Tolerant reader, consumer-driven contracts | Keep contracts honest |
| Secrets and lab (ADR-013) | `StartupChecks` 105 and 72, `LabController` 117 and 112 | Environment hygiene | Lab off in every real run |
| Idempotent events (ADR-014) | inside `TrackingService` (358) | Replay versus reuse | Memory growth (keys never expire) |
| WebFlux variant (ADR-015) | 14 main files | Reactor, event loop rules | A second runtime to test |
| Scripts and modules (ADR-016) | 12 scripts 1,836 lines, 6 POMs | Pid files, scrub, bash 3.2 | `reset.sh --yes` is the only destructive command |
| Tests (all) | 53 test files, 330 `@Test` methods | Fake courier, raw sockets, bounded waits | Maven build time |

## 7. Reversal conditions (measurable)

A decision is only defended if you can say what would end it. Thresholds are ILLUSTRATIVE; set the real value from measurements.

| ADR | Decision | Reverse when | Measure | Action |
|---|---|---|---|---|
| 001 | Boot 4, MVC default | C-01 fails, or a library drops Java 21 | First build, dependency tree | Newest stable Boot line; record the fallback |
| 002 | In-memory state | A restart or a second instance must not lose data | Product requirement | Repository port and a database |
| 003 | REST primary | Most traffic is internal service-to-service with measured encoding cost | Encoder share of request time | gRPC primary, REST as projection |
| 004 | gRPC second protocol | No consumer for two quarters, or repeated parity failures | Usage logs, parity job | Remove the adapter |
| 005 | grpc-java without Spring gRPC | C-02 fails, or a supported starter gives the same control | Build, release notes | Switch plugin or starter |
| 006 | Keyset cursors | Deletions appear, or a product need for page N or totals | Product requirement, defect reports | Signed cursors, bounded totals |
| 007 | Uniform error model | Consumers require a standard problem format | Partner requirement | Add keys additively |
| 008 | Budget with 50 ms reserve | 504 latency above budget plus 150 ms, or callers needing above 5 s | p99 of 504 minus the budget | Raise the reserve, or an asynchronous job |
| 009 | JDK client and WebClient | C-09 or C-12 fails | Abort counters in S04-06 | Another client or an explicit close |
| 010 | Reuse policy, h2c on | Connection churn or idle sockets above an agreed share | New connections per second | Tune timeouts, pool clients |
| 011 | Local TLS | Any non-loopback use | Deployment plan | Real certificates and rotation, or a proxy |
| 012 | Additive-only, strict reader | Intolerant partners, frequent request-side evolution | Contract failures | Version, or ignore unknown request fields |
| 013 | Loopback, one token, lab flag | More than one courier organisation, or non-loopback exposure | Deployment plan | Per-courier identity, secret store |
| 014 | Idempotent by eventId | Durable storage appears | Architecture change | Unique constraint |
| 015 | WebFlux variant | The comparison is meaningless, or nobody operates it | C-12, C-13, team review | Delete the module |
| 016 | Modules and scripts | A CI system owns build and start | Pipeline | Thin wrappers |

## 8. Honest gaps: where the defence is thin

One row per known item of [17-VERIFICATION.md](17-VERIFICATION.md) section 8 (the list of `GENERATION_BRIEF.md` section 9). "FIXED" means fixed in the files by a static review round and NOT compiled or run, so it stays unverified until the Mac checks pass. The list has 35 items: 12 FIXED (items 24 to 35) and 23 OPEN (items 1 to 23).

| 17 s8 item | Where | Summary | Status | Defence, alternative and what would change it |
|---|---|---|---|---|
| 1 | whole project | State is in memory; a restart forgets courier events | OPEN | Defence: the week is about the wire (ADR-002) and S04-12 shows the loss on purpose. Alternative: a database. Changes when a restart or a second instance must keep data |
| 2 | read endpoints | Unauthenticated reads, sequential ids, enumerable parcels | OPEN | Defence: loopback lab, fictional data. Alternative: unguessable tracking numbers, rate limits, authentication. Changes with any non-loopback exposure |
| 3 | courier events | One shared token, no per-courier identity or rotation | OPEN | Defence: constant-time compare and a random token per start suffice for a lab (ADR-013). Alternative: per-courier credentials or mTLS. Changes with a second courier organisation |
| 4 | tracking-reactive | No gRPC and no TLS in WebFlux | OPEN | Defence: the comparison targets threading on REST (ADR-015). Alternative: add both. Changes if the comparison must include protocol cost on WebFlux |
| 5 | gRPC | Plaintext only, no reflection, no gRPC TLS or mTLS | OPEN | Defence: scope cut, loopback only; the proto file works with grpcurl. Alternative: TLS on the gRPC port. Changes with any non-loopback gRPC |
| 6 | TLS | Self-signed, 30 days, PEM trust only, no rotation drill | OPEN | Defence: it teaches verification and expiry. Alternative: a local CA. Changes with real use |
| 7 | MVC REST | Client disconnect not propagated to the courier call | OPEN | Defence: shown on purpose next to gRPC and WebFlux (S04-06); the budget bounds the waste. Alternative: async servlet with a disconnect callback. Changes when waste under load is measured above a threshold |
| 8 | lab stats | `distinctRemotePorts` is a proxy for connections | OPEN | Defence: cheap, deterministic, asserted only with a 10 times margin. Alternative: a connection counter in the connector. Changes if S04-07 flakes |
| 9 | microbenchmarks | `serbench`, `connbench`, `grpcbench` are timed loops, not JMH | OPEN | Defence: sizes (bytes) are exact, timings are REPORT ONLY and caveated. Alternative: JMH or a load tool. Changes when a decision depends on a timing |
| 10 | pagination | Cursors stable for appends; list cursor assumes no deletes; no total, no random page | OPEN | Defence: constant cost per page (section 3.7). Alternative: totals and page numbers for small sets. Changes with deletes or a product need |
| 11 | secrets | Token and keystore password visible through `ps eww`, files mode 600 | OPEN | Defence: documented local residual risk (C-17). Alternative: a secret store or a file descriptor handover. Changes on shared machines |
| 12 | strict reader | Unknown request properties rejected, request-side evolution non-additive | OPEN | Defence: finds scanner typos (ADR-012). Alternative: ignore and log unknown properties. Changes if request-side evolution becomes frequent |
| 13 | lab endpoints | `/lab/**` without token, no Host validation, DNS rebinding not mitigated | OPEN | Defence: loopback plus the lab flag, off by default (ADR-013). Alternative: a token and Host allow-list. Changes if a browser is ever used next to the lab |
| 14 | HTTP/2 | h2c needs upgrade or prior knowledge; HTTP/2 limits at defaults | OPEN | Defence: multiplexing is shown, not hardened. Alternative: tune streams and header size. Changes with untrusted HTTP/2 clients |
| 15 | courier-sim | Ignores `X-Deadline-Ms`, no partial responses, resets or TLS | OPEN | Defence: that is what a naive dependency does, and makes the budget necessary. Alternative: a richer fault proxy. Changes when slow bodies must be modelled |
| 16 | tracking-mvc | Tomcat-level rejections use Boot's error body, no `X-Request-Id` | OPEN | Defence: rare inputs, documented, clients key off status. Alternative: an `ErrorController` for `/error`. Changes with the first support case |
| 17 | tracking-mvc | POST to an unknown path is 405 on MVC, 404 on reactive | OPEN | Defence: status differs, the contract suite avoids it. Alternative: a catch-all mapping. Changes if a client depends on 404 |
| 18 | both runtimes | `message` text differs for 401, 405, 413, 503, unknown property | OPEN | Defence: clients rely on status and code only (ADR-007). Alternative: share message constants in core. Changes if messages are shown to users |
| 19 | scripts | `health.sh` checks gRPC with a TCP connect | OPEN | Defence: cheap and dependency-free. Alternative: call `grpc-call`. Changes if a half-open gRPC server misleads an operator |
| 20 | scripts | `run-scenario.sh` cannot pass `--with-tests` to S04-11 | OPEN | Defence: Maven in the loop would slow `all`. Alternative: forward extra arguments. Changes if the unit step becomes routine |
| 21 | scripts | Missing `java`, `mvn` or `keytool` exits 1, not 2; no SKIPPED convention | OPEN | Defence: a missing tool is a setup error. Alternative: exit 2 and SKIPPED. Changes if `all` runs on mixed machines |
| 22 | contract suite | Assumes a fresh fixture; fails after other writes | OPEN | Defence: the runner restarts first; the assumption is documented. Alternative: reset inside the suite. Changes if the suite runs against shared environments |
| 23 | tracking-reactive | Raw-byte parsing accepts UTF-16 and UTF-32 bodies; MVC is strict UTF-8 | OPEN | Defence: harmless for the contract, listed. Alternative: reject non-UTF-8 before parsing. Changes with a security finding |
| 24 | scripts | TLS flag file renamed to `.run/tls-enabled` | FIXED | Fix is static: the name clash between the flag file and the keystore directory is gone, but `stop.sh`, `health.sh` and `start.sh` all read the new name and were not run. Check C-05, C-16 |
| 25 | lab-tools | `grpc-call` accepts identifier-shaped ids so S04-02 reaches the server | FIXED | Other tools stay strict on purpose; one missed code path would hide bad-id cases. Run S04-02 |
| 26 | lab-tools | `GrpcSupport.connect` waits for READY (at most 3 s) before timers | FIXED | Without it a deadline test measured connection set-up. Run S04-06 |
| 27 | scripts | Ambient variables with script names un-exported first; `JAVA_TOOL_OPTIONS` no longer breaks the version parse | FIXED | Depends on bash 3.2 `export -n` semantics. Check C-19, C-16 |
| 28 | tracking-reactive | Dedicated Reactor Netty pool (512, 1024, 10 s, 10 s), disposed | FIXED | The default pool queued 60 calls; values are ASSUMPTIONS to tune. Run S04-10, C-13 |
| 29 | tracking-reactive | Parity with MVC (mapper, stats, 415 for charset, reply id check, 504 on connect timeout, `format=json`, `no-store`) | FIXED | Parity is checked by tests, not proved; the contract suite runs on both. Run `bash scripts/test.sh` |
| 30 | tracking-mvc tests | gRPC deadline test accepts `cancelled + timeouts >= 1`; listener no longer double counts | FIXED | Encodes the 50 ms reserve rule; do not read it as a cancel proof. C-10 |
| 31 | tracking-mvc | Total counter incremented last; tests poll with a bounded wait | FIXED | Reduces flakiness; a slow machine can still exhaust a bounded wait. Run the tests twice |
| 32 | scenarios | S04-10 bound is max(4, CPU cores) instead of 16 | FIXED | Core count is machine dependent by design. S04-10 |
| 33 | core contract suite | POST-on-tracking check sends `{}` with a JSON type; OpenAPI examples match MVC texts; 411/413 before the token check documented | FIXED | The order of checks is part of the contract. C-15 |
| 34 | tracking-reactive tests | Empty `limit=` asserts 200 (default 20) | FIXED | Matches core: empty means absent. `ReactiveValidationTest` |
| 35 | scenarios | `courier.cancelled >= 1` asserted only after an explicit client cancel, never after a deadline | FIXED (as written in S04-06; docs must follow) | Every document must say a deadline ends as a courier timeout, a cancel as `courier.cancelled`. C-10, S04-06 |

Counts at the time of writing: 35 items, 12 FIXED (items 24 to 35; all unverified until the Mac checks pass) and 23 OPEN (items 1 to 23). Re-check [17-VERIFICATION.md](17-VERIFICATION.md) for items appended after this document was written.

## 9. Reversal cost ordering

From cheapest to most expensive to reverse (ESTIMATE): ADR-010 (properties), ADR-008 (properties and one method), ADR-015 (delete a module), ADR-004 (delete an adapter and a module), ADR-011 (delete a connector class), ADR-012 (tests and files), ADR-013 (startup checks and one token), ADR-009 (one class per runtime), ADR-005 (lifecycle and POM), ADR-014 (replay rules), ADR-016 (build layout), ADR-001 (parent line plus framework APIs), ADR-007 (clients key off codes), ADR-006 (client-visible cursors), ADR-002 (cheap to add a store, expensive to get durability semantics right), ADR-003 (every partner). Decisions on the left should be changed quickly on evidence; decisions on the right deserve more design time before they are made.

## 10. Hostile question rehearsal

Practise aloud, 60 seconds each; the pointer shows where the material is.
1. "You have not run any of this. Why should I believe it?" You should not believe it yet; it is reviewed statically, the checks C-01 to C-20 decide it, and 17 section 8 lists 35 items of which 23 are OPEN.
2. "Which protocol is faster?" Section 3.1: PREDICTED smaller payloads for gRPC, latency depends on reuse and TLS; nothing is measured.
3. "Your timeout is 1000 ms, why did the call take 950?" N2 and N3: the courier gets `remaining - 50`, the answer follows at once.
4. "Why do you not retry?" N12 and section 3.6: retries multiply load on a weak dependency.
5. "Your REST handler leaks work when a client leaves." True on MVC (item 7); gRPC and WebFlux cancel. It is shown on purpose in S04-06.
6. "Virtual threads solve it." Section 3.5: they remove the thread pool, not the courier, and not the missing cancellation.
7. "WebFlux is the answer to waiting." Section 3.4: only if everything on the path is nonblocking; measured by S04-10, not argued.
8. "What is your p99?" None is measured; result tables are blank on purpose.
9. "Why a strict request reader?" Item 12: typo detection against the cost of non-additive request evolution.
10. "Your TLS is self-signed." Item 6: it teaches verification; production uses a real chain and rotation.

## 11. Preparing your own defence

1. Pick the decision, write the question a hostile reviewer would ask, and answer it in 30 seconds.
2. Compute one number with its label (an N-style row) and say which assumption it hangs on.
3. Name the competing proposal in its strongest form and the condition under which it wins.
4. List what you have not run and the item numbers in 17 section 8 that apply.
5. State the measurable reversal condition and the action.
6. Rehearse with a partner who has read only the ADR; every question they ask that you cannot answer is a missing line in the ADR or a missing experiment.
