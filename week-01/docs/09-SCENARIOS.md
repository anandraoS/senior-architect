# 09 - Scenarios (S01-01 .. S01-10)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run. Every number below is labelled PREDICTED
(derived from stated assumptions), ILLUSTRATIVE (worked example) or ESTIMATE. Measured-result tables are blank on purpose.
Commands that depend on macOS, JDK output formats or Spring Boot 4 behaviour are marked "verify on the Mac" and tied to a
check id in [17-VERIFICATION.md](17-VERIFICATION.md) section 4. Defects found by reading the code are listed in
[17-VERIFICATION.md](17-VERIFICATION.md) section 8 and cited here as "17 section 8 item N".

Related documents: [08-RUNBOOK.md](08-RUNBOOK.md) (start, stop, reset), [10-TESTING.md](10-TESTING.md),
[11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md),
[20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [07-CONFIGURATION.md](07-CONFIGURATION.md).

## 1. How the scenarios are built

Every scenario is a self-contained bash script in `scenarios/S01-NN.sh`. It starts its own application instance (or a
standalone JVM tool), drives a bounded workload, prints evidence, evaluates assertions and exits 0 (PASS) or non-zero (FAIL).
Each script stops what it started through an `EXIT` trap. A PASS means "the scripted assertions held on that run on that
machine"; it is never a performance claim. Thresholds that depend on hardware are PREDICTIONS and are named as such in the
assertion text.

The failure-first workflow (spec 7A.A) used by the scenarios:

```mermaid
flowchart LR
    A["Known state: secure defaults, fixture of 10,000 books"] --> B["Baseline: correct implementation under the workload"]
    B --> C["Fault injection: flawed baseline or hostile input (lab mode, bounded, loopback)"]
    C --> D["Observation: stats, GC log, JFR, thread dump, heap metric"]
    D --> E["Hypotheses and discriminating evidence"]
    E --> F["Root cause, fix, retest under the same workload"]
    F --> G["Rollback and cleanup: stop app, delete .run/"]
```

| ID | Title | Script | Flawed baseline | Corrected / control | Needs server | Tools needed | Duration (ESTIMATE) |
|---|---|---|---|---|---|---|---|
| S01-01 | Bounded memory leak: unbounded cache vs bounded LRU | `scenarios/S01-01.sh` | `LeakyRecommendationCache` (`--lab --leaky`) | `BoundedRecommendationCache` (default) | yes (2 phases) | java, curl, optional jcmd | 30-90 s |
| S01-02 | Allocation pressure: light vs heavy allocation rate | `scenarios/S01-02.sh` | `/lab/allocate` at 50 MiB per request | `/lab/allocate` at 640 KiB per request | yes | java, curl, optional jcmd | 30-120 s |
| S01-03 | G1 vs generational ZGC on the same bounded heap | `scenarios/S01-03.sh` | none (not a defect, a trade-off) | both collectors, identical workload | no (standalone JVM) | java | 25-40 s |
| S01-04 | CPU hotspot: linear scan vs inverted index, found with JFR | `scenarios/S01-04.sh` | `LinearBookSearch` (`?engine=linear`) | `IndexedBookSearch` (default) | yes | java, curl, jfr | 35-60 s |
| S01-05 | Thread dump: threads BLOCKED on one monitor | `scenarios/S01-05.sh` | `/lab/contend?holdMs=150` | none (diagnosis scenario) | yes | java, curl, jcmd | 20-30 s |
| S01-06 | JFR allocation analysis | `scenarios/S01-06.sh` | `/lab/allocate?kb=128&count=100` | none (diagnosis scenario) | yes | java, curl, jfr | 25-40 s |
| S01-07 | Search equivalence over HTTP | `scenarios/S01-07.sh` | `LinearBookSearch` is the reference | `IndexedBookSearch` must match | yes | java, curl | 30-50 s |
| S01-08 | Controlled OutOfMemoryError in a 64 MiB JVM, and the guard | `scenarios/S01-08.sh` | `OomDrill` default mode | `OomDrill --guard` | no (standalone JVM) | java | 5-20 s |
| S01-09 | ArrayList scan vs HashMap lookup vs ArrayList index | `scenarios/S01-09.sh` | `arraylist_scan` | `hashmap_get`, `arraylist_index` | no | java | 5-30 s |
| S01-10 | Admin CSV import: validation, idempotency, access control | `scenarios/S01-10.sh` | none (verification of intended behaviour) | the import path itself | yes | java, curl | 20-40 s |

List and run:

```bash
# working directory: week-01
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S01-07
bash scripts/run-scenario.sh all
```

Output of one scenario is saved by `result_file` under `.run/results/S01-NN-<timestamp>.txt`. Only one scenario may run at a
time (all of them use port 20101 and stop the app at the end). `run-scenario.sh all` runs S01-01 .. S01-10 in order, calls
`scripts/stop.sh` after each, prints a PASS/FAIL table and `failed=N`.

Common prerequisites for every scenario that starts the server: Java 21 on `PATH` (`scripts/lib.sh` `require_java21` stops with
a message otherwise; it never reads or changes `JAVA_HOME`), `curl`, nothing answering HTTP on port 20101, and either a built
`target/booknest.jar` / `target/classes` or Maven plus internet access for the first build. See
[02-SETUP.md](02-SETUP.md).

Script behaviour after the review round (all static, not executed; 17 section 8 items 8, 37, 38): every scenario that starts the server
guards the call (`bash scripts/start.sh ... || { echo "start.sh failed"; exit 1; }`), and `start.sh` stops waiting at once (instead of after
90 s) when the JVM has already died, because `wait_ready` checks the pid on every iteration. Still open: the scenario body runs inside
`{ ... } 2>&1 | tee "$OUT" || status=$?`, where `set -e` is ignored, so only the explicit guards stop a scenario early (item 38).

Reading the load generator output used by S01-01, S01-02, S01-04, S01-05, S01-06 (`scripts/load.sh`, `LoadGenerator`): `sent` counts every request
including warm-up; every other figure (`measured_completed`, `success_2xx`, `errors`, `timeouts`, `connection_errors`, the `status_*` lines and the
percentiles) covers the measured window only, i.e. requests that START after the warm-up. `throughput_rps` is `measured_completed / measured_seconds`,
so it counts every completed measured response whatever its HTTP status (17 section 8 item 4, still open). `percentiles_optimistic=true` is printed when
`dropped > 0` or `timeouts + connection_errors > 0`, because those requests have no latency sample. Numbers use `Locale.ROOT` (a dot as the decimal
separator whatever the machine locale), which the `kv` and `assert_float_ge` helpers rely on.

Common readiness command (all server scenarios call it inside `scripts/start.sh`; it waits up to 90 s):

```bash
# working directory: week-01
bash scripts/health.sh
# PREDICTED last line: HEALTHY
```

Manual commands below assume the instance was started by `scripts/start.sh` and that `PID` is set with:

```bash
PID="$(sed -n '1p' .run/booknest.pid)"
```

Admin calls never put the token on a command line; use the helper pattern (the `printf` is a shell builtin, so the token is not
in any process argument list):

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -X POST http://127.0.0.1:20101/admin/cache/clear
```

---

## 2. S01-01 Bounded memory leak: unbounded cache vs bounded LRU cache

| Field | Content |
|---|---|
| Scenario ID | S01-01 |
| Business impact | Recommendations are cached per customer and per client "session" label. A cache keyed that way and never trimmed grows with every new session, the heap fills, GC gets slower and the service eventually dies with `OutOfMemoryError`: the classic "works for a week, then falls over" outage. In a real shop this is a lost-sales incident on the busiest page. |
| Prerequisites | Java 21 on `PATH`, `curl`, built `target/booknest.jar`, port 20101 free, about 1 GiB free RAM (heap 512 MiB per phase). |
| Working directory | `week-01` |
| Configuration key to change | `src/main/resources/application.properties` line 27 `booknest.cache.mode` (`bounded` default, `leaky` lab only), line 28 `booknest.cache.max-entries=500`, line 29 `booknest.cache.padding-bytes=65536`, line 35 `booknest.lab.enabled=false`. The script does not edit the file: `scripts/start.sh --lab --leaky` passes `--booknest.lab.enabled=true --booknest.cache.mode=leaky` as program arguments. `CacheConfig` refuses `leaky` unless lab mode is on. |
| Initial state | Fixture of 10,000 books and 100 customers; empty cache; catalogue version 1. |
| Invariants | (I1) Bounded cache `size <= maxEntries` at every instant. (I2) Both caches return the same recommendation items for the same key. (I3) No request fails (`errors=0`). |

### 2.1 Startup and readiness

```bash
# working directory: week-01
bash scripts/start.sh --heap 512m --lab --leaky      # fault phase (flawed baseline)
bash scripts/health.sh                               # PREDICTED: HEALTHY
curl -s http://127.0.0.1:20101/cache/stats
# PREDICTED: {"mode":"leaky","hits":0,"misses":0,"evictions":0,"size":0,"maxEntries":-1}
```

### 2.2 Baseline (control) command

The control is the bounded cache, which is the default:

```bash
bash scripts/stop.sh
bash scripts/start.sh --heap 512m
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=bounded-{n}' --users 4 --requests 3000 --duration 120 --timeout-ms 10000
curl -s http://127.0.0.1:20101/cache/stats
# PREDICTED: {"mode":"bounded","hits":0,"misses":3000,"evictions":2500,"size":500,"maxEntries":500}
```

### 2.3 Fault injection command

Every request carries a new `session` label, so every cache key is new (`version|customerId|limit|session`):

```bash
bash scripts/stop.sh
bash scripts/start.sh --heap 512m --lab --leaky
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=leaky-{n}' --users 4 --requests 3000 --duration 120 --timeout-ms 10000
```

`{n}` is the request sequence number and `{c}` is `1 + (n mod 100)`, so the customer cycles through 1..100 while the session never
repeats. The load generator only targets loopback. `--requests 3000` stops after 3,000 requests were sent; `--duration 120` is a
safety cap.

### 2.4 Observation commands

```bash
curl -s http://127.0.0.1:20101/cache/stats
jcmd "$PID" GC.run
curl -s 'http://127.0.0.1:20101/actuator/metrics/jvm.memory.used?tag=area:heap'
jcmd "$PID" GC.class_histogram | head -n 12
bash scripts/health.sh
```

`scripts/lib.sh` `heap_used_mib` does the first three steps: it runs `jcmd PID GC.run` (when `jcmd` exists), sleeps 1 s, reads the
actuator metric and prints whole MiB. The JSON key order of the metric is UNVERIFIED (check C-06, 17 section 8 item 9). A
class histogram is a diagnostic, not a script assertion; heap dumps and histograms can reveal data, treat them as internal.

### 2.5 Expected symptoms (PREDICTED, not measured)

| Observation | Leaky phase | Bounded phase | Basis of the prediction |
|---|---|---|---|
| `size` in `/cache/stats` | 3000 (one entry per distinct session) | 500 | 3,000 unique keys; bound 500 |
| `evictions` | 0 | 2500 | 3000 - 500 |
| `hits` | 0 | 0 | every key is unique |
| payload retained by the cache | about 3000 x 64 KiB = 187.5 MiB | about 500 x 64 KiB = 31.25 MiB | `padding-bytes` 65,536; the `List<Book>` is small |
| heap after a forced GC | base + about 190 MiB | base + about 32 MiB | difference about 156 MiB (ESTIMATE) |
| request errors | 0 | 0 | 512 MiB heap is large enough for 190 MiB |

The leak is bounded on purpose (3,000 entries) so the scenario finishes without an `OutOfMemoryError`; an unbounded run with the
same rate would reach the heap limit after roughly 512 MiB / 64 KiB = about 8,000 sessions minus the base footprint (ESTIMATE).

### 2.6 Hypotheses and the evidence that separates them

| # | Hypothesis | Evidence for | Evidence against |
|---|---|---|---|
| H1 | Cache keys contain a client-controlled value, so cardinality is unbounded | `/cache/stats` `size` equals the number of distinct sessions; `evictions` is 0; key format in `RecommendationService` line 58 | `size` plateaus at a constant |
| H2 | A real leak elsewhere (static collection, listener, thread-local) | heap after GC keeps growing although `/cache/stats` `size` is flat; histogram dominated by other classes | histogram dominated by `byte[]` and `CachedRecommendation`, counts equal to `size` |
| H3 | Plain allocation churn, not retention | heap after GC stays flat while GC count rises | heap after GC grows with request count |
| H4 | Slow memory growth caused by catalogue imports (new snapshots) | `catalogVersion` rising in responses | version constant at 1 in this scenario |

Distinguishing commands: `GC.class_histogram` shows `[B` (byte arrays) and `com.senior.booknest.cache.CachedRecommendation`
instance counts close to the cache `size`; this ties retained bytes to the cache and rules out H2 and H3.

### 2.7 Root cause, fix, retest

- Root cause: `LeakyRecommendationCache` is an unbounded `HashMap`, and `RecommendationService` puts the caller-supplied `session`
  into the key. A client (or a bug in a client) that generates a fresh session per call creates one retained entry per call.
- Fix: `BoundedRecommendationCache` (access-ordered `LinkedHashMap`, `removeEldestEntry` evicts the least recently used entry,
  hard maximum `booknest.cache.max-entries`). Secondary fix (production): remove client-controlled values from keys, add TTLs, bound
  by bytes as well as by count (ADR-006).
- Retest: run the bounded phase with the identical workload and compare `size`, `evictions`, heap after GC.

```bash
bash scripts/run-scenario.sh S01-01
```

### 2.8 Rollback and cleanup

- Rollback: restart without `--leaky`; bounded is the default (`booknest.cache.mode=bounded`).
- Cleanup: the script stops the app in its trap. Delete everything under `.run/` (logs, token, results) with
  `bash scripts/reset.sh --yes` (destructive, opt-in; it refuses anything except `<project>/.run`).

### 2.9 Automated assertions and pass/fail criteria

| # | Assertion in the script | Type |
|---|---|---|
| 1 | leaky phase: `errors` = 0 | correctness |
| 2 | bounded phase: `errors` = 0 | correctness |
| 3 | leaky `size` >= 2900 (PREDICTED) | behaviour |
| 4 | bounded `size` <= 500 | invariant (acceptance criterion "bounded cache size") |
| 5 | bounded `evictions` >= 2400 (PREDICTED) | behaviour |
| 6 | leaky heap minus bounded heap >= 50 MiB (PREDICTED); FAIL if either heap value is unavailable | behaviour |

PASS: all six hold and the script prints `RESULT: PASS`. FAIL: any assertion fails (assertion 6 also fails when the actuator
metric cannot be parsed, which is a safe failure, not a false pass). The unit tests `RecommendationCacheTest` and
`RecommendationServiceTest.manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound` cover the same rule offline
([10-TESTING.md](10-TESTING.md)).

### 2.10 Production adaptation

Bound every cache by entry count and bytes, expose size and evictions as metrics, alert on the heap-after-GC trend (not on heap
used), never put unbounded client input into a key, add TTLs, and prefer a proven library (Caffeine) with a documented eviction
policy (see [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)). Note the residual cost: even the bounded cache lets a
client force a recomputation (and a 64 KiB padding allocation) per request by varying `session` (17 section 8 item 12).

### 2.11 Blank result table

| Run | Phase | `size` | `evictions` | heap after GC (MiB) | `errors` | RESULT |
|---|---|---|---|---|---|---|
| 1 | leaky | | | | | |
| 1 | bounded | | | | | |

---

## 3. S01-02 Allocation pressure: light and heavy allocation rate

| Field | Content |
|---|---|
| Scenario ID | S01-02 |
| Business impact | A hot path that allocates many large temporary objects (for example building big response buffers) makes the collector run constantly: CPU goes to GC instead of requests, and latency becomes spiky although nothing is wrong in the business logic. |
| Prerequisites | Java 21, `curl`, port 20101 free, about 400 MiB free RAM. Lab mode is required for `/lab/allocate` (it answers 404 otherwise). |
| Working directory | `week-01` |
| Configuration key to change | `scripts/start.sh --heap 256m --gc-log FILE` (heap and log). Endpoint caps are in `LabController` line 31: `kb` 1..1024, `count` 1..10000, `kb x count <= 65536` KiB. `application.properties` line 35 `booknest.lab.enabled`. |
| Initial state | Fresh JVM, heap 256 MiB, G1 (default), GC log written to `.run/logs/gc-s0102.log`. |
| Invariants | (I1) `/lab/allocate` keeps nothing: live heap stays small. (I2) No request fails. |

### 3.1 Startup and readiness

```bash
# working directory: week-01
mkdir -p .run/logs
bash scripts/start.sh --heap 256m --lab --gc-log .run/logs/gc-s0102.log
bash scripts/health.sh
```

### 3.2 Baseline command (light allocation)

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=64&count=10' --users 1 --requests 200 --duration 120
# 200 requests x 640 KiB = about 125 MiB allocated in total (PREDICTED arithmetic)
```

### 3.3 Fault injection command (heavy allocation)

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=256&count=200' --users 4 --requests 400 --duration 180 --timeout-ms 20000
# each request allocates 256 KiB x 200 = 50 MiB; 400 requests = about 20 GiB allocated in total (PREDICTED arithmetic)
```

The two phases deliberately use different rates and sizes: the comparison shows direction, not a ratio. 256 KiB blocks stay below
the G1 humongous threshold for a 256 MiB heap (region size 1 MiB, threshold 512 KiB), so they are ordinary young allocations
(UNVERIFIED on the JDK in use; check with the GC log).

### 3.4 Observation commands

```bash
grep -Ec 'Pause Young.*[0-9]ms *$' .run/logs/gc-s0102.log
grep 'Pause Young' .run/logs/gc-s0102.log | tail -n 5
curl -s 'http://127.0.0.1:20101/actuator/metrics/jvm.gc.pause'
bash scripts/thread-dump.sh
```

### 3.5 Expected symptoms (PREDICTED)

| Observation | Light phase | Heavy phase |
|---|---|---|
| completed young collections | few (125 MiB allocated into a young generation of tens of MiB gives low single or low double digits, ESTIMATE) | hundreds (20 GiB allocated, ESTIMATE) |
| heap after a forced GC | low (tens of MiB) | low (same order) |
| request latency | steady | higher and spikier as GC threads compete with request threads |
| errors | 0 | 0 |

### 3.6 Hypotheses and evidence

| # | Hypothesis | Evidence for | Evidence against |
|---|---|---|---|
| H1 | High allocation rate (many short-lived objects) | pause count rises with request volume; live heap after GC stays low | live heap after GC grows |
| H2 | Large live set (retention) | live heap after GC close to the heap limit; back-to-back mixed or full collections | live heap low, only young pauses |
| H3 | Heap too small | very frequent young pauses plus premature promotion | few pauses at the same allocation rate on a larger heap |
| H4 | Humongous allocations | `Humongous` entries in the GC log | none (blocks below half a region) |

### 3.7 Root cause, fix, retest

- Root cause: the allocation site (`LabController.allocate`, a loop of `new byte[kb * 1024]`) generates garbage faster than
  the young generation can absorb; the collector runs because the program asks it to, not because anything leaks.
- Fix: allocate less (reuse or pool buffers, stream instead of materialising, smaller objects), then, only after the allocation
  site is fixed, size the young generation or evaluate another collector (S01-03).
- Retest: repeat the heavy phase with smaller `kb x count` and compare the young-collection count.

### 3.8 Rollback, cleanup

Rollback: stop the app; nothing persistent changed. Cleanup: trap stops the app; `bash scripts/reset.sh --yes` removes `.run/`.

### 3.9 Assertions and pass/fail

| # | Assertion | Note |
|---|---|---|
| 1 | light phase `errors` = 0 | correctness |
| 2 | heavy phase `errors` = 0 | correctness |
| 3 | heavy-phase young collections >= light-phase young collections (PREDICTED) | weak: passes when both are 0 (17 section 8 item 10) |

PASS: all hold. The count regex `Pause Young.*[0-9]ms *$` assumes the unified-logging line format of the JDK in use (verify on
the Mac, check C-04).

### 3.10 Production adaptation

Watch allocation rate (`jdk.ObjectAllocationSample`, `jvm.gc.memory.allocated`, `jvm.gc.pause`), GC pause p99 and the CPU split
between application and GC threads. Fix the allocation site before tuning the collector. Put the GC log on a rotating file in
production (`-Xlog:gc*:file=gc.log:time,uptime,level,tags:filecount=5,filesize=20m`).

### 3.11 Blank result table

| Run | Phase | young collections | live heap after GC (MiB) | p99 latency (ms) | `errors` |
|---|---|---|---|---|---|
| 1 | light | | | | |
| 1 | heavy | | | | |

---

## 4. S01-03 GC comparison: G1 vs generational ZGC on the same bounded heap

| Field | Content |
|---|---|
| Scenario ID | S01-03 |
| Business impact | Collector choice trades throughput against pause time. Choosing from folklore instead of from a measurement on the real workload risks either latency spikes (pause-sensitive path) or wasted CPU and memory (throughput path). |
| Prerequisites | Java 21 (the flags `-XX:+UseZGC -XX:+ZGenerational` are Java 21 flags; on Java 23 and later the second flag is obsolete), 512 MiB free RAM, at least 2 cores. |
| Working directory | `week-01` |
| Configuration key to change | `scripts/gc-compare.sh --seconds N --heap 512m --live-mb N --threads N`. For the service itself: `scripts/start.sh --gc g1|zgc` (collector flags are built at `start.sh` lines 96-100). |
| Initial state | Two fresh standalone JVMs (no server), the `GcWorkload` tool, GC logs `.run/logs/gc-compare-g1.log` and `.run/logs/gc-compare-zgc.log`. |
| Why no flawed baseline | Neither collector is a defect. The scenario demonstrates a trade-off under identical conditions; it must never assert a winner. The "failure" demonstrated is choosing without evidence. |

### 4.1 Startup, baseline, fault

There is no server to start. The comparison command is the baseline for both collectors:

```bash
# working directory: week-01
bash scripts/gc-compare.sh --seconds 10 --heap 512m --live-mb 128 --threads 2
```

The workload (`GcWorkload`): builds a live set of 128 MiB (64 KiB blocks), then 2 threads allocate short-lived 16 KiB blocks for
10 s; about one operation in 1,000 replaces a live block so objects are promoted and old blocks die. Each operation's wall time is
put in a power-of-two microsecond histogram (the p99 and max are therefore upper bounds within a factor of two).

The "fault" to try after the baseline (optional, bounded) is a smaller heap relative to the live set, to provoke GC pressure:

```bash
bash scripts/gc-compare.sh --seconds 20 --heap 256m --live-mb 160 --threads 4
```

`GcWorkload` refuses a live set above 80 percent of the maximum heap (160 is 62.5 percent of 256, accepted).

### 4.2 Observation commands

```bash
cat .run/results/gc-compare-g1.out
cat .run/results/gc-compare-zgc.out
grep -E 'Pause' .run/logs/gc-compare-g1.log | tail -n 5
grep -E 'Pause|Allocation Stall' .run/logs/gc-compare-zgc.log | tail -n 5
```

Output keys: `ops`, `ops_per_sec`, `op_latency_p99_upper_bound_us`, `op_latency_max_upper_bound_us`, `gc_pause_count`,
`gc_pause_total_ms`, `gc_beans`, `checksum`. `gc_pause_*` sums only collector beans whose name does not contain "Cycles" or
"Concurrent". ZGC bean names on Java 21 are UNVERIFIED (check C-04); all names are printed in `gc_beans`.

### 4.3 Expected symptoms (PREDICTED, no winner asserted)

| Metric | G1 | Generational ZGC |
|---|---|---|
| stop-the-world pause per collection | a few milliseconds, grows with live set and survivor copying | well below a millisecond per pause on a small heap |
| concurrent GC CPU | lower | higher; can reduce throughput on a small heap with few cores |
| `ops_per_sec` | likely a little higher on a small heap (ESTIMATE) | possibly lower (ESTIMATE) |
| `op_latency_max_upper_bound_us` | may show tail from pauses | smaller tail expected |
| memory overhead | lower | higher (ZGC needs headroom; coloured pointers, multi-mapping) |

Every row can reverse on other hardware, heap sizes or JDK builds; that is the point of the scenario.

### 4.4 Hypotheses and evidence

| # | Hypothesis | Evidence |
|---|---|---|
| H1 | Pause-bound workload (latency target dominated by STW pauses) | GC log pause lines larger than the latency budget; `op_latency_max_upper_bound_us` high |
| H2 | Throughput-bound workload (CPU spent in GC threads) | `ops_per_sec` lower under ZGC with equal heap; CPU split in `top` or JFR |
| H3 | Heap too small for the live set (allocation stalls) | ZGC `Allocation Stall` lines; G1 full GC lines |
| H4 | JIT warm-up dominates a 10 s run | first seconds of the run slower; repeat runs differ; mitigate by `--seconds 60` |

### 4.5 Root cause, fix, retest

Not a defect: "fix" means choose the collector from evidence. Retest on production-like hardware, heap and traffic; keep the JVM
flags in version control; retest after every JDK upgrade (ADR-007). Repeat each run at least 5 times and report the spread.

### 4.6 Rollback, cleanup

Rollback is n/a (experiment only); the default for the service stays G1. Cleanup: `bash scripts/reset.sh --yes`.

### 4.7 Assertions and pass/fail

| # | Assertion | Note |
|---|---|---|
| 1 | G1 run completed at least 1 operation (`g1_ops` >= 1) | sanity |
| 2 | ZGC run completed at least 1 operation | sanity |
| 3 | G1 GC log contains `Using G1` (`g1_log_ok=true`) | proves the flag took effect |
| 4 | ZGC GC log contains `Using The Z` or `Using Z` (`zgc_log_ok=true`) | proves the flag took effect; log text UNVERIFIED (C-04) |

No assertion compares speed. PASS: all four.

### 4.8 Production adaptation

Compare under production-like heap, live set and traffic; track pause p99 and allocation stalls; start from the default collector
and change only for a measured reason; document the JVM flags next to the SLO (see [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)).

### 4.9 Blank result table

| Run | Collector | `ops` | `ops_per_sec` | p99 upper bound (us) | max upper bound (us) | `gc_pause_count` | `gc_pause_total_ms` |
|---|---|---|---|---|---|---|---|
| 1 | G1 | | | | | | |
| 1 | generational ZGC | | | | | | |

---

## 5. S01-04 CPU hotspot: linear scan vs inverted index, found with JFR

| Field | Content |
|---|---|
| Scenario ID | S01-04 |
| Business impact | Search is the busiest endpoint. The linear engine re-tokenises every book's title and author on every query and allocates a token list per book per query, burning CPU in string and list work; throughput collapses long before network or storage would matter. |
| Prerequisites | Java 21 with the `jfr` tool on `PATH` (same JDK as `java`, check C-18), `curl`, port 20101 free. Lab mode is needed for the `?engine=` override. |
| Working directory | `week-01` |
| Configuration key to change | The engine is chosen per request: `/books?engine=linear|indexed` (only with `booknest.lab.enabled=true`, `application.properties` line 35; otherwise 400). Production traffic always uses the indexed engine (`BookController` line 67). JFR: `scripts/start.sh --jfr .run/logs/s0104.jfr` (profile settings, dumped on exit). |
| Initial state | Fixture 10,000 books; JFR recording running from JVM start. |
| Invariants | (I1) Both engines return identical `total` and identical ordered pages (S01-07). (I2) Zero failed requests. |

### 5.1 Startup and readiness

```bash
# working directory: week-01
mkdir -p .run/logs
rm -f .run/logs/s0104.jfr
bash scripts/start.sh --heap 512m --lab --jfr .run/logs/s0104.jfr
bash scripts/health.sh
```

### 5.2 Baseline command (indexed, the correct engine)

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' --users 4 --duration 10 --warmup 2
```

### 5.3 Fault injection command (linear, the flawed baseline)

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 10 --warmup 2
```

The script runs linear first, then indexed, in one JVM and one recording. Because the JIT warms during the first run, order can
favour the second engine slightly (a confounder to record in the results; see [11-PERFORMANCE.md](11-PERFORMANCE.md) section 6).

### 5.4 Observation commands

```bash
curl -s 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear'  | head -c 300
curl -s 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' | head -c 300
bash scripts/stop.sh
bash scripts/jfr-hotspots.sh .run/logs/s0104.jfr cpu
bash scripts/jfr-hotspots.sh .run/logs/s0104.jfr summary
jfr print --stack-depth 64 --events jdk.ExecutionSample .run/logs/s0104.jfr | head -n 60
```

`jfr-hotspots.sh cpu` prints `execution_samples=N`, the top frames by self samples, and the `com.senior.booknest.` frames present
in sampled stacks (inclusive). `jfr print` truncates stacks to 5 frames by default, and the call chain `AbstractCollection.containsAll` -
`ArrayList.contains` - `ArrayList.indexOf` - `ArrayList.indexOfRange` - `String.equals` is already 5 frames deep before reaching
`LinearBookSearch.search`. Since the review round `scripts/jfr-hotspots.sh` itself runs `jfr print --stack-depth 64` (line 40), so the assertion on
`LinearBookSearch.search` is PREDICTED to find the frame (17 section 8 item 1, FIXED, static, not executed; the `jfr print` text layout the awk parser
relies on is still UNVERIFIED, check C-05). Residual: a stack deeper than 64 frames still ends in a `...` line that the awk treats as a frame. The
manual `--stack-depth 64` command above shows the same full stacks.

### 5.5 Expected symptoms (PREDICTED)

| Observation | Linear | Indexed |
|---|---|---|
| work per query | 10,000 tokenisations of title plus author, `containsAll` on a list | two posting-list lookups, one merge intersection, sort of the (small) match list |
| `throughput_rps` | low (CPU-bound, 4 users) | at least as high; the gap is large (ESTIMATE: an order of magnitude or more on 10,000 books) |
| CPU samples | dominated by `String`, `Tokens.of`, `ArrayList` frames below `LinearBookSearch.search` | few samples; most time outside the search engine (HTTP, JSON) |
| allocation | high (token list and substrings per book per query) | low |
| `total` and ordered ids | identical | identical |

### 5.6 Hypotheses and evidence

| # | Hypothesis | Evidence for | Evidence against |
|---|---|---|---|
| H1 | CPU-bound in application code | `jdk.ExecutionSample` stacks rooted in `LinearBookSearch.search`; process CPU near `4 / cores` | samples spread across GC or I/O |
| H2 | GC-bound | GC log shows frequent pauses; `jdk.ObjectAllocationSample` heavy; ExecutionSample shows few app frames | pause time small relative to run |
| H3 | Lock contention | thread dump shows BLOCKED; CPU low | no BLOCKED threads; CPU high |
| H4 | I/O or network bound | threads in socket read; CPU low | CPU high (loopback, no disk in this app) |

### 5.7 Root cause, fix, retest

- Root cause: `LinearBookSearch` is O(N x text length) per query (`Tokens.of(Tokens.textOf(book))` for every book) and allocates a
  list per book.
- Fix: `IndexedBookSearch`: the inverted index is built once per `CatalogSnapshot`; a query intersects sorted posting lists
  (smallest first). Shared `Tokens` and `SearchOrdering` guarantee identical results (ADR-005). Cost is O(sum of posting-list
  lengths) plus O(m log m) for ordering the m matches; an empty query is still a full scan plus a sort (17 section 8 item 11).
- Retest: repeat both loads under the same settings and re-run S01-07 for equivalence.

### 5.8 Rollback, cleanup

Rollback: n/a, because the linear engine is lab-only and unreachable without lab mode. Cleanup: trap stops the app; the JFR
file may contain the process environment including the admin token: delete it (`bash scripts/reset.sh --yes`) and never share it
(check C-13).

### 5.9 Assertions and pass/fail

| # | Assertion | Note |
|---|---|---|
| 1 | `total` equal for both engines | passes vacuously if both parses return empty (17 section 8 item 7, still open for S01-04; S01-07 now asserts numeric totals first) |
| 2 | linear run `errors` = 0 | correctness |
| 3 | indexed run `errors` = 0 | correctness |
| 4 | indexed `throughput_rps` >= linear `throughput_rps` (PREDICTED) | decimal compare with awk |
| 5 | `execution_samples` >= 1 | needs working `jfr print` parsing (C-05) |
| 6 | HOT output contains `LinearBookSearch\.search` (PREDICTED) | the 5-frame truncation (item 1) is fixed by `--stack-depth 64` in `jfr-hotspots.sh` (static, not executed); still depends on the `jfr print` layout (C-05) |

Assertion 4 compares `throughput_rps` (completed measured responses per measured second, any status) with an awk decimal compare; an empty value counts as 0,
so two empty values would pass (item 7).

### 5.10 Production adaptation

Profile under production-like conditions with low-overhead continuous profiling (JFR default settings cost roughly 1-2 percent;
ESTIMATE, UNVERIFIED), fix the algorithm before scaling out, keep a regression test proving old and new engines agree, and ship
recordings to a protected store (see [12-SECURITY.md](12-SECURITY.md)).

### 5.11 Blank result table

| Run | Engine | `throughput_rps` | p50 ms | p95 ms | p99 ms | `errors` | `execution_samples` |
|---|---|---|---|---|---|---|---|
| 1 | linear | | | | | | |
| 1 | indexed | | | | | | |

---

## 6. S01-05 Thread dump: threads BLOCKED on one monitor

| Field | Content |
|---|---|
| Scenario ID | S01-05 |
| Business impact | One slow critical section guarded by `synchronized` turns a multi-threaded server into a single-lane road: latency rises while CPU stays low, which looks like "the server is idle but slow". |
| Prerequisites | Java 21 with `jcmd` (same JDK, check C-11 and C-18), `curl`, port 20101 free. Lab endpoint `/lab/contend` (404 without lab mode). |
| Working directory | `week-01` |
| Configuration key to change | `scripts/start.sh --lab`; hold time `GET /lab/contend?holdMs=150` (cap 0..200 at `LabController` line 63). Thread pool size `application.properties` line 13 `server.tomcat.threads.max=200`. |
| Initial state | Fresh JVM, no load. The shared monitor is a `static final Object LOCK` in `LabController`. |
| Invariants | (I1) Calls are serialised: at most one thread inside the critical section. (I2) Every request eventually succeeds (the generator timeout is 5 s; 8 callers x 150 ms is about 1.2 s worst wait). |

### 6.1 Startup and readiness

```bash
# working directory: week-01
bash scripts/start.sh --heap 512m --lab
bash scripts/health.sh
```

### 6.2 Baseline command (no contention)

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/contend?holdMs=0' --users 8 --duration 5 --warmup 0
# PREDICTED: throughput limited by HTTP overhead, not by the monitor
```

### 6.3 Fault injection command

```bash
mkdir -p .run/results
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/contend?holdMs=150' --users 8 --duration 8 --warmup 0 > .run/results/s0105-load.txt 2>&1 &
sleep 3
bash scripts/thread-dump.sh
wait
cat .run/results/s0105-load.txt
```

### 6.4 Observation commands

```bash
bash scripts/thread-dump.sh                      # prints thread_dump_file, blocked_threads, runnable_threads, waiting_threads
bash scripts/thread-dump.sh --json               # JSON dump also lists virtual threads (C-16); --json is accepted only for the BookNest pid from .run/booknest.pid (17 section 8 item 31)
bash scripts/thread-dump.sh "$PID"               # an explicit PID is fine for the text dump; with --json any other PID is refused
grep -A 8 'java.lang.Thread.State: BLOCKED' .run/dumps/threads-*.txt | head -n 30
top -pid "$PID" -l 2 -stats pid,cpu | tail -n 2  # macOS; PREDICTED: low CPU
```

Take three dumps 5-10 s apart in a real incident; one dump is a photograph, three show whether the same thread owns the lock.

### 6.5 Expected symptoms (PREDICTED)

- One Tomcat thread (`http-nio-20101-exec-N`) is `TIMED_WAITING (sleeping)` inside `LabController.contend` holding the monitor.
- The other callers are `BLOCKED (on object monitor)` with a line "waiting to lock <address>" in the same method; with 8 callers the
  PREDICTED count is up to 7 BLOCKED (fewer if some are between requests). Idle Tomcat pool threads show as `WAITING` in the
  `TaskQueue`.
- Throughput is capped near 1 / 0.150 s = 6.7 requests per second whatever the number of callers (a Little's Law style bound,
  ILLUSTRATIVE, not a measurement). With 8 closed-loop users each user sees about 8 x 0.15 s = 1.2 s per request.
- Process CPU is low (the owner sleeps).
- In the load generator output (`--warmup 0`, so every request is inside the measured window): `throughput_rps` is `measured_completed / measured_seconds`
  and should sit near the 6.7 bound (PREDICTED); `timeouts=0` and `connection_errors=0` are expected (the worst wait of about 1.2 s is far below the 5 s
  timeout), so `percentiles_optimistic` should NOT be printed; if it is, some requests timed out and the percentiles exclude them.

### 6.6 Hypotheses and evidence

| # | Hypothesis | Evidence for | Evidence against |
|---|---|---|---|
| H1 | Lock contention on one monitor | BLOCKED threads with the same "waiting to lock" address; one owner with a stack | no BLOCKED threads |
| H2 | Slow downstream call | threads RUNNABLE in socket read or WAITING on a future | owner thread is in `Thread.sleep` inside a `synchronized` block |
| H3 | CPU saturation | CPU near 100 percent, threads RUNNABLE in compute frames | CPU low |
| H4 | Pool exhaustion | all 200 pool threads busy, accept queue growing | far fewer than 200 threads in request frames |

### 6.7 Root cause, fix, retest

- Root cause: a critical section that holds a lock across a blocking call (`Thread.sleep` inside `synchronized (LOCK)`).
- Fix (production pattern): shorten or remove the critical section, never block while holding a lock, use finer-grained locks,
  `ReentrantLock.tryLock` with a timeout, or lock-free structures. Virtual threads do not remove this contention and can pin their
  carrier thread while blocked in a `synchronized` block on Java 21.
- Retest: run the baseline (`holdMs=0`) and compare throughput and BLOCKED count in a new dump.

### 6.8 Rollback, cleanup

Rollback: stop the app; nothing persistent changed. Cleanup: the trap kills the background load and stops the app;
`bash scripts/reset.sh --yes` removes `.run/`.

### 6.9 Assertions and pass/fail

| # | Assertion | Note |
|---|---|---|
| 1 | at least one BLOCKED thread in the dump (`blocked_threads` >= 1) | time-based: a dump at t = 3 s while 8 callers are active |
| 2 | the dump file contains `LabController` | proves the frames are application frames |

The predicted 6.7 rps bound is not asserted (17 section 8 item 30). PASS: both hold.

### 6.10 Production adaptation

Capture three dumps 5-10 s apart (`jcmd PID Thread.print`), compare owners; use JFR `jdk.JavaMonitorEnter` for contention over
time; trace the owner's stack; never block under a lock; enforce a timeout on every lock wait.

### 6.11 Blank result table

| Run | holdMs | callers | throughput_rps | p99 ms | BLOCKED | RUNNABLE | WAITING | CPU % |
|---|---|---|---|---|---|---|---|---|
| 1 | 0 | 8 | | | | | | |
| 1 | 150 | 8 | | | | | | |

---

## 7. S01-06 JFR allocation analysis: who allocates the memory

| Field | Content |
|---|---|
| Scenario ID | S01-06 |
| Business impact | "The heap is churning" is not actionable. A Java Flight Recording names allocation sites and classes so the fix targets the real source instead of a guessed one. |
| Prerequisites | Java 21 with `jfr` on `PATH`, `curl`, port 20101 free. Lab endpoint `/lab/allocate`. |
| Working directory | `week-01` |
| Configuration key to change | `scripts/start.sh --jfr .run/logs/s0106.jfr` (profile settings; recording dumped on exit); workload `kb` and `count` of `/lab/allocate` (caps at `LabController` line 31). |
| Initial state | Fresh JVM recording from start. |
| Invariants | (I1) No request fails. (I2) The recording file exists after a graceful stop. |

### 7.1 Startup, baseline, fault

```bash
# working directory: week-01
mkdir -p .run/logs
rm -f .run/logs/s0106.jfr
bash scripts/start.sh --heap 512m --lab --jfr .run/logs/s0106.jfr
bash scripts/health.sh
# baseline (control): small allocation
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=1&count=1' --users 4 --duration 5 --warmup 1
# fault (allocation heavy path): 128 KiB x 100 = 12.5 MiB per request
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=128&count=100' --users 4 --duration 8 --warmup 1
```

The scenario script runs only the heavy load, then `bash scripts/stop.sh` (SIGTERM so the JVM can write the recording; check C-20).
There is no flawed baseline distinct from the heavy call: this is a diagnosis scenario, so the "baseline" is the control call.

### 7.2 Observation commands

```bash
bash scripts/jfr-hotspots.sh .run/logs/s0106.jfr summary | head -n 25
bash scripts/jfr-hotspots.sh .run/logs/s0106.jfr alloc
jfr print --stack-depth 64 --events jdk.ObjectAllocationSample .run/logs/s0106.jfr | head -n 40
jfr print --events jdk.GarbageCollection .run/logs/s0106.jfr | head -n 40
```

### 7.3 Expected symptoms (PREDICTED)

- `jdk.ObjectAllocationSample` events exist (`allocation_samples` >= 1).
- Samples carry the allocated class `byte[]` and a stack whose top frame is `LabController.allocate` (the `new byte[kb * 1024]` site);
  here the application frame is the top frame, so the 5-frame truncation does not hide it (unlike S01-04).
- `jdk.GarbageCollection` events are frequent; the live set after each collection is small.
- Allocation weight is high (12.5 MiB per request) while heap after GC stays low.

### 7.4 Hypotheses and evidence

| # | Hypothesis | Evidence for | Evidence against |
|---|---|---|---|
| H1 | Allocation in request handling | stacks rooted in `LabController.allocate` | stacks rooted in Spring or Tomcat internals only |
| H2 | Allocation in framework code | top frames in `org.springframework` or JSON classes | application frames at the top |
| H3 | Allocation in start-up work | samples time-stamped before the load starts | samples inside the load window |
| H4 | Sampling bias (too few samples) | single-digit `allocation_samples` | hundreds of samples agree |

### 7.5 Root cause, fix, retest

- Root cause: `LabController.allocate` allocates `count` arrays of `kb` KiB per request.
- Fix: remove or reduce the hot allocation site (reuse, stream, smaller objects), then record again and compare the weight of
  the site and the GC frequency.
- Retest: rerun with smaller `kb x count` and compare allocation sample counts and `jdk.GarbageCollection` frequency.

### 7.6 Rollback, cleanup

Rollback: stop the app. Cleanup: the trap stops the app. The `.jfr` file may contain the process environment, including the
admin token (`jdk.InitialEnvironmentVariable` event, check C-13); delete it with `bash scripts/reset.sh --yes` and review before any
sharing.

### 7.7 Assertions and pass/fail

| # | Assertion |
|---|---|
| 1 | the recording file exists |
| 2 | load run `errors` = 0 |
| 3 | `allocation_samples` >= 1 |
| 4 | the allocation hotspot output contains `LabController\.allocate` (PREDICTED) |

PASS: all four. Failure of 1 usually means the JVM was killed before the dump finished (17 section 8 item 24).

### 7.8 Production adaptation

Run continuous low-overhead JFR, ship recordings to a secured store, review them for sensitive data before sharing, and open them
in JDK Mission Control for allocation-by-site and GC views.

### 7.9 Blank result table

| Run | `allocation_samples` | top allocated class | top allocation frame | GC events | `errors` |
|---|---|---|---|---|---|
| 1 | | | | | |

---

## 8. S01-07 Search equivalence over HTTP

| Field | Content |
|---|---|
| Scenario ID | S01-07 |
| Business impact | An optimisation that changes results is a bug, not an optimisation. Customers must see the same books in the same order whichever engine answers; the acceptance criterion is "identical search results". |
| Prerequisites | Java 21, `curl`, port 20101 free, lab mode (for `?engine=`). |
| Working directory | `week-01` |
| Configuration key to change | `booknest.lab.enabled=true` (`application.properties` line 35) through `scripts/start.sh --lab`; the engine per request `?engine=linear|indexed`. |
| Initial state | Fixture 10,000 books, catalogue version 1 (no import in this scenario). |
| Why no flawed baseline | The linear engine is the reference implementation (simple and obviously correct) and the indexed engine is the candidate. A flawed variant would have to be injected into the code, which would break the isolation rule; the demonstrated "failure" is a deliberate divergence you can introduce by editing `Tokens` or `SearchOrdering` locally (see 8.7). |
| Invariants | For each of 14 queries: numeric `total` for both engines, equal `total` and equal ordered list of ids. |

### 8.1 Startup and readiness

```bash
# working directory: week-01
bash scripts/start.sh --heap 512m --lab
bash scripts/health.sh
```

### 8.2 Baseline and comparison commands

```bash
mkdir -p .run/results
curl -s 'http://127.0.0.1:20101/books?q=garden+river&engine=linear'  > .run/results/lin.json
curl -s 'http://127.0.0.1:20101/books?q=garden+river&engine=indexed' > .run/results/idx.json
diff <(sed 's/"engine":"linear"/"engine":"X"/' .run/results/lin.json) <(sed 's/"engine":"indexed"/"engine":"X"/' .run/results/idx.json) && echo IDENTICAL
```

The 14 queries in the script (each query string is sent once with `&engine=linear` and once with `&engine=indexed` appended): `q=garden`, `q=river`, `q=garden+river`, `q=of+the`,
`q=silent+garden`, `q=ada+archer`, `q=the`, `q=BRIDGE`, `q=nonexistentword`, `q=` (empty), `q=lantern&genre=FICTION`,
`q=of+the+north&limit=5`, `q=garden&limit=5&offset=3`, `genre=cooking&limit=50`.

They cover single words, multi-word AND matching, an author-name query, case folding, a stop-word style query with many matches,
no match, the empty query (full scan), genre filtering with case-insensitive parse, page size and offset.

### 8.3 Fault injection (optional local divergence)

Not scripted. To see the scenario catch a defect, make a temporary local edit in a scratch copy (never commit it), for example
change the `ORDER` comparator in `SearchOrdering` for one engine only, rebuild (`bash scripts/_mvn.sh -q -DskipTests package`) and
rerun. Expected: the first differing query is printed with both ids lists and `FAIL` appears. Restore the file afterwards.

### 8.4 Observation commands

```bash
bash scripts/run-scenario.sh S01-07
grep -E '^query|FAIL' .run/results/S01-07-*.txt
```

### 8.5 Expected symptoms (PREDICTED)

All 56 assertions pass (per query: linear total is numeric, indexed total is numeric, totals equal, ordered ids equal; 4 x 14); output shows
`ASSERTIONS: pass=56 fail=0` and `RESULT: PASS`. The first ids printed are truncated to 60 characters (`${LI:0:60}`). The numeric checks were added in the
review round: a changed JSON shape (C-02) now FAILS instead of passing with two empty totals. S01-07 does not use the load generator.

### 8.6 Hypotheses (for a failure) and evidence

| # | Hypothesis | Evidence |
|---|---|---|
| H1 | Tokenizer divergence | queries with punctuation, case or digits differ; both engines use `Tokens`, so divergence implies a local edit |
| H2 | Ordering tie-break divergence | same `total`, same id set, different order inside equal ratings |
| H3 | Paging off-by-one | same `total`, page boundary differs for `offset` queries |
| H4 | Stale snapshot between the two calls | `catalogVersion` differs; not possible here (no import) |

### 8.7 Root cause, fix, retest

Root cause of any divergence: two implementations of one rule. Fix: keep one tokenizer (`Tokens`) and one ordering and paging
rule (`SearchOrdering`) shared by every engine (ADR-005). Retest: `SearchEquivalenceTest` offline (2,000 books, many queries) and this
scenario online (10,000 books, 14 queries).

### 8.8 Rollback, cleanup

Rollback: revert the local edit. Cleanup: the trap stops the app; delete `.run/`.

### 8.9 Assertions and pass/fail

Per query: `assert_ge` that each engine's `total` is numeric (an empty extraction becomes -1 and FAILS), `assert_eq total` and `assert_eq ordered ids`.
Remaining weakness: if `grep -o '"id":[0-9]*'` returns empty for both engines (a changed JSON shape, C-02) the id-list comparison still passes
vacuously, although the numeric-total checks would already have failed (17 section 8 item 7, narrowed to S01-04 and non-empty id lists). PASS: `fail=0`.

### 8.10 Production adaptation

Shadow-compare old and new implementations on sampled production queries (dark launch) before switching, count mismatches, alert on
any, and keep the reference engine until the mismatch rate has been zero for an agreed period.

### 8.11 Blank result table

| Run | queries | totals equal | id lists equal | first differing query |
|---|---|---|---|---|
| 1 | 14 | | | |

---

## 9. S01-08 Controlled OutOfMemoryError in a 64 MiB JVM, and the guard

| Field | Content |
|---|---|
| Scenario ID | S01-08 |
| Business impact | An uncontrolled `OutOfMemoryError` kills a request path, can leave a process half-alive and, with heap dumps enabled, writes a large sensitive file. Knowing exactly what happens, rehearsed safely, shortens the real incident. |
| Prerequisites | Java 21, about 200 MiB free disk under `.run/oom-drill` for the dump, no server needed. |
| Working directory | `week-01` |
| Configuration key to change | The drill JVM flags in `scripts/oom-drill.sh` lines 33-34: `-Xms64m -Xmx64m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill`; the drill's own safety cap `--limit-mib` (default 4096, `OomDrill` line 38; it is also the upper bound of the guard budget); the guard budget is `min(limit, quarter of the max heap)` and the block size is 256 KiB (`BLOCK_BYTES` in `OomDrill`). |
| Initial state | No `.hprof` files (the script deletes `.run/oom-drill/*.hprof`). |
| Invariants | (I1) The drill never uses more than 64 MiB of heap and never exceeds `--limit-mib`. (I2) The default run ends with exit status 0 (the OOM is caught). (I3) The heap dump is written only into `.run/oom-drill`. |

### 9.1 Startup, baseline, fault

There is no server. The default run is the fault; the `--guard` run is the corrected variant:

```bash
# working directory: week-01
bash scripts/oom-drill.sh                       # default drill, then the guarded variant
bash scripts/oom-drill.sh --no-guard-check      # default drill only
ls -l .run/oom-drill/
```

Direct invocations (equivalent to what the script runs):

```bash
java -Xms64m -Xmx64m -XX:+UseG1GC -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=.run/oom-drill -cp target/classes com.senior.booknest.lab.OomDrill
java -Xms64m -Xmx64m -XX:+UseG1GC -cp target/classes com.senior.booknest.lab.OomDrill --guard
```

### 9.2 Observation commands

```bash
bash scripts/oom-drill.sh 2>&1 | tee .run/results/oom-manual.txt
ls -l .run/oom-drill/*.hprof
java -Xms64m -Xmx64m -Xlog:gc*:file=.run/logs/oom-gc.log -cp target/classes com.senior.booknest.lab.OomDrill --limit-mib 200
grep -E 'Full|Humongous|Pause' .run/logs/oom-gc.log | tail -n 20
```

### 9.3 Expected symptoms (PREDICTED)

The drill retains 256 KiB blocks (a `byte[262144]`, below half of the smallest 1 MiB G1 region, so an ordinary young or old object and NOT a humongous
allocation) until the JVM throws. Output keys: `max_heap_mib`, then for the default run `oom_caught`, `retained_mib`, `jvm_alive_after_oom`, and for
`--guard` `guard_budget_mib`, `guard_stopped`, `retained_mib`, `oom_caught`. `scripts/oom-drill.sh` adds `jvm_exit_status`, `heap_dump` and (for the guard run, with
every key that does not already start with `guard_` re-labelled) `guard_max_heap_mib`, `guard_retained_mib`, `guard_oom_caught`, `guard_jvm_exit_status`, then `drill_checks`.

| Observation | Default drill | Guard run |
|---|---|---|
| `max_heap_mib` | about 64 (`-Xmx64m`; the exact figure can be a little lower) | the same |
| `oom_caught` | `true` | `false` |
| `retained_mib` | below the 64 MiB heap, inside the asserted band 10..63 (PREDICTED; young-generation sizing and region layout still move the exact figure, so the band is deliberately wide) | equal to `guard_budget_mib` |
| `guard_budget_mib` | not printed | `min(--limit-mib, quarter of max_heap_mib)`: about 16 on a 64 MiB heap (PREDICTED arithmetic: 64 / 4) |
| `jvm_alive_after_oom` | `true` (the error was caught and the program continued to its last line) | not printed |
| heap dump | a `java_pid<N>.hprof` file under `.run/oom-drill` (check C-17: written although the OOM is caught) | none |
| `jvm_exit_status` | `0` | `0` expected |
| final line | `drill_checks=PASS` | |

The earlier version of this scenario had a PREDICTED defect (17 section 8 item 2): 1 MiB blocks are humongous in G1 (each spans two regions of a 64 MiB heap)
and the guard budget was half the heap, so the guard run could throw `OutOfMemoryError` itself and S01-08 would FAIL. That is FIXED in the code (256 KiB
blocks, quarter-heap budget; static, not executed). Check C-12 confirms it: the GC log should show no `Humongous` entries and the guard run should end with
`guard_stopped=true` and `oom_caught=false`. If the default `retained_mib` falls outside 10..63, calibrate the band (17 section 8 item 23) rather than the code.
Also unchanged: the scenario does not assert `jvm_alive_after_oom` or `max_heap_mib`; read them in the output.

### 9.4 Hypotheses and evidence

| # | Hypothesis | Evidence for | Evidence against |
|---|---|---|---|
| H1 | Leak: retained set grows without bound | heap dump dominators: one `ArrayList` holding thousands of `byte[]`; back-to-back full collections before OOM | single huge allocation |
| H2 | Spike: one very large allocation | OOM message mentions requested size larger than free; dump has one huge array | many equal 256 KiB arrays |
| H3 | Heap sized too small for the working set | GC log shows heap after full GC near the limit | heap after GC low |
| H4 | Humongous fragmentation | OOM with free bytes remaining but no contiguous regions; `Humongous` entries in the GC log | free regions available; no `Humongous` entries (the drill's 256 KiB blocks are below half a region, so this hypothesis is PREDICTED to be excluded here) |

### 9.5 Root cause, fix, retest

- Root cause: the drill retains every block until the allocator fails; there is no budget.
- Fix: budget memory before allocating (the `--guard` variant: check a budget before each allocation and stop cleanly), bound
  caches and queues, cap request sizes (the 5 MiB import cap is an example), prefer `-XX:+ExitOnOutOfMemoryError` plus a restarting
  supervisor in production so a broken JVM does not linger.
- Retest: the guard run must stop on its own with `guard_stopped=true` and no `OutOfMemoryError`.

### 9.6 Rollback and cleanup

Rollback: n/a (disposable JVM). Cleanup (important): heap dumps are sensitive.

```bash
rm -f .run/oom-drill/*.hprof
# or remove everything under .run:
bash scripts/reset.sh --yes
```

### 9.7 Assertions and pass/fail

| # | Assertion |
|---|---|
| 1 | default drill `oom_caught` = `true` |
| 2 | `retained_mib` >= 10 (PREDICTED) |
| 3 | `retained_mib` <= 63 (PREDICTED band 10..63; deliberately wide because young-generation sizing and region layout move the exact figure) |
| 4 | drill `jvm_exit_status` = 0 |
| 5 | a heap dump file exists |
| 6 | `guard_oom_caught` = `false` |
| 7 | `guard_stopped` = `true` |
| 8 | `drill_checks` = `PASS` |

PASS: all eight. Assertions 6-8 (guard run) were the ones exposed to the humongous risk of the old design (17 section 8 item 2, FIXED, static, not executed); assertions 2-3 remain PREDICTED thresholds (item 23). `jvm_alive_after_oom` and `guard_budget_mib` are printed but not asserted.

### 9.8 Production adaptation

`-XX:+HeapDumpOnOutOfMemoryError` to a protected volume with a size limit, `-XX:+ExitOnOutOfMemoryError` so an orchestrator
restarts the process, alert on the heap-after-GC trend, admission control by memory, and treat dumps as data that needs the same
protection as the database (see [12-SECURITY.md](12-SECURITY.md)).

### 9.9 Blank result table

| Run | `oom_caught` | `retained_mib` | `jvm_exit_status` | dump bytes | `guard_oom_caught` | `guard_stopped` | `drill_checks` |
|---|---|---|---|---|---|---|---|
| 1 | | | | | | | |

---

## 10. S01-09 ArrayList scan vs HashMap lookup (and ArrayList by index)

| Field | Content |
|---|---|
| Scenario ID | S01-09 |
| Business impact | Looking a book up by SKU in a list is O(N); in a hash map it is expected O(1). At 10,000 books the difference is already large per lookup and it multiplies with request rate. The reverse also holds: for iteration and positional access an `ArrayList` is the right structure and a map wastes memory. |
| Prerequisites | Java 21 only. |
| Working directory | `week-01` |
| Configuration key to change | `scripts/lookup-bench.sh --size N --lookups N --rounds N` (defaults 10000 / 2000 / 5; ranges 100..2,000,000, 1..1,000,000, 1..20). |
| Initial state | No server. The benchmark builds the synthetic books in memory. |
| Why no failure injection | This is a measurement scenario; the "flaw" is choosing a list for key lookups. The measurement hazards (JIT warm-up, dead-code elimination, cache effects) are handled with a discarded warm-up round, a printed checksum and several rounds; for rigorous numbers use JMH (ADR-009). |

### 10.1 Commands

```bash
# working directory: week-01
bash scripts/lookup-bench.sh
bash scripts/lookup-bench.sh --size 100000 --lookups 2000 --rounds 5
bash scripts/lookup-bench.sh --size 100 --lookups 2000 --rounds 5      # small N: the gap should shrink
bash scripts/run-scenario.sh S01-09
```

### 10.2 Expected symptoms (PREDICTED, indicative only)

| Metric | Expected direction | Rough scale (ESTIMATE) |
|---|---|---|
| `arraylist_scan_ns_per_lookup_mean` | highest; grows linearly with `--size` | thousands to tens of thousands of ns at N = 10,000 (average N/2 string comparisons) |
| `hashmap_get_ns_per_lookup_mean` | far lower; nearly flat with `--size` | tens of ns |
| `arraylist_index_ns_per_lookup_mean` | similar to or lower than the hash lookup | single-digit to tens of ns |
| scan / hash ratio | large; printed as INDICATIVE | two to three orders of magnitude at N = 10,000 |

At `--size 100` the scan costs about 50 comparisons per lookup, so the ratio shrinks; use that run as the counter-example showing
that the structure should follow the access pattern and the size.

### 10.3 Hypotheses (measurement validity) and evidence

| # | Hypothesis | Evidence |
|---|---|---|
| H1 | JIT warm-up distorts the first round | the script discards round -1 (warm-up) |
| H2 | Dead-code elimination removes the loops | `checksum` is printed and depends on every result |
| H3 | Cache effects favour the map at this size | rerun with `--size 2000000` and compare |
| H4 | Integer division truncates tiny timings to 0 ns | `hashmap_get_ns_per_lookup_mean` = 0; the script prints `n/a` for the ratio |

### 10.4 Root cause, fix, retest

Root cause of slow scan: O(N) per key lookup. Fix: index by key (`HashMap`) when lookups are by key; keep a list where order or
position matters. Memory cost: a map costs more heap per entry than a list (entry object, hash, table slot). Retest: vary `--size`
and compare slopes, not single numbers.

### 10.5 Rollback, cleanup

Rollback n/a. Cleanup: nothing to clean up (only the result file under `.run/results`).

### 10.6 Assertions and pass/fail

| # | Assertion |
|---|---|
| 1 | hash mean < scan mean (`assert_lt` limit = scan, actual = hash) (PREDICTED) |
| 2 | index mean < scan mean (PREDICTED) |
| 3 | output contains `checksum=<digits>` |

PASS: all three. These are direction assertions; magnitudes are not asserted.

### 10.7 Production adaptation

Choose structures from access patterns and sizes, measure with JMH on production-like hardware, and remember memory: a map costs
more per entry. The production catalogue already uses both: an `ArrayList`-backed immutable list for ordered iteration and a
`HashMap` for id and SKU lookups inside `CatalogSnapshot`.

### 10.8 Blank result table

| Run | size | lookups | scan mean ns | hash mean ns | index mean ns | scan/hash |
|---|---|---|---|---|---|---|
| 1 | 10000 | 2000 | | | | |
| 2 | 100 | 2000 | | | | |

---

## 11. S01-10 Administrator CSV import: validation, idempotency, access control

| Field | Content |
|---|---|
| Scenario ID | S01-10 |
| Business impact | The catalogue is imported from spreadsheets by an administrator. Bad rows must be rejected with a reason without blocking good rows, a re-sent file must not create duplicates, and only the administrator may import. |
| Prerequisites | Java 21, `curl`, port 20101 free. `scripts/start.sh` generates a random admin token per run into `.run/admin-token` (mode 600). |
| Working directory | `week-01` |
| Configuration key to change | `booknest.admin.token` (`application.properties` line 32; empty means admin disabled, 503). `start.sh` passes the token only through the `BOOKNEST_ADMIN_TOKEN` environment variable. Limits: 50,000 rows (`CsvImporter.MAX_ROWS`), 5 MiB body (`AdminController.MAX_BODY_BYTES`), 200,000 books (`CatalogStore.MAX_BOOKS`). |
| Initial state | Fixture 10,000 books; catalogue version 1. Fixture file `scenarios/fixtures/import-mixed.csv` (10 data rows plus a trailing blank line). |
| Why no flawed baseline | This scenario verifies intended behaviour (validation, idempotency, authorisation). The failure demonstrated is "what a bad file and an unauthorised caller get": 400 and 401/415/503 responses and a per-row rejection report. |
| Invariants | (I1) Valid rows are accepted even when other rows are invalid. (I2) Re-sending the same file adds nothing. (I3) A rejected request never changes the catalogue or its version. (I4) No token, wrong token, or a disabled admin never imports. |

### 11.1 Startup and readiness

```bash
# working directory: week-01
bash scripts/start.sh --heap 512m
bash scripts/health.sh
```

### 11.2 Baseline (valid import) and fault injection commands

The fixture has 4 valid rows and 6 invalid rows: valid `FX-001`, `FX-002` (genre `fantasy`, lower case, accepted), `FX-003` (quoted
title with commas), `FX-004`; invalid: duplicate `FX-001` inside the file, duplicate of seed SKU `BN-000001`, unknown genre `POETRY`,
rating 60, only six fields, year 1200.

```bash
URL=http://127.0.0.1:20101/admin/import
# first import: PREDICTED accepted=4 rejected=6 totalBooks=10004
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @scenarios/fixtures/import-mixed.csv
# second import (idempotency): PREDICTED accepted=0 rejected=10 totalBooks=10004
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @scenarios/fixtures/import-mixed.csv
# wrong content type: PREDICTED 415
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -o /dev/null -w '%{http_code}\n' -X POST "$URL" -H 'Content-Type: application/json' --data-binary 'x'
# wrong token: PREDICTED 401 (the literal below is not a secret)
printf 'header = "X-Admin-Token: not-the-real-token"\n' | curl -K - -sS -o /dev/null -w '%{http_code}\n' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @scenarios/fixtures/import-mixed.csv
# no token: PREDICTED 401
curl -sS -o /dev/null -w '%{http_code}\n' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary @scenarios/fixtures/import-mixed.csv
# bad header: PREDICTED 400
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -o /dev/null -w '%{http_code}\n' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary 'sku,title'
# imported quoted-comma title is searchable: PREDICTED total 1
curl -s 'http://127.0.0.1:20101/books?q=ash+glass'
```

The check order inside `AdminController.importCsv` matters: token first (503 when disabled, 401 when wrong), then media type (415), then body
size (413), then strict UTF-8 decoding (400 `invalid_csv` "body is not valid UTF-8" for malformed bytes; no replacement characters are ever
imported), then header and rows (400 for a bad header, an unterminated quote, more than 50,000 rows, or a result above 200,000 books). The media type
must be exactly `text/csv`; parameters such as `; charset=utf-8` are allowed, anything else (`application/json`, `text/csvx`, none) is 415. The UTF-8
400 is not asserted by S01-10 and no automated test covers it yet (10-TESTING P-19); an optional manual probe (the bytes `C3 28` are invalid UTF-8):

```bash
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -K - -sS -w '\n%{http_code}\n' -X POST "$URL" -H 'Content-Type: text/csv' --data-binary "$(printf 'sku,title\n\303\050')"
# PREDICTED: HTTP 400 with {"error":"invalid_csv",...} and the message "body is not valid UTF-8"
```

### 11.3 Observation commands

```bash
curl -s http://127.0.0.1:20101/books/10001
curl -s 'http://127.0.0.1:20101/books?q=lighthouse+almanac'
curl -s 'http://127.0.0.1:20101/recommendations?customerId=1&session=after-import'
bash scripts/seed.sh --import          # 100 extra NX- books, idempotent on a re-run
grep 'admin import' .run/logs/booknest.log | tail -n 3     # one INFO line per import: "admin import: bytes=N report=ImportReport[...]" (PREDICTED; a cache clear logs "admin cache clear"; whether the java.util.logging lines reach this file through the Spring Boot bridge is UNVERIFIED)
```

### 11.4 Expected symptoms (PREDICTED)

First report body (field order not relied upon):
`{"accepted":4,"rejected":6,"errors":["record 5: duplicate sku FX-001","record 6: duplicate sku BN-000001","record 7: unknown genre","record 8: ratingTenths must be an integer 10-50","record 9: expected 7 fields but found 6","record 10: year must be an integer 1450-2100"],"totalBooks":10004}`
(PREDICTED; ILLUSTRATIVE derivation from the CSV file layout, where the header is record 0). At most ten error strings are
returned; here there are exactly six. The
imported books receive ids 10001..10004; `catalogVersion` becomes 2; a recommendations call after the import is a cache miss because
the version is part of the key.

### 11.5 Hypotheses and evidence

| # | Hypothesis | Evidence |
|---|---|---|
| H1 | Validation too strict | a good row appears in `rejected`; `errors` shows its record number and reason |
| H2 | Validation too lax | a bad row appears in the catalogue (`GET /books/{id}`); unit tests in `CsvImporterTest` pin the rules |
| H3 | Authorisation bypass | 200 without a valid token (never expected) |
| H4 | Non-idempotent import | `totalBooks` grows on the second import |
| H5 | Partial application on error | `totalBooks` changes after a 400 (never expected: the snapshot is swapped only after a full parse) |

### 11.6 Root cause, fix, retest

Nothing is broken by design. If an assertion fails: validation rules live in `CsvImporter.validate`, SKU uniqueness in
`CsvImporter.parse` (`base.containsSku || !seenInFile.add`), atomic application in `CatalogStore.importCsv` (one volatile write),
authorisation in `AdminAuth.require`. Retest with `CsvImporterTest`, `SecureDefaultsApiTest`, `BookNestApiTest` and this scenario.

### 11.7 Rollback and cleanup

Rollback: restart the app; the catalogue lives in memory and returns to the seed fixture (no persistence, ADR-003). Cleanup: the trap
stops the app; delete `.run/` (it holds the token): `bash scripts/reset.sh --yes`.

### 11.8 Assertions and pass/fail

| # | Assertion |
|---|---|
| 1 | first import `accepted` = 4 |
| 2 | first import `rejected` = 6 |
| 3 | first import `totalBooks` = 10004 |
| 4 | second import `accepted` = 0 |
| 5 | second import `rejected` = 10 |
| 6 | second import `totalBooks` = 10004 |
| 7 | JSON content type gives 415 |
| 8 | wrong token gives 401 |
| 9 | missing token gives 401 |
| 10 | bad header gives 400 |
| 11 | search `ash+glass` total = 1 |
| 12 | search response contains `FX-003` |

PASS: all twelve (`ASSERTIONS: pass=12 fail=0`).

### 11.9 Production adaptation

Authenticate with a real identity provider, audit every import (who, when, counts), import into a staging structure and swap
atomically (the in-memory snapshot swap is the local analogue), enforce size and row limits at the gateway as well, and neutralise
spreadsheet formula prefixes when exporting (see [12-SECURITY.md](12-SECURITY.md), abuse case A-07).

### 11.10 Blank result table

| Run | accepted | rejected | totalBooks | 2nd accepted | 2nd rejected | statuses (415/401/401/400) | `ash glass` total |
|---|---|---|---|---|---|---|---|
| 1 | | | | | | | |

---

## 12. Scenario-to-document and invariant map

| Scenario | Primary evidence | Unit tests that pin the rule | Related ADR | Compare in |
|---|---|---|---|---|
| S01-01 | `/cache/stats`, heap after GC | `RecommendationCacheTest`, `RecommendationServiceTest.manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound` | ADR-006 | [18](18-TECHNOLOGY-COMPARISONS.md) bounded vs leaky |
| S01-02 | GC log, young pause count | none (workload) | ADR-007 | [11](11-PERFORMANCE.md) |
| S01-03 | GC logs, `GcWorkload` output | none | ADR-007 | [18](18-TECHNOLOGY-COMPARISONS.md) G1 vs ZGC |
| S01-04 | JFR CPU samples, throughput | `SearchEquivalenceTest` | ADR-005, ADR-008 | [18](18-TECHNOLOGY-COMPARISONS.md) linear vs indexed |
| S01-05 | thread dump | `BookNestApiTest.labEndpointsWorkAndEnforceTheirCaps` | ADR-011 | [11](11-PERFORMANCE.md) |
| S01-06 | JFR allocation samples | none | ADR-008 | [18](18-TECHNOLOGY-COMPARISONS.md) JFR vs alternatives |
| S01-07 | totals and ids per query | `SearchEquivalenceTest`, `BookNestApiTest.linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine` | ADR-005 | [10](10-TESTING.md) |
| S01-08 | `oom_caught`, dump, exit status | none | ADR-013 (no containers) | [20](20-INCIDENTS-AND-RCA.md) |
| S01-09 | ns per lookup | none | ADR-009 | [18](18-TECHNOLOGY-COMPARISONS.md) ArrayList vs HashMap |
| S01-10 | report fields, HTTP statuses | `CsvImporterTest`, `SecureDefaultsApiTest`, `BookNestApiTest` | ADR-003, ADR-004, ADR-011 | [12](12-SECURITY.md) |

Incident runbooks and fictional blameless postmortems for these scenarios are in
[20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md). The detailed requirement-to-source mapping is in
[../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md). Pending checks that decide whether the predictions here hold are in
[17-VERIFICATION.md](17-VERIFICATION.md) section 4 (C-01 .. C-20).

## 13. Verify-on-the-Mac list for this document

| Statement | Check |
|---|---|
| JSON bodies are compact (`"status":"UP"`, `"total":N`) and the metric JSON has `"statistic":"VALUE","value":` in that order | C-02, C-06 |
| `jfr-hotspots.sh` passes `--stack-depth 64`, so `LinearBookSearch.search` (the 6th frame) is visible; the `jfr print` text layout parsed by awk | C-05 |
| `GC.class_histogram`, `Thread.print`, `GC.run` work through `jcmd` on macOS | C-11, C-18 |
| ZGC flags and log text (`Using The Z Garbage Collector`) on the installed JDK 21 | C-04 |
| 256 KiB blocks stay non-humongous: `retained_mib` inside 10..63 and the quarter-heap guard stops cleanly (`guard_stopped=true`, `oom_caught=false`) | C-12 |
| a heap dump is written for a caught `OutOfMemoryError` | C-17 |
| token visible in `ps eww` and in JFR environment events | C-13 |
| SIGTERM lets the JFR file be written before SIGKILL | C-20 |
