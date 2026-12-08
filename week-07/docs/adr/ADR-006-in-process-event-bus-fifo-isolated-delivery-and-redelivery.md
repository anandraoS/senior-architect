# ADR-006: An in-process, synchronous event bus with FIFO delivery, isolated subscribers and lab redelivery

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests (read from the files, PREDICTED to pass, none run): `InProcessEventBusPlainTest` 14, `EventLogPlainTest` 4, `FailureSwitchPlainTest` 4, and the event-driven `ModularBehaviourTest` 27. Spring 7 wiring (`ObjectProvider.orderedStream()`) is UNVERIFIED (check C-01). Verify on the Mac.
- Date: 2026-12-08 (generation date).
- Related: [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

Events need a carrier. A real system would use a broker with persistence and at-least-once delivery. This lab has no database and no Docker, and the point is the module structure, not messaging infrastructure. The carrier must still teach the properties that matter: events are delivered in a defined order, a failing consumer does not break the publisher or the other consumers, delivery can be repeated, and a person can see what was delivered to whom.

### Functional requirements

- `publish(DomainEvent)` assigns an id (`EVT-000001`..) and a time (seconds), records the envelope and delivers it to every subscriber.
- FIFO: an event published by a handler is delivered after the current event finished, in publication order.
- Isolation: an exception in one subscriber (or the injected failure) is caught, recorded `FAILED` with the exception CLASS NAME only, and reaches neither the publisher nor the HTTP client nor the other subscribers.
- Lab operations: `POST /lab/redeliver?eventId=` (every subscriber, answer `deliveries` = 4), `POST /lab/redeliver-failed` (only the failed pairs, in event order), `POST /lab/fail?listener=billing|fulfilment|inventory|ordering|none` (sticky), `GET /lab/events` (oldest first, at most 1000), reset.
- The POST that places an order returns after the whole cascade finished, so its response shows the state reached ([ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md)).

### Non-functional requirements

- Deterministic: a fixed delivery order, so a scenario can predict `EVT-000001 OrderConfirmed`, `EVT-000002 InvoiceIssued`, `EVT-000003 OrderShipped` on a fresh reset, each with four delivery records (billing, fulfilment, inventory, ordering).
- The subscribers carry no test hook: the injected failure is thrown by the bus BEFORE the subscriber runs, so the production subscriber code is what is tested.
- Bounded memory for the log (1000 envelopes).
- No throughput claim (brief section 10).

### Constraints

- No outbox, no persistence, no broker (known defect 3). A restart loses the log and every undelivered event.
- Subscribers depend on `EventPublisher` (the bus), so the bus cannot depend on them in its constructor.

## Decision

`platform.bus.InProcessEventBus` implements `EventPublisher` and `Resettable`. `EventLog` keeps the envelopes and the latest delivery per subscriber. `FailureSwitch` holds the armed listener name. `Delivery` is the record of one delivery (`DELIVERED` or `FAILED`, plus the exception class name).

### How a publish works

1. `publish` takes a bus-wide `ReentrantLock` and checks whether a dispatch loop is already running (`draining`).
2. It builds the `EventEnvelope` (next `EVT-` id, `clock.instant()` truncated to seconds), appends it to the `EventLog` and ENQUEUES it.
3. If no loop is running, this thread becomes the loop and drains the queue: for each queued envelope, for each subscriber sorted by `name()` (billing, fulfilment, inventory, ordering), `deliver`.
4. If a loop is running (a handler published during delivery), the envelope is only enqueued; the running loop delivers it after the current event finished.
5. `deliver` calls `failures.failIfArmed(name)` and then `subscriber.on(envelope)`; a `RuntimeException` from either becomes `Delivery.failed(name, className)`; the outcome is recorded in the log either way.

Worked example, the standard order on a fresh reset (my reading of the code, PREDICTED):

| Step | Queue or event | billing | fulfilment | inventory | ordering |
|---|---|---|---|---|---|
| `OrderService.place` publishes `OrderConfirmed` | EVT-000001 | issues INV-000001, publishes `InvoiceIssued` (enqueued as EVT-000002) | remembers the lines | ignores | ignores |
| next in queue | EVT-000002 `InvoiceIssued` | ignores | ships via the port, records the view, publishes `OrderShipped` (enqueued as EVT-000003) | ignores | moves the order to `INVOICED` |
| next in queue | EVT-000003 `OrderShipped` | ignores | ignores | commits the reservation (on hand 3, reserved 0) | moves the order to `SHIPPED` |

Why FIFO matters: within EVT-000002 fulfilment is delivered BEFORE ordering (alphabetical), and fulfilment publishes `OrderShipped`. With depth-first delivery, `ordering` would see `OrderShipped` while the order is still `CONFIRMED`: an invalid transition, ignored. FIFO makes `ordering` see `InvoiceIssued` first, then `OrderShipped`. Test `anEventPublishedByAHandlerIsDeliveredAfterTheCurrentEventFinished` and `deliveryIsFifoAlsoForEventsPublishedByEventsPublishedByHandlers`.

### Redelivery

- `redeliver(eventId)`: finds the envelope in the log (404 `event_not_found` otherwise), delivers it to EVERY subscriber again (returns the count, 4), the delivery records are replaced by the new outcomes; a subscriber that already processed it must ignore it ([ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md)).
- `redeliverFailed()`: walks `log.snapshot()` oldest first, and for each delivery recorded `FAILED` retries that one subscriber; a success becomes `DELIVERED`; returns `redelivered` and `stillFailing`. Events published by a retried handler are delivered right after each retry.
- Redelivery is NOT causally ordered: per subscriber it replays in event order, so a subscriber that missed both `OrderConfirmed` and a later `OrderCancelled` handles the confirmation first (known defect 18, scenario S07-08 part B).

### Other decisions in the class

- No constructor cycle: the Spring constructor takes `ObjectProvider<EventSubscriber>` and wraps it in a `Supplier`, called on the FIRST publish and cached; a plain constructor takes the supplier directly so the bus can be built in a plain test (`theSubscriberListIsLookedUpLazilyAndOnlyOnce`).
- `callExclusively(Supplier)` lets the lab read or reset a consistent state while no delivery runs (re-entrant).
- `reset()` clears the queue, the log, the failure switch and the sequence; the subscribers reset their processed sets themselves (`Resettable`).
- Only `RuntimeException` is caught. An `Error` abandons the loop; `leaveLoop` then clears the queue so the next request starts clean.
- The failure text recorded is the exception CLASS NAME only, never the message (a message could quote data) and never a stack.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Custom in-process bus: envelope, FIFO queue, one loop, isolation, log, redelivery, switch (chosen) | Yes | Gives exactly the properties the lab teaches and makes them observable. Cost: custom code that a framework already offers in part; it is a model, not infrastructure. |
| B. Spring `ApplicationEventPublisher` and `@EventListener` | Yes | Idiomatic, no custom class. By default listeners run synchronously on the publisher's thread and an exception propagates to the publisher, so isolation and recording would have to be added around every listener; there is no event id, no log, no redelivery, no sticky failure switch. Right for a quick in-process notification without recovery semantics. |
| C. Asynchronous delivery on an executor | Yes | Decouples request latency from consumers. But the POST would return before the cascade finished, so the response could no longer show the state reached, and scenarios would need polling and would be nondeterministic. Right when delivery is slow or fallible and the client accepts eventual state. |
| D. Spring Modulith event publication registry (JDBC outbox) | Probably | Persistent, restart-safe, republishes incomplete events. Needs a database and Modulith 2.x for Boot 4 (UNVERIFIED, known defect 9). Right as the next step ([ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md)). |
| E. A broker (Kafka, RabbitMQ) | Yes | Real at-least-once delivery, persistence, partitioning. No Docker or infrastructure in this week; decision D-06 asks first whether a broker is needed at all. Right when consumers are in other processes or events must survive a crash. |
| F. Depth-first delivery (publish delivers at once) | Yes | Simpler. Breaks the order the state machine relies on (see the worked example) and makes re-entrancy hazards. |

Selection criteria, in order: (1) deterministic order and a response that shows the state reached, (2) a consumer failure is isolated and observable, (3) recovery by redelivery is possible, (4) no infrastructure.

## Consequences

### Positive

- A scenario can predict exact ids and records: `EVT-000001`, `EVT-000002`, `EVT-000003`, four deliveries each; `POST /lab/redeliver` answers `deliveries` = 4.
- A failure is visible and recoverable: the log shows `FAILED` for the named subscriber only, `redeliver-failed` heals step by step (`billingFailureHealsStepByStepWithRedeliverFailed`).
- Subscribers contain no test code; the production class is the one that fails and recovers.
- One lock gives a simple correctness argument: two requests never interleave deliveries, a re-entrant publish cannot deadlock.

### Negative

- Known defect 3: at-least-once only through the lab redelivery; no outbox, nothing persisted, a crash between a state change and the publish loses the event.
- Known defect 17: every order is serialised by the bus lock. In remote fulfilment mode the HTTP call to the service runs INSIDE `deliver`, so under the bus lock: a slow service (connect timeout 500 ms, request timeout 2000 ms) can hold every other order for up to that bound per delivery (PREDICTED direction, no measurement, scenario S07-10 shows the bounded timeout).
- Known defect 18: redelivery order is per subscriber, not per order.
- The first publish is lazy (`subscribers()` is resolved on first use), so a missing subscriber bean would show at the first order and not at startup (UNVERIFIED Spring behaviour).
- The `EventLog` drops the oldest envelope beyond 1000; a redelivery of a dropped id answers 404 `event_not_found`. The processed-event sets in the subscribers are not capped (my reading; a long-running lab grows them; reset clears them).
- Swallowing subscriber exceptions means a bug in a subscriber never reaches the client; it appears only in the log or as a stuck order in `/lab/consistency`.

## Validation

All PREDICTED, none run.

- Plain bus tests (no Spring): `InProcessEventBusPlainTest` (14): `publishAssignsSequentialIdsAndSecondsTimeAndDeliversToEverySubscriber`, `subscribersAreSortedByNameNotByLookupOrder`, `anEventPublishedByAHandlerIsDeliveredAfterTheCurrentEventFinished`, `aFailingSubscriberIsIsolatedAndRecordedFailedWithTheClassNameOnly`, `theInjectedFailureIsThrownBeforeTheSubscriberCodeRuns`, `theInjectedFailureIsStickyAndTheResetClearsItTheLogAndTheSequence`, `redeliverSendsTheEventToEverySubscriberAgainWithoutANewId`, `redeliverFailedRetriesOnlyTheFailedPairsInEventOrder`, `eventsPublishedByARetriedHandlerAreDeliveredRightAfterTheRetry`, `exclusiveSectionsAreReentrantReleaseTheLockOnFailureAndMayPublish`. `EventLogPlainTest.keepsAtMostTheLast1000EventsOldestFirst`, `FailureSwitchPlainTest.armedFailureIsStickyAndOnlyHitsTheNamedSubscriber`. Check C-17.
- Through HTTP: `ModularBehaviourTest.standardOrderLeavesThreeEventsInCausalOrderAllDelivered`, `billingFailureIsRecordedInTheEventLogForThatSubscriberOnly`, `redeliverFailedWhileTheListenerIsStillArmedChangesNothing`, `failureIsStickyAcrossOrdersUntilNoneIsSet`, `resetClearsTheLogTheSwitchTheProcessedSetsAndTheSequences`. Check C-10.
- Scenarios: S07-06 (duplicates, `deliveries` 4, 31 assertions, C-09), S07-07 (failure and redelivery, 50, C-10), S07-08 (late events and the redelivery-order hazard, 35, C-11), S07-10 (remote failure and bounded timeout, 37, C-13).
- Timing and lock effect: BLANK measurement; no latency claim.

| Measurement (BLANK until run) | Value |
|---|---|
| Latency of `POST /orders` in-process, remote with `NORMAL`, remote with `SLOW` | blank |

## Related known defects

17 section 8 items [3](../17-VERIFICATION.md), [4](../17-VERIFICATION.md), [10](../17-VERIFICATION.md), [17](../17-VERIFICATION.md), [18](../17-VERIFICATION.md), [23](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-06 messaging, D-16 distributed workflow), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [README.md](README.md).
- Source: [InProcessEventBus](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java), [EventLog](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/EventLog.java), [FailureSwitch](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/FailureSwitch.java), [Delivery](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/Delivery.java), [LabController](../../apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java), [EventPublisher](../../apps/modular/src/main/java/com/senior/ordertown/shared/EventPublisher.java), [EventSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/shared/EventSubscriber.java).
- Tests and scenarios: [InProcessEventBusPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/bus/InProcessEventBusPlainTest.java), [EventLogPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/bus/EventLogPlainTest.java), [FailureSwitchPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/bus/FailureSwitchPlainTest.java), [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java), [S07-06](../../scenarios/S07-06.sh), [S07-07](../../scenarios/S07-07.sh), [S07-08](../../scenarios/S07-08.sh), [S07-10](../../scenarios/S07-10.sh).
