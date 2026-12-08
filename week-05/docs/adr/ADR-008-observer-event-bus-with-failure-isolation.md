# ADR-008: Observer through an in-process event bus with failure isolation

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The bus, listener and scenario S05-10 expectations are PREDICTED to pass, not run. Limits: 17 section 8 items 1, 11 and 13 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-007](ADR-007-state-pattern-for-payment-lifecycle.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-014](ADR-014-signed-webhooks-and-bounded-wait-over-async-confirmation.md), [ADR-016](ADR-016-loopback-secrets-and-lab-endpoints.md).

## Context

### Business context

Things happen after a payment moves: an audit trail must record it, a receipt must be issued once the money is taken, counters must be updated, and tomorrow a fraud check or a notification may want to know too. The payment path must not know any of them: a receipt printer that breaks must never turn a successful payment into an error, and adding a listener must not edit the orchestration. At the same time the order of effects matters for the lab: after one card payment the audit trail, the counters and exactly one receipt must be visible without waiting.

### Functional requirements

- Events (`PaymentDomainEvent(type, paymentId, orderId, detail, at)`): `payment.created`, `payment.state_changed`, `payment.failover`, `refund.completed`, `webhook.applied`, `webhook.duplicate`, `webhook.ignored`, `reconcile.resolved`. The detail of `payment.state_changed` is exactly `FROM->TO via TRIGGER` (a contract between publisher and listeners, built and parsed in one place: `stateChangeDetail` and `stateChange()`).
- Listeners: `AuditTrailListener` (every event per payment, arrival order), `ReceiptListener` (exactly one `Receipt` per payment, number `RCT-` plus the payment number, issued on the first `payment.state_changed` whose target is SUCCEEDED, whichever trigger got there: provider answer, webhook or reconciliation), `CounterListener` (count per type), `FaultyListener` (lab only: throws on every event while enabled).
- A listener that throws must not break the payment, must not stop the other listeners, and must be counted (`listenerFailures`, shown in `GET /lab/stats` as `bus.listenerFailures`).
- Delivery is synchronous, in subscription order (audit, receipt, counter, faulty), on the publisher's thread.

### Non-functional requirements

- The orchestration depends on a publisher and an event value, never on a concrete listener (Low Coupling).
- Counters must be consistent with listener effects: a reader that sees a per-type count also sees every failure that event caused.
- Testable without Spring; no library.

### Constraints

- In memory only ([ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md)): events are not persisted, so a restart forgets the audit trail, the receipts and the counters.
- Isolation covers exceptions only: a slow listener still slows the payment (item 11).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A small synchronous bus `PaymentEventBus` with a `PaymentListener` interface, subscription order, exception isolation and counters (chosen) | Yes | The delivery and failure contract is explicit, visible in about 70 lines and unit-testable without Spring; results are visible immediately after the request (deterministic assertions). Cost: a bus class of our own, and slow listeners block. |
| B. Spring `ApplicationEventPublisher` with `@EventListener` methods | Yes | Idiomatic and shorter. A listener exception propagates to the publisher unless an error handler is configured, listener order needs `@Order`, counting failures needs extra code, and the contract would be implicit in framework behaviour that differs by version (Spring 7: verify on the Mac). |
| C. Spring events with `@Async` or an executor | Yes | A slow listener no longer slows the payment. The effect appears later, so "one receipt after the payment" becomes eventual and tests must poll; ordering between listeners is lost. |
| D. A bounded queue plus one worker thread inside the application | Yes | Latency isolation and backpressure; adds shutdown, overflow policy and a loss window on restart. The honest next step when a listener is slow (see migration trigger). |
| E. `java.util.Observable` | No | Deprecated since Java 9, not type-safe, no failure isolation. |
| F. A message broker (Kafka, RabbitMQ) | Yes | Durable, decoupled, replayable; a Week 06 and later topic, needs infrastructure this week does not have. |
| G. Direct calls from `PaymentService` to an auditor and a receipt issuer | Yes | Simplest to read; every new reaction edits the orchestration and a failing receipt issuer must be guarded by hand at each call site. |

Selection criteria, in order: (1) an explicit failure contract (a listener never breaks a payment), (2) immediately visible effects for deterministic tests, (3) the orchestration never names a listener, (4) no dependency or infrastructure, (5) honest cost of the synchronous choice.

## Decision

Option A.

- `observer.PaymentListener { void onEvent(PaymentDomainEvent e); }` and `observer.PaymentEventBus` (a final class): listeners in a `CopyOnWriteArrayList` (subscribing while publishing is safe), `publish(event)` iterates in subscription order and wraps each call in `try`/`catch (RuntimeException)`, counting the failure with an `AtomicInteger` and moving on. After all listeners ran it increments the per-type counter (`ConcurrentHashMap<String, AtomicLong>`): the "total last" rule, so a reader that sees a type count also sees the failures that event caused. `listenerFailures()`, `listenerCount()`, `countsByType()` (sorted copy) and `reset()` (counters only, subscriptions kept).
- Publisher side: `core.Transitions.publish(type, payment, detail)` builds the event with the injected `Clock`; `Transitions.apply` publishes `payment.state_changed` after the payment's monitor is released (a listener may be slow or may read the payment). Other publishers: `PaymentService` (`payment.created`, `payment.failover`, `refund.completed`), `WebhookProcessor` (`webhook.applied`, `webhook.duplicate`, `webhook.ignored`), `Reconciler` (`reconcile.resolved`).
- Listeners: `AuditTrailListener` (`ConcurrentHashMap` of `CopyOnWriteArrayList`, events without a payment id are not kept, `trail(id)` returns a copy); `ReceiptListener` (`receipts.putIfAbsent`, a `containsKey` early return, a textual fallback parse so a slightly different detail never loses a receipt, amount, currency and provider looked up through `PaymentService::findPayment`, wired by `ServiceBeans.paymentFacade`; the lookup only reads the in-memory store and never blocks); `CounterListener` (an independent second count, so the bus counters and a listener can be compared); `FaultyListener` (`volatile boolean enabled`, throws `IllegalStateException` while enabled).
- Wiring: `ServiceBeans.paymentEventBus(...)` subscribes the four listeners in the contract order. `POST /lab/listeners/faulty?enabled=true|false` switches the faulty listener; `LabResetService.resetAll()` disables it and clears the bus counters and every listener's memory.

SOLID and GRASP mapping:

| Principle | Where |
|---|---|
| Open/Closed | A new reaction is a new `PaymentListener` and one `subscribe` line in `ServiceBeans`; `PaymentService` and `Transitions` do not change |
| Low Coupling, Indirection (GRASP) | The orchestration knows an event bus and an event record, not receipts or audit |
| Dependency Inversion | Listeners implement an interface owned by the observer package; the bus is a concrete final class (the subject), so the inversion is on the listener side only |
| Information Expert | The receipt listener owns the rule "one receipt per payment"; the event record owns the detail format |
| Liskov | Every listener tolerates garbage details (`receiptListenerIgnoresEventsWithoutPaymentIdAndToleratesGarbageDetails`) |

## Rejected alternatives and reasons

- B: right when the application already uses Spring events broadly and listener failures are acceptable to propagate; here the failure contract is the lesson and must not depend on a framework default.
- C and D: right when listeners are slow or unreliable; they trade determinism for latency isolation. They are the documented next step.
- E: deprecated.
- F: durability and fan-out beyond a single process; a later week.
- G: it is the coupling this record exists to avoid.

## Consequences

### Positive

- A broken listener never breaks a payment: `aFailingListenerNeverBreaksThePaymentAndOthersStillObserve` and `LabApiTest.theFaultyListenerIsCountedButNeverBreaksAPayment` assert a SUCCEEDED payment, `bus.listenerFailures` above zero and the other listeners still counting every event.
- Exactly one receipt per payment, whichever way the payment reached SUCCEEDED, even when a duplicate or repeated confirmation arrives (`repeatedSucceededEventsIssueExactlyOneReceiptAndKeepTheFirst`, `exactlyOneReceiptIsIssuedEvenWhenDuplicateAndRepeatedConfirmationsArrive`).
- Effects are visible immediately after the request returns, so the lab and the tests assert without polling.
- A new listener never edits the orchestration; adding one is a class and a line in the composition root.
- The detail format has one builder and one parser; a malformed detail is ignored, not fatal.

### Negative

- Synchronous: a slow listener slows the payment request, and for asynchronous confirmations it runs on the thread that delivers the callback. In this lab that thread is the UpiNet simulator's scheduler, so a slow listener would also delay later confirmations (PREDICTED reasoning from the design, not measured; item 11, check C-06).
- Only `RuntimeException` is isolated: an `Error` thrown by a listener propagates to the publisher.
- Failures are counted, not attributed: `listenerFailures` is one integer; the log of which listener failed and why is not kept (the bus keeps no exception message and no stack trace, and nothing is logged).
- At-most-once per listener, no retry, no persistence: a listener that failed misses the event for good, and a restart forgets the audit trail, the receipts and every counter (item 1). It is not an outbox.
- The audit trail and receipt map are unbounded until `clear()` (lab simplification).
- The bus is a concrete class: `PaymentService` cannot be given another subject without changing its constructor type.
- An observer-heavy design is more ceremony than direct calls for two reactions (item 13).

## Risks and failure modes

- A listener that blocks (a remote call) under load turns every payment into a slow payment; there is no timeout around a listener.
- A listener that publishes to the bus from `onEvent` can recurse; none does, and no guard exists.
- A listener that reads a `Payment` while the publisher still holds its monitor would deadlock; `Transitions.apply` releases the monitor before announcing and the aggregate calls no foreign code.
- A `ReceiptListener` without the payment lookup issues a receipt with amount 0 and provider "unknown" (the unwired fallback); `ServiceBeans` wires it for the refactored engine and not for the legacy engine (receipts are an observer feature of the refactored engine, [ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md)).
- If the order of subscription changes, tests that assume audit before receipt before counter could break; the order is part of the contract.

## Operational burden

Lab only: `POST /lab/listeners/faulty?enabled=true|false`, `GET /lab/stats` (`bus.listeners`, `bus.listenerFailures`, `bus.byType`, `receipts.issued`; `?format=flat` gives keys such as `bus.byType.payment.created`, `bus.byType.payment.state_changed`, `bus.byType.payment.failover`, `bus.listenerFailures`, `receipts.issued`), `POST /lab/stats/reset`, `POST /lab/reset`. A growing `bus.listenerFailures` in a real system would be an alert; here it is a number to read ([08-RUNBOOK](../08-RUNBOOK.md)).

## Reversibility

HIGH. The seam is `PaymentEventBus.publish` and `PaymentListener`; swapping the bus for Spring events, an executor-backed bus or a broker producer changes `ServiceBeans` and the bus class, and listeners keep their interface.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `PaymentEventBusTest` (8: `deliversToEveryListenerInSubscriptionOrder`, `aFailingListenerIsCountedAndNeverStopsTheOthersOrThePublisher`, `countsByTypeAreSortedAndCountEveryPublishedEvent`, `eventsAreCountedEvenWhenAListenerFailsOnThem`, `resetClearsCountersButKeepsSubscriptions`, `concurrentPublishersLoseNoCount`), `ListenersTest` (11: `receiptIsIssuedOnTheFirstTransitionToSucceededOnly`, `providerSuccessAndReconciledSuccessBothCountAndOtherTargetsDoNot`, `oneReceiptPerPaymentOnABusEvenWhenAnotherListenerFails`, `auditTrailKeepsEventsPerPaymentInArrivalOrder`, `faultyListenerNeverBreaksTheBusAndTheOtherListenersStillCountEveryEvent`), `PaymentDomainEventTest` (3: `detailBuilderProducesTheExactFormat`, `builtDetailParsesBackToTheSameValues`, `malformedOrForeignDetailsAndOtherTypesGiveEmpty`), `ObserverAndResetTest` (5: `aCardPaymentPublishesCreatedAndTwoStateChangesInOrder`, `exactlyOneReceiptIsIssuedEvenWhenDuplicateAndRepeatedConfirmationsArrive`, `webhookEventsAreCountedByKind`, `aFailingListenerNeverBreaksThePaymentAndOthersStillObserve`, `resetForgetsPaymentsEventIdsSequencesRefundNumbersAndIdempotencyKeys`), `LabApiTest.theFaultyListenerIsCountedButNeverBreaksAPayment`, `LabApiTest.statsJsonHasTheDocumentedShapeAndReflectsOnePayment`, `PatternCatalogTest` (the Observer group).
- Scenarios: S05-10 (after one card payment the audit trail has `payment.created` and two `payment.state_changed` events and `receipts.issued` is 1; with the faulty listener on, a payment still succeeds, `bus.listenerFailures` is above 0 and the counters still saw every event; the receipt count stays one after a duplicate webhook), S05-09 (webhook events), S05-11.
- Checks pending: C-06 (the async simulator's scheduler thread, the thread a callback listener runs on), C-08 (concurrency tests on the Mac) in [17-VERIFICATION](../17-VERIFICATION.md) section 4.
- No listener latency, delivery count under load or memory growth was measured; none is claimed.

## Migration trigger

Reconsider if: a listener must call something slow or remote (move that listener behind a bounded queue and a worker, option D, or an outbox plus a broker, option F, and add a timeout and a failure log per listener); an event must not be lost (persist it with the payment change in one transaction and publish from the outbox); listeners multiply or need ordering guarantees across payments (a partitioned broker); the audit trail needs retention (a store with limits, not a map); only two reactions will ever exist (inline, item 13).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-06 messaging approach)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md)
