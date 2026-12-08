# 18 - Technology comparisons (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. Eight comparisons, each with a question, criteria, exact commands (where the lab can run them), a PREDICTED observation with its reasoning, the counterexample that would prove the prediction wrong, and a BLANK result table. Nothing here was compiled, started, run or measured. Where a statement concerns a product the lab does not use (Spring Modulith, a broker, a schema registry, consumer-driven contract tooling), it is an ASSUMPTION built from general knowledge at generation time and is UNVERIFIED: Spring Modulith 2.x for Spring Boot 4 could not be resolved or checked on the generation machine (17 section 8 item 9, ADR-002). Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, build-helper-maven-plugin 3.6.0, Spring Boot 4.0.0, Spring 7, Tomcat 11 or Jackson 3 are "verify on the Mac". Labels: PREDICTED (derived from the code by reading, with the reasoning), ASSUMPTION, UNVERIFIED, ILLUSTRATIVE, ESTIMATE. The shop is invented; no secret exists in Week 07 (no database, no token).

Rule of this document (brief section 10, and the common rule of the week): no comparison claims that the modular design is better, faster or simpler without stating the criterion. Where a direction is predicted it comes with the reasoning and with the observation that would falsify it. No comparison claims a throughput or latency difference between the modular and the baseline app; the one latency comparison (CMP-08) is between the in-process and the remote fulfilment mode of the SAME modular app and its table is blank.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [adr/ADR-005-synchronous-module-calls-versus-domain-events.md](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-014-coupling-tool-metrics-and-their-limits.md](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14, D-15, D-16, D-24), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

Index: CMP-01 ArchUnit rules versus Spring Modulith; CMP-02 baseline (tangled layered) versus modular monolith versus microservices; CMP-03 in-process event bus versus a broker; CMP-04 direct publish versus the outbox; CMP-05 tolerant reader versus strict reader versus a schema registry; CMP-06 synchronous module API call versus domain event; CMP-07 the shared black-box contract suite versus consumer-driven contracts versus mocks; CMP-08 local port versus remote adapter.

## CMP-01 Module boundaries: ArchUnit rules (this lab) versus Spring Modulith (not used)

Question. What does a hand-written ArchUnit rule set give you that Spring Modulith's module verification gives, and what does each leave uncovered?

Criteria: the dependency rules expressible, failure message quality, event support, documentation output, runtime support, setup cost, risk (a dependency that may not exist for Boot 4).

| Capability | Lab: ArchUnit core library 1.4.1 (UNVERIFIED, C-02) | Spring Modulith (ASSUMPTION, UNVERIFIED for Boot 4) |
|---|---|---|
| How a module is defined | by package convention: root package `com.senior.ordertown.m` is the public API, `m.internal..` is private (ADR-003); the five names live in `ArchitectureRules.MODULES` | by package convention: direct subpackages of the application's main package are modules; subpackages are internal; named interfaces and an `@ApplicationModule` annotation can expose more or restrict allowed dependencies |
| Internal access forbidden | MR1, one rule per module (`internalIsPrivate`) | module verification reports access to another module's internal types |
| No cycles | MR2 (`slices().matching("com.senior.ordertown.(*)..").should().beFreeOfCycles()`) | module verification reports cycles between modules |
| Only the declared edges | MR3, one `noClasses()` rule per module naming every forbidden target, including `platform` | `allowedDependencies` on the module annotation (ASSUMPTION about the exact attribute) |
| Framework-free shared kernel | MR4 (no `org.springframework`, `tools.jackson`, `jakarta` outside `shared.web`) | not a Modulith concern; ArchUnit or a compiler boundary is still needed |
| API does not leak internals | MR5, five rules | partly covered: an exposed type must itself be in the API |
| Technology confinement (`java.net.http` only in `fulfilment.internal.remote`) | MR6 | not a Modulith concern |
| Controllers in web packages | MR8 | not a Modulith concern |
| Rules can be proven to fail | seven probe classes and `ModuleBoundaryViolationProbeTest` (13 tests) | a team writes its own negative tests, or relies on the library's own tests |
| Events between modules | the lab's own `EventPublisher`, `EventSubscriber`, `InProcessEventBus`, `EventLog`, with sticky failure and lab redelivery | an event publication mechanism with an optional persistent event publication registry (an outbox-like store) (ASSUMPTION; verify the 2.x feature set) |
| Documentation output | none (the module map is written by hand in the docs) | generated module diagrams and canvases (ASSUMPTION) |
| Per-module tests | plain unit tests plus Spring context tests; the contract suite is black-box | module-scoped test slices (ASSUMPTION) |
| Cost of setup | one dependency (`com.tngtech.archunit:archunit:1.4.1`), about 260 lines of rules (`ArchitectureRules`) and a test class | one or more dependencies, annotations, and learning the module vocabulary |
| Risk in this lab | ArchUnit 1.4.1 resolution and API names (C-02) | the whole dependency: Modulith 2.x for Boot 4 is not present locally and could not be checked (17 section 8 item 9) |

PREDICTED observation. Both approaches would flag the same textbook violations (an import of another module's `internal` package, a cycle). They would differ at the edges: ArchUnit as written here also enforces the technology confinement (MR6), the framework-free kernel (MR4) and the controller placement (MR8), which Modulith does not claim to do; Modulith adds event publication support and documentation that the lab builds by hand or lacks. Reasoning: the lab's rule list is explicit text you can read; Modulith's list is a library's convention. This prediction would be wrong if Modulith turns out to offer configurable rules for those three concerns (check its documentation on the Mac before relying on the prediction).

Counterexample. A team that wants the persistent event publication registry (a durable outbox of events not yet delivered) gets, from a library, a feature that the lab's `InProcessEventBus` deliberately lacks (17 section 8 item 3). Choose the library then; ADR-002 records the lab's choice and its reversal condition.

Experiment (a manual violation, done in a SCRATCH COPY so the original lab stays untouched; verify on the Mac).

```bash
# working directory: the parent of week-07; paths contain a space, so quote them
cp -R "week-07" "week-07-scratch"
cd "week-07-scratch"
# 1. add a forbidden import to a billing class (the file name is real; edit by hand):
#    apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java
#    add:  import com.senior.ordertown.ordering.internal.OrderStatus;   and use it in any statement
# 2. run the boundary test (offline Maven; verify on the Mac)
mvn -f apps/modular/pom.xml test -Dtest=ModuleBoundaryTest
# 3. PREDICTED: mr1OrderingInternalIsPrivate and mr3BillingDependsOnSharedOnly fail with a message that names the class and the rule text
# 4. discard the scratch copy
cd .. && rm -r "week-07-scratch"
```

Blank result table.

| Check | Command | Predicted | Observed | Date |
|---|---|---|---|---|
| boundary test on the original lab | `mvn -f apps/modular/pom.xml test -Dtest=ModuleBoundaryTest` | 27 tests pass | | |
| probe test on the original lab | `mvn -f apps/modular/pom.xml test -Dtest=ModuleBoundaryViolationProbeTest` | 13 tests pass | | |
| scratch copy with the forbidden import | the same boundary test | at least `mr1OrderingInternalIsPrivate` and `mr3BillingDependsOnSharedOnly` fail | | |
| Spring Modulith equivalent | not run (dependency not available) | not applicable | not applicable | |

## CMP-02 Structure: tangled layered baseline, modular monolith, microservices

Question. Which structure keeps change cheap and failure contained for which situation, and what does the lab let you count?

Honest framing. The baseline is NOT a good layered application; it is a layered application that drifted (packages by technical layer, repositories used across areas, cycles, shared mutable records). The fair "layered" comparison is the Week 06 layered variant; here the baseline is a deliberate worst case, and the modular app is one possible repair. Microservices are represented only by the single extracted service (`fulfilment-service`); there is no microservice implementation of the whole shop in Week 07 (Week 09 builds one).

Criteria and what the lab can count:

| Criterion | Baseline (37 main files, counted by reading) | Modular (70 main files) | Microservices (only fulfilment extracted) |
|---|---|---|---|
| Direction of dependencies | any area may use any other; cycles exist (flaws 1 to 3 in the class headers) | five modules; allowed edges `ordering -> catalog, inventory, shared`, others `-> shared`; `platform -> all APIs`; rule-checked | process boundary; contract is HTTP |
| Countable: `area_edges` (PREDICTED, UNVERIFIED) | about 8 | 2 | not applicable |
| Countable: `bidirectional_area_pairs` | about 3 | 0 | not applicable |
| Countable: `area_cycles` | 1 | 0 | not applicable |
| Countable: `fan_out_max` | about 7 | about 3 | not applicable |
| Countable: `cross_area_internal_refs` | about 13 | 0 | not applicable |
| Failure of a downstream step | 500 `order_failed`, order stuck `CONFIRMED` or `INVOICED`, stock still reserved, no redelivery (pinned by `BaselineFlawTest`, 8 tests) | 201, delivery recorded `FAILED`, redeliverable (S07-07) | the remote call times out, order `INVOICED`, redeliverable (S07-10) |
| One transaction scope | none (no database); one synchronous chain | one process, one bus loop, one bus lock | separate processes: no shared transaction |
| Latency of an order | no claim | no claim | one extra network call per order in remote mode (PREDICTED direction, CMP-08 blank) |
| Number of things to run | 1 jar | 1 jar | 2 jars here, 2 deployables and 2 stores in production |
| Test cost | `BaselineShapeTest` documents the tangle; some services are untestable without wiring everything (class headers say so) | most tests are plain; the architecture tests are fast and need no Spring context | contract tests on both sides, plus scenario tests across processes |

Commands (working directory `week-07`; verify on the Mac; requires JDK 21 only for the tool).

```bash
bash scripts/compare.sh --format table
bash scripts/compare.sh --format flat
```

PREDICTED observation (hand estimates from reading the code, UNVERIFIED until the tool has run): modular `classes` and `main_files` about 70, `area_edges` 2, `bidirectional_area_pairs` 0, `area_cycles` 0, `fan_out_max` about 3, `cross_area_internal_refs` 0; baseline about 37 files, `area_edges` about 8, `bidirectional_area_pairs` about 3, `area_cycles` 1, `fan_out_max` about 7, `cross_area_internal_refs` about 13. Reasoning: in the modular app only `ordering` imports other modules' API types and the platform is classified `other` (excluded from the edge count); in the baseline `OrderService` uses four other areas' repositories and three services call back into order classes. The prediction would be wrong if an unnoticed import exists in `src/main/java` (the tool reads main sources only for reference metrics, so the test-only probe classes cannot change it).

What the numbers do NOT show: that the modular app is cheaper to change, that it is faster, or that it has fewer bugs. They show dependency structure only (ADR-014). The modular app has MORE code (about 70 files and about 5,100 lines of main source counted by reading, against about 37 files and about 2,900 lines for the baseline, ESTIMATE from `wc`, includes comments and blank lines) because it carries the public APIs, the event types, the bus and the lab tooling. At this size structure costs more than it saves (17 section 8 item 1); the structure pays only when the team and the change rate grow.

Counterexample. A two-person team that ships one small shop and never extracts anything is better served by the simple layered app; the modular structure is an investment with a stated trigger (ADR-016, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) section "Triggers").

Blank result table.

| Key | Modular predicted | Modular observed | Baseline predicted | Baseline observed |
|---|---|---|---|---|
| classes | about 70 | | about 37 | |
| area_edges | 2 | | about 8 | |
| bidirectional_area_pairs | 0 | | about 3 | |
| area_cycles | 0 | | 1 | |
| fan_out_max | about 3 | | about 7 | |
| cross_area_internal_refs | 0 | | about 13 | |
| main_files / main_lines | about 70 / not predicted | | about 37 / not predicted | |
| test_files / test_methods | not predicted | | not predicted | |
| tests_plain / tests_with_spring | not predicted | | not predicted | |

## CMP-03 In-process event bus versus a broker

Question. What does the lab's bus teach about event-driven cooperation, and which of its properties would a broker replace or change?

| Criterion | `InProcessEventBus` (code) | Broker (ASSUMPTION, see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "The bus on four transports") |
|---|---|---|
| Delivery timing | synchronous, on the publisher's thread, before the HTTP response | asynchronous, after the response |
| Ordering | one FIFO queue, one dispatch loop; events published by a handler are delivered after the current event, in order | per partition, group or key at best; none for standard queues |
| Isolation of failures | each delivery wrapped, exception class name recorded, other subscribers still receive the event, the client never sees it | the same by construction |
| Failure injection | `POST /lab/fail?listener=` sticky, thrown BEFORE the subscriber runs | fault tools, poison messages |
| Redelivery | by hand: `redeliver?eventId=` to every subscriber, `redeliver-failed` to the failed ones only, oldest first | automatic with a retry policy and dead-letter queue |
| Persistence of undelivered events | none; log of 1000 envelopes in memory | durable |
| Atomic with the state change | no (17 section 8 item 3) | no, unless an outbox is added |
| Concurrency | one bus-wide lock: every order is serialised (17 section 8 item 17) | parallel consumers |
| Cost of running | none | broker, topics, alarms, an on-call story |
| Cost of testing | plain tests with a fake subscriber list (`InProcessEventBusPlainTest`) | broker in a container or an emulator (Week 10 and 11) |

PREDICTED observation (reasoned by reading). With the in-process bus a failure of one subscriber is visible in `GET /lab/events` as `"status":"FAILED"` for that subscriber and `GET /lab/consistency` reports `stuckOrders` without a violation (S07-07); with a broker the same failure would show as a growing queue depth and an age metric. The recovery is the same idea (redeliver after the cause is fixed) with a different trigger (manual versus policy). This would be wrong if a broker's retry policy redelivers a failed event before the cause is fixed and the consumer is not idempotent: then duplicates appear (S07-06 is the lab's version of that failure).

Counterexample. If a new subscriber must be added by a different team without redeploying the monolith, an in-process bus cannot do it: a subscriber is a bean in the same JVM. That is a trigger to move to a broker (and a reason the event types live in `shared`, ADR-004).

Commands.

```bash
# working directory: week-07 (verify on the Mac; needs the jar built)
bash scripts/build.sh modular
bash scripts/run-scenario.sh S07-07
bash scripts/run-scenario.sh S07-06
```

Blank result table.

| Observation | Predicted | Observed |
|---|---|---|
| S07-07 exit code | 0 | |
| S07-07 assertions passed | 50 of 50 | |
| S07-06 exit code | 0 | |
| S07-06 assertions passed | 31 of 31 | |
| order status right after the POST with billing armed | `CONFIRMED` | |
| events per standard order | 3 events, 12 delivery records | |

## CMP-04 Direct publish versus the outbox

Question. Where can an order be lost or half-applied between "the state changed" and "the event was delivered", and what does an outbox change? The lab implements ONLY the direct publish; the outbox is a documented next step (Week 10), so this comparison is a thought experiment with a table, not a measurement.

The order path in `OrderService.place`, in order: validate, price, draw the id, `inventory.reserve`, `store.add(order)`, `publisher.publish(OrderConfirmed)`, re-read the order. Each arrow below is a place where a process can die.

| Crash point | Direct publish (the lab) | With an outbox in the same transaction (NOT BUILT; needs a database, ADR-015) |
|---|---|---|
| after `reserve`, before `store.add` | stock held for an order that does not exist (the window of 17 section 8 item 20); in the lab a crash empties memory so the question is moot, in a durable system it is an orphan reservation | reservation and order row commit together, or neither |
| after `store.add`, before `publish` | order `CONFIRMED`, no event: nobody invoices or ships it; invisible unless something reconciles (17 section 8 item 3) | the event row exists with the order; the relay publishes it after restart |
| after `publish`, before the response | the work is done, the client sees a dropped connection and may retry: a second order is created (no idempotency key exists on `POST /orders`) | the same client problem; solved by an idempotency key, which is separate from the outbox |
| during delivery to a subscriber | recorded `FAILED` for that subscriber only; redeliver | the broker redelivers; consumers are idempotent (S07-06) |
| after a subscriber marks the event processed, before it publishes the follow-up (billing) | invoice stored, `InvoiceIssued` never published; a redelivery of the same `OrderConfirmed` is a no-op (17 section 8 item 23) | the consumer writes its effect and its follow-up event in one transaction |

PREDICTED observation. An outbox removes the second row (the lost event) and the last row (the lost follow-up) and adds new costs: a relay process or change-data-capture, relay lag between commit and publish, table growth and clean-up, and ordering of the relay per order. It does not remove duplicates (it creates at-least-once publishing), which the idempotent consumers of the lab already tolerate: that is the connection between ADR-007 and the outbox. It does not fix defect 18 (ordering of redelivery).

Counterexample. If the business can tolerate a periodic reconciliation ("republish `OrderConfirmed` for every order that has been `CONFIRMED` for more than N minutes"), a reconciler plus idempotent consumers may be cheaper than an outbox for a long time. The `GET /lab/consistency` invariants are the starting point for such a reconciler.

Experiment: none can run in the lab (no database, no outbox). The closest observable behaviour is S07-07: arm a listener, place an order, see the order `CONFIRMED` with a `FAILED` delivery, redeliver. Pending experiment for Week 10: kill the process between the order insert and the relay and count lost events with and without the outbox.

Blank result table (for the pending Week 10 experiment).

| Run | Crash point | Orders placed | Events published | Events lost | Duplicates seen by consumers | Observed |
|---|---|---|---|---|---|---|
| direct publish | after store, before publish | | | | | |
| outbox | after commit, before relay | | | | | |

## CMP-05 Evolving a contract: tolerant reader, strict reader, schema registry

Question. When the fulfilment service changes its response, who breaks, and what mechanism protects the consumer?

Facts from the code. `HttpFulfilmentPort.parse` reads the body into a JSON tree, requires the five string fields `shipmentId`, `orderId`, `carrier`, `trackingCode`, `status` (a missing field, a blank value or a non-string value is a `FulfilmentUnavailableException`), ignores every other field, caps the body at 64 KiB, requires the `orderId` to match the request, and accepts status 200 and 201. By contrast the OrderTown apps read REQUEST bodies strictly (unknown properties, duplicate keys, trailing tokens and wrong types answer 400 `invalid_request`). So the system is strict about what it accepts as input from outsiders and tolerant about what it accepts from a known provider (ADR-011).

Change matrix (PREDICTED outcomes by reading `HttpFulfilmentPort.parse`; the service in `EVOLVED` mode adds `estimatedDeliveryDays` after `status`):

| Provider change | Tolerant reader (the lab) | Strict reader (rejects unknown fields) | Schema registry with compatibility check (ASSUMPTION) |
|---|---|---|---|
| add an optional field (`estimatedDeliveryDays`) | works; field ignored and absent from the monolith's `ShipmentView` (S07-11) | breaks every delivery until the consumer is updated | the registry accepts it as backward compatible; consumers need no change |
| remove a field the consumer requires | `FulfilmentUnavailableException` "lacks the field": delivery `FAILED`, order stays `INVOICED` | breaks | the registry rejects the change at publish time (the earliest and cheapest failure) |
| rename a field (`trackingCode` to `tracking`) | the same as removal | breaks | the registry rejects the rename as incompatible |
| change a type (`status` from string to number) | "lacks the field" because the value is not a string: `FAILED` | breaks | rejected |
| add a new value to a closed vocabulary (a new carrier name) | works (the carrier is a string; the lab does not validate it) | works | accepted for a string, rejected for a closed enumeration depending on the format (verify) |
| the provider returns the same field with a different meaning | silent corruption: no mechanism notices | silent corruption | not detected by syntax; only by a contract test on meaning |

PREDICTED observation. A tolerant reader survives additive change and fails loudly (a recorded failed delivery, not a crash) on removal and type change, which is the right failure shape for a recoverable delivery. What it cannot detect is a semantic change. The registry moves the failure left (at publish time) but needs a registry, a compatibility policy and a pipeline; in the lab `ShipmentContract` (20 tests) plays the registry's role for the service side, and `ServiceContractTest` runs it.

Counterexample. With many consumers of one provider, "the consumer ignores what it does not know" is not enough, because nobody knows who depends on a field before it is removed. That is the trigger for consumer-driven contract tests or a registry.

Commands.

```bash
# working directory: week-07 (verify on the Mac; needs both jars built)
bash scripts/build.sh all
bash scripts/run-scenario.sh S07-11
mvn -f apps/modular/pom.xml test -Dtest=ModularRemoteModeTest
```

Blank result table.

| Observation | Predicted | Observed |
|---|---|---|
| S07-11 exit code and assertions | 0 and 17 of 17 | |
| the unknown field is visible on the service response | yes | |
| the unknown field is absent from the monolith's own shipment view | yes | |
| `ModularRemoteModeTest` (8 tests) | pass | |

## CMP-06 Synchronous module API call versus a domain event

Question. Why is stock reservation a call and shipping an event?

| Criterion | Synchronous API call (`ordering` to `catalog` and `inventory`) | Domain event (everything after `OrderConfirmed`) |
|---|---|---|
| The caller needs an answer now | yes: the customer must learn `product_not_found` or `insufficient_stock` (422) in the same request, and NOTHING may be reserved on a failure | no: invoicing and shipping can happen later |
| Temporal coupling | the callee must be available at that moment | none: a failed subscriber is retried later |
| Failure coupling | a callee failure fails the order (`500 internal_error` for an unexpected exception) | isolated: the order still answers 201 |
| Invariant | all-or-nothing across lines, atomic under the inventory lock (ADR-009) | eventual: the order, invoice and shipment converge |
| Edges in the dependency graph | two allowed edges, rule-checked by MR3 | zero edges: only the `shared` event types |
| Testing | plain test with a fake `InventoryApi` | plain test with a fake publisher and a hand-built `EventEnvelope` |
| Evolution | an API change is a compile-time change for the caller | an event change is a published-language change (section 4 of [15-LEADERSHIP.md](15-LEADERSHIP.md)) |
| Extraction later | the edge becomes a network call with its own timeout and failure semantics | the edge becomes a broker subscription |

PREDICTED observation. Making reservation an event would remove the synchronous edge but would force the response contract to change (an order could not answer `422 insufficient_stock` immediately) and would need a compensation when the reservation fails after the order was accepted. Making shipping synchronous would add a third edge and make every shipment failure an order failure, which is the baseline's behaviour (500 `order_failed`). This would be wrong if the business accepted "we will tell you later whether we can fulfil it", which some marketplaces do; then reservation can be asynchronous, with a saga (Week 10).

Commands.

```bash
# working directory: week-07 (verify on the Mac; both apps are started by the scenario itself)
bash scripts/run-scenario.sh S07-03
bash scripts/run-scenario.sh S07-07
```

Blank result table.

| Observation | Predicted | Observed |
|---|---|---|
| S07-03: 10 parallel orders for the single P2 unit | one 201, nine 422 `insufficient_stock` | |
| S07-03: P2 on hand never below 0 | true | |
| S07-07: client status with billing armed | 201 | |
| S07-07 baseline contrast | 500 `order_failed` | |

## CMP-07 Contract verification: shared black-box suite, consumer-driven contracts, mocks

Question. How do you know two implementations (and a service and its client) agree?

| Approach | What the lab does | Strength | Weakness |
|---|---|---|---|
| Shared black-box suite | `OrderTownContract` (60 tests) compiled into both OrderTown apps through a build-helper source root (UNVERIFIED, C-03); `ShipmentContract` (20 tests) against the service | one definition of the contract, executed against each implementation over real HTTP; catches drift between modular and baseline | the shared source folder is a coupling point (17 section 8 item 8); the in-process port is not covered by `ShipmentContract` (17 section 8 item 12) |
| Scenario cross-check | S07-09 compares in-process and remote results field by field; S07-02 compares error parity between modular and baseline | covers the cases the suite does not, across processes | a script, not a build gate; compares only the common cases (17 section 8 item 24) |
| Consumer-driven contracts (ASSUMPTION; not used) | none | the consumer states what it needs, the provider verifies; scales to many consumers | tooling, a broker of contracts, and a process; overkill for one consumer |
| Mocks of the remote service | a fake JDK `HttpServer` in `HttpFulfilmentPortAdapterTest` (20 tests) and `ModularRemoteModeTest` | fast, deterministic, covers malformed answers, timeouts | proves nothing about the real service; can drift |

PREDICTED observation. The shared suite catches a difference between modular and baseline in status or error code immediately; it cannot catch a message-text difference (message texts are free by design) or an id-sequence difference after a rejection (17 section 8 items 16 and 19). The fake server covers failure shapes that the real service reaches only in lab modes.

Counterexample. Three consumers of one provider with different field needs: the shared suite becomes the union of everyone's expectations and slows the provider's evolution; consumer-driven contracts fit better.

Blank result table.

| Suite | Runs against | Own tests | Predicted | Observed |
|---|---|---|---|---|
| OrderTownContract via ModularContractTest | modular | 60 | pass | |
| OrderTownContract via BaselineContractTest | baseline | 60 | pass | |
| ShipmentContract via ServiceContractTest | fulfilment service | 20 | pass | |
| HttpFulfilmentPortAdapterTest | fake JDK server | 20 | pass | |

## CMP-08 Local port versus remote adapter (the cost of the extraction)

Question. What does switching `ordertown.fulfilment.mode` from `in-process` to `remote` cost per order, and what new failure appears?

What is the same: `FulfilmentSubscriber`, the events, every other module and the HTTP contract of the monolith. What changes: `LocalFulfilmentPort` (in-process sequence, idempotent per `orderId`) is replaced by `HttpFulfilmentPort` (loopback HTTP round trip, connect timeout 500 ms, read timeout 2000 ms, tolerant reader, no retry, no breaker).

PREDICTED direction (no number, reasoning only): remote mode adds one HTTP round trip over loopback per order, so the order latency is higher than in-process by at least that round trip; under a failing or slow service the order latency is bounded by the read timeout (2000 ms) and the order stays `INVOICED`. The prediction would be wrong if JIT warm-up, connection reuse and timer noise dominate on a quiet laptop so that a few dozen orders show no distinguishable difference; then the honest report is "no difference measured at this sample size", not "no difference". Because the bus holds one lock while delivering, the same slow call also delays other orders' deliveries (PREDICTED by reading `InProcessEventBus.publish`; 19 section "The bus lock and the remote call").

Commands (verify on the Mac; working directory `week-07`; sequential closed loop, one order at a time, so no coordinated-omission correction applies; see [11-PERFORMANCE.md](11-PERFORMANCE.md) for the load procedures).

```bash
# 1. in-process
bash scripts/build.sh all
bash scripts/start.sh --app modular --lab
for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20 21 22 23 24 25 26 27 28 29 30; do
  curl -sS -o /dev/null -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/reset
  curl -sS -o /dev/null -w '%{http_code} %{time_total}\n' -X POST -H 'Content-Type: application/json' \
    --data '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}' http://127.0.0.1:20701/api/v1/orders
done
bash scripts/stop.sh modular

# 2. remote (reset BOTH processes every iteration: otherwise the service answers a replay of ORD-000001, 200, and you time the replay path)
bash scripts/start.sh --app fulfilment --lab
bash scripts/start.sh --app modular --lab --fulfilment-mode remote
for i in 1 2 3 4 5 6 7 8 9 10 11 12 13 14 15 16 17 18 19 20 21 22 23 24 25 26 27 28 29 30; do
  curl -sS -o /dev/null -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20703/lab/reset
  curl -sS -o /dev/null -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/reset
  curl -sS -o /dev/null -w '%{http_code} %{time_total}\n' -X POST -H 'Content-Type: application/json' \
    --data '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}' http://127.0.0.1:20701/api/v1/orders
done
bash scripts/stop.sh all
```

Record the 30 `time_total` values of each run (drop the first 5 as warm-up, state that choice), then fill the blank table with the median and the largest value. One laptop, loopback and a small sample give a micro-observation, not a capacity statement (CAPACITY_MODEL heading "Why laptop numbers diverge from production").

Blank result table.

| Mode | Samples (after warm-up) | Median seconds | Largest seconds | JVM start flags (heap) | Date |
|---|---|---|---|---|---|
| in-process | | | | default 256m | |
| remote (service NORMAL) | | | | default 256m | |
| remote (service FAIL, order INVOICED) | | | | default 256m | |
| remote (service SLOW, read timeout 2000 ms) | | | | default 256m | |

Counterexample to the whole exercise. If the service were deployed in another zone, the loopback result would understate the cost; the table says "loopback on one machine" for a reason.

## Summary: which comparison answers which question

| Question | Comparison | Honest one-line answer |
|---|---|---|
| Do we need a library to guard module boundaries? | CMP-01 | A rule set you can read is enough to start; a library earns its place when you need its events or documentation, once its Boot 4 compatibility is verified |
| Is the modular app better than the tangled one? | CMP-02 | It has countable, rule-checked dependencies; it has more code; faster or cheaper is not measured |
| Do we need a broker now? | CMP-03 | When a subscriber must live outside the process, or when serialising every order is no longer acceptable |
| Do we need an outbox? | CMP-04 | When losing an event between state change and publish is not acceptable and a database exists to hold both |
| How do we change a provider without breaking consumers? | CMP-05 | Additive change with tolerant readers; a registry or consumer-driven tests when consumers multiply |
| Why a call here and an event there? | CMP-06 | A call where the caller needs an immediate answer and an invariant; an event everywhere the work can wait |
| How do we know the implementations agree? | CMP-07 | A shared black-box suite plus scenarios; the cases it misses are listed in 17 section 8 |
| What does extraction cost? | CMP-08 | One network round trip and one failure mode per call; the number is yours to measure |

