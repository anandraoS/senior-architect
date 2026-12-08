# 19 - Capacity planning (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Nothing here was measured. Every number in this document is ILLUSTRATIVE (a worked example built from stated assumptions), an ASSUMPTION (an input chosen by the author), PREDICTED (derived by arithmetic from constants or counts) or an ESTIMATE. None of it is a benchmark, a price, a staffing recommendation or a service level that any team or system achieved. The bank, the team and the transfers are fictional. Results tables are blank. Where a figure depends on Spring Boot 4, Maven, the JDK or the hardware it is marked UNVERIFIED. This document makes NO claim that one architecture variant is faster than another at runtime: the four share their lock order and their SQL shape (brief section 8). Its subject is the capacity that architecture actually changes: people, files, tests and feedback time. The purpose is the method: how to turn counts that can be read from the code (files, declared tests, interfaces) and assumptions about a team (size, change frequency, onboarding) into questions that a person can answer after measuring.

Related: [10-TESTING.md](10-TESTING.md) (test classes and counts), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles and blank result tables), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md) (fitness functions and the test-time budget), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [17-VERIFICATION.md](17-VERIFICATION.md) (known defects, section 8), and the foundation model [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. Applicability of the capacity model

[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) is the reusable model (headings "Little's Law", "Connection budget across replicas, workers and administrative headroom", "Why laptop numbers diverge from production", "Blank measured-results templates", "Sensitivity analysis"). Week 06 uses these parts:

| Model part | Used for in Week 06 |
|---|---|
| Little's Law (work in the system = rate times time in the system) | pull requests in flight for a team (section 3.5); a connection held per transfer (section 8) |
| Sensitivity analysis (change one input at a time) | break-even between "fewer files" and "faster tests" (section 4.3); the effect of the memory snapshot size (section 8) |
| Why laptop numbers diverge from production | all test-time numbers here are single-machine guesses; they do not transfer |
| Blank measured-results templates | section 11 |

Week 06 does not run a load test. There is no Week 06 load tool: S06-07 checks correctness under a burst of 20 parallel transfers and 10 parallel same-key requests, and asserts no time or rate. The Week 03 project holds the real concurrency and isolation work behind the same transfer, and Week 07 holds module boundaries inside one deployable.

## 2. Model: what architecture changes in capacity terms

```mermaid
flowchart TD
  A["Architecture style: layered, clean, hexagonal, onion"] --> B["Files per feature and per change"]
  A --> C["Which tests need Spring or a database"]
  A --> D["Concepts a new engineer must learn"]
  B --> E["Time to make a change"]
  C --> F["Time to learn that a change is wrong (feedback)"]
  D --> G["Time to first useful pull request"]
  E --> H["Team throughput of changes per week"]
  F --> H
  G --> H
  H --> I["How many engineers can work on one codebase before they block each other"]
```

Runtime capacity (transfers per second, latency) is deliberately NOT on this diagram: it is decided by pool size, instance size, database and lock contention, which are identical across the four variants by design.

## 3. Workload model (ILLUSTRATIVE team, ASSUMPTIONS)

### 3.1 Team and change assumptions

| ID | Quantity | Value | Label |
|---|---|---|---|
| T1 | Engineers on the transfer service | 6 | ASSUMPTION |
| T2 | Working weeks per year | 46 | ASSUMPTION |
| T3 | Changes to the transfer rules per week (a new check, a new limit, a changed rule) | 4 | ASSUMPTION |
| T4 | Changes to the store per week (a column, an index, a query) | 1 | ASSUMPTION |
| T5 | New use cases or endpoints per month | 1 | ASSUMPTION |
| T6 | New hires per year | 2 | ASSUMPTION |
| T7 | Pull requests per engineer per working day | 1 | ASSUMPTION |
| T8 | Median pull request review time (opening to merge) | 0.5 working day | ASSUMPTION |
| T9 | Commits that run the default test stage, per day, whole team | 30 | ASSUMPTION |
| T10 | Minutes per file touched in a change (read, edit, adjust the test) | 25 | ASSUMPTION |
| T11 | Test-run cycles per rule change (edit, run, fix) | 8 | ASSUMPTION |

Derived: rule changes per year = 4 x 46 = 184 (PREDICTED arithmetic); store changes per year = 1 x 46 = 46; new use cases per year = 12.

### 3.2 Counted inputs (COUNTED BY READING with `find` and `wc`, indicative; the Compare tool will print its own figures)

| Quantity | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| `main_files` | 46 | 73 | 59 | 69 |
| `main_lines` | 2429 | 3460 | 3153 | 3279 |
| `inner_files` (inner rings as the Compare tool defines them) | 26 | 40 | 25 | 38 |
| Interfaces in main (approximate text search) | 1 | 8 | 11 | 7 |
| Test files | 20 | 33 | 31 | 22 |
| Own declared `@Test` methods (recounted from the files, PREDICTED to pass) | 92 | 161 | 132 | 112 |
| `inner_spring_imports` (PREDICTED) | 10 | 0 | 0 | 0 |

## 4. Cost of a change (ILLUSTRATIVE)

### 4.1 Files touched per change type (PREDICTED by reading, not performed)

The worked change is the one of [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) section "CMP-01": "a sender may move at most INR 50,000 per calendar day". The file lists are in that document. Files touched: layered 5 (4 main, 1 test), clean 8, hexagonal 7, onion 8. A store change (a new column on `accounts`) touches the schema script plus the persistence code: layered the repository and any model record; clean the jdbc and memory gateways, the entity and the fakes; hexagonal the jdbc and memory adapters, the domain record and the fake; onion the jdbc and memory repositories, the model record and the fake. A new use case (a "close account" endpoint, say) is predicted at 4 files in layered (controller, request record, service method, repository method), 9 in clean (request, response, input boundary, interactor, gateway method and its two implementations, presenter or view, controller), 8 in hexagonal and 8 in onion.

### 4.2 Time per change (formula and result)

Formula: cost of one rule change = files x T10 + test cycles x cycle time. The cycle time depends on what a test needs to run:

| Cycle kind | Time per cycle (ILLUSTRATIVE) | Used by |
|---|---|---|
| Plain test (no Spring, no database) | 15 s (mostly the Maven and JVM start of one test class) | clean, hexagonal, onion rule changes |
| Context test (Spring Boot context plus HTTP contract) | 120 s | the final check of a change in every variant |
| Database-backed test (Compose database up, context, SQL) | 120 s | layered rule changes (its service cannot run without a `JdbcClient`) |

| Variant | Files cost (min) | Test cost at 8 cycles (min) | Final contract check, 2 cycles (min) | Total (min) | Total (hours) |
|---|---|---|---|---|---|
| layered | 5 x 25 = 125 | 8 x 2.0 = 16 | included above (database cycles) | 141 | 2.4 |
| clean | 8 x 25 = 200 | 8 x 0.25 = 2 | 2 x 2.0 = 4 | 206 | 3.4 |
| hexagonal | 7 x 25 = 175 | 8 x 0.25 = 2 | 2 x 2.0 = 4 | 181 | 3.0 |
| onion | 8 x 25 = 200 | 8 x 0.25 = 2 | 2 x 2.0 = 4 | 206 | 3.4 |

(The layered row has no separate contract cycles: its rule cycles are already database-backed. Arithmetic: 125 + 16 = 141; 200 + 2 + 4 = 206; 175 + 2 + 4 = 181.)

Annual effect of the rule-change line only (184 changes): layered 184 x 141 = 25,944 min = 432 hours; clean 184 x 206 = 37,904 min = 632 hours; hexagonal 184 x 181 = 33,304 min = 555 hours; onion 632 hours. Under THESE assumptions layered is cheaper per change by 65 minutes against clean and onion and 40 minutes against hexagonal, about 200 hours per year against clean (632 - 432), for this one kind of change. This is the honest finding behind 17 section 8 item 1: at this size the extra files cost more than the faster feedback saves.

### 4.3 Sensitivity: when the verdict flips (one input at a time)

Let N be the number of rule-test cycles per change (T11 = 8). Layered: 125 + 2.0 N. Clean and onion: 200 + 4 + 0.25 N = 204 + 0.25 N. Hexagonal: 175 + 4 + 0.25 N = 179 + 0.25 N.

| Break-even | Equation | N (cycles per change) |
|---|---|---|
| layered = clean or onion | 125 + 2.0 N = 204 + 0.25 N, so 1.75 N = 79 | 45.1 |
| layered = hexagonal | 125 + 2.0 N = 179 + 0.25 N, so 1.75 N = 54 | 30.9 |

Reading: below about 31 cycles per change layered wins in this model; above about 45 the ring styles win even on pure change time. A rule that is explored with many experiments (a pricing or fee rule with dozens of cases) or a team that practises test-first with a tight loop sits above the break-even; a one-line check sits far below it. Other inputs move the result too: if T10 (minutes per file) falls to 15 because the team has code templates, the layered advantage (fewer files) shrinks: layered 75 + 2.0 N against clean 124 + 0.25 N gives a break-even of 49 / 1.75 = 28 cycles, so the ring styles win sooner; if the layered database cycle falls from 120 s to 30 s (a fast local database), layered becomes 125 + 0.5 N against clean 204 + 0.25 N and the break-even rises to 79 / 0.25 = 316 cycles, so layered wins almost always. None of these inputs was measured; the table is a way to decide WHICH input to measure first.

### 4.4 Onboarding cost (ILLUSTRATIVE, ASSUMPTIONS)

| Item | layered | clean | hexagonal | onion | Label |
|---|---|---|---|---|---|
| Concepts to learn before the first useful pull request | 4: layers, transactions by annotation, repositories, model | 9: entity, use case, input and output boundary, gateway, presenter, adapter, framework ring, dependency rule | 9: domain, input port, output port, application service, adapter, composition root, decorator, executor, dependency rule | 8: model, repository interface, domain service, application service, unit of work, infrastructure, dependency rule, adapter | ASSUMPTION (counted from the package maps) |
| Hours to a first merged pull request for a mid-level engineer | 8 | 16 | 16 | 14 | ASSUMPTION |
| Hours per year for T6 = 2 new hires | 16 | 32 | 32 | 28 | PREDICTED arithmetic from the row above |

Extra onboarding per year against layered: clean 16 hours, hexagonal 16, onion 12 (PREDICTED arithmetic). Compare with section 4.2: about 200 hours of extra change time per year for clean against 16 hours of extra onboarding. In this model onboarding is not the main cost of a ring style; change time is. The model leaves out the value side (fewer regressions, faster rule tests, swapping a store) because it is the hardest to estimate; item 1 of 17 section 8 says the lab cannot prove it either.

## 5. Test-suite time (ILLUSTRATIVE)

### 5.1 Declared test counts and what runs offline (ESTIMATE, to be recounted in [10-TESTING.md](10-TESTING.md))

Own declared methods per variant (recounted from the files; the earlier review summary's 122, 124 and 499 were arithmetic slips): layered 92 (57 plain, 7 `ArchitectureTest`, 5 probe tests, 9 `JdbcAdapterTest`, 14 `TransferServiceJdbcAdapterTest`), clean 161 (100 plain, 10 + 15 architecture, 23 memory adapter tests, 7 `SchemaScriptAdapterTest`, 6 `JdbcAdapterTest`), hexagonal 132 (75 plain, 19 `MemoryAdapterTest`, 12 `JdbcAdapterTest`, 11 + 15 architecture), onion 112 (68 plain, 5 `StartupChecksTest`, 19 memory adapter tests, 9 `JdbcAdapterTest`, 5 + 6 architecture). Own total 497. The shared `ContractSuite` has 48 declared tests and runs once per variant through `VariantContractTest`: four runs, 192 executions with a database, 144 without (layered's run needs PostgreSQL).

ESTIMATE of the offline default (`bash scripts/test.sh all`, `PB_DB_PASSWORD` unset): executed = own declared minus the database-backed classes, plus the contract on memory for the three variants that have it. Layered 92 - 23 = 69; clean 161 - 6 = 155, plus 48 = 203; hexagonal 132 - 12 = 120, plus 48 = 168; onion 112 - 9 = 103, plus 48 = 151; total 69 + 203 + 168 + 151 = 591. Skipped (declared but not run offline): layered 23 + 48 contract = 71, clean 6, hexagonal 12, onion 9, total 98. Check: 591 + 98 = 689 = 497 own + 192 contract executions (Reading B; Surefire may instead report 597 run with 6 skipped, see [10-TESTING.md](10-TESTING.md)). The skipped numbers that surefire reports are NOT predictable (17 section 8 item 15: it may count a class-level skip as one container), so S06-12 asserts conservative minimums.

### 5.2 A time model (ILLUSTRATIVE; every parameter is an ASSUMPTION)

Parameters: Maven and surefire overhead per variant O = 25 s (compile, fork); plain or adapter test p = 5 ms; architecture class import 2.5 s plus 0.3 s per probe test; a Spring Boot context X = 6 s; a contract test c = 40 ms (an HTTP call on loopback); a database test d = 60 ms.

| Variant | Overhead | Plain and adapter tests | Architecture | Context | Contract | Total offline (s) |
|---|---|---|---|---|---|---|
| layered (57 plain, 5 probes) | 25 | 0.29 | 2.5 + 1.5 = 4.0 | 0 (contract skipped) | 0 | 29.3 |
| clean (130 plain and adapter, 14 probes) | 25 | 0.65 | 2.5 + 4.2 = 6.7 | 6 | 1.92 | 40.3 |
| hexagonal (94 plain and adapter, 15 probes) | 25 | 0.47 | 2.5 + 4.5 = 7.0 | 6 | 1.92 | 40.4 |
| onion (92 plain and adapter, 6 probes) | 25 | 0.46 | 2.5 + 1.8 = 4.3 | 6 | 1.92 | 37.7 |

Sum for the four variants: 29.3 + 40.3 + 40.4 + 37.7 = 147.7 s, about 2.5 minutes (ILLUSTRATIVE, run serially by `test.sh all`). The fixed terms (overhead, context, architecture import) dominate; the plain and adapter tests contribute less than a second per variant. The number of tests is not the driver of suite time; the number of Spring contexts and Maven invocations is. Sensitivity: if the plain test cost p rose a hundred times (a plain test that sleeps or builds a large fixture, 0.5 s), clean would add about 65 s (130 x 0.5); if a second Spring context were started per test class instead of being reused, 5 classes would add 30 s.

With the database enabled (`--with-db`): layered gains its contract run and service tests (one context 6 s, contract 48 x 40 ms = 1.9 s, 23 database tests x 60 ms = 1.4 s, about +9.3 s), clean +0.4 s, hexagonal +0.7 s, onion +0.5 s, plus the time to start the database (not a test time, ESTIMATE 10 to 20 s once).

### 5.3 The developer loop (ILLUSTRATIVE)

| Loop | What runs | Time (ILLUSTRATIVE) |
|---|---|---|
| Save, run one plain test class from the IDE | the class only | 1 to 3 s |
| `mvn -f variants/clean/pom.xml test -Dtest='*PlainTest'` | all plain tests of one variant | about O + 0.5 = 25.5 s |
| `mvn ... -Dtest='Architecture*Test'` | rules and probes of one variant | about O + 4 to 7 s |
| Layered rule change | needs a database, a context and the contract | about 120 s per cycle |
| Pull-request stage (all four variants, offline) | `test.sh all` | about 2.5 min |

Commits per day T9 = 30 at 2.5 minutes of shared CI time each is 75 minutes of CI time per day if every commit runs all four variants; a real product has ONE variant, so the multiplier of four is a lab artefact.

## 6. Class-count growth (ILLUSTRATIVE projection)

Model: main files after n new use cases = base + k x n, with base the counted `main_files` and k the PREDICTED files per new use case (section 4.1): layered 4, clean 9, hexagonal 8, onion 8.

| New use cases | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| 0 (counted base) | 46 | 73 | 59 | 69 |
| 5 | 66 | 118 | 99 | 109 |
| 12 (one year at T5 = 1 per month) | 94 | 181 | 155 | 165 |
| 20 | 126 | 253 | 219 | 229 |

Arithmetic: 46 + 4 x 12 = 94; 73 + 9 x 12 = 181; 59 + 8 x 12 = 155; 69 + 8 x 12 = 165. The ratio clean to layered grows from 1.59 (73/46) at the base to 2.01 (253/126) at 20 new use cases because k is higher. This growth is a PREDICTION from per-feature counts that were not performed; the real k depends on how much a team reuses boundaries and mappers. The fitness function FF-12 of [15-LEADERSHIP.md](15-LEADERSHIP.md) is the way to watch it.

## 7. Team size and shared code (ILLUSTRATIVE)

### 7.1 Pull requests in flight (Little's Law)

Work in progress L = arrival rate x time in system. With T1 = 6, T7 = 1 and T8 = 0.5: arrival 6 PRs per day, so L = 6 x 0.5 = 3 PRs in flight. At 12 engineers: 6 in flight; at 25: 12.5 in flight. The number of PRs waiting grows linearly with team size at a constant review time; a rule that sends a PR back (an architecture test failure) adds a cycle: if 10 percent of PRs fail the architecture stage once and the fix takes 10 minutes of the author's time, the added time is 0.1 x 10 = 1 minute per PR on average (PREDICTED arithmetic), negligible next to review time, which is why the stage is cheap to make a gate.

### 7.2 Where engineers collide

| Shared artefact | Collision risk with team growth | Per variant note |
|---|---|---|
| The use-case class | high: every rule change edits it | layered 193 lines, clean 133, hexagonal 124, onion 205 (COUNTED BY READING); a class that grows past a screen is a split candidate |
| The configuration or wiring class | medium: every new bean edits it | clean `WiringConfig`, hexagonal `UseCaseConfig` and `PersistenceConfig`, onion `AppConfig`, layered `AppConfig` |
| The error mapping class | medium: every new error code edits it | `ApiExceptionHandler` in all four |
| The contract suite | high if one team owns the API, low otherwise | one file shared by four variants (17 section 8 item 8: the shared folder is a coupling point) |
| The ArchUnit rules | low frequency, high impact | one file per variant |

### 7.3 Scaling stages for a team (ILLUSTRATIVE; each stage names the first thing that breaks)

| Stage | Engineers | Style that fits (PREDICTED) | First thing that breaks | Response |
|---|---|---|---|---|
| S1 | 1 to 3 | layered with the model and no-cycle rules | nothing: everyone knows everything | write the rules anyway while they are cheap |
| S2 | 4 to 8 | layered with a growing baseline, or an inner-ring style for the core | a rule test that needs a database slows the loop | extract the use case, add plain tests (WP-3 of [15-LEADERSHIP.md](15-LEADERSHIP.md)) |
| S3 | 9 to 15 | ring style per module | one use-case class is edited by everyone | split by capability; module boundaries (Week 07) |
| S4 | 16 to 30 | modules owned by teams, ring style inside | cross-module changes need coordination | module APIs, contract tests between modules |
| S5 | 30 and more | services where independent release is proven (D-14) | shared database | out of scope for Week 06 |

## 8. Runtime capacity: what does NOT differ (ILLUSTRATIVE, all four variants alike)

A transfer holds one pooled connection from the first statement to the commit in every variant. Little's Law for the connection pool: L = lambda x W. ASSUMPTIONS: hold time W = 20 ms (two round trips for the lock, updates, inserts and the commit, UNVERIFIED), peak rate lambda = 50 transfers per second. L = 50 x 0.020 = 1 connection busy on average; a pool of 10 leaves a factor of ten for variation (ILLUSTRATIVE; the pool size default is UNVERIFIED for Boot 4). The same arithmetic holds for any architecture style.

Hot-account serialisation: every transfer that touches the same account takes the same row lock, so transfers on one account run one after another: the ceiling for one hot account is 1 / W = 50 transfers per second at W = 20 ms (ILLUSTRATIVE). Spreading the same load over many accounts raises the ceiling; it is a data property, not an architecture property.

Memory adapter: the global lock serialises ALL transfers, and the snapshot copies all state per transfer (17 section 8 item 2). ILLUSTRATIVE: with 100,000 stored transfers at 200 bytes each the state is about 20 MB; at an assumed effective copy rate of 1 GB per second the snapshot costs about 20 ms, which caps the adapter at about 50 transfers per second and falls linearly as the state grows (at 1,000,000 transfers, about 200 ms and 5 transfers per second). The cost grows with the amount of stored state, so this adapter must not be used for load. The same applies in clean, hexagonal and onion.

Compose database: `mem_limit: 512m` and `shm_size: 128m` bound the lab database; this is a lab cap, not a sizing.

## 9. Cost model structure (units only, no prices)

| Line | Unit | Driver |
|---|---|---|
| Change time | engineer-hours per year | rule changes per year x minutes per change (section 4.2) |
| Onboarding | engineer-hours per year | hires per year x hours to first pull request (section 4.4) |
| CI time | machine-minutes per day | commits per day x suite time (section 5) |
| Review time | engineer-hours per year | pull requests per year x review minutes, plus architecture exceptions |
| Defect cost | incidents per year x hours per incident | fewer regressions is the benefit side no model here quantifies |
| Runtime | instance-hours and database | identical across styles (section 8) |

## 10. Assumption register

| ID | Assumption | Used in | Risk if wrong |
|---|---|---|---|
| A1 | 25 minutes per file touched | 4.2 | the break-even moves; measure from your own history |
| A2 | 8 test cycles per rule change | 4.2, 4.3 | the verdict flips above 31 to 45 cycles |
| A3 | database-backed cycle 120 s, plain cycle 15 s | 4.2, 4.3 | a fast database erases the layered feedback penalty |
| A4 | Maven overhead 25 s, context 6 s | 5.2 | the fixed terms dominate; a cached context or a faster machine changes everything |
| A5 | files per new use case 4, 9, 8, 8 | 6 | the growth ratio depends on reuse |
| A6 | 184 rule changes per year | 4.2 | a stable domain makes the change-time line small |
| A7 | hold time 20 ms, 200 bytes per stored transfer, copy rate 1 GB per second | 8 | none of these was measured |

## 11. Blank templates for the day someone measures

### 11.1 Run header

| Field | Value |
|---|---|
| Date and machine |  |
| JDK, Maven |  |
| Variant and persistence |  |
| Commit or tree state |  |

### 11.2 Results

| Quantity | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| `bash scripts/test.sh V` wall time (s) |  |  |  |  |
| `-Dtest='*PlainTest'` wall time (s) |  |  |  |  |
| `-Dtest='Architecture*Test'` wall time (s) |  |  |  |  |
| tests_run / failures / errors / skipped (offline) |  |  |  |  |
| files touched by the same real change (git diff --stat) |  |  |  |  |
| minutes to make the same real change |  |  |  |  |
| hours to a new hire's first merged pull request |  |  |  |  |

### 11.3 Before and after (for a migration step)

| Metric | Before | After | Notes |
|---|---|---|---|
| `main_files` |  |  |  |
| `inner_spring_imports` |  |  |  |
| `tests_plain` / `tests_with_spring` |  |  |  |
| suite time (s) |  |  |  |
| rule-change time (min) |  |  |  |
