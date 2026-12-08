# ADR-001: Java 21 and Spring Boot 4 with Spring MVC as the default runtime (platform or virtual threads) and a WebFlux variant

## Status

- Decision status: ACCEPTED for Week 04.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was resolved, compiled or run. Spring Boot 4.0.0, its starter names (`spring-boot-starter-webmvc`, `spring-boot-starter-webflux`, `spring-boot-starter-actuator`), the Boot 4 package names used by `TlsConnectorConfig` (`org.springframework.boot.tomcat.servlet.TomcatServletWebServerFactory`), Jackson 3 (`tools.jackson.*`), Tomcat 11 and the Boot property that switches Tomcat to virtual threads are UNVERIFIED: verify on the Mac (checks C-01, C-03, C-08, C-14).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-in-memory-store-no-database.md), [ADR-005](ADR-005-grpc-java-and-protoc-maven-plugin-without-spring-grpc.md), [ADR-015](ADR-015-webflux-variant-for-nonblocking-courier-dependency.md), [ADR-016](ADR-016-multi-module-maven-and-script-driven-runtime-modes.md).

## Context

### Business context

ParcelPath is the tracking API of a fictional courier company. Partner systems read tracking over REST or gRPC, couriers post events, and the ETA call depends on a slow, separate courier-planning service. The week teaches how a request travels (DNS, TCP, TLS, HTTP/1.1, HTTP/2) and how a service behaves when a dependency is slow. The runtime must therefore let the same business rules run on three threading models so that the comparison is about threads and not about different code.

### Functional requirements

- One REST contract on every runtime (20401 for the MVC modes, 20404 for the reactive mode), one gRPC contract on the MVC modes (20402), an optional TLS connector (20403).
- Three runtime modes selected by `scripts/start.sh --runtime mvc-platform|mvc-virtual|reactive`: exactly one tracking runtime at a time plus the courier simulator.
- Business rules, validation, cursors, the deadline budget and the error model are written once and reused by every runtime ([../../backend/core/pom.xml](../../backend/core/pom.xml): `parcelpath-core` depends only on Jackson 3, no Spring).

### Non-functional requirements

- Java 21 language and library features (records, pattern matching, virtual threads); `java.version` 21 in the parent POM.
- Loopback only, secure defaults (ADR-013), deterministic fixture (ADR-002).
- Honest comparison: the MVC runtime blocks a thread while it waits for the courier, the WebFlux runtime does not (ADR-015). No claim about which is faster before a measurement.

### Constraints

- No Maven Wrapper; `mvn -q -Dmaven.test.skip=true package` builds everything once (ADR-016).
- The curriculum pins Spring Boot 4.0.0; the starter and property names of that release could not be checked on the generation machine.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Boot 4 on Java 21: Spring MVC as the default (platform threads), the same module switchable to virtual threads, WebFlux as a separate comparison module (chosen) | Yes | One familiar blocking programming model for the default; the property flip `spring.threads.virtual.enabled=true` changes only the executor; the reactive module reuses `core`. |
| B. WebFlux only | Yes | Best for a nonblocking dependency, but the week also teaches gRPC deadlines and blocking-style code that most teams run; a reactive-only service hides the platform-thread cost the lab wants to show. |
| C. MVC with virtual threads only | Yes | Removes the thread-pool ceiling but also removes the platform baseline that S04-10 needs for contrast. |
| D. Spring Boot 3.5 on Java 17 or 21 | Yes | Mature and verifiable today; does not exercise the Boot 4 / Spring 7 / Jackson 3 baseline of the curriculum and its later weeks. |
| E. Quarkus, Micronaut or Vert.x | Yes | Valid stacks; a different programming model per week multiplies the learning cost and the curriculum standardises on Spring. |
| F. JDK `HttpServer` only | Yes | Used for the courier simulator on purpose (ADR-009, ADR-016); too little structure for the product API (filters, error mapping, actuator). |

Selection criteria, in order: (1) the same rules on every threading model, (2) the default is the model most teams run, (3) the comparison runtimes cost no second copy of the business rules, (4) the pinned curriculum baseline.

## Decision

Option A.

- Parent: `spring-boot-starter-parent:4.0.0`, `java.version` 21 ([../../pom.xml](../../pom.xml)). Modules: `core`, `grpc-contract`, `tracking-mvc`, `tracking-reactive`, `courier-sim`, `lab-tools`.
- `tracking-mvc` is the default: embedded Tomcat on `127.0.0.1:20401` with explicit sizing `server.tomcat.threads.max=200`, `accept-count=100`, `max-connections=2000` and `spring.threads.virtual.enabled=false` ([application.properties](../../backend/tracking-mvc/src/main/resources/application.properties)).
- `start.sh --runtime mvc-virtual` passes `--spring.threads.virtual.enabled=true`; `RuntimeInfo.virtualThreads()` also makes `GrpcServerLifecycle` run the gRPC handlers on `Executors.newVirtualThreadPerTaskExecutor()`. `--runtime reactive` starts the WebFlux module (ADR-015). `--tomcat-threads N` (1..500) lowers the pool for S04-10.
- The service layer (`TrackingService`) uses one `ReentrantLock` per parcel and no `synchronized` around a blocking call, so it does not pin virtual-thread carriers (ASSUMPTION: the JDK 21 `HttpClient` and grpc-java internals were not inspected for pinning; verify on the Mac).
- Jackson 3 (`tools.jackson`) is used by `core` for the contract checker and by both runtimes.

## Rejected alternatives and reasons

- B and C: each removes one of the three comparison arms; the lab needs all three.
- D: safe but off the curriculum baseline; the Boot 4 risk is accepted and made explicit (C-01).
- E and F: other stacks, other weeks; F is kept only where a framework would add noise (the courier simulator).

## Consequences

### Positive

- One rule set, three executors: a behavioural difference between runtimes points at the runtime, not at duplicated logic (`ProtocolParityTest`, `theSharedHttpContractSuitePasses`, both PREDICTED to pass).
- Little's law gives the platform ceiling: concurrency L = lambda x W, so with W = 500 ms of courier wait and 20 Tomcat threads the ETA endpoint tops out near 20 / 0.5 = 40 requests per second, and 200 threads near 400 (ILLUSTRATIVE; S04-10 predicts about three waves of 500 ms for 60 callers on 20 threads).
- Switching a mode is a flag, not a rebuild.

### Negative

- Three runtimes mean three sets of behaviour to document and several known differences (17 section 8 items 4, 17, 18, 23).
- In `mvc-platform` the gRPC handlers run on grpc-java's default cached executor, not on the Tomcat pool, so `--tomcat-threads` does not bound gRPC concurrency; S04-10 only loads REST. State this whenever a gRPC thread claim is made.
- Virtual threads do not add capacity to the courier: it still receives every call (S04-10 production adaptation).

## Risks and failure modes

- Boot 4.0.0 or a starter name does not resolve: the build fails at the first `mvn` run (C-01); the module POMs are the only place to adjust.
- The Boot property for virtual threads may not reach the Tomcat executor (C-08); the symptom is `virtualHandlerThreads` 0 in `/lab/stats` (S04-10 hypothesis).
- A Tomcat 11 or Boot 4 package rename breaks `TlsConnectorConfig` at compile time (C-05).
- JIT, GC and virtual-thread scheduling make timings noisy on a laptop; the thread-model comparison is REPORT ONLY (17 section 8 item 9, check C-20).

## Operational burden

Low: `bash scripts/start.sh --runtime <mode> [--lab] [--tomcat-threads N]`; `GET /lab/config` shows `mode`, `virtualThreads`, `tomcatMaxThreads` of the running process (lab mode only).

## Reversibility

HIGH for the default (a property), MEDIUM for removing a runtime module (the shared contract suite and S04-10 depend on all three).

## Evidence and verification

- Tests (PREDICTED to pass, not run): `VirtualThreadModeTest` (`handlerThreadsAreVirtualAfterTwentyRequests`, `theEtaCallWorksOnVirtualThreads`, `aSlowEtaStillHonoursTheDeadlineOnVirtualThreads`), `ReactiveNonBlockingTest.sixtyConcurrentSlowEtaRequestsShareFewThreads`, `SecureDefaultsTest.theServerIsBoundToTheLoopbackAddress`.
- Scenarios: S04-10 (platform vs virtual vs WebFlux; asserts every request is 200, reactive distinct threads at most max(4, CPU cores), virtual threads at least 1; durations REPORT ONLY).
- PREDICTED direction, not a result: with a 500 ms courier and a 20-thread pool, platform threads need about three waves, virtual threads and WebFlux about one. The prediction would be wrong if the courier or the loopback client, not the pool, is the bottleneck.
- Pending checks: C-01, C-03, C-08, C-14, C-20.

## Migration trigger

Reconsider if: Boot 4.0.0 does not resolve (fall back to the latest Boot 4 patch or 3.5 and record it); `virtualHandlerThreads` stays 0 (set the executor explicitly); a measurement shows the platform pool is not the limiting factor (then S04-10 teaches the wrong lesson and must be redesigned); a later week needs a different baseline.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-07 threading model), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) (Little's Law), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitations: [17 section 8 item 4](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
