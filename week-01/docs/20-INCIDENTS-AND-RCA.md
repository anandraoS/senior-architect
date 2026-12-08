# 20 - Incidents and RCA

Status: GENERATED / NOT EXECUTED. The runbooks are derived from the code and the scenario scripts; the postmortems are
FICTIONAL and ILLUSTRATIVE (invented people, dates, durations and amounts, written to practise the format). No incident described here
happened, and no number is a measurement. Commands that depend on macOS, JDK output or Spring Boot 4 behaviour are marked "verify on the
Mac" with a check id from [17-VERIFICATION.md](17-VERIFICATION.md) section 4. Defects are cited as "17 section 8 item N".

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (the reproducible versions of these incidents), [08-RUNBOOK.md](08-RUNBOOK.md) (operations),
[11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (incident communication),
[19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

BookNest is a single-process lab. "Production" here means "the lab pretending to be a service". The runbooks are written so that each
step also works on a real JVM service.

## 1. Observability inventory (what a responder actually has)

| Signal | How to get it | Notes |
|---|---|---|
| Health | `GET /actuator/health` (`{"status":"UP"}`), `bash scripts/health.sh` | liveness-like only; no dependency checks (there are none); `show-details=never` |
| Metrics | `GET /actuator/metrics`, `GET /actuator/metrics/<name>`; names UNVERIFIED on Boot 4 (C-10): `jvm.memory.used`, `jvm.gc.pause`, `jvm.gc.memory.allocated`, `jvm.threads.live`, `http.server.requests`, `process.cpu.usage` | pull only; no Prometheus endpoint, no dashboards in Week 01 |
| Application statistics | `GET /cache/stats`: `mode`, `hits`, `misses`, `evictions`, `size`, `maxEntries` | the one business-level gauge; evidence for the leak and the bound |
| Application log | `.run/logs/booknest.log` | startup lines, one line per admin import (`bytes=` and report) and cache clear, stack traces for unexpected errors; no access log, no request ids |
| GC log | `scripts/start.sh --gc-log .run/logs/FILE.log` (`-Xlog:gc*`) | enable before the incident; cannot be recovered afterwards |
| Thread dump | `bash scripts/thread-dump.sh [PID] [--json]` -> `.run/dumps/` | take three, 5-10 s apart; `--json` (also lists virtual threads) is accepted only for the BookNest pid from `.run/booknest.pid`, any other PID with `--json` is refused (17 section 8 item 31, FIXED static, not executed) |
| JFR | `scripts/start.sh --jfr .run/logs/FILE.jfr`, summary and hotspots through `scripts/jfr-hotspots.sh`; or `jcmd PID JFR.start` / `JFR.dump` on a running JVM | recordings contain the environment, including the admin token (C-13); protect them |
| Class histogram | `jcmd PID GC.class_histogram` | cheap view of retention; triggers a full GC when it counts live objects only |
| Heap dump | `jcmd PID GC.heap_dump FILE` or `-XX:+HeapDumpOnOutOfMemoryError` | large and sensitive; not exposed over HTTP |
| Traces | none | single process; no tracing library; state this gap in any real postmortem |
| Alerts | none | section 7 defines illustrative alert rules |
| Load evidence | `scripts/load.sh` output (`errors`, `timeouts`, `status_*`, percentiles) | the generator is a probe, not a monitor; all counts except `sent` cover the measured window (after warm-up); read `percentiles_optimistic=true` as "some requests have no latency sample" (dropped, timed out or connection errors) |

Responder preparation: `PID="$(sed -n '1p' .run/booknest.pid)"`; know the working directory (`week-01`); do not paste the token anywhere;
treat everything under `.run/` as sensitive.

## 2. Universal triage

```mermaid
flowchart TD
    A["Alert or complaint: BookNest is slow, failing or gone"] --> B{"Does GET /actuator/health answer with UP?"}
    B -- "No answer or connection refused" --> C{"Is the process alive? (scripts/health.sh, ps for the pid)"}
    C -- "Process gone" --> D["Read the last lines of .run/logs/booknest.log: OutOfMemoryError? port in use? bad property? Go to RB-08 or RB-11"]
    C -- "Process alive, no answer" --> E["Take 3 thread dumps (RB-05): pool exhausted or all threads blocked?"]
    B -- "UP" --> F{"What is the symptom?"}
    F -- "Slow, CPU high" --> G["RB-04: CPU hotspot. JFR CPU samples, then algorithm"]
    F -- "Slow, CPU low, many BLOCKED threads" --> H["RB-05: lock contention. Thread dumps"]
    F -- "Slow with frequent GC pauses" --> I{"Heap after GC rising?"}
    I -- "Yes" --> J["RB-01: memory retention. /cache/stats, histogram"]
    I -- "No, allocation heavy" --> K["RB-02 and RB-06: allocation pressure. GC log, JFR allocation"]
    F -- "Wrong or missing results" --> L["RB-07: equivalence. Compare engines; check catalogue version"]
    F -- "Import problem" --> M["RB-10: import failures and access control"]
    F -- "4xx or 5xx on specific routes" --> N["Read the status and error code in the body: invalid_parameter, unauthorized, admin_disabled, payload_too_large, unsupported_media_type, invalid_csv, internal_error"]
```

Error codes returned by the API (the single `ApiError` shape `{"status":N,"error":"code","message":"text"}`): `invalid_parameter` (400),
`invalid_csv` (400), `unauthorized` (401), `book_not_found` and `customer_not_found` (404), `unsupported_media_type` (415),
`payload_too_large` (413), `admin_disabled` (503), `interrupted` (503), `internal_error` (500), and `request_error` (framework problems such as 404 for an
unknown path or 405).

First five minutes, always:

1. Record the time, the symptom and who is on the incident. Open a notes file outside `.run/` (no secrets).
2. `bash scripts/health.sh`; `curl -s http://127.0.0.1:20101/cache/stats`.
3. `top -pid "$PID" -l 2 -stats pid,cpu,mem,threads | tail -n 2` (macOS) for CPU, memory and thread count.
4. One thread dump and one GC check (`jcmd "$PID" GC.heap_info`, or the metric `jvm.memory.used`).
5. Decide: mitigate now (restart is acceptable in a stateless lab, the catalogue returns to the fixture) or keep the process alive for evidence.
   If evidence is needed, capture dumps and a JFR snapshot (`jcmd "$PID" JFR.dump filename=.run/logs/incident.jfr`) before restarting.

## 3. Runbooks

Each runbook: detection signals, diagnosis, mitigation, recovery, permanent remediation, prevention, and how to rehearse it with the
scenario. Predicted values are PREDICTED, from [09-SCENARIOS.md](09-SCENARIOS.md).

### RB-01 Memory retention and unbounded cache growth (S01-01)

Detection signals:

- heap after GC trending up over hours (`jvm.memory.used` after a GC), GC pause time rising, eventually `OutOfMemoryError` in `.run/logs/booknest.log`;
- `GET /cache/stats` shows `"mode":"leaky"` or `size` stuck at `maxEntries` with `evictions` growing fast (bounded) or `size` growing without bound (leaky);
- recommendation latency rising with cache size is NOT expected (hash lookups); rising GC cost is.

```mermaid
flowchart TD
    A["Heap after GC rising"] --> B["curl /cache/stats"]
    B --> C{"size close to number of distinct sessions and evictions = 0?"}
    C -- "Yes (mode leaky)" --> D["Cause: unbounded cache keyed by client value. Restart without --leaky; confirm mode bounded"]
    C -- "No" --> E["jcmd PID GC.class_histogram | head -n 20"]
    E --> F{"byte[] and CachedRecommendation counts match cache size?"}
    F -- "Yes" --> G["Cache retention: check padding-bytes and max-entries, import volume, key cardinality"]
    F -- "No" --> H["Another retainer: heap dump (sensitive) and dominator analysis"]
```

Diagnosis commands:

```bash
curl -s http://127.0.0.1:20101/cache/stats
jcmd "$PID" GC.run
curl -s 'http://127.0.0.1:20101/actuator/metrics/jvm.memory.used?tag=area:heap'
jcmd "$PID" GC.class_histogram | head -n 20
```

Mitigation: restart in bounded mode (`bash scripts/stop.sh`; `bash scripts/start.sh`); the lab cache is empty after a restart. Without a restart:
`POST /admin/cache/clear` (token) empties the cache and resets counters, which buys time but does not remove the cause.
Recovery: confirm `/cache/stats` shows `"mode":"bounded"`, `size` at most 500, heap after GC flat under load.
Permanent remediation: bound by entries and bytes (ADR-006), remove client-controlled values from the key, add a TTL, add a metric for heap after GC and alert on its trend.
Prevention: a unit test per cache that asserts the bound under unique keys (exists: `RecommendationCacheTest`, `RecommendationServiceTest`); review every new cache for key cardinality.
Rehearse: `bash scripts/run-scenario.sh S01-01`. Residual: with the bounded cache a client can still force a recompute per request (17 section 8 item 12).

### RB-02 GC pressure from a high allocation rate (S01-02)

Detection signals: GC log shows frequent `Pause Young`; `jvm.gc.pause` count rising quickly; CPU high with low useful throughput; heap after GC stays low
(this distinguishes churn from retention).

Diagnosis:

```bash
grep -Ec 'Pause Young.*[0-9]ms *$' .run/logs/FILE.log          # needs --gc-log from the start
grep 'Pause Young' .run/logs/FILE.log | tail -n 5
jcmd "$PID" JFR.start name=alloc settings=profile duration=30s filename=.run/logs/alloc.jfr
bash scripts/jfr-hotspots.sh .run/logs/alloc.jfr alloc
```

Decision table:

| Observation | Meaning | Action |
|---|---|---|
| many young pauses, low heap after GC, allocation samples point at one site | allocation churn | fix the allocation site (reuse, stream, smaller) |
| young pauses plus premature promotion and mixed or full collections | heap or young generation too small, or live set growing | size the heap, check RB-01 |
| `Humongous` allocations in the GC log | objects of half a region or more (the S01-08 drill uses 256 KiB blocks precisely to stay below half of a 1 MiB region) | allocate smaller chunks or tune the region size |

Mitigation: reduce the offending request (shed it, cap sizes: the lab endpoint caps are an example), or add heap as a short-term measure.
Recovery: pause count per second returns to the baseline. Permanent remediation: fix the allocation site first; only then consider the collector (RB-03).
Rehearse: `bash scripts/run-scenario.sh S01-02`.

### RB-03 Collector choice and pause-sensitive latency (S01-03)

Detection signals: p99 spikes that line up with GC pauses; a latency SLO breached while CPU is not saturated.
Diagnosis: GC log pause lengths against the latency budget; JFR `jdk.GarbageCollection`; compare `--gc g1` with `--gc zgc` under the same load (E-05 in
[11-PERFORMANCE.md](11-PERFORMANCE.md)). Mitigation: restart with the other collector only if the experiment shows a gain at your live-set size; keep the change reversible (JVM flags in version control).
Recovery and prevention: repeat the comparison after every JDK upgrade; record the decision in an ADR (ADR-007). No collector is universally better; ZGC trades CPU and memory overhead for shorter pauses.
Rehearse: `bash scripts/run-scenario.sh S01-03`.

### RB-04 CPU hotspot: slow search (S01-04)

Detection signals: process CPU near `cores x 100` percent while throughput is flat; search latency high, other routes also slowing down; no BLOCKED threads.

```mermaid
flowchart TD
    A["Search latency high, CPU high"] --> B["JFR: jcmd PID JFR.start duration=30s filename=.run/logs/cpu.jfr settings=profile"]
    B --> C["jfr print --stack-depth 64 --events jdk.ExecutionSample FILE | head"]
    C --> D{"Top application frame?"}
    D -- "LinearBookSearch.search or Tokens.of" --> E["Linear engine in use: confirm engine in response ('engine' field) and lab mode; production must use indexed"]
    D -- "IndexedBookSearch / SearchOrdering.page with empty or very common query" --> F["Sort of a large match set: see 17 section 8 item 11; cap or cache"]
    D -- "GC or JIT frames" --> G["RB-02 allocation pressure or JIT warm-up"]
    D -- "framework or JSON" --> H["Serialisation or HTTP overhead: reduce response size, check limit"]
```

Diagnosis commands:

```bash
curl -s 'http://127.0.0.1:20101/books?q=garden&limit=1' | head -c 200         # check "engine":"indexed"
jcmd "$PID" JFR.start name=cpu settings=profile duration=30s filename=.run/logs/cpu.jfr
jcmd "$PID" JFR.check
bash scripts/jfr-hotspots.sh .run/logs/cpu.jfr cpu
jfr print --stack-depth 64 --events jdk.ExecutionSample .run/logs/cpu.jfr | head -n 60
```

(`jfr-hotspots.sh` now passes `--stack-depth 64` itself, because `jfr print` truncates stacks to 5 frames by default and would hide the application frame: 17 section 8 item 1, FIXED static, not executed; the manual command above is the cross-check.)
Mitigation: ensure the indexed engine serves traffic (it always does unless lab mode and `engine=linear` are used); throttle expensive queries at the edge.
Recovery: CPU falls and throughput recovers under the same offered load. Permanent remediation: fix the algorithm before scaling out (ADR-005), keep the equivalence
tests. Prevention: continuous low-overhead profiling and a throughput regression gate on the search path. Rehearse: `bash scripts/run-scenario.sh S01-04`.

### RB-05 Lock contention: threads BLOCKED (S01-05)

Detection signals: latency rises while CPU stays low; throughput plateaus at a constant; `jvm.threads.live` normal but many threads in `BLOCKED`.

Diagnosis:

```bash
bash scripts/thread-dump.sh "$PID"; sleep 5; bash scripts/thread-dump.sh "$PID"; sleep 5; bash scripts/thread-dump.sh "$PID"
grep -B1 -A 8 'java.lang.Thread.State: BLOCKED' .run/dumps/threads-*.txt | head -n 60
grep 'waiting to lock' .run/dumps/threads-*.txt | sort | uniq -c | sort -rn | head
```

Read a dump: find the monitor address in the line "waiting to lock <address>", then search for "locked <address>" with the same address to find the owner thread and its stack. If the owner is in
`Thread.sleep`, I/O or a remote call, the critical section blocks while holding the lock (the S01-05 pattern). If the owner differs between dumps the lock is hot but
moving; if it is the same thread in all three, the owner is stuck or slow.

| Observation | Hypothesis | Next step |
|---|---|---|
| same owner in all dumps, owner in sleep or I/O | slow critical section | shorten the section, never block while holding a lock |
| many different owners, short critical sections | high contention on a hot lock | stripe the lock or use a concurrent structure |
| no BLOCKED, threads WAITING on a queue | pool exhaustion or downstream wait | check pool size and downstream latency |
| all pool threads RUNNABLE in compute | CPU saturation | RB-04 |

Mitigation: restart if the owner is stuck; lower the concurrency of the offending call (admission control). Recovery: BLOCKED count returns to near 0 and throughput rises.
Permanent remediation: remove blocking inside synchronized sections, add timeouts to lock acquisition (`tryLock`), and measure contention with JFR `jdk.JavaMonitorEnter`.
Note: virtual threads do not remove this contention and can pin a carrier while blocked in a `synchronized` block on Java 21. Rehearse: `bash scripts/run-scenario.sh S01-05`.

### RB-06 "Who is allocating?" with JFR (S01-06)

Detection: RB-02 shows churn but not the source. Diagnosis: take a 30-60 s recording with `profile` settings during the problem, then
`bash scripts/jfr-hotspots.sh FILE.jfr alloc` and `jfr print --stack-depth 64 --events jdk.ObjectAllocationSample FILE.jfr | head -n 80`; group by allocated class and top frame.
Mitigation: none by itself (diagnosis only). Remediation: remove or shrink the hot allocation site, re-record and compare the weight of the site.
Security: the recording contains the environment (including the token): store it protected, review before sharing, delete after use (C-13).
Rehearse: `bash scripts/run-scenario.sh S01-06`.

### RB-07 Search results differ between engines or after a change (S01-07)

Detection: S01-07 failure, a customer reports different results for the same query, or shadow comparison mismatch (not implemented in the lab).
Diagnosis: run the failing query against both engines with `engine=linear` and `engine=indexed` (lab mode); diff the bodies after normalising the engine name; compare
`catalogVersion` (an import between the calls changes results legitimately).

```bash
curl -s 'http://127.0.0.1:20101/books?q=QUERY&engine=linear'  | sed 's/"engine":"linear"/"engine":"X"/'  > .run/results/a.json
curl -s 'http://127.0.0.1:20101/books?q=QUERY&engine=indexed' | sed 's/"engine":"indexed"/"engine":"X"/' > .run/results/b.json
diff .run/results/a.json .run/results/b.json && echo IDENTICAL
```

Decision: different `total` means a tokenizer or matching divergence (`Tokens`, `CatalogSnapshot` index build, `IndexedBookSearch.intersect`); same ids but different order means the ordering
or the tie-break (`SearchOrdering`); a different page boundary means paging. Mitigation: route traffic to the reference engine until fixed (in a real system, a feature flag).
Permanent remediation: one shared tokenizer and one shared ordering rule (ADR-005), plus a property-based equivalence test (P-09). Rehearse: `bash scripts/run-scenario.sh S01-07`.

### RB-08 OutOfMemoryError (S01-08)

Detection signals: `java.lang.OutOfMemoryError: Java heap space` in the log; requests failing with 500 `internal_error` or the process gone; back-to-back full collections
before the failure.

```mermaid
flowchart TD
    A["OutOfMemoryError in the log, or process gone"] --> B{"Process still alive?"}
    B -- "Yes, degraded" --> C["Capture evidence now: thread dump, class histogram, GC log tail. Heap dump only if disk and handling allow"]
    B -- "No" --> D["Was a heap dump written (HeapDumpPath)? Protect it: it contains everything on the heap"]
    C --> E["Restart: bash scripts/stop.sh; bash scripts/start.sh"]
    D --> E
    E --> F{"Cause?"}
    F -- "Retention growing over time" --> G["RB-01"]
    F -- "One huge allocation or burst" --> H["Cap request sizes; check the 5 MiB import cap and concurrent imports"]
    F -- "Heap simply too small" --> I["Size the heap from the live set after GC plus headroom"]
```

Diagnosis (heap dump analysis needs a heap analyser on the Mac, for example the dominator tree view; installing one is outside this lab): histogram first
(`jcmd "$PID" GC.class_histogram | head -n 20`), then the dump. Mitigation: restart; in production `-XX:+ExitOnOutOfMemoryError` so a supervisor restarts the process
instead of leaving a half-alive JVM. Recovery: heap after GC stable. Permanent remediation: budget memory before allocating (the `--guard` pattern), bound caches and queues, cap request sizes.
Data handling: delete the dump after analysis: `rm -f .run/oom-drill/*.hprof` (lab) or the equivalent protected location (production).
Rehearse: `bash scripts/run-scenario.sh S01-08`. The drill retains 256 KiB blocks (not humongous) in a 64 MiB heap until the error is thrown, catches it and prints `oom_caught=true`, `retained_mib` and `jvm_alive_after_oom=true` (a caught OutOfMemoryError does not by itself kill the JVM, which is exactly the half-alive risk); the `--guard` run budgets `min(limit, quarter of the max heap)` and prints `guard_budget_mib`, `guard_stopped=true`, `oom_caught=false`. The earlier predicted guard failure (1 MiB humongous blocks, half-heap budget) is fixed in the code: 17 section 8 item 2, FIXED static, not executed; the S01-08 band 10..63 MiB is still a prediction (C-12).

### RB-09 Wrong data-structure choice: slow key lookups (S01-09)

Detection: JFR CPU samples dominated by `ArrayList.indexOf`, `String.equals` or a hand-written scan loop; latency grows with the data size N (linear growth).
Diagnosis: profile (RB-04), then confirm the access pattern: lookups by key versus iteration versus positional access. Remediation: index by key (`HashMap`) for key lookups, keep a list where
order or position matters; measure with JMH before and after (ADR-009). Production lesson: the cost multiplies with request rate and N; re-test when N grows by 10x.
Rehearse: `bash scripts/run-scenario.sh S01-09` (and the small-N counter-example in [09-SCENARIOS.md](09-SCENARIOS.md) section 10).

### RB-10 Import failures and access control (S01-10)

Detection: administrators report "import did nothing", "400", "401", "415", "413" or "503"; catalogue size or version not changing.

| Status or symptom | Meaning | Action |
|---|---|---|
| 503 `admin_disabled` | no admin token configured in this process | start through `scripts/start.sh` (generates a token) or configure `booknest.admin.token` |
| 401 `unauthorized` | token missing or wrong | read the current token from `.run/admin-token`; a new token is generated on every restart |
| 415 `unsupported_media_type` | `Content-Type` is not `text/csv` | send `-H 'Content-Type: text/csv'` |
| 413 `payload_too_large` | body above 5 MiB | split the file |
| 400 `invalid_csv`, message `header must be exactly: sku,title,author,genre,year,priceMinor,ratingTenths` | wrong header | use `sku,title,author,genre,year,priceMinor,ratingTenths` |
| 400, message `too many rows, maximum is 50000` or `catalogue limit of 200000 books would be exceeded` | row or catalogue limit | split the file; capacity is a design limit |
| 400, message `unterminated quoted field` | a quote was opened and never closed | fix the CSV |
| 200 with `accepted=0` | every row rejected: duplicates (re-sent file) or invalid | read `errors` (first ten, with record numbers); `totalBooks` unchanged and the version unchanged |
| 200 with `rejected` above 0 | some rows rejected | fix those rows and re-send only them (duplicates are rejected harmlessly) |
| recommendations look stale after an import | they should not: the catalogue version is part of the key | check `catalogVersion` in the response |

Diagnosis commands:

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -X POST http://127.0.0.1:20101/admin/import -H 'Content-Type: text/csv' --data-binary @FILE.csv
grep 'admin import' .run/logs/booknest.log | tail -n 5
curl -s 'http://127.0.0.1:20101/books/10001'
```

Mitigation for a bad import already applied: there is no delete endpoint; restart the process (the catalogue returns to the seed fixture; imports are lost by design, ADR-003).
Permanent remediation (production): staging area and atomic swap, audit trail, authentication with identities. Rehearse: `bash scripts/run-scenario.sh S01-10`.

### RB-11 Start-up and environment failures (not a scenario, found by reading)

| Symptom | Likely cause | Action |
|---|---|---|
| `Java 21 is required but found major version N` | wrong JDK on `PATH` | select JDK 21 for the shell (do not edit `JAVA_HOME` globally; see [02-SETUP.md](02-SETUP.md)) |
| `port 20101 already answers HTTP` | another process, or a previous instance | `bash scripts/stop.sh`; or `lsof -nP -iTCP:20101 -sTCP:LISTEN` |
| `start.sh` fails quickly and prints the last log lines | the JVM died early or could not bind: `wait_ready` checks the pid on every iteration and gives up at once (17 section 8 item 8, FIXED static, not executed); a non-HTTP listener on the port is still not detected | read `.run/logs/booknest.log`; check the property error (bad cache mode, seed range) |
| `start.sh` waits the full 90 s | the JVM is alive but never became healthy (slow start, health not UP) | read `.run/logs/booknest.log`; `curl -s http://127.0.0.1:20101/actuator/health` |
| `--heap must look like 512m or 2g` / `--heap must look like 512m or 1g` | `start.sh --heap` accepts 1-5 digits plus `m` or `g`; `gc-compare.sh --heap` 1-4 digits plus `m` or `g` | correct the value (17 section 8 item 33) |
| `seed.sh --import` exits non-zero with a 401, 400 or 415 body | `curl --fail-with-body`; the token file is empty or stale, or the app was restarted | restart with `start.sh` and retry; never paste the token (17 section 8 item 34) |
| an import returns 400 `body is not valid UTF-8` | the CSV is not UTF-8 (a spreadsheet exported in a legacy encoding) | re-export as UTF-8; the media type must be exactly `text/csv` (parameters allowed), otherwise 415 |
| `booknest.cache.mode=leaky is a lab-only flawed baseline` | `leaky` without lab mode | add `--lab` (lab only) or remove `--leaky` |
| `--seed-books must be at most 200000` | start-script range check | lower the value |
| scripts hit the wrong port after `--port N` | 17 section 8 item 5 | export `BOOKNEST_PORT=N` instead |
| `.env` value ignored | not in the whitelist or contains unsupported characters | see `lib.sh`; message "ignoring .env value for KEY" |
| `no admin token file` | the app was never started by `start.sh` or `.run/` was reset | `bash scripts/start.sh` |
| tests fail on `maxEntries` or 503 vs 401 | exported `BOOKNEST_*` variables reaching a direct Maven run; `scripts/test.sh` unsets them itself (17 section 8 item 6, FIXED static, not executed) | run the suite through `bash scripts/test.sh`, or `env \| grep BOOKNEST` and unset |

## 4. Mitigation catalogue (what each lever does and costs)

| Lever | Command | Effect | Cost or risk |
|---|---|---|---|
| Restart | `bash scripts/stop.sh; bash scripts/start.sh` | clears heap, cache and imports; new admin token | loses in-memory imports; evidence lost unless captured first |
| Clear the cache | `POST /admin/cache/clear` with token | empties the cache, resets counters | next requests recompute (CPU spike) |
| Switch to the bounded cache | restart without `--leaky` | stops unbounded growth | cold cache |
| More heap | `--heap 1g` | delays OOM | hides retention; costs RAM |
| Switch collector | `--gc zgc` | changes pause profile | CPU and memory overhead; flags for Java 21 |
| Throttle callers | not built in (no rate limiter) | would bound load | needs an edge component |
| Disable lab endpoints | restart without `--lab` | removes stress endpoints | none |
| Stop the load | stop the generator (`Ctrl-C`, or the scenario trap) | immediate relief | n/a |

## 5. Illustrative alert rules (not implemented in Week 01)

| Alert | Condition (ILLUSTRATIVE thresholds) | Action |
|---|---|---|
| Heap after GC rising | `jvm.memory.used` after GC up more than 20 percent over 30 minutes | RB-01 |
| GC time ratio | pause total above 5 percent of wall time over 5 minutes | RB-02 |
| p99 latency | p99 of `http.server.requests` above 500 ms for 5 minutes | RB-04, RB-05 |
| Error ratio | 5xx above 1 percent of requests for 5 minutes | triage tree |
| Blocked threads | more than 20 percent of request threads in `BLOCKED` in two consecutive dumps | RB-05 |
| Cache evictions rate | evictions above hits for 10 minutes (bounded cache) | key cardinality review (RB-01) |
| Admin 401 burst | more than 20 401s on admin routes in a minute | security review ([12-SECURITY.md](12-SECURITY.md)) |
| Process absent | health check fails twice in a row | triage tree |

## 6. Fictional blameless postmortems

These are practice documents. Names are roles, times are invented, the amounts are simulated and nothing here was measured. The format: summary, impact, timeline,
root cause, contributing factors (systems, not people), what went well, what went badly, action items, lessons.

### PM-01 Recommendation cache growth in the staging copy of BookNest (maps to S01-01, RB-01)

Status: ILLUSTRATIVE. Severity: SEV-3 (staging only). Fictional date: 2031-03-12.

Summary: a nightly synthetic-traffic job that gave every request a new `session` label filled the recommendation cache of a long-running staging instance that had been
started with the unbounded cache variant "temporarily" for a demonstration. Heap use grew until garbage collection consumed most of the CPU, and the instance stopped
answering within the 5 s health timeout.

Impact: staging unavailable for about 40 minutes; no customer impact; two demonstrations rescheduled.

```mermaid
flowchart LR
    T0["23:00 Nightly job starts, 40 new sessions per second"] --> T1["01:10 Heap after GC passes 70 percent, GC pauses grow"]
    T1 --> T2["02:05 Health check times out, alert fires to the on-call engineer"]
    T2 --> T3["02:15 On-call reads /cache/stats: mode leaky, size 310000"]
    T3 --> T4["02:25 Class histogram: byte[] and CachedRecommendation dominate"]
    T4 --> T5["02:35 Restart in bounded mode, health returns"]
    T5 --> T6["02:45 Incident closed, follow-up ticket opened"]
```

Root cause: the instance ran `booknest.cache.mode=leaky` (an unbounded `HashMap`), and the cache key included the caller-supplied `session`. Each new session created a retained
entry of about 64 KiB (the configured padding), so 40 sessions per second added about 2.5 MiB per second.

Contributing factors: the flag was left on after the demonstration; there was no alert on heap after GC (only on health); the job used unique sessions by design of the test data,
not by a bug; the leaky mode was available because lab mode was enabled on staging.

What went well: `/cache/stats` made the diagnosis a one-command step; the class histogram confirmed the owner of the memory; restart was safe because the catalogue lives in memory and is rebuilt.
What went badly: evidence arrived late (no GC log was enabled); the health check measured liveness, not saturation.

Action items: (1) alert on heap after GC trend (owner: platform, due next sprint); (2) remove lab mode from staging images (owner: build); (3) keep client-controlled values out of cache keys in the production variant;
(4) add the bound check to the staging smoke test (`size <= maxEntries`); (5) store the GC log by default.
Lessons: bounded structures are a design requirement, not an optimisation; the signal for a leak is the trend of the live set, not instantaneous heap use.

### PM-02 Search latency after a "temporary" engine override (maps to S01-04, RB-04)

Status: ILLUSTRATIVE. Severity: SEV-2 (simulated customer-facing). Fictional date: 2031-05-27.

Summary: during a load test of the staging copy a team member routed traffic with `engine=linear` to compare engines and forgot to remove the override from the test plan; the
subsequent capacity run was interpreted as "the service tops out at a small fraction of the target". A capacity decision to double the instance count was reviewed and reversed after a CPU profile showed the cause.

Impact: two days of misdirected capacity planning (simulated cost of the extra instances: 0 because the change was not applied); a delayed release.

```mermaid
flowchart LR
    A["Mon 10:00 Capacity run reports low throughput"] --> B["Mon 14:00 Proposal: double the instances"]
    B --> C["Tue 09:30 Reviewer asks for a CPU profile first"]
    C --> D["Tue 10:15 JFR shows LinearBookSearch.search and Tokens.of dominating"]
    D --> E["Tue 10:40 The response field engine says linear in every sample"]
    E --> F["Tue 11:30 Test plan corrected, rerun with the indexed engine"]
    F --> G["Tue 15:00 Proposal withdrawn; capacity target met on one instance"]
```

Root cause: the test plan used the lab-only engine override, so the flawed baseline served the whole run. The response body carries `"engine":"linear"`, but nobody checked it.

Contributing factors: no assertion in the load script on the `engine` field; the profile was taken only after a scaling proposal existed; the CPU-bound nature of the linear engine looked like a
capacity limit.

What went well: the reviewer's request for a profile before buying capacity; the shared tokenizer and ordering kept results identical, so correctness was never in doubt.
What went badly: a lab switch existed in a shared environment; the capacity run had no sanity assertions.

Action items: (1) load scripts assert `engine` equals `indexed` (owner: performance); (2) lab mode off in shared environments; (3) the standard first step of a capacity question is a profile and a CPU-per-request figure
(see [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md)); (4) fix the JFR helper so that stack depth does not hide application frames (17 section 8 item 1; done: `--stack-depth 64`, FIXED static, not executed).
Lessons: fix the algorithm before scaling out; a capacity result is only as good as its configuration evidence.

### PM-03 "Idle but slow": a lock held across a blocking call (maps to S01-05, RB-05)

Status: ILLUSTRATIVE. Severity: SEV-2. Fictional date: 2031-08-04.

Summary: after a change that added a "light" synchronisation around a remote lookup, request latency rose to seconds while CPU stayed near 5 percent. Dashboards showed healthy resource use,
which delayed diagnosis. Three thread dumps showed one thread sleeping inside the critical section and every other request thread BLOCKED on the same monitor.

Impact: simulated 35 minutes of slow responses for the search page; no data loss.

```mermaid
flowchart LR
    A["14:02 Deploy of the change"] --> B["14:20 Latency alerts, CPU low"]
    B --> C["14:35 First thread dump: 7 of 8 request threads BLOCKED"]
    C --> D["14:40 Owner thread found: sleeping inside synchronized"]
    D --> E["14:45 Rollback of the deploy"]
    E --> F["14:55 Latency normal; follow-up to redesign the critical section"]
```

Root cause: a `synchronized` block that held a monitor across a blocking call (`Thread.sleep` stands in for a remote call in the lab). Throughput was bounded by 1 / hold time (about 6.7 requests per second at 150 ms),
whatever the number of callers.

Contributing factors: no monitor contention metric; the change was reviewed for correctness, not for blocking inside locks; load tests had run at low concurrency.

What went well: capturing three dumps instead of one; the rollback was quick.
What went badly: 15 minutes were spent looking for CPU and memory problems; no alert existed on blocked threads.

Action items: (1) alert on blocked-thread ratio; (2) code review checklist item "no blocking call under a lock"; (3) use `tryLock` with timeouts; (4) JFR `jdk.JavaMonitorEnter` in the default recording profile.
Lessons: low CPU with high latency means waiting, not working; three dumps beat one.

### PM-04 OutOfMemoryError during a bulk import (maps to S01-08, S01-10, RB-08, RB-10)

Status: ILLUSTRATIVE. Severity: SEV-3. Fictional date: 2031-09-19.

Summary: an administrator imported many large files in parallel; each request body (up to the 5 MiB cap) was read fully into memory and the importer built parse structures plus a second snapshot of the
catalogue. With a 64 MiB test heap the instance threw `OutOfMemoryError`; a heap dump was written to a shared folder and later found to contain catalogue and token strings, which triggered a data-handling review.

Impact: instance restart; the in-memory catalogue returned to the seed fixture (imports lost); a 10 minute re-import; a finding about the unprotected dump.

```mermaid
flowchart LR
    A["11:00 Five parallel imports of 5 MiB files start"] --> B["11:03 GC logs show back-to-back full collections"]
    B --> C["11:04 OutOfMemoryError in the log, requests return 500"]
    C --> D["11:06 Heap dump written to the configured path"]
    D --> E["11:10 Restart; imports re-sent one at a time"]
    E --> F["11:40 Review finds the dump in a shared folder"]
    F --> G["12:30 Dump deleted; path moved to a protected volume"]
```

Root cause: memory use of concurrent imports exceeded a heap sized for the read path (body bytes, decoded string, record lists and a second snapshot per import; writers are serialised, but body reading is not).
Contributing factors: undersized heap for the test; no concurrency limit on admin imports; the dump location was a shared folder; the dump contained the environment.

What went well: `HeapDumpOnOutOfMemoryError` preserved evidence; idempotent imports made the re-send safe.
What went badly: the dump was treated as a log file instead of sensitive data.

Action items: (1) gateway-side body and concurrency limits for admin routes; (2) stream the body with a hard limit instead of reading it into memory (17 section 8 item 13); (3) `-XX:HeapDumpPath` on a protected volume with restricted permissions and a retention rule;
(4) `-XX:+ExitOnOutOfMemoryError` with a supervisor; (5) document dump handling in the runbook.
Lessons: a heap dump is data at rest and needs the same protection as the data; memory budgets must include peak usage of the writers, not only the read path.

### PM-05 Import file with mixed bad rows blocks nobody (maps to S01-10, RB-10) - a near miss

Status: ILLUSTRATIVE. Severity: none (near miss). Fictional date: 2031-11-06.

Summary: an administrator re-sent a spreadsheet export after fixing two rows; the whole file was re-sent and the import reported many rejected rows. The administrator first read this as a failure.
The report showed the already-imported rows as `duplicate sku` and the two fixed rows as accepted: the import was idempotent by design.

Impact: none; 20 minutes of confusion.

```mermaid
flowchart LR
    A["09:10 First import: 118 accepted, 2 rejected"] --> B["09:20 Admin fixes the two rows, re-sends the whole file"]
    B --> C["09:21 Report: accepted 2, rejected 118"]
    C --> D["09:25 Admin asks support: is the import broken?"]
    D --> E["09:30 Support reads errors list and runbook RB-10: duplicates are expected"]
    E --> F["09:40 Documentation updated with an explanation of the report"]
```

Root cause (of the confusion): the report counts duplicates as rejections without saying that they are harmless re-sends; only the first ten errors are returned, so the two valid fixes were not visible among them.
Contributing factors: report wording; a cap of ten messages; no per-reason counts.
What went well: no duplicate rows, no corruption, no partial application; the totals made it possible to verify the outcome.
Action items: (1) add reasons with counts (`duplicate` vs `invalid`) to the report; (2) mention idempotency in the import documentation; (3) offer a dry-run mode.
Lessons: idempotent systems should make "nothing to do" look different from "something failed".

## 7. Blameless postmortem template

Copy for new incidents: Title and id; status (draft, reviewed); severity; fictional or real; summary (3 sentences); impact (who, how long, how bad, in simulated terms where fictional); timeline (Mermaid
flowchart with quoted labels, times in one time zone); root cause (technical, one paragraph); contributing factors (systems and process, never individuals); detection (how we found out, how
we should have); what went well; what went badly; where we got lucky; action items (owner role, due, verification); lessons; links to evidence (paths under `.run/` are local and sensitive: reference by name, do not attach).

## 8. Prevention backlog derived from reading the code

Status values follow [17-VERIFICATION.md](17-VERIFICATION.md) section 8: FIXED means "fix present in the current code, static, not executed"; OPEN means not fixed.

| Item | Prevents | Reference | Status |
|---|---|---|---|
| fix JFR helper stack depth (`--stack-depth 64`) | misdiagnosis in RB-04 | 17 section 8 item 1 | FIXED |
| guard variant of the OOM drill (256 KiB blocks, quarter-heap budget) | false FAIL of the drill | 17 section 8 item 2 | FIXED |
| flag load generator percentiles when timeouts, connection errors or drops occurred | optimistic latency reports | 17 section 8 item 3 | FIXED |
| count load generator statuses and errors only in the measured window | warm-up noise in error counts | 17 section 8 item 36 | FIXED |
| `wait_ready` checks the process | blind waits on start failure | 17 section 8 item 8 | FIXED |
| `test.sh` unsets `BOOKNEST_*` | environment leaking into tests | 17 section 8 item 6 | FIXED |
| strict UTF-8 and exact `text/csv` on import, one log line per admin action | silent mis-decoding, no trace of admin actions | 17 section 8 item 32 | FIXED |
| persist `--port` for the other scripts | scripts talking to the wrong port | 17 section 8 item 5 | OPEN |
| report `success_2xx` throughput | overstated throughput when errors occur | 17 section 8 item 4 | OPEN |
| prove extraction worked before comparing in S01-04 and S01-02 | false-pass scenarios | 17 section 8 items 7, 10 | OPEN |
| explicit failure handling in scenario groups (`set -e` is ignored inside `{ ... } \| tee \|\| ...`) | scenarios continuing after a failed command | 17 section 8 item 38 | OPEN |
| cap or cache the empty query | cheap CPU amplification | 17 section 8 item 11 | OPEN |
| remove `session` from the production key; add single-flight per key | cache busting, recomputation stampede | 17 section 8 items 12, 40 | OPEN |
| bound padding x max-entries against the heap | out-of-memory from configuration alone | 17 section 8 item 39 | OPEN |
| stream and limit admin bodies; drain or reject early on `Content-Length` | OOM during imports; connection reset instead of 413 | 17 section 8 items 13, 45 | OPEN |
| concurrent snapshot-swap stress test | undetected half-applied import (INV-15) | 17 section 8 items 41, 43 | OPEN |
| protect `.run/` artefacts | token exposure through JFR or dumps | 17 section 8 item 18 | OPEN |
