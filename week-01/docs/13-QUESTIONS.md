# 13 - Interview Questions (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Nothing in this repository was compiled, tested or run when this file was written. Every number below is labelled PREDICTED (derived from the code and stated assumptions), ILLUSTRATIVE (worked example), ESTIMATE or UNVERIFIED. No measurement is claimed.

Scope: 28 numbered questions (Q1 to Q28) in four groups (debugging, design, coding, scenario), then five senior-architect defence questions (D1 to D5). Every question is tied to files that really exist in this project. Facts used throughout: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on platform threads by default, port 20101 bound to 127.0.0.1, 10,000 synthetic books, 100 synthetic customers, 68 `@Test` methods in 7 classes, scenarios S01-01 to S01-10, ADR-001 to ADR-013.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [17-VERIFICATION.md](17-VERIFICATION.md) (check list in section 4, known defects in section 8).

## How to use this file

1. Cover the answer, say yours aloud for two minutes, then compare. A strong answer names the mechanism, the evidence you would collect, the trade-off and what you would not claim.
2. "Follow-ups" are what a good interviewer asks next. "Trade-offs and traps" are the places candidates lose points.
3. "Evidence here" points to the file, test or scenario in this repository that demonstrates the point. Predicted numbers must be replaced by your own measurements once you run the lab; the result tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) and [17-VERIFICATION.md](17-VERIFICATION.md) are blank on purpose.
4. Difficulty marks: (S) solid mid-level, (T) technical lead, (A) architect.

## Index

| Q | Group | Topic | Level | Evidence here |
|---|---|---|---|---|
| Q1 | Debugging | Heap grows after deploy: unbounded cache keyed by client input | T | S01-01, `LeakyRecommendationCache` |
| Q2 | Debugging | Latency up, CPU low, throughput flat: monitor contention | T | S01-05, `LabController.contend` |
| Q3 | Debugging | CPU at 100 percent in search: find it with JFR | T | S01-04, `LinearBookSearch` |
| Q4 | Debugging | High allocation rate, low live set | T | S01-02, S01-06 |
| Q5 | Debugging | First actions after an OutOfMemoryError | T | S01-08, `OomDrill` |
| Q6 | Debugging | Load test says p99 is fine, users disagree | A | `LoadGenerator` open mode |
| Q7 | Debugging | Micro-benchmark reports 0 ns | S | S01-09, ADR-009 |
| Q8 | Design | Snapshot plus volatile instead of locks | T | ADR-004, `CatalogStore` |
| Q9 | Design | Inverted index instead of scanning or a search engine | T | ADR-005 |
| Q10 | Design | Cache key design and cardinality | A | `RecommendationService` |
| Q11 | Design | Bounded LRU: what the lock costs, what is missing | A | `BoundedRecommendationCache` |
| Q12 | Design | G1 or ZGC for this service | A | ADR-007, S01-03 |
| Q13 | Design | Platform or virtual threads | A | `--vthreads`, S01-05 |
| Q14 | Design | Going to three replicas | A | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| Q15 | Design | Securing the admin endpoint and its limits | T | ADR-011, `AdminAuth` |
| Q16 | Coding | Intersect two sorted arrays | S | `IndexedBookSearch.intersect` |
| Q17 | Coding | Top-k with a bounded heap | T | `RecommendationService.topBooks` |
| Q18 | Coding | LRU with LinkedHashMap | S | `BoundedRecommendationCache` |
| Q19 | Coding | Robust CSV parsing with a hostile body | T | `CsvImporter` |
| Q20 | Coding | Spot the bug: non-volatile snapshot reference | T | `CatalogStore` |
| Q21 | Coding | Test that a cache bound holds under concurrency | T | `RecommendationCacheTest` |
| Q22 | Coding | Integer scoring and deterministic ties | S | `RecommendationServiceTest` |
| Q23 | Scenario | "Search is slow, just add servers" | A | S01-04, Little's Law |
| Q24 | Scenario | "Expose the heap dump endpoint in production" | T | `application.properties`, `SecureDefaultsApiTest` |
| Q25 | Scenario | Prove the optimised search returns identical results | T | S01-07, `SearchEquivalenceTest` |
| Q26 | Scenario | A 40,000-row import during live traffic | A | `CatalogStore.importCsv` |
| Q27 | Scenario | "Switch to ZGC to fix our 300 ms spikes" | A | S01-03 |
| Q28 | Scenario | Container OOM-kill versus Java OutOfMemoryError | A | ADR-013, [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| D1 | Defence | In-memory catalogue for a bookstore | A | ADR-003 |
| D2 | Defence | A deliberately leaky class in the repository | A | ADR-006 |
| D3 | Defence | Hand-written timing harness instead of JMH | A | ADR-009 |
| D4 | Defence | G1 default although ZGC is newer | A | ADR-007 |
| D5 | Defence | Admin and lab endpoints in the same process | A | ADR-011 |

---

## Part A - Debugging questions

### Q1. The heap grows steadily after a release and `/cache/stats` shows `size` rising without bound. Diagnose it. (T)

Answer.
1. Separate "live set is growing" from "garbage is accumulating". Force a collection (`jcmd PID GC.run`) and read heap used afterwards (`/actuator/metrics/jvm.memory.used?tag=area:heap`, helper `heap_used_mib` in `scripts/lib.sh`). Garbage disappears; a leak does not. Repeat over time: a rising heap-after-GC is the leak signature.
2. Find what holds the memory: `jcmd PID GC.class_histogram`. In BookNest the top rows would be `byte[]` and `CachedRecommendation` with counts that match `/cache/stats` `size`. Each entry carries `padding` of `booknest.cache.padding-bytes` (default 65,536) so the leak is visible without millions of requests.
3. Find why entries are never removed: the cache key is `version|customerId|limit|session` and `session` is client-supplied (`RecommendationController`, pattern `[A-Za-z0-9_-]{1,64}`). Cardinality of the key space is therefore unbounded, and `LeakyRecommendationCache` never evicts.
4. Fix: the bounded LRU (`BoundedRecommendationCache`, default 500 entries) and, better, remove client-controlled values from keys or cap them by design.
5. PREDICTED figures (S01-01): 3,000 distinct sessions with the leaky cache retain about 3,000 x 65,536 bytes = 187.5 MiB; the bounded cache holds at most 500 entries, about 31 MiB.

Follow-ups.
- How do you prove it is a leak and not a big cache? A cache that is large but bounded plateaus (size equals `maxEntries`, evictions rise); a leak never plateaus and `evictions` stays 0.
- Why not just raise `-Xmx`? It converts a fast failure into a slower, bigger failure and lengthens GC work; it does not fix the unbounded key space.
- Would a TTL fix it? It bounds age, not count; at 20 requests per second with unique sessions a 10-minute TTL still retains 12,000 entries (ILLUSTRATIVE), about 750 MiB at 64 KiB each.

Trade-offs and traps. Bounding by entry count is not bounding by bytes: the padding can be raised to 1 MiB, so 500 entries could reach 500 MiB; nothing in the code checks that product, and `max-entries` has no upper bound (OPEN hazard, 17 section 8 item 39). There is also no stampede protection: concurrent misses for the same key each recompute (OPEN, item 40). Production caches need both bounds and metrics. A heap histogram needs a safepoint; take it on one replica, not all. Evidence here: [09-SCENARIOS.md](09-SCENARIOS.md) S01-01, [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md), `RecommendationCacheTest.leakyCacheGrowsWithoutBound`.

### Q2. Latency rose, CPU is low and throughput stays flat when you add concurrent callers. What do you check first? (T)

Answer. Low CPU with flat throughput means threads are waiting, not working. Take thread dumps (`bash scripts/thread-dump.sh`, which runs `jcmd PID Thread.print`), three of them 5 to 10 seconds apart. Look for many threads in `BLOCKED` waiting for the same monitor (`waiting to lock` followed by the monitor address) and one owner thread. In S01-05 `LabController.contend` holds a shared monitor for `holdMs` (cap 200) so eight callers holding 150 ms each queue behind one owner.

Little's Law gives the ceiling: with one lane and 0.150 s hold, throughput is at most 1 / 0.150 = 6.67 requests per second (PREDICTED), whatever the number of callers; eight closed-loop users therefore see an average response time near 8 / 6.67 = 1.2 s (ILLUSTRATIVE).

Follow-ups.
- How do you tell lock contention from a slow downstream? A slow downstream shows threads `RUNNABLE` or `WAITING` in socket reads or pool acquisition, not `BLOCKED` on a monitor; the owner's stack names the culprit.
- What does JFR add? `jdk.JavaMonitorEnter` shows contention over time, not at one instant.
- Do virtual threads fix it? No. They remove the cost of blocked platform threads, not the serial section; and in Java 21 a virtual thread that blocks inside `synchronized` pins its carrier.

Trade-offs and traps. A single dump is a photograph; compare several. Do not "fix" by raising Tomcat `server.tomcat.threads.max` (200); that adds waiters. Evidence here: S01-05, `scripts/thread-dump.sh` (outputs `blocked_threads=N`).

### Q3. Search burns 100 percent CPU. How do you find the hotspot and what do you do about it? (T)

Answer. Record with Java Flight Recorder: `bash scripts/start.sh --lab --jfr .run/logs/x.jfr`, apply load, stop gracefully so the file is dumped on exit, then `bash scripts/jfr-hotspots.sh .run/logs/x.jfr cpu`. JFR samples Java stacks of running threads (`jdk.ExecutionSample`) without requiring a safepoint at every sample, which avoids the safepoint bias of a hand-rolled `jstack` loop. In S01-04 the PREDICTED result is stacks containing `LinearBookSearch.search` with `Tokens.of` below it: the linear engine re-tokenises the title and author of all 10,000 books on every query (O(N x text length)) and allocates a token list per book.

Fix: `IndexedBookSearch` answers from a per-snapshot inverted index (sorted posting lists intersected smallest first) and shares `Tokens` and `SearchOrdering` with the linear engine so results are identical.

Follow-ups.
- Why did the hotspot hide behind GC? Allocation of token lists makes GC busy as well; separate CPU samples from allocation samples (`jdk.ObjectAllocationSample`, S01-06) and from the GC log.
- How would the frame be missed? Plain `jfr print` shows only five frames per stack by default; an application frame deeper than that vanishes from the "inclusive" view. This was a script defect found in review and is FIXED in the code (static, not executed): `scripts/jfr-hotspots.sh` now passes `--stack-depth 64` to `jfr print` (UNVERIFIED on the Mac, check C-05). A stack deeper than 64 frames would still be cut, so the caveat remains for very deep stacks.
- When is the index not much faster? For a query such as `the`: about 75 percent of synthetic titles contain it (three of four templates), so 7,500 matches must still be sorted (ESTIMATE); ordering is O(m log m) for both engines.

Trade-offs and traps. Profile before optimising; profile in conditions that resemble production; JFR files may contain the process environment (see [12-SECURITY.md](12-SECURITY.md)). Evidence here: S01-04, [adr/ADR-008-jfr-as-the-profiler.md](adr/ADR-008-jfr-as-the-profiler.md).

### Q4. GC logs show very frequent young collections but heap after GC stays low. What is happening and what would you change? (T)

Answer. High allocation rate with a small live set: lots of short-lived garbage. Not a leak. The cost is CPU spent in collection and spiky latency, not memory exhaustion. In BookNest the lab endpoint `/lab/allocate` allocates `count` arrays of `kb` KiB and keeps nothing; S01-02 contrasts a light phase (64 KiB x 10, one user) with a heavy phase (256 KiB x 200, four users, 50 MiB per request) and PREDICTS more young collections in the heavy phase (direction only; the phases differ in rate and size on purpose).

Evidence: GC log pause counts (`-Xlog:gc*`, `scripts/start.sh --gc-log`), `jdk.ObjectAllocationSample` stacks (S01-06) naming the allocation site, and heap-after-GC staying flat.

Fix order: remove or shrink the hot allocation (reuse buffers, stream instead of materialising), then size the young generation, then consider a different collector.

Follow-ups. How do you measure allocation rate? JFR allocation samples, `jvm.gc.memory.allocated` style metrics (names UNVERIFIED, check C-10), or GC log deltas of young occupancy over time. Is large young generation always better? It lowers frequency but each collection copies survivors; effect depends on survival rate.

Trade-offs and traps. In G1 an array of half a region or more is humongous and bypasses the young generation; large temporary arrays can therefore hurt more than their count suggests. Evidence here: S01-02, S01-06, `LabController.allocate`.

### Q5. A production JVM threw OutOfMemoryError. What are your first five actions? (T)

Answer.
1. Preserve evidence safely: a heap dump written on OOM (`-XX:+HeapDumpOnOutOfMemoryError` with `-XX:HeapDumpPath` on a protected volume) and the GC log. Heap dumps contain every object, including secrets and personal data; restrict access and delete after analysis (`scripts/oom-drill.sh` prints the reminder).
2. Restore service: restart. If the process survives an OOM it may be half-alive; `-XX:+ExitOnOutOfMemoryError` makes an orchestrator restart it cleanly.
3. Classify: leak (retained set grows), spike (one huge allocation), or undersized heap. Heap-after-GC trend and the dump's dominator tree decide.
4. Mitigate the trigger (cap request sizes, bound caches and queues) before tuning.
5. Add an alert on heap-after-GC trend so the next one is found hours earlier.

`OomDrill` rehearses this safely in a 64 MiB JVM: default mode retains 256 KiB blocks until `OutOfMemoryError`, catches it and reports; `--guard` stops at a budget of a quarter of the max heap (or `--limit-mib` if smaller) and never throws; `--limit-mib` (default 4096) stops a mistakenly large `-Xmx` from consuming the host. The output includes `max_heap_mib`, `retained_mib`, `oom_caught` and `jvm_alive_after_oom`; in guard mode `guard_budget_mib` and `guard_stopped`.

Follow-ups. Why is the retained figure below 64 MiB? PREDICTED: the heap also holds other live objects, and the young generation, survivor space and region layout take part of it, so the blocks cannot fill all 64 MiB; the scenario asserts a deliberately wide band of 10 to 63 MiB and check C-12 asks you to record the real number. Why 256 KiB blocks and not 1 MiB? Fixed in review: in G1 an object of at least half a region (512 KiB for a 1 MiB region) is humongous and takes whole contiguous regions, so 1 MiB arrays made the retained figure depend on region layout and let the first guard version (half the heap) risk its own `OutOfMemoryError`; 256 KiB blocks are ordinary objects. Does catching OOM make it safe? No; state may be inconsistent. The drill catches it only to report.

Trade-offs and traps. Do not assume the dump is written for a caught error; check C-17. Evidence here: S01-08, `scripts/oom-drill.sh`.

### Q6. The load test reports p99 of 8 ms but users complain about stalls. What is wrong with the test? (A)

Answer. Likely coordinated omission. A closed-loop generator (`LoadGenerator --users N`) sends the next request only after the previous one completes, so when the server stalls the generator stops sending and records one slow sample instead of the many requests that would have arrived during the stall. Offered load silently falls when the system is slow; the percentiles look healthy.

BookNest's open model (`--mode open --rate R`) schedules arrivals at fixed intended times and measures latency from the intended send time, so queueing inside the generator is counted. When more than `--max-inflight` requests are outstanding the generator drops further arrivals and counts them as errors, and prints `percentiles_optimistic=true` because dropped arrivals have no latency sample. `generator_max_lag_ms` reveals when the generator itself, not the server, is the bottleneck.

Follow-ups. Which model for which question? Closed answers "how many concurrent users can this serve" for a fixed user population (think time); open answers "what happens at arrival rate R" for independent arrivals such as web traffic. How do you detect a saturated generator? Large `generator_max_lag_ms`, load generator on the same machine competing for CPU (loopback only here). Which percentiles are trustworthy? None when `dropped > 0`.

Trade-offs and traps. Timeouts and connection errors also have no latency sample; the `percentiles_optimistic=true` line is printed only when arrivals were dropped, not for timeouts or connection errors (suspected tool limitation, reported to the project owner). Evidence here: [11-PERFORMANCE.md](11-PERFORMANCE.md), [adr/ADR-010-custom-load-generator-vs-k6-jmeter.md](adr/ADR-010-custom-load-generator-vs-k6-jmeter.md).

### Q7. Your ArrayList-versus-HashMap benchmark prints 0 ns for the map lookup, or a ratio that changes by 10x between runs. Why, and what do you do? (S)

Answer. A hand-written timing loop on a JVM is exposed to JIT warm-up (interpreted, then C1, then C2 code), dead-code elimination (if the result is unused the loop can vanish), loop optimisations, cache effects and timer granularity. `LookupBenchmark` mitigates some: one warm-up round discarded, several measured rounds reported as min/mean/max, a printed checksum so the work cannot be eliminated, and a deliberately different access order. It still states "indicative only".

For decisions that depend on small ratios use JMH (forks, warm-up control, `Blackhole`). For a 100x gap (an O(N) scan against an expected O(1) hash lookup at N = 10,000) the harness is adequate; that is the rationale of ADR-009.

Follow-ups. Why is the ArrayList still the right structure for position access? `arraylist_index` is O(1) and cache-friendly; the lesson is to choose by access pattern. What does a HashMap cost? More heap per entry (node objects, table), and `hashCode`/`equals` cost on keys.

Trade-offs and traps. Never quote the printed numbers as measurements without the machine, JDK and run count. Evidence here: S01-09, `scripts/lookup-bench.sh`, [adr/ADR-009-hand-written-timing-harness-vs-jmh.md](adr/ADR-009-hand-written-timing-harness-vs-jmh.md).

---

## Part B - Design questions

### Q8. Why an immutable snapshot published through one volatile reference instead of a `ReadWriteLock` or a concurrent map? (T)

Answer. Reads dominate (search, lookup, recommendations); writes are rare (admin import). `CatalogSnapshot` is fully immutable (final fields, `List.copyOf`, unmodifiable maps, index arrays never changed after construction). `CatalogStore.snapshot()` is a single volatile read with no lock, and `importCsv` is `synchronized` so writers are serialised: it builds a whole new snapshot off to the side and publishes it with one volatile write. The Java Memory Model guarantees that a reader that sees the new reference also sees everything written before the publication (happens-before through the volatile). A reader never observes a half-applied import, and a request that took a snapshot sees one consistent catalogue for its whole life (the response echoes `catalogVersion`).

Costs: each import copies and re-indexes the whole catalogue, O(N) time and roughly double the catalogue memory transiently (old snapshot stays reachable until readers drop it).

Follow-ups. Why not `ConcurrentHashMap` with incremental updates? Multi-structure consistency (list, id map, SKU set, index) would need a lock or versioning anyway, and a search could see an index that does not match the book list. Why `synchronized` for the writer and not a lock-free CAS loop? Imports are rare and expensive; serialising them is simpler and prevents wasted double work. What if imports became frequent? See ADR-004 triggers.

Trade-offs and traps. Immutability buys simple reasoning, not free performance. Evidence here: [adr/ADR-004-immutable-snapshot-copy-on-write.md](adr/ADR-004-immutable-snapshot-copy-on-write.md), `CsvImporterTest.storeBumpsTheVersionOnlyWhenSomethingIsAccepted`.

### Q9. Why a hand-built inverted index rather than scanning, a database `LIKE`, or Lucene/OpenSearch? (T)

Answer. The workload is "all tokens must match title or author" over 10,000 in-memory books. A scan costs O(N x text length) per request. The index maps each token to an ascending `int[]` of positions; a query intersects the posting lists smallest first with a two-pointer merge, O(a + b) per step, then orders the m matches (O(m log m), rating descending then id ascending). It is built once per snapshot, a few hundred kilobytes (ESTIMATE: about 62,000 posting entries for 10,000 books, 4 bytes each, plus map overhead).

A search library gives stemming, fuzzy matching, relevance scoring and persistence, but adds a dependency, a second consistency domain and operational weight that the learning goal (complexity, profiling) does not need. A database `LIKE '%x%'` is itself a scan.

Follow-ups. What breaks the design? Prefix or fuzzy search, relevance ranking, catalogues beyond the 200,000-book ceiling, frequent updates (the index is rebuilt, not updated). What about stop words? "of" and "the" are indexed like any other token; common tokens produce long lists. The synthetic corpus has a tiny vocabulary (roughly 60 distinct tokens, ESTIMATE), so lists are far longer than in a real catalogue and the speed-up here understates a real corpus for rare terms.

Trade-offs and traps. A faster implementation that returns different results is a defect: one `Tokens` class and one `SearchOrdering` guarantee equivalence by construction, and `SearchEquivalenceTest` plus S01-07 check it. Evidence here: [adr/ADR-005-inverted-index-vs-linear-scan.md](adr/ADR-005-inverted-index-vs-linear-scan.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).

### Q10. How do you design the recommendation cache key, and what is dangerous about the current one? (A)

Answer. The key is `catalogVersion|customerId|limit|session`.
- `catalogVersion` makes staleness impossible after an import: a new version produces new keys, and old entries age out by LRU (`RecommendationServiceTest.anImportChangesTheCatalogueVersionAndThereforeTheCacheKey`). The cost is that old-version entries occupy space until evicted.
- `customerId` and `limit` are bounded by validation (100 customers, limit 1 to 50).
- `session` is the deliberate defect-trigger: client-controlled, up to 64 characters from a 64-symbol alphabet. A leaky cache turns it into an unbounded-memory attack surface; with the bounded cache it only lowers hit ratio.

A production design would drop `session` from the key unless personalisation really depends on it, cap entries by count and bytes, add a TTL, and expose size, evictions and hit ratio as metrics.

Follow-ups. Should the version be part of the key or should import clear the cache? A clear is simpler but thunders all customers into recomputation at once; versioned keys avoid the stampede at the cost of dead entries. What about computation on a miss? It is O(N log limit) over 10,000 books (bounded min-heap), so a miss storm is a CPU event; there is no stampede protection (two threads missing together both compute), see Q11.

Trade-offs and traps. Any cache keyed by free-form input (`q` on `/books`, up to 100 characters) has the same property; Q26 shows why adding one needs the same bound. Evidence here: `RecommendationService`, `RecommendationController`, S01-01.

### Q11. The bounded cache is one `synchronized` LinkedHashMap. What does that cost and what is missing compared with Caffeine? (A)

Answer. An access-ordered `LinkedHashMap` reorders entries on `get`, so even reads mutate structure and need the exclusive lock. All operations on `BoundedRecommendationCache` are `synchronized`; critical sections are O(1), so at laboratory load the lock is adequate. Under many cores the single monitor becomes a contention point (a thread dump would show `BLOCKED` on the cache), and hit counters share that lock.

Missing: size by weight (bytes), time-based expiry, per-key loading with request coalescing (stampede protection), asynchronous refresh, striped or near-lock-free reads, admission policy (TinyLFU), and metrics integration. Caffeine provides these; it is deliberately not used in Week 01 because the leak-versus-bound lesson must be visible in a dozen lines. Later weeks (13) compare no cache, Caffeine and Redis.

Follow-ups. How would you test contention? Run the recommendation load with many users and capture dumps; or JFR `jdk.JavaMonitorEnter`. Could you shard the map? Yes (N segments by key hash) at the cost of a non-global LRU order.

Trade-offs and traps. Do not replace it before measuring; a lock that is held for nanoseconds rarely dominates a request that costs microseconds to milliseconds. Evidence here: `RecommendationCacheTest` (8 tests, including concurrent puts that never exceed the bound), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).

### Q12. G1 or ZGC for this service, and how would you decide? (A)

Answer. Decide from the workload and a service-level objective, not from folklore. G1 is the JDK default (since 9), balances throughput and pause time, and is the baseline here (`-XX:+UseG1GC`). Generational ZGC (`-XX:+UseZGC -XX:+ZGenerational`, the Java 21 flags) targets very short pauses independent of heap size with more concurrent work and extra memory and CPU overhead.

BookNest's workload is small: 512 MiB heap by default, live set of a few tens of MiB, a latency target in milliseconds. At this size the pause difference may be negligible and ZGC's overhead visible. The lab (S01-03, `scripts/gc-compare.sh`) runs the same `GcWorkload` under both with identical heap, then compares operations per second, histogram bounds and GC logs. No winner is asserted; the PREDICTION is "ZGC shows shorter stop-the-world pauses, possibly lower throughput on a small heap" and it is UNVERIFIED (checks C-04).

Follow-ups. What would flip the decision? A large heap (many GiB), a strict p99.9 target that G1 pauses violate (measured in the GC log), and enough spare CPU and memory. What else must be compared? Allocation stalls, footprint, warm-up. How would you roll it out? Canary one replica with `--gc zgc`, compare pause p99 and CPU, keep the flags in version control.

Trade-offs and traps. Pause time is not latency; check the GC log for `Pause` lines before blaming GC (Q27). Evidence here: [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md).

### Q13. Should this service use platform threads or virtual threads? (A)

Answer. The default is platform threads (`spring.threads.virtual.enabled=false`); `scripts/start.sh --vthreads` switches. Virtual threads help when requests spend most of their time blocked on I/O and platform threads are the scarce resource. BookNest has no I/O: requests are CPU-bound over in-memory data, and CPU cores are the limit, so virtual threads cannot raise throughput. The lab also shows the sharp edge: `/lab/contend` sleeps inside `synchronized`; in Java 21 a virtual thread blocking in a monitor pins its carrier thread, and the serial section stays serial anyway.

Follow-ups. What do virtual threads not change? Database or downstream capacity (Week 02), CPU, locks. Where does `LoadGenerator` use them? Its open model dispatches each request on a virtual thread (`newVirtualThreadPerTaskExecutor`), where cheap blocking waits are exactly the use case. How do you verify the switch took effect? `jcmd PID Thread.dump_to_file -format=json` lists virtual threads (`thread-dump.sh --json`); check C-16 for the property name.

Trade-offs and traps. "Virtual threads make it faster" is a claim to test, not assume. Evidence here: [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [adr/ADR-002-spring-boot-4-spring-mvc.md](adr/ADR-002-spring-boot-4-spring-mvc.md).

### Q14. Product asks for three replicas behind a load balancer. What breaks? (A)

Answer. BookNest is stateful in process memory, so three replicas are three different catalogues:
1. An import hits one replica; search results differ per replica until all are updated, violating the "identical results" property across the fleet.
2. Catalogue versions diverge; cache keys embed the local version.
3. The in-process cache hit ratio drops roughly by the replica count unless requests are sticky or the cache is shared.
4. JVM warm-up makes new replicas slow at first.
5. The admin token and import must be coordinated.

This is a design change, not a deployment change: the catalogue moves to a durable store, import becomes an idempotent job, search reads from the store or an index service, and the cache becomes shared or is accepted as per-replica. [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) and [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) work through it.

Follow-ups. Could you keep the in-memory design and replicate by broadcasting imports? Possible (event or file distribution with version checks) but you rebuild a distributed system badly; compare the effort with a database. What would you measure first? Per-replica memory, import frequency, hit ratio.

Trade-offs and traps. Do not scale a service that has not yet been profiled (Q23). Evidence here: ADR-003 reversal triggers.

### Q15. How is the admin endpoint secured, and where does that design stop being adequate? (T)

Answer. Layers, all in code: the server binds to `127.0.0.1`; admin is disabled (HTTP 503 for everyone, even with a token) while `booknest.admin.token` is empty; a configured token is compared with `MessageDigest.isEqual` (constant-time for equal lengths) and a missing or wrong token gives 401; the body is capped at 5 MiB (413); the media type must be exactly `text/csv` (parameters such as `charset` are allowed; anything else gives 415); the body must be valid UTF-8 (strict decode, invalid bytes give 400 `invalid_csv`); the CSV is capped at 50,000 rows and the catalogue at 200,000 books; each import and each cache clear writes one INFO log line without the token; error bodies never include stack traces. `scripts/start.sh` generates a random token per run into `.run/admin-token` (mode 600), passes it through the `BOOKNEST_ADMIN_TOKEN` environment variable, and `curl_with_token` feeds the header to curl through standard input so it is never on a command line.

Where it stops: a shared static token has no identity, no audit trail, no expiry and no rate limiting; the token sits in the process environment (visible to the same user through `ps eww` on macOS, check C-13) and can end up in JFR recordings and heap dumps; loopback binding is a network control, not authentication; the equal-length precondition of `isEqual` means token length can leak. Production would use an identity provider, short-lived credentials, audit logging and TLS.

Follow-ups. Why 503 and not 401 when disabled? It tells operators the feature is off rather than that credentials are wrong, and gives no oracle about tokens. Why is the check done before reading the body? So unauthenticated callers cannot make the server read 5 MiB.

Trade-offs and traps. Do not describe a lab shortcut as a design you would ship. Evidence here: [12-SECURITY.md](12-SECURITY.md), `SecureDefaultsApiTest` (7 tests), `BookNestApiTest.adminEndpointsRequireTheToken`, [adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md).

---

## Part C - Coding questions

### Q16. Write the intersection of two ascending `int[]` arrays. State the complexity and when you would change the algorithm. (S)

Answer.

```java
static int[] intersect(int[] a, int[] b) {
    int[] out = new int[Math.min(a.length, b.length)];
    int i = 0;
    int j = 0;
    int n = 0;
    while (i < a.length && j < b.length) {
        if (a[i] == b[j]) {
            out[n++] = a[i];
            i++;
            j++;
        } else if (a[i] < b[j]) {
            i++;
        } else {
            j++;
        }
    }
    return java.util.Arrays.copyOf(out, n);
}
```

O(a + b) time, O(min(a, b)) extra space. Multi-term queries intersect smallest list first so the running result only shrinks. When one list is far shorter than the other (skewed), iterate the short list and binary-search the long one, O(a log b), or use galloping (exponential then binary search). `SearchEquivalenceTest.intersectOfSortedArraysIsCorrect` covers empty, disjoint, identical and subset inputs.

Follow-ups. Why `int[]` and not `List<Integer>`? No boxing, contiguous memory, 4 bytes per entry. Why are positions ascending by construction? The snapshot builder visits books in id order and appends. What if a token appears twice in a title? The builder wraps tokens in a `LinkedHashSet` so each position is added once per token.

Trade-offs and traps. Remember the empty-query path in `IndexedBookSearch`: no tokens means every book matches, a full scan plus a sort. Evidence here: `IndexedBookSearch.intersect`.

### Q17. Return the top k books by score from 10,000 without sorting everything. (T)

Answer. Keep a min-heap of size k whose head is the worst candidate kept so far; for each book compute its score, and if the heap has fewer than k entries add it, otherwise replace the head only when the new book is better. O(N log k) time, O(k) memory, against O(N log N) and O(N) for a full sort. `RecommendationService.topBooks` defines "worst" as lowest score and, for equal scores, the higher id, so the final answer is score descending with lower id first, deterministic. The score is `ratingTenths*10 + (genre == favourite ? 150 : 0) + max(0, year - 2000)`, integers only.

Core of the loop:

```java
PriorityQueue<Scored> heap = new PriorityQueue<>(limit + 1, worstFirst);
for (Book book : snapshot.books()) {
    Scored candidate = new Scored(score(book, favourite), book);
    if (heap.size() < limit) {
        heap.add(candidate);
    } else if (worstFirst.compare(candidate, heap.peek()) > 0) {
        heap.poll();
        heap.add(candidate);
    }
}
```

Follow-ups. Why is the comparator direction a classic bug? Reversing it keeps the best candidate at the head and evicts the wrong element. How do you test it independently? `RecommendationServiceTest.resultsFollowTheDocumentedScoreAndTieBreak` recomputes the order with a stream sort written separately from production code.

Trade-offs and traps. Without a total order (the id tie-break) results are not reproducible and cached and uncached answers could differ. Evidence here: `RecommendationServiceTest` (9 tests).

### Q18. Implement an LRU cache with a hard bound using the JDK. What is the thread-safety trap? (S)

Answer. Use an access-ordered `LinkedHashMap` (constructor argument `accessOrder = true`) and override `removeEldestEntry` to return true when `size()` exceeds the bound:

```java
LinkedHashMap<String, CachedRecommendation> map = new LinkedHashMap<>(16, 0.75f, true) {
    @Override
    protected boolean removeEldestEntry(Map.Entry<String, CachedRecommendation> eldest) {
        return size() > maxEntries;
    }
};
```

The trap: with `accessOrder = true` a `get` modifies the linked list, so it is a structural write; wrapping only `put` in a lock, or using a read lock for `get`, corrupts the map under concurrency. `BoundedRecommendationCache` synchronises every method, including `get`, `clear` and `stats`, and counts evictions inside `removeEldestEntry`.

Follow-ups. Why validate `maxEntries >= 1`? A bound of zero would make `removeEldestEntry` evict every insert and hide bugs; the constructor throws `IllegalArgumentException` and a test checks it. What does `clear` reset? Entries and the hit, miss and eviction counters, matching `RecommendationCache.clear` documentation.

Trade-offs and traps. Entry-count bounds ignore entry size (Q1). Evidence here: `RecommendationCacheTest.boundedCacheEvictsTheLeastRecentlyUsedEntry`, `aGetRefreshesRecency`.

### Q19. Parse CSV that may be hostile: quotes, BOM, CRLF, a million rows. What do you guard against? (T)

Answer. `String.split(",")` is wrong because quoted fields contain commas and doubled quotes. `CsvImporter.records` is a small state machine: inside quotes a doubled quote is a literal quote; a quote in the middle of an unquoted field is a literal character; both `\n` and `\r\n` end a record; a leading byte-order mark is dropped; blank and whitespace-only lines are skipped; an unterminated quote is an error. Validation per row: exactly seven fields, SKU `[A-Za-z0-9-]{1,32}`, title and author 1 to 120 characters, known genre, year 1450 to 2100, price 0 to 1,000,000 minor units, rating 10 to 50 tenths, duplicate SKU against the catalogue and within the file rejected. At most ten error messages are returned but all rejections are counted.

Hostile input: the tokenizer aborts as soon as more than `MAX_ROWS + 1` records (header included) exist, so a body cannot make the parser build millions of records first; the controller already refused bodies above 5 MiB, wrong media type, bytes that are not valid UTF-8 (strict decode, 400) and a missing token before parsing; the store rejects an import that would exceed 200,000 books.

Follow-ups. Why does re-sending the same file do no harm? Duplicate SKUs are rejected, so the second import reports `accepted=0` and the version does not change (S01-10 asserts accepted=4 then 0 on `import-mixed.csv`). Memory: a 5 MiB body held as a byte array and then a String is about 5 MiB plus 10 MiB (ESTIMATE, UTF-16 widening for non-Latin-1 text) before parsing.

Trade-offs and traps. Do not echo the offending input in errors without limits. Evidence here: `CsvImporterTest` (15 tests), S01-10.

### Q20. What is wrong with `private CatalogSnapshot snapshot;` (no `volatile`) in `CatalogStore`? (T)

Answer. Without `volatile` (or another happens-before edge) a reader thread may never observe the newly published reference: the JIT may hoist the field read out of a loop and the hardware may cache it. Because `CatalogSnapshot` has only final fields, final-field semantics still protect a reader that does see the reference from seeing a partially constructed object; the failure mode is therefore staleness, not corruption, but staleness here means an import that appears not to have happened (or happens late), and unsynchronised reads of other mutable state would be real data races.

`volatile` gives the writer's constructor effects a happens-before edge to every subsequent read. Reads stay lock-free; the write is one store.

Follow-ups. Why is `synchronized` on `importCsv` not enough for readers? Readers do not take the lock; the lock orders writers only. Would `AtomicReference` be better? Equivalent for this use; `volatile` is simpler since the writer is already serialised.

Trade-offs and traps. Immutability of the published object is what makes the single volatile sufficient. Evidence here: `CatalogStore` Javadoc, [04-CONCEPTS.md](04-CONCEPTS.md).

### Q21. How do you test that a cache bound holds under concurrency, deterministically? (T)

Answer. Start all threads together behind a `CountDownLatch`, perform many puts per thread, assert after each put that `stats().size()` never exceeds the bound, and assert the exact final arithmetic: size equals the bound and evictions equal total puts minus bound. `RecommendationCacheTest.concurrentPutsNeverExceedTheBound` uses 4 threads x 2,000 puts and a bound of 50, with a 60-second timeout on each future so a deadlock fails rather than hangs.

What it proves and does not: it proves no observer between operations ever saw an oversized map and that eviction accounting is exact. Because `stats()` takes the same lock it cannot prove anything about races inside an operation, and it does not prove liveness under extreme contention. A test with no sleeps and a latch is deterministic in outcome even though interleavings vary.

Follow-ups. How would you test the leaky cache? It is simply the counter-example: 5,000 puts give size 5,000 and 0 evictions. How would you add timing assumptions safely? Avoid them; use barriers, not `Thread.sleep`.

Trade-offs and traps. A passing concurrency test is evidence, not proof; run it repeatedly in CI. Evidence here: [10-TESTING.md](10-TESTING.md).

### Q22. Why integer scoring, and how do you keep ties deterministic? (S)

Answer. Ratings are stored as tenths (45 means 4.5) and money as minor units so that no floating-point arithmetic occurs: no rounding, no platform-dependent comparisons, exactly reproducible scores, cheap equality in tests. The score is a sum of three integers. A tie-break on id makes the ordering total; without it two equal scores could swap between runs, between the cached and recomputed path or between engines.

Worked example (from `RecommendationServiceTest`): rating 4.5 (45), year 2010, genre equal to the favourite gives 450 + 150 + 10 = 610; same book for another favourite gives 460; a 1990 book gets no recency bonus: 450.

Follow-ups. What changes if rating becomes a decimal? Convert at the boundary and keep integers internally. Where else does the code rely on a total order? `SearchOrdering` (rating descending, id ascending).

Trade-offs and traps. Integer overflow is not a concern at these ranges; mention it anyway. Evidence here: `RecommendationServiceTest.scoreIsIntegerRatingPlusGenreBonusPlusRecency`.

---

## Part D - Scenario questions

### Q23. The product owner says "search is slow on sale days, just add servers". What do you answer? (A)

Answer. First measure what "slow" means and where time goes, then decide. In BookNest the profile (S01-04) is CPU in one algorithm, so more servers multiply cost without removing the waste. Method:
1. Define the objective (for example p95 below 100 ms at 200 requests per second, an assumption to confirm).
2. Apply Little's Law, L = lambda x W: at 200 requests per second and 50 ms per request the system holds about 10 requests in flight on average (ILLUSTRATIVE); compare with cores and thread capacity. It is a steady-state average, not a guarantee during overload.
3. Profile (JFR CPU samples), fix the algorithm (index), re-measure under the same workload, then consider replicas, remembering Q14: scale-out here is a redesign because state is in memory.
4. Report the cost trade: engineering days versus recurring infrastructure cost (use the worksheet structure in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md); no prices are invented here).

Follow-ups. When is scaling out right? After the per-request cost is sane, when a single instance's cores are the limit and the service is stateless or state is externalised. What if the CPU is mostly GC? Look at the allocation site first.

Trade-offs and traps. Do not promise a speed-up factor before measuring. The ESTIMATE that a linear scan costs a few milliseconds per query and the indexed path tens of microseconds is derived from operation counts, not from a run. Evidence here: S01-04, [11-PERFORMANCE.md](11-PERFORMANCE.md).

### Q24. An engineer proposes exposing the actuator `heapdump` and `env` endpoints "to help debugging in production". Respond. (T)

Answer. Decline as proposed. A heap dump contains every live object: credentials, tokens, personal data, session identifiers; `env` lists configuration and environment variables. Exposure over HTTP makes any request-path vulnerability a data breach. BookNest exposes only `health` and `metrics` (`management.endpoints.web.exposure.include=health,metrics`, health details never) and `SecureDefaultsApiTest.sensitiveActuatorEndpointsAreNotExposed` asserts 404 for `env`, `heapdump`, `threaddump` and `beans`.

Alternatives: capture dumps with `jcmd` from a shell on the host under access control, write OOM dumps to a protected volume, scrub or restrict access, set retention, and record who accessed them. If an HTTP diagnostic is unavoidable, put it on a separate management port, bind it to loopback or an internal network, require strong authentication and audit.

Follow-ups. Does `jcmd` need credentials? It needs same-user access to the process, an operating-system control. What about JFR files? They can contain the process environment (check C-13), so treat them as sensitive.

Trade-offs and traps. Secure defaults over convenience: say what you gave up (convenience) and what you offer instead. Evidence here: [12-SECURITY.md](12-SECURITY.md).

### Q25. Prove that the optimised search returns identical results to the original. (T)

Answer. Layered evidence:
1. By construction: one `Tokens` implementation and one `SearchOrdering` (comparison and paging) shared by `LinearBookSearch` and `IndexedBookSearch`.
2. Unit level: `SearchEquivalenceTest` (8 tests) compares total and ordered items for many queries (empty, single, multi-word, repeated word, punctuation, case, no match, digits), all genres, and several offsets and limits, on 2,000 books; it also checks ordering rules and that concatenated pages equal an independently sorted list.
3. HTTP level: S01-07 compares totals and ordered id lists for 14 queries through the lab-only `engine=` override.
4. Production: shadow-compare old and new on sampled real queries (dark launch) and alert on any mismatch.

What this does not prove: behaviour for non-ASCII text (the tokenizer treats every non-ASCII character as a separator by design), very large catalogues, or queries not in the sample. Equivalence tests cover representative inputs, not all inputs; a property-based generator would widen coverage (pending test, see [10-TESTING.md](10-TESTING.md)).

Follow-ups. Why does an empty or punctuation-only query match everything? Both engines tokenise it to nothing and treat "no tokens" as "no text filter". Is that sensible? It is documented and consistent; a product decision may prefer an empty result.

Trade-offs and traps. Do not accept "the benchmark looked right" as equivalence. Evidence here: S01-07, `SearchEquivalenceTest`.

### Q26. An administrator imports 40,000 rows while the site is busy. What happens, and what could go wrong? (A)

Answer. Path: auth check, media type check, body read capped at 5 MiB (the whole body, up to 5 MiB, is held in memory as bytes and then as a `String`: OPEN limitation), strict UTF-8 decode, tokenise (stops past 50,000 rows), validate every row, then `store.importCsv`, which is `synchronized`: it builds a new `ArrayList` of old plus new books, constructs a new `CatalogSnapshot` (id map, SKU set, full inverted index rebuilt) and publishes it with one volatile write. Readers keep using the old snapshot until their request ends and never block; new requests see the new version. The recommendation cache needs no invalidation because the key includes `catalogVersion`.

Costs and risks: the import thread does O(N) work and allocation (ESTIMATE: tens of milliseconds at 10,000 books, hundreds at 50,000, boxed `Integer` lists during index construction); two snapshots are alive at the same time; a second concurrent import waits on the monitor; at the 200,000-book ceiling with the default 512 MiB heap the transient double footprint might exhaust memory (UNVERIFIED limitation; the check list and known limitations are in [17-VERIFICATION.md](17-VERIFICATION.md)); the import runs on a request thread, so its CPU competes with search.

Follow-ups. What if the process crashes mid-import? Nothing was published; the catalogue is in memory and returns to the seed fixture on restart (no durability, by design). How would you make it safe in production? Stage the file, validate offline, import in a separate job, swap atomically, audit, rate-limit.

Trade-offs and traps. "Atomic" here means atomic visibility, not durability. Evidence here: S01-10, `CsvImporterTest.storeRefusesAnImportThatWouldExceedTheCatalogueCeiling`.

### Q27. "Latency spikes of 300 ms: switch to ZGC." What do you do before agreeing? (A)

Answer. Verify the spikes are GC pauses. Correlate spike timestamps with GC log pause lines (`-Xlog:gc*`) or `jdk.GCPhasePause` events; if no pause of that size exists the cause is elsewhere (lock contention Q2, CPU saturation Q3, downstream, safepoint outside GC, container throttling). If pauses are the cause, find out why: a G1 humongous allocation storm, a heap that is too small, a mixed-collection backlog or an allocation bug (Q4) may be cheaper to fix than a collector change. Only then run an A/B on a canary replica with the same load, using `scripts/gc-compare.sh` for a controlled first look, and compare pause p99 and max, throughput, CPU and footprint.

Follow-ups. What would you record? JDK build, heap, live set, cores, flags, workload, repeated runs. What risk does a collector change carry? Different memory footprint and CPU profile, different tuning knobs, behaviour under allocation spikes.

Trade-offs and traps. Do not accept a vendor claim as evidence for your workload. Evidence here: S01-03, [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md).

### Q28. The service is killed by the container platform although the application never logged an OutOfMemoryError. Explain. (A)

Answer. The kernel or orchestrator kills a process whose resident memory exceeds the container limit (an out-of-memory kill, typically exit status 137), which is independent of Java's heap limit. JVM memory is more than heap: metaspace, thread stacks (200 Tomcat threads by default here), code cache, direct buffers, GC data structures (ZGC and G1 have non-trivial overhead), JFR buffers. Setting `-Xmx` equal to the container limit leaves no room for these.

Guidance: size the heap as a fraction of the limit (the JVM's default maximum heap in a container is a quarter of the limit unless set; verify for your JDK build), monitor RSS as well as heap, use `-XX:MaxRAMPercentage` consciously, and `-XX:+ExitOnOutOfMemoryError` plus a restart policy for true Java OOMs. Week 01 stays out of containers on purpose (ADR-013): the heap lessons carry over, the memory accounting gets harder.

Follow-ups. How would you observe it? Container metrics for working set, JVM `jcmd PID VM.native_memory` (needs `-XX:NativeMemoryTracking`), `jvm.memory.*` metrics. What is different on the Mac lab? There is no memory limit besides physical RAM.

Trade-offs and traps. State clearly that this is not demonstrated in Week 01 (see [04-CONCEPTS.md](04-CONCEPTS.md) list of items not demonstrated). Evidence here: [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [adr/ADR-013-no-containers-in-week-01.md](adr/ADR-013-no-containers-in-week-01.md).

---

## Part E - Five senior-architect defence questions

Format: the challenge as a stakeholder or review board would phrase it, a recommended structure for the answer, the quantified or evidential core, what you concede, and what would reverse the decision. The longer treatment is in [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

### D1. "It is a bookstore. Why is the catalogue in memory and not in a database?" (A, ADR-003)

Answer structure. State the purpose first: this project is a JVM performance laboratory; the measurable subject is heap, GC, CPU and complexity inside one process. A database would put the interesting costs (I/O, connection pools, query plans) in a different process and change what the scenarios measure; those topics start in Week 02 and Week 03.

Quantified core (ESTIMATE). 10,000 books occupy a few megabytes including index (about 62,000 posting entries); the code caps the catalogue at 200,000 books, where footprint and a transient second snapshot approach the default heap. Reads need no I/O, so S01-04's CPU hotspot is attributable to the algorithm and not to a driver or disk.

Concede. No durability, no multi-replica consistency, no concurrent writers beyond one serialised importer, restart loses imports. These are acceptable only because the data is synthetic and the lab is single-process.

Reversal triggers. A second replica, durable imports, catalogue growth beyond the ceiling, or any requirement for transactions. Then move to PostgreSQL (Week 02 onward) and keep the in-process index as a cache. Evidence: [adr/ADR-003-in-memory-catalogue-no-database.md](adr/ADR-003-in-memory-catalogue-no-database.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md).

### D2. "A reviewer wants the `LeakyRecommendationCache` deleted: shipping a known leak is negligence." (A, ADR-006)

Answer structure. Agree with the risk, then show the controls. The flawed baseline exists so that the leak is demonstrated, measured and diagnosed with real tools (S01-01: heap histogram, heap-after-GC, `/cache/stats`) rather than described. Controls: it is selected only by `booknest.cache.mode=leaky`; `CacheConfig` throws `IllegalStateException` at start-up unless `booknest.lab.enabled=true` too; the default is `bounded`; `scripts/start.sh --leaky` refuses without `--lab`; the server is bound to loopback; tests assert both the guard and the unbounded behaviour (`configurationHonoursModeAndGuardsTheLeakyBaseline`).

Quantified core. Leaky: about 3,000 sessions retain about 187.5 MiB (PREDICTED); bounded: at most 500 entries, about 31 MiB. Class size: 47 lines for the baseline against 65 for the fix.

Concede. A class that is never used in production still costs review attention and a build artefact; if the baseline were ever reachable without the lab flag the review comment would be right.

Reversal triggers. Move the baseline to a test-scoped class or a separate source set if it ever appears in a production configuration profile, or after Week 01 is archived. Evidence: [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md).

### D3. "Your benchmark harness is hand-written. Why should anyone trust a number from it?" (A, ADR-009)

Answer structure. Nobody should trust the absolute numbers, and the code says so (`note=indicative only; hand-written harness, not JMH`). The decision uses the benchmark for an order-of-magnitude contrast (O(N) scan against expected O(1) hash lookup at N = 10,000, a gap of about two orders of magnitude, PREDICTED) where harness error is small relative to the effect. Mitigations are built in: warm-up round discarded, several rounds with min, mean and max, a printed checksum against dead-code elimination, a positional ArrayList control.

Cost comparison. JMH would add a dependency, an annotation processor, forked JVM runs and a longer build; that is the right tool for any decision that turns on a small ratio. Week 01 keeps the toolchain minimal because the lesson includes why hand-written harnesses mislead (S01-09 hypotheses).

Concede. Results can differ by large factors between machines and runs; no claim in the documents rests on them.

Reversal triggers. Any decision or published claim that depends on a ratio below roughly 10x, any comparison of two similar implementations, or a regression gate in CI: use JMH. Evidence: [adr/ADR-009-hand-written-timing-harness-vs-jmh.md](adr/ADR-009-hand-written-timing-harness-vs-jmh.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).

### D4. "ZGC is the modern collector. Why is G1 your default?" (A, ADR-007)

Answer structure. Default means "what we run until evidence says otherwise". G1 is the JDK default, well understood, tuned for balanced throughput and pause and efficient on small heaps; BookNest's heap is 512 MiB with a modest live set and a latency target in milliseconds, a regime where G1's pauses are expected to be small. Generational ZGC (Java 21 flags `-XX:+UseZGC -XX:+ZGenerational`) trades extra concurrent work and footprint for pause times that do not scale with heap size; its payoff appears with large heaps and strict tail-latency objectives.

Evidence plan rather than assertion. S01-03 runs the same workload under both with identical heap, producing GC logs and operations per second; the assertions deliberately do not name a winner; blank tables in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) hold the results.

Concede. No measurement exists yet (checks C-04), so "G1 is better here" is a hypothesis; the decision is "default to G1, compare, and be ready to switch with one flag".

Reversal triggers. Measured p99.9 latency violating the objective with a GC-pause root cause, heap growth to multiple GiB, and spare CPU headroom. Also revisit on JDK upgrade: later JDKs changed the generational ZGC flags (verify before reuse). Evidence: [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md).

### D5. "Why are admin and lab endpoints inside the same process rather than in a separate admin service behind proper authentication?" (A, ADR-011)

Answer structure. Match controls to threat model. The deployment is a single local process on a developer laptop bound to 127.0.0.1; the attacker model is another local process or a mistaken remote exposure, not the internet. The controls are layered and testable: loopback binding, admin off by default (503), per-run random token generated into a mode-600 file and passed via environment and curl standard input, constant-time compare, size, type and row limits, lab endpoints present only when `booknest.lab.enabled=true` (otherwise 404 because the controller bean does not exist), engine override refused (400) outside lab mode, actuator limited to health and metrics.

Cost comparison. A separate admin service plus identity provider adds a second deployable, TLS, token issuance and revocation: operations cost that dwarfs the lab. AdminAuth is 35 lines; `LabController` is 76 lines and capped (kb x count at most 65,536 KiB, n at most 40, hold at most 200 ms).

Concede. A shared token has no identity or audit and sits in the process environment, so JFR files and heap dumps may contain it (C-13); loopback binding is not authentication. None of this is a production design, and the documents say so.

Reversal triggers. Any non-loopback binding, any second user, any deployment outside the laptop, any real data: move to an identity provider, separate management plane, audit logging and TLS (Weeks 19 and 20). Evidence: [adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md), [12-SECURITY.md](12-SECURITY.md), `SecureDefaultsApiTest`.

---

## Self-assessment checklist

| Skill | Evidence you can give | Ready |
|---|---|---|
| Distinguish leak from large cache | Heap after GC trend, histogram, evictions counter (Q1) | blank |
| Read a thread dump | BLOCKED versus WAITING, owner stack (Q2) | blank |
| Use JFR for CPU and allocation | Samples named, stack depth caveat (Q3, Q4) | blank |
| Handle an OOM safely | Dump handling, ExitOnOutOfMemoryError (Q5) | blank |
| Explain coordinated omission | Open versus closed model (Q6) | blank |
| Defend immutability and volatile | Happens-before argument (Q8, Q20) | blank |
| Choose structures by access pattern | ArrayList, HashMap, index (Q7, Q9, Q16) | blank |
| Say what the lab does not prove | Limits of each claim (every question) | blank |

The "Ready" column is for your own marks after practice; it is intentionally blank.
