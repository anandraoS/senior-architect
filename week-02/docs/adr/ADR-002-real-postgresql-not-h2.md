# ADR-002: A real PostgreSQL 16 for the application and the tests, not H2 or another embedded database

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The PostgreSQL 16 ARM64 image, the init script and every test have never been run (checks C-02, C-03, C-15 pending).
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-atomic-conditional-update.md), [ADR-012](ADR-012-compose-postgresql-with-tests-against-it.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md), [ADR-007](ADR-007-jdbcclient-and-explicit-sql.md).

## Context

### Business context

The entire value of the sale is a correct count of three phones under concurrent buyers. The guarantees that protect that count live inside the database: row locks, MVCC snapshots under READ COMMITTED, unique and partial unique indexes, CHECK constraints, and the way a conditional `UPDATE` re-evaluates its predicate after waiting for a lock. An embedded database that approximates those guarantees would let a wrong design look right.

### Functional requirements

- `UPDATE ... WHERE available >= :qty` must serialise concurrent buyers on the inventory row and report the affected row count.
- A partial unique index (`reservations_one_active_per_shopper ... WHERE status IN ('RESERVED','CONFIRMED')`) and a partial index for expiry (`reservations_expiry ... WHERE status = 'RESERVED'`).
- `UPDATE ... RETURNING` for the guarded expiry.
- `pg_sleep` (lab hold), `statement_timeout` and cancellation with SQLSTATE 57014, `pg_stat_activity`, `pg_stat_statements` (scenarios S02-08, S02-10).

### Non-functional requirements

- Behaviour observed in the lab must transfer to production PostgreSQL; the lab must not teach H2 quirks.
- Local footprint modest: container limited to 512 MiB (`compose.yaml`), `max_connections=100`.
- Reproducible state: three schemas (`phonerush`, `baseline`, `phonerush_test`) in one database.

### Constraints

- Docker with the Compose plugin is available from Week 02 onward ([LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)).
- No software is installed by this project; the image is pulled by Compose on the Mac (generate, do not install).
- `postgres:16` must have an ARM64 variant for Apple Silicon (check C-02, UNVERIFIED).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Real PostgreSQL 16 in Compose, tests against the same engine (chosen) | Yes | Same lock manager, isolation, error codes and SQL dialect as the target; failures are real; costs a running container. |
| B. H2 in PostgreSQL compatibility mode | Yes for CRUD | To my knowledge H2 lacks partial indexes and `pg_sleep`, handles `RETURNING` differently, and does not reproduce PostgreSQL lock waiting or SQLSTATEs; verify against H2 documentation before relying on this. Fast and dependency-free, which is its real strength. |
| C. HSQLDB or Derby | Yes for CRUD | Same objection as H2, further from PostgreSQL. |
| D. SQLite file | Yes for CRUD | Single-writer locking model; cannot show row-level contention. |
| E. Testcontainers-started PostgreSQL | Yes | Real engine and automatic lifecycle; needs Docker access from the test JVM and a library; decided separately in ADR-012. |
| F. A shared remote PostgreSQL | Yes | Realistic but needs credentials management and network; unsuitable for a loopback-only, per-run-secret lab (ADR-014). |

Selection criteria, in order: (1) does it reproduce row-lock waiting and READ COMMITTED re-evaluation, (2) does it support the SQL features the design uses, (3) does it produce the same error codes the exception handler maps, (4) setup cost on a laptop.

## Decision

Use PostgreSQL 16 (`image: postgres:16`) started by Docker Compose project `phonerush-w02`, bound to `127.0.0.1:20202`. The application, the flawed baseline instance and the automated tests all talk to it, separated by schema (`currentSchema=phonerush`, `baseline`, `phonerush_test`). No embedded database is on the classpath ([pom.xml](../../pom.xml) has no H2 dependency). Tests fail loudly when the database is unreachable instead of skipping ([DbTestSupport](../../src/test/java/com/senior/phonerush/support/DbTestSupport.java) throws `AssertionError`).

## Rejected alternatives and reasons

- H2 and other embedded engines (B, C, D): a green test run on an engine that cannot reproduce the contested row lock would be false assurance. They remain appropriate for pure mapping tests, which this project does not have.
- Testcontainers (E): not rejected on quality; deferred in ADR-012 because the scenarios need the same long-lived database anyway.
- Shared remote database (F): conflicts with loopback-only and per-run secrets.

## Consequences

### Positive

- [SchemaConstraintsTest](../../src/test/java/com/senior/phonerush/SchemaConstraintsTest.java) (11 tests) exercises real CHECK, UNIQUE, partial-index and foreign-key behaviour; [AtomicCheckoutTest](../../src/test/java/com/senior/phonerush/AtomicCheckoutTest.java) and [UnsafeCheckoutTest](../../src/test/java/com/senior/phonerush/UnsafeCheckoutTest.java) exercise real concurrent transactions.
- The same engine hosts the scenarios, so `pg_stat_activity` evidence (S02-08, S02-10) is genuine.

### Negative

- Tests need Docker; `bash scripts/test.sh` must start the container first (about tens of seconds PREDICTED on first start).
- All test classes share schema `phonerush_test`, so they must run sequentially (ADR-012).
- The lab database is not a production configuration: one node, no replication, no backups, `restart: "no"`, 512 MiB memory limit.
- A shared engine across instances means a runaway scenario can slow the tests; scenarios and tests are run one at a time.

## Risks and failure modes

- Port 20202 busy: `db-up.sh` stops with a clear message instead of reusing a foreign database.
- Failed first initialisation leaves a non-empty volume that skips init scripts on the next start (17 section 8 item 32); remedy `bash scripts/reset.sh --yes`.
- Image architecture or tag drift (C-02): `postgres:16` floats within 16.x; pinning by digest is recommended on the Mac after verification (comment in `compose.yaml`).
- PostgreSQL behaviour assumed here (re-evaluation of the `WHERE` after a lock wait under READ COMMITTED) is standard documented behaviour but is UNVERIFIED in this environment.

## Operational burden

Moderate for a lab: one container, one volume `phonerush-w02-pgdata`, one init script. Clean-up is explicit (`reset.sh --yes`, which refuses to touch any other Docker object).

## Reversibility

HIGH for the tests (swap the URL), LOW for the design: partial indexes, `RETURNING` and the conditional `UPDATE` semantics are PostgreSQL-specific enough that another engine needs a review of ADR-003, ADR-004 and ADR-006.

## Evidence

- Pending checks: C-02 (ARM64 image starts), C-03 (init script creates roles and schemas), C-15 (`spring.sql.init` runs `schema.sql` under `currentSchema`), C-09, C-10.
- Tests: SchemaConstraintsTest (11), AtomicCheckoutTest (14), UnsafeCheckoutTest (6). PREDICTED to pass on PostgreSQL 16, not run.
- Scenarios S02-01, S02-03, S02-08 depend on real engine behaviour.

## Migration trigger

Reconsider if: the team needs a different engine in production (then rerun S02-01..S02-04 and the tests against it before accepting); the container footprint blocks learners (consider a native install, still real PostgreSQL); or tests become slow enough to need a template database (still PostgreSQL, see ADR-012).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01, D-04, D-05), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../02-SETUP.md](../02-SETUP.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../10-TESTING.md](../10-TESTING.md)
- Known limitations: [17 section 8 item 32](../17-VERIFICATION.md), [17 section 8 item 30](../17-VERIFICATION.md)
