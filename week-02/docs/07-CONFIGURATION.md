# 07 - Configuration (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Every property, variable and flag below was read from the files of this project
(`src/main/resources/application.properties`, `compose.yaml`, `env.example`, `db/init/10-roles-and-schemas.sh`, `scripts/*.sh`, the
test support classes). Nothing was started, so every statement about run-time behaviour is PREDICTED and every statement about
Spring Boot 4.0.0, Spring Framework 7, HikariCP, PostgreSQL 16, Docker Desktop, macOS or JDK output formats is UNVERIFIED until the
checks of [17-VERIFICATION.md](17-VERIFICATION.md) run on the Mac ("verify on the Mac"). Sizing numbers are ESTIMATE or ASSUMPTION
and labelled as such; the measurement tables are blank on purpose.

Contents:

1. How configuration reaches the application (precedence)
2. Relaxed binding: property name to environment variable
3. `application.properties`, key by key (40 keys)
4. Environment variables, complete list
5. `scripts/start.sh` flags and what each one sets
6. The effective-value log lines
7. `.env` (from `env.example`)
8. Docker Compose and the database container
9. Test configuration
10. The `.run/` directory (files created at run time)
11. Secret handling
12. Resource profiles and tuning consequences
13. Ports and port conflicts
14. Which change needs which restart
15. Configuration mistakes and their symptoms

---

## 1. How configuration reaches the application

Spring Boot reads property sources in a fixed order; the first source that has a key wins. The sources that matter here, highest
precedence first (this is the documented Boot order; UNVERIFIED for 4.0.0, check C-01):

| Rank | Source | Used by this project for |
|---|---|---|
| 1 | command-line arguments of the JVM (`java -jar phonerush.jar --server.port=N`) | `start.sh` passes exactly one: `--server.port=<port>` |
| 2 | Java system properties (`-Dname=value`) | `start.sh` passes `-Dspring.threads.virtual.enabled=true` (flag `--vthreads`) |
| 3 | operating-system environment variables (relaxed names, section 2) | every other `start.sh` flag, the secrets, the database URL |
| 4 | `application.properties` inside the jar (`classpath:/application.properties`) | the defaults of section 3 |

Nothing is read from an external `application.properties`, a profile file or a config server; there are no Spring profiles in this
project. Consequences:

- A value exported in your shell before `start.sh` is inherited by the JVM unless `start.sh` overrides it (section 6 and the
  warning in section 15). `start.sh` does NOT scrub the ambient environment (observation O-36 in
  [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md)); `test.sh` does.
- A command-line argument beats an environment variable: `--server.port` beats `SERVER_PORT`.
- The scripts and the Java lab tools have their own, separate configuration (sections 4, 5, 7); the lab tools take only command
  line options, no environment, except the single variable named by `LoadGenerator --token-env`.

---

## 2. Relaxed binding: property name to environment variable

Rule used by Boot for environment variables: upper-case the key, replace `.` and `-` by `_`. For `@ConfigurationProperties`
(`phonerush.*`, Hikari, Tomcat) this is the documented relaxed binding. For plain placeholders and `@Value` (the admin token, the
expiry interval inside `@Scheduled`, the database URL and password placeholders in `application.properties`) Boot's environment
property source performs a similar lookup; this project relies on it and the check is C-19 (UNVERIFIED).

| Property key | Environment variable |
|---|---|
| `server.port` | `SERVER_PORT` |
| `server.tomcat.threads.max` | `SERVER_TOMCAT_THREADS_MAX` |
| `spring.threads.virtual.enabled` | `SPRING_THREADS_VIRTUAL_ENABLED` |
| `spring.datasource.hikari.maximum-pool-size` | `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE` |
| `spring.datasource.hikari.minimum-idle` | `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE` |
| `spring.datasource.hikari.connection-timeout` | `SPRING_DATASOURCE_HIKARI_CONNECTION_TIMEOUT` |
| `spring.jdbc.template.query-timeout` | `SPRING_JDBC_TEMPLATE_QUERY_TIMEOUT` |
| `phonerush.lab.enabled` | `PHONERUSH_LAB_ENABLED` |
| `phonerush.lab.unsafe-gap-ms` | `PHONERUSH_LAB_UNSAFE_GAP_MS` |
| `phonerush.reservation.ttl-seconds` | `PHONERUSH_RESERVATION_TTL_SECONDS` |
| `phonerush.reservation.mode` | `PHONERUSH_RESERVATION_MODE` |
| `phonerush.expiry.worker-enabled` | `PHONERUSH_EXPIRY_WORKER_ENABLED` |
| `phonerush.expiry.interval-ms` | `PHONERUSH_EXPIRY_INTERVAL_MS` |
| `phonerush.expiry.batch` | `PHONERUSH_EXPIRY_BATCH` |
| `phonerush.admission.mode` | `PHONERUSH_ADMISSION_MODE` |
| `phonerush.admission.checkout.max-concurrent` | `PHONERUSH_ADMISSION_CHECKOUT_MAX_CONCURRENT` |
| `phonerush.admission.checkout.max-queue` | `PHONERUSH_ADMISSION_CHECKOUT_MAX_QUEUE` |
| `phonerush.admission.checkout.max-wait-ms` | `PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS` |
| `phonerush.admission.read.max-concurrent` | `PHONERUSH_ADMISSION_READ_MAX_CONCURRENT` |
| `phonerush.admission.read.max-queue` | `PHONERUSH_ADMISSION_READ_MAX_QUEUE` |
| `phonerush.admission.read.max-wait-ms` | `PHONERUSH_ADMISSION_READ_MAX_WAIT_MS` |
| `phonerush.admin.token` | `PHONERUSH_ADMIN_TOKEN` |
| `phonerush.fixture.sku` / `phonerush.fixture.stock` | `PHONERUSH_FIXTURE_SKU` / `PHONERUSH_FIXTURE_STOCK` |

`PHONERUSH_DB_URL` and `PHONERUSH_DB_PASSWORD` are not relaxed names of a property: they are the explicit placeholders
`${PHONERUSH_DB_URL:...}` and `${PHONERUSH_DB_PASSWORD:}` written into `spring.datasource.url` and `spring.datasource.password`.

---

## 3. `application.properties`, key by key

Defaults are what the file contains (40 keys). "Restart" means the JVM must be restarted (every key; there is no hot reload,
no actuator `refresh`, no `spring-boot-devtools`). "Validated" names where a bad value is rejected.

### 3.1 HTTP server

| Key | Default | Meaning | Validated | Tuning consequence |
|---|---|---|---|---|
| `spring.application.name` | `phonerush` | name in logs and metrics tags | no | none |
| `server.address` | `127.0.0.1` | the listening interface: loopback only | no (a wrong value fails at bind) | changing it to `0.0.0.0` publishes the unauthenticated lab and read endpoints to the network; do not (ADR-013). `SecureDefaultsTest` checks the property value, not the socket |
| `server.port` | `20201` | application port | OS bind; `start.sh` range 1024..65535 and not 20202 | a clash makes the JVM exit; see section 13 |
| `server.tomcat.threads.max` | `200` | request threads (platform mode) | `start.sh --tomcat-threads` 1..1000 | more threads than pool permits only lengthens the queue for a connection (Little's Law, section 12); fewer than the lane permits caps concurrency below the lane |
| `server.tomcat.accept-count` | `100` | OS-level backlog once all request threads are busy | no | a full backlog refuses connections (connection refused or reset) before the application can answer 503 |
| `server.tomcat.max-connections` | `2000` | open sockets Tomcat accepts | no | above this the OS backlog is used; 100 users in S02-07 stay far below |
| `server.tomcat.connection-timeout` | `10s` | idle time allowed to send the request line and headers | no | protects against slow-header clients; unrelated to request run time |
| `server.tomcat.max-http-form-post-size` | `16KB` | cap for form posts only | no | JSON bodies are NOT capped (item 16, OPEN) |
| `server.max-http-request-header-size` | `16KB` | cap for request headers | no | an over-long header gets 400 or 431 from Tomcat (UNVERIFIED) |
| `spring.threads.virtual.enabled` | `false` | Tomcat and the scheduler use virtual threads when `true` | no | the request thread count stops limiting concurrency; the pool and the lanes still do (ADR-009) |

### 3.2 Database and pool

| Key | Default | Meaning | Validated | Tuning consequence |
|---|---|---|---|---|
| `spring.datasource.url` | `${PHONERUSH_DB_URL:jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush}` | JDBC URL; `currentSchema` selects `phonerush`, `baseline` or `phonerush_test` | the driver; Hikari at start | the baseline instance and the tests differ only here (and in `reservation.mode`) |
| `spring.datasource.username` | `phonerush_app` | the non-superuser application role | n/a | not overridable from a script (only through `SPRING_DATASOURCE_USERNAME`) |
| `spring.datasource.password` | `${PHONERUSH_DB_PASSWORD:}` | empty when the variable is missing | the database (authentication fails) | never a literal; empty fails fast at start (10 s) |
| `spring.datasource.hikari.pool-name` | `phonerush` | name in logs and JMX | no | none |
| `spring.datasource.hikari.maximum-pool-size` | `10` | maximum connections, and with `minimum-idle` equal the fixed size | `start.sh --pool` 1..100 | database capacity is bounded by `pool / hold time` (section 12.1) |
| `spring.datasource.hikari.minimum-idle` | `10` | connections kept open | no | equal to the maximum means a fixed-size pool; for `--pool 2` the script sets both; setting only the maximum relies on Hikari capping the minimum (item 28, OPEN, UNVERIFIED) |
| `spring.datasource.hikari.connection-timeout` | `1000` (ms) | how long a thread waits for a connection before `SQLTransientConnectionException` (mapped to 503 `db_busy`) | Hikari accepts 250 ms and up | the knob that turns exhaustion into a fast, retryable answer; raising it to 30000 (Hikari default) lets requests pile up for 30 s |
| `spring.datasource.hikari.initialization-fail-timeout` | `10000` (ms) | how long start-up retries the first connection | no | a wrong password or a stopped database makes the JVM exit after about 10 s instead of starting broken |
| `spring.jdbc.template.query-timeout` | `2s` | statement timeout for `JdbcClient` statements outside transactions | Boot converts the duration | inside a `TransactionTemplate` the REMAINING transaction time replaces it (item 3; UNVERIFIED, checks C-07, C-12); whether `JdbcClient` honours it at all is UNVERIFIED |
| `spring.sql.init.mode` | `always` | run the schema script at every start | no | safe only because `schema.sql` is idempotent; it never drops anything (ADR-016) |
| `spring.sql.init.schema-locations` | `classpath:db/schema.sql` | the script | no | runs in the schema named by `currentSchema` |

### 3.3 Actuator

| Key | Default | Meaning | Tuning consequence |
|---|---|---|---|
| `management.endpoints.web.exposure.include` | `health,metrics` | the only exposed endpoints | `env`, `beans`, `heapdump`, `threaddump`, `mappings`, `configprops`, `loggers`, `shutdown` stay 404 (tested by `SecureDefaultsTest`); adding `env` or `heapdump` would expose secrets |
| `management.endpoint.health.show-details` | `never` | health shows only `{"status":"UP"}` | `always` would reveal database details to anyone on loopback |

### 3.4 Application (`phonerush.*`)

| Key | Default | Meaning | Validated by | Tuning consequence |
|---|---|---|---|---|
| `phonerush.fixture.sku` | `PHONE-001` | SKU created at start-up | not at all (the scripts and `db.sh invariants` hard-code `PHONE-001`) | changing it breaks `db.sh`, the scenarios and `FlashSaleClient` defaults |
| `phonerush.fixture.stock` | `3` | initial stock when the row does not yet exist | `FixtureService.reset` checks 0..1000; the start-up path does not (a negative value would violate the CHECK and the start-up listener would fail, UNVERIFIED) | an existing row is never overwritten at start |
| `phonerush.reservation.ttl-seconds` | `120` | seconds a RESERVED row holds stock | `StrategyConfig` (>= 1); `start.sh` 1..86400 | short TTLs return stock quickly but fail slow shoppers (confirm 409); S02-04 uses 6 |
| `phonerush.reservation.mode` | `atomic` | checkout strategy: `atomic` or `unsafe` | `StrategyConfig` (`unsafe` needs lab mode) | `unsafe` is the oversell demonstration |
| `phonerush.expiry.worker-enabled` | `true` | the scheduled sweep runs | no | `false` makes sweeps explicit (`POST /admin/expire`); the scenarios use it for determinism |
| `phonerush.expiry.interval-ms` | `1000` | delay between sweeps (fixed delay) | `StrategyConfig` (>= 50) | each sweep borrows a pool connection outside the lanes (item 26) |
| `phonerush.expiry.batch` | `50` | reservations expired per sweep | `StrategyConfig` (>= 1) | caps one sweep (and one `/admin/expire` call) at 50; a larger backlog needs several sweeps |
| `phonerush.admission.mode` | `bounded` | lane mode: `bounded` or `unbounded` | `Admission` (`unbounded` needs lab mode) | `unbounded` removes the lane limits (the baseline for S02-05..S02-09) |
| `phonerush.admission.checkout.max-concurrent` | `4` | checkout permits (reserve and confirm) | `AdmissionGate` (>= 1) | keep at or below the pool size, or `db_busy` replaces `admission_rejected` |
| `phonerush.admission.checkout.max-queue` | `8` | waiters allowed behind the permits | `AdmissionGate` (>= 0) | more than that gets 503 at once |
| `phonerush.admission.checkout.max-wait-ms` | `500` | longest wait for a permit | `AdmissionGate` (>= 0); `start.sh` 100..60000 | a cold first burst may exceed 500 ms (item 9); scenarios pass 5000 |
| `phonerush.admission.read.max-concurrent` | `4` | read-lane permits (product, cart, inventory, reservation read, lab holds) | `AdmissionGate` (>= 1) | the read lane is the bulkhead that keeps reads from starving checkout |
| `phonerush.admission.read.max-queue` | `8` | read waiters | `AdmissionGate` (>= 0) | |
| `phonerush.admission.read.max-wait-ms` | `500` | read wait | `AdmissionGate` (>= 0) | |
| `phonerush.admin.token` | empty | admin token; empty means ALL admin endpoints answer 503 `admin_disabled` | `AdminAuth` | `start.sh` generates a random one per run; never commit a value |
| `phonerush.lab.enabled` | `false` | creates `LabController` and permits `unsafe`, `unbounded` and `holdMs` | n/a | lab endpoints have no token (item 17); keep off outside experiments |
| `phonerush.lab.unsafe-gap-ms` | `0` | pause inside the unsafe read-modify-write | `StrategyConfig` takes `max(0, value)`; `start.sh` 0..5000 | widens the race window so the oversell shows reliably (item 25) |

---

## 4. Environment variables, complete list

### 4.1 Read by the application (JVM environment)

| Variable | Set by | Value | Secret | Notes |
|---|---|---|---|---|
| `PHONERUSH_DB_PASSWORD` | `start.sh` (from `.run/db-app-password`); `test.sh` | 32 characters `A-Za-z0-9` | YES | the only source of the database password |
| `PHONERUSH_DB_URL` | `start.sh` | `jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush` (baseline: `currentSchema=baseline`) | no | |
| `PHONERUSH_ADMIN_TOKEN` | `start.sh` (from `.run/admin-token`) | 48 hexadecimal characters | YES | not set at all means admin disabled |
| `PHONERUSH_RESERVATION_MODE` | `start.sh` | `atomic`; `unsafe` for `--baseline` | no | always set by `start.sh` |
| `PHONERUSH_ADMISSION_MODE` | `start.sh` | `bounded`; `unbounded` with `--unbounded` | no | always set |
| `PHONERUSH_LAB_ENABLED` | `start.sh --lab` or `--baseline` | `true` | no | set only when lab mode is requested (otherwise an exported value leaks in, O-36) |
| `PHONERUSH_LAB_UNSAFE_GAP_MS` | `--gap-ms` | 0..5000 | no | |
| `PHONERUSH_RESERVATION_TTL_SECONDS` | `--ttl-seconds` or `PHONERUSH_TTL_SECONDS` | 1..86400 | no | |
| `PHONERUSH_EXPIRY_WORKER_ENABLED` | `--no-worker` | `false` | no | |
| `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE`, `SPRING_DATASOURCE_HIKARI_MINIMUM_IDLE` | `--pool N` or `PHONERUSH_POOL_SIZE` | N (1..100), both equal | no | |
| `SERVER_TOMCAT_THREADS_MAX` | `--tomcat-threads N` or `PHONERUSH_TOMCAT_THREADS` | 1..1000 | no | |
| `PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS` | `--checkout-max-wait-ms N` or the same variable exported | 100..60000 | no | read ONLY from the real environment, never from `.env` (not in `ENV_KEYS`) |
| any other `PHONERUSH_*`, `SPRING_*`, `SERVER_*` | you | n/a | n/a | inherited by the JVM (O-36); examples: `PHONERUSH_EXPIRY_INTERVAL_MS`, `PHONERUSH_ADMISSION_READ_MAX_CONCURRENT`, `SPRING_DATASOURCE_USERNAME` |

`start.sh` explicitly UNSETS `PHONERUSH_DB_ADMIN_PASSWORD`, `PGPASSWORD` and `PHONERUSH_PORT` in the subshell that starts the JVM, so
the administrator password and any ambient `PGPASSWORD` never reach the application process. `JAVA_HOME` is never read or set
(`require_java21` uses the `java` found on `PATH`).

### 4.2 Read by the scripts (your shell or `.env`)

| Variable | In `.env` | Default | Read by | Effect |
|---|---|---|---|---|
| `PHONERUSH_PORT` | yes | 20201 | `lib.sh` (`kind_port`), `start.sh` | port of the normal instance for every script; wins over `.run/port`; a mismatch with `--port` prints a warning |
| `PHONERUSH_HEAP` | yes | `512m` | `start.sh` | `-Xms` and `-Xmx` (pattern `^[0-9]{1,5}[mMgG]$`) |
| `PHONERUSH_POOL_SIZE` | yes | none (application default 10) | `start.sh` | like `--pool`; the flag wins |
| `PHONERUSH_TOMCAT_THREADS` | yes | none (200) | `start.sh` | like `--tomcat-threads` |
| `PHONERUSH_TTL_SECONDS` | yes | none (120) | `start.sh` | like `--ttl-seconds` |
| `PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS` | NO | none (500) | `start.sh` | see 4.1 |
| `PHONERUSH_DB_ADMIN_PASSWORD` | NEVER | from `.run/db-admin-password` | `lib.sh` `load_db_passwords` (exports it for Compose) | the PostgreSQL superuser `phonerush_admin` password; ignored from `.env` |
| `PHONERUSH_DB_PASSWORD` | NEVER | from `.run/db-app-password` | the same | ignored from `.env` |
| `PHONERUSH_ADMIN_TOKEN` | NEVER | from `.run/admin-token` | `start.sh` generates it; no script reads the variable | ignored from `.env` |
| `DB_SCHEMA`, `DB_INTERACTIVE` | no | `phonerush`, `0` | `lib.sh` `dc_exec_psql` | internal to `db.sh`; the schema is whitelisted |
| `PHONERUSH_LIB_LOADED` | no | unset | `lib.sh` | source-once guard |

### 4.3 Read by the tests and tools

| Variable | Read by | Meaning |
|---|---|---|
| `PHONERUSH_TEST_JDBC_URL` | `DbTestSupport` (from `test.sh`) | JDBC URL of the test database; default `jdbc:postgresql://127.0.0.1:20202/phonerush?currentSchema=phonerush_test`; must start with `jdbc:postgresql:` (never H2) |
| `PHONERUSH_DB_PASSWORD` | `DbTestSupport` | password of `phonerush_app`; missing means the tests FAIL loudly |
| the variable named by `LoadGenerator --token-env NAME` | `LoadGenerator` | sent as `X-Admin-Token`, never printed |

### 4.4 Read by PostgreSQL and Compose

| Variable | Where | Meaning |
|---|---|---|
| `POSTGRES_DB` = `phonerush`, `POSTGRES_USER` = `phonerush_admin` | `compose.yaml` | database and superuser created by the image on first start |
| `POSTGRES_PASSWORD` | `compose.yaml`, from `${PHONERUSH_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}` | superuser password (SECRET) |
| `PHONERUSH_DB_PASSWORD` | `compose.yaml`, from `${PHONERUSH_DB_PASSWORD:?run scripts/db-up.sh}` | read inside the container by the init script (role password) and by the `psql` wrapper (`PGPASSWORD`) (SECRET) |
| `PGPASSWORD`, `PGOPTIONS` | set INSIDE the container by `dc_exec_psql` for one `psql` process | `PGOPTIONS=-csearch_path=<schema>`; never exported on the host |

The `:?` form makes Compose refuse to start (or even to run `exec`, `stop`, `down`) when either variable is missing; that is why the
scripts always load the password files first and why teardown uses a non-secret placeholder when the files are gone.

---

## 5. `scripts/start.sh` flags

Working directory `week-02`: `bash scripts/start.sh [flags]`. Every value is validated before anything starts.

| Flag | Range | Effective setting | Needs |
|---|---|---|---|
| `--heap 512m` | `^[0-9]{1,5}[mMgG]$` | `-Xms` and `-Xmx` (default `PHONERUSH_HEAP` or 512m); `-XX:+UseG1GC` is always added | |
| `--vthreads` | flag | `-Dspring.threads.virtual.enabled=true` | |
| `--carriers N` | 1..64 | `-Djdk.virtualThreadScheduler.parallelism=N` and `-Djdk.virtualThreadScheduler.maxPoolSize=N` | `--vthreads` |
| `--lab` | flag | `PHONERUSH_LAB_ENABLED=true` | |
| `--unbounded` | flag | `PHONERUSH_ADMISSION_MODE=unbounded` | `--lab` |
| `--gap-ms N` | 0..5000 | `PHONERUSH_LAB_UNSAFE_GAP_MS=N` | `--lab` (implied by `--baseline`) |
| `--pool N` | 1..100 | `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE=N` and `..._MINIMUM_IDLE=N` | |
| `--tomcat-threads N` | 1..1000 | `SERVER_TOMCAT_THREADS_MAX=N` | |
| `--ttl-seconds N` | 1..86400 | `PHONERUSH_RESERVATION_TTL_SECONDS=N` | |
| `--checkout-max-wait-ms N` | 100..60000 | `PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS=N` | |
| `--no-worker` | flag | `PHONERUSH_EXPIRY_WORKER_ENABLED=false` | |
| `--baseline` | flag | second instance: port 20203, `currentSchema=baseline`, `PHONERUSH_RESERVATION_MODE=unsafe`, implies `--lab`, files `.run/baseline.*`, log `.run/logs/baseline.log` | |
| `--port N` | 1024..65535, not 20202 | `--server.port=N` as a command-line argument | |
| `--jfr .run/FILE.jfr` | `^\.run/[A-Za-z0-9._/-]+\.jfr$`, no `..` | `-XX:StartFlightRecording=name=phonerush,filename=FILE,settings=profile,dumponexit=true,jdk.InitialEnvironmentVariable#enabled=false` (option syntax UNVERIFIED, C-17 and C-20) | |
| `--trace-pinned` | flag | `-Djdk.tracePinnedThreads=short` (the effect on JDK 21 vs later JDKs: verify on the Mac) | |
| `-h`, `--help` | | prints the header | |

Other behaviour, in order: refuses a second instance of the same kind (the message names `stop.sh --only KIND`); refuses a port that
accepts connections; runs `db-up.sh`; builds the jar when it is missing or older than `src/main` or `pom.xml`; creates
`.run/admin-token` (48 hex characters from `openssl rand -hex 24`, or 24 bytes of `/dev/urandom` through `od`) unless the OTHER
instance is running, in which case that token is reused (both instances must accept the one token file); reads
`.run/db-app-password`; starts the JVM from the project directory with `nohup`; waits up to 90 s for `/actuator/health` to
report UP; on failure prints the last 25 log lines and stops the instance.

JVM options that are never set: no `-XX:MaxRAMPercentage`, no explicit GC pause target, no `-XX:+HeapDumpOnOutOfMemoryError` (a
heap dump would contain the secrets of section 11). Heap = `-Xms` = `-Xmx`, so the process does not resize.

---

## 6. The effective-value log lines

`start.sh` prints, before starting the JVM, one line per tunable that a flag, the environment or `.env` can change, then one summary
line. All go to standard error with the prefix `[phonerush] `. The label is padded; the shape is (PREDICTED, from the script text):

```
[phonerush] effective hikari pool size       = 2  (source: flag --pool)
[phonerush] effective tomcat threads max     = 200  (source: application default, application.properties)
[phonerush] effective reservation ttl (s)    = 6  (source: flag --ttl-seconds)
[phonerush] effective checkout max wait (ms) = 5000  (source: flag --checkout-max-wait-ms)
[phonerush] starting app: heap=512m vthreads=false carriers=default lab=true admission=bounded reservation=atomic pool=2 tomcat-threads=default ttl=6 checkout-wait-ms=5000 worker=off port=20201
```

Possible sources: `flag --pool`, `flag --tomcat-threads`, `flag --ttl-seconds`, `flag --checkout-max-wait-ms`,
`environment (PHONERUSH_POOL_SIZE)` (or the matching variable), `.env (PHONERUSH_POOL_SIZE)` (or the matching key), and, when the
value is empty, `application default, application.properties` with the default read from the file by `prop_default`. The
`effective` lines cover ONLY these four tunables; the other inherited variables (O-36) are not reported. The same facts are
persisted, after the JVM has been launched, into `.run/mode` (or `.run/baseline.mode`) as one `key=value` line:

```
kind=app port=20201 heap=512m vthreads=false carriers=none lab=true admission=bounded reservation=atomic pool=2 tomcat_threads=default gap_ms=0 ttl_seconds=6 checkout_wait_ms=5000 worker=off jfr=none
```

On success `start.sh` prints `ready: http://127.0.0.1:<port>  (<kind>, pid <pid>, log .run/logs/<kind log>)` and a reminder that the
token file is `.run/admin-token` and is never printed.

---

## 7. `.env` (from `env.example`)

`env.example` is the template (the generation tool cannot write a file starting with `.env`); on the Mac `cp env.example .env` is
optional. `.env` is git-ignored.

| Key | `env.example` value | Equals the application default | Used for |
|---|---|---|---|
| `PHONERUSH_PORT` | `20201` | yes | port of the normal instance |
| `PHONERUSH_HEAP` | `512m` | n/a (script default) | JVM heap |
| `PHONERUSH_POOL_SIZE` | `10` | yes | default for `--pool` |
| `PHONERUSH_TOMCAT_THREADS` | `200` | yes | default for `--tomcat-threads` |
| `PHONERUSH_TTL_SECONDS` | `120` | yes | default for `--ttl-seconds` |

Parsing rules (`lib.sh` `load_env_file`): only these five keys are honoured (`ENV_KEYS`); the file is read line by line and never
sourced, so it cannot execute code; comment and blank lines are skipped; one leading and one trailing double quote are stripped from the value; a value must contain
only letters, digits, `.`, `_`, `-` (anything else logs `ignoring .env value for KEY (empty or unsupported characters)`); an
already exported variable wins over the file; `PHONERUSH_DB_PASSWORD`, `PHONERUSH_DB_ADMIN_PASSWORD`, `PHONERUSH_ADMIN_TOKEN` and
`PHONERUSH_ADMISSION_CHECKOUT_MAX_WAIT_MS` written into `.env` are silently ignored.

Known limitation (item 19, OPEN): a value in `.env` applies to every scenario that does not pass the flag itself. Example: a
`PHONERUSH_POOL_SIZE=2` left in `.env` turns S02-01 into a pool-2 run. The `effective` lines show it; remedy: remove the line, or
`unset` / override with the flag.

---

## 8. Docker Compose and the database container

### 8.1 `compose.yaml`

| Setting | Value | Why | Consequence |
|---|---|---|---|
| project name | `phonerush-w02` (`name:`), and every script passes `-p phonerush-w02` | isolation from other projects | nothing outside this project is touched |
| service / container | `db` / `phonerush-w02-db` | fixed name for `docker exec` and the health query | a second copy cannot run |
| image | `postgres:16` (multi-architecture, check C-02) | PostgreSQL 16 | pin by digest on the Mac once verified |
| `restart` | `"no"` | the lab database does not come back after a reboot | start it with `db-up.sh` |
| `ports` | `127.0.0.1:20202:5432` | loopback only | not reachable from another machine |
| `POSTGRES_DB` / `POSTGRES_USER` | `phonerush` / `phonerush_admin` | created on first start | the application never uses the superuser |
| `POSTGRES_PASSWORD`, `PHONERUSH_DB_PASSWORD` | required (`:?`) | no literal default can exist | start requires `db-up.sh` |
| volume `phonerush-w02-pgdata` (explicit `name:`) | `/var/lib/postgresql/data` | data survives container removal | removed only by `reset.sh --yes` (`down -v`) |
| `db/Dockerfile` | `/docker-entrypoint-initdb.d/10-roles-and-schemas.sh` | packaged init script | runs only when the data directory is empty (item 32) |
| healthcheck | `pg_isready -h 127.0.0.1 -p 5432 -U phonerush_admin -d phonerush`; interval 3 s, timeout 3 s, retries 20, start period 5 s | TCP form so the check does not pass during initialisation | `db-up.sh` waits up to 90 s |
| `mem_limit` | `512m` | caps the container | with `shm_size` 128m; large sorts or many connections could hit it (ASSUMPTION: fine for the fixture) |
| `shm_size` | `128m` | shared memory | the Docker default of 64 MB is too small for some workloads |
| server options | `max_connections=100`, `shared_preload_libraries=pg_stat_statements`, `log_min_duration_statement=250`, `track_activity_query_size=2048` | headroom for pools and tests; statistics; slow-statement log; longer `pg_stat_activity.query` | see 8.2 |

### 8.2 PostgreSQL settings in effect

| Setting | Value | Source | Notes |
|---|---|---|---|
| `max_connections` | 100 | compose command | `superuser_reserved_connections` (default 3, UNVERIFIED) leaves about 97 for the application role |
| `log_min_duration_statement` | 250 ms | compose command | statements slower than that are logged with their text; with the extended protocol the bind values may appear in a DETAIL line; shopper ids are not secrets, and the passwords never appear in application statements |
| `default_transaction_isolation` | `read committed` (PostgreSQL default; UNVERIFIED for the image) | default | all correctness arguments depend on it (ADR-003) |
| `deadlock_timeout` | `1s` (default) | default | how long item 18 waits |
| `lock_timeout`, `statement_timeout`, `idle_in_transaction_session_timeout` | 0 (off) | default | the application sets statement timeouts per statement or per `/lab/slow` call; none at server level |
| `shared_preload_libraries` | `pg_stat_statements` | compose command | the extension is created by the init script in schema `public` |
| `track_activity_query_size` | 2048 | compose command | |
| `log_statement` | `none` (default) | default | the init script also sets it for its own session |

### 8.3 Roles, schemas and grants (`db/init/10-roles-and-schemas.sh`)

| Object | Created | Rights |
|---|---|---|
| role `phonerush_admin` | by the image (superuser) | used only by the image, the healthcheck and `pg_isready`; never by the application |
| role `phonerush_app` | `CREATE ROLE ... LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD` (from the container variable `PHONERUSH_DB_PASSWORD`) | owns the three schemas; `CONNECT` on the database; `pg_monitor` |
| schemas `phonerush`, `baseline`, `phonerush_test` | `AUTHORIZATION phonerush_app` | `phonerush` for the app, `baseline` for the flawed instance, `phonerush_test` for the test suite |
| extension `pg_stat_statements` | by the superuser, in the default schema (`public`; UNVERIFIED) | readable through `pg_monitor`; ad-hoc queries must write `public.pg_stat_statements` because `db.sh psql` sets `search_path` to the chosen schema only (O-40) |
| `REVOKE ALL ON DATABASE phonerush FROM PUBLIC` | yes | no other role can connect |

Trade-off recorded: `pg_monitor` lets the application role read other sessions' query text. Safest default kept; the alternative
(grant nothing and lose `db.sh activity` and `locks`) was rejected because the scenarios assert on `pg_stat_activity`.

---

## 9. Test configuration

| Item | Value | Where |
|---|---|---|
| database | `PHONERUSH_TEST_JDBC_URL`, default the Compose database, schema `phonerush_test` | `DbTestSupport`, `test.sh` (fixed value) |
| password | `PHONERUSH_DB_PASSWORD` from the environment only | `DbTestSupport`, `test.sh` |
| admin token in tests | `test-token-not-a-secret` (a fake constant; it protects nothing and is not a credential) | `AbstractPhoneRushTest` |
| shared context properties | worker off, lab off, `checkout.max-wait-ms` 5000, token above, `server.port` random | `@SpringBootTest(properties=...)` |
| own-context classes | `PoolExhaustionTest` (lab on, pool 2, minimum idle 2, connection timeout 300 ms, read lane 8), `ReadLaneSheddingTest` (read lane 1, queue 0, wait 500 ms), `DeadlineCancellationTest`, `LabEndpointsTest`, `AdminDisabledApiTest` (empty token) | each declares its own annotation and `@DirtiesContext(AFTER_CLASS)` |
| clock | `MutableClock` starting 2031-01-01T00:00:00Z | `TestClockConfig` (`@Primary`) |
| environment scrubbing | `test.sh` unsets every `PHONERUSH_*`, `SERVER_*`, `SPRING_*` variable, then sets only the two above | `test.sh` |
| pool footprint | one shared context (10 connections) plus at most one more (10 or fewer) | about 20 of the 100 server connections (ESTIMATE) |
| Maven | `mvn test` through `_mvn.sh` (wrapper if `./mvnw` exists); needs Java 21 and internet on the first run | `test.sh` |

Running `mvn test` directly (not through `test.sh`) uses whatever `PHONERUSH_*` variables your shell holds and needs the two
variables above set by hand; prefer `bash scripts/test.sh`.

---

## 10. The `.run/` directory

Created by the scripts under `week-02/.run/` (directory mode 700; every file mode 600 through `umask 077`; git-ignored). Everything in
it is sensitive or machine-specific. `bash scripts/reset.sh --yes` deletes it.

| Path | Created by | Content | Sensitive |
|---|---|---|---|
| `.run/db-admin-password` | `db-up.sh` (only when missing) | 32 characters, PostgreSQL superuser password | YES |
| `.run/db-app-password` | `db-up.sh` (only when missing) | 32 characters, application role password | YES |
| `.run/admin-token` | `start.sh` (new unless the other instance runs) | 48 hexadecimal characters | YES |
| `.run/phonerush.pid`, `.run/baseline.pid` | `start.sh` | pid of the JVM (or of the subshell that becomes it) | no |
| `.run/port`, `.run/baseline.port` | `start.sh` | the port | no |
| `.run/mode`, `.run/baseline.mode` | `start.sh` | the one-line settings summary of section 6 | no |
| `.run/logs/phonerush.log`, `.run/logs/baseline.log` | `start.sh` | JVM standard output and error, appended across runs | no secrets written by the application; contains shopper ids and request ids |
| `.run/results/<ID>-<yyyymmdd-HHMMSS>.txt` | `result_file` (scenarios `S02-01`..`S02-10`, `test`, `load-<name>`) | captured output | no (assertion output; the password and token are never printed) |
| `.run/results/s0202-conc-<i>.txt` | S02-02 | the six concurrent curl responses | no |
| `.run/results/jfr-pinned-<pid>.txt` | `jfr.sh pinned` (temporary, removed on exit) | `jfr print` text | may reveal class names |
| `.run/dumps/threads-<stamp>.txt` / `.json` | `thread-dump.sh` | thread names and stacks | internal |
| `.run/*.jfr` (for example `.run/s0209.jfr`) | `start.sh --jfr`, `jfr.sh` | JFR recordings | YES, may contain the environment (section 11) |
| `target/` (outside `.run/`) | Maven | jar and classes | no |

Delete individual files only for a reason: removing `.run/db-app-password` while the volume exists makes the next `db-up.sh`
generate a new password that the old volume rejects (the login check fails and says to use `reset.sh --yes`).

---

## 11. Secret handling

| Secret | Generated | Lives in | Passed to | Never on | Who can read it | Exposure channels |
|---|---|---|---|---|---|---|
| Application database password | `db-up.sh`, per run (until reset), 32 random characters | `.run/db-app-password` (600); the database (as a SCRAM verifier); the container environment; the JVM environment | compose through the environment; the JVM through `PHONERUSH_DB_PASSWORD`; `psql` through `PGPASSWORD` set inside the container | any command line, `application.properties`, logs, `.env` | the same OS user and root; anyone able to run `docker inspect phonerush-w02-db` (container environment) | `docker inspect`; `ps eww PID` of the JVM by the same user (macOS: verify on the Mac); heap dump; JFR environment event for recordings started with `jfr.sh start`; init-script statement text (statement logging disabled for that session, check C-03) |
| Superuser password | `db-up.sh`, per run | `.run/db-admin-password` (600); container environment | compose only (`POSTGRES_PASSWORD`); NOT passed to the JVM (`start.sh` unsets it) | everything above | same as above | `docker inspect` |
| Admin token | `start.sh`, per run | `.run/admin-token` (600); the JVM environment | curl through standard input (`curl -K -` with a `header = "X-Admin-Token: ..."` line); `LoadGenerator` through the variable named by `--token-env` | command lines, URLs, logs, responses (`AdminApiTest` checks no echo) | same OS user and root | `ps eww`; heap dump; JFR (disabled by `start.sh --jfr`, NOT by `jfr.sh start`) |
| Test token | constant `test-token-not-a-secret` | the test source | the test context | n/a | everyone | none (it is not a credential: it protects only a test context on a random loopback port) |
| Lab endpoints | none | none | none | | any process on the machine | `/lab/*` has no token (item 17); exists only with `--lab` |

Rules the code follows: no secret in any script, listing or document; `.run/` is mode 700; files mode 600; curl reads its header
from standard input so the token is not in `ps`; `psql` runs through `sh -c` inside the container so no password is in a host
argument list; the init script switches statement logging off before `CREATE ROLE ... PASSWORD`; the actuator exposes only health
and metrics; errors never echo credentials; `Cli` never echoes a rejected argument value.

What this does NOT protect (ASSUMPTION: acceptable for a single-user laboratory laptop; wrong for shared hosts or production): the
container environment is readable with `docker inspect`; the JVM environment is readable by the same user; heap dumps and JFR
recordings can contain both secrets; `pg_monitor` shows query text to the application role. Production would use a secret manager,
short-lived credentials, a separate migration role and a read-only role (see [12-SECURITY.md](12-SECURITY.md) and ADR-014).

Handling rules for the Mac: never paste `.run/` contents into a ticket or a chat; never commit `.run/`, `.env` with secrets,
`*.jfr` or `*.hprof`; delete `.run/` when finished; if a secret ever appears in a terminal log, rotate it with
`bash scripts/reset.sh --yes` (this deletes the database volume too).

---

## 12. Resource profiles and tuning consequences

### 12.1 The relationship every profile is built on

Little's Law: `L = lambda * W`. For the database pool, `L` = connections in use (at most N), `W` = how long a request holds a
connection, `lambda` = completions per second. So `lambda_max = N / W`: with a hold time of 200 ms (ASSUMPTION used by the
labs), a pool of 2 gives at most 10 transactions per second, 5 gives 25, 10 gives 50. Virtual threads change how many requests can
WAIT cheaply, not N or W, so they do not raise `lambda_max` (S02-05 asserts exactly this); a bigger Tomcat thread count or an
unbounded lane lets more requests queue for a connection, which raises latency and timeouts without raising throughput, and a
pool larger than the database can serve in parallel (CPU cores, row locks, I/O) makes each hold longer, so `W` grows and the gain
shrinks or reverses. Derivation and tables: [05-NOTES.md](05-NOTES.md) section 2 and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

### 12.2 Pool profiles (ESTIMATE, hold 200 ms from `/lab/hold?ms=200`)

| Profile | Command (week-02) | Ideal max per second `N / W` | Lanes (4 + 4 permits) | Intended use |
|---|---|---|---|---|
| pool 2 | `bash scripts/start.sh --lab --pool 2` | 10 | permits exceed the pool: threads wait for a connection (up to 1000 ms), then `db_busy` | S02-05, S02-08 saturation |
| pool 5 | `bash scripts/start.sh --lab --unbounded --pool 5` | 25 | unbounded | S02-06 |
| pool 10 (default) | `bash scripts/start.sh` | 50 | 4 + 4 permits keep 8 of 10 connections reachable; 2 spare for the worker and admin | normal runs |

Measured values: blank; fill in only after a real run on the Mac.

| Profile | Measured throughput (req/s) | Measured p95 (ms) | `db_busy` count | Date | Machine |
|---|---|---|---|---|---|
| pool 2 | | | | | |
| pool 5 | | | | | |
| pool 10 | | | | | |

Guidance: keep `checkout.max-concurrent + read.max-concurrent` at or below the pool size when `db_busy` must not occur; every
transaction that runs the sweep or an admin call needs a connection too (item 26). Pool sum across replicas must stay under the
database limit (`max_connections` 100 here; formula in [05-NOTES.md](05-NOTES.md) section 2.8).

### 12.3 Tomcat thread profiles

| Setting | Platform mode | Virtual mode (`--vthreads`) |
|---|---|---|
| request concurrency limit | `server.tomcat.threads.max` (200) | none (one virtual thread per request) |
| memory per waiting request | one platform thread stack (default about 1 MB reserved virtual memory, ESTIMATE) | a few KB of heap (ESTIMATE) |
| effect of a slow database | threads block; at 200 the accept queue (100) fills; then connection refused | virtual threads park; unbounded growth of waiting requests unless the lanes bound it |
| what still bounds throughput | the pool | the pool |
| lab knob | `--tomcat-threads N` | `--carriers N` (scheduler parallelism) makes `synchronized` pinning visible |

With `--tomcat-threads 4` and pool 10 the web tier, not the database, becomes the limit: ASSUMPTION worth demonstrating in a
mini-experiment, not a scenario.

### 12.4 Heap profiles

| Heap | When | Notes |
|---|---|---|
| `512m` (default) | all scenarios (ESTIMATE: the working set is small; no cache, no in-memory stock) | the load generator keeps up to 5,000,000 latency samples (about 40 MB as `long`, ESTIMATE) in its OWN JVM, not the application |
| `256m` | tight laptop | risk: GC pauses show in p99 (UNVERIFIED) |
| `1g` or `2g` | `--vthreads` with thousands of waiting requests, or heap dumps | larger dumps contain secrets (section 11) |

The database container is capped at 512 MB (`mem_limit`); Docker Desktop's own VM memory (macOS: Settings, Resources) must be at
least about 2 GB for the container plus the JVMs (ASSUMPTION, verify on the Mac).

### 12.5 Connection budget on this laptop

| Consumer | Connections (maximum) |
|---|---|
| normal instance | pool size (10 default) |
| baseline instance | pool size (10 default) |
| test suite | up to 20 (two contexts, ESTIMATE) |
| `db.sh` / `psql` sessions | 1 each, short |
| healthcheck | 1 for an instant |
| total | at most about 40 of `max_connections=100` (ESTIMATE); the margin is deliberate |

---

## 13. Ports and port conflicts

| Port | Purpose | Set by | Binding |
|---|---|---|---|
| 20201 | application | `server.port`, `--port`, `PHONERUSH_PORT` | `127.0.0.1` |
| 20202 | PostgreSQL | `compose.yaml` `127.0.0.1:20202:5432` (fixed; the scripts and the JDBC URLs hard-code it) | `127.0.0.1` |
| 20203 | flawed baseline instance | `start.sh --baseline` (default; `--port` can change it) | `127.0.0.1` |
| (random) | tests | `RANDOM_PORT` | `127.0.0.1` |
| 5432 inside the container | PostgreSQL | not published except through 20202 | container network |

Conflict handling that exists: `start.sh` dies with "port N on 127.0.0.1 is already in use by something else. Pick another with --port
N" and refuses `--port 20202`; `db-up.sh` dies when 20202 is held by something that is not the project's container; the JVM exits
if the bind fails after the check (a race). Finding the owner on the Mac (verify on the Mac; read-only):

```bash
# working directory: any
lsof -nP -iTCP:20201 -sTCP:LISTEN
lsof -nP -iTCP:20202 -sTCP:LISTEN
lsof -nP -iTCP:20203 -sTCP:LISTEN
```

If the owner is another PostgreSQL on 20202, stop that service (do not change this project's fixed port: the scripts, the tests and
the scenarios assume it). If the owner is a stale `phonerush.jar`, run `bash scripts/stop.sh` (it only signals a recorded
`phonerush.jar` process). A leftover `.run/port` from an earlier `--port N` is read by the other scripts; `stop.sh` clears it.

---

## 14. Which change needs which restart

| Change | Application restart | Database restart | Rebuild | Notes |
|---|---|---|---|---|
| any `application.properties` key | yes | no | yes (the file is inside the jar) | `start.sh` rebuilds when `src/main` is newer than the jar |
| any `start.sh` flag or environment variable | yes (`stop.sh`, then `start.sh`) | no | no | |
| `.env` | yes | no | no | read at each script start |
| `schema.sql` | yes | no | yes | idempotent; an existing table is not altered, so a changed column definition needs `reset.sh --yes` (ASSUMPTION: no migration tool) |
| `compose.yaml` server options | no | yes (`stop.sh --with-db`, then `db-up.sh`) | no | image and settings re-created by `up -d` when the definition changed (verify on the Mac) |
| `db/init/10-roles-and-schemas.sh` | no | the init script runs only on an EMPTY volume: `reset.sh --yes` | no | item 32 |
| database passwords | n/a | `reset.sh --yes` (new volume, new passwords) | no | |
| admin token | start the instance again (a new token is generated when no other instance runs) | no | no | the token file is rewritten, the old token stops working |
| JVM flags (heap, `--vthreads`, `--jfr`) | yes | no | no | |

---

## 15. Configuration mistakes and their symptoms

| Mistake | Symptom (PREDICTED) | Remedy |
|---|---|---|
| a leftover `PHONERUSH_POOL_SIZE` in `.env` or the shell | the `effective hikari pool size` line says `.env (...)` or `environment (...)`; a scenario behaves like a different pool | remove it or pass the flag |
| exported `PHONERUSH_LAB_ENABLED=true` | `/lab/*` exists and `unsafe`/`unbounded` are allowed although you did not pass `--lab` (O-36) | `unset` it; `test.sh` unsets it for tests |
| `--unbounded` or `--gap-ms` without `--lab` | `start.sh` dies: "lab-only" | add `--lab` |
| `phonerush.reservation.mode=unsafe` without lab mode | the application exits at start naming `phonerush.lab.enabled=true` | enable lab mode or return to `atomic` |
| empty or missing `PHONERUSH_DB_PASSWORD` | Hikari fails after about 10 s; the log shows an authentication failure (message text UNVERIFIED) | run through `start.sh`; check `.run/db-app-password` |
| `.run/` deleted by hand with the volume kept | `db-up.sh` login check fails (new passwords) | `bash scripts/reset.sh --yes` |
| admin token empty or missing | every `/admin/*` call answers 503 `admin_disabled` | start through `start.sh` |
| `connection-timeout` raised to 30000 | exhaustion shows as long hangs instead of fast 503 `db_busy` | keep 1000 for the labs |
| pool smaller than lane permits | `db_busy` before `admission_rejected` | align permits with the pool |
| `expiry.interval-ms` below 50 or `batch` below 1 | application refuses to start (message names the property) | use valid values |
| `ttl-seconds` very small with a slow client | confirm answers 409 `reservation_expired` | increase it |
| `server.address=0.0.0.0` | the unauthenticated lab and read endpoints are reachable from the network | revert (ADR-013) |
| exposing `env`, `heapdump` or `threaddump` in the actuator | secrets and memory readable over HTTP | keep `health,metrics` |
| CRLF line endings in `db/init/*.sh` or the scripts (Windows checkout) | the init script fails in the container; scripts fail with `bad interpreter` | `.gitattributes` forces LF; re-checkout |
| Java other than 21 on `PATH` | `require_java21` dies naming the found major version | select a Java 21 JDK (see [02-SETUP.md](02-SETUP.md)) |
