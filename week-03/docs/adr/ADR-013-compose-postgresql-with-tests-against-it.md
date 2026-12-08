# ADR-013: A Compose-managed PostgreSQL shared by scenarios and tests, instead of Testcontainers

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. Test discovery, `local.server.port`, the total execution count and the `pocketbank_test` schema have never been exercised (checks C-09, C-15). 161 declared `@Test` methods in 14 classes; 203 executions PREDICTED without Mongo, 247 with.
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md), [ADR-015](ADR-015-per-run-random-credentials.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md).

## Context

### Business context

The tests and the scenarios must prove behaviour of a real PostgreSQL (ADR-002): locks, aborts, deadlocks, triggers. The scenarios also need a long-lived database that a human can inspect with `psql`, `pg_stat_activity` and `pg_locks` while a load runs. The question is whether the automated tests should start their own database (Testcontainers) or reuse that one.

### Functional requirements

- `bash scripts/test.sh` starts the Compose database (`scripts/db-up.sh`), exports `POCKETBANK_TEST_JDBC_URL` (`jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test`) and `PB_DB_PASSWORD` (the generated application password, environment only) and runs `scripts/_mvn.sh test`; `--mongo` also starts the Mongo container and exports `POCKETBANK_TEST_MONGO_PASSWORD`, `PB_MONGO_ROOT_PASSWORD`, `POCKETBANK_TEST_MONGO_URI` and `POCKETBANK_TEST_MONGO_DATABASE=pocketbank_test`.
- Tests use the schema `pocketbank_test`; the application and scenarios use `pocketbank` (same database, same container, two schemas).
- Every test starts from a known state: `POST /admin/fixture/reset` (`ACC-A` and `ACC-B` with 1000000 each) and `POST /admin/stats/reset`.
- An unreachable PostgreSQL or a missing password makes the tests FAIL loudly, never skip (`DbTestSupport` throws `AssertionError`). The Mongo class is the only opt-in: SKIPPED, never counted as passed, without `POCKETBANK_TEST_MONGO_PASSWORD`.

### Non-functional requirements

- No secret in a committed file or on a command line (ADR-015): the test token is generated per JVM (`AbstractPocketBankTest.TOKEN`), the password arrives by environment.
- Deterministic concurrency: barriers (`CountDownLatch`, `CyclicBarrier`, `Concurrent.valuesTogether`) instead of sleeps for ordering; the overlap of the lost-update test uses a 500 ms `gapMs` and a barrier-released start.
- Tests must not change what they test because of a stray variable: `test.sh` unsets every exported `POCKETBANK_*`, `SERVER_*`, `SPRING_*`, `MANAGEMENT_*` and `PB_*` variable before exporting its own.

### Constraints

- Maven Surefire runs one forked JVM and test classes one after another (`forkCount=1`, `reuseForks=true` in [pom.xml](../../pom.xml)): all classes share the tables of `pocketbank_test`.
- Docker Desktop and the Compose plugin are required anyway for the scenarios (ADR-002); nothing is installed by this project.
- A Mongo replica set is needed only for the opt-in Mongo class (ADR-011).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. The same Compose PostgreSQL, a separate schema, `test.sh` orchestration (chosen) | Yes | One database lifecycle; the scenarios and tests exercise the same server settings (`deadlock_timeout=500ms`, `log_lock_waits=on`); starts once, tests are fast to rerun. Tests share state, so they must be sequential. |
| B. Testcontainers PostgreSQL per class or per JVM | Yes | Ephemeral and isolated (random port, own database, parallelism possible); needs Docker socket access from the test JVM, a library whose Boot 4 integration (`@ServiceConnection`) is UNVERIFIED, image pull and start per run, and the server settings of the Compose database would have to be duplicated in Java. |
| C. Embedded PostgreSQL binaries | Yes | No Docker; platform binaries and a third-party library to trust (ADR-002 option D). |
| D. H2 or another embedded database | No | Cannot reproduce the behaviour under test (ADR-002). |
| E. A separate Compose database only for tests | Yes | Cleaner isolation than a schema; a second container and port for little gain at this size. |
| F. A shared remote database | No | Credentials, network, loopback-only rule (ADR-015). |

Selection criteria, in order: (1) real PostgreSQL with the same settings as the scenarios, (2) loud failure when it is missing, (3) no secrets on command lines, (4) cost of running the whole suite, (5) isolation between runs.

## Decision

Option A. The abstract base class `AbstractPocketBankTest` is a `@SpringBootTest(webEnvironment = RANDOM_PORT)` with lab mode on and `pocketbank.persistence=jdbc`; classes that need other properties declare their own annotation and `@DirtiesContext(AFTER_CLASS)` so the database never sees more than two pools at once (`RetryExhaustionTest`, `SecureDefaultsTest`, `AdminDisabledApiTest`, `JpaTransferContractTest`, `MongoTransferContractTest`; `JdbcTransferContractTest` reuses the cached default context). `DbTestSupport.springProperties()` supplies the datasource URL, `pocketbank_app` and the password from the environment through `@DynamicPropertySource`. The fixture reset engine refuses to run unless the current schema is `pocketbank` or `pocketbank_test` ([JdbcFixtureEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcFixtureEngine.java)), so a mis-pointed URL cannot truncate another schema. The test class layout: `JdbcTransferContractTest` and `JpaTransferContractTest` declare no tests and each run the 43 inherited tests of the abstract `TransferContractTest`; `MongoTransferContractTest` runs those 43 plus 1 and is skipped without the Mongo password. Counts by reading: 117 tests in the non-contract classes plus 43 abstract + 1 Mongo = 161 declared; executions 117 + 43 + 43 = 203 without Mongo, 247 with (PREDICTED). Testcontainers is not rejected on quality; it is deferred (see Migration trigger).

## Rejected alternatives and reasons

- B: would duplicate server settings, add a library with unverified Boot 4 integration, and give a different database from the one the scenarios inspect; its isolation benefit is real and is the main reason to revisit.
- C and D: ADR-002.
- E: more containers for little benefit.
- F: security rule.

## Consequences

### Positive

- One `docker compose` database serves tests, scenarios and manual `psql`; a failing test can be inspected in `pg_stat_activity` immediately.
- The same server settings (`deadlock_timeout=500ms`, `lock_timeout=3 s`, `statement_timeout=5 s` through the connection init SQL) apply to tests and scenarios; the deadlock tests rely on `deadlock_timeout` and still pass, only slower, with the PostgreSQL default of 1 s ([DeadlockAndRetryTest](../../src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java) Javadoc).
- The suite fails loudly instead of reporting a green run on nothing.

### Negative

- Shared tables mean no parallel test execution: all 203 executions run strictly one after another, so wall time is the sum (not estimated here).
- Tests depend on a running container and on `deadlock_timeout` (a different server setting changes the timing, not the outcome).
- The tests run the production pool size of 10 with a 1 s connection timeout unless a class overrides it; 40 to 60 concurrent requests may therefore get 503 `db_busy` and the contract accepts it where documented (17 section 8 item 49). The comment in `application.properties` says the test contexts override the Hikari connection timeout, but no test file sets it: the shipped behaviour is the 1 s value (a doubt reported with this record).
- Leftover rows from an aborted test run are cleared only by the next `resetSharedState` (the fixture reset truncates ledger and transfers and upserts accounts); `lab_joint` rows created by the schema test are cleaned by the test itself.
- A stale `.run/` password with a surviving volume makes `db-up.sh` fail its login check; remedy `bash scripts/reset.sh --yes` (ADR-015).
- Docker Desktop memory for two database containers when `--mongo` is used (check C-18).

## Risks and failure modes

- Test pollution from a scenario that left the `pocketbank_test` schema in a broken state: the fixture reset restores it; a destroyed schema needs `reset.sh --yes`.
- Two Maven runs at once against the same schema corrupt each other: not prevented, documented ([../10-TESTING.md](../10-TESTING.md)).
- `local.server.port` and the surefire discovery count differ from the expected 161 declared methods on Boot 4 / JUnit 6 (C-15); a plain `grep '@Test'` over-counts (comments, `@TestConfiguration`), so the count in the docs comes from reading.
- The Mongo class reports SKIPPED when the variable is absent; reading a green build as "Mongo passed" is the failure mode this record exists to prevent.

## Operational burden

Low: `bash scripts/test.sh` (and `--mongo`). The first run needs internet access for Maven to download dependencies. Output is saved under `.run/results/`.

## Reversibility

HIGH. Testcontainers can replace the Compose database in `DbTestSupport` and the dynamic properties without changing any test body, because tests reach the database only through `DbTestSupport` and HTTP.

## Evidence

- Tests: `DbTestSupport` behaviour (`AssertionError` on unreachable database), [SecureDefaultsTest](../../src/test/java/com/senior/pocketbank/SecureDefaultsTest.java), the whole suite (161 declared methods in 14 classes: SchemaConstraintsTest 16, TransferContractTest 43, MongoTransferContractTest 1, UnsafeAndIsolationTest 13, DeadlockAndRetryTest 10, RetryExhaustionTest 3, ReconciliationTest 8, AdminApiTest 12, AdminDisabledApiTest 4, SecureDefaultsTest 9, LabEndpointsTest 9, ApiErrorShapeTest 9, RetryPolicyTest 10, SqlStatesTest 14). PREDICTED, not run.
- Scenarios: none depend on the tests; S03-01 to S03-12 use the same container with the `pocketbank` schema.
- Pending checks: C-09 (`docker compose exec` psql with the password from the container environment), C-15 (`local.server.port` and discovery count), C-18.

## Migration trigger

Adopt Testcontainers if: tests must run in CI without a pre-started Compose project; parallel test classes become necessary for suite time; a second developer's concurrent runs collide on the shared schema; or the Boot 4 `@ServiceConnection` support is verified and the server settings can be passed as container command arguments.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-22 local orchestration), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../10-TESTING.md](../10-TESTING.md), [../08-RUNBOOK.md](../08-RUNBOOK.md)
- Known limitations: [17 section 8 item 23](../17-VERIFICATION.md), [item 49](../17-VERIFICATION.md), [item 56](../17-VERIFICATION.md)
