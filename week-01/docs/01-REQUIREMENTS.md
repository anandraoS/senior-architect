# 01 - Requirements (Week 01, BookNest)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code; nothing here was
observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, UNVERIFIED. Evidence columns say where evidence will be
recorded, not that it exists.

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) |
[09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [17 Verification](17-VERIFICATION.md) |
[ADR index](adr/README.md) | repository files: [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md),
[SCENARIO_COVERAGE](../../00-foundation/SCENARIO_COVERAGE.md)

Identifier scheme used across all Week 01 documents:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-10 |
| FR-nn | Functional requirement | FR-01 .. FR-20 |
| NFR-nn | Non-functional requirement | NFR-01 .. NFR-14 |
| INV-nn | Invariant (must hold at all times, tested or asserted) | INV-01 .. INV-15 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-18 |
| AS-nn | Assumption | AS-01 .. AS-10 |
| S01-nn | Scenario | S01-01 .. S01-10 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below are relative to `src/main/java/com/senior/booknest/` unless they start with `scripts/`, `scenarios/`,
`src/test/` or are a named root file.

## 1. Business context and purpose

BookNest is a fictional online bookstore. Customers search and look at recommendations; an administrator imports the
catalogue by CSV. The specification (section 4A of the master prompt) fixes the scope: seed 10,000 synthetic books and 100
customers; `GET /books` and `GET /recommendations`; CSV import; and four mandatory comparisons: a bounded cache against a
cache that intentionally retains objects, inefficient search against indexed lookup, allocation pressure and CPU hotspots,
with JFR and GC logs captured, identical search results verified and the bounded cache size verified. Section 7A.C adds:
ArrayList against HashMap lookup, G1 against ZGC with a bounded heap, JFR allocation and CPU profiling, and a controlled OOM
in a disposable JVM.

The purpose of the week is not to build a bookstore. It is to give a future architect hands-on evidence about how the JVM
behaves: memory, garbage collection, the JIT, threads, profiling and algorithmic cost.

## 2. Actors

| Actor | Description | Interacts through |
|---|---|---|
| Customer | Anonymous shopper (no login in Week 01) who searches books and views recommendations for a customer id 1..100 | `GET /books`, `GET /books/{id}`, `GET /recommendations` |
| Administrator | Maintains the catalogue; authenticates with one shared token generated per run | `POST /admin/import`, `POST /admin/cache/clear`, `scripts/seed.sh --import` |
| Operator / performance engineer | The learner. Starts the service with chosen heap, collector and flags, captures JFR, GC logs and thread dumps | `scripts/*.sh`, `jcmd`, `jfr` |
| Load generator | Automated actor that imitates many customers; loopback only | `lab/LoadGenerator`, `scripts/load.sh` |
| Test harness | JUnit 5 with Spring Boot test, starts private contexts on random loopback ports | `scripts/test.sh` (Surefire) |
| Scenario runner | Shell scripts that start the service, apply load and assert on evidence | `scripts/run-scenario.sh`, `scenarios/S01-nn.sh` |

Actors that do not exist in Week 01: payment provider, shipping service, identity provider, other BookNest replicas,
database administrator. They arrive in later weeks.

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative / failure flows |
|---|---|---|---|---|
| UC-01 | Search books | Customer | `GET /books?q=garden&genre=FICTION&limit=20&offset=0` returns total, page and the engine name | 400 for bad `limit`, `offset`, `genre`, `q` over 100 characters, `engine` without lab mode; no match returns `total` 0 and an empty list |
| UC-02 | View one book | Customer | `GET /books/{id}` returns the book | 404 `book_not_found`; 400 for a non-numeric id |
| UC-03 | View recommendations | Customer | `GET /recommendations?customerId=1&limit=10&session=s1` computes or serves the top books for the customer's favourite genre | 404 `customer_not_found`; 400 for `limit` outside 1..50, bad `session`, missing `customerId` |
| UC-04 | Inspect cache | Operator | `GET /cache/stats` shows mode, hits, misses, evictions, size, bound | none (read-only) |
| UC-05 | Import catalogue | Administrator | `POST /admin/import` with `X-Admin-Token` and `Content-Type: text/csv`; valid rows are appended, invalid rows are reported | 503 admin disabled; 401 bad or missing token; 415 wrong media type; 413 over 5 MiB; 400 bad header, unterminated quote, over 50,000 rows or over 200,000 books |
| UC-06 | Clear cache | Administrator | `POST /admin/cache/clear` empties the cache and resets counters | 503 / 401 as above |
| UC-07 | Check health and metrics | Operator | `GET /actuator/health`, `GET /actuator/metrics/...` | Anything else under `/actuator` is 404 |
| UC-08 | Run a scenario | Operator | `bash scripts/run-scenario.sh S01-nn` starts the app (when needed), applies bounded load, asserts, stops | Port in use, wrong Java version, missing `jcmd` or `jfr`: the script stops with a message |
| UC-09 | Profile and diagnose | Operator | JFR recording (`start.sh --jfr`), GC log (`--gc-log`), thread dump (`thread-dump.sh`), heap histogram (`jcmd PID GC.class_histogram`) | Recording not written if the JVM is killed (check C-20) |
| UC-10 | Compare data structures | Operator | `scripts/lookup-bench.sh` prints ns per lookup for ArrayList scan, HashMap get, ArrayList index | Results are indicative only (ADR-009) |

## 4. Functional requirements

| ID | Requirement | Source of truth in the code |
|---|---|---|
| FR-01 | At start-up the catalogue holds `booknest.seed.books` (default 10,000; allowed 0..200,000) deterministic synthetic books and `booknest.seed.customers` (default 100; allowed 0..10,000) customers. Ids are dense from 1; SKUs are `BN-000001` onward; year 1950-2024, `priceMinor` 799-4998, `ratingTenths` 20-50; no randomness | `catalog/SyntheticData.java`, `catalog/CatalogStore.java` constructor |
| FR-02 | `GET /books` returns `total`, `limit`, `offset`, `engine`, `catalogVersion`, `items`. Free text `q` (at most 100 characters) must have every token present in the book's title or author (case-insensitive, ASCII word tokens). Optional `genre` (case-insensitive). `limit` 1..100 default 20; `offset` 0..10,000 default 0. Results are ordered by `ratingTenths` descending, then `id` ascending. An empty `q` matches every book | `api/BookController.java`, `search/SearchQuery.java`, `search/SearchOrdering.java`, `catalog/Tokens.java` |
| FR-03 | `GET /books/{id}` returns one book or 404 `book_not_found` | `api/BookController.java` |
| FR-04 | `GET /recommendations` requires `customerId`; `limit` 1..50 default 10; `session` matches `[A-Za-z0-9_-]{1,64}` default `default`. The score of a book for a customer is the integer `ratingTenths*10 + (genre == favourite ? 150 : 0) + max(0, year - 2000)`; the top `limit` books are returned best first, ties broken by lower id. Response: `customerId`, `catalogVersion`, `cacheHit`, `items` | `api/RecommendationController.java`, `recommend/RecommendationService.java` |
| FR-05 | Recommendations are cached under the key `catalogVersion|customerId|limit|session`. A repeated identical call reports `cacheHit` true and returns the same items. A new catalogue version never serves an old list | `recommend/RecommendationService.java`, `cache/*` |
| FR-06 | `GET /cache/stats` returns `mode` (`bounded` or `leaky`), `hits`, `misses`, `evictions`, `size`, `maxEntries` (-1 when unbounded) | `api/CacheStatsController.java`, `cache/CacheStats.java` |
| FR-07 | `POST /admin/import` accepts only `text/csv` (parameters such as charset allowed), at most 5 MiB, header exactly `sku,title,author,genre,year,priceMinor,ratingTenths`, at most 50,000 data rows. Fields may be double-quoted with doubled quotes; a leading UTF-8 byte order mark, CRLF line ends, blank lines and spaces around numbers are tolerated. Row rules: `sku` matches `[A-Za-z0-9-]{1,32}`; `title` and `author` 1-120 characters; known genre (case-insensitive); `year` 1450-2100; `priceMinor` 0-1,000,000; `ratingTenths` 10-50; seven fields | `admin/AdminController.java`, `catalog/CsvImporter.java` |
| FR-08 | Import is partial and idempotent: valid rows are appended with ids continuing from the highest id; a row whose SKU already exists in the catalogue or earlier in the same file is rejected; at most ten error messages are returned while `rejected` counts all; the catalogue version increases by one only if at least one row was accepted; re-sending the same file accepts nothing | `catalog/CatalogStore.java`, `catalog/CsvImporter.java`, `catalog/ImportReport.java` |
| FR-09 | `POST /admin/cache/clear` empties the cache and resets hits, misses and evictions, and answers `{"status":"cleared"}` | `admin/AdminController.java` |
| FR-10 | Two search engines exist behind one interface and return identical totals and identical ordered pages for every query: `IndexedBookSearch` (default, sorted posting lists intersected) and `LinearBookSearch` (lab-only intentional CPU-hotspot baseline) | `search/*` |
| FR-11 | `booknest.cache.mode` selects `bounded` (LRU, `booknest.cache.max-entries` default 500, the default mode) or `leaky` (unbounded flawed baseline). `leaky` refuses to start unless `booknest.lab.enabled=true` | `cache/CacheConfig.java`, `cache/BoundedRecommendationCache.java`, `cache/LeakyRecommendationCache.java` |
| FR-12 | Each cached recommendation carries `booknest.cache.padding-bytes` (default 65,536; allowed 0..1,048,576) of ballast so memory effects are visible without millions of requests | `recommend/RecommendationService.java`, `cache/CachedRecommendation.java` |
| FR-13 | Lab endpoints exist only when `booknest.lab.enabled=true` (otherwise 404): `/lab/allocate` (kb 1..1024, count 1..10,000, kb x count at most 65,536), `/lab/cpu` (n 1..40, naive Fibonacci), `/lab/contend` (holdMs 0..200 under one shared monitor). The `engine=` search override exists only in lab mode (otherwise 400) | `lab/LabController.java`, `lab/HotspotMath.java`, `api/BookController.java` |
| FR-14 | Every error response has the body `{"status":N,"error":"code","message":"text"}` and never contains a stack trace, class name or internal path. Unexpected exceptions become a generic 500 and are logged server-side only | `api/ApiException.java`, `api/ApiError.java`, `api/ApiExceptionHandler.java` |
| FR-15 | The admin endpoints answer 503 `admin_disabled` while `booknest.admin.token` is empty (even if a token is presented), 401 `unauthorized` for a missing or wrong token (constant-time comparison), and run only with the correct token | `admin/AdminAuth.java` |
| FR-16 | Actuator exposes `health` and `metrics` only; health details are never shown | `application.properties` |
| FR-17 | `scripts/start.sh` starts the service in the background with `--heap`, `--gc g1\|zgc`, `--lab`, `--leaky`, `--vthreads`, `--jfr FILE`, `--gc-log FILE`, `--port`, `--seed-books`; generates a random token per run into `.run/admin-token` (mode 600); waits at most 90 s for readiness; `stop.sh` stops it gracefully with a 25 s limit then SIGKILL | `scripts/start.sh`, `scripts/stop.sh`, `scripts/lib.sh` |
| FR-18 | Lab tools run without Spring: `LoadGenerator` (closed and open models, loopback only, `--requests N`), `GcWorkload`, `OomDrill` (with `--guard`), `LookupBenchmark`, `SeedCsv` | `lab/*.java`, `scripts/load.sh`, `scripts/gc-compare.sh`, `scripts/oom-drill.sh`, `scripts/lookup-bench.sh`, `scripts/seed.sh` |
| FR-19 | Diagnostic helpers: `thread-dump.sh` (jcmd `Thread.print`, optional JSON dump), `jfr-hotspots.sh` (cpu, alloc, summary views of a recording) | `scripts/thread-dump.sh`, `scripts/jfr-hotspots.sh` |
| FR-20 | Ten scenarios S01-01 .. S01-10 are runnable singly or all together with PASS/FAIL assertions and a saved result file; `reset.sh --yes` is the only destructive operation and removes only `.run/` | `scenarios/*.sh`, `scripts/run-scenario.sh`, `scripts/reset.sh` |

## 5. Non-functional requirements

Numbers in this section are design targets or limits taken from the code, not measurements.

| ID | Category | Requirement |
|---|---|---|
| NFR-01 | Network exposure | The server binds `127.0.0.1` (`server.address`) on port 20101; the load generator refuses non-loopback targets; scripts probe only `127.0.0.1` |
| NFR-02 | Secure defaults | With no configuration beyond the packaged defaults: admin disabled (503), lab endpoints absent (404), engine override refused (400), cache bounded, only health and metrics exposed |
| NFR-03 | Determinism | The fixture is a pure function of the book index; two runs and two machines produce identical data; ordering ties are broken by id |
| NFR-04 | Bounded resources | Request body 5 MiB; 50,000 rows per import; 200,000 books; query 100 characters; page size 100; offset 10,000; recommendation limit 50; lab endpoints capped; GC workload and OOM drill have safety limits; load generator caps users (64), rate (2,000/s), duration (300 s), in-flight (1,024) |
| NFR-05 | Platform pin | Java 21 (the scripts refuse any other major version); Spring Boot 4.0.0 parent (UNVERIFIED until check C-01); Maven build; no database; no containers |
| NFR-06 | Shell portability | Scripts are bash 3.2 compatible (no associative arrays, no `mapfile`, no `${var,,}`), need no `sudo`, and touch nothing outside `week-01/` (check C-09) |
| NFR-07 | Secret handling | No secret is stored in any file in the repository; the admin token is random per run, passed to the JVM by environment variable only, and given to curl through standard input, never as an argument (check C-13 examines `ps` and JFR environment events) |
| NFR-08 | Observability | Health and metrics endpoints, `GET /cache/stats`, GC log option, JFR option, thread dump script, heap histogram via `jcmd`, per-scenario result files under `.run/results/` |
| NFR-09 | Testability | The 68 tests run offline after the first dependency download, start their own contexts on random ports and need no running application (check C-03 verifies the count) |
| NFR-10 | Performance targets (ESTIMATE, to be judged against your own results) | Indexed search on 10,000 books serves a typical query in well under a millisecond of CPU; a recommendation cache miss costs one pass over the catalogue (O(N log limit)); the indexed engine is expected to out-run the linear engine (assertion in S01-04 is only "greater than or equal") |
| NFR-11 | Memory targets (ESTIMATE) | Default heap 512 MiB; the bounded cache holds at most 500 entries of about 64 KiB, about 32 MiB; the leaky cache after 3,000 distinct sessions holds about 188 MiB; the OOM drill JVM is limited to 64 MiB |
| NFR-12 | Honesty | Every document is GENERATED / NOT EXECUTED; predicted values are labelled; measurement tables are blank |
| NFR-13 | Maintainability | One tokenizer and one ordering rule are shared by all search code; flawed baselines are isolated in named classes and reachable only in lab mode |
| NFR-14 | Reproducibility of experiments | Scenarios start from a known state (fresh JVM, cache empty, catalogue version 1), use bounded durations, install cleanup traps, and warn when sources are newer than the built jar |

## 6. Invariants

An invariant is a statement that must hold at all times. The "Guarded by" column names the test or scenario assertion that
would detect a violation.

| ID | Invariant | Guarded by |
|---|---|---|
| INV-01 | A `CatalogSnapshot` is never modified after construction; readers need no lock | Design (final fields, unmodifiable wrappers); `CsvImporterTest#storeBumpsTheVersionOnlyWhenSomethingIsAccepted` |
| INV-02 | `catalogVersion` starts at 1, increases by exactly 1 per import that accepts at least one row, and never changes otherwise | `CsvImporterTest#storeBumpsTheVersionOnlyWhenSomethingIsAccepted`, `RecommendationServiceTest#anImportChangesTheCatalogueVersionAndThereforeTheCacheKey` |
| INV-03 | Book ids are unique and dense from 1; imported ids continue from `max + 1`; SKUs are unique across the catalogue | `SyntheticDataTest#idsAreDenseFromOneAndSkusAreFormatted`, `CsvImporterTest#acceptsValidRowsAndAssignsSequentialIds`, `CsvImporterTest#rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile` |
| INV-04 | The linear and indexed engines return the same `total` and the same ordered items for every valid query | `SearchEquivalenceTest` (8 tests), `BookNestApiTest#linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine`, S01-07 |
| INV-05 | The bounded cache never holds more than `maxEntries` entries, not even transiently under concurrent writers | `RecommendationCacheTest#concurrentPutsNeverExceedTheBound`, `RecommendationServiceTest#manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound`, S01-01 |
| INV-06 | Recommendation scores use integer arithmetic only; ties break by lower id | `RecommendationServiceTest#scoreIsIntegerRatingPlusGenreBonusPlusRecency`, `RecommendationServiceTest#resultsFollowTheDocumentedScoreAndTieBreak` |
| INV-07 | While the admin token is empty, every admin request is answered 503 regardless of credentials | `SecureDefaultsApiTest#adminEndpointsAreDisabledWhenNoTokenIsConfigured`, `SecureDefaultsApiTest#adminEndpointsStayClosedEvenWhenATokenIsPresented` |
| INV-08 | A recommendation list computed for one catalogue version is never served for another (version is part of the key) | `RecommendationServiceTest#anImportChangesTheCatalogueVersionAndThereforeTheCacheKey` |
| INV-09 | The catalogue never exceeds 200,000 books; a refused import leaves size and version unchanged | `CsvImporterTest#storeRefusesAnImportThatWouldExceedTheCatalogueCeiling` |
| INV-10 | One import never tokenises more than 50,000 data rows plus the header; request bodies over 5 MiB are refused before parsing | `CsvImporterTest#tokenisingStopsOnceTheRowLimitIsExceeded`, `CsvImporterTest#exactlyTheMaximumNumberOfRowsIsTokenisedAndParsed`, `BookNestApiTest#importRefusesABodyOverFiveMebibytes` |
| INV-11 | Error bodies never contain stack traces, exception class names or `java.` / `at com.` text | `BookNestApiTest#errorBodiesNeverLeakInternals` |
| INV-12 | Synthetic data is deterministic | `SyntheticDataTest#generationIsDeterministic` |
| INV-13 | The leaky cache cannot be created unless lab mode is on; an unknown mode is refused | `RecommendationCacheTest#configurationHonoursModeAndGuardsTheLeakyBaseline` |
| INV-14 | The load generator sends requests only to loopback hosts | `lab/LoadGenerator.requireLoopback` (no automated test; a pending test, see [10](10-TESTING.md)) |
| INV-15 | A reader never sees a half-applied import: it sees the old snapshot or the new one | Design (single volatile publication); no stress test exists (pending test, see [10](10-TESTING.md)) |

## 7. Acceptance criteria

| ID | Acceptance criterion (pass/fail) | Origin |
|---|---|---|
| AC-01 | For a defined set of queries, the linear and indexed engines return identical totals and identical ordered pages (unit level and over HTTP) | Spec 4A "verify identical search results" |
| AC-02 | The bounded cache size, read from `/cache/stats`, never exceeds 500 after 3,000 distinct sessions, and evictions are at least 2,400 | Spec 4A "bounded cache size" |
| AC-03 | After a forced GC, the leaky cache retains at least 50 MiB more heap than the bounded cache for the same workload (PREDICTED margin) | Spec 4A "bounded cache with intentionally retained objects" |
| AC-04 | The indexed engine's throughput is greater than or equal to the linear engine's under the same bounded load (PREDICTED; no ratio asserted) | Spec 4A "inefficient search with indexed lookup" |
| AC-05 | A JFR recording of the linear-search run contains CPU samples whose stacks include `LinearBookSearch.search` (PREDICTED) | Spec 4A "CPU hotspots", "capture JFR" |
| AC-06 | A JFR recording of the allocation run contains `jdk.ObjectAllocationSample` events whose stacks include `LabController.allocate` (PREDICTED) | Spec 4A "allocation pressure", 7A.C "JFR allocation profiling" |
| AC-07 | GC logs are written for G1 and for generational ZGC on the same bounded heap, and each log names its collector | Spec 4A "capture GC logs", 7A.C "G1 vs ZGC" |
| AC-08 | A thread dump taken during monitor contention shows at least one BLOCKED thread and `LabController` frames | Spec section 4 (thread dumps) |
| AC-09 | A caught OutOfMemoryError in a 64 MiB disposable JVM leaves a heap dump; the guarded variant stops by itself without throwing | Spec 7A.C "controlled OOM" |
| AC-10 | The lookup benchmark shows a HashMap key lookup faster than an ArrayList scan, and positional ArrayList access faster than a scan | Spec 7A.C "ArrayList vs HashMap" |
| AC-11 | The sample CSV (4 valid and 6 invalid rows) imports 4 and rejects 6, a second import accepts 0 and rejects 10, and an imported title with a quoted comma is searchable | Spec 4A "import CSV" |
| AC-12 | A wrong content type gives 415, a wrong or missing token 401, a wrong header 400, a body over 5 MiB 413, and no token configured 503 | Spec 7 (invalid input), security defaults |
| AC-13 | With packaged defaults only: admin 503, lab endpoints 404, engine override 400, `/actuator/env`, `/heapdump`, `/threaddump`, `/beans` 404, server address `127.0.0.1` | Security defaults |
| AC-14 | The fixture has 10,000 books and 100 customers, ids dense from 1, in the documented ranges | Spec 4A "seed 10,000 synthetic books, 100 customers" |
| AC-15 | Error bodies contain no internals (see INV-11) | Security defaults |
| AC-16 | Recommendations follow the documented integer score, are cached per key, and an import changes the key | Spec 4A "recommendations" |
| AC-17 | `mvn test` reports 68 tests, 0 failures, 0 errors, 0 skipped (PREDICTED) | Completion gate |
| AC-18 | Every document carries the status GENERATED / NOT EXECUTED and every measurement table is blank until filled by the learner | Spec section 7A.A |

## 8. Acceptance matrix: requirement to file to scenario to test to evidence

Every row names implementation files, a scenario (or "none" with a reason), the automated tests, and where evidence would be
recorded. Evidence status for every row is NOT EXECUTED. "Result file" means `.run/results/<scenario>-<timestamp>.txt`.
"Surefire" means `target/surefire-reports/` and `.run/results/test-<timestamp>.txt`. Test names are written
`Class#method`; the classes are in `src/test/java/com/senior/booknest/` (packages: `catalog`, `search`, `cache`,
`recommend`, root).

| Requirement | Implementation file(s) | Scenario | Test(s) | Evidence (all NOT EXECUTED) |
|---|---|---|---|---|
| FR-01 fixture | `catalog/SyntheticData.java`, `catalog/CatalogStore.java` | S01-10 (size 10000 to 10004) | `SyntheticDataTest#producesTheSpecifiedFixtureSizes`, `#idsAreDenseFromOneAndSkusAreFormatted`, `#numericFieldsStayInTheirDocumentedRanges`, `#generationIsDeterministic`, `#everyGenreAppearsAndCustomersPreferDifferentGenres`, `#negativeCountsAreRejected`, `#titlesAndAuthorsHaveSearchableText` | Surefire; S01-10 result file |
| FR-02 search | `api/BookController.java`, `search/SearchQuery.java`, `search/SearchOrdering.java`, `catalog/Tokens.java` | S01-07, S01-04 | `BookNestApiTest#searchUsesTheIndexedEngineByDefault`, `#numericParametersAreValidated`, `#genreAndQueryLengthAreValidated`; `SearchEquivalenceTest#queriesThatShouldMatchActuallyMatch`, `#emptyQueryMatchesTheWholeCatalogue`, `#resultsAreOrderedByRatingDescendingThenIdAscending`, `#pagesConcatenateToTheFullIndependentlyOrderedList`, `#searchQueryRejectsOutOfRangeValues` | Surefire; S01-07 result file |
| FR-03 book by id | `api/BookController.java` | none: trivial read, covered by test | `BookNestApiTest#bookLookupByIdFindsAndMisses` | Surefire |
| FR-04 recommendations | `api/RecommendationController.java`, `recommend/RecommendationService.java` | S01-01 (load) | `RecommendationServiceTest#resultsFollowTheDocumentedScoreAndTieBreak`, `#scoreIsIntegerRatingPlusGenreBonusPlusRecency`, `#limitIsHonouredAndSmallCataloguesReturnEverything`, `#unknownCustomerIsA404`; `BookNestApiTest#recommendationsAreCachedAndValidated` | Surefire; S01-01 result file |
| FR-05 cache key and hit flag | `recommend/RecommendationService.java` | S01-01 | `RecommendationServiceTest#firstCallMissesAndSecondCallHitsWithIdenticalItems`, `#sessionAndLimitArePartsOfTheCacheKey`, `#anImportChangesTheCatalogueVersionAndThereforeTheCacheKey` | Surefire |
| FR-06 cache stats | `api/CacheStatsController.java`, `cache/CacheStats.java` | S01-01 | `BookNestApiTest#cacheStatisticsShowTheBoundedCache`, `RecommendationCacheTest#statisticsCountHitsMissesAndEvictions` | Surefire; S01-01 result file (size, evictions) |
| FR-07 import validation | `admin/AdminController.java`, `catalog/CsvImporter.java` | S01-10 | `CsvImporterTest` (15 tests, notably `#rejectsInvalidRowsWithAMessageEach`, `#honoursQuotedFieldsWithCommasAndDoubledQuotes`, `#ignoresALeadingByteOrderMark`, `#acceptsWindowsLineEndings`, `#trimsNumericFields`, `#anUnterminatedQuoteIsAnError`); `BookNestApiTest#importRefusesBadMediaTypesAndBadHeaders`, `#importRefusesABodyOverFiveMebibytes` | Surefire; S01-10 result file |
| FR-08 partial, idempotent import | `catalog/CatalogStore.java`, `catalog/CsvImporter.java`, `catalog/ImportReport.java` | S01-10 | `CsvImporterTest#rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile`, `#reportsAtMostTenErrorsButCountsAllRejections`, `#storeBumpsTheVersionOnlyWhenSomethingIsAccepted`; `BookNestApiTest#importAddsBooksAndReimportIsHarmless` | Surefire; S01-10 result file (accepted 4, rejected 6, then 0 and 10) |
| FR-09 cache clear | `admin/AdminController.java` | S01-01 (state reset in the tool, not asserted) | `BookNestApiTest#cacheClearEmptiesTheCache`, `RecommendationCacheTest#clearEmptiesTheCacheAndResetsCounters` | Surefire |
| FR-10 two engines, identical results | `search/LinearBookSearch.java`, `search/IndexedBookSearch.java`, `search/SearchEngines.java` | S01-07, S01-04 | `SearchEquivalenceTest#enginesReturnIdenticalResultsForManyQueries`, `#enginesAgreeWithGenreFiltersAndPaging`, `#intersectOfSortedArraysIsCorrect`; `BookNestApiTest#linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine` | Surefire; S01-07 and S01-04 result files |
| FR-11 cache modes | `cache/CacheConfig.java`, `cache/BoundedRecommendationCache.java`, `cache/LeakyRecommendationCache.java` | S01-01 | `RecommendationCacheTest#boundedCacheEvictsTheLeastRecentlyUsedEntry`, `#aGetRefreshesRecency`, `#constructorRejectsANonPositiveBound`, `#leakyCacheGrowsWithoutBound`, `#concurrentPutsNeverExceedTheBound`, `#configurationHonoursModeAndGuardsTheLeakyBaseline` | Surefire; S01-01 result file |
| FR-12 padding | `recommend/RecommendationService.java`, `cache/CachedRecommendation.java` | S01-01 (heap difference) | `RecommendationServiceTest#paddingMustBeWithinItsDocumentedRange` | Surefire; heap after GC in S01-01 result file |
| FR-13 lab endpoints and engine override | `lab/LabController.java`, `lab/HotspotMath.java`, `api/BookController.java` | S01-02, S01-04, S01-05, S01-06, S01-07 | `BookNestApiTest#labEndpointsWorkAndEnforceTheirCaps`, `SecureDefaultsApiTest#labEndpointsDoNotExistByDefault`, `#theEngineOverrideIsRefusedWithoutLabMode` | Surefire; scenario result files |
| FR-14 error body | `api/ApiException.java`, `api/ApiError.java`, `api/ApiExceptionHandler.java` | none: covered by tests | `BookNestApiTest#errorBodiesNeverLeakInternals`, `#numericParametersAreValidated` | Surefire |
| FR-15 admin token | `admin/AdminAuth.java` | S01-10 | `BookNestApiTest#adminEndpointsRequireTheToken`; `SecureDefaultsApiTest#adminEndpointsAreDisabledWhenNoTokenIsConfigured`, `#adminEndpointsStayClosedEvenWhenATokenIsPresented` | Surefire; S01-10 statuses 401, 401, 415, 400 |
| FR-16 actuator exposure | `src/main/resources/application.properties` | none: configuration | `SecureDefaultsApiTest#sensitiveActuatorEndpointsAreNotExposed`, `#healthIsExposedAndReportsUp` | Surefire; checks C-02, C-06 |
| FR-17 start and stop | `scripts/start.sh`, `scripts/stop.sh`, `scripts/lib.sh` | every server scenario | none: shell, no shell test framework (pending) | [17](17-VERIFICATION.md) checks C-09, C-13, C-19, C-20 |
| FR-18 lab tools | `lab/LoadGenerator.java`, `lab/GcWorkload.java`, `lab/OomDrill.java`, `lab/LookupBenchmark.java`, `lab/SeedCsv.java`, `lab/Cli.java` | S01-01 to S01-04, S01-08, S01-09 | none: command-line tools (pending unit tests for `Cli` and `LoadGenerator.requireLoopback`) | scenario result files |
| FR-19 diagnostics | `scripts/thread-dump.sh`, `scripts/jfr-hotspots.sh` | S01-04, S01-05, S01-06 | none: shell | S01-04, S01-05, S01-06 result files; check C-05, C-11 |
| FR-20 scenarios and reset | `scenarios/*.sh`, `scripts/run-scenario.sh`, `scripts/reset.sh` | all | none: shell | `run-scenario.sh all` summary table |
| NFR-01 loopback | `application.properties` (`server.address`), `lab/LoadGenerator.java` | S01-10 (indirect) | `SecureDefaultsApiTest#theServerIsBoundToTheLoopbackAddress` (checks the property, not the socket) | Surefire; manual `lsof` check in [17](17-VERIFICATION.md) |
| NFR-02 secure defaults | `admin/AdminAuth.java`, `cache/CacheConfig.java`, `api/BookController.java`, `application.properties` | S01-10 | `SecureDefaultsApiTest` (7 tests) | Surefire |
| NFR-03 determinism | `catalog/SyntheticData.java` | S01-07 | `SyntheticDataTest#generationIsDeterministic` | Surefire |
| NFR-04 bounded resources | `catalog/CatalogStore.java`, `catalog/CsvImporter.java`, `admin/AdminController.java`, `search/SearchQuery.java`, `lab/*` | S01-08 (OOM guard) | `CsvImporterTest#tokenisingStopsOnceTheRowLimitIsExceeded`, `#storeRefusesAnImportThatWouldExceedTheCatalogueCeiling`; `BookNestApiTest#importRefusesABodyOverFiveMebibytes`, `#labEndpointsWorkAndEnforceTheirCaps` | Surefire |
| NFR-05 platform pin | `pom.xml`, `scripts/lib.sh` (`require_java21`) | all | none | check C-01, C-15 |
| NFR-06 bash 3.2 | `scripts/*.sh`, `scenarios/*.sh` | all | none | check C-09 |
| NFR-07 no secret on command line | `scripts/start.sh`, `scripts/lib.sh` (`curl_with_token`) | S01-10 | none | check C-13 |
| NFR-08 observability | `application.properties`, `scripts/*` | S01-01 to S01-06 | `SecureDefaultsApiTest#healthIsExposedAndReportsUp` | checks C-06, C-10 |
| NFR-09 testability | `src/test/java/**` | none | all 68 tests | check C-03 |
| NFR-10 performance targets (ESTIMATE) | `search/*`, `recommend/RecommendationService.java` | S01-04, S01-09 | none: performance is never asserted in a unit test | blank tables in [11](11-PERFORMANCE.md) |
| NFR-11 memory targets (ESTIMATE) | `cache/*`, `scripts/start.sh` | S01-01, S01-08 | none | S01-01 and S01-08 result files; check C-12 |
| NFR-12 honesty | all documents | none | none | [17](17-VERIFICATION.md) |
| NFR-13 maintainability | `catalog/Tokens.java`, `search/SearchOrdering.java` | S01-07 | `SearchEquivalenceTest` | Surefire |
| NFR-14 reproducible experiments | `scripts/lib.sh` (`warn_if_stale`, `ensure_jar`), scenario traps | all | none | scenario result files |
| INV-01 snapshot immutability | `catalog/CatalogSnapshot.java` | none: design property | `CsvImporterTest#storeBumpsTheVersionOnlyWhenSomethingIsAccepted` (indirect) | code review in [06](06-CODE-WALKTHROUGH.md) |
| INV-02 version monotonic | `catalog/CatalogStore.java` | S01-10 | `CsvImporterTest#storeBumpsTheVersionOnlyWhenSomethingIsAccepted` | Surefire |
| INV-03 unique dense ids and SKUs | `catalog/CsvImporter.java`, `catalog/SyntheticData.java` | S01-10 | `SyntheticDataTest#idsAreDenseFromOneAndSkusAreFormatted`, `CsvImporterTest#acceptsValidRowsAndAssignsSequentialIds` | Surefire |
| INV-04 identical engine results | `search/*` | S01-07 | `SearchEquivalenceTest` | Surefire; S01-07 (56 assertions predicted) |
| INV-05 cache bound | `cache/BoundedRecommendationCache.java` | S01-01 | `RecommendationCacheTest#concurrentPutsNeverExceedTheBound` | Surefire; S01-01 |
| INV-06 integer score | `recommend/RecommendationService.java` | none | `RecommendationServiceTest#scoreIsIntegerRatingPlusGenreBonusPlusRecency` | Surefire |
| INV-07 admin disabled without token | `admin/AdminAuth.java` | S01-10 (other direction) | `SecureDefaultsApiTest#adminEndpointsAreDisabledWhenNoTokenIsConfigured` | Surefire |
| INV-08 no stale recommendations | `recommend/RecommendationService.java` | none | `RecommendationServiceTest#anImportChangesTheCatalogueVersionAndThereforeTheCacheKey` | Surefire |
| INV-09 catalogue ceiling | `catalog/CatalogStore.java` | none | `CsvImporterTest#storeRefusesAnImportThatWouldExceedTheCatalogueCeiling` | Surefire |
| INV-10 row and body limits | `catalog/CsvImporter.java`, `admin/AdminController.java` | none | `CsvImporterTest#tokenisingStopsOnceTheRowLimitIsExceeded`, `BookNestApiTest#importRefusesABodyOverFiveMebibytes` | Surefire |
| INV-11 no internals in errors | `api/ApiExceptionHandler.java` | none | `BookNestApiTest#errorBodiesNeverLeakInternals` | Surefire |
| INV-12 deterministic data | `catalog/SyntheticData.java` | S01-07 | `SyntheticDataTest#generationIsDeterministic` | Surefire |
| INV-13 leaky only in lab | `cache/CacheConfig.java` | S01-01 | `RecommendationCacheTest#configurationHonoursModeAndGuardsTheLeakyBaseline` | Surefire |
| INV-14 loopback-only load | `lab/LoadGenerator.java` | all load scenarios | none (pending) | code review |
| INV-15 no half-applied import | `catalog/CatalogStore.java` | none | none (pending stress test) | code review; reasoning in [04](04-CONCEPTS.md) section 12 |
| AC-01 identical results | as FR-10 | S01-07 | `SearchEquivalenceTest`, `BookNestApiTest#linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine` | Surefire; S01-07 |
| AC-02 bounded cache size | as INV-05 | S01-01 | `RecommendationServiceTest#manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound` | S01-01 `bounded cache never exceeds its maximum of 500`, `evicted entries (PREDICTED >= 2400)` |
| AC-03 leak visible in heap | `cache/LeakyRecommendationCache.java`, `cache/BoundedRecommendationCache.java` | S01-01 | `RecommendationCacheTest#leakyCacheGrowsWithoutBound` | S01-01 heap difference assertion (PREDICTED >= 50 MiB) |
| AC-04 indexed not slower | `search/*` | S01-04 | none | S01-04 throughput assertion (PREDICTED) |
| AC-05 CPU hotspot in JFR | `search/LinearBookSearch.java`, `scripts/jfr-hotspots.sh` | S01-04 | none | S01-04 result file; check C-05 |
| AC-06 allocation in JFR | `lab/LabController.java`, `scripts/jfr-hotspots.sh` | S01-06 | `BookNestApiTest#labEndpointsWorkAndEnforceTheirCaps` (endpoint only) | S01-06 result file; check C-05 |
| AC-07 GC logs for both collectors | `scripts/gc-compare.sh`, `lab/GcWorkload.java` | S01-03, S01-02 | none | `.run/logs/gc-compare-g1.log`, `gc-compare-zgc.log`; check C-04 |
| AC-08 BLOCKED threads in dump | `lab/LabController.java`, `scripts/thread-dump.sh` | S01-05 | `BookNestApiTest#labEndpointsWorkAndEnforceTheirCaps` (endpoint only) | `.run/dumps/threads-*.txt`; check C-11 |
| AC-09 controlled OOM and guard | `lab/OomDrill.java`, `scripts/oom-drill.sh` | S01-08 | none | S01-08 result file; checks C-12, C-17 |
| AC-10 ArrayList vs HashMap | `lab/LookupBenchmark.java`, `scripts/lookup-bench.sh` | S01-09 | none | S01-09 result file |
| AC-11 CSV sample import | `catalog/CsvImporter.java`, `scenarios/fixtures/import-mixed.csv` | S01-10 | `BookNestApiTest#importAddsBooksAndReimportIsHarmless` | S01-10 result file |
| AC-12 import error statuses | `admin/*` | S01-10 | `BookNestApiTest#importRefusesBadMediaTypesAndBadHeaders`, `#adminEndpointsRequireTheToken`, `#importRefusesABodyOverFiveMebibytes` | Surefire; S01-10 |
| AC-13 secure defaults | as NFR-02 | S01-10 | `SecureDefaultsApiTest` | Surefire |
| AC-14 fixture | as FR-01 | none | `SyntheticDataTest#producesTheSpecifiedFixtureSizes` | Surefire |
| AC-15 clean errors | as INV-11 | none | `BookNestApiTest#errorBodiesNeverLeakInternals` | Surefire |
| AC-16 recommendation behaviour | as FR-04, FR-05 | S01-01 | `RecommendationServiceTest` (9 tests) | Surefire |
| AC-17 68 tests green | all tests | none | all | Surefire summary (check C-03) |
| AC-18 honest status | documents | none | none | [17](17-VERIFICATION.md) |

Coverage audit (static): every FR has an implementation file; FR-17 to FR-20 have no automated test (shell code, no shell
test framework in the repository), which is recorded as a limitation in [10](10-TESTING.md) and in
[17 section 8](17-VERIFICATION.md). INV-14 and INV-15 have no automated test.

### 8.1 Case coverage required by the specification (section 7)

| Case | Covered by | Applicable? |
|---|---|---|
| Happy path | `BookNestApiTest#searchUsesTheIndexedEngineByDefault`, `#recommendationsAreCachedAndValidated`, `#importAddsBooksAndReimportIsHarmless`; S01-07, S01-10 | Yes |
| Invalid input | `BookNestApiTest#numericParametersAreValidated`, `#genreAndQueryLengthAreValidated`, `CsvImporterTest#rejectsInvalidRowsWithAMessageEach`; S01-10 | Yes |
| Concurrency or contention | `RecommendationCacheTest#concurrentPutsNeverExceedTheBound` (deterministic latch start); S01-05 (monitor contention) | Yes; no concurrent import-versus-search stress test (pending) |
| Dependency failure | none | Not applicable: no external dependency exists in Week 01 (no database, no network call) |
| Recovery | S01-08 (guard), restart returns to the seed fixture (S01-10 rollback), `POST /admin/cache/clear` | Yes |
| Duplicate or retry | `CsvImporterTest#rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile`, `BookNestApiTest#importAddsBooksAndReimportIsHarmless`; S01-10 second import | Yes |
| Operational visibility | `/cache/stats`, `/actuator/metrics`, GC log, JFR, thread dump, `.run/results` | Yes |

## 9. Assumptions

| ID | Assumption | If it is false |
|---|---|---|
| AS-01 | The learner runs on an Apple Silicon Mac with Java 21, Maven 3.9.x, curl and system bash 3.2 | Re-read [02](02-SETUP.md); versions differ in `jfr print` layout, GC bean names and metric JSON (checks C-04, C-05, C-06) |
| AS-02 | Spring Boot 4.0.0 resolves from Maven Central with the starter names in `pom.xml` (`spring-boot-starter-webmvc`, `spring-boot-starter-actuator`, `spring-boot-starter-test`) | Adjust `pom.xml` (check C-01); a compile failure on a moved package is check C-15 |
| AS-03 | The first build has internet access; later builds can run offline | Run `mvn dependency:go-offline` and `mvn -o test` while online |
| AS-04 | One experiment runs at a time on an otherwise quiet machine; a fanless laptop may throttle | Repeat runs, record variation, see [11](11-PERFORMANCE.md) |
| AS-05 | Port 20101 is free | Use `--port N` (scripts) or free the port |
| AS-06 | The client sends honest `session` labels in production; in the lab it is deliberately adversarial | In production remove client-controlled values from cache keys (ADR-006) |
| AS-07 | The synthetic catalogue (about 10,000 books) fits comfortably in a 512 MiB heap; an in-memory catalogue is acceptable at this size | See triggers in [21](21-MIGRATION-AND-EVOLUTION.md) and ADR-003 |
| AS-08 | `jcmd` and `jfr` come from the same JDK 21 as `java`, and the same user owns the target process (attach works) | Checks C-11 and C-18 |
| AS-09 | The learner is the only user of the machine and the only person who can read `.run/` | Otherwise treat `.run/` as sensitive and delete it |
| AS-10 | Time for the core 90-minute daily work excludes the optional extended experiments | [16](16-DAILY-LESSONS.md) separates them |

## 10. Scope and exclusions

In scope: everything in sections 4 to 7.

Explicitly out of scope for Week 01, with the week that introduces each where applicable:

| Excluded | Reason |
|---|---|
| Database, JPA, SQL, transactions | Week 02 onward; ADR-003 explains why the catalogue is in memory |
| Containers, Docker Compose | ADR-013; first needed in Week 02 |
| Customer authentication, sessions, cookies, JWT | The `session` request parameter is an opaque cache-key component only; Week 19 covers identity |
| TLS, reverse proxy, rate limiting | Loopback only; later weeks |
| Multiple replicas, distributed cache, shared state | See [03](03-ARCHITECTURE.md) section 14 and [21](21-MIGRATION-AND-EVOLUTION.md) |
| Persistence of imports | A restart returns to the seed fixture by design |
| Prices, carts, orders, payments | No checkout workflow; money appears only as an integer field |
| Full-text search features (stemming, ranking by relevance, fuzzy match) | Search is exact token match; ranking is rating then id |
| Non-ASCII text search | Non-ASCII characters are separators (documented in `catalog/Tokens.java`) |
| Metrics dashboards, tracing, alerting | Week 20; Week 01 uses actuator, JFR, GC logs and thread dumps |
| JMH, k6, JMeter | ADR-009 and ADR-010 explain the hand-written harness and generator |
| Production performance claims | Laptop results cannot prove production capacity ([CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 14) |

## 11. Traceability pointers

- Scenario detail: [09 Scenarios](09-SCENARIOS.md). Test detail: [10 Testing](10-TESTING.md).
- Check definitions and the known-defects list: [17 Verification](17-VERIFICATION.md) (sections 4 and 8).
- Decisions: [ADR index](adr/README.md); ADR-004 (INV-01, INV-15), ADR-005 (INV-04), ADR-006 (INV-05, INV-13),
  ADR-011 (NFR-01, NFR-02, NFR-07), ADR-003 (AS-07).
- Repository-wide coverage map: [SCENARIO_COVERAGE](../../00-foundation/SCENARIO_COVERAGE.md).
