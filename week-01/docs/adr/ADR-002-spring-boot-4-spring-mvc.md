# ADR-002: Spring Boot 4.0.0 with Spring MVC on platform threads

## Status

- Decision status: ACCEPTED for Week 01.
- Evidence status: GENERATED / NOT EXECUTED. Spring Boot 4.0.0 and its starter artifact names were never resolved or built on the generation machine. Everything that depends on Boot 4 behaviour is UNVERIFIED.
- Decided: 2026-12-07 (generation date).
- Related: [ADR-001](ADR-001-java-21-lts.md), [ADR-011](ADR-011-loopback-binding-token-admin-lab-endpoints.md), [ADR-012](ADR-012-shell-scripts-maven-wrapper-bootstrap.md).

## Context

### Business context

Customers search the catalogue and open recommendations over HTTP; an administrator imports CSV. The service is a laboratory, not a product: its job is to produce clean, explainable JVM behaviour (thread dumps with understandable stacks, JFR stacks that name application frames, predictable allocation) under a simple request-per-thread model.

### Functional requirements

- JSON endpoints `GET /books`, `GET /books/{id}`, `GET /recommendations`, `GET /cache/stats`, `POST /admin/import`, `POST /admin/cache/clear` and lab-only `GET /lab/*`.
- Uniform JSON error body (`ApiError`) for every failure, including framework-level 404, 405, 415 and 400 (done by `ApiExceptionHandler extends ResponseEntityExceptionHandler`).
- Actuator `health` and `metrics` only (heap and GC metrics feed `heap_used_mib` in `scripts/lib.sh`).
- A switch between platform threads (default) and virtual threads (`spring.threads.virtual.enabled`), see comparison CMP-06 in [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md).

### Non-functional requirements

- One request is served by one thread from start to finish, so a thread dump and a JFR execution sample show the whole request (scenarios S01-04, S01-05, S01-06).
- Embedded server, single executable jar (`target/booknest.jar`), no external container.
- Secure defaults must be expressible in plain properties (`server.address=127.0.0.1`, actuator exposure list).
- Explicit Tomcat limits so they can be observed and tuned: `server.tomcat.threads.max=200`, `accept-count=100`, `max-connections=8192`.

### Constraints

- The specification names Spring Boot 4 for Week 01 (the master prompt and the generation brief). The pinned version is `4.0.0` in the `pom.xml` parent. It is a curriculum choice, not an independently verified one.
- The Web starter artifact in this POM is `spring-boot-starter-webmvc`; under Boot 3.x the equivalent is `spring-boot-starter-web`. The name is checked by C-01.
- No internet on the generation machine: nothing could be resolved.
- Java 21 (ADR-001).

## Options considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Spring Boot 4.0.0 + Spring MVC (servlet, blocking) | Yes (chosen) | Thread-per-request matches the teaching goal; Tomcat thread names appear in dumps; same annotations as Boot 3.x; virtual threads are a one-property switch. |
| B. Spring Boot 3.5.x + Spring MVC | Yes | Verified-in-practice line with the same programming model. Rejected as the primary choice because the specification names Boot 4; kept as the documented fallback (see Reversibility). |
| C. Spring Boot 4 + WebFlux (reactive) | Yes | Rejected: the handlers are CPU-bound and in-memory; there is no non-blocking I/O to exploit, and reactive stack traces hide the application frames that JFR and thread dumps are supposed to show. Reactive is a Week 04 comparison, not a Week 01 subject. |
| D. JDK `com.sun.net.httpserver` or a micro-framework (Javalin, Micronaut, Quarkus) | Yes | Rejected: the curriculum builds on Spring; framework internals (Tomcat executor, Jackson) are part of what a profile shows in production. |
| E. Plain servlet container without Spring Boot | Yes | Rejected: heavy hand-written wiring would bury the lessons in plumbing. |

## Decision

Use Spring Boot 4.0.0 (pinned in the POM parent) with `spring-boot-starter-webmvc` and `spring-boot-starter-actuator`, serving requests on Tomcat platform threads by default. Virtual threads are an opt-in at start-up (`bash scripts/start.sh --vthreads`, which passes `--spring.threads.virtual.enabled=true`). Actuator exposes only `health` and `metrics`.

## Consequences

### Benefits

- Familiar annotations, one jar, one command (`bash scripts/start.sh`).
- Clear request-per-thread semantics for profiling and for the thread-dump scenario.
- The same code runs under platform and virtual threads, which makes CMP-06 a clean A/B comparison.

### Costs

- Framework overhead appears in every profile (Tomcat, Spring MVC dispatch, Jackson); the lab must teach the learner to read past it.
- Boot 4 is new: class and package locations, starter names and metric names may differ from older documentation (checks C-01, C-06, C-10, C-15).

### Risks

- The pinned release may not resolve or may behave differently (C-01). The relaxed-binding rule for `BOOKNEST_ADMIN_TOKEN` is assumed (C-19). The virtual-thread property name is assumed (C-16).
- Tomcat limits in `application.properties` equal framework defaults only as understood at generation time; they are written down explicitly so a changed default cannot silently alter results.

### Failure modes

- Dependency resolution failure on first build: `scripts/_mvn.sh` prints Maven's error; no scenario can start.
- Package move at compile time (`@ConditionalOnProperty`, `ResponseEntityExceptionHandler`, test annotations): compilation fails; fix the imports (C-15).
- Metric JSON shape differs: `heap_used_mib` prints nothing and S01-01 fails its "heap measurements were not available" assertion (C-06).

### Operational burden

Low. One dependency set, no tuning in Week 01 beyond the explicit Tomcat limits. Dependency scanning and upgrade cadence are covered in [12-SECURITY.md](../12-SECURITY.md).

## Reversibility and migration trigger

- Reversibility: HIGH. Controllers use only `spring-web` annotations, `jakarta.servlet.http.HttpServletRequest` and `@Value`. Downgrading to Boot 3.5.x means changing the parent version and the starter artifact name, then re-running C-01, C-06, C-10 and C-15.
- Migration trigger to Boot 3.5.x: C-01 fails and cannot be fixed by a version correction. Migration trigger to WebFlux: only if handlers become non-blocking I/O bound (a database or remote call is introduced; see Week 04 for the comparison).
- Details: [21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md) section 5 (path M-B).

## Evidence or pending experiment

- Pending: C-01 (resolution), C-06 (actuator JSON), C-10 (metric names), C-15 (package locations), C-16 (virtual-thread property), C-19 (relaxed binding), C-03 (test discovery count and `local.server.port`). All in [17-VERIFICATION.md](../17-VERIFICATION.md) section 4, NOT EXECUTED.
- Tests: `BookNestApiTest` (14 tests) and `SecureDefaultsApiTest` (7 tests) start real servers on random loopback ports and exercise the status codes and error bodies promised above (PREDICTED to pass; not run).
- Comparison: CMP-06 (platform versus virtual threads) in [18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md).
