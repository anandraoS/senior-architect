# Week 01 - BookNest: a JVM performance laboratory

Status: GENERATED / NOT EXECUTED. This project and every document in it were written as text on a restricted machine.
Nothing was compiled, tested or run. Every number below is labelled PREDICTED, ILLUSTRATIVE, ESTIMATE or UNVERIFIED;
every measurement table is blank until you fill it on your own machine.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/`
([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md),
[LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md), [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md),
[SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md),
[TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)).

## 1. The business story (fictional)

BookNest is an invented online bookstore. Customers search the catalogue and look at personalised recommendations. An
administrator keeps the catalogue current by importing CSV files exported from a spreadsheet. The company is small, the
service is one Java process, and the catalogue (10,000 synthetic books, 100 synthetic customers) lives in memory.

The business problem is not the features, which are deliberately small. The problem is that the service has the classic
performance and reliability diseases of a young Java back end, and the team has to learn to see them, name them and fix them
with evidence rather than folklore:

| Symptom the business would notice | Hidden cause planted in the lab | What the lab teaches |
|---|---|---|
| "It works for a week, then falls over" | A recommendation cache whose key contains a client-controlled `session` value and has no size bound | Heap retention, heap after GC, bounded LRU cache |
| "Search got slow when traffic doubled" | A search that re-tokenises every book on every query | CPU profiling with JFR, algorithmic complexity, inverted index |
| "Latency is spiky but CPU is fine" | Large short-lived allocations, GC activity | Allocation rate, young collections, G1 versus generational ZGC |
| "The server looks idle but is slow" | One long `synchronized` section | Thread dumps, BLOCKED threads, contention |
| "The process died with OutOfMemoryError" | Unbounded retention in a small heap | Controlled OOM in a disposable JVM, heap dump hygiene, memory guards |
| "Which collection should I use?" | Folklore about ArrayList and HashMap | Choosing by access pattern, honest micro-benchmarking limits |
| "An import broke the catalogue" | Unvalidated bulk input | Validation, idempotency, access control, secure defaults |

Everything is simulated: money is integer minor units of an invented currency, names are invented, and no external system
is called.

## 2. Architecture summary

One Spring Boot 4.0.0 (pinned, UNVERIFIED) application on Java 21, Spring MVC on platform threads by default
(`--vthreads` switches to virtual threads), bound to `127.0.0.1:20101` (rule `20000 + week*100 + 1`). No database, no
containers, no message broker.

```mermaid
flowchart LR
    C["Customer client (curl or LoadGenerator)"] -->|"GET /books, /books/{id}, /recommendations, /cache/stats"| API["REST controllers (Spring MVC)"]
    A["Administrator (curl with X-Admin-Token)"] -->|"POST /admin/import, /admin/cache/clear"| ADM["Admin controller and token check"]
    API --> ST["CatalogStore: one volatile reference"]
    ADM --> ST
    ST --> SN["CatalogSnapshot: immutable books, id map, SKU set, inverted index"]
    API --> SE["Search engines: indexed (default), linear (lab-only baseline)"]
    SE --> SN
    API --> RS["RecommendationService: integer score, bounded min-heap"]
    RS --> SN
    RS --> RC["RecommendationCache: bounded LRU (default) or leaky (lab-only)"]
    ADM --> RC
    L["Lab endpoints /lab/* (only with booknest.lab.enabled=true)"] --> API
    O["Operator tools: jcmd, jfr, GC log, scripts/*.sh"] -.->|"observe"| API
```

The three design ideas the whole week hangs on:

1. **Immutable snapshot, copy-on-write.** `CatalogSnapshot` never changes after construction. `CatalogStore` publishes a
   new one through a single `volatile` field; writers are `synchronized`, readers take no lock (ADR-004).
2. **One tokenizer, one ordering.** `Tokens` feeds the linear search, the inverted index and the query parser;
   `SearchOrdering` (rating descending, id ascending) is shared. Identical results are a property of the code, not of luck
   (ADR-005).
3. **A flaw and its fix side by side.** `LinearBookSearch` and `LeakyRecommendationCache` are intentional flawed baselines,
   reachable only in lab mode; `IndexedBookSearch` and `BoundedRecommendationCache` are the production behaviour
   (ADR-005, ADR-006).

Full detail: [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md).

## 3. Endpoints

| Method and path | Purpose | Notes |
|---|---|---|
| `GET /books?q=&genre=&limit=&offset=` | Search by text and genre, paged | `limit` 1..100 (default 20), `offset` 0..10,000, `q` at most 100 characters; `engine=linear\|indexed` only in lab mode |
| `GET /books/{id}` | One book | 404 `book_not_found` when absent |
| `GET /recommendations?customerId=&limit=&session=` | Top books for a customer | `limit` 1..50 (default 10); `session` matches `[A-Za-z0-9_-]{1,64}`, default `default` |
| `GET /cache/stats` | Cache mode, hits, misses, evictions, size, bound | Evidence for the bounded-size acceptance criterion |
| `POST /admin/import` | CSV catalogue import | Header `X-Admin-Token`; `Content-Type: text/csv`; at most 5 MiB and 50,000 rows |
| `POST /admin/cache/clear` | Empty the cache and reset its counters | Header `X-Admin-Token` |
| `GET /lab/allocate`, `/lab/cpu`, `/lab/contend` | Controlled allocation, CPU and lock contention | Exist only with `booknest.lab.enabled=true`, otherwise 404 |
| `GET /actuator/health`, `/actuator/metrics` | Health and metrics | Nothing else is exposed |

## 4. Prerequisites

Target machine: Apple Silicon MacBook Air (M1, 16 GB RAM, 256 GB SSD), macOS, system bash 3.2. Week 01 needs no container
runtime and no database (see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md), section 3). The step-by-step
installation and verification is in [docs/02-SETUP.md](docs/02-SETUP.md).

| Tool | Version | Purpose | Check |
|---|---|---|---|
| Java JDK | 21 (LTS) | Build and run; supplies `jcmd` and `jfr` | `java -version` |
| Maven | 3.9.x | Build, test | `mvn -v` |
| curl | any recent | Requests and scripted assertions | `curl --version` |
| bash | 3.2 or newer | All scripts (bash 3.2 compatible) | `bash --version` |
| `jcmd`, `jfr` | from the same JDK 21 | Thread dumps, GC runs, JFR inspection | `jcmd -h`, `jfr help` |
| Git | optional | Version control | `git --version` |

Resources (ESTIMATE, not measured): the application heap is 512 MiB by default; the GC comparison runs two 512 MiB JVMs one
after the other; the OOM drill JVM is capped at 64 MiB. Allow about 1 GiB of free RAM for any single experiment and a few
hundred MiB of disk for `.run/` (JFR files, GC logs, one heap dump) plus the Maven repository download on the first build.

## 5. Quick start

All commands run from the `week-01` folder. The parent folder name contains a space, so quote the path; replace the
placeholder with the place where you copied the repository.

```bash
cd "/path/to/senior -architect/senior-architect/week-01"
```

Optional, once (scripts are invoked with `bash`, so this is not required):

```bash
chmod +x scripts/*.sh scenarios/*.sh
```

### 5.1 Check the tools

```bash
java -version
mvn -v
curl --version
jcmd -h
jfr help
```

Predicted: `java -version` reports `21.x`; `mvn -v` shows Maven 3.9.x running on Java 21. If `mvn -v` reports another Java,
see [docs/02-SETUP.md](docs/02-SETUP.md) section 6 (a stale `JAVA_HOME` is the usual cause). The scripts never read or set
`JAVA_HOME`; they require `java` on `PATH` to be version 21 and stop with a clear message otherwise.

### 5.2 Run the tests (no running application needed)

```bash
bash scripts/test.sh
```

The first run needs internet access so Maven can download the pinned dependencies. Expected tail (PREDICTED, not measured):

```text
[INFO] Tests run: 68, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
maven_exit_status=0
```

Predicted per-class counts: `SyntheticDataTest` 7, `CsvImporterTest` 15, `SearchEquivalenceTest` 8,
`RecommendationCacheTest` 8, `RecommendationServiceTest` 9, `BookNestApiTest` 14, `SecureDefaultsApiTest` 7 (total 68;
recounted from the source). If the total differs, that is verification check C-03 in
[docs/17-VERIFICATION.md](docs/17-VERIFICATION.md). The output is also saved under `.run/results/`.

### 5.3 Start the application

```bash
bash scripts/start.sh
```

Predicted output (the build line appears only when `target/booknest.jar` is missing; the process id will differ):

```text
[booknest] target/booknest.jar is missing: building it (needs Maven and, on the first run, internet access)
[booknest] starting: heap=512m gc=g1 lab=false leaky=false virtual-threads=false port=20101
[booknest] ready: http://127.0.0.1:20101  (pid 12345, log .run/logs/booknest.log)
[booknest] admin token file: .run/admin-token (mode 600; never printed; delete the .run folder when finished)
```

A random admin token is generated for every run and stored only in `.run/admin-token`. It is handed to the JVM through the
environment, never on a command line, and never printed.

### 5.4 Look around

```bash
bash scripts/health.sh
```

Predicted: three lines beginning `GET /actuator/health ->`, `GET /cache/stats ->`, `GET /books?q=garden&limit=2 ->`, and
the final line `HEALTHY`. The health body contains `"status":"UP"`.

```bash
curl -s "http://127.0.0.1:20101/books/1"
```

Predicted (derived by hand from the deterministic generator, exact up to JSON formatting):

```json
{"id":1,"sku":"BN-000001","title":"The Silent Garden","author":"Ada Archer","genre":"FICTION","year":1950,"priceMinor":799,"ratingTenths":20}
```

```bash
curl -s "http://127.0.0.1:20101/books?q=garden+river&limit=3"
```

Predicted shape (ILLUSTRATIVE values): `{"total":N,"limit":3,"offset":0,"engine":"indexed","catalogVersion":1,"items":[...]}`
with at most three books ordered by `ratingTenths` descending then `id` ascending.

```bash
curl -s "http://127.0.0.1:20101/recommendations?customerId=1&session=demo-1"
curl -s "http://127.0.0.1:20101/recommendations?customerId=1&session=demo-1"
curl -s "http://127.0.0.1:20101/cache/stats"
```

Predicted: the first response has `"cacheHit":false`, the second `"cacheHit":true`, and the statistics read
`{"mode":"bounded","hits":1,"misses":1,"evictions":0,"size":1,"maxEntries":500}`.

Import 100 new books (the token is read from the file and handed to curl through standard input, never as an argument):

```bash
bash scripts/seed.sh --import
```

Predicted: `{"accepted":100,"rejected":0,"errors":[],"totalBooks":10100}`. Running it a second time is harmless and
predicted to report `"accepted":0,"rejected":100` (duplicate SKUs are rejected) with at most ten error messages.

### 5.5 Stop

```bash
bash scripts/stop.sh
```

Predicted: `[booknest] stopping pid 12345 (SIGTERM)` then `[booknest] stopped`. The script is idempotent and only signals the
pid recorded in `.run/booknest.pid` after confirming that it is a `booknest.jar` process; it never uses `pkill`.

## 6. Scenarios

Ten scripted scenarios, each starting and stopping its own application instance and bounded in time. A scenario exits 0 for
PASS and non-zero for FAIL; a PASS means the scripted assertions held on that run on that machine, not a performance claim.

```bash
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S01-07
bash scripts/run-scenario.sh all
```

`list` is predicted to print ten lines, one per scenario:

| ID | Title (from the scenario script header) | Needs |
|---|---|---|
| S01-01 | Bounded memory leak - unbounded cache versus bounded LRU cache | `curl`, `jcmd` optional |
| S01-02 | Allocation pressure - garbage-collection activity under a light and a heavy allocation rate | lab mode |
| S01-03 | GC comparison - G1 versus generational ZGC on the same bounded heap | no server |
| S01-04 | CPU hotspot - linear search versus inverted-index search, found with JFR | `jfr`, lab mode |
| S01-05 | Thread dump - threads BLOCKED on one monitor | `jcmd`, lab mode |
| S01-06 | JFR allocation analysis - who allocates the memory | `jfr`, lab mode |
| S01-07 | Search equivalence over HTTP - linear scan and inverted index must return identical results | lab mode |
| S01-08 | Controlled OutOfMemoryError in a disposable 64 MiB JVM, and the guard that prevents it | no server |
| S01-09 | ArrayList scan versus HashMap lookup (and ArrayList by index) - choose by access pattern | no server |
| S01-10 | Administrator CSV import - validation, idempotency and access control | admin token |

Each scenario ends with the lines `ASSERTIONS: pass=N fail=M` and `RESULT: PASS` or `RESULT: FAIL`, and saves its output under
`.run/results/`. Predicted assertion counts (from the scripts): S01-07 produces 56 (four per query for 14 queries, including
two "total is numeric" checks), S01-10 produces 12, S01-09 produces 3, S01-08 produces 8. The full catalogue of scenarios, with fault injection, expected
evidence, recovery and cleanup, is [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md). Run them one at a time at first and only
after `bash scripts/test.sh` passes.

Individual tools, for experiments outside the scenarios:

```bash
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden' --users 4 --duration 10
bash scripts/load.sh --url 'http://127.0.0.1:20101/books?q=garden' --mode open --rate 50 --duration 10
bash scripts/gc-compare.sh --seconds 10 --heap 512m
bash scripts/lookup-bench.sh
bash scripts/oom-drill.sh
bash scripts/thread-dump.sh
bash scripts/jfr-hotspots.sh .run/logs/s0104.jfr cpu
```

The load generator refuses any target that is not loopback. Percentiles it prints cover completed requests only; the line
`percentiles_optimistic=true` appears when arrivals were dropped or any request timed out or failed to connect, because those
requests have no latency sample. Every count except `sent` covers the measured window only (warm-up excluded).

Argument forms worth knowing: `start.sh --heap` takes 1 to 5 digits plus `m` or `g` (`512m`, `2g`); `gc-compare.sh --heap` takes 1 to 4
digits plus `m` or `g` (`1g`); `start.sh --port N` is not persisted, so export `BOOKNEST_PORT=N` for every other script;
`thread-dump.sh --json` works only for the BookNest process that `start.sh` launched; `oom-drill.sh` prints keys such as
`max_heap_mib`, `retained_mib`, `oom_caught` and the guard run's `guard_*` lines. Details: [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md).

## 7. Safe handling of artefacts

JFR recordings and heap dumps may contain the process environment, and therefore the per-run admin token. Treat everything
under `.run/` as sensitive and delete it when finished. The reset is destructive and opt-in:

```bash
bash scripts/reset.sh --yes
```

It stops the application and deletes only `<project>/.run`, after resolving the path and refusing symbolic links. Sources,
`target/` and the Maven repository are untouched. Details: [docs/12-SECURITY.md](docs/12-SECURITY.md).

## 8. Folder layout

```text
week-01/
  README.md                      this file
  GENERATION_BRIEF.md            contract for the documentation authors
  pom.xml                        single-module Maven build (Spring Boot 4.0.0 parent, Java 21)
  env.example                    template for .env (no secrets); the spec name ".env.example" could not be written
  src/main/java/com/senior/booknest/
    BookNestApplication.java
    catalog/   Book, Genre, Customer, Tokens, SyntheticData, CatalogSnapshot, CatalogStore, CsvImporter, ImportReport
    search/    BookSearch, SearchQuery, SearchResult, SearchOrdering, LinearBookSearch, IndexedBookSearch, SearchEngines
    cache/     RecommendationCache, BoundedRecommendationCache, LeakyRecommendationCache, CacheConfig, CacheStats, CachedRecommendation
    recommend/ Recommendation, RecommendationService
    api/       BookController, RecommendationController, CacheStatsController, ApiException, ApiError, ApiExceptionHandler
    admin/     AdminAuth, AdminController
    lab/       LabController, HotspotMath, Cli, LoadGenerator, GcWorkload, OomDrill, LookupBenchmark, SeedCsv
  src/main/resources/application.properties
  src/test/java/...              7 test classes, 68 @Test methods
  scripts/                       start, stop, health, seed, test, run-scenario, reset, load, gc-compare, lookup-bench,
                                 oom-drill, jfr-hotspots, thread-dump, lib, _mvn
  scenarios/                     S01-01.sh .. S01-10.sh and fixtures/import-mixed.csv
  docs/                          22 documents and adr/
  .run/                          created at run time: logs, pid, admin token, JFR, dumps, results (git-ignored)
```

## 9. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, FR/NFR/INV/AC identifiers, acceptance matrix, assumptions, scope and exclusions |
| [docs/02-SETUP.md](docs/02-SETUP.md) | Office generation versus personal execution, exact software and Apple Silicon commands, ports, disk and RAM, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | C4 views, deployment, sequence diagrams, data flow, in-memory model, boundaries, scaling evolution, alternatives |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | JVM, class loading, JIT, heap, stack, metaspace, G1, generational ZGC, collections, immutability, Java Memory Model, profiling, complexity |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, formulas, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation; links to the generated source volumes 06a, 06b, 06c |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property, environment variable and script option |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Bootstrap, start order, readiness, logs, stop, reset, troubleshooting tree |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S01-01 .. S01-10 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, determinism, limitations, pending tests |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Workload assumptions, Little's Law, open versus closed load, blank result templates, tuning experiments |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and five senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production cloud services versus local substitutes |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Six daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | ArrayList versus HashMap, G1 versus ZGC, linear versus indexed, bounded versus leaky, JFR versus alternatives, platform versus virtual threads |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model, SLOs, budgets, scaling stages, cost estimate; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | Triggers to evolve, rollout, rollback, one executable drill |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-java-21-lts.md) | Java 21 LTS |
| [ADR-002](docs/adr/ADR-002-spring-boot-4-spring-mvc.md) | Spring Boot 4 with Spring MVC |
| [ADR-003](docs/adr/ADR-003-in-memory-catalogue-no-database.md) | In-memory catalogue, no database |
| [ADR-004](docs/adr/ADR-004-immutable-snapshot-copy-on-write.md) | Immutable snapshot, copy-on-write |
| [ADR-005](docs/adr/ADR-005-inverted-index-vs-linear-scan.md) | Inverted index versus linear scan |
| [ADR-006](docs/adr/ADR-006-bounded-lru-cache-with-leaky-baseline.md) | Bounded LRU cache with a leaky baseline |
| [ADR-007](docs/adr/ADR-007-g1-default-with-zgc-comparison.md) | G1 default with ZGC comparison |
| [ADR-008](docs/adr/ADR-008-jfr-as-the-profiler.md) | JFR as the profiler |
| [ADR-009](docs/adr/ADR-009-hand-written-timing-harness-vs-jmh.md) | Hand-written timing harness versus JMH |
| [ADR-010](docs/adr/ADR-010-custom-load-generator-vs-k6-jmeter.md) | Custom load generator versus k6 or JMeter |
| [ADR-011](docs/adr/ADR-011-loopback-binding-token-admin-lab-endpoints.md) | Loopback binding, token admin, lab endpoints |
| [ADR-012](docs/adr/ADR-012-shell-scripts-maven-wrapper-bootstrap.md) | Shell scripts and Maven wrapper bootstrap |
| [ADR-013](docs/adr/ADR-013-no-containers-in-week-01.md) | No containers in Week 01 |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from
[docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md).

## 10. Honest status

| Item | Status | Note |
|---|---|---|
| Source code (`src/main/java`) | GENERATED / NOT EXECUTED | Never compiled. Boot 4 package locations are check C-15 |
| Tests (68 `@Test` in 7 classes) | GENERATED / NOT EXECUTED | The expected Surefire total of 68 is a PREDICTION |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (check C-09) |
| Scenarios S01-01 .. S01-10 | GENERATED / NOT EXECUTED | All thresholds are PREDICTIONS; none was ever observed |
| Spring Boot 4.0.0 and starter artifact names | UNVERIFIED | Pinned in `pom.xml`; check C-01 |
| JSON output shape, actuator metric JSON | UNVERIFIED | Checks C-02, C-06, C-10 |
| ZGC flags `-XX:+UseZGC -XX:+ZGenerational` | UNVERIFIED on your JDK build | Valid for Java 21 by design; check C-04 |
| JFR `print` layout parsed by `jfr-hotspots.sh` | UNVERIFIED | Check C-05; the script passes `--stack-depth 64` (review-round fix, static only) |
| Review-round fixes (OOM drill block size and guard budget, load-generator accounting, strict UTF-8 admin import, script hardening) | FIXED in the code, static reading only | Nothing was compiled or run after the fixes; see [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) section 8 (Status column) |
| Known OPEN limitations | OPEN | `start.sh --port` not persisted; scenario groups ignore `set -e` except the `start.sh` guard; cache padding x max-entries heap hazard; no stampede protection; no concurrent snapshot-swap stress test; loopback bind test asserts the property, not the socket; INV-14 and INV-15 untested; `env.example` suggests a fixed admin token that `start.sh` never honours; `q=` is a full sort per request; import body held fully in memory |
| Maven wrapper | Not generated | Generate on the Mac, see [docs/02-SETUP.md](docs/02-SETUP.md); check C-07 |
| Performance numbers | None exist | Result tables are blank; see [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) section 6 |

Verification order and the results template: [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md).
