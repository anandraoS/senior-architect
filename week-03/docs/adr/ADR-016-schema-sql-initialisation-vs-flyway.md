# ADR-016: Idempotent schema.sql initialisation at start-up instead of Flyway migrations

## Status

- Decision status: ACCEPTED for Week 03 (explicitly temporary: a lab decision, not a production one).
- Evidence status: GENERATED / NOT EXECUTED. That `spring.sql.init` runs `schema.sql` under `currentSchema` on Boot 4, that the single-quoted trigger function survives Spring's script splitter, and that `CREATE OR REPLACE TRIGGER` works on `postgres:16` are UNVERIFIED (checks C-03, C-11; the schema-related parts of C-01).
- Date: 2026-12-07 (generation date).
- Related: [ADR-002](ADR-002-real-postgresql-not-h2.md), [ADR-004](ADR-004-immutable-ledger-with-balance-projection.md), [ADR-013](ADR-013-compose-postgresql-with-tests-against-it.md), [ADR-015](ADR-015-per-run-random-credentials.md).

## Context

### Business context

The lab needs a known schema in two places (the normal application schema `pocketbank` and the test schema `pocketbank_test`) with no manual steps, and a learner who can read the whole data model, constraints and the immutability trigger in one file. Nothing in production depends on it and there is no data to preserve between versions of the lab.

### Functional requirements

- Tables `accounts`, `transfers` (named unique constraint `transfers_idempotency_key_key`), `ledger_entries` (`UNIQUE (transfer_id, direction)`), `lab_joint`; index `ledger_entries_account (account_id, id DESC)`; function `pb_ledger_immutable()` and the triggers `ledger_entries_append_only` and `transfers_append_only`.
- The same file creates the objects in whichever schema the JDBC URL selects (`currentSchema=pocketbank` or `pocketbank_test`).
- Safe to run at every start: every statement is `IF NOT EXISTS` or `OR REPLACE`.
- Fixture rows (`ACC-A`, `ACC-B`) are inserted only when the `accounts` table is empty (`FixtureService.seedIfEmpty` on `ApplicationReadyEvent`), so a restart never resets balances; resets are explicit (token-protected admin endpoint, ADR-014).
- Roles and schemas stay outside the application (`db/init/10-roles-and-schemas.sh`, ADR-015).

### Non-functional requirements

- Zero extra tooling; the schema is one reviewable file.
- A failing statement stops the application at start (Spring's SQL initialisation does not continue on error by default).
- The same script must work for the `jdbc`, `jpa` and `mongo` persistence modes: the DataSource and the schema initialisation start even when `pocketbank.persistence=mongo` (`application.properties` comment).

### Constraints

- `spring.sql.init.mode=always` and `spring.sql.init.schema-locations=classpath:db/schema.sql`; `spring.jpa.hibernate.ddl-auto=none` (Hibernate never changes the schema).
- Spring's script runner splits the file at the semicolon, ignoring semicolons inside single or double quotes and comments, and does NOT understand PostgreSQL dollar quoting (`$$ ... $$`). It also treats a backslash as an escape character inside quotes.
- `CREATE OR REPLACE TRIGGER` exists only from PostgreSQL 14; the Compose image is `postgres:16` ([ADR-002](ADR-002-real-postgresql-not-h2.md)).
- No Flyway, no Liquibase (brief section 1).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. One idempotent `schema.sql` run by Spring at every start (chosen) | Yes | Smallest mechanism; fits two schemas selected by URL; readable. Cannot evolve an existing table. |
| B. Flyway versioned migrations (`V1__baseline.sql`, ...) | Yes | The production norm: ordered, checksummed, history table, repeatable migrations for functions and triggers, supports expand and contract changes (decision matrix D-24) and a separate migration role. Understands PostgreSQL dollar quoting. More concepts, a history table in every schema; Boot 4 starter and module naming UNVERIFIED. |
| C. Liquibase changelogs | Yes | Equivalent in purpose, several formats, rollback support; heavier. |
| D. Hibernate `ddl-auto` | No | Generated schemas hide the constraints and the trigger that are the point of the lab; the JDBC adapter is primary. |
| E. Put the DDL in `/docker-entrypoint-initdb.d` only | Yes | Roles and tables in one place; runs only on first volume initialisation and for one schema; the test schema would need a copy. |
| F. Manual `psql -f` | Yes | Transparent; not repeatable inside scripts and tests. |

Selection criteria: reproducibility of two schemas, tooling cost, readability, honesty about limits.

## Decision

Option A. [schema.sql](../../src/main/resources/db/schema.sql) is executed on every start (`mode=always`) and is idempotent. Two details are deliberate and fragile:

1. The trigger function body is an ordinary single-quoted string with doubled quotes, not a dollar-quoted block: `CREATE OR REPLACE FUNCTION pb_ledger_immutable() RETURNS trigger LANGUAGE plpgsql AS '` ... `RAISE EXCEPTION ''% is append-only'', TG_TABLE_NAME USING ERRCODE = ''P0001'';` ... `';`. Because Spring does not understand dollar quoting, a `$$` body with the semicolons inside it would be cut into broken statements; inside single quotes the splitter keeps the whole body in one statement. The header comment of the file says to keep it free of backslashes for the same reason.
2. The triggers use `CREATE OR REPLACE TRIGGER` (PostgreSQL 14 or later) so the statements are idempotent without a `DROP TRIGGER IF EXISTS` first. On PostgreSQL 13 or earlier the file would fail at the first trigger.

`FixtureService` seeds rows only when the accounts table is empty. Schema evolution is not supported: when a column or constraint must change during the lab, run `bash scripts/reset.sh --yes` (volume and `.run/` removed) and start again. The ADR is marked temporary: production code uses migrations.

## Rejected alternatives and reasons

- B and C: correct for any system with persistent data; deferred because there is no history to protect and the week's lesson is concurrency, not migration. B is the named evolution path (a `V1__baseline.sql` plus a repeatable migration for the function and triggers).
- D: contradicts the explicit-SQL design (ADR-010) and hides constraints.
- E: breaks the two-schema requirement.
- F: not scriptable.

## Consequences

### Positive

- One file defines the whole model; tests and scenarios start from the same text ([SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) asserts the constraints it creates, 16 tests, including both append-only triggers and the `TRUNCATE` limit).
- Start-up is self-healing for missing tables, indexes, the function and the triggers.
- No migration history table and no checksum drift to explain.

### Negative

- `CREATE TABLE IF NOT EXISTS` skips an existing table entirely: a changed CHECK constraint, a new column or a new type in `schema.sql` is NOT applied to a database that already has the table, and the application may start against an old shape without complaint.
- `CREATE OR REPLACE FUNCTION` and `CREATE OR REPLACE TRIGGER` run on every start and, to my knowledge, take brief locks on the tables (UNVERIFIED: the trigger replacement needs a lock that conflicts with concurrent writers). Harmless with one instance at start-up; with several instances or with a second Spring context started in a test while another context is writing, it could wait or conflict.
- Concurrent start of several instances against one schema runs the same DDL at once; `IF NOT EXISTS` is not fully race-free in PostgreSQL (one starter can fail on a catalog uniqueness conflict); unobserved here (UNVERIFIED), harmless for a single instance.
- No history, no rollback, no review of what changed between versions; data migrations (backfills) have no home.
- DDL runs with the application role, which therefore owns the schemas (ADR-015); a production service runs migrations with a separate, more privileged role and the application with a restricted one.
- The splitter dependence is a trap: a future contributor who "tidies" the function into `$$ ... $$` breaks start-up with a syntax error at the first statement boundary inside the body; a backslash in a comment or string can swallow the next quote.

## Risks and failure modes

- Stale shape after editing `schema.sql`: symptoms are missing columns at run time or constraints that tests expect but the database lacks; remedy `reset.sh --yes` or `DROP SCHEMA ... CASCADE` for one schema by hand.
- `spring.sql.init` ignored, or run before the schema exists (C-03: the init script must have created `pocketbank` and `pocketbank_test` and made `pocketbank_app` their owner); a failed first container initialisation leaves a non-empty volume that skips the init scripts (remedy `reset.sh --yes`).
- Running the file against PostgreSQL 13 or older: `CREATE OR REPLACE TRIGGER` fails; the Compose image prevents this, a hand-pointed JDBC URL does not.
- The unique constraint name `transfers_idempotency_key_key` is relied on by `JdbcTransferEngine`: renaming it in the DDL without updating the code breaks race detection for new databases only (an existing table keeps the old name; `IF NOT EXISTS` hides the difference).
- With `pocketbank.persistence=mongo` the PostgreSQL schema is still initialised and the DataSource still starts; a stopped PostgreSQL stops the Mongo variant too.

## Operational burden

Low in the lab (no tooling). In production this approach would be unacceptable: no auditable change history and no safe roll-out.

## Reversibility

HIGH. Convert `schema.sql` into Flyway `V1__baseline.sql` (keeping `IF NOT EXISTS` for environments that already have the tables, or baselining them), move the function and triggers into a repeatable migration (Flyway parses dollar quoting, so the body can use `$$`), set `spring.sql.init.mode=never`, and let Flyway own changes. Existing lab databases are throwaway.

## Evidence

- Pending checks: C-03 (init script and schemas), C-11 (trigger rejects UPDATE and DELETE), C-01 (Boot 4 start-up with `spring.sql.init`).
- Tests: [SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) (16), [SecureDefaultsTest](../../src/test/java/com/senior/pocketbank/SecureDefaultsTest.java) (starts further contexts against the same schema, which runs the script again), every Spring test (each context start runs the script). PREDICTED, not run.
- Scenarios: S03-01 to S03-12 all depend on the schema being present after `start.sh`; S03-09 additionally uses `db/lab/plan-lab.sql`, which is NOT run automatically (`bash scripts/seed-plan-lab.sh`).

## Migration trigger

Adopt Flyway (or Liquibase) when: any change to an existing table must be applied to a database that holds data; more than one replica starts against one database; the schema needs review and audit; a restricted application role is introduced; the ledger trigger must be changed without a reset; or the lab moves beyond throwaway data.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-24 migration style), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md)
- Known limitations: [17 section 8 item 11](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
