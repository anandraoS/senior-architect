# 22 - Decision Defense (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Nothing was compiled, tested or run when this was written. All numbers are PREDICTED, ILLUSTRATIVE or ESTIMATE; line counts are `wc -l` counts of the generated files and may be off by one for files without a trailing newline. Measurement tables are blank. No claim is made that a technology is universally best.

Purpose: a senior architect is paid to make decisions that survive hostile questions. This document prepares the defence of each Week 01 decision: the stakeholder question, the 30-second answer, the quantified trade-off, the competing proposal and why it lost for now, the cost in code and complexity, the evidence status, and the measurable condition that would reverse the decision. The decisions themselves are recorded in [adr/README.md](adr/README.md) and ADR-001 to ADR-013; this file is the rehearsal room, not the record.

Related: [13-QUESTIONS.md](13-QUESTIONS.md) (defence questions D1 to D5), [15-LEADERSHIP.md](15-LEADERSHIP.md) (how to run a defence), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in section 4, known defects and limitations in section 8), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. Decision register

| ADR | Decision | Status of evidence | Cheapest alternative that lost | Reversal cost (ESTIMATE) |
|---|---|---|---|---|
| [001](adr/ADR-001-java-21-lts.md) | Java 21 LTS | Toolchain feature use is static; builds UNVERIFIED (C-01) | Java 17 | Low to medium: flags and a few APIs |
| [002](adr/ADR-002-spring-boot-4-spring-mvc.md) | Spring Boot 4.0.0 with Spring MVC | UNVERIFIED (C-01, C-15, C-16) | Boot 3.5.x with MVC | Medium: 6 web-facing files, one POM line |
| [003](adr/ADR-003-in-memory-catalogue-no-database.md) | In-memory catalogue, no database | Design only | PostgreSQL | High: persistence, import, consistency |
| [004](adr/ADR-004-immutable-snapshot-copy-on-write.md) | Immutable snapshot, one volatile reference | Unit and API tests written; NOT EXECUTED | ReadWriteLock over mutable structures | Medium: reader contract is used everywhere |
| [005](adr/ADR-005-inverted-index-vs-linear-scan.md) | Inverted index (linear scan kept as lab baseline) | S01-04, S01-07 NOT EXECUTED | Linear scan; Lucene | Low: behind the `BookSearch` interface |
| [006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) | Bounded LRU with a leaky lab baseline | S01-01 NOT EXECUTED | Caffeine | Low: behind the `RecommendationCache` interface |
| [007](adr/ADR-007-g1-default-with-zgc-comparison.md) | G1 default, ZGC comparison | S01-03 NOT EXECUTED (C-04) | Generational ZGC default | Very low: one flag |
| [008](adr/ADR-008-jfr-as-the-profiler.md) | JFR as the profiler | S01-04, S01-06 NOT EXECUTED (C-05) | async-profiler | Low: scripts and docs |
| [009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md) | Hand-written timing harness | S01-09 NOT EXECUTED | JMH | Low: one class |
| [010](adr/ADR-010-custom-load-generator-vs-k6-jmeter.md) | Custom load generator | Scenarios NOT EXECUTED (C-14) | k6 | Low to medium: scripts and scenarios |
| [011](adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md) | Loopback, token admin, lab endpoints | Secure-default tests written; NOT EXECUTED (C-13, C-19) | Separate admin service with identity provider | Medium: new component |
| [012](adr/ADR-012-shell-scripts-maven-wrapper-bootstrap.md) | Shell scripts, wrapper generated on the Mac | UNVERIFIED (C-07, C-09) | Makefile or Maven exec profiles | Medium: 1,576 lines of bash to port |
| [013](adr/ADR-013-no-containers-in-week-01.md) | No containers | Policy | Single-container Compose | Low |

## 2. Shared numbers used in the defences

All values derive from reading the code. They are not measurements; each carries the assumption that produced it.

| ID | Quantity | Derivation | Label |
|---|---|---|---|
| N1 | Bytes per cache entry | padding 65,536 + array header 16 + key, list and record about 300, so about 65,850 | ESTIMATE |
| N2 | Bounded cache size | 500 x 65,850 = 32.9 million bytes, 31.4 MiB | PREDICTED |
| N3 | Leaky cache after 3,000 sessions | 3,000 x 65,850 = 197.6 million bytes, 188.4 MiB | PREDICTED |
| N4 | Worst-case bounded cache by configuration | `padding-bytes` up to 1,048,576 and `max-entries` unvalidated above 1: 500 entries about 500 MiB, which equals the default heap | PREDICTED (a configuration hazard, see section 16) |
| N5 | Distinct tokens in the synthetic corpus | 12 adjectives, 15 nouns, 7 places, 10 first names, 10 last names, plus "the", "of", "and", "a", "in" = 59 | PREDICTED |
| N6 | Posting entries | about 6.25 unique tokens per book x 10,000 = about 62,500 ints = about 250 KB | ESTIMATE |
| N7 | Books containing "the" | three of four title templates contain it: about 7,500 of 10,000 | PREDICTED |
| N8 | Books containing "garden" | noun index 0 in 1 of 15 books (667) plus the other-noun slot in the fourth template (about 167), overlap ignored: about 800 | ESTIMATE |
| N9 | Linear query work | 10,000 books x about 6.5 tokens = about 65,000 substring and lowercase operations per query; about 3 to 5 ms CPU on one core | ESTIMATE |
| N10 | Indexed query work (two common words) | two posting lists of about 800: about 1,600 merge steps plus sorting tens of matches: tens of microseconds | ESTIMATE |
| N11 | Indexed query with "the" | 7,500 matches to order: about 7,500 x 13 comparisons about 100,000: a fraction of a millisecond | ESTIMATE |
| N12 | Little's Law bound for `/lab/contend` | one lane, 0.150 s hold: 1 / 0.150 = 6.67 requests per second | PREDICTED |
| N13 | Import cost | O(N) rebuild: tens of milliseconds at 10,000 books, 20x that at 200,000; two snapshots alive at once | ESTIMATE |
| N14 | Catalogue memory | about 350 bytes per book: about 3.5 MB at 10,000, about 70 MB at 200,000, transiently doubled during import | ESTIMATE |
| N15 | Recommendation miss cost | 10,000 score computations and a size-10 heap: on the order of 0.1 to 0.3 ms | ESTIMATE |
| N16 | Code sizes (lines) | `LoadGenerator` 324, `Cli` 66, `BoundedRecommendationCache` 65, `LeakyRecommendationCache` 47, `CacheConfig` 28, `IndexedBookSearch` 83, `LinearBookSearch` 36, `SearchOrdering` 32, `Tokens` 49, `CatalogSnapshot` 91, `CatalogStore` 84, `AdminAuth` 35, `LabController` 76, `LookupBenchmark` 113, `GcWorkload` 145, `OomDrill` 73, `AdminController` 88, 15 scripts 975, 10 scenarios 601, 68 tests in 7 classes | counted (after the review round) |
| N17 | Spring coupling | 12 of 41 main source files import Spring; 29 (domain, search, cache implementations, lab tools) do not | counted |
| N18 | Web-facing files | `BookController` 90, `RecommendationController` 42, `CacheStatsController` 23, `AdminController` 76, `LabController` 76, `ApiExceptionHandler` 43: 350 lines | counted |

Example consequence of N1 and N4: the defaults are safe (31 MiB), but a mistaken pair of settings can make a "bounded" cache as large as the heap; a count bound is not a byte bound. This is stated openly in the defences below and listed as a configuration hazard in section 16.

## 3. ADR-001: Java 21 LTS

Stakeholder questions: "A newer long-term-support release exists (verify the current one). Why Java 21?" and "Why not stay on 17, which everything supports?"

30-second answer: the curriculum fixes Java 21 and it is the installed toolchain on the execution machine; it contains the three JDK features Week 01 needs: virtual threads (final in 21), generational ZGC (opt-in flag in 21) and a mature JFR. The code already depends on Java 19-21 APIs.

Quantified trade-off:
- Features lost on 17: virtual threads (`--vthreads`, and `LoadGenerator.runOpen` uses `Executors.newVirtualThreadPerTaskExecutor` inside try-with-resources, which also needs `ExecutorService` to be `AutoCloseable`, added after 17), generational ZGC (S01-03 compares it), pattern-matching conveniences used in `ApiExceptionHandler` and `switch` expressions (available earlier). So 17 would cost at least two scenarios and one tool rewrite.
- A newer LTS gains little for the lab and costs flag changes: generational ZGC became the default and the old non-generational mode was removed in later releases, so `-XX:+ZGenerational` in `scripts/start.sh` and `scripts/gc-compare.sh` would need revisiting (VERIFY before reuse).
- `scripts/lib.sh` `require_java21` enforces major version 21 exactly, which fails loudly rather than producing silent differences.

Competing proposal: "Use the newest LTS." Rebuttal: the lab's value is comparability with the stated toolchain; switch when dependency baselines move. What would change my mind: Spring Boot or a required library dropping Java 21, or vendor security support for 21 ending inside the project's life (verify dates).

Cost and complexity: none added; constraint on contributors (one JDK major).
Evidence status: static review of API use; the build itself is UNVERIFIED (C-01, C-18).
Reversal condition: dependency baseline requires a newer major, or the curriculum advances; action: update the two scripts' ZGC flags, rerun S01-03 and S01-08, and the 68 tests.

## 4. ADR-002: Spring Boot 4.0.0 with Spring MVC (platform threads default)

Stakeholder questions: "Why a framework version nobody on the team has verified?" and "Why not reactive (WebFlux)?"

30-second answer: the curriculum targets Boot 4.x and the version is pinned in one place (`pom.xml`, parent 4.0.0) with the first-build risks listed as checks (C-01 artifact resolution, C-15 package locations, C-16 the `--vthreads` property); MVC suits a CPU-bound, in-memory workload where there is no blocking I/O for reactive code to save.

Quantified trade-off:
- Framework blast radius: 12 of 41 main files import Spring; the domain (`catalog`), `search`, cache implementations and lab tools do not (N17). A framework surprise touches at most the 350 lines of web-facing code (N18) plus `CacheConfig`, `CatalogStore`, `RecommendationService`, `SearchEngines`.
- WebFlux would change every controller signature, complicate stack traces and thread dumps (the very tools Week 01 teaches), and bring no benefit because requests do no I/O.
- Virtual threads are available by switch (`spring.threads.virtual.enabled`); they cannot raise throughput of a CPU-bound path (S01-05 and doc 18 explain the lock case).

Competing proposal: "Pin the last Boot 3.5.x release; it is known to work." Case for: lower first-build risk. Case against: curriculum requires 4.x, and Week 02 onward builds on it. Mitigation: verify C-01 first on the Mac; if resolution fails, fall back to the newest stable line that resolves, record it in this register and in [17-VERIFICATION.md](17-VERIFICATION.md); the core stays framework-free so the fallback is a one-day change (ESTIMATE).

Cost and complexity: one POM parent line; `spring-boot-starter-webmvc` and actuator and test starters only.
Evidence status: UNVERIFIED; this is the largest single unknown of Week 01.
Reversal condition: C-01 or C-15 fail, or a feature the lab needs (for example a measured non-blocking dependency) appears.

## 5. ADR-003: in-memory catalogue, no database

Stakeholder questions: "It is a bookstore, where is the database?" and "What happens to imports when it restarts?"

30-second answer: Week 01 teaches JVM behaviour; a database would move the interesting costs to another process. The catalogue is synthetic and deterministic, so losing imports on restart is acceptable and documented; databases begin in Week 02 and Week 03.

Quantified trade-off:
- Memory (N14): about 3.5 MB at 10,000 books, about 70 MB at the 200,000-book ceiling (ESTIMATE), transiently doubled during import.
- Latency: reads involve no I/O, so S01-04 attributes CPU to the algorithm, not a driver.
- Capability lost: durability, multi-replica consistency, concurrent writers, transactions, queries beyond what the index supports.

Competing proposals: PostgreSQL now (correct for production; adds a container or install, connection pool, schema, and mixes new variables into every JVM experiment); SQLite or H2 embedded (durable single node but still an I/O and JDBC layer; also not representative of the later PostgreSQL labs).

Cost and complexity: none beyond the code; the explicit ceiling (`CatalogStore.MAX_BOOKS` 200,000, `CsvImporter.MAX_ROWS` 50,000) protects the heap.
Evidence status: behaviour covered by `CsvImporterTest` (15 tests); footprint at the ceiling UNVERIFIED (see section 16).
Reversal condition: a second replica, requirement for durable imports, catalogue above the ceiling, or concurrent writers. Action: PostgreSQL as system of record and the snapshot kept as a version-refreshed read cache ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section 5).

## 6. ADR-004: immutable snapshot, copy-on-write, one volatile reference

Stakeholder questions: "Why copy the whole catalogue on every import?" and "Is it really thread-safe?"

30-second answer: reads dominate and writes are rare; an immutable snapshot published through one volatile reference gives lock-free, internally consistent reads (a request sees exactly one catalogue version) and rules out half-applied imports. Writers are serialised with `synchronized` and pay O(N).

Quantified trade-off:
- Read cost: one volatile load, no lock. Write cost: O(N) with N up to 200,000 (N13): tens of milliseconds at 10,000 books and hundreds of milliseconds at the ceiling (ESTIMATE); two snapshots alive during import (N14).
- Consistency: list, id map, SKU set and index always match, which a set of independently mutated concurrent structures cannot guarantee without extra locking.

Weighted comparison (ILLUSTRATIVE; criteria weights sum to 100, scores 1 to 5 are judgement):

| Criterion | Weight | Snapshot plus volatile | ReadWriteLock over mutable structures | ConcurrentHashMap, incremental |
|---|---|---|---|---|
| Lock-free reads | 30 | 5 | 3 | 4 |
| Consistency across structures | 30 | 5 | 5 | 2 |
| Write cost | 15 | 2 | 4 | 5 |
| Memory overhead | 15 | 2 | 4 | 5 |
| Code size and reviewability | 10 | 4 | 3 | 3 |
| Weighted total (score x weight, divided by 5) | 100 | 80 | 78 | 72 |

Reading it honestly: 80 against 78 is within the noise of subjective scoring. The decision is carried by the two criteria that matter most for this workload (readers never wait; invariants hold by construction). If write cost and memory together carried 40 instead of 30 (taking the 10 points from the first two criteria, weights 25, 25, 20, 20, 10), the ReadWriteLock would overtake: 78 against 74. That is a reversal condition, not an embarrassment.

Competing proposal: "Use a ReadWriteLock; copying is wasteful." Rebuttal: readers still pay lock acquisition and are blocked while an import holds the write lock; a long import would stall search. Counter-rebuttal accepted: if imports became frequent the copy cost would dominate.

Cost and complexity: `CatalogSnapshot` 91 lines, `CatalogStore` 84 lines; correctness rests on one rule (never mutate a published snapshot), tested indirectly by store and API tests; a dedicated concurrent stress test is a pending test ([10-TESTING.md](10-TESTING.md)).
Evidence status: tests written (`CsvImporterTest.storeBumpsTheVersionOnlyWhenSomethingIsAccepted`), NOT EXECUTED; no concurrency stress test of snapshot swapping exists yet.
Reversal condition: import frequency times duration exceeds about 5 percent of wall time, or transient memory exceeds a quarter of the heap, or the catalogue outgrows one JVM.

## 7. ADR-005: inverted index versus linear scan

Stakeholder questions: "Why did you write your own search engine?" and "Is the fast path guaranteed to return the same books?"

30-second answer: the profile of the straightforward version is CPU in re-tokenising text on every request; an index built once per snapshot removes that waste with 83 lines of search code and no dependency. Equivalence is by construction (one `Tokens`, one `SearchOrdering`) and by test (`SearchEquivalenceTest`, S01-07).

Quantified trade-off (ESTIMATE, see N5 to N11):
- Linear: about 65,000 token objects per query, about 3 to 5 ms CPU. Indexed for two common words: tens of microseconds. A very common word ("the", 7,500 matches) costs a fraction of a millisecond because ordering the matches dominates: the speed-up is large but smaller than for rare words.
- Memory: about 250 KB for the posting lists plus map overhead.
- The synthetic corpus has only 59 distinct tokens, so posting lists are far longer than in a real catalogue; real speed-ups for rare terms would be larger, for common terms similar.

Weighted comparison (ILLUSTRATIVE):

| Criterion | Weight | Linear scan | Hand-built index | Lucene-class library | Database full-text |
|---|---|---|---|---|---|
| Query cost | 30 | 1 | 4 | 5 | 4 |
| Implementation simplicity | 20 | 5 | 3 | 2 | 2 |
| Feature headroom (prefix, fuzzy, ranking) | 15 | 1 | 2 | 5 | 3 |
| Operational weight (dependencies, services) | 20 | 5 | 5 | 3 | 2 |
| Result determinism and equivalence control | 15 | 5 | 5 | 3 | 3 |
| Weighted total | 100 | 64 | 77 | 74 | 58 |

If feature headroom were weighted at 30 and query cost at 15 (weights 15, 20, 30, 20, 15), the library would win, 74 against 71: that is the reversal trigger.

Competing proposal: "Use a search library from day one." Rebuttal: adds a second data structure with its own consistency, analyser and versions, hides the complexity lesson, and would make S01-07 compare two libraries instead of two algorithms. Accepted limitation: no prefix search, stemming, fuzzy match or relevance; the index is rebuilt, not updated.

Cost and complexity: `IndexedBookSearch` 83 lines, `Tokens` 49, shared `SearchOrdering` 32; the lab baseline `LinearBookSearch` 36 lines is reachable only in lab mode.
Evidence status: S01-04 and S01-07 NOT EXECUTED; unit equivalence tests written (8).
Reversal condition: product needs prefix, fuzzy or relevance search; catalogue exceeds about 200,000 books; update rate makes full rebuilds costly; replicas appear.

## 8. ADR-006: bounded LRU cache with a leaky lab baseline

Stakeholder questions: "Why hand-write a cache when Caffeine exists?" and "Why keep a leaky implementation in the code base?"

30-second answer: the lesson is the difference between bounded and unbounded growth, visible in a dozen lines; the bounded LRU is the fix, the leaky one is the reproducible failure, guarded so it cannot start outside lab mode.

Quantified trade-off:
- Memory (N2, N3): bounded about 31 MiB; leaky about 188 MiB after 3,000 sessions; at 512 MiB heap the leaky cache would exhaust memory at roughly 5,000 to 6,500 distinct sessions (ESTIMATE).
- Benefit of caching here is small: a miss costs 0.1 to 0.3 ms (N15). The cache exists to teach and to demonstrate leak diagnosis, not because the arithmetic demands it; in a service with this miss cost a cache might not be worth its memory. This is stated openly.
- Cost of the single lock: operations are O(1) under `synchronized`; contention only matters at high core counts.
- Hazard: count bound is not a byte bound (N4).

Weighted comparison (ILLUSTRATIVE; lab weights, with "learning visibility" weighted at 40 because it is the stated purpose):

| Criterion | Weight | Own bounded LRU | Caffeine | Redis | Unbounded map |
|---|---|---|---|---|---|
| Hard memory bound | 20 | 4 | 5 | 4 | 1 |
| Hit-ratio quality | 5 | 3 | 5 | 3 | 3 |
| Features (TTL, weight, stampede control) | 10 | 1 | 5 | 4 | 1 |
| Simplicity and dependency weight | 15 | 5 | 4 | 2 | 5 |
| Observability | 10 | 3 | 5 | 4 | 1 |
| Learning visibility | 40 | 5 | 2 | 1 | 3 |
| Weighted total | 100 | 82 | 73 | 49 | 50 |

Reading it honestly: without the learning criterion Caffeine wins clearly; the decision is therefore justified only by the lab's purpose and by the plan to compare no cache, Caffeine and Redis later (Week 13). Solving for the learning weight L (others scaled to 100 minus L), the decision flips below roughly L = 29; if you reject that weight, the decision flips: that is the reversal condition.

Defence of keeping `LeakyRecommendationCache` (47 lines against 65 for the fix): selectable only with `booknest.cache.mode=leaky`; `CacheConfig` throws `IllegalStateException` unless `booknest.lab.enabled=true`; default `bounded`; `start.sh --leaky` requires `--lab`; loopback only; `RecommendationCacheTest.configurationHonoursModeAndGuardsTheLeakyBaseline` asserts the guard.

Cost and complexity: two small classes plus configuration switch; one extra scenario (S01-01).
Evidence status: S01-01 NOT EXECUTED; predicted thresholds in the scenario are explicit.
Reversal condition: need for TTL, weight-based bound or request coalescing (adopt a library); baseline reachable outside lab mode (remove it).

## 9. ADR-007: G1 default, generational ZGC comparison

Stakeholder questions: "ZGC is the modern collector; why default to G1?" and "What would make you switch?"

30-second answer: G1 is the JDK default, balanced and efficient on small heaps; BookNest runs a 512 MiB heap with a modest live set. ZGC trades extra concurrent work and footprint for pauses that do not scale with heap size. The decision is "default to G1, compare on the workload, switch with one flag if evidence says so".

Quantified trade-off (no measurements exist; criteria are stated before the experiment):
- Experiment (S01-03): same `GcWorkload`, heap 512 MiB, live set 128 MiB, 2 threads, 10 s, three repetitions; metrics operations per second, p99 and max latency bounds (power-of-two microseconds), pause lines in the GC log.
- Decision rule (ILLUSTRATIVE): switch only if G1's maximum pause consumes a stated share of the latency objective (for example more than 25 percent of a 100 ms p99 budget, so above 25 ms) and generational ZGC keeps throughput within an agreed loss (for example 10 percent) with acceptable footprint.
- Predicted direction (UNVERIFIED): ZGC shorter stop-the-world pauses; possibly lower throughput on this small heap; the difference may be negligible.

Competing proposals: ZGC by default (rebuttal: a default without evidence is folklore; extra CPU and memory on a small box); Parallel GC (throughput-oriented, long pauses, wrong for latency-sensitive HTTP); Serial (tiny heaps only); Shenandoah (availability depends on the JDK build, verify).

Cost and complexity: one flag pair in two scripts (`start.sh --gc`, `gc-compare.sh`), one workload class (`GcWorkload` 145 lines).
Evidence status: NOT EXECUTED; log layouts UNVERIFIED (C-04).
Reversal condition: measured GC-pause-caused tail-latency violation, heap growth to multiple GiB, spare CPU and memory; or a JDK upgrade that changes the flags.

## 10. ADR-008: JFR as the profiler

Stakeholder questions: "Why not async-profiler, VisualVM or a commercial profiler?" and "Can we profile production with this?"

30-second answer: JFR ships with the JDK, needs no installation, has low overhead and records CPU samples, allocation samples, locks and GC. Week 01 installs no extra tools.

Quantified trade-off:
- Sampling: `profile` settings sample Java stacks about every 10 ms and default settings about every 20 ms (JDK configuration files; verify). A 10-second run with 4 busy threads therefore yields on the order of 1,000 to 4,000 execution samples (ESTIMATE), enough for a clear hotspot but not for rare paths.
- Overhead: documented as low single digits for default settings; UNVERIFIED on this machine; the scenarios do not measure it.
- Limits: native frames and off-CPU wall-clock time are not what `ExecutionSample` shows; plain `jfr print` shows five frames per stack unless `--stack-depth` is raised (`scripts/jfr-hotspots.sh` now passes `--stack-depth 64`; FIXED statically, see section 16, check C-05).
- Sensitivity: recordings can contain the process environment, including the per-run admin token (C-13).

Competing proposals: async-profiler (native frames, wall-clock, flame graphs; third-party install, macOS specifics to verify); VisualVM (GUI install); manual `jstack` sampling (safepoint bias, labour); commercial profilers (licence cost).

Cost and complexity: `jfr-hotspots.sh` 78 lines of shell and awk parsing an unstable text layout (fallback: open the file in JDK Mission Control).
Evidence status: S01-04 and S01-06 NOT EXECUTED.
Reversal condition: need for native or wall-clock profiling (add async-profiler on the Mac later, document install), or continuous production profiling policy.

## 11. ADR-009: hand-written timing harness instead of JMH

Stakeholder questions: "Why should anyone trust numbers from a hand-written harness?" and "When would you use JMH?"

30-second answer: nobody should trust absolute numbers and the output says so. The harness is used for an order-of-magnitude contrast (scan versus hash at N = 10,000) where its error is small relative to the effect; JMH is the right tool when a decision turns on a small ratio.

Quantified trade-off:
- Effect size: about 5,000 string comparisons per scan versus one hash probe: a gap of roughly two orders of magnitude (ESTIMATE). Harness error from warm-up, dead-code elimination and timer granularity is typically a factor of a few: smaller than the effect.
- Controls present in `LookupBenchmark` (113 lines): one discarded warm-up round, multiple measured rounds with min, mean and max, printed checksum, a positional ArrayList control.
- Cost of JMH: a dependency and annotation processing, forked JVMs, longer runs; plus a different lesson (using a framework instead of understanding the pitfalls).

Competing proposals: JMH (correct tool; deferred); a test-based benchmark (flaky, mixes concerns); no benchmark, asymptotics only (the specification requires the comparison).

Evidence status: S01-09 NOT EXECUTED; the asserted properties are only ordering (hash faster than scan), never a ratio.
Reversal condition: any decision depending on a ratio below about 10x, comparison of similar implementations, published numbers, or a regression gate.

## 12. ADR-010: custom load generator instead of k6 or JMeter

Stakeholder questions: "Why write a load tool?" and "Is it trustworthy for latency?"

30-second answer: the scenarios need a deterministic request count with placeholders (S01-01 needs exactly 3,000 distinct sessions), an open arrival model with latency from the intended send time, a hard loopback-only guard and no installation. 324 lines of Java plus a 66-line argument parser do that.

Quantified trade-off:
- Capability kept: closed model (`--users`, up to 64), open model (`--rate`, up to 2,000 per second, `--max-inflight`, dropped arrivals counted, `generator_max_lag_ms`), `--requests N`, warm-up exclusion, timeouts, p50 p95 p99 max, status counts.
- Capability absent: multi-step scripted flows, HTTP/2, TLS, distributed generation, rich reports, ramps. It also has known limits: percentiles cover completed requests only; the `percentiles_optimistic=true` warning now appears for dropped arrivals AND for timeouts or connection errors (fixed in the review round, static, not executed; section 16), but it is a warning, not a correction, and no automated test covers the accounting.
- Install cost avoided: no extra software; the JVM that runs the app runs the generator on the same machine (CPU contention is a risk, disclosed by the lag metric and C-14 for file descriptors).

Competing proposals: k6 (scripting, constant-arrival-rate executors, thresholds, single binary; install on the Mac), JMeter (GUI, XML plans, heavier), wrk or hey (simple, closed-loop). The specification names k6 or JMeter for later flash-sale labs; Week 01 does not need them.

Evidence status: NOT EXECUTED.
Reversal condition: scripted multi-step flows, HTTP/2, thresholds as pass/fail gates, distributed load (Week 02 onward adopts k6 or JMeter).

## 13. ADR-011: loopback binding, token admin, lab-only endpoints

Stakeholder questions: "Why admin and lab endpoints in the same process?" and "Is a shared token acceptable?"

30-second answer: match controls to the threat model: a local process on a developer machine. Controls are layered and tested: `server.address=127.0.0.1`; admin disabled (503) when no token is configured; per-run random token in a mode-600 file, passed through the environment and curl's standard input; constant-time compare; 5 MiB, `text/csv`, 50,000-row and 200,000-book limits; `/lab/*` absent (404) and the engine override refused (400) unless `booknest.lab.enabled=true`; actuator limited to health and metrics.

Quantified trade-off:
- Code size: `AdminAuth` 35 lines, `LabController` 76 lines (every endpoint capped: `kb` x `count` at most 65,536 KiB, `n` at most 40, hold at most 200 ms), `CacheConfig` guard 28 lines.
- Tests: `SecureDefaultsApiTest` (7) and parts of `BookNestApiTest` (14).
- Residual risks (accepted, disclosed): shared token without identity or audit; token in the process environment visible to the same user and possibly inside JFR files and heap dumps (C-13); loopback is not authentication; no rate limiting on 401.

Competing proposal: separate admin service with an identity provider and TLS. Rebuttal: adds a second deployable, token issuance and revocation, certificates: operations cost far above the lab's value, and the data is synthetic. Accepted.

Evidence status: tests written, NOT EXECUTED; relaxed binding of `BOOKNEST_ADMIN_TOKEN` UNVERIFIED (C-19).
Reversal condition: any non-loopback binding, second user, real data, or use outside the laptop: identity provider, separate management plane, audit logging, TLS (Weeks 19 and 20).

## 14. ADR-012: shell scripts and Maven wrapper bootstrap

Stakeholder questions: "Why 1,576 lines of bash?" and "Where is the Maven wrapper?"

30-second answer: scripts are the documented, copyable way to run everything on macOS with no extra tooling; the wrapper consists of binary files that text-only generation must not fabricate, so `scripts/_mvn.sh` prefers `./mvnw` when it exists and falls back to the installed Maven, and the wrapper is generated once on the Mac (`mvn -N wrapper:wrapper -Dmaven=3.9.9`, check C-07).

Quantified trade-off:
- Size: 15 scripts, 975 lines (`lib.sh` 285); 10 scenarios, 601 lines.
- Compatibility: written for macOS bash 3.2 (no associative arrays, no `mapfile`, no `${var,,}`); verification C-09. `.env` files are parsed, never sourced, and only six documented keys are read.
- Safety properties coded: bounded waits, path checks, `stop.sh` refuses to signal a pid that is not `booknest.jar`, `reset.sh` refuses unless the resolved path equals the project's `.run` and `--yes` is given.

Competing proposals: Makefile (not richer, same bash underneath), Maven exec profiles (poor for process control), Python scripts (allowed by the specification for scripts, but would add a runtime dependency to the story), Gradle (different build tool), committing a wrapper binary (forbidden: never fabricate binaries).

Evidence status: UNVERIFIED (C-07, C-09, C-05).
Reversal condition: wrapper generated and committed (then `_mvn.sh` already uses it), scripts become hard to maintain, or Windows support is needed (move orchestration into Java or a task runner).

## 15. ADR-013: no containers in Week 01

Stakeholder questions: "Everything runs in containers; why not this?" and "How do you know your heap lessons apply there?"

30-second answer: containers add memory limits, CPU throttling, a virtualisation layer on macOS and more tooling hops, all of which confound the first lessons on heap, GC and profiling; the JVM lessons transfer, and container effects are taught later with a lab of their own.

Quantified trade-off (all ESTIMATE, VERIFY ON THE MAC; nothing measured):
- RAM: a container runtime on Apple Silicon runs a Linux virtual machine; budget on the order of one to two GiB of the 16 GiB for it at idle (not measured here).
- Diagnostics: `jcmd` and JFR need an exec hop; heap dumps need a volume.
- Accounting: container limits count non-heap memory, so `-Xmx` plus overhead must stay below the limit; Q28 in [13-QUESTIONS.md](13-QUESTIONS.md) shows the failure mode.

Competing proposal: one-container Compose. Case for: closer to production. Case against: confounds S01-03 and S01-08 and adds an install prerequisite before the first lesson.

Evidence status: policy decision; no experiment needed.
Reversal condition: Week 02 needs PostgreSQL; the container-orchestration week studies limits.

## 16. Honest gaps: where the defence is thin

| Gap | Why it matters | Status |
|---|---|---|
| `jfr print` default stack depth (five frames) in `scripts/jfr-hotspots.sh` | The "inclusive application frames" view, and S01-04's assertion for `LinearBookSearch.search`, could miss frames deeper than five | FIXED in the code (the script passes `--stack-depth 64`; static, not executed); frames deeper than 64 are still cut; UNVERIFIED on the Mac (C-05) |
| `percentiles_optimistic` only for dropped arrivals | Timeouts and connection errors also have no latency sample, so percentiles could look better than reality | FIXED in the code (the flag is printed when `dropped > 0` or `timeouts + connection_errors > 0`; statuses are counted in the measured window only); the survivors' percentiles remain flattering and no test covers the accounting |
| Cache count bound versus byte size (N4) | `max-entries` has no upper validation and `padding-bytes` may reach 1 MiB; 500 entries then reach about 500 MiB | OPEN configuration hazard |
| Footprint at the 200,000-book ceiling with the default 512 MiB heap | Peak during import may be about 150 to 250 MB (ESTIMATE); headroom with a full cache is unverified | UNVERIFIED limitation |
| Admin body decoding and size | Malformed UTF-8 used to be silently replaced; now it is rejected with 400 `invalid_csv` (strict decode). The body, up to 5 MiB, is still read fully into memory before parsing | decoding FIXED in the code (static, not executed); full in-memory read OPEN |
| No stampede protection in the recommendation cache | Concurrent misses for the same key all compute | OPEN, documented design limitation (Q10, Q11) |
| No snapshot-swap stress test | Concurrency evidence for ADR-004 is by reasoning and indirect tests | OPEN, pending test ([10-TESTING.md](10-TESTING.md)) |
| Loopback bind and INV-14/INV-15 | The bind test asserts the `server.address` property, not the socket; the load generator's loopback rule (INV-14) and the no-half-applied-import rule (INV-15) have no automated test | OPEN test gaps |
| `start.sh --port N` | Not persisted: the other scripts and the scenarios use `BOOKNEST_PORT` / 20101 | OPEN |
| Scenario `set -e` | The `{ ... } \| tee \|\| status=$?` group ignores `set -e`; only `start.sh` is guarded | OPEN |
| Every measurement | All results tables are blank | NOT EXECUTED |

## 17. Cross-cutting competing proposals

| Proposal | Benefit | Cost (ESTIMATE, person-days) | Verdict now | Condition to adopt |
|---|---|---|---|---|
| Add Redis for recommendations | Shared cache across replicas | 3 to 5 plus an install | Reject for Week 01 | More than one replica and a measured low per-replica hit ratio (Week 13) |
| Move catalogue to PostgreSQL | Durability, multi-replica | 8 to 12 | Defer to Week 02 | Any trigger in section 5 |
| Adopt a search library | Prefix, fuzzy, relevance | 5 to 8 | Defer | Product requirement or catalogue growth |
| Replace the LRU with Caffeine | TTL, weights, stampede control | 1 to 2 | Defer to Week 13 comparison | Need for any of those features |
| Adopt JMH and k6 immediately | Rigour, scripting | 2 to 4 | Defer | Small-ratio decisions or multi-step flows |
| Containerise now | Production parity | 2 to 3 plus RAM | Reject for Week 01 | Memory-limit or orchestration lessons |
| Switch to WebFlux | Fewer threads for I/O-bound services | 5 to 8 | Reject | A blocking-I/O-bound workload that profiles show is thread-starved |
| Move to a newer LTS | Newer features, longer support | 1 to 2 | Defer | Dependency baseline or support dates |

## 18. Reversal cost ordering

Cheap to reverse (change confined behind an interface or a flag): ADR-007 (flag), ADR-009 (one class), ADR-010 (tool), ADR-008 (scripts and docs), ADR-006 (`RecommendationCache` interface), ADR-005 (`BookSearch` interface), ADR-013 (policy), ADR-012 (scripts).
Medium: ADR-011 (a new component), ADR-002 (web-facing files), ADR-001 (flags, a few APIs).
Expensive: ADR-003 (data placement affects import, consistency and scaling), ADR-004 (the snapshot contract is used by every read path).

Rule used in reviews: spend defence effort in proportion to reversal cost; do not over-argue cheap, reversible choices and do not accept expensive ones without a stated trigger.

## 19. Hostile question rehearsal

| Hostile question | Strong answer in one line | Evidence to cite |
|---|---|---|
| "You never ran this." | Correct: status is GENERATED / NOT EXECUTED and every number is labelled; the first task on the Mac is the 20 checks. | [17-VERIFICATION.md](17-VERIFICATION.md) section 4 |
| "Your numbers are made up." | They are derivations from the code with stated assumptions and labelled; the tables are blank until measured. | Section 2 here |
| "Why is a known leak in the repo?" | Guarded, lab-only, tested, and it is the reproducible failure for S01-01. | `CacheConfig`, `RecommendationCacheTest` |
| "Immutable copies are wasteful." | O(N) per rare import against lock-free consistent reads; here is the trigger that flips it. | Section 6 |
| "Why not Lucene?" | Equivalence control and a complexity lesson; matrix shows it winning if feature headroom matters more. | Section 7 |
| "Prove the new search returns the same results." | Shared tokenizer and ordering, 8 unit tests, 14-query HTTP scenario, shadow comparison plan. | S01-07, [13-QUESTIONS.md](13-QUESTIONS.md) Q25 |
| "ZGC is better." | Maybe; run S01-03 with your workload; criteria are stated in advance. | Section 9 |
| "Virtual threads would double throughput." | Not for a CPU-bound in-memory service; the serial lock stays serial. | S01-05, Q13 |
| "The admin token is insecure." | Agreed for production; here it is loopback, per-run, never on a command line; residual risks are listed. | Section 13 |
| "Why not JMH?" | Effect size two orders of magnitude; JMH when ratios are small. | Section 11 |
| "Your load tool hides overload." | The closed model can; the open model measures from the intended time and reports drops and lag; remaining limits are listed. | Section 12, Q6 |
| "Why no containers?" | Isolation of JVM lessons; container accounting comes later. | Section 15, Q28 |
| "Why Boot 4.0.0 unverified?" | One-line pin, 12 files exposed, a defined fallback and checks C-01, C-15, C-16. | Section 4 |
| "What would you do differently with a month?" | Run everything, fill the tables, fix the reported script hazards, add a snapshot stress test and property-based equivalence tests. | Section 16 |

## 20. Preparing your own defence

1. Pick one ADR. Write the six-part structure from [15-LEADERSHIP.md](15-LEADERSHIP.md) section 4 on one page: context, options, decision, evidence (mark predictions), consequences, reversal triggers.
2. Replace the ILLUSTRATIVE weights above with your own and see whether the decision flips; record the flip point.
3. After running the lab, replace every ESTIMATE in section 2 you rely on with a measurement and its conditions (machine, JDK, flags, workload, runs), keeping the old estimate beside it to learn your estimation error.
4. Rehearse the hostile table aloud; ask a colleague to add two questions you did not expect.
