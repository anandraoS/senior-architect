# Week 04 scenario coverage (ParcelPath)

Maps every Week 04 requirement of spec sections 4, 4A, 5, 7 and 7A (A, B, C, D, E) to source, script, test, documentation and execution status. All paths are relative to `week-04/`. Java paths are written `module/package/File.java` and live under `backend/<module>/src/main/java/com/senior/parcelpath/` (module `core` has the packages `core.api`, `core.domain`, `core.deadline`, `core.service`, `core.contract`; `tracking-mvc` has `mvc.*`; `tracking-reactive` has `reactive.*`; `courier-sim` has `courier`; `lab-tools` has `lab`); tests are named explicitly as tests and live under `backend/<module>/src/test/`.
The repository-wide view is [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md); the plan is [../00-foundation/ROADMAP.md](../00-foundation/ROADMAP.md); the spec is [../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md](../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

Status of every row: **GENERATED, NOT EXECUTED.** `generated` means the files exist; it does not mean they compile or work. Nothing was compiled, started or run on the generation machine (no Maven build, no JVM, no curl, no gRPC call, no scenario). The commands that decide the status are the checks C-01 .. C-20 in
[docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) (heading "4. Checks C-01 .. C-20"); known defects and limitations are in its section 8 (cited here as "17 section 8 item N"; 35 items, 12 FIXED by reading (24-35), 23 OPEN (1-23)).
Status vocabulary: `pending` - `generated` - `statically reviewed` - `executed`. Every number in the documents is PREDICTED, ILLUSTRATIVE, an ESTIMATE, an ASSUMPTION or UNVERIFIED; measurement tables are blank. Commands that depend on macOS, the JDK output format, Maven resolution, Spring Boot 4, Tomcat 11, Jackson 3 or grpc-java are marked "verify on the Mac". No document names a benchmark winner (REST versus gRPC, platform threads versus virtual threads versus WebFlux): each states a PREDICTED direction, the reasoning, and when the prediction would be wrong.

Layout note: the spec names a per-week project folder (`04-api-networking`); this repository keeps everything of Week 04 in `week-04/` (same content, different folder name), as in Weeks 01 to 03. Stack: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on platform threads (`mvc-platform`, default) or virtual threads (`mvc-virtual`), a Spring WebFlux variant (`reactive`), grpc-java 1.71.0 with protobuf 3.25.5 (UNVERIFIED, check C-02), Maven multi-module, in-memory state (no database, no Docker), one tracking runtime at a time plus a courier simulator.
Ports, all bound to 127.0.0.1: 20401 REST (HTTP/1.1 and h2c), 20402 gRPC plaintext (mvc runtimes), 20403 REST over TLS (only with `--tls`), 20404 WebFlux REST (reactive runtime), 20405 courier simulator. Fixture: 100 synthetic parcels `PP-000001..PP-000100` (1-30 CREATED, 31-70 IN_TRANSIT, 71-100 DELIVERED), 383 events (30 + 203 + 150), `PP-000050` with 45 events (pages of 20, 20 and 5), couriers `CR-01..CR-05`.

## 1. Spec section 4: Week 04 row

Concepts (spec row 04, `04-api-networking`): client-server, DNS, TCP, TLS, HTTP/1.1 and HTTP/2, REST, gRPC, pagination, contracts.

| Concept | Documented in | Demonstrated by (source or script) | Test | Status |
|---|---|---|---|---|
| Client-server and request flow (filters, controller, service, store) | `docs/03-ARCHITECTURE.md`, `docs/04-CONCEPTS.md`, ADR-001, ADR-016 | `mvc/api/*Controller.java`, `mvc/api/RequestIdFilter.java`, `core/service/TrackingService.java`, `scripts/start.sh` | `RestApiTest`, `ReactiveRestApiTest` | generated, NOT EXECUTED |
| DNS and name resolution (what `localhost` resolves to, IPv4 versus IPv6, why every listener binds 127.0.0.1) | `docs/04-CONCEPTS.md`, `docs/12-SECURITY.md`, ADR-013 | `application.properties` (`server.address=127.0.0.1`), `mvc/config/TlsConnectorConfig.java` (connector address), `lab/Loopback.java` (loopback-only guard of the lab tools) | `SecureDefaultsTest` (loopback test) | generated, NOT EXECUTED (17 section 8 item 8: IPv6 and the port proxy; check C-07 for curl `localhost` on macOS) |
| TCP: connection set-up, keep-alive, ephemeral ports, TIME_WAIT | `docs/04-CONCEPTS.md`, `docs/05-NOTES.md`, `docs/11-PERFORMANCE.md`, ADR-010 | `lab/ConnBenchCommand.java` (`h1-new`, `h1-keepalive`), `mvc/stats/ServiceStats.java` (`distinctRemotePorts`), S04-07 | `ConnectionReuseTest`, `RequestStatsTest`, `ConnBenchHttpTest` | generated, NOT EXECUTED (C-13, C-14; 17 section 8 item 8) |
| TLS: handshake cost and reuse, certificates, trust, protocol versions, ALPN | `docs/04-CONCEPTS.md`, `docs/12-SECURITY.md`, `docs/08-RUNBOOK.md` (heading "8. TLS"), ADR-011 | `mvc/config/TlsConnectorConfig.java`, `scripts/tls-setup.sh`, `lab/PemTrust.java`, S04-08 | `TlsTest` | generated, NOT EXECUTED (C-05, C-06, C-07; 17 section 8 items 5, 6, 11) |
| HTTP/1.1 and HTTP/2 (multiplexing, h2c upgrade, same content across versions) | `docs/04-CONCEPTS.md`, ADR-010 | `application.properties` (`server.http2.enabled`), `lab/ConnBenchCommand.java` (`h2c`), S04-07 | `Http2CleartextTest`, `ConnectionReuseTest` | generated, NOT EXECUTED (C-04; 17 section 8 item 14) |
| REST: resources, status codes, uniform error body, validation, idempotency | `docs/03-ARCHITECTURE.md`, `docs/04-CONCEPTS.md`, ADR-003, ADR-007, ADR-014, `contracts/openapi-v1.yaml` | `mvc/api/TrackingController.java`, `CourierEventController.java`, `ApiExceptionHandler.java`, `BodyLimitFilter.java`, `core/api/RequestValidation.java`, `core/api/ErrorBody.java` | `RestApiTest`, `ValidationTest`, `CourierEventApiTest`, `RequestValidationTest` (11 tests); S04-02, S04-04 | generated, NOT EXECUTED (C-03, C-15; 17 section 8 items 12, 16, 17, 18, 33) |
| gRPC: unary calls, status mapping, deadlines, cancellation, additive proto evolution | `docs/04-CONCEPTS.md`, ADR-004, ADR-005, ADR-008, ADR-012 | `backend/grpc-contract/src/main/proto/parcelpath/v1/parcel_tracking.proto`, `mvc/grpc/ParcelTrackingGrpcService.java`, `GrpcMapper.java`, `GrpcErrors.java`, `mvc/config/GrpcServerLifecycle.java`, `lab/GrpcCallCommand.java`, `scripts/grpc.sh` | `GrpcApiTest`, `GrpcDeadlineAndCancelTest`, `ProtoCompatibilityTest` (8 tests); S04-01, S04-02, S04-06 | generated, NOT EXECUTED (C-02, C-10, C-18; 17 section 8 items 5, 25, 26, 30) |
| Pagination: keyset cursors, stability under appends, opaque and validated | `docs/04-CONCEPTS.md`, ADR-006 | `core/domain/Cursor.java` (`h1:<seq>`, `l1:<id>`), `core/service/TrackingService.java`, S04-03 | `CursorTest` (8), `PaginationApiTest`, `TrackingServiceTest#anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped` | generated, NOT EXECUTED (17 section 8 item 10) |
| Contracts: OpenAPI, proto, consumer-driven contracts, additive-only evolution, tolerant reader versus strict request reader | `docs/04-CONCEPTS.md`, `contracts/README.md`, ADR-012 | `contracts/openapi-v1.yaml`, `consumer-v1-tracking.json`, `consumer-v1-history.json`, `core/contract/ContractChecker.java`, `HttpContractSuite.java`, `lab/ContractCommand.java`, S04-11 | `ContractCheckerTest` (14), `ContractSuiteTest`, `ContractMutationTest` (3), `ProtoCompatibilityTest` | generated, NOT EXECUTED (C-03; 17 section 8 items 12, 22, 33) |
| Deadline budget and timeouts across hops (`max(1, remaining - 50)`, handler wait `timeout + 25`, connect 200 ms) | `docs/04-CONCEPTS.md`, `docs/05-NOTES.md`, ADR-008, ADR-009 | `core/deadline/DeadlineBudget.java`, `mvc/courier/CourierClient.java`, `reactive/courier/CourierWebClient.java`, `mvc/api/EtaController.java` | `DeadlineBudgetTest` (7), `EtaTimeoutTest`, `ReactiveEtaTest`, `UnboundedBaselineTest` | generated, NOT EXECUTED (C-09, C-20; 17 section 8 items 7, 30) |

Mandatory practical scenarios of section 4 (spec: slow upstream, connection reuse, timeout budgets, malformed payload, version compatibility, local TLS, REST vs gRPC benchmark):

| Spec scenario | Scenario id | Script | Flawed baseline (isolated) | Corrected implementation | Doc | Status |
|---|---|---|---|---|---|---|
| slow upstream | S04-05 (and S04-06, S04-10, S04-12) | `scenarios/S04-05.sh` | `start.sh --lab --unbounded-courier --courier-delay-ms 3000` (lab only; refused without `--lab`) | deadline budget: 504 `deadline_exceeded` after about 500 ms | `docs/09-SCENARIOS.md` heading "6. S04-05" | generated, NOT EXECUTED (C-20) |
| connection reuse | S04-07 | `scenarios/S04-07.sh` | `connbench --mode h1-new` (a TCP connection per request) | `h1-keepalive`, `h2c` | heading "8. S04-07" | generated, NOT EXECUTED (C-04, C-13; 17 section 8 item 8) |
| timeout budgets | S04-05, S04-06 | `scenarios/S04-05.sh`, `S04-06.sh` | unbounded courier call; REST client abort on MVC (known defect 7) | budget derived from `X-Deadline-Ms`; gRPC deadline and cancel | headings "6. S04-05", "7. S04-06" | generated, NOT EXECUTED (C-09, C-10, C-11; 17 section 8 items 7, 30, 35) |
| malformed payload | S04-02 | `scenarios/S04-02.sh` | twelve bad REST inputs and four bad gRPC calls | one error envelope, fixed order of checks, no internals | heading "3. S04-02" | generated, NOT EXECUTED (C-03, C-15; 17 section 8 items 16, 18, 25, 33) |
| version compatibility | S04-11 | `scenarios/S04-11.sh` | `contract --mutate` (renames `status` to `state`) | additive-only change, tolerant reader, consumer contracts | heading "12. S04-11" | generated, NOT EXECUTED (17 section 8 items 12, 20, 22) |
| local TLS | S04-08 | `scenarios/S04-08.sh` | curl without trust anchor; plain HTTP to the TLS port | explicit PEM trust, TLS 1.3 and 1.2 only, ALPN | heading "9. S04-08" | generated, NOT EXECUTED (C-05, C-06, C-07) |
| REST vs gRPC benchmark | S04-09 (and S04-01 for equality) | `scenarios/S04-09.sh` | `grpcbench --mode new-channel` (a connection per call) | reused channel, REST keep-alive | headings "2. S04-01", "10. S04-09" | generated, NOT EXECUTED (17 section 8 item 9) |

## 2. Spec section 4A: ParcelPath

| 4A requirement | Source | Script | Test | Documentation | Status |
|---|---|---|---|---|---|
| Business workflow: customers track parcels; the courier updates status; a partner reads tracking through REST or gRPC | `mvc/api/TrackingController.java`, `CourierEventController.java`, `mvc/grpc/ParcelTrackingGrpcService.java`, `core/service/TrackingService.java` | `scripts/health.sh`, `seed.sh`, S04-01, S04-04 | `RestApiTest`, `CourierEventApiTest`, `GrpcApiTest`, `ProtocolParityTest` | `README.md`, `docs/01-REQUIREMENTS.md` (FR-02 .. FR-09, FR-16, FR-17), `docs/03-ARCHITECTURE.md` | generated, NOT EXECUTED |
| Fixture: 100 synthetic parcels; CREATED, IN_TRANSIT, DELIVERED | `core/service/Fixture.java`, `core/domain/ParcelStatus.java`, `TrackingService.reset()` | `scripts/seed.sh`, `POST /lab/reset` (answers `{"status":"reset","parcels":100,"events":383}`), S04-01 (30, 40, 30 counts) | `FixtureTest` (11 tests); `AbstractMvcTest` resets before each test | `docs/01-REQUIREMENTS.md` (FR-01, AC-01), `docs/08-RUNBOOK.md` | generated, NOT EXECUTED |
| Tracking API | `mvc/api/TrackingController.java`, `reactive/api/TrackingController.java`, `core/api/TrackingView.java` | S04-01, S04-02 | `RestApiTest`, `ReactiveRestApiTest` (10) | `contracts/openapi-v1.yaml`, FR-02 | generated, NOT EXECUTED (C-03) |
| Paginated history API (and the parcel list) | `core/service/TrackingService.java`, `core/domain/Cursor.java`, `core/api/HistoryPage.java`, `ParcelPage.java` | S04-03 (45-event walk), S04-01 (`limit=100`) | `PaginationApiTest`, `CursorTest`, `TrackingServiceTest` (38 tests) | ADR-006, FR-03, FR-04, INV-PAGE, AC-02 | generated, NOT EXECUTED (17 section 8 item 10) |
| Same tracking result via REST and gRPC | `mvc/grpc/GrpcMapper.java`, `lab/ParityCommand.java` | S04-01 (`parity` over all 100 parcels), S04-09 | `ProtocolParityTest`, `GrpcApiTest` | ADR-004, FR-17, INV-PARITY, AC-03 | generated, NOT EXECUTED (C-02) |
| Invalid ID and payload rejected | `core/api/RequestValidation.java`, `core/domain/ParcelId.java`, `mvc/api/BodyLimitFilter.java`, `ApiExceptionHandler.java`, `reactive/api/RequestFilters.java`, `mvc/grpc/GrpcErrors.java` | S04-02 (12 REST cases, 4 gRPC calls, leak checks) | `ValidationTest`, `RestApiTest`, `CourierEventApiTest`, `RequestValidationTest`, `ReactiveValidationTest` (14), `ParcelIdTest` (6), `SecureDefaultsTest`, `ReactiveSecureDefaultsTest` (9) | ADR-007, FR-05, FR-10, FR-14, FR-18, INV-NOLEAK, AC-04, AC-15 | generated, NOT EXECUTED (C-03, C-15; 17 section 8 items 16, 17, 18) |
| Courier status update: token, transitions, idempotent `eventId` | `mvc/api/CourierEventController.java`, `core/service/TrackingService.java` (`addEvent`), `core/domain/ParcelStatus.java` | S04-04 (24 assertions) | `CourierEventApiTest`, `TrackingServiceTest` (concurrent same-id and contiguous-seq tests) | ADR-014, ADR-013, FR-06 .. FR-09, INV-ONCE, INV-SEQ, INV-STATUS, AC-05 | generated, NOT EXECUTED (17 section 8 item 3) |
| Delayed courier service triggers a bounded timeout | `core/deadline/DeadlineBudget.java`, `mvc/courier/CourierClient.java`, `reactive/courier/CourierWebClient.java`, `mvc/api/EtaController.java`, `courier/CourierHandlers.java` (the SIMULATED slow downstream) | S04-05 (bounded part and flawed baseline), S04-12 | `EtaTimeoutTest`, `UnboundedBaselineTest`, `DeadlineBudgetTest`, `ReactiveEtaTest` (7), `CourierSimTest` (15) | ADR-008, ADR-009, FR-12, FR-13, FR-26, INV-BOUND, AC-06 | generated, NOT EXECUTED (C-20; 17 section 8 items 7, 15) |
| Deadline propagation and cancellation (gRPC listener, MVC disconnect not propagated, WebFlux cancels) | `mvc/grpc/ParcelTrackingGrpcService.java`, `reactive/api/EtaController.java`, `mvc/api/EtaController.java` | S04-06 | `GrpcDeadlineAndCancelTest`, `RestDisconnectIsNotCancelledTest`, `ReactiveCancellationTest` (2) | ADR-008, FR-19, FR-20, AC-07 | generated, NOT EXECUTED (C-09, C-10, C-11, C-12; 17 section 8 items 7, 30, 35) |
| Compare connection reuse and protocol overhead | `lab/ConnBenchCommand.java`, `GrpcBenchCommand.java`, `SerBenchCommand.java`, `mvc/stats/ServiceStats.java` | S04-07, S04-09 | `ConnectionReuseTest`, `Http2CleartextTest`, `RequestStatsTest`, `SerBenchTest` (3), `ConnBenchHttpTest` (3) | ADR-010, `docs/11-PERFORMANCE.md`, FR-22, AC-08, AC-10 | generated, NOT EXECUTED (C-04, C-13; 17 section 8 items 8, 9) |
| Local TLS | `mvc/config/TlsConnectorConfig.java`, `scripts/tls-setup.sh`, `scripts/start.sh` (`--tls`, `PB_TLS_KEYSTORE_PASSWORD`) | S04-08 | `TlsTest` | ADR-011, FR-21, AC-09, `docs/08-RUNBOOK.md` (TLS set-up and expiry) | generated, NOT EXECUTED (C-05, C-06, C-07; 17 section 8 items 5, 6) |
| Backward-compatible contract tests | `contracts/*`, `core/contract/*`, `lab/ContractCommand.java`, `backend/grpc-contract/.../parcel_tracking.proto` (additive fields `courier_id = 8`, `estimated_delivery = 9`) | S04-11 | `ContractCheckerTest`, `ContractSuiteTest`, `ContractMutationTest`, `ProtoCompatibilityTest` | ADR-012, FR-30, FR-31, AC-12 | generated, NOT EXECUTED (17 section 8 items 12, 20, 22) |
| Courier outage and recovery without restarting the API | `mvc/courier/CourierClient.java` (502 for refused connections), `scripts/courier.sh` | S04-12 | `EtaTimeoutTest`, `CourierSimTest` | FR-13, NFR-13, AC-13, `docs/08-RUNBOOK.md` (courier outage handling) | generated, NOT EXECUTED (C-20; 17 section 8 item 1: a restart loses events) |
| Thread models under a slow dependency (platform, virtual, reactive) | `application.properties` (`spring.threads.virtual.enabled` through `start.sh --runtime mvc-virtual`), `backend/tracking-reactive/*` | S04-10 | `VirtualThreadModeTest`, `ReactiveNonBlockingTest` (1), `ReactiveStatsTest` (6) | ADR-001, ADR-015, ADR-016, FR-23, FR-24, AC-11 | generated, NOT EXECUTED (C-08, C-13, C-20; 17 section 8 items 28, 32) |
| Secure defaults: loopback, token, lab endpoints 404 when off, unsafe baseline refused without lab, generated secrets | `application.properties`, `mvc/config/StartupChecks.java`, `reactive/config/StartupChecks.java`, `mvc/api/LabDisabledController.java`, `scripts/lib.sh`, `scripts/start.sh` | `scripts/start.sh` (new 48-hex token at every start, environment scrub) | `SecureDefaultsTest`, `ReactiveSecureDefaultsTest` | `docs/12-SECURITY.md`, ADR-013, FR-25, FR-26, NFR-01 .. NFR-03, AC-14, AC-24 | generated, NOT EXECUTED (C-17, C-19; 17 section 8 items 2, 3, 11, 13) |
| Observation: `/lab/stats` (runtime, requests, connections, threads, courier, grpc), courier stats, logs, `X-Request-Id` | `mvc/stats/ServiceStats.java`, `reactive/stats/ReactiveStats.java`, `courier/CourierStats.java`, `mvc/api/LabController.java`, `RequestIdFilter.java` | `scripts/health.sh`, `scripts/courier.sh stats`, S04-05 .. S04-07, S04-10 | `RequestStatsTest`, `ReactiveStatsTest`, `CourierSimTest` | `docs/08-RUNBOOK.md` (logs and lab statistics), NFR-10, AC-17 | generated, NOT EXECUTED (17 section 8 items 8, 19, 31) |
| Acceptance tests and scenario scripts | `backend/*/src/test/java/**`, `scenarios/*.sh` | `scripts/test.sh`, `scripts/run-scenario.sh` | 330 declared tests (core 95, grpc-contract 8, tracking-mvc 130, tracking-reactive 49, courier-sim 15, lab-tools 33; counted by reading); S04 scripts carry 158 fixed assertions plus 2 conditional | `docs/10-TESTING.md`, `docs/09-SCENARIOS.md`, AC-21 | generated, NOT EXECUTED (C-01, C-02) |
| Expand technical scenarios into named IDs with preconditions, commands, assertions, recovery, cleanup | `scenarios/S04-01.sh` .. `S04-12.sh` (headers) | `bash scripts/run-scenario.sh list` | scenario assertions | `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Hardware-dependent numbers only after execution | all result tables blank | n/a | n/a | every document marks PREDICTED / ILLUSTRATIVE / ESTIMATE / ASSUMPTION / UNVERIFIED | generated |

## 3. Spec section 5: documentation contract (22 documents, README, ADRs)

Existence of every file is checked by the commands in `docs/17-VERIFICATION.md` (heading "2. Generation checklist (what exists, by reading)"; run them on the Mac). Status of each: generated, NOT EXECUTED.

| Spec item | File | Main source or script evidence it describes |
|---|---|---|
| README | `README.md` | all |
| 01 requirements | `docs/01-REQUIREMENTS.md` | acceptance matrix FR-01 .. FR-32, NFR-01 .. NFR-14, INV-*, AC-01 .. AC-24 |
| 02 setup | `docs/02-SETUP.md` | `scripts/lib.sh`, `build.sh`, `pom.xml`, `env.example` |
| 03 architecture | `docs/03-ARCHITECTURE.md` | `core/*`, `mvc/*`, `reactive/*`, `courier/*`, `lab/*`, `parcel_tracking.proto` |
| 04 concepts | `docs/04-CONCEPTS.md` | whole project |
| 05 notes | `docs/05-NOTES.md` | whole project |
| 06 code walkthrough | `docs/06-CODE-WALKTHROUGH.md`, generated listings `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | every file under `backend/`, `scripts/`, `scenarios/`, `contracts/` |
| 07 configuration | `docs/07-CONFIGURATION.md` | `application.properties` (two modules), `env.example`, `scripts/start.sh`, `scripts/lib.sh` |
| 08 runbook | `docs/08-RUNBOOK.md` | `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `courier.sh`, `tls-setup.sh`, `reset.sh`, `grpc.sh` |
| 09 scenarios | `docs/09-SCENARIOS.md` | `scenarios/S04-01.sh` .. `S04-12.sh` |
| 10 testing | `docs/10-TESTING.md` | `backend/*/src/test/java/**` |
| 11 performance | `docs/11-PERFORMANCE.md` | `lab/ConnBenchCommand.java`, `GrpcBenchCommand.java`, `SerBenchCommand.java`, `SlowLoadCommand.java`, `AbortCommand.java` |
| 12 security | `docs/12-SECURITY.md` | `application.properties`, `StartupChecks.java`, `BodyLimitFilter.java`, `TlsConnectorConfig.java`, scripts |
| 13 questions | `docs/13-QUESTIONS.md` | whole project |
| 14 cloud mapping | `docs/14-CLOUD-MAPPING.md` | [../00-foundation/CLOUD_EQUIVALENCE.md](../00-foundation/CLOUD_EQUIVALENCE.md) |
| 15 leadership | `docs/15-LEADERSHIP.md` | ADRs, `docs/20-INCIDENTS-AND-RCA.md` |
| 16 daily lessons | `docs/16-DAILY-LESSONS.md` | scenarios and scripts |
| 17 verification | `docs/17-VERIFICATION.md` | checks C-01 .. C-20; known defects section 8 (35 items) |
| adr | `docs/adr/README.md`, `ADR-001` .. `ADR-016` | see section 6 |

Also in the folder: `GENERATION_BRIEF.md` (the authoring contract, kept for reproducibility), `env.example`, `pom.xml`, `contracts/`.

## 4. Spec section 7: scenario and code quality rules

| Rule | Where satisfied | Status |
|---|---|---|
| `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh` with documented invocation | `scripts/*.sh` (header comments; `docs/08-RUNBOOK.md`, heading "17. Command cheat sheet") | generated, NOT EXECUTED |
| guarded `reset.sh` (opt-in `--yes`, removes `.run/` only, keeps `target/` and sources) | `scripts/reset.sh` | generated, NOT EXECUTED (AC-19) |
| fail clearly, bounded waits, no sudo, no unrelated files | `scripts/lib.sh` (`die`, `need_cmd`, bounded `wait_ready` of 60 s), `stop.sh` (idempotent, exit 0 always), loopback guard of every lab tool | generated, NOT EXECUTED (17 section 8 items 21, 27) |
| non-default ports, nothing bound beyond loopback | ports 20401 .. 20405 on 127.0.0.1; no Docker | generated, NOT EXECUTED (NFR-01; check C-16 for the `lsof` form on macOS) |
| executable permission commands, macOS-compatible syntax (bash 3.2) | `docs/02-SETUP.md`, `docs/08-RUNBOOK.md` (commands use `bash scripts/x.sh`) | generated, NOT EXECUTED (C-16; NFR-09) |
| curl examples and automated assertions | `docs/09-SCENARIOS.md`, `scripts/lib.sh` assert helpers (`assert_eq`, `assert_ge`, `assert_le`, `assert_contains`, `finish_assertions`), scenario scripts | generated, NOT EXECUTED |
| repeatable from a known state | S04-03 and S04-04 call `POST /lab/reset` first and again at the end; the self-restarting scenarios start a fresh runtime | generated, NOT EXECUTED (17 section 8 items 1, 22) |
| intentionally flawed baseline isolated and clearly marked | `--unbounded-courier` (refused without lab at start-up), the MVC disconnect behaviour of S04-06 (assertions that document known defect 7), `h1-new` and `new-channel` in the benchmarks, `contract --mutate` | `StartupChecks`, `UnboundedBaselineTest`, `SecureDefaultsTest`; generated, NOT EXECUTED (17 section 8 item 7) |
| never expose insecure lab endpoints beyond localhost | `server.address=127.0.0.1`; `/lab/**` answers 404 `not_found` when lab mode is off; `lab/Loopback.java` refuses non-loopback targets | `SecureDefaultsTest`, `ReactiveSecureDefaultsTest`; generated, NOT EXECUTED (17 section 8 item 13: DNS rebinding not mitigated) |
| timeouts and bounded resources for failure injection | courier delay 0..10000 ms, `X-Deadline-Ms` 1..5000, `limit` 1..100, body 16384 bytes, gRPC inbound 65536 bytes, Tomcat threads 1..500, reactive pool 512 and 1024 pending, lab tool request caps | `RequestValidationTest`, `CourierSimTest`, `CliDispatchTest`; generated, NOT EXECUTED |
| acceptance matrix requirement - file - scenario - test - evidence | `docs/01-REQUIREMENTS.md` (acceptance matrix) | generated |
| happy path | `RestApiTest`, `GrpcApiTest`; S04-01 | generated, NOT EXECUTED |
| invalid input | `ValidationTest`, `RequestValidationTest`, `ReactiveValidationTest`, `CursorTest`, `ParcelIdTest`; S04-02; negative catalogue in `docs/10-TESTING.md` | generated, NOT EXECUTED |
| concurrency or contention | `TrackingServiceTest` (concurrent appends and duplicate ids), S04-10 (60 simultaneous callers) | generated, NOT EXECUTED (17 section 8 items 1, 31) |
| dependency failure | the courier simulator is the dependency: S04-05 (slow), S04-12 (down), `EtaTimeoutTest`, `CourierSimTest` | generated, NOT EXECUTED |
| recovery | S04-12 (the ETA recovers without a restart), `seed.sh`, `reset.sh` | generated, NOT EXECUTED |
| duplicate or retry behaviour | S04-04, `CourierEventApiTest`, `TrackingServiceTest#concurrentPostsOfTheSameEventIdAppendExactlyOnce` | generated, NOT EXECUTED |
| operational visibility | `/lab/stats` (six blocks), `courier.sh stats`, `.run/logs/*`, `X-Request-Id`, `/actuator/health` | generated, NOT EXECUTED (17 section 8 items 8, 19) |
| deterministic waits instead of sleeps | tests poll with a bounded `Waits` helper; counters publish the total last | partial (17 section 8 items 30, 31; `docs/10-TESTING.md` flakiness risks) |
| performance separated from correctness | scenarios assert safety properties and generous physical bounds only; timings are REPORT ONLY (NFR-05) | generated |

## 5. Spec section 7A.A: failure-first workflow, per scenario

Each scenario script header carries: ID, title, business impact, prerequisites, working directory, configuration key to change, predicted outcome, diagnostic hypotheses, fix, rollback, cleanup, production adaptation. `docs/09-SCENARIOS.md` adds purpose, how to run, baseline command, fault injection, observation commands, fixed assertions, PREDICTED outcome, diagnostic hypotheses, what a failure teaches, root cause and fix, rollback, production adaptation and a blank result table (sub-headings x.1 .. x.11).
The incident timeline, mitigation and blameless postmortem requirement is met by [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) (all fictional, with a blank template). Assertion counts were read from the scenario scripts and agree with `docs/09-SCENARIOS.md`; automated test counts are in `docs/10-TESTING.md`. SKIPPED is never PASS (no Week 04 scenario uses the SKIPPED convention, 17 section 8 item 21).

| Scenario | Script | `docs/09-SCENARIOS.md` | Assertions in script | Baseline vs fix or reason for none | Automated tests | Status |
|---|---|---|---|---|---|---|
| S04-01 | `scenarios/S04-01.sh` | heading "2. S04-01" | 11 | verification: REST equals gRPC over all 100 parcels | `ProtocolParityTest`, `GrpcApiTest` | generated, NOT EXECUTED |
| S04-02 | `scenarios/S04-02.sh` | heading "3. S04-02" | 32 (12 REST cases x 2, 6 gRPC, 2 leak checks) | the bad inputs are the fault; the exact status and code are the control | `ValidationTest`, `RestApiTest`, `CourierEventApiTest`, `RequestValidationTest` | generated, NOT EXECUTED (17 section 8 items 16, 25, 33) |
| S04-03 | `scenarios/S04-03.sh` | heading "4. S04-03" | 16 | an event appended between pages and a tampered cursor vs the exclusive keyset cursor | `PaginationApiTest`, `CursorTest`, `TrackingServiceTest` | generated, NOT EXECUTED |
| S04-04 | `scenarios/S04-04.sh` | heading "5. S04-04" | 24 | replay, id reuse, impossible transition, wrong token vs idempotency, state machine, token first | `CourierEventApiTest`, `TrackingServiceTest` | generated, NOT EXECUTED |
| S04-05 | `scenarios/S04-05.sh` | heading "6. S04-05" | 12 | `--unbounded-courier` with a 3000 ms courier vs a 500 ms budget (504) | `EtaTimeoutTest`, `UnboundedBaselineTest`, `DeadlineBudgetTest`, `ReactiveEtaTest` | generated, NOT EXECUTED (C-20: no warm-up before the timed requests) |
| S04-06 | `scenarios/S04-06.sh` | heading "7. S04-06" | 7 (two assert known defect 7) | REST client abort on MVC (not propagated) vs gRPC deadline and cancel | `GrpcDeadlineAndCancelTest`, `RestDisconnectIsNotCancelledTest`, `ReactiveCancellationTest` | generated, NOT EXECUTED (C-09, C-10, C-11; 17 section 8 items 7, 30, 35) |
| S04-07 | `scenarios/S04-07.sh` | heading "8. S04-07" | 8 (no conditional assertion; the TLS modes are report only) | `h1-new` vs `h1-keepalive` and `h2c`; timings REPORT ONLY | `ConnectionReuseTest`, `Http2CleartextTest`, `RequestStatsTest` | generated, NOT EXECUTED (C-04, C-13; 17 section 8 item 8) |
| S04-08 | `scenarios/S04-08.sh` | heading "9. S04-08" | 10 fixed plus 1 conditional (TLS 1.1 refusal, only when the local openssl lists `-tls1_1`) | no trust anchor and plain HTTP to the TLS port vs PEM trust and ALPN | `TlsTest` | generated, NOT EXECUTED (C-05, C-06, C-07) |
| S04-09 | `scenarios/S04-09.sh` | heading "10. S04-09" | 9 | `new-channel` vs reused channel vs REST keep-alive; timings REPORT ONLY | `SerBenchTest`, `ProtocolParityTest`, `ProtoCompatibilityTest` | generated, NOT EXECUTED (17 section 8 item 9) |
| S04-10 | `scenarios/S04-10.sh` | heading "11. S04-10" | 9 | 20 platform threads vs virtual threads vs WebFlux under a 500 ms courier; durations REPORT ONLY | `VirtualThreadModeTest`, `ReactiveNonBlockingTest`, `ReactiveStatsTest` | generated, NOT EXECUTED (C-08, C-13, C-20; 17 section 8 items 28, 32) |
| S04-11 | `scenarios/S04-11.sh` | heading "12. S04-11" | 8 fixed plus 1 conditional (`--with-tests`, run directly, 17 section 8 item 20) | `contract --mutate` (rename) vs additive evolution, on two runtimes | `ContractCheckerTest`, `ContractSuiteTest`, `ContractMutationTest`, `ProtoCompatibilityTest` | generated, NOT EXECUTED (17 section 8 items 12, 20, 22) |
| S04-12 | `scenarios/S04-12.sh` | heading "13. S04-12" | 12 (two assert known defect 1) | courier stopped and application restarted vs 502 fast and recovery | `EtaTimeoutTest`, `CourierSimTest` | generated, NOT EXECUTED (C-20; 17 section 8 item 1) |

Total: 158 fixed assertions (11 + 32 + 16 + 24 + 12 + 7 + 8 + 10 + 9 + 9 + 8 + 12) plus 2 conditional. Mapping of runbook-level and diagnostic material: the symptom table and the troubleshooting tree are in `docs/08-RUNBOOK.md`; incident narratives are in `docs/20-INCIDENTS-AND-RCA.md`; neither replaces a run.

Performance-lab recording requirements (7A.A second paragraph) and where each is satisfied:

| Required record | Where | Gap |
|---|---|---|
| warm-up | `connbench` discards 10 warm-up requests (the server still counts them); `serbench` warms up over the same iteration count | S04-05 part A, S04-06, S04-10 and S04-12 have no warm-up request before the timed ones (C-20); repeat each three times |
| dataset | the fixed 100-parcel fixture; `serbench --events N` for the payload size; the courier delay | one dataset shape only |
| concurrency, arrival rate | `slowload --concurrency`, `connbench` (concurrency 1), `grpcbench` (sequential calls) | all closed models; no open arrival-rate generator in Week 04 |
| duration | request counts (`--requests`), not durations | count-bound, not time-bound |
| hardware, resource limits, versions | run header template in `docs/11-PERFORMANCE.md` and `docs/17-VERIFICATION.md` (results template) | to be filled on the Mac |
| repeated runs | method in `docs/11-PERFORMANCE.md` | not automated |
| throughput, p50/p95/p99, error and timeout rates | tool output keys (`p50_ms`, `p95_ms`, `throughput_per_s`, `errors`, `deadline_504`, `client_timeouts`) | the lab tools are simple timed loops, not JMH (17 section 8 item 9); percentile coverage is whatever each tool prints |
| CPU, memory, GC | `top`, `jcmd`, actuator metrics, JFR (by hand; no script) | collected by hand; actuator metric names UNVERIFIED |
| queue depth, dependency metrics | `/lab/stats` (`requests.maxInFlight`, `courier.*`, `threads.*`), `courier.sh stats` (`inFlight`, `maxInFlight`) | in-process counters only |
| before and after under the same workload | S04-05 (bounded vs unbounded), S04-07 (reuse), S04-09 (channel), S04-10 (thread model) | not executed |
| offered load vs completed throughput | `slowload` prints status classes and elapsed time | no sweep |
| coordinated omission and generator saturation | `docs/11-PERFORMANCE.md` (interpretation) | closed models with concurrency 1 or 60 only; the generator JVM shares the laptop with the server |
| start small, ramp within laptop limits | the tools cap their request counts and refuse non-loopback targets | none |
| blank measured-results tables; labelled illustrative examples | every scenario section x.11, `docs/11-PERFORMANCE.md` | none |

## 6. Spec section 7A.B: additional documents and ADRs

| Item | File | Status |
|---|---|---|
| 18 technology comparisons | `docs/18-TECHNOLOGY-COMPARISONS.md` | generated, NOT EXECUTED |
| 19 capacity planning (cross-reference to the Week 15 model) | `docs/19-CAPACITY-PLANNING.md`; [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | generated, NOT EXECUTED |
| 20 incidents and RCA | `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED |
| 21 migration and evolution (additive v1.1 fields, a v2 path) | `docs/21-MIGRATION-AND-EVOLUTION.md` | generated, NOT EXECUTED |
| 22 decision defense | `docs/22-DECISION-DEFENSE.md` | generated, NOT EXECUTED |
| ADR index and decision map | `docs/adr/README.md` | generated |

| ADR | File | Decision grounded in | Evidence or pending experiment | Status |
|---|---|---|---|---|
| ADR-001 | `docs/adr/ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md` | `pom.xml`, `mvc/*` | C-01, C-08; `VirtualThreadModeTest`; S04-10 | generated, NOT EXECUTED |
| ADR-002 | `docs/adr/ADR-002-in-memory-store-no-database.md` | `core/service/TrackingService.java`, `Fixture.java` | `FixtureTest`; S04-12; 17 section 8 item 1 | generated, NOT EXECUTED |
| ADR-003 | `docs/adr/ADR-003-rest-json-primary-contract.md` | `contracts/openapi-v1.yaml`, `mvc/api/*` | C-03; `RestApiTest`; S04-02 | generated, NOT EXECUTED |
| ADR-004 | `docs/adr/ADR-004-grpc-protobuf-second-protocol.md` | `parcel_tracking.proto`, `mvc/grpc/*` | C-02, C-10; `GrpcApiTest`, `ProtocolParityTest`; S04-01, S04-09 | generated, NOT EXECUTED |
| ADR-005 | `docs/adr/ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md` | `backend/grpc-contract/pom.xml`, `GrpcServerLifecycle.java` | C-02; `ProtoCompatibilityTest`; 17 section 8 item 5 | generated, NOT EXECUTED |
| ADR-006 | `docs/adr/ADR-006-keyset-cursor-pagination.md` | `core/domain/Cursor.java`, `TrackingService.java` | `CursorTest`, `PaginationApiTest`; S04-03; item 10 | generated, NOT EXECUTED |
| ADR-007 | `docs/adr/ADR-007-uniform-error-model-and-input-validation.md` | `core/api/RequestValidation.java`, `ErrorBody.java`, `ApiExceptionHandler.java` | C-03, C-15; `ValidationTest`, `RequestValidationTest`; S04-02; items 16, 18, 33 | generated, NOT EXECUTED |
| ADR-008 | `docs/adr/ADR-008-deadline-header-and-timeout-budget.md` | `core/deadline/DeadlineBudget.java`, `EtaController.java`, `CourierClient.java` | C-09, C-10, C-20; `DeadlineBudgetTest`, `EtaTimeoutTest`, `GrpcDeadlineAndCancelTest`; S04-05, S04-06; items 7, 30, 35 | generated, NOT EXECUTED |
| ADR-009 | `docs/adr/ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md` | `mvc/courier/CourierClient.java`, `reactive/courier/CourierWebClient.java` | C-09, C-12; `ReactiveEtaTest`, `ReactiveCancellationTest`; item 28 | generated, NOT EXECUTED |
| ADR-010 | `docs/adr/ADR-010-http2-and-connection-reuse-policy.md` | `application.properties`, `ConnBenchCommand.java` | C-04, C-13, C-14; `ConnectionReuseTest`, `Http2CleartextTest`; S04-07; items 8, 14 | generated, NOT EXECUTED |
| ADR-011 | `docs/adr/ADR-011-local-tls-with-self-signed-keystore.md` | `TlsConnectorConfig.java`, `scripts/tls-setup.sh` | C-05, C-06, C-07; `TlsTest`; S04-08; item 6 | generated, NOT EXECUTED |
| ADR-012 | `docs/adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md` | `contracts/*`, `core/contract/*`, `parcel_tracking.proto` | `ContractCheckerTest`, `ContractMutationTest`, `ProtoCompatibilityTest`; S04-11; items 12, 22 | generated, NOT EXECUTED |
| ADR-013 | `docs/adr/ADR-013-loopback-token-and-lab-endpoints.md` | `application.properties`, `LabDisabledController.java`, `StartupChecks.java`, `scripts/start.sh` | C-17, C-19; `SecureDefaultsTest`, `ReactiveSecureDefaultsTest`; items 2, 3, 11, 13 | generated, NOT EXECUTED |
| ADR-014 | `docs/adr/ADR-014-idempotent-courier-events-by-event-id.md` | `TrackingService.java` (`addEvent`), `CourierEventController.java` | `CourierEventApiTest`, `TrackingServiceTest`; S04-04; INV-ONCE | generated, NOT EXECUTED |
| ADR-015 | `docs/adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md` | `backend/tracking-reactive/*` | C-12, C-13; `ReactiveNonBlockingTest`, `ReactiveCancellationTest`; S04-10; items 4, 23, 28 | generated, NOT EXECUTED |
| ADR-016 | `docs/adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md` | `pom.xml`, `scripts/start.sh`, `scripts/run-scenario.sh` | C-01, C-16; S04-10, S04-11 (restarts) | generated, NOT EXECUTED |

## 7. Spec section 7A.C: Week 04 comparisons and additional scenario assignments

Spec row 04: REST vs gRPC; Spring MVC platform/virtual threads vs WebFlux with a genuinely nonblocking dependency (an HTTP dependency here, no R2DBC); slow downstream, deadlines, cancellation and serialization overhead. The brief fixes the comparison labs below; each has a PREDICTED direction only, never a winner.

| 7A.C requirement | Runnable variant | Script or command | Expected observation doc | Blank results table | Status |
|---|---|---|---|---|---|
| REST vs gRPC: equality of results | the same `TrackingService` behind both adapters | S04-01; `bash scripts/grpc.sh --method GetTracking --parcel PP-000050` | `docs/09-SCENARIOS.md` heading "2. S04-01"; `docs/18-TECHNOLOGY-COMPARISONS.md`; ADR-004 | yes | generated, NOT EXECUTED (C-02) |
| REST vs gRPC: serialization overhead and bytes (JSON, protobuf, gzip) | `serbench --events 20` | S04-09 | heading "10. S04-09"; `docs/11-PERFORMANCE.md` | yes | generated, NOT EXECUTED (17 section 8 item 9; the size ratio is an ESTIMATE) |
| REST vs gRPC: call latency (reused channel versus keep-alive, plus the new-channel baseline) | `grpcbench --mode reuse` and `--mode new-channel`; `connbench --mode h1-keepalive` | S04-09 | heading "10. S04-09" (direction only, no winner) | yes | generated, NOT EXECUTED |
| Connection reuse: new connection per request vs keep-alive vs HTTP/2 (and the TLS variants) | `connbench --mode` with each of `h1-new`, `h1-keepalive`, `h2c`, `tls-h1-new`, `tls-h1`, `tls-h2` | S04-07, S04-08 | headings "8. S04-07", "9. S04-08"; ADR-010 | yes | generated, NOT EXECUTED (C-04, C-05, C-13) |
| Spring MVC platform threads vs virtual threads vs WebFlux under a slow nonblocking-capable dependency | `start.sh --runtime` with each of `mvc-platform`, `mvc-virtual`, `reactive`, with `--courier-delay-ms 500` | S04-10 | heading "11. S04-10"; `docs/18-TECHNOLOGY-COMPARISONS.md`; ADR-001, ADR-015 | yes | generated, NOT EXECUTED (C-08, C-13, C-20; the reactive dependency is an HTTP call through WebClient, not R2DBC) |
| Slow downstream: bounded versus unbounded wait | `--unbounded-courier` (lab only) vs the deadline budget | S04-05 | heading "6. S04-05"; ADR-008 | yes | generated, NOT EXECUTED (C-20) |
| Deadlines and cancellation (gRPC listener, MVC disconnect not propagated, WebFlux cancel) | `grpc-call --deadline-ms` and `--cancel-after-ms`; `abort` tool | S04-06 | heading "7. S04-06"; ADR-008 | yes | generated, NOT EXECUTED (C-09, C-10, C-11, C-12; 17 section 8 items 7, 35) |
| Courier outage: refused (502) versus timeout (504) and recovery | `courier.sh stop` and `start` | S04-12 | heading "13. S04-12" | yes | generated, NOT EXECUTED |
| Backward-compatible evolution (additive proto fields 8 and 9, tolerant reader) vs a rename | `contract` and `contract --mutate`; `ProtoCompatibilityTest` | S04-11 | heading "12. S04-11"; ADR-012 | yes | generated, NOT EXECUTED (17 section 8 items 12, 22) |
| independent variants, own start/stop/test path; one runtime at a time | runtimes selected by `start.sh --runtime`; `--tls`, `--lab`, `--unbounded-courier`, `--courier-delay-ms`, `--tomcat-threads`, `--grpc-off` are flags; modules tested separately with `bash scripts/test.sh --module NAME` | `bash scripts/run-scenario.sh all` (PASS, FAIL and SKIPPED table) | `docs/09-SCENARIOS.md` heading "14. Running order, time budget and dependencies" | n/a | generated, NOT EXECUTED (ADR-016) |

## 8. Spec section 7A.D (million-user laboratory)

Applicability decided in `GENERATION_BRIEF.md` section 8 (the spec lists the million-user laboratory for specific weeks and Week 04 is not one of them; the weeks that host the full items are cross-referenced below). Everything here is a local, small-scale demonstration of the mechanism on one laptop; no million-user claim is made and no number is measured.

| 7A.D item | Applies to Week 04? | Evidence (document, scenario, load profile) | Status |
|---|---|---|---|
| 1 uncached reads exhaust connections; platform vs virtual threads | in miniature: yes (the thread-model comparison under a slow dependency; virtual threads do not add capacity to the dependency) | S04-10; `docs/11-PERFORMANCE.md`; `docs/19-CAPACITY-PLANNING.md` (Little's law for the Tomcat pool); ADR-001, ADR-015 | generated, NOT EXECUTED; the full item is hosted in Week 02 (cross-reference) |
| 2 slow query, lock contention, hold time, transaction scope | no | no database in Week 04 (ADR-002); hosted in Week 03 | n/a, reason recorded |
| 3 bounded admission, deadlines, cancellation, load shedding | in miniature: yes (deadline budget, cancellation, bounded pools; there is no load shedding beyond the 503 of the container limits) | S04-05, S04-06, S04-10, S04-12; ADR-008; `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED; the full item is cross-referenced to Week 15 |
| 4 caches, stampede, hot key | no | no cache in Week 04; `Cache-Control: no-store` is set on list, ETA and tracking responses; hosted in Week 13 | n/a, reason recorded |
| 5 connection budget across replicas (arithmetic only) | partly: connection reuse arithmetic (connections per client and per runtime) | S04-07; `docs/19-CAPACITY-PLANNING.md`; [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | generated; arithmetic only, no replica is run |
| 6 broker backlog (Kafka, RabbitMQ) | no | no broker in Week 04; hosted in Weeks 11 and 15 | n/a, reason recorded |
| 7 ten buyers and three phones | no | no stock or hot-row analogue in Week 04 (courier events are per parcel under a per-parcel lock; `TrackingServiceTest` covers concurrent appends); hosted in Weeks 03 and 15 | n/a, reason recorded |
| 8 JVM heap, CPU, thread exhaustion, retry storm, downstream outage, cascading failure | partly: thread exhaustion by a slow dependency and the downstream outage | S04-05 (unbounded baseline), S04-10, S04-12; `docs/20-INCIDENTS-AND-RCA.md`; heap and CPU exhaustion are hosted in Weeks 01, 12 and 15; there is no retry storm because the client never retries | generated, NOT EXECUTED |
| full capacity model (capacity spreadsheet and SLO example) | no, cross-reference only | `docs/19-CAPACITY-PLANNING.md` links to [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md); hosted in Week 15 | n/a, reason recorded |

Load profiles defined in `docs/11-PERFORMANCE.md`: the lab tool commands (`connbench`, `grpcbench`, `serbench`, `slowload`, `abort`) with their request caps; `slowload` at 60 requests and concurrency 60 is the largest local load. The spec's other profiles (cache cold start, hot account) belong to other weeks.

## 9. Spec section 7A.E: completion gates

| Gate | Week 04 evidence | Status |
|---|---|---|
| every comparison variant, scenario ID, ADR, migration drill, load profile and the five additional documents are in the manifest and catalogue | the root manifest and catalogue are maintained outside this folder: [../00-foundation/ARCHITECTURE_CATALOG.md](../00-foundation/ARCHITECTURE_CATALOG.md), [../00-foundation/GENERATION_MANIFEST.md](../00-foundation/GENERATION_MANIFEST.md), [../00-foundation/PROGRESS.md](../00-foundation/PROGRESS.md) | to be reconciled by the repository owner |
| root `SCENARIO_COVERAGE.md` maps requirements to project, source, script, test, documentation, status | [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md) links here | generated |
| six daily lessons integrating the new labs, core 90-minute work separated from optional | `docs/16-DAILY-LESSONS.md` | generated, NOT EXECUTED |
| mandatory artefacts generated and statically checked for consistency | this file and `docs/17-VERIFICATION.md` (heading "2. Generation checklist (what exists, by reading)") | statically reviewed by reading only |
| execution, measured performance and learning mastery are separate statuses | all documents: NOT EXECUTED; result tables blank | pending |

## 10. Business-case checklist (spec 4A Week 04 and 7A.C row 04)

One row per business-case item of the ParcelPath brief. Status of every row: GENERATED, NOT EXECUTED. The "Evidence on the Mac" column names the command that would turn the row from `generated` into `executed`; no row has been run. A single scenario run (`bash scripts/run-scenario.sh S04-nn`, working directory `week-04`) needs the right runtime already running for the DEPENDENT scenarios (S04-01, S04-02, S04-06, S04-09 on an mvc runtime; S04-03, S04-04, S04-07 on any runtime with lab; S04-01, S04-03, S04-04, S04-06, S04-07 need `bash scripts/start.sh --lab`) and exits 2 with nothing asserted otherwise;
the SELF-RESTARTING scenarios (S04-05, S04-08, S04-10, S04-12; S04-11 after a lab runtime is up) start the runtime themselves. `bash scripts/run-scenario.sh all` prepares each scenario and prints a PASS, FAIL or SKIPPED table (verify on the Mac).

| # | Business-case item | Scenario | Source | Test | Doc | Evidence on the Mac (verify on the Mac) | Status |
|---|---|---|---|---|---|---|---|
| 1 | 100 synthetic parcels in three statuses (30 CREATED, 40 IN_TRANSIT, 30 DELIVERED), 383 events | S04-01 | `core/service/Fixture.java`, `TrackingService.reset()` | `FixtureTest` | `docs/01-REQUIREMENTS.md` AC-01 | `bash scripts/run-scenario.sh S04-01`; `bash scripts/seed.sh` | GENERATED, NOT EXECUTED |
| 2 | A customer reads tracking (status, origin, destination, last event, ETA, courier) | S04-01, S04-02 | `TrackingController.java`, `TrackingView.java` | `RestApiTest` | FR-02, AC-03 | `curl http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking` | GENERATED, NOT EXECUTED |
| 3 | A partner pages through a 45-event history without gaps or duplicates | S04-03 | `Cursor.java`, `TrackingService.java` | `PaginationApiTest`, `CursorTest` | FR-03, INV-PAGE, AC-02; ADR-006 | S04-03 | GENERATED, NOT EXECUTED |
| 4 | A partner reads the same result through REST or gRPC | S04-01, S04-09 | `GrpcMapper.java`, `ParityCommand.java` | `ProtocolParityTest`, `GrpcApiTest` | FR-17, INV-PARITY; ADR-004 | S04-01; check C-02 | GENERATED, NOT EXECUTED |
| 5 | Invalid ids, cursors, statuses, deadlines and payloads are rejected with a stable error code and no internals | S04-02 | `RequestValidation.java`, `BodyLimitFilter.java`, `ApiExceptionHandler.java`, `GrpcErrors.java` | `ValidationTest`, `RequestValidationTest`, `SecureDefaultsTest` | FR-05, FR-10, FR-14, AC-04; ADR-007 | S04-02; checks C-03, C-15 | GENERATED, NOT EXECUTED (17 section 8 items 16, 18) |
| 6 | The courier updates status; replays are idempotent; impossible moves and wrong tokens are refused | S04-04 | `CourierEventController.java`, `TrackingService.java` | `CourierEventApiTest`, `TrackingServiceTest` | FR-06 .. FR-09, INV-ONCE, AC-05; ADR-014 | S04-04 | GENERATED, NOT EXECUTED (17 section 8 item 3) |
| 7 | A delayed courier service triggers a bounded timeout (504) while tracking keeps working; the unbounded baseline hangs | S04-05 | `DeadlineBudget.java`, `CourierClient.java`, `EtaController.java` | `EtaTimeoutTest`, `UnboundedBaselineTest`, `DeadlineBudgetTest` | FR-12, FR-13, FR-26, INV-BOUND, AC-06; ADR-008 | S04-05; check C-20 | GENERATED, NOT EXECUTED |
| 8 | A caller's deadline and cancellation reach the courier call on gRPC; the MVC REST disconnect does not (known defect 7) | S04-06 | `ParcelTrackingGrpcService.java`, `CourierClient.java` | `GrpcDeadlineAndCancelTest`, `RestDisconnectIsNotCancelledTest`, `ReactiveCancellationTest` | FR-19, FR-20, AC-07 | S04-06; checks C-09, C-10, C-11 | GENERATED, NOT EXECUTED (17 section 8 items 7, 35) |
| 9 | Connection reuse: new connection per request vs keep-alive vs HTTP/2 | S04-07 | `ConnBenchCommand.java`, `ServiceStats.java` | `ConnectionReuseTest`, `Http2CleartextTest`, `RequestStatsTest` | FR-22, AC-08; ADR-010 | S04-07; checks C-04, C-13 | GENERATED, NOT EXECUTED (17 section 8 item 8) |
| 10 | Local TLS with a self-signed keystore, TLS 1.3 and 1.2 only, ALPN `h2`, trust only through the PEM | S04-08 | `TlsConnectorConfig.java`, `tls-setup.sh` | `TlsTest` | FR-21, AC-09; ADR-011 | `bash scripts/tls-setup.sh`, then S04-08; checks C-05, C-06, C-07 | GENERATED, NOT EXECUTED |
| 11 | REST vs gRPC payload size and overhead | S04-09 | `SerBenchCommand.java`, `GrpcBenchCommand.java` | `SerBenchTest` | AC-10; `docs/11-PERFORMANCE.md` | S04-09 | GENERATED, NOT EXECUTED (17 section 8 item 9) |
| 12 | Platform threads vs virtual threads vs WebFlux under a slow dependency | S04-10 | `start.sh --runtime`, `backend/tracking-reactive/*` | `VirtualThreadModeTest`, `ReactiveNonBlockingTest` | FR-23, FR-24, AC-11; ADR-001, ADR-015 | S04-10; checks C-08, C-13, C-20 | GENERATED, NOT EXECUTED |
| 13 | Backward-compatible contract evolution: additive fields accepted, a rename detected | S04-11 | `ContractChecker.java`, `HttpContractSuite.java`, `ContractCommand.java` | `ContractCheckerTest`, `ContractSuiteTest`, `ContractMutationTest`, `ProtoCompatibilityTest` | FR-30, FR-31, AC-12; ADR-012 | S04-11 | GENERATED, NOT EXECUTED (17 section 8 items 12, 20, 22) |
| 14 | Courier outage gives a fast 502 and recovers without restarting the API; an application restart loses events | S04-12 | `CourierClient.java`, `courier.sh` | `EtaTimeoutTest`, `CourierSimTest` | FR-13, NFR-13, AC-13; ADR-002 | S04-12 | GENERATED, NOT EXECUTED (17 section 8 item 1) |
| 15 | Secure defaults: loopback, generated token, lab endpoints 404 when off, no secret on a command line | all scenarios (via `start.sh`) | `StartupChecks.java`, `LabDisabledController.java`, `scripts/lib.sh` | `SecureDefaultsTest`, `ReactiveSecureDefaultsTest` | NFR-01 .. NFR-03, AC-14, AC-24; ADR-013 | checks C-17, C-19 | GENERATED, NOT EXECUTED (17 section 8 items 2, 3, 11, 13) |

## 11. Open items (coverage gaps found while mapping)

| Gap | Impact on coverage | Reference |
|---|---|---|
| nothing was compiled, started or run | every row is `generated`; Boot 4, Spring 7, Tomcat 11, Jackson 3 and grpc-java behaviour are UNVERIFIED | 17 section 8 items listed in section 8.1 of the verification document; C-01, C-02, C-03 |
| the cancellation story depends on the JDK `HttpClient` closing the exchange when its future is cancelled and on the simulator noticing a failed write | the two `aborted >= 1` assertions of S04-06 and the `courier.cancelled` counter rest on reading | C-09, C-10, C-11; 17 section 8 items 7, 30, 35 |
| the connection counter is a proxy (`distinctRemotePorts`), and the 10 warm-up requests of `connbench` are counted by the server | S04-07's ratio assertion (10 times) could flake if ports are reused; the PREDICTED counts are about 110 for `h1-new` and 1 or 2 for keep-alive | 17 section 8 item 8; C-13 |
| the scenario header of S04-07 predicts "about 100" and "1 or 2" connections, while the reading of the tool gives about 110 and 2 | documentation shows the reading; the script's header is not edited | `docs/09-SCENARIOS.md` heading "8. S04-07" |
| S04-05 part A, S04-06 and S04-12 step 2 have no warm-up before a timed bound | a cold first request can break the 500 ms or 1000 ms bound; repeat before believing a failure | C-20 |
| the S04-05 header says to check `/lab/config` for "unboundedCourier"; the keys are `courier.unbounded` in `/lab/config` and `runtime.unboundedCourier` in `/lab/stats` | diagnosis text only; documents use the real keys | `docs/09-SCENARIOS.md` heading "6. S04-05" |
| S04-11 does not reset the fixture before `HttpContractSuite` runs | the suite fails after other writes unless a restart or `POST /lab/reset` came first | 17 section 8 item 22 |
| S04-11 `--with-tests` cannot be passed through `run-scenario.sh` | the conditional assertion is reachable only by running the script directly | 17 section 8 item 20 |
| no scenario uses the SKIPPED convention | a missing tool exits 1, not 2 or SKIPPED | 17 section 8 item 21 |
| S04-06 and S04-12 assert two known defects (7 and 1) | a future fix makes these assertions fail on purpose and they must be inverted together with the register | 17 section 8 items 1, 7 |
| MVC and reactive error `message` texts differ; Tomcat-level rejections bypass the contract body; a POST to an unknown path is 405 on MVC | clients must rely on status and `error` only | 17 section 8 items 16, 17, 18 |
| the reactive variant has no gRPC and no TLS | S04-01, S04-02 (gRPC part), S04-06, S04-08, S04-09 need an mvc runtime | 17 section 8 item 4 |
| the lab endpoints have no token and the Host header is not validated | lab mode is for loopback only | 17 section 8 item 13; `docs/12-SECURITY.md` |
| load tools are simple timed loops, not JMH, and are closed models | latency numbers are indicative after execution only | 17 section 8 item 9 |
| the courier token and the keystore password are visible to the same OS user through `ps eww` | acceptable for a local lab only | 17 section 8 item 11; C-17 |
| every number is a prediction | no row can move past `generated` before the Mac runs | `docs/17-VERIFICATION.md` heading "5. Ordered commands for the Mac" |
