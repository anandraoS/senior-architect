# 02 - Setup (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. Nothing in this document was run: no `mvn`, no `java`, no `docker`, no `psql`, no script, no `curl`. Every command is to be verified on the Mac, and every version, size and time is labelled ESTIMATE, ASSUMPTION or UNVERIFIED. Where a fact depends on macOS, Maven resolution, `build-helper-maven-plugin`, the PostgreSQL JDBC driver, Docker, or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour it says "verify on the Mac". No password, no password-looking example and no connection string with a password appears anywhere in this file: the variables `CL_DB_PASSWORD` and `CL_DB_ADMIN_PASSWORD` are named, never given a value.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) | [17 Verification](17-VERIFICATION.md) | foundation: [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (the repository-wide rules this file applies to Week 08)

## 1. Two parts: office generation and personal execution

| Part | Where | What happened or happens | Status |
|---|---|---|---|
| Generation (the office machine) | a restricted machine with no usable Maven, no Docker and no way to run the code | the sources, scripts, scenarios, tests, compose file and documents were written as text; reviewers read them and corrected them; nothing was compiled, started or measured | done, GENERATED / NOT EXECUTED |
| Execution (your personal Mac) | Apple Silicon MacBook, macOS, your own JDK 21, Maven and (for the database lab only) Docker | build, test, start, run the scenarios, fill the blank result tables in [17 Verification](17-VERIFICATION.md) | yours to do; nothing here says it works |

Week 08 needs ONE tool more than Week 07: Docker with the Compose v2 plugin, and only for the PostgreSQL part of the lab (the event store in storage mode `jdbc`, scenario S08-10, the 30 database-gated tests). Everything else runs without it: the default storage mode is `memory`, the plain tests need no database, and ten of the twelve scenarios start the apps themselves in memory mode. If you never start Docker you lose exactly: S08-10 (exits 2), the 30 PostgreSQL-gated tests (counted as skipped), and the claim that the port `EventStore` really has a second adapter that works (checks C-03, C-14, C-15 stay unrun).

## 2. Software, purpose and checks

Reuse what is installed ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) principle 1): do not reinstall a tool that works. Nothing in this repository installs software and nothing needs `sudo`; if a tool below is missing, install it with your usual package manager and come back.

| Tool | Version | Purpose in Week 08 | Verify (run anywhere) |
|---|---|---|---|
| macOS, Apple Silicon | any supported release (ESTIMATE: 13 or later) | target machine of the scripts (`ps -p`, `lsof`, `/dev/tcp`, bash 3.2) | `uname -m` prints `arm64` |
| JDK | 21 exactly (the scripts accept major version 21 only) | compile, run the two apps | `java -version` and `javac -version` report 21.x |
| Maven | 3.9.x | two independent builds (`mvn -f apps/NAME/pom.xml`), no wrapper | `mvn -v` (it also shows WHICH Java Maven uses) |
| curl | any | requests, health checks, scenario assertions | `curl --version` |
| bash | the system 3.2 | every script (bash 3.2 compatible: no associative arrays, no `mapfile`) | `bash --version` |
| lsof | part of macOS | `start.sh` prints the owner of a busy port; the port checks below | `lsof -v` |
| openssl | part of macOS (LibreSSL) | `db-up.sh` uses `openssl rand -hex 24` for the generated passwords; without it the script falls back to `od` on `/dev/urandom` | `command -v openssl` |
| Docker Desktop (or another engine) with Compose v2 | any recent release (ESTIMATE) | ONLY for the PostgreSQL 16 container of the database lab | `docker version` and `docker compose version` |
| Git | any | only for your own history of results | `git --version` |
| Internet | first build and first test run; first `docker compose up` (image pull) | Maven downloads Spring Boot 4.0.0, the PostgreSQL JDBC driver, HikariCP, `build-helper-maven-plugin` 3.6.0 and their dependencies (UNVERIFIED, C-01, C-02, C-03); Docker pulls `postgres:16` | |
| NOT needed | | Node.js, Angular CLI, a `psql` client on the Mac (the one `psql` that is used runs inside the container), `jcmd`, `jfr`, ArchUnit (the dependency rule is a plain test, no library) | |

The `postgres:16` image is a multi-architecture image (it has an ARM64 variant for Apple Silicon): verify with `docker manifest inspect postgres:16` (UNVERIFIED, C-03). `compose.yaml` carries a comment explaining how to pin the image by digest once you have looked at it on your Mac; do that if you want a reproducible database.

## 3. JDK 21 by path, and the JAVA_HOME trap

The scripts select the JDK by what is first on `PATH`: `require_java21` (used by `build.sh`, `start.sh` and `test.sh`) runs `java -version`, parses the major version and refuses anything but 21 with `Java 21 is required but found major version N`, exit status 1. Every scenario calls `require_java_major 21`, which was added by a review round and exits with status 2 (precondition missing, nothing asserted) and one line `precondition failed: Java 21 is required on PATH (found: ...)`. The scripts NEVER read or change `JAVA_HOME`; the JVMs they start use the `java` found on `PATH` of the script and inherit only `PATH`, `HOME`, `LANG` and `TMPDIR`. Maven is different: it prefers `JAVA_HOME` when that variable is set. So the rule is: make `java` and `mvn` agree, per command, without changing your shell profile.

Find the home of your Java 21 (macOS utility, verify on the Mac):

```bash
/usr/libexec/java_home -V
/usr/libexec/java_home -v 21
```

Use that home BY PATH for one command only (replace `<JDK21_HOME>` with the printed path, for example `/Library/Java/JavaVirtualMachines/<your-jdk-21>/Contents/Home`; quote it if it contains a space):

```bash
# working directory: week-08
PATH="<JDK21_HOME>/bin:$PATH" java -version
PATH="<JDK21_HOME>/bin:$PATH" bash scripts/build.sh all
```

If `JAVA_HOME` is set in your shell and points to another JDK, `mvn` inside `build.sh` will use THAT one while `java -version` shows 21: the build then fails with a confusing class-version or release error. Check it, and prefer unsetting a wrong value over adding more overrides:

```bash
echo "$JAVA_HOME"
mvn -v
```

`mvn -v` must report Java version 21.x. To run one Maven command with an explicit home without exporting anything:

```bash
# working directory: week-08
JAVA_HOME="<JDK21_HOME>" PATH="<JDK21_HOME>/bin:$PATH" bash scripts/test.sh all
```

Do not export `JAVA_HOME` in your profile for this repository, and never edit the system-wide configuration for it. If `java -version` prints a "Picked up JAVA_TOOL_OPTIONS" line first, the scripts still find the version line; `start.sh` also removes `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS` from the JVMs it starts (see [07 Configuration](07-CONFIGURATION.md)).

## 4. Ports, memory and disk

| Port (127.0.0.1 only) | What | When |
|---|---|---|
| 20801 | event-sourced app: `/api/v1/**`, `/actuator/health`, `/lab/**` in lab mode | while started |
| 20802 | CRUD baseline app: the same commands and queries, `/lab/**` in lab mode | while started |
| 20805 | PostgreSQL 16 (Compose project `coinledger-w08`, container `coinledger-w08-db`, database `coinledger`) | while the database container runs; used ONLY by the event-sourced app in storage mode `jdbc` |

The ports follow the repository rule `20000 + week * 100 + n` and are fixed: `start.sh` has no `--port` and refuses one. The Spring tests start their own servers on random ports and do not collide with these. The CRUD baseline has no database and never connects to 20805.

Check that the three ports are free before you start (no output means nothing listens; run the three lines):

```bash
lsof -nP -iTCP:20801 -sTCP:LISTEN
lsof -nP -iTCP:20802 -sTCP:LISTEN
lsof -nP -iTCP:20805 -sTCP:LISTEN
```

A PostgreSQL that you installed yourself and that listens on 20805 makes `db-up.sh` refuse (`port 20805 on 127.0.0.1 is already in use by something that is not the coinledger-w08-db container`); stop that program yourself, nothing here stops a foreign process.

| Resource | Budget (ESTIMATE, not a measurement) | Note |
|---|---|---|
| Heap per app JVM | 256 MB by default (`-Xmx256m`, `CL_HEAP` or `--heap`) | both apps together: about 0.5 GB of heap limits plus JVM overhead |
| PostgreSQL container | `mem_limit: 512m`, `shm_size: 128m` in `compose.yaml` | the container is capped by Compose; the Docker Desktop VM has its own total limit |
| Maven build | about 1 GB transient per build | the two builds run one after the other in `build.sh` |
| Maven local repository (`~/.m2`) | a few hundred MB for this week's dependencies | shared with other weeks; most Boot artifacts will already be there if an earlier week ran on the same Boot version |
| Build products | about 20 to 30 MB per jar (two jars) plus `target/` folders | removed by `mvn clean` or by deleting `apps/*/target/` |
| PostgreSQL image and volume | the image is a few hundred MB (ESTIMATE); the volume `coinledger-w08-pgdata` grows with the events (kilobytes for the lab) | removed with `bash scripts/db-down.sh --volumes` (the image stays in Docker's cache) |
| Free disk to keep | well under 2 GB for this week | the repository-wide advice of keeping 30 GB free before a heavy week is for other weeks |
| Run output | `.run/` holds logs, pid files, the two password files and scenario output; small | git-ignored; see section 8 |

Measure rather than trust the table (verify on the Mac): `df -h "$HOME"`, `du -sh "$HOME/.m2"`, `docker image ls postgres`, and for a running app `ps -o rss= -p "$(sed -n 1p .run/eventsourced.pid)"` from `week-08` (the pid file holds the recorded pid; the value is KB of resident memory).

## 5. First build and the caveats of this stack

```bash
# working directory: week-08
bash scripts/build.sh all
```

PREDICTED: for each app one `mvn -q -f apps/<dir>/pom.xml -Dmaven.test.skip=true package` line, then `NAME: artefact ok:      apps/<dir>/target/<jar>` and finally `build complete: eventsourced crud`, exit 0; the first run downloads dependencies and takes minutes, later runs seconds (ESTIMATE). `build.sh` keeps going after a failed app so one broken app does not hide the state of the other, and prints `build failed for: ...` with exit 1. `-Dmaven.test.skip=true` skips test COMPILATION too, so a broken test source cannot block the lab jars (17 section 8 item 16); test compilation happens only in `bash scripts/test.sh`. The jars are `touch`ed after the build so that `start.sh` (which rebuilds a missing or stale jar by itself, through `ensure_built`) does not rebuild an unchanged tree.

Caveats that only a run on the Mac can settle (all UNVERIFIED; the generation machine could not resolve Boot 4.0.0, 17 section 8 items 7 and 27):

| Caveat | What to expect and what to do | Check |
|---|---|---|
| Spring Boot 4.0.0 resolution | both `pom.xml` use `spring-boot-starter-parent` 4.0.0 and the starters `spring-boot-starter-webmvc`, `spring-boot-starter-actuator`, `spring-boot-starter-test`; the event-sourced pom adds `spring-boot-starter-jdbc` and the runtime-scope `org.postgresql:postgresql`. If Maven cannot find the parent or a starter name, STOP and paste the first error; do not guess another version. The starter name `spring-boot-starter-webmvc` (not the Boot 3 name `spring-boot-starter-web`) is a Boot 4 detail to confirm | C-01 |
| PostgreSQL JDBC driver and HikariCP | no version is written in the pom: the Boot parent manages both. `JdbcWiring` builds the pool by hand (`HikariDataSource`, at most 10 connections, connection timeout 3000 ms). Whether the managed driver connects to PostgreSQL 16 and whether the pool fails fast when the database is down are only settled by a run | C-03 |
| Boot 4 / Spring 7 package names | the code imports `org.springframework.boot.autoconfigure.condition.ConditionalOnProperty`, `org.springframework.boot.context.properties.ConfigurationProperties`, `org.springframework.web.filter.OncePerRequestFilter`, `org.springframework.jdbc.core.simple.JdbcClient`, `jakarta.servlet.*`. A compile error "package ... does not exist" in a Boot class points to a package that moved in Boot 4: record the exact line, it is one fix in one file | C-04 |
| DataSource auto-configuration exclusion | `CoinLedgerApplication` excludes the DataSource auto-configuration by class NAME, both the Boot 4 names (`org.springframework.boot.jdbc.autoconfigure...`) and the Boot 3 names; the Boot 3 names are inert under Boot 4 (17 section 8 item 27). If the app in `memory` mode tries to connect to a database, the exclusion did not work | C-04, C-03 |
| Jackson 3 | the code uses `tools.jackson.databind.JsonNode`, `JsonMapper` and the strict-reading features. A "cannot find symbol" on one of them is a Jackson 3 API difference to confirm. The field ORDER of record-based bodies (lab step, status, reconcile) depends on Jackson 3 behaviour (17 section 8 item 23) | C-04, C-05 |
| Tomcat 11 / Servlet 6.1 | `LabGuardFilter` is an `OncePerRequestFilter` with `@Order(Ordered.HIGHEST_PRECEDENCE + 20)`; whether it really runs before every other filter and answers path variants as designed is checked only by the tests and S08-02, S08-12 | C-17 |
| `build-helper-maven-plugin` 3.6.0 | both poms add `${project.basedir}/../../contract/src/test/java` as a test source root in the phase `generate-test-sources`. If `LedgerContract` is not found at test compile time, the plugin did not add the folder: check the path and the plugin resolution. `${project.basedir}` is the folder of the pom, so the working directory does not matter. An IDE may not show the extra root until you re-import the Maven project | C-02 |
| Surefire and JUnit | the Boot parent manages the plugin and JUnit versions; the tests use only `org.junit.jupiter.api` and run with `forkCount=1`, `reuseForks=true` (configured in each pom) | C-05 |
| Repackaging | `spring-boot-maven-plugin` repackages with `finalName` `coinledger-eventsourced` and `coinledger-crud`; the main class is set explicitly (`com.senior.coinledger.CoinLedgerApplication`, `com.senior.coinledger.crud.CrudApplication`) | C-04 |

The `crud` pom carries no database driver and no JDBC starter; neither pom carries ArchUnit, Mockito, JPA, Spring Data or an event-sourcing framework. If a dependency of one of those appears in a resolution error, a pom was changed after this document.

## 6. The PostgreSQL lab: Docker, generated passwords, what is created

Only the event-sourced app in storage mode `jdbc` uses the database. `bash scripts/db-up.sh` is the ONLY supported way to start it (a bare `docker compose up` is refused by `compose.yaml` because the two password variables use the required form `${NAME:?...}`).

What `db-up.sh` does, in order (from the script header; UNVERIFIED until run, C-14):

1. needs `docker` and `docker compose` (v2); refuses to run otherwise;
2. creates the folder `.run/` (mode 700) and, ONLY when the files are missing or empty, generates `.run/db-admin-password` (the container superuser `coinledger_admin`) and `.run/db-password` (the application role `coinledger_app`): 48 hex characters each, mode 600, never printed (the log line says `generated db-password (mode 600; never printed)`);
3. refuses to continue when `127.0.0.1:20805` is used by something that is not this project's container;
4. runs `docker compose -p coinledger-w08 -f compose.yaml up -d`, handing both passwords to Compose through the ENVIRONMENT of that one command only (`CL_DB_ADMIN_PASSWORD`, `CL_DB_PASSWORD`);
5. waits at most 90 seconds for the container health check (`pg_isready` over TCP, interval 3 s);
6. proves, with `psql` run INSIDE the container against the Compose service name `db` (a non-loopback address, so `pg_hba` really asks for the password; `PGPASSWORD` is set inside the container from its own environment), that the role `coinledger_app` can log in and that exactly one schema `coinledger` owned by it exists. It prints `database ready: 127.0.0.1:20805 database coinledger (container coinledger-w08-db, role coinledger_app, schema coinledger; secrets in .run/, never printed)`.

"Per-run generated" in this project means: generated by the scripts on this machine, never taken from a file in the repository. The scripts REUSE the two files across `db-up.sh` calls (so the data volume and the passwords stay in step); they are new only after you delete the files. The init script `db/init/10-roles-and-schemas.sh` runs only on the FIRST start with an empty volume, so the files and the volume must be replaced together:

```bash
# working directory: week-08. Throws away ALL data of this lab database and its passwords, then starts fresh.
bash scripts/db-down.sh --volumes
rm -f .run/db-password .run/db-admin-password
bash scripts/db-up.sh
```

If you delete `.run/` by hand but keep the volume, the new passwords do not match the role inside the volume and the login check fails with a message that tells you this exact remedy (`db-down.sh --volumes`, then `db-up.sh`).

What the stack contains (from `compose.yaml` and `db/init/10-roles-and-schemas.sh`):

| Item | Value |
|---|---|
| Compose project, container, service | `coinledger-w08`, `coinledger-w08-db`, `db` |
| Image | `postgres:16` (pin by digest on your Mac if you want reproducibility) |
| Published port | `127.0.0.1:20805` to the container's 5432, loopback only |
| Database | `coinledger` |
| Roles | `coinledger_admin` (superuser; image and init script only, no application uses it); `coinledger_app` (LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE; owns the one schema; the application connects as this role) |
| Schema | `coinledger`, owned by `coinledger_app`; the TABLES (`events`, `snapshots`, `wallet_view`, `history_view`, `projector_checkpoint`, sequence `event_position_seq`) are created by the application at startup from the idempotent `coinledger-schema.sql` (`JdbcSchema`), inside the schema chosen by the URL parameter `currentSchema=coinledger` |
| Rights | `REVOKE ALL ON DATABASE coinledger FROM PUBLIC`; `GRANT CONNECT` to `coinledger_app` only |
| Volume | `coinledger-w08-pgdata` (named, kept by `db-down.sh`, removed by `db-down.sh --volumes`) |
| Limits | `mem_limit: 512m`, `shm_size: 128m`, `restart: "no"` |
| Secrets | `CL_DB_ADMIN_PASSWORD` and `CL_DB_PASSWORD`, required by the compose file, set only for the one command that needs them |

How the application gets the password: `start.sh --storage jdbc` reads `.run/db-password` (it refuses a missing file, an unexpected format, or a closed port 20805), keeps it in an unexported shell variable, and exports it as `CL_DB_PASSWORD` only inside the subshell that `exec`s `java`. It is on no command line and in no URL; the JDBC URL has no user info. The application reads it through the property `coinledger.db.password=${CL_DB_PASSWORD:}` and `StartupChecks` refuses storage `jdbc` when it is empty. An exported `CL_DB_PASSWORD` in YOUR shell is ignored by `start.sh` and `test.sh` (they remove every ambient `CL_*` variable except `CL_HEAP`); the only sources are the file and, for the Maven process, the flag `--with-db`.

Security note (17 section 8 item 17, [12 Security](12-SECURITY.md)): the container environment, and therefore `docker inspect coinledger-w08-db`, shows both passwords to anyone who can run `docker` on this Mac, and the files under `.run/` are readable by your user. That is acceptable for a throw-away local lab and wrong for production. Do not paste `.run/` files, `docker inspect` output or an application log from a jdbc run into a chat or a ticket without checking them first.

## 7. First-run checklist on the Mac (in this order)

Stop at the first failing step and paste back the exact command, the working directory and the complete output, after checking it for secrets (never paste a shell profile, an environment dump, `.run/db-password`, `.run/db-admin-password` or `docker inspect` output). The test counts below are PREDICTED from a reading of the files and are recounted in [10 Testing](10-TESTING.md); none was executed.

| Step | Command (working directory `week-08` unless noted) | PREDICTED result | Check |
|---|---|---|---|
| 1 | `java -version` ; `mvn -v` | both report Java 21.x; Maven 3.9.x | |
| 2 | `lsof -nP -iTCP:20801 -sTCP:LISTEN` (and 20802, 20805) | no output | |
| 3 | `bash scripts/build.sh all` | two artefacts, `build complete: eventsourced crud` | C-01, C-02, C-03, C-04 |
| 4 | `bash scripts/test.sh eventsourced --tests '*PlainTest'` then `bash scripts/test.sh crud --tests '*PlainTest'` | 243 and 34 tests, `failures=0 errors=0 skipped=0`, no Spring context started, no socket, no database | C-18 |
| 5 | `bash scripts/test.sh all` | `total tests_run=N failures=0 errors=0 skipped=S`: declared 389 for `eventsourced` (314 own plus the 75 contract tests) and 91 for `crud` (48 own plus the 43 of `LedgerContract`), so N about 480; S about 30 (the PostgreSQL-gated tests, skipped without a database; a class-level assumption may be counted as fewer skips, verify on the Mac) | C-05, C-18, C-19 |
| 6 | `bash scripts/start.sh --app eventsourced --lab` ; `bash scripts/start.sh --app crud --lab` ; `bash scripts/health.sh` | `started app=eventsourced storage=memory lab=true url=http://127.0.0.1:20801` ; the same for `crud` on 20802 ; two lines `status=UP` and `HEALTHY` | C-04 |
| 7 | the standard story (see [README](../README.md) section 6 and [08 Runbook](08-RUNBOOK.md) section 3) | earn 100: 201 `EV-000001` version 1 balance 100; redeem 30: 201 `EV-000002` version 2 balance 70; `/wallet` 70 version 2; `/balance` 70 `asOfVersion` 2 `stale` false after at most a few poll intervals | C-06 |
| 8 | `bash scripts/stop.sh all` | `stopped` lines for both apps | |
| 9 | `bash scripts/run-scenario.sh list` ; then `S08-01`, `S08-03`, `S08-05` first | 12 titles; PASS lines | C-06, C-07, C-09 |
| 10 | (database lab, Docker running) `bash scripts/db-up.sh` | `database ready: 127.0.0.1:20805 ...` | C-14 |
| 11 | `bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest,*JdbcBehaviourTest'` | the 30 database tests run (25 adapter tests plus 5 behaviour tests), `skipped=0` | C-03, C-14, C-15 |
| 12 | `bash scripts/run-scenario.sh S08-10` ; then `bash scripts/db-down.sh` | PASS; the container removed, the volume kept | C-15 |

Evidence to keep for [17 Verification](17-VERIFICATION.md) (all safe to share: ids, counts and statuses only): the output of steps 3, 5 and 9, `.run/results/last-S08-NN.txt` of a failing scenario, the last 30 lines of `.run/<app>.log` of an app that did not start (check them for secrets first; a jdbc log should contain none, but verify). The logs contain request paths and status codes of your own curl calls.

## 8. Scripts: usage and exit status

Every script is invoked as `bash scripts/NAME.sh` from `week-08` (they find the project root themselves, so another working directory also works). `lib.sh` is sourced by the others and is never run directly. Exit status is part of the interface. The full option reference with validation messages is in [07 Configuration](07-CONFIGURATION.md) section 6.

| Script | Usage | What it does | Exit status |
|---|---|---|---|
| `build.sh` | `bash scripts/build.sh [eventsourced\|crud\|all]` (default `all`) | `mvn -q -f apps/<dir>/pom.xml -Dmaven.test.skip=true package` per app, independent, keeps going after a failure, checks the jar exists | 0 all built; 1 a build failed or a jar is missing (also: more than one argument, no Java 21, no `mvn`) |
| `start.sh` | `bash scripts/start.sh --app eventsourced\|crud [--storage memory\|jdbc] [--projection auto\|manual] [--snapshot-every N] [--lab] [--heap 256m]` | validates every option first, refuses a live pid file or a foreign process on the port, builds a missing or stale jar, starts `java -Xmx.. -jar` in the background with a cleaned environment, waits at most 60 s for `/actuator/health`, prints `started app=<n> storage=<s> lab=<true\|false> url=...` | 0 started; 1 any failure or refusal (after a failed start it prints the last 30 log lines and stops what it started) |
| `stop.sh` | `bash scripts/stop.sh [eventsourced\|crud\|all]` (default `all`) | SIGTERM, a 10 s wait, then SIGKILL of that pid tree only, after checking the command line contains the jar name; removes `.pid`, `.storage`, `.lab`; logs stay; the database container is NOT touched | 0 always (nothing running is not an error); 1 for an unknown app name |
| `health.sh` | `bash scripts/health.sh [NAME\|all]` | one line per app: `app=<n> port=<p> status=UP\|DOWN storage=<memory\|jdbc\|none> lab=<true\|false\|none>`, then `HEALTHY` | 0 every started app answers UP; 1 a started app does not; 2 nothing selected is running |
| `reset.sh` | `bash scripts/reset.sh [NAME\|all]` | `POST /lab/reset` with the lab header; one line per app `reset=ok`, `reset=skipped (not running)` or `reset=failed http=<code>` | 0 reset answered 200 (for `all` at least one); 1 a reset failed (for example 404: no `--lab`); 2 a named app is not running, or none is |
| `test.sh` | `bash scripts/test.sh [NAME\|all] [--with-db] [--tests PATTERN] [--offline] [-- -Dname=value ...]` | `mvn -q -f apps/<dir>/pom.xml test` per app with `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `COINLEDGER_*`, `CL_*` removed from the environment; sums the surefire reports NEWER than a marker file; prints `app=NAME tests_run=N failures=N errors=N skipped=N` per app and `total ...` | 0 every Maven run succeeded and nothing failed; 1 otherwise (also `--with-db` without the database); 2 usage error (bad pattern or a refused Maven argument) |
| `db-up.sh` | `bash scripts/db-up.sh` | section 6 | 0 database ready; 1 any failure |
| `db-down.sh` | `bash scripts/db-down.sh [--volumes]` | `docker compose -p coinledger-w08 down` (with `--volumes` also removes `coinledger-w08-pgdata`: all data of the lab is lost) | 0 done; 1 refused or failed |
| `run-scenario.sh` | `bash scripts/run-scenario.sh [list\|S08-NN\|all]` | list the 12 titles, run one scenario, or run all in sequence (stops every app before each scenario, never builds, never starts anything itself, prints a table and `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B`) | single: the scenario's 0, 1, 2; `all`: 0 only when nothing failed (exit 2 counts as FAIL) |

`test.sh --offline` adds Maven's `-o` and works only when every dependency and plugin is already in `~/.m2` (after one online run; verify on the Mac). The refused Maven arguments of `test.sh` are everything except `-Dname=value`, `-q`, `-B`, `-e`, `-o`, so nothing can point Maven at another pom or settings file. The scenarios never build: a missing jar is an exit 2 with the line `apps/<dir>/target/<jar> is missing. Build first: bash scripts/build.sh all` (S08-01 to S08-04, S08-07, S08-11 and S08-12 need both jars; S08-05, S08-06, S08-08, S08-09 and S08-10 only the event-sourced one).

## 9. The `.run/` folder and `.env`

`.run/` is created under `week-08` by the scripts (folder mode 700, files mode 600 through `umask 077`; git-ignored together with `target/`, `.env`, `*.log`). In this week it DOES hold two secrets once you have run `db-up.sh`.

| Path | Written by | Content |
|---|---|---|
| `.run/<app>.pid` | `start.sh` | the pid of the started JVM (first the subshell that becomes java a moment later) |
| `.run/<app>.log` | `start.sh` | standard output and error of the app; truncated at each start of that app |
| `.run/<app>.lab` | `start.sh` | `true` or `false` (read by `health.sh` and by the scenario helper `require_app`) |
| `.run/<app>.storage` | `start.sh` | `memory` or `jdbc` (read by `health.sh`) |
| `.run/db-password` | `db-up.sh` | the generated password of the role `coinledger_app` (SECRET, mode 600) |
| `.run/db-admin-password` | `db-up.sh` | the generated password of the container superuser (SECRET, mode 600) |
| `.run/results/<ID>-<timestamp>.txt` | the scenarios | the scenario output; `last-<ID>.txt` is written by `run-scenario.sh` |
| `.run/results/test-<app>-<timestamp>.txt` | `test.sh` | the Maven output of that run |

`<app>` is `eventsourced` or `crud`. `stop.sh` removes `.pid`, `.storage` and `.lab` and leaves the logs. The two password files are never read by anything but `start.sh` (`db-password`), `test.sh --with-db` (`db-password`) and the `dc` helper of `db-up.sh` / `db-down.sh` (both).

`env.example` is the template for an optional `.env` with ONE key, `CL_HEAP` (default `256m`). The spec names the file `.env.example`; the generation tool refused to write a name that starts with `.env`, so it is stored as `env.example`. There is no secret in it and there must never be one. Only if you want another heap:

```bash
# working directory: week-08
cp env.example .env
```

`lib.sh` reads `CL_HEAP` from `.env` line by line (the file is never sourced as shell code, so it cannot run anything; every other key, the password variables included, is ignored; a value may contain only letters, digits, dot, underscore and dash). An exported variable always wins over the file, and the flag `--heap` wins over both. The full precedence and every other setting are in [07 Configuration](07-CONFIGURATION.md).

## 10. Troubleshooting

| Symptom | Likely cause | Check or fix |
|---|---|---|
| `[coinledger] ERROR: Java 21 is required but found major version N` | `java` on `PATH` is not 21 | section 3: put the Java 21 `bin` first on `PATH` for that command; `java -version` |
| A scenario prints `precondition failed: Java 21 is required on PATH` and exits 2 | the same, seen through `require_java_major 21` | the same fix; exit 2 means nothing was asserted |
| `[coinledger] ERROR: required command not found: mvn` (or `java`, `curl`, `docker`) | the tool is not on `PATH` | `command -v mvn`; install it with your usual package manager |
| `the 'docker compose' v2 plugin is required (docker compose version failed)` | Docker is not installed, not running, or has no Compose v2 | start Docker Desktop; `docker compose version` |
| The build fails with "release version 21 not supported" or "class file version" | `mvn` uses another JDK than `java` (a stale `JAVA_HOME`) | `mvn -v`; unset the wrong `JAVA_HOME` or set it for that one command (section 3) |
| `Could not find artifact org.springframework.boot:spring-boot-starter-parent:pom:4.0.0` or a starter | Boot 4.0.0 or a Boot 4 starter name does not resolve, or no internet on the first run | C-01 in [17 Verification](17-VERIFICATION.md); paste the first error; do not change the pinned version without reading 17 section 8 items 7 and 27 |
| `Could not find artifact org.postgresql:postgresql` or `build-helper-maven-plugin:3.6.0` | version not resolvable (the driver version comes from the Boot BOM) | C-02 or C-03; paste the first error |
| `scripts/test.sh` compile error "cannot find symbol LedgerContract" | the build-helper plugin did not add `contract/src/test/java` | C-02; check the `<source>` path in `apps/<dir>/pom.xml` and the plugin line in the Maven output |
| Compile error "package ... does not exist" in a Spring or Jackson import | a Boot 4 / Spring 7 / Jackson 3 package or class name differs from the code | record the exact file and line; the code names are listed in section 5 |
| `app eventsourced is already running (pid N): stop it first with: bash scripts/stop.sh eventsourced` | a live pid file of this app | `bash scripts/stop.sh eventsourced` |
| `ERROR: port 20801 is already in use by a process that is not ours` (followed by `lsof` lines) | another program holds the port | `lsof -nP -iTCP:20801 -sTCP:LISTEN`; stop THAT program yourself (nothing here kills an unknown process) |
| `app eventsourced did not become ready within 60 seconds (or exited)` followed by 30 log lines | startup refusal, a wrong jar, a database that is not reachable, or a slow machine | read the lines: an `IllegalStateException` that names a property is a `StartupChecks` refusal ([07 Configuration](07-CONFIGURATION.md) section 4); a database error means section 6 |
| `storage jdbc needs .run/db-password: start the database first with: bash scripts/db-up.sh` | the database was never started on this machine, or `.run/` was deleted | `bash scripts/db-up.sh` |
| `storage jdbc needs the database on 127.0.0.1:20805, which does not answer` | the container is not running | `docker ps --filter name=coinledger-w08-db`; `bash scripts/db-up.sh` |
| `db-up.sh`: the application role could not log in, or the schema is missing | stale volume with other passwords, or the init script failed on the first start | `docker logs coinledger-w08-db` (check for secrets before sharing), then `bash scripts/db-down.sh --volumes` and `bash scripts/db-up.sh` |
| `--storage jdbc is only valid for --app eventsourced`, `--projection is only valid for --app eventsourced`, `--port is not offered` | an option the script refuses before anything is started | read the message; the usage is in section 8 |
| `curl: (7) Failed to connect to 127.0.0.1 port 20801` | the app is not running | `bash scripts/health.sh` |
| `reset=failed http=404` | the app runs without `--lab` | `bash scripts/stop.sh NAME` then `bash scripts/start.sh --app NAME --lab` |
| A lab call answers `403 forbidden_host` | the `Host` header is not `127.0.0.1:<port>` or `localhost:<port>` | call `http://127.0.0.1:<port>/...` directly; a proxy or a Host override breaks it by design |
| A lab POST answers `400 lab_header_required` | the header `X-CoinLedger-Lab: 1` is missing | add `-H 'X-CoinLedger-Lab: 1'` to the `curl` |
| `note: no surefire report files from this run were found` | the `--tests` pattern matched no class of that app (normal for an app without a match) | check the pattern; `skipped` counts are real counts only when files were found |
| A scenario exits 2 | a jar, a tool or (S08-10) the database is missing; nothing was asserted | read the one line it printed and start or build what it names |
| `bad substitution`, `mapfile: command not found` or similar | not bash 3.2 compatible code reached an old bash, or you ran it with `sh` | run with `bash scripts/NAME.sh`, as written; verify on the Mac and report the line |
| Scripts fail under Windows Git Bash | `ps -p`, `lsof` and `/dev/tcp` are macOS-style | not supported (17 section 8 item 16) |
| `localhost` in a browser or curl shows a refused connection first | `localhost` may resolve to `::1`; the apps bind `127.0.0.1` only | use `127.0.0.1` in your own commands (the docs do) |

## 11. Cleanup

Stop the apps and keep your logs: `bash scripts/stop.sh all`. In memory mode the state of the apps disappears with the process. To stop the database and keep its data: `bash scripts/db-down.sh`. To delete the database data as well: `bash scripts/db-down.sh --volumes` (the passwords in `.run/` stay and are reused by the next `db-up.sh`, which is correct because the next init script uses them). To delete build products: `rm -rf apps/eventsourced/target apps/crud/target` (from `week-08`; inspect the paths before you press Enter). To delete run output AND the generated passwords: first `bash scripts/db-down.sh --volumes`, then `rm -rf .run`. Do not run a global `docker system prune` or delete `~/.m2` for this week: other weeks and other projects use them; the scripts of this week address only the Compose project `coinledger-w08`.

## 12. What this document did not do

It did not run any command, resolve any dependency, pull any image, check any version on the generation machine or measure any size, time or memory. Each ESTIMATE above is an allowance to compare your measurement with, not a result. The first honest data point of Week 08 is the output of the checklist in section 7.
