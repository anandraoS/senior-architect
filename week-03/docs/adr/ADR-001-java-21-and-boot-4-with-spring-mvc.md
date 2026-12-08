# ADR-001: Java 21 and Spring Boot 4 with Spring MVC (blocking JDBC on platform threads)

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was resolved, compiled or run. The Boot 4.0.0 starter names, Spring Framework 7, Hibernate 7, Jackson 3, JUnit 6 and Hikari 7 behaviour are UNVERIFIED (checks C-01, C-04, C-05, C-06, C-12, C-14; 17 section 8 items 22, 57, 58, 59).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-010](ADR-010-jdbc-primary-jpa-comparison-variant.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md), [ADR-013](ADR-013-compose-postgresql-with-tests-against-it.md).

## Context

### Business context

PocketBank is a fictional retail bank laboratory: account holders transfer simulated money, an auditor reconciles the ledger. The point of the week is what happens inside a database transaction when many requests touch the same two rows. The runtime must therefore keep one request on one thread on one database connection for the whole transaction, so that lock hold time, pool arithmetic and deadlocks are visible and explainable.

### Functional requirements

- `POST /transfers` with an `Idempotency-Key` header, `GET /accounts`, `GET /accounts/{id}/ledger`, `GET /audit/reconciliation`, token-protected `/admin/**`, lab-only `/lab/**` ([01-REQUIREMENTS.md](../01-REQUIREMENTS.md)).
- Three persistence adapters behind one port (`TransferEngine`): `jdbc`, `jpa`, `mongo`, chosen at start with `pocketbank.persistence`.
- Strategies, isolation levels and lock orders selectable per request on the lab endpoint only.

### Non-functional requirements

- Transaction scope equals the thread's scope: `TransactionTemplate` binds the connection to the calling thread, and the lab deliberately sleeps (`gapMs`) while holding row locks.
- Bounded everything: Hikari pool 10, connection timeout 1000 ms, transaction timeout 5 s, Tomcat 200 threads (`application.properties`).
- Runs on the author's Mac with a Java 21 JDK only; no Maven wrapper is committed; the build uses Maven.

### Constraints

- The curriculum fixes Java 21 and Spring Boot 4.0.0 ([../../GENERATION_BRIEF.md](../../GENERATION_BRIEF.md) section 1); this ADR records the reasoning, it does not reopen the version choice.
- `JAVA_HOME` is not exported by the scripts; `scripts/lib.sh` (`require_java21`) checks the JDK.
- Nothing may be installed by this project: the dependencies are downloaded by Maven on the Mac (generate, do not install).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Java 21 + Spring Boot 4.0.0 + Spring MVC on platform threads (chosen) | Yes, UNVERIFIED for Boot 4 | One request, one thread, one connection: the transaction is easy to reason about and to dump (`jstack`, `pg_stat_activity` show the same picture). Matches the rest of the curriculum. Boot 4 starters are not checked yet. |
| B. Java 21 + Spring Boot 3.5.x + Spring MVC | Yes | Widely deployed and documented; Hibernate 6, Jackson 2, JUnit 5. Safer for correctness today, but diverges from the curriculum baseline and from Weeks 01 and 02, so every Boot 4 difference would be hidden instead of tested. |
| C. Spring WebFlux with R2DBC | Yes | Row locks and transactions exist in R2DBC, but connection use is no longer tied to a thread, `Thread.sleep` gaps become `delayElement`, JPA is unavailable and the JPA comparison (ADR-010) would be impossible. Wrong tool for a lock-hold-time lesson. |
| D. Virtual threads (`spring.threads.virtual.enabled=true`) | Yes | Week 02 compared them. With a pool of 10 connections the bottleneck stays the pool and the row lock, so virtual threads would only hide queueing in the thread layer. Left off (`spring.threads.virtual.enabled=false`). |
| E. A later LTS JDK | Possible | A newer LTS exists at generation time; not evaluated here because the curriculum, the scripts (`require_java21`) and the pinned plugin set are written for 21. ASSUMPTION: moving up is a build change, not a design change. |

Selection criteria, in order: (1) transaction and lock behaviour visible per thread, (2) the JPA and Mongo comparisons possible with the same web layer, (3) consistency with the curriculum, (4) honesty about what is unverified.

## Decision

Use Java 21 (`<java.version>21</java.version>`) and Spring Boot 4.0.0 (`spring-boot-starter-parent` 4.0.0, pinned in [pom.xml](../../pom.xml)) with Spring MVC (`spring-boot-starter-webmvc`), `spring-boot-starter-jdbc` (Hikari, `JdbcClient`, `JdbcTransactionManager`), `spring-boot-starter-data-jpa` (Hibernate 7, used only through a plain `EntityManager`), `spring-boot-starter-actuator` (health and metrics only), the PostgreSQL driver at runtime scope and `mongodb-driver-sync` (no Spring Data MongoDB). Request handling runs on platform threads (`spring.threads.virtual.enabled=false`, `server.tomcat.threads.max=200`). Java 21 language features used on purpose: records for DTOs and results, `switch` expressions over enums (`JdbcTransferEngine.attempt`), pattern matching for `instanceof` (`SqlStates.classify`), text blocks for SQL (`JdbcSql`).

## Rejected alternatives and reasons

- B (Boot 3.5): kept as the fallback if check C-01 fails on the Mac; the code is plain Spring (`TransactionTemplate`, `JdbcClient`, `@ConditionalOnProperty`) and is expected to compile on either, but that is an ASSUMPTION.
- C (WebFlux/R2DBC): breaks the thread-equals-transaction teaching model and the JPA variant.
- D (virtual threads): a Week 02 topic; mixing it in would confound the hot-account measurements.
- E: no benefit for the lesson.

## Consequences

### Positive

- A hot account is explained by arithmetic that a reader can check: at most pool size / transaction time transfers per second (Little's Law, [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md) section 3: L = lambda x W), and at most 1 / lock hold time per account row.
- One thread per request means a thread dump shows who holds a connection while waiting for a row lock (`scripts/thread-dump.sh`).
- The same controllers serve all three adapters; `@ConditionalOnProperty` selects the engine.

### Negative

- 200 Tomcat threads against 10 connections: 190 threads can wait for a connection; each waits at most 1 s and then the client gets 503 `db_busy`. This is intended, but a reader must not mistake thread count for capacity.
- `JdbcClient.param("name", <int>)` binds to the positional `param(Object, int sqlType)` overload; every int is boxed with `Integer.valueOf` (17 section 8 item 1, FIXED by reading only).
- Jackson 3 behaviour decides the strictness of `amountMinor` (accepted only as `Integer`/`Long`; 17 section 8 items 30 and 57).
- Both JPA and JDBC starters are on the class path in every mode, so exactly one `PlatformTransactionManager` is assumed and it must be the `JpaTransactionManager` (item 59).

## Risks and failure modes

- A Boot 4.0.0 starter or package name differs from the one used (C-01): the build fails at dependency resolution or compilation; remedy is to read the Boot 4 migration notes on the Mac and adjust [pom.xml](../../pom.xml) only.
- Hibernate 7 refuses the native `UPDATE ... RETURNING` through `getResultList()` (item 58); the JPA adapter then fails its contract tests while jdbc keeps working. Fallback documented in the code comment: `Session.doReturningWork`.
- Spring 7 exception translation of SQLSTATE 40001/40P01 differs from the assumption: `SqlStates.classify` reads the SQLSTATE from the cause chain first and Spring types only as a fallback (C-06).
- Hikari 7 default or property names changed: connection init SQL and timeouts would silently not apply (C-20).

## Operational burden

Low for the lab: one JAR (`target/pocketbank.jar`), started by `scripts/start.sh` with `-XX:+UseG1GC` and the heap given by `--heap`. No wrapper means the Mac needs Maven installed ([../02-SETUP.md](../02-SETUP.md)).

## Reversibility

MEDIUM. Switching Boot 4 to 3.5 changes the parent version, a few starter artifact names and possibly package imports; no design decision depends on Boot 4 features. Switching to WebFlux would rewrite the engines and is a different project.

## Evidence

- Pending checks: C-01 (starters resolve and start), C-04 (JSON shapes), C-05 (isolation reaches PostgreSQL), C-06 (SQLSTATE translation), C-12 (Hibernate SQL), C-14 (driver managed by the Boot BOM).
- Tests: every Spring test extends [AbstractPocketBankTest](../../src/test/java/com/senior/pocketbank/support/AbstractPocketBankTest.java) (`@SpringBootTest` with a random port); [SecureDefaultsTest](../../src/test/java/com/senior/pocketbank/SecureDefaultsTest.java) (9) starts extra contexts. 161 declared `@Test` methods, 203 PREDICTED executions without Mongo; none was run.
- Scenarios: S03-01 to S03-12 all depend on the application starting ([../09-SCENARIOS.md](../09-SCENARIOS.md)).

## Migration trigger

Reconsider if: C-01 fails and Boot 4.0.0 cannot be resolved (fall back to 3.5 and re-run C-04, C-05, C-06, C-12); the lab moves to a later LTS JDK for the whole curriculum; a lesson needs non-blocking I/O (then a separate week or variant, not a change here).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-03 data access, D-05 isolation), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../17-VERIFICATION.md](../17-VERIFICATION.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md), [item 57](../17-VERIFICATION.md), [item 58](../17-VERIFICATION.md), [item 59](../17-VERIFICATION.md)
