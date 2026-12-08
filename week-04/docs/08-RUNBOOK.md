# 08 - Runbook (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Every command was written by reading the scripts and the code; every response, log line and number below is PREDICTED (derived from the code and the fixture formulas) or ILLUSTRATIVE (an invented example value such as a pid, a request id or a timestamp that depends on the run).
Nothing was compiled or started, so nothing here has been observed. Commands that depend on macOS, JDK output formats, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java behaviour are marked "verify on the Mac" and name a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)).
All data is fictional (parcels, couriers, cities and hubs are invented) and no real carrier, tracking number or personal data is involved. No secret is written in this document: the courier token and the TLS keystore password are generated per run into `.run/`.

Related: configuration keys and flags in [07-CONFIGURATION.md](07-CONFIGURATION.md), the code behind each response in [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), the formulas behind the timeouts in [05-NOTES.md](05-NOTES.md), the scenarios in [09-SCENARIOS.md](09-SCENARIOS.md),
the test strategy in [10-TESTING.md](10-TESTING.md), first-time setup in [02-SETUP.md](02-SETUP.md), incident write-ups in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), the security notes in [12-SECURITY.md](12-SECURITY.md), the performance method in [11-PERFORMANCE.md](11-PERFORMANCE.md) and the local environment of the whole curriculum in [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

Contents: 1 Conventions, 2 Bootstrap, 3 Build, start order, runtimes and readiness, 4 Seed and reset of the fixture, 5 Sample requests with predicted responses, 6 gRPC calls, 7 Courier simulator and courier outage handling, 8 Local TLS: setup, use and expiry, 9 Token handling,
10 Logs and lab statistics, 11 Scenarios and tests, 12 Lab tools, load and thread dumps, 13 Stop and reset, 14 Backup and restore (not applicable), 15 Troubleshooting tree, 16 Symptom table, 17 Command cheat sheet, 18 Daily checklist.

---

## 1. Conventions

- Working directory is `week-04` unless a block says otherwise. The folder name of the curriculum contains a space, so quote it:

```bash
# working directory: anywhere (adjust to where the folder was copied)
cd "$HOME/Downloads/senior -architect/senior-architect/week-04"
```

- Scripts are invoked as `bash scripts/<name>.sh` (no execute bit needed). Everything is bound to `127.0.0.1`. Ports are fixed (there is no `--port` option):

| Port | What | When |
|---|---|---|
| 20401 | REST over cleartext HTTP (HTTP/1.1 and h2c) | `mvc-platform` and `mvc-virtual` |
| 20402 | gRPC, plaintext | the two mvc runtimes (not with `--grpc-off`) |
| 20403 | REST over TLS (TLS 1.3 and 1.2, ALPN `h2` and `http/1.1`) | only `start.sh --tls` on an mvc runtime |
| 20404 | WebFlux REST (HTTP/1.1 and h2c) | `reactive` runtime only (no gRPC, no TLS: 17 section 8 item 4) |
| 20405 | courier simulator (the slow downstream) | always, started by `start.sh` unless `--no-courier` |

- Exactly one tracking runtime runs at a time, plus the courier simulator. State is in memory (ADR-002, 17 section 8 item 1): a restart re-creates the fixture and forgets every courier event. There is no database, no Docker and no container.
- Base URLs in the examples: `http://127.0.0.1:20401` (mvc runtimes) and `http://127.0.0.1:20404` (reactive). The scripts read `.run/port` by themselves; for hand-typed commands use the port of the runtime you started (`cat .run/port`).
- The courier token is NEVER put on a command line. The only pattern used here is curl's stdin configuration, the same idea as `courier_token_config` in `scripts/lib.sh`:

```bash
# working directory: week-04
printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -K - -X POST \
  "http://127.0.0.1:20401/api/v1/parcels/PP-000030/events" \
  -H 'Content-Type: application/json' \
  --data '{"eventId":"rb-demo-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"picked up"}'
```

  `printf` is a shell builtin, so the token is in no argument list that `ps` can show; the `cat` inside the command substitution receives only a file name (verify on the Mac, check C-17). Never echo the token, never paste it into a ticket or a chat.
- Event ids (`rb-demo-0001` and so on) must match `^[A-Za-z0-9._-]{8,64}$` and are remembered until the next restart or `POST /lab/reset`: sending the same id with the same content is a replay (200), with different content a conflict (409).
- "PREDICTED" means read from the code, not observed. Replace the prediction by what you see and record any difference in [17-VERIFICATION.md](17-VERIFICATION.md).
- macOS is the target (bash 3.2, BSD tools). The scripts avoid GNU-only options, but `lsof`, `nc`, `curl` flags and `ps` output are checked only on the Mac (check C-16). Under Git Bash on Windows the class path separator is handled by `lib.sh`, everything else is UNVERIFIED.

---

## 2. Bootstrap

First-time preparation is in [02-SETUP.md](02-SETUP.md). The short form, each line with its expected result:

```bash
# working directory: week-04
java -version 2>&1 | sed -n '1,2p'     # a line with version "21..." (the scripts parse the major version and refuse anything else)
mvn -v | sed -n '1p'                   # Maven 3.9.x on Java 21 (no wrapper is committed)
command -v curl keytool                # curl and keytool must exist; keytool ships with the JDK
command -v openssl lsof nc             # optional helpers (certificate checks, port owner, TCP probe)
```

Environment hygiene before running Maven yourself (the scripts scrub it, a direct `mvn` does not):

```bash
# working directory: week-04
env | grep -E '^(PARCELPATH_|SERVER_|SPRING_|MANAGEMENT_|PB_|JAVA_TOOL_OPTIONS|JDK_JAVA_OPTIONS)' || echo "clean"
```

PREDICTED: prints `clean`. A leftover `JAVA_TOOL_OPTIONS` makes every JVM print a `Picked up ...` line (the scripts tolerate it and remove it for the application JVMs, 17 section 8 item 27 FIXED, but your own commands would show it).

Optional: `cp env.example .env` to set `PARCELPATH_HEAP` (default `512m`) and `PARCELPATH_TOMCAT_THREADS` (default `200`). `.env` never holds a secret; the scripts read only those two keys, never source the file, and an exported variable beats the file; a start flag beats both (section "The .env file" in [07-CONFIGURATION.md](07-CONFIGURATION.md)).
Java is whatever `java` and `mvn` are on `PATH`: the scripts never read or change `JAVA_HOME`.

The first build needs internet access for Maven (dependency download, and the protoc and gRPC plugin binaries for macOS arm64: check C-02). Nothing else is downloaded.

---

## 3. Build, start order and readiness

The order is always: build (once), courier simulator, tracking runtime. `start.sh` does all of it, so one command is enough; the steps are shown separately to explain what each does.

### 3.1 Build

```bash
# working directory: week-04
bash scripts/build.sh
```

Runs `mvn -q -Dmaven.test.skip=true package` once (tests are neither compiled nor run, so a broken test source never blocks the lab) and checks the artefacts. PREDICTED stderr lines (one per artefact; paths relative to `week-04`):

```text
[parcelpath] building all modules: mvn -q -Dmaven.test.skip=true package   (in <absolute path>)
[parcelpath] artefact ok:      backend/tracking-mvc/target/tracking-mvc-1.0.0.jar
[parcelpath] artefact ok:      backend/tracking-reactive/target/tracking-reactive-1.0.0.jar
[parcelpath] artefact ok:      backend/courier-sim/target/classes/com/senior/parcelpath/courier/CourierSimMain.class
[parcelpath] artefact ok:      backend/lab-tools/target/classes/com/senior/parcelpath/lab/Cli.class
[parcelpath] artefact ok:      backend/lab-tools/target/lib/ (dependency jars)
[parcelpath] build complete
```

Every script that needs an artefact calls `ensure_built` first (before any timed window): it rebuilds when an artefact is missing or a `pom.xml` or `src/main` file is newer. A Maven failure stops with `Maven build failed` and points at checks C-01 (Boot 4.0.0 and the starter names) and C-02 (grpc-java, protobuf and the protoc plugin).

### 3.2 start.sh: runtimes and flags

```bash
# working directory: week-04
bash scripts/start.sh                              # mvc-platform, lab off (secure defaults)
bash scripts/start.sh --lab                        # mvc-platform with /lab/** and the lab-only options (the scenario default)
bash scripts/start.sh --runtime mvc-virtual --lab  # same code, Tomcat on virtual threads
bash scripts/start.sh --runtime reactive --lab     # WebFlux on 20404, no gRPC, no TLS
bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500   # a small pool and a slow courier (S04-10 shape)
bash scripts/start.sh --lab --unbounded-courier --courier-delay-ms 3000  # the FLAWED baseline (S04-05 part B); refused without --lab
bash scripts/start.sh --lab --tls                  # adds 20403 (after: bash scripts/tls-setup.sh)
bash scripts/start.sh --grpc-off                   # no gRPC server on 20402
bash scripts/start.sh --no-courier                 # do not start the simulator (a healthy one that already runs is left alone)
```

| Flag | Effect | Refused when |
|---|---|---|
| `--runtime mvc-platform`, `mvc-virtual` or `reactive` | which jar runs: `tracking-mvc` (`spring.threads.virtual.enabled=false` or `true`) or `tracking-reactive` | any other value |
| `--tomcat-threads N` | `server.tomcat.threads.max`, 1 to 500 (default `PARCELPATH_TOMCAT_THREADS` or 200); ignored (with a note) by `reactive` | outside 1..500 |
| `--lab` | `parcelpath.lab.enabled=true`: `/lab/**` endpoints and lab-only options | n/a |
| `--tls` | `parcelpath.tls.enabled=true` plus the keystore path | `reactive`; keystore, password file or PEM missing (prints `bash scripts/tls-setup.sh`) |
| `--unbounded-courier` | the flawed baseline: ETA waits without timeout or deadline | without `--lab` |
| `--courier-delay-ms N` | default delay of the simulator, 0 to 10000 (default 0); ignored with `--no-courier` | outside 0..10000 |
| `--grpc-off` | `parcelpath.grpc.enabled=false` | `reactive` |
| `--heap 512m` | `-Xmx` (default `PARCELPATH_HEAP` or `512m`) | not like `512m` or `2g` |
| `--port` | not offered | always (message lists the fixed ports) |

What `start.sh` does, in order (read from the script): validates every flag before it builds or stops anything; builds when stale; runs `stop.sh --keep-courier` (a running tracking runtime is stopped, a healthy courier is kept); refuses to start when a needed port is in use by a process that is not ours;
prints the effective settings with their source; starts the courier simulator (a healthy one is reused: its delay is set and its counters are reset); generates a NEW 48-hex-character courier token into `.run/courier-token` (mode 600) at EVERY start; starts the JVM with a cleaned environment
(only `PATH`, `HOME`, `LANG`, `TMPDIR` plus the two secrets it needs) and waits at most 60 seconds for REST health, the gRPC port, TLS health (with the local certificate) and the courier. PREDICTED stderr lines of a default start (pids ILLUSTRATIVE):

```text
[parcelpath] effective runtime         = mvc-platform
[parcelpath] effective lab endpoints   = true
[parcelpath] effective heap            = 512m  (source: script default)
[parcelpath] effective tomcat threads  = application default (200)
[parcelpath] effective grpc / tls      = on / off
[parcelpath] effective unbounded ETA   = false
[parcelpath] effective courier delay   = 0 ms
[parcelpath] ignored inherited variables: none
[parcelpath] courier simulator ready: http://127.0.0.1:20405 (pid 41872, default delay 0 ms)
[parcelpath] pid 41875, log .run/logs/tracking.log, courier token file .run/courier-token (mode 600, never printed; delete .run with: bash scripts/reset.sh --yes)
started runtime=mvc-platform rest=http://127.0.0.1:20401 grpc=127.0.0.1:20402 tls=off courier=http://127.0.0.1:20405 lab=true
```

Exit status 0 started, 1 any failure (on failure it prints the last 30 lines of `.run/logs/tracking.log`, stops what it started and exits). Ambient `PARCELPATH_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*`, `PB_*`, `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` and `_JAVA_OPTIONS` are named in the `ignored inherited variables` line (names only) and removed.

Files written while a runtime is up (read by `lib.sh` `refresh_urls`; removed by `stop.sh`): `.run/tracking.pid`, `.run/courier.pid`, `.run/mode`, `.run/port` (20401 or 20404), `.run/lab`, `.run/tls-enabled` (the TLS flag; `.run/tls/` is only the keystore directory, 17 section 8 item 24 FIXED), `.run/grpc`, plus `.run/courier-token` (kept until `reset.sh --yes`).

### 3.3 Runtime switching

A runtime switch is a restart: there is no hot switch. `start.sh` stops the running tracking runtime itself, so switching is one command. The courier simulator is reused with its delay set and counters reset.

| From to | Command | What changes | Check afterwards |
|---|---|---|---|
| any to platform threads | `bash scripts/start.sh --lab` | `spring.threads.virtual.enabled=false`, 200 Tomcat threads, ports 20401 and 20402 | `cat .run/mode` prints `mvc-platform` |
| any to virtual threads | `bash scripts/start.sh --runtime mvc-virtual --lab` | `spring.threads.virtual.enabled=true` (check C-08), same ports | `GET /lab/stats?format=flat` contains the line `runtime.virtualThreads=true` (section 10) |
| any to WebFlux | `bash scripts/start.sh --runtime reactive --lab` | REST on 20404, gRPC and TLS gone, Netty event loops | `cat .run/port` prints `20404`; `bash scripts/health.sh` prints `grpc=off` |
| any to a small pool | `bash scripts/start.sh --lab --tomcat-threads 20` | `server.tomcat.threads.max=20` | `curl -sS http://127.0.0.1:20401/lab/config` shows `runtime.tomcatMaxThreads` 20 |

Every restart forgets courier events (PP-000030 is CREATED with one event again) and issues a new token: re-read `.run/courier-token` after a restart (the scripts always read the file at call time). A scenario that restarts the runtime restores `bash scripts/start.sh --lab` in its exit trap, also on failure or Ctrl-C.

### 3.4 Readiness

```bash
# working directory: week-04
bash scripts/health.sh
```

PREDICTED output of a healthy default start (stdout; the last line `HEALTHY`):

```text
runtime=mvc-platform
rest=UP
grpc=UP
courier=UP
tls=off
HEALTHY
```

| Key | Meaning |
|---|---|
| `runtime` | `mvc-platform`, `mvc-virtual`, `reactive`, or `none` (no `.run/mode`) |
| `rest` | `GET /actuator/health` of the port in `.run/port` answers `{"status":"UP"}` |
| `grpc` | TCP connect to `127.0.0.1:20402` (a connect probe, not a gRPC call: 17 section 8 item 19); `off` for `reactive` or `--grpc-off` |
| `courier` | `GET http://127.0.0.1:20405/courier/health` |
| `tls` | `GET https://localhost:20403/actuator/health` with `--cacert .run/tls/parcelpath-localhost.pem`; `off` without `--tls` |

Exit status: 0 everything that is running is UP; 1 something running (or recorded as running) is DOWN, with `UNHEALTHY` and the log locations on stderr; 2 nothing is started (`nothing is started (start it with: bash scripts/start.sh --lab)`).
A simulator that was never started (`--no-courier`) prints `courier=DOWN` without making the status 1. Readiness is three facts, not one: REST UP, the gRPC port open, the courier UP; `GET /actuator/health` answering UP does not prove that an ETA call works (it never calls the courier).
A gRPC end-to-end probe is a real call (section 6): `bash scripts/grpc.sh --method GetTracking --parcel PP-000001`.

---

## 4. Seed and reset of the fixture

The fixture (deterministic, in memory): 100 parcels `PP-000001` .. `PP-000100` (id regex `^PP-[0-9]{6}$`; `PP-000000` matches the regex and answers 404 `parcel_not_found`), statuses 1-30 CREATED, 31-70 IN_TRANSIT, 71-100 DELIVERED, and 383 events (30 + 203 + 150). `PP-000050` has 45 events (history pages of 20, 20 and 5).
Couriers are `CR-01` .. `CR-05`. The application creates the fixture itself at every start.

```bash
# working directory: week-04
bash scripts/seed.sh
```

With the lab endpoints on, `seed.sh` calls `POST /lab/reset` on the running runtime. PREDICTED output and exit status 0:

```text
{"status":"reset","parcels":100,"events":383}
```

Exit status: 0 reset done; 1 the reset call failed (HTTP code and body on stderr); 2 nothing to do (nothing is running, or lab mode is off: the script says that a restart re-creates the fixture). Manual equivalent: `curl -sS -X POST http://127.0.0.1:20401/lab/reset`.
`POST /lab/reset` forgets every courier event, including the event ids used for idempotency; it does not touch the courier simulator or the lab counters (use `POST /lab/stats/reset` for those).

---

## 5. Sample requests with predicted responses

Run these against a freshly started or freshly reset default runtime. Status lines and bodies are PREDICTED from the fixture formulas of the brief (origin `CITIES[i % 8]`, destination `CITIES[(i + 3) % 8]`, `weightGrams = 200 + (i * 37) % 4800`, courier `CR-` plus `(i % 5) + 1`, `createdAt = 2026-01-01T00:00:00Z + (i - 1) hours`, `estimatedDelivery = createdAt + 72 hours` unless DELIVERED).
Recompute on the Mac before trusting a literal value. The error body is always `{"status":N,"error":"<code>","message":"<text>"}`; the tests assert status and `error` code, never the message text, because the message texts differ between MVC and WebFlux (17 section 8 item 18).
Every response carries `X-Request-Id` (an incoming `[A-Za-z0-9_-]{1,64}` value is echoed, otherwise a UUID); tracking, history, list and ETA answers carry `Cache-Control: no-store`.

### 5.1 Health and tracking

```bash
# working directory: week-04
curl -sS http://127.0.0.1:20401/actuator/health
curl -sS -i http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking -H 'X-Request-Id: rb-trace-001'
curl -sS http://127.0.0.1:20401/api/v1/parcels/PP-000001/tracking
curl -sS http://127.0.0.1:20401/api/v1/parcels/PP-000100/tracking
```

PREDICTED: `{"status":"UP"}`; the second call `HTTP/1.1 200` with headers `X-Request-Id: rb-trace-001` and `Cache-Control: no-store` and the body

```json
{"parcelId":"PP-000050","status":"IN_TRANSIT","origin":"Southgate","destination":"Lakeside","weightGrams":2050,"eventCount":45,"lastEvent":{"seq":45,"status":"IN_TRANSIT","location":"Kestrel Hub","note":"Scanned at hub","occurredAt":"2026-01-03T23:00:00Z"},"courierId":"CR-01","estimatedDelivery":"2026-01-06T01:00:00Z"}
```

`PP-000001` is CREATED with `eventCount` 1 and a `lastEvent` `{"seq":1,"status":"CREATED","location":"Eastmere","note":"Label created","occurredAt":"2026-01-01T00:00:00Z"}`, `courierId` `CR-02`; `PP-000100` is DELIVERED and its `estimatedDelivery` is the JSON `null` (the property is kept, not dropped).
The property order is the record component order of `TrackingView`; the consumer contracts do not depend on it.

### 5.2 History (keyset pages)

```bash
# working directory: week-04
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20"
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6MjA"
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20&cursor=aDE6NDA"
```

PREDICTED: page 1 has 20 items (`seq` 1..20) and `"nextCursor":"aDE6MjA"` (base64url without padding of `h1:20`) and `"limit":20`; page 2 has seq 21..40 and `nextCursor` `aDE6NDA` (`h1:40`); page 3 has 5 items (seq 41..45) and `"nextCursor":null`. Items are oldest first. A cursor means "continue after sequence number N", so an event appended between two page calls cannot shift or duplicate rows (S04-03).
An empty `limit=` means the default 20, not an error (17 section 8 item 34 FIXED for the reactive test).

### 5.3 Parcel list (keyset by id)

```bash
# working directory: week-04
curl -sS "http://127.0.0.1:20401/api/v1/parcels?limit=3"
curl -sS "http://127.0.0.1:20401/api/v1/parcels?status=IN_TRANSIT&limit=100"
curl -sS "http://127.0.0.1:20401/api/v1/parcels?limit=100"
```

PREDICTED: the first call returns three `ParcelSummary` items (`parcelId`, `status`, `origin`, `destination`) for `PP-000001`..`PP-000003` and `"nextCursor":"bDE6UFAtMDAwMDAz"` (base64url of `l1:PP-000003`, ILLUSTRATIVE derivation by hand), `"limit":3`; the second returns 40 items; the third returns all 100 in one page with `nextCursor` null. A history cursor (`h1:`) used on the list, or the reverse, is 400 `invalid_cursor`.

### 5.4 A courier event, a replay and refusals

```bash
# working directory: week-04  (the token comes from .run/courier-token over stdin, section 9)
printf 'header = "X-Courier-Token: %s"\n' "$(cat .run/courier-token)" | curl -sS -i -K - -X POST \
  http://127.0.0.1:20401/api/v1/parcels/PP-000030/events -H 'Content-Type: application/json' \
  --data '{"eventId":"rb-demo-0001","status":"IN_TRANSIT","location":"Aster Hub","note":"picked up"}'
```

PREDICTED: `HTTP/1.1 201` and a body of the shape `{"eventId":"rb-demo-0001","event":{"seq":2,"status":"IN_TRANSIT","location":"Aster Hub","note":"picked up","occurredAt":"<server clock, UTC, seconds, Z>"},"replayed":false}`; tracking of `PP-000030` then shows `IN_TRANSIT` and `eventCount` 2.
Run the same command again: PREDICTED `HTTP/1.1 200`, `"replayed":true`, the same event, `eventCount` still 2.

| Request (POST events unless noted) | PREDICTED status and `error` | Meaning |
|---|---|---|
| same `eventId`, another `location` | 409 `event_id_reused` | the id is bound to other content; nothing appended |
| `IN_TRANSIT` on a DELIVERED parcel (`PP-000100`) | 409 `invalid_transition` | DELIVERED may be followed by nothing |
| `"status":"CREATED"` (valid name that may not follow) | 409 `invalid_transition` | CREATED is never an allowed next status |
| `"status":"LOST"` (unknown name) | 400 `invalid_status` | exact upper-case names only |
| wrong or missing `X-Courier-Token` | 401 `unauthorized` | the token check comes after the 411 and 413 size checks and before id validation and body parsing |
| runtime started by hand without `PB_COURIER_TOKEN` | 503 `courier_updates_disabled` | secure default: no token configured means no updates |
| body `{"eventId":` (truncated) | 400 `malformed_json` | |
| an extra property such as `"colour"` | 400 `invalid_request` | strict reader (ADR-012; 17 section 8 item 12) |
| `location` longer than 60 characters, or `note` over 200 | 400 `invalid_request` | field rules |
| no `Content-Length` (`Transfer-Encoding: chunked`) | 411 `length_required` | decided from the header alone |
| more than 16384 body bytes | 413 `payload_too_large` | |
| `Content-Type: text/plain` | 415 `unsupported_media_type` | |
| `GET /api/v1/parcels/PP-12/tracking` | 400 `invalid_parcel_id` | 400 comes before 404 |
| `GET /api/v1/parcels/PP-000999/tracking` | 404 `parcel_not_found` | |
| `GET .../history?limit=0` (or 101) | 400 `invalid_limit` | limit is 1..100, default 20 |
| `GET .../history?cursor=not-a-cursor` | 400 `invalid_cursor` | |
| `GET /api/v1/parcels?status=LOST` | 400 `invalid_status` | |
| `GET /nope` | 404 `not_found` | |
| `POST /api/v1/parcels/PP-000050/tracking` | 405 `method_not_allowed` | |
| `GET /lab/stats` with lab mode off | 404 `not_found` | every method on `/lab/**` |

Two documented differences between the runtimes: a POST to an unknown path under `/api/v1` gives 405 on MVC and 404 on the reactive runtime (17 section 8 item 17), and Tomcat-level rejections on MVC (an invalid request line, bad percent-encoding, bad UTF-8 in the path) use Boot's own JSON body without `X-Request-Id` (item 16). All 21 error codes are listed in `contracts/openapi-v1.yaml`.

### 5.5 The ETA and the deadline budget

```bash
# working directory: week-04
curl -sS -w '\n%{http_code} %{time_total}s\n' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
curl -sS -w '\n%{http_code} %{time_total}s\n' -H 'X-Deadline-Ms: 500' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
curl -sS -w '\n%{http_code}\n' -H 'X-Deadline-Ms: 0' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta
curl -sS -w '\n%{http_code}\n' http://127.0.0.1:20401/api/v1/parcels/PP-000100/eta
```

PREDICTED with the courier delay at 0: `200 {"parcelId":"PP-000050","courierId":"CR-01","etaMinutes":35,"source":"courier"}` in a few milliseconds (`etaMinutes = 15 + (50 * 7) % 165 = 35`); the second call is the same answer; `X-Deadline-Ms: 0` is 400 `invalid_deadline` (valid range 1..5000, default 1000);
the delivered parcel is 409 `already_delivered`. The courier is only called after the id, the deadline and the parcel state are validated (404 and 409 come before any courier traffic). With the courier delay at 3000 ms (`bash scripts/courier.sh delay 3000`) the second call is PREDICTED `504 deadline_exceeded` after about 500 ms:
the courier call gets `max(1, remaining - 50)` = 450 ms and the handler answers shortly after it (PREDICTED within budget plus 150 ms, asserted at 1500 ms in S04-05, check C-20). The same call on a runtime started with `--unbounded-courier` ignores the header and returns after about 3 s (S04-05 part B).

### 5.6 Lab endpoints (start with `--lab`)

```bash
# working directory: week-04
curl -sS http://127.0.0.1:20401/lab/stats
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat"
curl -sS http://127.0.0.1:20401/lab/config
curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset
curl -sS -X POST http://127.0.0.1:20401/lab/reset
```

PREDICTED shape of `/lab/stats` on a fresh `mvc-platform` runtime (nothing counted yet):

```json
{"runtime":{"mode":"mvc-platform","virtualThreads":false,"tomcatMaxThreads":200,"deadlineDefaultMs":1000,"unboundedCourier":false},"requests":{"total":0,"inFlight":0,"maxInFlight":0,"byStatus":{"200":0}},"connections":{"distinctRemotePorts":0},"threads":{"distinctHandlerThreads":0,"virtualHandlerThreads":0},"courier":{"calls":0,"ok":0,"timeouts":0,"unavailable":0,"cancelled":0},"grpc":{"calls":0,"byCode":{"OK":0}}}
```

`?format=flat` answers `text/plain`, one sorted `path=value` line per value (`courier.cancelled=0`, `requests.byStatus.200=0`, `runtime.mode=mvc-platform`; a null is the empty string); `?format=json` is the same as no parameter; any other value is 400 `invalid_request`. Only `/api/v1/**` is counted, so reading the stats or the health does not change them.
`POST /lab/stats/reset` returns `{"status":"reset"}`; `POST /lab/reset` returns `{"status":"reset","parcels":100,"events":383}`. `/lab/config` shows the effective settings (`runtime`, `ports`, `deadline`, `courier` with `unbounded` and `updatesEnabled`, `grpc`, `tls`, `labEnabled`) and never the token or the keystore password.
The lab endpoints have no token and rely on loopback binding and the lab flag (ADR-013; 17 section 8 item 13: the Host header is not validated, so never run lab mode on a shared or exposed machine).

---

## 6. gRPC calls

The mvc runtimes serve `parcelpath.v1.ParcelTracking` on `127.0.0.1:20402` (plaintext; no reflection service: 17 section 8 item 5). The convenient client is the lab tool `grpc-call`, wrapped by `scripts/grpc.sh` (it fixes `--target 127.0.0.1:20402` and forwards every other argument):

```bash
# working directory: week-04
bash scripts/grpc.sh --method GetTracking --parcel PP-000050
bash scripts/grpc.sh --method ListHistory --parcel PP-000050 --limit 20
bash scripts/grpc.sh --method ListHistory --parcel PP-000050 --limit 20 --cursor aDE6MjA
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --deadline-ms 300
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --cancel-after-ms 200
bash scripts/grpc.sh --method GetTracking --parcel PP-12
```

PREDICTED output keys of every call (exit status 0 whenever the call completed, whatever its gRPC status; the scenario decides): `grpc_status`, `error_code`, `body` (one-line JSON in the REST shape for an OK reply, empty otherwise), then `result=done`.

| Call | PREDICTED `grpc_status` | `error_code` | Note |
|---|---|---|---|
| `GetTracking PP-000050` | `OK` | empty | `body` equals the REST tracking JSON (same-result rule; `estimated_delivery` is an empty string in proto where REST has null) |
| `ListHistory ... --limit 20` | `OK` | empty | same items, `next_cursor` (empty at the end) and effective limit as REST; `limit` 0 means 20 |
| `GetTracking PP-12` | `INVALID_ARGUMENT` | `invalid_parcel_id` | `grpc-call` accepts any identifier-shaped id (1 to 64 of `A-Za-z0-9._-`) so the SERVER rejects it (17 section 8 item 25 FIXED) |
| `GetTracking PP-000999` | `NOT_FOUND` | `parcel_not_found` | |
| `ListHistory` with a bad cursor | `INVALID_ARGUMENT` | `invalid_cursor` | |
| `GetEta PP-000100` | `FAILED_PRECONDITION` | `already_delivered` | |
| `GetEta` with courier down | `UNAVAILABLE` | `courier_unavailable` | |
| `GetEta --deadline-ms 300`, courier delay 3000 ms | `DEADLINE_EXCEEDED` | usually empty | the courier call normally ends as a courier TIMEOUT about 50 ms before the context deadline (`courier.timeouts`, not `courier.cancelled`: 17 section 8 item 30 and 35) |
| `GetEta --cancel-after-ms 200`, courier delay 3000 ms | `CANCELLED` | empty | counted as `courier.cancelled`; the simulator then sees an abort when it finally writes |

`grpc-call` first waits (at most 3 s) for the channel to be READY, only then starts its deadline and cancel timers (17 section 8 item 26 FIXED), and applies a 30 s safety deadline when `--deadline-ms` is absent. Each call starts a JVM (about a second): it is a probe, not a load tool; `grpcbench` is the load tool.
Optional equivalent with `grpcurl` (not installed by any script, UNVERIFIED, check C-18; the proto file is passed explicitly because there is no reflection):

```bash
# working directory: week-04
grpcurl -plaintext -import-path backend/grpc-contract/src/main/proto -proto parcelpath/v1/parcel_tracking.proto \
  -d '{"parcel_id":"PP-000050"}' 127.0.0.1:20402 parcelpath.v1.ParcelTracking/GetTracking
```

The additive v1.1 fields `courier_id` (8) and `estimated_delivery` (9) of the tracking reply are the proof of backward-compatible evolution on the proto side (`ProtoCompatibilityTest`, section "Backward-compatible contract evolution" of [09-SCENARIOS.md](09-SCENARIOS.md)).

---

## 7. Courier simulator and courier outage handling

The courier simulator is the slow downstream (plain JDK `HttpServer` on virtual threads, loopback, no token, a lab tool and not part of the product). It answers `GET /courier/{courierId}/eta?parcel=PP-000050[&delayMs=N]` after sleeping `delayMs` (0..10000) or the default delay, and records but never obeys `X-Deadline-Ms` (17 section 8 item 15).

```bash
# working directory: week-04
bash scripts/courier.sh status              # courier=UP pid=<pid> url=http://127.0.0.1:20405   (exit 1 and courier=DOWN when not running)
bash scripts/courier.sh delay 3000          # {"defaultDelayMs":3000}
bash scripts/courier.sh stats               # requests, completed, aborted, inFlight, maxInFlight, defaultDelayMs, lastDeadlineHeaderMs
bash scripts/courier.sh reset               # {"status":"reset"}
bash scripts/courier.sh delay 0
bash scripts/courier.sh stop                # SIGTERM, 10 s, then SIGKILL of that pid tree; idempotent
bash scripts/courier.sh start --delay-ms 500
```

PREDICTED `courier.sh stats` on a quiet simulator: `{"requests":0,"completed":0,"aborted":0,"inFlight":0,"maxInFlight":0,"defaultDelayMs":0,"lastDeadlineHeaderMs":-1}` (the last value is -1 when no header was ever seen; verify). Reading the counters:

| Counter | Meaning |
|---|---|
| `requests` | ETA requests that passed validation (a delay was started) |
| `completed` | the answer was written and the exchange closed without an IOException |
| `aborted` | the client had gone: writing the answer raised an IOException (the simulator writes the body in two parts with a 2 ms pause so that the abort is noticed, check C-11) |
| `inFlight`, `maxInFlight` | requests sleeping right now and the peak since the last reset |
| `lastDeadlineHeaderMs` | the last `X-Deadline-Ms` value the tracking service forwarded (the remaining budget at the time of the call) |

### 7.1 Courier outage: what the service does and what to do

PREDICTED behaviour (S04-12): with the simulator stopped, the connection is refused at once, so `GET .../eta` answers `502 courier_unavailable` in a few milliseconds (a refused connect is not a timeout), `courier.unavailable` rises, and tracking, history and the list keep answering 200 (they never call the courier).
A courier that is up but slow is a different failure: 504 `deadline_exceeded` after the budget, `courier.timeouts` rises. A courier that answers with a non-2xx status or a body that is not the expected JSON is 502 as well. Decision table:

| Evidence | Diagnosis | Action |
|---|---|---|
| ETA 502, `bash scripts/courier.sh status` prints `courier=DOWN` | the simulator process is gone or was stopped | `bash scripts/courier.sh start` (no application restart is needed: the HTTP client opens a new connection per attempt); verify with one ETA call |
| ETA 502, courier UP | wrong base URL, or the simulator answers non-2xx | `curl -sS http://127.0.0.1:20405/courier/health`; `curl -sS http://127.0.0.1:20401/lab/config` and read `courier.baseUrl`; read `.run/logs/courier.log` |
| ETA 504 for every call | courier delay above the budget | `bash scripts/courier.sh stats` shows `defaultDelayMs`; `bash scripts/courier.sh delay 0`, or send a larger `X-Deadline-Ms` (at most 5000) |
| ETA 504 only under load | handler or connection saturation, not the courier | section 10 (read `requests.maxInFlight` against `runtime.tomcatMaxThreads`) and S04-10 |
| ETA about 3 s although a deadline was sent | `runtime.unboundedCourier` is `true` | restart without `--unbounded-courier` (section 3.2) |
| `courier=DOWN` in `health.sh` right after `start.sh --no-courier` | by design | `bash scripts/courier.sh start` |

Production reading of the same table (ILLUSTRATIVE, the lab has none of these controls): classify dependency failures (refused gives 502, timeout gives 504), fail fast, keep unrelated endpoints independent, add a retry with a budget and a circuit breaker with half-open probes, and alert on the timeout rate (not the mean latency); see [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) and [adr/ADR-008-deadline-header-and-timeout-budget.md](adr/ADR-008-deadline-header-and-timeout-budget.md).

---

## 8. Local TLS: setup, use and expiry

The TLS connector (20403) exists only on an mvc runtime started with `--tls`. The certificate is self-signed, valid 30 days and trusted only where the PEM is passed explicitly (17 section 8 items 6 and 9: no revocation, no rotation drill; gRPC over TLS and mutual TLS are not demonstrated).

### 8.1 Create the keystore and start with TLS

```bash
# working directory: week-04
bash scripts/tls-setup.sh
bash scripts/start.sh --lab --tls
bash scripts/health.sh
```

PREDICTED `tls-setup.sh` output (paths relative to `week-04`; the fingerprint line is ILLUSTRATIVE and comes from `keytool -list`):

```text
[parcelpath] generating the key pair and the self-signed certificate (valid 30 days)
[parcelpath] exporting the certificate as PEM
created .run/tls/keystore.p12  (password in .run/tls/keystore.pass, mode 600, not printed)
created .run/tls/parcelpath-localhost.pem  (trust anchor for curl --cacert and lab tools --cacert)
Certificate fingerprint (SHA-256): <64 hex characters, ILLUSTRATIVE>
next: bash scripts/start.sh --tls --lab
```

It creates `.run/tls/` (mode 700) with `keystore.p12` (PKCS12, RSA 2048, alias `parcelpath`, `CN=localhost`, SAN `DNS:localhost` and `IP:127.0.0.1`), a random 32-character `keystore.pass` (mode 600, never printed, read by keytool with `-storepass:file`) and the PEM certificate.
It refuses to overwrite an existing keystore unless `--force` (which replaces keystore, password and certificate together). If keytool rejects an option (UNVERIFIED, check C-06) the script removes the partial files and exits 1. After `start.sh --tls`, `health.sh` prints `tls=UP`.

### 8.2 Use it

```bash
# working directory: week-04
curl -sS --cacert .run/tls/parcelpath-localhost.pem https://localhost:20403/api/v1/parcels/PP-000001/tracking
curl -sS --http2 --cacert .run/tls/parcelpath-localhost.pem -o /dev/null -w '%{http_version}\n' https://localhost:20403/api/v1/parcels/PP-000001/tracking
curl -sS https://localhost:20403/api/v1/parcels/PP-000001/tracking; echo "curl exit $?"
curl -sS http://127.0.0.1:20403/api/v1/parcels/PP-000001/tracking; echo "curl exit $?"
openssl s_client -connect localhost:20403 -tls1_1 </dev/null 2>&1 | grep -Ei 'alert|cipher|error' | head -n 5
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli connbench --mode tls-h2 --base https://localhost:20403 --cacert .run/tls/parcelpath-localhost.pem --requests 100
```

PREDICTED (verify on the Mac, checks C-05, C-07): the first call answers 200 with the tracking JSON; the second prints `2` (ALPN `h2`; a curl build without HTTP/2 prints `1.1`); the third fails certificate verification (`curl exit 60`, message like `SSL certificate problem: self-signed certificate`); the fourth gets no valid answer (`curl exit 52`, `56` or `1`, or a 400 from the TLS-aware connector; S04-08 only asserts that it is not 200);
the TLS 1.1 handshake fails (only TLS 1.3 and 1.2 are enabled; the openssl flag may be missing on your build, in which case S04-08 skips that step). Never use `-k` or `--insecure`: it gives encryption without authentication, which is the lesson of S04-08. Use `localhost` (not `127.0.0.1`) in the URL for the curl calls: the SAN carries both, but the JDK tools verify the host name and `localhost` is the documented spelling.

### 8.3 Expiry check and rotation

The certificate lives 30 days from `tls-setup.sh`. Check it before a session (the commands read only the public certificate and the keystore through a password FILE):

```bash
# working directory: week-04
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -enddate -fingerprint -sha256
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -checkend 86400 && echo "valid for at least one more day" || echo "expires within a day (or already expired)"
keytool -list -v -alias parcelpath -storetype PKCS12 -keystore .run/tls/keystore.p12 -storepass:file .run/tls/keystore.pass | grep -E 'Valid from|SHA256'
```

PREDICTED: `notAfter=<date 30 days after creation>` and the fingerprint equal to the one printed at creation (that equality is how you know the PEM you trust is the one in the keystore). An expired certificate shows as curl exit 60 with `certificate has expired`, as `tls=DOWN` in `health.sh`, and as `tls-*` connbench errors.
Rotation drill (not scripted beyond the first command; the running JVM is assumed to keep the old keystore until it restarts, UNVERIFIED):

```bash
# working directory: week-04
bash scripts/tls-setup.sh --force
bash scripts/start.sh --lab --tls
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -enddate
```

`--force` replaces password, keystore and PEM together, so every client that pinned the old PEM must be given the new one (the lab tools and curl read the file at call time). Production adaptation: a real CA with automated renewal (ACME or an internal PKI), the key in a secret store, an expiry alert, HSTS for browsers and mutual TLS between services; see [12-SECURITY.md](12-SECURITY.md) and [adr/ADR-011-local-tls-with-self-signed-keystore.md](adr/ADR-011-local-tls-with-self-signed-keystore.md).
The keystore password is passed to the JVM only as `PB_TLS_KEYSTORE_PASSWORD` and is visible to the same OS user through `ps eww` (accepted lab residual risk, 17 section 8 item 11, check C-17).

---

## 9. Token handling

| Fact | Detail |
|---|---|
| where it lives | `.run/courier-token`, 48 hexadecimal characters, mode 600, inside `.run/` (mode 700) |
| when it changes | at EVERY `start.sh` (a runtime switch, a scenario that restarts the runtime, a manual restart); `stop.sh` does not delete it |
| how the JVM gets it | only as the environment variable `PB_COURIER_TOKEN` (set inside a subshell right before `exec java`); never an argument |
| how a client sends it | header `X-Courier-Token` through curl's stdin configuration (`-K -`), as in section 1; the scenarios use `courier_event` from `lib.sh` |
| how it is compared | constant time, one shared secret for all couriers (17 section 8 item 3: no per-courier identity, rotation or expiry) |
| what the lab tools do | they never handle it (`contract` passes no token, so the courier-event checks of `HttpContractSuite` are skipped there) |
| what is never done | print it, log it, put it in `.env`, `env.example`, a script, a scenario output, a ticket or a chat |

Rotate by restarting (`bash scripts/start.sh --lab`), then re-read the file. A 401 on a call that worked before a restart means the client holds the old token. To destroy it: `bash scripts/reset.sh --yes` (section 13). If a token ever leaked into a terminal log or a shared file, treat it as burned: restart (new token) and delete the log.

---

## 10. Logs and lab statistics

The tracking JVM writes stdout and stderr to `.run/logs/tracking.log` (appended and truncated at every `start.sh`: the script does `: >` on it); the courier simulator writes `.run/logs/courier.log` (appended across starts). Nothing is rotated; `reset.sh --yes` deletes both. Each script's own messages go to the terminal (stderr) with the prefix `[parcelpath]`.

```bash
# working directory: week-04
tail -n 50 .run/logs/tracking.log
tail -n 20 .run/logs/courier.log
grep -E 'gRPC server|effective settings' .run/logs/tracking.log
grep -E 'unexpected error|framework error|unexpected gRPC handler error' .run/logs/tracking.log
```

Lines worth knowing (text fixed in code; the surrounding Spring Boot formatting is verify on the Mac):

| Line | Source | Client saw |
|---|---|---|
| `gRPC server listening on 127.0.0.1:20402 (handlers on ...)` | `GrpcServerLifecycle` | n/a (start-up) |
| `gRPC server disabled (parcelpath.grpc.enabled=false)` | `GrpcServerLifecycle` | n/a (`--grpc-off`) |
| `effective settings: runtime=reactive lab=... unboundedCourier=...` | reactive `StartupChecks` | n/a |
| `unexpected error, request <id>` plus a stack trace | MVC `ApiExceptionHandler` | 500 `internal_error`, no detail in the body |
| `framework error <status>, request <id>` plus a stack trace | MVC `ApiExceptionHandler` | 400 `invalid_request` (or the framework status) |
| `unexpected gRPC handler error` plus a stack trace | `ParcelTrackingGrpcService` | `INTERNAL` |
| `courier-sim listening on 127.0.0.1:20405` | courier simulator | n/a |
| a startup refusal, for example `parcelpath.lab.unbounded-courier=true is a lab-only option and requires parcelpath.lab.enabled=true` | `StartupChecks` | the JVM exits; `start.sh` prints the last 30 lines |

`<id>` is the `X-Request-Id`: send your own (`-H 'X-Request-Id: rb-trace-001'`) and find it in the log line and in the response header. The application never logs the courier token or the keystore password, and `/lab/config` never prints them.
Expected start-up refusals (all from `StartupChecks`, message names the property): `--unbounded-courier` without lab; TLS enabled without a keystore path, password or file; a bad port; `reserve-ms` not below `default-ms`; `default-ms` above `max-ms`.

### 10.1 Reading the lab statistics

```bash
# working directory: week-04
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat" | grep -E '^(requests|courier|threads|connections|grpc)\.'
```

Use the flat form in scripts (`lab_stat courier.cancelled` from `scripts/lib.sh` does exactly this) and the JSON form to read. What each number answers:

| Key | Question it answers | Caveat |
|---|---|---|
| `requests.total`, `requests.byStatus.<code>` | how many REST requests under `/api/v1/` finished, and with which status | published last, so a reader that sees the new total also sees the status counter |
| `requests.inFlight`, `requests.maxInFlight` | how many requests (REST and gRPC) are in a handler now and the peak since the last reset | the peak is the saturation signal against `runtime.tomcatMaxThreads` (platform) |
| `connections.distinctRemotePorts` | how many distinct client TCP ports the server saw since the reset | a proxy for the number of client connections, not a counter (17 section 8 item 8) |
| `threads.distinctHandlerThreads`, `threads.virtualHandlerThreads` | how many distinct handler thread names ran, how many were virtual | reactive counts distinct `reactor-http-*` names; sets are capped at 100000 |
| `courier.calls`, `ok`, `timeouts`, `unavailable`, `cancelled` | outcome of every call to the courier | an explicit client cancel is `cancelled`; a deadline normally ends as `timeouts` |
| `grpc.calls`, `grpc.byCode.<CODE>` | gRPC calls by final status code | `grpc.byCode.OK` is always present (0 when none) |
| `runtime.*` | mode, virtual flag, Tomcat threads, default deadline, unbounded flag | `null` for a value that does not exist in the runtime |

Reset the counters before every measurement (`POST /lab/stats/reset`); the in-flight gauge is kept and becomes the new maximum. The standard actuator endpoints `health` and `metrics` are exposed without details (`management.endpoints.web.exposure.include=health,metrics`); `curl -sS http://127.0.0.1:20401/actuator/metrics` lists the metric names (verify on the Mac, Boot 4 names).

---

## 11. Scenarios and tests

### 11.1 Scenarios

```bash
# working directory: week-04
bash scripts/run-scenario.sh list                 # id and title of S04-01 .. S04-12
bash scripts/start.sh --lab && bash scripts/run-scenario.sh S04-01      # a dependent scenario needs the right running mode
bash scripts/run-scenario.sh S04-05               # a self-restarting scenario starts and restores the application itself
bash scripts/run-scenario.sh all                  # all twelve, prepared one by one, ends with a PASS / FAIL / SKIPPED table
bash scenarios/S04-11.sh --with-tests             # the only way to pass --with-tests (17 section 8 item 20)
```

| Kind | Scenarios | Preparation |
|---|---|---|
| dependent, mvc runtime (gRPC needed), lab mode optional | S04-02, S04-09 | `bash scripts/start.sh` (lab also fine) first |
| dependent, mvc runtime (gRPC needed), lab mode required | S04-01, S04-06 | `bash scripts/start.sh --lab` first |
| dependent, lab mode required, any runtime (REST only) | S04-03, S04-04, S04-07 | `bash scripts/start.sh --lab` first |
| self-restarting | S04-05, S04-08, S04-10, S04-12 | none; they restart the runtime and restore `bash scripts/start.sh --lab` at the end |
| self-restarting, but needs a lab runtime answering first | S04-11 | `bash scripts/start.sh --lab` first (exit 2 otherwise); it then restarts into `reactive` and restores `bash scripts/start.sh --lab` |

Exit status 2 means "precondition not met" (nothing asserted), 0 PASS or SKIPPED, 1 FAIL; a missing `java`, `mvn` or `keytool` exits 1 through `need_cmd`, not 2 (17 section 8 item 21), and no scenario uses SKIPPED today. The last line of every scenario is `scenario_result=PASS|FAIL assertions=N failed=M`.
Results are saved to `.run/results/S04-NN-<timestamp>.txt`, and `run-scenario.sh` also keeps `.run/results/last-S04-NN.txt`. `all` stops what runs, starts the default (`start.sh --lab`) before every scenario, keeps going after a failure and stops everything at the end. A PASS means the scripted assertions held on that run on that machine; it is not a performance claim.
After a scenario that restarts the runtime, check that the default came back:

```bash
# working directory: week-04
cat .run/mode        # mvc-platform
bash scripts/health.sh
```

### 11.2 Tests

```bash
# working directory: week-04
bash scripts/test.sh                              # mvn -q test, all modules
bash scripts/test.sh --module core                # mvn -q -pl backend/core -am test
bash scripts/test.sh --module tracking-mvc
```

`--module` is one of `core`, `grpc-contract`, `tracking-mvc`, `tracking-reactive`, `courier-sim`, `lab-tools`. PREDICTED: 330 declared `@Test` methods (core 95, grpc-contract 8, tracking-mvc 130, tracking-reactive 49, courier-sim 15, lab-tools 33), all PREDICTED to pass, none executed. The Spring tests start their own servers on ephemeral ports with a fake courier, so they need no running lab and collide with nothing on 20401-20405;
the script removes ambient `PARCELPATH_*`, `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `PB_*` first. Output is saved to `.run/results/test-<timestamp>.txt`; the summary prints `tests_run=N failures=N errors=N skipped=N` and `maven_exit_status=N`. The first run needs internet access. Compile errors surface here first (checks C-01, C-02, C-03; see [10-TESTING.md](10-TESTING.md) and [17-VERIFICATION.md](17-VERIFICATION.md)).

---

## 12. Lab tools, load and thread dumps

All tools live in one `Cli`. The scripts call it through `run_lab`; by hand (working directory `week-04`, quote the class path because of the `*`):

```bash
# working directory: week-04
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli --help
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli parity --rest http://127.0.0.1:20401 --grpc 127.0.0.1:20402 --parcels 100
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli connbench --mode h2c --base http://127.0.0.1:20401 --requests 200
java -cp "backend/lab-tools/target/classes:backend/lab-tools/target/lib/*" com.senior.parcelpath.lab.Cli slowload --base http://127.0.0.1:20401 --requests 60 --concurrency 60 --deadline-ms 2000
```

| Command | Options | Output keys (one `key=value` per line, last line `result=done`) |
|---|---|---|
| `parity` | `--rest URL --grpc HOST:PORT [--parcels 100]` | `parcels_checked`, `tracking_mismatches`, `history_mismatches`, `rest_errors`, `grpc_errors`, `parity_ok`, then `mismatch=...` lines |
| `connbench` | `--mode` one of `h1-new`, `h1-keepalive`, `h2c`, `tls-h1-new`, `tls-h1`, `tls-h2`; `--base URL [--requests 200] [--cacert PEM] [--parcel PP-000001]` | `mode`, `requests`, `ok`, `errors`, `http_version_seen`, `elapsed_ms`, `p50_ms`, `p95_ms`, `p99_ms`, `throughput_per_s` (10 unmeasured warm-up requests first) |
| `grpcbench` | `--target HOST:PORT --mode reuse` or `new-channel` `[--requests 200]` | the connbench keys without `http_version_seen` |
| `serbench` | `[--events 20] [--iterations 20000]` | `events`, `json_bytes`, `protobuf_bytes`, `json_gzip_bytes`, `protobuf_gzip_bytes`, `json_ns_per_op`, `protobuf_ns_per_op`, `iterations`, `note` |
| `slowload` | `--base URL --requests N --concurrency C [--deadline-ms D] [--parcel PP-000050] [--client-timeout-ms 8000]` | `requests`, `ok_200`, `deadline_504`, `unavailable_502`, `busy_503`, `other`, `errors`, `client_timeouts`, `p50_ms`, `p95_ms`, `p99_ms`, `max_ms`, `elapsed_ms` |
| `abort` | `--base URL --requests K --abort-after-ms X [--deadline-ms D] [--parcel PP-000050]` | `requests`, `aborted` (client side: raw sockets this tool closed) |
| `contract` | `--base URL --contracts DIR [--mutate]` | `checks`, `failures`, `contract_ok`, with `--mutate` also `mutation_detected`, then `failure=...` lines |
| `grpc-call` | `--target HOST:PORT --method` one of `GetTracking`, `ListHistory`, `GetEta`; `--parcel ID [--limit N] [--cursor C] [--deadline-ms D] [--cancel-after-ms X]` | `grpc_status`, `error_code`, `body` |

Exit status of the tool: 0 ran to completion (even when it reports `parity_ok=false` or `contract_ok=false`: the scenario decides), 2 usage error (unknown option, a value out of range, a host that is not `127.0.0.1` or `localhost`), 3 an unexpected exception. Targets outside loopback are refused by design.
`connbench`, `grpcbench` and `serbench` are simple timed loops, not JMH (17 section 8 item 9): treat numbers as indicative after execution only. `slowload` is a closed model (at most C requests in flight) and records latency only for requests that got an answer; use it for the shape of saturation, not for capacity planning ([11-PERFORMANCE.md](11-PERFORMANCE.md)).
Load limits of the tools: `slowload` at most 2000 concurrent workers and 100000 requests, `abort` at most 2000 clients; start with 10, 50 and 100 and stay within laptop limits.

Capacity arithmetic to keep next to the numbers (Little's law, `L = lambda x W`; values ILLUSTRATIVE, ASSUMPTION): 20 Tomcat threads and a 500 ms courier call allow about `20 / 0.5 = 40` ETA requests per second however fast the CPU is; 60 simultaneous callers then need `60 / 20 = 3` waves of 500 ms, about 1.5 s for the last caller.
Virtual threads and WebFlux remove the thread pool as the limit but not the courier: it still sees every call ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) for the full model, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for this week).

Thread dump of the running JVM (no script exists for it; `jcmd` ships with the JDK 21, output format verify on the Mac, check C-20):

```bash
# working directory: week-04
jcmd "$(sed -n '1p' .run/tracking.pid)" Thread.print > .run/results/threads-$(date +%Y%m%d-%H%M%S).txt
grep -c 'http-nio-20401-exec' .run/results/threads-*.txt     # Tomcat worker threads on platform threads
grep -c 'reactor-http' .run/results/threads-*.txt            # event-loop threads on the reactive runtime
```

PREDICTED: on `mvc-platform` during S04-10 the dump shows up to the configured number of `http-nio-20401-exec-N` threads parked in the courier wait; on `reactive` a handful of `reactor-http-*` threads and none waiting on the courier. A thread dump contains class and method names only, but treat any dump or recording as sensitive and keep it under `.run/` (deleted by `reset.sh --yes`).
Note that `.run/tracking.pid` holds the pid of the subshell that became the JVM; if `jcmd` says the process is not found, use `pgrep -f tracking-mvc-1.0.0.jar` (or `pgrep -f tracking-reactive-1.0.0.jar` for the reactive runtime) to read the pid (verify on the Mac).

---

## 13. Stop and reset

| Goal | Command | Effect | Reversible |
|---|---|---|---|
| stop the tracking runtime and the courier | `bash scripts/stop.sh` | SIGTERM, up to 10 s wait, SIGKILL of that pid tree only, for the recorded pid after checking that it is really one of ours (jar name or `CourierSimMain`); removes pid files, `mode`, `port`, `lab`, `tls-enabled`, `grpc`; the token file and `.run/tls/` stay | yes (`start.sh`) |
| stop only the runtime | `bash scripts/stop.sh --keep-courier` | what `start.sh` does internally before it restarts | yes |
| stop only the courier | `bash scripts/courier.sh stop` | idempotent | yes (`courier.sh start`) |
| back to a known fixture | `bash scripts/seed.sh` | `POST /lab/reset` (lab mode only) | courier events are lost |
| wipe the lab folder | `bash scripts/reset.sh --yes` | DESTRUCTIVE (local only): stops everything and deletes `.run/` (pids, logs, courier token, TLS keystore, password and certificate, results) | NO |

`stop.sh` always exits 0 (nothing running is not an error), never uses `pkill` or `killall` and never signals a process whose command line is not ours (a stale pid after a reboot is removed with a message). `reset.sh` is opt-in: without `--yes` it prints its header and exits 1.
It refuses to run unless `pom.xml` and `backend/` exist, `.run` is a real directory (not a symbolic link) whose `pwd -P` path equals `<project>/.run`; `target/` and the sources are kept and nothing outside `.run` is touched. Copy `.run/results/` elsewhere first if you want to keep measurements.

```bash
# working directory: week-04
bash scripts/stop.sh                  # end of the day
bash scripts/reset.sh --yes           # start over: new token at the next start, new keystore at the next tls-setup
```

---

## 14. Backup and restore (not applicable)

ParcelPath has no database and no durable state (ADR-002, 17 section 8 item 1): the fixture is generated at every start and courier events live only in memory, so there is nothing to back up and a restore is a restart. This is a lab simplification and a real defect for a product: S04-12 shows that an accepted courier event is gone after a restart.
What is worth keeping before a reset: `.run/results/` (scenario outputs and `test-*.txt`), and your filled copies of the blank result tables in [09-SCENARIOS.md](09-SCENARIOS.md) and [11-PERFORMANCE.md](11-PERFORMANCE.md). Do not copy `.run/courier-token`, `.run/tls/keystore.pass` or `.run/tls/keystore.p12` anywhere: they are regenerated and are secrets even in a lab.

---

## 15. Troubleshooting tree

```mermaid
flowchart TD
    S["Something is wrong"] --> Q1{"bash scripts/health.sh says HEALTHY?"}
    Q1 -->|"exit 2: nothing started"| A0["bash scripts/start.sh --lab"]
    Q1 -->|"rest=DOWN"| Q2{"Is a JVM recorded? cat .run/tracking.pid then ps -p"}
    Q2 -->|"no JVM"| A2["tail -n 50 .run/logs/tracking.log, fix the cause (startup refusal, port, Java 21), bash scripts/start.sh"]
    Q2 -->|"JVM alive, no answer"| A3["Wrong port? cat .run/port (20401 or 20404). Take a thread dump with jcmd, read the log"]
    Q1 -->|"grpc=DOWN"| A4["Runtime is mvc? cat .run/grpc. Port 20402 owner: lsof -nP -iTCP:20402. Restart without --grpc-off"]
    Q1 -->|"courier=DOWN"| A5["bash scripts/courier.sh start (ETA answers 502 until then)"]
    Q1 -->|"tls=DOWN"| A6["Certificate expired or keystore replaced: section 8.3, bash scripts/tls-setup.sh --force, restart with --tls"]
    Q1 -->|"HEALTHY"| Q3{"What does the client see?"}
    Q3 -->|"ETA 504 deadline_exceeded"| Q4{"bash scripts/courier.sh stats: defaultDelayMs above the budget?"}
    Q4 -->|"yes"| A7["Courier is slow by configuration: bash scripts/courier.sh delay 0 or send a larger X-Deadline-Ms (at most 5000)"]
    Q4 -->|"no"| A8["Saturation: lab stats requests.maxInFlight against runtime.tomcatMaxThreads; compare runtimes with S04-10"]
    Q3 -->|"ETA 502 courier_unavailable"| A9["bash scripts/courier.sh status; lab stats courier.unavailable; lab config courier.baseUrl"]
    Q3 -->|"ETA slow, deadline ignored"| A10["lab stats runtime.unboundedCourier is true: restart without --unbounded-courier"]
    Q3 -->|"401 on events"| A11["Token read before a restart: re-read .run/courier-token (a NEW token every start.sh)"]
    Q3 -->|"503 courier_updates_disabled"| A12["JVM started by hand without PB_COURIER_TOKEN: start through bash scripts/start.sh"]
    Q3 -->|"404 not_found on /lab"| A13["Lab mode is off: bash scripts/stop.sh then bash scripts/start.sh --lab"]
    Q3 -->|"411, 413, 415"| A14["Client problem: send Content-Length, at most 16384 bytes, Content-Type application/json"]
    Q3 -->|"400 invalid_cursor"| A15["Cursor from another endpoint or edited: history cursors are h1:N, list cursors are l1:ID"]
    Q3 -->|"500 internal_error"| A16["grep 'unexpected error' .run/logs/tracking.log for the stack trace with the request id"]
    Q3 -->|"TLS curl exit 60"| A17["PEM not passed, certificate expired or recreated: section 8"]
    Q3 -->|"REST and gRPC differ"| A18["Run S04-01 (parity) and read the mismatch= lines; mapper bug, not data"]
```

---

## 16. Symptom table

| Symptom | Likely cause | Diagnose | Fix |
|---|---|---|---|
| `start.sh`: `required command not found: java` or `Java 21 is required but found major version N` | wrong JDK on PATH | `java -version` | select a JDK 21 on PATH (the scripts never read or set `JAVA_HOME`) |
| `start.sh`: `port 20401 (REST of the mvc-platform runtime) is already in use by a process that is not ours` | a foreign process, or a runtime started by hand | `lsof -nP -iTCP:20401 -sTCP:LISTEN` (verify on the Mac) | stop that process; the script never kills it |
| `start.sh`: `courier simulator could not be started` or port 20405 in use | foreign process on 20405 | `lsof -nP -iTCP:20405 -sTCP:LISTEN`; `.run/logs/courier.log` | free the port |
| `start.sh`: `--unbounded-courier is the flawed lab baseline ... refused without --lab` | missing `--lab` | message | add `--lab` (lab only, never otherwise) |
| `start.sh`: `--tls is supported by the mvc runtimes only` | `--runtime reactive --tls` | message | use an mvc runtime (17 section 8 item 4) |
| `start.sh`: `TLS needs a local keystore ...` | no `.run/tls/` yet | message | `bash scripts/tls-setup.sh` |
| `start.sh`: `--tomcat-threads must be between 1 and 500` | out of range | message | use 1..500 |
| `the runtime did not become ready within 60 seconds` | JVM exited (startup refusal) or is slow | the last 30 log lines printed by the script; `.run/logs/tracking.log` | fix the property or the port named in the message |
| JVM exits at start: `parcelpath.tls.enabled=true requires parcelpath.tls.keystore-path` or `... keystore-password` | TLS flag without material | log | start through `start.sh --tls` after `tls-setup.sh` |
| `tls-setup.sh`: `a keystore already exists` | keystore present | message | `--force` replaces it (new password, new certificate) |
| `tls-setup.sh`: `keytool -genkeypair failed (UNVERIFIED options, check C-06)` | keytool option set differs | the keytool usage text | report on the Mac; partial files were removed |
| ETA 504 on every call | courier delay above the budget | `bash scripts/courier.sh stats` | `bash scripts/courier.sh delay 0` |
| ETA 502 on every call | simulator stopped or wrong base URL | `bash scripts/courier.sh status`; `/lab/config` `courier.baseUrl` | `bash scripts/courier.sh start` |
| ETA takes about 3 s although `X-Deadline-Ms: 500` | `runtime.unboundedCourier` true | `/lab/stats` `runtime` block | restart without `--unbounded-courier` |
| tracking slow while many ETA calls are in flight (platform runtime) | all Tomcat workers wait on the courier | `requests.maxInFlight` equals `runtime.tomcatMaxThreads`; thread dump | `--tomcat-threads` larger, a shorter deadline, `mvc-virtual` or `reactive` (S04-10); the courier stays the real limit |
| `requests.maxInFlight` about 60 and elapsed about one wait | virtual or reactive runtime absorbing the callers | `/lab/stats` threads block | expected (S04-10); add a bulkhead if the dependency must be protected |
| `connections.distinctRemotePorts` close to the request count | clients open a connection per request | S04-07 (`h1-new`) | one shared client with keep-alive or HTTP/2 |
| `grpc=DOWN` or `grpc-call` `UNAVAILABLE` immediately | reactive runtime, `--grpc-off`, JVM down | `cat .run/grpc`, `cat .run/mode` | start an mvc runtime without `--grpc-off` |
| `grpc-call` exits 2 with a usage message | bad option or a non-loopback target | stderr text | fix the option; targets must be `127.0.0.1` or `localhost` |
| `GetEta` `DEADLINE_EXCEEDED` although the courier is fast | `--deadline-ms` smaller than the work, or the first call paid JVM and class loading | repeat once warm | raise the deadline |
| 401 `unauthorized` on events | token read before a restart, or the header missing | `ls -l .run/courier-token` | re-read the file after every `start.sh` |
| 503 `courier_updates_disabled` | JVM started without `PB_COURIER_TOKEN` | log, `/lab/config` `courier.updatesEnabled` false | start through `bash scripts/start.sh` |
| 409 `event_id_reused` | same `eventId`, different content | the first body | new id, or `POST /lab/reset` |
| 409 `invalid_transition` | status order (CREATED -> IN_TRANSIT -> DELIVERED only) | tracking of the parcel | send an allowed next status |
| 404 `parcel_not_found` for `PP-000000` or `PP-000101`..`PP-999999` | valid shape, not in the fixture | n/a | use `PP-000001`..`PP-000100` |
| 404 `not_found` on `/lab/**` | lab mode off | `cat .run/lab` | `bash scripts/start.sh --lab` |
| 411 `length_required` from curl | upload sent chunked (for example `-T -` or `Transfer-Encoding: chunked`) | request headers | use `--data` (curl then sends `Content-Length`) |
| 413 `payload_too_large` | body above 16384 bytes | `wc -c` of the body | smaller body |
| 405 versus 404 for a POST to an unknown path | runtime difference (17 section 8 item 17) | `cat .run/mode` | rely on status classes, not on this case |
| different `message` text between runtimes | known (17 section 8 item 18) | n/a | clients use status and `error` code only |
| Boot-shaped JSON error without `X-Request-Id` | Tomcat rejected the request before the servlet (17 section 8 item 16) | bad percent-encoding or request line in the URL | fix the client URL |
| `seed.sh` exit 2 | nothing running or lab mode off | message | `bash scripts/start.sh --lab` |
| `HttpContractSuite` or S04-11 fails on PP-000050 counts | an earlier event changed the fixture (17 section 8 item 22) | `curl .../PP-000050/history?limit=100` | `bash scripts/seed.sh` or restart, then rerun |
| `run-scenario.sh` exit 2 | wrong mode or no runtime | the HINT lines | start `bash scripts/start.sh --lab` or use `all` |
| scenario exits 1 immediately with `required command not found` | missing tool (17 section 8 item 21) | message | install or select the tool (this is exit 1, not 2) |
| `test.sh` fails at once | Maven or internet missing, or Java not 21 | Maven output | go online; selected JDK 21 (checks C-01, C-02) |
| Maven: `Could not resolve dependencies` or a plugin or starter name error | offline, or a Boot 4.0.0 name wrong (check C-01), protoc plugin (C-02) | Maven output | go online; if a name is wrong report it in [17-VERIFICATION.md](17-VERIFICATION.md) |
| `stop.sh`: `pid N is not the expected process; refusing to signal it` | stale pid file after a reboot or pid reuse | n/a | nothing: the file is removed and nothing is signalled |
| `reset.sh`: `refusing to delete unexpected path` | `.run` is a link or resolves elsewhere | message | inspect `ls -ld .run`; delete by hand only after checking |

---

## 17. Command cheat sheet

All commands run from `week-04`. Nothing here needs sudo.

```bash
# --- build and test
bash scripts/build.sh                                  # mvn -q -Dmaven.test.skip=true package
bash scripts/test.sh [--module NAME]                   # 330 declared tests, PREDICTED to pass

# --- start, switch runtime, stop
bash scripts/start.sh --lab                            # default: mvc-platform + courier, lab on
bash scripts/start.sh --runtime mvc-virtual --lab
bash scripts/start.sh --runtime reactive --lab
bash scripts/start.sh --lab --tomcat-threads 20 --courier-delay-ms 500
bash scripts/start.sh --lab --tls                      # after: bash scripts/tls-setup.sh
bash scripts/health.sh                                 # exit 0 healthy, 1 unhealthy, 2 nothing started
bash scripts/stop.sh                                   # runtime and courier
bash scripts/reset.sh --yes                            # DESTRUCTIVE: deletes .run/

# --- fixture and counters
bash scripts/seed.sh                                   # POST /lab/reset (lab mode)
curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset
curl -sS "http://127.0.0.1:20401/lab/stats?format=flat"
curl -sS http://127.0.0.1:20401/lab/config

# --- courier
bash scripts/courier.sh status | stats | reset | stop
bash scripts/courier.sh delay 3000
bash scripts/courier.sh start --delay-ms 500

# --- REST probes
curl -sS http://127.0.0.1:20401/actuator/health
curl -sS http://127.0.0.1:20401/api/v1/parcels/PP-000050/tracking
curl -sS "http://127.0.0.1:20401/api/v1/parcels/PP-000050/history?limit=20"
curl -sS "http://127.0.0.1:20401/api/v1/parcels?status=IN_TRANSIT&limit=100"
curl -sS -H 'X-Deadline-Ms: 500' http://127.0.0.1:20401/api/v1/parcels/PP-000050/eta

# --- gRPC probes
bash scripts/grpc.sh --method GetTracking --parcel PP-000050
bash scripts/grpc.sh --method GetEta --parcel PP-000050 --deadline-ms 300

# --- TLS
bash scripts/tls-setup.sh [--force]
openssl x509 -in .run/tls/parcelpath-localhost.pem -noout -enddate
curl -sS --cacert .run/tls/parcelpath-localhost.pem https://localhost:20403/api/v1/parcels/PP-000001/tracking

# --- scenarios
bash scripts/run-scenario.sh list | S04-NN | all
bash scenarios/S04-11.sh --with-tests

# --- evidence
cat .run/mode .run/port .run/lab .run/grpc
tail -n 50 .run/logs/tracking.log
tail -n 20 .run/logs/courier.log
ls -t .run/results | head
```

---

## 18. Daily checklist

Start of the day:

1. `cd` to `week-04` (quoted path); `java -version` shows 21; `command -v curl keytool` finds both.
2. `bash scripts/start.sh --lab` and expect the line `started runtime=mvc-platform rest=http://127.0.0.1:20401 grpc=127.0.0.1:20402 tls=off courier=http://127.0.0.1:20405 lab=true`.
3. `bash scripts/health.sh`: `HEALTHY`; one probe per protocol: `curl -sS .../tracking` and `bash scripts/grpc.sh --method GetTracking --parcel PP-000050`.
4. `bash scripts/seed.sh` when you need a known fixture; `curl -sS -X POST http://127.0.0.1:20401/lab/stats/reset` before a measurement.

During work:

5. Reset the lab counters before every experiment and read `requests.maxInFlight`, `courier.*` and `connections.distinctRemotePorts` straight after it.
6. After a scenario that restarts the runtime, `cat .run/mode` must print `mvc-platform`; after a TLS session check the certificate end date (section 8.3).
7. Copy interesting `.run/results/` files out before any reset; write observed values into the blank tables of [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) and [17-VERIFICATION.md](17-VERIFICATION.md), replacing a prediction only with an observation.
8. Keep one tracking runtime; restart rather than stacking. Never run lab mode on a shared or exposed machine.

End of the day:

9. `bash scripts/stop.sh`; lab mode is never left on overnight.
10. Weekly or before sharing the folder: `bash scripts/reset.sh --yes` to delete `.run/` (token, TLS material, logs, results). Never commit `.run/` or paste a token or keystore password anywhere.
