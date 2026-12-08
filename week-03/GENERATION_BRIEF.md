# Week 03 generation brief: PocketBank design contract and documentation template

This file is BOTH the design contract that code, test, script and scenario authors follow AND the brief for the documentation
authors. The documentation rules (22 documents, ADR template, honesty labels, link depths) are those of
[../week-01/GENERATION_BRIEF.md](../week-01/GENERATION_BRIEF.md) sections 0, 2 (replace the check IDs with section 6 below) and 3, and the
finished Week 02 documents in [../week-02/docs/](../week-02/docs/) are the depth and style reference (same file names).
Authority: [../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md](../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md)
(sections 4A Week 03, 5, 7, 7A.A-E, the Week 03 business case, 7A.C row 03, 7A.D items 2, 5, 7).

Status of everything in this folder: GENERATED / NOT EXECUTED. Nothing was compiled, started, tested or measured. Never claim a
pass. Label numbers PREDICTED, ILLUSTRATIVE, ESTIMATE or UNVERIFIED. Fictional data only, all money simulated. No secrets anywhere.

Layout rule (user, standing): everything for this week lives in `week-03/`; repository-wide files live in `00-foundation/`; nothing
is created directly in `senior-architect/`. Links from `week-03/docs/*.md` to foundation files use `../../00-foundation/X.md`; from
`week-03/README.md` use `../00-foundation/X.md`; from `week-03/docs/adr/*.md` use `../../../00-foundation/X.md`. The parent folder
name contains a space: quote paths. Week 02 (`../week-02/`) is a read-only template: copy and adapt its scripts and tools, never edit it.

## 1. Project facts

- Fictional retail bank "PocketBank". Account holders transfer money; an auditor reconciles the ledger; no external banking system.
  Fixture (mandatory): accounts `ACC-A` ("Asha Rao") and `ACC-B` ("Bala Iyer"), each INR 10,000.00 = `1000000` minor units (paise);
  the standard transfer is INR 500.00 = `50000` minor units. Immutable ledger, balances kept as a projection. Total across all
  accounts is INR 20,000.00 = `2000000` and never changes (INV-TOTAL). Optional extra accounts `ACC-C`, `ACC-D`, ... (up to 20 accounts
  in total, same opening balance) for contention comparisons, created by the admin reset (`accounts=N`).
- Money is a `long` of minor units (paise) in Java, `bigint` in PostgreSQL, a JSON number in the API, `NumberLong` in MongoDB.
  Never `double`/`float`. Currency is the constant `INR`; amounts are 1..100000000 minor units.
- Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED; Spring Framework 7, Hibernate 7, Jackson 3, JUnit 6, Hikari 7), Spring MVC,
  `JdbcClient` + `TransactionTemplate` for the primary adapter, JPA/Hibernate (plain `EntityManager`, no Spring Data repositories)
  for the comparison adapter, `mongodb-driver-sync` (no Spring Data MongoDB, no Boot Mongo starter) for the document variant,
  PostgreSQL 16 in Docker Compose (real database; never H2), MongoDB 7 single-node replica set under the Compose profile `mongo`
  (needed because MongoDB multi-document transactions require a replica set; no claim that MongoDB lacks ACID). Maven, no wrapper.
- Ports (rule `20000 + week*100 + n`): app 20301, PostgreSQL 20302, MongoDB 20303. All bound to 127.0.0.1. Compose project
  `pocketbank-w03`, containers `pocketbank-w03-db` and `pocketbank-w03-mongo`, volumes `pocketbank-w03-pgdata`, `pocketbank-w03-mongodata`.
  Only ONE application instance runs at a time (the adapter is chosen at start: `start.sh --persistence jdbc|jpa|mongo`).
- PostgreSQL database `pocketbank`, schemas `pocketbank` (application) and `pocketbank_test` (tests). Roles: `pocketbank_admin`
  (superuser created by the image; password `PB_DB_ADMIN_PASSWORD`) and `pocketbank_app` (owner of both schemas, not superuser,
  member of `pg_monitor`; password `PB_DB_PASSWORD`). Server setting `deadlock_timeout=500ms` is passed in `compose.yaml`
  (`-c deadlock_timeout=500ms`) so the deadlock scenario finishes quickly (the PostgreSQL default is 1 s); `max_connections=100`.
- MongoDB: database `pocketbank` (collections `accounts`, `transfers`, `ledger_entries`), replica set `rs0` with one member, root user
  `pb_mongo_admin` created from env `PB_MONGO_ROOT_PASSWORD`, replica-set keyfile content generated per run into
  `.run/mongo-keyfile-content` (mode 600) and handed to the container through env `PB_MONGO_KEYFILE_CONTENT` (the container command writes it
  to `/tmp/keyfile`, `chmod 400`, `chown mongodb`, then starts `mongod --replSet rs0 --keyFile /tmp/keyfile --bind_ip_all`). Host access
  only through `127.0.0.1:20303`; client URI `mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true` with the password
  supplied from the environment (`PB_MONGO_ROOT_PASSWORD`, never inside a URI that is logged or put on a command line). The whole Mongo
  stack is UNVERIFIED (check C-13, C-14): label it everywhere. A healthcheck script `db/mongo/init-replset.sh` (or equivalent) runs
  `rs.initiate` once.
- All secrets (`.run/db-admin-password`, `.run/db-app-password`, `.run/mongo-root-password`, `.run/mongo-keyfile-content`, `.run/admin-token`)
  are generated randomly by the scripts, mode 600, passed only through environment variables or stdin, never argv, never committed,
  never in `env.example`. The container environment and `docker inspect` expose them locally; say so.
- Admin token: header `X-Admin-Token`, env `PB_ADMIN_TOKEN` / property `pocketbank.admin.token`; 503 `admin_disabled` while empty, 401 when
  wrong, constant-time compare; sent via `curl -K -` stdin config, never argv (same helpers as Week 02).
- Persistence selection: property `pocketbank.persistence` = `jdbc` (default) | `jpa` | `mongo`. The reads used by the auditor
  (`accounts`, `ledger`, `reconciliation`) and the fixture reset use plain SQL (`JdbcClient`) for `jdbc` AND `jpa` (same tables, shared
  DataSource); only the TRANSFER write path differs between `jdbc` and `jpa`. `mongo` has its own engine for all three.

## 2. Package and file map (`src/main/java/com/senior/pocketbank`)

Files marked (S) are written by the coordinator before the authors start (exact contents on disk; do not change signatures).

- `PocketBankApplication` (M1)
- `domain/` (S): `Strategy`, `Isolation`, `LockOrder`, `FailAt`, `Account`, `LedgerEntry`, `TransferCommand`, `TransferOptions`,
  `TransferResult`, `AccountRecon`, `Reconciliation`, exceptions `InsufficientFundsException`, `UnknownAccountException`,
  `IdempotencyConflictException`, `InjectedFailureException`, `UnsupportedOptionException`, `RetryableTransferException` (with
  nested enum `Kind`: `SERIALIZATION`, `DEADLOCK`, `VERSION_CONFLICT`, `LOCK_TIMEOUT`, `MONGO_TRANSIENT`).
- `port/` (S): `TransferEngine` (ONE attempt in ONE transaction; no retry inside), `AuditEngine`, `FixtureEngine`.
- `config/` (M1): `PocketBankProperties` (typed `pocketbank.*`), `ClockConfig` (singleton `Clock.systemUTC()`), `EngineConfig`
  (startup validation: `pocketbank.persistence` must be jdbc|jpa|mongo; `UNSAFE_READ_MODIFY_WRITE`, `LockOrder.REQUEST`, `gapMs`, `failAt`
  as DEFAULTS are refused with `IllegalStateException` unless `pocketbank.lab.enabled=true`; retry settings validated).
- `engine/jdbc/` (M1): `JdbcSql` (all SQL text in one class), `JdbcTransferEngine` (`@ConditionalOnProperty(name="pocketbank.persistence",
  havingValue="jdbc", matchIfMissing=true)`), `JdbcAuditEngine` and `JdbcFixtureEngine` (`@ConditionalOnExpression("'${pocketbank.persistence:jdbc}' != 'mongo'")`).
- `engine/jpa/` (M2): entities `AccountEntity` (`@Version long version`), `TransferEntity`, `LedgerEntryEntity`; `JpaTransferEngine`
  (`@ConditionalOnProperty(name="pocketbank.persistence", havingValue="jpa")`).
- `engine/mongo/` (M2): `MongoConfig` (`MongoClient` bean, only when `pocketbank.persistence=mongo`), `MongoTransferEngine`,
  `MongoAuditEngine`, `MongoFixtureEngine` (all `@ConditionalOnProperty(name="pocketbank.persistence", havingValue="mongo")`).
- `service/` (M1): `TransferService` (validation, retry loop with full-jitter backoff, metrics, maps exceptions), `TransferMetrics`
  (atomic counters), `AuditService`, `FixtureService`.
- `api/` (M1): `ApiError(status, error, message)`, `ApiException(status, code, message[, retryAfterSeconds])`, `ApiExceptionHandler`,
  `RequestContext` + `RequestContextFilter` (request id from `X-Request-Id` or generated; response header echoed), `Ids` (id parsing),
  controllers `AccountController`, `TransferController`, `AuditController`.
- `admin/` (M1): `AdminAuth`, `AdminController`.
- `lab/` (M1 for the controllers, M3 for the tools): `LabController` (exists only with `pocketbank.lab.enabled=true`, else 404),
  `IsolationProbe`; command-line tools with their own `main`, no Spring: `Cli`, `LoadGenerator`, `TransferClient`.
- Resources: `application.properties`, `db/schema.sql`, `db/lab/plan-lab.sql` (not run automatically).
- Other: `compose.yaml`, `db/init/10-roles-and-schemas.sh`, `db/mongo/` helper files, `env.example`.

## 3. PostgreSQL schema (`src/main/resources/db/schema.sql`, executed by `spring.sql.init.mode=always`, idempotent, `IF NOT EXISTS`)

```
accounts(id text primary key check (id ~ '^[A-Za-z0-9-]{1,32}$'), holder text not null, currency text not null default 'INR' check (currency = 'INR'),
         balance_minor bigint not null check (balance_minor >= 0), opening_minor bigint not null check (opening_minor >= 0),
         version bigint not null default 0, updated_at timestamptz not null)
transfers(id uuid primary key, idempotency_key text not null unique, from_account text not null references accounts(id),
          to_account text not null references accounts(id), amount_minor bigint not null check (amount_minor > 0),
          created_at timestamptz not null, check (from_account <> to_account))
ledger_entries(id bigserial primary key, transfer_id uuid not null references transfers(id), account_id text not null references accounts(id),
               direction text not null check (direction in ('DEBIT','CREDIT')), amount_minor bigint not null check (amount_minor > 0),
               balance_after_minor bigint not null check (balance_after_minor >= 0), created_at timestamptz not null,
               unique (transfer_id, direction))
create index if not exists ledger_entries_account on ledger_entries (account_id, id desc)
-- immutability: trigger function pb_ledger_immutable() raises an exception (SQLSTATE 'P0001', message 'ledger_entries is append-only');
-- BEFORE UPDATE OR DELETE trigger on ledger_entries FOR EACH ROW. The same trigger on transfers. TRUNCATE is NOT blocked (only the owner
-- role can do it, and only the fixture reset does); say so honestly in the docs: immutability here is a guard, not an audit-grade control.
lab_joint(id text primary key, balance_minor bigint not null)   -- NO per-row check, used only by the write-skew probe
```
`db/lab/plan-lab.sql` (idempotent, run by `scripts/seed-plan-lab.sh`, also as `pocketbank_app`): tables `plan_entries_noidx` and
`plan_entries_idx` with identical columns `(id bigint, account_id text, amount_minor bigint, created_at timestamptz)` filled with 100000
rows from `generate_series` across 1000 account ids (`PL-0001`..`PL-1000`), a btree index `plan_entries_idx_account (account_id, id desc)` on the second
table only, then `ANALYZE` both. The statement is deterministic (no `random()`; use arithmetic on the series value).

Invariants (named; tests and `reconcile` check them):
- `INV-TOTAL` sum of all balances = sum of all opening balances (`2000000` for the default fixture);
- `INV-NONNEG` no balance below zero (also a CHECK);
- `INV-LEDGER` per account: `opening + sum(CREDIT) - sum(DEBIT) = balance`;
- `INV-PAIRED` every transfer has exactly one DEBIT and one CREDIT entry of the transfer's amount;
- `INV-IMMUTABLE` ledger rows cannot be updated or deleted by the application role;
- `INV-ONCE` one idempotency key moves money at most once.

## 4. Behaviour contract

Error body for every failure: `{"status":422,"error":"insufficient_funds","message":"..."}` (fields `status`, `error`, `message`).

| Endpoint | Success | Failures |
|---|---|---|
| `GET /accounts` | 200 `[{"id","holder","currency","balanceMinor","version"}]` ordered by id | |
| `GET /accounts/{id}` | 200 one account | 404 `unknown_account`; 400 `invalid_request` bad id |
| `GET /accounts/{id}/ledger?limit=20` | 200 `[{"id","transferId","accountId","direction","amountMinor","balanceAfterMinor","createdAt"}]` newest first, `limit` 1..200 | 404; 400 |
| `POST /transfers`, header `Idempotency-Key` (8-64 chars `[A-Za-z0-9_-]`), body `{"from":"ACC-A","to":"ACC-B","amountMinor":50000}` | 201 `{"transferId","from","to","amountMinor","fromBalanceMinor","toBalanceMinor","replayed":false,"attempts":1}`; 200 with `replayed:true` for a known key with the SAME from/to/amount | 400 `invalid_request` (missing header or body, same account, amount outside 1..100000000, bad ids); 404 `unknown_account`; 422 `insufficient_funds`; 422 `idempotency_key_reused` (same key, different from/to/amount); 503 `try_again` + `Retry-After: 1` (retry attempts exhausted; money did NOT move; same key may be retried); 503 `db_busy` (no connection within Hikari's timeout, or the Mongo server unreachable; a lock timeout 55P03 is RETRIED and, when attempts are exhausted, answers `try_again`, see 17 section 8 item 50); 504 `deadline_exceeded` (statement or transaction timeout) |
| `GET /audit/reconciliation` | 200 `{"ok","totalBalanceMinor","totalOpeningMinor","totalOk","ledgerEntries","unpairedTransfers","accounts":[{"id","balanceMinor","openingMinor","creditsMinor","debitsMinor","expectedMinor","ok"}]}` | |
| `POST /admin/fixture/reset?balanceMinor=1000000&accounts=2&confirm=RESET-POCKETBANK` (token) | 200 `{"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}`; truncates ledger and transfers of THIS schema/database only, upserts `ACC-A`, `ACC-B`, then `ACC-C`.. up to `accounts` (2..20, balance 0..100000000), deletes accounts beyond that | 400 without the exact confirm or out-of-range values; 401/503 |
| `GET /admin/stats` (token) | 200 `{"persistence","pool":{"active","idle","pending","total","max"},"transfers":{"attempts","committed","replayed","retries","insufficientFunds","serializationFailures","deadlocks","versionConflicts","lockTimeouts","mongoTransient","exhausted","injectedFailures"}}` | 401/503 |
| `POST /admin/stats/reset` (token) | 200 `{"reset":true}` zeroes the transfer counters | 401/503 |

Account ids in `from`/`to`/paths match `[A-Za-z0-9-]{1,32}`; ids that do not exist give 404 (never 500).

Lab endpoints (exist only with `pocketbank.lab.enabled=true`; otherwise 404; loopback only; no token, same posture as Week 02):
- `POST /lab/transfers`, same headers and body as `/transfers` plus optional `"strategy"` (default `CONDITIONAL_UPDATE`), `"isolation"`
  (`READ_COMMITTED` | `REPEATABLE_READ` | `SERIALIZABLE`, default `READ_COMMITTED`), `"lockOrder"` (`ID` | `REQUEST`, default `ID`), `"gapMs"` (0..2000,
  default 0, sleeps between the first and the second write or lock), `"failAt"` (`NONE` | `AFTER_DEBIT` | `AFTER_CREDIT` | `AFTER_LEDGER`, default `NONE`),
  `"transactional"` (default true; `false` is Mongo only). Response as `/transfers` plus `"strategy"`, `"isolation"`, `"lockOrder"`. Extra failure:
  500 `injected_failure` (all legs rolled back; JDBC/JPA/Mongo-transactional) and 400 `unsupported_option` (the active adapter cannot do it).
- `GET /lab/isolation-probe?scenario=non-repeatable-read|write-skew&isolation=READ_COMMITTED|REPEATABLE_READ|SERIALIZABLE` (JDBC only,
  uses two threads and two connections coordinated with barriers, never sleeps for ordering) returns
  `{"scenario","isolation","observations":{...},"anomalyObserved":true|false,"secondTransaction":"committed"|"aborted_40001"}`. `non-repeatable-read`: T1 reads
  `ACC-A` twice (before and after T2 commits a transfer to it); `anomalyObserved` = the two reads differ. `write-skew`: table `lab_joint` rows `J1`,`J2` with
  balance 100 each (reset by the probe); rule "the SUM must stay >= 0"; T1 and T2 each read both rows, each subtracts 150 from a DIFFERENT row if the sum minus 150 >= 0,
  both commit; `anomalyObserved` = final sum < 0. Under SERIALIZABLE one transaction aborts with 40001.
- `GET /lab/statement?account=PL-0007&variant=indexed|unindexed&limit=20` reads `plan_entries_idx` or `plan_entries_noidx`
  (`SELECT ... WHERE account_id = :a ORDER BY id DESC LIMIT :limit`) and returns `{"variant","account","rows":N,"serverNanos":N}`; 404 `plan_lab_not_seeded` when the tables do not exist.
- `GET /lab/persistence` returns `{"persistence","supportedStrategies":[...],"supportsNonTransactional":bool}`.

### Strategies (enum `Strategy`)

All run in ONE transaction at the requested isolation (JDBC/JPA) and perform: validate accounts exist (404), apply the money movement,
insert the `transfers` row and two `ledger_entries` rows (DEBIT then CREDIT), update `version` and `updated_at`.
- `CONDITIONAL_UPDATE` (default, correct): `UPDATE accounts SET balance_minor = balance_minor - :a, version = version + 1, updated_at = :now WHERE id = :from AND
  balance_minor >= :a` (0 rows: re-check existence, then `insufficient_funds`) and `UPDATE ... balance_minor = balance_minor + :a ...` for the target; the two updates run
  in lock order (see `LockOrder`), so when the lock order is `ID` the update on the smaller id runs first regardless of direction. Row locks are taken by the UPDATEs.
- `PESSIMISTIC`: `SELECT id, balance_minor FROM accounts WHERE id IN (:a, :b) ORDER BY id FOR UPDATE` (lock order `ID`: one statement, ordered; lock order `REQUEST`:
  two statements, `from` first then `to`, optional gap between them), check funds in Java, then plain updates.
- `OPTIMISTIC`: read both rows (no locks) with `version`, check funds, then `UPDATE ... SET balance_minor = :new, version = version + 1 WHERE id = :id AND version = :v`
  for each; any 0-row result throws `RetryableTransferException(VERSION_CONFLICT)` (the transaction rolls back; the service retries with backoff).
- `UNSAFE_READ_MODIFY_WRITE` (flawed baseline, lab only): read both balances without locks, check funds in Java, optional gap, then write ABSOLUTE values
  (`SET balance_minor = :newAbsolute`). Lost updates and money creation at READ COMMITTED; at REPEATABLE READ/SERIALIZABLE PostgreSQL aborts the second
  writer with 40001 (`RetryableTransferException(SERIALIZATION)`) and the retry makes it correct. This pair is the isolation demonstration.
`LockOrder.ID` (default): always the smaller account id first. `LockOrder.REQUEST` (lab only): `from` first, then `to`; with a `gapMs` between the two,
opposite-direction concurrent transfers (A to B and B to A) deadlock; PostgreSQL aborts one victim (SQLSTATE 40P01) after `deadlock_timeout`, the service retries
it (`DEADLOCK`) and both transfers finally commit. `failAt` throws `InjectedFailureException` after the named step inside the transaction.

JPA engine (`pocketbank.persistence=jpa`) supports `CONDITIONAL_UPDATE` (native `UPDATE ... WHERE balance_minor >= :a`), `PESSIMISTIC` (`em.find(..., PESSIMISTIC_WRITE)` in id
order), `OPTIMISTIC` (`@Version`: a stale write raises `OptimisticLockException`, mapped to `VERSION_CONFLICT`); `UNSAFE_READ_MODIFY_WRITE` -> `UnsupportedOptionException`.
Isolation is applied the same way (`TransactionTemplate.setIsolationLevel`). Mongo engine supports `CONDITIONAL_UPDATE` (`findOneAndUpdate` with a `balance >= amount` filter) and
`OPTIMISTIC` (version field in the filter), inside a `ClientSession` transaction (readConcern `snapshot`, writeConcern `majority`), and `transactional=false` (two independent
writes with NO session: with `failAt=AFTER_DEBIT` the debit stays, which the reconciliation reports as a broken `INV-LEDGER`/`INV-TOTAL`); the `isolation` and `lockOrder` fields are
ignored by Mongo and reported as such in the response (`"isolation":"SNAPSHOT"`); `PESSIMISTIC` and `UNSAFE_READ_MODIFY_WRITE` -> `UnsupportedOptionException` (400 `unsupported_option`).
Mongo transient errors (label `TransientTransactionError`, `WriteConflict`) -> `RetryableTransferException(MONGO_TRANSIENT)`.

### Retry policy (`TransferService`, `pocketbank.retry.*`)

At most `max-attempts` (default 5) attempts of `engine.transfer(...)`; between attempts sleep `random(0, min(max-backoff-ms, base-backoff-ms * 2^(attempt-1)))`
(full jitter; defaults 10 ms and 200 ms; `Thread.sleep` with interrupt handling). Only `RetryableTransferException` is retried; business errors, `InjectedFailureException`
and unknown exceptions are not. When attempts are exhausted: 503 `try_again`, counter `exhausted`. The same Idempotency-Key makes a client retry safe. The
total request budget is also bounded by the transaction timeout (5 s per attempt) so the worst case is bounded and documented.

Defaults (`application.properties`): `server.address=127.0.0.1`, `server.port=20301`, `spring.application.name=pocketbank`, Hikari `maximum-pool-size=10`,
`minimum-idle=10`, `connection-timeout=1000`, `pool-name=pocketbank`, `connection-init-sql=SET statement_timeout = 5000; SET lock_timeout = 3000` (or equivalent
JDBC URL options; lock timeout 55P03 maps to `RetryableTransferException(LOCK_TIMEOUT)` then 503), `spring.jpa.hibernate.ddl-auto=none`, `spring.jpa.open-in-view=false`,
`spring.sql.init.mode=always` with `spring.sql.init.schema-locations=classpath:db/schema.sql`, `pocketbank.persistence=jdbc`, `pocketbank.transfer.strategy=CONDITIONAL_UPDATE`,
`pocketbank.transfer.isolation=READ_COMMITTED`, `pocketbank.transfer.lock-order=ID`, `pocketbank.transaction-timeout-seconds=5`, `pocketbank.retry.max-attempts=5`,
`pocketbank.retry.base-backoff-ms=10`, `pocketbank.retry.max-backoff-ms=200`, `pocketbank.fixture.balance-minor=1000000`, `pocketbank.fixture.accounts=2`,
`pocketbank.lab.enabled=false`, `pocketbank.admin.token=` (empty), datasource URL `jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank` (env
`PB_DB_URL`, user `pocketbank_app`, password `${PB_DB_PASSWORD:}`), `pocketbank.mongo.uri=mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true`
(password from `PB_MONGO_ROOT_PASSWORD` through `MongoCredential`, never in the URI), `pocketbank.mongo.database=pocketbank`, actuator exposes only `health` and
`metrics`. Environment variables map by relaxed binding (`PB_` is NOT a Spring prefix: scripts pass `POCKETBANK_*` / `SPRING_*`; the application reads the
database password with `${PB_DB_PASSWORD:}` and the admin token with `${PB_ADMIN_TOKEN:}`).
At startup `FixtureService` seeds the fixture ONLY IF the `accounts` table is empty (idempotent). The transfer endpoint and the audit endpoints use one `Clock`.

## 5. Scripts, scenarios, tools

Scripts (`scripts/`, bash 3.2 compatible, invoked as `bash scripts/x.sh`; copy and adapt `../week-02/scripts/*` first; prefix `[pocketbank]`):
`lib.sh`, `_mvn.sh`, `db-up.sh` (generate passwords; `--mongo` also generates mongo secrets and starts the `mongo` profile and waits for the replica set), `start.sh`
(flags `--persistence jdbc|jpa|mongo`, `--lab`, `--pool N`, `--heap`, `--port`, `--strategy`, `--isolation`, `--lock-order` (the last two refused without `--lab` when unsafe/REQUEST),
`--max-attempts N`, `--jfr`; prints effective values), `stop.sh`, `health.sh`, `seed.sh` (fixture reset, `--accounts N`, `--balance MINOR`), `seed-plan-lab.sh`,
`test.sh` (`--mongo` runs the opt-in Mongo tests), `run-scenario.sh`, `load.sh`, `db.sh` (subcommands `psql`, `activity`, `invariants`, `plan`, `locks`, `mongo` (mongosh in the
container, UNVERIFIED)), `thread-dump.sh`, `jfr.sh`, `reset.sh` (destructive, explicit `--yes`, removes containers, volumes, `.run` secrets). Do NOT create a file named
`*.x`, backups or stray copies. Every script writes only below the project folder.

Scenarios `scenarios/S03-01.sh` .. `S03-12.sh` (each: preconditions, commands, assertions printed as `PASS`/`FAIL`, recovery, cleanup, result file in `.run/results/`):
- S03-01 healthy transfer: A to B 500 INR, balances 9,500 / 10,500, ledger shows one DEBIT and one CREDIT, idempotent replay is 200 `replayed:true`, reconciliation `ok`, total 20,000.
- S03-02 concurrent transfers preserve the total: 200 concurrent transfers (A to B and B to A mixed, 50000 minor each) with the default strategy; total stays `2000000`, no negative balance, ledger paired, reconciliation `ok`.
- S03-03 lost update baseline: `UNSAFE_READ_MODIFY_WRITE` at READ COMMITTED with a gap loses or creates money under concurrent transfers (`INV-TOTAL`/`INV-LEDGER` broken, reported by reconciliation);
  the same load at REPEATABLE READ and SERIALIZABLE aborts with 40001, retries, and ends consistent (assert for the correct runs, report the broken one; assert broken only deterministically: with `gapMs`
  and a barrier-like start the loss is practically certain, still label PREDICTED).
- S03-04 insufficient funds: 422, nothing written; 30 transfers of 50000 from an account holding 100000 in minor units, 10 at a time (`--concurrency 10` equals the Hikari pool size so a refusal cannot be a pool timeout; 17 section 8 item 71): exactly 2 commit, 28 get 422, balance never negative.
- S03-05 injected failure rolls back both legs: `failAt` AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER: 500 `injected_failure`, balances and ledger unchanged, reconciliation `ok`.
- S03-06 opposite lock order: `lockOrder=REQUEST` with a 200 ms gap, A to B and B to A at the same time: a deadlock is detected (counter `deadlocks` > 0 is the expected evidence, `pg_stat` log line), the service retries, both commit; the same pair with `lockOrder=ID` has zero deadlocks.
- S03-07 optimistic versus pessimistic versus conditional update under LOW contention (many accounts, random pairs) and HIGH contention (one hot account): counts of `retries`, `versionConflicts`, `exhausted`, committed, elapsed (report only; no numeric pass limits).
- S03-08 isolation levels: `/lab/isolation-probe` non-repeatable read at READ COMMITTED (anomaly) versus REPEATABLE READ (none); write skew at REPEATABLE READ (anomaly) versus SERIALIZABLE (aborted_40001).
- S03-09 query plans: `seed-plan-lab.sh`, `db.sh plan` runs `EXPLAIN (ANALYZE, BUFFERS)` for the statement query on both tables; assert `Seq Scan` for the unindexed table; for the indexed table expect `Index Scan` or `Bitmap`, assert softly (planner choice, UNVERIFIED); report timings.
- S03-10 slow query and statement timeout: a lab transfer holding row locks (`gapMs` 2000) while a second transfer on the same accounts waits; `lock_timeout` and `statement_timeout` evidence (`pg_stat_activity`, `db.sh locks`), `504`/`503` mapping, recovery.
- S03-11 JDBC versus JPA: restart with `--persistence jpa`, run the same S03-01/02/04/05 style contract checks and the same optimistic/pessimistic workload; compare statement counts via `pg_stat_statements` or logs (report), same invariants.
- S03-12 PostgreSQL versus MongoDB replica-set variant (`db-up.sh --mongo`, `start.sh --persistence mongo`): same transfer invariant tests; transactional run keeps invariants, `transactional=false` with `failAt=AFTER_DEBIT` breaks them (reported by reconciliation); retry labels counted as `mongoTransient`. Everything UNVERIFIED.

Tools in `lab/` (copy `../week-02/src/main/java/com/senior/phonerush/lab/{Cli,LoadGenerator}.java`, change the package and defaults): `LoadGenerator` (closed `--users` and open `--rate` models,
`--method`, `--header k=v` repeated, `--body`, `{n}` substitution in path and body, loopback-only guard, percentiles labelled optimistic), `TransferClient`
(`--base URL --transfers N --concurrency C --mode same-direction|opposite|mixed|hot-account|random-pairs --accounts N --amount MINOR [--lab-json '{"strategy":...}'] [--seed N]`
prints counts by HTTP status and error code, `committed`, `replayed`, `insufficient`, `try_again`, `other`, then total balance from `/accounts`; deterministic with `--seed`).

Tests need a real PostgreSQL: `scripts/test.sh` starts the Compose database and runs Maven with `POCKETBANK_TEST_JDBC_URL` (default
`jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test`), user `pocketbank_app`, password from `PB_DB_PASSWORD`. Tests use `java.net.http` and substring checks (no
JSON test library), barriers (`CountDownLatch`, `CyclicBarrier`) instead of sleeps, a shared abstract base that resets the fixture before each test, and run sequentially.
The same abstract contract test runs against `jdbc` and `jpa` (two subclasses with different `pocketbank.persistence`); the Mongo subclass is annotated
`@EnabledIfEnvironmentVariable(named = "POCKETBANK_TEST_MONGO_PASSWORD", matches = ".+")` and counted as SKIPPED, never as passed, when absent. An unreachable PostgreSQL
makes tests FAIL loudly (never skip).

## 6. Check IDs (defined in `17-VERIFICATION.md` section 4; do not renumber)

C-01 Boot 4.0.0 with `spring-boot-starter-webmvc`, `-jdbc`, `-data-jpa` (Hibernate 7), `-actuator`, `mongodb-driver-sync` resolve and start; C-02 `postgres:16` ARM64 variant starts; C-03 init
script creates roles and schemas; C-04 JSON output shapes (Jackson 3, `long` money as number); C-05 isolation levels reach PostgreSQL (`JdbcTransactionManager`/`JpaTransactionManager` with
`HibernateJpaDialect`, `SHOW transaction_isolation` inside a transaction); C-06 SQLSTATE 40001 and 40P01 translation (`CannotSerializeTransactionException`, `DeadlockLoserDataAccessException`,
or the cause-chain fallback); C-07 `deadlock_timeout=500ms` is honoured and a controlled deadlock is detected; C-08 ports free and Compose project name; C-09 `docker compose exec` psql with the
password taken from the container environment; C-10 `EXPLAIN (ANALYZE, BUFFERS)` output and planner choice (Seq Scan vs Index Scan); C-11 the append-only trigger rejects UPDATE and DELETE;
C-12 Hibernate `@Version` and `PESSIMISTIC_WRITE` SQL; C-13 `mongo:7` ARM64 image and one-node replica set with keyfile and auth; C-14 `mongodb-driver-sync` version managed by the Boot BOM and
transactions work; C-15 `local.server.port` and test discovery count; C-16 bash 3.2 compatibility; C-17 macOS `ps eww` and `docker inspect` secret exposure; C-18 Docker Desktop memory for two
database containers; C-19 relaxed binding of the admin token and datasource variables; C-20 `lock_timeout`/`statement_timeout` via `connection-init-sql` and their SQLSTATE mapping (55P03, 57014).
`17-VERIFICATION.md` section 8 is the numbered known-defects and limitations list with a Status column (OPEN / FIXED).

## 7. ADRs (numbered per week, `docs/adr/`; exact file names)

ADR-001-java-21-and-boot-4-with-spring-mvc.md; ADR-002-real-postgresql-not-h2.md; ADR-003-money-as-integer-minor-units.md; ADR-004-immutable-ledger-with-balance-projection.md;
ADR-005-conditional-update-and-ordered-locks-by-default.md; ADR-006-optimistic-versus-pessimistic-locking.md; ADR-007-isolation-level-and-retry.md; ADR-008-deadlock-avoidance-and-bounded-retry.md;
ADR-009-idempotency-key-with-unique-constraint.md; ADR-010-jdbc-primary-jpa-comparison-variant.md; ADR-011-mongodb-replica-set-transfer-variant.md; ADR-012-reconciliation-as-a-first-class-audit.md;
ADR-013-compose-postgresql-with-tests-against-it.md; ADR-014-loopback-token-admin-and-lab-endpoints.md; ADR-015-per-run-random-credentials.md; ADR-016-schema-sql-initialisation-vs-flyway.md.

## 8. Million-user lab (spec 7A.D) applicability for Week 03

Applies: item 2 (slow query, transaction scope and lock hold time: a transfer holds two row locks for its whole transaction, and an unindexed statement query wastes connection time),
item 5 (connection budget as arithmetic: transfers per second per pool = pool size / transaction time, hot-account ceiling = 1 / lock hold per account row), item 7 analogue (hot account: a merchant
or fee account receiving every transfer serialises on one row lock; show the ceiling, the optimistic retry storm, and mitigations as design text: split balances, ledger-only append with
asynchronous balance projection, batching). Not applicable here, hosted in later weeks: caches (Week 13), replicas and sharding (Week 14), brokers and outbox (Weeks 11, 15), capacity model (Week 15),
admission lanes (Week 02 already did them; refer to it). Load profiles to define in `11-PERFORMANCE.md`: steady transfers across many accounts, burst on one hot account, mixed read/transfer,
opposite-direction storm, recovery after pool saturation; start at 10, 50, 100 virtual users, never above 200 locally.

## 9. Known defects and limitations (83 items: 38 FIXED, 45 OPEN; initial numbering; `17-VERIFICATION.md` section 8 reproduces this list exactly; numbers are stable, new items are only appended)

Items 1-10 are the pitfalls learned in Weeks 01 and 02 that the authors had to avoid; the independent static review round confirmed them by reading the code, so they are FIXED (static: NOT compiled, NOT run, unverified until the Mongo-free and Mongo checks pass on the Mac). Items 11-24 are design limitations known in advance. Items 25-49 were found by the static review round and are FIXED by reading; items 50 and later are OPEN. FIXED always means static only.

| # | Where | Summary | Status |
|---|---|---|---|
| 1 | all `JdbcClient` calls | `JdbcClient.param("name", <int>)` binds to the positional `param(Object, int sqlType)` overload; box every int/short/byte argument with `Integer.valueOf` (long and double are not affected: verify by reading) | FIXED |
| 2 | scripts | a stray backup or copy file (`*.x`, `*.bak`, `*.orig`) must never be left in the tree | FIXED |
| 3 | `TransferService`, engines | a transaction timeout overrides the statement/query timeout inside the transaction; the 5 s transaction timeout is the effective bound, and `lock_timeout` is applied through the connection init SQL | FIXED |
| 4 | `ApiExceptionHandler` | every framework 400 (unreadable JSON, missing header, type mismatch) must return `invalid_request`; 40001/40P01/55P03/57014 reached outside the retry loop must still map to 503/504, never 500 | FIXED |
| 5 | engines | the second write of a transfer must never run when the first write affected 0 rows; the funds check and the debit are ONE conditional statement (CONDITIONAL_UPDATE) | FIXED |
| 6 | `lib.sh`, scenarios | cleanup traps inside the `tee` group; builds before any timed window; no fixed sleeps for ordering where a poll is possible | FIXED |
| 7 | `db/init`, `lib.sh` | statement logging disabled before `CREATE ROLE ... PASSWORD`; psql runs through `sh -c` inside the container using the container's password variable | FIXED |
| 8 | `reset.sh` | must abort before deleting `.run` when `docker compose down -v` fails | FIXED |
| 9 | `EngineConfig` | unsafe strategy, `LockOrder.REQUEST`, gaps and `failAt` as defaults are refused unless lab mode is on; the production endpoint never accepts them | FIXED |
| 10 | `AdminController` | admin reset requires the exact confirm value and touches only this schema or database | FIXED |
| 11 | `ledger_entries` | the append-only trigger does not block `TRUNCATE` and cannot stop the superuser or schema owner; it is a guard, not an audit-grade control | OPEN |
| 12 | `accounts.balance_minor` | the balance is a projection of the ledger maintained in the same transaction; a code path that forgets the ledger insert breaks `INV-LEDGER` and only reconciliation (not a constraint) notices | OPEN |
| 13 | hot account | all transfers to one account serialise on its row lock; throughput ceiling about 1 / lock hold time (PREDICTED); optimistic locking turns this into a retry storm | OPEN |
| 14 | `UNSAFE_READ_MODIFY_WRITE` | the lost update is probabilistic without `gapMs`; deterministic proof is the barrier-based test | OPEN |
| 15 | `/lab/isolation-probe` | JDBC only; takes two connections out of the pool for the probe duration (pool of 1 would deadlock itself: the probe refuses `pool.max < 3`) | OPEN |
| 16 | Mongo variant | whole variant UNVERIFIED (image, keyfile, replica-set init, driver version, transaction behaviour); tests are opt-in and reported SKIPPED when the Mongo password variable is absent | OPEN |
| 17 | Mongo variant | authentication with a root user for the application (least privilege would use a dedicated role); the `transactional=false` option exists only to demonstrate partial failure | OPEN |
| 18 | `TransferService` | a retry after `try_again` or a client timeout is safe only with the same Idempotency-Key; the key store is the `transfers.idempotency_key` unique constraint and never expires (growth) | OPEN |
| 19 | scope | single currency, no fees, no interest, no overdraft, no holds, no account closing; one ledger entry pair per transfer; no external banking integration (by spec) | OPEN |
| 20 | `application.properties` | JSON request bodies are not size-capped (only form posts are); loopback only | OPEN |
| 21 | `AdminController` | no rate limit on admin token guesses; lab endpoints have no token (lab flag plus loopback only) | OPEN |
| 22 | whole project | Spring Boot 4.0.0, Spring Framework 7, Hibernate 7, Jackson 3, JUnit 6, Hikari 7, driver and SQLSTATE translation are UNVERIFIED (checks C-01, C-04, C-05, C-06, C-12, C-14) | OPEN |
| 23 | tests | tests were never compiled or run; pending tests are listed in `10-TESTING.md` | OPEN |
| 24 | scenarios | fixed sleep offsets where a poll was not possible; deadlock and lost-update outcomes are timing dependent (reported, asserted only where deterministic) | OPEN |
| 25 | `JdbcTransferEngine`, `JpaTransferEngine`, `MongoTransferEngine` | a concurrent duplicate Idempotency-Key racing a committed transfer on an account holding exactly the amount got 422 `insufficient_funds` instead of a replay (repeat of Week 02 defect 2); the engines now re-read the key in a fresh transaction after `InsufficientFundsException` | FIXED |
| 26 | `JpaTransferEngine`, `MongoTransferEngine` | CONDITIONAL_UPDATE did not check that both accounts exist before writing (unknown target with a large amount gave 422 instead of 404); `requireBothExist` added, validation order is now identical in the three adapters | FIXED |
| 27 | `TransferClient`, S03-07 | the key prefix was limited to 2..40 characters but S03-07 built 43-44 character prefixes; limit widened to 2..58 (key = prefix + `-` + 5 digits, 8..64) and the scenario prefix shortened | FIXED |
| 28 | `LabDisabledController` | with lab mode off a POST to `/lab/**` answered 405 (static resource handler) instead of 404; a conditional controller now answers 404 for every method | FIXED |
| 29 | `LabController`, `AccountController` | an EMPTY `isolation`, `limit` or `variant` parameter silently used the default (`defaultValue` applies to empty strings); parsed explicitly now, empty gives 400 | FIXED |
| 30 | `TransferController`, `LabController`, `Ids` | `amountMinor` bound as `Long` could be coerced from 500.9 or "50000"; bound as `Object` and only `Integer`/`Long` accepted (400 otherwise); relies on Jackson 3 delivering numbers as Integer/Long/BigInteger/Double, UNVERIFIED (see item 57) | FIXED |
| 31 | `AdminController` | request parameters were bound and validated before authentication (a bad number gave 400 before 401/503); authentication now runs first | FIXED |
| 32 | `JdbcAuditEngine`, `JdbcFixtureEngine`, services | the persistence condition was case sensitive while `@ConditionalOnProperty` is not, so `MONGO` gave an ambiguous-bean error before the clear message; case-insensitive and `@DependsOn("engineConfig")` | FIXED |
| 33 | `TransferService` | the configured default strategy was not checked against the adapter (jpa with UNSAFE, mongo with PESSIMISTIC would answer 400 on every transfer); checked at startup | FIXED |
| 34 | `PocketBankProperties` | the record's `toString` would include the admin token; the nested admin record masks it | FIXED |
| 35 | `SecureDefaultsTest` | overrides were passed as default properties (lowest precedence), so the startup-refusal tests silently started the application; passed as command-line arguments now, and with the test schema | FIXED |
| 36 | `run-scenario.sh` | `all` ran scenarios that need a running (lab) app without starting it and stopped the app after each; `all` now starts the right mode and reports SKIPPED separately | FIXED |
| 37 | `db/mongo/init-replset.js` | the catch around `replSetGetStatus` made the `rs.initiate` branch unreachable; the error object is inspected now (UNVERIFIED on mongosh) | FIXED |
| 38 | `db.sh mongo` | Compose interpolation needs the PostgreSQL password variables for every command; the Mongo branch did not load them | FIXED |
| 39 | `lib.sh` (`dc_exec_psql`), `db-up.sh` | the image trusts loopback logins, so `psql -h 127.0.0.1` inside the container did not verify the password; the check connects through the Compose service name `db` (UNVERIFIED) | FIXED |
| 40 | S03-10 | the lock-wait evidence regex matched the table header and `waiting_sessions=0`; only the key lines `waiting_sessions=N` (N above 0) or `blocking_pids` match now, and a recovery assertion was added | FIXED |
| 41 | S03-03, 06, 10, 11, 12 | `restart_app` calls `die` (exit), so `if restart_app; then ... else` was dead code; called in a subshell now | FIXED |
| 42 | `lib.sh` `reconcile_ok` | printed `false` both for `ok:false` and for a failed request; `reconcile_state` prints true, false or unavailable and the negative assertions require `false` | FIXED |
| 43 | `db/mongo/*`, `db.sh mongo` | the Mongo root password was an argv value of `mongosh`; mongosh now authenticates from the container environment (UNVERIFIED that mongosh exposes `process.env`) | FIXED |
| 44 | `IsolationProbe` | workers could be mid-statement when their connections were closed, and the probe's transfer locked accounts in B-then-A order; shutdown first, id order now | FIXED |
| 45 | `ApiExceptionHandler`, `MongoTransferEngine` | Mongo timeouts and socket errors became 500; wrapped in `MongoUnavailableException` and mapped to 503 `db_busy` | FIXED |
| 46 | `MongoTransferEngine` | replaying a key whose earlier non-transactional attempt left no ledger rows returned zero balances; now a retryable error | FIXED |
| 47 | `MongoConfig` | relied on `ConnectionString.getCredential()` for a user-only URI; user from the URI user-info, auth source from `pocketbank.mongo.auth-source`, credential built explicitly | FIXED |
| 48 | `Cli` | `--key=value` forms echoed the text after `--` (possibly a secret) in the error message; only the key name is shown now | FIXED |
| 49 | `TransferContractTest` | 40-60 thread tests against a pool of 10 with a 1 s connection timeout required every response to be 201; 503 `db_busy` is accepted now, invariants are still asserted | FIXED |
| 50 | `ApiExceptionHandler`, brief section 4 | a lock timeout (55P03) is retried and, when attempts are exhausted, answers 503 `try_again`; `db_busy` appears only for connection failures or a lock failure that escapes the retry loop (the first text of the brief table said db_busy for a lock timeout) | OPEN |
| 51 | `MongoTransferEngine` | the ledger id counter is ONE document incremented inside every transaction: a global write-conflict hot spot, so concurrent Mongo transfers retry heavily and may end in 503 `try_again` (a modelling cost the comparison is meant to show) | OPEN |
| 52 | Mongo OPTIMISTIC | inside a snapshot transaction a concurrent commit appears as WriteConflict (labelled transient) and is counted as `mongoTransient`; `versionConflicts` stays 0 on Mongo | OPEN |
| 53 | Mongo non-transactional | isolation is reported as `NONE` (not `SNAPSHOT`); only CONDITIONAL_UPDATE is supported without a transaction; a replay after a partial failure ends as 503 `try_again` | OPEN |
| 54 | S03-06, S03-10, S03-11 | no PostgreSQL log line ("deadlock detected") is collected, the 504 mapping is not forced, and no statement counts are collected for the JDBC versus JPA comparison; reported only | OPEN |
| 55 | `db.sh mongo`, healthcheck | `db.sh mongo` takes at most one JavaScript string after `--`; the healthcheck helper reads the root password from the container environment | OPEN |
| 56 | tests | `TransferToolsTest` was not written (the tools expose no HTTP-free helper); the tools are covered only by scenarios; 161 declared `@Test` methods: 117 in non-contract classes plus the abstract contract class (43) executed once per adapter | OPEN |
| 57 | Jackson 3 | the strict `amountMinor` binding and the exact compact JSON (no spaces) rely on Jackson 3 defaults: UNVERIFIED (checks C-01, C-04) | OPEN |
| 58 | `JpaTransferEngine` | the core path (native `UPDATE ... RETURNING` through `getResultList()` and an `Instant` parameter) is UNVERIFIED on Hibernate 7; the fallback is `Session.doReturningWork` (check C-12) | OPEN |
| 59 | whole project | exactly one `PlatformTransactionManager` is assumed and it must be the `JpaTransactionManager` (both starters on the classpath); isolation, read-only and timeout handling depend on it (check C-05) | OPEN |
| 60 | `lib.sh` | the function `stat` shadows `/usr/bin/stat` in every script that sources `lib.sh` (no script calls stat(1)); `idem_key` returns the same key for the same arguments within one process | OPEN |
| 61 | `compose.yaml`, `lib.sh` `dc()` | Compose is assumed to interpolate `:?` variables of inactive profiles, so `dc()` supplies a non-secret placeholder for the Mongo variables when no `.run` file exists (UNVERIFIED, check C-13) | OPEN |
| 62 | `compose.yaml`, `start.sh` | database and Mongo passwords, the keyfile content and the admin token are visible to the same OS user through `docker inspect` and `ps eww` (container and process environment); acceptable for a local lab only | OPEN |
| 63 | `/lab/isolation-probe` | every non-repeatable-read run permanently adds one transfer of 1 minor unit between ACC-B and ACC-A (ledger lines included, reconciliation stays ok) | OPEN |
| 64 | `LoadGenerator` | closed-model latency is measured from the actual send time; timeouts are reported as censored samples (`p95_incl_timeouts_ms`, `p99_incl_timeouts_ms`), connection errors have no sample; `Idempotency-Key` must carry a run-unique token (keys shorter than 8 characters fail with 400) | OPEN |
| 65 | `LabController.isolationProbe` | refuses only `mongo`, so the probe also runs under `jpa` (item 15 says JDBC only; the code is the truth) | OPEN |
| 66 | `JpaTransferEngine` | `hasSqlState(e, "23505")` treats ANY unique violation as a possible idempotency race, while `JdbcTransferEngine` matches the constraint name `transfers_idempotency_key_key` (harmless divergence) | OPEN |
| 67 | `JdbcTransferEngine` | with lock order ID and `from > to` the credit runs before the guarded debit, so a refused transfer holds both row locks before it rolls back | OPEN |
| 68 | `compose.yaml`, S03-11 | `pg_stat_statements` is NOT installed (no `shared_preload_libraries`) although section 8 and S03-11 speak of statement counts; counts must come from logs or are not collected (extends item 54) | OPEN |
| 69 | `/audit/reconciliation` | cannot detect a ledger line posted to the wrong account, a wrong `balance_after_minor`, or a changed `opening_minor` (INV-PAIRED counts entries per transfer, not per account) | OPEN |
| 70 | `MongoDocs.num` | accepts any `Number`, so an accidental double write would be silently truncated to a long | OPEN |
| 71 | S03-04 | the scenario sent 30 concurrent requests through a pool of 10 with a 1 s connection timeout and asserted exact counts (committed 2, insufficient 28, try_again 0), so a pool timeout (`db_busy`) could flake it (same class as Week 02 item 9); concurrency is now 10 (pool size) while still 30 transfers | FIXED |
| 72 | `scripts/start.sh` line 102, `EngineConfig` lines 65-66 | `start.sh` accepts `--max-attempts` 1..50 but the application refuses anything above 20 at startup (`pocketbank.retry.max-attempts must be 1..20`), so 21..50 pass the script and then stop the JVM with an `IllegalStateException` (Severity Low; fix: align the range, for example 1..20 in `start.sh`) | OPEN |
| 73 | `db-up.sh` line 8, `compose.yaml` line 7, `start.sh` line 30 | the documents and comments say credentials are "per run", but the PostgreSQL and Mongo passwords and the keyfile content are generated only when the `.run` file is absent, so they live until `bash scripts/reset.sh --yes`; only the admin token is regenerated at every `start.sh` (Severity Low; documents must say "per `.run` lifetime", rotation needs a reset) | OPEN |
| 74 | `LabController` lines 38 and 90 | `gapMs` up to 2000 ms lets one unauthenticated lab request hold one or two row locks and a pooled connection for 2 s; with lab mode on, a few dozen such requests exhaust a pool of 10 (`db_busy`) or fill the 200 Tomcat threads; loopback plus the lab flag are the only protection (Severity Low, lab only; an admission limit per lab endpoint would remove it) | OPEN |
| 75 | `scripts/jfr.sh` | `jfr.sh start` on a running JVM used `settings=profile`, which includes the environment event and therefore wrote the admin token and the database passwords into the `.jfr` file (Severity Medium; FIXED after the final review round: `jfr.sh start` now passes `jdk.InitialEnvironmentVariable#enabled=false` exactly like `start.sh --jfr`; static, not executed, option syntax UNVERIFIED, check C-20; every `.jfr` is still treated as sensitive) | FIXED |
| 76 | `scripts/db.sh` lines 110-113 and 215-217 | the output key `waiting_sessions=` has two definitions: `db.sh activity` counts sessions with `wait_event_type = 'Lock'`, `db.sh locks` counts sessions whose `pg_blocking_pids` is not empty; S03-10 reads only the `locks` form (Severity Low; rename one of the keys) | OPEN |
| 77 | `scripts/jfr.sh` lines 63-96 | `jfr.sh locks` counts `jdk.JavaMonitorEnter` events, which are JVM monitor waits; PostgreSQL row-lock waits block in a socket read and never appear there, so the helper cannot diagnose S03-06, S03-07 or S03-10; `db.sh locks` is the right tool for row locks (Severity Low; documentation must not suggest otherwise) | OPEN |
| 78 | `scenarios/S03-12.sh` line 110 | step 2 computes `I_RECON` (reconciliation after the Mongo overdraft attempt) and prints it, but no assertion uses it (Severity Low; add the assertion, which makes 23 assertions) | OPEN |
| 79 | `scenarios/S03-02.sh` lines 90-93, `TransferContractTest` lines 441 and 549 | S03-02 runs 20 client threads against a pool of 10 with a 1 s connection timeout and counts a 503 `db_busy` as `other`, which fails the tally assertion while the Java contract tests accept `db_busy` (item 49); a cold or loaded machine can make the scenario FAIL without any correctness problem; the money invariants are still asserted; S03-04 had the same flaw and was fixed by item 71 (Severity Low; FIXED after the final review round: S03-02 now runs the same 200 transfers with `--concurrency 10`, the pool size, so a refusal cannot be a pool timeout; static, not executed) | FIXED |
| 80 | `MongoTransferEngine` lines 106-110 | the "transaction timeout 5 s" bounds only the COMMIT of a MongoDB transaction (`maxCommitTime`); the Mongo adapter has no equivalent of Spring's per-attempt `setTimeout` (Severity Low; Mongo variant UNVERIFIED; check C-14) | OPEN |
| 81 | `db/schema.sql` lines 24-33 | no index on `transfers(from_account)` or `transfers(to_account)`: a delete or key update of an `accounts` row would scan `transfers` for the foreign-key check; never triggered here (Severity Low) | OPEN |
| 82 | `FixtureService.seedIfEmpty`, `lib.sh` `wait_ready` | `/actuator/health` can answer UP before the `ApplicationReadyEvent` listener has seeded an EMPTY database; only a first manual request on a brand-new volume could notice; ordering UNVERIFIED (Severity Low; check C-15) | OPEN |
| 83 | `IsolationProbe` lines 380 and 441-452, `LabController` | the probe returns error codes outside the documented list: `probe_needs_pool` (400, pool maximum below 3) and `probe_failed` (500); documents that list "all error codes" must add them (Severity Low) | OPEN |
