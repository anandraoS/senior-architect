# Week 05 architecture decision records (PayPlay)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision whose evidence is still pending: nothing was compiled, started, tested or measured, and no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S05-01 .. S05-12 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the known-limitations list ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 8, cited as "17 section 8 item N"; 27 items, 26 OPEN = 1-26 and 1 FIXED = 27). Test counts are declared `@Test` methods (437 in the reviewers' recount, recounted again in [../10-TESTING.md](../10-TESTING.md)); executions are PREDICTED, never observed. Numbers in the records are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. No record claims that a pattern is faster, safer or cheaper than another before it was measured: each states a PREDICTED direction, the reasoning and when the prediction would be wrong. No record claims a pattern is universally right: each states the conditions under which the opposite choice is right, and item 13 (pattern density is for teaching; in a small real gateway several of these patterns would be over-engineering) applies to ADR-003 to ADR-010.

Everything is simulated: PayPlay is the payment gateway of a fictional shop, the providers (CardCo, UpiNet, Walletly, ZenPay), instruments, orders and secrets are invented, nothing leaves the process, and state lives in memory ([ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md)).

Decision date of all sixteen records: 2026-12-08 (generation date).

## 1. Index

| ID | Title | Status | Decision in one line | Main evidence (tests, scenarios, items) | Reversibility |
|---|---|---|---|---|---|
| [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md) | Java 21, Boot 4, MVC, one module, in memory | Accepted; Boot 4.0.0 UNVERIFIED (C-01) | Spring MVC on platform threads, virtual threads only inside the provider timeout guard, one Maven module with boundaries enforced by a test, all state in memory so a restart forgets payments. | StartupChecksTest, ArchitectureRulesTest, PaymentTest; S05-01, S05-03; items 1, 7, 8, 18, 19, 26 | Medium-high |
| [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md) | Money as `long` minor units, INR only | Accepted; item 5 OPEN | Amounts are integer minor units (O1 = 99900) with a currency string, fees use integer arithmetic rounded down, the wire accepts only a JSON integer from 1 to 10000000. | FeePolicyTest, PaymentRequestTest, PaymentRefundTest, InputHardeningTest; S05-02, S05-08, S05-12; items 5, 9 | Medium |
| [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md) | Strategy for methods, routing and fees | Accepted; item 13 OPEN | `MethodHandler`, `RoutingStrategy` and `FeePolicy` are three strategy families; the core contains no method or provider name and routing is switchable at run time. | MethodHandlersTest, RoutingStrategiesTest, FeePolicyTest; S05-02, S05-06; items 2, 13 | High |
| [ADR-004](ADR-004-factory-and-registry-for-provider-creation.md) | Factory and registry for provider creation | Accepted; item 25 OPEN | A `ProviderBlueprint` per provider, a `ProviderFactory` that builds the enabled names and decorates them, and an immutable `ProviderRegistry`: adding ZenPay changes no core class. | ProviderFactoryTest, ProviderRegistryTest, ExtensibilityTest; S05-01; items 2, 13, 25 | High |
| [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md) | Adapter per vendor with Template Method | Accepted; item 21 OPEN | Each vendor's incompatible API is wrapped by an adapter on a `final` skeleton (validate, map request, call, translate), and one contract test runs against every adapter. | ProviderContractTest and four adapter subclasses, vendor tests; S05-01, S05-04, S05-05; items 2, 13, 21 | Medium-high |
| [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md) | Decorators for timeout and metrics | Accepted; timing PREDICTED (C-05) | `MeteredProvider(TimeoutGuardProvider(adapter))`: a call that exceeds the bound is cancelled by interrupt and answers UNKNOWN, never FAILED; counters never change a result. | TimeoutGuardProviderTest, MeteredProviderTest, ProviderMetricsTest; S05-05, S05-04; items 8, 9, 25 | High |
| [ADR-007](ADR-007-state-pattern-for-payment-lifecycle.md) | State pattern for the payment lifecycle | Accepted; item 5 OPEN | Eight status classes with one transition table (19 accepted cells of 80), UNKNOWN is a real non-settled state, an illegal move throws before it changes anything. | PaymentStateTableTest, PaymentTest, WebhookTest; S05-09, S05-05; items 5, 13, 20 | High |
| [ADR-008](ADR-008-observer-event-bus-with-failure-isolation.md) | Observer event bus with failure isolation | Accepted; item 11 OPEN | A synchronous in-process bus delivers events in subscription order, a listener exception is counted and never propagated, and one receipt is issued per payment. | PaymentEventBusTest, ListenersTest, ObserverAndResetTest; S05-10; items 1, 11, 13 | High |
| [ADR-009](ADR-009-builder-for-immutable-requests.md) | Builder for immutable requests | Accepted; item 13 OPEN | `PaymentRequest.builder()` and `ProviderCharge.builder()` build immutable records and reject invalid values in `build()` with a message that never contains the instrument. | PaymentRequestTest, ProviderChargeTest; S05-11; item 13 | High |
| [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md) | Dependency inversion: ports and the architecture test | Accepted; items 13, 25 OPEN | The core depends on `ChargePort`, `RefundPort`, `StatusPort` and `PaymentProvider`; `ArchitectureRulesTest` reads the sources and fails when a package imports what it must not know. | ArchitectureRulesTest; S05-01, S05-11; items 13, 25 | High |
| [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md) | Idempotency key and the order-level duplicate guard | Accepted; items 1, 7, 18, 19 OPEN | A client key plus a SHA-256 request fingerprint makes a retry a replay (200), reuse with another body is 422, and a per-order critical section stops two keys from paying one order twice. | IdempotencyRegistryTest, IdempotencyTest, OrderGuardTest; S05-03; items 1, 7, 18, 19 | Medium |
| [ADR-012](ADR-012-unknown-state-and-reconciliation.md) | The UNKNOWN state and reconciliation | Accepted; items 2, 4, 8, 9, 16, 17 OPEN | A timeout is an explicit UNKNOWN state that blocks the order and is resolved by asking the provider's ledger through an authenticated admin reconcile call. | ReconciliationTest, AdminApiTest; S05-05, S05-07; items 2, 4, 8, 9, 16, 17 | Medium |
| [ADR-013](ADR-013-failover-only-on-not-processed.md) | Failover only on NOT_PROCESSED | Accepted; items 2, 8, 13 OPEN; Week 12 will add retries and breakers | The core moves to the next provider only when the first certainly did nothing; after UNKNOWN or a decline it never does, and a blind retry of a charge is not built. | FailoverTest, ProviderContractTest; S05-04, S05-05; items 2, 8, 13 | High |
| [ADR-014](ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md) | Signed webhooks and a bounded wait over async confirmation | Accepted; items 2, 3, 11, 23 OPEN | Provider callbacks carry an HMAC-SHA256 hex signature and an event id that is deduplicated, and `waitMs` 0..5000 turns an asynchronous UPI confirmation into a bounded synchronous answer. | WebhookSignerTest, WebhookTest, WebhookApiTest, AsyncConfirmationTest; S05-07, S05-09; items 2, 3, 11, 23 | Medium |
| [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md) | Coupled legacy baseline kept lab-only | Accepted; items 6, 13, 23 OPEN | The if/else gateway `LegacyPaymentProcessor` implements the same `PaymentFacade`, runs only with `payplay.lab.enabled=true`, and exists to be compared and to show what a change costs. | LegacyPaymentProcessorTest, LegacyParityTest, LegacyEngineTest; S05-06; items 6, 13, 23 | High |
| [ADR-016](ADR-016-loopback-secrets-and-lab-endpoints.md) | Loopback, per-start secrets and lab endpoints | Accepted; items 10, 12, 14, 15 OPEN | Everything binds `127.0.0.1`, the webhook secret and admin token are random per start and travel only by environment, file mode 600 or curl stdin, and `/lab/**` is 404 unless lab mode is on. | StartupChecksTest, LabDisabledTest, AdminApiTest, InputHardeningTest; S05-12; items 10, 12, 14, 15 | High |

The "Main evidence" and item cells of ADR-009 to ADR-016 summarise the design contract; each record's own Evidence section is authoritative. Status vocabulary: ACCEPTED (decided for Week 05), PROPOSED, SUPERSEDED BY ADR-nnn, DEPRECATED. All sixteen records are ACCEPTED at generation time, with the evidence status "generated / not executed". "FIXED" in an evidence cell means fixed in the files by the static review round (17 section 8 item 27), not compiled and not run.

## 2. How to read these records

1. Start with ADR-001 and ADR-002: the platform and the unit of money explain every later record.
2. Read ADR-003 to ADR-009 in order: they are the design patterns, each with the real class names, the honest alternatives and where the pattern is over-engineering (item 13). Strategy (003), Factory (004), Adapter and Template Method (005), Decorator (006), State (007), Observer (008), Builder (009).
3. Read ADR-010 next: the rule that keeps the patterns honest (Dependency Inversion, enforced by `ArchitectureRulesTest`).
4. Read ADR-011 to ADR-014 as one story, the money-safety chain: a duplicate request charges once (011), a timeout is an explicit unknown (012), a failover never risks a second charge (013), a signed asynchronous confirmation ends the story (014).
5. Read ADR-015 and ADR-016 last: the deliberately bad baseline and the security posture of the lab.
6. For each record, the sections run in the same order (section 3). The Status section tells you what is decided and what is only generated; the Evidence section names the tests and scenarios, with "PREDICTED" wherever nothing ran.

Pattern to record, for readers who start from a pattern name:

| Pattern or principle | Records |
|---|---|
| Strategy | ADR-003 (methods, routing, fees) |
| Factory | ADR-004 (also `PaymentStates` in ADR-007) |
| Adapter, Template Method | ADR-005 |
| Decorator | ADR-006 |
| State | ADR-007 |
| Observer | ADR-008 |
| Builder | ADR-009 |
| Dependency Inversion, Interface Segregation, Liskov | ADR-010, ADR-005 |
| Open/Closed | ADR-003, ADR-004, ADR-008 |
| GRASP (Controller, Creator, Information Expert, Low Coupling, Polymorphism, Protected Variations, Pure Fabrication, Indirection) | each record has a SOLID and GRASP table in its Decision section where it applies |
| The coupled baseline and the cost of change | ADR-015 |

## 3. Template used by every record

Every record has the same sections, in this order:

1. Title.
2. Status: decision status, evidence status (GENERATED / NOT EXECUTED), date, related records.
3. Context: business context, functional requirements, non-functional requirements, constraints.
4. Options considered: a table with at least two viable options, honest trade-offs and the selection criteria.
5. Decision, including the real class names that implement it.
6. Rejected alternatives and reasons (and the condition under which each would be right).
7. Consequences: positive and negative.
8. Risks and failure modes.
9. Operational burden.
10. Reversibility.
11. Evidence and verification: tests and scenarios of this repository that exercise the decision (class and method names), pending checks with their IDs, and what is UNVERIFIED or PREDICTED.
12. Migration trigger: what would change the decision.
13. Links: foundation files (`../../../00-foundation/...`), sibling documents (`../NN-NAME.md`) and known limitations ("17 section 8 item N").

## 4. Decision map

An arrow means "constrains or is relied on by". Dashed arrows mean "is exercised by". All nodes are decisions about a simulated, local laboratory; no node is a real payment network.

```mermaid
flowchart LR
    A1["ADR-001 Java 21, Boot 4, MVC, one module, in memory"] --> A2["ADR-002 Money as long minor units"]
    A1 --> A6["ADR-006 Decorators: timeout guard, metrics"]
    A1 --> A8["ADR-008 Observer event bus"]
    A1 --> A16["ADR-016 Loopback, secrets, lab endpoints"]
    A2 --> A3["ADR-003 Strategy: methods, routing, fees"]
    A3 --> A4["ADR-004 Factory and registry"]
    A4 --> A5["ADR-005 Adapter and Template Method (simulated vendors)"]
    A5 --> A6
    A9["ADR-009 Builder"] --> A5
    A10["ADR-010 Ports and architecture test"] --> A3
    A10 --> A5
    A10 --> A8
    A7["ADR-007 State pattern"] --> A8
    A7 --> A12["ADR-012 UNKNOWN and reconciliation"]
    A6 --> A12
    A5 --> A11["ADR-011 Idempotency and order guard"]
    A11 --> A12
    A12 --> A13["ADR-013 Failover only on NOT_PROCESSED"]
    A3 --> A13
    A7 --> A14["ADR-014 Signed webhooks, bounded wait"]
    A16 --> A14
    A11 --> A14
    A10 --> A15["ADR-015 Coupled legacy baseline (lab only)"]
    A16 --> A15
    A3 -.-> T1["MethodHandlersTest, RoutingStrategiesTest, S05-02"]
    A4 -.-> T2["ProviderFactoryTest, ExtensibilityTest, S05-01"]
    A5 -.-> T3["ProviderContractTest, S05-04"]
    A6 -.-> T4["TimeoutGuardProviderTest, S05-05"]
    A7 -.-> T5["PaymentStateTableTest, S05-09"]
    A8 -.-> T6["PaymentEventBusTest, ListenersTest, S05-10"]
    A10 -.-> T7["ArchitectureRulesTest, S05-11"]
    A11 -.-> T8["IdempotencyRegistryTest, OrderGuardTest, S05-03"]
    A15 -.-> T9["LegacyPaymentProcessorTest, S05-06"]
    A16 -.-> T10["StartupChecksTest, InputHardeningTest, S05-12"]
```

## 5. How the records map to the scenarios and the other documents

| Topic | ADR | Scenario | Notes |
|---|---|---|---|
| Add a provider without changing the orchestration | ADR-004, ADR-005, ADR-010 | S05-01 | default 3 names, then 4 with zenpay; `core_provider_mentions` 0 and `core_vendor_imports` 0 |
| Strategy: handlers, routing, fees | ADR-003, ADR-002 | S05-02 | fees 1998, 0, 999 on O1; `LOWEST_FEE` picks zenpay only when enabled; a hint wins in every mode |
| Duplicate payment produces one charge | ADR-011, ADR-005 | S05-03 | 20 concurrent same-key requests, one charge; different keys, one payment SUCCEEDED |
| Provider failure: fail fast or fail over | ADR-013, ADR-005, ADR-006 | S05-04 | failover only when nothing was charged; `late` is UNKNOWN and never fails over |
| Provider timeout and reconciliation | ADR-012, ADR-006, ADR-011 | S05-05 | UNKNOWN with a vendor charge, reconcile resolves it; `ledgerMismatches` empty |
| Coupled baseline versus refactor | ADR-015, ADR-003, ADR-011 | S05-06 | same status classes on both engines; legacy charges twice; `changecost` columns REPORTED |
| Synchronous versus asynchronous confirmation | ADR-014, ADR-001, ADR-012 | S05-07 | `waitMs`, slow UPI about 1500 ms PREDICTED, `never001@payplay` needs reconcile |
| Invalid refunds | ADR-002, ADR-007 | S05-08 | 409, 400, 422, partial then full, replay, vendor total unchanged |
| State machine and webhook safety | ADR-007, ADR-014 | S05-09 | events seq 1, 2; duplicate, `illegal_transition`, `provider_mismatch`, bad signature |
| Observer | ADR-008 | S05-10 | audit trail, one receipt, faulty listener isolated |
| Every pattern has code and a test | ADR-010, ADR-003 to ADR-009 | S05-11 | `/lab/patterns` lists 11 groups, every class `exists` true; `ArchitectureRulesTest` |
| Input hardening and secrets | ADR-016, ADR-002 | S05-12 | twelve bad inputs with exact status and error; no secret in any body or log |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01 datastore, D-04 invariants under concurrent writers, D-06 messaging, D-07 threading model, D-13 in-process structure, D-14 deployment unit, D-15 state model, D-18 resilience controls), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law, used for the held-request-thread and abandoned-call arithmetic), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md).

Related Week 05 documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../12-SECURITY.md](../12-SECURITY.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).

## 6. How to add or change an ADR

1. Take the next free number (ADR-017, ...) and a file name `ADR-NNN-short-kebab-title.md` in this folder; one decision per record.
2. Copy the section list of section 3 and keep the order. Write the status line as `GENERATED / NOT EXECUTED` until a check has run; put the date and the related records in the Status section.
3. List at least two viable options with honest trade-offs, including the option you reject and the condition under which it would be right. State the selection criteria in order.
4. Cite evidence by class and method name and by scenario and check ID. If nothing exercises the decision yet, name the pending check or experiment instead of implying coverage. Never write that something passed, ran or was measured unless a result is recorded in [../17-VERIFICATION.md](../17-VERIFICATION.md).
5. Label every number PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Mark anything that depends on macOS, JDK output formats, Maven resolution or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour as "verify on the Mac".
6. Keep every link valid: foundation files as `../../../00-foundation/X.md`, sibling documents as `../NN-NAME.md`. Do not hard-code section numbers of other documents except "17 section 8 item N" and the check IDs.
7. Add a row to the index in section 1 and a node and arrows to the decision map in section 4.
8. Do not edit an accepted record to change its decision: add a new record that supersedes it and update the Status line of the old one (`SUPERSEDED BY ADR-nnn`). When a scenario, check or test is executed, add the result reference to the Evidence section and keep the original prediction visible beside it. If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
9. Security decisions: when the safest option and the convenient option differ, name both, label the safest, explain the trade-off and state which one the code implements (see ADR-016 and ADR-014). No secret, token or credential appears in an example: secrets are generated per start and passed only through environment variables, files with mode 600 or curl stdin.
