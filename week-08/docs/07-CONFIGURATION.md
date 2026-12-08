# 07 - Configuration (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. This document lists every property and environment variable that the two apps and the scripts read, as written in the files; no value was verified by running anything. Behaviour that depends on Spring Boot 4.0.0 / Spring 7 binding (relaxed names, conversion of values, placeholder resolution), on the PostgreSQL driver or on HikariCP is marked "verify on the Mac". The ONLY secret of this week is the generated database password: it lives in `.run/db-password` (mode 600) and travels as the environment variable `CL_DB_PASSWORD`; this document names the variable and never shows a value, a password-looking example or a connection string with a password.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) | [17 Verification](17-VERIFICATION.md) | [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md) | [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md) | [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md) | foundation: [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md)

## 1. Where a setting comes from (precedence)

Spring Boot reads settings from several sources; the first that defines a name wins. The relevant order for this project, highest first (verify on the Mac):

| Rank | Source | How the scripts use it |
|---|---|---|
| 1 | command-line arguments of `java -jar`, for example `--coinledger.lab.enabled=true` | `start.sh` passes EVERY setting it controls this way (`server.port`, `server.address`, `coinledger.lab.enabled`, and for the event-sourced app `coinledger.storage` plus the optional `coinledger.projection.mode` and `coinledger.snapshot.every`), so nothing else can override them |
| 2 | operating-system environment variables with the relaxed names (`COINLEDGER_LAB_ENABLED`, `SERVER_PORT`, ...) | `start.sh` starts the JVM with a cleaned environment (only `PATH`, `HOME`, `LANG`, `TMPDIR`; plus `CL_DB_PASSWORD` for the jdbc case), so no ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `COINLEDGER_*`, `CL_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` or `_JAVA_OPTIONS` variable reaches it |
| 3 | `application.properties` inside the jar (`apps/<dir>/src/main/resources/application.properties`) | the defaults of section 3 |
| 4 | defaults written in code (the accessors of `CoinLedgerProperties`: `projectionMode()` gives `auto`, `pollMs()` 100, `batch()` 100, `storageMode()` `memory`, `snapshotEvery()` 0 when a block is absent; `labEnabled()` false) | only reached when a property is absent, which the shipped `application.properties` prevents |

Consequences: (a) the properties files are the defaults, the scripts are the overrides; (b) if you run a jar yourself with `java -jar` the ambient environment is NOT cleaned: `SERVER_ADDRESS=0.0.0.0` in your shell would be seen and then refused by `StartupChecks` (the safety net does not depend on the script); (c) `server.port` is fixed by the files and by `start.sh` (there is no `--port`), the Spring tests use random ports; (d) the script `start.sh` can set only `coinledger.storage`, `coinledger.projection.mode`, `coinledger.snapshot.every` and `coinledger.lab.enabled`: `coinledger.projection.poll-ms`, `coinledger.projection.batch`, `coinledger.db.url` and `coinledger.db.user` can be changed only by running the jar by hand (unsupported by the scripts, section 5.3).

The tests are configured by annotation properties and constructor arguments (for example the lab flag in the Spring test classes), never by a file or the environment: `test.sh` removes `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `COINLEDGER_*` and `CL_*` (the database password included) from its own environment before Maven starts, and hands the password to the Maven process only with `--with-db`.

## 2. Ports and binding

| Port | App | Property | Value | Changeable? |
|---|---|---|---|---|
| 20801 | event-sourced | `server.port` | 20801 | not by script (no `--port`); `start.sh` also passes `--server.port=20801` |
| 20802 | CRUD baseline | `server.port` | 20802 | same, `--server.port=20802` |
| 20805 | PostgreSQL 16 container | `compose.yaml`: `127.0.0.1:20805:5432` | 20805 | not by script; the default `coinledger.db.url` and `lib.sh` (`DB_PORT`) assume it |
| (none) | both apps | `server.address` | `127.0.0.1` | NO: any other value, or a missing value, makes the app refuse to start (section 4) |

The ports follow `20000 + week * 100 + n` ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) port table). If you change a port by running a jar yourself (`java -jar ... --server.port=...`), the scripts, scenarios and the `Host` check of the lab guard assume the fixed ports; the guard compares the Host header with the port of the CONNECTION, so a changed port still works for `curl`, but `health.sh`, `reset.sh` and the scenarios will not find the app. This is unsupported. No management port and no Docker network port besides 20805 exists: actuator shares the main port.

## 3. The properties of each app

All settings below are read at startup and need a restart to change; there is no refresh endpoint and no dynamic reconfiguration. (The only runtime-changeable state of the lab, the projector's paused flag, is not a property: it is flipped by `POST /lab/projection/pause` and `/resume` and is lost with the process.)

### 3.1 Event-sourced app (`apps/eventsourced/src/main/resources/application.properties`)

| Property | Default | Allowed | Read by | Effect and validation | Restart |
|---|---|---|---|---|---|
| `server.address` | `127.0.0.1` | exactly `127.0.0.1` (exact string equality, no blank stripping) | Boot; `config.StartupChecks` | the listener binds loopback only; any other value or none: refused (`server.address must be 127.0.0.1: CoinLedger is a local lab`) | yes |
| `server.port` | `20801` | a free TCP port | Boot | HTTP port; fixed by `start.sh` | yes |
| `spring.main.banner-mode` | `off` | Boot values | Boot | no startup banner in `.run/eventsourced.log` | yes |
| `spring.mvc.problemdetails.enabled` | `false` | `true` or `false` | Boot | keeps Boot's problem-details format off so every error is the three-field contract body (`web.ApiExceptionHandler`) | yes |
| `spring.web.resources.add-mappings` | `false` | `true` or `false` | Boot | no static resource handler: an unknown path is a 404 `not_found` in the contract body | yes |
| `management.endpoints.web.exposure.include` | `health` | endpoint ids | Actuator | only `/actuator/health` is exposed | yes |
| `management.endpoint.health.show-details` | `never` | `never`, `when-authorized`, `always` | Actuator | health answers `{"status":"UP"}` without details; keep `never` | yes |
| `management.health.db.enabled` | `false` | `true` or `false` | Actuator | the database health indicator is OFF: health never depends on PostgreSQL, so a dead database does NOT turn `/actuator/health` DOWN (see [08 Runbook](08-RUNBOOK.md) section 2). In memory mode there is no DataSource anyway | yes |
| `coinledger.storage` | `memory` | exactly `memory` or `jdbc` | `StartupChecks`, `CoinLedgerProperties`, `@ConditionalOnProperty` on `config.JdbcWiring` (and the memory wiring), the lab `/lab/info` | `memory`: in-memory adapters, no DataSource, no password read; `jdbc`: PostgreSQL adapters (`JdbcEventStore`, `JdbcSnapshotStore`, `JdbcReadModelStore`, `JdbcCheckpointStore`), a Hikari pool, the schema script at startup; exactly one set of adapter beans exists in either mode. Anything else: refused | yes |
| `coinledger.projection.mode` | `auto` | exactly `auto` or `manual` | `StartupChecks`, `config.ProjectionWorkerLifecycle`, `/lab/info` and `/lab/projection/status` | `auto`: a daemon thread `coinledger-projection` runs one pass, then sleeps `poll-ms`, repeatedly (unless paused); `manual`: NO thread exists, only `POST /lab/projection/step` projects, and `pause`/`resume` only flip the reported flag. Anything else: refused | yes |
| `coinledger.projection.poll-ms` | `100` | a plain decimal integer 10..5000 | `StartupChecks`, `CoinLedgerProperties`, `ProjectionWorker` | the worker's sleep between passes; the read model lags the event store by up to this interval plus the processing time of a pass (PREDICTED direction: a larger value means a longer visible stale window, fewer polls of the store). Missing, non-numeric, signed or outside the range: refused | yes |
| `coinledger.projection.batch` | `100` | a plain decimal integer 1..1000 | `StartupChecks`, `CoinLedgerProperties`, `ProjectionWorker`, `ProjectionService` | events read per worker pass AND per read batch of a rebuild. A larger batch means fewer store round trips per catch-up and a longer hold of the projector lock per pass (PREDICTED direction, not measured). Refused outside the range | yes |
| `coinledger.snapshot.every` | `5` | a plain decimal integer 0..1000 | `StartupChecks`, `CoinLedgerProperties`, `SnapshotService` | a snapshot is saved after a command when `version % every == 0`; `0` turns automatic snapshots off (the lab `snapshot/take` still works); saving is best effort (a failure is swallowed and counted, never fails the command). Refused outside the range or non-numeric. Lowering it means more snapshot writes and shorter replays (PREDICTED direction; see [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md)) | yes |
| `coinledger.lab.enabled` | `false` | exactly `true` or `false` | `CoinLedgerProperties` (binder; read by `web.LabGuardFilter`), `@ConditionalOnProperty` on `web.LabController` | `true` exposes `/lab/**` behind the guard (Host, then the header on every POST); `false`: every method on `/lab/**` answers 404 `not_found` BEFORE the guard. Use only `true` or `false`: the controller is registered only for the text `true`, while the binder also accepts words such as `yes` (verify on the Mac), which makes every lab path answer 404 (17 section 8 item 26). `StartupChecks` does not read this flag | yes |
| `coinledger.db.url` | `jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger` | `jdbc:postgresql://127.0.0.1:<port>/<db>[?...]` or `jdbc:postgresql://localhost:<port>/<db>[?...]` | `StartupChecks` (only when storage is `jdbc`), `config.JdbcWiring` | where the pool connects; the parameter `currentSchema=coinledger` selects the schema that the init script created and that the application's tables live in. Ignored, and not even validated, in memory mode. Rules in section 4 | yes |
| `coinledger.db.user` | `coinledger_app` | a role name | `config.JdbcWiring` | the role the pool logs in as; the superuser `coinledger_admin` is for the image and init script only and must never be used here. Not validated by `StartupChecks` | yes |
| `coinledger.db.password` | `${CL_DB_PASSWORD:}` (empty) | non-blank in jdbc mode | `StartupChecks` (presence only), `config.JdbcWiring` (handed to the pool) | NEVER put a value in a file or on a command line: the property is a placeholder for the environment variable `CL_DB_PASSWORD`. Empty or blank in jdbc mode: refused with a message that names the VARIABLE. `CoinLedgerProperties.Db.toString()` prints `password=<hidden>`, so no log line can leak it | yes |

Fixed in code, NOT properties (so they appear in no table of settings you can change): the Hikari pool name `coinledger`, at most 10 connections (`MAX_POOL_SIZE`), connection timeout 3000 ms (`CONNECTION_TIMEOUT_MS`), the advisory-lock key 8008 of the jdbc append, the projector's checkpoint name `wallet-projection`, the worker's stop wait of 2000 ms (`ProjectionWorker.STOP_WAIT_MILLIS`), the command retry limit of 3 attempts in total (`WalletCommandHandler.MAX_ATTEMPTS`), the request body cap of 16 KiB (`ApiJson.MAX_BODY_BYTES`), the lab event listing cap of 1000 and the `step?max=` ceiling of 1000. Changing them is a code change.

### 3.2 CRUD baseline (`apps/crud/src/main/resources/application.properties`)

| Property | Default | Allowed | Read by | Effect and validation | Restart |
|---|---|---|---|---|---|
| `server.address` | `127.0.0.1` | exactly `127.0.0.1` | Boot; `crud.config.StartupChecks` | loopback only; other or missing: refused (`server.address must be 127.0.0.1: the CoinLedger baseline is a local lab`) | yes |
| `server.port` | `20802` | a free TCP port | Boot | HTTP port; fixed by `start.sh` | yes |
| `spring.main.banner-mode` | `off` | Boot values | Boot | no banner | yes |
| `spring.mvc.problemdetails.enabled` | `false` | `true` or `false` | Boot | every error is the contract body (`crud.web.ApiExceptionHandler`) | yes |
| `spring.web.resources.add-mappings` | `false` | `true` or `false` | Boot | no static resources | yes |
| `management.endpoints.web.exposure.include` | `health` | endpoint ids | Actuator | only health | yes |
| `management.endpoint.health.show-details` | `never` | `never`, `when-authorized`, `always` | Actuator | no details | yes |
| `coinledger.lab.enabled` | `false` | exactly `true` or `false` | `crud.config.CrudProperties` (binder), `crud.web.LabGuardFilter` | `true` lets `/lab/**` pass the guard to `crud.web.LabController` (`reset`, `info`, `edit-transaction`, `consistency`); `false`: every method on `/lab/**` answers 404 `not_found`. Any other `/lab/**` path answers 404 `not_found` also with the flag on | yes |

The CRUD baseline has NO `coinledger.storage`, `coinledger.projection.*`, `coinledger.snapshot.*` or `coinledger.db.*` properties: it is memory only and has no database driver, no pool and no secret. Passing `--coinledger.storage=jdbc` to its jar would be silently ignored by the application (an unknown property is not an error in Boot); the script `start.sh` refuses the option for `--app crud` before anything starts.

## 4. Startup refusals (secure defaults, fail fast, name the property)

A refusal is an `IllegalStateException` thrown while the Spring context is built; Spring Boot logs it and the JVM exits with a non-zero status, so `start.sh` sees the process die, prints the last 30 log lines and exits 1 (verify on the Mac that the message is visible in the log and not hidden behind a wrapper exception). The messages name the PROPERTY or the environment variable and never a value (a value could be a URL with user info or the password itself). The first violation throws; later rules are not evaluated.

### 4.1 The rules, in the order they are evaluated

| # | App | Rule | Message (verbatim) | Where | Plain test |
|---|---|---|---|---|---|
| 1 | event-sourced | `coinledger.storage` is null or not `memory` / `jdbc` | `coinledger.storage must be memory or jdbc` | `config.StartupChecks.check` | `StartupChecksPlainTest` (event-sourced) |
| 2 | event-sourced | `coinledger.projection.mode` is null or not `auto` / `manual` | `coinledger.projection.mode must be auto or manual` | `StartupChecks` | `StartupChecksPlainTest` |
| 3 | event-sourced | `coinledger.projection.poll-ms` missing, not `[0-9]{1,9}` (so no sign, no blank, no fraction) or outside 10..5000 | `coinledger.projection.poll-ms must be a number between 10 and 5000` | `StartupChecks` | `StartupChecksPlainTest` |
| 4 | event-sourced | `coinledger.projection.batch` missing, not `[0-9]{1,9}` or outside 1..1000 | `coinledger.projection.batch must be a number between 1 and 1000` | `StartupChecks` | `StartupChecksPlainTest` |
| 5 | event-sourced | `coinledger.snapshot.every` missing, not `[0-9]{1,9}` or outside 0..1000 | `coinledger.snapshot.every must be a number between 0 and 1000` | `StartupChecks` | `StartupChecksPlainTest` |
| 6 | event-sourced | `server.address` is not exactly `127.0.0.1` (a missing value would bind every interface and is refused too) | `server.address must be 127.0.0.1: CoinLedger is a local lab` | `StartupChecks` | `StartupChecksPlainTest` |
| 7 | event-sourced, storage `jdbc` only | `coinledger.db.password` is null or blank (that is: `CL_DB_PASSWORD` unset or empty) | `coinledger.storage=jdbc needs the database password in the environment variable CL_DB_PASSWORD` | `StartupChecks` | `StartupChecksPlainTest` |
| 8 | event-sourced, storage `jdbc` only | `coinledger.db.url` is not an acceptable loopback PostgreSQL URL (4.2) | `coinledger.db.url must be jdbc:postgresql://127.0.0.1:<port>/<database> or jdbc:postgresql://localhost:<port>/<database> (loopback only, no credentials in the URL)` | `StartupChecks.isLoopbackJdbcUrl` | `StartupChecksPlainTest` |
| 9 | CRUD baseline | `server.address` is not exactly `127.0.0.1` or missing | `server.address must be 127.0.0.1: the CoinLedger baseline is a local lab` | `crud.config.StartupChecks` (an `InitializingBean`) | `StartupChecksPlainTest` (CRUD, 2 tests) |

The event-sourced check is a `BeanFactoryPostProcessor` that also implements `EnvironmentAware`: it runs after the bean definitions are loaded and BEFORE the first singleton is created, and reads the `Environment` directly (the same property sources and relaxed names that the binder and `@ConditionalOnProperty` use). A plain bean would be created in registration order, after the adapters and services; with `coinledger.storage=bogus` neither adapter set exists, the wiring of the first service would fail with an anonymous "no qualifying bean" error and the refusal that names the property would never be reached. The CRUD baseline has no such ordering problem and uses an `InitializingBean`. All behaviour of Spring's bean lifecycle here is UNVERIFIED until run (C-17). The rules are a static method (`StartupChecks.check`, `isLoopbackJdbcUrl`) that needs no Spring and is covered by the plain tests with no context.

### 4.2 What counts as an acceptable JDBC URL (rule 8)

`isLoopbackJdbcUrl` accepts a URL only when ALL of these hold: it starts with `jdbc:postgresql:` (another database kind such as `jdbc:mysql:` is refused); the host is `127.0.0.1` or `localhost` (case-insensitive for the name) with an EXPLICIT port 1..65535; the path is a single simple database name matching `^/[A-Za-z0-9_.-]+$`; there is no user info (`name@host`); there is no fragment; the query has no parameter named `user` or `password` (case-insensitive). A comma-separated multi-host URL has no single host and is refused. The default URL passes (the query `currentSchema=coinledger` is not a credential). A host such as `203.0.113.9`, `db.example` or `[::1]` is refused: the only network the event-sourced app may talk to is this Mac.

### 4.3 What the rules deliberately do NOT do

They do not read the lab flag (a bad `coinledger.lab.enabled` value is a plain Boot binding error, and `yes` is the quiet failure of 17 section 8 item 26); they do not validate `coinledger.db.url`, `coinledger.db.user` or the password in memory mode (those settings are ignored there); they do not check `coinledger.db.user`; they do not check that the database is reachable or that the password is right (a dead or wrong database is a runtime failure of the pool: the connection timeout is 3000 ms and the Hikari pool is created at startup, so an unreachable database is expected to fail the START fast, verify on the Mac, C-03); they do not validate the quality of the password (the script `start.sh` demands 16..128 characters of letters, digits, dot, underscore, dash from the file). The script `start.sh` adds its own earlier refusals for bad option values (section 5.2), which are not the same thing as these.

### 4.4 Refusal drills (PREDICTED; S08-12 asserts them; none was run)

Each drill is a non-zero exit within seconds and the property name in the output, without the offending value. The script refusals run through `start.sh`; the application refusals need the jar started by hand because `start.sh` always passes a loopback address and valid values. Working directory `week-08`, the jar must be built; `--server.port=0` keeps the drill off the fixed ports; the ambient environment is the one of your shell (S08-12 scrubs it, you may do so too by opening a fresh shell).

| Drill | Command | PREDICTED output names |
|---|---|---|
| bogus storage through the script | `bash scripts/start.sh --app eventsourced --storage nosuch-storage --lab` | the script refuses first: `--storage must be memory or jdbc (got: nosuch-storage)` (exit 1, no JVM started) |
| bogus storage in the jar | `java -Xmx256m -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=0 --coinledger.storage=bogus-store` | `coinledger.storage` (and not `bogus-store`) |
| bogus projection mode | `... --coinledger.projection.mode=bogus-mode` | `coinledger.projection.mode` |
| snapshot interval not a number | `... --coinledger.snapshot.every=notanumber-snap` | `coinledger.snapshot.every` |
| poll interval out of range | `... --coinledger.projection.poll-ms=31415926` | `coinledger.projection.poll-ms` |
| batch not a number | `... --coinledger.projection.batch=notanumber-batch` | `coinledger.projection.batch` |
| bind to a non-loopback address | `... --server.address=203.0.113.9` | `server.address` |
| jdbc without a password (no `CL_DB_PASSWORD` in the environment) | `... --coinledger.storage=jdbc` | the variable `CL_DB_PASSWORD`; the default URL is not echoed |
| jdbc with a non-loopback URL (needs ANY non-empty throw-away `CL_DB_PASSWORD`, generated at run time, never your real one) | `... --coinledger.storage=jdbc --coinledger.db.url=jdbc:postgresql://203.0.113.9:5432/coinledger` | `coinledger.db.url`; `203.0.113.9` must not appear |
| jdbc with another database kind | `... --coinledger.storage=jdbc --coinledger.db.url=jdbc:mysql://127.0.0.1:3306/coinledger` | `coinledger.db.url` |
| jdbc with user info in the URL | `... --coinledger.storage=jdbc --coinledger.db.url=jdbc:postgresql://uinfo-marker@127.0.0.1:20805/coinledger` | `coinledger.db.url`; `uinfo-marker` must not appear |
| CRUD baseline non-loopback | `java -jar apps/crud/target/coinledger-crud.jar --server.port=0 --server.address=203.0.113.9` | `server.address` |

The `...` stands for `java -Xmx256m -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=0` (the second row spells it out). The last drill is not part of S08-12 (its ten JVM cases are all event-sourced); it follows from the CRUD rule 9 and is covered by the plain test. If a drill starts the app instead of refusing, STOP the process (`Ctrl-C`) and report it: a refusal rule is missing or runs too late.

## 5. `start.sh`: flags, validation and what reaches the JVM

### 5.1 Flags

`bash scripts/start.sh --app NAME [--storage memory|jdbc] [--projection auto|manual] [--snapshot-every N] [--lab] [--heap 256m]` (from `week-08`; the script finds the project root itself). Every option VALUE is validated BEFORE anything is built, stopped or started.

| Flag | Applies to | Allowed values | Becomes | Default when absent |
|---|---|---|---|---|
| `--app NAME` | both | `eventsourced` or `crud` (required) | selects the jar `apps/<name>/target/coinledger-<name>.jar` and the fixed port | none: `--app is required` |
| `--storage S` | event-sourced only (`memory` is accepted and ignored for `crud`; `jdbc` is refused for `crud`) | `memory`, `jdbc` | `--coinledger.storage=S` (the script ALWAYS passes it for the event-sourced app, `memory` when the flag is absent) | `memory` |
| `--projection M` | event-sourced only | `auto`, `manual` | `--coinledger.projection.mode=M` | not passed: the application default `auto` applies |
| `--snapshot-every N` | event-sourced only | an unsigned integer 0..1000 (at most 18 digits are parsed) | `--coinledger.snapshot.every=N` | not passed: the application default `5` applies |
| `--lab` | both | no value | `--coinledger.lab.enabled=true`; without the flag the script passes `--coinledger.lab.enabled=false` | lab off |
| `--heap SIZE` | both | `[0-9]{1,5}` followed by `m`, `M`, `g` or `G` | `-Xmx<SIZE>` | `CL_HEAP` from the environment or `.env`, else `256m` |
| `--port`, `--port=...` | none | refused: `--port is not offered: the ports are fixed (20801, 20802)` | | |
| `-h`, `--help` | | prints the header of the script | | |

The JVM command is `java -Xmx<heap> -jar apps/<name>/target/<jar> --server.port=<port> --server.address=127.0.0.1 --coinledger.lab.enabled=<true|false>` plus, for the event-sourced app, `--coinledger.storage=<memory|jdbc>` and the optional two flags above. No secret is an argument. The script prints the effective settings (never a secret) before it starts, for example `effective storage = memory`, `effective projection mode = application default`, `effective heap = 256m (source: script default)`, `ignored inherited variables: none`.

### 5.2 Refusals of `start.sh` (exit 1; each line is printed as `[coinledger] ERROR: <text>`; nothing is started)

| Cause | Text |
|---|---|
| no `--app` | `--app is required (one of: eventsourced crud)` (after the usage header) |
| unknown app | `unknown app 'X': --app must be one of: eventsourced crud` |
| option without a value, or whose value looks like another option | `--storage needs a value` (the option name in front) |
| unknown option | `unknown option: X` (after the usage header) |
| `--storage jdbc` for the CRUD app | `--storage jdbc is only valid for --app eventsourced (crud has no database)` |
| bad storage value | `--storage must be memory or jdbc (got: X)` |
| `--projection` for the CRUD app | `--projection is only valid for --app eventsourced (got --app crud)` |
| bad projection value | `--projection must be auto or manual (got: X)` |
| `--snapshot-every` for the CRUD app | `--snapshot-every is only valid for --app eventsourced (got --app crud)` |
| snapshot value not an integer | `--snapshot-every must be an unsigned integer 0..1000 (got: X)` |
| snapshot value above 1000 | `--snapshot-every must be at most 1000 (got: N)` |
| bad heap | `--heap must look like 256m or 2g` |
| jdbc without the password file | `storage jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh` |
| jdbc and a password file in an unexpected format | `.run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)` (the content is never printed) |
| jdbc and the database port closed | `storage jdbc needs the database on 127.0.0.1:20805, which does not answer: bash scripts/db-up.sh` |
| no Java 21 / no `curl` | `Java 21 is required but found major version N (...)` / `required command not found: curl` |
| a live pid file of this app | `app NAME is already running (pid N): stop it first with: bash scripts/stop.sh NAME` |
| the port is used by a process that is not ours | `ERROR: port 20801 is already in use by a process that is not ours (it has no live .run/eventsourced.pid). Stop that process or free the port:` followed by up to three `lsof` lines |
| not ready within 60 s, or the JVM exited | `app NAME did not become ready within 60 seconds (or exited); storage=S`, then the last 30 lines of `.run/NAME.log`; the script stops what it started and exits 1 |

Success prints `started app=<name> storage=<memory|jdbc> lab=<true|false> url=http://127.0.0.1:<port>` on standard output (progress lines go to standard error) and exits 0.

### 5.3 Environment hygiene, the password, and running a jar by hand

The JVM starts with a cleaned environment: inside a subshell, right before `exec nohup java`, every exported variable except `PATH`, `HOME`, `LANG` and `TMPDIR` is unset (the effect of `env -i`, without putting anything on a command line); in the jdbc case `CL_DB_PASSWORD` is then exported from `.run/db-password` inside that same subshell. Before that the script itself drops every ambient `CL_*` (except `CL_HEAP`, which it consumes), `COINLEDGER_*`, `SPRING_*`, `SERVER_*` and `MANAGEMENT_*` variable and `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS`, and prints their NAMES (never values) on the line `ignored inherited variables (names only, ...)`. A `CL_DB_PASSWORD` exported in your shell is therefore ignored; the file is the only source.

To change a setting the script does not expose (`poll-ms`, `batch`, `db.url`, `db.user`) you must start the jar yourself. That path is unsupported by the scripts and bypasses their hygiene, so do it in a fresh shell, keep every value non-secret on the command line, and for jdbc read the password from the file INSIDE a subshell so that it exists only in that process's environment (it is not part of any argument list); never type the value:

```bash
# working directory: week-08; UNSUPPORTED by the scripts; memory mode, no secret involved
java -Xmx256m -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=20801 --server.address=127.0.0.1 --coinledger.lab.enabled=true --coinledger.projection.poll-ms=500 --coinledger.projection.batch=10
```

```bash
# working directory: week-08; UNSUPPORTED by the scripts; jdbc mode, password only inside the subshell environment
( CL_DB_PASSWORD="$(cat .run/db-password)"; export CL_DB_PASSWORD; exec java -Xmx256m -jar apps/eventsourced/target/coinledger-eventsourced.jar --server.port=20801 --server.address=127.0.0.1 --coinledger.storage=jdbc --coinledger.lab.enabled=true )
```

A hand-started jar writes no pid file, so `stop.sh`, `health.sh` and the scenario helpers do not know it; stop it with `Ctrl-C`. Prefer the script for everything it can express.

## 6. The other scripts: options, validation and exit status

All scripts accept `-h` or `--help` (print the header) and take at most the arguments listed. They never read `JAVA_HOME`, never use `sudo`, never use `pkill` or `killall`, and never signal a process whose command line does not contain the expected jar name.

| Script | Arguments and options | Validation | Exit status |
|---|---|---|---|
| `build.sh` | `[eventsourced\|crud\|all]` (default `all`) | at most one argument; Java 21 on `PATH` (`require_java21`); `mvn` on `PATH` | 0 all built and each jar present; 1 otherwise |
| `stop.sh` | `[eventsourced\|crud\|all]` (default `all`) | at most one argument; an unknown name is `unknown app 'X' (expected one of: eventsourced crud all)` | 0 always (also for a stale or foreign pid file: the file is removed and nothing is signalled); 1 only for an unknown name |
| `health.sh` | `[eventsourced\|crud\|all]` (default `all`) | as above; needs `curl` | 0 every started app answers `{"status":"UP"}`; 1 a started app does not (`UNHEALTHY: N started app(s) ...`); 2 nothing selected is running (prints `not running (start one with: bash scripts/start.sh --app <name> --lab)` on standard error) |
| `reset.sh` | `[eventsourced\|crud\|all]` (default `all`) | as above; needs `curl`; an app that does not answer health is skipped | 0 at least one app was reset and none failed; 1 a reset answered something other than 200 (the app runs without `--lab`); 2 nothing was reset (the named app, or every app, is not running) |
| `test.sh` | `[eventsourced\|crud\|all]` `[--with-db]` `[--tests PATTERN]` `[--offline]` `[-- <maven arguments>]` | `PATTERN` only letters, digits and `. _ * # , ! \|`, at most 200 characters (becomes `-Dtest=PATTERN` and `-Dsurefire.failIfNoSpecifiedTests=false`); Maven arguments after `--` only `-Dname=value` (value limited to letters, digits and `. _ - * # , ! \|`), `-q`, `-B`, `-e`, `-o`; Java 21 and `mvn` on `PATH`; `--with-db` needs `.run/db-password` (format 16..128 characters of letters, digits, dot, underscore, dash) AND an answering port 20805, else exit 1 before Maven starts | 0 every Maven run succeeded and no test failed or errored; 1 a failure, a Maven failure or `--with-db` without the database; 2 a usage error (unknown argument, refused Maven argument, bad pattern) |
| `db-up.sh` | none | needs Docker and Compose v2 and `compose.yaml`; refuses when 20805 is held by something else | 0 database ready (healthy, role login proven, schema present); 1 any failure |
| `db-down.sh` | `[--volumes]` | one option at most; `--volumes` removes the volume `coinledger-w08-pgdata` (ALL data of the lab) | 0 done; 1 refused or failed |
| `run-scenario.sh` | `[list\|S08-NN\|all]` (default `list`) | the id must match `^S08-(0[1-9]\|1[0-2])$`; the script file must exist | single: the scenario's own 0, 1 or 2 (1 also for an invalid id); `all`: 0 only when no scenario failed; exit 2 of a scenario counts as FAIL; a SKIPPED scenario is listed as SKIPPED and does not fail `all` |

Details worth knowing:

- `test.sh` WITHOUT `--with-db` removes every ambient `CL_*` variable, so the database-gated tests (`*AdapterTest`, `*JdbcBehaviourTest`) see no password and are skipped. WITH it, only the Maven process of the event-sourced app gets `CL_DB_PASSWORD` (the CRUD app never does). The Spring tests start their own server on a random port; they do not touch 20801 or 20802 and a running app is not disturbed.
- `test.sh` prints, per app, `app=NAME tests_run=N failures=N errors=N skipped=N` and `app=NAME maven_exit_status=N`, then `total tests_run=N failures=N errors=N skipped=N`. Only surefire report files NEWER than a marker created before Maven starts are summed. Its Maven output is also saved in `.run/results/test-<app>-<timestamp>.txt` (no secret in it by construction: the password is never printed).
- `run-scenario.sh all` stops both apps before every scenario and after the last, never builds and never starts anything itself; a scenario that needs an app starts it through `start_app` (which always adds `--lab`) and stops it in its `EXIT` trap. The output of every run is kept in `.run/results/last-<id>.txt`.
- Scenario exit 2 means "precondition missing, nothing asserted" (a tool, a jar, the Java major version, or, for S08-10, the database); `require_app NAME` prints `precondition failed: app NAME is not running with the lab endpoints. Start it with: bash scripts/start.sh --app NAME --lab`; `require_db` prints `precondition failed: the database is not available (127.0.0.1:20805 closed or .run/db-password missing). Start it with: bash scripts/db-up.sh`.
- Helper variables of `lib.sh` that a scenario author may set for ONE call: `API_OMIT_LAB_HEADER=true` (the helper `api` then sends a lab POST without `X-CoinLedger-Lab`, to prove `lab_header_required`) and `API_HOST_OVERRIDE=<host:port>` (sent as the `Host` header, to prove `forbidden_host`). They are not settings of the apps.

## 7. Environment variables

| Variable | Read by | Meaning | Secret? |
|---|---|---|---|
| `CL_DB_PASSWORD` | the event-sourced JVM (through `coinledger.db.password=${CL_DB_PASSWORD:}`), the Maven process of `test.sh --with-db`, Compose (the init script and the login check of `db-up.sh`) | the password of the database role `coinledger_app`; set by the scripts from `.run/db-password` for the single command that needs it, never by you, never written anywhere | YES: generated per lab, mode 600 file, never printed, never in a document, a command line or a URL |
| `CL_DB_ADMIN_PASSWORD` | Compose only (`POSTGRES_PASSWORD` of the container superuser `coinledger_admin`) | set by the `dc` helper from `.run/db-admin-password` for the one `docker compose` command; no application ever uses it | YES: same rules |
| `CL_HEAP` | `start.sh` (through `lib.sh`; also from `.env`) | `-Xmx` of the application JVM, for example `256m` or `1g`; format `[0-9]{1,5}[mMgG]`; default `256m`; the flag `--heap` overrides it | no |
| `JAVA_HOME` | Maven only (never the scripts) | see [02 Setup](02-SETUP.md) section 3 | no |
| `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS` | the JVM (removed by `start.sh`) | ambient JVM options that would change behaviour; `start.sh` drops them and lists their names | no (could contain anything: check your shell) |
| `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `COINLEDGER_*` | Spring (removed by `start.sh` and `test.sh`) | ambient overrides of properties | no |
| `TMPDIR`, `PATH`, `HOME`, `LANG` | the JVM, the scripts | the only variables a started JVM inherits | no |
| `API_OMIT_LAB_HEADER`, `API_HOST_OVERRIDE` | `lib.sh` helper `api` (scenarios) | section 6 | no |

Only the two `CL_DB_*PASSWORD` variables are secrets. There is no token, API key or certificate in this week.

## 8. Restart matrix and tuning notes

Every setting needs a restart. What a restart does to the state depends on the storage mode:

| Change | Needs | State after the restart |
|---|---|---|
| any property | restart of that app (`bash scripts/stop.sh NAME`, then `start.sh`) | memory mode: everything is gone (events, read model, snapshots, checkpoint, held events, counters, the paused flag); jdbc mode: events, snapshots, read model and checkpoint are kept in PostgreSQL, the in-memory counters (`applied`, `duplicatesIgnored`, `outOfOrderHeld`, `rebuilds`) and the held events restart at 0 (17 section 8 item 12), and `lab` / `projection` options come from the new start |
| `coinledger.storage` | restart | the two modes use different stores: events written in memory are NOT in PostgreSQL and the other way round; switching is not a migration |
| `coinledger.lab.enabled` | restart | the lab state (paused flag) is lost; in jdbc mode the data stays |
| `coinledger.snapshot.every` | restart | existing snapshots stay and are used (a snapshot is valid while its version is not above the head); new ones are written at the new interval |
| `coinledger.projection.mode` | restart | a switch to `manual` leaves the read model where the checkpoint is; `step` moves it; a switch back to `auto` resumes from the persisted (jdbc) or reset (memory) checkpoint |

Tuning notes (PREDICTED directions with the reasoning; no measurement exists and none is claimed; they would be wrong if the blank table in [11 Performance](11-PERFORMANCE.md) shows no effect within its run-to-run noise):

| Setting | Direction | Reasoning | Would be wrong when |
|---|---|---|---|
| `poll-ms` down (for example 10) | shorter stale window after a write, more polls of the event store (in jdbc mode, one query per poll even when nothing changed) | the worker sleeps `poll-ms` between passes | the pass itself is slower than the interval, then the interval is not the limit |
| `poll-ms` up (for example 1000) | longer visible `stale: true` window, fewer idle queries | same reasoning | the lab flag `step` is used to project, then the interval is irrelevant |
| `batch` up | fewer round trips when catching up or rebuilding, longer hold of the projector lock per pass (a command is not blocked by the lock, but a `/lab/projection/*` call and a reset wait for it) | one pass reads `batch` events under the lock | the store is in memory, where a read costs almost nothing |
| `snapshot.every` down | shorter replay on a command (snapshot plus tail), more snapshot writes | the tail after the last snapshot is at most `every - 1` events | streams are shorter than the interval, then no snapshot is ever used |
| `snapshot.every` 0 | every command replays the whole stream: cost grows with the stream length | no snapshot to start from | streams stay tiny (the fixture is 2 to 12 events) |

## 9. Secrets checklist (what must stay true)

1. No file in the repository contains a password, a password-looking default or a URL with credentials: `application.properties` uses `${CL_DB_PASSWORD:}`, `compose.yaml` uses the required form `${CL_DB_PASSWORD:?...}` and `${CL_DB_ADMIN_PASSWORD:?...}`, `env.example` has only `CL_HEAP`.
2. The passwords are generated by `db-up.sh` into `.run/` (folder 700, files 600) and are never printed. `.run/` is git-ignored.
3. A password reaches a process only through its environment, never an argument, a URL or a log: the JVM (`start.sh`), Maven (`test.sh --with-db`), Compose (`dc`). `CoinLedgerProperties.Db.toString()` hides it; `StartupChecks` never echoes a value.
4. Residual risk, accepted for a local lab and wrong for production (17 section 8 item 17): `docker inspect coinledger-w08-db` and `ps eww` for your own user show the environment; treat `.run/` as sensitive.
5. If a password ever leaks (a pasted log, a screenshot), the remedy is `bash scripts/db-down.sh --volumes`, `rm -f .run/db-password .run/db-admin-password`, `bash scripts/db-up.sh`; the data is throw-away by design.

## 10. What this document did not do

It did not run any script, start any JVM, read any property through Spring, pull any image or connect to any database. Every "Allowed" and "Effect" cell is read from the source of `StartupChecks`, `CoinLedgerProperties`, `JdbcWiring`, `ProjectionWorkerLifecycle`, the two `application.properties` files, `compose.yaml` and the scripts as they are in the repository; where a cell depends on Boot 4 behaviour it says so. Two small differences between the generation brief and the files were found while writing it and are reported: the brief says `start.sh` passes only the options that were given, while the script always passes `--coinledger.storage` for the event-sourced app; and the brief lists `management.endpoint.health.show-details` but not `management.health.db.enabled=false`, which the file sets.
