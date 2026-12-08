# ADR-001: Java 21, Spring Boot 4, Spring MVC, one Maven module, state in memory

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was compiled, started, tested or measured. The Boot 4.0.0 starter names, the Jackson 3 strict reader and the concurrency tests are PREDICTED to work, not observed. Limits: 17 section 8 items 1, 7, 8, 13, 19 and 26 (all OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md), [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md), [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-016](ADR-016-loopback-secrets-and-lab-endpoints.md).

## Context

### Business context

PayPlay is the payment gateway of a fictional shop. The week teaches design patterns (Strategy, Factory, Adapter, Template Method, Decorator, Observer, Builder, State) and the failure semantics of payments (duplicate requests, unknown outcomes, asynchronous confirmation). The platform must therefore be boring: it must not add a second thing to learn, and it must not hide the behaviour the week wants to show. A shopper pays order O1 (INR 999.00) with a simulated card, UPI address or wallet; a merchant refunds; a provider times out. Every provider, instrument and secret is invented and simulated inside the process.

### Functional requirements

- A synchronous HTTP API on `127.0.0.1:20501` ([01-REQUIREMENTS](../01-REQUIREMENTS.md)): `POST /api/v1/payments` (201 final, 202 not final, 200 replay), refunds, reads, `POST /webhooks/{provider}`, `POST /api/v1/admin/reconcile`, `GET /actuator/health`, and the lab endpoints when lab mode is on.
- A synchronous request may legitimately wait: `waitMs` 0..5000 turns an asynchronous UPI confirmation into a bounded synchronous answer ([ADR-014](ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md)); a duplicate request waits for the first one (`payplay.idempotency.wait-ms`, default 3000).
- Provider calls are bounded by `payplay.provider.timeout-ms` (default 800) and must be cancellable by interrupt ([ADR-006](ADR-006-decorators-for-timeout-and-metrics.md)).
- Deterministic fixture: orders O1=99900, O2=250000, O3=4950 minor units of INR, no payments at start; payment ids `PAY-000001...` restart at 1 after a reset or restart.
- One engine switch: `payplay.engine=refactored` (default) or `legacy` (lab only), both behind `PaymentFacade` ([ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md)).

### Non-functional requirements

- Runs on a developer Mac with only a JDK and Maven: no Docker, no database, no network dependency (see [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)).
- Exact, repeatable assertions: 437 declared `@Test` methods and 12 scenarios with 190 assertions all rely on a known fixture.
- Blocking code must stay readable: the core is a sequence of steps (validate, claim, guard, charge, complete) that a reader can follow top to bottom.
- Concurrency must be correct by construction in a few places only (the order guard, the idempotency claim, the payment aggregate), because the tests rely on it.

### Constraints

- Spring Boot 4.0.0 is the pinned release for the curriculum and could not be resolved on the generation machine (check C-01; 17 section 8 item 26). The starter names `spring-boot-starter-webmvc`, `spring-boot-starter-actuator` and `spring-boot-starter-test` are UNVERIFIED.
- No Mockito, no AssertJ, no ArchUnit, no extra library: JUnit 5 and Spring Boot test only. The lab `Cli` uses JDK classes only.
- Weeks are isolated: nothing at run time refers to another week.

## Options considered

### A. Runtime and threading model

| Option | Viable? | Assessment |
|---|---|---|
| A1. Spring MVC on Tomcat platform threads for requests; a virtual-thread-per-task executor only inside `ProviderFactory` for the timeout guards (chosen) | Yes | Blocking, linear code; the one place that needs cancellation (a vendor call that must be interrupted after 800 ms) gets cheap threads. Tomcat's request pool still bounds how many requests can wait at once. |
| A2. Spring MVC with virtual threads for every request (`spring.threads.virtual.enabled=true`) | Yes | Many more concurrent waiters for `waitMs` and duplicate waits. It hides the very cost the week wants to show (a held request thread, S05-07) and `synchronized` blocks around `wait()` in `Payment.awaitSettled` interact with pinning on Java 21 (verify on the Mac). |
| A3. Spring WebFlux (reactive) | Yes | Right for truly nonblocking dependencies. The vendors here are blocking in-process simulators and the core is sequential and stateful; a reactive rewrite would bury the patterns under operators. |
| A4. Plain `HttpServer` from the JDK, no Spring | Yes | Fewer moving parts, but the week would re-implement filters, error mapping and configuration binding that are not its subject. |

Selection criteria, in order: (1) readable blocking code that shows the patterns, (2) cancellation of a timed-out vendor call, (3) one familiar framework, (4) the cost of a blocked request thread stays visible.

### B. Module structure

| Option | Viable? | Assessment |
|---|---|---|
| B1. One Maven module `payplay`, boundaries enforced by `ArchitectureRulesTest` (chosen) | Yes | One `pom.xml`, one build command, one fat jar. The risk (a package imports something it should not) is turned into a failing test ([ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md)). |
| B2. Multi-module: `domain`, `port`, `core`, `providers`, `web` | Yes | The compiler would enforce dependency direction for free. It costs five poms, a parent and a longer cold build for a lab whose point is the patterns; an earlier week already showed a multi-module build. |
| B3. Ports in a separate artifact so a vendor SDK could be shipped alone | Yes | Realistic for a platform team; premature here, there is no second consumer. |

### C. State

| Option | Viable? | Assessment |
|---|---|---|
| C1. In memory: `PaymentStore` (concurrent maps plus per-order monitors and per-payment refund locks), `IdempotencyRegistry`, the webhook event-id memory, the vendor ledgers (chosen) | Yes | Zero setup, deterministic, concurrency is visible in about 100 lines. The limits are written down (items 1 and 7). |
| C2. Embedded database (H2) or SQLite | Yes | Durability and transactions for free; adds a driver, a schema and SQL dialect noise, and moves the duplicate-payment guard from visible Java locks into a transaction isolation topic of another week. |
| C3. PostgreSQL | Yes | The production answer; needs Docker, which this week deliberately does not use ([../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)). |
| C4. Event-sourced log on disk | Yes | Fits the `PaymentEvent` history; file handling is noise here. |

## Decision

A1 + B1 + C1.

- Java 21 (`<java.version>21</java.version>`): records for every value and view (`PaymentView`, `ProviderResult`, `PayCommand`, ...), `switch` expressions without a default in `PaymentStates.of` (a new `PaymentStatus` constant fails to compile), pattern-matching `instanceof`, and `Executors.newVirtualThreadPerTaskExecutor()` in `ProviderFactory` (shut down by `close()`).
- Spring Boot parent `4.0.0`, Spring MVC (`spring-boot-starter-webmvc`), actuator limited to health, Jackson 3 (`tools.jackson.databind.json.JsonMapper`). The strict mapper bean `payPlayJsonMapper` in `ServiceBeans` is the single JSON reader; `BodyReader` parses bodies itself so strictness does not depend on a framework default.
- One module: `pom.xml` (`finalName` `payplay`, `mainClass` `com.senior.payplay.PayPlayApplication`, surefire `forkCount` 1 and `reuseForks` true because the Spring tests share one in-memory gateway). `target/classes` also serves the lab `Cli` (`java -cp target/classes com.senior.payplay.lab.Cli`).
- State in memory, each piece with the narrowest lock that works: `PaymentStore` (package-private in `core`: `ConcurrentHashMap` by id and by order, a monitor object per order, a `ReentrantLock` per payment for refunds), `Payment` (every mutator `synchronized` on the instance, `wait`/`notifyAll` for `awaitSettled`), `IdempotencyRegistry`, `PaymentEventBus` counters, `AuditTrailListener` and `ReceiptListener` maps. No global lock: the charge path holds no lock across a provider call.
- Everything is wired in `ServiceBeans` (composition root). `StartupChecks` refuses unsafe settings; the beans that read settings are `@DependsOn("startupChecks")`.
- `LabResetService.resetAll()` is the one place that clears everything for `POST /lab/reset` (`{"status":"reset","orders":3}`) and for the test base class; a restart re-creates the fixture and forgets payments, keys and event ids.

## Rejected alternatives and reasons

- A2: it would make the cost of `waitMs` invisible and needs a pinning review of `Payment.awaitSettled`. It becomes right when the lab's question changes to "how many slow waiters can one node hold" (a load-lab question, not a pattern question).
- A3: wrong tool while the dependencies block; right when every dependency is nonblocking and backpressure matters.
- A4: re-implements the web layer without teaching a pattern.
- B2: right for a team that wants the compiler to enforce boundaries; here a 7-test architecture check gives 90 percent of the value at 10 percent of the build cost.
- B3: no second consumer exists.
- C2 and C3: durability is Week 02 and 03 material; this week must run with only the JVM.
- C4: a later topic.

## Consequences

### Positive

- The whole payment path is readable as one sequence in `PaymentService.pay`; a reader sees where locks are and, more importantly, where none are.
- A blocked request is a real, countable thing: a `waitMs=5000` request holds one Tomcat thread for up to 5 s. ILLUSTRATIVE arithmetic (Little's Law, see [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)): L = lambda x W, so with Tomcat's default 200 request threads (Boot default, verify on the Mac) at most about 200 / 5 = 40 such requests per second can be sustained before threads run out. Not measured.
- Startup in seconds, no cleanup between scenarios beyond `POST /lab/reset` or a restart.
- Exact assertions: three orders, `PAY-000001` first, counters restart at 0.

### Negative

- No durability: a restart forgets payments, idempotency keys and webhook event ids (item 1), so a "duplicate after restart" is a new payment. No multi-instance idempotency: two instances would each accept the same key.
- The idempotency registry and the event-id memory have no expiry and no size bound (items 1, 3, 7); the audit trail is unbounded until `clear()`.
- Abandoned vendor calls are cancelled by interrupt but not limited in number: the guard has no bulkhead (item 8).
- `PaymentStore.clear()` and `PaymentService.reset()` are not atomic against in-flight requests (item 19): lab use only.
- Boot 4.0.0 might not resolve; the fallback is to pin 4.0.3 (item 26, check C-01). Jackson 3 package names (`tools.jackson`) and starter names are UNVERIFIED.
- A single module cannot stop a developer from adding an import; only the test does, and only for the packages it lists (item 25 notes a `provider` and `provider.vendor` cycle the test allows).

## Risks and failure modes

- A new method that touches `Payment` fields without `synchronized` breaks the single consistency boundary; `PaymentTest.concurrentConflictingTriggersLetExactlyOneWin` and `PaymentRefundTest.concurrentRefundsNeverExceedTheCapturedAmount` guard the two write paths that exist.
- Holding the refund lock across the provider call (item 18) means two refunds of one payment queue; a slow vendor makes the second wait.
- Someone copies the in-memory design as the production reference: the production answer is a durable store with a unique constraint on the idempotency key (see [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md) migration trigger).
- `server.address` is loopback and `StartupChecksTest` proves the refusal of other addresses; a reverse proxy placed in front would change the threat model ([12-SECURITY](../12-SECURITY.md)).

## Operational burden

None beyond starting and stopping: `bash scripts/start.sh` (loopback, per-start secrets), `bash scripts/seed.sh` or `POST /lab/reset` to restore the fixture, `bash scripts/reset.sh --yes` to delete `.run/`. See [08-RUNBOOK](../08-RUNBOOK.md). One process at a time; the port is 20501.

## Reversibility

MEDIUM-HIGH. The web layer talks only to `PaymentFacade`; payments are reached through `PaymentStore` (package-private), idempotency through `IdempotencyRegistry`, event ids through `WebhookProcessor`. Replacing the store with a repository touches those three classes and `LabResetService`, not controllers, adapters or the state machine. Changing the module layout is independent of the code (package names are the future module names). Switching to virtual-thread request handling is one property plus a pinning review.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `StartupChecksTest` (9, including `thePackagedDefaultsAreLoopbackSingleInstanceAndLabOff`, `aNonLoopbackServerAddressIsRefused`, `validConfigurationsStartAndTheEngineSwitchPicksTheRightFacade`), `ArchitectureRulesTest` (7), `PaymentTest` (12, including `awaitSettledIsWokenByAnotherThreadApplyingTheOutcome`, `concurrentConflictingTriggersLetExactlyOneWin`), `ObserverAndResetTest.resetForgetsPaymentsEventIdsSequencesRefundNumbersAndIdempotencyKeys`, `LabApiTest.labResetForgetsPaymentsKeysAndVendorState`, `TimeoutGuardProviderTest.theTimeoutInterruptsTheVendorThread`, `ProviderFactoryTest.afterCloseACallIsNotProcessedBecauseTheGuardExecutorIsGone`.
- Scenarios: S05-03 (20 concurrent requests, one charge), S05-05 (timeout 300 ms), S05-07 (a held request thread versus polling), S05-01 and S05-02 (restart and restore of the default runtime).
- Checks pending ([17-VERIFICATION](../17-VERIFICATION.md) section 4): C-01 (Boot 4.0.0 and starter names), C-02 and C-03 (Jackson 3 strict reader, properties binding), C-05 (`Future.cancel(true)` on a virtual-thread executor), C-08 (latch-released concurrency tests on the Mac), C-14 (`local.server.port` and test discovery), C-17 (engine switching and the lazy webhook emitter), C-18 (surefire runs classes sequentially in one JVM).
- No measurement of thread use, memory or lock contention exists; none is claimed.

## Migration trigger

Reconsider if: a scenario needs state across restarts or two instances (then idempotency and the payment store move behind a database with a unique key); the lab's subject becomes how many slow waiters a node holds (then compare A1, A2 and a reactive variant, as a measured experiment); a second team consumes the ports (then B3 or B2); Boot 4.0.0 does not resolve (pin 4.0.3 and note it in 17 section 8 item 26).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01 datastore, D-07 threading model, D-13 in-process structure, D-14 deployment unit), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 8](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md), [item 25](../17-VERIFICATION.md), [item 26](../17-VERIFICATION.md)
