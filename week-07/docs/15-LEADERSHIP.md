# 15 - Technical leadership (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. This document turns the Week 07 laboratory (a modular monolith with five rule-checked modules, an in-process event bus, a measured tightly coupled baseline and one module extracted behind `FulfilmentPort`) into leadership material: team topology, ownership, when to extract, how to introduce and defend boundary rules, how to communicate an architecture decision, delegation, estimation, review and incident communication. Nothing was run. The team, the shop, the people and every number of effort, time or cost below are FICTIONAL and labelled ILLUSTRATIVE or ASSUMPTION; PREDICTED means derived from the code by reading; nothing is a benchmark, a staffing recommendation or a promise. Commands or behaviour that depend on macOS, Maven resolution, ArchUnit 1.4.1, Spring Boot 4.0.0, Spring 7, Tomcat 11 or Jackson 3 are "verify on the Mac". Known defects are cited as "17 section 8 item N". The shop is invented (products P1 "Notebook" and P2 "Desk Lamp", customer `C-100`); no secret exists in Week 07.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [13-QUESTIONS.md](13-QUESTIONS.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [adr/ADR-003-module-public-api-and-internal-package-convention.md](adr/ADR-003-module-public-api-and-internal-package-convention.md), [adr/ADR-004-shared-kernel-and-the-published-language-of-events.md](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md), [adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [adr/ADR-014-coupling-tool-metrics-and-their-limits.md](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).

## 1. The cast and what each person needs

| Person (fictional) | Role | What they need from the architecture | The honest answer the lab supports |
|---|---|---|---|
| Meera | Product owner of the shop | a feature date, a clear reason for a refactor with no new feature, and an answer to "will the customer see a wrong status?" | the boundaries make the next feature cheaper to place and cheaper to test; the 201 shows the state AFTER delivery in the lab, but any broker would first show `CONFIRMED` (14 section "The consequence the lab hides") |
| Arjun | Engineering manager | how many people can work in parallel without blocking each other, and what to put in review | module ownership (section 3) and fitness functions (section 5) are the parallelism mechanism; the lab proves the rules fail when violated (S07-05), not that velocity improves |
| Kavya | Staff engineer, the architect of record | rules that survive without her, and decisions that can be reversed | ADRs with reversal conditions, rule-checked boundaries, one extraction exercise that shows the seam works |
| Ravi | New engineer in week 2 | where to put a change and what must never be imported | the module map, the public API versus `internal` convention, the architecture test that tells him in seconds |
| Sana | SRE | what fails, how it looks, how to recover | INC-01..INC-10 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md); `GET /lab/consistency`, `GET /lab/events`, `stuckOrders` |
| Imran | Security engineer | the lab surface closed by default and guarded when open | `ordertown.lab.enabled=false` gives 404; Host and `X-OrderTown-Lab: 1` guard; no authentication anywhere (17 section 8 item 5) |
| Divya | CTO | whether to split into microservices | a measured baseline, a measured modular app, one extraction with its overhead listed; no throughput claim; ADR-016 gives the criteria |
| Lena | Finance partner | cost of the structure | people-time and infrastructure units, no prices (19 sections "Cost model structure" and "People capacity") |

## 2. What is a rule, what is a convention, what is a judgment

| Kind | Example in Week 07 | Enforced by | Who may change it |
|---|---|---|---|
| Rule (machine-checked, build fails) | no class outside module `m` uses `m.internal..` (MR1); no cycle between top-level slices (MR2); only the declared module edges (MR3); the shared kernel is framework-free outside `shared.web` (MR4); API types never mention internal types (MR5); `java.net.http` only in `fulfilment.internal.remote` (MR6); modules never use `platform` (MR7); controllers live in `internal.web` or `platform.web` (MR8) | `ArchitectureRules` called from `ModuleBoundaryTest` (27 tests), proven able to fail by `ModuleBoundaryViolationProbeTest` (13 tests, 7 probe classes) | the owners of the rule through a pull request that cites an ADR; never "to make the build green" |
| Contract (black-box, build fails) | the HTTP contract: statuses, error codes, field order, order of checks | `OrderTownContract` (60 tests, run once per OrderTown app), `ShipmentContract` (20 tests, against the service) | the product owner plus the module owner; a change is a versioned contract change (see section 7) |
| Convention (reviewed, not machine-checked) | a subscriber decides, and writes down, when an event id counts as processed (the code is not uniform: ordering, inventory and the shipping step of fulfilment mark it only after the effect was applied, so an early event can still take effect on redelivery; billing and the remember and cancel steps of fulfilment mark it first, and billing also before it publishes, 17 section 8 item 23); every subscriber ignores the types it does not handle; no `Instant.now()` in business code, use the injected `Clock`; event types are immutable records | code review and the checklist of section 9 | the team, by agreement |
| Judgment | whether a new capability is a module, a part of an existing module, or an extraction candidate; how many events is too many | the architect of record, with an ADR | the architect with the module owners |

A rule worth having is one that has a violation probe: a rule that nobody has seen fail can silently check nothing (Week 06 review finding; guard tests in `ModuleBoundaryTest` assert every rule judges a non-empty selection, and behaviour of ArchUnit 1.4.1 on empty selections is UNVERIFIED, check C-02).

## 3. Team topology and ownership

### 3.1 Topology by team size (ILLUSTRATIVE; every threshold is an ASSUMPTION)

| Team size | Topology | What the architecture must provide | First thing that breaks |
|---|---|---|---|
| 1 to 6 engineers, one team | one team owns the whole monolith; modules are a thinking and testing structure, rules guard the discipline | a module map in the README, the architecture test in the default `mvn test`, a review checklist | the shortcut taken "just this once" in a hurry (INC-05) |
| 6 to 15, two or three stream-aligned teams | each team owns whole modules end to end (code, tests, events it publishes); a thin platform group owns `platform` and `shared` | CODEOWNERS per module package, a change protocol for `shared` (section 4), contract tests as the handshake | a pull request that edits two teams' modules; `shared` becoming a queue of requests |
| 15 to 40, several teams | modules with a stable public API and different release pressure start moving to services; teams keep the same ownership lines | extraction criteria (section 6), contract tests in both directions, an event schema process | cross-team coordination on a release; one noisy module blocking the release train |
| above 40 | independent services, a platform team, an architecture forum | everything of Week 09 and Week 24 | the cost of the network and of governance, not the code |

The relationship is Conway's observation applied on purpose: boundaries in the code are cheap to draw and expensive to move, so they are drawn where ownership will fall. Each module in Week 07 already has one owner-shaped surface: one public API, one subscriber, one store.

### 3.2 Module ownership table (ILLUSTRATIVE team of three squads)

| Package | Owner role | Public surface the owner promises | Never owned by | Typical changes |
|---|---|---|---|---|
| `catalog` | Catalog squad | `CatalogApi`, `ProductView` | Ordering squad | add a product attribute; change a price |
| `inventory` | Fulfilment squad (stock and shipping share a warehouse concern) | `InventoryApi`, `StockView`; the all-or-nothing reservation rule | Ordering squad | add a reservation rule; a reservation expiry |
| `ordering` | Order squad | `OrderingApi`, `OrderView`, `PlaceOrderCommand`; the order state machine | any other module | a new order state, a new validation |
| `billing` | Order squad | `BillingApi`, `InvoiceView`; the tax rule | Fulfilment squad | tax change, a void invoice |
| `fulfilment` | Fulfilment squad | `FulfilmentPort`, `FulfilmentApi`, `ShipmentView`; the idempotency rule per `orderId` | Order squad | a second carrier, the extraction |
| `shared` | Platform group (everybody reviews) | the sealed `DomainEvent` types, `EventEnvelope`, `EventPublisher`, `EventSubscriber`, `StockLine`, `DomainException`, `Fixture` | any single squad | rare; every change is a published-language change |
| `platform` | Platform group | `InProcessEventBus`, `EventLog`, `FailureSwitch`, `ApiExceptionHandler`, `LabGuardFilter`, `LabController`, `ConsistencyReport`, `StartupChecks` | feature squads | bus behaviour, startup checks, lab tooling |
| `contract/` | the squad of the contract's side (order contract: Order squad; shipment contract: Fulfilment squad) with the product owner | `OrderTownContract`, `ShipmentContract` | whoever is in a hurry to go green | a deliberate, versioned contract change |

Squads are an ILLUSTRATIVE assumption. The lab has one author. The point of the table is that "who is allowed to change this" has an answer for every package, and the architecture test makes "who may call this" an enforced answer.

### 3.3 CODEOWNERS sketch (ILLUSTRATIVE; not part of the lab, the folder names are real)

```text
# ILLUSTRATIVE: path pattern, then owners (teams are fictional)
/apps/modular/src/main/java/com/senior/ordertown/catalog/      @shop/catalog-squad
/apps/modular/src/main/java/com/senior/ordertown/inventory/    @shop/fulfilment-squad
/apps/modular/src/main/java/com/senior/ordertown/ordering/     @shop/order-squad
/apps/modular/src/main/java/com/senior/ordertown/billing/      @shop/order-squad
/apps/modular/src/main/java/com/senior/ordertown/fulfilment/   @shop/fulfilment-squad
/apps/modular/src/main/java/com/senior/ordertown/shared/       @shop/platform-group @shop/order-squad @shop/fulfilment-squad
/apps/modular/src/main/java/com/senior/ordertown/platform/     @shop/platform-group
/apps/modular/src/test/java/com/senior/ordertown/architecture/ @shop/platform-group
/contract/                                                     @shop/order-squad @shop/fulfilment-squad
/docs/adr/                                                     @shop/architects
```

## 4. Governing the published language (the shared kernel)

The event records in `shared` are the one thing every module may depend on, which makes them the highest-leverage and highest-risk file set of the repository (ADR-004; MR3 for `shared` and MR4 keep the kernel dependency-free). Rules of the road, ILLUSTRATIVE:

1. A new event type is a new record added to the `permits` list of `DomainEvent`. Because the interface is sealed, a `switch` over events WITHOUT a default branch fails to compile when a type is added; the subscribers use `default -> {}` on purpose ("not my business"), so a new event type is safe by default and each interested module opts in with a new `case`. The price of that choice is that the compiler does not point at the modules that should react: say so in the pull request.
2. A new field on an existing record is a source-incompatible change inside the monolith (every constructor call changes) but a backward-compatible change for a tolerant reader across a process boundary (ADR-011). Decide which world the event lives in before you add the field.
3. A removed or renamed field is a breaking change: run the expand-then-contract steps of [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).
4. A pull request that touches `shared` needs a review from at least two owning squads (CODEOWNERS above), a note in the PR description that names the events and fields, and a line in the ADR log if the meaning of an event changes.
5. Events carry facts ("the order was confirmed with these lines"), not commands ("issue an invoice"), so that a subscriber can be added without the publisher knowing (ADR-005).
6. The envelope (`eventId`, `occurredAt`, payload) is the idempotency key carrier: never reuse an `eventId`, never reorder ids; the lab's `EVT-` sequence restarts only on a lab reset.

## 5. Fitness functions in CI

A fitness function is an automated check of an architectural property. Week 07 already contains six; the table says what each one guards and what it cannot see.

| ID | Property | Mechanism | Command (working directory `week-07`; verify on the Mac) | Blind spot |
|---|---|---|---|---|
| FF-01 | module boundaries hold | `ModuleBoundaryTest` (27 tests: 6 guard tests plus one test per each of the 21 rule factories) | `mvn -f apps/modular/pom.xml test -Dtest=ModuleBoundaryTest` | static class-file dependencies only: reflection, bean-name wiring, event payloads by string (17 section 8 item 6) |
| FF-02 | the rules can still fail | `ModuleBoundaryViolationProbeTest` (13 tests; probes live only in `src/test/java`) | `mvn -f apps/modular/pom.xml test -Dtest=ModuleBoundaryViolationProbeTest` | a rule can be weakened in a way no probe exercises (17 section 8 item 7) |
| FF-03 | the contract holds on both apps | `OrderTownContract` through `ModularContractTest` and `BaselineContractTest`; `ShipmentContract` through `ServiceContractTest` | `bash scripts/test.sh all` | it checks status, error code and shape, not message texts or timing |
| FF-04 | coupling does not grow | `tools/Coupling.java` keys `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `cross_area_internal_refs`, `fan_out_max` (reference metrics from main sources only) | `bash scripts/compare.sh --format table` | text-based and indicative (ADR-014, 17 section 8 item 14); a class named without a keyword is area `other` in the baseline |
| FF-05 | unsafe configuration is refused | `StartupChecksPlainTest` (per app) and scenario S07-12 | `bash scripts/run-scenario.sh S07-12` | checks properties, not network policy |
| FF-06 | the cross-module invariants hold at rest | `GET /lab/consistency` (lab only) in S07-01, S07-03, S07-06, S07-07, S07-08, S07-10 | the scenarios above | a snapshot, not a transactional proof (17 section 8 item 20) |

### 5.1 A pipeline shape (ILLUSTRATIVE, not built)

```text
stage 1  build            mvn -f apps/modular/pom.xml -Dmaven.test.skip=true package   (the lab script build.sh skips test compilation on purpose; CI must NOT: see item 15 of 17 section 8)
stage 2  fast tests       tests without a Spring context: the *PlainTest classes plus HttpFulfilmentPortAdapterTest (a fake JDK HttpServer); 69+91+105 modular tests by the declared counts, 10-TESTING.md recounts
stage 3  architecture     FF-01 and FF-02 as REQUIRED checks
stage 4  contract         FF-03 on all three apps
stage 5  coupling report  FF-04 published as a trend, a gate only on cycles and internal references
stage 6  scenarios        S07-01..S07-12 in a nightly job on a runner with the jars built
```

### 5.2 Rules for the rules

1. A rule starts as a report, then becomes a gate; a rule that is red on day one is switched off by day three.
2. Every new rule ships with a probe and a guard test that its selection is not empty.
3. A rule is never loosened to make a build pass; the pull request that loosens a rule cites an ADR and is reviewed by the platform group.
4. The Coupling numbers are a trend, not a verdict: they are hand-estimated until the tool has run (PREDICTED modular: `area_edges` 2, `bidirectional_area_pairs` 0, `area_cycles` 0, `cross_area_internal_refs` 0; PREDICTED baseline: about 8, about 3, 1, about 13; all UNVERIFIED).

## 6. When to extract a module (the criteria, ILLUSTRATIVE thresholds)

Extraction is a business and operations decision with a code seam, not a code-quality reward. The lab shows that the seam can be cheap (the `fulfilment` module hides behind `FulfilmentPort`, so `ordertown.fulfilment.mode=remote` changes one adapter and no subscriber, no event, no other module) and that the operational price is real (latency, a failure mode, timeouts, redelivery, contract evolution, one more process, 17 section 8 items 10, 11, 12, 22, 24).

| Criterion | Extract when (ASSUMPTION thresholds) | Do NOT extract when |
|---|---|---|
| Independent release cadence | the module's team needs to release at least several times as often as the rest, and releases of the monolith are blocked by unrelated changes more than once a month | one team, one cadence |
| Independent scaling | a measured load profile shows this module is the bottleneck and the others are not (a measurement, not a feeling; the lab has none: 11-PERFORMANCE.md tables are blank) | the argument is "it might scale" |
| Failure isolation | a failure in this module must not take orders down, and the business accepts degraded behaviour (orders wait as `INVOICED`) | the business needs the answer in the same request |
| Different runtime or compliance needs | a different language, data residency or audit scope applies to this module only | no such need |
| Data ownership is already clean | the module owns its data (module-private store today, schema per module as the next step, ADR-015), nobody else reads it | other modules read its tables or its internals (MR1 would be red) |
| The seam exists and is tested | an explicit interface with at least two implementations or an adapter, and a contract suite in both directions (`ShipmentContract` here) | the call sites reach into internals |
| Operations can carry it | someone owns the service's alarms, deploys and on-call | no platform capability |

The ADR is [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md). The decision is recorded as a one-page extraction proposal: criterion met, evidence, owner, rollback (set the mode back to `in-process`), exit date for the in-process adapter.

## 7. Communicating architecture decisions

### 7.1 The decision record, in four lines first

Before the ADR, write four lines the product owner can read in a minute:

1. The question ("should fulfilment become a separate service now?").
2. The options (stay modular and keep the port; extract now; extract later when criterion X is met).
3. The criterion that decides it, stated so that it can be measured (for example "orders waiting for shipment above N for more than M minutes caused by fulfilment releases", an ASSUMPTION that needs real data).
4. The reversal condition and the cost of reversing (for the extraction: set `ordertown.fulfilment.mode` back to `in-process`; the in-process adapter stays until the exit date).

Then write the ADR in the repository format: status, context, options with rejected alternatives and why, decision, consequences, reversibility, evidence or pending experiment, migration trigger (the sixteen ADRs of this week are indexed in [adr/README.md](adr/README.md)).

### 7.2 How a decision travels

| Audience | Medium | What they need | Cadence |
|---|---|---|---|
| The team | the ADR pull request, discussed in review, 2 working days open for comments (ASSUMPTION) | the context and the rejected options | per decision |
| Other squads | a post in the architecture channel with the four lines and a link | which of their code is affected, by when | per decision that touches `shared` or a public API |
| Product | a one-page trade-off note: cost in people-days, effect on delivery dates, effect on risk | the cost of doing it and the cost of not doing it | per decision with schedule impact |
| Operations | a short runbook delta | new alarms, new failure modes (a remote call, a new process) | before the rollout |
| Leadership | a quarterly architecture review: boundaries kept, coupling trend (FF-04), extraction candidates, open known defects | trend, not detail | quarterly |

### 7.3 Dialogue with the product owner (why a refactor with no new feature)

Meera: "The customer sees nothing. Why do we spend a sprint on module boundaries?"

Kavya: "Today two squads edit the same order code and one of them broke invoicing last month (INC-05 is the fictional version). With boundaries enforced by a test, a squad can change its module without reading the others, and a violation fails the build in seconds instead of surfacing in production. What I cannot tell you today is that it will make us faster: that is a prediction, and the way to find out is to compare the time to ship a change to one module before and after. I propose we measure two numbers for a quarter: pull requests that touch more than one module, and defects that cross modules."

### 7.4 Dialogue with the product owner (the 201 and the status)

Meera: "If billing is down, does the customer get an error?"

Kavya: "No. In the lab the order answers 201, the delivery to billing is recorded `FAILED`, and the status in the response is `CONFIRMED`. When billing is back, one redelivery moves the order to `INVOICED` and `SHIPPED`. The price is that the customer can read `CONFIRMED` for a while, and that someone must watch the oldest order that is not `SHIPPED`. If you need the invoice in the same answer, we pay with availability: the order fails when billing fails. That is a product decision, not an engineering one."

### 7.5 Dialogue with the CTO (do we need microservices?)

Divya: "Everyone else has services. Why a modular monolith?"

Kavya: "Because the criteria for services are not met yet: one team, one cadence, no measured bottleneck. We built the tangled baseline and the modular app behind the same contract so we can count the difference in coupling, and we extracted one module to see the price: a network call, two timeouts, a new failure mode and a second process to run. The seam is ready, so the decision is cheap to take later, and it is reversible with a configuration switch. I will not claim the modular app is faster; the lab measures neither speed nor cost, and the remote mode adds a hop by construction (PREDICTED)."

### 7.6 Dialogue with a new engineer (where do I put this?)

Ravi: "I need the shipping label address on the shipment. Where?"

Mentor: "Whose data is the address? If shipping owns it, it goes in `fulfilment.internal` and, if others must read it, in the public `ShipmentView` in the `fulfilment` root package. If the order owns it, it travels in `OrderConfirmed`. What you must not do is import `ordering.internal` from `fulfilment`: the architecture test will fail (MR1 and MR3), and so will the review."

### 7.7 Dialogue with security (the lab surface)

Imran: "I see `/lab/reset`."

Kavya: "Off by default: with `ordertown.lab.enabled=false` every `/lab/**` request answers 404 before anything else. When it is on, the Host must be `127.0.0.1:<port>` or `localhost:<port>`, and a POST needs `X-OrderTown-Lab: 1`, which forces a CORS preflight no endpoint answers. It is not authentication (17 section 8 item 5); it raises the bar against a browser on the same machine, and the app refuses to start on any other bind address. In a shared environment the lab endpoints do not exist."

### 7.8 Dialogue with SRE (what tells me something is stuck)

Sana: "How do I see a half-finished order?"

Kavya: "`GET /lab/consistency` reports `stuckOrders` (orders in `CONFIRMED` or `INVOICED`) and the invariants; `GET /lab/events` shows per subscriber `DELIVERED` or `FAILED`. In production those become an age metric on the oldest unshipped order and a dead-letter depth. Be aware of one honest gap: the report is a snapshot and can show a transient mismatch while an order is being placed (17 section 8 item 20)."

### 7.9 Communicating uncertainty

Say which of three things you are stating: measured (none in Week 07 until the scenarios and the Coupling tool have run on the Mac), predicted (derived from the code by reading; give the reasoning and when it would be wrong) or assumed (an input chosen by you). Example: "PREDICTED: the modular app has zero area cycles; it would be wrong if any production class under `src/main` imports another module's types that import it back (the tool counts only main sources, so the test probes never show up)."

## 8. Delegation and estimation

### 8.1 Work packages for a team of four (ILLUSTRATIVE; each with an owner role, an input, an output and an acceptance check)

| WP | Owner role | Input | Output | Acceptance check |
|---|---|---|---|---|
| WP-1 module map and README | architect | the five modules and the allowed edges (ordering to catalog and inventory; everything else to shared only) | a one-page module map | a new engineer can answer "may billing call ordering?" correctly |
| WP-2 architecture rules | platform engineer | `ArchitectureRules` MR1..MR8 | rules in the default build | FF-01 and FF-02 green |
| WP-3 contract suite | QA engineer | brief section 3 contract | `OrderTownContract` on both apps | FF-03 green, same status and error code on modular and baseline |
| WP-4 event vocabulary and idempotent subscribers | feature engineer | the four sealed event types | subscribers that ignore duplicates and late events | S07-06 and S07-08 Part A green |
| WP-5 extraction of fulfilment | senior engineer | `FulfilmentPort`, `ShipmentContract` | service on 20703 and the remote adapter | S07-09, S07-10, S07-11 green |
| WP-6 operations notes | SRE | the failure modes of INC-01..INC-10 | alarms and a runbook | a game-day drill runs the INC-01 steps |

### 8.2 Estimation (ILLUSTRATIVE person-days; ASSUMPTION: one engineer who knows the code, no external dependencies)

| Task | Estimate (person-days) | Main uncertainty |
|---|---|---|
| Introduce MR1 and MR2 into an existing layered app, with probes | 3 | the number of existing violations to remove first |
| Move one capability into a module with its own public API | 4 | hidden shared state and shared database tables (not present in the lab: no database) |
| Add an idempotent subscriber for a new event | 1 | whether the event carries all the data the subscriber needs |
| Extract a module with an existing port into a service (code only) | 5 | the contract tests of both sides |
| Take the extracted service to production-ready (database, pipeline, alarms, auth, rollout) | 15 to 25 | the platform maturity of the organisation |
| Replace the in-process bus by a broker with an outbox | 15 | the transaction boundary and the response-contract change (14 section 3.1) |

A range is quoted when platform maturity dominates; the estimate is a conversation starter, not a commitment.

## 9. Code review for architecture-sensitive changes

### 9.1 Checklist

1. Does a new import cross a module boundary? Only the root package of another module is allowed, and only along the declared edges (`ordering` to `catalog` and `inventory`).
2. Does a public API type mention an internal type, a Spring annotation or a framework class? (MR5, the pinned API convention.)
3. Does the shared kernel gain a dependency or a framework class? (MR4; note that `shared.web` is the documented exception, 17 section 8 item 25.)
4. Does a new subscriber ignore the types it does not handle, and is it idempotent for a repeated `eventId` and for an event that arrives in the wrong state?
5. Where does the subscriber mark the event id processed relative to the effect and to any follow-up publish, and is that choice written down? (Mark-first is safe against duplicates but loses a retry after a failure in between; mark-after allows a retry but needs an idempotent effect; 17 section 8 item 23.)
6. Does a handler throw on an expected situation? An exception becomes a `FAILED` delivery for that subscriber only; an expected "nothing to do" should be an ignored, counted event instead.
7. Is a time or an id taken from the injected `Clock` or from the module's sequence, never from `Instant.now()` or a random value?
8. Is a new endpoint registered in a `..internal.web..` or `..platform.web..` package, and does it answer errors through the contract body?
9. Is a remote call bounded (connect and read timeout) and converted into one exception type? Is the callee idempotent for a repeat?
10. Does a new `/lab/**` endpoint sit behind the lab flag and the guard, and does it need the header for a POST?
11. Does the change touch `contract/`? Then the product owner reviews it as a contract change.
12. Does the PR description say which fitness functions ran and show their output?

### 9.2 Exercises (find the defect in each fragment; the answers follow)

E1. A pull request adds to `billing.internal.BillingSubscriber`:

```java
import com.senior.ordertown.ordering.internal.InMemoryOrderStore;
// ... later: orderStore.find(orderId).ifPresent(order -> applyDiscount(order));
```

E2. A subscriber is simplified to:

```java
case OrderConfirmed confirmed -> {
    InvoiceView invoice = store.save(newInvoiceFor(confirmed));
    publisher.publish(new InvoiceIssued(confirmed.orderId(), invoice.invoiceId(), invoice.totalMinor()));
}
```

E3. A developer needs to call the fulfilment service from `ordering` for a delivery estimate and writes `HttpClient.newHttpClient()` in `OrderService`.

E4. A new endpoint `POST /lab/purge` is added to `LabController` without any change to the filter.

E5. The service author renames the response field `trackingCode` to `tracking` in the fulfilment service, "because it is cleaner".

E6. A developer changes `FulfilmentSubscriber.ship` to catch `FulfilmentUnavailableException` and log it, "so the log is not full of FAILED deliveries".

Answers.

- E1: a cross-module use of an `internal` package: MR1 (`mr1OrderingInternalIsPrivate`) and MR3 (`mr3BillingDependsOnSharedOnly`) fail; the probe class `BillingTouchesOrderingInternal` exists to prove it. The fix is to subscribe to an event that carries the discount fact, or add a field to an event in `shared` (section 4).
- E2: the consumer is not idempotent: there is no processed-event check, no "order already has an invoice" check and no cancelled-order check. A redelivery of `OrderConfirmed` (the lab `POST /lab/redeliver`, or any at-least-once broker) issues a second invoice. The real `InvoiceService.issueFor` marks the event id processed first, then checks the cancelled set and the existing invoice, and counts every ignored delivery; scenario S07-06 is the regression. Note the remaining hazard of the real code (17 section 8 item 23): it marks processed before it publishes the follow-up, so a failure in between leaves an invoice with no `InvoiceIssued`; the full cure is an outbox (ADR-015 next step).
- E3: MR6 fails (`java.net.http` only in `fulfilment.internal.remote`), MR3 fails if the call targets another module's package, and the architecture is bypassed: ordering must use an API or an event. Probe: `OrderingUsesHttpClient`.
- E4: `LabGuardFilter` covers every `/lab/**` path by prefix, so the guard applies automatically; the defect is the endpoint itself (a destructive action). Review question: does it need to exist, and is there a test that it answers 404 with the flag off (`ModularLabOffTest`) and 403 or 400 for a hostile request?
- E5: a breaking contract change: `HttpFulfilmentPort` requires `trackingCode`, so every shipment delivery would become a failed delivery (INC-10). `ShipmentContract` fails on the service side first. The right sequence is additive: add the new field, keep the old, migrate readers, then remove.
- E6: swallowing the exception makes the bus record `DELIVERED`, the event id may be marked processed, and the order is stuck `INVOICED` with no `FAILED` record and no way for `redeliver-failed` to find it. The subscriber comment says the exception propagates on purpose.

## 10. Risk register (ILLUSTRATIVE; likelihood and impact are ASSUMPTIONS on a 1..5 scale)

| ID | Risk | L | I | Mitigation | Early signal |
|---|---|---|---|---|---|
| R1 | boundary rules are loosened under delivery pressure | 3 | 4 | rules are required checks; loosening needs an ADR | PRs that touch `ArchitectureRules` |
| R2 | `shared` becomes a dumping ground | 3 | 4 | change protocol (section 4); two-squad review | growth of record count and of fields per event |
| R3 | consumers are not idempotent, redelivery double-applies | 2 | 5 | checklist item 4; S07-06 as a regression | invoice count above order count in `/lab/consistency` |
| R4 | out-of-order events act on a cancelled order (defect 18) | 3 | 4 | per-order ordering or a state check plus a void; consistency check in production as a reconciliation | invariant "no CANCELLED order has an invoice or a shipment" fails |
| R5 | the remote call blocks every order (the bus lock is held) | 2 | 5 | bounded timeouts; a broker-based design before real traffic (19 section "The bus lock and the remote call") | request latency percentile equals the read timeout |
| R6 | the lab surface reaches a shared environment | 2 | 5 | flag default false, guard, `StartupChecks`, no lab in images | `/lab/info` answers 200 outside a laptop |
| R7 | the Coupling numbers are read as a verdict | 3 | 3 | label them indicative; read the trend and the offending imports | a dashboard without the caveat |
| R8 | the team extracts services because they are fashionable | 3 | 4 | ADR-016 criteria; extraction proposal with a measured trigger | proposals without a measurement |
| R9 | state is lost on restart because there is no database | 5 (in the lab) | 5 (in production) | ADR-015 next step; never run the lab app as a system of record | any plan to deploy the lab jar |
| R10 | the build skips test compilation and hides a broken test (`-Dmaven.test.skip=true`) | 3 | 3 | CI compiles tests; the lab script exists for lab jars only | green package, red `mvn test` |

## 11. Incident communication for an architecture-caused incident

### 11.1 Structure of a status message

What is affected (customer-visible effect first), since when, what we know, what we do next, when the next update comes. Never speculate on cause in the first message.

### 11.2 Example, internal update (fictional, ILLUSTRATIVE times)

"14:05 UTC. Some orders placed since 13:40 show status CONFIRMED and have no invoice. Customers received a confirmation; no customer was charged twice and no stock was lost (we checked the consistency report: no violation, N stuck orders). Cause under investigation: the billing step is failing. We have not restarted anything. Next update at 14:25 or earlier. If you need to cancel an affected order, cancel it only while it is CONFIRMED."

### 11.3 After the incident

Blameless review within five working days (ASSUMPTION): timeline, detection (how long until someone knew), root cause, what made it hard to see, fix, prevention with an owner and a date. Add the incident to the runbook ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)); if a rule or a probe would have caught it, add it.

## 12. Mentoring prompts

1. "Draw the five modules and the allowed edges from memory. Why does `ordering` have two outgoing edges and `billing` none?"
2. "A subscriber receives `OrderConfirmed` twice. List every thing that must not happen twice and where it is prevented."
3. "The order is CANCELLED and billing receives the late `OrderConfirmed`. What does it do, and what happens if it never heard of the cancellation? (Defect 18.)"
4. "What would you change first to move `fulfilment` to a different deployable, and what would you not change?"
5. "Which of our fitness functions would still pass if someone wired two modules by reflection? Which would not?"
6. "State a PREDICTED difference between the modular and the baseline app, give the reasoning, and say what result would prove you wrong."

## 13. Team working agreement (template)

1. A change to a module is reviewed by that module's owner.
2. A change to `shared`, `platform` or `contract/` is reviewed by two squads.
3. The architecture tests are never skipped, never loosened to go green, and never marked flaky.
4. Every subscriber is idempotent and ignores what it does not handle.
5. Every remote call has a timeout and a recovery path.
6. Every lab-only shortcut says so in its name or its guard.
7. Every claim of "better" names its criterion and its measurement; until then it says PREDICTED.

## 14. One-line defences (practice aloud)

- "A module is a public package plus a private package plus a test that fails when someone crosses the line."
- "The event types are our published language; changing them is a conversation, not a commit."
- "We extracted fulfilment to see the price, not because we needed to: a hop, two timeouts, one more process and a redelivery story."
- "The bus never lets a subscriber's failure reach the customer; the cost is that an order can wait, and we measure how long."
- "I do not claim the modular app is faster. I claim its dependencies are countable and its rules are tested."

