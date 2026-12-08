# ADR-012: One Compose-managed PostgreSQL for the app, the scenarios and the tests, instead of Testcontainers

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The 118 tests (counted by `@Test` annotations in 14 classes) were never compiled or run ([17 section 8 item 30](../17-VERIFICATION.md)).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-014](ADR-014-per-run-random-database-passwords.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md), [ADR-008](ADR-008-hikaricp-sizing-and-bounded-timeouts.md).

## Context

### Business context

The tests are the learner's safety net for the concurrency claims in ADR-003, ADR-004 and ADR-006. They must run against the same engine that the scenarios use, from one command, on a laptop, without the learner assembling infrastructure by hand.

### Functional requirements

- `bash scripts/test.sh` starts (or reuses) the Compose database, then runs Maven.
- Tests use schema `phonerush_test`; the application uses `phonerush`; the flawed instance uses `baseline`; all in database `phonerush` on `127.0.0.1:20202`.
- An unreachable database or a missing password makes tests FAIL with a clear message, never skip (`DbTestSupport.requireDatabase` throws `AssertionError`).
- Each test starts from a known state: `MutableClock` reset to `TestClockConfig.START`, `FixtureService.reset(3)`.

### Non-functional requirements

- Determinism: barriers (`CountDownLatch`, `CyclicBarrier`) and a mutable clock instead of sleeps.
- No secret on a command line: the password reaches the test JVM through the environment variable `PHONERUSH_DB_PASSWORD`.
- Isolation from stray configuration: `test.sh` unsets every `PHONERUSH_*`, `SERVER_*` and `SPRING_*` variable before exporting the two it needs, because Spring relaxed binding reads the process environment.
- Limited connections: the database never sees more than two test pools at once.

### Constraints

- All test classes share the same tables in `phonerush_test`, so they MUST run sequentially (the Surefire default; JUnit and Surefire parallel execution must stay off). `AbstractPhoneRushTest` states this rule.
- The shared default context (admin token set to an obviously fake value, expiry worker off, lab off, checkout wait 5000 ms) is cached and reused by subclasses that declare no `@SpringBootTest`, so they share ONE pool of 10; classes needing other properties declare their own annotation and `@DirtiesContext(AFTER_CLASS)`.
- Spring Boot 4 test infrastructure: no `TestRestTemplate` or `MockMvc` assumed; `HttpSupport` uses `java.net.http` (UNVERIFIED availability, check C-14).
- No software is installed by this project (generate, do not install).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Tests against the Compose database that the scenarios also use, one schema per purpose (chosen) | Yes | One engine, one lifecycle, one set of passwords; scenarios and tests exercise identical behaviour; cheap to start repeatedly; simple to explain. |
| B. Testcontainers (a PostgreSQL container per test run or per class) | Yes | Ephemeral and self-contained, random port and credentials, easy per-class isolation; needs a library, Docker access from the test JVM, and per-run container start; the database for scenarios would still need Compose, so there would be two mechanisms. Boot 4 support for the integration classes is UNVERIFIED. |
| C. Spring Boot Docker Compose support (`spring-boot-docker-compose`) | Yes | Boot starts Compose automatically; convenient; hides the start sequence this lab wants to show and conflicts with the script-generated passwords. |
| D. A CI service container | Yes elsewhere | Right for a pipeline; not available locally. |
| E. Embedded database | No | See ADR-002. |
| F. Per-test schema or template database created at run time | Yes | Allows parallel tests and total isolation; needs DDL privileges and extra code (and schema cloning), beyond Week 02. |

Selection criteria: same engine as the scenarios, reproducibility, secrets handling (ADR-014), start-up cost, number of mechanisms to learn.

## Decision

Option A. `scripts/test.sh` runs `db-up.sh`, reads the generated application password from `.run/db-app-password`, removes ambient `PHONERUSH_*`, `SERVER_*`, `SPRING_*` variables, exports `PHONERUSH_TEST_JDBC_URL` (fixed to schema `phonerush_test`) and `PHONERUSH_DB_PASSWORD`, then runs Maven through `_mvn.sh` and keeps the output under `.run/results/`. `AbstractPhoneRushTest` supplies datasource properties through `@DynamicPropertySource` after `DbTestSupport.requireDatabase()` opened one connection with a 5 second limit. Tests run sequentially.

## Rejected alternatives and reasons

- B: a valid and often better choice for a project that has only tests; here it would add a second database mechanism. Recorded as the preferred route if the tests move to CI.
- C: convenient but opaque and incompatible with the per-run password design.
- D: not local. E: ADR-002. F: valuable later when test count grows.

## Consequences

### Positive

- Loud failure on a missing database (no silent skip), so a green run means the real database was exercised.
- The schema-sharing rule is explicit and enforced by convention and documentation; each test resets state so ordering inside a class does not matter.
- Cached shared context keeps start-up cost and connection count low.

### Negative

- Shared schema means no parallelism; the suite runtime is the sum of its parts (ESTIMATE: minutes, unmeasured).
- A scenario running against the same server at the same time can slow or disturb tests; run them one at a time (the app and tests use different schemas, but share the server's CPU, memory and connection budget).
- State leaks are possible if a test fails mid-way before its reset; the next test's `@BeforeEach` repairs the fixture.
- The database must have been initialised by the init script (schemas and role): a failed first start leaves a half-initialised volume (17 section 8 item 32).

## Risks and failure modes

- Tests were never compiled or run, so any statement above about passing is a prediction ([17 section 8 item 30](../17-VERIFICATION.md)). Pending tests listed there: non-lab statement-timeout mapping (57014), deadlock mapping, expiry worker scheduling, JSON body size, concurrent admin reset, shared-context connection count.
- Enabling parallel execution would corrupt shared state and produce flaky failures.
- Several `@DirtiesContext` classes plus the shared context could exceed two pools if misordered; the arithmetic assumes `max_connections=100` and pools of at most 10.
- Port 20202 conflicts: `db-up.sh` refuses to reuse a foreign process.
- The first Maven run needs internet access to download dependencies.

## Operational burden

Low. `bash scripts/test.sh`, then `bash scripts/stop.sh --with-db` or `reset.sh --yes` to clean up. The container, volume and `.run/` secrets persist between runs by design.

## Reversibility

HIGH. `DbTestSupport` is the only place that knows where the database is; swapping in Testcontainers means replacing `springProperties()` and removing `db-up.sh` from `test.sh`.

## Evidence

- Pending: the full test run (count by `@Test`: SchemaConstraintsTest 11, AtomicCheckoutTest 14, UnsafeCheckoutTest 6, ExpiryTest 10, PhoneRushApiTest 23, AdminApiTest 8, AdminDisabledApiTest 3, PoolExhaustionTest 3, ReadLaneSheddingTest 3, DeadlineCancellationTest 5, SecureDefaultsTest 9, LabEndpointsTest 5, AdmissionGateTest 10, RequestContextTest 8, total 118).
- Pending checks: C-14 (`local.server.port` and test discovery count), C-09 (`docker compose exec` psql), C-03 (init creates roles and schemas), C-02.
- Files: [DbTestSupport](../../src/test/java/com/senior/phonerush/support/DbTestSupport.java), [AbstractPhoneRushTest](../../src/test/java/com/senior/phonerush/support/AbstractPhoneRushTest.java), [test.sh](../../scripts/test.sh).

## Migration trigger

Move to Testcontainers (or a CI service container) when: the suite runs in CI without Compose; parallel test classes are wanted (then isolate per class); learners cannot keep a long-lived database; or the number of pools per run exceeds the connection budget.

## Links

- [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-22 local orchestration)
- [../02-SETUP.md](../02-SETUP.md), [../10-TESTING.md](../10-TESTING.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../06b-SOURCE-LISTING-TEST.md](../06b-SOURCE-LISTING-TEST.md)
- Known limitations: 17 section 8 items 30 and 32 ([17-VERIFICATION.md](../17-VERIFICATION.md))
