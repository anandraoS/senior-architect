# 02 - Setup (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. No command in this file has been run. Where a fact depends on a tool version, a macOS
behaviour or Spring Boot 4 behaviour, it is marked UNVERIFIED or "verify on the Mac". Predicted outputs are labelled
PREDICTED.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [07 Configuration](07-CONFIGURATION.md) |
[08 Runbook](08-RUNBOOK.md) | [17 Verification](17-VERIFICATION.md) | repository guide:
[LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (port table, resource budget, troubleshooting basics)

## 1. Two parts, two machines

| Part | Machine | What happens | What must not happen |
|---|---|---|---|
| A. Office generation | Restricted text-generation machine | Source, tests, scripts, scenarios and documents are written as files | Building, running, installing, downloading, executing any script, claiming any result |
| B. Personal execution | Your Apple Silicon Mac | You install only what is missing, build, test, run scenarios and record results | Skipping verification, using `sudo`, exposing a lab endpoint beyond localhost |

## 2. Part A: office generation

This part is already finished; it is listed so you know exactly what exists and what does not.

What was done:

1. Text files were written into `senior-architect/week-01/` (and shared files into `senior-architect/00-foundation/`): `pom.xml`,
   `env.example`, `src/main/java` (41 Java files), `src/test/java` (7 test classes, 68 `@Test` methods),
   `src/main/resources/application.properties`, `scripts/` (15 shell files), `scenarios/` (10 scenario scripts and one CSV
   fixture), `docs/` and `docs/adr/`.
2. A static consistency review compared documents against code (names, counts, endpoints, properties, check IDs).

What was deliberately not done, and why:

| Not done | Why | Consequence for you |
|---|---|---|
| No compilation | The generation machine has no permitted build tools for this repository | Compile errors are possible, especially Spring Boot 4 package moves (check C-15) |
| No test run | Same | The "68 tests pass" statement is a PREDICTION (check C-03) |
| No script run or shell syntax check | Same | Bash 3.2 compatibility is unverified (check C-09) |
| No Maven wrapper (`mvnw`, `.mvn/`) | Wrapper files include generated artefacts that must not be fabricated | Generate it on the Mac (section 7); until then `scripts/_mvn.sh` uses your installed `mvn` |
| No `.env.example` file | The generation tool refuses paths starting with `.env` | The template is `env.example`; copy it to `.env` if you want it (section 9) |
| No dependency download | Offline generation | The first build needs internet access |
| No measurements | Nothing ran | Every result table is blank |

To move the folder to the Mac, copy the whole `senior-architect/` directory (for example from a Git repository you own or an
archive you created yourself). The parent folder name contains a space (`senior -architect`): always quote paths.

## 3. Part B: personal execution, in order

1. Verify the toolchain (section 8). Reuse what is installed: do not reinstall a tool that already works.
2. Generate the Maven wrapper once (section 7), optional but recommended.
3. Build and run the tests: `bash scripts/test.sh` (first run needs internet).
4. Run `bash scripts/start.sh`, then `bash scripts/health.sh`, then `bash scripts/stop.sh`.
5. Run the scenarios one at a time, then `bash scripts/run-scenario.sh all`.
6. Record every result in the template in [17 Verification](17-VERIFICATION.md). Create the `.executed` marker only after
   your own successful runs (see [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 6).

Every command below runs from the `week-01` folder unless stated otherwise:

```bash
cd "/path/to/senior -architect/senior-architect/week-01"
```

## 4. Software inventory

| Software | Required version | Purpose in Week 01 | Already on your Mac? |
|---|---|---|---|
| Java JDK | 21 (any vendor build: Temurin, Corretto, Zulu, Oracle) | Compile, run, and supply `jcmd` and `jfr`; Java 21 flags `-XX:+UseZGC -XX:+ZGenerational` | Reuse your existing JDK 21 |
| Apache Maven | 3.9.x | Build and test; also used once to generate the wrapper | Reuse your existing Maven 3.9.x |
| curl | any recent (macOS ships one) | Requests, assertions, token-from-stdin trick (`curl -K -`) | Preinstalled on macOS |
| bash | 3.2 (macOS system bash) or newer | All scripts | Preinstalled (`/bin/bash`) |
| `jcmd` | from the same JDK 21 | Thread dumps, forced GC (`GC.run`), class histogram | Part of the JDK |
| `jfr` | from the same JDK 21 | Summary and print of recordings | Part of the JDK |
| Git | any recent | Optional, version control | Reuse |
| `openssl` | any | Optional: `start.sh` uses `openssl rand -hex 24` for the token, otherwise falls back to `/dev/urandom` with `od` | Preinstalled (LibreSSL) |
| JDK Mission Control | optional, a version that reads JDK 21 recordings | Optional GUI for `.jfr` files; UNVERIFIED which build opens a Java 21 recording | Not required |
| A heap analyser such as Eclipse MAT | optional | Optional: open the `.hprof` from S01-08 | Not required |

Week 01 needs no container runtime, no database and no Node.js ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md)
section 3).

Version compatibility notes:

- Spring Boot 4.0.0 (pinned in `pom.xml`, UNVERIFIED) is expected to require Java 17 or newer; the project targets Java 21 and
  the scripts refuse any other major version. Spring Boot 4 also expects a recent Maven 3.x; 3.9.x is the target.
- The ZGC flags are Java 21 specific: in Java 21 generational ZGC is opt-in with `-XX:+ZGenerational`. In later JDKs the flag
  is deprecated or removed, so do not run the scripts with a newer JDK (they would refuse anyway).
- `jcmd`, `jfr` and `java` must belong to the same JDK, otherwise attach or file-format errors appear (check C-18).

## 5. Installing what is missing (Apple Silicon)

Only run a command here if the verification in section 8 shows the tool is missing or has the wrong version. All commands
below are UNVERIFIED on your machine, none needs `sudo` when Homebrew is installed in its default location
(`/opt/homebrew`). Homebrew itself is assumed to exist; installing it is outside this project.

```bash
brew --version
```

JDK 21 (an arm64 build; Temurin shown, any vendor is acceptable):

```bash
brew install --cask temurin@21
```

Maven 3.9.x (check that the formula gives 3.9.x; if it gives a newer major version, use the versioned formula if it exists
for your Homebrew, or download a 3.9.x binary archive from the Apache Maven site and put its `bin` folder first on `PATH`
for this shell only):

```bash
brew install maven
mvn -v
```

Confirm the JDK is a native Apple Silicon build (predicted: the vendor output mentions `aarch64`):

```bash
java -XshowSettings:properties -version 2>&1 | grep -E 'os.arch|java.version'
```

Predicted: `os.arch = aarch64` and `java.version = 21.x`.

## 6. Selecting Java 21 and the JAVA_HOME trap

The scripts never read or modify `JAVA_HOME`; `scripts/lib.sh` runs `java -version` and requires major version 21. Maven,
however, prefers `JAVA_HOME` when it is set, so a stale value can make `mvn` use a different JDK from the one `java` finds on
`PATH`. That mismatch is the most common setup problem.

List installed JDKs and find the Java 21 home (macOS utility):

```bash
/usr/libexec/java_home -V
/usr/libexec/java_home -v 21
```

Use Java 21 for the current shell only, by putting its `bin` folder first on `PATH` (nothing is written to any profile):

```bash
export PATH="$(/usr/libexec/java_home -v 21)/bin:$PATH"
java -version
```

Make Maven use the same JDK for a single command, without changing your environment:

```bash
JAVA_HOME="$(/usr/libexec/java_home -v 21)" mvn -v
```

If you keep `JAVA_HOME` exported in your shell profile and it points to another version, prefer fixing or removing that
line over adding overrides; do not change system-wide configuration for this. The scripts call `mvn` (or `./mvnw`) from
inside `scripts/_mvn.sh`, so when `JAVA_HOME` points elsewhere, run the scripts as
`JAVA_HOME="$(/usr/libexec/java_home -v 21)" bash scripts/test.sh`.

Check that `jcmd` and `jfr` come from the same JDK as `java` (check C-18):

```bash
command -v java jcmd jfr
```

Predicted: three paths in the same JDK folder (or the same `PATH` shim directory).

## 7. Maven wrapper (generate once, on the Mac)

No wrapper is committed because wrapper files are generated artefacts. `scripts/_mvn.sh` uses `./mvnw` when it exists and
the installed `mvn` otherwise, so the wrapper is optional; it makes the build independent of the Maven you installed.

```bash
mvn -v
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

Predicted: files `mvnw`, `mvnw.cmd` and `.mvn/wrapper/maven-wrapper.properties` appear (the exact set depends on the
wrapper plugin version: UNVERIFIED, check C-07). The command needs internet access. Verify:

```bash
bash ./mvnw -v
```

Predicted: Maven 3.9.9 (downloaded on first use) running on Java 21. The scripts invoke the wrapper as `bash ./mvnw`, so the
executable bit is not needed. The tests and scenarios work with plain `mvn` as well; generate the wrapper only if you want
the pinned Maven version.

## 8. Verifying the toolchain

Run these and compare with the predictions. Any mismatch: stop and use section 13.

```bash
java -version
javac -version
mvn -v
curl --version
bash --version
git --version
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
| `jcmd -h` | Usage text | The JDK `bin` is not on `PATH` |
| `jfr help` | Usage text listing `print`, `summary` | Same |

Bash 3.2 syntax check of every script, without executing anything (`-n` only parses):

```bash
for f in scripts/*.sh scenarios/*.sh; do bash -n "$f" && echo "syntax ok: $f"; done
```

Predicted: `syntax ok:` for all 25 files (15 in `scripts/`, 10 in `scenarios/`). A parse error here is the first thing to
report back (check C-09).

Optional, to see which `jcmd` can attach to a running JVM, later (section 12): `jcmd -l`.

## 9. The environment file

`scripts/lib.sh` reads `KEY=VALUE` lines from `week-01/.env`, if that file exists. It never sources the file as
shell code, accepts only the keys listed in `env.example`, and ignores values that contain anything other than letters,
digits, dot, underscore or dash. A variable already exported in your shell always wins over the file.

```bash
cp env.example .env
```

| Key in `env.example` | Default | Used by |
|---|---|---|
| `BOOKNEST_PORT` | 20101 | scripts (`start.sh`, `health.sh`, `lib.sh` `BASE_URL`) |
| `BOOKNEST_HEAP` | 512m | `start.sh` (`-Xms` and `-Xmx`) |
| `BOOKNEST_SEED_BOOKS` | 10000 | Spring property `booknest.seed.books` through relaxed binding of the exported variable |
| `BOOKNEST_SEED_CUSTOMERS` | 100 | Spring property `booknest.seed.customers` (same) |
| `BOOKNEST_CACHE_MAX_ENTRIES` | 500 | Spring property `booknest.cache.max-entries` (same) |
| `BOOKNEST_CACHE_PADDING_BYTES` | 65536 | Spring property `booknest.cache.padding-bytes` (same) |

Notes: the last four reach the application only because the loader exports them into the environment of `start.sh` and
Spring's relaxed binding maps `BOOKNEST_CACHE_MAX_ENTRIES` to `booknest.cache.max-entries` (UNVERIFIED, part of check C-19).
`BOOKNEST_ADMIN_TOKEN` is intentionally not an accepted `.env` key: `start.sh` generates it per run. `.env` is git-ignored;
never commit it and never put a real secret in it. All properties and options: [07 Configuration](07-CONFIGURATION.md).

## 10. First build, offline preparation

While online, resolve dependencies and build once:

```bash
bash scripts/_mvn.sh -q -DskipTests package
```

Predicted: no output with `-q` on success, and a file `target/booknest.jar` (a Spring Boot executable jar). Then prove an
offline build works:

```bash
bash scripts/_mvn.sh dependency:go-offline
bash scripts/_mvn.sh -o test
```

`dependency:go-offline` does not always fetch every plugin and test dependency (UNVERIFIED for this project), so the
offline `test` run is the reliable check. If Spring Boot 4.0.0 does not resolve, that is check C-01: read the Maven error,
confirm the exact release and starter artifact names on Maven Central, and adjust only `pom.xml`.

Run the tests (also prints the Surefire summary and saves the output under `.run/results/`):

```bash
bash scripts/test.sh
```

`test.sh` unsets every `BOOKNEST_*` variable (whether it came from `.env` or from your shell) before it starts Maven, so the tests
always see the packaged defaults (static reading, not executed). A direct `mvn test` or an IDE run has no such protection: start it
from a shell where no `BOOKNEST_*` variable is exported.

## 11. Ports, paths, disk and RAM

Ports (rule `20000 + week*100 + 1`; see the table in [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 2):

| Port | Use | Bound to |
|---|---|---|
| 20101 | BookNest HTTP (all endpoints, actuator) | 127.0.0.1 only |
| none | JFR, GC logs, `jcmd` attach, thread dumps are local to the JVM and use no port | n/a |

Check that the port is free, and see who owns it if not:

```bash
lsof -nP -iTCP:20101 -sTCP:LISTEN
```

Predicted: no output when free. To use another port, export `BOOKNEST_PORT=20111` in the shell (or set it in `.env`) before
running any script: `start.sh`, `health.sh`, `seed.sh`, `load.sh` and the scenarios all derive their URLs from it. Passing
`bash scripts/start.sh --port 20111` alone changes only the server (the port is not persisted), so the other scripts would
still talk to 20101 (OPEN limitation, [17 section 8](17-VERIFICATION.md) item 5).

Paths:

| Path (relative to `week-01`) | Purpose | Safe to delete? |
|---|---|---|
| `target/` | Compiled classes, `booknest.jar` | Yes; rebuilt on demand |
| `.run/booknest.pid` | Pid of the running instance | Removed by `stop.sh` |
| `.run/admin-token` | Per-run random admin token (mode 600) | Yes; regenerated by `start.sh` |
| `.run/logs/` | Application log, GC logs, JFR files | Yes after use; JFR may hold the environment |
| `.run/results/` | Test output and scenario result files | Yes after recording results |
| `.run/dumps/` | Thread dumps | Yes |
| `.run/oom-drill/` | Heap dump of the OOM drill | Yes; delete promptly |
| `.run/seed/` | Exported CSV fixture files | Yes |
| `.env` | Optional local settings | Yes (your copy only) |

Disk and RAM (ESTIMATE, not measured; measure with the commands that follow):

| Item | Allowance |
|---|---|
| Maven repository additions for this project | a few hundred MiB on the first build (Spring Boot 4 and its dependencies) |
| `target/` | tens of MiB (executable jar plus classes) |
| One JFR recording (profile settings, short run) | a few MiB to tens of MiB |
| GC log | under a few MiB for runs of seconds to minutes |
| Heap dump from S01-08 | roughly the live heap at the time, at most about 64 MiB |
| Free RAM per experiment | about 1 GiB (512 MiB heap plus JVM overhead); `gc-compare.sh` runs two JVMs one after the other, never together |
| Recommended free disk | 30 GiB or more on the SSD before heavy weeks ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 4.2) |

```bash
df -h "$HOME"
du -sh "$HOME/.m2"
du -sh .run target
```

## 12. macOS specifics worth knowing

- **Attach permission (check C-11).** `jcmd` attaches only to JVMs of the same user. Scripts start the JVM as you, so this
  should work. If `jcmd PID Thread.print` fails with a permission or connection error, run `jcmd -l` first and confirm the
  pid belongs to your user.
- **File-descriptor limit (check C-14).** The open-model load generator can hold many connections. Inspect and raise the soft
  limit for the current shell only if needed (UNVERIFIED on your macOS version):

```bash
ulimit -n
ulimit -n 10240
```

  The load generator caps in-flight requests at 1,024 and rate at 2,000 per second; if connections fail with "too many open
  files", reduce `--rate` and `--max-inflight` instead of editing system configuration.
- **Thermal throttling.** A fanless MacBook Air can slow down under sustained load, which distorts latency and throughput.
  Use mains power, a hard flat surface, cool-down pauses and repeated runs. Keep long runs awake with `caffeinate -i bash
  scripts/run-scenario.sh all` (affects only that command).
- **Firewall prompt.** Binding to `127.0.0.1` normally raises no incoming-connection prompt; if macOS asks, the process is
  listening on a non-loopback address, which is a defect: stop it and report.
- **Time and `date` format.** `lib.sh` uses `date +%Y%m%d-%H%M%S`, which is portable to macOS.
- **No `sudo`.** If any step seems to need it, treat that as a defect in these instructions and stop.

## 13. Troubleshooting

| Symptom | Likely cause | What to do |
|---|---|---|
| `Java 21 is required but found major version 17` (or 22, 24) | Another JDK first on `PATH` | Section 6; `export PATH="$(/usr/libexec/java_home -v 21)/bin:$PATH"` |
| `required command not found: java` | JDK not installed or not on `PATH` | Section 5 |
| `mvn -v` shows Java other than 21 | Stale `JAVA_HOME` | One-command override in section 6 |
| `Could not find artifact org.springframework.boot:spring-boot-starter-webmvc:4.0.0` or parent `4.0.0` not found | Boot 4.0.0 or the starter name differs from the pin (UNVERIFIED) | Check C-01: look up the release on Maven Central, adjust `pom.xml` only |
| Compile error "package ... does not exist" for `org.springframework.boot.autoconfigure.condition`, `org.springframework.web.servlet.mvc.method.annotation` or `jakarta.servlet` | Boot 4 moved or modularised a package (UNVERIFIED) | Check C-15: read the first error, fix the import, do not suppress |
| `Tests run: N` with N different from 68 | Test discovery or a miscount | Check C-03; compare per-class counts in [10](10-TESTING.md) |
| Tests fail with `local.server.port` not resolvable | Property name changed in Boot 4 (UNVERIFIED) | Check C-03; use the server port from the context instead |
| `port 20101 already answers HTTP` | Another process or a previous run | `lsof -nP -iTCP:20101 -sTCP:LISTEN`; `bash scripts/stop.sh`; or export `BOOKNEST_PORT=N` (not `--port` alone) |
| `BookNest is already running (pid N)` | Previous instance | `bash scripts/stop.sh` |
| `the application did not become ready within 90 seconds` | Startup error. The same message is printed when the JVM died right after launch (the wait then ends within about a second, not after 90 s: FIXED in the review round, static) and when it stayed alive but never became healthy | Read the last 20 log lines printed; read `.run/logs/booknest.log`; common causes are a bad property or the leaky cache without `--lab` |
| `Unrecognized VM option 'ZGenerational'` | JDK is not 21 | Section 6 |
| `jcmd: command not found` or attach error | JDK `bin` not on `PATH`, or a different user owns the process | Sections 6 and 12 |
| `jfr: command not found` | Same | Section 6 |
| `no jdk.ExecutionSample samples` in S01-04 | Recording too short, or JFR file not dumped because the process was killed (check C-20) | Stop with `bash scripts/stop.sh` (SIGTERM first); lengthen `--duration` |
| `WARNING: ... is newer than target/booknest.jar - you may be measuring OLD code` | You edited a source after building | `bash scripts/_mvn.sh -q -DskipTests package` |
| `heap measurements were not available` in S01-01 | Actuator metric JSON shape differs (UNVERIFIED, check C-06) | `curl -s "http://127.0.0.1:20101/actuator/metrics/jvm.memory.used?tag=area:heap"` and compare with the pattern in `lib.sh` `heap_used_mib` |
| `curl: (7) Failed to connect` | Application not running | `bash scripts/start.sh` |
| `.env` value ignored with "empty or unsupported characters" | The loader accepts only letters, digits, dot, underscore, dash | Remove quotes, spaces or other characters |
| Surefire output shows `Address already in use` | A previous test JVM still running | Wait; check `jps -l`; tests use random ports so a conflict is unusual |
| Scenarios print many FAIL lines after a failed start | Each scenario body runs as `{ ... } 2>&1 \| tee FILE \|\| status=$?`; bash ignores `set -e` for commands inside a group that is part of an `\|\|` list, so the script keeps going after a failed `start.sh` | Read the first failing line; the final `RESULT:` line is authoritative |

If something still fails: capture the exact command, the working directory and the full output, add the week number, and
send them. Do not paste tokens or non-fictional data ([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.6).

## 14. Cleanup and uninstall

```bash
bash scripts/stop.sh
bash scripts/reset.sh --yes
```

`reset.sh --yes` stops the application and deletes only `.run/`; `target/` and the sources stay. To remove build output:

```bash
rm -rf target
```

Do not run global cleanup commands. Nothing in Week 01 installs a service, a launch agent or a system file, so there is
nothing system-wide to uninstall. JDK and Maven stay installed for later weeks.

## 15. Checklist before the first scenario

| Step | Done when |
|---|---|
| Java 21 first on `PATH`, `jcmd` and `jfr` from the same JDK | Section 8 table matches |
| Maven 3.9.x, optional wrapper | `mvn -v` or `bash ./mvnw -v` |
| Script syntax check | `syntax ok` for all 25 files |
| Build and offline test | `bash scripts/test.sh` reports your real totals (compare with the PREDICTED 68) |
| Port free | `lsof` prints nothing for 20101 |
| Results recorded | [17 Verification](17-VERIFICATION.md) template filled |
