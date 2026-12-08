# 02 - Setup (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. No command in this file has been run. Where a fact depends on a tool version, a macOS behaviour,
Maven resolution, a JDK output format or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java behaviour, it is marked
UNVERIFIED or "verify on the Mac". Predicted outputs are labelled PREDICTED. Every size and time is an ESTIMATE.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) |
[07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [17 Verification](17-VERIFICATION.md) | repository guide:
[LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md) (port table, resource budget, troubleshooting basics)

## 1. Two parts, two machines

| Part | Machine | What happens | What must not happen |
|---|---|---|---|
| A. Office generation | Restricted text-generation machine | Source, tests, scripts, scenarios, contracts and documents are written as files | Building, running, installing anything, executing any script, claiming any result |
| B. Personal execution | Your Apple Silicon Mac | You install only what is missing, build, test, run the scenarios and record results | Skipping verification, using `sudo` for anything in this repository, exposing a listener beyond `127.0.0.1`, putting the courier token or the keystore password on a command line, using `curl -k` |

Unlike Week 02 and Week 03, Week 04 needs no Docker and no database: the tracking state is in memory (ADR-002), the courier is a
small JDK program, and TLS uses a self-signed certificate made with `keytool`. Everything needs only JDK 21, Maven, curl and bash.
The ideas of this week (connections, HTTP versions, TLS, deadlines, cancellation, thread models) only show up when real sockets
and a real slow downstream are involved, which is why the courier simulator is a separate process on its own port.

## 2. Part A: office generation (finished)

What exists in `senior-architect/week-04/`:

| Item | Content |
|---|---|
| Build | `pom.xml` (parent, Spring Boot 4.0.0 pinned, UNVERIFIED; Java 21; grpc-java 1.71.0, protobuf-java 3.25.5, protobuf Maven plugin 3.3.0), six module poms under `backend/`, no Maven wrapper |
| Source | `backend/core`, `backend/grpc-contract` (proto), `backend/tracking-mvc`, `backend/tracking-reactive`, `backend/courier-sim`, `backend/lab-tools` (each `src/main/java`; the two Spring modules also `src/main/resources/application.properties`) |
| Tests | `src/test/java` in every module: 330 declared `@Test` methods (core 95, grpc-contract 8, tracking-mvc 130 in 17 classes, tracking-reactive 49 in 7 classes, courier-sim 15, lab-tools 33) plus support classes |
| Contracts | `contracts/consumer-v1-tracking.json`, `contracts/consumer-v1-history.json`, `contracts/openapi-v1.yaml`, `contracts/README.md` |
| Scripts | `scripts/` (12 `.sh` files: `lib`, `build`, `start`, `stop`, `health`, `seed`, `test`, `run-scenario`, `tls-setup`, `courier`, `grpc`, `reset`), `scenarios/` (12 files `S04-01.sh` .. `S04-12.sh`), `env.example` |
| Documents | `README.md`, `SCENARIO_COVERAGE.md`, `docs/01` .. `docs/22`, `docs/adr/` (index plus ADR-001 .. ADR-016) |

What was deliberately not done, and why:

| Not done | Why | Consequence for you |
|---|---|---|
| No compilation | No build tool was permitted on the generation machine | Compile errors are possible, especially Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 package and API moves and the grpc-java stubs (checks C-01, C-02, C-03, C-05) |
| No dependency resolution | Offline generation | The first build needs internet access; the protobuf plugin must resolve `protoc` and the gRPC plugin for macOS arm64 (check C-02) |
| No test run | Same | "330 tests pass" is a PREDICTION |
| No script run or `bash -n` | Same | Bash 3.2 compatibility and macOS tool behaviour (`lsof`, `nc`, `curl`, `od`) are unverified (checks C-16, C-17) |
| No keystore, no TLS handshake | Same | The `keytool` options, the programmatic Tomcat connector and ALPN are untested (checks C-05, C-06, C-07) |
| No Maven wrapper | Wrapper files are generated artefacts and are never fabricated | Optional: generate on the Mac (section 7); until then the scripts use your installed `mvn` |
| No `.env.example` file | The generation tool refuses paths that start with `.env` | The template is `env.example`; copy it to `.env` if you want it (section 9) |
| No measurements | Nothing ran | Every result table in the documents is blank |

To move the folder to the Mac, copy the whole `senior-architect/` directory (for example from a Git repository you own). The parent
folder name contains a space (`senior -architect`): always quote paths.

## 3. Part B: personal execution, in order

1. Verify the toolchain (section 8). Reuse what is installed from the earlier weeks (JDK 21, Maven, curl); do not reinstall a tool
   that already works.
2. Optional: generate the Maven wrapper (section 7).
3. `bash scripts/tls-setup.sh` (optional, only for TLS; section 11.1).
4. `bash scripts/build.sh` (first build, needs internet; section 11.2).
5. `bash scripts/test.sh` (optional but recommended; section 11.3).
6. `bash scripts/start.sh --lab`, `bash scripts/seed.sh`, `bash scripts/health.sh` (sections 11.4 to 11.6).
7. `bash scripts/run-scenario.sh list`, then one scenario at a time ([09 Scenarios](09-SCENARIOS.md)).
8. Record results in [11 Performance](11-PERFORMANCE.md) and [17 Verification](17-VERIFICATION.md); stop with `bash scripts/stop.sh`.

## 4. Software inventory

| Software | Needed version | Why | Check |
|---|---|---|---|
| macOS on Apple Silicon | any currently supported release (ESTIMATE: 13 or later) | Target machine; system bash 3.2 runs the scripts | `uname -m` prints `arm64` |
| JDK | 21 (Temurin, Corretto, Zulu or similar) | Compiler and runtime; supplies `keytool` | `java -version`, `keytool -help` |
| Maven | 3.9.x (or the wrapper, section 7) | Multi-module build and tests | `mvn -v` |
| curl | any macOS version | Requests, health checks, TLS checks (`--cacert`, `--http2`, `-w '%{http_version}'`, `-K -`) | `curl --version` |
| bash | the system 3.2 | All scripts | `/bin/bash --version` |
| `lsof`, `nc` | part of macOS | Port checks (`lsof`) and TCP reachability | `lsof -v` |
| `od`, `tr`, `awk`, `sed`, `grep`, `find`, `date` | part of macOS (BSD versions) | Token generation and parsing in the scripts | none |
| `openssl` | optional; macOS ships LibreSSL | Only S04-08 uses it, for a TLS 1.1 refusal check that is skipped when the flag is unsupported; also useful to print the certificate fingerprint | `openssl version` |
| `grpcurl` | optional, NOT required, installed by no script | A second view of the gRPC server (needs `-proto`, there is no reflection) | `grpcurl -version` |
| git | optional | Version control of your results | `git --version` |
| Docker | NOT needed | There is no container in this week | none |

Nothing is installed by any script. Install a missing tool yourself, from its official source or `brew`, after checking the
vendor's instructions.

## 5. Install what is missing

| Tool | Suggested route | Notes |
|---|---|---|
| JDK 21 | `brew install --cask temurin@21` or another vendor's installer | Several JDKs can coexist; section 6 shows how to pick one for this shell only |
| Maven | `brew install maven` | The wrapper (section 7) pins the version per project |
| grpcurl | `brew install grpcurl` (optional) | Only needed for the second view in section 12 |
| curl, openssl, lsof, nc | Already on macOS | none |

Apple Silicon note: the build must resolve a native `protoc` and `protoc-gen-grpc-java` for `osx-aarch_64` through the protobuf
Maven plugin (check C-02). If that artifact is missing for your platform or the plugin version, the documented fallback in the
parent `pom.xml` comment is `org.xolstice.maven.plugins:protobuf-maven-plugin` with `os-maven-plugin`; the proto file does not
change. Record whichever works under C-02 in [17 Verification](17-VERIFICATION.md).

## 6. The `JAVA_HOME` trap

The scripts never read or change `JAVA_HOME`: they call whatever `java` is first on `PATH` and require its major version to be 21
(`require_java21`; an ambient `JAVA_TOOL_OPTIONS` "Picked up" line is tolerated). Maven, however, uses `JAVA_HOME` when it is set.
A shell where `JAVA_HOME` points at another JDK (for example 17) makes `mvn` compile with the wrong release and fail with
`invalid target release: 21` or a class-version error, while `java -version` says 21. Check and, for this shell only, select 21:

```bash
# working directory: any
/usr/libexec/java_home -V
export JAVA_HOME="$(/usr/libexec/java_home -v 21)"
java -version
mvn -v
```

`mvn -v` must print Java version 21 and Maven 3.9.x. Do not add the `export` to a shared profile on the advice of this document;
setting it per shell avoids surprising other projects. (Verify on the Mac: `java_home` output formats vary.) If you prefer, put the
JDK 21 `bin` directory first on `PATH` for this shell instead and leave `JAVA_HOME` unset.

## 7. The Maven wrapper (optional)

```bash
# working directory: week-04
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

This creates `mvnw`, `mvnw.cmd` and `.mvn/`. Week 04's scripts call `mvn` directly (`build.sh`, `test.sh`) and do not use the
wrapper, so it is optional here; generating it only pins the Maven version for your own manual commands. Verify on the Mac: the
plugin version resolved by `wrapper:wrapper`.

## 8. Verify the toolchain

```bash
# working directory: week-04
uname -m
java -version
keytool -help | head -n 3
mvn -v
curl --version | head -n 1
/bin/bash --version | head -n 1
openssl version
```

Predicted: `arm64`; `openjdk version "21...`; the first lines of the keytool usage; Maven 3.9.x with Java 21; a curl version line;
`GNU bash, version 3.2...`; `LibreSSL ...` or `OpenSSL ...` (formats: verify on the Mac).

Shell syntax check of all 24 shell files (12 in `scripts/`, 12 in `scenarios/`). Check C-16:

```bash
# working directory: week-04
for f in scripts/*.sh scenarios/*.sh; do /bin/bash -n "$f" || echo "SYNTAX ERROR: $f"; done
echo "syntax check finished"
```

Predicted: no `SYNTAX ERROR` line. `bash -n` only parses; it cannot find a wrong variable name or a feature that the system bash
3.2 lacks at run time, which is why the loop uses `/bin/bash`. Verify on the Mac.

## 9. The optional `.env` file

`env.example` holds two non-secret tunables. `scripts/lib.sh` reads exactly these two keys from `.env` (line by line, never
sourced as shell code); an exported variable always wins over the file, and a command-line flag of `start.sh` wins over both.

```bash
# working directory: week-04
cp env.example .env
```

| Key | Default | Meaning | Flag that overrides it |
|---|---|---|---|
| `PARCELPATH_HEAP` | `512m` | `-Xmx` of the tracking JVM | `start.sh --heap` |
| `PARCELPATH_TOMCAT_THREADS` | `200` | Tomcat worker threads of the mvc runtimes, 1..500; ignored by the reactive runtime | `start.sh --tomcat-threads` |

Never add a password or token to this file: the courier token and the keystore password are generated, and the scripts ignore
`PB_COURIER_TOKEN` and `PB_TLS_KEYSTORE_PASSWORD` from it. `.env` is git-ignored. `start.sh` prints the source of each setting
(`source: script default`, `.env (NAME)` or `environment (NAME)`).

## 10. Disk, memory and time (ESTIMATE, nothing measured)

| Resource | ESTIMATE |
|---|---|
| Disk: Maven repository | 0.5 GiB or more after the first build (Spring Boot, Tomcat, Netty, grpc-java, protobuf, Jackson, test libraries, the protoc and gRPC plugin binaries) |
| Disk: build output | `backend/*/target/` a few tens of MiB (two Spring Boot jars, the lab-tools dependency jars) |
| Disk: `.run/` | small: pid files, logs, results, the keystore |
| Memory | tracking JVM `-Xmx512m` plus metaspace and threads; the courier simulator JVM (default heap, virtual threads); short-lived lab-tool JVMs; Maven build about 1 GiB peak |
| Time: first build | a few minutes, dominated by dependency download (ESTIMATE) |
| Time: start | 20 to 60 seconds for a Spring Boot start plus the 60 s bounded wait in `start.sh` |

## 11. First run, step by step (all PREDICTED)

### 11.1 `bash scripts/tls-setup.sh` (optional)

```bash
# working directory: week-04
bash scripts/tls-setup.sh
```

Predicted (the password is generated, never printed):

```text
[parcelpath] generating the key pair and the self-signed certificate (valid 30 days)
[parcelpath] exporting the certificate as PEM
created .run/tls/keystore.p12  (password in .run/tls/keystore.pass, mode 600, not printed)
created .run/tls/parcelpath-localhost.pem  (trust anchor for curl --cacert and lab tools --cacert)
SHA-256 fingerprint line from keytool -list (format UNVERIFIED)
next: bash scripts/start.sh --tls --lab
```

The script creates `.run/tls/` (mode 700), a 32-character random password from `/dev/urandom` (mode 600; keytool reads it through
`-storepass:file` and `-keypass:file`), a PKCS12 keystore with alias `parcelpath` (RSA 2048, `CN=localhost`, SAN
`dns:localhost,ip:127.0.0.1`, 30 days) and the PEM certificate. It refuses to overwrite an existing keystore (exit 1) unless you pass
`--force`, which replaces keystore, password and certificate together. If keytool rejects an option (UNVERIFIED, check C-06) the
script removes the partial files and exits 1. To be sure the PEM you trust is the one that was created, compare
`openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -fingerprint -sha256` with the printed fingerprint line.

### 11.2 `bash scripts/build.sh`

```bash
# working directory: week-04
bash scripts/build.sh
```

Predicted: `[parcelpath] building all modules: mvn -q -Dmaven.test.skip=true package`, then one line per artefact
(`artefact ok: backend/tracking-mvc/target/tracking-mvc-1.0.0.jar`, `backend/tracking-reactive/target/tracking-reactive-1.0.0.jar`,
`backend/courier-sim/target/classes`, `backend/lab-tools/target/classes`, `backend/lab-tools/target/lib/ (dependency jars)`), then
`build complete`. The first run needs internet access. Tests are neither compiled nor run (`-Dmaven.test.skip=true`), so a broken
test source never blocks the lab. A failure prints the Maven output and points at checks C-01 and C-02. Every script that needs an
artefact calls `ensure_built` first (it rebuilds only when a source or pom is newer than an artefact), so Maven never runs inside a
timed window.

### 11.3 `bash scripts/test.sh`

```bash
# working directory: week-04
bash scripts/test.sh
bash scripts/test.sh --module core
```

Predicted tail (PREDICTED, not measured; the exact Surefire layout is UNVERIFIED):

```text
tests_run=330 failures=0 errors=0 skipped=0
maven_exit_status=0
```

The Spring tests (`tracking-mvc`, `tracking-reactive`) start their own servers on ephemeral ports with a fake courier, so they need
no running lab and do not collide with ports 20401 to 20405. `test.sh` removes every ambient `PARCELPATH_*`, `SPRING_*`, `SERVER_*`,
`MANAGEMENT_*` and `PB_*` variable first. `--module NAME` runs `mvn -q -pl backend/NAME -am test` for one of `core`, `grpc-contract`,
`tracking-mvc`, `tracking-reactive`, `courier-sim`, `lab-tools`. Output is saved under `.run/results/test-<timestamp>.txt`. If the
total differs from 330, compare per class with [10 Testing](10-TESTING.md).

### 11.4 `bash scripts/start.sh --lab`

```bash
# working directory: week-04
bash scripts/start.sh --lab
```

Predicted final line (the `[parcelpath]` lines before it go to standard error):

```text
started runtime=mvc-platform rest=http://127.0.0.1:20401 grpc=127.0.0.1:20402 tls=off courier=http://127.0.0.1:20405 lab=true
```

Order inside the script: validate flags, build when needed, stop a running tracking runtime (the healthy courier simulator is kept),
refuse to start when a needed port is held by a process that is not ours, start the courier simulator, generate a NEW courier token
(48 hex characters from `/dev/urandom`) into `.run/courier-token` (mode 600), start the JVM in the background with only
`PATH`, `HOME`, `LANG` and `TMPDIR` inherited, and wait at most 60 seconds for REST (`GET /actuator/health`), gRPC (TCP connect),
TLS (with the local certificate) and the courier (`GET /courier/health`). On failure it prints the last 30 lines of
`.run/logs/tracking.log`, stops what it started and exits 1.

### 11.5 `bash scripts/seed.sh`

```bash
# working directory: week-04
bash scripts/seed.sh
```

Predicted: `{"status":"reset","parcels":100,"events":383}`. Exit status 0 reset done, 1 the call failed, 2 nothing to do (no
runtime, or lab mode is off: a restart re-creates the fixture).

### 11.6 `bash scripts/health.sh`

```bash
# working directory: week-04
bash scripts/health.sh
```

Predicted:

```text
runtime=mvc-platform
rest=UP
grpc=UP
courier=UP
tls=off
HEALTHY
```

Exit status 0 healthy, 1 something that should run is DOWN, 2 nothing is started. `grpc=` is a TCP connect (known defect 19).

### 11.7 First requests

```bash
# working directory: week-04
curl -s -i "http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking"
bash scripts/grpc.sh --method GetTracking --parcel PP-000050
bash scripts/run-scenario.sh list
```

Predicted: HTTP 200 with `"eventCount":45`; `grpc_status=OK` and a `body=` line; twelve lines `S04-01  ...` to `S04-12  ...`. More
requests are in the [README](../README.md) quick start and in [08 Runbook](08-RUNBOOK.md).

### 11.8 Stop

```bash
# working directory: week-04
bash scripts/stop.sh
```

Predicted: SIGTERM, a bounded wait of 10 seconds, then SIGKILL only for the pids in `.run/` after checking that the process is one
of ours (jar name or `CourierSimMain`); never `pkill` or `killall`. `bash scripts/stop.sh --keep-courier` stops only the tracking
runtime. Exit status is always 0 (nothing running is not an error).

## 12. Optional: grpcurl

`grpc-call` (a lab tool) is the supported gRPC client. `grpcurl` is an optional second view. The server has no reflection service,
so the proto file is passed explicitly (UNVERIFIED, check C-18):

```bash
# working directory: week-04
grpcurl -plaintext -import-path backend/grpc-contract/src/main/proto -proto parcelpath/v1/parcel_tracking.proto -d '{"parcel_id":"PP-000050"}' 127.0.0.1:20402 parcelpath.v1.ParcelTracking/GetTracking
grpcurl -plaintext -import-path backend/grpc-contract/src/main/proto -proto parcelpath/v1/parcel_tracking.proto -d '{"parcel_id":"PP-000050","limit":20}' 127.0.0.1:20402 parcelpath.v1.ParcelTracking/ListHistory
```

Predicted: JSON of the reply with camelCase names (`parcelId`, `eventCount`, `lastEvent`; the JSON name mapping is grpcurl's).
`grpc.sh` prints the same data in the one-line form of the REST body.

## 13. Every script: usage, effect, exit status

All scripts are invoked as `bash scripts/<name>.sh` from `week-04`. All except `lib.sh` (sourced, never executed) print their own
header comment with `--help` (`reset.sh` prints it to standard error when called without `--yes`). Every script sources `lib.sh`, which sets `umask 077`, defines
the fixed ports and paths, reads `.env` and provides helpers.

| Script | Usage | Effect | Exit status |
|---|---|---|---|
| `lib.sh` | sourced only | Ports, paths, `.env` reader (two keys), `require_java21`, process helpers (`live_pid`, `stop_process`, `port_in_use`), HTTP helpers (`http_call`, `api_get`, `json_val`, `kv`), assertion helpers (`assert_*`, `finish_assertions`), `ensure_built`, `run_lab`, `grpc_call`, courier helpers (`start_courier`, `courier_stat`, `lab_stat`, `courier_event`), `restart_runtime`, `restore_default_runtime` | not applicable |
| `build.sh` | `bash scripts/build.sh` | `mvn -q -Dmaven.test.skip=true package`, then checks and touches the artefacts | 0 built and all artefacts present, 1 failed or an artefact is missing |
| `start.sh` | `bash scripts/start.sh [--runtime mvc-platform\|mvc-virtual\|reactive] [--tomcat-threads N] [--lab] [--tls] [--unbounded-courier] [--courier-delay-ms N] [--no-courier] [--grpc-off] [--heap 512m]` | Starts the courier simulator and ONE tracking runtime in the background; writes `.run/` state; prints one `started ...` line | 0 started, 1 any failure (refusals: `--unbounded-courier` without `--lab`, `--tls` with `reactive`, `--grpc-off` with `reactive`, `--tomcat-threads` outside 1..500, `--courier-delay-ms` outside 0..10000, `--heap` not like `512m` or `2g`, any `--port`, `--tls` before `tls-setup.sh`) |
| `stop.sh` | `bash scripts/stop.sh [--keep-courier]` | SIGTERM, 10 s wait, SIGKILL of the recorded pid tree after confirming it is ours; removes `mode`, `port`, `lab`, `tls-enabled`, `grpc`, the pid files; never touches `.run/tls/` or the token file | 0 always |
| `health.sh` | `bash scripts/health.sh` | Prints `runtime=`, `rest=`, `grpc=`, `courier=`, `tls=` and `HEALTHY` | 0 healthy, 1 DOWN, 2 nothing started |
| `seed.sh` | `bash scripts/seed.sh` | `POST /lab/reset` on the running runtime | 0 reset done, 1 failed, 2 nothing to do |
| `test.sh` | `bash scripts/test.sh [--module NAME]` | `mvn -q test` or `mvn -q -pl backend/NAME -am test`, then a Surefire summary line `tests_run=... failures=... errors=... skipped=...` and `maven_exit_status=...` | Maven's status, 1 usage error |
| `run-scenario.sh` | `bash scripts/run-scenario.sh [list\|S04-NN\|all]` | Lists scenarios, runs one (uses the runtime that already runs) or runs all in order after preparing the default runtime for each (`start.sh --lab`); prints a PASS / FAIL / SKIPPED table for `all`; keeps `.run/results/last-<id>.txt` | the scenario's status for one scenario (0 pass, 1 fail, 2 precondition missing); for `all` 1 when any failed |
| `tls-setup.sh` | `bash scripts/tls-setup.sh [--force]` | Creates the keystore, password file and PEM under `.run/tls/` (section 11.1) | 0 created, 1 refused or keytool failed |
| `courier.sh` | `bash scripts/courier.sh start [--delay-ms N]` \| `stop` \| `delay N` \| `stats` \| `reset` \| `status` | Controls the simulator on 20405: start (a healthy one is kept, its delay set and counters reset), stop, `POST /courier/config?delayMs=N`, `GET /courier/stats`, `POST /courier/stats/reset`, `courier=UP\|DOWN` | 0 done, 1 failure (not running, request failed, usage error; `status` 1 when DOWN) |
| `grpc.sh` | `bash scripts/grpc.sh --method GetTracking\|ListHistory\|GetEta --parcel ID [--limit N] [--cursor C] [--deadline-ms D] [--cancel-after-ms X]` | Forwards to `Cli grpc-call --target 127.0.0.1:20402`; prints `grpc_status=`, `error_code=`, `body=`, `result=done` | the tool's status (no arguments: 1) |
| `reset.sh` | `bash scripts/reset.sh --yes` | Stops everything and deletes `.run/` after path checks; nothing without `--yes` | 0 done or nothing to delete, 1 refused or failed |

The lab tools are run with `java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli
<command> [options]` from `week-04` (the scripts do this through `run_lab`). Commands: `parity`, `connbench`, `grpcbench`, `serbench`,
`slowload`, `abort`, `contract`, `grpc-call`; `--help` prints the usage and exits 0. Exit status: 0 the tool ran to completion (even
when it reports `parity_ok=false`: the scenario decides), 2 usage error (unknown option, value out of range, a target that is not
`127.0.0.1` or `localhost`), 3 unexpected exception. The tools write `key=value` lines to standard output (final line
`result=done`) and diagnostics to standard error.

## 14. The `.run/` layout

`.run/` is created by the scripts (mode 700, git-ignored) and is safe to delete with `bash scripts/reset.sh --yes`.

| Path | Content | Mode and notes |
|---|---|---|
| `.run/tracking.pid` | Pid of the tracking JVM (the pid of a subshell that becomes the JVM a moment later) | removed by `stop.sh` |
| `.run/courier.pid` | Pid of the courier simulator JVM | removed by `stop.sh` unless `--keep-courier` |
| `.run/mode` | `mvc-platform`, `mvc-virtual` or `reactive` | removed by `stop.sh`; `health.sh` and the scenarios read it |
| `.run/port` | `20401` or `20404` (the REST port of the running runtime) | removed by `stop.sh` |
| `.run/lab` | `true` or `false` | removed by `stop.sh` |
| `.run/tls-enabled` | `true` or `false`: whether the running runtime has the TLS connector | removed by `stop.sh`; this is the FLAG FILE |
| `.run/grpc` | `true` or `false`: whether port 20402 is expected | removed by `stop.sh` |
| `.run/courier-token` | The courier token of the last start (48 hex characters) | mode 600, never printed; left in place by `stop.sh` until `reset.sh --yes` |
| `.run/logs/tracking.log`, `.run/logs/courier.log` | Standard output and error of the two JVMs | the first place to look |
| `.run/results/` | `test-<timestamp>.txt`, `<scenario>-<timestamp>.txt`, `last-<id>.txt` | contains no secret |
| `.run/tls/keystore.p12` | PKCS12 keystore (alias `parcelpath`) | directory mode 700, file mode 600; created by `tls-setup.sh` |
| `.run/tls/keystore.pass` | Random keystore password (32 characters) | mode 600, never printed, never on a command line; read by `start.sh --tls` and put in `PB_TLS_KEYSTORE_PASSWORD` |
| `.run/tls/parcelpath-localhost.pem` | The certificate: the trust anchor for `curl --cacert` and the lab tools `--cacert` | mode 600 |

Important distinction (fixed by the review round, known defect 24): `.run/tls-enabled` is the on/off FLAG FILE of the running
runtime; `.run/tls/` is the KEYSTORE DIRECTORY and is never touched by `stop.sh`. A keystore therefore survives restarts and
a `--tls` start can be repeated without running `tls-setup.sh` again until the certificate expires after 30 days.

Visibility: the token and the keystore password also exist in the environment of the JVM, which the same OS user can read with
`ps eww` (accepted local-lab residual risk, known defect 11, check C-17). Heap dumps and Java Flight Recorder files, if you take
them, may contain that environment. Treat `.run/` as sensitive.

## 15. Ports, paths and checks

| Port | Use | Bound to | Check |
|---|---|---|---|
| 20401 | REST (HTTP/1.1 and h2c), actuator, `/lab/**` in lab mode (mvc runtimes) | `127.0.0.1` | `lsof -nP -iTCP:20401 -sTCP:LISTEN` |
| 20402 | gRPC plaintext (mvc runtimes) | `127.0.0.1` | `lsof -nP -iTCP:20402 -sTCP:LISTEN` |
| 20403 | REST over TLS (only with `--tls`) | `127.0.0.1` | `lsof -nP -iTCP:20403 -sTCP:LISTEN` |
| 20404 | WebFlux REST (reactive runtime) | `127.0.0.1` | `lsof -nP -iTCP:20404 -sTCP:LISTEN` |
| 20405 | Courier simulator | `127.0.0.1` | `lsof -nP -iTCP:20405 -sTCP:LISTEN` |

Predicted: the listening address in `lsof` is `127.0.0.1`, never `*`. Port numbers follow the repository rule `20000 + week x 100 + n`
([LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md)). The TLS port answers a certificate for `localhost` and `127.0.0.1`
only: use `https://localhost:20403` with `--cacert .run/tls/parcelpath-localhost.pem`. macOS specifics: use the system `bash` (3.2);
`date`, `sed`, `stat`, `ps`, `od` and `lsof` are BSD versions whose flags differ from GNU; the scripts use portable forms (verify on
the Mac, check C-16). Quote every path: the repository path contains a space.

## 16. Verification checklist for this setup

| Step | Command | Predicted result | Result (fill in) |
|---|---|---|---|
| 1 | `uname -m` | `arm64` | |
| 2 | `java -version` | 21 | |
| 3 | `mvn -v` | 3.9.x on Java 21 | |
| 4 | syntax check loop (section 8) | no `SYNTAX ERROR` | |
| 5 | `bash scripts/build.sh` | five `artefact ok` lines (the last for the dependency jars), `build complete` | |
| 6 | `bash scripts/test.sh` | `tests_run=330 failures=0 errors=0` | |
| 7 | `bash scripts/start.sh --lab` then `health.sh` | `started runtime=mvc-platform ...`, `HEALTHY` | |
| 8 | `bash scripts/seed.sh` | `{"status":"reset","parcels":100,"events":383}` | |
| 9 | `bash scripts/grpc.sh --method GetTracking --parcel PP-000050` | `grpc_status=OK` | |
| 10 | `lsof` on 20401 to 20405 | `127.0.0.1` only | |
| 11 | `bash scripts/tls-setup.sh` | keystore, password file, PEM created | |
| 12 | `bash scripts/run-scenario.sh list` | 12 scenarios | |

## 17. Troubleshooting

| Symptom | Likely cause | What to do |
|---|---|---|
| `required command not found: mvn` (or `java`, `curl`, `keytool`) | Tool missing from `PATH`; a missing tool makes a scenario exit 1, not 2 (known defect 21) | Install it (section 5), open a new shell |
| `Java 21 is required but found major version N` | Wrong `java` first on `PATH` | Section 6 |
| `invalid target release: 21` during the build | `JAVA_HOME` points at another JDK | Section 6 |
| Maven cannot resolve Spring Boot 4.0.0 or a starter | Offline, proxy, or a starter name that differs (UNVERIFIED) | Connect once; check `~/.m2/settings.xml`; record under check C-01; the starter names are `spring-boot-starter-webmvc`, `spring-boot-starter-webflux`, `spring-boot-starter-actuator` |
| Build fails in `grpc-contract` (protoc or plugin not found, no `osx-aarch_64` artifact) | The protobuf plugin or its binaries do not resolve for this platform or version | Check C-02; use the fallback plugin described in the parent `pom.xml` comment; the proto file does not change |
| Compile errors mentioning moved packages (`tools.jackson`, `org.springframework.boot.tomcat`, Reactor Netty) | Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 API moves | Fix and record in [17 Verification](17-VERIFICATION.md) (checks C-01, C-03, C-05) |
| `start.sh`: port 20401 (or 20402, 20403, 20404, 20405) is already in use by a process that is not ours | Another program or a runtime started by hand | `lsof -nP -iTCP:20401 -sTCP:LISTEN`; stop that process; `start.sh` has no `--port` |
| `start.sh`: `the runtime did not become ready within 60 seconds` | Startup error (a refused option, a bad property, a port bind failure), slow first start | `tail -n 50 .run/logs/tracking.log`; the script already printed the last 30 lines |
| Startup log: `parcelpath.lab.unbounded-courier=true is a lab-only option and requires parcelpath.lab.enabled=true` | `--unbounded-courier` without `--lab` (the script normally refuses first) | Add `--lab` |
| `start.sh --tls`: `TLS needs a local keystore ...` | No `.run/tls/` material yet | `bash scripts/tls-setup.sh` |
| `tls-setup.sh`: keytool usage text, `keytool -genkeypair failed` | An option is not accepted by the macOS JDK 21 keytool (UNVERIFIED) | Check C-06; the script removed partial files; record the keytool version |
| `curl: (60) SSL certificate problem` with `--cacert` | The PEM does not match the keystore, the certificate expired (30 days) or the file is from an older keystore | Use `https://localhost:20403` (the certificate also lists `IP:127.0.0.1`, but `localhost` is the documented form); recreate with `tls-setup.sh --force`; never use `-k` |
| `curl: (35)` or `(56)` against 20403 | The connector is not speaking TLS | `.run/logs/tracking.log`; check C-05 |
| `http_version` prints 1.1 instead of 2 | ALPN `h2` not offered by the connector, or an older curl | Check C-05, C-07 |
| `health.sh` prints `grpc=DOWN` | gRPC port not open: runtime is `reactive` or `--grpc-off`, or the JVM is starting | `cat .run/grpc`; wait; check the log |
| `seed.sh` exits 2 | Lab mode is off or nothing runs | `bash scripts/start.sh --lab` |
| `/lab/*` answers 404 `not_found` | Lab mode is off | `bash scripts/start.sh --lab` |
| POST events answers 503 `courier_updates_disabled` | The runtime was started outside `start.sh` without `PB_COURIER_TOKEN` | Start through `start.sh` (it generates the token) |
| POST events answers 401 | The token file is from an earlier start | The token changes at every start: read `.run/courier-token` again |
| ETA answers 502 `courier_unavailable` | The courier simulator is not running | `bash scripts/courier.sh status`, then `bash scripts/courier.sh start` |
| ETA answers 504 `deadline_exceeded` | The courier delay is longer than the budget (this is the designed behaviour) | `bash scripts/courier.sh delay 0` or raise `X-Deadline-Ms` (at most 5000) |
| A scenario exits 2 `precondition failed` | The needed runtime or lab mode is not running | Start what the header says, usually `bash scripts/start.sh --lab`, or use `run-scenario.sh all`, which prepares each scenario |
| `run-scenario.sh S04-11 --with-tests` is ignored | The runner cannot pass the flag (known defect 20) | `bash scenarios/S04-11.sh --with-tests` directly |
| `HttpContractSuite` or the `contract` tool reports failures after you posted events | The suite assumes a fresh fixture (known defect 22) | `bash scripts/seed.sh` or restart first |
| `Tests run` is not 330 | A test did not compile or Surefire counts differently | Compare per class with [10 Testing](10-TESTING.md); record it |
| `ps eww` shows the token | Known and accepted for the local lab (known defect 11) | Use the lab only on a machine you control |

## 18. Cleanup

```bash
# working directory: week-04
bash scripts/stop.sh
bash scripts/reset.sh --yes
```

`reset.sh --yes` is destructive and says so: it stops the tracking runtime and the courier simulator and deletes `.run/` (pid files,
logs, results, the courier token, the keystore, the password file and the certificate) after checking that the folder is a real
directory whose resolved path is exactly `<project>/.run`. It never touches the sources or `backend/*/target/`. Without `--yes` it
does nothing. There is no database and no container to remove. Copy `.run/results/` first if you want to keep evidence.
