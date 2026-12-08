# ADR-009: The JDK HttpClient in the MVC runtime and the Reactor Netty WebClient in the reactive runtime for courier calls

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. That cancelling a `sendAsync` future closes the exchange (C-09), the JDK `HttpServer` write failure after a client abort (C-11), Reactor Netty cancellation and pooling (C-12, C-13) and the JDK client defaults are UNVERIFIED. Limits: 17 section 8 items 7, 15 (OPEN); items 28 and 30 (FIXED in the files, not run).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-008](ADR-008-deadline-header-and-timeout-budget.md), [ADR-010](ADR-010-http2-and-connection-reuse-policy.md), [ADR-015](ADR-015-webflux-variant-for-nonblocking-courier-dependency.md).

## Context

### Business context

Every ETA request makes one outbound call to the courier-planning service. How that call is made decides three things: whether it has a timeout, whether it is cancelled when the caller leaves, and how many connections it may hold. A client with no timeout, no cancellation and no connection limit is how a slow dependency becomes an outage.

### Functional requirements

- One shared client per runtime, created at start-up and closed at shutdown (`DisposableBean`).
- Per-request timeout from the deadline budget (ADR-008), connect timeout 200 ms (`parcelpath.courier.connect-timeout-ms`).
- Forward `X-Request-Id` and `X-Deadline-Ms`; strict validation of the answer: JSON object, `courierId` and `parcelId` equal to the request, `etaMinutes` a non-negative integer, otherwise 502 `courier_unavailable`.
- Counters per outcome: `calls`, `ok`, `timeouts`, `unavailable`, `cancelled`, each counted once.
- Cancellation: gRPC cancel or deadline cancels the in-flight call in the MVC runtime; a client disconnect cancels it in the reactive runtime; a REST disconnect on MVC does not (item 7).

### Non-functional requirements

- No new third-party HTTP client dependency in the MVC module; the reactive module uses what WebFlux brings.
- The client must never be the hidden bottleneck of a comparison that is about threads.

### Constraints

- The courier simulator is a JDK `HttpServer` speaking HTTP/1.1; the courier calls stay HTTP/1.1.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. JDK `java.net.http.HttpClient` with `sendAsync` in MVC, Reactor Netty `WebClient` in WebFlux (chosen) | Yes | No extra dependency in MVC, a cancellable future, built-in timeouts; WebClient is the natural nonblocking client for WebFlux. |
| B. Spring `RestClient` or `RestTemplate` (blocking) | Yes | Familiar; blocks the thread without a built-in cancel for a caller that has left; timeouts need request-factory configuration. |
| C. Apache HttpClient 5 or OkHttp | Yes | Mature, with explicit pool sizes (`maxConnPerRoute`); one more dependency and version to align. A strong production choice when pool control is needed. |
| D. `WebClient` in both runtimes | Yes | One client for both; makes the MVC runtime depend on Reactor and hides the blocking-wait cost the lab wants visible. |
| E. A resilience library (Resilience4j) around the call | Yes | Adds circuit breaker, bulkhead, retry; a Week 12 topic that needs the bounded call first. |

Selection criteria, in order: (1) a timeout and a cancel exist, (2) no new dependency in the MVC module, (3) the courier call is the only difference between runtimes besides the threading model, (4) the number of connections is explicit or its absence is documented.

## Decision

Option A.

- MVC: [CourierClient](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/courier/CourierClient.java) builds one `HttpClient` (`Version.HTTP_1_1`, connect timeout from the property) and uses `sendAsync`. It returns its own result future: cancelling it calls `exchange.cancel(true)` on the `sendAsync` future (a future made with `thenApply` would not propagate a cancel upstream, which is why the result is wired by hand). `result.complete` and `completeExceptionally` return values decide which counter is incremented, so a timeout and a late answer never both count. `awaitEta` waits `courierTimeoutMs + 25 ms` and, on its own timeout, cancels the future.
- Reactive: [CourierWebClient](../../backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/courier/CourierWebClient.java) uses a dedicated Reactor Netty `ConnectionProvider` named `courier`: 512 connections, 1024 pending acquires, 10 s acquire timeout, 10 s idle time (shorter than the idle timeout of the JDK `HttpServer` behind the simulator, which is assumed to be about 30 s: ASSUMPTION), disposed at shutdown. The default Reactor Netty pool is small, so 60 concurrent ETA calls would queue and lose their budget while waiting (item 28, FIXED in the files).
- The simulator ([CourierHandlers](../../backend/courier-sim/src/main/java/com/senior/parcelpath/courier/CourierHandlers.java)) runs on a virtual-thread executor, so a long delay never exhausts it, and counts a request as `aborted` when the response write raises an `IOException`; it writes the body in two parts with a 2 ms pause so that a closed client socket is noticed reliably (C-11).
- The unbounded lab baseline omits the request timeout and the wait limit in both clients.

## Rejected alternatives and reasons

- B: blocking and no first-class cancel; fine for simple internal calls.
- C: the better tool when a hard per-route pool limit is needed (see Negative); not chosen to keep dependencies small. Recorded as the first production step.
- D: would remove the platform-thread cost from the comparison.
- E: needs A first.

## Consequences

### Positive

- The same deadline arithmetic drives both clients; the same strict answer check and the same three outcomes (200, 504, 502) appear in both.
- A cancelled gRPC call reaches the courier: S04-06 predicts `courier.cancelled` at least 1 and the simulator `aborted` at least 1 after an explicit cancel.
- The reactive runtime can hold many slow calls without threads: `sixtyConcurrentSlowEtaRequestsShareFewThreads`.

### Negative

- The JDK client has no per-host connection limit in its API (ASSUMPTION about the JDK 21 defaults; verify on the Mac): in the MVC runtime concurrency towards the courier is bounded only by the Tomcat pool (200 platform threads) or, with virtual threads, by `max-connections` (2000). An unbounded client turns a slow dependency into connection and memory exhaustion, so a bulkhead (a semaphore per dependency) is the next step and is not implemented.
- A REST client disconnect on MVC is not propagated: the handler keeps waiting (item 7, shown on purpose).
- The simulator ignores the forwarded deadline (item 15) and cannot model partial responses, slow bodies, resets or TLS.
- Two client implementations are two sets of behaviour to keep equal (message texts differ in a few places: item 18).

## Risks and failure modes

- The `exchange.cancel(true)` call may not close the connection on the JDK client version in use (C-09); the symptom is `courier.cancelled` 1 with simulator `aborted` 0.
- A pooled connection closed by the server while idle makes the next call fail with a reset (502); the 10 s idle time in the reactive pool is a mitigation, the JDK client's behaviour here is an ASSUMPTION.
- `HttpClient.shutdownNow()` at destroy may leave calls in flight at shutdown; acceptable for a lab.
- A cancelled future that was already completed is skipped; the guard avoids double counting but depends on `isDone()` ordering (item 30 FIXED).

## Operational burden

Low: counters in `/lab/stats` (`courier.*`) and `GET /courier/stats`; the base URL is one property (`parcelpath.courier.base-url`).

## Reversibility

HIGH: each client is one class with one method used by the controllers and the gRPC service.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `EtaTimeoutTest` (`aFailingCourierGives502`, `aCourierAnswerOfTheWrongFormIs502`, `aCourierThatRefusesConnectionsGives502`, `parallelEtaCallsOverlapInsteadOfQueueing`), `GrpcDeadlineAndCancelTest.aCancelledCallIsObservedAsCancelledAndReachesTheCourier`, `ReactiveEtaTest` (7), `ReactiveCancellationTest.aClientDisconnectCancelsTheCourierCall`, `CourierSimTest` (15), `RequestStatsTest.courierCountersFollowTheEtaOutcomes`.
- Scenarios: S04-05, S04-06, S04-10, S04-12 (courier stopped gives 502 `courier_unavailable`, restarted gives 200).
- Pending checks: C-09, C-11, C-12, C-13.

## Migration trigger

Reconsider if: a measured run shows connection growth towards the courier (add a per-dependency bulkhead or move to a client with pool limits); `courier.cancelled` and `aborted` disagree (C-09, C-11); a real downstream needs HTTP/2 or TLS (configure the client and update the simulator or replace it); REST disconnect propagation becomes a requirement (async MVC handlers with a disconnect callback).

## Links

- [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law, connection budget), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-07, D-18)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 7](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 28](../17-VERIFICATION.md), [item 30](../17-VERIFICATION.md)
