# 08 - Runbook (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Every command below was written from the scripts and the code; none was run on the
generation machine. Sample outputs are PREDICTED (derived from the code) or ILLUSTRATIVE and are marked as such. Commands
that depend on macOS, JDK output formats or Spring Boot 4 behaviour are marked "verify on the Mac".

Audience: the person operating the lab on the Mac. Working directory for every command: `week-01` (the parent folder name
contains a space, so quote it: `cd "<path to>/senior -architect/senior-architect/week-01"`). All commands are copyable
fenced blocks, need no `sudo` and touch nothing outside `week-01` (the Maven download cache in `~/.m2` is the one exception).

Contents: 1 Bootstrap on a clean machine, 2 Start order and readiness, 3 Sample requests, 4 Logs, 5 Health and metrics,
6 Diagnostics toolbox, 7 Stop, reset and cleanup, 8 Scenario operation, 9 Troubleshooting decision tree, 10 Symptom tables,
11 Backup and restore (not applicable), 12 Operating limits and pre-flight checklist.

---

## 1. Bootstrap on a clean machine

Installation of the software is described in [02-SETUP.md](02-SETUP.md); this section is the order of operations and the
checks, assuming the tools exist.

### 1.1 Verify the tools

```bash
java -version
```

Expected: the first line contains `version "21` (a Java 21 JDK; the scripts refuse any other major version).

```bash
mvn -v
```

Expected: Maven 3.9.x running on Java 21 (the `Java version:` line says 21). A mismatch between `java -version` and
`mvn -v` almost always means a stale `JAVA_HOME`; see
[../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.1. The scripts never read or
change `JAVA_HOME`.

```bash
curl --version
```

```bash
command -v jcmd jfr
```

Expected: both found and from the same JDK as `java` (check C-18; `jcmd` is used by the heap and thread-dump helpers and
`jfr` by `scripts/jfr-hotspots.sh`).

### 1.2 Optional: environment file

```bash
cp env.example .env
```

`.env` is optional and contains no secrets. Only six keys are read (see [07-CONFIGURATION.md](07-CONFIGURATION.md)
section 4.1). Do not add `BOOKNEST_ADMIN_TOKEN` here: it is ignored by the scripts.

### 1.3 Optional: Maven wrapper (check C-07)

No wrapper is committed. If you want one, generate it once (Maven must work first):

```bash
mvn -N wrapper:wrapper -Dmaven=3.9.9
```

`scripts/_mvn.sh` uses `./mvnw` automatically when it exists, otherwise `mvn` on `PATH`. Verify on the Mac that the wrapper
files appear (`ls mvnw .mvn`).

### 1.4 Build and test

```bash
bash scripts/_mvn.sh -q -DskipTests package
```

Predicted: `target/booknest.jar` appears. The first run needs internet access (Spring Boot 4.0.0 and its dependencies
are pinned but UNVERIFIED, check C-01) and takes a few minutes depending on the connection (ESTIMATE).

```bash
bash scripts/test.sh
```

Predicted (UNVERIFIED): the summary lines show `Tests run: 68, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` and
`maven_exit_status=0`; the transcript is saved under `.run/results/`. The test count of 68 across 7 classes is a
prediction from reading the sources (check C-03). Run the tests from a shell that does not export any `BOOKNEST_*` or
`SERVER_*` variable (see [07-CONFIGURATION.md](07-CONFIGURATION.md) section 13.3).

### 1.5 First start

```bash
bash scripts/start.sh
```

Predicted log lines on standard error (the `[booknest]` prefix comes from `lib.sh`):

```
[booknest] starting: heap=512m gc=g1 lab=false leaky=false virtual-threads=false port=20101
[booknest] ready: http://127.0.0.1:20101  (pid 12345, log .run/logs/booknest.log)
[booknest] admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)
```

(The pid is ILLUSTRATIVE.) Start-up of a Spring Boot application with a 10,000-book catalogue is expected to take a few
seconds (ESTIMATE); the script allows 90.

---

## 2. Start order and readiness

Week 01 has a single process: no database, no broker, no container. The order is therefore:

```mermaid
flowchart TD
    A["Verify tools (section 1.1)"] --> B["Build once: target/booknest.jar (start.sh builds it if missing)"]
    B --> C["bash scripts/start.sh with the flags you need"]
    C --> D{"wait_ready: GET /actuator/health contains status UP within 90 s?"}
    D -->|"yes"| E["Ready: send requests, run load, run scenarios"]
    D -->|"no"| F["start.sh prints the last 20 log lines, runs stop.sh, exits 1"]
    F --> G["Go to the troubleshooting tree (section 9)"]
    E --> H["bash scripts/stop.sh"]
    H --> I["Optional: bash scripts/reset.sh --yes"]
```

Readiness definition (the only one the scripts use): `GET /actuator/health` returns a body containing `"status":"UP"`.
`bash scripts/health.sh` goes one step further and also requests `/cache/stats` and a sample search; it exits non-zero when
the sample search does not return a `"total":` field.

Flag combinations used by the documents:

| Purpose | Command |
|---|---|
| Normal run | `bash scripts/start.sh` |
| Lab endpoints and engine override | `bash scripts/start.sh --lab` |
| Leaky cache baseline (S01-01) | `bash scripts/start.sh --lab --leaky` |
| Small heap with GC log | `bash scripts/start.sh --heap 256m --gc-log .run/logs/small.log` |
| Generational ZGC | `bash scripts/start.sh --gc zgc` |
| Virtual threads | `bash scripts/start.sh --vthreads --lab` |
| Flight recording | `bash scripts/start.sh --lab --jfr .run/logs/run.jfr` |

Only one instance can run: `start.sh` refuses to start when the pid file names a live process or when the port already
answers HTTP.

Restart rule: every setting is read at start-up, so a configuration change means `stop.sh` then `start.sh`. Restarting also
generates a new admin token and returns the catalogue to the 10,000-book fixture (imports are in memory only).

---

## 3. Sample requests

The service listens on `127.0.0.1:20101`. Responses are JSON. Field order and exact formatting come from Jackson under
Spring Boot 4 and are UNVERIFIED (check C-02); the field names and values below are derived from the code. The body is
printed on one line by `curl -sS`; line breaks here are only for reading where noted.

### 3.1 Read endpoints (no authentication)

Book by id (the values are derived by hand from the deterministic generator, PREDICTED):

```bash
curl -sS http://127.0.0.1:20101/books/1
```

```json
{"id":1,"sku":"BN-000001","title":"The Silent Garden","author":"Ada Archer","genre":"FICTION","year":1950,"priceMinor":799,"ratingTenths":20}
```

```bash
curl -sS http://127.0.0.1:20101/books/8
```

```json
{"id":8,"sku":"BN-000008","title":"Garden of the Winter","author":"Hana Archer","genre":"COOKING","year":1999,"priceMinor":1716,"ratingTenths":49}
```

Search (default engine is `indexed`; all query words must match title or author, case-insensitively):

```bash
curl -sS 'http://127.0.0.1:20101/books?q=garden&limit=2'
```

Predicted shape (ILLUSTRATIVE values; total depends on the fixture and is not computed here):

```json
{"total":0,"limit":2,"offset":0,"engine":"indexed","catalogVersion":1,"items":[]}
```

The `total` of this example is a placeholder: for the real query expect a positive total and two items, ordered by rating
descending and then id ascending.

Search parameters: `q` (at most 100 characters), `genre` (one of FICTION, SCIENCE, HISTORY, TECHNOLOGY, FANTASY, MYSTERY,
BIOGRAPHY, COOKING; any letter case), `limit` (1 to 100, default 20), `offset` (0 to 10,000, default 0).

```bash
curl -sS 'http://127.0.0.1:20101/books?q=of+the&genre=fiction&limit=3&offset=1'
```

Recommendations (customers 1 to 100 exist in the default fixture):

```bash
curl -sS 'http://127.0.0.1:20101/recommendations?customerId=1&limit=3&session=demo'
```

Predicted shape: `{"customerId":1,"catalogVersion":1,"cacheHit":false,"items":[` three book objects `]}`. Repeat the same
request: `"cacheHit":true`. Change `session` or `limit`: `"cacheHit":false` again (the key is
`version|customerId|limit|session`).

Cache statistics (a fresh service, PREDICTED):

```bash
curl -sS http://127.0.0.1:20101/cache/stats
```

```json
{"mode":"bounded","hits":0,"misses":0,"evictions":0,"size":0,"maxEntries":500}
```

Health and metrics:

```bash
curl -sS http://127.0.0.1:20101/actuator/health
```

Predicted: `{"status":"UP"}` (possibly with extra fields on Boot 4, UNVERIFIED; the scripts match the substring only).

```bash
curl -sS http://127.0.0.1:20101/actuator/metrics
```

### 3.2 Error bodies (all PREDICTED from the code)

| Request | Status | Body |
|---|---|---|
| `GET /books?limit=0` | 400 | `{"status":400,"error":"invalid_parameter","message":"limit must be 1..100"}` |
| `GET /books?genre=poetry` | 400 | `{"status":400,"error":"invalid_parameter","message":"unknown genre"}` |
| `GET /books?q=garden&engine=linear` (lab off) | 400 | `{"status":400,"error":"invalid_parameter","message":"the engine override is available only in lab mode"}` |
| `GET /books/999999999` | 404 | `{"status":404,"error":"book_not_found","message":"no book with id 999999999"}` |
| `GET /books/abc` | 400 | `{"status":400,"error":"request_error","message":"Bad Request"}` |
| `GET /recommendations?customerId=99999` | 404 | `{"status":404,"error":"customer_not_found","message":"no customer with id 99999"}` |
| `GET /recommendations` | 400 | `{"status":400,"error":"request_error","message":"Bad Request"}` |
| `GET /no-such-path` | 404 | `{"status":404,"error":"request_error","message":"Not Found"}` |
| `POST /books` | 405 | `{"status":405,"error":"request_error","message":"Method Not Allowed"}` |
| `GET /lab/cpu?n=5` (lab off) | 404 | same shape as an unknown path |

The body never contains a stack trace, class name or file path (asserted by `BookNestApiTest.errorBodiesNeverLeakInternals`).

### 3.3 Administrator endpoints

Never type the token on a command line. The pattern below hands the token to curl through standard input exactly as
`scripts/lib.sh` does. `printf` is a bash builtin, so the token does not appear in the process list. It runs in a subshell
so the library functions do not leak into your terminal. Verify on the Mac (check C-13) that the token is not visible in
`ps`.

Admin without a token configured (service started some other way than `start.sh`): every call answers 503
`admin_disabled`. With `start.sh` the token exists. Import the sample fixture:

```bash
( . scripts/lib.sh; curl_with_token "$(admin_token)" -sS --max-time 30 -X POST "$BASE_URL/admin/import" -H 'Content-Type: text/csv' --data-binary @scenarios/fixtures/import-mixed.csv; echo )
```

Predicted response (derived from the fixture and the importer, PREDICTED):

```json
{"accepted":4,"rejected":6,"errors":["record 5: duplicate sku FX-001","record 6: duplicate sku BN-000001","record 7: unknown genre","record 8: ratingTenths must be an integer 10-50","record 9: expected 7 fields but found 6","record 10: year must be an integer 1450-2100"],"totalBooks":10004}
```

Send the same command again: `"accepted":0`, `"rejected":10` and `"totalBooks":10004` (idempotent: duplicate SKUs are rejected).
Then search for an imported title:

```bash
curl -sS 'http://127.0.0.1:20101/books?q=ash+glass'
```

Predicted: `"total":1` and an item with `"sku":"FX-003"`, and the response now says `"catalogVersion":2`.

Clear the recommendation cache (resets cache statistics as well):

```bash
( . scripts/lib.sh; curl_with_token "$(admin_token)" -sS --max-time 10 -X POST "$BASE_URL/admin/cache/clear"; echo )
```

Predicted: `{"status":"cleared"}`.

Export the deterministic fixture and import 100 new books through the same path (the script does the token handling):

```bash
bash scripts/seed.sh --export
```

```bash
bash scripts/seed.sh --import
```

Admin error responses (PREDICTED):

| Situation | Status | `error` |
|---|---|---|
| no token configured on the server | 503 | `admin_disabled` |
| header missing or wrong | 401 | `unauthorized` |
| `Content-Type` is not exactly `text/csv` (for example `application/json` or `text/csvx`); parameters such as `; charset=utf-8` are allowed | 415 | `unsupported_media_type` |
| body larger than 5 MiB (5,242,880 bytes) | 413 | `payload_too_large` |
| body is not valid UTF-8 (invalid bytes are rejected, not replaced) | 400 | `invalid_csv` |
| wrong header line, unterminated quote, more than 50,000 rows, catalogue ceiling | 400 | `invalid_csv` |

Each successful import and each cache clear writes one INFO line to `.run/logs/booknest.log` (`admin import: bytes=N report=...`,
`admin cache clear`); the token is never logged. Whether the lines reach the file is UNVERIFIED on Boot 4.

### 3.4 Lab endpoints (only after `bash scripts/start.sh --lab`)

```bash
curl -sS 'http://127.0.0.1:20101/lab/allocate?kb=64&count=10'
```

Predicted: `{"allocatedKiB":640,"checksum":45}` (key order unspecified; the checksum is the sum of 0 to 9).

```bash
curl -sS 'http://127.0.0.1:20101/lab/cpu?n=30'
```

Predicted: `{"n":30,"fib":832040}` and a response time of a few milliseconds to tens of milliseconds (ESTIMATE; `n` is capped at 40).

```bash
curl -sS 'http://127.0.0.1:20101/lab/contend?holdMs=50'
```

Predicted: `{"heldMs":50}`; concurrent callers queue behind one monitor.

Engine override (lab mode only):

```bash
curl -sS 'http://127.0.0.1:20101/books?q=garden&engine=linear&limit=2'
```

Predicted: identical `total` and `items` to the same request with `engine=indexed`; only the `engine` field differs.

### 3.5 Load generation (loopback only)

Closed model, 4 users, 15 seconds:

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=the+garden' --users 4 --duration 15
```

Open model, 50 requests per second:

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden' --mode open --rate 50 --duration 15
```

Fixed number of requests with a unique session per request (this is the S01-01 leak trigger):

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=s{n}' --users 8 --requests 3000
```

Output is `key=value` lines (see [07-CONFIGURATION.md](07-CONFIGURATION.md) section 7.1). Interpretation rules: read `errors`,
`dropped` and `timeouts` before the percentiles; when `percentiles_optimistic=true` appears (printed when arrivals were dropped OR any
timeout or connection error occurred, because those requests have no latency sample) the tail is understated; every count except `sent`
covers the measured window only (warm-up excluded);
watch `generator_max_lag_ms` in open mode (a large value means the generator, not the server, was the bottleneck). The
loopback guard refuses any other host. Results of your runs go into the blank tables of
[11-PERFORMANCE.md](11-PERFORMANCE.md); this document does not contain measurements.

---

## 4. Logs

| What | Where | How to read |
|---|---|---|
| Service output (Spring Boot start-up, request-level errors, admin audit lines) | `.run/logs/booknest.log`, appended across starts | `tail -n 50 .run/logs/booknest.log` |
| GC log (when `--gc-log FILE`) | the FILE you named under `.run/` | `grep -E 'Pause' FILE` (format UNVERIFIED, verify on the Mac) |
| Flight recording (when `--jfr FILE`) | the FILE you named, written when the JVM exits | `bash scripts/jfr-hotspots.sh FILE cpu` |
| Test transcript | `.run/results/test-TIMESTAMP.txt` | the end of the file holds the Surefire summary |
| Scenario transcripts | `.run/results/S01-NN-TIMESTAMP.txt` | assertions listed as `PASS` or `FAIL` lines, then `RESULT:` |
| Workload outputs | `.run/results/gc-compare-g1.out`, `gc-compare-zgc.out`, `s0105-load.txt` | key=value lines |
| Thread dumps | `.run/dumps/threads-TIMESTAMP.txt` | `bash scripts/thread-dump.sh` prints the file name |

Follow the service log live:

```bash
tail -f .run/logs/booknest.log
```

Lines worth recognising (PREDICTED; the framework formats timestamps and levels, verify on the Mac):

| Line contains | Meaning |
|---|---|
| `Started BookNestApplication` | the context is up |
| `Tomcat started on port 20101` and `127.0.0.1` | the server is listening on the loopback address |
| `admin import: bytes=N report=ImportReport[` followed by the counts | an import completed; the rejection messages contain only fixed text and validated SKUs |
| `admin cache clear` | the cache was reset |
| `unexpected error` at level SEVERE with a stack trace | the generic 500 path (`ApiExceptionHandler`); the client saw only `internal_error` |
| `Port 20101 was already in use` | start-up failed on the port |
| `booknest.cache.mode=leaky is a lab-only flawed baseline` | `--leaky` was attempted without lab mode |

What is not logged: the admin token, request bodies, query strings. Request logging is not enabled. The log is appended
across runs; `bash scripts/reset.sh --yes` deletes it.

---

## 5. Health and metrics

### 5.1 One-shot health

```bash
bash scripts/health.sh
```

Predicted output on a healthy service:

```
base url: http://127.0.0.1:20101
GET /actuator/health -> {"status":"UP"}
GET /cache/stats -> {"mode":"bounded","hits":0,"misses":0,"evictions":0,"size":0,"maxEntries":500}
GET /books?q=garden&limit=2 -> {"total":<positive number>,"limit":2,"offset":0,"engine":"indexed","catalogVersion":1,"items":[<two books>]}
HEALTHY
```

(The bracketed parts are placeholders, not literal output.) Exit status 0. On failure it prints `UNHEALTHY` on standard
error and exits 1.

### 5.2 Metrics that matter (names UNVERIFIED on Boot 4, check C-10)

```bash
curl -sS http://127.0.0.1:20101/actuator/metrics/jvm.memory.used
```

```bash
curl -sS 'http://127.0.0.1:20101/actuator/metrics/jvm.memory.used?tag=area:heap'
```

```bash
curl -sS http://127.0.0.1:20101/actuator/metrics/jvm.gc.pause
```

```bash
curl -sS http://127.0.0.1:20101/actuator/metrics/http.server.requests
```

```bash
curl -sS http://127.0.0.1:20101/actuator/metrics/tomcat.threads.busy
```

Heap used in MiB after a forced collection (what S01-01 uses; needs `jcmd`):

```bash
( . scripts/lib.sh; heap_used_mib; echo )
```

Reading guide: heap used only means something after a collection (the helper forces one with `jcmd PID GC.run`); compare
the number before and after a workload, not against `-Xmx`.

### 5.3 What to alert on in a real system (not set up here)

Heap after GC trend, GC pause p99, request latency p99, error rate, cache size and eviction rate, Tomcat busy threads. The
lab exposes the raw signals; a metrics scraper is out of scope for Week 01.

---

## 6. Diagnostics toolbox (working directory `week-01`, service running)

Find the process id the scripts know:

```bash
cat .run/booknest.pid
```

| Goal | Command | Notes |
|---|---|---|
| Thread dump to file with state counts | `bash scripts/thread-dump.sh` | prints `thread_dump_file`, `blocked_threads`, `runnable_threads`, `waiting_threads` |
| Thread dump including virtual threads | `bash scripts/thread-dump.sh --json` | `Thread.print` does not list virtual threads; the JSON dump does (check C-11, verify on the Mac). `--json` works only for the BookNest process started by `start.sh` (a foreign PID with `--json` is refused, because the JVM would write the relative path in its own working directory) |
| Class histogram (what holds the heap) | `jcmd $(cat .run/booknest.pid) GC.class_histogram` | look for `byte[]` and `CachedRecommendation` counts in leak scenarios |
| Heap summary | `jcmd $(cat .run/booknest.pid) GC.heap_info` | |
| Force a collection | `jcmd $(cat .run/booknest.pid) GC.run` | what `heap_used_mib` does |
| JFR summary of a finished recording | `bash scripts/jfr-hotspots.sh FILE.jfr summary` | event counts per type |
| CPU hotspots of a recording | `bash scripts/jfr-hotspots.sh FILE.jfr cpu` | needs `jfr` on `PATH`; parsed layout UNVERIFIED (check C-05) |
| Allocation hotspots | `bash scripts/jfr-hotspots.sh FILE.jfr alloc` | |
| Established connections to the port | `lsof -nP -iTCP:20101` | |
| Open file descriptors of the service | `lsof -p $(cat .run/booknest.pid)` (count the lines) | relevant to check C-14 |

Safety notes:

- A recording or heap dump can contain the process environment, including `BOOKNEST_ADMIN_TOKEN`. Do not share them; delete
  them with `bash scripts/reset.sh --yes` or `rm -f` as soon as you are done.
- `jcmd` attaches to a process of the same user. If attach fails on macOS (permissions, different JDK), see check C-11 and
  use the same JDK for the service and for `jcmd`.
- Do not use a heap dump endpoint: the actuator does not expose one (that is a security default).

`jfr-hotspots.sh` already calls `jfr print --stack-depth 64 --events ...` (the plain `jfr print` default depth is shallow; FIXED in the
review round, 17 section 8 item 1, static and not executed). Frames deeper than 64 are still cut; if a stack you expect is absent, run
`jfr print --stack-depth 128 --events jdk.ExecutionSample FILE.jfr` by hand (UNVERIFIED option names, verify on the Mac).

---

## 7. Stop, reset and cleanup

### 7.1 Stop

```bash
bash scripts/stop.sh
```

Behaviour: reads `.run/booknest.pid`, checks the process command line contains `booknest.jar`, sends SIGTERM, waits up to 25
seconds, then SIGKILL, removes the pid file. Idempotent: running it with nothing started prints `not running` and exits 0.
A graceful SIGTERM is what lets a JFR recording be written on exit; whether the file is complete before a SIGKILL is
check C-20.

### 7.2 Reset (destructive, opt-in)

```bash
bash scripts/reset.sh
```

Without `--yes` the script refuses and prints what it would delete. The destructive form:

```bash
bash scripts/reset.sh --yes
```

It stops the service, then deletes `.run/` (logs, pid file, admin token, recordings, heap dumps, results, exported seed
files). It resolves the path with `pwd -P`, refuses a symbolic link and refuses any path that is not exactly
`<project>/.run`. It never touches `target/`, sources, `.env` or anything outside the project. Catalogue changes made through
imports are not persistent anyway: a plain restart returns to the fixture.

### 7.3 Remove build output

```bash
bash scripts/_mvn.sh clean
```

### 7.4 Remove only sensitive artefacts

```bash
rm -f .run/oom-drill/*.hprof
```

```bash
rm -f .run/logs/*.jfr
```

### 7.5 Manual emergency stop (if `stop.sh` cannot be used)

Look at the process first; never use `pkill` or `killall`:

```bash
ps -p "$(cat .run/booknest.pid)" -o pid,command
```

Only if the command line shows `booknest.jar`:

```bash
kill -TERM "$(cat .run/booknest.pid)"
```

---

## 8. Scenario operation

```bash
bash scripts/run-scenario.sh list
```

Predicted: ten lines, `S01-01` to `S01-10`, each with its title. Run one:

```bash
bash scripts/run-scenario.sh S01-07
```

Run all ten sequentially with a summary table:

```bash
bash scripts/run-scenario.sh all
```

Rules of operation:

- Scenarios start and stop their own instance; do not leave a manually started service running (the port check would fail
  them). Only one scenario runs at a time.
- A scenario exits 0 for PASS and non-zero for FAIL. PASS means the scripted assertions held on that run on that machine;
  it is not a performance claim. Many thresholds are predictions (the assertion text says `PREDICTED`).
- Predicted assertion counts (from reading the scripts): S01-01 6, S01-02 3, S01-03 4, S01-04 6, S01-05 2, S01-06 4, S01-07
  56 (four per query, including two "total is numeric" checks), S01-08 8, S01-09 3, S01-10 12, in total 104.
- Every scenario that starts the service guards the `start.sh` call (`|| { echo "start.sh failed"; exit 1; }`). Other commands inside
  the scenario's `{ ... } | tee` group are NOT protected by `set -e` (OPEN limitation, 17 section 8 item 38), so read the whole
  transcript when a scenario fails, not only the last `FAIL` line.
- Predicted rough durations (ESTIMATE): S01-01 about 1 to 2 minutes, S01-02 about 1 to 3 minutes, S01-03 about 30 seconds,
  S01-04 about 40 seconds, S01-05 about 20 seconds, S01-06 about 30 seconds, S01-07 about 30 seconds, S01-08 about 15
  seconds, S01-09 about 10 seconds, S01-10 about 20 seconds.
- Details, fault injection, pass and fail criteria: [09-SCENARIOS.md](09-SCENARIOS.md). Diagnosis after a failure:
  [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).
- After S01-06 and S01-08, delete the recording and the heap dump (they may contain sensitive data).

---

## 9. Troubleshooting decision tree

Start at the top with the first symptom you can observe.

```mermaid
flowchart TD
    S["Something is wrong"] --> Q1{"Does bash scripts/start.sh succeed?"}
    Q1 -->|"no, error before Java starts"| A1["Read the one-line ERROR: Java version, missing curl, bad flag, missing jar build, port already answers"]
    Q1 -->|"no, JVM died or 90 s timeout"| A2["Read the last 20 log lines printed: port in use, invalid property, OutOfMemoryError at start, bind failure"]
    Q1 -->|"yes"| Q2{"Does bash scripts/health.sh say HEALTHY?"}
    Q2 -->|"no"| A3["Process died or wrong port: check .run/logs/booknest.log, ps for the pid, BOOKNEST_PORT consistency"]
    Q2 -->|"yes"| Q3{"What is the symptom?"}
    Q3 -->|"HTTP 4xx or 5xx"| Q4{"Which status?"}
    Q3 -->|"slow or timeouts"| Q5{"CPU high or low?"}
    Q3 -->|"memory growing or OutOfMemoryError"| A6["Check /cache/stats mode and size, heap after GC, class histogram: leaky mode or huge padding or large import"]
    Q3 -->|"scenario or test fails"| A7["Read the failing PASS or FAIL line, section 10.4 and 10.5"]
    Q4 -->|"503 admin_disabled"| A8["No token configured: start through scripts/start.sh"]
    Q4 -->|"401"| A9["Wrong or missing X-Admin-Token: token changes on every start, use curl_with_token"]
    Q4 -->|"415 or 413 or 400 invalid_csv"| A10["Content-Type text/csv exactly, body under 5 MiB, header line exact, at most 50000 rows"]
    Q4 -->|"404 on /lab or 400 engine"| A11["Lab mode is off: restart with --lab"]
    Q4 -->|"500 internal_error"| A12["Read SEVERE unexpected error and its stack trace in the service log, then report a defect"]
    Q5 -->|"high, one core per request"| A13["CPU hotspot: linear engine, lab cpu endpoint, or recommendation misses: profile with JFR"]
    Q5 -->|"low, throughput flat"| A14["Lock contention or a slow dependency: thread dump, look for BLOCKED threads, lab contend endpoint"]
    Q5 -->|"high sys time or frequent GC"| A15["Allocation pressure or heap too small: GC log, class histogram"]
```

Textual version of the same tree with the commands:

### 9.1 `start.sh` fails before Java starts

| Message | Cause | Fix |
|---|---|---|
| `required command not found: java` | no JDK on `PATH` | install or select Java 21 ([02-SETUP.md](02-SETUP.md)) |
| `Java 21 is required but found major version N` | wrong JDK first on `PATH` | `JAVA_HOME="$(/usr/libexec/java_home -v 21)" bash scripts/start.sh` for one command (verify on the Mac) or fix `PATH` |
| `could not parse 'java -version' output` | unusual vendor output | run `java -version` and report; check C-18 |
| `required command not found: curl` | no curl | install curl |
| `--heap must look like 512m or 2g` | bad flag (also from `BOOKNEST_HEAP`) | 1 to 5 digits plus one of `m`, `M`, `g`, `G` (`512m`, `2g`, `2048M` are valid; `2.5g` and `512` are not). `gc-compare.sh --heap` takes 1 to 4 digits (`1g` is valid) |
| `--port must be a number between 1024 and 65535` | bad flag | note that `--port` is not persisted: export `BOOKNEST_PORT` for the other scripts |
| `--leaky is a lab-only flawed baseline: add --lab` | missing flag | add `--lab` |
| `--jfr must be a path under .run/ using only letters, digits, . _ / -` | path outside `.run/` or with `..` | use `.run/logs/NAME.jfr` |
| `BookNest is already running (pid N)` | a previous instance | `bash scripts/stop.sh` |
| `port 20101 already answers HTTP` | another program (or an instance started elsewhere) | `lsof -nP -iTCP:20101 -sTCP:LISTEN`, stop it if it is yours, or `export BOOKNEST_PORT=20111` |
| `build failed; see the Maven output above` | dependency resolution or compilation error | check internet access on the first build, then C-01 and C-15 |
| `Maven (mvn) was not found on PATH and there is no ./mvnw` | no Maven | install Maven or generate the wrapper (section 1.3) |

### 9.2 `start.sh` fails after Java was launched

Read the log tail the script printed, or:

```bash
tail -n 60 .run/logs/booknest.log
```

| Log evidence | Cause | Fix |
|---|---|---|
| `Port 20101 was already in use` | a non-HTTP listener holds the port, or a stale JVM | `lsof -nP -iTCP:20101 -sTCP:LISTEN`; stop only your own process |
| `IllegalArgumentException: booknest.seed.books must be 0..200000` | property out of range | fix the value |
| `IllegalStateException: booknest.cache.mode must be bounded or leaky` | typo | fix the value |
| `IllegalStateException: booknest.cache.mode=leaky is a lab-only flawed baseline` | `BOOKNEST_CACHE_MODE=leaky` exported without lab mode | unset the variable or add `--lab` |
| `OutOfMemoryError: Java heap space` at start-up | heap too small for the seed size | raise `--heap` or lower `--seed-books` |
| a Spring error naming a missing class or a bean | Spring Boot 4 package or starter mismatch | checks C-01 and C-15 |
| nothing, the log is empty | JVM options rejected: invalid GC flag combination | run the `java` command from `start.sh` by hand with `-XX:+UseZGC -XX:+ZGenerational` and read the error (C-04) |

Note: `wait_ready` returns at once when the launched JVM has already died (bad option, port clash, a context failure that ends the
process), so these failures are expected to be reported within about a second together with the log tail (FIXED in the review round,
17 section 8 item 8; static, not executed). Only a JVM that stays alive without ever answering `"status":"UP"` uses the full 90 seconds;
if `ps -p "$(cat .run/booknest.pid)"` shows a live process, read the log and use `jcmd` to see what it is doing.

### 9.3 Service is up but a request fails

| Observation | Cause | Fix |
|---|---|---|
| `curl: (7) Failed to connect` | service not running or other port | `bash scripts/health.sh`; `cat .run/booknest.pid`; check `BOOKNEST_PORT` consistency (scripts other than `start.sh` do not know `--port`; OPEN limitation, 17 section 8 item 5) |
| `curl: (52) Empty reply` or `(56)` right after a restart | the process was still starting or was stopped | wait for readiness |
| 503 `admin_disabled` | token empty | start through `scripts/start.sh` (it always generates one) |
| 401 `unauthorized` | wrong header value, or an old token after a restart | use `curl_with_token "$(admin_token)"`; header name `X-Admin-Token` exactly |
| 415 `unsupported_media_type` | `Content-Type` other than `text/csv` | add `-H 'Content-Type: text/csv'`; `text/csv; charset=utf-8` is accepted |
| 413 `payload_too_large` | body over 5,242,880 bytes | split the file |
| 400 `invalid_csv`, `body is not valid UTF-8` | the file contains bytes that are not valid UTF-8 (for example a Latin-1 or UTF-16 export) | re-save the file as UTF-8 |
| 400 `invalid_csv`, header message | first line is not exactly `sku,title,author,genre,year,priceMinor,ratingTenths` | fix the header; a BOM is tolerated, extra spaces are not |
| 400 `invalid_csv`, `unterminated quoted field` | an opening `"` never closes | fix the quoting |
| 400 `invalid_csv`, `too many rows` | more than 50,000 data rows | split the file |
| 400 `invalid_csv`, `catalogue limit` | catalogue would exceed 200,000 books | n/a for normal use |
| import returns `accepted:0` with all rows rejected | duplicates or invalid rows | read `errors` (at most the first 10 messages; counts are complete) |
| 404 on a `/lab/` path | lab mode off | restart with `--lab` |
| 400 on `engine=` | lab mode off, or the value is not `linear` or `indexed` | |
| 404 `customer_not_found` | id outside 1..100 (default fixture) | use an existing id |
| 400 `request_error` with `Bad Request` | a number parameter is not a number, or `customerId` is missing | fix the request |
| 500 `internal_error` | an unexpected exception | log has `unexpected error` with the stack trace: report it |

### 9.4 Slow, timeouts or odd throughput

1. Check whether the problem is the generator: run `bash scripts/load.sh` in open mode and read `generator_max_lag_ms`.
   A value of hundreds of milliseconds means the load generator was the bottleneck. Reduce `--rate` or `--users`.
2. Check errors before latencies: `errors`, `dropped`, `timeouts`.
3. Decide CPU-bound, lock-bound or allocation-bound:

   | Evidence | Next command |
   |---|---|
   | one or more cores saturated (Activity Monitor or `top -pid $(cat .run/booknest.pid)`) | restart with `--jfr`, rerun the load, stop, then `bash scripts/jfr-hotspots.sh FILE cpu` |
   | CPU low, latency high, throughput flat as concurrency grows | `bash scripts/thread-dump.sh` and look at `blocked_threads` |
   | frequent collections, heap sawtooth | restart with `--gc-log`, count `Pause` lines, check heap after GC |

4. Compare engines on the same query with `--lab` (`engine=linear` versus `engine=indexed`).
5. For queries with very common words (`the`) or an empty `q`, the indexed engine still sorts thousands of matches; this is
   expected (see [05-NOTES.md](05-NOTES.md) section 2.10).

### 9.5 Memory growth or OutOfMemoryError

| Check | Command | Reading |
|---|---|---|
| Cache mode and size | `curl -sS http://127.0.0.1:20101/cache/stats` | `"mode":"leaky"` with growing `size` is the S01-01 baseline; `bounded` stays at or below `maxEntries` |
| Heap after GC | `( . scripts/lib.sh; heap_used_mib; echo )` | rising between two readings under steady load indicates a leak |
| What holds memory | `jcmd $(cat .run/booknest.pid) GC.class_histogram` | many `[B` (byte arrays) and `CachedRecommendation` |
| Large import | service log `admin import: bytes=N` | an import needs about two snapshots plus the body in memory |
| Padding | `grep padding src/main/resources/application.properties` and the environment | a large `padding-bytes` multiplies cache memory |

Mitigation: restart without `--leaky`; clear the cache with the admin endpoint; raise `--heap`. Permanent fix and incident
write-up: [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

---

## 10. Symptom tables for scripts, scenarios and tests

### 10.1 Common script errors

| Message or symptom | Cause | Fix |
|---|---|---|
| `target/booknest.jar is missing: building it` | no build yet | wait for the build, or run section 1.4 first |
| `WARNING: <file> is newer than target/booknest.jar` | sources changed after the build | `bash scripts/_mvn.sh -q -DskipTests package` |
| `no admin token file` | the service was never started by `start.sh` | start it |
| `pid N is not a booknest.jar process; refusing to signal it` | stale pid file after a reboot (pid reused) | nothing to stop; the pid file is removed |
| `FILE must end in .jfr` or `no such recording` | wrong argument to `jfr-hotspots.sh` | check the path |
| `required command not found: jfr` | JDK `bin` not on `PATH` | fix `PATH` (C-18) |
| `required command not found: jcmd` | same | same |
| `no process with pid N` | wrong PID for `thread-dump.sh` | omit the argument to use the pid file |
| `refusing non-loopback target` | `--url` host is not `127.0.0.1`, `localhost` or `[::1]` | by design, never changes |
| `error: --users must be 1..64, was N` | out of range | use the documented range |

### 10.2 `jfr-hotspots.sh` finds no samples

`execution_samples=0` or "no jdk.ExecutionSample samples": the recording was too short, the JVM was killed before the file
was written (check C-20), or the recording was not started (the service was not started with `--jfr`). Rerun the load for at
least 10 seconds and stop with `bash scripts/stop.sh` (SIGTERM), not by killing the process.

### 10.3 macOS specifics (verify on the Mac)

| Symptom | Check | Fix |
|---|---|---|
| "Too many open files" under open-model load | `ulimit -n` (C-14) | `ulimit -n 10240` in the same shell before starting, or lower `--rate` and `--max-inflight` |
| `jcmd` cannot attach | `jcmd -l` lists the process? (C-11) | use the same JDK that started the service; run in the same user session |
| scripts print odd `sed` or `awk` errors | BSD tools differ from GNU | the scripts target BSD and bash 3.2 (C-09); report the line |
| thermal throttling during long runs | Activity Monitor CPU, fans | pause between runs; compare only runs under similar conditions ([../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.4) |

### 10.4 A scenario fails

| Scenario | Likely causes of FAIL | Where to look |
|---|---|---|
| S01-01 | heap measurement unavailable (metrics endpoint, `jcmd`), leaky size below 2,900 (requests failed), a `BOOKNEST_CACHE_*` override | transcript lines `leaky: cache size=` and `bounded:` |
| S01-02 | GC log format differs (`Pause Young` line pattern), heavy phase fewer young collections than light | `.run/logs/gc-s0102.log` |
| S01-03 | one of the two JVM flag sets rejected, GC log text differs (`Using G1`, `Using Z`) | `.run/logs/gc-compare-*.log` |
| S01-04 | `jfr print` layout differs, shallow stack depth hides `LinearBookSearch.search`, indexed slower than linear on a noisy machine | `.run/logs/s0104.jfr` and `jfr-hotspots.sh` output |
| S01-05 | `jcmd` missing, no BLOCKED thread captured because the dump came before contention built up | `.run/dumps/threads-*.txt` |
| S01-06 | recording empty (SIGKILL), allocation events not sampled, stack depth | `.run/logs/s0106.jfr` |
| S01-07 | a real divergence between engines (a defect), or an unexpected HTTP error | the first `FAIL` line names the query |
| S01-08 | retained MiB outside the 10 to 63 band (young-generation sizing moves the figure; the drill now uses 256 KiB blocks, so humongous accounting should no longer matter), no `.hprof` written, `guard_oom_caught=true` or no `guard_stopped=true` (the guard budget is a quarter of the heap, so this would be unexpected; check C-12) | transcript and `.run/oom-drill/` |
| S01-09 | very noisy machine; `hashmap_get` mean rounds to 0 is fine (the assertion handles it) | transcript |
| S01-10 | `BOOKNEST_SEED_BOOKS` or `--seed-books` changed (size assertions), a pre-existing import on a manually started service, token problems | transcript lines `first import :` and `statuses:` |

### 10.5 `bash scripts/test.sh` fails

| Symptom | Cause | Fix |
|---|---|---|
| dependency resolution error | offline on the first run, or the Boot 4.0.0 artefact names differ (C-01) | go online, check the artefact names |
| compilation error naming a missing Spring package | Boot 4 package relocation (C-15) | report the exact import |
| `SecureDefaultsApiTest` admin or lab tests fail | an exported `BOOKNEST_ADMIN_TOKEN` or `BOOKNEST_LAB_ENABLED` while running Maven DIRECTLY or from an IDE (`bash scripts/test.sh` unsets every `BOOKNEST_*` variable first, so this should not happen through the script; `SERVER_ADDRESS` is not cleared) | unset them and rerun, or use `bash scripts/test.sh` |
| `cacheStatisticsShowTheBoundedCache` fails | `BOOKNEST_CACHE_MAX_ENTRIES` or `BOOKNEST_CACHE_MODE` exported while running Maven directly or from an IDE | unset and rerun, or use `bash scripts/test.sh` |
| `local.server.port` cannot be resolved | Boot 4 property change (C-03) | report |
| timeout in `importRefusesABodyOverFiveMebibytes` | slow machine, the test sends 5 MiB | rerun; limit is 60 s |
| `concurrentPutsNeverExceedTheBound` times out | machine heavily loaded; limit is 60 s per future | rerun on an idle machine |

---

## 11. Backup and restore

Not applicable. BookNest keeps all state in memory by design ([ADR-003](adr/ADR-003-in-memory-catalogue-no-database.md)):
the catalogue is regenerated deterministically at start-up, imports are not persisted, the recommendation cache is
disposable. "Restore" is `stop.sh` followed by `start.sh`. The only artefacts worth keeping are your own result files under
`.run/results/` (copy them out before `reset.sh --yes`). Persistence, backup, RPO and RTO start in Week 02 and are modelled
in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) and [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

## 12. Operating limits and pre-flight checklist

Limits of this lab, stated plainly:

- Loopback only, one instance, no authentication beyond one shared admin token, no TLS, no rate limiting.
- State is lost on restart. An import is visible immediately to all later requests and is gone after a restart.
- The load generator caps itself (64 users, 2,000 requests per second, 1,024 in flight) to protect a laptop.
- Results from a laptop are indicative; they do not prove production capacity ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)).

Pre-flight checklist before a scenario or measurement session:

1. `java -version` shows 21; `command -v jcmd jfr` finds both.
2. No other program on 20101: `lsof -nP -iTCP:20101 -sTCP:LISTEN` prints nothing.
3. No leftover instance: `bash scripts/stop.sh` prints `not running`.
4. Sources unchanged since the build, or rebuilt (`start.sh` warns when the jar is older than the sources).
5. No exported `BOOKNEST_*` or `SERVER_*` variables you did not intend (`env | grep -E '^(BOOKNEST|SERVER)_'` shows only
   what you expect; never print the token file).
6. Laptop on power, no heavy background work, similar thermal state between compared runs.
7. Enough disk for dumps (about 200 MiB free for S01-08).
8. After the session: delete sensitive artefacts (`bash scripts/reset.sh --yes`) and record results in the blank tables.

Related: [02-SETUP.md](02-SETUP.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [09-SCENARIOS.md](09-SCENARIOS.md),
[12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [../README.md](../README.md).
