# 12 - Security

Status: GENERATED / NOT EXECUTED. This is a static review of the generated files; no control was tested by running it, no scanner was run, no network probe was made. Controls are described from the code, the tests (counted by reading, never run) and the scripts. Everything that depends on macOS, Docker Desktop, PostgreSQL or MongoDB behaviour or on Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 behaviour is marked
"verify on the Mac" and tied to a check in [17-VERIFICATION.md](17-VERIFICATION.md) (heading "4. Checks C-01 to C-20"). Defects are cited as "17 section 8 item N". All data is fictional; money is simulated (INR in minor units, 1000000 = INR 10,000.00); no secret appears in any file of this project: the admin token of the tests is generated at JVM start (`pbt-` plus a random UUID) and never written down.
The whole MongoDB variant is UNVERIFIED, and so is every statement about it below.

Related: [adr/ADR-014-loopback-token-admin-and-lab-endpoints.md](adr/ADR-014-loopback-token-admin-and-lab-endpoints.md), [adr/ADR-015-per-run-random-credentials.md](adr/ADR-015-per-run-random-credentials.md), [adr/ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md),
[adr/ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md), [adr/ADR-009-idempotency-key-with-unique-constraint.md](adr/ADR-009-idempotency-key-with-unique-constraint.md), [adr/ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md),
[adr/ADR-012-reconciliation-as-a-first-class-audit.md](adr/ADR-012-reconciliation-as-a-first-class-audit.md), [10-TESTING.md](10-TESTING.md) (tests that cover controls), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md),
[11-PERFORMANCE.md](11-PERFORMANCE.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md). The enterprise security model (OAuth2/OIDC, RBAC, tenant isolation, KYC) belongs to later weeks; this week implements the minimum that a local money-moving laboratory needs and says exactly where it stops.

## 1. Assets

| Asset | Why it matters | Where it lives |
|---|---|---|
| money integrity (INV-TOTAL: the sum of balances never changes by a transfer; INV-NONNEG; INV-LEDGER: opening + credits - debits = balance; INV-PAIRED: two ledger entries per transfer) | losing, creating or overspending money is the business harm | `accounts`, `transfers`, `ledger_entries` tables (schema `pocketbank`; tests use `pocketbank_test`) |
| the immutable ledger (INV-IMMUTABLE) | the evidence of every movement; reconciliation depends on it | `ledger_entries`, `transfers` with the append-only trigger |
| idempotency keys (INV-ONCE) | a key is a replay capability and the guard against double spending after a timeout | `transfers.idempotency_key` UNIQUE, request headers, response bodies |
| admin token | grants fixture reset (which empties the ledger), stats reset and stats | `.run/admin-token` (mode 600), the JVM environment, curl's stdin config |
| database passwords (admin `pocketbank_admin`, application `pocketbank_app`) | superuser and schema-owner access | `.run/db-admin-password`, `.run/db-app-password` (mode 600), container environment |
| MongoDB root password and replica-set keyfile content (UNVERIFIED variant) | full access to the Mongo database and the replica-set trust | `.run/mongo-root-password`, `.run/mongo-keyfile-content`, container environment |
| availability of transfers | the revenue path must survive a hot account, a slow transaction, a lab hold | connection pool (10), row locks, bounded retry |
| diagnostic artefacts | JFR files, thread dumps and heap dumps can contain secrets and internal data | `.run/` |
| the developer's machine | the lab runs bounded failure injection on the user's own laptop | loopback ports 20301, 20302, 20303 |

There is no personal data: the holders are the fictional "Asha Rao" and "Bala Iyer", account ids are `ACC-A`, `ACC-B`, and money is simulated.

## 2. Trust boundaries

```mermaid
flowchart LR
    U["Same-user local processes: curl, load tools (simulated clients)"] -->|"HTTP, 127.0.0.1 only"| A["PocketBank JVM on 127.0.0.1:20301"]
    O["Other machines and other OS users' network access"] -.->|"no route: loopback bind"| A
    W["A web page open in the user's browser (hostile origin)"] -.->|"DNS rebinding is NOT blocked (R-14)"| A
    A -->|"JDBC, password from environment, 127.0.0.1:20302"| D[("PostgreSQL 16 container (simulated infrastructure), published on 127.0.0.1 only")]
    A -->|"MongoDB driver, password from environment, 127.0.0.1:20303 (UNVERIFIED variant)"| M[("MongoDB 7 single-node replica set rs0 (simulated infrastructure), profile mongo")]
    S["scripts/*.sh and .run/ files (mode 600)"] -->|"environment, curl -K - stdin"| A
    S -->|"docker compose exec, sh -c psql / mongosh inside the container"| D
    L["lab endpoints (flag-gated, no token), admin endpoints (token-gated)"] --- A
```

| Boundary | Crossing | Control | Gap |
|---|---|---|---|
| network to JVM | HTTP on loopback | `server.address=127.0.0.1`; the load tools refuse non-loopback targets | no TLS; no authentication of customers: `from` is a self-asserted body field; the Host header is not validated (R-14) |
| JVM to PostgreSQL | JDBC as `pocketbank_app` | non-superuser role, password through the environment only, `currentSchema` per instance | the container environment exposes passwords to the same OS user (17 section 8 item 62); the role owns the schema, so it can alter the ledger tables and triggers (section 10) |
| JVM to MongoDB (UNVERIFIED) | driver with a credential object | auth enabled with a keyfile, port published on loopback, password never in the URI | the application uses the ROOT user (17 section 8 item 17); `--bind_ip_all` inside the container is safe only because of the loopback publish |
| host to container | `docker compose exec ... sh -c` | commands address `-p pocketbank-w03` only; no password on any command line | the application role can read every session's SQL (`pg_monitor`, section 10); anyone who can run docker can read all secrets |
| operator to admin API | `X-Admin-Token` | constant-time compare, 503 while disabled, 401 on mismatch, token never echoed | no rate limit on guesses (17 section 8 item 21) |
| operator to lab | `/lab/*` | exists only with `pocketbank.lab.enabled=true`; `gapMs` capped at 2000 ms | no token on lab endpoints; one request can hold row locks and a connection for 2 s (17 section 8 item 74) |
| test to database | `pocketbank_test` schema | same role, separate schema | shared schema, sequential tests only ([10-TESTING.md](10-TESTING.md) heading "7. Flakiness risks") |

## 3. Threat model (STRIDE) for a toy bank

| Threat | Example here | Mitigation present | Residual |
|---|---|---|---|
| Spoofing | calling `POST /transfers` with any `from` account; presenting a guessed admin token; a hostile web page reaching the loopback service through DNS rebinding | none for customers (lab: no authentication); admin: token with constant-time compare; a simple cross-origin browser POST is blocked because the endpoint needs the custom `Idempotency-Key` header (forces a preflight that no CORS configuration answers) and a JSON content type (UNVERIFIED, see AC-18) | any local process can act as any account holder; token guessing is unthrottled (17 section 8 item 21); Host-header validation is absent (R-14) |
| Tampering | overspend or lose money by concurrency; replay or reuse a key; alter the ledger; change balances directly | single conditional UPDATE (funds check and debit are one statement), ordered row locks, UNIQUE on `idempotency_key`, CHECK constraints, append-only trigger, reconciliation; reset needs the token AND `confirm=RESET-POCKETBANK` | the schema owner role can drop or disable the trigger and TRUNCATE (17 section 8 item 11); reconciliation cannot see a ledger line posted to the wrong account, a wrong `balance_after_minor` or a changed `opening_minor` (17 section 8 item 69) |
| Repudiation | who reset the fixture, who made a transfer | one log line per admin call; the ledger records every movement with the transfer id and time | no caller identity (single shared token, no customer authentication); the key is not bound to a principal |
| Information disclosure | stack traces, SQL or class names in errors; metrics; secrets in processes, logs, dumps; balances in a replay body; key existence oracle (422) | error bodies carry status, code and a short message only (tested); details are logged server-side with a validated request id (handled paths: class names only); actuator exposes `health` and `metrics` with `show-details=never`; the init script disables statement logging around the password | `docker inspect` and `ps eww` reveal secrets to the same OS user (17 section 8 item 62, check C-17); JFR and heap dumps can contain the environment (17 section 8 item 75); anyone who knows a key can replay it and read the stored result |
| Denial of service | a hot account serialises everybody; pool exhaustion by slow transactions; lab holds; retry storm; large JSON bodies; key store growth | Hikari 1 s acquisition timeout (503 `db_busy`), `lock_timeout` 3 s, `statement_timeout` 5 s, transaction timeout 5 s, bounded retry (5 attempts, full jitter), Tomcat connection timeout 10 s, header and form size caps, loopback only | JSON bodies are not capped (17 section 8 item 20); lab endpoints hold a thread and a connection (17 section 8 item 74); there are no admission lanes, so a flood of valid transfers on one account is limited only by the pool; idempotency keys never expire (17 section 8 item 18) |
| Elevation of privilege | starting the unsafe strategy or the deadlock-prone lock order in a "production-like" start; reaching the lab endpoints; a SQL or NoSQL injection | `EngineConfig` throws `IllegalStateException` unless lab mode is on; the lab controller is replaced by a 404 controller otherwise; admin disabled by default; strict validation and parameter binding | whoever controls the JVM environment or the Docker daemon controls everything (expected); the application role is the schema owner |

## 4. Controls implemented (with evidence)

Evidence column: the file and, where one exists, the test (row numbers of the class tables in [10-TESTING.md](10-TESTING.md) heading "4. Test-by-test catalogue"). All are STATIC findings: reading, not running.

| # | Control | Evidence | Test |
|---|---|---|---|
| S-01 | loopback binding of the app (`server.address=127.0.0.1`) | `application.properties` | `SecureDefaultsTest` 7 (checks the property only; real-socket check pending P-11) |
| S-02 | PostgreSQL published on `127.0.0.1:20302` and MongoDB on `127.0.0.1:20303` only | `compose.yaml` (`ports`) | check C-08 |
| S-03 | admin disabled while no token is configured: 503 `admin_disabled` even if a token is presented, checked before anything else | `AdminAuth` | `AdminDisabledApiTest` 1, 2, 3 |
| S-04 | wrong or missing token: 401; constant-time compare (`MessageDigest.isEqual`) | `AdminAuth` | `AdminApiTest` 1 |
| S-05 | the token is never echoed in a body or header and never logged | `AdminAuth`, `AdminController` | `AdminApiTest` 2; `AdminDisabledApiTest` 2 |
| S-06 | destructive reset needs the token and the exact `confirm=RESET-POCKETBANK`; accounts 2..20, balance 0..100000000 | `AdminController`, `FixtureService`, `reset.sh` header | `AdminApiTest` 3, 4, 5 |
| S-07 | lab endpoints do not exist without lab mode (404 `not_found` on every method of `/lab/**`) | `LabController` `@ConditionalOnProperty`, `LabDisabledController` | `SecureDefaultsTest` 1 |
| S-08 | unsafe strategy and lock order REQUEST refused as defaults without lab mode (startup fails); invalid persistence refused | `EngineConfig` | `SecureDefaultsTest` 3, 4, 5, 6 |
| S-09 | the production endpoint `POST /transfers` never honours lab options (`strategy`, `lockOrder`, `gapMs`, `failAt`) | `TransferController` | `SecureDefaultsTest` 2 |
| S-10 | strict identifier validation before SQL or logs: account `[A-Za-z0-9-]{1,32}`, key `[A-Za-z0-9_-]{8,64}`, amount an integer 1..100000000, `from` and `to` different | `Ids` | `TransferContractTest` 9-12, 14-20, 40; `SchemaConstraintsTest` 2, 3, 9 |
| S-11 | `amountMinor` accepted only as a JSON integer (Integer or Long); a double, string, boolean or object is 400 | `Ids.transferCommand` | `TransferContractTest` 19 (Jackson 3 behaviour UNVERIFIED, item 57) |
| S-12 | `X-Request-Id` accepted only as `[A-Za-z0-9_-]{1,64}` (no log forging), else a UUID; echoed on success and error | `RequestContextFilter` | `ApiErrorShapeTest` 6, 7 |
| S-13 | named SQL parameters everywhere (`JdbcClient`, JPA parameters, typed Mongo filters); the only dynamic SQL text is a table name chosen from a two-entry whitelist (`plan_entries_idx` or `plan_entries_noidx`) in lab mode | `engine/*`, `LabController.statement` | `LabEndpointsTest` 9 |
| S-14 | error bodies hide exceptions, packages and SQL; details are logged server-side with the request id and exception class names only | `ApiExceptionHandler` | `SecureDefaultsTest` 8; `ApiErrorShapeTest` 2, 4, 5 |
| S-15 | actuator exposes only `health` and `metrics`; no details; no `env`, `heapdump`, `beans`, `threaddump`, `shutdown` | `application.properties` | `SecureDefaultsTest` 9 |
| S-16 | Hikari acquisition timeout 1 s; `lock_timeout` 3 s; `statement_timeout` 5 s; transaction timeout 5 s per attempt; at most 5 attempts | `application.properties`, `TransferService` | scenario S03-10; pending P-04, P-09, P-15 |
| S-17 | HTTP limits: header size 16 KB, form post 16 KB, Tomcat connection timeout 10 s, accept count 100, `max-connections` 2000 | `application.properties` | none (17 section 8 item 20: JSON bodies uncapped; pending P-07) |
| S-18 | idempotency keys are global: reuse with another amount or account pair is 422 `idempotency_key_reused`, never a replay of someone else's transfer; a duplicate of a committed key replays, even when the winner spent the funds | `JdbcTransferEngine`, `transfers_idempotency_key_key` | `TransferContractTest` 7, 8, 26, 27; `SchemaConstraintsTest` 6 |
| S-19 | database constraints behind the code: CHECK non-negative balance, positive amounts, INR only, id pattern, foreign keys, unique `(transfer_id, direction)` | `schema.sql` | `SchemaConstraintsTest` 1-10 |
| S-20 | append-only trigger on `ledger_entries` and `transfers` (UPDATE and DELETE raise P0001) | `schema.sql` `pb_ledger_immutable()` | `SchemaConstraintsTest` 11, 12; `ReconciliationTest` 5 (the honest limit: TRUNCATE is not blocked, `SchemaConstraintsTest` 13, item 11) |
| S-21 | reconciliation as an audit: per-account INV-LEDGER, INV-TOTAL, INV-PAIRED, read in one read-only REPEATABLE READ transaction | `JdbcAuditEngine` | `ReconciliationTest` 1-8 (blind spots: item 69) |
| S-22 | database roles: `pocketbank_app` LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE; `REVOKE ALL ON DATABASE pocketbank FROM PUBLIC` | `db/init/10-roles-and-schemas.sh` | `SchemaConstraintsTest` 14; check C-03 |
| S-23 | generated secrets: 32 random letters and digits per database password (from `/dev/urandom`), 64-character random base64 keyfile, 48-hex-character (24 random bytes) admin token; files mode 600 under `umask 077`; `compose.yaml` refuses to start without them (`:?`); passed by environment or stdin only | `db-up.sh`, `start.sh`, `compose.yaml`, `lib.sh` | checks C-03, C-17, C-19 |
| S-24 | the application password is read inside the container with psql `\getenv` (never on a command line) and statement logging is switched off for that session | `db/init/10-roles-and-schemas.sh` | check C-03 (log check) |
| S-25 | the admin token reaches curl through a stdin configuration (`curl -K -`), never argv | `lib.sh`, `seed.sh` | check C-19 |
| S-26 | environment scrub: `start.sh` and `test.sh` unset every `POCKETBANK_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` variable before applying flags, and print NAMES of ignored variables, never values | `start.sh`, `test.sh` | check C-19 |
| S-27 | `psql` runs inside the container and takes the password from the container environment; `mongosh` authenticates from JavaScript with `process.env` (UNVERIFIED); schema names validated before use in `PGOPTIONS` | `db.sh` | checks C-09, C-13 |
| S-28 | load tools accept loopback targets only (`127.0.0.1`, `localhost`, `[::1]`, http only), cap users, duration, rate; the admin token is passed by environment variable NAME only (`--token-env`) | `LoadGenerator`, `TransferClient` | pending P-01 |
| S-29 | `thread-dump.sh` refuses unrecorded PIDs unless `--any-pid`, `--json` only for the recorded PID; `stop.sh` checks the process name; `reset.sh` needs `--yes`, resolves `.run` with `pwd -P`, refuses symlinks | `thread-dump.sh`, `stop.sh`, `reset.sh` | manual |
| S-30 | `.gitignore` excludes `.run/`, `.env`, `target/`, `*.jfr`, `*.hprof`, `*.log` | `.gitignore` | `git status` after a run |
| S-31 | the test admin token is random per JVM run and never a literal; the Mongo test password only comes from an environment variable and is handed to the application under the name `PB_MONGO_ROOT_PASSWORD`, never through the URI | `AbstractPocketBankTest`, `MongoTransferContractTest` | all Spring tests |
| S-32 | MongoDB (UNVERIFIED): authentication enabled with a keyfile, `directConnection=true` URI without a password, root password read from the environment by `MongoConfig` and given to the driver as a credential object | `compose.yaml`, `MongoConfig` | checks C-13, C-14 |

## 5. Abuse cases and checklist

Each abuse case has an id used in the checklist below and by other documents. "Status" is GENERATED, NOT EXECUTED for every row: the expected handling is PREDICTED and the verification must be run on the Mac.

| ID | Abuse | Expected handling (PREDICTED) | Test or scenario | Verify on the Mac | Status |
|---|---|---|---|---|---|
| AC-01 | many simultaneous transfers try to overspend or lose an update | the conditional UPDATE makes the funds check and the debit one statement; INV-TOTAL and INV-NONNEG hold | `TransferContractTest` 25, 35, 36, 37; `UnsafeAndIsolationTest` 4; S03-02, S03-04 | scenarios, check C-15 | GENERATED, NOT EXECUTED |
| AC-02 | a double-click or a retry after a timeout sends the same transfer twice (also concurrently) | one execution, replays 200 `replayed:true`, one pair of ledger entries; the winner's spending never turns a duplicate into 422 | `TransferContractTest` 5, 6, 26, 27; S03-01 | C-15, S03-01 | GENERATED, NOT EXECUTED |
| AC-03 | reuse a key with another amount or another account pair | 422 `idempotency_key_reused`, nothing moved | `TransferContractTest` 7, 8 | C-15 | GENERATED, NOT EXECUTED |
| AC-04 | probe for valid keys: 422 reveals that a key EXISTS for a different request; a replay returns the stored result (account ids, balances after) to anyone who knows the key | accepted risk in the lab (no authentication); clients must generate high-entropy keys; production scopes keys per authenticated principal and answers identically for unknown and foreign keys | none | none | GENERATED, NOT EXECUTED |
| AC-05 | overdraft at the boundary: spend the whole balance, then one more minor unit; amount 0, negative, fractional, above the maximum | whole balance allowed, one more refused 422; invalid amounts 400 | `TransferContractTest` 15-19, 24; S03-04 | C-15, S03-04 | GENERATED, NOT EXECUTED |
| AC-06 | SQL injection through path, header or body | identifiers validated by pattern before use; named parameters; the only dynamic SQL text is a whitelisted table name | `TransferContractTest` 12, 20, 40; `LabEndpointsTest` 9 | C-15 | GENERATED, NOT EXECUTED |
| AC-07 | NoSQL operator injection in the Mongo variant (UNVERIFIED), for example `{"$gt":0}` as `amountMinor` or as an account id | account ids are strings that must match the pattern; `amountMinor` must be a JSON integer, so any object is 400 before the adapter sees it | `TransferContractTest` 19, 20 (run against mongo with `--mongo`) | C-14, C-15 with `--mongo` | GENERATED, NOT EXECUTED |
| AC-08 | alter the ledger through the application role | UPDATE and DELETE are rejected (P0001); the reconciliation still sees the entries | `SchemaConstraintsTest` 11, 12; `ReconciliationTest` 5 | C-11 | GENERATED, NOT EXECUTED |
| AC-09 | truncate or disable the trigger as the schema owner | NOT prevented: the app role owns the tables (17 section 8 item 11); detection only through reconciliation when balances disagree with a surviving ledger, and an emptied ledger next to balances that earlier transfers had moved reads as an INV-LEDGER failure for every moved account | `SchemaConstraintsTest` 13 (shows TRUNCATE works) | section 13 commands 11 and 12 | GENERATED, NOT EXECUTED |
| AC-10 | change a balance directly, or move money without a ledger entry | reconciliation reports the account and the total; a silent move keeps INV-TOTAL but breaks INV-LEDGER for both accounts | `ReconciliationTest` 3, 4, 6 | C-11 | GENERATED, NOT EXECUTED |
| AC-11 | post a ledger line to the wrong account or with a wrong `balance_after_minor`, or change `opening_minor` | NOT detected by `/audit/reconciliation` (17 section 8 item 69); detected by reading the per-account ledger | `TransferContractTest` 2 covers the normal path only | none | GENERATED, NOT EXECUTED |
| AC-12 | guess the admin token | 401 on each guess, constant-time compare, no lockout (17 section 8 item 21); 24 random bytes (48 hex characters) per `start.sh` | `AdminApiTest` 1 | C-19; pending P-08 | GENERATED, NOT EXECUTED |
| AC-13 | call admin while disabled | 503 `admin_disabled`, even with a token | `AdminDisabledApiTest` 1, 2, 3 | C-15 | GENERATED, NOT EXECUTED |
| AC-14 | reset the fixture in the middle of load | requires token plus `confirm=RESET-POCKETBANK`; empties the ledger of THIS schema; concurrent behaviour with running transfers is untested | `AdminApiTest` 3, 4, 8 | none | GENERATED, NOT EXECUTED |
| AC-15 | reach the lab endpoints in a normal start | 404 `not_found` | `SecureDefaultsTest` 1 | section 13 command 4 | GENERATED, NOT EXECUTED |
| AC-16 | start the flawed strategy or the deadlock-prone lock order without lab mode | startup refused; the production endpoint ignores lab options | `SecureDefaultsTest` 2, 3, 4 | section 13 command 5 | GENERATED, NOT EXECUTED |
| AC-17 | hold locks and connections with lab `gapMs` 2000 (lab mode only) | `gapMs` capped at 2000; a few dozen concurrent holds exhaust a pool of 10 (503 `db_busy`) and recover when they finish; loopback plus the lab flag are the only protection (17 section 8 item 74) | `LabEndpointsTest` 3; S03-10; pending P-12 | S03-10 | GENERATED, NOT EXECUTED |
| AC-18 | a hostile web page uses DNS rebinding or a cross-origin request to call the loopback API from the user's browser | simple cross-origin requests with `Idempotency-Key` or a JSON content type need a preflight that no CORS configuration answers (PREDICTED blocked, UNVERIFIED); DNS rebinding makes the requests same-origin and is NOT blocked because the Host header is not validated (R-14); admin still needs the token, lab endpoints need nothing | none | section 13 commands 14 and 15 | GENERATED, NOT EXECUTED |
| AC-19 | forged `X-Request-Id` to inject log lines | an invalid id is replaced by a UUID; the id is restricted to `[A-Za-z0-9_-]{1,64}` | `ApiErrorShapeTest` 6, 7 | C-15 | GENERATED, NOT EXECUTED |
| AC-20 | log injection through account ids, keys or error text | values are validated by pattern before any log call; the handled paths log the request id and exception class names only; an unexpected error logs a stack trace whose message can quote a validated value, never raw client text | `TransferContractTest` 12, 20; `SecureDefaultsTest` 8 | C-15 | GENERATED, NOT EXECUTED |
| AC-21 | very large, deeply nested or slow JSON bodies | slow clients: Tomcat connection timeout 10 s; large JSON bodies are NOT capped (17 section 8 item 20); `amountMinor` is bound as an untyped value, so the JSON library's own limits (UNVERIFIED for Jackson 3) are the only bound | none | pending P-07 | GENERATED, NOT EXECUTED |
| AC-22 | exhaust the pool with slow requests or a hot account | 503 `db_busy` within about 1 s and recovery; the retry budget bounds each request (about 25 s worst case plus connection waits) | S03-10; pending P-15 | S03-10 | GENERATED, NOT EXECUTED |
| AC-23 | retry storm: clients retry every 503 at once, or without the same key | `Retry-After: 1` on `try_again`; backoff with full jitter inside the service; the same key makes a client retry safe; a client that changes the key risks a second transfer (17 section 8 item 18) | `RetryExhaustionTest` 1, 2; S03-07 | S03-07 | GENERATED, NOT EXECUTED |
| AC-24 | read secrets from the process list, container metadata, dumps or JFR | possible for the SAME OS user (17 section 8 items 62 and 75); not from other machines | none | C-17, section 13 command 10 | GENERATED, NOT EXECUTED |
| AC-25 | use stale credentials after a "per run" lab: the database passwords and the Mongo keyfile live until `reset.sh --yes` (17 section 8 item 73), only the admin token is new per `start.sh` | documents say "per `.run` lifetime"; rotation without data loss needs `ALTER ROLE` by hand (not scripted) | none | section 13 command 7 | GENERATED, NOT EXECUTED |
| AC-26 | partial failure in the non-transactional Mongo lab mode leaves a debit without a credit (UNVERIFIED) | exists only through `POST /lab/transfers` with `transactional:false`; the audit reports `totalOk:false`; the production endpoint never offers it | `MongoTransferContractTest` 1 | C-14, C-15 with `--mongo` | GENERATED, NOT EXECUTED |
| AC-27 | pollution through the isolation probe: every non-repeatable-read run adds a 1 minor unit transfer between ACC-B and ACC-A (17 section 8 item 63) | totals unchanged, ledger lines present, reconciliation stays ok; lab mode only | `UnsafeAndIsolationTest` 7 | none | GENERATED, NOT EXECUTED |
| AC-28 | oversize or hostile query parameters on lab endpoints | 400 outside the ranges (`limit` 1..200 on the ledger, `gapMs` 0..2000, plan-lab `limit`) | `TransferContractTest` 41; `LabEndpointsTest` 3, 9 | C-15 | GENERATED, NOT EXECUTED |

## 6. Lab-only shortcuts (deliberate, bounded, documented)

| Shortcut | Why it exists | Bound | Production answer |
|---|---|---|---|
| no customer authentication: `from` is a body field | the week teaches concurrency, ACID and ledgers, not identity | loopback only, fictional data | OAuth2/OIDC, the principal replaces `from`, keys scoped to the principal |
| lab endpoints without a token | convenience for scenarios | flag-gated, loopback, `gapMs` capped at 2000 | never ship them; test environments only |
| flawed strategy and deadlock-prone lock order selectable | needed for S03-03 and S03-06 | refused as defaults unless lab mode is on; only per request through `/lab/transfers` | no such switches |
| `POST /lab/transfers` options `failAt`, `gapMs`, `transactional:false` | failure injection and partial failure demonstration | lab flag; `transactional:false` is Mongo only | none |
| passwords, keyfile and token in `.run/` and container and process environment | no secret manager locally | random, mode 600, never in argv, never committed | secret manager, short-lived credentials, workload identity |
| `GRANT pg_monitor TO pocketbank_app` | lets `db.sh` read other sessions' SQL and lock waits | local only | a separate monitoring role (section 11, D-2) |
| the application role owns the schema and runs `schema.sql` at every start | idempotent schema without a migration tool (ADR-016) | local only | separate migration and runtime roles; the runtime role without DDL rights |
| the Mongo application user is the root user | simplest way to a working replica set (17 section 8 item 17) | local only, UNVERIFIED | a dedicated role with `readWrite` on one database |
| no rate limiting, no TLS, no security headers, no Host validation | out of scope for the week | loopback | gateway rate limits, TLS at the edge, standard headers, host allow-list |
| `thread-dump.sh --any-pid` | diagnosing a foreign JVM | warns; refuses `--json` for foreign PIDs | not applicable |

## 7. Secrets handling

Rules followed by every file in this project: no password, token or key in source, config, `env.example`, tests, logs, documents or examples; secrets are generated, kept in `.run/` with mode 600 (`umask 077`) and passed only through environment variables or stdin. The scripts ignore `PB_*` values placed in `.env`.

| Secret | Created by | Stored | Passed to | Never |
|---|---|---|---|---|
| database admin password (`pocketbank_admin`, image superuser) | `db-up.sh` (32 random letters and digits from `/dev/urandom`), only when the file is absent | `.run/db-admin-password` | the container as `POSTGRES_PASSWORD` through `compose.yaml` (`:?` refuses a blank) | argv, git, `env.example`, logs |
| database application password (`pocketbank_app`) | `db-up.sh` (random), only when the file is absent | `.run/db-app-password` | the container as `PB_DB_PASSWORD` (the init script reads it with `\getenv`), the JVM as `PB_DB_PASSWORD`, tests through `scripts/test.sh` (environment only) | argv, git, logs, URL query strings |
| MongoDB root password (UNVERIFIED variant) | `db-up.sh --mongo` (32 random letters and digits), only when the file is absent | `.run/mongo-root-password` | the container as `MONGO_INITDB_ROOT_PASSWORD`, the JVM and tests as `PB_MONGO_ROOT_PASSWORD` | argv, the connection URI, git, logs |
| replica-set keyfile content (UNVERIFIED) | `db-up.sh --mongo` (`openssl rand -base64 48`, or 64 random letters and digits as the fallback) | `.run/mongo-keyfile-content` | the container environment, written to a file inside the container with mode 400 | argv, git, logs |
| admin token | `start.sh` (`openssl rand -hex 24`, or `od` on `/dev/urandom` as the fallback), a NEW token at every start | `.run/admin-token` | the JVM as `PB_ADMIN_TOKEN`; curl through `curl -K -` | argv, git, logs, responses |
| test admin token | `AbstractPocketBankTest` (`pbt-` plus a random UUID, per JVM run) | memory only | the Spring environment through `@DynamicPropertySource` | any file |

Lifetime (17 section 8 item 73): the PostgreSQL and Mongo passwords and the keyfile are generated only when the `.run` file is absent, so they live until `bash scripts/reset.sh --yes` (which also destroys the data volumes, because the init scripts run only on the first start with an empty volume). Rotating a password without losing data needs a manual `ALTER ROLE` plus a new `.run` file: not scripted here, and the safe default is to reset a lab.

Known exposure (state it plainly): `docker inspect pocketbank-w03-db` (and `-mongo`) shows the container environment, including the passwords and the keyfile content, to any process of the same OS user; `ps eww` on macOS shows the environment of the JVM including the token and the application passwords; a heap dump or a JFR file can contain them (17 section 8 items 62 and 75, check C-17).
This is acceptable for a laptop laboratory and wrong for production. The password is never on a command line or in a URI: the Mongo URI contains the user name only, and the datasource password comes from `PB_DB_PASSWORD`.

Safer alternatives considered (options, with the safest default marked; see section 11 for the decisions):

1. Keep environment variables (current; simplest; exposure above).
2. Use `POSTGRES_PASSWORD_FILE` and a mounted file for the database admin password, and read the application password from a file in the application (SAFEST of the three for the container side; extra moving parts; UNVERIFIED with this compose setup).
3. Use trust or peer authentication (rejected: removes authentication).

The test password never appears in Maven output: `DbTestSupport` prints a description of the URL and never the password. `test.sh` and the scenarios store output under `.run/results/`; it contains no secret. An in-JVM start of an extra application context (`SecureDefaultsTest`) passes the datasource password as an in-process argument, which is not a process command line.

## 8. Sensitive artefacts

| Artefact | Where | Sensitive because | Handling |
|---|---|---|---|
| `.run/` folder | `week-03/.run/` | passwords, token, keyfile, pid files, logs, results | git-ignored; delete with `bash scripts/reset.sh --yes` |
| JFR recordings (`*.jfr`) | `.run/` | can contain the process environment (`jdk.InitialEnvironmentVariable`), class and thread names, stacks | `start.sh --jfr` and `jfr.sh start` both switch the environment event off (option syntax UNVERIFIED, check C-20; 17 section 8 item 75, FIXED by reading: `jfr.sh start` used to write the token and the passwords into the file); never share or commit a `.jfr` |
| thread dumps | `.run/dumps/` | thread names and stacks | internal data; `--any-pid` can dump an unrelated JVM |
| heap dumps (`*.hprof`) | not produced by this week's scripts | would contain every in-memory secret | git-ignored; delete immediately if you create one |
| application log | `.run/logs/pocketbank.log` | request ids, exception class names, counts; no passwords or tokens by design; an UNEXPECTED error logs a stack trace server-side whose message can quote validated values (an account id or a key) or SQL text from the driver | local only; read it as internal data |
| database log | `docker logs pocketbank-w03-db` | lock-wait and deadlock lines (statement text of the waiting query may appear); the init script's statement logging is disabled around the password | verify with check C-03 |
| result files | `.run/results/` | load and scenario output | contain no secret |
| Docker volumes `pocketbank-w03-pgdata`, `pocketbank-w03-mongodata` | Docker | all fixture data, the role password hashes | removed by `reset.sh --yes` |

## 9. Dependency and supply-chain posture

| Item | State | Risk | Mitigation or next step |
|---|---|---|---|
| Spring Boot 4.0.0 parent (managed versions: Spring Framework 7, Hibernate 7, Jackson 3, HikariCP, JUnit 6) | pinned in `pom.xml`; UNVERIFIED (C-01) | a changed artifact breaks the build; a vulnerable transitive version | `bash scripts/_mvn.sh dependency:tree`; update the Boot version; Boot's dependency management pins the transitive set |
| PostgreSQL JDBC driver | managed by Boot | driver CVEs | review release notes; rebuild |
| `mongodb-driver-sync` | managed by the Boot BOM (UNVERIFIED, C-14) | driver CVEs; a version mismatch with the server | check the resolved version; the Mongo variant is optional |
| `postgres:16` and `mongo:7` images | multi-arch tags, not pinned by digest | a tag moves silently; supply-chain substitution | after C-02 and C-13, pin `@sha256:<digest>` |
| Maven Central | HTTPS, Maven's default checksum checks | compromised artifact | consider a repository manager |
| Maven Wrapper | not committed (binary files are never fabricated) | none from a wrapper; the installed `mvn` is trusted | generate on the Mac ([02-SETUP.md](02-SETUP.md)) |
| scripts | bash only, no network except `docker`, `mvn`, `curl` to loopback | a poisoned download would run Maven plugins | review the `pom.xml` plugin list |
| SBOM and vulnerability scan | none generated | unknown known-CVEs | optional: a CycloneDX SBOM and a scanner (not installed here; never install software on the generation machine) |
| container user | the official images drop to their own user after init | standard | no change |

## 10. Least privilege

| Principal | Rights | Reason |
|---|---|---|
| `pocketbank_admin` | superuser, created by the image; used only by the image and the init script | needed to create roles and schemas |
| `pocketbank_app` | LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE; owns schemas `pocketbank` and `pocketbank_test` (so it owns every table); CONNECT on the database; `pg_monitor` | runs the app, the tests and `db.sh`; `pg_monitor` is the lab's compromise so `db.sh` can read other sessions' queries and lock waits |
| PUBLIC | `REVOKE ALL ON DATABASE pocketbank FROM PUBLIC` | nobody else may connect |
| `pb_mongo_admin` (UNVERIFIED) | Mongo root user, also used by the application | simplest working replica set; least privilege would be a dedicated `readWrite` role |
| application process | the developer's OS user; no `sudo`; scripts never use `sudo` | local lab |
| containers | only the project's own (`-p pocketbank-w03`); nothing prunes or stops anything else | scripts address the project explicitly |

Because `pocketbank_app` owns the tables, it can drop or disable the append-only triggers, truncate the ledger and alter constraints, and the idempotent `schema.sql` re-creates the triggers at every start (`CREATE OR REPLACE TRIGGER`), which also means the runtime role has DDL rights by design (ADR-016). The append-only trigger is therefore a GUARD against application bugs and careless statements, not an audit-grade control (17 section 8 item 11);
an audit-grade ledger needs a separate owner role, no TRUNCATE privilege for the runtime role, a hash chain or an external write-once store, and shipping of the ledger to a system the application cannot modify. Production separates the migration role from the runtime role (later weeks).

## 11. Residual risks and decisions with options

| # | Residual risk | Impact | Item |
|---|---|---|---|
| R-01 | no customer authentication: any local process can transfer from any account | integrity of fictional data | lab shortcut |
| R-02 | no admin guess throttling | token guess (192-bit random token: negligible) | 17 section 8 item 21 |
| R-03 | unbounded JSON bodies | memory pressure on the JVM | 17 section 8 item 20 |
| R-04 | secrets visible to the same OS user | local compromise only | 17 section 8 item 62 |
| R-05 | `pg_monitor` grant | the app role can read all SQL text | section 10 |
| R-06 | idempotency-key existence oracle (422) and replay disclosure | key probing; balances visible to a key holder | AC-04 |
| R-07 | idempotency keys never expire | unbounded growth; a key is a permanent capability | 17 section 8 item 18 |
| R-08 | ledger guarded by a trigger only; owner can truncate or disable it | evidence can be destroyed by the schema owner | 17 section 8 item 11 |
| R-09 | reconciliation blind spots: wrong-account line, wrong `balance_after_minor`, changed `opening_minor` | a tampering that the audit cannot see | 17 section 8 item 69 |
| R-10 | lab `gapMs` holds locks and connections; no token on lab endpoints | local denial of service in lab mode | 17 section 8 item 74 |
| R-11 | JFR on a running JVM could write the environment (event now switched off by both ways of starting a recording; syntax UNVERIFIED) | secrets in a file if the option is ignored | 17 section 8 item 75 (FIXED by reading) |
| R-12 | long-lived passwords until `reset.sh --yes` | stale credentials | 17 section 8 item 73 |
| R-13 | loopback test checks a property, not a socket | a bind regression could pass the test | `SecureDefaultsTest` 7, P-11 |
| R-14 | Host header not validated: DNS rebinding from a hostile web page can reach the loopback API, including the lab endpoints and the transfer endpoint (admin keeps its token) | a malicious page open in the user's browser could move simulated money or hold locks; PREDICTED, not tested | AC-18 |
| R-15 | the Mongo application uses the root user | over-privileged driver user | 17 section 8 item 17 |
| R-16 | image tags not pinned by digest | supply chain | section 9 |
| R-17 | no TLS, no security headers | irrelevant on loopback, mandatory later | production list |
| R-18 | `/lab/isolation-probe` adds transfers each run | ledger pollution (lab only) | 17 section 8 item 63 |

Decisions where the right answer is uncertain, with options and the safest default marked (the documentation records the current state; code changes are for the owner):

| Decision | Options | Safest default | Trade-off |
|---|---|---|---|
| D-1 admin token guess throttling | (a) none, loopback lab (current); (b) in-process failure counter with a short lockout and a constant-time compare; (c) a gateway rate limit and a lockout in front of the service | (c) in production, (b) as the lab improvement | (b) adds state and a self-DoS lever (an attacker can lock the operator out); (a) is acceptable only on loopback |
| D-2 diagnostics role | (a) keep `pg_monitor` on `pocketbank_app` (current); (b) a separate `pocketbank_monitor` role used only by `db.sh`; (c) run `db.sh` as the superuser | (b) | (c) widens exposure most; (b) needs a second generated password and an init-script change |
| D-3 JSON body size | (a) none (current); (b) a servlet filter that rejects bodies above a small limit by `Content-Length` and by bounded reading; (c) a reverse-proxy limit | (b) plus (c) in production | (b) must also bound chunked bodies |
| D-4 where secrets live locally | (a) environment (current); (b) mounted files and `POSTGRES_PASSWORD_FILE` for the database; (c) trust authentication | (b) for the database side | (b) still leaves the app password in the app environment or a file the app reads |
| D-5 DNS rebinding and lab endpoints | (a) accept on loopback (current); (b) validate the `Host` header against `127.0.0.1` and `localhost` with the configured port in a filter and answer 400 otherwise; (c) require the admin token (or a separate lab token) on `/lab/**` as well | (b) plus (c) | (b) breaks access by another host name (intended); (c) adds a token to every scenario call |
| D-6 ledger protection | (a) trigger only (current); (b) revoke TRUNCATE and make the runtime role a non-owner with DML-only grants, a separate owner role for migrations; (c) additionally an external hash chain or append-only store | (b) now, (c) for production | (b) needs a migration role and an init-script change; the fixture reset (a TRUNCATE) would need an owner-run path |
| D-7 idempotency key scope | (a) global key (current); (b) key scoped per authenticated principal and per endpoint, identical answers for unknown and foreign keys; (c) keys with an expiry | (b) with (c) | (b) needs authentication; (c) needs a documented replay window and a cleanup job |
| D-8 ledger-line integrity in the audit | (a) current checks; (b) extend reconciliation to join each ledger entry to its transfer and compare account, direction and amount, and recompute `balance_after_minor` per account in order | (b) | (b) is a heavier query that grows with the ledger |

## 12. Production adaptation checklist

- Authentication and authorisation (OIDC, short-lived tokens); the principal replaces `from`; per-account limits and velocity checks; fraud and bot defence and rate limits at the gateway.
- TLS at the edge, security headers, request size limits, timeouts, a host allow-list and a WAF as appropriate; CORS configured explicitly if a browser client exists.
- Secrets from a secret manager; no secrets in environment variables of shared hosts; rotation; separate migration, runtime and monitoring database roles; a runtime role without TRUNCATE or DDL.
- Per-role `statement_timeout`, `lock_timeout` and `idle_in_transaction_session_timeout` as a backstop to application timeouts.
- Keys scoped per authenticated principal; identical answers for unknown and foreign keys; expiry of stored keys.
- Audit-grade ledger: append-only enforced by privileges, hash chain or write-once storage, reconciliation that checks lines per account, continuous reconciliation job and alerting.
- Admin work on a separate network path, an audit log with the caller identity, and its own pool.
- Never expose lab or diagnostic endpoints; continuous JFR with the environment event disabled; dumps encrypted at rest and access-controlled.
- Dependency scanning, an SBOM, image digests, signed images.
- Connection budget enforced across replicas with a pooler ([11-PERFORMANCE.md](11-PERFORMANCE.md) heading "2. Workload assumptions and the connection budget").

## 13. How to verify the security claims on the Mac

Every command is read-only or reversible, puts no secret on a command line and prints no secret value. Working directory `week-03`; start the lab instance first for the checks that need it (`bash scripts/start.sh --lab`). Paths with spaces must be quoted; the parent folder is named `senior -architect`.

```bash
# working directory: week-03
# 1. loopback binding: listeners must show 127.0.0.1, never * or 0.0.0.0 (check C-08; macOS lsof)
lsof -nP -iTCP:20301 -iTCP:20302 -iTCP:20303 -sTCP:LISTEN
# 2. the app must not answer on a non-loopback interface address (replace en0 if needed; expected: connection refused)
curl -sS --max-time 3 "http://$(ipconfig getifaddr en0):20301/actuator/health" || echo "refused or unreachable (expected)"
# 3. admin behaviour without a token (expected 401 while the instance runs with a token)
curl -sS -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:20301/admin/stats/reset
# 4. lab endpoints exist only in lab mode: restart WITHOUT --lab, expect 404 (AC-15)
bash scripts/stop.sh && bash scripts/start.sh
curl -sS -o /dev/null -w '%{http_code}\n' http://127.0.0.1:20301/lab/persistence
# 5. the unsafe strategy is refused without lab mode (AC-16): expect a refusal message that names lab mode
bash scripts/stop.sh
bash scripts/start.sh --strategy UNSAFE_READ_MODIFY_WRITE || echo "start refused (expected)"
# 6. error bodies leak nothing
curl -sS http://127.0.0.1:20301/accounts/ACC-ZZZ; echo
curl -sS -X POST -H 'Content-Type: application/json' -H 'Idempotency-Key: probe-key-0001' -d '{bad json' http://127.0.0.1:20301/transfers; echo
# 7. file modes of the secrets (expected -rw-------)
ls -l .run/admin-token .run/db-app-password .run/db-admin-password
# 8. no secret in the database log (expected 0; the pattern file keeps the password off the command line)
docker logs pocketbank-w03-db 2>&1 | grep -c -F -f .run/db-app-password
# 9. repository scan for secrets and literals (expected benign matches only: property names and placeholders)
grep -rnEi '(password|secret|token)[[:space:]]*[:=][[:space:]]*[^$[:space:]]' --exclude-dir=.run --exclude-dir=target --exclude-dir=docs . | head -40
# 10. exposure of the environment (local, check C-17): counts and names only, never values
ps eww -p "$(cat .run/pocketbank.pid)" | grep -c 'PB_ADMIN_TOKEN'
docker inspect pocketbank-w03-db --format '{{range .Config.Env}}{{println .}}{{end}}' | sed 's/=.*/=<hidden>/'
# 11. who owns the ledger tables (expected: pocketbank_app, so it can alter them: item 11, AC-09) and the TRUNCATE privilege
bash scripts/db.sh psql -- -c "select c.relname, pg_get_userbyid(c.relowner) as owner from pg_class c where c.relnamespace = 'pocketbank'::regnamespace and c.relname in ('ledger_entries','transfers')"
bash scripts/db.sh psql -- -c "select has_table_privilege('pocketbank_app','pocketbank.ledger_entries','TRUNCATE') as can_truncate"
# 12. the application role is not a superuser (expected false, false, false)
bash scripts/db.sh psql -- -c "select rolsuper, rolcreatedb, rolcreaterole from pg_roles where rolname = 'pocketbank_app'"
# 13. the official image's pg_hba rules (file content only, no secret): expected trust for local and 127.0.0.1 INSIDE the container, a password method for other addresses
docker exec pocketbank-w03-db grep -v '^#' /var/lib/postgresql/data/pg_hba.conf
# 14. Host header is not validated (R-14, AC-18): expected 200 today, which is the finding
curl -sS -o /dev/null -w '%{http_code}\n' -H 'Host: attacker.example:20301' http://127.0.0.1:20301/accounts
# 15. no CORS grant (AC-18): expected no Access-Control-Allow-Origin line in the answer
curl -sS -i -X OPTIONS -H 'Origin: http://attacker.example' -H 'Access-Control-Request-Method: POST' -H 'Access-Control-Request-Headers: idempotency-key' http://127.0.0.1:20301/transfers | grep -i 'access-control' || echo "no CORS headers (expected)"
# 16. MongoDB variant (UNVERIFIED, after bash scripts/db-up.sh --mongo): only loopback, names only
lsof -nP -iTCP:20303 -sTCP:LISTEN
docker inspect pocketbank-w03-mongo --format '{{range .Config.Env}}{{println .}}{{end}}' | sed 's/=.*/=<hidden>/'
```

Expected (PREDICTED): step 1 shows only `127.0.0.1`; step 2 fails; step 3 prints `401` (or `503` if the token did not bind: check C-19); step 4 prints `404`; step 5 prints an `IllegalStateException` or script message that names lab mode and the start fails; step 6 returns bodies with only `status`, `error`, `message`; step 7 mode `-rw-------`; step 8 prints `0`;
step 9 lists property names and placeholders only; step 10 prints `1` and the variable names; step 11 shows owner `pocketbank_app` and `can_truncate` true (a finding, not a pass: item 11); step 12 prints `f | f | f`; step 13 shows `trust` for `local` and `127.0.0.1/32` and a SCRAM method for the catch-all line (UNVERIFIED: image defaults); step 14 prints `200` (a finding: R-14);
step 15 prints no CORS header; step 16 shows only `127.0.0.1` and variable names. Any other result is a finding: record it in section 7 of [17-VERIFICATION.md](17-VERIFICATION.md). Steps 11, 13, 14 and 16 document known gaps rather than controls; "OPEN" in the matching `17 section 8` item stays OPEN.
