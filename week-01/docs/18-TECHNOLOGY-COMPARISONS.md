# 18 - Technology comparisons (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run. Every number is PREDICTED (derived from stated reasoning), ILLUSTRATIVE (a worked example), ESTIMATE or UNVERIFIED. Every results table is blank; a blank row means NOT EXECUTED. Commands that depend on macOS, JDK output formats or Spring Boot 4 behaviour are marked "verify on the Mac".

Working directory for every command is `week-01` unless stated. The parent folder name of the repository contains a space, so quote any absolute path you build yourself.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md) (scenario scripts), [11-PERFORMANCE.md](11-PERFORMANCE.md) (method, open versus closed, tuning experiments in section 12), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20, known defects in section 8), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), the decisions in [adr/README.md](adr/README.md), and the reusable measurement discipline in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) sections 14 and 15.

## 1. Method shared by all comparisons

### 1.1 What a fair comparison needs

| Rule | Why | How it is applied here |
|---|---|---|
| Same requirement | A faster program that returns different answers is not a faster program. | CMP-03 requires identical totals and ordered ids (scenario S01-07, test `SearchEquivalenceTest`). CMP-04 uses the same service code under both caches. |
| Same workload | Different request mixes change the answer. | One URL, one set of query parameters, one user count or arrival rate per pair. |
| One variable | Two changes at once cannot be attributed. | Each comparison varies one thing (a data structure, a collector flag, an engine query parameter, a cache mode, a recorder, a thread property). |
| Warm-up discarded | JIT compilation and cache fill distort the first seconds. | `--warmup` of `scripts/load.sh`; the first round of `LookupBenchmark` is discarded. `GcWorkload` has no warm-up (a limitation, see CMP-02). |
| Repeat and alternate | One run proves nothing; order effects exist (thermal state, page cache). | Three runs per arm, alternating the order (A B B A A B). Record the order. |
| State the model | Closed generators hide overload. | Each load row names the model (closed users or open rate). |
| Check the generator | A saturated generator under-reports latency. | Open mode prints `generator_max_lag_ms` and `dropped`; read them before reading percentiles. |
| Record the environment | Results are meaningless without it. | Fill the run header below. |

### 1.2 Run header (copy once per session; blank)

| Field | Value |
|---|---|
| Comparison ID and scenario ID |  |
| Date |  |
| Machine (model, RAM), macOS version |  |
| Other applications running |  |
| JDK vendor and full version (`java -version`) |  |
| Spring Boot version resolved |  |
| Dataset (books, customers, seed) |  |
| Heap and collector flags |  |
| Workload model, users or rate, warm-up, duration |  |
| Repeats and order |  |
| Generator health (`dropped`, `generator_max_lag_ms`) |  |
| Status | NOT EXECUTED |

### 1.3 Which comparison answers which question

```mermaid
flowchart TD
    Q["What are you deciding?"] --> D1["Which structure for lookup by key?"]
    Q --> D2["Which collector for a bounded heap?"]
    Q --> D3["Which algorithm for search?"]
    Q --> D4["How should a cache retain entries?"]
    Q --> D5["Which tool finds the cause?"]
    Q --> D6["Which thread model serves requests?"]
    D1 --> C1["CMP-01 scenario S01-09"]
    D2 --> C2["CMP-02 scenario S01-03"]
    D3 --> C3["CMP-03 scenarios S01-04 and S01-07"]
    D4 --> C4["CMP-04 scenario S01-01"]
    D5 --> C5["CMP-05 scenarios S01-04, S01-05, S01-06"]
    D6 --> C6["CMP-06 composite, no scenario script"]
```

### 1.4 Labels used in the predictions

Each prediction carries a confidence word: HIGH (follows from the code and complexity alone), MEDIUM (follows from the code plus typical JVM behaviour), LOW (depends on hardware, JDK build or details that could not be checked). A prediction that is wrong is a result, not an embarrassment: record it in the results table and explain it.

---

## 2. CMP-01: ArrayList versus HashMap (lookup by key)

Decision record: [adr/ADR-009-hand-written-timing-harness-vs-jmh.md](adr/ADR-009-hand-written-timing-harness-vs-jmh.md) (method), [adr/ADR-003-in-memory-catalogue-no-database.md](adr/ADR-003-in-memory-catalogue-no-database.md). Scenario S01-09.

### 2.1 Alternatives

| Alternative | Lookup by SKU | Lookup by position | Ordered iteration | Notes |
|---|---|---|---|---|
| `ArrayList<Book>` scan | O(N) | O(1) | yes (insertion order) | The structure the catalogue list uses (`CatalogSnapshot.books()`), right for iteration and positional access. |
| `HashMap<String,Book>` | expected O(1) | not applicable | no | What a key lookup needs; costs memory per entry and a one-time build. |
| `ArrayList<Book>` by index | not applicable | O(1) | yes | Included as the pattern where a list is the correct tool. |
| `TreeMap<String,Book>` (not run) | O(log N) | not applicable | sorted by key | Needed for range or prefix queries; not implemented in Week 01. |
| Sorted array plus binary search (not run) | O(log N) | O(1) | sorted | Cheap memory, costly updates. |

The project already applies the decision: `CatalogSnapshot` keeps a `HashMap<Long,Book>` for id lookup and a `HashSet<String>` for SKU membership, because `CsvImporter` checks every imported row against the catalogue. ILLUSTRATIVE cost if that check were an `ArrayList` scan: a 50,000-row import against 200,000 books averages 100,000 comparisons per row, 5 x 10^9 string comparisons in total, against 50,000 hash probes.

### 2.2 Runnable variants and exact commands

All variants use `scripts/lookup-bench.sh`, which passes its arguments to `com.senior.booknest.lab.LookupBenchmark`. The program accepts `--size` (100..2,000,000), `--lookups` (1..1,000,000) and `--rounds` (1..20). Keys are chosen as `positions[i] = (i * 7919) mod size`, the same keys for the scan and the hash lookup; the position pattern uses the same positions.

| Variant | Command | Purpose |
|---|---|---|
| V1 default | `bash scripts/lookup-bench.sh` | 10,000 books, 2,000 lookups, 5 rounds (the S01-09 configuration). |
| V2 scenario | `bash scripts/run-scenario.sh S01-09` | Same plus scripted assertions and a result file under `.run/results/`. |
| V3 size sweep | `bash scripts/lookup-bench.sh --size 100 --lookups 2000 --rounds 5`, then `--size 1000`, `--size 10000`, `--size 100000` | Show how each pattern scales with N. Do not exceed 100,000 for the scan: at 2,000,000 books one round costs on the order of 10^9 string comparisons per 1,000 lookups (ESTIMATE, minutes). |
| V4 lookup count | `bash scripts/lookup-bench.sh --size 10000 --lookups 200 --rounds 10`, then `--lookups 20000` | Show that per-lookup means are stable and that totals scale linearly. |
| V5 repeat | Run V1 three times, alternate with a three-minute rest | Show run-to-run spread (thermal state). |

The harness cannot explore sizes below 100, so the small-N crossover (counterexample 1) cannot be demonstrated with it; use JMH (pending experiment, ADR-009).

### 2.3 Equivalent requirement and workload

- Same `List<Book>` (the first N books of `SyntheticData`), same set of 2,000 keys, one JVM, one thread, sequential timing in the order scan, hash, index.
- Requirement equivalence is partial by design: the scan and the hash answer "which book has this SKU"; the position access answers "which book is at position p". They are compared because choosing between them is the decision, not because they are interchangeable.
- Checksum: each round adds the ids found; the final line `checksum=` prevents dead-code elimination and shows that all three patterns did real work.

### 2.4 Semantic differences

| Aspect | ArrayList scan | HashMap get | ArrayList index |
|---|---|---|---|
| Question answered | first element equal to the key | the value for the key | the element at a position |
| Complexity per lookup | O(N), average N/2 for present keys | expected O(1), worst O(log N) with tree bins for `Comparable` keys | O(1) |
| Memory | 4 bytes per slot (compressed references) | ESTIMATE about 40 to 50 bytes extra per entry (node, hash, table slots) | none extra |
| Build cost | none | one `put` per element, O(N) | none |
| Absent key | scans everything, returns nothing | one probe | out-of-range exception |
| Duplicate keys | returns the first | last `put` wins | not applicable |
| Order | list order | unspecified | list order |
| Mutation under concurrency | not thread-safe | not thread-safe | not thread-safe; the snapshot uses immutable copies (ADR-004) |
| Needs `hashCode`/`equals` | `equals` only | both, consistently | neither |

### 2.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-01-1 | At 10,000 books, `arraylist_scan` mean is orders of magnitude larger than `hashmap_get` (ratio between 10^2 and 10^4). | MEDIUM |
| P-01-2 | `arraylist_scan` grows about linearly with `--size`: a tenfold size gives roughly a tenfold per-lookup mean. | HIGH |
| P-01-3 | `hashmap_get` and `arraylist_index` stay nearly flat from size 100 to 10,000 and may rise modestly at 100,000 (cache misses). | MEDIUM |
| P-01-4 | `arraylist_index` is the cheapest of the three (a few nanoseconds). | MEDIUM |
| P-01-5 | Run-to-run spread of the means is a few percent to tens of percent on a passively cooled laptop; the ordering never changes. | MEDIUM |
| P-01-6 | S01-09 prints `PASS` on all three assertions (hash faster than scan, index faster than scan, checksum present). | HIGH |

Reasoning for P-01-1 (ILLUSTRATIVE): the scan visits on average about 5,000 books per lookup and each visit dereferences a record, then a string, then compares bytes (a few nanoseconds); 5,000 x about 3 ns is about 15 microseconds, against a hash lookup of tens of nanoseconds.

### 2.6 Results (blank)

| Run | Size | Lookups | Rounds | scan mean (ns) | hash mean (ns) | index mean (ns) | scan/hash ratio | checksum | Status |
|---|---|---|---|---|---|---|---|---|---|
| 1 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 |  |  |  |  |  |  |  |  | NOT EXECUTED |

Size sweep (blank):

| Size | scan mean (ns) | hash mean (ns) | index mean (ns) | Status |
|---|---|---|---|---|
| 100 |  |  |  | NOT EXECUTED |
| 1,000 |  |  |  | NOT EXECUTED |
| 10,000 |  |  |  | NOT EXECUTED |
| 100,000 |  |  |  | NOT EXECUTED |

### 2.7 Decision criteria

| Question | Choose HashMap when | Choose ArrayList when |
|---|---|---|
| Access pattern | repeated lookups by a stable key | iteration, positional access, small N |
| Lookups per build | more than about 2 to 3 per element built (the build costs about one scan) | one or two lookups in total |
| Memory | an extra ESTIMATE 40 to 50 bytes per element is acceptable | memory-bound |
| Ordering | order does not matter, or use `LinkedHashMap` | order matters |
| Range or prefix queries | use `TreeMap` or an index, not `HashMap` | not applicable |

Break-even rule: building the map pays for itself after roughly (build cost) / (scan cost minus hash cost) lookups, which is a small number once N is in the thousands.

### 2.8 Counterexamples

1. Very small N (for example fewer than about 16 elements, ESTIMATE): a scan is cache-friendly and can match or beat hashing; the hash adds a hash computation and an indirection.
2. A single lookup per list: building a map costs a full pass, which is the cost of one scan.
3. Keys with poor `hashCode` or an attacker-chosen collision set degrade a `HashMap` bin (tree bins mitigate only for `Comparable` keys).
4. Mutable keys: a key whose hash changes after insertion is lost in the map and still found by a scan.
5. Ordered or range access: a `HashMap` is the wrong structure regardless of speed.
6. Memory-constrained heaps: 10,000 entries are small, 50,000,000 are not.

### 2.9 Not demonstrated

JMH-grade numbers, `TreeMap` and binary-search variants, resizing cost, and hash-collision behaviour. See the pending experiment in ADR-009.

---

## 3. CMP-02: G1 versus generational ZGC on the same bounded heap

Decision record: [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md). Scenario S01-03. Checks C-04 (flags).

### 3.1 Alternatives

| Alternative | Flags (Java 21) | Used here |
|---|---|---|
| G1 (default) | `-XX:+UseG1GC` | yes |
| Generational ZGC | `-XX:+UseZGC -XX:+ZGenerational` | yes |
| Non-generational ZGC | `-XX:+UseZGC` only | no (named only) |
| ParallelGC | `-XX:+UseParallelGC` | no; one extra `run_one` line in `scripts/gc-compare.sh` adds it |
| Shenandoah | vendor-dependent | no (not in every JDK distribution, UNVERIFIED) |

### 3.2 Runnable variants and exact commands

Standalone workload (`GcWorkload`): builds a live set of 64 KiB blocks, then worker threads allocate 16 KiB temporary arrays; about one operation in 1,000 replaces a block of the live set; each operation's wall time goes into a power-of-two microsecond histogram. Output keys: `ops`, `ops_per_sec`, `op_latency_p99_upper_bound_us`, `op_latency_max_upper_bound_us`, `gc_pause_count`, `gc_pause_total_ms`, `gc_beans`, `checksum`. Pause totals sum only beans without "Cycles" or "Concurrent" in the name.

| Variant | Command | Purpose |
|---|---|---|
| V1 scenario | `bash scripts/run-scenario.sh S01-03` | 10 s each, heap 512m, live set 128 MiB, 2 threads, assertions on completion and collector identity only. |
| V2 direct | `bash scripts/gc-compare.sh --seconds 30 --heap 512m --live-mb 128 --threads 2` | Longer run; prints a side-by-side table and the log-derived pause line counts. |
| V3 live set sweep | `bash scripts/gc-compare.sh --seconds 20 --heap 512m --live-mb 0`, then `--live-mb 64`, `--live-mb 256`, `--live-mb 384` | Pause time versus live set (the limit is 80 percent of the heap, so 409 MiB at 512m). |
| V4 heap sweep | `bash scripts/gc-compare.sh --seconds 20 --heap 256m --live-mb 64`, then `--heap 1024m --live-mb 256` (write 1024m, not 1g: the script's heap pattern requires at least two digits before the unit) | Collector behaviour as headroom changes. |
| V5 thread sweep | `bash scripts/gc-compare.sh --seconds 20 --heap 512m --live-mb 128 --threads 1`, then `--threads 4`, `--threads 8` | Allocation rate and CPU competition (eight cores shared with the operating system). |
| V6 service level | see below | The same two collectors under the real service. |

V6, service under an allocation-heavy request (lab mode). Run the G1 arm, stop, then the ZGC arm; keep everything else identical.

```bash
bash scripts/start.sh --heap 512m --gc g1 --lab --gc-log .run/logs/cmp02-g1.log
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=64&count=100' --mode open --rate 100 --duration 30 --warmup 5
bash scripts/stop.sh
bash scripts/start.sh --heap 512m --gc zgc --lab --gc-log .run/logs/cmp02-zgc.log
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=64&count=100' --mode open --rate 100 --duration 30 --warmup 5
bash scripts/stop.sh
```

Each request allocates 6,400 KiB, so 100 requests per second is about 625 MiB per second of allocation (ILLUSTRATIVE arithmetic). Longest pause from a log (works for both collectors; verify the line format on the Mac):

```bash
grep -E 'Pause.*[0-9]ms *$' .run/logs/cmp02-g1.log | awk '{ v = $NF; sub(/ms$/, "", v); if (v + 0 > m) m = v + 0 } END { print "max_pause_ms=" m }'
grep -E 'Pause.*[0-9]ms *$' .run/logs/cmp02-zgc.log | awk '{ v = $NF; sub(/ms$/, "", v); if (v + 0 > m) m = v + 0 } END { print "max_pause_ms=" m }'
```

### 3.3 Equivalent requirement and workload

Same JVM build, same `-Xms` equal to `-Xmx`, same live set, same thread count, same duration, same code, run one after the other (never concurrently). The G1 arm runs first in `gc-compare.sh`, so any thermal or page-cache advantage goes to the first arm; repeat with the arms swapped by editing the order of the two `run_one` lines (record that you did) or use V6, which you can order freely.

Former caveat (FIXED in the review round, static and not executed; [17-VERIFICATION.md](17-VERIFICATION.md) section 8 item 35): in `GcWorkload` the original `ArrayList<byte[]> live` used to stay referenced by `main` while replaced blocks were written only into the copied array `liveArray`; if the JVM kept `live` reachable (an interpreted frame normally does), replaced blocks would not have been garbage and the live set would have grown with every replacement, contradicting the "old blocks die" design. The code now sets `live = null` after `toArray()`, so the array is the only owner of the live set. This is a reading of the code, not a measurement: it is still sensible to read heap-after-GC at the end of each GC log and discard a comparison in which it grows steadily.

### 3.4 Semantic differences

| Aspect | G1 | Generational ZGC |
|---|---|---|
| Design | region-based, generational, stop-the-world evacuation with a pause-time goal, concurrent marking | concurrent marking and relocation, load barriers, generational in Java 21 with the extra flag |
| Pause behaviour | pauses grow with live set and survivor volume (target 200 ms by default, configurable) | pauses are designed to stay very short and independent of heap size (UNVERIFIED on this machine) |
| Throughput | usually higher on small heaps | barrier and concurrent-thread overhead (UNVERIFIED) |
| Memory footprint | lower | higher; multi-mapped memory complicates RSS accounting (verify on the Mac) |
| Large objects | humongous allocation (size at least half a region) takes whole regions; not exercised by this workload or by S01-08 (256 KiB blocks) | different handling; no humongous regions |
| Failure when allocation outruns reclamation | long pauses or full collection | allocation stalls (threads wait for memory) |
| Observability | `Pause Young`, `Pause Full`, `Pause Remark`, `Pause Cleanup` lines | `Pause Mark Start`, `Pause Mark End`, `Pause Relocate Start` lines; most work appears as concurrent phases |

Pause line counts from the two logs are not comparable: one ZGC collection prints several short pauses and one G1 collection prints one. `scripts/gc-compare.sh` says so in its closing note.

### 3.5 Expected observations (PREDICTED; no winner is asserted)

| ID | Prediction | Confidence |
|---|---|---|
| P-02-1 | Both runs complete (`ops` at least 1) and both logs identify the collector (`g1_log_ok=true`, `zgc_log_ok=true`). | HIGH |
| P-02-2 | G1 pause lines are few and of milliseconds; ZGC pauses are individually shorter (sub-millisecond to low milliseconds). | MEDIUM |
| P-02-3 | `ops_per_sec` of G1 is equal to or modestly above ZGC on a 512 MiB heap with eight shared cores; the margin is small and reversible between runs. | LOW |
| P-02-4 | `op_latency_max_upper_bound_us` shows a larger value for G1 than ZGC only if a G1 pause is longer than the histogram resolution (factor of two bucket). | LOW |
| P-02-5 | Increasing `--live-mb` raises G1 pause times more than ZGC pause times. | MEDIUM |
| P-02-6 | At the smallest headroom (`--live-mb 384` on 512m) ZGC may show allocation stalls or G1 may show a full collection; at least one arm degrades visibly. | LOW |

### 3.6 Results (blank)

| Run | Collector | Heap | Live MiB | Threads | ops | ops/s | p99 upper bound (us) | max upper bound (us) | gc_pause_count | gc_pause_total_ms | log pause lines | max pause (ms, from log) | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | G1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 1 | ZGC generational |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | G1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | ZGC generational |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | G1 |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | ZGC generational |  |  |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

Service-level variant V6 (blank):

| Collector | Offered (req/s) | Completed (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | dropped | generator_max_lag_ms | max GC pause (ms) | CPU % (process) | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| G1 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| ZGC generational |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 3.7 Decision criteria

| Question | Favours G1 | Favours ZGC |
|---|---|---|
| Latency SLO versus pause p99 after tuning | pauses already within the SLO | pauses exceed the SLO |
| Heap size | small to moderate | large (multi-gigabyte) |
| Spare CPU for concurrent GC threads | few spare cores | several spare cores |
| Memory footprint matters | yes | no |
| Throughput priority (batch) | yes (or ParallelGC) | no |
| Operational familiarity | mature tuning knowledge | newer, fewer knobs |

Rule: choose only from a measurement on your workload at production-like heap and traffic, and keep the flags in version control.

### 3.8 Counterexamples

1. A throughput-bound batch job on a heap of one gigabyte or less often finishes sooner under G1 or ParallelGC than under ZGC.
2. A service with a 100 ms latency SLO and G1 pauses of 5 ms gains nothing from ZGC.
3. A container with one or two CPUs running ZGC: concurrent threads compete with request threads.
4. An allocation rate higher than ZGC can reclaim concurrently on a small heap produces allocation stalls, which appear as long operation latency (the case where ZGC's maximum can be worse than G1's).
5. G1 humongous allocation (objects of at least half a region, 512 KiB for a 1 MiB region) behaves very differently from the 16 KiB and 64 KiB blocks used here, so this comparison says nothing about large-object workloads. (The S01-08 drill deliberately uses 256 KiB blocks, below that threshold, so it does not exercise humongous allocation either.)

### 3.9 Not demonstrated

Heaps above 512 MiB, container limits, JDK versions other than 21, Shenandoah, Parallel and Serial collectors, and tuning flags (`MaxGCPauseMillis`, `G1HeapRegionSize`, soft max heap).

---

## 4. CMP-03: linear scan versus inverted index (search)

Decision record: [adr/ADR-005-inverted-index-vs-linear-scan.md](adr/ADR-005-inverted-index-vs-linear-scan.md). Scenarios S01-04 (CPU, JFR) and S01-07 (equivalence). Test `SearchEquivalenceTest`. Check C-05.

### 4.1 Alternatives

| Alternative | Per-query cost | Build and update cost | In the code |
|---|---|---|---|
| Linear scan with re-tokenisation (`LinearBookSearch`) | O(N x text length), a token list allocated per book | none | lab-only baseline |
| Inverted index with sorted posting lists (`IndexedBookSearch`) | O(sum of posting lengths) plus O(m log m) ordering | O(N x tokens) per snapshot, rebuilt on every import | production default |
| Pre-tokenised linear scan (not run) | O(N) | per-book token sets | not implemented |
| Embedded Lucene or OpenSearch (not run) | sublinear, relevance scoring | segment merges | Week 13 |
| Database full-text (not run) | sublinear | index maintenance | Week 13 |

### 4.2 Runnable variants and exact commands

The engine is selected per request with `engine=linear|indexed`, and only when lab mode is on (otherwise HTTP 400).

| Variant | Command | Purpose |
|---|---|---|
| V1 scenario | `bash scripts/run-scenario.sh S01-04` | 4 closed users, 10 s per engine after 2 s warm-up, under JFR; asserts identical totals, no errors, indexed throughput not below linear, CPU samples present, `LinearBookSearch.search` in the stacks. |
| V2 equivalence | `bash scripts/run-scenario.sh S01-07` | 14 queries, linear and indexed totals and ordered ids must match. |
| V3 manual closed | see below | Same as V1 without JFR, longer duration. |
| V4 open model | see below | Latency from the intended send time at a fixed arrival rate. |
| V5 query classes | see below | Selective, common, empty and genre-only queries. |
| V6 build cost | `time bash scripts/start.sh --heap 512m --seed-books 10000`, stop, then `--seed-books 100000`, stop | Start-up time includes the index build (not isolated; JVM and Spring start-up dominate at 10,000). |

V3, closed model:

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 20 --warmup 3
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' --users 4 --duration 20 --warmup 3
bash scripts/stop.sh
```

V4, open model. Choose a rate below the linear engine's capacity so both engines complete the same offered load and the comparison is of latency; then raise the rate for the indexed engine only. `percentiles_optimistic=true` means arrivals were dropped or requests timed out or failed to connect (they have no latency sample), so the percentiles of the survivors are not trustworthy.

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --mode open --rate 50 --duration 20 --warmup 3
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' --mode open --rate 50 --duration 20 --warmup 3
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=indexed' --mode open --rate 500 --duration 20 --warmup 3
bash scripts/stop.sh
```

V5, query classes (run each query for both engines with `--users 4 --duration 10 --warmup 2`):

| Class | Query string | Why |
|---|---|---|
| selective, two words | `q=silent+garden&limit=20` | small posting lists |
| common word | `q=the&limit=20` | large posting list (ILLUSTRATIVE: about 7,500 of 10,000 books) |
| phrase of common words | `q=of+the+north&limit=20` | intersection of a mid-size and a large list |
| empty query | `q=&limit=20` | matches everything; both engines scan and sort the whole catalogue |
| genre only | `genre=cooking&limit=20` | empty text plus a filter: same code path in both engines |
| deep page | `q=the&limit=20&offset=5000` | ordering cost dominates |

Estimated sizes (ILLUSTRATIVE, from the title templates in `SyntheticData`): the token "the" occurs in three of the four title templates, so about 75 percent of books; "of" occurs in one template, about 25 percent; every title containing "of" also contains "the", so `of the` matches the same books as `of`.

### 4.3 Equivalent requirement and workload

Identical `total` and identical ordered ids for the same `q`, `genre`, `limit`, `offset`, snapshot and JVM. Equivalence is a code property: one tokenizer (`Tokens`, maximal ASCII letter and digit runs, lower-cased) and one ordering and paging rule (`SearchOrdering`: rating descending, id ascending) are shared. It is verified offline by `SearchEquivalenceTest` and over HTTP by S01-07. The workload is identical except for the `engine` parameter. Measure after warm-up: the first requests include JIT compilation of both code paths.

### 4.4 Semantic differences

| Aspect | Linear | Indexed |
|---|---|---|
| Match rule | every query token is in the book's title and author tokens | the same, by intersecting posting lists |
| Empty query | all books (after genre filter) | all books (after genre filter), same code shape |
| Query with only separators | tokens empty, matches all | tokens empty, matches all |
| Unknown token | scans everything, finds nothing | returns immediately with total 0 |
| Allocation per query | a token list (and token strings) per book: ESTIMATE about 5 MB at 10,000 books | query token set, match list, sorted copy, page: ESTIMATE tens of kilobytes for selective queries |
| Memory resident | none | index inside the snapshot (ESTIMATE well under 1 MiB at 10,000 books) |
| Cost of an import | none | O(N) rebuild of the whole index (ADR-004) |
| Reachable in production | no (lab mode only) | yes |

### 4.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-03-1 | S01-07 prints PASS: 14 queries, totals equal and ordered ids equal. | HIGH |
| P-03-2 | S01-04: totals equal for the linear and indexed engine; no failed requests. | HIGH |
| P-03-3 | S01-04: indexed `throughput_rps` is at least the linear value; for the selective query the ratio is between 10 and 100. | LOW (ratio), HIGH (ordering) |
| P-03-4 | JFR CPU stacks of the linear arm contain `LinearBookSearch.search` and `Tokens.of`; top frames include `String` and `ArrayList` operations. Caveat: plain `jfr print` truncates stacks to 5 frames by default, which could hide `LinearBookSearch.search` from the summary; the script now passes `--stack-depth 64` (17 section 8 item 1, FIXED statically, not executed; see section 6.2). | MEDIUM (frames in the recording), MEDIUM (visible in the script summary, pending check C-05) |
| P-03-5 | The linear engine's throughput is nearly independent of the query (always scans); the indexed engine's varies with selectivity. | HIGH |
| P-03-6 | For `q=the`, the empty query and `genre=cooking`, the indexed advantage shrinks to a small factor (ESTIMATE 1x to 10x) because ordering the matches dominates. | MEDIUM |
| P-03-7 | Linear shows markedly more young collections than indexed for the same duration (GC log). | MEDIUM |
| P-03-8 | Open model at 50 requests per second: linear p99 is much larger than indexed p99; indexed at 500 requests per second keeps `dropped=0` unless the generator is the limit. | LOW |
| P-03-9 | Start-up with `--seed-books 100000` is slower than with 10,000, but not by a factor of ten (framework start-up is a fixed cost). | LOW |

### 4.6 Results (blank)

Closed model (V3 or S01-04):

| Run | Engine | Users | Warm-up (s) | Duration (s) | Completed | Throughput (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Errors | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | linear |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 1 | indexed |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | linear |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 | indexed |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | linear |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 | indexed |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

Open model (V4):

| Engine | Rate (req/s) | Completed (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | dropped | generator_max_lag_ms | percentiles_optimistic | Status |
|---|---|---|---|---|---|---|---|---|---|
| linear | 50 |  |  |  |  |  |  |  | NOT EXECUTED |
| indexed | 50 |  |  |  |  |  |  |  | NOT EXECUTED |
| indexed | 500 |  |  |  |  |  |  |  | NOT EXECUTED |

Query classes (V5; throughput in requests per second, closed, 4 users):

| Query class | total matches | linear throughput | indexed throughput | ratio | Status |
|---|---|---|---|---|---|
| selective, two words |  |  |  |  | NOT EXECUTED |
| common word |  |  |  |  | NOT EXECUTED |
| phrase of common words |  |  |  |  | NOT EXECUTED |
| empty query |  |  |  |  | NOT EXECUTED |
| genre only |  |  |  |  | NOT EXECUTED |
| deep page |  |  |  |  | NOT EXECUTED |

Allocation and GC (from `--gc-log` and `scripts/jfr-hotspots.sh FILE alloc`):

| Engine | Young collections during the run | Allocation samples | Top allocated class | Status |
|---|---|---|---|---|
| linear |  |  |  | NOT EXECUTED |
| indexed |  |  |  | NOT EXECUTED |

### 4.7 Decision criteria

| Factor | Favours the index | Favours the scan |
|---|---|---|
| Catalogue size | thousands and above | tens of books |
| Query rate | high | rare |
| Update rate | rare or batched (the rebuild is O(N)) | constant single-book updates without a rebuild strategy |
| Query shape | selective multi-term | empty or very common terms |
| Features needed | exact term match | stemming, fuzzy, relevance: neither engine; use an external engine |
| Memory | index fits in the heap | memory is the binding constraint |

### 4.8 Counterexamples

1. Tiny catalogue: a scan of 100 books takes microseconds; an index adds code and a rebuild step for no visible gain.
2. Empty and very common queries: both engines end in "collect most books, sort them, take a page"; the index saves only the filter.
3. Constant updates: every import rebuilds the whole index and allocates a second one transiently.
4. Deep pagination: ordering m matches is O(m log m) in both engines regardless of how the matches were found.
5. Non-ASCII text: the shared tokenizer treats non-ASCII letters as separators; the index inherits this limitation and so does the scan, which is why equivalence holds and why neither is suitable for a multilingual catalogue.

### 4.9 Not demonstrated

Relevance ranking, stemming, fuzzy search, incremental index maintenance, an external search engine, and index memory measured with a heap histogram.

---

## 5. CMP-04: bounded LRU cache versus unbounded (leaky) cache

Decision record: [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md). Scenario S01-01. Checks C-06 and C-10.

### 5.1 Alternatives

| Alternative | Bound | Eviction | In the code |
|---|---|---|---|
| `BoundedRecommendationCache` (access-ordered `LinkedHashMap`, `synchronized`) | entries (default 500) | least recently used | production default |
| `LeakyRecommendationCache` (`HashMap`, `synchronized`) | none | none | lab-only flawed baseline (needs `--lab --leaky`) |
| Caffeine with weigher and TTL (not run) | bytes and age | W-TinyLFU | named as the production choice |
| Shared Redis (not run) | server policy | server policy | Week 13 |
| Remove `session` from the key (not run) | key cardinality becomes bounded (customers x limits x versions) | none needed | the root-cause fix recommended by S01-01 |

### 5.2 Runnable variants and exact commands

| Variant | Command | Purpose |
|---|---|---|
| V1 scenario | `bash scripts/run-scenario.sh S01-01` | 3,000 unique sessions, 4 users, heap 512m, leaky phase then bounded phase; asserts size, evictions and heap difference. |
| V2 reuse versus unique | see below | Show hit ratio of the bounded cache with a small key space versus unique keys. |
| V3 capacity sweep | `BOOKNEST_CACHE_MAX_ENTRIES=100 bash scripts/start.sh --heap 512m`, then `2000`, with the V2 unique-session load | Effect of the bound on size, evictions and hit ratio (the environment variable is bound to `booknest.cache.max-entries` by relaxed binding; verify on the Mac, same mechanism as C-19). |
| V4 leak to exhaustion (fault injection) | see below | Controlled out-of-memory in a 256 MiB service JVM. Optional; run last. |

V2, hit ratio with a reusable key space (session derived from the customer id gives 100 distinct keys) versus unique sessions (3,000 distinct keys):

```bash
bash scripts/start.sh --heap 512m
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=s{c}' --users 4 --requests 3000 --duration 60
curl -sS http://127.0.0.1:20101/cache/stats
bash scripts/stop.sh
bash scripts/start.sh --heap 512m
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=u-{n}' --users 4 --requests 3000 --duration 60
curl -sS http://127.0.0.1:20101/cache/stats
bash scripts/stop.sh
```

V4, leak to exhaustion. Each unique session adds one entry of about 64 KiB (the padding), so a 256 MiB heap holds a few thousand entries (ESTIMATE about 3,000 to 3,500 after the framework's own use). Expect error responses or connection failures once memory is exhausted, and log lines mentioning `OutOfMemoryError`. The JVM may stay alive but unhealthy; always finish with `stop.sh`. No heap dump is configured for this run, so no sensitive file is created.

```bash
bash scripts/start.sh --heap 256m --lab --leaky --gc-log .run/logs/cmp04-leak256.log
bash scripts/load.sh --url 'http://127.0.0.1:20101/recommendations?customerId={c}&session=x-{n}' --users 4 --requests 8000 --duration 120 --timeout-ms 10000
curl -sS http://127.0.0.1:20101/cache/stats
bash scripts/stop.sh
```

To observe the retained classes while the leaky service is alive, from another terminal: `jcmd "$(cat .run/booknest.pid)" GC.class_histogram | head -n 15` (verify `jcmd` attach on the Mac, check C-11). Look for `byte[]` and `com.senior.booknest.cache.CachedRecommendation`.

### 5.3 Equivalent requirement and workload

Same service code, same API, same keys, same seed data, same load; only `booknest.cache.mode` differs. Business results are identical (the cache never changes a recommendation, only whether it is recomputed); `cacheHit` in the response may differ. The recommendations come from `RecommendationService`: a cache miss computes the top-N over the whole catalogue (a bounded min-heap, O(N log limit)) and stores a value with a byte padding.

### 5.4 Semantic differences

| Aspect | Bounded | Leaky |
|---|---|---|
| Maximum entries | 500 (configurable) | unlimited |
| Eviction | LRU, counted in `evictions` | none, `evictions` always 0 |
| `/cache/stats` `maxEntries` | the bound | -1 |
| Hit ratio under unique keys | near zero (eviction before reuse) | near zero (never reused) |
| Hit ratio under a small key space | near 100 percent after warm-up | the same |
| Heap behaviour | flat after reaching the bound | grows linearly with distinct keys |
| Failure | none from the cache itself | `OutOfMemoryError` after enough distinct keys |
| Concurrency | one monitor, O(1) sections | one monitor, O(1) sections |
| Stampede protection | none (two simultaneous misses both compute) | none |

### 5.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-04-1 | Leaky `size` is at least 2,900 after 3,000 unique sessions (script threshold); bounded `size` is at most 500. | HIGH |
| P-04-2 | Bounded `evictions` is at least 2,400 (3,000 distinct keys minus 500 retained is 2,500). | HIGH |
| P-04-3 | Heap after a forced GC: leaky is about 188 MiB above the baseline (3,000 x 64 KiB), bounded about 31 MiB; the script asserts only a difference of at least 50 MiB. | MEDIUM |
| P-04-4 | V2 reuse run: `hits` is about 2,900 and `misses` about 100 (100 distinct keys, 3,000 requests); V2 unique run: `hits` near 0. | HIGH |
| P-04-5 | V3 with `max-entries=2000` and unique sessions keeps `size` at 2,000 and `evictions` at about 1,000. | HIGH |
| P-04-6 | V4: the leaky service fails or degrades near 3,000 to 3,500 entries on a 256 MiB heap; GC log shows repeated full collections before failure. | LOW |

### 5.6 Results (blank)

| Run | Mode | Max entries | Sessions | Cache size | Evictions | Hits | Misses | Heap after GC (MiB) | Errors | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| S01-01 | leaky |  | 3000 |  |  |  |  |  |  | NOT EXECUTED |
| S01-01 | bounded |  | 3000 |  |  |  |  |  |  | NOT EXECUTED |
| V2 | bounded, session s{c} |  |  |  |  |  |  |  |  | NOT EXECUTED |
| V2 | bounded, session u-{n} |  |  |  |  |  |  |  |  | NOT EXECUTED |
| V3 | bounded, max 100 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| V3 | bounded, max 2000 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| V4 | leaky, heap 256m |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 5.7 Decision criteria

| Question | Guidance |
|---|---|
| Is key cardinality bounded by design? | If yes (for example customer id times limit), an unbounded map is safe; if any key part is client-controlled, bound it. |
| Bound by count or bytes? | Bytes when entry sizes vary; count only when sizes are uniform. |
| Is there a freshness requirement? | Add a TTL; a bound limits size, a TTL limits age. |
| How many replicas? | More than one: a shared cache or accept per-replica duplication and cold-start costs. |
| Are concurrent misses expensive? | Coalesce them (Caffeine or an explicit in-flight map). |

### 5.8 Counterexamples

1. Cyclic access over a key set slightly larger than the bound (the classic LRU worst case): every access evicts the entry needed next, so the hit ratio falls to zero while a larger or unbounded cache would hit almost always. This cannot be generated with the available URL placeholders, so it is conceptual.
2. If `session` is removed from the key, the number of distinct keys is bounded (100 customers x limits x versions) and the "leaky" cache stops leaking: the flaw is the key design, not the map type.
3. Soft references would "bound" the cache without a count but make eviction depend on garbage collection pressure, which is hard to test.
4. A bound that is too large for the heap (for example `max-entries=20000` at 64 KiB) behaves like a leak.

### 5.9 Not demonstrated

Byte-weighted bounds, TTL expiry, stampede protection, shared cache, hit-ratio sensitivity near 100 percent (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 5).

---

## 6. CMP-05: JFR versus other profilers and diagnostics

Decision record: [adr/ADR-008-jfr-as-the-profiler.md](adr/ADR-008-jfr-as-the-profiler.md). Scenarios S01-04, S01-05, S01-06, S01-01 (histogram). Checks C-05, C-11, C-13, C-18, C-20.

### 6.1 Alternatives

| Tool | Answers | Needs | Run here |
|---|---|---|---|
| JFR with `profile` settings | where CPU goes (sampled stacks), who allocates, GC, lock events, many JVM events | bundled in the JDK | yes |
| `jcmd PID Thread.print` (and `scripts/thread-dump.sh`) | what each thread is doing right now, who holds a lock | bundled | yes |
| GC log (`-Xlog:gc*`) | pause and heap trends | a JVM flag | yes |
| `jcmd PID GC.class_histogram` | which classes occupy the heap | bundled | yes, manually |
| Heap dump (`HeapDumpOnOutOfMemoryError`) | exact retained graph | disk, an analyser | S01-08 only |
| Actuator metrics (`/actuator/metrics/` plus a metric name) | trends: heap, GC pause, CPU | already exposed | yes |
| JDK Mission Control | reads JFR files graphically | separate install | not run |
| async-profiler | CPU and wall-clock flame graphs, native frames | native install, platform permissions | not run |
| VisualVM | live attach, sampling | separate install | not run |
| YourKit or JProfiler | instrumenting and sampling profilers | commercial licence | not run |

### 6.2 Runnable variants and exact commands

All variants use the S01-04 workload (the linear engine under four closed users) so the cause is known in advance.

| Variant | Command | Output to read |
|---|---|---|
| V1 JFR at start | `bash scripts/start.sh --heap 512m --lab --jfr .run/logs/cmp05.jfr`, load below, `bash scripts/stop.sh`, then `bash scripts/jfr-hotspots.sh .run/logs/cmp05.jfr cpu` | `execution_samples=N`, top frames, application frames |
| V2 JFR allocation | `bash scripts/jfr-hotspots.sh .run/logs/cmp05.jfr alloc` | `allocation_samples=N`, top allocation frames |
| V3 JFR summary | `bash scripts/jfr-hotspots.sh .run/logs/cmp05.jfr summary` | event counts per type |
| V4 on-demand JFR (not wrapped by a script; verify on the Mac) | `jcmd "$(cat .run/booknest.pid)" JFR.start name=cmp05b settings=profile filename=.run/logs/cmp05b.jfr duration=30s`, then `jcmd "$(cat .run/booknest.pid)" JFR.check` | a recording without a restart; path is resolved by the target JVM (its working directory is `week-01`) |
| V5 thread dumps | `for i in 1 2 3; do bash scripts/thread-dump.sh; sleep 5; done` while the load runs | `runnable_threads=`, `blocked_threads=` and the dump files under `.run/dumps/` |
| V6 GC log | start with `--gc-log .run/logs/cmp05-gc.log`; `grep -c 'Pause Young' .run/logs/cmp05-gc.log` | young collection frequency |
| V7 class histogram | `jcmd "$(cat .run/booknest.pid)" GC.class_histogram \| head -n 15` | top classes by instances and bytes |
| V8 metrics | `curl -sS 'http://127.0.0.1:20101/actuator/metrics/jvm.gc.pause'` and `curl -sS 'http://127.0.0.1:20101/actuator/metrics/process.cpu.usage'` | trend values (names are check C-10) |
| V9 overhead | run the load with and without `--jfr` and compare throughput | JFR cost on this workload |

Load used by V1 to V8 (start the service first; for V1 start it with `--jfr`):

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 30 --warmup 3
```

V9, overhead (two runs, same load, JFR on and off):

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 20 --warmup 3
bash scripts/stop.sh
bash scripts/start.sh --heap 512m --lab --jfr .run/logs/cmp05-overhead.jfr
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20&engine=linear' --users 4 --duration 20 --warmup 3
bash scripts/stop.sh
```

Stack-depth note (verify the option name on the Mac): `jfr print --stack-depth 64 --events jdk.ExecutionSample .run/logs/cmp05.jfr | head -n 80` shows the sampled stacks with up to 64 frames, including the application frames below the library frames. The script `scripts/jfr-hotspots.sh` now passes this option itself (17 section 8 item 1, FIXED statically); the direct command is useful to cross-check the script's summary.

Security: a recording and a heap dump can contain the process environment, which includes the per-run admin token (see [12-SECURITY.md](12-SECURITY.md), check C-13). Delete them with `bash scripts/reset.sh --yes` when finished and never attach them to tickets.

### 6.3 Equivalent requirement and workload

Same service, same flags apart from the recorder, same four-user closed load, same query. Every tool must eventually name the same cause: CPU spent in `LinearBookSearch.search` and `Tokens.of`, with high allocation. The comparison is which tool gets there with what evidence and at what cost.

### 6.4 Semantic differences

| Aspect | JFR execution sample | Thread dump | GC log | Class histogram | Metrics |
|---|---|---|---|---|---|
| Resolution | periodic sampling (about 10 to 20 ms, verify) | one instant per dump | per collection | one instant | per scrape |
| Shows CPU | yes (running Java threads) | only as RUNNABLE state | no | no | process CPU only |
| Shows blocking | not in the CPU samples (monitor and park events exist separately) | yes (BLOCKED, WAITING) | no | no | no |
| Shows allocation | sampled allocation events | no | indirectly | by class, current content | no |
| Cost | low | very low | very low | a safepoint pause | negligible |
| Sensitive content | environment events | stack traces and thread names | none | class names | none |
| Output needs parsing | `jfr print` text (C-05) | text | text | text | JSON (C-06) |

### 6.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-05-1 | V1 reports `execution_samples` well above zero; the recording's stacks contain `com.senior.booknest.search.LinearBookSearch.search` and `com.senior.booknest.catalog.Tokens.of`. The script's application-frame list may omit them while the 5-frame default of `jfr print` applies (17 section 8 item 1); the manual command in section 6.2 shows them. | MEDIUM (recording), LOW (script summary) |
| P-05-2 | V2 reports allocation samples whose top frames are in `Tokens.of` and `String` or `ArrayList` code; the sampled class is `byte[]` or `String`. | MEDIUM |
| P-05-3 | V5: in each dump about four RUNNABLE `http-nio` worker threads sit in `Tokens.of` or `LinearBookSearch.search`; three dumps give about a dozen samples, far fewer than JFR. | MEDIUM |
| P-05-4 | V6: young collections are frequent during the linear load (ESTIMATE about 5 MB garbage per query). | MEDIUM |
| P-05-5 | V7: `byte[]`, `java.lang.String` and `java.util.ArrayList` dominate the histogram; no single retained structure explains the load (garbage, not a leak). | MEDIUM |
| P-05-6 | V9: JFR with the `profile` settings costs a small percentage of throughput (documented as low; expect single-digit percent, UNVERIFIED). | LOW |
| P-05-7 | The CPU profile does not show time spent blocked: running JFR on the `/lab/contend` workload of S01-05 yields few execution samples although latency is high. | MEDIUM |

### 6.6 Results (blank)

| Tool | Cause identified (frame or class) | Evidence quantity (samples, dumps, lines) | Time to find (minutes) | Overhead noted | Status |
|---|---|---|---|---|---|
| JFR cpu |  |  |  |  | NOT EXECUTED |
| JFR alloc |  |  |  |  | NOT EXECUTED |
| Thread dumps (3) |  |  |  |  | NOT EXECUTED |
| GC log |  |  |  |  | NOT EXECUTED |
| Class histogram |  |  |  |  | NOT EXECUTED |
| Actuator metrics |  |  |  |  | NOT EXECUTED |

Overhead (V9):

| Arm | Throughput (req/s) | p99 (ms) | Status |
|---|---|---|---|
| without JFR |  |  | NOT EXECUTED |
| with JFR (profile settings) |  |  | NOT EXECUTED |

### 6.7 Decision criteria

| Question | First tool |
|---|---|
| Where does CPU go? | JFR execution samples (or async-profiler for flame graphs) |
| Who allocates? | JFR allocation samples |
| Why is latency high but CPU low? | thread dumps (BLOCKED, WAITING) and JFR monitor-enter events |
| Is the heap growing? | heap-after-GC trend (GC log, metrics), then class histogram, then a heap dump |
| Is the collector the problem? | GC log pauses and allocation stalls |
| Need a continuous production profile? | continuous JFR at low overhead, with a protected store |

### 6.8 Counterexamples

1. A CPU profile cannot explain a service that is slow but idle (blocked on a lock, a pool or a remote call); S01-05 needs a thread dump.
2. JFR needs a recording window: a problem that occurs once for two seconds can be missed at the sampling interval; an event-based tool or logging is better.
3. Native code and some JIT-inlined frames are attributed imprecisely; a profiler with native frames (async-profiler) may disagree with JFR.
4. A heap dump, not a histogram, is needed to find who retains an object; a histogram shows only counts.
5. The `jfr-hotspots.sh` parser depends on the text layout of `jfr print` (check C-05); on a layout change it reports no samples while the recording is fine; open it in JDK Mission Control or read `jfr print` by hand.

### 6.9 Not demonstrated

async-profiler, JDK Mission Control, VisualVM, commercial profilers, continuous profiling and wall-clock profiling. They are named for comparison only and were not executed.

---

## 7. CMP-06: platform threads versus virtual threads

Decision record: [adr/ADR-002-spring-boot-4-spring-mvc.md](adr/ADR-002-spring-boot-4-spring-mvc.md). No scenario script covers this comparison; it is a composite built only from existing scripts and is RUNNABLE, NOT EXECUTED. Checks C-16 (the property), C-18, C-11.

### 7.1 Alternatives

| Alternative | How selected | Notes |
|---|---|---|
| Platform threads (default) | nothing | Tomcat worker pool, `server.tomcat.threads.max=200`, thread names like `http-nio-20101-exec-N`. |
| Virtual threads | `bash scripts/start.sh --vthreads` (passes `--spring.threads.virtual.enabled=true`) | One virtual thread per request on a small carrier pool; blocking operations normally unmount the virtual thread. |
| Reactive (WebFlux) | not implemented | Week 04. |

### 7.2 Runnable variants and exact commands

Run every variant twice: once with `bash scripts/start.sh --heap 512m --lab` and once with `bash scripts/start.sh --heap 512m --lab --vthreads`. Stop between arms with `bash scripts/stop.sh`.

| Variant | Load command | Question |
|---|---|---|
| V1 CPU-bound read | `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20' --users 8 --duration 20 --warmup 3`, then `--users 64` | Do virtual threads change an in-memory, CPU-bound handler? |
| V2 allocation | `bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/allocate?kb=64&count=10' --users 8 --duration 20 --warmup 3` | Any difference under allocation pressure? |
| V3 blocking critical section | `bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/contend?holdMs=100' --users 16 --duration 20 --warmup 0` | `Thread.sleep` inside `synchronized`: contention and pinning. |
| V4 mixed (pinning experiment) | see below | Does a pinned workload hurt an unrelated one? |
| V5 thread view | `bash scripts/thread-dump.sh --json` during V3 | Virtual threads appear only in the JSON dump. |
| V6 pinning event | start with `--jfr .run/logs/cmp06.jfr`, run V3, stop, then `jfr print --events jdk.VirtualThreadPinned .run/logs/cmp06.jfr` (direct JDK command, not in the scripts; verify the event name and threshold on the Mac) | Confirms pinning from JFR. |

V4, mixed workload (run for both arms):

```bash
bash scripts/start.sh --heap 512m --lab
mkdir -p .run/results
bash scripts/load.sh --url 'http://127.0.0.1:20101/lab/contend?holdMs=100' --users 16 --duration 25 --warmup 0 > .run/results/cmp06-contend.txt 2>&1 &
sleep 3
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden+river&limit=20' --users 4 --duration 15 --warmup 2
wait
cat .run/results/cmp06-contend.txt
bash scripts/stop.sh
```

(Repeat with `--vthreads` added to the first command.) The foreground search is the measurement; the background contention is the stressor.

### 7.3 Equivalent requirement and workload

Identical code, URLs, user counts, heap, collector and data; the only difference is `spring.threads.virtual.enabled`. In both arms every request is still handled by one thread from start to finish, so business results are identical. The thread-per-request model, not the handler, is what changes.

### 7.4 Semantic differences

| Aspect | Platform threads | Virtual threads |
|---|---|---|
| Worker limit | `server.tomcat.threads.max` (200) | no fixed thread limit; the connection limit (`max-connections`, 8192) is the practical bound (UNVERIFIED for Boot 4) |
| Cost per thread | operating system thread, about 1 MiB stack reserved | small heap object, grows on demand |
| Blocking I/O | blocks the thread | unmounts the virtual thread (carrier freed) |
| `synchronized` holding while blocking (Java 21) | blocks the thread | pins the carrier; contended monitor entry also pins on Java 21 (UNVERIFIED) |
| CPU-bound work | unaffected | no benefit; carriers equal the CPU count (eight on this Mac) |
| Thread dump | `jcmd Thread.print` lists all | `Thread.print` omits virtual threads; use `Thread.dump_to_file -format=json` |
| Thread names in stacks | `http-nio-20101-exec-N` | `VirtualThread[#id]` on a ForkJoinPool carrier |
| `ThreadLocal` | per thread, pooled threads keep values | per virtual thread, many more instances |
| Downstream capacity | unchanged | unchanged: virtual threads do not add database or CPU capacity |

### 7.5 Expected observations (PREDICTED)

| ID | Prediction | Confidence |
|---|---|---|
| P-06-1 | V1: both arms return almost the same throughput and latency (CPU-bound, no blocking, fewer than 200 concurrent requests); any difference is within run-to-run noise. | MEDIUM |
| P-06-2 | V2: both arms behave alike; GC activity is the same (garbage is produced per request, not per thread). | MEDIUM |
| P-06-3 | V3: both arms are capped near 1 / 0.100 s = 10 requests per second whatever the user count; with 16 users the mean latency is about 16 / 10 = 1.6 s by Little's Law (ILLUSTRATIVE; below the default 5 s timeout). | HIGH |
| P-06-4 | V5: the platform arm shows many BLOCKED `http-nio` threads in the text dump; the virtual arm shows none in `Thread.print` and the JSON dump lists virtual threads. | MEDIUM |
| P-06-5 | V4 platform arm: search latency is close to its stand-alone value (the contended requests hold sleeping threads, not CPU). | MEDIUM |
| P-06-6 | V4 virtual arm: search latency may be higher than in the platform arm because pinned virtual threads occupy carriers (hypothesis H-VT-1); the size of the effect is not predicted. | LOW |
| P-06-7 | V6: pinning events are recorded for the virtual arm under V3. | LOW |

### 7.6 Results (blank)

| Variant | Arm | Users | Completed (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Errors | Timeouts | Status |
|---|---|---|---|---|---|---|---|---|---|
| V1 | platform | 8 |  |  |  |  |  |  | NOT EXECUTED |
| V1 | virtual | 8 |  |  |  |  |  |  | NOT EXECUTED |
| V1 | platform | 64 |  |  |  |  |  |  | NOT EXECUTED |
| V1 | virtual | 64 |  |  |  |  |  |  | NOT EXECUTED |
| V2 | platform | 8 |  |  |  |  |  |  | NOT EXECUTED |
| V2 | virtual | 8 |  |  |  |  |  |  | NOT EXECUTED |
| V3 | platform | 16 |  |  |  |  |  |  | NOT EXECUTED |
| V3 | virtual | 16 |  |  |  |  |  |  | NOT EXECUTED |
| V4 (search only) | platform | 4 |  |  |  |  |  |  | NOT EXECUTED |
| V4 (search only) | virtual | 4 |  |  |  |  |  |  | NOT EXECUTED |

Thread evidence (blank):

| Arm | `blocked_threads` (text dump) | Virtual threads listed in JSON dump | `jdk.VirtualThreadPinned` events | Status |
|---|---|---|---|---|
| platform |  |  |  | NOT EXECUTED |
| virtual |  |  |  | NOT EXECUTED |

### 7.7 Decision criteria

| Question | Virtual threads help when | Platform threads are fine when |
|---|---|---|
| Work per request | dominated by blocking I/O or waiting (database, remote calls) | CPU-bound or in-memory (BookNest) |
| Concurrency | thousands of in-flight requests | fewer than the pool size |
| Locking style | `ReentrantLock` and non-blocking structures, no blocking inside `synchronized` | any |
| Downstream limits | a bounded pool or admission control exists in front of the scarce resource | not applicable |
| Diagnostics | tooling understands virtual threads | existing tooling and runbooks matter |

### 7.8 Counterexamples

1. BookNest's own endpoints: in-memory and CPU-bound, so virtual threads add nothing and the platform arm is simpler.
2. Pinning: blocking while holding a monitor (the S01-05 critical section) occupies a carrier on Java 21; with more such requests than carriers the carrier pool can be exhausted and unrelated requests wait (hypothesis H-VT-1).
3. Downstream saturation: if every request needs one connection from a pool of ten, ten thousand virtual threads simply wait cheaply; throughput stays bounded by the pool (Week 02 demonstrates this with a database).
4. Thread-per-request diagnostics: dashboards and runbooks keyed on thread names or on `Thread.print` miss virtual threads.

### 7.9 Not demonstrated

Blocking I/O workloads, database pools, structured concurrency, `ReentrantLock` replacement of the monitor, and the effect of `jdk.virtualThread.parallelism` and `maxPoolSize` settings.

---

## 8. Summary matrix

| ID | Question | Default in the code | Evidence ID | Switch when | ADR |
|---|---|---|---|---|---|
| CMP-01 | key lookup | `HashMap`/`HashSet` for id and SKU; `ArrayList` for ordered iteration | S01-09 | lookups per build fall to one or two, or N is tiny | [ADR-009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md) |
| CMP-02 | collector | G1 | S01-03 | measured pause p99 exceeds the SLO with CPU headroom | [ADR-007](adr/ADR-007-g1-default-with-zgc-comparison.md) |
| CMP-03 | search algorithm | indexed | S01-04, S01-07 | external engine features needed, or update rate makes rebuild dominant | [ADR-005](adr/ADR-005-inverted-index-vs-linear-scan.md) |
| CMP-04 | cache retention | bounded LRU | S01-01 | hit ratio too low at the heap-safe bound, or several replicas | [ADR-006](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) |
| CMP-05 | diagnosis tool | JFR plus thread dumps and GC logs | S01-04, S01-05, S01-06 | flame graphs or wall-clock profiling needed | [ADR-008](adr/ADR-008-jfr-as-the-profiler.md) |
| CMP-06 | thread model | platform | none (composite) | blocking I/O with high concurrency, no pinning | [ADR-002](adr/ADR-002-spring-boot-4-spring-mvc.md) |

## 9. Threats to validity (apply to every table above)

| Threat | Effect | Mitigation |
|---|---|---|
| One passively cooled laptop; load generator, service and profiler share it | optimistic latency, drift downward in long runs | short runs, rest between runs, record order, read `generator_max_lag_ms` |
| Warm-up and JIT | first seconds unrepresentative | `--warmup`, discarded rounds |
| Hand-written timing harness (CMP-01) | indicative only | label INDICATIVE; JMH is the pending follow-up (ADR-009) |
| Coarse histogram in `GcWorkload` | factor-of-two resolution | read the GC logs for pause durations |
| Candidate `GcWorkload` live-set growth (CMP-02) | workload not stationary | check heap-after-GC trend; confirm or refute in 17 section 8 |
| Synthetic uniform data | no hot keys, small working set | state it; see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 14.4 |
| Boot 4, JDK 21 output formats unverified | scripts may print blanks | checks C-01, C-05, C-06, C-10 first |
| Percentiles exclude timeouts and connection errors | optimistic tails | read `timeouts` and `connection_errors` beside the percentiles |
| Single run | noise taken for effect | three runs, alternating order |

Local results inform; they cannot prove production behaviour (capacity model section 14).

## 10. Cross-references

[09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) section 12 (tuning experiments), [17-VERIFICATION.md](17-VERIFICATION.md) sections 4 and 8, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), and the foundation decision guidance in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).
