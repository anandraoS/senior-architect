# 21 - Migration and evolution (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Nothing here was compiled or run. Numbers are ASSUMPTION, ILLUSTRATIVE or PREDICTED. Parts are labelled by how real they are:

| Label | Meaning |
|---|---|
| RUNNABLE | Built only from scripts and classes that exist in `week-01`; can be copied and run on the Mac; still NOT EXECUTED at generation time, so no result exists |
| CONCEPTUAL | Describes a step for which no script, code or infrastructure exists in Week 01; cannot be run; stated for reasoning only |

No part of this document is "executed". The word RUNNABLE means "runnable on the Mac", never "was run".

Working directory for commands: `week-01`. The parent folder name of the repository contains a space; quote any absolute path.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20, known defects in section 8), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), and the capacity model [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. Purpose and scope

Week 01 is a laboratory, so "migration" here means three things: (1) how the laboratory itself changes when a platform component changes (JDK, Spring Boot, collector, thread model); (2) how the design would evolve if BookNest became a real service (replicas, durable catalogue, external search, shared cache); and (3) how to prove a change is safe before and after it, using only what exists. There is no schema and no database to migrate (ADR-003); the data being migrated is the in-memory catalogue and the behaviour contract of the API.

## 2. Evolution map

```mermaid
flowchart LR
    S0["Stage 0: lab, one JVM, in-memory"] --> S1["Stage 1: single node, tuned flags"]
    S1 --> S2["Stage 2: two replicas behind a balancer"]
    S2 --> S3["Stage 3: replicated tier with import fan-out"]
    S3 --> S4["Stage 4: external catalogue and search, shared cache"]
    S0 -. "path M-A, M-B" .-> P1["Platform: JDK and Spring Boot upgrades"]
    S1 -. "path M-F" .-> P2["Collector change: G1 to ZGC"]
    S1 -. "path M-H" .-> P3["Thread model: platform to virtual"]
    S1 -. "path M-D" .-> P4["Cache: bounded LRU to Caffeine to Redis"]
    S3 -. "path M-C, M-E" .-> S4
```

Stage definitions, triggers and costs are in [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 8. Containers arrive in Week 17 (ADR-013).

## 3. Triggers: when to change architecture or technology

All thresholds are ASSUMPTIONS to be replaced by measured values; the "evidence" column names what would be measured with the existing tools.

| ID | Trigger (measured) | Threshold | Evidence available in Week 01 | Action | Path | ADR |
|---|---|---|---|---|---|---|
| T1 | search p99 above SLO at the planned rate with the indexed engine | above 100 ms for 99 percent (19 section 3) | `scripts/load.sh` percentiles, JFR | profile first; then external engine | M-C | 005 |
| T2 | import rebuild cost: (import duration) x (imports per hour) | above 5 percent of wall time | import duration: the admin log line carries the byte count and the report but no duration, so time the import call with the shell `time` keyword | incremental index or externalise | M-C, M-E | 004 |
| T3 | catalogue size or live set | above about 100,000 books or live set above 25 percent of `-Xmx` | `GC.class_histogram`, heap-after-GC | externalise the catalogue | M-E | 003 |
| T4 | durability or an RPO shorter than "last start" | any such requirement | none (design) | database-backed store | M-E | 003 |
| T5 | availability objective of 99.9 percent or CPU above 60 percent at peak | 19 sections 3 and 6.1 | health, process CPU | add replicas | M-G | 003, 004 |
| T6 | recommendation hit ratio below target at the heap-safe bound | below 0.5 while evictions per minute are high | `/cache/stats` hits, misses, evictions | byte-weighted Caffeine, then shared cache | M-D | 006 |
| T7 | GC pause p99 above the latency SLO after tuning, with spare CPU and heap | measured in the GC log | `--gc-log`, S01-03 | try generational ZGC | M-F | 007 |
| T8 | vendor support for the JDK or Spring Boot line ends, or a security fix is required | calendar and advisories | none (external) | upgrade | M-A, M-B | 001, 002 |
| T9 | blocking I/O appears (database, remote call) with concurrency above the worker count | in-flight above 200 with low CPU | thread dump, metrics | virtual threads after removing pinning | M-H | 002 |
| T10 | any exposure beyond loopback, more than one administrator, or audit needs | any | design | identity provider, compile lab code out, TLS | see 12-SECURITY | 011 |
| T11 | profiling needs flame graphs, wall-clock profiles or fleet-wide continuous profiling | any | none | add async-profiler or a managed profiler | M-A (tooling recheck) | 008 |

## 4. Compatibility rules

A migration is safe when the behaviour contract does not change or changes additively. These elements are the contract of Week 01; the scenarios read several of them by name.

| Element | Defined in | Compatible change | Breaking change | Verified by |
|---|---|---|---|---|
| `GET /books` response: `total`, `limit`, `offset`, `engine`, `catalogVersion`, `items` | `BookController.BooksResponse` | new optional field | rename, remove, reorder semantics of paging | S01-04, S01-07 (read `total` and `"id"`), `BookNestApiTest` |
| `Book` JSON: `id`, `sku`, `title`, `author`, `genre`, `year`, `priceMinor`, `ratingTenths` | `Book` record | new optional field | change money from integer minor units to decimals | tests, S01-07 |
| `GET /recommendations`: `customerId`, `catalogVersion`, `cacheHit`, `items` | `Recommendation` | new field | change score formula (`ratingTenths*10 + (genre==favourite ? 150 : 0) + max(0, year-2000)`) or tie-break (lower id) | `RecommendationServiceTest` |
| `GET /cache/stats`: `mode`, `hits`, `misses`, `evictions`, `size`, `maxEntries` | `CacheStats` | new field | rename (S01-01 reads `size` and `evictions`) | S01-01 |
| Import report: `accepted`, `rejected`, `errors`, `totalBooks` | `ImportReport` | more error text | rename (S01-10 reads `accepted`, `rejected`, `totalBooks`) | S01-10 |
| Error body | `ApiError`, `ApiExceptionHandler` | new code values | change of HTTP status for an existing condition (401, 413, 415, 503 are asserted) | `SecureDefaultsApiTest`, S01-10 |
| Ordering: rating descending, then id ascending | `SearchOrdering` | none | any change | S01-07, `SearchEquivalenceTest` |
| Tokenizer: maximal runs of ASCII letters and digits, lower-cased | `Tokens` | none without re-validating equivalence | any change to either engine alone | S01-07 |
| Cache key: version, customer id, limit and session joined with the pipe character (`version`, `customerId`, `limit`, `session`) | `RecommendationService` | none | removing `version` allows stale lists after an import; removing `session` changes the leak scenario's trigger | S01-01 |
| CSV header `sku,title,author,genre,year,priceMinor,ratingTenths` and limits (50,000 rows, 5 MiB, 200,000 books) | `CsvImporter`, `AdminController`, `CatalogStore` | looser limits with a new test | stricter limits break existing files | S01-10, `CsvImporterTest` |
| Properties and environment names | `application.properties`, `env.example` | new property with a safe default | rename or default change to a less safe value | [07-CONFIGURATION.md](07-CONFIGURATION.md), C-08, C-19 |
| Script output keys read by scenarios (`throughput_rps`, `errors`, `execution_samples`, `allocation_samples`, `oom_caught`, `retained_mib`, `thread_dump_file`, `blocked_threads`, `g1_ops`, `zgc_log_ok`) | `LoadGenerator`, `GcWorkload`, `OomDrill`, scripts | new keys | renamed or removed keys silently break assertions | `scripts/run-scenario.sh all` |
| Port 20101 on 127.0.0.1 | `application.properties` | none | binding another address | `SecureDefaultsApiTest` |

Rule: JSON changes are additive only; renames require a new version of the contract and a period in which both exist. Behaviour changes need the equivalence tests to pass before and after.

## 5. Migration paths

Each path states the change, why, steps, validation, rollback and reconciliation. All are CONCEPTUAL unless stated; the drill of section 11 is the RUNNABLE one.

### M-A: JDK upgrade (Java 21 to a newer LTS) (CONCEPTUAL)

- Trigger: T8 or a curriculum re-baseline. Decision: [adr/ADR-001-java-21-lts.md](adr/ADR-001-java-21-lts.md).
- Steps: install the new JDK beside the old; change `java.version` in `pom.xml`; update the version gate in `scripts/lib.sh` (`require_java21` insists on major 21); replace `-XX:+ZGenerational` where the JDK no longer needs or accepts it (check C-04); re-check `jfr print` layout (C-05) and `jcmd` behaviour (C-11, C-18).
- Validation: `bash scripts/test.sh` (68 tests expected, PREDICTED), `bash scripts/run-scenario.sh all`, compare with the previous run's results table.
- Rollback: switch `PATH` back to the old JDK and revert the version gate; rebuild with `bash scripts/_mvn.sh -q -DskipTests package` (stale-jar warning applies).
- Reconciliation: identical test totals and identical scenario PASS table; performance numbers are compared only as ratios.

### M-B: Spring Boot upgrade or downgrade (CONCEPTUAL)

- Trigger: T8, or C-01 failure on Boot 4.0.0 (fallback Boot 3.5.x). Decision: [adr/ADR-002-spring-boot-4-spring-mvc.md](adr/ADR-002-spring-boot-4-spring-mvc.md).
- Steps: change the parent version; change the web starter artifact name where the line requires it; fix imports found at compile time (C-15); re-check the actuator JSON read by `heap_used_mib` (C-06) and metric names (C-10); re-check relaxed binding of `BOOKNEST_ADMIN_TOKEN` (C-19) and the virtual-thread property (C-16).
- Validation: `bash scripts/test.sh`, then S01-10 and S01-01 (they depend on binding and metrics).
- Rollback: revert the POM change.
- Reconciliation: same 68 tests, same response bodies.

### M-C: Search engine evolution (CONCEPTUAL; the linear-to-indexed step is already implemented)

- Trigger: T1 or T2. Decision: [adr/ADR-005-inverted-index-vs-linear-scan.md](adr/ADR-005-inverted-index-vs-linear-scan.md).
- Steps: add the candidate engine behind `BookSearch` (one method); keep `Tokens` and `SearchOrdering` as the oracle; run shadow comparison (section 7); cut over per request class; keep the old engine for one release.
- Validation: the S01-07 pattern generalised: for every sampled query, equal `total` and equal ordered ids; mismatches counted and alerted.
- Rollback: select the previous engine (one line in `BookController`); no data migration.
- Reconciliation: mismatch rate zero over a stated sample size (section 7 gates).

### M-D: Cache evolution (bounded LRU to Caffeine to Redis) (CONCEPTUAL)

- Trigger: T6, or more than one replica (T5). Decision: [adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md](adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md).
- Steps: implement `RecommendationCache` with a byte weigher and TTL; choose by `booknest.cache.mode` (a new value, default unchanged); keep the version in the key so an import invalidates implicitly; for a shared cache add stampede protection and a timeout with a controlled fallback (compute locally) because a cache outage multiplies origin load by 1 / (1 - h) (capacity model section 5.1).
- Validation: same API output, `cacheHit` semantics unchanged, `/cache/stats` continues to report size and evictions; heap-after-GC flat.
- Rollback: set the mode back; the old implementation stays selectable for one release.
- Reconciliation: hit ratio and size compared before and after under the S01-01 workload.

### M-E: From in-memory to a durable catalogue (CONCEPTUAL)

- Trigger: T2, T3 or T4. Decision: [adr/ADR-003-in-memory-catalogue-no-database.md](adr/ADR-003-in-memory-catalogue-no-database.md), [adr/ADR-004-immutable-snapshot-copy-on-write.md](adr/ADR-004-immutable-snapshot-copy-on-write.md).
- Steps (expand-contract): (1) add a database and a loader that builds `CatalogSnapshot` from rows (the snapshot stays the read model); (2) dual-write imports to memory and the database; (3) reconcile counts, versions and per-row checksums; (4) read from the database-built snapshot; (5) remove the in-memory-only import path. Schema design, indexes and migration tooling are Week 03 and Week 21 subjects.
- Validation: row counts equal, SKU uniqueness constraint holds, ids stable (ids are assigned by the importer as consecutive integers; a database sequence must continue from `nextId`).
- Rollback: while dual-writing, switch reads back to the in-memory snapshot; after the contract step rollback requires a restore from backup.
- Reconciliation: section 9.

### M-F: Collector change (G1 to generational ZGC) (RUNNABLE for the experiment, CONCEPTUAL for production)

- Trigger: T7. Decision: [adr/ADR-007-g1-default-with-zgc-comparison.md](adr/ADR-007-g1-default-with-zgc-comparison.md).
- Steps: run `bash scripts/run-scenario.sh S01-03` and the service-level variant in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) section 3; if the measured pause p99 and throughput meet the targets, start with `bash scripts/start.sh --gc zgc`.
- Validation: GC logs show the intended collector (the `Using` line near the top of the log), latency percentiles under the production-like load, heap and CPU headroom.
- Rollback: restart with `--gc g1` (flags only; seconds).
- Reconciliation: not applicable (no data).

### M-G: Single node to replicas (CONCEPTUAL)

- Trigger: T5. Stages 2 and 3 of [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 8.
- Steps: put a balancer in front; use `/actuator/health` for readiness; roll one replica at a time (connection budget: the pool formula in capacity model section 4 applies once a database exists); fan every import out to all replicas; reject reads from a replica whose `catalogVersion` lags (or accept brief divergence and document it).
- Validation: all replicas report the same `catalogVersion` and `totalBooks` after an import; per-replica cache cold-start effects measured.
- Rollback: remove the new replica from the balancer; restart replicas from the seed and replay the imports.
- Reconciliation: compare `catalogVersion`, total and sampled ids across replicas.

### M-H: Platform to virtual threads (RUNNABLE for the experiment, CONCEPTUAL for production)

- Trigger: T9. Decision record: [adr/ADR-002-spring-boot-4-spring-mvc.md](adr/ADR-002-spring-boot-4-spring-mvc.md); comparison CMP-06 in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md).
- Steps: run CMP-06 (V1 to V6), remove blocking inside `synchronized` where JFR reports pinning, then start with `--vthreads`.
- Validation: latency and throughput not worse; no pinning events beyond a threshold; thread dump procedure changed to the JSON format.
- Rollback: restart without `--vthreads` (property default is false).
- Reconciliation: not applicable.

## 6. Validation toolbox (what exists and what each proves)

| Property | Mechanism | Command | Strength |
|---|---|---|---|
| Unit and integration behaviour | 68 tests in 7 classes (expected total is a PREDICTION) | `bash scripts/test.sh` | deterministic |
| Search equivalence | `SearchEquivalenceTest` (offline); S01-07 (over HTTP, 14 queries) | `bash scripts/run-scenario.sh S01-07` | exact |
| Import semantics, idempotency, access control | `CsvImporterTest`, S01-10 | `bash scripts/run-scenario.sh S01-10` | exact |
| Cache bound and leak | `RecommendationCacheTest`, S01-01 | `bash scripts/run-scenario.sh S01-01` | exact for size, thresholded for heap |
| Security defaults | `SecureDefaultsApiTest` | `bash scripts/test.sh` | exact |
| CPU algorithm change | S01-04 (throughput and JFR) | `bash scripts/run-scenario.sh S01-04` | direction only (assertion is "not slower") |
| Collector change | S01-03 | `bash scripts/run-scenario.sh S01-03` | collector identity only |
| Data-structure change | S01-09 | `bash scripts/run-scenario.sh S01-09` | INDICATIVE |
| Live health | health script | `bash scripts/health.sh` | liveness plus a sample search |
| Counts and ids after a change | section 9 | commands in section 11 | exact for counts, sampled for content |

Limits of the validation tools (relevant to any rollout decision): the load generator is bounded, shares the laptop, reports percentiles over completed requests only and has no test of its own ([adr/ADR-010-custom-load-generator-vs-k6-jmeter.md](adr/ADR-010-custom-load-generator-vs-k6-jmeter.md)); the scenario thresholds that mention performance are PREDICTIONS; there is no export endpoint for the live catalogue, so a full-content checksum of the running catalogue is not possible (see section 9).

## 7. Phased rollout (CONCEPTUAL for traffic routing; the lab analogue is RUNNABLE)

```mermaid
flowchart TD
    A["Build and test: 68 tests, equivalence tests"] --> B["Shadow: new path computed beside the old, results compared, old answers served"]
    B --> C{"Mismatches zero and cost within budget?"}
    C -->|"no"| X["Stop, fix, return to build"]
    C -->|"yes"| D["Canary: small share of real requests served by the new path"]
    D --> E{"p99, errors, heap-after-GC within gates?"}
    E -->|"no"| R["Roll back to the old path"]
    E -->|"yes"| F["Ramp: 25, 50, 100 percent"]
    F --> G["Full: keep the old path selectable for one release"]
```

| Phase | What happens | Exit gate (ASSUMPTION) | Lab analogue (RUNNABLE) |
|---|---|---|---|
| Build | tests and equivalence checks pass | `bash scripts/test.sh` green; S01-07 PASS | the two scripts |
| Shadow | new path computed in the background, results compared, errors counted, old answers returned | zero mismatches in at least 10,000 sampled requests; shadow CPU below the capacity budget | the `engine` query parameter (linear or indexed) in lab mode, compared by S01-07 (a shadow in miniature: both answers are computed by the test, one request at a time) |
| Canary | 5 percent of requests for 30 minutes | p99 within 10 percent of the baseline, error rate not above baseline, heap-after-GC stable | two runs with different flags, compared under the same load, one at a time (a router does not exist in Week 01, and `start.sh` refuses to start a second instance while `.run/booknest.pid` names a live process). If you change the port with `--port`, also export the same `BOOKNEST_PORT` for the other scripts, because `--port` is not persisted (OPEN limitation, 17 section 8 item 5) |
| Ramp | 25, 50, 100 percent with a pause at each step | the same gates at each step | not applicable |
| Full | old path kept selectable for one release | no incident for one release | `scripts/start.sh` flags |

Rolling restart for replicas (stage 2, CONCEPTUAL): take one replica out of the balancer, wait for in-flight requests, restart, wait for `/actuator/health` to report UP and the cache to warm, return it, then the next. Capacity during the roll is (replicas minus one) x per-replica capacity; plan for it ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 9).

## 8. Rollback matrix

| Change | Rollback mechanism | Time | Data effect | Validate after |
|---|---|---|---|---|
| JVM heap or collector flags | `bash scripts/stop.sh`, then start with the previous flags | seconds to tens of seconds | none (the catalogue returns to the seed) | `bash scripts/health.sh` |
| Cache mode or bound | restart without `--leaky`, or with the previous `BOOKNEST_CACHE_MAX_ENTRIES` | seconds | cache emptied | `/cache/stats` mode and bound |
| Thread model | restart without `--vthreads` | seconds | none | thread dump format |
| Boot or JDK upgrade | revert the POM or `PATH`; rebuild | minutes | none | `bash scripts/test.sh` |
| Search engine | revert the code change; the engine selection is one line | minutes | none | S01-07 |
| A catalogue import | restart the service (all imports are discarded with the process); there is no delete or undo endpoint | seconds | all imports lost, then replay the files that should stay | version 1 and 10,000 books, then re-import |
| Configuration property | change the property and restart (no property is refreshed at runtime) | seconds | none | [07-CONFIGURATION.md](07-CONFIGURATION.md) |

Guidance: roll back when correctness or safety is in doubt (wrong results, security regression); roll forward when the fix is small, understood and covered by a test. An import cannot be rolled back selectively in Week 01: that is a design limitation caused by ADR-003 and ADR-004 and a trigger for M-E.

## 9. Reconciliation

What can be reconciled with the existing API, and how (all RUNNABLE, see the drill):

| Invariant | Check | Strength |
|---|---|---|
| Rows in file = accepted + rejected | `accepted + rejected` equals the number of data rows (lines of the file minus the header, blank lines excluded) | exact |
| Catalogue size | `totalBooks` after = before + `accepted` | exact |
| Version rule | `catalogVersion` increases by one when `accepted` is at least 1, and does not change otherwise | exact |
| Idempotency | a second import of the same file gives `accepted` 0 and the same `totalBooks` | exact |
| Id assignment | the first accepted row receives id `nextId` (10,001 on the seed) and ids are consecutive in file order; `GET /books/{id}` returns the expected `sku` | sampled |
| Engine agreement after the change | linear and indexed totals equal for sampled queries | sampled |
| Term-level effect | the total for a query rises by the number of imported rows containing that term | exact for the chosen term |
| Seed determinism | two exports of the fixture are byte-identical (`cmp`) | exact |

Limitation (OPEN, to be recorded in [17-VERIFICATION.md](17-VERIFICATION.md) section 8 by its author): the running catalogue cannot be exported, so a per-row checksum comparison between the live service and the source files is not possible; reconciliation is by counts, version and sampled ids. A durable store (M-E) must add an export or a query that supports full reconciliation.

## 10. Risks

| ID | Risk | Likelihood | Impact | Mitigation | Where |
|---|---|---|---|---|---|
| R1 | Boot 4.0.0 or starter names do not resolve | medium | blocks everything | check C-01 first; fallback to Boot 3.5.x (path M-B) | ADR-002 |
| R2 | `jfr print` layout differs; the parser reports no samples | medium | S01-04 and S01-06 fail | read `jfr print` by hand or use JDK Mission Control; check C-05 | ADR-008 |
| R3 | Imports lost on restart without anyone noticing | high | data loss relative to expectation | replay from source files; durable store (M-E) | ADR-003 |
| R4 | Replicas at different catalogue versions after a rollout | medium (stage 2 and later) | users see different results | import fan-out and version reconciliation (M-G) | section 5 |
| R5 | Stale cache entries after an import | low | memory held until evicted | version in the key; entries age out in the bounded cache | ADR-006 |
| R6 | Latency spike and allocation burst during a large import | low | brief | schedule outside peak; the 50,000-row variant of the drill measures it | section 11 |
| R7 | Token or environment in JFR files and heap dumps | medium | confidentiality | per-run token, delete `.run/` after use; check C-13 | ADR-008, ADR-011 |
| R8 | Load generator limits mislead a go/no-go decision | medium | wrong decision | state the model and generator health; use k6 or JMeter later | ADR-010 |
| R9 | Candidate `GcWorkload` live-set growth distorts S01-03 | unknown | misleading comparison | confirm or refute in 17 section 8 before using S01-03 for a decision | 18 section 3.3 |
| R10 | Equivalence erodes after a tokenizer or ordering change in one engine | low | wrong results | one shared `Tokens` and `SearchOrdering`; S01-07 as a gate | ADR-005 |
| R11 | Heap exhaustion at the catalogue ceiling with a small heap | medium at 256 MiB | outage | keep `-Xmx` at 512 MiB or more at the ceiling ([19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 6.2) | ADR-003 |
| R12 | Bash 3.2 or tool-output incompatibilities on the Mac | medium | scripts misbehave | checks C-09, C-05, C-06 | ADR-012 |
| R13 | Virtual-thread pinning under a monitor | medium | carrier starvation | CMP-06 V4 and V6 before enabling | ADR-002 |

## 11. Migration drill M-01: live catalogue import under load, with reconciliation and rollback

Status: RUNNABLE on the Mac, NOT EXECUTED. Built only from existing scripts and classes: `scripts/start.sh`, `scripts/health.sh`, `scripts/seed.sh`, `scripts/load.sh`, `scripts/stop.sh`, `scripts/reset.sh`, `scripts/run-scenario.sh`, `lab/SeedCsv`, `lab/LoadGenerator`, and plain `curl`, `grep`, `cut`, `cmp`, `wc`. No new script was created.

What it migrates: the in-memory catalogue from snapshot version 1 (10,000 books) to version 2 (10,100 books) while a read load runs, then reconciles counts, versions, ids and search results, verifies idempotency, and rolls back by restart. It exercises the experiment E-004 named in [adr/ADR-004-immutable-snapshot-copy-on-write.md](adr/ADR-004-immutable-snapshot-copy-on-write.md).

Which parts are runnable and which are conceptual:

| Part | Content | Label |
|---|---|---|
| A | steps D1 to D12 below | RUNNABLE |
| B | the large-import variant D13 (50,000 rows) | RUNNABLE |
| C | canary routing, replica fan-out, dual-write to a database, shadow traffic | CONCEPTUAL (sections 5 and 7); no script exists |

Safety: loopback only, bounded load (4 users, 30 s), no secrets on a command line (the admin token is read from `.run/admin-token` by `scripts/seed.sh` and passed through curl's standard input). The `.run` folder contains the token; delete it at the end (D12).

Prerequisites: Java 21 on `PATH`, the project built or buildable (the scripts build `target/booknest.jar` and `target/classes` once), nothing listening on port 20101. Run all commands in one terminal so the shell functions and variables persist. Working directory `week-01`.

### 11.1 Steps

D1. Start the service in lab mode (lab mode enables the `engine=` override used for the engine-agreement check) and check health.

```bash
bash scripts/start.sh --heap 512m --lab
bash scripts/health.sh
```

Expected (PREDICTED): "ready" log line, then `HEALTHY`.

D2. Define helpers and capture the baseline.

```bash
B=http://127.0.0.1:20101
total() { curl -sS "$B/books?$1" | grep -o '"total":[0-9]*' | head -n 1 | cut -d: -f2; }
version() { curl -sS "$B/books?q=&limit=1" | grep -o '"catalogVersion":[0-9]*' | head -n 1 | cut -d: -f2; }
cache_field() { curl -sS "$B/cache/stats" | grep -o "\"$1\":[0-9]*" | head -n 1 | cut -d: -f2; }
check() { if [ "$2" = "$3" ]; then echo "PASS  $1 ($3)"; else echo "FAIL  $1 (expected $2, got $3)"; fi; }
V_BEFORE=$(version)
T_ALL_BEFORE=$(total 'q=&limit=1')
T_GARDEN_BEFORE=$(total 'q=garden&limit=1')
echo "version=$V_BEFORE all=$T_ALL_BEFORE garden=$T_GARDEN_BEFORE"
check "baseline version" 1 "$V_BEFORE"
check "baseline total" 10000 "$T_ALL_BEFORE"
```

D3. Export the source files and prove the fixture is deterministic.

```bash
mkdir -p .run/results
bash scripts/seed.sh --export .run/seed
bash scripts/seed.sh --export .run/seed-again
cmp .run/seed/books.csv .run/seed-again/books.csv && echo "books.csv identical"
cmp .run/seed/extra-books.csv .run/seed-again/extra-books.csv && echo "extra-books.csv identical"
check "books.csv lines" 10001 "$(wc -l < .run/seed/books.csv | tr -d ' ')"
check "extra-books.csv lines" 101 "$(wc -l < .run/seed/extra-books.csv | tr -d ' ')"
EXPECTED_DELTA=$(grep -ic garden .run/seed/extra-books.csv)
echo "imported rows containing the term garden: $EXPECTED_DELTA"
```

Expected (PREDICTED): both `cmp` commands print "identical"; 10,001 and 101 lines (header plus 10,000 books, header plus 100 extra rows). `EXPECTED_DELTA` counts lines containing the substring (the SKU, genre and author columns of the generated rows do not contain it).

D4. Warm one recommendation entry (to observe cache invalidation by version).

```bash
curl -sS "$B/recommendations?customerId=1&session=drill" | grep -o '"cacheHit":[a-z]*'
curl -sS "$B/recommendations?customerId=1&session=drill" | grep -o '"cacheHit":[a-z]*'
SIZE_BEFORE=$(cache_field size)
echo "cache size before import: $SIZE_BEFORE"
```

Expected (PREDICTED): `false`, then `true`; cache size 1.

D5. Start a bounded closed-model read load in the background (30 s plus 2 s warm-up).

```bash
bash scripts/load.sh --url "$B/books?q=garden&limit=20" --users 4 --duration 30 --warmup 2 > .run/results/m01-load.txt 2>&1 &
sleep 8
```

D6. Import 100 new books while the load runs (the file written in D3, SKUs `NX-00001` to `NX-00100`).

```bash
IMPORT_1=$(bash scripts/seed.sh --import)
echo "$IMPORT_1"
```

Expected (PREDICTED): a JSON report with `"accepted":100`, `"rejected":0`, `"totalBooks":10100` (field order is not relied upon).

D7. Reconcile after the import.

```bash
check "accepted"            100   "$(printf '%s' "$IMPORT_1" | grep -o '"accepted":[0-9]*' | cut -d: -f2)"
check "rejected"            0     "$(printf '%s' "$IMPORT_1" | grep -o '"rejected":[0-9]*' | cut -d: -f2)"
check "totalBooks in report" 10100 "$(printf '%s' "$IMPORT_1" | grep -o '"totalBooks":[0-9]*' | cut -d: -f2)"
check "version bumped once" 2     "$(version)"
check "catalogue size"      $((T_ALL_BEFORE + 100)) "$(total 'q=&limit=1')"
check "imported rows searchable" 100 "$(total 'q=imported&limit=1')"
check "term total = before + delta" $((T_GARDEN_BEFORE + EXPECTED_DELTA)) "$(total 'q=garden&limit=1')"
check "linear equals indexed (garden)" "$(total 'q=garden&limit=1&engine=indexed')" "$(total 'q=garden&limit=1&engine=linear')"
check "linear equals indexed (the)" "$(total 'q=the&limit=1&engine=indexed')" "$(total 'q=the&limit=1&engine=linear')"
check "first imported id exists" 200 "$(curl -s -o /dev/null -w '%{http_code}' "$B/books/10001")"
check "last imported id exists"  200 "$(curl -s -o /dev/null -w '%{http_code}' "$B/books/10100")"
check "id beyond the last"       404 "$(curl -s -o /dev/null -w '%{http_code}' "$B/books/10101")"
check "id 10001 has the first imported sku" "$(sed -n '2p' .run/seed/extra-books.csv | cut -d, -f1)" "$(curl -sS "$B/books/10001" | grep -o '"sku":"[^"]*"' | cut -d'"' -f4)"
check "id 10100 has the last imported sku" "$(sed -n '101p' .run/seed/extra-books.csv | cut -d, -f1)" "$(curl -sS "$B/books/10100" | grep -o '"sku":"[^"]*"' | cut -d'"' -f4)"
```

Each `check` prints PASS or FAIL. Expected: all PASS (PREDICTED).

D8. Observe cache invalidation by version.

```bash
curl -sS "$B/recommendations?customerId=1&session=drill" | grep -oE '"cacheHit":[a-z]+|"catalogVersion":[0-9]+'
check "old-version entry still cached, new entry added" $((SIZE_BEFORE + 1)) "$(cache_field size)"
```

Expected (PREDICTED): `"catalogVersion":2` and `"cacheHit":false` (the key changed with the version), and the cache size one larger (the version-1 entry lingers until evicted: the stale-entry risk R5).

D9. Re-send the same file (idempotency).

```bash
IMPORT_2=$(bash scripts/seed.sh --import)
echo "$IMPORT_2"
check "second import accepted" 0 "$(printf '%s' "$IMPORT_2" | grep -o '"accepted":[0-9]*' | cut -d: -f2)"
check "second import rejected" 100 "$(printf '%s' "$IMPORT_2" | grep -o '"rejected":[0-9]*' | cut -d: -f2)"
check "version unchanged" 2 "$(version)"
check "size unchanged" 10100 "$(total 'q=&limit=1')"
```

D10. Wait for the load to finish and inspect it.

```bash
wait
grep -E '^(mode|sent|success_2xx|errors|timeouts|connection_errors|throughput_rps|p50_ms|p99_ms|status_)' .run/results/m01-load.txt
```

Expected (PREDICTED): `errors=0`, `timeouts=0`, `connection_errors=0`, only `status_200`; latency during the import second may rise (allocation burst and index rebuild) but no request fails, because readers hold the old snapshot until the volatile write. A failure here would falsify the claim of ADR-004 (read availability during an import). `throughput_rps` and percentiles are laptop-only figures (record them in 11.3, do not generalise).

D11. Roll back by restart and verify the catalogue returned to the seed.

```bash
bash scripts/stop.sh
bash scripts/start.sh --heap 512m --lab
check "rollback version" 1 "$(version)"
check "rollback size" 10000 "$(total 'q=&limit=1')"
check "imported id gone" 404 "$(curl -s -o /dev/null -w '%{http_code}' "$B/books/10100")"
check "cache empty" 0 "$(cache_field size)"
```

Expected (PREDICTED): all PASS. This is the rollback of M-01 and also the demonstration of risk R3 (imports are lost on restart).

D12. Validation gates and cleanup. The scenario scripts start their own instances, so stop the current one first.

```bash
bash scripts/stop.sh
bash scripts/run-scenario.sh S01-10
bash scripts/run-scenario.sh S01-07
bash scripts/stop.sh
cp .run/results/m01-load.txt "$HOME/m01-load-keep.txt"
bash scripts/reset.sh --yes
```

`reset.sh --yes` deletes `.run/` (logs, token, results, exports) after a path check; the copy above keeps the load result outside the project (delete `$HOME/m01-load-keep.txt` when no longer needed). Expected: S01-10 and S01-07 each end with `RESULT: PASS` (PREDICTED).

D13 (variant B, RUNNABLE): large import. A maximal import (50,000 rows, about 3 to 4 MB, ESTIMATE) measures the cost of the O(N) rebuild and the transient heap. Start again, generate the file with the existing class, and import it with the existing helper functions in a subshell (so the token never appears in a process argument list and a helper `die` cannot close your terminal).

```bash
bash scripts/start.sh --heap 512m --lab
java -cp target/classes com.senior.booknest.lab.SeedCsv --out .run/seed-big --extra 50000
ls -l .run/seed-big/extra-books.csv
( . scripts/lib.sh; time curl_with_token "$(admin_token)" -sS --max-time 120 -X POST "http://127.0.0.1:20101/admin/import" -H 'Content-Type: text/csv' --data-binary @.run/seed-big/extra-books.csv )
curl -sS 'http://127.0.0.1:20101/books?q=&limit=1' | grep -oE '"total":[0-9]+|"catalogVersion":[0-9]+'
bash scripts/stop.sh
```

Expected (PREDICTED): `"accepted":50000`, `"totalBooks":60000`, then `total` 60000 and `catalogVersion` 2; the import call takes on the order of a second or less (LOW confidence); the file is under the 5 MiB limit (if `ls` shows more than 5,242,880 bytes the import would be refused with HTTP 413).

### 11.2 Pass and fail criteria

| Criterion | Pass | Fail meaning |
|---|---|---|
| Every `check` line in D2, D3, D7, D8, D9, D11 prints PASS | yes | the named invariant is broken: investigate before any rollout |
| Load result `errors=0` and `timeouts=0` | yes | reads were disturbed by the import (falsifies ADR-004 as stated) |
| `cmp` reports identical files | yes | the fixture is not deterministic |
| S01-10 and S01-07 `RESULT: PASS` | yes | regression in import or search equivalence |
| Rollback restores version 1 and 10,000 books | yes | state survived a restart (unexpected) or the restart did not occur |

### 11.3 Results (blank)

| Step | Check | Expected | Observed | Status |
|---|---|---|---|---|
| D2 | baseline version and total | 1 and 10000 |  | NOT EXECUTED |
| D3 | fixture determinism, line counts | identical, 10001, 101 |  | NOT EXECUTED |
| D4 | cache before import | false then true, size 1 |  | NOT EXECUTED |
| D6 | import report | accepted 100, rejected 0, totalBooks 10100 |  | NOT EXECUTED |
| D7 | reconciliation checks (13 lines) | all PASS |  | NOT EXECUTED |
| D8 | cache after import | cacheHit false, size one larger |  | NOT EXECUTED |
| D9 | idempotent re-import | accepted 0, rejected 100, version 2 |  | NOT EXECUTED |
| D10 | load result | errors 0, timeouts 0 |  | NOT EXECUTED |
| D11 | rollback checks | all PASS |  | NOT EXECUTED |
| D12 | S01-10, S01-07 | PASS, PASS |  | NOT EXECUTED |
| D13 | large import | accepted 50000, totalBooks 60000 |  |  NOT EXECUTED |

Load figures observed during the drill (laptop-only; do not generalise):

| Quantity | Value |
|---|---|
| Throughput (req/s) |  |
| p50, p95, p99 (ms) |  |
| Maximum latency (ms) |  |
| Import duration of D13 (s) |  |

## 12. Cross-references

[adr/README.md](adr/README.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) section 8 (scaling stages) and section 9 (availability), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [17-VERIFICATION.md](17-VERIFICATION.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), and the foundation documents [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) and [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).
