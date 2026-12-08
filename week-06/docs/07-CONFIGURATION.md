# 07 - Configuration (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Every default below was read from the four `variants/<name>/src/main/resources/application.properties`, the four `PocketBankProperties` and `StartupChecks` classes, the wiring classes, the four `pom.xml`, `env.example`, `compose.yaml`, `db/init/10-roles-and-schemas.sh` and the scripts in `scripts/`.
Nothing was started, so every "effective value" line, every predicted output and every size is PREDICTED, ILLUSTRATIVE or an ASSUMPTION; the profile tables of section 17 are BLANK until measured. Anything that depends on macOS, Docker, PostgreSQL, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).

Related: the code that reads each key is in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the procedures in [08-RUNBOOK.md](08-RUNBOOK.md), the setup steps in [02-SETUP.md](02-SETUP.md), the security reasoning in
[12-SECURITY.md](12-SECURITY.md) and [ADR-014](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md), the capacity reasoning in [11-PERFORMANCE.md](11-PERFORMANCE.md) and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), the scenarios that change a key in
[09-SCENARIOS.md](09-SCENARIOS.md). Foundation background: [LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N".

Contents: 1 Layers and precedence, 2 application.properties key by key, 3 The typed view PocketBankProperties, 4 Persistence modes, 5 Lab mode, 6 Startup refusals (StartupChecks and the scripts), 7 Environment variables and secret handling (PB_DB_PASSWORD),
8 start.sh flags and the Spring arguments they pass, 9 The other scripts, 10 Maven and the poms, 11 Ports, 12 compose.yaml, 13 The init script, 14 Fixed values that are NOT keys, 15 Effective values and log lines, 16 The .env file and the .run folder, 17 Restart matrix, profiles and BLANK measurement tables, 18 Mistakes table, 19 Verify on the Mac.

All commands run from `week-06` (the project root) unless stated otherwise. The parent folder name contains a space: quote paths in your own shell.

---

## 1. Layers and precedence

PocketBank is FOUR Spring Boot processes (ports 20601..20604) and one PostgreSQL 16 container (20605), no TLS, no gRPC, no second tier. Configuration reaches a JVM through these layers. Higher rows win.

| Rank | Layer | Who writes it | Notes |
|---|---|---|---|
| 1 | Command-line arguments of the JVM (`--key=value`) | `scripts/start.sh` (section 8.2) | non-secret settings only: `server.port`, `server.address`, `pocketbank.persistence`, `pocketbank.lab.enabled` |
| 2 | Operating-system environment of the JVM | `scripts/start.sh` (a subshell that unsets everything except `PATH HOME LANG TMPDIR`, exports `PB_DB_PASSWORD` for a jdbc start only, then `exec java`) | the one secret; relaxed binding of `SPRING_*` or `POCKETBANK_*` variables would also work for a hand-started JVM, but `start.sh` removes them (section 7) |
| 3 | `application.properties` inside each jar | the repository | the defaults; a change needs a rebuild (section 17) |
| 4 | Script defaults | `start.sh` (`HEAP=256m`), `env.example`, `.env` | decide only what the scripts pass |

Spring Boot's own order (command line, then OS environment, then the packaged `application.properties`) is what ranks 1 to 3 rely on: verify on the Mac (checks C-01, C-04). The tests rely on the same order from the other side: the `@SpringBootTest(properties = {...})` of every `VariantContractTest` sets `pocketbank.persistence` and `pocketbank.lab.enabled` for its context
(test properties rank above the packaged file).

What `start.sh` does to the ambient environment, in this order:

1. It reads the one tunable `PB_HEAP` (from the exported environment, else from `.env`, section 16) BEFORE the scrub.
2. For a jdbc start it reads the password from `.run/db-password` into a script variable (checking the format `^[A-Za-z0-9._-]{16,128}$`), BEFORE the scrub, so an ambient `PB_DB_PASSWORD` in your shell is never used.
3. It UNSETS every exported variable of THIS script whose name starts with `PB_` (except `PB_HEAP`), `SPRING_`, `SERVER_`, `MANAGEMENT_` or `POCKETBANK_`, plus `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS`, and remembers only the NAMES for the "ignored inherited variables" log line.
4. It calls `export -n` on the script's own variable names (`DB_PW JAR_FILE JVM_OPTS APP_ARGS PROJECT_DIR VLOG PERSISTENCE`) so that an ambient variable that happens to have one of these names cannot be unset inside the subshell and then kill it under `set -u`.
5. Inside the subshell that starts the JVM, `_scrub_environment` unsets EVERY other exported variable except `PATH`, `HOME`, `LANG` and `TMPDIR` (the effect of `env -i`, without putting a secret on a command line). So the JVM never inherits `JAVA_HOME`, a proxy variable, an ambient `SPRING_*` or `POCKETBANK_*`; `java` is found through `PATH`.
6. Only then, for a jdbc start, it exports `PB_DB_PASSWORD` and runs `exec nohup java -Xmx<heap> -jar variants/<name>/target/pocketbank-<name>.jar <four --arguments>`.
7. `test.sh` does a smaller scrub (`SPRING_`, `SERVER_`, `MANAGEMENT_`, `POCKETBANK_`) and ALWAYS removes `PB_DB_PASSWORD` and `PB_DB_ADMIN_PASSWORD` before Maven; with `--with-db` it then sets `PB_DB_PASSWORD` from `.run/db-password`. It does NOT scrub `JAVA_TOOL_OPTIONS` (Maven and corporate proxies may need it).

Consequence: a variable you export yourself (for example `SERVER_PORT=9999` or `POCKETBANK_PERSISTENCE=jdbc`) is IGNORED by `start.sh`. Use the flags. A hand-started `java -jar` is not scrubbed: run
`env | grep -E '^(POCKETBANK_|SERVER_|SPRING_|MANAGEMENT_)'` first (it should print nothing), and give the password yourself in the same shell for that JVM only (section 7.3).

---

## 2. application.properties key by key

Each variant has its own file with the same set of keys (layered 13 keys in 35 lines, clean 13 in 29, hexagonal 14 in 32, onion 13 in 29). The files contain no secret: the database password is a `${PB_DB_PASSWORD:}` placeholder that reads the environment and defaults to empty. Differences between the four files are named in the tables.

### 2.1 HTTP server and web layer

| Key | Default (all four unless stated) | Meaning and reason | Covered by |
|---|---|---|---|
| `server.address` | `127.0.0.1` | bind to loopback: nothing outside this machine can connect. Changing it exposes unauthenticated money movement and the lab endpoints (known defect 5); `StartupChecks` refuse every non-loopback value (127.x.x.x, `localhost`, `::1`, `[::1]`, `0:0:0:0:0:0:0:1`) and a missing value | the `StartupChecks*` tests (a non-loopback address case); S06-11 (listener address) |
| `server.port` | layered `20601`, clean `20602`, hexagonal `20603`, onion `20604` | the one port of each application (rule `20000 + week*100 + n`). There is NO `--port` flag in `start.sh` (it refuses it). The Spring tests use `RANDOM_PORT` | `scripts/lib.sh` `port_of` |
| `spring.main.banner-mode` | `off` | no start-up banner in `.run/<variant>.log` | none |
| `spring.mvc.problemdetails.enabled` | `false` | Boot's RFC 9457 problem details stay off: every error uses the contract body `{"status","error","message"}`. Boot 4 key name and effect UNVERIFIED (C-01) | `ContractSuite#everyErrorBodyHasExactlyStatusErrorMessageInOrder` |
| `spring.web.resources.add-mappings` | `false` | no static resource handler: an unknown path is a 404 `not_found` in the contract body (layered adds the comment "an unmapped path reaches ApiExceptionHandler: Spring 7 always raises NoHandlerFoundException", UNVERIFIED, C-01) | `ContractSuite#unknownPathAnswers404NotFound` |

Not set (Boot, Tomcat and Jackson defaults apply): Tomcat thread and connection limits (`server.tomcat.threads.max` is the Boot default, 200), request size limits (`server.max-http-request-header-size`, Tomcat's default POST size), keep-alive, HTTP/2 (off), `spring.threads.virtual.enabled` (off: platform threads), `spring.jackson.*` (each variant builds its own strict mapper, section 14).
No body size limit is configured by the project in this week (the payloads are tiny); container-level rejections (an invalid request line, bad percent-encoding) use Boot's error body, not the contract body, and hexagonal maps other framework 4xx statuses differently from the other three (known defect 20).

### 2.2 Actuator

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `management.endpoints.web.exposure.include` | `health` | only `/actuator/health` is exposed; `/actuator/info`, `/actuator/env`, `/actuator/beans` and the others do not exist | `ContractSuite#healthAnswersUp`, S06-11 (health with lab off) |
| `management.endpoint.health.show-details` | `never` | `{"status":"UP"}` only: no component names, no database details | same |
| `management.health.db.enabled` | `false` | the health endpoint must not depend on the database: a variant started on `memory`, or with the database down, still answers UP (the layered variant cannot start without the database in any case) | `scripts/health.sh`, `start.sh` readiness |

### 2.3 PocketBank keys (prefix `pocketbank`)

| Key | Default | Allowed values | Meaning | Covered by |
|---|---|---|---|---|
| `pocketbank.persistence` | layered `jdbc`; clean, hexagonal, onion `memory` | `jdbc`, `memory`; layered accepts only `jdbc` | which adapter set is wired: PostgreSQL through `JdbcClient`, or in-process maps with snapshot rollback (section 4). Any other value is refused at startup | `StartupChecksPlainTest` (layered, clean, hexagonal), `StartupChecksTest` (onion); S06-06, S06-11 |
| `pocketbank.lab.enabled` | `false` | `true`, `false` | `true` registers the lab controller (`/lab/reset`, `/lab/failure`, `/lab/info`); `false` (or missing) makes every method on `/lab/**` answer 404 `not_found` (section 5) | the lab tests of `ContractSuite`; S06-11 |

### 2.4 Datasource (used only when the persistence is `jdbc`; layered always)

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `spring.datasource.url` | `${pocketbank.db.url:jdbc:postgresql://127.0.0.1:20605/pocketbank?currentSchema=pb_<variant>}` with `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion` | the placeholder `pocketbank.db.url` is an optional override (a hand-started JVM can pass `--pocketbank.db.url=...`; it is NOT bound by `PocketBankProperties` and `start.sh` never passes it). The URL carries NO credentials: never add `user=`/`password=` parameters (a secret in a URL ends up in logs and stack traces). `currentSchema` selects the variant's schema; tables are created there by the variant's own initializer | the `JdbcAdapterTest` classes use the same URL as a constant (database) |
| `spring.datasource.username` | `${pocketbank.db.user:pocketbank_app}` | the unprivileged application role created by `db/init/10-roles-and-schemas.sh` (not a superuser, owns the four schemas). No application ever uses `pocketbank_admin` | check C-10 |
| `spring.datasource.password` | `${PB_DB_PASSWORD:}` | read ONLY from the environment variable `PB_DB_PASSWORD`; empty by default. `StartupChecks` refuse a blank value for `jdbc` (layered: always) | the `StartupChecks*` tests (the messages name `PB_DB_PASSWORD`, never a value) |

Boot creates the Hikari pool from these keys but connects lazily, so a `memory` start never opens a connection even though the URL is set. The pool is NOT tuned: `spring.datasource.hikari.*` is not set, so the Boot default size applies (10 connections in Spring Boot's Hikari defaults: UNVERIFIED for Boot 4; verify on the Mac). S06-07 sends 20 parallel transfers; with a pool smaller than the burst some requests wait for a connection (an ASSUMPTION, not measured; any timing is BLANK).

### 2.5 Hexagonal only

| Key | Default | Meaning and reason | Covered by |
|---|---|---|---|
| `spring.sql.init.mode` | `never` | Boot's own SQL initialisation stays off; the variant's `SchemaInitializer` applies `db/schema.sql` (the other three variants have no such key because they never put a `schema.sql` on the path Boot scans: the file lives under `db/`, and Boot only runs `schema.sql` at the classpath root) | `SchemaStatementsPlainTest` (hexagonal) |

The four `schema.sql` files differ only in column alignment and comments (the statements are the same set, checked while writing this document by reading them; the exact formatting differs). The Compare tool and the contract suite never read them.

## 3. The typed view PocketBankProperties

`@ConfigurationProperties("pocketbank")` record `PocketBankProperties(String persistence, Lab lab)` with the nested record `Lab(boolean enabled)`, registered by `@ConfigurationPropertiesScan` on `PocketBankApplication`. It lives in the OUTER ring of every variant (layered `config`, clean `framework.config`, hexagonal `bootstrap`, onion `infrastructure.config`), so no inner ring ever sees a property.

| Variant | Class | Defaults when the property is absent | Helper |
|---|---|---|---|
| layered | `config/PocketBankProperties.java` | compact constructor: `persistence` becomes `jdbc`, `lab` becomes `Lab(false)` | none |
| clean | `framework/config/PocketBankProperties.java` | none in the record (the defaults live in `application.properties`); `lab` may be null | `labEnabled()` is false when the `lab` block is absent |
| hexagonal | `bootstrap/PocketBankProperties.java` | compact constructor: a null or blank `persistence` becomes `memory`, `lab` becomes `Lab(false)` | none |
| onion | `infrastructure/config/PocketBankProperties.java` | none in the record; `lab` may be null | `labEnabled()` is false when the `lab` block is absent |

The properties `pocketbank.db.url` and `pocketbank.db.user` are placeholders for the datasource keys only; nothing binds them. Cross-field rules are NOT in the record: they live in `StartupChecks` (section 6), which reads the raw properties through the `Environment` (so `${PB_DB_PASSWORD:}` is already expanded) and runs once, as a bean named `startupChecks`.

## 4. Persistence modes

| Variant | `memory` | `jdbc` | Selected by | What the inner rings see |
|---|---|---|---|---|
| layered | NOT supported (refused by `start.sh` and by `StartupChecks`) | PostgreSQL schema `pb_layered`; concrete repository classes over `JdbcClient`; declarative `@Transactional` | `SchemaInitializer` is `@ConditionalOnProperty(pocketbank.persistence=jdbc, matchIfMissing=true)` | the service uses the concrete repositories and `@Transactional`: there is no seam, which is the finding ([ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-007](adr/ADR-007-transaction-placement-per-variant.md)) |
| clean | `adapter.persistence.memory` gateways, `MemoryTransactionBoundary` | `adapter.persistence.jdbc` gateways over `JdbcClient`, `SchemaInitializer`, `SpringTransactionBoundary` | `@ConditionalOnProperty` in `framework/config/WiringConfig.java` (memory `matchIfMissing = true`) | the use-case ring sees only the gateway interfaces and `TransactionBoundary` |
| hexagonal | `adapter.out.persistence.memory` adapters, `MemoryTransactionExecutor` | `adapter.out.persistence.jdbc` adapters, `SchemaInitializer`, `SpringTransactionExecutor` | two nested configuration classes in `bootstrap/PersistenceConfig.java`: the JDBC one for `jdbc`, the memory one for every other value (so an unknown value still reaches `StartupChecks`) | the application core sees only the output ports; the decorator wraps the input port |
| onion | `infrastructure.persistence.memory` repositories, `MemoryUnitOfWork` | `infrastructure.persistence.jdbc` repositories, `SchemaInitializer`, `SpringUnitOfWork` (a `DataSourceTransactionManager`) | `@ConditionalOnProperty` on each adapter class and on `AppConfig.JdbcTransactionConfig` | the domain ring owns the repository interfaces and `UnitOfWork` |

`memory` semantics (clean, hexagonal, onion; each writes its own, brief section 4.5): maps of accounts, transfers (by id and by idempotency key), ledger lists and the sequence; ONE global `ReentrantLock`; a unit of work takes the lock, snapshots all state (deep copy), runs the work and on ANY exception restores the snapshot and rethrows; nested units of work are not supported;
the fixture is built at startup and by `/lab/reset`; the data is volatile (a restart forgets everything) and single-process (known defect 2); the copy makes each transfer O(state) under the lock: fine for a lab, wrong for load.
`jdbc` semantics: tables `accounts`, `transfers`, `ledger_entries` and the sequence `transfer_seq` are created idempotently in the schema chosen by `currentSchema` at EVERY start by the variant's own initializer, which also inserts `ACC-A` and `ACC-B` only when missing, so a restart keeps the data; rows are locked in ascending id order with `SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE`; the isolation level is PostgreSQL's default READ COMMITTED (known defect 10);
a PostgreSQL sequence is not transactional, so a rolled-back transfer can leave a gap in the ids while `memory` restores its counter (known defect 18); `POST /lab/reset` deletes rows of that variant's schema only and restarts the sequence.

Changing the mode needs a restart of that variant (section 17): `bash scripts/start.sh --variant clean --persistence jdbc --lab`. The memory and the jdbc state of a variant are independent: starting on `memory` after a `jdbc` run does not touch PostgreSQL, and the PostgreSQL data waits unchanged for the next jdbc start.

---

## 5. Lab mode

`pocketbank.lab.enabled=true` is the only switch. It exists so that failure injection and the reset can be used from scripts and from the shared contract suite, while an ordinary start exposes nothing of it.

| Aspect | Lab off (default, `start.sh` without `--lab`) | Lab on (`start.sh --lab`) |
|---|---|---|
| `POST /lab/reset` | 404 `not_found` in the contract body (any method on any `/lab/**` path) | 200 `{"status":"reset","accounts":2}`: ACC-A and ACC-B back to 100000, transfers, ledger and idempotency keys deleted, transfer sequence restarts at 1, failure point set to `NONE` |
| `POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT` | 404 `not_found` | 200 `{"failureAt":"..."}`; any other value (also a missing or lower-case value) is 400 `invalid_request` and the armed point stays unchanged |
| `GET /lab/info` | 404 `not_found` | 200 `{"variant","persistence","transactionPlacement","failureAt","labEnabled":true}` |
| What exists in the context | the lab controller bean is NOT registered; the variant answers the 404 through a disabled-lab handler (layered, hexagonal and onion have a `LabDisabledController`; the clean variant has none and reaches the same answer through its unmapped-path handling: a doubt, see section 19) | the lab controller and the `LabFaultPoint` that it arms |
| Failure point | always `NONE` (nothing can arm it) | stays armed until changed: while armed, EVERY transfer that passes validation fails at that point with 500 `transfer_failed` and nothing is persisted; replays and validation errors are answered before the point is reached |

Rules that follow from the code:

- The lab flag is read at startup only. There is no runtime toggle: changing it is a restart (section 17).
- The lab endpoints have no token. The only protections are the loopback bind (`server.address`, refused when not loopback) and the flag (known defect 5). Never start a lab-mode variant on a shared machine you do not control; on a shared host any local user can reach 127.0.0.1.
- The failure point is process state, not stored data: a `reset` disarms it, and a restart forgets it (a lab-mode start always begins at `NONE`).
- `/lab/info` is the ground truth for what a running JVM was started with: `persistence` echoes `pocketbank.persistence`, `labEnabled` echoes `pocketbank.lab.enabled`, `variant` is a constant of the class. `scripts/health.sh` prints the values it recorded at start in `.run/<variant>.persistence` and `.run/<variant>.lab`: a hand-started JVM has no such files and shows `none`.
- The exact `transactionPlacement` texts (identical in the code and in the contract suite) are: layered `declarative @Transactional on the service layer`; clean `use case calls the TransactionBoundary port (owned by the use-case ring)`; hexagonal `decorator on the input port, applied in the composition root`; onion `application service uses the UnitOfWork interface owned by the domain ring`. They are constants, not configuration: nothing can change them (section 14).

---

## 6. Startup refusals (StartupChecks and the scripts)

Two layers refuse a bad configuration: the scripts (before any JVM exists) and `StartupChecks` inside the JVM (so that a hand-started `java -jar` is protected too). `StartupChecks` is a bean named `startupChecks` implementing `InitializingBean`; the consuming beans (the interactors, repositories, the datasource-dependent initializers) are `@DependsOn("startupChecks")`, so a bad value is reported with a clear message instead of a lower-level wiring error. Every message names the PROPERTY or the environment variable and never prints a value. The static `check` methods need no Spring and are unit-tested with plain JUnit (layered, clean, hexagonal: `StartupChecksPlainTest`; onion: `StartupChecksTest`).
Whether the failure surfaces as the clear message at the top of the log or buried inside Spring's `UnsatisfiedDependencyException` chain depends on Boot 4 bean-creation ordering: verify on the Mac (C-04, C-16).

Order of the rules (the first violation throws `IllegalStateException`, the application context fails and the JVM exits non-zero):

| # | Rule | Message (exact text from the code) | Variants |
|---|---|---|---|
| 1 | `pocketbank.persistence` is one of `memory`, `jdbc` | clean: `pocketbank.persistence must be memory or jdbc`; hexagonal and onion: `pocketbank.persistence must be jdbc or memory`; layered (two rules, a missing or blank value, then an unknown value): `pocketbank.persistence must be set; the layered variant supports only the value jdbc` and `pocketbank.persistence has an unknown value; the known values are jdbc and memory, and the layered variant supports only jdbc` | all four |
| 2 | layered refuses `memory` | `the layered variant does not support pocketbank.persistence=memory: its @Transactional service layer is tied to the JDBC transaction manager (ADR-003); use pocketbank.persistence=jdbc or run the clean, hexagonal or onion variant` | layered only |
| 3 | `jdbc` needs a non-blank `spring.datasource.password` (that is `${PB_DB_PASSWORD:}`) | clean and hexagonal: `pocketbank.persistence=jdbc needs the database password in the environment variable PB_DB_PASSWORD`; onion: `pocketbank.persistence=jdbc needs a database password: set the environment variable PB_DB_PASSWORD`; layered: `the datasource password is blank: set the environment variable PB_DB_PASSWORD (bash scripts/db-up.sh generates it into .run/db-password)` | all four (layered always, the others for `jdbc` only) |
| 4 | `server.address` is loopback | `server.address must be a loopback address (127.0.0.1): PocketBank is a local lab` | all four, in every mode |

A loopback address is: `127.` followed by three 1..3-digit groups (the pattern does not range-check the groups), `localhost`, `::1`, `[::1]`, `0:0:0:0:0:0:0:1` (case-insensitive, whitespace stripped). `0.0.0.0`, a LAN address, an empty value and a missing value are refused. (A host name other than `localhost` that resolves to loopback is refused too.)

What `StartupChecks` does NOT check (doubts, not in the brief): the datasource URL is never examined, so a hand-started JVM could point `--pocketbank.db.url=jdbc:postgresql://other-host:5432/...` at a remote server (the password would then travel to it); that the password has a sensible format; that the database is reachable (Hikari fails later, at the first query or initializer, with its own message); that `server.port` is free.

Refusals in the scripts (all before the JVM exists; exit status 1 unless stated):

| Script | Refusal | Message starts with |
|---|---|---|
| `start.sh` | no or unknown `--variant` | `--variant is required (one of: layered clean hexagonal onion)` / `--variant must be one of: ...` |
| `start.sh` | `--persistence` other than `jdbc`, `memory` | `--persistence must be jdbc or memory (got: ...)` |
| `start.sh` | layered with `memory` | `layered supports only --persistence jdbc: its @Transactional service layer ties rollback to the JDBC transaction manager (ADR-003, ADR-007). Use clean, hexagonal or onion for memory.` |
| `start.sh` | `--heap` not like `256m` or `2g` (1 to 5 digits then m, M, g or G) | `--heap must look like 256m or 2g` |
| `start.sh` | `--port` or `--port=...` | `--port is not offered: the ports are fixed (20601..20604)` |
| `start.sh` | `jdbc` without `.run/db-password` | `persistence jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh` |
| `start.sh` | `.run/db-password` of an unexpected format | `.run/db-password has an unexpected format (letters, digits, dot, underscore, dash; 16..128 characters)` |
| `start.sh` | `jdbc` with nothing listening on 127.0.0.1:20605 | `persistence jdbc needs the database on 127.0.0.1:20605, which does not answer: bash scripts/db-up.sh` |
| `start.sh` | the variant's port is used by a process that is not ours | `ERROR: port <p> is already in use by a process that is not ours ...` (plus an owner hint) |
| `start.sh` | JDK not 21, `curl` missing | from `require_java21` and `need_cmd` |
| `db-up.sh` | `docker` or the `docker compose` v2 plugin missing; port 20605 used by something that is not the lab container | `port 20605 on 127.0.0.1 is already in use by something that is not the pocketbank-w06-db container ...` |
| `test.sh` | `--with-db` without `.run/db-password`; Maven arguments other than `-Dname=value`, `-q`, `-B`, `-e`, `-o` | see section 9 |

The two layers overlap on purpose: the script gives the shortest feedback and a hand-started `java -jar` still gets the in-JVM check. The script never validates `server.address` (it always passes `127.0.0.1`), the JVM never validates the heap.

---

## 7. Environment variables and secret handling (PB_DB_PASSWORD)

### 7.1 The inventory

| Variable | Read by | Meaning | Default | Secret |
|---|---|---|---|---|
| `PB_DB_PASSWORD` | the JVM (`${PB_DB_PASSWORD:}` in the datasource password), the init script and `db-up.sh`'s login check INSIDE the container, `test.sh --with-db` (Maven and the surefire JVM) | password of the application role `pocketbank_app` | none (empty, refused for jdbc) | YES |
| `PB_DB_ADMIN_PASSWORD` | `compose.yaml` only (as `POSTGRES_PASSWORD`) | password of the container superuser `pocketbank_admin` | none (compose refuses to start without it) | YES |
| `PB_HEAP` | `start.sh` (via the environment or `.env`) | `-Xmx` of each JVM, form `256m` or `2g` | `256m` | no |
| `PATH`, `HOME`, `LANG`, `TMPDIR` | everything | the only variables the application JVM inherits | the shell's | no |
| `JAVA_HOME` | nothing in this project | never read, never exported, never set by a script (the scripts use whichever `java` and `mvn` are first on `PATH`: [02-SETUP.md](02-SETUP.md), "JAVA_HOME trap") | not used | no |

Every other variable is either removed (`SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `POCKETBANK_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS`, `_JAVA_OPTIONS` and all of the `PB_` family except `PB_HEAP`) or invisible to the JVM (the subshell scrub). Setting any of them has no effect on a script-started variant.

### 7.2 Where the secrets live and who may read them

| Place | Content | Mode | In Git | Why it is acceptable here |
|---|---|---|---|---|
| `.run/db-password` | 48 hex characters, the role `pocketbank_app` password | 600 (inside `.run/`, 700) | no (`.gitignore` lists `.run/`) | generated per lab by `db-up.sh` from `openssl rand -hex 24` (else `od` on `/dev/urandom`), only when missing; never printed |
| `.run/db-admin-password` | 48 hex characters, the superuser password | 600 | no | same; used by Compose only |
| the environment of the `postgres` container | both passwords | n/a | n/a | anyone who can run `docker inspect pocketbank-w06-db` on this machine can read them: a container environment is not a secret store (local lab only; production would use a secret manager, [ADR-014](adr/ADR-014-lab-endpoints-loopback-and-db-secret-handling.md)) |
| the environment of a jdbc JVM | `PB_DB_PASSWORD` | n/a | n/a | same-user `ps eww` may show it on macOS; accepted residual risk (known defect 5, check C-18) |
| `env.example`, `.env`, compose.yaml, the poms, every script, every document | NO secret, no literal password | | | `.env` is read for `PB_HEAP` only; a password in `.env` is ignored by design |

The password never appears: on a command line (the scripts hand it over through the environment, the Compose file refuses it as a literal with the `:?` form), in the JDBC URL (no `user=` or `password=` parameter), in any log line (`start.sh` prints `database password = from .run/db-password ... (never printed)`), in a Spring log (the datasource key is not echoed: the property is not logged by Boot, verify on the Mac, C-18), or in the Postgres server log (the init script switches statement logging off for its own session before the one statement that carries the password: section 13).

### 7.3 Starting a JVM by hand (outside the scripts)

Not recommended: the scripts exist to keep the environment clean. If you must, in ONE shell and for ONE JVM, from `week-06`:

```bash
# read the password into a shell variable WITHOUT echoing it and WITHOUT putting it on a command line
IFS= read -r PB_DB_PASSWORD < .run/db-password
export PB_DB_PASSWORD
java -Xmx256m -jar variants/clean/target/pocketbank-clean.jar \
  --server.port=20602 --server.address=127.0.0.1 --pocketbank.persistence=jdbc --pocketbank.lab.enabled=true
# the same shell afterwards:
unset PB_DB_PASSWORD
```

Rules: never `echo` the variable, never `set -x` while it is set, never write it into a file other than `.run/`, never paste it into a ticket (the evidence list of [02-SETUP.md](02-SETUP.md) says what to paste instead). Starting a `memory` variant by hand needs no password at all: leave `PB_DB_PASSWORD` unset. `bash scripts/stop.sh` cannot stop a hand-started JVM (no pid file); use the terminal that started it.

---

## 8. start.sh flags and the Spring arguments they pass

### 8.1 Flags

| Flag | Required | Values | Default | Becomes | Notes |
|---|---|---|---|---|---|
| `--variant V` | yes | `layered`, `clean`, `hexagonal`, `onion` | none | `--server.port=<port of V>` and the jar `variants/V/target/pocketbank-V.jar` | validated before anything is built or stopped |
| `--persistence P` | no | `jdbc`, `memory` | `memory`; layered `jdbc` | `--pocketbank.persistence=P` | layered with `memory` is refused |
| `--lab` | no | (no value) | off | `--pocketbank.lab.enabled=true` (else `=false`, always passed) | |
| `--heap H` | no | `^[0-9]{1,5}[mMgG]$` | `PB_HEAP` from the environment or `.env`, else `256m` | `-XmxH` | the flag beats `.env`, an exported `PB_HEAP` beats `.env` |
| `-h`, `--help` | no | | | usage text | exit 0 |
| `--port` | refused | | | | the ports are fixed |

### 8.2 The exact JVM command (what the script runs, from `week-06`)

```text
nohup java -Xmx<heap> -jar variants/<V>/target/pocketbank-<V>.jar \
  --server.port=<port> --server.address=127.0.0.1 \
  --pocketbank.persistence=<memory|jdbc> --pocketbank.lab.enabled=<true|false>
   (stdout and stderr appended to .run/<V>.log; stdin /dev/null; environment: PATH HOME LANG TMPDIR, plus PB_DB_PASSWORD for jdbc)
```

There is no `-D` option, no `--spring.profiles.active` (no profiles are used), no garbage-collector or JIT flag, no debug agent, no `-XX:+HeapDumpOnOutOfMemoryError` (the `.gitignore` lists `*.hprof` and `*.jfr` for when you add one by hand). The JDK's own defaults apply (G1 on a machine with 2 or more CPUs and 1792 MB or more: an ASSUMPTION about the Mac; verify with `java -XX:+PrintFlagsFinal -version | grep -E 'UseG1GC|UseSerialGC'` on the Mac).

### 8.3 What start.sh does around the command, in order

1. Parse flags, validate (section 6), read the password file for jdbc, `require_java21`, need `curl`.
2. `ensure_built V`: builds the jar when it is missing or older than any source or the pom (`mvn -q -f variants/V/pom.xml -Dmaven.test.skip=true package`).
3. Scrub the script's own environment, create `.run/` (700), stop a running instance of the SAME variant (`stop.sh V`), refuse when the port is held by anything else.
4. Print the effective settings (never a secret), start the JVM, write `.run/V.pid`, `V.persistence`, `V.lab`.
5. Wait at most 60 seconds for `GET /actuator/health` to contain `"status":"UP"`; on failure print the last 30 log lines, stop what it started, exit 1.
6. Print `started variant=<v> persistence=<p> lab=<true|false> url=http://127.0.0.1:<port>` and exit 0.

The 60-second bound and the 256 MB heap are ASSUMPTIONS about a first start on an M1 laptop (a Spring Boot 4 context with a Hikari pool and an `ArchUnit`-free runtime classpath normally needs a few seconds): verify on the Mac (C-04). Memory and start time are BLANK in section 17.

---

## 9. The other scripts

All scripts are bash 3.2 compatible, start with `set -euo pipefail` and `umask 077`, source `scripts/lib.sh`, and accept `-h`/`--help`. None of them reads `JAVA_HOME`, uses `sudo`, installs software, or touches a container, image, network, volume or process that is not this project's.

| Script | Arguments | Reads (config) | Writes | Exit status |
|---|---|---|---|---|
| `build.sh` | `[layered|clean|hexagonal|onion|all]` (default `all`) | poms | `variants/V/target/` (jar `pocketbank-V.jar`; four independent builds, it keeps going after a failure) | 0 all built, 1 a build failed or a jar is missing |
| `start.sh` | section 8 | `PB_HEAP`, `.env`, `.run/db-password` | `.run/V.pid`, `.log`, `.persistence`, `.lab` | 0 started, 1 any failure or refusal |
| `stop.sh` | `[V|all]` (default `all`) | `.run/V.pid` | removes `.pid`, `.persistence`, `.lab`; keeps logs and secrets | 0 always. SIGTERM, wait 10 s, then SIGKILL of that pid tree only, after checking that the command line contains `pocketbank-<V>.jar` (no `pkill`, no `killall`) |
| `health.sh` | `[V|all]` (default `all`) | `.run/V.persistence`, `.run/V.lab` | nothing | 0 every started variant answers UP, 1 a started variant does not, 2 nothing selected is running. Line: `variant=<v> port=<p> app=UP|DOWN persistence=<jdbc|memory|none> lab=<true|false|none>`; for `all` also `database=listening|closed port=20605` (a TCP check only) |
| `reset.sh` | `[V|all]` (default `all`) | | nothing (POST `/lab/reset`) | 0 every reset answered 200, 1 a reset failed (for example 404: no `--lab`), 2 a named variant is not running or, for `all`, none is. Lines: `variant=<v> reset=ok | reset=skipped (not running) | reset=failed http=<code>` |
| `test.sh` | `[V|all] [--with-db] [-- -Dname=value|-q|-B|-e|-o ...]` | `.run/db-password` with `--with-db` | `.run/results/`, surefire reports | 0 every Maven run succeeded and no failure or error, 1 otherwise, 2 usage |
| `db-up.sh` | none | `.run/` secrets (generated when missing) | `.run/db-password`, `.run/db-admin-password`, the container and the volume | 0 ready, 1 failed or refused |
| `db-down.sh` | `[--volumes]` | | removes the container and network; with `--volumes` also the data volume | 0 done, 1 refused or failed |
| `compare.sh` | `[--format flat|table]` (default `flat`) | | nothing | the tool's (0 ran, 2 usage) |
| `tool.sh` | `--variants variants [--format flat|table]` | | nothing | the tool's |
| `run-scenario.sh` | `list`, `S06-NN`, `all` | | `.run/results/last-<id>.txt`, `<id>-<timestamp>.txt` | single: 0 pass or skipped, 1 assertion failed, 2 precondition missing. `all`: prints `passed=N failed=M skipped=K total=12`, 1 when any failed |

`test.sh` details that matter for configuration: it removes `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `POCKETBANK_*` and ALWAYS `PB_DB_PASSWORD` and `PB_DB_ADMIN_PASSWORD` first; only `--with-db` puts `PB_DB_PASSWORD` back (from `.run/db-password`, environment only), so a default run is offline and reproducible; the Spring tests bind a RANDOM port with `pocketbank.persistence=memory` and `pocketbank.lab.enabled=true` set inside the test class, so no running variant is needed and none is touched. `-Dtest` adds `-Dsurefire.failIfNoSpecifiedTests=false`.
`run-scenario.sh all` stops all variants before each scenario and after the last, never starts the database, and counts exit 2 as FAIL (known defect 21).

---

## 10. Maven and the poms

The four `variants/<name>/pom.xml` are identical except for the artifact name, description and port comment (checked with a diff of clean against onion while writing this document). There is no parent POM of the project and no aggregator: four independent builds ([ADR-001](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md)).

| Setting | Value | Note |
|---|---|---|
| parent | `spring-boot-starter-parent` 4.0.0 | UNVERIFIED (C-01): exists on Maven Central, and its managed versions (Spring Framework 7, Tomcat 11, Jackson 3, Hikari, the PostgreSQL driver) are not pinned by this project |
| `java.version` | 21 | |
| `project.build.sourceEncoding` | `UTF-8` | |
| `archunit.version` | `1.4.1` | property; the dependency `com.tngtech.archunit:archunit` (core, NOT `archunit-junit5`) in scope `test` (UNVERIFIED, C-02) |
| dependencies | `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc`, `spring-boot-starter-actuator`, `postgresql` (scope `runtime`), `spring-boot-starter-test` (test), `archunit` (test) | no Lombok, no JPA, no Flyway or Liquibase, no Spring Security, no OpenAPI. The `webmvc` starter name is the Boot 4 one (UNVERIFIED, C-01) |
| `finalName` | `pocketbank-<variant>` | gives `variants/<V>/target/pocketbank-<V>.jar`, the name that `stop.sh` checks in the process command line |
| `spring-boot-maven-plugin` | `repackage` goal, `mainClass` `com.senior.pocketbank.PocketBankApplication` | |
| `build-helper-maven-plugin` | 3.6.0, goal `add-test-source` in phase `generate-test-sources`, source `${project.basedir}/../../contract/src/test/java` | compiles the shared `ContractSuite` (48 tests) into each variant (UNVERIFIED, C-03). Because it adds a TEST source root, `-Dmaven.test.skip=true` skips its compilation, but Maven still resolves the plugin and the test-scope artifacts: a first build needs the network for them as well (verify on the Mac) |
| `maven-surefire-plugin` | `forkCount` 1, `reuseForks` true | one JVM per variant test run; the version is the one Boot's parent manages (not pinned here) |

Maven settings: nothing is passed through `-D` by the scripts except `-Dmaven.test.skip=true` (`build.sh`, `ensure_built`) and what you add after `--` in `test.sh`. No `-P` profile exists, no `settings.xml` is read from the project, no repository is configured: Maven Central only, through whatever mirror or proxy your own `~/.m2/settings.xml` defines (outside this project; a corporate proxy may need it, and a secret there is not this project's business).

Resource filtering is off (Boot's parent turns on `@...@` filtering only: nothing in `application.properties` uses it). The properties files are packaged unchanged into each jar, which is why changing a default is a rebuild (section 17).

---

## 11. Ports

| Port | What | Bind | Source of the number | Changeable without a rebuild |
|---|---|---|---|---|
| 20601 | layered variant | 127.0.0.1 | `server.port` in its properties; `scripts/lib.sh` `port_of` | no: `start.sh` always passes it; to change, edit `application.properties` AND `lib.sh` (and every document and scenario that names it) |
| 20602 | clean variant | 127.0.0.1 | same | no |
| 20603 | hexagonal variant | 127.0.0.1 | same | no |
| 20604 | onion variant | 127.0.0.1 | same | no |
| 20605 | PostgreSQL 16 (container port 5432) | 127.0.0.1 | `compose.yaml` `ports`, `lib.sh` `DB_PORT`, the JDBC URL of every variant | no |
| random | the Spring tests (`RANDOM_PORT`) | loopback | Spring test | n/a: that is why tests never collide with running variants |

Rule: `20000 + week * 100 + n` (week 6: 20601 .. 20605). Other weeks use their own hundred (Week 05 documents port 20501): the container, Compose project and volume names here carry the `w06` suffix (`pocketbank-w06*`), so they do not clash with another week's. Do not start another project's PostgreSQL on 20605 (`db-up.sh` refuses when the port is taken).
The 127.0.0.1 binding is the only network control: nothing listens on 0.0.0.0, nothing is published through Docker to other interfaces (`"127.0.0.1:20605:5432"`), nothing makes an outbound connection except Maven (downloads) and Docker (the image pull). A Docker Desktop on macOS runs the container in a VM and forwards the published port to the host loopback: verify on the Mac that `lsof -nP -iTCP:20605 -sTCP:LISTEN` shows only a loopback listener (C-10).

---

## 12. compose.yaml

One service, one named volume, no network section (Compose creates the default project network `pocketbank-w06_default`). Project name `pocketbank-w06` (the `name:` key; every script also passes `-p pocketbank-w06`).

| Key | Value | Reason |
|---|---|---|
| `image` | `postgres:16` | multi-architecture image (an ARM64 variant exists: verify with `docker manifest inspect postgres:16` on the Mac); pin by digest after verifying (comment in the file) |
| `container_name` | `pocketbank-w06-db` | the only container name the scripts address |
| `restart` | `"no"` | the database does not come back after a Docker or Mac restart: run `bash scripts/db-up.sh` |
| `ports` | `"127.0.0.1:20605:5432"` | loopback only |
| `environment.POSTGRES_DB` | `pocketbank` | the database created by the image |
| `environment.POSTGRES_USER` | `pocketbank_admin` | the superuser created by the image; used by the image, the init script and the health check, never by an application |
| `environment.POSTGRES_PASSWORD` | `"${PB_DB_ADMIN_PASSWORD:?run scripts/db-up.sh}"` | the `:?` form: Compose refuses to read the file when the variable is unset or empty, so the secret cannot be defaulted to a literal |
| `environment.PB_DB_PASSWORD` | `"${PB_DB_PASSWORD:?run scripts/db-up.sh}"` | read by the init script (to create the role) and by `db-up.sh`'s login check inside the container |
| `volumes` | `pocketbank-w06-pgdata:/var/lib/postgresql/data` | named volume (survives `db-down.sh`, removed by `db-down.sh --volumes`) |
| `volumes` | `./db/init/10-roles-and-schemas.sh:/docker-entrypoint-initdb.d/10-roles-and-schemas.sh:ro` | the init script, read-only; it runs once, on the first start with an EMPTY volume |
| `healthcheck.test` | `pg_isready -h 127.0.0.1 -p 5432 -U pocketbank_admin -d pocketbank` | `-h 127.0.0.1` forces TCP: during first-start initialisation the server listens on a unix socket only, so a socket check would report healthy before the init script ran |
| `healthcheck` timing | `interval` 3s, `timeout` 3s, `retries` 20, `start_period` 5s | up to about 65 seconds before "unhealthy"; `db-up.sh` waits at most 90 |
| `mem_limit` | `512m` | ASSUMPTION: enough for four small schemas; PostgreSQL's own `shared_buffers` default (128 MB) fits |
| `shm_size` | `128m` | the image default of 64 MB is raised for parallel queries (not needed here, kept as a safe value) |
| `volumes:` (top level) | `pocketbank-w06-pgdata` with `name: pocketbank-w06-pgdata` | a fixed volume name, independent of the project directory name (the parent folder contains a space; a derived name would not be stable) |

Not configured (PostgreSQL defaults apply): `max_connections` (100), `shared_buffers`, `work_mem`, `fsync`, `synchronous_commit`, WAL settings, `log_statement` (`none`), `TimeZone`, locale, `listen_addresses` (the image listens on all container interfaces; the only exposure is the loopback port mapping), TLS (off), `pg_hba` (the image's default: trust for local connections inside the container, password (scram-sha-256) for others; the login check connects to the service name `db` precisely so that a password is requested: UNVERIFIED, verify on the Mac, C-10). The default isolation level of PostgreSQL (READ COMMITTED) is what the transfers use (known defect 10).
Four applications at the default Hikari size could hold up to 40 connections of `max_connections` 100: an ASSUMPTION, verify with `SELECT count(*) FROM pg_stat_activity` while the four jdbc variants run (blank in section 17).

Direct use of Compose is discouraged (the passwords are in `.run/`, not in the shell). To inspect: `bash scripts/db-up.sh` first, then in `week-06`:

```bash
docker compose -p pocketbank-w06 -f compose.yaml ps
docker logs --tail 40 pocketbank-w06-db
```

Both commands print no secret (`docker compose ps` needs the two variables to be defined only for `up`; the scripts' `dc` helper supplies a non-secret placeholder for `down`, `ps` and `logs`). Do not run `docker inspect` and paste its output: it contains the passwords.

---

## 13. The init script (`db/init/10-roles-and-schemas.sh`)

Runs INSIDE the container, once, on the first start with an empty data volume. It runs as the superuser `pocketbank_admin` against the database `pocketbank`.

| Step | Statement or action | Reason |
|---|---|---|
| 1 | the whole body runs in a subshell `( set -eu ... )` | the image's entrypoint SOURCES `*.sh` files that are not executable (a ZIP or a Windows checkout loses the exec bit), so `set -eu` must not leak into the entrypoint's shell; a failing `psql` fails the subshell, which fails the entrypoint (`set -e`): the first start aborts loudly instead of continuing half-initialised |
| 2 | `\getenv app_password PB_DB_PASSWORD`, then `\if :{?app_password} ... \else \echo ... SELECT 1 / 0; \endif` | psql 15+ features (the `postgres:16` image ships psql 16): the password is read from the container environment by psql itself, never from a command line. A missing variable aborts with a deliberate division by zero under `ON_ERROR_STOP` |
| 3 | `SET log_statement = 'none'; SET log_min_duration_statement = -1; SET log_min_error_statement = 'panic';` | the next statement carries the cleartext password in its text (psql substitutes `:'app_password'` client-side): the three settings keep it out of the server log for this one session |
| 4 | `CREATE ROLE pocketbank_app LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD :'app_password';` | the unprivileged application role; `:'name'` makes psql quote the value as an SQL literal |
| 5 | `CREATE SCHEMA pb_layered / pb_clean / pb_hexagonal / pb_onion AUTHORIZATION pocketbank_app;` | one schema per variant, owned by the application role, so each variant can create its tables itself and no variant can see another's tables through `currentSchema` |
| 6 | `REVOKE ALL ON DATABASE pocketbank FROM PUBLIC; GRANT CONNECT ON DATABASE pocketbank TO pocketbank_app;` | only the application role (and the superuser) may connect |

Consequences:

- It does NOT run again when the volume already exists. So if you delete `.run/` (new passwords on the next `db-up.sh`) but keep the volume, the role keeps the OLD password and the login check of `db-up.sh` fails. Remedy: `bash scripts/db-down.sh --volumes`, then `bash scripts/db-up.sh`. All lab data is lost (it is regenerated by the fixture and the scenarios).
- Changing the script has no effect on an existing volume; it needs the same remedy.
- The tables are NOT created here: every jdbc variant creates `accounts`, `transfers`, `ledger_entries` and `transfer_seq` itself at startup (`CREATE ... IF NOT EXISTS`, then the fixture only when missing), in the schema selected by `currentSchema`. Dropping a schema by hand makes the variant fail until the schema is recreated; recreating needs the remedy above.
- The unverified parts: `\getenv`, `\if :{?var}` and the quoting of `:'app_password'` (check C-10); that the entrypoint sources a non-executable `.sh` file and runs it before the first connection (C-10); that `SET log_min_error_statement = 'panic'` is accepted for a superuser session (C-10). A failure in any of them shows as an aborted first start: read `docker logs pocketbank-w06-db`.
- `pocketbank_app` is not the owner of the database and cannot create schemas other than the four; it cannot create roles or databases. It CAN create objects in its own schemas, drop them and read other schemas it owns (all four): nothing separates the variants from each other at the privilege level, only the `currentSchema` parameter (a lab simplification, not a security boundary).

---

## 14. Fixed values that are NOT keys

These are constants in code or scripts. They look like configuration but cannot be changed without editing source and rebuilding (and, where the contract suite or a scenario asserts them, without editing those as well).

| Value | Where | Why fixed |
|---|---|---|
| fixture accounts `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", 100000 minor units each | the fixture of every variant (`Fixture`, `FixtureGateway`, the memory and jdbc initializers) | the contract suite, the scenarios and every document assert 90000/110000 and total 200000 |
| transfer id format `TRF-%06d` from 1 | each variant's sequence | contract |
| amount range 1 .. 100000000, currency INR minor units (type `long`) | the transfer rules | [ADR-002](adr/ADR-002-money-as-long-minor-units-inr-only.md) |
| idempotency key `^[A-Za-z0-9._-]{8,64}$`, account id `^[A-Za-z0-9-]{1,32}$` | the request validation | contract |
| fingerprint `SHA-256` of `from|to|amount` | each variant's hasher | [ADR-012](adr/ADR-012-idempotency-fingerprint-and-replay.md) |
| base path `/api/v1`, lab path `/lab`, health path `/actuator/health` | controllers and Boot | contract |
| error body fields `status`, `error`, `message` in that order | each `ApiError` and the strict mapper | contract ([ADR-013](adr/ADR-013-error-mapping-parity-and-strict-json.md)) |
| the four `transactionPlacement` texts | each lab controller (clean: `LabController.TRANSACTION_PLACEMENT`; onion: a constant in `LabApplicationService`) | the contract suite asserts them verbatim |
| the strict JSON reader (unknown fields, duplicate keys, coercions rejected) | each variant's web-layer mapper configuration (flags differ in how they are written; the behaviour must match: C-09) | ADR-013 |
| the lock order (ascending account id) and the global `ReentrantLock` of the memory adapters | the repositories | [ADR-008](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md) |
| `FailurePoint` values `NONE`, `AFTER_DEBIT`, `AFTER_CREDIT` | the `FaultPoint` seam | [ADR-011](adr/ADR-011-fault-point-seam-for-failure-injection.md) |
| scenario waits (the 60 s readiness bound, 10 s stop bound, 90 s database health bound, 30 s login-check bound) | `start.sh`, `stop.sh`, `db-up.sh` | ASSUMPTIONS about a laptop; edit the script if the Mac is slower (verify on the Mac) |
| `.run/` layout and modes (700 directory, 600 secrets) | `lib.sh` | section 16 |

---

## 15. Effective values and log lines

What you can read to learn the configuration a variant really runs with, from the strongest source to the weakest:

| Question | Source | Command (from `week-06`) | Trust |
|---|---|---|---|
| which persistence, lab flag and placement did the JVM load? | `GET /lab/info` (needs `--lab`) | `curl -s http://127.0.0.1:20602/lab/info` | strongest: it is the JVM's own answer |
| which settings did the script pass? | the `effective ...` lines printed by `start.sh` and the recorded files | `bash scripts/health.sh all` | the script's intention, not the JVM's proof |
| is it up? | `/actuator/health` | `curl -s http://127.0.0.1:20602/actuator/health` | answers `{"status":"UP"}` only (details are off) |
| which port is really listening, and on which address? | the OS | `lsof -nP -iTCP:20601-20605 -sTCP:LISTEN` | must show 127.0.0.1 only (C-04, C-10) |
| what did the JVM log? | `.run/<variant>.log` | `tail -n 40 .run/clean.log` | contains no secret by design (C-18) |

`start.sh` stdout for a clean variant in lab mode on memory (PREDICTED shape, ILLUSTRATIVE order of the first lines; the timing lines you will see are not predicted here):

```text
[pocketbank] effective variant         = clean
[pocketbank] effective persistence     = memory (default for clean)
[pocketbank] effective lab endpoints   = true
[pocketbank] effective heap            = 256m  (source: script default)
[pocketbank] effective port            = 20602 (127.0.0.1 only, cleartext HTTP)
[pocketbank] ignored inherited variables: none
[pocketbank] pid <pid>, log .run/clean.log (stop with: bash scripts/stop.sh clean)
started variant=clean persistence=memory lab=true url=http://127.0.0.1:20602
```

With `--persistence jdbc` one more line appears: `database password         = from .run/db-password, handed to the JVM as environment variable PB_DB_PASSWORD only (never printed)`. When you had exported, say, `SERVER_PORT=1` in the shell, the line reads `ignored inherited variables (names only, removed from this script; the JVM gets a cleaned environment): SERVER_PORT`. (Every `log` line carries the prefix `[pocketbank] ` and goes to standard error; only the final `started ...` line goes to standard output.)

`/lab/info` of the four variants after a lab-mode start (PREDICTED, UNVERIFIED C-01; `failureAt` is `NONE` right after a start or reset):

| Variant | `persistence` | `transactionPlacement` |
|---|---|---|
| layered | `jdbc` | `declarative @Transactional on the service layer` |
| clean | `memory` (default) or `jdbc` | `use case calls the TransactionBoundary port (owned by the use-case ring)` |
| hexagonal | `memory` (default) or `jdbc` | `decorator on the input port, applied in the composition root` |
| onion | `memory` (default) or `jdbc` | `application service uses the UnitOfWork interface owned by the domain ring` |

---

## 16. The .env file and the .run folder

### 16.1 `.env`

Optional. `env.example` is the template (the spec names it `.env.example`; the generation tool cannot write paths that start with `.env`, so the template is stored without the dot). To use it: `cp env.example .env` in `week-06`. Rules, from `lib.sh load_env_file`:

- Read line by line and NEVER sourced as shell code, so it cannot execute anything.
- Only the keys listed in `ENV_KEYS` are read: today exactly one, `PB_HEAP` (default `256m`). Any other line, including a password, is ignored.
- A value may contain letters, digits, dot, underscore and dash only (optional surrounding double quote); an empty or unsupported value is ignored with a log line.
- An exported variable always wins over the file. The flag `--heap` wins over both.
- `.env` is git-ignored. It holds no secret by design.

### 16.2 `.run/`

Created by the scripts with `umask 077`; the folder is mode 700, secrets 600. Git-ignored.

| File | Written by | Content | Removed by |
|---|---|---|---|
| `db-password` | `db-up.sh` (when missing) | 48 hex characters, role `pocketbank_app` | you (it is kept across `db-down.sh`, with or without `--volumes`) |
| `db-admin-password` | `db-up.sh` (when missing) | 48 hex characters, superuser | you |
| `<variant>.pid` | `start.sh` | pid of the subshell that became the JVM | `stop.sh` |
| `<variant>.log` | `start.sh` (truncated at each start) | JVM stdout and stderr | you (kept by `stop.sh`) |
| `<variant>.persistence`, `<variant>.lab` | `start.sh` | the recorded start settings that `health.sh` prints | `stop.sh` |
| `results/` | `test.sh`, scenarios, `run-scenario.sh` | test and scenario output (no secret), `last-<id>.txt` and `<id>-<timestamp>.txt` | you |

Deleting `.run/db-password` while the data volume exists breaks the next login check (section 13). Deleting `.run/` entirely while a variant runs leaves an orphan JVM that `stop.sh` can no longer find: stop it from the shell that started it, or by the pid you noted.

---

## 17. Restart matrix, profiles and BLANK measurement tables

### 17.1 What needs what

| Change | Rebuild | Restart the variant | Restart the database | Reset (`reset.sh`) |
|---|---|---|---|---|
| `--lab` on or off | no | YES | no | no |
| `--persistence` memory to jdbc or back | no | YES | no (the database must be up for jdbc) | n/a: the two states are independent |
| `--heap` | no | YES | no | no |
| `PB_HEAP` in `.env` | no | YES (read at start) | no | no |
| a default in `application.properties` | YES (`bash scripts/build.sh V`; `start.sh` also rebuilds when a source or the pom is newer than the jar) | YES | no | no |
| a Java source or pom change | YES | YES | no | no |
| the failure point (`POST /lab/failure`) | no | no | no | `reset.sh` disarms it |
| balances, transfers, ledger, idempotency keys | no | no | no | `reset.sh` (lab mode) restores the fixture; a `memory` restart also does |
| the init script, the role password, the schemas | no | no | YES, with the volume removed: `bash scripts/db-down.sh --volumes` then `bash scripts/db-up.sh` | no |
| `compose.yaml` | no | no | `bash scripts/db-down.sh`, `bash scripts/db-up.sh` | no |
| `.run/db-password` | no | YES for jdbc variants (the old JVM keeps the old value in its environment) | the volume must carry the same password: see section 13 | no |
| JDK or Maven version | maybe | YES | no | no |

### 17.2 Profiles

There are no Spring profiles and no `application-*.properties`. The three "modes" are the combination of two keys: persistence (memory or jdbc) and lab (on or off). Test properties are set inside the tests. This is deliberate: a profile would add a third way to change behaviour that the contract has to cover. A real service would still have per-environment configuration, a secret store and externalised config ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [12-SECURITY.md](12-SECURITY.md)).

### 17.3 Resource profile per JVM (BLANK until measured on the Mac)

Fill from `ps -o rss= -p <pid>` (kilobytes) and the `started` line timing after a first request. No value is predicted here.

| Variant | Persistence | `-Xmx` | Start to UP (s) | RSS after start (MB) | RSS after S06-04 (MB) | Notes |
|---|---|---|---|---|---|---|
| layered | jdbc | 256m | | | | |
| clean | memory | 256m | | | | |
| clean | jdbc | 256m | | | | |
| hexagonal | memory | 256m | | | | |
| hexagonal | jdbc | 256m | | | | |
| onion | memory | 256m | | | | |
| onion | jdbc | 256m | | | | |

These columns describe resource use, not an architectural verdict: a difference between rows could come from the persistence adapter, from JIT warm-up, or from run order. Per-variant start times are never evidence about the architecture ([11-PERFORMANCE.md](11-PERFORMANCE.md)).

### 17.4 Database connections (BLANK)

| Moment | `pg_stat_activity` rows for `pocketbank` | Notes |
|---|---|---|
| database up, no variant started | | |
| one jdbc variant started, idle | | |
| four jdbc variants started, idle | | |
| during S06-07 (20 parallel transfers on one variant) | | |

---

## 18. Mistakes table

| Mistake | What you see | Why | Fix |
|---|---|---|---|
| exporting `SERVER_PORT`, `POCKETBANK_PERSISTENCE` or `SPRING_...` and expecting an effect | the variant starts on its normal port and settings; the log line lists the variable as ignored | `start.sh` scrubs them (section 1) | use the flags |
| `--persistence memory` for layered | refused by `start.sh` before anything starts (and by `StartupChecks` for a hand start) | its `@Transactional` rollback is tied to the JDBC transaction manager | use jdbc, or compare with clean, hexagonal or onion |
| `--persistence jdbc` without `bash scripts/db-up.sh` first | `persistence jdbc needs .run/db-password ...` or `... needs the database on 127.0.0.1:20605, which does not answer` | secret file and listener are checked first | `bash scripts/db-up.sh` |
| setting `server.address=0.0.0.0` by editing the properties | the JVM fails at start with `server.address must be a loopback address (127.0.0.1): PocketBank is a local lab` | rule 4 of `StartupChecks` | do not; there is no supported way to expose the lab |
| a password in `.env` or in `application.properties` | ignored (`.env`), or a secret committed to a file (properties) | `.env` is read for `PB_HEAP` only | never; the password is `.run/db-password` and the environment only |
| deleting `.run/db-password` but keeping the volume | `db-up.sh` fails the login check | the init script ran once with the old password | `bash scripts/db-down.sh --volumes`, then `bash scripts/db-up.sh` |
| expecting `/lab/**` without `--lab` | 404 `not_found` | the lab controller is not registered | restart with `--lab` |
| expecting a replay to hit the failure point | a replay answers 200 `Idempotent-Replay: true` while the point is armed | replays and validation errors are answered before the point is reached | disarm with `POST /lab/failure?at=NONE`, or use a new key |
| editing `application.properties` and restarting without a rebuild | the old value | the file is inside the jar | `bash scripts/build.sh V` (or rely on `start.sh`'s staleness check) |
| `-Xmx` too small (`--heap 64m`) | `OutOfMemoryError` or a start that never reaches UP within 60 s | a Spring Boot context needs more than a few tens of megabytes (ASSUMPTION; measure) | `--heap 256m` or more |
| passing the password on a command line "just once" | it appears in `ps`, shell history and logs | | never; section 7.3 shows the only accepted way |
| running a second copy of a variant by hand on the same port | `Port 2060x was already in use` in the JVM log, or `start.sh` refusing | one port per variant | `bash scripts/stop.sh V`, or find the owner with `lsof -nP -iTCP:<port> -sTCP:LISTEN` |
| running scenarios against the wrong mode (for example S06-06 with the database down) | exit 2 with one explanatory line | precondition missing | start what the line names |

---

## 19. Verify on the Mac

Everything below is UNVERIFIED. Run from `week-06`; paste back only the non-secret output (never `.run/db-password`, never `docker inspect`, never an environment dump).

| # | Check | Command | Expected (PREDICTED) | Check id |
|---|---|---|---|---|
| 1 | the four properties files have the keys of section 2 | `grep -c '=' variants/layered/src/main/resources/application.properties variants/clean/src/main/resources/application.properties variants/hexagonal/src/main/resources/application.properties variants/onion/src/main/resources/application.properties` | one count per file; the comment lines are not counted: judge by reading | C-01 |
| 2 | no password literal in any file | `grep -rniE 'password *= *[^$ ]' variants/*/src/main/resources compose.yaml env.example` | no match except the placeholder lines (`${PB_DB_PASSWORD:}`, `:?`) | C-18 |
| 3 | the jar names | `ls variants/*/target/pocketbank-*.jar` | four jars after `bash scripts/build.sh` | C-01, C-03 |
| 4 | Boot 4 accepts the keys (no "unknown property" warnings) | `grep -iE 'warn|deprecat' .run/clean.log` | no warning about `spring.mvc.problemdetails.enabled`, `spring.web.resources.add-mappings`, `management.*` | C-01 |
| 5 | loopback only | `lsof -nP -iTCP:20601-20605 -sTCP:LISTEN` | only 127.0.0.1 (the Docker line may show the forwarder process) | C-04, C-10 |
| 6 | the strict mapper refuses unknown fields | `bash scripts/run-scenario.sh S06-02` (needs a running variant) or the contract suite | PASS | C-09 |
| 7 | refusal messages | start a variant by hand with `--pocketbank.persistence=oracle` (no password needed) | the JVM exits; the log shows the persistence message of section 6 | S06-11, C-16 |
| 8 | jdbc without password is refused | start a jdbc variant by hand with `PB_DB_PASSWORD` unset | the `PB_DB_PASSWORD` message of section 6 | S06-11, C-16 |
| 9 | lab off gives 404 | `bash scripts/start.sh --variant clean` then `curl -s -i http://127.0.0.1:20602/lab/info` | HTTP 404 and `{"status":404,"error":"not_found",...}` | C-05 |
| 10 | init script and roles | `bash scripts/db-up.sh` | `database ready: ...` | C-10 |
| 11 | the Hikari default size | `bash scripts/start.sh --variant clean --persistence jdbc` then count rows in `pg_stat_activity` under load (S06-07) | about the Boot default; section 17.4 stays BLANK until measured | C-12 |
| 12 | the container environment exposes the secrets (the accepted risk) | do NOT run `docker inspect` and paste it; to confirm the risk, run it locally and discard the output | both variables visible, as the comments say | C-18 |

Each row that fails is a finding for [17-VERIFICATION.md](17-VERIFICATION.md) section 8, not a reason to edit the scripts silently.
