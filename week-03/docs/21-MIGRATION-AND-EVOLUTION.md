# 21 - Migration and evolution (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Nothing in this document was run, measured or verified against a live PostgreSQL, MongoDB, Docker Desktop or Spring Boot 4 instance. Labels: RUNNABLE (a command sequence built only from existing scripts that you can run on the Mac), CONCEPTUAL (a design that needs code, tooling or infrastructure this project does not contain), PREDICTED (an expected output, not an observation), ILLUSTRATIVE and ESTIMATE (arithmetic from stated assumptions), UNVERIFIED (depends on a version or behaviour that was not checked). Every behaviour of PostgreSQL lock levels, `CREATE INDEX CONCURRENTLY`, partitioning rules and Flyway is marked "verify on the Mac" where a wrong guess would matter. The MongoDB variant is UNVERIFIED wherever it appears. Money is simulated INR in minor units; accounts and customers are fictional.

This document answers one question for the money-moving core of Week 03: when the requirements, the load or the technology change, how does PocketBank change without losing, creating or double-applying money, and how do you prove that after every step. Working directory for every command: `week-03`.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20; known defects in section 8), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) (the stage numbers used here), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

## 1. Purpose and scope

| Question | Answer in this document |
|---|---|
| What changes are likely? | an extra column or table, a new kind of transfer (reversal), a second currency, a ledger that outgrows one table, a hot merchant account, a move from `schema.sql` to Flyway, a service boundary, an event stream |
| What must never change? | the invariants INV-TOTAL, INV-NONNEG, INV-LEDGER, INV-PAIRED, INV-IMMUTABLE and INV-ONCE; money as a `long` of minor units (ADR-003); one database transaction per transfer attempt; the idempotency key as a unique constraint |
| How is a step proven safe? | the reconciliation queries R1 .. R10 (section 7) before and after every step, the contract tests of [10-TESTING.md](10-TESTING.md), and the rollback matrix (section 10) |
| What can you rehearse here? | drill M-01 (section 12): expand, backfill, validate and contract on the live `accounts` table with money moving, then roll everything back; everything else is CONCEPTUAL |
| What is out of scope? | any real data, a real regulator, Flyway or Liquibase tooling, replicas, a pooler, a broker and a second service: none exists in the laboratory |

Two facts about this codebase drive most of the advice below.

1. `schema.sql` is executed at EVERY start (`spring.sql.init.mode=always`) and consists of `CREATE TABLE IF NOT EXISTS`, `CREATE INDEX IF NOT EXISTS`, `CREATE OR REPLACE FUNCTION` and `CREATE OR REPLACE TRIGGER`. It never alters an existing table. A column added to that file therefore appears only in a FRESH database; a database that already exists keeps its old shape, and fresh and migrated databases drift apart (risk RK-01). It is an initialiser, not a migration tool (ADR-016).
2. The application owns its schema: `pocketbank_app` is the owner of the schemas `pocketbank` and `pocketbank_test` and is NOT a superuser, which is why DDL works from `db.sh psql` and why this role cannot install extensions or read `pg_stat_statements` (no `shared_preload_libraries`, see [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)).

## 2. Evolution map

```mermaid
flowchart TD
    A0["Today: one JVM, one PostgreSQL 16 container, schema.sql initialiser (simulated infrastructure)"] --> A1["Schema changes: expand, backfill, validate, contract (SM-A .. SM-F)"]
    A0 --> A2["Hot account: split balances or ledger-only append (P-B)"]
    A0 --> A3["Ledger growth: partition by time or hash (P-A)"]
    A0 --> A4["Tooling: schema.sql to Flyway (P-D)"]
    A1 --> A5["Projection drift found by reconciliation: rebuild from the ledger (P-C)"]
    A3 --> A6["Read replicas and a pooler (stages 2 and 3 of the capacity document)"]
    A4 --> A7["Outbox for events, in the same transaction (P-G)"]
    A7 --> A8["Event-sourced ledger and projections (P-F)"]
    A6 --> A9["Extract a ledger service: one database per service (P-E)"]
    A9 --> A10["Shards and cross-shard transfers with a saga (CONCEPTUAL, stage 5)"]
```

| Path | What changes | Label | Section |
|---|---|---|---|
| P-A | partition `ledger_entries` | CONCEPTUAL | 6 |
| P-B | hot account: sub-accounts or ledger-only append | CONCEPTUAL | 6 |
| P-C | rebuild the balance projection from the ledger | CONCEPTUAL (queries RUNNABLE) | 6 |
| P-D | `schema.sql` to Flyway | CONCEPTUAL | 6 |
| P-E | extract a ledger service | CONCEPTUAL | 6 |
| P-F | event-sourced ledger | CONCEPTUAL | 6 |
| P-G | transactional outbox | CONCEPTUAL | 6 |
| P-H | JDBC adapter to the JPA adapter | RUNNABLE as configuration in the lab, CONCEPTUAL for production | 6 |
| P-I | PostgreSQL major version or Spring Boot upgrade | CONCEPTUAL | 6 |
| SM-A .. SM-F | schema paths with expand and contract | SM-A RUNNABLE (drill M-01), the rest CONCEPTUAL | 8 |

Where later weeks of the curriculum host the destinations of these paths (see [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md); each week's own documents decide the details): event sourcing and projections (P-F) in Week 08, service boundaries and a database per service (P-E) in Week 09, the transactional outbox and sagas (P-G, cross-shard transfers) in Week 10, replication, partitioning and sharding (P-A at scale, read replicas) in Week 14, and migration governance and strangler routing in Weeks 18 and 21. Week 03 only prepares the ground: the invariants, the append-only ledger and the reconciliation that those later designs must keep.

## 3. Triggers: when to change architecture or technology

All thresholds are ASSUMPTIONS to be replaced by measurements from [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md); they are triggers to LOOK, not orders to change.

| Trigger | Signal and where to see it | Threshold (ASSUMPTION) | Move | Path |
|---|---|---|---|---|
| One account receives most of the demand | `waiting_sessions` and one `blocking_pids` in `bash scripts/db.sh locks`; p99 of transfers touching that account | demand above 80 percent of 1 / lock hold (178 per second at 4.5 ms) | split the balance into sub-accounts, or append-only credits with an asynchronous projection | P-B |
| Replicas times pool approach `max_connections` | `app_connections` in `bash scripts/db.sh activity`; pool `pending` in `GET /admin/stats` | application budget of 90 reached during a rolling update | smaller pools or a pooler with role-level timeouts | capacity document, stage 2 |
| Database CPU dominated by statement and balance reads | CPU above 60 percent with reads above 70 percent of it | stage 3 numbers | read replicas for reads; reads right after a transfer go to the primary | capacity document, stage 3 |
| Ledger partition or index too big to maintain | partition size from the size queries of the capacity document; autovacuum lag | a table above about 30 GB (ESTIMATE) | partition by time or hash | P-A |
| Reconciliation no longer fits in `statement_timeout` (5 s) | `GET /audit/reconciliation` answers 504 `deadline_exceeded` | a ledger of tens of millions of rows | incremental reconciliation per partition or per day, against a replica | P-A, section 7 |
| Reconciliation reports `ok:false` | `inv_ledger_ok=false` in `db.sh invariants` | any occurrence | stop writes, find the cause (incident process), repair with a documented rebuild | P-C |
| Other systems need to react to transfers | requirement, not a metric | at least one consumer | outbox, then a broker | P-G |
| A second currency or a reversal type is required | requirement | not applicable | schema paths SM-C and SM-D | section 8 |
| Migration scripts are being hand-run | any manual DDL on a shared database | already at the second environment | Flyway with checksums | P-D |
| Different teams own accounts and ledger | organisational | not applicable | extract a service, keep accounts and ledger together | P-E |
| A major version reaches end of support | vendor calendar | not applicable | upgrade with the contract tests and plan comparison | P-I |

## 4. Compatibility rules

Rolling changes require every adjacent pair of versions to coexist: version N of the application against schema N and schema N+1, and version N+1 against schema N+1 and (for a rollback) schema N. The rules, with PostgreSQL behaviour to verify on the Mac:

| Change | Safe for the old application? | Lock and cost (PostgreSQL 16, verify on the Mac) | Rule |
|---|---|---|---|
| Add a nullable column | yes: every statement names its columns (`UPSERT_ACCOUNT`, the transfer inserts) | brief ACCESS EXCLUSIVE lock, metadata only | always set `lock_timeout` (2 s in the drill) so a queued DDL cannot stall the pool behind a long reader |
| Add a column with a constant default | yes | metadata only since PostgreSQL 11; a volatile default rewrites the table | a default is what lets an unchanged writer fill the column |
| `SET NOT NULL` | NO if any writer does not set the column | full scan unless a validated `CHECK (col IS NOT NULL)` exists (PostgreSQL 12 and later use it) | only after the default exists, every row is backfilled and every writer sets the column (drill steps D11 .. D14, hazard H2 in D15) |
| Drop a column | NO if any statement or entity names it | metadata only, brief ACCESS EXCLUSIVE lock | last step, after all readers and writers are gone |
| Rename a column or table | NO | metadata only | never rename in place: add a new column, dual-write, backfill, switch reads, drop the old one |
| Change a column type (for example `bigint` to `numeric`) | NO | table rewrite under ACCESS EXCLUSIVE | add a new column and migrate; money stays `bigint` minor units (ADR-003) |
| Create an index | yes | plain `CREATE INDEX` blocks writes for the build; `CONCURRENTLY` does not, but cannot run inside a transaction and can leave an INVALID index after a failure | `CREATE INDEX CONCURRENTLY`, check `indisvalid`, drop and retry if invalid |
| Add a foreign key | yes | scans the table under a stronger lock | `ADD CONSTRAINT ... NOT VALID`, then `VALIDATE CONSTRAINT` |
| Add a `CHECK` | yes, if existing rows satisfy it | scan | `NOT VALID`, then `VALIDATE`; a `CHECK` passes for NULL, so it does not replace NOT NULL |
| Change the unique key of `transfers` | NO if the engine recognises the old name | see SM-E | the engine recognises an idempotency race by the constraint NAME `transfers_idempotency_key_key` (INV-ONCE) |
| Change a CHECK on `direction` or `currency` | yes while rows satisfy both | `DROP CONSTRAINT` plus `ADD ... NOT VALID` | expand the allowed set before any writer uses a new value |
| Add a trigger | yes | brief lock | the append-only triggers raise P0001 on UPDATE and DELETE: a migration that rewrites `ledger_entries` or `transfers` rows with UPDATE is blocked by design; copy into a new table instead |
| Add a new table | yes | none for existing traffic | additive |
| Truncate | blocked by nothing | the append-only triggers do NOT fire on TRUNCATE | only the fixture reset truncates; never in a migration of real data |
| Add an optional JSON response field | yes | not applicable | clients must ignore unknown fields |
| Change an error code or status | NO | not applicable | the codes in [01-REQUIREMENTS.md](01-REQUIREMENTS.md) (for example 422 `insufficient_funds`, 503 `try_again`) are a client contract |
| Change a default (strategy, isolation, lock order, retry attempts) | behavioural, not schema | not applicable | default CONDITIONAL_UPDATE, READ_COMMITTED, ID and 5 attempts are the safe set; REQUEST and UNSAFE_READ_MODIFY_WRITE exist only with `--lab` |
| Switch adapter (jdbc, jpa, mongo) | data lives in different stores | not applicable | the PostgreSQL adapters share the tables; the Mongo variant (UNVERIFIED) has its own database and nothing is migrated between them |

Additional rules specific to money:

1. A migration must be invisible to the invariants. Run R1 .. R5 (section 7) before and after: on a quiescent database for the exact before and after comparison, and during traffic only for the single-statement checks, each of which sees one snapshot at READ COMMITTED (see the note in section 7).
2. Never UPDATE or DELETE ledger rows, to fix or to migrate. The triggers will refuse, and correct behaviour is to add a compensating transfer (SM-D) or to rebuild the projection (P-C), not to edit history.
3. Every migration step needs a rollback that does not depend on the new schema (section 10).
4. Test against a real PostgreSQL, never H2 (ADR-002): lock levels, `NOT VALID`, `CONCURRENTLY` and trigger behaviour do not exist elsewhere.

## 5. Where migrations run today

| Mechanism | What it does | Limit |
|---|---|---|
| `schema.sql` at every start | creates missing tables, indexes, the trigger function and triggers | never alters; no history; no checksum; every start re-runs `CREATE OR REPLACE TRIGGER` (a brief lock on the two ledger tables) |
| `db/init/10-roles-and-schemas.sh` | creates the role and the two schemas once, on first volume initialisation | runs only when `pocketbank-w03-pgdata` is empty; changing it needs `bash scripts/reset.sh --yes` (DESTRUCTIVE: removes this project's containers, volumes and `.run/`) |
| Fixture reset (`POST /admin/fixture/reset`) | truncates the ledger and transfers, upserts accounts, deletes the rest, in one transaction | destructive for this schema; not a migration |
| `db.sh psql -- -c ...` | ad hoc DDL for drills | no history; the operator is the control |

## 6. Migration paths

### P-A: Partition the ledger (CONCEPTUAL; queries to verify on the Mac)

Trigger: a ledger table above about 30 GB or a reconciliation that no longer fits (ESTIMATE; stage 4 of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)).

The constraint that shapes the design: in a partitioned table every unique or primary-key constraint must contain the partition key. `ledger_entries` has a primary key `id` and `UNIQUE (transfer_id, direction)`, so any partition scheme gives up one of them:

| Scheme | Primary key becomes | `(transfer_id, direction)` uniqueness (INV-PAIRED support) | Retention by detaching old partitions | Verdict |
|---|---|---|---|---|
| Range by `created_at` | `(id, created_at)` | global uniqueness lost; it holds only within one `created_at` value, so INV-PAIRED relies on the engine inserting the two entries of a transfer with one timestamp and on reconciliation R3 | yes | best for retention and for incremental reconciliation; add R3 to the alerting set |
| Range by `id` | `(id)` unchanged | lost as above | by id range, close to time order | similar, simpler key |
| Hash by `transfer_id` | `(id, transfer_id)` | kept: the key is part of `(transfer_id, direction)` | no | keeps pairing unique, gives no time-based retention |

Default recommendation: range by `created_at` (monthly or weekly, from the partition-size table of the capacity document) with R3 and an INV-PAIRED alert, and a decision record before any code (new ADR in the style of ADR-004). Other constraints: `ledger_entries.transfer_id` keeps a foreign key to the non-partitioned `transfers` table; the index `ledger_entries_account (account_id, id DESC)` becomes a partitioned index and a statement query then probes every partition unless the predicate prunes (a statement is newest first by `id`, so it usually finds its 20 rows in the newest partition, but a quiet account may probe several: measure with `bash scripts/db.sh plan` on a partitioned copy); BEFORE ROW triggers on a partitioned table are cloned to partitions in PostgreSQL 13 and later (verify on the Mac), so the append-only guard must be re-checked on every partition (R8).

Steps (all CONCEPTUAL; every one with a check):

| Step | Action | Check |
|---|---|---|
| 1 | create `ledger_entries_new` partitioned by range of `created_at`, its partitions for the retained range plus the next ones, the same CHECKs, the foreign keys (`NOT VALID` first), the append-only trigger | R8 on each partition; the shape comparison of section 7 (R9) |
| 2 | copy history in batches by `id` range with `INSERT ... SELECT` (INSERT is not blocked by the triggers), outside the transfer path, with a pause between batches | per-batch row counts |
| 3 | prepare the cut-over script; rehearse on a restored copy | duration of the lock hold in the rehearsal |
| 4 | cut over in one short transaction with `SET LOCAL lock_timeout`: `LOCK TABLE ledger_entries IN ACCESS EXCLUSIVE MODE`, copy the tail (ids above the last copied), rename old to `ledger_entries_old` and new to `ledger_entries`, `ALTER SEQUENCE ledger_entries_id_seq OWNED BY ledger_entries.id` and `setval` it past the maximum id | the sequence ownership step is mandatory: the old table owns the `bigserial` sequence and dropping it later would drop the sequence |
| 5 | validate the foreign keys and the CHECKs; run R1 .. R5, R8, R9 and row-count equality | all clean |
| 6 | keep `ledger_entries_old` for the rollback window, then detach and drop | rollback matrix |

Why a cut-over lock is acceptable only briefly: the transaction holds ACCESS EXCLUSIVE on the table every transfer inserts into, so for its duration all transfers queue in the pool (503 `db_busy` after 1 s). With a tail of at most a few thousand rows the hold is milliseconds; if the rehearsal shows more than about 1 s, copy the tail again before locking. `schema.sql` at the next start finds the renamed table present and does nothing (`IF NOT EXISTS`); it would silently recreate an unpartitioned table if the cut-over were rolled back by a rename, which is why the old table is kept until the window ends.

### P-B: Hot account (CONCEPTUAL)

Trigger: demand on one account above about 178 transfers per second at 4.5 ms of lock hold. The arithmetic and the 6-sub-account example are in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) (the sections on the hot-account ceiling and its mitigation).

| Option | Change | Costs |
|---|---|---|
| Sub-accounts | `accounts` gains `parent_id`; a credit picks one of b children; the parent's balance is the sum | reading the balance aggregates; funds checks apply to the debit side only; INV-LEDGER and INV-TOTAL are checked on the leaf accounts and a parent roll-up query |
| Ledger-only append | credits to the merchant insert a ledger line and do NOT update the balance; an asynchronous projector updates the balance in batches | the balance lags; debits from that account need the true balance, so a hold or reservation model is needed; INV-LEDGER becomes eventual and R2 must tolerate the projector's lag window |
| Batching | merge many small credits into one UPDATE per second | the receipt is delayed; idempotency per credit must still hold |

Migration: add the new structure additively (expand), route only the hot account through it (a routing rule is configuration), compare the sums of the old and new structure with R2 variants for a week, then retire the old path. Never convert an existing account's rows with UPDATE in place on the transfer path.

### P-C: Rebuild the balance projection from the ledger (queries RUNNABLE, repair CONCEPTUAL and DESTRUCTIVE)

`accounts.balance_minor` is a projection of `ledger_entries` (17 section 8 item 12): the expected balance of an account is `opening_minor` plus its CREDIT entries minus its DEBIT entries. Query R2 lists the accounts where the two disagree. A repair is justified only after the cause is understood (an incident, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)), because a silent repair destroys evidence.

```sql
BEGIN;
SET LOCAL lock_timeout = '3s';
LOCK TABLE accounts IN SHARE ROW EXCLUSIVE MODE;
UPDATE accounts a
   SET balance_minor = a.opening_minor + s.net,
       version = a.version + 1,
       updated_at = now()
  FROM (SELECT x.id,
               COALESCE(SUM(CASE WHEN l.direction = 'CREDIT' THEN l.amount_minor
                                 WHEN l.direction = 'DEBIT' THEN -l.amount_minor END), 0) AS net
          FROM accounts x LEFT JOIN ledger_entries l ON l.account_id = x.id
         GROUP BY x.id) s
 WHERE s.id = a.id AND a.balance_minor <> a.opening_minor + s.net;
COMMIT;
```

CONCEPTUAL: this block is shown for review and is not part of the drill; run it only against a database you can restore, inside a change window, with transfers stopped (the lock mode blocks writers and allows readers). Properties: the `CHECK (balance_minor >= 0)` makes the statement fail, and roll back, if the ledger implies a negative balance, which is itself a finding; the immutable `balance_after_minor` of historical ledger rows is not corrected and may disagree with the new balance, so record the repair (who, when, which accounts, before and after) outside the database; the append-only triggers do not cover `accounts`, which is why the repair is possible and why it needs a four-eyes procedure ([12-SECURITY.md](12-SECURITY.md)). A better long-run design adds an adjustment entry in the ledger (SM-D) instead of changing a balance by hand.

### P-D: From `schema.sql` to Flyway (CONCEPTUAL, UNVERIFIED versions)

Trigger: a second environment, a second developer making schema changes, or the first change that must alter an existing table (ADR-016 records the reasons for staying with `schema.sql` in this week).

| Step | Action | Check |
|---|---|---|
| 1 | add the Flyway dependency (Spring Boot 4 modular starter name: UNVERIFIED, check the Boot 4 documentation) and set `spring.sql.init.mode=never` | application starts against an existing database |
| 2 | `V1__baseline.sql` equals today's `schema.sql`; because Flyway parses dollar quoting, the trigger function can use `$$ ... $$` again (the doubled single quotes exist only because Spring's script splitter does not understand dollar quotes) | fresh database and migrated database have identical shapes (R9) |
| 3 | on existing databases, baseline at version 1 without running it (`baselineOnMigrate` with `baselineVersion` 1) | `flyway_schema_history` has the baseline row |
| 4 | one schema per environment and test run: the tests use `pocketbank_test`, so the Flyway `schemas` and `defaultSchema` settings must follow the JDBC URL's `currentSchema` | test suite green on a fresh `pocketbank_test` |
| 5 | the application role is the schema owner today; in production use a separate migration role with DDL rights and give the application role DML only (least privilege) | `pocketbank_app` cannot run DDL in the hardened setup |
| 6 | no repeatable migration may edit applied versions; add `V2`, `V3` | checksum validation on start |

What it costs: `CREATE INDEX CONCURRENTLY` cannot run in a transaction, so such a migration needs a non-transactional script (Flyway's per-script setting, verify on the Mac); migrations run at application start by default, which in a fleet means a lock race among replicas (Flyway takes an advisory lock, verify) and a long migration delays readiness.

### P-E: Extract a ledger service (CONCEPTUAL)

Trigger: organisational (separate teams, separate release cadence, separate scaling). The rule that must survive: `accounts`, `transfers` and `ledger_entries` form ONE consistency boundary, because INV-LEDGER and INV-PAIRED are enforced by a single local transaction. Splitting accounts from the ledger into two databases turns a local transaction into a distributed one and loses that guarantee.

| Step | Action |
|---|---|
| 1 | put the existing REST API behind a gateway and treat it as the service contract (the error codes and the Idempotency-Key header are the contract) |
| 2 | move other capabilities (notifications, statements) out, not the money core |
| 3 | give the extracted service its own database and its own schema ownership; no shared tables |
| 4 | other services call the transfer API with an Idempotency-Key, honour `Retry-After` and treat 503 `try_again` as "the money did NOT move" |
| 5 | publish facts through the outbox (P-G), not by reading the ledger table from another service |

### P-F: Event-sourced ledger (CONCEPTUAL)

The ledger is already an append-only record of facts; the balance is a projection. An event-sourced design makes that explicit: the append is the only synchronous write, projections (balances, statements) are rebuilt by replay, and the correctness check is replay equality. The hot-row ceiling disappears for credits and remains for anything that must see the true balance (a debit's funds check), so debits need a hold model or a synchronous per-account sequencer. The invariants become: replay of the stream equals the projection (R2 in replay form), per-account sequence numbers have no gaps, and every transfer has its pair. Costs: projection lag, schema evolution of events (versioned event types), and a rebuild procedure that is exercised regularly. The step from today is P-G first (an outbox), then a projector that consumes it, then switching reads.

### P-G: Transactional outbox (CONCEPTUAL)

A transfer must tell other systems that it happened, without a distributed transaction and without losing or inventing events. The pattern: insert an `outbox` row in the SAME transaction as the transfer; a relay reads unsent rows and publishes them, marking them sent; consumers deduplicate by transfer id. Delivery is at least once.

```sql
CREATE TABLE IF NOT EXISTS outbox (
    id          bigserial   PRIMARY KEY,
    transfer_id uuid        NOT NULL REFERENCES transfers (id),
    topic       text        NOT NULL,
    payload     text        NOT NULL,
    created_at  timestamptz NOT NULL,
    sent_at     timestamptz,
    UNIQUE (transfer_id, topic)
);
```

CONCEPTUAL: shown for design review, not created by any script. The relay selects `WHERE sent_at IS NULL ORDER BY id LIMIT n FOR UPDATE SKIP LOCKED` so several relays do not collide. Capacity consequence (ILLUSTRATIVE, from the arithmetic of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)): the outbox insert is an eighth statement; placed before the commit it adds about 0.5 ms to the transaction and to the lock hold (4.5 ms to 5.0 ms), which lowers the hot-row ceiling from 222 to 200 per second. Place it after the balance updates, never before them, so that it does not extend the lock on the first account more than necessary.

### P-H: JDBC adapter to the JPA adapter (RUNNABLE as configuration, CONCEPTUAL for production)

Both PostgreSQL adapters use the same tables, so the switch is a start flag: `bash scripts/start.sh --persistence jpa` (stop the running instance first; one instance at a time). Both run the same 43 contract tests ([10-TESTING.md](10-TESTING.md)). Differences to plan for: the JPA adapter adds an extra read-only transaction for the pre-check, so per-transfer connection time and statement count differ ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), CMP-01); entity mappings must match every column, and a new nullable column that the entity does not map is ignored on write and null on read (UNVERIFIED for Hibernate 7 behaviour: verify on the Mac), while a new NOT NULL column without a default breaks the JPA insert path exactly like it breaks the JDBC path (hazard H2). Never let Hibernate generate or alter the schema here.

### P-I: PostgreSQL major version or Spring Boot upgrade (CONCEPTUAL)

| Step | Action |
|---|---|
| 1 | read the release notes for changes to lock levels, planner defaults, trigger and partition behaviour; Spring Boot 4.0.0 itself is UNVERIFIED in this project (ADR-001) |
| 2 | run the contract tests and the 12 scenarios against the new version on a copy |
| 3 | compare plans with `bash scripts/db.sh plan` and the section 9 queries of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) on the plan-lab tables |
| 4 | upgrade the database by dump and restore (small) or `pg_upgrade` (large), always with a tested rollback to the old cluster |
| 5 | run R1 .. R10 before and after; compare row counts and an ordered checksum of `accounts` |

## 7. Data migration, backfill, validation and reconciliation

### 7.1 Backfill pattern (RUNNABLE in the drill, step D11)

1. Expand first: add the column nullable (and a constant default so unchanged writers fill it).
2. Backfill in small batches, each a short transaction, until a batch updates 0 rows: `UPDATE ... WHERE id IN (SELECT id ... WHERE col IS NULL ORDER BY id LIMIT 1000)`. The inner `ORDER BY id` keeps a deterministic order; a short batch keeps row locks short.
3. A backfill on `accounts` takes the same row locks as a transfer: a batch that touches an account while a transfer holds it waits (and a transfer that arrives waits for the batch). The backfill does not change `version` or `balance_minor`, so an in-flight OPTIMISTIC attempt does not fail its `version = :v` predicate because of it, but it can still wait behind the batch. The lock wait is bounded by the 3 s `lock_timeout` of the application connections, not of your psql session: set `lock_timeout` in the migration session too.
4. Never backfill `ledger_entries` or `transfers` with UPDATE: the append-only triggers raise P0001 (a deliberate guard). A new ledger column needs a new table or a copy.
5. Validate: count the rows still NULL (expected 0), validate the `NOT VALID` constraint, compare the counts per value with the expectation.
6. Contract only when every writer sets the column and the validation is clean.

### 7.2 Reconciliation queries (all RUNNABLE; the database container must be up; the application need not run; verify on the Mac)

Run each with `bash scripts/db.sh psql -- -At -c "..."` from `week-03`; the session `search_path` is the schema `pocketbank`. Expected values assume the default fixture (2 accounts, opening balance 1000000 each, so INV-TOTAL total 2000000); with another fixture the totals differ but the checks hold. Each query below is ONE statement, and at READ COMMITTED a statement sees one snapshot (verify on the Mac), so R1 .. R4, R6 and R7 are valid under traffic: a transfer commits its account updates and its ledger rows together, so no snapshot can see half of it. What is NOT atomic is a comparison ACROSS statements (the result of R1 against the result of R2 against R10, taken a moment apart), and the application endpoint `GET /audit/reconciliation` runs several statements whose snapshot behaviour (one transaction or several) was not checked (UNVERIFIED), so a non-zero cross-statement difference under load means "re-run when quiescent" before it is treated as a finding; for the exact before and after comparison of a migration run the queries with the application stopped or idle. R5 additionally assumes that the ledger `id` order of an account's entries equals their commit order, which holds when the account row lock is held across the inserts (UNVERIFIED for every strategy), so use R5 only on a quiescent database.

| ID | Invariant | Expected | Query |
|---|---|---|---|
| R1 | INV-TOTAL | one row, `ok` true, both sums 2000000 | `SELECT sum(balance_minor) AS balances, sum(opening_minor) AS openings, sum(balance_minor) = sum(opening_minor) AS ok FROM accounts` |
| R2 | INV-LEDGER | zero rows | see below |
| R3 | INV-PAIRED | `0` | see below |
| R4 | INV-NONNEG | `0` | `SELECT count(*) FROM accounts WHERE balance_minor < 0` |
| R5 | balance_after of the newest entry equals the balance (quiescent only) | `0` | see below |
| R6 | INV-ONCE | zero rows | `SELECT idempotency_key, count(*) FROM transfers GROUP BY idempotency_key HAVING count(*) > 1` |
| R7 | ledger rows per transfer | zero rows | `SELECT transfer_id, count(*) FROM ledger_entries GROUP BY transfer_id HAVING count(*) <> 2` |
| R8 | INV-IMMUTABLE evidence | two rows, `tgenabled` equal to `O` | `SELECT tgrelid::regclass, tgname, tgenabled FROM pg_trigger WHERE tgrelid IN ('ledger_entries'::regclass, 'transfers'::regclass) AND NOT tgisinternal ORDER BY 1` |
| R9 | shape fingerprint of a table | identical before and after a reversible change | see below |
| R10 | row counts | as before the change | `SELECT (SELECT count(*) FROM accounts) AS accounts, (SELECT count(*) FROM transfers) AS transfers, (SELECT count(*) FROM ledger_entries) AS ledger_entries` |

```sql
-- R2: accounts whose projection disagrees with opening balance plus credits minus debits
SELECT a.id, a.balance_minor,
       a.opening_minor + COALESCE((SELECT SUM(CASE WHEN l.direction = 'CREDIT' THEN l.amount_minor ELSE -l.amount_minor END)
                                     FROM ledger_entries l WHERE l.account_id = a.id), 0) AS expected_minor
  FROM accounts a
 WHERE a.balance_minor <> a.opening_minor + COALESCE((SELECT SUM(CASE WHEN l.direction = 'CREDIT' THEN l.amount_minor ELSE -l.amount_minor END)
                                                        FROM ledger_entries l WHERE l.account_id = a.id), 0);

-- R3: transfers that do not have exactly one DEBIT and one CREDIT of the transfer's amount, and no other entry
SELECT count(*)
  FROM transfers t
 WHERE (SELECT count(*) FROM ledger_entries l WHERE l.transfer_id = t.id AND l.direction = 'DEBIT'  AND l.amount_minor = t.amount_minor) <> 1
    OR (SELECT count(*) FROM ledger_entries l WHERE l.transfer_id = t.id AND l.direction = 'CREDIT' AND l.amount_minor = t.amount_minor) <> 1
    OR (SELECT count(*) FROM ledger_entries l WHERE l.transfer_id = t.id) <> 2;

-- R5: quiescent database only: the newest ledger entry of each account carries the account's current balance
SELECT count(*)
  FROM accounts a
  JOIN LATERAL (SELECT l.balance_after_minor FROM ledger_entries l WHERE l.account_id = a.id ORDER BY l.id DESC LIMIT 1) last ON true
 WHERE last.balance_after_minor <> a.balance_minor;

-- R9: ordered column list of accounts (compare the text before and after a reversible change)
SELECT column_name || ':' || data_type || ':' || is_nullable
  FROM information_schema.columns
 WHERE table_schema = 'pocketbank' AND table_name = 'accounts'
 ORDER BY ordinal_position;
```

R3 is the same logic as the application's own `RECON_UNPAIRED` query and R2 the same logic as `RECON_ACCOUNTS`; running them in SQL separately from the application is the point: a reconciliation that shares code with the thing it checks can share its bug. R5 is an ILLUSTRATIVE extra check that depends on the engine computing `balance_after_minor` from the account's post-update balance under the row lock (UNVERIFIED across the three strategies: if it reports non-zero on a quiescent database, investigate before concluding); accounts with no ledger entry are not examined by R5. Interpret every non-empty result as a finding to investigate, not as something to fix by editing rows.

### 7.3 Comparing before and after

| Evidence | How | Used by |
|---|---|---|
| Shape | R9 and the constraint-name list before and after, compared with `diff` | drill M-01 steps D2 and D17 |
| Content of the unchanged columns | an ordered checksum of `id`, `holder`, `opening_minor` of `accounts` (quiescent) | drill M-01 steps D2 and D17 |
| Invariants | `bash scripts/db.sh invariants` (PASS or FAIL for INV-TOTAL, INV-LEDGER, INV-PAIRED and INV-NONNEG, exit code non-zero on failure) and `GET /audit/reconciliation` | every drill step marked "reconcile" |
| Counts | R10 | partitioning and any copy |

## 8. Schema paths (expand and contract)

### SM-A: Add a nullable column to `accounts` (RUNNABLE: this is the drill M-01)

Example column `risk_tier text` with allowed values STANDARD and ELEVATED. Phases: expand (nullable column, then a constant default `'STANDARD'` so that the unchanged writer, which names its columns in `UPSERT_ACCOUNT`, produces valid rows), backfill (section 7.1), index (`CONCURRENTLY`), constrain (`CHECK ... NOT VALID` then `VALIDATE`), contract (`SET NOT NULL`, which with a validated CHECK on PostgreSQL 12 and later does not need to rescan: verify on the Mac), and finally the rollback of the whole change. A later code release that READS the column is a separate, CONCEPTUAL step.

### SM-B: A new CHECK or an allowed-value change (CONCEPTUAL)

Example: allow a third `direction` value. Steps: `ALTER TABLE ledger_entries DROP CONSTRAINT <name>` is a catalog change but takes an ACCESS EXCLUSIVE lock; add the wider `CHECK ... NOT VALID`, validate it, then deploy writers that use the new value, then drop the old CHECK. Reconciliation queries R2, R3 and R7 assume exactly DEBIT and CREDIT and must be updated BEFORE a new value appears.

### SM-C: A second currency (CONCEPTUAL)

Today `accounts.currency` is constrained to `'INR'` and the money total is one number. Adding a currency changes more than a column: `transfers` and `ledger_entries` need a currency (or derive it from the accounts and forbid cross-currency transfers), INV-TOTAL and INV-LEDGER become per currency, the CHECK `currency = 'INR'` (constraint `accounts_currency_check`) is replaced by an allowed set, and a cross-currency transfer needs an exchange rate, a clearing account per currency and a rule for rounding: which is a different product. Expand: add currency columns with default `'INR'`, backfill, validate, change reconciliation to group by currency, and only then relax the CHECK.

### SM-D: Reversals and corrections (CONCEPTUAL)

A reversal is a NEW transfer in the opposite direction that references the original; the original rows are never updated (the triggers would refuse). Expand: `ALTER TABLE transfers ADD COLUMN reverses_transfer_id uuid REFERENCES transfers (id)` (nullable) and `CREATE UNIQUE INDEX CONCURRENTLY transfers_one_reversal ON transfers (reverses_transfer_id) WHERE reverses_transfer_id IS NOT NULL`, so one transfer is reversed at most once even under a race. The reversal needs its own idempotency key and runs through the same engine and the same invariants; insufficient funds on the account being debited back is a business question (a negative balance is forbidden by INV-NONNEG, so the reversal can fail with 422 `insufficient_funds` and needs a policy).

### SM-E: Scope the idempotency key per client (CONCEPTUAL)

The current unique constraint `transfers_idempotency_key_key` makes a key global. A multi-tenant API needs `UNIQUE (tenant_id, idempotency_key)`. The engine recognises an idempotency race by the constraint NAME, so: expand by adding `tenant_id` (default a constant) and a second unique constraint with a NEW name (`transfers_tenant_idempotency_key`); release code that recognises BOTH names; only then drop the old constraint; the contract step must not precede the code release, otherwise a unique violation on an unknown constraint name is treated as an unexpected error instead of a replay (a customer-visible 500 with the money already committed once). Key reuse with a different payload (422 `idempotency_key_reused`) must keep working: re-run scenario coverage for it ([09-SCENARIOS.md](09-SCENARIOS.md)).

### SM-F: Ledger partitioning (CONCEPTUAL)

See P-A: the schema side is a new partitioned table plus a rename cut-over, not an `ALTER TABLE ... PARTITION BY` (which does not exist for an existing table).

## 9. Phased rollout (CONCEPTUAL for traffic routing; the lab analogue is RUNNABLE)

| Phase | Description | Gate to the next phase (ASSUMPTION) | Lab analogue |
|---|---|---|---|
| 0 Baseline | record R1 .. R10, p99 and failure counters from `GET /admin/stats` | invariants clean | drill D2, D3 |
| 1 Expand | additive DDL only; old code unchanged | R1 .. R5 clean; no 5xx increase; no `lockTimeouts` | drill D5 .. D7 |
| 2 Write path | deploy code that writes the new structure (dual-write) | write-path error rate unchanged | CONCEPTUAL (the default plays the writer in the drill) |
| 3 Backfill and validate | batches, then `VALIDATE` | zero NULL rows; validation succeeds | drill D11 .. D13 |
| 4 Shadow read | compare old and new reads in the background | zero mismatches over the agreed window | CONCEPTUAL |
| 5 Switch reads | route reads to the new structure for a small share, then all | error budget not burning faster than agreed ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), SLOs and error budget) | CONCEPTUAL |
| 6 Contract | drop the old structure after the rollback window | the window passed with clean reconciliation | drill D17 |

```mermaid
flowchart LR
    P0["Phase 0 baseline"] --> P1["Phase 1 expand"] --> P2["Phase 2 dual-write"] --> P3["Phase 3 backfill and validate"] --> P4["Phase 4 shadow read"] --> P5["Phase 5 switch reads"] --> P6["Phase 6 contract"]
    P1 -. "reconcile fails: roll back" .-> P0
    P3 -. "validation fails: stop, fix data" .-> P2
    P5 -. "errors rise: switch reads back" .-> P4
```

## 10. Rollback matrix

| Change | How to roll back | Data loss | Duration (ILLUSTRATIVE) | Notes |
|---|---|---|---|---|
| Add nullable column | `ALTER TABLE accounts DROP COLUMN risk_tier` (drops its default, index and constraints with it) | the column's values only | milliseconds, brief ACCESS EXCLUSIVE lock | do it before any code reads the column |
| Add column default | `ALTER COLUMN ... DROP DEFAULT` | none | milliseconds | rows already filled keep their value |
| Backfill | set back to NULL in batches | the backfilled values | proportional to rows | only valid while the column is nullable |
| `NOT VALID` or validated CHECK | `DROP CONSTRAINT` | none | milliseconds | |
| `SET NOT NULL` | `ALTER COLUMN ... DROP NOT NULL` | none | milliseconds | do this FIRST when old writers start failing (hazard H2) |
| Index created concurrently | `DROP INDEX CONCURRENTLY` | none | seconds | an INVALID index must be dropped before a retry |
| Partitioning cut-over | rename back inside a short lock; fix the sequence ownership and value; copy rows written to the new table back to the old one | none if the tail is copied back; a gap in `id` is harmless | minutes | possible only while `ledger_entries_old` exists |
| Projection rebuild | restore `accounts` from a backup taken before the rebuild | the repair | depends on the backup | the ledger was not touched; take the backup first |
| Flyway adoption | stop Flyway, restore `spring.sql.init.mode=always` | none | restart | the history table can stay |
| New idempotency key constraint | drop the new constraint, keep the old one | none | milliseconds | only while the old one still exists |
| Outbox | stop the relay, drop the table | undelivered events | minutes | consumers that already received events need deduplication |
| Adapter switch (jdbc, jpa) | restart with `--persistence jdbc` | none | restart | the tables are shared |
| Adapter switch to Mongo (UNVERIFIED) | restart with `--persistence jdbc` | the Mongo data is not copied to PostgreSQL | restart | there is no migration between the stores |
| A bad ledger line | NO rollback: add a compensating transfer (SM-D) | none | one transfer | the triggers refuse UPDATE and DELETE by design |
| Container volume reset | not reversible | everything in the project's volumes | `bash scripts/reset.sh --yes` is DESTRUCTIVE and opt-in | removes `.run/` including generated credentials |

## 11. Risks

| ID | Risk | Likelihood and impact | Mitigation |
|---|---|---|---|
| RK-01 | `schema.sql` and migrated databases drift (a column added to the file never reaches an existing database) | HIGH, medium | compare R9 of a fresh and a migrated database; adopt Flyway (P-D) before the first alter |
| RK-02 | DDL queues behind a long reader and blocks all transfers behind it (a pending ACCESS EXCLUSIVE lock blocks new readers and writers) | medium, high | `SET lock_timeout` on every DDL; hazard H1 shows it |
| RK-03 | `SET NOT NULL` or a new NOT NULL column breaks an unchanged writer (500 on account creation, a failed fixture reset) | HIGH if unplanned, medium | default first, release writers, then constrain; hazard H2 |
| RK-04 | A migration edits ledger history with UPDATE or DELETE | low (blocked), high | the append-only triggers; compensate instead |
| RK-05 | Backfill batches lengthen lock holds on hot accounts and raise p99 | medium, medium | small batches, off-peak, `lock_timeout`, pauses |
| RK-06 | Partitioning silently weakens `UNIQUE (transfer_id, direction)` | HIGH if range-partitioned, high | R3 as an alert; document the decision in an ADR |
| RK-07 | Sequence ownership lost after a rename, dropping `ledger_entries_id_seq` with the old table | medium, high | `ALTER SEQUENCE ... OWNED BY` and `setval` in the cut-over |
| RK-08 | A repair of the projection hides the cause of a divergence | medium, high | incident first, then rebuild; record before and after |
| RK-09 | An unknown unique-constraint name makes an idempotent replay look like a failure | medium, high | recognise both names during SM-E |
| RK-10 | Reconciliation under load reports false failures (several statements, or several queries compared, read different moments) | medium, low | treat a cross-statement difference as a sample; confirm on a quiescent database |
| RK-11 | A migration holds a connection and starves the pool | low in the lab, medium | budget migration connections in the headroom of the connection budget |
| RK-12 | The Mongo variant is mistaken for a migration target | low, medium | UNVERIFIED, no data path between stores; see ADR-011 |
| RK-13 | Credentials or tokens leak through migration commands (a password on a command line, a token in a log) | low, high | the scripts pass secrets by environment or stdin only; never write a password into a migration file or a drill command ([12-SECURITY.md](12-SECURITY.md)) |

## 12. Migration drill M-01: expand and contract on the live `accounts` table with money moving, with reconciliation and rollback

Status: RUNNABLE on the Mac, NOT EXECUTED. Built only from existing scripts and classes: `scripts/start.sh`, `scripts/health.sh`, `scripts/seed.sh`, `scripts/db.sh` (`psql`, `invariants`), `scripts/stop.sh`, `scripts/lib.sh` (the helpers `result_file` and `run_client`, used through `bash -c`), `lab/TransferClient`, and plain `curl` and `diff` (the checksums are computed in SQL). No new script, no new Java class and no change to `schema.sql` is involved. The DDL is given to `psql` with `db.sh psql -- -c ...`. No step is marked executed and no output below is observed.

What it migrates: the table `accounts` of the schema `pocketbank` gains `risk_tier text` by the pattern of SM-A. The application is the unchanged default (JDBC, no lab mode). Transfers run before, during and after the DDL; reconciliation runs at every checkpoint; the final steps roll the change back and compare the table's shape and the unchanged columns with the state before.

Part labels:

| Part | Content | Label |
|---|---|---|
| A | steps D1 to D19 | RUNNABLE |
| B | optional hazards H1 (DDL queued behind a long reader) and H2 (premature NOT NULL breaks the unchanged writer) | RUNNABLE, optional |
| C | releasing code that writes or reads `risk_tier`, dual-write, shadow reads, canary routing | CONCEPTUAL (sections 6, 8 and 9); in the drill a column default plays the unchanged writer's role |

Safety: loopback only, bounded load (a few hundred transfers per batch), fictional accounts, no secret on a command line (the admin token is read from `.run/admin-token` by `seed.sh` and sent through curl's standard input; the database password stays inside the container). The files the drill writes are only inside `.run/results` (created by `result_file`). The database changes are confined to one nullable column, one default, one index, one CHECK and one NOT NULL on `accounts`, all removed in D17, and the data of the fixture is reset in D18. Do not run it next to a scenario or a test run (they use the same schema or database) and never against a database you care about. Run all commands in ONE terminal so shell functions and variables persist. `.run/` holds credentials: it stays on the machine and is removed only by the DESTRUCTIVE `bash scripts/reset.sh --yes`, which is NOT part of the drill.

Prerequisites: Java 21 on `PATH`, Docker with the Compose plugin running, ports 20301 and 20302 free, nothing else started. `bash scripts/start.sh` starts the database container itself. Working directory `week-03`. Timing (ESTIMATE): each `db.sh` call is a `docker compose exec`, about a second; the drill takes a few minutes by hand.

### 12.1 Steps

D1 (RUNNABLE). Start the application in its default mode and check health.

```bash
bash scripts/start.sh
bash scripts/health.sh
```

Expected (PREDICTED): the `effective ...` lines of `start.sh`, a ready log line, then a healthy answer. The first start may compile the sources.

D2 (RUNNABLE). Define helpers, seed the standard fixture, and record the reference state: invariants, reconciliation, the shape of `accounts`, its constraint names and an ordered checksum of the columns the migration must not touch.

```bash
B=http://127.0.0.1:20301
sql()    { bash scripts/db.sh psql -- -At -c "$1"; }
client() { bash -c '. scripts/lib.sh; run_client "$@"' client "$@"; }
rf()     { bash -c '. scripts/lib.sh; result_file "$1"' rf "$1"; }
COLS="SELECT column_name || ':' || data_type || ':' || is_nullable FROM information_schema.columns WHERE table_schema = 'pocketbank' AND table_name = 'accounts' ORDER BY ordinal_position"
CONS="SELECT conname FROM pg_constraint WHERE conrelid = 'pocketbank.accounts'::regclass ORDER BY conname"
SUMQ="SELECT md5(string_agg(id || ':' || holder || ':' || opening_minor, ',' ORDER BY id)) FROM accounts"
BEFORE="$(rf m01-before)"
COLS_BEFORE="$(rf m01-columns-before)"
CONS_BEFORE="$(rf m01-constraints-before)"
bash scripts/seed.sh --accounts 2 --balance 1000000
bash scripts/db.sh invariants | tee "$BEFORE"
curl -sS "$B/audit/reconciliation" | tee -a "$BEFORE"
sql "$COLS" > "$COLS_BEFORE"
sql "$CONS" > "$CONS_BEFORE"
sql "$SUMQ" | tee -a "$BEFORE"
cat "$COLS_BEFORE" "$CONS_BEFORE"
```

Expected (PREDICTED): `inv_total_ok=true`, `inv_ledger_ok=true`, `inv_paired_ok=true`, `inv_nonneg_ok=true`; reconciliation `ok:true` with a total of 2000000; seven columns (`id:text:NO`, `holder:text:NO`, `currency:text:NO`, `balance_minor:bigint:NO`, `opening_minor:bigint:NO`, `version:bigint:NO`, `updated_at:timestamp with time zone:NO`); five constraints (`accounts_balance_minor_check`, `accounts_currency_check`, `accounts_id_check`, `accounts_opening_minor_check`, `accounts_pkey`); one md5 line. Automatic constraint names are PostgreSQL's naming convention (verify on the Mac).

D3 (RUNNABLE). Phase 0: money moves before any change. The client tallies the outcomes and checks the total.

```bash
client --transfers 100 --concurrency 10 --mode mixed --expected-total 2000000 | tee -a "$BEFORE"
bash scripts/db.sh invariants
```

Expected (PREDICTED): `total_ok=true`, most or all of the 100 transfers committed (50000 minor units each between accounts holding 1000000), invariants all true.

D4 (RUNNABLE). Start background traffic that continues through the DDL phase. Each batch is bounded (300 transfers, 10 threads); six batches run one after another; the output goes to a results file.

```bash
LOADLOG="$(rf m01-traffic)"
( for i in 1 2 3 4 5 6; do client --transfers 300 --concurrency 10 --mode mixed --expected-total 2000000; done ) > "$LOADLOG" 2>&1 &
LOAD_PID=$!
echo "traffic pid $LOAD_PID, DDL phase starts $(date +%T)"
```

The table is tiny and the DDL takes milliseconds, so the DDL may or may not overlap a batch; the drill demonstrates correctness of the sequence, not a measurement of DDL impact under load.

D5 (RUNNABLE). Expand: add the nullable column under a lock timeout. Metadata only; the unchanged application keeps working.

```bash
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'; ALTER TABLE accounts ADD COLUMN IF NOT EXISTS risk_tier text"
sql "$COLS"
```

Expected (PREDICTED): the command succeeds; eight columns, the last `risk_tier:text:YES`. If it fails with a lock timeout (SQLSTATE 55P03), something held a long lock: wait and retry (this is the safe failure, risk RK-02).

D6 (RUNNABLE). Expand, the writer side: a constant default so the UNCHANGED application, whose account insert does not name the column, produces valid rows. Existing rows keep NULL.

```bash
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'; ALTER TABLE accounts ALTER COLUMN risk_tier SET DEFAULT 'STANDARD'"
sql "SELECT id, coalesce(risk_tier, '<null>') FROM accounts ORDER BY id"
```

Expected (PREDICTED): `ACC-A|<null>` and `ACC-B|<null>`.

D7 (RUNNABLE). Wait for the background traffic, then check what the unchanged code did through the migration and reconcile.

```bash
wait "$LOAD_PID"
grep -E "total_ok|committed|try_again|insufficient" "$LOADLOG"
bash scripts/db.sh invariants
curl -sS "$B/audit/reconciliation"
```

Expected (PREDICTED): every batch prints `total_ok=true`; invariants all true; reconciliation `ok:true`. A few `try_again` outcomes are acceptable (they mean the money did NOT move); any `total_ok=false` or failing invariant stops the drill: that would be a finding, not an expected result.

D8 (RUNNABLE). Restart compatibility: `schema.sql` runs at start and must leave the expanded table alone (every statement is `IF NOT EXISTS`). Stop, start, and check that the column survived.

```bash
bash scripts/stop.sh
bash scripts/start.sh
bash scripts/health.sh
sql "$COLS"
```

Expected (PREDICTED): healthy start; the eight columns unchanged. This is the practical proof that an initialiser which never alters tables tolerates an expanded schema, and the proof of risk RK-01 in reverse: the file would NOT have added the column to a fresh database.

D9 (RUNNABLE). A new account created by the unchanged writer receives the default (the fixture upsert names its columns and does not know the column). The fixture reset also truncates the ledger, so this step resets the money fixture.

```bash
bash scripts/seed.sh --accounts 3 --balance 1000000
sql "SELECT id, coalesce(risk_tier, '<null>') FROM accounts ORDER BY id"
```

Expected (PREDICTED): `ACC-A|<null>`, `ACC-B|<null>` (the existing rows are updated by the upsert but the upsert does not set the column) and `ACC-C|STANDARD`. If ACC-A and ACC-B show `STANDARD`, the upsert path touched the column: record that as a doubt (UNVERIFIED which statement the engine uses for existing rows).

D10 (RUNNABLE). Reconcile with three accounts (total 3000000).

```bash
bash scripts/db.sh invariants
curl -sS "$B/audit/reconciliation"
client --transfers 100 --concurrency 10 --mode random-pairs --accounts 3 --expected-total 3000000
```

Expected (PREDICTED): all invariants true; reconciliation total 3000000; `total_ok=true`.

D11 (RUNNABLE). Backfill in batches until a batch updates zero rows.

```bash
n=1
while [ "$n" -gt 0 ]; do
  n="$(sql "WITH b AS (UPDATE accounts SET risk_tier = 'STANDARD' WHERE id IN (SELECT id FROM accounts WHERE risk_tier IS NULL ORDER BY id LIMIT 1000) RETURNING 1) SELECT count(*) FROM b")"
  case "$n" in ''|*[!0-9]*) echo "unexpected answer: $n"; break ;; esac
  echo "batch updated $n"
done
sql "SELECT count(*) FROM accounts WHERE risk_tier IS NULL"
```

Expected (PREDICTED): `batch updated 2`, `batch updated 0`, then `0` NULL rows. The backfill does not change `balance_minor` or `version`.

D12 (RUNNABLE). Index and constraint without blocking writers. The index is created concurrently (a single statement, because it cannot run in a transaction); the CHECK is added `NOT VALID` and then validated.

```bash
bash scripts/db.sh psql -- -c "CREATE INDEX CONCURRENTLY IF NOT EXISTS accounts_risk_tier_idx ON accounts (risk_tier)"
sql "SELECT indisvalid FROM pg_index WHERE indexrelid = 'pocketbank.accounts_risk_tier_idx'::regclass"
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'; ALTER TABLE accounts ADD CONSTRAINT accounts_risk_tier_chk CHECK (risk_tier IN ('STANDARD', 'ELEVATED')) NOT VALID"
bash scripts/db.sh psql -- -c "ALTER TABLE accounts VALIDATE CONSTRAINT accounts_risk_tier_chk"
sql "SELECT conname, convalidated FROM pg_constraint WHERE conname = 'accounts_risk_tier_chk'"
```

Expected (PREDICTED): `t` for `indisvalid`; the constraint listed with `convalidated` equal to `t` after validation. If the index shows `f` (a failed concurrent build), drop it with `DROP INDEX CONCURRENTLY accounts_risk_tier_idx` and retry.

D13 (RUNNABLE). Contract: with a default, no NULL rows and a validated CHECK, set NOT NULL. The unchanged writer keeps working because of the default.

```bash
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'; ALTER TABLE accounts ALTER COLUMN risk_tier SET NOT NULL"
sql "$COLS"
```

Expected (PREDICTED): success; `risk_tier:text:NO`.

D14 (RUNNABLE). Verify the unchanged application after the contract: creating a fourth account must still work, and the invariants must hold.

```bash
bash scripts/seed.sh --accounts 4 --balance 1000000
sql "SELECT id, risk_tier FROM accounts ORDER BY id"
client --transfers 100 --concurrency 10 --mode random-pairs --accounts 4 --expected-total 4000000
bash scripts/db.sh invariants
```

Expected (PREDICTED): `ACC-D|STANDARD`, `total_ok=true`, invariants true.

D15 (RUNNABLE, optional hazard H2). Premature contract: remove the default while NOT NULL is set, so the unchanged writer breaks. The fixture reset runs in ONE transaction, so a failure rolls back and leaves the previous fixture as it was.

```bash
bash scripts/db.sh psql -- -c "ALTER TABLE accounts ALTER COLUMN risk_tier DROP DEFAULT"
bash scripts/seed.sh --accounts 5 --balance 1000000
```

Expected (PREDICTED): `seed.sh` exits non-zero because inserting ACC-E violates NOT NULL (SQLSTATE 23502); the HTTP status and error code the server returns for it are UNVERIFIED (probably 500 `internal_error`; verify on the Mac and record it). Restore the default before continuing:

```bash
bash scripts/db.sh psql -- -c "ALTER TABLE accounts ALTER COLUMN risk_tier SET DEFAULT 'STANDARD'"
bash scripts/db.sh invariants
```

Expected (PREDICTED): invariants still true (the failed reset rolled back). Lesson: the order is default, backfill, validate, release writers, and only then NOT NULL; the rollback of a failing contract is `DROP NOT NULL`, not a code change.

D16 (RUNNABLE, optional hazard H1). A DDL queued behind a long reader. Use two terminals in the week-03 directory. Terminal 2 holds a lock on `accounts` for about 10 seconds: a multi-statement `-c` string runs as one implicit transaction, so the lock lasts until the sleep ends.

```bash
# terminal 2
bash scripts/db.sh psql -- -c "SELECT count(*) FROM accounts; SELECT pg_sleep(10)"
```

```bash
# terminal 1, within the 10 seconds
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'; ALTER TABLE accounts ADD COLUMN IF NOT EXISTS risk_note text"
```

Expected (PREDICTED): the DDL fails after about 2 seconds with a lock timeout (55P03) and no column is added. Without `lock_timeout` the DDL would wait for the reader, and every transfer that arrived in the meantime would queue behind the waiting DDL (PostgreSQL queues new lock requests behind a waiting ACCESS EXCLUSIVE request; verify on the Mac) and exhaust the pool; `lock_timeout` bounds the damage. Check that `risk_note` does not exist:

```bash
sql "SELECT count(*) FROM information_schema.columns WHERE table_schema = 'pocketbank' AND table_name = 'accounts' AND column_name = 'risk_note'"
```

Expected (PREDICTED): `0`.

D17 (RUNNABLE). Roll back the whole change. Dropping the column removes its default, NOT NULL, index and CHECK with it. Then compare the shape and the constraint list with the references of D2.

```bash
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'; ALTER TABLE accounts DROP COLUMN IF EXISTS risk_tier"
COLS_AFTER="$(rf m01-columns-after)"
CONS_AFTER="$(rf m01-constraints-after)"
sql "$COLS" > "$COLS_AFTER"
sql "$CONS" > "$CONS_AFTER"
diff "$COLS_BEFORE" "$COLS_AFTER" && echo "columns identical"
diff "$CONS_BEFORE" "$CONS_AFTER" && echo "constraints identical"
```

Expected (PREDICTED): both `diff` commands print nothing and the two confirmation lines appear. If the constraint list differs only by an automatic name, record it.

D18 (RUNNABLE). Restore the standard fixture, then compare the unchanged columns and the invariants with the baseline of D2.

```bash
bash scripts/seed.sh --accounts 2 --balance 1000000
AFTER="$(rf m01-after)"
bash scripts/db.sh invariants | tee "$AFTER"
curl -sS "$B/audit/reconciliation" | tee -a "$AFTER"
sql "$SUMQ" | tee -a "$AFTER"
sql "SELECT (SELECT count(*) FROM accounts) AS accounts, (SELECT count(*) FROM transfers) AS transfers, (SELECT count(*) FROM ledger_entries) AS ledger_entries"
```

Expected (PREDICTED): invariants all true; reconciliation total 2000000; the md5 line equal to the one in `$BEFORE` (same ids, holders and opening balances); counts `2`, `0`, `0` after the reset. The ledger and transfers of the earlier steps were removed by the fixture reset, which is why a before and after comparison of transfer counts is not meaningful in this drill.

D19 (RUNNABLE). Stop the application. The database container keeps running.

```bash
bash scripts/stop.sh
```

Expected (PREDICTED): a line saying the application stopped. Stopping the database as well is optional (`bash scripts/stop.sh --with-db`; the volumes are kept). Do NOT run `bash scripts/reset.sh --yes` unless you want to remove this project's containers, volumes and `.run/`.

### 12.2 Validation checklist (blank results)

| Step | Check | PREDICTED | Result | Status |
|---|---|---|---|---|
| D2 | seven columns, five constraints, invariants true, total 2000000 | yes |  | NOT EXECUTED |
| D3 | `total_ok=true` before the change | yes |  | NOT EXECUTED |
| D5 | `ALTER TABLE` accepted, eight columns, `risk_tier` nullable | yes |  | NOT EXECUTED |
| D6 | existing rows NULL, default `STANDARD` set | yes |  | NOT EXECUTED |
| D7 | every traffic batch `total_ok=true`; invariants true | yes |  | NOT EXECUTED |
| D8 | restart succeeds, eight columns | yes |  | NOT EXECUTED |
| D9 | new account `STANDARD`, existing NULL | yes |  | NOT EXECUTED |
| D10 | total 3000000, `total_ok=true` | yes |  | NOT EXECUTED |
| D11 | `batch updated 2`, `batch updated 0`, zero NULL rows | yes |  | NOT EXECUTED |
| D12 | index valid, CHECK validated | yes |  | NOT EXECUTED |
| D13 | NOT NULL set | yes |  | NOT EXECUTED |
| D14 | fourth account created with the default; total 4000000 | yes |  | NOT EXECUTED |
| D15 (H2) | reset fails with 23502 and rolls back; default restored | yes |  | NOT EXECUTED |
| D16 (H1) | DDL fails with 55P03 after about 2 s | yes |  | NOT EXECUTED |
| D17 | columns and constraints identical to D2 | yes |  | NOT EXECUTED |
| D18 | md5 equal to D2; invariants true; total 2000000 | yes |  | NOT EXECUTED |

### 12.3 What the drill does and does not prove

| It shows (if the predictions hold) | It does not show |
|---|---|
| additive DDL with a lock timeout does not disturb an unchanged application that moves money | behaviour with a long reader or a large table (H1 is a demonstration with a 10 s reader; a production table with a big backfill needs the lock-queue alarm) |
| a default is what keeps the unchanged writer valid while the contract step is made | a new code release that reads or writes the column (CONCEPTUAL) |
| `NOT VALID` plus `VALIDATE`, `CREATE INDEX CONCURRENTLY` and `SET NOT NULL` succeed on a live table | the cost of `VALIDATE` and the index build on millions of rows (the table has a handful of rows) |
| a premature NOT NULL turns account creation into an error while the ledger invariants are preserved | the exact HTTP answer for that failure (UNVERIFIED) |
| the rollback restores the shape and the unchanged data exactly | a restore from backup (none exists), or a rollback of a partition cut-over |
| reconciliation R1 .. R5 and `db.sh invariants` hold at every checkpoint | continuous reconciliation under production load |

Local limits for every conclusion: one machine, a tiny table (DDL is instantaneous and `VALIDATE` scans nothing of note), Docker Desktop's virtual disk and port forwarding, PostgreSQL 16 lock behaviour to verify on the Mac (checks C-02, C-09 and C-11 in [17-VERIFICATION.md](17-VERIFICATION.md) cover the database image, `db.sh psql` and the append-only trigger; the drill itself adds no check ID), and traffic bounded by design ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), the sections on local labs).

## 13. Evolution decisions and where they are defended

| Decision | Defended in |
|---|---|
| Java 21 and Spring Boot 4 with MVC: a major upgrade is a planned path (P-I) | [adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) |
| Real PostgreSQL, not H2: migrations behave like production only on the real engine | [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md) |
| Money as integer minor units: a type change is never an in-place migration | [adr/ADR-003-money-as-integer-minor-units.md](adr/ADR-003-money-as-integer-minor-units.md) |
| Immutable ledger with a balance projection: corrections are compensating entries, the projection can be rebuilt | [adr/ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md) |
| Conditional UPDATE and ordered locks by default: the write rule moves with any change to locking | [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md) |
| Optimistic versus pessimistic locking: the hot-account path (P-B) revisits it | [adr/ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md) |
| Isolation level and retry: unchanged by schema changes, to be re-measured after a major version | [adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md) |
| Deadlock avoidance and bounded retry: a partitioned or sharded design keeps ordered locking | [adr/ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md) |
| Idempotency key with a unique constraint: SM-E changes its scope without losing replays | [adr/ADR-009-idempotency-key-with-unique-constraint.md](adr/ADR-009-idempotency-key-with-unique-constraint.md) |
| JDBC primary, JPA comparison: the adapter switch (P-H) and entity mapping risks | [adr/ADR-010-jdbc-primary-jpa-comparison-variant.md](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md) |
| MongoDB replica-set variant (UNVERIFIED): no data path between stores, not a migration target | [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md) |
| Reconciliation as a first-class audit: R1 .. R10 and the incremental form at scale | [adr/ADR-012-reconciliation-as-a-first-class-audit.md](adr/ADR-012-reconciliation-as-a-first-class-audit.md) |
| Compose PostgreSQL with tests against it: rehearsals run against the real engine | [adr/ADR-013-compose-postgresql-with-tests-against-it.md](adr/ADR-013-compose-postgresql-with-tests-against-it.md) |
| Loopback, token-protected admin and lab endpoints: the fixture reset in the drill needs the token read from `.run/` | [adr/ADR-014-loopback-token-admin-and-lab-endpoints.md](adr/ADR-014-loopback-token-admin-and-lab-endpoints.md) |
| Per-run random credentials: no migration command carries a secret | [adr/ADR-015-per-run-random-credentials.md](adr/ADR-015-per-run-random-credentials.md) |
| `schema.sql` initialisation versus Flyway: the point at which P-D becomes necessary | [adr/ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) |
