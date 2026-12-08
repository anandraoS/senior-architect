# 02 - Setup (Week 02, PhoneRush)

For the local verification result, see the [README](../README.md). Section 2 describes the original generation pass.
Predicted outputs and capacity estimates are labeled where they appear.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [07 Configuration](07-CONFIGURATION.md) |
[08 Runbook](08-RUNBOOK.md) | [17 Verification](17-VERIFICATION.md) | repository guide:
[LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (port table, resource budget, troubleshooting basics)

## 1. Two parts, two machines

| Part | Machine | What happens | What must not happen |
|---|---|---|---|
| A. Office generation | Restricted text-generation machine | Source, tests, scripts, scenarios, Compose file and documents are written as files | Building, running, installing, pulling images, executing any script, claiming any result |
| B. Personal execution | Your Apple Silicon Mac | You install only what is missing, start the database, build, test, run scenarios and record results | Skipping verification, using `sudo` for anything in this repository, exposing a lab endpoint or the database beyond `127.0.0.1` |

Week 01 needed no container runtime. Week 02 is the first week that needs one (Docker Desktop with Compose v2) because the
tests and the lab run against a REAL PostgreSQL 16: no H2, no embedded database (ADR-002, ADR-012).

## 2. Part A: office generation

This part is already finished; it is listed so you know exactly what exists and what does not.

What was done:

1. Text files were written into `senior-architect/week-02/` (and shared files into `senior-architect/00-foundation/`):
   `pom.xml`, `compose.yaml`, `env.example`, `db/init/10-roles-and-schemas.sh`, `src/main/java` (50 Java files),
   `src/main/resources/application.properties` and `db/schema.sql`, `src/test/java` (22 Java files: 14 test classes with 118
   `@Test` methods plus 8 support classes), `scripts/` (14 shell files), `scenarios/` (10 scenario scripts `S02-01.sh` ..
   `S02-10.sh`), `docs/` (22 documents) and `docs/adr/` (index plus ADR-001 .. ADR-016).
2. A static consistency review compared the documents against the code (names, counts, endpoints, properties, check IDs). A
   static review round also fixed the defects listed as FIXED in [17 section 8](17-VERIFICATION.md); the fixes were never
   compiled or run.
3. One stray file exists in the folder: `scripts/reset.sh.x` is a backup copy of `reset.sh` that differs only in one `sed`
   range. It is not referenced by anything and is not part of the project; delete it on the Mac
   (`rm scripts/reset.sh.x`) or ignore it.

What was deliberately not done, and why:

| Not done | Why | Consequence for you |
|---|---|---|
| No compilation | The generation machine has no permitted build tools for this repository | Compile errors are possible, especially Spring Boot 4 / Spring 7 / Jackson 3 package and API moves (check C-01, known defect 29) |
| No test run | Same | "118 tests pass" is a PREDICTION (check C-14); the tests were never compiled (known defect 30) |
| No script run or shell syntax check | Same | Bash 3.2 compatibility is unverified (check C-16) |
| No Docker, no image pull, no database start | Same | The `postgres:16` ARM64 variant, the init script and the health check are untested (checks C-02, C-03, C-18) |
| No Maven wrapper (`mvnw`, `.mvn/`) | Wrapper files are generated artefacts that must not be fabricated | Generate it on the Mac (section 7); until then `scripts/_mvn.sh` uses your installed `mvn` |
| No `.env.example` file | The generation tool refuses paths starting with `.env` | The template is `env.example`; copy it to `.env` if you want it (section 9) |
| No dependency download | Offline generation | The first build needs internet access |
| No measurements | Nothing ran | Every result table is blank |

To move the folder to the Mac, copy the whole `senior-architect/` directory (for example from a Git repository you own or an
archive you created yourself). The parent folder name contains a space (`senior -architect`): always quote paths.

## 3. Part B: personal execution, in order

1. Start Docker Desktop and verify the toolchain (section 8). Reuse what is installed from Week 01 (JDK 21, Maven, curl,
   `jcmd`, `jfr`): do not reinstall a tool that already works. Only Docker Desktop is new.
2. Generate the Maven wrapper once (section 7), optional but recommended.
3. Pull the database image while online (section 10), then `bash scripts/db-up.sh`.
4. Build and run the tests: `bash scripts/test.sh` (first run needs internet).
5. Run `bash scripts/start.sh`, then `bash scripts/health.sh`, then `bash scripts/stop.sh`.
6. Run the scenarios one at a time, then `bash scripts/run-scenario.sh all`.
7. Record every result in the template in [17 Verification](17-VERIFICATION.md). Create the `.executed` marker only after
   your own successful runs (see [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 6).

Every command below runs from the `week-02` folder unless stated otherwise:

```bash
cd "/path/to/senior -architect/senior-architect/week-02"
```

## 4. Software inventory

| Software | Required version | Purpose in Week 02 | Already on your Mac? |
|---|---|---|---|
| Java JDK | 21 (any vendor build: Temurin, Corretto, Zulu, Oracle, GraalVM) | Compile, run, supply `jcmd` and `jfr`; virtual threads (final in 21) | Reuse your existing JDK 21 from Week 01 |
| Apache Maven | 3.9.x | Build and test; also used once to generate the wrapper | Reuse your existing Maven 3.9.x |
| curl | any recent (macOS ships one) | Requests, scripted assertions, token-from-stdin trick (`curl -K -`) | Preinstalled on macOS |
| bash | 3.2 (macOS system bash) or newer | All scripts | Preinstalled (`/bin/bash`) |
| `jcmd`, `jfr` | from the same JDK 21 | Thread dumps (`Thread.print`, JSON dump with virtual threads), JFR recordings (S02-09) | Part of the JDK; reuse from Week 01 |
| Docker Desktop for Mac (Apple Silicon) with Compose v2 | a current release (UNVERIFIED which build; the Compose v2 plugin must answer `docker compose version`) | Runs the PostgreSQL container | New in Week 02 unless you already have it |
| PostgreSQL 16 server | image `postgres:16` (multi-architecture; an ARM64 variant is expected, check C-02) | The real database (locking, MVCC, constraints, `pg_stat_activity`) | Pulled as an image; nothing is installed on the host |
| `psql` client 15 or newer | optional on the host | Not required: `bash scripts/db.sh psql` runs psql INSIDE the container, which ships psql 16 | Optional |
| `openssl` | any | `start.sh` generates the admin token with `openssl rand -hex 24`, otherwise falls back to `/dev/urandom` with `od` | Preinstalled (LibreSSL) |
| `lsof`, `ps`, `awk`, `sed`, `grep` | macOS built-ins | Port checks, pid checks, parsing | Preinstalled |
| Git | any recent | Optional, version control | Reuse |
| JDK Mission Control or another JFR viewer | optional | Optional GUI for `.jfr` files | Not required |

Version compatibility notes:

- Spring Boot 4.0.0 (pinned in `pom.xml`, UNVERIFIED) is expected to require Java 17 or newer; the project targets Java 21 and
  the scripts refuse any other major version. Spring Framework 7, Jackson 3, JUnit 6 and HikariCP 7 arrive through the parent
  (UNVERIFIED, known defect 29). The PostgreSQL JDBC driver version is managed by the parent.
- Java 21 specifics the labs depend on: virtual threads are final in 21; a virtual thread blocked inside `synchronized` is
  pinned to its carrier (S02-09); scoped values and structured concurrency are preview-only and are not used. Later JDKs change
  pinning behaviour, so do not run the scripts on a newer JDK (they refuse anyway).
- `jcmd`, `jfr` and `java` must belong to the same JDK, otherwise attach or file-format errors appear (check C-20).
- The init script uses psql's `\getenv` (psql 15 and later); the `postgres:16` image ships psql 16. Do not pin an older tag.

## 5. Installing what is missing (Apple Silicon)

Only run a command here if the verification in section 8 shows the tool is missing or has the wrong version. All commands
below are UNVERIFIED on your machine. Homebrew is assumed to exist; installing it is outside this project.

JDK 21 and Maven are the Week 01 tools (see [Week 01 setup](../../week-01/docs/02-SETUP.md) sections 5 and 6); do not
reinstall them if `java -version` and `mvn -v` already report 21 and 3.9.x.

Docker Desktop (the only new tool). If you already run a Compose-compatible runtime that provides `docker` and
`docker compose` (v2) and can publish a port on `127.0.0.1`, you may use it and skip this step; the scripts only need those
two commands. Otherwise:

```bash
brew --version
brew install --cask docker
```

Start Docker Desktop once from the Applications folder and accept its terms. Docker Desktop's own installer may ask for
administrator permission to install a helper; that is the product's behaviour, not something this repository requires, and
it is UNVERIFIED for your version. Nothing in this repository runs `sudo` or asks you to. Wait until the whale icon says
"running", then verify (section 8).

Confirm the host JDK is a native Apple Silicon build (predicted: `os.arch = aarch64`):

```bash
java -XshowSettings:properties -version 2>&1 | grep -E 'os.arch|java.version'
```

## 6. Selecting Java 21 and the JAVA_HOME trap

This is the same trap as Week 01. The scripts never read or modify `JAVA_HOME`; `scripts/lib.sh` runs `java -version` and
requires major version 21. Maven prefers `JAVA_HOME` when it is set, so a stale value can make `mvn` use a different JDK from
the one `java` finds on `PATH`.

```bash
/usr/libexec/java_home -V
export PATH="$(/usr/libexec/java_home -v 21)/bin:$PATH"
java -version
```

Make Maven use the same JDK for a single command, without changing your environment:

```bash
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn -v
```

When `JAVA_HOME` points elsewhere, run the scripts as `JAVA_HOME="$(/usr/libexec/java_home -v 21)" bash scripts/test.sh`.
Check that `jcmd` and `jfr` come from the same JDK as `java` (check C-20):

```bash
command -v java jcmd jfr
```

Predicted: three paths in the same JDK folder (or the same `PATH` shim directory).

## 7. Maven wrapper (generate once, on the Mac)

No wrapper is committed because wrapper files are generated artefacts. `scripts/_mvn.sh` uses `./mvnw` when it exists and
the installed `mvn` otherwise, so the wrapper is optional.

```bash
mvn -v
mvn -N wrapper:wrapper -Dmaven=3.9.9
bash ./mvnw -v
```

Predicted: files `mvnw`, `mvnw.cmd` and `.mvn/wrapper/maven-wrapper.properties` appear (the exact set depends on the wrapper
plugin version: UNVERIFIED), and `./mvnw -v` reports Maven 3.9.9 on Java 21 (downloaded on first use; needs internet). The
scripts invoke it as `bash ./mvnw`, so the executable bit is not needed.

## 8. Verifying the toolchain

Run these and compare with the predictions. Any mismatch: stop and use section 13.

```bash
java -version
javac -version
mvn -v
curl --version
bash --version
docker version
docker compose version
jcmd -h
jfr help
```

| Command | Predicted result | Mismatch means |
|---|---|---|
| `java -version` | First line contains `version "21.`; arm64 build | Wrong JDK first on `PATH` (section 6) |
| `javac -version` | `javac 21.x` | A JRE without compiler, or another JDK |
| `mvn -v` | `Apache Maven 3.9.x`, `Java version: 21.x` | Stale `JAVA_HOME` or a Maven 4 install |
| `curl --version` | A version banner | curl missing from `PATH` (unusual on macOS) |
| `bash --version` | `GNU bash, version 3.2.x` (system) | Fine; newer bash also works |
| `docker version` | Both a Client and a Server section; Server `OS/Arch: linux/arm64` | Docker Desktop is not running (start it), or it is an amd64 emulation setup |
| `docker compose version` | `Docker Compose version v2.x` | Compose v2 plugin missing: reinstall or update Docker Desktop |
| `jcmd -h`, `jfr help` | Usage text | The JDK `bin` is not on `PATH` (section 6) |

Check that the database image has a native ARM64 variant (check C-02; needs internet; the command is read-only):

```bash
docker manifest inspect postgres:16
```

Predicted: a manifest list that includes an entry with `"architecture": "arm64"` and `"os": "linux"`. After the image has been
pulled (section 10), confirm it is native:

```bash
docker image inspect postgres:16 --format '{{.Architecture}}'
```

Predicted: `arm64`. If it prints `amd64` the container would run under emulation: stop and re-pull with
`docker pull --platform linux/arm64 postgres:16`.

Bash 3.2 syntax check of every script, without executing anything (`-n` only parses):

```bash
for f in scripts/*.sh scenarios/*.sh db/init/*.sh; do bash -n "$f" && echo "syntax ok: $f"; done
```

Predicted: `syntax ok:` for 25 files (14 in `scripts/`, 10 in `scenarios/`, 1 in `db/init/`). The loop also parses nothing from the stray
`scripts/reset.sh.x` because its name does not end in `.sh`. A parse error here is the first thing to report back (check C-16).

## 9. The environment file

`scripts/lib.sh` reads `KEY=VALUE` lines from `week-02/.env`, if that file exists. It never sources the file as shell code,
accepts only the five keys below, and ignores values that contain anything other than letters, digits, dot, underscore or
dash. A variable already exported in your shell always wins over the file.

```bash
cp env.example .env
```

| Key in `env.example` | Default | Used by |
|---|---|---|
| `PHONERUSH_PORT` | 20201 | scripts (`start.sh`, `health.sh`, `seed.sh`, scenarios): the main application port |
| `PHONERUSH_HEAP` | 512m | `start.sh` (`-Xms` and `-Xmx`) |
| `PHONERUSH_POOL_SIZE` | 10 | `start.sh --pool` default (Hikari maximum and minimum idle) |
| `PHONERUSH_TOMCAT_THREADS` | 200 | `start.sh --tomcat-threads` default |
| `PHONERUSH_TTL_SECONDS` | 120 | `start.sh --ttl-seconds` default |

Notes: the database passwords and the admin token are NOT accepted keys: `db-up.sh` and `start.sh` generate them per run into
`.run/`. `.env` is git-ignored; never commit it and never put a real secret in it. Warning (known defect 19, OPEN): values from
`.env` or from your shell also apply to scenarios that do not pass the flag themselves (for example a `PHONERUSH_POOL_SIZE=2`
left in `.env` changes S02-01); `start.sh` prints one line per tunable with its effective value and its source, so check the
`effective ...` lines when a result surprises you. `test.sh` unsets every `PHONERUSH_*`, `SERVER_*` and `SPRING_*` variable
before it starts Maven, so the tests always see the packaged defaults; a direct `mvn test` or an IDE run has no such
protection. All properties and options: [07 Configuration](07-CONFIGURATION.md).

## 10. Docker Desktop settings, image pull, first build, offline preparation

### 10.1 Docker Desktop settings (verify on the Mac)

| Setting (Docker Desktop, Settings) | Recommended value | Why |
|---|---|---|
| Resources, Memory | 4 GiB (ESTIMATE; 3 GiB is the practical minimum) | The database container is capped at 512 MiB, but the Docker VM also needs its own overhead; the foundation budget is at most 6-8 GiB of containers across everything running ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 4.1). Too little memory is check C-18: the container is OOM-killed or never becomes healthy |
| Resources, CPUs | 4 (ESTIMATE) | The load scenarios run the JVM and the database at the same time; fewer CPUs distort timings |
| Resources, Disk image size | default (60 GiB or more) is plenty | The image is a few hundred MiB; the data volume stays small for ten shoppers |
| General, "Use Rosetta for x86_64/amd64 emulation" | not needed | `postgres:16` runs natively on arm64; leave emulation off for this project |

### 10.2 Build the database image

Run `bash scripts/db-up.sh` while online. Compose builds the local database image from `postgres:16` and packages the init script
with `db/Dockerfile`. PostgreSQL sources the script on first startup with an empty data volume.

### 10.3 First build, offline preparation

While online, build once and prove an offline build works:

```bash
bash scripts/_mvn.sh -q -Dmaven.test.skip=true package
bash scripts/_mvn.sh -o -q -Dmaven.test.skip=true package
```

Predicted: no output with `-q` on success and a file `target/phonerush.jar` (a Spring Boot executable jar). The first command
needs internet (Spring Boot 4 and the PostgreSQL driver download); the second proves the repository is complete for that build.
`-Dmaven.test.skip=true` also skips test COMPILATION (exactly what `lib.sh` uses), so the tests' dependencies are not
exercised: run `bash scripts/test.sh` once while online as well, then `bash scripts/_mvn.sh -o test` to prove the offline test
build (UNVERIFIED for this project). If Spring Boot 4.0.0 does not resolve, that is check C-01: read the Maven error, confirm
the exact release and starter names on Maven Central, and adjust only `pom.xml`.

Run the tests (starts the database through `db-up.sh` first; prints a Surefire summary; saves output under `.run/results/`):

```bash
bash scripts/test.sh
```

Predicted tail: `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS`, `maven_exit_status=0` (a PREDICTION; check C-14).

## 11. Ports, paths, disk and RAM

Ports (rule `20000 + week*100 + n`; see [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 2):

| Port | Use | Bound to |
|---|---|---|
| 20201 | PhoneRush HTTP (all endpoints, actuator), the normal instance | 127.0.0.1 only |
| 20202 | PostgreSQL 16, published from the container's 5432 | 127.0.0.1 only (`127.0.0.1:20202:5432`) |
| 20203 | The flawed-baseline application instance (schema `baseline`, lab only), started only by `start.sh --baseline` | 127.0.0.1 only |
| none | JFR, `jcmd` attach and thread dumps are local to the JVM and use no port | n/a |

Check that the ports are free, and see who owns them if not (run before the first start):

```bash
lsof -nP -iTCP:20201 -sTCP:LISTEN
lsof -nP -iTCP:20202 -sTCP:LISTEN
lsof -nP -iTCP:20203 -sTCP:LISTEN
```

Predicted: no output when free. The JDBC URL deliberately uses `127.0.0.1`, not `localhost`, so that name resolution can never
choose `::1`, where nothing listens. To use another application port, put `PHONERUSH_PORT=20211` in `.env` or export it, or
use `start.sh --port N` (the port is persisted in `.run/port`, so the other scripts follow it; if `PHONERUSH_PORT` is exported
it wins over the file and `start.sh` warns when they differ). Ports 20202 (database) and a clash with it are refused by
`start.sh`.

Paths:

| Path (relative to `week-02`) | Purpose | Safe to delete? |
|---|---|---|
| `target/` | Compiled classes (the lab tools run from `target/classes`), `phonerush.jar` | Yes; rebuilt on demand |
| `.run/` (mode 700) | Everything generated at run time; SENSITIVE | Only with `bash scripts/reset.sh --yes` (see below) |
| `.run/db-admin-password`, `.run/db-app-password` | Generated database passwords (32 letters and digits, mode 600), reused until reset | NOT by hand while the volume exists (the passwords would no longer match the data volume; use `reset.sh --yes`) |
| `.run/admin-token` | Per-run admin token (mode 600), regenerated when the normal instance starts and none is running | Yes when no instance runs |
| `.run/phonerush.pid`, `.run/port`, `.run/mode` | Pid, port and mode of the normal instance | Removed by `stop.sh` |
| `.run/baseline.pid`, `.run/baseline.port`, `.run/baseline.mode` | The same for the baseline instance | Removed by `stop.sh` |
| `.run/logs/phonerush.log`, `.run/logs/baseline.log` | Application logs | Yes after use |
| `.run/results/` | Test output, load output and scenario result files | Yes after recording results |
| `.run/dumps/` | Thread dumps (`thread-dump.sh`) | Yes |
| `.run/*.jfr` | JFR recordings: may contain the process environment | Yes, promptly |
| Docker volume `phonerush-w02-pgdata` | The database files | Removed by `reset.sh --yes` (`docker compose -p phonerush-w02 down -v`) |
| Docker container `phonerush-w02-db`, Compose network of project `phonerush-w02` | The database | Same |
| `.env` | Optional local settings | Yes (your copy only) |

Disk and RAM (ESTIMATE, not measured; measure with the commands that follow):

| Item | Allowance |
|---|---|
| Maven repository additions for this project | a few hundred MiB on the first build (Spring Boot 4, the JDBC driver, test dependencies) |
| `postgres:16` image | a few hundred MiB |
| Database volume | tens of MiB (ten shoppers, one SKU; no large data set) |
| `target/` | tens of MiB |
| `.run/` | tens of MiB; a JFR recording a few MiB to tens of MiB; load result files are small |
| Database container memory | capped at 512 MiB (`mem_limit`), shared memory 128 MiB (`shm_size`) |
| Application JVM | 512 MiB heap plus about 150-250 MiB overhead (ESTIMATE); S02-03 runs two JVMs; every other scenario runs one |
| Docker Desktop VM | about 4 GiB allocated; the container uses far less |
| Free RAM for a scenario | about 2 GiB beyond macOS itself (ESTIMATE) |
| Recommended free disk | 30 GiB or more on the SSD before heavy weeks ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 4.2) |

Database connection budget (ILLUSTRATIVE arithmetic; `compose.yaml` sets `max_connections=100`): each application instance
keeps a pool of 10 (minimum idle equals maximum, so the pool is fixed at 10); the normal instance plus the baseline instance
are 20; the shared test context another 10 and a test class with its own context (`PoolExhaustionTest`, 2) up to 2 more while
it runs; `db.sh` sessions and the pg_stat_activity polling add a few. Total stays well below 100 (the formula and the
replica case are in [19](19-CAPACITY-PLANNING.md)). Tests and a running application share the database but not the schema
(`phonerush_test` versus `phonerush`).

```bash
df -h "$HOME"
du -sh "$HOME/.m2"
du -sh .run target
docker stats --no-stream phonerush-w02-db
docker system df
```

`docker system df` only reads; never run a global prune: it can delete unrelated containers, images and volumes. To remove
only what this project created, use `bash scripts/reset.sh --yes` (destructive, see section 14).

## 12. macOS and Docker Desktop specifics worth knowing

- **Docker Desktop must be running.** `db-up.sh` stops with "docker compose up failed (see the message above; is Docker
  Desktop running?)" otherwise. Start it, wait for "running", retry.
- **The container environment is not secret storage.** `docker inspect phonerush-w02-db` shows both generated database
  passwords to anyone who can run Docker on the machine. Acceptable for a local laboratory, wrong for production
  ([12 Security](12-SECURITY.md), ADR-014).
- **`ps eww` exposure (check C-17).** The token and the database password reach the JVM through its environment. On macOS
  `ps eww -p PID` may show another process's environment only to the same user or root; verify what it shows on your system
  and treat `.run/` as sensitive.
- **Attach permission (check C-20).** `jcmd` attaches only to JVMs of the same user. The scripts start the JVM as you, so it
  should work. If `jcmd PID Thread.print` fails, run `jcmd -l` and confirm the pid belongs to your user.
- **File-descriptor limit.** The open-model load generator can hold many connections. Inspect and raise the soft limit for the
  current shell only if needed (UNVERIFIED on your macOS version): `ulimit -n`, `ulimit -n 10240`. The load generator caps
  closed-model users at 200, in-flight open-model requests at 1,024 and the rate at 2,000 per second; if you see "too many open
  files" reduce `--rate` and `--max-inflight` instead of editing system configuration.
- **Thermal throttling.** A fanless MacBook Air can slow down under sustained load, which distorts latency and throughput.
  Use mains power, a hard flat surface, cool-down pauses and repeated runs. Keep long runs awake with `caffeinate -i bash
  scripts/run-scenario.sh all` (affects only that command).
- **Firewall prompt.** Binding to `127.0.0.1` normally raises no incoming-connection prompt; if macOS asks, something is
  listening on a non-loopback address, which is a defect: stop it and report.
- **No `sudo`.** If any step seems to need it, treat that as a defect in these instructions and stop.

## 13. Troubleshooting

| Symptom | Likely cause | What to do |
|---|---|---|
| `Java 21 is required but found major version 17` (or 22, 24) | Another JDK first on `PATH` | Section 6 |
| `required command not found: docker` | Docker Desktop not installed or not on `PATH` | Section 5; open Docker Desktop once so it links its CLI |
| `docker compose up failed (see the message above; is Docker Desktop running?)` | Docker Desktop not running, or a Compose error printed above the message | Start Docker Desktop; read the lines above the message |
| `port 20202 on 127.0.0.1 is already in use by something that is not the phonerush-w02-db container` (ports in use) | Another PostgreSQL (Homebrew, another project) is bound to 20202 | `lsof -nP -iTCP:20202 -sTCP:LISTEN` to see the owner; stop that service yourself (this project never stops other things); retry |
| `port 20201 on 127.0.0.1 is already in use by something else. Pick another with --port N` | A previous run, another program | `lsof -nP -iTCP:20201 -sTCP:LISTEN`; `bash scripts/stop.sh`; or `--port N` |
| `the app instance is already running (pid N). Stop it first` | Previous instance | `bash scripts/stop.sh` (or `--only app`, `--only baseline`) |
| `the database did not become healthy within 90 seconds (last status: starting)` | Cold image start, too little memory (check C-18), or the init script failed and the server is restarting | `docker logs --tail 50 phonerush-w02-db`; raise Docker Desktop memory; if the log shows an init error, see "init failed" below |
| Init failed: log shows `ERROR` from `10-roles-and-schemas.sh`, `\getenv: invalid command`, `PHONERUSH_DB_PASSWORD is not set in the container environment`, or `/docker-entrypoint-initdb.d` is empty | The packaged init script failed or psql is older than 15 | Read `docker logs phonerush-w02-db`. A failed first initialisation leaves a non-empty data volume, and PostgreSQL SKIPS init scripts on every later start (known defect 32). Remedy: `bash scripts/reset.sh --yes`, fix the cause, `bash scripts/db-up.sh` |
| `the database is healthy but the application role could not log in with .run/db-app-password` (password mismatch) | The volume was initialised with older passwords (you deleted `.run/` by hand, or restored a volume), or the init script failed | `bash scripts/reset.sh --yes`, then `bash scripts/db-up.sh`. Never delete `.run/db-app-password` while keeping the volume |
| `FATAL: password authentication failed for user "phonerush_app"` in the application log or in a test | Same password mismatch, or `PHONERUSH_DB_PASSWORD` was overridden in your shell | `unset PHONERUSH_DB_PASSWORD`; use the scripts (they read `.run/`); otherwise reset as above |
| `required variable PHONERUSH_DB_ADMIN_PASSWORD is missing a value: run scripts/db-up.sh` (Compose variable not set) | You ran `docker compose ...` by hand: the compose file refuses to start without the two password variables (the `:?` form) | Always use `bash scripts/db-up.sh` (it generates and exports them). For read-only inspection use `docker ps`, `docker logs phonerush-w02-db`, `docker inspect` |
| `no database password files in .run/: start the database with 'bash scripts/db-up.sh'` | `.run/` is missing or was reset | `bash scripts/db-up.sh` |
| Tests fail with `The test database at ... is not reachable or refused the login` (tests cannot reach the database) | The database container is not running or not healthy, port 20202 differs, or the password does not match | `bash scripts/db-up.sh`; `docker ps --filter name=phonerush-w02-db`; do not run `mvn test` directly (it has no `PHONERUSH_TEST_JDBC_URL` or password unless you exported them): use `bash scripts/test.sh` |
| Tests fail with `The environment variable PHONERUSH_DB_PASSWORD is not set` | Tests were started outside `test.sh` | Use `bash scripts/test.sh` |
| `Failed to initialize pool` (after about 10 s) in the application log, application exits | The database is unreachable or the login fails (`initialization-fail-timeout=10000`) | `bash scripts/db-up.sh`; check the password as above; `bash scripts/health.sh` |
| `the app instance did not become ready within 90 seconds (or exited)` and the last 25 log lines | Startup error: compile or Boot 4 incompatibility, bad property, database login, port clash | Read the printed log lines and `.run/logs/phonerush.log`; the most common are C-01, C-15 and the password |
| `Could not find artifact org.springframework.boot:spring-boot-starter-webmvc:4.0.0` or the parent `4.0.0` is not found | Boot 4.0.0 or the starter name differs from the pin (UNVERIFIED) | Check C-01: look up the release and artifact names on Maven Central and adjust only `pom.xml` |
| Compile error "package ... does not exist" for a Spring or Jackson class | Boot 4 / Spring 7 / Jackson 3 moved or modularised a package (UNVERIFIED) | Check C-01, C-04; fix the import only; report it |
| `Tests run: N` with N different from 118 | Test discovery or a miscount | Check C-14; compare per-class counts in [10](10-TESTING.md) |
| `exec format error` or a warning that the image platform `linux/amd64` does not match the host `linux/arm64` | An amd64 image or emulation | `docker pull --platform linux/arm64 postgres:16`; check C-02 |
| The container starts and exits at once, `docker logs` shows `out of memory` or `Killed` | Docker Desktop memory too low (check C-18) | Raise memory to 4 GiB, `docker stats --no-stream phonerush-w02-db` |
| `WARNING: a source file is newer than target/phonerush.jar - you may be measuring OLD code` | You edited a source after building | `bash scripts/_mvn.sh -q -Dmaven.test.skip=true package` |
| `curl: (7) Failed to connect` | Application not running | `bash scripts/start.sh` |
| Scenario S02-03 refuses to start the baseline | Port 20203 busy or `--baseline` implies lab mode and the port is taken | `lsof -nP -iTCP:20203 -sTCP:LISTEN`; `bash scripts/stop.sh` |
| `.env` value ignored with "empty or unsupported characters" | The loader accepts only letters, digits, dot, underscore, dash | Remove quotes, spaces or other characters |
| A scenario behaves differently from its prediction after you edited `.env` | `.env` or exported variables leak into scenarios (known defect 19) | Read the `effective ...` lines printed by `start.sh`; unset the variable |
| Scenarios print many FAIL lines after a failed start | Each scenario body runs as `{ ... } 2>&1 \| tee FILE \|\| status=$?`; bash ignores `set -e` for commands inside a group that is part of an `\|\|` list, so explicit guards compensate (known defect 22) | Read the first FAIL, not the last |
| `jcmd: command not found` or attach error | JDK `bin` not on `PATH`, or a different user owns the process | Sections 6 and 12 |
| `bash scripts/thread-dump.sh` refuses a PID | By design only the recorded PhoneRush pid is accepted | Use no argument; `--any-pid` is a risky override (known defect 23) |

If something still fails: capture the exact command, the working directory and the full output, add the week number, and send
them. Do not paste tokens, passwords or non-fictional data ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.6).

## 14. Cleanup and uninstall

Stop the application and keep the database (and its data):

```bash
bash scripts/stop.sh
```

Also stop the database container (data kept in the volume):

```bash
bash scripts/stop.sh --with-db
```

Remove everything this project created at run time (DESTRUCTIVE, explicit): stops both instances, removes this project's
containers, network and volume, and deletes `.run/` (passwords, token, logs, JFR, dumps, results). `target/` and the sources
stay:

```bash
bash scripts/reset.sh --yes
```

To remove build output:

```bash
rm -rf target
```

To remove the downloaded database image (only if you no longer need it; it affects only that image):

```bash
docker image rm postgres:16
```

Do not run global cleanup commands (`docker system prune`, `docker volume prune`). Nothing in Week 02 installs a service, a
launch agent or a system file; Docker Desktop, the JDK and Maven stay installed for later weeks.

## 15. Checklist before the first scenario

| Step | Done when |
|---|---|
| Docker Desktop running, 4 GiB memory, file sharing for the repository folder | `docker version` shows a Server section; section 10.1 checked |
| Java 21 first on `PATH`, `jcmd` and `jfr` from the same JDK | Section 8 table matches |
| Maven 3.9.x, optional wrapper | `mvn -v` or `bash ./mvnw -v` |
| `postgres:16` is `arm64` | `docker image inspect postgres:16 --format '{{.Architecture}}'` prints `arm64` |
| Script syntax check | `syntax ok` for all 25 files |
| Ports free | `lsof` prints nothing for 20201, 20202, 20203 |
| Database starts and logs in | `bash scripts/db-up.sh` ends with `database ready` |
| Build and test | `bash scripts/test.sh` reports your real totals (compare with the PREDICTED 118) |
| Results recorded | [17 Verification](17-VERIFICATION.md) template filled |
