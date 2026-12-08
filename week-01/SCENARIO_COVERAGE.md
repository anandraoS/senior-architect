# Week 01 scenario coverage (BookNest)

Maps every Week 01 requirement of spec sections 4, 4A, 5 and 7A (A, B, C, E; D does not apply) to source, script, test, documentation and
execution status. All paths are relative to `week-01/`. The repository-wide view is
[../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md).

Status of every row: **generated, NOT EXECUTED.** `generated` means the files exist; it does not mean they compile or work. Nothing was
compiled or run on the generation machine. The commands that decide the status are the checks C-01 .. C-20 in
[docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) section 4; known defects and limitations are in its section 8 (cited here as "17 s8 item N").
Status vocabulary: `pending` - `generated` - `statically reviewed` - `executed`.

Layout note: spec section 4 names the project folder `01-java-jvm-performance`; this repository keeps everything of Week 01 in `week-01/`
(brief rule 4, repository layout). The content is the same; only the folder name differs.

## 1. Spec section 4: Week 01 row

Concepts: JVM, class loading, JIT, heap/stack, GC, Java 21 collections, immutability, profiling, complexity.

| Concept | Documented in | Demonstrated by (source or script) | Test | Status |
|---|---|---|---|---|
| JVM architecture, class loading, JIT | `docs/04-CONCEPTS.md`, `docs/05-NOTES.md` | warm-up phases in `src/main/java/com/senior/booknest/lab/LoadGenerator.java`, `LookupBenchmark.java`; JIT discussion in S01-09 | none (concept) | generated, NOT EXECUTED |
| Heap and stack, GC (G1, ZGC) | `docs/04-CONCEPTS.md`, `docs/18-TECHNOLOGY-COMPARISONS.md` | `src/main/java/com/senior/booknest/lab/GcWorkload.java`, `scripts/gc-compare.sh`, `scripts/start.sh --gc g1\|zgc --gc-log` | none | generated, NOT EXECUTED |
| Java 21 collections (`List`, `Map`, `Set`, `LinkedHashMap`, `PriorityQueue`) | `docs/04-CONCEPTS.md` | `CatalogSnapshot.java`, `BoundedRecommendationCache.java` (access-ordered `LinkedHashMap`), `RecommendationService.java` (bounded `PriorityQueue`), `LookupBenchmark.java` | `RecommendationCacheTest`, `RecommendationServiceTest`, `SearchEquivalenceTest` | generated, NOT EXECUTED |
| Immutability and safe publication | `docs/03-ARCHITECTURE.md`, `docs/adr/ADR-004-immutable-snapshot-copy-on-write.md` | `CatalogSnapshot.java` (final fields, unmodifiable views), `CatalogStore.java` (one volatile reference, `synchronized` writers), `Book.java` (record) | `CsvImporterTest` 14, 15; concurrency test pending P-01 | generated, NOT EXECUTED |
| Profiling (JFR, thread dump, histogram) | `docs/04-CONCEPTS.md`, `docs/20-INCIDENTS-AND-RCA.md`, `docs/adr/ADR-008-jfr-as-the-profiler.md` | `scripts/jfr-hotspots.sh`, `scripts/thread-dump.sh`, `scenarios/S01-04.sh`, `S01-05.sh`, `S01-06.sh` | scenario assertions | generated, NOT EXECUTED (17 s8 item 1) |
| Complexity | `docs/04-CONCEPTS.md`, `docs/05-NOTES.md`, `docs/adr/ADR-005-inverted-index-vs-linear-scan.md` | `LinearBookSearch.java` O(N x text), `IndexedBookSearch.java` O(sum of postings) + O(m log m), `LookupBenchmark.java` | `SearchEquivalenceTest` 7 | generated, NOT EXECUTED |

Mandatory practical scenarios of section 4:

| Spec scenario | Scenario id | Script | Flawed baseline (isolated) | Corrected implementation | Doc | Status |
|---|---|---|---|---|---|---|
| bounded memory leak | S01-01 | `scenarios/S01-01.sh` | `src/main/java/com/senior/booknest/cache/LeakyRecommendationCache.java` (lab mode only) | `BoundedRecommendationCache.java` | `docs/09-SCENARIOS.md` section 2 | generated, NOT EXECUTED |
| allocation pressure | S01-02 | `scenarios/S01-02.sh` | heavy `/lab/allocate` phase in `src/main/java/com/senior/booknest/lab/LabController.java` | light phase (same endpoint) | `docs/09-SCENARIOS.md` section 3 | generated, NOT EXECUTED (17 s8 item 10) |
| GC comparison | S01-03 | `scenarios/S01-03.sh` | none (trade-off, not a defect) | G1 and generational ZGC via `scripts/gc-compare.sh` | `docs/09-SCENARIOS.md` section 4 | generated, NOT EXECUTED |
| CPU hotspot | S01-04 | `scenarios/S01-04.sh` | `LinearBookSearch.java` (`?engine=linear`, lab mode) | `IndexedBookSearch.java` | `docs/09-SCENARIOS.md` section 5 | generated, NOT EXECUTED (17 s8 items 1, 7) |
| thread dump | S01-05 | `scenarios/S01-05.sh` | `/lab/contend` in `LabController.java` | none (diagnosis) | `docs/09-SCENARIOS.md` section 6 | generated, NOT EXECUTED (17 s8 item 30) |
| JFR analysis | S01-06 | `scenarios/S01-06.sh` | `/lab/allocate` under JFR | none (diagnosis) | `docs/09-SCENARIOS.md` section 7 | generated, NOT EXECUTED (17 s8 item 24) |

Additional Week 01 scenarios (7A.C and the project brief): S01-07 search equivalence, S01-08 controlled OOM, S01-09 ArrayList vs HashMap, S01-10 CSV import
(sections 8-11 of `docs/09-SCENARIOS.md`).

## 2. Spec section 4A: BookNest

| 4A requirement | Source | Script | Test | Documentation | Status |
|---|---|---|---|---|---|
| Business workflow: customers search books and view recommendations; administrator imports the catalogue | `src/main/java/com/senior/booknest/api/BookController.java`, `RecommendationController.java`, `admin/AdminController.java` | `scripts/health.sh`, `scripts/seed.sh`, S01-10 | `BookNestApiTest` | `README.md`, `docs/01-REQUIREMENTS.md`, `docs/03-ARCHITECTURE.md` | generated, NOT EXECUTED |
| Seed 10,000 synthetic books | `catalog/SyntheticData.java`, `catalog/CatalogStore.java` (default `booknest.seed.books=10000`) | `scripts/seed.sh --export` (`lab/SeedCsv.java`) | `SyntheticDataTest` 1-5, 7 | `docs/07-CONFIGURATION.md`, `docs/06-CODE-WALKTHROUGH.md` | generated, NOT EXECUTED |
| Seed 100 customers | `SyntheticData.customers`, `CatalogStore` (`booknest.seed.customers=100`) | `scripts/seed.sh --export` | `SyntheticDataTest` 1-3, 5 | same | generated, NOT EXECUTED |
| `GET /books` | `api/BookController.java`, `search/*` | S01-04, S01-07, `scripts/health.sh` | `BookNestApiTest` 1-5; `SearchEquivalenceTest` | `docs/09-SCENARIOS.md`, `README.md` | generated, NOT EXECUTED |
| `GET /recommendations` | `api/RecommendationController.java`, `recommend/RecommendationService.java` | S01-01 | `BookNestApiTest` 6; `RecommendationServiceTest` | `docs/09-SCENARIOS.md` section 2 | generated, NOT EXECUTED |
| import CSV | `admin/AdminController.java`, `catalog/CsvImporter.java`, `catalog/CatalogStore.java` | `scripts/seed.sh --import`, S01-10, `scenarios/fixtures/import-mixed.csv` | `CsvImporterTest` (15), `BookNestApiTest` 8-11, `SecureDefaultsApiTest` 1-2 | `docs/09-SCENARIOS.md` section 11, `docs/12-SECURITY.md` | generated, NOT EXECUTED |
| Compare bounded cache with intentionally retained objects | `cache/BoundedRecommendationCache.java` vs `cache/LeakyRecommendationCache.java`, `cache/CacheConfig.java` | S01-01 | `RecommendationCacheTest` 1-8; `RecommendationServiceTest` 8 | `docs/09-SCENARIOS.md`, `docs/18-TECHNOLOGY-COMPARISONS.md`, ADR-006 | generated, NOT EXECUTED |
| Compare inefficient search with indexed lookup | `search/LinearBookSearch.java` vs `search/IndexedBookSearch.java` | S01-04, `scripts/load.sh` | `SearchEquivalenceTest` | `docs/18-TECHNOLOGY-COMPARISONS.md`, `docs/11-PERFORMANCE.md` E-01, ADR-005 | generated, NOT EXECUTED |
| Allocation pressure | `lab/LabController.java` (`/lab/allocate`) | S01-02, S01-06 | `BookNestApiTest` 13 (caps) | `docs/09-SCENARIOS.md` sections 3, 7 | generated, NOT EXECUTED |
| CPU hotspots | `lab/LabController.java` (`/lab/cpu`, `lab/HotspotMath.java`), `LinearBookSearch.java` | S01-04 | `BookNestApiTest` 13 (`fib` value) | `docs/09-SCENARIOS.md` section 5 | generated, NOT EXECUTED |
| Capture JFR | `scripts/start.sh --jfr`, `scripts/jfr-hotspots.sh` | S01-04, S01-06 | assertions in the scenarios (recording exists, samples, frames) | `docs/09-SCENARIOS.md`, `docs/adr/ADR-008-jfr-as-the-profiler.md` | generated, NOT EXECUTED (C-05, C-20) |
| Capture GC logs | `scripts/start.sh --gc-log`, `scripts/gc-compare.sh` | S01-02, S01-03 | log assertions in S01-03 (`g1_log_ok`, `zgc_log_ok`) | `docs/09-SCENARIOS.md`, `docs/11-PERFORMANCE.md` | generated, NOT EXECUTED (C-04) |
| Verify identical search results | `search/SearchOrdering.java`, `catalog/Tokens.java` (shared) | S01-07 (14 queries), S01-04 (totals) | `SearchEquivalenceTest` 1-8; `BookNestApiTest` 2 | `docs/09-SCENARIOS.md` section 8, ADR-005 | generated, NOT EXECUTED (17 s8 item 7) |
| Verify bounded cache size | `BoundedRecommendationCache.java`, `api/CacheStatsController.java` (`/cache/stats`) | S01-01 assertion `size <= 500` | `RecommendationCacheTest` 1, 7; `RecommendationServiceTest` 8; `BookNestApiTest` 7 | `docs/09-SCENARIOS.md` section 2 | generated, NOT EXECUTED |
| Deterministic seed scripts, explicit API request and response examples | `lab/SeedCsv.java`, `scripts/seed.sh` | `scripts/seed.sh` | `SyntheticDataTest` 1 | `README.md`, `docs/08-RUNBOOK.md` | generated, NOT EXECUTED |
| Acceptance tests and scenario scripts | `src/test/java/**`, `scenarios/*.sh` | `scripts/test.sh`, `scripts/run-scenario.sh` | 68 `@Test` methods in 7 classes (counted by reading; PREDICTED Surefire total) | `docs/10-TESTING.md` | generated, NOT EXECUTED (C-03) |
| Expand technical scenarios into named IDs with preconditions, commands, assertions, recovery, cleanup | `scenarios/S01-01.sh` .. `S01-10.sh` (headers) | `scripts/run-scenario.sh list` | scenario assertions | `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Hardware-dependent numbers only after execution | all result tables blank | n/a | n/a | every document marks PREDICTED / ILLUSTRATIVE / ESTIMATE | generated |

## 3. Spec section 5: documentation contract (22 documents, README, ADRs)

Existence of every file is confirmed by the loop in `docs/17-VERIFICATION.md` section 2 (run it on the Mac). Status of each: generated, NOT EXECUTED.

| Spec item | File | Main source or script evidence it describes |
|---|---|---|
| README | `README.md` | all |
| 01 requirements | `docs/01-REQUIREMENTS.md` | acceptance matrix in section 2 above |
| 02 setup | `docs/02-SETUP.md` | `scripts/lib.sh` (`require_java21`), `scripts/_mvn.sh`, `pom.xml` |
| 03 architecture | `docs/03-ARCHITECTURE.md` | `catalog/CatalogSnapshot.java`, `CatalogStore.java`, `search/*`, `cache/*` |
| 04 concepts | `docs/04-CONCEPTS.md` | whole project |
| 05 notes | `docs/05-NOTES.md` | whole project |
| 06 code walkthrough | `docs/06-CODE-WALKTHROUGH.md`, generated listings `docs/06a-*`, `06b-*`, `06c-*` | every file under `src/`, `scripts/`, `scenarios/` |
| 07 configuration | `docs/07-CONFIGURATION.md` | `src/main/resources/application.properties`, `env.example`, `scripts/lib.sh` `.env` parsing |
| 08 runbook | `docs/08-RUNBOOK.md` | `scripts/start.sh`, `stop.sh`, `health.sh`, `reset.sh` |
| 09 scenarios | `docs/09-SCENARIOS.md` | `scenarios/S01-01.sh` .. `S01-10.sh` |
| 10 testing | `docs/10-TESTING.md` | `src/test/java/**` |
| 11 performance | `docs/11-PERFORMANCE.md` | `lab/LoadGenerator.java`, `scripts/load.sh`, `gc-compare.sh`, `lookup-bench.sh` |
| 12 security | `docs/12-SECURITY.md` | `admin/AdminAuth.java`, `AdminController.java`, `api/ApiExceptionHandler.java`, `application.properties`, scripts |
| 13 questions | `docs/13-QUESTIONS.md` | whole project |
| 14 cloud mapping | `docs/14-CLOUD-MAPPING.md` | [../00-foundation/CLOUD_EQUIVALENCE.md](../00-foundation/CLOUD_EQUIVALENCE.md) |
| 15 leadership | `docs/15-LEADERSHIP.md` | ADRs, `docs/20-INCIDENTS-AND-RCA.md` |
| 16 daily lessons | `docs/16-DAILY-LESSONS.md` | scenarios and scripts |
| 17 verification | `docs/17-VERIFICATION.md` | checks C-01 .. C-20; known defects section 8 |
| adr | `docs/adr/README.md`, `ADR-001` .. `ADR-013` | see section 6 |

## 4. Spec section 7: scenario and code quality rules

| Rule | Where satisfied | Status |
|---|---|---|
| `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh` with documented invocation | `scripts/*.sh` (header comments; `docs/08-RUNBOOK.md`) | generated, NOT EXECUTED |
| guarded `reset.sh` (opt-in `--yes`, path check with `pwd -P`) | `scripts/reset.sh` | generated, NOT EXECUTED |
| fail clearly, bounded waits, no sudo, no unrelated files | `scripts/lib.sh` (`die`, `wait_ready 90`), `scripts/stop.sh` (25 s then SIGKILL, pid and command check), `--duration` caps in `LoadGenerator` | generated, NOT EXECUTED (17 s8 item 8) |
| unique Compose project name | not applicable: no containers in Week 01 (ADR-013) | n/a, reason recorded |
| executable permission commands, macOS-compatible syntax | `docs/02-SETUP.md`, `docs/08-RUNBOOK.md` (`chmod +x`), bash 3.2 style | generated, NOT EXECUTED (C-09) |
| curl examples and automated assertions | `docs/09-SCENARIOS.md`, `scripts/lib.sh` assert helpers, scenario scripts | generated, NOT EXECUTED |
| repeatable from a known state | each scenario starts and stops its own instance; fixture is deterministic | generated, NOT EXECUTED |
| intentionally flawed baseline isolated and clearly marked | `LeakyRecommendationCache.java`, `LinearBookSearch.java` (class Javadoc marks them), selectable only in lab mode | generated, NOT EXECUTED |
| never expose insecure lab endpoints beyond localhost | `server.address=127.0.0.1`; `LabController` conditional; `LoadGenerator.requireLoopback` | `SecureDefaultsApiTest` 3, 4, 7; generated, NOT EXECUTED |
| timeouts and bounded resources for failure injection | `OomDrill --limit-mib`, 64 MiB drill heap, `GcWorkload` 80 percent guard, `LabController` caps | `BookNestApiTest` 13; generated, NOT EXECUTED |
| acceptance matrix requirement - file - scenario - test - evidence | section 2 above and `docs/01-REQUIREMENTS.md` | generated |
| happy path | `BookNestApiTest` 1, 5, 6, 9; S01-07 | generated, NOT EXECUTED |
| invalid input | `BookNestApiTest` 3, 4, 10; `CsvImporterTest` 8; S01-10 | generated, NOT EXECUTED |
| concurrency or contention | `RecommendationCacheTest` 7; S01-05; pending P-01, P-02 | partial |
| dependency failure | not applicable: no external dependency (no database, no broker); OOM drill and lab endpoints stand in as injected faults | n/a, reason recorded |
| recovery | restart returns to the fixture (ADR-003); guard variant of S01-08; S01-01 bounded fix | generated, NOT EXECUTED |
| duplicate or retry behaviour | CSV re-send idempotency: `CsvImporterTest` 9, 14; `BookNestApiTest` 9; S01-10 | generated, NOT EXECUTED |
| operational visibility | `/cache/stats`, actuator health and metrics, GC log, JFR, thread dump, `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED |
| real PostgreSQL for locking tests | not applicable: no database in Week 01 (ADR-003) | n/a, reason recorded |
| deterministic concurrency barriers instead of sleeps | `RecommendationCacheTest` 7 uses a `CountDownLatch`; scenario S01-05 uses a 3 s sleep (time-based, documented as a limitation) | partial |
| performance separated from correctness | `docs/11-PERFORMANCE.md` section 14; scenarios assert direction only | generated |

## 5. Spec section 7A.A: failure-first workflow, per scenario

Each scenario script header carries: ID, title, business impact, prerequisites, working directory, configuration key to change, predicted symptoms,
diagnostic hypotheses and evidence, fix, rollback, cleanup, production adaptation. `docs/09-SCENARIOS.md` adds startup and readiness, baseline command, fault
injection, observation commands, root cause, retest, invariants, assertions and pass/fail criteria, and a blank result table. The incident timeline, mitigation and blameless
postmortem requirement is met by `docs/20-INCIDENTS-AND-RCA.md` (runbooks RB-01 .. RB-11, postmortems PM-01 .. PM-05, all fictional).

| Scenario | Script | `docs/09-SCENARIOS.md` | Runbook in `docs/20-INCIDENTS-AND-RCA.md` | Postmortem | Assertions in script | Baseline vs fix or reason for none | Status |
|---|---|---|---|---|---|---|---|
| S01-01 | `scenarios/S01-01.sh` | section 2 | RB-01 | PM-01 | 6 | leaky vs bounded | generated, NOT EXECUTED |
| S01-02 | `scenarios/S01-02.sh` | section 3 | RB-02 | none (covered by RB-02 decision table) | 3 | heavy vs light allocation | generated, NOT EXECUTED |
| S01-03 | `scenarios/S01-03.sh` | section 4 | RB-03 | none | 4 | no flawed baseline: trade-off | generated, NOT EXECUTED |
| S01-04 | `scenarios/S01-04.sh` | section 5 | RB-04 | PM-02 | 6 | linear vs indexed | generated, NOT EXECUTED |
| S01-05 | `scenarios/S01-05.sh` | section 6 | RB-05 | PM-03 | 2 | diagnosis scenario; control with `holdMs=0` | generated, NOT EXECUTED |
| S01-06 | `scenarios/S01-06.sh` | section 7 | RB-06 | none | 4 | diagnosis scenario | generated, NOT EXECUTED |
| S01-07 | `scenarios/S01-07.sh` | section 8 | RB-07 | none | 56 (4 x 14 queries) | linear is the reference; no flawed baseline | generated, NOT EXECUTED |
| S01-08 | `scenarios/S01-08.sh` (uses `scripts/oom-drill.sh`) | section 9 | RB-08 | PM-04 | 8 | default drill vs `--guard` | generated, NOT EXECUTED (17 s8 item 2) |
| S01-09 | `scenarios/S01-09.sh` (uses `scripts/lookup-bench.sh`) | section 10 | RB-09 | none | 3 | scan vs map; measurement scenario | generated, NOT EXECUTED |
| S01-10 | `scenarios/S01-10.sh` | section 11 | RB-10 | PM-05 | 12 | verification of intended behaviour; no flawed baseline | generated, NOT EXECUTED |

Performance-lab recording requirements (7A.A second paragraph) and where each is satisfied:

| Required record | Where | Gap |
|---|---|---|
| warm-up | `LoadGenerator --warmup`; `docs/11-PERFORMANCE.md` section 8 | none |
| dataset | `docs/11-PERFORMANCE.md` section 9 header; `--seed-books` | none |
| concurrency, arrival rate | `--users`, `--rate`, `--max-inflight` | none |
| duration | `--duration` | none |
| hardware, resource limits, versions | run header template | to be filled on the Mac |
| repeated runs | section 12 method (at least five) | not automated |
| throughput, p50/p95/p99, error and timeout rates | `LoadGenerator` output keys | timeouts excluded from percentiles (17 s8 item 3) |
| CPU, memory, GC | `top`, actuator metrics, GC log, JFR | collected by hand |
| queue depth, dependency metrics | not available | no queue and no dependency exist in Week 01; stated in `docs/11-PERFORMANCE.md` section 3 |
| before and after under the same workload | E-01 .. E-15 in `docs/11-PERFORMANCE.md` section 12 | not executed |
| offered load vs completed throughput; users vs requests | `docs/11-PERFORMANCE.md` sections 3-5 | none |
| open arrival-rate and closed virtual-user tests | `LoadGenerator --mode open` and `--users` | none |
| coordinated omission and generator saturation | `docs/11-PERFORMANCE.md` section 6; `generator_max_lag_ms`; intended-time latency | closed mode has it by construction |
| start small, ramp within laptop limits | `docs/11-PERFORMANCE.md` section 7; hard caps in the generator | none |
| blank measured-results tables; labelled illustrative examples | `docs/11-PERFORMANCE.md` sections 4, 9, 10 | none |

## 6. Spec section 7A.B: additional documents and ADRs

| Item | File | Status |
|---|---|---|
| 18 technology comparisons | `docs/18-TECHNOLOGY-COMPARISONS.md` | generated, NOT EXECUTED |
| 19 capacity planning (cross-reference to Week 15 model) | `docs/19-CAPACITY-PLANNING.md`; [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | generated, NOT EXECUTED |
| 20 incidents and RCA | `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED |
| 21 migration and evolution (one executable drill from existing scripts) | `docs/21-MIGRATION-AND-EVOLUTION.md` | generated, NOT EXECUTED |
| 22 decision defense | `docs/22-DECISION-DEFENSE.md` | generated, NOT EXECUTED |
| ADR index | `docs/adr/README.md` | generated |

| ADR | File | Decision grounded in | Evidence or pending experiment | Status |
|---|---|---|---|---|
| ADR-001 | `docs/adr/ADR-001-java-21-lts.md` | `pom.xml` (`java.version` 21), `scripts/lib.sh` `require_java21` | C-04, C-18 | generated, NOT EXECUTED |
| ADR-002 | `docs/adr/ADR-002-spring-boot-4-spring-mvc.md` | `pom.xml`, controllers | C-01, C-15, C-16 | generated, NOT EXECUTED |
| ADR-003 | `docs/adr/ADR-003-in-memory-catalogue-no-database.md` | `catalog/CatalogStore.java` | S01-10 rollback by restart | generated, NOT EXECUTED |
| ADR-004 | `docs/adr/ADR-004-immutable-snapshot-copy-on-write.md` | `catalog/CatalogSnapshot.java`, `CatalogStore.java` | `CsvImporterTest` 14; P-01 | generated, NOT EXECUTED |
| ADR-005 | `docs/adr/ADR-005-inverted-index-vs-linear-scan.md` | `search/*` | S01-04, S01-07, `SearchEquivalenceTest` | generated, NOT EXECUTED |
| ADR-006 | `docs/adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md` | `cache/*` | S01-01, `RecommendationCacheTest` | generated, NOT EXECUTED |
| ADR-007 | `docs/adr/ADR-007-g1-default-with-zgc-comparison.md` | `scripts/start.sh --gc`, `scripts/gc-compare.sh` | S01-03, C-04 | generated, NOT EXECUTED |
| ADR-008 | `docs/adr/ADR-008-jfr-as-the-profiler.md` | `scripts/jfr-hotspots.sh`, `start.sh --jfr` | S01-04, S01-06, C-05 | generated, NOT EXECUTED |
| ADR-009 | `docs/adr/ADR-009-hand-written-timing-harness-vs-jmh.md` | `lab/LookupBenchmark.java`, `lab/GcWorkload.java` | S01-09; JMH pending | generated, NOT EXECUTED |
| ADR-010 | `docs/adr/ADR-010-custom-load-generator-vs-k6-jmeter.md` | `lab/LoadGenerator.java` | P-03, P-05; 17 s8 items 3, 4, 20 | generated, NOT EXECUTED |
| ADR-011 | `docs/adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md` | `application.properties`, `admin/*`, `lab/LabController.java` | `SecureDefaultsApiTest`, C-13, C-19 | generated, NOT EXECUTED |
| ADR-012 | `docs/adr/ADR-012-shell-scripts-maven-wrapper-bootstrap.md` | `scripts/_mvn.sh`, `scripts/lib.sh` | C-07, C-09 | generated, NOT EXECUTED |
| ADR-013 | `docs/adr/ADR-013-no-containers-in-week-01.md` | whole project | n/a (decision) | generated, NOT EXECUTED |

## 7. Spec section 7A.C: Week 01 comparison and additional scenario assignments

| 7A.C requirement | Runnable variant | Script or command | Expected observation doc | Blank results table | Status |
|---|---|---|---|---|---|
| ArrayList vs HashMap lookup for appropriate access patterns | `lab/LookupBenchmark.java` (scan, hash get, index) | S01-09, `scripts/lookup-bench.sh --size N` | `docs/09-SCENARIOS.md` section 10; `docs/18-TECHNOLOGY-COMPARISONS.md` | yes | generated, NOT EXECUTED |
| G1 vs ZGC with bounded heap | `lab/GcWorkload.java`; service via `start.sh --gc` | S01-03, `scripts/gc-compare.sh`, L-10, E-05 | `docs/09-SCENARIOS.md` section 4; `docs/18` | yes | generated, NOT EXECUTED |
| JFR allocation and CPU profiling | JFR through `start.sh --jfr` and `jfr-hotspots.sh` | S01-04, S01-06 | `docs/09-SCENARIOS.md` sections 5, 7 | yes | generated, NOT EXECUTED |
| controlled OOM in a disposable JVM | `lab/OomDrill.java` (`-Xmx64m`, heap dump, `--limit-mib`, `--guard`) | S01-08, `scripts/oom-drill.sh` | `docs/09-SCENARIOS.md` section 9 | yes | generated, NOT EXECUTED (17 s8 item 2) |
| compare throughput and pauses | `lab/LoadGenerator.java` throughput and percentiles; GC logs and `GcWorkload` pause fields | L-01 .. L-14, E-01 .. E-15 | `docs/11-PERFORMANCE.md` sections 8, 12 | yes | generated, NOT EXECUTED |
| linear vs indexed search (project brief) | `LinearBookSearch.java`, `IndexedBookSearch.java` | S01-04, S01-07 | `docs/18`, ADR-005 | yes | generated, NOT EXECUTED |
| bounded vs leaky cache (project brief) | `BoundedRecommendationCache.java`, `LeakyRecommendationCache.java` | S01-01 | `docs/18`, ADR-006 | yes | generated, NOT EXECUTED |
| platform vs virtual threads (project brief) | switch `start.sh --vthreads` (`spring.threads.virtual.enabled`) | L-13, E-07 in `docs/11-PERFORMANCE.md` | `docs/18` | yes | generated, NOT EXECUTED; no scenario script and no automated test (P-08); C-16 |
| independent Maven modules, profiles or small variants; own start/stop/test path; heavyweight alternatives sequential | one module; variants selected by flags (`--leaky`, `--lab`, `--gc`, `--vthreads`) and by standalone `lab/` tools; scenarios run sequentially | `scripts/run-scenario.sh all` | `docs/09-SCENARIOS.md` section 1 | n/a | generated, NOT EXECUTED |

## 8. Spec section 7A.D (million-user laboratory)

Not applicable to Week 01: section 7A.D covers Weeks 02, 13, 14, 15, 20 and 24. Week 01 contributes the vocabulary (offered load vs completed
throughput, concurrent users vs concurrent requests), Little's Law examples and the open-versus-closed load generator in `docs/11-PERFORMANCE.md`, and the
cross-reference in `docs/19-CAPACITY-PLANNING.md` to [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md). No database pool, no cache outage, no broker and no replica exist
in this week, so items 1-8 of 7A.D are not demonstrated here.

## 9. Spec section 7A.E: completion gates

| Gate | Week 01 evidence | Status |
|---|---|---|
| every comparison variant, scenario ID, ADR, migration drill, load profile and the five additional documents are in the manifest and catalogue | the root manifest and catalogue are maintained outside this folder: [../00-foundation/ARCHITECTURE_CATALOG.md](../00-foundation/ARCHITECTURE_CATALOG.md), [../00-foundation/PROGRESS.md](../00-foundation/PROGRESS.md) | to be reconciled by the repository owner |
| root `SCENARIO_COVERAGE.md` maps requirements to project, source, script, test, documentation, status | [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md) links here | generated |
| six daily lessons integrating the new labs, core 90-minute work separated from optional | `docs/16-DAILY-LESSONS.md` | generated, NOT EXECUTED |
| mandatory artefacts generated and statically checked for consistency | this file and `docs/17-VERIFICATION.md` section 2 | statically reviewed by reading only |
| execution, measured performance and learning mastery are separate statuses | all documents: NOT EXECUTED; result tables blank | pending |

## 10. Open items (coverage gaps found while mapping)

| Gap | Impact on coverage | Reference |
|---|---|---|
| no automated concurrency test of snapshot publication or concurrent imports | ADR-004 rests on an argument | pending P-01, P-02 in `docs/10-TESTING.md` |
| no scenario or test for virtual threads | the 7A.C platform vs virtual comparison is unmeasured | P-08; C-16 |
| `jfr-hotspots.sh` truncated stack depth | fixed in code (`--stack-depth 64`); `jfr print` layout still UNVERIFIED (C-05) | 17 s8 item 1 |
| OOM guard variant vs G1 humongous allocation | fixed in code (256 KiB blocks, quarter-heap guard); still PREDICTED until C-12 runs | 17 s8 item 2 |
| load generator percentiles exclude timeouts | latency tables can be optimistic | 17 s8 item 3 |
| assertion pairs that pass when both values are empty | possible false PASS in S01-04, S01-07, S01-10 | 17 s8 item 7 |
| no queue depth, tracing or alerting | operational visibility limited to metrics, logs, dumps and JFR | `docs/20-INCIDENTS-AND-RCA.md` sections 1, 5 |
| every number is a prediction | no row can move past `generated` before the Mac runs | `docs/17-VERIFICATION.md` section 5 |
