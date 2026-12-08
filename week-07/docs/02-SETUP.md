# 02 - Setup (Week 07, OrderTown Modular Shop Lab)

Status: GENERATED / NOT EXECUTED. Nothing in this document was run: no `mvn`, no `java`, no script, no `curl`. Every command is to be verified on the Mac, and every version, size and time is labelled ESTIMATE, ASSUMPTION or UNVERIFIED. Where a fact depends on macOS, Maven resolution, ArchUnit 1.4.1, `build-helper-maven-plugin` or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour it says "verify on the Mac".

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [17 Verification](17-VERIFICATION.md) | foundation: [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (the repository-wide rules this file applies to Week 07)

## 1. Two parts: office generation and personal execution

| Part | Where | What happened or happens | Status |
|---|---|---|---|
| Generation (the office machine) | a restricted machine with no usable Maven, no Docker and no way to run the code | the sources, scripts, scenarios, tests and documents were written as text; reviewers read them and corrected them; nothing was compiled, started or measured | done, GENERATED / NOT EXECUTED |
| Execution (your personal Mac) | Apple Silicon MacBook, macOS, your own JDK 21 and Maven | build, test, start, run the scenarios, fill the blank result tables in [17 Verification](17-VERIFICATION.md) | yours to do; nothing here says it works |

Week 07 needs NO new tool compared with Week 06 and strictly less than it: no Docker, no Compose, no PostgreSQL, no Node.js. It needs a JDK 21, Maven, curl, bash and internet access for the FIRST build only. There is no database in this week: every module keeps private in-memory state ([ADR-015](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md)), so there is nothing to install, initialise or back up.

## 2. Software, purpose and checks

Reuse what is installed ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) principle 1): do not reinstall a tool that works. Nothing in this repository installs software and nothing needs `sudo`; if a tool below is missing, install it with your usual package manager and come back.

| Tool | Version | Purpose in Week 07 | Verify (run anywhere) |
|---|---|---|---|
| macOS, Apple Silicon | any supported release (ESTIMATE: 13 or later) | target machine of the scripts (`ps -p`, `lsof`, `/dev/tcp`, bash 3.2) | `uname -m` prints `arm64` |
| JDK | 21 exactly (the scripts accept major version 21 only) | compile, run the three apps, run `tools/Coupling.java` as a source program | `java -version` and `javac -version` report 21.x |
| Maven | 3.9.x | three independent builds (`mvn -f apps/NAME/pom.xml`), no wrapper | `mvn -v` (it also shows WHICH Java Maven uses) |
| curl | any | requests, health checks, scenario assertions | `curl --version` |
| bash | the system 3.2 | every script (bash 3.2 compatible: no associative arrays, no `mapfile`) | `bash --version` |
| lsof | part of macOS | `start.sh` prints the owner of a busy port; port checks below | `lsof -v` |
| Git | any | only for your own history of results | `git --version` |
| Internet | first build and first test run only | Maven downloads Spring Boot 4.0.0, ArchUnit 1.4.1, `build-helper-maven-plugin` 3.6.0 and their dependencies (UNVERIFIED, C-01, C-02, C-03) | |
| NOT needed | | Docker, Compose, a database client, Node.js, Angular CLI, `jcmd`, `jfr` | |

## 3. JDK 21 by path, and the JAVA_HOME trap

The scripts select the JDK by what is first on `PATH`: `require_java21` runs `java -version`, parses the major version and refuses anything but 21. The scripts NEVER read or change `JAVA_HOME`; the JVMs they start use the `java` found on `PATH` of the script (the started JVM inherits only `PATH`, `HOME`, `LANG` and `TMPDIR`). Maven is different: it prefers `JAVA_HOME` when that variable is set. So the rule is: make `java` and `mvn` agree, per command, without changing your shell profile.

Find the home of your Java 21 (macOS utility, verify on the Mac):

```bash
/usr/libexec/java_home -V
/usr/libexec/java_home -v 21
```

Use that home BY PATH for one command only (replace `<JDK21_HOME>` with the printed path, for example `/Library/Java/JavaVirtualMachines/<your-jdk-21>/Contents/Home`; quote it if it contains a space):

```bash
# working directory: week-07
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
# working directory: week-07
JAVA_HOME="<JDK21_HOME>" PATH="<JDK21_HOME>/bin:$PATH" bash scripts/test.sh all
```

Do not export `JAVA_HOME` in your profile for this repository, and never edit the system-wide configuration for it. If `java -version` prints a "Picked up JAVA_TOOL_OPTIONS" line first, the scripts still find the version line; but note that `start.sh` removes `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS` from the JVMs it starts (see [07 Configuration](07-CONFIGURATION.md)).

## 4. Ports, memory and disk

| Port (127.0.0.1) | What | When |
|---|---|---|
| 20701 | modular app: `/api/v1/**`, `/actuator/health`, `/lab/**` in lab mode | while started |
| 20702 | baseline app: the same endpoints | while started |
| 20703 | fulfilment service: `/api/v1/shipments`, `/actuator/health`, `/lab/**` in lab mode | while started |

The ports follow the repository rule `20000 + week * 100 + n` and are fixed: `start.sh` has no `--port` and refuses one. The Spring tests start their own servers on random ports and do not collide with these. There is no database port (the planned PostgreSQL port of the foundation port table is NOT used in this week).

Check that the three ports are free before you start (no output means nothing listens; replace nothing, run the three lines):

```bash
lsof -nP -iTCP:20701 -sTCP:LISTEN
lsof -nP -iTCP:20702 -sTCP:LISTEN
lsof -nP -iTCP:20703 -sTCP:LISTEN
```

| Resource | Budget (ESTIMATE, not a measurement) | Note |
|---|---|---|
| Heap per app JVM | 256 MB by default (`-Xmx256m`, `OT_HEAP` or `--heap`) | three apps together: about 0.8 GB of heap limits plus JVM overhead; 16 GB unified memory is ample |
| Maven build | about 1 GB transient per build | the three builds run one after the other in `build.sh` |
| Maven local repository (`~/.m2`) | a few hundred MB for this week's dependencies | shared with other weeks; most Boot artifacts will already be there if Week 06 ran on the same Boot version |
| Build products | about 20 to 30 MB per jar (three jars) plus `target/` folders | removed by `mvn clean` or by deleting `apps/*/target/` |
| Free disk to keep | well under 1 GB for this week | the repository-wide advice of keeping 30 GB free before a heavy week is for other weeks |
| Run output | `.run/` holds logs and scenario output; small (kilobytes to a few megabytes) | git-ignored; delete when you like |

Measure rather than trust the table (verify on the Mac): `df -h "$HOME"`, `du -sh "$HOME/.m2"`, and for a running app `ps -o rss= -p "$(sed -n 1p .run/modular.pid)"` from `week-07` (the pid file holds the recorded pid; the value is KB of resident memory).

## 5. First build and the caveats of this stack

```bash
# working directory: week-07
bash scripts/build.sh all
```

PREDICTED: for each app one `mvn -q -f apps/<dir>/pom.xml -Dmaven.test.skip=true package` line, then `NAME: artefact ok: apps/<dir>/target/<jar>` and finally `build complete: modular baseline fulfilment`, exit 0; the first run downloads dependencies and takes minutes, later runs seconds (ESTIMATE). `build.sh` keeps going after a failed app so one broken app does not hide the state of the others, and prints `build failed for: ...` with exit 1.
`-Dmaven.test.skip=true` skips test COMPILATION too, so a broken test source cannot block the lab jars (known defect 15); test compilation happens only in `bash scripts/test.sh`. The jars are `touch`ed after the build so that `start.sh` (which rebuilds a missing or stale jar by itself) does not rebuild an unchanged tree.

Caveats that only a run on the Mac can settle (all UNVERIFIED; the generation machine could not resolve Boot 4.0.0, known defect 9):

| Caveat | What to expect and what to do | Check |
|---|---|---|
| Spring Boot 4.0.0 resolution | the three `pom.xml` use `spring-boot-starter-parent` 4.0.0 and the starters `spring-boot-starter-webmvc`, `spring-boot-starter-actuator`, `spring-boot-starter-test`. If Maven cannot find `spring-boot-starter-parent:pom:4.0.0` or a starter name, STOP and paste the first error; do not guess another version. The starter name `spring-boot-starter-webmvc` (not the Boot 3 name `spring-boot-starter-web`) is a Boot 4 detail to confirm | C-01 |
| Boot 4 / Spring 7 package names | the code imports `org.springframework.boot.autoconfigure.condition.ConditionalOnProperty`, `ConditionalOnExpression`, `org.springframework.boot.context.properties.ConfigurationProperties`, `org.springframework.web.filter.OncePerRequestFilter`, `jakarta.servlet.*`. A compile error "package ... does not exist" in a Boot class points to a package that moved in Boot 4: record the exact line, it is one fix in one file | C-04 |
| Jackson 3 | the code uses `tools.jackson.databind.JsonNode`, `JsonMapper`, `DeserializationFeature.FAIL_ON_TRAILING_TOKENS`, `JsonNode.isString()` and `stringValue()`. These are Jackson 3 names; a "cannot find symbol" on one of them is a Jackson 3 API difference to confirm, not a design problem | C-04 |
| Tomcat 11 / Servlet 6.1 | filters are `jakarta.servlet` `OncePerRequestFilter` subclasses with `@Order(Ordered.HIGHEST_PRECEDENCE + 20)`; whether the lab guard really runs before every other filter and answers path variants (percent-encoding, `;x=y`, repeated slashes) as designed is checked only by the tests and S07-02, S07-12 | C-16 |
| ArchUnit 1.4.1 | test scope in the modular and baseline poms (the service pom has none), core library `com.tngtech.archunit:archunit` only (no `archunit-junit5`); the API names `ClassFileImporter`, `ImportOption.DoNotIncludeTests`, `slices`, `noClasses`, `classes` and the reading of Java 21 class files are to be confirmed; behaviour on empty selections is why the guard tests exist (known defect 7) | C-02 |
| `build-helper-maven-plugin` 3.6.0 | `apps/modular/pom.xml` and `apps/baseline/pom.xml` add `${project.basedir}/../../contract/src/test/java` as a test source root in the phase `generate-test-sources`; the fulfilment service adds the same folder. If `OrderTownContract` is not found at test compile time, the plugin did not add the folder: check the path and the plugin resolution. `${project.basedir}` is the folder of the pom, so the working directory does not matter. An IDE may not show the extra root until you re-import the Maven project | C-03 |
| Surefire and JUnit | the Boot parent manages the plugin and JUnit versions; the tests use only `org.junit.jupiter.api` and run with `forkCount=1`, `reuseForks=true` (configured in each pom). The exact JUnit version comes from the Boot 4 BOM (UNVERIFIED) | C-05 |
| Repackaging | `spring-boot-maven-plugin` repackages with `finalName` `ordertown-modular`, `ordertown-baseline`, `fulfilment-service`; the main class is set explicitly in each pom (`com.senior.ordertown.OrderTownApplication`, `com.senior.ordertown.baseline.BaselineApplication`, `com.senior.fulfilment.FulfilmentServiceApplication`) | C-04 |

The three poms carry no database driver, no JPA, no Spring Data, no Spring Modulith and no Mockito. If a dependency of one of those appears in a resolution error, the pom was changed after this document.

## 6. First-run checklist on the Mac (in this order)

Stop at the first failing step and paste back the exact command, the working directory and the complete output (never paste anything from a shell profile or an environment dump: there is no secret in this week, but your environment has other things in it).

| Step | Command (working directory `week-07` unless noted) | PREDICTED result | Check |
|---|---|---|---|
| 1 | `java -version` ; `mvn -v` | both report Java 21.x; Maven 3.9.x | |
| 2 | `lsof -nP -iTCP:20701 -sTCP:LISTEN` (and 20702, 20703) | no output | |
| 3 | `bash scripts/build.sh all` | three artefacts, `build complete: modular baseline fulfilment` | C-01, C-02, C-03, C-04 |
| 4 | `bash scripts/test.sh modular --tests '*PlainTest'` | the plain tests only, `failures=0 errors=0`, no Spring context started | C-17 |
| 5 | `bash scripts/test.sh modular --tests ModuleBoundaryTest` then `--tests ModuleBoundaryViolationProbeTest` | 27 tests then 13 tests, all green | C-02, C-08 |
| 6 | `bash scripts/test.sh all` | `total tests_run=N failures=0 errors=0 skipped=0`, N equal to the recount of [10 Testing](10-TESTING.md) (declared 600 including the shared suites run once per app: PREDICTED, UNVERIFIED) | C-05, C-19 |
| 7 | `bash scripts/start.sh --app modular --lab` ; `bash scripts/health.sh modular` | `started app=modular mode=in-process lab=true url=http://127.0.0.1:20701` ; `status=UP` | C-04 |
| 8 | the standard order (see [README](../README.md) section 6.3) | `201`, `SHIPPED`, invoice 59000, shipment `SHP-000001`, stock 3/0/3 | C-06 |
| 9 | `bash scripts/stop.sh all` ; `bash scripts/compare.sh --format table` | `stopped`; a table with blank-until-run numbers | C-15 |
| 10 | `bash scripts/run-scenario.sh list` ; then `S07-01`, `S07-05`, `S07-12` first | 12 titles; PASS lines | C-06, C-08, C-16 |

Evidence to keep for [17 Verification](17-VERIFICATION.md) (all safe to share: ids, counts and statuses only): the output of steps 3, 6 and 10, `.run/results/last-S07-NN.txt` of a failing scenario, the last 30 lines of `.run/<app>.log` of an app that did not start. The logs contain request paths and status codes of your own curl calls and nothing secret.

## 7. Scripts: usage and exit status

Every script is invoked as `bash scripts/NAME.sh` from `week-07` (they find the project root themselves, so another working directory also works). `lib.sh` is sourced by the others and is never run directly. Exit status is part of the interface.

| Script | Usage | What it does | Exit status |
|---|---|---|---|
| `build.sh` | `bash scripts/build.sh [modular\|baseline\|fulfilment\|all]` (default `all`) | `mvn -q -f apps/<dir>/pom.xml -Dmaven.test.skip=true package` per app, independent, keeps going after a failure, checks the jar exists | 0 all built; 1 a build failed or a jar is missing (also: more than one argument, no Java 21, no `mvn`) |
| `start.sh` | `bash scripts/start.sh --app modular\|baseline\|fulfilment [--fulfilment-mode in-process\|remote] [--fulfilment-url URL] [--lab] [--heap 256m]` | validates every option first, refuses a live pid file or a foreign process on the port, builds a missing or stale jar, starts `java -Xmx.. -jar` in the background with a cleaned environment, waits at most 60 s for `/actuator/health`, prints `started app=<n> mode=<m> lab=<true\|false> url=...` | 0 started; 1 any failure or refusal (after a failed start it prints the last 30 log lines and stops what it started) |
| `stop.sh` | `bash scripts/stop.sh [modular\|baseline\|fulfilment\|all]` (default `all`) | SIGTERM, a 10 s wait, then SIGKILL of that pid tree only, after checking the command line contains the jar name; removes `.pid`, `.mode`, `.lab`; logs stay | 0 always (nothing running is not an error); 1 for an unknown app name |
| `health.sh` | `bash scripts/health.sh [NAME\|all]` | one line per app: `app=<n> port=<p> status=UP\|DOWN mode=<..> lab=<..>`, then `HEALTHY` | 0 every started app answers UP; 1 a started app does not; 2 nothing selected is running |
| `reset.sh` | `bash scripts/reset.sh [NAME\|all]` | `POST /lab/reset` with the lab header; one line per app `reset=ok`, `reset=skipped (not running)` or `reset=failed http=<code>` | 0 reset answered 200 (for `all` at least one); 1 a reset failed (for example 404: no `--lab`); 2 a named app is not running, or none is |
| `test.sh` | `bash scripts/test.sh [NAME\|all] [--tests PATTERN] [--offline] [-- -Dname=value ...]` | `mvn -q -f apps/<dir>/pom.xml test` per app with `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `ORDERTOWN_*`, `FULFILMENT_*` removed; sums the surefire reports NEWER than a marker file; prints `app=NAME tests_run=N failures=N errors=N skipped=N` per app and `total ...` | 0 every Maven run succeeded and nothing failed; 1 otherwise; 2 usage error (bad pattern or a refused Maven argument) |
| `compare.sh` | `bash scripts/compare.sh [--format flat\|table]` | the Coupling tool on `apps/modular` (style `package`) and `apps/baseline` (style `name`) | the tool's: 0 ran, 1 unreadable source, 2 usage; 1 for a bad `--format` |
| `tool.sh` | `bash scripts/tool.sh --app NAME=PATH:STYLE [...]` | the Coupling tool with your arguments | the tool's |
| `run-scenario.sh` | `bash scripts/run-scenario.sh [list\|S07-NN\|all]` | list the 12 titles, run one scenario, or run all in sequence (stops every app before each scenario, never builds, prints a table and `passed=N failed=M skipped=K total=12 assertions=A assertion_failures=B`) | single: the scenario's 0, 1, 2; `all`: 0 only when nothing failed (exit 2 counts as FAIL) |

`test.sh --offline` adds Maven's `-o` and works only when every dependency and plugin is already in `~/.m2` (after one online run; verify on the Mac). The refused Maven arguments of `test.sh` are everything except `-Dname=value`, `-q`, `-B`, `-e`, `-o`, so nothing can point Maven at another pom or settings file.

## 8. The `.run/` folder and `.env`

`.run/` is created under `week-07` by the scripts (folder mode 700, files mode 600 through `umask 077`; git-ignored together with `target/`, `.env`, `*.log`, `*.hprof`, `*.jfr`). There is no secret in it.

| Path | Written by | Content |
|---|---|---|
| `.run/<app>.pid` | `start.sh` | the pid of the started JVM (first the subshell that becomes java a moment later) |
| `.run/<app>.log` | `start.sh` | standard output and error of the app; truncated at each start of that app |
| `.run/<app>.lab` | `start.sh` | `true` or `false` (read by `health.sh` and by the scenario helper `require_app`) |
| `.run/<app>.mode` | `start.sh` | `in-process` or `remote` (modular), `in-process` (baseline), `service` (fulfilment) |
| `.run/results/<ID>-<timestamp>.txt` | the scenarios | the scenario output; `last-<ID>.txt` is written by `run-scenario.sh` |
| `.run/results/test-<app>-<timestamp>.txt` | `test.sh` | the Maven output of that run |

`<app>` is `modular`, `baseline` or `fulfilment`. `stop.sh` removes `.pid`, `.mode` and `.lab` and leaves the logs.

`env.example` is the template for an optional `.env` with ONE key, `OT_HEAP` (default `256m`). The spec names the file `.env.example`; the generation tool refused to write a name that starts with `.env`, so it is stored as `env.example`. Only if you want another heap:

```bash
# working directory: week-07
cp env.example .env
```

`lib.sh` reads `OT_HEAP` from `.env` line by line (the file is never sourced as shell code, so it cannot run anything; every other key is ignored; a value may contain only letters, digits, dot, underscore and dash). An exported variable always wins over the file, and the flag `--heap` wins over both. The full precedence and every other setting are in [07 Configuration](07-CONFIGURATION.md).

## 9. Troubleshooting

| Symptom | Likely cause | Check or fix |
|---|---|---|
| `[ordertown] ERROR: Java 21 is required but found major version N` | `java` on `PATH` is not 21 | section 3: put the Java 21 `bin` first on `PATH` for that command; `java -version` |
| `[ordertown] ERROR: required command not found: mvn` (or `java`, `curl`) | the tool is not on `PATH` | `command -v mvn`; install it with your usual package manager |
| The build fails with "release version 21 not supported" or "class file version" | `mvn` uses another JDK than `java` (a stale `JAVA_HOME`) | `mvn -v`; unset the wrong `JAVA_HOME` or set it for that one command (section 3) |
| `Could not find artifact org.springframework.boot:spring-boot-starter-parent:pom:4.0.0` or a starter | Boot 4.0.0 or a Boot 4 starter name does not resolve, or no internet on the first run | C-01 in [17 Verification](17-VERIFICATION.md); paste the first error; do not change the pinned version without reading known defect 9 |
| `Could not find artifact com.tngtech.archunit:archunit:jar:1.4.1` or `build-helper-maven-plugin:3.6.0` | version not resolvable | C-02 or C-03; paste the first error |
| `scripts/test.sh` compile error "cannot find symbol OrderTownContract" | the build-helper plugin did not add `contract/src/test/java` | C-03; check the `<source>` path in `apps/<dir>/pom.xml` and the plugin line in the Maven output |
| Compile error "package ... does not exist" in a Spring or Jackson import | a Boot 4 / Spring 7 / Jackson 3 package or class name differs from the code | record the exact file and line; the code names are listed in section 5 |
| `app modular is already running (pid N): stop it first with: bash scripts/stop.sh modular` | a live pid file of this app | `bash scripts/stop.sh modular` |
| `ERROR: port 20701 is already in use by a process that is not ours` (followed by `lsof` lines) | another program holds the port | `lsof -nP -iTCP:20701 -sTCP:LISTEN`; stop THAT program yourself (nothing here kills an unknown process) |
| `app modular did not become ready within 60 seconds (or exited)` followed by 30 log lines | startup refusal, a wrong jar or a slow machine | read the lines: an `IllegalStateException` that names a property is a `StartupChecks` refusal ([07 Configuration](07-CONFIGURATION.md)); otherwise `.run/modular.log` |
| `--fulfilment-url needs --fulfilment-mode remote`, `--fulfilment-mode is only valid for --app modular`, `--port is not offered` | an option the script refuses before anything is started | read the message; the usage is in section 7 |
| `curl: (7) Failed to connect to 127.0.0.1 port 20701` | the app is not running | `bash scripts/health.sh` |
| `reset=failed http=404` | the app runs without `--lab` | `bash scripts/stop.sh NAME` then `bash scripts/start.sh --app NAME --lab` |
| A lab call answers `403 forbidden_host` | the `Host` header is not `127.0.0.1:<port>` or `localhost:<port>` | call `http://127.0.0.1:<port>/...` directly; a proxy or a Host override breaks it by design |
| A lab POST answers `400 lab_header_required` | the header `X-OrderTown-Lab: 1` is missing | add `-H 'X-OrderTown-Lab: 1'` to the `curl` |
| `note: no surefire report files from this run were found` | the `--tests` pattern matched no class of that app (normal for an app without a match) | check the pattern; `skipped` counts are real counts only when files were found |
| `test.sh`: a Maven offline failure with `-o` | a dependency is not in `~/.m2` yet | run once without `--offline` while online |
| A scenario exits 2 | a jar is missing (nothing was asserted) | `bash scripts/build.sh all`, read the one line it printed |
| `bad substitution`, `mapfile: command not found` or similar | not bash 3.2 compatible code reached an old bash, or you ran it with `sh` | run with `bash scripts/NAME.sh`, as written; verify on the Mac and report the line |
| Scripts fail under Windows Git Bash | `ps -p`, `lsof` and `/dev/tcp` are macOS-style | not supported (known defect 15) |
| `localhost` in a browser or curl shows a refused connection first | `localhost` may resolve to `::1`; the apps bind `127.0.0.1` only | use `127.0.0.1` in your own commands (the docs do) |

## 10. Cleanup

Stop everything and keep your logs: `bash scripts/stop.sh all`. The state of the apps is in memory and disappears with the process. To delete build products: `rm -rf apps/modular/target apps/baseline/target apps/fulfilment-service/target` (from `week-07`; inspect the paths before you press Enter). To delete run output: `rm -rf .run`. Do not run a global prune or delete `~/.m2` for this week: other weeks use it. There is no container, volume or database to remove.

## 11. What this document did not do

It did not run any command, resolve any dependency, check any version on the generation machine or measure any size, time or memory. Each ESTIMATE above is an allowance to compare your measurement with, not a result. The first honest data point of Week 07 is the output of the checklist in section 6.
