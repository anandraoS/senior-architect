# ADR-002: A real PostgreSQL 16 for the application and the tests, not H2 or another embedded database

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. The `postgres:16` ARM64 image, the init script, `deadlock_timeout=500ms`, the isolation behaviour and every test have never been run (checks C-02, C-03, C-05, C-06, C-07, C-10, C-11, C-20 pending).
- Date: 2026-12-07 (generation date).
- Related: [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-007](ADR-007-isolation-level-and-retry.md), [ADR-008](ADR-008-deadlock-avoidance-and-bounded-retry.md), [ADR-013](ADR-013-compose-postgresql-with-tests-against-it.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md).

## Context

### Business context

The entire value of a transfer is that two balances change together or not at all, and that concurrent transfers neither lose money nor create it. Every guarantee that protects this lives inside the database engine: row locks taken by `UPDATE` and `SELECT ... FOR UPDATE`, MVCC snapshots, the re-evaluation of an `UPDATE`'s `WHERE` after a lock wait, CHECK, UNIQUE and FOREIGN KEY constraints, triggers, deadlock detection and the SQLSTATE codes that tell the application what happened. An engine that approximates these would let a wrong design look right.

### Functional requirements

- `UPDATE accounts ... WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor` must serialise concurrent debits on the row and, under READ COMMITTED, re-check the guard after waiting for the lock ([JdbcSql.DEBIT_GUARDED](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcSql.java)).
- `SELECT ... ORDER BY id COLLATE "C" FOR UPDATE` (pessimistic strategy), row version predicates (optimistic strategy).
- Isolation levels READ COMMITTED, REPEATABLE READ and SERIALIZABLE with their real abort behaviour (SQLSTATE 40001), deadlock victim selection (40P01 after `deadlock_timeout`), lock timeout (55P03), statement timeout (57014).
- A `BEFORE UPDATE OR DELETE` row trigger raising SQLSTATE P0001, partial constraint behaviour (23505, 23514, 23503), `generate_series` and `EXPLAIN (ANALYZE, BUFFERS)` for the query-plan lab (`db/lab/plan-lab.sql`), `pg_stat_activity` and `pg_locks` for evidence (scenarios S03-06, S03-09, S03-10).

### Non-functional requirements

- Behaviour seen in the lab must transfer to production PostgreSQL; the lab must not teach quirks of an embedded engine.
- Modest footprint: the container is limited to 512 MiB (`mem_limit: 512m`, `shm_size: 128m` in [compose.yaml](../../compose.yaml)), `max_connections=100`.
- Reproducible: schemas `pocketbank` (application) and `pocketbank_test` (tests) in database `pocketbank`.

### Constraints

- Docker with the Compose plugin ([LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)); the image is pulled on the Mac, nothing is installed by the project.
- `postgres:16` must have an ARM64 variant (check C-02, UNVERIFIED).
- `CREATE OR REPLACE TRIGGER` in [schema.sql](../../src/main/resources/db/schema.sql) requires PostgreSQL 14 or later (ADR-016); 16 satisfies it.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Real PostgreSQL 16 in Compose, tests on the same engine (chosen) | Yes | Same lock manager, MVCC, isolation semantics, error codes and SQL dialect as the target. Failures are real. Costs a running container. |
| B. H2 in PostgreSQL compatibility mode | Yes for CRUD | To my knowledge H2 does not implement PostgreSQL's snapshot isolation and serializable (SSI) abort behaviour, does not reproduce the `UPDATE` re-evaluation after a lock wait, uses different SQLSTATE values and has no `pg_locks`, no `EXPLAIN (ANALYZE, BUFFERS)` and no `COLLATE "C"` semantics; verify against the H2 documentation before relying on this. Fast and dependency-free, which is its real strength. A green run would prove nothing about contention. |
| C. HSQLDB or Derby | Yes for CRUD | Same objection as B, further from PostgreSQL. |
| D. Embedded PostgreSQL binaries started by a test library | Yes | Real engine, no Docker; platform-specific binaries, a library to trust, and the scenarios would still need the Compose database. |
| E. Testcontainers-started PostgreSQL | Yes | Real engine with automatic lifecycle; needs Docker access from the test JVM and a library; compared in [ADR-013](ADR-013-compose-postgresql-with-tests-against-it.md). |
| F. A shared remote PostgreSQL | Yes | Realistic but needs credentials and network; conflicts with loopback-only and per-run secrets ([ADR-015](ADR-015-per-run-random-credentials.md)). |

Selection criteria, in order: (1) does it reproduce row-lock waiting, `UPDATE` re-evaluation, 40001, 40P01 and 55P03, (2) does it support the SQL features used (RETURNING, triggers, `COLLATE "C"`, `generate_series`, `to_regclass`), (3) does it produce the SQLSTATE codes that `SqlStates` classifies, (4) setup cost on a laptop.

## Decision

Use PostgreSQL 16 (`image: postgres:16`) started by Docker Compose project `pocketbank-w03` as container `pocketbank-w03-db`, bound to `127.0.0.1:20302`, with server settings `deadlock_timeout=500ms`, `max_connections=100` and `log_lock_waits=on` passed on the command line. The application (`pocketbank_app`, a non-superuser owner of both schemas), the scenarios and the automated tests talk to it, separated by schema (`currentSchema=pocketbank` or `pocketbank_test`). No embedded database is on the class path ([pom.xml](../../pom.xml) has no H2 dependency). Tests fail loudly when the database is unreachable instead of skipping ([DbTestSupport](../../src/test/java/com/senior/pocketbank/support/DbTestSupport.java) throws `AssertionError`). The MongoDB variant is a second engine for comparison only and is UNVERIFIED ([ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md)).

## Rejected alternatives and reasons

- B, C: a green test run on an engine that cannot reproduce a contested row lock or a serialization abort would be false assurance. They remain appropriate for pure mapping tests, which this project does not have.
- D and E: not rejected on quality. D adds binaries to trust; E is weighed in ADR-013 and deferred because the scenarios need the same long-lived Compose database anyway.
- F: conflicts with loopback-only binding and per-run credentials.

## Consequences

### Positive

- [SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) (16 tests) exercises real CHECK, UNIQUE, FOREIGN KEY and trigger behaviour; [UnsafeAndIsolationTest](../../src/test/java/com/senior/pocketbank/UnsafeAndIsolationTest.java) (13) shows a real lost update at READ COMMITTED and real 40001 aborts at REPEATABLE READ and SERIALIZABLE; [DeadlockAndRetryTest](../../src/test/java/com/senior/pocketbank/DeadlockAndRetryTest.java) (10) needs a real deadlock detector.
- `pg_stat_activity` and `pg_locks` evidence in S03-06 and S03-10 is genuine; `log_lock_waits=on` writes a log line for each wait longer than `deadlock_timeout`.

### Negative

- Tests need Docker; `bash scripts/test.sh` starts the container first (tens of seconds on first start, PREDICTED).
- All test classes share schema `pocketbank_test`, so they run sequentially (Surefire `forkCount=1`, ADR-013).
- `deadlock_timeout=500ms` is a lab setting (the PostgreSQL default is 1 s); production usually keeps the default or higher, so deadlock scenarios finish faster here than they would there.
- The container is not a production configuration: one node, no replication or backups, `restart: "no"`, 512 MiB.
- The init script runs only on the first start with an empty volume; a failed first start leaves a half-initialised volume (remedy `bash scripts/reset.sh --yes`).

## Risks and failure modes

- Port 20302 busy: `scripts/db-up.sh` refuses to continue instead of reusing a foreign database.
- `postgres:16` floats within 16.x; pin by digest after verifying on the Mac (comment in [compose.yaml](../../compose.yaml), check C-02).
- PostgreSQL behaviour assumed here (re-evaluation of the `WHERE` after a lock wait under READ COMMITTED, 40001 on a concurrent update at REPEATABLE READ, SSI aborts under SERIALIZABLE) is standard documented behaviour but is UNVERIFIED in this environment; the tests encode these expectations and will show if one is wrong.
- The application role is a member of `pg_monitor` so `scripts/db.sh` can read other sessions' SQL; it can therefore see every session's statement text (accepted for a lab, ADR-015).

## Operational burden

Moderate for a lab: one container, one volume `pocketbank-w03-pgdata`, one init script (`db/init/10-roles-and-schemas.sh`). Clean-up is explicit (`reset.sh --yes`, which touches only project `pocketbank-w03`).

## Reversibility

HIGH for the tests (swap the JDBC URL, still PostgreSQL). LOW for the design: `RETURNING`, conditional `UPDATE` re-evaluation, `FOR UPDATE` ordering, the 40001/40P01/55P03 mapping and the trigger are PostgreSQL-specific enough that another engine needs a review of ADR-004, ADR-005, ADR-007, ADR-008 and ADR-009.

## Evidence

- Pending checks: C-02 (ARM64 image), C-03 (init script), C-05 (isolation reaches the server), C-06 (SQLSTATE translation), C-07 (`deadlock_timeout` honoured), C-10 (plan output), C-11 (trigger rejects UPDATE/DELETE), C-20 (`lock_timeout` and `statement_timeout`).
- Tests: SchemaConstraintsTest (16), UnsafeAndIsolationTest (13), DeadlockAndRetryTest (10), RetryExhaustionTest (3), TransferContractTest (43 per adapter). PREDICTED to pass on PostgreSQL 16, not run.
- Scenarios: S03-03, S03-06, S03-08, S03-09, S03-10 depend on real engine behaviour ([../09-SCENARIOS.md](../09-SCENARIOS.md)).

## Migration trigger

Reconsider if: production uses a different engine (rerun S03-02 to S03-08 and the full suite against it before accepting); the container footprint blocks learners (a native PostgreSQL install is still real PostgreSQL); the suite becomes slow enough to need a template database or per-class databases (still PostgreSQL, see ADR-013).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01, D-02, D-05), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../10-TESTING.md](../10-TESTING.md), [../04-CONCEPTS.md](../04-CONCEPTS.md)
- Known limitations: [17 section 8 item 22](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md), [item 54](../17-VERIFICATION.md) (no PostgreSQL log line is collected by the scenarios)
