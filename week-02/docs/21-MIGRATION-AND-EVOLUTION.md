# 21 - Migration and evolution (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Nothing here was compiled or run. Numbers are ASSUMPTION, ILLUSTRATIVE or PREDICTED. Parts are labelled by how real they are:

| Label | Meaning |
|---|---|
| RUNNABLE | Built only from scripts and classes that exist in `week-02` (`start.sh`, `seed.sh`, `stop.sh`, `health.sh`, `load.sh`, `db.sh`, `FlashSaleClient`, `LoadGenerator`, `reset.sh`) and plain shell tools; can be copied and run on the Mac; still NOT EXECUTED at generation time, so no result exists |
| CONCEPTUAL | Describes a step for which no script, code or infrastructure exists in Week 02 (a Flyway or Liquibase dependency, a payments table, a second replica, a pooler, a deployment pipeline); cannot be run here; stated for reasoning only |

No part of this document is "executed". The word RUNNABLE means "runnable on the Mac", never "was run". Commands that depend on macOS, Docker Desktop, PostgreSQL 16 behaviour (lock levels, `ALTER TABLE` rewrite rules), JDK output or Spring Boot 4 / Spring 7 / Jackson 3 behaviour are marked "verify on the Mac".

Working directory for commands: `week-02`. The parent folder name of the repository contains a space; quote any absolute path. Ports: app 20201, PostgreSQL 20202, flawed baseline instance 20203, all on 127.0.0.1; Compose project `phonerush-w02`. No secret is placed on a command line: `db.sh psql` runs `psql` inside the database container and takes the password from the container's own environment.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20, known defects in section 8), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

## 1. Purpose and scope

Week 02 is a laboratory, so "migration" here means four things: (1) how the laboratory changes when a platform component changes (JDK, Spring Boot, thread model, pool size, admission mode); (2) how the PostgreSQL schema would evolve without downtime and without breaking INV-STOCK (the expand-contract pattern applied to the five schema changes the project is most likely to need); (3) how the design would evolve if PhoneRush became a real service (replicas, a pooler, high availability, a payments table, a migration tool); and (4) how to prove a change is safe before and after, using only what exists. This is the first week with a database, so the data being migrated is real rows under real constraints; the invariant that must survive every step is INV-STOCK: `available + sum(qty of RESERVED) + sum(qty of CONFIRMED) = total` and `0 <= available <= total`.

Schema facts that shape every path below (read from `db/schema.sql` and the repositories):

- `schema.sql` is executed at every start (`spring.sql.init.mode=always`) and every statement is `CREATE TABLE IF NOT EXISTS` or `CREATE INDEX IF NOT EXISTS`. It therefore creates missing objects but never alters an existing table: a new column added to `schema.sql` does not appear in a database that already has the table. Schema changes on existing data need an explicit `ALTER` outside it.
- The code uses explicit column lists in every `SELECT` and `INSERT` (`ReservationRepository.COLUMNS`), so an added nullable column or a column with a default is invisible to the current code; an added `NOT NULL` column without a default breaks every insert.
- Status values are string literals in four places: the `CHECK (status IN ('RESERVED','CONFIRMED','EXPIRED'))`, the partial unique index predicate, the expiry index predicate, and the SQL of the guarded UPDATEs; plus the Java enum, whose `ReservationStatus.valueOf` throws on an unknown value.
- INV-STOCK is implemented in three places that must change together: `scripts/db.sh invariants`, `InventoryRepository.view` (the `reconciled` flag of `GET /inventory/{sku}`) and `StockView`.
- There are three schemas in one database (`phonerush`, `baseline`, `phonerush_test`) owned by the role `phonerush_app`, which is not a superuser and can run DDL on its own schemas.

## 2. Evolution map

```mermaid
flowchart LR
    S0["Stage 0: lab, one JVM, one PostgreSQL container"] --> S1["Stage 1: single node, tuned pool and lanes"]
    S1 --> S2["Stage 2: replicas behind a balancer, connection budget"]
    S2 --> S3["Stage 3: pooler, read replica, cache, stock buckets"]
    S3 --> S4["Stage 4: shards, waiting room, edge cache"]
    S0 -. "paths P-A, P-B, P-C" .-> PL["Platform: JDK, Boot, thread model, pool, admission"]
    S0 -. "paths SM-A .. SM-D" .-> SC["Schema: expand and contract on live data"]
    S0 -. "path SM-E" .-> MT["Tooling: schema.sql to Flyway or Liquibase"]
    S2 -. "paths P-D, P-E" .-> CB["Connections: replicas x pool, then PgBouncer"]
    S3 -. "path P-F" .-> HA["High availability: standby, point-in-time recovery"]
```

Stage definitions, ceilings and triggers are in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) sections 7 and 8; containers and orchestration arrive in Week 17 (ADR-012), cloud equivalents in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md).

## 3. Triggers: when to change architecture or technology

All thresholds are ASSUMPTIONS to be replaced by measured values; the "evidence" column names what can be measured with the existing tools.

| ID | Trigger (measured) | Threshold | Evidence available in Week 02 | Action | Path | ADR |
|---|---|---|---|---|---|---|
| T1 | pool `pending` above 0 while database CPU and lock waits are low | for more than 5 s at the planned peak | `GET /admin/stats` pool gauges, `bash scripts/db.sh activity`, CMP-03 | resize the pool within the connection budget, or shorten the transaction first | P-C | 008 |
| T2 | replicas x pool above the application budget (85 of 100 with the assumptions of 19 section 5) | any planned replica count that breaks the rolling-update line | arithmetic of 19 section 5; `db.sh activity` for `app_connections` | smaller pool per replica, then a pooler | P-D, P-E | 008 |
| T3 | hot-row demand above 80 percent of the row ceiling | checkouts per second on one SKU above 0.8 x (1 / lock hold) | S02-01 with more shoppers, `db.sh locks`, `db.sh plan` | admission before the lock, stock buckets, waiting room (Week 15) | CONCEPTUAL | 003, 010 |
| T4 | a business rule needs several rows or SKUs (bundles, multi-line carts, quantity above 2) | any | design | split the cart, change the stock decision to locking or optimistic concurrency | SM-C | 003, 005 |
| T5 | real payments: refunds, audit, reconciliation with a provider | any | design (no payments table, 17 section 8 item 31) | payments table | SM-D | 015 |
| T6 | a new reservation lifecycle state (cancelled by the shopper, payment pending) | any | design | new status with an extended invariant | SM-B | 004, 006 |
| T7 | more than one environment, one author, or a deployment beyond the lab | any | design | Flyway or Liquibase, migrations as a separate step | SM-E | 016 |
| T8 | expiry backlog: due reservations older than 60 s at the planned peak | any, with the default batch of 50 per second | `POST /admin/expire`, `db.sh psql` overdue query (section 6) | larger batch or a loop until empty (19 section 12.3) | P-C | 006 |
| T9 | table growth: no deletion of expired or confirmed rows | retention need, or `reservations` above about 50 million rows (ESTIMATE) | `pg_total_relation_size` query of 19 section 6.3 | archival, partitioning by `created_at` | CONCEPTUAL | 016 |
| T10 | replicas with clocks that disagree about expiry | skew above a fraction of the TTL | none in the lab (single JVM); 17 section 8 item 27 | take time from the database (`now()` in the guarded UPDATEs) or bound the skew by time sync | CONCEPTUAL | 006 |
| T11 | `jdk.VirtualThreadPinned` events on a hot path under `--vthreads`, or p99 rising with idle CPU | any | CMP-05, JFR | stay on platform threads, replace the monitor, or move to a JDK without monitor pinning | P-B | 009 |
| T12 | vendor support for the JDK or Spring Boot line ends, a security fix, or check C-01 fails | calendar and advisories | none (external) | upgrade, or fall back to Boot 3.5.x | P-A | 001 |
| T13 | availability objective of 99.9 percent, or an RPO shorter than the last backup | any | 19 section 9 | standby and point-in-time recovery | P-F | 012 |
| T14 | any exposure beyond loopback, more than one administrator, audit needs | any | design | identity provider, remove lab endpoints, TLS | see [12-SECURITY.md](12-SECURITY.md) | 013, 014 |

## 4. Compatibility rules

A migration is safe when the behaviour contract does not change or changes additively. These elements are the contract of Week 02; scenarios, tests and scripts read several of them by name.

| Element | Defined in | Compatible change | Breaking change | Verified by |
|---|---|---|---|---|
| Error body `{"status","error","message"}` | `ApiError`, `ApiExceptionHandler` | new `error` code values | rename fields; change the HTTP status of an existing condition (400, 402, 404, 409, 422, 503, 504 are asserted) | `PhoneRushApiTest`, scenarios |
| Error codes: `out_of_stock`, `already_reserved`, `idempotency_key_reused`, `cart_empty`, `admission_rejected`, `db_busy`, `deadline_exceeded`, `invalid_request`, `unknown_sku`, `reservation_expired`, `payment_declined`, `lab_only`, `admin_disabled` | controllers, services | add a code | rename or remove (scenarios read `out_of_stock`, `admission_rejected`, `db_busy`, `deadline_exceeded`) | S02-01 .. S02-10 |
| Reservation JSON: `reservationId`, `shopperId`, `sku`, `qty`, `status`, `expiresAt`, `paymentRef`, `replayed` | `ReservationResponse` | new optional field | rename, change `replayed` semantics, change status values | `FlashSaleClient` regular expressions, tests |
| `GET /inventory/{sku}`: `total`, `available`, `reserved`, `confirmed`, `reconciled` | `StockView` | new field | change the invariant behind `reconciled` without changing `db.sh invariants` | S02-01, `FlashSaleClient --stock-check` |
| `GET /admin/stats` keys: pool `active`, `idle`, `pending`, `total`, `max`; `virtualThreads`; lane counters | `AdminController` | new key | rename (`wait_load_running` reads `active`; scenarios read `virtualThreads`) | S02-05 .. S02-09 |
| Header `Idempotency-Key`: 8 to 64 characters of `[A-Za-z0-9_-]` | `CheckoutController` | looser rule with a test | tighter rule breaks stored keys; change of key scope (today: global unique, same shopper replays, other shopper 422) | S02-02, `AtomicCheckoutTest` |
| Headers `X-Deadline-Ms` (1 to 30000), `X-Request-Id` (1 to 64 characters), `Retry-After: 1`, `X-Admin-Token` | `RequestContextFilter`, `ApiExceptionHandler`, `AdminAuth` | wider range | narrower range, different semantics | `RequestContextTest`, `AdminApiTest` |
| Reservation status values `RESERVED`, `CONFIRMED`, `EXPIRED` | schema `CHECK`, two index predicates, guarded UPDATEs, `ReservationStatus` enum | read-tolerant code first, then a wider `CHECK` | writing a new value before every reader knows it: `valueOf` throws, the API answers 500 `internal_error` | `SchemaConstraintsTest`, `ExpiryTest` |
| `stock_events.reason` values `RESERVE`, `EXPIRE`, `RESET`, `UNSAFE_RESERVE` | `CHECK` constraint, `StockEventRepository` | widen the `CHECK` before writing a new reason | write a new reason first (constraint violation, the whole transaction rolls back) | `SchemaConstraintsTest` |
| Unique constraints: `idempotency_key`, partial index `reservations_one_active_per_shopper` on `(shopper_id, sku)` where status in (`RESERVED`, `CONFIRMED`) | `schema.sql` | add an index | loosen or drop (duplicates become possible); change the predicate without rebuilding it for new statuses | `SchemaConstraintsTest`, S02-02 |
| Table and column names, explicit column lists in SQL | repositories | add a nullable column or a column with a default | drop or rename a column the code reads; add a `NOT NULL` column without a default | all repository tests |
| `schema.sql` semantics: `IF NOT EXISTS`, runs at every start | `spring.sql.init.*` | add new objects | assume it alters existing tables | C-15 |
| INV-STOCK in three places | `db.sh invariants`, `InventoryRepository.view`, `StockView` | none without changing all three together | a new quantity-holding status that only some of them count | `UnsafeCheckoutTest`, S02-03 |
| Script output keys read by scenarios: `inv_stock_ok`, `total`, `available`, `reserved`, `confirmed`, `reservations_active`, `oversold`, `schema`; `app_connections`, `active_sessions`, `pg_sleep_sessions`; `FlashSaleClient` keys (`carts_ok`, `reserved`, `out_of_stock`, `already_reserved`, `key_reused`, `rejected_503`, `deadline_504`, `other`, `distinct_reservation_ids`, `inventory_*`); `LoadGenerator` keys (`status_<code>`, `measured_seconds`, `p95_ms`, `unexpected`, `connection_errors`, `percentiles_optimistic`); mode file keys (`vthreads`, `carriers`, `reservation`, `port`) | `db.sh`, tools, `start.sh` | new keys | renamed or removed keys silently break assertions | `bash scripts/run-scenario.sh all` |
| Properties and environment names, defaults | `application.properties`, `env.example` | new property with a safe default | rename, or a default that is less safe (lab, admin token, bind address) | [07-CONFIGURATION.md](07-CONFIGURATION.md), C-19 |
| Ports 20201, 20202, 20203 on 127.0.0.1; Compose project `phonerush-w02`; volume `phonerush-w02-pgdata` | `application.properties`, `compose.yaml` | none | binding another address; renaming the volume (a new empty volume skips nothing but loses the data) | `SecureDefaultsTest`, C-08 |

Rule: JSON and SQL changes are additive only; renames require two releases with both names present. A column or status is introduced in three steps (readers first, then storage, then writers) and removed in the reverse order.

## 5. Migration paths

Each path states the change, why, steps, validation, rollback and reconciliation. All are CONCEPTUAL unless stated; the drill of section 10 is the RUNNABLE one and implements SM-A on the real schema.

### P-A: JDK or Spring Boot upgrade or downgrade (CONCEPTUAL)

- Trigger: T12. Decision: [adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md).
- Steps: change the parent version or `java.version` in `pom.xml`; update the version gate in `scripts/lib.sh` (`require_java21` insists on major 21); fix imports found at compile time; re-check the actuator metric names read by `/admin/stats` (C-05), the `jdk.VirtualThreadPinned` event (C-06), the relaxed binding of `PHONERUSH_ADMIN_TOKEN` (C-19), `JdbcClient` overloads (17 section 8 items 1 and 29) and the SQLSTATE 57014 mapping (C-12).
- Validation: `bash scripts/test.sh` (118 tests in 14 classes, PREDICTED count), `bash scripts/run-scenario.sh all`, compare with the previous results table; a JDK 24 or later invalidates the pinning premise of CMP-05 and S02-09, which is itself a result.
- Rollback: revert the POM or `PATH`; rebuild with `bash scripts/_mvn.sh -q -Dmaven.test.skip=true package` (the stale-jar warning applies).
- Reconciliation: identical test totals and an identical scenario PASS table; performance is compared only as ratios.

### P-B: Platform threads to virtual threads (RUNNABLE for the experiment, CONCEPTUAL for production)

- Trigger: T11 (inverse: Tomcat's 200 workers exhausted with idle CPU and database). Decision: [adr/ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md); comparisons CMP-01 and CMP-05 in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).
- Steps: run CMP-05 (with `--trace-pinned` and JFR), replace blocking inside `synchronized`, then start with `bash scripts/start.sh --vthreads`.
- Validation: latency and error rate not worse than the platform arm under the same profile; no pinning events above the threshold; the thread-dump procedure moved to `bash scripts/thread-dump.sh --json`.
- Rollback: restart without `--vthreads` (the property default is false); seconds; no data effect.
- Reconciliation: not applicable. Virtual threads add no database capacity (Little's Law, 19 section 7).

### P-C: Pool size, admission lanes, timeouts and expiry batch (RUNNABLE for the experiment)

- Trigger: T1, T8. Decisions: ADR-008, ADR-010, ADR-006.
- Steps: change one setting at a time through the existing flags (`--pool N`, `--checkout-max-wait-ms N`, `--ttl-seconds N`) or the environment (`PHONERUSH_ADMISSION_*`, `SPRING_DATASOURCE_HIKARI_*`, verify on the Mac); run the matching comparison (CMP-02, CMP-03) and the scenario (S02-06, S02-07); record before and after.
- Validation: `ok_per_s` against the pool / hold ceiling, rejection rate, sessions at most the pool, INV-STOCK.
- Rollback: restart without the flag (defaults: pool 10, lanes 4/8/500 ms, TTL 120 s); seconds.
- Reconciliation: not applicable; `bash scripts/db.sh invariants` after every run.

### P-D: Single node to replicas (CONCEPTUAL)

- Trigger: T2 and the availability objective. Capacity: [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 5.
- Steps: recompute the connection budget for the maximum replica count plus the rolling-update surge (replicas x pool + workers + admin headroom against `max_connections=100`); put a balancer in front with `/actuator/health` as the readiness check; roll one replica at a time; keep the expiry worker enabled in every replica (safe because each release is a guarded UPDATE) or run it in one dedicated instance; decide the clock policy (T10).
- Validation: `app_connections` from `db.sh activity` at the expected total; INV-STOCK after a rolling restart under load.
- Rollback: remove the new replica from the balancer, restart it with the old configuration; the pool of the remaining replicas returns to the old budget.
- Reconciliation: INV-STOCK and the ledger check of section 6.

### P-E: External connection pooler (PgBouncer) (CONCEPTUAL)

- Trigger: T2. Steps: place the pooler between replicas and PostgreSQL in transaction mode; note that session-level features (`SET LOCAL` is fine inside a transaction, advisory locks and prepared-statement behaviour need care) must be tested; lower the per-replica pool; keep `max_connections` for the pooler's backends only.
- Validation: the pool bound of 19 section 7.1 is re-derived with the pooler's backend count; `/lab/slow?...&deadlineMs=` still returns 504 (statement timeouts survive transaction pooling).
- Rollback: point the datasource back at PostgreSQL and restore the old pool size.
- Reconciliation: not applicable.

### P-F: High availability (standby, point-in-time recovery) (CONCEPTUAL)

- Trigger: T13. Today: one container, `restart: "no"`, no backup (19 section 9).
- Steps: add a synchronous standby or a managed multi-zone database; enable WAL archiving; add a restore drill; accept the commit-latency cost (every hold time H grows by the replication round trip).
- Validation: RPO and RTO measured in a failover drill (not possible locally, CAPACITY_MODEL section 14.5).
- Rollback: remove the standby; no application change.

### SM-A: Add a nullable column (expand and contract) (RUNNABLE: this is the drill M-01)

- Example change: `reservations.channel text` recording where the reservation came from (`web`, `app`, `api`). Trigger: a reporting need.
- Expand: `ALTER TABLE reservations ADD COLUMN channel text` (nullable, no default) is a catalog-only change (PostgreSQL 11 and later, verify on the Mac) and invisible to the current code. Then `ALTER COLUMN channel SET DEFAULT 'web'`: new rows written by the unchanged code get a value without any code change.
- Migrate: backfill the rows that predate the default in bounded batches; validate that no NULL remains.
- Contract: `ADD CONSTRAINT ... CHECK (channel IS NOT NULL) NOT VALID`, `VALIDATE CONSTRAINT` (does not block reads or writes), `SET NOT NULL` (skips the table scan when a validated check exists, PostgreSQL 12 and later), `DROP CONSTRAINT` of the helper; optionally a value-domain `CHECK` added the same way.
- Compatibility: the current code never names the column; its inserts get the default; no restart is needed at any step. New code that writes the column explicitly is CONCEPTUAL (no code exists) and would follow the three-step rule of section 4.
- Validation and reconciliation: section 6 queries R4 and R8, plus INV-STOCK; the drill measures the effect on concurrent reads.
- Rollback: before or after the contract step, `ALTER TABLE reservations DROP COLUMN channel` restores the original ten columns; nothing else referenced the column. The data of the original columns is unchanged (the drill compares it).

### SM-B: A new reservation status (CONCEPTUAL)

- Example change: `PAYMENT_PENDING` between `RESERVED` and `CONFIRMED`, holding stock while an external payment is in progress. Trigger: T6, with ADR-004 and ADR-006.
- Order of steps (readers, then storage, then writers):
  1. Deploy code whose `ReservationStatus` enum knows the value (so `valueOf` cannot throw) while nothing writes it yet.
  2. Update the invariant everywhere before any row has the value: `db.sh invariants` (the `reserved`, `confirmed` and the equation), `InventoryRepository.view`, `StockView`. Until then `reconciled` would turn false for a correct database, a false alarm that trains people to ignore the flag.
  3. Widen the `CHECK` on `reservations.status`: look up the generated name first (`SELECT conname FROM pg_constraint WHERE conrelid = 'phonerush.reservations'::regclass AND contype = 'c'`, verify the name on the Mac), then `DROP CONSTRAINT`, `ADD CONSTRAINT ... CHECK (status IN (...)) NOT VALID`, `VALIDATE CONSTRAINT`.
  4. Rebuild the partial unique index `reservations_one_active_per_shopper` with the new status in its predicate: `CREATE UNIQUE INDEX CONCURRENTLY ...` (cannot run inside a transaction block, so one statement per psql `-c`), then drop the old index. Skipping this allows two live reservations for one shopper and SKU.
  5. Decide whether the new status expires: the expiry index and the guarded expiry UPDATE look only at `RESERVED`; a pending row would never time out unless the guard and the index are extended.
  6. Add guarded transitions (`UPDATE ... WHERE status = 'RESERVED'` for the move into pending, `WHERE status = 'PAYMENT_PENDING'` for the move out) so that confirm and expiry stay mutually exclusive.
  7. Enable the writer behind a property that defaults to off; canary; ramp.
- Validation: INV-STOCK with the extended equation; the status census (R4); `SchemaConstraintsTest` extended for the new status and the index.
- Rollback: stop the writer (property off). Rows already in the new status must be completed through the guarded transitions (confirmed, or expired with the unit returned), never bulk-updated: `UPDATE ... SET status = 'EXPIRED'` without `inventory.available + qty` and a `stock_events` row breaks INV-STOCK. Narrowing the `CHECK` afterwards is the last step.

### SM-C: Splitting the cart (CONCEPTUAL)

- Today: `carts(shopper_id, sku, qty 1..2, updated_at)`, primary key `(shopper_id, sku)`, one line per shopper enforced in Java (`CartLines.single`), cart operations never touch stock (ADR-005). Example change: `carts` (header) and `cart_lines` (lines) for multi-line carts. Trigger: T4.
- Expand: create `carts_v2(id uuid primary key, shopper_id, status, updated_at)` and `cart_lines(cart_id references carts_v2, sku references products, qty check (qty between 1 and 2), primary key (cart_id, sku))`. Nothing reads them yet.
- Migrate: dual-write from `CartService.put` inside one transaction (new code); backfill from `carts` with `INSERT ... SELECT ... ON CONFLICT DO NOTHING`, one header per shopper; reconcile `count(*)` of old rows against `cart_lines` and the sum of `qty`.
- Switch: a property selects the read model (default old); canary; ramp; the checkout transaction reads its line from the selected model.
- Contract: after one release with both models in sync, stop the old writes and drop `carts` (after a logical export).
- Safety property: because the cart never reserves stock, no step of this migration can oversell; INV-STOCK is untouched, which makes this the lowest-risk schema path of the five.
- Rollback: flip the read property back; dual-writing continues until the contract step; after it, restore from the export.

### SM-D: Adding a payments table (CONCEPTUAL)

- Today: `reservations.payment_ref text` is set by `SimulatedPayment` outside any transaction (ADR-015); there is no payments table and no price on the reservation (17 section 8 item 31). Trigger: T5.
- Expand: `payments(id uuid primary key, reservation_id uuid not null references reservations(id), provider text not null, provider_ref text not null, amount_minor bigint not null check (amount_minor > 0), currency text not null, status text not null check (status in (...)), idempotency_key text not null unique, created_at timestamptz not null)` plus a partial unique index allowing one live payment per reservation. Add `reservations.amount_minor` (nullable first).
- Migrate: dual-write on confirm (the provider call stays outside any database transaction, ADR-015: authorise, record, then confirm with idempotent keys; exactly-once is not achievable, so a reconciliation job against the provider's report is part of the design); backfill payments for `CONFIRMED` rows with a `payment_ref`. Backfilled amounts come from the current product price because history was not recorded: an ASSUMPTION that is wrong if a price changed.
- Validation: every `CONFIRMED` reservation has exactly one captured payment, and every captured payment has a `CONFIRMED` reservation (queries in section 6); sums of `amount_minor` by day against the provider report.
- Rollback: `reservations.payment_ref` stays the source of truth until the switch; dropping the table is possible only before payments exist that the provider also knows.

### SM-E: From `schema.sql` to Flyway or Liquibase (CONCEPTUAL)

- Decision: [adr/ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md). Trigger: T7.
- Steps: add the dependency (starter names and the Boot 4 integration are UNVERIFIED); make the first migration the current `schema.sql` (all its statements are idempotent, so it is valid on an empty and on an existing database); for existing databases baseline at version 1 (Flyway `baselineOnMigrate`, Liquibase `changelogSync`); set `spring.sql.init.mode=never` at cutover; keep one history table per schema (`phonerush`, `baseline`, `phonerush_test`); give migrations their own role with DDL rights and keep the application role to DML (today it owns the schemas); run migrations as a separate step before the rollout rather than at application start, because two replicas starting at once would otherwise race (the tools lock their history table, which is a safety net, not a plan).
- Validation: the schema produced by migrations equals the schema produced by `schema.sql` (compare `information_schema.columns` and `pg_constraint` listings as in the drill); `bash scripts/test.sh` green.
- Rollback: Flyway Community has no undo, so a failed migration is fixed by a forward migration; Liquibase offers tagged rollbacks. Removing the tool leaves its history table behind, harmless.
- Reconciliation: not applicable (no data moves).

## 6. Data migration, backfill, validation and reconciliation

### 6.1 Backfill pattern (RUNNABLE in the drill, step D11)

| Rule | Why | Lab form |
|---|---|---|
| Batches of bounded size | long transactions hold row locks and bloat; a backfill that runs for minutes competes with checkout | `WHERE id IN (SELECT id FROM reservations WHERE channel IS NULL LIMIT 1000)` in a loop |
| Idempotent and resumable | a crash half-way must be safe to re-run | the predicate `channel IS NULL` selects only what is left |
| Never touch `status`, `expires_at` or `updated_at` of live rows | the guarded confirm and expiry UPDATEs read them; changing them changes behaviour | the drill updates only the new column |
| Throttle and observe | the backfill shares the 10-connection pool budget of PostgreSQL's server, not the application's pool, but still competes for I/O and row locks | run during low load, watch `db.sh locks` and `db.sh activity` |
| Prove completion with a query, not a feeling | the contract step is only safe at zero remaining | R8 below |
| `lock_timeout` on every DDL statement | a DDL statement waiting for its lock makes every later reader queue behind it | `SET lock_timeout = '2s'` as the first `-c` of the same psql session |

### 6.2 Reconciliation queries (all RUNNABLE; commands from `week-02`, running app not required, the database container must be up)

Each command runs `psql` inside the container through `db.sh`; use `--schema baseline` (before `--`) to run the same query against the baseline schema. Expected values assume the atomic strategy and a state created since the last fixture reset.

| ID | Invariant | Command | Expected (PREDICTED) |
|---|---|---|---|
| R1 | INV-STOCK | `bash scripts/db.sh invariants phonerush` | `inv_stock_ok=true`, `oversold=false`; `total = available + reserved + confirmed` |
| R2 | Stock ledger: `total + sum(delta) = available` since the last reset | `bash scripts/db.sh psql -- -At -c "SELECT i.total + COALESCE(SUM(e.delta), 0) AS expected_available, i.available FROM inventory i LEFT JOIN stock_events e ON e.sku = i.sku WHERE i.sku = 'PHONE-001' GROUP BY i.total, i.available"` | two equal numbers; on the flawed baseline schema after a race the two differ, because the unsafe strategy writes absolute values |
| R3 | At most one active reservation per shopper and SKU | `bash scripts/db.sh psql -- -At -c "SELECT shopper_id, sku, count(*) FROM reservations WHERE status IN ('RESERVED','CONFIRMED') GROUP BY shopper_id, sku HAVING count(*) > 1"` | no rows (the partial unique index guarantees it) |
| R4 | Status census | `bash scripts/db.sh psql -- -At -c "SELECT status, count(*), COALESCE(sum(qty), 0) FROM reservations GROUP BY status ORDER BY status"` | only the allowed statuses; quantities match R1 |
| R5 | Overdue reservations still `RESERVED` (expiry backlog; uses the database clock, the application uses its injected clock, ADR-006) | `bash scripts/db.sh psql -- -At -c "SELECT count(*), min(expires_at) FROM reservations WHERE status = 'RESERVED' AND expires_at <= now()"` | `0` shortly after a sweep; above 0 with `--no-worker` until `POST /admin/expire` runs |
| R6 | Idempotency keys unique | `bash scripts/db.sh psql -- -At -c "SELECT count(*) - count(DISTINCT idempotency_key) FROM reservations"` | `0` |
| R7 | Referential integrity | `bash scripts/db.sh psql -- -At -c "SELECT count(*) FROM reservations r LEFT JOIN products p ON p.sku = r.sku WHERE p.sku IS NULL"` | `0` |
| R8 | New-column coverage (SM-A) | `bash scripts/db.sh psql -- -At -c "SELECT count(*) FROM reservations WHERE channel IS NULL"` | `0` after the backfill |
| R9 | Confirmed reservations versus payments (SM-D, CONCEPTUAL: the table does not exist) | `SELECT count(*) FROM reservations r LEFT JOIN payments p ON p.reservation_id = r.id AND p.status = 'CAPTURED' WHERE r.status = 'CONFIRMED' AND p.id IS NULL` | `0` |
| R10 | Cart split coverage (SM-C, CONCEPTUAL) | `SELECT (SELECT count(*) FROM carts) - (SELECT count(*) FROM cart_lines)` and equal sums of `qty` | `0` |

Limits of the reconciliation tools: there is no logical export script, so a full-content comparison before and after a change uses `COPY (...) TO STDOUT` through `db.sh psql` redirected to a file under `.run/results/` (the drill does this); there is no backup, so every destructive contract step (dropping a table or column that held data) needs an export first, and the lab's own recovery is `reset.sh --yes` followed by `seed.sh`, which restores a fixture, not data.

## 7. Phased rollout (CONCEPTUAL for traffic routing; the lab analogue is RUNNABLE)

```mermaid
flowchart TD
    A["Build and test: bash scripts/test.sh, 118 tests predicted"] --> B["Expand: additive DDL with lock_timeout, old code unaffected"]
    B --> C{"Reads and writes healthy, INV-STOCK true?"}
    C -->|"no"| X["Roll back the DDL, return to build"]
    C -->|"yes"| D["Deploy new code behind a property, default off"]
    D --> E["Canary: a share of requests uses the new path"]
    E --> F{"Errors, p99, db_busy, reconciliation within gates?"}
    F -->|"no"| R["Property off, new path unused, data kept"]
    F -->|"yes"| G["Backfill in bounded batches, then reconcile to zero differences"]
    G --> H["Ramp 25, 50, 100 percent"]
    H --> I["Contract: tighten constraints, drop old objects after one release and an export"]
```

| Phase | What happens | Exit gate (ASSUMPTION) | Lab analogue (RUNNABLE) |
|---|---|---|---|
| Build | tests and equivalence checks pass | `bash scripts/test.sh` green (the 118-test count is a PREDICTION; check C-14); S02-01 and S02-03 PASS | the two commands |
| Expand | additive DDL: nullable column, new table, new index `CONCURRENTLY` | the DDL finishes inside `lock_timeout`; readers show zero errors during it | drill steps D6, D9 |
| Shadow | new write path computed and discarded, results compared | zero mismatches over at least 10,000 sampled requests | not applicable (one JVM; the baseline instance on 20203 is the nearest thing: two strategies side by side on separate schemas, S02-03) |
| Canary | 5 percent of requests for 30 minutes | error rate not above the baseline, `db_busy` and `admission_rejected` not above the baseline, INV-STOCK true | not applicable (no router); two runs with different flags under the same load, one at a time |
| Backfill | bounded batches, throttled | R8 returns 0; INV-STOCK true after every batch | drill step D11 |
| Ramp | 25, 50, 100 percent, a pause at each step | the same gates | not applicable |
| Contract | tighten constraints (`NOT VALID`, `VALIDATE`, `SET NOT NULL`), drop old objects | one release without incident, and an export taken | drill step D13 |

Rolling restart of replicas (CONCEPTUAL): take one replica out of the balancer, wait for in-flight requests, restart, wait for `/actuator/health` to report UP, return it, then the next. During the roll the fleet holds (replicas + surge) x pool connections: the rolling-update line of the connection budget in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 5 must hold. The schema changes of SM-A to SM-D are designed so that old and new replicas can run side by side during the roll.

## 8. Rollback matrix

| Change | Rollback mechanism | Time | Data effect | Validate after |
|---|---|---|---|---|
| JVM heap, `--pool`, `--tomcat-threads`, `--vthreads`, `--unbounded` | `bash scripts/stop.sh`, then `bash scripts/start.sh` with the previous flags | seconds to tens of seconds | none | `bash scripts/health.sh`, `GET /admin/stats` |
| Admission or timeout property | restart without the environment variable | seconds | none | `GET /admin/stats` lane limits |
| Boot or JDK upgrade | revert the POM or `PATH`; rebuild | minutes | none | `bash scripts/test.sh` |
| SM-A new nullable column | `ALTER TABLE reservations DROP COLUMN channel` | seconds (catalog change) | the new column's values are lost; original columns unchanged | the drill's schema and data comparison |
| SM-A contract (`SET NOT NULL`) | `ALTER COLUMN ... DROP NOT NULL`, or drop the column | seconds | none | `bash scripts/db.sh invariants phonerush` |
| SM-B new status, writer on | property off; complete rows in the new status through guarded transitions | minutes to hours (depends on the number of rows) | stock must be returned through the guarded path, never by a bulk status update | INV-STOCK with the extended equation, R4 |
| SM-B widened `CHECK` | re-narrow only when no row has the value | seconds | none | `SchemaConstraintsTest` |
| SM-C cart split before contract | flip the read-model property | seconds | none (dual-writing) | R10 |
| SM-C after contract | restore the export, rebuild `carts` | hours | carts changed since the export are lost (carts hold no stock) | counts |
| SM-D payments table before the switch | stop dual-writing; keep `payment_ref` | minutes | payments rows ignored | R9 |
| SM-E migration tool | remove the dependency, restore `spring.sql.init.mode=always` | minutes | the history table remains | schema comparison |
| New index built `CONCURRENTLY` | `DROP INDEX CONCURRENTLY`; an invalid index left by a failed build is dropped first | seconds | none | `bash scripts/db.sh plan phonerush` |
| Fixture or full environment | `bash scripts/seed.sh --stock 3` (one schema) or `bash scripts/reset.sh --yes` (destructive: containers, volume, `.run` secrets) | seconds to minutes | `seed.sh` empties carts, reservations and stock events of that schema; `reset.sh` deletes everything | `db.sh invariants` |

Guidance: roll back when correctness or safety is in doubt (INV-STOCK false, wrong statuses, a security regression); roll forward when the fix is small, understood and covered by a test. A migration that changes how stock is counted is never rolled back by editing data: stock moves only through the guarded UPDATEs and the `stock_events` ledger.

## 9. Risks

| ID | Risk | Likelihood | Impact | Mitigation | Where |
|---|---|---|---|---|---|
| R1 | Boot 4.0.0 or starter names do not resolve, or `JdbcClient` overloads differ | medium | blocks everything | check C-01 first; fallback to Boot 3.5.x (path P-A); 17 section 8 items 1 and 29 | ADR-001 |
| R2 | DDL waits for a lock and every reader queues behind it | medium | a latency spike or a brief outage | `lock_timeout` on every DDL statement; the optional hazard step D5b shows it | section 10 |
| R3 | A `NOT NULL` column added without a default breaks every insert (`500 internal_error`, the transaction rolls back, INV-STOCK holds) | medium | checkout outage | default first, backfill, then `NOT NULL`; drill step D14b | SM-A |
| R4 | An unknown status read by old code: `ReservationStatus.valueOf` throws | medium | 500 on reads and replays | readers first (SM-B step 1) | SM-B |
| R5 | The partial unique index predicate not updated for a new status | medium | duplicate active reservations | rebuild the index `CONCURRENTLY` before writing the status | SM-B |
| R6 | INV-STOCK implemented in three places, changed in one | medium | false alarms or missed violations | change `db.sh invariants`, `InventoryRepository.view` and `StockView` together | SM-B |
| R7 | `schema.sql` assumed to alter existing tables | high | tests and labs run on an old schema | explicit `ALTER` outside `schema.sql`; C-15 | section 1 |
| R8 | A backfill holds locks on live `RESERVED` rows and delays confirm or expiry | low | brief latency | small batches; do not touch `status`, `expires_at`, `updated_at` | section 6.1 |
| R9 | Expired and confirmed rows never deleted: table and index growth | high over time | storage, slower sweeps | retention job (T9) | 19 section 6.3 |
| R10 | Replicas with skewed clocks disagree about expiry | medium from stage 2 | a reservation both expired and confirmable | database time or bounded skew (T10) | 17 section 8 item 27 |
| R11 | Connections: replicas x pool exceeds the budget during a rolling update | medium | `too many clients` errors exactly at deploy time | 19 section 5; a pooler | 19 |
| R12 | A destructive step taken without an export (no backup exists) | medium | permanent loss | `COPY ... TO STDOUT` snapshot first (drill step D2) | section 6.2 |
| R13 | Lock-order deadlock between the expiry sweep and a re-checkout (PostgreSQL aborts one side after about 1 s; mapped to 503, not prevented) | low | a retry | 17 section 8 item 18; keep lock order identical in new code | ADR-003 |
| R14 | Token or database password in JFR files, heap dumps, `docker inspect` | medium | confidentiality | per-run secrets, delete `.run/` when finished (`reset.sh --yes`); C-17 | ADR-013, ADR-014 |
| R15 | `.env` defaults leak into a migration rehearsal run | medium | results differ from what you think | read the `effective ...` lines printed by `start.sh` (17 section 8 item 19) | 18 section 1 |

## 10. Migration drill M-01: expand-contract on the live reservations table under concurrent reads, with reconciliation and rollback

Status: RUNNABLE on the Mac, NOT EXECUTED. Built only from existing scripts and classes: `scripts/start.sh`, `scripts/health.sh`, `scripts/seed.sh`, `scripts/load.sh`, `scripts/db.sh` (`psql`, `invariants`), `scripts/stop.sh`, `scripts/reset.sh` (cleanup only), `lab/FlashSaleClient`, `lab/LoadGenerator` through `load.sh`, and plain `curl`, `grep`, `sed`, `cmp`. No new script, no new Java class and no change to `schema.sql` is involved; the DDL is given to `psql` with `db.sh psql -- -c ...`. No step in this document is marked executed.

What it migrates: the baseline schema as created by `db/schema.sql` (the schema `phonerush`, not the PostgreSQL schema named `baseline`, which belongs to the flawed instance on port 20203) gains a column `reservations.channel` by the expand-contract pattern of path SM-A: expand with a nullable column and a default, create rows before and after the default, backfill, validate, contract with `NOT NULL`, verify the unchanged application, and finally roll everything back and compare the schema and the data of the original columns with the state before. A background read load (`GET /inventory/PHONE-001`, whose single statement scans `reservations`) runs through the whole change to show the effect on concurrent readers.

Which parts are runnable and which are conceptual:

| Part | Content | Label |
|---|---|---|
| A | steps D1 to D18 below | RUNNABLE |
| B | optional hazard steps D5b (lock queue behind a long reader) and D14b (premature contract) | RUNNABLE |
| C | deploying new application code that writes `channel`, dual-write, shadow traffic, canary routing, replicas | CONCEPTUAL (sections 5 and 7); no code or router exists. In this drill the column default plays the role of the new writer, which is exactly why the expand step needs no code change |

Safety: loopback only, bounded load (3 users, 90 s), fictional data, no secret on a command line (the admin token is read from `.run/admin-token` by `seed.sh` and sent through curl's standard input; the database password never leaves the container). The DDL touches only the `reservations` table of the schema `phonerush` and is fully reverted in D17. The `.run` folder contains the token and the database passwords: delete it at the end (D18). Do not run this next to a scenario or a test run (both use the same schema or database).

Prerequisites: Java 21 on `PATH`, Docker with the Compose plugin, ports 20201 and 20202 free, `bash scripts/db-up.sh` is run by `start.sh`, nothing else listening. Run all commands in ONE terminal so the shell functions and variables persist. Working directory `week-02`. Timing: steps D5 to D15 take about one to two minutes of wall time (each `db.sh` call is a `docker compose exec`, about a second); the read load lasts 90 s; if you are slower, rows touched after the load ended were not covered by it, which you can see in the load output (step D16).

### 10.1 Steps

D1 (RUNNABLE). Start the application with the expiry worker off (so nothing changes the data behind your back), a long reservation TTL, and a generous checkout wait so the first concurrent burst on a cold JVM is not shed (17 section 8 item 9). Check health.

```bash
bash scripts/start.sh --no-worker --ttl-seconds 3600 --checkout-max-wait-ms 5000
bash scripts/health.sh
```

Expected (PREDICTED): the `effective ...` lines, a `ready` log line, then `health=UP`.

D2 (RUNNABLE). Define helpers, seed a stock of 9, and capture the reference state: the invariant, the column list and the constraint list of `reservations`.

```bash
B=http://127.0.0.1:20201
sql() { bash scripts/db.sh psql -- -At -c "$1"; }
fsc() { java -cp target/classes com.senior.phonerush.lab.FlashSaleClient "$@"; }
COLS="SELECT column_name || ':' || data_type || ':' || is_nullable FROM information_schema.columns WHERE table_schema = 'phonerush' AND table_name = 'reservations' ORDER BY ordinal_position"
CONS="SELECT conname FROM pg_constraint WHERE conrelid = 'phonerush.reservations'::regclass ORDER BY conname"
mkdir -p .run/results
bash scripts/seed.sh --stock 9
bash scripts/db.sh invariants phonerush
sql "$COLS" > .run/results/m01-columns-before.txt
sql "$CONS" > .run/results/m01-constraints-before.txt
cat .run/results/m01-columns-before.txt
```

Expected (PREDICTED): `inv_stock_ok=true`, `total=9`, `available=9`, `reserved=0`, `confirmed=0`, `reservations_active=0`, `oversold=false`; ten columns (`id`, `idempotency_key`, `shopper_id`, `sku`, `qty`, `status`, `payment_ref`, `created_at`, `expires_at`, `updated_at`), `channel` absent. `FlashSaleClient` needs `target/classes`, which `start.sh` and `load.sh` build on first use.

D3 (RUNNABLE). Start a bounded closed-model read load in the background (3 users, so one read-lane permit stays free for the other calls; 90 s plus 2 s warm-up). Only the status 200 is acceptable.

```bash
bash scripts/load.sh --name m01-reads -- --base "$B" --path /inventory/PHONE-001 --users 3 --duration 90 --warmup 2 --timeout-ms 5000 --expect-statuses 200 --label m01-reads > .run/results/m01-reads.txt 2>&1 &
LOAD_PID=$!
sleep 5
echo "load pid $LOAD_PID, DDL phase starts $(date +%T)"
```

D4 (RUNNABLE). Phase 0, before any change: three shoppers reserve. The client prints the tally and the stock.

```bash
OUT1="$(fsc --shoppers 3 --run-id r1 --key-mode unique --stock-check --base "$B")"; echo "$OUT1"
```

Expected (PREDICTED): `carts_ok=3`, `reserved=3`, `out_of_stock=0`, `other=0`, `inventory_available=6`, `inventory_reserved=3`, `inventory_reconciled=true`.

D5 (RUNNABLE). Reference reads of the three rows, so the later steps can show that the old code is unaffected.

```bash
RID="$(printf '%s\n' "$OUT1" | sed -n 's/^reservation_id=\([0-9a-f-]*\) .*/\1/p' | head -n 1)"; echo "reservation $RID"
curl -sS -o /dev/null -w 'GET /reservations/{id} -> %{http_code}\n' "$B/reservations/$RID"
```

Expected (PREDICTED): `200`.

D5b (RUNNABLE, optional hazard demonstration, skip on a first pass). Why `lock_timeout` matters. In a SECOND terminal (working directory `week-02`) start a long reader of `reservations`, then immediately in the first terminal try the DDL with a 2 s `lock_timeout`:

```bash
# terminal 2 (holds an ACCESS SHARE lock on reservations for about 10 s)
bash scripts/db.sh psql -- -c "BEGIN; SELECT count(*) FROM reservations; SELECT pg_sleep(10); COMMIT;"
```

```bash
# terminal 1, within the 10 s
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'" -c "ALTER TABLE reservations ADD COLUMN IF NOT EXISTS channel text"
```

Expected (PREDICTED): the `ALTER TABLE` fails with `canceling statement due to lock timeout` after about 2 s and changes nothing; while it waited, new readers of `reservations` (the background load) queued behind it, so the load's p99 rises towards 2 s for that moment. Without `lock_timeout` the ALTER would wait up to 10 s and the queue behind it would grow for that long. Wait for terminal 2 to finish, then continue. (If the first `-c` is accepted but the ALTER succeeds because the reader had already finished, repeat with a longer `pg_sleep`; verify on the Mac.)

D6 (RUNNABLE). EXPAND: add the nullable column. Lock timeout first, in the same psql session (the `-c` options run in order in one session).

```bash
echo "expand at $(date +%T)"
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'" -c "ALTER TABLE reservations ADD COLUMN IF NOT EXISTS channel text"
sql "$COLS"
```

Expected (PREDICTED): `SET`, `ALTER TABLE`, then eleven columns with `channel:text:YES` last. The three rows of D4 now have `channel` NULL. If you see `lock timeout`, repeat the command. The application needs no restart.

D7 (RUNNABLE). The unchanged application keeps working: six shoppers, of whom S001 to S003 already hold reservations. The new reservations are written by the OLD code, which does not know the column, so their `channel` is NULL (no default yet).

```bash
OUT2="$(fsc --shoppers 6 --run-id r2 --key-mode unique --stock-check --base "$B")"; echo "$OUT2"
sql "SELECT coalesce(channel, '<null>'), count(*) FROM reservations GROUP BY 1 ORDER BY 1"
curl -sS -o /dev/null -w 'GET /reservations/{id} -> %{http_code}\n' "$B/reservations/$RID"
```

Expected (PREDICTED): `reserved=3`, `already_reserved=3` (the unique partial index rejects a second live reservation per shopper and SKU; the transaction rolls back and returns the unit), `other=0`, `inventory_available=3`, `inventory_reconciled=true`; the census prints `<null>|6`; the GET still answers 200.

D8 (RUNNABLE). EXPAND, second half: a default, so rows written from now on are complete without any code change.

```bash
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'" -c "ALTER TABLE reservations ALTER COLUMN channel SET DEFAULT 'web'"
```

Expected (PREDICTED): `SET`, `ALTER TABLE`.

D9 (RUNNABLE). Rows after the default: nine shoppers, of whom S001 to S006 already hold reservations.

```bash
OUT3="$(fsc --shoppers 9 --run-id r3 --key-mode unique --stock-check --base "$B")"; echo "$OUT3"
sql "SELECT coalesce(channel, '<null>'), count(*) FROM reservations GROUP BY 1 ORDER BY 1"
```

Expected (PREDICTED): `reserved=3`, `already_reserved=6`, `inventory_available=0`, `inventory_reconciled=true`; the census prints `<null>|6` and `web|3`: the old code's inserts received the default.

D10 (RUNNABLE). Reconcile before the backfill: the invariant and the ledger.

```bash
bash scripts/db.sh invariants phonerush
sql "SELECT i.total + COALESCE(SUM(e.delta), 0) AS expected_available, i.available FROM inventory i LEFT JOIN stock_events e ON e.sku = i.sku WHERE i.sku = 'PHONE-001' GROUP BY i.total, i.available"
```

Expected (PREDICTED): `inv_stock_ok=true`, `total=9`, `available=0`, `reserved=9`, `reservations_active=9`, `oversold=false`; the ledger prints `0|0` (9 + nine `RESERVE` events of -1 = 0 = available; the nine rolled-back attempts left no event because the event insert comes after the failed reservation insert).

D11 (RUNNABLE). BACKFILL in bounded batches until nothing is left (a bounded loop, at most five rounds).

```bash
for i in 1 2 3 4 5; do
  n="$(sql "WITH u AS (UPDATE reservations SET channel = 'web' WHERE id IN (SELECT id FROM reservations WHERE channel IS NULL LIMIT 1000) RETURNING 1) SELECT count(*) FROM u")"
  echo "batch $i updated $n"
  if [ "$n" = "0" ]; then break; fi
done
```

Expected (PREDICTED): `batch 1 updated 6`, `batch 2 updated 0`. The backfill changes only `channel`; `status`, `expires_at` and `updated_at` are untouched, so confirm and expiry keep their meaning.

D12 (RUNNABLE). VALIDATE: nothing left, census, invariant.

```bash
sql "SELECT count(*) FROM reservations WHERE channel IS NULL"
sql "SELECT channel, count(*) FROM reservations GROUP BY channel ORDER BY channel"
bash scripts/db.sh invariants phonerush
```

Expected (PREDICTED): `0`; `web|9`; `inv_stock_ok=true`, `reserved=9`, `oversold=false`.

D13 (RUNNABLE). CONTRACT: make the column `NOT NULL` without a long lock. A `NOT VALID` check is added (no scan), validated (scans, but does not block reads or writes), then `SET NOT NULL` (uses the validated check to skip the scan, PostgreSQL 12 and later, verify on the Mac), then the helper check is dropped. The `-c` options run as separate statements in one session, so each is its own transaction.

```bash
echo "contract at $(date +%T)"
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'" \
  -c "ALTER TABLE reservations ADD CONSTRAINT reservations_channel_nn CHECK (channel IS NOT NULL) NOT VALID" \
  -c "ALTER TABLE reservations VALIDATE CONSTRAINT reservations_channel_nn" \
  -c "ALTER TABLE reservations ALTER COLUMN channel SET NOT NULL" \
  -c "ALTER TABLE reservations DROP CONSTRAINT reservations_channel_nn"
sql "$COLS"
```

Expected (PREDICTED): five command tags (`SET`, `ALTER TABLE` four times), then `channel:text:NO`. A `lock timeout` on any statement stops the run (psql is started with `ON_ERROR_STOP=1`): repeat from that statement.

D14 (RUNNABLE). The unchanged application after the contract: reset the fixture and run the original flash sale of ten shoppers and three phones.

```bash
bash scripts/seed.sh --stock 3
OUT4="$(fsc --shoppers 10 --run-id r4 --key-mode unique --stock-check --base "$B")"; echo "$OUT4"
sql "SELECT channel, count(*) FROM reservations GROUP BY channel ORDER BY channel"
bash scripts/db.sh invariants phonerush
```

Expected (PREDICTED): `carts_ok=10`, `reserved=3`, `out_of_stock=7`, `other=0`; the census prints `web|3` (the old code still inserts without naming `channel`, the default fills it, `NOT NULL` is satisfied); `inv_stock_ok=true`, `reserved=3`, `oversold=false`. This is the point of expand-contract: the contract step was safe because the default existed first.

D14b (RUNNABLE, optional hazard demonstration). A premature contract: remove the default while the column is `NOT NULL`, which is what adding a `NOT NULL` column without a default would have done to the old code, then try one checkout.

```bash
bash scripts/seed.sh --stock 3
bash scripts/db.sh psql -- -c "ALTER TABLE reservations ALTER COLUMN channel DROP DEFAULT"
curl -sS -X PUT "$B/carts/S001/items/PHONE-001" -H 'Content-Type: application/json' --data '{"qty":1}'
curl -sS -w '\n%{http_code}\n' -X POST "$B/checkout/S001/reserve" -H 'Idempotency-Key: m01-probe-0001' --data-binary ''
bash scripts/db.sh invariants phonerush
bash scripts/db.sh psql -- -c "ALTER TABLE reservations ALTER COLUMN channel SET DEFAULT 'web'"
```

Expected (PREDICTED): the reserve call answers `500` with error `internal_error` (a `NOT NULL` violation is a data-integrity error that the application maps to the generic data-access failure, not to a business status); the invariant stays true with `available=3` and `reserved=0` because the whole transaction, including the stock decrement, rolled back; the last command restores the default. Read the application log for the failed insert (`.run/logs/phonerush.log`; it holds the full exception, which can quote the failing row of the fictional data; treat logs as sensitive).

D15 (RUNNABLE). Snapshot the ORIGINAL ten columns of the data before the rollback (the new column is deliberately not selected), so that the rollback can be compared byte for byte.

```bash
bash scripts/seed.sh --stock 3
OUT5="$(fsc --shoppers 10 --run-id r5 --key-mode unique --base "$B")"; echo "$OUT5" | grep -E '^(reserved|out_of_stock|other)='
SNAP="SELECT id, idempotency_key, shopper_id, sku, qty, status, payment_ref, created_at, expires_at, updated_at FROM reservations ORDER BY id"
bash scripts/db.sh psql -- -c "COPY ($SNAP) TO STDOUT WITH CSV HEADER" > .run/results/m01-data-before-rollback.csv
wc -l .run/results/m01-data-before-rollback.csv
```

Expected (PREDICTED): `reserved=3`, `out_of_stock=7`, `other=0`; the file has 4 lines (header plus three rows). It contains fictional shopper ids and generated uuids only.

D16 (RUNNABLE). Wait for the read load and read what it saw during the whole DDL phase.

```bash
wait "$LOAD_PID"
grep -E '^(label|model|users|measured_completed|measured_seconds|status_[0-9]+|timeouts|connection_errors|unexpected|p50_ms|p95_ms|p99_ms|max_ms|percentiles_optimistic)=' .run/results/m01-reads.txt
```

Expected (PREDICTED): only `status_200`, `unexpected=0`, `timeouts=0`, `connection_errors=0`; `p99_ms` and `max_ms` close to the quiet-system values (a few milliseconds to tens of milliseconds), with at most a small bump at the DDL instants; no `percentiles_optimistic` line. Any `status_503` here would mean the read lane was saturated by your own concurrent commands, not by the DDL; any other status or a timeout is a finding to record. If `measured_seconds` is shorter than the time between D3 and D15, the later steps ran without the load.

D17 (RUNNABLE). ROLLBACK: drop the column (this also removes its default and `NOT NULL`), then prove the schema and the data of the original columns equal the state before.

```bash
bash scripts/db.sh psql -- -c "SET lock_timeout = '2s'" -c "ALTER TABLE reservations DROP COLUMN IF EXISTS channel"
sql "$COLS" > .run/results/m01-columns-after.txt
sql "$CONS" > .run/results/m01-constraints-after.txt
bash scripts/db.sh psql -- -c "COPY ($SNAP) TO STDOUT WITH CSV HEADER" > .run/results/m01-data-after-rollback.csv
cmp .run/results/m01-columns-before.txt .run/results/m01-columns-after.txt && echo "columns restored"
cmp .run/results/m01-constraints-before.txt .run/results/m01-constraints-after.txt && echo "constraints restored"
cmp .run/results/m01-data-before-rollback.csv .run/results/m01-data-after-rollback.csv && echo "data of the original columns unchanged"
bash scripts/seed.sh --stock 3
bash scripts/db.sh invariants phonerush
curl -sS -o /dev/null -w 'GET /products/PHONE-001 -> %{http_code}\n' "$B/products/PHONE-001"
```

Expected (PREDICTED): `columns restored`, `constraints restored`, `data of the original columns unchanged`, then the seed output and `inv_stock_ok=true`, `total=3`, `available=3`, `reserved=0`, `oversold=false`, and `200`. If a `cmp` prints a difference, the rollback was not exact: record it.

D18 (RUNNABLE). Stop and clean up. The database container keeps running with its volume.

```bash
bash scripts/stop.sh
```

The files under `.run/results/` contain only fictional data, but `.run` also holds the admin token, the database passwords, logs and result files: treat the folder as sensitive. Full removal (destructive for this project only: containers, volume, `.run` secrets) is opt-in:

```bash
bash scripts/reset.sh --yes
```

### 10.2 Validation checklist (blank results)

| Step | Check | PREDICTED | Result | Status |
|---|---|---|---|---|
| D2 | ten columns, no `channel`; INV-STOCK true | yes |  | NOT EXECUTED |
| D4 | `reserved=3` before the change | yes |  | NOT EXECUTED |
| D6 | `ALTER TABLE` accepted, eleven columns | yes |  | NOT EXECUTED |
| D7 | old code unaffected: `reserved=3`, `already_reserved=3`, GET 200; six NULL rows | yes |  | NOT EXECUTED |
| D9 | census `<null>` 6 rows and `web` 3 rows; `reserved=3`, `already_reserved=6` | yes |  | NOT EXECUTED |
| D10 | INV-STOCK true; ledger expected_available 0 and available 0 | yes |  | NOT EXECUTED |
| D11 | `batch 1 updated 6`, `batch 2 updated 0` | yes |  | NOT EXECUTED |
| D12 | `0` NULL rows; census `web` 9 rows | yes |  | NOT EXECUTED |
| D13 | `channel:text:NO`, no lock timeout | yes |  | NOT EXECUTED |
| D14 | `reserved=3`, `out_of_stock=7`, census `web` 3 rows | yes |  | NOT EXECUTED |
| D14b | premature contract gives 500, INV-STOCK true | yes |  | NOT EXECUTED |
| D16 | read load: only 200, `unexpected=0`, `timeouts=0` | yes |  | NOT EXECUTED |
| D17 | columns, constraints and data restored; INV-STOCK true | yes |  | NOT EXECUTED |

### 10.3 What the drill does and does not prove

| It shows (if the predictions hold) | It does not show |
|---|---|
| additive DDL on a live table does not disturb concurrent single-statement reads when `lock_timeout` is set | behaviour under a long reader (D5b is the demonstration; a production database with long transactions needs a lock-queue alarm) |
| the unchanged application keeps correct stock accounting through every step | a new application version that writes the column (CONCEPTUAL) |
| a default makes the contract step safe for old code; a missing default is a checkout outage that preserves INV-STOCK | zero-downtime for writers of the table under real checkout load (the drill's write traffic is three phones' worth) |
| the rollback restores the schema and the data of the original columns exactly | a restore from backup (none exists) |
| reconciliation by queries R1 to R8 | a full-content export of the live database (done only for one table, by `COPY`) |

Local limits that apply to every conclusion: one machine, a tiny table (a handful of rows, so every DDL statement is instantaneous and `VALIDATE` scans nothing of note), Docker Desktop's virtual disk, PostgreSQL 16 behaviour of lock levels and rewrite rules to verify on the Mac (check C-02, C-09, C-10), and a read load that is bounded by design (CAPACITY_MODEL section 14).

## 11. Evolution decisions and where they are defended

| Decision | Defended in |
|---|---|
| Real PostgreSQL, not H2: migrations behave like production only on the real engine | [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md) |
| Atomic conditional UPDATE: the stock rule moves with any change to counting | [adr/ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md) |
| Idempotency key with a unique constraint: replays survive migrations | [adr/ADR-004-idempotency-key-with-unique-constraint.md](adr/ADR-004-idempotency-key-with-unique-constraint.md) |
| Cart does not reserve: the cart split cannot oversell | [adr/ADR-005-cart-does-not-reserve-checkout-does.md](adr/ADR-005-cart-does-not-reserve-checkout-does.md) |
| Guarded updates with an injected clock: new states need new guards | [adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md) |
| Explicit SQL, no ORM: schema changes are visible in the code | [adr/ADR-007-jdbcclient-and-explicit-sql.md](adr/ADR-007-jdbcclient-and-explicit-sql.md) |
| Payment outside the transaction: the payments table keeps that boundary | [adr/ADR-015-payment-simulated-outside-the-transaction.md](adr/ADR-015-payment-simulated-outside-the-transaction.md) |
| `schema.sql` versus Flyway: the tooling path | [adr/ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) |
