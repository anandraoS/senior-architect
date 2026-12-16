> **Shared local PostgreSQL 16** — Use `bash scripts/db-up.sh`. Week 02 hosts `phonerush` at `127.0.0.1:20202`.
> Each week uses its own schemas and login. Start Week 02 first when using sparse clones on a new machine.
> Older standalone database ports and volume instructions below are superseded. Stop the shared server only after all apps stop.
> Weeks 02 and 03 reset only their own PostgreSQL schemas. Week 03 MongoDB data is retained.
> JDBC tests in Weeks 06 and 08 can erase their own lab data.

# Week 03 - PocketBank: a money-transfer and ledger laboratory on a real PostgreSQL (with an optional MongoDB variant)

Verified locally on Apple Silicon with Java 21, PostgreSQL 16, and a MongoDB 7 replica set. All 247 Maven tests passed
with `bash scripts/test.sh --mongo`, including 44 MongoDB tests. All 12 lab scenarios passed with no skips.
Some sections retain the original predictions and estimates.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/`
([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md),
[LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md),
[TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 03 scenario map is
[SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). Previous week: [Week 02 PhoneRush](../week-02/README.md).

## 1. The business story (fictional)

PocketBank is an invented retail bank. Account holders move money between accounts; an auditor reads the ledger and checks that
the books balance; there is no external banking system and every rupee is simulated. The fixture is two accounts: `ACC-A`
("Asha Rao") and `ACC-B` ("Bala Iyer"), each holding INR 10,000.00, stored as the integer `1000000` minor units (paise). The
standard transfer is INR 500.00 = `50000` minor units. Across both accounts the money in the bank is INR 20,000.00 =
`2000000` minor units, and that total never changes, however many transfers run, in whatever order, with whatever failures.

The business promise is simple and unforgiving: **money leaves one account and arrives in the other exactly once, never
partially, never twice, never below zero, and the auditor can prove it from the ledger.** A customer whose phone retries a
"pay" tap after a dropped connection must not be charged twice. A crash between the debit and the credit must leave no trace.

The rest of the week is the engineering underneath: what a database does when two transactions want the same rows, why a
read-modify-write loses money, what the four isolation levels PostgreSQL offers really give you, how two opposite transfers
deadlock and how a global lock order and a bounded retry remove the problem, why a hot account is a throughput ceiling, why an
unindexed statement query wastes connection time, and what changes when the same transfer is written with an ORM or against a
document database.

| Symptom the business would notice | Planted cause (or property) in the lab | What the lab teaches |
|---|---|---|
| "Total money in the bank changed" | The flawed baseline `UNSAFE_READ_MODIFY_WRITE` reads balances, decides in Java and writes absolute values (lost update) at READ COMMITTED | Read-modify-write races, the atomic conditional `UPDATE`, why CHECK constraints do not save you, `INV-TOTAL` and `INV-LEDGER` |
| "A customer was charged twice" | A retry after a lost response, or two concurrent identical requests | `Idempotency-Key` with a unique constraint as the final arbiter (`INV-ONCE`), replay with `200 replayed:true` |
| "Half a transfer happened" | A failure injected between the debit, the credit and the ledger inserts (`failAt`) | Atomicity, rollback of both legs, `INV-PAIRED` |
| "Random failures under load between the same two customers" | Opposite-direction transfers lock rows in opposite order (`lockOrder=REQUEST`) | Deadlock, `deadlock_timeout`, victim SQLSTATE 40P01, ordered locks, bounded retry with full jitter |
| "We see odd numbers in reports while payments run" | READ COMMITTED lets a transaction read the same row twice and get two answers | MVCC snapshots, non-repeatable read, REPEATABLE READ and SERIALIZABLE, write skew, SQLSTATE 40001 |
| "The popular account is slow and the others are fine" | One merchant-like account serialises every transfer on one row lock; optimistic locking turns it into a retry storm | Hot-row ceiling `1 / lock hold time`, optimistic versus pessimistic versus conditional update |
| "My statement page is slow and the database is busy" | An unindexed `WHERE account_id = ? ORDER BY id DESC LIMIT 20` | `EXPLAIN (ANALYZE, BUFFERS)`, Seq Scan versus Index Scan, connection hold time |
| "One slow payment froze its neighbours" | A transfer that sleeps while holding two row locks (`gapMs`) and a tiny pool | Lock waits, `lock_timeout`, `statement_timeout`, Little's Law for the pool, `503 try_again` / `503 db_busy` / `504 deadline_exceeded` |
| "The ORM version behaves differently" | The same contract written with JPA/Hibernate (`@Version`, `PESSIMISTIC_WRITE`, native guarded `UPDATE`) | JDBC versus JPA: what the abstraction hides |
| "Our document database lost half a transfer" | The MongoDB variant with `transactional=false` and `failAt=AFTER_DEBIT` (UNVERIFIED) | A replica set is required for multi-document transactions; the comparison is about transaction scope, retry behaviour and modelling cost, not about MongoDB lacking ACID |

Everything is simulated: money is an integer count of paise, names are invented, and no external system is called.

## 2. Architecture summary

One Spring Boot 4.0.0 (pinned, UNVERIFIED) application on Java 21, Spring MVC on platform threads, talking to a PostgreSQL 16
container started by Docker Compose. The write path of a transfer is a port (`TransferEngine`) with three adapters chosen at
start: `jdbc` (primary, `JdbcClient` plus `TransactionTemplate`), `jpa` (comparison, plain `EntityManager`) and `mongo`
(comparison, `mongodb-driver-sync`, UNVERIFIED). The retry policy lives in one service shared by every adapter. Everything is
bound to `127.0.0.1`: application 20301, PostgreSQL 20302, MongoDB 20303 (Compose profile `mongo`, optional). Only one
application instance runs at a time.

```mermaid
flowchart LR
    CL["Account holder client (curl, TransferClient, LoadGenerator)"] -->|"HTTP"| F["RequestContextFilter: request id"]
    AD["Administrator (curl with X-Admin-Token)"] -->|"HTTP"| ADM["AdminController and AdminAuth"]
    F --> C["Controllers: Transfer, Account, Audit"]
    C --> TS["TransferService: validation result, bounded retry with full jitter, counters"]
    C --> AS["AuditService (reads, reconciliation)"]
    TS --> PORT["TransferEngine port: ONE attempt in ONE transaction"]
    PORT --> J["jdbc adapter (primary)"]
    PORT --> P["jpa adapter (comparison)"]
    PORT --> M["mongo adapter (comparison, UNVERIFIED)"]
    AS --> AE["AuditEngine: plain SQL for jdbc and jpa, own engine for mongo"]
    ADM --> FX["FixtureService and TransferMetrics"]
    J --> POOL["HikariCP pool (10 connections, 1000 ms connection timeout)"]
    P --> POOL
    AE --> POOL
    POOL --> DB[("PostgreSQL 16 in Docker Compose: schemas pocketbank and pocketbank_test, deadlock_timeout 500 ms")]
    M --> MG[("MongoDB 7 single-node replica set rs0 (SIMULATED, Compose profile mongo, UNVERIFIED)")]
    L["Lab endpoints /lab/* (only with pocketbank.lab.enabled=true)"] --> TS
    O["Operator tools: db.sh, scenarios, jcmd, jfr"] -.->|"observe"| DB
```

The design ideas the week hangs on:

1. **The database decides, in one statement.** The default transfer runs two guarded `UPDATE`s inside one transaction,
   `UPDATE accounts SET balance_minor = balance_minor - :a ... WHERE id = :from AND balance_minor >= :a` for the debit and a
   relative `UPDATE` for the credit, always on the smaller account id first. The funds check and the debit are ONE statement,
   so no balance below zero can exist even for a moment (ADR-005).
2. **The ledger is the source of truth; the balance is a projection.** Every transfer inserts one `transfers` row and two
   immutable `ledger_entries` (DEBIT then CREDIT) in the same transaction as the balance updates. A trigger rejects `UPDATE`
   and `DELETE` of ledger rows (a guard, not an audit-grade control: `TRUNCATE` is not blocked). The auditor's endpoint
   recomputes every balance from the ledger and reports the six invariants' evidence (ADR-004, ADR-012).
3. **Idempotency is a constraint, not a hope.** `transfers.idempotency_key` is `UNIQUE`; a known key with the same
   from/to/amount replays the original result with `200 replayed:true`; the same key with other values is `422
   idempotency_key_reused`; a concurrent duplicate that loses the race re-reads the key in a fresh transaction and ends as a
   replay, never as an error (ADR-009).
4. **One retry policy, bounded.** Only a retryable failure (serialization 40001, deadlock 40P01, lock timeout 55P03, stale
   version, MongoDB transient error) is retried: at most 5 attempts, full-jitter backoff `random(0, min(200, 10 x 2^(n-1)))`
   ms; then `503 try_again` with `Retry-After: 1` and the money did NOT move (ADR-007, ADR-008).
5. **Every wait is bounded.** Hikari connection timeout 1000 ms (`503 db_busy`), `lock_timeout` 3 s (55P03, retried),
   `statement_timeout` 5 s (57014, `504 deadline_exceeded`), transaction timeout 5 s per attempt, deadlock detection after
   `deadlock_timeout=500ms` in Compose.
6. **A flaw and its fix side by side.** `UNSAFE_READ_MODIFY_WRITE` and `LockOrder.REQUEST` are intentional flawed lab options.
   They exist only with `pocketbank.lab.enabled=true`; as defaults they make the application refuse to start otherwise
   (`EngineConfig`).
7. **Several strategies, one contract.** `CONDITIONAL_UPDATE` (default), `PESSIMISTIC` (`SELECT ... FOR UPDATE` in id order),
   `OPTIMISTIC` (version-checked writes, a stale version is a retryable conflict) and the flawed baseline, all selectable per
   request on `/lab/transfers`, with `READ_COMMITTED` (default), `REPEATABLE_READ` or `SERIALIZABLE` isolation.
8. **The same contract in three persistence styles.** One abstract contract test of 43 tests runs against the JDBC adapter and
   the JPA adapter, and (opt-in, UNVERIFIED) against the MongoDB adapter (ADR-010, ADR-011).

Full detail: [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md); concepts: [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md).

## 3. Endpoints

| Method and path | Purpose | Notes |
|---|---|---|
| `GET /accounts` | All accounts ordered by id: `id`, `holder`, `currency`, `balanceMinor`, `version` | Plain read, no row locks |
| `GET /accounts/{id}` | One account | 404 `unknown_account`; 400 `invalid_request` for a bad id (`[A-Za-z0-9-]{1,32}`) |
| `GET /accounts/{id}/ledger?limit=20` | Ledger lines of the account, newest first | `limit` 1..200; an empty or non-numeric `limit` is 400, never silently the default |
| `POST /transfers` | Move money; header `Idempotency-Key` (8-64 chars `[A-Za-z0-9_-]`), body `{"from":"ACC-A","to":"ACC-B","amountMinor":50000}` | 201 new, 200 replay; `amountMinor` 1..100000000, only a true JSON integer |
| `GET /audit/reconciliation` | Auditor: `ok`, `totalBalanceMinor`, `totalOpeningMinor`, `totalOk`, `ledgerEntries`, `unpairedTransfers`, per-account `creditsMinor`, `debitsMinor`, `expectedMinor`, `ok` | One read-only REPEATABLE READ snapshot, so a concurrent transfer cannot fake a mismatch |
| `POST /admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK` | Reset the fixture of THIS schema (or Mongo database): ledger and transfers truncated, `ACC-A`, `ACC-B`, `ACC-C`... upserted (2..20 accounts, balance 0..100000000), accounts beyond the count deleted | `X-Admin-Token`; 400 without the exact `confirm` or out of range; 401 wrong token; 503 `admin_disabled` while no token is configured |
| `GET /admin/stats` | `persistence`, pool gauges (`active`, `idle`, `pending`, `total`, `max`) and the transfer counters (`attempts`, `committed`, `replayed`, `retries`, `insufficientFunds`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`, `injectedFailures`) | Token |
| `POST /admin/stats/reset` | Zero the transfer counters (not the database) | Token |
| `POST /lab/transfers` | `/transfers` plus optional `strategy`, `isolation`, `lockOrder`, `gapMs` (0..2000), `failAt`, `transactional` | Lab mode only; extra answers 500 `injected_failure`, 400 `unsupported_option` |
| `GET /lab/isolation-probe?scenario=non-repeatable-read\|write-skew&isolation=...` | Two threads, two connections, barriers; reports whether the anomaly was observed | Lab mode; PostgreSQL adapters only (400 `unsupported_option` on mongo); needs `pool.max` of at least 3 (400 `probe_needs_pool`) |
| `GET /lab/statement?account=PL-0007&variant=indexed\|unindexed&limit=20` | The statement query against the plan-lab tables | Lab mode; 404 `plan_lab_not_seeded` until `scripts/seed-plan-lab.sh` ran |
| `GET /lab/persistence` | Active adapter, supported strategies, `supportsNonTransactional` | Lab mode |
| `GET /actuator/health`, `/actuator/metrics` | Health and metrics | Nothing else is exposed |

Every failure body has the same shape: `{"status":422,"error":"insufficient_funds","message":"..."}`. Optional request header
`X-Request-Id` (1-64 chars `[A-Za-z0-9_-]`, otherwise a UUID is generated); it is echoed in the response.

| Status and code | When |
|---|---|
| 400 `invalid_request` | Missing header or body, same source and target, amount outside 1..100000000 or not an integer, bad ids, any framework 400 (unreadable JSON, type mismatch) |
| 400 `unsupported_option` | Lab: a strategy or `transactional=false` the active adapter cannot do; the isolation probe on mongo |
| 401 `unauthorized`, 503 `admin_disabled` | Admin endpoints with a wrong or missing token, or while no token is configured |
| 404 `unknown_account` | Source or target does not exist (never a 500) |
| 404 `not_found` | Unknown path, and every `/lab/**` path (any method) while lab mode is off |
| 422 `insufficient_funds` | The source cannot cover the amount; nothing was written |
| 422 `idempotency_key_reused` | The key is bound to a different from/to/amount |
| 500 `injected_failure` | Lab: `failAt` fired; every leg rolled back |
| 503 `try_again` + `Retry-After: 1` | Retry attempts exhausted; the money did NOT move; the same key may be retried |
| 503 `db_busy` + `Retry-After: 1` | No pooled connection within 1000 ms, or the MongoDB server is unreachable, or a lock failure that escaped the retry loop |
| 504 `deadline_exceeded` | Statement timeout (57014) or transaction timeout |

## 4. Prerequisites

Target machine: Apple Silicon MacBook Air (M1, 16 GB RAM, 256 GB SSD), macOS, system bash 3.2, Docker Desktop. The step-by-step
installation, Docker Desktop settings and verification is [docs/02-SETUP.md](docs/02-SETUP.md).

| Tool | Version | Purpose | Check |
|---|---|---|---|
| Java JDK | 21 (LTS), already installed | Build and run; supplies `jcmd` and `jfr` | `java -version` |
| Maven | 3.9.x, already installed | Build, test | `mvn -v` |
| curl | any recent | Requests and scripted assertions | `curl --version` |
| bash | 3.2 or newer | All scripts (bash 3.2 compatible) | `bash --version` |
| Docker Desktop with Compose v2 | a current release (UNVERIFIED which) | Runs PostgreSQL 16 (and, optionally, MongoDB 7) | `docker version`, `docker compose version` |
| `jcmd`, `jfr` | from the same JDK 21 | Thread dumps and JFR | `jcmd -h`, `jfr help` |
| `psql` and `mongosh` on the host | not needed | `scripts/db.sh psql` and `db.sh mongo` run them inside the containers | optional |

Resources (ESTIMATE, not measured): the PostgreSQL container is capped at 512 MiB (`mem_limit: 512m`, `shm_size: 128m`); the
optional MongoDB container at 1 GiB; the application JVM uses a 512 MiB heap by default. Give Docker Desktop about 4 GiB (about
6 GiB when you also start the MongoDB profile). Allow a few hundred MiB of disk for the images, the data volumes, `.run/` and the
first Maven download.

## 5. Quick start

All commands run from the `week-03` folder. The parent folder name contains a space, so quote the path; replace the
placeholder with the place where you copied the repository.

```bash
cd "/path/to/senior -architect/senior-architect/week-03"
```

Docker Desktop must be running first. Every script addresses Docker only with `-p pocketbank-w03` or the container names
`pocketbank-w03-db` and `pocketbank-w03-mongo`; nothing here prunes, stops or removes anything else.

### 5.1 Check the tools

```bash
java -version
mvn -v
docker version
docker compose version
curl --version
jcmd -h
jfr help
```

Predicted: `java -version` reports `21.x`; `mvn -v` shows Maven 3.9.x running on Java 21; `docker compose version` prints a
Compose v2 version. The scripts never read or set `JAVA_HOME`; they require `java` on `PATH` to be version 21.

### 5.2 Start the database

```bash
bash scripts/db-up.sh
```

Predicted output on the very first run (PREDICTED; the two passwords are generated, never printed):

```text
[pocketbank] generated db-admin-password (mode 600; never printed)
[pocketbank] generated db-app-password (mode 600; never printed)
[pocketbank] starting the database: docker compose -p pocketbank-w03 up -d db
[pocketbank] database ready: 127.0.0.1:20302 database pocketbank (container pocketbank-w03-db, schemas pocketbank, pocketbank_test)
```

The first run pulls `postgres:16` (needs internet), creates the volume `pocketbank-w03-pgdata`, runs
`db/init/10-roles-and-schemas.sh` once (roles `pocketbank_admin` and `pocketbank_app`, schemas `pocketbank` and
`pocketbank_test`), starts the server with `deadlock_timeout=500ms`, `max_connections=100` and `log_lock_waits=on`, waits for the
health check and proves that the application role can log in with its password. Rerunning is harmless. `start.sh` and
`test.sh` call this script themselves.

### 5.3 Run the tests (needs the database, not a running application)

```bash
bash scripts/test.sh
```

The first run needs internet access so Maven can download the pinned dependencies. Expected tail (PREDICTED, not measured):

```text
[INFO] Tests run: 203, Failures: 0, Errors: 0, Skipped: <the MongoDB class, see below>
[INFO] BUILD SUCCESS
maven_exit_status=0
```

Predicted counts (recounted by reading the sources): 161 declared `@Test` methods in 14 classes that declare tests:
`SchemaConstraintsTest` 16, `TransferContractTest` (abstract) 43, `MongoTransferContractTest` 1, `UnsafeAndIsolationTest` 13,
`DeadlockAndRetryTest` 10, `RetryExhaustionTest` 3, `ReconciliationTest` 8, `AdminApiTest` 12, `AdminDisabledApiTest` 4,
`SecureDefaultsTest` 9, `LabEndpointsTest` 9, `ApiErrorShapeTest` 9, `RetryPolicyTest` 10, `SqlStatesTest` 14.
`JdbcTransferContractTest` and `JpaTransferContractTest` declare none and each runs the 43 inherited contract tests, so without
MongoDB the executions are 117 + 43 + 43 = 203 (PREDICTED). `MongoTransferContractTest` runs the same 43 plus its own 1 and is
SKIPPED, never counted as passed, unless `POCKETBANK_TEST_MONGO_PASSWORD` is set (`bash scripts/test.sh --mongo`, UNVERIFIED);
with MongoDB the executions are 247. How Surefire counts a class that JUnit skips as a whole is UNVERIFIED (verify on the Mac).
If the totals differ, that is check C-15 in [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md). An unreachable database makes the
tests FAIL loudly, never skip. Output is also saved under `.run/results/`.

### 5.4 Start the application

```bash
bash scripts/start.sh
```

Predicted output (the build line appears only when `target/pocketbank.jar` is missing or stale; whitespace and the process id
will differ; the exact wording of the build lines is UNVERIFIED):

```text
[pocketbank] effective persistence       = jdbc  (source: application default, application.properties)
[pocketbank] effective lab endpoints     = false  (source: application default, application.properties)
[pocketbank] effective default strategy  = CONDITIONAL_UPDATE  (source: application default, application.properties)
[pocketbank] effective default isolation = READ_COMMITTED  (source: application default, application.properties)
[pocketbank] effective default lockorder = ID  (source: application default, application.properties)
[pocketbank] effective retry attempts    = 5  (source: application default, application.properties)
[pocketbank] effective hikari pool size  = 10  (source: application default, application.properties)
[pocketbank] effective heap            = 512m  (source: script default)
[pocketbank] effective port            = 20301  (source: script default)
[pocketbank] ignored inherited variables: none
[pocketbank] ready: http://127.0.0.1:20301  (pid 12345, log .run/logs/pocketbank.log)
[pocketbank] admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)
```

A random admin token is generated for every start into `.run/admin-token` and handed to the JVM only through the environment
variable `PB_ADMIN_TOKEN`; the database password reaches it only through `PB_DB_PASSWORD`. Neither is on a command line and
neither is printed. Other start modes (all flags in [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md)):

```bash
bash scripts/start.sh --lab
bash scripts/start.sh --persistence jpa --lab
bash scripts/start.sh --lab --pool 3
```

```bash
bash scripts/health.sh
```

Predicted: `base_url=http://127.0.0.1:20301`, `database_container=true`, `health=UP`, then sample responses of `/accounts`,
`/audit/reconciliation` (`"ok":true`) and `/admin/stats`, and the final line `HEALTHY`.

### 5.5 Seed the fixture

The application seeds the fixture at startup only when the `accounts` table is empty, so a restart never resets balances. To
reset on purpose:

```bash
bash scripts/seed.sh
```

Predicted:

```text
seed_url=http://127.0.0.1:20301
seed_accounts=2
seed_balance_minor=1000000
seed_total_minor=2000000
{"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}
```

The call is `POST /admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK`; it truncates the ledger and the
transfers of this schema (`pocketbank`) only. The token is read from `.run/admin-token` and sent through curl's stdin
configuration. More accounts for contention comparisons: `bash scripts/seed.sh --accounts 10 --balance 1000000`.

### 5.6 The first transfer, by hand

Idempotency key and amounts are arbitrary (the key must be 8-64 characters of `[A-Za-z0-9_-]`):

```bash
curl -s -i -X POST -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-key-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}' "http://127.0.0.1:20301/transfers"
curl -s -i -X POST -H 'Content-Type: application/json' -H 'Idempotency-Key: demo-key-0001' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}' "http://127.0.0.1:20301/transfers"
curl -s "http://127.0.0.1:20301/accounts/ACC-A/ledger"
curl -s "http://127.0.0.1:20301/audit/reconciliation"
```

Predicted: the first call is HTTP 201 with a body like
`{"transferId":"<uuid>","from":"ACC-A","to":"ACC-B","amountMinor":50000,"fromBalanceMinor":950000,"toBalanceMinor":1050000,"replayed":false,"attempts":1}`
(key order UNVERIFIED, Jackson 3); the identical second call is HTTP 200 with the same `transferId` and `"replayed":true`; the
ledger of `ACC-A` holds one `DEBIT` of 50000 with `balanceAfterMinor` 950000; the reconciliation answers
`{"ok":true,"totalBalanceMinor":2000000,"totalOpeningMinor":2000000,"totalOk":true,"ledgerEntries":2,"unpairedTransfers":0,"accounts":[...]}`.
A third call with the same key and another amount is `422 idempotency_key_reused`; an amount above the balance with a new key is
`422 insufficient_funds` and changes nothing.

### 5.7 Ask the database itself

```bash
bash scripts/db.sh invariants
```

Predicted: one `PASS` line per invariant check (`INV-TOTAL`, `INV-LEDGER`, `INV-PAIRED`, `INV-NONNEG`) and the keys
`schema=pocketbank`, `inv_total_ok=true`, `inv_ledger_ok=true`, `inv_paired_ok=true`, `inv_nonneg_ok=true`; the exit status is
non-zero when a check fails. The invariants are computed with SQL, independently of the application's own reconciliation
endpoint.

### 5.8 Stop

```bash
bash scripts/stop.sh
```

Predicted: the application is stopped (SIGTERM, a bounded wait of 25 seconds, then SIGKILL, only for the pid recorded in
`.run/pocketbank.pid` after confirming the process is `pocketbank.jar`; never `pkill`). The database container keeps running and
keeps its data. To stop the containers too: `bash scripts/stop.sh --with-db` (data is kept in the volumes).

## 6. Scenarios

Twelve scripted scenarios. A scenario exits 0 for PASS and non-zero for FAIL and prints a final line
`scenario_result=PASS|FAIL assertions=N failed=M`; S03-12 prints `scenario_result=SKIPPED assertions=0 failed=0` when the MongoDB
container is not running. A PASS means the scripted assertions (correctness and safety properties) held on that run on that
machine; it is never a performance claim, and no counter or timing is asserted where it depends on scheduling.

```bash
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S03-01
bash scripts/run-scenario.sh all
```

| ID | Title (from the scenario script header) | Needs |
|---|---|---|
| S03-01 | Healthy transfer - INR 500.00 from Asha to Bala, ledger, idempotent replay, reconciliation | database, app (default mode; lab mode is fine) |
| S03-02 | 200 concurrent mixed transfers preserve the total (default strategy) | database, app, `TransferClient` |
| S03-03 | Lost update baseline - read-modify-write at READ COMMITTED versus REPEATABLE READ, SERIALIZABLE and the corrected default | restarts the app itself in lab mode |
| S03-04 | Insufficient funds - 30 concurrent transfers of 50000 from an account holding 100000 | database, app |
| S03-05 | Injected failure rolls back both legs - AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER | lab mode |
| S03-06 | Opposite lock order - deadlock detected and retried; the same pair with ordered locks never deadlocks | restarts the app itself (lab mode), about 2 to 4 minutes (ESTIMATE) |
| S03-07 | Locking strategies under low and high contention - CONDITIONAL_UPDATE, PESSIMISTIC, OPTIMISTIC | lab mode, jdbc or jpa |
| S03-08 | Isolation levels - non-repeatable read and write skew, observed through `/lab/isolation-probe` | lab mode, jdbc adapter, pool of at least 3 |
| S03-09 | Query plans - Seq Scan versus Index Scan for the statement query (EXPLAIN ANALYZE, BUFFERS) | lab mode, `seed-plan-lab.sh` |
| S03-10 | Lock wait and timeouts - a slow transfer holds row locks, a second transfer waits; a tiny pool is saturated | restarts the app itself (lab, then `--pool 3`) |
| S03-11 | JDBC versus JPA - the same contract, the same invariants, counters side by side (REPORT ONLY) | restarts the app itself (jdbc, then jpa) |
| S03-12 | PostgreSQL versus MongoDB replica-set variant - transactional invariants versus a deliberate partial failure (UNVERIFIED) | `bash scripts/db-up.sh --mongo`; otherwise SKIPPED |

Run them one at a time at first and only after `bash scripts/test.sh` passes. Scenarios S03-01, S03-02, S03-04 need the default
mode, S03-05, S03-07, S03-08, S03-09 need lab mode, and S03-03, S03-06, S03-10, S03-11, S03-12 restart the application
themselves and restore the default mode at the end. `run-scenario.sh all` prepares each scenario itself and prints a
PASS / FAIL / SKIPPED table (a predicted last line of `failed=0` is a prediction, not a result). Output is saved under
`.run/results/`. Details, fault injection, expected evidence, recovery and cleanup:
[docs/09-SCENARIOS.md](docs/09-SCENARIOS.md).

Individual tools, for experiments outside the scenarios:

```bash
bash scripts/start.sh --lab
java -cp target/classes com.senior.pocketbank.lab.TransferClient --base http://127.0.0.1:20301 --transfers 200 --concurrency 20 --mode mixed --seed 7
bash scripts/load.sh --name reads -- --base http://127.0.0.1:20301 --path /accounts --users 50 --duration 15 --warmup 2
bash scripts/db.sh activity
bash scripts/db.sh locks
bash scripts/thread-dump.sh
```

`TransferClient` fires N transfers from C threads that start together, builds its own idempotency keys and prints the counts by
HTTP status and error code, `committed`, `replayed`, `insufficient`, `try_again`, `other` and the total balance read from
`/accounts`; the plan of (from, to) pairs is deterministic for a given `--seed`, the outcomes are not. The load generator
refuses any target that is not loopback and never runs more than 200 closed-model users; start at 10, 50 and 100.

## 7. Safe handling of artefacts and the destructive reset

`.run/` holds the generated database passwords, the MongoDB root password and keyfile content (only with `--mongo`), the admin
token, logs, JFR recordings and thread dumps. JFR recordings and heap dumps may contain the process environment, and therefore
the token and the database password; `docker inspect pocketbank-w03-db` (and `-mongo`) shows the container passwords to anyone who
can run Docker on the machine (acceptable for a local laboratory, wrong for production:
[docs/12-SECURITY.md](docs/12-SECURITY.md), ADR-014, ADR-015). Treat `.run/` as sensitive.

The reset is destructive and opt-in:

```bash
bash scripts/reset.sh --yes
```

It stops the application, runs `docker compose -p pocketbank-w03 --profile mongo down -v` (removes this project's containers, network
and the volumes `pocketbank-w03-pgdata` and `pocketbank-w03-mongodata`), and then deletes only `<project>/.run`. If `down -v` fails
nothing is deleted, because the volume would otherwise outlive the passwords. Sources and `target/` are untouched. A failed first
initialisation leaves a non-empty data volume that makes PostgreSQL skip the init scripts on the next start; the remedy is this
same command.

## 8. Folder layout

```text
week-03/
  README.md                      this file
  SCENARIO_COVERAGE.md           requirement to scenario to test map for this week
  GENERATION_BRIEF.md            design contract and known-defects list for the generation tools and authors
  pom.xml                        single-module Maven build (Spring Boot 4.0.0 parent, Java 21; JDBC, JPA, MongoDB sync driver; no Flyway, no H2)
  compose.yaml                   PostgreSQL 16 (+ MongoDB 7 under profile mongo), project pocketbank-w03, loopback ports 20302 and 20303
  env.example                    template for .env (no secrets); the spec name ".env.example" could not be written
  db/init/10-roles-and-schemas.sh  roles and schemas, runs once on an empty PostgreSQL data volume
  db/mongo/                      init-replset.sh and init-replset.js (replica-set initiation and primary check, UNVERIFIED)
  src/main/java/com/senior/pocketbank/   (61 files)
    PocketBankApplication.java
    domain/    Strategy, Isolation, LockOrder, FailAt, Account, LedgerEntry, TransferCommand, TransferOptions, TransferResult,
               AccountRecon, Reconciliation, six exceptions and RetryableTransferException (Kind)
    port/      TransferEngine, AuditEngine, FixtureEngine
    config/    PocketBankProperties, ClockConfig, EngineConfig (startup validation)
    engine/jdbc/   JdbcSql, JdbcTransferEngine, JdbcAuditEngine, JdbcFixtureEngine, SqlStates
    engine/jpa/    AccountEntity, TransferEntity, LedgerEntryEntity, JpaTransferEngine
    engine/mongo/  MongoConfig, MongoDocs, MongoTransferEngine, MongoAuditEngine, MongoFixtureEngine, MongoUnavailableException
    service/   TransferService, RetryPolicy, TransferMetrics, AuditService, FixtureService
    api/       controllers, ApiError, ApiException, ApiExceptionHandler, RequestContext, RequestContextFilter, Ids, LabDisabledController
    admin/     AdminAuth, AdminController
    lab/       LabController, IsolationProbe, Cli, LoadGenerator, TransferClient
  src/main/resources/application.properties, db/schema.sql, db/lab/plan-lab.sql
  src/test/java/...              14 test classes that declare tests (161 @Test methods) + 2 adapter subclasses + 6 support classes
  scripts/                       lib, _mvn, db-up, start, stop, health, seed, seed-plan-lab, test, run-scenario, load, db, thread-dump,
                                 jfr, reset
  scenarios/                     S03-01.sh .. S03-12.sh
  docs/                          22 documents (06a-06c are tool-generated listings) and adr/
  .run/                          created at run time: secrets, logs, pid files, results, dumps, JFR (git-ignored)
```

## 9. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, FR/NFR/INV/AC identifiers, acceptance matrix, assumptions, scope and exclusions, spec trace |
| [docs/02-SETUP.md](docs/02-SETUP.md) | Office generation versus personal execution, exact software, Docker Desktop settings, Apple Silicon commands, first run, the optional MongoDB path, ports, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | C4 views, deployment, sequence diagrams for every transfer path, ER diagram, state and lock-order diagrams, package map, scaling evolution |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | ACID, MVCC, isolation levels and anomalies, row locks, deadlock, optimistic versus pessimistic, constraints, ledger, idempotency, retry, query plans, pools and Little's Law, JDBC versus JPA, document-database transactions, reconciliation |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, formulas, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts, scenarios, compose and init files |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property, environment variable and script option |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Bootstrap, start order, readiness, logs, stop, reset, troubleshooting tree |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S03-01 .. S03-12 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, determinism, limitations, pending tests |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Workload assumptions, Little's Law, hot-account ceiling, load profiles, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and five senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production cloud services versus local substitutes |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Six daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | Strategies, isolation levels, JDBC versus JPA, indexed versus unindexed, PostgreSQL versus MongoDB |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model, connection budget, hot-account ceiling, scaling stages; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | Triggers to evolve, rollout, rollback, one executable drill |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) | Java 21 and Spring Boot 4 with Spring MVC |
| [ADR-002](docs/adr/ADR-002-real-postgresql-not-h2.md) | Real PostgreSQL, not H2 |
| [ADR-003](docs/adr/ADR-003-money-as-integer-minor-units.md) | Money as integer minor units |
| [ADR-004](docs/adr/ADR-004-immutable-ledger-with-balance-projection.md) | Immutable ledger with a balance projection |
| [ADR-005](docs/adr/ADR-005-conditional-update-and-ordered-locks-by-default.md) | Conditional UPDATE and ordered locks by default |
| [ADR-006](docs/adr/ADR-006-optimistic-versus-pessimistic-locking.md) | Optimistic versus pessimistic locking |
| [ADR-007](docs/adr/ADR-007-isolation-level-and-retry.md) | Isolation level and retry |
| [ADR-008](docs/adr/ADR-008-deadlock-avoidance-and-bounded-retry.md) | Deadlock avoidance and bounded retry |
| [ADR-009](docs/adr/ADR-009-idempotency-key-with-unique-constraint.md) | Idempotency key with a unique constraint |
| [ADR-010](docs/adr/ADR-010-jdbc-primary-jpa-comparison-variant.md) | JDBC primary, JPA comparison variant |
| [ADR-011](docs/adr/ADR-011-mongodb-replica-set-transfer-variant.md) | MongoDB replica-set transfer variant (UNVERIFIED) |
| [ADR-012](docs/adr/ADR-012-reconciliation-as-a-first-class-audit.md) | Reconciliation as a first-class audit |
| [ADR-013](docs/adr/ADR-013-compose-postgresql-with-tests-against-it.md) | Compose-managed PostgreSQL with tests against it |
| [ADR-014](docs/adr/ADR-014-loopback-token-admin-and-lab-endpoints.md) | Loopback binding, token admin and lab endpoints |
| [ADR-015](docs/adr/ADR-015-per-run-random-credentials.md) | Per-run random credentials through the environment |
| [ADR-016](docs/adr/ADR-016-schema-sql-initialisation-vs-flyway.md) | `schema.sql` initialisation versus Flyway |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from
[docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md).

## 10. Honest status

| Item | Status | Note |
|---|---|---|
| Source code (`src/main/java`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 API shapes are UNVERIFIED (check C-01, [17 section 8](docs/17-VERIFICATION.md) item 22) |
| Tests (161 declared `@Test` in 14 classes; 203 executions without MongoDB, PREDICTED) | GENERATED / NOT EXECUTED | The expected totals are PREDICTIONS; the tests were never compiled or run ([17 section 8](docs/17-VERIFICATION.md) items 23, 56) |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (check C-16) |
| Scenarios S03-01 .. S03-12 | GENERATED / NOT EXECUTED | All expectations are PREDICTIONS; deadlock and lost-update outcomes are timing dependent ([17 section 8](docs/17-VERIFICATION.md) items 14, 24) |
| `compose.yaml`, `db/init/10-roles-and-schemas.sh` | GENERATED / NOT EXECUTED | `postgres:16` ARM64 variant, `\getenv` in psql 16, init order: checks C-02, C-03; `deadlock_timeout=500ms` honoured: C-07; infrastructure statically reviewed only |
| The whole MongoDB variant (`mongo:7`, keyfile, `rs.initiate`, driver, transactions, `db.sh mongo`, tests, S03-12) | UNVERIFIED | Checks C-13, C-14; [17 section 8](docs/17-VERIFICATION.md) items 16, 17, 43, 51, 52, 53, 55, 61; tests are opt-in and reported SKIPPED without the Mongo password variable |
| Spring Boot 4.0.0 and starter artifact names | UNVERIFIED | Pinned in `pom.xml`; check C-01 |
| JSON output shapes, key order, strict `amountMinor` binding | UNVERIFIED | Checks C-01, C-04 (Jackson 3); item 57 |
| Isolation levels reach PostgreSQL, SQLSTATE 40001 / 40P01 translation | UNVERIFIED | Checks C-05, C-06; item 59 (one `PlatformTransactionManager` assumed) |
| `lock_timeout` and `statement_timeout` through `connection-init-sql`, SQLSTATE 55P03 and 57014 mapping | UNVERIFIED | Check C-20; item 50 |
| `EXPLAIN (ANALYZE, BUFFERS)` output and the planner's choice of Index Scan | UNVERIFIED | Check C-10 |
| Hibernate 7 `@Version` and `PESSIMISTIC_WRITE` SQL, native `UPDATE ... RETURNING` through `getResultList()` | UNVERIFIED | Check C-12; item 58 |
| `local.server.port`, test discovery count | UNVERIFIED | Check C-15 |
| macOS exposure of token and password through `ps eww` and `docker inspect` | UNVERIFIED | Check C-17; item 62 |
| Review-round fixes ([17 section 8](docs/17-VERIFICATION.md) items 1-10 and 25-49) | FIXED in the files, static reading only | Nothing was compiled or run after the fixes |
| Known OPEN limitations | OPEN | Items 11-24 and 50-64 of [17 section 8](docs/17-VERIFICATION.md): the append-only trigger does not block `TRUNCATE` and is a guard, the balance projection can drift if code forgets the ledger insert, the hot-account ceiling, the probabilistic lost update, the isolation probe's pool requirement and permanent 1-minor-unit transfer, MongoDB limitations, the never-expiring idempotency key store, single currency and no fees, unbounded JSON body size, no rate limit on admin token guesses, unverified framework versions, fixed sleeps in scenarios, `docker inspect` secret exposure |
| Maven wrapper | Not generated | Generate on the Mac, see [docs/02-SETUP.md](docs/02-SETUP.md) |
| Performance numbers | None exist | Result tables are blank; see [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) |

Verification order and the results template: [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md).
