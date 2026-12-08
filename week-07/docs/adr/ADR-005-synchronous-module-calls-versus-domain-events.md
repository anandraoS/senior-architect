# ADR-005: Two synchronous module calls, everything else by domain events

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Behaviour described here is read from the code; every test, scenario and check cited is PREDICTED to pass and none was run. Spring Boot 4 request handling is UNVERIFIED (check C-01). Verify on the Mac.
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md), [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

One order touches five areas: the catalog (what does this cost), inventory (is it in stock), billing (invoice), fulfilment (ship) and ordering (the state of the order itself). A module can reach another in two ways: call its public API and wait for the answer, or announce a fact and let whoever cares react. The first is simple and gives an answer; the second decouples publisher and consumer and lets a consumer fail independently, at the price of eventual consistency.

The wrong default in either direction is expensive. If everything is a call, the modules form the tangled chain of the baseline (`OrderService.place` calling billing and shipping and being called back). If everything is an event, the shop cannot refuse an order for lack of stock because nobody is left to answer the customer.

### Functional requirements

- `POST /api/v1/orders` answers 404 `product_not_found` and 422 `insufficient_stock` BEFORE the order exists; when stock is short NOTHING is reserved (all or nothing, [ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md)).
- After a successful placement the invoice, the shipment, the stock commit and the order's state advance happen without the order module calling those modules.
- The 201 response shows the state reached after delivery finished: normally `SHIPPED`, `CONFIRMED` if a downstream listener failed, `INVOICED` if fulfilment failed.
- A downstream failure never turns an accepted order into an error response (known defect 4 documents the consequence).

### Non-functional requirements

- The allowed synchronous edges must be few, named and rule-checked (MR3).
- Modules other than `ordering` depend on `shared` only: no module learns about another through a call.
- Failure of one consumer must not stop the others and must be recoverable by an operator action (redelivery, [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)).

### Constraints

- No database and no transaction manager: nothing can make "reserve stock" and "store the order" atomic across modules, so the design must say what happens in between (known defect 20).
- No outbox, no persistence of events (known defect 3).

## Decision

The rule of thumb used throughout the code: use a synchronous call through a module API when the caller needs the ANSWER to decide its own response; publish a domain event when the caller announces a FACT and does not care who reacts or how long it takes.

### The two synchronous edges

| Edge | Call | Why it must be synchronous |
|---|---|---|
| `ordering` to `catalog` | `CatalogApi.find(productId)` for existence and price | The line total and the order total exist only after the price is known; an unknown product is 404 `product_not_found` and must reject the request with nothing stored |
| `ordering` to `inventory` | `InventoryApi.reserve(orderId, lines)` | The customer must be refused when stock is missing: 422 `insufficient_stock`, nothing reserved; the reservation must be atomic across all lines |

Both are called from `OrderService.place`, the only class of the module that calls other modules. The order of work is also the order of the contract's error checks: `invalid_lines`, `invalid_quantity`, `product_not_found` (line order), draw the order id, build the `Order` aggregate (validates invariants before any side effect), `reserve` (`insufficient_stock` names the first line that cannot be reserved), store the order as `CONFIRMED`, publish `OrderConfirmed`, then re-read the order and return the CURRENT view.

### Everything else is an event

| Reaction | Trigger | Consumer (subscriber name) | Result |
|---|---|---|---|
| Issue the invoice | `OrderConfirmed` | `BillingSubscriber` (`billing`) | Stores `INV-nnnnnn`, publishes `InvoiceIssued` |
| Remember the lines | `OrderConfirmed` | `FulfilmentSubscriber` (`fulfilment`) | The later `InvoiceIssued` has no lines |
| Create the shipment | `InvoiceIssued` | `FulfilmentSubscriber` via `FulfilmentPort.ship` | Stores the view, publishes `OrderShipped` |
| Advance to `INVOICED` | `InvoiceIssued` | `OrderSubscriber` (`ordering`) | State machine decides |
| Commit the reservation | `OrderShipped` | `InventorySubscriber` (`inventory`) | `onHand -= q`, `reserved -= q` |
| Advance to `SHIPPED` | `OrderShipped` | `OrderSubscriber` | State machine decides |
| Release the reservation, remember the cancellation | `OrderCancelled` | `InventorySubscriber`, `BillingSubscriber`, `FulfilmentSubscriber` | Stock released; late events ignored |

Cancel is the one other synchronous action of the ordering module: `OrderService.cancel` asks the store to move the order to `CANCELLED` (atomic, [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md)), then publishes `OrderCancelled` with the lines. Stock is released only by the event, so a failed `inventory` listener leaves stock reserved (known defect 4; scenario S07-07 and the lab consistency report show it).

### What the synchronous delivery means for the HTTP response

`InProcessEventBus.publish` runs the whole cascade on the caller's thread under one lock ([ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)). By the time `publish` returns, the order may be `INVOICED` or `SHIPPED`; that is why `place` reads the order again and returns that view. A subscriber failure is recorded and swallowed by the bus; the client still gets 201 with the state reached.

### What is forbidden, and by which rule

Any other module-to-module call fails MR3: `FulfilmentDependsOnBilling` is the probe that proves it (fulfilment asking billing for an invoice by call instead of reacting to `InvoiceIssued`). A call from a module to the platform fails MR7.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Two synchronous API edges, events for the rest (chosen) | Yes | Small, explicit, checkable. The customer gets a definite refusal where one is needed, and downstream failure is contained and recoverable. Cost: eventual consistency after a downstream failure, and an event cascade is harder to read than a method chain. |
| B. All synchronous: ordering calls billing and fulfilment through APIs | Yes | Simplest to read and debug; a failure becomes an exception in the request. But `ordering` would depend on billing and fulfilment (MR3 would need two more edges), the order of calls is hard-wired, and a failure in the middle leaves a half-applied order: exactly the baseline (`OrderService.place` followed by `BillingService.issueInvoice` and `ShipmentService.ship`, no compensation; `BaselineFlawTest`). Right for a tiny system with one team and no extraction plan. |
| C. All events, including the reservation | Yes | Maximum decoupling. But no one can answer the customer synchronously, so oversell or a later cancel would be needed; the concurrency invariant ([ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md)) could not be observed at the API. Right if the business accepts "order accepted, maybe cancelled later". |
| D. Orchestrator (saga) inside ordering that calls each step and compensates | Yes | Makes the flow visible and allows explicit compensation, but ordering becomes the central knowledge of all other modules (the "orchestrator as dumping ground" risk of decision D-16) and depends on all of them. Right when steps are few and a stuck workflow must be visible and handled centrally. |
| E. Asynchronous broker (Kafka or similar) | Yes | Real at-least-once delivery, persistence, back-pressure. Out of scope (decision D-06 first asks whether any broker is needed at all; Week 10 and the Kafka weeks); the in-process bus is the lab model and its limits are listed in ADR-006. |

Selection criteria, in order: (1) the customer gets a correct, immediate answer where the business needs one, (2) the number of module-to-module edges stays minimal and rule-checked, (3) a downstream failure is contained and recoverable, (4) the cascade is visible in a log (`GET /lab/events`).

## Consequences

### Positive

- Billing, fulfilment, inventory and ordering do not know each other; each reacts to events and answers to the shared kernel only. Fulfilment could therefore be moved behind a network without touching the others ([ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md)).
- A failing listener leaves a recorded `FAILED` delivery and a state a person can reason about; contrast the baseline's half-applied order that only a manual cancel heals (S07-07).
- The module map has two synchronous edges and everything else is visible as a subscriber class with a name.

### Negative

- Known defect 4: eventual consistency. A client can read `CONFIRMED` after a 201 when a downstream listener failed; stock is released only by events, so a failed `inventory` listener leaves stock reserved.
- Known defect 20: a short window exists between the stock reservation and the storing of the order, and `/lab/consistency` does not exclude it, so a report taken during a concurrent order can show a transient mismatch.
- Known defect 3: no outbox. A crash between the state change and the publish loses the event. Note the order in `place`: the order is stored BEFORE the publish, so a crash in between leaves a `CONFIRMED` order with no invoice and nothing to redeliver (the log is in memory).
- Observation, my reading of the code and UNVERIFIED: `OrderService.cancel` applies the `CANCELLED` transition before it publishes, and `place` stores the order before it publishes; the store transition happens outside the bus lock, so a concurrent request that knows the order id (ids are sequential) can cancel the order after it was stored and before the cascade has moved it to `INVOICED`, that is, before or during the first request's delivery. The cascade then reaches billing and fulfilment before they learned of the cancellation, and the later `OrderCancelled` finds an invoice and possibly a shipment already created (the same class of hazard as known defect 18; `/lab/consistency` would report it). It is not in the brief's list; reported to the coordinator.
- The cascade is implicit: to find who reacts to `InvoiceIssued` a reader must search the subscribers (the module map and the table above are the index).
- Known defect 17: because delivery runs under a bus-wide lock, every order is serialised, including the remote fulfilment call in remote mode.

## Validation

All PREDICTED, none run.

- Placement order and refusals: `OrderServicePlainTest` (22 tests, for example `invalidLinesIsCheckedBeforeInvalidQuantity`, `invalidQuantityIsCheckedBeforeProductExistence`, `firstUnknownProductInLineOrderIsReportedAndNothingIsReserved`, `insufficientStockNamesTheFirstFailingLineAndStoresAndPublishesNothing`, `placeReturnsTheCurrentViewAfterSynchronousDelivery`); contract tests `productExistenceIsJudgedBeforeStock`, `allOrNothingWhenAnyLineFails` in `OrderTownContract`. Checks C-05, C-07.
- Event-driven results through HTTP: `ModularBehaviourTest.standardOrderEndsShippedWithThePinnedNumbers`, `rejectedOrdersPublishNoEventAndReserveNothing`, `billingListenerFailureLeavesTheOrderConfirmedWithStockReserved`, `fulfilmentListenerFailureLeavesTheOrderInvoicedWithoutAShipment`, `inventoryListenerFailureLeavesTheStockReservedAndTheReportNamesViolations`. Check C-10.
- Rule that forbids a third synchronous edge: MR3, probe `mr3FailsWhenFulfilmentDependsOnBilling`. Check C-08.
- Scenarios: S07-01 (standard order, 50 assertions, check C-06), S07-03 (inventory invariant, 54), S07-07 (listener failure and eventual consistency, 50, contrast with the baseline, check C-10).
- Pending measurement (BLANK): none; the lab makes no latency claim between this design and the baseline.

## Related known defects

17 section 8 items [3](../17-VERIFICATION.md), [4](../17-VERIFICATION.md), [17](../17-VERIFICATION.md), [18](../17-VERIFICATION.md), [20](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-06 messaging approach, D-14 deployment unit, D-16 distributed workflow), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java), [CatalogApi](../../apps/modular/src/main/java/com/senior/ordertown/catalog/CatalogApi.java), [InventoryApi](../../apps/modular/src/main/java/com/senior/ordertown/inventory/InventoryApi.java), [BillingSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java), [FulfilmentSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java), [InventorySubscriber](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventorySubscriber.java), [OrderSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderSubscriber.java), [baseline OrderService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java).
- Scenarios and tests: [S07-01](../../scenarios/S07-01.sh), [S07-03](../../scenarios/S07-03.sh), [S07-07](../../scenarios/S07-07.sh), [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java), [OrderServicePlainTest](../../apps/modular/src/test/java/com/senior/ordertown/ordering/internal/OrderServicePlainTest.java), [OrderTownContract](../../contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java).
