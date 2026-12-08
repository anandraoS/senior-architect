# 02 - Setup (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. No command in this file has been run. Where a fact depends on a tool version, a macOS behaviour, Maven resolution, a JDK output format or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour, it is marked UNVERIFIED or "verify on the Mac" and names a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).
Predicted outputs are labelled PREDICTED. Every size and time is an ESTIMATE. Every result column below is BLANK until you fill it.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [17 Verification](17-VERIFICATION.md) |
repository guide: [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (port table, resource budget, troubleshooting basics). "Known defect N" means "[17 section 8](17-VERIFICATION.md) item N".

Contents: 1 Two parts, two machines, 2 Part A (finished), 3 Part B in order, 4 Software inventory, 5 Install what is missing, 6 The JAVA_HOME trap, 7 The Maven wrapper (not committed), 8 Verify the toolchain, 9 The optional .env file, 10 Disk, memory and time, 11 First run step by step,
12 First-run checklist and the evidence to paste back, 13 Every script: usage, effect, exit status, 14 The .run layout, 15 Ports, paths and checks, 16 Verification checklist for this setup, 17 Troubleshooting, 18 Cleanup.

---

## 1. Two parts, two machines

| Part | Machine | What happens | What must not happen |
|---|---|---|---|
| A. Office generation | Restricted text-generation machine | Source, tests, scripts, scenarios and documents are written as files | Building, running, installing anything, executing any script, claiming any result |
| B. Personal execution | Your Apple Silicon Mac | You install only what is missing, build, test, run the scenarios and record results | Skipping verification, using `sudo` for anything in this repository, exposing a listener beyond `127.0.0.1`, putting the webhook secret or the admin token on a command line or in a document, copying `.run/` into a ticket |

Week 05 needs no Docker, no database, no second process, no TLS and no gRPC: the payment state is in memory ([ADR-001](adr/ADR-001-java-21-boot-4-mvc-single-module-in-memory.md)), the four payment providers are simulators inside the same JVM, and everything listens on one port,
`127.0.0.1:20501`. All you need is JDK 21, Maven, curl and bash. The folder name of the curriculum contains a space (`senior -architect`): always quote paths.

## 2. Part A: office generation (finished)

What exists in `senior-architect/week-05/`:

| Item | Content |
|---|---|
| Build | `pom.xml`: single module `payplay`, parent `spring-boot-starter-parent` 4.0.0 pinned (UNVERIFIED, check C-01), Java 21, three starters (`webmvc`, `actuator`, and `test` in test scope), no Mockito, no AssertJ, no ArchUnit, no extra library, no Maven wrapper |
| Source | `src/main/java/com/senior/payplay/**`: 154 files in 17 packages (`domain`, `domain.state`, `idempotency`, `observer`, `core`, `core.method`, `core.view`, `port`, `provider`, `provider.decorator`, `provider.fee`, `provider.routing`, `provider.vendor`, `legacy`, `lab`, `api`, `config`); `src/main/resources/application.properties` |
| Tests | `src/test/java/**`: 79 files (including support classes), 437 declared `@Test` methods, all PREDICTED to pass, none executed |
| Scripts | `scripts/` (10 files: `lib`, `build`, `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, `tool`, `reset`), `scenarios/` (12 files `S05-01.sh` .. `S05-12.sh`), `env.example`, `.gitignore`, `.gitattributes` |
| Documents | `README.md`, `SCENARIO_COVERAGE.md`, `docs/01` .. `docs/22`, `docs/adr/` (an index plus ADR-001 .. ADR-016), `GENERATION_BRIEF.md` (the design contract) |

What was deliberately not done, and why:

| Not done | Why | Consequence for you |
|---|---|---|
| No compilation | No build tool was permitted on the generation machine | Compile errors are possible, especially Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 package and API moves (checks C-01, C-02, C-03) |
| No dependency resolution | Offline generation | The first build needs internet access; Spring Boot 4.0.0 might not resolve (known defect 26: pin 4.0.3 if it does not) |
| No test run | Same | "437 tests pass" is a PREDICTION; the concurrency and timing tests are the likeliest to need attention (checks C-05, C-08, C-13) |
| No script run, no `bash -n` | Same | bash 3.2 compatibility and macOS tool behaviour (`lsof`, `curl`, `od`, `ps`) are unverified (checks C-09, C-10, C-11) |
| No Maven wrapper | Wrapper files are generated artefacts and are never fabricated | Optional: generate on the Mac (section 7); the scripts use your installed `mvn` |
| No `.env.example` file | The generation tool refuses paths that start with `.env` | The template is `env.example`; copy it to `.env` if you want it (section 9) |
| No measurements | Nothing ran | Every result table in the documents is blank |

To move the folder to the Mac, copy the whole `senior-architect/` directory (for example from a Git repository you own).

## 3. Part B: personal execution, in order

1. Verify the toolchain (section 8). Reuse what is installed from the earlier weeks (JDK 21, Maven, curl); do not reinstall a tool that already works.
2. Check the shell syntax of the 22 shell files (section 8).
3. `bash scripts/build.sh` (first build, needs internet; section 11.1).
4. `bash scripts/test.sh` (optional but recommended; section 11.2).
5. `bash scripts/start.sh --lab`, `bash scripts/health.sh`, then the first requests (sections 11.3 to 11.5).
6. `bash scripts/run-scenario.sh list`, then one scenario at a time ([09 Scenarios](09-SCENARIOS.md)); finally `bash scripts/run-scenario.sh all`.
7. Fill the checklist of section 12, record results in [11 Performance](11-PERFORMANCE.md) and [17 Verification](17-VERIFICATION.md); stop with `bash scripts/stop.sh`.

## 4. Software inventory

| Software | Needed version | Why | Check |
|---|---|---|---|
| macOS on Apple Silicon | any currently supported release (ESTIMATE: 13 or later) | target machine; the system bash 3.2 runs the scripts | `uname -m` prints `arm64` |
| JDK | 21 (Temurin, Corretto, Zulu or similar) | compiler and runtime; the scripts accept major version 21 only | `java -version` |
| Maven | 3.9.x | single-module build and tests (no wrapper is committed) | `mvn -v` |
| curl | any macOS version | requests, health checks, `-K -` stdin configuration, `-w` timing | `curl --version` |
| bash | the system 3.2 | all scripts (no associative arrays, no `mapfile`) | `/bin/bash --version` |
| `lsof` | part of macOS | only a hint when port 20501 is busy | `lsof -v` |
| `od`, `tr`, `awk`, `sed`, `grep`, `find`, `date`, `ps`, `mktemp` | part of macOS (BSD versions) | secret generation (`od` from `/dev/urandom`) and parsing in the scripts | none |
| git | optional | version control of your results (never commit `.run/`) | `git --version` |
| Docker, a database, `openssl`, `keytool`, `grpcurl` | NOT needed | none of them is used this week | none |

Nothing is installed by any script. Install a missing tool yourself, from its official source or `brew`, after checking the vendor's instructions.

## 5. Install what is missing

| Tool | Suggested route | Notes |
|---|---|---|
| JDK 21 | `brew install --cask temurin@21` or another vendor's installer | Several JDKs can coexist; section 6 shows how to pick one for this shell only |
| Maven | `brew install maven` | 3.9.x |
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
The application itself is started by `start.sh` with a cleaned environment (only `PATH`, `HOME`, `LANG`, `TMPDIR`), so a `JAVA_HOME` or `JAVA_TOOL_OPTIONS` in your shell cannot change how PayPlay behaves at run time.

## 7. The Maven wrapper (not committed)

```bash
# working directory: week-05
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

This creates `mvnw`, `mvnw.cmd` and `.mvn/`. The scripts call `mvn` directly (`build.sh`, `test.sh`) and do not use the wrapper, so it is optional; generating it only pins the Maven version for your own manual commands. Verify on the Mac: the plugin version resolved by `wrapper:wrapper`.

## 8. Verify the toolchain

```bash
# working directory: week-05
uname -m
java -version
mvn -v
curl --version | head -n 1
/bin/bash --version | head -n 1
```

PREDICTED: `arm64`; `openjdk version "21...`; Maven 3.9.x with Java 21; a curl version line; `GNU bash, version 3.2...` (formats: verify on the Mac).

Shell syntax check of all 22 shell files (10 in `scripts/`, 12 in `scenarios/`). Check C-09:

```bash
# working directory: week-05
for f in scripts/*.sh scenarios/*.sh; do /bin/bash -n "$f" || echo "SYNTAX ERROR: $f"; done
echo "syntax check finished"
```

PREDICTED: no `SYNTAX ERROR` line. `bash -n` only parses; it cannot find a wrong variable name or a feature that the system bash 3.2 lacks at run time, which is why the loop uses `/bin/bash`. Verify on the Mac.

## 9. The optional `.env` file

`env.example` holds ONE non-secret tunable. `scripts/lib.sh` reads exactly that key from `.env` (line by line, never sourced as shell code); an exported variable always wins over the file, and a command-line flag of `start.sh` wins over both.

```bash
# working directory: week-05
cp env.example .env
```

| Key | Default | Meaning | Flag that overrides it |
|---|---|---|---|
| `PAYPLAY_HEAP` | `512m` | `-Xmx` of the PayPlay JVM, one to five digits then `m` or `g` (`512m`, `2g`) | `start.sh --heap` |

Never add a secret to this file: the webhook secret and the admin token are generated at every start, and the scripts ignore `PAYPLAY_WEBHOOK_SECRET` and `PAYPLAY_ADMIN_TOKEN` from it. `.env` is git-ignored. `start.sh` prints the source of the setting (`source: script default`, `.env (PAYPLAY_HEAP)` or `environment (PAYPLAY_HEAP)`).

## 10. Disk, memory and time (ESTIMATE, nothing measured)

| Resource | ESTIMATE |
|---|---|
| Disk: Maven repository | a few hundred MiB after the first build (Spring Boot, Tomcat, Jackson, test libraries); less than Week 04 because there is no gRPC and no protoc |
| Disk: build output | `target/` a few tens of MiB (one Spring Boot jar and the compiled classes) |
| Disk: `.run/` | small: pid file, log, two secrets, results |
| Memory | the PayPlay JVM at `-Xmx512m` plus metaspace and threads; short-lived lab-tool JVMs; the Maven build about 1 GiB peak |
| Time: first build | a few minutes, dominated by the dependency download |
| Time: start | a few seconds to about 20 seconds for a Spring Boot start; `start.sh` waits at most 60 s |
| Time: all 12 scenarios | several minutes (the scenarios restart the application several times); the per-scenario ESTIMATE is in each scenario header |

---

## 11. First run, step by step (all PREDICTED)

### 11.1 `bash scripts/build.sh`

```bash
# working directory: week-05
bash scripts/build.sh
```

PREDICTED (standard error, prefix `[payplay]`; needs internet on the first run, check C-01):

```text
[payplay] building: mvn -q -Dmaven.test.skip=true package   (in <path>/week-05)
[payplay] artefact ok:      target/payplay.jar
[payplay] artefact ok:      target/classes/com/senior/payplay/lab/Cli.class
[payplay] build complete
```

Exit 0. If Maven cannot resolve Spring Boot 4.0.0 or a starter name (`spring-boot-starter-webmvc`, `spring-boot-starter-actuator`, `spring-boot-starter-test`), that is check C-01 and known defect 26: note the exact message, try pinning 4.0.3 in `pom.xml` (the one place the version is written), and record what worked in [17-VERIFICATION.md](17-VERIFICATION.md).
`-Dmaven.test.skip=true` skips compiling and running tests, so a broken test source never blocks the lab; the tests are a separate step.

### 11.2 `bash scripts/test.sh`

```bash
# working directory: week-05
bash scripts/test.sh
```

The Spring tests start their own server on a random port with random secrets (UUID per JVM, never a literal), so no application needs to run and port 20501 is not touched. PREDICTED last lines:

```text
tests_run=N failures=0 errors=0 skipped=2
maven_exit_status=0
```

N is derived, not observed: 437 declared `@Test` methods, with the 14 inherited adapter contract tests executed once per adapter (known defect 21: the 115 declared provider tests execute as 157), so about 479 (the figure to record is the one you see; [10-TESTING.md](10-TESTING.md) explains the count). `skipped=2` is expected:
two inherited UPI contract tests are skipped with `assumeTrue`. A failure in a concurrency or timing test (check C-08, C-13) should be rerun once alone: `bash scripts/test.sh --class NAME`. A machine under load can break a timing bound; a deterministic assertion failure cannot be a load effect.

### 11.3 `bash scripts/start.sh --lab`

```bash
# working directory: week-05
bash scripts/start.sh --lab
```

PREDICTED: the `[payplay] effective ...` lines of [08-RUNBOOK.md](08-RUNBOOK.md) section 3.2, the pid line, and one stdout line `started engine=refactored routing=BY_METHOD providers=cardco,upinet,walletly lab=true url=http://127.0.0.1:20501`. No secret is printed. Two secret files appear:
`.run/webhook-secret` and `.run/admin-token` (48 hex characters each, mode 600, new at every start).

### 11.4 `bash scripts/health.sh`

```bash
# working directory: week-05
bash scripts/health.sh; echo "exit=$?"
```

PREDICTED: `engine=refactored`, `routing=BY_METHOD`, `providers=cardco,upinet,walletly`, `lab=true`, `app=UP`, `HEALTHY`, `exit=0`.

### 11.5 First requests

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/api/v1/providers
curl -sS -i -X POST "http://127.0.0.1:20501/api/v1/payments" \
  -H 'Idempotency-Key: setup-pay-0001' -H 'Content-Type: application/json' \
  --data-raw '{"orderId":"O1","amount":99900,"currency":"INR","method":"CARD","instrument":"tok_card_ok_001"}'
```

PREDICTED: the first call lists cardco, upinet and walletly; the second answers `201` with `"paymentId":"PAY-000001"`, `"provider":"cardco"`, `"fee":1998`, `"status":"SUCCEEDED"`. Run the SECOND command again unchanged: PREDICTED `200` with `Idempotent-Replay: true` and the same payment id (one charge for two requests). Then:

```bash
# working directory: week-05
curl -sS http://127.0.0.1:20501/lab/vendors
bash scripts/seed.sh
```

PREDICTED: cardco shows `"charges":1,"uniqueMerchantRefs":1`; `seed.sh` prints `{"status":"reset","orders":3}`. More requests (UPI, refunds, signed webhooks, the admin reconciliation) are in [08-RUNBOOK.md](08-RUNBOOK.md) section 5.

### 11.6 One scenario, then all of them

```bash
# working directory: week-05
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S05-03
bash scripts/run-scenario.sh all
```

PREDICTED: `list` prints twelve lines (S05-01 .. S05-12 with titles). `S05-03` (duplicate payment produces one charge) runs against the application that is already running and ends with a line `scenario_result=PASS assertions=15 failed=0` (15 assertions per its header; PREDICTED, not run). `all` restarts the application for every scenario,
runs them in order, stops the application at the end and prints `passed=N failed=M skipped=K total=12`. PREDICTED: `passed=12 failed=0 skipped=0 total=12`; any other result is something to investigate and record, not to hide. The scenario list with business impact is in [09-SCENARIOS.md](09-SCENARIOS.md).

### 11.7 Stop

```bash
# working directory: week-05
bash scripts/stop.sh
```

PREDICTED: `[payplay] payplay: stopping pid N (SIGTERM)` then `[payplay] payplay: stopped`; exit 0. Running it again prints `not running (no pid file)` and exits 0.

---

## 12. First-run checklist and the evidence to paste back

Fill the last column on the Mac. "Expected" is a PREDICTION from the code.

| # | Step | Expected | Check | Result (blank) |
|---|---|---|---|---|
| 1 | `uname -m`, `java -version`, `mvn -v` | `arm64`; Java 21; Maven 3.9.x on Java 21 | C-09 | |
| 2 | `for f in scripts/*.sh scenarios/*.sh; do /bin/bash -n "$f"; done` | no syntax error | C-09 | |
| 3 | `bash scripts/build.sh` | exit 0; jar and `Cli.class` present | C-01, C-02 | |
| 4 | `bash scripts/test.sh` | `failures=0 errors=0 skipped=2`; `tests_run` about 479 | C-03, C-04, C-05, C-08, C-14, C-18 | |
| 5 | `bash scripts/start.sh --lab` | the `started ...` line; no secret printed | C-12, C-17 | |
| 6 | `bash scripts/health.sh` | `HEALTHY`, exit 0 | C-10 | |
| 7 | first payment, then the same request again | `201` then `200` with `Idempotent-Replay: true`, one vendor charge | C-19 | |
| 8 | `POST /api/v1/admin/reconcile` without a token, then with the token over stdin | `401`, then `200` with an empty report | C-12 | |
| 9 | `ps eww -p <pid>` as your own user (do NOT paste the output) | the two secret variable names appear in the environment: answer yes or no | C-11 | |
| 10 | `bash scripts/run-scenario.sh S05-03` | `scenario_result=PASS` | C-08, C-13 | |
| 11 | `bash scripts/run-scenario.sh all` | `passed=12 failed=0 skipped=0 total=12` | C-13, C-15, C-16, C-20 | |
| 12 | `bash scripts/tool.sh changecost --root .` | `core_provider_mentions=0` and `core_vendor_imports=0`, `legacy_provider_mentions` above 0 | C-16 | |
| 13 | `bash scripts/stop.sh`, then `bash scripts/health.sh` | exit 0, then exit 2 | C-10 | |

What to paste back as evidence (everything below is safe to share; none of it contains a secret):

1. The output of step 1 (three commands), step 2 (`syntax check finished` and any `SYNTAX ERROR` line), and the last ten lines of step 3.
2. The last two lines of step 4 (`tests_run=... failures=... errors=... skipped=...` and `maven_exit_status=...`), and the names of any failing test classes with the first failure message.
3. The output of step 5 (the `[payplay] effective ...` lines and the `started ...` line), and of step 6.
4. The status lines and headers of step 7 (`curl -i` shows them; the body is fictional) and the JSON of step 8 (the report is fictional).
5. The `passed=... failed=... skipped=... total=12` summary table of step 11, and for any FAIL the file `.run/results/last-<id>.txt` of that scenario (it contains no secret).
6. The answer to step 9 in one word. Do not paste the `ps` output itself: it contains the environment of the JVM.

What NOT to paste anywhere (a ticket, a chat, a commit): the files `.run/webhook-secret` and `.run/admin-token`, the output of `ps eww`, `env` or `printenv`, a heap dump or a Java Flight Recorder file, and a copy of `.run/` as a whole. Tokens in this project are 48 random hex characters regenerated at every start, so an old one is useless, but the habit matters.

---

## 13. Every script: usage, effect, exit status

All scripts are run as `bash scripts/<name>.sh` from `week-05` (they find the project folder themselves, so any working directory works). `-h` or `--help` prints the header comment of the script. None needs `sudo`, none touches anything outside the project folder, none installs software.

| Script | Usage | Effect | Exit status |
|---|---|---|---|
| `lib.sh` | sourced by the others, never executed | helpers, paths, assertions, the environment scrub; sets `umask 077`; reads `.env` for `PAYPLAY_HEAP` only | n/a |
| `build.sh` | `bash scripts/build.sh` | `mvn -q -Dmaven.test.skip=true package`, then checks `target/payplay.jar` and `target/classes/.../Cli.class` | 0 built; 1 failed or an artefact is missing |
| `start.sh` | `bash scripts/start.sh [--engine X] [--routing X] [--providers a,b] [--lab] [--timeout-ms N] [--min-age-ms N] [--heap SIZE]` | validates, builds when stale, stops an old instance, refuses a busy port, generates new secrets, starts the JVM in the background, waits at most 60 s for health | 0 started; 1 any failure (last 30 log lines printed) |
| `stop.sh` | `bash scripts/stop.sh` | SIGTERM, 10 s wait, SIGKILL of that process tree only, only after checking the command line; removes the pid and state files, keeps secrets and logs | 0 always |
| `health.sh` | `bash scripts/health.sh` | prints `engine`, `routing`, `providers`, `lab`, `app`, then `HEALTHY` | 0 up; 1 started but not UP; 2 not running |
| `seed.sh` | `bash scripts/seed.sh` | `POST /lab/reset` (needs `--lab`); prints the JSON answer | 0 reset; 1 the call failed; 2 nothing running or lab off |
| `test.sh` | `bash scripts/test.sh [--class NAME]` | `mvn -q test`, saves the output under `.run/results/`, prints the surefire totals of THIS run | 0 all passed; Maven's status otherwise; 1 usage error |
| `run-scenario.sh` | `bash scripts/run-scenario.sh [list\|S05-NN\|all]` | lists, runs one scenario against the running application, or runs all twelve with a restart each | single: the scenario's status; `all`: 0 when none failed, else 1 |
| `tool.sh` | `bash scripts/tool.sh <command> [options]` | builds if needed, runs the JDK-only lab tool (`duplicates`, `webhook`, `timeline`, `changecost`) | the tool's (0 ok, 2 usage, 3 request failed); 1 when the build fails |
| `reset.sh` | `bash scripts/reset.sh --yes` | stops the application and deletes `.run/` after path checks; keeps `target/` and sources | 0 done; 1 refused or failed |
| `scenarios/S05-NN.sh` | normally through `run-scenario.sh` | automated assertions; writes `.run/results/S05-NN-<timestamp>.txt`; the last line is `scenario_result=PASS\|FAIL\|SKIPPED assertions=N failed=M` | 0 pass or skipped; 1 an assertion failed; 2 a precondition is missing |

## 14. The `.run/` layout

`.run/` is git-ignored, created with mode 700; the files below are mode 600 where they hold a secret. Everything in it is local state of your own machine.

| Path | Content | Secret? |
|---|---|---|
| `.run/app.pid` | pid of the subshell that becomes the JVM | no |
| `.run/port`, `lab`, `engine`, `routing`, `providers` | the values at start (`20501`, `true` or `false`, `refactored` or `legacy`, the routing mode, the provider list); removed by `stop.sh` | no |
| `.run/webhook-secret`, `.run/admin-token` | 48 hex characters each, regenerated at every start | YES: never print, copy or paste |
| `.run/logs/app.log` | standard output and error of the JVM; truncated at every start | no secret is logged by the code (verified only by S05-12 on the Mac) |
| `.run/results/` | `test-<timestamp>.txt`, `<scenario>-<timestamp>.txt`, `last-<id>.txt` | no |

## 15. Ports, paths and checks

| Item | Value | Check |
|---|---|---|
| PayPlay | `127.0.0.1:20501`, cleartext HTTP, bound to loopback by `server.address=127.0.0.1` (a non-loopback value is refused at startup) | `lsof -nP -iTCP:20501 -sTCP:LISTEN` shows one JVM listening on `127.0.0.1` |
| Other PayPlay ports | none | nothing else listens; the in-process providers have no socket |
| Test servers | random ports chosen by the test framework | no clash with 20501 |
| Project folder | the `week-05` folder (contains a space in its parent path) | `pwd` in the scripts is quoted everywhere |
| Writes | only `target/`, `.run/` and (if you create it) `.env` | `git status` after a run shows no unexpected file |

## 16. Verification checklist for this setup

| Question | How to answer | Check |
|---|---|---|
| Does the build resolve (Boot 4.0.0, starter names, `spring.mvc.problemdetails.enabled`)? | step 3 of section 12 | C-01 |
| Does the Jackson 3 strict reader behave as the tests expect? | step 4, classes `StrictJsonTest`, `InputHardeningTest`, `PaymentApiTest` | C-02 |
| Do `payplay.*` and the `${PAYPLAY_...:}` placeholders bind, including the environment variables? | step 4 (`StartupChecksTest`), step 5 and 8 | C-03, C-12 |
| Does HmacSHA256 with constant-time comparison work? | step 4 (`WebhookSignerTest`), scenario S05-09 | C-04 |
| Does cancelling the guard interrupt the vendor sleep? Does the async simulator stop cleanly? | step 4 (provider tests), scenarios S05-05, S05-07 | C-05, C-06 |
| Does the JDK `HttpClient` send `Content-Length` for a POST, and does the body filter answer 411 for a chunked one? | scenarios S05-03, S05-12 | C-07, C-15 |
| Are the latch-released concurrency tests reliable? | step 4 (several runs), scenario S05-03 | C-08 |
| Do bash 3.2 and the macOS tools behave, including `curl -K -`? | steps 2, 5, 6, 8 | C-09, C-10 |
| Are the secrets visible through `ps eww` (accepted lab risk, known defect 14)? | step 9 | C-11 |
| Do the timing bounds hold (timeout 300 ms gives UNKNOWN within 2500 ms; slow UPI confirms in about 1500 ms)? | scenarios S05-05, S05-07 | C-13 |
| Does surefire discover all tests, run classes one after another, and use the random port? | step 4 | C-14, C-18 |
| Does `changecost` scan the right paths and tokens? | step 12 | C-16 |
| Do the engine switch and the lazy webhook emitter start without a bean cycle? | steps 4 and 5, scenario S05-06 | C-17 |
| Is the SHA-256 fingerprint deterministic and the filter order right? | step 7, scenario S05-12 | C-19 |
| Does `GET /lab/patterns` find every class inside the fat jar? | scenario S05-11 | C-20 |

Record every deviation in [17-VERIFICATION.md](17-VERIFICATION.md) with the check id, the command and the first lines of output.

## 17. Troubleshooting

A longer table is in [08-RUNBOOK.md](08-RUNBOOK.md) (symptom, likely cause, diagnose, fix). The ones that appear during setup:

| Symptom | Likely cause | Fix |
|---|---|---|
| `Java 21 is required but found major version N` | another JDK first on `PATH` | select JDK 21 (section 6) |
| `invalid target release: 21` from Maven while `java -version` says 21 | `JAVA_HOME` points at another JDK | section 6 |
| `Could not resolve dependencies`, or an unknown starter name | offline, or Spring Boot 4.0.0 not available (known defect 26) | go online; pin 4.0.3 and record it under C-01 |
| `start.sh`: `port 20501 is already in use by a process that is not ours` | a foreign process, or a JVM started by hand | `lsof -nP -iTCP:20501 -sTCP:LISTEN`, stop it yourself; the script never kills a foreign process |
| `the application did not become ready within 60 seconds` | a startup refusal or a slow machine | read the 30 log lines the script prints; the first line of an `IllegalStateException` names the property |
| `seed.sh` exit 2, or `404 not_found` on `/lab/...` | lab mode off | `bash scripts/start.sh --lab` |
| 401 on the admin call | the token was read before a restart | read `.run/admin-token` again |
| `test.sh`: `no surefire report files from this run were found` | a compilation error | read the Maven output above the summary |
| a scenario exits 2 | a precondition is missing (nothing was asserted) | `bash scripts/start.sh --lab`, or `bash scripts/run-scenario.sh all` |
| `permission denied` running a script | the execute bit is not needed | run it as `bash scripts/<name>.sh` |

## 18. Cleanup

```bash
# working directory: week-05
bash scripts/stop.sh                  # always safe
bash scripts/reset.sh --yes           # DESTRUCTIVE for local files only: deletes .run/ (both secrets, logs, results)
rm -f .env                            # only if you created it from env.example and no longer want it
```

`target/` can be deleted with `mvn clean` or by hand; the next `start.sh` rebuilds it. Nothing outside the project folder is created by the scripts. The Maven repository (`~/.m2`) is shared with other projects: leave it alone.
