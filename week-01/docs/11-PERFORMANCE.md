# 11 - Performance

Status: GENERATED / NOT EXECUTED. This document contains no measurement. Every number is PREDICTED (derived from stated
assumptions), ILLUSTRATIVE (worked example) or ESTIMATE. Result tables are blank until you fill them on the Mac. Where a
command depends on macOS or on JDK output formats it says "verify on the Mac" and cites a check id from
[17-VERIFICATION.md](17-VERIFICATION.md) section 4. Defects and limitations are cited as "17 section 8 item N".

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (scenario commands), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md),
[19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [07-CONFIGURATION.md](07-CONFIGURATION.md),
[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (reusable model, blank templates in its section 15),
[../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) (laptop limits, file descriptors, thermals).

## 1. Purpose and the rule about numbers

The lab exists to make performance claims testable: each experiment changes one thing, keeps the workload fixed, records
the environment and repeats the run. Three rules apply to everything below.

1. Correctness assertions and performance experiments are separate. A scenario PASS is a statement about assertions, not about speed.
2. A single run is an anecdote. Report at least five repeated runs after warm-up, with the spread (min, median, max).
3. Laptop numbers inform but cannot prove production capacity (single JVM, loopback, thermal limits, a generator on the same CPU).
   See [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 14.

## 2. Workload assumptions

| Item | Assumption | Basis |
|---|---|---|
| Catalogue | 10,000 synthetic books, 100 customers, deterministic | spec fixture; `SyntheticData` |
| Traffic mix (ASSUMPTION, ILLUSTRATIVE) | 80 percent search (`/books`), 15 percent book by id, 5 percent recommendations; admin import negligible | a bookstore browse-heavy mix; invented for the lab |
| Search queries | one to three tokens from the fixture vocabulary (`garden`, `river`, `garden river`, `of the`) | S01-04, S01-07 |
| Recommendation keys | `customerId` 1..100; `session` either repeated (hit-heavy) or unique per request (miss-heavy, the leak trigger) | S01-01 |
| Think time | zero in closed-loop runs (stress); non-zero is modelled analytically (section 4) | simplicity |
| Dataset size | 10,000 books default; larger with `scripts/start.sh --seed-books N` (at most 200,000) | `CatalogStore.MAX_BOOKS` |
| Heap | 512 MiB for the server; 256 MiB for allocation experiments; 64 MiB for the OOM drill | scripts |
| Hardware | the Mac (Apple Silicon assumed); record exact model, cores, RAM, power state | section 9 header |
| Client | `LoadGenerator` on the same machine, loopback, HTTP/1.1, no TLS | ADR-010 |
| Duration | 10 s measured after 2 s warm-up for quick runs; 60 s measured for experiments | `--duration`, `--warmup` |
| Admin traffic | none during experiments (it triggers snapshot swaps and cache key changes) | invariant |

Service demand parameters that matter and are not known until measured: CPU time per search (linear and indexed), CPU time per
recommendation miss, response size, and the JIT warm-up time. Section 10 uses invented values for worked examples only.

## 3. Metrics and how to read them

| Metric | Source | Meaning and caveat |
|---|---|---|
| throughput (`throughput_rps`) | `LoadGenerator` | `measured_completed` (responses that arrived for requests STARTED inside the measured window, after warm-up) divided by `measured_seconds`. CAUTION: counts every completed HTTP response including 4xx and 5xx; timeouts and connection errors have no sample and are not in it (17 section 8 item 4, still open); use `success_2xx` as well. `sent` is different: it counts every request including warm-up |
| offered load | open mode `rate_per_sec`; closed mode unknown by design | the rate the generator tries to send; differs from completed throughput under overload |
| p50, p95, p99, max latency | `LoadGenerator` (`p50_ms` ..) | percentiles over completed measured requests only; timeouts and connection errors are not in the sample, so they are optimistic when `timeouts` or `connection_errors` is above 0; the generator now prints `percentiles_optimistic=true` when `dropped > 0` OR `timeouts + connection_errors > 0` (17 section 8 item 3, FIXED static, not executed) |
| error rate | `errors` over the measured requests | `errors` = non-2xx statuses (including `status_timeout` and `status_connection_error`) plus dropped arrivals, all counted inside the measured window except `dropped` (counted for every arrival, warm-up included, 17 section 8 item 47); do not divide by `sent` (it includes warm-up), divide by `measured_completed + timeouts + connection_errors + dropped` |
| dropped | open mode | arrivals refused because `--max-inflight` requests were outstanding; implies `percentiles_optimistic=true`; counted for the whole run including warm-up (item 47) |
| generator lag | `generator_max_lag_ms` (open mode) | worst gap between intended and actual dispatch; large means the generator, not the server, saturated |
| CPU | `top -pid PID -l 2` or `ps -o %cpu -p PID` on macOS; JFR `jdk.CPULoad` | process CPU as a percentage of one core; compare with the generator's CPU |
| heap after GC | `heap_used_mib` (forces `GC.run`), actuator `jvm.memory.used` | the live set; the trend matters, not a single reading |
| GC pauses | `-Xlog:gc*` file (`--gc-log`), actuator `jvm.gc.pause`, JFR `jdk.GarbageCollection` | count, total and max pause |
| allocation | JFR `jdk.ObjectAllocationSample`, actuator `jvm.gc.memory.allocated` | bytes per second and top sites |
| threads | `scripts/thread-dump.sh`, actuator `jvm.threads.live` | RUNNABLE, BLOCKED, WAITING counts |
| cache | `GET /cache/stats` | size, hits, misses, evictions |
| queue depth | not exposed by the application; Tomcat accept queue is invisible | state this limitation in every report |

Metric names are Micrometer defaults and UNVERIFIED on Spring Boot 4 (check C-10): `jvm.memory.used`, `jvm.gc.pause`,
`jvm.gc.memory.allocated`, `jvm.threads.live`, `http.server.requests`, `process.cpu.usage`.

## 4. Little's Law and related laws

Little's Law: L = lambda x W (average items in a stable system equals arrival rate times average time in the system). It holds for
any stable system; it is not a guarantee during overload (when arrivals exceed capacity the queue grows without bound and W is not
stationary). Companion: the utilisation law U = lambda x S (S = service demand at a resource) and the closed-system relation
N = lambda x (R + Z) (N users, R response time, Z think time).

Worked examples, all ILLUSTRATIVE (invented service times, not measurements):

| # | Question | Calculation | Result |
|---|---|---|---|
| 4.1 | Thread bound of Tomcat (200 threads) if a request takes W = 20 ms in the system | lambda_max = L / W = 200 / 0.020 | 10,000 req/s thread ceiling; CPU would bind first (4.2) |
| 4.2 | CPU bound with c = 8 cores and CPU demand S = 1 ms per indexed search | lambda_max = c / S = 8 / 0.001 | 8,000 req/s; the smaller of 4.1 and 4.2 binds |
| 4.3 | CPU bound of the linear engine with an invented S = 5 ms | 8 / 0.005 | 1,600 req/s; with 4 closed-loop users the generator offers at most 4 / 0.005 = 800 req/s |
| 4.4 | Closed loop, 4 users, no think time, R = 5 ms | lambda = N / R = 4 / 0.005 | 800 req/s |
| 4.5 | Open arrivals of 50 req/s, W = 20 ms | L = 50 x 0.020 | 1 request in flight on average |
| 4.6 | Same arrivals but W rises to 200 ms because of GC stalls | L = 50 x 0.200 | 10 requests in flight |
| 4.7 | `/lab/contend?holdMs=150` (one monitor, S01-05) | lambda_max = 1 / 0.150 | 6.7 req/s regardless of callers |
| 4.8 | 8 closed-loop users on the monitor | R = N / lambda = 8 / 6.67 | 1.2 s per request |
| 4.9 | Five connections held 200 ms each (spec example, not used by Week 01) | 5 / 0.200 | 25 per second ideal bound; Week 01 has no database pool |
| 4.10 | Leak fill time with 100 new sessions per second, 64 KiB per entry, 300 MiB of free heap | 100 x 64 KiB = 6.25 MiB/s; 300 / 6.25 | 48 s to exhaustion (ESTIMATE) |
| 4.11 | Allocation rate of the heavy S01-02 phase if it sustained 40 req/s of 50 MiB | 40 x 50 MiB | 2,000 MiB/s; the real rate is limited by CPU and GC |

What the law does not give: the service time itself. It must be measured (section 12 experiments), and it changes with load
(contention, GC, cache state).

## 5. Open versus closed workload models

| | Closed (`--users N`) | Open (`--mode open --rate R`) |
|---|---|---|
| Who sends the next request | each virtual user, after the previous response | a timer, at R per second whatever the server does |
| Offered load when the server slows | falls (users wait) | unchanged |
| What it models | a fixed pool of clients (batch workers, a terminal pool) | independent arrivals (the public internet) |
| Latency measured from | request start (the user cannot send earlier) | the INTENDED send time (queueing in the generator counts) |
| Overload visibility | hidden: throughput drops, latency rises modestly | visible: latency grows, errors, drops |
| Bounded by | `--users` 1..64 | `--rate` 1..2000 and `--max-inflight` 1..1024 (arrivals beyond it are DROPPED and counted as errors) |
| Use it for | comparing two implementations at saturation; S01-04 | finding the knee, SLO checks, burst experiments |

Rule: real users are an open population (the web), so SLO claims need open-model runs; comparisons of two code paths are easiest in
the closed model because throughput is the figure of merit.

Distinguish concurrent users, concurrent requests and requests per second: with N closed-loop users and no think time there are
N concurrent requests; in an open run the number in flight is L = lambda x W and varies. "100 concurrent users" with a 10 s think
time and 100 ms response generates about 100 / 10.1 = 9.9 requests per second (ILLUSTRATIVE), not 100 requests in flight.

## 6. Coordinated omission and generator saturation

Coordinated omission: a load generator that waits for each response before scheduling the next request stops sending during a
server stall, so the stall is recorded as one slow sample instead of the hundreds of requests that would have arrived and waited.

ILLUSTRATIVE example: 100 req/s intended, the server freezes for 1 s.

| Model | Samples during the stall | Reported tail |
|---|---|---|
| closed, 4 users | at most 4 samples of about 1 s each, then normal | p99 looks mild |
| open, latency from the intended send time | 100 requests intended during the second, latencies falling from about 1.00 s to 0.01 s, mean about 0.5 s | p99 near 1 s, as a real user population would see |

`LoadGenerator` handles this in open mode by measuring from the intended time (`intended`), by recording `generator_max_lag_ms`,
and by dropping (and counting) arrivals beyond `--max-inflight` instead of building an unbounded backlog. What it does not do:
timeouts and connection errors have no latency sample (they are flagged, not recorded), so percentiles are optimistic when they occur; the flag
`percentiles_optimistic=true` is printed when `dropped > 0` or `timeouts + connection_errors > 0` (17 section 8 item 3, FIXED static, not executed). Always read `timeouts`, `connection_errors` and
`status_*` next to the percentiles.

Generator saturation: the generator shares CPU, memory, file descriptors and the network stack with the server (ADR-010).
Signs: `generator_max_lag_ms` above a few milliseconds, throughput flat while server CPU is low, `connection_errors` above 0.
macOS terminals often start with a soft limit of 256 open files; an open-model run with many in-flight requests needs more
(check C-14). Raise it in the current shell only:

```bash
ulimit -n            # PREDICTED default on macOS: 256 (verify on the Mac)
ulimit -n 4096       # applies to this shell and its children only
```

## 7. Laptop limits and a safe ramp

Start small; stop at the first sign of trouble.

| Step | Settings | Stop and investigate if |
|---|---|---|
| 1 | closed, 1 user, 10 s | any error |
| 2 | closed, 4 users | `errors` above 0 or p99 above 1 s |
| 3 | open, 25 req/s | `dropped` above 0 or `generator_max_lag_ms` above 20 |
| 4 | open, 50, 100, 200 req/s | same as step 3, or server CPU above 90 percent |
| 5 | open, up to 500 req/s (raise `ulimit -n` first, check C-14) | `connection_errors` above 0 |
| 6 | never above `--rate 2000`, `--users 64`, `--max-inflight 1024` (hard caps in the tool) | n/a |

Keep the Mac on power, quit heavy applications, and watch for thermal throttling (see
[../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.4): a run that gets slower over repeated runs
is a thermal signal, not a code regression. All loads target `127.0.0.1` only; the generator refuses any other host.

## 8. Load commands

All commands run from `week-01` after `bash scripts/start.sh` (add `--lab` for lab endpoints and the engine override). Replace nothing: the
URLs are fixed to port 20101 (if you used `--port`, see 17 section 8 item 5: still open, `--port` is not persisted, export `BOOKNEST_PORT` instead).

| ID | Profile | Command |
|---|---|---|
| L-01 | steady reads, closed, indexed search | `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20' --users 4 --duration 60 --warmup 5` |
| L-02 | steady reads, open | `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20' --mode open --rate 100 --duration 60 --warmup 5` |
| L-03 | linear baseline (lab mode) | `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 60 --warmup 5` |
| L-04 | recommendations, hit-heavy (fixed session) | `bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=steady' --users 4 --duration 60 --warmup 5` |
| L-05 | recommendations, miss-heavy (unique session, the leak trigger) | `bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=u-{n}' --users 4 --requests 3000 --duration 120` |
| L-06 | burst: a short high-rate open run | `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=the&limit=20' --mode open --rate 500 --duration 10 --warmup 0 --max-inflight 512` |
| L-07 | book by id | `bash scripts/load.sh --url 'http://127.0.0.1:20101/books/{c}' --users 4 --duration 30 --warmup 5` (`{c}` is 1..100, always a valid id; `{n}` would run past 10,000 and return 404) |
| L-08 | allocation pressure | `bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=256&count=200' --users 4 --requests 400 --duration 180 --timeout-ms 20000` |
| L-09 | lock contention | `bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/contend?holdMs=150' --users 8 --duration 8 --warmup 0` |
| L-10 | G1 versus ZGC service | start with `--gc g1` or `--gc zgc`, then L-01 and L-05 with `--gc-log .run/logs/svc-<gc>.log` |
| L-11 | GC standalone comparison | `bash scripts/gc-compare.sh --seconds 60 --heap 512m --live-mb 128 --threads 2` |
| L-12 | lookup benchmark | `bash scripts/lookup-bench.sh --size 10000 --lookups 2000 --rounds 10` |
| L-13 | platform versus virtual threads | `bash scripts/start.sh --vthreads` then L-01, L-02 (check C-16) |
| L-14 | recovery after burst | L-06, then L-01 at once; compare p99 of the second run with the pre-burst L-01 |

Parameters of the generator (from `LoadGenerator`): `--url` required; `--mode closed|open` (default closed); `--users` 1..64
(default 4); `--rate` 1..2000 (default 50); `--duration` 1..300 s (default 10); `--warmup` 0..60 s (default 2, or 0 with
`--requests`); `--requests` 1..1,000,000 (closed only); `--timeout-ms` 100..60000 (default 5000); `--max-inflight` 1..1024
(default 256). Placeholders: `{n}` sequence number, `{c}` customer id `1 + (n mod 100)`. Output keys: `mode`, `sent`,
`measured_completed`, `success_2xx`, `errors`, `dropped`, `timeouts`, `connection_errors`, `measured_seconds`, `throughput_rps`,
`p50_ms`, `p95_ms`, `p99_ms`, `max_ms`, `generator_max_lag_ms`, optional `percentiles_optimistic`, and one `status_*` line per
status (`status_connection_error`, `status_timeout` for the two non-HTTP outcomes). `sent` counts every request including warm-up; every other count covers the measured window only. Numbers are printed with `Locale.ROOT` (dot decimal separator). Exit status is 0 even when errors occurred; read `errors`.

Collect server-side evidence in parallel in a second terminal:

```bash
PID="$(sed -n '1p' .run/booknest.pid)"
top -pid "$PID" -l 30 -stats pid,cpu,mem,threads        # macOS; one sample per second for 30 s
curl -s http://127.0.0.1:20101/cache/stats
curl -s 'http://127.0.0.1:20101/actuator/metrics/process.cpu.usage'
bash scripts/thread-dump.sh
```

## 9. Blank result templates

Run header (one per run; follows the shape of the reusable template in
[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 15):

| Field | Value |
|---|---|
| Run id | |
| Date and time | |
| Scenario or experiment id (L-xx, E-xx) | |
| Hardware (model, chip, cores, RAM) | |
| Power state, other load, thermal state | |
| macOS version | |
| JDK vendor and version (`java -version`) | |
| Spring Boot version (from the build) | |
| Collector and flags (G1, ZGC, heap) | |
| Platform or virtual threads | |
| Dataset (books, customers) | |
| Warm-up (s), measured duration (s) | |
| Model (closed users or open rate), `max-inflight`, timeout | |
| Cache mode and bounds | |
| `ulimit -n` | |
| Code revision or file timestamps (`target/booknest.jar`) | |

Results (one row per repeated run):

| Run | Offered load | `sent` | `success_2xx` | `errors` | `dropped` | `timeouts` | throughput (req/s) | p50 ms | p95 ms | p99 ms | max ms | generator lag ms | server CPU % | generator CPU % |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | | | | | | | |
| 2 | | | | | | | | | | | | | | |
| 3 | | | | | | | | | | | | | | |
| 4 | | | | | | | | | | | | | | |
| 5 | | | | | | | | | | | | | | |
| median | | | | | | | | | | | | | | |

Saturation and resource evidence:

| Run | heap after GC (MiB) | GC count | GC pause total ms | GC pause max ms | allocation rate MiB/s | threads BLOCKED | `jvm.threads.live` | cache size | evictions |
|---|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | | |

Before and after (same workload, one changed variable):

| Metric | Before | After | Change | Verdict (improvement, regression, noise) |
|---|---|---|---|---|
| throughput | | | | |
| p99 | | | | |
| CPU per request | | | | |
| heap after GC | | | | |
| errors | | | | |

Assumption register:

| Assumption | Value | Source | Status (PREDICTED, ESTIMATE, MEASURED) |
|---|---|---|---|
| CPU per indexed search | | | |
| CPU per linear search | | | |
| CPU per recommendation miss | | | |
| response size per search | | | |

## 10. Predicted behaviour (from the code, not measured)

| Question | Prediction and reasoning | Experiment |
|---|---|---|
| Indexed vs linear search throughput | indexed is higher by an order of magnitude or more: linear tokenises 10,000 books per query (string work and allocation), indexed does two hash lookups, one merge and a sort of the small match list. The gap shrinks for very common tokens (`the`) because the sort of m matches dominates | E-01, S01-04 |
| Empty query | indexed is NOT fast: it scans and sorts all 10,000 books (`SearchOrdering.page` copies and sorts), so `q=` costs about as much as a linear query without tokenising | E-02 |
| Recommendation hit versus miss | a hit is a hash lookup under one lock; a miss computes the top-k over 10,000 books with a bounded heap (O(N log k)) and allocates the 64 KiB padding | E-03 |
| Bounded cache under unique sessions | memory stays flat, CPU per request equals the miss cost; the bound limits memory, not CPU | E-03, S01-01 |
| Single-lock caches | `synchronized` on every operation limits scalability at high core counts, but the critical sections are O(1) so contention is low at laptop concurrency | E-04 |
| G1 versus generational ZGC | pauses: ZGC lower; throughput: G1 possibly higher on a small heap; direction can reverse | E-05, S01-03 |
| Virtual threads | no benefit for CPU-bound search; possible benefit when threads block (not the case here); `/lab/contend` still serialises on the monitor and can pin carriers on Java 21 | E-07 |
| Import under read load | readers never block (volatile read of an immutable snapshot); the import itself costs O(N) to rebuild the index, with a short memory spike of roughly one extra snapshot | E-10 |
| JFR overhead | default settings small; `profile` settings more (ESTIMATE one to a few percent, UNVERIFIED) | E-12 |

## 11. Resource constraints

| Resource | Constraint in Week 01 | Where it shows |
|---|---|---|
| CPU | shared by server, generator, JIT and GC threads | `top`, JFR `jdk.CPULoad`; generator lag |
| Memory | heap `-Xms=-Xmx` (512 MiB default); leak scenario retains about 190 MiB; the OOM drill uses a 64 MiB heap; import holds a 5 MiB body plus parse structures plus a second snapshot | `heap_used_mib`, GC log |
| Disk | `.run/` logs, JFR recordings (tens of MiB with `profile`), the heap dump (up to the heap size), result files; the app uses no disk at runtime otherwise | `du -sh .run` |
| Network | loopback only; response sizes: a 20-item search page is a few KiB (ESTIMATE) | not a bottleneck on loopback |
| Threads | Tomcat 200 platform threads (`server.tomcat.threads.max`), accept queue 100, 8192 connections (`application.properties` lines 13-15) | `jvm.threads.live`, thread dump |
| Connections / file descriptors | one socket per in-flight request; macOS soft limit (C-14) | `connection_errors` |
| Connection pools | none (no database); the Tomcat thread pool is the analogue of a pool bound, see 4.1 | [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |

## 12. Tuning experiments

Method: one variable per experiment; same workload, dataset and machine state; at least five repeated runs after warm-up; report
the spread; label direction as PREDICTED until measured; record regressions as honestly as improvements. Each experiment
fills sections 9 templates.

| ID | Question | Variable (control vs variant) | Command (working directory `week-01`) | Primary metrics | PREDICTED direction | Risk or trade-off to record |
|---|---|---|---|---|---|---|
| E-01 | How much does the inverted index buy? | `engine=linear` vs `engine=indexed` | start `--lab`; L-03 then L-01 | throughput, p99, CPU per request, allocation | indexed much higher throughput, lower CPU and allocation | order effect (JIT warm-up); cost of building the index at start and at every import |
| E-02 | Is the empty query a hidden hotspot? | `q=garden` vs `q=` (limit 100) | `--url 'http://127.0.0.1:20101/books?q=&limit=100'` with `--users 4` | throughput, p99, allocation | empty query much slower than a selective query; close to linear scan cost | an attacker or a careless UI can request it cheaply (17 section 8 item 11) |
| E-03 | What does the bounded cache cost under unique sessions? | hit-heavy (L-04) vs miss-heavy (L-05) | L-04 then L-05 on the bounded default | throughput, p99, evictions, heap after GC | miss-heavy slower; heap flat; evictions rise | the bound caps memory not CPU (17 section 8 item 12); concurrent requests for one missing key all recompute because there is no stampede protection (item 40) |
| E-04 | Does one lock limit the cache? | `--users 1,2,4,8,16,32` on L-04 | repeat L-04 with each user count | throughput scaling | near-linear to the core count, then flat | single-lock design; compare with a striped cache later (ADR-006) |
| E-05 | G1 versus generational ZGC on the service | `--gc g1` vs `--gc zgc` | L-10 | p99, max, GC pause total, throughput, CPU | ZGC lower pauses; G1 possibly higher throughput | ZGC memory overhead; flags valid for Java 21 only (C-04) |
| E-06 | Heap size sensitivity | `--heap 256m`, `512m`, `1g`, `2g` | `bash scripts/start.sh --heap 256m` then L-05 | GC count, pause total, heap after GC | smaller heap gives more frequent GC; leak-free run stays flat | too small a heap risks OOM with the leaky cache; record any error |
| E-07 | Platform versus virtual threads | default vs `--vthreads` | L-13 | throughput, p99, thread count in dump | CPU-bound search shows no gain; contention (`/lab/contend`) unchanged | pinning on `synchronized` in Java 21; check C-16 that the property took effect |
| E-08 | Tomcat thread pool size | `server.tomcat.threads.max` 20, 50, 200 via program argument `--server.tomcat.threads.max=50` | start the jar by hand (see the note below) then L-06 | p99, errors, queueing | smaller pool queues earlier on a burst; CPU-bound work gains nothing from more threads than cores | requires a manual JVM start because `start.sh` has no passthrough |
| E-09 | Padding size effect on GC | `booknest.cache.padding-bytes` 0, 16384, 65536, 262144 via `BOOKNEST_CACHE_PADDING_BYTES` in `.env` | L-05 with each value | heap after GC, GC pause total | heap after GC scales with padding times entries; GC cost rises | the value is exported to every script (`test.sh` unsets it for the tests, 17 section 8 item 6 FIXED static, not executed); padding x `max-entries` is unchecked: 500 entries x 1 MiB would retain about 500 MiB (17 section 8 item 39, OPEN), so keep it well below the heap |
| E-10 | Import under read load | none vs one `seed.sh --import` per 10 s during L-02 | run L-02 and, in a second terminal, `bash scripts/seed.sh --import` repeatedly (idempotent after the first) | p99 during the import, heap spike | no reader blocking; a small p99 bump from GC and CPU of the rebuild | the first import is the only one that rebuilds (later ones accept 0 rows and do not swap) |
| E-11 | Seed size scaling | `--seed-books 10000`, `50000`, `200000` | `bash scripts/start.sh --seed-books 50000` then L-01 and L-03 | linear throughput falls with N; indexed stays almost flat; start-up time and heap grow | more heap and start time; at 200,000 books the snapshot is large | `--heap 512m` may be tight at 200,000 books: watch for OOM |
| E-12 | JFR overhead | no JFR vs `--jfr` (profile settings) | L-01 twice | throughput, p99 | small reduction with profile settings | recordings contain the environment, including the admin token (C-13) |
| E-13 | Keep-alive and connection reuse | default HTTP/1.1 client; compare closed vs open at the same effective rate | L-01 vs L-02 | latency, `connection_errors` | similar median; open shows higher tail near saturation | the generator is `java.net.http`; behaviour is not curl's |
| E-14 | Limit and offset cost | `limit=20` vs `limit=100`, `offset=0` vs `offset=10000` on `q=the` | change the URL in L-01 | throughput, allocation | cost dominated by matching and sorting, not by page size | offset 10,000 on a small result returns an empty page quickly |
| E-15 | GC log decoration overhead | none vs `--gc-log` | L-01 twice | throughput | negligible | disk growth in long runs |

Note on E-08 (manual start, no token on a command line; the JVM is launched in the foreground in its own terminal and stopped with
Ctrl-C, so it does not use the pid file):

```bash
java -Xms512m -Xmx512m -jar target/booknest.jar --server.tomcat.threads.max=50
```

Admin endpoints stay disabled in that process (no token), which is fine for read experiments.

Decision criteria after an experiment: report the median and the spread; call a difference real only when the ranges do not overlap
across at least five runs; compare p99 at equal offered load, never at equal user count only; record the CPU of the generator; and
note any change that made one metric better and another worse.

## 13. Interpretation guide

| Symptom | Probable cause | Next step |
|---|---|---|
| throughput flat, server CPU low, generator CPU high | generator saturation | lower the rate, reduce `--max-inflight`, check `generator_max_lag_ms` |
| throughput flat, CPU high on all cores | CPU saturation in the application | JFR CPU samples (S01-04), then algorithm |
| p99 spikes at regular intervals | GC pauses or safepoints | GC log, `jdk.GarbageCollection` |
| heap after GC rising with request count | retention (leak) | cache stats, class histogram (S01-01) |
| latency rises but CPU low, many BLOCKED threads | lock contention | thread dump (S01-05) |
| first seconds slower | JIT warm-up | raise `--warmup`, repeat |
| each repeated run slower | thermal throttling or heap growth | wait, check power and `heap_used_mib` |
| `connection_errors` above 0 | descriptor limit or server refused | `ulimit -n`, lower rate (C-14) |
| `errors` above 0 with `status_503` or 4xx | misuse or rate limits (none exist) | read `status_*`; a 404 on `/books/{n}` means the id is out of range |

## 14. Correctness gates for every performance run

A performance number is only valid if the run also passes its correctness gates:

1. `errors=0` unless the experiment is about errors.
2. The search equivalence holds (S01-07 or `SearchEquivalenceTest`) before comparing linear and indexed.
3. `GET /cache/stats` shows `size <= maxEntries` for the bounded cache.
4. The jar under test is current: `scripts/lib.sh` warns when sources are newer than `target/booknest.jar`; rebuild with
   `bash scripts/_mvn.sh -q -DskipTests package` before measuring.
5. No import ran during the measured window (it changes the catalogue version and every recommendation key).

## 15. Known measurement defects and limitations

Cross-reference to [17-VERIFICATION.md](17-VERIFICATION.md) section 8: item 3 (timeouts absent from percentiles; now flagged, FIXED static, not executed), item 36 (measured-window accounting, FIXED), item 47 (dropped counted outside the window), item 4 (throughput counts
non-2xx), item 5 (`--port` not propagated to other scripts), item 9 (heap metric JSON order), item 20 (generator saturation and descriptor
limits), item 21 (GcWorkload histogram buckets and bean names), item 22 (hand-written lookup harness), item 29 (laptop, loopback, thermal).
