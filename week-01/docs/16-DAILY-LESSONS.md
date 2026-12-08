# 16 - Daily Lessons (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Every command below was written but never run. Every output is a PREDICTION from reading the code, labelled PREDICTED, ESTIMATE or UNVERIFIED; where a command depends on macOS, JDK output formats or Spring Boot 4 behaviour it is marked "verify on the Mac". Measurement tables are blank. Learning mastery is a separate status from generation (see [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md)); nothing here is complete until you have done the work.

Six sessions of 90 minutes plus one optional revision day. Every session has the same five blocks:

| Block | Minutes | Purpose |
|---|---|---|
| Concepts | 20 | Specific reading, then say the idea in your own words |
| Design | 20 | A paper or Markdown exercise that produces an artefact |
| Code | 30 | Exact commands and file reading in this repository |
| Failure simulation | 10 | A bounded, safe fault and its diagnosis |
| Communication and interview | 10 | Speak the answer aloud; use [13-QUESTIONS.md](13-QUESTIONS.md) |

## How to use this file

1. Working directory is `week-01` for every command unless stated. From the repository root run `cd "week-01"`. The parent folder name contains a space, so quote any path you type that includes it.
2. Core work is exactly the five blocks (90 minutes). Optional extended exercises are listed separately at the end of each day. They are NOT part of the 90 minutes and do not pretend to fit: several scenarios take minutes each (start-up, load, shutdown), and Maven's first download needs internet and time. Do them on another day or skip them.
3. Setup is not counted in the session. Before Day 1 follow [02-SETUP.md](02-SETUP.md): Java 21 on `PATH`, Maven 3.9.x, curl, a first successful `bash scripts/test.sh` (68 tests predicted, see [10-TESTING.md](10-TESTING.md) and check C-03 in [17-VERIFICATION.md](17-VERIFICATION.md)). If the first build has not been done, do it before the session, not inside it.
4. Only one lab runs at a time. Port 20101 must be free. End every day with `bash scripts/stop.sh`.
5. `.run/` holds logs, JFR files, heap dumps and the per-run admin token. Treat it as sensitive; delete what you do not need (Revision day shows the explicit reset).
6. Never put the admin token on a command line. The scripts read it from `.run/admin-token` themselves.
7. Keep a notebook. At the end of each session write three lines: what I predicted, what happened (or "not run"), what I would check next.

Useful shell helper used on several days (copy into your terminal, not into a file):

```bash
PID="$(sed -n '1p' .run/booknest.pid)"
```

Reading references that exist outside this repository (look them up; they are standard): the Java Language Specification chapter 17 (threads, locks, happens-before); Joshua Bloch, Effective Java, Items 7, 17 and 78; Brian Goetz et al., Java Concurrency in Practice, chapter 3 (safe publication); JEP 248 (G1 as default), JEP 328 (Flight Recorder), JEP 439 (Generational ZGC), JEP 444 (Virtual Threads); Gil Tene's talk on measuring latency (coordinated omission).

## Day 1

Theme: orientation, the JVM process, immutability and safe publication.

Goal: leave able to draw what lives in memory after start-up, say why a request thread can read the catalogue without a lock, and show that the secure defaults hold.

Prerequisites: setup done, tests green once, nothing on port 20101.

### Concepts (20 minutes)

Read, in this order, and keep to the clock:
1. [../README.md](../README.md), business story and architecture summary (5 min).
2. [04-CONCEPTS.md](04-CONCEPTS.md): the sections on the JVM architecture, class loading (loading, linking, initialisation), heap versus stack, and immutability (10 min).
3. Source: `src/main/java/com/senior/booknest/catalog/Book.java` (a record), `CatalogSnapshot.java` (final fields, `List.copyOf`, unmodifiable maps, index arrays), the Javadoc of `CatalogStore.java` (5 min).

Be able to say: a class is loaded when first used, linked, then initialised; objects live on the heap, local variables and call frames on thread stacks; a snapshot is immutable so any number of threads may read it; one volatile write publishes a new snapshot.

### Design (20 minutes)

Artefact: one page in your notebook.
1. Draw the heap after start-up: 10,000 `Book` records, an id map, a SKU set, an inverted index (token to `int[]`), 100 customers, an empty cache, Spring beans. Mark which objects are immutable.
2. ESTIMATE the catalogue memory: assume about 350 bytes per book including strings, map entries and index share, so about 3.5 MB; write your own assumption beside the number. It is a guess to be compared with a heap histogram on Day 3.
3. Write the Context and Decision paragraphs of ADR-004 from memory in five sentences each, then compare with [adr/ADR-004-immutable-snapshot-copy-on-write.md](adr/ADR-004-immutable-snapshot-copy-on-write.md).

### Code (30 minutes)

Start the service and walk the request path.

```bash
bash scripts/start.sh --heap 512m
bash scripts/health.sh
curl -s 'http://127.0.0.1:20101/books?q=garden&limit=2'
curl -s http://127.0.0.1:20101/books/1
curl -s 'http://127.0.0.1:20101/recommendations?customerId=1&session=day1'
curl -s 'http://127.0.0.1:20101/recommendations?customerId=1&session=day1'
curl -s http://127.0.0.1:20101/cache/stats
```

Expected (PREDICTED; JSON field order and spacing may differ, check C-02): `health.sh` prints `HEALTHY`; book 1 has sku `BN-000001`; the first recommendation response contains `"cacheHit":false`, the second `"cacheHit":true`; the stats show mode `bounded`, `maxEntries` 500, `size` 1, `hits` 1, `misses` 1, `evictions` 0.

Inspect the process with the JDK tools:

```bash
PID="$(sed -n '1p' .run/booknest.pid)"
jcmd "$PID" VM.flags
jcmd "$PID" GC.heap_info
jcmd "$PID" VM.classloader_hierarchy
```

Expected (PREDICTED, verify on the Mac): flags show `MaxHeapSize=536870912` (512 MiB) and `UseG1GC`; heap info shows G1 regions; the class loader hierarchy lists the boot, platform and application loaders and the Spring Boot launcher loader. Check C-11 covers `jcmd` attach on macOS.

Hand check (compute before calling the API): by the formulas in `SyntheticData`, book id 1 is "The Silent Garden" by Ada Archer, FICTION, year 1950, price 799, rating 20; book id 8 is "Garden of the Winter" by Hana Archer, COOKING, year 1999, price 1716, rating 49 (hand-derived from the code, verify both):

```bash
curl -s http://127.0.0.1:20101/books/1
curl -s http://127.0.0.1:20101/books/8
```

If they differ from the hand computation, find your arithmetic error or a code difference and write it down.

Read next, with the running service still up: `BookController.search` (validation order: query length, genre, numeric limits, engine override), `RecommendationController`, `ApiExceptionHandler` (one error shape, no stack traces).

If setup already ran the tests you may run one class (about a minute after the first build, ESTIMATE):

```bash
bash scripts/_mvn.sh test -Dtest=SyntheticDataTest
```

Expected: 7 tests, 0 failures (PREDICTED).

### Failure simulation (10 minutes)

Secure defaults refusing unsafe requests (the service from the Code block is still running).

```bash
bash scripts/stop.sh
bash scripts/start.sh --leaky
```

Expected: the second command fails immediately with a message that `--leaky` is a lab-only flawed baseline and needs `--lab`; nothing is started. Now restart normally and probe:

```bash
bash scripts/start.sh --heap 512m
curl -i -X POST http://127.0.0.1:20101/admin/cache/clear
curl -i 'http://127.0.0.1:20101/lab/cpu?n=5'
curl -i 'http://127.0.0.1:20101/books?q=garden&engine=linear'
curl -i http://127.0.0.1:20101/actuator/env
```

Expected (PREDICTED): 401 with error `unauthorized` (a token exists but none was presented); 404 for `/lab/cpu` (the controller bean does not exist outside lab mode); 400 `invalid_parameter` for the engine override; 404 for `/actuator/env`. In every body there is no stack trace and no class name. Note: the 503 `admin_disabled` response appears only when no token is configured at all, which the test `SecureDefaultsApiTest` covers because `start.sh` always generates a token.

### Communication and interview (10 minutes)

Say aloud, two minutes each: Q8 (snapshot plus volatile) and Q20 (what breaks without `volatile`) from [13-QUESTIONS.md](13-QUESTIONS.md). Then write five lines: "what is immutable here and why that makes reads safe".

### Expected learning

- You can name the memory areas and where BookNest's data lives.
- You can explain publication through a volatile reference and why final fields matter.
- You know the layered refusals (bounded cache default, lab flag, token, media type) and which test covers each.

### Homework (45 to 60 minutes, outside the session)

1. Read `CatalogStore.importCsv` and write, in your own words, the order of events when two imports run at once.
2. Read `SyntheticDataTest` (7 tests) and list which property each protects.
3. Write a half-page "what I would change to run two replicas" and keep it for Day 6.

### Optional extended exercises (not in the 90 minutes)

- E1.1 (20 min): start with `-Xlog:class+load` appended manually to see classes loading: copy the java command from `scripts/start.sh` into a scratch terminal, add `-Xlog:class+load:file=.run/classload.log`, and count lines for `com.senior.booknest` classes. (Not a script feature; manual, UNVERIFIED output format.)
- E1.2 (30 min): run all 68 tests and read the Surefire summary: `bash scripts/test.sh`.

Cleanup: `bash scripts/stop.sh`.

## Day 2

Theme: complexity and Java 21 collections, from scan to hash to inverted index.

Goal: predict and then observe why a hash lookup beats a scan, why an inverted index beats re-tokenising, and why identical results are a property you can test.

Prerequisites: Day 1 done; app stopped.

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): collections (ArrayList, HashMap internals: table, load factor 0.75, treeified buckets), complexity and constants, JIT warm-up (10 min).
2. Source: `Tokens.java`, `LinearBookSearch.java`, `IndexedBookSearch.java`, `SearchOrdering.java` (10 min).

Be able to say: ArrayList index is O(1), contains is O(N); HashMap get is expected O(1); the index maps each token to ascending positions; intersect smallest list first; both engines share one tokenizer and one ordering, so results are identical by construction.

### Design (20 minutes)

Artefact: a table in your notebook.
1. Build by hand the inverted index of six invented books (titles and authors of your choice, three tokens each). Write the posting lists and the intersection for a two-word query.
2. Write the cost model of the linear engine as operations: books x tokens per book x (substring + lowercase + list add). ESTIMATE the cost for 10,000 books at about 6 tokens each: 60,000 token objects per query.
3. List three cases where an index is not worth it (tiny N, rare queries, high update rate) and one where it breaks (prefix search). Compare with ADR-005 options in [adr/ADR-005-inverted-index-vs-linear-scan.md](adr/ADR-005-inverted-index-vs-linear-scan.md).

### Code (30 minutes)

Observe equivalence manually (lab mode enables the engine override):

```bash
bash scripts/start.sh --heap 512m --lab
curl -s 'http://127.0.0.1:20101/books?q=garden+river&limit=3&engine=linear' > .run/linear.json
curl -s 'http://127.0.0.1:20101/books?q=garden+river&limit=3&engine=indexed' > .run/indexed.json
diff <(sed 's/"engine":"linear"/"engine":"X"/' .run/linear.json) <(sed 's/"engine":"indexed"/"engine":"X"/' .run/indexed.json) && echo IDENTICAL
bash scripts/stop.sh
```

Expected: `IDENTICAL` (PREDICTED; works in bash and zsh). Then the scripted equivalence over 14 queries (S01-07; about a minute, ESTIMATE):

```bash
bash scripts/run-scenario.sh S01-07
```

Expected: for each query one line with equal totals and 56 assertions in total (four per query, including two "total is numeric" checks), `ASSERTIONS: pass=56 fail=0` and `RESULT: PASS` (PREDICTED). Then the lookup benchmark:

```bash
bash scripts/lookup-bench.sh
```

Expected (PREDICTED): three groups of keys `arraylist_scan_ns_per_lookup_*`, `hashmap_get_ns_per_lookup_*`, `arraylist_index_ns_per_lookup_*`, a checksum line and the note that the numbers are indicative. The scan should be far slower than the hash lookup; do not expect a particular ratio (an ESTIMATE of hundreds-fold at N = 10,000 follows from about 5,000 string comparisons per scan; your number may differ widely). Record min, mean and max in this blank table:

| Run | scan ns (mean) | hash ns (mean) | index ns (mean) | Machine and JDK |
|---|---|---|---|---|
| 1 | blank | blank | blank | blank |
| 2 | blank | blank | blank | blank |

### Failure simulation (10 minutes)

Two safe "bad inputs" and one measurement failure.

```bash
bash scripts/start.sh --heap 512m --lab
curl -s 'http://127.0.0.1:20101/books?q=!!!&limit=2'
curl -i 'http://127.0.0.1:20101/books?q=garden&offset=10001'
curl -i 'http://127.0.0.1:20101/books?q=garden&engine=bogus'
bash scripts/stop.sh
bash scripts/lookup-bench.sh --size 100 --lookups 1 --rounds 1
```

Expected (PREDICTED): the punctuation-only query tokenises to nothing and matches every book (`total` 10000) in both engines, which is documented behaviour; offset 10001 gives 400 `invalid_parameter` (maximum 10,000); an unknown engine gives 400. The tiny benchmark prints very small, noisy or zero nanosecond figures: timer granularity, JIT warm-up and one round make it meaningless, which is why the harness repeats rounds and a real decision would use JMH (ADR-009).

### Communication and interview (10 minutes)

Aloud: Q9 (why an inverted index) and Q16 (intersect two sorted arrays; write it on paper). Then explain to an imaginary product owner, in three sentences without jargon, why the search got faster and why you are sure the answers did not change.

### Expected learning

- You can state complexity with constants and know when asymptotics mislead.
- You understand shared tokenizer and ordering as the mechanism of equivalence.
- You know why a hand-written benchmark needs warm-up, repetition and a checksum.

### Homework (45 to 60 minutes)

1. Predict, then verify with `curl` on a lab-mode service, the `total` for `q=the`: three of four title templates contain "the", so about 7,500 of 10,000 (ESTIMATE); compute the exact number if you can.
2. Write five more queries you would add to S01-07 and predict any that could expose a difference (hint: case, digits, repeated words, punctuation, offsets).
3. Read `SearchEquivalenceTest` (8 tests) and mark which of your five queries it already covers.

### Optional extended exercises (not in the 90 minutes)

- E2.1 (20 min): run only the equivalence unit test: `bash scripts/_mvn.sh test -Dtest=SearchEquivalenceTest`; expect 8 tests.
- E2.2 (30 min): run `bash scripts/lookup-bench.sh --size 100000 --lookups 500 --rounds 5` and note how the scan time scales with N.
- E2.3 (40 min): write a JMH-style plan (no code) for the same comparison and list what it fixes.

Cleanup: `bash scripts/stop.sh` (already stopped), optionally `rm -f .run/linear.json .run/indexed.json`.

## Day 3

Theme: heap, reachability, the bounded cache and a controlled OutOfMemoryError.

Goal: diagnose a leak with evidence (heap after GC, histogram, counters), see the fix, and rehearse an out-of-memory event in a disposable JVM.

Prerequisites: Day 2 done; app stopped.

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): the heap (G1 regions, young and old), reachability and GC roots, live set, leaks as unintended reachability, humongous objects, `OutOfMemoryError` flavours (10 min).
2. Source: `RecommendationService.recommend` (key and padding), `LeakyRecommendationCache`, `BoundedRecommendationCache`, `CacheConfig`; Effective Java Item 7 (eliminate obsolete object references) (10 min).

Be able to say: a leak is memory still reachable that the program will never use again; heap after a forced GC separates leak from garbage; the cache key includes a client-controlled `session`, which is why the leak is reproducible.

### Design (20 minutes)

Artefact: sizing sheet.
1. Entry size: padding 65,536 bytes plus 16 bytes array header plus key string, list and record (ESTIMATE 300 bytes) is about 65,850 bytes. Bounded: 500 entries is about 31.4 MiB. Leaky: 1,000 sessions is about 62.8 MiB; 3,000 is about 188 MiB.
2. Heap 512 MiB with about 80 MiB baseline (ESTIMATE): at roughly 0.0628 MiB per entry the leaky cache would exhaust the heap near 6,900 entries in theory; G1 needs headroom, so write "5,000 to 6,500 (ESTIMATE)". At 20 new sessions per second that is about 4 to 5 minutes (ILLUSTRATIVE).
3. Design a byte-based bound: weigh each entry, evict until the sum is under a budget. List what that adds (weigher, tests) and compare with ADR-006 options in [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md).

### Code (30 minutes)

Leaky phase (the flawed baseline is lab only):

```bash
bash scripts/start.sh --heap 512m --lab --leaky
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=leaky-{n}' --users 4 --requests 1000 --duration 60 --timeout-ms 10000
curl -s http://127.0.0.1:20101/cache/stats
PID="$(sed -n '1p' .run/booknest.pid)"
jcmd "$PID" GC.run
jcmd "$PID" GC.class_histogram | sed -n '1,8p'
curl -s 'http://127.0.0.1:20101/actuator/metrics/jvm.memory.used?tag=area:heap'
bash scripts/stop.sh
```

Expected (PREDICTED): load output with `errors=0`; stats mode `leaky`, `size` 1000, `maxEntries` -1, `evictions` 0, `misses` 1000, `hits` 0; histogram top rows show `[B` (byte arrays) with at least 1,000 instances and about 65.5 million bytes (1,000 x 65,552), plus `CachedRecommendation` count 1000 (`GC.class_histogram` triggers a full GC first, so only live objects appear; verify on the Mac, check C-11); heap used after the forced collection in the order of 100 MiB or more (ESTIMATE). Bounded phase:

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=bounded-{n}' --users 4 --requests 1000 --duration 60 --timeout-ms 10000
curl -s http://127.0.0.1:20101/cache/stats
PID="$(sed -n '1p' .run/booknest.pid)"
jcmd "$PID" GC.run
jcmd "$PID" GC.class_histogram | sed -n '1,8p'
bash scripts/stop.sh
```

Expected (PREDICTED): mode `bounded`, `size` 500, `evictions` 500 (1,000 puts minus the bound), about 32.8 million bytes in `[B` from the cache (500 x 65,552) plus other arrays. Fill the blank table:

| Phase | cache size | evictions | `[B` bytes in histogram | heap after GC (MiB) |
|---|---|---|---|---|
| leaky | blank | blank | blank | blank |
| bounded | blank | blank | blank | blank |

### Failure simulation (10 minutes)

Controlled out-of-memory in a disposable 64 MiB JVM (scenario S01-08):

```bash
bash scripts/oom-drill.sh
```

Expected (PREDICTED; a full run takes seconds): lines `max_heap_mib=64`, `oom_caught=true`, `retained_mib` between 10 and 63 (the scenario asserts that wide band; the drill allocates 256 KiB blocks, which are below half a G1 region and therefore ordinary objects, but young-generation sizing and region layout still keep the figure below 64, check C-12), `jvm_alive_after_oom=true`, `jvm_exit_status=0`, `heap_dump=.run/oom-drill/` followed by a `java_pid` file name with a size, then the guarded variant lines (prefixed `guard_`: `guard_budget_mib` about 16, a quarter of the heap, `guard_stopped=true`, `guard_oom_caught=false`, `guard_retained_mib` about 16) and `drill_checks=PASS`. A heap dump is written even though the error is caught (check C-17). Delete the dump:

```bash
rm -f .run/oom-drill/*.hprof
```

Heap dumps are sensitive in general; this one holds only empty byte arrays, but the habit matters. Disk need about 100 to 200 MiB while it exists (ESTIMATE).

### Communication and interview (10 minutes)

Aloud: Q1 (diagnose a steadily growing heap) and Q5 (first five actions after an out-of-memory). Then write the first status message of an incident ("investigating, impact, next update") following [15-LEADERSHIP.md](15-LEADERSHIP.md) section on incident communication.

### Expected learning

- Leak versus large cache, with three independent pieces of evidence.
- Why bounding by count is not bounding by bytes.
- What an OOM drill does and how to handle the dump safely.

### Homework (45 to 60 minutes)

1. Compute the leak time for a service with 50 new sessions per second and a 2 GiB heap (state assumptions).
2. Review `CacheConfig` and write the unit test list that proves the leaky mode cannot start without lab mode (compare with `configurationHonoursModeAndGuardsTheLeakyBaseline`).
3. Note one risk: `booknest.cache.padding-bytes` may be up to 1,048,576 and `max-entries` has no upper bound in code; compute the memory of 500 entries at maximum padding (about 500 MiB) and say what you would validate.

### Optional extended exercises (not in the 90 minutes)

- E3.1 (5 to 10 min): the full scenario with its assertions, `bash scripts/run-scenario.sh S01-01` (3,000 sessions per phase, two start-ups; ESTIMATE 3 to 6 minutes).
- E3.2 (20 min): start with `--seed-books 50000` and compare heap after GC with the default 10,000 to calibrate the Day 1 estimate.
- E3.3 (20 min): run S01-08 again with the disk monitor open and note the dump size.

Cleanup: `bash scripts/stop.sh`; `rm -f .run/oom-drill/*.hprof`.

## Day 4

Theme: allocation pressure and garbage collectors (G1 and generational ZGC).

Goal: tell allocation pressure from a leak, read a GC log, and run a fair, bounded comparison without declaring a winner in advance.

Prerequisites: Day 3 done; app stopped.

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): the generational hypothesis, TLABs, young collections, G1 (regions, mixed collections, humongous objects), ZGC (concurrent, generational mode in Java 21), allocation rate, pause versus throughput (10 min).
2. Source: `GcWorkload.java` header and loop, `LabController.allocate`; JEP 248 and JEP 439 summaries (10 min).

Be able to say: high allocation with a small live set means frequent cheap young collections; pause time is not latency; Java 21 ZGC flags are `-XX:+UseZGC -XX:+ZGenerational`.

### Design (20 minutes)

Artefact: an experiment plan.
1. Variables: collector (G1, generational ZGC); controls: heap 512 MiB, live set 128 MiB, 2 worker threads, 10 seconds; metrics: operations per second, op-latency histogram bound (p99 and max, as power-of-two upper bounds), pause lines in the GC log; repetitions: at least 3, report min, median, max.
2. Hypotheses (write before running): H1 ZGC pauses shorter than G1; H2 ZGC throughput lower on this small heap; H3 neither difference is large at 512 MiB. Say what result would falsify each.
3. Decision rule: what difference would make you switch the default? Compare with [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md).

### Code (30 minutes)

```bash
bash scripts/gc-compare.sh --seconds 10 --heap 512m --live-mb 128 --threads 2
grep -E 'Pause Young' .run/logs/gc-compare-g1.log | sed -n '1,5p'
grep -E 'Pause|Garbage Collection' .run/logs/gc-compare-zgc.log | sed -n '1,8p'
sed -n '1,12p' .run/logs/gc-compare-g1.log
```

Expected (PREDICTED; log layouts UNVERIFIED, check C-04): two blocks of `key=value` lines and a comparison table with `ops`, `ops_per_sec`, `op_latency_p99_upper_bound_us`, `op_latency_max_upper_bound_us`, `gc_pause_count`, `gc_pause_total_ms`, then `g1_log_ok=true` and `zgc_log_ok=true`. The GC logs start with lines naming the collector in use. Note: bean-derived and log-derived counts differ by design; the logs are the authority. Then the allocation scenario (S01-02; about two to three minutes, ESTIMATE):

```bash
bash scripts/run-scenario.sh S01-02
```

Expected (PREDICTED): light phase completes 200 requests, heavy phase 400 requests of 50 MiB each; counts of completed young collections printed for both phases with heavy at least equal to light; live heap after a forced GC small compared with the 256 MiB limit (allocation, not retention); `RESULT: PASS`. Blank result table:

| Collector | ops/s (run 1) | ops/s (run 2) | ops/s (run 3) | p99 bound us | max bound us | pause lines |
|---|---|---|---|---|---|---|
| G1 | blank | blank | blank | blank | blank | blank |
| Generational ZGC | blank | blank | blank | blank | blank | blank |

### Failure simulation (10 minutes)

A heap that is too small for the live set, bounded to seconds:

```bash
bash scripts/gc-compare.sh --seconds 5 --heap 128m --live-mb 120
bash scripts/gc-compare.sh --seconds 5 --heap 128m --live-mb 100
```

Expected (PREDICTED): the first fails fast with `error: --live-mb 120 is more than 80% of the max heap (128 MiB)` (the tool refuses rather than crash the host); the second starts, shows low throughput and many collections because the live set is about 78 percent of the heap; if it ends with an `OutOfMemoryError` that is the lesson, not a defect. Compare `gc_pause_count` with the 512 MiB run. If the second command is also refused, lower `--live-mb` to 90.

### Communication and interview (10 minutes)

Aloud: Q4 (frequent young collections, low heap after GC), Q12 (G1 or ZGC) and Q27 (the "switch to ZGC" request). End with one sentence stating what you would measure before agreeing.

### Expected learning

- You can read a GC log line and separate allocation pressure from retention.
- You can design a comparison with controls, repetitions and falsifiable hypotheses.
- You know that no collector is universally best and why Week 01 asserts no winner.

### Homework (45 to 60 minutes)

1. Fill the blank table with three runs each and write a 150-word recommendation that states its limits (heap size, cores, JDK build).
2. Read `GcWorkload` and explain why about one operation in a thousand replaces a live block.
3. Look up what changed for generational ZGC flags in JDKs later than 21 and note that the scripts would need updating (verify before reuse).

### Optional extended exercises (not in the 90 minutes)

- E4.1 (10 min per run): vary `--live-mb` (64, 256) and `--heap` (256m, 1g) in `gc-compare.sh`.
- E4.2 (15 min): serve real traffic under ZGC: `bash scripts/start.sh --heap 512m --gc zgc --lab --gc-log .run/logs/zgc-serve.log` then `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden&limit=20' --users 4 --duration 15` and compare with a G1 run; stop the app after each.
- E4.3 (20 min): run `bash scripts/run-scenario.sh S01-03` and read its assertions (they do not name a winner).

Cleanup: `bash scripts/stop.sh`.

## Day 5

Theme: profiling with Java Flight Recorder and thread dumps.

Goal: find a CPU hotspot from samples, read a thread dump for lock contention, and understand what a recording contains (including what it should not be shared with).

Prerequisites: Day 4 done; app stopped; `jfr` and `jcmd` on `PATH` from the same JDK (check C-18).

### Concepts (20 minutes)

1. [04-CONCEPTS.md](04-CONCEPTS.md): profiling (sampling versus instrumentation, safepoint bias), JFR events (`jdk.ExecutionSample`, `jdk.ObjectAllocationSample`, `jdk.JavaMonitorEnter`), thread states (RUNNABLE, BLOCKED, WAITING, TIMED_WAITING), monitors (10 min).
2. Source: header comments of `scripts/jfr-hotspots.sh` and `scripts/thread-dump.sh`; `LabController.contend`; JEP 328 summary (10 min).

Be able to say: a sampler looks at stacks periodically so cost is low and it needs enough run time; BLOCKED means waiting to enter a monitor; low CPU with high latency suggests waiting, not computing.

### Design (20 minutes)

Artefact: a decision tree in your notebook (or a Mermaid sketch of your own).
1. Symptoms to first tool: CPU high and throughput low then JFR CPU samples; CPU low and latency high then thread dumps (three, 5 to 10 s apart); heap rising then forced GC plus histogram; GC busy then GC log plus allocation samples; unknown then metrics first.
2. For each branch write the evidence that would confirm and the evidence that would refute.
3. Compare JFR with alternatives named in [adr/ADR-008-jfr-as-the-profiler.md](adr/ADR-008-jfr-as-the-profiler.md) (sampling profilers outside the JDK need installation; Week 01 installs nothing).

### Code (30 minutes)

CPU hotspot, linear versus indexed under JFR (S01-04; about two minutes, ESTIMATE):

```bash
bash scripts/run-scenario.sh S01-04
bash scripts/jfr-hotspots.sh .run/logs/s0104.jfr cpu
jfr print --stack-depth 64 --events jdk.ExecutionSample .run/logs/s0104.jfr | sed -n '1,30p'
```

Expected (PREDICTED; JDK print layout UNVERIFIED, check C-05): the scenario prints load results for both engines (indexed throughput at least linear), equal totals, `execution_samples` greater than zero, and, in the "booknest frames" list, `com.senior.booknest.search.LinearBookSearch.search` and `com.senior.booknest.catalog.Tokens.of`. Note the third command: plain `jfr print` shows only five frames per stack unless `--stack-depth` is given, and `scripts/jfr-hotspots.sh` now passes `--stack-depth 64` itself (the review round fixed this; static, not executed). If the scenario's assertion for `LinearBookSearch.search` still fails while your own deep print shows the frame, the cause is something else (print layout, check C-05, or a stack deeper than 64); write down what you see and report it. Fill the blank table:

| Engine | throughput (rps) | p50 ms | p95 ms | p99 ms | errors | top self frame |
|---|---|---|---|---|---|---|
| linear | blank | blank | blank | blank | blank | blank |
| indexed | blank | blank | blank | blank | blank | blank |

Read `jfr-hotspots.sh` awk block: it counts the first frame after `stackTrace = [` as "self" and every distinct `com.senior.booknest.` frame as "inclusive"; say what that cannot show (native frames, truncated stacks).

### Failure simulation (10 minutes)

Lock contention and what a recording holds.

```bash
bash scripts/run-scenario.sh S01-05
ls -t .run/dumps/threads-*.txt | sed -n '1p'
```

Expected (PREDICTED, about a minute): eight callers hit `/lab/contend?holdMs=150`; the dump shows `blocked_threads` of at least 1 (probably several), frames of `LabController.contend`, and one owner thread in `TIMED_WAITING (sleeping)` inside the synchronized block; throughput near 6 to 7 requests per second regardless of the caller count (1 / 0.150 s = 6.67, an upper bound by Little's Law, not a measurement). Open the newest dump file listed and find the line `waiting to lock` and the owner's stack. Then the security lesson:

```bash
jfr print --events jdk.InitialEnvironmentVariable .run/logs/s0104.jfr | grep -c 'BOOKNEST_ADMIN_TOKEN'
rm -f .run/logs/s0104.jfr
```

Expected (PREDICTED, UNVERIFIED, check C-13): the count is 1: the environment variable that carries the per-run admin token is inside the recording. `grep -c` prints only the number, never the value. Delete the file as shown.

### Communication and interview (10 minutes)

Aloud: Q2 (low CPU, flat throughput) and Q3 (CPU at 100 percent). In 90 seconds explain to Lena (security) why JFR files and heap dumps are sensitive and what the team rule is.

### Expected learning

- Choose the right tool for the symptom and say what would refute your hypothesis.
- Read a thread dump's BLOCKED threads and the owner's stack.
- Know the limits of a text-parsing script and of default `jfr print` output.

### Homework (45 to 60 minutes)

1. Take three thread dumps 5 seconds apart during a manual `/lab/contend` load and describe what changed between them.
2. Write a short note "what JFR cannot tell you" (native frames, off-CPU time not sampled as running, short runs).
3. Read the CPU and lock-contention runbooks in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) and mark the commands you ran today.

### Optional extended exercises (not in the 90 minutes)

- E5.1 (15 min): S01-06 JFR allocation analysis: `bash scripts/run-scenario.sh S01-06`, then `bash scripts/jfr-hotspots.sh .run/logs/s0106.jfr alloc`; expect allocation samples with `LabController.allocate` and class `byte[]`.
- E5.2 (20 min): open a `.jfr` file in JDK Mission Control if installed (not required; do not install it just for this).
- E5.3 (15 min): manual thread dump with JSON: `bash scripts/thread-dump.sh --json` against a running service and inspect the `.json` file.

Cleanup: `bash scripts/stop.sh`; `rm -f .run/logs/*.jfr`.

## Day 6

Theme: load, concurrency model, security posture and the architect's defence.

Goal: measure with the right model, understand what virtual threads do and do not change, verify the admin import's behaviour, and defend one decision for five minutes.

Prerequisites: Days 1 to 5 done; app stopped.

### Concepts (20 minutes)

1. [11-PERFORMANCE.md](11-PERFORMANCE.md): Little's Law (L = lambda x W), open versus closed workload models, coordinated omission, warm-up (8 min).
2. [12-SECURITY.md](12-SECURITY.md): trust boundaries, lab-only shortcuts, residual risks (6 min).
3. Source: header comment of `LoadGenerator.java` (closed and open models, `--max-inflight`, dropped arrivals, `percentiles_optimistic`, loopback guard); JEP 444 summary (6 min).

Be able to say: closed loops slow down with the server and hide overload; open arrivals keep coming; latency is measured from the intended send time; virtual threads make waiting cheap but do not add CPU or remove locks.

### Design (20 minutes)

Artefact: a mini capacity sheet (all ILLUSTRATIVE).
1. Assume 200 search requests per second at peak. If a linear query costs 4 ms of CPU, you need 200 x 0.004 = 0.8 core busy just for search; if an indexed query costs 0.1 ms the figure is 0.02 core (both numbers are assumptions, replace them with your own measurements).
2. Little's Law: at 200 requests per second and 50 ms residence time, about 10 requests are in flight; compare with 200 Tomcat threads (`server.tomcat.threads.max=200`).
3. Draft the headline of your Week 01 defence: choose one of D1 to D5 in [13-QUESTIONS.md](13-QUESTIONS.md) and list the three facts you will cite. Use the Day 1 homework (two replicas) as the "what would change" slide.

### Code (30 minutes)

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 10 --warmup 2
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' --users 4 --duration 10 --warmup 2
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' --mode open --rate 200 --duration 10 --warmup 2
bash scripts/stop.sh
bash scripts/run-scenario.sh S01-10
```

Expected (PREDICTED): each load run prints `key=value` lines (`sent`, `measured_completed`, `success_2xx`, `errors`, `dropped`, `timeouts`, `throughput_rps`, `p50_ms`, `p95_ms`, `p99_ms`, `max_ms`, `generator_max_lag_ms`, then `status_200=N`); the open run reports a throughput near the offered 200 per second if the server keeps up, and the generator lag stays small; indexed beats linear in the closed model. S01-10 imports `scenarios/fixtures/import-mixed.csv`: first import accepted 4, rejected 6, total 10004; second import accepted 0, rejected 10; wrong content type 415; wrong or missing token 401; a malformed header 400; the imported quoted-comma title is found by search; 12 assertions, `RESULT: PASS`. Fill the blank table:

| Model | users or rate | throughput | p95 ms | p99 ms | errors | dropped | generator lag ms |
|---|---|---|---|---|---|---|---|
| closed, linear | 4 | blank | blank | blank | blank | blank | blank |
| closed, indexed | 4 | blank | blank | blank | blank | blank | blank |
| open, indexed | 200 per s | blank | blank | blank | blank | blank | blank |

### Failure simulation (10 minutes)

Overload in the open model with a tiny in-flight cap:

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --mode open --rate 1000 --duration 8 --warmup 1 --max-inflight 8
bash scripts/stop.sh
```

Expected (PREDICTED, depends on your cores): if the linear engine cannot sustain 1,000 requests per second with 8 requests in flight, `dropped` is greater than 0, `errors` includes the drops, and `percentiles_optimistic=true` is printed because dropped arrivals have no latency sample (the flag is also printed when any timeout or connection error occurred). If `dropped` is 0, raise `--rate` to 2000 (the maximum). Write down: which numbers can you trust in this output? (Answer: throughput and drops; not the percentiles.) The generator also refuses non-loopback targets: try `bash scripts/load.sh --url 'http://example.com/' --duration 1` and expect an immediate `refusing non-loopback target` error with no network traffic.

### Communication and interview (10 minutes)

Deliver a five-minute defence aloud (use the six-part structure in [15-LEADERSHIP.md](15-LEADERSHIP.md) section 4): context, options, decision, evidence (say which parts are predictions), consequences, reversal triggers. Candidates: D1 (in-memory catalogue), D4 (G1 default), D5 (admin and lab endpoints). Record yourself or ask a colleague to interrupt with Q6 or Q13.

### Expected learning

- You can choose and justify an open or closed model and read generator warnings.
- You can state what virtual threads change and what they do not.
- You can defend a decision with evidence status and reversal triggers.

### Homework (45 to 60 minutes)

1. Complete the Week 01 results tables in [17-VERIFICATION.md](17-VERIFICATION.md) with only measured values; leave unmeasured cells blank.
2. Write a one-page "Week 01 architecture summary and what I would not claim".
3. Prepare questions for Week 02 (database connection pools): which Week 01 lessons carry over (Little's Law, bounded queues, open model) and which do not.

### Optional extended exercises (not in the 90 minutes)

- E6.1 (20 min): virtual threads: `bash scripts/start.sh --heap 512m --lab --vthreads`, then `bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/contend?holdMs=50' --users 8 --duration 8 --warmup 0`, compare with a platform-thread run; throughput is capped near 1 / 0.050 s = 20 requests per second in both (PREDICTED); verify the setting with `bash scripts/thread-dump.sh --json` (check C-16).
- E6.2 (30 min): sweep open-mode rates 50, 100, 200, 400 on the indexed engine and find where p99 bends upward.
- E6.3 (30 min): write the Little's Law worksheet for your measured numbers in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) terms.
- E6.4 (variable): the whole suite in sequence, `bash scripts/run-scenario.sh all` (ESTIMATE 15 to 25 minutes; stops the app after each scenario).

Cleanup: `bash scripts/stop.sh`.

## Revision day (optional)

Purpose: consolidate, find gaps, rest. Not a seventh lesson; skip freely.

Plan (about 90 minutes of light work, ESTIMATE):

| Minutes | Activity |
|---|---|
| 15 | Re-read your notebook lines (prediction versus outcome) for each day; list every item marked "not run" |
| 20 | Spaced recall: answer the 20 prompts below aloud without notes |
| 25 | Mock interview: pick six questions from [13-QUESTIONS.md](13-QUESTIONS.md) at random (two debugging, two design, one coding, one scenario) and answer each in three minutes |
| 15 | Defence rehearsal: one of D1 to D5 in five minutes, then take two hostile follow-ups |
| 15 | Update [17-VERIFICATION.md](17-VERIFICATION.md) results with what you ran; leave the rest blank; list suspected defects found |

Recall prompts (answer aloud):
1. What does heap after a forced GC tell you that heap used does not?
2. Which field of the cache key makes the leak reproducible?
3. Why does bounding by entry count not bound bytes?
4. State the happens-before argument for `CatalogStore.snapshot()`.
5. What is the cost of an import, and why is it atomic in visibility but not durable?
6. Why do both search engines return identical results by construction?
7. When is the index barely faster than a scan? (Hint: a very common token.)
8. What is O(a + b) intersection and when would you use galloping?
9. Which GC flags select generational ZGC in Java 21?
10. Why is pause time not latency?
11. What does `BLOCKED` mean in a thread dump and what are the three dumps for?
12. Why does a sampler not need a safepoint at every sample, and what are its blind spots?
13. What is coordinated omission and which model avoids it?
14. What do virtual threads not change?
15. What are the layers of admin protection and where do they end?
16. What do JFR files and heap dumps contain that makes them sensitive?
17. Why is the retained figure of the OOM drill below 64 MiB (prediction), and why does the drill allocate 256 KiB blocks rather than 1 MiB ones?
18. What is Little's Law and when is it not a guarantee?
19. What has to change before running two replicas?
20. Which numbers in these documents are predictions and which are measurements?

Optional extended revision (not in the 90 minutes): full scenario run `bash scripts/run-scenario.sh all` and compare each result file under `.run/results/` with your Day-by-day predictions.

Explicit reset (destructive; deletes everything under `.run/`: logs, pid file, admin token, JFR files, heap dumps, results; nothing outside `.run/` is touched). First copy anything you want to keep, for example the text results:

```bash
cp -R .run/results "$HOME/week-01-results-backup"
bash scripts/reset.sh --yes
```

(The backup path is an example; choose a location you control. Result files are text produced by the scenarios; check that none contains anything you consider sensitive before sharing.)

## Mastery rubric

Score each competency 0 to 3 from evidence, not from confidence. Do not score a competency above 1 for something you have only read; score 2 or 3 only for things you did and can reproduce.

| # | Competency | 0 Not yet | 1 Aware (read it) | 2 Practitioner (did it, with notes) | 3 Lead (can teach and defend) | Evidence to record |
|---|---|---|---|---|---|---|
| 1 | JVM memory model of the process | Cannot place objects | Names heap, stack, metaspace | Draws BookNest's heap and checks it with `jcmd` | Predicts footprint and explains differences | Day 1 drawing and `GC.heap_info` output |
| 2 | Immutability and safe publication | Cannot explain volatile | States the rule | Explains snapshot plus volatile and `final` fields | Spots the bug in unsafe variants (Q20) and fixes a review | Q8 and Q20 answers, review exercise 2 in doc 15 |
| 3 | Complexity and collections | Quotes Big-O only | Knows ArrayList and HashMap costs | Predicts and observes scan versus hash; builds an index by hand | Chooses structures by access pattern with constants | Day 2 tables |
| 4 | Equivalence testing | Trusts "looks the same" | Knows the tests exist | Runs S01-07 and reads `SearchEquivalenceTest` | Designs new equivalence cases and states limits | Homework queries |
| 5 | Leak diagnosis | Restarts and hopes | Knows histogram exists | Produces heap-after-GC, histogram and counters for leaky and bounded | Explains bytes versus count bounds and fixes the design | Day 3 table |
| 6 | OOM handling | No procedure | Knows flags | Ran the drill, handled the dump safely | Writes the incident procedure and explains humongous effects | Day 3 failure sim notes |
| 7 | GC and allocation analysis | "ZGC is better" | Can name collectors | Runs a controlled comparison and reads logs | Designs experiments with controls and falsifiable hypotheses | Day 4 plan and table |
| 8 | Profiling with JFR | Guesses hotspots | Knows JFR exists | Finds the hotspot from samples; knows the stack-depth caveat | Chooses the tool per symptom and states refutation evidence | Day 5 decision tree |
| 9 | Thread dump reading | Cannot read states | Knows the states | Identifies the BLOCKED group and owner stack | Distinguishes contention, slow downstream and CPU saturation | Day 5 failure sim |
| 10 | Load and capacity reasoning | Single number | Knows Little's Law | Uses open and closed models; reads generator warnings | Explains coordinated omission and sizes with stated assumptions | Day 6 table |
| 11 | Security posture | Treats lab as production | Lists the controls | Verifies refusals; knows recordings and dumps are sensitive | States residual risks and the production alternative | Day 1 and Day 5 outputs |
| 12 | Decision defence and communication | Defends by assertion | Reads the ADRs | Delivers a structured defence with evidence status | Handles hostile follow-ups, states reversal triggers and costs | Day 6 five-minute defence |

Scoring (self-assessment, blank until you do the work):

| Competency | Score 0 to 3 | Date | Evidence reference |
|---|---|---|---|
| 1 | blank | blank | blank |
| 2 | blank | blank | blank |
| 3 | blank | blank | blank |
| 4 | blank | blank | blank |
| 5 | blank | blank | blank |
| 6 | blank | blank | blank |
| 7 | blank | blank | blank |
| 8 | blank | blank | blank |
| 9 | blank | blank | blank |
| 10 | blank | blank | blank |
| 11 | blank | blank | blank |
| 12 | blank | blank | blank |

Interpretation: total out of 36. A total of 30 or more with no competency below 2 is a reasonable bar for "Week 01 learned". 24 to 29: repeat the weakest two days. Below 24: repeat the sequence, doing the code blocks yourself. These thresholds are suggestions, not measurements of anything; the maintained learning status belongs in [../../00-foundation/PROGRESS.md](../../00-foundation/PROGRESS.md), updated only by you after the evidence exists.

Status reminder: documents GENERATED, code NOT EXECUTED, learning NOT STARTED until you record otherwise.
