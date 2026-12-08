# 05 - Study Notes (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled or run. Every number is labelled PREDICTED
(derived from stated assumptions or from reading the code), ILLUSTRATIVE (a worked example), ESTIMATE or UNVERIFIED.
There are no measurements anywhere in this document.

These notes are for revision. They do not repeat the diagrams and component descriptions of
[03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of [04-CONCEPTS.md](04-CONCEPTS.md) or the method-by-method
tour of [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give you compact mental models, formulas you can recompute
by hand, worked examples taken from this code base, a production checklist, anti-patterns and a glossary.

Contents: 1 Mental models, 2 Formulas, 3 Worked examples, 4 Data-shape facts of the fixture, 5 Java 21 features used,
6 Production checklist, 7 Anti-patterns, 8 Failure-mode cheat sheet, 9 What this week does not teach, 10 Revision
summary, 11 Glossary.

---

## 1. Mental models

### 1.1 The snapshot is a photograph, the store is a picture frame

`CatalogSnapshot` never changes after its constructor returns. `CatalogStore` holds one volatile reference to the current
photograph. A reader grabs the reference once and looks at that photograph for as long as the request lasts. An import
builds a new photograph on a side table and swaps the frame's picture in one step. Consequences you can derive without
reading more code:

- A reader never needs a lock, because nothing it can see is ever mutated.
- A reader can see an old catalogue (the one that was current when it grabbed the reference), never a half-new one.
- The price of this is paid by the writer: every import rebuilds the entire index, cost O(total books), not O(imported
  books). Imports are rare and administrator-only, searches are frequent: the trade is deliberate
  ([ADR-004](adr/ADR-004-immutable-snapshot-copy-on-write.md)).
- Old photographs become garbage as soon as the last in-flight reader finishes; the garbage collector, not the program,
  frees them.

### 1.2 `volatile` is a publication mechanism, not a lock

Writing the reference with `volatile` creates a happens-before edge: everything the writer did to build the new snapshot
before the write is visible to any thread that later reads the reference and sees the new value. That is why the fields
of `CatalogSnapshot` can be plain `final` fields. Two supporting facts: final fields give additional safe-publication
guarantees, and the snapshot is built from copies (`List.copyOf`, fresh maps) so no builder structure escapes. What
`volatile` does not give you is atomicity of read-modify-write sequences: that is why `importCsv` is also `synchronized`
(two writers must not both start from the same base and then overwrite each other's result).

### 1.3 Cost is what an operation touches

Ask of every operation: how many elements does it touch, and how many objects does it allocate?

| Operation | Touches | Allocates | Order |
|---|---|---|---|
| Linear search, one query | every book, tokenises title and author of each | one token list per book per query | O(N x text length) |
| Indexed search, one query | the posting lists of the query tokens, then the m matches | result arrays and a sorted copy of the matches | O(a + b) per intersection step plus O(m log m) |
| Empty-query indexed search | every book (to apply the genre filter) and a sort of everything | a list of N and a sorted copy | O(N log N) |
| Recommendation miss | every book once (score and heap) | N small `Scored` records and one padding array | O(N log k), k at most 50 |
| Recommendation hit | one hash lookup under one lock | nothing but the response | O(1) |
| Book by id | one hash lookup | nothing | O(1) |
| Import | parses the body, then rebuilds the snapshot | whole new snapshot and index | O(body) plus O(total books) |

### 1.4 The cache key is the contract

`version|customerId|limit|session` says exactly what makes two recommendation answers interchangeable. Each component
has a reason: `version` makes a stale answer impossible after an import (the key simply changes); `customerId` and `limit`
change the answer; `session` changes nothing about the answer and exists only to be an unbounded, client-chosen value
that multiplies the number of keys. That is the whole leak: a cache is as bounded as the cardinality of its key space,
unless it enforces a bound itself. The bounded cache enforces the bound itself, so the key space no longer matters for
memory.

### 1.5 Closed loop versus open loop

- Closed model (`--users N`): N people, each sends the next request after the previous answer. A slow server makes the
  generator send fewer requests. The generator and the server slow down together, so the measured tail hides the stall
  (coordinated omission by construction).
- Open model (`--mode open --rate R`): requests arrive on a clock, whatever the server does. Latency is measured from the
  intended send time. A stall of one second shows up as latency in every request whose slot fell inside the stall.
- Neither model is "right": closed models a fixed population with think time zero, open models independent arrivals. A
  public search endpoint is closer to open; an internal batch client is closer to closed.

### 1.6 One tokenizer, one ordering, one paging rule

Two search engines can only be compared if they are answering the same question. The project forces that in code: the
tokenizer `Tokens` and the ordering/paging `SearchOrdering` are shared, so "identical results" is a structural property.
The tests then check the property anyway ([10-TESTING.md](10-TESTING.md)). Pattern to remember: when you replace an
algorithm, share the semantics-defining pieces and keep the old implementation as an oracle.

### 1.7 A flawed baseline must be isolated, labelled and unreachable by default

`LinearBookSearch` and `LeakyRecommendationCache` are correct-looking, deliberately inefficient or leaky, and reachable
only in lab mode. The correct implementations are the defaults. The flawed one is a teaching instrument, not a toggle.

### 1.8 Secure by default means the unconfigured state is the safe state

An empty `booknest.admin.token` means admin endpoints answer 503 to everybody. There is no "default password" and no
state in which a forgotten setting opens the door. The lab endpoints do not exist (no bean) unless asked for. Notice the
direction of failure: forgetting to configure produces a closed system, not an open one.

### 1.9 What a thread dump, a heap histogram and a flight recording each answer

| Tool | Question it answers | Weak at |
|---|---|---|
| Thread dump (`jcmd PID Thread.print`) | who is waiting for what right now (BLOCKED, WAITING, RUNNABLE) | trends, because it is one instant |
| Class histogram (`jcmd PID GC.class_histogram`) | which classes hold the heap now | who allocated them, when |
| Heap dump | exact object graph and dominators | cost: large, slow, sensitive |
| JFR execution samples | where CPU time goes over a period | idle waiting (not sampled as CPU) |
| JFR allocation samples | which code sites allocate | what is retained |
| GC log | pause times, heap before and after, collector decisions | application-level causes |

---

## 2. Formulas

All formulas below are used by the code or by the scenario assertions. "In code" gives the file.

### 2.1 Recommendation score (integers only)

```
score(book, favourite) = ratingTenths * 10
                       + (genre == favourite ? 150 : 0)
                       + max(0, year - 2000)
```

In code: `RecommendationService.score`. Ties: lower id wins. Range for the fixture: rating 20..50 gives 200..500, genre bonus
0 or 150, recency 0..24 (years run to 2024) so the score lies in 200..674. A favourite-genre bonus of 150 is worth 1.5
rating stars. Integers avoid floating-point comparison problems: two books either tie exactly or do not.

### 2.2 Search ordering and paging

```
order:  ratingTenths descending, then id ascending
from  = min(offset, total)
to    = min(total, from + limit)
page  = sorted[from, to)
```

In code: `SearchOrdering.page`. Offsets beyond the match count return an empty page and the correct total. The offset ceiling
is 10,000 and the limit ceiling 100 (`SearchQuery`).

### 2.3 Intersection of two ascending arrays (two-pointer merge)

```
i = 0; j = 0
while i < |a| and j < |b|:
    if a[i] == b[j]: emit, i++, j++
    else if a[i] < b[j]: i++
    else: j++
steps <= |a| + |b|
```

In code: `IndexedBookSearch.intersect`. Choosing the smallest list first keeps the running result small. Galloping or binary
search would win when one list is much shorter than the other (noted in the source Javadoc, not implemented).

### 2.4 Cache memory

```
cache_bytes  =  entries * (padding_bytes + per_entry_overhead)
bounded:        entries <= max_entries
leaky:          entries  = number of distinct (version, customer, limit, session) tuples seen
```

ILLUSTRATIVE with the defaults (`padding-bytes = 65536`, `max-entries = 500`):

- bounded ceiling: 500 x 65,536 = 32,768,000 bytes = 31.25 MiB of padding, plus roughly 200 bytes per entry for the key
  string, the record and the list of at most 50 references (ESTIMATE), so about 31.4 MiB PREDICTED.
- leaky after S01-01 (3,000 distinct sessions): 3,000 x 65,536 = 196,608,000 bytes = 187.5 MiB.
- predicted difference: about 156 MiB. The scenario asserts only 50 MiB or more, a deliberately loose threshold.

### 2.5 Little's Law

```
L = lambda * W        (L requests in the system, lambda completions per second, W seconds in system)
```

Valid for a stable system observed over a long interval. Used in S01-05: a single monitor held for 150 ms serves at most
1 / 0.150 = 6.67 requests per second whatever the number of callers. With 8 closed-loop callers all waiting,
W = L / lambda = 8 / 6.67 = 1.2 s per request (ILLUSTRATIVE; the 1.2 s is mostly waiting for the monitor). More threads
cannot raise lambda, they only raise W. See [11-PERFORMANCE.md](11-PERFORMANCE.md) and
[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

### 2.6 Open-model schedule

```
interval_ns   = 1_000_000_000 / rate          (integer division)
intended(n)   = t0 + n * interval_ns
latency       = completion_time - intended(n)
lag(n)        = dispatch_time - intended(n)   (generator_max_lag_ms reports the maximum)
```

In code: `LoadGenerator.runOpen`. When more than `max-inflight` requests are outstanding the arrival is dropped and counted
as an error; dropped arrivals (like timeouts and connection errors) have no latency sample, which is why `percentiles_optimistic=true` is printed when any of them occurred.

### 2.7 Percentile (nearest rank)

```
index = ceil(p / 100 * n) - 1     (0-based, clamped to 0..n-1)
```

ILLUSTRATIVE: n = 1,000 samples, p = 99: ceil(990) - 1 = 989, the 990th smallest. n = 250, p = 95: ceil(237.5) - 1 = 237,
the 238th smallest. Percentiles of different runs cannot be averaged; recompute from raw samples or compare runs
side by side.

### 2.8 GcWorkload latency histogram

```
bucket(op) = floor(log2(micros))            micros >= 1
reported upper bound = 2^(bucket + 1) microseconds
```

ILLUSTRATIVE: an operation that took 300 microseconds falls in bucket 8 (256 to 511) and is reported as "at most 512".
The p99 printed by `GcWorkload` is therefore a power-of-two upper bound, good for comparing orders of magnitude, not for
fine differences.

### 2.9 G1 region and humongous arithmetic (relevant to S01-08)

```
region size  = power of two, at least 1 MiB (heap / 2048 rounded to a power of two, UNVERIFIED for the JDK build)
humongous    = allocation of at least half a region
```

With `-Xmx64m` the region size is expected to be 1 MiB (ESTIMATE), so the humongous threshold is 512 KiB. The first version of
`OomDrill` allocated 1 MiB arrays: each is humongous, and an object of 1 MiB plus a 16-byte header does not fit one 1 MiB region
and occupies two contiguous regions, so about half of the footprint was padding, a 64 MiB heap (64 regions) could retain at most
about 31 such arrays, and the half-heap guard budget could itself raise `OutOfMemoryError`. That was fixed in the review round
(17 section 8 item 2; static, not executed): the drill now allocates 256 KiB blocks, below the 512 KiB threshold, so they are ordinary
objects, and the guard budget is a quarter of the max heap. Consequence for reading S01-08 output: "retained_mib" is still below the
heap size, because the young generation, survivor space and other live objects take part of it, and its exact value depends on
region layout and sizing (ESTIMATE; this is check C-12), which is why the scenario asserts the wide band 10 to 63 MiB. The humongous
rule remains worth knowing: a large array allocated by application code (for example a big import body) is handled differently
from the small blocks used here.

### 2.10 Complexity of the fixture queries

ESTIMATE, derived from the title templates (not counted by running code). The fixture has 4 title templates in blocks of
7 consecutive books, so the shapes repeat every 28 books:

| Template (i/7 mod 4) | Title shape | Contains "the" | Contains "of" |
|---|---|---|---|
| 0 | `The <adjective> <noun>` | yes | no |
| 1 | `<noun> of the <place>` | yes | yes |
| 2 | `A <adjective> <noun> in <place>` | no | no |
| 3 | `<adjective> <noun> and the <noun2>` | yes | no |

So the query `the` matches about 75 percent of the catalogue (about 7,500 of 10,000 books), the query `of the` about 25
percent (about 2,500), and a single noun such as `garden` roughly 7 to 9 percent (about 700 to 900). A query such as `the`
is therefore dominated by the O(m log m) sort of the matches, not by the index lookup, which is why the indexed engine
helps most for selective queries and least for common words and the empty query.

---

## 3. Worked examples

### 3.1 Computing book id 8 by hand (ILLUSTRATIVE, derived from `SyntheticData`)

Book index i = 7 (id 8):

| Field | Formula | Value |
|---|---|---|
| id | i + 1 | 8 |
| sku | `BN-%06d` of i + 1 | BN-000008 |
| template | (i / 7) mod 4 = 1 | `<noun> of the <place>` |
| noun | NOUNS[(i / 12) mod 15] = NOUNS[0] | Garden |
| place | PLACES[(i / 180) mod 7] = PLACES[0] | Winter |
| title | | Garden of the Winter |
| author | FIRST_NAMES[7 mod 10] + LAST_NAMES[(7 / 10) mod 10] | Hana Archer |
| genre | genres[7 mod 8] | COOKING |
| year | 1950 + (7 x 7) mod 75 | 1999 |
| priceMinor | 799 + (7 x 131) mod 4200 = 799 + 917 | 1716 |
| ratingTenths | 20 + (7 x 13) mod 31 = 20 + 29 | 49 |

Tokens of the searchable text `Garden of the Winter Hana Archer`: garden, of, the, winter, hana, archer. The query
`of the` therefore matches this book, as do all template-1 books.

### 3.2 Scoring two books for customer 1 (ILLUSTRATIVE)

Customer 1 is "Ada Archer" with favourite genre FICTION (`genres[(0 x 3) mod 8]`). Book id 1 ("The Silent Garden", FICTION,
1950, rating 20): 200 + 150 + 0 = 350. A hypothetical non-favourite book with rating 50 and year 2024: 500 + 0 + 24 = 524.
A favourite book needs rating 35 or more at year 2000 or earlier to tie a non-favourite 5.0 book of the same age
(350 + 150 = 500 = 500), and the tie then goes to the lower id.

### 3.3 Walking the CSV tokenizer on one record

Input line: `Q-1,"Hello, World","Doe, ""Jo""",FICTION,2000,1000,30`

| Position | Character(s) | State before | Action | Field being built |
|---|---|---|---|---|
| 0-2 | `Q-1` | unquoted | append | `Q-1` |
| 3 | `,` | unquoted | close field | field 1 = `Q-1` |
| 4 | `"` with empty field | unquoted | enter quotes | empty |
| 5-16 | `Hello, World` | quoted | append (the comma is data) | `Hello, World` |
| 17 | `"` followed by `,` | quoted | leave quotes | `Hello, World` |
| 18 | `,` | unquoted | close field | field 2 = `Hello, World` |
| 19 | `"` with empty field | unquoted | enter quotes | empty |
| 20-24 | `Doe, ` | quoted | append | `Doe, ` |
| 25-26 | `""` | quoted | doubled quote means literal quote | `Doe, "` |
| 27-28 | `Jo` | quoted | append | `Doe, "Jo` |
| 29-30 | `""` | quoted | literal quote | `Doe, "Jo"` |
| 31 | `"` followed by `,` | quoted | leave quotes | `Doe, "Jo"` |
| 32 | `,` | unquoted | close field | field 3 = `Doe, "Jo"` |
| rest | `FICTION,2000,1000,30` | unquoted | four plain fields | seven fields in total |

This is exactly the case asserted by `CsvImporterTest.honoursQuotedFieldsWithCommasAndDoubledQuotes`. The positions are
illustrative character counts, not output of the program.

### 3.4 Intersecting two posting lists

Posting lists are ascending positions into the book list. For `a = {1, 3, 5, 7}` and `b = {3, 4, 5, 8}`:

| Step | i | j | a[i] | b[j] | Action | Output so far |
|---|---|---|---|---|---|---|
| 1 | 0 | 0 | 1 | 3 | 1 < 3, i++ | empty |
| 2 | 1 | 0 | 3 | 3 | equal, emit | 3 |
| 3 | 2 | 1 | 5 | 4 | 5 > 4, j++ | 3 |
| 4 | 2 | 2 | 5 | 5 | equal, emit | 3, 5 |
| 5 | 3 | 3 | 7 | 8 | 7 < 8, i++ | 3, 5 |
| end | 4 | 3 | | | i past the end | 3, 5 |

Five comparisons for lists of four and four: at most |a| + |b| = 8.

### 3.5 LRU walk-through (capacity 3)

| Operation | Recency order (eldest first) | Size | Evictions |
|---|---|---|---|
| put a, put b, put c | a, b, c | 3 | 0 |
| get a | b, c, a | 3 | 0 |
| put d | size would be 4, eldest b removed: c, a, d | 3 | 1 |
| get b | miss | 3 | 1 |

This is `RecommendationCacheTest.aGetRefreshesRecency` in table form. `LinkedHashMap` with access order moves an entry to
the tail on every `get`, which is why even a read mutates the structure and why `get` is `synchronized`.

### 3.6 Cache keys for one customer

| Request | Key (catalogue version 1) | Effect |
|---|---|---|
| `customerId=7&limit=10&session=default` | `1\|7\|10\|default` | first call miss, later calls hit |
| `customerId=7&limit=10&session=s-1` | `1\|7\|10\|s-1` | separate entry, same answer |
| `customerId=7&limit=5&session=default` | `1\|7\|5\|default` | separate entry, different answer |
| after an import (version 2), first request | `2\|7\|10\|default` | miss, old entry stays until evicted (bounded) or forever (leaky) |

Observation: the old-version entries are never explicitly invalidated. In the bounded cache they age out through LRU; in
the leaky cache they accumulate. Version-in-key makes correctness trivial and wastes memory until eviction: a
trade-off to name in a design review.

### 3.7 Why the closed model hides a stall (ILLUSTRATIVE numbers)

Server answers in 5 ms, then freezes for 1 s once during a 10 s run.

| Model | Requests sent in 10 s | Requests that experience the freeze | What p99 shows |
|---|---|---|---|
| Closed, 4 users | about 8,000 (4 users / 5 ms) minus the lost second | 4 (one per user) | normal, about 5 ms plus noise |
| Open, 50 per second | 500 | the 50 whose slot fell inside the freeze (10 percent) | latencies spread from near 0 to about 1 s, p95 roughly 0.5 s, p99 roughly 0.9 s |

The same server, the same freeze, two very different tails. This is the reason `LoadGenerator` offers both models and
measures latency from the intended send time in open mode.

### 3.8 Little's Law for the contention scenario (ILLUSTRATIVE)

`/lab/contend?holdMs=150` with 8 callers: service rate 6.67 per second, mean latency 8 / 6.67 = 1.2 s. If the load is
raised to 16 callers with the same critical section, mean latency becomes about 2.4 s and throughput stays at 6.67 per
second. Shortening the hold time to 50 ms raises the ceiling to 20 per second and gives a mean latency of 8 / 20 = 0.4 s
for the same 8 callers.

### 3.9 Reading a heap-after-GC number

`heap_used_mib` in `scripts/lib.sh` forces a collection (`jcmd PID GC.run`) and then reads `jvm.memory.used` for the heap.
A number taken without a forced collection includes garbage that has not been collected yet and tells you almost nothing
about leaks. After a forced collection, the figure approximates the live set. S01-01 compares live sets, not heap sizes.

---

## 4. Data-shape facts of the fixture

| Fact | Value | Where it comes from |
|---|---|---|
| Books | 10,000, ids 1..10,000 dense, SKU `BN-000001` to `BN-010000` | `SyntheticData.books` |
| Customers | 100, ids 1..100, favourite genre cycles through all 8 genres | `SyntheticData.customers` |
| Genres | 8: FICTION, SCIENCE, HISTORY, TECHNOLOGY, FANTASY, MYSTERY, BIOGRAPHY, COOKING | `Genre` |
| Year | 1950 to 2024 | `1950 + (i*7) mod 75` |
| Price | 799 to 4998 minor units (7.99 to 49.98 simulated) | `799 + (i*131) mod 4200` |
| Rating | 20 to 50 tenths (2.0 to 5.0) | `20 + (i*13) mod 31` |
| Authors | 10 first names x 10 last names, 100 distinct authors | name tables |
| Import SKU rule | `[A-Za-z0-9-]{1,32}` | `CsvImporter` |
| Import year, price, rating | 1450..2100, 0..1,000,000, 10..50 | `CsvImporter.validate` |
| Rows per import | at most 50,000 | `CsvImporter.MAX_ROWS` |
| Body per import | at most 5 MiB = 5,242,880 bytes | `AdminController.MAX_BODY_BYTES` |
| Catalogue ceiling | 200,000 books | `CatalogStore.MAX_BOOKS` |
| Page size, offset | 1..100, 0..10,000 | `SearchQuery` |
| Recommendation limit | 1..50, default 10 | `RecommendationController`, `RecommendationService` |
| Session label | `[A-Za-z0-9_-]{1,64}` | `RecommendationController` |

Money is integer minor units and rating integer tenths: no `double` or `BigDecimal` appears in the domain, so scores and
comparisons are exact. All monetary amounts are simulated.

---

## 5. Java 21 features used (and where)

| Feature | Where | Note |
|---|---|---|
| Records | `Book`, `Customer`, `ImportReport`, `ApiError`, `SearchQuery`, `SearchResult`, `CacheStats`, `CachedRecommendation`, `Recommendation`, `CsvImporter.Outcome`, `BooksResponse`, `Scored` | value semantics and `equals` for free; tests compare lists of records |
| Compact record constructor | `SearchQuery` | validation and normalisation of `text` in one place |
| Switch expressions | `SyntheticData.title`, `SearchEngines.byName`, `CacheConfig` | `yield` inside a block arm in `CacheConfig` |
| Pattern matching for `instanceof` | `ApiExceptionHandler.handleExceptionInternal` | `statusCode instanceof HttpStatus status` |
| `List.copyOf`, `Map.copyOf` | `CatalogSnapshot`, `CatalogStore`, `SearchOrdering` | immutable copies; `copyOf` rejects nulls |
| `ExecutorService` as `AutoCloseable` | `LoadGenerator.runOpen` | try-with-resources waits for tasks (Java 19+) |
| Virtual threads | `Executors.newVirtualThreadPerTaskExecutor()` in the open model, `spring.threads.virtual.enabled` for the server | the server switch is a property, the load generator always uses them in open mode |
| `InputStream.readNBytes(int)` | `AdminController` | bounded read, one byte beyond the limit detects oversize |
| `HttpClient` | tests and `LoadGenerator` | no external HTTP library |
| Generational ZGC | `-XX:+UseZGC -XX:+ZGenerational` in `start.sh` and `gc-compare.sh` | Java 21 flags; behaviour changes in later JDKs (see section 6) |

Not used on purpose: streams in hot paths (plain loops make the cost visible in profiles), `Optional` fields, reflection,
JSON libraries in the tests (substring assertions), any database or ORM.

---

## 6. Production checklist (what you would do beyond the lab)

The right-hand column states honestly whether BookNest demonstrates the item.

| Area | Check | In BookNest |
|---|---|---|
| Memory | every cache bounded by count and by bytes | count only (`max-entries`); bytes are an approximation through padding |
| Memory | heap-after-GC trend alerted | measured in S01-01 by script, no alerting |
| Memory | `-XX:+HeapDumpOnOutOfMemoryError` to a protected path | demonstrated in S01-08 under `.run/oom-drill` |
| Memory | `-XX:+ExitOnOutOfMemoryError` so an orchestrator restarts a broken process | named in S01-08 comments, not used |
| Memory | request body size capped | 5 MiB cap, 413 |
| Memory | catalogue size capped | 200,000 books, 50,000 rows per import |
| GC | collector chosen from measurement on production-like heap | comparison harness only, no winner asserted |
| GC | GC logging always on | on in scenarios that pass `--gc-log`, off by default |
| GC | flags in version control, retested after JDK upgrades | script constants; ZGC flag set is Java 21 specific |
| CPU | profile before tuning | JFR, S01-04 and S01-06 |
| CPU | fix the algorithm before scaling out | linear vs indexed |
| Concurrency | shared mutable state inventoried and minimal | one volatile reference, three monitors (see 06 section 9) |
| Concurrency | no blocking calls inside `synchronized` | violated on purpose in `/lab/contend`, never in production paths |
| Concurrency | bounded thread pools and queues | Tomcat limits written down in `application.properties` |
| API | one error body shape, no stack traces | `ApiError`, `ApiExceptionHandler` |
| API | input validated at the edge, all numeric ranges explicit | controllers and `SearchQuery` |
| API | idempotent administrative import | duplicate SKUs rejected |
| Security | admin disabled until a token exists | 503 default |
| Security | constant-time token comparison | `MessageDigest.isEqual` |
| Security | token never on a command line | `curl -K -` through standard input |
| Security | debug endpoints not exposed | actuator exposes `health` and `metrics` only |
| Security | lab functionality absent unless enabled | `@ConditionalOnProperty` |
| Security | loopback binding | `server.address=127.0.0.1` |
| Security | authentication through an identity provider, TLS, rate limiting | not demonstrated: out of scope ([12-SECURITY.md](12-SECURITY.md)) |
| Operations | health and readiness probes | `/actuator/health` only; no readiness group tuning |
| Operations | metrics scraped and graphed | metric endpoint exists; no scraper in Week 01 |
| Operations | graceful shutdown | default Spring Boot behaviour, `stop.sh` sends SIGTERM first |
| Operations | secrets management | per-run random token in a mode 600 file; local mode only |
| Data | persistence, backup, migration | none: in-memory by design ([ADR-003](adr/ADR-003-in-memory-catalogue-no-database.md)) |
| Testing | negative tests for every boundary | yes for HTTP, CSV and cache; not for the lab tools |
| Testing | tests independent of ambient environment | through `scripts/test.sh` yes (it unsets every `BOOKNEST_*` variable first); a direct Maven or IDE run is not protected: see 06 section 15, O-09 |

JDK-version caveat for GC flags: `-XX:+ZGenerational` selects generational ZGC on Java 21. In newer JDKs generational mode
became the default and the flag was later removed, so scripts that hard-code it need review at every JDK upgrade
(UNVERIFIED for versions beyond 21; check C-04).

---

## 7. Anti-patterns

| Anti-pattern | Symptom | Where this project shows it | The fix shown |
|---|---|---|---|
| Unbounded cache keyed by client input | heap grows without bound, GC time rises, eventual OutOfMemoryError | `LeakyRecommendationCache` with `session` in the key | `BoundedRecommendationCache` with a hard maximum |
| Re-deriving data on every request | CPU-bound, throughput collapses | `LinearBookSearch` re-tokenises 10,000 books per query | inverted index built once per snapshot |
| Sleeping or doing I/O inside `synchronized` | threads BLOCKED, low CPU, high latency | `/lab/contend` | shorten the critical section, finer-grained locking |
| Fixing the collector before the allocation site | endless flag tuning | `/lab/allocate` and S01-02 | allocate less, then measure |
| Choosing a collector from folklore | wrong trade between pause and throughput | S01-03 | measure on your workload |
| Closed-loop load test only | tail latency looks healthy during a stall | closed mode of `LoadGenerator` | open model with intended-time latency |
| Percentiles from completed requests only | optimistic tails when requests time out or are dropped | `percentiles_optimistic` flag (printed for drops, timeouts and connection errors; FIXED in the review round), see 06 section 15, O-06 | report drops and timeouts beside percentiles |
| Averaging percentiles across runs | meaningless number | n/a | keep raw samples or report per run |
| Micro-benchmark without warm-up, checksum or repetition | numbers dominated by JIT and dead-code elimination | `LookupBenchmark` mitigates, still labelled indicative | JMH ([ADR-009](adr/ADR-009-hand-written-timing-harness-vs-jmh.md)) |
| Trusting `Content-Type` and body size without checks | memory exhaustion, wrong parser | `AdminController` checks both, and decodes the body as strict UTF-8 | 415, 413 and 400 `invalid_csv` |
| Verbose error bodies | stack traces and class names leak | `ApiExceptionHandler` | generic body, details in the server log |
| Default credentials | open admin interface | none: admin disabled by default | per-run random token |
| Exposing every actuator endpoint | `env`, `heapdump` and `threaddump` leak secrets | not done | expose `health` and `metrics` only |
| Treating a heap dump or JFR file as harmless | token and data in files shared by email | warnings in `start.sh` and S01-06 | treat as secrets, delete after use |
| Mutating shared objects that readers use | torn reads, rare corruption | avoided by immutable snapshots | copy-on-write |
| Compound check-then-act on a concurrent structure | duplicate work or lost update | cache get-then-compute-then-put can compute twice | accepted here (benign), stampede protection is a later-week topic |
| Version in the key without eviction policy | stale generations pile up | leaky cache after imports | LRU bound |
| Tests depending on random data or sleeps | flaky tests | avoided: deterministic fixture, barriers in the concurrency test | keep determinism |
| Benchmarking on a laptop and quoting it as production capacity | wrong capacity plans | all results labelled indicative | [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |

---

## 8. Failure-mode cheat sheet

| Symptom | First hypothesis | First command (working directory `week-01`) | Distinguishing evidence |
|---|---|---|---|
| Latency up, CPU low, throughput flat as callers grow | lock contention | `bash scripts/thread-dump.sh` | many BLOCKED threads "waiting to lock" one monitor |
| Latency up, CPU one core saturated per request | algorithmic hotspot | start with `--jfr`, then `bash scripts/jfr-hotspots.sh FILE.jfr cpu` | top frames in `LinearBookSearch` / `Tokens` |
| Latency spikes at regular intervals, heap sawtooth | allocation pressure | start with `--gc-log`, inspect pauses | young collections frequent, heap after GC flat |
| Heap after GC rising over hours | leak | `/cache/stats` and `jcmd PID GC.class_histogram` | `byte[]` and `CachedRecommendation` counts rising with cache size |
| Admin calls return 503 | token not configured | check the process was started by `scripts/start.sh` | `.run/admin-token` exists, environment of the JVM has the variable |
| Admin calls return 401 | wrong or missing header | compare with the token file through `curl -K -` | header name is `X-Admin-Token` |
| Lab endpoints return 404 | lab mode not enabled | restart with `--lab` | `/books?engine=linear` returns 400 without lab mode |
| Process dies with OutOfMemoryError | heap too small or leak | heap dump or GC log | live set after full GC close to `-Xmx` |

---

## 9. What this week does not teach

Marked so the omissions are visible rather than accidental. Each is covered, if at all, by a later week or document.

- Databases, transactions, isolation, indexes in a relational sense (Week 02 onwards). Here the "index" is an in-memory
  inverted index and there is no durability.
- Distributed systems: no replication, no network partitions, no consensus. One process, one machine.
- Real authentication and authorisation: a shared secret header for one admin role only ([12-SECURITY.md](12-SECURITY.md)).
- Cache stampede protection, TTLs, per-entry byte sizing and distributed caches (later weeks).
- Native memory, direct buffers and off-heap analysis: `jcmd` native memory tracking is not used.
- Production-grade benchmarking (JMH): the hand-written harness is indicative only.
- Container limits and cgroup-aware heap sizing ([ADR-013](adr/ADR-013-no-containers-in-week-01.md)).
- Virtual-thread pinning in detail: one property switch is provided; the interplay with `synchronized` is discussed in
  [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md) section 9.7 and not measured.

---

## 10. Revision summary

1. A snapshot is immutable; one volatile reference publishes it; readers take no lock.
2. Writers are serialised by `synchronized`; they build the whole next snapshot off to the side.
3. Import cost is O(total books) because the index is rebuilt; reads stay O(1) to O(matches).
4. One tokenizer and one ordering rule make the two search engines equivalent by construction.
5. Indexed search intersects sorted posting lists, smallest first, then sorts the m matches.
6. The linear engine is a deliberate CPU hotspot, reachable only in lab mode.
7. Recommendation score is integers: rating x 10, plus 150 for the favourite genre, plus years after 2000.
8. A top-k heap gives O(N log k) selection without sorting the catalogue.
9. The cache key contains version, customer, limit and session; the session is the leak trigger.
10. The bounded cache is an access-ordered `LinkedHashMap` under one lock; reads mutate it, so reads lock too.
11. The leaky cache is the same interface with no bound; it needs lab mode to start.
12. Padding makes a leak visible after a modest number of requests.
13. Admin is disabled (503) without a token, 401 on a wrong token, 415 unless the media type is exactly `text/csv` (parameters allowed), 413 above 5 MiB, 400 for bad CSV or a body that is not valid UTF-8.
14. The token is generated per run into a mode 600 file and given to curl through standard input, never an argument.
15. JFR files and heap dumps can contain the process environment, including the token: delete them after use.
16. Closed-loop tests hide stalls; open-loop tests with intended-time latency expose them.
17. Dropped arrivals and timeouts have no latency sample: percentiles are then optimistic.
18. Thread dump shows who waits, histogram shows what holds memory, JFR shows where time or allocation goes.
19. A G1 object of at least half a region is humongous; `OomDrill` uses 256 KiB blocks precisely to stay below that threshold, and its guard budget is a quarter of the heap.
20. All results in this repository are PREDICTED until you run them and fill the blank tables.

---

## 11. Glossary

| Term | Meaning in this project |
|---|---|
| Access order | `LinkedHashMap` mode in which every `get` moves the entry to the most-recently-used end |
| Acceptance criterion | A checkable statement of behaviour; traced in [01-REQUIREMENTS.md](01-REQUIREMENTS.md) |
| Admin token | Per-run random secret, generated by `scripts/start.sh`, stored in `.run/admin-token`, sent as `X-Admin-Token` |
| Allocation rate | Bytes allocated per second; the main driver of young-collection frequency |
| Bounded cache | `BoundedRecommendationCache`: LRU with a hard entry maximum |
| Closed model | Load model with a fixed number of users who wait for each answer |
| Coordinated omission | Under-reporting of latency because the load generator slows down together with the server |
| Copy-on-write | Update strategy that builds a new immutable structure instead of mutating the shared one |
| Dominator | In a heap dump, the object that keeps another object reachable; used to find the retaining root |
| Eviction | Removal of a cache entry to honour the bound; counted in `CacheStats.evictions` |
| Generational ZGC | ZGC with young and old generations; enabled by `-XX:+ZGenerational` on Java 21 |
| G1 | Garbage-First collector, the JVM default; region based |
| Happens-before | Java Memory Model ordering guarantee between two actions |
| Heap histogram | Per-class instance and byte counts: `jcmd PID GC.class_histogram` |
| Humongous object | G1 allocation of at least half a region, placed in dedicated contiguous regions |
| Indexed engine | `IndexedBookSearch`: inverted index with sorted posting lists |
| Intended send time | Scheduled time of an open-model request; latency is measured from it |
| JFR | Java Flight Recorder, the JDK's low-overhead event recorder |
| Lab mode | `booknest.lab.enabled=true`: enables `/lab/*`, the `engine=` override and the leaky cache |
| Leaky cache | `LeakyRecommendationCache`: unbounded flawed baseline |
| Linear engine | `LinearBookSearch`: scans and re-tokenises every book per query |
| Little's Law | L = lambda x W for a stable system |
| Live set | Objects still reachable after a collection |
| LRU | Least recently used: the eviction rule of the bounded cache |
| Loopback | The 127.0.0.1 interface; the only address the server and the load generator use |
| Monitor | The lock behind `synchronized`; a thread waiting for one is BLOCKED |
| Open model | Load model with arrivals on a clock independent of responses |
| Padding | Byte array in each cache entry (`padding-bytes`) giving it a realistic size |
| Percentile | Value below which a given percentage of samples fall; nearest-rank in `LoadGenerator` |
| Pinning | A virtual thread that cannot unmount from its carrier, for example while blocked inside `synchronized` on Java 21 |
| Posting list | Ascending array of the book positions that contain one token |
| Relaxed binding | Spring rule mapping `BOOKNEST_ADMIN_TOKEN` to `booknest.admin.token` |
| Safe publication | Making an object visible to other threads such that they see it fully constructed |
| Session label | Client-chosen string in the recommendation request; part of the cache key |
| Snapshot | `CatalogSnapshot`: immutable books, id map, SKU set and inverted index at one version |
| Surefire | Maven plugin that runs the unit and integration tests |
| Thread dump | List of all threads with states and stacks: `jcmd PID Thread.print` |
| Tokenizer | `Tokens.of`: maximal ASCII letter or digit runs, lower-cased |
| Top-k heap | Bounded priority queue holding the k best candidates seen so far |
| Version | Monotone catalogue counter; increases only when an import accepts at least one row |
| Virtual thread | Java 21 lightweight thread scheduled by the JVM; enabled for the server with `--vthreads` |
| Warm-up | Initial period or round whose results are discarded so JIT and caches settle |
| ZGC | Low-pause concurrent collector; compared with G1 in S01-03 |

Cross-references: [04-CONCEPTS.md](04-CONCEPTS.md) for the theory behind each term, [09-SCENARIOS.md](09-SCENARIOS.md) for the
scenarios, [13-QUESTIONS.md](13-QUESTIONS.md) for interview practice, [../README.md](../README.md) for the quick start.
