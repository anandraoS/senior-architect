# 22 - Decision defense (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. This document prepares you to defend the key decisions of Week 07 in front of a skeptical reviewer: for each decision the alternatives, the trade-offs, the questions a reviewer would ask with honest answers, the evidence that exists (and the evidence that is missing), and the measurable condition that would reverse the decision. Nothing was run. Every number is COUNTED BY READING (a file or line count of the generated sources), PREDICTED (derived from the code by reading), ILLUSTRATIVE (a worked example), an ASSUMPTION or an ESTIMATE; Coupling numbers are hand estimates and UNVERIFIED until `tools/Coupling.java` has run. Product statements about Spring Modulith, brokers or schema registries are UNVERIFIED. Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 are "verify on the Mac". Known defects are cited as "17 section 8 item N". The shop, the teams and the reviewers are fictional; no secret exists in Week 07.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [13-QUESTIONS.md](13-QUESTIONS.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [adr/README.md](adr/README.md) and the sixteen ADRs (listed with their links in section 4), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14 deployment unit, D-15 state model, D-16 distributed workflow, D-24 migration style).

## 1. Decision register

| ID | Decision | Alternatives rejected | Why (one line) | ADR | Reversal cost |
|---|---|---|---|---|---|
| DD-01 | build a modular monolith AND a deliberately tangled baseline behind the same HTTP contract, and count the difference | modular only; microservices; no baseline | a claim of "less coupled" needs a comparison object and a tool | ADR-001 | low (the baseline is a separate app) |
| DD-02 | enforce module boundaries with hand-written ArchUnit rules (MR1..MR8, 21 rule factories, 7 probe classes) | Spring Modulith; Maven modules; conventions only | Modulith 2.x for Boot 4 could not be verified; rules are explicit and have violation probes | ADR-002 | low |
| DD-03 | a module is a public root package plus a private `internal` package | one package per module with naming rules; Maven module per module; JPMS | simplest convention that a rule can check | ADR-003 | medium (every import) |
| DD-04 | a framework-free shared kernel carrying the published language (sealed events, envelope, ports) | events owned by the publishing module; a schema registry; no shared types | one vocabulary every module can use without depending on another module | ADR-004 | high (every module uses it) |
| DD-05 | synchronous calls only along two API edges (`ordering` to `catalog`, `inventory`); everything else is events | all events; all calls | the caller needs an immediate answer and an invariant for stock; the rest can wait | ADR-005 | high (contract change) |
| DD-06 | an in-process synchronous FIFO bus with isolated delivery, a sticky failure switch and hand redelivery, under one bus-wide lock | a broker now; an asynchronous executor; Spring application events | teaches the semantics without infrastructure; deterministic for tests | ADR-006 | medium (ports stay) |
| DD-07 | idempotent consumers: processed event ids plus state checks, duplicates ignored and counted | trust exactly-once delivery; a global dedup table in the bus | at-least-once is the realistic floor; the consumer owns its correctness | ADR-007 | low |
| DD-08 | an order state machine (`CONFIRMED` to `INVOICED` to `SHIPPED`, `CONFIRMED` to `CANCELLED`); an event that would move backwards is ignored and counted | throw on a late event; last write wins | late and duplicate events are normal | ADR-008 | medium |
| DD-09 | all-or-nothing stock reservation, atomic under one lock; the concurrency invariant checked by a race | per-line reservation with compensation; optimistic versions | simplest correct rule at lab scale | ADR-009 | medium (a database changes the mechanism) |
| DD-10 | extract `fulfilment` behind `FulfilmentPort` with two adapters selected by one property | extract billing; extract nothing; big-bang | one outbound, idempotent, side-effect-isolated module is the cheapest first extraction | ADR-010 | low (configuration) |
| DD-11 | a tolerant reader for the service response, plus a backward-compatible evolution exercise | a strict reader; a schema registry | additive change must not break the consumer | ADR-011 | low |
| DD-12 | bounded timeouts (connect 500 ms, read 2000 ms), no retry, no breaker, recovery by redelivery | retries with backoff now; a breaker now; no timeouts | timeouts first, then policy; recovery must be explicit and visible | ADR-012 | low |
| DD-13 | a lab guard: flag (404), Host check (403), custom header on POST (400); loopback bind enforced at startup | an admin token; no guard; CORS configuration | no secret may exist this week; the guard blunts browser attacks | ADR-013 | low |
| DD-14 | a text-based Coupling tool with named keys; numbers are indicative | a bytecode tool; no metric; a third-party tool | zero dependencies, deterministic, explainable | ADR-014 | low |
| DD-15 | no database; module-private in-memory stores; schema per module is the documented next step | H2, PostgreSQL now | no Docker and no database this week; ownership shown by rules | ADR-015 | high (a database changes everything) |
| DD-16 | stay modular until measured triggers fire; extract by criteria | extract everything; never extract | structure has a cost; extraction has a price | ADR-016 | n/a (a policy) |
| DD-17 | strict JSON on requests, tolerant on responses from a known provider | tolerant everywhere; strict everywhere | strictness at the trust boundary, tolerance inside the contract | ADR-011 and the strict body readers | low |
| DD-18 | the consistency report reads only public APIs and is part of the lab | direct store reads | the composition root may do what a module boundary allows | (platform design) | low |

## 2. Shared numbers used in the defences

All values are COUNTED BY READING, declared in the common brief, or PREDICTED; none is a measurement.

| Quantity | Value | Label |
|---|---|---|
| main source files: modular / baseline / fulfilment service | 70 / 37 / 18 | COUNTED |
| main source lines (with comments and blank lines): modular / baseline / service | 5,087 / 2,904 / 1,331 | COUNTED |
| own declared `@Test` methods: modular / baseline / service | 344 / 56 / 60 | declared, 10-TESTING.md recounts |
| shared contract suites | `OrderTownContract` 60 (run once per OrderTown app), `ShipmentContract` 20 | declared |
| tests run including the suites: modular / baseline / service | 404 / 116 / 80 | declared; PREDICTED to pass, none executed |
| architecture rule factories / probe classes / boundary tests / probe tests | 21 / 7 / 27 / 13 | COUNTED |
| scenarios and assertions | S07-01..S07-12, 713 assertions | per the scenario headers |
| events per successful order / deliveries per event / delivery records per order | 3 / 4 / 12 | PREDICTED from the code |
| the standard order | 2 x P1: subtotal 50000, tax 9000, invoice `INV-000001` total 59000, shipment `SHP-000001`, `TRK-000001`, final `SHIPPED`, stock P1 on hand 3 reserved 0 available 3 | fixture |
| Coupling PREDICTED, modular | about 70 files, `area_edges` 2, `bidirectional_area_pairs` 0, `area_cycles` 0, `fan_out_max` about 3, `cross_area_internal_refs` 0 | PREDICTED, UNVERIFIED |
| Coupling PREDICTED, baseline | about 37 files, `area_edges` about 8, `bidirectional_area_pairs` about 3, `area_cycles` 1, `fan_out_max` about 7, `cross_area_internal_refs` about 13 | PREDICTED, UNVERIFIED |
| change cost, files touched (19 section 8): rule change in one place | 2 vs 2 | PREDICTED |
| change cost: add a field to `OrderConfirmed` | about 9 vs about 3 | PREDICTED |
| change cost: add a subscriber | about 6 vs about 3 | PREDICTED |
| remote client timeouts | connect 500 ms, request (read) 2000 ms, 64 KiB body cap | code |
| bus-lock ceiling 1/H for H = 3 ms, 15 ms, 500 ms, 2000 ms | 333, 66.7, 2, 0.5 orders per second | ILLUSTRATIVE (19 section 6) |

## 3. Competing proposals

Each entry: the proposal, what is right about it, the objection, a quantified or reasoned trade-off, the answer, and the reversal condition.

### 3.1 "Go straight to microservices"

What is right: independent deployment, scaling and failure isolation are real benefits; the industry default is services.

Objection: the criteria are not met. One team, one cadence, no measured bottleneck (15 section "When to extract a module"). The lab's single extraction already shows the price: the service is 18 main files and about 1,331 lines, plus an adapter of about 170 lines, plus a contract suite of 20 tests, plus one more process to start, monitor and deploy, plus three new failure modes (down, slow, changed), plus a redelivery story. For five modules the arithmetic is five of each (ILLUSTRATIVE).

Quantified: each extracted module adds, at minimum, one build pipeline, one data store, one alarm surface and one network hop per synchronous edge. The only synchronous edges are `ordering` to `catalog` and `ordering` to `inventory`: extracting either puts a network call in the hot path of EVERY order (a latency and availability dependency), while extracting `fulfilment` adds a call after the invoice and leaves the order recoverable. No throughput or latency difference between modular and baseline is claimed; the remote mode adds a round trip by construction (PREDICTED direction, blank table in 18 CMP-08).

Answer: start modular, keep the seam ready, extract when a criterion is measured. The decision is cheap to take later and reversible with a configuration switch.

Reversal condition: a measured need for independent release cadence, scaling or failure isolation (ADR-016), with an owner who can carry the operations.

### 3.2 "Use Spring Modulith, not hand-written rules"

What is right: a maintained library with module verification, event publication support (possibly a persistent registry) and documentation generation could save work and give an outbox-like feature.

Objection: Modulith 2.x for Spring Boot 4 could not be resolved or checked on the generation machine (17 section 8 item 9, check C-01): using it would put an unverified dependency under the whole architecture. The hand-written rules are about 260 lines in `ArchitectureRules` that a reviewer can read, they enforce things Modulith does not claim to (MR4 framework-free kernel, MR6 technology confinement, MR8 controller placement), and each has a violation probe.

Quantified: setup cost of the lab's approach: one dependency (ArchUnit 1.4.1, itself UNVERIFIED, C-02), 21 rule factories, 27 boundary tests, 13 probe tests. Setup cost of Modulith: ASSUMPTION, unknown until verified.

Answer: the same boundary checks are written with ArchUnit and the Modulith mapping is documented (18 CMP-01); the choice is recorded with its reversal condition.

Reversal condition: Modulith for the pinned Boot version is verified AND the team needs its event publication registry or generated documentation more than it needs the extra rules; the rules MR4, MR6 and MR8 would stay.

### 3.3 "Use Maven modules (or JPMS) so the compiler enforces the boundaries"

What is right: a compile-time boundary is stronger than a test: a class in another Maven module simply cannot be seen unless the dependency is declared, and a Java module can hide a package entirely.

Objection: the lab's three builds are independent with no shared parent by design, the brief has one source tree per app, and a multi-module build adds poms, versions and a reactor for 70 files. It also does not replace the other rules: the framework-free kernel (MR4), the technology confinement (MR6) and the controller placement (MR8) still need tests; and the `internal` convention inside one module artefact is only a package convention.

Quantified: five modules plus shared plus platform would be seven artefacts for 70 files, about 10 files per artefact (ILLUSTRATIVE), and the cycles that MR2 detects would be impossible by construction (a Maven cycle does not build).

Answer: a package convention checked by tests is the cheapest boundary that works at this size and is a stepping stone: the same layout converts to Maven modules mechanically when the size justifies it.

Reversal condition: boundary violations recur despite the tests, or the team grows past the point where a red test is ignored.

### 3.4 "Use a broker (Kafka or a queue) now"

What is right: it gives durability, retries, parallel consumers, replay and independent deployment of subscribers, and removes the bus lock.

Objection: there is no durable state to keep consistent with it (no database), no Docker in this week, and a broker without an outbox still loses an event between the state change and the publish (17 section 8 item 3). A broker also changes the response contract: the 201 would show `CONFIRMED`, not `SHIPPED` (14 section "The consequence the lab hides"), which is a product decision.

Quantified: one successful order is 3 published events and 12 deliveries; with four subscriptions that is 3 published and 12 consumed messages per order before any retry (ILLUSTRATIVE arithmetic, 14 section "Cost worksheet").

Answer: the ports `EventPublisher` and `EventSubscriber` live in the shared kernel so that the transport can change without touching a module; the in-process bus teaches the semantics (FIFO, isolation, redelivery, idempotency) first.

Reversal condition: a subscriber must run outside the process, or serialising every order is no longer acceptable (19 section "The bus lock and the remote call"), and a database exists for an outbox.

### 3.5 "Give every module its own database now"

What is right: it makes data ownership physical and unlocks extraction.

Objection: Week 07 has no database (ADR-015): ownership is shown by module-private stores and by the rule that nobody uses another module's `internal` package. Adding databases adds Docker, secrets and migrations to a week whose subject is structure.

Quantified: nothing is lost by waiting except durability; the in-memory state is lost on restart (17 section 8 item 2), which the docs say everywhere.

Answer: the next step is documented step by step (21 Part C).

Reversal condition: any requirement for durability or for two replicas that agree.

### 3.6 "Make reservation asynchronous with a saga"

What is right: no synchronous edge from `ordering` to `inventory`, so the order does not depend on inventory's availability.

Objection: the customer must learn `insufficient_stock` (422) in the same request, and a reservation that fails after the order was accepted needs a compensating cancellation; the all-or-nothing rule and the first-failing-line error of the contract would have to be re-expressed. It changes the shared contract and the product promise.

Quantified: synchronous version: 2 declared edges, 1 lock, one atomic check-then-apply; asynchronous: 0 edges, a new state (`PENDING`, which the lab deliberately does not expose), a compensation path and a longer window of inconsistency (ILLUSTRATIVE).

Answer: reservation is the one invariant that needs an immediate, atomic answer; shipping and invoicing do not (18 CMP-06).

Reversal condition: the business accepts "we will confirm availability later" (Week 10 builds the saga).

### 3.7 "Add retries and a circuit breaker to `HttpFulfilmentPort`"

What is right: a transient failure should not leave an order `INVOICED` until a person redelivers.

Objection: retries without bounds multiply load and, inside the bus lock, multiply the time every other order waits (a retry of a 2-second timeout holds the lock for two timeouts): the compounding is worse than the failure (19 section 6). A breaker and a bulkhead are the right companions, and they are Week 09 material. The call is idempotent per `orderId`, which makes a retry safe, not cheap.

Quantified: with lambda = 2 orders per second and H = 2 s the lock is already at utilisation 4; one retry makes H = 4 s and the ceiling 0.25 orders per second (ILLUSTRATIVE arithmetic).

Answer: bound the call first, record the failure, recover by redelivery; add policy after the timeouts are right (ADR-012).

Reversal condition: the remote call is moved out of the critical section and a breaker exists.

### 3.8 "Share the shipment code between the monolith and the service"

What is right: no drift between the two implementations.

Objection: shared code defeats independent deployment: a change to the library forces both to release together, which is the coupling the extraction exists to remove. The duplicated rules (17 section 8 item 11) are caught by the shared contract suite and S07-09, and the parity gaps are listed (items 12 and 24).

Quantified: the service rules are a small module (18 main files in the whole service); the cost of duplicating them is lower than the cost of a shared artefact with its own release process (ASSUMPTION at this size).

Answer: duplicate the rules, share the contract.

Reversal condition: the rules grow beyond what a contract suite can keep aligned, and a versioned shared library with its own release discipline is acceptable.

### 3.9 "The baseline is a strawman"

What is right: it is. It is a deliberately tangled worst case (reach-through repositories, call-back cycles, shared mutable records, one synchronous chain), every flaw marked "BASELINE FLAW" in its class headers and pinned by `BaselineFlawTest` (8 tests) and `BaselineShapeTest` (8 tests), so that the tool and the lab can show the difference.

Objection: it exaggerates the benefit of modularity.

Answer: say so: a well-layered application (the Week 06 layered variant) would score better on every Coupling key than the baseline. The comparison here shows what DRIFT looks like and what the rules prevent, not that a layered design must drift (18 CMP-02).

Reversal condition: reviewers want a fair comparator: add a third app, a disciplined layered one, and measure the three.

### 3.10 "Protect the lab endpoints with a token"

What is right: a Host and header guard is not authentication (17 section 8 item 5).

Objection: a token is a secret, and Week 07 has no secret by rule: introducing one means storing, generating, rotating and never logging it. The lab is a loopback laboratory whose lab surface is off by default; the guard exists to blunt browser cross-origin POSTs and DNS rebinding, not to authenticate people (ADR-013).

Quantified: the guard costs about two checks per lab request; a token adds a secret lifecycle.

Answer: authentication is the first thing to add before any non-loopback use; the app refuses to bind elsewhere precisely so that this week's lab cannot be exposed by accident.

Reversal condition: the lab is ever to run on a shared host: then authentication in front, and probably no lab at all.

### 3.11 "Make the bus asynchronous with an executor and avoid the lock"

What is right: parallel consumers, no request thread blocked on a slow subscriber, no global lock.

Objection: the lab's deterministic, synchronous bus is what lets the 201 show the state reached and what makes every scenario assertion exact; an executor introduces timing into every assertion and changes the response contract (an order would answer `CONFIRMED`). It also does not solve durability.

Answer: the lab chooses determinism; the cost is the serialisation, documented (17 section 8 item 17; 19 section 6).

Reversal condition: the same as for a broker: a measured need for parallelism.

## 4. ADR-by-ADR defence

For each ADR: the decision, the alternatives and their trade-offs, the questions a reviewer would ask with honest answers, and the evidence that exists and is missing. Evidence is always one of: a test or scenario (PREDICTED to pass, none executed), a counted fact, or a stated gap.

### 4.1 [ADR-001](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md): a modular monolith with a measured, tightly coupled baseline

Decision: build the same contract twice and count the difference. Alternatives: modular only (no comparison object, so "less coupled" stays a slogan); microservices (cost and no measurement without a platform); a baseline that is only described (no tool can count a description).

Reviewer asks: "Why write a bad version on purpose?" Because a metric needs a counterexample and because the flaws (reach-through repositories, call-back cycles, shared mutable records, a synchronous chain with no compensation) are pinned by `BaselineFlawTest` so nobody copies them by accident. "How do you know it is less coupled?" The Coupling keys, PREDICTED (hand estimates) and UNVERIFIED until the tool has run; S07-12 asserts only the DIRECTIONS (area cycles 0 versus at least 1, internal references 0 versus at least 1, bidirectional pairs 0 versus at least 1). "What does it cost?" More code: 70 files and 5,087 lines against 37 and 2,904 (COUNTED).

Evidence and gaps: S07-12, `BaselineShapeTest`; gaps: numbers unmeasured, text-based tool (17 section 8 items 1, 13, 14).

### 4.2 [ADR-002](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md): module boundaries with ArchUnit instead of Spring Modulith

Decision and alternatives: section 3.2 and 3.3. Reviewer asks: "Does ArchUnit see everything?" No: static class-file dependencies only; reflection, bean-name wiring, event payloads by string and proxies are invisible (17 section 8 item 6). "What if a rule selects nothing?" The guard tests assert each selection is non-empty (6 guard tests in `ModuleBoundaryTest`); ArchUnit 1.4.1's own behaviour on empty selections is UNVERIFIED (C-02, 17 section 8 item 7). "Why 21 rule factories and not one rule?" Each has a different reason: MR1 forbids internals but not use of another module's PUBLIC API, so a catalog class calling the ordering API passes MR1 and is caught by MR3 and MR2 (`mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi` pins the distinction). "How do you know a rule can fail?" 7 probe classes live only in `src/test/java` and each makes its rule throw (13 probe tests).

Evidence and gaps: S07-05 asserts the classes run green with minimum counts (not the exact declared counts, which 10-TESTING.md recounts); the ArchUnit API names are UNVERIFIED.

### 4.3 [ADR-003](adr/ADR-003-module-public-api-and-internal-package-convention.md): the public API root package and the private `internal` package

Decision: the root package of a module is its API (interfaces, view and command records, exceptions; no Spring annotations); `internal` is private and holds the implementation, the store, the subscriber and the controller (`internal.web`). Alternatives: naming conventions inside one package; a Maven module per module; Java modules.

Reviewer asks: "A public package means anything can use it, so what is protected?" Only implementation: callers can use the API along declared edges, which MR3 limits. "Do view records leak?" They are the published shape and must be treated as a contract; MR5 stops them mentioning internal types. "Why do controllers live in `internal.web`?" The web stack is an implementation detail of the module (MR8).

Evidence: MR1, MR3, MR5, MR8 and their probes; gap: nothing stops an API type growing a framework annotation except review (MR4 covers only the shared kernel).

### 4.4 [ADR-004](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md): the shared kernel and the published language

Decision: `shared` carries `ErrorKind`, `DomainException`, `StockLine`, the sealed `DomainEvent` types, `EventEnvelope`, the ports `EventPublisher` and `EventSubscriber`, `Resettable`, `Fixture`; framework-free (MR4) and dependent on no module (MR3 for shared). Alternatives: events owned by each publisher (every subscriber would depend on the publisher: the cycle the lab avoids); a schema registry (infrastructure this week does not have); no shared types (stringly typed events).

Reviewer asks: "Is a shared kernel not coupling?" Yes, deliberately minimal: it is the one dependency everyone is allowed. "What stops it growing?" The change protocol (15 section "Governing the published language"), two-squad review, and the rule that it stays framework-free. "Why a sealed interface?" The set of event types is closed: a switch without a default fails to compile when a type is added; the subscribers use a `default` branch on purpose so that a new event type is ignored until a module opts in. "`shared.web` uses Spring and Jackson: is that not a violation?" It is the documented exception (17 section 8 item 25) and MR4 exempts exactly that package.

### 4.5 [ADR-005](adr/ADR-005-synchronous-module-calls-versus-domain-events.md): synchronous module calls versus domain events

Decision: two synchronous edges (`ordering` to `catalog` for product and price, `ordering` to `inventory` for the reservation); every other cooperation is an event. Section 3.6 and 18 CMP-06 give the trade-offs. Reviewer asks: "What if inventory is down?" The reservation throws, the order fails (an unexpected exception becomes 500 `internal_error`): a synchronous dependency is a failure dependency. "Why may only ordering call?" It orchestrates the order; letting other modules call each other recreates the baseline's tangle (MR3). Evidence: `OrderServicePlainTest` with fakes, S07-03; gap: no scenario kills inventory.

### 4.6 [ADR-006](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md): the in-process bus

Decision: FIFO queue drained by the calling thread under one bus-wide lock, subscribers sorted by name, each delivery isolated and recorded, a sticky failure switch, hand redelivery, a log of at most 1000 envelopes. Alternatives: a broker (3.4); an executor (3.11); Spring application events (hides the isolation and the log).

Reviewer asks: "Why under one lock?" Determinism: two requests never interleave deliveries and a re-entrant publish cannot deadlock; the cost is that every order is serialised (17 section 8 item 17; 19 section 6). "What if a subscriber throws an `Error`?" The bus catches `RuntimeException` only; an `Error` abandons the loop and the queue is cleared on leaving it (a code comment says so), so events still queued are not delivered; PREDICTED by reading, not tested, and consistent with item 3 (no persistence of undelivered events). "Is redelivery ordered?" Not causally (item 18, INC-02). "Is the event log durable?" No: 1000 envelopes in memory.

Evidence: `InProcessEventBusPlainTest`, `EventLogPlainTest`, `FailureSwitchPlainTest`, S07-07; gaps: no concurrency scenario for the lock, failed deliveries are not logged (20 section 6).

### 4.7 [ADR-007](adr/ADR-007-idempotent-consumers-and-duplicate-events.md): idempotent consumers

Decision: every subscriber remembers processed event ids and also lets the state of the order or the reservation decide; a duplicate is ignored and counted. Alternatives: rely on exactly-once delivery (does not exist in general); a global dedup table in the bus (would hide the consumer's own correctness and would not catch a late, different event).

Reviewer asks: "Why two keys?" The event id catches an exact duplicate; the state check catches a late or different event for an order that already moved on. "Do the sets grow forever?" Yes: no eviction (19 section 10); in a durable design the processed row is written in the effect's transaction and expires by policy. "Is marking uniform?" No: some subscribers mark before the effect, some after (20 section 6 item 5; 17 section 8 item 23 for billing).

Evidence: S07-06, the plain tests of each subscriber; gap: no concurrent duplicate delivery test.

### 4.8 [ADR-008](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md): the order state machine and ignored late events

Decision: `OrderStatus.canMoveTo` is the one rule table (`CONFIRMED` to `INVOICED`, `CONFIRMED` to `CANCELLED`, `INVOICED` to `SHIPPED`; `SHIPPED` and `CANCELLED` terminal); an event that would move an order backwards or out of `CANCELLED` is ignored and counted. Alternatives: throw (the exception becomes a failed delivery that retries forever); last write wins (corrupts state).

Reviewer asks: "Silent ignoring hides bugs." The counter `duplicateEventsIgnored` and the consistency invariants are the signal; ignoring is visible, not silent. "Why can you not cancel an `INVOICED` order?" The lifecycle says only `CONFIRMED` may be cancelled (409 `invalid_transition`): a product rule, and an `INVOICED` order would need a void invoice the lab does not have. Evidence: `OrderStatusPlainTest`, `OrderPlainTest`, S07-04 and S07-08; gap: defect 18.

### 4.9 [ADR-009](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md): all-or-nothing reservation and the concurrency invariant

Decision: `InMemoryInventory.reserve` checks every line under one lock (counting a product that appears twice in the same call) and applies all or nothing; reservations are stored by order id with a state so reserve, commit and release are idempotent. Alternatives: reserve line by line with compensation; optimistic versions.

Reviewer asks: "One lock does not scale." Correct (item 17); it is the simplest correct rule at lab scale and the invariant `0 <= reserved <= onHand` is checkable. "Would this survive a database?" Not as written: with a database the check-then-apply becomes a conditional update or a row lock, and Week 03 teaches that. "How do you know there is no overselling?" S07-03: 10 parallel orders for the single P2 unit give exactly one 201 and nine 422, stock never below 0, on both apps; PREDICTED, not run.

### 4.10 [ADR-010](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md): extraction of fulfilment behind `FulfilmentPort`

Decision: one outbound port with a local and a remote adapter chosen by one property; the service has its own copy of the rules. Alternatives: extract billing (it is event-only and would also work); extract nothing; share code. Reviewer asks: "Why fulfilment first?" One outbound edge, idempotent per `orderId`, no other module calls it, and its failure leaves the order recoverable. "What changed in the subscriber?" Nothing: that is the evidence the seam is real. "Are the two adapters equivalent?" On common cases (S07-09); known gaps: the in-process port is not covered by `ShipmentContract` (item 12) and differs on a repeated `orderId` with different lines (item 24).

### 4.11 [ADR-011](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md): tolerant reader and backward-compatible evolution

Decision: the remote client requires five string fields and ignores unknown ones; the service's `EVOLVED` mode adds a field to prove it. Alternatives: a strict reader (breaks on every addition); a registry (infrastructure). Reviewer asks: "Does tolerance hide drift?" For meaning, yes (a field that changes meaning is invisible); for shape, no: a missing or non-string required field is a failed delivery (INC-10). "Why strict on requests then?" At the trust boundary strictness protects the service; between a known provider and its consumer tolerance protects evolution. Evidence: S07-11, `ModularRemoteModeTest`; gap: one consumer only (18 CMP-05).

### 4.12 [ADR-012](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md): timeouts, failure and recovery by redelivery

Decision: connect 500 ms and request 2000 ms, no retry, no breaker; any failure becomes `FulfilmentUnavailableException`, a `FAILED` delivery; recovery by `redeliver-failed`; the service is idempotent so a redelivery is a replay. Alternatives: retries now (3.7); no timeouts (a hung service hangs orders). Reviewer asks: "Why 500 and 2000?" Lab defaults, ASSUMPTIONS not tuned, accepted range 100..10000 ms. "What if the service completes after the client gave up?" The redelivery gets 200 with `Idempotent-Replay: true` and the same shipment id (S07-10). "Is the timeout really bounded?" The request timeout bounds the wait for the response, not a slow body, and the 64 KiB cap is checked after buffering (17 section 8 item 22). "What about concurrency?" The remote call sits inside the bus lock: INC-04.

### 4.13 [ADR-013](adr/ADR-013-lab-guard-host-header-and-custom-header.md): the lab guard

Decision: flag (404, checked first so existence is not revealed), Host equal to `127.0.0.1:<port>` or `localhost:<port>` (403), custom header on POST (400), loopback bind refused otherwise at startup; no CORS configuration. Alternatives: a token (3.10); no guard; permissive CORS. Reviewer asks: "Is this security?" No: it raises the bar against a browser on the same machine and DNS rebinding; it is not authentication (17 section 8 item 5). "Why check Host on GET?" A rebinding page could otherwise read lab data. "Why is the header required only on POST?" Those are the state-changing lab endpoints; a future other mutating method would need the check added (20 section 6). Evidence: S07-02, S07-12, `LabGuardPlainTest`.

### 4.14 [ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md): the Coupling tool and its limits

Decision: a single-file JDK program that strips comments and strings, reads imports and same-package simple names, assigns areas by package or by class-name keywords, and prints named keys; reference metrics use main sources only. Alternatives: bytecode analysis (heavier); no metric; a third-party tool. Reviewer asks: "Can it be gamed?" Yes: a baseline class named without a keyword is area `other` and drops out of the edge count. "Why exclude tests from reference metrics?" The probe classes violate the rules on purpose and would otherwise show up as coupling. "Are the numbers right?" Hand estimates until run; the tool is text-based (17 section 8 item 14). Evidence: S07-12 asserts directions only.

### 4.15 [ADR-015](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md): no database

Decision: module-private in-memory stores; schema per module as the documented next step (21 Part C). Alternatives: an embedded database (hides the real locking and isolation questions); PostgreSQL now (needs Docker and secrets). Reviewer asks: "Is in-memory ownership real ownership?" It shows the rule, not the physics: nothing prevents two modules sharing a table because there are no tables. "What do you lose?" Durability, transactions, restart safety (17 section 8 item 2, risk R9 of 15). Evidence: the module rules and the stores' encapsulation (MR1).

### 4.16 [ADR-016](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md): when to stay modular and when to extract

Decision: stay modular until a measured trigger fires; extract by the criteria table (15 section "When to extract a module"); one extraction at a time. Alternatives: extract everything; never extract. Reviewer asks: "What is your trigger?" Independent release cadence, independent scaling, failure isolation, a different runtime or compliance need, each measured; "it might scale" is not a trigger. "Who decides?" The architect of record with the module owners and an ADR. "What is the exit?" The in-process adapter is deleted at an agreed date or kept as a test double. Evidence: the extraction exercise (S07-09..S07-11); gap: no measured trigger exists in the lab, the thresholds are ASSUMPTIONS.

## 5. Stakeholder question bank

| Asked by | Question | Short honest answer | Where the detail is |
|---|---|---|---|
| Product owner | Why does the customer sometimes see `CONFIRMED` after a 201? | A downstream subscriber failed; the order is recoverable by redelivery; the alternative is failing the order whenever billing fails | 20 INC-01 |
| Product owner | Can a customer be invoiced for an order they cancelled? | Yes, in one recovery path (known defect 18, OPEN); the consistency report flags it; a real system needs ordering, versions or a void | 20 INC-02 |
| Product owner | Why do order ids have gaps? | A rejected order for lack of stock burns an id in the modular app; ids are unique, not gapless | 20 INC-09 |
| CTO | Why not microservices? | The criteria are not met and no measurement says otherwise; the seam is ready and extraction is a configuration switch | 3.1, 15 section 6 |
| CTO | Is the modular app faster? | Not claimed and not measured; the remote mode adds a round trip by construction | 18 CMP-08 |
| Finance | What does the structure cost? | More code (5,087 vs 2,904 lines); a rule set and probes; people-time units, no prices | 19 sections 3 and 8 |
| SRE | How do I see what is stuck? | `stuckOrders`, `GET /lab/events`; in production an age metric and dead-letter depth | 20 section 1 |
| SRE | What do I do first in an incident? | Do not restart (state is in memory), capture the outputs, then triage | 20 section 2 |
| Security | Is the lab surface safe? | Default off; guarded by Host and header; loopback only; not authentication; no secret exists | 4.13, 12-SECURITY.md |
| Security | What if someone exposes it? | The app refuses to bind to anything but 127.0.0.1; any other use needs authentication first | 20 INC-08 |
| Architect | What can ArchUnit not see? | Reflection, wiring by name, event payloads by string, proxies | 4.2 |
| Architect | What if two consumers need a provider field? | Additive change is safe; consumer-driven contracts or a registry when consumers multiply | 18 CMP-05 |
| Engineer | Where do I put this change? | Whose data is it? Module internal, public API, or an event field through the change protocol | 15 section 7 |
| Engineer | Why can I not call billing from ordering? | MR3: the declared edges are the architecture; use an event | 4.5 |
| New hire | What do I read first? | The module map, the shared kernel events, then one module (about 21 files at most) | 19 section 8.6 |
| Auditor | Show me the controls | Rule factories MR1..MR8, the probes, the contract suites, the consistency report, the scenarios; none executed in this document set | 17-VERIFICATION.md |

## 6. Cost and complexity summary (COUNTED or ILLUSTRATIVE)

| Item | Baseline | Modular | Modular plus extracted service |
|---|---|---|---|
| main files / lines | 37 / 2,904 | 70 / 5,087 | 88 / 6,418 (70 + 18 files; 5,087 + 1,331 lines) |
| own tests / tests run with the shared suites | 56 / 116 | 344 / 404 | 404 / 484 (344 + 60; 404 + 80) |
| processes to run | 1 | 1 | 2 |
| declared module edges | not applicable (tangled) | 2 synchronous API edges, 4 event subscribers | the same, plus one network edge |
| rule-checked boundaries | none | 21 rule factories | the same, plus the contract between processes |
| new failure modes | injected failures give 500 `order_failed` | `FAILED` delivery, stuck order, defect 18 | the same, plus down, slow, changed |
| operational surface | health, lab (optional) | health, lab (optional), consistency report | the same, plus a service health and lab |
| data durability | none | none | none (both in memory) |

The totals in the last column are the SUM of the two apps' counts (COUNTED or declared); "tests run" adds the 20-test `ShipmentContract` suite to the service's own 60 and the 60-test `OrderTownContract` to the modular app, as in the declared figures.

## 7. Reversal conditions (measurable; every threshold is an ASSUMPTION to replace)

| Decision | Reverse or revisit when | Measured by |
|---|---|---|
| DD-01 modular plus baseline | reviewers judge the baseline unrepresentative | add a disciplined layered comparator and compare three |
| DD-02 ArchUnit rules | Modulith for the pinned Boot version is verified and its registry is needed | a verification record in 17-VERIFICATION.md and a spike |
| DD-03 package convention | violations recur despite the tests | pull requests that touch an `internal` package of another module |
| DD-04 shared kernel | the kernel receives more than a few changes per month, or acquires a framework dependency | change count; MR4 failures |
| DD-05 two synchronous edges | a third edge is repeatedly requested, or inventory availability hurts the order success rate | edge requests; order failure causes |
| DD-06 in-process bus | a subscriber must live outside the process, or the lock shows in latency | subscriber requests; latency percentile near the sum of handler times |
| DD-07 idempotent consumers | never reversed; the storage of the processed set changes (a table with expiry) | memory growth of the sets |
| DD-09 single-lock reservation | contention shows, or a database exists | lock wait; a database in the design |
| DD-10 extraction of fulfilment | the remote mode causes more stuck orders than it saves in release friction | stuck-order age; release count |
| DD-12 no retry, no breaker | stuck orders after transient failures cost more than the retry design | transient failure rate; INVOICED age |
| DD-13 lab guard | the lab is to run on any shared host | deployment plans: then authentication in front, probably no lab |
| DD-15 no database | any durability or multi-replica requirement | requirements |
| DD-16 stay modular | a criterion of 15 section 6 is met with evidence | the criteria table |

## 8. Honest gaps: where the defence is thin

1. Nothing was run. Every test, scenario, Coupling number and latency statement is PREDICTED or declared, never measured; the blank tables are the proof of work still to do (17-VERIFICATION.md).
2. The comparison object is deliberately bad (3.9): the measured difference overstates the benefit of modularity against a disciplined layered app.
3. The whole shop is tiny: five modules of a few classes each cost more structure than they save at this size (17 section 8 item 1).
4. All state is in memory: durability, transactions and replicas are not shown (items 2 and 3 of 17 section 8).
5. The architecture tests see only static class-file dependencies, and ArchUnit 1.4.1 behaviour on empty selections and API names is UNVERIFIED (items 6, 7; C-02).
6. The Boot 4.0.0, Spring 7, Jackson 3, Tomcat 11 behaviour of the startup check, the strict JSON reading and the lab guard is UNVERIFIED (item 9, C-01).
7. The remote client has no retry, no breaker, and its timeouts bound only the wait for the response (items 10, 22).
8. Redelivery is not causally ordered (item 18, OPEN): an invoice can be issued for a cancelled order through the recovery path.
9. The two implementations of the shipment port differ on one input and share no contract suite (items 12 and 24).
10. The modular app and the baseline differ on the id after a rejection and on failure behaviour, neither of which the shared contract asserts (items 16, 19).
11. The consistency report is a snapshot that can show a transient mismatch (item 20).
12. Defects and doubts found while writing documents 14, 15, 18 to 22 (not in 17 section 8 at the time of writing): see 8.1.

### 8.1 Defects and doubts found while writing this document set (reported, not fixed)

1. Failed deliveries are not logged and the failed-delivery record carries only an exception class name, so the three fulfilment failure causes (down, slow, changed contract) look identical in `GET /lab/events` (20 section 6 item 1).
2. The remote call runs inside the bus-wide lock: a slow service stalls every other order and cancel for up to the read timeout each (20 INC-04; 19 section 6); no test or scenario exercises concurrent orders against a slow service.
3. The lab guard requires the custom header only for the method `POST`.
4. `POST /api/v1/orders` has no idempotency key; a retry after an unknown outcome creates a second order.
5. Event ids are marked processed at different moments in different subscribers (billing and the remember and cancel steps of fulfilment mark first; ordering, inventory and fulfilment's shipping step mark after the effect), and this is recorded nowhere as a rule.
6. Subscribers' processed-id sets and the stores have no eviction found while reading (19 section 10); only the `EventLog` is bounded (1000), so `redeliver?eventId=` for an older event answers 404 `event_not_found`.
7. Scenario S07-05 asserts documented ASSUMED minimum test counts (at least 8 for `ModuleBoundaryTest` and at least 7 for `ModuleBoundaryViolationProbeTest`) that are lower than the declared counts (27 and 13); a deletion of many tests would not fail that scenario (it asserts minima, not the exact counts).

## 9. Reversal cost ordering (cheapest first)

1. The Coupling tool and its keys (a file, no dependents).
2. The lab guard and the startup checks (configuration and one filter).
3. The remote adapter choice (`ordertown.fulfilment.mode`, one restart).
4. Timeouts and retry policy (one class).
5. Idempotency and state machine rules (inside each module).
6. The rule set MR1..MR8 (tests only).
7. The package convention (every import, mechanical).
8. The synchronous edges and the response contract (contract change, product decision).
9. The shared kernel and the event vocabulary (every module, plus any external consumer).
10. No-database (durability changes every module's store and transaction story).

## 10. Hostile question rehearsal

1. "Your modular app has nearly twice the code of the baseline. Why is that better?" It is not claimed to be better on size. It has countable, rule-checked dependencies and recoverable failures; at this size that is a cost, which the docs say.
2. "You did not run anything." Correct, and every table says so; the commands and expected results are written so that the Mac can check them, and the blank tables are where the evidence goes.
3. "ArchUnit cannot see reflection, so your boundaries are fiction." They are enforced for static dependencies, which is how most violations happen; the limit is documented (item 6) and review covers the rest.
4. "Defect 18 is a bug. Why is it OPEN?" Its cure is a design decision (per-order versions or ordering, or a void), not a one-line fix; the scenario S07-08 Part B and a pinned test document the hazard so that nobody mistakes the recovery path for safe, and the cure is the exercise.
5. "A synchronous bus under one lock is not event-driven architecture." It is the semantics (isolation, redelivery, idempotency) without the infrastructure; the lock's price is stated and quantified in 19.
6. "The remote client has no retry. A transient blip leaves orders `INVOICED`." Yes, recoverably, visibly and bounded; adding retries inside the lock would make a slow dependency worse (3.7).
7. "Why is the guard header only on POST?" Because the lab's state-changing endpoints are POSTs; the doubt is recorded (8.1 item 3).
8. "The tolerant reader will hide a breaking change." Not a shape change: required fields fail loudly; a change of meaning is invisible, which only a contract test on meaning can catch.
9. "Why duplicate the shipment rules in the service?" Shared code defeats independent deployment; the cost is drift, caught by the shared contract and S07-09, and the gaps are listed (3.8).
10. "Show me one number that proves the modular design helps." There is none yet: the PREDICTED Coupling directions are the first measurement to take on the Mac; until then the claim is a prediction with a stated way to be wrong.

## 11. Preparing your own defence

1. Pick one decision from the register and write its four lines: question, options, criterion, reversal condition (15 section 7.1).
2. For that decision list the evidence that exists (test, scenario, count), the evidence that is missing, and the label of each number you will quote.
3. Say aloud the strongest objection first, then your answer, then the condition under which you would change your mind.
4. Never quote a throughput or latency difference between modular and baseline; never say "passed" for anything in this week until the Mac has run it.
5. Keep the numbers of section 2 at hand: 70 versus 37 files, 21 rule factories, 7 probe classes, 3 events and 12 deliveries per order, the 500 ms and 2000 ms timeouts, and the ceiling 1/H.


