# ADR-008: A client deadline header and a timeout budget that shrinks as it crosses hops

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. The 504 timing (an answer within the budget plus 150 ms), the cancellation behaviour of `HttpClient.sendAsync` futures (C-09), the gRPC context listener and deadline (C-10), the JDK `HttpServer` write failure after a client abort (C-11) and every timing tolerance (C-20) are UNVERIFIED. Limits: 17 section 8 items 7, 15 (OPEN); items 28, 29, 30, 35 (FIXED in the files, not run).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-004](ADR-004-grpc-protobuf-second-protocol.md), [ADR-009](ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md), [ADR-013](ADR-013-loopback-token-and-lab-endpoints.md), [ADR-015](ADR-015-webflux-variant-for-nonblocking-courier-dependency.md).

## Context

### Business context

`GET /api/v1/parcels/{id}/eta` depends on a separate, slow courier-planning service. When that service slows from milliseconds to seconds, a service without a time limit keeps every caller waiting, holds a thread per caller and finally cannot answer even the cheap tracking requests: a slow dependency became a thread, connection and memory problem. The caller must say how long it is willing to wait, and the service must spend that time across its own work and the downstream call.

### Functional requirements

- REST: header `X-Deadline-Ms`, integer 1..5000, default 1000; invalid is 400 `invalid_deadline` before any courier traffic.
- gRPC: the client deadline of the call (`Context.current().getDeadline()`), clamped to 1..5000 ms of remaining time; when the client set none, the server default of 1000 ms.
- The budget starts when the handler starts ([DeadlineBudget](../../backend/core/src/main/java/com/senior/parcelpath/core/deadline/DeadlineBudget.java), monotonic `System.nanoTime`, so wall-clock jumps cannot change it) and is spent from the outside in: the courier call gets `courierTimeoutMs(reserve) = max(1, remaining - 50)` ms.
- The courier request carries `X-Request-Id` and `X-Deadline-Ms: <remaining, at least 1>`; connect timeout 200 ms.
- Timeout: 504 `deadline_exceeded`; refused or reset connection, non-2xx, or an answer that is not JSON of the expected shape: 502 `courier_unavailable`.
- Cancellation (ADR-009): when the caller goes away, the in-flight courier call is cancelled where the protocol allows it.
- Lab only: `parcelpath.lab.unbounded-courier=true` (`start.sh --lab --unbounded-courier`) removes every timeout as the flawed baseline; startup refuses it unless `parcelpath.lab.enabled=true`.

### Non-functional requirements

- Predictable worst case: PREDICTED answer within the budget plus 150 ms (check C-20), never after the courier's own latency.
- Startup validation: `1 <= default`, `default <= max`, `0 <= reserve < default` ([StartupChecks](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/config/StartupChecks.java)).

### Constraints

- The courier simulator records `X-Deadline-Ms` but never obeys it (17 section 8 item 15): the budget is enforced by the caller, not by the callee.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Client-chosen deadline as a budget, header in REST, native deadline in gRPC, remaining time forwarded, reserve kept back for the answer (chosen) | Yes | The caller decides how long the answer is worth; every hop gets only what is left. |
| B. One fixed server-side timeout for the courier call | Yes | Simple; the caller cannot ask for less, and two hops in series can exceed the caller's patience. |
| C. Independent timeouts per hop with no shared budget | Yes | Common and easy; the sum of timeouts exceeds the caller's deadline (three hops of 1 s are a 3 s wait for a 1 s caller). |
| D. An absolute deadline timestamp header | Yes | Immune to queueing between hops; needs synchronised clocks, which the lab cannot assume. Relative milliseconds avoid it, at the price of ignoring network time. |
| E. Retries and hedging to cut tail latency | Yes | Valuable once timeouts exist; without a budget it multiplies load on a slow dependency. A later week. |
| F. Circuit breaker only | Yes | Protects the dependency over time; does not bound a single call. Complements A (Week 12). |

Selection criteria, in order: (1) the caller's patience bounds the work, (2) a slow dependency cannot exhaust threads, (3) the rule is testable with a fake courier, (4) the flawed baseline can be run next to it for contrast.

## Decision

Option A.

- MVC REST ([EtaController](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/api/EtaController.java)): id, deadline header, `courierFor` (404 and 409 before any courier traffic), then `etaAsync` and `awaitEta`. The HTTP request timeout is `courierTimeoutMs`; the handler thread waits at most `courierTimeoutMs + 25 ms` (`SAFETY_MS`) so the client's own timeout normally fires first; on a wait timeout it cancels the future, counts a courier timeout and answers 504.
- gRPC ([ParcelTrackingGrpcService](../../backend/tracking-mvc/src/main/java/com/senior/parcelpath/mvc/grpc/ParcelTrackingGrpcService.java)): budget from the context deadline, a cancellation listener cancels the courier future. With a client deadline the courier call normally ends as a courier TIMEOUT about 50 ms before the context deadline (`courier.timeouts`); only an explicit client cancel is counted as `courier.cancelled` (17 section 8 items 30 and 35).
- WebFlux ([CourierWebClient](../../backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/courier/CourierWebClient.java)): `Mono.timeout(courierTimeoutMs)`; the connect timeout is a Netty channel option; a connect timeout is also a 504 (item 29); `doOnCancel` sits downstream of `timeout`, so the cancel the timeout operator itself sends upstream does not count as a client cancellation.
- Worked examples (ILLUSTRATIVE arithmetic from the formula): `X-Deadline-Ms: 500` gives a courier timeout of about 449 to 450 ms, so the 504 is predicted at roughly 450 to 500 ms; the default 1000 gives about 949 ms; 5000 gives about 4949 ms; `X-Deadline-Ms: 40` gives `max(1, 40 - 50) = 1` ms, so a 504 is likely even from a fast courier on a busy machine (not deterministic). The scenario asserts only 1500 ms for a 500 ms budget to leave slack (S04-05).
- Little's law (L = lambda x W) shows why this matters (ILLUSTRATIVE): with 20 Tomcat threads and a 3000 ms courier delay without a timeout, one thread is held about 3 s per ETA call, so ETA capacity is about 20 / 3 = 6.7 requests per second and further requests queue; with a 500 ms budget the hold time is at most about 0.5 s, so the same pool allows about 40 requests per second.

## Rejected alternatives and reasons

- B and C: the caller cannot bound the total, the sum of hops can exceed its patience.
- D: needs clock synchronisation.
- E and F: complements, not substitutes; they need a bounded call first.

## Consequences

### Positive

- A slow courier costs the caller at most about its own deadline and costs the service at most one thread (platform mode) for that long; S04-05 predicts tracking stays fast while ETA calls time out.
- The same `DeadlineBudget` and `RequestValidation.deadlineMs` serve REST and gRPC, so one test of the arithmetic covers both (`DeadlineBudgetTest`, 7 tests).
- The flawed baseline can be started next to the fix: S04-05 part B predicts the same request returns only after the courier answered (at least 2500 ms for a 3000 ms delay).

### Negative

- The budget starts when the handler starts, so time spent waiting for a Tomcat worker thread (queued on an accepted connection) is not counted (S04-10 relies on this: requests waiting for a thread do not consume their 2000 ms).
- A timeout without cancellation leaks work: on MVC REST a client disconnect is not propagated; the handler thread waits until the courier answers or the budget ends (item 7). gRPC and WebFlux cancel.
- The reserve of 50 ms is a guess, not a measurement (ASSUMPTION); on a loaded machine the response may take longer than the reserve.
- The simulator ignores the forwarded deadline (item 15), so the downstream cannot stop early; a real service should.

## Risks and failure modes

- A very small deadline (below the reserve) turns into a 1 ms courier timeout and a near-certain 504; clients should not send values below roughly the reserve plus the expected courier latency (ASSUMPTION).
- A timer fires and the late courier answer arrives in the same instant: the code completes the result future once (`completeExceptionally` / `complete` return values decide which counter is incremented) so nothing is counted twice (item 30 FIXED).
- Someone enables `unbounded-courier` outside the lab: the startup check refuses it without lab mode; `/lab/config` shows the choice.
- Clock jumps cannot change a budget (monotonic time), but a long garbage-collection pause can: the answer is late, the 504 is still produced.

## Operational burden

`/lab/stats` shows `courier.calls`, `ok`, `timeouts`, `unavailable`, `cancelled`; the simulator's `GET /courier/stats` shows `aborted`, `inFlight`, `maxInFlight`, `lastDeadlineHeaderMs`; `bash scripts/courier.sh delay N` changes the downstream latency while running.

## Reversibility

HIGH: the defaults are properties; the formula is one method; the client wrappers hold the only timeout code.

## Evidence and verification

- Tests (PREDICTED to pass, not run): `DeadlineBudgetTest` (`courierTimeoutSubtractsTheReserve`, `courierTimeoutIsAtLeastOneMillisecondEvenWhenSpent`), `EtaTimeoutTest` (10, including `aShortDeadlineGives504WithinTheBudget`, `theDefaultBudgetGives504AfterAboutOneSecond`, `theCourierReceivesTheRequestIdAndTheRemainingDeadline`, `trackingStaysFastWhileAnEtaCallIsStuck`), `GrpcDeadlineAndCancelTest` (4), `RestDisconnectIsNotCancelledTest`, `ReactiveEtaTest` (7), `ReactiveCancellationTest` (2), `UnboundedBaselineTest` (4), `ValidationTest.anInvalidDeadlineHeaderIs400AndNeverCallsTheCourier`.
- Scenarios: S04-05 (bounded 504 versus unbounded hang), S04-06 (gRPC deadline gives DEADLINE_EXCEEDED, gRPC cancel gives CANCELLED, `courier.cancelled` at least 1 only after an explicit cancel, REST abort on MVC leaves `aborted` at 0), S04-10.
- Pending checks: C-09, C-10, C-11, C-20.

## Migration trigger

Reconsider if: a measurement shows the 504 later than budget plus 150 ms (C-20: raise the tolerance or the reserve); the REST disconnect gap matters (async handlers with a disconnect callback, item 7); the downstream can honour deadlines (make the simulator or the real service stop early, item 15); a retry layer arrives (add a shared retry budget so retries do not multiply load: Week 12).

## Links

- [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 7](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 28](../17-VERIFICATION.md), [item 29](../17-VERIFICATION.md), [item 30](../17-VERIFICATION.md), [item 35](../17-VERIFICATION.md)
