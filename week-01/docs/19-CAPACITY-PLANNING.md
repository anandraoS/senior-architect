# 19 - Capacity planning (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Nothing was measured. Every number is ASSUMPTION (an input chosen and to be defended), ILLUSTRATIVE (arithmetic from stated assumptions), ESTIMATE (reasoned from object layouts or typical behaviour) or PREDICTED. All monetary amounts are fictional unit prices invented for this exercise and are not a quote from any provider. Measurement tables are blank; a blank row means NOT EXECUTED.

Week 01 is a single-node laboratory, so this document does two jobs: it applies the reusable model in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) to a single JVM serving an in-memory catalogue, and it states which parts of the model do not apply yet. The full million-user model (stress cases, sharding, queues, hot SKU) lives in Week 15 (`../../week-15/` when generated; the model itself is the root file above). Working directory for commands: `week-01`.

Related: [11-PERFORMANCE.md](11-PERFORMANCE.md) (load method, tuning experiments in section 12), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (the measurements that replace the assumptions below), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [adr/README.md](adr/README.md).

## 1. Applicability of the capacity model

| Capacity model section | Topic | Applies to Week 01? | How |
|---|---|---|---|
| 2 Vocabulary, closed versus open | registered users, sessions, in-flight requests, think time | Yes | sections 2 and 5 of this file; `scripts/load.sh` offers both models |
| 3 Little's Law | L = lambda x W, pool bound, two bounds | Yes | section 5; thread-pool bound for Tomcat |
| 3.5 Overload and retries | why the law fails under overload | Partly | section 12 (no retries exist in Week 01) |
| 4 Connection budget | database connections across replicas | No database yet | section 6.3 shows the formula for the evolution stages only |
| 5 Cache hit ratio, read/write mix | hit ratio, outage multiplier | Yes | recommendation cache, section 6.2 |
| 6 Conversion, fan-out, write amplification | checkout writes | No | no checkout in BookNest |
| 7 Stress cases (million sessions, billion per minute) | theoretical stress | No | Week 15 |
| 8 CPU and cores | cores = demand / target utilisation | Yes | section 6.1 with ASSUMED CPU per request and a measurement method |
| 9.1 Bandwidth, 9.2 Storage | network, storage | Yes (small) | sections 6.4 and 6.5 |
| 9.3 Replicas, 9.4 shards | replica and shard counts | Partly | replicas only, section 8 |
| 10 Queue growth and drain | backlog, drain time | Partly | section 12 for the connection backlog |
| 11 Sensitivity | one-at-a-time analysis | Yes | section 11 |
| 12 SLO and error budget | SLIs, budgets, burn rate | Yes | section 3 |
| 13 Graceful degradation | shed order | Conceptual | section 12 (no shedding implemented) |
| 14 Why laptop numbers diverge | validity limits | Yes | section 13.3 |
| 15 Blank results templates | run header, results, assumption register | Yes | section 13 |

## 2. Traffic model

### 2.1 Business assumptions (ASSUMPTION, fictional)

BookNest is imagined as a small online bookstore. The fixture holds 100 customers and 10,000 books; the stages below imagine growth beyond the fixture so the sizing method can be practised. Replace every value with data when it exists.

| ID | Assumption | Value |
|---|---|---|
| A1 | Active sessions at peak, stage 1 | 2,000 |
| A2 | Active sessions at peak, stage 2 | 10,000 |
| A3 | Active sessions at peak, stage 3 | 50,000 |
| A4 | Think time between requests of one session | 15 s |
| A5 | Request mix | search 60 percent, book detail 25 percent, recommendations 15 percent |
| A6 | Administrator imports | at most 1 per day, one file of up to 50,000 rows |
| A7 | Burst | 3x the stage rate for 60 s |
| A8 | Average response times (service W) | 5 ms normal, 50 ms degraded |
| A9 | Catalogue | 10,000 books now; growth of 1,000 books per month |

### 2.2 Request rates (ILLUSTRATIVE: lambda = N / Z)

| Stage | Sessions N | lambda (req/s) | Search | Detail | Recommendations | Burst lambda (3x) | Requests in a 60 s burst |
|---|---|---|---|---|---|---|---|
| Lab (4 closed users, S01-04) | not applicable | set by the generator | | | | | |
| 1 launch | 2,000 | 133.3 | 80.0 | 33.3 | 20.0 | 400 | 24,000 |
| 2 growth | 10,000 | 666.7 | 400.0 | 166.7 | 100.0 | 2,000 | 120,000 |
| 3 peak season | 50,000 | 3,333.3 | 2,000.0 | 833.3 | 500.0 | 10,000 | 600,000 |

Vocabulary (capacity model section 2.1): registered customers are not sessions, sessions are not in-flight requests. With 2,000 sessions the system sees 133 requests per second, and with a 5 ms service time only L = 133.3 x 0.005 = 0.67 requests are in flight on average.

### 2.3 Read/write ratio

| Operation | Rate | Kind |
|---|---|---|
| Search, detail, recommendations | 133.3 to 3,333.3 req/s at the stages | reads of the immutable snapshot (lock-free) |
| Recommendation cache put | recommendation rate x (1 - hit ratio), for example 20 x 0.75 = 15 puts/s at stage 1 | write to one synchronized map |
| Catalogue import | at most 1 per day | write: O(N) snapshot rebuild |

At stage 1, one peak hour carries 133.3 x 3,600 = 480,000 requests per import, so the catalogue is read-dominated by more than five orders of magnitude, and the catalogue write path is not a capacity concern; its cost is a short allocation burst (section 6.2).

## 3. Service level objectives (ILLUSTRATIVE; method from capacity model section 12)

The laboratory itself has no SLO. The objectives below show the method for a hypothetical production deployment.

| Journey | SLI | SLO (30 days) |
|---|---|---|
| Search | fraction of search requests answered under 100 ms with a non-5xx status | 99 percent under 100 ms; 99.9 percent non-5xx |
| Recommendations | fraction answered under 150 ms | 99 percent |
| Admin import | fraction of imports of up to 50,000 rows finished within 5 s with a valid report | 99 percent |
| Availability (single node) | fraction of one-minute windows in which `/actuator/health` answers UP | 99.5 percent |
| Availability (two or more replicas, stage 2 and later) | same | 99.9 percent |

Error budgets (30 days = 43,200 minutes): 99.5 percent leaves 0.5 percent, 216 minutes; 99.9 percent leaves 43.2 minutes. Burn rate 14.4 on the 99.5 percent objective is an error rate of 14.4 x 0.5 percent = 7.2 percent, which exhausts the monthly budget in 30 / 14.4 = 2.08 days. A controlled 4xx (for example a rejected import row) is a correct result, not an error.

## 4. Peak and burst assumptions

| Item | Value | Basis |
|---|---|---|
| Peak-hour stage rates | section 2.2 | ASSUMPTION |
| Burst factor and duration | 3x for 60 s | ASSUMPTION; sensitivity in section 11 |
| Cold start | catalogue index built at start, cache empty | recommendation hit ratio is zero until reuse accumulates (capacity model section 5.5) |
| Import during peak | allowed, at most 1 per day | schedule outside peak: it allocates a second index (section 6.2) |
| Retry traffic | none in Week 01 | the load generator does not retry; real clients will (capacity model section 3.5) |

## 5. Concurrency (Little's Law applied to one JVM)

L = lambda x W (capacity model section 3). The service holds a thread for the whole time of a request: handlers are CPU and allocation bound with no blocking I/O, so hold time equals response time.

### 5.1 In-flight requests (ILLUSTRATIVE, W = 5 ms normal and 50 ms degraded)

| Stage | lambda | L at 5 ms | Burst lambda | L at 5 ms | L at 50 ms (degraded) |
|---|---|---|---|---|---|
| 1 | 133.3 | 0.67 | 400 | 2.0 | 20 |
| 2 | 666.7 | 3.3 | 2,000 | 10 | 100 |
| 3 | 3,333.3 | 16.7 | 10,000 | 50 | 500 |

At stage 3 under a burst and degraded latency, 500 requests would be in flight, more than the 200 worker threads of `server.tomcat.threads.max`; the excess waits for a worker.

### 5.2 Thread pool bound (the analogue of the pool-size table in the capacity model)

Upper bound on throughput = threads / hold time = 200 / W.

| Hold time W | Bound (req/s) |
|---|---|
| 5 ms | 40,000 |
| 20 ms | 10,000 |
| 50 ms | 4,000 |
| 200 ms | 1,000 |
| 150 ms (S01-05 `/lab/contend?holdMs=150`, one monitor) | 1 / 0.150 = 6.7, whatever the thread count |

The last row shows that a single critical section, not the pool, can be the bound: the effective concurrency is 1.

### 5.3 The two bounds (capacity model section 3.4)

Throughput is limited by the smaller of the thread bound and the CPU bound. With 6 usable cores (ASSUMPTION: 8 cores of the Apple M1 less the load generator and operating system) and the blended CPU per request of section 6.1:

| Engine | Blended CPU per request | CPU bound = 6 / CPU | Thread bound at W = 5 ms | Effective bound |
|---|---|---|---|---|
| Indexed | 0.386 ms | 15,534 req/s | 40,000 | CPU, about 15,500 |
| Linear (lab baseline) | 2.546 ms | 2,356 req/s | 40,000 | CPU, about 2,400 |

`scripts/load.sh` accepts at most 2,000 requests per second in open mode, so one laptop cannot drive the indexed engine to saturation in open mode; use the closed model with up to 64 users, and remember the generator competes for the same cores.

## 6. Resource budgets

### 6.1 CPU

Formulas (capacity model section 8): cores = lambda x cpu_seconds_per_request; cores to provision = demand / target utilisation (60 percent, ASSUMPTION).

Assumed CPU time per request (ASSUMPTION; replace with the measurement of section 13.2):

| Path | CPU time | Basis |
|---|---|---|
| Search, indexed engine | 0.40 ms | posting-list intersection, ordering of m matches, JSON of up to 20 books, Spring MVC and Tomcat overhead |
| Search, linear engine | 4.00 ms | full catalogue re-tokenisation (about 10 times the indexed cost; the lower end of the PREDICTED ratio in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) P-03-3) |
| Book detail | 0.15 ms | hash lookup plus framework |
| Recommendation, cache hit | 0.20 ms | one monitor acquisition plus framework |
| Recommendation, cache miss | 0.90 ms | top-N pass over 10,000 books, allocating a 64 KiB padding array |

Blended CPU per request with the 60/25/15 mix and a recommendation hit ratio h = 0.25 (section 6.2): recommendation = 0.25 x 0.20 + 0.75 x 0.90 = 0.725 ms. Indexed total = 0.6 x 0.40 + 0.25 x 0.15 + 0.15 x 0.725 = 0.24 + 0.0375 + 0.10875 = 0.38625 ms. Linear total = 0.6 x 4.00 + 0.0375 + 0.10875 = 2.54625 ms.

Core demand and provisioning (ILLUSTRATIVE):

| Stage | lambda | Indexed demand (cores) | at 60 percent | Linear demand | at 60 percent |
|---|---|---|---|---|---|
| 1 | 133.3 | 0.05 | 0.09 | 0.34 | 0.57 |
| 1 burst | 400 | 0.15 | 0.26 | 1.02 | 1.70 |
| 2 | 666.7 | 0.26 | 0.43 | 1.70 | 2.83 |
| 2 burst | 2,000 | 0.77 | 1.29 | 5.09 | 8.49 |
| 3 | 3,333.3 | 1.29 | 2.15, so 3 cores | 8.49 | 14.14, so 15 cores |
| 3 burst | 10,000 | 3.86 | 6.44, so 7 cores | 25.46 | 42.43, so 43 cores |

Reading: the indexed engine needs about one seventh of the linear engine's cores at stage 3 (14.14 / 2.15 = 6.6, ILLUSTRATIVE). At stage 3 the linear engine would need more than the eight cores of the laptop (8.49 against 6 usable), so it saturates. These are not forecasts; they show which assumption (CPU per search request) dominates.

Hit-ratio sensitivity of the blended cost (recommendation cost = h x 0.20 + (1 - h) x 0.90):

| h | Recommendation CPU | Indexed blended | Stage 3 cores |
|---|---|---|---|
| 0.01 | 0.893 ms | 0.4115 ms | 1.37 |
| 0.25 | 0.725 ms | 0.3863 ms | 1.29 |
| 0.90 | 0.270 ms | 0.3180 ms | 1.06 |

Search dominates (60 percent of requests at 0.40 ms), so the cache matters less for CPU than the search algorithm; it matters more for allocation (section 6.2).

### 6.2 Memory (heap 512 MiB, G1; all ESTIMATE)

Object-layout reasoning (compressed references): `Book` record about 48 bytes; its strings (SKU, title, author) about 180 bytes; list slot, id-map entry and SKU-set entry about 100 bytes; index postings a few hundred kilobytes for the synthetic vocabulary. That gives about 360 bytes per book plus the index, so about 4 MiB for 10,000 books. Measure with `jcmd "$(cat .run/booknest.pid)" GC.class_histogram` before and after an import.

| Component | Size (ESTIMATE) | Notes |
|---|---|---|
| Catalogue snapshot, 10,000 books | about 4 MiB | `CatalogSnapshot`: list, id map, SKU set, inverted index |
| Catalogue snapshot at the ceiling, 200,000 books | about 80 MiB | `CatalogStore.MAX_BOOKS` |
| Transient during an import | a second set of derived structures (Book objects are shared): about 4 MiB at 10,000 books, about 80 MiB at 200,000; plus parsing a 5 MiB body: body bytes 5 MiB, text 5 MiB, 50,000 rows x 7 fields x about 56 bytes about 20 MiB | peak about 30 MiB for a maximal file, plus the second snapshot |
| Bounded cache, 500 entries | about 31.7 MiB (500 x 65 KiB: 64 KiB padding plus about 1 KiB overhead) | `padding-bytes` is a lab amplifier; a real payload of 10 books is about 2 KiB |
| Framework live set (Spring, Jackson, Tomcat) | about 40 to 70 MiB | typical, varies with Boot 4 |
| Live set total | about 80 to 110 MiB | about 16 to 21 percent of 512 MiB |
| Peak transient at the ceiling (snapshot x2, maximal CSV, cache) | about 320 MiB | fits a 512 MiB heap, does not fit 256 MiB |

Allocation rate (garbage per request x rate), ILLUSTRATIVE:

| Engine | Garbage per search | At stage 3 search rate (2,000/s) |
|---|---|---|
| Linear | about 5 MB (ESTIMATE: token lists and strings for 10,000 books, about 580 bytes each) | about 10 GB/s |
| Indexed, selective query | about 30 KB | about 60 MB/s |
| Indexed, `q=the` (about 7,500 matches) | about 0.2 MB (match list and sorted copy) | up to about 0.4 GB/s if every query were this broad |

The linear figure is far beyond what a garbage collector on six cores sustains, which is the mechanism behind S01-04 (CPU and GC saturate together) and S01-02 (allocation pressure).

Recommendation cache sizing (capacity model section 5): with k distinct keys and uniform reuse, an LRU of capacity C achieves roughly h = min(1, C / k) (ILLUSTRATIVE, independent-reference approximation). Each session has its own `session` label, so k is about the number of active sessions.

| Stage | Distinct keys k | h with C = 500 | Entries for h = 0.90 | Memory at 65 KiB per entry (lab padding) | Memory at 2 KiB per entry (realistic payload) |
|---|---|---|---|---|---|
| 1 | 2,000 | 0.25 | 1,800 | 114 MiB | 3.5 MiB |
| 2 | 10,000 | 0.05 | 9,000 | 571 MiB (exceeds the heap) | 17.6 MiB |
| 3 | 50,000 | 0.01 | 45,000 | 2.8 GiB | 87.9 MiB |

Conclusion: with the lab padding, a count bound of 500 is chosen to protect the heap, not to give a high hit ratio; a production cache would be bounded by bytes with a realistic payload.

Leak rate under abuse (S01-01, ILLUSTRATIVE): a client that sends a new `session` value with every request at 133 requests per second against the leaky cache adds 133 x 64 KiB = 8.3 MiB per second; the free heap of roughly 400 MiB is exhausted in about 48 seconds. The bounded cache stays at about 32 MiB. This is the quantitative case for [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md).

Off-heap and process memory (ESTIMATE): metaspace 60 to 100 MiB, code cache 30 to 50 MiB, thread stacks (up to 200 worker threads, resident far less than the 1 MiB reserved each), collector structures about 10 percent of the heap for G1. Resident set size at `-Xmx512m`: about 700 to 850 MiB; under ZGC the operating system's accounting differs (verify on the Mac). Rule of thumb (ASSUMPTION): `-Xmx` at least 4 times the live set.

### 6.3 Connections

| Resource | Value | Meaning |
|---|---|---|
| `server.tomcat.threads.max` | 200 | concurrently executing requests |
| `server.tomcat.max-connections` | 8,192 | open connections the server accepts before queueing in the operating system |
| `server.tomcat.accept-count` | 100 | operating-system accept backlog once `max-connections` is reached |
| Load generator, closed | up to 64 connections | one per virtual user |
| Load generator, open | up to `--max-inflight` (default 256, maximum 1,024) | one per outstanding request |
| macOS default open-file limit | commonly 256 per process in a fresh shell (verify, check C-14) | the server and the generator each need sockets plus jars and logs; the open model near 256 in flight can hit `connection_errors` |

Raise the limit for one shell session only, without privileges, before starting the service and the generator from that same shell (verify on the Mac): `ulimit -n 4096`.

Database connection budget (capacity model section 4) does not apply: there is no database in Week 01. For the evolution stages the formula would be applied as follows (ILLUSTRATIVE, ASSUMPTIONS: `max_connections` M = 100, administrators A = 10, replication and maintenance B = 10, workers K = 0, 4 replicas, surge 1): application budget = 100 - 10 - 10 - 0 = 80; steady pool = floor(80 / 4) = 20; rolling update pool = floor(80 / 5) = 16; choose 15; worst case 5 x 15 + 20 = 95 at most M. Week 02 reproduces pool saturation; virtual threads do not raise this limit (capacity model section 4.3).

### 6.4 Network

Response sizes (ESTIMATE): a book is about 130 bytes of JSON; a search page of 20 books about 2.8 KB; a page of 100 about 13 KB; a recommendation list of 10 about 1.4 KB (the padding is not serialised); a book detail about 0.15 KB.

Stage 3 bandwidth (ILLUSTRATIVE): search 2,000 x 2.8 KB = 5.6 MB/s; detail 833 x 0.15 KB = 0.13 MB/s; recommendations 500 x 1.4 KB = 0.7 MB/s; total about 6.4 MB/s, which is 51 Mbit/s; the 3x burst about 154 Mbit/s. Loopback on the laptop has effectively unlimited bandwidth and says nothing about a real network (capacity model section 14.3). Compression and a CDN are not part of Week 01.

### 6.5 Storage and data growth

| Item | Behaviour |
|---|---|
| Catalogue | memory only; nothing persisted (ADR-003); a restart returns to the 10,000-book seed fixture |
| Growth | A9 gives 1,000 books per month: the ceiling of 200,000 is reached after (200,000 - 10,000) / 1,000 = 190 months; one import of 50,000 rows reaches it after 4 imports; the import path enforces the ceiling (`catalogue limit of 200000 books would be exceeded`, HTTP 400) |
| Index rebuild time (ESTIMATE) | tens of milliseconds at 10,000 books, below one second at 200,000 |
| Logs | `.run/logs/booknest.log` is appended to across runs without rotation; delete with the `.run` folder |
| JFR | a recording is written at JVM exit; size grows with duration (ESTIMATE tens of megabytes per hour at the `profile` settings) |
| GC logs | small text files |
| Heap dumps | about the size of the live heap; only the S01-08 drill writes one (64 MiB JVM) |
| Sensitivity | recordings and dumps may contain the environment, which includes the admin token (check C-13); delete with `bash scripts/reset.sh --yes` |

### 6.6 Dependency limits

There are no external dependencies. Limits inside the process: row limit 50,000 and body limit 5 MiB per import, 200,000 books in total, `limit` at most 100 and `offset` at most 10,000 per search, query at most 100 characters, recommendation `limit` at most 50, session label at most 64 characters.

## 7. Bottleneck analysis

Order in which a single node saturates as load grows (ILLUSTRATIVE; thresholds follow from sections 5 and 6):

| Rank | Bottleneck | Signal | Where it appears | Threshold under the assumptions |
|---|---|---|---|---|
| 1 | CPU in the search algorithm | high CPU, flat throughput | S01-04 | linear engine: about 2,400 req/s on 6 cores; indexed: about 15,500 req/s |
| 2 | Allocation rate and GC | rising young-collection frequency, heap-after-GC stable | S01-02, S01-04 | linear: GB/s of garbage; indexed: tens of MB/s |
| 3 | Heap growth from the cache | heap-after-GC rising linearly | S01-01 | leaky cache: 64 KiB per distinct session |
| 4 | Single critical section | latency high, CPU low, many BLOCKED threads | S01-05 | 1 / hold time (6.7 req/s at 150 ms) |
| 5 | Worker threads | in-flight requests near 200 | not exercised | W above 5 ms at about 40,000 req/s; W of 200 ms at 1,000 req/s |
| 6 | Cache lock | negligible | not exercised | about 500 acquisitions per second at stage 3 x 0.2 microseconds is about 0.01 percent utilisation (ASSUMPTION: 200 ns critical section) |
| 7 | Import rebuild | short allocation burst, writers serialised | S01-10 | once per day: negligible |
| 8 | File descriptors | `connection_errors` in the load output | open model near 256 in flight | operating-system limit (check C-14) |

The first fix is always the algorithm (rank 1), not a bigger machine: scaling out the linear engine to meet stage 3 costs about 7 times the cores of the indexed engine (section 6.1). Virtual threads change rank 5 only; they do not move ranks 1 to 4 (see CMP-06 in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)).

## 8. Scaling stages

| Stage | Shape | Trigger to enter | What changes | New risk | Reference |
|---|---|---|---|---|---|
| 0 Lab | one JVM, loopback, in-memory | start of Week 01 | nothing | none beyond the lab limits | this folder |
| 1 Single node, tuned | one node of 2 vCPU and 4 GB, `-Xmx` sized to the live set, indexed engine, bounded cache | first real users | explicit heap and collector flags kept in version control; monitoring of heap-after-GC, GC pauses and latency | single point of failure; imports lost on restart | [08-RUNBOOK.md](08-RUNBOOK.md) |
| 2 Two replicas | two nodes behind a load balancer, each sized to carry the stage alone | availability objective of 99.9 percent, or CPU above 60 percent at peak | stateless service, health checks, rolling restart; each replica holds its own catalogue and cache | every import must reach every replica; caches are per replica and cold after restart | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) path M-G |
| 3 Replicated tier with import fan-out | three nodes of 4 vCPU and 8 GB | stage 3 burst demand of about 6.4 cores at 60 percent | an import pipeline that publishes the same file to all replicas and reconciles `catalogVersion` | replicas at different versions during a rollout | path M-G |
| 4 Externalised catalogue and search (conceptual) | database or search engine plus a shared cache | durability requirement, consistency across replicas, or catalogue beyond the heap | in-memory snapshot becomes a read-through cache; search moves out | new dependencies and failure modes | ADR-003, ADR-005, paths M-C and M-E, Weeks 03, 13, 14 |

Replicas are justified by availability before throughput: at stage 2 the indexed engine needs 0.43 cores at 60 percent target (section 6.1), so one node already carries the load; a second node buys redundancy (capacity model section 9.3).

## 9. Availability and recovery

Single node (ASSUMPTION: availability of one node 99.5 percent per 30 days, 216 minutes of downtime allowed):

| Quantity | Value | Basis |
|---|---|---|
| Start-up to ready | ESTIMATE 5 to 15 s (Spring Boot start plus building the 10,000-book snapshot and index, under a second) | `scripts/start.sh` waits up to 90 s for `/actuator/health` |
| Restart effect on data | imports lost; catalogue returns to the seed fixture | ADR-003 |
| RPO | everything imported since the last start (unless the import file is kept and replayed) | no persistence |
| RTO | restart plus replay of the import files: ESTIMATE minutes | `bash scripts/seed.sh --import` style replay |
| Cache after restart | empty; hit ratio zero until reuse accumulates | section 4 |

Replicated availability (ILLUSTRATIVE, independent failures, ignoring the load balancer and correlated causes such as a bad deploy): with two nodes each at 0.995, availability = 1 - 0.005 x 0.005 = 0.999975. The SLO of 99.9 percent (43.2 minutes) is the planning figure because correlated failures dominate in practice. Capacity under failure: with N replicas each sized for the full stage load, losing one leaves capacity for the stage; otherwise provision (N + 1) x per-node capacity.

Rolling restart and a bad import are the two operational risks that matter: see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) sections 7 and 8, and [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

## 10. Estimated infrastructure cost (fictional unit prices)

Every price below is invented for this exercise and does not describe any provider. Formula: monthly cost = hours x (vCPU x price per vCPU-hour + GB x price per GB-hour) + fixed items, with 730 hours per month.

| Assumption | Value |
|---|---|
| Price per vCPU-hour | $0.040 |
| Price per GB-hour of memory | $0.005 |
| Hours per month | 730 |
| Load balancer (fixed) | $20 per month |
| Monitoring and log storage | $5 for one node, $10 for two, $20 for three or more |
| Search cluster (stage 4, conceptual) | $100 per node per month, 2 nodes |
| Managed database (stage 4, conceptual) | $150 per month |
| Shared cache (stage 4, conceptual) | $60 per month |

| Stage | Composition | Monthly cost (ESTIMATE) | Peak lambda | Cost per peak request per second |
|---|---|---|---|---|
| 0 | laptop | $0 marginal | not applicable | not applicable |
| 1 | 1 node, 2 vCPU, 4 GB: 730 x (2 x 0.04 + 4 x 0.005) = $73.00; monitoring $5 | $78 | 133.3 | $0.59 |
| 2 | 2 nodes, 2 vCPU, 4 GB: $146.00; load balancer $20; monitoring $10 | $176 | 666.7 | $0.26 |
| 3 | 3 nodes, 4 vCPU, 8 GB: 730 x (4 x 0.04 + 8 x 0.005) = $146.00 each, $438; load balancer $20; monitoring $20 | $478 | 3,333.3 | $0.14 |
| 4 | stage 3 plus search $200, database $150, shared cache $60 | $888 | 3,333.3 | $0.27 |

If the linear engine were kept at stage 3 it would need 15 cores at the 60 percent target (section 6.1) instead of 3; at the invented prices above that is 5 times the compute of the indexed engine for the same traffic (ILLUSTRATIVE). Stage 4 costs more per request than stage 3: it is bought for durability and consistency, not throughput, which is exactly the argument that must be made to a stakeholder.

## 11. Sensitivity (one assumption at a time; capacity model section 11.6)

### 11.1 Think time (stage 3, N = 50,000 sessions)

| Think time Z | lambda | Indexed demand (cores) | Linear demand (cores) |
|---|---|---|---|
| 5 s | 10,000 | 3.86 | 25.46 |
| 10 s | 5,000 | 1.93 | 12.73 |
| 15 s | 3,333.3 | 1.29 | 8.49 |
| 30 s | 1,666.7 | 0.64 | 4.24 |

A sixfold change in think time changes the load sixfold; this single assumption deserves more scrutiny than any tuning (capacity model section 11.1).

### 11.2 CPU per search request (stage 3, 15 s think time)

| Search CPU | Blended CPU | Demand (cores) | At 60 percent |
|---|---|---|---|
| 0.2 ms | 0.2663 ms | 0.89 | 1.48 |
| 0.4 ms | 0.3863 ms | 1.29 | 2.15 |
| 1.0 ms | 0.7463 ms | 2.49 | 4.15 |
| 4.0 ms | 2.5463 ms | 8.49 | 14.14 |

Blended CPU = 0.6 x search + 0.1463 (the other paths at h = 0.25).

### 11.3 Utilisation target (stage 3 indexed demand 1.29 cores)

| Target utilisation | Cores |
|---|---|
| 40 percent | 3.22 |
| 60 percent | 2.15 |
| 80 percent | 1.61 |

Running hotter saves cores but removes headroom for bursts, GC pauses and a failed replica.

### 11.4 Hit ratio and heap

Hit ratio barely moves CPU (section 6.1) but moves allocation: each miss allocates a 64 KiB padding array in the lab (at 20 recommendations per second and h = 0.25, 15 misses per second, about 1 MiB per second of padding garbage; at h = 0.01 about 1.2 MiB per second). The cache bound, not the hit ratio, is what protects the heap.

## 12. Overload behaviour and degradation (capacity model sections 10 and 13)

BookNest implements no admission control, deadline, rate limit or load shedding in Week 01: the only bounds are the worker threads (200), `max-connections` (8,192), the accept backlog (100) and the request-parameter caps. Tomcat's executor queue is effectively unbounded apart from the connection limit (UNVERIFIED; verify against the Tomcat version Boot 4 resolves).

ILLUSTRATIVE overload (ASSUMPTIONS: one node of 2 vCPU, indexed engine, capacity mu = 2 cores / 0.38625 ms = 5,178 req/s; a 10-second flash of 10,000 req/s; arrival rate afterwards 133 req/s):

| Quantity | Calculation | Value |
|---|---|---|
| Backlog after the flash | (10,000 - 5,178) x 10 | 48,220 requests |
| Wait of the newest request at the end of the flash | 48,220 / 5,178 | 9.3 s |
| Drain time | 48,220 / (5,178 - 133) | 9.6 s |
| Time until the connection limit is reached | 8,192 / (10,000 - 5,178) | 1.7 s |

After about 1.7 seconds new connections wait in the operating-system backlog and then fail; clients with 5-second timeouts abandon and retry, adding load (capacity model section 3.5). The documented shedding order for a future version (capacity model section 13, translated to BookNest): drop recommendations first (priority 7), serve stale or cached search results next (priority 6), then reject new requests early with an explicit 429 or 503 and a `Retry-After`. Nothing in Week 01 reserves capacity for the admin import; at one import per day this is acceptable and would not be at a higher write rate.

Local overload can be provoked safely with the bounded generator: `bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden&limit=20&engine=linear' --users 64 --duration 20 --warmup 3` (needs `--lab` start) and watching latency grow while throughput stays flat (closed model: offered load falls as latency rises, which hides the overload; use `--mode open --rate 2000 --max-inflight 256` and read `dropped`).

## 13. Measurement plan and blank templates

### 13.1 Assumption register (capacity model section 15.5)

| ID | Assumption | Chosen value | Measured value | Sensitivity rank | Status |
|---|---|---|---|---|---|
| A4 | think time | 15 s |  | 1 | NOT EXECUTED |
| A5 | request mix | 60/25/15 |  | 3 | NOT EXECUTED |
| C1 | search CPU, indexed | 0.40 ms |  | 2 | NOT EXECUTED |
| C2 | search CPU, linear | 4.00 ms |  | 2 | NOT EXECUTED |
| C3 | recommendation CPU, miss | 0.90 ms |  | 5 | NOT EXECUTED |
| C4 | recommendation CPU, hit | 0.20 ms |  | 6 | NOT EXECUTED |
| C5 | book detail CPU | 0.15 ms |  | 7 | NOT EXECUTED |
| H1 | recommendation hit ratio | 0.25 |  | 4 | NOT EXECUTED |
| M1 | snapshot size, 10,000 books | 4 MiB |  | 8 | NOT EXECUTED |
| M2 | garbage per linear search | 5 MB |  | 4 | NOT EXECUTED |
| U1 | usable cores on the laptop | 6 |  | 5 | NOT EXECUTED |
| B1 | burst factor | 3x for 60 s |  | 3 | NOT EXECUTED |

### 13.2 How to measure CPU per request (replaces C1 to C5)

Method (capacity model section 8.1): process CPU time divided by completed requests over a steady window. Use one path at a time on a quiet laptop. The metric name `process.cpu.time` is an assumption about Micrometer's names on Boot 4 (check C-10; verify on the Mac).

```bash
bash scripts/start.sh --heap 512m --lab
curl -sS 'http://127.0.0.1:20101/actuator/metrics/process.cpu.time'
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=silent+garden&limit=20&engine=indexed' --users 4 --requests 20000 --duration 120
curl -sS 'http://127.0.0.1:20101/actuator/metrics/process.cpu.time'
bash scripts/stop.sh
```

CPU per request = (second value minus first value, converted from the metric's base unit) divided by the number of requests the service handled in that interval: with `--requests` the warm-up defaults to 0, so `sent` and `measured_completed` agree when nothing failed (`sent` always counts warm-up requests, every other count covers the measured window only). Repeat for the linear engine, `/books/{id}`, and `/recommendations` with a reusable session (`session=s{c}`, hit path) and unique sessions (`session=u-{n}`, miss path). The load generator's own CPU is not in the service's metric, but it competes for cores, so treat the result as optimistic (capacity model section 8.4).

| Path | CPU time per request (measured) | Samples | Source | Status |
|---|---|---|---|---|
| Search, indexed |  |  |  | NOT EXECUTED |
| Search, linear |  |  |  | NOT EXECUTED |
| Book detail |  |  |  | NOT EXECUTED |
| Recommendation, hit |  |  |  | NOT EXECUTED |
| Recommendation, miss |  |  |  | NOT EXECUTED |

### 13.3 Why laptop numbers diverge from production

Load generator, service and profiler share eight cores and the memory of one passively cooled Apple M1; loopback has no latency; the 10,000-book dataset fits in caches; the uniform synthetic keys have no hot items; thermal throttling lowers throughput during long runs. Report ratios (for example "indexed used a tenth of the CPU of linear under this workload"), shapes and bottleneck order, never absolute capacity statements (capacity model section 14).

### 13.4 Run header and results (blank; capacity model sections 15.1 and 15.2)

| Field | Value |
|---|---|
| Scenario or comparison ID |  |
| Date |  |
| Hardware, macOS version |  |
| Java and Spring Boot versions |  |
| Heap, collector, mode flags |  |
| Dataset |  |
| Workload model, concurrency or rate |  |
| Warm-up, measured duration, repeats |  |
| Generator health (`dropped`, `generator_max_lag_ms`) |  |
| Status | NOT EXECUTED |

| Run | Offered (req/s) | Completed (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Errors | Timeouts | Status |
|---|---|---|---|---|---|---|---|---|
| 1 |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 |  |  |  |  |  |  |  | NOT EXECUTED |

Saturation evidence (capacity model section 15.3):

| Resource | Metric | Value | Status |
|---|---|---|---|
| Application CPU | process CPU percent |  | NOT EXECUTED |
| Heap and GC | heap after GC, pause p99, young collections |  | NOT EXECUTED |
| Threads | worker threads busy, BLOCKED threads |  | NOT EXECUTED |
| Cache | size, evictions, hits, misses (`/cache/stats`) |  | NOT EXECUTED |
| Connections | `connection_errors`, open files |  | NOT EXECUTED |

## 14. What this document does not claim

No throughput, latency or capacity figure here was measured. The CPU times, response sizes, memory sizes and prices are assumptions or estimates and are listed in the register of section 13.1 so that each can be replaced by a measurement. Production capacity, multi-zone availability and real cost require production-like validation ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 14.8, and [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md)).
