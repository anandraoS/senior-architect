# 04 - Concepts (Week 07, OrderTown Modular Shop study guide)

Status: GENERATED / NOT EXECUTED. This is a study guide. Nothing below was compiled, started, tested or measured. Every number is hand-derived from the code or the
brief, or it is labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Anything that depends on Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3,
ArchUnit 1.4.1, the `build-helper-maven-plugin`, Maven resolution or a macOS tool is marked "verify on the Mac" with a check ID from [17 Verification](17-VERIFICATION.md).
Where a test class is named it is PREDICTED to pass, with the reasoning, and the text says when the prediction would be wrong. No sentence says that one architecture is
better, faster or simpler than another without stating the criterion, and no sentence claims a throughput or latency difference between the modular app and the baseline
(brief section 10): every such number is BLANK until measured. The remote fulfilment mode adds a network call; that direction is PREDICTED with reasoning, never measured here.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [13 Questions](13-QUESTIONS.md) |
[16 Daily lessons](16-DAILY-LESSONS.md) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [22 Decision defence](22-DECISION-DEFENSE.md) |
[ADR index](adr/README.md) | [Architecture catalog](../../00-foundation/ARCHITECTURE_CATALOG.md) | [Week 06 README](../../week-06/README.md)

## How to use this guide

Each concept has up to five layers. Read them in order the first time; later jump to the layer you need.

| Layer | Purpose |
|---|---|
| In a kid's words | An everyday picture so the idea sticks before the vocabulary arrives |
| The pain | What goes wrong without the idea, shown in the code of the variant that lacks it (usually the baseline) |
| Precisely | The accurate technical statement, with the terms an interviewer expects |
| In OrderTown | The exact classes, with the test or scenario that exercises them |
| When NOT to use it | The honest limit: where the idea becomes over-engineering (known defect 1, [17 Verification](17-VERIFICATION.md) section 8 item 1) |

The guide has three tiers. Each tier ends with worked examples (at least two per tier, here four or five each) that you can redo by hand. A hand-derived example is
labelled ILLUSTRATIVE; an example that needs the running system names the script to run on the Mac, and every measurement table is left BLANK for you to fill in.

| Tier | You can already | Concepts | Worked examples |
|---|---|---|---|
| Beginner | Read a Java class and call a URL with `curl` | Three ways to cut a shop (layered, modular, microservices), module boundaries, the shared kernel, domain events and the bus, idempotency as a lift button, the order state machine, all-or-nothing reservation | B1 to B4 |
| Intermediate | Read a Spring service | Public API versus `internal` (rules MR1, MR5), the allowed edges and why only two calls exist, the bus in detail (FIFO, isolation, sticky switch, redelivery), idempotent consumers with two keys, eventual consistency, timeouts, ArchUnit as a fitness function with probes, coupling metrics | I1 to I5 |
| Advanced | Reason about threads, ordering and failure | Redelivery order and known defect 18, the reservation under concurrency, the strangler move behind `FulfilmentPort`, tolerant reader and compatible evolution, remote failure semantics (the ambiguous timeout), fitness-function blind spots, metric limits, the cost of modularity | A1 to A5 |

The story to keep in mind: customer `C-100` orders 2 x `P1` "Notebook" (INR 250.00 each, price 25000 minor units, stock 5). The order total is 50000. Inventory reserves
2 (on hand 5, reserved 2, available 3). Billing issues invoice `INV-000001`: subtotal 50000 + tax 9000 = 59000 (tax = `(50000*18+50)/100`). Fulfilment ships `SHP-000001`
with tracking `TRK-000001`. The order ends `SHIPPED`; stock is on hand 3, reserved 0, available 3. On a fresh reset the event log holds three events, `EVT-000001`
`OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped`, each with four delivery records (billing, fulfilment, inventory, ordering), so
`POST /lab/redeliver?eventId=EVT-000001` answers `deliveries = 4`. The SAME HTTP contract is built twice: a MODULAR MONOLITH (five modules, enforced boundaries) and a
deliberately TIGHTLY COUPLED BASELINE (one call chain). The fulfilment module can be extracted into a separate service behind `FulfilmentPort`. The week asks one
question: what do enforced boundaries cost and buy, in coupling, change safety and failure behaviour, when the visible behaviour is identical?

All products, customers, invoices and shipments are fictional. Ports (all 127.0.0.1): 20701 modular app, 20702 baseline app, 20703 fulfilment service. There is no database,
no Docker and no Compose this week (ADR-015): each module owns a private in-memory store, so a restart loses everything (known defect 2).

## The three styles on one page

| | layered (and the baseline) | modular monolith | microservices (the extraction step) |
|---|---|---|---|
| Picture | A department store sorted by job: all cashiers in one hall, all stackers in another | A mall of five shops, each with a front door and a staff-only back room | The same five shops in five towns, talking by telephone |
| Unit of deployment | one jar | one jar (`ordertown-modular.jar`) | one jar per service (`fulfilment-service.jar` is the first) |
| Boundary is | a package by technical role (`controller`, `service`, `repository`, `model`) | a package by business capability, root = public API, `internal` = private | a process and a network contract |
| What enforces the boundary | convention only | ArchUnit rules MR1..MR8 as tests (21 rule factories) | the network: you cannot call a private method of another process |
| Calls between parts | any class calls any class | two synchronous API edges, everything else by domain events | HTTP calls (and, later, messages) |
| Where this lab shows it | `apps/baseline` | `apps/modular` | `apps/fulfilment-service` plus `HttpFulfilmentPort` |
| Failure of a part | the exception travels up the call chain | an isolated, recorded `FAILED` delivery that can be redelivered | timeouts, 503, partial failure: new failure modes |
| PREDICTED `cross_area_internal_refs` (Coupling tool) | about 13 (name style) | 0 (package style) | not measured: it is another process |

The last row is the measured form of the lesson. It is PREDICTED by the reviewers (hand estimates, UNVERIFIED) and BLANK until you run `bash scripts/compare.sh`
(check C-15). Package-style and name-style numbers come from different area rules, so they are indicative, not a head-to-head benchmark (known defect 14, ADR-014).

---

# Tier 1: Beginner

## 1.1 Three ways to cut a shop: layered, modular, microservices

**In a kid's words.** Imagine a toy shop that sells, invoices and delivers toys. Cut it by JOB and you get one hall of cashiers, one hall of shelf stackers, one hall of
delivery drivers, and every order walks through all three halls. Cut it by SHOP and you get a toy counter, a cashier desk and a delivery bay, each with its own door and
its own back room; the shops talk by passing notes. Move the delivery bay to another town and the notes become letters in the post.

**The pain.** In the baseline (`apps/baseline`) `OrderService.place` reaches into the product, stock, invoice and shipment repositories directly, then calls
`BillingService` and `ShipmentService` in one chain; `BillingService` calls back into `OrderService.markInvoiced`. To change how invoices are stored you read the order
service. The comment in the file says it: "BASELINE FLAW 1 (reach-through)", "BASELINE FLAW 2 (one synchronous chain, no events, no compensation)", "BASELINE FLAW 3 (cycles)".

**Precisely.** A layered architecture groups code by technical role and orders the roles; it says nothing about business capabilities, so a feature spreads across every
layer. A modular monolith groups code by business capability into modules, each with an explicit public API and a hidden implementation, deployed as one unit. A
microservice architecture makes the module boundary a process boundary, so the boundary is enforced by the network instead of by a rule, and every call becomes a remote
call with latency and partial failure. The three are points on one line: how hard is it to cross the boundary, and who checks.

**In OrderTown.** Modular: `com.senior.ordertown.{catalog,ordering,inventory,billing,fulfilment}` plus `shared` and `platform` ([source tree](../apps/modular/src/main/java/com/senior/ordertown/OrderTownApplication.java)).
Baseline: `com.senior.ordertown.baseline.{controller,service,repository,model,config}`. The shared contract suite `OrderTownContract` (60 declared tests) runs once per
app, so the visible behaviour is identical and only the structure differs. The first step from the second to the third style is the fulfilment module, see 3.3.

**When NOT to use it.** The modular monolith is not always right. This shop has five modules of a few classes each: the structure costs more than it saves at this size
(known defect 1). The lab shows the SHAPE of a modular monolith, not that it beats a simple layered app. Criterion to judge it yourself: how many files must change, and
how many people must agree, for one business change (for example "tax is 20 percent"). PREDICTED direction: fewer modules touched in the modular app (billing only) than in
the baseline (order service, billing service). The prediction would be wrong for a one-person team that changes everything at once and never extracts anything.

## 1.2 Module boundaries: the shop front and the staff-only back room

**In a kid's words.** A shop has a front counter where customers may ask "do you have a Notebook?" and a back room marked STAFF ONLY. The rule is not "customers are
polite"; the rule is a locked door and a security guard who checks the door all night.

**The pain.** In the baseline any class can import any other class, so the stock repository is touched by the order service, the inventory service and the controller.
Nobody can say what is public.

**Precisely.** A module exposes an API (interfaces, view records, command records, exceptions) and hides everything else. In Java the visible unit is the package. OrderTown
uses one convention for all five modules (ADR-003): the module ROOT package is the public API; `<module>.internal` and its subpackages are private. The rule "no class
outside module `m` may use `m.internal..`" is rule MR1. Java itself cannot enforce it (a public class in `internal` is reachable), so the rule is a test (see 2.7).

**In OrderTown.** `com.senior.ordertown.ordering` holds [OrderingApi](../apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java), `OrderView`,
`OrderLineView`, `PlaceOrderCommand`. `com.senior.ordertown.ordering.internal` holds `Order`, `OrderStatus`, `OrderService`, `InMemoryOrderStore`, `OrderIdSequence`,
`OrderSubscriber`; `ordering.internal.web` holds `OrderController` and `OrderRequestParser`. The same split exists for catalog, inventory, billing and fulfilment. The
API types carry no Spring annotation; the controllers (`@RestController`) are in `internal.web` (rule MR8).

**When NOT to use it.** A package convention is weaker than a Java module (JPMS) or a separate Maven module; a determined developer can import the internal class and the
IDE will not stop them: only the test run will. If a boundary matters more than a test failure can protect, make it a separate artifact. This lab keeps one Maven module per
app to stay simple (ADR-002 explains why ArchUnit is used instead of Spring Modulith: Modulith 2.x for Boot 4 is UNVERIFIED, C-02).

## 1.3 The shared kernel: the menu every shop agrees on

**In a kid's words.** All five shops print their prices in rupees, call a customer by the same id, and use the same names on the notice board: "Order confirmed",
"Invoice issued". Those agreed words are written on one poster that hangs in every shop and belongs to nobody.

**The pain.** If billing had to import the ordering module to learn what an order is, billing could not be understood, tested or moved without ordering.

**Precisely.** A shared kernel is a small, deliberately shared piece of model that several modules depend on, kept so small and stable that the coupling is acceptable. When
it carries the events and error vocabulary it is also the published language: the agreed shape of what modules say to each other. Its rules in OrderTown (ADR-004): it
depends on no module and not on the platform (MR3 shared), and outside `shared.web` it is framework-free (MR4: no `org.springframework`, `tools.jackson`, `jakarta`).

**In OrderTown.** `com.senior.ordertown.shared`: `ErrorKind`, `DomainException`, `StockLine`, the sealed `DomainEvent` with `OrderConfirmed`, `OrderCancelled`,
`InvoiceIssued`, `OrderShipped`, `EventEnvelope`, `EventPublisher`, `EventSubscriber`, `Resettable`, `Fixture`. `shared.web` carries `ApiJson` and `LabGuard`, the web helpers that
MR4 exempts (they use Jackson 3; known defect 25 says `ApiJson` has more helpers than the pinned list).

**When NOT to use it.** A shared kernel grows. Every field added to an event changes every subscriber's compile. The honest limit: events are an allowed dependency of
everyone, so coupling through events is invisible to MR3 (known defect 6; see 3.6). Keep the kernel to values and ports, never services.

## 1.4 Domain events and the event bus: the notice board and its caretaker

**In a kid's words.** When an order is confirmed the toy counter does not run to the cashier, then the delivery bay. It pins a note on the notice board: "Order 1
confirmed, 2 Notebooks". The caretaker of the board walks the note round the shops one by one, in the same fixed order every time. Each shop reads it and ignores it if
it is none of its business. If one shop's door is locked the caretaker writes "not delivered to billing" on the list and carries on with the next shop.

**The pain.** In the baseline the chain `place -> issueInvoice -> ship` is synchronous. If invoicing throws, the order is already stored `CONFIRMED` and the stock
reserved, the client gets 500 `order_failed`, and there is no record of what is left to do (pinned by `BaselineFlawTest`).

**Precisely.** A domain event is an immutable fact in the past tense, published by the module that owns the fact (`OrderConfirmed`). The publisher does not know who listens.
Subscribers react and may publish new events. The event bus is the mechanism that carries them. In OrderTown the bus is in-process and synchronous: `publish` runs the
deliveries on the calling thread before returning, so the HTTP client sees the state reached after all reactions. That is not a durable queue: there is no outbox and an
undelivered event is lost on a crash (known defect 3).

**In OrderTown.** [InProcessEventBus](../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java) assigns `EVT-000001`.., appends to the
`EventLog`, enqueues, and drains FIFO. Subscribers: `BillingSubscriber` (`billing`), `FulfilmentSubscriber` (`fulfilment`), `InventorySubscriber` (`inventory`),
`OrderSubscriber` (`ordering`); the bus sorts them by `name()`, so the delivery order is billing, fulfilment, inventory, ordering. The chain of the standard order is
`OrderConfirmed` (billing issues the invoice, fulfilment remembers the lines) then `InvoiceIssued` (fulfilment ships, ordering marks `INVOICED`) then `OrderShipped`
(inventory commits the stock, ordering marks `SHIPPED`). Scenario S07-01 (50 assertions) and `ModularBehaviourTest.standardOrderLeavesThreeEventsInCausalOrderAllDelivered`
check it.

**When NOT to use it.** For two modules that always change together an event is ceremony: a plain method call is clearer and the stack trace is shorter. Events also make
the control flow harder to follow ("who reacts to this?") and defer errors. OrderTown keeps exactly two synchronous edges (ordering to catalog and to inventory) because
placing an order needs an immediate yes or no on price and stock (ADR-005).

## 1.5 Idempotency: the lift button

**In a kid's words.** Pressing the lift button five times does not call five lifts. The lift already knows "someone wants floor 4" and ignores the other presses. A
cloakroom works the same way: show ticket 17 twice and you still get one coat.

**The pain.** The lab can deliver the same event again on purpose (`POST /lab/redeliver`), and a real broker delivers at least once. A billing module that issues an invoice
on every delivery of `OrderConfirmed` would bill the customer twice.

**Precisely.** An operation is idempotent when repeating it has the same effect as doing it once. An idempotent consumer remembers what it already handled and turns a
repeat into a no-op. The keys OrderTown uses: the event id (`EVT-000001`), the order id, and the order's current state (see 2.4).

**In OrderTown.** `InvoiceService.issueFor` returns empty when the event id was already processed, when the order already has an invoice, or when the order was cancelled;
each case is counted in `duplicateEventsIgnored`. Scenario S07-06 (31 assertions) redelivers `OrderConfirmed` twice and then the whole log and expects the invoice count to
stay 1.

**When NOT to use it.** An idempotency store that grows without bound is a leak; here the sets are in memory and cleared by the lab reset, and a real system needs expiry
or a natural key. Do not make a non-repeatable action (sending a one-time code) look idempotent by hiding the second send.

## 1.6 The state machine: the board game path

**In a kid's words.** A board game piece starts on CONFIRMED and may only step along the arrows: to INVOICED, then to SHIPPED, or from CONFIRMED off the side to CANCELLED. It
never walks backwards, and once it reaches SHIPPED or CANCELLED the game for that piece is over.

**The pain.** If every module may set the status to anything, a late or repeated message can drag a shipped order back to "confirmed". The baseline has a status enum, but its rules are scattered: `OrderService`
checks the state in `cancel` and `markInvoiced`, while `ShipmentService` sets `SHIPPED` on the stored order record with no check at all (the code comment says "order state
changed from the shipment area, no check").

**Precisely.** A state machine is a finite set of states and a table of allowed transitions; an operation that is not in the table is refused. Keeping the table in ONE place
means every caller asks the same question. Terminal states have no outgoing transition.

**In OrderTown.** [OrderStatus](../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java) has `canMoveTo`: CONFIRMED to INVOICED or CANCELLED,
INVOICED to SHIPPED, nothing from SHIPPED or CANCELLED. `Order.moveTo` returns `false` for an invalid move. `OrderService.cancel` turns that into 409 `invalid_transition`;
`OrderSubscriber` turns it into "ignore and count" (an event that would move the order backwards or out of CANCELLED is never applied). There is no visible `PENDING` state.

**When NOT to use it.** A state machine of two states is an `if`. Build the table when the transitions have rules that several places must obey.

## 1.7 The reservation invariant: all of the cupcakes or none

**In a kid's words.** You ask the baker for 2 chocolate cupcakes and 3 lemon cupcakes. The baker checks the shelf for BOTH kinds first. If there are only 2 lemon cupcakes the
baker says "no" and puts nothing in your bag, not even the chocolate ones. A half-filled bag would leave chocolate cupcakes reserved for an order that never happened.

**The pain.** A check-then-act sequence without a lock lets two customers both see "1 left" and both take it. Then reserved would be greater than on hand.

**Precisely.** An invariant is a statement that must hold at every moment between operations. The inventory invariant: `0 <= reserved <= onHand` and `available = onHand - reserved`
for every product. The reservation is atomic: check every line first, then apply every line, or throw and change nothing, all under one lock.

**In OrderTown.** `InMemoryInventory.reserve` has two phases under one lock: phase 1 checks every line in line order (a product that appears twice in one call is counted
together), phase 2 applies. A failure names the FIRST line that cannot be reserved (422 `insufficient_stock`) and reserves nothing. `reserve` is idempotent per order id. Commit
(`onHand -= q`, `reserved -= q`) happens only on `OrderShipped`; release (`reserved -= q`) only on `OrderCancelled`; both are reached only through `InventorySubscriber`. Scenario
S07-03 (54 assertions) fires ten parallel orders for the single `P2` unit: PREDICTED exactly one 201 and nine 422.

**When NOT to use it.** One global lock is simple and correct for a lab and wrong for load: every order is serialised (known defect 17). Scale it with per-product locks or
optimistic updates in a database, which Week 09 touches; do not copy this lock into a production design.

## Beginner worked examples

### B1. Trace the standard order through the events (ILLUSTRATIVE, by hand)

Request: `POST /api/v1/orders`, body `{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}`. Fill the table yourself, then check it. The bus delivers each event to
billing, fulfilment, inventory, ordering in that order (sorted by name). An event published by a handler waits until the current event has been delivered to everyone (FIFO).

| Step | Event (id, type) | billing | fulfilment | inventory | ordering | Order state afterwards |
|---|---|---|---|---|---|---|
| 0 | none yet: `OrderService.place` validated, priced (catalog), took `ORD-000001`, reserved P1 (reserved 2), stored the order | | | | | `CONFIRMED` |
| 1 | `EVT-000001` `OrderConfirmed` | issues `INV-000001` (50000 + 9000 = 59000), publishes `InvoiceIssued` (queued) | remembers the lines of `ORD-000001` | ignores (not its type) | ignores | `CONFIRMED` |
| 2 | `EVT-000002` `InvoiceIssued` | ignores | calls `FulfilmentPort.ship`, gets `SHP-000001` / `TRK-000001`, records it, publishes `OrderShipped` (queued) | ignores | applies `INVOICED` | `INVOICED` |
| 3 | `EVT-000003` `OrderShipped` | ignores | ignores (its own output) | commits: onHand 5 to 3, reserved 2 to 0 | applies `SHIPPED` | `SHIPPED` |

After step 3 the queue is empty, `publish` returns, `OrderService.place` re-reads the order and the client gets 201 with `status` `SHIPPED`, `totalMinor` 50000 (no tax: tax lives only
on the invoice). The log has 3 events x 4 subscribers = 12 delivery records, all `DELIVERED` (PREDICTED; `ModularBehaviourTest.standardOrderEndsShippedWithThePinnedNumbers`).
Prediction wrong if the answer is `CONFIRMED`: a listener failed (see I3), or the lab failure switch is still armed from an earlier experiment.

### B2. Public API or internal? (ILLUSTRATIVE exercise with an answer key)

Classify each class: `OrderingApi`, `OrderView`, `OrderService`, `OrderStatus`, `PlaceOrderCommand`, `OrderSubscriber`, `OrderController`, `FulfilmentPort`, `HttpFulfilmentPort`,
`ShipmentReceipt`, `EventPublisher`, `InProcessEventBus`, `InMemoryInventory`, `StockView`.

Answer: PUBLIC API (module root package): `OrderingApi`, `OrderView`, `PlaceOrderCommand`, `FulfilmentPort`, `ShipmentReceipt`, `StockView`. INTERNAL (`m.internal..`): `OrderService`,
`OrderStatus`, `OrderSubscriber`, `OrderController` (`ordering.internal.web`), `HttpFulfilmentPort` (`fulfilment.internal.remote`), `InMemoryInventory`. SHARED KERNEL: `EventPublisher`
(port that modules call). PLATFORM (composition root): `InProcessEventBus` implements the kernel's port. The tricky ones: `OrderStatus` is a public enum inside `internal` on purpose (no other
module may name it; the API exposes the state as the String `status` of `OrderView`), and `FulfilmentPort` is public because it IS the contract of the extraction point, while its two
implementations are internal.

### B3. Which transitions are allowed? (ILLUSTRATIVE, check against `OrderStatus.canMoveTo`)

For each pair predict allowed or refused, and what the HTTP API or the subscriber does with a refusal.

| From \ To | CONFIRMED | INVOICED | SHIPPED | CANCELLED |
|---|---|---|---|---|
| CONFIRMED | refused | allowed (event `InvoiceIssued`) | refused (no direct jump) | allowed (`POST .../cancel`, 200) |
| INVOICED | refused | refused | allowed (event `OrderShipped`) | refused (cancel answers 409 `invalid_transition`) |
| SHIPPED | refused | refused | refused | refused (409) |
| CANCELLED | refused | refused (a late `InvoiceIssued` is ignored and counted) | refused (a late `OrderShipped` is ignored and counted) | refused (a second cancel answers 409) |

Two details. The cancel endpoint answers 404 `order_not_found` for an unknown or malformed id and 409 `invalid_transition` when the order is not `CONFIRMED`. A refused event move never
raises: `OrderSubscriber` calls `store.recordDuplicateIgnored()` and returns, which is why the counter is called `duplicateEventsIgnored` although it also counts too-late events.

### B4. Reserve by hand (ILLUSTRATIVE; S07-03 does it by script)

Fresh state: P1 on hand 5, P2 on hand 1. Predict every answer and the stock after each step.

| Step | Request | Answer | Stock after (P1 / P2: onHand, reserved) |
|---|---|---|---|
| 1 | 1 x P1 and 2 x P2 | 422 `insufficient_stock` (first failing line in line order is P2: asks 2, available 1) | P1 5, 0 / P2 1, 0 (the P1 line was NOT reserved) |
| 2 | 2 x P2 only | 422 `insufficient_stock` | unchanged |
| 3 | 1 x P2 | 201 and, normally, `SHIPPED` | P2 onHand 0, reserved 0 (committed on shipping) |
| 4 | 1 x P2 again | 422 `insufficient_stock` (available 0) | unchanged |
| 5 | P1 twice in one request | 422 `invalid_lines` (checked BEFORE stock) | unchanged |

Step 1 is the all-or-nothing rule: a reservation that applied the P1 line and then failed on P2 would leave P1 reserved for an order that does not exist; `ConsistencyReport` would flag
it (`reserved(product)` must equal the quantity in orders `CONFIRMED` or `INVOICED`). Rejected orders may burn an order id (known defects 16 and 19), so do not assert the next id.

---

# Tier 2: Intermediate

## 2.1 Public API versus `internal`: three rules, three reasons

**In a kid's words.** The shop front has a sign saying what you may ask for. The sign is part of the shop. If the sign mentioned the back-room shelf by its secret code, every
customer would learn that code and the shop could never rearrange the back room.

**The pain.** An API method that returns an internal class forces every caller to import it. One rename in the back room then breaks every other module.

**Precisely.** Three rules protect the boundary, and they catch different mistakes:

| Rule | Statement | Mistake it catches |
|---|---|---|
| MR1 (five rule factories, one per module) | No class outside module `m` uses `m.internal..` | billing imports `ordering.internal.Order` |
| MR5 (five) | The API classes of `m` do not depend on `m.internal..` | `OrderingApi` has a method returning an internal type (the API leaks) |
| MR8 (one) | `@RestController` classes reside in `..internal.web..` or `..platform.web..` | a controller put in an API package, making the web stack part of the published API |

MR1 judges who USES an internal package; MR5 judges what the API EXPOSES; MR8 keeps the HTTP edge inside the private part. None of them forbids a module from calling another
module's PUBLIC API: that is the job of MR3 (2.2).

**In OrderTown.** The rules are static factories in [ArchitectureRules](../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java); `ModuleBoundaryTest` runs
each one as its own test method (21 rule tests plus 6 guard tests, 27 declared) so a red test names the rule. Package patterns are fully qualified on purpose: ArchUnit matches
dependency TARGETS by name, so a loose `..web..` would also match `org.springframework.web`. Check C-08 (verify on the Mac).

**When NOT to use it.** MR5 is cheap for this size; MR1 per module is five near-identical rules, one helper method `internalIsPrivate(m)` away from a loop. You may prefer one combined
rule for a 30-module system, at the price of a failure message that names less.

## 2.2 The allowed edges, and why only two calls exist

**In a kid's words.** Which shop may phone which shop? The toy counter may phone the price list shop and the stockroom, because it needs an answer NOW ("how much?", "is it in stock?").
Everything else is a note on the notice board. The cashier never phones the delivery bay.

**The pain.** In the baseline the order service calls billing, billing calls back, and the stock service reads the order repository: the call graph has a cycle (PREDICTED `area_cycles` 1).

**Precisely.** The module map is a directed graph. OrderTown pins it (ADR-005): `ordering` to `catalog`, `inventory` and `shared`; `catalog`, `inventory`, `billing`, `fulfilment` to
`shared` only; `shared` to nothing; `platform` to every module API and `shared`; modules never to `platform`. A synchronous call is allowed only when the caller needs the answer to
decide (price, reservation); everything that happens AFTER the order is confirmed travels as an event. That keeps the graph acyclic by construction (rule MR2) and keeps the
number of edges small.

| Edge | Why it is allowed | Rule that forbids the others |
|---|---|---|
| ordering to catalog (`CatalogApi.find`) | the price is needed before the order exists | MR3 ordering |
| ordering to inventory (`InventoryApi.reserve`) | the order must fail at once with 422 if stock is short | MR3 ordering |
| everything to shared | the published language | MR3 shared (shared depends on nothing) |
| platform to all module APIs (`ConsistencyReport`, `LabController`) | the composition root observes and wires | MR7 forbids the reverse |
| module to platform | never | MR7 |

A subtle point: the bus finds its subscribers through Spring (`ObjectProvider<EventSubscriber>`), a shared-kernel interface, so `platform.bus` has no static dependency on
`billing.internal`. Wiring by interface type is invisible to ArchUnit and is exactly what keeps platform legal.

**In OrderTown.** `OrderService` is the only class of `ordering` that calls other modules, and only `CatalogApi` and `InventoryApi`. `BillingSubscriber` depends on `InvoiceService`
(same module) and on the kernel's `EventPublisher`; it never names `InProcessEventBus`.

**When NOT to use it.** If the synchronous edge count creeps up (ordering calls billing "just this once"), the graph drifts back to the baseline. Let MR3 fail the build instead of arguing in review.

## 2.3 The bus in detail: FIFO, isolation, a sticky switch, redelivery

**In a kid's words.** The caretaker has a queue of notes. Only one caretaker walks at a time. Notes written while walking join the back of the queue. If a shop door is locked the caretaker
records "billing: failed" and the same note is still delivered to the other shops. The caretaker never tells the customer at the front door about a locked back door.

**The pain.** If a subscriber's exception reached the publisher, a bug in billing would turn an order into a 500 although stock was reserved and the order stored.

**Precisely.** Five behaviours of `InProcessEventBus`, each pinned by `InProcessEventBusPlainTest` (14 tests):

| Behaviour | How the code does it | Test (PREDICTED to pass) |
|---|---|---|
| Envelope | `publish` assigns `EVT-%06d` and the clock time truncated to seconds, appends to the `EventLog` (at most 1000), enqueues | `publishAssignsSequentialIdsAndSecondsTimeAndDeliversToEverySubscriber` |
| FIFO with one loop | `enterLoop()` makes the first caller the draining thread; events published by handlers are only enqueued and delivered after the current event | `anEventPublishedByAHandlerIsDeliveredAfterTheCurrentEventFinished`, `deliveryIsFifoAlsoForEventsPublishedByEventsPublishedByHandlers` |
| One bus-wide lock | a `ReentrantLock` held around `publish`, `redeliver`, `redeliverFailed`: two requests never interleave deliveries (known defect 17) | `exclusiveSectionsAreReentrantReleaseTheLockOnFailureAndMayPublish` |
| Isolated delivery | `deliver` catches `RuntimeException`, records `FAILED` with the exception CLASS NAME only | `aFailingSubscriberIsIsolatedAndRecordedFailedWithTheClassNameOnly` |
| Sticky failure switch | `FailureSwitch.failIfArmed(name)` throws BEFORE the subscriber runs; stays armed until `none` or a reset | `theInjectedFailureIsThrownBeforeTheSubscriberCodeRuns`, `theInjectedFailureIsStickyAndTheResetClearsItTheLogAndTheSequence` |
| Redelivery | `redeliver(eventId)` to EVERY subscriber (no new id); `redeliverFailed()` only to the failed pairs, oldest event first | `redeliverSendsTheEventToEverySubscriberAgainWithoutANewId`, `redeliverFailedRetriesOnlyTheFailedPairsInEventOrder` |

Two wiring details worth knowing. The bus cannot take the subscriber list in its Spring constructor because the subscribers depend on `EventPublisher` (the bus): a constructor cycle.
It takes a lazy supplier (`provider.orderedStream().toList()`) called once on the first delivery (`theSubscriberListIsLookedUpLazilyAndOnlyOnce`). And only the failure of a
`RuntimeException` is isolated: an `Error` would end the loop and the `finally` clears the queue.

**In OrderTown.** The lab surface: `POST /lab/fail?listener=billing|fulfilment|inventory|ordering|none` (sticky), `POST /lab/redeliver?eventId=EVT-000001`, `POST /lab/redeliver-failed`,
`GET /lab/events`, `GET /lab/consistency`. All of them need `ordertown.lab.enabled=true` (else 404 `not_found` BEFORE the guard), a `Host` of `127.0.0.1:20701` or `localhost:20701` (else 403
`forbidden_host`), and for POST the header `X-OrderTown-Lab: 1` (else 400 `lab_header_required`).

**When NOT to use it.** An in-process synchronous bus gives no durability, no back-pressure and no parallelism. When a handler takes a second, every order takes a second. It teaches
the vocabulary; a broker with an outbox is the next step (Week 08 builds on the event vocabulary).

## 2.4 Idempotent consumers: two keys, and when to write them down

**In a kid's words.** The cloakroom clerk keeps a list of ticket numbers already handled (key one: the ticket) and also looks at the coat itself ("this coat is already out", key two: the
state of the thing). Writing the ticket on the list too early is a mistake: if you wrote "17 handled" and then dropped the coat, ticket 17 could never be served again.

**The pain.** Mark-then-act versus act-then-mark decides what a failed first attempt means. If the consumer marks the event processed and THEN fails, a redelivery is a silent no-op and
the work is lost.

**Precisely.** There are two protective keys: the EVENT ID (this envelope was applied) and the ORDER STATE (the thing the event wants to change is no longer in the right state). The write-down
rule: remember an event id only AFTER the effect was applied, so a failure before the effect leaves the event deliverable again. The subscribers differ, and one of them deviates
on purpose (known defect 23):

| Subscriber | Remembers the event id | Second key | Redelivery after a failure |
|---|---|---|---|
| `OrderSubscriber` (ordering) | after the transition was APPLIED | the state machine (`canMoveTo`); refused move is ignored and counted | takes effect when the missing predecessor has come |
| `InventorySubscriber` (inventory) | after `commit` / `release` returned true | the reservation state `ACTIVE`, `COMMITTED`, `RELEASED` | takes effect |
| `FulfilmentSubscriber` (fulfilment) | for `InvoiceIssued` after the shipment was recorded; for `OrderConfirmed` and `OrderCancelled` at once (nothing can fail after) | cancelled or already shipped | a `FulfilmentUnavailableException` propagates, the id is NOT marked, a redelivery retries |
| `BillingSubscriber` / `InvoiceService` (billing) | BEFORE it acts (`store.markProcessed` first) | invoice already exists, order cancelled | a failure between the stored invoice and the published `InvoiceIssued` leaves the follow-up unpublished and a redelivery of the same event a no-op (defect 23) |

**In OrderTown.** The processed sets live in the subscribers (or their module stores), NOT in the bus; the lab reset clears them (`Resettable`). The ignored counters are visible as
`duplicateEventsIgnored` in `GET /lab/consistency`: `{"billing":N,"fulfilment":N,"inventory":N,"ordering":N}`.

**When NOT to use it.** If the operation is naturally idempotent (setting a status to a value), the extra set is redundant; the order-state check already covers `OrderSubscriber` almost
entirely. Keep the event-id set where the effect is not naturally repeatable (issue an invoice).

## 2.5 Eventual consistency: the register that is tidied after the bell

**In a kid's words.** The teacher marks the paper register at the door. The canteen list is updated after the bell rings. For a few minutes the two lists disagree, and that is fine,
as long as the canteen list always catches up. A MISTAKE is when the lists still disagree after tidy-up time.

**The pain.** With a synchronous chain there is no "later": either everything happened or the request failed in the middle (baseline: 500 `order_failed`, order `CONFIRMED`, stock reserved,
no way to heal except a manual cancel). With events there is a window in which the state is partial but recoverable, and a client can read `CONFIRMED` after a 201.

**Precisely.** Eventual consistency promises that if no new updates arrive, all copies converge. It needs three things: the intermediate state is allowed by the invariants, the missing
work is recorded (a `FAILED` delivery), and a recovery path exists (redelivery) that is safe to repeat (idempotent consumers). OrderTown separates two ideas in `GET /lab/consistency`:
`stuckOrders` (orders in `CONFIRMED` or `INVOICED`, informational, waiting for a listener) and `violations` (an invariant broke, `consistent` is `false`).

| Armed listener | What the client sees | Stock | `/lab/consistency` (PREDICTED) | Healed by |
|---|---|---|---|---|
| `billing` | 201, order `CONFIRMED` | on hand 5, reserved 2 | consistent true, stuckOrders 1 | `lab/fail?listener=none`, then `redeliver-failed` (billing issues the invoice, the chain continues to `SHIPPED`) |
| `fulfilment` | 201, order `INVOICED` | reserved 2 | consistent true, stuckOrders 1 | the same recovery; it works because redelivery is in event order: fulfilment first re-learns the lines from the failed `OrderConfirmed` (the switch fails a delivery BEFORE the subscriber runs, so nothing was remembered), then ships on `InvoiceIssued` |
| `inventory` | 201, order `SHIPPED` | on hand 5, reserved 2 (the commit was lost) | consistent FALSE: reserved(P1) should be 0, onHand(P1) should be 3 | recovery commits the reservation and restores the invariant |
| `ordering` | 201, order `CONFIRMED` while invoice and shipment exist | on hand 3 (inventory committed) | consistent false (hand-derived from the invariants: reserved is 0 and onHand is 3 while the order still counts as `CONFIRMED`) | recovery replays `InvoiceIssued` then `OrderShipped` in event order |

Read the third and fourth rows twice: a failed `inventory` or `ordering` listener produces a REAL violation until healed, because the other modules already moved on (known defect 4). Eventual
consistency is not "anything goes"; the report is the instrument that says which state is merely late and which is wrong. Tests: `ModularBehaviourTest` (`billingListenerFailureLeavesTheOrderConfirmedWithStockReserved`,
`inventoryListenerFailureLeavesTheStockReservedAndTheReportNamesViolations`, `orderingListenerFailureLeavesTheOrderConfirmedWhileInvoiceAndShipmentExist`); scenario S07-07 (50 assertions, modular part 30,
baseline part 20). Check C-10 (verify on the Mac).

**In OrderTown.** Because the bus is synchronous, `place` returns the state reached after all deliveries, so most clients see `SHIPPED` immediately; the window is visible only when a listener
failed. A real broker makes the window long and normal, which is why clients of such systems poll or get a callback.

**When NOT to use it.** Money movements that must be atomic (debit and credit) belong in one transaction, not in eventual consistency. Here the stock reservation IS atomic (one lock); only the
follow-up work (invoice, shipment, stock commit) is eventual.

## 2.6 Timeouts: the egg timer at a closed shop

**In a kid's words.** You knock on a shop door. You wait two minutes by the egg timer. If nobody comes, you leave a note and go home. You do not stand there for ever, and you do not assume
the shop is closed for good: it might be slow.

**The pain.** A remote call without a bound ties up the request thread. In this lab the bus runs on the caller's thread, so an unbounded wait for the fulfilment service would hang the customer's
`POST /orders` and, because of the bus-wide lock, every other order behind it.

**Precisely.** Every call across a process boundary needs a bound on connecting and a bound on waiting for the answer, and a decision for what a bounded failure means. `HttpFulfilmentPort`
sets a connect timeout (default 500 ms) and a request timeout (default 2000 ms), both validated at startup to lie between 100 and 10000 ms (`StartupChecks`). Anything unusual (I/O error,
timeout, interruption, a status other than 200 and 201, an oversized or malformed body, a missing field, a receipt for another order) becomes one `FulfilmentUnavailableException`. There is
no retry and no circuit breaker (known defect 10); a retry is the lab redelivery.

| Situation | Client of `POST /orders` sees | Delivery record | Order |
|---|---|---|---|
| service healthy | 201 `SHIPPED` | fulfilment `DELIVERED` | `SHIPPED` |
| service in `FAIL` mode (503) | 201 | fulfilment `FAILED` | `INVOICED` |
| service in `SLOW` mode (4000 ms) against the 2000 ms request timeout | 201 after about 2 seconds (PREDICTED; S07-10 asserts at least 1500 ms and at most 9999 ms) | fulfilment `FAILED` | `INVOICED` |
| service not running (connection refused) | 201, fast failure (PREDICTED) | fulfilment `FAILED` | `INVOICED` |

Upper bound of one remote attempt in the worst case: about connect timeout plus request timeout, 500 + 2000 = 2500 ms (ESTIMATE; the JDK client applies the two bounds to different phases).
The request timeout bounds the wait for the response, not a slow body, and the 64 KiB cap is checked after buffering (known defect 22). Measurement of the added latency in remote mode is
BLANK until measured: PREDICTED direction, at least one extra loopback HTTP round trip per order; it would be wrong only if the call were made asynchronously, which it is not.

**In OrderTown.** The customer never gets a 5xx for a fulfilment problem, because the bus isolates the exception; the cost is that the order is `INVOICED` until redelivery. Scenario S07-10
(37 assertions) checks the bound; the unit-level proof is `HttpFulfilmentPortAdapterTest.aSlowServerBeyondTheReadTimeoutIsGivenUpOnWithinABound` against a fake JDK `HttpServer`. Check C-13.

**When NOT to use it.** A timeout that is too short abandons calls that would have succeeded and creates the ambiguity of 3.5; one that is too long lets a slow dependency drain your threads.
Choose from the dependency's measured latency (Week 12 treats timeouts, retries and circuit breakers; Week 15 the capacity numbers) and always pair a timeout with an idempotent operation on the other side.

## 2.7 ArchUnit as a fitness function, and why you must try to break it

**In a kid's words.** A security guard stands at the door of the staff-only room all day and all night. To be sure the guard really notices, once in a while you send a friend without a pass to see
whether the alarm rings. A guard who has never been tested might be asleep.

**The pain.** A written rule ("do not import internals") decays in review. A rule that has never failed may judge an empty set (a typo in a package name) and pass forever.

**Precisely.** A fitness function is an automated check of an architectural property (Ford, Parsons, Kua: Building Evolutionary Architectures). ArchUnit evaluates rules over the imported class
files. A rule is evidence only if (a) it selects something (guard tests), (b) it passes on the real code (control test) and (c) it FAILS on a deliberate violation (probe tests).

| Probe class (test-only, in a `probe` package) | What it does wrong | Rules that must reject it |
|---|---|---|
| `billing.internal.probe.BillingTouchesOrderingInternal` | billing uses `ordering.internal` | MR1 (ordering), MR3 (billing) |
| `catalog.probe.CatalogDependsOnOrdering` | catalog calls the ordering API (a cycle with the real ordering to catalog edge) | MR2, MR3 (catalog); MR1 ACCEPTS it, on purpose |
| `shared.probe.SharedKernelUsesSpring` | the kernel uses Spring | MR4 |
| `ordering.probe.OrderingApiLeaksInternal` | the API exposes an internal type | MR5 (ordering) |
| `ordering.probe.OrderingUsesHttpClient` | ordering opens a `java.net.http` client | MR6 |
| `inventory.probe.InventoryDependsOnPlatform` | a module knows the composition root | MR7, MR3 (inventory) |
| `fulfilment.probe.FulfilmentDependsOnBilling` | fulfilment calls billing | MR3 (fulfilment) |

Seven probes, 13 probe tests: the control test (all 21 rules pass on production), the isolation test (no probe is in the production import), and 11 rejections or acceptances (two probe-rule
pairs for billing, three for catalog counting the MR1 acceptance, one each for shared, ordering API, HTTP client, plus two for inventory and one for fulfilment). The import technique matters
(known defect 7): ArchUnit judges only what it imported, and a rule about the ACCESSED side (MR1) or about slices (MR2) needs both ends. So the probe test imports the whole production set
(`DoNotIncludeTests`), then re-imports it class by class PLUS the single probe with `importClasses(Class...)`. Importing the probe package alone would show a dependency on a class that is not in the set.

**In OrderTown.** `ModuleBoundaryTest` (27 declared), `ModuleBoundaryViolationProbeTest` (13), scenario S07-05 (10 assertions, two test classes x 5). All PREDICTED to pass, none executed; whether ArchUnit
1.4.1 fails or passes on an empty selection is UNVERIFIED (C-02), which is exactly why the guards exist. Check C-08: verify on the Mac.

**When NOT to use it.** A fitness function that fails for a style reason nobody agrees with trains people to disable it. Keep the rule set small enough that every failure message is a real design
statement, and write the `because(...)` text for the reader who sees it at 2 a.m.

## 2.8 Coupling metrics: counting the wires between rooms

**In a kid's words.** Look at the back of a computer: a few neat cables that go room to room is easy to move; a ball of tangled wires where every plug touches every other plug cannot be moved at all.
The Coupling tool counts the wires that cross the walls between rooms. It does not say which house is nicer; it says how many wires there are.

**The pain.** "The baseline feels tangled" is an opinion. Without a number the argument is endless; with a number, the argument is about the number's meaning.

**Precisely.** `tools/Coupling.java` is a single-file JDK program: it strips comments and strings, reads import lines and same-package class names as words, and prints per app (flat output
`app.<name>.<key>=<value>`, or a table). Keys, in output order: `classes`, `areas_with_classes`, `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `fan_out_max`, `fan_out_avg_x100`,
`cross_area_internal_refs`, `main_files`, `main_lines`, `test_files`, `test_methods`, `tests_plain`, `tests_with_spring`. The reference metrics use MAIN sources only. The modular app is read with
STYLE `package` (area = the module package segment), the baseline with STYLE `name` (area from class-name keywords: Catalog or Product, Inventory or Stock, Invoice or Billing, Shipment or Fulfil, Order,
first match wins; `Json`, `Api`, `Lab`, `Startup`, `Baseline*Application` are `other`).

| Key | Meaning | PREDICTED modular | PREDICTED baseline | Measured (BLANK) |
|---|---|---|---|---|
| `classes` / `main_files` | top-level classes and main `.java` files | about 70 | about 37 files | |
| `area_edges` | distinct directed pairs of different areas with a reference | 2 (ordering to catalog, ordering to inventory) | about 8 | |
| `bidirectional_area_pairs` | pairs with an edge both ways | 0 | about 3 | |
| `area_cycles` | strongly connected components with more than one area | 0 | 1 | |
| `fan_out_max` | most distinct classes of OTHER areas referenced by one class | about 3 | about 7 | |
| `cross_area_internal_refs` | references into another module's `internal` (package) or to another area's `Repository` or `Record` (name) | 0 | about 13 | |

These are hand estimates by the reviewers (UNVERIFIED); replace them by your own run of `bash scripts/compare.sh --format table` (working directory `week-07`, JDK 21 on the `PATH`, check C-15). The
tool never claims a verdict; scenario S07-12 asserts only the directions (cycles 0 versus above 0, internal references 0 versus above 0). Limits are in 3.7 and in
[ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md).

**In OrderTown.** Because `shared` and `platform` are area `other`, they are excluded from the edge counts. So a design that moves coupling INTO the shared kernel improves `area_edges` and hides the
dependency: read 3.6 and 3.7 before you trust a low number.

**When NOT to use it.** A metric that is not tied to a decision is decoration. Use it as a trend (does a pull request add an edge?), never as a score to optimise.

## Intermediate worked examples

### I1. Where does the change go? (ILLUSTRATIVE design exercise)

Decide the module, the files and the rule that guards each change. Then compare with the table.

| Change | Where it goes | What else changes | Boundary issue |
|---|---|---|---|
| Tax becomes 20 percent | `billing.internal.InvoiceService.taxOf` (`(subtotal*20+50)/100`) | the pinned numbers: invoice 60000 instead of 59000 in `OrderTownContract`, scenarios S07-01, S07-06, S07-09, S07-10, S07-11 and the baseline's own copy of the rule | none in the modular app; in the baseline the rule lives in its own billing service, so a second place to edit |
| A new notification when an order ships | a NEW module `notification` with an `EventSubscriber` bean in `notification.internal` | `ArchitectureRules.MODULES` and the MR3 rules for the new module; no edit in any existing module | the bus picks the subscriber up by type; MR1 to MR8 must be extended, otherwise the guard tests cannot see the new module |
| Ordering needs the customer's credit status owned by billing | forbidden edge `ordering` to `billing` (MR3) | options: carry the fact in an event, add a deliberate edge with an ADR and a rule change, or move the fact | the build fails first, the design discussion second |
| A new carrier name | `fulfilment.internal.local.LocalShipmentLedger` AND the service's `ShipmentRules` | the shared `ShipmentContract` | the two copies can drift (known defect 11); only the contract and S07-09 catch it |

### I2. Break a boundary on purpose (ILLUSTRATIVE; do it on a scratch copy, never commit)

1. In `billing.internal.InvoiceService` add an UNUSED import of `com.senior.ordertown.ordering.internal.Order`. PREDICTED: the rules stay green (an unused import is not in the class file; the same lesson as Week 06).
2. Now use it: declare a field `Order lastOrder;`. PREDICTED: `mr1OrderingInternalIsPrivate` and `mr3BillingDependsOnSharedOnly` fail; the message of each names the class and the rule text;
   `mr2TopLevelSlicesAreFreeOfCycles` stays green (ordering does not depend on billing, so no cycle).
3. Revert every edit. Lesson: one violation, two rules, two different reasons (internals versus declared edges). Wrong if the rules stay green: the field was optimised away or a rule judges an empty selection (the guard tests should have said so).
   Command (working directory `week-07`, verify on the Mac): `bash scripts/test.sh modular --tests ModuleBoundaryTest`.

### I3. Arm a listener, order, heal (ILLUSTRATIVE, run on the Mac)

Predict each answer before you run it. Working directory `week-07`; the app runs with `--lab`.

```bash
# working directory: week-07
bash scripts/start.sh --app modular --lab
curl -sS -X POST -H 'X-OrderTown-Lab: 1' 'http://127.0.0.1:20701/lab/fail?listener=billing'
curl -sS -X POST -H 'Content-Type: application/json' --data-raw '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}' http://127.0.0.1:20701/api/v1/orders
curl -sS http://127.0.0.1:20701/api/v1/stock/P1
curl -sS http://127.0.0.1:20701/lab/consistency
curl -sS -X POST -H 'X-OrderTown-Lab: 1' 'http://127.0.0.1:20701/lab/fail?listener=none'
curl -sS -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/redeliver-failed
curl -sS http://127.0.0.1:20701/api/v1/orders/ORD-000001
bash scripts/stop.sh modular
```

PREDICTED: `{"failingListener":"billing"}`; the order answers 201 with `"status":"CONFIRMED"`; stock P1 `{"productId":"P1","onHand":5,"reserved":2,"available":3}`; consistency `"consistent":true` with `"stuckOrders":1`;
`{"failingListener":"none"}`; `redeliver-failed` answers `"redelivered":1` and `"stillFailing":0` (the scenario asserts at least 1); the order is then `SHIPPED`. Wrong if the order is `SHIPPED` at once: billing was
not armed (the switch is checked before the subscriber runs); wrong if the POST answers 400 `lab_header_required`: the header is missing.

### I4. Read the Coupling output before you run it (ILLUSTRATIVE)

Predict which cells are zero, then run `bash scripts/compare.sh --format table` (verify on the Mac) and write every surprise down. Cells you can predict: modular `bidirectional_area_pairs`, `area_cycles` and
`cross_area_internal_refs` are 0 (rules MR1, MR2, MR3 enforce the zeros in the build); baseline `area_cycles` is 1 because `BillingService` calls back into `OrderService` and `ShipmentService` into the
`OrderRepository`; `tests_plain` is the majority of the modular test files (the `*PlainTest` classes have no `org.springframework` import, check C-17). Prediction wrong if baseline `cross_area_internal_refs`
is 0: the name keywords did not match the repository classes, or the tool counted the wrong style.

### I5. Count the ignored events by hand (ILLUSTRATIVE, then check on the Mac)

After one standard order, redeliver `EVT-000001`, then `EVT-000002`, then `EVT-000003` (each answers `deliveries` 4). Derive `duplicateEventsIgnored` per subscriber from the code, then compare with `GET /lab/consistency`.

| Redelivered | billing | fulfilment | inventory | ordering |
|---|---|---|---|---|
| `EVT-000001` `OrderConfirmed` | +1 (event id already processed) | +1 (event id already processed) | 0 (not its type) | 0 (not its type) |
| `EVT-000002` `InvoiceIssued` | 0 | +1 (event id already processed) | 0 | +1 (id already applied) |
| `EVT-000003` `OrderShipped` | 0 | 0 (its own output) | +1 (id already applied) | +1 (id already applied) |
| Cumulative (PREDICTED) | 1 | 2 | 1 | 2 |

The invoice list still has one invoice, the shipment list one shipment, and P1 stays on hand 3, reserved 0 (consistent true). S07-06 asserts only that the counters GREW; the exact values are this hand derivation,
labelled PREDICTED, and they depend on the sequence of redeliveries you choose.

---

# Tier 3: Advanced

## 3.1 Redelivery order and causality: the hazard of known defect 18

**In a kid's words.** Two notes were pinned while the cashier was away: "order 1 confirmed" and later "order 1 cancelled". When the cashier returns, the caretaker hands over the notes
oldest first. The cashier reads "confirmed", writes an invoice, and only then reads "cancelled". The invoice now exists for an order nobody wants. If the caretaker had handed over the
cancellation first, the cashier would have thrown the confirmation away.

**The pain.** At-least-once recovery plus per-subscriber event order is NOT causal order across event types. `redeliver-failed` replays, per subscriber, in event order, which is the order in which the
facts happened, but the subscriber missed BOTH facts and handles them in the wrong frame of mind.

**Precisely.** Idempotence handles duplicates; it does not handle reordering or gaps. A consumer that acts on a fact must also know whether a later fact has overtaken it. Fixes are a per-aggregate
version or sequence in the event (the consumer compares it), ordered delivery per aggregate (an outbox that replays per order with cancellation visible), a compensating action (void the invoice), or a synchronous
question to the owner of the state ("is this order still open?"). The last one is a new module edge and needs an ADR, because MR3 forbids billing to ordering today.

| | Part A: cancellation seen first (the designed path) | Part B: recovery in log order (the hazard, known defect 18) |
|---|---|---|
| Steps | arm billing; order (201 `CONFIRMED`); cancel (200 `CANCELLED`, stock released); disarm; redeliver `EVT-000002` (`OrderCancelled`) then `EVT-000001` (`OrderConfirmed`) | the same arming, order, cancel, disarm; then `POST /lab/redeliver-failed` |
| What billing does | marks the order cancelled, then ignores the late `OrderConfirmed` and counts it | handles `EVT-000001` first: not yet cancelled, so it issues `INV-000001` and publishes `InvoiceIssued`; then `EVT-000002` marks the order cancelled, too late |
| Others | fulfilment had already marked it cancelled (it was not armed) and ignores `InvoiceIssued`; ordering refuses `CANCELLED` to `INVOICED` | the same, so no shipment, order stays `CANCELLED` |
| Result (PREDICTED) | no invoice, no shipment, stock on hand 5 reserved 0, consistent true, billing and fulfilment ignored counters grew | an invoice for a `CANCELLED` order, consistent FALSE (the invariant "no `CANCELLED` order has an invoice or a shipment") |
| Pinned by | `lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment`, S07-08 Part A (25 assertions) | `redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt`, S07-08 Part B (10 assertions) |

This is documented as OPEN ([17 Verification](17-VERIFICATION.md) section 8 item 18). Part B pins a flaw: do not copy it. If someone fixes the code, Part B's expectations and `ModularBehaviourTest` must be updated together
(the header of S07-08 says so). The lesson for design reviews: for every consumer ask "what if I see this event after its successor?" and "what if I never see its predecessor?".

**In OrderTown.** `BillingSubscriber` and `InvoiceService.orderCancelled`/`issueFor` hold the cancelled-order set; `FulfilmentSubscriber` and `InventorySubscriber` hold their own. `ConsistencyReport` is the detector.

**When NOT to worry.** If your bus guarantees ordered delivery per aggregate and consumers never miss events (a log, not a queue with lossy listeners), this hazard does not arise; the lab creates it on purpose
by making a listener fail on two events.

## 3.2 The reservation under concurrency, and the one lock order

**In a kid's words.** Two people try to grab the last cupcake at the same moment. If the baker checks "is there one?" for each of them and only then hands it over, both hear "yes" and fight over it. The cure is
a rule that only one person is served at a time at the cake counter.

**The pain.** A check-then-act without mutual exclusion lets two orders pass the stock check on a stock of 1, and `reserved` becomes 2 against `onHand` 1: the invariant `reserved <= onHand` breaks, and
`GET /lab/consistency` would say so.

**Precisely.** The inventory is guarded by one monitor (`synchronized (lock)` in `InMemoryInventory`); `reserve` holds it for check AND apply. Two locks exist in the process, the inventory lock and the bus lock
(`ReentrantLock`). Deadlock needs two threads taking the same two locks in opposite orders, so the lab keeps one order: the bus lock first, any module lock second. `OrderService.place` calls `inventory.reserve` and
RELEASES the inventory lock before `publish` takes the bus lock; the subscribers run under the bus lock and take the inventory lock inside `commit` or `release`; the lab's `callExclusively` takes the bus lock and then
reads module APIs. No code path takes a module lock and then waits for the bus lock (PREDICTED by reading; `InMemoryInventory` never calls the bus).

| Scenario | Threads | PREDICTED outcome |
|---|---|---|
| Ten parallel orders of 1 x `P2` (stock 1) | 10 | exactly one 201, nine 422 `insufficient_stock`, exactly one order, `P2` available never below 0, consistent true (S07-03, burst 1) |
| Eight parallel orders of 1 x `P1` (stock 5) | 8 | exactly five 201 and exactly three 422 `insufficient_stock`, P1 ends on hand 0 and reserved 0 (the winners were shipped synchronously), consistent true (S07-03, burst 2) |
| The same race WITHOUT the lock (experiment A4) | 10 | two or more winners are possible, `reserved` above `onHand`, consistency reports a violation |

Known limits: a short window exists between `reserve` and `store.add` (defect 20), so a consistency report read during a concurrent order may show a transient mismatch; every order is serialised (defect 17); rejected orders burn
ids (defects 16, 19). Check C-07 (verify on the Mac).

**In OrderTown.** `InMemoryInventory` (one lock, phases, reservation states), `ModularContractTest` (the shared `OrderTownContract` suite), S07-03. Plain tests: `InMemoryInventoryPlainTest`.

**When NOT to use it.** One lock is a lab choice. For real throughput use per-product locks, optimistic version columns or a single-writer design, and measure; the lab claims no number.

## 3.3 Extraction behind `FulfilmentPort`: the strangler move

**In a kid's words.** You want to move the delivery bay to another town. First you put a window in the wall and agree that every parcel is handed through the window (the port). Then you build the new bay
in the other town behind an identical window. Then you swap the window to point at the new bay. The shops never notice, because they only ever talked to the window. The post van and the road are new problems.

**The pain.** Extracting a module that other modules reach into (as in the baseline) means rewriting every caller. Extracting one that hides behind an interface means writing one new adapter.

**Precisely.** The strangler fig pattern replaces a part of a system gradually behind a stable interface, routing calls from the old implementation to the new one until the old can be retired. OrderTown performs the
FIRST steps and is honest about the rest:

1. Make the seam explicit: `FulfilmentPort.ship(ShipmentRequest)`, idempotent per order id, throwing `FulfilmentUnavailableException`. Done.
2. Pin the behaviour behind the seam with a contract suite: `ShipmentContract` (20 tests) runs against the service. Done.
3. Build the service with its OWN copy of the rules (`ShipmentRules`, `InMemoryShipmentStore`): no shared code, so drift is possible (known defect 11).
4. Switch by configuration: `ordertown.fulfilment.mode=remote` makes `PortSelection` create `HttpFulfilmentPort` instead of `LocalFulfilmentPort`. `FulfilmentSubscriber`, the events and every other module are untouched.
5. Compare behaviours (S07-09, 30 assertions). Not done in the lab: gradual routing (the switch is all or nothing per process), retiring the local adapter, moving the data.

```mermaid
sequenceDiagram
    participant C as "Client (curl, simulated)"
    participant M as "Modular app :20701 (one JVM)"
    participant B as "InProcessEventBus (in memory)"
    participant F as "FulfilmentSubscriber"
    participant H as "HttpFulfilmentPort"
    participant S as "fulfilment-service :20703 (separate JVM, simulated service)"
    C->>M: "POST /api/v1/orders"
    M->>B: "publish OrderConfirmed, then InvoiceIssued (queued)"
    B->>F: "on(InvoiceIssued)"
    F->>H: "port.ship(orderId, lines)"
    H->>S: "POST /api/v1/shipments (connect 500 ms, request 2000 ms)"
    S-->>H: "201 receipt (or 503, or silence)"
    H-->>F: "ShipmentReceipt or FulfilmentUnavailableException"
    F->>B: "publish OrderShipped (only on success)"
    B-->>M: "all deliveries done (a failure is recorded FAILED)"
    M-->>C: "201 order (SHIPPED, or INVOICED if the call failed)"
```

What the change costs, as a checklist (all PREDICTED directions, none measured): one more process to start and monitor, a network hop per order, three new failure modes (refused, slow, 5xx), a retry story (only
manual redelivery here), a contract that can evolve (3.4), duplicated state (the monolith keeps its own `ShipmentView`; S07-09 asserts the shipment exists in BOTH processes with the same id), and a parity gap: the local port
is idempotent by order id alone while the service answers 409 `shipment_conflict` for the same order with different lines (known defect 24; only S07-09 compares the common cases, defect 12).

**In OrderTown.** Classes: `FulfilmentPort`, `LocalFulfilmentPort` plus `LocalShipmentLedger`, `HttpFulfilmentPort`, `PortSelection` (a fourth bean refuses an unknown mode with a message naming the property),
`StartupChecks`. Scenarios S07-09 to S07-11. Check C-12 to C-14 (verify on the Mac).

**When NOT to use it.** If the module does not need its own scaling, release cycle or failure isolation, extraction only adds the three failure modes. The lab shows how cheap the SEAM is when boundaries are
enforced, not that extraction is the right next step ([ADR-016](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md), [ADR-010](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md)).

## 3.4 Tolerant reader and backward-compatible evolution

**In a kid's words.** A parcel arrives with an extra new sticker on it: "estimated delivery in 2 days". A good receiver reads the address label, which it needs, and ignores the new sticker. But if the address label
is missing, a good receiver refuses the parcel instead of guessing.

**The pain.** If the monolith failed on any unknown field, the service could never add a field without a coordinated release of both. If the monolith accepted anything, a renamed field would silently produce an
empty tracking code.

**Precisely.** A tolerant reader ignores what it does not know and insists on what it needs. A compatible evolution only ADDS optional things (a field), never removes, renames or retypes. The `fulfilment-service` in
`EVOLVED` mode appends `"estimatedDeliveryDays":2` after `status` in every shipment object. `HttpFulfilmentPort.parse` reads exactly five required fields (`shipmentId`, `orderId`, `carrier`, `trackingCode`, `status`; each must
be a non-blank string), ignores the rest, accepts only 200 and 201, checks that the receipt is for the order it asked about, and caps the body at 64 KiB. The unknown field does not leak: `ShipmentReceipt` has five components,
so the monolith's own `ShipmentView` and its `GET /api/v1/shipments/{orderId}` never show it (S07-11, 17 assertions). The service itself is STRICT in what it accepts (unknown request properties give 400 `invalid_request`):
tolerant on reading answers, strict on reading requests.

| Change in the service | Compatible? | PREDICTED effect on the monolith |
|---|---|---|
| add `estimatedDeliveryDays` (EVOLVED mode) | yes | ignored, order ships as before |
| rename `trackingCode` to `tracking` | no | `FulfilmentUnavailableException` "lacks the field trackingCode": loud failure, order stays `INVOICED` |
| change `status` from text to an object | no | the same loud failure (the field must be a string) |
| answer 202 instead of 201 | no | refused as unavailable (only 200 and 201 are accepted) |

**In OrderTown.** `HttpFulfilmentPortAdapterTest` (20 tests, fake JDK `HttpServer`): `anUnknownFieldIsTolerated`, `everyRequiredFieldIsEnforced`, `aBlankOrNonTextualFieldIsRejected`,
`aBodyLargerThanTheCapIsRejectedEvenWhenItIsValidJson`; `ModularRemoteModeTest.anEvolvedShipmentWithAnUnknownFieldIsReadTolerantlyAndTheFieldDoesNotLeak`; scenario S07-11 asserts that the required fields still hold in `EVOLVED` mode and that the extra field is visible on the service response but absent from the monolith's shipment view. Check C-14.

**When NOT to use it.** A tolerant reader can hide a producer's slow drift (new fields no one reads). Pair it with a contract test that fails on the REMOVAL of a field you rely on, and review the contract when
the consumer starts to need a new field.

## 3.5 Remote failure semantics: the ambiguous timeout

**In a kid's words.** You post a letter and wait for a reply by the egg timer. The timer rings with no reply. Did the letter get lost, or did the shop receive it and the reply is stuck in the post? You cannot tell. If
you post the same letter again and the shop would then deliver the parcel twice, you have a problem. If the shop checks the order number first and says "I already sent that one", posting again is safe.

**The pain.** The timeout tells the caller only that it stopped waiting, not whether the work happened. A retry is safe only when the operation is idempotent on the other side.

**Precisely.** In `SLOW` mode (4000 ms delay) against the 2000 ms request timeout the monolith gives up after about two seconds and records the fulfilment delivery `FAILED`, leaving the order `INVOICED`. The service, which
may still finish the abandoned request, can hold a shipment the monolith does not know about. After the service returns to `NORMAL`, `redeliver-failed` sends the same `InvoiceIssued`; the port posts the same order id and lines; the
service sees an existing shipment for the same lines and answers 200 with `Idempotent-Replay: true` and the SAME body. The monolith records that receipt and publishes `OrderShipped`. One shipment per order, whichever of the two attempts created it.

| Failure at the port | Port raises | Fulfilment delivery | Order | Heals by redelivery? |
|---|---|---|---|---|
| connection refused, connect timeout | unavailable | `FAILED` | `INVOICED` | yes, once the service is up |
| silent service, timeout | unavailable (ambiguous: the work may have happened) | `FAILED` | `INVOICED` | yes, safely, because of idempotency per order id |
| 503 `service_unavailable` (FAIL mode) | unavailable | `FAILED` | `INVOICED` | yes after `NORMAL` |
| 409 `shipment_conflict` (same order, different lines) | unavailable (treated like any non-2xx) | `FAILED` | `INVOICED` | NO: it fails every time: there is no dead-letter queue, a poison event is retried forever |
| 200 with a receipt for a different order | unavailable | `FAILED` | `INVOICED` | needs a service fix |

Semantics, plainly: delivery is at-least-once only through manual redelivery; the observable effect is exactly-once only because the consumer and the port are idempotent. Remember too that in `FAIL` mode a request with the
wrong HTTP method answers 405, not 503 (known defect 21), and that there is no retry, circuit breaker or pool tuning (defect 10).

**In OrderTown.** `ModularRemoteModeTest` (8 tests): `serviceUnavailableLeavesTheOrderInvoicedWithTheDeliveryFailed`, `afterTheServiceRecoversRedeliverFailedShipsTheOrderExactlyOnce`,
`redeliveringInvoiceIssuedAfterShippingCreatesNoSecondRemoteShipment`; scenario S07-10 (37 assertions: FAIL 11, SLOW 7, recovery 19). Check C-13.

**When NOT to use it.** Do not read this as proof that exactly-once exists. It is the combination of at-least-once delivery and an idempotent receiver, valid for this single operation; a payment would also need the key to
travel with the request and a stored fingerprint, as Week 06 did for transfers.

## 3.6 Fitness-function blind spots

**In a kid's words.** The guard watches the door. The guard cannot see a note passed under the wall, and cannot see two shopkeepers agreeing by telephone to swap stock. The guard's job is the door only.

**Precisely.** ArchUnit reads class files. What it cannot see (known defect 6):

| Invisible to the rules | Example in OrderTown | What complements the rule |
|---|---|---|
| Reflection and class names in strings | a bean looked up by name | code review, runtime scenarios |
| Spring wiring by interface | the bus gets every `EventSubscriber` bean without naming `billing.internal` | the delivery log, `GET /lab/events` shows the four subscribers |
| Event coupling | every module may depend on every event type in `shared`, so a field added to `OrderConfirmed` changes all subscribers | the shared kernel stays small; compile errors do the rest |
| Event payloads by meaning | a subscriber that interprets `subtotalMinor` differently | contract tests per event (not present; a pending idea) |
| Runtime proxies and AOP | none today | n/a |
| What was NOT imported | a probe must be imported with the production classes (defect 7) | the guard tests and the control test |
| Annotation checked by name | MR8 matches `RestController` by its fully qualified name text | the guard `guardRestControllersExist` |

Two more honest points. The guards prevent a rule from judging an empty set; whether ArchUnit 1.4.1 fails or passes on empty selections is UNVERIFIED (C-02). And the test-only probes must stay in `src/test/java` under a
`probe` package: if one slipped into production the control test would fail first (`probesAreTestOnlyAndAbsentFromTheProductionImport`).

## 3.7 What the Coupling numbers do not say

**Precisely.** The tool is text-based and indicative (known defect 14, [ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md)).

- Comments, strings and text blocks are removed by a simple scanner; fully qualified names written inline, reflection and Spring wiring by name are invisible.
- A "reference" is an import of a project class or a same-package use of a simple class name as a word; a class named without a keyword is area `other` in the baseline and then not counted as an edge.
- `shared` and `platform` are area `other` in package style: coupling that goes through the shared kernel does not appear in `area_edges`. A design that pushes everything into `shared` would look perfect.
- Package style (modular) and name style (baseline) are different area definitions: compare the directions (0 versus above 0), not the absolute figures as if they were one scale.
- `test_methods` counts `@Test` annotations: it counts declared methods, not executed cases, and `@TestConfiguration` is not counted.
- It measures structure. It says nothing about cohesion, runtime behaviour, performance or whether the boundaries match the business.

## 3.8 The cost of modularity, and when to stay or extract

The lab pays for its boundaries and does not hide the bill: the modular app is about 70 main files (PREDICTED) against about 37 for the baseline for the SAME behaviour; there are 21 rule factories, 7 probes, 13 probe
tests, a shared kernel, an event vocabulary and a bus. Whether that is worth it depends on a criterion; state it before you answer.

| Criterion | Stay a modular monolith when | Extract a module when (evidence to collect) |
|---|---|---|
| Team and change | one team, changes cross modules rarely | two teams collide on one module, different release cadence |
| Scaling | modules have similar load | one module needs a different scale or hardware (measure first: Week 15 holds the capacity model) |
| Failure isolation | a failing module may fail the whole shop | a module's failure must not take others down, and its callers can degrade (Week 09) |
| Data | one store is fine | the module's data must be owned and migrated separately (ADR-015: schema-per-module is the next step) |
| Operations | one deploy is a feature | you can afford one more process, its monitoring and its on-call |

PREDICTED direction, not a verdict: boundaries make the first extraction a smaller change (one adapter instead of rewriting callers); remote mode adds latency and three failure modes. The prediction would be wrong if
the module shared hidden state with its neighbours (the baseline's shared mutable `OrderRecord`): the seam would have to be built first.

## Advanced worked examples

### A1. Replay S07-08 by hand, both parts (ILLUSTRATIVE)

Write the event log and the subscriber memory after every step. Fresh reset, modular app.

| Step | Action | Log (event: deliveries) | Billing memory | Order | Stock P1 |
|---|---|---|---|---|---|
| 1 | arm `billing`, std order | `EVT-000001` `OrderConfirmed`: billing FAILED, fulfilment, inventory, ordering DELIVERED | nothing | `CONFIRMED` | on hand 5, reserved 2 |
| 2 | cancel `ORD-000001` | `EVT-000002` `OrderCancelled`: billing FAILED, the other three DELIVERED (fulfilment remembers the cancel, inventory releases, ordering ignores) | nothing | `CANCELLED` | on hand 5, reserved 0 |
| 3a | disarm; redeliver `EVT-000002` (Part A) | billing DELIVERED now: marks `ORD-000001` cancelled | cancelled: `ORD-000001` | `CANCELLED` | unchanged |
| 4a | redeliver `EVT-000001` | billing: id new to it, order already cancelled, so NO invoice, counted ignored; fulfilment, inventory and ordering ignore (already processed or not their type) | cancelled | `CANCELLED` | unchanged |
| 3b | (from step 2) disarm; `redeliver-failed` (Part B) | oldest first: `EVT-000001` to billing: not cancelled yet, so `INV-000001` is issued and `InvoiceIssued` (`EVT-000003`) is published and delivered right away: fulfilment ignores (cancelled), ordering ignores (`CANCELLED` cannot move to `INVOICED`) | none yet | `CANCELLED` | unchanged |
| 4b | then `EVT-000002` to billing | billing marks the order cancelled, too late | cancelled | `CANCELLED` | unchanged |

Part A ends with no invoice and no shipment and consistent true; Part B ends with `INV-000001` for a `CANCELLED` order and consistent FALSE. Both are PREDICTED from the code; the numbers 25 and 10 are the assertion counts of the
script header. Wrong if Part B shows no invoice: someone fixed defect 18 and the Part B expectations in `ModularBehaviourTest` and the script must change together.

### A2. The ambiguous timeout, step by step (ILLUSTRATIVE; S07-10 does it by script)

Modular in `remote` mode with default timeouts (500 ms connect, 2000 ms request), service in `SLOW` mode (4000 ms).

| t (ms, ESTIMATE) | Event |
|---|---|
| 0 | `POST /api/v1/orders` (2 x P1). Order stored `CONFIRMED`, `OrderConfirmed` and `InvoiceIssued` delivered; fulfilment calls `HttpFulfilmentPort.ship` |
| about 5 | connection established (loopback), request sent; the service sleeps for the lab delay |
| 2000 | the request timeout fires: `FulfilmentUnavailableException`; the bus records fulfilment `FAILED` for `EVT-000002`; the id is NOT marked processed |
| about 2000 | the client receives 201, order `INVOICED`, `stuckOrders` 1 |
| 4000 | the service wakes up and (PREDICTED) finishes the abandoned request: it creates `SHP-000001` and writes into a closed connection |
| later | lab: service `NORMAL`; `POST /lab/redeliver-failed` re-delivers `EVT-000002` to fulfilment; the port posts again |
| later | the service finds `ORD-000001` with the same lines and answers 200 `Idempotent-Replay: true` with `SHP-000001`; the monolith records it, publishes `OrderShipped`; order `SHIPPED`; `GET /api/v1/shipments` shows ONE shipment |

Questions to answer: which one of the two attempts created the shipment, and does anybody care? What would a second `SHP-000002` mean for the customer? Which sentence of the `FulfilmentPort` contract prevents it ("idempotent per orderId")?
The prediction would be wrong if the service did not finish the abandoned request (then the second attempt creates the shipment with a 201 instead of a replay); the final state is the same, which is the point.

### A3. Defend a choice (ILLUSTRATIVE, write your own answer, then compare with [22 Decision defence](22-DECISION-DEFENSE.md))

Scenario: an online shop with 8 engineers in two teams. The fulfilment team integrates with a carrier and wants to release daily; the order team releases weekly. Traffic is flat; the carrier API is slow and occasionally down. State (a) your criteria,
(b) stay modular or extract fulfilment, (c) the PREDICTED direction on each criterion, (d) the evidence that would change your mind (for example the number of merge conflicts in `fulfilment.internal`, the `area_edges` trend, the
measured p95 of `ship`, the share of failed deliveries), (e) the cost you accept. A defensible answer: stay modular first, because the seam (`FulfilmentPort`) and the rules already exist, and extract only when release cadence
or failure isolation is measured to hurt; extraction costs a network call, a timeout policy and an idempotent contract. An indefensible answer is "microservices are modern" without a criterion.

### A4. Sabotage experiments: make each instrument fail (ILLUSTRATIVE; do each on a scratch copy and revert, never commit)

| # | Edit | PREDICTED consequence | Which instrument notices |
|---|---|---|---|
| 1 | in `InMemoryInventory.reserve` remove the `synchronized (lock)` around check and apply | burst 1 of S07-03 can show two 201, `reserved` above `onHand`; may pass on a lucky run | S07-03 and `/lab/consistency`; a race can hide, run it several times |
| 2 | in `FulfilmentSubscriber.ship` move `store.markProcessed(eventId)` BEFORE `port.ship` | after a failed attempt the redelivery is a no-op: the order stays `INVOICED` for ever | `afterTheServiceRecoversRedeliverFailedShipsTheOrderExactlyOnce`, S07-10 recovery assertions |
| 3 | in `HttpFulfilmentPort` enable `FAIL_ON_UNKNOWN_PROPERTIES` or require an exact field set | `EVOLVED` mode makes the monolith treat the service as unavailable | `anUnknownFieldIsTolerated`, S07-11 |
| 4 | in `InvoiceService.issueFor` delete the `store.isCancelled(orderId)` test | Part A of S07-08 issues an invoice for the cancelled order | `lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment`, S07-08 Part A |
| 5 | in `OrderStatus.canMoveTo` allow `SHIPPED` to `INVOICED` | a late `InvoiceIssued` drags a shipped order backwards | `OrderStatusPlainTest`, `OrderSubscriberPlainTest` |

Lesson: a green suite and a coupling table are measurements of intent; each experiment shows which test would have caught the mistake and which would not (experiment 1 can pass by luck). Write down every surprise.

### A5. Design the fix for known defect 18 (ILLUSTRATIVE design exercise; NOT implemented in the lab)

Goal: `redeliver-failed` must never produce an invoice for a cancelled order. Evaluate the options against the module rules, then compare.

| Option | Idea | Fits MR3? | Cost / risk |
|---|---|---|---|
| a. Version in the event | `OrderConfirmed` and `OrderCancelled` carry a per-order version; billing keeps the highest version seen and ignores older facts | yes (kernel change only) | changes the published language and every subscriber; needs a rule for gaps |
| b. Causal redelivery | the bus redelivers per order, cancellations first (or all events of an order in order, subscribers see the cancel before the confirmation) | yes | a smarter bus; an outbox in real life |
| c. Compensation | billing voids the invoice when a later `OrderCancelled` arrives | yes | a new event (`InvoiceVoided`), a new state, money semantics |
| d. Ask the owner | billing calls `OrderingApi.find` before invoicing | NO: a new edge billing to ordering (MR3 would fail; an ADR and a rule change are needed) | re-introduces synchronous coupling and a cycle risk |

A reasonable answer: (a) plus (b) for a real system; (c) when invoices are legal documents; (d) only as a conscious, recorded exception. Whatever you choose, the S07-08 Part B expectations and `ModularBehaviourTest` must change in the same commit.

## Concept to class index

| Concept | Where in the modular app | Baseline counterpart |
|---|---|---|
| Public API | `ordering.OrderingApi`, `catalog.CatalogApi`, `inventory.InventoryApi`, `billing.BillingApi`, `fulfilment.FulfilmentApi` and `FulfilmentPort` | none (concrete classes) |
| Private implementation | `ordering.internal.*`, `catalog.internal.*`, `inventory.internal.*`, `billing.internal.*`, `fulfilment.internal.*` | `service.*`, `repository.*` |
| Shared kernel | `shared.DomainEvent` (+ 4 records), `EventEnvelope`, `EventPublisher`, `EventSubscriber`, `Resettable`, `StockLine`, `ErrorKind`, `DomainException`, `Fixture`; web: `shared.web.ApiJson`, `LabGuard` | `config.*` (mixed) |
| Event bus | `platform.bus.InProcessEventBus`, `EventLog`, `FailureSwitch`, `Delivery` | none (`config.FailureSwitch` makes a service call throw) |
| Idempotent consumers | `OrderSubscriber`, `InventorySubscriber`, `FulfilmentSubscriber`, `BillingSubscriber` + `InvoiceService` | none |
| State machine | `ordering.internal.OrderStatus`, `Order.moveTo` | `model.OrderStatus`, checks inside `OrderService` |
| Reservation invariant | `inventory.internal.InMemoryInventory.reserve`, `commit`, `release` | `repository.InventoryRepository.reserveAll` |
| Consistency report | `platform.consistency.ConsistencyReport` | `config.ConsistencyReport` |
| Extraction seam | `fulfilment.FulfilmentPort`, `internal.local.LocalFulfilmentPort`, `internal.remote.HttpFulfilmentPort`, `internal.PortSelection` | `service.ShipmentService` (direct call) |
| The extracted service | `apps/fulfilment-service`: `domain.ShipmentRules`, `store.InMemoryShipmentStore`, `api.ShipmentController`, `config.LabMode` | n/a |
| Tolerant reader | `HttpFulfilmentPort.parse`, `required` | n/a |
| Timeouts | `HttpFulfilmentPort` (connect 500 ms, request 2000 ms), `StartupChecks` ranges | n/a |
| Lab guard | `shared.web.LabGuard`, `platform.web.LabGuardFilter`, `ApiExceptionHandler` | `config.LabGuardFilter` |
| Startup safety | `platform.config.StartupChecks` (a `BeanFactoryPostProcessor`), `PortSelection` fourth bean | `config.StartupChecks` (an `InitializingBean`) |
| Fitness functions | `ArchitectureRules` (21 factories), `ModuleBoundaryTest` (27), `ModuleBoundaryViolationProbeTest` (13), 7 probe classes | `BaselineShapeTest` (asserts the tangle exists) |
| Coupling metrics | `tools/Coupling.java`, `scripts/compare.sh`, `scripts/tool.sh` | the same tool, STYLE `name` |

## Common misconceptions

1. "A modular monolith is just a layered app with nicer package names." No: the packages are by business capability, the boundary is a public/private rule checked by tests, and the calls between modules are limited to two edges plus events (2.2).
2. "Events make the system loosely coupled." They move coupling into the published language: every module depends on the event types (3.6). The coupling is cheaper to change, not gone.
3. "If the rules pass, the architecture is intact." They pass for static class-file dependencies of the imported classes (2.7, 3.6).
4. "Idempotent consumers solve ordering." No: they solve duplicates. Known defect 18 is an ordering problem (3.1).
5. "Eventually consistent means anything can be wrong for a while." The invariants of the report still hold for the intermediate states of a billing or fulfilment failure; an inventory or ordering failure produces a real violation until healed (2.5).
6. "A timeout means the call failed." It means the caller stopped waiting (3.5).
7. "Microservices are the next step of a modular monolith." Only when a measured criterion says so; the extraction adds a network, three failure modes and a duplicated copy of the rules (3.3, 3.8).
8. "A tolerant reader accepts anything." It ignores unknown fields and insists on the required ones (3.4).
9. "The modular app is faster/simpler." The lab claims neither: the remote mode adds a network call (PREDICTED), the modular app has about 70 files against about 37 (PREDICTED), and every measurement table is BLANK.
10. "A low `area_edges` proves low coupling." Coupling through `shared` is excluded from it (3.7).

## What this guide does not demonstrate

A database, schemas per module, transactions across modules or an outbox (ADR-015 names schema-per-module as the next step; known defects 2 and 3), a real broker or persistent queue, event sourcing (Week 08 builds on the event
vocabulary), real multi-service ownership with owned schemas and degraded responses (Week 09), authentication or authorisation (known defect 5: none; the lab guard is not authentication), load behaviour or any speed comparison between the
modular app and the baseline, and Spring Modulith (not used: ADR-002, check C-02). Where the lab simulates something (the in-memory stores, the failure switch, the lab modes of the service, the single-host "network") the text says so.
