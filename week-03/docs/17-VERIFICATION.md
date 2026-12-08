# 17 - Verification

Status: **GENERATED / NOT EXECUTED.** Week 03 (PocketBank) was generated on a text-only machine. Nothing was compiled, tested, started or
measured: no Maven resolution, no JVM, no Docker, no PostgreSQL, no MongoDB, no script, no scenario. Every expected value in this document is a
PREDICTION. The result columns are blank on purpose and must be filled on the personal Mac. A status only changes to EXECUTED when evidence
(command output) is recorded in section 7. The whole MongoDB variant (container, keyfile, replica-set initialisation, driver, transactions, engine,
scenario S03-12, checks C-13 and C-14) is UNVERIFIED in addition.

Review-round note: an independent static review round changed code, scripts and scenarios after the design brief was written (items 25-49 of
section 8). Those items are marked FIXED "static, not executed": the fix was confirmed by re-reading the current files; nothing was compiled or
run, and every FIXED item still needs the check named in its row before it counts as verified.

This document is cited by the other Week 03 documents: section 4 holds the checks C-01 .. C-20; section 8 holds the numbered known defects and
limitations (other documents cite "17 section 8 item N"). Related: [10-TESTING.md](10-TESTING.md), [09-SCENARIOS.md](09-SCENARIOS.md),
[02-SETUP.md](02-SETUP.md), [08-RUNBOOK.md](08-RUNBOOK.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md),
[11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md),
[../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) (it holds the repository-wide verification order).

Conventions: commands run from `week-03` unless stated; paths with spaces must be quoted (the parent folder is named `senior -architect`);
labels are PREDICTED, ILLUSTRATIVE, ESTIMATE, UNVERIFIED; "verify on the Mac" means the statement depends on macOS, Docker Desktop, PostgreSQL or
MongoDB behaviour, JDK output formats or Spring Boot 4 / Spring Framework 7 / Hibernate 7 / Jackson 3 behaviour. No command below puts a secret on a
command line: the database passwords, the Mongo root password, the keyfile content and the admin token live in `.run/` and travel through environment
variables or stdin only. Where a command touches the process or container environment, it prints variable NAMES only, never values.

## 1. What this document is for

1. It lists exactly what was generated (section 2) so a missing or extra file is visible.
2. It separates what was established by reading (consistency of code, tests, scripts and scenarios) from what only execution can confirm (section 3),
   and keeps a log of the static reviews done (section 3.1).
3. It defines twenty executable checks, each with a command, an expected result and a blank results line (section 4).
4. It gives the order in which to run everything on the Mac (section 5).
5. It lists pending tests and unexecuted scenarios (section 6) and gives blank results tables (section 7).
6. It records defects found by reading the code critically and limitations that cannot be removed in a lab (section 8).

## 2. Generation checklist (what exists, by reading)

Counts come from listing the folder and from counting annotations by reading; confirm with the commands (all PREDICTED until run).

| Area | Expected content | Count | Command to confirm on the Mac |
|---|---|---|---|
| Build | `pom.xml` (Spring Boot parent 4.0.0, Java 21; starters webmvc, jdbc, data-jpa, actuator, test; PostgreSQL driver; `mongodb-driver-sync`) | 1 | `grep -c '<artifactId>spring-boot-starter' pom.xml` (count depends on the file; read the list instead of trusting a number) |
| Configuration | `src/main/resources/application.properties`, `src/main/resources/db/schema.sql`, `src/main/resources/db/lab/plan-lab.sql`, `env.example`, `.gitignore`, `.gitattributes` | 6 | `ls src/main/resources src/main/resources/db src/main/resources/db/lab env.example .gitignore .gitattributes` |
| Infrastructure | `compose.yaml`, `db/init/10-roles-and-schemas.sh`, `db/mongo/init-replset.sh`, `db/mongo/init-replset.js` | 4 | `ls compose.yaml db/init db/mongo` |
| Main sources | `src/main/java/com/senior/pocketbank/**` (root 1, admin 2, api 10, config 3, domain 17, engine/jdbc 5, engine/jpa 4, engine/mongo 6, lab 5, port 3, service 5) | 61 `.java` files | `find src/main/java -name '*.java' \| wc -l` PREDICTED 61 |
| Tests | 16 test classes (14 declare tests, `JdbcTransferContractTest` and `JpaTransferContractTest` declare none) + 6 support classes | 22 files, 161 declared `@Test` | `grep -rhoE '@Test\b' src/test/java \| wc -l` PREDICTED 161 (see the trap below) |
| Scripts | `lib.sh`, `_mvn.sh`, `db-up.sh`, `db.sh`, `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `seed-plan-lab.sh`, `test.sh`, `run-scenario.sh`, `load.sh`, `thread-dump.sh`, `jfr.sh`, `reset.sh` | 15 | `ls scripts \| wc -l` PREDICTED 15 |
| Scenarios | `S03-01.sh` .. `S03-12.sh` | 12 | `ls scenarios/S03-*.sh \| wc -l` PREDICTED 12 |
| Documents | `README.md`, `docs/01` .. `docs/22` (plus listings `06a`, `06b`, `06c`), `docs/adr/README.md`, `ADR-001` .. `ADR-016` | 1 + 22 + 3 + 17 | see the loop below |
| Coverage | `SCENARIO_COVERAGE.md`, `GENERATION_BRIEF.md` | 2 | `ls SCENARIO_COVERAGE.md GENERATION_BRIEF.md` |
| Maven Wrapper | NOT generated (binary wrapper files are never fabricated); `scripts/_mvn.sh` uses `./mvnw` if you generate one, else `mvn` | 0 | see [02-SETUP.md](02-SETUP.md) |

The `@Test` count trap: `@TestConfiguration` (and comments that mention `@Test`) also start with the text `@Test`, so a plain `grep -o '@Test'` can
print more than 161. The pattern `@Test\b` does not match `@TestConfiguration` because the next character is a word character, but it still counts
comment mentions: count by reading. By reading: 161 declared methods in 14 classes (SchemaConstraintsTest 16, TransferContractTest 43,
MongoTransferContractTest 1, UnsafeAndIsolationTest 13, DeadlockAndRetryTest 10, RetryExhaustionTest 3, ReconciliationTest 8, AdminApiTest 12,
AdminDisabledApiTest 4, SecureDefaultsTest 9, LabEndpointsTest 9, ApiErrorShapeTest 9, RetryPolicyTest 10, SqlStatesTest 14).

Confirm that all 22 numbered documents, the three listings and the 17 ADR files exist:

```bash
# working directory: week-03
for n in 01-REQUIREMENTS 02-SETUP 03-ARCHITECTURE 04-CONCEPTS 05-NOTES 06-CODE-WALKTHROUGH 06a-SOURCE-LISTING-MAIN \
         06b-SOURCE-LISTING-TEST 06c-SOURCE-LISTING-SCRIPTS 07-CONFIGURATION 08-RUNBOOK 09-SCENARIOS 10-TESTING 11-PERFORMANCE \
         12-SECURITY 13-QUESTIONS 14-CLOUD-MAPPING 15-LEADERSHIP 16-DAILY-LESSONS 17-VERIFICATION 18-TECHNOLOGY-COMPARISONS \
         19-CAPACITY-PLANNING 20-INCIDENTS-AND-RCA 21-MIGRATION-AND-EVOLUTION 22-DECISION-DEFENSE; do
  if [ -f "docs/$n.md" ]; then echo "ok   docs/$n.md"; else echo "MISSING docs/$n.md"; fi
done
for n in README \
         ADR-001-java-21-and-boot-4-with-spring-mvc ADR-002-real-postgresql-not-h2 ADR-003-money-as-integer-minor-units \
         ADR-004-immutable-ledger-with-balance-projection ADR-005-conditional-update-and-ordered-locks-by-default \
         ADR-006-optimistic-versus-pessimistic-locking ADR-007-isolation-level-and-retry ADR-008-deadlock-avoidance-and-bounded-retry \
         ADR-009-idempotency-key-with-unique-constraint ADR-010-jdbc-primary-jpa-comparison-variant \
         ADR-011-mongodb-replica-set-transfer-variant ADR-012-reconciliation-as-a-first-class-audit \
         ADR-013-compose-postgresql-with-tests-against-it ADR-014-loopback-token-admin-and-lab-endpoints \
         ADR-015-per-run-random-credentials ADR-016-schema-sql-initialisation-vs-flyway; do
  if [ -f "docs/adr/$n.md" ]; then echo "ok   docs/adr/$n.md"; else echo "MISSING docs/adr/$n.md"; fi
done
```

Every `.sh` file must also be syntactically valid for macOS `bash` 3.2 (check C-16) and the scripts must be invoked as `bash scripts/x.sh`
(no executable bit is assumed after a ZIP or Windows checkout). Never leave a stray backup or copy (`*.x`, `*.bak`, `*.orig`) in the tree (item 2):

```bash
# working directory: week-03
find . -name '*.x' -o -name '*.bak' -o -name '*.orig' | head
# expected (PREDICTED): no output
```

## 3. What reading can and cannot establish

| Established by reading (still to be confirmed by execution) | Needs execution (checks in section 4) |
|---|---|
| the logic of every class, script and scenario; the assertions of every test and scenario; the predicted counts (161 declared tests, 203 or 247 executions, 231 fixed scenario assertions) | whether the project compiles against Spring Boot 4.0.0 / Spring 7 / Hibernate 7 / Jackson 3 (C-01, C-04, C-05, C-12), whether the tests run and pass (C-15) |
| the SQL of the three transfer strategies, the conditional UPDATE, the ordered `FOR UPDATE`, the version predicate, the append-only trigger and the constraints in `schema.sql` | whether PostgreSQL 16 behaves as predicted: row locking, `READ COMMITTED` re-evaluation, SQLSTATE 40001, 40P01, 55P03, 57014, the deadlock detector at 500 ms (C-06, C-07, C-20, item 54) |
| the retry arithmetic (max 5 attempts, full jitter 10..200 ms), the error mapping in `ApiExceptionHandler`, the idempotency flow | whether Spring 7 and Hibernate 7 translate the SQLSTATEs the way the cause-chain fallback assumes (C-06, C-12, items 22, 58, 59) |
| the security controls present in code, compose and the init script (loopback, constant-time token compare, lab flag, request-id validation, parameter binding) | whether secrets are really absent from the logs, the process list and the container environment beyond what is documented (C-03, C-17) |
| the arithmetic of the predictions (Little's Law, hot-account ceiling, connection budget) | all measurements: throughput, p50/p95/p99, pool metrics, retry counters, plan timings ([11-PERFORMANCE.md](11-PERFORMANCE.md)) |
| script syntax by eye | bash 3.2 compatibility, macOS tool behaviour, `docker compose exec` quoting (C-09, C-16) |
| the Mongo engine logic (`ClientSession` transaction, snapshot read concern, majority write concern, ledger id counter) | EVERYTHING that touches MongoDB: image, keyfile, replica-set initiation, driver version, transaction behaviour (C-13, C-14, items 16, 17, 51-53) |

### 3.1 Static-review log

| Round | What was reviewed | Result |
|---|---|---|
| R0 generation | the design brief and the coordinator files (domain, port) were written first, then code, tests, scripts, scenarios | brief section 9 items 1-24 recorded in advance: items 1-10 pitfalls from Weeks 01 and 02 avoided by construction, 11-24 known limitations |
| R1 independent review | code, tests, scripts, scenarios and compose read critically by a reviewer who did not write them | items 25-49 found and FIXED by reading (idempotency race with exactly-enough funds, missing existence check in JPA and Mongo, key-prefix length, `/lab/**` answered 405 with lab off, empty-parameter defaults, `amountMinor` coercion, authentication before parameter binding, case-sensitive persistence condition, `SecureDefaultsTest` property precedence, `run-scenario.sh all`, `reconcile_ok` ambiguity, `restart_app` inside `if`, Mongo password on argv, probe shutdown and lock order, Mongo timeouts mapped to 500, `Cli` echoing text after `--`, contract tests requiring 201 against a pool of 10); items 50-64 recorded as OPEN |
| R2 recount by the verification author | every `@Test` was counted by reading (161 declared; 117 in non-contract classes; the abstract contract class has 43), every scenario header was compared with the assertion lines of its body | the counts of the brief agree with the files (no difference); assertion counts per scenario agree with the headers: 25, 11, 16, 15, 25, 17 (+2..11 conditional), 20, 10, 8 (+1 soft), 17, 45, 22 |
| R2 documentation pass | `application.properties`, scripts, scenarios, tests and main code read while writing documents 09, 10, 11, 12, 17, 20 | items 72-79 added at the end of section 8 (all OPEN); items 65-71 came from the ADR author and the S03-04 change and are also in the brief |

## 4. Checks C-01 .. C-20

Fill the "Result" line after running each check. Mark PASS, FAIL or BLOCKED and paste the key output lines (never a password, never the token,
never a whole JFR or heap file). A FAIL is useful: the "If it fails" line says what to change. Several checks need a running instance:

```bash
# working directory: week-03
bash scripts/start.sh --lab        # database container first (db-up.sh is called by start.sh), then the app on 20301
bash scripts/health.sh             # health=UP expected
bash scripts/stop.sh               # when finished; the database container keeps running
```

Summary table (results blank):

| ID | Claim (UNVERIFIED until run) | Depends on | Result | Date | Evidence reference |
|---|---|---|---|---|---|
| C-01 | Boot 4.0.0 with `spring-boot-starter-webmvc`, `-jdbc`, `-data-jpa` (Hibernate 7), `-actuator` and `mongodb-driver-sync` resolve and start | Maven Central | | | |
| C-02 | the `postgres:16` image has an ARM64 variant and starts healthy | Docker Desktop, Docker Hub | | | |
| C-03 | the init script creates the roles and the two schemas without leaking the password | PostgreSQL 16 image | | | |
| C-04 | JSON output shapes are compact and `long` money is a JSON number (Jackson 3) | Boot 4 Jackson 3 | | | |
| C-05 | isolation levels reach PostgreSQL (`JdbcTransactionManager` / `JpaTransactionManager` with `HibernateJpaDialect`) | Spring 7, Hibernate 7, PostgreSQL | | | |
| C-06 | SQLSTATE 40001 and 40P01 are translated (`CannotSerializeTransactionException`, `DeadlockLoserDataAccessException` or the cause-chain fallback) | Spring 7, pgjdbc | | | |
| C-07 | `deadlock_timeout=500ms` is honoured and a controlled deadlock is detected | PostgreSQL 16, compose | | | |
| C-08 | ports 20301-20303 are free; Compose project name `pocketbank-w03` | macOS, Docker | | | |
| C-09 | `docker compose exec` psql works with the password taken from the container environment | Docker Compose v2 | | | |
| C-10 | `EXPLAIN (ANALYZE, BUFFERS)` output and planner choice (Seq Scan versus Index Scan) | PostgreSQL 16 | | | |
| C-11 | the append-only trigger rejects UPDATE and DELETE (and does not block TRUNCATE) | PostgreSQL 16 | | | |
| C-12 | Hibernate `@Version` and `PESSIMISTIC_WRITE` SQL; native `UPDATE ... RETURNING` through `getResultList()` | Hibernate 7 | | | |
| C-13 | `mongo:7` ARM64 image and one-node replica set with keyfile and authentication (UNVERIFIED) | Docker Desktop, Docker Hub | | | |
| C-14 | `mongodb-driver-sync` version managed by the Boot BOM and transactions work (UNVERIFIED) | Boot 4 BOM, MongoDB 7 | | | |
| C-15 | `local.server.port` resolves and Surefire discovers the predicted number of tests | Boot 4 test, Surefire | | | |
| C-16 | all scripts parse and run under macOS bash 3.2 | `/bin/bash` | | | |
| C-17 | `ps eww` and `docker inspect` expose the secrets to the same OS user (local exposure, names only printed) | macOS, Docker | | | |
| C-18 | Docker Desktop memory is enough for two database containers | Docker Desktop | | | |
| C-19 | relaxed binding of the admin token and of the datasource and `POCKETBANK_*` variables | Boot 4 | | | |
| C-20 | `lock_timeout` and `statement_timeout` via `connection-init-sql` and their SQLSTATE mapping (55P03, 57014) | Hikari, PostgreSQL, Spring 7 | | | |

### 4.1 C-01 Boot 4.0.0 with its starters and the MongoDB driver resolve and start

Claim: `spring-boot-starter-parent:4.0.0` exists and the artifacts `spring-boot-starter-webmvc`, `spring-boot-starter-jdbc`, `spring-boot-starter-data-jpa`
(Hibernate 7), `spring-boot-starter-actuator`, `spring-boot-starter-test`, `org.postgresql:postgresql` and `org.mongodb:mongodb-driver-sync` resolve (the `webmvc`
starter name is a Boot 4 naming assumption; item 22). Needs internet access once.

```bash
# working directory: week-03
bash scripts/_mvn.sh -q dependency:resolve
bash scripts/_mvn.sh dependency:tree | grep -E 'spring-boot-starter-(webmvc|jdbc|data-jpa|actuator|test)|org.postgresql:postgresql|mongodb-driver-sync|HikariCP|hibernate-core'
```

Expected (PREDICTED): no error; the tree lists the five starters at `4.0.0`, `org.postgresql:postgresql` at runtime scope, `org.mongodb:mongodb-driver-sync`, HikariCP as a
transitive dependency of the JDBC starter and `org.hibernate.orm:hibernate-core` (major versions 7 for Hibernate and 7 for HikariCP are UNVERIFIED assumptions).
If it fails: "Could not find artifact" or "Non-resolvable parent POM": the release or an artifact name differs; change the version or the artifact id in `pom.xml`.
This is the first thing that can block everything else. Verify on the Mac.
Result: ____________________

### 4.2 C-02 The `postgres:16` image has an ARM64 variant and starts healthy

```bash
# working directory: week-03
docker manifest inspect postgres:16 | grep -E '"architecture"'
bash scripts/db-up.sh
docker inspect --format '{{.State.Health.Status}}' pocketbank-w03-db
docker ps --filter name=pocketbank-w03 --format '{{.Names}} {{.Status}} {{.Ports}}'
```

Expected (PREDICTED): the manifest list includes `"architecture": "arm64"`; `db-up.sh` generates `.run/db-admin-password` and `.run/db-app-password` (mode 600, never printed) and waits for health;
the health status is `healthy`; the port column shows `127.0.0.1:20302->5432/tcp` and nothing on `0.0.0.0`.
If it fails: on an Intel Mac or a different architecture the image still works under its own variant; if Docker cannot pull, check the network and Docker Desktop login. Verify on the Mac.
Result: ____________________

### 4.3 C-03 The init script creates the roles and the schemas without leaking the password

```bash
# working directory: week-03
bash scripts/db.sh psql -- -c '\dn'
bash scripts/db.sh psql -- -c "select rolname, rolsuper from pg_roles where rolname like 'pocketbank%' order by 1"
bash scripts/db.sh psql -- -c "select pg_has_role('pocketbank_app', 'pg_monitor', 'member')"
docker logs pocketbank-w03-db 2>&1 | grep -ci 'create role'
```

Expected (PREDICTED): schemas `pocketbank` and `pocketbank_test` (owner `pocketbank_app`) plus `public`; `pocketbank_admin` with `rolsuper = t` and `pocketbank_app` with `f`; the `pg_monitor` membership `t`; the last command prints `0`
(statement logging is switched off before `CREATE ROLE ... PASSWORD`, item 7, so no statement text containing the password reaches the container log). The init script runs only on the first start with an empty volume:
if the roles already exist from an earlier run, use `bash scripts/reset.sh --yes` first.
If it fails: a non-zero count of `create role` lines means the statement was logged; check `log_statement` handling in `db/init/10-roles-and-schemas.sh` and treat the password as exposed (reset). Verify on the Mac.
Result: ____________________

### 4.4 C-04 JSON output shape (Jackson 3, `long` money as a number)

```bash
# working directory: week-03; the application runs (bash scripts/start.sh)
curl -sS http://127.0.0.1:20301/accounts
curl -sS -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: c04-check-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS http://127.0.0.1:20301/audit/reconciliation
curl -sS -o /dev/null -w '%{http_code}\n' -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: c04-check-0002' \
  -H 'Content-Type: application/json' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":500.9}'
```

Expected (PREDICTED): compact JSON without spaces, for example `[{"id":"ACC-A","holder":"Asha Rao","currency":"INR","balanceMinor":1000000,"version":0},{"id":"ACC-B",...}]` (field order and absence of spaces are the assumption that the scripts' regex helpers rely on);
the transfer answers `201` with `"replayed":false,"attempts":1`; the reconciliation body starts with `{"ok":true,"totalBalanceMinor":2000000,"totalOpeningMinor":2000000,"totalOk":true`; the fractional amount answers `400` (the scenarios and tests parse with substring and regex checks, not a JSON library; items 30, 57).
This check mutates state (one transfer): run `bash scripts/seed.sh` afterwards.
If it fails: Jackson 3 may print spaces or reorder fields: loosen `json_num`/`json_val` in `scripts/lib.sh` and the substring checks in the tests. Verify on the Mac.
Result: ____________________

### 4.5 C-05 Isolation levels reach PostgreSQL

Claim: the requested isolation (`READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE`) is applied to the transaction by `JdbcTransactionManager` and, for the JPA adapter, by `JpaTransactionManager` with `HibernateJpaDialect` (item 59: exactly one transaction manager is assumed).

```bash
# working directory: week-03
bash scripts/start.sh --lab --persistence jdbc
curl -sS 'http://127.0.0.1:20301/lab/isolation-probe?scenario=non-repeatable-read&isolation=READ_COMMITTED'
curl -sS 'http://127.0.0.1:20301/lab/isolation-probe?scenario=non-repeatable-read&isolation=REPEATABLE_READ'
# SIReadLock entries exist only inside SERIALIZABLE transactions: hold one open with the lab gap and look from a second session
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: c05-ser-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":100,"isolation":"SERIALIZABLE","strategy":"PESSIMISTIC","gapMs":2000}' &
sleep 1
bash scripts/db.sh psql -- -c "select mode, count(*) from pg_locks where mode = 'SIReadLock' group by 1"
wait
bash scripts/stop.sh
bash scripts/start.sh --lab --persistence jpa
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: c05-ser-0002' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":100,"isolation":"SERIALIZABLE","strategy":"PESSIMISTIC","gapMs":2000}' &
sleep 1
bash scripts/db.sh psql -- -c "select mode, count(*) from pg_locks where mode = 'SIReadLock' group by 1"
wait
bash scripts/stop.sh
```

Expected (PREDICTED): the probe answers `"anomalyObserved":true` at `READ_COMMITTED` and `false` at `REPEATABLE_READ` (this is the PostgreSQL behaviour, deterministic by the barrier design); during the SERIALIZABLE lab transfers the `pg_locks` query lists at least one `SIReadLock` row for both adapters
(the one-second `sleep` is a fixed offset inside the 2000 ms gap, item 24: repeat if the row is missing); a missing row for `jpa` only means the isolation was not passed to Hibernate's connection (compare with S03-11 and `JpaTransferContractTest`).
The `sleep 1` is a manual fixed offset acceptable for a hand drill, not for a scenario. Verify on the Mac.
If it fails: for the probe, the isolation did not reach PostgreSQL (check the transaction manager bean); for JPA, define the dialect or set the isolation on the `EntityManager` connection explicitly.
Result: ____________________

### 4.6 C-06 SQLSTATE 40001 and 40P01 translation

Claim: a serialization failure and a deadlock victim become `RetryableTransferException` (kinds `SERIALIZATION` and `DEADLOCK`) whether Spring 7 translates them into `CannotSerializeTransactionException` / `DeadlockLoserDataAccessException` or leaves the raw `PSQLException` in the cause chain (`SqlStates.classify`).

```bash
# working directory: week-03
bash scripts/run-scenario.sh S03-08      # the SERIALIZABLE write-skew probe aborts with 40001
bash scripts/run-scenario.sh S03-06      # part A: lockOrder REQUEST + gapMs 200 forms a deadlock, the victim is retried (SQLSTATE 40P01)
```

Expected (PREDICTED): S03-08 prints `scenario_result=PASS assertions=10`; S03-06 prints `PASS`, 19 to 28 assertions depending on timing; in part A the `deadlocks` counter is at least 1 and one answer reports `attempts` of 2 or more. The unit class `SqlStatesTest` (14 tests) proves the classifier on constructed exceptions, but only this check proves that the real stack throws what the classifier expects.
If it fails: a `500 internal_error` for the victim means the exception arrives wrapped in a type the cause-chain walk does not reach (depth limit 32): extend `SqlStates`. If no deadlock occurs in S03-06 part A, the two background `curl` calls did not overlap inside the 200 ms gap: repeat (item 24). Verify on the Mac.
Result: ____________________

### 4.7 C-07 `deadlock_timeout=500ms` is honoured and a controlled deadlock is detected

```bash
# working directory: week-03
bash scripts/db.sh psql -- -c 'show deadlock_timeout'
bash scripts/db.sh psql -- -c 'show log_lock_waits'
bash scripts/run-scenario.sh S03-06
docker logs pocketbank-w03-db 2>&1 | grep -E 'deadlock detected|still waiting for' | tail -n 5
```

Expected (PREDICTED): `500ms` and `on`; the scenario part A completes within roughly 1 to 2 seconds per pair; the container log contains `ERROR:  deadlock detected` with `Process N waits for ShareLock on transaction M; blocked by process K` (the exact wording is PostgreSQL's; the scenario itself collects no log line, item 54).
If it fails: `show deadlock_timeout` printing `1s` means the compose `command:` flags were not applied (check that the container was recreated, `bash scripts/reset.sh --yes` then `bash scripts/db-up.sh`). Verify on the Mac.
Result: ____________________

### 4.8 C-08 Ports are free and the Compose project name is unique

```bash
# working directory: week-03; before anything is started
lsof -nP -iTCP:20301 -iTCP:20302 -iTCP:20303 -sTCP:LISTEN
# after bash scripts/db-up.sh --mongo
docker compose ls
docker ps --filter name=pocketbank-w03 --format '{{.Names}} {{.Ports}}'
```

Expected (PREDICTED): the first command prints nothing; afterwards one Compose project named `pocketbank-w03` and the containers `pocketbank-w03-db` (`127.0.0.1:20302->5432/tcp`) and `pocketbank-w03-mongo` (`127.0.0.1:20303->27017/tcp`); `db-up.sh` refuses to start when something else owns the port.
If it fails: stop the other process; never change `compose.yaml` to a public bind address. Verify on the Mac.
Result: ____________________

### 4.9 C-09 `docker compose exec` psql with the password from the container environment

```bash
# working directory: week-03
bash scripts/db.sh psql -- -c 'select current_user, current_schema()'
docker exec pocketbank-w03-db sh -c 'grep -vE "^(#|$)" "$PGDATA/pg_hba.conf"'
```

Expected (PREDICTED): `pocketbank_app | pocketbank`. The `pg_hba.conf` listing shows that connections from 127.0.0.1 inside the container are `trust` while other addresses use `scram-sha-256`, which is why `dc_exec_psql` connects to the Compose service name `db` (item 39: a loopback login would not verify the password).
The password variable is read by `sh -c` INSIDE the container; no `PGPASSWORD` appears on the host command line. Verify on the Mac.
If it fails: "password authentication failed" after a reset means a stale `.run/db-app-password` against a surviving volume: run `bash scripts/reset.sh --yes` and start again.
Result: ____________________

### 4.10 C-10 `EXPLAIN (ANALYZE, BUFFERS)` output and planner choice

```bash
# working directory: week-03
bash scripts/seed-plan-lab.sh
bash scripts/db.sh plan
bash scripts/db.sh psql -- -c "select relname, reltuples::bigint from pg_class where relname like 'plan_entries%' order by 1"
```

Expected (PREDICTED): two plans; the unindexed table shows `Seq Scan on plan_entries_noidx` with `Rows Removed by Filter` close to the table size (about 99,900 of 100,000 for one account out of 1,000: ILLUSTRATIVE) and a `Buffers: shared hit=... read=...` line; the indexed table shows `Index Scan using plan_entries_idx_account` or a `Bitmap Heap Scan` / `Bitmap Index Scan` with far fewer buffers.
The planner's choice is not guaranteed (statistics, cost settings): S03-09 asserts the `Seq Scan` hard and the index plan softly. The exact text layout is PostgreSQL-version dependent. Verify on the Mac.
If it fails: a `Seq Scan` on the indexed table after `ANALYZE` means the planner judged the index not worth it; try `set enable_seqscan = off` in a psql session for the comparison only.
Result: ____________________

### 4.11 C-11 The append-only trigger rejects UPDATE and DELETE

```bash
# working directory: week-03; a ledger row must exist: run S03-01 first (it resets the fixture and makes one transfer)
bash scripts/run-scenario.sh S03-01
bash scripts/db.sh psql -- -c 'update ledger_entries set amount_minor = 1'
bash scripts/db.sh psql -- -c 'delete from ledger_entries'
bash scripts/db.sh psql -- -c 'update transfers set amount_minor = 1'
bash scripts/db.sh psql -- -c 'begin; truncate ledger_entries; rollback;'
```

Expected (PREDICTED): the three row statements fail with `ERROR:  ledger_entries is append-only` (SQLSTATE P0001; the same function guards `transfers`); the `truncate` inside a transaction that is rolled back SUCCEEDS (the row trigger does not fire for TRUNCATE: item 11 is a documented limit, not a defect to fix here).
Run the TRUNCATE drill only while no load runs: it takes an ACCESS EXCLUSIVE lock until the rollback. A trigger on an empty table never fires: the ledger must hold a row, which is why S03-01 runs first. Verify on the Mac.
If it fails: if UPDATE succeeds the trigger was not created (schema applied before the trigger definition or a different `currentSchema`); check `\d+ ledger_entries`.
Result: ____________________

### 4.12 C-12 Hibernate `@Version`, `PESSIMISTIC_WRITE` and the native `UPDATE ... RETURNING`

Claim (item 58): the JPA adapter's core path (native `UPDATE ... RETURNING` through `getResultList()` with an `Instant` parameter) works on Hibernate 7; `@Version` produces a `where id=? and version=?` update; `PESSIMISTIC_WRITE` produces `for update` (or `for no key update`).

```bash
# working directory: week-03
bash scripts/start.sh --lab --persistence jpa
curl -sS -X POST http://127.0.0.1:20301/transfers -H 'Idempotency-Key: c12-default-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
curl -sS -X POST http://127.0.0.1:20301/lab/transfers -H 'Idempotency-Key: c12-pess-0001' -H 'Content-Type: application/json' \
  --data '{"from":"ACC-A","to":"ACC-B","amountMinor":100,"strategy":"PESSIMISTIC","gapMs":2000}' &
sleep 1
bash scripts/db.sh activity
wait
bash scripts/stop.sh
bash scripts/run-scenario.sh S03-11
```

Expected (PREDICTED): the default transfer answers `201` (the native path works); the `activity` snapshot shows a session `idle in transaction` whose last statement is `select ... for update` or `for no key update` (80 characters of the text are shown); S03-11 prints `scenario_result=PASS assertions=45` (the OPTIMISTIC workload on `jpa` exercises `@Version`; the version conflicts show as the `versionConflicts` counter).
Hibernate's exact SQL text is only visible with SQL logging, which the project does not enable by default; to see it, add `logging.level.org.hibernate.SQL=DEBUG` by hand in a scratch copy and never commit it (the log would contain amounts and account ids, not secrets).
If it fails: `getResultList()` on a native UPDATE may throw on Hibernate 7: use the fallback `Session.doReturningWork` (item 58). Verify on the Mac.
Result: ____________________

### 4.13 C-13 `mongo:7` ARM64 image and the one-node replica set with keyfile and authentication (UNVERIFIED)

```bash
# working directory: week-03
docker manifest inspect mongo:7 | grep -E '"architecture"'
bash scripts/db-up.sh
bash scripts/db.sh psql -- -c 'select 1'            # item 61: PostgreSQL alone must start without the Mongo variables
bash scripts/db-up.sh --mongo
docker inspect --format '{{.State.Health.Status}}' pocketbank-w03-mongo
bash scripts/db.sh mongo -- 'printjson(rs.status().members.map(function (m) { return m.stateStr }))'
bash scripts/db.sh mongo -- 'printjson(db.getCollectionNames())'
```

Expected (PREDICTED, UNVERIFIED): an `arm64` entry; `db-up.sh` without the flag works although `compose.yaml` contains `:?` variables of the inactive Mongo profile (the `dc()` helper supplies a non-secret placeholder, item 61); with `--mongo` the container becomes `healthy` after the health script ran `rs.initiate` once (a few checks of `starting` first are normal, item 37);
`["PRIMARY"]` for the member list; a collection list (empty before the first transfer). `db.sh mongo` authenticates from JavaScript with the container's own `MONGO_INITDB_ROOT_PASSWORD` (items 43, 55): UNVERIFIED that `mongosh` exposes `process.env`.
If it fails: read the container log (`docker logs pocketbank-w03-mongo`): keyfile permission errors (the file must be mode 400 owned by `mongodb`), `NotYetInitialized`, or authentication failures. The scenario S03-12 is then SKIPPED, never PASS.
Result: ____________________

### 4.14 C-14 `mongodb-driver-sync` from the Boot BOM and multi-document transactions (UNVERIFIED)

```bash
# working directory: week-03
bash scripts/_mvn.sh dependency:tree | grep mongodb-driver
bash scripts/test.sh --mongo
bash scripts/run-scenario.sh S03-12
```

Expected (PREDICTED, UNVERIFIED): a `mongodb-driver-sync` version managed by the Boot 4 BOM (no explicit version in `pom.xml` is the intent; item 22); `MongoTransferContractTest` runs its 43 inherited tests plus its own 1 (the non-transactional partial-failure demonstration) and none is skipped; `S03-12` prints `scenario_result=PASS assertions=22`, with the non-transactional failure leaving ACC-A at 950000, ACC-B at 1000000 and `reconcile_state=false`.
The concurrent part reports `mongoTransient` retries (the ledger id counter is one document that every transaction increments, item 51; `versionConflicts` stays 0 on Mongo, item 52). No statement here claims that MongoDB lacks ACID: the demonstrated difference is transaction scope when the application chooses not to use a session.
If it fails: a transaction error `Transaction numbers are only allowed on a replica set member or mongos` means the replica set is not initiated (C-13); a failing contract test on one invariant is a defect of `MongoTransferEngine`, not a reason to weaken the test.
Result: ____________________

### 4.15 C-15 `local.server.port` and the test discovery count

```bash
# working directory: week-03
bash scripts/test.sh
grep -E 'Tests run:.*Fail' .run/results/test-*.txt | tail -n 20
```

Expected (PREDICTED): Maven builds the project (compile errors surface here and trace back to C-01, C-04, C-12, items 22 and 57-59), then `Tests run: 203, Failures: 0, Errors: 0` for the executed tests (117 in the non-contract classes plus 43 for `JdbcTransferContractTest` plus 43 for `JpaTransferContractTest`), and the Mongo class reported as skipped.
How Surefire counts a class disabled by `@EnabledIfEnvironmentVariable` (one skipped container or 44 skipped methods) is UNVERIFIED: read the per-class lines. With `--mongo` the executed count is 247 (203 plus 44). The tests run with the production 1-second Hikari connection timeout (no test overrides it; see item 49); a failing 40 to 60 thread test with `503 db_busy` is tolerated by the assertions, a 500 is not.
`local.server.port` (random port, `@Value("${local.server.port}")`) resolving is implied by every Spring test running; a `Could not resolve placeholder` error means the Boot 4 test support moved the property.
If it fails: compare the failing class with the "Proves:" comments listed in [10-TESTING.md](10-TESTING.md); run one class alone with `bash scripts/_mvn.sh test -Dtest=ReconciliationTest` after `bash scripts/db-up.sh` and with the environment exported as `test.sh` does (the direct run does not scrub it).
Result: ____________________

### 4.16 C-16 bash 3.2 compatibility

```bash
# working directory: week-03
/bin/bash --version | head -n 1
for f in scripts/*.sh scenarios/*.sh db/init/*.sh db/mongo/*.sh; do /bin/bash -n "$f" || echo "SYNTAX ERROR: $f"; done
bash scripts/run-scenario.sh list
```

Expected (PREDICTED): `GNU bash, version 3.2.57` on a stock macOS; no `SYNTAX ERROR` lines; `list` prints twelve lines `S03-01 ... S03-12` with their titles. The scripts avoid associative arrays, `mapfile`, `${var,,}` and here-documents inside `$( )` (a bash 3.2 parsing trap; `db.sh invariants` reads its SQL with `read -d ''` for that reason).
`db/init/10-roles-and-schemas.sh` runs inside the PostgreSQL image, not on the Mac: `bash -n` only proves the syntax. `bash -n` does not execute anything. Verify on the Mac.
If it fails: replace the offending construct; do not require a newer bash.
Result: ____________________

### 4.17 C-17 Secret exposure through `ps eww` and `docker inspect` (names only)

Claim (item 62): the passwords, the keyfile content and the admin token are visible to the same OS user through the process and container environments; this is the documented local trade-off. The commands print variable NAMES, never values.

```bash
# working directory: week-03; the application runs (bash scripts/start.sh)
ps eww -p "$(cat .run/pocketbank.pid)" | tr ' ' '\n' | grep -oE '^PB_[A-Z_]+' | sort -u
docker inspect --format '{{range .Config.Env}}{{println .}}{{end}}' pocketbank-w03-db | cut -d= -f1 | grep -E 'PASSWORD'
ls -l .run | grep -E 'password|token|keyfile'
```

Expected (PREDICTED): the first command lists `PB_ADMIN_TOKEN` and `PB_DB_PASSWORD` (the JVM receives them only by environment, none on argv); the second lists `POSTGRES_PASSWORD` and `PB_DB_PASSWORD`; the files under `.run/` have mode `-rw-------`. Neither command prints a secret. On macOS `ps eww` may show the environment only for your own processes (UNVERIFIED).
This check proves the exposure the documents state; it is not a failure when the names appear. A FAIL would be a secret VALUE visible in `ps -o args` or in `docker logs`:
`ps -p "$(cat .run/pocketbank.pid)" -o args= | grep -c 'PB_'` must print `0`. Verify on the Mac.
Result: ____________________

### 4.18 C-18 Docker Desktop memory for two database containers

```bash
# working directory: week-03
docker info --format 'docker_memory_bytes={{.MemTotal}} ncpu={{.NCPU}}'
docker stats --no-stream --format '{{.Name}} {{.MemUsage}} {{.MemPerc}}' pocketbank-w03-db pocketbank-w03-mongo
```

Expected (PREDICTED): the PostgreSQL container has a 512 MiB limit and the Mongo container a 1 GiB limit (`mem_limit` in `compose.yaml`); the Docker Desktop VM needs at least about 2 GiB for both plus overhead, 4 GiB recommended (ASSUMPTION). Idle PostgreSQL uses a small fraction of its limit; MongoDB's WiredTiger cache can use up to about half of (RAM - 1 GiB) of the container, bounded by the limit: UNVERIFIED.
An OOM-killed container shows `"OOMKilled": true` in `docker inspect`. Verify on the Mac.
If it fails: raise Docker Desktop memory in its settings, or run PostgreSQL alone (`bash scripts/db-up.sh`) and skip S03-12.
Result: ____________________

### 4.19 C-19 Relaxed binding of the admin token and of the datasource and `POCKETBANK_*` variables

```bash
# working directory: week-03
bash scripts/start.sh --max-attempts 3 --pool 4
bash scripts/seed.sh
grep 'effective settings' .run/logs/pocketbank.log
bash scripts/stop.sh
```

Expected (PREDICTED): `seed.sh` succeeds (HTTP 200 with `{"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}`): that proves `PB_ADMIN_TOKEN` reached `${PB_ADMIN_TOKEN:}` in `pocketbank.admin.token` and the datasource password reached `${PB_DB_PASSWORD:}`;
the `effective settings:` log line (written by `EngineConfig`) shows `maxAttempts=3` (that proves `POCKETBANK_RETRY_MAXATTEMPTS` bound to `pocketbank.retry.max-attempts`) and `start.sh` prints pool 4 (through `SPRING_DATASOURCE_HIKARI_MAXIMUM_POOL_SIZE`). `PB_` is NOT a Spring prefix: only the two placeholders and `PB_DB_URL` read `PB_*` variables.
Verify the pool size with `bash scripts/db.sh activity` (`app_connections=4` once the pool is warm). Verify on the Mac.
If it fails: a 503 `admin_disabled` means the token variable did not bind; a start failure with the password message means `PB_DB_PASSWORD` is empty. Note the range mismatch of item 72 (`--max-attempts 21` passes `start.sh` and stops the JVM).
Result: ____________________

### 4.20 C-20 `lock_timeout` and `statement_timeout` through `connection-init-sql` and the SQLSTATE mapping

Claim: every pooled connection runs `SET statement_timeout = 5000; SET lock_timeout = 3000`; a lock wait longer than 3 s raises 55P03 (retried as `LOCK_TIMEOUT`), a statement longer than 5 s raises 57014 (mapped to 504 `deadline_exceeded`).

```bash
# working directory: week-03; the application runs in the default mode (bash scripts/start.sh); a fixture exists (bash scripts/seed.sh)
bash scripts/db.sh psql -- -c "begin; select id from accounts where id = 'ACC-A' for update; select pg_sleep(8); rollback;" &
sleep 1
curl -sS -o /dev/null -w 'http=%{http_code} time=%{time_total}\n' -X POST http://127.0.0.1:20301/transfers \
  -H 'Idempotency-Key: c20-lock-0001' -H 'Content-Type: application/json' --data '{"from":"ACC-A","to":"ACC-B","amountMinor":100}'
wait
bash scripts/seed.sh
```

Expected (PREDICTED): the transfer waits on the held row lock; the first attempt fails after 3 s with 55P03 and is retried with jitter, the second after another 3 s, and the third waits until the psql session releases the lock at about 8 s: `http=201` with `time` of about 8 seconds, `attempts` 3 in the body (not printed here) and `lockTimeouts` 2 in `GET /admin/stats` (token through the scripts only).
If the holder sleeps longer than about 15 s the attempts are exhausted and the answer is `503 try_again`, not `db_busy` (item 50). The 57014 path cannot be forced by any scenario (item 54): it is covered only by the unit class `SqlStatesTest` (`isCancelled`), so a real drill needs a statement longer than 5 s (for example `statement_timeout` lowered for the role in a scratch database, then restored). The 5 s transaction timeout bounds each attempt (item 3).
The `sleep 1` is a fixed offset for a manual drill. Never leave a psql session holding the lock: the `pg_sleep` ends it. Verify on the Mac.
If it fails: a `500` means 55P03 is not mapped (the cause-chain classifier did not see the SQLSTATE; related to C-06); an immediate 201 means the holder did not start in time.
Result: ____________________

## 5. Ordered commands for the Mac

Run in this order; stop at the first BLOCKED check and fix it before continuing. Working directory is `week-03` (quote the path).

```bash
cd "$HOME/Downloads/senior -architect/senior-architect/week-03"   # adjust to where the folder was copied
```

| Step | Commands | Checks and notes |
|---|---|---|
| 0 | `uname -m`, `sw_vers`, `java -version`, `mvn -v`, `docker version`, `docker compose version`, `command -v curl openssl` | record hardware and versions in the section 7 template |
| 1 | `env \| grep -E '^(POCKETBANK_\|SERVER_\|SPRING_\|MANAGEMENT_\|PB_)'` (should print nothing) | `test.sh` and `start.sh` scrub these themselves, direct `_mvn.sh` runs do not |
| 2 | syntax: section 4.16 | C-16 |
| 3 | resolve: section 4.1 | C-01 |
| 4 | ports: section 4.8 | C-08 |
| 5 | `bash scripts/db-up.sh`, then sections 4.2, 4.3, 4.9 | C-02, C-03, C-09 |
| 6 | `bash scripts/test.sh` | C-15 (compile errors surface here: C-01, items 22, 57-59), also exercises C-05, C-06, C-12 through the tests |
| 7 | `bash scripts/start.sh --lab`, then C-04, C-07, C-19 and C-17 commands, `bash scripts/health.sh` | needs a running instance |
| 8 | `bash scripts/run-scenario.sh S03-01`, then C-11 (the ledger needs a row) | cheapest scenario; fixes the baseline of all later ones |
| 9 | C-10: `bash scripts/seed-plan-lab.sh`, `bash scripts/db.sh plan` | planner choice |
| 10 | C-05 and C-20 drills, `bash scripts/stop.sh` | manual drills with fixed offsets |
| 11 | `bash scripts/start.sh --lab --persistence jpa`, C-12 commands, `bash scripts/stop.sh` | JPA adapter |
| 12 | `bash scripts/start.sh`, then `S03-02`, `S03-04` (default mode, lab is fine) | dependent scenarios |
| 13 | `bash scripts/start.sh --lab`, then `S03-05`, `S03-07`, `S03-08`, `S03-09` | dependent scenarios needing lab mode |
| 14 | `bash scripts/run-scenario.sh S03-03`, `S03-06`, `S03-10`, `S03-11` | self-restarting scenarios (they stop and start the application; each ends in the default mode) |
| 15 | C-18, then `bash scripts/db-up.sh --mongo`, C-13, `bash scripts/test.sh --mongo` (C-14), `bash scripts/run-scenario.sh S03-12` | the whole Mongo variant, UNVERIFIED; skipped cleanly without the container |
| 16 | `bash scripts/run-scenario.sh all` | full sequence, prints the PASS / FAIL / SKIPPED table and `failed=N skipped=M` |
| 17 | `bash scripts/reset.sh --yes` | removes the containers, the data volumes and `.run/` (token, passwords, keyfile, JFR, dumps) |

Expected total time (ESTIMATE): 40 to 70 minutes after the first Maven and image downloads; the self-restarting scenarios dominate (S03-03, S03-06, S03-10 about 2 to 4 minutes each, S03-11 3 to 6 minutes). Run one scenario at a time: they share ports, the database and the fixture.
The application is a single instance: never start a second one on another port against the same database while a scenario runs.

## 6. Pending tests and unexecuted scenarios

- Pending automated tests P-01 and the following are specified in [10-TESTING.md](10-TESTING.md) (section "Pending tests"); none exists. They include `TransferToolsTest` (item 56), the Mongo contract on a real replica set (execution, not authoring), a hot-account throughput regression, the 57014 mapping with a forced slow statement (item 54), statement counts for JDBC versus JPA (item 54), the `--max-attempts` range alignment (item 72), the JSON body size limit (item 20) and the rate limit on admin token guesses (item 21).
- All twelve scenarios are generated and NOT EXECUTED; their expectations are PREDICTIONS. Scenarios that compare configurations (S03-03 part A, S03-07, S03-11, S03-12 concurrent part) assert invariants and report counters; they do not assert speed-ups or counter limits.
- Comparison variants (UNSAFE versus CONDITIONAL_UPDATE, isolation levels, optimistic versus pessimistic, indexed versus unindexed, JDBC versus JPA, PostgreSQL versus MongoDB) are runnable but unmeasured; results go into the blank tables of [11-PERFORMANCE.md](11-PERFORMANCE.md), [09-SCENARIOS.md](09-SCENARIOS.md) and [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).
- Not applicable in Week 03: caches (Week 13), read replicas and sharding (Week 14), brokers and the outbox (Weeks 11, 15), admission lanes (Week 02 already did them), the full capacity model (Week 15, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)), Testcontainers (ADR-013), Flyway (ADR-016).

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
| Hibernate, HikariCP, PostgreSQL driver, `mongodb-driver-sync` versions (from `dependency:tree`) | |
| PostgreSQL server version (`select version()`) | |
| MongoDB server version (`db.version()`, UNVERIFIED) | |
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

Tests and scenarios (assertion counts were counted by reading the scripts; conditional counts depend on what the run observes):

| Item | Predicted | Observed | Status |
|---|---|---|---|
| Surefire total without Mongo | `Tests run: 203, Failures: 0, Errors: 0` for the executed tests (117 + 43 + 43), Mongo class skipped | | |
| Surefire total with `--mongo` | 247 executed (203 + 43 inherited + 1 own), UNVERIFIED | | |
| S03-01 | `scenario_result=PASS`, 25 assertions | | |
| S03-02 | PASS, 11 assertions | | |
| S03-03 | PASS, 16 assertions (the unsafe READ COMMITTED run is a printed finding `lost_update_baseline=reproduced|not reproduced|inconclusive`, not an assertion) | | |
| S03-04 | PASS, 15 assertions | | |
| S03-05 | PASS, 25 assertions | | |
| S03-06 | PASS, 17 fixed assertions plus 2 (part A) and 9 (part C) conditional ones when a deadlock is observed: 19 to 28 printed | | |
| S03-07 | PASS, 20 assertions (invariants only; the counters table is a report) | | |
| S03-08 | PASS, 10 assertions | | |
| S03-09 | PASS, 8 fixed assertions plus 1 soft check (PASS line or NOTE) | | |
| S03-10 | PASS, 17 assertions (lock-wait evidence and 503/504 counts are reported, not asserted) | | |
| S03-11 | PASS, 45 assertions (2 x 22 + 1) | | |
| S03-12 | PASS, 22 assertions (UNVERIFIED); SKIPPED with `scenario_result=SKIPPED assertions=0 failed=0` and exit status 0 when the Mongo container is not running | | |
| `run-scenario.sh all` | table of PASS / FAIL / SKIPPED and the line `failed=0 skipped=0` (or `skipped=1` without Mongo) | | |

Status transitions: `GENERATED / NOT EXECUTED` becomes `EXECUTED (partial)` when at least C-01 and C-15 pass, and `EXECUTED` only when every check and every scenario has a recorded result (PASS or an explained FAIL with a section 8 entry
updated to FIXED). A skipped Mongo variant keeps the Mongo-related rows at NOT EXECUTED while the rest may become EXECUTED. A scenario PASS means the scripted assertions held on that run on that machine; it is not a performance claim.

## 8. Known defects and limitations

Found by reading the code, tests, scripts and scenarios critically; none was executed. Items 1-83 are the numbered list of the design brief (its section 9, extended by the coordinator to match this table: items 65-70 come from the ADR author's review, 71 from the S03-04 change, 72-83 from the documentation authors: items 72-79 were found by the verification author while documenting, items 80-83 are the observations O-80 .. O-83 of the code-walkthrough author). Items 75 (`jfr.sh`) and 79 (`S03-02.sh`) were fixed by the coordinator after they were found.
Status column: OPEN or FIXED. FIXED here means only: "the current files were re-read and the fix is present; static, not executed". Nothing was compiled, tested or run, so a FIXED item is confirmed by reading and still needs the named check (or a test run) on the Mac before it can be called verified.
Items whose fix is partial stay OPEN. Other documents cite items as "17 section 8 item N"; numbering is stable and new items are only appended at the end.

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
| 75 | `scripts/jfr.sh` lines 13-15 and 52 | `jfr.sh start` on a running JVM uses `settings=profile`, which includes the environment event and therefore writes the admin token and the database passwords into the `.jfr` file; the script documented this but did not prevent it, and the recording name `pocketbank` is shared with `start.sh --jfr` (a second recording with the same name is expected to be refused: UNVERIFIED) (Severity Medium; FIXED after the final review round: `jfr.sh start` now passes `jdk.InitialEnvironmentVariable#enabled=false` exactly like `start.sh --jfr`; static, not executed, the option syntax is UNVERIFIED, check C-20; every `.jfr` is still treated as sensitive) | FIXED |
| 76 | `scripts/db.sh` lines 110-113 and 215-217 | the output key `waiting_sessions=` has two definitions: `db.sh activity` counts sessions with `wait_event_type = 'Lock'`, `db.sh locks` counts sessions whose `pg_blocking_pids` is not empty; S03-10 reads only the `locks` form (Severity Low; rename one of the keys) | OPEN |
| 77 | `scripts/jfr.sh` lines 63-96 | `jfr.sh locks` counts `jdk.JavaMonitorEnter` events, which are JVM monitor waits; PostgreSQL row-lock waits (the scenarios' contention) block in a socket read and never appear there, so the helper cannot diagnose S03-06, S03-07 or S03-10; `db.sh locks` is the right tool for row locks (Severity Low; documentation must not suggest otherwise) | OPEN |
| 78 | `scenarios/S03-12.sh` line 110 | step 2 computes `I_RECON` (reconciliation after the Mongo overdraft attempt) and prints it, but no assertion uses it, so the "rejected transfer leaves the books balanced" property is only printed for the Mongo variant, while S03-04 asserts it for PostgreSQL (Severity Low; add the assertion, which makes 23 assertions) | OPEN |
| 79 | `scenarios/S03-02.sh` lines 90-93, `TransferContractTest` lines 441 and 549 | S03-02 runs 20 client threads against a pool of 10 with a 1 s connection timeout and counts a 503 `db_busy` as `other`, which fails the tally assertion (`committed + insufficient + try_again` equals 200) while the Java contract tests accept `db_busy` (item 49); a cold or loaded machine can make the scenario FAIL without any correctness problem, the money invariants are still asserted; S03-04 had the same flaw and was fixed by item 71 (Severity Low; FIXED after the final review round by the coordinator: S03-02 now runs the same 200 transfers with `--concurrency 10`, the pool size, so a refusal cannot be a pool timeout; static, not executed; see 10 section "Flakiness risks") | FIXED |
| 80 | `MongoTransferEngine` lines 106-110 (`TransactionOptions.builder()` with `maxCommitTime`) | the "transaction timeout 5 s" of [07-CONFIGURATION.md](07-CONFIGURATION.md) bounds only the COMMIT of a MongoDB transaction (`maxCommitTime`); operations inside the transaction are bounded by driver and server defaults (server transaction lifetime limit, UNVERIFIED), so the Mongo adapter has no equivalent of Spring's per-attempt `setTimeout` (Severity Low; Mongo variant UNVERIFIED; check C-14; same as O-80 of [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md)) | OPEN |
| 81 | `db/schema.sql` lines 24-33 | no index on `transfers(from_account)` or `transfers(to_account)`: a delete or key update of an `accounts` row would scan `transfers` for the foreign-key check; never triggered here because the fixture reset truncates `transfers` first, but a "close account" feature (out of scope, item 19) would hit it (Severity Low; O-81) | OPEN |
| 82 | `FixtureService.seedIfEmpty` (`@EventListener(ApplicationReadyEvent)`), `lib.sh` `wait_ready` | `/actuator/health` can answer UP once Tomcat is listening, possibly before the listener has seeded an EMPTY database; a request in that window sees no accounts (404 `unknown_account`, or `health.sh` UNHEALTHY once); scenarios reset the fixture first, so only a first manual request on a brand-new volume could notice; ordering UNVERIFIED (Severity Low; check C-15; O-82) | OPEN |
| 83 | `IsolationProbe` lines 380 and 441-452, `LabController` | the probe returns error codes outside the documented list: `probe_needs_pool` (400, pool maximum below 3) and `probe_failed` (500); documents that list "all error codes" must add them (Severity Low; O-83) | OPEN |

Count: 83 items; 38 FIXED (1-10, 25-49, 71, 75 and 79, all "static, not executed") and 45 OPEN (counted from the table). The 64 items of the initial list are 35 FIXED and 29 OPEN; items 65-71 are also in the brief section 9 (65-70 from the ADR author's review, 71 from the S03-04 change, 71 FIXED, the others OPEN); items 72-79 were found by the verification author and items 80-83 are the observations O-80 .. O-83 of the code-walkthrough author; items 72-83 are also in the brief section 9 (all OPEN except item 75, FIXED by the coordinator in `jfr.sh`, and item 79, FIXED in `S03-02.sh`).
Predicted High-impact items if the Mac run disagrees: 22 (whole stack versions), 58 (JPA native path) and 59 (transaction manager), all decided by checks C-01, C-05, C-06 and C-12.

Timing facts that other documents cite (derived from the code and the defaults, PREDICTED not measured):

- Retry backoff ceilings with the defaults (`base-backoff-ms` 10, `max-backoff-ms` 200, `max-attempts` 5): the full-jitter sleep after attempt n is `random(0, min(200, 10 x 2^(n-1)))`, so the ceilings are 10, 20, 40 and 80 ms after attempts 1 to 4; there is no sleep after attempt 5; the 200 ms cap is never waited with the defaults (the ceiling would be 160 ms after attempt 5 and reaches 200 ms only from attempt 6, so the cap matters only when `max-attempts` is raised above 5 or `base-backoff-ms` above 25). The expected total sleep of a fully retried request is therefore at most (10 + 20 + 40 + 80) / 2 = 75 ms on average and 150 ms in the worst case.
- Worst-case duration of one request: at most 5 attempts of at most 5 s each (the transaction timeout) plus at most 150 ms of backoff plus connection waits (up to 1 s per attempt for a pooled connection): about 5 x 5 s + 150 ms + 5 x 1 s, that is a bound of about 30 s; with `lock_timeout` of 3 s the realistic worst case of lock waits is 5 x 3 s + 150 ms (ESTIMATE; the exact bound depends on where each attempt spends its time).
- UNVERIFIED: whether PostgreSQL raises SQLSTATE 40001 instead of 23505 for a duplicate-key race under SERIALIZABLE (the engines handle 23505 by re-reading the key; a 40001 would be retried by the normal path, which also ends in a replay, so the outcome is the same either way).
Documentation-versus-code differences found while writing (not defects): the brief says `db_busy` for a lock timeout, the code answers `try_again` after the retries (item 50); `compose.yaml` also sets `log_lock_waits=on`, which the brief does not mention; `application.properties` also sets `spring.sql.init` and the actuator limits exactly as the brief lists.

## 9. Sign-off

When the checks have been run: update the Result lines in section 4, the tables in section 7, the Status column of section 8, the status line of [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md) and the root
[../../00-foundation/SCENARIO_COVERAGE.md](../../00-foundation/SCENARIO_COVERAGE.md). Keep the original predictions next to the observations; a prediction that was wrong is a lesson, not an embarrassment.

| Role | Name | Date | Signature of results (initials) |
|---|---|---|---|
| Person who ran the checks | | | |
| Person who reviewed the results | | | |

Sign-off statement to complete after the run (leave blank until then): "C-01 .. C-20 recorded: ___ PASS, ___ FAIL, ___ BLOCKED; scenarios S03-01 .. S03-12 recorded: ___ PASS, ___ FAIL, ___ SKIPPED; section 8 items changed: ____________________."
