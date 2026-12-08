# 17 - Verification

Status: **GENERATED / NOT EXECUTED.** Week 02 (PhoneRush) was generated on a text-only machine. Nothing was compiled, tested, started or
measured: no Maven resolution, no JVM, no Docker, no PostgreSQL, no script, no scenario. Every expected value in this document is a
PREDICTION. The result columns are blank on purpose and must be filled on the personal Mac. A status only changes to EXECUTED when evidence
(command output) is recorded in section 7.

Review-round note: a static review round changed code, scripts and scenarios after the first generation (items 1-15 of section 8). Those items
are marked FIXED "static, not executed": the fix was confirmed by re-reading the current files; nothing was compiled or run, and every FIXED
item still needs the check named in its row before it counts as verified.

This document is cited by the other Week 02 documents: section 4 holds the checks C-01 .. C-20; section 8 holds the numbered known defects and
limitations (other documents cite "17 section 8 item N"). Related: [10-TESTING.md](10-TESTING.md), [09-SCENARIOS.md](09-SCENARIOS.md),
[02-SETUP.md](02-SETUP.md), [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md),
[../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md)
(section 6 holds the repository-wide verification order).

Conventions: commands run from `week-02` unless stated; paths with spaces must be quoted (the parent folder is named `senior -architect`);
labels are PREDICTED, ILLUSTRATIVE, ESTIMATE, UNVERIFIED; "verify on the Mac" means the statement depends on macOS, Docker Desktop, PostgreSQL
behaviour, JDK output or Spring Boot 4 / Spring Framework 7 / Jackson 3 behaviour. No command below puts a secret on a command line: the
database passwords and the admin token live in `.run/` and travel through environment variables or stdin only.

## 1. What this document is for

1. It lists exactly what was generated (section 2) so a missing or extra file is visible.
2. It separates what was established by reading (consistency of code, tests, scripts and scenarios) from what only execution can confirm (section 3).
3. It defines twenty executable checks, each with a command, an expected result and a blank results cell (section 4).
4. It gives the order in which to run everything on the Mac (section 5).
5. It lists pending tests and unexecuted scenarios (section 6) and gives blank results tables (section 7).
6. It records defects found by reading the code critically and limitations that cannot be removed in a lab (section 8).

## 2. Generation checklist (what exists, by reading)

Counts come from listing the folder and from counting annotations by reading; confirm with the commands (all PREDICTED).

| Area | Expected content | Count | Command to confirm on the Mac |
|---|---|---|---|
| Build | `pom.xml` (Spring Boot parent 4.0.0, Java 21; starters webmvc, jdbc, actuator, test; PostgreSQL driver at runtime scope) | 1 | `grep -c '<artifactId>spring-boot-starter' pom.xml` PREDICTED 5 (the parent counts once) |
| Configuration | `src/main/resources/application.properties`, `src/main/resources/db/schema.sql`, `env.example`, `.gitignore` | 4 | `ls src/main/resources src/main/resources/db env.example .gitignore` |
| Infrastructure | `compose.yaml`, `db/init/10-roles-and-schemas.sh` | 2 | `ls compose.yaml db/init` |
| Main sources | `src/main/java/com/senior/phonerush/**` (admin 2, admission 2, api 12, config 3, domain 5, lab 5, application 1, repo 6, service 14) | 50 `.java` files | `find src/main/java -name '*.java' \| wc -l` PREDICTED 50 |
| Tests | 14 test classes + 8 support classes | 22 files, 118 `@Test` | `grep -rhoE '@Test\b' src/test/java \| wc -l` PREDICTED 118 (see the trap below) |
| Scripts | `lib.sh`, `_mvn.sh`, `db-up.sh`, `db.sh`, `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh`, `load.sh`, `thread-dump.sh`, `jfr.sh`, `reset.sh` | 14 (+ a stray `reset.sh.x`, section 8 item 37) | `ls scripts` PREDICTED 15 entries |
| Scenarios | `S02-01.sh` .. `S02-10.sh` | 10 | `ls scenarios/S02-*.sh \| wc -l` PREDICTED 10 |
| Documents | `README.md`, `docs/01` .. `docs/22` (plus listings `06a`, `06b`, `06c`), `docs/adr/README.md`, `ADR-001` .. `ADR-016` | 1 + 22 + 3 + 17 | see the loop below |
| Coverage | `SCENARIO_COVERAGE.md`, `GENERATION_BRIEF.md` | 2 | `ls SCENARIO_COVERAGE.md GENERATION_BRIEF.md` |
| Maven Wrapper | NOT generated (binary wrapper files are never fabricated); `scripts/_mvn.sh` uses `./mvnw` if you generate one, else `mvn` | 0 | see [02-SETUP.md](02-SETUP.md) |

The `@Test` count trap: `@TestConfiguration` (in `TestClockConfig.java`) also starts with the text `@Test`, so `grep -o '@Test'` prints 119, not 118.
The pattern `@Test\b` does not match `@TestConfiguration` because the next character is a word character. Counted by reading: 118 in 14 classes.

Confirm that all 22 numbered documents, the three listings and the 17 ADR files exist:

```bash
# working directory: week-02
for n in 01-REQUIREMENTS 02-SETUP 03-ARCHITECTURE 04-CONCEPTS 05-NOTES 06-CODE-WALKTHROUGH 06a-SOURCE-LISTING-MAIN \
         06b-SOURCE-LISTING-TEST 06c-SOURCE-LISTING-SCRIPTS 07-CONFIGURATION 08-RUNBOOK 09-SCENARIOS 10-TESTING 11-PERFORMANCE \
         12-SECURITY 13-QUESTIONS 14-CLOUD-MAPPING 15-LEADERSHIP 16-DAILY-LESSONS 17-VERIFICATION 18-TECHNOLOGY-COMPARISONS \
         19-CAPACITY-PLANNING 20-INCIDENTS-AND-RCA 21-MIGRATION-AND-EVOLUTION 22-DECISION-DEFENSE; do
  if [ -f "docs/$n.md" ]; then echo "ok   docs/$n.md"; else echo "MISSING docs/$n.md"; fi
done
for n in README \
         ADR-001-java-21-and-boot-4-with-spring-mvc ADR-002-real-postgresql-not-h2 ADR-003-atomic-conditional-update \
         ADR-004-idempotency-key-with-unique-constraint ADR-005-cart-does-not-reserve-checkout-does \
         ADR-006-expiry-by-guarded-updates-with-injected-clock ADR-007-jdbcclient-and-explicit-sql \
         ADR-008-hikaricp-sizing-and-bounded-timeouts ADR-009-platform-threads-default-virtual-threads-switch \
         ADR-010-bounded-admission-lanes ADR-011-deadlines-and-cancellation ADR-012-compose-postgresql-with-tests-against-it \
         ADR-013-loopback-token-admin-lab-endpoints ADR-014-per-run-random-database-passwords \
         ADR-015-payment-simulated-outside-the-transaction ADR-016-schema-sql-initialisation-vs-flyway; do
  if [ -f "docs/adr/$n.md" ]; then echo "ok   docs/adr/$n.md"; else echo "MISSING docs/adr/$n.md"; fi
done
```

Every `.sh` file must also be syntactically valid for macOS `bash` 3.2 (check C-16) and the scripts must be invoked as `bash scripts/x.sh`
(no executable bit is assumed after a ZIP or Windows checkout).

## 3. What reading can and cannot establish

| Established by reading (still to be confirmed by execution) | Needs execution (checks in section 4) |
|---|---|
| the logic of every class, script and scenario; the assertions of every test and scenario; the predicted counts (118 tests, per-scenario assertion counts) | whether the project compiles against Spring Boot 4.0.0 / Spring 7 / Jackson 3 (C-01, C-04, C-05), whether 118 tests run and pass (C-14) |
| the SQL of the atomic checkout, the guarded confirm and expiry updates, and the constraints in `schema.sql` | whether PostgreSQL 16 behaves as predicted: locks, `READ COMMITTED` re-evaluation, SQLSTATE 57014 and 40P01 (C-12, C-13, item 18) |
| the security controls present in code, compose and the init script | whether the secrets are really absent from the logs and the process list (C-03, C-17) |
| the arithmetic of the predictions (Little's Law bounds, connection budget) | all measurements: throughput, p50/p95/p99, pool metrics, pinning (C-05, C-06, C-11) |
| script syntax by eye | bash 3.2 compatibility, macOS tool behaviour, `docker compose exec` quoting (C-09, C-16, C-20) |
| defects visible in the code (section 8) | the property `spring.threads.virtual.enabled` and the `jdk.virtualThreadScheduler.*` flags taking effect (C-06, C-11), relaxed binding of the token (C-19), the Docker Desktop memory budget (C-18) |

## 4. Checks C-01 .. C-20

Fill the "Result" line after running each check. Mark PASS, FAIL or BLOCKED and paste the key output lines (never a password, never the token,
never a whole JFR or heap file). A FAIL is useful: the "If it fails" line says what to change. Several checks need a running instance:

```bash
# working directory: week-02
bash scripts/start.sh --lab        # database container first (db-up.sh is called by start.sh), then the app on 20201
bash scripts/health.sh             # health=UP expected
bash scripts/stop.sh               # when finished; the database container keeps running
```

Summary table (results blank):

| ID | Claim (UNVERIFIED until run) | Depends on | Result | Date | Evidence reference |
|---|---|---|---|---|---|
| C-01 | Boot 4.0.0, `spring-boot-starter-jdbc` and the PostgreSQL driver resolve | Maven Central | | | |
| C-02 | the `postgres:16` image has an ARM64 variant and starts healthy | Docker Desktop, Docker Hub | | | |
| C-03 | the init script creates the roles and the three schemas without leaking the password | PostgreSQL 16 image | | | |
| C-04 | JSON output has the compact shape the scripts and tests parse | Boot 4 Jackson 3 | | | |
| C-05 | Hikari metric names exist (`hikaricp.connections.*`) | Boot 4 actuator, Micrometer | | | |
| C-06 | `--vthreads` property takes effect; `jdk.VirtualThreadPinned` exists | Boot 4, JDK 21 | | | |
| C-07 | `spring.jdbc.template.query-timeout` is accepted (and reaches `JdbcClient`) | Boot 4, Spring 7 | | | |
| C-08 | ports 20201-20203 are free; Compose project name `phonerush-w02` | macOS, Docker | | | |
| C-09 | `docker compose exec ... sh -c psql` works with the password from the container environment | Docker Compose v2 | | | |
| C-10 | `pg_stat_activity` columns used by `db.sh activity` exist and are readable (`pg_monitor`) | PostgreSQL 16 | | | |
| C-11 | `-Djdk.virtualThreadScheduler.parallelism/maxPoolSize` are honoured | JDK 21 | | | |
| C-12 | a cancelled statement (SQLSTATE 57014) maps to 504 `deadline_exceeded` through the handler | Spring 7 translators, pgjdbc | | | |
| C-13 | a Hikari acquisition timeout maps to 503 `db_busy` | Hikari, Spring 7 | | | |
| C-14 | `local.server.port` resolves; Surefire discovers 118 tests | Boot 4 test | | | |
| C-15 | `spring.sql.init` runs `schema.sql` inside `currentSchema` and is idempotent | Boot 4, PostgreSQL | | | |
| C-16 | all scripts parse and run under macOS bash 3.2 | `/bin/bash` | | | |
| C-17 | the admin token and passwords visible through `ps eww` and `docker inspect` (local exposure) | macOS, Docker | | | |
| C-18 | Docker Desktop has enough memory for the 512 MiB database container | Docker Desktop | | | |
| C-19 | relaxed binding of `PHONERUSH_ADMIN_TOKEN` works | Boot 4 | | | |
| C-20 | `jcmd` and `jfr` are on `PATH` from the same JDK as `java` | PATH | | | |

### 4.1 C-01 Boot 4.0.0, the JDBC starter and the PostgreSQL driver resolve

Claim: `spring-boot-starter-parent:4.0.0` exists and the artifacts `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc`,
`spring-boot-starter-actuator`, `spring-boot-starter-test` and `org.postgresql:postgresql` resolve (the `webmvc` starter name is a Boot 4 naming assumption;
item 29). Needs internet access once.

```bash
bash scripts/_mvn.sh -q dependency:resolve
bash scripts/_mvn.sh dependency:tree | grep -E 'spring-boot-starter-(webmvc|jdbc|actuator|test)|org.postgresql:postgresql|HikariCP'
```

Expected (PREDICTED): no error; the tree lists `spring-boot-starter-webmvc:jar:4.0.0:compile`, `spring-boot-starter-jdbc:jar:4.0.0:compile`,
`spring-boot-starter-actuator:jar:4.0.0:compile`, `spring-boot-starter-test:jar:4.0.0:test`, `org.postgresql:postgresql:jar:<version>:runtime`, and HikariCP
as a transitive dependency of the JDBC starter (the HikariCP major version is UNVERIFIED; the brief assumes 7).
If it fails: "Could not find artifact" or "Non-resolvable parent POM": the release or an artifact name differs; change the version or the artifact id
in `pom.xml`. This is the first thing that can block everything else.
Result: ____________________

### 4.2 C-02 The `postgres:16` image has an ARM64 variant and starts healthy

```bash
docker manifest inspect postgres:16 | grep -E '"architecture"'
bash scripts/db-up.sh
docker inspect --format '{{.State.Health.Status}}' phonerush-w02-db
docker compose -p phonerush-w02 -f compose.yaml ps
```

Expected (PREDICTED): the manifest lists `amd64` and `arm64`; `db-up.sh` generates `.run/db-admin-password` and `.run/db-app-password` (mode 600) the first
time, starts the container, waits for the healthcheck (TCP `pg_isready` every 3 s, up to 20 retries after a 5 s start period); `docker inspect` prints
`healthy`; the port column shows `127.0.0.1:20202->5432/tcp`.
If it fails: no `arm64` entry means a different tag is needed (check the Docker Hub tags); `unhealthy` after the retries means the init script failed
(item 32, check C-03) or Docker Desktop has too little memory (C-18).
Result: ____________________

### 4.3 C-03 The init script creates the roles and the three schemas without leaking the password

```bash
bash scripts/db.sh psql -- -At -c "select rolname || ':' || rolsuper from pg_roles where rolname like 'phonerush%' order by 1"
bash scripts/db.sh psql -- -At -c "select nspname from pg_namespace where nspname in ('phonerush','baseline','phonerush_test') order by 1"
bash scripts/db.sh psql -- -At -c "select string_agg(extname, ',') from pg_extension"
docker compose -p phonerush-w02 -f compose.yaml logs db 2>&1 | grep -c -F -f .run/db-app-password
```

Expected (PREDICTED): roles `phonerush_admin:true` and `phonerush_app:false`; three schema names; extensions include `pg_stat_statements`; the last command
prints `0`, meaning the cleartext application password does not occur in the database log (item 14; `grep -F -f` reads the pattern from the file, so the password is never
on a command line). If the count is not 0 the `SET log_statement`/`log_min_error_statement` guards in the init script did not work: change the password with `reset.sh --yes`
and fix the script.
If the roles or schemas are missing: the init script did not run because the data volume was not empty (item 32); remedy `bash scripts/reset.sh --yes`.
Result: ____________________

### 4.4 C-04 JSON output shape

Claim: bodies are compact JSON with keys in record order, as `lib.sh` `json_num`/`json_val`, `FlashSaleClient` (regex extraction) and the tests (substring checks) assume.

```bash
curl -s http://127.0.0.1:20201/products/PHONE-001
curl -s http://127.0.0.1:20201/inventory/PHONE-001
curl -s -i http://127.0.0.1:20201/products/NOPE
```

Expected (PREDICTED), exact text: `{"sku":"PHONE-001","name":"PhoneRush X1","priceMinor":4999900,"currency":"INR","available":3}`;
`{"sku":"PHONE-001","total":3,"available":3,"reserved":0,"confirmed":0,"reconciled":true}`; for the unknown SKU `404` with
`{"status":404,"error":"unknown_sku","message":"unknown product"}` (message text is the code in `ProductService.unknown`). The response also carries an `X-Request-Id` header.
If it fails: Jackson 3 may order or space fields differently (for example pretty printing) or serialise `Instant` as a number; adjust the parsing helpers in
`scripts/lib.sh`, `FlashSaleClient` and the tests, or set the serialisation property. The scenario assertions rely on `"replayed":true|false`, `"reconciled":true|false`,
`"error":"..."` and numeric fields.
Result: ____________________

### 4.5 C-05 Hikari metric names

```bash
curl -s http://127.0.0.1:20201/actuator/metrics | tr ',' '\n' | grep -E 'hikaricp|jvm.threads|process.cpu|http.server.requests'
curl -s 'http://127.0.0.1:20201/actuator/metrics/hikaricp.connections.pending?tag=pool:phonerush'
curl -s 'http://127.0.0.1:20201/actuator/metrics/hikaricp.connections.acquire?tag=pool:phonerush'
```

Expected (PREDICTED): the Micrometer names `hikaricp.connections`, `hikaricp.connections.active`, `.idle`, `.pending`, `.max`, `.min`, `.timeout`, `.acquire`, `.usage`,
`.creation` exist with the tag `pool` = `phonerush` (the pool name from `application.properties`). `tomcat.threads.*` metrics are NOT predicted: they need
`server.tomcat.mbeanregistry.enabled=true`, which is not set (item 45). `/admin/stats` is the supported source for pool gauges (`active, idle, pending, total, max`).
If it fails: record the real names in [11-PERFORMANCE.md](11-PERFORMANCE.md) and [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) section 1.
Result: ____________________

### 4.6 C-06 The `--vthreads` property takes effect and `jdk.VirtualThreadPinned` exists

```bash
bash scripts/stop.sh
bash scripts/start.sh --lab --vthreads
curl -s 'http://127.0.0.1:20201/lab/nopin?ms=1'
curl -s 'http://127.0.0.1:20201/lab/pin?ms=1'
jfr metadata | grep -n 'VirtualThreadPinned'
```

Expected (PREDICTED): both lab answers contain `"virtualThread":true` (`{"variant":"reentrantlock","ms":1,"virtualThread":true}` and
`{"variant":"synchronized","ms":1,"virtualThread":true}`); without `--vthreads` they print `false`; `jfr metadata` lists `jdk.VirtualThreadPinned` (JDK 21). `/admin/stats`
reports `"virtualThreads":true` (it is `Thread.currentThread().isVirtual()` of the serving thread, item 50).
If it fails: the property name or the Tomcat integration changed in Boot 4; check the start log and the Boot 4 reference for `spring.threads.virtual.enabled`.
Result: ____________________

### 4.7 C-07 `spring.jdbc.template.query-timeout=2s` is accepted

Claim: the property exists, binds as a `Duration`, and is applied by the `JdbcTemplate` that backs `JdbcClient` (UNVERIFIED for Boot 4). It is observable only
for statements that run OUTSIDE a transaction template: inside a `TransactionTemplate` with a timeout, Spring applies the remaining transaction time instead (items 3, 33, 41).

```bash
bash scripts/stop.sh && bash scripts/start.sh
grep -ciE 'Failed to bind properties|query-timeout' .run/logs/phonerush.log
bash scripts/health.sh
```

Expected (PREDICTED): the application starts and the log has no binding error (count 0). No lab endpoint exercises the 2 s timeout directly (the lab statements run in
their own transaction or through `SET LOCAL statement_timeout`); the pending test P-01 in [10-TESTING.md](10-TESTING.md) section 10 covers it. A manual drill is
described in C-12.
If it fails: a binding error names the property; use `spring.jdbc.template.query-timeout=2` (seconds as integer) or move the timeout to a `JdbcClient` customiser.
Result: ____________________

### 4.8 C-08 Ports are free and the Compose project name is unique

```bash
lsof -nP -iTCP:20201 -iTCP:20202 -iTCP:20203 -sTCP:LISTEN
docker compose -p phonerush-w02 -f compose.yaml config --services
docker ps -a --filter name=phonerush-w02 --format '{{.Names}} {{.Status}}'
```

Expected (PREDICTED): before the first start `lsof` prints nothing (after `db-up.sh`, only 20202 appears and only on `127.0.0.1`); `config --services` prints `db`; `docker ps`
lists only `phonerush-w02-db`. All three ports must show `127.0.0.1` as the listening address, never `*` or `0.0.0.0`.
If it fails: another program owns a port; stop it or change `PHONERUSH_PORT` in `.env` (the database and baseline ports are fixed, which is deliberate; ports of other weeks follow the rule
`20000 + week*100 + n`, see [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md)).
Result: ____________________

### 4.9 C-09 `docker compose exec` with the password from the container environment

Claim (item 11): psql runs through `sh -c` inside the container and takes the password from the container's own `PHONERUSH_DB_PASSWORD`, so the host never exports `PGPASSWORD`.

```bash
bash scripts/db.sh psql -- -At -c 'select current_user || ' || current_schema()'
bash scripts/db.sh psql --schema baseline -- -At -c 'select current_schema()'
env | grep -c '^PGPASSWORD='
```

Expected (PREDICTED): `phonerush_app|phonerush`, then `baseline`, then `0` (the host environment has no `PGPASSWORD` entry). The connection is over TCP inside the container (`-h 127.0.0.1`), so the
password is genuinely verified.
If it fails: quoting or `-e` handling in `dc_exec_psql` (`scripts/lib.sh`) differs on your Docker Compose version; the script header describes the intended command.
Result: ____________________

### 4.10 C-10 `pg_stat_activity` columns and `pg_monitor`

```bash
bash scripts/db.sh activity
bash scripts/db.sh psql -- -c "select pid, application_name, state, wait_event_type, wait_event, left(query,60) as q from pg_stat_activity where datname='phonerush' order by pid"
```

Expected (PREDICTED): columns exist as listed; application sessions show the Hikari connections (application name defaults to the pgjdbc value, UNVERIFIED) with `state` `idle` when quiet;
the output ends with `app_connections=N active_sessions=N pg_sleep_sessions=N` (PREDICTED N=10 idle connections once the pool has warmed with `minimum-idle=10`). Reading the query text of other sessions needs `pg_monitor`,
granted to `phonerush_app` by the init script (a least-privilege trade-off, item 48).
If it fails: `query` shows `<insufficient privilege>` when the role grant did not apply (C-03).
Result: ____________________

### 4.11 C-11 `jdk.virtualThreadScheduler.*` flags are honoured

```bash
bash scripts/stop.sh && bash scripts/start.sh --lab --vthreads --carriers 2
jcmd "$(cat .run/phonerush.pid)" VM.system_properties | grep virtualThreadScheduler
```

Expected (PREDICTED): `jdk.virtualThreadScheduler.parallelism=2` and `jdk.virtualThreadScheduler.maxPoolSize=2`. The behavioural proof is scenario S02-09 (the `/lab/pin` run is slower than `/lab/nopin` by roughly the pinning factor,
ILLUSTRATIVE). Without a flag the scheduler uses one carrier per CPU core.
If it fails: the property is not passed to the JVM (check the `java` command line recorded by `start.sh`); if it is passed but pinning is not visible, increase the load or use JFR (item 21).
Result: ____________________

### 4.12 C-12 A cancelled statement (SQLSTATE 57014) maps to 504 through the handler

Claim: `ApiExceptionHandler` returns 504 `deadline_exceeded` for `QueryTimeoutException`, `TransactionTimedOutException` and, through the cause-chain check, any `DataAccessException` whose cause is a
`SQLException` with SQLState `57014` (item 7). No test or scenario exercises this path through the handler: `/lab/slow` catches the `SQLException` itself and `PoolExhaustionTest` covers connection timeouts only (pending test P-01).

Manual drill (reversible; uses only the application role, which may set its own role defaults):

```bash
bash scripts/start.sh --lab
bash scripts/db.sh psql -- -c "alter role phonerush_app set statement_timeout = '500ms'"
# restart so that the pool opens NEW sessions (the setting applies at connection start)
bash scripts/stop.sh && bash scripts/start.sh --lab
curl -s -i 'http://127.0.0.1:20201/lab/hold?ms=1500'
bash scripts/db.sh psql -- -c "alter role phonerush_app reset statement_timeout"
```

Expected (PREDICTED): HTTP 504 with `{"status":504,"error":"deadline_exceeded","message":"the operation timed out"}` after about 0.5 s; the application log contains either `statement or transaction timed out:
QueryTimeoutException` or `statement cancelled (57014)`, which tells you which branch fired (record it: it settles whether Spring 7's PostgreSQL translator maps 57014). The last command removes the setting; run it even if the check fails.
Also run: `curl -s -i 'http://127.0.0.1:20201/lab/slow?ms=3000&deadlineMs=300'` expecting 504 `deadline_exceeded` after about 0.3 s (this goes through `LabController`, not the handler).
If it fails: a 500 `internal_error` means the cause chain did not contain a 57014 `SQLException`; inspect the stack in the log and extend the handler.
Result: ____________________

### 4.13 C-13 A Hikari acquisition timeout maps to 503 `db_busy`

```bash
bash scripts/stop.sh && bash scripts/start.sh --lab --pool 2
curl -s 'http://127.0.0.1:20201/lab/hold?ms=3000' &
curl -s 'http://127.0.0.1:20201/lab/hold?ms=3000' &
sleep 0.5
curl -s -i 'http://127.0.0.1:20201/inventory/PHONE-001'
wait
```

Expected (PREDICTED): the third request waits about `connection-timeout` (1000 ms) and answers `503` with `{"status":503,"error":"db_busy","message":"the database is busy, retry shortly"}` and `Retry-After: 1`
(`/inventory` uses the read lane like `/products`, carts and `GET /reservations/{id}`; two holds occupy two of its 4 permits, so the request is admitted and then waits for a connection). The log shows `database connection unavailable:`
followed by the exception class (record it: `CannotGetJdbcConnectionException` is predicted). `PoolExhaustionTest` automates this with a 300 ms timeout.
If it fails: the exception class differs and falls to the generic 500; add it to `handleNoConnection`.
Result: ____________________

### 4.14 C-14 Test discovery count and `local.server.port`

```bash
grep -rhoE '@Test\b' src/test/java | wc -l
bash scripts/test.sh
```

Expected (PREDICTED): `118`, then Surefire `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, `maven_exit_status=0`. The per-class lines are PREDICTED as SchemaConstraintsTest 11, AtomicCheckoutTest 14,
UnsafeCheckoutTest 6, ExpiryTest 10, PhoneRushApiTest 23, AdminApiTest 8, AdminDisabledApiTest 3, PoolExhaustionTest 3, ReadLaneSheddingTest 3, DeadlineCancellationTest 5, SecureDefaultsTest 9, LabEndpointsTest 5,
AdmissionGateTest 10, RequestContextTest 8 (class order in the Maven output is not guaranteed). Six Spring contexts are PREDICTED (the shared default one plus five classes with their own properties, each closed
after its class); the count and start times are UNVERIFIED. `${local.server.port}` is used by the base class; if it does not resolve, use the Boot 4 replacement for the port property.
If it fails: a database connection error means the Compose database is not up or the password env is missing: the failure is loud by design (never a skip). Compile errors are the Boot 4 package or API differences of item 29.
Result: ____________________

### 4.15 C-15 `schema.sql` runs inside `currentSchema` and is idempotent

```bash
bash scripts/db.sh psql -- -At -c "select table_schema || '.' || table_name from information_schema.tables where table_schema in ('phonerush','baseline','phonerush_test') order by 1"
bash scripts/stop.sh && bash scripts/start.sh
bash scripts/db.sh invariants
```

Expected (PREDICTED): after a first start, the five tables (`carts`, `inventory`, `products`, `reservations`, `stock_events`) exist in `phonerush`, and in `phonerush_test` after the first test run, and in `baseline` after the first
`--baseline` start; a second start does not fail (every statement is `IF NOT EXISTS` or equivalent), and `db.sh invariants` prints `inv_stock_ok=true`, `total=3`, `available=3`, `reserved=0`, `confirmed=0`, `oversold=false`.
If it fails: a failure on the second start means the script is not idempotent; the partial indexes (`reservations_one_active_per_shopper`, `reservations_expiry`) are the usual suspects.
Result: ____________________

### 4.16 C-16 bash 3.2 compatibility

```bash
/bin/bash --version | head -1
for f in scripts/*.sh scenarios/*.sh db/init/*.sh; do /bin/bash -n "$f" && echo "syntax ok $f"; done
grep -nE 'declare -A|mapfile|readarray|\$\{[A-Za-z_]+(,,|\^\^)\}|&>>|coproc' scripts/*.sh scenarios/*.sh
```

Expected (PREDICTED): macOS `/bin/bash` prints `GNU bash, version 3.2.57(1)-release`; every file prints `syntax ok` (`bash -n` only parses, nothing runs); the grep for bash 4 constructs prints nothing. Empty arrays under `set -u`
and `local -n` are the classic 3.2 traps and are not caught by `-n`; the dynamic proof is running the scenarios (section 5). `db/init/10-roles-and-schemas.sh` runs inside the container under its own `sh`/`bash`, not macOS bash.
If it fails: replace the construct (the repository rule is bash 3.2 syntax).
Result: ____________________

### 4.17 C-17 Admin token and password exposure on the local machine

```bash
bash scripts/start.sh
ps eww -p "$(cat .run/phonerush.pid)" | grep -c 'PHONERUSH_ADMIN_TOKEN'
docker inspect phonerush-w02-db --format '{{range .Config.Env}}{{println .}}{{end}}' | sed 's/=.*/=<hidden>/'
ls -l .run/admin-token .run/db-app-password .run/db-admin-password
```

Expected (PREDICTED, local exposure by design): the first command prints `1` (macOS `ps eww` shows the environment of your own processes: a same-user attacker could read the token and the database password); the second prints the variable names
(`POSTGRES_PASSWORD`, `PHONERUSH_DB_PASSWORD`, ...) with values hidden by `sed`, proving that `docker inspect` exposes them (Compose environment is not a secret store, ADR-014); the files are mode `-rw-------`.
The commands print counts and names only: do not paste the real values anywhere. This is acceptable for a laptop lab and wrong for production ([12-SECURITY.md](12-SECURITY.md) section 7).
If it fails (the token is NOT visible): good news, record it; if a file is world-readable, the `umask 077` in `start.sh`/`lib.sh` did not apply (item 15).
Result: ____________________

### 4.18 C-18 Docker Desktop memory

```bash
docker info --format '{{.MemTotal}}'
docker stats --no-stream --format '{{.Name}} {{.MemUsage}}' phonerush-w02-db
```

Expected (PREDICTED/ESTIMATE): `MemTotal` of at least 3 GiB (3221225472) for the database next to a JDK and Maven; the container is limited to 512 MiB (`mem_limit: 512m`) and PostgreSQL with `shared_buffers` at its default
(128 MiB, UNVERIFIED) and `max_connections=100` is predicted to use roughly 150-300 MiB when idle, more under load (ESTIMATE; the connection budget is in [11-PERFORMANCE.md](11-PERFORMANCE.md) section 2).
If it fails: raise the Docker Desktop memory limit, or lower the pool sizes; an OOM-killed container shows `OOMKilled=true` in `docker inspect`.
Result: ____________________

### 4.19 C-19 Relaxed binding of `PHONERUSH_ADMIN_TOKEN`

```bash
bash scripts/start.sh
bash scripts/seed.sh --stock 3
curl -s -o /dev/null -w '%{http_code}\n' -X POST 'http://127.0.0.1:20201/admin/expire'
```

Expected (PREDICTED): `seed.sh` prints `seed_stock=3` and the JSON answer `{"sku":"PHONE-001","stock":3,"shoppers":10}` (it sends the token from `.run/admin-token` through curl's stdin configuration, never on a command line);
the unauthenticated `POST /admin/expire` prints `401` (`503` would mean the token did not bind and admin is disabled: the secure default).
If it fails: a `503 admin_disabled` after `start.sh` means `PHONERUSH_ADMIN_TOKEN` did not reach `phonerush.admin.token` (relaxed binding or `@Value` resolution); check `start.sh` and `AdminAuth`.
Result: ____________________

### 4.20 C-20 `jcmd` and `jfr` on `PATH` from the same JDK

```bash
command -v java jcmd jfr
java -version 2>&1 | head -1
jcmd -h 2>&1 | head -1
jfr --version
```

Expected (PREDICTED): three paths under the same JDK 21 directory, `java -version` mentioning 21, a usage line from `jcmd`, a version number from `jfr` (JDK 21 prints a numeric version). Different directories mean `jfr.sh` may read recordings with another
JDK's `jfr` than the one that wrote them. `thread-dump.sh` and `jfr.sh` need `jcmd` to attach to your own user's JVM (same user, no `sudo`).
If it fails: put the JDK 21 `bin` directory first on `PATH` for this shell only (never export `JAVA_HOME` globally, see [02-SETUP.md](02-SETUP.md)).
Result: ____________________

## 5. Ordered commands for the Mac

Run in this order; stop at the first BLOCKED check and fix it before continuing. Working directory is `week-02` (quote the path).

```bash
cd "$HOME/Downloads/senior -architect/senior-architect/week-02"   # adjust to where the folder was copied
```

| Step | Commands | Checks and notes |
|---|---|---|
| 0 | `uname -m`, `sw_vers`, `java -version`, `mvn -v`, `docker version`, `command -v curl openssl` | record hardware and versions in the results template |
| 1 | `env \| grep -E '^(PHONERUSH_\|SERVER_\|SPRING_)'` (should print nothing) | `test.sh` unsets these itself, but direct `_mvn.sh test` runs and the scripts do read the environment (items 19, 30) |
| 2 | toolchain: section 4.20 | C-20 |
| 3 | syntax: section 4.16 | C-16 |
| 4 | resolve: section 4.1 | C-01 |
| 5 | ports: section 4.8 | C-08 |
| 6 | `bash scripts/db-up.sh`, then sections 4.2, 4.3, 4.9, 4.18 | C-02, C-03, C-09, C-18 |
| 7 | `bash scripts/test.sh` | C-14 (compile errors surface here: C-01, item 29), C-15 for `phonerush_test` |
| 8 | `bash scripts/start.sh --lab`, then C-04, C-05, C-07, C-10, C-15, C-17, C-19 commands, `bash scripts/health.sh`, `bash scripts/stop.sh` | |
| 9 | `bash scripts/start.sh --lab --vthreads`, then C-06; `--carriers 2` then C-11 | |
| 10 | C-12 manual drill (`alter role ... statement_timeout`), always followed by the `reset` command | settles which exception class carries 57014 |
| 11 | C-13 (`--pool 2` with two `/lab/hold` calls) | |
| 12 | `bash scripts/run-scenario.sh S02-01` | cheapest; fixes the baseline of every later scenario |
| 13 | `bash scripts/run-scenario.sh S02-02` | |
| 14 | `bash scripts/run-scenario.sh S02-03` | two instances; the race is probabilistic (item 25) |
| 15 | `bash scripts/run-scenario.sh S02-04` | about 30 s of waiting (6 s TTL twice) |
| 16 | `bash scripts/run-scenario.sh S02-10` | needs `jcmd`? no; needs a running lab instance only |
| 17 | `bash scripts/run-scenario.sh S02-08` | headline claim now asserted (item 10) |
| 18 | `bash scripts/run-scenario.sh S02-06` | three phases |
| 19 | `bash scripts/run-scenario.sh S02-07` | two phases |
| 20 | `bash scripts/run-scenario.sh S02-05` | platform versus virtual threads |
| 21 | `bash scripts/run-scenario.sh S02-09` | needs `jcmd` and `jfr` (C-20); pinning is reported, not asserted (item 21) |
| 22 | `bash scripts/run-scenario.sh all` | full sequence, prints the PASS/FAIL table |
| 23 | `bash scripts/reset.sh --yes` | removes the containers, the data volume and `.run/` (token, passwords, JFR, dumps) |

Expected total time (ESTIMATE): 25-45 minutes after the first Maven and Docker image downloads; the first build and the image pull may take several minutes. Run only one scenario at a time: they share the ports and the database.

## 6. Pending tests and unexecuted scenarios

- Pending automated tests P-01 .. P-15 are specified in [10-TESTING.md](10-TESTING.md) section 10; none exists. They include the six named in item 30 (non-lab statement-timeout mapping = P-01, deadlock mapping = P-02,
  expiry worker scheduling = P-03, JSON body size = P-04, concurrent admin reset = P-05, shared-context connection count = P-06) and the gaps found while documenting (real-socket loopback bind = P-07, `--vthreads` effect = P-08, `LoadGenerator` = P-09, `FlashSaleClient` = P-10, read-lane shedding of `GET /reservations/{id}` = P-11, replay of an EXPIRED key = P-12 (item 24, 36),
  deadline versus a running checkout statement = P-13 (item 33), confirm of an EXPIRED reservation with a declined payment = P-14 (items 34, 36), work outside the admission lanes = P-15 (item 35).
- All ten scenarios are generated and NOT EXECUTED; their expectations are PREDICTIONS. Scenarios that compare configurations (S02-03, S02-05, S02-06, S02-07, S02-09) assert safety properties and report directions; they do not assert speed-ups.
- Comparison variants (atomic versus unsafe, platform versus virtual threads, bounded versus unbounded admission, pool sizes 2/5/10, `synchronized` versus `ReentrantLock`) are runnable but unmeasured; results go into the blank tables of
  [11-PERFORMANCE.md](11-PERFORMANCE.md), [09-SCENARIOS.md](09-SCENARIOS.md) and [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).
- Not applicable in Week 02: caches and stampede (Week 13), read replicas and sharding (Week 14), brokers (Weeks 11, 15), the full capacity model (Week 15, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)), Testcontainers (ADR-012), Flyway (ADR-016).

## 7. Results template (blank)

Environment:

| Field | Value |
|---|---|
| Date | |
| Machine (model, chip, cores, RAM) | |
| macOS version | |
| Docker Desktop version and memory limit | |
| `docker compose version` | |
| `java -version` | |
| `mvn -v` | |
| Spring Boot version resolved | |
| PostgreSQL server version (`select version()`) | |
| HikariCP version (from `dependency:tree`) | |
| `ulimit -n` | |
| bash used by scripts (`/bin/bash --version`) | |

Checks:

| ID | Status (PASS, FAIL, BLOCKED) | Observed (key lines) | Action taken |
|---|---|---|---|
| C-01 | | | |
| C-02 | | | |
| C-03 | | | |
| C-04 | | | |
| C-05 | | | |
| C-06 | | | |
| C-07 | | | |
| C-08 | | | |
| C-09 | | | |
| C-10 | | | |
| C-11 | | | |
| C-12 | | | |
| C-13 | | | |
| C-14 | | | |
| C-15 | | | |
| C-16 | | | |
| C-17 | | | |
| C-18 | | | |
| C-19 | | | |
| C-20 | | | |

Tests and scenarios (assertion counts were counted by reading the scripts; "per phase" scenarios repeat their block once per phase or per pool size):

| Item | Predicted | Observed | Status |
|---|---|---|---|
| Surefire total | `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0` | | |
| S02-01 | `scenario_result=PASS`, 18 assertions | | |
| S02-02 | PASS, 22 assertions | | |
| S02-03 | PASS, 14 assertions (the baseline race itself is reported as `baseline_race_observed`, not asserted) | | |
| S02-04 | PASS, 23 assertions (which side wins the race part is only reported) | | |
| S02-05 | PASS, 12 assertions per phase plus 1 conditional, two phases | | |
| S02-06 | PASS, 8 assertions per pool size, three pool sizes (24) | | |
| S02-07 | PASS, 11 assertions per phase plus up to 2 conditional, two phases | | |
| S02-08 | PASS, 15 assertions plus 1 conditional | | |
| S02-09 | PASS, 14 assertions (timing and pinning are reported, not asserted, item 21) | | |
| S02-10 | PASS, 14 assertions (the "still active after disconnect" observation is a soft check) | | |

Status transitions: `GENERATED / NOT EXECUTED` becomes `EXECUTED (partial)` when at least C-01 and C-14 pass, and `EXECUTED` only when every check and every scenario has a recorded result (PASS or an explained FAIL with a section 8 entry
updated to FIXED). A scenario PASS means the scripted assertions held on that run on that machine; it is not a performance claim.

## 8. Known defects and limitations

Found by reading the code, tests, scripts and scenarios critically; none was executed. Items 1-32 are the initial numbered list of the design brief, reproduced exactly (same numbers, same status); items 33-52 were added while documenting (33-36 on the coordinator's list, 37-52 found by the documentation pass).
Severity: High (a check or scenario is predicted to fail, or a secret is exposed), Medium (misleading result or a gap that can hide a defect), Low (minor). Status column: OPEN or FIXED.

FIXED here means only: "the current files were re-read and the fix is present; static, not executed". Nothing was compiled, tested or run, so a FIXED item is confirmed by reading and still needs the named check (or a test run) on the Mac before it can be called
verified. Items whose fix is partial stay OPEN and say what remains. Other documents cite items as "17 section 8 item N"; numbering is stable and new items are only appended at the end.

| # | Where | Summary | Severity | Fix or next step | Status |
|---|---|---|---|---|---|
| 1 | all repositories | `JdbcClient.param("name", <int>)` binds to the positional `param(Object, int sqlType)` overload (exact primitive match), mixing named and positional parameters; fixed by boxing every int argument with `Integer.valueOf` | High | boxed in every repository; confirmed only by C-14 (any repository test touching an int parameter) | FIXED |
| 2 | `AtomicCheckoutStrategy` | a concurrent retry with the same key that arrives when the last unit was just taken returned 409 `out_of_stock` instead of replaying; now re-reads the key after a failed decrement | Medium | re-read after `tryDecrement` returns false; test `sameKeySubmittedBySixThreadsOfTheSameShopper...` and S02-02 part C | FIXED |
| 3 | `ProductService`, `LabController` | a transaction timeout overrides `spring.jdbc.template.query-timeout` inside the transaction; read-only transaction timeout raised to 10 s so `holdMs` up to 5000 works; comments corrected | Medium | `setTimeout(10)` in both; `LabEndpointsTest` hold test; see also items 33 and 41 | FIXED |
| 4 | `ApiExceptionHandler` | malformed or unreadable JSON returned `request_error`; any framework 400 now returns `invalid_request` | Low | `handleExceptionInternal`; `PhoneRushApiTest` cart-body tests | FIXED |
| 5 | `ReservationController` | `GET /reservations/{id}` bypassed admission and deadline checks; now uses the read lane | Medium | read lane in the controller; no dedicated test (pending P-11) | FIXED |
| 6 | `StrategyConfig` | expiry `batch` and `interval-ms` were unvalidated (`LIMIT 0` or a hot loop); validated at startup | Low | validation in `StrategyConfig`; `SecureDefaultsTest` covers TTL only | FIXED |
| 7 | `ApiExceptionHandler` | SQLSTATE 57014 (cancelled statement) might not be translated to `QueryTimeoutException`, and lock failures became 500; cause-chain check for 57014 gives 504, `PessimisticLockingFailureException` gives 503 `db_busy` | Medium | handler branches exist; proof needs the C-12 drill and tests P-01, P-02 | FIXED |
| 8 | `lib.sh` | staleness check compared against `src/test` and resources and never marked the build current, so Maven re-ran on every tool call and delayed background load; restricted and `touch`ed, and scenarios build before the timed window | Medium | `is_stale`/`ensure_classes`; first scenario run on the Mac | FIXED |
| 9 | S02-01/02/03 | the first concurrent checkout burst ran on a cold JVM and could exceed the 500 ms lane wait; warm-up added and `start.sh --checkout-max-wait-ms` introduced | Medium | `warm_up` and `--checkout-max-wait-ms 5000` in the three scenarios | FIXED |
| 10 | S02-08 | the headline claim (pool saturation, `db_busy`) was only printed, never asserted; now asserted | Medium | `SATURATION_COUNT` assertion | FIXED |
| 11 | `lib.sh`, `db.sh`, `db-up.sh` | `docker compose exec -e PGPASSWORD` may not resolve the value from the host; psql now runs through `sh -c` using the password variable already in the container | High | `dc_exec_psql`; C-09 | FIXED |
| 12 | scenarios | cleanup traps ran outside the `tee` group and killed nothing; traps moved inside the group | Medium | traps inside the group; interrupt a scenario with Ctrl-C and confirm `bash scripts/health.sh` shows the app stopped | FIXED |
| 13 | `reset.sh` | `.run` was deleted even when `docker compose down -v` failed; now aborts first | Medium | `if ! dc down -v` branch exits 1 | FIXED |
| 14 | `db/init/10-roles-and-schemas.sh` | the cleartext app password appears in the `CREATE ROLE` statement text and could be logged; statement logging disabled for the session | High | `SET log_statement`, `log_min_duration_statement`, `log_min_error_statement`, `pg_stat_statements.track`; C-03 last command | FIXED |
| 15 | `lib.sh`, `thread-dump.sh` | `.run` created with the user's umask; `app_pid` trusted a reused PID; builds used `-DskipTests`; thread dump accepted any PID; all four tightened | Medium | `umask 077`, process-name check in `app_pid`, `-Dmaven.test.skip=true`, PID check (see item 23 for `--any-pid`) | FIXED |
| 16 | `application.properties` | JSON request bodies are not size-capped (only form posts are); loopback only, but unbounded buffering is possible | Low | add a servlet filter or a Tomcat `maxSwallowSize`/content-length check; pending test P-04 | OPEN |
| 17 | `AdminController`, `LabController` | no rate limit on admin token guesses; lab endpoints have no token (lab flag plus loopback only); a lab request can hold a Tomcat thread for up to 5 s | Low | acceptable for a loopback lab; production adaptation in [12-SECURITY.md](12-SECURITY.md) section 12 | OPEN |
| 18 | `ExpiryService`, `AtomicCheckoutStrategy` | possible lock-order deadlock between the expiry sweep (reservation row, then inventory row) and a re-checkout by the same shopper (inventory row, then the unique index); PostgreSQL aborts one side after about 1 s; mapped to 503 retry, not prevented | Medium | consistent lock order (inventory first) or `SELECT ... FOR UPDATE` ordering; pending test P-02; runbook RB-07 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) | OPEN |
| 19 | `lib.sh`, `start.sh` | `.env` defaults (`PHONERUSH_POOL_SIZE`, `..._TTL_SECONDS`, ...) leak into scenarios that do not pass the flag; `start.sh` prints the effective values and their source | Low | delete `.env` before scenario runs or read the printed source lines | OPEN |
| 20 | S02-05..S02-08 | fixed sleep offsets from the background load start can fall outside the load window on a slow machine (reduced by polling where simple) | Low | lengthen `--duration` or poll `/admin/stats`; rerun | OPEN |
| 21 | S02-09 | pinning evidence (slower, JFR event) is reported, not asserted, so the scenario can pass without showing pinning | Medium | read `virtual_thread_pinned_events` and the timing lines yourself; consider asserting the event count above 0 once C-06 passes | OPEN |
| 22 | scenarios | the `{ ... } 2>&1 \| tee ... \|\| status=$?` pattern disables `set -e` inside the group; explicit guards compensate | Low | keep the explicit `\|\| { echo ...; exit 1; }` guards when editing | OPEN |
| 23 | `thread-dump.sh` | `--any-pid` dumps threads of an unrelated JVM and may expose its data | Low | only use it on your own JVM; refusal is the default | OPEN |
| 24 | `AtomicCheckoutStrategy` | replaying a key whose reservation has since EXPIRED returns 200 with `replayed:true` and status EXPIRED (documented design choice, ADR-004) | Low | clients must read `status`; a new key is required to reserve again; pending test P-12 | OPEN |
| 25 | `UnsafeCheckoutStrategy` | the baseline race is probabilistic without the gap; a double decrement on a duplicate key appears only for some interleavings | Low | `--gap-ms` widens the window; deterministic proof is `UnsafeCheckoutTest` (barriers) | OPEN |
| 26 | `ExpiryWorker` | the worker takes pool connections outside the admission lanes | Low | batch of 50 and interval of 1000 ms bound it; visible at pool 1 or 2 | OPEN |
| 27 | `ClockConfig` | the injected application clock trades exactness for testability; replicas with skewed clocks disagree about expiry (ADR-006) | Low | single clock source or database `now()` in production | OPEN |
| 28 | `application.properties`, `start.sh` | `minimum-idle=10` above `maximum-pool-size` (for `--pool 2`) relies on Hikari capping minimum idle; `start.sh --pool` sets both | Low | set both properties together; see item 39 for the upper bound | OPEN |
| 29 | whole project | Spring Boot 4.0.0, Spring Framework 7, Jackson 3, JUnit 6, Hikari 7, `JdbcClient` overloads, actuator metric names and `ResponseEntityExceptionHandler` signatures are UNVERIFIED (checks C-01, C-04, C-05, C-12, C-13, C-14) | High | C-01 first; any compile error is fixed in the named file | OPEN |
| 30 | tests | tests were never compiled or run; pending tests: non-lab statement timeout mapping (57014), deadlock mapping, expiry worker scheduling, JSON body size, concurrent admin reset, shared-context connection count | Medium | P-01 .. P-06 in [10-TESTING.md](10-TESTING.md) section 10 | OPEN |
| 31 | scope | one SKU and one cart line per shopper; cart quantity 1 or 2; no payments table; no outbox, no notifications (later weeks) | Low | by design; evolution path in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) | OPEN |
| 32 | `compose.yaml`, init script | a failed init leaves a non-empty data volume that skips the init scripts on the next start; remedy is `reset.sh --yes` | Low | `bash scripts/reset.sh --yes`, then `db-up.sh` | OPEN |
| 33 | `AtomicCheckoutStrategy`, `ExpiryService`, `CheckoutService` (ADR-011) | deadline gap: `X-Deadline-Ms` only governs the entry check (`RequestContext.requireTime`) and the admission wait; after admission `AtomicCheckoutStrategy` and `ExpiryService` run under a fixed 5 s transaction timeout and neither calls `requireTime` again, so a shorter caller deadline does not cancel a running checkout statement | Medium | pass the remaining time into the transaction timeout (`min(5 s, remaining)`) or check `requireTime` between steps; pending test P-13; see also item 41 | OPEN |
| 34 | `ConfirmService.doConfirm` (ADR-015) | `SimulatedPayment.authorise` runs after `findById`, which checks existence but not status, so a simulated decline (402) wins over 409 for an already EXPIRED reservation, and a real provider would be charged for an expired reservation (authorised-but-expired payment hazard; the guarded UPDATE then refuses the confirm, so the charge would need a compensation) | Medium | check status and `expires_at` before authorising, and design refund or void compensation for the authorised-but-expired case (later weeks); pending test P-14 | OPEN |
| 35 | admin endpoints (except the stats read), `ExpiryWorker`, `/lab/pin`, `/lab/nopin`, `/lab/context` (ADR-010) | these use pool connections or request threads outside the admission lanes (`/admin/expire`, `/admin/fixture/reset` and the worker take connections; the three lab endpoints take threads), so the lanes do not protect the pool or the thread pool from them; extends items 17, 26 and 40 | Low | acceptable for a token-protected loopback lab; production puts admin work on its own lane and pool; pending test P-15 | OPEN |
| 36 | tests and scenarios | no automated test or scenario replays a key whose reservation has EXPIRED (item 24), nor covers the authorised-but-expired payment hazard (item 34) | Medium | pending tests P-12 and P-14 in [10-TESTING.md](10-TESTING.md) section 10 | OPEN |
| 37 | `scripts/reset.sh.x` | stray copy of `reset.sh` (differs only in the usage `sed` range) left in `scripts/`; it is not referenced by anything and would ship in the ZIP | Low | delete it (not done here: generation files are not edited by the documentation pass) | OPEN |
| 38 | `scenarios/S02-09.sh` lines 9 and 30 | two stray header fragments ("free. Runtime about 1 minute." and "sensitive data: delete .run/ with bash scripts/reset.sh --yes") interrupt the header comment; harmless to execution (they are comments) but they garble `docs/09-SCENARIOS.md` extraction of the header | Low | rewrite the two comment lines | OPEN |
| 39 | `scripts/start.sh` (`--pool` range 1..100), `compose.yaml` (`max_connections=100`) | `--pool 100` is accepted but PostgreSQL reserves slots for superusers (default `superuser_reserved_connections=3`, UNVERIFIED), so only about 97 are usable by the application role; the test run opens up to 20 pooled connections (two pools of 10) and `db.sh` psql sessions add more; a large pool therefore fails with "too many clients" or "remaining connection slots are reserved" | Medium | cap `--pool` at 50 or document the arithmetic ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 2); never run tests and a large pool together | OPEN |
| 40 | `ApiExceptionHandler.java` lines 43-49 | `CannotGetJdbcConnectionException`, `CannotCreateTransactionException` and `DataAccessResourceFailureException` all return 503 `db_busy`, so a STOPPED or unreachable database looks the same to a client as a saturated pool; only the log line `database connection unavailable: <class>` and `/actuator/health` tell them apart | Low | distinguish by cause (connection refused versus acquisition timeout) or add a `db_unavailable` code; runbook RB-02 | OPEN |
| 41 | `AtomicCheckoutStrategy.java` line 55, `ExpiryService.java` line 40 | the 5 s transaction timeout becomes the effective statement timeout inside checkout and expiry transactions (same mechanism as item 3), so the 2 s `spring.jdbc.template.query-timeout` does not bound them; worst-case checkout latency is predicted as admission wait (500 ms) + connection timeout (1000 ms) + up to 5 s of statement time, and the brief text "a statement exceeding the configured timeout gets 504" describes the non-transaction path only (UNVERIFIED, C-07, C-12) | Medium | document in [07-CONFIGURATION.md](07-CONFIGURATION.md); production sets `statement_timeout` and `lock_timeout` per role as a backstop | OPEN |
| 42 | `application.properties` (`server.tomcat.threads.max=200`), `start.sh --tomcat-threads` | with `--vthreads` Tomcat serves requests on virtual threads and the platform thread limit does not apply (UNVERIFIED for Boot 4); S02-05 therefore cannot test a Tomcat-thread bottleneck in its virtual phase, and with 50 users and 200 platform threads the thread limit is never reached in the platform phase either | Low | state this next to the S02-05 results; use `--tomcat-threads 4` as an extra experiment (E-04 in [11-PERFORMANCE.md](11-PERFORMANCE.md)) | OPEN |
| 43 | `SecureDefaultsTest.java` line 92 | `theServerIsBoundToTheLoopbackAddress` asserts the property value `server.address` only, not the address the socket is really bound to | Low | pending test P-07 (read the connector's bound address or connect from a non-loopback interface); manual proof in [12-SECURITY.md](12-SECURITY.md) section 13 | OPEN |
| 44 | `LabController` `pin` and `nopin` | the two endpoints bypass the admission lanes and ignore the request deadline, so they cannot be shed and each holds a request thread for up to 5 s (extends items 17 and 35); this is deliberate for S02-09 but means `--unbounded` changes nothing for them | Low | none in the lab; production never ships these endpoints | OPEN |
| 45 | `application.properties` | `server.tomcat.mbeanregistry.enabled` is not set, so Tomcat thread metrics (`tomcat.threads.*`) are not predicted to exist; the diagnostics use `/admin/stats`, `jcmd Thread.print` and `thread-dump.sh` instead | Low | set the property for a metrics experiment; update the runbooks if the names appear | OPEN |
| 46 | `lab/LoadGenerator.java` | the closed model measures latency from the actual send time (only the open model uses the intended send time), and timeouts and connection errors are excluded from the percentiles (the output flags `percentiles_optimistic=true` and `latency_samples_discarded`); percentiles under overload are therefore optimistic | Low | read `timeouts`, `connection_errors`, `dropped` next to every percentile; use `--rate` for overload shape | OPEN |
| 47 | `AbstractPhoneRushTest` | all classes share the schema `phonerush_test` and call `fixture.reset(3)` before each test; tests must run sequentially (no parallel Surefire or JUnit), and nothing prevents a second process from using the same schema at the same time | Low | pending test P-06 for the connection count; do not run `test.sh` while a scenario runs | OPEN |
| 48 | `db/init/10-roles-and-schemas.sh` | `GRANT pg_monitor TO phonerush_app` lets the application role read the SQL text of every session on the database (needed by `db.sh activity`); a deliberate least-privilege trade-off for the lab | Medium | production: a separate monitoring role ([12-SECURITY.md](12-SECURITY.md) section 10) | OPEN |
| 49 | `compose.yaml`, `start.sh` | the database passwords and the admin token are visible to the same OS user through `docker inspect` and `ps eww` (container and process environment); the design brief requires saying so (ADR-014, check C-17) | Medium | acceptable for a laptop lab; production uses a secret store and short-lived credentials | OPEN |
| 50 | `AdminController.stats` | `virtualThreads` is `Thread.currentThread().isVirtual()` of the serving request thread, not the configuration property, so it is only meaningful for requests Tomcat serves itself (true here) | Low | none; documented in [09-SCENARIOS.md](09-SCENARIOS.md) S02-05 and S02-09 | OPEN |
| 51 | `scripts/start.sh` | the JVM inherits every exported `PHONERUSH_*`, `SPRING_*` and `SERVER_*` variable that no flag overrides (for example `PHONERUSH_LAB_ENABLED=true`, which makes `/lab/*`, `unsafe` and `unbounded` possible without `--lab`); `test.sh` scrubs them, `start.sh` does not, and the `effective ...` lines cover only four tunables | Medium | `unset` such variables before `start.sh`; a fix would scrub like `test.sh` or print the inherited names; local observation O-36 in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section 13 | OPEN |
| 52 | various (minor) | package cycles through `ApiException` and `RequestContext` living in `api` (O-34); confirm uses the checkout lane so confirms can take checkout permits (O-35); lab 503 without `Retry-After` and the baseline code `interrupted` outside the documented list (O-37); `FlashSaleClient` SKU pattern broader than `Ids.sku` (O-38); helpers in main used only by tests (O-39); `pg_stat_statements` must be written `public.pg_stat_statements` in ad-hoc queries (O-40, UNVERIFIED) | Low | details and fixes in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section 13 (O-34 .. O-40) | OPEN |

Count: 52 items; 15 FIXED (1-15, all "static, not executed") and 37 OPEN; predicted High items: 1, 11, 14 (FIXED in code, unverified until C-14, C-09, C-03 run) and 29 (OPEN, decided by C-01).
Documentation-versus-code differences found while writing (not defects): the design brief package map lists `AdmissionRejected`, but no such file exists (rejection is an `ApiException` 503 `admission_rejected`); the brief's
`spring.sql.init` path is `src/main/resources/db/schema.sql`; `FlashSaleClient` and `LittleLaw` take the options listed in their Javadoc (`LittleLaw` also accepts `--concurrency`).

## 9. Sign-off

When the checks have been run: update the Result lines in section 4, the tables in section 7, the Status column of section 8, the status line of [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) and the root
[../../00-foundation/SCENARIO_COVERAGE.md](../../00-foundation/SCENARIO_COVERAGE.md). Keep the original predictions next to the observations; a prediction that was wrong is a lesson, not an embarrassment.
