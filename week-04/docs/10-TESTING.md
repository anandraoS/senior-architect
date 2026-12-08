# 10 - Testing

Status: GENERATED / NOT EXECUTED. The tests below were written and counted by reading the files; none was compiled or run. Every Surefire figure in this document is a PREDICTION until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) (check IDs C-01 to C-20) are executed on the Mac. Defects and limitations are cited as "17 section 8 item N". The inventory (330 declared `@Test` methods in 40 test classes, 53 test files in total) was recounted from `backend/*/src/test` by reading each file, not copied from the design brief: a plain `grep` for the text `@Test` can print more than 330 when a comment mentions the annotation, and the pattern `@Test\b` agrees with the reading below (0 differences found, see section 2.1). No test uses `@ParameterizedTest`, `@RepeatedTest`, `@Disabled`, `@Nested` or assumptions: the number of declared methods is the number of PREDICTED executions, and nothing in the suite is skipped.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md) (acceptance matrix), [09-SCENARIOS.md](09-SCENARIOS.md) (scripted assertions S04-01 to S04-12), [11-PERFORMANCE.md](11-PERFORMANCE.md) (experiments, deliberately separate from tests), [12-SECURITY.md](12-SECURITY.md) (controls that tests cover), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md) (generated listing of every test file), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [adr/ADR-003-rest-json-primary-contract.md](adr/ADR-003-rest-json-primary-contract.md), [adr/ADR-004-grpc-protobuf-second-protocol.md](adr/ADR-004-grpc-protobuf-second-protocol.md), [adr/ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md), [adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md](adr/ADR-012-additive-only-evolution-with-consumer-contract-tests.md), [adr/ADR-014-idempotent-courier-events-by-event-id.md](adr/ADR-014-idempotent-courier-events-by-event-id.md), [adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md](adr/ADR-015-webflux-variant-for-nonblocking-courier-dependency.md), [adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md](adr/ADR-016-multi-module-maven-and-script-driven-runtime-modes.md).

## 1. Test strategy

| Layer | What it proves | Where | Needs a server | Needs the courier simulator |
|---|---|---|---|---|
| Unit, no Spring (domain rules) | tracking number format, opaque keyset cursors, request parameter rules, the deadline budget arithmetic, the deterministic fixture (30/40/30 parcels, 383 events, PP-000050 with 45), every business rule of `TrackingService` including idempotency and two 16-thread races | `backend/core` (7 classes, 95 tests) | no | no |
| Unit, generated code (schema evolution) | the protobuf file keeps its field numbers, an old reader tolerates the v1.1 fields 8 and 9, unknown fields and enum numbers do not break parsing | `backend/grpc-contract` (1 class, 8 tests) | no | no |
| Consumer-driven contract checker | the checker passes tolerant responses, detects a removed, renamed or wrongly typed field and never throws | `ContractCheckerTest` (core), `ContractSuiteTest` and `ReactiveRestApiTest` (against a running runtime), `ContractMutationTest` (lab-tools) | the last three: in-process | no (fake courier) |
| Integration, REST over a real socket (MVC) | every REST behaviour of the contract: routes, errors, order of checks, body limits, request ids, pagination, courier events, ETA deadline budget, statistics, secure defaults | `backend/tracking-mvc` (17 classes, 130 tests) | in-process (`RANDOM_PORT`, loopback) | a JDK `HttpServer` fake on an ephemeral port |
| Integration, gRPC over a real channel | the three RPCs, status mapping, the `error-code` trailer, deadline, cancellation, message size limit | `GrpcApiTest`, `GrpcDeadlineAndCancelTest`, `ProtocolParityTest` | in-process (gRPC port 0) | fake |
| Integration, WebFlux | the same REST contract on the reactive runtime, non-blocking behaviour, cancellation on client disconnect, the reactive secure defaults | `backend/tracking-reactive` (7 classes, 49 tests) | in-process | fake |
| Protocol and transport | TLS 1.3 and 1.2 with a self-signed certificate, ALPN, cleartext HTTP/2 request, keep-alive versus `Connection: close`, virtual-thread mode | `TlsTest`, `Http2CleartextTest`, `ConnectionReuseTest`, `VirtualThreadModeTest` | in-process | fake |
| Tool tests | the lab tools parse arguments, refuse non-loopback targets, print `key=value` lines and end with `result=done`; the simulator behaves as specified | `backend/courier-sim` (15), `backend/lab-tools` (33) | in-test JDK servers | in-test |
| Scripted assertions (scenario level) | the same behaviour over a real process boundary with the real scripts and jars | `scenarios/S04-NN.sh` ([09-SCENARIOS.md](09-SCENARIOS.md)): 158 fixed assertions plus 2 conditional, counted from the headers | yes | yes |
| Performance | not tests: separate experiments ([11-PERFORMANCE.md](11-PERFORMANCE.md)) | lab tools `connbench`, `grpcbench`, `serbench`, `slowload`, `abort` | yes | yes |

Rules honoured (brief section 2.5): JUnit Jupiter plain assertions, `java.net.http.HttpClient`, raw sockets where a restricted header or a chunked body must be sent, the grpc-java channel for gRPC, and a JDK `HttpServer` as the fake courier. No Mockito, no `MockMvc`, no `WebTestClient`, no `TestRestTemplate`: Spring Boot 4 test support moved between releases and is not assumed, so the tests keep their own small `HttpSupport`, `RawHttp`, `Json`, `Asserts` and `Waits` helpers. The code under test is the production code over a real socket, never a stub of it.

Rules about time: no test asserts a throughput or a latency percentile. Wall-clock assertions exist only to prove that a bound exists (a 504 arrives well before the slow courier answers, a tracking call is fast while an ETA call is stuck); each has a wide tolerance (section 7). Asynchronous effects with no completion signal (a cancellation reaching the courier, a counter published by another thread) are awaited by `Waits.until`, a poll every 50 ms with a hard upper bound (usually 3 s) and a failure text, never by a fixed sleep; the only plain sleeps are the two that ARE the thing under test (`RestDisconnectIsNotCancelledTest` waits until 1500 ms after the request so that an abort, if it existed, would have happened; the lab-tools `SlowLoadTest` fake sleeps to simulate a slow courier).

Honest scope: the tests prove behaviour that the assertions name. They do not prove performance, behaviour under a real network, behaviour on a second instance, anything about the shell scripts themselves (no test runs a script), or any behaviour that depends on a Spring Boot 4, Tomcat 11, Jackson 3 or grpc-java detail that was not checked (checks C-01 to C-20 list them).

## 2. Inventory and count

### 2.1 Recount against the design numbers

I recounted every class by reading its `@Test` annotations and compared with the numbers of the generation brief. They agree class by class.

| Module | Classes with tests | Declared `@Test` | Brief | Difference |
|---|---|---|---|---|
| `backend/core` | 7 | 95 (6 + 8 + 11 + 38 + 11 + 7 + 14) | 95 | none |
| `backend/grpc-contract` | 1 | 8 | 8 | none |
| `backend/tracking-mvc` | 17 | 130 (2 + 6 + 23 + 10 + 11 + 4 + 2 + 5 + 4 + 10 + 17 + 1 + 7 + 9 + 4 + 11 + 4) | 130 | none |
| `backend/tracking-reactive` | 7 | 49 (2 + 7 + 1 + 10 + 9 + 6 + 14) | 49 | none |
| `backend/courier-sim` | 1 | 15 | 15 | none |
| `backend/lab-tools` | 7 | 33 (7 + 7 + 3 + 3 + 6 + 3 + 4) | 33 | none |
| Total | 40 | 330 | 330 | none |

Scenario assertion counts (from the `# Assertions` header of each file and, where the file uses a helper, from the code): S04-01 11, S04-02 32 (12 REST cases x 2 through `check_rest`, 6 gRPC, 2 leak checks), S04-03 16, S04-04 24, S04-05 12, S04-06 7, S04-07 8, S04-08 10 plus 1 conditional, S04-09 9, S04-10 9, S04-11 8 plus 1 conditional, S04-12 12. Total 158 fixed plus 2 conditional. One difference from the shared generation notes: S04-07 declares 8 assertions and no conditional one (the notes said "8 plus 1 conditional"); the conditional assertions are S04-08 (the TLS 1.1 handshake, only when the local `openssl` accepts `-tls1_1`) and S04-11 (the core unit tests, only with `--with-tests`).

Support files without tests (they are not counted): `tracking-mvc/support`: `AbstractMvcTest`, `Asserts`, `FakeCourier`, `HttpSupport`, `Json`, `RawHttp`, `StandaloneApp`, `Waits` (8); `tracking-reactive/support`: `AbstractReactiveTest`, `FakeCourier`, `HttpSupport`, `RawHttp` (4); `lab-tools`: `LabTestSupport` (1). That is 40 + 13 = 53 test files. The production class `HttpContractSuite` (in `core/src/main`, not in `src/test`) is shared by both runtimes and by the lab tool `contract`; see section 5.

### 2.2 Class inventory

`@Timeout` is per test method, in seconds. "Context" says which Spring application context the class uses (PREDICTED from the annotations).

| # | Class (module) | Layer | Context | `@Timeout` | `@Test` |
|---|---|---|---|---|---|
| 1 | `ParcelIdTest` (core) | unit | none | none | 6 |
| 2 | `CursorTest` (core) | unit | none | none | 8 |
| 3 | `FixtureTest` (core) | unit | none | none | 11 |
| 4 | `TrackingServiceTest` (core) | unit with two thread races | none | none | 38 |
| 5 | `RequestValidationTest` (core) | unit | none | none | 11 |
| 6 | `DeadlineBudgetTest` (core) | unit, monotonic clock | none | none | 7 |
| 7 | `ContractCheckerTest` (core) | unit | none | none | 14 |
| 8 | `ProtoCompatibilityTest` (grpc-contract) | unit on generated classes | none | none | 8 |
| 9 | `ConnectionReuseTest` (tracking-mvc) | transport | shared default | 120 | 2 |
| 10 | `ContractSuiteTest` (tracking-mvc) | contract | shared default | 120 | 6 |
| 11 | `CourierEventApiTest` (tracking-mvc) | REST integration | shared default | 120 | 23 |
| 12 | `EtaTimeoutTest` (tracking-mvc) | REST integration, deadline | shared default; one extra full context | 120 | 10 |
| 13 | `GrpcApiTest` (tracking-mvc) | gRPC integration | shared default | 120 | 11 |
| 14 | `GrpcDeadlineAndCancelTest` (tracking-mvc) | gRPC deadline and cancellation | shared default | 120 | 4 |
| 15 | `Http2CleartextTest` (tracking-mvc) | transport | shared default | 120 | 2 |
| 16 | `PaginationApiTest` (tracking-mvc) | REST integration | shared default | 120 | 5 |
| 17 | `ProtocolParityTest` (tracking-mvc) | REST versus gRPC parity | shared default | 120 | 4 |
| 18 | `RequestStatsTest` (tracking-mvc) | lab statistics | shared default | 120 | 10 |
| 19 | `RestApiTest` (tracking-mvc) | REST integration | shared default | 120 | 17 |
| 20 | `RestDisconnectIsNotCancelledTest` (tracking-mvc) | limitation pinned (item 7) | shared default | 120 | 1 |
| 21 | `SecureDefaultsTest` (tracking-mvc) | secure defaults | own (lab OFF), `@DirtiesContext(AFTER_CLASS)`; two extra contexts | 120 | 7 |
| 22 | `TlsTest` (tracking-mvc) | TLS | own (TLS on, port 0), `@DirtiesContext(AFTER_CLASS)` | 120 | 9 |
| 23 | `UnboundedBaselineTest` (tracking-mvc) | flawed baseline (lab) | own (unbounded courier), `@DirtiesContext(AFTER_CLASS)`; two extra contexts | 120 | 4 |
| 24 | `ValidationTest` (tracking-mvc) | REST validation | shared default | 120 | 11 |
| 25 | `VirtualThreadModeTest` (tracking-mvc) | virtual threads | own (`spring.threads.virtual.enabled=true`), `@DirtiesContext(AFTER_CLASS)` | 120 | 4 |
| 26 | `ReactiveCancellationTest` (tracking-reactive) | cancellation | shared reactive (lab ON) | none | 2 |
| 27 | `ReactiveEtaTest` (tracking-reactive) | deadline, ETA | shared reactive (lab ON) | none | 7 |
| 28 | `ReactiveNonBlockingTest` (tracking-reactive) | non-blocking proof | shared reactive (lab ON) | none | 1 |
| 29 | `ReactiveRestApiTest` (tracking-reactive) | REST integration, contract | shared reactive (lab ON) | none | 10 |
| 30 | `ReactiveSecureDefaultsTest` (tracking-reactive) | secure defaults | own (lab OFF, empty token), `@DirtiesContext(AFTER_CLASS)`; extra web-less contexts | 120 | 9 |
| 31 | `ReactiveStatsTest` (tracking-reactive) | lab statistics | shared reactive (lab ON) | none | 6 |
| 32 | `ReactiveValidationTest` (tracking-reactive) | REST validation, courier events | shared reactive (lab ON) | none | 14 |
| 33 | `CourierSimTest` (courier-sim) | simulator | none (simulator on an ephemeral port) | none | 15 |
| 34 | `ArgsTest` (lab-tools) | tool unit | none | none | 7 |
| 35 | `CliDispatchTest` (lab-tools) | tool unit | none | none | 7 |
| 36 | `ConnBenchHttpTest` (lab-tools) | tool against an in-test server | none | none | 3 |
| 37 | `ContractMutationTest` (lab-tools) | tool unit | none | none | 3 |
| 38 | `PercentilesTest` (lab-tools) | tool unit | none | none | 6 |
| 39 | `SerBenchTest` (lab-tools) | tool unit | none | none | 3 |
| 40 | `SlowLoadTest` (lab-tools) | tool against an in-test server | none | none | 4 |
| | Total declared | | | | 330 |

### 2.3 Executions arithmetic (PREDICTED)

| Quantity | Value | How |
|---|---|---|
| Declared `@Test` methods | 330 | the table above |
| Abstract base classes that declare tests | 0 | `AbstractMvcTest` and `AbstractReactiveTest` have no `@Test`, so no method runs twice |
| PREDICTED executions | 330 | one per declared method; nothing is `@Disabled` |
| PREDICTED skipped | 0 | no assumptions, no opt-in class (unlike Week 03, nothing needs an external database) |
| Tests that need an external program | 9 + 1 | `TlsTest` (9) shells out to the JDK `keytool` of `java.home`; `SecureDefaultsTest` needs no program; the two `ConnBench`/`SlowLoad` TLS cases need none. If `keytool` is missing, the whole `TlsTest` class FAILS in its `@BeforeAll` (it never skips) |
| Test reports expected | 40 files `backend/*/target/surefire-reports/*.txt` | one per class (Surefire naming UNVERIFIED) |

Contexts (PREDICTED from the annotations): tracking-mvc starts one shared default context (lab ON, platform threads, gRPC on port 0, the test token, address 127.0.0.1) for 13 classes (9, 10, 11, 12, 13, 14, 15, 16, 17, 18, 19, 20, 24 of the table) and four own contexts that are closed after the class (`SecureDefaultsTest`, `TlsTest`, `UnboundedBaselineTest`, `VirtualThreadModeTest`). Short-lived extra contexts built by `StandaloneApp` (a second application on its own ephemeral ports): `EtaTimeoutTest` 1 (courier refuses connections), `SecureDefaultsTest` 2 (packaged defaults without a web server; empty courier token), `UnboundedBaselineTest` 2 (startup refused without lab mode; accepted with it). So about 5 long-lived plus 5 short-lived Spring contexts in tracking-mvc. tracking-reactive starts one shared context for 6 classes (lab ON, the token) and one own context for `ReactiveSecureDefaultsTest`, plus at least 3 web-less contexts built with `SpringApplicationBuilder` (refusals and acceptance of lab-only options, an out-of-range deadline).

One fake courier per JVM: `AbstractMvcTest.FAKE` (and the reactive `COURIER`) is a static JDK `HttpServer` on an ephemeral port started once; every context of that JVM points at it through `@DynamicPropertySource`. A test resets it (`delayMs(0)`, mode OK, counters zero) before it starts. Because all classes of a module run one after another in one forked JVM (`forkCount` 1, `reuseForks` true in the parent `pom.xml`), the shared state is safe; the same fact forbids parallel execution (section 3).

Wall-clock time is UNVERIFIED. ESTIMATE: the first run is dominated by downloading and compiling (check C-01, C-02); after that core, grpc-contract, courier-sim and lab-tools take seconds each, tracking-mvc about one to three minutes (ten context starts, the TLS keystore generation, and the deliberately slow tests of section 7), tracking-reactive about one minute. The slow tests wait for real time: `EtaTimeoutTest` about 1 s + 1.5 s + 0.4 s + 1.5 s of courier delay, `GrpcDeadlineAndCancelTest` 3 x 2 s and 1 x 3 s of courier delay that must drain before the next test (`awaitIdle` in `@BeforeEach`, up to 10 s), `ReactiveCancellationTest` 2 x 2 s drain.

## 3. How to run

```bash
# working directory: week-04
bash scripts/test.sh                           # all modules: PREDICTED tests_run=330 failures=0 errors=0 skipped=0
bash scripts/test.sh --module core             # PREDICTED tests_run=95
bash scripts/test.sh --module grpc-contract    # PREDICTED tests_run=8
bash scripts/test.sh --module tracking-mvc     # PREDICTED tests_run=130
bash scripts/test.sh --module tracking-reactive  # PREDICTED tests_run=49
bash scripts/test.sh --module courier-sim      # PREDICTED tests_run=15
bash scripts/test.sh --module lab-tools        # PREDICTED tests_run=33
```

What `scripts/test.sh` does (read from the file): (1) `require_java21` and `need_cmd mvn`; (2) removes every exported variable whose name starts with `PARCELPATH_`, `SPRING_`, `SERVER_`, `MANAGEMENT_` or `PB_` (Spring reads the process environment through relaxed binding, so a leftover value from an earlier `start.sh` experiment would silently change what the tests expect; item 27 is the related FIXED script bug); (3) runs `mvn -q test` (all modules) or `mvn -q -pl backend/NAME -am test` from the project directory and tees the output to `.run/results/` (no secret in it); (4) prints a summary by adding the `Tests run:`, `Failures:`, `Errors:` and `Skipped:` numbers of every `target/surefire-reports/*.txt` file (only those under `backend/NAME/` with `--module`) as `tests_run=N failures=N errors=N skipped=N`, then `maven_exit_status=N`. The exit status is Maven's. The first run needs internet access so that Maven can download the pinned dependencies and, for `grpc-contract`, the `protoc` binaries for macOS arm64 (checks C-01, C-02).

Things that surprise people, all read from the script and the poms:

- `-q` (quiet) prints only failures: a green run shows nothing from Maven, only the summary lines of the script.
- `--module tracking-mvc` uses `-am` ("also make"), so Maven first builds and also TESTS `core` and `grpc-contract` (95 + 8 more executions); the summary line counts only the reports under `backend/tracking-mvc/`, so `tests_run=130` is expected while Maven ran 233. Without `-am` a single module could not resolve its siblings.
- The summary adds up every report file it finds, including a stale one from an earlier run (for example a class that was later deleted or renamed): if `tests_run` is not exactly the expected number, delete the module's `target/surefire-reports` and run again before suspecting the tests.
- A full run is fail-fast across modules (Maven default, `--fail-at-end` is not passed): a failing `tracking-mvc` module stops the build before `tracking-reactive`, `courier-sim` and `lab-tools` run. Run the modules one by one when you want all results.
- The module order of the reactor follows the parent `pom.xml` and the dependencies: core, grpc-contract, tracking-mvc, tracking-reactive, courier-sim, lab-tools (PREDICTED).
- Surefire passes `parcelpath.contracts.dir` (`week-04/contracts`) to every test JVM; the tests that read `contracts/consumer-v1-*.json` fail with a file-not-found message when the property is lost (for example when running from an IDE without the Surefire configuration).

Run one class or one method while fixing a failure (verify on the Mac: Surefire option names). `-Dsurefire.failIfNoSpecifiedTests=false` is needed because `-am` also builds the upstream modules, which contain no class of that name:

```bash
# working directory: week-04; run in a shell without PARCELPATH_*, SPRING_*, SERVER_*, MANAGEMENT_*, PB_* variables
mvn -q -pl backend/tracking-mvc -am -Dtest=EtaTimeoutTest -Dsurefire.failIfNoSpecifiedTests=false test
mvn -q -pl backend/tracking-mvc -am -Dtest='EtaTimeoutTest#aShortDeadlineGives504WithinTheBudget' -Dsurefire.failIfNoSpecifiedTests=false test
```

Rules:

- Do not enable JUnit or Surefire parallel execution. Classes share one fake courier and, in tracking-mvc, one cached application context per module JVM; the statistics tests assume that no other test is calling the server.
- Do not run `test.sh` while a scenario or a benchmark is running. The Spring tests use ephemeral ports (`server.port=0`, gRPC port 0, TLS port 0) so they never collide with 20401 to 20405 and a running lab is not touched, but the tests with time bounds (section 7) and every benchmark compete for the same CPU, and the timing tolerances were chosen for an idle laptop.
- The courier token of the tests is a fixed non-secret constant in `AbstractMvcTest` and `AbstractReactiveTest` (the contexts bind to loopback on ephemeral ports and the value is never a real secret); the TLS keystore password of `TlsTest` is random per run (two UUIDs), written to a temporary file for `keytool -storepass:file` and never printed. A secret scanner may still flag the fixed constant: see "Doubts" in section 16.
- The IDE bypasses the environment clean-up of `test.sh`: unset the variables listed above first.

## 4. Test-by-test catalogue

Descriptions come from the method names, the `// Proves:` comments and the bodies as read. Row numbers are the declaration order inside the file. The three-digit codes `invalid_...` and the status numbers are the contract of [01-REQUIREMENTS.md](01-REQUIREMENTS.md) and the brief; fixture numbers: 100 parcels `PP-000001..PP-000100` (1-30 CREATED, 31-70 IN_TRANSIT, 71-100 DELIVERED), 383 events (30 + 203 + 150), `PP-000050` with 45 events (pages of 20, 20, 5), `PP-000100` DELIVERED.

### 4.1 `ParcelIdTest` (6)

| # | Method | Asserts |
|---|---|---|
| 1 | `acceptsWellFormedIds` | `PP-000001`, `PP-000050`, `PP-999999` are valid (regex `^PP-[0-9]{6}$`; `PP-000000` also matches the regex and is answered 404 by the service, not here) |
| 2 | `rejectsMalformedIds` | null, empty, blank, `PP-12`, lower case, seven digits, a letter, missing hyphen, wrong prefix, trailing or leading space, trailing newline (what `$` alone would accept), `PP--00001`, a plus sign, an Arabic-Indic digit (what `\d` would accept) |
| 3 | `formatsIndexesWithSixDigits` | `format(1)`, `format(50)`, `format(100)`, `format(999999)` |
| 4 | `formatRejectsOutOfRangeIndexes` | 0, -1 and 1000000 throw `IllegalArgumentException` |
| 5 | `indexIsTheInverseOfFormat` | round trip for 1, 7, 50, 100, 4321, 999999 |
| 6 | `indexOfAMalformedIdIsInvalidParcelId` | `index("PP-12")` and `index(null)` throw 400 `invalid_parcel_id` |

### 4.2 `CursorTest` (8)

| # | Method | Asserts |
|---|---|---|
| 1 | `seqRoundTrip` | `decodeSeq(encodeSeq(n)) = n` for 1, 2, 20, 44, 100, 999999999 |
| 2 | `idRoundTrip` | the same for `PP-000001`, `PP-000050`, `PP-999999` |
| 3 | `encodingIsBase64UrlWithoutPaddingOfTheDocumentedText` | `encodeSeq(5)` is exactly `aDE6NQ` (base64url of `h1:5`); the id cursor is base64url of `l1:<id>`; no `=`, `+` or `/` for seq 1..299 |
| 4 | `tamperedSeqCursorsAreRejected` | an appended character, a cut one, padding added, a character replaced, `not-a-cursor`, `garbage`: all 400 `invalid_cursor` |
| 5 | `tamperedIdCursorsAreRejected` | the same for id cursors, plus `l1:PP-12` and `l1:pp-000010` |
| 6 | `wrongPrefixIsRejected` | a list cursor on history and the reverse, `h2:5`, `5`, `PP-000001` without prefix |
| 7 | `nonPositiveOrNonCanonicalSeqIsRejected` | `h1:0`, `h1:-3`, `h1:+3`, `h1:05`, `h1:`, `h1:abc`, `h1:5 ` (trailing space), `h1:99999999999` (beyond int); `encodeSeq(0)` and `encodeSeq(-1)` throw `IllegalArgumentException` |
| 8 | `nullEmptyAndOversizeCursorsAreRejected` | null, empty, and 500 characters are `invalid_cursor` (a decoder that allocated for attacker-chosen input would be a defect) |

### 4.3 `FixtureTest` (11)

| # | Method | Asserts |
|---|---|---|
| 1 | `hasThirtyFortyThirtyParcels` | 30 CREATED, 40 IN_TRANSIT, 30 DELIVERED, 100 in all |
| 2 | `hasThreeHundredEightyThreeEventsSplitThirtyTwoHundredThreeOneHundredFifty` | 383 events: 30 (CREATED parcels) + 203 (IN_TRANSIT parcels) + 150 (DELIVERED parcels) |
| 3 | `specialParcelHasFortyFiveEvents` | `PP-000050` IN_TRANSIT with 45 events (1 CREATED + 44 IN_TRANSIT) and its second event at `Dune Depot` and its 45th at `Kestrel Hub` (the brief example) |
| 4 | `idsAreContiguousFromOneToOneHundred` | ids `PP-000001..PP-000100`, no gap |
| 5 | `firstAndLastEventStatusesMatchTheParcelStatus` | first event CREATED, last event equals the parcel status |
| 6 | `sequencesAreContiguousTimesAreThirtyMinutesApartAndFixtureEventsHaveNoEventId` | seq 1..n, events 30 minutes apart, `eventId` null for fixture events |
| 7 | `estimatedDeliveryIsNullOnlyForDeliveredParcels` | DELIVERED has null, every other parcel `createdAt + 72 h` |
| 8 | `originDiffersFromDestinationAndOtherAttributesFollowTheFormulas` | `CITIES[i % 8]` to `CITIES[(i + 3) % 8]`, weight `200 + (i * 37) % 4800`, courier `CR-` + `(i % 5) + 1` |
| 9 | `deliveredParcelsEndAtTheDestinationCity` | the DELIVERED event is at the destination city |
| 10 | `buildIsDeterministic` | two builds are equal |
| 11 | `serviceExposesTheSameFixture` | `TrackingService` shows the same fixture as the builder |

### 4.4 `TrackingServiceTest` (38)

Fixed clock `2026-02-01T10:15:30.789Z`; parcels used: `PP-000001` (CREATED), `PP-000040` (IN_TRANSIT), `PP-000050` (45 events), `PP-000100` (DELIVERED).

| # | Method | Asserts |
|---|---|---|
| 1 | `trackingOfTheSpecialParcel` | all `TrackingView` fields of `PP-000050`: IN_TRANSIT, 45 events, last event seq 45 |
| 2 | `trackingOfADeliveredParcelHasNoEstimatedDelivery` | `estimatedDelivery` null, courier kept |
| 3 | `trackingOfACreatedParcelHasOneEvent` | `eventCount` 1, last event CREATED |
| 4 | `trackingRejectsInvalidAndUnknownIds` | 400 `invalid_parcel_id` for malformed, 404 `parcel_not_found` for `PP-000999` and `PP-000000` style ids |
| 5 | `historyPagesAreTwentyTwentyAndFive` | three pages of 20, 20, 5; seq 1..45; last `nextCursor` null |
| 6 | `historyWithLimitOneHundredReturnsEverythingWithoutACursor` | one page of 45, no cursor |
| 7 | `historyOfExactlyOnePageHasNoNextCursor` | a full last page ends the chain without an empty trailing page |
| 8 | `historyTreatsNullAndEmptyCursorAsTheFirstPage` | null and empty cursor mean "from the start" |
| 9 | `historyCursorAtOrBeyondTheEndGivesAnEmptyPage` | a valid cursor past the last seq gives an empty page, not an error |
| 10 | `historyRejectsBadInput` | limit 0, 101, -5: `invalid_limit`; garbage and list cursors: `invalid_cursor`; unknown parcel 404; the 400 rules run before the 404 lookup |
| 11 | `anEventAppendedBetweenPagesIsNeitherDuplicatedNorSkipped` | S04-03 in miniature: page 1, append one event, walk on: 46 events, seq 1..46 in order (keyset stability, ADR-006) |
| 12 | `listWalksFivePagesOfTwentyInAscendingOrder` | the list cursor by id covers 100 parcels in five pages |
| 13 | `listWithLimitOneHundredIsASinglePage` | one page, `nextCursor` null |
| 14 | `listStatusFilterReturnsThirtyFortyThirty` | the filter walks CREATED 30, IN_TRANSIT 40, DELIVERED 30 |
| 15 | `listNextCursorIsNullWhenTheFilteredRemainderFitsExactly` | no cursor when the filtered remainder fits the page exactly |
| 16 | `listRejectsBadInputAndAcceptsANullFilter` | bad limit, cursor, status; a null filter is no filter |
| 17 | `addEventHappyPathAppendsAndUpdatesTheParcel` | a valid IN_TRANSIT event: next seq, status, count and last event follow |
| 18 | `aNullNoteIsStoredAsAnEmptyString` | null note becomes `""` |
| 19 | `deliveringClearsTheEstimateAndBlocksFurtherEvents` | DELIVERED clears `estimatedDelivery`; a later event is refused |
| 20 | `theSameEventIdWithTheSameContentIsAReplay` | `replayed` true, nothing appended (ADR-014) |
| 21 | `aReplayWithANullNoteMatchesTheStoredEmptyNote` | content comparison treats null and empty note as equal |
| 22 | `aReplayStillWorksAfterTheParcelWasDelivered` | a replay of the delivering event is still a replay, not a transition error |
| 23 | `theSameEventIdWithDifferentContentIsRejected` | 409 `event_id_reused` |
| 24 | `eventIdsAreScopedPerParcel` | the same id on another parcel is a new event |
| 25 | `invalidTransitionsAreRejectedAndNothingIsAppended` | CREATED never postable, CREATED to DELIVERED, DELIVERED final: 409 `invalid_transition`; `eventCount()` stays 383 |
| 26 | `aRejectedEventIdCanBeUsedAgainWithAValidTransition` | a rejected attempt does not burn its event id |
| 27 | `addEventValidatesTheParcelId` | 400 `invalid_parcel_id`; a null command is 400 `invalid_request` |
| 28 | `addEventValidatesTheEventId` | `^[A-Za-z0-9._-]{8,64}$` bounds |
| 29 | `addEventValidatesTheStatus` | unknown or lower-case name is 400 `invalid_status` |
| 30 | `addEventValidatesTheLocation` | `^[A-Za-z0-9 .,'-]{1,60}$` bounds, markup characters refused |
| 31 | `addEventValidatesTheNote` | at most 200 characters, no control characters |
| 32 | `addEventRejectsAMissingCommand` | null command |
| 33 | `validationOrderIsParcelThenEventIdThenStatusThenLocationThenNoteThenTransition` | unknown parcel (404) beats body errors, eventId before status, status before location, a field error (400) beats a transition error (409) |
| 34 | `occurredAtIsTheClockInstantTruncatedToSeconds` | `2026-02-01T10:15:30Z`, no fraction |
| 35 | `courierForReturnsTheAssignedCourierOrRefusesDelivered` | `PP-000001` is `CR-02`, `PP-000050` is `CR-01`, `PP-000100` is 409 `already_delivered` |
| 36 | `resetRestoresTheFixtureAndForgetsEventIds` | after `reset()`: 100 parcels, 383 events, `PP-000050` has 45; a forgotten event id is a fresh append |
| 37 | `concurrentAppendsGiveContiguousUniqueSequenceNumbers` | 16 threads released by a `CyclicBarrier`, 25 appends each: 400 unique contiguous seq values, history 1..n in order, 783 events in all; a bounded `get(60 s)` per future |
| 38 | `concurrentPostsOfTheSameEventIdAppendExactlyOnce` | 16 threads, one event id on `PP-000041`: exactly 1 fresh append and 15 replays, count +1 |

### 4.5 `RequestValidationTest` (11)

| # | Method | Asserts |
|---|---|---|
| 1 | `limitDefaultsToTwentyWhenAbsentOrBlank` | null, `""`, `"   "` give 20 (an empty `limit=` is the default, not an error) |
| 2 | `limitAcceptsOneToOneHundred` | 1, 20, 100 and `007` |
| 3 | `limitRejectsEverythingElse` | 0, 101, -1, `abc`, `1.5`, `1e1`, `+5`, leading or trailing space, `0x10`, a 20-digit number, an Arabic-Indic digit: `invalid_limit` |
| 4 | `statusFilterIsEmptyWhenAbsentOrBlank` | null, empty, blank mean no filter |
| 5 | `statusFilterParsesTheThreeNames` | the three exact names |
| 6 | `statusFilterRejectsUnknownNames` | `lost`, lower case, mixed case, hyphen, leading space, `ALL`: `invalid_status` |
| 7 | `deadlineUsesTheDefaultWhenTheHeaderIsAbsent` | null gives the default (1000 and 750 in the two calls) |
| 8 | `deadlineAcceptsOneToTheMaximum` | 1, 500, 5000; a lower configured maximum (60) is honoured |
| 9 | `deadlineRejectsEverythingElse` | 0, 5001, -1, text, fraction, empty, blank, `+5`, leading space, `1e3`, a 20-digit number, and 61 against a maximum of 60: `invalid_deadline` (an empty header value is invalid, unlike an empty `limit`) |
| 10 | `parcelIdReturnsTheSameStringWhenValid` | `assertSame` on the input; null, empty, short, lower case, trailing letter are `invalid_parcel_id` |
| 11 | `limitsConstantsMatchTheContract` | 20, 100, 16384, 1000, 5000, 50 |

### 4.6 `DeadlineBudgetTest` (7)

No sleeps; expiry is awaited by `Thread.onSpinWait()` with a 10 s guard.

| # | Method | Asserts |
|---|---|---|
| 1 | `aLargeBudgetIsFreshAndNotExpired` | 60000 ms: total kept, not expired, remaining in (0, 60000], courier timeout in [1, 59951] |
| 2 | `remainingNeverIncreases` | 1000 reads of a 5000 ms budget never grow and never go negative (monotonic clock) |
| 3 | `aTinyBudgetExpiresAndRemainingStaysAtZero` | 2 ms budget expires; `remainingMs()` is 0 forever after |
| 4 | `aZeroBudgetIsExpiredImmediately` | 0 ms is expired at once |
| 5 | `courierTimeoutIsAtLeastOneMillisecondEvenWhenSpent` | `max(1, remaining - reserve)` is 1 for a spent budget, for any reserve and for a reserve larger than the budget |
| 6 | `courierTimeoutSubtractsTheReserve` | 60000 ms with reserve 1000 gives a value in [58000, 59000]; reserve 0 gives at least as much (assumes the two calls are less than a second apart) |
| 7 | `aNegativeBudgetIsRejected` | `ofMillis(-1)` throws `IllegalArgumentException` |

### 4.7 `ContractCheckerTest` (14)

| # | Method | Asserts |
|---|---|---|
| 1 | `theCurrentTrackingResponseWithV11AdditionsPassesTheV1Contract` | the v1.1 response (extra `courierId`, `estimatedDelivery`, `weightGrams`) satisfies `consumer-v1-tracking.json` (tolerant reader) |
| 2 | `theV1ContractsDoNotRequireTheV11Additions` | the same contract does not mention the additions |
| 3 | `theHistoryResponseWithExtraFieldsPassesTheV1Contract` | history with extra fields passes `consumer-v1-history.json` |
| 4 | `anEmptyItemsArrayAndANullNextCursorPass` | empty `items` and `"nextCursor":null` are valid |
| 5 | `aRemovedRequiredFieldIsDetected` | one failure text naming the missing field |
| 6 | `aRemovedNestedFieldIsDetected` | `lastEvent.location` missing is reported |
| 7 | `aRemovedObjectIsReportedOnce` | removing `lastEvent` is one failure, not one per nested field |
| 8 | `renamingStatusToStateIsDetected` | the breaking mutation of S04-11 is reported (the old name missing) |
| 9 | `aWrongTypeIsDetected` | a string where an integer is required |
| 10 | `everyElementOfAnArrayIsChecked` | `items[]` rules apply to every element |
| 11 | `nextCursorMayBeNullButMustBePresentAndStringOrNull` | `nullable-string` semantics |
| 12 | `invalidJsonGivesASingleFailureAndNeverThrows` | the checker reports, never throws |
| 13 | `anActualDocumentThatIsNotAnObjectFails` | an array or scalar as the response |
| 14 | `inlineContractsSupportAllTypesAndRejectUnknownOnes` | `string`, `integer`, `object`, `array`, `nullable-string`; an unknown type name is rejected |

### 4.8 `ProtoCompatibilityTest` (8, module grpc-contract)

| # | Method | Asserts |
|---|---|---|
| 1 | `aV10PayloadParsesWithDefaultsForTheV11Fields` | a payload with fields 1..7 only parses with the current class; `courier_id` and `estimated_delivery` are empty strings (ADR-012: a new client reading an old server) |
| 2 | `aV10ReaderSeesTheV11FieldsAsUnknownFieldsEightAndNine` | an old reader keeps fields 8 and 9 as unknown fields instead of failing |
| 3 | `anUnknownFieldNumberIsKeptAndSurvivesAReserialization` | proto3 on protobuf-java 3.25 keeps unknown fields through a parse and write cycle |
| 4 | `anUnknownEnumNumberParsesAsUnrecognizedWithoutAnException` | a new enum value from a newer server is `UNRECOGNIZED`, not an exception |
| 5 | `enumNumbersAreStableAndZeroIsUnspecified` | `PARCEL_STATUS_UNSPECIFIED` 0, CREATED 1, IN_TRANSIT 2, DELIVERED 3 |
| 6 | `trackingReplyFieldNumbersMatchTheDocumentedTable` | `TrackingReply` fields 1..9 keep their numbers |
| 7 | `theOtherMessagesKeepTheirFieldNumbers` | `TrackingEvent`, `HistoryRequest`, `HistoryReply`, `EtaRequest`, `EtaReply` numbers |
| 8 | `theServiceHasExactlyTheThreeDocumentedMethods` | `GetTracking`, `ListHistory`, `GetEta` and nothing else |

This is the only automated proof of the protobuf half of the evolution rule (S04-11 says so as well: "proto unknown-field tolerance proved by the unit test run"); it needs the stubs generated by the Maven plugin (check C-02).

### 4.9 tracking-mvc: REST and contract classes

`ContractSuiteTest` (6)

| # | Method | Asserts |
|---|---|---|
| 1 | `theHttpContractSuitePassesAgainstTheRunningApplication` | `HttpContractSuite.run(baseUrl, token)` returns no failure text (section 5) |
| 2 | `theConsumerV1TrackingContractHolds` | `contracts/consumer-v1-tracking.json` against `PP-000050` tracking |
| 3 | `theConsumerV1HistoryContractHolds` | `consumer-v1-history.json` against a history page, including the nullable `nextCursor` |
| 4 | `theLastPageOfTheHistoryAlsoSatisfiesTheContract` | `nextCursor` null on the last page |
| 5 | `additiveFieldsAreTolerated` | a response with an extra property still satisfies the v1 consumers |
| 6 | `aBreakingRenameIsDetected` | renaming `status` to `state` is reported once per broken field |

`RestApiTest` (17)

| # | Method | Asserts |
|---|---|---|
| 1 | `trackingOfCreatedParcelHasTheExactFields` | `PP-000001`: CREATED, Eastmere to Highfield, 237 g, `CR-02`, one event, estimate `createdAt + 72 h` |
| 2 | `trackingOfTheSpecialParcelHasFortyFiveEvents` | `PP-000050`: IN_TRANSIT, Southgate to Lakeside, 2050 g, `CR-01`, 45 events, last event 22 h after creation |
| 3 | `trackingOfADeliveredParcelHasNullEstimateAndKeepsTheCourier` | `estimatedDelivery` is the JSON `null` (the property stays), `courierId` present |
| 4 | `trackingPropertiesAreWrittenInRecordComponentOrder` | property order of `TrackingView` |
| 5 | `trackingAndHistoryAreNeverCached` | `Cache-Control: no-store` |
| 6 | `aRequestIdIsGeneratedWhenNoneIsSent` | UUID on success and on error |
| 7 | `aValidIncomingRequestIdIsEchoed` | 1 and 64 characters of `[A-Za-z0-9_-]` |
| 8 | `anInvalidIncomingRequestIdIsReplaced` | 65 characters or another character set is replaced (no log forging, no header injection) |
| 9 | `anUnknownPathIs404NotFound` | 404 `not_found` in the uniform body |
| 10 | `aWrongMethodIs405MethodNotAllowed` | 405 `method_not_allowed` on a mapped path |
| 11 | `theHealthEndpointIsUp` | `{"status":"UP"}` |
| 12 | `theHistoryOfAOneEventParcelIsOnePageWithoutCursor` | history shape and default `limit` 20 |
| 13 | `theListReturnsTheFirstPageOfTwentyInIdOrder` | ascending id, default 20, a cursor |
| 14 | `theListSummaryHasOnlyTheFourSummaryProperties` | `parcelId`, `status`, `origin`, `destination` and nothing else |
| 15 | `aLimitOfOneHundredReturnsAllParcelsInOnePage` | 100 parcels, `nextCursor` null |
| 16 | `theStatusFilterSelectsThirtyFortyAndThirtyParcels` | fixture counts through the filter |
| 17 | `anEmptyStatusFilterAndAMissingOneBehaveTheSame` | `status=` equals no `status` |

`ValidationTest` (11)

| # | Method | Asserts |
|---|---|---|
| 1 | `anInvalidParcelIdIs400OnEveryParcelEndpoint` | `invalid_parcel_id` on tracking, history, eta (400 before any 404) |
| 2 | `lookAlikeParcelIdsAreRejectedToo` | trailing newline, spaces, non-ASCII digits are 400, never 200 or 404 |
| 3 | `aWellFormedUnknownParcelIs404` | `parcel_not_found` on every parcel endpoint |
| 4 | `anInvalidLimitIs400OnHistoryAndList` | 0, 101, text, negative, fraction, beyond int |
| 5 | `theLimitBoundariesOneAndOneHundredAreAccepted` | inclusive bounds, effective limit echoed |
| 6 | `anInvalidHistoryCursorIs400` | garbage, wrong prefix, non-numeric, zero, negative, a list cursor |
| 7 | `anInvalidListCursorIs400` | garbage, wrong prefix, a history cursor |
| 8 | `anInvalidStatusFilterIs400` | unknown names, wrong case, hyphen, trailing space |
| 9 | `anInvalidDeadlineHeaderIs400AndNeverCallsTheCourier` | 0, above 5000, text, negative, fraction, exponent, huge; the fake courier saw no request |
| 10 | `theDeadlineUpperBoundOf5000IsAccepted` | 5000 is inclusive |
| 11 | `validationErrorsOfAllKindsUseTheSameBodyShape` | `{status, error, message}` plus `X-Request-Id` for one example of every read-side code |

`PaginationApiTest` (5)

| # | Method | Asserts |
|---|---|---|
| 1 | `theHistoryOfParcel50WalksThreePagesOfTwentyTwentyAndFive` | seq 1..45 in order, `nextCursor` null at the end |
| 2 | `theListWalksFivePagesOfTwentyInAscendingIdOrder` | 100 parcels, no gap, no duplicate |
| 3 | `aCourierEventAppendedBetweenPagesChangesNeitherEarlierItemsNorCreatesDuplicates` | S04-03 over HTTP: page 1 re-read identical, page 2 starts at seq 21, the walk covers 1..46 |
| 4 | `aLastPageThatIsExactlyFullHasNoCursor` | no empty trailing page |
| 5 | `theEffectiveLimitIsEchoedForHistoryAndList` | default 20 or the requested value |

`CourierEventApiTest` (23)

| # | Method | Asserts |
|---|---|---|
| 1 | `aMissingTokenIs401` | `unauthorized`, nothing stored |
| 2 | `aWrongTokenIs401` | also a token of the right length and a one-character token |
| 3 | `authorisationIsCheckedBeforeTheIdAndTheBody` | 401 beats a bad id, a malformed body and a wrong media type |
| 4 | `theIdIsCheckedBeforeTheBody` | bad id 400, unknown id 404, even with a malformed body |
| 5 | `aWrongMediaTypeIs415` | `text/plain`, `application/xml`; JSON with a UTF-8 charset accepted |
| 6 | `malformedJsonIs400MalformedJson` | truncated document and non-JSON text |
| 7 | `anUnknownPropertyIs400InvalidRequest` | strict reader (ADR-012, item 12), nothing stored |
| 8 | `missingRequiredPropertiesAre400InvalidRequest` | `eventId`, `status`, `location` required; `{}` and a JSON array are not events |
| 9 | `wrongPropertyTypesAre400InvalidRequest` | no coercion of a number or object into a string |
| 10 | `fieldRuleViolationsAre400InvalidRequest` | the three field regexes and the note rule |
| 11 | `theLimitsOfTheFieldRulesAreAccepted` | inclusive bounds: id 8 and 64, location 60, note 200 |
| 12 | `anUnknownStatusNameIs400InvalidStatus` | exact upper-case names only |
| 13 | `createdCannotBePostedAsAnEvent` | 409 `invalid_transition` |
| 14 | `aValidEventIs201AndTheReplayIs200WithoutAppending` | 201 `replayed:false`, then 200 `replayed:true`, count grows once |
| 15 | `anAcceptedEventChangesTheStatusTheCountAndTheLastEvent` | CREATED to IN_TRANSIT to DELIVERED |
| 16 | `aNullOrMissingNoteIsStoredAsAnEmptyString` | in the reply and in the history |
| 17 | `anAcceptedEventIsVisibleInTheHistory` | appended at the end with the next seq |
| 18 | `theSameEventIdWithDifferentContentIsRejected` as `...Is409EventIdReused` | other location, note or status: 409 `event_id_reused`, count unchanged |
| 19 | `aDeliveredParcelRefusesFurtherEvents` | IN_TRANSIT and DELIVERED after DELIVERED are 409 |
| 20 | `aCreatedParcelCannotBeDeliveredDirectlyAndDeliveryHappensOnce` | the transition table end to end |
| 21 | `aRequestWithoutContentLengthIs411` | chunked request on a raw socket: 411 `length_required` |
| 22 | `aBodyOverTheLimitIs413` | 16385 bytes: `payload_too_large`, nothing stored |
| 23 | `aBodyExactlyAtTheLimitIsNotTooLarge` | 16384 bytes is read and then fails a field rule instead of 413 |

(Row 18's method is `theSameEventIdWithDifferentContentIs409EventIdReused` in the file.)

`EtaTimeoutTest` (10): timing tolerances in section 7

| # | Method | Asserts |
|---|---|---|
| 1 | `anImmediateCourierGivesTheFormulaMinutes` | `etaMinutes = 15 + (index * 7) % 165` for `PP-000001`, `10`, `50` (35), `70`; courier id from the fixture; `source` "courier" |
| 2 | `aShortDeadlineGives504WithinTheBudget` | courier delay 1500 ms, `X-Deadline-Ms: 300`: 504 `deadline_exceeded`, elapsed under 900 ms |
| 3 | `theDefaultBudgetGives504AfterAboutOneSecond` | courier delay 3000 ms, no header: 504 with elapsed between 500 and 1500 ms |
| 4 | `aFailingCourierGives502` | the courier's 500 is 502 `courier_unavailable`, exactly one courier request |
| 5 | `aCourierAnswerOfTheWrongFormIs502` | garbage and a wrong-shaped JSON answer |
| 6 | `aCourierThatRefusesConnectionsGives502` | a second application whose courier URL is a closed port; tracking still 200 |
| 7 | `aDeliveredParcelGives409WithoutCallingTheCourier` | `already_delivered`, zero courier requests |
| 8 | `theCourierReceivesTheRequestIdAndTheRemainingDeadline` | `X-Request-Id` echoed to the courier; `X-Deadline-Ms` between 1 and 2000 |
| 9 | `parallelEtaCallsOverlapInsteadOfQueueing` | 8 calls to a 400 ms courier finish together (under 1600 ms), 8 courier requests |
| 10 | `trackingStaysFastWhileAnEtaCallIsStuck` | five tracking calls under 200 ms each while an ETA call waits 1500 ms; the stuck call still completes with 200 |

`RequestStatsTest` (10)

| # | Method | Asserts |
|---|---|---|
| 1 | `theStatsJsonHasTheDocumentedShape` | sections `runtime`, `requests`, `connections`, `threads`, `courier`, `grpc` and their keys |
| 2 | `theFlatFormatIsOnePathValueLinePerNumberOrString` | `text/plain` `path=value`; counters 0 after a reset |
| 3 | `requestsAreCountedByStatus` | three 200, two 400, one 404 |
| 4 | `theLabEndpointsThemselvesAreNotCounted` | reading the statistics does not change them |
| 5 | `handlerThreadsAreCounted` | `distinctHandlerThreads` at least 1, `virtualHandlerThreads` 0 on platform threads |
| 6 | `theStatsResetZeroesEverything` | counters, ports and thread sets |
| 7 | `courierCountersFollowTheEtaOutcomes` | ok, unavailable, timeouts after a success, a 500 and a timeout |
| 8 | `grpcCountersFollowTheCalls` | `grpc.calls` and `grpc.byCode` for one OK and one NOT_FOUND |
| 9 | `theFixtureResetRestoresTheOriginalState` | `POST /lab/reset` answers `{"status":"reset","parcels":100,"events":383}` |
| 10 | `theLabConfigDescribesTheEffectiveSettings` | a non-empty JSON object (keys are not part of the contract) |

(The counters are published by the filter after the response left the server, so tests poll with `Waits.until`; the bug that made this necessary is item 31, FIXED.)

### 4.10 tracking-mvc: gRPC, transport, secure defaults and mode classes

`GrpcApiTest` (11)

| # | Method | Asserts |
|---|---|---|
| 1 | `getTrackingReturnsTheFixtureValues` | every field of `TrackingReply` of `PP-000050` including `courier_id` and `estimated_delivery` |
| 2 | `aDeliveredParcelHasAnEmptyEstimatedDelivery` | REST null is the empty string; DELIVERED maps to `PARCEL_STATUS_DELIVERED` |
| 3 | `anUnknownParcelIsNotFound` | NOT_FOUND with `error-code: parcel_not_found` on all three methods |
| 4 | `anInvalidParcelIdIsInvalidArgument` | INVALID_ARGUMENT with `invalid_parcel_id`; an empty id too |
| 5 | `listHistoryWalksThreePagesOfTwentyTwentyAndFive` | seq 1..45, `next_cursor` empty on the last page |
| 6 | `aLimitOfZeroMeansTheDefaultOfTwenty` | proto3 cannot tell unset from 0 |
| 7 | `anInvalidLimitOrCursorIsInvalidArgument` | limit above 100 or negative; garbage cursor |
| 8 | `getEtaAnswersTheFormulaMinutes` | 35 minutes, `CR-01`, source courier |
| 9 | `etaForADeliveredParcelIsFailedPrecondition` | `already_delivered`; the courier is not called |
| 10 | `aFailingCourierIsUnavailable` | courier 500 gives UNAVAILABLE |
| 11 | `anOversizedInboundMessageIsResourceExhausted` | a 70000-character id exceeds the 65536 byte inbound limit |

`GrpcDeadlineAndCancelTest` (4): timing tolerances in section 7

| # | Method | Asserts |
|---|---|---|
| 1 | `aClientDeadlineEndsTheCallWithDeadlineExceeded` | 300 ms deadline against a 2000 ms courier: DEADLINE_EXCEEDED in under 1000 ms |
| 2 | `theClientDeadlineAlsoCancelsTheCourierCall` | `courier.cancelled + courier.timeouts >= 1` and the courier's `aborted >= 1` within 3 s each (item 30, FIXED: with the 50 ms reserve the call normally ends as a courier timeout) |
| 3 | `aCancelledCallIsObservedAsCancelledAndReachesTheCourier` | an explicit client cancel gives CANCELLED, `courier.cancelled >= 1` and `aborted >= 1` (item 35: the `cancelled` assertion belongs only to the explicit cancel) |
| 4 | `withoutAClientDeadlineTheServerDefaultOfOneSecondApplies` | 3000 ms courier, no deadline: DEADLINE_EXCEEDED with `error-code: deadline_exceeded` after 500 to 1500 ms |

`ProtocolParityTest` (4)

| # | Method | Asserts |
|---|---|---|
| 1 | `trackingMatchesForAllHundredParcels` | `GetTracking` equals REST tracking, field by field, for `PP-000001..PP-000100` |
| 2 | `theFirstHistoryPageMatchesForAllHundredParcels` | items, `next_cursor`, effective limit |
| 3 | `everyPageOfTheLongHistoryMatchesWithTheSameCursors` | the opaque cursor is the same string on both protocols |
| 4 | `theErrorsOfBothProtocolsAgree` | 400 `invalid_*` with INVALID_ARGUMENT, 404 with NOT_FOUND, REST code as trailer |

`ConnectionReuseTest` (2), `Http2CleartextTest` (2), `TlsTest` (9), `VirtualThreadModeTest` (4)

| # | Class and method | Asserts |
|---|---|---|
| 1 | `ConnectionReuseTest.aKeepAliveClientReusesItsConnection` | 40 sequential requests of one client use at most 2 distinct client ports (normally 1; the limit of 100 requests per connection is not reached) |
| 2 | `ConnectionReuseTest.connectionCloseCostsOneConnectionPerRequest` | 20 raw `Connection: close` requests show at least 15 distinct ports (the tolerance is item 8) |
| 3 | `Http2CleartextTest.anHttp2ClientIsAnsweredOverCleartext` | a client that prefers HTTP/2 gets 200; the negotiated version is printed and may be HTTP/1.1 or HTTP/2 (C-04 UNVERIFIED: this test cannot prove h2c, see section 9) |
| 4 | `Http2CleartextTest.bothProtocolVersionsReturnTheSameBody` | HTTP/1.1 and HTTP/2 clients receive byte-identical history bodies |
| 5 | `TlsTest.theRuntimeReportsTheBoundTlsPort` | port 0 binds an ephemeral TLS port different from the cleartext one |
| 6 | `TlsTest.httpsTrackingAnswers200WhenTheCertificatePinned` (`httpsTrackingAnswers200WhenTheCertificateIsPinned`) | HTTPS 200 with the same contract body when the generated PEM is trusted |
| 7 | `TlsTest.httpsNegotiatesHttp2ThroughAlpn` | C-05 PREDICTED: a client asking for HTTP/2 gets it over TLS |
| 8 | `TlsTest.anHttp11ClientAlsoWorksOverTls` | ALPN falls back to `http/1.1` |
| 9 | `TlsTest.theTlsPortServesTheSameBodyAsTheCleartextPort` | identical content on 20403-style and 20401-style connectors |
| 10 | `TlsTest.aClientWithTheDefaultTrustStoreRejectsTheSelfSignedCertificate` | an `SSLException` in the cause chain (item 6) |
| 11 | `TlsTest.plainHttpToTheTlsPortDoesNotSucceed` | an `IOException` or a non-200 answer |
| 12 | `TlsTest.aTls11ClientFailsTheHandshake` | an `IOException`: the JDK may refuse TLS 1.1 before contacting the server, so this proves "cannot connect with 1.1", not specifically that the connector refuses it |
| 13 | `TlsTest.aTls12OnlyClientIsAccepted` | TLS 1.2 still works, HTTP/1.1, 200 |
| 14 | `VirtualThreadModeTest.theStatsReportTheVirtualMode` | `runtime.mode` is `mvc-virtual`, `virtualThreads` true, `RuntimeInfo` agrees |
| 15 | `VirtualThreadModeTest.handlerThreadsAreVirtualAfterTwentyRequests` | C-08 UNVERIFIED: `virtualHandlerThreads >= 1` after 20 requests |
| 16 | `VirtualThreadModeTest.theEtaCallWorksOnVirtualThreads` | 200 with the formula minutes (`courier.ok` reaches 2) |
| 17 | `VirtualThreadModeTest.aSlowEtaStillHonoursTheDeadlineOnVirtualThreads` | 1500 ms courier, 300 ms deadline: 504 in under 900 ms |

(The two class headings above pack four classes: the 17 rows are 2 + 2 + 9 + 4 = 17 tests. The method in row 6 is named `httpsTrackingAnswers200WhenTheCertificateIsPinned` in the file.)

`SecureDefaultsTest` (7), `UnboundedBaselineTest` (4), `RestDisconnectIsNotCancelledTest` (1)

| # | Class and method | Asserts |
|---|---|---|
| 1 | `SecureDefaultsTest.labEndpointsAnswer404NotFoundWhenLabModeIsOff` | every method on `/lab/**` is 404 `not_found` |
| 2 | `SecureDefaultsTest.actuatorExposesOnlyHealthAndMetrics` | `env`, `beans`, `heapdump`, `shutdown` and others are 404 |
| 3 | `SecureDefaultsTest.healthShowsNoDetails` | body is only the status |
| 4 | `SecureDefaultsTest.theServerIsBoundToTheLoopbackAddress` | the property of the running context is `127.0.0.1` (the test context sets it itself, so this alone is weak; test 5 closes the gap) |
| 5 | `SecureDefaultsTest.thePackagedDefaultIsLoopbackToo` | a web-less context without the override reads `127.0.0.1`, lab OFF, TLS OFF, unbounded OFF |
| 6 | `SecureDefaultsTest.errorBodiesOfNineForcedErrorPathsLeakNothing` | not found, bad id, bad limit, bad cursor, unknown path, wrong method, malformed JSON, missing token, bad deadline: no class names, packages, traces |
| 7 | `SecureDefaultsTest.anEmptyCourierTokenDisablesCourierUpdatesWith503` | no token configured: 503 `courier_updates_disabled` for any presented token and for none; reads still 200 |
| 8 | `UnboundedBaselineTest.theUnboundedBaselineIgnoresTheDeadline` | S04-05 baseline: delay 700 ms, `X-Deadline-Ms: 100`: 200, elapsed at least 600 ms |
| 9 | `UnboundedBaselineTest.theLabStatsReportTheUnboundedChoice` | `runtime.unboundedCourier` is true |
| 10 | `UnboundedBaselineTest.theUnboundedBaselineIsRefusedWhileLabModeIsOff` | startup fails with an `IllegalStateException` naming the property |
| 11 | `UnboundedBaselineTest.theSameOptionStartsWhenLabModeIsOn` | the refusal is about lab mode only |
| 12 | `RestDisconnectIsNotCancelledTest.aClientThatHangsUpDoesNotCancelTheCourierCall` | item 7 pinned: after the client closed its socket, the courier saw exactly 1 request, `aborted` 0 and `courier.cancelled` 0. If a later change makes MVC cancel on disconnect, this test fails ON PURPOSE and item 7 must be updated |

### 4.11 tracking-mvc counts check

`ConnectionReuseTest` 2, `ContractSuiteTest` 6, `CourierEventApiTest` 23, `EtaTimeoutTest` 10, `GrpcApiTest` 11, `GrpcDeadlineAndCancelTest` 4, `Http2CleartextTest` 2, `PaginationApiTest` 5, `ProtocolParityTest` 4, `RequestStatsTest` 10, `RestApiTest` 17, `RestDisconnectIsNotCancelledTest` 1, `SecureDefaultsTest` 7, `TlsTest` 9, `UnboundedBaselineTest` 4, `ValidationTest` 11, `VirtualThreadModeTest` 4: 130.

### 4.12 tracking-reactive (49)

`ReactiveRestApiTest` (10)

| # | Method | Asserts |
|---|---|---|
| 1 | `trackingReturnsTheParcelWithLastEventAndNoStore` | 200, `TrackingView` fields, `Cache-Control: no-store`, request id |
| 2 | `aDeliveredParcelKeepsItsNullEstimateInTheBody` | `null` kept as a property |
| 3 | `historyWalksThreePagesOfTwentyTwentyAndFive` | seq 1..45 without gap or duplicate |
| 4 | `listReturnsAllParcelsInOnePageAndFiltersByStatus` | 100 in one page; five pages of 20; the status filter |
| 5 | `requestIdsAreEchoedOnlyWhenTheyMatchTheRule` | 1 to 64 characters of `[A-Za-z0-9_-]` |
| 6 | `unknownPathsAnswerTheContractNotFoundBody` | 404 `not_found` for GET and POST (no 405 from a resource handler: item 17 contrast) |
| 7 | `aWrongMethodAnswersMethodNotAllowed` | 405 `method_not_allowed` |
| 8 | `healthIsUpAndNotCounted` | `/actuator/health` UP and outside the statistics |
| 9 | `theSharedHttpContractSuitePasses` | `HttpContractSuite` against WebFlux |
| 10 | `theConsumerV1ContractsHoldForTrackingAndHistory` | consumer contract files on WebFlux |

`ReactiveValidationTest` (14)

| # | Method | Asserts |
|---|---|---|
| 1 | `malformedParcelIdsAreRejectedOnEveryEndpoint` | 400 on tracking, history, eta and events |
| 2 | `unknownParcelsAre404ParcelNotFound` | all endpoints |
| 3 | `limitMustBeBetweenOneAndOneHundred` | bad values `invalid_limit`; 1 and 100 accepted; an empty `limit=` is the default (item 34, FIXED) |
| 4 | `cursorsMustBeWellFormedAndOfTheRightKind` | garbage, other kind, non-positive, non-numeric |
| 5 | `statusFilterMustBeAnExactUpperCaseName` | lower case refused; empty is no filter |
| 6 | `deadlineHeaderMustBeBetweenOneAndFiveThousand` | 0, 5001, negative, text, checked before the courier |
| 7 | `theCourierTokenIsCheckedBeforeEverythingElse` | 401 beats invalid id and invalid body |
| 8 | `aValidEventIsCreatedThenReplayedWithoutAppending` | 201 then 200 `replayed:true` |
| 9 | `fieldRuleViolationsAreInvalidRequest` | missing, malformed, over-long, wrongly typed fields and unknown properties |
| 10 | `statusNamesAndTransitionsAreChecked` | `invalid_status` versus `invalid_transition` |
| 11 | `malformedJsonIsRejected` | syntax errors and trailing garbage are `malformed_json` |
| 12 | `onlyApplicationJsonIsAccepted` | 415 after the token and id checks |
| 13 | `aChunkedBodyWithoutContentLengthIs411` | raw socket, chunked |
| 14 | `theBodyLimitIsExactlySixteenKilobytes` | declared 16385 bytes is 413, checked even without a token |

`ReactiveEtaTest` (7)

| # | Method | Asserts |
|---|---|---|
| 1 | `anImmediateCourierGivesTheFormulaEta` | formula minutes, courier, source |
| 2 | `aSlowCourierWithinTheBudgetStillAnswers200` | 400 ms courier with a 2000 ms budget (elapsed at least 350 ms: the timeout is a bound, not a delay) |
| 3 | `aShortDeadlineGives504WithinTheBudget` | 1500 ms courier, 300 ms deadline: 504 in under 900 ms |
| 4 | `theDefaultBudgetBoundsAThreeSecondCourier` | 504 after at least 700 ms and under 2500 ms |
| 5 | `aFailingCourierGives502WithoutInternals` | courier 500 becomes 502, body not passed on |
| 6 | `aCourierAnswerOfTheWrongShapeGives502` | a 200 without `etaMinutes` is not trusted |
| 7 | `aDeliveredParcelIs409AndNeverCallsTheCourier` | `PP-000075`, no courier call |

`ReactiveCancellationTest` (2), `ReactiveNonBlockingTest` (1), `ReactiveStatsTest` (6), `ReactiveSecureDefaultsTest` (9)

| # | Class and method | Asserts |
|---|---|---|
| 1 | `ReactiveCancellationTest.aClientDisconnectCancelsTheCourierCall` | C-12 PREDICTED: after the socket closes, `courier.cancelled >= 1` within 3 s and the fake courier's `aborted >= 1` within 4.5 s; `timeouts` and `unavailable` stay 0 |
| 2 | `ReactiveCancellationTest.aCancelledRequestIsCountedAndReleasesTheInFlightGauge` | status 499 recorded, `inFlight` back to 0, the runtime keeps serving |
| 3 | `ReactiveNonBlockingTest.sixtyConcurrentSlowEtaRequestsShareFewThreads` | 60 concurrent 500 ms ETA calls all 200 in under 3000 ms, distinct handler threads between 1 and `max(4, CPU cores)`, no virtual thread, `maxInFlight >= 30`, 60 total and 60 `courier.ok` |
| 4 | `ReactiveStatsTest.theJsonShapeMatchesTheBrief` | same sections and keys as MVC, reactive values |
| 5 | `ReactiveStatsTest.theFlatFormatIsOnePathValueLinePerNumberOrString` | null as empty, empty objects write no line |
| 6 | `ReactiveStatsTest.labAndActuatorCallsAreNotCounted` | `/lab/**` and `/actuator/**` leave the counters alone |
| 7 | `ReactiveStatsTest.resetClearsCountersPortsAndThreads` | reset answer and zeroed state |
| 8 | `ReactiveStatsTest.frameworkErrorsAreCountedUnderTheirStatus` | 404 and 405 written by the global error handler are counted |
| 9 | `ReactiveStatsTest.theFixtureResetAndTheConfigAreAvailableInLabMode` | `POST /lab/reset` and `GET /lab/config` |
| 10 | `ReactiveSecureDefaultsTest.labEndpointsAre404ForEveryMethodWhenLabModeIsOff` | GET, POST, PUT, DELETE on `/lab/**` |
| 11 | `ReactiveSecureDefaultsTest.theLabBeansDoNotExistWhenLabModeIsOff` | the 404 controller exists, the real lab controller does not |
| 12 | `ReactiveSecureDefaultsTest.actuatorExposesOnlyHealthAndMetrics` | sensitive endpoints are 404 |
| 13 | `ReactiveSecureDefaultsTest.errorBodiesNeverContainJavaOrFrameworkInternals` | eight forced failures |
| 14 | `ReactiveSecureDefaultsTest.anEmptyCourierTokenDisablesCourierUpdates` | 503 for everyone |
| 15 | `ReactiveSecureDefaultsTest.theServerIsBoundToTheLoopbackAddress` | `server.address` is `127.0.0.1` |
| 16 | `ReactiveSecureDefaultsTest.unboundedCourierWithoutLabModeFailsStartup` | refused |
| 17 | `ReactiveSecureDefaultsTest.theSameFlawedBaselineStartsWhenLabModeIsOn` | accepted and effective |
| 18 | `ReactiveSecureDefaultsTest.anOutOfRangeDeadlineSettingFailsStartup` | default budget above the maximum is refused |

(The 18 rows are 2 + 1 + 6 + 9 = 18 tests; with the three classes above they make 10 + 14 + 7 + 18 = 49.)

### 4.13 `CourierSimTest` (15)

| # | Method | Asserts |
|---|---|---|
| 1 | `etaHappyPath` | 200 `{"courierId","parcelId","etaMinutes"}` |
| 2 | `etaFormulaForThreeParcels` | `15 + (index * 7) % 165` |
| 3 | `delayQueryOverridesDefaultDelayAndTakesAtLeastThatLong` | `delayMs` is a floor on the elapsed time (lower bound only) |
| 4 | `configChangesTheDefaultDelay` | `POST /courier/config?delayMs=N` then the default applies (at least 190 ms for 200) |
| 5 | `invalidCourierIdIsRejected` | 400 `invalid_request` |
| 6 | `invalidParcelIdIsRejected` | 400 |
| 7 | `invalidDelayIsRejected` | outside 0..10000 or not a number |
| 8 | `wrongMethodsAreRejectedWith405` | |
| 9 | `statsCountersAfterRequests` | `requests`, `completed`, `aborted`, `inFlight`, `maxInFlight`, `defaultDelayMs` |
| 10 | `resetClearsCountersButKeepsTheDefaultDelay` | `{"status":"reset"}` |
| 11 | `healthIsUp` | `{"status":"UP"}` |
| 12 | `deadlineHeaderIsRecordedButNotObeyed` | `X-Deadline-Ms: 50` against a 200 ms delay: the answer still takes at least 190 ms (item 15); a non-numeric header is tolerated |
| 13 | `unknownPathsAreJson404` | JSON 404 `not_found` |
| 14 | `abortedIsCountedWhenTheClientClosesItsSocketDuringTheDelay` | a RST (`SO_LINGER` 0) during the delay becomes `aborted >= 1`, `completed` 0, `inFlight` back to 0 (polls of 2 s) |
| 15 | `maxInFlightReachesAtLeastFiveWithTenConcurrentRequests` | 10 concurrent 300 ms requests: all 200, `maxInFlight >= 5`, `requests` 10 |

### 4.14 lab-tools (33)

| # | Class and method | Asserts |
|---|---|---|
| 1 | `ArgsTest.defaultsApplyWhenAbsent` | default values |
| 2 | `ArgsTest.valuesAndFlagsAreParsed` | |
| 3 | `ArgsTest.outOfRangeAndNonNumericValuesAreUsageErrors` | |
| 4 | `ArgsTest.unknownOptionIsAUsageErrorAndDoesNotEchoTheValue` | the value of a bad option is not printed back |
| 5 | `ArgsTest.missingValueIsAUsageError` | |
| 6 | `ArgsTest.duplicateOptionsAreUsageErrors` | |
| 7 | `ArgsTest.requiredAndChoiceAndParcelAreChecked` | `--parcel` strict check; choice lists |
| 8 | `CliDispatchTest.noArgumentsIsAUsageErrorWithUsageOnStderr` | exit 2 |
| 9 | `CliDispatchTest.unknownCommandIsAUsageErrorWithUsageOnStderr` | exit 2 |
| 10 | `CliDispatchTest.helpPrintsUsageAndReturnsZero` | |
| 11 | `CliDispatchTest.unknownOptionAndOutOfRangeValueExitWithTwo` | |
| 12 | `CliDispatchTest.nonLoopbackBaseIsRefused` | `--base` outside loopback: usage error, no socket opened |
| 13 | `CliDispatchTest.nonLoopbackRestAndTargetsAreRefused` | `--rest`, `--target`, `--grpc` |
| 14 | `CliDispatchTest.loopbackParsingAcceptsOnlyTheTwoHostsAndRejectsTricks` | only `127.0.0.1` and `localhost`; `127.0.0.1@example.com` and `127.0.0.1.example.com` refused |
| 15 | `ConnBenchHttpTest.h1NewOpensAFreshConnectionForEveryRequest` | 20 requests (plus 10 warm-up): at least 20 distinct client ports, `http_version_seen=HTTP/1.1` |
| 16 | `ConnBenchHttpTest.h1KeepAliveReusesOneConnection` | at most 2 ports, throughput positive |
| 17 | `ConnBenchHttpTest.tlsModesNeedAnHttpsBaseAndACertificate` | wrong scheme, missing `--cacert`: exit 2 and no request sent |
| 18 | `ContractMutationTest.mutationRenamesOnlyTheTopLevelStatus` | the `--mutate` transformation |
| 19 | `ContractMutationTest.contractCheckerAcceptsTheOriginalAndDetectsTheMutation` | |
| 20 | `ContractMutationTest.mutationOfAnObjectWithoutStatusIsRejected` | |
| 21 | `PercentilesTest.nearestRankOnOneHundredSamples` | nearest-rank method |
| 22 | `PercentilesTest.nearestRankOnTenSamples` | |
| 23 | `PercentilesTest.emptyInputGivesZero` | |
| 24 | `PercentilesTest.singleSampleIsEveryPercentile` | |
| 25 | `PercentilesTest.unsortedInputIsHandledAndNotModified` | |
| 26 | `PercentilesTest.formatUsesThreeDecimalsAndADot` | locale independent |
| 27 | `SerBenchTest.protobufIsSmallerThanJsonAndAllKeysArePrinted` | `0 < protobuf_bytes < json_bytes`, all keys, the `note` text; timings are only required to be non-negative |
| 28 | `SerBenchTest.resultDoneIsTheLastLineAndStdoutHasOnlyKeyValueLines` | every stdout line matches `key=value` |
| 29 | `SerBenchTest.bothMessagesCarryTheSameContent` | the JSON record and the proto message hold the same values |
| 30 | `SlowLoadTest.twentyRequestsAtConcurrencyTenAllSucceedQuickly` | 20 ok, 0 errors, `elapsed_ms` under 1500, `p50_ms` at least 90 against a 100 ms fake |
| 31 | `SlowLoadTest.deadlineHeaderIsSentAndStatusesAreClassified` | the fake's 504 is counted as `deadline_504`; the header `X-Deadline-Ms: 500` arrives |
| 32 | `SlowLoadTest.clientTimeoutsAreCountedAsErrorsAndTimeouts` | 600 ms fake, 150 ms client timeout: 4 errors, 4 `client_timeouts` |
| 33 | `SlowLoadTest.timeoutDetectionWalksTheCauseChain` | `isTimeout` sees an `HttpTimeoutException` nested in an `IOException` |

## 5. The shared HTTP contract suite and the two runtimes

`HttpContractSuite` (production class in `backend/core/src/main/java/.../core/contract/`, 589 lines) is the REST contract written once as code: `run(baseUrl, courierTokenOrNull)` returns a list of failure texts of the form `check name: expected X got Y`; an empty list means the contract holds, and a transport problem becomes a failure text instead of an exception. It is used by `ContractSuiteTest` (MVC), `ReactiveRestApiTest.theSharedHttpContractSuitePasses` (WebFlux) and the lab tool `contract` ([09-SCENARIOS.md](09-SCENARIOS.md), S04-11).

What it checks, in order: health; tracking of `PP-000050` (IN_TRANSIT, 45 events, last seq 45, `no-store`, `X-Request-Id`), `PP-000001`, `PP-000100` (`estimatedDelivery` present and null) and an unknown id; five malformed ids on tracking plus history and eta; the three history pages of 20, 20, 5 with seq continuity, `limit=100` (45 items), the default limit; four bad limits, a garbage cursor and a list-kind cursor; the list with `limit=100`, the default page, status walks (IN_TRANSIT 40 or 41, DELIVERED 30) with strictly ascending unique ids; the list errors; routing (404 `not_found` twice, POST and DELETE on tracking as 405 `method_not_allowed`); request id echo, replacement of invalid and 65-character ids, echo on an error; ETA deadline errors (0, 5001, `abc`, -5), unknown parcel, delivered parcel; and, only when a token is given, the courier event section on `PP-000030`: no and wrong token, unknown parcel, invalid id, wrong media type, malformed JSON, unknown and missing property, short event id, invalid location, 201-character note, invalid status, CREATED, an oversize body (about 17 KB, 413), a valid event (201), the replay (200, `replayed:true`, count unchanged), `event_id_reused` and `invalid_transition` on `PP-000100`. Every error is checked for the exact status, the exact `error` code, the three-key body shape and the absence of `Exception`, a tab-indented `at ` line and `com.senior.` in the body. Message TEXTS are deliberately not compared (item 18).

Why one suite for two runtimes: the two implementations must not drift (item 29, FIXED, lists the parity defects a review found in the reactive runtime). A behaviour added to one runtime without the other either fails the suite or is not part of the contract.

Limits of the suite: it assumes a fresh fixture (item 22): after other writes `PP-000050` no longer has 45 events and the suite fails unless a restart or `POST /lab/reset` came first (the IN_TRANSIT count tolerates 40 or 41 because it writes to `PP-000030` itself); it never calls the courier simulator (every ETA request in it fails before that point); it uses HTTP/1.1 only; and it sends the token only as a header and never puts it in a failure text.

## 6. Determinism

| Concern | How the tests handle it |
|---|---|
| Time | `TrackingServiceTest` uses `Clock.fixed`; `DeadlineBudget` is on `System.nanoTime` and tested by polling, not sleeping |
| Ports | every Spring context binds REST, gRPC and TLS to port 0 and the tests read the real ports from `RuntimeInfo`; the fake courier is on an ephemeral port; no test uses 20401 to 20405 |
| Courier behaviour | the fake courier has modes (OK, HTTP_500, GARBAGE, WRONG_SHAPE) and a settable delay, and is reset before every test; a call the application cancelled keeps sleeping in the fake until its delay ends, so `@BeforeEach` waits for idle (up to 10 s) so that a late abort is not counted into the next test |
| Races | `TrackingServiceTest` 37 and 38 release 16 threads with a `CyclicBarrier` and assert the invariants (unique contiguous seq, exactly one fresh append), not an interleaving; every `Future.get` has a timeout |
| Asynchronous counters | the total counter is incremented last and tests poll with `Waits.until` (item 31, FIXED) |
| Data | the fixture is deterministic; each Spring test calls `trackingService.reset()` and (lab mode) `POST /lab/stats/reset` first; event ids come from a UUID-based helper, never from a shared literal |
| TLS | a fresh keystore per run through `keytool` with a random password file; trust is a pinned `SSLContext`, never the JVM default, and the URL uses `127.0.0.1` because the certificate carries an IP SAN while `localhost` may resolve to `::1` first |
| Order of classes | not relied on: a class that needs other properties declares its own context |

## 7. Flakiness risks

All tolerances are PREDICTIONS (check C-20). A failure here on a loaded laptop is more likely a timing problem than a defect; rerun once on an idle machine before changing anything.

| Test | What is timing dependent | Bound | Why it can fail without a defect |
|---|---|---|---|
| `EtaTimeoutTest.aShortDeadlineGives504WithinTheBudget` | 504 arrives close to the 300 ms budget | elapsed under 900 ms (PREDICTED about 300 + 150) | a stalled JVM (GC, laptop sleep, CPU throttling) |
| `EtaTimeoutTest.theDefaultBudgetGives504AfterAboutOneSecond` | default budget 1000 ms | 500 to 1500 ms | same |
| `EtaTimeoutTest.parallelEtaCallsOverlapInsteadOfQueueing` | 8 x 400 ms overlap | under 1600 ms | too few worker threads or a loaded machine |
| `EtaTimeoutTest.trackingStaysFastWhileAnEtaCallIsStuck` | 5 tracking calls | each under 200 ms; also asserts `FAKE.completed() == 0` while they run | a GC pause longer than 200 ms; slow first-request class loading (three warm-up calls are made) |
| `GrpcDeadlineAndCancelTest.aClientDeadlineEndsTheCallWithDeadlineExceeded` | gRPC deadline | under 1000 ms | channel start-up on a cold machine |
| `GrpcDeadlineAndCancelTest.theClientDeadlineAlsoCancelsTheCourierCall` | the courier sees an abort when its 2000 ms delay ends | polls of 3 s each | the poll window must cover the remaining delay (about 1.7 s) plus scheduling |
| `GrpcDeadlineAndCancelTest.aCancelledCallIsObservedAsCancelledAndReachesTheCourier` | cancel after the courier received the call | 3 s polls | same |
| `GrpcDeadlineAndCancelTest.withoutAClientDeadlineTheServerDefaultOfOneSecondApplies` | server default budget | 500 to 1500 ms | same as the REST default-budget test |
| `VirtualThreadModeTest.aSlowEtaStillHonoursTheDeadlineOnVirtualThreads` | 504 within budget | under 900 ms | as above |
| `RestDisconnectIsNotCancelledTest` | a NEGATIVE assertion after 1500 ms (`aborted` is 0) | fixed wait | proves only "no abort within the window", not "never"; fails on purpose when defect 7 is fixed |
| `ConnectionReuseTest.connectionCloseCostsOneConnectionPerRequest` | the operating system reuses a source port | at least 15 of 20 distinct ports | rare port reuse (item 8) |
| `ConnectionReuseTest.aKeepAliveClientReusesItsConnection` | one connection for 40 requests | at most 2 ports | a client that opens a second connection for the h2c upgrade or after the idle timeout |
| `ReactiveNonBlockingTest` | 60 concurrent 500 ms calls finish in one wave and overlap | under 3000 ms, `maxInFlight >= 30`, threads at most `max(4, cores)` | the test client itself (60 threads sharing one JDK client) may serialise on a slow machine, and the reactive pool was undersized before item 28 |
| `ReactiveEtaTest` | budget bounds | 504 under 900 ms (300 ms budget); 700 to 2500 ms (default); at least 350 ms for the slow success | the same causes |
| `ReactiveCancellationTest` | cancel reaches the courier | `courier.cancelled` within 3 s, `aborted` within 4.5 s | the fake notices an abort only when its 2000 ms delay ends |
| `CourierSimTest.maxInFlightReachesAtLeastFiveWithTenConcurrentRequests` | overlap of 10 x 300 ms | `maxInFlight >= 5` | a very slow runner |
| `CourierSimTest.abortedIsCountedWhenTheClientClosesItsSocketDuringTheDelay` | the server learns of the abort on its first write | 2 s polls | depends on the RST reaching the server write (`SO_LINGER` 0 makes it deterministic on loopback, C-11) |
| `SlowLoadTest.twentyRequestsAtConcurrencyTenAllSucceedQuickly` | two waves of 100 ms | `elapsed_ms` under 1500 | a slow runner |
| `DeadlineBudgetTest` | spin wait on a 1 to 2 ms budget; `courierTimeoutSubtractsTheReserve` assumes the two calls are less than a second apart | 10 s guard | extreme stalls only |
| `TlsTest` (all 9) | needs `keytool` in the running JDK's `bin` and a working `127.0.0.1` TLS handshake | `keytool` 60 s | a JRE without `keytool` fails the class; the first-time RSA 2048 key generation can be slow; the certificate is valid for 2 days only, which is enough for a test run |

Things that are NOT flaky by construction: counts, statuses, error codes, field values and the 16-thread races (invariants, barriers).

## 8. Negative-test catalogue

| Attack or mistake | Test (class: method) | Expected |
|---|---|---|
| malformed tracking number | `ValidationTest.anInvalidParcelIdIs400OnEveryParcelEndpoint`, `lookAlikeParcelIdsAreRejectedToo`, `ParcelIdTest.rejectsMalformedIds` | 400 `invalid_parcel_id`, including newline and non-ASCII digit look-alikes |
| well-formed id outside the fixture (also `PP-000000`) | `ValidationTest.aWellFormedUnknownParcelIs404` | 404 `parcel_not_found` |
| tampered or foreign cursor | `CursorTest` 4 to 8, `ValidationTest` 6 and 7, `GrpcApiTest` 7 | 400 `invalid_cursor`; INVALID_ARGUMENT |
| bad limit, status, deadline | `ValidationTest` 4, 5, 8, 9, 10, `RequestValidationTest` 3, 6, 9 | 400 with the right code |
| missing or wrong courier token | `CourierEventApiTest` 1 to 3, `ReactiveValidationTest.theCourierTokenIsCheckedBeforeEverythingElse`, `ContractSuite` event section | 401 `unauthorized`, nothing stored |
| no token configured | `SecureDefaultsTest.anEmptyCourierTokenDisablesCourierUpdatesWith503`, `ReactiveSecureDefaultsTest.anEmptyCourierTokenDisablesCourierUpdates` | 503 `courier_updates_disabled` for everyone |
| wrong media type, malformed JSON, unknown property, wrong types, field rules | `CourierEventApiTest` 5 to 10, `ReactiveValidationTest` 9, 11, 12 | 415, `malformed_json`, `invalid_request` |
| body over 16384 bytes, no `Content-Length` | `CourierEventApiTest` 21 to 23, `ReactiveValidationTest` 13 and 14 | 411 `length_required`, 413 `payload_too_large`; exactly 16384 is accepted by the size check |
| illegal transition, replay, event id reuse | `CourierEventApiTest` 13, 14, 18, 19, 20; `TrackingServiceTest` 20 to 26 | 409 `invalid_transition`, 200 replay, 409 `event_id_reused` |
| log forging through `X-Request-Id` | `RestApiTest.anInvalidIncomingRequestIdIsReplaced`, `ReactiveRestApiTest.requestIdsAreEchoedOnlyWhenTheyMatchTheRule` | replaced by a UUID |
| internals in error bodies | `SecureDefaultsTest` 6, `ReactiveSecureDefaultsTest` 13, the contract suite | none |
| lab surface in a normal start | `SecureDefaultsTest` 1, `ReactiveSecureDefaultsTest` 10 and 11 | 404 for every method |
| lab-only flawed option without lab mode | `UnboundedBaselineTest` 3, `ReactiveSecureDefaultsTest` 16 | startup refused |
| sensitive actuator endpoints | `SecureDefaultsTest` 2 and 3, `ReactiveSecureDefaultsTest` 12 | 404, no details |
| slow, failing, garbled, refused courier | `EtaTimeoutTest` 2 to 6, `ReactiveEtaTest` 3 to 6 | 504 or 502, tracking unaffected |
| oversized gRPC message | `GrpcApiTest.anOversizedInboundMessageIsResourceExhausted` | RESOURCE_EXHAUSTED |
| untrusted TLS certificate, plaintext on the TLS port, TLS 1.1 | `TlsTest` 6, 7, 10 to 12 | handshake failure or no 200 |
| lab tools aimed at a non-loopback host | `CliDispatchTest` 12 to 14 | usage error, exit 2, no socket |
| breaking response change | `ContractCheckerTest` 5 to 9, `ContractSuiteTest` 6, `ContractMutationTest` | detected |
| old reader meets new proto fields | `ProtoCompatibilityTest` 1 to 4 | tolerated |

## 9. What the tests do not cover (honest limits)

- Cleartext HTTP/2 (h2c): `Http2CleartextTest` accepts HTTP/1.1 or HTTP/2 as the negotiated version, so the suite passes even when the upgrade never happens (C-04 UNVERIFIED); `connbench --mode h2c` prints `http_version_seen` for that, and S04-07 reports it.
- gRPC under `mvc-virtual`: `VirtualThreadModeTest` sets a gRPC port but makes no gRPC call; the virtual executor of `GrpcServerLifecycle` is not exercised by any test (deadline and cancellation tests run on the platform-thread context).
- gRPC over TLS and mutual TLS (items 5 and 6): not implemented, so not tested; no test starts the TLS connector together with a gRPC call.
- Keep-alive limits at the socket level (5 s idle, 100 requests per connection) and Tomcat HTTP/2 limits (item 14): no test.
- DNS rebinding and the Host header (item 13), enumeration of sequential ids and any rate limit (item 2), constant-time comparison of the token (a timing property no unit test can assert reliably), the visibility of secrets through `ps eww` (item 11): no test.
- Boot's own error body for container-level rejections on MVC (item 16), the 405-versus-404 difference for POST to an unknown path (item 17, the reactive side is pinned by `ReactiveRestApiTest` 6 but the MVC side is not), the differing message texts (item 18, deliberately never compared), and UTF-16 bodies on WebFlux (item 23): no test pins these.
- The shell scripts: no test runs `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `tls-setup.sh`, `courier.sh`, `grpc.sh`, `reset.sh` or `run-scenario.sh`; the scenarios exercise them end to end, and `bash -n scripts/*.sh scenarios/*.sh` (syntax only) is a cheap pre-check (section 14).
- The packaged jars: the Spring tests run the classes from `target/classes`; the repackaged `java -jar` form is exercised only by the scenarios.
- Concurrency over HTTP: the two thread races are at service level; no test fires concurrent POSTs of one event id through the servlet or WebFlux stack, and no test loads the REST path (that is [11-PERFORMANCE.md](11-PERFORMANCE.md)).
- Courier outage and recovery with a real restart (S04-12), restart forgetting events (item 1): scenarios only.
- Real networks, other operating systems, other JDKs: the tests were never run on any.
- Dependency behaviour that was never checked: Spring Boot 4.0.0 starter names, Tomcat 11 connector API, Jackson 3 strictness, grpc-java 1.71.0 cancellation semantics (C-01, C-03, C-05, C-09, C-10, C-12, C-13).

## 10. Scripted assertions as automated tests

The scenarios are the process-level test layer: each prints `PASS` and `FAIL` lines through `assert_eq`, `assert_ge`, `assert_le`, `assert_contains` and friends, ends with `finish_assertions`, and writes a line `scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M`. `bash scripts/run-scenario.sh all` prints a table and exits 1 when any scenario failed; a missing precondition exits 2 and counts as FAIL in `all`; no scenario uses the SKIPPED convention yet (item 21). Counts per scenario are in section 2.1. A PASS means the scripted assertions held on that run on that machine and is never a performance claim. Timing in S04-05 (1500 ms for a 500 ms budget plus the baseline lower bound 2500 ms), S04-10 and S04-12 uses the same wide tolerances as the unit tests; S04-07, S04-08, S04-09 and S04-10 report durations without asserting them.

## 11. Complementary non-automated checks

| Check | Purpose | Where |
|---|---|---|
| `bash scripts/health.sh` | one line per component | [08-RUNBOOK.md](08-RUNBOOK.md) |
| `bash scripts/run-scenario.sh list` | the list of 12 scenarios (cheap, no runtime needed) | section 3 |
| `grep -c` of `@Test\b` per file | recount of section 2 | section 14 |
| reading `/lab/stats?format=flat` after a manual run | the counters the tests assert | [07-CONFIGURATION.md](07-CONFIGURATION.md) |
| optional `grpcurl -plaintext -import-path ... -proto ...` | an independent gRPC client (UNVERIFIED, C-18; not required) | `scripts/grpc.sh` header |
| optional `curl --http2 -w '%{http_version}'` against 20403 | ALPN from another client (C-07) | S04-08 |

## 12. Pending tests (P-01 to P-14)

Not written yet; each closes a gap of section 9 and names the defect it relates to.

| ID | Test to add | Related |
|---|---|---|
| P-01 | strengthen `Http2CleartextTest`: prior-knowledge or upgrade request that MUST report HTTP/2, or an explicit assumption that skips with a message when the JDK client cannot upgrade | C-04, item 14 |
| P-02 | gRPC `GetEta` deadline and cancel on the `mvc-virtual` context | `VirtualThreadModeTest`, ADR-015 |
| P-03 | Host header test: pin today's behaviour (a request with a foreign `Host` is served) and invert it when validation is added | item 13 |
| P-04 | pin the MVC answer of POST to an unknown `/api/v1` path (405) next to the reactive 404 | item 17 |
| P-05 | container-level rejection on MVC (bad percent-encoding in the path) pinned to Boot's body and no `X-Request-Id` | item 16 |
| P-06 | WebFlux accepts a UTF-16 body, MVC refuses it: pinned both ways | item 23 |
| P-07 | concurrent POSTs of one `eventId` through HTTP (servlet and WebFlux): exactly one 201, the rest 200 | ADR-014 |
| P-08 | keep-alive idle timeout (5 s) and 100-requests-per-connection limit at the socket level | item 14, ADR-010 |
| P-09 | scripts: a `shellcheck`-style or syntax run in CI (`bash -n`) and a test of `lib.sh` helpers (`kv`, `json_val`) | section 9 |
| P-10 | certificate material: SAN and validity of the generated PEM read back through `CertificateFactory` | item 6 |
| P-11 | reactive `maxInFlight` and thread assertions made independent of the test client's own thread count | `ReactiveNonBlockingTest` |
| P-12 | per-run random test token instead of the fixed constant | section 3 |
| P-13 | contract suite against a non-fresh fixture (make the suite self-contained) | item 22 |
| P-14 | a test of `RESERVE_MS` through the HTTP layer: the courier timeout equals `max(1, budget - 50)` observed from the fake courier's `lastDeadlineHeaderMs` and elapsed time | ADR-008 |

## 13. Mutation thinking: which test notices which defect

| Imagined defect | First test to fail | Not noticed by tests |
|---|---|---|
| the 50 ms reserve is removed | `DeadlineBudgetTest.courierTimeoutSubtractsTheReserve` | the HTTP-level effect is only visible as a few ms (P-14) |
| the courier call loses its timeout | `EtaTimeoutTest` 2 and 3, `ReactiveEtaTest` 3 and 4 (504 never arrives), `UnboundedBaselineTest` shows the contrast | |
| gRPC stops cancelling the courier call | `GrpcDeadlineAndCancelTest` 2 and 3 | |
| MVC starts cancelling on disconnect | `RestDisconnectIsNotCancelledTest` fails on purpose | update item 7 |
| a JSON property is renamed | `RestApiTest`, `ContractSuiteTest`, `ProtocolParityTest`, `HttpContractSuite` | |
| the cursor format changes | `CursorTest` 3, `PaginationApiTest`, `ProtocolParityTest` 3 | |
| a fixture formula changes | `FixtureTest`, `RestApiTest` 1 and 2, `TrackingServiceTest` 1 | |
| unknown properties are accepted | `CourierEventApiTest` 7, `ReactiveValidationTest` 9 | |
| the `Content-Length` check is dropped | `CourierEventApiTest` 21 to 23 | |
| the token is compared with `equals` | nothing | timing side channel (no test) |
| lab endpoints leak into a normal start | `SecureDefaultsTest` 1, `ReactiveSecureDefaultsTest` 10 and 11 | |
| the server binds to 0.0.0.0 | `SecureDefaultsTest` 5 (packaged default), `ReactiveSecureDefaultsTest` 15 | a bind made in code instead of properties (the gRPC and TLS binds are checked by reading, not by a socket test) |
| the TLS connector stops offering `h2` | `TlsTest.httpsNegotiatesHttp2ThroughAlpn` | |
| TLS 1.1 is enabled | maybe `TlsTest.aTls11ClientFailsTheHandshake` (weak, see section 4.10) | S04-08 with `openssl s_client -tls1_1` when supported |
| the virtual-thread switch stops working | `VirtualThreadModeTest.handlerThreadsAreVirtualAfterTwentyRequests` | gRPC on virtual threads (P-02) |
| a WebFlux handler blocks an event loop | `ReactiveNonBlockingTest` (time and thread bounds) | |
| the WebClient pool is too small again (item 28) | `ReactiveNonBlockingTest` on a small machine | |
| an event is appended twice under a race | `TrackingServiceTest` 37 and 38 | the HTTP race (P-07) |
| REST and gRPC drift apart | `ProtocolParityTest` 1 to 4, S04-01 | |
| the old reader breaks on the v1.1 fields | `ProtoCompatibilityTest` 1 to 4 | |

## 14. Verification commands (for the checks)

```bash
# working directory: week-04 (nothing here modifies files; the first run needs internet access)

# 1. recount of test methods per file (PREDICTED: 330 in total; comments that mention the annotation can raise it)
grep -rc --include='*Test.java' '@Test\b' backend | grep -v ':0$'
# PREDICTED per file (path shortened): ParcelIdTest 6, CursorTest 8, FixtureTest 11, TrackingServiceTest 38, RequestValidationTest 11,
# DeadlineBudgetTest 7, ContractCheckerTest 14, ProtoCompatibilityTest 8, ConnectionReuseTest 2, ContractSuiteTest 6, CourierEventApiTest 23,
# EtaTimeoutTest 10, GrpcApiTest 11, GrpcDeadlineAndCancelTest 4, Http2CleartextTest 2, PaginationApiTest 5, ProtocolParityTest 4,
# RequestStatsTest 10, RestApiTest 17, RestDisconnectIsNotCancelledTest 1, SecureDefaultsTest 7, TlsTest 9, UnboundedBaselineTest 4,
# ValidationTest 11, VirtualThreadModeTest 4, ReactiveCancellationTest 2, ReactiveEtaTest 7, ReactiveNonBlockingTest 1,
# ReactiveRestApiTest 10, ReactiveSecureDefaultsTest 9, ReactiveStatsTest 6, ReactiveValidationTest 14, CourierSimTest 15, ArgsTest 7,
# CliDispatchTest 7, ConnBenchHttpTest 3, ContractMutationTest 3, PercentilesTest 6, SerBenchTest 3, SlowLoadTest 4

# 2. syntax-only check of every script and scenario (does not run them)
for f in scripts/*.sh scenarios/*.sh; do bash -n "$f" && echo "ok $f"; done

# 3. the unit modules first (fast, no Spring): PREDICTED tests_run=95, 8, 15, 33 and exit status 0
bash scripts/test.sh --module core
bash scripts/test.sh --module grpc-contract
bash scripts/test.sh --module courier-sim
bash scripts/test.sh --module lab-tools

# 4. the Spring modules: PREDICTED tests_run=130 and 49
bash scripts/test.sh --module tracking-mvc
bash scripts/test.sh --module tracking-reactive

# 5. everything: PREDICTED tests_run=330 failures=0 errors=0 skipped=0 maven_exit_status=0
bash scripts/test.sh
```

If a count differs, do not edit the expectation: read `backend/<module>/target/surefire-reports/*.txt` for the class that differs, check for a stale report file, and record the result in section 15.

## 15. Results template (blank)

| Run field | Value |
|---|---|
| date and time | |
| machine, macOS version, JDK (`java -version`), Maven (`mvn -v`) | |
| command | |
| `maven_exit_status` | |

| Module | Expected (PREDICTED) | tests_run | failures | errors | skipped | Notes |
|---|---|---|---|---|---|---|
| core | 95 | | | | | |
| grpc-contract | 8 | | | | | |
| tracking-mvc | 130 | | | | | |
| tracking-reactive | 49 | | | | | |
| courier-sim | 15 | | | | | |
| lab-tools | 33 | | | | | |
| all | 330 | | | | | |

| Class that failed | Method | Failure text (first line) | Timing test? (section 7) | Cause | Action |
|---|---|---|---|---|---|
| | | | | | |

Scenario results (from `run-scenario.sh all`), blank:

| Scenario | Predicted assertions | Result | assertions | failed | Notes |
|---|---|---|---|---|---|
| S04-01 | 11 | | | | |
| S04-02 | 32 | | | | |
| S04-03 | 16 | | | | |
| S04-04 | 24 | | | | |
| S04-05 | 12 | | | | |
| S04-06 | 7 | | | | |
| S04-07 | 8 | | | | |
| S04-08 | 10 + 1 conditional | | | | |
| S04-09 | 9 | | | | |
| S04-10 | 9 | | | | |
| S04-11 | 8 + 1 conditional | | | | |
| S04-12 | 12 | | | | |

## 16. Limitations (summary) and doubts

- GENERATED / NOT EXECUTED: no test was compiled or run; every green or red statement above is a prediction.
- Timing-dependent assertions exist (section 7); their tolerances are PREDICTIONS, tied to check C-20 (M1 Mac).
- The suite proves nothing about throughput, latency percentiles, a second instance, a real network or TLS interoperability beyond the JDK client.
- Doubts found while recounting (not in 17 section 8): (1) the tests use a fixed courier token constant `COURIER_TOKEN` in `AbstractMvcTest` (and the same literal in `AbstractReactiveTest`); it is a non-secret test value, but Week 03 generated a random one per JVM and a scanner may flag the literal (P-12); (2) `SecureDefaultsTest.theServerIsBoundToTheLoopbackAddress` reads a property that the test annotation itself sets, so it is only meaningful together with `thePackagedDefaultIsLoopbackToo`; (3) `TlsTest.aTls11ClientFailsTheHandshake` can pass because the JDK client refuses TLS 1.1 before any server contact; (4) the `ErrorBody` type is a record, not an enum: the 21 error codes are string literals spread over the code, so no single test can enumerate them (the contract suite and `ValidationTest` 11 cover most of them).
