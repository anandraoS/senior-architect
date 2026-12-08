# 01 - Requirements (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code; nothing here was
observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, UNVERIFIED. Evidence columns say where evidence will be
recorded, not that it exists: every evidence cell in this file is "pending: run on the Mac". Everything about the MongoDB variant
is UNVERIFIED.

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) |
[04 Concepts](04-CONCEPTS.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) |
[17 Verification](17-VERIFICATION.md) | [ADR index](adr/README.md) | repository files:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md),
[SCENARIO_COVERAGE (repository)](../../00-foundation/SCENARIO_COVERAGE.md), [SCENARIO_COVERAGE (week)](../SCENARIO_COVERAGE.md),
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

Identifier scheme used across all Week 03 documents:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-17 |
| FR-nn | Functional requirement | FR-01 .. FR-34 |
| NFR-nn | Non-functional requirement | NFR-01 .. NFR-14 |
| INV-NAME | Invariant (must hold at all times for committed states, tested or asserted); named, not numbered | 6 invariants, section 6 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-22 |
| AS-nn | Assumption | AS-01 .. AS-14 |
| S03-nn | Scenario | S03-01 .. S03-12 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below are relative to `src/main/java/com/senior/pocketbank/` unless they start with `scripts/`, `scenarios/`,
`src/`, `db/` or are a named root file. Test names are written `Class#method`; the classes are in
`src/test/java/com/senior/pocketbank/` (`RetryPolicyTest` is in `service/`, `SqlStatesTest` in `engine/jdbc/`). "Known defect N"
means "[17 section 8](17-VERIFICATION.md) item N" (the numbered list reproduced from the generation brief).

## 1. Business context and purpose

PocketBank is a fictional retail bank. Account holders move money between accounts, an auditor reconciles the ledger, and there
is no external banking integration. Two accounts exist in the mandatory fixture, `ACC-A` ("Asha Rao") and `ACC-B` ("Bala Iyer"),
each holding INR 10,000.00 (`1000000` minor units, paise). The standard transfer is INR 500.00 (`50000`). The bank must:

- move money in one all-or-nothing step: both legs, the transfer record and the two ledger lines exist, or none does;
- keep the total across all accounts at INR 20,000.00 (`2000000` for the default fixture) however many transfers run at once;
- never let a balance go below zero, and refuse an overdraft cleanly (422, nothing written);
- never move money twice for one logical request, however often the client retries (`Idempotency-Key`);
- keep an append-only ledger from which the auditor recomputes every balance and proves the books balance;
- survive a deadlock between opposite-direction transfers by ordering its locks and retrying a bounded number of times;
- stay honest when the database is slow: bounded waits, `503 try_again`, `503 db_busy`, `504 deadline_exceeded`, never a lost or
  duplicated rupee.

The week is a study of the transactional core of a relational database (ACID, MVCC, isolation levels, row locks, deadlock,
optimistic versus pessimistic control, constraints, query plans, connection hold time) and of what changes when the same
contract is written with an ORM or against a document database with a replica set. It is not a study of banking features. Every
account, holder and amount is invented and every rupee is simulated. Business purpose of the engineering: protect the money
invariants first, then the honesty of failure answers, then speed; and learn to prove each claim with evidence from the database
rather than folklore.

## 2. Actors

| Actor | Kind | Goal | Interface |
|---|---|---|---|
| Account holder (`ACC-A`, `ACC-B`, optionally `ACC-C` .. `ACC-T`) | Human or app, untrusted | Pay another account, read balance and statement | `POST /transfers`, `GET /accounts`, `GET /accounts/{id}`, `GET /accounts/{id}/ledger` |
| Auditor | Trusted reader | Prove that balances, ledger and transfers agree | `GET /audit/reconciliation`, `scripts/db.sh invariants` |
| Administrator / operator | Trusted human with `.run/admin-token` | Reset the fixture, read live statistics | `POST /admin/fixture/reset`, `GET /admin/stats`, `POST /admin/stats/reset` with `X-Admin-Token` |
| Lab operator (the learner) | Trusted human on the same machine | Run scenarios, start lab mode, inject failures, compare strategies, isolation levels, plans and adapters | `scripts/*.sh`, `/lab/*`, `lab/` tools, `jcmd`, `jfr` |
| Lab tools | Programs | Generate bounded load and concurrent transfers | `TransferClient`, `LoadGenerator`, `Cli` (loopback only) |
| PostgreSQL 16 | Supporting system (Docker Compose container, a real database) | Store accounts, transfers and the ledger; arbitrate concurrency | JDBC through HikariCP on `127.0.0.1:20302` |
| MongoDB 7 single-node replica set | Optional supporting system (Compose profile `mongo`, UNVERIFIED) | Hold the same data for the document-database variant | `mongodb-driver-sync` on `127.0.0.1:20303` |
| Simulated external bank | None | There is no external banking system: every leg is local | not applicable |

Trust boundaries and abuse cases are in [12 Security](12-SECURITY.md).

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative or failure flows |
|---|---|---|---|---|
| UC-01 | List accounts | Account holder, auditor | `GET /accounts` returns every account ordered by id with `balanceMinor` and `version` | none (a plain read; never locks) |
| UC-02 | Read one account | Account holder | `GET /accounts/{id}` | 404 `unknown_account`; 400 `invalid_request` for an id outside `[A-Za-z0-9-]{1,32}` |
| UC-03 | Read a statement | Account holder | `GET /accounts/{id}/ledger?limit=20` returns the newest ledger lines first (`direction`, `amountMinor`, `balanceAfterMinor`) | 404; 400 for `limit` outside 1..200, empty or non-numeric |
| UC-04 | Transfer money | Account holder | `POST /transfers` with an `Idempotency-Key`: two guarded updates in id order, transfer row, DEBIT and CREDIT ledger lines, one transaction; 201 with the new balances and `attempts` | 400 `invalid_request`; 404 `unknown_account`; 422 `insufficient_funds`; 503 `try_again`; 503 `db_busy`; 504 `deadline_exceeded` |
| UC-05 | Retry the same transfer | Account holder (double tap, timed-out app) | Same key and same from/to/amount returns 200 `replayed:true` with the original `transferId` and balances; money moves once | concurrent duplicates: one 201 and the rest 200 replays, including when the account holds exactly the amount |
| UC-06 | Be refused an overdraft | Account holder | The guarded debit matches 0 rows, so 422 `insufficient_funds`; nothing is written, the second leg never runs | concurrent refusals: exactly as many commit as the balance allows |
| UC-07 | Be refused a reused key | Account holder | Same key with another from, to or amount is 422 `idempotency_key_reused`; nothing changes | none |
| UC-08 | Reconcile the books | Auditor | `GET /audit/reconciliation` recomputes `expected = opening + credits - debits` per account in one snapshot; `ok:true` when every account, the total and every transfer pair agree | `ok:false` with the failing account, `totalOk:false` or `unpairedTransfers > 0` signals corruption (expected only on the flawed baseline or the non-transactional MongoDB option) |
| UC-09 | Reset the fixture | Administrator | `POST /admin/fixture/reset?balanceMinor=N&accounts=N&confirm=RESET-POCKETBANK` truncates ledger and transfers of this schema and re-creates 2..20 accounts | 400 without the exact confirm value or out of range; 401 wrong token; 503 `admin_disabled` |
| UC-10 | Inspect live statistics | Administrator | `GET /admin/stats` (pool gauges, transfer counters); `POST /admin/stats/reset` zeroes the counters | 401/503 |
| UC-11 | Compare locking strategies | Lab operator | `POST /lab/transfers` with `strategy` `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC` under low and high contention (S03-07) | `OPTIMISTIC` may exhaust attempts under a hot row (503 `try_again`, money not moved) |
| UC-12 | Observe isolation anomalies | Lab operator | `GET /lab/isolation-probe` for non-repeatable read and write skew at the three levels (S03-08); `UNSAFE_READ_MODIFY_WRITE` at READ COMMITTED versus REPEATABLE READ and SERIALIZABLE (S03-03) | Lab endpoints answer 404 outside lab mode; the probe needs a pool of at least 3 |
| UC-13 | Provoke and survive a deadlock | Lab operator | `lockOrder=REQUEST` plus `gapMs=200` and opposite transfers: PostgreSQL aborts one victim (40P01) after `deadlock_timeout`, the service retries it, both commit; `lockOrder=ID` never deadlocks (S03-06) | with `--max-attempts 1` the victim answers 503 `try_again` and the same key commits later |
| UC-14 | Prove rollback of both legs | Lab operator | `failAt` `AFTER_DEBIT`, `AFTER_CREDIT`, `AFTER_LEDGER` answers 500 `injected_failure`; balances, ledger and transfer row are unchanged; the same key then commits (S03-05) | MongoDB `transactional=false` with `AFTER_DEBIT` leaves the debit (UNVERIFIED, S03-12) |
| UC-15 | Compare query plans | Lab operator | `seed-plan-lab.sh`, `db.sh plan`, `/lab/statement` for the indexed and unindexed tables (S03-09) | `404 plan_lab_not_seeded` before seeding |
| UC-16 | Squeeze the pool and observe lock waits | Lab operator | A transfer with `gapMs` holds two row locks; a second transfer waits; a pool of 3 is saturated (S03-10) | 503 `db_busy`, 503 `try_again`, 504 `deadline_exceeded` are REPORTED, not forced |
| UC-17 | Compare persistence adapters | Lab operator | `start.sh --persistence jdbc\|jpa\|mongo` with the same contract and invariants (S03-11, S03-12) | `UNSAFE_READ_MODIFY_WRITE` on jpa and `PESSIMISTIC` on mongo answer 400 `unsupported_option` |

## 4. Functional requirements

| ID | Requirement | Origin |
|---|---|---|
| FR-01 | The fixture is `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", each with balance and opening balance `1000000` minor units of INR, version 0; optional `ACC-C` ("Holder C") .. `ACC-T` up to 20 accounts through the admin reset. Startup seeding runs only when the `accounts` table is empty: a restart never resets balances | Spec 4A Week 03 |
| FR-02 | Money is a `long` of minor units in Java, `bigint` in PostgreSQL, a JSON number in the API and a `NumberLong` in MongoDB; never `double` or `float`. The currency is the constant `INR`; `amountMinor` is 1..100000000 and only a true JSON integer is accepted (500.9 and "50000" are 400) | Spec 7 (money), known defect 30 |
| FR-03 | `GET /accounts` returns `id`, `holder`, `currency`, `balanceMinor`, `version` ordered by id; `GET /accounts/{id}` returns one; an unknown id is 404 `unknown_account`, a malformed id 400 `invalid_request`; reads take no row locks | Spec 4A Week 03 |
| FR-04 | `GET /accounts/{id}/ledger?limit=` returns `id`, `transferId`, `accountId`, `direction`, `amountMinor`, `balanceAfterMinor`, `createdAt`, newest first, `limit` 1..200 (default 20); an empty or non-numeric `limit` is 400 | Spec 4A Week 03 |
| FR-05 | The default transfer (`CONDITIONAL_UPDATE`, READ COMMITTED, lock order `ID`) runs in ONE transaction: check both accounts exist, guarded debit `UPDATE ... WHERE id = :from AND balance_minor >= :a`, relative credit `UPDATE`, both in ascending account-id order, then `INSERT` of the `transfers` row and the two `ledger_entries` (DEBIT then CREDIT) with `balance_after_minor`, `version = version + 1` and `updated_at` on both accounts. The result carries `transferId`, balances, `replayed:false`, `attempts` | Spec 4A Week 03, 7 |
| FR-06 | Validation (`Ids`): `Idempotency-Key` header 8-64 chars of `[A-Za-z0-9_-]`, body with `from`, `to`, `amountMinor`; ids `[A-Za-z0-9-]{1,32}`; `from` differs from `to`; amount 1..100000000; all violations are 400 `invalid_request` and reach neither SQL nor a log line; an unknown source or target is 404 `unknown_account` (never 422 or 500) in all three adapters | Security defaults; known defects 26, 30 |
| FR-07 | Insufficient funds: the funds check and the debit are ONE conditional statement; 0 rows (after a re-check that the account exists) is 422 `insufficient_funds`; nothing is written and the second leg never runs after a 0-row first write | Spec 4A Week 03; known defect 5 |
| FR-08 | A repeated `Idempotency-Key` with the same from, to and amount returns the stored result (`transferId`, the two `balance_after_minor` values from the ledger) with 200 and `replayed:true`; no ledger line is added | Spec 7 (idempotency) |
| FR-09 | A key bound to a different from, to or amount is 422 `idempotency_key_reused` and changes nothing | Design (ADR-009) |
| FR-10 | Concurrent duplicates end the same way as sequential ones: the loser of the unique-constraint race (`transfers_idempotency_key_key`, SQLSTATE 23505) and a duplicate whose guarded debit matched 0 rows because the winner just committed both re-read the key in a NEW transaction and return the replay, never an error | Known defect 25 |
| FR-11 | `GET /audit/reconciliation` returns `ok`, `totalBalanceMinor`, `totalOpeningMinor`, `totalOk`, `ledgerEntries`, `unpairedTransfers` and per account `id`, `balanceMinor`, `openingMinor`, `creditsMinor`, `debitsMinor`, `expectedMinor`, `ok`; computed in one read-only REPEATABLE READ snapshot (PostgreSQL) or one read-only snapshot transaction (MongoDB, UNVERIFIED); `ok` is the conjunction of `totalOk`, every account `ok` and `unpairedTransfers == 0` | Spec 4A Week 03 (auditor reconciles) |
| FR-12 | `POST /admin/fixture/reset?balanceMinor=&accounts=&confirm=RESET-POCKETBANK`: authentication first (503/401 before any parameter error), the exact confirm value, `balanceMinor` 0..100000000 (default 1000000), `accounts` 2..20 (default 2); truncates ledger and transfers of THIS schema (guard: the current schema must be `pocketbank` or `pocketbank_test`) or Mongo database, upserts the accounts with version 0, deletes accounts beyond the count; answers `accounts`, `balanceMinor`, `totalMinor` | Known defects 10, 31 |
| FR-13 | `GET /admin/stats` returns `persistence`, `pool` (`active`, `idle`, `pending`, `total`, `max`; -1 when the pool is not started) and `transfers` (`attempts`, `committed`, `replayed`, `retries`, `insufficientFunds`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`, `injectedFailures`); `POST /admin/stats/reset` zeroes the counters | Spec 7A.A (observability) |
| FR-14 | Admin endpoints: while `pocketbank.admin.token` is empty every one answers 503 `admin_disabled` (also with a token presented); a wrong or missing token is 401 `unauthorized` (constant-time compare); the token is never echoed or logged | Security defaults |
| FR-15 | Four strategies: `CONDITIONAL_UPDATE` (default, correct), `PESSIMISTIC` (`SELECT ... FOR UPDATE` in id order, funds check in Java, then updates), `OPTIMISTIC` (read with `version`, version-guarded writes, a 0-row write is a retryable `VERSION_CONFLICT`), `UNSAFE_READ_MODIFY_WRITE` (flawed baseline: read, decide in Java, write absolute values; lab only, jdbc only) | Spec 7A.C row 03 |
| FR-16 | Isolation `READ_COMMITTED` (default), `REPEATABLE_READ`, `SERIALIZABLE` is applied per attempt through `TransactionTemplate.setIsolationLevel` (JDBC and JPA); MongoDB ignores it and reports `SNAPSHOT` (transactional) or `NONE` (non-transactional) | Spec 7A.C row 03 |
| FR-17 | Lock order `ID` (default: smaller account id first whatever the direction) and `REQUEST` (lab only: source first, then target); the lock order decides the order of the two updates (`CONDITIONAL_UPDATE`, `OPTIMISTIC`) or of the lock statements (`PESSIMISTIC`) | Spec 4A Week 03 (controlled deadlock) |
| FR-18 | Retry policy in `TransferService`: at most `pocketbank.retry.max-attempts` (5) attempts of the engine; between attempts sleep `random(0, min(max-backoff-ms, base-backoff-ms x 2^(attempt-1)))` with `base-backoff-ms` 10 and `max-backoff-ms` 200 (full jitter); the result reports `attempts`; exhausted attempts rethrow the last retryable failure | Spec 7A.C row 03; ADR-007, ADR-008 |
| FR-19 | Only `RetryableTransferException` is retried (kinds `SERIALIZATION` 40001, `DEADLOCK` 40P01, `LOCK_TIMEOUT` 55P03, `VERSION_CONFLICT`, `MONGO_TRANSIENT`); business errors, `InjectedFailureException` and unknown exceptions are not; SQLSTATE is read through the cause chain first, Spring's exception types are the fallback | Known defect 4; checks C-06, C-20 |
| FR-20 | Error mapping: 503 `try_again` + `Retry-After: 1` when attempts are exhausted (money did NOT move); 503 `db_busy` + `Retry-After: 1` for no connection within the Hikari timeout, a MongoDB server that cannot be reached, or a lock failure that escaped the retry loop; 504 `deadline_exceeded` for SQLSTATE 57014 or a transaction timeout; 500 `injected_failure`; 422 and 404 as above; 40001, 40P01, 55P03 and 57014 reaching the handler outside the retry loop still map to 503/504, never 500 | Known defects 4, 50 |
| FR-21 | Every wait is bounded: Hikari `maximum-pool-size` 10, `minimum-idle` 10, `connection-timeout` 1000 ms, `initialization-fail-timeout` 10000 ms; `connection-init-sql` `SET statement_timeout = 5000; SET lock_timeout = 3000`; transaction timeout 5 s per attempt; server `deadlock_timeout=500ms`, `max_connections=100`, `log_lock_waits=on` in Compose | Spec 7A.D items 2, 5; known defect 3 |
| FR-22 | `POST /lab/transfers` accepts the `/transfers` body plus `strategy`, `isolation`, `lockOrder`, `gapMs` (0..2000, sleeps between the first and second write or lock), `failAt` (`NONE`, `AFTER_DEBIT`, `AFTER_CREDIT`, `AFTER_LEDGER`), `transactional`; an unknown enum value or a gap outside the range is 400; an option the adapter cannot do is 400 `unsupported_option` before anything is written; the response echoes `strategy`, `isolation` and `lockOrder` (`IGNORED` on mongo) | Spec 7A.A (fault injection) |
| FR-23 | `GET /lab/isolation-probe?scenario=non-repeatable-read\|write-skew&isolation=` runs two threads on two pooled connections ordered by latches and barriers (never sleeps) and reports `observations`, `anomalyObserved` and `secondTransaction` (`committed` or `aborted_40001`); refuses a pool below 3 (400 `probe_needs_pool`) and the mongo adapter (400 `unsupported_option`); the non-repeatable-read probe permanently adds one transfer of 1 minor unit from `ACC-B` to `ACC-A` | Spec 7A.C row 03; known defects 15, 63 |
| FR-24 | `GET /lab/statement?account=&variant=indexed\|unindexed&limit=` runs `SELECT id FROM <table> WHERE account_id = :a ORDER BY id DESC LIMIT :limit` against `plan_entries_idx` or `plan_entries_noidx` (table name from a fixed whitelist) and returns `variant`, `account`, `rows`, `serverNanos`; 404 `plan_lab_not_seeded` when the tables are missing; `db/lab/plan-lab.sql` builds both tables with 100000 deterministic rows over 1000 account ids and one btree index on the second | Spec 7A.C row 03 (indexed versus unindexed), 7A.D item 2 |
| FR-25 | `/lab/**` exists only with `pocketbank.lab.enabled=true`; otherwise every method answers 404 `not_found` (`LabDisabledController`); `GET /lab/persistence` returns the adapter, its supported strategies and `supportsNonTransactional` | Known defect 28 |
| FR-26 | The application refuses to start (clear `IllegalStateException`) when `pocketbank.persistence` is not `jdbc`, `jpa` or `mongo`, when `UNSAFE_READ_MODIFY_WRITE` or lock order `REQUEST` is the DEFAULT without lab mode, when the retry, timeout or fixture settings are out of range, or when the default strategy is not supported by the adapter | Known defects 9, 33 |
| FR-27 | `pocketbank.persistence` selects the adapter at start: `jdbc` (default), `jpa`, `mongo`; the reads (`accounts`, `ledger`, `reconciliation`) and the fixture reset use plain SQL for `jdbc` AND `jpa`, only the transfer write path differs; `mongo` has its own engine for all three; one application instance at a time | Spec 7A.C row 03 |
| FR-28 | The JPA adapter (plain `EntityManager`, `@Version` on `AccountEntity`) supports `CONDITIONAL_UPDATE` (native guarded `UPDATE ... RETURNING`), `PESSIMISTIC` (`em.find(..., PESSIMISTIC_WRITE)` in lock order) and `OPTIMISTIC` (a stale version is mapped to `VERSION_CONFLICT`); `UNSAFE_READ_MODIFY_WRITE` is `UnsupportedOptionException` | Spec 7A.C row 03; check C-12 |
| FR-29 | The MongoDB adapter (UNVERIFIED) runs `CONDITIONAL_UPDATE` (`findOneAndUpdate` with a `balanceMinor >= amount` filter) and `OPTIMISTIC` (version in the filter) inside a `ClientSession` transaction (read concern `snapshot`, write concern `majority`), maps `TransientTransactionError`, `WriteConflict` (112) and `UnknownTransactionCommitResult` to `MONGO_TRANSIENT`, and offers `transactional=false` (independent writes, `CONDITIONAL_UPDATE` only) for the partial-failure demonstration; `PESSIMISTIC` and `UNSAFE_READ_MODIFY_WRITE` are `unsupported_option` | Spec 7A.C row 03; checks C-13, C-14 |
| FR-30 | The schema enforces: account id pattern, `currency = 'INR'`, `balance_minor >= 0`, `opening_minor >= 0`, `amount_minor > 0`, `from_account <> to_account`, foreign keys, unique idempotency key (named `transfers_idempotency_key_key`), `UNIQUE (transfer_id, direction)`, direction in (`DEBIT`, `CREDIT`), `balance_after_minor >= 0`, and a `BEFORE UPDATE OR DELETE` trigger that raises `P0001` ("is append-only") on `ledger_entries` and `transfers` | Spec 7 ("enforce nonnegative", unique constraints) |
| FR-31 | Every failure body is `{"status":N,"error":"code","message":"..."}` with no stack trace, SQL, class name or constraint name; every framework 400 is `invalid_request`; unknown path 404 `not_found`; wrong method 405; every request carries a request id (`X-Request-Id` accepted if 1-64 chars of `[A-Za-z0-9_-]`, otherwise a UUID) echoed in the response | Security defaults; known defect 4 |
| FR-32 | Command-line tools: `TransferClient` (concurrent transfer driver, modes `same-direction`, `opposite`, `mixed`, `hot-account`, `random-pairs`, deterministic plan with `--seed`), `LoadGenerator` (closed and open models, loopback only, bounded, percentiles labelled optimistic), `Cli` (argument helper) | Spec 7A.A, 7A.D |
| FR-33 | Scripts `db-up`, `start`, `stop`, `health`, `seed`, `seed-plan-lab`, `test`, `run-scenario`, `load`, `db`, `thread-dump`, `jfr`, guarded `reset`, with documented invocation, bounded waits, secrets only through environment, `.run/` files (mode 600) and curl's stdin configuration, no `sudo` | Spec 7 |
| FR-34 | `TransferService` counts `attempts`, `committed`, `replayed`, `retries`, the five retryable kinds, `exhausted`, `insufficientFunds`, `injectedFailures` in lock-free counters; a replay is counted as `replayed`, not `committed` | Spec 7A.A (visibility) |

## 5. Non-functional requirements

| ID | Requirement | How it is checked |
|---|---|---|
| NFR-01 | Everything binds `127.0.0.1`: application (20301), PostgreSQL published as `127.0.0.1:20302`, MongoDB as `127.0.0.1:20303` | `SecureDefaultsTest#theServerIsBoundToTheLoopbackAddress` (asserts the property, not the socket), `lsof` in [02 Setup](02-SETUP.md) |
| NFR-02 | Secure defaults: admin 503 with no token, lab endpoints 404, unsafe strategy and lock order `REQUEST` refused as defaults without lab mode, actuator exposes only `health` and `metrics` | `SecureDefaultsTest`, `AdminDisabledApiTest` |
| NFR-03 | No secret in any file or command line: database passwords, the MongoDB root password, the keyfile content and the admin token are generated per run into `.run/` (mode 600) and passed through environment variables, stdin or curl's stdin configuration only; `env.example` carries no secret; `PocketBankProperties.Admin#toString` masks the token | Static reading; check C-17; [12 Security](12-SECURITY.md), ADR-015; known defects 34, 62 |
| NFR-04 | Every wait is bounded (FR-21); scenarios and load runs have fixed durations; the isolation probe has step timeouts of 5 s and a total of 15 s; the worst case of one request is about `maxAttempts x (5 s + backoff ceiling)` (PREDICTED from the settings) | `RetryExhaustionTest`, `RetryPolicyTest`, scenarios S03-06, S03-10 |
| NFR-05 | Correctness is asserted; performance is only reported. Scenario assertions are safety properties and invariants; every counter, throughput and time is PREDICTED or ILLUSTRATIVE and the result tables in [11](11-PERFORMANCE.md) are blank | [09 Scenarios](09-SCENARIOS.md), [11 Performance](11-PERFORMANCE.md) |
| NFR-06 | Deterministic tests: real PostgreSQL (never H2), `CountDownLatch` and `CyclicBarrier` instead of sleeps, a shared abstract base that resets the fixture before each test, sequential execution (one forked JVM) | [10 Testing](10-TESTING.md); ADR-002, ADR-013 |
| NFR-07 | Operational visibility: `/admin/stats` (pool, counters), `/actuator/health`, `/actuator/metrics`, `scripts/db.sh activity\|locks\|plan\|invariants`, PostgreSQL `log_lock_waits`, thread dumps, JFR, the application log | S03-06, S03-09, S03-10 |
| NFR-08 | Resource envelope on the Mac (ESTIMATE): PostgreSQL container capped at 512 MiB, MongoDB at 1 GiB (only with the profile), JVM heap 512 MiB, one pool of 10 plus the test pools stay well under `max_connections=100` | [02 Setup](02-SETUP.md), [19 Capacity planning](19-CAPACITY-PLANNING.md) |
| NFR-09 | Portability: Apple Silicon, macOS system bash 3.2, Java 21, Docker Desktop; no `sudo`; scripts touch only this project and its Compose project `pocketbank-w03` | [02 Setup](02-SETUP.md); checks C-02, C-16 |
| NFR-10 | Error hygiene: error bodies never expose stack traces, SQL, constraint names or internals; details go to the server log only | `ApiErrorShapeTest`, `SecureDefaultsTest#errorBodiesNeverContainDatabaseOrJavaInternals` |
| NFR-11 | Repeatability: every scenario starts from a known state (`fixture_reset`, fixed accounts) and cleans up its own processes (traps inside the `tee` group); self-restarting scenarios restore the default mode | [09 Scenarios](09-SCENARIOS.md); known defects 6, 24, 36, 41 |
| NFR-12 | No production capacity claim: all bounds are arithmetic (Little's Law, `1 / lock hold time`, ILLUSTRATIVE); laptop results inform design reasoning only | [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) |
| NFR-13 | Recoverability: a restart keeps balances and the ledger; a pool saturation recovers by itself (`pool.pending` returns to 0, S03-10); a failed first database initialisation has a documented remedy (`reset.sh --yes`) | S03-10, [08 Runbook](08-RUNBOOK.md) |
| NFR-14 | Isolation of data: schemas `pocketbank` (application) and `pocketbank_test` (tests); a reset affects only the schema in the JDBC URL and refuses any other; MongoDB tests use the database `pocketbank_test` | `db/init/10-roles-and-schemas.sh`, `engine/jdbc/JdbcFixtureEngine.java`, `src/test/.../support/AbstractPocketBankTest.java` |

## 6. Invariants

An invariant is a statement that must hold at all times for committed states. "Defined precisely" gives the exact predicate;
"Guarded by" names the tests, scenarios and database checks that would detect a violation. Where an invariant is deliberately
broken by a flawed baseline the guard says so (a negative test). `reconcile` means `GET /audit/reconciliation`; `db.sh invariants`
computes the same checks with SQL.

| ID | Defined precisely | Guarded by |
|---|---|---|
| INV-TOTAL | The sum of all `balance_minor` equals the sum of all `opening_minor` (`2000000` for the default fixture; `accounts x balanceMinor` after an admin reset). Money is neither created nor destroyed. Not a database constraint: it follows from every transfer writing a debit and a credit of the same amount in one transaction | `TransferContractTest#concurrentMixedTransfersKeepTheTotalAndReconcile`, `#pessimisticStrategyPreservesTheTotalUnderConcurrency`, `#optimisticStrategyPreservesTheTotalUnderConcurrency`, `#conditionalUpdateStrategyPreservesTheTotalUnderConcurrency`, `DeadlockAndRetryTest#optimisticConflictsAreCountedAndTheTotalIsPreserved`, `ReconciliationTest#aCorruptedBalanceIsReportedForThatAccountAndForTheTotal`; S03-02, S03-04, S03-07 (`db.sh invariants`); NEGATIVE: `UnsafeAndIsolationTest#unsafeReadModifyWriteAtReadCommittedLosesAnUpdateWhenTwoTransfersOverlap`, S03-03, and MongoDB `nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt` (UNVERIFIED, S03-12) |
| INV-NONNEG | No balance is below zero at any committed state. Enforced twice: the `CHECK (balance_minor >= 0)` and, before it, the guarded debit `WHERE balance_minor >= :a` (or the Java check under a row lock), so the clean answer is 422, not a constraint error | `SchemaConstraintsTest#negativeBalanceIsRejectedByTheCheckConstraint`, `TransferContractTest#insufficientFundsGives422AndNothingIsWritten`, `#spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused`, `#theMaximumAmountPassesValidationAndIsRefusedOnlyForInsufficientFunds`; S03-04 (30 concurrent transfers from an account holding 100000: exactly 2 commit); `db.sh invariants` (`inv_nonneg_ok`) |
| INV-LEDGER | Per account: `opening + sum(CREDIT) - sum(DEBIT) = balance`. The ledger is the source of truth and the balance a projection kept in the same transaction; a code path that forgets the ledger insert breaks it and only reconciliation (not a constraint) notices (known defect 12) | `ReconciliationTest#afterSeveralTransfersTheLedgerCountAndEveryAccountStayConsistent`, `#moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts`, `TransferContractTest#ledgerShowsDebitThenCreditWithBalanceAfter`, `UnsafeAndIsolationTest#lostUpdateShowsAsBalanceDifferingFromTheLedgerOfTheSourceAccount`; S03-01, S03-02, S03-05 (`db.sh invariants`); NEGATIVE: S03-03, `UnsafeAndIsolationTest#fourOverlappingUnsafeTransfersLoseMoreThanOneUpdate` |
| INV-PAIRED | Every transfer has exactly one DEBIT and one CREDIT ledger entry, each of the transfer's amount, and no ledger entry belongs to a missing transfer. Partly structural (`UNIQUE (transfer_id, direction)`, foreign keys, `amount_minor > 0`), completed by the unpaired-transfer count in the reconciliation | `ReconciliationTest#aTransferWithOnlyADebitEntryIsReportedAsUnpaired`, `SchemaConstraintsTest#secondEntryOfTheSameDirectionForOneTransferIsRejected`, `#ledgerEntryForAnUnknownTransferOrAccountIsRejectedByTheForeignKey`, `TransferContractTest#injectedFailureAfterLedgerRollsBackEverything`; S03-05 (`db.sh invariants`: `inv_paired_ok`) |
| INV-IMMUTABLE | Ledger rows (and transfer rows) cannot be updated or deleted by the application role: a row trigger raises `P0001`. Honest limit: `TRUNCATE` is not blocked by a row trigger and the owner or the superuser can drop the trigger, so this is a guard, not an audit-grade control (known defect 11); MongoDB has no equivalent | `SchemaConstraintsTest#ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger`, `#transfersRejectUpdateAndDeleteWithTheAppendOnlyTrigger`, `#truncateIsNotBlockedByTheTriggerAndWorksInsideARolledBackTransaction`, `ReconciliationTest#ledgerRowsCannotBeDeletedToHideACorruption` |
| INV-ONCE | One idempotency key moves money at most once, also under concurrent duplicates: the key is `UNIQUE`; the same key and parameters replay (200, `replayed:true`); other parameters are 422; a loser of the race (or of the funds race with exactly the amount) ends as a replay | `TransferContractTest#replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged`, `#replayDoesNotAddLedgerEntries`, `#keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore`, `#keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused`, `#concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`, `#concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`, `SchemaConstraintsTest#duplicateIdempotencyKeyIsRejectedByTheUniqueConstraint`, `SqlStatesTest#uniqueViolationWithAMatchingConstraintFragmentIsRecognised`; S03-01 (replay), S03-05 (same key commits after a rollback) |

Related properties that are not named invariants but are asserted: atomicity of the two legs
(`TransferContractTest#injectedFailureAfterDebitRollsBackBothLegs`, `#injectedFailureAfterCreditRollsBackBothLegs`,
`#injectedFailureAfterLedgerRollsBackEverything`, S03-05); only retryable failures are retried
(`DeadlockAndRetryTest#anInjectedFailureIsNotRetried`, `#insufficientFundsIsNotRetried`); an exhausted retry budget moves no money
(`RetryExhaustionTest`, S03-06 part C).

## 7. Acceptance criteria

| ID | Acceptance criterion (pass/fail) | Origin |
|---|---|---|
| AC-01 | A transfer of 50000 from `ACC-A` to `ACC-B` answers 201 `replayed:false` `attempts:1` with balances 950000 and 1050000; the ledger of `ACC-A` holds one DEBIT of 50000, the ledger of `ACC-B` one CREDIT; reconciliation is `ok`, the total is 2000000 | Spec 4A Week 03 (A and B each INR 10,000; transfer INR 500) |
| AC-02 | The same key and body replayed answers 200 `replayed:true` with the same `transferId`, balances unchanged and still 2 ledger entries; the same key with another amount is 422 `idempotency_key_reused` | Spec 7; INV-ONCE |
| AC-03 | 200 concurrent mixed transfers (A to B and B to A, 50000 each) with the default strategy end with the total at 2000000, no negative balance, ledger entries equal to 2 x committed, no unpaired transfer, reconciliation `ok` | Spec 4A Week 03 ("concurrent transfers preserve total INR 20,000") |
| AC-04 | An overdraft is 422 `insufficient_funds` with nothing written; 30 concurrent transfers of 50000 from an account holding 100000 give exactly 2 commits and 28 refusals, the balance never below zero | Spec 4A Week 03 ("insufficient funds rejected"); INV-NONNEG |
| AC-05 | `failAt` `AFTER_DEBIT`, `AFTER_CREDIT`, `AFTER_LEDGER` each answer 500 `injected_failure`; both balances stay 1000000, the ledger stays empty, reconciliation stays `ok`, the counter `injectedFailures` is 3, and the same key without `failAt` then commits | Spec 4A Week 03 ("injected failure rolls back both legs") |
| AC-06 | With `lockOrder=REQUEST` and `gapMs=200`, A to B and B to A at the same time deadlock; the evidence is `deadlocks >= 1` (timing dependent: when no deadlock formed a NOTE says so), the victim made 2 or more attempts, both transfers commit and balances are unchanged; with `lockOrder=ID` the same pair has `deadlocks == 0` | Spec 4A Week 03 ("controlled deadlock and retry") |
| AC-07 | With one attempt allowed, a deadlock victim answers 503 `try_again` with `Retry-After: 1` and the money did NOT move; the same Idempotency-Key retried later commits exactly once | Spec 7A.C row 03; known defect 50 |
| AC-08 | The lost-update baseline is REPORTED at READ COMMITTED (probabilistic, never a failure of the scenario); the same load at REPEATABLE READ, at SERIALIZABLE and with the corrected default ends with `total_ok`, reconciliation `ok` and the SQL invariants true | Spec 7A.A (isolated flawed baseline), 7A.C row 03 |
| AC-09 | Under low contention (random pairs over many accounts) and high contention (one hot account) every strategy keeps `INV-TOTAL`; counters (`retries`, `versionConflicts`, `exhausted`, committed, elapsed) are REPORTED; `OPTIMISTIC` is expected to conflict more as contention grows | Spec 7A.C row 03 (optimistic versus pessimistic); 7A.D item 7 analogue |
| AC-10 | Non-repeatable read: `anomalyObserved=true` at READ COMMITTED, `false` at REPEATABLE READ. Write skew: `anomalyObserved=true` at REPEATABLE READ with the second transaction committed, `false` with `secondTransaction=aborted_40001` at SERIALIZABLE | Spec 4A Week 03 ("compare isolation"); 7A.C row 03 |
| AC-11 | The statement query on `plan_entries_noidx` shows a `Seq Scan`; on `plan_entries_idx` an `Index Scan` or `Bitmap Heap Scan` is expected (a soft check: the planner's choice is UNVERIFIED); both `/lab/statement` variants return the same row count | Spec 4A Week 03 ("compare query plans"); 7A.D item 2 |
| AC-12 | A transfer holding two row locks for 2 s makes a second transfer on the same accounts wait and then commit (both 200/201, balances 900000 and 1100000); with a pool of 3 and 8 slow transfers the answers are only 200/201/503/504, committed transfers moved money exactly once, and the pool recovers (`pool.pending` 0, a normal transfer answers 201) | Spec 7A.D items 2, 5 |
| AC-13 | The JDBC and the JPA adapter pass the same contract subset and the same invariant checks; `UNSAFE_READ_MODIFY_WRITE` on jpa is 400 `unsupported_option`; counters are REPORTED side by side | Spec 7A.C row 03 (JDBC versus JPA) |
| AC-14 | UNVERIFIED: the MongoDB transactional run keeps the invariants and a transactional `failAt` leaves both balances unchanged; the non-transactional `AFTER_DEBIT` run leaves the debit and the reconciliation reports the broken `INV-LEDGER` and `INV-TOTAL` (REPORTED); without the Mongo container S03-12 is SKIPPED, never PASS | Spec 7A.C row 03 (MongoDB replica-set variant) |
| AC-15 | The schema rejects: negative balance, zero or negative amounts, a transfer to the same account, unknown accounts, a second entry of the same direction, a duplicate idempotency key, a currency other than INR, a bad account id, and `UPDATE`/`DELETE` of ledger and transfer rows | Spec 7 (constraints) |
| AC-16 | The reconciliation reports a corrupted balance (for the account and the total), money moved without a ledger entry (both accounts), and a transfer with only a debit entry (`unpairedTransfers`); ledger rows cannot be deleted to hide the corruption | Spec 4A Week 03 (auditor reconciles) |
| AC-17 | With packaged defaults only: admin 503, `/lab/**` 404 for every method, unsafe strategy and lock order `REQUEST` as defaults refuse to start, an invalid persistence value refuses to start, address `127.0.0.1`, actuator limited to `health` and `metrics` | Security defaults |
| AC-18 | `bash scripts/test.sh` reports 203 executed tests, 0 failures, 0 errors (PREDICTED; 161 declared `@Test`, 14 declaring classes; 247 with MongoDB); the MongoDB class is SKIPPED, never counted as passed, without `POCKETBANK_TEST_MONGO_PASSWORD`; an unreachable database fails the tests, never skips them | Completion gate |
| AC-19 | `db.sh invariants` reports `inv_total_ok`, `inv_ledger_ok`, `inv_paired_ok`, `inv_nonneg_ok` all `true` after S03-01, S03-02, S03-04 and S03-05 | INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG |
| AC-20 | Every document carries the status GENERATED / NOT EXECUTED and every measurement table is blank until filled by the learner | Spec 7A.A |
| AC-21 | `TransferClient` tallies partition the requests: `committed + replayed + insufficient + try_again + other = transfers`; with `--seed` the (from, to) plan is identical for the same mode, accounts and count | Tool contract |
| AC-22 | The admin reset requires the exact `confirm=RESET-POCKETBANK`, validates ranges after authentication, truncates only the current PocketBank schema, creates `ACC-C` .. as asked, deletes accounts beyond the count and frees the idempotency keys | FR-12; INV-ONCE |

## 8. Acceptance matrix: requirement to file to scenario to test to evidence

Every row names implementation files, a scenario (or "none" with a reason), the automated tests, and where evidence would be
recorded. Evidence status for every row: **pending: run on the Mac**. "Result file" means
`.run/results/<scenario>-<timestamp>.txt`; "Surefire" means `target/surefire-reports/` and `.run/results/test-<timestamp>.txt`.
`TransferContractTest` runs once per adapter (`JdbcTransferContractTest`, `JpaTransferContractTest`; the MongoDB subclass only
when enabled, UNVERIFIED), so each contract test below is counted per adapter.

| Requirement | Implementation file(s) | Scenario | Test(s) | Evidence |
|---|---|---|---|---|
| FR-01 fixture | `service/FixtureService.java`, `engine/jdbc/JdbcFixtureEngine.java`, `engine/mongo/MongoFixtureEngine.java`, `application.properties` | S03-01 | `SchemaConstraintsTest#theFixtureRowsExistWithTheOpeningBalanceAndAVersion`, `AdminApiTest#resetWithFiveAccountsCreatesAccCThroughAccE`, `#resetBoundaryValuesAreAccepted`, `TransferContractTest#listingAccountsReturnsTheFixtureOrderedById` | pending: run on the Mac (Surefire, result file) |
| FR-02 money | `domain/TransferCommand.java`, `api/Ids.java`, `db/schema.sql` (`bigint`) | S03-01 | `TransferContractTest#zeroAndNegativeAmountsGive400`, `#amountAboveTheMaximumGives400`, `#missingOrNonNumericAmountGives400`, `#nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney` | pending: run on the Mac; Jackson 3 numeric binding UNVERIFIED (check C-04, known defect 57) |
| FR-03 account reads | `api/AccountController.java`, `service/AuditService.java`, `engine/jdbc/JdbcAuditEngine.java` | S03-01 | `TransferContractTest#listingAccountsReturnsTheFixtureOrderedById`, `#readingAnUnknownOrMalformedAccountIdFailsCleanly` | pending: run on the Mac |
| FR-04 statement | `api/AccountController.java`, `engine/jdbc/JdbcSql.java#LEDGER_OF_ACCOUNT` | S03-01 | `TransferContractTest#ledgerLimitBoundsAreEnforced`, `#ledgerIsNewestFirstAndRespectsTheLimit`, `#ledgerShowsDebitThenCreditWithBalanceAfter` | pending: run on the Mac |
| FR-05 default transfer | `engine/jdbc/JdbcTransferEngine.java#conditionalUpdate`, `engine/jdbc/JdbcSql.java`, `engine/jpa/JpaTransferEngine.java`, `service/TransferService.java`, `api/TransferController.java` | S03-01, S03-02 | `TransferContractTest#healthyTransferMovesMoneyAndReturnsTheCreatedShape`, `#sameBodyWithANewKeyIsANewTransfer`, `#aTransferLeavesOtherAccountsUntouchedAndBumpsTheVersionOfTheTwoInvolved`, `#concurrentMixedTransfersKeepTheTotalAndReconcile` | pending: run on the Mac |
| FR-06 validation | `api/Ids.java`, `api/TransferController.java`, `api/ApiExceptionHandler.java` | none: covered by tests | `TransferContractTest#missingIdempotencyKeyHeaderGives400`, `#tooShortIdempotencyKeyGives400`, `#tooLongIdempotencyKeyGives400AndTheLongestAllowedKeyWorks`, `#idempotencyKeyWithBadCharactersGives400`, `#missingBodyOrEmptyObjectGives400`, `#sameSourceAndTargetAccountGives400`, `#accountIdsWithBadCharactersOrLengthGive400`, `#unknownSourceAccountGives404AndWritesNothing`, `#unknownTargetAccountGives404AndTheDebitIsNotApplied` | pending: run on the Mac |
| FR-07 insufficient funds | `engine/jdbc/JdbcTransferEngine.java#debitGuarded`, `engine/jpa/JpaTransferEngine.java#debit`, `engine/jdbc/JdbcSql.java#DEBIT_GUARDED` | S03-04 | `TransferContractTest#insufficientFundsGives422AndNothingIsWritten`, `#spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused`, `DeadlockAndRetryTest#insufficientFundsIsNotRetried` | pending: run on the Mac |
| FR-08 replay | `engine/jdbc/JdbcTransferEngine.java#findReplay`, `engine/jpa/JpaTransferEngine.java#replayOrConflict`, `db/schema.sql` (UNIQUE key) | S03-01 | `TransferContractTest#replayWithTheSameKeyGives200ReplayedTrueAndBalancesUnchanged`, `#replayDoesNotAddLedgerEntries`, `DeadlockAndRetryTest#aReplayIsCountedAsReplayedAndNotAsCommitted` | pending: run on the Mac |
| FR-09 key reuse | `engine/jdbc/JdbcTransferEngine.java#findReplay`, `api/ApiExceptionHandler.java#handleIdempotencyConflict` | S03-01 | `TransferContractTest#keyReusedWithAnotherAmountGives422IdempotencyKeyReusedAndMovesNothingMore`, `#keyReusedWithAnotherAccountPairGives422IdempotencyKeyReused` | pending: run on the Mac |
| FR-10 concurrent duplicates | `engine/jdbc/JdbcTransferEngine.java#replayAfterRace`, `#replayOrRethrow`, `engine/jdbc/SqlStates.java#isUniqueViolation` | none: covered by tests (the scenarios use distinct keys) | `TransferContractTest#concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`, `#concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`, `SqlStatesTest` (uniqueViolation tests) | pending: run on the Mac |
| FR-11 reconciliation | `service/AuditService.java`, `engine/jdbc/JdbcAuditEngine.java#reconcile`, `engine/jdbc/JdbcSql.java`, `engine/mongo/MongoAuditEngine.java`, `api/AuditController.java`, `scripts/db.sh` (`invariants`) | S03-01, S03-02, S03-03, S03-04, S03-05 | `ReconciliationTest` (all 8), `TransferContractTest#reconciliationHasEveryDocumentedFieldAndIsOkOnAHealthyFixture` | pending: run on the Mac |
| FR-12 admin reset | `admin/AdminController.java#reset`, `service/FixtureService.java`, `engine/jdbc/JdbcFixtureEngine.java` | S03-01..S03-12 (`fixture_reset`) | `AdminApiTest#resetWithoutTheExactConfirmValueGives400AndChangesNothing`, `#resetRangesAreEnforcedForAccountsAndBalance`, `#resetWithFewerAccountsDeletesTheExtraOnes`, `#resetEmptiesLedgerAndTransfersAndFreesTheIdempotencyKeys` | pending: run on the Mac |
| FR-13 stats | `admin/AdminController.java#stats`, `service/TransferMetrics.java` | S03-06, S03-07, S03-10 | `AdminApiTest#statsHaveThePoolAndTransfersSectionsWithEveryDocumentedKey`, `#statsCountCommittedAndReplayedTransfers`, `#statsResetZeroesEveryTransferCounter`, `#statsReportTheActivePersistenceAsJdbc`, `TransferContractTest#adminStatsReportTheActivePersistence` | pending: run on the Mac |
| FR-14 admin token | `admin/AdminAuth.java` | none: covered by tests | `AdminApiTest#aWrongOrMissingTokenGives401OnEveryAdminEndpointAndChangesNothing`, `#theWrongTokenIsNeverEchoedInTheErrorBody`, `AdminDisabledApiTest` (all 4) | pending: run on the Mac |
| FR-15 strategies | `engine/jdbc/JdbcTransferEngine.java`, `engine/jpa/JpaTransferEngine.java`, `domain/Strategy.java` | S03-03, S03-07, S03-11 | `TransferContractTest#everySupportedStrategyCompletesAHealthyTransferAndKeepsTheTotal`, `#pessimisticStrategyPreservesTheTotalUnderConcurrency`, `#optimisticStrategyPreservesTheTotalUnderConcurrency`, `#conditionalUpdateStrategyPreservesTheTotalUnderConcurrency`, `LabEndpointsTest#unsafeStrategyWorksForASingleUncontendedTransfer` | pending: run on the Mac |
| FR-16 isolation | `engine/jdbc/JdbcTransferEngine.java` (template per level), `engine/jpa/JpaTransferEngine.java` | S03-03, S03-08 | `UnsafeAndIsolationTest#theSameUnsafePairAtRepeatableReadIsRetriedAndEndsConsistent`, `#theSameUnsafePairAtSerializableIsRetriedAndEndsConsistent`, `TransferContractTest#labTransferEchoesStrategyAndIsolationAndUsesTheDefaultsWhenOmitted` | pending: run on the Mac; check C-05 |
| FR-17 lock order | `engine/jdbc/JdbcTransferEngine.java#debitFirst`, `engine/jpa/JpaTransferEngine.java#firstId`, `domain/LockOrder.java` | S03-06 | `DeadlockAndRetryTest#oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit`, `#lockOrderIdNeverDeadlocksForTheSameOppositePair`, `#pessimisticWithLockOrderIdNeverDeadlocksEither` | pending: run on the Mac; check C-07 |
| FR-18 retry policy | `service/TransferService.java`, `service/RetryPolicy.java` | S03-06, S03-07 | `RetryPolicyTest` (all 10), `DeadlockAndRetryTest#theDeadlockVictimNeededMoreThanOneAttempt`, `#anUncontendedTransferNeedsNoRetryAndIsCountedAsCommitted` | pending: run on the Mac |
| FR-19 retryable classification | `engine/jdbc/SqlStates.java`, `domain/RetryableTransferException.java` | S03-06 | `SqlStatesTest` (all 14), `DeadlockAndRetryTest#anInjectedFailureIsNotRetried` | pending: run on the Mac; check C-06 |
| FR-20 error mapping | `api/ApiExceptionHandler.java` | S03-06 part C, S03-10 | `RetryExhaustionTest` (all 3), `ApiErrorShapeTest#theStatusFieldMatchesTheHttpStatusForEveryErrorKind` | pending: run on the Mac; the 504 mapping is not forced by any scenario (known defect 54) |
| FR-21 bounded waits | `application.properties`, `compose.yaml` | S03-10 | none: no automated test forces a pool timeout (pending test, [10](10-TESTING.md)); `RetryExhaustionTest` covers the retry bound | pending: run on the Mac; check C-20 |
| FR-22 lab transfers | `lab/LabController.java#transfer` | S03-05, S03-07 | `LabEndpointsTest#labTransferRejectsUnknownStrategyIsolationLockOrderAndFailAt`, `#labTransferRejectsGapMsOutsideZeroToTwoThousandOrNotANumber`, `#labTransferEchoesTheEffectiveOptions`, `#nonTransactionalModeIsRefusedByTheJdbcAdapter`, `TransferContractTest#unsupportedStrategiesAreRefusedWith400UnsupportedOptionAndWriteNothing` | pending: run on the Mac |
| FR-23 isolation probe | `lab/IsolationProbe.java`, `lab/LabController.java#isolationProbe` | S03-08 | `UnsafeAndIsolationTest#nonRepeatableReadIsObservedAtReadCommitted`, `#nonRepeatableReadIsPreventedAtRepeatableRead`, `#nonRepeatableReadIsPreventedAtSerializable`, `#writeSkewHappensAtRepeatableReadAndBothTransactionsCommit`, `#writeSkewHappensAtReadCommitted`, `#writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001`, `#invalidProbeParametersGive400` | pending: run on the Mac |
| FR-24 statement and plan lab | `lab/LabController.java#statement`, `src/main/resources/db/lab/plan-lab.sql`, `scripts/seed-plan-lab.sh`, `scripts/db.sh` (`plan`) | S03-09 | `LabEndpointsTest#statementEndpointAnswers404PlanLabNotSeededWhenThePlanTablesAreMissing`, `#indexedAndUnindexedStatementsReturnTheSameRowCountForTheSameAccount`, `#statementEndpointValidatesItsParameters` | pending: run on the Mac; check C-10 |
| FR-25 lab gate | `api/LabDisabledController.java`, `lab/LabController.java` | none: covered by tests | `SecureDefaultsTest#labEndpointsAnswer404WhenLabModeIsOff`, `LabEndpointsTest#persistenceEndpointDescribesTheJdbcAdapter`, `TransferContractTest#labPersistenceAdvertisesTheNameAndTheSupportedStrategies` | pending: run on the Mac |
| FR-26 startup refusal | `config/EngineConfig.java`, `service/TransferService.java` (constructor) | none: covered by tests | `SecureDefaultsTest#unsafeStrategyAsDefaultFailsStartupWhileLabModeIsOff`, `#lockOrderRequestAsDefaultFailsStartupWhileLabModeIsOff`, `#theSameFlawedDefaultsStartWhenLabModeIsOn`, `#anInvalidPersistenceValueFailsStartup` | pending: run on the Mac |
| FR-27 adapter selection | `engine/jdbc/*`, `engine/jpa/*`, `engine/mongo/*`, `port/*` | S03-11, S03-12 | `JdbcTransferContractTest`, `JpaTransferContractTest` (43 inherited tests each), `MongoTransferContractTest` (opt-in) | pending: run on the Mac |
| FR-28 JPA adapter | `engine/jpa/JpaTransferEngine.java`, `engine/jpa/AccountEntity.java` | S03-11 | `JpaTransferContractTest` (43 inherited tests), `TransferContractTest#optimisticStrategyPreservesTheTotalUnderConcurrency` | pending: run on the Mac; check C-12, known defect 58 |
| FR-29 MongoDB adapter | `engine/mongo/MongoTransferEngine.java`, `engine/mongo/MongoConfig.java`, `db/mongo/*` | S03-12 | `MongoTransferContractTest#nonTransactionalFailureAfterDebitLeavesTheDebitAndReconciliationReportsIt` plus the 43 inherited tests (opt-in) | pending: run on the Mac; UNVERIFIED (checks C-13, C-14) |
| FR-30 schema | `src/main/resources/db/schema.sql` | none: covered by tests | `SchemaConstraintsTest` (all 16) | pending: run on the Mac |
| FR-31 error body, request id | `api/ApiError.java`, `api/ApiExceptionHandler.java`, `api/RequestContextFilter.java` | none: covered by tests | `ApiErrorShapeTest` (all 9), `SecureDefaultsTest#errorBodiesNeverContainDatabaseOrJavaInternals` | pending: run on the Mac |
| FR-32 lab tools | `lab/TransferClient.java`, `lab/LoadGenerator.java`, `lab/Cli.java` | S03-02..S03-07, S03-10 | none: command-line tools with no unit tests (known defect 56) | pending: run on the Mac (scenario result files) |
| FR-33 scripts | `scripts/*.sh`, `scenarios/*.sh` | all | none: no shell test framework; `bash -n` syntax check in [02 Setup](02-SETUP.md) | pending: run on the Mac; check C-16 |
| FR-34 counters | `service/TransferMetrics.java`, `service/TransferService.java` | S03-06, S03-07 | `DeadlockAndRetryTest#aReplayIsCountedAsReplayedAndNotAsCommitted`, `AdminApiTest#statsCountCommittedAndReplayedTransfers` | pending: run on the Mac |
| NFR-01 loopback | `application.properties` (`server.address`), `compose.yaml` (`127.0.0.1:20302:5432`, `127.0.0.1:20303:27017`) | S03-01 (health) | `SecureDefaultsTest#theServerIsBoundToTheLoopbackAddress` | pending: run on the Mac (`lsof`) |
| NFR-02 secure defaults | `config/EngineConfig.java`, `admin/AdminAuth.java`, `api/LabDisabledController.java`, `application.properties` | none: covered by tests | `SecureDefaultsTest` (all 9), `AdminDisabledApiTest` (all 4) | pending: run on the Mac |
| NFR-03 no secrets | `scripts/db-up.sh`, `scripts/start.sh`, `scripts/lib.sh`, `compose.yaml`, `db/init/10-roles-and-schemas.sh`, `config/PocketBankProperties.java` | none: static property | `AdminApiTest#theWrongTokenIsNeverEchoedInTheErrorBody` (response side only) | pending: run on the Mac; check C-17 |
| NFR-04 bounded waits | `application.properties`, `service/TransferService.java`, `lab/IsolationProbe.java` | S03-06, S03-10 | `RetryExhaustionTest`, `RetryPolicyTest` | pending: run on the Mac |
| NFR-06 determinism | `src/test/java/.../support/*` | none | `Concurrent`, `Waits`, `AbstractPocketBankTest` support classes used by the test classes | pending: run on the Mac |
| NFR-13 recoverability | `application.properties`, `scripts/reset.sh` | S03-10 | `RetryExhaustionTest#aSerializationVictimGets503TryAgainAndTheSameKeyThenSucceeds` | pending: run on the Mac |
| INV-TOTAL, INV-NONNEG, INV-LEDGER, INV-PAIRED | `engine/jdbc/JdbcTransferEngine.java`, `engine/jdbc/JdbcAuditEngine.java`, `db/schema.sql` | S03-01, S03-02, S03-04, S03-05, S03-07 | see section 6 | pending: run on the Mac |
| INV-IMMUTABLE | `db/schema.sql` (trigger function `pb_ledger_immutable`) | none: covered by tests | `SchemaConstraintsTest` (three tests), `ReconciliationTest#ledgerRowsCannotBeDeletedToHideACorruption` | pending: run on the Mac; check C-11 |
| INV-ONCE | `db/schema.sql`, `engine/jdbc/JdbcTransferEngine.java` | S03-01, S03-05 | see section 6 | pending: run on the Mac |
| Lost update baseline (AC-08) | `engine/jdbc/JdbcTransferEngine.java#unsafeReadModifyWrite` | S03-03 | `UnsafeAndIsolationTest` (first six tests) | pending: run on the Mac; probabilistic without `gapMs` (known defect 14) |
| Locking strategies (AC-09) | `engine/jdbc/JdbcTransferEngine.java`, `engine/jpa/JpaTransferEngine.java`, `lab/TransferClient.java` | S03-07 | `TransferContractTest` strategy tests, `DeadlockAndRetryTest#optimisticConflictsAreCountedAndTheTotalIsPreserved` | pending: run on the Mac |
| Isolation comparison (AC-10) | `lab/IsolationProbe.java` | S03-08 | `UnsafeAndIsolationTest` (probe tests) | pending: run on the Mac |
| Lock wait and timeouts (AC-12) | `application.properties`, `lab/LabController.java` (`gapMs`), `scripts/db.sh` (`locks`) | S03-10 | none: measurement scenario | pending: run on the Mac |

Coverage audit (static): every FR has an implementation file; FR-21 (bounded waits), FR-32 (tools) and FR-33 (scripts) have no
automated test (a timeout forced against a real pool and the command-line tools have no test framework; recorded in
[10](10-TESTING.md) and in [17 section 8](17-VERIFICATION.md) items 54 and 56). `TransferToolsTest` was not written (known
defect 56). The test count (161 declared `@Test` in 14 classes that declare tests; 203 executions without MongoDB, 247 with it) was
recounted by reading the sources; the generation brief's figures match.

### 8.1 Case coverage required by the specification (section 7)

| Case | Covered by | Applicable? |
|---|---|---|
| Happy path | `TransferContractTest#healthyTransferMovesMoneyAndReturnsTheCreatedShape`, `#ledgerShowsDebitThenCreditWithBalanceAfter`; S03-01 | Yes |
| Invalid input | `TransferContractTest` validation tests, `AdminApiTest#resetRangesAreEnforcedForAccountsAndBalance`, `LabEndpointsTest#statementEndpointValidatesItsParameters`, `SchemaConstraintsTest` | Yes |
| Concurrency or contention | `TransferContractTest#concurrentMixedTransfersKeepTheTotalAndReconcile` and the three strategy tests (barriers), `UnsafeAndIsolationTest`, `DeadlockAndRetryTest`; S03-02, S03-03, S03-04, S03-06, S03-07 | Yes |
| Dependency failure | `RetryExhaustionTest` (a deadlock or serialization victim that exhausts its attempts), injected failure tests; S03-05, S03-10 | Partly: pool exhaustion and lock waits are scenario-only and REPORTED; a stopped database container is not scripted (manual drill in [21](21-MIGRATION-AND-EVOLUTION.md)); tests fail loudly when the database is unreachable |
| Recovery | `RetryExhaustionTest#aSerializationVictimGets503TryAgainAndTheSameKeyThenSucceeds`; S03-05 (same key commits after a rollback), S03-06 part C, S03-10; restart keeps balances; `reset.sh --yes` | Yes |
| Duplicate or retry | `TransferContractTest` replay and concurrent-duplicate tests, `RetryExhaustionTest`; S03-01 | Yes |
| Operational visibility | `AdminApiTest#statsHaveThePoolAndTransfersSectionsWithEveryDocumentedKey`, `db.sh activity\|locks\|plan\|invariants`, `/actuator/metrics`, thread dump, JFR; S03-06, S03-09, S03-10 | Yes |

## 9. Assumptions

Every assumption value is labelled; nothing here was measured.

| ID | Assumption | If it is false |
|---|---|---|
| AS-01 | The learner runs on an Apple Silicon Mac with Java 21, Maven 3.9.x, curl, system bash 3.2 and Docker Desktop with Compose v2 | Re-read [02](02-SETUP.md); versions differ in `jfr print` layout and driver behaviour (checks C-05, C-06, C-20) |
| AS-02 | Spring Boot 4.0.0 resolves from Maven Central with the starters in `pom.xml` (`spring-boot-starter-webmvc`, `-jdbc`, `-data-jpa`, `-actuator`, `-test`), the PostgreSQL driver and `mongodb-driver-sync` are managed by the parent, and Spring 7, Hibernate 7, Jackson 3 and Hikari 7 behave as the code assumes | Adjust `pom.xml` and fix compile errors (checks C-01, C-04, C-05, C-12, C-14; known defect 22) |
| AS-03 | `postgres:16` has an ARM64 variant, ships psql 16 (the init script uses `\getenv`, psql 15 and later) and starts healthy within 90 seconds with 512 MiB | Checks C-02, C-03, C-18; raise the Docker Desktop memory or pin another tag |
| AS-04 | The first build and the image pull have internet access; later runs can be offline | `mvn dependency:go-offline`, `docker pull postgres:16` while online |
| AS-05 | One experiment runs at a time on an otherwise quiet machine; a fanless laptop may throttle, so timings vary | Repeat runs and record the variation ([11](11-PERFORMANCE.md)) |
| AS-06 | Ports 20301, 20302 and (with the profile) 20303 are free and no other PostgreSQL uses 20302 | `db-up.sh` stops with a clear message; free the port (check C-08) |
| AS-07 | The default isolation level READ COMMITTED is what PostgreSQL gives every default transfer; `REPEATABLE_READ` and `SERIALIZABLE` are chosen only through the lab options or start flags and are always retried on 40001 | Without the retry loop a 40001 would be a 503, not a retry ([04](04-CONCEPTS.md)) |
| AS-08 | One currency (INR), two to twenty accounts, balances up to 100000000 minor units, amounts up to 100000000; no fees, interest, overdraft or holds | Scope in section 10 |
| AS-09 | One application instance reads one clock (`Clock.systemUTC()`); the database and the application share the machine's time | With several instances, skewed clocks stamp rows inconsistently (see `config/ClockConfig.java`) |
| AS-10 | A transfer transaction holds two row locks for its whole duration and takes about 3-10 ms with no lab gap (ASSUMPTION for the arithmetic in [04](04-CONCEPTS.md) and [11](11-PERFORMANCE.md), never measured) | The ceilings `1 / hold` and `pool / hold` scale with the real hold time |
| AS-11 | The learner is the only user of the machine and the only person who can read `.run/`; anyone who can run `docker inspect` can read the container passwords | Treat `.run/` and the container environment as sensitive ([12](12-SECURITY.md), ADR-015, known defect 62) |
| AS-12 | The core 90-minute daily work excludes the optional extended experiments; load stays at or below 200 users locally; every illustrative figure (hold times, pool sizes, rates, balances) is an ASSUMPTION chosen to reproduce contention with small numbers | [16](16-DAILY-LESSONS.md) separates core from optional |
| AS-13 | The MongoDB variant is exercised only on demand: `mongo:7` has an ARM64 variant, a single-node replica set `rs0` initiates with the keyfile and root user created per run, and `mongodb-driver-sync` is managed by the Boot BOM | UNVERIFIED; checks C-13, C-14; the scenario is SKIPPED and the tests are SKIPPED without it |
| AS-14 | `deadlock_timeout=500ms`, `lock_timeout` 3 s and `statement_timeout` 5 s are honoured by PostgreSQL 16 as written in `compose.yaml` and the connection init SQL | Checks C-07, C-20; scenario timings and the deadlock evidence change |

## 10. Scope and exclusions

In scope: everything in sections 4 to 7.

Explicitly out of scope for Week 03 (see [17 section 8](17-VERIFICATION.md) item 19: single currency, no fees, no interest, no
overdraft, no holds, no account closing, one ledger entry pair per transfer, no external banking integration; the specification
places each of the following in a later week where applicable):

| Excluded | Reason |
|---|---|
| Multiple currencies, fees, interest, overdraft, holds, account closing, scheduled transfers | Item 19; the lab studies the transactional core, not banking features |
| Integration with an external bank, card network or payment provider, and payment compensation (saga) | No external banking integration by the spec; payment gateways and sagas are Weeks 05 and 10 |
| Customer authentication, sessions, JWT, tenant or record authorization | The account id is an opaque path or body value; identity is Week 19 |
| TLS, reverse proxy, rate limiting of admin guesses, request body size cap for JSON | Loopback only; known defects 20, 21 |
| Outbox, events, brokers, notifications, an asynchronous balance projection | Weeks 08, 11; the projection here is synchronous in the same transaction (mitigations for a hot account are design text, [04](04-CONCEPTS.md), [19](19-CAPACITY-PLANNING.md)) |
| Caches, replicas and read-your-writes, sharding and hot partitions | Weeks 13 and 14; only the connection-budget and hot-row arithmetic is here |
| Admission lanes, platform versus virtual threads, deadlines and cancellation | Week 02 did them; PocketBank runs platform threads and relies on Hikari, lock, statement and transaction timeouts |
| Million-user capacity model, k6 or JMeter | Week 15; the hand-written bounded `LoadGenerator` is used, 200 users at most |
| Database migrations with Flyway or Liquibase | ADR-016 explains `schema.sql` with idempotent DDL; Week 21 covers migration |
| Strict immutability audit controls (WORM storage, hash chains, signed ledgers) | Item 11: the trigger is a guard; the architecture portfolio and later weeks cover audit-grade ledgers |
| Spring Data repositories and Spring Data MongoDB | JDBC is primary, JPA uses a plain `EntityManager`, MongoDB uses the plain sync driver (ADR-010, ADR-011) |
| MongoDB least-privilege role, TLS, sharded transactions, change streams | Item 17; the Mongo variant uses the root user of a lab container (UNVERIFIED) |
| Production performance claims | Laptop results cannot prove production capacity ([CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)) |

## 11. Requirement-to-specification trace

Authority: [Senior_Architect_Claude_Master_Prompt_v3.md](../../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

### 11.1 Section 4A, Week 03 (PocketBank)

| Spec statement | Where satisfied |
|---|---|
| Business workflow: account holders transfer money; auditor reconciles ledger; no external banking integration | UC-04, UC-08; FR-05, FR-11; section 10 |
| Fixture: accounts A and B each INR 10,000; transfer INR 500; immutable ledger and balances | FR-01, FR-05, FR-30; INV-IMMUTABLE; AC-01; `ACC-A`, `ACC-B`, `1000000`, `50000` |
| Concurrent transfers preserve total INR 20,000 | AC-03; INV-TOTAL; S03-02 |
| Insufficient funds rejected | AC-04; FR-07; INV-NONNEG; S03-04 |
| Injected failure rolls back both legs | AC-05; FR-22; S03-05 |
| Opposite lock order produces controlled deadlock and retry | AC-06, AC-07; FR-17, FR-18, FR-19; S03-06 |
| Compare isolation and query plans | AC-10, AC-11; FR-23, FR-24; S03-08, S03-09 |

### 11.2 Sections 5, 7 and 7A.A to 7A.E

| Spec statement | Where satisfied |
|---|---|
| The 22 documents and the ADR set per week (section 5) | This folder: README, `docs/01` .. `docs/22`, `docs/adr/` with ADR-001 .. ADR-016 |
| Scripts `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, guarded `reset`; unique Compose project; bounded waits; no sudo; macOS-compatible | FR-33; `scripts/`; Compose project `pocketbank-w03`; NFR-09 |
| Intentionally flawed baseline, isolated and marked | FR-15, FR-26; `UNSAFE_READ_MODIFY_WRITE`, `LockOrder.REQUEST`, lab mode only |
| Acceptance matrix; happy path, invalid input, concurrency, dependency failure, recovery, duplicate, visibility | Sections 8 and 8.1 |
| Real PostgreSQL for locking and isolation tests, not H2 | NFR-06; ADR-002, ADR-013 |
| Deterministic concurrency barriers, not only sleeps | NFR-06; `Concurrent`, `CountDownLatch`, `CyclicBarrier` |
| Separate performance experiments from correctness assertions | NFR-05 |
| Scenario ID, business impact, prerequisites, commands, expected symptoms (predicted), hypotheses, fix, rollback, cleanup, production adaptation (7A.A) | Every `scenarios/S03-nn.sh` header; [09 Scenarios](09-SCENARIOS.md) |
| Blank measured-results tables, illustrative calculations labelled (7A.A) | [11 Performance](11-PERFORMANCE.md); NFR-05, NFR-12 |
| Technology comparisons, capacity planning, incidents, migration, decision defence (7A.B) | [18](18-TECHNOLOGY-COMPARISONS.md), [19](19-CAPACITY-PLANNING.md), [20](20-INCIDENTS-AND-RCA.md), [21](21-MIGRATION-AND-EVOLUTION.md), [22](22-DECISION-DEFENSE.md) |
| 7A.C row 03: JDBC versus JPA; indexed versus unindexed; isolation levels; optimistic versus pessimistic; PostgreSQL versus MongoDB replica-set transfer variant with invariant tests, retry and transaction semantics; no claim that MongoDB lacks ACID | FR-15..FR-17, FR-23, FR-24, FR-27..FR-29; S03-03, S03-07, S03-08, S03-09, S03-11, S03-12; ADR-006, ADR-010, ADR-011 |
| 7A.D item 2: slow and unindexed queries and lock contention raise connection hold time; transaction scope | FR-21, FR-24; S03-09, S03-10; [04 Concepts](04-CONCEPTS.md) (hold time, query plans) |
| 7A.D item 5 (connection-budget arithmetic only) | NFR-08; [19](19-CAPACITY-PLANNING.md); [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) |
| 7A.D item 7 analogue: a hot account serialises on one row lock | AC-09; known defect 13; [04 Concepts](04-CONCEPTS.md), [11](11-PERFORMANCE.md), [19](19-CAPACITY-PLANNING.md) (design text: split balances, ledger-only append with an asynchronous projection, batching) |
| 7A.D items 1, 3, 4, 5 (replica parts), 6, 8 | Not applicable here, hosted in Weeks 02, 13, 14, 11, 12, 15, 20 (section 10) |
| 7A.E completion gates and coverage audit | [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md); [17 Verification](17-VERIFICATION.md) |

## 12. Traceability pointers

- Scenario detail: [09 Scenarios](09-SCENARIOS.md). Test detail: [10 Testing](10-TESTING.md). Week map: [SCENARIO_COVERAGE](../SCENARIO_COVERAGE.md).
- Check definitions and the known-defects list: [17 Verification](17-VERIFICATION.md) (sections 4 and 8).
- Decisions: [ADR index](adr/README.md); ADR-003 (FR-02), ADR-004 (INV-LEDGER, INV-IMMUTABLE, INV-TOTAL), ADR-005 (FR-05,
  FR-07, FR-17), ADR-006 (FR-15), ADR-007 and ADR-008 (FR-16, FR-18, FR-19), ADR-009 (INV-ONCE, FR-08..FR-10), ADR-010 (FR-27,
  FR-28), ADR-011 (FR-29), ADR-012 (FR-11), ADR-013 (NFR-06), ADR-014 (NFR-01, NFR-02), ADR-015 (NFR-03), ADR-016 (FR-30).
- Concepts behind each invariant: [04 Concepts](04-CONCEPTS.md); architecture: [03 Architecture](03-ARCHITECTURE.md).
