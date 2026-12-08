# ADR-012: Every remote call is bounded, every remote failure becomes one exception, and recovery is by redelivery of an idempotent request

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Checks C-10 (listener failure and redelivery), C-13 (remote failure, bounded timeout and recovery) and C-16 (loopback rules) are open (UNVERIFIED). Timing figures are ESTIMATE and PREDICTED only; the measurement table in this ADR is BLANK. Verify on the Mac (JDK `HttpClient` timing, Tomcat 11 and Spring Boot 4.0.0 behaviour are UNVERIFIED).
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 3, 4, 10, 17, 21, 22, 23 and 24 (all OPEN).
- Related: [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-011](ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

### Business context

Once fulfilment is a separate process it can be down, slow or confused, and the monolith must neither hang nor lose the order. The customer has paid for an invoice; the parcel is not yet shipped. The shop's promise is: the customer still receives 201 (the order exists and is invoiced), the order shows `INVOICED`, the request returns within a bound, and when the service is healthy again one operator action ships the stuck orders without shipping anything twice. In-process this failure mode does not exist; this ADR is the price list of what the extraction (ADR-010) added.

### Functional requirements (brief sections 3.1, 3.2, 4.4 and scenarios S07-10, S07-12)

- `HttpFulfilmentPort`: connect timeout 500 ms, request timeout 2000 ms (properties `ordertown.fulfilment.connect-timeout-ms` and `ordertown.fulfilment.read-timeout-ms`), no retry, no circuit breaker.
- Any I/O error, timeout, interruption, status other than 200 and 201, oversized or malformed body, missing field or receipt for another order becomes `FulfilmentUnavailableException`. Its message names the general cause only, never a response body.
- The bus records the failed delivery as `FAILED` (class name only), the other subscribers still run, and `POST /api/v1/orders` answers 201 with `status` `INVOICED`.
- The service in lab mode `FAIL` answers every `/api/v1/shipments` request 503 `service_unavailable`; in `SLOW` it delays each answer by `fulfilment.lab.slow-ms` (default 4000, range 100..30000) and then answers normally; `GET /actuator/health` is unaffected by either.
- `POST /lab/redeliver-failed` re-delivers every `FAILED` delivery, only to the subscriber that failed, in event order, and answers `{"redelivered":N,"stillFailing":M}`.
- Startup refuses a timeout outside 100..10000 ms (or missing), a remote mode without a URL and a URL that is not exactly `http://127.0.0.1:<port>` or `http://localhost:<port>` (no user info, no path beyond `/`, no query, no fragment).

### Constraints

- No broker and no outbox (17 section 8 item 3): the only retry mechanism is the lab redelivery.
- The delivery runs on the caller's thread under the bus-wide lock (ADR-006, 17 section 8 item 17).
- The callee must be safe to call twice for the same order: the service is idempotent per `orderId` (same lines replay 200 with `Idempotent-Replay: true`, other lines 409).

## Alternatives considered

| Option | Viable? | Assessment (criteria: (1) no hang, (2) the customer's 201 survives a downstream failure, (3) no duplicate shipment under retry or a timed-out-but-completed call, (4) the failure is visible to an operator, (5) code small enough to read) |
|---|---|---|
| A. Bounded connect and request timeouts, one exception type, failed delivery recorded, recovery by redelivery of an idempotent request (chosen) | Yes | Satisfies all five. The recovery is manual in the lab, which is the weakness (see Negative). |
| B. Retry with exponential backoff inside the port | Yes, premature | The call runs under the bus lock, so every retry multiplies the time all other orders wait. Correct timeouts must come first; backoff on top of wrong timeouts only hides them. |
| C. Circuit breaker (for example a resilience library) | Yes, later | Useful when the service is down for long: it stops spending 2.5 s per order. Adds a dependency and state to explain; this week's lesson is the bound itself. |
| D. Asynchronous call (queue, executor, callback) so the request does not wait | Yes | Needs a broker or an outbox to be reliable; an in-memory executor would lose work on a crash and would change the contract that `201` shows the state reached after delivery. It is the Week 08/09 direction. |
| E. No timeout (the JDK default is to wait without limit) | No | One slow service stops the whole shop, because the bus lock is held while waiting. |
| F. Long timeouts (30 s) "to make it work" | No | Parks every request behind a slow carrier; it trades correctness of the bound for a better demo. |
| G. Propagate the failure to the client as 502 or 500 | No | The order and the invoice exist; telling the customer "failed" would invite a duplicate order. The baseline does exactly this with 500 `order_failed` and a half-applied order (flaw 2). |
| H. Perform the remote call outside the bus lock (dispatch fulfilment on its own thread) | Yes, later | Removes the serialisation but breaks the "201 reflects the state reached" rule and needs its own ordering story (ADR-008). |

## Decision

Option A.

### The bounds

| Bound | Value | Where | Why |
|---|---|---|---|
| Connect timeout | 500 ms | `HttpClient.Builder.connectTimeout` | On loopback a refused connection is immediate; 500 ms covers a busy host without parking a thread. |
| Request timeout | 2000 ms | `HttpRequest.timeout` | Bounds the wait for the response; the lab service answers in well under that when `NORMAL`. It is the property named `read-timeout-ms`, but it is a request timeout: it does not bound a slow BODY after the headers arrived (17 section 8 item 22). |
| Range accepted at startup | 100..10000 ms each | `StartupChecks.check` | Below 100 ms a timeout is noise; above 10 s a request parks the bus lock too long. |
| SLOW delay of the lab service | default 4000, 100..30000 ms | service `StartupChecks`, `LabMode.SLOW` | Larger than the client's request timeout on purpose, so S07-10 exercises the timeout. |
| Response body cap | 64 KiB, in characters, after buffering | `HttpFulfilmentPort.MAX_BODY_CHARS` | A receipt is tiny (17 section 8 item 22). |

Worst-case wait of one call: PREDICTED about 2.5 s (connect plus request timeout, ESTIMATE; the two timeouts are separate in the JDK client). That time is spent while the bus lock is held.

### The failure path

```mermaid
sequenceDiagram
    participant C as "Client (simulated)"
    participant O as "OrderService"
    participant B as "InProcessEventBus (one lock)"
    participant F as "FulfilmentSubscriber"
    participant P as "HttpFulfilmentPort"
    participant S as "fulfilment-service (simulated, port 20703)"
    C->>O: "POST /api/v1/orders"
    O->>B: "publish OrderConfirmed"
    B->>B: "billing issues the invoice, publishes InvoiceIssued"
    B->>F: "deliver InvoiceIssued"
    F->>P: "ship(orderId, lines)"
    P->>S: "POST /api/v1/shipments (connect 500 ms, request 2000 ms)"
    S--xP: "refused, 503, timeout or garbage"
    P-->>F: "FulfilmentUnavailableException (no body in the message)"
    F-->>B: "exception, event id NOT marked processed"
    B->>B: "record fulfilment FAILED, continue with the other subscribers"
    B-->>O: "publish returns"
    O-->>C: "201, status INVOICED"
    Note over C,S: "later: POST /lab/redeliver-failed re-delivers InvoiceIssued to fulfilment only"
```

### The recovery rules

1. The callee is idempotent per `orderId`: a request that timed out at the client but still completed at the service (it does: `SLOW` sleeps and then creates the shipment) is a replay when redelivered, same shipment id, header `Idempotent-Replay: true`. The client cannot know whether a timed-out call worked; the business key makes the question irrelevant.
2. The subscriber marks the event processed only after the shipment is recorded, so a failed delivery stays redeliverable.
3. `redeliverFailed` retries only `(event, subscriber)` pairs that are recorded `FAILED`, in event order; events published by a retried handler (`OrderShipped`) are delivered right after the retry.
4. Reachability is NOT checked at startup: the monolith starts even when the service is down. That is deliberate, the failure is handled per order, and the diagnostic hypothesis of S07-09 says so.
5. Messages never include a response body (a parser message may quote it), and the remote URL is loopback-only by startup check (C-16).

### Worked examples

1. Service down for one order (S07-10, FAIL mode). Order 1 answers 201 `INVOICED`; `GET /api/v1/shipments/ORD-000001` is 404; P1 reserved is 2; `/lab/consistency` says `consistent: true` with `stuckOrders` 1; `GET /lab/events` shows `"subscriber":"fulfilment","status":"FAILED"`; the service itself answers 503 `service_unavailable` while its health stays 200.
2. Service slow (S07-10, SLOW mode, 4000 ms against a 2000 ms bound). Order 2 answers 201 `INVOICED` after about 2 s (PREDICTED between 1500 and 9999 ms, the assertion bounds); the modular health still answers 200. The service creates the shipment after its delay anyway, so the scenario polls it, bounded.
3. Recovery. Mode back to `NORMAL`; `POST /lab/redeliver-failed` answers at least 2 redelivered and 0 stillFailing; both orders become SHIPPED; each order has exactly one shipment in the service with the same id as the monolith's view; a direct replay POST of ORD-000002 answers 200 with `Idempotent-Replay: true`; a second `redeliver-failed` redelivers 0; P1 ends on hand 1, reserved 0.

### Measurement table (BLANK, to be filled on the Mac)

| Measurement | in-process | remote NORMAL | remote FAIL | remote SLOW |
|---|---|---|---|---|
| `POST /api/v1/orders` elapsed time (ms) | blank | blank | blank | blank |
| Order status after the response | blank | blank | blank | blank |

PREDICTED direction only: remote adds a network call; FAIL answers fast (refusal or 503); SLOW is bounded near the request timeout. No claim is made about throughput.

## Consequences

### Positive

- A downstream failure cannot reach the HTTP client as a 5xx: the bus isolates it, the order is INVOICED and visible.
- The bound is explicit, validated at startup and tested with a deliberately short timeout (300 ms) so the test does not wait seconds.
- A timed-out call that actually succeeded is harmless, because of the business key.
- The message hygiene (class names and general causes only) keeps response bodies and parser texts out of logs and event records.

### Negative

- Recovery is manual: nothing calls `redeliver-failed` automatically. A real system needs an outbox with a scheduled redelivery and an alert on the age of the oldest INVOICED order (17 section 8 items 3 and 10).
- The remote call holds the bus-wide lock for up to about 2.5 s, and so does each retry inside `redeliverFailed`; one failing service therefore delays every other order, not only its own (item 17). The prediction is a direction, not a measurement.
- No retry, no circuit breaker, no pool tuning (item 10).
- The request timeout does not bound a slow body, and the 64 KiB cap bounds what is parsed, not what is read (item 22).
- The service applies its `FAIL` mode inside the controller methods, so a request with a wrong HTTP method answers 405 and not 503 (item 21, no contract test).
- The two implementations of the port differ on a repeated `orderId` with other lines (item 24): a reset of the monolith alone can turn a replay into a 409, which the client reports as unavailable (ADR-010, worked example 3).
- `BillingSubscriber` marks an event processed before it publishes `InvoiceIssued` (item 23); a failure between the two leaves an invoice with no follow-up event, and a redelivery of the same event is a no-op. It sits upstream of this ADR's path but shows the same class of gap.
- Stock stays reserved while an order waits INVOICED (item 4); that is the intended consistency window, not a leak.

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Client: `aSlowServerBeyondTheReadTimeoutIsGivenUpOnWithinABound`, `aRefusedConnectionBecomesUnavailable`, `anInterruptedCallBecomesUnavailableAndRestoresTheInterruptFlag`, `status500BecomesUnavailableWithoutLeakingTheBody`, `status503BecomesUnavailable`, `status409BecomesUnavailable`, `timeoutsMustBePositive` | [HttpFulfilmentPortAdapterTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPortAdapterTest.java) | C-13, C-17 |
| Spring context against a fake service: `serviceUnavailableLeavesTheOrderInvoicedWithTheDeliveryFailed`, `redeliverFailedWhileTheServiceIsStillDownKeepsTheOrderInvoiced`, `afterTheServiceRecoversRedeliverFailedShipsTheOrderExactlyOnce`, `redeliveringInvoiceIssuedAfterShippingCreatesNoSecondRemoteShipment` | [ModularRemoteModeTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularRemoteModeTest.java) | C-13 |
| Bus: `aFailingSubscriberIsIsolatedAndRecordedFailedWithTheClassNameOnly`, `redeliverFailedRetriesOnlyTheFailedPairsInEventOrder`, `redeliverFailedCountsDeliveriesThatFailAgain`, `eventsPublishedByARetriedHandlerAreDeliveredRightAfterTheRetry` | [InProcessEventBusPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/bus/InProcessEventBusPlainTest.java) | C-10, C-17 |
| Subscriber: `portFailurePropagatesAndLeavesNoShipmentAndNoEvent`, `failedDeliveryIsNotMarkedProcessedSoARedeliveryShips` | [FulfilmentSubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriberPlainTest.java) | C-10, C-13 |
| Startup bounds: `refusesTimeoutsOutsideOneHundredToTenThousandMillisecondsOrMissing`, `remoteModeRefusesEveryNonLoopbackOrMalformedUrl`, `refusalMessagesNameThePropertyAndNeverEchoTheValue`; service `slowMsOutsideOneHundredToThirtyThousandIsRefusedAndTheMessageNamesTheProperty` | [StartupChecksPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/config/StartupChecksPlainTest.java), [service StartupChecksPlainTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/config/StartupChecksPlainTest.java) | C-16 |
| Service modes: `failModeAnswers503ServiceUnavailableOnShipmentRequestsWhileHealthStaysUp`, `slowModeSleepsTheConfiguredTimeAndStillAnswersCorrectly`; contract `failModeAnswers503ForEveryShipmentRequestWhileHealthStaysUp`, `slowModeStillAnswersCorrectly` | [LabModesTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/LabModesTest.java), [ShipmentContract](../../contract/src/test/java/com/senior/ordertown/contract/ShipmentContract.java) | C-13 |
| Scenario S07-10 (37 assertions: FAIL mode 11, SLOW mode 7, recovery 19) and S07-12 (refusals, 12 of 53 assertions) | [S07-10](../../scenarios/S07-10.sh), [S07-12](../../scenarios/S07-12.sh) | C-13, C-16 |

What would make the prediction wrong: a 5xx on the order in FAIL or SLOW mode (the failure reached the customer, so the bus did not isolate it), an elapsed time near or above 4000 ms (the request timeout is not applied), status SHIPPED in SLOW mode (the client waited the full delay), an order still INVOICED after redelivery with the service healthy, or a replay that answers 201 (the service is not idempotent). The hypotheses are in the header of S07-10.

## Reversibility

HIGH. Timeouts are two properties; the exception type is part of the port contract and any later retry or breaker wraps the port without changing the subscriber. Reverting to in-process (ADR-010) removes the failure mode altogether.

## Migration trigger

Reconsider when a remote dependency is down often enough that 2.5 s per order matters (add a circuit breaker, then retry with backoff, in that order and only after the timeouts are right); when stuck orders must heal without an operator (an outbox with a scheduled redelivery, ADR-016 and Week 09); when the lock hold is shown by measurement to dominate (dispatch the remote step outside the bus lock, option H, with an ordering story); or when the body bound must be strict (a streaming read with a hard limit).

## Links

- [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law: wait time held under one lock limits throughput), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Source: [HttpFulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java), [FulfilmentSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java), [InProcessEventBus](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java), [StartupChecks](../../apps/modular/src/main/java/com/senior/ordertown/platform/config/StartupChecks.java), [LabController](../../apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java), [service ShipmentController](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/api/ShipmentController.java), [service InMemoryShipmentStore](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/store/InMemoryShipmentStore.java), [BillingSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/BillingSubscriber.java)
- Known limitations: 17 section 8 [item 3](../17-VERIFICATION.md), [item 4](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md)
