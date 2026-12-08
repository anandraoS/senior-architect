# 02 - Setup (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. No command in this file has been run. Where a fact depends on a tool version, a macOS or Docker
Desktop behaviour, PostgreSQL or MongoDB behaviour, a JDK output format or Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3
behaviour, it is marked UNVERIFIED or "verify on the Mac". Predicted outputs are labelled PREDICTED. Every size and time is an
ESTIMATE. The whole MongoDB path (section 12) is UNVERIFIED.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) |
[07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [17 Verification](17-VERIFICATION.md) | repository guide:
[LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (port table, resource budget, troubleshooting basics)

## 1. Two parts, two machines

| Part | Machine | What happens | What must not happen |
|---|---|---|---|
| A. Office generation | Restricted text-generation machine | Source, tests, scripts, scenarios, Compose file and documents are written as files | Building, running, installing, pulling images, executing any script, claiming any result |
| B. Personal execution | Your Apple Silicon Mac | You install only what is missing, start the database, build, test, run scenarios and record results | Skipping verification, using `sudo` for anything in this repository, exposing the application or a database beyond `127.0.0.1`, putting a password on a command line |

Like Week 02, Week 03 needs Docker Desktop (Compose v2) because the tests and the lab run against a REAL PostgreSQL 16: no H2,
no embedded database (ADR-002, ADR-013). The ideas of this week (row locks, MVCC, isolation levels, deadlock detection,
`EXPLAIN`) only exist in a real engine; an in-memory substitute would silently teach the wrong behaviour.

## 2. Part A: office generation (finished)

What exists in `senior-architect/week-03/`:

| Item | Content |
|---|---|
| Build | `pom.xml` (Spring Boot 4.0.0 pinned, UNVERIFIED; Java 21), no Maven wrapper |
| Source | `src/main/java/com/senior/pocketbank/` (61 Java files: `domain`, `port`, `config`, `engine/jdbc`, `engine/jpa`, `engine/mongo`, `service`, `api`, `admin`, `lab`), `src/main/resources/` (`application.properties`, `db/schema.sql`, `db/lab/plan-lab.sql`) |
| Tests | `src/test/java/` (22 Java files: 14 classes that declare 161 `@Test` methods, 2 adapter subclasses that inherit 43 each, 6 support classes) |
| Infrastructure | `compose.yaml` (project `pocketbank-w03`), `db/init/10-roles-and-schemas.sh`, `db/mongo/init-replset.sh` and `init-replset.js`, `env.example` |
| Scripts | `scripts/` (15 `.sh` files: `lib`, `_mvn`, `db-up`, `start`, `stop`, `health`, `seed`, `seed-plan-lab`, `test`, `run-scenario`, `load`, `db`, `thread-dump`, `jfr`, `reset`), `scenarios/` (12 files `S03-01.sh` .. `S03-12.sh`) |
| Documents | `README.md`, `docs/01` .. `docs/22`, `docs/adr/` (index plus ADR-001 .. ADR-016) |

What was deliberately not done, and why:

| Not done | Why | Consequence for you |
|---|---|---|
| No compilation | No build tool was permitted on the generation machine | Compile errors are possible, especially Spring Boot 4 / Spring 7 / Hibernate 7 / Jackson 3 package and API moves (checks C-01, C-04, C-05, C-12; known defect 22 in [17 section 8](17-VERIFICATION.md)) |
| No test run | Same | "203 tests pass" is a PREDICTION (check C-15) |
| No script run or `bash -n` | Same | Bash 3.2 compatibility is unverified (check C-16) |
| No Docker, no image pull, no database start | Same | The `postgres:16` ARM64 variant, the init script (`\getenv` needs psql 15 or later) and the health check are untested (checks C-02, C-03, C-18) |
| No Maven wrapper | Wrapper files are generated artefacts and are never fabricated | Generate it on the Mac (section 7); until then `scripts/_mvn.sh` uses your installed `mvn` |
| No `.env.example` file | The generation tool refuses paths that start with `.env` | The template is `env.example`; copy it to `.env` if you want it (section 9) |
| No dependency download | Offline generation | The first build needs internet access |
| No MongoDB execution | Same, plus the variant is optional | Every MongoDB statement is UNVERIFIED (section 12) |
| No measurements | Nothing ran | Every result table in the documents is blank |

To move the folder to the Mac, copy the whole `senior-architect/` directory (for example from a Git repository you own). The
parent folder name contains a space (`senior -architect`): always quote paths.

## 3. Part B: personal execution, in order

1. Start Docker Desktop and verify the toolchain (section 8). Reuse what is installed from Week 01 and Week 02 (JDK 21, Maven,
   curl, `jcmd`, `jfr`); do not reinstall a tool that already works.
2. Optional but recommended: generate the Maven wrapper once (section 7).
3. Pull the images while online (section 10), then `bash scripts/db-up.sh` (first run of the database, section 11.1).
4. `bash scripts/test.sh` (section 11.2): the first build downloads dependencies, the tests need the database.
5. `bash scripts/start.sh`, `bash scripts/health.sh`, `bash scripts/seed.sh` (sections 11.3 to 11.5).
6. Run `bash scripts/run-scenario.sh list`, then one scenario at a time ([09 Scenarios](09-SCENARIOS.md)).
7. Record results in [11 Performance](11-PERFORMANCE.md) and [17 Verification](17-VERIFICATION.md); stop with `bash scripts/stop.sh`.
8. Optional: the MongoDB variant (section 12, UNVERIFIED).

## 4. Software inventory

| Software | Needed version | Why | Check |
|---|---|---|---|
| macOS on Apple Silicon | any currently supported release (ESTIMATE: 13 or later) | Target machine; system bash 3.2 runs the scripts | `uname -m` prints `arm64` |
| Docker Desktop for Mac | a current release with Compose v2 | PostgreSQL 16 (and MongoDB 7 with the profile) | `docker compose version`, `docker info` |
| JDK | 21 (Temurin, Corretto, Zulu or similar) | Compiler and runtime | `java -version` |
| Maven | 3.9.x (or the wrapper, section 7) | Build and test | `mvn -v` |
| curl | any macOS version | Scenario requests, health checks | `curl --version` |
| `jcmd`, `jfr` | part of the JDK | Thread dumps and recordings | `jcmd -h`, `jfr --help` |
| `openssl` | macOS ships LibreSSL | `start.sh` generates the admin token with `openssl rand -hex 24`; `db-up.sh` generates passwords | `openssl version` |
| `lsof` | part of macOS | Port checks | `lsof -v` |
| git | optional | Version control of your results | `git --version` |
| `psql` on the host | NOT needed | All database access goes through `docker compose exec` inside the container | none |
| `mongosh` on the host | NOT needed | `db.sh mongo` runs it inside the container | none |

Nothing is installed by any script. Install a missing tool yourself, from its official source or `brew`, after checking the
vendor's instructions.

## 5. Install what is missing

| Tool | Suggested route | Notes |
|---|---|---|
| Docker Desktop | Download from the Docker website, or `brew install --cask docker`; start the app once and accept the licence prompt | Docker Desktop may require a licence for larger organisations; check the terms for your use |
| JDK 21 | `brew install --cask temurin@21` or another vendor's installer | Several JDKs can coexist; section 6 shows how to pick one for this shell only |
| Maven | `brew install maven` | The wrapper (section 7) pins the version per project |
| curl, openssl, lsof | Already on macOS | none |

## 6. The `JAVA_HOME` trap

Maven and `start.sh` use `java` and `javac` from the `PATH`, or `JAVA_HOME` when it is set. A shell where `JAVA_HOME` points at
another JDK (for example 17) compiles with the wrong release and fails with `invalid target release: 21` or a class-version
error. Check and, for this shell only, select 21:

```bash
# working directory: any
/usr/libexec/java_home -V
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
java -version
mvn -v
```

`mvn -v` must print Java version 21 and Maven 3.9.x. Do not add the `export` to a shared profile on the advice of this
document; setting it per shell avoids surprising other projects. (Verify on the Mac: `java_home` output formats vary.)

## 7. The Maven wrapper (optional, recommended)

```bash
# working directory: week-03
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

This creates `mvnw`, `mvnw.cmd` and `.mvn/`. From then on `scripts/_mvn.sh` prefers `./mvnw` and prints "using the Maven Wrapper".
Without the wrapper it uses `mvn` and exits with a clear message when neither exists. The wrapper downloads Maven on first use
(internet access needed). Verify on the Mac: the plugin version resolved by `wrapper:wrapper` and whether `mvnw` is executable
(`bash ./mvnw` is used by the script, so the executable bit is not required).

## 8. Verify the toolchain

```bash
# working directory: week-03
uname -m
docker --version
docker compose version
docker info > /dev/null && echo "docker daemon reachable"
java -version
mvn -v
curl --version | head -n 1
openssl version
```

Predicted: `arm64`; Docker and Compose versions; the line `docker daemon reachable`; `openjdk version "21...`; Maven 3.9.x
with Java 21. If `docker info` fails, Docker Desktop is not running: start it and wait for the whale icon to settle.

Shell syntax check of all 29 shell files (15 in `scripts/`, 12 in `scenarios/`, one init script, one MongoDB script). `db/mongo/init-replset.js` is JavaScript
and is not part of this loop. Check C-16:

```bash
# working directory: week-03
for f in scripts/*.sh scenarios/*.sh db/init/*.sh db/mongo/*.sh; do bash -n "$f" || echo "SYNTAX ERROR: $f"; done
echo "syntax check finished"
```

Predicted: no `SYNTAX ERROR` line. `bash -n` only parses; it cannot find a wrong variable name. The system bash is 3.2: a
feature newer than 3.2 (associative arrays, `${var,,}`) would not be caught by `-n` on a newer bash, so run the loop with
`/bin/bash` (the system one) and verify on the Mac.

## 9. The optional `.env` file

```bash
# working directory: week-03
cp env.example .env
```

`scripts/lib.sh` reads `KEY=VALUE` lines from `.env` for exactly three keys and never sources the file as shell code; an
exported variable wins over the file.

| Key | Default | Meaning |
|---|---|---|
| `POCKETBANK_PORT` | 20301 | Application port; `start.sh` records the port it really used in `.run/port` |
| `POCKETBANK_HEAP` | 512m | JVM heap for the application started by `start.sh` (`--heap` wins) |
| `POCKETBANK_POOL_SIZE` | 10 | Hikari pool size when `--pool` is not given (1..50); equals the default in `application.properties` |

NO SECRET goes into this file and the scripts ignore `PB_DB_PASSWORD`, `PB_DB_ADMIN_PASSWORD`, `PB_ADMIN_TOKEN`,
`PB_MONGO_ROOT_PASSWORD` and `PB_MONGO_KEYFILE_CONTENT` if they appear there. Those values are generated per run into `.run/`
(mode 600, git-ignored):

| File in `.run/` | Written by | Content |
|---|---|---|
| `db-app-password` | `db-up.sh` | Password of the application role `pocketbank_app` (32 characters, random) |
| `db-admin-password` | `db-up.sh` | Password of the PostgreSQL administrative user (random) |
| `mongo-root-password`, `mongo-keyfile-content` | `db-up.sh --mongo` | MongoDB root password and the replica-set keyfile content (64 base64 characters), UNVERIFIED |
| `admin-token` | `start.sh` | The admin token of the running application, regenerated on every start (`openssl rand -hex 24`) |
| `pocketbank.pid`, `port`, `mode` | `start.sh` | Process id, the port, and the persistence and lab mode of the running instance |
| `logs/pocketbank.log` | `start.sh` | Application log |
| `results/`, `dumps/` | scenarios, tests, `thread-dump.sh` | Evidence files you keep |

`reset.sh --yes` and re-running `db-up.sh` interact with these files: see section 15 and [08 Runbook](08-RUNBOOK.md).

## 10. Docker Desktop settings and image pull

| Setting | Value | Why |
|---|---|---|
| Resources, memory | At least 4 GiB (ESTIMATE); about 6 GiB when you also use the `mongo` profile | PostgreSQL container is capped at 512 MiB (`mem_limit: 512m`, `shm_size: 128m`), MongoDB at 1 GiB, plus the Docker VM itself |
| Resources, CPUs | 4 or more (ESTIMATE) | Concurrent scenarios compare timing; fewer cores add noise |
| Disk image size | Default is enough | PostgreSQL volume `pocketbank-w03-pgdata` stays small (a few tens of MiB for the plan lab, ESTIMATE) |
| Database images | Built by Compose | The PostgreSQL and MongoDB images include their initialization scripts |

Pull while online so later runs can be offline:

```bash
# working directory: week-03
docker pull postgres:16
docker pull mongo:7
```

`mongo:7` is needed only for section 12; skip it otherwise. Verify on the Mac that both images have a `linux/arm64` variant
(`docker image inspect postgres:16 --format '{{.Architecture}}'` should print `arm64`). If a pull is blocked by a proxy, see
section 15.

## 11. First run, step by step (all PREDICTED)

All commands run from `week-03`. Every script prints its own header with `--help` where it takes options.

### 11.1 `bash scripts/db-up.sh`

```bash
# working directory: week-03
bash scripts/db-up.sh
```

What it does, in order: refuses to run without Docker; creates `.run/` (mode 700) and, only if absent, generates the
passwords (32 characters) into mode 600 files; starts `docker compose` project `pocketbank-w03` with the passwords passed
through environment variables only; waits up to 90 seconds for the container `pocketbank-w03-db` to be healthy
(`pg_isready -h 127.0.0.1`); then proves the application role can log in through the Compose service name `db`. The first
start runs `db/init/10-roles-and-schemas.sh`, which creates the role `pocketbank_app` (NOSUPERUSER) and the schemas `pocketbank`
and `pocketbank_test` owned by it, revokes database access from `PUBLIC` and grants `pg_monitor` (statement logging is switched
off before the password is set so that it never appears in a log; the password is read with `\getenv`, psql 15 or later).

Predicted ending: a line saying the database is ready on `127.0.0.1:20302`. Verify on the Mac:

```bash
# working directory: week-03
docker ps --filter "name=pocketbank-w03-db" --format "{{.Names}} {{.Status}} {{.Ports}}"
```

Predicted: `pocketbank-w03-db Up ... (healthy) 127.0.0.1:20302->5432/tcp`. The Ports column must show `127.0.0.1`, never `0.0.0.0`.
The init script runs only on the FIRST start of an empty volume; a changed password later needs `reset.sh --yes` (section 15).

### 11.2 `bash scripts/test.sh`

```bash
# working directory: week-03
bash scripts/test.sh
```

What it does: requires the database container, scrubs `POCKETBANK_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` from the
environment, sets `POCKETBANK_TEST_JDBC_URL` to `jdbc:postgresql://127.0.0.1:20302/pocketbank?currentSchema=pocketbank_test`, passes the
password through `PB_DB_PASSWORD` and runs `mvn test` through `_mvn.sh`. Output is copied to `.run/results/test-<timestamp>.txt`.
The tests use the schema `pocketbank_test`, never the schema of the running application.

Predicted (check C-15): `Tests run: 203, Failures: 0, Errors: 0` without MongoDB (161 declared `@Test` methods in 14 classes;
`JdbcTransferContractTest` and `JpaTransferContractTest` run the 43 inherited contract tests each; 117 + 43 + 43 = 203). The
class `MongoTransferContractTest` is SKIPPED unless `POCKETBANK_TEST_MONGO_PASSWORD` is set (`test.sh --mongo`, section 12), and
Surefire's way of counting a class-level skip is UNVERIFIED, so the printed totals may add skipped tests to the 203. The first
build downloads dependencies and takes minutes (ESTIMATE); later runs are faster. Compile errors on the first run are likely and
expected to be small (known defect 22): fix them, record them in [17 Verification](17-VERIFICATION.md), and re-run.

### 11.3 `bash scripts/start.sh`

```bash
# working directory: week-03
bash scripts/start.sh
```

What it does: ensures the database is up (calls `db-up.sh`), builds `target/pocketbank.jar` through
`scripts/_mvn.sh -q -Dmaven.test.skip=true package` when the jar is missing or older than `src/main` or `pom.xml` (the exact
console lines are UNVERIFIED), scrubs the same environment prefixes as `test.sh`, generates a fresh admin token into
`.run/admin-token`, starts the JVM (G1, heap from `POCKETBANK_HEAP`) bound to `127.0.0.1`, writes `.run/pocketbank.pid`,
`.run/port` and `.run/mode`, prints the effective settings (persistence, lab, pool, strategy, isolation, lock order, max
attempts) and waits up to 90 seconds for `/actuator/health`. Flags (all optional): `--persistence jdbc|jpa|mongo`, `--lab`,
`--pool 1..50`, `--heap`, `--port`, `--strategy`, `--isolation`, `--lock-order`, `--max-attempts 1..50`, `--jfr .run/FILE.jfr`.
One application instance at a time: start refuses when `.run/pocketbank.pid` names a live process.

### 11.4 `bash scripts/health.sh`

```bash
# working directory: week-03
bash scripts/health.sh
```

Predicted: lines `base_url=...`, `database_container=...`, `health=UP`, the account list, the reconciliation answer (`ok:true`
after a seed), the admin stats when `.run/admin-token` exists (pool `max` 10), and a final `HEALTHY`; exit status 1 with
`UNHEALTHY: ...` when the application does not answer or no account exists. Nothing is written.

### 11.5 `bash scripts/seed.sh`

```bash
# working directory: week-03
bash scripts/seed.sh
bash scripts/seed.sh --accounts 5 --balance 500000
```

The first call resets the fixture through the admin endpoint (token read from `.run/admin-token`, sent through curl's stdin
configuration, never as an argument) to `ACC-A` and `ACC-B` with 1000000 each. The second creates `ACC-A` .. `ACC-E` with
500000 each. A reset truncates the ledger and transfers of THIS schema only. Predicted answer: `{"accounts":2,"balanceMinor":1000000,"totalMinor":2000000}`.

### 11.6 First transfer and the invariants

```bash
# working directory: week-03
curl -sS -X POST http://127.0.0.1:20301/transfers \
  -H "Content-Type: application/json" -H "Idempotency-Key: setup-check-0001" \
  -d '{"from":"ACC-A","to":"ACC-B","amountMinor":50000}'
bash scripts/db.sh invariants
```

Predicted: HTTP 201 with `replayed:false`, balances 950000 and 1050000 and `attempts:1`; the invariants query prints four `true`
flags and total 2000000. Repeating the curl with the same key returns 200 `replayed:true`.

### 11.7 Stop

```bash
# working directory: week-03
bash scripts/stop.sh
bash scripts/stop.sh --with-db
```

`stop.sh` stops the application only; `--with-db` also stops the database container (data stays in the named volume).

## 12. Optional MongoDB variant (UNVERIFIED)

Everything in this section is UNVERIFIED: no step was executed, the `mongo:7` ARM64 variant, the keyfile mechanism, the replica
set initiation and the driver behaviour are untested (checks C-13, C-14). The variant needs a transaction-capable deployment,
which for MongoDB means a replica set (or sharded cluster): a standalone `mongod` rejects multi-document transactions. The lab
therefore runs a single-node replica set `rs0` with authentication. This says nothing against MongoDB's guarantees: it is the
deployment requirement for multi-document transactions.

```bash
# working directory: week-03
bash scripts/db-up.sh --mongo
bash scripts/test.sh --mongo
bash scripts/start.sh --persistence mongo --lab
bash scripts/db.sh mongo
```

| Step | What happens |
|---|---|
| `db-up.sh --mongo` | Generates the Mongo root password and a 64-character keyfile content into `.run/`, starts the PostgreSQL service and the Compose profile `mongo` (container `pocketbank-w03-mongo`, `127.0.0.1:20303`), waits up to 150 seconds for the node to become PRIMARY (the health check runs `db/mongo/init-replset.sh`, which initiates `rs0` once and exits 0 only for PRIMARY) |
| Container internals | The keyfile content arrives through the environment variable `PB_MONGO_KEYFILE_CONTENT`, is written to `/tmp/keyfile` inside the container with mode 400 and owner `mongodb`, and `mongod --replSet rs0 --keyFile /tmp/keyfile --bind_ip_all` starts; the root user is `pb_mongo_admin` with the generated password |
| `test.sh --mongo` | Sets `POCKETBANK_TEST_MONGO_PASSWORD` from the file so `MongoTransferContractTest` stops being skipped; predicted 247 executions (203 + 43 inherited + 1) |
| `start.sh --persistence mongo` | The URI carries no password; the password comes from `PB_MONGO_ROOT_PASSWORD`; authentication database `admin` |
| `db.sh mongo` | Runs `mongosh` inside the container, password through the environment |
| S03-12 | SKIPPED (not passed) when the Mongo container is not up |

Honest limits (known defects 17, 53): the application uses the Mongo root user of a lab container (no least privilege, no
TLS, loopback only); the non-transactional option reports isolation `NONE`; the MongoDB variant has no foreign keys, no check
constraints and no append-only trigger, so `INV-IMMUTABLE` is not enforced there ([03 Architecture](03-ARCHITECTURE.md), [04
Concepts](04-CONCEPTS.md)).

## 13. Ports, paths, disk and memory

| Port | Use | Bound to | Check |
|---|---|---|---|
| 20301 | Application | `127.0.0.1` | `lsof -nP -iTCP:20301 -sTCP:LISTEN` |
| 20302 | PostgreSQL 16 (container 5432) | `127.0.0.1` | `lsof -nP -iTCP:20302 -sTCP:LISTEN` |
| 20303 | MongoDB 7 (profile `mongo`, UNVERIFIED) | `127.0.0.1` | `lsof -nP -iTCP:20303 -sTCP:LISTEN` |

Predicted: the listening address in `lsof` is `127.0.0.1`, never `*`. Port numbers follow the repository rule
`20000 + week x 100 + n` ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md)).

Connection budget (ESTIMATE, arithmetic only): PostgreSQL `max_connections=100`; the application pool is 10 (`--pool` up to 50);
a test run adds its own small pools; `db.sh` and `psql` sessions add one each. Raising `--pool` towards 50 plus a second client
JVM stays below 100, but a larger pool does not make hot-row transfers faster: it can make lock contention worse
([04 Concepts](04-CONCEPTS.md), [19 Capacity planning](19-CAPACITY-PLANNING.md)).

| Resource | ESTIMATE |
|---|---|
| Disk: images | postgres:16 about 0.4 GiB, mongo:7 about 0.9 GiB; Maven repository 0.5 GiB or more |
| Disk: data | PostgreSQL volume `pocketbank-w03-pgdata`, MongoDB volume `pocketbank-w03-mongodata`; both small unless a long load run |
| Memory | PostgreSQL 512 MiB cap, MongoDB 1 GiB cap (profile only), JVM heap 512 MiB plus metaspace and threads, Maven build about 1 GiB peak |

macOS specifics: use the system `bash` (3.2) for scripts; the scripts avoid bash 4 features. `date`, `sed`, `stat` and `ps` are
BSD versions with different flags from GNU; the scripts use portable forms (verify on the Mac, check C-16). Quote every path:
the repository path contains a space.

## 14. Verification checklist for this setup

| Step | Command | Predicted result | Result (fill in) |
|---|---|---|---|
| 1 | `uname -m` | `arm64` | |
| 2 | `docker compose version` | Compose v2 | |
| 3 | `java -version` | 21 | |
| 4 | `mvn -v` | 3.9.x on Java 21 | |
| 5 | syntax check loop (section 8) | no `SYNTAX ERROR` | |
| 6 | `bash scripts/db-up.sh` | ready on `127.0.0.1:20302`, container healthy | |
| 7 | `bash scripts/test.sh` | 203 executions, 0 failures, 0 errors | |
| 8 | `bash scripts/start.sh` then `health.sh` | UP, pool max 10 | |
| 9 | `bash scripts/seed.sh` | 2 accounts, total 2000000 | |
| 10 | first transfer, `db.sh invariants` | 201, four `true` flags | |
| 11 | `lsof` on 20301 and 20302 | `127.0.0.1` only | |
| 12 | `bash scripts/run-scenario.sh list` | 12 scenarios | |
| 13 | optional: Mongo steps in section 12 | UNVERIFIED | |

## 15. Troubleshooting

| Symptom | Likely cause | What to do |
|---|---|---|
| `Cannot connect to the Docker daemon` | Docker Desktop is not running | Start it, wait, rerun `docker info` |
| `db-up.sh` stops: port 20302 is already in use | Another PostgreSQL or a stale container | `lsof -nP -iTCP:20302 -sTCP:LISTEN`; stop the other process, or `docker compose -p pocketbank-w03 down` (check C-08) |
| Container never becomes healthy in 90 s | Low memory, image still pulling, init script failure | `docker logs pocketbank-w03-db`; raise Docker Desktop memory; check C-03 |
| Init script failed: `\getenv` unknown | psql older than 15 inside the image (a pinned older tag) | Use `postgres:16` as in `compose.yaml` (AS-03) |
| `password authentication failed for user "pocketbank_app"` | `.run/db-app-password` no longer matches the volume (the init script ran with the old password) | Preserve nothing you need, then `bash scripts/reset.sh --yes` (removes volumes) and `db-up.sh` again |
| `invalid target release: 21` | Wrong JDK on `PATH` or `JAVA_HOME` | Section 6 |
| Compile errors mentioning moved packages | Spring Boot 4 / Spring 7 / Jackson 3 / Hibernate 7 API moves | Fix, record in [17 Verification](17-VERIFICATION.md) (known defect 22) |
| `mvn` cannot resolve dependencies | Offline or proxy | Connect once; `mvn -U dependency:go-offline`; check proxy settings in `~/.m2/settings.xml` |
| Tests fail at start: cannot connect | Database not up, wrong password file | `bash scripts/db-up.sh` first; an unreachable database fails the tests by design, it never skips them |
| `Tests run` is not 203 | Surefire counts the skipped Mongo class differently, or a test did not compile | Compare per class with [10 Testing](10-TESTING.md); record under check C-15 |
| `start.sh`: another instance is running | `.run/pocketbank.pid` names a live process | `bash scripts/stop.sh` |
| `/actuator/health` never `UP` | Database unreachable or password mismatch | `tail -n 50 .run/logs/pocketbank.log`; Hikari `initialization-fail-timeout` is 10 s |
| Admin calls answer 503 `admin_disabled` | Started outside `start.sh` without `PB_ADMIN_TOKEN` | Start through `start.sh` (it sets the token) |
| `/lab/*` answers 404 `not_found` | Lab mode is off | `bash scripts/start.sh --lab` |
| Scenario exits 2 "precondition not met" | Wrong mode for a dependent scenario | Start the mode the header names (section 3, [09 Scenarios](09-SCENARIOS.md)) |
| MongoDB container unhealthy | Keyfile, replica-set or memory problem (UNVERIFIED) | `docker logs pocketbank-w03-mongo`; `reset.sh --yes` and `db-up.sh --mongo` again |

## 16. Cleanup

```bash
# working directory: week-03
bash scripts/stop.sh --with-db
bash scripts/reset.sh --yes
```

`reset.sh --yes` is destructive and says so: it stops the application, runs `docker compose down` for project `pocketbank-w03`,
removes the volumes `pocketbank-w03-pgdata` and `pocketbank-w03-mongodata`, and deletes the generated files under `.run/`. It
touches no other Compose project. Without `--yes` it does nothing. Copy `.run/results/` first if you want to keep evidence.
