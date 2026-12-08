# 07 - Configuration (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Every default below was read from `src/main/resources/application.properties`, `compose.yaml`, `env.example`, `pom.xml` and the scripts in `scripts/`.
Nothing was started, so every "effective value" line, every predicted output and every capacity number is PREDICTED, ILLUSTRATIVE or an ASSUMPTION; the profile tables of section 13 are BLANK until measured.
Anything that depends on macOS, Docker Desktop, PostgreSQL 16, MongoDB 7, JDK output formats or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 / Hikari 7 behaviour is marked "verify on the Mac"
and points at a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)). The whole MongoDB variant is UNVERIFIED wherever it appears.

Related: the code that reads each key is in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the procedures are in [08-RUNBOOK.md](08-RUNBOOK.md), the timeout arithmetic in [05-NOTES.md](05-NOTES.md),
the security reasoning in [12-SECURITY.md](12-SECURITY.md), the capacity reasoning in [11-PERFORMANCE.md](11-PERFORMANCE.md) and the setup steps in [02-SETUP.md](02-SETUP.md).
Foundation background: [LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

Contents: 1 Layers and precedence, 2 application.properties key by key, 3 Relaxed binding table, 4 Environment variables, 5 Script flags, 6 Effective-value log lines, 7 The .env file,
8 Compose, PostgreSQL and MongoDB settings, 9 The .run folder, 10 Secret handling, 11 Ports, 12 Restart matrix, 13 Pool and timeout profiles (blank measurement tables), 14 Mistakes table, 15 Verify on the Mac.

---

## 1. Layers and precedence

Configuration reaches the JVM through five layers. Higher rows win.

| Rank | Layer | Who writes it | Notes |
|---|---|---|---|
| 1 | Command-line arguments of the JVM | `start.sh` passes exactly one: `--server.port=<port>` | no other property is passed this way |
| 2 | Operating-system environment of the JVM | `start.sh` (subshell, then `exec java`) exports a fixed set; `test.sh` exports another fixed set | relaxed binding (section 3); secrets travel only here |
| 3 | `application.properties` inside the jar (`target/pocketbank.jar`) | the repository | the defaults; a change needs a rebuild (section 12) |
| 4 | Compiled-in `@Value` defaults | e.g. `${pocketbank.transaction-timeout-seconds:5}` in the JPA and Mongo engines | only used when the key is absent from rank 3, which never happens here |
| 5 | Script defaults | `start.sh` (`HEAP=512m`, port 20301), `env.example` | decide only what the scripts export |

Spring Boot's own ordering (command line, then OS environment, then packaged `application.properties`) is what ranks 1-3 rely on: verify on the Mac (check C-19).

What the scripts do to the ambient environment (identical idea in `start.sh` and `test.sh`, so a leftover export cannot silently change a run):

1. `start.sh` first reads the three tunables `POCKETBANK_PORT`, `POCKETBANK_HEAP`, `POCKETBANK_POOL_SIZE` (from the exported environment, else from `.env`, section 7).
2. It then UNSETS every exported variable whose name starts with `POCKETBANK_`, `SPRING_`, `SERVER_`, `MANAGEMENT_` or `PB_` and remembers the NAMES (never the values) for the "ignored inherited variables" log line.
3. Only after that does it apply its own flags and export the fixed set of section 4.
4. `test.sh` does the same scrub (prefixes `POCKETBANK_`, `SERVER_`, `SPRING_`, `MANAGEMENT_`, `PB_`) and exports `POCKETBANK_TEST_JDBC_URL` and `PB_DB_PASSWORD` (and, with `--mongo`, four more).
5. `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS` are NOT scrubbed (Maven and corporate proxies may need them); `start.sh` prints a WARNING when one is set.

Consequence: a variable you export yourself (for example `POCKETBANK_PERSISTENCE=jpa`) is ignored by `start.sh`. Use the flag (`--persistence jpa`) instead. Direct runs of `bash scripts/_mvn.sh` or `java -jar` do NOT scrub: run
`env | grep -E '^(POCKETBANK_|SERVER_|SPRING_|MANAGEMENT_|PB_)'` first (it should print nothing).

---

## 2. application.properties key by key

File: `src/main/resources/application.properties` (86 lines). It contains no secret: the database password and the admin token are `${...}` placeholders resolved from the environment.

### 2.1 HTTP server (loopback only)

| Key | Default | Meaning and reason |
|---|---|---|
| `spring.application.name` | `pocketbank` | label only |
| `server.address` | `127.0.0.1` | bind to loopback: nothing outside this machine can connect (`SecureDefaultsTest.theServerIsBoundToTheLoopbackAddress`); changing it exposes unauthenticated lab and business endpoints |
| `server.port` | `20301` | overridden by the `--server.port` argument from `start.sh --port N` |
| `server.tomcat.threads.max` | `200` | request threads; far above the pool of 10, so the pool, not Tomcat, is the first bottleneck (Little's Law, [05-NOTES.md](05-NOTES.md)) |
| `server.tomcat.accept-count` | `100` | accept backlog once all connections are busy |
| `server.tomcat.max-connections` | `2000` | open sockets the connector accepts |
| `server.tomcat.connection-timeout` | `10s` | idle connection and header read timeout |
| `server.tomcat.max-http-form-post-size` | `16KB` | caps form posts only; JSON bodies are not capped (17 section 8 item 20) |
| `server.max-http-request-header-size` | `16KB` | header size cap |
| `spring.threads.virtual.enabled` | `false` | platform threads on purpose: this week compares pool arithmetic, not virtual-thread behaviour (that was Week 02) |

### 2.2 PostgreSQL and Hikari

| Key | Default | Meaning and reason |
|---|---|---|
| `spring.datasource.url` | `${PB_DB_URL:jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank}` | `PB_DB_URL` exists as an override but NO script exports it, and `start.sh` scrubs `PB_*` (section 4); `currentSchema=pocketbank` is what the schema guard of the fixture reset checks |
| `spring.datasource.username` | `pocketbank_app` | the least-privilege application role (NOSUPERUSER, created by `db/init/10-roles-and-schemas.sh`) |
| `spring.datasource.password` | `${PB_DB_PASSWORD:}` | empty when the variable is missing, so the connection fails (SCRAM) instead of using a literal |
| `spring.datasource.hikari.pool-name` | `pocketbank` | appears in thread names and `application_name`-style diagnostics |
| `spring.datasource.hikari.maximum-pool-size` | `10` | N of the pool bound N/W; `start.sh --pool N` sets it (1..50) |
| `spring.datasource.hikari.minimum-idle` | `10` | equal to the maximum: a fixed-size pool, no growth latency during a burst; `start.sh --pool N` sets it to N too |
| `spring.datasource.hikari.connection-timeout` | `1000` | ms to wait for a connection, then 503 `db_busy` (waiting is cheaper to reject than to queue without bound) |
| `spring.datasource.hikari.initialization-fail-timeout` | `10000` | start-up fails after 10 s when the database cannot be reached |
| `spring.datasource.hikari.connection-init-sql` | `SET statement_timeout = 5000; SET lock_timeout = 3000` | run on every new pooled connection: a statement over 5 s gives SQLSTATE 57014 (504 `deadline_exceeded`), a lock wait over 3 s gives 55P03 (retryable `LOCK_TIMEOUT`, then 503 `try_again`). Two statements in one init string rely on the PostgreSQL driver's multi-statement simple query: verify on the Mac (check C-20) |

### 2.3 Schema, JPA, actuator, logging

| Key | Default | Meaning and reason |
|---|---|---|
| `spring.sql.init.mode` | `always` | `db/schema.sql` runs at every start (idempotent: no Flyway, ADR-016) |
| `spring.sql.init.schema-locations` | `classpath:db/schema.sql` | the only script; `db/lab/plan-lab.sql` is never run automatically |
| `spring.jpa.hibernate.ddl-auto` | `none` | Hibernate never changes the schema |
| `spring.jpa.open-in-view` | `false` | no EntityManager (and connection) outlives the controller call |
| `management.endpoints.web.exposure.include` | `health,metrics` | `env`, `beans`, `heapdump` answer 404 (`SecureDefaultsTest.actuatorExposesOnlyHealthAndMetrics`) |
| `management.endpoint.health.show-details` | `never` | `/actuator/health` shows only `{"status":"UP"}` (the readiness test of the scripts matches `"status":"UP"`) |
| `logging.level.root` | `INFO` | |
| `logging.level.org.springframework` | `WARN` | |
| `logging.level.org.hibernate` | `WARN` | no SQL logging: a statement text with a value never reaches the log |
| `logging.level.com.zaxxer.hikari` | `WARN` | |
| `logging.level.org.mongodb.driver` | `WARN` | |
| `logging.level.com.senior.pocketbank` | `INFO` | the application's own lines (section 6) |

### 2.4 The pocketbank.* keys

| Key | Default | Range enforced by `EngineConfig` | Meaning |
|---|---|---|---|
| `pocketbank.persistence` | `jdbc` | `jdbc`, `jpa` or `mongo`, lower case | which adapter writes transfers: jdbc (primary), jpa (comparison), mongo (comparison, UNVERIFIED); chosen at start |
| `pocketbank.transfer.strategy` | `CONDITIONAL_UPDATE` | enum; `UNSAFE_READ_MODIFY_WRITE` needs `pocketbank.lab.enabled=true` | default strategy of `POST /transfers`; must also be supported by the adapter (checked by the `TransferService` constructor) |
| `pocketbank.transfer.isolation` | `READ_COMMITTED` | `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` | default isolation of a transfer transaction (ignored by mongo) |
| `pocketbank.transfer.lock-order` | `ID` | `ID` or `REQUEST`; `REQUEST` needs lab mode | `ID` = smaller account id first (no deadlock); `REQUEST` = source first (opposite transfers can deadlock) |
| `pocketbank.transaction-timeout-seconds` | `5` | 1..60 | upper bound of one transfer ATTEMPT (Spring transaction timeout; the Mongo adapter uses it as `maxCommitTime` only, observation O-80 in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md)) |
| `pocketbank.retry.max-attempts` | `5` | 1..20 | attempts per request; only `RetryableTransferException` is retried |
| `pocketbank.retry.base-backoff-ms` | `10` | 1..10000 | ceiling of the first wait: `random(0, min(max, base * 2^(attempt-1)))` |
| `pocketbank.retry.max-backoff-ms` | `200` | at least `base`, at most 10000 | per-wait cap (with the defaults the ceilings are 10, 20, 40, 80 ms: cumulative 150 ms) |
| `pocketbank.fixture.balance-minor` | `1000000` | 0..100000000 | opening balance of every seeded account (INR 10,000.00) |
| `pocketbank.fixture.accounts` | `2` | 2..20 | number of seeded accounts (`ACC-A`, `ACC-B`, ...); seeded only when `accounts` is empty |
| `pocketbank.lab.enabled` | `false` | boolean | `/lab/**`, the unsafe strategy, the request lock order and the gap/failure options exist only when `true` |
| `pocketbank.admin.token` | `${PB_ADMIN_TOKEN:}` | none | empty = every `/admin/**` call answers 503 `admin_disabled`; the scripts generate a random token per start |
| `pocketbank.mongo.uri` | `mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true` | must contain no password and no `:` in the user-info | UNVERIFIED; the password is NOT part of the URI |
| `pocketbank.mongo.database` | `pocketbank` | not blank for mongo | UNVERIFIED; the tests use `pocketbank_test` |
| `pocketbank.mongo.auth-source` | `admin` | none | UNVERIFIED; read by `MongoConfig` through `@Value`, not a component of `PocketBankProperties` |

Validation failures stop the JVM at start-up with an `IllegalStateException` (messages in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section "Bootstrap and configuration"). The per-request lab options (`gapMs` 0..2000, `failAt`, `transactional`) have no default key.

Fixed values that are NOT keys: the `UNIQUE` constraint name `transfers_idempotency_key_key`, the amount range 1..100000000, the account-id pattern `[A-Za-z0-9-]{1,32}`, the idempotency-key pattern `[A-Za-z0-9_-]{8,64}`, the reset confirmation `RESET-POCKETBANK`, the `X-Request-Id` pattern `[A-Za-z0-9_-]{1,64}`.

---

## 3. Relaxed binding table (check C-19: verify on the Mac)

Spring relaxed binding lets an environment variable bind to a property. The forms below are the ones the scripts really export; a different spelling may also bind but is not exercised here.

| Property | Environment form used by `start.sh` | Exported when | Comment |
|---|---|---|---|
| `pocketbank.persistence` | `POCKETBANK_PERSISTENCE` | `--persistence X` given | |
| `pocketbank.lab.enabled` | `POCKETBANK_LAB_ENABLED=true` | `--lab` given | |
| `pocketbank.transfer.strategy` | `POCKETBANK_TRANSFER_STRATEGY` | `--strategy` given | |
| `pocketbank.transfer.isolation` | `POCKETBANK_TRANSFER_ISOLATION` | `--isolation` given | |
| `pocketbank.transfer.lock-order` | `POCKETBANK_TRANSFER_LOCKORDER` | `--lock-order` given | the dash is DROPPED in the environment form |
| `pocketbank.retry.max-attempts` | `POCKETBANK_RETRY_MAXATTEMPTS` | `--max-attempts` given | dash dropped |
| `spring.datasource.hikari.maximum-pool-size` | `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` | `--pool` given | underscore form (expected to be accepted; verify) |
| `spring.datasource.hikari.minimum-idle` | `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE` | `--pool` given | set to the same N |
| `pocketbank.admin.token` | placeholder `${PB_ADMIN_TOKEN:}` in the file | always (random per start) | NOT `POCKETBANK_ADMIN_TOKEN`: `PB_` is not a Spring prefix, so the file names it explicitly |
| `spring.datasource.password` | placeholder `${PB_DB_PASSWORD:}` | always | same reasoning |
| `spring.datasource.url` | placeholder `${PB_DB_URL:...}` | never by the scripts | override path for a hand-started JVM only |
| Mongo password | `@Value("${PB_MONGO_ROOT_PASSWORD:}")` in `MongoConfig` | `--persistence mongo` | not a property of the file at all; empty gives an `IllegalStateException` at start |
| `server.port` | argument `--server.port=N` | always | the only command-line argument |

Keys with NO script flag (change them by editing `application.properties` and rebuilding): `pocketbank.transaction-timeout-seconds`, `pocketbank.retry.base-backoff-ms`, `pocketbank.retry.max-backoff-ms`, `pocketbank.fixture.*`,
`pocketbank.mongo.*`, `spring.datasource.hikari.connection-timeout`, `connection-init-sql`, the Tomcat keys. Exporting `POCKETBANK_*` variables for them is pointless because `start.sh` scrubs them. A hand-started JVM (not recommended) could use
`POCKETBANK_TRANSACTIONTIMEOUTSECONDS` and `POCKETBANK_RETRY_BASEBACKOFFMS`; the JPA and Mongo engines also read the timeout through `@Value`, which may spell the environment form differently (UNVERIFIED, C-19).

Note: the header comment of `application.properties` lists only two `PB_` placeholders plus `PB_DB_URL`; `PB_MONGO_ROOT_PASSWORD` is a third `PB_` read (by `MongoConfig`, not by the file). Documentation gap, no behaviour impact.

---

## 4. Environment variables

### 4.1 Read by the scripts (host side)

| Variable | Read by | Default | Meaning |
|---|---|---|---|
| `POCKETBANK_PORT` | `lib.sh` (`app_port`), `start.sh` | `20301` | tunable default of `--port` (1024..65535, not 20302 or 20303); `.run/port` wins while an instance runs |
| `POCKETBANK_HEAP` | `start.sh` | `512m` | default of `--heap`; must match `^[0-9]{1,5}[mMgG]$` |
| `POCKETBANK_POOL_SIZE` | `start.sh` | unset (application default 10) | default of `--pool` (1..50) |
| `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS` | the JVM | unset | not scrubbed; `start.sh` warns when set |

Everything else with the prefixes `POCKETBANK_`, `SPRING_`, `SERVER_`, `MANAGEMENT_`, `PB_` that you export before `start.sh` or `test.sh` is removed (names logged, values never).

### 4.2 Exported BY the scripts to the application JVM (`start.sh`)

| Variable | Value | When | Secret |
|---|---|---|---|
| `PB_ADMIN_TOKEN` | 48 hex characters from `openssl rand -hex 24` (fallback `od` on `/dev/urandom`) | every start (also written to `.run/admin-token`, mode 600) | yes |
| `PB_DB_PASSWORD` | content of `.run/db-app-password` | every start | yes |
| `PB_MONGO_ROOT_PASSWORD` | content of `.run/mongo-root-password` | only `--persistence mongo` (UNVERIFIED) | yes |
| `POCKETBANK_PERSISTENCE`, `POCKETBANK_LAB_ENABLED`, `POCKETBANK_TRANSFER_STRATEGY`, `POCKETBANK_TRANSFER_ISOLATION`, `POCKETBANK_TRANSFER_LOCKORDER`, `POCKETBANK_RETRY_MAXATTEMPTS` | the flag values | only when the flag is given | no |
| `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE`, `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE` | `--pool` value | only when given | no |

`PGPASSWORD` is explicitly unset for the JVM, and is never exported on the host at all.

### 4.3 Exported by `test.sh` to Maven and the tests

| Variable | Value | When |
|---|---|---|
| `POCKETBANK_TEST_JDBC_URL` | `jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test` | always (fixed) |
| `PB_DB_PASSWORD` | the generated application password | always |
| `POCKETBANK_TEST_MONGO_PASSWORD` | the generated Mongo root password | `--mongo` only; enables `MongoTransferContractTest` (`@EnabledIfEnvironmentVariable ... matches ".+"`) |
| `PB_MONGO_ROOT_PASSWORD` | the same password | `--mongo` only |
| `POCKETBANK_TEST_MONGO_URI` | `mongodb://pb_mongo_admin@127.0.0.1:20303/?authSource=admin&directConnection=true` | `--mongo` only (no password inside) |
| `POCKETBANK_TEST_MONGO_DATABASE` | `pocketbank_test` | `--mongo` only, so the tests never touch the application's Mongo database |

Test-side behaviour: `DbTestSupport` throws an `AssertionError` (the tests FAIL, never skip) when `PB_DB_PASSWORD` is missing or the database is unreachable; `AbstractPocketBankTest` generates a per-JVM random admin token internally
(it never touches `.run/admin-token`).

### 4.4 Compose and container variables

| Variable | Where | Meaning |
|---|---|---|
| `PB_DB_ADMIN_PASSWORD` | `compose.yaml` -> `POSTGRES_PASSWORD` (superuser `pocketbank_admin`) | required (`:?` form): compose refuses to start without it |
| `PB_DB_PASSWORD` | `compose.yaml` -> container variable, read by the init script (`\getenv`) and by `dc_exec_psql` inside the container | required |
| `PB_MONGO_ROOT_PASSWORD` | `compose.yaml` -> `MONGO_INITDB_ROOT_PASSWORD` (user `pb_mongo_admin`) | required by interpolation even for the inactive `mongo` profile; `lib.sh` `_ensure_mongo_variables` exports a NON-SECRET placeholder `placeholder-compose-parse-only` when no real value exists (UNVERIFIED, C-13) |
| `PB_MONGO_KEYFILE_CONTENT` | `compose.yaml` mongo service | random base64 text written to `/tmp/keyfile` inside the container (mode 400) |
| `POSTGRES_DB`, `POSTGRES_USER` | `compose.yaml` | `pocketbank`, `pocketbank_admin` (fixed, non-secret) |
| `DB_SCHEMA`, `DB_INTERACTIVE` | `lib.sh` / `db.sh` internal | search_path of the psql session (whitelisted to `pocketbank` or `pocketbank_test`) and TTY mode; not for users to export |

---

## 5. Script flags

All scripts run from `week-03` as `bash scripts/<name>.sh`. Unknown options end with the usage text and a non-zero status.

### 5.1 start.sh

| Flag | Values | Default | Effect and refusals |
|---|---|---|---|
| `--persistence` | `jdbc`, `jpa`, `mongo` | `jdbc` (application default) | `mongo` also runs `db-up.sh --mongo` (UNVERIFIED) |
| `--lab` | flag | off | exports `POCKETBANK_LAB_ENABLED=true`: `/lab/**` and lab-only options exist |
| `--pool N` | 1..50 | application default 10 (or `POCKETBANK_POOL_SIZE`) | Hikari maximum and minimum idle; below 3 the isolation probe answers 400 `probe_needs_pool`; the cap 50 leaves room under `max_connections=100` for tests and psql sessions |
| `--heap SIZE` | `^[0-9]{1,5}[mMgG]$` | `512m` (or `POCKETBANK_HEAP`) | `-Xms` and `-Xmx` equal; the JVM also gets `-XX:+UseG1GC` |
| `--port N` | 1024..65535 | `20301` (or `POCKETBANK_PORT`) | refuses 20302 and 20303 and a port already in use; recorded in `.run/port` |
| `--strategy NAME` | `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC`, `UNSAFE_READ_MODIFY_WRITE` | `CONDITIONAL_UPDATE` | UNSAFE needs `--lab` and persistence jdbc; PESSIMISTIC is refused with mongo |
| `--isolation NAME` | `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` | `READ_COMMITTED` | ignored by mongo |
| `--lock-order X` | `ID`, `REQUEST` | `ID` | `REQUEST` needs `--lab` (opposite-direction transfers can deadlock) |
| `--max-attempts N` | 1..50 in the script, 1..20 in the application | 5 | 21..50 pass the script and stop the JVM at start-up (17 section 8 item 72) |
| `--jfr FILE` | `.run/NAME.jfr`, characters `A-Za-z0-9._/-`, no `..` | off | starts a Java Flight Recorder recording named `pocketbank` with `jdk.InitialEnvironmentVariable#enabled=false` (option syntax UNVERIFIED, C-17 and C-20) |
| `-h`, `--help` | | | prints the header of the script |

Behaviour worth knowing: it refuses when an instance is already recorded and alive; it never reuses an old token (a NEW token every start); it waits up to 90 s for `/actuator/health` to report UP and, on failure, prints the last 25 log lines and runs `stop.sh`.

### 5.2 test.sh

| Flag | Effect |
|---|---|
| (none) | runs `db-up.sh`, scrubs the environment, exports the PostgreSQL test variables (section 4.3), runs `bash scripts/_mvn.sh test`, tees the output to `.run/results/test-<timestamp>.txt`, prints the Surefire summary lines and `maven_exit_status=N` |
| `--mongo` | UNVERIFIED: also `db-up.sh --mongo` and the four Mongo test variables, so `MongoTransferContractTest` runs instead of being SKIPPED |
| `-h`, `--help` | prints the header |

PREDICTED test counts: 161 declared test methods; 203 executions without Mongo and 247 with Mongo ([06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section "Tests"). The first run needs internet access for Maven.

### 5.3 db-up.sh

| Flag | Effect |
|---|---|
| (none) | generates `.run/db-admin-password` and `.run/db-app-password` only when missing, `docker compose -p pocketbank-w03 up -d db`, waits up to 90 s for the health check, proves the application role can log in over TCP to the service name `db` |
| `--mongo` | UNVERIFIED: also generates `.run/mongo-root-password` and `.run/mongo-keyfile-content`, runs `--profile mongo up -d`, polls up to 150 s until replica set `rs0` reports PRIMARY |
| `-h`, `--help` | prints the header |

At most one option is accepted. Idempotent: running it twice is safe.

### 5.4 The other scripts

| Script | Arguments | Notes |
|---|---|---|
| `stop.sh` | `[--with-db]` | SIGTERM, 25 s wait, SIGKILL for the recorded `pocketbank.jar` pid only; `--with-db` also `docker compose -p pocketbank-w03 --profile mongo stop` (volumes kept) |
| `reset.sh` | `--yes` (mandatory) | DESTRUCTIVE: removes the project's containers, network and the two named volumes, then deletes `.run/`; aborts before deleting `.run/` when `down -v` fails |
| `seed.sh` | `[--accounts 2..20] [--balance 0..100000000] [--port N]` | defaults 2 and 1000000; `POST /admin/fixture/reset` with `confirm=RESET-POCKETBANK`; prints `seed_url=`, `seed_accounts=`, `seed_balance_minor=`, `seed_total_minor=` |
| `seed-plan-lab.sh` | none | runs `db/lab/plan-lab.sql` (two 100000-row tables) inside the container; prints `plan_entries_noidx_rows=` and `plan_entries_idx_rows=` |
| `health.sh` | none | prints `base_url=`, `database_container=`, `health=UP|DOWN`, sample responses and `HEALTHY`; exit 1 when unhealthy |
| `load.sh` | `[--name NAME] [--] <LoadGenerator arguments>` | NAME `[A-Za-z0-9_-]`; result file `.run/results/load-NAME-<timestamp>.txt`; loopback targets only |
| `run-scenario.sh` | `list` (default), `S03-NN`, `all` | exit 2 = precondition not met; `all` prints PASS, FAIL or SKIPPED per scenario |
| `db.sh` | `psql [--schema S] [-- args]`, `activity`, `invariants [S]`, `plan [S]`, `locks`, `mongo [-- JS]`, optional leading `--schema S` | schema whitelist `pocketbank`, `pocketbank_test` |
| `thread-dump.sh` | `[PID] [--json] [--any-pid]` | PID only the recorded one unless `--any-pid`; output `.run/dumps/threads-<timestamp>.txt` |
| `jfr.sh` | `start FILE`, `dump FILE`, `summary FILE`, `locks FILE` | FILE under `.run/`, ends `.jfr`; `locks` shows JVM monitors, not PostgreSQL row locks (17 section 8 item 77) |
| `_mvn.sh` | Maven arguments | `./mvnw` when present, else `mvn`; no wrapper is committed |

The lab tools (`LoadGenerator`, `TransferClient`) take their own validated options; the authoritative list is the Javadoc at the top of each class under `src/main/java/com/senior/pocketbank/lab/`. The admin token reaches `LoadGenerator` only through
`--token-env NAME` (the NAME of an environment variable), never as an argument.

---

## 6. Effective-value log lines

### 6.1 start.sh (stderr, prefix `[pocketbank]`)

One line per flag-controlled setting with its source, then the ignored variable NAMES. PREDICTED output for `bash scripts/start.sh --lab --pool 4` (no `.env`, clean environment):

```text
[pocketbank] effective persistence       = jdbc  (source: application default, application.properties)
[pocketbank] effective lab endpoints     = true  (source: flag --lab)
[pocketbank] effective default strategy  = CONDITIONAL_UPDATE  (source: application default, application.properties)
[pocketbank] effective default isolation = READ_COMMITTED  (source: application default, application.properties)
[pocketbank] effective default lockorder = ID  (source: application default, application.properties)
[pocketbank] effective retry attempts    = 5  (source: application default, application.properties)
[pocketbank] effective hikari pool size  = 4  (source: flag --pool)
[pocketbank] effective heap            = 512m  (source: script default)
[pocketbank] effective port            = 20301  (source: script default)
[pocketbank] ignored inherited variables: none
[pocketbank] ready: http://127.0.0.1:20301  (pid 12345, log .run/logs/pocketbank.log)
[pocketbank] admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)
```

The pid and exact column padding are ILLUSTRATIVE. The "source" field is one of: `flag --X`, `environment (NAME)`, `.env (NAME)`, `script default`, `application default, application.properties`.
`lab endpoints = false` is printed as the application default when `--lab` is absent. The same run also writes `.run/mode`, for example
`port=20301 persistence=jdbc heap=512m lab=true strategy=default isolation=default lock_order=default max_attempts=default pool=4 jfr=none`.

### 6.2 The application (`.run/logs/pocketbank.log`)

| Line (text fixed in code) | Source | Meaning |
|---|---|---|
| `effective settings: persistence=<p> strategy=<s> isolation=<i> lockOrder=<o> lab=<b> maxAttempts=<n> txTimeoutSeconds=<n>` | `EngineConfig` (INFO) | what the JVM actually bound; this is the proof for relaxed binding (C-19) |
| `fixture seeded: accounts=<n> ...` / `fixture already present, left unchanged` | `FixtureService` | start-up seeding decision |
| `admin fixture reset: accounts=<n> balanceMinor=<n>` / `fixture reset: accounts=<n> balanceMinor=<n>` | `AdminController`, `JdbcFixtureEngine` | a reset happened (two lines per reset) |
| `transfer attempts exhausted after <n> attempts, last cause: <KIND>` | `TransferService` (WARNING) | the client got 503 `try_again` |
| `request <id>: retry attempts exhausted, kind=<KIND>` | `ApiExceptionHandler` (WARNING) | the same event with the request id |
| `database connection unavailable: <ExceptionSimpleName>` | `ApiExceptionHandler` (WARNING) | 503 `db_busy` |
| `statement or transaction timed out: <ExceptionSimpleName>` / `statement cancelled (57014)` | `ApiExceptionHandler` (WARNING) | 504 `deadline_exceeded` |
| `lock failure, caller may retry: ...` / `retryable database failure outside the retry loop: <KIND>` | `ApiExceptionHandler` (WARNING) | 503 `db_busy` from an escaped lock failure |
| `unexpected error, request <id>` (with stack trace) | `ApiExceptionHandler` (SEVERE) | the only place a stack trace is logged; the client sees `500 internal_error` without detail |

SQL text, constraint names, the admin token and the passwords are never logged by the application (the properties record masks the token; `logging.level.org.hibernate=WARN`).

---

## 7. The .env file

The repository ships `env.example` (not `.env.example`: the generation tool refuses dotted names). On the Mac: `cp env.example .env` (working directory `week-03`). `.env` is git-ignored.

Rules, all enforced by `load_env_file` in `lib.sh`:

| Rule | Detail |
|---|---|
| Three keys only | `POCKETBANK_PORT`, `POCKETBANK_HEAP`, `POCKETBANK_POOL_SIZE`; any other key is skipped silently |
| Parsed, never sourced | line by line; it cannot execute code; blank lines and `#` comments are skipped |
| Value characters | letters, digits, `.`, `_`, `-` (optional surrounding double quotes removed); anything else logs `ignoring .env value for KEY (empty or unsupported characters)` |
| Exported variable wins | a variable already exported in your shell is never overridden by the file |
| No secrets | `PB_DB_PASSWORD`, `PB_DB_ADMIN_PASSWORD`, `PB_ADMIN_TOKEN`, `PB_MONGO_ROOT_PASSWORD`, `PB_MONGO_KEYFILE_CONTENT` are ignored from the file; never add one |
| Scope | the values also apply to scenarios that do not pass the flag themselves (for example `POCKETBANK_POOL_SIZE=2` changes what a scenario sees); `start.sh` prints the source of every effective value |

Shipped template values: `POCKETBANK_PORT=20301`, `POCKETBANK_HEAP=512m`, `POCKETBANK_POOL_SIZE=10` (equal to the application default).

---

## 8. Compose, PostgreSQL and MongoDB settings

### 8.1 Compose project

| Item | Value |
|---|---|
| Project name | `pocketbank-w03` (`name:` in `compose.yaml` and `-p pocketbank-w03` in every script) |
| Containers | `pocketbank-w03-db`; `pocketbank-w03-mongo` (profile `mongo`, UNVERIFIED) |
| Volumes | `pocketbank-w03-pgdata`, `pocketbank-w03-mongodata` (named, removed only by `reset.sh --yes`) |
| Start | only through `db-up.sh` (secrets are required: `${VAR:?message}` makes a bare `docker compose up` fail) |
| Scope | no script prunes or touches any other container, image, network or volume |

### 8.2 PostgreSQL service (`db`)

| Setting | Value | Reason |
|---|---|---|
| image | `postgres:16` | multi-architecture; pin by digest after verifying on the Mac (check C-02) |
| publish | `127.0.0.1:20302:5432` | loopback only |
| superuser / database | `pocketbank_admin` / `pocketbank` | created by the image |
| application role | `pocketbank_app` (LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE) | created once by `db/init/10-roles-and-schemas.sh` on the FIRST start with an empty volume; schemas `pocketbank` and `pocketbank_test`; `REVOKE ALL ON DATABASE ... FROM PUBLIC`; `GRANT pg_monitor` so `db.sh` can see other sessions (trade-off documented in the script) |
| `deadlock_timeout` | `500ms` (PostgreSQL default 1 s) | makes the controlled deadlock of S03-06 finish quickly (check C-07) |
| `max_connections` | `100` | connection budget, section 13 |
| `log_lock_waits` | `on` | logs a line for every lock wait longer than `deadlock_timeout`: evidence for S03-06 and S03-10 |
| `restart` | `"no"` | the container does not come back by itself after a Docker restart |
| `mem_limit`, `shm_size` | `512m`, `128m` | ASSUMPTION sized for a laptop; check C-18 for Docker Desktop memory |
| health check | `pg_isready -h 127.0.0.1 -p 5432 -U pocketbank_admin -d pocketbank`, every 3 s, 20 retries, 5 s start period | `-h 127.0.0.1` forces TCP, so it cannot report healthy while the init script is still running on the unix socket |
| init mount | `./db/init` read-only into `/docker-entrypoint-initdb.d` | runs only on an empty volume: changing the script later needs `reset.sh --yes` |
| `pg_stat_statements` | NOT installed (no `shared_preload_libraries`) | 17 section 8 item 68 |

Settings applied per connection by the application (not by Compose): `statement_timeout = 5000`, `lock_timeout = 3000` (Hikari init SQL). The `psql` helper (`dc_exec_psql`) connects as `pocketbank_app` over TCP to the host name `db` INSIDE the container,
so pg_hba does not trust it and the password is genuinely verified (check C-02; symptom if it fails: `could not translate host name "db"`). Those psql sessions do NOT get the two timeouts.

### 8.3 MongoDB service (`mongo`, UNVERIFIED, checks C-13 and C-14)

| Setting | Value | Reason |
|---|---|---|
| image | `mongo:7` | multi-architecture (verify) |
| profile | `mongo` | not started unless asked: `db-up.sh --mongo` |
| publish | `127.0.0.1:20303:27017` | loopback only |
| root user | `pb_mongo_admin`, password from `PB_MONGO_ROOT_PASSWORD` | the application also uses the root user (17 section 8 item 17) |
| replica set | single-node `rs0`, `--keyFile /tmp/keyfile`, `--bind_ip_all` | multi-document transactions need a replica set; this is not a claim that MongoDB lacks ACID |
| keyfile | content from `PB_MONGO_KEYFILE_CONTENT` written inside the container, `chmod 400`, `chown mongodb:mongodb` | mongod refuses a group- or world-readable keyfile |
| health check | `sh /pb-mongo/init-replset.sh` every 5 s, 30 retries, 15 s start period | initiates `rs0` once and exits 0 only for PRIMARY; authenticates from JavaScript with `process.env` so the password is on no command line |
| `mem_limit` | `1g` | ASSUMPTION |
| application client | server selection timeout 3000 ms; `ClientSession` with snapshot read concern and majority write concern; `maxCommitTime` = the transaction timeout | see observation O-80 in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) |

---

## 9. The .run folder

`.run/` is created by the scripts in `week-03` (mode 700, git-ignored; `umask 077`). It is NOT an IDE run-configuration folder; the project ships no IDE files. Treat the whole folder as sensitive and delete it with `bash scripts/reset.sh --yes`.

| Path | Created by | Content | Secret | Lifetime |
|---|---|---|---|---|
| `.run/db-admin-password` | `db-up.sh` | 32 random letters and digits (superuser) | yes | until `reset.sh --yes` |
| `.run/db-app-password` | `db-up.sh` | 32 random letters and digits (`pocketbank_app`) | yes | until `reset.sh --yes` |
| `.run/mongo-root-password` | `db-up.sh --mongo` | 32 random letters and digits (UNVERIFIED path) | yes | until `reset.sh --yes` |
| `.run/mongo-keyfile-content` | `db-up.sh --mongo` | random base64, 64 characters | yes | until `reset.sh --yes` |
| `.run/admin-token` | `start.sh` | 48 hex characters | yes | replaced at every start |
| `.run/pocketbank.pid` | `start.sh` | pid of the JVM (verified against `pocketbank.jar` before any signal) | no | removed by `stop.sh` |
| `.run/port` | `start.sh` | the port really used; wins over `POCKETBANK_PORT` | no | removed by `stop.sh` |
| `.run/mode` | `start.sh` | one line with the effective flags (section 6.1) | no | removed by `stop.sh` |
| `.run/logs/pocketbank.log` | `start.sh` | stdout and stderr of the JVM, appended across starts | no secret by design; check before sharing | until `reset.sh --yes` |
| `.run/results/*.txt` | `test.sh`, `load.sh`, `run-scenario.sh`, `jfr.sh locks` | `test-<ts>.txt`, `load-<name>-<ts>.txt`, `last-S03-NN.txt` | no | until `reset.sh --yes` |
| `.run/dumps/threads-<ts>.txt` (and `.json`) | `thread-dump.sh` | thread names and stack traces | no (internal) | until `reset.sh --yes` |
| `.run/*.jfr` | `start.sh --jfr`, `jfr.sh` | Flight Recorder files | MAY contain the environment (17 section 8 item 75) | until `reset.sh --yes` |

Passwords are per `.run` lifetime, not per start (17 section 8 item 73): rotation needs `reset.sh --yes`. Deleting `.run/` by hand while the Docker volume survives leaves a volume initialised with passwords that no longer exist
(symptom: `db-up.sh` reports that the application role could not log in); use `reset.sh --yes`.

---

## 10. Secret handling

| Secret | Generated by | Stored in | Reaches the consumer through | Never appears in |
|---|---|---|---|---|
| PostgreSQL superuser password | `db-up.sh` (`LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom`) | `.run/db-admin-password` (600) | environment variable `PB_DB_ADMIN_PASSWORD` for compose | any command line, any committed file, the log |
| PostgreSQL application password | `db-up.sh` | `.run/db-app-password` (600) | `PB_DB_PASSWORD`: compose container environment (init script, `dc_exec_psql` inside the container) and the JVM environment | command lines, `application.properties`, test code |
| Admin token | `start.sh` (`openssl rand -hex 24`) | `.run/admin-token` (600) | JVM environment `PB_ADMIN_TOKEN`; clients send it with `printf 'header = "X-Admin-Token: %s"\n' "$token" \| curl -K -` (stdin, never `-H` on a command line) | `ps` argument lists, the log, error bodies, `toString()` |
| Mongo root password (UNVERIFIED) | `db-up.sh --mongo` | `.run/mongo-root-password` (600) | `PB_MONGO_ROOT_PASSWORD` environment variable; `mongosh` authenticates from JavaScript with `process.env` | any command line; the Mongo URI contains the user only |
| Mongo keyfile content (UNVERIFIED) | `db-up.sh --mongo` | `.run/mongo-keyfile-content` (600) | `PB_MONGO_KEYFILE_CONTENT` container variable, written to a file inside the container | any host file other than `.run/` |

Residual exposure that the documents state openly (never claim otherwise): the container environment is visible through `docker inspect pocketbank-w03-db` and `-mongo` to anyone who can run Docker on this machine, and the JVM environment through
`ps eww` to the same OS user (17 section 8 item 62, check C-17); heap dumps and JFR recordings can contain the environment (item 75); the lab endpoints have no token and rely on loopback plus the lab flag (item 21). All acceptable for a local laboratory,
wrong for production (ADR-015 in [adr/ADR-015-per-run-random-credentials.md](adr/ADR-015-per-run-random-credentials.md), [12-SECURITY.md](12-SECURITY.md)).

Do: keep `.env` free of secrets; run `bash scripts/reset.sh --yes` when finished. Do not: paste a token into a command line, a ticket or a chat; commit `.run/`; share a `.jfr` or a heap dump.

---

## 11. Ports

| Port | Service | Bound to | Source | Notes |
|---|---|---|---|---|
| 20301 | PocketBank (HTTP, actuator on the same port) | `127.0.0.1` | `server.port`, `--port`, `POCKETBANK_PORT` | one application instance at a time; port rule 20000 + week x 100 + n |
| 20302 | PostgreSQL 16 (container port 5432) | `127.0.0.1` | `compose.yaml` (fixed) | `start.sh --port` refuses it |
| 20303 | MongoDB 7 (container port 27017, profile `mongo`, UNVERIFIED) | `127.0.0.1` | `compose.yaml` (fixed) | `start.sh --port` refuses it |

`db-up.sh` refuses to start when the database port is held by something that is not this project's container. There is no management port: the actuator shares 20301 and exposes `health` and `metrics` only.

---

## 12. Restart matrix

| What you change | Rebuild the jar | Restart the application | Restart or recreate the database | Reset the fixture |
|---|---|---|---|---|
| a `start.sh` flag (persistence, lab, pool, heap, port, strategy, isolation, lock order, max attempts, jfr) | no | yes: `bash scripts/stop.sh` then `bash scripts/start.sh ...` | no (mongo: `db-up.sh --mongo` is run by `start.sh`) | optional |
| `application.properties` | yes (`start.sh` rebuilds automatically when a source or resource file is newer than the jar; needs Maven and, the first time, internet) | yes | no | optional |
| Java source | yes (same automatic check) | yes | no | optional |
| `pom.xml` | yes | yes | no | no |
| `db/schema.sql` | yes (it is a classpath resource) | yes (the script is idempotent through `CREATE TABLE IF NOT EXISTS`, so it does NOT alter an existing table: a changed column or constraint on a populated volume needs `bash scripts/reset.sh --yes` or a manual `ALTER`) | no | recommended |
| `compose.yaml` (settings such as `deadlock_timeout`, `max_connections`) | no | no | yes: `docker compose -p pocketbank-w03 -f compose.yaml up -d --force-recreate db` through `bash scripts/db-up.sh` after `bash scripts/stop.sh --with-db` (verify on the Mac) | no (data volume kept) |
| `db/init/10-roles-and-schemas.sh` or a password | no | no | yes: `bash scripts/reset.sh --yes` (the script runs only on an empty volume) | automatic |
| `.env` | no | yes (values are read at `start.sh` time) | no | no |
| `db/lab/plan-lab.sql` | no | no | no | rerun `bash scripts/seed-plan-lab.sh` |
| fixture balance or account count | no | no | no | `bash scripts/seed.sh --accounts N --balance M` |
| `pocketbank.transaction-timeout-seconds`, retry backoff, Hikari timeouts | yes | yes | no | no |
| `statement_timeout` or `lock_timeout` | yes (`connection-init-sql` is in the properties file) | yes (new connections only) | no | no |

Never edit `.run/` files by hand while an instance runs.

---

## 13. Pool and timeout profiles (BLANK measurement tables)

### 13.1 The nesting rule and the budget

The timeouts must nest so that the cheap one fires first. Inside the database the chain is
`deadlock_timeout` 500 ms (the detector wakes up while a lock waits) < `lock_timeout` 3 s (a lock wait ends with 55P03) < `statement_timeout` 5 s = transaction timeout 5 s (one attempt ends). Hikari's connection timeout of 1 s is a separate clock: it applies BEFORE the transaction starts (waiting for a connection) and ends in 503 `db_busy`.
Worst-case wall time of one request that keeps meeting a lock: 5 attempts x 3 s lock wait + 150 ms cumulative backoff = about 15.2 s (ESTIMATE, the same figure as C-20 in [17-VERIFICATION.md](17-VERIFICATION.md)); see [05-NOTES.md](05-NOTES.md) for the derivation.

Connection budget (ASSUMPTION, ILLUSTRATIVE): `max_connections` 100; PostgreSQL reserves 3 slots for superusers by default (UNVERIFIED for this image) so about 97 are usable; the application pool is at most 50 (script cap); a test run opens up to two pools of 10 at once (`@DirtiesContext`
keeps at most two contexts alive); `db.sh` and the init login check each add one short-lived psql session. 50 + 20 + a few sessions stays below 97.

Pool bound (Little's Law, ILLUSTRATIVE): throughput <= N / W with W the average transaction time. For W = 5 ms (ASSUMPTION) a pool of 10 allows at most 2000 transactions per second; for W = 20 ms (a gap or a lock wait) at most 500 per second. A single hot account is bounded by 1 / T_lock instead
(5 ms hold gives about 200 transfers per second on that account regardless of pool size). A bigger pool therefore does not help a hot row and increases the number of sessions waiting on the same lock.

### 13.2 Profiles (what each start command configures; all values are configuration, not measurements)

| Profile | Command (working directory `week-03`) | Pool | Retry | Lab | Purpose |
|---|---|---|---|---|---|
| P1 default | `bash scripts/start.sh` | 10 | 5 attempts, 10..200 ms | off | the secure baseline; S03-01, S03-02, S03-04 |
| P2 lab | `bash scripts/start.sh --lab` | 10 | 5 | on | S03-05, S03-07, S03-08, S03-09 |
| P3 deadlock demo | `bash scripts/start.sh --lab --lock-order REQUEST` (S03-06 does its own restarts) | 10 | 5 | on | lock-order deadlock and retry |
| P4 no retry | `bash scripts/start.sh --lab --max-attempts 1` | 10 | 1 attempt | on | visible 503 `try_again` |
| P5 tiny pool | `bash scripts/start.sh --lab --pool 3` | 3 | 5 | on | pool saturation, 503 `db_busy` (S03-10 part B) |
| P6 strict isolation | `bash scripts/start.sh --isolation SERIALIZABLE` | 10 | 5 | off | serialization failures and retries |
| P7 big pool | `bash scripts/start.sh --pool 50` | 50 | 5 | off | shows that more connections do not lift a hot-row ceiling |
| P8 JPA | `bash scripts/start.sh --lab --persistence jpa` | 10 | 5 | on | adapter comparison (S03-11) |
| P9 MongoDB (UNVERIFIED) | `bash scripts/start.sh --lab --persistence mongo` | 10 (PostgreSQL pool still starts) | 5 | on | S03-12 |

### 13.3 BLANK measurement tables (fill on the Mac; never fill from a prediction)

Hot-account throughput (same pair of accounts, `TransferClient --mode same-direction`, 1000 transfers, record the counters from `GET /admin/stats` via `bash scripts/health.sh`):

| Profile | Concurrency | Elapsed ms | Committed | try_again | db_busy | Retries | Deadlocks | Version conflicts | Pool pending max |
|---|---|---|---|---|---|---|---|---|---|
| P1 | 10 | | | | | | | | |
| P1 | 50 | | | | | | | | |
| P5 | 10 | | | | | | | | |
| P7 | 50 | | | | | | | | |
| P6 | 10 | | | | | | | | |

Timeout behaviour (one forced condition each):

| Condition | Command or action | Expected (PREDICTED) | Observed status | Observed time | Log line seen |
|---|---|---|---|---|---|
| lock held 8 s by psql | C-20 drill | 201 after about 8 s, `attempts` 3 | | | |
| attempts exhausted | P4 plus a 4 s lock hold | 503 `try_again`, `Retry-After: 1` | | | |
| pool exhausted | P5 plus 8 requests with `gapMs` 1500 | some 503 `db_busy` | | | |
| deadlock | P3, opposite pair, `gapMs` 200 | 201 for both, one with `attempts` 2 | | | |

Connection budget check:

| Quantity | Command | Observed |
|---|---|---|
| `app_connections` with pool 10 warm | `bash scripts/db.sh activity` | |
| `max_connections` | `bash scripts/db.sh psql -- -c 'SHOW max_connections'` | |
| `deadlock_timeout` | `bash scripts/db.sh psql -- -c 'SHOW deadlock_timeout'` | |

(`SHOW lock_timeout` in that psql session shows the server default, not the application's per-connection value: the psql helper does not run the init SQL.)

---

## 14. Mistakes table

| Mistake | Symptom | Fix |
|---|---|---|
| exporting `POCKETBANK_PERSISTENCE=jpa` before `start.sh` | the instance starts as jdbc; log says "ignored inherited variables: POCKETBANK_PERSISTENCE" | use `--persistence jpa` |
| putting a password or token in `.env` | silently ignored | delete the line; secrets are generated into `.run/` |
| `--max-attempts 30` | start-up fails: `pocketbank.retry.max-attempts must be 1..20` after the script accepted it (item 72) | use 1..20 |
| `--strategy UNSAFE_READ_MODIFY_WRITE` without `--lab` | script refuses at once | add `--lab` |
| `--lock-order REQUEST` without `--lab` | script refuses | add `--lab` |
| `--pool 2` then the isolation probe | 400 `probe_needs_pool` | use `--pool 3` or more |
| `--pool 80` | script refuses (1..50) | stay within the budget |
| deleting `.run/` by hand | database login check fails on the next `db-up.sh` | `bash scripts/reset.sh --yes` |
| `reset.sh --yes` while a measurement is unsaved | results and logs deleted | copy `.run/results/` first |
| editing `compose.yaml` and expecting the change at once | old settings keep running | recreate the container (section 12) |
| editing `db/init/10-roles-and-schemas.sh` | no effect (runs on an empty volume only) | `reset.sh --yes` |
| starting a second instance with `--port 20311` | refused: an instance is already recorded; `stop.sh` first | one instance at a time |
| expecting `SHOW lock_timeout` in the psql helper to show 3 s | shows the server default | the 3 s value lives in the application's pooled connections |
| lab mode left on | `/lab/**` answers; flawed defaults accepted | restart without `--lab` |
| `--heap 256` | script refuses: needs a unit (`256m`) | `--heap 256m` |
| a scenario run after `start.sh --lab --pool 2` from `.env` | probe scenario fails with 400 | remove `POCKETBANK_POOL_SIZE` from `.env` or set it above 2 |
| running `mvn` directly with leftover `SPRING_*` exports | tests see unexpected settings | use `bash scripts/test.sh` (it scrubs) |
| editing the properties file and starting with a stale jar | old values | `start.sh` rebuilds when sources are newer; a failed rebuild stops the start |
| using the Mongo path without `db-up.sh --mongo` | `start.sh` runs it for `--persistence mongo`; S03-12 alone is SKIPPED | start the container first (UNVERIFIED) |

---

## 15. Verify on the Mac

| Item | Check |
|---|---|
| Boot 4 relaxed binding of the `POCKETBANK_*`, `SPRING_DATASOURCE_*` and `PB_*` placeholders; the `effective settings:` line | C-19 |
| `connection-init-sql` with two statements; 55P03 and 57014 mapping | C-20 |
| `deadlock_timeout=500ms` takes effect; PostgreSQL log lines | C-07 |
| `postgres:16` and `mongo:7` are multi-architecture; `db` service-name login | C-02 |
| Compose interpolation of inactive-profile variables; replica-set start; `mongosh` `process.env` | C-13, C-14 |
| `ps eww` and `docker inspect` exposure | C-17 |
| Docker Desktop memory for two database containers | C-18 |
| JFR option `jdk.InitialEnvironmentVariable#enabled=false` | C-17, C-20 |
| bash 3.2 behaviour of every script | C-16 |
