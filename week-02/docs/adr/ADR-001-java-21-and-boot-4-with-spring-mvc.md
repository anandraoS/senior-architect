# ADR-001: Java 21 and Spring Boot 4 with Spring MVC (blocking JDBC) as the runtime stack

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was compiled or started. Boot 4.0.0, Spring Framework 7, Jackson 3, JUnit 6 and the `spring-boot-starter-webmvc` artifact name are UNVERIFIED ([17-VERIFICATION.md](../17-VERIFICATION.md) section 4 check C-01; section 8 item 29).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-007](ADR-007-jdbcclient-and-explicit-sql.md), [ADR-009](ADR-009-platform-threads-default-virtual-threads-switch.md), [ADR-011](ADR-011-deadlines-and-cancellation.md).

## Context

### Business context

PhoneRush is a fictional smartphone flash sale: ten shoppers, three phones, one SKU. The business outcome is that exactly three reservations succeed and seven shoppers are told "out of stock" cleanly. The lab exists to teach what a request thread, a connection pool and a database row do under contention, so the runtime must make those three things visible rather than hide them.

### Functional requirements

- HTTP endpoints for products, cart, checkout, confirm, inventory, admin and lab (brief section 4).
- Transactions across several statements (`TransactionTemplate`) with explicit control over scope.
- A request-scoped context (request id, deadline) that reaches the database layer.
- A switch between platform threads and virtual threads, without code changes (ADR-009).

### Non-functional requirements

- One stack the learner can run on a laptop; no distributed runtime.
- Blocking JDBC is a given (PostgreSQL driver); the model of "one thread waits for one connection" must stay honest.
- Reproducible versions: pinned parent, `java.version` 21.
- Same stack as Week 01 so that the Week 01 vocabulary (threads, JFR, heap) carries over.

### Constraints

- Java 21 (LTS) is the curriculum level; scoped values are a preview feature in 21 and are deliberately not used ([RequestContext](../../src/main/java/com/senior/phonerush/api/RequestContext.java) uses a `ThreadLocal`).
- Maven only, no wrapper committed, no JPA, no Flyway, no ORM (brief section 1).
- Static generation: nothing was resolved from Maven Central; versions are reasoned, not observed.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Java 21, Spring Boot 4.0.0, Spring MVC (servlet, blocking), `JdbcClient`/HikariCP (chosen) | Yes | Matches the blocking driver; thread-per-request makes pool waits, thread dumps and pinning observable; one `spring.threads.virtual.enabled` switch; continuity with Week 01. |
| B. Java 21, Spring WebFlux with R2DBC | Yes | Non-blocking end to end; but a different programming model, different transaction and error semantics, and the lesson "virtual threads versus a small pool" would be replaced by reactive back-pressure. A valid production choice, deferred. |
| C. Java 21, Spring WebFlux over blocking JDBC on a bounded scheduler | Yes, with care | Mixes models; hides the same pool bound behind an executor; harder to read for a first database week. |
| D. Spring Boot 3.5 (older, widely deployed line) with MVC | Yes | Better-known behaviour and probably more complete documentation; rejected only because the curriculum pins Boot 4 from Week 01 and one stack per curriculum reduces confusion. Recorded as the fallback if C-01 fails. |
| E. Quarkus or Micronaut | Yes | Not wrong; out of scope for a Spring-centred curriculum. |
| F. A later Java LTS release | Yes | Newer JDKs reportedly reduce `synchronized` pinning of virtual threads; but S02-09 deliberately demonstrates pinning on Java 21. Recorded as an upgrade path, not adopted. |

## Decision

- Java 21, Spring Boot 4.0.0 through `spring-boot-starter-parent`, `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc` (HikariCP arrives transitively), `spring-boot-starter-actuator`, the PostgreSQL driver at runtime scope, `spring-boot-starter-test` at test scope.
- Spring MVC on Tomcat with platform threads by default (`spring.threads.virtual.enabled=false`); `server.tomcat.threads.max=200`.
- No framework beyond that: no Spring Security (ADR-013), no JPA (ADR-007), no Flyway (ADR-016).

## Rejected alternatives and reasons

- WebFlux/R2DBC (B, C): changes the thing being studied. The Week 02 question is "what limits a blocking service", and the reactive answer needs its own week.
- Boot 3.5 (D): rejected for consistency, not for technical inferiority; reinstated if Boot 4 artifacts do not resolve.
- Quarkus, Micronaut (E): no evidence they would teach the Week 02 lessons better; leaving them out is scope control, not a verdict.
- A later JDK (F): would weaken the pinning demonstration; the lab states the Java 21 behaviour explicitly.

## Consequences

### Positive

- The thread, the permit and the connection are three separate, visible resources (Tomcat thread, admission lane, Hikari pool).
- `ThreadLocal` request context works on platform and virtual threads alike and its failure on hand-off threads is demonstrable (S02-10, [RequestContextTest](../../src/test/java/com/senior/phonerush/api/RequestContextTest.java)).
- Familiar tooling: `jcmd`, JFR, thread dumps work as in Week 01.

### Negative

- Blocking MVC needs a pool and admission limits to stay stable under overload (ADR-008, ADR-010); a reactive stack would shift, not remove, that need.
- Boot 4 and Spring 7 APIs used here (`ResponseEntityExceptionHandler` signature, `JdbcClient` overloads, actuator metric names, test infrastructure without `TestRestTemplate`/`MockMvc`) are written from memory of the 3.x line and may need small edits on the Mac.
- Scoped values are unavailable without preview flags, so context propagation is manual (`RequestContext.wrap`).

## Risks and failure modes

- Dependency resolution fails for a Boot 4.0.0 artifact name (C-01): the build stops before any scenario; the fallback is D with renamed starters.
- Jackson 3 or Spring 7 behaviour differs in JSON shapes (C-04): tests that check substrings fail loudly.
- `synchronized` pinning (S02-09) behaves differently on the learner's JDK build than described: the scenario reports rather than asserts it (17 section 8 item 21).

## Operational burden

Low for the lab: one JVM, one jar, started by `scripts/start.sh`. In production the stack choice also implies JDK patching and Boot upgrade cadence (not exercised here).

## Reversibility

MEDIUM. The service layer is plain Java over `JdbcClient`; controllers are thin. Moving to Boot 3.5 is mechanical (starter names, a few package moves); moving to a reactive stack is a rewrite of the service and repository layers.

## Evidence

- Pending checks: C-01 (Boot 4.0.0, JDBC starter and driver resolve), C-04 (JSON shapes), C-14 (`local.server.port`, test discovery count), C-06 (`--vthreads` property). All NOT EXECUTED.
- Tests that exercise the stack decision: [PhoneRushApiTest](../../src/test/java/com/senior/phonerush/PhoneRushApiTest.java) (23), [SecureDefaultsTest](../../src/test/java/com/senior/phonerush/SecureDefaultsTest.java) (9). PREDICTED to pass, not run.

## Migration trigger

Reverse or revisit when: C-01 fails and cannot be repaired by version choice; a measured scenario shows the thread-per-request model cannot reach the target on the available database (then change the bottleneck first, not the framework); or the curriculum moves to a newer LTS (then S02-09 must be re-run, because the pinning result is JDK-dependent).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-07 threading model, D-03 data access)
- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md)
- Known limitation: [17 section 8 item 29](../17-VERIFICATION.md) (framework versions UNVERIFIED)
