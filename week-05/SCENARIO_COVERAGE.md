# Week 05 scenario coverage (PayPlay)

Maps every Week 05 requirement of spec sections 4, 4A, 5, 7 and 7A (A, B, C, D, E) to source, script, test, documentation and execution status. All paths are relative to `week-05/`. Java paths are written `package/File.java` and live under `src/main/java/com/senior/payplay/` (packages `domain`, `domain/state`, `idempotency`, `observer`, `core`, `core/method`, `core/view`, `port`, `provider`, `provider/vendor`, `provider/decorator`, `provider/routing`, `provider/fee`, `legacy`, `lab`, `api`, `config`); tests are named explicitly as tests and live under `src/test/java/com/senior/payplay/`.
The repository-wide view is [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md); the plan is [../00-foundation/ROADMAP.md](../00-foundation/ROADMAP.md); the spec is [../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md](../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

Status of every row: **GENERATED, NOT EXECUTED.** `generated` means the files exist; it does not mean they compile or work. Nothing was compiled, started or run on the generation machine (no Maven build, no JVM, no curl, no scenario, no test). The commands that decide the status are the checks C-01 .. C-20 in
[docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) (heading "4. Checks C-01 .. C-20"); known defects and limitations are in its section 8 (cited here as "17 section 8 item N"; 27 items, 1 FIXED by reading (27) and 26 OPEN (1-26)).
Status vocabulary: `pending` - `generated` - `statically reviewed` - `executed`. Every number in the documents is PREDICTED, ILLUSTRATIVE, an ESTIMATE, an ASSUMPTION or UNVERIFIED; measurement tables are blank. Commands that depend on macOS, the JDK output format, Maven resolution, Spring Boot 4, Spring 7, Tomcat 11 or Jackson 3 are marked "verify on the Mac". No document names a benchmark winner: each states a PREDICTED direction, the reasoning, and when the prediction would be wrong.

Layout note: the spec names a per-week project folder; this repository keeps everything of Week 05 in `week-05/` (same content, different folder name), as in Weeks 01 to 04. Stack: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01; 17 section 8 item 26), Spring MVC on the default Tomcat, Jackson 3, Maven single module (no wrapper), no database, no Docker, no library beyond JUnit 5 and Spring Boot test (no Mockito, no AssertJ, no ArchUnit); one application instance at a time.
One port, bound to 127.0.0.1: 20501. Fixture: orders O1 = 99900, O2 = 250000, O3 = 4950 (INR minor units), no payments at start; payment ids `PAY-000001`, refund ids `RFD-000001`, receipt numbers `RCT-000001`. Engines: `payplay.engine=refactored` (default) or `legacy` (lab only, `payplay.lab.enabled=true`). Providers: `cardco` (PercentFee 200 basis points), `upinet` (asynchronous, FlatFee 0), `walletly` (NOT idempotent, 100 basis points), `zenpay` (FlatFee 1000, only when enabled).

## 0. Repository-wide scenario coverage rules (inherited from Week 04, applied here)

| # | Rule | How Week 05 applies it |
|---|---|---|
| 1 | Every spec requirement of the week maps to source, script, test, documentation and a status | sections 1 to 4 and 7 below |
| 2 | Every scenario has an ID, a fixed assertion count read from the script, a baseline versus fix (or the reason for none), the automated tests that cover the same behaviour, and a status | section 5 |
| 3 | Scenario scripts carry the header fields: ID, title, business impact, prerequisites, working directory, commands, configuration key to change, assertions (count), PREDICTED outcome, diagnostic hypotheses, fix, rollback, cleanup, expected runtime ESTIMATE, production adaptation | all twelve `scenarios/S05-NN.sh`; expanded in [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) |
| 4 | A scenario asserts correctness and safety properties (exact status and error codes, vendor ledger counters, state names, bounded waits with generous slack); timings are REPORT ONLY | S05-07 prints elapsed times; only simulated-delay bounds are asserted |
| 5 | Every scenario that mutates state calls `POST /lab/reset` first; every scenario that restarts the application restores the default runtime (`restore_default_runtime` = `bash scripts/start.sh --lab`) in its EXIT trap | S05-01, S05-02, S05-04, S05-05, S05-06 restart; S05-10 also switches the faulty listener off in its trap |
| 6 | Exit status 2 means a precondition is missing (nothing asserted) and is listed as FAIL by `run-scenario.sh all` (counts `passed=N failed=M skipped=K total=12`) | 17 section 8 item 22 (`need_cmd` exits 1) |
| 7 | An empty extracted value never passes an assertion | `assert_eq` in `scripts/lib.sh` |
| 8 | SKIPPED is never PASS | no Week 05 scenario uses `skip_scenario` |
| 9 | A secret never appears on a command line, in a response or in `.run/logs/app.log`; tests generate random secrets, never literals | S05-12 searches responses and the log with `grep -c -F -f FILE` and prints counts only; `AbstractPayPlayTest` uses a per-JVM `UUID` secret |
| 10 | An intentionally flawed baseline is isolated, clearly marked and refused without lab mode | the legacy engine (S05-06; `StartupChecks`, `StartupChecksTest.theLegacyEngineNeedsLabModeAndUnknownEnginesAreRefused`; 17 section 8 item 6) |
| 11 | Hardware-dependent numbers only after execution; measurement tables blank | every scenario section 8 "Results (blank)" in [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) |

## 1. Spec section 4: Week 05 row

Concepts (spec row 05): SOLID, GRASP, Strategy, Factory, Adapter, Decorator, Observer, Builder, State, Template Method, dependency inversion; scenarios: payment provider, provider failure, duplicate request, switch strategy, compare coupled baseline and refactor.

| Concept | Documented in | Demonstrated by (source or script) | Test | Status |
|---|---|---|---|---|
| Strategy: payment method handlers | [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md), [ADR-003](docs/adr/ADR-003-strategy-for-methods-routing-and-fees.md) | `core/method/MethodHandler.java`, `CardHandler.java`, `UpiHandler.java`, `WalletHandler.java`, `RegexMethodHandler.java`, `MethodHandlers.java`; S05-02 | `MethodHandlersTest` (6) | generated, NOT EXECUTED |
| Strategy: routing (BY_METHOD, FAILOVER, LOWEST_FEE, switch at run time) | docs 04, ADR-003 | `provider/routing/RoutingStrategy.java`, `ByMethodRouting.java`, `FailoverRouting.java`, `LowestFeeRouting.java`, `SwitchableRouting.java`, `RoutingMode.java`; `POST /lab/config?routing=`; S05-02, S05-04 | `RoutingStrategiesTest` (14), `FailoverTest` (7), `LabApiTest.theRoutingModeSwitchesAtRuntimeAndBadRequestsAreRejected` | generated, NOT EXECUTED |
| Strategy: fee policies | docs 04, ADR-003 | `provider/fee/FeePolicy.java`, `FlatFee.java`, `PercentFee.java`; S05-02 (fees 1998, 0, 999) | `FeePolicyTest` (6) | generated, NOT EXECUTED (the fee shown is the first candidate's, not updated after a failover: brief 3.3) |
| Factory and registry | docs 04, [ADR-004](docs/adr/ADR-004-factory-and-registry-for-provider-creation.md) | `provider/ProviderFactory.java`, `ProviderBlueprint.java`, `ProviderRegistry.java`, the four `*Blueprint.java`; `GET /api/v1/providers`; S05-01 | `ProviderFactoryTest` (10), `ProviderRegistryTest` (5), `ExtensibilityTest` (2), `PaymentApiTest.providersListsOnlyTheEnabledProvidersAscending` | generated, NOT EXECUTED (C-17) |
| Adapter | docs 04, [ADR-005](docs/adr/ADR-005-adapter-per-vendor-with-template-method.md) | `provider/CardCoAdapter.java`, `UpiNetAdapter.java`, `WalletlyAdapter.java`, `ZenPayAdapter.java` over the incompatible `provider/vendor/*` APIs | `ProviderContractTest` (14 tests, abstract, run once per adapter through four subclasses), `CardCoAdapterContractTest`, `UpiNetAdapterContractTest`, `WalletlyAdapterContractTest`, `ZenPayAdapterContractTest` | generated, NOT EXECUTED (17 section 8 item 21: skipped=2) |
| Template Method | docs 04, ADR-005 | `provider/AbstractProviderAdapter.java` (final `charge`, `refund`, `queryStatus` with hook methods) | `ProviderContractTest` (the same 14 tests prove every subclass honours the template) | generated, NOT EXECUTED |
| Decorator | docs 04, [ADR-006](docs/adr/ADR-006-decorators-for-timeout-and-metrics.md) | `provider/decorator/TimeoutGuardProvider.java`, `MeteredProvider.java`, `ProviderMetrics.java`; S05-04, S05-05 | `TimeoutGuardProviderTest` (7), `MeteredProviderTest` (4), `ProviderMetricsTest` (5), `ProviderFactoryTest.everyBuiltProviderIsGuardedByTheConfiguredTimeout` | generated, NOT EXECUTED (C-05; 17 section 8 items 8, 25) |
| Observer | docs 04, [ADR-008](docs/adr/ADR-008-observer-event-bus-with-failure-isolation.md) | `observer/PaymentEventBus.java`, `PaymentListener.java`, `AuditTrailListener.java`, `ReceiptListener.java`, `CounterListener.java`, `FaultyListener.java`, `PaymentDomainEvent.java`; S05-10 | `PaymentEventBusTest` (8), `ListenersTest` (11), `PaymentDomainEventTest` (3), `ObserverAndResetTest` (5), `LabApiTest.theFaultyListenerIsCountedButNeverBreaksAPayment` | generated, NOT EXECUTED (17 section 8 item 11) |
| Builder | docs 04, [ADR-009](docs/adr/ADR-009-builder-for-immutable-requests.md) | `domain/PaymentRequest.java` (`builder()`), `port/ProviderCharge.java` (`builder()`) | `PaymentRequestTest` (8), `ProviderChargeTest` (4) | generated, NOT EXECUTED (17 section 8 item 13: density is for teaching) |
| State | docs 04, [ADR-007](docs/adr/ADR-007-state-pattern-for-payment-lifecycle.md) | `domain/Payment.java`, `domain/state/*` (interface, `AbstractPaymentState`, eight states, `PaymentStates`); S05-05, S05-08, S05-09 | `PaymentStateTableTest` (9: all 80 cells, 19 accepted), `PaymentTest` (12), `PaymentRefundTest` (11) | generated, NOT EXECUTED |
| Dependency Inversion (ports, enforced) | docs 04, [ADR-010](docs/adr/ADR-010-dependency-inversion-ports-and-architecture-test.md) | `port/ChargePort.java`, `RefundPort.java`, `StatusPort.java`, `PaymentProvider.java`; `core/PaymentFacade.java`; S05-01, S05-11 | `ArchitectureRulesTest` (7) | generated, NOT EXECUTED (17 section 8 item 25: the `provider` and `provider.vendor` cycle is allowed) |
| SOLID mapped to real classes | docs 04, [docs/05-NOTES.md](docs/05-NOTES.md), docs [03-ARCHITECTURE](docs/03-ARCHITECTURE.md) | `GET /lab/patterns` group SOLID (`core/PaymentService.java`, `WebhookSigner.java`, `RequestValidation.java`, the three ports, `ProviderBlueprint`, `ZenPayBlueprint`, `PaymentFacade`, `LegacyPaymentProcessor`); S05-11 | `PatternCatalogTest` (3), `LabApiTest.thePatternCatalogListsElevenGroupsAndEveryClassExists` | generated, NOT EXECUTED (C-20) |
| GRASP mapped to real classes | docs 04, docs 05 | catalogue group GRASP (`PaymentService` Controller, `Payment` Information Expert, `OrderCatalog` Creator, `IdempotencyRegistry` Pure Fabrication, `PaymentController` thin controller, `ServiceBeans` Indirection, `ProviderCapabilities` Protected Variations); S05-11 | `PatternCatalogTest` | generated, NOT EXECUTED |
| Idempotency and duplicate payments | docs 04, [ADR-011](docs/adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md) | `idempotency/IdempotencyRegistry.java`, `core/PaymentService.java` (order guard); `lab/DuplicatesCommand.java`; S05-03 | `IdempotencyRegistryTest` (13), `IdempotencyTest` (8), `OrderGuardTest` (6) | generated, NOT EXECUTED (C-08, C-19; 17 section 8 items 1, 7) |
| Unknown outcomes and reconciliation | docs 04, [ADR-012](docs/adr/ADR-012-unknown-state-and-reconciliation.md) | `domain/state/UnknownState.java`, `core/Reconciler.java`, `api/AdminController.java`; S05-05, S05-07 | `ReconciliationTest` (11), `AdminApiTest` (6) | generated, NOT EXECUTED (17 section 8 items 4, 10, 16, 17) |
| Failover only on NOT_PROCESSED | docs 04, [ADR-013](docs/adr/ADR-013-failover-only-on-not-processed.md) | `core/PaymentService.java` (charge loop), `provider/routing/FailoverRouting.java`; S05-04 | `FailoverTest` (7) | generated, NOT EXECUTED |
| Signed webhooks and bounded wait over async confirmation | docs 04, [ADR-014](docs/adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md) | `core/WebhookSigner.java`, `core/WebhookProcessor.java`, `api/WebhookController.java`, `config/InProcessWebhookEmitter.java`, `provider/vendor/UpiNetGateway.java`; S05-07, S05-09 | `WebhookSignerTest` (6), `WebhookTest` (12), `WebhookApiTest` (8), `AsyncConfirmationTest` (6) | generated, NOT EXECUTED (C-04, C-06; 17 section 8 item 3) |
| Coupled baseline versus refactor, and what a change costs | docs 04, [ADR-015](docs/adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md), [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | `legacy/LegacyPaymentProcessor.java`, `lab/ChangeCostCommand.java`; S05-01 (change cost of a new provider), S05-06 | `LegacyPaymentProcessorTest` (24), `LegacyParityTest` (2), `LegacyEngineTest` (4), `ChangeCostCommandTest` (3) | generated, NOT EXECUTED (17 section 8 items 6, 23) |

Mandatory practical scenarios of section 4 (spec: payment provider, provider failure, duplicate request, switch strategy, compare coupled baseline and refactor):

| Spec scenario | Scenario id | Script | Flawed baseline (isolated) | Corrected implementation | Doc | Status |
|---|---|---|---|---|---|---|
| payment provider (add one) | S05-01 (and S05-02) | `scenarios/S05-01.sh` | an if/else gateway: every new vendor edits the payment code (the legacy class, counted by `changecost`) | blueprint class plus one name in `payplay.providers.enabled` | `docs/09-SCENARIOS.md` heading "2. S05-01" | generated, NOT EXECUTED (C-01, C-16, C-17) |
| provider failure | S05-04 (and S05-05) | `scenarios/S05-04.sh` | failing over after a timeout would double charge (asserted NOT to happen) | fail over only on NOT_PROCESSED | heading "5. S05-04" | generated, NOT EXECUTED (C-05, C-13) |
| duplicate request | S05-03 (and S05-06) | `scenarios/S05-03.sh` | the legacy engine charges 20 times for 20 same-key requests (S05-06) | idempotency claim plus order guard: one charge | heading "4. S05-03" | generated, NOT EXECUTED (C-08, C-19) |
| switch strategy | S05-02 | `scenarios/S05-02.sh` | rules as nested conditions | routing mode switched at run time through `POST /lab/config?routing=` | heading "3. S05-02" | generated, NOT EXECUTED |
| compare coupled baseline and refactor | S05-06 | `scenarios/S05-06.sh` | `start.sh --engine legacy --lab` | the refactored engine behind the same `PaymentFacade` seam | heading "7. S05-06" | generated, NOT EXECUTED (17 section 8 items 6, 23) |

## 2. Spec section 4A: PayPlay

| 4A requirement | Source | Script | Test | Documentation | Status |
|---|---|---|---|---|---|
| Business workflow: a shopper pays order O1 (INR 999) with a simulated card, UPI address or wallet; a merchant requests a refund | `api/PaymentController.java`, `core/PaymentService.java`, `core/method/*`, `provider/*` | `scripts/health.sh`, `seed.sh`, S05-02, S05-08 | `PaymentApiTest` (14), `RefundApiTest` (5), `PaymentHappyPathTest` (7) | `README.md`, [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md), docs 03 | generated, NOT EXECUTED |
| Fake tokens only, no real network, no personal data | the simulators in `provider/vendor/*`; fixture instruments `tok_card_ok_001`, `ok001@payplay`, `wal_ok_001` | S05-12 (a PAN-like value is rejected and not echoed) | `MethodHandlersTest`, `PaymentValidationTest.aPanLikeInstrumentIsRejectedAndNeverEchoed`, `InputHardeningTest.aCardNumberLikeInstrumentIsRejectedAndNeverEchoed`, `ProviderChargeTest.toStringNeverShowsTheInstrument` | docs 12, ADR-016 | generated, NOT EXECUTED |
| Provider adapters and a payment state machine | `provider/*Adapter.java`, `domain/state/*` | S05-04, S05-09 | `ProviderContractTest` x 4, `PaymentStateTableTest` | docs 03, 04, ADR-005, ADR-007 | generated, NOT EXECUTED |
| Add a provider without changing the core orchestration | `provider/ZenPay*.java`, `provider/vendor/ZenPayClient.java` | S05-01 | `ExtensibilityTest` (a test-only blueprint is discovered by the unchanged factory and routed through `SwitchableRouting`), `ArchitectureRulesTest` | ADR-004, ADR-010 | generated, NOT EXECUTED |
| A duplicate payment produces one charge | `idempotency/IdempotencyRegistry.java`, `PaymentService` order guard | S05-03 | `IdempotencyTest`, `OrderGuardTest`, `PaymentApiTest.sameKeyAndBodyIsAReplayWithOneCharge` | ADR-011 | generated, NOT EXECUTED |
| A provider timeout has an explicit unknown state and reconciliation | `UnknownState`, `TimeoutGuardProvider`, `Reconciler`, `AdminController` | S05-05 | `ReconciliationTest`, `AdminApiTest`, `TimeoutGuardProviderTest`, `PaymentApiTest.aProviderTimeoutIsTheExplicitUnknownState` | ADR-012 | generated, NOT EXECUTED (17 section 8 item 4) |
| An invalid refund is rejected | `domain/Payment.java` (`addRefund`), `PaymentService.refund` | S05-08 | `RefundTest` (12), `PaymentRefundTest` (11), `RefundApiTest` | ADR-007, ADR-011 | generated, NOT EXECUTED (17 section 8 items 9, 18) |
| Demonstrate each specified pattern with actual code and tests | `config/PatternCatalog.java`, `api/LabController.java` (`GET /lab/patterns`) | S05-11 | `PatternCatalogTest`, `LabApiTest`, `ArchitectureRulesTest` | docs 04, 06 | generated, NOT EXECUTED (C-20) |
| Acceptance tests and scenario scripts | `src/test/java/**`, `scenarios/*.sh` | `scripts/test.sh`, `scripts/run-scenario.sh` | 437 declared tests (domain, state, idempotency, observer 85; core 99; port and provider 115; legacy and lab 54; api, config, architecture 84; recounted by reading), 479 PREDICTED executions of which 2 are skipped; S05 scripts carry 190 fixed assertions | [docs/10-TESTING.md](docs/10-TESTING.md), [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | generated, NOT EXECUTED (17 section 8 item 21) |
| Expand technical scenarios into named IDs with preconditions, commands, assertions, recovery, cleanup | `scenarios/S05-01.sh` .. `S05-12.sh` (headers) | `bash scripts/run-scenario.sh list` | scenario assertions | `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Hardware-dependent numbers only after execution | all result tables blank | n/a | n/a | every document marks PREDICTED / ILLUSTRATIVE / ESTIMATE / ASSUMPTION / UNVERIFIED | generated |

## 3. Spec section 5: documentation contract (22 documents, README, ADRs)

Existence of every file is checked by the commands in `docs/17-VERIFICATION.md` (heading "1. What was generated"; run them on the Mac). Status of each: generated, NOT EXECUTED.

| Spec item | File | Main source or script evidence it describes |
|---|---|---|
| README | `README.md` | all |
| 01 requirements | `docs/01-REQUIREMENTS.md` | acceptance matrix requirement, file, scenario, test, evidence |
| 02 setup | `docs/02-SETUP.md` | `scripts/lib.sh`, `build.sh`, `pom.xml`, `env.example` |
| 03 architecture | `docs/03-ARCHITECTURE.md` | all packages, the `PaymentFacade` seam, the provider chain |
| 04 concepts | `docs/04-CONCEPTS.md` | patterns, SOLID, GRASP, idempotency, unknown outcomes, webhooks |
| 05 notes | `docs/05-NOTES.md` | whole project |
| 06 code walkthrough | `docs/06-CODE-WALKTHROUGH.md`, generated listings `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | every file under `src/`, `scripts/`, `scenarios/` |
| 07 configuration | `docs/07-CONFIGURATION.md` | `application.properties`, `env.example`, `scripts/start.sh`, `scripts/lib.sh` |
| 08 runbook | `docs/08-RUNBOOK.md` | `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `tool.sh`, `reset.sh` |
| 09 scenarios | `docs/09-SCENARIOS.md` | `scenarios/S05-01.sh` .. `S05-12.sh` |
| 10 testing | `docs/10-TESTING.md` | `src/test/java/**`, `scripts/test.sh` |
| 11 performance | `docs/11-PERFORMANCE.md` | `lab/DuplicatesCommand.java`, `lab/TimelineCommand.java`, S05-03, S05-07 |
| 12 security | `docs/12-SECURITY.md` | `application.properties`, `core/WebhookSigner.java`, `api/BodyLimitFilter.java`, `config/StartupChecks.java`, scripts |
| 13 questions | `docs/13-QUESTIONS.md` | whole project |
| 14 cloud mapping | `docs/14-CLOUD-MAPPING.md` | [../00-foundation/CLOUD_EQUIVALENCE.md](../00-foundation/CLOUD_EQUIVALENCE.md) |
| 15 leadership | `docs/15-LEADERSHIP.md` | ADRs, `docs/20-INCIDENTS-AND-RCA.md` |
| 16 daily lessons | `docs/16-DAILY-LESSONS.md` | scenarios and scripts |
| 17 verification | `docs/17-VERIFICATION.md` | checks C-01 .. C-20; known defects section 8 (27 items) |
| 18 to 22 | `docs/18-TECHNOLOGY-COMPARISONS.md`, `19-CAPACITY-PLANNING.md`, `20-INCIDENTS-AND-RCA.md`, `21-MIGRATION-AND-EVOLUTION.md`, `22-DECISION-DEFENSE.md` | see section 6 |
| adr | `docs/adr/README.md`, `ADR-001` .. `ADR-016` | see section 6 |

Also in the folder: `GENERATION_BRIEF.md` (the authoring contract, kept for reproducibility), `env.example` (stored without the dot; it holds `PAYPLAY_HEAP` only and no secret), `pom.xml`.

## 4. Spec section 7: scenario and code quality rules

| Rule | Where satisfied | Status |
|---|---|---|
| `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh` with documented invocation | `scripts/*.sh` header comments; `docs/08-RUNBOOK.md` | generated, NOT EXECUTED |
| guarded `reset.sh` (opt-in `--yes`, removes `.run/` only, keeps `target/` and sources) | `scripts/reset.sh` | generated, NOT EXECUTED |
| fail clearly, bounded waits, no sudo, no unrelated files | `scripts/lib.sh` (`die`, `need_cmd`, bounded `wait_ready` of 60 s), `stop.sh` (idempotent), loopback guard of every lab tool (`lab/Loopback.java`) | generated, NOT EXECUTED (17 section 8 item 22) |
| non-default port, nothing bound beyond loopback | port 20501 on 127.0.0.1; `StartupChecks` refuse a non-loopback `server.address`; no Docker | `StartupChecksTest.aNonLoopbackServerAddressIsRefused`; generated, NOT EXECUTED |
| executable permission commands, macOS-compatible syntax (bash 3.2) | commands use `bash scripts/x.sh` | generated, NOT EXECUTED (C-09) |
| curl examples and automated assertions | `docs/09-SCENARIOS.md`, `scripts/lib.sh` assert helpers, scenario scripts | generated, NOT EXECUTED |
| repeatable from a known state | every state-changing scenario calls `POST /lab/reset` first (`LabResetService`); self-restarting scenarios start a fresh runtime | generated, NOT EXECUTED (17 section 8 items 1, 19) |
| intentionally flawed baseline isolated and clearly marked | `payplay.engine=legacy` is refused without lab mode; S05-06 asserts the defects as the lesson | `StartupChecksTest`, `LegacyEngineTest`, `LegacyPaymentProcessorTest`; generated, NOT EXECUTED (17 section 8 item 6) |
| never expose insecure lab endpoints beyond localhost | `server.address=127.0.0.1`; `/lab/**` answers 404 `not_found` when lab mode is off (`LabDisabledController`); `lab/Loopback.java` refuses non-loopback targets | `LabDisabledTest`, `CliDispatchTest.nonLoopbackBaseIsRefusedByEveryNetworkCommand`; generated, NOT EXECUTED (17 section 8 item 12) |
| timeouts and bounded resources for failure injection | `waitMs` 0..5000, vendor `delayMs` 0..5000, guard timeout 1..10000 ms, idempotency wait 100..30000 ms, body 4096 bytes, `duplicates` count 1..200 and concurrency 1..64 | `InputHardeningTest`, `StartupChecksTest.valuesOutOfRangeAreRefused`, `ArgsTest`, `LabApiTest.vendorModeRequestsAreValidated` |
| acceptance matrix requirement, file, scenario, test, evidence | `docs/01-REQUIREMENTS.md` (acceptance matrix) | generated |
| happy path | `PaymentApiTest`, `PaymentHappyPathTest`; S05-02, S05-07 | generated, NOT EXECUTED |
| invalid input | `InputHardeningTest`, `PaymentValidationTest`, `RequestValidationTest`, `StrictJsonTest`, `MethodHandlersTest`, `PaymentRequestTest`; S05-12 | generated, NOT EXECUTED |
| concurrency or contention | `IdempotencyRegistryTest` (32-thread race), `IdempotencyTest` (32 concurrent requests), `OrderGuardTest`, `PaymentTest.concurrentConflictingTriggersLetExactlyOneWin`, `WebhookTest.concurrentDeliveriesOfOneEventApplyExactlyOnce`, `PaymentRefundTest.concurrentRefundsNeverExceedTheCapturedAmount`; S05-03 | generated, NOT EXECUTED (C-08) |
| dependency failure | the four simulators are the dependencies: S05-04 (DOWN), S05-05 (late, timeout), `FailoverTest`, `ProviderContractTest`, `VendorSimulatorsTest` | generated, NOT EXECUTED |
| recovery | S05-05 (reconciliation), S05-07 (lost callback), `seed.sh`, `reset.sh` | generated, NOT EXECUTED |
| duplicate or retry behaviour | S05-03, S05-08 (refund replay), S05-09 (duplicate webhook), `IdempotencyTest`, `WebhookTest`, `RefundTest` | generated, NOT EXECUTED |
| operational visibility | `GET /lab/stats` (`?format=flat`), `GET /lab/vendors`, `GET /lab/config`, `X-Request-Id`, `.run/logs/app.log`, `/actuator/health` | `LabApiTest`, `ServiceStatsTest`; generated, NOT EXECUTED |
| deterministic waits instead of sleeps | tests poll with bounded `Waits.until`; counters publish the request total last; a `MutableClock` makes reconciliation age deterministic | partial: see `docs/10-TESTING.md` (timing-sensitive tests) |
| performance separated from correctness | scenarios assert safety properties and generous physical bounds only; timings are REPORT ONLY | generated |

## 5. Spec section 7A.A: failure-first workflow, per scenario

Each scenario script header carries: ID, title, business impact, prerequisites, working directory, configuration key to change, predicted outcome, diagnostic hypotheses, fix, rollback, cleanup, expected runtime, production adaptation. `docs/09-SCENARIOS.md` adds purpose, how to run, steps, the fixed assertions as a table, PREDICTED outcome, what a failure would mean, the pattern or principle proven, fix and rollback, production adaptation and a blank result table (sub-headings x.1 .. x.8).
The incident timeline, mitigation and blameless postmortem requirement is met by [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) (all fictional, with a blank template). Assertion counts were read from the scenario scripts (the `assert_*` lines between `== Assertions ==` and `finish_assertions`) and agree with the script headers and with `docs/09-SCENARIOS.md`; automated test counts are in `docs/10-TESTING.md`. SKIPPED is never PASS (no Week 05 scenario uses the SKIPPED convention).

| Scenario | Script | `docs/09-SCENARIOS.md` | Assertions in script | Baseline vs fix or reason for none | Automated tests | Status |
|---|---|---|---|---|---|---|
| S05-01 | `scenarios/S05-01.sh` | heading "2. S05-01" | 11 | zenpay hint rejected while not enabled, accepted after one configuration change; `changecost` core scan | `ExtensibilityTest`, `ProviderFactoryTest`, `ZenPayAdapterContractTest`, `ChangeCostCommandTest`, `ArchitectureRulesTest` | generated, NOT EXECUTED |
| S05-02 | `scenarios/S05-02.sh` | heading "3. S05-02" | 18 | verification of the three Strategy families; the invalid instruments and the routing hint are the controls | `MethodHandlersTest`, `FeePolicyTest`, `RoutingStrategiesTest`, `PaymentApiTest`, `LabApiTest` | generated, NOT EXECUTED |
| S05-03 | `scenarios/S05-03.sh` | heading "4. S05-03" | 15 | 20 concurrent same-key and different-key requests versus the idempotency claim and the order guard | `IdempotencyRegistryTest`, `IdempotencyTest`, `OrderGuardTest`, `CliGatewayTest` | generated, NOT EXECUTED |
| S05-04 | `scenarios/S05-04.sh` | heading "5. S05-04" | 15 | cardco DOWN with one candidate (fail fast) versus FAILOVER versus a late card (no failover) versus a decline | `FailoverTest`, `ProviderContractTest`, `CardCoClientTest`, `LabApiTest` | generated, NOT EXECUTED |
| S05-05 | `scenarios/S05-05.sh` | heading "6. S05-05" | 20 (12 late charge, 6 never recorded, 2 token) | the legacy "timeout is a failure" (S05-06) versus the explicit UNKNOWN state and reconciliation | `ReconciliationTest`, `AdminApiTest`, `TimeoutGuardProviderTest`, `PaymentApiTest` | generated, NOT EXECUTED (C-05, C-13) |
| S05-06 | `scenarios/S05-06.sh` | heading "7. S05-06" | 11 | the coupled legacy engine versus the refactored engine behind the same seam | `LegacyPaymentProcessorTest`, `LegacyParityTest`, `LegacyEngineTest`, `ChangeCostCommandTest` | generated, NOT EXECUTED (17 section 8 items 6, 23) |
| S05-07 | `scenarios/S05-07.sh` | heading "8. S05-07" | 16 | synchronous card versus asynchronous UPI without wait, with `waitMs` 3000 and 300, a lost callback and a failed callback; timings REPORT ONLY | `AsyncConfirmationTest`, `PaymentApiTest`, `UpiNetGatewayTest`, `UpiNetAdapterContractTest`, `AdminApiTest` | generated, NOT EXECUTED (C-06, C-13) |
| S05-08 | `scenarios/S05-08.sh` | heading "9. S05-08" | 15 | every wrong refund is the fault; the exact status and code, and the vendor refund ledger, are the control | `RefundTest`, `PaymentRefundTest`, `RefundApiTest` | generated, NOT EXECUTED (17 section 8 items 9, 18) |
| S05-09 | `scenarios/S05-09.sh` | heading "10. S05-09" | 18 | duplicate, late, forged and misrouted callbacks versus the state table, the HMAC and the event-id store | `PaymentStateTableTest`, `WebhookTest`, `WebhookApiTest`, `WebhookSignerTest`, `CliGatewayTest` | generated, NOT EXECUTED (17 section 8 item 3) |
| S05-10 | `scenarios/S05-10.sh` | heading "11. S05-10" | 15 | a listener that throws on every event versus failure isolation at the bus; duplicate callbacks versus one receipt | `PaymentEventBusTest`, `ListenersTest`, `ObserverAndResetTest`, `LabApiTest` | generated, NOT EXECUTED (17 section 8 item 11) |
| S05-11 | `scenarios/S05-11.sh` | heading "12. S05-11" | 17 | catalogue drift and forbidden imports are the fault; `GET /lab/patterns` and `ArchitectureRulesTest` are the control | `PatternCatalogTest`, `LabApiTest`, `ArchitectureRulesTest` | generated, NOT EXECUTED (C-20; 17 section 8 item 25) |
| S05-12 | `scenarios/S05-12.sh` | heading "13. S05-12" | 19 (12 bad inputs, PAN echo, internals leak, admin 200, 4 secret searches) | the bad inputs are the fault; the exact status and code, no echo and no secret are the control | `InputHardeningTest`, `StrictJsonTest`, `PaymentValidationTest`, `WebhookSignerTest`, `LabDisabledTest` | generated, NOT EXECUTED (C-02, C-15; 17 section 8 items 12, 14, 15, 24) |

Total: 190 fixed assertions (11 + 18 + 15 + 15 + 20 + 11 + 16 + 15 + 18 + 15 + 17 + 19), no conditional assertion. Mapping of runbook-level and diagnostic material: the symptom table and the troubleshooting tree are in `docs/08-RUNBOOK.md`; incident narratives are in `docs/20-INCIDENTS-AND-RCA.md`; neither replaces a run.

### 5.1 Matrix: scenario by pattern, principle, check and defect

Patterns and principles are the ones the scenario proves (`docs/09-SCENARIOS.md` "Pattern or principle proven"); checks are the C-IDs whose outcome the scenario's PREDICTED result depends on; defects are "17 section 8 item N" entries that qualify the scenario.

| Scenario | Patterns | Principles (SOLID, GRASP) | Checks | Defects (items) | Failure means |
|---|---|---|---|---|---|
| S05-01 | Factory, Adapter, Strategy (routing by hint) | Open/Closed, Dependency Inversion, Protected Variations | C-01, C-03, C-16, C-17 | 13, 25 | provider knowledge leaked into the core, or the registry does not honour configuration |
| S05-02 | Strategy x3 (MethodHandler, FeePolicy, RoutingStrategy) | Single Responsibility, Open/Closed | C-03, C-06, C-17 | 13 | a rule lives in the orchestration instead of a strategy object |
| S05-03 | State (order guard reads status), Pure Fabrication (registry) | Information Expert, GRASP Controller | C-07, C-08, C-19 | 1, 7 | the claim is not atomic, the lock spans the provider call, or the vendor was the only guard |
| S05-04 | Strategy (FailoverRouting), Adapter (failure vocabulary), Decorator (guard) | Liskov Substitution, Protected Variations | C-05, C-13 | 2, 8 | UNKNOWN is treated like NOT_PROCESSED (double charge) or a decline is retried |
| S05-05 | State (UNKNOWN), Decorator (TimeoutGuardProvider), Template Method (queryStatus hooks) | Information Expert, High Cohesion | C-05, C-10, C-12, C-13 | 4, 10, 16, 17 | the timeout is mapped to failure, or reconciliation cannot see the vendor ledger |
| S05-06 | Strategy, Factory, Adapter versus a branch chain | Open/Closed, Single Responsibility, Dependency Inversion | C-08, C-16, C-17 | 6, 23 | the baseline was fixed (no longer a baseline) or the seam leaks behaviour differences |
| S05-07 | State (PENDING), Observer-style callback through `WebhookEmitter`, Decorator | Dependency Inversion (emitter interface), Protected Variations | C-04, C-06, C-09, C-13 | 3, 4, 11 | the facade blocks for the confirmation, the delay is not applied, or the callback is not signed and delivered |
| S05-08 | State (refund triggers), Builder-free value `Refund` | Information Expert, Single Responsibility | C-02, C-19 | 9, 18 | a repeated request refunded again, or REFUNDED is not terminal |
| S05-09 | State (80-cell table), Pure Fabrication (event-id store) | Information Expert, Dependency Inversion (`WebhookSigner`) | C-04, C-06, C-07, C-19 | 3, 14 | the table allows an illegal move, the event id is not remembered per provider, or the signature is skipped |
| S05-10 | Observer (`PaymentEventBus`), Pure Fabrication (listeners) | Open/Closed, Single Responsibility | C-08, C-17 | 11 | the bus propagates a listener exception, stops at the first failure, or the receipt listener is not idempotent |
| S05-11 | none of its own (it keeps "every pattern has code" honest), Dependency Inversion enforced | Dependency Inversion, Interface Segregation | C-14, C-18, C-20 | 13, 25 | the catalogue drifted from the code, a forbidden import was added, or reflection fails in the fat jar |
| S05-12 | Chain of filters (request id, no-store, stats, body limit), central exception handler | Single Responsibility, secure defaults | C-02, C-10, C-11, C-12, C-15 | 12, 14, 15, 24 | a body is parsed before the size check, an error echoes the input, or a secret reaches a response or the log |

Rows that no scenario covers (covered by tests only): Builder validation (`PaymentRequestTest`, `ProviderChargeTest`), the `ProviderMetrics` counters (`ProviderMetricsTest`; S05-02 and S05-04 read vendor ledgers, not metrics), `StartupChecks` refusals (`StartupChecksTest`), the lab `Cli` argument rules (`ArgsTest`, `CliDispatchTest`), `StrictJson` (`StrictJsonTest`).

Performance-lab recording requirements (7A.A second paragraph) and where each is satisfied:

| Required record | Where | Gap |
|---|---|---|
| warm-up | none: the lab tools are functional drivers, not benchmarks | the first request after a start includes class loading; repeat each timed scenario (S05-05, S05-07) before believing a timing failure |
| dataset | the fixed fixture O1, O2, O3; one payment per order | one dataset shape only |
| concurrency, arrival rate | `duplicates --count N --concurrency C` (latch-released burst of at most 200 requests) | a closed burst, no arrival-rate generator |
| duration | request counts, not durations | count-bound |
| hardware, resource limits, versions | the run header template in `docs/17-VERIFICATION.md` (section 5 and section 6) | to be filled on the Mac |
| repeated runs | method in `docs/11-PERFORMANCE.md` | not automated |
| throughput, percentiles, error and timeout rates | `duplicates` prints status counts and `elapsed_ms`; `timeline` prints `polls` and `elapsed_ms` | no percentiles: not a benchmark harness |
| CPU, memory, GC | `top`, `jcmd` by hand | none scripted |
| queue depth, dependency metrics | `GET /lab/stats` (`requests.maxInFlight`, `providers` counters, `bus`), `GET /lab/vendors` | in-process counters only |
| before and after under the same workload | S05-06 (legacy versus refactored, same nine cases and same burst) | not executed |
| coordinated omission and generator saturation | `docs/11-PERFORMANCE.md` (interpretation) | the burst is a closed model; the generator JVM shares the laptop with the server |
| blank measured-results tables | every scenario section x.8 in `docs/09-SCENARIOS.md`, `docs/11-PERFORMANCE.md` | none |

## 6. Spec section 7A.B: additional documents and ADRs

| Item | File | Status |
|---|---|---|
| 18 technology comparisons | `docs/18-TECHNOLOGY-COMPARISONS.md` | generated, NOT EXECUTED |
| 19 capacity planning (cross-reference to the Week 15 model) | `docs/19-CAPACITY-PLANNING.md`; [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | generated, NOT EXECUTED |
| 20 incidents and RCA | `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED |
| 21 migration and evolution (legacy to refactored, a new provider, a durable store) | `docs/21-MIGRATION-AND-EVOLUTION.md` | generated, NOT EXECUTED |
| 22 decision defense | `docs/22-DECISION-DEFENSE.md` | generated, NOT EXECUTED |
| ADR index and decision map | `docs/adr/README.md` | generated |

| ADR | File | Decision grounded in | Evidence or pending experiment | Status |
|---|---|---|---|---|
| ADR-001 | `docs/adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md` | `pom.xml`, `PayPlayApplication.java`, `application.properties` | C-01, C-03; `StartupChecksTest`; 17 section 8 items 1, 26 | generated, NOT EXECUTED |
| ADR-002 | `docs/adr/ADR-002-money-as-long-minor-units-inr-only.md` | `domain/Order.java`, `OrderCatalog.java`, `PaymentRequest.java` | `DomainBasicsTest`, `PaymentRequestTest`; S05-02 (fees); 17 section 8 item 5 | generated, NOT EXECUTED |
| ADR-003 | `docs/adr/ADR-003-strategy-for-methods-routing-and-fees.md` | `core/method/*`, `provider/routing/*`, `provider/fee/*` | `MethodHandlersTest`, `RoutingStrategiesTest`, `FeePolicyTest`; S05-02 | generated, NOT EXECUTED |
| ADR-004 | `docs/adr/ADR-004-factory-and-registry-for-provider-creation.md` | `provider/ProviderFactory.java`, `ProviderRegistry.java`, `*Blueprint.java` | `ProviderFactoryTest`, `ExtensibilityTest`; S05-01; C-17; 17 section 8 item 25 | generated, NOT EXECUTED |
| ADR-005 | `docs/adr/ADR-005-adapter-per-vendor-with-template-method.md` | `provider/AbstractProviderAdapter.java`, `*Adapter.java`, `provider/vendor/*` | `ProviderContractTest` x 4; S05-04; 17 section 8 items 2, 21 | generated, NOT EXECUTED |
| ADR-006 | `docs/adr/ADR-006-decorators-for-timeout-and-metrics.md` | `provider/decorator/*` | C-05; `TimeoutGuardProviderTest`, `MeteredProviderTest`; S05-05; 17 section 8 item 8 | generated, NOT EXECUTED |
| ADR-007 | `docs/adr/ADR-007-state-pattern-for-payment-lifecycle.md` | `domain/Payment.java`, `domain/state/*` | `PaymentStateTableTest`, `PaymentTest`; S05-08, S05-09 | generated, NOT EXECUTED |
| ADR-008 | `docs/adr/ADR-008-observer-event-bus-with-failure-isolation.md` | `observer/*` | `PaymentEventBusTest`, `ListenersTest`; S05-10; 17 section 8 item 11 | generated, NOT EXECUTED |
| ADR-009 | `docs/adr/ADR-009-builder-for-immutable-requests.md` | `domain/PaymentRequest.java`, `port/ProviderCharge.java` | `PaymentRequestTest`, `ProviderChargeTest`; 17 section 8 item 13 | generated, NOT EXECUTED |
| ADR-010 | `docs/adr/ADR-010-dependency-inversion-ports-and-architecture-test.md` | `port/*`, `core/PaymentFacade.java`, `ArchitectureRulesTest.java` | `ArchitectureRulesTest`; S05-01, S05-11; 17 section 8 item 25 | generated, NOT EXECUTED |
| ADR-011 | `docs/adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md` | `idempotency/IdempotencyRegistry.java`, `core/PaymentService.java` | `IdempotencyRegistryTest`, `IdempotencyTest`, `OrderGuardTest`; S05-03, S05-08; C-08, C-19; 17 section 8 items 1, 7 | generated, NOT EXECUTED |
| ADR-012 | `docs/adr/ADR-012-unknown-state-and-reconciliation.md` | `domain/state/UnknownState.java`, `core/Reconciler.java` | `ReconciliationTest`, `AdminApiTest`; S05-05, S05-07; 17 section 8 items 4, 16, 17 | generated, NOT EXECUTED |
| ADR-013 | `docs/adr/ADR-013-failover-only-on-not-processed.md` | `core/PaymentService.java`, `provider/routing/FailoverRouting.java` | `FailoverTest`; S05-04 | generated, NOT EXECUTED |
| ADR-014 | `docs/adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md` | `core/WebhookSigner.java`, `WebhookProcessor.java`, `config/InProcessWebhookEmitter.java` | C-04, C-06; `WebhookTest`, `AsyncConfirmationTest`; S05-07, S05-09; 17 section 8 item 3 | generated, NOT EXECUTED |
| ADR-015 | `docs/adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md` | `legacy/LegacyPaymentProcessor.java`, `config/StartupChecks.java` | `LegacyPaymentProcessorTest`, `LegacyEngineTest`; S05-06; 17 section 8 items 6, 23 | generated, NOT EXECUTED |
| ADR-016 | `docs/adr/ADR-016-loopback-secrets-and-lab-endpoints.md` | `application.properties`, `api/LabDisabledController.java`, `config/StartupChecks.java`, `scripts/start.sh` | C-11, C-12; `LabDisabledTest`, `StartupChecksTest`; S05-12; 17 section 8 items 12, 14 | generated, NOT EXECUTED |

## 7. Spec section 7A.C: Week 05 comparisons and additional scenario assignments

Spec row 05: conditional branching baseline versus Strategy, Factory and Adapter; duplicate payment and provider timeout; synchronous versus asynchronous simulated payment confirmation. The brief fixes the comparison labs below; each has a PREDICTED direction only, never a winner.

| 7A.C requirement | Runnable variant | Script or command | Expected observation doc | Blank results table | Status |
|---|---|---|---|---|---|
| Conditional branching baseline versus Strategy, Factory, Adapter (what a change costs) | `--engine legacy --lab` versus the default engine behind `PaymentFacade`; `changecost` | S05-06, S05-01 | `docs/09-SCENARIOS.md` headings "7. S05-06" and "2. S05-01"; [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md); ADR-015 | yes | generated, NOT EXECUTED (the line and branch counts are REPORT ONLY) |
| Duplicate payment | `duplicates --mode same-key` and `--mode different-keys` on both engines | S05-03, S05-06 | heading "4. S05-03"; ADR-011 | yes | generated, NOT EXECUTED (C-08) |
| Provider timeout (unknown state, reconciliation) | `--timeout-ms 300`, `tok_card_late_001`, `tok_card_timeout_001`, `POST /api/v1/admin/reconcile` | S05-05 | heading "6. S05-05"; ADR-012 | yes | generated, NOT EXECUTED (C-05, C-13) |
| Synchronous versus asynchronous simulated confirmation | card versus UPI `slow001`, `waitMs` 0, 300, 3000, `never001`, `fail001` | S05-07 | heading "8. S05-07"; ADR-014 | yes | generated, NOT EXECUTED (C-06, C-13; timings REPORT ONLY) |
| Failover versus fail fast | routing FAILOVER versus BY_METHOD with cardco DOWN | S05-04 | heading "5. S05-04"; ADR-013 | yes | generated, NOT EXECUTED |
| independent variants, own start and test path; one runtime at a time | the engine and routing are start flags (`--engine`, `--routing`, `--providers`, `--timeout-ms`, `--min-age-ms`, `--lab`); the tests start their own servers on random ports | `bash scripts/run-scenario.sh all` (PASS, FAIL and SKIPPED table) | `docs/09-SCENARIOS.md` heading "14. Running order, dependencies and summary" | n/a | generated, NOT EXECUTED |

## 8. Spec section 7A.D (million-user laboratory)

Applicability decided in `GENERATION_BRIEF.md` section 8: the spec lists the million-user laboratory for specific weeks and Week 05 is not one of them; the weeks that host the full items are cross-referenced. Everything here is a local, small-scale demonstration of the mechanism on one laptop; no million-user claim is made and no number is measured.

| 7A.D item | Applies to Week 05? | Evidence (document, scenario, load profile) | Status |
|---|---|---|---|
| 1 uncached reads exhaust connections; platform vs virtual threads | no | no read-heavy path and no thread-model comparison in Week 05 (the guard uses a virtual-thread-per-task executor, no bulkhead: 17 section 8 item 8); hosted in Weeks 02 and 04 | n/a, reason recorded |
| 2 slow dependency inside the request path | in miniature: yes | the provider timeout bounds the wait (S05-05) and `waitMs` shows what a synchronous facade over an asynchronous provider costs a request thread (S05-07); `docs/11-PERFORMANCE.md` | generated, NOT EXECUTED |
| 3 bounded admission, deadlines, load shedding | in miniature: bounded waits only | `waitMs` 0..5000, guard timeout 1..10000, idempotency wait 100..30000, body 4096 bytes; no load shedding; the full items are Week 02 and Week 04 (deadlines) | generated, NOT EXECUTED |
| 4 caches, stampede, hot key | no | no cache in Week 05; `Cache-Control: no-store` on every `/api/v1` response; hosted in Week 13 | n/a, reason recorded |
| 5 connection budget across replicas | no | one instance, no pool; hosted in Weeks 02 and 04 | n/a, reason recorded |
| 6 broker backlog | no | no broker; the event bus is in process and synchronous (17 section 8 item 11); hosted in Weeks 11 and 15 | n/a, reason recorded |
| 7 ten buyers and three phones | in miniature: yes | S05-03 (20 concurrent buyers of one order: exactly one SUCCEEDED, one vendor charge); `OrderGuardTest`, `IdempotencyTest` | generated, NOT EXECUTED (C-08) |
| 8 retry storm, downstream outage, cascading failure | partly: downstream outage (vendor DOWN) | S05-04, `ProviderContractTest`; retries and circuit breakers are deliberately NOT built (ADR-013 explains why a blind retry of a charge is dangerous; Week 12 hosts them) | generated, NOT EXECUTED |
| full capacity model | no, cross-reference only | `docs/19-CAPACITY-PLANNING.md` links to [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md); hosted in Week 15 | n/a, reason recorded |

## 9. Spec section 7A.E: completion gates

| Gate | Week 05 evidence | Status |
|---|---|---|
| every comparison variant, scenario ID, ADR, migration drill, load profile and the five additional documents are in the manifest and catalogue | the root manifest and catalogue are maintained outside this folder: [../00-foundation/ARCHITECTURE_CATALOG.md](../00-foundation/ARCHITECTURE_CATALOG.md), [../00-foundation/GENERATION_MANIFEST.md](../00-foundation/GENERATION_MANIFEST.md), [../00-foundation/PROGRESS.md](../00-foundation/PROGRESS.md) | to be reconciled by the repository owner |
| root `SCENARIO_COVERAGE.md` maps requirements to project, source, script, test, documentation, status | [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md) links here | generated |
| six daily lessons integrating the new labs, core 90-minute work separated from optional | `docs/16-DAILY-LESSONS.md` | generated, NOT EXECUTED |
| mandatory artefacts generated and statically checked for consistency | this file and `docs/17-VERIFICATION.md` (heading "1. What was generated" and heading "2. How the review was done") | statically reviewed by reading only (the `.static-review` marker is decided by the repository owner, see the sign-off section of the verification document) |
| execution, measured performance and learning mastery are separate statuses | all documents: NOT EXECUTED; result tables blank | pending |

## 10. Business-case checklist (spec 4A Week 05 and 7A.C row 05)

One row per business-case item of the PayPlay brief. Status of every row: GENERATED, NOT EXECUTED. The "Evidence on the Mac" column names the command that would turn the row from `generated` into `executed`; no row has been run. A single scenario run (`bash scripts/run-scenario.sh S05-nn`, working directory `week-05`) needs the default runtime already running for the DEPENDENT scenarios (S05-02 and S05-04 part A, S05-03, S05-07, S05-08, S05-09, S05-10, S05-11, S05-12: `bash scripts/start.sh --lab`) and exits 2 with nothing asserted otherwise; the SELF-RESTARTING scenarios (S05-01, S05-05, S05-06) start the runtime themselves. `bash scripts/run-scenario.sh all` prepares each scenario and prints a PASS, FAIL or SKIPPED table (verify on the Mac).

| # | Business-case item | Scenario | Source | Test | Doc | Evidence on the Mac (verify on the Mac) | Status |
|---|---|---|---|---|---|---|---|
| 1 | Three orders in INR minor units (O1 99900, O2 250000, O3 4950); no payments at start | S05-02, S05-03 | `domain/OrderCatalog.java`, `config/LabResetService.java` | `DomainBasicsTest` | `docs/01-REQUIREMENTS.md`; ADR-002 | `bash scripts/seed.sh` prints `orders=3`-style reset result | GENERATED, NOT EXECUTED |
| 2 | A shopper pays with a card, a UPI address or a wallet; each method has its own grammar, provider and fee | S05-02 | `core/method/*`, `provider/*Adapter.java`, `provider/fee/*` | `MethodHandlersTest`, `FeePolicyTest`, `PaymentHappyPathTest` | ADR-003 | S05-02 | GENERATED, NOT EXECUTED |
| 3 | A new provider is added without changing the orchestration | S05-01 | `provider/ZenPay*.java`, `ProviderFactory.java` | `ExtensibilityTest`, `ArchitectureRulesTest` | ADR-004, ADR-010 | S05-01 | GENERATED, NOT EXECUTED |
| 4 | A duplicate payment produces exactly one charge | S05-03 | `IdempotencyRegistry.java`, `PaymentService.java` | `IdempotencyTest`, `OrderGuardTest` | ADR-011 | S05-03; check C-08 | GENERATED, NOT EXECUTED (17 section 8 items 1, 7) |
| 5 | A provider failure fails fast, or fails over only when nothing was charged | S05-04 | `PaymentService.java`, `FailoverRouting.java` | `FailoverTest` | ADR-013 | S05-04 | GENERATED, NOT EXECUTED |
| 6 | A provider timeout is an explicit UNKNOWN state, resolved by reconciliation | S05-05 | `UnknownState.java`, `Reconciler.java`, `TimeoutGuardProvider.java` | `ReconciliationTest`, `AdminApiTest` | ADR-012 | S05-05; checks C-05, C-13 | GENERATED, NOT EXECUTED (17 section 8 items 4, 10, 16, 17) |
| 7 | The coupled baseline and the refactor can be compared by ledger, not only by HTTP status | S05-06 | `LegacyPaymentProcessor.java`, `ChangeCostCommand.java` | `LegacyEngineTest`, `LegacyParityTest` | ADR-015 | S05-06 | GENERATED, NOT EXECUTED (17 section 8 items 6, 23) |
| 8 | An asynchronous provider is confirmed by a signed webhook, a bounded wait, or reconciliation | S05-07 | `UpiNetGateway.java`, `InProcessWebhookEmitter.java`, `Payment.awaitSettled` | `AsyncConfirmationTest`, `UpiNetGatewayTest` | ADR-014 | S05-07; checks C-06, C-13 | GENERATED, NOT EXECUTED |
| 9 | An invalid refund is rejected and a repeated refund is answered, not executed | S05-08 | `Payment.addRefund`, `PaymentService.refund` | `RefundTest`, `PaymentRefundTest`, `RefundApiTest` | ADR-007, ADR-011 | S05-08 | GENERATED, NOT EXECUTED (17 section 8 items 9, 18) |
| 10 | Callbacks are safe: forged, duplicate, late and misrouted ones change nothing | S05-09 | `WebhookSigner.java`, `WebhookProcessor.java`, `domain/state/*` | `WebhookTest`, `WebhookApiTest`, `PaymentStateTableTest` | ADR-007, ADR-014 | S05-09; check C-04 | GENERATED, NOT EXECUTED (17 section 8 item 3) |
| 11 | A failing listener never breaks a payment; one receipt per payment | S05-10 | `PaymentEventBus.java`, `ReceiptListener.java` | `PaymentEventBusTest`, `ListenersTest` | ADR-008 | S05-10 | GENERATED, NOT EXECUTED (17 section 8 item 11) |
| 12 | Every pattern has code and a test; dependency rules are executable | S05-11 | `PatternCatalog.java`, `ArchitectureRulesTest.java` | `PatternCatalogTest`, `ArchitectureRulesTest` | ADR-010 | S05-11; check C-20 | GENERATED, NOT EXECUTED (17 section 8 item 25) |
| 13 | Bad input gets one error body, the instrument is never echoed, secrets never leak | S05-12 | `BodyLimitFilter.java`, `BodyReader.java`, `ApiExceptionHandler.java` | `InputHardeningTest` | ADR-016 | S05-12; checks C-02, C-15 | GENERATED, NOT EXECUTED (17 section 8 items 12, 14, 15, 24) |
| 14 | Secure defaults: loopback, generated per-start secrets, lab endpoints 404 when off, no secret on a command line | all scenarios (via `start.sh`) | `StartupChecks.java`, `LabDisabledController.java`, `scripts/start.sh` | `StartupChecksTest`, `LabDisabledTest` | ADR-016 | checks C-11, C-12 | GENERATED, NOT EXECUTED (17 section 8 items 12, 14) |

## 11. Open items (coverage gaps found while mapping)

| Gap | Impact on coverage | Reference |
|---|---|---|
| nothing was compiled, started or run | every row is `generated`; Boot 4, Spring 7, Tomcat 11 and Jackson 3 behaviour is UNVERIFIED | 17 section 8 items 26 and 21; C-01, C-02, C-03 |
| Spring Boot 4.0.0 was not available locally for verification | if 4.0.0 does not resolve, pin 4.0.3 | 17 section 8 item 26; C-01 |
| `UpiNetAdapterContractTest` skips 2 inherited tests with `assumeTrue`, so `test.sh` reports `skipped=2` and the 14 contract tests run 4 times (the declared 115 provider tests execute as 157) | the PREDICTED surefire total is 479 run, 2 skipped, not 437 | 17 section 8 item 21; `docs/10-TESTING.md` |
| S05-04 and S05-10 read the event bus counters, not the audit trail content, because the trail has no HTTP endpoint | the brief wording "the audit trail has ..." is proved by `ListenersTest` and `ObserverAndResetTest`, not by the scenario | `docs/09-SCENARIOS.md` headings "5. S05-04" and "11. S05-10" |
| the scenario scripts predict "at least 1" for the architecture test while it declares 7 tests | S05-11 would pass with one test; the exact number is in `docs/10-TESTING.md` | S05-11 |
| UPI timings (200 ms, 1500 ms) and the 300 ms guard are asserted only through generous bounds | a loaded machine can break a bound; repeat before believing a failure | C-13 |
| the lab endpoints have no token and the Host header is not validated | lab mode is for loopback only | 17 section 8 item 12; `docs/12-SECURITY.md` |
| the legacy engine still receives in-process UPI confirmations (404, `webhooks.rejected`) | cosmetic counter noise in S05-06 | 17 section 8 item 23 |
| `run-scenario.sh all` counts exit 1 from `need_cmd` and exit 2 both as FAIL | a missing tool is reported as a scenario failure | 17 section 8 item 22 |
| the webhook secret and admin token are visible to the same OS user through `ps eww` | acceptable for a local lab only | 17 section 8 item 14; C-11 |
| every number is a prediction | no row can move past `generated` before the Mac runs | `docs/17-VERIFICATION.md` heading "3. Execution order on the Mac" |
