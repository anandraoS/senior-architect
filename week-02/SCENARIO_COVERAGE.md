# Week 02 scenario coverage (PhoneRush)

Maps every Week 02 requirement of spec sections 4, 4A, 5 and 7A (A, B, C, D, E) to source, script, test, documentation and execution status. All paths are relative to `week-02/`. The repository-wide view is
[../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md); the plan is [../00-foundation/ROADMAP.md](../00-foundation/ROADMAP.md).

Status of every row: **generated, NOT EXECUTED.** `generated` means the files exist; it does not mean they compile or work. Nothing was compiled, started or run on the generation machine (no Docker, no PostgreSQL, no Maven build). The commands that decide the status are the checks C-01 .. C-20 in
[docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) section 4; known defects and limitations are in its section 8 (cited here as "17 s8 item N"; 52 items, 15 FIXED by reading, 37 OPEN).
Status vocabulary: `pending` - `generated` - `statically reviewed` - `executed`. Every number in the documents is PREDICTED, ILLUSTRATIVE, an ESTIMATE or UNVERIFIED; measurement tables are blank. Commands that depend on macOS, Docker, PostgreSQL or Spring Boot 4 are marked "verify on the Mac".

Layout note: the spec names a per-week project folder; this repository keeps everything of Week 02 in `week-02/` (same content, different folder name), as in Week 01. Stack: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC, `JdbcClient`, HikariCP, PostgreSQL 16 in Docker Compose (project `phonerush-w02`), ports 20201 (app), 20202 (PostgreSQL), 20203 (flawed baseline instance).

## 1. Spec section 4: Week 02 row

Concepts (as in the roadmap row): layered architecture, Java memory model, executors, virtual threads, synchronization, HikariCP, JDBC, Little's Law.

| Concept | Documented in | Demonstrated by (source or script) | Test | Status |
|---|---|---|---|---|
| Layered architecture (controller, service, repository, domain) | `docs/03-ARCHITECTURE.md`, `docs/06-CODE-WALKTHROUGH.md`, `docs/adr/ADR-007-jdbcclient-and-explicit-sql.md` | `src/main/java/com/senior/phonerush/{api,service,repo,domain}/` | `PhoneRushApiTest` (through all layers); `AtomicCheckoutTest` (service plus repository) | generated, NOT EXECUTED |
| Java memory model, visibility, atomicity, `volatile`, happens-before | `docs/04-CONCEPTS.md`, `docs/05-NOTES.md` | `service/UnsafeCheckoutStrategy.java` (lost update at the database level, the same mechanism as an unsynchronised counter); `admission/AdmissionGate.java` (`Semaphore` hand-off); `api/RequestContext.java` (`ThreadLocal`) | `UnsafeCheckoutTest`; `AdmissionGateTest`; `RequestContextTest` | generated, NOT EXECUTED |
| Executors and thread pools | `docs/04-CONCEPTS.md`, `docs/11-PERFORMANCE.md` section 4 | Tomcat worker pool (`server.tomcat.threads.max`, `start.sh --tomcat-threads`); `lab/FlashSaleClient.java`, `lab/LoadGenerator.java` client threads; naive executor in S02-10 | `AdmissionGateTest`; S02-10 assertions | generated, NOT EXECUTED (17 s8 item 42) |
| Virtual threads (Java 21) | `docs/04-CONCEPTS.md`, `docs/adr/ADR-009-platform-threads-default-virtual-threads-switch.md` | `start.sh --vthreads` (`spring.threads.virtual.enabled`), `/lab/nopin` | S02-05, S02-09; pending P-08 | generated, NOT EXECUTED (C-06; 17 s8 items 29, 42, 50) |
| Synchronization and pinning | `docs/04-CONCEPTS.md`, `docs/18-TECHNOLOGY-COMPARISONS.md` | `lab/LabController.java` `/lab/pin` (`synchronized`) and `/lab/nopin` (`ReentrantLock`); `scripts/jfr.sh pinned`, `thread-dump.sh` | S02-09 (pinning reported, not asserted) | generated, NOT EXECUTED (17 s8 item 21; C-06, C-11, C-20) |
| HikariCP sizing and timeouts | `docs/07-CONFIGURATION.md`, `docs/11-PERFORMANCE.md` section 2, `docs/adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md` | `application.properties` (pool 10, connection timeout 1000 ms), `start.sh --pool N`, `/admin/stats` pool block | `PoolExhaustionTest`; S02-06, S02-08 | generated, NOT EXECUTED (C-05, C-13; 17 s8 items 28, 39) |
| JDBC, explicit SQL, transaction scope | `docs/03-ARCHITECTURE.md`, `docs/06-CODE-WALKTHROUGH.md`, ADR-007 | `repo/*Repository.java`, `repo/Sql.java`, `service/*Service.java` (`@Transactional` boundaries), `db/schema.sql` | `SchemaConstraintsTest`, `AtomicCheckoutTest`, `ExpiryTest` | generated, NOT EXECUTED (17 s8 items 1, 41) |
| Little's Law and the bound pool / hold time | `docs/04-CONCEPTS.md`, `docs/11-PERFORMANCE.md` section 4 | `lab/LittleLaw.java` (arithmetic helper), `scripts/load.sh` output keys, `/lab/hold` | scenario assertions S02-05, S02-06 (direction and a 1.5x allowance, not exact values) | generated, NOT EXECUTED |

Mandatory practical scenarios of section 4:

| Spec scenario | Scenario id | Script | Flawed baseline (isolated) | Corrected implementation | Doc | Status |
|---|---|---|---|---|---|---|
| 10 buyers, 3 phones | S02-01 | `scenarios/S02-01.sh` | none (verification of intended behaviour) | `service/AtomicCheckoutStrategy.java` | `docs/09-SCENARIOS.md` section 2 | generated, NOT EXECUTED |
| duplicate request (idempotency) | S02-02 | `scenarios/S02-02.sh` | none (verification); key re-use by another shopper is the negative case | idempotency key with UNIQUE constraint | `docs/09-SCENARIOS.md` section 3 | generated, NOT EXECUTED |
| race condition, overselling baseline, atomic stock update | S02-03 | `scenarios/S02-03.sh` | `service/UnsafeCheckoutStrategy.java` (second instance on 20203, schema `baseline`, lab mode only) | `AtomicCheckoutStrategy.java` (conditional `UPDATE`) | `docs/09-SCENARIOS.md` section 4 | generated, NOT EXECUTED (17 s8 item 25) |
| reservation expiry | S02-04 | `scenarios/S02-04.sh` | none (verification); confirm versus expire race | `service/ExpiryService.java`, `ConfirmService.java` | `docs/09-SCENARIOS.md` section 5 | generated, NOT EXECUTED (17 s8 items 18, 34) |
| platform vs virtual threads, same JDBC workload | S02-05 | `scenarios/S02-05.sh` | pool 2 with unbounded admission (physical-bound demonstration) | none (a physical bound is not fixed by threads) | `docs/09-SCENARIOS.md` section 6 | generated, NOT EXECUTED (17 s8 items 29, 42) |
| HikariCP pool sizes 2, 5, 10 | S02-06 | `scenarios/S02-06.sh` | none (parameter sweep) | pool sized from arithmetic | `docs/09-SCENARIOS.md` section 7 | generated, NOT EXECUTED |
| bounded vs unbounded admission, pool exhaustion, load shedding | S02-07 | `scenarios/S02-07.sh` | `--unbounded` lanes (lab mode only) | `admission/AdmissionGate.java` bounded lanes | `docs/09-SCENARIOS.md` section 8 | generated, NOT EXECUTED (17 s8 items 5, 35, 44) |
| slow SQL and pool timeout | S02-08 | `scenarios/S02-08.sh` | `/lab/hold` of 1500 ms at pool 2 | statement timeout, shorter hold, bounded wait | `docs/09-SCENARIOS.md` section 9 | generated, NOT EXECUTED (17 s8 items 10, 40) |
| `synchronized` pinning on Java 21 | S02-09 | `scenarios/S02-09.sh` | `/lab/pin` with `--vthreads --carriers 2` | `/lab/nopin` (`ReentrantLock`) | `docs/09-SCENARIOS.md` section 10 | generated, NOT EXECUTED (17 s8 items 21, 38) |
| context propagation and cancellation | S02-10 | `scenarios/S02-10.sh` | naive executor hand-off (lost request id) and a client disconnect that does not cancel the statement | `RequestContext.wrap` / `wrapSupplier`; `X-Deadline-Ms` with transaction and statement timeouts | `docs/09-SCENARIOS.md` section 11 | generated, NOT EXECUTED (17 s8 items 33, 41) |

## 2. Spec section 4A: PhoneRush

| 4A requirement | Source | Script | Test | Documentation | Status |
|---|---|---|---|---|---|
| Business workflow: shoppers browse a phone, add it to a cart, check out (reserve), pay (confirm) or let the reservation expire | `api/ProductController.java`, `CartController.java`, `CheckoutController.java`, `ReservationController.java`, `service/*` | `scripts/health.sh`, `seed.sh`, S02-01 | `PhoneRushApiTest` | `README.md`, `docs/01-REQUIREMENTS.md`, `docs/03-ARCHITECTURE.md` | generated, NOT EXECUTED |
| Fixture: one SKU `PHONE-001`, stock 3, shoppers `S001`..`S010` (simulated money, INR) | `repo/FixtureRepository.java`, `service/FixtureService.java`, `db/schema.sql` | `scripts/seed.sh --stock N`, `POST /admin/fixture/reset` | `SchemaConstraintsTest`; `AbstractPhoneRushTest` resets to 3 before each test | `docs/07-CONFIGURATION.md`, `docs/08-RUNBOOK.md` | generated, NOT EXECUTED |
| Cart add does not reserve stock; checkout does | `service/CartService.java`, `CheckoutService.java` | S02-01 (ten cart adds, three reservations) | `PhoneRushApiTest` (cart and checkout cases) | ADR-005 | generated, NOT EXECUTED |
| Atomic stock reservation | `service/AtomicCheckoutStrategy.java`, `repo/InventoryRepository.java` (conditional `UPDATE`) | S02-01, S02-03 | `AtomicCheckoutTest`; `SchemaConstraintsTest` (CHECK constraints) | `docs/09-SCENARIOS.md`, ADR-003 | generated, NOT EXECUTED |
| Race condition and overselling baseline (isolated, clearly marked) | `service/UnsafeCheckoutStrategy.java` (class Javadoc marks it; only through `start.sh --baseline` (lab mode, widened by `--gap-ms`); baseline schema and port) | S02-03 | `UnsafeCheckoutTest` (barriers) | `docs/09-SCENARIOS.md` section 4, ADR-003 | generated, NOT EXECUTED (17 s8 item 25) |
| Idempotency key, duplicate request, key re-use by another shopper refused | `repo/ReservationRepository.java` (UNIQUE key, partial unique index per shopper), `AtomicCheckoutStrategy.java` | S02-02 | `AtomicCheckoutTest`; `SchemaConstraintsTest`; `PhoneRushApiTest` | ADR-004 | generated, NOT EXECUTED (17 s8 items 2, 24, 36) |
| Reservation expiry (guarded updates, injected `Clock`) | `service/ExpiryService.java`, `ExpiryWorker.java`, `config/ClockConfig.java` | S02-04, `POST /admin/expire` | `ExpiryTest` (`MutableClock`) | ADR-006 | generated, NOT EXECUTED (17 s8 items 18, 26, 27) |
| Confirm (simulated payment outside the transaction) | `service/ConfirmService.java`, `SimulatedPayment.java` | S02-04 | `PhoneRushApiTest`; `ExpiryTest` | ADR-015 | generated, NOT EXECUTED (17 s8 item 34; pending P-14) |
| Pool exhaustion, timeouts | `application.properties`, `api/ApiExceptionHandler.java` (503 `db_busy`, 504) | S02-05, S02-06, S02-08 | `PoolExhaustionTest` | `docs/11-PERFORMANCE.md`, ADR-008 | generated, NOT EXECUTED (C-12, C-13) |
| Cancellation and deadlines | `api/RequestContext.java`, `RequestContextFilter.java`, `X-Deadline-Ms` | S02-10 | `DeadlineCancellationTest`; `RequestContextTest` | ADR-011 | generated, NOT EXECUTED (17 s8 item 33; pending P-13) |
| Pinning and context propagation on Java 21 | `lab/LabController.java`, `api/RequestContext.java` | S02-09, S02-10 | `LabEndpointsTest`; `RequestContextTest` | `docs/04-CONCEPTS.md`, `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Bounded admission lanes (checkout lane and read lane) and load shedding with `Retry-After` | `admission/Admission.java`, `AdmissionGate.java` | S02-07 | `AdmissionGateTest`; `ReadLaneSheddingTest` | ADR-010 | generated, NOT EXECUTED |
| Real PostgreSQL, never an in-memory substitute | `compose.yaml`, `db/init/10-roles-and-schemas.sh`, `db/schema.sql` | `scripts/db-up.sh`, `db.sh` | all database tests run against the Compose database (shared schema `phonerush_test`) | ADR-002, ADR-012 | generated, NOT EXECUTED (C-02, C-03) |
| Load testing: open and closed models, coordinated omission recorded | `lab/LoadGenerator.java`, `lab/Cli.java`, `lab/LittleLaw.java` | `scripts/load.sh`, L-01 .. L-11 | none (pending P-09) | `docs/11-PERFORMANCE.md` | generated, NOT EXECUTED (17 s8 item 46) |
| Observation: pool and lane stats, `pg_stat_activity`, thread dump, JFR | `admin/AdminController.java` (`/admin/stats`), `scripts/db.sh`, `thread-dump.sh`, `jfr.sh` | S02-05 .. S02-10 | `AdminApiTest` | `docs/20-INCIDENTS-AND-RCA.md` section 1 | generated, NOT EXECUTED (C-10, C-20) |
| Security defaults: loopback, token admin, lab endpoints off by default, per-run random secrets | `application.properties`, `admin/AdminAuth.java`, `config/StrategyConfig.java`, `scripts/lib.sh` | `scripts/start.sh` | `SecureDefaultsTest`; `AdminDisabledApiTest`; `AdminApiTest` | `docs/12-SECURITY.md`, ADR-013, ADR-014 | generated, NOT EXECUTED (C-17, C-19; 17 s8 items 43, 48, 49) |
| Deterministic seed scripts, explicit request and response examples | `scripts/seed.sh`, `db/schema.sql` | `scripts/seed.sh` | `AbstractPhoneRushTest` | `README.md`, `docs/08-RUNBOOK.md`, `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Acceptance tests and scenario scripts | `src/test/java/**`, `scenarios/*.sh` | `scripts/test.sh`, `scripts/run-scenario.sh` | 118 `@Test` methods in 14 classes (counted by reading; PREDICTED Surefire total; 6 Spring contexts) | `docs/10-TESTING.md` | generated, NOT EXECUTED (C-14) |
| Expand technical scenarios into named IDs with preconditions, commands, assertions, recovery, cleanup | `scenarios/S02-01.sh` .. `S02-10.sh` (headers) | `scripts/run-scenario.sh list` | scenario assertions | `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Hardware-dependent numbers only after execution | all result tables blank | n/a | n/a | every document marks PREDICTED / ILLUSTRATIVE / ESTIMATE | generated |

## 3. Spec section 5: documentation contract (22 documents, README, ADRs)

Existence of every file is confirmed by the loop in `docs/17-VERIFICATION.md` section 2 (run it on the Mac). Status of each: generated, NOT EXECUTED.

| Spec item | File | Main source or script evidence it describes |
|---|---|---|
| README | `README.md` | all |
| 01 requirements | `docs/01-REQUIREMENTS.md` | acceptance matrix; sections 2 and 3 below |
| 02 setup | `docs/02-SETUP.md` | `scripts/lib.sh`, `_mvn.sh`, `db-up.sh`, `pom.xml`, `compose.yaml` |
| 03 architecture | `docs/03-ARCHITECTURE.md` | `api/*`, `service/*`, `repo/*`, `admission/*`, `db/schema.sql` |
| 04 concepts | `docs/04-CONCEPTS.md` | whole project |
| 05 notes | `docs/05-NOTES.md` | whole project |
| 06 code walkthrough | `docs/06-CODE-WALKTHROUGH.md`, generated listings `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | every file under `src/`, `scripts/`, `scenarios/`, `db/` |
| 07 configuration | `docs/07-CONFIGURATION.md` | `application.properties`, `env.example`, `scripts/lib.sh`, `compose.yaml` |
| 08 runbook | `docs/08-RUNBOOK.md` | `start.sh`, `stop.sh`, `health.sh`, `db-up.sh`, `reset.sh` |
| 09 scenarios | `docs/09-SCENARIOS.md` | `scenarios/S02-01.sh` .. `S02-10.sh` |
| 10 testing | `docs/10-TESTING.md` | `src/test/java/**` |
| 11 performance | `docs/11-PERFORMANCE.md` | `lab/LoadGenerator.java`, `scripts/load.sh`, `lab/LittleLaw.java` |
| 12 security | `docs/12-SECURITY.md` | `AdminAuth.java`, `AdminController.java`, `ApiExceptionHandler.java`, `application.properties`, `compose.yaml`, scripts |
| 13 questions | `docs/13-QUESTIONS.md` | whole project |
| 14 cloud mapping | `docs/14-CLOUD-MAPPING.md` | [../00-foundation/CLOUD_EQUIVALENCE.md](../00-foundation/CLOUD_EQUIVALENCE.md) |
| 15 leadership | `docs/15-LEADERSHIP.md` | ADRs, `docs/20-INCIDENTS-AND-RCA.md` |
| 16 daily lessons | `docs/16-DAILY-LESSONS.md` | scenarios and scripts |
| 17 verification | `docs/17-VERIFICATION.md` | checks C-01 .. C-20; known defects section 8 (52 items) |
| adr | `docs/adr/README.md`, `ADR-001` .. `ADR-016` | see section 6 |

Also in the folder: `GENERATION_BRIEF.md` (the authoring contract, kept for reproducibility).

## 4. Spec section 7: scenario and code quality rules

| Rule | Where satisfied | Status |
|---|---|---|
| `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh` with documented invocation | `scripts/*.sh` (header comments; `docs/08-RUNBOOK.md`) | generated, NOT EXECUTED |
| guarded `reset.sh` (opt-in `--yes`, path check, aborts if `docker compose down -v` fails) | `scripts/reset.sh` | generated, NOT EXECUTED (17 s8 items 13, 37) |
| fail clearly, bounded waits, no sudo, no unrelated files | `scripts/lib.sh` (`die`, bounded `wait_ready`), `stop.sh` (pid and command check), load generator duration and user caps (1..200) | generated, NOT EXECUTED (17 s8 items 8, 15) |
| unique Compose project name and non-default ports | project `phonerush-w02`; ports 20201 / 20202 / 20203 on 127.0.0.1 | generated, NOT EXECUTED (C-08) |
| executable permission commands, macOS-compatible syntax (bash 3.2) | `docs/02-SETUP.md`, `docs/08-RUNBOOK.md` (`chmod +x`) | generated, NOT EXECUTED (C-16) |
| curl examples and automated assertions | `docs/09-SCENARIOS.md`, `scripts/lib.sh` assert helpers, scenario scripts | generated, NOT EXECUTED |
| repeatable from a known state | each scenario starts and stops its own instances; fixture reset to stock 3 | generated, NOT EXECUTED (17 s8 items 19, 20, 22) |
| intentionally flawed baseline isolated and clearly marked | `UnsafeCheckoutStrategy.java` (port 20203, schema `baseline`, lab mode); `--unbounded` lanes; `/lab/pin` | `SecureDefaultsTest` (guards); generated, NOT EXECUTED |
| never expose insecure lab endpoints beyond localhost | `server.address=127.0.0.1`; lab controller conditional on lab mode; `LoadGenerator` loopback guard | `SecureDefaultsTest`, `LabEndpointsTest`; generated, NOT EXECUTED (17 s8 item 43; pending P-07) |
| timeouts and bounded resources for failure injection | `/lab/hold` and pin caps (5 s), transaction timeouts 5 s and 10 s, Hikari timeout 1000 ms, `X-Deadline-Ms` 1..30000 | `LabEndpointsTest`, `DeadlineCancellationTest`, `PoolExhaustionTest`; generated, NOT EXECUTED |
| acceptance matrix requirement - file - scenario - test - evidence | section 2 above and `docs/01-REQUIREMENTS.md` | generated |
| happy path | `PhoneRushApiTest`, `AtomicCheckoutTest`; S02-01 | generated, NOT EXECUTED |
| invalid input | `PhoneRushApiTest` (bad quantity, bad JSON, bad ids); negative-test catalogue in `docs/10-TESTING.md` section 6 | generated, NOT EXECUTED |
| concurrency or contention | `AtomicCheckoutTest`, `UnsafeCheckoutTest`, `ExpiryTest`, `AdmissionGateTest`; S02-02, S02-03, S02-04, S02-07 | generated, NOT EXECUTED (17 s8 item 47: sequential execution only) |
| dependency failure | the database is the dependency: `PoolExhaustionTest`, S02-08 (slow SQL), `db_busy` mapping | partial (17 s8 item 40: database down looks like saturation; no scenario stops the container) |
| recovery | S02-04 (expiry returns the unit), S02-08 (pool recovers), `reset.sh`, `seed.sh` | generated, NOT EXECUTED |
| duplicate or retry behaviour | S02-02; `AtomicCheckoutTest`; replay of EXPIRED key untested | partial (17 s8 items 24, 36; pending P-12) |
| operational visibility | `/admin/stats`, `/actuator`, `db.sh activity`, thread dump, JFR, `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED (17 s8 item 45) |
| real PostgreSQL for locking tests | Compose PostgreSQL 16 for tests, scenarios and `psql` | generated, NOT EXECUTED (ADR-002, ADR-012) |
| deterministic concurrency barriers instead of sleeps | `support/Concurrent.java`, `Waits.java`, `MutableClock`; scenarios use short sleeps and polling | partial (17 s8 item 20) |
| performance separated from correctness | `docs/11-PERFORMANCE.md` section 14 (correctness gates); scenarios assert direction only | generated |

## 5. Spec section 7A.A: failure-first workflow, per scenario

Each scenario script header carries: ID, title, business impact, prerequisites, working directory, configuration key to change, predicted symptoms, diagnostic hypotheses and evidence, fix, rollback, cleanup, production adaptation. `docs/09-SCENARIOS.md` adds startup and readiness, baseline command, fault injection, observation commands, root cause, retest, invariants, assertions and pass/fail criteria, and a blank result table (sections x.1 .. x.11 for each scenario).
The incident timeline, mitigation and blameless postmortem requirement is met by [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) (runbooks RB-01 .. RB-10, postmortems PM-01 .. PM-06, all fictional).

Assertion counts are read from the scenario scripts and `docs/09-SCENARIOS.md`; the Surefire-style counts of the automated tests are in `docs/10-TESTING.md` section 2.

| Scenario | Script | `docs/09-SCENARIOS.md` | Runbook in `docs/20-INCIDENTS-AND-RCA.md` | Postmortem | Assertions in script | Baseline vs fix or reason for none | Automated tests | Status |
|---|---|---|---|---|---|---|---|---|
| S02-01 | `scenarios/S02-01.sh` | section 2 | RB-01 | none (healthy path) | 18 | verification of intended behaviour; no flawed baseline | `PhoneRushApiTest`, `AtomicCheckoutTest` | generated, NOT EXECUTED |
| S02-02 | `scenarios/S02-02.sh` | section 3 | RB-04 | PM-04 | 22 | verification; key re-use by a different shopper is the negative case | `AtomicCheckoutTest`, `SchemaConstraintsTest` | generated, NOT EXECUTED |
| S02-03 | `scenarios/S02-03.sh` | section 4 | RB-01 | PM-01 | 14 | unsafe read-modify-write (20203) vs atomic conditional UPDATE (20201) | `AtomicCheckoutTest`, `UnsafeCheckoutTest` | generated, NOT EXECUTED |
| S02-04 | `scenarios/S02-04.sh` | section 5 | RB-05 (hazards: RB-07) | none (RB-07 and PM-06 cover the lock-order hazard) | 23 | verification; the race is the check | `ExpiryTest` | generated, NOT EXECUTED |
| S02-05 | `scenarios/S02-05.sh` | section 6 | RB-02, RB-06 | PM-03 | 12 per phase plus 1 conditional | platform vs virtual threads at pool 2; a physical bound, not a defect | none (pending P-08) | generated, NOT EXECUTED |
| S02-06 | `scenarios/S02-06.sh` | section 7 | RB-02 | none | 8 per pool size | parameter sweep 2 / 5 / 10; a physical-bound demonstration | `PoolExhaustionTest` (pool exhaustion only) | generated, NOT EXECUTED |
| S02-07 | `scenarios/S02-07.sh` | section 8 | RB-03 | PM-05 | 11 per phase plus up to 2 conditional | unbounded vs bounded admission under overload | `AdmissionGateTest`, `ReadLaneSheddingTest` | generated, NOT EXECUTED |
| S02-08 | `scenarios/S02-08.sh` | section 9 | RB-02 | PM-02 | 15 plus 1 conditional | slow SQL at a small pool; recovery after the load | `PoolExhaustionTest` | generated, NOT EXECUTED |
| S02-09 | `scenarios/S02-09.sh` | section 10 | RB-06 | PM-03 | 14 | `synchronized` (pin) vs `ReentrantLock` (nopin); pinning reported, not asserted | `LabEndpointsTest` (endpoint behaviour only) | generated, NOT EXECUTED (17 s8 item 21) |
| S02-10 | `scenarios/S02-10.sh` | section 11 | RB-08, RB-10 | none | 14 | naive executor and disconnect (flawed) vs wrapped context and deadline | `DeadlineCancellationTest`, `RequestContextTest`, `LabEndpointsTest` | generated, NOT EXECUTED |

Not covered by a scenario but documented as runbooks: RB-07 (lock-order deadlock, 17 s8 item 18; pending test P-02) and RB-09 (start-up and environment failures).

Performance-lab recording requirements (7A.A second paragraph) and where each is satisfied:

| Required record | Where | Gap |
|---|---|---|
| warm-up | `LoadGenerator --warmup`; `docs/11-PERFORMANCE.md` section 8; scenarios warm up with a throw-away checkout burst (17 s8 item 9) | none |
| dataset | fixture of one SKU and ten shoppers; hot-SKU profile L-07 with 200 carts and stock 1000 | one SKU only (17 s8 item 31) |
| concurrency, arrival rate | `--users`, `--rate`, `--max-inflight` | none |
| duration | `--duration` | none |
| hardware, resource limits, versions | run header template in `docs/11-PERFORMANCE.md` section 9 | to be filled on the Mac |
| repeated runs | method in `docs/11-PERFORMANCE.md` section 7 (at least three repeats, five for a decision) | not automated |
| throughput, p50/p95/p99, error and timeout rates | `LoadGenerator` output keys | timeouts excluded from percentiles (17 s8 item 46) |
| CPU, memory, GC | `top`, `docker stats`, actuator metrics, JFR | collected by hand |
| queue depth, dependency metrics | `/admin/stats` (`waiting`, `peakWaiting`, `pool.pending`), `pg_stat_activity` | in-process counters only; Hikari metric names UNVERIFIED (C-05) |
| before and after under the same workload | E-01 .. E-10 in `docs/11-PERFORMANCE.md` section 12 | not executed |
| offered load vs completed throughput; users vs requests | `docs/11-PERFORMANCE.md` sections 3-5 | none |
| open arrival-rate and closed virtual-user tests | `LoadGenerator --rate` (open) and `--users` (closed) | none |
| coordinated omission and generator saturation | `docs/11-PERFORMANCE.md` section 6; `generator_max_lag_ms`, `percentiles_optimistic` | the closed model measures from the actual send time (17 s8 item 46) |
| start small, ramp within laptop limits | `docs/11-PERFORMANCE.md` section 7: 10, 50, 100 users; hard cap 200 | none |
| blank measured-results tables; labelled illustrative examples | `docs/11-PERFORMANCE.md` sections 9, 10 | none |

## 6. Spec section 7A.B: additional documents and ADRs

| Item | File | Status |
|---|---|---|
| 18 technology comparisons | `docs/18-TECHNOLOGY-COMPARISONS.md` | generated, NOT EXECUTED |
| 19 capacity planning (cross-reference to the Week 15 model) | `docs/19-CAPACITY-PLANNING.md`; [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | generated, NOT EXECUTED |
| 20 incidents and RCA | `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED |
| 21 migration and evolution (one executable drill from existing scripts) | `docs/21-MIGRATION-AND-EVOLUTION.md` | generated, NOT EXECUTED |
| 22 decision defense | `docs/22-DECISION-DEFENSE.md` | generated, NOT EXECUTED |
| ADR index | `docs/adr/README.md` | generated |

| ADR | File | Decision grounded in | Evidence or pending experiment | Status |
|---|---|---|---|---|
| ADR-001 | `docs/adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md` | `pom.xml` (`java.version` 21, Boot 4.0.0), controllers | C-01; 17 s8 item 29 | generated, NOT EXECUTED |
| ADR-002 | `docs/adr/ADR-002-real-postgresql-not-h2.md` | `compose.yaml`, `db/schema.sql` | C-02, C-03; all database tests | generated, NOT EXECUTED |
| ADR-003 | `docs/adr/ADR-003-atomic-conditional-update.md` | `AtomicCheckoutStrategy.java`, `UnsafeCheckoutStrategy.java` | S02-03, `AtomicCheckoutTest`, `UnsafeCheckoutTest` | generated, NOT EXECUTED |
| ADR-004 | `docs/adr/ADR-004-idempotency-key-with-unique-constraint.md` | `ReservationRepository.java`, `db/schema.sql` | S02-02, `SchemaConstraintsTest`; pending P-12 | generated, NOT EXECUTED |
| ADR-005 | `docs/adr/ADR-005-cart-does-not-reserve-checkout-does.md` | `CartService.java`, `CheckoutService.java` | S02-01, `PhoneRushApiTest` | generated, NOT EXECUTED |
| ADR-006 | `docs/adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md` | `ExpiryService.java`, `ClockConfig.java` | S02-04, `ExpiryTest`; 17 s8 items 18, 27 | generated, NOT EXECUTED |
| ADR-007 | `docs/adr/ADR-007-jdbcclient-and-explicit-sql.md` | `repo/*`, `Sql.java` | C-01, C-04; 17 s8 item 1 | generated, NOT EXECUTED |
| ADR-008 | `docs/adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md` | `application.properties`, `start.sh --pool` | S02-06, S02-08, C-05, C-13 | generated, NOT EXECUTED |
| ADR-009 | `docs/adr/ADR-009-platform-threads-default-virtual-threads-switch.md` | `start.sh --vthreads`, `LabController.java` | S02-05, S02-09, C-06, C-11; pending P-08 | generated, NOT EXECUTED |
| ADR-010 | `docs/adr/ADR-010-bounded-admission-lanes.md` | `admission/*`, controllers | S02-07, `AdmissionGateTest`, `ReadLaneSheddingTest`; 17 s8 items 5, 35 | generated, NOT EXECUTED |
| ADR-011 | `docs/adr/ADR-011-deadlines-and-cancellation.md` | `RequestContext.java`, `RequestContextFilter.java` | S02-10, `DeadlineCancellationTest`; 17 s8 item 33; pending P-13 | generated, NOT EXECUTED |
| ADR-012 | `docs/adr/ADR-012-compose-postgresql-with-tests-against-it.md` | `compose.yaml`, `support/*`, `scripts/test.sh` | C-14; 17 s8 item 47 | generated, NOT EXECUTED |
| ADR-013 | `docs/adr/ADR-013-loopback-binding-token-admin-lab-endpoints.md` | `application.properties`, `admin/*`, `lab/LabController.java` | `SecureDefaultsTest`, `AdminApiTest`, C-19 | generated, NOT EXECUTED |
| ADR-014 | `docs/adr/ADR-014-per-run-random-database-passwords.md` | `scripts/start.sh`, `scripts/lib.sh`, `db/init/10-roles-and-schemas.sh` | C-03, C-17; 17 s8 items 14, 49 | generated, NOT EXECUTED |
| ADR-015 | `docs/adr/ADR-015-payment-simulated-outside-the-transaction.md` | `ConfirmService.java`, `SimulatedPayment.java` | S02-04; 17 s8 item 34; pending P-14 | generated, NOT EXECUTED |
| ADR-016 | `docs/adr/ADR-016-schema-sql-initialisation-vs-flyway.md` | `db/schema.sql`, `spring.sql.init.mode` | C-15; 17 s8 item 32 | generated, NOT EXECUTED |

## 7. Spec section 7A.C: Week 02 comparisons and additional scenario assignments

| 7A.C requirement | Runnable variant | Script or command | Expected observation doc | Blank results table | Status |
|---|---|---|---|---|---|
| platform threads vs virtual threads on the same JDBC workload | `start.sh` with and without `--vthreads`, pool 2 and 10; endpoint `/lab/hold` | S02-05; L-06; E-02, E-03 in `docs/11-PERFORMANCE.md` | `docs/09-SCENARIOS.md` section 6; `docs/18-TECHNOLOGY-COMPARISONS.md` | yes | generated, NOT EXECUTED (C-06; 17 s8 items 29, 42, 50) |
| bounded vs unbounded admission | `start.sh --unbounded` (lab mode) versus default lanes | S02-07; L-06; E-05, E-06 | `docs/09-SCENARIOS.md` section 8; ADR-010 | yes | generated, NOT EXECUTED |
| HikariCP pool sizes 2, 5, 10 | `start.sh --pool 2\|5\|10` | S02-06; E-01, E-07, E-09 | `docs/09-SCENARIOS.md` section 7; ADR-008 | yes | generated, NOT EXECUTED |
| slow SQL and pool timeout | `/lab/hold?ms=1500` at pool 2; Hikari timeout 1000 ms | S02-08; L-09, L-10 | `docs/09-SCENARIOS.md` section 9 | yes | generated, NOT EXECUTED (17 s8 item 40) |
| `synchronized` pinning on Java 21 | `/lab/pin` versus `/lab/nopin` with `--vthreads --carriers 2`; `jfr.sh pinned` | S02-09; L-11 | `docs/09-SCENARIOS.md` section 10 | yes | generated, NOT EXECUTED (17 s8 item 21; C-06, C-11, C-20) |
| context propagation and cancellation | `RequestContext.wrap` versus a naive executor; `X-Deadline-Ms`; client disconnect | S02-10 | `docs/09-SCENARIOS.md` section 11; ADR-011 | yes | generated, NOT EXECUTED (17 s8 item 33) |
| atomic stock update vs unsafe read-modify-write | `AtomicCheckoutStrategy` on 20201 versus `UnsafeCheckoutStrategy` on 20203 | S02-03; L-07 (hot SKU) | `docs/09-SCENARIOS.md` section 4; ADR-003 | yes | generated, NOT EXECUTED |
| optimistic and pessimistic locking compared with the atomic update (ADR-003) | documented comparison; the pessimistic ordering hazard is the RB-07 deadlock | none runnable (argument and the lock-order analysis only) | `docs/18-TECHNOLOGY-COMPARISONS.md`, ADR-003 | n/a | generated, NOT EXECUTED; no variant implemented |
| independent variants, own start/stop/test path; heavyweight alternatives sequential | one module; variants selected by flags (`--unbounded`, `--vthreads`, `--pool`, `--baseline`, `--lab`); scenarios run sequentially | `scripts/run-scenario.sh all` | `docs/09-SCENARIOS.md` section 12 (running order) | n/a | generated, NOT EXECUTED |

## 8. Spec section 7A.D (million-user laboratory)

Applicability decided in `GENERATION_BRIEF.md` section 8 and restated in `docs/11-PERFORMANCE.md` section 1. Everything here is a local, small-scale demonstration of the mechanism; no million-user claim is made and no number is measured.

| 7A.D item | Applies to Week 02? | Evidence (document, scenario, load profile) | Status |
|---|---|---|---|
| 1 uncached reads exhaust connections; platform vs virtual threads, the bottleneck stays the database | yes | S02-05, S02-06; L-01 .. L-06; E-01 .. E-03; `docs/11-PERFORMANCE.md` section 4 | generated, NOT EXECUTED |
| 2 slow query and hold time, transaction scope | yes | S02-08; L-09, L-10; E-07; ADR-008 | generated, NOT EXECUTED |
| 3 bounded admission, deadlines, cancellation, pool sizing, load shedding, protected checkout capacity | yes | S02-07, S02-10; L-05, L-06; E-05, E-06; ADR-010, ADR-011 | generated, NOT EXECUTED |
| 4 caches, stampede, hot key | no | hosted in Week 13; no cache exists in Week 02 (reads go to the database on purpose, which is what makes item 1 visible) | n/a, reason recorded |
| 5 connection budget across replicas (arithmetic only) | partly: the connection-budget part | `docs/11-PERFORMANCE.md` section 2 (about 97 usable connections, replicas times pool size), `docs/19-CAPACITY-PLANNING.md`; read replicas, sharding and hot partitions are hosted in Week 14 | generated; arithmetic only, no replica is run |
| 6 broker backlog (Kafka, RabbitMQ) | no | hosted in Weeks 11 and 15; no broker in Week 02 | n/a, reason recorded |
| 7 ten buyers and three phones, expiry, duplicate request | yes | S02-01, S02-02, S02-03, S02-04; L-07, L-08; E-09, E-10 | generated, NOT EXECUTED |
| 8 full capacity model | no | hosted in Week 15; `docs/19-CAPACITY-PLANNING.md` links to [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | n/a, reason recorded |

Load profiles defined in `docs/11-PERFORMANCE.md` section 8: LP-01 steady reads, LP-02 sudden burst, LP-03 hot SKU, LP-04 mixed checkout, LP-05 recovery. Commands L-01 .. L-11 start at 10, 50 and 100 users and never exceed 200 locally.

## 9. Spec section 7A.E: completion gates

| Gate | Week 02 evidence | Status |
|---|---|---|
| every comparison variant, scenario ID, ADR, migration drill, load profile and the five additional documents are in the manifest and catalogue | the root manifest and catalogue are maintained outside this folder: [../00-foundation/ARCHITECTURE_CATALOG.md](../00-foundation/ARCHITECTURE_CATALOG.md), [../00-foundation/PROGRESS.md](../00-foundation/PROGRESS.md) | to be reconciled by the repository owner |
| root `SCENARIO_COVERAGE.md` maps requirements to project, source, script, test, documentation, status | [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md) links here | generated |
| six daily lessons integrating the new labs, core 90-minute work separated from optional | `docs/16-DAILY-LESSONS.md` | generated, NOT EXECUTED |
| mandatory artefacts generated and statically checked for consistency | this file and `docs/17-VERIFICATION.md` section 2 | statically reviewed by reading only |
| execution, measured performance and learning mastery are separate statuses | all documents: NOT EXECUTED; result tables blank | pending |

## 10. Open items (coverage gaps found while mapping)

| Gap | Impact on coverage | Reference |
|---|---|---|
| nothing was compiled, started or run | every row is `generated`; Boot 4, Spring 7, Hikari 7 and Jackson 3 behaviour is UNVERIFIED | 17 s8 items 29, 30; C-01, C-14 |
| no scenario or test for the authorised-but-expired payment hazard or for replaying an EXPIRED key | ADR-004 and ADR-015 choices rest on reading | 17 s8 items 24, 34, 36; pending P-12, P-14 |
| the caller deadline does not reach a running checkout statement | S02-10 shows the entry and admission part only | 17 s8 item 33; pending P-13 |
| lock-order deadlock between expiry and re-checkout has a runbook but no scenario and no test | RB-07 and PM-06 are PREDICTED analysis | 17 s8 item 18; pending P-02 |
| some work bypasses the admission lanes (`/admin/expire`, expiry worker, `/lab/pin`, `/lab/nopin`, `/lab/context`) | shedding claims of S02-07 apply to the lane-controlled endpoints only | 17 s8 items 26, 35, 44; pending P-15 |
| pinning is reported, not asserted | S02-09 can pass without showing pinning | 17 s8 item 21 |
| database down looks like `db_busy` | no scenario separates the two | 17 s8 item 40 |
| load generator percentiles exclude timeouts; the closed model does not use intended send time | latency tables can be optimistic | 17 s8 item 46; pending P-09 |
| tests share one schema and run sequentially only | concurrency coverage inside the suite is limited to what a single test creates | 17 s8 item 47 |
| non-lab statement timeout (SQLSTATE 57014) mapping is unproven | the 504 branch of the handler is untested outside lab endpoints | 17 s8 items 7, 30; pending P-01; C-12 |
| no queue-depth metrics beyond in-process counters, no tracing, no alerting | operational visibility limited to `/admin/stats`, actuator, `pg_stat_activity`, dumps, JFR | `docs/20-INCIDENTS-AND-RCA.md` sections 1, 5 |
| stray files: `scripts/reset.sh.x`, header fragments in `scenarios/S02-09.sh` | cosmetic; the stray file would ship in the ZIP | 17 s8 items 37, 38 |
| every number is a prediction | no row can move past `generated` before the Mac runs | `docs/17-VERIFICATION.md` section 5 |
