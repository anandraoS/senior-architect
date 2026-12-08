# 07 - Configuration Reference (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. This document was written by reading `src/main/resources/application.properties`,
`env.example`, `pom.xml`, every script and every Java class that reads a setting. Nothing was started or measured. Every
statement about Spring Boot 4.0.0 binding or JVM flag behaviour is UNVERIFIED until the checks C-01, C-04, C-16 and C-19 in
[17-VERIFICATION.md](17-VERIFICATION.md) are run on the Mac. Resource figures are ESTIMATE.

Working directory for every command in this document: `week-01`. The parent folder name contains a space, so quote paths
(`cd "<path to>/senior -architect/senior-architect/week-01"`).

Contents: 1 How configuration reaches the program, 2 Precedence, 3 Application properties, 4 Environment variables, 5
Hard-coded limits, 6 Script flags, 7 Java tool options, 8 JVM flags used by the scripts, 9 Files and directories, 10 Ports,
11 Secrets, 12 Resource profiles and tuning consequences, 13 Invalid values and what happens, 14 Quick recipes.

---

## 1. How configuration reaches the program

```mermaid
flowchart LR
    ENVFILE[".env (optional, copy of env.example)"] -->|"parsed line by line, never sourced, 6 keys only"| LIB["scripts/lib.sh load_env_file"]
    SHELL["exported shell variables"] -->|"always win over .env"| LIB
    LIB -->|"exports BOOKNEST_* to child processes"| START["scripts/start.sh"]
    FLAGS["start.sh flags"] --> START
    START -->|"JVM options: heap, GC, JFR, GC log"| JVM["java -jar target/booknest.jar"]
    START -->|"program arguments: --server.port, --booknest.*, --spring.threads.virtual.enabled"| JVM
    START -->|"environment variable BOOKNEST_ADMIN_TOKEN, one only"| JVM
    SHELL -->|"inherited environment (relaxed binding)"| JVM
    PROPS["application.properties inside the jar"] --> JVM
    JVM --> BEANS["@Value in CatalogStore, CacheConfig, RecommendationService, BookController, AdminAuth, LabController"]
```

Two separate configuration systems exist and they must not be confused:

1. Script configuration: `BOOKNEST_PORT`, `BOOKNEST_HEAP` and the flags of each script. Read by bash.
2. Application configuration: Spring properties. Read by the JVM from program arguments, the environment and the packaged
   `application.properties`.

`BOOKNEST_PORT` and `BOOKNEST_HEAP` are not Spring properties (Spring would look for `booknest.port` and `booknest.heap`,
which nothing reads). The other `.env` keys (`BOOKNEST_SEED_BOOKS`, `BOOKNEST_SEED_CUSTOMERS`,
`BOOKNEST_CACHE_MAX_ENTRIES`, `BOOKNEST_CACHE_PADDING_BYTES`) have no special meaning to the scripts; they work only
because `lib.sh` exports them and Spring relaxed binding maps `BOOKNEST_SEED_BOOKS` to `booknest.seed.books` and so on.

## 2. Precedence

Highest priority first (Spring Boot standard order, restricted to the sources this project uses):

| Rank | Source | Example | Used by |
|---|---|---|---|
| 1 | `@SpringBootTest(properties = "key=value")` | `booknest.seed.books=2000` | `BookNestApiTest` only |
| 2 | Program arguments `--key=value` | `--server.port=20101` | `scripts/start.sh` |
| 3 | Operating-system environment variables | `BOOKNEST_CACHE_MAX_ENTRIES=100` | shell, `.env` through `lib.sh` |
| 4 | `application.properties` in the jar | `booknest.cache.max-entries=500` | defaults |
| 5 | The default after the colon in `@Value("${key:default}")` | `:500` | when the key is absent everywhere |

Consequences:

- A flag of `start.sh` beats an exported variable of the same meaning (`--seed-books 500` beats `BOOKNEST_SEED_BOOKS=2000`).
- An exported variable beats `application.properties`: leaving `BOOKNEST_ADMIN_TOKEN` or `BOOKNEST_LAB_ENABLED` exported in
  your shell silently changes the secure defaults, including for the automated tests (section 13.3).
- `.env` never beats an already exported variable (`lib.sh` only exports a key whose current value is empty).
- Properties inside `application.properties` repeat the defaults of the `@Value` annotations. If the file and the annotation
  disagree, the file wins; today they agree.

## 3. Application properties

Every key in `src/main/resources/application.properties`. "Restart" means a JVM restart is needed for the change to take
effect: all properties are read once at start-up and none is refreshable at run time.

### 3.1 Identity, network and threads

| Key | Default | Alternate values | Read by | Restart | Why it matters and tuning consequence |
|---|---|---|---|---|---|
| `spring.application.name` | `booknest` | any text | Spring Boot (log and metric tag) | yes | cosmetic; appears in logs and as a common tag |
| `server.address` | `127.0.0.1` | `0.0.0.0` or a LAN address (do not) | embedded Tomcat | yes | the loopback binding is a security control: `/lab/*` and the admin endpoints are protected only by it and by the token. Changing it exposes the lab to the network. Not set by any script. `SecureDefaultsApiTest.theServerIsBoundToTheLoopbackAddress` asserts the packaged value |
| `server.port` | `20101` | any free port 1024 to 65535 | Tomcat | yes | rule `20000 + week x 100 + 1`. `scripts/start.sh` passes `--server.port=$PORT` every time. Tests use a random port |
| `spring.threads.virtual.enabled` | `false` | `true` | Spring Boot executor wiring | yes | platform threads by default. `true` serves each request on a virtual thread (`start.sh --vthreads`). Virtual threads do not add CPU or heap; they remove the thread-per-request ceiling and can pin on `synchronized` blocking (see [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section 9.7). Check C-16 verifies the property name on Boot 4 |
| `server.tomcat.threads.max` | `200` | 1 to a few thousand | Tomcat | yes | upper bound of concurrently executing requests with platform threads. Written down to equal the framework default so it can be observed and tuned. Lower it (for example 8) to make queueing visible in thread dumps; raise it and CPU-bound endpoints get slower per request, not faster in total. Irrelevant for request concurrency when virtual threads are on |
| `server.tomcat.accept-count` | `100` | 0 and above | Tomcat | yes | length of the operating-system accept queue once all connections are in use. Beyond it new connections are refused. Rarely reached with the bounded load generator (at most 64 users closed, 1,024 in flight open) |
| `server.tomcat.max-connections` | `8192` | 1 and above | Tomcat | yes | open connections the server will keep. Each uses a file descriptor: on macOS the default soft limit (commonly 256 for a shell) is the real ceiling, see check C-14 and [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.3 |

### 3.2 Actuator

| Key | Default | Alternate values | Restart | Why it matters |
|---|---|---|---|---|
| `management.endpoints.web.exposure.include` | `health,metrics` | adding `env`, `heapdump`, `threaddump`, `beans`, `*` (do not) | yes | exposure is a security decision: `env` and `heapdump` can reveal the environment, including the admin token variable. `SecureDefaultsApiTest.sensitiveActuatorEndpointsAreNotExposed` asserts 404 for env, heapdump, threaddump and beans |
| `management.endpoint.health.show-details` | `never` | `when-authorized`, `always` | yes | `never` returns only `{"status":"UP"}`-style bodies (possibly with extra group fields on Boot 4, UNVERIFIED). The scripts match the substring `"status":"UP"` so they tolerate extra fields |

The actuator shares the main port; there is no separate management port.

### 3.3 Data

| Key | Default | Valid range | Read by | Restart | Why it matters and tuning consequence |
|---|---|---|---|---|---|
| `booknest.seed.books` | `10000` | 0 to 200,000 | `CatalogStore` constructor | yes | catalogue size at start. Memory grows linearly (ESTIMATE section 12), linear search cost grows linearly, indexed search barely changes for selective queries. Values outside the range fail start-up with `IllegalArgumentException`. S01-10 asserts 10,000 then 10,004, so it fails if this key is changed |
| `booknest.seed.customers` | `100` | 0 to 10,000 | `CatalogStore` constructor | yes | number of customers. `LoadGenerator`'s `{c}` placeholder generates ids 1 to 100, so with fewer customers some recommendation requests return 404 |

The fixture is deterministic: the same values always produce byte-identical data.

### 3.4 Recommendation cache

| Key | Default | Valid range | Read by | Restart | Why it matters and tuning consequence |
|---|---|---|---|---|---|
| `booknest.cache.mode` | `bounded` | `bounded` or `leaky` (case sensitive) | `CacheConfig` | yes | `leaky` is a flawed baseline for S01-01 and refuses to start unless `booknest.lab.enabled=true`. Any other text fails start-up with `IllegalStateException` |
| `booknest.cache.max-entries` | `500` | at least 1 (bounded mode) | `CacheConfig` | yes | the hard bound. Ceiling memory is about `max-entries x padding-bytes`. S01-01 asserts the bounded size is at most 500 and at least 2,400 evictions for 3,000 sessions, and `BookNestApiTest.cacheStatisticsShowTheBoundedCache` asserts `"maxEntries":500`: changing the value breaks those assertions. Ignored in leaky mode. HAZARD (OPEN, 17 section 8 item 39): there is no upper bound and no check of the product with `padding-bytes`, so 500 entries x 1 MiB is about 500 MiB, enough to exhaust a 512 MiB heap through configuration alone |
| `booknest.cache.padding-bytes` | `65536` | 0 to 1,048,576 | `RecommendationService` constructor | yes | ballast per entry. `0` makes entries tiny (leak invisible in a heap histogram within 3,000 requests); 1 MiB makes the leaky cache hold 3 GiB after 3,000 sessions and exhaust a 512 MiB heap quickly. Out of range fails start-up with `IllegalArgumentException` |

### 3.5 Admin and lab

| Key | Default | Alternate values | Read by | Restart | Why it matters |
|---|---|---|---|---|---|
| `booknest.admin.token` | empty | any non-empty string | `AdminAuth` | yes | empty means admin endpoints answer 503 to everyone, even a caller presenting a token. Non-empty means header `X-Admin-Token` must equal it (401 otherwise). The value is used byte for byte (no trimming): a trailing newline in the environment variable makes every caller fail with 401 |
| `booknest.lab.enabled` | `false` | `true` | `CacheConfig`, `BookController`, `LabController` (`@ConditionalOnProperty`) | yes | `true` creates the `/lab/*` endpoints, allows the `engine=` search override and allows the leaky cache. Never enable on a non-loopback address |

The admin token has no default in any file. `scripts/start.sh` generates a random value per run (section 11).

## 4. Environment variables

### 4.1 Variables read by the scripts

| Variable | Default | Read by | Meaning |
|---|---|---|---|
| `BOOKNEST_PORT` | `20101` | `lib.sh` (`BASE_URL`), `start.sh` (default of `--port`) | the port every script talks to. `--port N` on `start.sh` affects only that start and is not persisted (OPEN, section 6.1) |
| `BOOKNEST_HEAP` | `512m` | `start.sh` | value of `-Xms` and `-Xmx` for the service JVM. Scenarios hard-code their own heap (512m, S01-02 uses 256m) and `gc-compare.sh` has its own `--heap` |
| `BOOKNEST_SEED_BOOKS` | `10000` | Spring (relaxed binding) | same as `booknest.seed.books` |
| `BOOKNEST_SEED_CUSTOMERS` | `100` | Spring (relaxed binding) | same as `booknest.seed.customers` |
| `BOOKNEST_CACHE_MAX_ENTRIES` | `500` | Spring (relaxed binding) | same as `booknest.cache.max-entries` |
| `BOOKNEST_CACHE_PADDING_BYTES` | `65536` | Spring (relaxed binding) | same as `booknest.cache.padding-bytes` |

`lib.sh` reads only these six keys from `.env` (the list `ENV_KEYS`). A value may contain only letters, digits, dot,
underscore and dash; anything else is ignored with a log line. Optional surrounding double quotes are stripped. The file is
never sourced, so it cannot execute code. Lines without `=`, empty lines and comment lines are skipped.

### 4.2 The admin token variable

| Variable | Set by | Read by | Notes |
|---|---|---|---|
| `BOOKNEST_ADMIN_TOKEN` | `start.sh`, for the JVM process only, from `.run/admin-token` content | Spring relaxed binding to `booknest.admin.token` | never in `.env` (not in `ENV_KEYS`), never printed, never an argument. Check C-19 verifies the binding. `env.example` mentions a commented line for a fixed token; `start.sh` ignores it and always generates a random one (a fixed token would need a manual `java` command; see [17-VERIFICATION.md](17-VERIFICATION.md) section 8) |

### 4.3 Other variables that Spring relaxed binding would accept (not used by any script)

| Variable | Equivalent property | Note |
|---|---|---|
| `SERVER_PORT` | `server.port` | beaten by the `--server.port` argument that `start.sh` always passes |
| `SERVER_ADDRESS` | `server.address` | would defeat the loopback binding; do not set |
| `BOOKNEST_CACHE_MODE` | `booknest.cache.mode` | `leaky` also needs `BOOKNEST_LAB_ENABLED=true` |
| `BOOKNEST_LAB_ENABLED` | `booknest.lab.enabled` | do not leave exported |
| `SPRING_THREADS_VIRTUAL_ENABLED` | `spring.threads.virtual.enabled` | same effect as `--vthreads` |
| `JAVA_TOOL_OPTIONS`, `JDK_JAVA_OPTIONS` | JVM options | not used by the scripts; if set in your shell they add flags to every `java` and `jcmd` start and may break GC comparisons |

`JAVA_HOME` is neither read nor changed by any script (`require_java21` checks `java -version` on `PATH`); see
[../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.1.

## 5. Hard-coded limits (change requires a source edit and a rebuild)

| Limit | Value | Where | Enforced result |
|---|---|---|---|
| Catalogue ceiling | 200,000 books | `CatalogStore.MAX_BOOKS` | seed above it fails start-up; an import that would pass it throws, HTTP 400 `invalid_csv` |
| Customer ceiling | 10,000 | `CatalogStore.MAX_CUSTOMERS` | start-up failure above it |
| Rows per import | 50,000 data rows | `CsvImporter.MAX_ROWS` | HTTP 400 `invalid_csv`, message `too many rows, maximum is 50000`; tokenising stops as soon as the limit is passed |
| Reported errors per import | 10 | `CsvImporter.MAX_ERRORS_REPORTED` | the rejection counter keeps counting, the message list stops at ten |
| Request body | 5 MiB (5,242,880 bytes) | `AdminController.MAX_BODY_BYTES` | HTTP 413 `payload_too_large`. A body within the limit is read fully into memory (OPEN, 17 section 8 item 13) |
| Media type | exactly `text/csv` (parameters such as `charset` allowed; `text/csvx`, `application/csv` and a missing header are refused) | `AdminController` | HTTP 415 `unsupported_media_type` |
| Character encoding | strict UTF-8 (no replacement characters) | `AdminController` | HTTP 400 `invalid_csv`, message `body is not valid UTF-8` |
| Header line | `sku,title,author,genre,year,priceMinor,ratingTenths` | `CsvImporter.HEADER` | HTTP 400 `invalid_csv` |
| SKU | `[A-Za-z0-9-]{1,32}` | `CsvImporter.SKU` | row rejected |
| Title, author | 1 to 120 characters, not blank | `CsvImporter.validate` | row rejected |
| Year, price, rating | 1450..2100, 0..1,000,000, 10..50 | `CsvImporter.validate` | row rejected |
| Search text | at most 100 characters | `BookController.MAX_QUERY_LENGTH` | HTTP 400 `invalid_parameter` |
| Search limit, offset | 1..100, 0..10,000 | `SearchQuery` | HTTP 400 `invalid_parameter` |
| Recommendation limit | 1..50 (default 10) | `RecommendationController`, `RecommendationService` | HTTP 400 `invalid_parameter` |
| Session label | `[A-Za-z0-9_-]{1,64}` (default `default`) | `RecommendationController.SESSION` | HTTP 400 `invalid_parameter` |
| `/lab/allocate` | kb 1..1024, count 1..10,000, kb x count at most 65,536 KiB | `LabController` | HTTP 400 `invalid_parameter` |
| `/lab/cpu` | n 1..40 | `LabController` | HTTP 400 `invalid_parameter` |
| `/lab/contend` | holdMs 0..200 | `LabController` | HTTP 400 `invalid_parameter` |
| Padding upper bound | 1,048,576 bytes | `RecommendationService` | start-up failure |

## 6. Script flags and arguments

All scripts are bash, written for macOS bash 3.2, and are started as `bash scripts/NAME.sh` from `week-01` (no execute bit
needed; the Mac commands in [02-SETUP.md](02-SETUP.md) set it anyway). None needs `sudo`.

### 6.1 `scripts/start.sh`

| Flag | Default | Valid values | Effect | Restart implication |
|---|---|---|---|---|
| `--heap SIZE` | `$BOOKNEST_HEAP` or `512m` | regex `^[0-9]{1,5}[mMgG]$`: 1 to 5 digits then `m`, `M`, `g` or `G` (`512m`, `2g`, `2048M` are valid; `2.5g`, `g` and `512` are refused) | `-Xms` and `-Xmx` both set to SIZE (fixed heap, no resizing noise) | needs a new start |
| `--gc g1\|zgc` | `g1` | `g1`, `zgc` | `g1`: `-XX:+UseG1GC`; `zgc`: `-XX:+UseZGC -XX:+ZGenerational` (Java 21 flags) | new start |
| `--lab` | off | switch | adds `--booknest.lab.enabled=true` | new start |
| `--leaky` | off | switch, requires `--lab` | adds `--booknest.cache.mode=leaky`; refused by the script without `--lab` and by `CacheConfig` as a second line of defence | new start |
| `--vthreads` | off | switch | adds `--spring.threads.virtual.enabled=true` | new start |
| `--jfr FILE` | none | path under `.run/`, letters digits `. _ / -`, no `..` | adds `-XX:StartFlightRecording=filename=FILE,settings=profile,dumponexit=true`. The file is written when the JVM exits | new start |
| `--gc-log FILE` | none | path under `.run/`, same rule | adds `-Xlog:gc*:file=FILE:time,uptime,level,tags` | new start |
| `--port N` | `$BOOKNEST_PORT` or `20101` | 1024 to 65535 | adds `--server.port=N` and is used for that one start's readiness probe. It is NOT persisted (OPEN limitation, 17 section 8 item 5): `health.sh`, `seed.sh`, `load.sh` helpers, `lib.sh` and the scenarios build `BASE_URL` from `BOOKNEST_PORT` (default 20101). To use another port consistently set `BOOKNEST_PORT` in `.env` or the shell instead | new start |
| `--seed-books N` | none (property default 10,000) | integer 0 to 200,000 (script regex allows 6 digits, rejects above 200,000) | adds `--booknest.seed.books=N` | new start |
| `-h`, `--help` | | | prints the usage block | |

Behaviour worth knowing:

- Generates a fresh random token on every start into `.run/admin-token` (mode 600, `umask 077`). The previous token becomes
  invalid. The token reaches the JVM only through the environment variable `BOOKNEST_ADMIN_TOKEN` of that one process.
- Refuses to start if `.run/booknest.pid` names a live process, or if the port already answers HTTP on `/actuator/health`.
- Appends to `.run/logs/booknest.log` (it does not truncate).
- Waits up to 90 seconds for `"status":"UP"`; on timeout prints the last 20 log lines, calls `stop.sh` and exits 1. The wait stops at once
  (about one second) when the launched JVM has already died, for example after a bad option or a port clash (FIXED in the review round,
  17 section 8 item 8); only a JVM that stays alive without becoming healthy uses the full 90 seconds.
- Builds `target/booknest.jar` once if it is missing (needs Maven and, the first time, internet) and warns when sources are
  newer than the jar.

### 6.2 Other scripts

| Script | Arguments | Defaults and limits | Files written | Exit status |
|---|---|---|---|---|
| `stop.sh` | none | SIGTERM, waits 25 s, then SIGKILL, then waits up to 5 s; only signals a process whose command line contains `booknest.jar` | removes `.run/booknest.pid` | 0 also when nothing runs (idempotent) |
| `health.sh` | none | 5 s timeout on health and cache stats, 10 s on the sample search | none | 0 when `HEALTHY`, 1 otherwise |
| `seed.sh` | `--export [DIR]`, `--import` (at least one) | DIR default `.run/seed`, relative only, characters letters digits `. _ / -`, no `..` | `books.csv`, `customers.csv`, `extra-books.csv` (100 new books) under DIR | 0, or non-zero when curl or java fails, the admin token is missing or empty, or the import answers an HTTP error status (`curl --fail-with-body` prints the error body and the script fails) |
| `test.sh` | none | unsets every `BOOKNEST_*` variable (also those loaded from `.env`), then runs `mvn test` through `_mvn.sh`, so the tests see the packaged defaults | `.run/results/test-TIMESTAMP.txt` | Maven's exit status |
| `run-scenario.sh` | `list`, `all`, or `S01-01` to `S01-10` | id must match `^S01-(0[1-9]\|10)$` | `.run/results/S01-NN-TIMESTAMP.txt` (written by the scenario) | 0 PASS, non-zero FAIL (`all` exits non-zero if any failed) |
| `load.sh` | options of the load generator (section 7.1) | `--help` prints them | none (prints key=value lines to standard output) | 0 normally, 2 for usage errors |
| `gc-compare.sh` | `--seconds` (default 20, 5..300), `--heap` (default 512m, regex `^[0-9]{1,4}[mMgG]$`: 1 to 4 digits then `m`, `M`, `g` or `G`, so `1g` is valid), `--live-mb` (default 128, 0..2048), `--threads` (default 2, 1..8) | runs G1 then generational ZGC sequentially, same flags | `.run/logs/gc-compare-g1.log`, `.run/logs/gc-compare-zgc.log`, `.run/results/gc-compare-g1.out`, `.run/results/gc-compare-zgc.out` | 0 normally |
| `lookup-bench.sh` | `--size`, `--lookups`, `--rounds` (section 7.4) | passed straight to `LookupBenchmark` | none | the Java tool's |
| `oom-drill.sh` | `--no-guard-check` | fixed `-Xms64m -Xmx64m`, dump path `.run/oom-drill`; runs `OomDrill` (256 KiB blocks) and then `OomDrill --guard` (budget: a quarter of the heap, 16 MiB at 64m) | `.run/oom-drill/java_pid*.hprof` (SENSITIVE). Output keys: `max_heap_mib`, `oom_caught`, `retained_mib`, `jvm_alive_after_oom`, `jvm_exit_status`, `heap_dump`, then the guard run's lines prefixed `guard_` (`guard_max_heap_mib`, `guard_budget_mib`, `guard_stopped`, `guard_retained_mib`, `guard_oom_caught`, `guard_jvm_exit_status`), and `drill_checks=PASS` or `FAIL` | 0 when all checks pass, 1 otherwise |
| `jfr-hotspots.sh` | `FILE.jfr` and mode `cpu` (default), `alloc`, `summary` | FILE must end in `.jfr`; the `jfr print` call uses `--stack-depth 64` | temporary `.run/results/jfr-print-PID.txt`, removed on exit. Output keys: `execution_samples=N` (cpu) or `allocation_samples=N` (alloc) | 0; 1 on bad usage |
| `thread-dump.sh` | optional `PID`, optional `--json` | PID defaults to the pid file; `--json` is allowed only for the BookNest pid recorded in `.run/booknest.pid` (any other pid with `--json` is refused, because the JVM would resolve the relative `.run/dumps/...` path in its own working directory) | `.run/dumps/threads-TIMESTAMP.txt` and, with `--json`, `.json`. Output keys: `thread_dump_file`, `blocked_threads`, `runnable_threads`, `waiting_threads` | non-zero when jcmd or the process is missing, or `--json` is used with a foreign pid |
| `reset.sh` | `--yes` (required) | refuses without it, refuses symbolic links and any path that is not exactly `<project>/.run` | deletes the `.run` folder | 0 |
| `_mvn.sh` | Maven arguments | uses `./mvnw` when present, otherwise `mvn` on `PATH` | none | Maven's |
| `lib.sh` | sourced only | defines helpers and variables, see below | `.run/results` when `result_file` is used | |

### 6.3 `lib.sh` variables and functions that behave like configuration

| Name | Value | Notes |
|---|---|---|
| `PROJECT_DIR`, `LIB_DIR`, `RUN_DIR` | absolute paths computed from the script location | `RUN_DIR` is `PROJECT_DIR/.run` |
| `BASE_URL` | `http://127.0.0.1:${BOOKNEST_PORT:-20101}` | computed once when the library loads |
| `ENV_KEYS` | the six keys of section 4.1 | the allowlist of `.env` |
| `require_java21` | fails unless `java -version` reports major 21 | never touches `JAVA_HOME` |
| `wait_ready N` | polls `/actuator/health` once per second, N seconds; returns 1 immediately when the recorded JVM is no longer alive | N is 60 by default, 90 in `start.sh` |
| `is_int` | strict: digits with an optional single leading `-` | used by the numeric assertions; `1-2`, empty and a lone `-` are rejected |
| `ensure_jar`, `ensure_classes` | build once if `target/booknest.jar` or the lab class `LoadGenerator.class` is missing | warn when sources are newer than the artefact |
| `result_file NAME` | `.run/results/NAME-YYYYMMDD-HHMMSS.txt` | NAME limited to letters, digits, `_` and `-` |
| `curl_with_token TOKEN args` | sends the header through `curl -K -` | keeps the token out of the process list |

### 6.4 Scenario scripts

Scenarios take no arguments. Their parameters are constants at the top of each script (heap sizes, user counts, request
counts). To change a scenario, copy it to a new name outside `scenarios/` instead of editing it, so the documented
expectations stay true. Fixed values:

| Scenario | Heap | Load | Other fixed values |
|---|---|---|---|
| S01-01 | 512m | 4 users, 3,000 requests, 120 s cap, timeout 10 s | phases `leaky` (lab, leaky) then `bounded` |
| S01-02 | 256m | light: 1 user, 200 requests, `/lab/allocate?kb=64&count=10`; heavy: 4 users, 400 requests, `kb=256&count=200`, timeout 20 s | GC log `.run/logs/gc-s0102.log` |
| S01-03 | 512m | `gc-compare.sh --seconds 10 --live-mb 128 --threads 2` | |
| S01-04 | 512m | 4 users, 10 s after 2 s warm-up, per engine | JFR `.run/logs/s0104.jfr`, query `q=garden+river&limit=20` |
| S01-05 | 512m | 8 users, 8 s, `/lab/contend?holdMs=150` | thread dump after 3 s |
| S01-06 | 512m | 4 users, 8 s after 1 s warm-up, `/lab/allocate?kb=128&count=100` | JFR `.run/logs/s0106.jfr` |
| S01-07 | 512m | 14 queries, sequential | 56 assertions (4 per query, including "both totals are numeric") |
| S01-08 | 64m (drill JVM) | none | dump `.run/oom-drill` |
| S01-09 | default JVM | `lookup-bench.sh` defaults 10,000 / 2,000 / 5 | |
| S01-10 | 512m | 6 import calls | fixture `scenarios/fixtures/import-mixed.csv` |

## 7. Java tool options

All tools use the strict parser `Cli`: only the listed options exist, an unknown option, a missing value or an out-of-range
number prints `error: MESSAGE` and a usage line to standard error and exits with status 2.

### 7.1 `LoadGenerator` (via `scripts/load.sh`)

| Option | Default | Range | Meaning and consequence |
|---|---|---|---|
| `--url` | required | `http` URL whose host is `127.0.0.1`, `localhost` or `[::1]`, no credentials | placeholders `{n}` (request sequence number) and `{c}` (customer id 1 to 100). Any other host is refused |
| `--mode` | `closed` | `closed`, `open` | arrival model |
| `--users` | 4 | 1..64 | closed model only: concurrent virtual users (platform threads) |
| `--rate` | 50 | 1..2,000 | open model only: arrivals per second |
| `--duration` | 10 | 1..300 | measured seconds (safety cap when `--requests` is used) |
| `--warmup` | 2 (0 when `--requests` is given) | 0..60 | seconds whose results are discarded: statuses, timeouts, connection errors and latencies of warm-up requests are not counted (only `sent` includes them) |
| `--requests` | none | 1..1,000,000 | closed model only: stop after N requests have been sent; warm-up requests count towards N |
| `--timeout-ms` | 5000 | 100..60,000 | per-request timeout; timeouts have no latency sample |
| `--max-inflight` | 256 | 1..1,024 | open model only: outstanding request cap; arrivals beyond it are dropped and counted as errors |

Output keys: `mode`, `users` or `rate_per_sec`, `warmup_s`, `sent` (every request, warm-up included), `measured_completed`,
`success_2xx`, `errors`, `dropped`, `timeouts`, `connection_errors`, `measured_seconds`, `throughput_rps`, `p50_ms`, `p95_ms`,
`p99_ms`, `max_ms`, `generator_max_lag_ms`, optional `percentiles_optimistic=true`, then one `status_CODE=count` line per observed status
(`status_timeout`, `status_connection_error` for the two synthetic ones). Every count other than `sent` covers the measured window only.
`percentiles_optimistic=true` is printed when `dropped > 0` OR `timeouts + connection_errors > 0`, because those requests have no latency
sample. Decimal numbers always use a dot (`Locale.ROOT`).

### 7.2 `GcWorkload`

| Option | Default | Range | Meaning |
|---|---|---|---|
| `--seconds` | 20 | 1..600 | run length |
| `--live-mb` | 128 | 0..2,048 | size of the retained live set (64 KiB blocks); refused above 80 percent of the maximum heap |
| `--threads` | 2 | 1..8 | allocation worker threads |

### 7.3 `OomDrill`

| Option | Default | Range | Meaning |
|---|---|---|---|
| `--guard` | off | switch | stop at a memory budget of `min(--limit-mib, a quarter of the maximum heap)` instead of throwing |
| `--limit-mib` | 4096 | 1..8,192 | safety stop so a large `-Xmx` cannot consume the host; prints `safety_cap_reached=true` |

Blocks are 256 KiB (below half of a 1 MiB G1 region, so they are not humongous). Output keys: `max_heap_mib`; default mode `oom_caught`,
`retained_mib`, `jvm_alive_after_oom=true` (or `safety_cap_reached=true`); guard mode `guard_budget_mib`, `guard_stopped=true`,
`retained_mib`, `oom_caught=false`. Run only in a JVM with a small explicit heap; `scripts/oom-drill.sh` does this.

### 7.4 `LookupBenchmark`

| Option | Default | Range | Meaning |
|---|---|---|---|
| `--size` | 10,000 | 100..2,000,000 | number of books |
| `--lookups` | 2,000 | 1..1,000,000 | lookups per round |
| `--rounds` | 5 | 1..20 | measured rounds after one discarded warm-up round |

### 7.5 `SeedCsv`

| Option | Default | Range | Meaning |
|---|---|---|---|
| `--out` | required | directory (created if missing) | output directory; only `books.csv`, `customers.csv`, `extra-books.csv` are written |
| `--books` | 10,000 | 0..200,000 | rows of `books.csv` |
| `--customers` | 100 | 0..10,000 | rows of `customers.csv` |
| `--extra` | 0 | 0..50,000 | rows of `extra-books.csv` (SKU prefix `NX-`, titles prefixed `Imported `); `seed.sh` uses 100 |

## 8. JVM flags used by the scripts

| Flag | Where | Purpose | Verify |
|---|---|---|---|
| `-Xms<HEAP> -Xmx<HEAP>` | `start.sh`, `gc-compare.sh`, `oom-drill.sh` | fixed heap, no resize noise | |
| `-XX:+UseG1GC` | `start.sh` (default), `gc-compare.sh`, `oom-drill.sh` | explicit default collector | |
| `-XX:+UseZGC -XX:+ZGenerational` | `start.sh --gc zgc`, `gc-compare.sh` | generational ZGC on Java 21 | C-04; changes in later JDKs |
| `-Xlog:gc*:file=F:time,uptime,level,tags` | `start.sh --gc-log`, `gc-compare.sh` | unified GC log | log text parsed by `grep` in S01-02 and `gc-compare.sh` (Pause lines, "Using G1", "Using Z"): verify on the Mac |
| `-XX:StartFlightRecording=filename=F,settings=profile,dumponexit=true` | `start.sh --jfr` | profile settings, written on exit | C-05, C-20 |
| `-XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill` | `oom-drill.sh` | heap dump when the OutOfMemoryError is thrown, even if the program catches it | C-17 |
| `-jar target/booknest.jar` | `start.sh` | Spring Boot executable jar (`finalName` `booknest`) | |

Not set anywhere (so JVM ergonomics apply, ESTIMATE): `-XX:MaxMetaspaceSize`, `-Xss`, `-XX:+AlwaysPreTouch`,
`-XX:MaxGCPauseMillis`, `-XX:ActiveProcessorCount`, `-XX:+ExitOnOutOfMemoryError`.

## 9. Files and directories

| Path (relative to `week-01`) | Created by | Content | Sensitive | Removed by |
|---|---|---|---|---|
| `.env` | you (`cp env.example .env`) | the six script keys | no secrets by design | you; ignored by Git |
| `target/` | Maven | classes, `booknest.jar` | no | `bash scripts/_mvn.sh clean` or delete |
| `.run/` | scripts | everything below | treat as sensitive | `bash scripts/reset.sh --yes` |
| `.run/booknest.pid` | `start.sh` | pid of the service | no | `stop.sh` |
| `.run/admin-token` | `start.sh` | per-run random token, mode 600 | YES | `reset.sh --yes` (not removed by `stop.sh`) |
| `.run/logs/booknest.log` | `start.sh` | standard output and error of the service, appended | may contain request data | `reset.sh --yes` |
| `.run/logs/*.log`, `.run/logs/*.jfr` | start flags | GC logs, flight recordings | JFR may contain the process environment including the token | `reset.sh --yes` |
| `.run/results/` | scripts | test and scenario transcripts, workload outputs | low | `reset.sh --yes` |
| `.run/dumps/` | `thread-dump.sh` | thread dumps | internal data | `reset.sh --yes` |
| `.run/oom-drill/*.hprof` | `oom-drill.sh` | heap dump | YES | `rm -f .run/oom-drill/*.hprof` or `reset.sh --yes` |
| `.run/seed/` | `seed.sh` | exported CSV files | no | `reset.sh --yes` |

`.gitignore` excludes `target/`, `.run/`, `.env`, `*.hprof`, `*.jfr`, `*.log` and IDE folders. `.gitattributes` forces LF line
endings for scripts and sources so they run on macOS even when checked out on Windows.

## 10. Ports

| Port | Used by | Rule | Notes |
|---|---|---|---|
| 20101 | BookNest HTTP API and actuator, bound to 127.0.0.1 | `20000 + week x 100 + 1` | the only listening port of Week 01. JFR, GC logs and `jcmd` use no network port (attach is local) |
| random | `@SpringBootTest` servers | assigned by the operating system | loopback only, released when the test JVM exits |

Port conflicts. `start.sh` refuses to start when something already answers HTTP on the port. A non-HTTP listener on 20101
is not detected up front and the service fails to bind (look for "Port 20101 was already in use" in `.run/logs/booknest.log`).
The JVM is then expected to exit (PREDICTED), and `wait_ready` notices the dead JVM within about a second and `start.sh` exits 1 with the
log tail, instead of waiting the full 90 seconds as it did before the review round (17 section 8 item 8). Diagnose with:

```bash
lsof -nP -iTCP:20101 -sTCP:LISTEN
```

Fix by stopping the other program (only if you started it), or choose another port for every script in the current shell:

```bash
export BOOKNEST_PORT=20111
```

To make the choice permanent, edit the single `BOOKNEST_PORT=` line of `.env` (copied from `env.example`). Do not append a second
line: `lib.sh` exports the first occurrence of a key and skips later ones, because a variable that is already set wins.

## 11. Secrets

| Secret | Generated | Stored | Transported | Lifetime |
|---|---|---|---|---|
| Admin token (48 hex characters, 24 random bytes) | `openssl rand -hex 24`, or `od -An -N24 -tx1 /dev/urandom` when openssl is missing, on every `start.sh` | `.run/admin-token`, mode 600, directory created under `umask 077` | to the JVM through the environment variable `BOOKNEST_ADMIN_TOKEN`; to curl through standard input (`curl -K -`) | until the next start; the file persists after `stop.sh` until `reset.sh --yes` |

Rules, in order of importance:

1. The token never appears in a command line, a script, a document, a log line or a test (tests use the fake literal
   `test-token-not-a-secret`). Do not paste the token file content into a shell command.
2. The environment of the JVM contains the token. JFR recordings and heap dumps can contain the environment: delete them
   after use and never share them. Check C-13 verifies exposure through `ps eww` and JFR environment events.
3. Do not export `BOOKNEST_ADMIN_TOKEN` in your shell profile: it would configure the test JVMs and change what
   `SecureDefaultsApiTest` expects (section 13.3).
4. `.run/` is ignored by Git; do not remove that rule.
5. This is local-mode secret handling, not production secret management ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md),
   [12-SECURITY.md](12-SECURITY.md)).

## 12. Resource profiles and tuning consequences

Figures are ESTIMATE (derived from object sizes of a 64-bit HotSpot with compressed oops; not measured).

### 12.1 Memory model of the service

| Component | Size driver | Estimate at 10,000 books | Estimate at 200,000 books |
|---|---|---|---|
| Books (records, strings) | about 250 bytes per book | about 2.5 MB | about 50 MB |
| Id map and SKU set (boxed keys, 2N capacity) | about 100 bytes per book | about 1 MB | about 20 MB |
| Inverted index (token map plus int arrays) | about 7 postings per book, 4 bytes each, plus map entries | about 1 to 3 MB | about 25 to 60 MB |
| One snapshot in total | | about 5 to 8 MB | about 100 to 130 MB |
| During an import | old and new snapshot coexist plus the parse result and the body | about 2x the snapshot plus 2 to 3 x the body size | about 2x the snapshot: a 512 MiB heap becomes tight, use `--heap 1g` |
| Bounded cache at the default | `max-entries x padding` | about 31.4 MiB | same |
| Leaky cache | distinct sessions x padding | 187.5 MiB after 3,000 sessions | same |
| Tomcat and Spring baseline | | about 100 to 150 MB resident after start-up | same |

### 12.2 Profiles

| Profile | Command (working directory `week-01`) | Intended use | Expected effect |
|---|---|---|---|
| Default | `bash scripts/start.sh` | everyday work, S01-07, S01-10 | 512m G1, loopback, bounded cache, admin token generated, lab off |
| Lab | `bash scripts/start.sh --lab` | S01-02, S01-04, S01-05, S01-06, S01-07 | adds `/lab/*` and `engine=` |
| Leaky baseline | `bash scripts/start.sh --lab --leaky` | S01-01 | unbounded cache; stop after the experiment |
| Small heap | `bash scripts/start.sh --heap 256m --lab` | S01-02, pressure experiments | more frequent collections; the leaky cache dies sooner (about 3,000 sessions still fit: 187.5 MiB) |
| Large catalogue | `bash scripts/start.sh --heap 1g --seed-books 100000` | observe import and search at scale | linear engine about 10x slower per query than at 10,000 books (ESTIMATE, linear in N); import time grows linearly |
| ZGC | `bash scripts/start.sh --gc zgc --gc-log .run/logs/zgc.log` | S01-03 service variant | very short pauses, some extra CPU; verify with the log |
| Virtual threads | `bash scripts/start.sh --vthreads --lab` | platform vs virtual comparison ([18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)) | no CPU gain; `/lab/contend` may pin carriers on Java 21 |
| Profiling | `bash scripts/start.sh --lab --jfr .run/logs/run.jfr` | S01-04, S01-06 | `profile` settings, a few percent overhead (ESTIMATE); written when the JVM exits |
| Minimal laptop | `bash scripts/start.sh --heap 256m --seed-books 2000` | low-memory machine | scenarios S01-10 (10,000 to 10,004) will fail their size assertions |

Tuning consequences in one table:

| Knob | Raising it | Lowering it | Trap |
|---|---|---|---|
| `-Xmx` | fewer collections, longer worst pause for G1 full collections, leaky cache survives longer | more collections, earlier OutOfMemoryError | an unbounded cache just moves the failure later |
| `max-entries` | higher hit ratio, more heap | more evictions, lower hit ratio | with many distinct sessions the hit ratio is near zero whatever the size |
| `padding-bytes` | leak visible sooner, GC cost of cache entries rises | leak invisible in the histogram | not a production knob; it simulates real payload size |
| `server.tomcat.threads.max` | more concurrent requests, more contention on shared locks | queueing becomes visible | CPU-bound work does not speed up beyond the core count |
| `--users` (closed) | more concurrency | less | closed model hides overload |
| `--rate` (open) | more offered load | less | a laptop saturates the generator first: watch `generator_max_lag_ms` |
| `--max-inflight` | tolerates longer stalls before dropping | drops sooner | dropped arrivals have no latency sample |
| `--seed-books` | linear engine cost and memory rise linearly | less | scenario assertions assume 10,000 |

Port, memory and disk budgets for the whole programme are in
[../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 4. Week 01 needs: service heap
512 MiB plus JVM overhead, scenario S01-03 runs two JVMs one after the other (not together), S01-08 needs about 200 MiB of
free disk for the heap dump (the scenario header says so; a 64 MiB heap dump is expected to be far smaller, ESTIMATE).

## 13. Invalid values and what happens

### 13.1 Start-up validation

| Mistake | Where detected | Visible result |
|---|---|---|
| `booknest.seed.books` outside 0..200,000 | `CatalogStore` constructor | context fails: `IllegalArgumentException: booknest.seed.books must be 0..200000`; the JVM exits, so `start.sh` is expected to report failure within about a second and print the log tail (a JVM that stayed alive would still be waited on for 90 s) |
| `booknest.seed.customers` outside 0..10,000 | `CatalogStore` constructor | same pattern |
| `booknest.cache.mode` not `bounded` or `leaky` | `CacheConfig` | `IllegalStateException: booknest.cache.mode must be bounded or leaky, was: X` |
| `leaky` without lab mode | `CacheConfig` (and `start.sh` before it) | `IllegalStateException: booknest.cache.mode=leaky is a lab-only flawed baseline; also set booknest.lab.enabled=true` |
| `booknest.cache.max-entries` below 1 (bounded) | `BoundedRecommendationCache` constructor | `IllegalArgumentException: maxEntries must be at least 1` |
| `booknest.cache.padding-bytes` outside 0..1,048,576 | `RecommendationService` constructor | `IllegalArgumentException: booknest.cache.padding-bytes must be 0..1048576` |
| non-numeric value for an integer key | Spring type conversion | context fails with a conversion error naming the key |
| `--heap 5g` larger than physical memory | JVM | the JVM may start (virtual memory) and swap; `start.sh` does not check |
| Java other than 21 | `require_java21` | `ERROR: Java 21 is required but found major version N` |

### 13.2 Run-time validation

Request parameters are validated per request and answered with `{"status":400,"error":"invalid_parameter","message":"TEXT"}`
(see [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section 10 for the full status table). Framework-level problems
(unparsable numbers, missing required parameters, unknown paths, wrong methods) answer with `"error":"request_error"` and
the standard reason phrase.

### 13.3 Ambient-environment sensitivity of the tests

The tests start their own Spring contexts, and Spring reads the operating-system environment (rank 3 in section 2). These
exported variables therefore change test outcomes (PREDICTED from reading the code, not run):

| Exported variable | Test affected | Predicted outcome |
|---|---|---|
| `BOOKNEST_ADMIN_TOKEN` (any value) | `SecureDefaultsApiTest.adminEndpointsAreDisabledWhenNoTokenIsConfigured` and `adminEndpointsStayClosedEvenWhenATokenIsPresented` | fail: admin answers 401 instead of 503 |
| `BOOKNEST_LAB_ENABLED=true` | `SecureDefaultsApiTest.labEndpointsDoNotExistByDefault`, `theEngineOverrideIsRefusedWithoutLabMode` | fail |
| `BOOKNEST_CACHE_MAX_ENTRIES` other than 500 | `BookNestApiTest.cacheStatisticsShowTheBoundedCache` | fail: `"maxEntries":500` expected |
| `BOOKNEST_CACHE_MODE=leaky` | `BookNestApiTest.cacheStatisticsShowTheBoundedCache` | fail |
| `SERVER_ADDRESS` other than 127.0.0.1 | `SecureDefaultsApiTest.theServerIsBoundToTheLoopbackAddress` | fail |

`scripts/test.sh` goes through `lib.sh`, so values placed in `.env` for the six allowed keys are loaded and exported; since the review
round it then UNSETS every `BOOKNEST_*` variable (loaded from `.env` or exported by you) before it starts Maven, so the rows above that
use a `BOOKNEST_*` variable cannot affect a `bash scripts/test.sh` run (FIXED, static, 17 section 8 item 6). It does not clear other
variables such as `SERVER_ADDRESS`. A direct `mvn test`, a `./mvnw test` or an IDE run is NOT protected: run those from a shell where
none of these variables is set.

## 14. Quick recipes

Start with a smaller heap and a GC log, then stop:

```bash
bash scripts/start.sh --heap 256m --gc-log .run/logs/small.log
bash scripts/stop.sh
```

Switch the current shell to another port for every script:

```bash
export BOOKNEST_PORT=20111
```

For a permanent change create `.env` once with `cp env.example .env` and edit the single line `BOOKNEST_PORT=20101` to a free
port such as `BOOKNEST_PORT=20111`.

Run the service with virtual threads and lab endpoints for a comparison run:

```bash
bash scripts/start.sh --vthreads --lab
```

Check which effective values the running service uses (no secrets are shown by the exposed endpoints):

```bash
curl -sS http://127.0.0.1:20101/cache/stats
curl -sS http://127.0.0.1:20101/actuator/health
```

Related documents: [02-SETUP.md](02-SETUP.md) for installation, [08-RUNBOOK.md](08-RUNBOOK.md) for operation,
[12-SECURITY.md](12-SECURITY.md) for the reasons behind the defaults, [10-TESTING.md](10-TESTING.md) for the tests that assert
them, [../README.md](../README.md) for the quick start.
