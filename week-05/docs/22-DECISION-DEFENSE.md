# 22 - Decision defense (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Nothing was compiled, tested, started or measured when this was written. All numbers are PREDICTED, ILLUSTRATIVE, ASSUMPTION, ESTIMATE or counted by reading; line counts come from reading the generated files and may be off by one for files without a trailing newline. Measurement tables are blank. No claim is made that a pattern, a library or an architecture is universally better; where a direction is stated it is PREDICTED, with its reasoning and the circumstances in which it would be wrong. Nothing here says that anything passed.

Purpose: a senior architect is paid to make decisions that survive hostile questions, and to say plainly where a decision is weak. This document prepares the defence of each Week 05 decision and of the known defects: the stakeholder question, the 30-second answer, the quantified trade-off, the competing proposal and why it lost for now, the cost in code and complexity, the evidence status, and the measurable condition that would reverse it. The decisions themselves are recorded in [adr/README.md](adr/README.md) and ADR-001 to ADR-016; this file is the rehearsal room, not the record. Counts used throughout: 27 known items in 17 section 8, of which 1 is FIXED (item 27, a bundle of static review fixes) and 26 are OPEN (items 1 to 26).

Related: [13-QUESTIONS.md](13-QUESTIONS.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (how to run a defence), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in the checks section, known defects in the section that lists items 1 to 27), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-04 protecting an invariant, D-06 messaging, D-09 cache, D-13 in-process structure, D-18 resilience controls, D-24 migration style), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

## 1. Decision register

| ADR | Decision | Status of evidence | Cheapest alternative that lost | Reversal cost (ESTIMATE) |
|---|---|---|---|---|
| [001](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md) | Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED), Spring MVC, one Maven module, state in memory | Builds UNVERIFIED (C-01, C-02, C-03); 17 section 8 items 1 and 26 | Boot 3.5.x; a database from the start | Medium: one parent line plus Jackson 3 names; high for durability semantics |
| [002](adr/ADR-002-money-as-long-minor-units-inr-only.md) | Money as `long` minor units, INR only, amounts 1..10000000 | `DomainBasicsTest`, `PaymentRequestTest`, fee tests; none executed | `BigDecimal` with a currency object | Medium: every signature and the JSON contract |
| [003](adr/ADR-003-strategy-for-methods-routing-and-fees.md) | Strategy for payment methods, routing and fees | `MethodHandlersTest`, `RoutingStrategiesTest`, `FeePolicyTest`, S05-02 NOT EXECUTED; item 13 | an `if/else` per method | Low: inline the strategies |
| [004](adr/ADR-004-factory-and-registry-for-provider-creation.md) | `ProviderFactory` over `ProviderBlueprint` components and a `ProviderRegistry`; enabled by property | `ProviderFactoryTest`, `ProviderRegistryTest`, `ExtensibilityTest`, S05-01 NOT EXECUTED | a `Map` built in a configuration class | Low |
| [005](adr/ADR-005-adapter-per-vendor-with-template-method.md) | One adapter per vendor over deliberately different vendor APIs; a `final` Template Method skeleton | `ProviderContractTest` times four subclasses (14 tests each, 115 declared provider tests execute as 157); item 21 | no base class, each adapter free-standing | Low to medium |
| [006](adr/ADR-006-decorators-for-timeout-and-metrics.md) | `Metered(TimeoutGuard(adapter))` Decorators; timeout means UNKNOWN | `TimeoutGuardProviderTest`, `MeteredProviderTest`, `ProviderMetricsTest`; C-05; item 8 | a timeout inside each adapter | Low |
| [007](adr/ADR-007-state-pattern-for-payment-lifecycle.md) | State pattern: eight states, ten triggers, 19 accepted cells of 80 | `PaymentStateTableTest` (exhaustive), `PaymentTest`; none executed | an enum plus a transition map | Low |
| [008](adr/ADR-008-observer-event-bus-with-failure-isolation.md) | A synchronous in-process event bus; listener exceptions isolated, counted | `PaymentEventBusTest`, `ListenersTest`, S05-10 NOT EXECUTED; item 11 | direct calls from the orchestration; Spring events; a broker | Low |
| [009](adr/ADR-009-builder-for-immutable-requests.md) | Builders with a validating `build()` for `PaymentRequest` and `ProviderCharge` | `PaymentRequestTest`, `ProviderChargeTest` | plain records with constructor checks | Very low |
| [010](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md) | Three small ports plus `PaymentFacade`; dependency rules enforced by a plain-JUnit text scan | `ArchitectureRulesTest` (7 tests), S05-11 NOT EXECUTED | ArchUnit (not installed: the no-extra-library rule) or convention only | Low |
| [011](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md) | Idempotency key claimed atomically plus a per-order guard plus the payment id as merchant reference | `IdempotencyTest` (8), `IdempotencyRegistryTest` (13), `OrderGuardTest` (6), S05-03 NOT EXECUTED; items 1, 7 | a database unique key from day one | Medium: the semantics (waiting duplicates) |
| [012](adr/ADR-012-unknown-state-and-reconciliation.md) | A timeout is UNKNOWN, not FAILED; reconciliation asks the provider by merchant reference | `ReconciliationTest` (11), `AdminApiTest`, S05-05 NOT EXECUTED; items 4, 9, 16, 17 | timeout equals FAILED with customer retry | Low in code, high in business meaning |
| [013](adr/ADR-013-failover-only-on-not-processed.md) | Failover only for NOT_PROCESSED, never after UNKNOWN or a decline; no retry, no breaker | `FailoverTest` (7), S05-04 NOT EXECUTED | retry with backoff plus a breaker | Low in code, high in risk |
| [014](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md) | HMAC-signed, deduplicated webhooks; `waitMs` (0..5000) turns an asynchronous confirmation into a bounded synchronous answer | `WebhookTest` (12), `WebhookSignerTest` (6), `AsyncConfirmationTest` (6), S05-07, S05-09 NOT EXECUTED; item 3 | polling only | Medium: provider integrations |
| [015](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md) | The coupled legacy engine is kept, lab only, as the measured anti-example | `LegacyPaymentProcessorTest` (24), `LegacyEngineTest` (4), `LegacyParityTest` (2), S05-06 NOT EXECUTED; item 6, 23 | delete it and describe it in prose | Very low |
| [016](adr/ADR-016-loopback-secrets-and-lab-endpoints.md) | Loopback binding, per-start random secrets in `.run/` (mode 600) passed by environment, lab endpoints that answer 404 unless the lab flag is on | `StartupChecksTest` (9), `LabDisabledTest` (3), `AdminApiTest`, S05-12 NOT EXECUTED; items 10, 12, 14 | a token on lab endpoints, a secret store | Medium |

## 2. Shared numbers used in the defences

All values derive from reading the code or from stated ASSUMPTIONS. They are not measurements; a measured value must replace each before a decision uses it. Other documents of this week may quote the same numbers; if a value there differs, the derivation here is the reference for this file.

| ID | Quantity | Derivation | Label |
|---|---|---|---|
| N1 | Fixture | orders O1 99900, O2 250000, O3 4950 minor units of INR; no payments at start; ids `PAY-000001`, `RFD-000001`, `RCT-000001`; port 20501 | counted from the brief |
| N2 | Money arithmetic | INR 999.00 is 99900; CardCo 200 basis points: 99900 x 200 / 10000 = 1998; Walletly 100 basis points: 999; ZenPay flat 1000; UpiNet flat 0; integer division rounds down | counted by arithmetic |
| N3 | State table | 8 states times 10 triggers = 80 cells; 19 accepted (CREATED 2, PENDING 7, UNKNOWN 6, SUCCEEDED 2, PARTIALLY_REFUNDED 2, terminal states 0); 61 rejected with 409 `illegal_transition` | counted from brief section 3.2 |
| N4 | Timing constants | provider guard 800 ms; idempotency wait 3000 ms; `waitMs` 0..5000; `late` answers after 1500 ms; `timeout` sleeps 5000 ms; UPI confirms after 200 ms or 1500 ms; `slow` card 300 ms; `--timeout-ms 300` in S05-05 | read from the brief and the properties |
| N5 | Outcomes and failover | five outcomes; failover on exactly one of them (NOT_PROCESSED) | read from `PaymentService.charge` |
| N6 | Error codes | 37 stable codes in the brief list, plus `not_acceptable` and `request_error` from the framework mapper | counted |
| N7 | Declared tests (reviewers' recount, PREDICTED to pass, none executed) | 437 `@Test` methods: domain, state, idempotency, observer 85; core 99; port and provider 115 (executing as 157, skipped 2); legacy and lab 54; api, config, architecture 84 | counted by reviewers; recount in [10-TESTING.md](10-TESTING.md) |
| N8 | Scenario assertions | 190 over 12 scenarios (11, 18, 15, 15, 20, 11, 16, 15, 18, 15, 17, 19) | read from the scenario headers |
| N9 | Size of key classes (lines, counted) | `PaymentService` 435, `LegacyPaymentProcessor` 414, `IdempotencyRegistry` 157, `Reconciler` 143, `WebhookProcessor` 133, `AbstractProviderAdapter` 132, `TimeoutGuardProvider` 101, `PaymentStore` 97, `ProviderFactory` 90, `Transitions` 72, `PaymentEventBus` 68, `ZenPayAdapter` 85, `ZenPayBlueprint` 34 | counted by reading |
| N10 | Change cost of a provider | core: `core_provider_mentions` 0 and `core_vendor_imports` 0 (a case-insensitive search of the core package finds no provider name); legacy: 27 lines contain a provider name; adding ZenPay touched an adapter (85 lines), a blueprint (34 lines) and the vendor simulator, and no line of `core` | counted by reading |
| N11 | Retry amplification | three layers each retrying three times turn one failing call into 27 attempts | ILLUSTRATIVE |
| N12 | Capacity examples | at the illustrative peak of 15.6 payment requests per second, about 10.7 request threads are busy; UPI with `waitMs=5000` at 47 per second and a 5 s confirmation would need 235 threads; heap fills in about 2.3 hours at the peak with 2.3 KB per payment | ILLUSTRATIVE, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| N13 | Limits | body 4096 bytes; idempotency key 8..64 characters; refund reason 1..100 characters; amounts 1..10000000 | read from the brief |
| N14 | Retention of unbounded state | per payment about 2 to 2.5 KB (ASSUMPTION); idempotency entries and event ids never expire until restart | ASSUMPTION, items 3 and 7 |

Example consequence of N3 and N5: the rule "UNKNOWN never fails over" is one `if` in one method and one test (`anUnknownOutcomeNeverFailsOver`), but it is the line that prevents a double charge; every proposal below is judged against whether it keeps that line true.

---

## 3. Competing proposals

The proposals a sceptical reviewer will bring. Each entry has the same shape: the stakeholder question, the 30-second answer, the quantified trade-off, the cost and complexity, the evidence status and the measurable reversal condition. Where an alternative is the better choice for a different context, the entry says so; a defence that cannot concede anything is not credible.

### 3.1 Use a real database from the first commit

Stakeholder question: "Payments in a `ConcurrentHashMap` is a joke. Use PostgreSQL and be done."

30-second answer: for a product, yes, and [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) shows the schema, the partial unique index and the write-ahead-of-intent sequence. For this week the question is how a payment engine behaves around a provider call, and a database would add a second set of failure modes (pool exhaustion, transaction scope around a remote call, migrations) to every scenario before the first one is understood. The domain talks to `PaymentStore` and `IdempotencyRegistry` as plain classes; the contract the database must honour is written down, not hidden.
Quantified trade-off (N3, N14): the in-memory store makes the state machine, the order guard and the idempotency protocol testable with no infrastructure at all (the 437 declared tests need no container); the cost is that a restart loses everything and two instances cannot share a key (items 1 and 7). Fill time of the heap is ILLUSTRATIVE in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md): about 2.3 hours at the illustrative peak, which is why the store is a lab choice and not a service choice.
Cost and complexity: none now; later a repository port, a transaction boundary that must not span the provider call, an outbox for events and a reconciliation job.
Evidence status: design, plus [ADR-001](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md); the migration is described, not built.
Reversal condition: any requirement that a restart must not lose a payment, or a second instance. That is a product requirement, not a measurement. Action: introduce the repository port first, then the store.

### 3.2 Retry with backoff plus a circuit breaker

Stakeholder question: "Resilience4j is the standard. Why does a payment call not retry and why is there no breaker?"

30-second answer: because a charge is not safe to repeat blindly. After a timeout the provider may or may not have charged; a retry is correct only if the provider dedupes (CardCo, ZenPay and UpiNet do by merchant reference; Walletly does not). The deliberate rule is narrow: fail over only when the provider says it did not process (NOT_PROCESSED); after UNKNOWN stop and reconcile; after a decline never try again. A breaker would help the declared failure (a vendor DOWN) but it opens on error rates and so also on declines and timeouts that mean something else.
Quantified trade-off (N5, N11): three layers each retrying three times turn one failing call into 27 attempts (ILLUSTRATIVE); with one non-idempotent vendor in the path, the first retry after a timeout can charge twice, which is exactly the legacy engine behaviour in S05-06 (two vendor charges, two merchant references). A breaker cuts load on a down vendor; PREDICTED benefit is highest when the vendor is DOWN for minutes, lowest when it is slow for seconds.
Cost and complexity: the rule is one condition in `PaymentService.charge` and one test; a library adds configuration per vendor, state that is per instance, and a decision for each outcome about whether it counts as a failure.
Evidence status: `FailoverTest` (7), S05-04 NOT EXECUTED; comparison CMP-06 in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) has the PREDICTED verdict.
Reversal condition: a measured outage pattern in which many requests wait the 800 ms guard on a known-down vendor, or an idempotent-only vendor set. Action: a breaker around `callVendor` that only converts to NOT_PROCESSED (never to UNKNOWN), and a bounded retry for idempotent vendors inside the same budget.

### 3.3 `if/else` per method, or a rules engine, instead of Strategy

Stakeholder question: "There are two payment methods and four providers. A `switch` is five lines. Why three strategy hierarchies?"

30-second answer: a `switch` is the right answer today and the legacy engine is the evidence of what it becomes: 414 lines with 27 lines containing a provider name, every new rule touching the same method. Strategies make the change cost visible: adding ZenPay touched an adapter, a blueprint and the simulator and no line of `core`. A rules engine is the opposite risk: rules in data are flexible and hard to test, and routing in a payment path needs to be explainable to finance.
Quantified trade-off (N9, N10): `PaymentService` is 435 lines with no provider name; `LegacyPaymentProcessor` is 414 lines with the names inline. Change cost for a provider: 0 lines in core against editing the legacy method. The price is indirection: a reader must open `MethodHandlers`, `RoutingStrategies` and `FeePolicies` to follow one charge (item 13 admits this).
Cost and complexity: three small interfaces, their implementations and an arrangement of beans; roughly twenty classes against two.
Evidence status: `MethodHandlersTest`, `RoutingStrategiesTest`, `FeePolicyTest`, S05-02 (change cost) NOT EXECUTED; CMP-02 in 18.
Reversal condition: if no new method, provider or fee rule has been added in a year, inline the strategies; if non-engineers must change routing weekly, move routing (only) to configuration with a test per rule. Action: collapse behind `PaymentFacade`; callers do not change.

### 3.4 Spring `ApplicationEventPublisher` or a message broker instead of an own event bus

Stakeholder question: "Spring already has events. Kafka exists. Why a bus of your own?"

30-second answer: the bus is 68 lines whose only added behaviour is what the lesson needs: a listener that throws must not fail the payment, and the failure must be counted and visible. `ApplicationEventPublisher` can do that with an error handler but ties the domain to Spring types; a broker gives durability and decoupling that an in-process lab cannot show and that need an outbox to be correct.
Quantified trade-off (N9, N12): the bus is synchronous, so a slow listener slows the request (item 11): the cost of one listener is added to every payment, and at the illustrative peak each additional 100 ms of listener time holds about 1.6 more request threads busy (15.6 per second x 0.1 s, ILLUSTRATIVE). A broker removes that coupling and adds a delivery guarantee question that the current design has no answer for.
Cost and complexity: 68 lines and two small listeners (`AuditTrailListener`, `ReceiptListener`); the second is idempotent (`putIfAbsent`) because delivery may repeat.
Evidence status: `PaymentEventBusTest`, `ListenersTest`, S05-10 (the failure side only; the slow side is NOT REPRODUCED, see incident INC-05 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)); CMP-03 in 18.
Reversal condition: a listener with I/O (email, ledger, search index), or a second consumer that must survive a restart. Action: keep the in-process bus for cheap listeners and publish the durable ones through an outbox.

### 3.5 A database unique key or Redis for idempotency

Stakeholder question: "Idempotency is a unique index plus a stored response. Why write a registry?"

30-second answer: in production, that is the answer and it is the reversal plan. The registry exists to make the protocol visible and testable: claim atomically, wait for a concurrent duplicate, store only the successful outcome, never store errors, bind the key to a fingerprint. Those rules would be the same on a table or on Redis; what changes is that the claim becomes an insert and the wait becomes polling or a lock.
Quantified trade-off (N3, N13, N14): 157 lines in `IdempotencyRegistry`; keys 8..64 characters; fingerprint is the SHA-256 of six fields; the duplicate waits up to 3000 ms. Cost of the in-memory version: keys never expire and a second instance has a separate registry (item 7, item 1). Cost of Redis: a network hop on every payment, a failure mode (Redis down: fail closed or open) and an expiry that must outlive the longest client retry window.
Cost and complexity: the interface is `claim`, `complete`, `abandon`; a durable implementation must keep the same three verbs.
Evidence status: `IdempotencyRegistryTest` (13), `IdempotencyTest` (8), S05-03 NOT EXECUTED; CMP-04 in 18.
Reversal condition: more than one instance, or a retention requirement. Action: implement the registry over a table with a unique key and a status column, keep the order guard as a partial unique index.

### 3.6 Treat a timeout as FAILED

Stakeholder question: "A timeout is a failure. Show the customer an error and let them retry; it is simpler."

30-second answer: it is simpler and it is wrong for money: a timeout means the answer is unknown, and "failed" invites the retry that charges again. The legacy engine does exactly this and S05-06 shows the consequence. UNKNOWN is a state the customer sees as "we are checking" and operators resolve by asking the provider by merchant reference.
Quantified trade-off (N3, N4): the cost of UNKNOWN is a state with six accepted triggers, a reconciliation path, and a payment that blocks its order (409 `payment_in_progress`) until it is resolved. The cost of FAILED is a possible double charge per timeout; PREDICTED frequency is the timeout rate times the share of timeouts that were really charged times the retry rate, none of which is measured here.
Cost and complexity: the Reconciler (143 lines), an admin endpoint and a runbook.
Evidence status: `ReconciliationTest` (11), `LegacyPaymentProcessorTest` (the timeout-is-failed test), S05-05 and S05-06 NOT EXECUTED.
Reversal condition: a provider that offers a synchronous guaranteed answer within the guard, or a settlement process that makes duplicates reversible within minutes. Action: classify timeouts per provider.

### 3.7 Polling instead of signed webhooks

Stakeholder question: "Webhooks need a secret, a signature and a dedupe store. Poll the status and be done."

30-second answer: polling is simpler to secure (you call out) and is what the legacy engine does for UPI, holding a thread for up to 2500 ms in 50 ms steps; webhooks give the answer when it exists and cost no thread while waiting. The design keeps both ideas: the webhook decides the payment, `waitMs` (0..5000) gives a caller a bounded synchronous answer, and reconciliation polls the provider when a webhook never arrives (the `never` case).
Quantified trade-off (N4, N12): polling at 50 ms for a 1500 ms confirmation is about 30 provider calls per payment (ILLUSTRATIVE); a webhook is one inbound call plus an HMAC check. With `waitMs=5000` a thread is held for the confirmation time either way (235 threads in the extreme example of 19), so the bound on `waitMs` is a capacity control as much as a user feature.
Cost and complexity: a signer, a processor (133 lines), a store of event ids that never expires (item 3) and one shared secret (item 3).
Evidence status: `WebhookTest` (12), `WebhookSignerTest` (6), `AsyncConfirmationTest` (6), S05-07, S05-09 NOT EXECUTED; CMP-05 in 18.
Reversal condition: a provider with no webhooks, or a security review that rejects inbound calls. Action: polling worker with a schedule (see the scheduled reconciliation in 21), same state transitions.

### 3.8 `BigDecimal` and multiple currencies

Stakeholder question: "Money is `BigDecimal`. `long` cannot represent half a paisa or another currency."

30-second answer: `long` minor units cannot drift, are cheap to compare and serialise, and match how the providers are modelled (integer amounts). The limit is one currency (item 5): a second currency needs a currency in the type and a rule per currency exponent, which is a domain change, not a formatting change.
Quantified trade-off (N2): 99900 x 200 / 10000 = 1998, exact; a fee that is not a whole number of minor units rounds down and the rounding is a stated rule tested in `FeePolicyTest`, not an accident. Cost of `BigDecimal`: scale and rounding mode to agree on in every signature; PREDICTED to be the larger source of defects, UNVERIFIED.
Cost and complexity: none now; later a `Money` type replacing the primitive in about every signature.
Evidence status: `DomainBasicsTest`, `PaymentRequestTest`, `FeePolicyTest` NOT EXECUTED.
Reversal condition: a second currency or a provider that quotes fractional minor units. Action: a `Money` record with currency, introduced at the facade first.

### 3.9 Delete the legacy engine

Stakeholder question: "Why keep 414 lines of bad code in the repository?"

30-second answer: because the lesson is a measured comparison and the comparison needs the code to run: duplicates, a timeout, a provider-change cost. It is lab only: [ADR-015](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md) says it cannot be selected unless the lab flag is on, and its defects are deliberately not fixed (item 6).
Quantified trade-off (N9, N10): 414 lines and 54 declared tests (legacy and lab together); a parity test (2) keeps the legacy happy path honest so the comparison is fair. The risk is a reader copying it; that is a documentation risk, handled by headers and by 15-LEADERSHIP.
Cost and complexity: an engine switch (`SwitchableRouting` and the facade) that must stay lab only.
Evidence status: `LegacyPaymentProcessorTest` (24), `LegacyEngineTest` (4), `LegacyParityTest` (2), S05-06 NOT EXECUTED.
Reversal condition: the lab has taught its lesson to its audience for two review cycles, or a security scan flags the baseline. Action: delete the class and its tests, keep the description in the incident write-up.

### 3.10 "Too many patterns": collapse to a plain service

Stakeholder question: "Builder, Template Method, a Factory, a State class, Decorators. This is a gateway, not a pattern zoo."

30-second answer: partly right, and item 13 says so in the repository. In a small real gateway several of these would be over-engineering. Each pattern here is tied to one scenario or one change cost, and the ADRs say where it earns its place and where it does not. The test of a pattern is a change it makes cheaper or a failure it makes visible.
Quantified trade-off (N3, N9, N10): State: 19 accepted of 80 cells, exhaustively tested; Decorators: the guard and the metrics around every provider call, tested apart from the vendor; Builder: a validating `build()`. Cheapest to remove first: Builder and the Factory (see section 9 for the cost ordering). Most expensive to remove: State and the idempotency protocol, which hold the invariants.
Cost and complexity: more files, more names to learn; offset by the architecture test, which keeps the dependencies one way.
Evidence status: ADR-003 to ADR-010; `ArchitectureRulesTest` (7), S05-11 NOT EXECUTED.
Reversal condition: a team of two maintaining one provider. Action: remove Builder, the separate Factory and the Template Method base class first; keep State, idempotency and the ports.

### 3.11 Sandbox accounts or contract tests instead of in-process simulators

Stakeholder question: "Vendors are fake objects with invented behaviours. Test against the real sandboxes."

30-second answer: real sandboxes cannot be made to time out after charging, to lose a callback, or to answer UNKNOWN on demand, and they are slow, rate-limited and need credentials. The simulators exist so that every failure in the scenarios is reproducible in milliseconds. The cost is that the vendor APIs are invented (item 2) and a green simulator proves nothing about a real vendor; the answer is a contract test per vendor, run against the sandbox, that pins the same translations.
Quantified trade-off (N4, N8): 12 scenarios with 190 assertions run against the simulators in a predicted few minutes; the same coverage against sandboxes is not possible for the `late` and `never` cases at all (PREDICTED).
Cost and complexity: the `ProviderContractTest` base (14 tests) run against four adapters would run against sandbox endpoints in a separate profile.
Evidence status: design; CMP-01 in 18.
Reversal condition: the first real provider integration. Action: keep simulators for failure injection, add sandbox contract tests for translation.

---

## 4. ADR-by-ADR defence

For each ADR: the decision in one line, the objections a reviewer will raise with the answers, the honest weakness, and the item numbers of 17 section 8 that apply. The records are in [adr/README.md](adr/README.md). "Answer" is what you say; "Evidence" is what supports it and whether it was executed (nothing was).

### 4.1 ADR-001: Java 21, Spring Boot 4.0.0, MVC, one module, in-memory state

Record: [ADR-001](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md).

- Objection: "Boot 4.0.0 is brand new. Why not 3.5.x?" Answer: the series standard is Boot 4 and the pin is a decision with a stated fallback: if 4.0.0 does not resolve, pin 4.0.3 (check C-01, item 26). Both are UNVERIFIED here; the risk is a rename in Jackson 3 or the test starters, a one-day cost (ESTIMATE).
- Objection: "Why MVC and not WebFlux, since providers are slow?" Answer: the provider call is a blocking wait of at most 800 ms inside a guard with its own executor; the domain is a state machine with locks, not a streaming pipeline. Week 04 already compares the runtimes; here the lesson is the patterns, and a reactive stack would hide the lock and the guard behind operators.
- Objection: "A single module means no enforced boundaries." Answer: the boundaries are enforced by `ArchitectureRulesTest` (a plain text scan, 7 tests) instead of by Maven modules; it is cheaper to run and to read, and weaker: it does not see reflection or a wrong import in a string (honest gap, section 8).
- Objection: "In-memory state in a payment service?" Answer: see 3.1; it is the lab choice, stated in the ADR and in items 1 and 7, with the durable design in 21.
- Weakness: nothing was compiled. Items 1, 7, 26. Reversal: section 7.

### 4.2 ADR-002: money as `long` minor units, INR only

Record: [ADR-002](adr/ADR-002-money-as-long-minor-units-inr-only.md).

- Objection: "`long` loses the currency." Answer: true; one currency is a scope cut (item 5), so the currency is a validated constant on the request (`INR`) and every amount is bounded 1..10000000. The cure for a second currency is a type, not a convention; section 3.8 gives the trigger.
- Objection: "Basis points with integer division lose money." Answer: they lose less than one minor unit per payment and the direction is a stated rule: 99900 x 200 / 10000 = 1998; a fee of 100 basis points on 4950 is 49 (4950 x 100 / 10000 = 49.5, rounded down, N2). A test pins it; finance can ask for a different rule, and then the rule changes in one policy.
- Objection: "JSON numbers above 2^53 break clients." Answer: the maximum amount is 10 million minor units, far below that; the bound exists partly for this reason.
- Weakness: a refund of a fee-bearing payment is computed on the amount captured, not on the fee; the fee is not refunded in this model (a simplification, ASSUMPTION; the brief does not model fee refunds).
- Evidence: `DomainBasicsTest`, `PaymentRequestTest`, `FeePolicyTest` NOT EXECUTED. Item 5.

### 4.3 ADR-003: Strategy for methods, routing and fees

Record: [ADR-003](adr/ADR-003-strategy-for-methods-routing-and-fees.md).

- Objection: "Three interfaces for two methods and four providers." Answer: see 3.3. Each interface has more than one implementation today (two handlers, several routing strategies, three fee policies), so none is a single-implementation abstraction.
- Objection: "Routing by a `SwitchableRouting` is a hidden global." Answer: it is the lab seam for the engine switch and for the routing change in S05-02; in a real build it would be a property. It is a Decorator over the routing strategies and is covered by tests.
- Objection: "Why is the fee a policy and not a field of the provider?" Answer: the fee is a commercial rule that finance changes, and the same provider can carry two rules over time; tying it to the provider class would put a business decision into an integration class.
- Weakness: indirection (item 13). Evidence: `MethodHandlersTest`, `RoutingStrategiesTest`, `FeePolicyTest`, S05-02 NOT EXECUTED.

### 4.4 ADR-004: Factory and registry for provider creation

Record: [ADR-004](adr/ADR-004-factory-and-registry-for-provider-creation.md).

- Objection: "Spring can wire beans; why a factory?" Answer: the factory decorates each adapter with the guard and the meter in one place (so no provider can be used unguarded) and builds only the providers that are enabled by property (ZenPay is off by default). A bean per vendor would repeat the decoration and make "enabled" a conditional on every bean.
- Objection: "A `ProviderBlueprint` is one more concept." Answer: a blueprint is the unit of change: adding a provider adds one blueprint and one adapter (ZenPay: 34 and 85 lines, N9) and nothing in the core (N10), which is the property S05-01 and `ExtensibilityTest` check.
- Weakness: the factory owns an executor that leaks if its constructor throws after the field initialiser (item 25), and the guard executor has no bulkhead (item 8). Both are small in a lab and real in a service.
- Evidence: `ProviderFactoryTest`, `ProviderRegistryTest`, `ExtensibilityTest`, S05-01 NOT EXECUTED.

### 4.5 ADR-005: one Adapter per vendor with a Template Method skeleton

Record: [ADR-005](adr/ADR-005-adapter-per-vendor-with-template-method.md).

- Objection: "The vendor APIs are invented, so the adapters prove nothing." Answer: they prove the shape of the problem, not any vendor: four deliberately different APIs (a CardCo request object, an asynchronous UpiNet gateway, a non-idempotent Walletly debit, a ZenPay order) are translated into one port with five outcomes. A real vendor needs a sandbox contract test (3.11). Item 2 is stated, not hidden.
- Objection: "Inheritance for reuse is a smell." Answer: the base class is a Template Method, not a convenience: `charge`, `refund` and `queryStatus` are `final` so that no adapter can skip the translation of exceptions into outcomes; six abstract hooks are what vary (`toVendorRequest`, `callVendor`, `translate`, `executeRefund`, `executeQuery`, `isConnectionFailure`). If the hooks multiply, switch to composition (reversal).
- Objection: "Walletly breaks the contract by not being idempotent." Answer: the difference is part of the contract: the contract test states `idempotentByMerchantRef()` per vendor, so the gateway cannot assume it. The gateway's own idempotency exists because of this vendor.
- Weakness: 2 of 14 inherited tests are skipped for UpiNet (item 21); the packages `provider` and `provider.vendor` form a cycle (item 25).
- Evidence: `ProviderContractTest` (14 tests times four subclasses), NOT EXECUTED.

### 4.6 ADR-006: Decorators for timeout and metrics

Record: [ADR-006](adr/ADR-006-decorators-for-timeout-and-metrics.md).

- Objection: "800 ms is arbitrary." Answer: yes, an ASSUMPTION in `application.properties`; the rule that matters is the nesting: the guard is inside the caller's budget, and the meter is outside the guard so that a timeout is counted. Change the number by measurement (CAPACITY: p99 of each provider plus a margin).
- Objection: "A timeout that returns UNKNOWN makes more work than FAILED." Answer: see 3.6; the guard returns UNKNOWN because the vendor call may have completed; interrupting the thread cancels the wait, not the vendor's side effect.
- Objection: "A virtual thread per call with no limit is a resource leak waiting to happen." Answer: correct, and recorded as item 8: a slow provider can accumulate abandoned vendor calls. The bulkhead (a semaphore per provider) is the fix and a work package in 15-LEADERSHIP; the lab keeps it out to show the failure.
- Weakness: the unbounded executor; `ProviderMetrics.reset()` can lose in-flight increments (item 25). Evidence: `TimeoutGuardProviderTest`, `MeteredProviderTest`, `ProviderMetricsTest` NOT EXECUTED; C-05.

### 4.7 ADR-007: State pattern for the payment lifecycle

Record: [ADR-007](adr/ADR-007-state-pattern-for-payment-lifecycle.md).

- Objection: "Eight states and ten triggers is an enum and a map." Answer: the table is 19 accepted cells of 80 (N3), and an exhaustive test walks every cell, so a new trigger or state fails a test until it is placed. The pattern earns its place in the 61 rejections: each is an explicit 409 `illegal_transition`, not an accident of an `if`.
- Objection: "Why is UNKNOWN a state, not a flag?" Answer: because six different triggers are legal from it (a webhook can decide it, reconciliation can resolve it, the provider can answer later) and none from FAILED; a flag would let a caller ask "refund?" in a state that must refuse.
- Objection: "Why is DECLINED not blocking the order?" Answer: a decline is a definite answer from the issuer, the customer may try another instrument; FAILED likewise (not processed). Blocking is for states in which money may have moved or may still move.
- Weakness: the transitions are tested for existence, not for concurrency; concurrency is the order guard and the per-payment lock (item 18). Evidence: `PaymentStateTableTest`, `PaymentTest` NOT EXECUTED.

### 4.8 ADR-008: a synchronous Observer with failure isolation

Record: [ADR-008](adr/ADR-008-observer-event-bus-with-failure-isolation.md).

- Objection: "Synchronous listeners slow the payment." Answer: yes (item 11), and the isolation covers only exceptions. For the two listeners here (an in-memory audit trail and a receipt registry) the cost is microseconds; the bus is the seam for a future asynchronous or outbox-backed listener, and the incident write-up INC-05 says what to watch.
- Objection: "Events published before the idempotency record is completed." Answer: correct as an observation (not in the brief's list): listeners run before `idempotency.complete`, so a slow listener also delays the point at which a waiting duplicate is released. In the current listeners this is invisible; with I/O listeners it would couple the idempotency wait (3000 ms) to listener time. Move the publication after `complete` or make listeners asynchronous; see the extra defects list in section 8.
- Objection: "The audit trail grows without bound." Answer: yes, and under a callback storm each append copies the list (copy-on-write), so a duplicate-webhook storm is quadratic in the length of one payment's trail; bounded in practice by the small number of accepted transitions per payment, unbounded across payments (ASSUMPTION, extra defect in section 8).
- Weakness: no replay, no ordering guarantee across listeners other than registration order. Evidence: `PaymentEventBusTest`, `ListenersTest`, S05-10 NOT EXECUTED.

---

### 4.9 ADR-009: Builders for immutable requests

Record: [ADR-009](adr/ADR-009-builder-for-immutable-requests.md).

- Objection: "Records already give immutability. A Builder is ceremony." Answer: mostly agreed, which is why this is the cheapest decision to reverse (section 9) and why item 13 names it first among the patterns that would be over-engineering in a small gateway. The Builder is kept because `PaymentRequest` has several fields of which some are optional hints (the instrument and the provider hint), and because `build()` is the single place that validates (bounds, key shape, currency), so no invalid request object can exist beyond it.
- Objection: "Validation belongs in the controller." Answer: the controller shape-checks the body (item 24 describes the order of checks); the domain validation is what protects the legacy engine, the lab CLI and the tests, which do not go through the controller.
- Weakness: more code than a record with a compact constructor. Evidence: `PaymentRequestTest`, `ProviderChargeTest` NOT EXECUTED.

### 4.10 ADR-010: Dependency Inversion through ports, and an architecture test

Record: [ADR-010](adr/ADR-010-dependency-inversion-ports-and-architecture-test.md).

- Objection: "Why not ArchUnit?" Answer: no extra library was to be added and the rules here are import and package rules a text scan can state; seven plain JUnit tests read the source files. ArchUnit understands bytecode, so it is the better tool the day a dependency is allowed. The cost of the scan is false negatives on unusual imports.
- Objection: "A facade, three ports and a registry is more layers than the service needs." Answer: the facade is what makes the strangler migration possible (21): the controller and the lab CLI call `PaymentFacade` and never know which engine answers. The ports make the core testable without the providers.
- Objection: "The architecture test allows a cycle." Answer: it does (item 25: `provider` and `provider.vendor`), and the cycle is documented rather than hidden; removing it is a package move.
- Weakness: a text scan is only as good as its patterns. Evidence: `ArchitectureRulesTest` (7), S05-11 NOT EXECUTED.

### 4.11 ADR-011: idempotency key and an order-level duplicate guard

Record: [ADR-011](adr/ADR-011-idempotency-key-and-order-level-duplicate-guard.md).

- Objection: "Two mechanisms for one problem." Answer: they cover different duplicates. The key protects against a client retrying the same request (same key, same fingerprint: the same answer, one provider call). The order guard protects against a different request for an order that already has a live payment (409 `order_already_paid` or `payment_in_progress`). A retry with a new key after a timeout is the case only the guard can stop; S05-03 and S05-06 show the two sides.
- Objection: "You hold a lock across the check and the create." Answer: yes, a per-order `synchronized` block covers the guard and the creation of the payment, and no provider call happens inside it; the charge path holds no lock across a provider call (the refund path does, per payment, item 18). Two orders never block each other.
- Objection: "Why are errors not stored?" Answer: an error is not an outcome of the payment; storing it would make a transient 502 permanent for a key. The claim is abandoned so the client can retry with the same key.
- Objection: "A key fingerprint mismatch should replace, not reject." Answer: the same key with a different body is a client bug or an attack; rejecting (422 `idempotency_key_reused`) is the safe default.
- Weakness: no expiry and no size bound (item 7), one instance only (item 1), 3000 ms wait is an ASSUMPTION. Evidence: `IdempotencyTest` (8), `IdempotencyRegistryTest` (13), `OrderGuardTest` (6), S05-03 NOT EXECUTED.

### 4.12 ADR-012: UNKNOWN is a state, and reconciliation resolves it

Record: [ADR-012](adr/ADR-012-unknown-state-and-reconciliation.md).

- Objection: "Reconciliation is manual. An unresolved payment is money in limbo." Answer: yes (item 4): no schedule, no backoff, no alert. The design shows the mechanism; the scheduled version is specified in 21 (a bounded batch, a per-payment backoff, an alert on age). The manual endpoint is token protected (item 10).
- Objection: "A SUCCEEDED payment reported as a mismatch when the vendor is just slow." Answer: true (item 16): `ledgerMismatches` treats any answer other than APPROVED as a mismatch, including UNKNOWN. It is advisory output and no state changes from it. A real build would separate "vendor said no" from "vendor did not answer". Extra observation: it asks the provider about every payment in the ledger, so one run costs O(all payments) provider calls (section 8).
- Objection: "Why does a refund timeout not create an UNKNOWN refund?" Answer: it is a gap (item 9): a refund timeout answers 502 and the refund is not recorded; the vendor dedupes by refund reference so a retry is safe. A refund state with its own reconciliation is the durable-design answer.
- Weakness: `provider_closed` at shutdown would resolve a payment to FAILED (item 17). Evidence: `ReconciliationTest` (11), `AdminApiTest`, S05-05 NOT EXECUTED.

### 4.13 ADR-013: failover only on NOT_PROCESSED

Record: [ADR-013](adr/ADR-013-failover-only-on-not-processed.md).

- Objection: "A card payment declined at CardCo might succeed at another acquirer." Answer: possibly, but that is a routing business decision with a cost in customer experience and fraud signals, not a technical retry; the design refuses to make it implicitly.
- Objection: "UNKNOWN on a UPI payment could fail over; the customer is waiting." Answer: the customer may already be charged at the first provider; failing over could charge twice. The honest answer is "pending", then reconcile.
- Objection: "When the only provider is down, everyone waits 800 ms." Answer: yes, each request pays the guard time. A breaker would shorten it (3.2) and is the first resilience addition recommended in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), under graceful degradation.
- Weakness: the rule depends on each adapter classifying correctly; `isConnectionFailure` is the hook that decides NOT_PROCESSED versus UNKNOWN, and a wrong classification there is the whole risk. Evidence: `FailoverTest` (7), the contract tests, S05-04 NOT EXECUTED.

### 4.14 ADR-014: signed webhooks and a bounded wait

Record: [ADR-014](adr/ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md).

- Objection: "One shared secret for all providers, no timestamp." Answer: item 3, an accepted lab limit: HMAC-SHA256 over the raw body authenticates the sender; replay defence is the remembered event id only, so an old valid body re-sent after a restart is accepted. Per-provider secrets and a timestamp window are the first hardening step (21).
- Objection: "`waitMs` ties up a thread." Answer: it does, by design and bounded (0..5000); the capacity example in 19 shows the thread count it implies (235 in the extreme example, above the 200 default) and why the bound exists. The default is 0, so a caller must opt in.
- Objection: "Why return `ignored` and not an error for an unknown payment?" Answer: a webhook sender retries on an error; for an event we cannot apply, a retry cannot help, so the result is acknowledged and counted (`applied`, `duplicate`, `ignored`, as in the brief).
- Weakness: unbounded event-id store (item 3); a mis-signed webhook is rejected with a counted error and no detail, which is right for security and makes incident INC-06 slower to diagnose. Evidence: `WebhookTest` (12), `WebhookSignerTest` (6), `AsyncConfirmationTest` (6), S05-07, S05-09, S05-12 NOT EXECUTED.

### 4.15 ADR-015: the coupled legacy baseline, lab only

Record: [ADR-015](adr/ADR-015-coupled-legacy-baseline-kept-lab-only.md).

- Objection: "A strawman: you wrote bad code to make good code look good." Answer: partly fair, which is why `LegacyParityTest` (2) checks that the legacy engine behaves like the new one on the happy path and why its defects (no idempotency, timeout treated as FAILED, UPI polled at 50 ms up to 2500 ms, no events, over-refund) are those of real early implementations. The defects are the lesson (item 6); item 23 is a cosmetic leftover.
- Objection: "Selecting the engine at runtime is a risk." Answer: the switch is a lab endpoint that answers 404 unless the lab flag is on (ADR-016).
- Weakness: it must be maintained as the facade evolves. Evidence: `LegacyPaymentProcessorTest` (24), `LegacyEngineTest` (4), `LegacyParityTest` (2), S05-06 NOT EXECUTED.

### 4.16 ADR-016: loopback, secrets and lab endpoints

Record: [ADR-016](adr/ADR-016-loopback-secrets-and-lab-endpoints.md).

- Objection: "The lab endpoints have no token." Answer: item 12: loopback plus a flag that is off by default; DNS rebinding is not mitigated, and a page the user visits while lab mode is on could trigger a lab POST. The mitigation is operational (do not browse with lab mode on) and the fix is a token plus a Host allow-list.
- Objection: "Secrets are visible through `ps eww`." Answer: item 14: the webhook secret and admin token are in the JVM environment and in `.run/` files of mode 600, visible to the same OS user; acceptable on a personal machine only. A secret store or a file descriptor handover is the fix. The secrets are random per start and never in the repository.
- Objection: "One admin token with no rate limit." Answer: item 10: constant-time compare, no rotation, no per-operator identity; reconciliation is idempotent per payment, so the abuse case is load, not corruption.
- Weakness: Boot's own error body for container-level rejections (item 15). Evidence: `StartupChecksTest` (9), `LabDisabledTest` (3), `AdminApiTest`, S05-12 NOT EXECUTED.

---

## 5. Stakeholder question bank

Short answers to the questions people actually ask. Each points to where the full answer lives. Nothing was run, so every "what happens" is what the code and the tests declare, not an observation.

| # | Question | Short answer | Where |
|---|---|---|---|
| 1 | I paid and got a timeout. Did I get charged? | Unknown at that moment: the payment is UNKNOWN and is resolved by asking the provider by merchant reference; do not pay again | 3.6, ADR-012, INC-04 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |
| 2 | I clicked twice. Was I charged twice? | No: the same key returns the same answer; a different key for the same order returns 409 `payment_in_progress` or `order_already_paid` | ADR-011, S05-03 |
| 3 | Why does my retry with the same key and a different amount fail? | 422 `idempotency_key_reused`: a key names one request | ADR-011 |
| 4 | Why did my payment go to a different provider? | Routing chose it, or the first provider said NOT_PROCESSED and the rule failed over once | ADR-003, ADR-013, S05-04 |
| 5 | Why did it not go to another provider after the first one timed out? | Because the first may have charged; failing over could charge twice | 3.2, ADR-013 |
| 6 | Why does a UPI payment return before it is confirmed? | The provider confirms asynchronously; use `waitMs` (0..5000) to wait, or read the status later | ADR-014, S05-07 |
| 7 | The callback never came. Is the payment lost? | It stays PENDING or UNKNOWN until reconciliation asks the provider (the `never` case) | ADR-012, S05-05 |
| 8 | Why is a webhook rejected? | The signature did not match the raw body or the header was missing; no detail is returned on purpose | ADR-014, INC-06 |
| 9 | Can a webhook be replayed? | The same event id is a `duplicate`; an old body re-sent after a restart is accepted (items 1 and 3) | ADR-014 |
| 10 | Why is the refund slow? | Refunds are synchronous and one payment's refunds queue behind a lock (item 18) | ADR-012, item 18 |
| 11 | I refunded and got a 502. Was the money returned? | Possibly; the refund is not recorded locally, the vendor dedupes by refund reference, retry with the same reference (item 9) | ADR-012, INC-08 |
| 12 | Why 61 rejected transitions? | Of 80 cells only 19 are legal; the rest return 409 `illegal_transition` | ADR-007 |
| 13 | Why is the fee rounded down? | Integer arithmetic on minor units; the rule is tested | ADR-002 |
| 14 | Can we add a provider without touching the core? | The lab shows it: ZenPay touched an adapter, a blueprint and a simulator, no core line | ADR-004, S05-01, N10 |
| 15 | Why is the legacy engine still here? | As a measured anti-example, lab only | ADR-015, S05-06 |
| 16 | Is the lab safe to leave on? | No: lab endpoints have no token; loopback and a flag that is off by default are the only controls (item 12) | ADR-016 |
| 17 | Where are the secrets? | Random per start, in `.run/` (mode 600) and the environment; never in the repository (item 14) | ADR-016, [12-SECURITY.md](12-SECURITY.md) |
| 18 | What does a restart lose? | All payments, idempotency keys and event ids; payment ids restart at 1 | item 1, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| 19 | How do you know it works? | Statically reviewed; nothing was run; the checks C-01 to C-20 decide it | [17-VERIFICATION.md](17-VERIFICATION.md) |
| 20 | What is the first thing to look at when payments hang? | `GET /lab/stats` and `/lab/vendors` in lab mode, the reconcile report, then the guard timeouts | [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [08-RUNBOOK.md](08-RUNBOOK.md) |

## 6. Cost and complexity summary

Counts are lines read from the files (N9) where a number is given; where it is not, the cost is named without a number rather than guessed.

| Decision | New code | New concepts a newcomer must learn | Operational burden |
|---|---|---|---|
| In-memory state (ADR-001) | `PaymentStore` 97, `IdempotencyRegistry` 157 | State lost on restart, ids restart | Restart is a data-loss event |
| Money as long (ADR-002) | value types and fee policies | Minor units, rounding rule | One currency |
| Strategy (ADR-003) | `MethodHandlers`, routing strategies, fee policies | Which strategy answers which question | Wiring in `ServiceBeans` |
| Factory and registry (ADR-004) | `ProviderFactory` 90, blueprints (ZenPay 34) | Blueprint as the unit of change | Executor lifecycle (item 25) |
| Adapter and Template Method (ADR-005) | `AbstractProviderAdapter` 132, adapters (ZenPay 85) | Outcome translation, six hooks | Contract test per vendor |
| Decorators (ADR-006) | `TimeoutGuardProvider` 101, a metering decorator | Guard inside budget, meter outside | Unbounded executor (item 8) |
| State (ADR-007) | `Transitions` 72, state classes | Transition table, 61 rejections | None |
| Observer (ADR-008) | `PaymentEventBus` 68, two listeners | Isolation counts failures | Slow listener slows requests (item 11) |
| Builder (ADR-009) | two builders | Validate in `build()` | None |
| DIP and architecture test (ADR-010) | ports, facade, a 7-test scan | Dependencies point inward | Keep the scan patterns current |
| Idempotency and guard (ADR-011) | `IdempotencyRegistry` 157, the guard in `PaymentService` (435) | Claim, complete, abandon; fingerprint | Memory growth, one instance |
| UNKNOWN and reconciliation (ADR-012) | `Reconciler` 143, an admin endpoint | UNKNOWN is not FAILED | Manual run, token handling |
| Failover rule (ADR-013) | one condition and its test | Five outcomes, one failover | Classification in the adapters |
| Webhooks and `waitMs` (ADR-014) | `WebhookProcessor` 133, a signer | HMAC over the raw body, event id dedupe | Secret handling, unbounded id store |
| Legacy baseline (ADR-015) | `LegacyPaymentProcessor` 414 and tests | The defects as the lesson | Keep it lab only |
| Loopback, secrets, lab (ADR-016) | startup checks, lab controller | Random secrets per start | Lab off in every real run |
| Tests (all) | 437 declared `@Test` methods | Fake vendors, bounded waits | Build time (UNVERIFIED) |

## 7. Reversal conditions (measurable)

A decision is only defended if you can say what would end it. Thresholds are ILLUSTRATIVE; set the real value from measurements.

| ADR | Decision | Reverse when | Measure | Action |
|---|---|---|---|---|
| 001 | Boot 4.0.0, MVC, in-memory | C-01 fails, or a restart or a second instance must not lose data | First build; product requirement | Pin 4.0.3 or newest stable; introduce the repository port and a database |
| 002 | long minor units, INR | A second currency or fractional minor units | Product requirement | A `Money` type with currency |
| 003 | Strategy | No change to methods, providers or fees for a year, or routing owned by non-engineers | Change log | Inline, or move routing to tested configuration |
| 004 | Factory and registry | One provider and no plan for more | Provider count | Inline the construction |
| 005 | Adapter plus Template Method | The hooks multiply or subclasses override the skeleton | Hook count, overrides | Composition |
| 006 | Timeout and metrics Decorators | Abandoned vendor calls above an agreed number, or p99 near the guard | Thread count, guard timeout rate | A per-provider bulkhead; tune the guard |
| 007 | State pattern | A trigger or state added often | Change log | Keep; the table test is the safety net |
| 008 | Synchronous bus | Any listener does I/O, or listener time above an agreed share of request time | Listener duration | Asynchronous or outbox-backed listeners |
| 009 | Builder | Team of two, one provider | Review feedback | Records with compact constructors |
| 010 | Ports plus text scan | A dependency may be added | Build rules | ArchUnit |
| 011 | Registry plus order guard | More than one instance, or a retention requirement | Deployment plan | Table with a unique key, partial unique index |
| 012 | UNKNOWN plus manual reconcile | Any UNKNOWN older than an agreed age | Count and age from the reconcile report | Scheduled reconciliation with backoff and alert |
| 013 | Failover on NOT_PROCESSED only | Many requests wait the guard on a known-down vendor | Guard timeout rate per vendor | A breaker converting to NOT_PROCESSED only |
| 014 | Signed webhooks, bounded wait | Providers need per-provider secrets, or replays after restarts matter | Security review | Per-provider secrets, timestamp window, durable event ids |
| 015 | Legacy baseline | The lesson is taught, or a scan flags it | Review cycle | Delete the class and its tests |
| 016 | Loopback, lab flag | Any non-loopback exposure, or a browser used beside the lab | Deployment plan | Token and Host allow-list, a secret store |

---

## 8. Honest gaps: where the defence is thin

One row per known item of [17-VERIFICATION.md](17-VERIFICATION.md) (the list of `GENERATION_BRIEF.md` section 9; referred to elsewhere as 17 section 8 item N). "FIXED" means fixed in the files by a static review round and NOT compiled or run, so it stays unverified until the Mac checks pass. The list has 27 items: 1 FIXED (item 27) and 26 OPEN (items 1 to 26). Re-check 17 for items appended after this document was written.

| 17 s8 item | Where | Summary | Status | Defence, alternative and what would change it |
|---|---|---|---|---|
| 1 | whole project | State is in memory; a restart forgets payments, keys and event ids | OPEN | Defence: the week is about the call path (ADR-001). Alternative: a database (3.1). Changes when a restart or a second instance must keep data |
| 2 | providers | Vendors are in-process simulators with invented APIs | OPEN | Defence: failure injection that sandboxes cannot do (3.11). Alternative: sandbox contract tests. Changes with the first real integration |
| 3 | webhooks | One shared secret, no timestamp, replay defence is an unbounded event-id store | OPEN | Defence: HMAC over the raw body authenticates the sender (ADR-014). Alternative: per-provider secrets and a time window. Changes with any real provider |
| 4 | reconciliation | Manual only: no schedule, backoff or alert | OPEN | Defence: the mechanism is the lesson (ADR-012). Alternative: the scheduled job in 21. Changes when any UNKNOWN exceeds an agreed age |
| 5 | payment scope | One currency, one capture; no auth-then-capture, chargebacks, fraud checks or 3-D Secure | OPEN | Defence: scope cut (ADR-002). Alternative: model them. Changes with a product need |
| 6 | legacy engine | Defective on purpose | OPEN | Defence: the defects are the lesson (ADR-015). Alternative: delete it. Changes when the lesson is taught |
| 7 | idempotency | No expiry, no size bound | OPEN | Defence: lab lifetime is one run (ADR-011). Alternative: TTL and a bound, or a table. Changes with any long-running instance |
| 8 | timeouts | Guard executor is a virtual-thread-per-task executor with no bulkhead | OPEN | Defence: shows the failure (ADR-006). Alternative: a semaphore per provider. Changes when abandoned calls are measured |
| 9 | refunds | A refund timeout answers 502 and records nothing | OPEN | Defence: the vendor dedupes by refund reference, so retry is safe. Alternative: a refund state with reconciliation. Changes with the first real refund timeout |
| 10 | admin | One shared token, constant-time compare, no rotation, identity or rate limit | OPEN | Defence: loopback lab (ADR-016). Alternative: per-operator identity. Changes on any shared host |
| 11 | observer | Synchronous bus; only exceptions are isolated | OPEN | Defence: cheap listeners (ADR-008). Alternative: asynchronous listeners. Changes with a listener doing I/O |
| 12 | lab endpoints | No token; DNS rebinding not mitigated | OPEN | Defence: loopback plus a flag off by default (ADR-016). Alternative: token and Host allow-list. Changes if a browser is used beside the lab |
| 13 | pattern showcase | Pattern density is for teaching | OPEN | Defence: each pattern is tied to a scenario or change cost (3.10). Alternative: collapse. Changes with a small real gateway |
| 14 | secrets | Visible through `ps eww` and files mode 600 | OPEN | Defence: documented local residual risk. Alternative: secret store. Changes on shared machines |
| 15 | web layer | Container-level rejections use Boot's body; extra codes `not_acceptable`, `request_error` | OPEN | Defence: rare inputs, clients key off status. Alternative: an error controller. Changes with the first support case |
| 16 | reconciliation | `ledgerMismatches` reports SUCCEEDED as a mismatch when the vendor answers anything but APPROVED, including UNKNOWN | OPEN | Defence: advisory, no state change (ADR-012). Alternative: separate "no" from "no answer". Changes if operators act on it |
| 17 | reconciliation | A payment decided by a webhook mid-run is counted in `stillUnknown`; `provider_closed` at shutdown would resolve to FAILED | OPEN | Defence: cosmetic and shutdown only. Alternative: re-read after resolve. Changes if the counts drive an alert |
| 18 | refunds | The per-payment refund lock is held across the provider refund call | OPEN | Defence: brief-mandated, two refunds of one payment queue. Alternative: a refund state machine. Changes with slow refunds |
| 19 | lab reset | `clear()` and `reset()` are not atomic against in-flight requests | OPEN | Defence: lab only. Alternative: quiesce first. Changes never in a lab |
| 20 | messages | Three refund error texts exist twice | OPEN | Defence: identical today. Alternative: one source. Changes at the first divergence |
| 21 | tests | UpiNet skips 2 of 14 contract tests; declared 115 provider tests execute as 157 | OPEN | Defence: the keywords do not exist for UPI. Alternative: split the contract. Changes if skips hide a regression |
| 22 | scripts | A missing tool exits 1, not 2; `all` counts both as FAIL | OPEN | Defence: setup error. Alternative: exit 2 and SKIPPED. Changes if `all` runs on mixed machines |
| 23 | legacy engine | In-process UPI confirmations call `facade.webhook` under legacy: 404 and `webhooks.rejected` increments | OPEN | Defence: cosmetic, lab only. Alternative: skip the call for legacy. Changes if a counter assertion is added |
| 24 | web layer | The body shape is checked before the Idempotency-Key, so a bad key and bad body answer `invalid_request` | OPEN | Defence: consistent with S05-12. Alternative: key first. Changes if a client depends on the order |
| 25 | provider | Factory executor leak on a failing constructor; `reset()` can lose in-flight increments; `provider` and `provider.vendor` cycle allowed | OPEN | Defence: tests and lab only. Alternative: fix each. Changes in a service |
| 26 | build | Boot 4.0.0 not verified locally; fallback 4.0.3 | OPEN | Defence: stated fallback, check C-01. Alternative: pin 3.5.x. Changes if C-01 fails |
| 27 | review fix | Static review fixes (S05-12 duplicate Content-Type, S05-07 timing, S05-09 polling, EXIT traps, tests, legacy id after validation, `Locale.ROOT`) | FIXED | Fix is static: not compiled or run. Check by running the affected scenarios and tests on the Mac |

Counts at the time of writing: 27 items, 1 FIXED (item 27, unverified until the Mac checks pass) and 26 OPEN (items 1 to 26).

### 8.1 Defects found while writing this week's documents (not in the list above)

These are consequences of the in-memory design or ordering observations seen by reading the code. They are not in the brief's section 9, so the coordinator decides whether they become appended items. None was reproduced.

1. Audit-trail growth: `AuditTrailListener` keeps a copy-on-write list per payment and never trims. Duplicate webhooks that publish events make each append copy the whole list, so a callback storm on one payment costs quadratic time in the number of events and unbounded memory across payments (extends item 7 and item 3).
2. `Reconciler.ledgerMismatches` asks the provider about every payment in the ledger, so one reconcile run costs a number of provider calls proportional to all payments, not to the unresolved ones (extends item 16; relevant to the scheduled job in 21).
3. Payment ids restart at 1 after a restart, so a merchant reference can be reused against a vendor that kept its ledger; with an idempotent vendor the old answer comes back for a new payment (extends item 1; only reachable if the vendors outlive the gateway, which the in-process simulators do not).
4. Listeners run before the idempotency entry is completed: a slow listener delays the release of a waiting duplicate and counts against the 3000 ms wait (extends item 11).

## 9. Reversal cost ordering

From cheapest to most expensive to reverse (ESTIMATE): ADR-009 (Builder: a record per type), ADR-015 (delete a class and its tests), ADR-004 (inline the construction), ADR-003 (inline the strategies), ADR-008 (a listener interface stays; the bus can be replaced behind it), ADR-006 (move the timeout into adapters), ADR-010 (replace a text scan), ADR-005 (composition instead of inheritance), ADR-016 (startup checks and one token), ADR-013 (code is one condition; the risk is the cost), ADR-007 (the table is the contract of the lifecycle), ADR-014 (provider integrations depend on it), ADR-001 (a parent line plus framework names, but durability semantics are a design), ADR-011 (clients depend on the waiting duplicates and the 409 codes), ADR-012 (customers and operators depend on the meaning of UNKNOWN), ADR-002 (every signature and the JSON contract). Decisions at the start should be changed quickly on evidence; decisions at the end deserve more design time before they are made.

## 10. Hostile question rehearsal

Practise aloud, 60 seconds each; the pointer shows where the material is.
1. "You have not run any of this. Why should I believe it?" You should not believe it yet; it is reviewed statically, the checks C-01 to C-20 decide it, and 17 section 8 lists 27 items of which 26 are OPEN.
2. "Why do you not retry a failed payment?" Section 3.2: a timeout may have charged; failover only on NOT_PROCESSED.
3. "Your idempotency store forgets on restart." True (items 1 and 7); section 3.5 and 21 give the durable design.
4. "Why two mechanisms against duplicates?" Section 4.11: the key stops a repeated request, the order guard stops a different request for the same order.
5. "What do you do when the vendor never calls back?" Reconciliation asks the vendor (ADR-012, S05-05); it is manual today (item 4).
6. "A slow listener will slow your payments." Yes (item 11); isolation covers exceptions only; see 3.4 and 8.1 item 4.
7. "The vendor APIs are invented." Item 2; the simulators exist for failure injection, the real contract test is the next step (3.11).
8. "Too many patterns." Item 13; section 3.10 says which to remove first.
9. "A shared HMAC secret with no timestamp is not security." Item 3; it authenticates the sender, it does not stop a replay after a restart; per-provider secrets and a window are the first hardening.
10. "What is your throughput?" None is measured; 19 is ILLUSTRATIVE and result tables are blank on purpose.

## 11. Preparing your own defence

1. Pick the decision, write the question a hostile reviewer would ask, and answer it in 30 seconds.
2. Compute one number with its label (an N-style row) and say which assumption it hangs on.
3. Name the competing proposal in its strongest form and the condition under which it wins.
4. List what you have not run and the item numbers in 17 section 8 that apply.
5. State the measurable reversal condition and the action.
6. Rehearse with a partner who has read only the ADR; every question they ask that you cannot answer is a missing line in the ADR or a missing experiment.

