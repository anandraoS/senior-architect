# 18 - Technology comparisons (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is PREDICTED (derived from stated reasoning), ILLUSTRATIVE (a worked example), ESTIMATE or UNVERIFIED. Every results table is blank; a blank row means NOT EXECUTED. Commands that depend on macOS, Docker Desktop, PostgreSQL or MongoDB behaviour, JDK output formats or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 behaviour are marked "verify on the Mac". The whole MongoDB variant (CMP-05, and the Mongo arm of CMP-07) is UNVERIFIED and labelled so wherever it appears.

Working directory for every command is `week-03` unless stated. The parent folder name of the repository contains a space, so quote any absolute path you build yourself. All ports are on 127.0.0.1: application 20301, PostgreSQL 20302, MongoDB 20303 (Compose profile `mongo`); Compose project `pocketbank-w03`; containers `pocketbank-w03-db` and `pocketbank-w03-mongo`. Only ONE application instance runs at a time (`start.sh --persistence jdbc|jpa|mongo`). No command in this file puts a secret on a command line: the admin token is read from `.run/admin-token` by `scripts/lib.sh` helpers and sent through curl's standard-input configuration; the database password never leaves the container; the Mongo root password is only passed through the environment.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md) (scenarios S03-01 .. S03-12), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles), [10-TESTING.md](10-TESTING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20 in its checks section; known defects in section 8), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), the decisions in [adr/README.md](adr/README.md), and the foundation documents [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (Little's Law, connection budget, hot row) and [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

This document answers the specification row for Week 03: JDBC versus JPA; indexed versus unindexed queries; isolation levels; optimistic versus pessimistic versus conditional update under low and high contention; PostgreSQL versus a MongoDB replica-set transfer variant; lock order by id versus by request; transactional versus non-transactional (partial failure); and the default strategy versus the unsafe read-modify-write baseline.

## 1. Method shared by all comparisons

### 1.1 What a fair comparison needs

| Rule | Why | How it is applied here |
|---|---|---|
| Same requirement | An adapter that returns different answers is not faster. | Every arm of CMP-01, CMP-03, CMP-04, CMP-08 asserts the same invariants (INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG) after the run: `bash scripts/db.sh invariants` and `GET /audit/reconciliation`. A run with a broken invariant is a finding, not a data point for speed. |
| Same workload | A different request mix changes the answer. | One `TransferClient` plan per pair of arms: same `--mode`, `--accounts`, `--transfers`, `--concurrency`, `--amount`, `--seed`. The (from, to) plan is computed from `new Random(seed)` before any thread starts, so it is identical for the same seed; the OUTCOMES (which transfer meets which lock) are timing dependent. |
| One variable | Two changes at once cannot be attributed. | Each comparison varies one thing: the request field `strategy`, `isolation`, `lockOrder` or `transactional`, one start flag (`--persistence`), or one table (`variant=indexed|unindexed`). |
| Fresh state | Leftover rows distort counts. | `bash scripts/seed.sh --accounts N` before every run: it truncates ledger and transfers of THIS schema and re-creates the accounts (idempotency keys are gone with the transfers). Counters are zeroed with `statsreset` (helper below). |
| Warm-up discarded | JIT, class loading, first connections distort the first seconds. | Run the first workload once and discard it (the scenarios do exactly this, with 6 to 50 throwaway transfers). The pool is created eagerly (`minimum-idle` equals the pool size), so connection creation is not part of a run. |
| Repeat and alternate | One run proves nothing; thermal state and the OS page cache cause order effects. | Three runs per arm in the order A B B A A B; record the order. Counters of `GET /admin/stats` are per run only after `statsreset`. |
| State the model | A closed generator slows down when the server slows down. | `TransferClient` is a fixed batch (N transfers, C threads started together); `LoadGenerator --users N` is closed, `--rate R` is open. Every result row names which. |
| One app instance at a time | Two JVMs and a database share the same cores and the same 100 connections. | `bash scripts/stop.sh` between arms that need a different start mode (`start.sh` refuses to start a second instance). |
| Check for leaked defaults | A stray exported variable would silently change a start mode. | `start.sh` scrubs inherited `POCKETBANK_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` variables and prints one `effective ...` line per flag-controlled setting plus the names (never the values) it ignored. Copy those lines into the run header. A consequence worth knowing: because of the scrub, an ambient `SPRING_JPA_SHOW_SQL=true` can NOT reach the JVM through `start.sh` (see CMP-01, variant V6). |

### 1.2 Run header (copy once per session; blank)

| Field | Value |
|---|---|
| Comparison ID and scenario ID |  |
| Date |  |
| Machine (model, RAM), macOS version |  |
| Docker Desktop version, VM CPU and memory limits |  |
| Other applications running |  |
| JDK vendor and full version (`java -version`) |  |
| Spring Boot version resolved (C-01) |  |
| PostgreSQL image digest (`docker inspect`), `max_connections` (100), `deadlock_timeout` (500 ms from `compose.yaml`) |  |
| MongoDB image digest, replica-set state (CMP-05 and CMP-07 only, UNVERIFIED) |  |
| `start.sh` `effective ...` lines (persistence, lab, strategy, isolation, lock order, retry attempts, pool, heap, port) |  |
| Mode file (`.run/mode`) |  |
| Workload model, transfers, concurrency, accounts, seed, warm-up |  |
| Repeats and order |  |
| Status | NOT EXECUTED |

### 1.3 Helpers (paste once into ONE terminal; working directory `week-03`)

```bash
B=http://127.0.0.1:20301
summ() {
  printf '%s\n' "$1" | grep -E '^(label|model|users|rate|measured_completed|measured_seconds|throughput_rps|status_[0-9]+|timeouts|connection_errors|dropped|unexpected|p50_ms|p95_ms|p99_ms|max_ms|generator_max_lag_ms|percentiles_optimistic)='
  printf 'ok_per_s=%s\n' "$(printf '%s\n' "$1" | awk -F= '/^status_200=/{o=$2} /^measured_seconds=/{s=$2} END{if (s > 0) printf "%.1f", o / s}')"
}
stats()      { bash -c '. scripts/lib.sh; admin_get "$(url_of)/admin/stats"'; }
statsreset() { bash -c '. scripts/lib.sh; stats_reset'; }
client()     { bash -c '. scripts/lib.sh; run_client "$@"' client "$@"; }
sql()        { bash scripts/db.sh psql -- -At -c "$1"; }
recon()      { curl -sS "$B/audit/reconciliation"; }
dbstat()     { sql "SELECT xact_commit, xact_rollback, tup_inserted, tup_updated, tup_fetched, blks_hit, blks_read FROM pg_stat_database WHERE datname = 'pocketbank'"; }
mkdir -p .run/results
```

`summ` prints the load-generator keys that matter and the successful-requests-per-second figure (`status_200` divided by `measured_seconds`). `throughput_rps` counts any HTTP status, so a stream of fast 503 answers looks like throughput; never use it as capacity. `client` runs the existing `TransferClient` through the `run_client` function of `scripts/lib.sh` (it compiles `target/classes` on first use, so run any arm once before a timed window; needs Maven and internet access the first time, verify on the Mac). `stats` prints the JSON of `GET /admin/stats` with `pool` (`active`, `idle`, `pending`, `total`, `max`) and the `transfers` counters (`attempts`, `committed`, `replayed`, `retries`, `insufficientFunds`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`, `injectedFailures`); the token goes to curl through `-K -`, never through the process list. `dbstat` reads database-wide counters of `pg_stat_database` as the role `pocketbank_app` (a member of `pg_monitor`); they include every session, so read them with nothing else running and wait about 2 seconds after a run before the second read because backends flush statistics lazily (verify on the Mac, check C-10).

### 1.4 Facts about what the project can and cannot measure (read before predicting)

| Fact | Consequence for the comparisons |
|---|---|
| The server runs WITHOUT `shared_preload_libraries`; `pg_stat_statements` does not exist (`db/init/10-roles-and-schemas.sh`, `compose.yaml`). | No per-statement call counts. Statement counts per adapter are NOT collectable with the shipped scripts (17 section 8 item 54). `dbstat` (transactions, tuples, buffers) is the proxy. |
| `log_statement` is a superuser setting and `pocketbank_app` is not a superuser. | SQL logging per adapter would need the admin role and an edit of the Compose command: out of scope, labelled NOT RUNNABLE where it would be needed. |
| `compose.yaml` sets `deadlock_timeout=500ms`, `max_connections=100`, `log_lock_waits=on`. | Lock waits longer than 500 ms and deadlocks appear in `docker logs pocketbank-w03-db` (verify on the Mac, check C-07). |
| `GET /admin/stats` counters are process-wide and reset by `POST /admin/stats/reset`. | Reset before each arm; the counters partition the retry reasons (`serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`). |
| `TransferClient` keys default to a different prefix per run. | A repeated run does NOT replay the previous one; pass the same `--key-prefix`, seed, mode and amount to replay on purpose (all responses then 200). |
| Lab endpoints (`/lab/**`) exist only with `start.sh --lab`; otherwise 404 `not_found` for every method. | Every lab-field arm below starts with `--lab`; the production endpoint `/transfers` never accepts `strategy`, `isolation`, `lockOrder`, `gapMs`, `failAt` or `transactional`. |

### 1.5 The real flags used in this file

| Tool | Flags used here (all exist in the scripts and classes) |
|---|---|
| `scripts/start.sh` | `--persistence jdbc|jpa|mongo`, `--lab`, `--pool N` (maximum-pool-size and minimum-idle, 1..50), `--max-attempts N` (1..50), `--strategy`, `--isolation`, `--lock-order` (the last two refused for unsafe or REQUEST values without `--lab`), `--heap`, `--port`, `--jfr .run/FILE.jfr` |
| `scripts/seed.sh` | `--accounts N` (2..20), `--balance MINOR` (0..100000000), `--port N` |
| `scripts/seed-plan-lab.sh` | no options; builds `plan_entries_noidx` and `plan_entries_idx` (100000 rows each, 1000 account ids `PL-0001`..`PL-1000`) |
| `scripts/load.sh` | `--name NAME -- <LoadGenerator arguments>`: `--base`, `--path`, `--method`, `--header Name=Value` (`{n}` allowed), `--body`, `--users 1..200` or `--rate 1..2000` with `--max-inflight`, `--duration 1..120`, `--warmup 0..60`, `--requests N`, `--timeout-ms`, `--label`, `--expect-statuses 200,503` |
| `TransferClient` (through `client`) | `--base URL --transfers N (1..2000) --concurrency C (1..100) --mode same-direction|opposite|mixed|hot-account|random-pairs --accounts N (2..20) --amount MINOR --lab-json FIELDS --seed N --key-prefix TEXT (2..58) --timeout-ms N --expected-total MINOR`; prints `committed`, `replayed`, `insufficient`, `try_again`, `db_busy`, `deadline`, `other`, `errors_by_code`, `attempts_total`, `attempts_max`, `elapsed_ms`, `total_balance_minor`, `total_ok` |
| `scripts/db.sh` | `psql [--schema NAME] [-- <psql arguments>]`, `activity` (keys `app_connections`, `active_sessions`, `waiting_sessions`), `invariants [SCHEMA]` (keys `inv_total_ok`, `inv_ledger_ok`, `inv_paired_ok`, `inv_nonneg_ok`), `plan [SCHEMA]`, `locks` (keys `waiting_sessions`, `blocking_pids`), `mongo [-- <JavaScript>]` (UNVERIFIED) |
| `scripts/run-scenario.sh` | `S03-03` (lost update baseline), `S03-06` (lock order), `S03-07` (strategies), `S03-08` (isolation probe), `S03-09` (query plans), `S03-11` (JDBC versus JPA), `S03-12` (MongoDB, UNVERIFIED), `S03-05` (injected failure) |
| `scripts/stop.sh`, `scripts/db-up.sh [--mongo]`, `scripts/reset.sh --yes` | stop the application; start the database containers; destructive cleanup (containers, volumes, `.run` secrets) |

### 1.6 Which comparison answers which question

```mermaid
flowchart TD
    Q["What are you deciding?"] --> D1["Plain SQL or an ORM for the money path?"]
    Q --> D2["Is the statement query worth an index?"]
    Q --> D3["Which isolation level does a money flow need?"]
    Q --> D4["Which locking style for which access pattern?"]
    Q --> D5["Could the ledger live in a document store?"]
    Q --> D6["Is ordering the locks enough, or do we need more retries?"]
    Q --> D7["What does a transaction buy when a step fails?"]
    Q --> D8["Why not read, compute and write back?"]
    D1 --> C1["CMP-01, scenario S03-11"]
    D2 --> C2["CMP-02, scenario S03-09"]
    D3 --> C3["CMP-03, scenarios S03-03 and S03-08"]
    D4 --> C4["CMP-04, scenario S03-07"]
    D5 --> C5["CMP-05, scenario S03-12, UNVERIFIED"]
    D6 --> C6["CMP-06, scenario S03-06"]
    D7 --> C7["CMP-07, scenarios S03-05 and S03-12"]
    D8 --> C8["CMP-08, scenario S03-03"]
```

### 1.7 Confidence labels used in the predictions

HIGH: follows from the code alone (control flow, SQL semantics, constants in `application.properties` and `compose.yaml`). MEDIUM: follows from the code plus typical PostgreSQL, HikariCP or JVM behaviour. LOW: depends on hardware, timing, Docker Desktop, library versions or the planner. A prediction that turns out wrong is a result, not an embarrassment: record it and explain it.

### 1.8 Constants that every prediction below relies on (read from the files)

| Constant | Value | Source |
|---|---|---|
| Hikari `maximum-pool-size`, `minimum-idle` | 10, 10 (both set to N by `--pool N`) | `application.properties`, `start.sh` |
| Hikari `connection-timeout` | 1000 ms (no connection in time gives 503 `db_busy`) | `application.properties` |
| Connection init SQL | `SET statement_timeout = 5000; SET lock_timeout = 3000` (57014 gives 504 `deadline_exceeded`; 55P03 is a retryable `LOCK_TIMEOUT`) | `application.properties` |
| Transaction timeout per attempt | 5 s | `pocketbank.transaction-timeout-seconds` |
| Retry policy | at most 5 attempts; before attempt k+1 a sleep of `random(0, min(200, 10 x 2^(k-1)))` ms, so the ceilings are 10, 20, 40, 80 ms between attempts 1-2, 2-3, 3-4, 4-5; only `RetryableTransferException` is retried | `application.properties`, `RetryPolicy`, `TransferService` |
| Deadlock detection | `deadlock_timeout=500ms` (PostgreSQL default 1 s) | `compose.yaml` |
| Statements per transfer, JDBC adapter, any strategy | 7 inside ONE transaction: key lookup, (CONDITIONAL_UPDATE: existence check; PESSIMISTIC ordered: one `FOR UPDATE` select; OPTIMISTIC: one versioned read), two account writes, `INSERT transfers`, two `INSERT ledger_entries`, then commit | `JdbcTransferEngine`, `JdbcSql` |
| Row writes per committed transfer | 2 account tuples, 1 transfer tuple, 2 ledger tuples = 5 tuple versions; 8 index entries on the insert side (`transfers` primary key and unique key index: 2; each ledger row: primary key, `(transfer_id, direction)`, `ledger_entries_account`: 3 x 2 = 6) | `schema.sql` (ESTIMATE of physical entries; verify with `pg_stat_user_tables`) |
| Money | `long` minor units; INR 500.00 = 50000; fixture total 2000000 | brief section 1 |

---

## 2. CMP-01: JDBC versus JPA on the same transfer contract

Decision record: [adr/ADR-010-jdbc-primary-jpa-comparison-variant.md](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md); related [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md). Scenario S03-11.

### 2.1 Hypothesis

H-01: both adapters satisfy the same `TransferEngine` contract and keep every invariant, so the choice is about cost and control, not correctness. Expected differences, all from reading the two engines: (a) the JPA adapter runs the idempotency pre-check in a SEPARATE read-only transaction, so a transfer costs about 2 committed transactions on JPA against 1 on JDBC; (b) the JPA `PESSIMISTIC` path issues two `SELECT ... FOR UPDATE` statements (one `em.find` per account, in lock order) where JDBC issues one ordered statement; (c) the JPA `CONDITIONAL_UPDATE` path uses the same native guarded `UPDATE ... RETURNING`, so its row writes equal the JDBC ones; (d) the JPA adapter cannot run the flawed baseline (`UNSAFE_READ_MODIFY_WRITE` gives 400 `unsupported_option`). This hypothesis is UNVERIFIED on Hibernate 7 (17 section 8 item 58; check C-12).

### 2.2 Alternatives

| Alternative | What writes a transfer | Control over SQL | Lock behaviour | Notes |
|---|---|---|---|---|
| JDBC (`JdbcClient` + `TransactionTemplate`), primary | all SQL in one class (`JdbcSql`), 7 statements in one transaction | total | explicit: the UPDATE or the `FOR UPDATE` statement takes the lock | one transaction per attempt; replay lookup is inside it |
| JPA (plain `EntityManager`, no Spring Data), comparison | native guarded UPDATEs for CONDITIONAL_UPDATE; `em.find(PESSIMISTIC_WRITE)` and `@Version` entities for the others | Hibernate decides flush order and statement shape; native SQL where the contract needs exactness | locks taken by the same SQL, hidden behind lock modes | pre-check in a read-only transaction, then the attempt transaction |
| Spring Data JPA repositories (not run) | derived queries and `save` | lowest | implicit | Not implemented: the project avoids repositories so the SQL stays reviewable. |
| jOOQ or MyBatis (not run) | generated or mapped SQL | high | explicit | Not implemented; same reasoning as JDBC with more compile-time safety. |

### 2.3 Setup (exact commands and scenario IDs)

Scripted: `bash scripts/run-scenario.sh S03-11` (self-restarting: it starts the application in lab mode with `--persistence jdbc`, runs 22 checks, restarts with `--persistence jpa`, runs the same 22 checks, restores the default mode; REPORT ONLY for counters, 45 fixed assertions on correctness and invariants).

Manual arms with the database-side proxy (run each arm three times in the order jdbc jpa jpa jdbc jdbc jpa):

```bash
bash scripts/start.sh --lab --persistence jdbc
bash scripts/seed.sh --accounts 10 > /dev/null
client --base "$B" --transfers 50 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 --seed 1 --key-prefix cmp01-warm-j > /dev/null
bash scripts/seed.sh --accounts 10 > /dev/null
statsreset; dbstat > .run/results/cmp01-jdbc-before.txt
client --base "$B" --transfers 500 --concurrency 10 --mode random-pairs --accounts 10 --amount 1000 --seed 101 --key-prefix cmp01-j-cu --expected-total 10000000 --lab-json '"strategy":"CONDITIONAL_UPDATE"' | tee .run/results/cmp01-jdbc-cu.txt
sleep 2; dbstat > .run/results/cmp01-jdbc-after.txt; stats
bash scripts/db.sh invariants
bash scripts/stop.sh
```

The JPA arm is the same block with `--persistence jpa` and key prefixes `cmp01-warm-p` and `cmp01-p-cu`. Repeat the measured block with `"strategy":"PESSIMISTIC"` and `"strategy":"OPTIMISTIC"` (prefixes `cmp01-j-pe`, `cmp01-j-op`, `cmp01-p-pe`, `cmp01-p-op`), reseeding between runs. Read `before` and `after` as `xact_commit|xact_rollback|tup_inserted|tup_updated|tup_fetched|blks_hit|blks_read` and subtract.

### 2.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 contract subset | `bash scripts/run-scenario.sh S03-11` | RUNNABLE | Same 22 checks on both adapters (healthy 201, replay 200, 422, injected failure rollback, mixed concurrency, OPTIMISTIC and PESSIMISTIC workloads, invariants). |
| V2 transactions and tuples per transfer, CONDITIONAL_UPDATE | the manual block above | RUNNABLE | Tests prediction P-01-1 and P-01-2. |
| V3 PESSIMISTIC | the block with `"strategy":"PESSIMISTIC"` | RUNNABLE | Tests P-01-3 (tuples fetched). |
| V4 OPTIMISTIC | the block with `"strategy":"OPTIMISTIC"` | RUNNABLE | Compares the hand-written `WHERE version = :v` with Hibernate's `@Version` check (a stale write is `OptimisticLockException`, mapped to `VERSION_CONFLICT`). |
| V5 capability gap | `bash scripts/start.sh --lab --persistence jpa`, then `curl -sS -w '\n%{http_code}\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp01-unsafe-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"strategy":"UNSAFE_READ_MODIFY_WRITE"}'` | RUNNABLE | Expected 400 `unsupported_option`; `GET /lab/persistence` lists `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC`. |
| V6 statement counts and Hibernate SQL logging per adapter | would need `log_statement` (superuser) or `spring.jpa.show-sql` | NOT RUNNABLE | `pg_stat_statements` is not installed, `pocketbank_app` cannot set `log_statement`, and `start.sh` scrubs ambient `SPRING_*` variables and has no flag for SQL logging. Edit `compose.yaml` or `application.properties` by hand if you accept leaving the shipped configuration (17 section 8 item 54). The transaction and tuple counters of V2 are the supported proxy. |
| V7 Spring Data repositories, jOOQ | not implemented | NOT RUNNABLE | No code exists. |

### 2.5 Equivalent requirement and workload

Same endpoint (`POST /lab/transfers`), same fields (`strategy` only), same fixture (10 accounts of 1000000), same amount (1000), same plan (seed 101), same pool (10), same heap, same PostgreSQL container, same invariants. What differs on purpose: `pocketbank.persistence` (adapter). The reads used by the auditor (`/accounts`, `/audit/reconciliation`) and the fixture reset use plain SQL for BOTH adapters, so only the transfer write path differs.

### 2.6 Semantic differences (read from the two engines)

| Aspect | JDBC | JPA |
|---|---|---|
| Transactions per transfer (no retry, new key) | 1 (the key lookup is the first statement inside it) | 2 (read-only pre-check transaction, then the attempt transaction) |
| Statements, CONDITIONAL_UPDATE | 7: key lookup, existence check, debit UPDATE, credit UPDATE, insert transfer, 2 ledger inserts | 7 plus one extra flush boundary; the pre-check statement is in the first transaction (ESTIMATE, Hibernate decides flush timing) |
| PESSIMISTIC, lock order ID | one `SELECT id, balance_minor ... ORDER BY id COLLATE "C" FOR UPDATE` | two `em.find(..., PESSIMISTIC_WRITE)` in id order |
| OPTIMISTIC conflict signal | `UPDATE ... WHERE id = :id AND version = :v` returns 0 rows, engine throws `RetryableTransferException(VERSION_CONFLICT)` | stale `@Version` at flush: `OptimisticLockException` or Spring's `OptimisticLockingFailureException`, mapped to `VERSION_CONFLICT` (exact type UNVERIFIED on Hibernate 7) |
| `UNSAFE_READ_MODIFY_WRITE` | supported (lab only) | 400 `unsupported_option` |
| Isolation | `TransactionTemplate.setIsolationLevel` per level | the same, through `JpaTransactionManager` with `HibernateJpaDialect` (check C-05) |
| Ledger insert | explicit insert, `bigserial` id | `IDENTITY`: the transfer row is flushed first, then each ledger entity is inserted at persist time |
| Idempotency race | unique violation on `transfers_idempotency_key_key`, re-read in a fresh transaction | SQLSTATE 23505 found in the cause chain, re-read in a new read transaction |

### 2.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-01-1 | `xact_commit` delta per committed transfer is about 1.0 on JDBC and about 2.0 on JPA (read-only transactions commit too). Other sessions inflate both: subtract an idle baseline measured the same way over 10 s. | MEDIUM |
| P-01-2 | `tup_updated` delta per committed transfer is 2 and `tup_inserted` is 3 on both adapters for CONDITIONAL_UPDATE (identical row writes). | HIGH |
| P-01-3 | `tup_fetched` per transfer is higher on JPA for PESSIMISTIC (two locked reads plus Hibernate's own selects) than on JDBC (one ordered read). | LOW |
| P-01-4 | Both adapters end every run with `total_ok=true`, `inv_total_ok=true`, `inv_ledger_ok=true`, `inv_paired_ok=true`, `inv_nonneg_ok=true`; the scenario prints `scenario_result=PASS` for the 45 assertions. | MEDIUM (UNVERIFIED on Hibernate 7) |
| P-01-5 | `elapsed_ms` for 500 transfers is within a factor of 1.5 of each other for CONDITIONAL_UPDATE (the work is database round trips on loopback) and JPA is slower, not faster. | LOW |
| P-01-6 | On OPTIMISTIC both adapters show `versionConflicts` above 0 on 10 accounts with 10 concurrent clients; JPA counts conflicts under the same label. | LOW |
| P-01-7 | V5 answers 400 `unsupported_option` for the unsafe strategy on JPA. | HIGH |

Reasoning for P-01-1 (ILLUSTRATIVE): `JpaTransferEngine.transfer` calls `replayOrConflict` (a read-only `TransactionTemplate`) before `templates.get(isolation).execute(...)`. Two connection checkouts per attempt also mean two chances to wait for the pool; with a pool of 10 and a 1000 ms connection timeout this matters only when the pool is saturated (CMP-04 and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section on the connection budget).

### 2.8 How to read the result

Subtract `before` from `after` for each adapter, divide by the committed count of `TransferClient`. If the transactions-per-transfer ratio is near 2, the JPA connection hold is the sum of two short holds plus the gap between them, which lowers the Little's Law ceiling N / W for the same pool. If the ratio is near 1 the Hibernate version batches or merges the pre-check, and P-01-1 is refuted: record it. A broken invariant on JPA only usually points at a flush or transaction boundary problem (check C-12).

### 2.9 Decision rule

| Question | Keep JDBC primary when | Prefer JPA when |
|---|---|---|
| Does the money path need exact, reviewable SQL? | always for the transfer write path (one class, 7 statements) | never for the guarded update; entities fit richer aggregates elsewhere |
| Is the extra transaction per transfer visible in `xact_commit` and the pool? | yes (P-01-1 holds): connection hold grows | the ratio is near 1 and the team values mapping |
| Does the team need the lab baseline? | yes: only JDBC offers `UNSAFE_READ_MODIFY_WRITE` | not needed |
| Are invariants equal on both? | prerequisite for any switch | prerequisite for any switch |

Reversal condition: a measured JPA throughput within 10 percent of JDBC with equal invariants and a team that cannot review SQL. The decision is defended in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

### 2.10 Counterexamples and threats to validity

- A read-heavy domain (statements, catalogue) gains from entity mapping and second-level caching; this comparison measures only the write path.
- `tup_fetched` and `blks_hit` include the pool's own housekeeping and any `db.sh` call; keep the terminal idle.
- Hibernate 7 behaviour of `UPDATE ... RETURNING` through `getResultList()` and of `Instant` binding is UNVERIFIED (17 section 8 item 58): a failure here is a defect to report, not a comparison result.
- The first request on each adapter pays class loading and Hibernate bootstrap; the warm-up discards it.

### 2.11 Results (blank)

| Run | Adapter | Strategy | transfers | committed | `xact_commit` delta | `tup_inserted` delta | `tup_updated` delta | `tup_fetched` delta | `elapsed_ms` | retries | total_ok | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | jdbc | CONDITIONAL_UPDATE | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | jpa | CONDITIONAL_UPDATE | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | jpa | CONDITIONAL_UPDATE | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | jdbc | CONDITIONAL_UPDATE | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | jdbc | PESSIMISTIC | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | jpa | PESSIMISTIC | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | jdbc | OPTIMISTIC | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | jpa | OPTIMISTIC | 500 |  |  |  |  |  |  |  |  | NOT EXECUTED |

---

## 3. CMP-02: indexed versus unindexed statement query

Decision records: [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md) (plans come from the real engine), [adr/ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md). Scenario S03-09.

### 3.1 Hypothesis

H-02: for a selective predicate with a sort and a limit, `SELECT ... WHERE account_id = :a ORDER BY id DESC LIMIT :n` on 100000 rows is read by a `Seq Scan` on the table without an index and by an `Index Scan` (or a `Bitmap Heap Scan`) on `plan_entries_idx_account (account_id, id DESC)` on the other. The indexed plan touches a handful of buffers; the unindexed one touches every page. The effect on the system is a longer connection hold time W, so a smaller pool bound N / W. This is the statement query of the product (`GET /accounts/{id}/ledger`, index `ledger_entries_account`), reproduced on a lab table.

### 3.2 Alternatives

| Alternative | Plan shape for the statement query | Write cost | Notes |
|---|---|---|---|
| No index (`plan_entries_noidx`) | `Seq Scan` with a filter, then a top-N `Sort` over about 100 matching rows | none | The planner has no other choice. |
| Composite index `(account_id, id DESC)` (`plan_entries_idx`) | `Index Scan` that returns rows already in `id DESC` order, stops after `limit` | one index entry per insert | Matches predicate AND sort, so no `Sort` node. This is the shape of `ledger_entries_account`. |
| Index on `account_id` only (V6 below) | `Bitmap Heap Scan` or `Index Scan` followed by a `Sort` | one index entry per insert | Finds the rows but still sorts; shows why the index must match the ORDER BY. |
| Covering or partial index, BRIN, materialised statement table (not run) | varies | varies | Named for completeness; not built. |

### 3.3 Setup (exact commands and scenario IDs)

```bash
bash scripts/start.sh --lab --pool 10
bash scripts/seed-plan-lab.sh
bash scripts/db.sh plan | tee .run/results/cmp02-plan.txt
curl -sS "$B/lab/statement?account=PL-0007&variant=unindexed&limit=20"
curl -sS "$B/lab/statement?account=PL-0007&variant=indexed&limit=20"
OUT="$(bash scripts/load.sh --name cmp02-unindexed -- --base "$B" --path '/lab/statement?account=PL-0007&variant=unindexed&limit=20' --users 10 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200 --label cmp02-unindexed)"; summ "$OUT"
stats
OUT="$(bash scripts/load.sh --name cmp02-indexed -- --base "$B" --path '/lab/statement?account=PL-0007&variant=indexed&limit=20' --users 10 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200 --label cmp02-indexed)"; summ "$OUT"
stats
bash scripts/stop.sh
```

Scripted: `bash scripts/run-scenario.sh S03-09` (needs the application in lab mode; it runs the seed, `db.sh plan`, and both `/lab/statement` variants; asserts `Seq Scan on plan_entries_noidx`, equal row counts of at least 1, and softly an index-based plan on the indexed table). Run the load arms in the order unindexed indexed indexed unindexed unindexed indexed.

### 3.4 Variants

| Variant | Commands | Label | Purpose |
|---|---|---|---|
| V1 plans | `bash scripts/seed-plan-lab.sh` then `bash scripts/db.sh plan` | RUNNABLE | `EXPLAIN (ANALYZE, BUFFERS)` on both tables; read `Seq Scan`, `Index Scan`, `Buffers: shared hit=... read=...`, `Execution Time`. |
| V2 one request each | the two `curl` lines above | RUNNABLE | `serverNanos` (application-side, includes the JDBC round trip on loopback) and `rows`; both variants must return the same `rows`. |
| V3 closed load, 10 users | the two `load.sh` blocks | RUNNABLE | Effect on `ok_per_s`, p95 and pool `active`. |
| V4 pool pressure | `stats` during the unindexed load, then `bash scripts/db.sh activity` | RUNNABLE | `pool.active` near 10 and `pending` above 0 for the unindexed arm only if the statement is slower than the HTTP overhead. |
| V5 ten times the rows (ad hoc, database only, commands in the block below) | `plan_big_noidx` with 1,000,000 rows, then `EXPLAIN (ANALYZE, BUFFERS)` | RUNNABLE (writes only a lab table inside the application schema; about 64 MB, ESTIMATE) | Shows the Seq Scan cost growing linearly with the table. `plan-lab.sql` hard-codes 100000 rows, so the shipped seed cannot do this. |
| V6 single-column index (ad hoc, commands in the block below) | `plan_acct_only` copy of `plan_entries_noidx` with an index on `account_id` only | RUNNABLE | A `Sort` node appears above the index access; compare buffers with the composite index. |
| V6b cleanup of V5 and V6 | the last block below | RUNNABLE | Drops the two ad hoc tables. |
| V7 stale statistics | `CREATE TABLE` and index without `ANALYZE`, then `EXPLAIN` | RUNNABLE but planner dependent | Left as an exercise: the plan may differ from V1; record it. |
| V8 production-sized ledger | a ledger of hundreds of millions of rows | NOT RUNNABLE | Needs disk and memory beyond the 512 MB container and the laptop; the arithmetic is in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) (query plan cost reasoning). |

Commands for V5, V6 and V6b (each is one `psql` session through `db.sh`, which runs `psql` inside the database container as `pocketbank_app` with the search path set to the schema `pocketbank`; `ON_ERROR_STOP` is on):

```bash
bash scripts/db.sh psql -- -c "DROP TABLE IF EXISTS plan_big_noidx" -c "CREATE TABLE plan_big_noidx AS SELECT g AS id, 'PL-' || lpad((((g - 1) % 1000) + 1)::text, 4, '0') AS account_id, 100 + (g % 9973) AS amount_minor, timestamptz '2025-01-01 00:00:00+00' + (g * interval '1 second') AS created_at FROM generate_series(1, 1000000) AS g" -c "ANALYZE plan_big_noidx"
bash scripts/db.sh psql -- -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM plan_big_noidx WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20"
bash scripts/db.sh psql -- -c "DROP TABLE IF EXISTS plan_acct_only" -c "CREATE TABLE plan_acct_only AS SELECT * FROM plan_entries_noidx" -c "CREATE INDEX plan_acct_only_account ON plan_acct_only (account_id)" -c "ANALYZE plan_acct_only"
bash scripts/db.sh psql -- -c "EXPLAIN (ANALYZE, BUFFERS) SELECT * FROM plan_acct_only WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20"
bash scripts/db.sh psql -- -c "DROP TABLE IF EXISTS plan_big_noidx" -c "DROP TABLE IF EXISTS plan_acct_only"
```

`plan_entries_noidx` must exist (run `bash scripts/seed-plan-lab.sh` first). Nothing here touches the bank tables.
### 3.5 Equivalent requirement and workload

Same SQL text (`SELECT ... WHERE account_id = :a ORDER BY id DESC LIMIT :limit`), same account (`PL-0007`, 100 rows), same limit (20), same 100000-row content (the second table is `INSERT ... SELECT` from the first, then `ANALYZE` on both), same pool, same HTTP path and JSON mapping. Only the index differs. The statement tables are separate from the bank tables and are not touched by `seed.sh`.

### 3.6 Semantic differences

| Aspect | Unindexed | Indexed |
|---|---|---|
| Rows read from disk or cache | all pages of the table | a few index pages plus the heap pages of the matching rows |
| Work grows with | table size (linear) | `log(table size)` plus the `limit` |
| Connection hold per request | long (CPU and buffer cache) | short |
| Cost of writes | none | one index entry per insert; `ledger_entries_account` is one of 3 indexes per ledger row |
| Plan stability | always `Seq Scan` | planner's choice: `Index Scan`, `Bitmap Heap Scan`, or `Seq Scan` on a tiny table or stale statistics (UNVERIFIED, check C-10) |

### 3.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-02-1 | `db.sh plan` shows `Seq Scan on plan_entries_noidx` with `Rows Removed by Filter` near 99900 (of 100000) and a top-N `Sort`. | HIGH |
| P-02-2 | The indexed table shows `Index Scan using plan_entries_idx_account` (or a bitmap plan) with `Index Cond: (account_id = 'PL-0007')` and no `Sort` node. | MEDIUM |
| P-02-3 | `Buffers` for the unindexed plan is about the table's page count (ESTIMATE 800 pages: 100000 rows at about 125 tuples per 8 KB page) and for the indexed plan about 20 to 30 buffers (3 index pages plus up to 20 heap pages, because the 100 rows of one account are interleaved across the whole heap). Ratio about 25x to 40x. | LOW |
| P-02-4 | `Execution Time` of the unindexed plan is at least 5x that of the indexed plan. | LOW |
| P-02-5 | Both `/lab/statement` answers return `rows` equal to 20. | HIGH |
| P-02-6 | Under the 10-user load, `ok_per_s(indexed) / ok_per_s(unindexed)` lies between 1.5 and 6, much smaller than the buffer ratio, because HTTP, JSON and Tomcat dominate the indexed request. | LOW |
| P-02-7 | V5 (1,000,000 rows) shows the unindexed `Execution Time` and `Buffers` growing about 10x against V1. | MEDIUM |
| P-02-8 | V6 shows a `Sort` node and more buffers than the composite index; the composite index has none. | MEDIUM |
| P-02-9 | S03-09 prints `scenario_result=PASS` (the soft check on the indexed plan prints a NOTE, never a failure, if the planner chose otherwise). | MEDIUM |

Reasoning for P-02-3 (ILLUSTRATIVE, ESTIMATE): a heap tuple is about 24 bytes of header plus 8 (id) + 8 (text, short varlena) + 8 (amount) + 8 (timestamp) = 56 bytes, about 60 with alignment and 4 for the line pointer, so about 125 tuples per 8 KB page after the page header: 100000 / 125 = 800 pages. The planner's default Seq Scan cost is 800 x 1.0 (page) + 100000 x 0.01 (tuple) + 100000 x 0.0025 (filter) = 2050 cost units; the indexed plan costs a few tens. With the default `random_page_cost` of 4 and 20 random heap fetches the planner still prefers the index for 100 matching rows.

### 3.8 How to read the result

Read the plan bottom-up. `Seq Scan` with a large `Rows Removed by Filter` on a selective predicate is the warning sign. Compare `Buffers: shared hit` plus `read` (work) before comparing `Execution Time` (which is noisy on a laptop). Multiply the statement's connection hold by the offered rate to get busy connections (Little's Law, L = lambda x W) and compare with the pool: this is how an unindexed statement eats the connection budget. If the indexed arm shows `Seq Scan`, the table is too small, statistics are stale, or the query shape differs; record it (check C-10).

### 3.9 Decision rule

| Question | Add the index when | Do not add it when |
|---|---|---|
| Is the predicate selective (a few rows of many) and run often? | yes, and the plan shows `Seq Scan` | the table is tiny or the predicate returns most rows |
| Does the index match predicate AND sort? | create `(account_id, id DESC)`, not `(account_id)` | an existing index already serves the order |
| Is the write amplification acceptable? | the ledger insert rate times one more index entry fits the write budget ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) | writes are the bottleneck and reads are rare (batch the report instead) |
| Evidence required | `EXPLAIN (ANALYZE, BUFFERS)` on production-sized data, re-checked after growth | a plan on a toy table |

### 3.10 Counterexamples and threats to validity

- On a table that fits one page the planner correctly prefers the `Seq Scan`; an index would add work.
- The OS and PostgreSQL caches make the second run faster than the first; the plan reports `shared hit` when pages are cached, so compare `hit + read`, not time alone.
- The 100000-row tables are separate objects: statistics, bloat and cache residency differ from the real ledger.
- A statement timeout of 5 s (init SQL) would cut a pathological scan; the lab data is far below it.

### 3.11 Results (blank)

| Run | Variant | Plan node | `shared hit` | `shared read` | Execution Time (ms) | `serverNanos` | `ok_per_s` | p95 (ms) | pool `active` (peak seen) | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | V1 unindexed |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | V1 indexed |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | V3 unindexed, 10 users |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | V3 indexed, 10 users |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | V3 indexed, 10 users |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | V3 unindexed, 10 users |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | V5 1,000,000 rows unindexed |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | V6 single-column index |  |  |  |  |  |  |  |  | NOT EXECUTED |

---

## 4. CMP-03: isolation levels READ COMMITTED, REPEATABLE READ, SERIALIZABLE

Decision records: [adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md), [adr/ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md). Scenarios S03-03 and S03-08.

### 4.1 Hypothesis

H-03: (a) at READ COMMITTED a transaction that reads the same row twice can see two different values (non-repeatable read) and the flawed read-modify-write loses updates; (b) at REPEATABLE READ (PostgreSQL snapshot isolation) the non-repeatable read disappears, a concurrent writer of the same row aborts with SQLSTATE 40001 and the service retries to a correct result, but write skew (two transactions each check a rule over two rows and each write a DIFFERENT row) still happens; (c) at SERIALIZABLE one of the two write-skew transactions aborts with 40001; (d) the price of the stronger levels, even for the CORRECT default strategy, is retries: conflicts that READ COMMITTED resolves by waiting on a row lock become 40001 aborts.

### 4.2 Alternatives

| Level (PostgreSQL 16) | What a transaction sees | Conflict on the same row | Write skew | Cost |
|---|---|---|---|---|
| READ COMMITTED (default, `pocketbank.transfer.isolation`) | a new snapshot per STATEMENT | waits for the row lock, then re-evaluates the predicate on the new row version | possible | none beyond the lock wait |
| REPEATABLE READ | one snapshot per TRANSACTION | 40001 "could not serialize access due to concurrent update" | possible | retries |
| SERIALIZABLE | one snapshot plus predicate (SIREAD) tracking | 40001, also for dependencies without a direct row conflict | prevented (one transaction aborts) | retries and tracking memory; false positives possible |
| `SELECT ... FOR UPDATE` or an advisory lock at READ COMMITTED (not run as an isolation arm) | explicit lock on the rows a rule depends on | waits | prevented for the locked rows | lock hold time; the PESSIMISTIC strategy is the transfer's form of this |

### 4.3 Setup (exact commands and scenario IDs)

Probe arms (deterministic by construction: barriers, never sleeps):

```bash
bash scripts/start.sh --lab
bash scripts/seed.sh > /dev/null
curl -sS "$B/lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED"
curl -sS "$B/lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ"
curl -sS "$B/lab/isolation-probe?scenario=non-repeatable-read&isolation=SERIALIZABLE"
curl -sS "$B/lab/isolation-probe?scenario=write-skew&isolation=READ_COMMITTED"
curl -sS "$B/lab/isolation-probe?scenario=write-skew&isolation=REPEATABLE_READ"
curl -sS "$B/lab/isolation-probe?scenario=write-skew&isolation=SERIALIZABLE"
```

Cost arms: the CORRECT default strategy at the three levels under the same contended load (two accounts, 20 threads, so every transfer meets another on the same rows):

```bash
for ISO in READ_COMMITTED REPEATABLE_READ SERIALIZABLE; do
  bash scripts/seed.sh --accounts 2 > /dev/null
  statsreset
  client --base "$B" --transfers 200 --concurrency 20 --mode mixed --accounts 2 --amount 50000 --seed 303 --key-prefix "cmp03-$ISO" --expected-total 2000000 --lab-json "\"isolation\":\"$ISO\"" | tee ".run/results/cmp03-cu-$ISO.txt"
  stats
  bash scripts/db.sh invariants
done
bash scripts/stop.sh
```

Scripted: `bash scripts/run-scenario.sh S03-08` (four probes, 10 assertions; needs lab mode with the jdbc adapter per its header) and `bash scripts/run-scenario.sh S03-03` (restarts the application itself: `UNSAFE_READ_MODIFY_WRITE` with `gapMs` 150 at READ COMMITTED up to 5 rounds, then at REPEATABLE_READ, SERIALIZABLE, and the corrected default; only the three correct runs are asserted).

### 4.4 Variants

| Variant | Commands | Label |
|---|---|---|
| V1 non-repeatable read, three levels | the first three probe lines | RUNNABLE |
| V2 write skew, three levels | the last three probe lines | RUNNABLE |
| V3 CONDITIONAL_UPDATE under the three levels | the cost-arm loop | RUNNABLE |
| V4 UNSAFE strategy at the three levels | `bash scripts/run-scenario.sh S03-03` (part A at READ COMMITTED, parts B and C at REPEATABLE_READ and SERIALIZABLE) | RUNNABLE |
| V5 deterministic proof of the same facts | `bash scripts/test.sh` runs `UnsafeAndIsolationTest` (13 tests: non-repeatable read at the three levels, write skew at READ COMMITTED, REPEATABLE_READ and SERIALIZABLE, the unsafe pair at the three levels); the tests use barriers, not sleeps | RUNNABLE (needs Maven, Docker, internet once; the count 13 is PREDICTED by reading) |
| V6 confirm the level reached PostgreSQL | `SHOW transaction_isolation` inside the probe's transaction | NOT RUNNABLE from the shell: the statement must run inside the application's transaction; check C-05 is verified by the probe's results and by `UnsafeAndIsolationTest` |
| V7 MongoDB isolation | the Mongo variant ignores `isolation` and reports `SNAPSHOT` (NONE for non-transactional); the probe answers 400 `unsupported_option` on the mongo adapter | NOT RUNNABLE (no isolation choice to compare; UNVERIFIED) |

### 4.5 Equivalent requirement and workload

Same endpoint (`/lab/isolation-probe` or `/lab/transfers`), same rule ("the sum of `lab_joint` rows J1 and J2 must stay at or above 0", rows start at 100 each, each transaction subtracts 150), same fixture (`ACC-A`, `ACC-B`, 1000000 each), same transfers (seed 303), same pool (10). The probe needs at least 3 pool connections and refuses a pool below 3 (17 section 8 item 15); every non-repeatable-read run permanently adds one transfer of 1 minor unit between `ACC-B` and `ACC-A` (item 63, reconciliation stays ok). Only `isolation` differs.

### 4.6 Semantic differences (what the engine does)

| Event | READ COMMITTED | REPEATABLE READ | SERIALIZABLE |
|---|---|---|---|
| T1 reads ACC-A, T2 commits a change to ACC-A, T1 reads ACC-A again | second read differs (anomaly) | same value | same value |
| Two transfers update the same account row | the second waits, then proceeds on the new value (CONDITIONAL_UPDATE re-checks `balance_minor >= :a` on the new version) | the second aborts with 40001; service sleeps 0..10 ms and retries (`serializationFailures` +1) | as REPEATABLE READ, plus aborts from rw-dependencies |
| Write skew on two rows | both commit, rule broken | both commit, rule broken | the second transaction aborts with 40001 (`secondTransaction":"aborted_40001"`) |
| UNSAFE read-modify-write with a gap | lost update, `INV-LEDGER` broken | 40001, retried, consistent | 40001, retried, consistent |

### 4.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-03-1 | `non-repeatable-read` at READ COMMITTED: `anomalyObserved=true`; at REPEATABLE_READ and SERIALIZABLE: `false`. | HIGH by construction, MEDIUM until C-05 is verified |
| P-03-2 | `write-skew` at READ COMMITTED and REPEATABLE_READ: `anomalyObserved=true` (final sum below 0) and `secondTransaction":"committed"`; at SERIALIZABLE: `anomalyObserved=false` and `secondTransaction":"aborted_40001"`. | MEDIUM |
| P-03-3 | V3 at READ COMMITTED: `serializationFailures` 0, `retries` 0, `exhausted` 0, `total_ok=true`. | HIGH |
| P-03-4 | V3 at REPEATABLE_READ: `serializationFailures` above 0 (two or more of the 20 threads collide on the same two rows), `retries` equal to the sum of retryable failures minus exhausted, `total_ok=true`, and `attempts_max` above 1. | MEDIUM |
| P-03-5 | V3 at SERIALIZABLE: `serializationFailures` at least that of REPEATABLE_READ; `exhausted` may be above 0 (503 `try_again`, money NOT moved); `total_ok=true`. | LOW |
| P-03-6 | `elapsed_ms(READ_COMMITTED)` is the smallest of the three; REPEATABLE_READ and SERIALIZABLE are slower because aborted attempts are redone. | LOW |
| P-03-7 | S03-03 prints `lost_update_baseline=reproduced` within 5 rounds (not asserted: timing dependent, 17 section 8 item 14); the three correct runs assert `total_ok`, reconciliation and SQL invariants. | MEDIUM |
| P-03-8 | S03-08 prints `scenario_result=PASS` with 10 assertions. | MEDIUM |

Reasoning for P-03-4 (ILLUSTRATIVE): with 20 threads on 2 accounts and a pool of 10, up to 10 transfers are in flight and every one touches both rows. At READ COMMITTED they queue on the first row lock (about 4 to 5 ms each, see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)); at REPEATABLE READ, a transaction whose snapshot predates a concurrent commit on the row it wants aborts instead of waiting, so almost every overlap becomes a retry. The retry budget is 5 attempts with jitter ceilings of 10, 20, 40 and 80 ms: the number of attempts needed is the number of times a transaction loses the race to a faster one.

### 4.8 How to read the result

`anomalyObserved` is the evidence of the anomaly; `secondTransaction` shows whether the engine aborted a transaction. For the cost arms read the counters in this order: `serializationFailures` (retryable 40001), `retries`, `exhausted` (503 `try_again`), then `attempts_total` and `attempts_max` of the client, then `elapsed_ms`. A correct strategy with a strong isolation level still ends consistent (`total_ok=true`); what you pay is attempts. If READ COMMITTED shows no anomaly in the probe, the isolation did not reach PostgreSQL (check C-05).

### 4.9 Decision rule

| Rule to protect | Weakest level that preserves it |
|---|---|
| "a balance never goes negative" (single row) | READ COMMITTED with the guarded UPDATE (the check and the write are one statement under the row lock) |
| "a transfer is applied exactly once" | READ COMMITTED with the unique idempotency key (the constraint decides) |
| "the sum over several rows stays at or above a bound" (joint account, daily limit across accounts) | SERIALIZABLE with a bounded retry on 40001, or an explicit lock on every row the rule reads |
| A report that must see one consistent snapshot of many statements | REPEATABLE READ, read-only |

Decision: keep READ COMMITTED as the default (ADR-007), because the money rule is a single-row conditional update; use SERIALIZABLE only for a multi-row rule, always with the shared retry policy. Reversal condition: a new multi-row rule appears (daily limit across accounts) and a lock-based design costs more than the measured retry rate of V3 at SERIALIZABLE.

### 4.10 Counterexamples and threats to validity

- A hot, long transaction at SERIALIZABLE aborts almost always; the retry budget then exhausts. Isolation is not a substitute for short transactions.
- The probe's anomalies are deterministic, but the transfer-level counters are not: they depend on thread timing.
- `non-repeatable-read` runs add one 1-minor-unit transfer each (item 63): reseed before a cost arm.
- PostgreSQL's REPEATABLE READ is stronger than the SQL standard's (it also prevents phantoms): conclusions about "REPEATABLE READ" here are PostgreSQL conclusions only.
- The isolation probe is documented as JDBC only in the brief but the controller accepts the jpa adapter too (reported to the author of 17); S03-08 requires jdbc in its header.

### 4.11 Results (blank)

| Run | Arm | Isolation | anomalyObserved / total_ok | secondTransaction | serializationFailures | retries | exhausted | attempts_max | elapsed_ms | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | probe non-repeatable-read | READ_COMMITTED |  |  | not applicable | not applicable | not applicable | not applicable | not applicable | NOT EXECUTED |
| 2 | probe non-repeatable-read | REPEATABLE_READ |  |  | not applicable | not applicable | not applicable | not applicable | not applicable | NOT EXECUTED |
| 3 | probe write-skew | REPEATABLE_READ |  |  | not applicable | not applicable | not applicable | not applicable | not applicable | NOT EXECUTED |
| 4 | probe write-skew | SERIALIZABLE |  |  | not applicable | not applicable | not applicable | not applicable | not applicable | NOT EXECUTED |
| 5 | CONDITIONAL_UPDATE, 200 transfers | READ_COMMITTED |  | not applicable |  |  |  |  |  | NOT EXECUTED |
| 6 | CONDITIONAL_UPDATE, 200 transfers | REPEATABLE_READ |  | not applicable |  |  |  |  |  | NOT EXECUTED |
| 7 | CONDITIONAL_UPDATE, 200 transfers | SERIALIZABLE |  | not applicable |  |  |  |  |  | NOT EXECUTED |
| 8 | CONDITIONAL_UPDATE, 200 transfers | READ_COMMITTED |  | not applicable |  |  |  |  |  | NOT EXECUTED |

---

## 5. CMP-04: optimistic versus pessimistic versus conditional update, low and high contention

Decision records: [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md), [adr/ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md). Scenario S03-07.

### 5.1 Hypothesis

H-04: (a) `CONDITIONAL_UPDATE` and `PESSIMISTIC` never raise a version conflict and, with lock order ID, never deadlock, at any contention; on a hot row they serialise behind one row lock, so throughput is bounded by 1 / (lock hold time) but every request eventually commits; (b) `OPTIMISTIC` is cheapest when two transfers rarely touch the same account and degrades into a retry storm on a hot row, where each round commits one transfer and the others retry, so attempts per committed transfer grow with the number of contenders and some requests exhaust their 5 attempts (503 `try_again`, money NOT moved); (c) at READ COMMITTED the optimistic write still WAITS on the row lock held by the winner and only then fails its `version = :v` predicate, so the loser pays both the wait and the retry.

### 5.2 Alternatives

| Strategy | Where the lock is taken | Funds check | Conflict signal | Statements per transfer (JDBC) |
|---|---|---|---|---|
| `CONDITIONAL_UPDATE` (default) | by the debit `UPDATE ... WHERE balance_minor >= :a`, smaller id first | in the same statement | none needed (0 rows is `insufficient_funds` after an existence check) | 7 |
| `PESSIMISTIC` | `SELECT ... WHERE id IN (:a,:b) ORDER BY id COLLATE "C" FOR UPDATE` (ID) or two single-row selects (REQUEST) | in Java under the locks | none | 7 |
| `OPTIMISTIC` | by the two `UPDATE ... WHERE id = :id AND version = :v`, no lock before | in Java from an unlocked read | 0 rows: `RetryableTransferException(VERSION_CONFLICT)` | 7 |
| `UNSAFE_READ_MODIFY_WRITE` (lab only) | by the two absolute-value updates | in Java from an unlocked read | none (flaw): CMP-08 | 7 |

All three correct strategies run the SAME number of statements, so differences in elapsed time come from WHEN the row locks are taken, HOW LONG they are held and HOW MANY attempts are wasted, not from round trips.

### 5.3 Setup (exact commands and scenario IDs)

Scripted: `bash scripts/start.sh --lab` then `bash scripts/run-scenario.sh S03-07` (10 accounts, 200 transfers, 20 threads, amount 1000, the six runs strategy x profile; 20 assertions on invariants only; counters are REPORT ONLY).

Manual arms with three contention levels (profiles L1 and L2 use `random-pairs`, profile H uses `hot-account`: every transfer goes TO `ACC-A` from a random other account):

```bash
bash scripts/start.sh --lab
for STRAT in CONDITIONAL_UPDATE PESSIMISTIC OPTIMISTIC; do
  for PROFILE in L1 L2 H; do
    case "$PROFILE" in
      L1) ACCTS=20; MODE=random-pairs; CONC=4 ;;
      L2) ACCTS=10; MODE=random-pairs; CONC=20 ;;
      H)  ACCTS=10; MODE=hot-account;  CONC=20 ;;
    esac
    bash scripts/seed.sh --accounts "$ACCTS" > /dev/null
    statsreset
    client --base "$B" --transfers 200 --concurrency "$CONC" --mode "$MODE" --accounts "$ACCTS" --amount 1000 --seed 307 --key-prefix "cmp04-${STRAT:0:4}${PROFILE}" --expected-total "$((ACCTS * 1000000))" --lab-json "\"strategy\":\"$STRAT\"" | tee ".run/results/cmp04-$STRAT-$PROFILE.txt"
    stats
    bash scripts/db.sh invariants
  done
done
bash scripts/stop.sh
```

The key prefix is 4 strategy letters plus the profile (at most 11 characters, well inside the 2..58 limit). Run the whole loop three times in the order given, reversing the strategy order on the second pass.

### 5.4 Variants

| Variant | Commands | Label |
|---|---|---|
| V1 S03-07 scripted | `bash scripts/run-scenario.sh S03-07` | RUNNABLE |
| V2 loop above, profiles L1 (20 accounts, 4 clients), L2 (10 accounts, 20 clients), H (hot account, 20 clients) | the loop | RUNNABLE |
| V3 bounded retry storm | `bash scripts/stop.sh; bash scripts/start.sh --lab --max-attempts 2`, then the H profile with `OPTIMISTIC` | RUNNABLE: fewer attempts, more `exhausted` and 503 `try_again` |
| V4 smaller pool | `bash scripts/start.sh --lab --pool 3`, then the H profile with `PESSIMISTIC` | RUNNABLE: at most 3 transfers in flight, so a lock convoy cannot hold more than 3 connections |
| V5 hot-account queue visible | during H with `PESSIMISTIC`, in a second terminal: `bash scripts/db.sh locks` | RUNNABLE: `waiting_sessions` above 0 and one `blocking_pids` entry |
| V6 hot account WITH a gap | `client ... --mode hot-account --lab-json '"strategy":"PESSIMISTIC","gapMs":50'` | RUNNABLE: the lock hold grows by 50 ms, the ceiling falls to about 1 / 0.055 per second (arithmetic in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) |
| V7 jpa adapter | the loop after `--persistence jpa` | RUNNABLE (CMP-01 describes the engine differences) |
| V8 mongo adapter | `CONDITIONAL_UPDATE` and `OPTIMISTIC` only | UNVERIFIED, see CMP-05; `PESSIMISTIC` is NOT RUNNABLE there (400 `unsupported_option`) |
| V9 `SELECT ... FOR UPDATE SKIP LOCKED`, advisory locks, sharded balances | not implemented | NOT RUNNABLE |

### 5.5 Equivalent requirement and workload

Same endpoint (`POST /lab/transfers`), same amount (1000, so no `insufficient_funds` under 200 transfers), same seed, same pool (10), same isolation (READ COMMITTED), same lock order (ID), same invariants asserted after every run, counters reset before every run. `hot-account` sends every transfer TO `ACC-A`, which is the SMALLEST id: with lock order ID the hot row is locked FIRST in every transfer, so its lock is held for the whole remainder of the transaction (the longest possible hold for a hot row; a hot account with the largest id would be locked last and held for less, see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)).

### 5.6 Semantic differences

| Aspect | CONDITIONAL_UPDATE | PESSIMISTIC | OPTIMISTIC |
|---|---|---|---|
| Waiting on a hot row | at the UPDATE | at the `FOR UPDATE` select | at the versioned UPDATE, followed by a failed predicate |
| Lock hold on the first row | from the debit UPDATE (statement 3 of 7) to commit | from the select (statement 2 of 7) to commit, so slightly longer | from the first versioned write (statement 3) to commit |
| Wasted work on conflict | none | none | the attempt up to the failed write, plus the backoff 0..10, 0..20, 0..40, 0..80 ms |
| Retries | only for 40001, 40P01, 55P03 | same | additionally `VERSION_CONFLICT` |
| Failure under overload | `db_busy` when the pool is exhausted by lock waiters, `try_again` after `lock_timeout` | same | `try_again` after 5 lost races |
| Counters | `retries`, `serializationFailures`, `deadlocks`, `lockTimeouts` | same | plus `versionConflicts` |

### 5.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-04-1 | CONDITIONAL_UPDATE and PESSIMISTIC: `versionConflicts` 0, `retries` 0, `deadlocks` 0, `exhausted` 0 in L1, L2 and H; `committed` 200; `total_ok=true`. | HIGH for `versionConflicts` and `deadlocks` (by construction), MEDIUM for `retries` and `exhausted` |
| P-04-2 | OPTIMISTIC in L1 (20 accounts, 4 clients): few conflicts. Estimate of the conflict probability per attempt p = (probability two transfers share an account) x (other transfers in flight) x (fraction of the cycle a competitor holds or is about to take the row): with 20 accounts the sharing probability is 1 - C(18,2)/C(20,2) = 1 - 153/190 = 0.195, 3 others in flight, fraction about 0.65 gives an expected 0.38 conflicts per attempt, about 32 percent of attempts affected. | LOW |
| P-04-3 | OPTIMISTIC in L2 (10 accounts, up to 10 in flight, the pool): sharing probability 1 - C(8,2)/C(10,2) = 1 - 28/45 = 0.378, 9 others in flight, fraction 0.65 gives an expected 2.2 conflicts per attempt: `versionConflicts` is a large fraction of the 200 transfers' attempts and `attempts_max` is 3 or more. "Low contention" with 10 accounts and 10 in-flight transfers is NOT low. | LOW |
| P-04-4 | OPTIMISTIC in H (every transfer touches `ACC-A`): synchronous worst case with 10 contenders: one commit per round, rounds of 10, 9, 8, 7, 6 attempts, then 5 requests exhaust: 40 attempts for 5 commits (8 attempts per commit), `exhausted` 5 per wave of 10 (503 `try_again`). Jitter spreads the contenders and moves the real numbers between 1 and this bound. `versionConflicts` in H is the highest of the nine runs. | MEDIUM for the ordering, LOW for the numbers |
| P-04-5 | `elapsed_ms` in H: PESSIMISTIC about equal to CONDITIONAL_UPDATE (both serialise); OPTIMISTIC larger (wasted attempts plus the same lock waits). | LOW |
| P-04-6 | In H the lock queue holds the pool: `db.sh activity` during PESSIMISTIC or CONDITIONAL_UPDATE shows `waiting_sessions` near 9 and `active_sessions` 10; unrelated reads with the same pool would see 503 `db_busy` after 1000 ms (a convoy; see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)). | MEDIUM |
| P-04-7 | V3 (`--max-attempts 2`): `exhausted` rises sharply for OPTIMISTIC in H and stays 0 for the other strategies. | MEDIUM |
| P-04-8 | S03-07 prints `scenario_result=PASS` with 20 assertions (it never asserts counters). | MEDIUM |

Reasoning for P-04-4 (ILLUSTRATIVE): in a perfectly synchronised wave, all contenders read version v, the first writer commits v+1, and the remaining writers find 0 rows and retry. A transfer exhausts after 5 lost rounds, so of 10 contenders only the first 5 rounds commit one each: attempts 10 + 9 + 8 + 7 + 6 = 40, commits 5, exhausted 5. For contrast CONDITIONAL_UPDATE needs 10 attempts for 10 commits (amplification 1.0). The full-jitter backoff (ceiling 10 ms after the first failure, 20, 40, 80) desynchronises the retries, which is why the observed amplification should fall below the synchronous bound.

### 5.8 How to read the result

Per run read `committed`, `try_again`, `insufficient`, `other` (they partition the 200 transfers), then the server counters (`retries`, `versionConflicts`, `serializationFailures`, `deadlocks`, `lockTimeouts`, `exhausted`), then `attempts_total` divided by `committed` (attempts per commit) and `elapsed_ms`. Compute `amplification = attempts / committed` from `stats` (`attempts` and `committed`). A high amplification with a small `exhausted` is a retry storm that the budget absorbed; a high `exhausted` means customers see 503. `try_again` is a failure for the SLO ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)) even though money did not move.

### 5.9 Decision rule

| Access pattern | Choose | Because |
|---|---|---|
| Many accounts, rare overlap, short transactions | CONDITIONAL_UPDATE (default); OPTIMISTIC is acceptable but buys nothing here | the guarded UPDATE is already one statement; OPTIMISTIC adds a read and a retry path |
| One hot account (merchant, fee account) | CONDITIONAL_UPDATE or PESSIMISTIC with the shortest possible transaction, never OPTIMISTIC | optimistic turns a hot row into a retry storm |
| Rule that spans rows the update does not touch | PESSIMISTIC (lock every row the rule reads) or SERIALIZABLE (CMP-03) | a conditional update cannot see them |
| The hot row cannot sustain the offered rate | remove the hot row: split balances, ledger-only append with asynchronous projection, batching | no locking style beats 1 / lock hold |

Evidence required: amplification and `exhausted` at the planned peak from [11-PERFORMANCE.md](11-PERFORMANCE.md) profiles; the conflict counter as a standing alarm for a new hot spot. Reversal condition: contention measured below 1 percent conflicts at the planned peak and a need for a read that cannot be a conditional update (then OPTIMISTIC is acceptable).

### 5.10 Counterexamples and threats to validity

- Optimistic locking is the right tool for a long human edit (read, think, write back minutes later), where holding a lock would be wrong; transfers are not that.
- With a pool of 10 and 20 client threads, in-flight concurrency is at most 10: raising `--concurrency` above the pool changes queueing at the pool, not the lock conflict rate.
- 200 transfers is a short run on a cold-ish JVM; the first wave is more synchronised than steady state, which exaggerates the storm. Repeat and discard the first.
- `hot-account` needs the other accounts to hold money: with the fixture balance of 1000000 and amount 1000 no `insufficient_funds` is expected.
- `try_again` leaves the money where it was; a client that retries with a NEW key after a timeout can double-pay (17 section 8 item 18): the clients here never do.

### 5.11 Results (blank)

| Run | Strategy | Profile | committed | try_again | insufficient | other | attempts (stats) | retries | versionConflicts | exhausted | deadlocks | elapsed_ms | total_ok | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | CONDITIONAL_UPDATE | L1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | PESSIMISTIC | L1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | OPTIMISTIC | L1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | CONDITIONAL_UPDATE | L2 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | PESSIMISTIC | L2 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | OPTIMISTIC | L2 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | CONDITIONAL_UPDATE | H |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | PESSIMISTIC | H |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 9 | OPTIMISTIC | H |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 10 | OPTIMISTIC, `--max-attempts 2` | H |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

---

## 6. CMP-05: PostgreSQL versus a MongoDB replica-set transfer variant (UNVERIFIED)

Everything on the MongoDB side of this comparison is UNVERIFIED: the image, the keyfile and authentication, the replica-set initialisation, the `mongodb-driver-sync` version, transaction behaviour, the transfer engine and its reconciliation (17 section 8 items 16 and 17; checks C-13 and C-14). The comparison is about transaction scope, retry behaviour and modelling cost. It makes NO claim that MongoDB lacks ACID: multi-document transactions work on a replica set, which is why the container runs a one-member replica set `rs0`.

Decision record: [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md). Scenario S03-12 (UNVERIFIED).

### 6.1 Hypothesis

H-05 (UNVERIFIED): the SAME transfer invariants (INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG, INV-ONCE) hold on both stores when the debit, the credit, the transfer record and the two ledger entries are written in ONE transaction. The differences are in how the system behaves under contention and what the model costs: (a) PostgreSQL waits on a row lock and then proceeds; MongoDB detects a write-write conflict immediately (`WriteConflict`, labelled transient) and aborts, so conflicts show up as retries (`mongoTransient`) rather than as waits; (b) the Mongo engine takes ledger ids from ONE counter document that every transaction increments, a global hot spot that makes concurrent Mongo transfers retry even on different accounts (17 section 8 item 51); (c) MongoDB has no isolation choice per transaction here (snapshot reads, majority writes) and no `PESSIMISTIC` strategy; (d) the cost of the document model is that constraints (unique key, foreign keys, CHECKs, the append-only trigger) become application code or collection validators.

### 6.2 Alternatives

| Alternative | Transaction scope | Constraints | Notes |
|---|---|---|---|
| PostgreSQL, one transaction, row locks (primary) | one transaction at the requested isolation | CHECKs, foreign keys, unique keys, append-only triggers in the database | The default. |
| MongoDB 7 replica set, multi-document transaction (`ClientSession`, readConcern `snapshot`, writeConcern `majority`) (UNVERIFIED) | one session transaction over 5 documents in 3 collections | unique index on the idempotency key; everything else in application code | Needs a replica set (single member here). |
| MongoDB without a transaction (`transactional=false`) (UNVERIFIED) | none: independent writes, each durable on its own | as above | Exists only to demonstrate partial failure (CMP-07). Isolation is reported as `NONE`. |
| MongoDB sharded cluster, embedded balance with ledger array, change streams (not run) | varies | varies | Not built; named so the decision is not mistaken for "MongoDB is unsuitable". |

### 6.3 Setup (exact commands and scenario IDs; all UNVERIFIED on the MongoDB side)

```bash
bash scripts/db-up.sh --mongo
bash scripts/start.sh --lab --persistence mongo
curl -sS "$B/lab/persistence"
bash scripts/seed.sh > /dev/null
statsreset
client --base "$B" --transfers 100 --concurrency 10 --mode mixed --accounts 2 --amount 50000 --seed 12 --key-prefix cmp05-mongo --expected-total 2000000 | tee .run/results/cmp05-mongo-mixed.txt
stats
recon
bash scripts/db.sh mongo -- 'printjson(db.counters.find().toArray())'
bash scripts/stop.sh
bash scripts/start.sh --lab --persistence jdbc
bash scripts/seed.sh > /dev/null
statsreset
client --base "$B" --transfers 100 --concurrency 10 --mode mixed --accounts 2 --amount 50000 --seed 12 --key-prefix cmp05-pg --expected-total 2000000 | tee .run/results/cmp05-pg-mixed.txt
stats
recon
bash scripts/stop.sh
```

Scripted: `bash scripts/db-up.sh --mongo` then `bash scripts/run-scenario.sh S03-12` (self-restarting; SKIPPED, never PASS, when the Mongo container is not running; 22 fixed assertions on invariants, the concurrent counters are REPORTED). `db.sh mongo` takes at most one JavaScript string after `--` (17 section 8 item 55) and authenticates from the container's own environment, so no password is on a command line (UNVERIFIED that mongosh exposes `process.env`, check C-13). The collection name `counters` follows `MongoDocs.COUNTERS` (verify the document name on the Mac).

### 6.4 Variants

| Variant | Commands | Label |
|---|---|---|
| V1 transactional invariants, mixed load | the block above (mongo arm, then jdbc arm) | UNVERIFIED (Mongo), RUNNABLE (PostgreSQL) |
| V2 hot account on both stores | `--mode hot-account --accounts 10` after `bash scripts/seed.sh --accounts 10` on each adapter | UNVERIFIED (Mongo) |
| V3 replay and idempotency | `bash scripts/run-scenario.sh S03-12` (healthy, replay 200 `replayed:true`, 422) | UNVERIFIED (Mongo) |
| V4 ledger-counter hot spot | V2 with `random-pairs` over 20 accounts: on PostgreSQL different pairs never touch the same rows; on Mongo every transaction writes the one counter document | UNVERIFIED (Mongo) |
| V5 partial failure | CMP-07 | UNVERIFIED (Mongo) |
| V6 `PESSIMISTIC`, `UNSAFE_READ_MODIFY_WRITE` on Mongo | `curl` to `/lab/transfers` with `"strategy":"PESSIMISTIC"` | answers 400 `unsupported_option`; the strategies are NOT RUNNABLE on Mongo (there are no row locks to take) |
| V7 isolation probe, plan lab on Mongo | `/lab/isolation-probe`, `/lab/statement` | NOT RUNNABLE on the mongo adapter (the probe answers 400 `unsupported_option`; the plan tables are PostgreSQL tables) |
| V8 Mongo failover, majority acknowledgement with several members, sharding | none | NOT RUNNABLE: one member only, so `majority` equals the single node and nothing about failover can be shown |

### 6.5 Equivalent requirement and workload

Same HTTP contract (`POST /transfers` and `/lab/transfers`, same error codes), same fixture (2 accounts of 1000000), same plan (seed 12), same retry policy (`TransferService`: 5 attempts, full jitter 10..200 ms), same reconciliation endpoint. What differs on purpose: the persistence adapter. The Mongo adapter runs all three of transfer, audit and fixture in MongoDB; the `jdbc` adapter in PostgreSQL. The application still opens its PostgreSQL pool under `--persistence mongo` (the DataSource is created either way; the adapter just does not use it).

### 6.6 Semantic differences

| Aspect | PostgreSQL (jdbc) | MongoDB (mongo), UNVERIFIED |
|---|---|---|
| Transaction | `TransactionTemplate`, isolation chosen per request | `ClientSession` transaction, snapshot reads, majority writes; `isolation` and `lockOrder` ignored (response reports `"isolation":"SNAPSHOT"`, lock order `IGNORED`) |
| Conflict on one account | waits for the row lock (CONDITIONAL_UPDATE, PESSIMISTIC) or aborts at REPEATABLE READ | `WriteConflict` immediately, labelled transient, counted as `mongoTransient` |
| Idempotency | unique constraint `transfers_idempotency_key_key`, race resolved by a fresh read | unique index on the key, same replay logic |
| Ledger id | `bigserial` sequence (no contention: sequences are not transactional) | `$inc` on one counter document inside the transaction (a global write-conflict hot spot) |
| Funds check | `UPDATE ... WHERE balance_minor >= :a` | `findOneAndUpdate` with a `balance >= amount` filter |
| OPTIMISTIC | version predicate, 0 rows is `VERSION_CONFLICT` | version field in the filter; inside a snapshot transaction a concurrent commit appears as `WriteConflict`, so `versionConflicts` stays 0 (17 section 8 item 52) |
| Append-only guard | triggers on `ledger_entries` and `transfers` (a guard, not audit-grade, item 11) | none: application discipline only |
| Reconciliation | SQL over the tables, read in one query set | the same four invariants computed in Java over documents in one read-only snapshot |
| Unreachable server | 503 `db_busy` after the Hikari timeout | 503 `db_busy` (`MongoUnavailableException`) |

### 6.7 Expected observations (PREDICTED, all UNVERIFIED on the Mongo side)

| ID | Prediction | Confidence |
|---|---|---|
| P-05-1 | Mongo transactional run: `total_ok=true`, reconciliation `ok:true`, every committed transfer has exactly two ledger entries. | LOW (never executed) |
| P-05-2 | PostgreSQL mixed run (CONDITIONAL_UPDATE, READ COMMITTED): `retries` 0, `exhausted` 0, `committed` 100. | MEDIUM |
| P-05-3 | Mongo mixed run: `mongoTransient` above 0 because every transaction increments the one counter document and updates the same two accounts; `retries` equals the sum of the retryable counters; some requests may exhaust 5 attempts (503 `try_again`, money NOT moved). | LOW |
| P-05-4 | Mongo `versionConflicts` is 0 for OPTIMISTIC; the conflicts appear under `mongoTransient`. | MEDIUM (stated in the engine's documentation) |
| P-05-5 | V4 (random pairs over 20 accounts): PostgreSQL retries stay near 0 (different pairs, different rows) while Mongo `mongoTransient` stays above 0 (one counter). | LOW |
| P-05-6 | `PESSIMISTIC` and the unsafe strategy answer 400 `unsupported_option` on Mongo. | HIGH |
| P-05-7 | S03-12 prints `scenario_result=PASS` (with the container running) or `scenario_result=SKIPPED assertions=0 failed=0` (without it). | LOW for PASS |

Reasoning for P-05-3 (ILLUSTRATIVE): the counter is written LAST in a Mongo transaction to keep the conflict window short, so the window is the time from the counter write to the commit with a majority acknowledgement (a few milliseconds, ESTIMATE). With 10 concurrent transactions the counter document admits one commit per window: the throughput ceiling is about 1 / window (for example 1 / 0.005 s = 200 per second, ILLUSTRATIVE), independent of the number of accounts. PostgreSQL's per-row ceiling applies to a hot account, never to unrelated accounts.

### 6.8 How to read the result

Compare the same counters side by side: `committed`, `try_again`, `retries`, then the reason counters (`mongoTransient` versus `serializationFailures`, `deadlocks`, `lockTimeouts`). Read `recon` for the invariants. A Mongo `ok:false` after a TRANSACTIONAL run is a defect in the unverified engine (check C-14), not a comparison result. Read `attempts_max` of the client: Mongo retries are visible as `attempts` above 1.

### 6.9 Decision rule

| Question | Choose PostgreSQL when | Consider a document store when |
|---|---|---|
| Is the ledger the system of record with constraints and audit queries? | yes: constraints, joins and reconciliation are SQL | the ledger is a derived, replayable projection of an event log (Weeks 11 and 15) |
| Does the write path need cross-document atomicity on every request? | yes: PostgreSQL gives it by default | only with a replica set and an explicit transaction, and accepting immediate-conflict retries |
| Is there a global sequence or counter on the path? | PostgreSQL sequences do not serialise transactions | a counter document must be replaced by per-account or UUID identifiers |
| Evidence required | the CMP-05 table filled on the Mac | the same, plus a failover drill (NOT RUNNABLE here) |

Decision: PostgreSQL is the system of record; the Mongo variant is a comparison of transaction scope, retry behaviour and modelling cost, never a recommendation against MongoDB. Reversal condition: the access pattern is document-shaped (a customer aggregate read as a whole), the ledger id counter is removed, and a measured retry rate under the planned contention is acceptable.

### 6.10 Counterexamples and threats to validity

- A single-member replica set cannot show failover, election or `majority` cost across members.
- The Mongo engine's application uses a root user (17 section 8 item 17); least privilege would use a dedicated role.
- The counter hot spot is a property of THIS engine's modelling, not of MongoDB: a UUID or per-account sequence would remove it.
- Stats that depend on `docker inspect` or `ps eww` can expose secrets locally (17 section 8 item 62): do not paste them anywhere.
- Image architecture, `mongosh` behaviour, the driver's transient-error labels and `UnknownTransactionCommitResult` handling are UNVERIFIED.

### 6.11 Results (blank, UNVERIFIED on the Mongo side)

| Run | Store | Mode | committed | try_again | db_busy | other | retries | mongoTransient | serializationFailures | exhausted | attempts_max | elapsed_ms | reconciliation ok | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | mongo | mixed |  |  |  |  |  |  | not applicable |  |  |  |  | NOT EXECUTED |
| 2 | postgresql (jdbc) | mixed |  |  |  |  |  | not applicable |  |  |  |  |  | NOT EXECUTED |
| 3 | postgresql (jdbc) | mixed |  |  |  |  |  | not applicable |  |  |  |  |  | NOT EXECUTED |
| 4 | mongo | mixed |  |  |  |  |  |  | not applicable |  |  |  |  | NOT EXECUTED |
| 5 | mongo | hot-account |  |  |  |  |  |  | not applicable |  |  |  |  | NOT EXECUTED |
| 6 | postgresql (jdbc) | hot-account |  |  |  |  |  | not applicable |  |  |  |  |  | NOT EXECUTED |
| 7 | mongo | random-pairs, 20 accounts |  |  |  |  |  |  | not applicable |  |  |  |  | NOT EXECUTED |
| 8 | postgresql (jdbc) | random-pairs, 20 accounts |  |  |  |  |  | not applicable |  |  |  |  |  | NOT EXECUTED |

---

## 7. CMP-06: lock order ID versus REQUEST (deadlock)

Decision record: [adr/ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md), related [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md). Scenario S03-06.

### 7.1 Hypothesis

H-06: two opposite-direction transfers (A to B and B to A) deadlock when each locks "its own" account first (lock order REQUEST) and holds that lock long enough for the other to take its own (the lab `gapMs`). PostgreSQL detects the cycle after `deadlock_timeout` (500 ms here), aborts one victim with SQLSTATE 40P01, the service retries it (`DEADLOCK`) and both transfers finally commit. With lock order ID both transfers take the smaller id (`ACC-A`) first, the second simply waits, and deadlocks are exactly zero. The remedy is a global lock order, not more retries.

### 7.2 Alternatives

| Alternative | Prevents deadlock? | Cost |
|---|---|---|
| Lock order ID (default): always the smaller account id first, `COLLATE "C"` in SQL to match Java's `String.compareTo` | yes, by construction (no cycle in the wait-for graph) | none; the second transfer waits for the first |
| Lock order REQUEST (lab only): `from` first, then `to` | no | detection delay `deadlock_timeout`, one aborted attempt, a retry |
| Retry only (bounded, jittered) | no, repairs after the fact | latency of the victim, retries consume attempts |
| Lock timeout instead of detection (`lock_timeout` 3 s) | breaks the wait, not the cause | the victim waits up to 3 s |
| Single statement locking both rows (`FOR UPDATE ... ORDER BY id`, PESSIMISTIC with lock order ID) | yes | one round trip fewer than two single-row locks |

### 7.3 Setup (exact commands and scenario IDs)

Scripted: `bash scripts/run-scenario.sh S03-06` (self-restarting: restarts in lab mode, then with `--max-attempts 1`, and restores the default mode; 19 to 28 assertions depending on whether a deadlock was observed).

Manual pair (two concurrent requests with a 200 ms gap; the timing is the point, so both curl processes are started within the same few milliseconds):

```bash
bash scripts/start.sh --lab
bash scripts/seed.sh > /dev/null
statsreset
curl -sS -o .run/results/cmp06-req-a2b.json -w 'A to B %{http_code} %{time_total}s\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp06-req-a2b-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"lockOrder":"REQUEST","gapMs":200}' &
curl -sS -o .run/results/cmp06-req-b2a.json -w 'B to A %{http_code} %{time_total}s\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp06-req-b2a-0001' --data '{"from":"ACC-B","to":"ACC-A","amountMinor":50000,"lockOrder":"REQUEST","gapMs":200}' &
wait
stats
recon
docker logs pocketbank-w03-db 2>&1 | grep -i -E 'deadlock|still waiting' | tail -n 10
bash scripts/seed.sh > /dev/null
statsreset
curl -sS -o .run/results/cmp06-id-a2b.json -w 'A to B %{http_code} %{time_total}s\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp06-id-a2b-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"lockOrder":"ID","gapMs":200}' &
curl -sS -o .run/results/cmp06-id-b2a.json -w 'B to A %{http_code} %{time_total}s\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp06-id-b2a-0001' --data '{"from":"ACC-B","to":"ACC-A","amountMinor":50000,"lockOrder":"ID","gapMs":200}' &
wait
stats
recon
bash scripts/stop.sh
```

The `docker logs` line reads the database container's own log (read-only; the container name is fixed by `compose.yaml`; the log line text is a PostgreSQL log message, verify on the Mac, check C-07; the scenario itself collects no log line, 17 section 8 item 54).

### 7.4 Variants

| Variant | Commands | Label |
|---|---|---|
| V1 scripted, REQUEST then ID then `--max-attempts 1` | `bash scripts/run-scenario.sh S03-06` | RUNNABLE |
| V2 manual pair above | the block above | RUNNABLE |
| V3 gap sweep, REQUEST order | repeat the REQUEST pair with `gapMs` 0, 10, 50 and 200 (a fresh `seed.sh` and new keys each time) | RUNNABLE: the probability of a deadlock rises with the gap |
| V4 one attempt only | `bash scripts/stop.sh; bash scripts/start.sh --lab --max-attempts 1`, then the REQUEST pair | RUNNABLE: the victim answers 503 `try_again` and the money does NOT move; the same key retried later commits once |
| V5 PESSIMISTIC with REQUEST | add `"strategy":"PESSIMISTIC"` to both bodies | RUNNABLE: the gap sits between the two single-row locks, same deadlock |
| V6 PESSIMISTIC with ID | the same with `"lockOrder":"ID"` | RUNNABLE: one ordered `FOR UPDATE` statement, zero deadlocks |
| V7 default `deadlock_timeout` of 1 s | change `compose.yaml` | NOT RUNNABLE as shipped (the shipped file fixes 500 ms; editing it is outside this document) |
| V8 many accounts in a ring (A to B, B to C, C to A) | `TransferClient` has no ring mode | NOT RUNNABLE |
| V9 deterministic proof | `bash scripts/test.sh` runs `DeadlockAndRetryTest` (10 tests: REQUEST order deadlocks and both commit, the victim needed more than one attempt, PESSIMISTIC with REQUEST deadlocks, lock order ID and PESSIMISTIC with ID never deadlock) | RUNNABLE (count PREDICTED by reading) |

### 7.5 Equivalent requirement and workload

Same two transfers (INR 500.00 = 50000 each way, which nets to zero), same gap (200 ms), same fixture, same pool, same isolation (READ COMMITTED), same retry policy. Only `lockOrder` differs. `requireBothExist` runs before the first write, so a deadlock cannot come from the existence check.

### 7.6 Semantic differences

| Aspect | Lock order ID | Lock order REQUEST |
|---|---|---|
| First lock taken by A to B | `ACC-A` | `ACC-A` |
| First lock taken by B to A | `ACC-A` (the smaller id, even though B is the source) | `ACC-B` |
| Wait-for graph | a chain: the second waits for the first | a cycle after the gap |
| Detection | not needed | after `deadlock_timeout` (500 ms), victim aborted with 40P01 |
| Counter | `deadlocks` 0 | `deadlocks` 1 or more |
| Latency of the two requests (ILLUSTRATIVE) | about gap and about two gaps | about 0.7 s and about 0.9 s |

### 7.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-06-1 | REQUEST pair with `gapMs` 200: `deadlocks` at least 1, `retries` at least 1, both requests answer 200 or 201, final balances 1000000 each (the two transfers cancel), ledger has 4 entries, reconciliation `ok:true`. The outcome is timing dependent (the two curl processes must start within the 200 ms gap); if no deadlock formed, say so. | MEDIUM |
| P-06-2 | Latencies for the REQUEST pair: survivor about 0.7 s (200 ms gap + 500 ms detection + a few ms), victim about 0.9 s (the same 0.7 s, then a backoff of 0..10 ms, then a second attempt that waits no longer for locks but still sleeps its 200 ms gap, about 0.2 s more). Detection delay scales with `deadlock_timeout`: at the PostgreSQL default of 1 s each would be 0.5 s longer. | LOW |
| P-06-3 | ID pair with `gapMs` 200: `deadlocks` exactly 0 (deterministic by construction), `retries` 0, latencies about 0.2 s (the first) and about 0.4 s (the second waits for the first's 200 ms hold, then sleeps its own 200 ms). | HIGH for 0 deadlocks, LOW for the times |
| P-06-4 | V3: with `gapMs` 0 deadlocks are rare (the two lock windows overlap for microseconds); with 10 and 50 ms they become more likely; with 200 ms nearly certain. | LOW |
| P-06-5 | V4: the victim answers 503 `try_again` with `Retry-After: 1`, `exhausted` is 1, balances unchanged for that transfer; the same Idempotency-Key retried later answers 201 with `replayed:false` and attempts 1. | MEDIUM |
| P-06-6 | `docker logs pocketbank-w03-db` contains a PostgreSQL deadlock message naming two processes for the REQUEST pair and none for the ID pair. | LOW |

Reasoning for P-06-2 (ILLUSTRATIVE): T1 takes `ACC-A` at t = 0 and T2 takes `ACC-B` at t = 0; both sleep 200 ms holding their lock; at t = 200 ms each issues its second UPDATE and blocks. PostgreSQL's deadlock checker runs when a lock wait exceeds `deadlock_timeout` (500 ms), so at about t = 700 ms one transaction is aborted with 40P01 and the other proceeds and commits within milliseconds. The victim's service catches `RetryableTransferException(DEADLOCK)`, sleeps a random time up to 10 ms and starts attempt 2, which holds its first lock for another 200 ms gap.

### 7.8 How to read the result

`deadlocks` in `stats` is the evidence; the log line is the corroboration. `retries` equals the number of retried attempts. Both responses carry `attempts`: the victim shows 2. If `deadlocks` is 0 for the REQUEST pair, the starts were not close enough or the gap was too short: it is not a defect. If `deadlocks` is above 0 for the ID pair, the ordering is not applied (the service locks in request order): a defect. A victim that answers 500 means 40P01 is not mapped to a retryable condition (check C-06).

### 7.9 Decision rule

| Question | Order the locks (default) | Rely on retry |
|---|---|---|
| Can the code know every row it will lock before it locks the first? | yes: sort by id and lock in that order | no (rows discovered during the transaction): bounded retry with jitter is the fallback |
| Is the cost of a deadlock victim acceptable at the planned rate? | not needed | a deadlock costs `deadlock_timeout` plus a retry; at 500 ms and many per second it dominates latency |

Decision: lock order ID is the default; REQUEST exists only to demonstrate the failure and is refused as a default outside lab mode (`EngineConfig`). Reversal condition: none; a new multi-row operation must define its own lock order before it ships.

### 7.10 Counterexamples and threats to validity

- Ordered locks only help when EVERY code path orders by the same key. A new path that locks `transfers` before `accounts` can deadlock with this one.
- The ordering must agree between SQL and Java: the engine uses `COLLATE "C"` so byte order equals `String.compareTo` for the allowed ASCII ids; a database collation would break the rule.
- The deadlock is timing dependent; two `curl` processes started a few milliseconds apart can miss each other, which is why the scenario asserts the deadlock-specific checks only when one was observed.
- Docker Desktop's VM scheduling adds jitter of a few milliseconds to the 200 ms gap.

### 7.11 Results (blank)

| Run | Order | gapMs | max attempts | A to B status / seconds | B to A status / seconds | deadlocks | retries | exhausted | balances after | ledger entries | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | REQUEST | 200 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | ID | 200 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | REQUEST | 200 | 1 |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | REQUEST | 0 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | REQUEST | 10 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | REQUEST | 50 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | PESSIMISTIC, REQUEST | 200 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | PESSIMISTIC, ID | 200 | 5 |  |  |  |  |  |  |  | NOT EXECUTED |

---

## 8. CMP-07: transactional versus non-transactional (partial failure)

Decision records: [adr/ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md), [adr/ADR-012-reconciliation-as-a-first-class-audit.md](adr/ADR-012-reconciliation-as-a-first-class-audit.md), [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md). Scenarios S03-05 (PostgreSQL) and S03-12 (MongoDB, UNVERIFIED).

### 8.1 Hypothesis

H-07: a transfer is several writes (debit, credit, the transfer record, two ledger entries). Inside ONE transaction a failure at any point (`failAt` AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER) rolls back every leg: 500 `injected_failure`, balances and ledger unchanged, reconciliation ok. Without a transaction (the lab-only `transactional=false`, Mongo only) the writes already done stay: with `failAt` AFTER_DEBIT the debit remains and the credit never happens, money is missing (INV-TOTAL), the ledger does not explain the balance (INV-LEDGER) and the transfer record has no entries (INV-PAIRED); only the reconciliation notices. The comparison is about transaction scope, not about whether the store supports transactions.

### 8.2 Alternatives

| Alternative | Scope of atomicity | Partial failure leaves | Where it is implemented |
|---|---|---|---|
| PostgreSQL transaction (jdbc and jpa) | all 5 writes | nothing | `TransactionTemplate`; `failAt` throws inside it |
| MongoDB session transaction (UNVERIFIED) | all 5 documents | nothing | `ClientSession` with snapshot and majority |
| MongoDB independent writes (`transactional=false`, UNVERIFIED) | each write alone | whatever was written before the failure | the non-transactional branch of the Mongo engine; CONDITIONAL_UPDATE only; isolation reported as `NONE` |
| PostgreSQL autocommit statements | none | would behave like the Mongo non-transactional run | NOT implemented: the PostgreSQL adapters answer 400 `unsupported_option` for `transactional=false` (`supportsNonTransactional()` is false) |
| Saga or outbox with compensation (not run) | per step, with compensating actions | a compensable intermediate state | design only; Weeks 11 and 15 |

### 8.3 Setup (exact commands and scenario IDs)

PostgreSQL arm (RUNNABLE):

```bash
bash scripts/start.sh --lab
for FAIL in AFTER_DEBIT AFTER_CREDIT AFTER_LEDGER; do
  bash scripts/seed.sh > /dev/null
  curl -sS -w '\n%{http_code}\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H "Idempotency-Key: cmp07-pg-$FAIL" --data "{\"from\":\"ACC-A\",\"to\":\"ACC-B\",\"amountMinor\":50000,\"failAt\":\"$FAIL\"}"
  curl -sS "$B/accounts"
  curl -sS "$B/accounts/ACC-A/ledger?limit=5"
  recon
  bash scripts/db.sh invariants
done
curl -sS -w '\n%{http_code}\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp07-pg-nontx-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"transactional":false}'
bash scripts/stop.sh
```

Scripted: `bash scripts/run-scenario.sh S03-05` (needs lab mode; the three `failAt` points, 500 `injected_failure`, balances and ledger unchanged, reconciliation ok).

MongoDB arm (UNVERIFIED):

```bash
bash scripts/db-up.sh --mongo
bash scripts/start.sh --lab --persistence mongo
bash scripts/seed.sh > /dev/null
curl -sS -w '\n%{http_code}\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp07-mongo-tx-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"failAt":"AFTER_DEBIT"}'
curl -sS "$B/accounts"
recon
curl -sS -w '\n%{http_code}\n' -X POST "$B/lab/transfers" -H 'Content-Type: application/json' -H 'Idempotency-Key: cmp07-mongo-nontx-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000,"failAt":"AFTER_DEBIT","transactional":false}'
curl -sS "$B/accounts"
recon
bash scripts/db.sh mongo -- 'printjson(db.transfers.find().toArray()); printjson(db.ledger_entries.find().toArray())'
bash scripts/stop.sh
```

Scripted: `bash scripts/run-scenario.sh S03-12` (UNVERIFIED, SKIPPED without the Mongo container).

### 8.4 Variants

| Variant | Commands | Label |
|---|---|---|
| V1 PostgreSQL, three failure points | the PostgreSQL block | RUNNABLE |
| V2 PostgreSQL, `transactional=false` | the last `curl` of the PostgreSQL block | RUNNABLE: expected 400 `unsupported_option` |
| V3 Mongo transactional, `failAt` AFTER_DEBIT | the first Mongo `curl` | UNVERIFIED |
| V4 Mongo non-transactional, `failAt` AFTER_DEBIT | the second Mongo `curl` | UNVERIFIED |
| V5 Mongo non-transactional, a business failure before any account write (unknown account, insufficient funds) | `curl` with `"transactional":false` and `"from":"ACC-A","to":"ACC-Z"` | UNVERIFIED: nothing is left behind (the transfer document is removed) |
| V6 replay after a non-transactional partial failure | repeat V4 with the same key | UNVERIFIED: answers 503 `try_again` (17 section 8 item 53) |
| V7 crash between the writes (kill -9 of the JVM mid-transfer) | `kill` of the application during a `gapMs` 2000 transfer | NOT RUNNABLE as a clean experiment here: `stop.sh` sends SIGTERM and the shipped scripts have no crash injector; the PostgreSQL result of a crash is rollback by the server (a connection drop aborts the open transaction, UNVERIFIED on Docker Desktop) |
| V8 repair of the broken state | `bash scripts/seed.sh` | RUNNABLE: the fixture reset is the only repair tool shipped; a real repair is a compensating entry derived from the reconciliation (CONCEPTUAL, [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)) |

### 8.5 Equivalent requirement and workload

Same request (`from` ACC-A, `to` ACC-B, 50000), same fixture (1000000 each), same failure point. What differs on purpose: the `transactional` option and the store. `failAt` throws `InjectedFailureException` after the named physical write; with lock order ID the credit leg may run before the debit leg, in which case AFTER_DEBIT fires after both account legs (every variant still rolls back completely in PostgreSQL).

### 8.6 Semantic differences

| Aspect | Transactional | Non-transactional (Mongo, UNVERIFIED) |
|---|---|---|
| After `failAt=AFTER_DEBIT` | no change | `ACC-A` 950000, `ACC-B` 1000000, total 1950000 |
| Ledger entries | none | none, but the transfer record exists |
| Reconciliation | `ok:true` | `ok:false`: `INV-TOTAL` and `INV-LEDGER` broken, and the transfer is unpaired (`INV-PAIRED`, per the engine's documentation; the scenario header names the first two) |
| Detection | not needed | only the reconciliation, never a constraint (17 section 8 item 12 describes the same class of risk for a forgotten ledger insert) |
| Concurrency isolation | per request (PostgreSQL) or snapshot (Mongo) | `NONE` |
| Retry of the same key | replays or retries cleanly | `try_again` until repaired |
| Cost | lock hold until commit; commit latency | no hold, no atomicity |

### 8.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-07-1 | PostgreSQL, each of the three `failAt` points: HTTP 500 with error `injected_failure`; both balances 1000000; no ledger lines for `ACC-A`; `ok:true`; `db.sh invariants` all four true; `injectedFailures` 1. | HIGH |
| P-07-2 | PostgreSQL `transactional=false`: 400 `unsupported_option`. | HIGH |
| P-07-3 | Mongo transactional AFTER_DEBIT: 500 `injected_failure`, balances unchanged, `ok:true`. | LOW (UNVERIFIED) |
| P-07-4 | Mongo non-transactional AFTER_DEBIT: 500 `injected_failure` with `ACC-A` 950000, `ACC-B` 1000000, total 1950000, empty ledger, `ok:false`, `totalOk:false`. Deterministic by construction (two independent writes with the failure injected between them) but UNVERIFIED until the engine runs. | LOW (UNVERIFIED) |
| P-07-5 | S03-05 prints `scenario_result=PASS`; S03-12 prints PASS or SKIPPED. | MEDIUM and LOW |

### 8.8 How to read the result

Read the HTTP status and error code first, then `GET /accounts` (balances), then the ledger of the source account, then `GET /audit/reconciliation` (`ok`, `totalOk`, `unpairedTransfers`, per-account `ok`), then `db.sh invariants` (PostgreSQL). The sum of balances against 2000000 is the quickest alarm; the ledger identity (`opening + credits - debits = balance`) catches what the total cannot (a debit and a credit that cancel in the total but not per account).

### 8.9 Decision rule

| Question | Use one transaction when | Accept independent writes when |
|---|---|---|
| Do several writes form ONE business fact? | yes (a transfer): all or nothing | never for money; only for idempotent, independently valid facts (an audit log line) |
| Is the store able to hold the transaction? | PostgreSQL always; Mongo with a replica set | not applicable |
| Is a detector in place? | reconciliation continuously (a scheduled job, an alarm), regardless of the choice | mandatory, and still not a repair |

Decision: one transaction per transfer attempt, reconciliation as a standing audit (ADR-012). Reversal condition: none for money; a split into several transactions is only acceptable inside a saga with explicit compensation and an owner for the intermediate state.

### 8.10 Counterexamples and threats to validity

- A transaction does not protect against a bug that forgets one leg (a missing ledger insert commits happily): only reconciliation notices (17 section 8 item 12).
- Large transactions hold locks longer; a transfer's five writes are small, a batch of thousands is not.
- The non-transactional mode is a lab switch (item 17); no production request can set it (`/transfers` rejects every lab field, and `/lab/**` does not exist without lab mode).
- The whole Mongo arm is UNVERIFIED.

### 8.11 Results (blank)

| Run | Store | transactional | failAt | HTTP status / error | ACC-A | ACC-B | ledger entries for ACC-A | reconciliation ok | invariants failing | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 | postgresql | true | AFTER_DEBIT |  |  |  |  |  |  | NOT EXECUTED |
| 2 | postgresql | true | AFTER_CREDIT |  |  |  |  |  |  | NOT EXECUTED |
| 3 | postgresql | true | AFTER_LEDGER |  |  |  |  |  |  | NOT EXECUTED |
| 4 | postgresql | false | NONE |  | not applicable | not applicable | not applicable | not applicable | not applicable | NOT EXECUTED |
| 5 | mongo (UNVERIFIED) | true | AFTER_DEBIT |  |  |  |  |  | not applicable | NOT EXECUTED |
| 6 | mongo (UNVERIFIED) | false | AFTER_DEBIT |  |  |  |  |  | not applicable | NOT EXECUTED |

---

## 9. CMP-08: default strategy versus the unsafe read-modify-write baseline

Decision records: [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md), [adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md). Scenario S03-03. The baseline exists only with `--lab`; it is a flawed design kept to be measured, never a candidate.

### 9.1 Hypothesis

H-08: "read both balances, check funds in Java, write ABSOLUTE new balances" (`UNSAFE_READ_MODIFY_WRITE`) loses updates at READ COMMITTED when two transfers overlap: both read the same balances and the later writer overwrites the earlier one's effect, so the balance no longer equals the ledger (INV-LEDGER) and, for some interleavings, the total changes (INV-TOTAL). The default `CONDITIONAL_UPDATE` (`UPDATE ... SET balance_minor = balance_minor - :a WHERE id = :id AND balance_minor >= :a`) loses nothing at the same isolation level and under the same load because the funds check and the debit are one statement under the row lock. At REPEATABLE READ and SERIALIZABLE even the unsafe strategy ends consistent, because PostgreSQL aborts the second writer with 40001 and the retry re-reads.

Worked example (ILLUSTRATIVE): A to B and B to A, 50000 each, both read (A, B) = (1000000, 1000000). T1 writes A = 950000, B = 1050000; T2 writes B = 950000, A = 1050000. If T1's write to A lands last and T2's write to B lands last the result is A = 950000, B = 950000: the total is 1900000 (100000 destroyed). If T2 lands last on both rows the result is A = 1050000, B = 950000 (total 2000000 but the ledger lists a debit and a credit on each account: A should be 1000000 - 50000 + 50000 = 1000000, so INV-LEDGER is broken even though INV-TOTAL holds). Two same-direction transfers leave the total intact and still break INV-LEDGER (the ledger records 100000 of debits, the balance fell by 50000).

### 9.2 Alternatives

| Alternative | Check and write | Safe at READ COMMITTED? | Cost |
|---|---|---|---|
| `CONDITIONAL_UPDATE` (default) | one guarded relative UPDATE | yes | none |
| `PESSIMISTIC` | `FOR UPDATE` then relative updates | yes | longer lock hold |
| `OPTIMISTIC` | versioned read then `WHERE version = :v` write | yes (retries on conflict) | retry storm on hot rows (CMP-04) |
| `UNSAFE_READ_MODIFY_WRITE` + `gapMs` (lab) | unlocked read, absolute write | NO | none: wrong |
| `UNSAFE_READ_MODIFY_WRITE` at REPEATABLE READ or SERIALIZABLE | unlocked read, absolute write | yes, by aborting the second writer (40001) | retries |

### 9.3 Setup (exact commands and scenario IDs)

Scripted: `bash scripts/run-scenario.sh S03-03` (self-restarting; 16 assertions; the READ COMMITTED unsafe run is a printed finding `lost_update_baseline=reproduced|not reproduced|inconclusive`, not an assertion).

Manual arms (16 transfers, 8 threads, both accounts, `mixed` direction, 150 ms gap between read and write):

```bash
bash scripts/start.sh --lab
for ARM in unsafe-rc unsafe-rr unsafe-ser default; do
  case "$ARM" in
    unsafe-rc)  FIELDS='"strategy":"UNSAFE_READ_MODIFY_WRITE","gapMs":150' ;;
    unsafe-rr)  FIELDS='"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"REPEATABLE_READ","gapMs":150' ;;
    unsafe-ser) FIELDS='"strategy":"UNSAFE_READ_MODIFY_WRITE","isolation":"SERIALIZABLE","gapMs":150' ;;
    default)    FIELDS='"strategy":"CONDITIONAL_UPDATE","gapMs":150' ;;
  esac
  bash scripts/seed.sh > /dev/null
  statsreset
  client --base "$B" --transfers 16 --concurrency 8 --mode mixed --accounts 2 --amount 50000 --seed 8 --key-prefix "cmp08-$ARM" --expected-total 2000000 --lab-json "$FIELDS" | tee ".run/results/cmp08-$ARM.txt"
  stats
  recon
  bash scripts/db.sh invariants || true
done
bash scripts/stop.sh
```

`db.sh invariants` exits non-zero when an invariant fails; the `|| true` keeps the loop going. The production default needs no gap: the fourth arm keeps `gapMs` 150 only to hold the row locks equally long as the baseline (lab only).

### 9.4 Variants

| Variant | Commands | Label |
|---|---|---|
| V1 scripted | `bash scripts/run-scenario.sh S03-03` | RUNNABLE |
| V2 manual four arms | the loop | RUNNABLE |
| V3 no gap | `unsafe-rc` with `"gapMs":0` | RUNNABLE: probabilistic; the lost update may not occur (17 section 8 item 14) |
| V4 gap sweep | `unsafe-rc` with `gapMs` 0, 10, 50, 150 | RUNNABLE |
| V5 same-direction only | `--mode same-direction` | RUNNABLE: breaks INV-LEDGER but not INV-TOTAL |
| V6 deterministic proof | `bash scripts/test.sh` runs `UnsafeAndIsolationTest` (the unsafe overlapping pair loses an update at READ COMMITTED; four overlapping unsafe transfers lose more than one; the conditional update loses nothing for the same pair; REPEATABLE READ and SERIALIZABLE retry to a consistent end): barrier-based, not timing-based | RUNNABLE (needs Maven, Docker; count PREDICTED) |
| V7 baseline on the jpa or mongo adapter | `--persistence jpa` or `mongo` with the unsafe strategy | answers 400 `unsupported_option`; NOT RUNNABLE |
| V8 baseline as a production default | `bash scripts/start.sh --strategy UNSAFE_READ_MODIFY_WRITE` without `--lab` | refused by `start.sh` and by `EngineConfig`: the safe default cannot be turned off by accident |

### 9.5 Equivalent requirement and workload

Same fixture (2 x 1000000), same 16 transfers (seed 8, mixed directions, 50000), same 8 threads started together, same isolation (READ COMMITTED) for the unsafe-rc and default arms, same invariants checked afterwards. The `gapMs` widens the window between the read and the writes; it does not change the semantics. Differences on purpose: the strategy (and the isolation in arms 2 and 3).

### 9.6 Semantic differences

| Aspect | CONDITIONAL_UPDATE | UNSAFE_READ_MODIFY_WRITE at READ COMMITTED |
|---|---|---|
| Funds check | inside the UPDATE, under the row lock | in Java from an unlocked read |
| Value written | `balance_minor - :a` (relative) | an absolute value computed earlier |
| Two overlapping transfers | the second waits, then applies to the new balance | both compute from the same old balance; the later write wins |
| Overdraft under concurrency | impossible (the guard re-evaluates on the new row version) | possible: two transfers each see enough funds, both are written |
| Ledger versus balance | always equal | diverges |

### 9.7 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-08-1 | `unsafe-rc` (gap 150 ms, 8 threads started together): the first eight transfers all read (1000000, 1000000); reconciliation reports `ok:false` in almost every run (`INV-LEDGER` broken, `INV-TOTAL` broken in many), so S03-03 prints `lost_update_baseline=reproduced` within 1 to 2 rounds. | MEDIUM |
| P-08-2 | `unsafe-rr` and `unsafe-ser`: `serializationFailures` above 0, `retries` above 0, some requests may exhaust (503 `try_again`), `total_ok=true`, reconciliation `ok:true`. | MEDIUM |
| P-08-3 | `default` (conditional update): `total_ok=true`, reconciliation `ok:true`, `committed + insufficient + try_again` equals 16, ledger entries equal 2 x committed. | HIGH |
| P-08-4 | `unsafe-rc` with `gapMs` 0: usually consistent (the window is microseconds) but not guaranteed; the gap sweep shows the loss probability rising with the gap. | LOW |
| P-08-5 | `same-direction` unsafe: `total_ok=true` but `ok:false` (ledger identity broken): the total alone would have hidden the defect. | MEDIUM |
| P-08-6 | S03-03 prints `scenario_result=PASS` with 16 assertions (only the three correct runs and the restore are asserted). | MEDIUM |

### 9.8 How to read the result

Order of evidence: `total_ok` and `total_balance_minor` (the cheapest alarm), then `reconciliation` (`ok`, `totalOk`, per-account `ok`, `expectedMinor` against `balanceMinor`), then `db.sh invariants`. A baseline arm with `ok:true` is "not reproduced" and says only that the race did not fire in this run (a finding, not a proof of safety). A correct arm with `ok:false` is a real defect: isolation did not reach PostgreSQL (check C-05), the 40001 mapping failed (check C-06) or the default strategy is not one atomic UPDATE.

### 9.9 Decision rule

| Question | Rule |
|---|---|
| May money be written from an unlocked read? | never: use a relative UPDATE with a guard, a version check, or a lock |
| Is a stronger isolation an acceptable fix for the unsafe code? | not as a design: it converts silent corruption into retries and hides the flaw until the isolation changes; fix the statement |
| Is the reconciliation in place? | yes, continuously: it is how a regression (a new path that forgets the guard) is caught the same day |

Decision: `CONDITIONAL_UPDATE` is the default and the only strategy the production endpoint can use (ADR-005); the unsafe strategy is a lab artefact, refused as a default outside lab mode. Reversal condition: none.

### 9.10 Counterexamples and threats to validity

- The lost update is probabilistic without a gap (17 section 8 item 14); the barrier-based test is the deterministic proof, the scenario is a demonstration.
- 16 transfers are few: 8 threads starting together create one synchronised wave, which exaggerates the loss compared with a steady stream.
- A broken run leaves the lab data inconsistent until the next `seed.sh`; do not run other scenarios on it.
- The unsafe arms do not exist on the jpa adapter (V7), so the comparison runs on the jdbc adapter only.

### 9.11 Results (blank)

| Run | Arm | Isolation | gapMs | committed | try_again | total_balance_minor | total_ok | reconciliation ok | invariants failing | retries | serializationFailures | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | unsafe-rc | READ_COMMITTED | 150 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | unsafe-rr | REPEATABLE_READ | 150 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | unsafe-ser | SERIALIZABLE | 150 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 4 | default | READ_COMMITTED | 150 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 5 | unsafe-rc | READ_COMMITTED | 0 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 6 | unsafe-rc | READ_COMMITTED | 10 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 7 | unsafe-rc | READ_COMMITTED | 50 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 8 | unsafe-rc, same-direction | READ_COMMITTED | 150 |  |  |  |  |  |  |  |  | NOT EXECUTED |

---

## 10. Summary of decisions and where they are defended

| Comparison | Default chosen | Defended in |
|---|---|---|
| CMP-01 JDBC versus JPA | JDBC primary, JPA comparison | [adr/ADR-010-jdbc-primary-jpa-comparison-variant.md](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md) |
| CMP-02 indexed versus unindexed | index matching predicate and sort | [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| CMP-03 isolation | READ COMMITTED plus bounded retry; SERIALIZABLE for multi-row rules | [adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md) |
| CMP-04 locking style | CONDITIONAL_UPDATE | [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md), [adr/ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md) |
| CMP-05 PostgreSQL versus MongoDB (UNVERIFIED) | PostgreSQL system of record | [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md) |
| CMP-06 lock order | ID (smaller id first) | [adr/ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md) |
| CMP-07 transactional versus not | one transaction plus reconciliation | [adr/ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md), [adr/ADR-012-reconciliation-as-a-first-class-audit.md](adr/ADR-012-reconciliation-as-a-first-class-audit.md) |
| CMP-08 default versus unsafe | CONDITIONAL_UPDATE; unsafe is lab only | [adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md) |

Which variants cannot be run, and why, in one list: SQL logging and statement counts per adapter (CMP-01 V6: no `pg_stat_statements`, no superuser, environment scrubbed by `start.sh`); a production-sized ledger plan (CMP-02 V8); the isolation level inside a transaction as a shell command (CMP-03 V6); any isolation choice, probe or plan lab on MongoDB (CMP-03 V7, CMP-05 V6 and V7); Mongo failover and multi-member `majority` (CMP-05 V8); a default `deadlock_timeout` and a ring of three accounts (CMP-06 V7 and V8); autocommit statements on PostgreSQL and a clean mid-transfer crash (CMP-07 table and V7); the unsafe strategy on jpa or mongo (CMP-08 V7). Each is excluded because no script, class, option or infrastructure exists for it in Week 03, not because it is unimportant.

Local limits that apply to every conclusion: one laptop, Docker Desktop's virtual machine, loopback only, tiny tables, a 512 MB database container, a closed fixed-size client batch, and timing-dependent concurrency outcomes. Carry forward ratios and shapes, never absolute laptop numbers ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), "Why laptop numbers diverge from production").
