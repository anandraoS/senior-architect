# 13 - Questions and answers

Status: GENERATED / NOT EXECUTED. These are study and interview questions with model answers, written from the design and the code of the OrderTown modular shop lab (a fictional online shop built twice behind one HTTP contract: a modular monolith and a deliberately tightly coupled baseline, with the fulfilment module extractable into a separate service; every product, customer, invoice and shipment is invented). Nothing was compiled or run, so every figure in an answer is PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION, and a sentence like "the test proves" means "the test, once run, is written to prove". Behaviour that depends on Spring Boot 4.0.0, Spring 7, Tomcat 11, Jackson 3 or ArchUnit 1.4.1 is UNVERIFIED until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) have run (verify on the Mac). No answer claims that the modular design is better, faster or simpler in general: the honest interview answer is always "it depends on the criterion, here is the criterion, and here is how I would check". Known defects are cited as "17 section 8 item N".

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [adr/README.md](adr/README.md), [adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [adr/ADR-003-module-public-api-and-internal-package-convention.md](adr/ADR-003-module-public-api-and-internal-package-convention.md), [adr/ADR-004-shared-kernel-and-the-published-language-of-events.md](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md), [adr/ADR-005-synchronous-module-calls-versus-domain-events.md](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-007-idempotent-consumers-and-duplicate-events.md](adr/ADR-007-idempotent-consumers-and-duplicate-events.md), [adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-013-lab-guard-host-header-and-custom-header.md](adr/ADR-013-lab-guard-host-header-and-custom-header.md), [adr/ADR-014-coupling-tool-metrics-and-their-limits.md](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md).

## 1. How to use this document

There are 51 questions in four tiers: B (beginner: explain it to a new colleague), I (intermediate: choose and justify, read the code), A (advanced: analyse a race, a failure or a trade-off), S (senior architect defence: defend a decision in front of a sceptical audience). The first three tiers have three worked examples with numbers each (after the questions of that tier); the senior tier has two. Each answer has: a kid-friendly analogy (to make the idea stick, never as the technical answer), the model answer, a follow-up or trap an interviewer may use, and the evidence in this repository (a real class, a test, a scenario, an ADR or a document). Topic families: MOD (the modular monolith and its lifecycle), BND (boundaries, the public API, the shared kernel, data ownership), EVT (events, the bus, eventual consistency), IDM (idempotency), EXT (extraction behind `FulfilmentPort`, tolerant reader, remote failure), ARU (ArchUnit and fitness functions), CPL (coupling and the Coupling tool), CON (concurrency and the stock invariant), SEC (the lab guard and security), OPS (configuration, start-up, operations), PRF (performance reasoning). Every tier has questions of most families.

Cover the answer with your hand, say it aloud in two minutes, then compare. Rules for good answers: state numbers only with a label; separate what a design promises from what this implementation does; say which failure the design survives and which it does not (the defect list is the honest part); say what you would measure before deciding and what would make you wrong; never say "better" without naming the criterion (coupling, testability, change cost, start-up, speed, operability). Class names are under `com.senior.ordertown` unless stated; the apps are `apps/modular` (port 20701), `apps/baseline` (20702) and `apps/fulfilment-service` (20703) of `week-07`; scenario IDs S07-01 to S07-12 are in [09-SCENARIOS.md](09-SCENARIOS.md); "the contract suite" is `OrderTownContract` (60 tests, run once per OrderTown app) or `ShipmentContract` (20 tests, run against the service). The fixture: product P1 "Notebook" price 25000 stock 5, P2 "Desk Lamp" price 120000 stock 1, customer C-100; the standard order is 2 x P1 (total 50000, tax 9000, invoice `INV-000001` total 59000, shipment `SHP-000001`, final state `SHIPPED`, stock P1 on hand 3 reserved 0 available 3).

## 2. Index

| ID | Question | Family | Tier | Evidence |
|---|---|---|---|---|
| Q-01 | What is a modular monolith? | MOD | B | [03-ARCHITECTURE.md](03-ARCHITECTURE.md), ADR-001 |
| Q-02 | What is a module here, and what is public and what is internal? | BND | B | `OrderingApi`, `ordering.internal`, ADR-003 |
| Q-03 | Why build a tightly coupled baseline on purpose? | CPL | B | `apps/baseline`, `BaselineShapeTest`, ADR-001 |
| Q-04 | What is a domain event, and which four exist? | EVT | B | `shared.DomainEvent`, ADR-004 |
| Q-05 | What is the shared kernel, and what is the published language? | BND | B | `com.senior.ordertown.shared`, ADR-004 |
| Q-06 | What is an idempotent consumer? | IDM | B | `BillingSubscriber`, `InvoiceService.issueFor`, ADR-007 |
| Q-07 | What does "all or nothing" reservation mean? | CON | B | `InMemoryInventory.reserve`, S07-03, ADR-009 |
| Q-08 | What are the order states and which moves are allowed? | MOD | B | `OrderStatus.canMoveTo`, ADR-008 |
| Q-09 | What is ArchUnit, and how is it used here? | ARU | B | `ArchitectureRules`, `ModuleBoundaryTest`, ADR-002 |
| Q-10 | What does a violation probe prove? | ARU | B | `ModuleBoundaryViolationProbeTest`, S07-05 |
| Q-11 | What is `FulfilmentPort`? | EXT | B | `FulfilmentPort`, `PortSelection`, ADR-010 |
| Q-12 | What is coupling, and which keys of the Coupling tool count it? | CPL | B | `tools/Coupling.java`, ADR-014 |
| Q-13 | Why can an order answer 201 and still say `CONFIRMED`? | EVT | B | `OrderService.place`, S07-07 |
| Q-14 | Is the modular app faster than the baseline? | PRF | B | [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Q-15 | What is the lab flag, and what does the lab guard do in one sentence? | SEC | B | `LabGuard`, ADR-013 |
| Q-16 | Which module dependencies are allowed, and why never `platform`? | BND | I | `ArchitectureRules` MR3, MR7 |
| Q-17 | A synchronous module call or an event: how do you choose? | EVT | I | `OrderService`, ADR-005 |
| Q-18 | How does the in-process bus deliver? | EVT | I | `InProcessEventBus`, ADR-006 |
| Q-19 | Why is a failing listener not an HTTP error? | EVT | I | `InProcessEventBus.deliver`, S07-07 |
| Q-20 | What are the two keys of an idempotent consumer? | IDM | I | `InventorySubscriber`, `InMemoryInventory.commit` |
| Q-21 | How does the order state machine ignore a late event? | MOD | I | `OrderSubscriber`, `InMemoryOrderStore.moveTo`, ADR-008 |
| Q-22 | How does the stock invariant survive ten parallel orders? | CON | I | `InMemoryInventory`, S07-03 |
| Q-23 | What is a tolerant reader, and why is the client one? | EXT | I | `HttpFulfilmentPort.parse`, ADR-011, S07-11 |
| Q-24 | What do the remote timeouts do, and how does recovery work? | EXT | I | `HttpFulfilmentPort`, ADR-012, S07-10 |
| Q-25 | How do you read an ArchUnit rule (MR1 and MR3)? | ARU | I | `ArchitectureRules` |
| Q-26 | Why must a probe import both the production classes and the probe? | ARU | I | `ModuleBoundaryViolationProbeTest`, 17 section 8 item 7 |
| Q-27 | What can ArchUnit not see? | ARU | I | 17 section 8 items 6 and 7 |
| Q-28 | What do the Coupling keys mean, and what are their limits? | CPL | I | ADR-014, 17 section 8 item 14 |
| Q-29 | Why run one contract suite against both apps and one against the service? | EXT | I | `OrderTownContract`, `ShipmentContract` |
| Q-30 | Why is the lab guard not authentication? | SEC | I | [12-SECURITY.md](12-SECURITY.md), 17 section 8 item 5 |
| Q-31 | Where is "each module owns its data" in a lab without a database? | BND | I | `InMemoryInventory`, ADR-015 |
| Q-32 | Why is `StartupChecks` a `BeanFactoryPostProcessor`? | OPS | I | `platform.config.StartupChecks` |
| Q-33 | Analyse known defect 18: out-of-order redelivery. | EVT | A | S07-08, 17 section 8 item 18 |
| Q-34 | What is the risk of marking an event processed before publishing? | IDM | A | `InvoiceService.issueFor`, 17 section 8 item 23 |
| Q-35 | What exactly changes operationally when a module is extracted? | EXT | A | S07-09, S07-10, ADR-012 |
| Q-36 | What does the bus-wide lock do in remote mode? | PRF | A | [11-PERFORMANCE.md](11-PERFORMANCE.md), 17 section 8 item 17 |
| Q-37 | The local port and the service differ on a repeated `orderId`: so what? | EXT | A | `LocalFulfilmentPort`, 17 section 8 item 24 |
| Q-38 | How would you add a transactional outbox? | EVT | A | 17 section 8 item 3, ADR-015 |
| Q-39 | When do you extract, and when do you stay modular? | MOD | A | ADR-016, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| Q-40 | Is a module boundary a security boundary? | SEC | A | [12-SECURITY.md](12-SECURITY.md) |
| Q-41 | How do you test a backward-compatible contract evolution? | EXT | A | `LabModesTest`, S07-11, ADR-011 |
| Q-42 | What is eventual consistency here, and how is it observed? | EVT | A | `ConsistencyReport`, 17 section 8 items 4 and 20 |
| Q-43 | Write a new fitness function and its probe. | ARU | A | Worked example A3 |
| Q-44 | How do you benchmark the two apps honestly? | PRF | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Q-45 | What does the baseline flaw test pin, and why keep it? | CPL | A | `BaselineFlawTest`, S07-07 |
| Q-46 | What must change before the events leave the process? | EVT | A | Weeks 08 and 09, ADR-006 |
| Q-47 | Defend a modular monolith to a CTO who wants microservices. | MOD | S | ADR-001, ADR-016 |
| Q-48 | Defend ArchUnit instead of Spring Modulith. | ARU | S | ADR-002 |
| Q-49 | A colleague says the baseline is good enough. | CPL | S | S07-12, ADR-014 |
| Q-50 | How do you present results you have not measured? | PRF | S | [17-VERIFICATION.md](17-VERIFICATION.md) |
| Q-51 | Production orders are stuck `CONFIRMED`: find the cause. | OPS | S | S07-07, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |

## Part B - Beginner questions

### Q-01 What is a modular monolith?

Analogy: one big school building with five separate classrooms. Everybody shares the roof, the playground and the bell (one deployable, one process), but each classroom has its own door, its own cupboard and a rule that you knock before you enter, and a teacher with a checklist walks around to catch anyone who climbs through a window.

Answer: one deployable application whose code is divided into modules with enforced boundaries. In OrderTown the five modules are `catalog`, `ordering`, `inventory`, `billing` and `fulfilment`; each has a public API in its root package (interfaces and view records) and a private `internal` package (implementation, store, subscriber, controller). Modules talk through those APIs or through domain events; the rules are checked by ArchUnit tests, so a violation fails the build. It is still ONE process (one JVM, one port 20701), which is what makes it cheap to run and what the next questions are about.

Follow-up and trap: "Is it just a layered app with a different name?" No: a layered app divides by technical role (controller, service, repository) and lets any service reach any repository; a modular monolith divides by business capability and forbids reaching into another capability's internals. Trap: calling it "microservices without the network". It is a different trade-off with its own costs (Q-35, Q-47).

Evidence: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), `com.senior.ordertown.*`, `ModuleBoundaryTest`, ADR-001.

### Q-02 What is a module here, and what is public and what is internal?

Analogy: a shop with a counter. Customers talk to the person at the counter (the public API) and never walk into the stock room (the internal package).

Answer: for a module `m`, the root package `com.senior.ordertown.m` is its public API: interfaces such as `CatalogApi`, `InventoryApi`, `OrderingApi`, `BillingApi`, `FulfilmentApi` and `FulfilmentPort`, view and command records such as `OrderView` and `PlaceOrderCommand`, and public exceptions; no Spring annotations on those types. `com.senior.ordertown.m.internal` and its subpackages hold the implementation (`InMemoryInventory`, `OrderService`, `InvoiceService`, the subscribers, the controllers in `internal.web`). The rule MR1 says no class outside module `m` may use a class of `m.internal..`; MR5 says an API package must not depend on its own internal package.

Follow-up and trap: "Why are the controllers inside the module?" Because the HTTP endpoints of a capability belong to that capability; rule MR8 only requires `@RestController` classes to live in a `..internal.web..` or `..platform.web..` package. Trap: thinking `public` Java visibility enforces this: the internal classes are `public` (Spring and the tests need them), so the boundary is a convention checked by a test, not a language feature.

Evidence: `OrderingApi`, `ordering.internal.OrderService`, `ArchitectureRules.mr1OrderingInternalIsPrivate`, `mr5OrderingApiDoesNotDependOnItsInternal`, ADR-003.

### Q-03 Why build a tightly coupled baseline on purpose?

Analogy: to learn what a tidy room looks like, first photograph a messy one. Without the photo "tidy" is only a word.

Answer: a claim such as "the modular app is less coupled" is a slogan until something counts it. The baseline implements the SAME HTTP contract (the same shared contract suite passes on both) but as it drifts in a real code base: packages by technical layer, `OrderService.place` calling the repositories of four other areas directly, `BillingService` calling back into `OrderService`, shared mutable record classes, no events and no compensation. The Coupling tool counts the difference (PREDICTED: area cycles 0 against 1, internal references 0 against about 13: hand estimates, UNVERIFIED), and `BaselineShapeTest` asserts that the tangle really exists so the comparison is honest. The baseline is a teaching artefact: its flaws are pinned so nobody copies them.

Follow-up and trap: "Isn't that a strawman?" Fair challenge: the baseline is deliberately flawed, the numbers are indicative (17 section 8 item 14), and the lab says it shows a shape, not that modular always wins (17 section 8 items 1 and 13). Trap: using the baseline to claim a speed or size advantage.

Evidence: `apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java`, `BaselineShapeTest`, `BaselineFlawTest`, S07-12, ADR-001.

### Q-04 What is a domain event, and which four exist?

Analogy: a town crier. Something important happened ("an order was confirmed"); the crier shouts it once, and whoever cares reacts, without the crier knowing who listens.

Answer: a domain event is an immutable fact about the past, named in the past tense, published when something business-relevant happened. The shared kernel declares a sealed interface `DomainEvent` that permits exactly four records: `OrderConfirmed(orderId, customerId, lines, subtotalMinor)`, `OrderCancelled(orderId, lines)`, `InvoiceIssued(orderId, invoiceId, totalMinor)` and `OrderShipped(orderId, shipmentId, trackingCode, lines)`. The bus wraps each in an `EventEnvelope` with an id (`EVT-000001`), a time and the type name.

Follow-up and trap: "Event or command?" A command asks someone to do something and can be refused; an event states what already happened. `OrderConfirmed` is an event; "please invoice this order" would be a command. Trap: naming events in the imperative.

Evidence: `shared.DomainEvent`, `OrderConfirmed`, `EventEnvelope`, `SharedKernelPlainTest`, ADR-004.

### Q-05 What is the shared kernel, and what is the published language?

Analogy: the dictionary every classroom agrees on. The classrooms keep their own notes private, but when they talk to each other they use words from the shared dictionary.

Answer: the shared kernel is the small package `com.senior.ordertown.shared` that every module may depend on: error kinds and `DomainException`, `StockLine`, the four event records, `EventEnvelope`, the ports `EventPublisher` and `EventSubscriber`, `Resettable` and `Fixture`. Its event types are the published language: the contract between modules that publish and modules that subscribe. It must stay framework-free (rule MR4: no `org.springframework`, `tools.jackson` or `jakarta`), except `shared.web`, the web support that holds `ApiJson` and `LabGuard`. The kernel is the one thing modules are allowed to share, so it must stay tiny and stable: every change to an event record touches every subscriber.

Follow-up and trap: "Doesn't a shared kernel couple everything?" Yes, to the vocabulary and nothing else; that is the trade-off ADR-004 accepts. A kernel that grows into a dumping ground recreates the baseline's shared mutable records. Trap: putting a module's entity into the kernel "for convenience".

Evidence: `com.senior.ordertown.shared`, `ArchitectureRules.mr4SharedKernelIsFrameworkFree`, `mr3SharedKernelDependsOnNoModule`, ADR-004.

### Q-06 What is an idempotent consumer?

Analogy: a lift button. Press it ten times and the lift still comes once.

Answer: an event consumer that produces the same result whether it receives a message once or many times. The bus can deliver the same event again (the lab simulates at-least-once delivery with `POST /lab/redeliver`), so every subscriber remembers what it has handled and checks the business state: billing issues an invoice only if the event id was not processed, the order has no invoice and billing has not been told that the order was cancelled (billing remembers cancellations from `OrderCancelled`, it does not ask the ordering module); a repeated delivery is counted in `duplicateEventsIgnored` and changes nothing. In the modular app the processed-event sets live in the subscribers, not in the bus (ADR-007).

Follow-up and trap: "Why not let the bus deduplicate?" Because the consumer is the only party that knows whether applying the event again would be harmful, and in a real system the bus may deliver at least once across a crash the bus cannot see. Trap: remembering the event id and nothing else (Q-20).

Evidence: `BillingSubscriber`, `InvoiceService.issueFor`, `BillingSubscriberPlainTest`, S07-06, ADR-007.

### Q-07 What does "all or nothing" reservation mean?

Analogy: buying a school uniform set. Either you get the shirt AND the trousers, or you leave with nothing; you never walk out with only the shirt while the trousers are sold.

Answer: `InventoryApi.reserve(orderId, lines)` checks every line against the stock first and applies the reservation of all lines only if every check passed; otherwise it throws (`insufficient_stock` naming the first failing line, or `product_not_found`) and changes nothing. One lock guards the check and the apply together, so the invariant `0 <= reserved <= onHand` holds at every moment. A rejected order leaves no reservation and no stored order (it may burn an order id, 17 section 8 item 16). It is also idempotent per `orderId`: a second call for the same order changes nothing.

Follow-up and trap: "What if the same product appears in two lines?" The order rules reject it first as `invalid_lines`; `reserve` also counts a repeated product inside one call, so it cannot oversell even if called directly. Trap: checking each line and applying it immediately (a check-then-act race and a half-applied order).

Evidence: `InMemoryInventory.reserve`, `InMemoryInventoryPlainTest`, contract `allOrNothingWhenAnyLineFails`, S07-03, ADR-009.

### Q-08 What are the order states and which moves are allowed?

Analogy: a parcel's journey with a one-way turnstile: you can go forward, you cannot walk backwards, and once the parcel is delivered or returned the turnstile locks.

Answer: `CONFIRMED` (stock reserved, `OrderConfirmed` published), `INVOICED` (invoice issued), `SHIPPED` (terminal) and `CANCELLED` (terminal, only from `CONFIRMED`). The one table of allowed moves is `OrderStatus.canMoveTo`: `CONFIRMED -> INVOICED`, `CONFIRMED -> CANCELLED`, `INVOICED -> SHIPPED`; everything else is rejected, with 409 `invalid_transition` for a client cancel and by ignoring (and counting) an event that would move an order backwards or out of `CANCELLED`. The client never sees a `PENDING` state.

Follow-up and trap: "Why can an `INVOICED` order not be cancelled?" Because an invoice exists and the design has no refund or credit-note step; the cancel rule is the simplest consistent one (S07-07 shows the baseline's `INVOICED` order refusing to be cancelled too). Trap: letting the subscriber write the status field directly instead of asking the state machine.

Evidence: `OrderStatus`, `Order`, `OrderStatusPlainTest`, `OrderPlainTest`, contract `cancelOfAShippedOrderAnswers409InvalidTransition`, ADR-008.

### Q-09 What is ArchUnit, and how is it used here?

Analogy: a school inspector with a clipboard who reads the building plan and ticks "no door from classroom 2 into classroom 3's cupboard". He does not watch the lessons; he reads the plans.

Answer: ArchUnit is a library that imports compiled class files and lets you write rules about which classes may depend on which. Here only the core library is used (`com.tngtech.archunit:archunit:1.4.1`, test scope, UNVERIFIED C-02), called from plain JUnit tests: `ArchitectureRules` has 21 static rule factories (MR1 internal is private, 5 rules; MR2 no cycles between the slices, 1; MR3 only the declared dependencies, 6; MR4 framework-free kernel, 1; MR5 APIs do not depend on their internals, 5; MR6 `java.net.http` only in `fulfilment.internal.remote`, 1; MR7 modules never depend on the platform, 1; MR8 controllers in web packages, 1), and `ModuleBoundaryTest` has 27 tests (6 guards plus the 21 rules). It is a fitness function: an automated check that an architectural property still holds, run on every build. Production classes are imported once with `ImportOption.DoNotIncludeTests`.

Follow-up and trap: "Why not Spring Modulith?" ADR-002: Modulith 2.x for Boot 4 could not be checked, so the same checks are written with ArchUnit and the mapping is documented (Q-48). Trap: believing a green ArchUnit run means a good design (Q-27).

Evidence: `ArchitectureRules`, `ModuleBoundaryTest`, ADR-002.

### Q-10 What does a violation probe prove?

Analogy: a fire drill. A smoke alarm that never rang proves nothing until someone lights a match under it once and hears it ring.

Answer: a rule that passes may be passing because it is correct or because it selects nothing. A probe is a TEST-ONLY class that deliberately violates one rule, for example `billing.internal.probe.BillingTouchesOrderingInternal`; `ModuleBoundaryViolationProbeTest` imports the production classes AND the probe package and asserts that the matching rule throws `AssertionError`. There are seven probe classes and thirteen tests there, among them a control that every rule passes on the production classes alone, a test that probes are absent from the production import, and a positive control (`mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi`: a probe that uses only an API must NOT trip MR1). S07-05 runs them from the outside.

Follow-up and trap: "Could the probe be broken so it proves nothing?" Yes, which is why the control test and the guards exist. Trap: a probe that does not import the other end of the dependency (Q-26).

Evidence: `ModuleBoundaryViolationProbeTest`, the probe classes under `src/test/java/.../probe/`, S07-05.

### Q-11 What is `FulfilmentPort`?

Analogy: a wall socket. The lamp only knows the shape of the plug; whether the electricity comes from a battery in the room or from a power station far away is hidden behind the wall.

Answer: `FulfilmentPort` is the explicit interface through which the fulfilment module ships a parcel: `ShipmentReceipt ship(ShipmentRequest)`, idempotent per `orderId`, throwing `FulfilmentUnavailableException` when no shipment can be created. Two adapters exist: `LocalFulfilmentPort` (in process, never fails) and `HttpFulfilmentPort` (a client of the extracted `fulfilment-service` on port 20703), chosen by `ordertown.fulfilment.mode` (`in-process` or `remote`) in `PortSelection`. `FulfilmentSubscriber` depends on the interface only, so extraction changes no subscriber, no event and no other module.

Follow-up and trap: "So extraction is free?" No: the interface is the same but the failure modes, latency and operations are not (Q-35). Trap: designing the port as if the call can never fail.

Evidence: `FulfilmentPort`, `PortSelection`, `FulfilmentSubscriber`, `PortSelectionPlainTest`, ADR-010.

### Q-12 What is coupling, and which keys of the Coupling tool count it?

Analogy: how many strings tie two puppets together. Cut one puppet's strings and see how many other puppets fall down.

Answer: coupling is how much one part must know about, and change with, another. `tools/Coupling.java` counts, from source text only: `area_edges` (distinct directed pairs of different business areas with at least one reference), `bidirectional_area_pairs` (two areas that depend on each other), `area_cycles` (strongly connected groups of more than one area), `fan_out_max` and `fan_out_avg_x100` (how many classes of OTHER areas one class references) and `cross_area_internal_refs` (references into another module's `internal` package, or in the baseline to another area's `...Repository` or `...Record`). PREDICTED reviewer estimates, UNVERIFIED until run: modular `area_edges` 2, bidirectional pairs 0, cycles 0, `fan_out_max` about 3, internal references 0; baseline `area_edges` about 8, bidirectional pairs about 3, cycles 1, `fan_out_max` about 7, internal references about 13.

Follow-up and trap: "Is lower always better?" Not as a score: the keys measure structure, not value, and the tool counts imports and word matches after stripping comments and strings, so the numbers are indicative (17 section 8 item 14). Trap: quoting a coupling number as a performance or quality score.

Evidence: `tools/Coupling.java`, `scripts/compare.sh`, S07-12, ADR-014.

### Q-13 Why can an order answer 201 and still say `CONFIRMED`?

Analogy: you hand a letter to the post office and get a receipt. The receipt says "accepted"; the letter has not arrived yet. If the next office is closed, the letter waits.

Answer: `POST /api/v1/orders` stores the order as `CONFIRMED`, publishes `OrderConfirmed`, and the bus delivers all downstream events synchronously before the controller answers; the reply is read AFTER delivery, so normally `SHIPPED`. Delivery to each subscriber is isolated: if the billing handler fails (for example the lab failure switch is armed), the failure is recorded `FAILED`, the other subscribers still get the event, and the client still receives 201, now with status `CONFIRMED` (invoice missing) or `INVOICED` (shipment missing). The order, invoice and shipment are therefore eventually consistent (17 section 8 item 4), and `GET /lab/consistency` reports such an order in `stuckOrders` without calling it a violation.

Follow-up and trap: "Why not roll back the order?" There is no distributed transaction across modules by design; the heal is redelivery (`POST /lab/redeliver-failed`). Trap: assuming 201 means the whole chain finished.

Evidence: `OrderService.place`, `InProcessEventBus.deliver`, `ModularBehaviourTest.billingListenerFailureLeavesTheOrderConfirmedWithStockReserved`, S07-07.

### Q-14 Is the modular app faster than the baseline?

Analogy: two cooks follow the same recipe in two differently arranged kitchens. The soup takes the time the stove needs, not the shape of the kitchen.

Answer: nothing was measured, and the lab does not claim it. The two apps share the web stack, the strict JSON reading, the rules and the in-memory data model; the only added work in the modular app is a few small records, twelve event deliveries per order and one bus-wide lock held for microseconds. PREDICTED: the per-order times are within run-to-run noise at lab load. The one configuration with a predicted visible step is the remote fulfilment mode, which adds a network call (inside the bus lock). The criterion for "faster" would be a repeated, warmed-up measurement with the same heap and a spread smaller than the difference ([11-PERFORMANCE.md](11-PERFORMANCE.md), P-02 and P-03, blank tables); the criterion that does separate the two apps is coupling and the cost of change.

Follow-up and trap: "So why use modular?" For change cost, testability and the ability to extract (Q-39), not for speed. Trap: answering "yes, fewer layers" or "no, more indirection" without a measurement.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 4, 5 and 9, brief section 10.

### Q-15 What is the lab flag, and what does the lab guard do in one sentence?

Analogy: the staff-only door at the back of the shop. By default it has no handle outside (flag off); when you open it for a drill, it still checks that you walked in through the front door of the right shop (Host) and that you carry the staff badge for this drill (header).

Answer: `ordertown.lab.enabled=true` (or `fulfilment.lab.enabled=true` for the service) switches on the `/lab/**` endpoints (reset, failure injection, redelivery, event log, info, consistency); otherwise every `/lab/**` request answers 404 `not_found`. When on, the guard runs first: the `Host` header must be `127.0.0.1:<port>` or `localhost:<port>` (else 403 `forbidden_host`, stops DNS rebinding), and every POST must carry `X-OrderTown-Lab: 1` (else 400 `lab_header_required`, forces a CORS preflight that no endpoint answers, stops simple cross-site POSTs). It raises the bar against browser attacks; it is not authentication (Q-30).

Follow-up and trap: "In which order are the checks?" Flag (404), Host (403), header (400): a probe cannot tell whether a lab exists. Trap: saying the header is a secret.

Evidence: `shared.web.LabGuard`, `LabGuardFilter`, `LabGuardPlainTest`, `ModularLabOffTest`, S07-02, S07-12, ADR-013.

### Worked examples for the beginner tier

#### Example B1 - the standard order, step by step, with the numbers

Setting: a fresh reset (stock P1 5, P2 1; the event counter at zero). Request: `POST /api/v1/orders` for customer C-100 with one line, 2 x P1. All figures are the fixture figures of the brief; nothing here was run, so "answers" means "is specified to answer".

1. The controller parses the body strictly (Q-30 and [12-SECURITY.md](12-SECURITY.md) explain why), builds a `PlaceOrderCommand` and calls `OrderingApi.place`. Work before the bus lock: look up P1 in the catalog (price 25000), compute the subtotal 2 x 25000 = 50000, reserve 2 units in inventory (on hand 5, reserved 2, available 3), store the order as `CONFIRMED`.
2. The order service publishes `OrderConfirmed`. The bus takes its one lock and delivers `EVT-000001` to the four subscribers in name order (billing, fulfilment, inventory, ordering): four delivery records.
3. The billing subscriber issues the invoice: tax 9000 (18 percent of 50000, ASSUMPTION of the lab rate), total 59000, invoice `INV-000001`, and publishes `InvoiceIssued` (`EVT-000002`), which is queued behind the current event (FIFO) and delivered after the current event's four deliveries. The ordering subscriber moves the order `CONFIRMED -> INVOICED`.
4. The fulfilment subscriber (on `InvoiceIssued`) asks the `FulfilmentPort` to ship: `SHP-000001`, tracking `TRK-000001`; it publishes `OrderShipped` (`EVT-000003`). The inventory subscriber commits the reservation (on hand 5 - 2 = 3, reserved 0, available 3) and the ordering subscriber moves the order to `SHIPPED`.
5. Count: 3 events x 4 subscribers = 12 delivery records. The reply (read after delivery) is 201 with state `SHIPPED`, invoice total 59000. `GET /lab/events` lists three envelopes; a later `POST /lab/redeliver` of one event (for example `EVT-000001`) answers `deliveries = 4`, one per subscriber.

| After step | Order state | Stock P1 on hand / reserved / available | Events published |
|---|---|---|---|
| before the call | none | 5 / 0 / 5 | 0 |
| reserve (step 1) | `CONFIRMED` | 5 / 2 / 3 | 0 |
| after `EVT-000002` | `INVOICED` | 5 / 2 / 3 | 2 |
| after `EVT-000003` (end) | `SHIPPED` | 3 / 0 / 3 | 3 |

Take-away: the client sees one synchronous call; inside it there are three events, twelve deliveries and two stock moves (reserve, then commit). A common error is to say the stock drops at reserve; on hand drops only at commit, while reserve moves units from available to reserved. Evidence: contract `standardOrderCreatesWithTheExactBodyInContractOrder`, `standardOrderIssuesInvoiceWithTheTaxRule`, `standardOrderLeavesStockOnHandThreeAndNothingReserved`, `ModularBehaviourTest.standardOrderLeavesThreeEventsInCausalOrderAllDelivered`, S07-01 ([09-SCENARIOS.md](09-SCENARIOS.md)).

#### Example B2 - a rejected order leaves nothing behind

Setting: a fresh reset.

1. Order 6 x P1: P1 stock is 5, so `reserve` fails on the first (only) line: 422 `insufficient_stock`, the message names product P1. No reservation, no stored order, no event, no invoice; stock stays 5 / 0 / 5 (an order id may be burnt: 17 section 8 item 16).
2. Order two lines, P1 x 1 and P2 x 2: P1 would pass (5 available) but P2 has stock 1, so the call fails on P2. Because `reserve` checks ALL lines before applying ANY, P1 stays reserved 0: all or nothing. Predicted check: `GET /api/v1/products/P1` still shows 5 available.
3. Order P1 x 1 and P1 x 1 (a repeated product): rejected before inventory as 422 `invalid_lines`.

| Request | Answer | P1 reserved afterwards | Stored orders |
|---|---|---|---|
| 6 x P1 | 422 `insufficient_stock` | 0 | 0 |
| P1 x1 + P2 x2 | 422 `insufficient_stock` (P2) | 0 | 0 |
| P1 x1 + P1 x1 | 422 `invalid_lines` | 0 | 0 |

Take-away: a rejected order is a clean no-op for the data; the only trace is the burnt id and a counter. If you reserved line by line and rolled back on failure you would need compensation; checking first under one lock avoids it. Evidence: contract `allOrNothingWhenAnyLineFails`, `InMemoryInventoryPlainTest`, S07-03.

#### Example B3 - reading the Coupling table

Setting: `scripts/compare.sh` prints one line per key for each app. The lab ships no measured output; the table shows the PREDICTED reviewer estimates (UNVERIFIED hand counts: the real run may differ by a few percent, and you must replace the figures with the printed ones).

| Key | Modular (PREDICTED) | Baseline (PREDICTED) | How to read it |
|---|---|---|---|
| `area_edges` | 2 | about 8 | modular: only ordering -> catalog and ordering -> inventory (shared and platform edges are not counted as business areas) |
| `bidirectional_area_pairs` | 0 | about 3 | baseline: billing and ordering call each other, and similar pairs |
| `area_cycles` | 0 | 1 | one strongly connected group of areas in the baseline |
| `fan_out_max` | about 3 | about 7 | the baseline's order service reaches into many areas |
| `cross_area_internal_refs` | 0 | about 13 | references to another area's repository or record, which MR1 forbids in the modular app |

Reading steps: (1) look at `area_cycles` and `cross_area_internal_refs` first, they are the keys the boundary rules care about; (2) look at `area_edges` second: it should equal the allowed-edges table, so a modular value above 2 would mean a new dependency was added without a decision (S07-12 asserts only the direction, not an exact number: 17 section 8 item 14); (3) never compare `main_files` or `main_lines` as a quality score, they are inventory data; (4) remember the counting is by text, so a class name inside a string is stripped but a name that merely looks like a class can be miscounted. Take-away: the table answers "how tangled is the shape", not "how good is the business logic". Evidence: `tools/Coupling.java`, S07-12, ADR-014.

## Part I - Intermediate questions

### Q-16 Which module dependencies are allowed, and why never `platform`?

Analogy: a family tree of who may phone whom. The ordering teacher may phone catalog and inventory because she needs answers from them; billing may phone nobody except the school office (shared); and nobody may phone the headmaster's office (platform) because the headmaster phones them.

Answer: the allowed edges are `ordering -> catalog`, `ordering -> inventory`, every module `-> shared`, and `platform -> every module API`. Rule family MR3 says each module may use only its allowed neighbours (six rules: one per module plus the kernel, which depends on no module); MR7 says no module may depend on `platform`, the composition root, which wires beans, the bus and the lab. The reason is the direction of control: `platform` knows everyone, so a module that knows `platform` can reach everyone, and any cycle through it is a hidden dependency graph. Billing, fulfilment, inventory and catalog never call ordering; they REACT to its events, so the dependency points one way (the subscriber depends on the event type in the kernel, not on the publisher).

Follow-up and trap: "Is `ordering -> inventory` a smell?" It is a deliberate synchronous edge (the order must know now whether stock is reserved, ADR-005); the alternative, a reserved-pending state plus an event, is a legitimate design with a different consistency window. Trap: allowing "just one" back edge: it creates the first cycle and MR2 will fail.

Evidence: `ArchitectureRules.mr3*`, `mr7ModulesDoNotDependOnThePlatform`, `mr2TopLevelSlicesAreFreeOfCycles`, [03-ARCHITECTURE.md](03-ARCHITECTURE.md).

### Q-17 A synchronous module call or an event: how do you choose?

Analogy: asking the librarian "is this book in?" (you wait for the answer) versus dropping a returned book in the return slot (you leave; someone shelves it later).

Answer: use a synchronous call to another module's API when the caller needs the answer to continue and a failure must fail the caller (ordering needs the price from catalog and a reservation from inventory before it can confirm an order). Use an event when the publisher states a fact and does not need the reaction, the reactions are independent, and each may fail or be repeated without failing the publisher (after confirmation: invoice, shipment, stock commit, status update). Questions to ask: does the caller need a return value? may the callee be slow or down without blocking the caller? can the work be repeated safely? could a new reaction be added without editing the publisher? In OrderTown the answers give two synchronous edges and four events (ADR-005).

Follow-up and trap: "Events inside one JVM are still calls, aren't they?" Yes, on the caller's thread; what they change is the dependency direction and the failure isolation, not the speed. Trap: using events to hide a dependency that is really synchronous and then needing the result back (the baseline's billing calling back into the order service).

Evidence: `OrderService.place`, `InMemoryInventory`, `shared.EventPublisher`, ADR-005, S07-01.

### Q-18 How does the in-process bus deliver?

Analogy: a mail room with one clerk. Letters (events) go in a queue; the clerk takes the first letter, hands a copy to each of the four mailboxes in alphabetical order, writes a line in the log for each, and only then takes the next letter.

Answer: `InProcessEventBus.publish` appends the envelope to a FIFO queue; if no dispatch loop is running it becomes the dispatcher on the CALLER'S thread, takes one bus-wide `ReentrantLock` and drains the queue: for each event it delivers to every subscriber (the list is built lazily and sorted by subscriber name: billing, fulfilment, inventory, ordering) and records one delivery per subscriber (`DELIVERED` or `FAILED`). An event published by a handler during delivery is only queued (no recursion), so the order is FIFO: all four deliveries of `EVT-000001` before any of `EVT-000002`. The `EventLog` keeps at most 1000 envelopes (a lab bound; nothing is persisted: 17 section 8 item 3). The lock is held for the whole delivery chain, which is what Q-36 is about.

Follow-up and trap: "What if two requests publish at the same time?" The second waits for the lock (or its event is picked up by the running dispatcher, depending on timing); either way no two deliveries run at once. Trap: saying the bus is asynchronous; it is not: it has no thread of its own.

Evidence: `InProcessEventBus`, `InProcessEventBusPlainTest`, `EventLog`, ADR-006, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.

### Q-19 Why is a failing listener not an HTTP error?

Analogy: if one of four mailboxes is jammed, the clerk notes "mailbox 2 jammed" and still delivers to the other three; he does not burn the letter or stop the whole post office.

Answer: the bus wraps each delivery in its own try/catch: an exception from one subscriber is recorded as a `FAILED` delivery carrying only the exception class name (no message, no stack trace, which would leak internals), the remaining subscribers still get the event, and the publisher's call completes normally. The order was already stored and the stock reserved, so the client gets 201 with the state reached (Q-13). Healing is explicit: `POST /lab/redeliver-failed` replays failed deliveries to the subscribers that failed, in event order, and the idempotent consumers (Q-20) make a repeat harmless. The failure switch (`POST /lab/fail?listener=billing`, and `listener=none` disarms) is sticky until disarmed, which is how the scenarios keep a failure alive across several requests.

Follow-up and trap: "So errors are swallowed?" They are not hidden: they are visible in `GET /lab/events` and `/lab/consistency`, and counted, but they do not propagate; a production design would add alerting and a dead-letter queue. Trap: assuming a retry loop or a durable queue exists; there is none (17 section 8 items 3 and 10).

Evidence: `InProcessEventBus.deliver`, `FailureSwitch`, `ModularBehaviourTest.billingFailureHealsStepByStepWithRedeliverFailed`, S07-07, ADR-006.

### Q-20 What are the two keys of an idempotent consumer?

Analogy: the cinema door checks two things: you have a ticket with a number nobody used before (event id), AND your seat is still free (state). A used ticket number is refused even if the seat looks free; a new ticket for a taken seat is refused too.

Answer: key 1 is the event id: each subscriber keeps the set of event ids it has processed and treats a repeat as a duplicate (counted, no effect). Key 2 is the business state: even a NEW event id must be checked against the current state, because the lab can deliver a different event late or twice (for example `redeliver` mints no new ids but replays old ones to all subscribers; a cancelled order may still receive an `OrderConfirmed` redelivery). Inventory commits a reservation only if it is `ACTIVE` (states `ACTIVE`, `COMMITTED`, `RELEASED`); billing issues an invoice only if the order has none and billing has not yet seen a cancellation for it; the order subscriber moves status only through `canMoveTo`. Either key alone is not enough: the id set is lost on restart in a real service, and the state check alone cannot tell "ignore a duplicate" from "reject something new".

Follow-up and trap: "Why does billing mark the event processed before publishing `InvoiceIssued`?" That is a known weakness (Q-34, 17 section 8 item 23). Trap: persisting the id after the effect, which loses the guarantee on a crash between them (the outbox answers that, Q-38).

Evidence: `InventorySubscriber`, `InMemoryInventory.commit`, `OrderSubscriber`, `BillingSubscriber`, S07-06, ADR-007.

### Q-21 How does the order state machine ignore a late event?

Analogy: a lift that only goes up. If a message says "go to floor 2" when you are already at floor 3, the lift smiles, does nothing and notes it in the logbook.

Answer: the ordering subscriber does not write the status; it asks the store to `moveTo` the new status, which consults `OrderStatus.canMoveTo`. A late event (an `InvoiceIssued` for an order already `SHIPPED`, or any move out of `CANCELLED`) is not an error: the move is refused, the event is counted as ignored and the state is unchanged. Likewise billing refuses to issue an invoice for an order whose cancellation it has already seen (it remembers the cancelled order ids), which is exactly the limit Q-33 exploits: a billing that has NOT yet seen the cancellation has nothing to refuse. The result is that duplicates and delays, which are normal in an event design, converge on the same final state instead of corrupting it.

Follow-up and trap: "Is ignoring silently dangerous?" It is counted and visible in `GET /lab/info`; and see Q-33 for the one case where ignoring is not enough (replay order). Trap: throwing for a late event, which turns a normal condition into a failed delivery and a retry storm.

Evidence: `OrderSubscriber`, `InMemoryOrderStore.moveTo`, `ModularBehaviourTest.lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment`, `OrderStatusPlainTest`, ADR-008.

### Q-22 How does the stock invariant survive ten parallel orders?

Analogy: one cashier for the last lamp in the shop. Ten customers rush in; the cashier serves one at a time, so only the first leaves with the lamp and the other nine hear "sold out".

Answer: `InMemoryInventory` guards the check-and-apply of `reserve`, `commit` and `release` with one monitor (`synchronized`), so each is atomic against the others and `0 <= reserved <= onHand` holds at every instant. With P2 stock 1 and ten parallel orders for 1 x P2, PREDICTED: exactly one 201 and nine 422 `insufficient_stock`, final stock P2 on hand 0 reserved 0 once the winner has shipped, and `GET /lab/consistency` reports no violation. The coarse single lock is a deliberate choice: correctness first, and at lab scale the hold time is microseconds (see Q-36 and [11-PERFORMANCE.md](11-PERFORMANCE.md) for what it limits).

Follow-up and trap: "Would a lock per product be better?" Throughput on different products would rise, but a multi-line reserve would then need ordered locking to avoid a deadlock; the single monitor avoids that class of bug for now. Trap: using `ConcurrentHashMap` and believing a check and a put are atomic together.

Evidence: `InMemoryInventory`, `InMemoryInventoryPlainTest.raceForTheLastUnitHasExactlyOneWinnerAndStockNeverGoesNegative`, contract `tenParallelOrdersForTheOnlyLampYieldExactlyOneSuccess`, S07-03 (worked example I3), ADR-009.

### Q-23 What is a tolerant reader, and why is the client one?

Analogy: reading a postcard from a friend: if they add a doodle in the corner you ignore it, but if the postcard has no address you cannot deliver the reply.

Answer: a tolerant reader takes only the fields it needs and ignores the rest, so a producer may ADD fields without breaking the consumer, while still refusing a response that lacks a required field or contradicts the request. `HttpFulfilmentPort.parse` requires the receipt fields it uses, ignores unknown fields, rejects a receipt for a different `orderId`, and caps the body at 64 KiB (checked after buffering: 17 section 8 item 22). The service's `EVOLVED` mode adds extra fields and the client must keep working (S07-11), while the same service's REQUEST reader is strict (unknown properties refused): strict on what you accept, tolerant on what you read from a partner you do not control is a standard and defensible split. Backward-compatible evolution means additive changes only; a rename or a removed field is a breaking change that needs a new version.

Follow-up and trap: "Why is the server strict then?" It is the owner of its contract and wants typos and probing rejected; the client reads a response whose evolution it should survive. Trap: using the same Jackson settings everywhere "for consistency".

Evidence: `HttpFulfilmentPort`, `HttpFulfilmentPortAdapterTest`, `LabModesTest`, S07-11, ADR-011.

### Q-24 What do the remote timeouts do, and how does recovery work?

Analogy: phoning a shop. If nobody picks up in half a second you hang up; if they answer but keep you waiting more than two seconds you hang up too; you do not redial by yourself, you note "call back later" in a list.

Answer: in remote mode `HttpFulfilmentPort` uses a connect timeout of 500 ms and a request timeout of 2000 ms (both configurable, valid range 100..10000 ms, refused at start-up otherwise), HTTP/1.1, no redirects, no proxy, no retry and no circuit breaker. A connect error, a timeout, a non-2xx answer, an oversized or malformed body or a receipt for another order throws `FulfilmentUnavailableException`; the fulfilment subscriber does not mark the event processed, so the delivery is recorded `FAILED`, the order stays `INVOICED` and the client still gets 201. When the service is back (mode `NORMAL`), `POST /lab/redeliver-failed` replays the failed delivery; the service is idempotent per `orderId`, so even a ship that actually happened but whose answer was lost does not create a second shipment. That is recovery by redelivery, not by retry (ADR-012).

Follow-up and trap: "Why no retry?" A blind retry inside the bus lock multiplies the time everyone waits (Q-36); the redelivery is explicit and operator-driven in the lab, and a real system would add bounded retries with backoff and a breaker. Trap: setting the timeout above the caller's own deadline.

Evidence: `HttpFulfilmentPort`, `ModularRemoteModeTest`, `HttpFulfilmentPortAdapterTest`, S07-10, ADR-012.

### Q-25 How do you read an ArchUnit rule (MR1 and MR3)?

Analogy: a sign on a door: "Only staff of room A may enter room B's cupboard". To read a sign you ask: who is covered, what is forbidden, and what happens if nobody is covered.

Answer: read every rule as three parts: the SUBJECT (which classes the rule talks about), the PREDICATE (what they may or may not do) and the SCOPE of the import (which classes were loaded at all). MR1 for ordering reads: no class outside the `ordering` module may depend on a class in `ordering.internal..`; one factory per module, five in total. MR3 reads: classes of module X may depend only on X itself, the shared kernel, the JDK, the libraries and the neighbours the allowed-edges table names (ordering gets catalog and inventory; the kernel gets no module; six rules). Both are written against package patterns, so a class that lives in the wrong package is judged by its package, not by its name or intent. `ModuleBoundaryTest` first runs 6 guard tests (the import is not empty, each module has classes in its API and internal packages, probes are not in the production import, and so on) so that an empty selection cannot make a rule pass for the wrong reason; ArchUnit's own behaviour on an empty "should" selection is UNVERIFIED (C-02, 17 section 8 item 7).

Follow-up and trap: "Which direction does the rule judge?" MR1 judges the accessed side (internal classes may only be touched from inside), so it needs the accessing class in the import: that is why probes exist (Q-26). Trap: reading "green" as "no violations" without checking the rule selected anything.

Evidence: `ArchitectureRules` (test package `com.senior.ordertown.architecture`), `ModuleBoundaryTest.mr1OrderingInternalIsPrivate`, `mr3SharedKernelDependsOnNoModule`, ADR-002 and ADR-003.

### Q-26 Why must a probe import both the production classes and the probe?

Analogy: to prove a smoke alarm works you must light the match in the same room as the alarm. A match lit in the garden proves nothing about the alarm in the kitchen.

Answer: a dependency is an edge between two classes, and ArchUnit only sees edges whose both ends are in the import. A probe such as `billing.internal.probe.BillingTouchesOrderingInternal` is a test-only class that references `ordering.internal.OrderService`; if only the probe were imported, the target would be an unknown class outside the import and rules that judge the accessed side (MR1) would have nothing to match. So `ModuleBoundaryViolationProbeTest` imports production classes AND the probe package and asserts that the rule fails (`AssertionError`). A separate control test asserts the production-only import passes all 21 rules, and `mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` asserts that a probe using only an API does NOT fail MR1 (a rule that always fails would also "pass" every probe test).

Follow-up and trap: "Does a failing probe prove the rule is complete?" It proves the rule can fail for that shape of violation; other shapes need other probes (reflection is not catchable at all, Q-27). Trap: leaving probe classes in `src/main`, where they would break the build (guard test).

Evidence: `ModuleBoundaryViolationProbeTest.mr1FailsWhenBillingTouchesTheOrderingInternal`, `mr2FailsWhenCatalogDependsOnOrderingAndClosesACycle`, the 7 probe classes (`BillingTouchesOrderingInternal`, `CatalogDependsOnOrdering`, `FulfilmentDependsOnBilling`, `InventoryDependsOnPlatform`, `OrderingApiLeaksInternal`, `OrderingUsesHttpClient`, `SharedKernelUsesSpring`), 17 section 8 item 7.

### Q-27 What can ArchUnit not see?

Analogy: the inspector reads the building plans, not what the pupils whisper. If two pupils pass notes through a hole he never drew, the plan says everything is fine.

Answer: it checks static dependencies in compiled class files. It cannot see: reflection and class names built from strings; Spring wiring by bean name or by qualifier; event payloads and JSON field names (a module can depend on another's data shape without any import); behaviour at runtime (a subscriber that mutates a shared structure); dynamic proxies; and the content of resources. The event types in the shared kernel are an allowed dependency of everyone, so a badly designed event can couple modules in ways no rule flags (17 section 8 item 6). It also does not judge whether the boundaries are the RIGHT ones: five modules might be the wrong cut, and the tool will happily enforce a wrong design. Therefore ArchUnit is one fitness function among others: the scenarios, the contract suites and the consistency report cover runtime behaviour.

Follow-up and trap: "So are the boundary tests worthless?" No: they catch the commonest erosion (an import added in a hurry) cheaply on every build; they are a floor, not a ceiling. Trap: claiming that ArchUnit "guarantees" modularity.

Evidence: 17 section 8 items 6 and 7, [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md) ("ArchUnit is not a security control"), ADR-002.

### Q-28 What do the Coupling keys mean, and what are their limits?

Analogy: a ruler measures length, not beauty. The Coupling tool measures how tangled the strings are, not whether the puppet show is good.

Answer: the 14 keys fall in three groups: shape (`classes`, `areas_with_classes`, `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `fan_out_max`, `fan_out_avg_x100`, `cross_area_internal_refs`), size of the main code (`main_files`, `main_lines`) and tests (`test_files`, `test_methods`, `tests_plain`, `tests_with_spring`). The shape keys are computed on MAIN sources only. Limits: the tool reads source text: it strips comments and string literals, then counts imports and word matches; in the baseline it assigns areas by package or by class-name keyword, so a class without a keyword lands in area `other`; it counts by type name, not by call, so one reference and fifty calls weigh the same. PREDICTED values are hand estimates (UNVERIFIED), and S07-12 asserts only the direction (modular below baseline on the cycle and internal-reference keys), not exact numbers. `fan_out_avg_x100` is an integer times 100 so the shell can compare it without floating point.

Follow-up and trap: "Why `tests_with_spring` and `tests_plain`?" They show how much of the suite needs the Spring context (slow) versus plain JUnit (fast): a testability signal, not a quality score. Trap: quoting `main_lines` to argue the modular app is "bigger" or "smaller" as a verdict.

Evidence: `tools/Coupling.java`, `scripts/compare.sh`, S07-12, 17 section 8 item 14, ADR-014.

### Q-29 Why run one contract suite against both apps and another against the service?

Analogy: two chefs get the same recipe card and the same taste test. If both soups pass the same test, you know the card is met, whatever their kitchens look like.

Answer: `OrderTownContract` is an abstract JUnit class of 60 tests that describes the public HTTP behaviour of OrderTown (create, read, cancel, products, invoices, shipments, error body, parallel orders, lab endpoints). `ModularContractTest` and `BaselineContractTest` extend it, so the same assertions run against the modular app and against the baseline: the proof that the two apps are interchangeable for a client and that the comparison (coupling, shape) is between equivalent behaviours. `ShipmentContract` (20 tests) is the same idea for the extracted fulfilment service, run as `ServiceContractTest`. The contract sources live once under `contract/` and are compiled into each app through a build-helper plugin (UNVERIFIED, C-03), which is a coupling point the lab admits (17 section 8 item 8). Parity of the in-process `LocalFulfilmentPort` is NOT covered by `ShipmentContract` (17 section 8 item 12): only its own plain tests and S07-09 compare the two.

Follow-up and trap: "What does the contract not cover?" Anything the client cannot see: internal structure, event ids, timing, and the id that follows a rejection (17 section 8 items 16 and 19). Trap: sharing the production code between the two apps to "avoid duplication": that would destroy the point of an independent comparison.

Evidence: `contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java`, `ShipmentContract.java`, `ModularContractTest`, `BaselineContractTest`, `ServiceContractTest`, S07-09.

### Q-30 Why is the lab guard not authentication?

Analogy: a "staff only" sign on a door that anyone in the building can open. It stops a stranger who wanders in from the street by mistake, not a person who is already inside and knows the sign.

Answer: authentication proves WHO is calling; the guard proves nothing about the caller. Any local process can send `Host: 127.0.0.1:20701` and `X-OrderTown-Lab: 1`. What it does stop: a web page in the user's browser (a cross-site request cannot set that header without a CORS preflight that no endpoint answers, and a rebound hostname fails the Host check). It applies to `/lab/**` only: `/api/v1` has no guard and no authentication (17 section 8 item 5); the documented consequences are in [12-SECURITY.md](12-SECURITY.md) (for example a simple cross-site POST of an order cancel is not stopped, and the Host check is absent outside `/lab`). The lab is safe only because it listens on loopback (`server.address=127.0.0.1`, enforced at start-up), holds fictional data and has no secrets. A real deployment adds TLS, identity (for example OIDC), per-order authorisation, rate limits, audit logs and a separate admin plane.

Follow-up and trap: "Would you ship the lab guard as the login?" No. Trap: treating a static header value as a secret; it is a constant, documented in the scenarios.

Evidence: `LabGuard`, `LabGuardFilter`, `LabGuardPlainTest`, `ModularBehaviourTest.labPostNeedsTheLabHeaderAndLabGetDoesNot`, `labRequestWithAForeignHostHeaderIsForbidden`, S07-02, ADR-013.

### Q-31 Where is "each module owns its data" in a lab without a database?

Analogy: five lockers in a corridor, each with its own key. There is no shared cupboard behind the wall: if billing wants to know an order's total, it asks the ordering locker's owner (or listens to the announcement), it does not open the locker.

Answer: every module holds its state in its own private store behind its API (`InMemoryCatalog`, `InMemoryOrderStore`, `InMemoryInventory`, the invoice store, the shipment store), all in `internal` packages, so MR1 forbids any other module from touching them. This shows ownership of access, not of persistence: there are no schemas, no transactions and nothing survives a restart (17 section 8 items 1 and 2). The next step ([adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), carried into the later weeks) is a schema or database per module, no cross-module joins or foreign keys (reference by id), and an outbox so that "state change plus event" is atomic. Until then the lab can only pin the rule that nobody else reaches the store, not that two stores stay in step after a crash.

Follow-up and trap: "What about reporting that needs data from three modules?" Build a read model fed by events, or ask each API; never join across the modules' tables. Trap: sharing a table "just for reads".

Evidence: `InMemoryInventory`, `InMemoryOrderStore`, `InMemoryInvoiceStore`, `InMemoryShipmentStore`, ADR-015.

### Q-32 Why is `StartupChecks` a `BeanFactoryPostProcessor`?

Analogy: a pilot's checklist is read BEFORE the engines start, not while the plane is already moving.

Answer: in the modular app `platform.config.StartupChecks` implements `BeanFactoryPostProcessor`, which Spring runs after the bean definitions are loaded and before any ordinary bean is created. It reads the Environment and refuses to start (a clear exception) on: an unknown `ordertown.fulfilment.mode`, a remote URL that is malformed or not on loopback, connect or request timeouts outside 100..10000 ms, or `server.address` other than `127.0.0.1`. Because it runs first, no bean (for example the `HttpFulfilmentPort`) is created with a bad value, and nothing starts listening. `PortSelection` adds a fourth, bean-level refusal of an unknown mode. The baseline and the service use `InitializingBean` instead (they have few beans and no ordering problem); that is one of the differences between the three copies ([12-SECURITY.md](12-SECURITY.md)). Secure by default: the safest configuration is the only one that starts.

Follow-up and trap: "Why not validate in `@ConfigurationProperties`?" Possible, but the check also covers `server.address`, which is not one of our properties. Trap: a `BeanFactoryPostProcessor` cannot use `@Autowired` fields: it runs before injection, so it must take values from the `Environment` passed to it. The exact Boot 4 start-up order is UNVERIFIED (verify on the Mac).

Evidence: `platform.config.StartupChecks`, `StartupChecksPlainTest`, `PortSelectionPlainTest`, S07-02.

### Worked examples for the intermediate tier

#### Example I1 - a billing failure and its healing (S07-07, modular)

Setting: fresh reset, lab on. Steps with the PREDICTED outcome (stated by `ModularBehaviourTest.billingListenerFailureLeavesTheOrderConfirmedWithStockReserved` and `billingFailureHealsStepByStepWithRedeliverFailed`, not run).

1. `POST /lab/fail?listener=billing` arms the sticky failure switch (with the lab header, from the loopback host). Place the standard order (2 x P1). The reply is 201 with state `CONFIRMED`.
2. Look: `GET /lab/events` shows `EVT-000001 OrderConfirmed` with four deliveries, billing `FAILED` (class name only) and the other three `DELIVERED`; no `EVT-000002` exists. `GET /lab/consistency` lists one stuck order and no violation; stock P1 on hand 5, reserved 2.
3. `POST /lab/redeliver-failed` while the switch is still armed changes nothing (the delivery fails again): the failure is sticky.
4. Disarm (`POST /lab/fail?listener=none`; more detail in [09-SCENARIOS.md](09-SCENARIOS.md)), then `POST /lab/redeliver-failed`. Billing now handles `EVT-000001`, issues `INV-000001` (total 59000), publishes `EVT-000002`; fulfilment ships `SHP-000001`; `EVT-000003` follows; the order reaches `SHIPPED`; stock is 3 / 0 / 3. The answer reports redelivered at least 1 and `stillFailing` 0.
5. A second `POST /lab/redeliver-failed` redelivers 0: nothing is failed any more.

| Moment | Order | Invoice | Stock P1 (on hand / reserved) | Failed deliveries |
|---|---|---|---|---|
| after the order with billing armed | `CONFIRMED` | none | 5 / 2 | 1 |
| after redeliver-failed (still armed) | `CONFIRMED` | none | 5 / 2 | 1 |
| after disarm and redeliver-failed | `SHIPPED` | `INV-000001` | 3 / 0 | 0 |

Baseline contrast (S07-07, same scenario): there is no bus and no redelivery; the same failure is a 500 `order_failed`, a `CONFIRMED` order may hold stock, the redelivery endpoints answer 404, a manual cancel releases the stock, and an `INVOICED` order refuses cancel. Take-away: isolation plus idempotent redelivery turns a failure into a delay; the baseline turns it into manual repair. Evidence: S07-07, `BaselineFlawTest`, ADR-006.

#### Example I2 - a duplicate OrderConfirmed (S07-06)

Setting: the standard order has finished (`SHIPPED`, `INV-000001`, `SHP-000001`, stock 3 / 0 / 3).

1. `POST /lab/redeliver?eventId=EVT-000001` answers `deliveries = 4` (one per subscriber), and again a second time.
2. Billing: the event id is already processed, so it counts a duplicate and issues nothing; the invoice count stays 1. Fulfilment: same, shipments stay 1. Inventory and ordering ignore the event TYPE `OrderConfirmed` on redelivery without counting (code-derived reading of the subscribers).
3. `GET /lab/info`: the billing duplicate counter has grown by at least 2 after two redeliveries (PREDICTED); the order is still `SHIPPED`; stock is still 3 / 0 / 3; `GET /lab/consistency` has no violation (`ModularBehaviourTest.orderConfirmedRedeliveredTwiceKeepsOneInvoiceAndGrowsTheCounters`).
4. Redeliver the WHOLE log (`redeliveringTheWholeLogChangesNothingButTheIgnoredCounters`): the same invariants hold, only the ignored counters grow.

Question to ask a candidate: "Which of the two keys of Q-20 stopped the second invoice?" Answer: both would; the processed-id set first, and if the lab had been reset between (ids restart), the state check (the order already has an invoice) still stops it. Take-away: with at-least-once delivery, correctness lives in the consumer. Evidence: S07-06, `BillingSubscriberPlainTest`, ADR-007.

#### Example I3 - ten parallel orders for the only Desk Lamp (S07-03)

Setting: fresh reset; P2 stock 1. Ten clients each post one order for 1 x P2 at the same time (contract `tenParallelOrdersForTheOnlyLampYieldExactlyOneSuccess`).

1. All ten pass the cheap checks (catalog price 120000, valid lines) outside the bus lock and queue on the single inventory monitor.
2. Whoever enters first reserves the unit (on hand 1, reserved 1, available 0); the other nine find available 0 and are refused with 422 `insufficient_stock` (they publish nothing and may burn ids, 17 section 8 item 16).
3. The winner's order runs the bus chain: three events, twelve deliveries; at the end P2 has on hand 0, reserved 0, available 0.
4. Result: exactly one 201 and nine 422; exactly one order exists, one invoice, one shipment; `GET /lab/consistency` shows no violation. With 8 parallel orders for 5 Notebooks (`eightParallelOrdersForFiveNotebooksYieldExactlyFiveSuccesses`): exactly 5 succeed and 3 are refused; stock P1 ends at 0 / 0.

| Parallel orders | Stock | Successes | Refusals |
|---|---|---|---|
| 10 x (1 x P2) | P2 = 1 | 1 | 9 |
| 8 x (1 x P1) | P1 = 5 | 5 | 3 |

Take-away: the invariant comes from one lock around check-and-apply, not from luck; the price is serialisation (Q-36), which is irrelevant at ten orders and relevant at ten thousand. Evidence: `InMemoryInventoryPlainTest.raceForTheLastUnitHasExactlyOneWinnerAndStockNeverGoesNegative`, S07-03, ADR-009.

## Part A - Advanced questions

### Q-33 Analyse known defect 18: out-of-order redelivery

Analogy: two letters, "the party is on" and "the party is cancelled", reach a friend who was on holiday. If she opens them in the order they were posted she buys a cake; if she opens the cancellation first she does nothing. Opening in posted order is natural and wrong.

Answer: the bus redelivers per subscriber in EVENT order. Timeline (S07-08 Part B, `ModularBehaviourTest.redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt`): (1) arm billing; (2) place the order: `EVT-000001 OrderConfirmed`, billing `FAILED`, order `CONFIRMED`; (3) cancel it: `EVT-000002 OrderCancelled`, billing `FAILED` again, inventory releases the stock; (4) disarm; (5) `redeliver-failed` replays billing's two missed events in log order: billing handles `OrderConfirmed` first, still knows nothing of the cancel, issues an invoice and publishes `InvoiceIssued` (`EVT-000003`); then it sees `OrderCancelled` and remembers it, too late. Result (PREDICTED by the test): redelivered 2, stillFailing 0, order `CANCELLED`, one invoice for a cancelled order, no shipment (fulfilment had learnt of the cancel), stock 5 / 0, and `/lab/consistency` reports `consistent: false` with a violation naming the order. The safe sibling test redelivers `EVT-000002` before `EVT-000001` by hand and ends with no invoice: the OUTCOME depends on the replay ORDER, not on the idempotency keys of Q-20 (each key behaves correctly in both runs).

Options to fix (2-3, safest first): (a) DETECT and compensate: keep the report, and have billing void an invoice when it learns of the cancel (small, keeps the modules independent; leaves a short wrong window); (b) carry an order VERSION or per-order sequence number in the events and make consumers refuse an event older than what they know, or hold it until the gap is filled (needs state per order in each consumer); (c) ordered delivery per order key from a durable outbox (the real fix, needs persistence and a broker: Weeks 08 and 09 territory, not this lab). Not an option: letting billing ask the ordering module for the status (a new edge billing -> ordering that MR3 forbids, and still racy). The lab chooses (a)-style detection and leaves the defect OPEN (17 section 8 item 18).

Follow-up and trap: "Isn't idempotency enough?" No: idempotency makes repeats harmless; it says nothing about order. Trap: "just sort by timestamp": clocks and equal timestamps; use sequence numbers.

Evidence: S07-08, 17 section 8 item 18, `ConsistencyReportPlainTest`, ADR-006 and ADR-007.

### Q-34 What is the risk of marking an event processed before publishing?

Analogy: ticking "posted" on your to-do list and THEN walking to the post box. If you trip on the way, the list says done and the letter is still in your pocket.

Answer: `BillingSubscriber` calls `InvoiceService.issueFor`, which stores the invoice and marks the event id processed, and only afterwards publishes `InvoiceIssued` if `issueFor` returned a new invoice. A failure between the two (in this lab only a thrown exception from the publish call or a crash; with a remote bus a lost send) leaves: the invoice stored, the follow-up event never published, and any redelivery of the same `OrderConfirmed` a no-op because the id is marked, so fulfilment never hears and the order stays `CONFIRMED` while an invoice exists. This is the classic dual-write problem: two effects (state change, message) that cannot be atomic without help (17 section 8 item 23). Fixes: (a) outbox: store invoice and the pending `InvoiceIssued` in ONE local transaction and let a relay publish (Q-38); (b) make the duplicate path re-emit: when the id is already processed and the invoice exists, republish `InvoiceIssued` (consumers are idempotent anyway, so a second copy is harmless), which makes redelivery a repair; (c) mark processed AFTER publishing (then a crash in between causes a second invoice attempt, which the "order already has an invoice" state key (Q-20) stops: another reason the two keys exist).

Follow-up and trap: "Which fix is cheapest here?" (c) or (b): a few lines and a test, no new infrastructure. Trap: believing that in-process publish cannot fail: it enqueues, but a handler or the process can still fail afterwards.

Evidence: `BillingSubscriber.on`, `InvoiceService.issueFor`, `BillingSubscriberPlainTest`, 17 section 8 item 23, ADR-007.

### Q-35 What exactly changes operationally when a module is extracted?

Analogy: moving the kitchen of a restaurant into a separate building across the street. The menu, the waiters and the orders are the same; but now food can get cold on the road, the road can be closed, and somebody has to staff and insure the second building.

Answer: unchanged: the `FulfilmentPort` interface, the subscriber, the events, the other modules, and the HTTP contract of OrderTown (the contract suite still passes). Changed: (1) a second deployable (port 20703, its own config, start and stop, health, logs); (2) new failure modes: connect refused, timeout, wrong or slow answer, a service that restarted and forgot its shipments, a version skew (Q-23, S07-10, S07-11); (3) latency and the lock: the remote call is made inside the bus lock (Q-36); (4) duplicated rules, deliberately, so extraction stays decoupled in code but then drifts unless a shared contract test checks it (17 section 8 items 11, 12 and 24); (5) a security surface: a loopback port nobody authenticates (port squatting, [12-SECURITY.md](12-SECURITY.md)); (6) configuration that must be validated at start-up (`ordertown.fulfilment.mode`, the URL, the timeouts: Q-32); (7) testing: `ShipmentContract` (20 tests) for the service, `ModularRemoteModeTest` for the client wiring, S07-09, S07-10, S07-11; (8) ownership of the data: shipments now live in another process; a restart of either side has different consequences. None of this makes extraction wrong; it makes it a decision with a price (ADR-016).

Follow-up and trap: "Which of these did the lab not simulate?" Real network loss (loopback only), TLS, auth, discovery, versioned deployments, a separate database. Trap: saying "no code changes" about extraction.

Evidence: S07-09, S07-10, S07-11, `ModularRemoteModeTest`, `ServiceContractTest`, ADR-010 and ADR-012.

### Q-36 What does the bus-wide lock do in remote mode?

Analogy: a single-lane bridge with a toll booth. If one car stops at the booth for two minutes, every car behind it waits two minutes, even cars that only wanted to cross.

Answer: delivery of the whole chain runs under ONE `ReentrantLock` (17 section 8 item 17). In in-process mode the work under the lock is microseconds of map updates (ILLUSTRATIVE: about 12 deliveries per order, so the throughput ceiling is 1/W for a hold time W). In remote mode the fulfilment delivery calls HTTP while the lock is held: bounded by connect 500 ms plus request 2000 ms, so about 2.5 s worst case per failing attempt (PREDICTED from the settings). In service `SLOW` mode (the service sleeps `slow-ms`, default 4000, valid 100..30000) every call exceeds the 2000 ms request timeout, so each order holds the lock about 2000 ms and fails the delivery; k simultaneous orders queue behind one another: the i-th waits about (i-1) x 2000 ms (ILLUSTRATIVE; worked example A2). Inventory work and parsing happen BEFORE the lock, so only the publishing tail queues. Mitigations in increasing effort: shorten the timeout (trade-off: more false failures), a circuit breaker so a known-dead service fails fast, hand the shipment to an asynchronous worker through an outbox (a different consistency model: `INVOICED` for longer), and per-subscriber queues (ordering questions return: Q-33).

Follow-up and trap: "Would you remove the lock?" Not first: it makes ordering and the failure switch simple; remove the REMOTE CALL from under it. Trap: quoting a throughput number: none was measured; give the formula and the label.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 5.2 and 5.7, `InProcessEventBus`, `HttpFulfilmentPort`, S07-10, 17 section 8 item 17.

### Q-37 The local port and the service differ on a repeated `orderId`: so what?

Analogy: two shops with the same return policy printed on the door, but the second shop's clerk also checks that you return the same items you bought. Most customers never notice the difference; the odd customer does.

Answer: `LocalFulfilmentPort` is idempotent by `orderId` alone (the same order shipped again returns the same receipt). The service answers 409 when the same `orderId` arrives with DIFFERENT lines (`ShipmentContract.sameOrderWithDifferentLinesAnswers409ShipmentConflict`, error code `shipment_conflict`). In the lab the difference cannot be reached through OrderTown: the fulfilment subscriber remembers the lines from the first event, so a redelivery always sends the same lines (`ModularBehaviourTest.fulfilmentFailureHealsInEventOrderBecauseTheLinesAreRememberedFromTheFirstEvent`). But two implementations of one interface that differ on an input are a latent bug, and only S07-09 compares the common cases (17 section 8 items 12 and 24). Fix: a PORT-level contract test (an abstract test of `FulfilmentPort` semantics run against both adapters, the HTTP one against a stub or the real service), so any new adapter must pass the same cases; and decide which behaviour is the specification (the stricter 409, usually).

Follow-up and trap: "Which behaviour is right?" The service's: a conflicting repeat is a client bug worth surfacing. Trap: calling this a "minor edge case" and not writing the test: edge cases are where adapters drift.

Evidence: `LocalFulfilmentPort`, `LocalFulfilmentPortPlainTest`, `ShipmentContract`, `InMemoryShipmentStorePlainTest.concurrentRequestsForTheSameOrderWithDifferentLinesYieldOneWinnerAndConflicts`, S07-09.

### Q-38 How would you add a transactional outbox?

Analogy: a mail tray on your desk. You finish the form and put the "please notify" note in the tray in the same movement; a courier who empties the tray every minute makes sure every note is eventually sent, maybe twice.

Answer: today "change state" and "publish an event" are two steps with a crash window between them (17 section 8 items 3 and 23), and the log and the processed-id sets live in memory. An outbox writes the event row in the SAME local transaction as the state change (this needs a database or another transactional store, which Week 07 does not have: ADR-015); a relay reads unpublished rows in order per aggregate, publishes them, and marks them sent; delivery is at-least-once, so consumers stay idempotent (Q-20) and the consumer's processed-id write must be in the same transaction as its own effect (an inbox). That fixes the lost event after a crash, gives a place for retries and a dead-letter state, and with a per-order key supports ordered delivery (Q-33). It does not give exactly-once, and it adds a table, a relay to operate, lag to monitor and a clean-up job. In this repository an in-memory "outbox" would only be a second queue with the same crash window, so none is added: it would claim a guarantee it cannot give.

Follow-up and trap: "CDC instead of a relay?" Tailing the database log gives the same effect with another moving part; choose by the platform you already run. Trap: "publish after commit" in a transaction callback is not an outbox (a crash after commit still loses it).

Evidence: 17 section 8 items 3 and 23, ADR-006, ADR-015, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Q-39 When do you extract, and when do you stay modular?

Analogy: you split a family flat into two flats only when the family has grown so much that sharing one kitchen causes arguments every day and you can afford a second rent.

Answer: extract when there is EVIDENCE for at least one forcing reason that a module boundary cannot give: an independent scaling profile that you measured (not guessed), a different release cadence or ownership by another team, a different runtime or security isolation need (a process boundary is a real one; a package boundary is not: Q-40), or a failure-isolation need (a slow or crashing component must not take the rest down). Stay modular while: one team releases together, the module is not the measured bottleneck, the data and the invariants are still shared closely, and you cannot yet afford the operations (deployment, tracing, contract tests, on-call). Preconditions that make extraction cheap LATER and cost little NOW: a narrow API, events instead of call-backs, no shared tables, idempotent consumers, a contract suite, and a fitness function that keeps the boundary honest: exactly what Week 07 builds. The lab's extracted fulfilment service shows what extraction costs (Q-35), not that it is advisable.

Follow-up and trap: "What would make you wrong?" If the measured scale or the team structure never diverges, the extraction was cost without benefit; the reverse also holds, a boundary that leaks makes extraction a rewrite. Trap: extracting because "microservices are modern".

Evidence: ADR-016, ADR-010, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [../../week-06/README.md](../../week-06/README.md) for the scale-out questions.

### Q-40 Is a module boundary a security boundary?

Analogy: rooms in the same house divided by curtains. Curtains stop an accidental walk-in and keep things tidy; they do not stop someone who is already in the house and wants to look behind them.

Answer: no. All modules share one JVM, one heap, one classloader and one set of credentials; a module can use reflection, read static state or call `System.exit`, and ArchUnit cannot see it (Q-27). The `internal` rule protects the design from honest mistakes, not the system from a malicious or compromised module. A security boundary needs isolation the platform enforces: a separate process or container with its own identity and permissions, authenticated and authorised calls between them (the extracted service is a process boundary but, in the lab, an UNAUTHENTICATED one on loopback: the lab guard is not authentication, Q-30), network policy and secret scoping. So extraction is sometimes a security decision (a component that handles payment data or runs untrusted plug-ins) but then the other half must be added: identity, TLS, least privilege. In Week 07 there are no secrets and no real data, so the exposure is limited to a browser-based attacker on the same machine, which the lab guard and the loopback binding address.

Follow-up and trap: "Does ArchUnit reduce security risk at all?" Indirectly (fewer accidental data paths), never as a control. Trap: listing the modular monolith as the reason sensitive data is "isolated".

Evidence: [12-SECURITY.md](12-SECURITY.md), `LabGuard`, 17 section 8 items 5 and 6.

### Q-41 How do you test a backward-compatible contract evolution?

Analogy: a shop adds a new line "estimated delivery days" on its receipts. A good customer's till keeps working; a till that crashes on an unknown line was too fragile.

Answer: test BOTH directions of the compatibility rule. (1) Additive change must not break the consumer: run the real client against the service in `EVOLVED` mode (the service appends `estimatedDeliveryDays` after `status` on create, replay and read: `LabModesTest.evolvedModeAppendsEstimatedDeliveryDaysAfterStatusOnCreateReplayAndGet`) and assert that the standard order still ships and the numbers equal the in-process ones (S07-11, `ModularRemoteModeTest`). (2) The change must be ONLY an addition: `evolvedIsOnlyAnAdditionAndSwitchingBackToNormalRemovesTheField` pins that removing the mode removes exactly the field. (3) Tolerance has limits: a missing required field, a receipt for another order, a malformed or oversized body must still be refused (`HttpFulfilmentPortAdapterTest`, 20 tests), otherwise "tolerant" decays into "accepts garbage". (4) The producer side is strict about what it accepts (`ShipmentContract`), so a consumer that sends an unknown field gets 400, not silence. A removed or renamed field is a breaking change: new version, both versions live for a while, consumer-driven checks per consumer. The tolerant reader works only if producers keep to additive changes: a social rule that needs a test, the contract suite.

Follow-up and trap: "Is the EVOLVED mode a realistic contract test?" It is a deliberately simple simulation of one additive change; it cannot show semantic drift (same field, new meaning). Trap: believing a client that ignores unknown fields is safe against every change.

Evidence: `LabModesTest`, `HttpFulfilmentPortAdapterTest`, `ShipmentContract`, S07-11, ADR-011.

### Q-42 What is eventual consistency here, and how is it observed?

Analogy: when a teacher changes a seating plan, the board, the register and the lunch list are updated one after another. For a few minutes they disagree; the question is whether they always catch up and whether anyone can tell the difference between "not yet" and "wrong".

Answer: after a 201 the order, the invoice, the shipment and the stock are updated by separate handlers; if a handler fails or is late, the pieces disagree for a while (17 section 8 item 4). `GET /lab/consistency` (the `ConsistencyReport`) separates two things: stuck orders (an order in `CONFIRMED` or `INVOICED` whose next event was not handled: a DELAY, reported in `stuckOrders` and healed by redelivery, with `consistent` still true) and violations (a state that must never exist: an invoice for a `CANCELLED` order, stock reserved for an order that is no longer active, `on hand` or `reserved` outside their invariant: `consistent: false`). Examples: a failed billing listener gives a stuck order (S07-07); a failed inventory listener leaves reserved stock after a cancel and the report names violations until healing (`ModularBehaviourTest.inventoryListenerFailureLeavesTheStockReservedAndTheReportNamesViolations`, `inventoryFailureHealsAndRestoresTheStockInvariant`); the replay order of Q-33 produces a violation. One more caveat (17 section 8 item 20): the report is not atomic with a concurrent order, so a report taken while an order is between its reserve and its store can show a transient mismatch; read it when the lab is quiet.

Follow-up and trap: "What is the convergence guarantee?" Only that redelivery to a subscriber that failed, with idempotent consumers, reaches the intended state, unless the replay-order defect applies. Trap: asserting "strong consistency inside a monolith": the lab is consistent per module and eventually consistent across modules, on purpose.

Evidence: `ConsistencyReport`, `ConsistencyReportPlainTest`, S07-07, S07-08, 17 section 8 items 4, 18 and 20, ADR-008.

### Q-43 Write a new fitness function and its probe

Analogy: when the school adds a new rule ("shoes off in the library"), the inspector also needs a pair of muddy shoes to try on the rule once, otherwise nobody knows the rule can ever fire.

Answer: follow the five-step recipe that the existing rules use: (1) state the property and its reason (the `because` text); (2) write the rule as a static factory in the style of `ArchitectureRules`; (3) write a probe class that violates exactly that rule; (4) add a probe test asserting `AssertionError` plus a control that the production classes pass; (5) add a guard that the rule selects something, and update the counts in the docs that quote them. Worked example A3 below does this for an ILLUSTRATIVE rule MR9 "every `EventSubscriber` implementation lives in an `internal` package". Interview point: say which property you protect, what it costs (an extra test and a probe to maintain), and what the rule does NOT catch.

Follow-up and trap: "Would you add this rule in production?" Only if the property has been violated or is likely to be; every rule is a maintenance cost. Trap: a rule without a probe (you cannot tell it works), or a probe without a control (you cannot tell the rule is not simply always failing).

Evidence: `ArchitectureRules`, `ModuleBoundaryViolationProbeTest`, worked example A3.

### Q-44 How do you benchmark the two apps honestly?

Analogy: racing two runners where one starts on grass and the other on sand, each with one stopwatch run, and then declaring a winner. You need the same track, several races, and the spread of the times.

Answer: first decide the question ("is there a per-order time difference between modular and baseline at lab load?") and what would answer it. Then control the variables: same JVM and heap, same machine, the loopback client on the same machine competing for the same CPU (ASSUMPTION: report it), warm-up runs discarded, a fixed number of repetitions with the median and the spread, and the lab reset before every batch. The fixture limits the write path: stock P1 is 5, so at most 5 one-unit orders (or 2 two-unit orders) can ship per reset, and there is no endpoint to add stock; so measurement is a series of short batches with a reset in between ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 9, P-01 to P-08, blank tables). Read-only endpoints can be measured in long runs. PREDICTED, UNVERIFIED: the modular and baseline per-order times are within the noise; the only step the plan expects to see is the remote mode. Say in advance what would falsify the prediction: a difference larger than the run-to-run spread, repeated. Never report an average without the spread, and never extrapolate a laptop figure to a million users: the million-user note of the performance document lists what the lab cannot show.

Follow-up and trap: "What if the modular app is measurably slower?" Then report it and decide whether the cost is worth the structure: that is an honest trade-off, not a failure. Trap: tuning one app and not the other.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md), brief section 10, [17-VERIFICATION.md](17-VERIFICATION.md).

### Q-45 What does the baseline flaw test pin, and why keep it?

Analogy: a museum keeps a broken old machine in a glass case with a label "do not copy". If someone repairs it without telling the museum, the label becomes a lie.

Answer: `BaselineFlawTest` pins behaviour of the baseline that a good design must not have: a failure in the middle of the order chain is a 500 `order_failed`, a `CONFIRMED` order can keep stock reserved with no invoice, the redelivery endpoints do not exist (404), recovery is a manual cancel, and an `INVOICED` order refuses to be cancelled (S07-07, baseline half). `BaselineShapeTest` pins the tangle itself (areas that call each other, direct repository use across areas). They are kept because: (1) the comparison is only honest if the baseline stays as flawed as described; (2) a future change that "fixes" the baseline fails the test and forces a conscious decision, including a re-read of the Coupling comparison; (3) they teach by contrast (Q-03). The flaw tests also guard against copying: the brief marks them as "behaviour that must never be copied" (17 section 8 item 13). They are not specifications of desired behaviour.

Follow-up and trap: "Isn't a test that pins a bug a bad test?" It is a characterisation test with a loud name and a comment saying so; hiding the flaw would be worse. Trap: running the flaw tests as if they were acceptance tests.

Evidence: `BaselineFlawTest`, `BaselineShapeTest`, S07-07, S07-12, 17 section 8 item 13.

### Q-46 What must change before the events leave the process?

Analogy: moving from passing notes across a desk to posting letters across the country. The same words, but now letters get lost, arrive twice, arrive in the wrong order, and you need stamps, addresses and a postman you can trust.

Answer: the in-process bus gives, for free, FIFO, one thread, no loss while the process lives, and zero serialisation. Across processes you must add, each with a reason: durability (an outbox and a broker or log: no loss on a crash, Q-38); an explicit schema and versioning for the events (today they are Java records in the shared kernel; a broker needs a serialised, versioned contract and the tolerant-reader rule: Q-23); ordering per key (partition by order id; otherwise Q-33 gets worse); delivery semantics and acknowledgements (at-least-once with consumer-side idempotency, a processed-id store persisted with the effect); retries with backoff, a dead-letter queue and poison-message handling (today a failed delivery is just `FAILED` in memory); back-pressure and consumer lag monitoring; trace and correlation ids; authentication, authorisation and TLS for producers and consumers; and a plan for replay and for schema changes in flight. The lab prepares the code (events are small immutable records, consumers are idempotent, the port hides the transport) but does NOT implement any of this: the later weeks of the series take the step, and Week 06 covers the scale questions ([../../week-06/README.md](../../week-06/README.md)).

Follow-up and trap: "What stays the same for the modules?" The event types, the subscribers' idempotent logic, and the rules; the bus implementation is the part that changes. Trap: assuming the move is "just configuration".

Evidence: ADR-006, ADR-004, ADR-015, 17 section 8 items 3 and 18.

### Worked examples for the advanced tier

#### Example A1 - the S07-08 hazard timeline, step by step

Setting: fresh reset, lab on. The scenario has two parts; Part A (order of redelivery chosen by hand, safe) and Part B (`redeliver-failed`, hazardous). The table traces Part B; the facts come from `redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt` (PREDICTED, not run).

| Step | Action | Order `ORD-000001` | Invoice | Shipment | Stock P1 (on hand / reserved) | Billing deliveries |
|---|---|---|---|---|---|---|
| 1 | arm billing | none | none | none | 5 / 0 | none |
| 2 | place the standard order | `CONFIRMED` | none | none | 5 / 2 | `EVT-000001` FAILED |
| 3 | cancel it | `CANCELLED` | none | none | 5 / 0 | `EVT-000002` FAILED |
| 4 | disarm billing | `CANCELLED` | none | none | 5 / 0 | 2 failed |
| 5 | `POST /lab/redeliver-failed` replays billing's `EVT-000001` first | `CANCELLED` | invoice issued (violation) | none | 5 / 0 | `EVT-000001` DELIVERED, creates `EVT-000003` `InvoiceIssued` |
| 6 | the same call replays `EVT-000002` | `CANCELLED` | invoice stays (billing learns too late) | none (fulfilment ignores the invoice, it knew of the cancel) | 5 / 0 | `EVT-000002` DELIVERED |

Result: the answer is redelivered 2, stillFailing 0; `/lab/consistency` says `consistent: false` with a violation that names `ORD-000001`. Part A of the scenario shows the safe path: redeliver `EVT-000002` first, then `EVT-000001`: billing remembers the cancel and ignores the late confirmation (counted), so no invoice exists and the report is consistent.

Discussion: (1) which keys of Q-20 held? both, in both runs; (2) so what failed? the PLAN of the replay (order), not the consumer; (3) fix options: Q-33 (a), (b), (c). The hazard is OPEN on purpose (17 section 8 item 18): the lab teaches it by letting you reproduce it. Evidence: S07-08, `ModularBehaviourTest.lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment`.

#### Example A2 - the slow remote queue, with arithmetic

Setting (all ILLUSTRATIVE, ASSUMPTIONS stated): remote mode, service in `SLOW` with the default 4000 ms sleep, request timeout 2000 ms, five clients post a one-unit order at the same instant; each client has no timeout of its own below 60 s.

1. Each order does its cheap work (parse, price, reserve) in a few milliseconds outside the bus lock, so all five reach `publish` almost together.
2. The first holds the bus lock, delivers `OrderConfirmed` (billing issues an invoice), `InvoiceIssued` reaches fulfilment, the call to the service waits 2000 ms and times out (the service would answer after 4000 ms, but the client gave up): the delivery is `FAILED`; the lock is released at about t = 2000 ms.
3. The second then gets the lock and does the same: it finishes at about 4000 ms; the i-th finishes at about i x 2000 ms. Reply times: about 2, 4, 6, 8 and 10 s (mean about 6 s); each reply is 201 with state `INVOICED` (the shipment failed, stock stays reserved).
4. The same formula for k = 10: the last reply arrives at about 20 s, mean about 11 s. Little's law view: the lock hold time W is about 2 s, so the ceiling is 1/W = 0.5 orders per second; any arrival rate above 0.5 per second (utilisation above 1) makes the queue grow without bound, while in-process mode (ASSUMPTION W of about 0.2 ms) has a ceiling of about 5000 orders per second, a ratio of about 10000 that comes from WHERE the call is, not from modular versus baseline.
5. After the service returns to `NORMAL`, `POST /lab/redeliver-failed` ships every stuck order; the idempotent service creates one shipment per order.

| k simultaneous orders | Last reply after (ILLUSTRATIVE) | Mean reply (ILLUSTRATIVE) |
|---|---|---|
| 1 | about 2 s | about 2 s |
| 5 | about 10 s | about 6 s |
| 10 | about 20 s | about 11 s |

Check on the Mac: the fixture only allows 5 one-unit P1 orders per reset (the stock), so k = 10 must use the two products or two resets, and the measured numbers go in the blank tables of [11-PERFORMANCE.md](11-PERFORMANCE.md). Take-away: one lock plus one remote call is a design choice with a visible price; the cure is to move the call out of the lock, not to blame the architecture style. Evidence: S07-10, `HttpFulfilmentPort`, 17 section 8 items 10 and 17.

#### Example A3 - a new fitness function and its probe (ILLUSTRATIVE, not in the repository)

Property: every implementation of the shared `EventSubscriber` port lives in some module's `internal` package, so that subscribers stay private to the module that owns the reaction. The code below is a SKETCH in the style of the existing rules; it was never compiled (ArchUnit 1.4.1 method names: verify on the Mac), and the file is not part of the repository.

```java
// ILLUSTRATIVE sketch for ArchitectureRules (test code); not compiled, not in the repo
public static ArchRule mr9SubscribersLiveInInternalPackages() {
    return classes().that().implement(ROOT + ".shared.EventSubscriber")
            .and().areNotInterfaces()
            .should().resideInAPackage("..internal..")
            .as("MR9: every EventSubscriber implementation resides in a ..internal.. package")
            .because("a subscriber is a private reaction of its module, not part of the published API");
}
```

Probe (test-only class, outside any `internal` package, implementing the port):

```java
// ILLUSTRATIVE sketch: com.senior.ordertown.billing.probe.BillingSubscriberOutsideInternal
public class BillingSubscriberOutsideInternal implements com.senior.ordertown.shared.EventSubscriber {
    @Override public String name() { return "probe"; }
    @Override public void on(com.senior.ordertown.shared.EventEnvelope envelope) { }
}
```

The five steps: (1) the probe test imports production classes plus the probe package and asserts that `mr9...` throws `AssertionError`; (2) the control: on the production import alone the rule passes (verify by running it first: if a platform class implements the port, narrow the rule); (3) a positive control: a probe that implements the port INSIDE `..internal..` must be accepted; (4) a guard that the production import contains at least four subscribers, so the selection is not empty; (5) update every document that quotes the number of rule factories and tests (here 21 factories and 27 + 13 tests would become 22, 28 and 14), which is the real maintenance cost of a rule. Take-away: the rule is a few lines; the discipline is the probe, the controls and the bookkeeping. Evidence: `ArchitectureRules.mr1OrderingInternalIsPrivate` (pattern), `ModuleBoundaryViolationProbeTest` (probe style), Q-43.

## Part S - Senior architect defence questions

In this tier the interviewer is sceptical or senior. The answer is judged on structure (context, options, criteria, evidence, risks, exit criteria) more than on facts. Where a security or risk decision is involved, give 2-3 options, label the safest default and say what you give up.

### Q-47 Defend a modular monolith to a CTO who wants microservices

Analogy: the CTO wants three separate houses for a family of four who share most meals. You do not say "houses are bad"; you ask how often the family disagrees, how much each house costs, and whether you can add a door later.

Answer: frame it as a decision with options and criteria, not as a belief. Options: (A) a layered monolith (cheapest, drifts into the baseline's shape), (B) a modular monolith with enforced boundaries (the safest default for one team and an unproven scale profile), (C) microservices from day one (independent deploy and scale, paid for with distributed failure, operations and eventual consistency). Criteria: team structure, release cadence, measured scaling profile, failure isolation, cost of change, operational maturity. Evidence from this repository: the baseline and the modular app satisfy the SAME contract suite (equivalent behaviour), and the Coupling tool shows the shape difference (PREDICTED: cycles 0 against 1, internal references 0 against about 13: hand estimates, UNVERIFIED until run); the boundary rules are executable and probed; the extracted fulfilment service shows what extraction costs (Q-35) and that the seam is ready (`FulfilmentPort`, idempotent consumers, tolerant reader). Honest risks: the lab is tiny (17 section 8 item 1), nothing is measured, the bus is in-process (items 3 and 17), consistency across modules is eventual (items 4 and 18). Decision: (B) now, with written EXIT criteria for extraction of a named module (ADR-016): a measured scale or ownership divergence, a failure-isolation need, or a security isolation need. Ask: "What evidence would make you choose (C) for module X?" and agree on it in advance.

Follow-up and trap: "You are delaying the inevitable." Answer: a good modular monolith is the cheapest way to keep the option open; a premature split makes every wrong boundary a network contract. Trap: arguing that microservices are "bad" or that the modular monolith is "free".

Evidence: ADR-001, ADR-016, ADR-010, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Q-48 Defend ArchUnit instead of Spring Modulith

Analogy: you could buy a ready-made fence kit or measure and build your own fence. The kit is quicker if it fits your garden; today the kit's size for your garden (Boot 4) could not be checked.

Answer: the decision is about verifiability and transparency, not about the tools' merit. ADR-002: the lab pins Spring Boot 4.0.0, and Spring Modulith 2.x for Boot 4 could not be resolved or checked on the generation machine (17 section 8 item 9), so a dependency that cannot be verified would put the whole lab at risk. ArchUnit (core, test scope) was chosen because it is framework-neutral, the rules are explicit Java a reader can audit (`ArchitectureRules`: 21 factories, each with `as` and `because` text), it checks class files without Spring on the classpath, and it can be probed (Q-26). What is given up (UNVERIFIED claims from general knowledge, check the current Modulith documentation): module detection and `@ApplicationModule` conventions out of the box, module-scoped integration tests, generated module documentation, and an event-publication registry with persistence. Mitigation: the mapping is documented, the same rules are expressible in Modulith if it is adopted later, and the decision is flagged to be REVISITED when Modulith for Boot 4 can be verified. Safest default: keep the explicit ArchUnit rules and add Modulith only for what ArchUnit does not give, one feature at a time, each verified.

Follow-up and trap: "Isn't maintaining your own rules a cost?" Yes (Q-43: probes, counts, bookkeeping); it is bought for transparency and for independence from a version pair that was not verifiable. Trap: asserting from memory what the other tool "cannot do".

Evidence: ADR-002, `ArchitectureRules`, `ModuleBoundaryTest`, 17 section 8 item 9, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).

### Q-49 A colleague says the baseline is "good enough"

Analogy: a messy desk is good enough until the day you need to find one paper in a hurry. Whether it is good enough depends on how often you will need papers and how fast.

Answer: do not argue, test the claim against a criterion. The claim is true if the product will change little, the team is small and stable, and nobody needs to extract anything: the lab says so itself (17 section 8 item 1: five modules in a tiny shop cost more structure than they save). It is false when change is frequent and the cost of a change is rising: in the baseline a change to the order flow touches four areas, a failure in the middle is a 500 with stranded stock and manual repair (S07-07), and nothing stops the next shortcut. Offer a cheap, measurable experiment instead of an opinion (an ILLUSTRATIVE proposal, not done in the lab): add the same small feature (for example a discount rule) to both apps and count files touched, tests changed and cycles added with the Coupling tool, then repeat for one failure scenario. Be honest about the limits: the baseline is deliberately flawed (item 13), the Coupling numbers are indicative (item 14), and S07-12 shows shape, not value. Decision rule: adopt boundary rules when the cost of an unplanned cross-area change exceeds the cost of maintaining the rules; otherwise write down why not, and revisit at a trigger (team grows, second deployable, a recurring incident).

Follow-up and trap: "So the lab is a strawman?" Partly by design; that is why it states its limits. Trap: winning the argument with a number that the tool cannot support.

Evidence: S07-07, S07-12, `BaselineShapeTest`, `BaselineFlawTest`, ADR-001 and ADR-014, 17 section 8 items 1, 13 and 14.

### Q-50 How do you present results you have not measured?

Analogy: a weather forecast says "70 percent chance of rain", not "it rained". Nobody is cheated, because the label says what kind of statement it is.

Answer: label every number by its kind (PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED) and keep a running list of what exists. For this lab: the code, tests, scripts and documents are GENERATED / NOT EXECUTED: nothing compiled, no test run, no scenario executed, no Maven resolution of Spring Boot 4.0.0, no ArchUnit run on the Mac. The measurement tables are blank by design; the performance document gives formulas, a plan and falsification criteria rather than figures. Then say what you would run first and in which order (verification document: build, plain tests, boundary tests, contract suites, scenarios S07-01 to S07-12, then the benchmark plan), and what each step would prove. Use sentences like "the test is written to prove X, it has not been run" and never "the tests pass". Present predictions with their reasoning (the formula, the assumption), so a reader can challenge them. Protect trust: one unlabelled invented number discredits every other number in the document. Where the unknown is a security decision, say which option is the safest default (for the lab: refuse the unusual configuration at start-up).

Follow-up and trap: "So why should I read it?" Because the structure, the reasoning and the way to verify are valuable even before the numbers exist, and the document says exactly what to check. Trap: dressing an estimate as a result in a slide.

Evidence: [17-VERIFICATION.md](17-VERIFICATION.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [10-TESTING.md](10-TESTING.md).

### Q-51 Orders are stuck `CONFIRMED`: find the cause

Analogy: parcels pile up in one room of the sorting office. You do not shout at the whole office; you ask which conveyor stopped and why, then restart it and check that no parcel was sent twice.

Answer: use the evidence the lab keeps, in order. (1) Classify with `GET /lab/consistency`: `stuckOrders` is informational (a delay); `violations` is a broken invariant. (2) Read `GET /lab/events`: find the first event of a stuck order and the delivery that is `FAILED`; the record names the subscriber and the exception CLASS only (no message by design). (3) Map state to cause: `CONFIRMED` with NO invoice means the billing delivery of `OrderConfirmed` failed; `CONFIRMED` WITH an invoice and shipment means the ORDERING listener failed while the others worked (`ModularBehaviourTest.orderingListenerFailureLeavesTheOrderConfirmedWhileInvoiceAndShipmentExist`); `INVOICED` with no shipment means fulfilment failed (in remote mode: the service on port 20703 down, slow or in `FAIL`, S07-10). (4) Find the root cause, not the symptom: is a failure switch armed (`/lab/info`), is the service reachable, did the configuration change? (5) Remove the cause BEFORE healing: `redeliver-failed` while the listener is still failing changes nothing (Q-19). (6) Check for a cancel in the same window: if the order was cancelled while the subscriber was down, a blind `redeliver-failed` can issue an invoice for a cancelled order (Q-33). Options, safest first: (a) redeliver by hand in causal order (the cancel first), then verify; (b) run `redeliver-failed` only after confirming that no order in the window has a cancel; (c) manual cancel of the stuck orders (releases stock, but loses the sale). (7) Verify: invoice and shipment counts equal the order count, the report is consistent, stock matches. (8) Write the incident review with a timeline, the cause, the detection gap and the follow-ups.

Follow-up and trap: "How would you know in production?" Alert on stuck orders older than a threshold, on failed deliveries, and on consumer lag; the lab has no alerts (17 section 8 item 3). Trap: replaying everything without checking the cancel case.

Evidence: S07-07, S07-08, S07-10, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [08-RUNBOOK.md](08-RUNBOOK.md).

### Worked examples for the senior tier

#### Example S1 - a five-minute pitch with a time budget

Setting: a CTO and two tech leads; you have five minutes to justify the modular monolith for a new commerce product with one team of seven. ILLUSTRATIVE script, the numbers are the PREDICTED ones of Q-12.

| Minutes | Content | One sentence you could say |
|---|---|---|
| 0:00-0:45 | the decision and the criteria | "We need to ship with one team now and keep the option to split later; I judge the options on cost of change, operations and failure isolation." |
| 0:45-1:45 | the structure | "Five modules, a public API and a private internal package per module, events for the reactions: billing, fulfilment, stock commit and status never call back into ordering." |
| 1:45-3:00 | the evidence | "The modular and the baseline app satisfy one contract suite, so they are equivalent for a client; the Coupling tool predicts no area cycle and no internal reference in the modular app against a cycle and about thirteen in the baseline: those are my hand estimates and they must be re-run before we quote them." |
| 3:00-4:00 | the risks | "The bus is in-process: no durability, one lock, and a replay-order hazard we know about (defect 18); consistency across modules is eventual; none of this is measured." |
| 4:00-5:00 | exit criteria and the ask | "We extract a module when a measured scaling or ownership divergence, a failure-isolation need or a security-isolation need appears; the fulfilment module already runs behind a port and as a separate service in the lab, so we know the price. I ask for approval of the boundary rules in the build and for two weeks to verify the numbers." |

Check yourself: did you give options, criteria, evidence, risks, exit criteria and a clear ask? Did every number carry a label? Which question would the sceptic ask first (Q-14, "is it faster?"), and is your answer a measurement plan rather than a claim? Evidence: Q-47, ADR-001, ADR-016.

#### Example S2 - a diagnosis session, three cases

Setting (ILLUSTRATIVE): the lab runs remote mode; an operator says "three orders are stuck". You have three cases; for each, read the observations, state the cause, and pick the first action.

| Case | Observations | Cause (PREDICTED reading) | First action (safest default first) |
|---|---|---|---|
| 1 | 3 orders `CONFIRMED`, 0 invoices, `stuckOrders` 3, `consistent` true; events show billing `FAILED` on each `OrderConfirmed` | billing listener failing (a switch armed or an error in billing) | find the cause, disarm or fix, then `redeliver-failed` after checking for cancels |
| 2 | 3 orders `CONFIRMED`, 3 invoices, 3 shipments, `consistent` false or counts disagree; events show ordering `FAILED` | ordering listener failing: the work exists, the status did not move | fix the ordering listener, then `redeliver-failed`; the state machine moves the order `CONFIRMED -> INVOICED -> SHIPPED` in event order (`orderingFailureHealsInEventOrderThroughInvoicedToShipped`) |
| 3 | 3 orders `INVOICED`, 0 shipments, events show fulfilment `FAILED` (remote mode) | the fulfilment service is down, in `FAIL`, or in `SLOW` beyond the 2000 ms timeout | check the service on port 20703 (its mode and health), set it to `NORMAL`, then `redeliver-failed`: the service is idempotent per order, so a ship whose answer was lost is not repeated |

Discussion questions: which case could be made worse by a blind `redeliver-failed` (any case where a cancel arrived in the window, Q-33)? Which observation distinguishes a delay from a violation (`consistent`)? What would you add in a real system so the operator learns it in minutes (an alert on stuck age and failed deliveries)? Take-away: the same visible symptom (`CONFIRMED`) has three different causes; the event log and the report tell them apart in a minute, which is the real value of keeping the delivery records. Evidence: S07-07, S07-10, [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

## 3. Common mistakes in interviews

| Mistake | Why it hurts | Better |
|---|---|---|
| "Modular means faster" or "slower" | no measurement, no criterion | name the criterion; say the lab predicts noise-level differences locally (Q-14) |
| "ArchUnit guarantees the design" | it checks imports only | say what it cannot see (Q-27) |
| "Idempotent means deduplicated by id" | the id set alone is not enough | two keys: id and state (Q-20) |
| "Events make it asynchronous" | this bus runs on the caller's thread under one lock | say what is synchronous and what is isolated (Q-18, Q-36) |
| "201 means done" | the chain can be partly failed | state `CONFIRMED` after 201 and eventual consistency (Q-13) |
| "Extraction is just moving code" | failure modes, latency, duplication, security surface | list the costs (Q-35) |
| "The lab guard is our security" | it is not authentication | say what it stops and what it does not (Q-30) |
| "The tests pass" (about this lab) | nothing was run | say GENERATED / NOT EXECUTED and what you would run (Q-50) |
| a number without a label | looks measured | PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED |
| replaying every failed delivery blindly | the replay order hazard | check for cancels first (Q-33, Q-51) |

## 4. Closing self-test

Say each answer aloud in under 60 seconds, then compare with the question number. A self-score is yours to give; nothing here was marked by a machine.

| # | Prompt | Where to check |
|---|---|---|
| 1 | Name the five modules and the one thing a module may not touch | Q-01, Q-02 |
| 2 | Give the four events and their order for the standard order | Q-04, B1 |
| 3 | How many deliveries does one standard order cause, and why | B1, Q-18 |
| 4 | What is on hand, reserved and available after a standard order | B1 |
| 5 | Why does a rejected order leave nothing behind | Q-07, B2 |
| 6 | State the two keys of an idempotent consumer and give a failure of each alone | Q-20, I2 |
| 7 | Which state moves are allowed, and what happens to a late event | Q-08, Q-21 |
| 8 | What do the probes prove that the rules alone cannot | Q-10, Q-26 |
| 9 | Name three things ArchUnit cannot see | Q-27 |
| 10 | Say what the Coupling keys measure and one limit | Q-12, Q-28 |
| 11 | Explain recovery from a failed billing listener, step by step | Q-19, I1 |
| 12 | Explain defect 18 with its timeline and one fix | Q-33, A1 |
| 13 | What does the remote call inside the bus lock cost, with the arithmetic | Q-36, A2 |
| 14 | Say why the lab guard is not authentication and what a real deployment adds | Q-30, Q-40 |
| 15 | When would you extract a module, and when not | Q-39, Q-47 |
| 16 | How would you present a result you have not measured | Q-50 |
| 17 | Diagnose three causes of `CONFIRMED` orders | Q-51, S2 |
| 18 | Write the five steps of a new fitness function | Q-43, A3 |

Score: 16-18 answered without notes means you can lead the discussion; 12-15 means re-read the tier of the missed prompts; fewer means start again at Part B and do the worked examples with a pencil. Then run the verification steps of [17-VERIFICATION.md](17-VERIFICATION.md) on the Mac and replace every PREDICTED figure here with a printed one.

