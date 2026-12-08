# 10 Testing strategy (OrderTown modular shop)

> **Status: GENERATED / NOT EXECUTED.** Nothing in this document was compiled, run or measured. Every count was RECOUNTED by reading the test sources (a grep for `@Test` at the start of a line gives the same totals; the recount commands for the Mac are in the section "Recounting on the Mac (check C-19)"). Every pass is PREDICTED. There is no database in Week 07, so no test is skipped for lack of one; nothing here is guarded by an environment variable. Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, build-helper-maven-plugin 3.6.0 or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac".
> Related: [09-SCENARIOS.md](09-SCENARIOS.md) (S07-05 runs the architecture suites described here; S07-01 .. S07-04 and S07-06 .. S07-11 repeat their properties over real JVMs), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-03, C-05, C-08, C-17, C-18, C-19; known defects in its section 8), [08-RUNBOOK.md](08-RUNBOOK.md), [02-SETUP.md](02-SETUP.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [ADR-002](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [ADR-003](adr/ADR-003-module-public-api-and-internal-package-convention.md), [ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md).

## Contents

1. Strategy: what each kind of test is for, and the naming rules
2. The numbers: per app, own and with the contract suites; differences from earlier figures
3. The test pyramid of each app
4. The shared contract suites and how they are compiled into each app
5. Test classes of the modular app
6. Test classes of the baseline
7. Test classes of the fulfilment service
8. ArchUnit rules and violation probes
9. Helper classes
10. Running the tests: selectors, the summary line, Spring contexts
11. Recounting on the Mac (check C-19)
12. What is not tested
13. Results (blank)

## 1. Strategy: what each kind of test is for, and the naming rules

The week builds ONE shop twice (a modular monolith and a tightly coupled baseline) and extracts one module into a service. The tests ask four different questions at four different distances from the code, and the file name tells which one:

| Kind | Naming rule | Question it answers | Needs | Where |
|---|---|---|---|---|
| Plain test | `*PlainTest`; the file has NO `org.springframework` import and starts no Spring context | do the rules (domain, state machine, bus, subscribers, stores, shared kernel, strict JSON, lab guard decision) work with no framework? | JUnit only; hand-written fakes, no Mockito | all three apps (333 tests: 245 modular, 40 baseline, 48 service) |
| Adapter test | `*AdapterTest`; opens a socket, no Spring | does an adapter keep its promises against a fake server? | the JDK `com.sun.net.httpserver.HttpServer` on port 0, loopback | `HttpFulfilmentPortAdapterTest` (20) |
| Architecture test (boundary) | `ModuleBoundaryTest`, `BaselineShapeTest`; plain JUnit calling the ArchUnit core library | does the production code obey the module rule (modular), and does the baseline really contain the tangle the lab claims? | ArchUnit 1.4.1 (UNVERIFIED, C-02), no Spring | modular 27, baseline 8 |
| Violation probe | `ModuleBoundaryViolationProbeTest` plus TEST-ONLY classes in packages named `probe` | can each rule actually fail? | the same, plus the seven probe classes | modular 13 |
| Contract run | `*ContractTest extends` a shared abstract suite (`OrderTownContract`, `ShipmentContract`); a Spring context on a random loopback port | do the apps behave identically at the HTTP boundary, and does the service honour the contract the monolith's client relies on? | a Spring context, no database | `ModularContractTest` and `BaselineContractTest` (60 inherited each), `ServiceContractTest` (20 inherited) |
| Spring-context test | `Modular*Test`, `Baseline*Test`, `Lab*Test` (names that do not end in `PlainTest`) | event-driven behaviour, lab flag, lab modes, remote mode and the baseline flaw through real HTTP | a Spring context, a random port; remote mode also a fake `HttpServer` | modular 39, baseline 8, service 12 |
| Scenarios | `scenarios/S07-NN.sh` | the same properties across real JVMs, plus what a unit test cannot see (startup refusal, the Coupling tool, three processes) | see [09-SCENARIOS.md](09-SCENARIOS.md) | outside Maven |

Design decisions that follow from the purpose of the week:

- **No Mockito, no mocking library, no database, no Spring Data.** The module APIs and ports are small interfaces; the tests implement them by hand (a recording `EventPublisher`, a fake `FulfilmentPort`, fakes of `CatalogApi` and `InventoryApi`, fake module APIs for the consistency report). Whether a structure makes that easy is the thing being compared: the modular plain tests replace a neighbour with a one-line fake of its API; the baseline cannot build any service alone (`TangleFixture` wires the whole tangle by hand, and the class headers say so honestly: "this is NOT an isolated unit test").
- **The Spring context is started by as few classes as possible.** Modular: `ModularContractTest` and `ModularBehaviourTest` carry the same property set (`ordertown.lab.enabled=true`) and so share ONE cached context (ASSUMPTION: Spring's test context cache keys on the configuration; verify on the Mac); `ModularLabOffTest` (flag false) and `ModularRemoteModeTest` (mode remote, a dynamic URL) each need their own. Baseline: `BaselineContractTest` and `BaselineFlawTest` share one. Service: `ServiceContractTest`, `LabModesTest` (own property `fulfilment.lab.slow-ms=150`) and `LabOffTest` (lab off).
- **Probes are production-invisible.** A violating class lives under `src/test/java/.../probe` and is never instantiated or annotated; `ImportOption.DoNotIncludeTests` keeps it out of the production import. A rule that judges the ACCESSED side or compares slices needs both ends in the import, so the probe test imports the whole production set and then re-imports it class by class together with ONE probe (17 section 8 item 7).
- **The black-box suites never import Spring or any app class.** They talk HTTP through `ContractClient` (JDK `HttpClient`) and parse with Jackson 3 (`tools.jackson.databind`, UNVERIFIED: verify on the Mac that the Boot 4 test classpath provides it, check C-01).
- **Time is never asserted except as a guard against a hang.** `@Timeout` annotations appear on the concurrency tests, on every class that opens a socket or starts a context, and on the contract concurrency tests (90 s), the remote-mode tests (class-level 120 s) and the slow-mode tests. Barriers and latches with bounded waits replace sleeps; the only sleep-like behaviours are the service's own `SLOW` mode (`LabModesTest` uses 150 ms) and the fake server of the adapter test, which blocks on a latch the test releases.
- **Honest scope.** The lab-off and loopback behaviours of the whole process, the startup refusal through `java -jar`, the Coupling tool itself and the multi-process extraction are covered by scenarios only (S07-12, S07-09 .. S07-11); the ArchUnit rules see static class-file dependencies only (17 section 8 item 6).

## 2. The numbers: per app, own and with the contract suites; differences from earlier figures

Counts are declared `@Test` methods recounted by reading each file. "Own" means declared inside the app's own test tree; the two shared suites are declared once under `contract/` and are EXECUTED once per app that extends them.

| App | Plain classes | Plain tests | Adapter tests | Architecture and probe tests | Spring-context tests (own) | Own total | Contract run (inherited, executed) | Executions with contract |
|---|---|---|---|---|---|---|---|---|
| modular (`apps/modular`) | 32 | 245 | 20 (`HttpFulfilmentPortAdapterTest`) | 40 (`ModuleBoundaryTest` 27, `ModuleBoundaryViolationProbeTest` 13) | 39 (`ModularBehaviourTest` 27, `ModularRemoteModeTest` 8, `ModularLabOffTest` 4) | **344** | 60 (`OrderTownContract` via `ModularContractTest`, 0 own) | **404** |
| baseline (`apps/baseline`) | 12 | 40 | 0 | 8 (`BaselineShapeTest`) | 8 (`BaselineFlawTest`) | **56** | 60 (`OrderTownContract` via `BaselineContractTest`, 0 own) | **116** |
| fulfilment service (`apps/fulfilment-service`) | 5 | 48 | 0 | 0 | 12 (`LabModesTest` 8, `LabOffTest` 4) | **60** | 20 (`ShipmentContract` via `ServiceContractTest`, 0 own) | **80** |
| **total** | 49 | 333 | 20 | 48 | 59 | **460** | 140 | **600** |

Arithmetic check of each row: modular 245 + 20 + 40 + 39 = 344; baseline 40 + 8 + 8 = 56; service 48 + 12 = 60; column totals 245 + 40 + 48 = 333 plain, 40 + 8 = 48 architecture and probe, 39 + 8 + 12 = 59 Spring-context; 333 + 20 + 48 + 59 = 460; executions 344 + 60 = 404, 56 + 60 = 116, 60 + 20 = 80, 404 + 116 + 80 = 600.

The two shared suites declare 60 (`OrderTownContract`) and 20 (`ShipmentContract`) tests, 80 in all, so 460 own + 80 declared once under `contract/` = 540 declared `@Test` methods in the whole week (a grep over every test tree and `contract/` gives 540). Executed with the suites run where they are used (60 twice, 20 once): 460 + 60 + 60 + 20 = 600.

PREDICTED (ESTIMATE; it holds if JUnit reports every inherited method once per subclass, standard behaviour, verify on the Mac): `bash scripts/test.sh all` prints `app=modular tests_run=404 failures=0 errors=0 skipped=0`, `app=baseline tests_run=116 failures=0 errors=0 skipped=0`, `app=fulfilment tests_run=80 failures=0 errors=0 skipped=0` and `total tests_run=600 failures=0 errors=0 skipped=0`. The abstract suites `OrderTownContract` and `ShipmentContract` do not match Surefire's default include patterns (their names do not end in `Test`) and are abstract, so they are not run on their own.

**Differences from the figures given to the authors of this document.** Every per-app number agrees: modular 344 (shared and platform plain tests 69; catalog, inventory and ordering 91; billing and fulfilment 105 including `HttpFulfilmentPortAdapterTest` 20 and `PortSelectionPlainTest` 5; `ModuleBoundaryTest` 27, `ModuleBoundaryViolationProbeTest` 13, `ModularBehaviourTest` 27, `ModularLabOffTest` 4, `ModularRemoteModeTest` 8), baseline 56 (`BaselineFlawTest` 8, `BaselineShapeTest` 8, 40 plain), service 60, the contract suites 60 and 20, own total 460, and the per-app executions 404, 116 and 80. ONE figure differs: the instructions stated "declared including the contract suites run 580"; the sum of their own per-app figures is 404 + 116 + 80 = 600, and 460 + 60 + 60 + 20 = 600. The number 580 is an arithmetic slip; this document uses 600. (Week 06 had the same kind of reviewer slip, see its verification document.) Also recounted: the plain-test split (245 `*PlainTest` tests in 32 modular classes; of the 105 billing and fulfilment tests, 85 are plain and 20 are the adapter test) is new detail, not a difference.

Per package, modular (recounted): `shared` 23 (`SharedKernelPlainTest` 5, `ApiJsonPlainTest` 11, `LabGuardPlainTest` 7), `platform` 46 (`EventLogPlainTest` 4, `FailureSwitchPlainTest` 4, `InProcessEventBusPlainTest` 14, `StartupChecksPlainTest` 9, `ConsistencyReportPlainTest` 11, `ApiExceptionHandlerPlainTest` 4); together 69. `catalog` 5, `inventory` 23, `ordering` 63; together 91. `billing` 38, `fulfilment` 67 (47 plain plus `HttpFulfilmentPortAdapterTest` 20); together 105. The four top-level Spring classes and the two architecture classes: 27 + 13 + 27 + 4 + 8 = 79. 69 + 91 + 105 + 79 = 344.

Prediction of the Coupling keys that count tests (ESTIMATE; `tools/Coupling.java` scans `src/test/java` of the app only, not `contract/`, and counts `@Test` annotations after stripping comments and strings; a file is "with Spring" when it imports `org.springframework`): modular `test_files` 47, `test_methods` 344, `tests_with_spring` 5 (`ModularBehaviourTest`, `ModularContractTest`, `ModularLabOffTest`, `ModularRemoteModeTest` and the probe `SharedKernelUsesSpring`, which imports Spring on purpose), `tests_plain` 42; baseline `test_files` 16, `test_methods` 56, `tests_with_spring` 2 (`BaselineContractTest`, `BaselineFlawTest`), `tests_plain` 14. The files counted are every `.java` file of the tree, helpers and probes included (`ArchitectureRules`, `TangleFixture`, the seven probes). Blank until run (C-17, C-19).

## 3. The test pyramid of each app

The pyramid is shaped by what each structure allows, not by a rule of thumb. Widths below are the declared test counts; they are not a quality score.

```mermaid
flowchart TB
    subgraph MOD["modular app (344 own, 404 executions with the contract)"]
        direction TB
        M1["Spring-context and contract: ModularContractTest 60 (inherited), ModularBehaviourTest 27, ModularRemoteModeTest 8, ModularLabOffTest 4 : 99 executions"]
        M2["Architecture and probes: ModuleBoundaryTest 27, ModuleBoundaryViolationProbeTest 13 : 40, no Spring, ArchUnit"]
        M3["Adapter: HttpFulfilmentPortAdapterTest 20 against a SIMULATED service (JDK HttpServer)"]
        M4["Plain tests: 245 in 32 *PlainTest classes, no Spring import, hand-written fakes of the module APIs"]
        M1 --- M2 --- M3 --- M4
    end
    subgraph BAS["baseline (56 own, 116 executions with the contract)"]
        direction TB
        B1["Spring-context and contract: BaselineContractTest 60 (inherited), BaselineFlawTest 8 : 68 executions"]
        B2["Shape test: BaselineShapeTest 8 (asserts the tangle EXISTS)"]
        B3["Plain tests: 40 in 12 classes, 3 of the 4 services only testable through TangleFixture (the whole tangle wired by hand)"]
        B1 --- B2 --- B3
    end
    subgraph SVC["fulfilment service (60 own, 80 executions with the contract)"]
        direction TB
        S1["Spring-context and contract: ServiceContractTest 20 (inherited), LabModesTest 8, LabOffTest 4 : 32 executions"]
        S2["Plain tests: 48 in 5 classes (shipment rules, strict reader, store, startup checks, lab guard decision)"]
        S1 --- S2
    end
```

Reading the pyramids (PREDICTED shape, no speed claim): the modular app has the widest base of tests that need no framework (245 plain tests) because every module hides behind an interface the test can fake; the baseline has a smaller plain base of which most "plain" tests exercise the whole tangle (the class headers of `OrderServicePlainTest`, `BillingServicePlainTest`, `ShipmentServicePlainTest` and `InventoryServicePlainTest` say so); the service is small enough that its plain tests cover the rules, the reader and the store completely. The criterion for "easier to test" in this week is the one the Coupling tool also reports: the number of collaborators a test must build to exercise one class (a count, not a duration). The PREDICTED direction is that modular needs fewer; it would be wrong if, once run, the plain-test setup code of the modular classes turned out to wire as many fakes as `TangleFixture` wires real classes.

## 4. The shared contract suites and how they are compiled into each app

`contract/src/test/java/com/senior/ordertown/contract/` holds four files and no `pom.xml`:

| File | Lines (read) | Role |
|---|---|---|
| `OrderTownContract.java` | 1076 | the abstract suite of the order API: 60 `@Test` methods, `@BeforeEach resetToFixture()` (`POST /lab/reset` with the lab header), `@AfterEach disarmFailure()`; both hooks `protected`; abstract `baseUrl()` and `expectedApplication()` |
| `ShipmentContract.java` | 493 | the abstract suite of the fulfilment service: 20 `@Test` methods, `@BeforeEach resetService()` (`POST /lab/reset`, then mode `NORMAL`), `@AfterEach restoreNormalMode()`; abstract `baseUrl()` |
| `ContractClient.java` | 101 | a thin JDK `HttpClient` wrapper with a `Response` record (status, body, headers); no Spring |
| `Json.java` | 61 | helpers over Jackson 3: `tree`, `str`, `num`, `names` and the like |

**Compilation.** The poms of `apps/modular` and `apps/baseline` declare `org.codehaus.mojo:build-helper-maven-plugin` 3.6.0 with the goal `add-test-source` and the source `${project.basedir}/../../contract/src/test/java`; `apps/fulfilment-service` adds the same folder. All three poms use Boot parent 4.0.0 (UNVERIFIED, C-01) and surefire `forkCount` 1, `reuseForks` true. The folder is therefore compiled INTO each app's test classes: the three builds stay independent (no shared parent, no aggregator, no shared artifact), but the shared source folder is a coupling point (17 section 8 item 8; whether the plugin version resolves is UNVERIFIED, C-03). `OrderTownContract` therefore also compiles into the fulfilment service's test classes (harmless, never extended there; ASSUMPTION: its Jackson 3 and JUnit imports resolve on the service's test classpath, which has the same starters). The contract package may only depend on JUnit, the JDK and Jackson 3 (no Spring). `build.sh` uses `-Dmaven.test.skip=true`, which skips test COMPILATION too, so a broken test source cannot block the lab jars (17 section 8 item 15).

**Binding to an app.**

| Class | App | Annotations | Extra |
|---|---|---|---|
| `ModularContractTest extends OrderTownContract` | modular | `@SpringBootTest(webEnvironment = RANDOM_PORT, properties = {"ordertown.lab.enabled=true"})` | `baseUrl()` is `http://127.0.0.1:` plus the `@LocalServerPort`; `expectedApplication()` `modular`; 0 own tests |
| `BaselineContractTest extends OrderTownContract` | baseline | the same, lab enabled | `expectedApplication()` `baseline`; 0 own tests |
| `ServiceContractTest extends ShipmentContract` | service | `@SpringBootTest(RANDOM_PORT)` with `fulfilment.lab.enabled=true` | 0 own tests |

The package of `@LocalServerPort` in Boot 4.0.0 is UNVERIFIED (C-01). None of these class names ends in `PlainTest` because each starts a context, so `-Dtest='*PlainTest'` never selects them.

**What the 60 tests of `OrderTownContract` assert** (real method names in the sections below; only status and the `error` code are compared for failures, message texts are free; the field ORDER is asserted on the raw text):

| Group | Count | Tests (shortened names) |
|---|---|---|
| reads and the happy path | 18 | products listed in id order with the pinned fields; unknown or ill-formed product id 404; stock listed; health UP and JSON bodies; the standard order with the exact body in contract order; order lines keep request order; the invoice with the tax rule; the shipment; stock on hand 3 and nothing reserved; read back equals created; lists empty before any order; lists in id order; id formats; customer ids of allowed shapes; a JSON content type with a UTF-8 charset; tax of one notebook 4500; the half-up formula for every fixture quantity; the invoice of a mixed order |
| validation, order of checks and line rules | 19 | non-JSON media type 415; malformed JSON; trailing token; duplicate property; unknown field; string quantity; quantity beyond the int range; other wrongly typed values; lines that are not an array of objects; missing field; empty and non-object bodies; ids that do not match their regex (all 400 `invalid_request`); id patterns before the line rules; no lines or more than five (422 `invalid_lines`) before product existence; exactly five lines pass; duplicate product 422; quantity below 1 or above 100 (422 `invalid_quantity`); the first bad quantity decides and comes before existence; the boundaries 1 and 100 pass |
| product existence and stock | 6 | unknown product 404; existence before stock; insufficient stock for 6 notebooks or 2 lamps 422; an order of exactly the stock succeeds and nothing is left; all or nothing when any line fails; a rejected order leaks no reservation |
| order lookup and lifecycle | 5 | unknown or ill-formed order id 404; invoice or shipment of an unknown order 404; cancel of a shipped order 409 `invalid_transition`; cancel twice 409 both times; cancel of an unknown or malformed id 404 |
| http shape | 3 | every error body has exactly `status`, `error`, `message` in order; unknown path 404 `not_found`; wrong method 405 `method_not_allowed` |
| concurrency | 2 | ten parallel orders for the only lamp yield exactly one success; eight parallel orders for five notebooks yield exactly five (`@Timeout(90)` each) |
| lab and consistency | 7 | lab reset restores the fixture and clears everything; lab info names the application with the pinned shape; a lab POST without the header answers 400 and changes nothing; `fail` accepts the shared listener names (billing, fulfilment, none) and shows them in info; `fail` rejects an unknown listener and keeps the setting; consistency has the pinned shape and is consistent after the standard order; consistency stays true after a mix of accepted and rejected orders |
| **total** | **60** | 18 + 19 + 6 + 5 + 3 + 2 + 7 |

**What the 20 tests of `ShipmentContract` assert**: create (4): 201 with the exact body in contract order, ids and tracking codes follow the sequence, a GET answers 200 with the created object, a GET of an unknown order 404 `shipment_not_found`; idempotency (3): replay answers 200 with the same body, the header `Idempotent-Replay: true` and no new shipment, replay is decided by the lines and not by the request text, the same order with different lines 409 `shipment_conflict`; validation (7): 415, malformed and non-object bodies, unknown and duplicate and missing properties, wrongly typed values, an `orderId` that does not match its regex (all 400 `invalid_request`), no lines or more than five (422 `invalid_lines`), quantity limited to 1 through 100; shape (1): error bodies have exactly `status`, `error`, `message`, the 404 and 405 shapes and health UP; lab (2): reset restarts the sequence, mode and info have the pinned shapes and unknown modes are rejected; modes (3): `FAIL` answers 503 for every shipment request while health stays up, `EVOLVED` adds `estimatedDeliveryDays` after `status` and keeps the required fields, `SLOW` still answers correctly (correctness only, because the suite cannot set `fulfilment.lab.slow-ms` and so asserts no elapsed time; the bound is `LabModesTest` and S07-10). 4 + 3 + 7 + 1 + 2 + 3 = 20.

**What the suites do NOT do.** `OrderTownContract` does not assert the next order id after a rejection (the modular app burns an id and the baseline does not, 17 section 8 items 16 and 19), the HTTP `Location` behaviour (none), the `/lab/events`, `/lab/redeliver*` endpoints (modular only; the baseline answers 404; covered by `ModularBehaviourTest` and S07-06 to S07-08), the injected-failure outcome (modular 201 versus baseline 500 `order_failed`; `ModularBehaviourTest` and `BaselineFlawTest` pin each side, S07-07), protocol-level errors that Tomcat rejects before a controller (17 section 8 item 26), or a wrong HTTP method on the service in `FAIL` mode (item 21). `ShipmentContract` covers the service over HTTP only; the in-process `LocalFulfilmentPort` is covered by its own plain tests, so parity of the two implementations rests on S07-09 (17 section 8 items 11 and 12) and they differ on a repeated `orderId` with different lines (item 24).

## 5. Test classes of the modular app

Folder: `apps/modular/src/test/java/com/senior/ordertown/`. 47 files: 32 `*PlainTest` classes, `HttpFulfilmentPortAdapterTest`, `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest`, `ModularBehaviourTest`, `ModularContractTest`, `ModularLabOffTest`, `ModularRemoteModeTest`, the helper `ArchitectureRules` and seven probe classes. Own total 344, contract 60 on top.

### 5.1 shared kernel and platform (plain, 69)

| Class (package) | Tests | What it proves |
|---|---|---|
| `SharedKernelPlainTest` (`shared`) | 5 | `DomainException` carries kind, code and message and rejects nulls; the envelope's `type()` is the payload's simple name for all four events; events copy their lines so a logged event cannot change; the fixture has the two products in order and is unmodifiable; `StockLine` is a value record |
| `ApiJsonPlainTest` (`shared.web`) | 11 | writing keeps record declaration order, map insertion order and nested lists; the error body has exactly three fields in contract order; `parseObject` accepts an object and rejects every bad shape (duplicate keys, trailing tokens, root not an object); the byte-array variant rejects bad UTF-8, empty and oversize bodies (the request limit is 16 KiB); `requiredText` accepts strings only; `requiredInt` accepts only integral numbers that fit an int; required array and the unknown-field check (the helpers of 17 section 8 item 25); the timestamp is UTC ISO with seconds only; the content type must be JSON and the charset UTF-8 |
| `LabGuardPlainTest` (`shared.web`) | 7 | lab paths are recognised also when disguised; the host must be a loopback name with the connection port; flag off is 404 for every method BEFORE host or header are looked at; a wrong or missing host is 403 before the header check; a POST needs the header with the exact value `1`; a GET needs no header; the rejection body is the contract error body |
| `EventLogPlainTest` (`platform.bus`) | 4 | keeps at most the last 1000 events, oldest first; keeps the latest delivery per subscriber in delivery order; recording for an unknown or dropped event is ignored; the snapshot is detached and `clear` empties the log |
| `FailureSwitchPlainTest` (`platform.bus`) | 4 | starts disarmed; an armed failure is sticky and hits only the named subscriber; unknown listeners are refused and the armed state kept; every valid value is accepted and a reset disarms |
| `InProcessEventBusPlainTest` (`platform.bus`) | 14 | sequential `EVT-` ids and second-precision time; subscribers sorted by name, not by lookup order; an event published by a handler is delivered after the current event finished; FIFO also for nested publishes; a failing subscriber is isolated and recorded `FAILED` with the class name only; the injected failure is thrown BEFORE the subscriber code runs; it is sticky and the reset clears it, the log and the sequence; `redeliver` re-sends to every subscriber without a new id; unknown event is `event_not_found`; `redeliverFailed` retries only the failed pairs in event order and counts those that fail again; events published by a retried handler are delivered right after the retry; the subscriber list is looked up lazily and once; exclusive sections are re-entrant and release the lock on failure |
| `StartupChecksPlainTest` (`platform.config`) | 9 | accepts the shipped defaults and loopback URLs; refuses an unknown or missing mode, `remote` without a URL, every non-loopback or malformed URL, timeouts outside 100..10000 or missing, any `server.address` but `127.0.0.1`; messages name the property and never echo the value; the rules run in the documented order (mode, URL, timeouts, address) |
| `ConsistencyReportPlainTest` (`platform.consistency`) | 11 | against hand-written fake module APIs: the fresh fixture and the standard order are consistent; a stuck order is counted but is not a violation; every stock-row invariant has its own text; reserved equals the quantity held by `CONFIRMED` and `INVOICED` orders; on hand equals initial minus shipped; a `CANCELLED` order must have no invoice or shipment (the detector of known defect 18); no double invoice and `INVOICED` or `SHIPPED` needs one; a shipped order needs exactly one shipment; a missing fixture product is reported and the four duplicate counters come from the four modules; the JSON field order |
| `ApiExceptionHandlerPlainTest` (`platform.web`) | 4 | every error kind maps to its own status (400, 404, 409, 422); framework failures use the contract codes and always the three-field body; a `DomainException` becomes its status, code and message; an unexpected exception is 500 `internal_error` without any detail (never an exception class or stack in the body) |

Note: the handler test and the lab guard test import no Spring type; the controllers' plain tests read their `ResponseEntity` through `var` so the files need no framework import (this is why they count as plain for the Coupling key `tests_plain`).

### 5.2 catalog, inventory, ordering (plain, 91)

| Class (package) | Tests | What it proves |
|---|---|---|
| `InMemoryCatalogPlainTest` (`catalog.internal`) | 4 | the two fixture products ordered by id; a known product is found and an unknown or null id is not; the list is immutable and a reset changes nothing; the catalog and inventory fixtures describe the same products |
| `CatalogControllerPlainTest` (`catalog.internal.web`) | 1 | the product response shape and field order |
| `InMemoryInventoryPlainTest` (`inventory.internal`) | 14 | fixture ordered by product id; reserve moves units from available to reserved; insufficient stock throws `UNPROCESSABLE` naming the line; ALL OR NOTHING across lines; the first failing line in line order decides; the same product twice in one call counts cumulatively; reserve is idempotent per order id and a released order is not re-reserved; commit reduces on hand and reserved and is idempotent; release frees reserved units and keeps on hand and is idempotent; commit after release (and the reverse, and unknown orders) change nothing; defensive checks on empty lines and quantities below 1; reset restores the fixture and zeroes the counter; a latch-synchronised race for the last unit has exactly one winner and stock never goes negative (`@Timeout(30)`) |
| `InventorySubscriberPlainTest` (`inventory.internal`) | 8 | commit on `OrderShipped`, release on `OrderCancelled`, idempotence by event id AND by reservation state, the duplicate counter, replays |
| `InventoryControllerPlainTest` (`inventory.internal.web`) | 1 | the stock response shape and field order |
| `InMemoryOrderStorePlainTest` (`ordering.internal`) | 7 | snapshots ordered by id; adding the same id twice fails; `moveTo` applies an allowed transition and returns lines and snapshot, rejects an invalid one and keeps the state, reports an unknown order; counter and reset; concurrent cancels have exactly one winner (`@Timeout(30)`) |
| `OrderIdSequencePlainTest` (`ordering.internal`) | 3 | ids count up from 1; a reset restarts at 1; concurrent callers never get the same id (`@Timeout(30)`) |
| `OrderPlainTest` (`ordering.internal`) | 9 | a line multiplies exactly; a new order is `CONFIRMED` and its total is the sum of line totals; an order without lines, a line with quantity below 1 and a line with an inconsistent total are rejected; a valid move changes the status and an invalid one does not; a cancelled order stays cancelled; stock lines mirror the order lines; the view is a snapshot |
| `OrderStatusPlainTest` (`ordering.internal`) | 4 | the state machine's rule table: all 16 (from, to) pairs of `canMoveTo` are pinned |
| `OrderServicePlainTest` (`ordering.internal`) | 22 | with fakes of `CatalogApi` and `InventoryApi` and a recording publisher: pricing and storing; the total is the sum of line totals without tax; `OrderConfirmed` carries lines and subtotal; the reserve uses the new order id; `place` returns the current view after synchronous delivery; ids count up; empty lines, more than five, a repeated product are `invalid_lines`; `invalid_lines` before `invalid_quantity` before product existence; quantity bounds 1 and 100; the first unknown product in line order and nothing reserved; insufficient stock names the first failing line and stores and publishes nothing; a rejected order may burn an id but never reuses one (17 section 8 items 16 and 19); cancel publishes `OrderCancelled` with the lines; cancel of an unknown order, an invoiced order (409, nothing published), twice (409); the duplicate counter reflects the store |
| `OrderSubscriberPlainTest` (`ordering.internal`) | 8 | forward transitions on `InvoiceIssued` and `OrderShipped`; other event types are not counted; the same event id twice is ignored and counted; a different event id for the same transition is ignored by STATE and counted; a shipment before an invoice is an invalid transition and ignored; late events after cancellation never move the order; an event for an unknown order is ignored and counted; reset forgets processed ids |
| `OrderControllerPlainTest` (`ordering.internal.web`) | 1 | the order response shape: field order follows the contract, not the alphabet |
| `OrderRequestParserPlainTest` (`ordering.internal.web`) | 9 | the strict order request reading: a standard order; empty lines, six lines and quantities outside the business range PASS the shape check (the service judges them, so the order of checks holds); empty, blank and malformed bodies, missing, wrongly typed and null fields, a quantity that is not an integral number fitting an int, unknown and duplicate properties and ids that do not match the pattern are `invalid_request`; the size limit and strict UTF-8 |

### 5.3 billing and fulfilment (105: plain 85, adapter 20)

| Class (package) | Tests | What it proves |
|---|---|---|
| `InvoiceServicePlainTest` (`billing.internal`) | 13 | tax rounds half up with integer arithmetic (`(subtotal * 18 + 50) / 100`); a negative subtotal is rejected and an overflowing one fails loudly instead of wrapping; the standard order gives the fixture invoice; `issuedAt` comes from the injected clock truncated to seconds; the second order gets the next invoice id; a repeated event id issues nothing and is counted; an order with an invoice gets no second one for a new event id; a cancelled order gets no invoice and burns no invoice id; a cancellation of an invoiced order keeps the invoice; a repeated cancellation is counted; queries delegate to the store; after a store reset the same event is processed again |
| `InMemoryInvoiceStorePlainTest` (`billing.internal`) | 9 | the first invoice id is 1 and ids increment by 1; `markProcessed` is true once then false; a saved invoice is found by order; the list is ordered by invoice id whatever the insertion order and is an immutable snapshot; the cancelled flag is per order; the ignored counter counts; reset clears everything a test could observe |
| `BillingSubscriberPlainTest` (`billing.internal`) | 11 | with a recording publisher: `OrderConfirmed` issues one invoice and publishes `InvoiceIssued` matching the stored invoice; the same envelope twice issues and publishes once; a new event id for an order that has an invoice publishes nothing; a confirmation after a cancellation publishes nothing; a cancellation after invoicing keeps the invoice; the whole log redelivered to a cancelled order changes nothing; unhandled types are ignored silently; two orders get two invoices in order; a zero subtotal still gets an invoice with zero tax. The mark-processed-before-publish order is item 23 of 17 section 8, not asserted |
| `BillingControllerPlainTest` (`billing.internal.web`) | 5 | the controller against a hand-written `BillingApi` |
| `FulfilmentSubscriberPlainTest` (`fulfilment.internal`) | 15 | with a fake `FulfilmentPort`: `OrderConfirmed` only remembers the lines; `InvoiceIssued` ships, records and publishes `OrderShipped` with the remembered lines; a port failure propagates (the bus records `FAILED`) and leaves no shipment and no event; a failed delivery is NOT marked processed so a redelivery ships; the same envelope twice ships once; a new invoice event for an already shipped order is ignored and counted; a cancelled order is never shipped; redelivering a cancelled order's whole log changes nothing; a cancellation after shipping keeps the shipment; repeated confirmation and cancellation are counted; an invoice before the confirmation fails until the confirmation arrives; `OrderShipped` is not its business; two orders through the real local port get sequential shipments |
| `InMemoryShipmentStorePlainTest` (`fulfilment.internal`) | 8 | idempotency keys, remembered lines (copied), cancelled orders, shipments, ordering, the counter, reset |
| `PortSelectionPlainTest` (`fulfilment.internal`) | 5 | the bean factories of `PortSelection` called directly: the in-process port ships through the ledger it was given; the ledger is resettable so a lab reset restarts the sequence; the remote bean method builds the HTTP adapter and rejects non-positive timeouts; an unsupported mode is refused with a message that names `ordertown.fulfilment.mode`. Which factory runs for which mode is the framework's job (conditional annotations) and is covered by the context tests and S07-12 |
| `ShipmentServicePlainTest` (`fulfilment.internal`) | 4 | a port receipt becomes the module's own `ShipmentView` stamped by the injected clock |
| `LocalFulfilmentPortPlainTest` (`fulfilment.internal.local`) | 10 | the first shipment is `SHP-000001`; the tracking code carries the six digits of the shipment id; carrier `SIMPOST`, status `SHIPPED`; the sequence advances per new order; shipping the same order twice returns the same receipt and creates no second shipment; the idempotency is per `orderId` and does NOT compare lines (the difference from the service, 17 section 8 item 24); a replay consumes no sequence number; reset restarts the sequence; the constructor rejects a null ledger; concurrent shipping of one order creates exactly one shipment (barrier, bounded waits, `@Timeout(30)`) |
| `ShipmentControllerPlainTest` (`fulfilment.internal.web`) | 5 | the controller against a hand-written `FulfilmentApi` |
| `HttpFulfilmentPortAdapterTest` (`fulfilment.internal.remote`) | 20 | against a fake service on the JDK `HttpServer` (port 0, loopback, stopped after each test, class `@Timeout(60)`): 201 and 200 accepted and mapped to a receipt; the request is a JSON POST to `/api/v1/shipments` with the contract body; a trailing slash of the base URL; an unknown field tolerated; every required field enforced; a blank or non-textual field rejected; status 500, 409 and 503 become `FulfilmentUnavailableException` without leaking the body; a success status other than 200 or 201 is not accepted; malformed JSON, trailing garbage, an empty or non-object body are unavailable; a RESPONSE body larger than the client's 64 KiB cap (64 * 1024 characters) is rejected even when valid (item 22 of 17 section 8); a receipt for another order is rejected; a slow server beyond the read timeout is given up on within a bound; a refused connection; an interrupted call becomes unavailable and restores the interrupt flag; non-positive timeouts refused |

### 5.4 Spring-context and architecture classes (79)

| Class | Tests | Context | What it proves |
|---|---|---|---|
| `ModuleBoundaryTest` | 27 | none | 6 guards and the 21 rule factories (section 8) on the production classes |
| `ModuleBoundaryViolationProbeTest` | 13 | none | a control, a probe-absence check and 11 probe tests (section 8) |
| `ModularBehaviourTest` | 27 | shared with the contract, lab on | through HTTP only: the standard order and its event log (three events in causal order, all delivered); a clean consistency report; the second order continues the sequences; rejected orders publish no event and reserve nothing; a billing failure leaves the order `CONFIRMED` with stock reserved, is recorded for that subscriber only, heals step by step with `redeliver-failed`, and `redeliver-failed` while still armed changes nothing; a fulfilment failure leaves the order `INVOICED` and heals in event order because the lines were remembered from the first event; cancel of an invoiced order is rejected and keeps the reservation; an inventory failure leaves stock reserved and the report names violations, then heals and restores the invariant; an ordering failure leaves the order `CONFIRMED` while invoice and shipment exist, then heals through `INVOICED` to `SHIPPED`; `OrderConfirmed` redelivered twice keeps one invoice and grows the counters; redelivering the whole log changes only the ignored counters; an unknown or malformed event id is rejected; cancel while billing is down releases the stock and leaves no invoice; a late `OrderConfirmed` after the cancel is ignored; `redeliver-failed` in log order issues an invoice for a cancelled order and the report detects it (known defect 18, pinned); the failure is sticky until `none`; an unknown listener is rejected and the switch kept; reset clears log, switch, processed sets and sequences; a lab POST needs the header and a GET does not; a foreign Host header is forbidden (`@Timeout(30)` on the last, `@Timeout(120)` on the class) |
| `ModularRemoteModeTest` | 8 | own (remote mode, fake `HttpServer`, `@DynamicPropertySource`) | `/lab/info` reports `remote`; the standard order gives the same numbers as in-process; a 503 leaves the order `INVOICED` with the delivery failed; `redeliver-failed` while the service is still down keeps it `INVOICED`; after recovery it ships exactly once; redelivering `InvoiceIssued` after shipping creates no second remote shipment; an evolved shipment with an unknown field is read tolerantly and the field does not leak; a malformed answer is a failed delivery, not a crash |
| `ModularLabOffTest` | 4 | own (lab flag false) | every method on every `/lab/**` path answers 404 `not_found` with the lab header present; a POST without the header is still a plain 404 because the flag is checked BEFORE the guard; other methods and unknown lab paths also 404; the business API and health still work |
| `ModularContractTest` | 0 own, 60 inherited | shared with `ModularBehaviourTest` | the shared `OrderTownContract` on the modular app |

## 6. Test classes of the baseline

Folder: `apps/baseline/src/test/java/com/senior/ordertown/baseline/`. 16 files: 12 `*PlainTest` classes, `BaselineContractTest`, `BaselineFlawTest`, `BaselineShapeTest` and the helper `TangleFixture`. Own total 56, contract 60 on top. The baseline is deliberately flawed (ADR-001); its tests PIN behaviour that must never be copied, and the plain tests say honestly where the tangle prevents isolation.

| Class (package) | Tests | Context | What it proves |
|---|---|---|---|
| `BaselineContractTest` | 0 own, 60 inherited | Spring, lab on, shared with the flaw test | the shared `OrderTownContract` on the baseline: the SAME contract as the modular app |
| `BaselineFlawTest` | 8 | Spring (same configuration) | through HTTP: a billing failure answers 500 `order_failed` in the contract error body; it leaves one `CONFIRMED` order with reserved stock and no invoice; it is reported as a stuck order, not as a violation; the injected failure is sticky and every new order is stuck too; only a manual cancel heals the half-applied order; a fulfilment failure leaves an `INVOICED` order without a shipment that CANNOT be cancelled; validation and stock checks reject before the chain so an armed failure does not show through; there is no redelivery, no event log and only the billing and fulfilment calls can be armed |
| `BaselineShapeTest` | 8 | none (ArchUnit) | a guard that production classes were imported; `OrderService` uses the repositories of four other areas directly; other services reach into foreign repositories and models; order and billing, order and shipment, order and inventory depend on each other; the technical packages form a cycle; positive controls: `CatalogService` and `ProductRepository` rules pass, so the assertions are not vacuous. Each negative test asserts that a "must not depend on" rule IS violated (`assertThrows(AssertionError.class, ...)`); if someone cleans up the baseline these tests fail. A review fix corrected one pair: `BillingService` does NOT import `OrderRepository` (a rule on that pair would pass), so the test asserts the pairs it really has (`BillingService` to `OrderService` and to `OrderRecord`) |
| `ConsistencyReportPlainTest` (`config`) | 4 | none | built inside `TangleFixture`: a fresh world and a standard order are consistent with the contract shape; a half-applied order is stuck but not a violation; a cancelled order with an invoice or shipment is a violation and a clean cancel is not; corrupted shared records are reported |
| `FailureSwitchPlainTest` (`config`) | 1 | none | only billing, fulfilment and none are accepted; the failure is sticky; only the armed call fails |
| `JsonSupportPlainTest` (`config`) | 3 | none | only JSON in UTF-8 is accepted; the error body has exactly three fields in contract order and writing keeps insertion order; strict parsing rejects what the contract rejects |
| `LabGuardFilterPlainTest` (`config`) | 4 | none, no servlet | the guard rule `decide`: flag off is 404 before any other check; only loopback hosts with the server port pass; every POST needs the header with the value 1; lab paths are recognised even with path parameters |
| `StartupChecksPlainTest` (`config`) | 2 | none | the loopback address is accepted; every other address is refused with a message that names the property and no value (the baseline has only this one check) |
| `OrderRequestParsingPlainTest` (`controller`) | 6 | none | the strict request reading of `OrderController.parse`: a well-formed body and an empty line list are shape-valid; malformed, empty and non-object bodies; duplicate, unknown and missing properties; wrong types and non-integral or huge quantities; ids must match the pattern; invalid UTF-8 (all `invalid_request`; values are judged later by the service) |
| `RecordViewsPlainTest` (`model`) | 2 | none | the JSON shapes of the shared mutable records through `toView()` keep the contract field order; these records have no collaborators, so these tests are truly isolated |
| `InventoryRepositoryPlainTest` (`repository`) | 3 | none | the one class that can be tested alone: reserve-all is all or nothing and the first bad line decides; release undoes a reservation and commit consumes it; the repository hands out the live record and a reset restores the fixture (its parameter type is still the ORDER area's `OrderLineRecord`, itself a baseline flaw) |
| `BillingServicePlainTest` (`service`) | 3 | none, `TangleFixture` | tax is 18 percent rounded half up (a pure static method, the only part testable in isolation); issuing an invoice calls back and moves the order to `INVOICED`; an armed failure throws before any invoice exists and leaves the order `CONFIRMED` |
| `InventoryServicePlainTest` (`service`) | 2 | none | the recomputation of reserved (confirmed and invoiced orders) and shipped counts needs `OrderRecord`s built by hand because the service reads the order repository; the stock listing and the unknown-product answer |
| `OrderServicePlainTest` (`service`) | 8 | none, `TangleFixture` | NOT an isolated unit test: each test runs the whole chain: the standard order ends `SHIPPED`; line validation before quantity validation before product lookup; unknown product before stock, in line order; insufficient stock reserves nothing across lines; a billing failure leaves the half-applied order and cancel heals it; a fulfilment failure leaves an `INVOICED` order that cannot be cancelled; cancel rejects shipped, unknown and second cancels; the placed order is the shared live record of the repository |
| `ShipmentServicePlainTest` (`service`) | 2 | none, `TangleFixture` | shipping stores the shipment, commits stock and sets `SHIPPED` (so it must prepare a reservation and a stored order first); an armed failure throws before any shipment or stock change |

Sum: 8 + 8 (flaw, shape) + 4 + 1 + 3 + 4 + 2 + 6 + 2 + 3 + 3 + 2 + 8 + 2 = 56, which is 16 own non-plain plus 40 plain. The honest reading of the table: three of the four baseline services cannot be built or exercised alone (`TangleFixture` wires the entire tangle with real in-memory repositories and a fixed clock, and attaches `BillingService` to `OrderService` through a setter after construction because of the cycle); no fake exists because no interface exists. That cost is the finding, and the Coupling key `cross_area_internal_refs` is its static counterpart (PREDICTED about 13 for the baseline, 0 for the modular app, UNVERIFIED).

## 7. Test classes of the fulfilment service

Folder: `apps/fulfilment-service/src/test/java/com/senior/fulfilment/`. 9 files: 5 `*PlainTest` classes, `LabModesTest`, `LabOffTest`, `ServiceContractTest` and the helper `support/TestHttp`. Own total 60, contract 20 on top. The service has its own copy of the shipment logic (no code shared with the monolith); the contract suite and S07-09 are the drift alarms (17 section 8 item 11).

| Class (package) | Tests | Context | What it proves |
|---|---|---|---|
| `ShipmentRulesPlainTest` (`domain`) | 12 | none | shipment ids are six digits and the tracking code reuses them; a sequence outside 1 to 999999 and foreign shipment ids are refused; id formats are exact; a standard request is valid; malformed ids are `invalid_request` and win over bad lines; zero or more than five lines are `invalid_lines`; a repeated product is `invalid_lines`; quantity outside 1 to 100 is `invalid_lines` (the service has no `invalid_quantity`) and the bounds are accepted; a new shipment carries the fixed carrier, status and derived tracking code; no existing shipment means create; the same lines are a replay; a different quantity, product or line count is a conflict |
| `StrictBodyReaderPlainTest` (`api`) | 12 | none | a well-formed body is read with lines in order; the reader judges the shape only, not values; malformed, empty and non-object bodies, trailing tokens, duplicate, unknown and missing properties, wrong types, a quantity that is not an integral number fitting an int and invalid UTF-8 are `invalid_request`; a JSON content type with an absent or UTF-8 charset is accepted and other media types and charsets are unsupported (415); bodies up to the limit are read and larger ones are invalid |
| `InMemoryShipmentStorePlainTest` (`store`) | 10 | none | the first shipment is `SHP-000001` with `TRK-000001`; the sequence counts up per new order; the same order with the same lines is a replay and creates nothing; the same order with other lines is a conflict that keeps the original; replay and conflict burn no sequence number; find returns stored shipments and empty for unknown orders; reset empties the store and restarts the sequence; three concurrency tests with latches (same order and lines creates exactly one shipment; same order with different lines gives one winner and conflicts; different orders get distinct consecutive ids), each `@Timeout(30)` |
| `StartupChecksPlainTest` (`config`) | 5 | none | the shipped defaults are accepted; only exactly `127.0.0.1` is accepted as `server.address`; the `SLOW` delay bounds are inclusive; outside 100 to 30000 is refused and the message names the property; refusal messages never contain the offered value |
| `LabGuardPlainTest` (`api`) | 9 | none, no Spring import | lab paths are lab and everything below them; flag off is 404 for every method even with a perfect request and is checked before host and header; loopback and `localhost` with the service port pass; any other host is 403 `forbidden_host`; a POST needs the lab header with value 1; the host is checked before the header; a GET needs no header; the error body is exactly `status`, `error`, `message` in that order |
| `LabModesTest` | 8 | Spring, own context (lab on, `fulfilment.lab.slow-ms=150`) | `FAIL` answers 503 `service_unavailable` on shipment requests while health stays up; `FAIL` is sticky until reset and nothing was created while it lasted; `SLOW` sleeps the configured time and still answers correctly (`@Timeout(60)`); `EVOLVED` appends `estimatedDeliveryDays` after `status` on create, replay and get; `EVOLVED` is only an addition and switching back to `NORMAL` removes the field; unknown mode names are rejected with 400 and the current mode kept; reset clears shipments, sequence and mode; the guard runs on the real stack and the lab header is required only for POST |
| `LabOffTest` | 4 | Spring, own context (lab off) | every method on every `/lab` path answers 404 `not_found`; the flag is judged before the guard so a POST without the header is still 404; a refused lab-mode request did not change the service behaviour; the business API and health work with the lab off |
| `ServiceContractTest` | 0 own, 20 inherited | Spring, lab on | the shared `ShipmentContract` on the service |

Sum: 12 + 12 + 10 + 5 + 9 + 8 + 4 = 60.

## 8. ArchUnit rules and violation probes

`ArchitectureRules` (a test helper, not a test) holds `productionClasses()` (the import of `com.senior.ordertown` with `ImportOption.DoNotIncludeTests`) and 21 rule factories, each an `ArchRule` with `.as(...)` and `.because(...)`, fully qualified package patterns (a loose `..web..` would also match `org.springframework.web`), and `allRules()`.

| Rule | Factories | Statement |
|---|---|---|
| MR1 | 5 (`mr1CatalogInternalIsPrivate`, `mr1OrderingInternalIsPrivate`, `mr1InventoryInternalIsPrivate`, `mr1BillingInternalIsPrivate`, `mr1FulfilmentInternalIsPrivate`) | nobody outside module `m` uses `m.internal..` |
| MR2 | 1 (`mr2TopLevelSlicesAreFreeOfCycles`) | `slices().matching("com.senior.ordertown.(*)..")` are free of cycles |
| MR3 | 6 (catalog, inventory, billing, fulfilment depend on `shared` only; `ordering` on catalog, inventory and shared only; `shared` on no module) | only the declared edges |
| MR4 | 1 (`mr4SharedKernelIsFrameworkFree`) | the shared kernel outside `shared.web` has no `org.springframework`, `tools.jackson` or `jakarta` (the `shared.web` helpers of 17 section 8 item 25 are exempt) |
| MR5 | 5 | a module's API package does not depend on its own `internal` |
| MR6 | 1 (`mr6HttpClientOnlyInTheRemoteAdapter`) | `java.net.http` is used only in `fulfilment.internal.remote` |
| MR7 | 1 (`mr7ModulesDoNotDependOnThePlatform`) | modules never depend on `platform` |
| MR8 | 1 (`mr8RestControllersLiveInWebPackages`) | `@RestController` classes reside in `..internal.web..` or `..platform.web..` |
| total | **21** | 5 + 1 + 6 + 1 + 5 + 1 + 1 + 1 |

`ModuleBoundaryTest` (27) = 6 guards + the 21 factories, one test method each: `guardProductionImportIsNotEmptyAndHoldsNoProbe`, `guardEveryModuleHasApiAndInternalClasses`, `guardEverySliceAndThePlatformExist`, `guardSharedKernelAndItsWebSupportBothExist`, `guardRestControllersExist`, `guardRemoteAdapterExistsAndReallyUsesTheHttpClient`, then `mr1...` to `mr8...`. The guards exist because a rule over an empty selection proves nothing (and ArchUnit 1.4.1's behaviour on an empty selection is UNVERIFIED, C-02; 17 section 8 item 7).

`ModuleBoundaryViolationProbeTest` (13) = the control (`controlEveryRulePassesOnTheProductionClassesWithoutAProbe`), the absence check (`probesAreTestOnlyAndAbsentFromTheProductionImport`) and 11 probe tests over seven TEST-ONLY probe classes (the technique: import the whole production set, then re-import it class by class together with ONE probe, so exactly one probe is in each import):

| Probe class (test-only) | Rules that must fail | Tests |
|---|---|---|
| `billing.internal.probe.BillingTouchesOrderingInternal` | MR1, MR3 | `mr1FailsWhenBillingTouchesTheOrderingInternal`, `mr3FailsWhenBillingDependsOnOrdering` |
| `catalog.probe.CatalogDependsOnOrdering` | MR2 (closes a cycle with the real `ordering` to `catalog` edge), MR3 | `mr2FailsWhenCatalogDependsOnOrderingAndClosesACycle`, `mr3FailsWhenCatalogDependsOnOrdering`, and a negative control `mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` (MR1 does NOT forbid use of another module's public API, which is why MR3 and MR2 exist) |
| `shared.probe.SharedKernelUsesSpring` | MR4 | `mr4FailsWhenTheSharedKernelUsesSpring` |
| `ordering.probe.OrderingApiLeaksInternal` | MR5 | `mr5FailsWhenTheOrderingApiLeaksAnInternalType` |
| `ordering.probe.OrderingUsesHttpClient` | MR6 | `mr6FailsWhenOrderingUsesTheHttpClient` |
| `inventory.probe.InventoryDependsOnPlatform` | MR7, MR3 | `mr7FailsWhenInventoryDependsOnThePlatform`, `mr3FailsWhenInventoryDependsOnThePlatform` |
| `fulfilment.probe.FulfilmentDependsOnBilling` | MR3 | `mr3FailsWhenFulfilmentDependsOnBilling` |

2 + 3 + 1 + 1 + 1 + 2 + 1 = 11 probe tests, plus 2 = 13. MR8 has no probe (the one rule not proven to bite; the guard `guardRestControllersExist` only proves its selection is non-empty): an observation, see 17 section 8.2. Limits: static class-file dependencies only (17 section 8 item 6); the ArchUnit 1.4.1 API names (`ClassFileImporter`, `ImportOption.DoNotIncludeTests`, `slices`, `noClasses`, `classes`, `JavaClass.reflect()`) and the text of violation messages are UNVERIFIED (C-02). The probe classes are excluded from the Coupling tool's reference metrics because it reads MAIN sources only for them (ADR-014).

The Spring Modulith mapping (ADR-002): Modulith is not a dependency because Modulith 2.x for Boot 4 could not be checked (17 section 8 item 9); the same boundary checks are written with ArchUnit, and a team could swap in `ApplicationModules.of(...).verify()` later.

## 9. Helper classes

| Class | Purpose |
|---|---|
| `architecture/ArchitectureRules` | the rule factories above and `productionClasses()` |
| the seven probe classes | violating TEST-ONLY classes under the packages named `probe`, never instantiated |
| `baseline/TangleFixture` | wires the whole baseline by hand with real in-memory repositories and a fixed clock (no Spring) |
| `fulfilment-service/support/TestHttp` | a tiny blocking HTTP client over `java.net.http`, HTTP/1.1 only, for the service's context tests; its `Host` header for `http://127.0.0.1:PORT` is `127.0.0.1:PORT`, which the guard accepts |
| `contract/ContractClient`, `contract/Json` | the HTTP client and JSON helpers of the shared suites |
| hand-written fakes inside the plain tests | recording `EventPublisher`, fake `FulfilmentPort`, fakes of `CatalogApi` and `InventoryApi`, fake module APIs for the consistency report |

## 10. Running the tests: selectors, the summary line, Spring contexts

All commands run from `week-07` (the path of the whole project contains a space: quote it). Everything below is "verify on the Mac"; the first run needs internet access for Maven (UNVERIFIED C-01 .. C-03).

```bash
bash scripts/test.sh all                                   # every app: mvn -q -f apps/<dir>/pom.xml test
bash scripts/test.sh modular --tests '*PlainTest'          # only the plain tests of the modular app (PREDICTED tests_run=245)
bash scripts/test.sh baseline --tests '*PlainTest'         # PREDICTED tests_run=40
bash scripts/test.sh fulfilment --tests '*PlainTest'       # PREDICTED tests_run=48
bash scripts/test.sh modular --tests ModuleBoundaryTest    # PREDICTED tests_run=27
bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest   # PREDICTED tests_run=13
bash scripts/test.sh all --tests 'ModularContractTest,BaselineContractTest,ServiceContractTest'   # PREDICTED 60, 60, 20; total 140
bash scripts/test.sh baseline --tests BaselineShapeTest    # PREDICTED tests_run=8
bash scripts/test.sh modular --tests HttpFulfilmentPortAdapterTest      # PREDICTED tests_run=20
```

`test.sh` accepts one app selector (`modular`, `baseline`, `fulfilment`, `all`), `--tests PATTERN` (becomes `-Dtest=PATTERN` and `-Dsurefire.failIfNoSpecifiedTests=false`, so an app with no matching test shows `tests_run=0`; the pattern may contain letters, digits and `. _ * # , ! |` only), `--offline` (Maven `-o`, only when everything is in `~/.m2`) and, after `--`, `-Dname=value` properties and the flags `-q -B -e -o`. It removes ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*`, `FULFILMENT_*` variables, creates a marker file, and afterwards adds up only the surefire report files NEWER than the marker, printing `app=NAME tests_run=N failures=N errors=N skipped=N`, `app=NAME maven_exit_status=N` and `total tests_run=N failures=N errors=N skipped=N`. It exits 0 only when every selected Maven run succeeded and no test failed or errored. "Offline" in this lab means no running app and no external service: the Spring tests start their OWN server on a random loopback port, so they do not collide with 20701 .. 20703 and a running app is not touched. A run while an app is running on those ports is therefore safe for the tests, but the scenarios share ports and `.run/`: run one scenario at a time.

Determinism notes. No test uses wall-clock assertions except the guard timeouts and the single bound of S07-10 (a scenario, not a unit test). The concurrency tests (`InMemoryInventoryPlainTest`, `InMemoryOrderStorePlainTest`, `OrderIdSequencePlainTest`, `LocalFulfilmentPortPlainTest`, `InMemoryShipmentStorePlainTest` of the service, the two parallel tests of `OrderTownContract`) use latches or barriers with bounded waits and `@Timeout`; a failure of one of them is a finding only if it repeats on an idle machine. Surefire runs one fork (`forkCount` 1, `reuseForks` true), so the Spring contexts are cached across the classes of one app within that fork (ASSUMPTION; verify on the Mac by reading the context start lines in the output).

## 11. Recounting on the Mac (check C-19)

The declared counts are checked by reading, not by running. From `week-07` (read-only commands, verify on the Mac):

```bash
grep -rE '^\s*@Test\b' apps/modular/src/test/java | wc -l            # PREDICTED 344
grep -rE '^\s*@Test\b' apps/baseline/src/test/java | wc -l           # PREDICTED 56
grep -rE '^\s*@Test\b' apps/fulfilment-service/src/test/java | wc -l # PREDICTED 60
grep -cE '^\s*@Test\b' contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java   # PREDICTED 60
grep -cE '^\s*@Test\b' contract/src/test/java/com/senior/ordertown/contract/ShipmentContract.java    # PREDICTED 20
grep -rlE 'import (static )?org\.springframework' apps/modular/src/test/java | wc -l                 # PREDICTED 5 (test_files with Spring)
```

Then `bash scripts/test.sh all` and compare `tests_run` with the section "The numbers" (PREDICTED 404, 116, 80, total 600) and `skipped` with 0. Because no database exists, a non-zero `skipped` is NOT expected and is a finding (a test that skips itself would be a new test with an assumption). A different declared count means a test class changed after this recount: update this document, never the prediction column. `bash scripts/compare.sh --format flat | grep -E 'test_methods|tests_plain|tests_with_spring|test_files'` repeats the counts through the Coupling tool (it counts `@Test` annotations after stripping comments and strings and `src/test/java` of the app only).

## 12. What is not tested

- Anything that needs a real broker or database: there is none; the bus is in-process and at-least-once only through the lab redelivery (17 section 8 items 2 and 3), so a crash between a state change and the publish is not tested.
- Causal ordering of redelivery: pinned as a hazard (`ModularBehaviourTest`, S07-08 Part B), not fixed (17 section 8 item 18).
- A transient `/lab/consistency` mismatch during a concurrent order (17 section 8 item 20); the tests read the report only after the work finished.
- The order id after a rejection (17 section 8 items 16 and 19), the client's 64 KiB response cap, which is checked only after the response body was read as a string, and a slow response body (item 22; the request caps of 16 KiB in `ApiJson`, `JsonSupport` and `StrictBodyReader` read at most 16 KiB plus one byte), the 405 in `FAIL` mode (item 21), `BillingSubscriber`'s mark-then-publish gap (item 23), protocol-level errors answered by Boot's error controller (item 26).
- Parity of `LocalFulfilmentPort` and the service on a repeated `orderId` with different lines (items 12 and 24).
- Load, latency and throughput: no test asserts a speed and none compares modular with baseline; see [11-PERFORMANCE.md](11-PERFORMANCE.md) for the blank tables.
- The scripts themselves (`scripts/*.sh`): exercised only by the scenarios; not expected to work under Windows Git Bash (17 section 8 item 15).
- The Coupling tool: no unit test; its numbers are checked by S07-12 (directions) and C-15 (plausibility); indicative only (item 14).
- Authentication and authorisation: none exist (item 5).

## 13. Results (blank)

Leave the Actual columns empty until a real run. A prediction that turns out wrong is a lesson; do not edit the prediction column afterwards.

| Item | PREDICTED | Actual |
|---|---|---|
| declared own `@Test`: modular, baseline, service, total | 344, 56, 60, 460 | |
| declared shared: `OrderTownContract`, `ShipmentContract` | 60, 20 | |
| `test.sh all`: `tests_run` modular, baseline, fulfilment, total | 404, 116, 80, 600 | |
| `failures`, `errors`, `skipped` (every run) | 0, 0, 0 | |
| `maven_exit_status` (every app) | 0 | |
| `*PlainTest` per app | 245, 40, 48 (333) | |
| `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest` | 27, 13 | |
| `BaselineShapeTest`, `BaselineFlawTest` | 8, 8 | |
| `HttpFulfilmentPortAdapterTest` | 20 | |
| contract runs: modular, baseline, service | 60, 60, 20 | |
| Coupling `test_files` modular, baseline | 47, 16 | |
| Coupling `test_methods` modular, baseline | 344, 56 | |
| Coupling `tests_with_spring` modular, baseline | 5, 2 | |
| observed Surefire version and whether inherited tests are reported once per subclass | not predicted | |
| observed Spring context count per app (cache reuse) | not predicted | |
