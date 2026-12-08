# ADR-009: Platform threads by default, virtual threads as an explicit switch

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The prediction "virtual threads do not add database capacity" follows from arithmetic; the pinning demonstration is JDK-build dependent and is reported, not asserted (17 section 8 item 21). Checks C-06 and C-11 pending.
- Date: 2026-12-07 (generation date).
- Related: [ADR-001](ADR-001-java-21-and-boot-4-with-spring-mvc.md), [ADR-008](ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [ADR-010](ADR-010-bounded-admission-lanes.md), [ADR-011](ADR-011-deadlines-and-cancellation.md).

## Context

### Business context

"Turn on virtual threads and the service scales" is a common claim. For a service whose work is mostly waiting for a database, the claim is half true: threads stop being scarce, but the database connection remains scarce. The curriculum needs the learner to be able to show, with the same workload, what changes and what does not.

### Functional requirements

- One property decides the model: `spring.threads.virtual.enabled` (default false; `start.sh --vthreads` sets `-Dspring.threads.virtual.enabled=true`).
- The model in use is reported by `GET /admin/stats` (`virtualThreads`, read from the serving thread) and by `/lab/pin` and `/lab/nopin` (`virtualThread` flag).
- `start.sh --vthreads --carriers N` fixes the virtual-thread scheduler parallelism and maximum pool size (`-Djdk.virtualThreadScheduler.parallelism=N`, `...maxPoolSize=N`).
- `--trace-pinned` adds `-Djdk.tracePinnedThreads=short`; JFR records `jdk.VirtualThreadPinned`.

### Non-functional requirements

- Same code and same database access on both models; only the thread type of request handling changes.
- Explain throughput with Little's Law: L = lambda * W. A pool of N connections with mean hold time W serves at most lambda = N / W transactions per second. Threads (platform or virtual) only change how many requests may WAIT for a connection, not how many the database serves per second.
- Everything labelled: pool 2, hold 200 ms gives a ceiling of 10 holds per second (ASSUMPTION, ILLUSTRATIVE); real hold times include network and commit time.

### Constraints

- Java 21: virtual threads are final; `synchronized` blocks pin a virtual thread to its carrier while it blocks inside (later JDKs are documented to reduce this, verify on the JDK in use); scoped values are preview only (ADR-001).
- Tomcat: `server.tomcat.threads.max=200`, `accept-count=100`, `max-connections=2000` in the defaults.
- JDBC driver internals (whether the pinned PostgreSQL driver version synchronises around socket I/O) are UNVERIFIED.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Platform threads (Tomcat pool of 200) by default; virtual threads by flag (chosen) | Yes | Conservative default; bounded thread count acts as a crude outer limit; the flag allows a like-for-like experiment (S02-05); behaviour is familiar from Week 01. |
| B. Virtual threads always on | Yes | Removes the thread ceiling; shifts the whole queue into the pool and the admission lanes; unbounded concurrency without limits upstream can overwhelm a pool, memory, or downstream systems. |
| C. Virtual threads for outbound calls only (an executor), platform for requests | Yes | Keeps request concurrency bounded while allowing cheap blocking fan-out; useful for gateways; not exercised by this single-database service. |
| D. Reactive stack (WebFlux, R2DBC) | Yes | See ADR-001. |
| E. Larger Tomcat thread pool on platform threads | Yes | Same effect as more concurrency: more waiters on the pool; memory cost per platform thread. |

Selection criteria: does the setup let the learner isolate the thread model as the only variable, is the default safe, is the result honest about the real limit (the pool).

## Decision

Default: platform threads. Switch: `spring.threads.virtual.enabled=true` through `start.sh --vthreads`, never changed implicitly by another flag. Concurrency limits do not depend on the thread model: admission lanes (ADR-010), Hikari size and timeouts (ADR-008) apply to both. `RequestContext` uses a `ThreadLocal`, which both thread types support; work handed to another thread must use `RequestContext.wrap`.

## Rejected alternatives and reasons

- B: attractive for services that wait on many slow remote calls; here the single database makes "more waiting threads" the wrong lesson, and unbounded admission is exactly the flawed baseline of ADR-010.
- C, D: later weeks.
- E: same physics as virtual threads at higher memory cost.

## Consequences

### Positive

- The experiment is clean: S02-05 runs the same 50-user `/lab/hold?ms=200` workload with pool 2 on platform and then virtual threads; the PREDICTED result is a similar number of successful holds per second (bounded by 10) and quick 503s, not a multiple.
- The learner sees why capacity planning starts at the database ([../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)).
- Pinning is made observable on purpose (S02-09): `/lab/pin` sleeps inside `synchronized`, `/lab/nopin` uses `ReentrantLock`.

### Negative

- Why a bigger pool or more threads can make saturation worse (not only "no better"): extra callers do not raise lambda; they raise the number waiting, so W as seen by clients grows (queueing), memory and scheduling overhead grow, client timeouts fire and retries add more load (a retry storm), and, if the extra threads become extra connections, more concurrent statements contend for locks and CPU inside the database and each takes longer. The bound N / W can then fall as W rises.
- Virtual threads carry real benefits for services bound by remote waits with generous downstream capacity; this ADR does not claim they are never beneficial, only that they do not add database capacity.
- With virtual threads the Tomcat thread limit no longer protects anything; only the admission lanes and the pool do.
- ThreadLocal use is cheap on virtual threads but easy to lose across hand-offs (S02-10).

## Risks and failure modes

- Pinning: a blocking call inside `synchronized` holds a carrier; with `--carriers 2` two such requests stall the whole server (S02-09). Result differs by JDK build (17 section 8 item 21: reported, not asserted, so the scenario can pass without showing pinning).
- Flag drift: `PHONERUSH_*` environment variables from `.env` can leak into runs (17 section 8 item 19); `start.sh` prints the effective values, but `--vthreads` has no environment default.
- `jdk.virtualThreadScheduler.*` flags may be ignored or renamed (C-11 pending).
- Metrics that count platform threads (for example Tomcat busy threads) become meaningless on virtual threads; use pool pending and admission counters instead.

## Operational burden

Low in the lab. In production, adopting virtual threads needs profiling for pinning, review of `ThreadLocal` and `synchronized` use in libraries, and updated dashboards.

## Reversibility

HIGH. A single property; no code depends on the model.

## Evidence

- Scenarios: S02-05 (platform versus virtual, pool 2, ceiling by Little's Law, checkout attempted during saturation), S02-09 (pinning with `--carriers 2`, JFR `jdk.VirtualThreadPinned`).
- Tests: LabEndpointsTest (`pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag`, context endpoint), RequestContextTest (8). PREDICTED, not run.
- Pending checks: C-06 (the `--vthreads` property takes effect; `jdk.VirtualThreadPinned` appears), C-11 (scheduler flags honoured), C-20 (`jcmd` and `jfr` on PATH).

## Migration trigger

Switch the default to virtual threads when: a measured run shows the service is limited by thread count (not by the pool or database), `synchronized` pinning is absent or the JDK reduces it, and admission lanes and timeouts are in place. Revert to platform threads when pinning or `ThreadLocal` loss is observed in production.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-07 threading model), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (section 3 Little's Law)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Known limitations: 17 section 8 items 19 and 21 ([17-VERIFICATION.md](../17-VERIFICATION.md))
