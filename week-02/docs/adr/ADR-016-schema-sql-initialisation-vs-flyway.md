# ADR-016: Idempotent schema.sql initialisation at start-up instead of Flyway migrations

## Status

- Decision status: ACCEPTED for Week 02 (explicitly temporary: a lab decision, not a production one).
- Evidence status: GENERATED / NOT EXECUTED. That `spring.sql.init` runs `schema.sql` under `currentSchema` on Boot 4 is UNVERIFIED (check C-15).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-007](ADR-007-jdbcclient-and-explicit-sql.md), [ADR-012](ADR-012-compose-postgresql-with-tests-against-it.md), [ADR-014](ADR-014-per-run-random-database-passwords.md).

## Context

### Business context

The lab needs a known schema in three places (the normal application, the flawed baseline instance, the tests) with no manual steps, and a learner who can read the whole data model in one file. Nothing in production depends on it, and there is no data to preserve between versions of the lab.

### Functional requirements

- Tables `products`, `inventory`, `carts`, `reservations`, `stock_events`; indexes `reservations_one_active_per_shopper` (partial unique) and `reservations_expiry` (partial); constraints as in brief section 3.
- The same file creates the objects in whichever schema the JDBC URL selects (`currentSchema=phonerush`, `baseline` or `phonerush_test`).
- Safe to run at every start: every statement is `CREATE ... IF NOT EXISTS`.
- Fixture rows (`PHONE-001`, stock 3) are inserted only when absent by `FixtureService.ensureFixture` on `ApplicationReadyEvent`, so a restart never resets stock; resets are explicit (admin endpoint).

### Non-functional requirements

- Zero extra tooling to learn in week two; the schema is one reviewable file.
- Role and schema creation stays outside the application (done once by `db/init/10-roles-and-schemas.sh`, ADR-014), so the application role needs no superuser.
- Failure at start-up is loud: a failing statement stops the application (Spring's SQL initialisation does not continue on error by default).

### Constraints

- `spring.sql.init.mode=always`, `spring.sql.init.schema-locations=classpath:db/schema.sql` in `application.properties`.
- The application role owns the three schemas, so it can run DDL; that privilege is a lab convenience (ADR-014 trade-offs).
- No Flyway, no Liquibase, no JPA schema generation (brief section 1).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. One idempotent `schema.sql` run by Spring at every start (chosen) | Yes | Smallest mechanism; fits three schemas selected by URL; readable. Cannot evolve an existing table. |
| B. Flyway versioned migrations (`V1__baseline.sql`, ...) | Yes | The production norm: ordered, checksummed, history table, repeatable, supports expand and contract changes and a separate migration role. More concepts and a history table in every schema; Boot 4 starter and module naming UNVERIFIED. |
| C. Liquibase changelogs | Yes | Equivalent in purpose, XML/YAML/SQL formats, rollback support; heavier. |
| D. Hibernate `ddl-auto` | No | No JPA in this project (ADR-007); generated schemas hide constraints that are the point of the lab. |
| E. Put the DDL in `/docker-entrypoint-initdb.d` only | Yes | One place for roles and tables; but it runs only on first volume initialisation and only for one schema, and the tests and baseline schemas would need copies. |
| F. Manual `psql -f` by the learner | Yes | Transparent; error-prone and not repeatable inside scripts. |

Selection criteria: reproducibility of three schemas, tooling cost, readability, honesty about limits.

## Decision

Option A. `schema.sql` is executed on every start (`mode=always`) and is idempotent. `FixtureService` seeds rows if missing. Schema evolution is not supported: if a column or constraint must change during the lab, the learner runs `bash scripts/reset.sh --yes` (volume and `.run/` removed) and starts again. The ADR is marked temporary: production code uses migrations.

## Rejected alternatives and reasons

- B and C: correct for any system with persistent data; deferred because there is no history to protect and the lesson of the week is concurrency, not migration. B is the named evolution path.
- D: contradicts ADR-007. E: breaks the three-schema requirement. F: not scriptable.

## Consequences

### Positive

- One file defines the whole model; tests and scenarios start from the same text ([SchemaConstraintsTest](../../src/test/java/com/senior/phonerush/SchemaConstraintsTest.java) asserts the constraints it creates, 11 tests).
- Start-up is self-healing for missing tables and indexes.
- No migration history table and no checksum drift to explain.

### Negative

- `CREATE TABLE IF NOT EXISTS` skips an existing table entirely: a changed CHECK constraint, a new column or a changed type in `schema.sql` is NOT applied to a database that already has the table, and the application may start against an old shape without complaint.
- No history, no rollback, no review of what changed between versions.
- Concurrent start of several instances against one schema runs the same DDL at once; `IF NOT EXISTS` is not fully race-free in PostgreSQL (one starter can fail on a catalog uniqueness conflict), and the application would then refuse to start; unobserved here (UNVERIFIED), harmless for a single instance.
- DDL runs with the application role, which therefore must own the schema; a production service should run migrations with a separate, more privileged role and run the application with a restricted one.
- Data migrations (backfills) have no home.

## Risks and failure modes

- Stale shape after editing `schema.sql`: symptoms are missing columns at run time or constraints that tests expect but the database lacks; remedy `reset.sh --yes` (or `DROP SCHEMA ... CASCADE` by hand for one schema).
- `spring.sql.init` ignored or applied before the datasource schema exists (C-15): first start fails; the init script must have created the schemas (17 section 8 item 32 describes the half-initialised volume case).
- A failed first container initialisation leaves a non-empty volume that skips the init scripts: schemas or the role may not exist; remedy `reset.sh --yes`.
- Schema drift between `baseline` and `phonerush` if only one instance restarts after an edit: both instances run the same file at each start, but a table created earlier is not altered.

## Operational burden

Low in the lab (no tooling). In production this approach would be unacceptable: no auditable change history and no safe rollout.

## Reversibility

HIGH. Convert `schema.sql` into Flyway `V1__baseline.sql` (with the `IF NOT EXISTS` kept for existing environments or removed after a baseline), switch `spring.sql.init.mode=never`, and let Flyway own changes. Existing lab databases are throwaway.

## Evidence

- Pending checks: C-15 (`spring.sql.init` runs `schema.sql` with `currentSchema` on all three schemas), C-03 (schemas exist beforehand), C-01.
- Tests: SchemaConstraintsTest (11), SecureDefaultsTest (context starts and health is UP). PREDICTED, not run.
- Scenarios S02-01 to S02-10 all depend on the schema being present after `start.sh`.

## Migration trigger

Adopt Flyway (or Liquibase) when: any change to an existing table must be applied to a database that holds data; more than one replica starts against one database; the schema needs review and audit; a restricted application role is introduced; or the lab moves beyond a single week of throwaway data.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-24 migration style), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md)
- Known limitation: 17 section 8 item 32 ([17-VERIFICATION.md](../17-VERIFICATION.md))
