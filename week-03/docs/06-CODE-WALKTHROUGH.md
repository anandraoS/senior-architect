# 06 - Code Walkthrough (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Everything below was written by reading the files in this folder. Nothing was compiled, started, tested or measured.
Where a sentence depends on Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 / JUnit 6 / Hikari 7, PostgreSQL 16 or MongoDB 7 behaviour it is UNVERIFIED and
the check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)) is named. The whole MongoDB variant is UNVERIFIED wherever it appears.
Numbers are labelled PREDICTED / ILLUSTRATIVE / ESTIMATE. Line numbers are those of the files as read for this document; the complete sources are in
[06a-SOURCE-LISTING-MAIN.md](06a-SOURCE-LISTING-MAIN.md), [06b-SOURCE-LISTING-TEST.md](06b-SOURCE-LISTING-TEST.md) and
[06c-SOURCE-LISTING-SCRIPTS.md](06c-SOURCE-LISTING-SCRIPTS.md); the design is in [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the theory in
[04-CONCEPTS.md](04-CONCEPTS.md), the formulas in [05-NOTES.md](05-NOTES.md), every property in [07-CONFIGURATION.md](07-CONFIGURATION.md), the procedures in
[08-RUNBOOK.md](08-RUNBOOK.md), the scenarios in [09-SCENARIOS.md](09-SCENARIOS.md) and the test strategy in [10-TESTING.md](10-TESTING.md).

Contents: 1 Reading order and conventions, 2 Complete file tree with line counts, 3 Dependencies, package structure and layering, 4 Runtime call flows,
5 Main code by package (every class), 6 Annotation reference, 7 Concurrency: locks, transactions and shared state, 8 Exception handling and the
exception-to-HTTP table, 9 SQL and schema objects, 10 Scripts, 11 Scenarios, 12 Tests (all 161 declared), 13 Observations O-01 .. O-83, 14 Extension recipes.

---

## 1. Reading order and conventions

Read the code in this order: `domain` (types, 15 small files) then `port` (three interfaces) then `service/TransferService` and `RetryPolicy` (the retry loop) then
`engine/jdbc/JdbcTransferEngine` with `JdbcSql` (the money path) then `api/ApiExceptionHandler` (what the client sees) then `config` (startup refusals) then the
comparison adapters (`engine/jpa`, `engine/mongo`, UNVERIFIED) then `admin` and `lab`. The tests (section 12) are a second, executable description of the same
contract: [10-TESTING.md](10-TESTING.md) says how they are run.

Conventions used in this document:

- "attempt" is one call of `TransferEngine.transfer` in one transaction; the retry loop is in `TransferService`, never in an engine.
- Money is a `long` of minor units (INR paise): `1000000` = INR 10,000.00, the standard transfer `50000` = INR 500.00, the fixture total `2000000`.
- "leg" is one of the two balance updates of a transfer (debit of `from`, credit of `to`).
- Item numbers ("17 section 8 item N") refer to the numbered known-defects list in [17-VERIFICATION.md](17-VERIFICATION.md) section "Known defects and limitations";
  `O-nn` are the observations of section 13 of this document (O-01 .. O-64 equal items 1 .. 64 of the design brief; O-65 and later follow 17 section 8 and then this document).
- Only one application instance runs at a time (ports 20301 application, 20302 PostgreSQL, 20303 MongoDB with the Compose profile `mongo`, everything bound to 127.0.0.1).

---

## 2. Complete file tree with line counts

Counts are `wc -l` of the files as read (main Java 61 files 6247 lines, test Java 22 files 3532 lines, scripts 15 files 2242 lines, scenarios 12 files 1873 lines).

```
week-03/
  README.md  GENERATION_BRIEF.md (design contract, read-only)  SCENARIO_COVERAGE.md
  pom.xml (107)  compose.yaml (117)  env.example (22)  .gitignore (10)
  db/
    init/10-roles-and-schemas.sh (57)        creates role pocketbank_app and schemas pocketbank, pocketbank_test (first start only)
    mongo/init-replset.sh (23)               health check helper inside the mongo container (UNVERIFIED)
    mongo/init-replset.js (65)               authenticates, rs.initiate once, reports PRIMARY (UNVERIFIED)
  scripts/  (15 files, 2242 lines)
    lib.sh (867)  start.sh (247)  db.sh (240)  db-up.sh (177)  run-scenario.sh (142)  jfr.sh (97)  stop.sh (82)  thread-dump.sh (77)
    test.sh (65)  reset.sh (63)  seed.sh (48)  load.sh (42)  health.sh (38)  seed-plan-lab.sh (36)  _mvn.sh (21)
  scenarios/  (12 files, 1873 lines)
    S03-01.sh (117)  S03-02.sh (103)  S03-03.sh (181)  S03-04.sh (104)  S03-05.sh (125)  S03-06.sh (234)
    S03-07.sh (136)  S03-08.sh (101)  S03-09.sh (114)  S03-10.sh (261)  S03-11.sh (203)  S03-12.sh (194)
  src/main/resources/
    application.properties (86)   db/schema.sql (69)   db/lab/plan-lab.sql (39)
  src/main/java/com/senior/pocketbank/  (61 files, 6247 lines)
    PocketBankApplication.java (19)
    config/    ClockConfig (20)  EngineConfig (93)  PocketBankProperties (57)
    domain/    Account (5)  AccountRecon (6)  FailAt (9)  IdempotencyConflictException (8)  InjectedFailureException (8)
               InsufficientFundsException (8)  Isolation (8)  LedgerEntry (9)  LockOrder (9)  Reconciliation (9)
               RetryableTransferException (22)  Strategy (13)  TransferCommand (5)  TransferOptions (16)  TransferResult (15)
               UnknownAccountException (8)  UnsupportedOptionException (8)
    port/      AuditEngine (23)  FixtureEngine (15)  TransferEngine (36)
    service/   AuditService (45)  FixtureService (57)  RetryPolicy (49)  TransferMetrics (105)  TransferService (117)
    engine/jdbc/   JdbcAuditEngine (106)  JdbcFixtureEngine (93)  JdbcSql (163)  JdbcTransferEngine (513)  SqlStates (112)
    engine/jpa/    AccountEntity (59)  JpaTransferEngine (474)  LedgerEntryEntity (62)  TransferEntity (54)
    engine/mongo/  MongoAuditEngine (175)  MongoConfig (146)  MongoDocs (57)  MongoFixtureEngine (84)  MongoTransferEngine (518)
                   MongoUnavailableException (19)
    api/       AccountController (67)  ApiError (11)  ApiException (37)  ApiExceptionHandler (193)  AuditController (24)  Ids (86)
               LabDisabledController (21)  RequestContext (27)  RequestContextFilter (38)  TransferController (57)
    admin/     AdminAuth (36)  AdminController (157)
    lab/       Cli (206)  IsolationProbe (488)  LabController (187)  LoadGenerator (623)  TransferClient (552)
  src/test/java/com/senior/pocketbank/  (22 files, 3532 lines)
    AbstractPocketBankTest (269, in support/)  Concurrent (86)  DbTestSupport (106)  HttpSupport (94)  JsonText (109)  Waits (44)   [support/]
    TransferContractTest (678, abstract)  JdbcTransferContractTest (24)  JpaTransferContractTest (37)  MongoTransferContractTest (88)
    SchemaConstraintsTest (268)  UnsafeAndIsolationTest (201)  DeadlockAndRetryTest (180)  RetryExhaustionTest (127)  ReconciliationTest (161)
    AdminApiTest (194)  AdminDisabledApiTest (83)  SecureDefaultsTest (218)  LabEndpointsTest (185)  ApiErrorShapeTest (129)
    engine/jdbc/SqlStatesTest (142)   service/RetryPolicyTest (109)
  docs/  (the 22 documents, 06a/06b/06c listings, adr/)
```

Not present on purpose: a `src/main/resources/db/migration` folder (no Flyway, ADR-016), `mvnw` (generate it once on the Mac, see [02-SETUP.md](02-SETUP.md)), a `TransferToolsTest`
(17 section 8 item 56), a `.env` file (only the template `env.example` exists; the generation tool refuses dotted names).

---

## 3. Dependencies, package structure and layering

### 3.1 Dependencies (pom.xml)

Spring Boot parent 4.0.0 (UNVERIFIED, check C-01), Java 21, `spring-boot-starter-webmvc`, `-jdbc` (Hikari, `JdbcClient`), `-data-jpa` (Hibernate 7, used only by the
comparison adapter but on the class path in every mode), `-actuator` (health and metrics), runtime `org.postgresql:postgresql`, plain `org.mongodb:mongodb-driver-sync`
(no Spring Data MongoDB; version expected from the Boot BOM, check C-14) and test `spring-boot-starter-test`. Surefire runs one forked JVM sequentially
(`forkCount 1`, `reuseForks true`) because all tests share the schema `pocketbank_test`. The `spring-boot-maven-plugin` names `PocketBankApplication` as main class because
`Cli`, `LoadGenerator` and `TransferClient` also have `main` methods (the tools run from `target/classes`, see `lib.sh` `run_tool`).

### 3.2 Package graph

```mermaid
flowchart LR
    subgraph API["api and admin and lab (HTTP, Spring MVC)"]
        TC["TransferController"]
        AC["AccountController"]
        AUC["AuditController"]
        ADC["AdminController plus AdminAuth"]
        LC["LabController (lab mode only)"]
        LDC["LabDisabledController (lab mode off)"]
        EH["ApiExceptionHandler"]
        FLT["RequestContextFilter"]
    end
    subgraph SVC["service (retry, counters, fixture)"]
        TS["TransferService"]
        RP["RetryPolicy"]
        TM["TransferMetrics"]
        AS["AuditService"]
        FS["FixtureService"]
    end
    subgraph PORT["port (interfaces)"]
        TE["TransferEngine"]
        AE["AuditEngine"]
        FE["FixtureEngine"]
    end
    subgraph DOM["domain (records, enums, exceptions)"]
        D["TransferCommand TransferOptions TransferResult Strategy Isolation LockOrder FailAt Reconciliation Retryable and business exceptions"]
    end
    subgraph JDBC["engine.jdbc (PostgreSQL, primary)"]
        JTE["JdbcTransferEngine"]
        JS["JdbcSql"]
        SS["SqlStates"]
        JAE["JdbcAuditEngine"]
        JFE["JdbcFixtureEngine"]
    end
    subgraph JPA["engine.jpa (PostgreSQL, comparison)"]
        JPE["JpaTransferEngine plus 3 entities"]
    end
    subgraph MONGO["engine.mongo (UNVERIFIED comparison)"]
        MTE["MongoTransferEngine"]
        MAE["MongoAuditEngine"]
        MFE["MongoFixtureEngine"]
        MCF["MongoConfig"]
    end
    CFG["config: PocketBankProperties EngineConfig ClockConfig"]
    TC --> TS
    LC --> TS
    AC --> AS
    AUC --> AS
    ADC --> FS
    ADC --> TS
    TS --> TE
    TS --> RP
    TS --> TM
    AS --> AE
    FS --> FE
    TE -.implemented by.-> JTE
    TE -.implemented by.-> JPE
    TE -.implemented by.-> MTE
    AE -.implemented by.-> JAE
    AE -.implemented by.-> MAE
    FE -.implemented by.-> JFE
    FE -.implemented by.-> MFE
    JTE --> JS
    JTE --> SS
    JPE --> SS
    EH --> SS
    TS --> D
    TE --> D
    CFG -.validates.-> TS
    FLT -.request id.-> EH
```

Layering rules that hold in the code (verified by reading the imports):

1. `domain` imports nothing from the other packages. `port` imports only `domain`.
2. Controllers never touch an engine directly except `LabController` (reads `engine().supportedStrategies()` and `name()`); they call `TransferService`, `AuditService`, `FixtureService`.
3. `TransferService` is the only place that retries and the only place that increments the transfer counters (`TransferMetrics` package-private mutators).
4. Engines never retry and never map to HTTP. They classify a database failure into `RetryableTransferException(kind)` (or let it pass), and `ApiExceptionHandler` maps whatever escapes.
5. `ApiExceptionHandler` imports `engine.jdbc.SqlStates` and `engine.mongo.MongoUnavailableException`: the api layer knows two engine-side helper types (an accepted shortcut: a design choice, not a defect).
6. `engine.jdbc.JdbcAuditEngine` and `JdbcFixtureEngine` are shared by the `jdbc` and `jpa` adapters (condition: persistence is not `mongo`); the Mongo adapter has its own audit and fixture engines.
7. Bean selection is conditional: `JdbcTransferEngine` for `jdbc` (also when the property is missing), `JpaTransferEngine` for `jpa`, `MongoTransferEngine`/`MongoAuditEngine`/`MongoFixtureEngine`/`MongoConfig` for `mongo`.

### 3.3 Startup order

```mermaid
flowchart TD
    A["JVM starts, application.properties plus environment (relaxed binding)"] --> B["PocketBankProperties bound (record)"]
    B --> C["EngineConfig.validate (@PostConstruct): refuse unsafe or bad settings, log effective settings"]
    C --> D["DataSource (Hikari, init SQL: statement_timeout 5000, lock_timeout 3000)"]
    D --> E["spring.sql.init: db/schema.sql executed (idempotent)"]
    E --> F["TransferEngine, AuditEngine, FixtureEngine beans for the chosen adapter"]
    F --> G["TransferService constructor: default strategy must be supported by the adapter"]
    G --> H["Tomcat on 127.0.0.1:20301"]
    H --> I["ApplicationReadyEvent: FixtureService.seedIfEmpty (only when accounts is empty)"]
```

`@DependsOn("engineConfig")` on `TransferService`, `AuditService`, `FixtureService` and `AdminController` makes step C run before any engine injection is attempted, so
an invalid `pocketbank.persistence` produces EngineConfig's message, not an unrelated "no such bean" error (17 section 8 item 32).

---

## 4. Runtime call flows

### 4.1 POST /transfers, healthy path (CONDITIONAL_UPDATE, ID order, READ COMMITTED)

```mermaid
sequenceDiagram
    participant C as "Client (curl)"
    participant F as "RequestContextFilter"
    participant TC as "TransferController"
    participant TS as "TransferService"
    participant E as "JdbcTransferEngine"
    participant DB as "PostgreSQL 16 (Compose, simulated bank)"
    C->>F: POST /transfers (Idempotency-Key, JSON body)
    F->>TC: request id bound to the thread
    TC->>TC: Ids.transferCommand validates key, ids, integer amount 1..100000000
    TC->>TS: transfer(command, defaultOptions)
    TS->>E: engine.transfer (attempt 1)
    E->>DB: BEGIN (READ COMMITTED, 5 s timeout)
    E->>DB: SELECT transfers WHERE idempotency_key (empty)
    E->>DB: SELECT id FROM accounts WHERE id IN (a, b)
    E->>DB: UPDATE leg 1 (smaller id first) RETURNING balance
    E->>DB: UPDATE leg 2 RETURNING balance
    E->>DB: INSERT transfers, INSERT ledger DEBIT, INSERT ledger CREDIT
    E->>DB: COMMIT
    E-->>TS: TransferResult(replayed=false, attempts=1)
    TS->>TS: metrics.committed, withAttempts(1)
    TS-->>TC: result
    TC-->>C: 201 Created {transferId, from, to, amountMinor, fromBalanceMinor, toBalanceMinor, replayed:false, attempts:1}
```

### 4.2 Idempotency race: the loser becomes a replay

```mermaid
sequenceDiagram
    participant T1 as "Request 1 (same key)"
    participant T2 as "Request 2 (same key)"
    participant DB as "PostgreSQL (unique constraint transfers_idempotency_key_key)"
    T1->>DB: pre-check: key unknown
    T2->>DB: pre-check: key unknown
    T1->>DB: money legs then INSERT transfers
    T2->>DB: money legs then INSERT transfers (waits for T1)
    T1->>DB: COMMIT
    DB-->>T2: 23505 unique violation (transaction aborted)
    T2->>T2: catch OUTSIDE the template: SqlStates.isUniqueViolation(name)
    T2->>DB: NEW READ COMMITTED transaction: re-read the key
    DB-->>T2: stored transfer plus ledger balances
    T2-->>T2: TransferResult(replayed=true) so 200, money moved once
```

A second path to the same result: when the account holds EXACTLY the amount, the loser's guarded debit can match 0 rows because T1 already spent it; the engine then throws
`InsufficientFundsException`, the catch re-reads the key and answers 200 (17 section 8 item 25). Both paths are in `JdbcTransferEngine.transfer` lines 79-98.

### 4.3 Deadlock victim retried (lab: `lockOrder=REQUEST`, `gapMs=200`)

```mermaid
sequenceDiagram
    participant R1 as "Request A to B"
    participant R2 as "Request B to A"
    participant DB as "PostgreSQL (deadlock_timeout 500 ms)"
    participant TS as "TransferService"
    R1->>DB: UPDATE ACC-A (row lock A)
    R2->>DB: UPDATE ACC-B (row lock B)
    Note over R1,R2: both sleep gapMs while holding their lock
    R1->>DB: UPDATE ACC-B (waits for R2)
    R2->>DB: UPDATE ACC-A (waits for R1)
    DB-->>R2: after about 500 ms a cycle is found, victim gets 40P01
    R2->>TS: SqlStates.classify gives RetryableTransferException(DEADLOCK)
    TS->>TS: metrics deadlocks+1, retries+1, sleep random(0..10 ms)
    DB-->>R1: R2 rolled back, R1 proceeds and commits
    TS->>DB: attempt 2 of R2 (R1 already committed, no cycle)
    DB-->>TS: committed
    TS-->>R2: 201 with attempts=2
```

PREDICTED, timing dependent (17 section 8 item 24): a lucky schedule may not form the cycle at all.

### 4.4 GET /audit/reconciliation (one snapshot)

```mermaid
sequenceDiagram
    participant C as "Client"
    participant AC as "AuditController"
    participant AE as "JdbcAuditEngine"
    participant DB as "PostgreSQL"
    C->>AC: GET /audit/reconciliation
    AC->>AE: AuditService.reconcile
    AE->>DB: BEGIN READ ONLY, REPEATABLE READ
    AE->>DB: RECON_ACCOUNTS (per account balance, opening, credits, debits)
    AE->>DB: RECON_LEDGER_COUNT
    AE->>DB: RECON_UNPAIRED
    AE->>DB: COMMIT
    AE-->>C: 200 {ok, totalBalanceMinor, totalOpeningMinor, totalOk, ledgerEntries, unpairedTransfers, accounts[]}
```

### 4.5 Failure mapping (what the client sees)

```mermaid
flowchart TD
    X["Exception leaves the controller"] --> A{"type"}
    A -->|"ApiException"| A1["its own status and code (400 401 404 503 admin_disabled ...)"]
    A -->|"IdempotencyConflictException"| B1["422 idempotency_key_reused"]
    A -->|"InsufficientFundsException"| B2["422 insufficient_funds"]
    A -->|"UnknownAccountException"| B3["404 unknown_account"]
    A -->|"InjectedFailureException"| B4["500 injected_failure"]
    A -->|"UnsupportedOptionException"| B5["400 unsupported_option"]
    A -->|"RetryableTransferException (attempts used up)"| B6["503 try_again plus Retry-After 1"]
    A -->|"no connection, CannotCreateTransaction, MongoUnavailable"| B7["503 db_busy plus Retry-After 1"]
    A -->|"QueryTimeout, TransactionTimedOut, 57014 in the cause chain"| B8["504 deadline_exceeded"]
    A -->|"PessimisticLockingFailure or 40001 40P01 55P03 in the chain"| B7
    A -->|"framework 4xx"| B9["400 invalid_request, 404 not_found, 405, 406, 415, request_error"]
    A -->|"anything else"| B10["500 internal_error (details only in the server log)"]
```

---

## 5. Main code by package

### 5.1 Bootstrap and configuration

**`PocketBankApplication`** (19 lines): `@SpringBootApplication` plus `@ConfigurationPropertiesScan`; `main` calls `SpringApplication.run`. The Javadoc states the fiction (invented
accounts and simulated money).

**`config.ClockConfig`** (20): one `Clock.systemUTC()` bean. Every timestamp (transfer, ledger, fixture) comes from it instead of SQL `now()`, so tests can substitute a controllable clock; the stated
trade-off is skew between several instances (only one instance runs here).

**`config.PocketBankProperties`** (57): a `@ConfigurationProperties(prefix = "pocketbank")` record: `persistence`, `transactionTimeoutSeconds`, `Transfer(strategy, isolation, lockOrder)`,
`Retry(maxAttempts, baseBackoffMs, maxBackoffMs)`, `Fixture(balanceMinor, accounts)`, `Lab(enabled)`, `Admin(token)` and `Mongo(uri, database)`. `Admin.toString()` returns `Admin[token=***]`, so
logging the whole properties object cannot leak the token (17 section 8 item 34). `pocketbank.mongo.auth-source` is NOT a record component: `MongoConfig` reads it through `@Value`.

**`config.EngineConfig`** (93): `@Configuration` with a `@PostConstruct validate()` that throws `IllegalStateException` (the application does not start) when:

| Condition | Message (abridged) |
|---|---|
| `persistence` not one of `jdbc`, `jpa`, `mongo` (lower case) | `pocketbank.persistence must be one of jdbc, jpa, mongo (lower case), was: ...` |
| strategy, isolation or lock-order unset | `... must all be set` |
| strategy `UNSAFE_READ_MODIFY_WRITE` without `pocketbank.lab.enabled=true` | `... flawed lab baseline and requires pocketbank.lab.enabled=true` |
| lock-order `REQUEST` without lab | `... can deadlock and requires pocketbank.lab.enabled=true` |
| `transaction-timeout-seconds` not 1..60 | `must be 1..60` |
| `retry.max-attempts` not 1..20, `base-backoff-ms` not 1..10000, `max-backoff-ms` below base or above 10000 | `must be 1..20` and so on |
| `fixture.balance-minor` not 0..100000000 or `fixture.accounts` not 2..20 | `balance-minor must be 0..100000000 and ... accounts 2..20` |
| `persistence=mongo` with blank `mongo.uri` or `mongo.database` | `needs pocketbank.mongo.uri and pocketbank.mongo.database` |

It logs one line at INFO: `effective settings: persistence=... strategy=... isolation=... lockOrder=... lab=... maxAttempts=... txTimeoutSeconds=...`. The per-request lab options (`gapMs`, `failAt`)
have no default and therefore no validation here: they exist only on `/lab/transfers`, which exists only in lab mode.

### 5.2 Domain (`com.senior.pocketbank.domain`, 17 files)

| Type | Kind | Content |
|---|---|---|
| `Account` | record | `id, holder, currency, balanceMinor, openingMinor, version` |
| `AccountRecon` | record | `id, balanceMinor, openingMinor, creditsMinor, debitsMinor, expectedMinor, ok` (`expected = opening + credits - debits`) |
| `Reconciliation` | record | `ok, totalBalanceMinor, totalOpeningMinor, totalOk, ledgerEntries, unpairedTransfers, accounts`: the component order IS the JSON field order |
| `LedgerEntry` | record | `id, transferId, accountId, direction (DEBIT or CREDIT), amountMinor, balanceAfterMinor, createdAt (Instant)` |
| `TransferCommand` | record | `idempotencyKey, from, to, amountMinor` (already validated) |
| `TransferOptions` | record | `strategy, isolation, lockOrder, gapMs, failAt, transactional`; `defaults(strategy, isolation, lockOrder)` gives `gapMs 0, FailAt.NONE, transactional true` |
| `TransferResult` | record | `transferId, from, to, amountMinor, fromBalanceMinor, toBalanceMinor, replayed, attempts, isolation`; `withAttempts(n)` returns a copy (an engine always returns 1) |
| `Strategy` | enum | `CONDITIONAL_UPDATE` (default), `PESSIMISTIC`, `OPTIMISTIC`, `UNSAFE_READ_MODIFY_WRITE` (lab only) |
| `Isolation` | enum | `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` (no READ UNCOMMITTED: PostgreSQL has none) |
| `LockOrder` | enum | `ID` (smaller id first, default), `REQUEST` (source first, lab only) |
| `FailAt` | enum | `NONE`, `AFTER_DEBIT`, `AFTER_CREDIT`, `AFTER_LEDGER` (inside the transaction) |
| `RetryableTransferException` | exception | `Kind { SERIALIZATION, DEADLOCK, VERSION_CONFLICT, LOCK_TIMEOUT, MONGO_TRANSIENT }`, `kind()`; the ONLY type the service retries |
| `InsufficientFundsException`, `UnknownAccountException`, `IdempotencyConflictException`, `InjectedFailureException`, `UnsupportedOptionException` | exceptions | business and lab outcomes; never retried |

### 5.3 Ports (`com.senior.pocketbank.port`)

- `TransferEngine`: `transfer(command, options)` (ONE attempt, ONE transaction, no retry), `name()` (`jdbc`, `jpa`, `mongo`), `supportedStrategies()`, `supportsNonTransactional()`. The contract Javadoc
  fixes the idempotency behaviour (same key and parameters replay, other parameters conflict, a concurrent insert must end as a replay), the exceptions for unknown account and insufficient funds, retryable failures, the injected failure and
  `UnsupportedOptionException` before any write.
- `AuditEngine`: `accounts()`, `account(id)`, `ledger(accountId, limit)` newest first, `reconcile()`; reads take no row locks.
- `FixtureEngine`: `isEmpty()`, `reset(balanceMinor, accounts)` (truncates ledger and transfers of THIS schema or database, upserts `ACC-A`, `ACC-B`, ... and removes accounts beyond the count; holders
  "Asha Rao", "Bala Iyer", then "Holder C", "Holder D", ...).

### 5.4 Service layer

**`TransferService`** (117 lines; `@Service @DependsOn("engineConfig")`).

| Member | Behaviour |
|---|---|
| constructor (45-55) | throws `IllegalStateException` when the configured default strategy is not in `engine.supportedStrategies()` (jpa with UNSAFE, mongo with PESSIMISTIC): fail at startup with the real reason instead of answering 400 to every transfer (17 section 8 item 33) |
| `transfer(command, options)` (58-87) | loop `attempt = 1..maxAttempts`: `metrics.attempt()`, `engine.transfer`; on success `committed` or `replayed` counted and `result.withAttempts(attempt)` returned; on `RetryableTransferException`: `metrics.retryable(kind)`, if `attempt >= maxAttempts` then `exhausted` counter, a WARNING log and the exception is rethrown (503 `try_again`), else `retry` counter and `backoff(attempt)`; `InsufficientFundsException` and `InjectedFailureException` are counted and rethrown immediately; everything else propagates untouched |
| `defaultOptions()` (90-93) | `TransferOptions.defaults(strategy, isolation, lockOrder)` from the properties: the production endpoint can never carry a gap, a failure hook or the unsafe strategy unless EngineConfig let the default through in lab mode |
| `backoff(attempt)` (103-115) | `ceiling = RetryPolicy.backoffCeilingMs(attempt, base, max)`, `wait = RetryPolicy.jitterMs(ceiling)`, `Thread.sleep(wait)`; an interrupt re-sets the flag and throws `IllegalStateException` |

The loop is the same for the three adapters: that is the point of the port (ADR-007, ADR-008).

**`RetryPolicy`** (49): pure static `backoffCeilingMs(attempt, baseMs, maxMs)` = `min(maxMs, baseMs * 2^(attempt-1))` computed without overflow (starts at `min(base, max)`, doubles until it would pass `maxMs`;
returns 0 when base or max is not positive; `IllegalArgumentException` for `attempt < 1`), and `jitterMs(ceilingMs)` = uniform integer in `[0, ceiling]` inclusive (`ThreadLocalRandom`; 0 for a non-positive ceiling).
With the defaults the ceilings are 10, 20, 40, 80 (then 160 and 200 for attempts 5 and 6, which cannot be reached).

**`TransferMetrics`** (105): twelve `AtomicLong` counters, `Snapshot` record in the exact JSON order of `GET /admin/stats` (`attempts, committed, replayed, retries, insufficientFunds, serializationFailures, deadlocks, versionConflicts,
lockTimeouts, mongoTransient, exhausted, injectedFailures`), package-private mutators, `snapshot()`, `reset()`. Lock-free; reset on `POST /admin/stats/reset` and on restart.

**`AuditService`** (45): turns "not found" into `UnknownAccountException`; `ledger()` first checks the account exists (two queries, not one snapshot).

**`FixtureService`** (57): constants `MAX_BALANCE_MINOR 100000000`, `MIN_ACCOUNTS 2`, `MAX_ACCOUNTS 20`; `@EventListener(ApplicationReadyEvent) seedIfEmpty()` seeds only when `fixture.isEmpty()` (a restart never resets balances) and logs
`fixture seeded: ...` or `fixture already present, left unchanged`; `reset(...)` validates ranges again (`IllegalArgumentException`) and delegates.

### 5.5 `JdbcTransferEngine` (513 lines): the money path

Constructor: one `TransactionTemplate` per isolation level (`EnumMap`), all over the single `PlatformTransactionManager`, each with `setTimeout(props.transactionTimeoutSeconds())`
(the isolation constant reaches PostgreSQL through the transaction manager: check C-05).

**`transfer(command, options)`** (75-99) runs `template.execute(status -> attempt(...))` and classifies what comes out:

| Thrown inside the attempt | Handling |
|---|---|
| `RetryableTransferException` (own: version conflict) | rethrown as is |
| unique violation 23505 whose message contains `transfers_idempotency_key_key` | `replayAfterRace`: new READ COMMITTED transaction re-reads the key; result is a replay or `IllegalStateException` when nothing is found |
| `InsufficientFundsException` | `replayOrRethrow`: re-read the key in a fresh transaction; a stored result is returned as a replay, an `IdempotencyConflictException` propagates, otherwise the original is rethrown (a failing lookup is attached as suppressed) |
| SQLSTATE 40001, 40P01 or 55P03 in the cause chain (or Spring's `CannotSerializeTransactionException`, `DeadlockLoserDataAccessException`, `CannotAcquireLockException`) | `RetryableTransferException(kind, "transfer attempt failed: KIND", e)`; also true for a commit-time 40001 (nothing was committed) |
| everything else (57014, connection failures, `TransactionTimedOutException`, `UnknownAccountException`, `IdempotencyConflictException`, `InjectedFailureException`) | rethrown; `ApiExceptionHandler` maps it |

**`attempt(cmd, opt)`** (120-147): `findReplay` (returns a replay before anything is written); then the money movement by `switch (opt.strategy())`; then `INSERT_TRANSFER` with a fresh `UUID`, `INSERT_LEDGER` DEBIT of `from`
then CREDIT of `to` (each with `balance_after_minor`), `failIf(AFTER_LEDGER)`, and the `TransferResult` with `replayed=false, attempts=1`.

**Leg order** (`debitFirst`, 450-452): `opt.lockOrder() == REQUEST || cmd.from().compareTo(cmd.to()) < 0`. With `ID`, the leg of the smaller account id runs first: for `ACC-A` to `ACC-B` the debit first, for `ACC-B` to
`ACC-A` the credit first. Java's `String.compareTo` and PostgreSQL's `COLLATE "C"` agree for the ASCII ids that are allowed.

| Strategy | Statements (in order) and lock behaviour | Retry-relevant failures |
|---|---|---|
| `CONDITIONAL_UPDATE` (default; 150-169) | `requireBothExist` (`SELECT id ... IN (a,b)`, 404 for a missing one); then two legs in leg order: debit `DEBIT_GUARDED` (`UPDATE ... WHERE id AND balance_minor >= :amount RETURNING`) and credit `ADJUST`; `pause(gapMs)` after the first leg; `failIf(AFTER_DEBIT/AFTER_CREDIT)` after each leg. A guarded debit that matches 0 rows runs `accountExists` to tell 404 from 422. Row locks are taken by the UPDATEs themselves, in leg (= id) order | 40001 only at REPEATABLE READ and SERIALIZABLE; no version retries, no deadlocks with `ID` |
| `PESSIMISTIC` (172-210) | `ID`: ONE statement `LOCK_BOTH_ORDERED` (`SELECT id, balance_minor FROM accounts WHERE id IN (:a,:b) ORDER BY id COLLATE "C" FOR UPDATE`): both locks in id order; `REQUEST`: `LOCK_ONE(from)`, `pause(gapMs)`, `LOCK_ONE(to)` (lab). Funds checked in Java under the locks (`InsufficientFundsException`), then two `ADJUST` legs; with `ID` the gap is taken after the first leg | 40P01 with `REQUEST` and opposite directions |
| `OPTIMISTIC` (213-241) | `READ_WITH_VERSION` (no locks, remembers `version`), funds check in Java, then two `WRITE_IF_VERSION` legs (`WHERE id AND version = :v`); a leg that matches 0 rows throws `RetryableTransferException(VERSION_CONFLICT)` at once, so the second leg never runs | `VERSION_CONFLICT` under contention (the retry storm of [05-NOTES.md](05-NOTES.md) section "Optimistic retry storm on one hot row") |
| `UNSAFE_READ_MODIFY_WRITE` (lab only; 248-274) | `READ_BALANCES` (no locks), funds check, `pause(gapMs)` BEFORE the writes, then two `WRITE_ABSOLUTE` legs (`SET balance_minor = :newBalance`): the stale-read lost update | none at READ COMMITTED (silent loss); 40001 at REPEATABLE READ and SERIALIZABLE |

Helpers: `debitGuarded`, `adjust` (signed delta, `UnknownAccountException` on 0 rows), `lockOne`, `writeIfVersion`, `writeAbsolute`, `insertLedger`, `requireBothExist`, `accountExists`, `findReplay`
(`FIND_TRANSFER_BY_KEY`, compares from, to and amount, then `LEDGER_BALANCES_OF_TRANSFER` for the balances; an incomplete pair is `IllegalStateException`), `lookupReplayFresh`, `failIf`
(throws `InjectedFailureException("injected failure; all legs rolled back")`), `pause` (`Thread.sleep`, an interrupt becomes `IllegalStateException`), `level(isolation)`. Private records `Balances`, `Row`,
`VersionedRow`, `StoredTransfer`, `BalanceLine`. `supportedStrategies()` is all four, `supportsNonTransactional()` is false.

### 5.6 `JdbcSql` (163 lines): every statement in one place

Named parameters, no concatenation of client values. Every `int` argument is boxed with `Integer.valueOf` (the two `LIMIT` parameters; 17 section 8 item 1).

| Constant | Statement (shape) | Used by | Locks |
|---|---|---|---|
| `FIND_TRANSFER_BY_KEY` | `SELECT id, from_account, to_account, amount_minor FROM transfers WHERE idempotency_key = :key` | `findReplay` | none |
| `LEDGER_BALANCES_OF_TRANSFER` | `SELECT direction, balance_after_minor FROM ledger_entries WHERE transfer_id = :transferId` | `findReplay` | none |
| `ACCOUNT_IDS_EXISTING` | `SELECT id FROM accounts WHERE id IN (:a, :b)` | `requireBothExist` | none |
| `ACCOUNT_EXISTS` | `SELECT count(*) FROM accounts WHERE id = :id` | `debitGuarded` | none |
| `LOCK_BOTH_ORDERED` | `... WHERE id IN (:a,:b) ORDER BY id COLLATE "C" FOR UPDATE` | PESSIMISTIC, ID | FOR UPDATE on both rows in id order |
| `LOCK_ONE` | `SELECT balance_minor FROM accounts WHERE id = :id FOR UPDATE` | PESSIMISTIC, REQUEST | FOR UPDATE on one row |
| `READ_WITH_VERSION` | `SELECT id, balance_minor, version FROM accounts WHERE id IN (:a,:b)` | OPTIMISTIC | none |
| `READ_BALANCES` | `SELECT id, balance_minor FROM accounts WHERE id IN (:a,:b)` | UNSAFE | none |
| `DEBIT_GUARDED` | `UPDATE accounts SET balance_minor = balance_minor - :amount, version = version + 1, updated_at = :now WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor` | CONDITIONAL_UPDATE | row lock to commit |
| `ADJUST` | `UPDATE ... SET balance_minor = balance_minor + :delta, version = version + 1, updated_at = :now WHERE id = :id RETURNING balance_minor` | credit leg; PESSIMISTIC debit (negative delta) | row lock to commit |
| `WRITE_IF_VERSION` | `UPDATE ... SET balance_minor = :newBalance, version = version + 1 ... WHERE id = :id AND version = :version` | OPTIMISTIC | row lock to commit (0 rows = conflict) |
| `WRITE_ABSOLUTE` | `UPDATE ... SET balance_minor = :newBalance, version = version + 1 ... WHERE id = :id` | UNSAFE | row lock to commit |
| `INSERT_TRANSFER` | `INSERT INTO transfers (id, idempotency_key, from_account, to_account, amount_minor, created_at) VALUES (...)` | `attempt` | FK checks take KEY SHARE on both accounts; unique index on the key |
| `INSERT_LEDGER` | `INSERT INTO ledger_entries (transfer_id, account_id, direction, amount_minor, balance_after_minor, created_at) VALUES (...)` | `insertLedger` | as above |
| `ACCOUNTS_ALL`, `ACCOUNT_BY_ID`, `LEDGER_OF_ACCOUNT` (`ORDER BY id DESC LIMIT :limit`) | reads | `JdbcAuditEngine` | none |
| `RECON_ACCOUNTS` | per account balance, opening and `CAST(COALESCE(SUM(CASE ...)) AS bigint)` credits and debits, `LEFT JOIN ledger_entries`, `GROUP BY` | `reconcile` | none (snapshot) |
| `RECON_LEDGER_COUNT` | `SELECT count(*) FROM ledger_entries` | `reconcile` | none |
| `RECON_UNPAIRED` | transfers whose DEBIT count (right amount) is not 1, CREDIT count (right amount) is not 1 or total entry count is not 2 | `reconcile` | none |
| `CURRENT_SCHEMA`, `ACCOUNTS_EMPTY` | schema guard and emptiness test | `JdbcFixtureEngine` | none |
| `TRUNCATE_LEDGER_AND_TRANSFERS` | `TRUNCATE TABLE ledger_entries, transfers` (both tables: they reference each other) | `JdbcFixtureEngine.reset` | ACCESS EXCLUSIVE, owner role only; not blocked by the row triggers |
| `UPSERT_ACCOUNT` | `INSERT ... ON CONFLICT (id) DO UPDATE SET holder, balance_minor, opening_minor, version = 0, updated_at` | reset | row locks |
| `DELETE_ACCOUNTS_NOT_IN` | `DELETE FROM accounts WHERE id NOT IN (:keep)` | reset | row locks |

### 5.7 `SqlStates` (112)

Pure static helpers over the cause chain (depth cap 32). `classify(t)` returns the `RetryableTransferException.Kind` for the first SQLSTATE 40001 (SERIALIZATION), 40P01 (DEADLOCK) or 55P03 (LOCK_TIMEOUT) found in an
`SQLException`, and otherwise falls back to Spring's `CannotSerializeTransactionException`, `DeadlockLoserDataAccessException`, `CannotAcquireLockException` (check C-06). `isCancelled(t)` is true for 57014.
`isUniqueViolation(t, fragment)` requires SQLSTATE 23505 and, when `fragment` is not null, that the message contains it (so another unique violation is never swallowed as a replay), with a Spring
`DuplicateKeyException` fallback. All of it is testable without a database because it accepts hand-made `SQLException` objects (`SqlStatesTest`, 14 tests).

### 5.8 `JdbcAuditEngine` (106) and `JdbcFixtureEngine` (93)

`JdbcAuditEngine` (`@ConditionalOnExpression("!'${pocketbank.persistence:jdbc}'.equalsIgnoreCase('mongo')")`, shared by jdbc and jpa): `accounts()`, `account(id)`, `ledger(accountId, limit)` through `JdbcClient`; `reconcile()`
runs in ONE `TransactionTemplate` with `ISOLATION_REPEATABLE_READ`, `readOnly(true)` and the 5 s timeout, so the three queries share one snapshot. It computes `expected = opening + credits - debits`, `ok` per account, the
totals, `totalOk = totalBalance == totalOpening`, and `ok = totalOk && every account ok && unpaired == 0`.

`JdbcFixtureEngine`: `isEmpty()` and `reset(balanceMinor, accounts)` in one transaction: reads `current_schema()` and REFUSES (`IllegalStateException`) unless it is `pocketbank` or `pocketbank_test`, then truncates ledger and
transfers, upserts `ACC-A` ... (`accountId(i) = "ACC-" + (char)('A' + i)`), deletes accounts not in the kept list, and logs `fixture reset: ...`. Because the unqualified `TRUNCATE` acts on the JDBC URL's schema, the guard is what stops a mis-pointed URL from
wiping another schema.

### 5.9 `JpaTransferEngine` (474) and entities (comparison adapter, UNVERIFIED on Hibernate 7)

Plain `EntityManager` (`@PersistenceContext`), no Spring Data. One `TransactionTemplate` per isolation level plus a read-only READ COMMITTED template for the idempotency pre-check. `supportedStrategies()` = `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC`;
`UNSAFE_READ_MODIFY_WRITE` and `transactional=false` raise `UnsupportedOptionException` before anything is read or written.

| Step | What it does |
|---|---|
| `transfer` (117-146) | pre-check `replayOrConflict` (own short read-only transaction: a second connection checkout, sequential not nested); then `templates.get(isolation).execute(attempt)`; the catch: `hasSqlState(e, "23505")` (ANY unique violation, O-66) or `InsufficientFundsException` leads to `replayAfterFailure` (re-read in a new transaction); otherwise `translate(e)` |
| `attempt` (162-185) | strategy switch, then `em.persist(TransferEntity)`, `em.flush()` (the ledger id is IDENTITY, so the parent row must reach the database first), two `em.persist(LedgerEntryEntity)` (DEBIT then CREDIT), `em.flush()`, `failIf(AFTER_LEDGER)` |
| `conditionalUpdate` (189-209) | `requireBothExist`, legs in id order with the native `SQL_DEBIT` (`... AND balance_minor >= :a RETURNING balance_minor`) and `SQL_CREDIT`, read through `getResultList()`; no entity is loaded (check C-12: UPDATE ... RETURNING through `getResultList()` and an `Instant` parameter are UNVERIFIED on Hibernate 7, O-58) |
| `pessimistic` (212-226) | `lockedAccount(first)` = `em.find(AccountEntity, id, PESSIMISTIC_WRITE)`, gap (REQUEST order only), `lockedAccount(second)`: TWO statements instead of the JDBC engine's one ordered statement; then `applyEntities` |
| `optimistic` (230-238) | `plainAccount` for both (no lock), `applyEntities`; Hibernate's `@Version` predicate makes the flush fail when the row changed |
| `applyEntities` | funds check on the entity balance, then mutate and `em.flush()` each leg in id order (`failIf` after each flush); the gap goes between the two writes (or already between the locks for PESSIMISTIC with REQUEST) |
| `translate` (426-449) | business exceptions pass through; `SqlStates.classify` gives SERIALIZATION, DEADLOCK or LOCK_TIMEOUT; `isOptimisticFailure` (jakarta `OptimisticLockException`, Spring `OptimisticLockingFailureException`, or Hibernate's `StaleObjectStateException` or `StaleStateException` by simple name) gives VERSION_CONFLICT |

Entities (`AccountEntity` 59, `LedgerEntryEntity` 62, `TransferEntity` 54): package-private field access; `AccountEntity.version` carries `@Version`; `LedgerEntryEntity.id` is IDENTITY (`bigserial`); the schema is owned by `schema.sql`
(`spring.jpa.hibernate.ddl-auto=none`). The statement count per transfer is higher than JDBC's (two `find` statements for the pessimistic path, flush statements, the pre-check transaction): S03-11 reports counters, and
no statement counts exist because `pg_stat_statements` is not installed (17 section 8 items 54 and 68).

### 5.10 MongoDB variant (`engine.mongo`, UNVERIFIED: never run; checks C-13, C-14)

| Class (lines) | Role |
|---|---|
| `MongoConfig` (146) | `@Configuration @ConditionalOnProperty(persistence=mongo)`. `mongoClient(uri, authSource, password)`: the password comes ONLY from `${PB_MONGO_ROOT_PASSWORD:}` (empty gives `IllegalStateException`); the user is read from the URI's user-info (a `:` in the user-info is refused); the credential is built explicitly with `MongoCredential.createCredential(user, authSource, password)`; server selection timeout 3000 ms; messages never repeat the URI. `mongoDatabase(...)` calls `initialise`: creates `accounts`, `transfers`, `ledger_entries`, `counters` if missing, a UNIQUE index on `transfers.idempotencyKey` (the INV-ONCE backstop), indexes `ledger(accountId, _id desc)` and `ledger(transferId)`, and the counter document `seq` (`seedLedgerCounter`). The application uses the root user (17 section 8 item 17) |
| `MongoDocs` (57) | collection names, `LEDGER_COUNTER_ID = "ledger"`, `num(doc, field)` (any `Number` to `long`, which would silently truncate a double: 17 section 8 item 70), `toAccount`, `toLedgerEntry` |
| `MongoTransferEngine` (518) | strategies `CONDITIONAL_UPDATE` and `OPTIMISTIC` only (PESSIMISTIC and UNSAFE: `UnsupportedOptionException`; non-transactional supports only CONDITIONAL_UPDATE). Transactional mode (`transactional`, 183-198): `client.startSession()`, `startTransaction(readConcern SNAPSHOT, writeConcern MAJORITY, maxCommitTime = timeout)`, body, `commitTransaction`, `abortQuietly` in `finally`. The driver's `withTransaction` helper is deliberately NOT used: its internal retry would hide the retries the service counts. Body: `requireBothExist`, legs in id order (`findOneAndUpdate` guarded debit; `credit`; `optimistic` reads, checks funds in Java and writes with a version filter), `insert` transfer document, then `insertLedger`: `$inc seq by 2` on the ONE counter document (last write, to keep the conflict window short) and two ledger documents with ids `seq-1` (DEBIT) and `seq` (CREDIT): a global hot spot (17 section 8 item 51). `translate`: `TransientTransactionError`, `UnknownTransactionCommitResult` or code 112 (WriteConflict) become `RetryableTransferException(MONGO_TRANSIENT)` (counted as `mongoTransient`, `versionConflicts` stays 0: item 52); `MongoTimeoutException`, `MongoSocketException`, `MongoExecutionTimeoutException` become `MongoUnavailableException` (503 `db_busy`: item 45); duplicate key code 11000 or `InsufficientFundsException` lead to `replayAfterFailure` (item 25). Non-transactional mode (285-310): no session; the transfer document is inserted FIRST (the unique key is the only guard), then debit, credit, ledger; an injected failure leaves the earlier writes (the lab demonstration); business failures before the first account write remove the transfer document; isolation reported as `NONE` (item 53). The result reports isolation `SNAPSHOT` in transactional mode. `lockOrder` and `isolation` of the request are ignored and `/lab/transfers` reports `lockOrder: IGNORED` |
| `MongoAuditEngine` (175) | reads without locks; `reconcile()` computes INV-TOTAL, INV-LEDGER and INV-PAIRED in Java over the collections in one read-only snapshot transaction (no cross-collection constraint to lean on; a ledger entry whose transfer does not exist counts as unpaired) |
| `MongoFixtureEngine` (84) | `reset`: `deleteMany` on ledger, transfers, counters (indexes stay), re-seed the counter, upsert `ACC-A`..., remove accounts beyond the count; not atomic (three independent deletes), meant for an idle system |
| `MongoUnavailableException` (19) | fixed-text exception (never a host or credential) mapped to 503 `db_busy`; not retried by the service |

None of this claims that MongoDB lacks transactions or ACID: the comparison is about transaction scope (one session versus independent writes), retry behaviour (transient labels, no row locks, a counter hot spot) and the modelling cost of invariants
that PostgreSQL gets from CHECK, foreign-key and unique constraints.

### 5.11 API layer (`com.senior.pocketbank.api`)

| Class (lines) | Behaviour |
|---|---|
| `RequestContextFilter` (38) | `OncePerRequestFilter`: accepts `X-Request-Id` only when it matches `[A-Za-z0-9_-]{1,64}` (no log forging), else a UUID; echoes it in the response header; binds it to `RequestContext` (a `ThreadLocal`, cleared in `finally`; NOT inherited by threads the application starts itself, so the lab probe threads do not carry it) |
| `Ids` (86) | strict validation: `account(value, field)` matches `[A-Za-z0-9-]{1,32}`; `idempotencyKey` is mandatory and matches `[A-Za-z0-9_-]{8,64}`; `transferCommand(key, from, to, amountMinor)` requires from, to and amount, rejects `from == to`, accepts `amountMinor` only as `Integer` or `Long` (a `Double`, `BigDecimal`, string or boolean is 400; 17 section 8 items 30 and 57) in `1..100000000`; `optionalInt(raw, default, min, max, field)` (absent gives the default, empty or non-numeric is 400; item 29) |
| `TransferController` (57) | `POST /transfers`: `Idempotency-Key` header and body are `required=false` so that validation produces the standard `invalid_request` body; `amountMinor` bound as `Object`; calls `transfers.transfer(command, transfers.defaultOptions())`; 201 for a first execution, 200 for a replay; response record `TransferResponse(transferId, from, to, amountMinor, fromBalanceMinor, toBalanceMinor, replayed, attempts)` (field order is contract) |
| `AccountController` (67) | `GET /accounts`, `GET /accounts/{id}` (`AccountView`: `id, holder, currency, balanceMinor, version`; the opening balance stays internal), `GET /accounts/{id}/ledger?limit=` (default 20, 1..200, parsed explicitly, newest first; `LedgerView` with ISO-8601 `createdAt`) |
| `AuditController` (24) | `GET /audit/reconciliation` serialises the `Reconciliation` record |
| `ApiError` (11), `ApiException` (37) | the single error body `{status, error, message}` and the carrier exception (status, code, message, optional `retryAfterSeconds` which becomes `Retry-After`) |
| `ApiExceptionHandler` (193) | `@RestControllerAdvice extends ResponseEntityExceptionHandler`: section 8 below |
| `LabDisabledController` (21) | `@RequestMapping("/lab/**")` (all methods) throws `ApiException(404, "not_found")`; exists only when `pocketbank.lab.enabled` is false or absent (without it the static-resource handler answers a POST with 405: item 28) |

### 5.12 Admin (`com.senior.pocketbank.admin`)

`AdminAuth` (36): the token is read from `${pocketbank.admin.token:}` into a byte array. `require(presented)`: empty configured token gives 503 `admin_disabled` for EVERYONE (even a caller presenting a token);
a missing or wrong token gives 401 `unauthorized`; the comparison is `MessageDigest.isEqual` (constant time for equal lengths); the token is never logged; there is no rate limit (17 section 8 item 21).

`AdminController` (157; `@DependsOn("engineConfig")`; every method calls `auth.require(token)` FIRST, parameters arrive as text so a bad number cannot produce a 400 before the 401 or 503: item 31):

| Endpoint | Behaviour |
|---|---|
| `POST /admin/fixture/reset?balanceMinor=&accounts=&confirm=RESET-POCKETBANK` | exact confirm value or 400; `balanceMinor` default 1000000 (0..100000000), `accounts` default 2 (2..20); calls `FixtureService.reset`; logs `admin fixture reset: ...`; answers `ResetResponse(accounts, balanceMinor, totalMinor = balanceMinor * accounts)` |
| `GET /admin/stats` | `StatsResponse(persistence, PoolStats(active, idle, pending, total, max), TransferMetrics.Snapshot)`; the pool is read from the `HikariDataSource` (unwrapped when proxied); `-1` values when the pool is not started |
| `POST /admin/stats/reset` | zeroes the counters, answers `{"reset":true}` |

### 5.13 Lab (`com.senior.pocketbank.lab`)

**`LabController`** (187; exists only with `pocketbank.lab.enabled=true`, loopback only, NO token: 17 section 8 item 21):

| Endpoint | Behaviour |
|---|---|
| `POST /lab/transfers` | same validation, retry and 201 or 200 as `/transfers`, plus optional `strategy`, `isolation`, `lockOrder`, `gapMs` (0..2000 else 400), `failAt`, `transactional`; enum values are parsed strictly (case sensitive, 400 without echoing the client text); a strategy the adapter does not support or `transactional=false` on an adapter without that mode is 400 `unsupported_option`; the response adds `strategy`, `isolation` (the label the engine used) and `lockOrder` (`IGNORED` for mongo) |
| `GET /lab/isolation-probe?scenario=&isolation=` | refuses only the `mongo` adapter (400 `unsupported_option`: runs under jdbc and jpa, O-65); scenario must be `non-repeatable-read` or `write-skew` (else 400); runs `IsolationProbe.run` |
| `GET /lab/statement?account=&variant=&limit=` | `variant` `indexed` or `unindexed` (whitelist, default indexed) selects `plan_entries_idx` or `plan_entries_noidx`; `limit` 1..1000 default 20; `to_regclass` check gives 404 `plan_lab_not_seeded`; runs `SELECT id FROM <table> WHERE account_id = :a ORDER BY id DESC LIMIT :limit` and returns `StatementResponse(variant, account, rows, serverNanos)` (measured around the JDBC call, round trip included) |
| `GET /lab/persistence` | `PersistenceResponse(persistence, supportedStrategies, supportsNonTransactional)` |

**`IsolationProbe`** (488; lab only): plain JDBC (no Spring transaction manager), two worker threads (daemon, named `isolation-probe-N`) on two pooled connections, ordered with a `CountDownLatch` or `CyclicBarrier` (never sleeps; every wait has a few seconds'
timeout; total 15 s). `requirePool()` refuses (400 `probe_needs_pool`) when the Hikari maximum is below 3. `non-repeatable-read`: T1 (the requested isolation) reads `ACC-A` twice, T2 commits a full transfer of 1 minor unit `ACC-B` to
`ACC-A` in between (id order: item 44), result `observations {firstRead, secondRead}` and `anomalyObserved = reads differ`; every run leaves that 1-unit transfer behind (item 63). `write-skew`: table `lab_joint` (J1 = J2 = 100), both read the
sum, each subtracts 150 from a different row when `sum - 150 >= 0`, both commit; a 40001 at the UPDATE or at the commit is reported as `aborted_40001`; result `observations {t1ReadSum, t2ReadSum, t1, t2, j1Final, j2Final, finalSum}`,
`anomalyObserved = finalSum < 0`, `secondTransaction = aborted_40001 | committed`. `WorkerStop` shuts the workers down BEFORE the connections are closed. Failures map to 504 (cancelled), 503 `db_busy` (no connection) or 500 `probe_failed`.

**`Cli`** (206): strict argument parser shared by the two tools: value options (`--key value`, at most once), flags, repeatable options (`--header Name=Value`, at most 50); every argument must start with `--`; a value must not start with `--`; `--key=value` is not
supported; error messages name the option and never echo a rejected text value (item 48); `--help` and `-h` handled by `wantsHelp`.

**`LoadGenerator`** (623): bounded loopback-only HTTP load tool (`--base` origin must be 127.0.0.1, localhost or [::1], http only; `--path`, `--method`, `--header`, `--body`, `--token-env NAME` (the token comes from an environment variable and is never an argument),
closed model `--users 1..200` or open model `--rate 1..2000` with `--max-inflight`, `--duration 1..120`, `--warmup 0..60`, `--requests`, `--timeout-ms`, `--expect-statuses`). Output: sorted `key=value` lines (`sent`, `measured_completed`, `throughput_rps`, `status_<code>`, `timeouts`,
`connection_errors`, `dropped`, `unexpected`, `p50_ms`, `p95_ms`, `p99_ms`, `max_ms`, `p95_incl_timeouts_ms`, `p99_incl_timeouts_ms`, `generator_max_lag_ms`, `percentiles_optimistic`). The only `synchronized` code in the project is its latency recorder. The closed model measures from the actual
send time (no coordinated-omission correction by construction, item 64).

**`TransferClient`** (552): concurrent transfer driver for the scenarios: `--transfers 1..2000`, `--concurrency 1..100` (all workers start together on a latch), `--mode same-direction|opposite|mixed|hot-account|random-pairs`, `--accounts 2..20`, `--amount`, `--lab-json` (merged
into the body, sent to `/lab/transfers`), `--seed`, `--key-prefix` (2..58 characters; key = prefix + `-` + 5 digits, 8..64: item 27), `--timeout-ms`, `--expected-total`. The (from, to) plan is computed up front from `new Random(seed)`, so the plan is reproducible
and the outcomes (who meets which lock) are not. Output keys sorted: `committed` (201), `replayed` (200), `insufficient`, `try_again`, `db_busy`, `deadline`, `other` (a partition of the transfers), `errors_by_code`, `attempts_total`, `attempts_max`, `elapsed_ms`, `total_balance_minor`, `accounts_listed`,
and with `--expected-total` `total_expected_minor` and `total_ok`. Response parsing is regex extraction, not a JSON parser.

---

## 6. Annotation reference

| Annotation | Where | Effect |
|---|---|---|
| `@SpringBootApplication`, `@ConfigurationPropertiesScan` | `PocketBankApplication` | component scan and registration of `PocketBankProperties` |
| `@ConfigurationProperties(prefix = "pocketbank")` | `PocketBankProperties` | binds the record, relaxed binding for environment variables (C-19) |
| `@Configuration`, `@Bean`, `@PostConstruct` | `ClockConfig`, `EngineConfig`, `MongoConfig` | beans and the startup validation |
| `@Component`, `@Service` | engines, services, `AdminAuth`, `TransferMetrics`, `IsolationProbe`, `RequestContextFilter` | bean registration |
| `@DependsOn("engineConfig")` | `TransferService`, `AuditService`, `FixtureService`, `AdminController` | validation runs before engine injection |
| `@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = ..., matchIfMissing)` | `JdbcTransferEngine` (jdbc, matchIfMissing), `JpaTransferEngine` (jpa), Mongo classes (mongo) | one adapter per start (case-insensitive match) |
| `@ConditionalOnExpression("!'${pocketbank.persistence:jdbc}'.equalsIgnoreCase('mongo')")` | `JdbcAuditEngine`, `JdbcFixtureEngine` | the PostgreSQL audit and fixture engines serve jdbc and jpa |
| `@ConditionalOnProperty(prefix = "pocketbank.lab", name = "enabled", havingValue = "true")` | `LabController`, `IsolationProbe` | lab endpoints exist only in lab mode |
| `@ConditionalOnProperty(... havingValue = "false", matchIfMissing = true)` | `LabDisabledController` | the 404 catch-all exists only when lab mode is off |
| `@EventListener(ApplicationReadyEvent.class)` | `FixtureService.seedIfEmpty` | seeds the fixture when the accounts table is empty |
| `@RestController`, `@RestControllerAdvice`, `@ExceptionHandler` | controllers, `ApiExceptionHandler` | HTTP mapping |
| `@GetMapping`, `@PostMapping`, `@RequestMapping` | controllers | routes |
| `@RequestHeader(required = false)`, `@RequestBody(required = false)`, `@RequestParam(required = false)`, `@PathVariable` | controllers | binding; `required=false` so that validation, not the framework, produces the 400 body |
| `@Value("${...:default}")` | `AdminAuth`, `JpaTransferEngine`, `MongoTransferEngine`, `MongoConfig` | single values (`pocketbank.admin.token`, `pocketbank.transaction-timeout-seconds`, `PB_MONGO_ROOT_PASSWORD`, `pocketbank.mongo.*`) |
| `@PersistenceContext` | `JpaTransferEngine` | the shared `EntityManager` proxy |
| `@Entity`, `@Table`, `@Id`, `@Column`, `@Version` | `engine.jpa` entities | mapping to the existing tables; `@Version` is the optimistic-lock column |

There is NO `@Transactional`, `@Async` or `@Scheduled` anywhere: every transaction boundary is an explicit `TransactionTemplate`, so the boundary, the isolation level and the timeout are visible at the call site.

---

## 7. Concurrency: locks, transactions and shared state

### 7.1 Lock table

| Lock or wait | Where taken | Held until | Who waits | Deadlock risk | Evidence |
|---|---|---|---|---|---|
| Row lock (`UPDATE accounts`) | each leg of CONDITIONAL_UPDATE, ADJUST, WRITE_IF_VERSION, WRITE_ABSOLUTE | COMMIT or ROLLBACK of the transfer | a second transfer touching the same account | none with `ID` order (smaller id first); yes with `REQUEST` and opposite directions | `deadlocks` counter, `db.sh locks`, database log (`log_lock_waits=on`) |
| Row lock (`SELECT ... FOR UPDATE`) | PESSIMISTIC (`LOCK_BOTH_ORDERED` or `LOCK_ONE`) | COMMIT or ROLLBACK | as above | as above; FOR UPDATE also conflicts with other sessions' foreign-key checks on the row (UNVERIFIED depth) | `db.sh locks` |
| FOR KEY SHARE (foreign-key checks) | `INSERT transfers`, `INSERT ledger_entries` on the referenced account rows | COMMIT | compatible with the non-key UPDATEs of `accounts` | none expected | UNVERIFIED |
| Unique index entry | `INSERT transfers` (idempotency key) | COMMIT | a concurrent insert of the same key waits, then fails with 23505 | none | `replayed` counter |
| Table lock `ACCESS EXCLUSIVE` | `TRUNCATE ledger_entries, transfers` in the fixture reset | COMMIT | every transfer in flight (and the reset waits for them, bounded by `lock_timeout` 3 s, then 55P03 and 503 `db_busy`) | none | admin reset |
| Hikari pool slot | every transaction, every probe connection | connection returned | up to 1000 ms (`connection-timeout`), then 503 `db_busy` | pool of 1 or 2 would deadlock the probe (refused below 3) | `pool.pending` in `/admin/stats` |
| Tomcat thread | every request | response written | accept queue 100, then connections up to 2000 | n/a | n/a |
| `Thread.sleep` | `gapMs` (lab) and retry backoff | fixed time | holds connection and row locks during the gap | n/a | `gapMs` 0..2000 |
| `synchronized` | `LoadGenerator` latency recorder only | a few lines | tool threads | none | n/a |
| `AtomicLong` | `TransferMetrics` | n/a | lock-free | none | `/admin/stats` |
| `CountDownLatch`, `CyclicBarrier` | `IsolationProbe`, `TransferClient` start gate, test `Concurrent` | until released | bounded waits | none | tests |

### 7.2 Transaction table

| Transaction | Isolation | Read-only | Timeout | Opened by | Contains |
|---|---|---|---|---|---|
| Transfer attempt (JDBC) | per request (default READ_COMMITTED) | no | 5 s (`transaction-timeout-seconds`) | `JdbcTransferEngine.templates[isolation]` | idempotency pre-check, money legs, transfer row, two ledger rows |
| Idempotency re-read (JDBC) | READ_COMMITTED | no | 5 s | `lookupReplayFresh` | `findReplay` only |
| Reconciliation | REPEATABLE_READ | yes | 5 s | `JdbcAuditEngine.snapshot` | three read statements |
| Fixture reset (JDBC) | default (READ_COMMITTED) | no | 5 s | `JdbcFixtureEngine.tx` | schema guard, TRUNCATE, upserts, delete |
| Transfer attempt (JPA) | per request | no | 5 s | `JpaTransferEngine.templates[isolation]` | `em` work in the same transaction |
| Idempotency pre-check (JPA) | READ_COMMITTED | yes | 5 s | `readTemplate` | `findStored` |
| Plain reads (accounts, ledger) | default; no transaction template | n/a | statement_timeout 5 s | `JdbcAuditEngine` through `JdbcClient` | one statement |
| Isolation probe | the requested level | no | none (plain JDBC; bounded by the probe's own 5 s steps and the session `statement_timeout`) | `IsolationProbe` workers | reads and one write per worker |
| Mongo transfer (UNVERIFIED) | snapshot read concern, majority write concern | no | `maxCommitTime` 5 s on the commit (O-80) | `MongoTransferEngine.transactional` | all writes of the transfer |
| Mongo reconcile (UNVERIFIED) | snapshot | yes | server default | `MongoAuditEngine` | reads |

### 7.3 Shared mutable state

`TransferMetrics` (atomics, process-wide, reset by `POST /admin/stats/reset`), `RequestContext` (`ThreadLocal`), `Hikari` pool, the `Clock`, the `TransactionTemplate` map (immutable after construction), `LoadGenerator`'s recorder (the one `synchronized`).
There is no cache, no `static` mutable map, no scheduled job. One application instance at a time: a second instance on the same schema would still be correct for money (the database arbitrates) but would have separate counters and clocks.

---

## 8. Exception handling and the exception-to-HTTP table

`ApiExceptionHandler` (193 lines) extends `ResponseEntityExceptionHandler`, so framework problems keep their statuses, and `handleExceptionInternal` rewrites their body into `ApiError`. SQLSTATE codes are read through the cause
chain (`SqlStates`), so a 40001, 40P01, 55P03 or 57014 that escapes the retry loop is still 503 or 504, never 500 (17 section 8 item 4). SQL text, constraint names and stack traces are logged server side only.

| Exception (where raised) | Status | `error` code | Headers | Retry-safe for the client |
|---|---|---|---|---|
| `ApiException` (validation, auth, lab) | its own | its own (`invalid_request`, `unauthorized`, `admin_disabled`, `not_found`, `plan_lab_not_seeded`, `unsupported_option`, `probe_needs_pool`, `deadline_exceeded`, `db_busy`) | `Retry-After` when `retryAfterSeconds > 0` | by code |
| `IdempotencyConflictException` | 422 | `idempotency_key_reused` | none | no (change the key or the body) |
| `InsufficientFundsException` | 422 | `insufficient_funds` | none | no (business outcome; nothing is stored, so a repeat is evaluated again) |
| `UnknownAccountException` | 404 | `unknown_account` | none | no |
| `InjectedFailureException` | 500 | `injected_failure` | none | lab only; nothing moved |
| `UnsupportedOptionException` | 400 | `unsupported_option` | none | no |
| `RetryableTransferException` (budget used up) | 503 | `try_again` | `Retry-After: 1` | yes, SAME Idempotency-Key; nothing moved |
| `CannotGetJdbcConnectionException`, `CannotCreateTransactionException`, `DataAccessResourceFailureException` | 503 | `db_busy` | `Retry-After: 1` | yes, same key |
| `MongoUnavailableException` (UNVERIFIED) | 503 | `db_busy` | `Retry-After: 1` | yes, same key |
| `QueryTimeoutException`, `TransactionTimedOutException` | 504 | `deadline_exceeded` | none | outcome unknown to the client: same key |
| `PessimisticLockingFailureException` (outside the retry loop) | 503 | `db_busy` | `Retry-After: 1` | yes, same key |
| any other `DataAccessException` or `Exception`: cause chain has 57014 | 504 | `deadline_exceeded` | none | same key |
| cause chain has 40001, 40P01 or 55P03 | 503 | `db_busy` | `Retry-After: 1` | same key |
| cause chain has `SQLTransientConnectionException` or SQLSTATE `08*` | 503 | `db_busy` | `Retry-After: 1` | same key |
| framework 400 (unreadable JSON, missing or mismatched parameter) | 400 | `invalid_request` | none | no |
| framework 404 (no handler, no resource) | 404 | `not_found` | none | no |
| framework 405, 406, 415 | 405, 406, 415 | `method_not_allowed`, `not_acceptable`, `unsupported_media_type` | none | no |
| other framework statuses | as given | `request_error` | none | by status |
| anything else | 500 | `internal_error` | none | unknown |
| isolation-probe failures | 504 / 503 / 500 | `deadline_exceeded` / `db_busy` / `probe_failed` | `Retry-After: 1` for 503 on a connection failure | lab only |

Note on `insufficient_funds`: nothing is stored for a refused transfer, so a repeat of the same key is evaluated again (it may succeed once the balance changed); only a committed transfer is a replay.

Where each exception is raised: `UnknownAccountException` in `requireBothExist`, `debitGuarded` and `adjust` (JDBC), `debit`, `credit` and `requireBothExist` (JPA and Mongo); `InsufficientFundsException` in `debitGuarded` (0 rows and the account exists) and in the Java funds checks of PESSIMISTIC,
OPTIMISTIC and UNSAFE; `IdempotencyConflictException` in `findReplay`; `RetryableTransferException` in `transfer` (classified), `writeIfVersion` (VERSION_CONFLICT) and the Mongo/JPA `translate`; `InjectedFailureException` in `failIf`.

---

## 9. SQL and schema objects (`db/schema.sql`, 69 lines; executed at every start, idempotent)

| Object | Definition (abridged) | Why |
|---|---|---|
| `accounts` | `id text PK CHECK (id ~ '^[A-Za-z0-9-]{1,32}$')`, `holder`, `currency CHECK ('INR')`, `balance_minor bigint CHECK (>= 0)`, `opening_minor bigint CHECK (>= 0)`, `version bigint DEFAULT 0`, `updated_at timestamptz` | the balance projection; CHECK = INV-NONNEG in the database |
| `transfers` | `id uuid PK`, `idempotency_key`, `from_account` and `to_account` FK to accounts, `amount_minor CHECK (> 0)`, `created_at`, `CONSTRAINT transfers_idempotency_key_key UNIQUE (idempotency_key)`, `CHECK (from_account <> to_account)` | INV-ONCE backstop; the constraint is named because the engine recognises the race by this name |
| `ledger_entries` | `id bigserial PK`, `transfer_id` FK, `account_id` FK, `direction CHECK IN ('DEBIT','CREDIT')`, `amount_minor CHECK (> 0)`, `balance_after_minor CHECK (>= 0)`, `UNIQUE (transfer_id, direction)` | INV-PAIRED backstop (at most one DEBIT and one CREDIT per transfer) |
| `ledger_entries_account` | `INDEX ON ledger_entries (account_id, id DESC)` | statement history, newest first |
| `pb_ledger_immutable()` + 2 triggers | `BEFORE UPDATE OR DELETE ... FOR EACH ROW` on `ledger_entries` and `transfers`, `RAISE EXCEPTION ... ERRCODE P0001` | INV-IMMUTABLE guard; does not fire for TRUNCATE (17 section 8 item 11) |
| `lab_joint` | `id text PK, balance_minor bigint` with NO CHECK | the write-skew probe needs it unconstrained |

Roles and schemas come from `db/init/10-roles-and-schemas.sh` (first start with an empty volume only): `pocketbank_app` (LOGIN, NOSUPERUSER, password from the container variable `PB_DB_PASSWORD` through psql `\getenv`, statement logging switched off for that session first),
schemas `pocketbank` and `pocketbank_test` owned by it, `REVOKE ALL ON DATABASE ... FROM PUBLIC`, `GRANT CONNECT`, `GRANT pg_monitor` (so `db.sh` can read other sessions). `db/lab/plan-lab.sql` creates `plan_entries_noidx` and `plan_entries_idx` (100000 rows over 1000 account ids,
deterministic, `ANALYZE`d) for S03-09.

---

## 10. Scripts (`scripts/`, 15 files, 2242 lines; bash 3.2 compatible, GENERATED / NOT EXECUTED; invoke as `bash scripts/x.sh` from `week-03`)

| Script | What it does | Notable safeguards |
|---|---|---|
| `lib.sh` (867) | sourced helper library: `.env` reader (three keys only), instance paths (`.run/pocketbank.pid`, `port`, `mode`, `logs/pocketbank.log`), `require_java21`, `wait_ready`, `curl_with_token` (header via `printf ... \| curl -K -`), `http_call*`, `admin_call`, JSON and `key=value` helpers, assertions (`pass`, `fail`, `assert_*`, `finish_assertions`), `ensure_jar`, `ensure_classes`, `run_tool` (`java -cp target/classes`), `dc` (always `-p pocketbank-w03`), `dc_exec_psql` (`sh -c` inside the container, `-h db`), scenario helpers (`fixture_reset`, `transfer_as`, `lab_transfer`, `reconcile_state`, `stat`, `restart_app`, `idem_key`) | `umask 077`; the function `stat` shadows `stat(1)` (item 60); a value from `.env` never overrides an exported variable |
| `start.sh` (247) | flags `--persistence --lab --pool --heap --port --strategy --isolation --lock-order --max-attempts --jfr`; scrubs `POCKETBANK_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `PB_*` from the environment; runs `db-up.sh` (with `--mongo` for mongo); `ensure_jar`; generates a NEW admin token every start into `.run/admin-token`; assembles the JVM environment in a subshell and `exec`s `nohup java ...`; prints one `effective ...` line per setting with its source; waits up to 90 s for health | token and passwords only through the environment; refuses UNSAFE and REQUEST without `--lab`; refuses a database port; `--max-attempts` range 1..50 differs from the application's 1..20 (17 section 8 item 72) |
| `stop.sh` (82) | SIGTERM to the recorded pid (after checking the command line contains `pocketbank.jar`), 25 s wait, SIGKILL; `--with-db` also `docker compose -p pocketbank-w03 --profile mongo stop` | never `pkill`; volumes kept |
| `db-up.sh` (177) | generates `.run/db-admin-password` and `.run/db-app-password` (32 letters and digits) only when missing; `docker compose up -d db`; waits 90 s for health; proves the application role can log in (password-verifying, via the service name `db`); `--mongo` adds the Mongo secrets and `--profile mongo up -d`, waits up to 150 s for PRIMARY | refuses when the port is held by something else; passwords live until `reset.sh --yes` (17 section 8 item 73) |
| `db.sh` (240) | `psql [--schema S] [-- args]`, `activity`, `invariants [S]` (SQL INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG with `PASS` or `FAIL` lines and `inv_*_ok=` keys), `plan [S]` (`EXPLAIN (ANALYZE, BUFFERS)` of the statement query on both plan tables), `locks` (`pg_blocking_pids`, `pg_locks`, keys `waiting_sessions=`, `blocking_pids=`), `mongo [-- JS]` | schema whitelisted (`pocketbank`, `pocketbank_test`); no password on any command line |
| `test.sh` (65) | `db-up.sh` first, scrubs the environment, exports only `POCKETBANK_TEST_JDBC_URL` and `PB_DB_PASSWORD` (and with `--mongo` the Mongo test variables), runs `_mvn.sh test`, saves output under `.run/results/`, prints a Surefire summary | an unreachable database fails the tests loudly |
| `run-scenario.sh` (142) | `list`, one id, or `all` (starts the right mode per scenario, prints PASS, FAIL or SKIPPED table; exit 2 means "precondition not met") | S03-12 without the Mongo container is SKIPPED, never PASS |
| `seed.sh` (48) | `POST /admin/fixture/reset` with `--accounts 2..20 --balance 0..100000000 [--port]` | token through `curl -K -` |
| `seed-plan-lab.sh` (36) | runs `db/lab/plan-lab.sql` inside the container, prints the row counts | idempotent |
| `load.sh` (42) | wrapper over `LoadGenerator`, result saved to `.run/results/load-NAME-<timestamp>.txt` | `--name` restricted to `[A-Za-z0-9_-]` |
| `health.sh` (38) | `base_url`, `database_container`, `health=UP|DOWN`, sample responses, `HEALTHY` | exit 1 when unhealthy |
| `reset.sh` (63) | DESTRUCTIVE and opt-in: `--yes` required; stops everything, `docker compose -p pocketbank-w03 --profile mongo down -v --remove-orphans`, removes the two named volumes, deletes `.run` | aborts BEFORE deleting `.run` when `down -v` fails (item 8); path resolved with `pwd -P` and must equal `<project>/.run` |
| `thread-dump.sh` (77) | `jcmd PID Thread.print` to `.run/dumps/`, optional `--json`; accepts only the recorded pid unless `--any-pid` | arguments validated before `jcmd` |
| `jfr.sh` (97) | `start`, `dump`, `summary`, `locks` on `.run/*.jfr` files | recordings may contain the environment (item 75 of 17); `locks` shows JVM monitors, not row locks (item 77 of 17) |
| `_mvn.sh` (21) | `./mvnw` when present, else `mvn` | no wrapper committed |

Infrastructure files: `compose.yaml` (project `pocketbank-w03`; `db`: `postgres:16`, `127.0.0.1:20302:5432`, `deadlock_timeout=500ms`, `max_connections=100`, `log_lock_waits=on`, `mem_limit 512m`, `shm_size 128m`, `pg_isready -h 127.0.0.1` health check;
`mongo` (profile `mongo`, UNVERIFIED): `mongo:7`, `127.0.0.1:20303:27017`, root user `pb_mongo_admin`, replica set `rs0` with a keyfile written inside the container, `mem_limit 1g`; named volumes `pocketbank-w03-pgdata` and `pocketbank-w03-mongodata`).

---

## 11. Scenarios (`scenarios/S03-01.sh` .. `S03-12.sh`, 12 files, 1873 lines; every outcome PREDICTED, never measured)

Each script prints `PASS`, `FAIL` and a final `scenario_result=PASS|FAIL assertions=N failed=M`; exit status 2 means a precondition is not met. Details and the evidence tables are in [09-SCENARIOS.md](09-SCENARIOS.md).

| Id | Title | Mode | Fixed assertions | Core idea |
|---|---|---|---|---|
| S03-01 | Healthy transfer, ledger, idempotent replay, reconciliation | default (lab ok) | 25 | 201 then 200 replay, balances 950000 / 1050000, ledger DEBIT and CREDIT, reconciliation ok |
| S03-02 | 200 mixed transfers, 10 at a time, preserve the total | default (lab ok) | 11 | `TransferClient --transfers 200 --concurrency 10 --mode mixed`; total 2000000, ledger entries = 2 x committed |
| S03-03 | Lost update baseline versus the correct strategies | self-restarting (lab) | 16 | unsafe at READ COMMITTED is a printed finding (timing dependent); REPEATABLE_READ, SERIALIZABLE and the default stay consistent |
| S03-04 | Insufficient funds: 30 transfers of 50000 (10 at a time, equal to the pool size) from an account holding 100000 | default | 15 | exactly 2 commit, 28 are 422, ACC-A ends at 0 |
| S03-05 | Injected failure rolls back both legs | lab | 25 | AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER: 500 `injected_failure`, balances unchanged, no ledger rows |
| S03-06 | Opposite lock order: deadlock detected and retried; ordered locks never deadlock | self-restarting (lab) | 17 fixed + conditional (19 to 28 printed) | part A REQUEST + gap 200 (deadlock, retry), part B ID (0 deadlocks), part C `--max-attempts 1` (503 `try_again`, same key then commits) |
| S03-07 | Locking strategies under low and high contention | lab (jdbc or jpa) | 20 | invariants only; counters (`versionConflicts`, `exhausted`) are printed |
| S03-08 | Isolation levels: non-repeatable read and write skew | lab (jdbc) | 10 | `/lab/isolation-probe` at READ COMMITTED, REPEATABLE_READ, SERIALIZABLE |
| S03-09 | Query plans: Seq Scan versus Index Scan | lab | 8 | `seed-plan-lab.sh`, `db.sh plan`, `/lab/statement` both variants |
| S03-10 | Lock wait and timeouts; a tiny pool saturated | self-restarting | 17 | `gapMs` holds locks, a second transfer waits; pool 3 with long gaps gives 503 `db_busy`; recovery assertion |
| S03-11 | JDBC versus JPA, same contract, counters side by side (REPORT ONLY) | self-restarting (twice, lab) | 45 (2 x 22 + 1) | no statement counts exist (`pg_stat_statements` absent) |
| S03-12 | PostgreSQL versus MongoDB replica set (UNVERIFIED) | self-restarting; needs `db-up.sh --mongo` | 22 | transactional invariants versus the deliberate non-transactional partial failure; SKIPPED without Mongo |

---

## 12. Tests (161 declared `@Test` methods, counted by reading in 14 classes)

Recount for this document: `SchemaConstraintsTest` 16, `TransferContractTest` (abstract) 43, `MongoTransferContractTest` 1, `UnsafeAndIsolationTest` 13, `DeadlockAndRetryTest` 10, `RetryExhaustionTest` 3, `ReconciliationTest` 8, `AdminApiTest` 12, `AdminDisabledApiTest` 4,
`SecureDefaultsTest` 9, `LabEndpointsTest` 9, `ApiErrorShapeTest` 9, `RetryPolicyTest` 10, `SqlStatesTest` 14 = 161, equal to the stated count. `JdbcTransferContractTest` and `JpaTransferContractTest` declare none and each runs the 43 inherited contract tests;
`MongoTransferContractTest` runs those 43 plus its own 1 and is SKIPPED (reported by JUnit as skipped, never counted as passed) unless `POCKETBANK_TEST_MONGO_PASSWORD` is set. PREDICTED executions: without Mongo 118 - 1 + 43 + 43 = 203 (117 in the non-contract classes
excluding Mongo, plus 43 for jdbc, plus 43 for jpa); with Mongo 203 + 43 + 1 = 247. A plain `grep '@Test'` can over-count (comments); no `@ParameterizedTest`, `@RepeatedTest` or `@Nested` is used. Nothing was run: no test has ever been compiled or executed (17 section 8 item 23).

Test infrastructure (`src/test/java/.../support`): `AbstractPocketBankTest` (shared `@SpringBootTest`, `RANDOM_PORT`, lab mode on, `persistence=jdbc`; a per-JVM random admin token published through `@DynamicPropertySource`; before each test the fixture is reset to ACC-A and ACC-B at 1000000 and the stats are reset; helpers `transfer`, `labTransfer`,
`resetFixture`, `balance`, `reconciliation`, `assertReconciled`, `ledgerEntryCount`, `assertNothingWritten`, `stats`, `counter`, `awaitPoolIdle`, `mixedTransfersTogether`, `countStatus`, `assertErrorShape`), `DbTestSupport` (database from `POCKETBANK_TEST_JDBC_URL` or the Compose default with `currentSchema=pocketbank_test`, password only from
`PB_DB_PASSWORD`, an unreachable database or a missing password throws `AssertionError`: tests FAIL, never skip), `Concurrent` (start-barrier runner), `HttpSupport` (`java.net.http`, loopback), `JsonText` (flat JSON readers), `Waits` (bounded waits). Classes with their own properties use `@DirtiesContext(AFTER_CLASS)`
so at most two pools exist at once (`JpaTransferContractTest`, `MongoTransferContractTest`, `RetryExhaustionTest`, `SecureDefaultsTest`, `AdminDisabledApiTest`).

### 12.1 `TransferContractTest` (43; abstract, run once per adapter through `JdbcTransferContractTest` and `JpaTransferContractTest`, and `MongoTransferContractTest` when enabled)

| # | Test | Asserts |
|---|---|---|
| 1 | `healthyTransferMovesMoneyAndReturnsTheCreatedShape` | 201, `replayed:false`, `attempts` 1, amount 50000, from and to echoed, balances 950000 and 1050000 in the response and in the data, UUID transfer id, reconciled with total 2000000 |
| 2 | `ledgerShowsDebitThenCreditWithBalanceAfter` | one DEBIT on ACC-A and one CREDIT on ACC-B with amounts, `balanceAfterMinor`, same transfer id, DEBIT id below CREDIT id, `createdAt` present (INV-PAIRED, INV-LEDGER) |
| 3 | `sameBodyWithANewKeyIsANewTransfer` | idempotency is by key, not body: two keys move 100000 in total |
| 4 | `aTransferLeavesOtherAccountsUntouchedAndBumpsTheVersionOfTheTwoInvolved` | with 3 accounts only A and B change, ACC-C version stays 0, A's version rises |
| 5 | `replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged` | INV-ONCE: replay is 200 with the original transfer |
| 6 | `replayDoesNotAddLedgerEntries` | a replay writes no ledger rows |
| 7 | `keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore` | same key, other amount: 422, no movement |
| 8 | `keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused` | reversed pair or other target with the same key: 422 |
| 9 | `missingIdempotencyKeyHeaderGives400` | the header is mandatory |
| 10 | `tooShortIdempotencyKeyGives400` | 7 characters refused |
| 11 | `tooLongIdempotencyKeyGives400AndTheLongestAllowedKeyWorks` | 65 refused, 64 accepted |
| 12 | `idempotencyKeyWithBadCharactersGives400` | only `[A-Za-z0-9_-]` |
| 13 | `missingBodyOrEmptyObjectGives400` | no usable body is 400, never 500 |
| 14 | `sameSourceAndTargetAccountGives400` | from and to must differ |
| 15 | `zeroAndNegativeAmountsGive400` | amounts below 1 refused |
| 16 | `amountAboveTheMaximumGives400` | above 100000000 refused by validation |
| 17 | `theMaximumAmountPassesValidationAndIsRefusedOnlyForInsufficientFunds` | 100000000 is valid; the 422 comes from the funds check |
| 18 | `missingOrNonNumericAmountGives400` | unusable `amountMinor` is 400 |
| 19 | `nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney` | fraction, string, exponent form and boolean are 400 `invalid_request`, nothing written (relies on Jackson 3 number types, item 57) |
| 20 | `accountIdsWithBadCharactersOrLengthGive400` | ids match `[A-Za-z0-9-]{1,32}` in both fields |
| 21 | `unknownSourceAccountGives404AndWritesNothing` | 404, nothing written |
| 22 | `unknownTargetAccountGives404AndTheDebitIsNotApplied` | checks come before writes (item 26) |
| 23 | `insufficientFundsGives422AndNothingIsWritten` | INV-NONNEG and atomicity |
| 24 | `spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused` | exact boundary `balance >= amount` |
| 25 | `concurrentMixedTransfersKeepTheTotalAndReconcile` | 60 simultaneous opposite-direction transfers on the same two rows: INV-TOTAL and INV-LEDGER (503 `db_busy` tolerated, item 49) |
| 26 | `concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays` | ten threads, one key: one 201, the rest 200 replays, money moved once |
| 27 | `concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422` | account holds exactly the amount, eight threads: losers replay (200), never 422 (item 25) |
| 28 | `injectedFailureAfterDebitRollsBackBothLegs` | 500, balances and ledger unchanged |
| 29 | `injectedFailureAfterCreditRollsBackBothLegs` | same for AFTER_CREDIT |
| 30 | `injectedFailureAfterLedgerRollsBackEverything` | balances, transfer row and ledger rolled back |
| 31 | `labPersistenceAdvertisesTheNameAndTheSupportedStrategies` | `/lab/persistence` lists exactly the adapter's strategies |
| 32 | `adminStatsReportTheActivePersistence` | `/admin/stats` names the adapter |
| 33 | `everySupportedStrategyCompletesAHealthyTransferAndKeepsTheTotal` | each supported strategy works uncontended |
| 34 | `unsupportedStrategiesAreRefusedWith400UnsupportedOptionAndWriteNothing` | no silent fallback (empty set for jdbc) |
| 35 | `pessimisticStrategyPreservesTheTotalUnderConcurrency` | 40 simultaneous transfers, FOR UPDATE in id order |
| 36 | `optimisticStrategyPreservesTheTotalUnderConcurrency` | version checks plus bounded retry; 503 `try_again` allowed, lost money not |
| 37 | `conditionalUpdateStrategyPreservesTheTotalUnderConcurrency` | 60 simultaneous transfers |
| 38 | `labTransferEchoesStrategyAndIsolationAndUsesTheDefaultsWhenOmitted` | the lab response echoes effective options |
| 39 | `listingAccountsReturnsTheFixtureOrderedById` | `GET /accounts` shape and order |
| 40 | `readingAnUnknownOrMalformedAccountIdFailsCleanly` | unknown id 404 `unknown_account` (also the ledger), malformed id 400 |
| 41 | `ledgerLimitBoundsAreEnforced` | 0, 201, negative, non-numeric are 400; 1, 200 and the default are 200 |
| 42 | `ledgerIsNewestFirstAndRespectsTheLimit` | ordering and limit |
| 43 | `reconciliationHasEveryDocumentedFieldAndIsOkOnAHealthyFixture` | response shape and values on the untouched fixture |

### 12.2 `MongoTransferContractTest` (1 own test; UNVERIFIED, opt-in)

| # | Test | Asserts |
|---|---|---|
| 44 | `nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt` | `transactional:false` with `failAt AFTER_DEBIT`: 500, ACC-A debited (950000), ACC-B untouched (1000000), reconciliation `totalOk` false |

### 12.3 `SchemaConstraintsTest` (16; direct SQL against `pocketbank_test`)

| Test | Asserts |
|---|---|
| `negativeBalanceIsRejectedByTheCheckConstraint` | INV-NONNEG is a CHECK |
| `zeroAndNegativeTransferAmountsAreRejected` | `amount_minor > 0` |
| `transferFromAnAccountToItselfIsRejected` | `from_account <> to_account` |
| `transferToOrFromAnUnknownAccountIsRejectedByTheForeignKey` | both FKs |
| `ledgerEntryForAnUnknownTransferOrAccountIsRejectedByTheForeignKey` | both ledger FKs |
| `duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint` | INV-ONCE backstop |
| `secondEntryOfTheSameDirectionForOneTransferIsRejected` | `UNIQUE (transfer_id, direction)` |
| `ledgerDirectionAmountAndBalanceAfterAreChecked` | direction, amount and balance-after CHECKs |
| `accountIdPatternRejectsBadCharactersAndLengthButAcceptsAValidId` | id regex CHECK |
| `accountCurrencyMustBeInr` | single currency CHECK |
| `ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger` | SQLSTATE P0001, row unchanged |
| `transfersRejectUpdateAndDeleteWithTheAppendOnlyTrigger` | same trigger guards `transfers` |
| `truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction` | the honest limit (item 11), shown in a rolled-back transaction |
| `theApplicationRoleIsNotASuperuser` | least privilege |
| `labJointHasNoPerRowCheckSoTheWriteSkewProbeCanGoNegative` | `lab_joint` unconstrained by design |
| `theFixtureRowsExistWithTheOpeningBalanceAndAVersion` | reset fixture matches the schema defaults |

### 12.4 `UnsafeAndIsolationTest` (13; lab mode, jdbc)

| Test | Asserts |
|---|---|
| `unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap` | two committed transfers, one debit lost, reconciliation says so (barrier-based, deterministic: item 14) |
| `lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount` | INV-LEDGER pinpoints the account: two debits in the ledger, balance fell once |
| `fourOverlappingUnsafeTransfersLoseMoreThanOneUpdate` | balance above the correct 800000 |
| `conditionalUpdateAtReadCommittedLosesNothingForTheSameOverlappingPair` | control with the same load and gap |
| `theSameUnsafePairAtRepeatableReadIsRetriedAndEndsConsistent` | 40001 for the second writer, retry, total preserved |
| `theSameUnsafePairAtSerializableIsRetriedAndEndsConsistent` | same at SERIALIZABLE |
| `nonRepeatableReadIsObservedAtReadCommitted` | second read differs |
| `nonRepeatableReadIsPreventedAtRepeatableRead` | both reads agree |
| `nonRepeatableReadIsPreventedAtSerializable` | both reads agree |
| `writeSkewHappensAtRepeatableReadAndBothTransactionsCommit` | joint balance below zero |
| `writeSkewHappensAtReadCommitted` | same |
| `writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001` | one transaction aborted, rule holds |
| `invalidProbeParametersGive400` | unknown or empty or lower-case isolation, unknown scenario, missing parameters are 400 |

### 12.5 `DeadlockAndRetryTest` (10) and `RetryExhaustionTest` (3)

| Test | Asserts |
|---|---|
| `oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit` | REQUEST + gap deadlocks (40P01), the victim is retried, both commit, nothing lost |
| `theDeadlockVictimNeededMoreThanOneAttempt` | one response reports `attempts` of at least 2 |
| `pessimisticWithRequestLockOrderAlsoDeadlocksAndRecovers` | the deadlock is about lock order, not strategy |
| `lockOrderIdNeverDeadlocksForTheSameOppositePair` | no deadlock, no retry |
| `pessimisticWithLockOrderIdNeverDeadlocksEither` | one ordered `FOR UPDATE` statement |
| `optimisticConflictsAreCountedAndTheTotalIsPreserved` | each commits or is 503; no money lost |
| `anUncontendedTransferNeedsNoRetryAndIsCountedAsCommitted` | counters: one attempt, one commit |
| `aReplayIsCountedAsReplayedAndNotAsCommitted` | counters distinguish replay from execution |
| `anInjectedFailureIsNotRetried` | only the retryable type is retried |
| `insufficientFundsIsNotRetried` | business error is final |
| `aDeadlockVictimGets503TryAgainWithRetryAfterAndNothingMovedForThatRequest` (max-attempts 1) | 503 `try_again` + `Retry-After: 1`, the same key then works |
| `aSerializationVictimGets503TryAgainAndTheSameKeyThenSucceeds` | 40001 refused as `try_again` with one attempt; retry with the same key correct |
| `anUncontendedTransferStillSucceedsOnTheOnlyAttempt` | `max-attempts=1` does not break the happy path |

### 12.6 `ReconciliationTest` (8) and the audit shape

| Test | Asserts |
|---|---|
| `aHealthyFixtureReconcilesWithNoLedgerEntries` | ok, totalOk, total 2000000, no ledger entry, no unpaired transfer |
| `afterSeveralTransfersTheLedgerCountAndEveryAccountStayConsistent` | opening + credits - debits = balance, three transfers, six entries |
| `aCorruptedBalanceIsReportedForThatAccountAndForTheTotal` | tampering noticed: that account `ok=false`, `totalOk=false` |
| `moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts` | the total alone is not enough |
| `ledgerRowsCannotBeDeletedToHideACorruption` | DELETE rejected (P0001) |
| `aTransferWithOnlyADebitEntryIsReportedAsUnpaired` | `unpairedTransfers = 1` |
| `reconciliationContainsEveryDocumentedFieldAtTopLevelAndPerAccount` | response shape |
| `reconciliationIsReadOnlyAndRepeatable` | two calls return the same body |

### 12.7 API, admin, lab and security tests

| Class | Test | Asserts |
|---|---|---|
| `AdminApiTest` (12) | `aWrongOrMissingTokenGives401OnEveryAdminEndpointAndChangesNothing` | authentication first |
| | `theWrongTokenIsNeverEchoedInTheErrorBody` | no reflection of the secret |
| | `resetWithoutTheExactConfirmValueGives400AndChangesNothing` | only `confirm=RESET-POCKETBANK` resets |
| | `resetRangesAreEnforcedForAccountsAndBalance` | accounts 2..20, balance 0..100000000 |
| | `resetBoundaryValuesAreAccepted` | 2 accounts at 0 and 20 accounts at 100000000 |
| | `resetWithFiveAccountsCreatesAccCThroughAccE` | upsert ACC-A..ACC-E |
| | `resetWithFewerAccountsDeletesTheExtraOnes` | accounts beyond the count removed |
| | `resetEmptiesLedgerAndTransfersAndFreesTheIdempotencyKeys` | an old key can execute again |
| | `statsHaveThePoolAndTransfersSectionsWithEveryDocumentedKey` | `/admin/stats` shape |
| | `statsCountCommittedAndReplayedTransfers` | one commit, one replay, one refusal |
| | `statsResetZeroesEveryTransferCounter` | `{"reset":true}` and zeros |
| | `statsReportTheActivePersistenceAsJdbc` | shared context runs jdbc |
| `AdminDisabledApiTest` (4) | `statsGives503AdminDisabledWithoutAToken` | empty token disables admin |
| | `everyAdminEndpointStaysClosedEvenWhenATokenIsPresented` | a presented token does not help, not echoed |
| | `adminDisabledIsReportedBeforeTheConfirmValueIsChecked` | 503 before 400 or 401 |
| | `publicEndpointsStillWorkWhileAdminIsDisabled` | business API and audit unaffected |
| `SecureDefaultsTest` (9) | `labEndpointsAnswer404WhenLabModeIsOff` | `LabDisabledController` answers 404 `not_found` for every method |
| | `theProductionEndpointIgnoresOrRefusesLabOptions` | no unsafe strategy or gap on `/transfers` |
| | `unsafeStrategyAsDefaultFailsStartupWhileLabModeIsOff` | item 9 |
| | `lockOrderRequestAsDefaultFailsStartupWhileLabModeIsOff` | item 9 |
| | `theSameFlawedDefaultsStartWhenLabModeIsOn` | refusal is about lab mode only |
| | `anInvalidPersistenceValueFailsStartup` | persistence must be jdbc, jpa or mongo |
| | `theServerIsBoundToTheLoopbackAddress` | `server.address` 127.0.0.1 |
| | `errorBodiesNeverContainDatabaseOrJavaInternals` | no SQL, driver or class names |
| | `actuatorExposesOnlyHealthAndMetrics` | env, beans, heapdump are 404 |
| `LabEndpointsTest` (9) | `persistenceEndpointDescribesTheJdbcAdapter` | name, four strategies, no non-transactional |
| | `labTransferRejectsUnknownStrategyIsolationLockOrderAndFailAt` | strict enum validation |
| | `labTransferRejectsGapMsOutsideZeroToTwoThousandOrNotANumber` | `gapMs` 0..2000 |
| | `labTransferEchoesTheEffectiveOptions` | defaults echoed |
| | `nonTransactionalModeIsRefusedByTheJdbcAdapter` | 400 `unsupported_option` |
| | `unsafeStrategyWorksForASingleUncontendedTransfer` | flawed only under concurrency |
| | `statementEndpointAnswers404PlanLabNotSeededWhenThePlanTablesAreMissing` | clean 404 `plan_lab_not_seeded` |
| | `indexedAndUnindexedStatementsReturnTheSameRowCountForTheSameAccount` | same data after seeding |
| | `statementEndpointValidatesItsParameters` | variant, limit, account |
| `ApiErrorShapeTest` (9) | `anApplicationErrorHasStatusErrorAndMessageFieldsAndIsJson` | the error body |
| | `malformedJsonGives400InvalidRequest` | item 4 |
| | `aWrongContentTypeGivesAClientErrorWithTheSameShape` | 415 or 400 in the standard shape |
| | `anUnknownPathGives404WithTheStandardShape` | no whitelabel page |
| | `aWrongMethodGives405WithTheStandardShape` | read and write endpoint |
| | `theRequestIdFromTheClientIsEchoedOnSuccessAndOnError` | `X-Request-Id` correlation |
| | `aRequestIdIsGeneratedWhenTheClientSendsNone` | generated ids differ |
| | `theStatusFieldMatchesTheHttpStatusForEveryErrorKind` | 400, 404, 422 |
| | `aMissingIdempotencyKeyHeaderHasTheStandardShape` | framework-detected missing header mapped |

### 12.8 Unit tests without a database

| Class | Test | Asserts |
|---|---|---|
| `RetryPolicyTest` (10) | `attemptOneCeilingEqualsTheBaseBackoff` | first retry waits at most the base |
| | `theCeilingDoublesWithEveryAttempt` | 10, 20, 40, 80, 160 for attempts 1..5 |
| | `theCeilingIsCappedAtTheMaximum` | attempt 6 would be 320, the cap 200 holds |
| | `aHugeAttemptNumberDoesNotOverflow` | never negative or zero for attempt >= 64 |
| | `aHugeBaseDoesNotOverflowEither` | base times 2^n overflowing still gives the cap |
| | `aBaseAboveTheMaximumIsCappedAtTheMaximum` | cap applies to attempt 1 |
| | `theCeilingIsNeverNegativeAndNeverDecreasesAcrossAttempts` | monotonic and bounded for 1..200 |
| | `jitterStaysBetweenZeroAndTheCeiling` | samples within `[0, ceiling]` inclusive |
| | `jitterOfAZeroCeilingIsZero` | no wait without a ceiling |
| | `jitterCoversBothHalvesOfTheRange` | not a constant |
| `SqlStatesTest` (14) | `serializationFailure40001IsClassifiedAsSerialization` | 40001 maps to SERIALIZATION |
| | `deadlock40P01IsClassifiedAsDeadlock` | 40P01 maps to DEADLOCK |
| | `lockTimeout55P03IsClassifiedAsLockTimeout` | 55P03 maps to LOCK_TIMEOUT |
| | `theStateIsFoundWhenTheSqlExceptionIsNestedInACause` | unwrapping through Spring's translation |
| | `theStateIsFoundSeveralCausesDeep` | four wrappers |
| | `anUnknownSqlStateIsNotClassified` | 23505, check violations are not retryable |
| | `anExceptionWithoutSqlStateOrCauseIsNotClassified` | null state gives empty |
| | `aRetryableTransferExceptionKindEnumHasTheFiveDocumentedValues` | the domain contract |
| | `statementCancellation57014IsRecognisedDirectlyAndNested` | `isCancelled` |
| | `otherStatesAndPlainExceptionsAreNotCancellations` | false for other states |
| | `uniqueViolationWithAMatchingConstraintFragmentIsRecognised` | the idempotency race |
| | `uniqueViolationWithoutAFragmentMatchesAnyUniqueViolation` | empty fragment accepts any 23505 |
| | `uniqueViolationOfAnotherConstraintIsNotTheIdempotencyRace` | other constraints are not swallowed |
| | `aMatchingFragmentWithAnotherSqlStateIsNotAUniqueViolation` | the state is checked, not only the text |

What the tests do NOT cover: the tools (`Cli`, `LoadGenerator`, `TransferClient`; scenarios only, item 56), the shell scripts, the 504 mapping end to end (no test forces a statement timeout, item 54), the JPA `UPDATE ... RETURNING` path on a real Hibernate 7 until check C-12 runs,
and everything MongoDB unless the opt-in class runs.

---

## 13. Observations O-01 .. O-83

O-01 .. O-64 map one to one to the numbered items 1 .. 64 of the design brief (section "Known defects and limitations"), which [17-VERIFICATION.md](17-VERIFICATION.md) section 8 reproduces ("17 section 8 item N"). The Status column is the brief's. The last column states what
this author found by reading the code now (static only: nothing was compiled or run). O-65 .. O-79 follow the items 65 .. 79 of 17 section 8 as they stood when this document was written (items 65 .. 71 are also in the brief, 72 .. 79 were added by the verification author); O-80 .. O-83 are NEW and are reported so that 17 can append them.

| O | 17 item | Where | Summary | Status | Reading result |
|---|---|---|---|---|---|
| O-01 | 1 | `JdbcClient` calls | box `int` arguments with `Integer.valueOf` | FIXED | the only `int` parameters are the two `LIMIT` values and both are boxed (`JdbcAuditEngine` line 67, `LabController` line 158); everything else is `long`, `String`, `UUID`, `OffsetDateTime`, `List` |
| O-02 | 2 | scripts | no stray `*.x`, `*.bak`, `*.orig` | FIXED | none in the tree listing of section 2 |
| O-03 | 3 | `TransferService`, engines | transaction timeout overrides the statement timeout; `lock_timeout` via init SQL | FIXED | `setTimeout(5)` on every template; `connection-init-sql` in `application.properties` line 36; the handoff of the remaining time to each statement is Spring behaviour (check C-20) |
| O-04 | 4 | `ApiExceptionHandler` | framework 400 is `invalid_request`; 40001, 40P01, 55P03, 57014 outside the loop map to 503 or 504 | FIXED | `handleExceptionInternal` and `mapDatabaseFailure` present (section 8) |
| O-05 | 5 | engines | second write never after a 0-row first write; funds check and debit are one statement | FIXED | `debitGuarded`, `writeIfVersion` (throws at once), JPA `debit`, Mongo `debit` all throw before the next leg; note O-67: the guarded debit can be the SECOND leg (credit runs first for `from > to`), which is rolled back |
| O-06 | 6 | `lib.sh`, scenarios | traps inside the `tee` group, builds before timed windows, polls instead of sleeps | FIXED | `ensure_jar` and `ensure_classes` exist for the build-before-window rule; scenario bodies were read at header level only by this author, so the trap placement is taken from the brief |
| O-07 | 7 | `db/init`, `lib.sh` | statement logging off before `CREATE ROLE ... PASSWORD`; psql through `sh -c` in the container | FIXED | `SET log_statement = 'none'`, `log_min_duration_statement = -1`, `log_min_error_statement = 'panic'` precede the statement; `dc_exec_psql` as described |
| O-08 | 8 | `reset.sh` | abort before deleting `.run` when `down -v` fails | FIXED | `exit 1` before the deletion, also when a volume cannot be removed |
| O-09 | 9 | `EngineConfig` | unsafe defaults refused without lab mode | FIXED | section 5.1 table; `SecureDefaultsTest` covers it |
| O-10 | 10 | `AdminController` | exact confirm value; only this schema | FIXED | `RESET_CONFIRMATION`, `JdbcFixtureEngine` schema guard |
| O-11 | 11 | `ledger_entries` | trigger does not block TRUNCATE, cannot stop superuser or owner | OPEN | confirmed (`schema.sql` comment, `SchemaConstraintsTest`) |
| O-12 | 12 | `accounts.balance_minor` | projection; forgetting the ledger insert is noticed only by reconciliation | OPEN | confirmed: no constraint ties the two |
| O-13 | 13 | hot account | row lock ceiling about 1 / lock hold; optimistic retry storm | OPEN | formulas in [05-NOTES.md](05-NOTES.md); PREDICTED |
| O-14 | 14 | UNSAFE strategy | lost update probabilistic without `gapMs` | OPEN | barrier-based tests use `gapMs` and overlap deliberately |
| O-15 | 15 | `/lab/isolation-probe` | takes two connections; refuses `pool.max < 3` | OPEN | `requirePool` gives 400 `probe_needs_pool`; the brief says "JDBC only" but the controller refuses only mongo (O-65) |
| O-16 | 16 | Mongo variant | whole variant UNVERIFIED; tests opt-in and SKIPPED | OPEN | confirmed |
| O-17 | 17 | Mongo variant | root user for the application | OPEN | `MongoCredential.createCredential(user, authSource, ...)` with `pb_mongo_admin` |
| O-18 | 18 | `TransferService` | retry safe only with the same key; key store never expires | OPEN | confirmed: the `transfers` table is the key store |
| O-19 | 19 | scope | single currency, no fees, interest, overdraft, holds, closing | OPEN | confirmed (`currency CHECK 'INR'`) |
| O-20 | 20 | `application.properties` | JSON bodies not size capped (only form posts) | OPEN | `server.tomcat.max-http-form-post-size=16KB` and `server.max-http-request-header-size=16KB` only |
| O-21 | 21 | `AdminController` | no rate limit on token guesses; lab endpoints have no token | OPEN | confirmed (`AdminAuth` Javadoc, `LabController`) |
| O-22 | 22 | whole project | Boot 4.0.0, Spring 7, Hibernate 7, Jackson 3, JUnit 6, Hikari 7 UNVERIFIED | OPEN | checks C-01, C-04, C-05, C-06, C-12, C-14 |
| O-23 | 23 | tests | never compiled or run | OPEN | confirmed; section 12 |
| O-24 | 24 | scenarios | fixed sleep offsets; deadlock and lost-update outcomes timing dependent | OPEN | S03-06 asserts the deadlock only when it was observed |
| O-25 | 25 | all three engines | concurrent duplicate key with exact funds got 422 instead of a replay | FIXED | JDBC `replayOrRethrow`, JPA and Mongo `replayAfterFailure`; test 27 |
| O-26 | 26 | JPA and Mongo | `requireBothExist` before writes | FIXED | called at the start of `conditionalUpdate` in JDBC (151), JPA (191) and Mongo (217), and in Mongo non-transactional (289) |
| O-27 | 27 | `TransferClient`, S03-07 | key prefix 2..58 | FIXED | `--key-prefix` 2..58 in the tool header |
| O-28 | 28 | `LabDisabledController` | 404 for every method with lab mode off | FIXED | section 5.11 |
| O-29 | 29 | `LabController`, `AccountController` | empty `isolation`, `limit`, `variant` is 400 | FIXED | `Ids.optionalInt`, explicit `variantText` handling, `parse` |
| O-30 | 30 | `Ids` and controllers | `amountMinor` bound as `Object`; only Integer or Long | FIXED | `Ids.transferCommand` lines 53-59; relies on Jackson 3 number types (O-57) |
| O-31 | 31 | `AdminController` | authentication before parameter validation | FIXED | `auth.require` is the first statement and numbers arrive as text |
| O-32 | 32 | audit and fixture engines, services | persistence match case-insensitive; `@DependsOn("engineConfig")` | FIXED | `@ConditionalOnExpression ... equalsIgnoreCase('mongo')` and the four `@DependsOn` |
| O-33 | 33 | `TransferService` | default strategy checked against the adapter at startup | FIXED | constructor lines 50-54 |
| O-34 | 34 | `PocketBankProperties` | `toString` must not leak the admin token | FIXED | `Admin[token=***]` |
| O-35 | 35 | `SecureDefaultsTest` | overrides as command-line arguments, with the test schema | FIXED | read at test-name level only; taken from the brief |
| O-36 | 36 | `run-scenario.sh` | `all` starts the right mode, reports SKIPPED separately | FIXED | `mode_of`, `prepare_app`, `LAST_SKIPPED` |
| O-37 | 37 | `init-replset.js` | error object inspected so the `rs.initiate` branch is reachable | FIXED | catch builds a status object with `code` and `codeName`; UNVERIFIED on mongosh |
| O-38 | 38 | `db.sh mongo` | loads the PostgreSQL passwords for compose interpolation | FIXED | `load_db_passwords_for_teardown` before the Mongo branch |
| O-39 | 39 | `lib.sh` `dc_exec_psql`, `db-up.sh` | login check through the service name `db` | FIXED | `-h db`; UNVERIFIED (C-02) |
| O-40 | 40 | S03-10 | lock-wait regex matches only `waiting_sessions=N` (N above 0) or `blocking_pids` | FIXED | `^waiting_sessions=[1-9]` and `^blocking_pids=[0-9]` at line 125 |
| O-41 | 41 | S03-03, 06, 10, 11, 12 | `restart_app` in a subshell | FIXED | stated in the `lib.sh` comment (`if ( restart_app ); then`) |
| O-42 | 42 | `lib.sh` | `reconcile_state` prints true, false or unavailable | FIXED | function at lines 800-826 |
| O-43 | 43 | `db/mongo/*`, `db.sh mongo` | Mongo password never on argv | FIXED | `process.env.MONGO_INITDB_ROOT_PASSWORD` in the JavaScript; UNVERIFIED (C-13) |
| O-44 | 44 | `IsolationProbe` | shutdown before closing connections; id order | FIXED | `WorkerStop` resource; probe transfer in id order |
| O-45 | 45 | `ApiExceptionHandler`, Mongo engine | Mongo timeouts become 503 `db_busy` | FIXED | `MongoUnavailableException` and `handleMongoUnavailable` |
| O-46 | 46 | `MongoTransferEngine` | replay of an incomplete key is a retryable error | FIXED | `RetryableTransferException` "earlier attempt ... is incomplete" (kind MONGO_TRANSIENT assumed, line near 415) |
| O-47 | 47 | `MongoConfig` | credential built explicitly; `auth-source` property | FIXED | section 5.10 |
| O-48 | 48 | `Cli` | `--key=value` forms do not echo the text | FIXED | message names the option only |
| O-49 | 49 | `TransferContractTest` | 40-60 thread tests tolerate 503 `db_busy` | FIXED | tests 25, 35 to 37 |
| O-50 | 50 | `ApiExceptionHandler`, brief section 4 | lock timeout is retried, then 503 `try_again`; `db_busy` only for connection failures or an escaped lock failure | OPEN | code agrees (`handleRetryExhausted`, `handleLockFailure`); the first brief text said `db_busy` |
| O-51 | 51 | `MongoTransferEngine` | one counter document is a global write-conflict hot spot | OPEN | `insertLedger`: `$inc seq` by 2 inside every transaction |
| O-52 | 52 | Mongo OPTIMISTIC | WriteConflict is `mongoTransient`; `versionConflicts` stays 0 | OPEN | `translate` and `versionedWrite` |
| O-53 | 53 | Mongo non-transactional | isolation `NONE`; only CONDITIONAL_UPDATE; replay after partial failure is 503 `try_again` | OPEN | `result(..., "NONE")`; the constraint in `transfer` |
| O-54 | 54 | S03-06, 10, 11 | no PostgreSQL deadlock log line collected, 504 not forced, no statement counts | OPEN | see also O-68 |
| O-55 | 55 | `db.sh mongo`, health check | at most one JavaScript string; root password from the container environment | OPEN | confirmed |
| O-56 | 56 | tests | `TransferToolsTest` not written; 161 declared; 117 + contract 43 executed once per adapter | OPEN | the recount gives 161 = 118 (13 non-contract classes incl. Mongo's 1) + 43; the brief's "117" excludes the Mongo class's one test |
| O-57 | 57 | Jackson 3 | strict `amountMinor` and compact JSON rely on Jackson 3 defaults | OPEN | tests 19 and the `"replayed":false` matches depend on them (C-01, C-04) |
| O-58 | 58 | `JpaTransferEngine` | `UPDATE ... RETURNING` through `getResultList()` and an `Instant` parameter UNVERIFIED; fallback `Session.doReturningWork` | OPEN | `debit` and `credit` (lines 274-300) |
| O-59 | 59 | whole project | exactly one `PlatformTransactionManager` assumed, the `JpaTransactionManager` | OPEN | the JDBC engines inject `PlatformTransactionManager` by type (C-05) |
| O-60 | 60 | `lib.sh` | `stat` shadows `/usr/bin/stat`; `idem_key` deterministic per process | OPEN | confirmed (lines 726-730, 828) |
| O-61 | 61 | `compose.yaml`, `lib.sh` `dc()` | Compose interpolates `:?` variables of inactive profiles | OPEN | `_ensure_mongo_variables` placeholder (C-13) |
| O-62 | 62 | `compose.yaml`, `start.sh` | secrets visible through `docker inspect` and `ps eww` to the same OS user | OPEN | confirmed (C-17) |
| O-63 | 63 | `/lab/isolation-probe` | each non-repeatable-read run adds a 1-unit transfer ACC-B to ACC-A | OPEN | `commitSmallTransfer`; reconciliation stays ok |
| O-64 | 64 | `LoadGenerator` | closed-model latency from the actual send time; timeouts censored; keys need a run-unique token | OPEN | Javadoc of the tool |
| O-65 | 65 | `LabController.isolationProbe` | refuses only mongo, so the probe runs under jpa too (brief item 15 says JDBC only) | OPEN | confirmed (lines 121-123); S03-08 still requires jdbc |
| O-66 | 66 | `JpaTransferEngine` | any 23505 treated as a possible idempotency race, JDBC matches the constraint name | OPEN | confirmed (`hasSqlState(e, "23505")`); Mongo's `isDuplicateKey` (code 11000) is equally unspecific |
| O-67 | 67 | `JdbcTransferEngine.debitFirst` | with ID order and `from > to` the credit runs before the guarded debit, so a refused transfer holds both locks before it rolls back | OPEN | confirmed (lines 156-163) |
| O-68 | 68 | `compose.yaml`, S03-11 | `pg_stat_statements` not installed | OPEN | `compose.yaml` has no `shared_preload_libraries`; `10-roles-and-schemas.sh` creates no extension |
| O-69 | 69 | `/audit/reconciliation` | cannot detect a ledger line on the wrong account, a wrong `balance_after_minor` or a changed `opening_minor` | OPEN | `RECON_UNPAIRED` checks direction, amount and count only; `db.sh invariants` INV-PAIRED also compares `account_id` with `from_account` and `to_account` (lines 131-137) |
| O-70 | 70 | `MongoDocs.num` | accepts any `Number`, truncates silently | OPEN | confirmed (lines 28-34) |
| O-71 | 71 | `scenarios/S03-04.sh` | 30 requests through a pool of 10 with a 1 s connection timeout could flake the exact counts; concurrency is now 10 (equal to the pool) with still 30 transfers | FIXED | confirmed by the scenario title and the `TransferClient --transfers 30 --concurrency 10` command (lines 13-14, 66) |
| O-72 | 72 | `start.sh` line 102, `EngineConfig` 65-66 | `--max-attempts` 1..50 versus the application's 1..20 | OPEN | confirmed; 21..50 pass the script and stop the JVM |
| O-73 | 73 | `db-up.sh` line 8, `compose.yaml` line 7, `start.sh` line 30 | "per run" credentials live until `reset.sh --yes`; only the admin token is regenerated per start | OPEN | confirmed (`ensure_secret_file` generates only when the file is missing) |
| O-74 | 74 | `LabController` lines 38, 90 | `gapMs` up to 2000 ms holds locks and a connection for 2 s per request | OPEN | confirmed; no admission limit |
| O-75 | 75 | `jfr.sh` lines 13-15 and 52 | `jfr.sh start` uses `settings=profile`: the environment event writes the token and passwords into the `.jfr` file (Medium) | FIXED | confirmed, then fixed after this document was written: both `start.sh --jfr` and `jfr.sh start` now pass `jdk.InitialEnvironmentVariable#enabled=false` (UNVERIFIED syntax, C-17 and C-20); static, not executed |
| O-76 | 76 | `db.sh` lines 110-113 and 215-217 | two definitions of `waiting_sessions=` (`activity` versus `locks`) | OPEN | confirmed |
| O-77 | 77 | `jfr.sh locks` | counts JVM monitor events, not PostgreSQL row-lock waits | OPEN | confirmed |
| O-78 | 78 | `S03-12.sh` line 110 | `I_RECON` printed but not asserted | OPEN | not re-read (scenario body); taken from 17 |
| O-79 | 79 | `S03-02.sh` lines 90-93, `TransferContractTest` lines 441 and 549 | S03-02 (20 client threads against a pool of 10) counted a 503 `db_busy` as `other` and failed the tally assertion while the Java tests tolerate it | FIXED | fixed after this document was written: `--concurrency 10` (the pool size), like S03-04 (O-71); static, not executed |

### 13.1 New observations (not in the brief; to be appended to 17 section 8)

| O | Where | Summary | Severity | Check |
|---|---|---|---|---|
| O-80 | `MongoTransferEngine` lines 106-110 (`TransactionOptions.builder()` with `maxCommitTime`) | the "transaction timeout 5 s" of [07-CONFIGURATION.md](07-CONFIGURATION.md) bounds only the COMMIT of a MongoDB transaction (`maxCommitTime`); operations inside the transaction are bounded by driver and server defaults (server transaction lifetime limit, UNVERIFIED), so the Mongo adapter has no equivalent of Spring's per-attempt `setTimeout` | Low (Mongo variant UNVERIFIED) | C-14 |
| O-81 | `db/schema.sql` lines 24-33 | no index on `transfers(from_account)` or `transfers(to_account)`: a delete or key update of an `accounts` row would scan `transfers` for the foreign-key check; never triggered here because the fixture reset truncates `transfers` first, but a "close account" feature (out of scope, item 19) would hit it | Low | none |
| O-82 | `FixtureService.seedIfEmpty` (`@EventListener(ApplicationReadyEvent)`), `lib.sh` `wait_ready` | `/actuator/health` can answer UP once Tomcat is listening, possibly before the `ApplicationReadyEvent` listener has seeded an EMPTY database; `start.sh` reports ready, and a request in that window sees no accounts (404 `unknown_account`, or `health.sh` UNHEALTHY once). Scenarios reset the fixture first, so only a first manual request on a brand-new volume could notice. UNVERIFIED ordering | Low | C-15 |
| O-83 | `IsolationProbe` lines 380 and 441-452, `LabController` | the probe returns error codes outside the documented list: `probe_needs_pool` (400, pool maximum below 3) and `probe_failed` (500); they appear in the exception table of section 8 but not in the brief's section 4 error list; documents that list "all error codes" must add them | Low | none |

Documentation-versus-code differences found while writing (not defects): `/lab/isolation-probe` runs under jpa as well as jdbc (O-65); `start.sh --pool 1` and `--pool 2` start normally and only the probe refuses (400 `probe_needs_pool`);
`compose.yaml` sets `log_lock_waits=on` which the brief's text does not mention; `application.properties` also sets `spring.sql.init.*` and the actuator limits; the retry Javadoc of `TransferService` now states the cumulative backoff (150 ms with the defaults).

---

## 14. Extension recipes and reading order

1. **Add a persistence adapter**: implement `TransferEngine`, `AuditEngine`, `FixtureEngine` (conditional on `pocketbank.persistence`), add the name to `EngineConfig.PERSISTENCE` and to `start.sh --persistence`, run the 43 contract tests through a new subclass of `TransferContractTest`.
2. **Add a strategy**: add the enum value, implement it in each engine (or leave it out of `supportedStrategies()`), extend `JdbcTransferEngine.attempt`'s switch, the `start.sh` validation and `S03-07`; keep the rule "the second write never runs after a 0-row first write".
3. **Add a retryable condition**: extend `RetryableTransferException.Kind`, `TransferMetrics.retryable`, `SqlStates.fromState` (or the adapter's `translate`) and the `/admin/stats` Snapshot (the field order is contract).
4. **Add an error code**: add the handler to `ApiExceptionHandler`, extend `ApiErrorShapeTest`, and the table in section 8.
5. **Tune a timeout**: change the property (see [07-CONFIGURATION.md](07-CONFIGURATION.md)), keep the nesting `deadlock_timeout` < `lock_timeout` < `statement_timeout` = transaction timeout, re-run S03-06 and S03-10.
6. **Reading order for a review**: section 5.5 and 5.6, then 4.2 and 4.3, then the tests 25 to 27 and section 12.5, then the lock table (7.1), then the observations O-65 and later.

Related documents: [05-NOTES.md](05-NOTES.md) (formulas and mental models), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md),
[17-VERIFICATION.md](17-VERIFICATION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), the foundation notes [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) and
[../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).
