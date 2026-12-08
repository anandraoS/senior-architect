# ADR-008: The order lifecycle is one transition table; late, duplicate and backwards events are ignored and counted, never applied

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `OrderStatusPlainTest` 4, `OrderPlainTest` 9, `InMemoryOrderStorePlainTest` 7, `OrderSubscriberPlainTest` 8, `OrderServicePlainTest` 22, `ModularBehaviourTest` 27; scenarios S07-04 (52 assertions) and S07-08 (35 assertions).
- Date: 2026-12-08 (generation date).
- Related: [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

An order moves through a small lifecycle while other modules, not the caller, drive most of the steps. Events arrive in the order the bus delivers them, but redelivery, a failed listener that recovers later, and a customer who cancels while billing is down all mean that an event can reach the order module late, twice, or out of order. A state machine that trusts every event would let a late `InvoiceIssued` resurrect a cancelled order or a duplicate `OrderShipped` ship it twice.

Kid-friendly picture: a parcel can only go through the doors "packed", "paid", "sent", and before it is paid it may be returned. A note that says "paid" arriving after the parcel was returned must be filed away, not obeyed.

### Functional requirements

- States: `CONFIRMED` (stock reserved, `OrderConfirmed` published), `INVOICED`, `SHIPPED`, `CANCELLED`. There is no `PENDING` visible to clients.
- Allowed transitions: `CONFIRMED` to `INVOICED`, `CONFIRMED` to `CANCELLED`, `INVOICED` to `SHIPPED`. `SHIPPED` and `CANCELLED` are terminal.
- `POST /api/v1/orders/{id}/cancel`: 200 with `CANCELLED` and stock released; 404 `order_not_found` (also for a malformed id); 409 `invalid_transition` when the status is not `CONFIRMED` (a shipped order, a second cancel, and also an `INVOICED` order).
- An event that would move an order backwards, out of `CANCELLED`, or sideways is ignored and counted (`duplicateEventsIgnored`), never applied and never an error.
- `GET /lab/consistency` has the invariant "no `CANCELLED` order has an invoice or a shipment", which detects the hazard of known defect 18.

### Non-functional requirements

- The rules are written in ONE place; the cancel endpoint and the event subscriber both ask it.
- A transition decision and its application are atomic: two concurrent cancels, or a cancel racing a late event, have exactly one winner.
- Mutable aggregates never leave their store; outside it only immutable `OrderView` snapshots travel.

### Constraints

- No database and no transaction manager: atomicity is one lock inside `InMemoryOrderStore` (known defect 2).
- Redelivery is not causally ordered (known defect 18), so the state machine alone cannot make a cancelled order safe in every module; the other modules keep their own cancelled-order sets.

## Decision

```mermaid
stateDiagram-v2
    [*] --> CONFIRMED: place order, stock reserved
    CONFIRMED --> INVOICED: InvoiceIssued
    INVOICED --> SHIPPED: OrderShipped
    CONFIRMED --> CANCELLED: cancel endpoint
    SHIPPED --> [*]
    CANCELLED --> [*]
```

(The diagram describes simulated, in-memory behaviour of the lab application.)

### Where the rules live

| Class | Role |
|---|---|
| `OrderStatus` (enum) | The ONE table: `canMoveTo(next)` is true only for `CONFIRMED` to `INVOICED`, `CONFIRMED` to `CANCELLED`, `INVOICED` to `SHIPPED`; `isTerminal()` for `SHIPPED` and `CANCELLED` |
| `Order` (aggregate) | Holds the status; `moveTo(target)` consults `canMoveTo` and returns false instead of throwing; invariants at creation (id, customer, timestamp, at least one line, quantity at least 1, line total equals quantity times unit price with `Math.multiplyExact`, order total is the sum of line totals computed here) |
| `InMemoryOrderStore` | One lock guards the map and every `Order`; `moveTo(orderId, target)` decides and applies atomically and returns a `Move` (`APPLIED`, `REJECTED` or `UNKNOWN_ORDER`) with the snapshot after the attempt and the stock lines |
| `OrderService.cancel` | Asks the store: `UNKNOWN_ORDER` is 404 `order_not_found`, `REJECTED` is 409 `invalid_transition`, `APPLIED` publishes `OrderCancelled` with the lines |
| `OrderSubscriber` | `InvoiceIssued` asks for `INVOICED`, `OrderShipped` asks for `SHIPPED`; a move that is not `APPLIED` is ignored and counted |

### What each event does to each state (read from `OrderSubscriber` and `OrderStatus`, PREDICTED)

| Event or request | `CONFIRMED` | `INVOICED` | `SHIPPED` | `CANCELLED` |
|---|---|---|---|---|
| `InvoiceIssued` | moves to `INVOICED` | ignored, counted | ignored, counted | ignored, counted |
| `OrderShipped` | ignored, counted (shipment before invoice: an invalid transition) | moves to `SHIPPED` | ignored, counted | ignored, counted |
| cancel request | `CANCELLED`, publishes `OrderCancelled` | 409 `invalid_transition` | 409 | 409 |

### Idempotent by two keys

`OrderSubscriber` remembers an event id ONLY after the move was `APPLIED`. An event that arrived too early (`OrderShipped` before `InvoiceIssued`) is therefore not remembered and can still take effect when redelivered after its predecessor. A repeated id is ignored and counted; a different id for an already applied transition is ignored by state and counted ([ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md)).

### Why "ignore and count" and not "throw"

If `OrderSubscriber` threw on an invalid transition, the bus would record the delivery `FAILED` and `POST /lab/redeliver-failed` would retry it, fail again and keep retrying forever. An invalid transition after a redelivery is expected behaviour, not a fault. The cost is one counter with two meanings (true duplicate versus late or invalid event).

### The cancellation story, in the other modules

When an order is cancelled, `BillingSubscriber` and `FulfilmentSubscriber` remember it in their own cancelled-order sets; a later `OrderConfirmed` (billing) or `InvoiceIssued` (fulfilment) for that order is ignored and counted, so no invoice and no shipment appear. `InventorySubscriber` releases the reservation on `OrderCancelled`; `release` acts only on an `ACTIVE` reservation.

Scenario S07-08 shows both sides. Part A: billing is armed, an order is placed (201, `CONFIRMED`, `P1` reserved 2) and cancelled (stock released, reserved 0, available 5), billing is disarmed, and the events are redelivered with causality respected (`EVT-000002` `OrderCancelled` FIRST, then `EVT-000001` `OrderConfirmed`): no invoice, no shipment, order `CANCELLED`, counters grew. Part B (the hazard, known defect 18): from a fresh reset, the same steps but recovered with `POST /lab/redeliver-failed`, which replays the OLDEST failed delivery first. Billing missed both events, so it sees `OrderConfirmed` before it learned of the cancellation, issues an invoice for a `CANCELLED` order, and `/lab/consistency` answers `consistent` false. The state machine of ordering still refuses the late `InvoiceIssued`, so the order stays `CANCELLED`; the damage is the invoice in billing. Part B documents a flaw and does not endorse it.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. One enum table, aggregate method, atomic store move (chosen) | Yes | Small, readable, testable for all 16 state pairs. The endpoint and the subscriber share one rule. |
| B. Scattered checks, no table (the baseline) | Yes | The baseline's `OrderStatus` carries no rule; `OrderService.cancel` and `markInvoiced` check ad hoc and `OrderRecord.setStatus` sets any status with no check (BASELINE FLAW). Rules drift and a call-back from billing to ordering becomes necessary. |
| C. State pattern (one class per state) | Yes | Behaviour per state, extensible. Heavy for three transitions. Right when each state has many operations of its own. |
| D. Event-sourced aggregate with versions | Yes | Gives causal ordering (reject an event whose expected version does not match) and closes known defect 18; needs event versions and storage. Week 08. |
| E. Throw on an invalid event and rely on retry | Yes | Makes a bad event visible as `FAILED`; but redelivery would retry it forever and the counter of failures would mix real faults with expected redelivery. |
| F. Allow cancel of an `INVOICED` order (void the invoice) | Yes | More realistic. Needs a compensating step (void invoice, undo the shipment decision) and new events. Out of scope; the lab says 409 `invalid_transition` and lists the missing compensation under known defect 18. |

Selection criteria, in order: (1) a late or duplicate event cannot move an order backwards or out of a terminal state, (2) one table, (3) atomic decide-and-apply, (4) a failed delivery can still be redelivered (not remembered before applied).

## Consequences

### Positive

- The 16 state pairs are asserted in one test (`transitionTableMatchesTheLifecycleForAllSixteenPairs`); changing the lifecycle is one edit and one test change.
- Idempotent and out-of-order tolerant for the order module: `lateEventsAfterCancellationNeverMoveTheOrder`, `shipmentBeforeInvoiceIsAnInvalidTransitionAndIsIgnored`.
- No call-back between modules: ordering learns progress from events and decides with its own table, unlike the baseline cycle.

### Negative

- Known defect 18: the table protects ordering, not the others. Redelivery is replayed per subscriber in event order, so billing can issue an invoice for a cancelled order (detected by `/lab/consistency`, fixed only by event versions, ordered delivery or a compensating void).
- Known defect 4: cancel applies the transition at once but releases stock only through the `OrderCancelled` event; a failed `inventory` listener leaves stock reserved.
- A stuck `INVOICED` order (fulfilment failed) cannot be cancelled (409), so stock stays reserved until the shipment is redelivered; `cancelOfAnInvoicedOrderIsRejectedAndKeepsTheReservation` pins it.
- Observation, my reading of the code and UNVERIFIED, not in the brief's list: the transition of `cancel` happens in `InMemoryOrderStore.moveTo` outside the bus lock; a cancel arriving after an order was stored and before its first cascade finished can win the transition while billing and fulfilment have not yet heard of the cancellation (the same shape as defect 18, on a normal request instead of a redelivery). Reported to the coordinator.
- The single counter `duplicateEventsIgnored` cannot distinguish a duplicate from a late or invalid event.
- Known defect 16 and 19: a rejected order may burn an id; not a state question but visible in the same lifecycle.

## Validation

All PREDICTED, none run.

- State table and aggregate: `OrderStatusPlainTest` (`transitionTableMatchesTheLifecycleForAllSixteenPairs`, `confirmedMovesToInvoicedOrCancelledOnly`, `invoicedMovesToShippedOnly`, `terminalStatesHaveNoWayOut`); `OrderPlainTest` (`validMoveChangesStatusAndInvalidMoveDoesNot`, `cancelledOrderStaysCancelled`); `InMemoryOrderStorePlainTest` (`moveToRejectsInvalidTransitionAndKeepsTheState`, `moveToUnknownOrderIsReported`).
- Subscriber: `OrderSubscriberPlainTest` (`invoiceThenShipmentMoveTheOrderForward`, `shipmentBeforeInvoiceIsAnInvalidTransitionAndIsIgnored`, `lateEventsAfterCancellationNeverMoveTheOrder`, `eventForAnUnknownOrderIsIgnoredAndCounted`). Check C-17.
- Service: `OrderServicePlainTest` (`cancelOfAConfirmedOrderPublishesOrderCancelledWithLinesAndReturnsCancelled`, `cancelOfAnUnknownOrderIsNotFound`, `cancelOfAnInvoicedOrderIsAConflictAndPublishesNothing`, `cancelTwiceIsAConflictTheSecondTime`).
- Contract, both apps: `OrderTownContract.cancelOfAShippedOrderAnswers409InvalidTransition`, `cancelTwiceAnswers409BothTimes`, `cancelOfAnUnknownOrMalformedOrderIdAnswers404` (run once per app). Check C-05, C-07.
- Through HTTP: `ModularBehaviourTest.cancelWhileBillingIsDownReleasesTheStockAndLeavesNoInvoice`, `lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment`, `redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt` (pins the hazard). Check C-11.
- Scenarios: S07-04 (lifecycle, 52 assertions, C-07), S07-08 (35 assertions, C-11).

## Related known defects

17 section 8 items [2](../17-VERIFICATION.md), [4](../17-VERIFICATION.md), [16](../17-VERIFICATION.md), [18](../17-VERIFICATION.md), [19](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15 state model, D-16 distributed workflow), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [OrderStatus](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java), [Order](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/Order.java), [InMemoryOrderStore](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/InMemoryOrderStore.java), [OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java), [OrderSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderSubscriber.java), [BillingSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java), [InventorySubscriber](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventorySubscriber.java), [baseline OrderStatus](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/model/OrderStatus.java), [baseline OrderService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java).
- Tests and scenarios: [OrderStatusPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/ordering/internal/OrderStatusPlainTest.java), [OrderSubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/ordering/internal/OrderSubscriberPlainTest.java), [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java), [S07-04](../../scenarios/S07-04.sh), [S07-08](../../scenarios/S07-08.sh).
