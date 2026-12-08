# ADR-015: A WebFlux variant that calls a genuinely nonblocking courier dependency, kept next to the MVC runtime for comparison

## Status

- Decision status: ACCEPTED as a comparison variant for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Reactor Netty thread naming and pooling (C-13), client-disconnect cancellation through the WebClient chain (C-12), the Boot 4 WebFlux packages (`org.springframework.boot.webflux.error.ErrorWebExceptionHandler` is used by the error handler) and every timing are UNVERIFIED. Limits: 17 section 8 items 4, 17, 18 and 23 (OPEN); items 28 and 29 (FIXED in the files, not run).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-default-with-webflux-variant.md), [ADR-008](ADR-008-deadline-header-and-timeout-budget.md), [ADR-009](ADR-009-jdk-httpclient-and-webclient-for-courier-calls.md), [ADR-016](ADR-016-multi-module-maven-and-script-driven-runtime-modes.md).

## Context

### Business context

The honest question about reactive programming is: does it help? The answer depends on the whole path. A reactive server that calls a blocking library gains nothing and costs complexity; a reactive server whose slow dependency is itself called through a nonblocking client holds a slow call as a subscription (a small object) instead of a parked thread. The lab needs one runtime where the slow dependency is genuinely nonblocking, to put real numbers next to that sentence.

### Functional requirements

- The same REST contract as the MVC runtime on `127.0.0.1:20404` (HTTP/1.1 and h2c): same endpoints, same error codes, same limits, same `X-Request-Id` and body-limit rules; no gRPC and no TLS (item 4).
- The ETA endpoint calls the courier with Spring's `WebClient` on Reactor Netty; the deadline budget, the courier timeout, the 504 and 502 mapping and the counters are the same as in MVC (ADR-008).
- A client disconnect cancels the subscription and with it the WebClient call; it is counted as `courier.cancelled`, and a request cancelled before its status was recorded is counted as 499 in `requests.byStatus`.
- `/lab/stats` has the same keys; `threads.distinctHandlerThreads` counts distinct `reactor-http*` thread names, `virtualHandlerThreads` is 0.

### Non-functional requirements

- Reuse `core` for every rule, DTO and code so a difference between runtimes is a runtime difference.
- Unknown path under `/api/v1` is a plain 404 (`spring.web.resources.add-mappings=false`) and no response has a shape other than the contract body (`GlobalErrorWebExceptionHandler`).

### Constraints

- Nothing in the handlers may block an event-loop thread: `TrackingService` is in memory and CPU only (its per-parcel lock is held for microseconds), so it is called directly on the event loop; the only I/O is the courier call.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. A separate WebFlux module with annotated `@RestController` methods returning `Mono`, reusing `core` (chosen) | Yes | Same annotations as MVC, easy to compare side by side; no second copy of the rules. |
| B. WebFlux in the same module as MVC | No | Boot cannot run both web stacks as one application type; one module per stack is clearer. |
| C. MVC with virtual threads as the only comparison | Yes | Already runtime mode `mvc-virtual`; it keeps blocking code, so it cannot show the nonblocking dependency path. |
| D. Functional endpoints (`RouterFunction`) | Yes | A cleaner functional style; differs more from the MVC controllers and makes the side-by-side reading harder. |
| E. Vert.x or Netty directly | Yes | Fewer abstractions; leaves the Spring ecosystem used by the rest of the curriculum. |
| F. Kotlin coroutines | Yes | Readable async code; adds a language. |

Selection criteria, in order: (1) the courier call is genuinely nonblocking end to end, (2) the same contract and the same rules as MVC, (3) code that reads like the MVC version, (4) no claim of superiority without a measurement.

## Decision

Option A.

- [tracking-reactive pom](../../backend/tracking-reactive/pom.xml): `spring-boot-starter-webflux`, actuator, `parcelpath-core`; `spring.main.web-application-type=reactive`, port 20404.
- [EtaController](../../backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/EtaController.java): `Mono.defer`, same check order as MVC (id, deadline header, `courierFor`: 404 and 409 before any courier call), `DeadlineBudget` created when the handler starts, then `CourierWebClient.eta(...)`. [CourierWebClient](../../backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/courier/CourierWebClient.java): connect timeout as a Netty channel option, `Mono.timeout(courierTimeoutMs)`, strict answer parsing, `onErrorMap` to 504 or 502, `doOnCancel` for the cancel counter (placed after `timeout` so the timeout's own cancel is not counted). Pool: 512 connections, 1024 pending, 10 s acquire, 10 s idle (item 28).
- [RequestFilters](../../backend/tracking-reactive/src/main/java/com/senior/parcelpath/reactive/api/RequestFilters.java) (one `WebFilter` replacing the three servlet filters): request id, stats for `/api/v1/**` only, body-limit checks (411, 413) for POST, status recorded just before the response is committed.
- Parity work found by review (item 29, FIXED in the files): duplicate-key rejection and no property sorting in the mapper, same stats keys, 415 for a non-UTF-8 charset, courier reply ids must match, connect timeout gives 504, `/lab/stats?format=json`, `Cache-Control: no-store` on list and ETA.
- Expected-behaviour prediction (PREDICTED, not measured): with a 500 ms courier and 60 concurrent callers, `maxInFlight` is about 60, elapsed about 0.6 to 1 s, distinct handler threads about the number of CPU cores and at most max(4, cores) (the S04-10 assertion). The prediction would be wrong if something blocks an event-loop thread (a `Thread.sleep`, a blocking client), if the pool were the bottleneck, or if the machine has too few cores to run 60 timers promptly.
- Little's law still holds (L = lambda x W): 60 callers in flight with W = 0.5 s means about 120 requests per second at that concurrency; what changes is the cost of each waiting call (a subscription instead of a thread; ASSUMPTION, not measured).

## Rejected alternatives and reasons

- B: not possible as one application type.
- C: kept as a separate arm.
- D, E, F: different styles or tools, more difference to explain than lesson.

## Consequences

### Positive

- A fair three-way comparison on one contract: platform threads, virtual threads, reactive (S04-10). Waiting calls cost no thread in the reactive arm.
- Cancellation on disconnect works where MVC REST does not (item 7): `ReactiveCancellationTest.aClientDisconnectCancelsTheCourierCall`.
- The shared `HttpContractSuite` and the consumer contracts run on both runtimes (`theSharedHttpContractSuitePasses`, S04-11).

### Negative

- No gRPC and no TLS in this variant (item 4); gRPC comparisons need `mvc-platform` or `mvc-virtual`.
- Known behavioural differences: a POST to an unknown `/api/v1` path is 404 here and 405 on MVC (item 17); `message` texts differ (item 18); the body is parsed from raw bytes, so UTF-16 and UTF-32 bodies are accepted (item 23).
- A blocking call added later on an event-loop thread silently destroys the property the variant exists to show; the thread-count assertion in S04-10 is the guard.
- Reactive code is harder to debug (stack traces cross operators); the team skill cost is real (D-07).

## Risks and failure modes

- A default Reactor Netty pool made 60 concurrent calls queue and lose their budget before review (item 28); the dedicated pool is the fix and must be sized when the load model changes.
- The cancel signal may not travel up to the exchange as assumed (C-12): `courier.cancelled` stays 0 after a disconnect and the simulator `aborted` stays 0.
- `reactor-http` thread names may differ in Boot 4 or Reactor Netty (C-13): `distinctHandlerThreads` would read 0 or too many.
- Event-loop saturation by CPU work (large JSON) looks like latency everywhere; only in-memory, small responses are in scope.

## Operational burden

Low: `bash scripts/start.sh --runtime reactive --lab`; `--tomcat-threads` is ignored (the script says so); `/lab/config` shows the settings.

## Reversibility

HIGH: the module can be deleted; the scenarios S04-10 and S04-11 would lose their reactive arm.

## Evidence and verification

- Tests (PREDICTED to pass, not run): 49 declared tests in 7 classes, among them `ReactiveNonBlockingTest.sixtyConcurrentSlowEtaRequestsShareFewThreads`, `ReactiveEtaTest` (7), `ReactiveCancellationTest` (2), `ReactiveStatsTest` (6), `ReactiveSecureDefaultsTest` (9), `ReactiveValidationTest` (14), `ReactiveRestApiTest` (10).
- Scenarios: S04-10 (every request 200 in each runtime; reactive distinct handler threads at most max(4, CPU cores); durations REPORT ONLY), S04-11 (contracts on both runtimes).
- Pending checks: C-12, C-13, C-20.

## Migration trigger

Reconsider if: a measurement shows no advantage at the real concurrency (keep MVC with virtual threads for simplicity); the real dependency is blocking (JDBC, a legacy SDK): then reactive buys nothing; gRPC or TLS must be compared on the reactive stack (add them, item 4); the team lacks reactive skills (drop the variant from production plans, keep it as a lab).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-07 threading model), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitations: [17 section 8 item 4](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md), [item 28](../17-VERIFICATION.md), [item 29](../17-VERIFICATION.md)
