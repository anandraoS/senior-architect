# ADR-007: Every subscriber is an idempotent consumer: remembered event ids plus a check of the current state

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `BillingSubscriberPlainTest` 11, `InventorySubscriberPlainTest` 8, `OrderSubscriberPlainTest` 8, `FulfilmentSubscriberPlainTest` 15, `InvoiceServicePlainTest` 13, plus `ModularBehaviourTest` 27 and the scenario S07-06 (31 assertions).
- Date: 2026-12-08 (generation date).
- Related: [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md), [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md).

## Context

An event may be delivered more than once: an operator redelivers a failed delivery, replays one event, or replays the whole log (`POST /lab/redeliver`, `POST /lab/redeliver-failed`); a broker in a real system would redeliver on a timeout. If billing issued a second invoice for the same `OrderConfirmed`, the customer would be charged twice; if inventory committed `OrderShipped` twice, the shelf would show two units fewer than were shipped. At-least-once delivery is only safe when every consumer tolerates a repeat: delivered twice must equal delivered once.

Kid-friendly picture: a postman who rings the bell twice must not make the household pay the parcel fee twice. Each household keeps a notebook of parcel numbers it already accepted (the processed-event set) and also looks at the shelf (the state of the order) before acting.

### Functional requirements

- The standard order followed by two redeliveries of `EVT-000001` and one redelivery of the whole log leaves exactly one invoice, one shipment, `P1` on hand 3 and reserved 0, `consistent` true, and the counter `duplicateEventsIgnored` grown (scenario S07-06).
- A repeated delivery is IGNORED AND COUNTED, never applied and never an error.
- A delivery that FAILED must still be applicable later: the id must not be remembered before the work has really happened (with the one exception of billing, below).
- `GET /lab/consistency` reports `duplicateEventsIgnored` per subscriber (billing, fulfilment, inventory, ordering).

### Non-functional requirements

- The remembered ids and the counters live in the module that owns the consumer, never in the bus (the bus only delivers, [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)).
- State is private to the module and reset by the lab reset (`Resettable`).
- No database: the sets are in memory (known defect 2).

### Constraints

- The event id comes from the envelope ([ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md)); an event has no version or per-order sequence number (known defect 18).
- Two different events can concern the same order and the same transition (for example a redelivered `InvoiceIssued` with a new id after a replay), so the event id alone is not enough.

## Decision

Every subscriber uses TWO keys: the event id (an envelope already handled is ignored and counted) and the state of the thing it acts on (an event whose effect is already there, or no longer allowed, is ignored and counted). The rules per subscriber, by real class:

| Subscriber (`name()`) | Types handled | Key 1: event id | Key 2: state | Id remembered when |
|---|---|---|---|---|
| `BillingSubscriber` (`billing`) via `InvoiceService.issueFor` and `orderCancelled` | `OrderConfirmed`, `OrderCancelled` | `InMemoryInvoiceStore.markProcessed(eventId)` | the order already has an invoice, or the order is remembered as cancelled | BEFORE the work (first statement); then the state checks run |
| `InventorySubscriber` (`inventory`) | `OrderShipped` (commit), `OrderCancelled` (release) | `processed` set | reservation state `ACTIVE` / `COMMITTED` / `RELEASED` in `InMemoryInventory`: `commit` and `release` act only on `ACTIVE` | AFTER the action returned true |
| `OrderSubscriber` (`ordering`) | `InvoiceIssued` (to `INVOICED`), `OrderShipped` (to `SHIPPED`) | `processed` set | `OrderStatus.canMoveTo` through `InMemoryOrderStore.moveTo` | AFTER the move was `APPLIED` |
| `FulfilmentSubscriber` (`fulfilment`) | `OrderConfirmed` (remember lines), `InvoiceIssued` (ship), `OrderCancelled` (remember) | `InMemoryShipmentStore.markProcessed` / `isProcessed` | order cancelled, order already shipped, lines known | `remember` and `cancel`: before the work; `ship`: AFTER the shipment was recorded (and immediately when ignored because cancelled or shipped) |

Deliveries are serialised by the bus-wide lock ([ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)), so two deliveries of the same id cannot interleave; in addition `InvoiceService.issueFor` and `orderCancelled`, `InventorySubscriber.on` and `OrderSubscriber.on` are `synchronized`, and the stores' methods are `synchronized` or lock-guarded (`FulfilmentSubscriber.ship` checks `isProcessed` and later calls `markProcessed` as two store calls and relies on the bus lock between them). The counters: `ordering.duplicateEventsIgnored` (in `InMemoryOrderStore`), `inventory...` (in `InMemoryInventory`), `billing...` (in `InMemoryInvoiceStore.countIgnored`), `fulfilment...` (in `InMemoryShipmentStore.countIgnored`); the lab reset zeroes them with the sets.

### Why "after the work" for the others and "before" for billing

An injected failure is thrown by the bus BEFORE the subscriber runs ([ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)), so the subscriber never marks the id and a later redelivery is applied. The same holds for a real exception inside `FulfilmentSubscriber.ship`: the `FulfilmentUnavailableException` propagates, the id is not marked, a redelivery ships ([ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md)). Billing marks the id first because it also marks "this order has been handled" with the invoice itself; but billing publishes `InvoiceIssued` AFTER `issueFor` returned, so a failure between the invoice being stored and the follow-up event being published leaves the invoice, an unpublished event, and a redelivery of the same event that is a no-op (known defect 23). The inconsistency of the four marking orders is documented, not hidden.

### Idempotency at the port as a second layer

`FulfilmentPort.ship` is idempotent per order id: the in-process `LocalFulfilmentPort` returns the existing receipt; the extracted service answers 200 with `Idempotent-Replay: true` for the same order id and the same lines. So a redelivery that reaches the port again (for example after a failure between the remote success and the local record) creates no second shipment. The two implementations differ on one input (the same order id with different lines: local idempotent, service 409 `shipment_conflict`, known defect 24).

### Ignored is not an error

An event that cannot take effect is counted in `duplicateEventsIgnored` and the delivery is recorded `DELIVERED`. If a consumer threw instead, the delivery would be recorded `FAILED` and `redeliver-failed` would retry it forever. The counter mixes true duplicates and late or invalid events (one number, two meanings, see [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md)).

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Each consumer: event-id set plus a state check (chosen) | Yes | Safe against both duplicates of one event and different events with the same effect; the consumer owns its own correctness, which is what a real broker demands. Cost: four slightly different implementations and unbounded in-memory sets (reading; reset clears them). |
| B. Deduplicate once in the bus (remember delivered pairs) | Yes | One implementation, simple. Wrong for this lab: a delivery recorded `FAILED` must be redeliverable; and it teaches the wrong lesson, because a real broker delivers at least once and consumers must protect themselves. Right only inside a transport that guarantees exactly-once between process and handler, which none does end to end. |
| C. State check only, no id set | Yes | Often sufficient (the state machine rejects a repeat), and simpler. Rejected because billing needs the id to make a replay of a cancelled order's confirmation a counted no-op, and because the id gives an exact counter for the lab. Right for a consumer whose effect is naturally idempotent. |
| D. Persistent inbox table with a unique constraint on the event id | Yes | Restart-safe, the production answer, and it makes "mark and apply" a single transaction (closing known defect 23). Needs a database and an outbox on the publish side ([ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md)). Right as the next step. |
| E. Aim for exactly-once delivery | No | Not achievable across a failure between side effect and acknowledgement; idempotent consumers are the practical answer. |

Selection criteria, in order: (1) a repeated event changes nothing, (2) a failed delivery can still be applied later, (3) the consumer owns the rule, (4) the repeat is visible (counter).

## Consequences

### Positive

- The scenario "redeliver the whole log" is safe: one invoice, one shipment, stock unchanged, counters grown, `consistent` true.
- Each module's rule is local and unit-testable without Spring with hand-built envelopes (`sameEnvelopeDeliveredTwiceIssuesAndPublishesOnce`, `sameEventIdTwiceIsAppliedOnceAndCounted`, `sameEventIdTwiceIsIgnoredAndCounted`, `sameInvoiceEnvelopeDeliveredTwiceShipsOnce`).
- The two keys catch the case the event id cannot: a NEW event id for an effect already applied (`newEventIdForAnOrderThatHasAnInvoiceIssuesAndPublishesNothing`, `differentEventIdForTheSameShipmentIsIgnoredByReservationStateAndCounted`, `differentEventIdForTheSameTransitionIsIgnoredByStateAndCounted`).

### Negative

- Known defect 23: billing marks the event processed before it publishes `InvoiceIssued`; a failure in between leaves the invoice stored, the next event unpublished and a redelivery of the same event a no-op.
- Known defect 18: idempotency does not give ordering. Billing marks the confirmation processed only when it handles it; redelivery in event order can still make it issue an invoice for a cancelled order if it never heard of the cancellation (S07-08 part B).
- Known defect 24: the local port and the extracted service differ on the same order id with different lines.
- Known defect 3 and 2: the sets are in memory; a restart forgets them and the log with them.
- An event ignored for state reasons is not remembered by `InventorySubscriber` and `OrderSubscriber` (only an applied one is), so each redelivery of an ignored event is counted again (`replayOfTheWholeLogChangesNothingAndCountsEveryReplay`). The counter measures deliveries ignored, not distinct events.
- The processed-id sets grow with every event (reading of `HashSet` fields in `OrderSubscriber`, `InventorySubscriber`, `InMemoryInvoiceStore`, the fulfilment store); a long-running lab would grow; reset clears them. Not in the brief's list; reported.

## Validation

All PREDICTED, none run.

- Plain tests: `BillingSubscriberPlainTest` (`sameEnvelopeDeliveredTwiceIssuesAndPublishesOnce`, `confirmationAfterCancellationPublishesNothing`, `wholeLogRedeliveredToACancelledOrderChangesNothing`), `InvoiceServicePlainTest` (`repeatedEventIdIssuesNothingAndIsCounted`, `orderWithAnInvoiceGetsNoSecondOneForANewEventId`), `InventorySubscriberPlainTest` (`cancelAfterShipAndShipAfterCancelAreIgnoredAndCounted`, `replayOfTheWholeLogChangesNothingAndCountsEveryReplay`), `OrderSubscriberPlainTest` (`resetForgetsProcessedEventIdsSoALabResetStartsClean`), `FulfilmentSubscriberPlainTest` (`failedDeliveryIsNotMarkedProcessedSoARedeliveryShips`, `repeatedConfirmationIsCountedAndKeepsTheLines`). Check C-17.
- Through HTTP: `ModularBehaviourTest.orderConfirmedRedeliveredTwiceKeepsOneInvoiceAndGrowsTheCounters`, `redeliveringTheWholeLogChangesNothingButTheIgnoredCounters`, `redeliverRejectsAnUnknownAndAMalformedEventId`. Check C-09.
- Scenario S07-06 (31 assertions): exactly three events, `deliveries` 4 for `EVT-000001` twice, one invoice, one shipment, order still `SHIPPED`, `P1` on hand 3 and reserved 0, billing counter at least 2, malformed id 400 `invalid_request` and unknown id 404 `event_not_found`.
- Extraction parity of the second layer: scenario S07-10 ("no duplicate shipment" after recovery). Check C-13.

| Measurement (BLANK until run) | Value |
|---|---|
| `duplicateEventsIgnored` per subscriber after S07-06 | blank |

## Related known defects

17 section 8 items [2](../17-VERIFICATION.md), [3](../17-VERIFICATION.md), [18](../17-VERIFICATION.md), [23](../17-VERIFICATION.md), [24](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-06, D-16: both sagas need an outbox, idempotent consumers and a reconciliation path), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md).
- Documents: [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [BillingSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java), [InvoiceService](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/InvoiceService.java), [InMemoryInvoiceStore](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/InMemoryInvoiceStore.java), [InventorySubscriber](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventorySubscriber.java), [InMemoryInventory](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java), [OrderSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderSubscriber.java), [FulfilmentSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java), [InMemoryShipmentStore](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/InMemoryShipmentStore.java), [LocalFulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalFulfilmentPort.java).
- Tests and scenario: [BillingSubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/billing/internal/BillingSubscriberPlainTest.java), [InventorySubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/inventory/internal/InventorySubscriberPlainTest.java), [OrderSubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/ordering/internal/OrderSubscriberPlainTest.java), [FulfilmentSubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriberPlainTest.java), [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java), [S07-06](../../scenarios/S07-06.sh), [S07-10](../../scenarios/S07-10.sh).
