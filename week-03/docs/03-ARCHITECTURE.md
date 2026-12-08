# 03 - Architecture (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. The diagrams describe the design read from the generated code; nothing was compiled or run.
Every number is PREDICTED, ILLUSTRATIVE or an ESTIMATE. Everything about the MongoDB variant is UNVERIFIED and labelled so in
each diagram and table where it appears. Mermaid labels are quoted; infrastructure is simulated (Docker containers on one
laptop, `127.0.0.1` only).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [04 Concepts](04-CONCEPTS.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [07 Configuration](07-CONFIGURATION.md) | [09 Scenarios](09-SCENARIOS.md) |
[19 Capacity planning](19-CAPACITY-PLANNING.md) | [ADR index](adr/README.md) | repository files:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)

Identifiers (UC, FR, NFR, INV-*, AC, AS) are defined in [01 Requirements](01-REQUIREMENTS.md). "Known defect N" means
"[17 section 8](17-VERIFICATION.md) item N". Source paths are relative to `src/main/java/com/senior/pocketbank/`.

## 1. Architectural drivers

| Driver | Consequence in the design |
|---|---|
| Money must never be created, destroyed, lost or moved twice (INV-TOTAL, INV-NONNEG, INV-ONCE) | One transaction per transfer attempt; guarded conditional UPDATE; a unique idempotency key; a reconciliation that proves the books |
| The transactional core is what is studied | A hexagonal split: three ports (`TransferEngine`, `AuditEngine`, `FixtureEngine`) with three interchangeable adapters (jdbc, jpa, mongo) behind one HTTP contract and one contract test class |
| Concurrency must be observable, not hidden | Every strategy, lock order, isolation level, gap and failure point is selectable in lab mode; counters per retryable failure kind; `db.sh locks` and `activity` |
| Failure answers must be honest | `503 try_again` (money did not move), `503 db_busy`, `504 deadline_exceeded`, `500 injected_failure`, each with a clear cause chain |
| Waits must be bounded | Hikari 1000 ms connection timeout, `lock_timeout` 3 s, `statement_timeout` 5 s, transaction timeout 5 s, `deadlock_timeout` 500 ms, at most 5 attempts |
| A deliberately flawed baseline must be isolated | `UNSAFE_READ_MODIFY_WRITE` and `LockOrder.REQUEST` exist only when `pocketbank.lab.enabled=true`; refused as defaults otherwise |
| Everything runs on one Mac | Docker Compose PostgreSQL 16 (optionally MongoDB 7), one application instance, platform threads, `127.0.0.1` only |
| Honest scope | A synchronous balance projection inside the transfer transaction means one hot account serialises; the design says so and shows the remedies as design text (section 27) |

## 2. C4 level 1: system context

```mermaid
flowchart LR
  holder["Account holder - simulated client (curl, TransferClient)"]
  auditor["Auditor - reads reconciliation"]
  operator["Operator and lab operator - scripts, token"]
  subgraph pb["PocketBank (simulated bank, one JVM on 127.0.0.1:20301)"]
    app["PocketBank application"]
  end
  pg[("PostgreSQL 16 - simulated database server, Docker container on 127.0.0.1:20302")]
  mongo[("MongoDB 7 single-node replica set rs0 - OPTIONAL, UNVERIFIED, 127.0.0.1:20303")]
  holder -->|"POST /transfers, GET /accounts"| app
  auditor -->|"GET /audit/reconciliation"| app
  operator -->|"admin and lab endpoints, db.sh"| app
  app -->|"JDBC through HikariCP (jdbc and jpa modes)"| pg
  app -.->|"mongodb-driver-sync (mongo mode only)"| mongo
  operator -->|"docker compose exec psql"| pg
```

There is no external banking system: every leg of every transfer is a row in the same database. One application instance runs
at a time, and in mongo mode PostgreSQL is not used by the application (it may still run).

## 3. C4 level 2: containers

```mermaid
flowchart TB
  subgraph mac["Apple Silicon Mac - simulated production host"]
    subgraph jvm["JVM 21 - Spring Boot 4.0.0 (UNVERIFIED), Spring MVC on Tomcat platform threads"]
      api["REST API - api, admin, lab packages"]
      svc["Services - TransferService (retry), AuditService, FixtureService, TransferMetrics"]
      ports["Ports - TransferEngine, AuditEngine, FixtureEngine"]
      jdbc["Adapter jdbc - JdbcClient and TransactionTemplate"]
      jpa["Adapter jpa - plain EntityManager"]
      mg["Adapter mongo - ClientSession (UNVERIFIED)"]
      pool["HikariCP pool - max 10, connection timeout 1000 ms"]
    end
    subgraph dock["Docker Desktop VM - Compose project pocketbank-w03"]
      pgc[("pocketbank-w03-db - postgres:16, mem 512 MiB, deadlock_timeout 500 ms, max_connections 100")]
      mgc[("pocketbank-w03-mongo - mongo:7, mem 1 GiB, profile mongo, UNVERIFIED")]
    end
    scripts["scripts and scenarios - bash 3.2, .run files mode 600"]
    tools["lab tools - TransferClient, LoadGenerator, Cli (java -cp target/classes)"]
  end
  api --> svc --> ports
  ports --> jdbc
  ports --> jpa
  ports --> mg
  jdbc --> pool
  jpa --> pool
  pool -->|"TCP 127.0.0.1:20302"| pgc
  mg -.->|"TCP 127.0.0.1:20303"| mgc
  scripts -->|"curl"| api
  tools -->|"HTTP loopback"| api
  scripts -->|"docker compose, psql in container"| pgc
```

Exactly one of `jdbc`, `jpa`, `mongo` is wired at start (`config/EngineConfig.java`, property `pocketbank.persistence`); the
others are never instantiated. The services and the controllers do not know which adapter runs.

## 4. C4 level 3: components

```mermaid
flowchart LR
  subgraph web["api and admin and lab"]
    tc["TransferController - POST /transfers"]
    ac["AccountController - GET /accounts"]
    au["AuditController - GET /audit/reconciliation"]
    ad["AdminController - reset, stats (X-Admin-Token)"]
    lc["LabController - /lab/transfers, isolation-probe, statement, persistence"]
    ldc["LabDisabledController - 404 when lab is off"]
    eh["ApiExceptionHandler - error mapping"]
    rf["RequestContextFilter - request id"]
    ids["Ids - validation"]
  end
  subgraph services["service"]
    ts["TransferService - retry loop, counters"]
    rp["RetryPolicy - ceiling and jitter"]
    tm["TransferMetrics"]
    as["AuditService"]
    fs["FixtureService"]
  end
  subgraph domain["domain and port"]
    cmd["TransferCommand, TransferOptions, TransferResult"]
    exc["InsufficientFunds, IdempotencyConflict, UnknownAccount, InjectedFailure, RetryableTransfer, UnsupportedOption"]
    te["port TransferEngine"]
    ae["port AuditEngine"]
    fe["port FixtureEngine"]
  end
  subgraph adapters["engine"]
    jte["JdbcTransferEngine"]
    jae["JdbcAuditEngine"]
    jfe["JdbcFixtureEngine"]
    sql["JdbcSql, SqlStates"]
    pte["JpaTransferEngine + entities"]
    mte["MongoTransferEngine, MongoAuditEngine, MongoFixtureEngine (UNVERIFIED)"]
  end
  tc --> ids
  tc --> ts
  lc --> ts
  lc --> ip["IsolationProbe"]
  ac --> as
  au --> as
  ad --> fs
  ts --> rp
  ts --> tm
  ts --> te
  as --> ae
  fs --> fe
  te --> jte
  te --> pte
  te --> mte
  ae --> jae
  ae --> mte
  fe --> jfe
  jte --> sql
  jae --> sql
  ip --> sql
```

Facts shown in the diagram: reads and fixture use the same plain-SQL engines for `jdbc` and `jpa` (`JdbcAuditEngine`,
`JdbcFixtureEngine`); only the transfer write path differs for JPA. `IsolationProbe` uses the JDBC data source directly (it is
allowed in jpa mode too, rejected in mongo mode; the class comment of `LabController` says "JDBC and JPA", the brief says
JDBC only: a documentation mismatch, not a behaviour difference).

## 5. Deployment view

```mermaid
flowchart LR
  subgraph host["Mac, loopback 127.0.0.1 only"]
    p1["20301 - application"]
    p2["20302 - PostgreSQL published port"]
    p3["20303 - MongoDB published port, profile mongo, UNVERIFIED"]
  end
  subgraph compose["Compose project pocketbank-w03"]
    db["service db - container pocketbank-w03-db"]
    vol1[("volume pocketbank-w03-pgdata")]
    mo["service mongo - container pocketbank-w03-mongo"]
    vol2[("volume pocketbank-w03-mongodata")]
  end
  p2 --> db --> vol1
  p3 -.-> mo -.-> vol2
  init["db/init mounted read-only - 10-roles-and-schemas.sh"] --> db
  mi["db/mongo mounted - init-replset.sh and init-replset.js"] -.-> mo
```

PostgreSQL starts with `-c deadlock_timeout=500ms -c max_connections=100 -c log_lock_waits=on` (the default `deadlock_timeout`
is 1 s; 500 ms halves the wait of a deadlock victim in the lab). No `shared_preload_libraries`, hence no `pg_stat_statements`
(known defect 54). Roles: `pocketbank_app` owns the schemas `pocketbank` (application) and `pocketbank_test` (tests), with
`NOSUPERUSER`. The application's JDBC URL fixes the schema; the fixture reset refuses any other schema name.

## 6. Data model

```mermaid
erDiagram
  ACCOUNTS ||--o{ TRANSFERS : "from_account"
  ACCOUNTS ||--o{ TRANSFERS : "to_account"
  ACCOUNTS ||--o{ LEDGER_ENTRIES : "account_id"
  TRANSFERS ||--|{ LEDGER_ENTRIES : "transfer_id"
  ACCOUNTS {
    text id PK "regex A-Za-z0-9- 1 to 32"
    text holder
    text currency "CHECK INR"
    bigint balance_minor "CHECK >= 0, projection"
    bigint opening_minor "CHECK >= 0"
    bigint version "bumped by every write"
    timestamptz updated_at
  }
  TRANSFERS {
    uuid id PK
    text idempotency_key UK "transfers_idempotency_key_key"
    text from_account FK
    text to_account FK "CHECK from <> to"
    bigint amount_minor "CHECK > 0"
    timestamptz created_at
  }
  LEDGER_ENTRIES {
    bigserial id PK
    uuid transfer_id FK
    text account_id FK
    text direction "DEBIT or CREDIT"
    bigint amount_minor "CHECK > 0"
    bigint balance_after_minor "CHECK >= 0"
    timestamptz created_at
  }
  LAB_JOINT {
    text id PK "J1 and J2"
    bigint balance_minor "no per-row check, write-skew lab only"
  }
```

`UNIQUE (transfer_id, direction)` on `ledger_entries` plus the index `ledger_entries_account (account_id, id DESC)` serve the
pairing rule and the statement query. `BEFORE UPDATE OR DELETE` row triggers `ledger_entries_append_only` and
`transfers_append_only` call `pb_ledger_immutable()`, which raises `P0001` ("... is append-only"). `TRUNCATE` is not blocked by
a row trigger; only the owner role does it, and only the fixture reset runs it (a guard, not audit-grade, known defect 11). The
plan-lab tables `plan_entries_noidx` and `plan_entries_idx` (id, account_id, amount_minor, created_at; 100000 rows over
`PL-0001`..`PL-1000`; one btree index `plan_entries_idx_account (account_id, id DESC)` on the second) live outside the money
model and are created only by `scripts/seed-plan-lab.sh` (`db/lab/plan-lab.sql`).

MongoDB mapping (UNVERIFIED): collections `accounts`, `transfers`, `ledger`, `counters`; a unique index on
`transfers.idempotencyKey`, ledger indexes `(accountId, _id desc)` and `transferId`. There is no foreign key, no check
constraint and no append-only trigger: the application code carries those rules, so `INV-IMMUTABLE` is not enforced in the
document store. Ledger ids come from a `counters` document updated in the same transaction, a deliberate global hot spot.

## 7. Package map

| Package | Files | Responsibility | Depends on |
|---|---|---|---|
| root | `PocketBankApplication` | Boot entry, `@ConfigurationPropertiesScan` | all |
| `domain` | 17 (records, enums, exceptions) | Language of the bank: `TransferCommand`, `TransferOptions` (strategy, isolation, lockOrder, gapMs, failAt, transactional), `TransferResult`, `Reconciliation`, `RetryableTransferException` with `Kind` | nothing |
| `port` | 3 interfaces | `TransferEngine` (ONE attempt in ONE transaction, no retry), `AuditEngine`, `FixtureEngine` | `domain` |
| `config` | `EngineConfig`, `PocketBankProperties`, `ClockConfig` | Validates properties, selects the adapter, refuses unsafe defaults at start | `port`, adapters |
| `service` | `TransferService`, `RetryPolicy`, `TransferMetrics`, `AuditService`, `FixtureService` | Retry loop shared by all adapters, counters, thin delegations | `port`, `domain` |
| `engine.jdbc` | `JdbcTransferEngine`, `JdbcAuditEngine`, `JdbcFixtureEngine`, `JdbcSql`, `SqlStates` | Primary adapter: SQL as constants, one `TransactionTemplate` per isolation level, SQLSTATE classification | `port`, `domain` |
| `engine.jpa` | `JpaTransferEngine`, three entities | Comparison adapter: plain `EntityManager`, `@Version`, `PESSIMISTIC_WRITE`, native guarded update (UNVERIFIED on Hibernate 7) | `port`, `domain` |
| `engine.mongo` | `MongoTransferEngine`, `MongoAuditEngine`, `MongoFixtureEngine`, `MongoConfig`, `MongoDocs`, `MongoUnavailableException` | Comparison adapter on `mongodb-driver-sync` with `ClientSession` (UNVERIFIED) | `port`, `domain` |
| `api` | controllers, `ApiExceptionHandler`, `Ids`, `RequestContextFilter`, `LabDisabledController` | HTTP contract, validation, error mapping | `service`, `domain` |
| `admin` | `AdminController`, `AdminAuth` | Token-protected reset and stats | `service` |
| `lab` | `LabController`, `IsolationProbe`, `Cli`, `LoadGenerator`, `TransferClient` | Lab endpoints (404 when off) and the command-line tools | `service`, `domain` |

Dependency rule: `domain` depends on nothing, `port` only on `domain`, adapters implement `port`, the service layer depends on
ports, never on an adapter. An adapter never calls another adapter. A static check by reading: no class in `service` imports
`engine.*` (verify on the Mac with `grep -R "engine\." src/main/java/com/senior/pocketbank/service`).

## 8. Transaction boundaries and the retry loop

`TransferEngine.transfer(...)` performs ONE attempt in ONE database transaction and throws `RetryableTransferException` for the
conditions that a fresh attempt may cure. `TransferService.transfer(...)` owns the loop; the adapters never loop. This is the
reason the retry sits outside the transaction: a failed transaction (aborted by PostgreSQL after 40001 or 40P01) cannot be
continued, only restarted.

| Layer | What it owns |
|---|---|
| Controller | Validation (`Ids`), JSON binding, response status |
| `TransferService` | Attempt counter 1..`max-attempts` (5), `RetryPolicy` ceiling `min(200, 10 x 2^(attempt-1))` ms (10, 20, 40, 80 for attempts 1 to 4, 160 not reached with 5 attempts) and a uniform jitter in `[0, ceiling]` (full jitter), counters, rethrow of the last `RetryableTransferException` on exhaustion |
| Engine | One transaction: idempotency lookup, existence check, two writes in lock order, transfer row, two ledger rows; commit or rollback |
| Database | Row locks, MVCC snapshot per statement (READ COMMITTED) or per transaction (REPEATABLE READ, SERIALIZABLE), constraints, deadlock detection, timeouts |

Worst case of one request (PREDICTED from the settings): about `max-attempts x (transaction timeout 5 s + backoff)`, but the
tighter bounds `lock_timeout` 3 s and `statement_timeout` 5 s usually fire first. A lock timeout (55P03) is retryable; after
five attempts the answer is `503 try_again` (known defect 50: `db_busy` is for connection failures or a lock failure that
escapes the loop).

## 9. Sequence: the default transfer (CONDITIONAL_UPDATE, READ COMMITTED, lock order ID)

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant TC as TransferController
  participant TS as TransferService
  participant E as JdbcTransferEngine
  participant DB as PostgreSQL 16 (simulated, container)
  C->>TC: POST /transfers with Idempotency-Key
  TC->>TC: validate key, ids, amount (400 on error)
  TC->>TS: transfer(command, defaults)
  TS->>E: attempt 1
  E->>DB: BEGIN (READ COMMITTED, timeout 5 s)
  E->>DB: SELECT transfer by idempotency key (none)
  E->>DB: SELECT both accounts exist
  E->>DB: UPDATE debit smaller id first, guard balance >= amount, RETURNING
  Note over E,DB: row lock on first account held until COMMIT
  E->>DB: UPDATE credit second id, relative amount
  Note over E,DB: row lock on second account held until COMMIT
  E->>DB: INSERT transfer, INSERT DEBIT entry, INSERT CREDIT entry
  E->>DB: COMMIT
  E-->>TS: TransferResult replayed false
  TS-->>TC: result with attempts 1
  TC-->>C: 201 Created
```

Both row locks are held from their UPDATE until COMMIT, so the lock hold time of a transfer is the whole transaction, not the
single statement. That is why throughput on one hot account is bounded by `1 / lock hold time` ([04 Concepts](04-CONCEPTS.md)).
The debit goes to the smaller account id first whatever the direction (lock order `ID`), which makes the deadlock cycle
impossible between conditional-update transfers.

## 10. Sequence: replay (same Idempotency-Key)

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant TS as TransferService
  participant E as JdbcTransferEngine
  participant DB as PostgreSQL 16 (simulated)
  C->>TS: same key, same from, to, amount
  TS->>E: attempt 1
  E->>DB: BEGIN
  E->>DB: SELECT transfer WHERE idempotency_key (found)
  E->>DB: SELECT ledger balances of this transfer
  Note over E: compare from, to, amount with the stored row
  E->>DB: COMMIT (nothing written)
  E-->>TS: TransferResult replayed true
  TS-->>C: 200 OK, original transferId and balances
  Note over C,TS: same key but other amount gives 422 idempotency_key_reused
```

A replay returns the two `balance_after_minor` values from the stored ledger lines, not the current balances, so the answer is
identical to the first one even after later transfers. The counter `replayed` rises, `committed` does not.

## 11. Sequence: insufficient funds

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant TS as TransferService
  participant E as JdbcTransferEngine
  participant DB as PostgreSQL 16 (simulated)
  C->>TS: transfer 50000 from account holding 30000
  TS->>E: attempt 1
  E->>DB: BEGIN
  E->>DB: UPDATE debit WHERE balance >= 50000 (0 rows)
  E->>DB: SELECT does the account exist (yes)
  E->>DB: ROLLBACK
  E-->>TS: InsufficientFundsException
  TS-->>C: 422 insufficient_funds
  Note over E,DB: credit, transfer and ledger rows never attempted
```

Check and write are ONE statement: there is no window between "enough?" and "debit", which is why no extra lock or isolation
level is needed for INV-NONNEG. After a 0-row result the engine re-checks existence so an unknown account answers
`404 unknown_account`, not 422. For the concurrent form (a duplicate whose debit finds the money gone because the winner just
committed), the engine re-reads the key in a fresh transaction and answers the replay (section 12).

## 12. Sequence: concurrent duplicate key (unique-constraint race)

```mermaid
sequenceDiagram
  autonumber
  participant R1 as Request 1
  participant R2 as Request 2 same key
  participant E as JdbcTransferEngine
  participant DB as PostgreSQL 16 (simulated)
  R1->>E: attempt
  R2->>E: attempt
  E->>DB: tx1 SELECT by key (none)
  E->>DB: tx2 SELECT by key (none)
  E->>DB: tx1 debit, credit, INSERT transfer (key)
  E->>DB: tx2 debit waits on the row lock of tx1
  E->>DB: tx1 COMMIT
  E->>DB: tx2 guarded debit re-evaluated, may match 0 rows or hit unique violation 23505
  Note over E,DB: tx2 is aborted, the error is caught OUTSIDE the template
  E->>DB: NEW tx READ COMMITTED SELECT by key (found)
  E-->>R1: 201 replayed false
  E-->>R2: 200 replayed true
```

Why OUTSIDE the template: after a failed statement PostgreSQL marks the transaction aborted ("current transaction is aborted,
commands ignored until end of transaction block"), so the lookup must run in a new transaction. Tests:
`TransferContractTest#concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`, `#concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`.

## 13. Sequence: injected failure rolls back both legs

```mermaid
sequenceDiagram
  autonumber
  participant L as Lab client
  participant TS as TransferService
  participant E as JdbcTransferEngine
  participant DB as PostgreSQL 16 (simulated)
  L->>TS: POST /lab/transfers failAt AFTER_DEBIT
  TS->>E: attempt 1
  E->>DB: BEGIN
  E->>DB: UPDATE debit (applied inside the transaction)
  E->>E: failAt reached, throw InjectedFailureException
  E->>DB: ROLLBACK (debit undone)
  E-->>TS: InjectedFailureException (not retryable)
  TS-->>L: 500 injected_failure
  Note over L,DB: balances, ledger, transfers unchanged, counter injectedFailures increments
  L->>TS: same key without failAt
  TS-->>L: 201 committed once
```

`AFTER_CREDIT` and `AFTER_LEDGER` throw at later points; the result is the same because nothing commits before the end. The
same key then commits because the failed attempt left no transfer row (S03-05, INV-PAIRED, INV-ONCE). In MongoDB with
`transactional=false` the picture changes (section 19).

## 14. Sequence: deadlock and bounded retry (lock order REQUEST, lab only)

```mermaid
sequenceDiagram
  autonumber
  participant T1 as Transfer A to B
  participant T2 as Transfer B to A
  participant DB as PostgreSQL 16 (simulated), deadlock_timeout 500 ms
  T1->>DB: UPDATE ACC-A (lock A)
  T2->>DB: UPDATE ACC-B (lock B)
  Note over T1,T2: both sleep gapMs 200 between the two writes
  T1->>DB: UPDATE ACC-B (waits for T2)
  T2->>DB: UPDATE ACC-A (waits for T1)
  Note over DB: wait cycle, detector runs after 500 ms
  DB-->>T2: ERROR 40P01 deadlock detected (victim)
  DB-->>T1: lock B granted after T2 rolled back
  T1->>DB: COMMIT
  Note over T2: RetryableTransferException DEADLOCK, TransferService sleeps jitter 0..10 ms
  T2->>DB: attempt 2 whole transaction again
  T2->>DB: COMMIT
  Note over T1,T2: attempts 1 and 2, deadlocks counter 1, retries counter 1
```

The victim is chosen by PostgreSQL (typically the transaction whose detector fires, not predictable), so the scenario asserts
`deadlocks >= 1` only when a deadlock formed and prints a NOTE otherwise. With lock order `ID` (default) both transactions
lock `ACC-A` first, one waits behind the other, and no cycle can form. Retry is bounded: the ceiling for the first sleep is
10 ms, for the second 20 ms, then 40, 80; after the fifth attempt the last exception propagates.

## 15. Sequence: retry exhaustion

```mermaid
sequenceDiagram
  autonumber
  participant C as Client
  participant TS as TransferService
  participant E as Engine (any adapter)
  participant EH as ApiExceptionHandler
  C->>TS: transfer (max-attempts 5, or 1 with --max-attempts 1)
  loop attempts 1 to max
    TS->>E: attempt n
    E-->>TS: RetryableTransferException (40001, 40P01, 55P03, version conflict, Mongo transient)
    TS->>TS: counters up, sleep random 0..min(200, 10 x 2^(n-1)) ms
  end
  TS-->>EH: last RetryableTransferException, exhausted counter up
  EH-->>C: 503 try_again with Retry-After 1
  Note over C: money did NOT move, the same Idempotency-Key may be retried later
```

`RetryExhaustionTest` (3 tests) forces this with a stub engine. In a real run, `OPTIMISTIC` on a hot account is the usual
source: many transactions read the same version, one wins, the rest conflict, retry and conflict again.

## 16. Sequence: optimistic conflict and pessimistic locking

```mermaid
sequenceDiagram
  autonumber
  participant T1 as Transfer 1 (OPTIMISTIC)
  participant T2 as Transfer 2 (OPTIMISTIC)
  participant DB as PostgreSQL 16 (simulated)
  T1->>DB: SELECT balance, version (version 7)
  T2->>DB: SELECT balance, version (version 7)
  T1->>DB: UPDATE ... WHERE id AND version = 7 (1 row, version becomes 8)
  T2->>DB: UPDATE ... WHERE id AND version = 7 (0 rows)
  Note over T2: VERSION_CONFLICT, retryable, new attempt reads version 8
```

```mermaid
sequenceDiagram
  autonumber
  participant T1 as Transfer 1 (PESSIMISTIC)
  participant T2 as Transfer 2 (PESSIMISTIC)
  participant DB as PostgreSQL 16 (simulated)
  T1->>DB: SELECT ... WHERE id IN (a,b) ORDER BY id FOR UPDATE
  T2->>DB: same SELECT FOR UPDATE (blocks in the lock queue)
  T1->>DB: check funds in Java, UPDATE both rows, INSERT rows, COMMIT
  DB-->>T2: locks granted, rows re-read at the new committed values
  T2->>DB: check funds, UPDATE, INSERT, COMMIT
```

Optimistic control never blocks, so contention shows up as retries (a storm on a hot row); pessimistic control queues the
callers on the lock, so contention shows up as latency. The conditional update is a third shape: it queues on the row lock like
pessimistic, but it holds the lock for the shortest time because there is no read round trip. With lock order `REQUEST`
(lab) `PESSIMISTIC` locks one row, sleeps `gapMs`, then locks the second, which can deadlock exactly like the conditional
update does.

## 17. Sequence: the JPA adapter (comparison)

```mermaid
sequenceDiagram
  autonumber
  participant TS as TransferService
  participant E as JpaTransferEngine
  participant EM as EntityManager (Hibernate 7, UNVERIFIED)
  participant DB as PostgreSQL 16 (simulated)
  TS->>E: attempt n
  E->>EM: begin transaction (isolation applied through TransactionTemplate)
  alt CONDITIONAL_UPDATE
    E->>EM: native UPDATE ... RETURNING via getResultList
    EM->>DB: guarded UPDATE
  else PESSIMISTIC
    E->>EM: find AccountEntity with PESSIMISTIC_WRITE in lock order
    EM->>DB: SELECT ... FOR UPDATE
  else OPTIMISTIC
    E->>EM: find, change balance, flush
    EM->>DB: UPDATE ... WHERE id AND version = ?
    DB-->>EM: 0 rows, OptimisticLockException mapped to VERSION_CONFLICT
  end
  E->>EM: persist TransferEntity and two LedgerEntryEntity
  EM->>DB: INSERT transfer, INSERT entries
  E->>EM: commit
  E-->>TS: TransferResult
```

The JPA adapter passes the same contract tests as JDBC. The differences are in cost and visibility (extra SELECTs, a persistence
context, flush timing, the `@Version` column), not in correctness. `UNSAFE_READ_MODIFY_WRITE` is refused (`400 unsupported_option`).
Reads and the reconciliation still use plain SQL.

## 18. Sequence: MongoDB transactional transfer (UNVERIFIED)

```mermaid
sequenceDiagram
  autonumber
  participant TS as TransferService
  participant E as MongoTransferEngine (UNVERIFIED)
  participant S as ClientSession
  participant M as MongoDB 7 replica set rs0 (simulated, single node)
  TS->>E: attempt n
  E->>S: startTransaction (readConcern snapshot, writeConcern majority)
  E->>M: find transfer by idempotencyKey
  E->>M: findOneAndUpdate debit with filter balanceMinor >= amount
  E->>M: findOneAndUpdate credit
  E->>M: update counters for the ledger id
  E->>M: insert transfer document and two ledger documents
  E->>S: commitTransaction
  alt WriteConflict 112 or TransientTransactionError label or UnknownTransactionCommitResult
    E-->>TS: RetryableTransferException MONGO_TRANSIENT
    TS->>TS: bounded retry, same policy as SQL
  else MongoTimeoutException or MongoSocketException
    E-->>TS: MongoUnavailableException, 503 db_busy
  end
  E-->>TS: TransferResult isolation SNAPSHOT
```

The comparison is about transaction scope and modelling cost, not about the absence of guarantees: MongoDB offers
multi-document ACID transactions on a replica set (or sharded cluster), at the price of a transaction retry loop for
transient errors, snapshot read concern, explicit write concern and the discipline of writing the invariants (no foreign
keys, no checks, no append-only trigger) in application code. Two aspects deserve attention: a conflicting writer fails fast
with `WriteConflict` rather than waiting on a row lock (so a hot account tends to a retry storm, like `OPTIMISTIC`), and the
`counters` document that issues ledger ids is a global hot spot. Lock order is irrelevant here and reported as `IGNORED`.

## 19. Sequence: MongoDB non-transactional option (UNVERIFIED, lab only)

```mermaid
sequenceDiagram
  autonumber
  participant L as Lab client
  participant E as MongoTransferEngine (UNVERIFIED)
  participant M as MongoDB 7 replica set rs0 (simulated)
  L->>E: POST /lab/transfers transactional false, failAt AFTER_DEBIT
  E->>M: insert transfer document first (claims the idempotency key)
  E->>M: findOneAndUpdate debit (committed immediately)
  E->>E: failAt reached, throw InjectedFailureException
  E-->>L: 500 injected_failure, isolation reported NONE
  Note over M: debit stays, credit and ledger were never written
  L->>E: GET /audit/reconciliation
  E-->>L: ok false, INV-LEDGER, INV-TOTAL and INV-PAIRED reported broken
```

Each independent write is atomic on its own document (that is a property of single-document operations), but nothing links the
debit, the credit and the ledger. The demonstration shows what a transaction buys: the reconciliation, not the database,
detects the damage. It is available only for `CONDITIONAL_UPDATE` on the mongo adapter; the jdbc and jpa adapters refuse
`transactional=false` with `400 unsupported_option`. S03-12 (UNVERIFIED, SKIPPED without the container) exercises both modes.

## 20. Sequence: the isolation probe and the pool squeeze

```mermaid
sequenceDiagram
  autonumber
  participant L as Lab client
  participant P as IsolationProbe
  participant A as Thread 1 (connection 1)
  participant B as Thread 2 (connection 2)
  participant DB as PostgreSQL 16 (simulated)
  L->>P: GET /lab/isolation-probe write-skew at REPEATABLE READ
  P->>A: start, BEGIN at the requested isolation
  P->>B: start, BEGIN at the requested isolation
  A->>DB: SELECT sum of J1 and J2 (200)
  B->>DB: SELECT sum of J1 and J2 (200)
  Note over A,B: CyclicBarrier, never a sleep
  A->>DB: UPDATE J1 minus 150, COMMIT
  B->>DB: UPDATE J2 minus 150
  alt REPEATABLE READ
    B->>DB: COMMIT (sum is now minus 100, anomaly)
  else SERIALIZABLE
    DB-->>B: ERROR 40001 could not serialize
    Note over B: secondTransaction aborted_40001, no anomaly
  end
  P-->>L: observations, anomalyObserved, secondTransaction
```

The probe needs a pool of at least 3 (two probe threads plus the request's own connection) and answers `400 probe_needs_pool`
otherwise. For the pool squeeze (S03-10), a slow transfer (`gapMs`) holds two row locks and one connection for seconds; a
second transfer on the same accounts waits on the lock (up to `lock_timeout` 3 s); with a pool of 3 and eight slow
transfers, the later requests wait for a connection (up to 1000 ms) and then answer `503 db_busy`; the waits are REPORTED,
not forced, and the pool recovers when the slow transactions end.

## 21. Per-attempt state machine

```mermaid
stateDiagram-v2
  [*] --> Received
  Received --> Rejected: "validation fails (400)"
  Received --> Attempting: "attempt n of max 5"
  Attempting --> Replayed: "key found, same parameters (200)"
  Attempting --> KeyReused: "key found, other parameters (422)"
  Attempting --> Refused: "0 rows on guarded debit (422) or unknown account (404)"
  Attempting --> Injected: "failAt reached (500, rollback)"
  Attempting --> Committed: "COMMIT (201)"
  Attempting --> Backoff: "RetryableTransferException"
  Backoff --> Attempting: "sleep jitter, n + 1"
  Backoff --> Exhausted: "n = max attempts"
  Exhausted --> [*]: "503 try_again, Retry-After 1"
  Replayed --> [*]
  KeyReused --> [*]
  Refused --> [*]
  Injected --> [*]
  Committed --> [*]
  Rejected --> [*]
```

Not shown: `504 deadline_exceeded` (SQLSTATE 57014 or a transaction timeout) and `503 db_busy` (no connection within 1000 ms)
end an attempt without entering the retry loop.

## 22. Lock order diagrams

```mermaid
flowchart LR
  subgraph idorder["Lock order ID (default): no cycle possible"]
    a1["A to B transfer: lock ACC-A then ACC-B"]
    b1["B to A transfer: lock ACC-A then ACC-B"]
    a1 --> x1["second waits behind the first, then proceeds"]
    b1 --> x1
  end
  subgraph reqorder["Lock order REQUEST (lab only): cycle possible"]
    a2["A to B transfer: lock ACC-A then ACC-B"]
    b2["B to A transfer: lock ACC-B then ACC-A"]
    a2 --> y1["each holds one lock and waits for the other"]
    b2 --> y1
    y1 --> y2["PostgreSQL aborts one: 40P01 after deadlock_timeout 500 ms"]
  end
```

```mermaid
flowchart TB
  subgraph wf["Wait-for graph in the deadlock lab (ILLUSTRATIVE)"]
    tA["transaction A holds ACC-A"] -->|"waits for"| tB["transaction B holds ACC-B"]
    tB -->|"waits for"| tA
  end
```

The ID order is `ORDER BY id COLLATE "C"` in SQL and `String.compareTo` in Java, which agree for the ASCII ids the pattern
`[A-Za-z0-9-]{1,32}` allows; a locale collation could disagree, which is why the collation is explicit. A sort rule applied on
both sides of every transfer is the cheapest deadlock prevention there is: it removes the possibility of the cycle instead
of detecting it. Retry remains as protection for the cases that ordering cannot prevent (serialization failures, version
conflicts, lock timeouts).

## 23. Concurrency view

| Element | Count | Notes |
|---|---|---|
| Tomcat request threads | 200 (`server.tomcat.threads.max`, platform threads) | Far more than the pool: 200 requests can wait for 10 connections |
| Hikari connections | 10 (`--pool` 1..50) | The real concurrency limit at the database; waiting threads give up after 1000 ms |
| PostgreSQL backends | at most 100 (`max_connections`) | One backend process per connection |
| Row locks per transfer | 2 | Held from the UPDATE until COMMIT |
| Retry sleeps | up to 4 | `Thread.sleep` inside the request thread, holding no connection |
| Isolation probe threads | 2 | Plus the caller |
| `TransferClient` threads | 1..100 | Loopback client |

Little's Law (L = lambda x W, ILLUSTRATIVE): with N = 10 connections and a transaction time W = 10 ms (ASSUMPTION, AS-10), at
most `N / W` = 1000 transactions per second can be in progress across the pool. For one hot account the bound is lower:
if two row locks are held for the whole 10 ms transaction, transfers touching that account serialise, so at most
`1 / 0.010` = 100 transactions per second on that row (ILLUSTRATIVE; never measured). More threads or a larger pool do not
raise that ceiling and can lower throughput (more waiters, more context switching, longer queues, a higher chance of lock
timeouts). The foundation [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) has the general worked examples.

## 24. Failure modes

| Failure | Where it shows | Effect | Mitigation in the design |
|---|---|---|---|
| Overdraft attempt | Guarded UPDATE matches 0 rows | 422, nothing written | Single conditional statement |
| Duplicate request | Unique key | 200 replay | `Idempotency-Key`, re-read in a new transaction |
| Opposite-direction deadlock (lab) | PostgreSQL 40P01 | One victim retried | Lock order `ID`, bounded retry with jitter |
| Serialization failure (REPEATABLE READ, SERIALIZABLE) | 40001 | One victim retried | Retry loop; only the lab selects those levels |
| Lock wait too long | 55P03 after 3 s | Retried, then `503 try_again` | `lock_timeout`, bounded attempts |
| Slow statement | 57014 after 5 s | `504 deadline_exceeded` | `statement_timeout` |
| Pool exhausted | No connection in 1000 ms | `503 db_busy`, `Retry-After: 1` | Bounded pool wait; load shedding by the client |
| Database down | Connection errors (SQLSTATE 08xx) | `503 db_busy` | Hikari `initialization-fail-timeout` 10 s at start |
| Hot account | One row lock | Throughput capped by `1 / hold time` | Sections 27 and 28 |
| Lost update in flawed baseline | `UNSAFE_READ_MODIFY_WRITE` at READ COMMITTED | Balance differs from ledger | Lab only; REPORTED, S03-03 |
| Partial writes in MongoDB `transactional=false` (UNVERIFIED) | Reconciliation | Broken invariants | Lab only; the transactional mode |
| Process crash mid-transaction | Database rolls back | No partial transfer | Atomic commit; the client retries with the same key |
| Corrupted balance by hand | Reconciliation `ok:false` | Reported for the account and the total | Auditor endpoint, `db.sh invariants` |

## 25. Observability

| Signal | Source |
|---|---|
| Transfer counters (attempts, committed, replayed, retries, per-kind failures, exhausted, insufficient funds, injected failures) | `GET /admin/stats` (`TransferMetrics`) |
| Pool gauges (`active`, `idle`, `pending`, `total`, `max`) | `GET /admin/stats` |
| Health and metrics | `GET /actuator/health`, `/actuator/metrics` (nothing else is exposed) |
| Sessions and waits | `bash scripts/db.sh activity` (`pg_stat_activity`), `bash scripts/db.sh locks` (`pg_locks`, blocked and blocking) |
| Lock waits and deadlocks | PostgreSQL log with `log_lock_waits=on` (waits beyond `deadlock_timeout`) and the deadlock report |
| Plans | `bash scripts/db.sh plan` (`EXPLAIN (ANALYZE, BUFFERS)` on both plan-lab tables) |
| Invariants | `bash scripts/db.sh invariants`, `GET /audit/reconciliation` |
| JVM | `bash scripts/thread-dump.sh`, `bash scripts/jfr.sh`, `.run/logs/pocketbank.log` |

No `pg_stat_statements` (it needs `shared_preload_libraries`, known defect 54). Request ids travel in `X-Request-Id`.

## 26. Technology alternatives (decision map)

| Question | Chosen | Alternative considered | Why chosen (ADR) |
|---|---|---|---|
| Web stack | Spring MVC on platform threads | WebFlux, virtual threads | Blocking JDBC fits MVC; Week 02 compared threads (ADR-001) |
| Database for tests | Real PostgreSQL in Compose | H2, Testcontainers | Locking and isolation are engine behaviour (ADR-002, ADR-013) |
| Money type | `long` minor units | `BigDecimal`, `double` | Exact, cheap, no rounding (ADR-003) |
| Balance | Projection kept in the same transaction, ledger is truth | Balance computed from ledger on read | O(1) reads, auditable (ADR-004) |
| Default write | Conditional UPDATE, ordered locks | Read-modify-write, SERIALIZABLE everywhere | Smallest critical section, no lost update (ADR-005) |
| Strategies | Four, compared | One | The comparison is the lesson (ADR-006) |
| Isolation and retry | READ COMMITTED default, retry on 40001 | SERIALIZABLE everywhere | Cheapest correct default, other levels in the lab (ADR-007) |
| Deadlock | Prevent by ordering, bounded jittered retry | Rely on detection alone | Prevention first, retry as protection (ADR-008) |
| Idempotency | Unique key in the database | In-memory set, Redis | Survives restart, atomic with the write (ADR-009) |
| Data access | JDBC primary, JPA comparison | JPA only | SQL is visible, the comparison is fair (ADR-010) |
| Document store | MongoDB replica-set variant (UNVERIFIED) | none | Compare transaction scope and modelling cost (ADR-011) |
| Audit | Reconciliation as a first-class endpoint | Trust the code | Detects what constraints cannot (ADR-012) |
| Admin and lab | Loopback, token, lab gate | Open endpoints | Secure defaults (ADR-014) |
| Credentials | Per-run random in `.run/` | Fixed lab passwords | No secret in files (ADR-015) |
| Schema | `schema.sql` with idempotent DDL | Flyway | Scope; migration is a later week (ADR-016) |

Detailed comparisons are in [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md); the decision record is in
[22 Decision defence](22-DECISION-DEFENSE.md).

## 27. Scaling evolution (design text, ILLUSTRATIVE, not implemented)

| Stage | Trigger (ASSUMPTION) | Change | What it costs |
|---|---|---|---|
| 0. This lab | One account pair, tens of transfers per second | Synchronous projection, one row lock per account | A hot account serialises at about `1 / hold time` |
| 1. Shorter holds | Lock waits dominate latency | Conditional update (done), no round trips inside the transaction, no work after the first lock | Already in the default |
| 2. Split the hot balance | One account (a merchant, a settlement account) receives most credits | N sub-balances (buckets) per account, credit picks a bucket, debit sums or drains buckets | Reads must sum buckets; "insufficient funds" is no longer one row |
| 3. Ledger append with asynchronous projection | Even buckets contend | Transfers only append immutable ledger rows (no row lock on the account), a projector updates balances; balance checks use the ledger or a reservation | Eventual balances; the guard against overdraft moves to a reservation step; needs an outbox or change feed (later weeks) |
| 4. Batching | Many tiny credits to one account | Group credits into one update per interval | Latency; partial-batch failure semantics |
| 5. Partition by account | One database is the ceiling | Shard by account id, cross-shard transfers need a saga or a two-account coordinator | Loss of the single-transaction guarantee; compensating actions |
| 6. Read replicas | Statement reads dominate | Reads from replicas, writes on the primary | Replication lag, read-your-writes issues (Week 14) |

Each step trades a guarantee for capacity; the lab's value is to show the first stage clearly and name the costs of the next.
The numbers that trigger a step come from your own measurements ([11 Performance](11-PERFORMANCE.md), blank until you fill them).

## 28. Hot-row ceiling, Little's Law, and why bigger pools can hurt (ILLUSTRATIVE)

| Quantity | Formula | Example (ASSUMPTION values) |
|---|---|---|
| Pool throughput bound | `N / W` | 10 connections, W = 10 ms: at most 1000 tps |
| Hot-row bound | `1 / hold` (two locks held to commit, one hot account) | hold = 10 ms: at most 100 tps on that account |
| Needed connections for a target | `lambda x W` | 100 tps x 10 ms = 1 connection busy on average; the rest wait for the row, not for CPU |
| Retry amplification (OPTIMISTIC, hot row, k concurrent) | about k attempts for one success in the worst round | 10 concurrent: up to 10 attempts per commit in a round; with 5 attempts the tail exhausts (503) |
| Lock queue wait | about `(queue length) x hold` | 20 waiters x 10 ms = 200 ms, above 3 s only when hold is far above the assumption |

A transfer that waits for a lock still holds its connection, so lock waits convert directly into connection hold time
(7A.D item 2 in the specification). When 200 Tomcat threads wait for 10 connections and 10 connections wait for one row lock,
adding connections only adds waiters on the same row. That is the reason the default pool is small and the scenarios show it.

## 29. Where each architecture question is answered

| Question | Document |
|---|---|
| What exactly is each class doing | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
| Every property and its default | [07 Configuration](07-CONFIGURATION.md) |
| How to run and read each experiment | [09 Scenarios](09-SCENARIOS.md), [08 Runbook](08-RUNBOOK.md) |
| Why each concept works | [04 Concepts](04-CONCEPTS.md) |
| Threat model | [12 Security](12-SECURITY.md) |
| Cloud equivalents | [14 Cloud mapping](14-CLOUD-MAPPING.md) |
| Capacity arithmetic | [19 Capacity planning](19-CAPACITY-PLANNING.md) |
| Migration and evolution | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) |
