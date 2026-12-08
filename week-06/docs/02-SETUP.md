# 02 - Setup (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. No command in this file has been run. Where a fact depends on a tool version, a macOS behaviour, Docker, PostgreSQL, Maven resolution, ArchUnit, a JDK output format or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour, it is marked UNVERIFIED or "verify on the Mac" and names a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).
Predicted outputs are labelled PREDICTED. Every size and time is an ESTIMATE. Every result column below is BLANK until you fill it.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [17 Verification](17-VERIFICATION.md) |
repository guide: [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (port table, resource budget, troubleshooting basics). "Known defect N" means "[17 section 8](17-VERIFICATION.md) item N".

Contents: 1 Two parts, two machines, 2 Part A (finished), 3 Part B in order, 4 Software inventory, 5 Install what is missing, 6 The JAVA_HOME trap, 7 The Maven wrapper (not committed), 8 Verify the toolchain, 9 The optional .env file, 10 Disk, memory and time,
11 First run step by step, 12 First-run checklist and the evidence to paste back, 13 Every script: usage, effect, exit status, 14 The .run layout, 15 Ports, paths and checks, 16 Verification checklist for this setup, 17 Troubleshooting, 18 Cleanup.

---

## 1. Two parts, two machines

| Part | Machine | What happens | What must not happen |
|---|---|---|---|
| A. Office generation | Restricted text-generation machine | Source, tests, scripts, scenarios, Compose file and documents are written as files | Building, running, installing anything, executing any script, claiming any result |
| B. Personal execution | Your Apple Silicon Mac | You install only what is missing, build, test, start the database and the four variants, run the scenarios and record results | Skipping verification, using `sudo` for anything in this repository, exposing a listener beyond `127.0.0.1`, putting a database password on a command line, in a URL or in a document, copying `.run/` or `docker inspect` output into a ticket |

Week 06 needs JDK 21, Maven, curl and bash for everything except the database; Docker with Compose v2 is needed for PostgreSQL 16, which the layered variant, the `jdbc` adapters of the other three, and scenarios S06-01..07 and S06-10 require (layered has no memory adapter by design, known defect 23).
The offline parts (build, `bash scripts/test.sh`, S06-08, S06-09, S06-11, S06-12 and the clean, hexagonal and onion variants on `memory`) need no Docker. Four applications and one database can run at the same time, all on `127.0.0.1`. The folder name of the curriculum contains a space (`senior -architect`): always quote paths.

## 2. Part A: office generation (finished)

What exists in `senior-architect/week-06/`:

| Item | Content |
|---|---|
| Builds | four independent Maven builds `variants/layered|clean|hexagonal|onion/pom.xml`: parent `spring-boot-starter-parent` 4.0.0 pinned (UNVERIFIED, check C-01), Java 21, starters `webmvc`, `jdbc`, `actuator`, PostgreSQL driver (runtime scope), `test` (test scope), ArchUnit core 1.4.1 (test scope, UNVERIFIED, C-02), `build-helper-maven-plugin` 3.6.0 adding `contract/src/test/java` as a test source root (UNVERIFIED, C-03), `finalName` `pocketbank-<variant>`, surefire `forkCount` 1 and `reuseForks` true; no parent POM shared, no aggregation, no wrapper, no Mockito, no Spring Data, no JPA |
| Main sources | `variants/<name>/src/main/java/com/senior/pocketbank/**`: layered 46 files, clean 73, hexagonal 59, onion 69 (247 in total; counted while writing this document, the Compare tool is authoritative); `src/main/resources/application.properties` and `db/schema.sql` in each |
| Tests | `variants/<name>/src/test/java/**`: 106 files in the four variants (layered 20, clean 33, hexagonal 31, onion 22, including probe and support classes), 497 declared `@Test` methods of their own (layered 92, clean 161, hexagonal 132, onion 112), plus the shared suite `contract/src/test/java/.../ContractSuite.java` (48 declared tests) run once per variant; all PREDICTED to pass, none executed |
| Database | `compose.yaml` (project `pocketbank-w06`, `postgres:16`, `127.0.0.1:20605`), `db/init/10-roles-and-schemas.sh` (role and four schemas) |
| Tool | `tools/Compare.java` (single-file JDK program, no build step) |
| Scripts | `scripts/` (12 files: `lib`, `build`, `start`, `stop`, `health`, `test`, `db-up`, `db-down`, `reset`, `compare`, `run-scenario`, `tool`), `scenarios/` (12 files `S06-01.sh` .. `S06-12.sh`), `env.example`, `.gitignore`, `.gitattributes` |
| Documents | `README.md`, `SCENARIO_COVERAGE.md`, `docs/01` .. `docs/22`, `docs/adr/` (an index plus ADR-001 .. ADR-016), `GENERATION_BRIEF.md` (the design contract) |

What was deliberately not done, and why:

| Not done | Why | Consequence for you |
|---|---|---|
| No compilation | No build tool was permitted on the generation machine | Compile errors are possible, especially Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 package and API moves and the ArchUnit API names (checks C-01, C-02, C-03) |
| No dependency resolution | Offline generation | The first build needs internet access; Spring Boot 4.0.0 might not resolve (known defect 13: pin 4.0.3 if it does not) |
| No test run | Same | "497 own tests plus the shared suite pass" is a PREDICTION; the concurrency test, the ArchUnit probes and the jdbc tests are the likeliest to need attention (checks C-02, C-12, C-13) |
| No script run, no `bash -n` | Same | bash 3.2 compatibility and macOS tool behaviour (`ps -p`, `lsof`, `/dev/tcp`, `od`) are unverified (check C-04, known defect 21) |
| No Docker run | Same | The image pull, the init script (psql 15+ `\getenv`, `\if`), the health check and the login check are unexecuted (check C-10) |
| No Maven wrapper | Wrapper files are generated artefacts and are never fabricated | Optional: generate on the Mac (section 7); the scripts use your installed `mvn` |
| No `.env.example` file | The generation tool refuses paths that start with `.env` | The template is `env.example`; copy it to `.env` if you want it (section 9) |
| No measurements | Nothing ran | Every result table in the documents is blank |

To move the folder to the Mac, copy the whole `senior-architect/` directory (for example from a Git repository you own). `.gitattributes` keeps `*.sh`, `*.sql`, `*.yaml`, `*.properties`, `*.java`, `*.md`, `*.xml` and `env.example` on LF line endings so the scripts and the init script run on macOS and inside the container even when the files were checked out on Windows.

## 3. Part B: personal execution, in order

1. Verify the toolchain (section 8). Reuse what is installed from the earlier weeks (JDK 21, Maven, curl, Docker); do not reinstall a tool that already works.
2. Check the shell syntax of the 25 shell files (section 8).
3. `bash scripts/build.sh all` (first build, needs internet; section 11.1).
4. `bash scripts/test.sh all` (offline suites; section 11.2). Optional: the database tests (section 11.2).
5. `bash scripts/db-up.sh` (section 11.3), then `bash scripts/start.sh --variant <name> --lab` for each variant and `bash scripts/health.sh` (sections 11.4 and 11.5), then the first requests (section 11.6).
6. `bash scripts/run-scenario.sh list`, then one scenario at a time ([09 Scenarios](09-SCENARIOS.md)); finally `bash scripts/run-scenario.sh all` (with the database up).
7. Fill the checklist of section 12, record results in [11 Performance](11-PERFORMANCE.md) and [17 Verification](17-VERIFICATION.md); stop with `bash scripts/stop.sh all` and `bash scripts/db-down.sh`.

## 4. Software inventory

| Software | Needed version | Why | Check |
|---|---|---|---|
| macOS on Apple Silicon | any currently supported release (ESTIMATE: 13 or later) | target machine; the system bash 3.2 runs the scripts | `uname -m` prints `arm64` |
| JDK | 21 (Temurin, Corretto, Zulu or similar) | compiler, runtime and the Compare tool; the scripts accept major version 21 only | `java -version` |
| Maven | 3.9.x | four independent builds and the tests (no wrapper is committed) | `mvn -v` |
| curl | any macOS version | requests, health checks, scenarios | `curl --version` |
| bash | the system 3.2 | all scripts (no associative arrays, no `mapfile`) | `/bin/bash --version` |
| Docker Desktop (or a Compose-compatible runtime) with the `docker compose` v2 plugin | any current release | PostgreSQL 16 for layered, the `jdbc` adapters and S06-01..07, S06-10; the scripts need `docker` and `docker compose version` | `docker version`, `docker compose version` |
| `postgres:16` image | multi-architecture (ARM64 variant for Apple Silicon; verify on the Mac) | the database container | `docker manifest inspect postgres:16` or, after the pull, `docker image inspect --format '{{.Architecture}}' postgres:16` |
| `lsof` or `netstat` | part of macOS | S06-11 reads the listening address from one of them; `lsof` also gives the owner hint when a port is busy | `lsof -v` |
| `od`, `tr`, `awk`, `sed`, `grep`, `find`, `date`, `ps`, `mktemp`, `openssl` (optional) | part of macOS (BSD versions) | secret generation (`openssl rand -hex 24`, else `od` on `/dev/urandom`) and parsing in the scripts | none |
| git | optional | version control of your results (never commit `.run/`) | `git --version` |
| `psql` on the host, a database GUI | NOT needed | the scripts run `psql` inside the container; a host client is optional (never put the password on its command line) | none |
| ArchUnit, Spring Boot, PostgreSQL JDBC driver | downloaded by Maven | resolved on the first build (UNVERIFIED, C-01, C-02) | `bash scripts/build.sh all` |

Nothing is installed by any script. Install a missing tool yourself, from its official source or `brew`, after checking the vendor's instructions.

## 5. Install what is missing

| Tool | Suggested route | Notes |
|---|---|---|
| JDK 21 | `brew install --cask temurin@21` or another vendor's installer | Several JDKs can coexist; section 6 shows how to pick one for this shell only |
| Maven | `brew install maven` | 3.9.x |
| Docker | Docker Desktop for Mac (Apple Silicon) or a runtime you already use | give the VM at most 6-8 GB in total across all labs ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section on the resource budget); this week needs one 512 MB container |
| curl, lsof, od | Already on macOS | none |

## 6. The `JAVA_HOME` trap

The scripts never read or change `JAVA_HOME`: they call whatever `java` is first on `PATH` and require its major version to be 21 (`require_java21`; an ambient `JAVA_TOOL_OPTIONS` "Picked up" line is tolerated). Maven, however, uses `JAVA_HOME` when it is set.
A shell where `JAVA_HOME` points at another JDK (for example 17) makes `mvn` compile with the wrong release and fail with `invalid target release: 21` or a class-version error, while `java -version` says 21. Check and, for this shell only, select 21:

```bash
# working directory: any
/usr/libexec/java_home -V
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
java -version
mvn -v
```

`mvn -v` must print Java version 21 and Maven 3.9.x. Do not add the `export` to a shared profile on the advice of this document; setting it per shell avoids surprising other projects. (Verify on the Mac: `java_home` output formats vary.) If you prefer, put the JDK 21 `bin` directory first on `PATH` for this shell and leave `JAVA_HOME` unset.
The applications themselves are started by `start.sh` with a cleaned environment (only `PATH`, `HOME`, `LANG`, `TMPDIR`), so a `JAVA_HOME`, `JAVA_TOOL_OPTIONS` or `SPRING_*` in your shell cannot change how a variant behaves at run time.

## 7. The Maven wrapper (not committed)

```bash
# working directory: week-06/variants/clean   (or any variant; each build is independent)
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

This creates `mvnw`, `mvnw.cmd` and `.mvn/` inside that variant. The scripts call `mvn -f variants/<name>/pom.xml` directly (`build.sh`, `test.sh`) and do not use a wrapper, so it is optional. Verify on the Mac: the plugin version resolved by `wrapper:wrapper`.

## 8. Verify the toolchain

```bash
# working directory: week-06
uname -m
java -version
mvn -v
curl --version | head -n 1
/bin/bash --version | head -n 1
docker version --format '{{.Server.Version}}'
docker compose version
```

PREDICTED: `arm64`; `openjdk version "21...`; Maven 3.9.x with Java 21; a curl version line; `GNU bash, version 3.2...`; a Docker server version; a Compose v2 version line (formats: verify on the Mac).

Shell syntax check of all 25 shell files (12 in `scripts/`, 12 in `scenarios/`, 1 init script). Check C-04:

```bash
# working directory: week-06
for f in scripts/*.sh scenarios/*.sh db/init/*.sh; do /bin/bash -n "$f" || echo "SYNTAX ERROR: $f"; done
echo "syntax check finished"
```

PREDICTED: no `SYNTAX ERROR` line. `bash -n` only parses; it cannot find a wrong variable name or a feature that the system bash 3.2 lacks at run time, which is why the loop uses `/bin/bash`. The init script runs inside the container under the image's own shell, not under macOS bash 3.2. Verify on the Mac.

Check that the Compare tool starts on your JDK (no build step, no files written):

```bash
# working directory: week-06
java tools/Compare.java --help
```

PREDICTED: the usage text and exit status 0 (check C-17).

## 9. The optional `.env` file

`env.example` holds ONE non-secret tunable. `scripts/lib.sh` reads exactly that key from `.env` (line by line, never sourced as shell code); an exported variable always wins over the file, and a command-line flag of `start.sh` wins over both.

```bash
# working directory: week-06
cp env.example .env
```

| Key | `env.example` value | Meaning |
|---|---|---|
| `PB_HEAP` | `256m` | `-Xmx` of each application JVM started by `start.sh` (the flag `--heap` wins) |

A value may contain only letters, digits, dot, underscore and dash; anything else is ignored with a log line. `.env` is git-ignored. It holds NO secret: the scripts ignore `PB_DB_PASSWORD` and `PB_DB_ADMIN_PASSWORD` if you put them there (the database passwords are generated into `.run/` by `db-up.sh`). Full detail: [07 Configuration](07-CONFIGURATION.md).

## 10. Disk, memory and time (ESTIMATE, nothing measured)

| Item | ESTIMATE | Basis |
|---|---|---|
| Maven repository additions (`~/.m2`) | a few hundred MB (Spring Boot 4, Tomcat, Jackson 3, ArchUnit, the PostgreSQL driver, surefire and the plugins; shared across the four builds and with other weeks) | the four poms use the same dependency set |
| Four repackaged jars | roughly 25 to 45 MB each | Spring Boot fat jars with the JDBC and web starters |
| `postgres:16` image and volume | about 0.4 to 0.5 GB for the image, tens of MB for the volume | the data is two accounts and a few transfers |
| Heap | 4 x `-Xmx256m` (default) | `start.sh --heap` or `PB_HEAP` change it; resident size per JVM is larger than the heap (class metadata, threads) and is UNMEASURED |
| Container | `mem_limit: 512m`, `shm_size: 128m` | `compose.yaml` |
| First `bash scripts/build.sh all` | about 3 to 10 minutes (four builds, dependency download) | network-bound on the first run; later runs are faster |
| `bash scripts/test.sh all` | about 3 to 10 minutes offline | four Maven test runs, Spring contexts, 689 declared executions with a database (ESTIMATE, section 11.2) |
| `bash scripts/run-scenario.sh all` | about 21 to 50 minutes | sum of the scenario header ESTIMATES (S06-01 1-2, S06-02 1-2, S06-03 1-2, S06-04 1-3, S06-05 2-4, S06-06 2-4, S06-07 2-4, S06-08 3-8, S06-09 2-6, S06-10 1-2, S06-11 2-5, S06-12 3-8 minutes) |

Measure instead of trusting these: `docker stats --no-stream` for the container and `ps -o rss= -p <pid>` for a JVM.

---

## 11. First run, step by step (all PREDICTED)

All commands run from `week-06`. Lines starting with `[pocketbank]` go to standard error.

### 11.1 `bash scripts/build.sh all`

```bash
# working directory: week-06
bash scripts/build.sh all
```

Needs internet access on the first run. For each variant it runs `mvn -q -f variants/<name>/pom.xml -Dmaven.test.skip=true package` (tests are neither compiled nor run here, so a broken test source cannot block the lab jars, known defect 21), checks that `variants/<name>/target/pocketbank-<name>.jar` exists, and touches it. A failed variant does not stop the others; the script names every failed variant at the end.

PREDICTED (the last lines):

```text
[pocketbank] layered: artefact ok:      variants/layered/target/pocketbank-layered.jar
[pocketbank] clean: artefact ok:      variants/clean/target/pocketbank-clean.jar
[pocketbank] hexagonal: artefact ok:      variants/hexagonal/target/pocketbank-hexagonal.jar
[pocketbank] onion: artefact ok:      variants/onion/target/pocketbank-onion.jar
[pocketbank] build complete: layered clean hexagonal onion
```

Exit 0. A single variant: `bash scripts/build.sh clean`. If Spring Boot 4.0.0 or a starter does not resolve (check C-01), see section 17; if the ArchUnit dependency or the `build-helper-maven-plugin` does not resolve (checks C-02, C-03) the build can fail here too, because Maven resolves test-scope dependencies and runs the plugin execution (phase `generate-test-sources`) even when test compilation is skipped (verify on the Mac); the contract sources are only compiled by `test.sh`, so a compile error in `contract/` or in a test shows up in section 11.2, not here.

### 11.2 `bash scripts/test.sh all`

```bash
# working directory: week-06
bash scripts/test.sh all
```

The default run is OFFLINE: every ambient `PB_DB_PASSWORD` is removed from the environment, so the tests that need a database are skipped and the numbers are reproducible. The Spring tests start their OWN servers on random ports (memory adapter) and do not collide with ports 20601..20604; a running variant is not touched.
For each variant the script runs `mvn -q -f variants/<name>/pom.xml test`, saves the output under `.run/results/`, adds up only the surefire report files written by THIS run and prints:

```text
variant=clean tests_run=N failures=N errors=N skipped=N
variant=clean maven_exit_status=N
total tests_run=N failures=N errors=N skipped=N
```

PREDICTED: `failures=0 errors=0` everywhere. ESTIMATE of the counts (declared methods read from the files; the shared `ContractSuite` has 48 declared tests and runs once per variant; how surefire reports a class-level skip is not predictable, known defect 15, so `tests_run` and `skipped` may differ):

| Variant | Own declared | Contract | Declared in total | Skipped offline (declared) | Executed offline (ESTIMATE) |
|---|---|---|---|---|---|
| layered | 92 | 48 | 140 | 71: `VariantContractTest` 48, `JdbcAdapterTest` 9, `TransferServiceJdbcAdapterTest` 14 | 69 |
| clean | 161 | 48 | 209 | 6: `JdbcAdapterTest` | 203 |
| hexagonal | 132 | 48 | 180 | 12: `JdbcAdapterTest` | 168 |
| onion | 112 | 48 | 160 | 9: `JdbcAdapterTest` | 151 |
| total | 497 | 192 | 689 | 98 | 591 |

If surefire reports one skipped container per skipped class instead of one per method, `skipped` would read layered 3, clean 1, hexagonal 1, onion 1. The blank result table is in [10 Testing](10-TESTING.md). Run one subset at a time:

```bash
# working directory: week-06
bash scripts/test.sh clean -- -Dtest='*PlainTest'
bash scripts/test.sh all -- -Dtest=ArchitectureTest
bash scripts/test.sh onion -- -Dtest=ArchitectureViolationProbeTest
```

Only `-Dname=value` and the flags `-q -B -e -o` are accepted after `--`; a refused argument exits 2. With `-Dtest` the script adds `-Dsurefire.failIfNoSpecifiedTests=false`.

Optional, with the database up (section 11.3): `bash scripts/test.sh all --with-db`. It hands `.run/db-password` to Maven as the environment variable `PB_DB_PASSWORD` (environment only, never a command line), so the database tests run. WARNING: those tests reset the fixture of each variant's schema through the application (`resetFixture`, `POST /lab/reset`), so the lab data in `pb_layered`, `pb_clean`, `pb_hexagonal` and `pb_onion` is replaced by the fixture. Stop running variants first.
The database tests are guarded only by the environment variable: with `--with-db` and no database they fail instead of skipping (the script checks the TCP port first and refuses, but a database that is up and rejects the password still fails, known defect 15).

### 11.3 `bash scripts/db-up.sh`

```bash
# working directory: week-06
bash scripts/db-up.sh
```

What it does: needs `docker` and `docker compose` v2; generates `.run/db-admin-password` and `.run/db-password` (48 hex characters each, mode 600, only when missing); refuses when something that is not this project's container already uses `127.0.0.1:20605`; runs `docker compose -p pocketbank-w06 -f compose.yaml up -d` with the passwords in the ENVIRONMENT only; waits at most 90 s for the container health check;
then logs in as `pocketbank_app` from inside the container over the compose service name `db` (a non-loopback address, so `pg_hba` asks for the password) and checks that the four schemas exist. The first start pulls `postgres:16` (needs internet) and runs the init script once.

PREDICTED:

```text
[pocketbank] generated db-admin-password (mode 600; never printed)
[pocketbank] generated db-password (mode 600; never printed)
[pocketbank] starting the database: docker compose -p pocketbank-w06 up -d
[pocketbank] database ready: 127.0.0.1:20605 database pocketbank (container pocketbank-w06-db, role pocketbank_app, schemas pb_layered pb_clean pb_hexagonal pb_onion; secrets in .run/, never printed)
```

Exit 0. Running it again is idempotent (the files and the container are reused). If the login check fails, the message names the two causes (init script failed, or a stale volume initialised with older passwords) and the remedy `bash scripts/db-down.sh --volumes` then `bash scripts/db-up.sh` (check C-10). The two secret files are never printed: do not `cat` them into a chat.

### 11.4 `bash scripts/start.sh --variant ... --lab`

```bash
# working directory: week-06
bash scripts/start.sh --variant layered --lab
bash scripts/start.sh --variant clean --lab
bash scripts/start.sh --variant hexagonal --lab
bash scripts/start.sh --variant onion --lab
```

Each call validates its options first (before anything is built or stopped), builds the variant's jar if it is missing or stale (`ensure_built`), stops a running instance of THE SAME variant, refuses when the port is used by a process that is not ours, starts `java -Xmx256m -jar variants/<name>/target/pocketbank-<name>.jar` in the background with a cleaned environment, and waits at most 60 s for `GET /actuator/health`.
PREDICTED standard error for layered (the persistence default of layered is `jdbc`; the other three default to `memory`):

```text
[pocketbank] effective variant         = layered
[pocketbank] effective persistence     = jdbc (default for layered)
[pocketbank] effective lab endpoints   = true
[pocketbank] effective heap            = 256m  (source: script default)
[pocketbank] effective port            = 20601 (127.0.0.1 only, cleartext HTTP)
[pocketbank] database password         = from .run/db-password, handed to the JVM as environment variable PB_DB_PASSWORD only (never printed)
[pocketbank] ignored inherited variables: none
[pocketbank] pid <n>, log .run/layered.log (stop with: bash scripts/stop.sh layered)
```

and on standard output `started variant=layered persistence=jdbc lab=true url=http://127.0.0.1:20601`. For clean, hexagonal and onion the persistence line reads `memory (default for clean)` and there is no password line. These lines are the PREDICTED text (verify on the Mac). Layered started without the database prints `persistence jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh` or `... needs the database on 127.0.0.1:20605, which does not answer: bash scripts/db-up.sh` and exits 1;
layered with `--persistence memory` exits 1 with the sentence that names `@Transactional`, the JDBC transaction manager and ADR-003/ADR-007 (this refusal is the finding of the week, S06-06).

### 11.5 `bash scripts/health.sh`

```bash
# working directory: week-06
bash scripts/health.sh
```

PREDICTED:

```text
variant=layered port=20601 app=UP persistence=jdbc lab=true
variant=clean port=20602 app=UP persistence=memory lab=true
variant=hexagonal port=20603 app=UP persistence=memory lab=true
variant=onion port=20604 app=UP persistence=memory lab=true
database=listening port=20605
HEALTHY
```

Exit 0. Exit 1 when a started variant does not answer UP (log: `.run/<variant>.log`); exit 2 when nothing selected is running. The `database=` line is a TCP check only; it does not log in.

### 11.6 First requests

```bash
# working directory: week-06
curl -sS http://127.0.0.1:20602/lab/info; echo
curl -sS http://127.0.0.1:20602/api/v1/accounts; echo
curl -sS -i -X POST http://127.0.0.1:20602/api/v1/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: setup-demo-0001' -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -sS -i -X POST http://127.0.0.1:20602/api/v1/transfers -H 'Content-Type: application/json' -H 'Idempotency-Key: setup-demo-0001' -d '{"fromAccount":"ACC-A","toAccount":"ACC-B","amountMinor":10000}'
curl -sS http://127.0.0.1:20602/api/v1/audit/summary; echo
```

PREDICTED: `/lab/info` `{"variant":"clean","persistence":"memory","transactionPlacement":"use case calls the TransactionBoundary port (owned by the use-case ring)","failureAt":"NONE","labEnabled":true}`;
the account list with `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer" at 100000; the first transfer `201` with `"transferId":"TRF-000001"`, `"status":"COMPLETED"`, `"fromBalanceMinor":90000`, `"toBalanceMinor":110000` and a UTC `createdAt` (ILLUSTRATIVE); the second `200` with the header `Idempotent-Replay: true` and the same body;
the audit `{"accounts":2,"totalMinor":200000,"openingTotalMinor":200000,"balanced":true,"transfers":1,"ledgerEntries":2}`. The same four calls against ports 20601, 20603 and 20604 are PREDICTED to give the same status codes and the same bodies except the timestamp and, for `/lab/info`, the variant, persistence and placement.

### 11.7 One scenario, then all of them

```bash
# working directory: week-06
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S06-09
bash scripts/run-scenario.sh all
```

`list` prints one line per scenario. A single run uses what is ALREADY running and exits 2 with one explanatory line when a precondition is missing (nothing was asserted). `all` stops every variant before each scenario and after the last one, does NOT start the database, and counts exit 2 as FAIL, so run `bash scripts/db-up.sh` first (known defect 21).
PREDICTED last line of `all` after a clean run on the Mac: `passed=12 failed=0 skipped=0 total=12`. Each scenario's last line is `scenario_result=PASS|FAIL|SKIPPED assertions=N failed=M`; output is kept in `.run/results/last-<id>.txt`.

### 11.8 Stop and clean up

```bash
# working directory: week-06
bash scripts/stop.sh all
bash scripts/db-down.sh
```

PREDICTED: one `[pocketbank] <variant>: stopping pid N (SIGTERM)` and one `[pocketbank] <variant>: stopped` line per running variant (a second run prints `not running (no pid file)` and exits 0), then `removing the container (the volume pocketbank-w06-pgdata is kept)` and `done`. `bash scripts/db-down.sh --volumes` also deletes the data volume.

---

## 12. First-run checklist and the evidence to paste back

Fill the last column on the Mac. "Expected" is a PREDICTION from the code.

| # | Step | Expected | Check | Result (blank) |
|---|---|---|---|---|
| 1 | `uname -m`, `java -version`, `mvn -v`, `docker compose version` | `arm64`; Java 21; Maven 3.9.x on Java 21; a Compose v2 line | C-04 | |
| 2 | `for f in scripts/*.sh scenarios/*.sh db/init/*.sh; do /bin/bash -n "$f"; done` | no syntax error | C-04 | |
| 3 | `bash scripts/build.sh all` | exit 0; four jars | C-01, C-03, C-04 | |
| 4 | `bash scripts/test.sh all` | `failures=0 errors=0`; `tests_run` about 591 in total, `skipped` about 98 (or 6) | C-02, C-05, C-13, C-14, C-19 | |
| 5 | `bash scripts/db-up.sh` | `database ready: ...`, exit 0 | C-10 | |
| 6 | `bash scripts/start.sh --variant <name> --lab` for the four variants | four `started ...` lines; no password printed | C-04, C-18 | |
| 7 | `bash scripts/health.sh` | the four lines, `database=listening`, `HEALTHY`, exit 0 | C-04 | |
| 8 | the standard transfer on each port, then the same request again | `201` then `200` with `Idempotent-Replay: true`; 90000 and 110000 | C-06, C-08 | |
| 9 | `curl -sS http://127.0.0.1:<port>/lab/info` for each port | four different `transactionPlacement` texts | C-17 | |
| 10 | `bash scripts/compare.sh --format table` | `inner_spring_imports` above 0 for layered and 0 for the other three | C-17 | |
| 11 | `ps eww -p <pid>` of one JVM as your own user (do NOT paste the output) | the variable name `PB_DB_PASSWORD` appears in the environment of a jdbc variant: answer yes or no; the argument list shows no password | C-18 | |
| 12 | `bash scripts/run-scenario.sh S06-02` | `scenario_result=PASS` | C-07, C-09 | |
| 13 | `bash scripts/run-scenario.sh all` | `passed=12 failed=0 skipped=0 total=12` | C-05 to C-16 | |
| 14 | `bash scripts/stop.sh all`, `bash scripts/health.sh`, `bash scripts/db-down.sh` | exit 0, then exit 2, then exit 0 | C-04 | |

What to paste back as evidence (everything below is safe to share; none of it contains a secret):

1. The output of step 1 (four commands), step 2 (`syntax check finished` and any `SYNTAX ERROR` line), and the last ten lines of step 3.
2. The last lines of step 4 (`variant=... tests_run=... failures=... errors=... skipped=...` per variant, `maven_exit_status=...` and the `total` line), and the names of any failing test classes with the first failure message.
3. The output of steps 5, 6 and 7 (the `[pocketbank] effective ...` lines, the `started ...` lines, the `database ready` line, the health lines). They contain no secret.
4. The status lines and headers of step 8 (`curl -i` shows them; the bodies are fictional) and the four `/lab/info` lines of step 9.
5. The Compare table of step 10.
6. The `passed=... failed=... skipped=... total=12` summary table of step 13, and for any FAIL the file `.run/results/last-<id>.txt` of that scenario (it contains no secret).
7. The answer to step 11 in one word. Do not paste the `ps` output itself: it contains the environment of the JVM.

What NOT to paste anywhere (a ticket, a chat, a commit): the files `.run/db-password` and `.run/db-admin-password`, the output of `ps eww`, `env`, `printenv` or `docker inspect pocketbank-w06-db` (the container environment shows both passwords), `docker compose config` output, a heap dump or a Java Flight Recorder file, and a copy of `.run/` as a whole.
The passwords are 48 random hex characters generated once per lab (they stay the same until you delete the files and the volume), so treat them as live for as long as the container exists.

---

## 13. Every script: usage, effect, exit status

All scripts are run as `bash scripts/<name>.sh` from `week-06` (they find the project folder themselves, so any working directory works). `-h` or `--help` prints the header comment of the script. None needs `sudo`, none touches anything outside the project folder (and the Compose project `pocketbank-w06`), none installs software. Details of every flag: [07 Configuration](07-CONFIGURATION.md).

| Script | Usage | Effect | Exit status |
|---|---|---|---|
| `lib.sh` | sourced by the others, never executed | helpers, paths, assertions, the environment scrub; sets `umask 077`; reads `.env` for `PB_HEAP` only | n/a |
| `build.sh` | `bash scripts/build.sh [layered\|clean\|hexagonal\|onion\|all]` | `mvn -q -f variants/V/pom.xml -Dmaven.test.skip=true package` per variant, then checks and touches the jar | 0 built; 1 a build failed or a jar is missing |
| `start.sh` | `bash scripts/start.sh --variant V [--persistence jdbc\|memory] [--lab] [--heap SIZE]` | validates, builds when stale, stops an old instance of V, refuses a busy foreign port, starts the JVM in the background with a cleaned environment, waits at most 60 s for health | 0 started; 1 any failure or refusal (last 30 log lines printed) |
| `stop.sh` | `bash scripts/stop.sh [V\|all]` | SIGTERM, 10 s wait, SIGKILL of that process tree only, only after checking the command line; removes the pid, persistence and lab files, keeps logs and secrets | 0 always |
| `health.sh` | `bash scripts/health.sh [V\|all]` | one `variant=... app=UP\|DOWN persistence=... lab=...` line per variant, and for `all` a `database=listening\|closed` line, then `HEALTHY` | 0 every started variant UP; 1 a started variant not UP; 2 nothing running |
| `test.sh` | `bash scripts/test.sh [V\|all] [--with-db] [-- <maven arguments>]` | `mvn -q -f variants/V/pom.xml test`, saves the output under `.run/results/`, prints the surefire totals of THIS run; offline unless `--with-db` | 0 every Maven run succeeded and nothing failed or errored; 1 otherwise; 2 usage error |
| `db-up.sh` | `bash scripts/db-up.sh` | generates the two password files when missing, `docker compose up -d`, waits for health, proves the login and the four schemas | 0 ready; 1 any failure (the message names the remedy) |
| `db-down.sh` | `bash scripts/db-down.sh [--volumes]` | removes the container and network of `pocketbank-w06`; `--volumes` also deletes the data volume | 0 done; 1 refused or failed |
| `reset.sh` | `bash scripts/reset.sh [V\|all]` | `POST /lab/reset` on each running variant (needs `--lab`); `reset=ok`, `reset=skipped (not running)` or `reset=failed http=<code>` | 0 at least one reset and none failed; 1 a reset failed; 2 nothing was reset |
| `compare.sh` | `bash scripts/compare.sh [--format flat\|table]` | `java tools/Compare.java --variants variants --format F` | the tool's: 0 ran, 1 a source file unreadable, 2 usage error |
| `tool.sh` | `bash scripts/tool.sh --variants variants [--format F]` | the same tool with your own arguments | the tool's |
| `run-scenario.sh` | `bash scripts/run-scenario.sh [list\|S06-NN\|all]` | lists, runs one scenario against what is running, or runs all twelve with a clean slate before each | single: the scenario's status; `all`: 0 when none failed, else 1 |
| `scenarios/S06-NN.sh` | normally through `run-scenario.sh` | automated assertions; writes `.run/results/S06-NN-<timestamp>.txt`; the last line is `scenario_result=PASS\|FAIL\|SKIPPED assertions=N failed=M` | 0 pass or skipped; 1 an assertion failed; 2 a precondition is missing |

## 14. The `.run/` layout

`.run/` is git-ignored, created with mode 700; the files below are mode 600 where they hold a secret. Everything in it is local state of your own machine.

| Path | Content | Secret? |
|---|---|---|
| `.run/<variant>.pid` | pid of the subshell that becomes the JVM (four variants: `layered`, `clean`, `hexagonal`, `onion`) | no |
| `.run/<variant>.persistence`, `.run/<variant>.lab` | the values at start (`jdbc` or `memory`, `true` or `false`); removed by `stop.sh`; read by `health.sh` and `require_variant` | no |
| `.run/<variant>.log` | standard output and error of the JVM; truncated at every start | no password is logged by the code (verified only by check C-18 on the Mac) |
| `.run/db-password` | the application role's password, 48 hex characters | YES: never print, copy or paste |
| `.run/db-admin-password` | the container superuser's password, 48 hex characters | YES: never print, copy or paste |
| `.run/results/` | `test-<variant>-<timestamp>.txt`, `<scenario>-<timestamp>.txt`, `last-<id>.txt` | no |

## 15. Ports, paths and checks

| Item | Value | Check |
|---|---|---|
| layered, clean, hexagonal, onion | `127.0.0.1:20601`, `:20602`, `:20603`, `:20604`, cleartext HTTP, bound to loopback by `server.address=127.0.0.1` (a non-loopback value is refused at startup) | `lsof -nP -iTCP:20601-20604 -sTCP:LISTEN` shows JVMs listening on `127.0.0.1` |
| PostgreSQL 16 | `127.0.0.1:20605` (container port 5432), published on loopback only | `lsof -nP -iTCP:20605 -sTCP:LISTEN`; `docker compose -p pocketbank-w06 ps` |
| Test servers | random ports chosen by the test framework | no clash with 20601..20605 |
| Project folder | the `week-06` folder (contains a space in its parent path) | the scripts quote every path |
| Writes | only `variants/*/target/`, `.run/`, (if you create it) `.env`, the Maven repository, and the Docker project `pocketbank-w06` (container, network, volume `pocketbank-w06-pgdata`) | `git status` after a run shows no unexpected file |

## 16. Verification checklist for this setup

| Question | How to answer | Check |
|---|---|---|
| Does the build resolve (Boot 4.0.0, the four starters, the PostgreSQL driver)? | step 3 of section 12 | C-01 |
| Do ArchUnit 1.4.1 and its API names resolve and read Java 21 class files? | step 4 (`ArchitectureTest`, `ArchitectureViolationProbeTest`) | C-02 |
| Does `build-helper-maven-plugin` add `contract/` to each variant's test build? | step 4 (the `VariantContractTest` classes compile and run) | C-03 |
| Does each variant build and start on its port, and do bash 3.2 and the macOS tools behave? | steps 2, 3, 6, 7, 14 | C-04 |
| Does the shared contract suite pass on every variant? | step 4 (clean, hexagonal, onion on memory), step 4 with `--with-db` (layered) | C-05 |
| Is the standard transfer 90000 and 110000 everywhere, and is the rollback real? | steps 8, 12, 13 | C-06, C-07 |
| Do replay and error bodies agree across the variants? | steps 8, 13 (S06-03, S06-04) | C-08, C-09 |
| Does PostgreSQL 16 start on 20605 with the role and the four schemas? | step 5 | C-10 |
| Do the jdbc adapters pass the contract on a real database, and does the concurrency scenario hold? | step 4 with `--with-db`, step 13 (S06-05, S06-07) | C-11, C-12 |
| Does every ArchUnit rule pass and every probe fail as intended? | step 12 or S06-08 | C-13 |
| Do the inner-ring tests run without Spring? | S06-09 | C-14 |
| Does the swap between memory and jdbc need no inner-ring change, and does layered refuse memory? | S06-06 | C-15, C-16 |
| Does the Compare tool run on JDK 21 with a plausible output? | step 10 | C-17 |
| Is the password only in the environment and in `.run/db-password`? | step 11 | C-18 |
| Do the recounted test numbers match the documents? | step 4 versus [10 Testing](10-TESTING.md) | C-19 |
| Do the architecture-to-class tables name real classes? | spot check of [03 Architecture](03-ARCHITECTURE.md) | C-20 |

Record every deviation in [17-VERIFICATION.md](17-VERIFICATION.md) with the check id, the command and the first lines of output.

## 17. Troubleshooting

A longer table is in [08-RUNBOOK.md](08-RUNBOOK.md) (symptom, likely cause, check, fix). The ones that appear during setup:

| Symptom | Likely cause | Fix |
|---|---|---|
| `Java 21 is required but found major version N` | another JDK first on `PATH` | select JDK 21 (section 6) |
| `invalid target release: 21` from Maven while `java -version` says 21 | `JAVA_HOME` points at another JDK | section 6 |
| `Could not resolve dependencies`, or an unknown starter name | offline, or Spring Boot 4.0.0 not available (known defect 13) | go online; pin 4.0.3 in the four poms and record it under C-01 |
| `build.sh`: `Maven build FAILED` for one variant | a compile error or a resolution problem in that variant | read the Maven output above; the other variants were still built |
| test compilation fails with a missing `archunit` or `org.junit` or `contract` class | ArchUnit 1.4.1 or `build-helper-maven-plugin` not resolved (checks C-02, C-03) | go online; check the plugin execution `add-shared-contract-tests` in the pom |
| `start.sh`: `port 20602 is already in use by a process that is not ours` | a foreign process, or a JVM started by hand | `lsof -nP -iTCP:20602 -sTCP:LISTEN`, stop it yourself; the script never kills a foreign process |
| `start.sh`: `persistence jdbc needs .run/db-password` or `... needs the database on 127.0.0.1:20605, which does not answer` | the database was never started, or Docker is not running | `bash scripts/db-up.sh` |
| `start.sh`: `layered supports only --persistence jdbc` | `--persistence memory` for layered (by design, ADR-003) | use `--persistence jdbc` with the database, or start clean, hexagonal or onion |
| `variant ... did not become ready within 60 seconds (or exited)` | a startup refusal, a database that rejects the password, or a slow machine | read the 30 log lines the script prints; the first line of an `IllegalStateException` names the property or the variable |
| `db-up.sh`: `port 20605 ... is already in use by something that is not the pocketbank-w06-db container` | another PostgreSQL on the host | stop it yourself (this script never touches it) and retry |
| `db-up.sh`: the application role could not log in, or the schemas are missing | the init script failed on the first start, or a stale volume holds older passwords | `docker logs pocketbank-w06-db`; then `bash scripts/db-down.sh --volumes` and `bash scripts/db-up.sh` |
| `docker compose` errors about `run scripts/db-up.sh` | `compose.yaml` was used without the generated passwords (the `:?` form refuses) | always use `bash scripts/db-up.sh` and `bash scripts/db-down.sh`, never a bare `docker compose up` |
| `404 not_found` on `/lab/...`, or `reset.sh` exit 1 | lab mode off for that variant | `bash scripts/start.sh --variant <name> --lab` |
| `test.sh`: `no surefire report files from this run were found` | a compilation error | read the Maven output above the summary |
| `test.sh --with-db` fails with a connection error | the database is not up or the password file is stale | `bash scripts/db-up.sh`; see the remedy of the stale volume above |
| a scenario exits 2 | a precondition is missing (nothing was asserted) | start what the one printed line names: a variant with `--lab`, or `bash scripts/db-up.sh` |
| `permission denied` running a script | the execute bit is not needed | run it as `bash scripts/<name>.sh` |

## 18. Cleanup

```bash
# working directory: week-06
bash scripts/stop.sh all              # always safe
bash scripts/db-down.sh               # removes the container, KEEPS the data volume and the password files
bash scripts/db-down.sh --volumes     # DESTRUCTIVE for the lab data: also deletes the volume pocketbank-w06-pgdata
rm -f .env                            # only if you created it from env.example and no longer want it
```

After `db-down.sh --volumes` the next `db-up.sh` runs the init script again and keeps using the password files in `.run/`. To start with NEW passwords delete `.run/db-password` and `.run/db-admin-password` AND the volume (`--volumes`); deleting only the files while the volume exists breaks the login check (the volume still holds the old role password).
`variants/*/target/` can be deleted with `mvn clean -f variants/<name>/pom.xml` or by hand; the next `start.sh` rebuilds the jar. Nothing outside the project folder and the one Compose project is created by the scripts. The Maven repository (`~/.m2`) is shared with other projects: leave it alone. Do not use `docker system prune` for this lab: nothing here needs it and it would touch other weeks' containers.
