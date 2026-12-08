# ADR-010: Bounded admission lanes (a bulkhead) in front of the database, instead of unbounded admission

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. AdmissionGateTest (10), ReadLaneSheddingTest (3) and S02-07 encode the intent; none has run. Tail-latency figures are PREDICTED only.
- Date: 2026-12-07 (generation date).
- Related: [ADR-008](ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [ADR-009](ADR-009-platform-threads-default-virtual-threads-switch.md), [ADR-011](ADR-011-deadlines-and-cancellation.md), [ADR-013](ADR-013-loopback-token-admin-lab-endpoints.md).

## Context

### Business context

During a flash sale thousands of people refresh the product page while a few press "reserve". If every request is accepted and left to queue for a connection, product reads can consume the connections the money path needs, tail latency grows without bound, and clients time out and retry, which adds load. The business prefers to answer some requests quickly with "busy, try again in a second" and keep checkout working.

### Functional requirements

- Two lanes, `checkout` (reserve, confirm) and `read` (product, cart, reservation lookup, inventory), each with `maxConcurrent`, `maxQueue`, `maxWaitMs`; defaults 4 / 8 / 500 ms each.
- Bounded mode: a request that finds no free permit waits only if fewer than `maxQueue` callers already wait, for at most `min(maxWaitMs, remaining request deadline)`; otherwise 503 `admission_rejected` with `Retry-After: 1`.
- A request whose deadline is already spent is answered 504 `deadline_exceeded` without running (`AdmissionGate.execute`).
- Reads cannot take checkout permits.
- Counters per lane in `/admin/stats`: inflight, waiting, peak waiting, admitted, rejected because the queue was full, rejected because the wait timed out.
- Unbounded mode (`phonerush.admission.mode=unbounded`) exists only as a lab baseline and is refused at start-up without `phonerush.lab.enabled=true`.

### Non-functional requirements

- Protected checkout capacity; explicit, fast overload response; no connection held by the gate itself.
- Bounded memory for waiting requests; fairness is approximate (fair semaphore, but a caller that finds a free permit is admitted without queueing).

### Constraints

- Pool size 10 by default (ADR-008); the two lanes together allow 8 concurrent database users (4 + 4), which leaves 2 connections for the expiry worker, admin calls and statistics (ASSUMPTION about intended headroom).
- Tomcat accepts up to 200 request threads (platform) or an unbounded number (virtual); the lanes are therefore the real concurrency limit toward the database.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Two bounded lanes (semaphore, bounded waiting room, max wait, deadline cap) per request class (chosen) | Yes | Cheap, local, explainable; separates read from money path; turns overload into 503s. |
| B. Unbounded admission, let Hikari's connection timeout be the only limit | Yes | Simplest; every request occupies a thread and waits up to the connection timeout; reads and checkouts compete in one queue; kept as the lab baseline (`--unbounded`). |
| C. One shared bounded lane | Yes | Bounds load but not the starvation of checkout by reads. |
| D. Tomcat thread pool limit only (`threads.max`) | Partial | Bounds platform threads; useless for virtual threads and mixes request classes. |
| E. Rate limiting (token bucket per client) | Yes, complementary | Limits clients, not the shared resource; does not protect against many clients. Not implemented ([17 section 8 item 17](../17-VERIFICATION.md)). |
| F. Waiting room or external queue in front of checkout | Yes, later | Appropriate for very large drops; a different architecture (queue and admission weeks). |
| G. Resilience4j bulkhead and circuit breaker | Yes | A standard library with metrics; adds a dependency and configuration; the hand-written gate (about 130 lines) is small enough to teach. |

Selection criteria: protects checkout, bounded waiting, observable counters, no extra dependency, testable without a database.

## Decision

`AdmissionGate` (a fair `Semaphore`, an atomic waiting counter, `LongAdder` counters) in two instances inside `Admission`. `CheckoutService` and `ConfirmService` use the `checkout` lane; product, cart, reservation lookup, inventory and the lab `hold`/`slow` calls use the `read` lane. The gate runs the work inside the permit and releases it in a `finally` block; it holds no connection. HikariCP bounds connections independently (ADR-008): the gate limits how many requests may try, Hikari limits how many do.

## Rejected alternatives and reasons

- B: only acceptable as an experiment; S02-07 compares it to A under overload.
- C: reads would starve checkouts; defeats the bulkhead purpose.
- D: ignores virtual threads and request classes.
- E: complementary, not a substitute; deferred.
- F, G: legitimate evolutions, out of scope for the first concurrency week.

## Consequences

### Positive

- Overload becomes fast 503s with `Retry-After: 1` and counters, rather than long waits (PREDICTED for S02-07: higher rejection rate and lower tail latency for admitted requests in bounded mode; growth of waiting threads in unbounded mode).
- Checkout is served while the read lane is saturated (ReadLaneSheddingTest `theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated`).
- Gate behaviour is unit tested without a database (AdmissionGateTest: concurrency never exceeded under 16 threads, full waiting room, max wait, spent deadline, deadline caps the wait, permit released on exception, unbounded admits more, counters consistent).

### Negative

- Limits are static guesses (4 / 8 / 500 ms, ASSUMPTION); too low wastes capacity, too high reintroduces queueing. The right values come from measured W and the pool bound (N / W).
- Rejection hurts the first people over the limit even if the database is momentarily idle; clients must implement backoff and honour `Retry-After`.
- Lanes protect checkout from reads, not from checkout bursts: ten buyers on a 4-permit lane with queue 8 can see rejections when the JVM is cold (which is why scenarios warm up and S02-01..03 raise the checkout wait to 5000 ms, [17 section 8 item 9](../17-VERIFICATION.md)).

## Risks and failure modes

- Bypass ([17 section 8 item 26](../17-VERIFICATION.md), OPEN): the `ExpiryWorker` takes pool connections outside the lanes; at pool 1 or 2 it is visible, so its batch is small (50). Admin endpoints also bypass the lanes.
- Lab endpoints ([17 section 8 item 17](../17-VERIFICATION.md), OPEN): `/lab/pin`, `/lab/nopin` and `/lab/context` are not behind a lane, and a lab request may hold a Tomcat thread for up to 5 s (`ms` is capped at 5000); `/lab/hold` and `/lab/slow` use the read lane. Lab mode is off by default and loopback only (ADR-013).
- Lanes sum above the pool (for example `--pool 2` with 4 + 4 permits): requests pass admission and then fail with `db_busy`, which is the intended S02-08 signal but also a misconfiguration pattern in production.
- Queue accounting under interruption: an interrupted waiter is rejected with 503; tested only indirectly.
- Retry amplification: clients that ignore `Retry-After` and retry immediately keep the lane full.

## Operational burden

Moderate: choose and review lane sizes with every pool change; alert on `rejectedQueueFull` and `rejectedWaitTimeout` rates; teach clients to back off.

## Reversibility

HIGH. `phonerush.admission.*` are properties (lab-only unbounded); the gate is one class used at four call sites (checkout, confirm, and the read-lane services). Removing it means Hikari timeouts become the only limit.

## Evidence

- Tests: AdmissionGateTest (10), ReadLaneSheddingTest (3), SecureDefaultsTest (`unboundedAdmissionIsRefusedWithoutLabModeButAcceptedWithIt`), AdminApiTest (stats list lanes). PREDICTED, not run.
- Scenario S02-07 (bounded versus unbounded under overload: rejection rate, tail latency, queue growth, checkout protection); S02-05 and S02-08 use the lanes while the pool is saturated.
- No check ID; the measurement table in [../11-PERFORMANCE.md](../11-PERFORMANCE.md) is blank until S02-07 runs.

## Migration trigger

Revisit when: lane waits or rejections are non-zero in steady state (resize or scale); several replicas share one database (global admission or a pooler is needed, per-JVM lanes multiply); the traffic needs per-client fairness (add rate limiting); a waiting room becomes necessary for drops far beyond what lanes can absorb.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls, D-19 admission model), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md)
- Known limitations: 17 section 8 items 9, 17, 26 ([17-VERIFICATION.md](../17-VERIFICATION.md))
