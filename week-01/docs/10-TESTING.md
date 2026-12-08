# 10 - Testing

Status: GENERATED / NOT EXECUTED. The tests below were written and counted by reading the files; none was compiled or run. Every
Surefire figure is a PREDICTION until check C-03 in [17-VERIFICATION.md](17-VERIFICATION.md) section 4 is executed on the Mac.
Defects and limitations are cited as "17 section 8 item N". The inventory (68 `@Test` methods in 7 classes) was recounted from `src/test` after the review round that changed
production code and scripts (the count is unchanged). Behaviour that round changed and that no current test exercises (strict UTF-8 400, measured-window accounting in `LoadGenerator`,
`test.sh` environment isolation, real-socket loopback bind) is listed as pending tests P-19 .. P-23 in section 10.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md) (acceptance matrix), [09-SCENARIOS.md](09-SCENARIOS.md) (scripted assertions),
[12-SECURITY.md](12-SECURITY.md) (abuse cases that tests cover), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md).

## 1. Test strategy

| Layer | What it proves | Where | Needs a server | Needs network |
|---|---|---|---|---|
| Unit (pure functions and value classes) | fixture determinism, CSV rules, ordering, scoring, cache policy | `SyntheticDataTest`, `CsvImporterTest`, `SearchEquivalenceTest`, `RecommendationCacheTest`, `RecommendationServiceTest` | no | no |
| Integration (real Spring context, real Tomcat on a random loopback port, real HTTP client) | API contract, status codes, error bodies, auth, lab-mode switches, secure defaults | `BookNestApiTest`, `SecureDefaultsApiTest` | in-process | loopback only |
| Concurrency | the bounded cache never exceeds its bound while four threads write | `RecommendationCacheTest.concurrentPutsNeverExceedTheBound` | no | no |
| Negative | invalid input, missing or wrong token, wrong media type, oversize body, unknown routes | spread across the classes (section 6) | mixed | no |
| Scripted assertions (scenario level) | bounded cache over load, equivalence over HTTP, import behaviour, GC log, JFR content | `scenarios/S01-NN.sh` ([09-SCENARIOS.md](09-SCENARIOS.md)) | yes | loopback |
| Performance | not tests: separate experiments ([11-PERFORMANCE.md](11-PERFORMANCE.md)) | `scripts/load.sh` and friends | yes | loopback |

Rule from the spec: correctness assertions and performance experiments are separate. No unit or integration test asserts a timing.
There is no database in Week 01 (ADR-003), so the spec rule "real PostgreSQL for locking tests" is not applicable; there are
no Testcontainers (ADR-013) and no Compose path for tests. Not applicable cases are listed in section 10.

Framework: JUnit Jupiter from `spring-boot-starter-test` (Spring Boot 4.0.0 pinned, UNVERIFIED, check C-01). No Mockito, no
`MockMvc`, no JSON library: HTTP bodies are checked by substring and a regex so the tests do not depend on Jackson 3 types
(check C-15).

## 2. Inventory and count

Counted by reading each file for `@Test` annotations (68 in total; recount with the command in section 11).

| # | Class (path under `src/test/java/com/senior/booknest/`) | Layer | `@Test` methods |
|---|---|---|---|
| 1 | `catalog/SyntheticDataTest` | unit | 7 |
| 2 | `catalog/CsvImporterTest` | unit (two tests exercise `CatalogStore`) | 15 |
| 3 | `search/SearchEquivalenceTest` | unit | 8 |
| 4 | `cache/RecommendationCacheTest` | unit and concurrency | 8 |
| 5 | `recommend/RecommendationServiceTest` | unit | 9 |
| 6 | `BookNestApiTest` | integration (Spring context, lab mode, token set) | 14 |
| 7 | `SecureDefaultsApiTest` | integration (Spring context, packaged defaults) | 7 |
| | Total | | 68 |

PREDICTED Surefire line at the end of `bash scripts/test.sh`: `Tests run: 68, Failures: 0, Errors: 0, Skipped: 0` followed by
`BUILD SUCCESS` and `maven_exit_status=0`. The per-class lines are PREDICTED as 7, 15, 8, 8, 9, 14, 7 (order of classes in the
Maven output is not guaranteed). Two Spring contexts are started (one per distinct `@SpringBootTest` configuration); their
count and start time are UNVERIFIED.

## 3. How to run

```bash
# working directory: week-01
bash scripts/test.sh                                     # whole suite, summary and exit status
bash scripts/_mvn.sh test -Dtest=CsvImporterTest         # one class
bash scripts/_mvn.sh test -Dtest='SearchEquivalenceTest#pagesConcatenateToTheFullIndependentlyOrderedList'
bash scripts/_mvn.sh -q test -Dtest='*Test' -Dsurefire.failIfNoSpecifiedTests=false
```

`scripts/test.sh` first unsets every `BOOKNEST_*` variable in its own shell (so values from `.env` or an exported `BOOKNEST_ADMIN_TOKEN`,
`BOOKNEST_LAB_ENABLED` or `BOOKNEST_CACHE_MAX_ENTRIES` cannot change the defaults the tests assume; 17 section 8 item 6, FIXED static, not executed), then runs
`_mvn.sh test`, tees the output to `.run/results/test-<timestamp>.txt`, prints the Surefire summary lines and exits with Maven's status. Running Maven
directly (`bash scripts/_mvn.sh test`, an IDE) does NOT get this isolation: run `env | grep BOOKNEST` first. The first run needs internet (dependency download); afterwards Maven works offline
([02-SETUP.md](02-SETUP.md)). The Spring tests start their own server on a random port bound to `127.0.0.1`; no running
application is needed and port 20101 is not used. Surefire reports land in `target/surefire-reports/`.

## 4. Test-by-test catalogue

Notation: Type U = unit, I = integration, C = concurrency, N = negative (rejects bad input or unauthorised callers).

### 4.1 `SyntheticDataTest` (7)

| # | Method | Asserts | Type | Determinism |
|---|---|---|---|---|
| 1 | `generationIsDeterministic` | two calls of `books(500)` and `customers(100)` are equal (record equality) | U | pure function, no clock, no random |
| 2 | `producesTheSpecifiedFixtureSizes` | 10,000 books, 100 customers, 0 gives empty lists | U | fixed sizes |
| 3 | `idsAreDenseFromOneAndSkusAreFormatted` | id i+1 and SKU `BN-%06d` for all 10,000; first `BN-000001`, last `BN-010000`; customer ids 1..100 | U | exhaustive over the fixture |
| 4 | `numericFieldsStayInTheirDocumentedRanges` | year 1950..2024, price 799..4998, rating 20..50 for all 10,000 | U | exhaustive |
| 5 | `everyGenreAppearsAndCustomersPreferDifferentGenres` | the first 1,000 books cover all 8 genres; 100 customers cover all 8 favourite genres; names not blank | U | exhaustive |
| 6 | `negativeCountsAreRejected` | `books(-1)` and `customers(-1)` throw `IllegalArgumentException` | U, N | fixed |
| 7 | `titlesAndAuthorsHaveSearchableText` | tokens non-empty for 1,000 books; at least one title has both `of` and `the` | U | exhaustive |

### 4.2 `CsvImporterTest` (15)

`base` is a 20-book snapshot (ids 1..20, SKUs `BN-000001..BN-000020`, next id 21).

| # | Method | Asserts | Type | Notes |
|---|---|---|---|---|
| 1 | `acceptsValidRowsAndAssignsSequentialIds` | two rows accepted, ids 21 and 22, genre `science` parsed case-insensitively | U | |
| 2 | `rejectsAWrongOrMissingHeader` | `sku,title` header and the empty string throw `IllegalArgumentException` | U, N | |
| 3 | `honoursQuotedFieldsWithCommasAndDoubledQuotes` | `"Hello, World"` and `"Doe, ""Jo"""` parse to `Hello, World` and `Doe, "Jo"` | U | RFC 4180 subset |
| 4 | `ignoresALeadingByteOrderMark` | a leading U+FEFF is ignored, row accepted | U | spreadsheet export case |
| 5 | `acceptsWindowsLineEndings` | `\r\n` terminated records parse | U | |
| 6 | `skipsBlankLinesAndWhitespaceOnlyLines` | blank and space-only lines skipped, two rows accepted, none rejected | U | |
| 7 | `trimsNumericFields` | ` 2001 `, ` 1500 `, ` 40 ` parse to 2001, 1500, 40 | U | |
| 8 | `rejectsInvalidRowsWithAMessageEach` | eight invalid rows (unknown genre, year 1200, price -5, rating 9, bad sku, 6 fields, empty title, year `abc`) all rejected, eight messages with the expected text and record numbers | U, N | pins the message wording that S01-10 shows |
| 9 | `rejectsDuplicateSkusAgainstTheCatalogueAndWithinTheFile` | duplicate of seed SKU and duplicate within the file are rejected, first occurrence wins | U, N | idempotency rule |
| 10 | `anUnterminatedQuoteIsAnError` | message contains `unterminated` | U, N | |
| 11 | `reportsAtMostTenErrorsButCountsAllRejections` | 15 bad rows give `rejected` 15 and 10 messages | U, N | bounds response size |
| 12 | `tokenisingStopsOnceTheRowLimitIsExceeded` | 50,001 rows make `records(text, 50001)` throw "too many rows"; `parse` throws too | U, N | proves the parser aborts early (DoS guard) |
| 13 | `exactlyTheMaximumNumberOfRowsIsTokenisedAndParsed` | 50,000 rows tokenised (50,001 records with header), 50,000 rejected, none accepted | U | boundary value |
| 14 | `storeBumpsTheVersionOnlyWhenSomethingIsAccepted` | `CatalogStore(100, 0)`: first import accepted, version +1, totalBooks 101, id 101 present; second import 0 accepted, version unchanged; header-only import accepted 0 and version unchanged | U | snapshot semantics (ADR-004) |
| 15 | `storeRefusesAnImportThatWouldExceedTheCatalogueCeiling` | store with `MAX_BOOKS - 5` books refuses 10 more rows with a message containing `limit`; size and version unchanged | U, N | builds a snapshot of 199,995 books: time and memory are UNVERIFIED (17 section 8 item 15) |

### 4.3 `SearchEquivalenceTest` (8)

Snapshot of 2,000 synthetic books, both engines instantiated directly.

| # | Method | Asserts | Type | Notes |
|---|---|---|---|---|
| 1 | `enginesReturnIdenticalResultsForManyQueries` | 14 query texts (empty, single word, multi-word, upper case, punctuation, duplicates, extra spaces, digits, a two-letter token) each with limit 20 and 100: equal `total` and equal item lists | U | acceptance criterion "identical search results" |
| 2 | `enginesAgreeWithGenreFiltersAndPaging` | every genre with `garden` and with the empty query; offsets 5, 1,000 and 10,000; `of the` with FICTION limit 3 offset 1 | U | paging boundaries |
| 3 | `queriesThatShouldMatchActuallyMatch` | `garden` and `of the` give totals above 0; `zzzunknown` gives 0 and an empty page | U, N | guards against vacuous equality (both engines returning nothing) |
| 4 | `emptyQueryMatchesTheWholeCatalogue` | totals equal 2,000 for both engines; per-genre totals equal the independently counted number | U | |
| 5 | `resultsAreOrderedByRatingDescendingThenIdAscending` | page of `the` is non-increasing in rating and strictly increasing in id inside equal ratings | U | independent of engine code |
| 6 | `pagesConcatenateToTheFullIndependentlyOrderedList` | all pages of `the` (limit 100, offsets 0..10,000 step 100) concatenate to a list computed with an independent filter and comparator | U | oracle written in the test |
| 7 | `intersectOfSortedArraysIsCorrect` | six cases of the two-pointer merge: overlap, disjoint, empty on either side, identical, single element | U | |
| 8 | `searchQueryRejectsOutOfRangeValues` | limit 0 and 101, offset -1 and 10,001 throw; null text becomes `""` | U, N | |

### 4.4 `RecommendationCacheTest` (8)

| # | Method | Asserts | Type |
|---|---|---|---|
| 1 | `boundedCacheEvictsTheLeastRecentlyUsedEntry` | bound 3, four puts: size 3, `a` evicted, evictions 1 | U |
| 2 | `aGetRefreshesRecency` | after `get(a)`, the next put evicts `b` not `a` (access order) | U |
| 3 | `statisticsCountHitsMissesAndEvictions` | hits 1, misses 1, evictions 1, size 2, maxEntries 2, mode `bounded` | U |
| 4 | `clearEmptiesTheCacheAndResetsCounters` | size, hits, misses and evictions all 0 after `clear` | U |
| 5 | `constructorRejectsANonPositiveBound` | 0 and -1 throw | U, N |
| 6 | `leakyCacheGrowsWithoutBound` | 5,000 puts give size 5,000, evictions 0, maxEntries -1, `k0` still present (documents the flawed baseline) | U |
| 7 | `concurrentPutsNeverExceedTheBound` | 4 threads x 2,000 puts of unique keys released together by a `CountDownLatch`; after every put `stats().size()` is checked against the bound 50: zero violations; final size 50; evictions exactly 8,000 - 50 | C |
| 8 | `configurationHonoursModeAndGuardsTheLeakyBaseline` | `bounded` gives the bounded class; `leaky` with lab on gives the leaky class; `leaky` with lab off throws `IllegalStateException`; unknown mode throws | U, N |

### 4.5 `RecommendationServiceTest` (9)

Store of 1,000 books and 20 customers; cache bound 50; padding 16 bytes.

| # | Method | Asserts | Type |
|---|---|---|---|
| 1 | `firstCallMissesAndSecondCallHitsWithIdenticalItems` | miss then hit, 10 items equal, version 1, customer id echoed | U |
| 2 | `sessionAndLimitArePartsOfTheCacheKey` | a different session, limit or customer is a miss; four distinct keys stored | U |
| 3 | `resultsFollowTheDocumentedScoreAndTieBreak` | customers 1..5, limit 7: items equal an independently sorted list by `rating*10 + genre bonus 150 + max(0, year-2000)`, ties by lower id | U |
| 4 | `scoreIsIntegerRatingPlusGenreBonusPlusRecency` | 610, 460, 450, 600 for four hand-computed cases | U |
| 5 | `unknownCustomerIsA404` | `ApiException` with status 404 and code `customer_not_found` | U, N |
| 6 | `anImportChangesTheCatalogueVersionAndThereforeTheCacheKey` | after an import the same key is a miss and the version is 2 | U |
| 7 | `limitIsHonouredAndSmallCataloguesReturnEverything` | limits 1 and 50 honoured; a 3-book catalogue returns 3 with limit 10 and padding 0 | U |
| 8 | `manyDistinctSessionsNeverPushTheBoundedCacheAboveItsBound` | 300 distinct sessions: size 50, evictions 250 | U |
| 9 | `paddingMustBeWithinItsDocumentedRange` | -1 and 2,000,000 throw | U, N |

### 4.6 `BookNestApiTest` (14)

`@SpringBootTest(RANDOM_PORT)` with properties `booknest.admin.token=test-token-not-a-secret` (an obviously fake literal, not a
secret), `booknest.lab.enabled=true`, `booknest.seed.books=2000`. One shared Spring context for all 14 tests; the port comes from
`${local.server.port}` (check C-03). `java.net.http.HttpClient` over HTTP/1.1, 127.0.0.1.

| # | Method | Asserts | Type |
|---|---|---|---|
| 1 | `searchUsesTheIndexedEngineByDefault` | 200, body contains `"engine":"indexed"`, total above 0 | I |
| 2 | `linearEngineOverrideWorksInLabModeAndMatchesTheIndexedEngine` | `engine=linear` gives 200 and `"engine":"linear"`; the totals are equal; the two bodies are byte-identical after renaming the engine field; `engine=bogus` gives 400 | I, N |
| 3 | `numericParametersAreValidated` | `limit=0`, `limit=101`, `offset=-1`, `offset=10001`, `limit=abc` all 400; body contains `"error":"invalid_parameter"` for `limit=0` | I, N |
| 4 | `genreAndQueryLengthAreValidated` | unknown genre 400; `genre=fiction` 200; `q` of 101 chars 400; 100 chars 200 | I, N |
| 5 | `bookLookupByIdFindsAndMisses` | `/books/1` 200 with `BN-000001`; `/books/999999999` 404 with `book_not_found`; `/books/abc` 400 | I, N |
| 6 | `recommendationsAreCachedAndValidated` | miss then hit; customer 99999 gives 404 `customer_not_found`; `session=bad%20session` 400; `limit=51` 400; missing `customerId` 400 | I, N |
| 7 | `cacheStatisticsShowTheBoundedCache` | `/cache/stats` 200 with `"mode":"bounded"` and `"maxEntries":500` (depends on the default `max-entries`; protected by `test.sh` unsetting `BOOKNEST_*`, not by a direct Maven run, 17 section 8 item 6) | I |
| 8 | `adminEndpointsRequireTheToken` | import and cache-clear without token or with a wrong token give 401 | I, N |
| 9 | `importAddsBooksAndReimportIsHarmless` | `text/csv; charset=utf-8` import (media type with a parameter is accepted): 200, `accepted` 1; re-import: accepted 0 and rejected 1; the new book is searchable (`SKU API-1`) | I |
| 10 | `importRefusesBadMediaTypesAndBadHeaders` | `application/json` and `text/csvx` give 415 (the media type must be exactly `text/csv`, parameters allowed); bad header gives 400 with `invalid_csv`. No test sends invalid UTF-8 bytes: the 400 "body is not valid UTF-8" path is untested (pending P-19) | I, N |
| 11 | `importRefusesABodyOverFiveMebibytes` | 5 MiB + 1 byte gives 413 with `payload_too_large` | I, N |
| 12 | `cacheClearEmptiesTheCache` | one recommendation, then authorised clear returns `"status":"cleared"`, then `"size":0` | I |
| 13 | `labEndpointsWorkAndEnforceTheirCaps` | `allocate` 640 KiB, `cpu?n=20` gives fib 6765, `contend?holdMs=1`; caps: `kb=1024&count=1000`, `kb=0`, `n=41`, `holdMs=201` give 400 | I, N |
| 14 | `errorBodiesNeverLeakInternals` | unknown path, bad parameters, 404s, `POST /books`, import without token all return 4xx and the body contains none of `Exception`, `at com.`, `java.`; unknown path is 404 and `POST /books` is 405 | I, N |

### 4.7 `SecureDefaultsApiTest` (7)

`@SpringBootTest(RANDOM_PORT)` with no properties: the packaged `application.properties` defaults only.

| # | Method | Asserts | Type |
|---|---|---|---|
| 1 | `adminEndpointsAreDisabledWhenNoTokenIsConfigured` | import and cache clear without a token give 503; body contains `admin_disabled` | I, N |
| 2 | `adminEndpointsStayClosedEvenWhenATokenIsPresented` | a presented token (`anything`) still gives 503 while the configured token is empty | I, N |
| 3 | `labEndpointsDoNotExistByDefault` | `/lab/allocate`, `/lab/cpu`, `/lab/contend` give 404 (the `@ConditionalOnProperty` bean is absent) | I, N |
| 4 | `theEngineOverrideIsRefusedWithoutLabMode` | `engine=linear` and `engine=indexed` give 400; plain search 200 | I, N |
| 5 | `sensitiveActuatorEndpointsAreNotExposed` | `/actuator/env`, `heapdump`, `threaddump`, `beans` give 404 | I, N |
| 6 | `healthIsExposedAndReportsUp` | `/actuator/health` 200 with `"status":"UP"` | I |
| 7 | `theServerIsBoundToTheLoopbackAddress` | the resolved property `server.address` equals `127.0.0.1` | I |

Test 7 asserts the configured value, not the socket: it cannot detect a bind to another interface that ignores the property
(that is what the `lsof` inspection on the Mac is for, see section 9; the automated gap is pending test P-21 and 17 section 8 item 42).

## 5. Determinism

| Source of non-determinism | Present? | Handling |
|---|---|---|
| random numbers | no | `SyntheticData` is a pure function of the index; the tests contain no `Random` |
| wall-clock time | no | no test reads a clock or sleeps; the only waits are `Future.get(60 s)` and HTTP timeouts as hang guards |
| thread scheduling | one test | `concurrentPutsNeverExceedTheBound` asserts an invariant that holds for every interleaving (per-operation `synchronized`) and an exact final state independent of interleaving (unique keys) |
| network ports | yes (random) | `RANDOM_PORT` plus `local.server.port`; no fixed port, so the tests work while an app runs on 20101 |
| shared mutable state | yes (integration) | the shared context of `BookNestApiTest` is mutated by imports and cache calls; each test uses its own SKU or session label; tests are independent of order today (17 section 8 item 16) |
| environment | yes | relaxed binding reads `BOOKNEST_*` environment variables; an exported `BOOKNEST_ADMIN_TOKEN`, `BOOKNEST_CACHE_MAX_ENTRIES` or `BOOKNEST_LAB_ENABLED` would change the packaged defaults the tests rely on. `scripts/test.sh` unsets every `BOOKNEST_*` variable before Maven runs (17 section 8 item 6, FIXED static, not executed; no automated test of this, P-22); a direct `_mvn.sh test` or IDE run is NOT protected: run `env | grep BOOKNEST` first |
| hash iteration order | no | the index and the comparators define total orders; tests compare ordered lists |
| JIT or GC timing | no | no timing assertions |

Run the suite twice and compare the two Surefire summaries; any difference is a determinism bug (record it in the results template,
section 12).

## 6. Negative-test catalogue

| Input or situation | Expected | Test |
|---|---|---|
| wrong or missing CSV header | `IllegalArgumentException` / 400 `invalid_csv` | `CsvImporterTest` 2, `BookNestApiTest` 10 |
| unterminated quote | exception / 400 | `CsvImporterTest` 10 |
| row with wrong field count, bad genre, bad year, price, rating, SKU, empty title | row rejected with a message, other rows still accepted | `CsvImporterTest` 8, S01-10 |
| duplicate SKU (file or catalogue) | rejected | `CsvImporterTest` 9, `BookNestApiTest` 9 |
| more than 50,000 rows | aborted during tokenising | `CsvImporterTest` 12 |
| import that would exceed 200,000 books | exception, state unchanged | `CsvImporterTest` 15 |
| body above 5 MiB | 413 | `BookNestApiTest` 11 |
| media type other than exactly `text/csv` (parameters such as `charset` allowed) | 415 | `BookNestApiTest` 10 (accepted form: `BookNestApiTest` 9) |
| body that is not valid UTF-8 | 400 `invalid_csv` "body is not valid UTF-8" | none yet (pending P-19) |
| no token while admin configured | 401 | `BookNestApiTest` 8 |
| any token while admin not configured | 503 | `SecureDefaultsApiTest` 1, 2 |
| lab endpoint in default mode | 404 | `SecureDefaultsApiTest` 3 |
| engine override in default mode | 400 | `SecureDefaultsApiTest` 4 |
| lab endpoint caps | 400 | `BookNestApiTest` 13 |
| unknown customer, book, path | 404 with stable error codes | `RecommendationServiceTest` 5, `BookNestApiTest` 5, 6, 14 |
| invalid `limit`, `offset`, `genre`, `q`, `session` | 400 `invalid_parameter` | `BookNestApiTest` 3, 4, 6, `SearchEquivalenceTest` 8 |
| wrong HTTP method | 405 without internals | `BookNestApiTest` 14 |
| cache bound of 0 or less; padding out of range; unknown cache mode; leaky without lab | exception at construction (the application refuses to start) | `RecommendationCacheTest` 5, 8, `RecommendationServiceTest` 9 |
| negative fixture sizes | `IllegalArgumentException` | `SyntheticDataTest` 6 |
| sensitive actuator endpoints | 404 | `SecureDefaultsApiTest` 5 |

## 7. Concurrency coverage and its honest limits

Covered: the bounded cache bound under four writer threads (section 4.4 item 7).

Not covered by any automated test (pending, section 10): readers observing a consistent snapshot while an import swaps it
(INV-15; `CatalogStore` publishes through one volatile reference; the argument rests on the Java Memory Model, not on a test; pending stress test P-01, 17 section 8 items 41 and 43); two
simultaneous imports of the same SKU (the `synchronized` method serialises them, so exactly one is accepted); concurrent
`get` and `put` interleavings of the bounded cache (the test uses puts and `stats()`, not mixed reads); the leaky cache under
concurrency; virtual-thread request handling (`--vthreads`); lock contention (it is a scenario, S01-05, not a test).

A passing run of `concurrentPutsNeverExceedTheBound` does not prove thread safety: it samples interleavings. The stronger
argument is structural: every public method of `BoundedRecommendationCache` is `synchronized` on the same monitor, so the
operations are atomic with respect to each other.

## 8. Scripted assertions as automated tests

Scenarios S01-01 .. S01-10 contain 6, 3, 4, 6, 2, 4, 56, 8, 3 and 12 assertions respectively (counted per run; S01-07 is 4 per query
for 14 queries since the review round: two numeric-total checks, total equal, ordered ids equal; it was 28 when it had only the last two).
Every scenario that starts the server guards the `start.sh` call (`|| { echo "start.sh failed"; exit 1; }`), but the scenario body still
runs inside `{ ... } 2>&1 | tee ... || status=$?`, where `set -e` is ignored (17 section 8 item 38). They run only with a real server or JVM tools on the Mac. They use the helpers in `scripts/lib.sh`
(`assert_eq`, `assert_ge`, `assert_le`, `assert_lt`, `assert_float_ge`, `assert_contains`, `assert_file_contains`, `finish_assertions`)
and print `ASSERTIONS: pass=P fail=F` and `RESULT: PASS|FAIL`. The detailed list is in [09-SCENARIOS.md](09-SCENARIOS.md). Weaknesses:
vacuous equality when both extracted values are empty, still open in S01-04 (17 section 8 item 7; S01-07 now proves its totals are numeric), the
weak S01-02 comparison that passes at 0 versus 0 (item 10) and the layout-dependent `jfr print` parsing behind S01-04 assertion 6
(the 5-frame truncation, item 1, and the S01-08 guard run, item 2, were fixed in code: static, not executed).

## 9. Complementary non-automated checks

| Check | Command | Purpose |
|---|---|---|
| bind address | `lsof -nP -iTCP:20101 -sTCP:LISTEN` while the app runs; PREDICTED local address `127.0.0.1:20101` | `SecureDefaultsApiTest` 7 asserts the property only (17 section 8 item 42; pending P-21) |
| no token on a command line | `ps eww -p "$(sed -n '1p' .run/booknest.pid)" \| grep -c BOOKNEST_ADMIN_TOKEN` prints a count, not the value (C-13) | proves the token is in the environment, not in `ps` arguments |
| script syntax | `/bin/bash -n scripts/*.sh scenarios/*.sh` (C-09) | catches bash 3.2 syntax errors |
| dependency listing | `bash scripts/_mvn.sh dependency:tree` (C-01) | confirms the resolved Boot artifacts |

## 10. Pending tests (P-01 to P-23)

None of these exists yet. Each states why it matters and the shape of the test.

| ID | Pending test | Why | Shape |
|---|---|---|---|
| P-01 | Snapshot consistency under concurrent import (the concurrent snapshot-swap stress test; covers INV-15 "a reader never sees a half-applied import", 17 section 8 items 41, 43) | the central design claim (ADR-004) has no automated test | N reader threads call `snapshot()` and assert `size()` is one of the legal values and `books()` matches `byId` while a writer imports batches; deterministic with a latch and bounded iterations |
| P-02 | Two concurrent imports of the same SKU | serialisation of writers | two threads released by a latch; assert `accepted` totals exactly 1 |
| P-03 | `LoadGenerator` unit tests (covers INV-14 "the load generator sends requests only to loopback hosts", 17 section 8 item 43) | `requireLoopback`, `expand`, percentile arithmetic are untested and security relevant | package-private access: reject `http://example.com`, `https://127.0.0.1`, `http://user@127.0.0.1`, accept `127.0.0.1`, `localhost`, `[::1]`; `expand` with `{n}` and `{c}` |
| P-04 | `Cli` parser tests | strict option parsing is untested | unknown option, missing value, out-of-range integer, flag handling |
| P-05 | Load generator against a stub server | validates the coordinated-omission claim and the timeout accounting (17 section 8 items 3, 4; `percentiles_optimistic` is now printed for dropped arrivals, timeouts and connection errors) | in-process `HttpServer` that stalls for 1 s; assert open-mode p99 is at least 0.5 s, that `timeouts` is counted and that `percentiles_optimistic=true` is printed |
| P-06 | `ApiExceptionHandler` 500 path | the generic 500 body and the absence of internals for unexpected exceptions is untested | test-only controller that throws; assert body `internal_error` |
| P-07 | Actuator metric names and JSON shape | scripts parse `jvm.memory.used` JSON by regex (C-06, C-10) | integration test fetching the metric and matching the regex used in `lib.sh` |
| P-08 | Virtual-thread variant of `BookNestApiTest` | `--vthreads` is a documented switch with no test (C-16) | same class with `spring.threads.virtual.enabled=true` and an assertion on the thread type in a lab-only echo, or on `jdk.VirtualThreadStart` |
| P-09 | Property-based equivalence of the two engines | 14 fixed queries sample a small space | seeded pseudo-random queries from the fixture vocabulary, thousands of cases, fixed seed so the run is deterministic |
| P-10 | Bounded cache mixed read/write concurrency | only puts are exercised concurrently | threads mix `get` and `put`; assert size bound, `hits + misses` equals the number of gets |
| P-11 | `OomDrill` and `GcWorkload` argument tests | argument validation and the guard budget (17 section 8 item 2: 256 KiB blocks, budget = min(limit, quarter of the max heap)) are untested | run `main` with a bad argument in a child process; assert exit 2; run `OomDrill --guard` in a child with `-Xmx64m` and assert `guard_stopped=true`, `oom_caught=false`, `guard_budget_mib` about 16 |
| P-12 | Shell script tests | scripts hold real logic (`stop.sh` pid check, `reset.sh` path guard, `.env` parsing) | `bats` or `shellcheck` on the Mac; fixture `.env` files with hostile values; path-traversal arguments |
| P-13 | JFR parser test | `jfr-hotspots.sh` parses an unverified text layout (C-05) | commit a tiny recording or a captured `jfr print` text as a fixture and assert the parsed output |
| P-14 | Admin token timing test | constant-time comparison is asserted only by code reading | statistical test with many samples; flaky by nature, so keep it out of the default suite |
| P-15 | Header-size and request-size limits | Tomcat limits are assumed, not tested | oversize header gives 400 or 431 |
| P-16 | Actuator `health` with `show-details=never` | no detail leakage test | assert the health body is exactly `{"status":"UP"}` plus group fields allowed |
| P-17 | Import with CSV formula-prefix values | abuse case A-07 in [12-SECURITY.md](12-SECURITY.md) | assert the stored title is unchanged and document the export-side neutralisation |
| P-18 | Memory-bounded leak test | the leak scenario is script-level only | run a small JVM with a tiny heap in a child process and assert the leaky variant throws `OutOfMemoryError` and the bounded one does not (slow; mark as an optional profile) |
| P-19 | Strict UTF-8 import decoding (new; `BookNestApiTest` has no such test: its only `charset` use is the accepted `text/csv; charset=utf-8` in test 9) | `AdminController` decodes with `CodingErrorAction.REPORT`; invalid bytes must give 400 `invalid_csv` "body is not valid UTF-8", not a replacement-character import (17 section 8 items 32, 46) | in `BookNestApiTest` (valid token, `text/csv`): POST the bytes `0xC3 0x28` and a truncated multi-byte sequence as a raw `byte[]` body; assert 400, body contains `invalid_csv` and `not valid UTF-8`, and the catalogue version is unchanged; also assert a valid non-ASCII title still imports; assert `text/csv;charset=UTF-8` is accepted and `text/csv-x` is 415 |
| P-20 | `LoadGenerator` measured-window accounting | statuses, timeouts and connection errors are counted only for requests inside the measured window; `sent` counts everything; `percentiles_optimistic=true` appears when `dropped > 0` or `timeouts + connection_errors > 0`; `throughput_rps` is `measured_completed / measured_seconds` (17 section 8 items 3, 4, 36); `dropped` is currently counted for the warm-up too (item 47, OPEN) | refactor `report` to be testable or run `main` in a child process against an in-process stub server: with `--warmup` above 0 and a stub that fails only during warm-up, assert `errors=0` and no `percentiles_optimistic`; with a stub that times out inside the window, assert `timeouts` above 0 and `percentiles_optimistic=true`; output parsed with `Locale.ROOT` expectations |
| P-21 | Real-socket loopback bind | `SecureDefaultsApiTest` 7 asserts the property `server.address`, not the listening socket (17 section 8 item 42) | with the packaged defaults on a random port, enumerate the host's non-loopback IPv4 addresses (`NetworkInterface`) and assert a `Socket` connect to each address and the server port is refused (skip the test when the host has none); assert a connect to `127.0.0.1` succeeds |
| P-22 | `test.sh` environment isolation | `scripts/test.sh` unsets every `BOOKNEST_*` variable before Maven so `.env` or exported values cannot leak into the tests (17 section 8 items 6, 46) | shell test on the Mac (bats or a plain script): export `BOOKNEST_CACHE_MAX_ENTRIES=7` and `BOOKNEST_ADMIN_TOKEN=x`, run a wrapper that stubs `_mvn.sh` to print `env`, and assert no `BOOKNEST_` variable is present; also a negative run that bypasses `test.sh` to show the leak exists |
| P-23 | Shell helper behaviour | `is_int` strictness, `wait_ready` returning 1 at once when the JVM is gone, `thread-dump.sh --json` refusing a PID other than the BookNest pid, `start.sh --heap` / `gc-compare.sh --heap` digit limits (17 section 8 items 8, 31, 33) | `bats` (or `shellcheck` plus a plain script) on the Mac: `is_int` accepts `0`, `-5`, rejects `''`, `-`, `5-`, `1.5`, `abc`; `--heap 123456m` and `--heap 512` are refused; a stale pid file makes `wait_ready` return non-zero without waiting 90 s |

Not applicable in Week 01 (with reasons): database locking and isolation tests (no database); duplicate-request retry tests beyond
CSV idempotency (no payment or reservation); contract tests across services (single service); end-to-end browser tests (no UI);
Testcontainers (ADR-013, no containers).

## 11. Verification commands (for check C-03)

```bash
# working directory: week-01
grep -rho '@Test' src/test/java | wc -l
# PREDICTED: 68
for f in $(find src/test/java -name '*Test.java' | sort); do printf '%s %s\n' "$(grep -c '@Test' "$f")" "$f"; done
# PREDICTED counts: 7 SyntheticDataTest, 15 CsvImporterTest, 8 SearchEquivalenceTest, 8 RecommendationCacheTest, 9 RecommendationServiceTest, 14 BookNestApiTest, 7 SecureDefaultsApiTest
bash scripts/test.sh
grep -E 'Tests run:' .run/results/test-*.txt | tail -n 10
```

## 12. Results template (blank)

| Run | Date | Machine | JDK | `Tests run` | Failures | Errors | Skipped | Wall time | Notes |
|---|---|---|---|---|---|---|---|---|---|
| 1 | | | | | | | | | |
| 2 | | | | | | | | | |

| Class | Predicted | Observed |
|---|---|---|
| SyntheticDataTest | 7 | |
| CsvImporterTest | 15 | |
| SearchEquivalenceTest | 8 | |
| RecommendationCacheTest | 8 | |
| RecommendationServiceTest | 9 | |
| BookNestApiTest | 14 | |
| SecureDefaultsApiTest | 7 | |

## 13. Mutation thinking: which test notices which defect

| If someone breaks ... | The first test to fail (PREDICTED) |
|---|---|
| `Tokens.isWordChar` accepts digits only | `SyntheticDataTest` 7, then `SearchEquivalenceTest` 3 |
| ordering tie-break (`SearchOrdering`) | `SearchEquivalenceTest` 5 and 6 |
| `IndexedBookSearch.intersect` | `SearchEquivalenceTest` 7, then 1 |
| `removeEldestEntry` | `RecommendationCacheTest` 1, 7 |
| recency flag of the `LinkedHashMap` (`accessOrder`) | `RecommendationCacheTest` 2 |
| cache key without `version` | `RecommendationServiceTest` 6 |
| cache key without `session` | `RecommendationServiceTest` 2 |
| score formula | `RecommendationServiceTest` 3, 4 |
| `AdminAuth` returns early for an empty token | `SecureDefaultsApiTest` 1, 2 |
| `MessageDigest.isEqual` replaced by `equals` | no test (P-14); code review only |
| `@ConditionalOnProperty` removed from `LabController` | `SecureDefaultsApiTest` 3 |
| `management.endpoints.web.exposure.include` widened | `SecureDefaultsApiTest` 5 |
| body cap raised | `BookNestApiTest` 11 |
| row limit raised | `CsvImporterTest` 12, 13 |
| `ApiExceptionHandler` returns exception text | `BookNestApiTest` 14 |

## 14. Limitations (summary)

- No test measures performance; scripted scenarios assert direction only and their thresholds are predictions (17 section 8 item 23).
- Spring Boot 4.0.0 behaviour (package locations, `local.server.port`, error handling of unknown paths and wrong methods) is UNVERIFIED
  (C-01, C-03, C-15); the first Maven run on the Mac decides whether the suite compiles.
- The environment can change defaults (section 5); run the suite in a clean shell.
- `CsvImporterTest` 15 builds a snapshot of about 200,000 books: expect noticeable time and heap use (UNVERIFIED).
- Test classes exercise `CatalogStore` through its public API only; the volatile publication guarantee is an argument, not a test.
- No code coverage tool is configured (no JaCoCo); coverage is argued by the matrix in [01-REQUIREMENTS.md](01-REQUIREMENTS.md).
- Two invariants have no automated test: INV-14 (loopback-only load generator, pending P-03) and INV-15 (no half-applied import, pending stress test P-01); see
  [01-REQUIREMENTS.md](01-REQUIREMENTS.md) and 17 section 8 items 41-43. The loopback bind test asserts the property, not the socket (P-21).
- Behaviour changed in the review round (strict UTF-8 400, measured-window accounting, `test.sh` isolation) is untested (P-19, P-20, P-22); a FIXED entry in
  17 section 8 means "fix present in the code, static, not executed", not "covered by a test".
