# Week 03 scenario coverage (PocketBank)

Maps every Week 03 requirement of spec sections 4, 4A, 5, 7 and 7A (A, B, C, D, E) to source, script, test, documentation and execution status. All paths are relative to `week-03/`; Java paths without a prefix are under `src/main/java/com/senior/pocketbank/` (main) or `src/test/java/com/senior/pocketbank/` (test, named explicitly as tests). The repository-wide view is
[../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md); the plan is [../00-foundation/ROADMAP.md](../00-foundation/ROADMAP.md); the spec is [../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md](../00-foundation/spec/Senior_Architect_Claude_Master_Prompt_v3.md).

Status of every row: **GENERATED, NOT EXECUTED.** `generated` means the files exist; it does not mean they compile or work. Nothing was compiled, started or run on the generation machine (no Docker, no PostgreSQL, no MongoDB, no Maven build). The commands that decide the status are the checks C-01 .. C-20 in
[docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) (heading "Checks C-01 .. C-20"); known defects and limitations are in its section 8 (cited here as "17 section 8 item N"; 83 items, 38 FIXED by reading, 45 OPEN).
Status vocabulary: `pending` - `generated` - `statically reviewed` - `executed`. Every number in the documents is PREDICTED, ILLUSTRATIVE, an ESTIMATE or UNVERIFIED; measurement tables are blank. Commands that depend on macOS, Docker, PostgreSQL, MongoDB or Spring Boot 4 are marked "verify on the Mac". The whole MongoDB variant is UNVERIFIED; no document claims that MongoDB lacks ACID or transactions (the comparison is about transaction scope, retry behaviour and modelling cost).

Layout note: the spec names a per-week project folder (`03-banking-transactions`); this repository keeps everything of Week 03 in `week-03/` (same content, different folder name), as in Weeks 01 and 02. Stack: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on platform threads, JDBC primary (`JdbcClient`), JPA comparison variant, MongoDB replica-set comparison variant (UNVERIFIED), HikariCP, PostgreSQL 16 in Docker Compose (project `pocketbank-w03`, containers `pocketbank-w03-db` and `pocketbank-w03-mongo`), ports 20301 (app), 20302 (PostgreSQL), 20303 (MongoDB, compose profile `mongo`), all bound to 127.0.0.1. One application instance at a time (`start.sh --persistence jdbc|jpa|mongo`).
Money is simulated INR as a `long` of minor units (1000000 = INR 10,000.00; the standard transfer is 50000 = INR 500.00); the fixture total is 2000000.

## 1. Spec section 4: Week 03 row

Concepts (spec row 03, `03-banking-transactions`): relational architecture, ACID, MVCC, isolation, indexes, query plans, optimistic and pessimistic locking.

| Concept | Documented in | Demonstrated by (source or script) | Test | Status |
|---|---|---|---|---|
| Relational architecture (constraints, foreign keys, projection plus ledger) | `docs/03-ARCHITECTURE.md`, `docs/04-CONCEPTS.md`, `docs/adr/ADR-003-money-as-integer-minor-units.md`, `docs/adr/ADR-004-immutable-ledger-with-balance-projection.md` | `src/main/resources/db/schema.sql` (CHECK, FOREIGN KEY, UNIQUE, `bigint`), `engine/jdbc/JdbcSql.java` | `SchemaConstraintsTest` (16 tests) | generated, NOT EXECUTED |
| ACID: atomicity of the two legs, consistency through invariants, isolation, durability | `docs/04-CONCEPTS.md`, `docs/05-NOTES.md`, ADR-004, ADR-005 | `engine/jdbc/JdbcTransferEngine.java` (one transaction per attempt), `lab/LabController.java` `failAt` | `TransferContractTest` injected-failure tests; S03-05 | generated, NOT EXECUTED |
| MVCC and snapshots (what a reader sees while a writer is open) | `docs/04-CONCEPTS.md`, ADR-007 | `lab/IsolationProbe.java`, `service/AuditService.java` (reconciliation in one read-only REPEATABLE READ transaction) | `UnsafeAndIsolationTest` (probe tests); `ReconciliationTest`; S03-08 | generated, NOT EXECUTED (check C-05; 17 section 8 items 15, 63, 65) |
| Isolation levels READ COMMITTED, REPEATABLE READ, SERIALIZABLE, anomalies | `docs/04-CONCEPTS.md`, `docs/18-TECHNOLOGY-COMPARISONS.md` (CMP-03), ADR-007 | `domain/Isolation.java`, `engine/jdbc/JdbcTransferEngine.java` (a transaction template per level), `/lab/isolation-probe` | `UnsafeAndIsolationTest`; S03-03, S03-08 | generated, NOT EXECUTED (C-05, C-06) |
| Indexes and query plans | `docs/04-CONCEPTS.md`, `docs/18-TECHNOLOGY-COMPARISONS.md` (CMP-02), `docs/19-CAPACITY-PLANNING.md` | `src/main/resources/db/lab/plan-lab.sql`, `scripts/seed-plan-lab.sh`, `scripts/db.sh plan`, `/lab/statement` | `LabEndpointsTest` (statement tests); S03-09 | generated, NOT EXECUTED (C-10; 17 section 8 item 54) |
| Optimistic locking (version column), pessimistic locking (`FOR UPDATE`), conditional update | `docs/04-CONCEPTS.md`, `docs/18-TECHNOLOGY-COMPARISONS.md` (CMP-04), ADR-005, ADR-006 | `engine/jdbc/JdbcTransferEngine.java` (`conditionalUpdate`, `pessimistic`, `optimistic`), `engine/jpa/JpaTransferEngine.java`, `domain/Strategy.java` | `TransferContractTest` strategy tests; `DeadlockAndRetryTest`; S03-07 | generated, NOT EXECUTED (C-12; 17 section 8 items 13, 58) |
| Deadlock, lock order, bounded retry with full jitter | `docs/04-CONCEPTS.md`, ADR-005, ADR-008 | `domain/LockOrder.java`, `service/RetryPolicy.java`, `service/TransferService.java`, `engine/jdbc/SqlStates.java` | `DeadlockAndRetryTest`; `RetryExhaustionTest`; `RetryPolicyTest`; `SqlStatesTest`; S03-06 | generated, NOT EXECUTED (C-06, C-07; 17 section 8 items 24, 54, 67) |
| Idempotency (unique key, replay, key reuse) | ADR-009 | `engine/jdbc/JdbcTransferEngine.java` (`findReplay`, `replayAfterRace`), `schema.sql` (`transfers_idempotency_key_key`) | `TransferContractTest` replay and duplicate-key tests; `SchemaConstraintsTest` | generated, NOT EXECUTED (17 section 8 items 18, 25) |
| Reconciliation as an audit | ADR-012 | `service/AuditService.java`, `engine/jdbc/JdbcAuditEngine.java`, `api/AuditController.java`, `scripts/db.sh invariants` | `ReconciliationTest` (8 tests) | generated, NOT EXECUTED (17 section 8 item 69: blind spots) |
| Connection pool and hold time (Little's Law, hot-row ceiling) | `docs/11-PERFORMANCE.md`, `docs/19-CAPACITY-PLANNING.md`, [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | `src/main/resources/application.properties` (pool 10, connection timeout 1000 ms, `lock_timeout` 3 s, `statement_timeout` 5 s), `lab/LoadGenerator.java`, `lab/TransferClient.java` | S03-07, S03-10 (direction only) | generated, NOT EXECUTED (C-20) |

Mandatory practical scenarios of section 4 (spec: concurrent transfers, lost updates, deadlock and retry, rollback, slow queries, reconciliation, invariant total balance):

| Spec scenario | Scenario id | Script | Flawed baseline (isolated) | Corrected implementation | Doc | Status |
|---|---|---|---|---|---|---|
| concurrent transfers, invariant total balance | S03-02 | `scenarios/S03-02.sh` | none (concurrency is the stress) | default strategy (conditional UPDATE, ordered locks) | `docs/09-SCENARIOS.md` heading "S03-02" | generated, NOT EXECUTED (17 section 8 item 79) |
| lost updates | S03-03 | `scenarios/S03-03.sh` | `UNSAFE_READ_MODIFY_WRITE` at READ COMMITTED (lab mode only, `gapMs` 150) | REPEATABLE_READ and SERIALIZABLE with retry; CONDITIONAL_UPDATE | heading "S03-03" | generated, NOT EXECUTED (17 section 8 items 14, 24) |
| deadlock and retry | S03-06 | `scenarios/S03-06.sh` | `lockOrder` REQUEST with `gapMs` 200 (lab mode only) | `lockOrder` ID; bounded retry; the same key | heading "S03-06" | generated, NOT EXECUTED (17 section 8 items 24, 54) |
| rollback | S03-05 | `scenarios/S03-05.sh` | `failAt` AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER (lab mode only) | one transaction; the same key then commits | heading "S03-05" | generated, NOT EXECUTED |
| slow queries | S03-09 (and S03-10 for lock waits) | `scenarios/S03-09.sh`, `scenarios/S03-10.sh` | unindexed statement query; a `gapMs` 2000 holder | index `(account_id, id DESC)`; timeouts and recovery | headings "S03-09", "S03-10" | generated, NOT EXECUTED (17 section 8 items 54, 74) |
| reconciliation | S03-01, S03-02, S03-03, S03-04, S03-05 (every scenario ends with the audit) | `scripts/lib.sh` (`reconcile_state`), `scripts/db.sh invariants` | negative: S03-03 and S03-12 (non-transactional) are expected to report a broken audit | `service/AuditService.java` | headings "S03-01" .. "S03-05" | generated, NOT EXECUTED (17 section 8 items 42, 69) |

## 2. Spec section 4A: PocketBank

| 4A requirement | Source | Script | Test | Documentation | Status |
|---|---|---|---|---|---|
| Business workflow: account holders transfer money; the auditor reconciles the ledger; no external banking integration | `api/TransferController.java`, `AccountController.java`, `AuditController.java`, `service/TransferService.java`, `AuditService.java` | `scripts/health.sh`, `seed.sh`, S03-01 | `TransferContractTest` (via `JdbcTransferContractTest`, `JpaTransferContractTest`); `ReconciliationTest` | `README.md`, `docs/01-REQUIREMENTS.md`, `docs/03-ARCHITECTURE.md` | generated, NOT EXECUTED |
| Fixture: accounts A and B each INR 10,000 (`ACC-A`, `ACC-B`, 1000000 minor units each, total 2000000) | `service/FixtureService.java`, `engine/jdbc/JdbcFixtureEngine.java`, `engine/mongo/MongoFixtureEngine.java`, `application.properties`, `schema.sql` | `scripts/seed.sh [--accounts N] [--balance MINOR]`, `POST /admin/fixture/reset` (token and `confirm=RESET-POCKETBANK`) | `SchemaConstraintsTest` (fixture rows); `AdminApiTest` (reset tests); `AbstractPocketBankTest` resets before each test | `docs/07-CONFIGURATION.md`, `docs/08-RUNBOOK.md`, FR-01 in `docs/01-REQUIREMENTS.md` | generated, NOT EXECUTED |
| Transfer of INR 500 (50000 minor units) from A to B | `api/TransferController.java`, `engine/jdbc/JdbcTransferEngine.java` (`conditionalUpdate`), `JdbcSql.java` | S03-01 (balances 950000 and 1050000) | `TransferContractTest#healthyTransferMovesMoneyAndReturnsTheCreatedShape` | `docs/09-SCENARIOS.md`, AC-01 | generated, NOT EXECUTED |
| Immutable ledger and balances (append-only trigger; balance is a projection kept in the same transaction) | `schema.sql` (trigger function `pb_ledger_immutable`), `JdbcTransferEngine.java` | S03-01 (ledger lines), S03-03 (negative) | `SchemaConstraintsTest` (append-only tests, TRUNCATE not blocked); `ReconciliationTest#ledgerRowsCannotBeDeletedToHideACorruption` | ADR-004, `docs/12-SECURITY.md` | generated, NOT EXECUTED (C-11; 17 section 8 items 11, 12) |
| Concurrent transfers preserve total INR 20,000 | `engine/jdbc/JdbcTransferEngine.java`, `service/TransferService.java` | S03-02 (200 mixed transfers), S03-04, S03-07 | `TransferContractTest#concurrentMixedTransfersKeepTheTotalAndReconcile` and the three strategy tests (barriers) | ADR-005, `docs/09-SCENARIOS.md` | generated, NOT EXECUTED (17 section 8 items 49, 79) |
| Insufficient funds rejected (422, nothing written) | `JdbcTransferEngine.java#debitGuarded`, `JdbcSql.java#DEBIT_GUARDED`, `JpaTransferEngine.java#debit` | S03-04: **30 transfers of 50000 at `--concurrency 10`** from an account holding 100000 (exactly 2 commit, 28 refused); assertions still 15 (17 section 8 item 71 FIXED: concurrency equals the pool size so a pool timeout cannot flake the exact counts) | `TransferContractTest#insufficientFundsGives422AndNothingIsWritten`, `#spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused` | ADR-005, AC-04 | generated, NOT EXECUTED (17 section 8 items 5, 67, 71) |
| Injected failure rolls back both legs | `lab/LabController.java` (`failAt`), `JdbcTransferEngine.java`, `domain/FailAt.java` | S03-05 (AFTER_DEBIT, AFTER_CREDIT, AFTER_LEDGER; same key then commits) | `TransferContractTest` injected-failure tests (after debit, after credit, after ledger) | ADR-004, AC-05 | generated, NOT EXECUTED |
| Opposite lock order produces a controlled deadlock and retry | `domain/LockOrder.java`, `JdbcTransferEngine.java#debitFirst`, `service/RetryPolicy.java`, `service/TransferService.java`, `compose.yaml` (`deadlock_timeout=500ms`) | S03-06 (A: REQUEST order, B: ID order control, C: one attempt gives 503 `try_again`) | `DeadlockAndRetryTest#oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit`, `#lockOrderIdNeverDeadlocksForTheSameOppositePair`; `RetryExhaustionTest` | ADR-005, ADR-008, AC-06, AC-07 | generated, NOT EXECUTED (C-07; 17 section 8 items 24, 54) |
| Compare isolation levels and query plans | `lab/IsolationProbe.java`, `lab/LabController.java`, `plan-lab.sql`, `scripts/db.sh plan` | S03-03, S03-08, S03-09 | `UnsafeAndIsolationTest`; `LabEndpointsTest` (statement tests) | `docs/18-TECHNOLOGY-COMPARISONS.md`, ADR-007, AC-10, AC-11 | generated, NOT EXECUTED (C-05, C-10) |
| Idempotency key, replay, key reuse refused | `JdbcTransferEngine.java` (`findReplay`), `schema.sql` (UNIQUE) | S03-01, S03-05 | `TransferContractTest` (replay, reuse, concurrent duplicate tests); `SchemaConstraintsTest`; `SqlStatesTest` | ADR-009, INV-ONCE | generated, NOT EXECUTED (17 section 8 items 18, 25) |
| Pool exhaustion and bounded waits | `application.properties`, `compose.yaml`, `api/ApiExceptionHandler.java` (503 `db_busy`, 503 `try_again`, 504) | S03-10 (pool of 3) | `RetryExhaustionTest` (retry bound only); the 504 mapping is not forced (pending P-04, P-09, P-15 in `docs/10-TESTING.md`) | `docs/11-PERFORMANCE.md`, ADR-008 | generated, NOT EXECUTED (C-20; 17 section 8 items 50, 54) |
| JDBC versus JPA on the same contract | `engine/jdbc/*`, `engine/jpa/*`, `port/*` | `start.sh --persistence jdbc|jpa`, S03-11 | `JdbcTransferContractTest`, `JpaTransferContractTest` (43 inherited tests each) | ADR-010, `docs/18-TECHNOLOGY-COMPARISONS.md` (CMP-01) | generated, NOT EXECUTED (C-12; 17 section 8 items 58, 59, 66, 68) |
| PostgreSQL versus a MongoDB replica-set transfer variant (UNVERIFIED) | `engine/mongo/*`, `compose.yaml` (profile `mongo`), `db/mongo/init-replset.sh`, `init-replset.js` | `bash scripts/db-up.sh --mongo`, `start.sh --persistence mongo`, S03-12 (SKIPPED when the Mongo container is absent) | `MongoTransferContractTest` (43 inherited plus 1; SKIPPED without `POCKETBANK_TEST_MONGO_PASSWORD`) | ADR-011, CMP-05 and CMP-07 | generated, NOT EXECUTED; UNVERIFIED (C-13, C-14; 17 section 8 items 16, 17, 51, 52, 53, 80) |
| Observation: pool and 12 transfer counters, `pg_stat_activity`, locks, plans, thread dump, JFR | `admin/AdminController.java` (`/admin/stats`), `service/TransferMetrics.java`, `scripts/db.sh` (`activity`, `locks`, `plan`, `invariants`), `thread-dump.sh`, `jfr.sh` | S03-06, S03-07, S03-10 | `AdminApiTest` (stats tests) | `docs/20-INCIDENTS-AND-RCA.md` heading "1. Observability inventory (what a responder actually has)" | generated, NOT EXECUTED (17 section 8 items 54, 68, 76, 77) |
| Security defaults: loopback, token admin, lab endpoints 404 when off, unsafe options refused, generated secrets | `application.properties`, `admin/AdminAuth.java`, `config/EngineConfig.java`, `api/LabDisabledController.java`, `scripts/lib.sh` | `scripts/start.sh` | `SecureDefaultsTest`; `AdminDisabledApiTest`; `AdminApiTest` | `docs/12-SECURITY.md`, ADR-014, ADR-015 | generated, NOT EXECUTED (C-17, C-19; 17 section 8 items 9, 20, 21, 62, 73, 74) |
| Load testing: open and closed models, coordinated omission recorded | `lab/LoadGenerator.java`, `lab/TransferClient.java`, `lab/Cli.java` | `scripts/load.sh`, L-01 .. L-14 | none (pending P-01 and P-03 in `docs/10-TESTING.md`) | `docs/11-PERFORMANCE.md` | generated, NOT EXECUTED (17 section 8 items 56, 64) |
| Acceptance tests and scenario scripts | `src/test/java/**`, `scenarios/*.sh` | `scripts/test.sh`, `scripts/run-scenario.sh` | 161 declared `@Test` in 14 classes that declare tests (counted by reading); PREDICTED executions 203 without MongoDB, 247 with it | `docs/10-TESTING.md` | generated, NOT EXECUTED (C-15; 17 section 8 items 23, 56) |
| Expand technical scenarios into named IDs with preconditions, commands, assertions, recovery, cleanup | `scenarios/S03-01.sh` .. `S03-12.sh` (headers) | `bash scripts/run-scenario.sh list` | scenario assertions | `docs/09-SCENARIOS.md` | generated, NOT EXECUTED |
| Hardware-dependent numbers only after execution | all result tables blank | n/a | n/a | every document marks PREDICTED / ILLUSTRATIVE / ESTIMATE / ASSUMPTION / UNVERIFIED | generated |

## 3. Spec section 5: documentation contract (22 documents, README, ADRs)

Existence of every file is checked by the commands in `docs/17-VERIFICATION.md` (heading "Generation checklist (what exists, by reading)"; run them on the Mac). Status of each: generated, NOT EXECUTED.

| Spec item | File | Main source or script evidence it describes |
|---|---|---|
| README | `README.md` | all |
| 01 requirements | `docs/01-REQUIREMENTS.md` | acceptance matrix FR, NFR, INV and AC ids; sections below |
| 02 setup | `docs/02-SETUP.md` | `scripts/lib.sh`, `_mvn.sh`, `db-up.sh`, `pom.xml`, `compose.yaml` |
| 03 architecture | `docs/03-ARCHITECTURE.md` | `api/*`, `service/*`, `port/*`, `engine/*`, `schema.sql` |
| 04 concepts | `docs/04-CONCEPTS.md` | whole project |
| 05 notes | `docs/05-NOTES.md` | whole project |
| 06 code walkthrough | `docs/06-CODE-WALKTHROUGH.md`, generated listings `docs/06a-SOURCE-LISTING-MAIN.md`, `06b-SOURCE-LISTING-TEST.md`, `06c-SOURCE-LISTING-SCRIPTS.md` | every file under `src/`, `scripts/`, `scenarios/`, `db/` |
| 07 configuration | `docs/07-CONFIGURATION.md` | `application.properties`, `env.example`, `scripts/lib.sh`, `compose.yaml` |
| 08 runbook | `docs/08-RUNBOOK.md` | `start.sh`, `stop.sh`, `health.sh`, `db-up.sh`, `reset.sh` |
| 09 scenarios | `docs/09-SCENARIOS.md` | `scenarios/S03-01.sh` .. `S03-12.sh` |
| 10 testing | `docs/10-TESTING.md` | `src/test/java/**` |
| 11 performance | `docs/11-PERFORMANCE.md` | `lab/LoadGenerator.java`, `lab/TransferClient.java`, `scripts/load.sh` |
| 12 security | `docs/12-SECURITY.md` | `AdminAuth.java`, `AdminController.java`, `ApiExceptionHandler.java`, `application.properties`, `compose.yaml`, scripts |
| 13 questions | `docs/13-QUESTIONS.md` | whole project |
| 14 cloud mapping | `docs/14-CLOUD-MAPPING.md` | [../00-foundation/CLOUD_EQUIVALENCE.md](../00-foundation/CLOUD_EQUIVALENCE.md) |
| 15 leadership | `docs/15-LEADERSHIP.md` | ADRs, `docs/20-INCIDENTS-AND-RCA.md` |
| 16 daily lessons | `docs/16-DAILY-LESSONS.md` | scenarios and scripts |
| 17 verification | `docs/17-VERIFICATION.md` | checks C-01 .. C-20; known defects section 8 (83 items) |
| adr | `docs/adr/README.md`, `ADR-001` .. `ADR-016` | see section 6 |

Also in the folder: `GENERATION_BRIEF.md` (the authoring contract, kept for reproducibility).

## 4. Spec section 7: scenario and code quality rules

| Rule | Where satisfied | Status |
|---|---|---|
| `start.sh`, `stop.sh`, `health.sh`, `seed.sh`, `test.sh`, `run-scenario.sh` with documented invocation | `scripts/*.sh` (header comments; `docs/08-RUNBOOK.md`) | generated, NOT EXECUTED |
| guarded `reset.sh` (opt-in `--yes`, path check, aborts if `docker compose down -v` fails) | `scripts/reset.sh` | generated, NOT EXECUTED (17 section 8 items 8, 73) |
| fail clearly, bounded waits, no sudo, no unrelated files | `scripts/lib.sh` (`die`, bounded `wait_ready`), `stop.sh` (pid and command check), load generator duration and user caps | generated, NOT EXECUTED (17 section 8 items 6, 72) |
| unique Compose project name and non-default ports | project `pocketbank-w03`; ports 20301 / 20302 / 20303 on 127.0.0.1 | generated, NOT EXECUTED (C-08) |
| executable permission commands, macOS-compatible syntax (bash 3.2) | `docs/02-SETUP.md`, `docs/08-RUNBOOK.md` (commands use `bash scripts/x.sh`) | generated, NOT EXECUTED (C-16) |
| curl examples and automated assertions | `docs/09-SCENARIOS.md`, `scripts/lib.sh` assert helpers, scenario scripts | generated, NOT EXECUTED |
| repeatable from a known state | every scenario resets the fixture first (`fixture_reset`); scenarios that restart the application do so in a subshell | generated, NOT EXECUTED (17 section 8 items 24, 41) |
| intentionally flawed baseline isolated and clearly marked | `UNSAFE_READ_MODIFY_WRITE`, `LockOrder.REQUEST`, `failAt`, `gapMs`, `transactional:false`: lab mode only, refused at start-up and by the production endpoint | `SecureDefaultsTest`, `LabEndpointsTest`; generated, NOT EXECUTED (17 section 8 items 9, 28) |
| never expose insecure lab endpoints beyond localhost | `server.address=127.0.0.1`; `/lab/**` answers 404 when lab mode is off; `LoadGenerator` loopback guard; Compose ports bound to 127.0.0.1 | `SecureDefaultsTest`; generated, NOT EXECUTED (17 section 8 items 21, 74; `docs/12-SECURITY.md` R-14 for the Host header) |
| timeouts and bounded resources for failure injection | `gapMs` 0..2000, `limit` 1..200, transaction timeout 5 s, `lock_timeout` 3 s, `statement_timeout` 5 s, Hikari timeout 1000 ms, retry 5 attempts | `LabEndpointsTest`, `RetryExhaustionTest`; generated, NOT EXECUTED (17 section 8 items 3, 74) |
| acceptance matrix requirement - file - scenario - test - evidence | `docs/01-REQUIREMENTS.md` (acceptance matrix) | generated |
| happy path | `TransferContractTest#healthyTransferMovesMoneyAndReturnsTheCreatedShape`; S03-01 | generated, NOT EXECUTED |
| invalid input | `TransferContractTest` validation tests; `AdminApiTest` ranges; `LabEndpointsTest` parameter tests; `SchemaConstraintsTest`; negative-test catalogue in `docs/10-TESTING.md` | generated, NOT EXECUTED (17 section 8 items 29, 30) |
| concurrency or contention | `TransferContractTest` (barriers), `UnsafeAndIsolationTest`, `DeadlockAndRetryTest`, `RetryExhaustionTest`; S03-02, S03-03, S03-04, S03-06, S03-07 | generated, NOT EXECUTED (17 section 8 items 14, 24, 49) |
| dependency failure | the database is the dependency: `RetryExhaustionTest`, injected failures, S03-05, S03-10, S03-12 (Mongo, UNVERIFIED) | partial: no scenario stops the PostgreSQL container, and a database that is down is reported as `db_busy` like a saturated pool (17 section 8 item 50; `docs/20-INCIDENTS-AND-RCA.md` RB-04, RB-11) |
| recovery | S03-05 (same key commits after a rollback), S03-06 part C, S03-10 (pool recovers), `reset.sh`, `seed.sh` | generated, NOT EXECUTED |
| duplicate or retry behaviour | S03-01, S03-05, S03-06; `TransferContractTest` (concurrent duplicate key, exact funds); `RetryExhaustionTest` | generated, NOT EXECUTED (17 section 8 items 18, 25) |
| operational visibility | `/admin/stats` (12 counters and pool), `/actuator`, `db.sh activity|locks|plan|invariants`, thread dump, JFR, `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED (17 section 8 items 68, 76, 77) |
| real PostgreSQL for locking and isolation tests, never H2 | Compose PostgreSQL 16 for tests, scenarios and `psql` | generated, NOT EXECUTED (ADR-002, ADR-013) |
| deterministic concurrency barriers instead of sleeps | `support/Concurrent.java`, `Waits.java` (test side), latches and barriers plus a 500 ms `gapMs`; scenarios use short sleeps and polling | partial (17 section 8 item 24; `docs/10-TESTING.md` heading "7. Flakiness risks") |
| performance separated from correctness | `docs/11-PERFORMANCE.md` heading "14. Correctness gates for every performance run"; scenarios assert safety properties and physical bounds, never speed | generated |

## 5. Spec section 7A.A: failure-first workflow, per scenario

Each scenario script header carries: ID, title, business impact, prerequisites, working directory, configuration key to change, predicted symptoms, diagnostic hypotheses and evidence, fix, rollback, cleanup, production adaptation. `docs/09-SCENARIOS.md` adds startup and readiness, baseline command, fault injection, observation commands, root cause, retest, invariants, assertions and pass/fail criteria, and a blank result table (sub-headings x.1 .. x.11 for each scenario).
The incident timeline, mitigation and blameless postmortem requirement is met by [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) (runbooks RB-01 .. RB-12, postmortems PM-01 .. PM-10, all fictional, plus a blank template and a prevention backlog B-01 .. B-19).

Assertion counts are read from the scenario scripts and `docs/09-SCENARIOS.md` (heading "How the scenarios are built" and the per-scenario sections); the Surefire-style counts of the automated tests are in `docs/10-TESTING.md` (heading "2. Inventory and count"). SKIPPED is never PASS: S03-12 without the Mongo container prints `scenario_result=SKIPPED assertions=0 failed=0` and exits 0.

| Scenario | Script | `docs/09-SCENARIOS.md` | Runbook in `docs/20-INCIDENTS-AND-RCA.md` | Postmortem | Assertions in script | Baseline vs fix or reason for none | Automated tests | Status |
|---|---|---|---|---|---|---|---|---|
| S03-01 | `scenarios/S03-01.sh` | heading "S03-01 Healthy transfer" | RB-06, RB-07 | PM-06 | 25 | verification of intended behaviour; no flawed baseline | `TransferContractTest` (healthy, replay, reuse, ledger tests), `ReconciliationTest` | generated, NOT EXECUTED |
| S03-02 | `scenarios/S03-02.sh` | heading "S03-02" | RB-04, RB-07 | none (RB-04 covers the `db_busy` tolerance) | 11 | no flawed baseline: concurrency is the stress; default strategy and ordered locks | `TransferContractTest#concurrentMixedTransfersKeepTheTotalAndReconcile` | generated, NOT EXECUTED (17 section 8 item 79, FIXED by reading: 10 threads = pool size, so `db_busy` from pool queueing cannot fail the tally) |
| S03-03 | `scenarios/S03-03.sh` | heading "S03-03" | RB-01, RB-07 | PM-01 | 16 | unsafe read-modify-write at READ COMMITTED (reported, never a failure) vs REPEATABLE_READ, SERIALIZABLE and CONDITIONAL_UPDATE | `UnsafeAndIsolationTest` (first six tests), `TransferContractTest` strategy tests | generated, NOT EXECUTED (17 section 8 items 14, 24) |
| S03-04 | `scenarios/S03-04.sh` | heading "S03-04" | RB-07 (books after refusals); RB-02 for the item 67 lock hold | none (healthy path) | 15 (30 transfers at `--concurrency 10`; item 71 FIXED) | verification; one atomic conditional UPDATE is the check | `TransferContractTest#insufficientFundsGives422AndNothingIsWritten`, `#spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused`, `DeadlockAndRetryTest#insufficientFundsIsNotRetried` | generated, NOT EXECUTED |
| S03-05 | `scenarios/S03-05.sh` | heading "S03-05" | RB-07; RB-08 for the Mongo analogue | PM-08 (Mongo analogue; none for PostgreSQL, where rollback is the verified behaviour) | 25 | `failAt` (lab) vs a clean retry with the same key | `TransferContractTest` (three injected-failure tests), `DeadlockAndRetryTest#anInjectedFailureIsNotRetried` | generated, NOT EXECUTED |
| S03-06 | `scenarios/S03-06.sh` | heading "S03-06" | RB-02 (RB-06 for the retry with the same key) | PM-02 | 17 fixed plus 2 or 11 conditional (timing dependent: a NOTE is printed when no deadlock formed) | lock order REQUEST (deadlock) vs ID (control); one attempt gives 503 `try_again` and the same key then commits | `DeadlockAndRetryTest`, `RetryExhaustionTest`, `RetryPolicyTest`, `SqlStatesTest` | generated, NOT EXECUTED (17 section 8 items 24, 54, 67) |
| S03-07 | `scenarios/S03-07.sh` | heading "S03-07" | RB-05 | PM-05 | 20 | OPTIMISTIC on a hot account (retry storm) vs CONDITIONAL_UPDATE and PESSIMISTIC; counters reported | `TransferContractTest` strategy tests, `DeadlockAndRetryTest#optimisticConflictsAreCountedAndTheTotalIsPreserved` | generated, NOT EXECUTED (17 section 8 items 13, 27) |
| S03-08 | `scenarios/S03-08.sh` | heading "S03-08" | RB-01 (anomaly family: lost update and write skew) | none | 10 | READ COMMITTED and REPEATABLE_READ anomalies vs SERIALIZABLE abort with 40001 | `UnsafeAndIsolationTest` (probe tests) | generated, NOT EXECUTED (17 section 8 items 15, 63, 65) |
| S03-09 | `scenarios/S03-09.sh` | heading "S03-09" | RB-10 | PM-10 | 8 plus 1 soft (the planner's choice is UNVERIFIED) | unindexed table (Seq Scan) vs index `(account_id, id DESC)` | `LabEndpointsTest` (statement tests) | generated, NOT EXECUTED (C-10; 17 section 8 item 54) |
| S03-10 | `scenarios/S03-10.sh` | heading "S03-10" | RB-03, RB-04 | PM-03, PM-04 | 17 | a `gapMs` 2000 holder and 8 transfers on a pool of 3 vs timeouts, load shedding and recovery | none that forces a pool timeout (pending P-09, P-15); `RetryExhaustionTest` for the retry bound | generated, NOT EXECUTED (17 section 8 items 40, 74, 76) |
| S03-11 | `scenarios/S03-11.sh` | heading "S03-11" | none (comparison, report only) | none | 45 | comparison: both adapters pass the same checks; counters side by side | `JdbcTransferContractTest`, `JpaTransferContractTest` | generated, NOT EXECUTED (17 section 8 items 54, 58, 68) |
| S03-12 | `scenarios/S03-12.sh` | heading "S03-12" | RB-08, RB-09 | PM-08, PM-09 | 22, or SKIPPED (`assertions=0`) | transactional run (`ClientSession`) vs `transactional:false` with `failAt` AFTER_DEBIT (deliberate partial failure) | `MongoTransferContractTest` (opt-in) | generated, NOT EXECUTED; UNVERIFIED (17 section 8 items 16, 51, 52, 53, 78) |

Not covered by a scenario but documented as runbooks: RB-11 (start-up and environment failures; every scenario depends on a working start) and RB-12 (admin and lab misuse; `SecureDefaultsTest` and `AdminApiTest` cover the controls).

Performance-lab recording requirements (7A.A second paragraph) and where each is satisfied:

| Required record | Where | Gap |
|---|---|---|
| warm-up | `LoadGenerator --warmup`; `docs/11-PERFORMANCE.md` (load commands); scenarios reset the fixture before measuring | `TransferClient` has no warm-up; first-run class compilation and JIT affect early requests |
| dataset | fixture of two accounts; 20 accounts at 100000000 minor units for steady load (L-01); plan lab tables for S03-09 (`seed-plan-lab.sh` fills 100000 rows per table; the size is fixed by `plan-lab.sql`, not configurable) | one currency, one hot account shape only (17 section 8 item 19) |
| concurrency, arrival rate | `--concurrency` (maximum 100) and `--users` (closed model), `--rate` (open model) | none |
| duration | `--duration` (LoadGenerator); `--transfers` (TransferClient) | TransferClient is count-bound, not time-bound |
| hardware, resource limits, versions | run header template in `docs/11-PERFORMANCE.md` (heading "9. Blank result templates") | to be filled on the Mac |
| repeated runs | method in `docs/11-PERFORMANCE.md` (heading "7. Laptop limits and a safe ramp" and "13. Interpretation guide") | not automated |
| throughput, p50/p95/p99, error and timeout rates | `LoadGenerator` output keys (`p95_incl_timeouts_ms`, `p99_incl_timeouts_ms`), `TransferClient` tallies | timeouts are censored samples (17 section 8 item 64) |
| CPU, memory, GC | `top`, `docker stats`, actuator metrics, JFR | collected by hand |
| queue depth, dependency metrics | `/admin/stats` (`pool.pending`, 12 counters), `pg_stat_activity`, `db.sh locks` | in-process counters only; Hikari metric names UNVERIFIED; no `pg_stat_statements` (17 section 8 item 68) |
| before and after under the same workload | E-01 .. E-13 in `docs/11-PERFORMANCE.md` (heading "12. Tuning experiments") | not executed |
| offered load vs completed throughput; users vs requests | `docs/11-PERFORMANCE.md` (headings on Little's Law and the open versus closed models) | none |
| open arrival-rate and closed virtual-user tests | `LoadGenerator --rate` (open) and `--users` (closed); `TransferClient --concurrency` (closed) | none |
| coordinated omission and generator saturation | `docs/11-PERFORMANCE.md` heading "6. Coordinated omission and generator saturation" | closed model measures from the actual send time (17 section 8 item 64) |
| start small, ramp within laptop limits | 10, 50, 100 users; hard cap 200 locally | none |
| blank measured-results tables; labelled illustrative examples | `docs/11-PERFORMANCE.md` (headings "9. Blank result templates", "10. Predicted behaviour (from the code, not measured)") | none |

## 6. Spec section 7A.B: additional documents and ADRs

| Item | File | Status |
|---|---|---|
| 18 technology comparisons (CMP-01 .. CMP-08) | `docs/18-TECHNOLOGY-COMPARISONS.md` | generated, NOT EXECUTED |
| 19 capacity planning (cross-reference to the Week 15 model) | `docs/19-CAPACITY-PLANNING.md`; [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md) | generated, NOT EXECUTED |
| 20 incidents and RCA | `docs/20-INCIDENTS-AND-RCA.md` | generated, NOT EXECUTED |
| 21 migration and evolution (one executable drill: M-01 expand and contract on the live `accounts` table, with reconciliation and rollback) | `docs/21-MIGRATION-AND-EVOLUTION.md` | generated, NOT EXECUTED |
| 22 decision defense | `docs/22-DECISION-DEFENSE.md` | generated, NOT EXECUTED |
| ADR index and decision map | `docs/adr/README.md` | generated |

| ADR | File | Decision grounded in | Evidence or pending experiment | Status |
|---|---|---|---|---|
| ADR-001 | `docs/adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md` | `pom.xml` (`java.version` 21, Boot 4.0.0), controllers | C-01, C-04, C-05, C-06, C-12, C-14; 17 section 8 items 22, 57, 58, 59 | generated, NOT EXECUTED |
| ADR-002 | `docs/adr/ADR-002-real-postgresql-not-h2.md` | `compose.yaml`, `schema.sql` | C-02, C-03, C-07, C-11; `SchemaConstraintsTest`, `UnsafeAndIsolationTest`; S03-03, S03-06, S03-08 | generated, NOT EXECUTED |
| ADR-003 | `docs/adr/ADR-003-money-as-integer-minor-units.md` | `domain/TransferCommand.java`, `api/Ids.java`, `schema.sql` (`bigint`) | C-04; `TransferContractTest` amount tests; 17 section 8 items 30, 57 | generated, NOT EXECUTED |
| ADR-004 | `docs/adr/ADR-004-immutable-ledger-with-balance-projection.md` | `schema.sql` (trigger), `JdbcTransferEngine.java` | C-11; `SchemaConstraintsTest`, `ReconciliationTest`; S03-01, S03-03, S03-05; items 11, 12 | generated, NOT EXECUTED |
| ADR-005 | `docs/adr/ADR-005-conditional-update-and-ordered-locks-by-default.md` | `JdbcTransferEngine.java` (`conditionalUpdate`, `debitFirst`), `domain/LockOrder.java` | C-05, C-07; `UnsafeAndIsolationTest`, `DeadlockAndRetryTest`; S03-02, S03-04, S03-06; item 67 | generated, NOT EXECUTED |
| ADR-006 | `docs/adr/ADR-006-optimistic-versus-pessimistic-locking.md` | `JdbcTransferEngine.java`, `JpaTransferEngine.java` | C-12; `TransferContractTest` strategy tests; S03-07; item 13 | generated, NOT EXECUTED |
| ADR-007 | `docs/adr/ADR-007-isolation-level-and-retry.md` | `domain/Isolation.java`, `lab/IsolationProbe.java` | C-05, C-06; `UnsafeAndIsolationTest`, `RetryExhaustionTest`; S03-03, S03-08; items 14, 15, 63 | generated, NOT EXECUTED |
| ADR-008 | `docs/adr/ADR-008-deadlock-avoidance-and-bounded-retry.md` | `service/RetryPolicy.java`, `service/TransferService.java`, `engine/jdbc/SqlStates.java` | C-06, C-07, C-20; `RetryPolicyTest`, `SqlStatesTest`, `DeadlockAndRetryTest`; S03-06, S03-10; items 24, 54 | generated, NOT EXECUTED |
| ADR-009 | `docs/adr/ADR-009-idempotency-key-with-unique-constraint.md` | `JdbcTransferEngine.java` (`findReplay`), `schema.sql` | C-04, C-06; `TransferContractTest`, `SchemaConstraintsTest`; S03-01; items 18, 25 | generated, NOT EXECUTED |
| ADR-010 | `docs/adr/ADR-010-jdbc-primary-jpa-comparison-variant.md` | `engine/jdbc/*`, `engine/jpa/*`, `port/*` | C-05, C-12; `JdbcTransferContractTest`, `JpaTransferContractTest`; S03-11; items 58, 59 | generated, NOT EXECUTED |
| ADR-011 | `docs/adr/ADR-011-mongodb-replica-set-transfer-variant.md` | `engine/mongo/*`, `compose.yaml` (profile `mongo`), `db/mongo/*` | C-13, C-14, C-18; `MongoTransferContractTest`; S03-12; items 16, 17, 51, 52, 53 | generated, NOT EXECUTED; UNVERIFIED |
| ADR-012 | `docs/adr/ADR-012-reconciliation-as-a-first-class-audit.md` | `service/AuditService.java`, `engine/jdbc/JdbcAuditEngine.java` | C-04, C-05; `ReconciliationTest`; S03-01, S03-03, S03-12; item 69 | generated, NOT EXECUTED |
| ADR-013 | `docs/adr/ADR-013-compose-postgresql-with-tests-against-it.md` | `compose.yaml`, `src/test/java/.../support/*`, `scripts/test.sh` | C-09, C-15, C-18; the whole suite; items 23, 49 | generated, NOT EXECUTED |
| ADR-014 | `docs/adr/ADR-014-loopback-token-admin-and-lab-endpoints.md` | `application.properties`, `admin/*`, `api/LabDisabledController.java`, `lab/LabController.java` | C-17, C-19; `SecureDefaultsTest`, `AdminApiTest`, `AdminDisabledApiTest`; items 20, 21 | generated, NOT EXECUTED |
| ADR-015 | `docs/adr/ADR-015-per-run-random-credentials.md` | `scripts/start.sh`, `scripts/lib.sh`, `db/init/10-roles-and-schemas.sh` | C-03, C-09, C-13, C-17, C-19; items 62, 73 | generated, NOT EXECUTED |
| ADR-016 | `docs/adr/ADR-016-schema-sql-initialisation-vs-flyway.md` | `schema.sql`, `spring.sql.init.*` | C-03, C-11; `SchemaConstraintsTest`; item 81 | generated, NOT EXECUTED |

## 7. Spec section 7A.C: Week 03 comparisons and additional scenario assignments

Spec row 03: PostgreSQL JDBC vs JPA; indexed vs unindexed queries; isolation levels; optimistic vs pessimistic locking; PostgreSQL vs MongoDB replica-set multi-document transfer variant with invariant tests, retry and transaction semantics; no claim that MongoDB lacks ACID.

| 7A.C requirement | Runnable variant | Script or command | Expected observation doc | Blank results table | Status |
|---|---|---|---|---|---|
| PostgreSQL JDBC vs JPA | `start.sh --persistence jdbc` versus `--persistence jpa`, the same contract and fixture | S03-11; L-13; E-10 in `docs/11-PERFORMANCE.md` | `docs/09-SCENARIOS.md` heading "S03-11"; `docs/18-TECHNOLOGY-COMPARISONS.md` CMP-01; ADR-010 | yes | generated, NOT EXECUTED (C-12; 17 section 8 items 54, 58, 68: statement counts are not collected) |
| indexed vs unindexed queries | `plan_entries_noidx` versus `plan_entries_idx` (`seed-plan-lab.sh`), `/lab/statement?variant=`, `db.sh plan` | S03-09; L-12; E-09 | heading "S03-09"; CMP-02 | yes | generated, NOT EXECUTED (C-10; the planner's choice is UNVERIFIED) |
| isolation levels | `--isolation` and the lab `isolation` option; `/lab/isolation-probe` (non-repeatable read, write skew) | S03-03, S03-08; E-06 | headings "S03-03", "S03-08"; CMP-03; ADR-007 | yes | generated, NOT EXECUTED (C-05, C-06; 17 section 8 items 15, 63, 65) |
| optimistic vs pessimistic locking (and the conditional update) | `strategy` option: `CONDITIONAL_UPDATE`, `PESSIMISTIC`, `OPTIMISTIC` under low and high contention | S03-07; L-05, L-06; E-03, E-04, E-05 | heading "S03-07"; CMP-04; ADR-005, ADR-006 | yes | generated, NOT EXECUTED (17 section 8 items 13, 27) |
| PostgreSQL vs MongoDB replica-set multi-document transfer (UNVERIFIED) | `bash scripts/db-up.sh --mongo`, `start.sh --persistence mongo`, `bash scripts/test.sh --mongo` | S03-12; L-14; E-11 | heading "S03-12"; CMP-05 and CMP-07; ADR-011 | yes | generated, NOT EXECUTED; UNVERIFIED (C-13, C-14; 17 section 8 items 16, 17, 51, 52, 53, 80); SKIPPED without the Mongo container, never PASS |
| lock order ID vs REQUEST (controlled deadlock) | `lockOrder` option (lab) | S03-06; L-09, L-10; E-07, E-08 | heading "S03-06"; CMP-06; ADR-008 | yes | generated, NOT EXECUTED (C-07; 17 section 8 items 24, 67) |
| transactional vs non-transactional (partial failure) | `failAt` and `transactional:false` (Mongo only) | S03-05, S03-12 | headings "S03-05", "S03-12"; CMP-07 | yes | generated, NOT EXECUTED; the Mongo part is UNVERIFIED (17 section 8 item 53) |
| default strategy vs the unsafe read-modify-write baseline | `strategy` option `UNSAFE_READ_MODIFY_WRITE` (lab mode only) | S03-03 | heading "S03-03"; CMP-08; ADR-005 | yes | generated, NOT EXECUTED (17 section 8 item 14) |
| independent variants, own start/stop/test path; heavyweight alternatives sequential | one module; variants selected by flags (`--persistence`, `--strategy`, `--isolation`, `--lock-order`, `--pool`, `--max-attempts`, `--lab`); the MongoDB container is a separate Compose profile; scenarios run sequentially | `bash scripts/run-scenario.sh all` (reports SKIPPED separately) | `docs/09-SCENARIOS.md` heading "Running order, time budget and dependencies" | n/a | generated, NOT EXECUTED (17 section 8 item 36) |

## 8. Spec section 7A.D (million-user laboratory)

Applicability decided in `GENERATION_BRIEF.md` section 8 and restated in `docs/11-PERFORMANCE.md` (heading "1. Purpose and the rule about numbers"). Everything here is a local, small-scale demonstration of the mechanism; no million-user claim is made and no number is measured.

| 7A.D item | Applies to Week 03? | Evidence (document, scenario, load profile) | Status |
|---|---|---|---|
| 1 uncached reads exhaust connections; platform vs virtual threads | no | hosted in Week 02 (S02-05, S02-06); PocketBank runs platform threads and relies on Hikari plus lock, statement and transaction timeouts | n/a, reason recorded |
| 2 slow query, lock contention, hold time, transaction scope | yes | S03-09, S03-10; L-04, L-08, L-11, L-12; E-09, E-12; `docs/11-PERFORMANCE.md`; ADR-008 | generated, NOT EXECUTED |
| 3 bounded admission, deadlines, cancellation, load shedding | no (the pool and the 1 s connection timeout are the only admission control; the 503 `db_busy` answer is the shedding) | hosted in Week 02 (ADR-010 and ADR-011 there); S03-10 shows saturation and recovery | n/a, reason recorded; S03-10 generated, NOT EXECUTED |
| 4 caches, stampede, hot key | no | hosted in Week 13; no cache exists in Week 03 | n/a, reason recorded |
| 5 connection budget across replicas (arithmetic only) | partly: the connection-budget part | `docs/11-PERFORMANCE.md` (connection budget), `docs/19-CAPACITY-PLANNING.md` (headings on N / W and the connection budget), `docs/14-CLOUD-MAPPING.md`; read replicas, sharding and hot partitions are hosted in Week 14 | generated; arithmetic only, no replica is run |
| 6 broker backlog (Kafka, RabbitMQ) | no | hosted in Weeks 11 and 15; no broker in Week 03 | n/a, reason recorded |
| 7 ten buyers and three phones (analogue: a hot account serialises on one row lock; the ceiling is at most 1 / lock hold time; optimistic locking turns it into a retry storm) | analogue: yes | S03-07; L-05, L-06; E-02, E-04, E-05, E-12; `docs/19-CAPACITY-PLANNING.md` (hot-account ceiling and retry amplification); mitigations as design text in `docs/20-INCIDENTS-AND-RCA.md` RB-05 and `docs/22-DECISION-DEFENSE.md` (split balances, ledger-only append with asynchronous projection, batching), not implemented | generated, NOT EXECUTED |
| 8 JVM heap, CPU, thread exhaustion, retry storm, downstream outage, cascading failure | partly: the retry storm and the dependency outage (the database) | S03-07 (retry storm), S03-10 (saturation); `docs/20-INCIDENTS-AND-RCA.md`; heap, CPU and thread exhaustion are hosted in Weeks 01, 12 and 15 | generated, NOT EXECUTED |
| full capacity model (spec item "capacity spreadsheet" and SLO example) | no, cross-reference only | `docs/19-CAPACITY-PLANNING.md` links to [../00-foundation/CAPACITY_MODEL.md](../00-foundation/CAPACITY_MODEL.md); hosted in Week 15 | n/a, reason recorded |

Load profiles defined in `docs/11-PERFORMANCE.md` (heading "10. Predicted behaviour" and the load commands): LP-01 steady transfers across many accounts, LP-02 burst on one hot account, LP-03 mixed read and transfer, LP-04 opposite-direction storm, LP-05 recovery after pool saturation. Commands L-01 .. L-14 start at 10, 50 and 100 users and never exceed 200 locally. The spec's "cache cold start" profile belongs to Week 13.

## 9. Spec section 7A.E: completion gates

| Gate | Week 03 evidence | Status |
|---|---|---|
| every comparison variant, scenario ID, ADR, migration drill, load profile and the five additional documents are in the manifest and catalogue | the root manifest and catalogue are maintained outside this folder: [../00-foundation/ARCHITECTURE_CATALOG.md](../00-foundation/ARCHITECTURE_CATALOG.md), [../00-foundation/GENERATION_MANIFEST.md](../00-foundation/GENERATION_MANIFEST.md), [../00-foundation/PROGRESS.md](../00-foundation/PROGRESS.md) | to be reconciled by the repository owner |
| root `SCENARIO_COVERAGE.md` maps requirements to project, source, script, test, documentation, status | [../00-foundation/SCENARIO_COVERAGE.md](../00-foundation/SCENARIO_COVERAGE.md) links here | generated |
| six daily lessons integrating the new labs, core 90-minute work separated from optional | `docs/16-DAILY-LESSONS.md` | generated, NOT EXECUTED |
| mandatory artefacts generated and statically checked for consistency | this file and `docs/17-VERIFICATION.md` (heading "Generation checklist (what exists, by reading)") | statically reviewed by reading only |
| execution, measured performance and learning mastery are separate statuses | all documents: NOT EXECUTED; result tables blank | pending |

## 10. Business-case checklist (spec 4A Week 03 and 7A.C row 03)

One row per business-case item of the PocketBank brief. Status of every row: GENERATED, NOT EXECUTED. The "Evidence on the Mac" column names the command that would turn the row from `generated` into `executed`; no row has been run.
A single scenario run (`bash scripts/run-scenario.sh S03-nn`, working directory `week-03`) needs the right application already running for the DEPENDENT scenarios (S03-01, S03-02, S03-04 in default mode; S03-05, S03-07, S03-08, S03-09 with `bash scripts/start.sh --lab`) and exits 2 with nothing asserted otherwise; the SELF-RESTARTING scenarios (S03-03, S03-06, S03-10, S03-11, S03-12) start the application themselves. `bash scripts/run-scenario.sh all` prepares each scenario and reports PASS, FAIL or SKIPPED separately (verify on the Mac).

| # | Business-case item | Scenario | Source | Test | Doc | Evidence on the Mac (verify on the Mac) | Status |
|---|---|---|---|---|---|---|---|
| 1 | Accounts A and B hold INR 10,000 each (1000000 minor units, total 2000000) | S03-01 | `service/FixtureService.java`, `engine/jdbc/JdbcFixtureEngine.java`, `schema.sql` | `SchemaConstraintsTest#theFixtureRowsExistWithTheOpeningBalanceAndAVersion` | `docs/01-REQUIREMENTS.md` AC-01 | `bash scripts/run-scenario.sh S03-01`; `bash scripts/db.sh invariants` | GENERATED, NOT EXECUTED |
| 2 | A transfer of INR 500 (50000) moves money from A to B: 950000 and 1050000 | S03-01 | `api/TransferController.java`, `JdbcTransferEngine.java#conditionalUpdate` | `TransferContractTest#healthyTransferMovesMoneyAndReturnsTheCreatedShape` | `docs/09-SCENARIOS.md` heading "S03-01" | S03-01 | GENERATED, NOT EXECUTED |
| 3 | The ledger is immutable: one DEBIT and one CREDIT per transfer, no UPDATE or DELETE (TRUNCATE and the schema owner are NOT blocked, a guard not an audit-grade control) | S03-01, S03-05 | `schema.sql` (trigger `pb_ledger_immutable`, `UNIQUE (transfer_id, direction)`) | `SchemaConstraintsTest#ledgerEntriesRejectUpdateAndDeleteWithTheAppendOnlyTrigger`, `ReconciliationTest#ledgerRowsCannotBeDeletedToHideACorruption` | ADR-004; `docs/12-SECURITY.md` AC-09 | check C-11 | GENERATED, NOT EXECUTED (17 section 8 item 11 OPEN) |
| 4 | Concurrent transfers preserve the total INR 20,000 | S03-02, S03-04, S03-07 | `JdbcTransferEngine.java`, `TransferService.java` | `TransferContractTest#concurrentMixedTransfersKeepTheTotalAndReconcile` | AC-03, INV-TOTAL | S03-02; `bash scripts/db.sh invariants` | GENERATED, NOT EXECUTED |
| 5 | Insufficient funds are rejected (422, nothing written, balance never negative) | S03-04 (30 transfers, `--concurrency 10`, 15 assertions) | `JdbcTransferEngine.java#debitGuarded`, `schema.sql` (CHECK) | `TransferContractTest#insufficientFundsGives422AndNothingIsWritten` | AC-04, INV-NONNEG | S03-04 | GENERATED, NOT EXECUTED (item 71 FIXED) |
| 6 | An injected failure rolls back both legs (and the ledger) | S03-05 | `lab/LabController.java`, `domain/FailAt.java`, `JdbcTransferEngine.java` | `TransferContractTest#injectedFailureAfterDebitRollsBackBothLegs`, `#injectedFailureAfterCreditRollsBackBothLegs`, `#injectedFailureAfterLedgerRollsBackEverything` | AC-05 | S03-05 | GENERATED, NOT EXECUTED |
| 7 | Opposite lock order gives a controlled deadlock and a bounded retry; ID order never deadlocks | S03-06 | `domain/LockOrder.java`, `service/RetryPolicy.java`, `engine/jdbc/SqlStates.java` | `DeadlockAndRetryTest#oppositeDirectionsWithRequestLockOrderDeadlockAndBothFinallyCommit`, `#lockOrderIdNeverDeadlocksForTheSameOppositePair` | AC-06, AC-07; `docs/20-INCIDENTS-AND-RCA.md` RB-02 | S03-06; check C-07 (the deadlock is timing dependent: a NOTE is printed when none formed) | GENERATED, NOT EXECUTED (item 24) |
| 8 | Compare isolation and query plans | S03-03, S03-08, S03-09 | `lab/IsolationProbe.java`, `lab/LabController.java`, `plan-lab.sql` | `UnsafeAndIsolationTest` (probe tests), `LabEndpointsTest` (statement tests) | AC-10, AC-11; CMP-02, CMP-03 | S03-08, S03-09; checks C-05, C-10 | GENERATED, NOT EXECUTED |
| 9 | JDBC versus JPA on the same contract | S03-11 | `engine/jdbc/*`, `engine/jpa/*` | `JdbcTransferContractTest`, `JpaTransferContractTest` | AC-13; CMP-01; ADR-010 | S03-11; check C-12 | GENERATED, NOT EXECUTED (items 58, 59) |
| 10 | Indexed versus unindexed statement query | S03-09 | `plan-lab.sql`, `scripts/seed-plan-lab.sh`, `/lab/statement` | `LabEndpointsTest#indexedAndUnindexedStatementsReturnTheSameRowCountForTheSameAccount` | AC-11; CMP-02 | `bash scripts/seed-plan-lab.sh`, `bash scripts/db.sh plan` | GENERATED, NOT EXECUTED |
| 11 | Isolation levels: READ COMMITTED, REPEATABLE READ, SERIALIZABLE (lost update, non-repeatable read, write skew, 40001 retry) | S03-03, S03-08 | `domain/Isolation.java`, `JdbcTransferEngine.java`, `IsolationProbe.java` | `UnsafeAndIsolationTest` | AC-08, AC-10; CMP-03; ADR-007 | S03-03, S03-08; checks C-05, C-06 | GENERATED, NOT EXECUTED |
| 12 | Optimistic versus pessimistic locking (and the conditional update) under low and high contention | S03-07 | `domain/Strategy.java`, `JdbcTransferEngine.java`, `JpaTransferEngine.java` | `TransferContractTest` strategy tests, `DeadlockAndRetryTest#optimisticConflictsAreCountedAndTheTotalIsPreserved` | AC-09; CMP-04; ADR-006 | S03-07 | GENERATED, NOT EXECUTED (item 13) |
| 13 | PostgreSQL versus a MongoDB replica-set multi-document transfer variant (UNVERIFIED; SKIPPED without the Mongo container; no claim that MongoDB lacks ACID) | S03-12 | `engine/mongo/*`, `compose.yaml` (profile `mongo`), `db/mongo/*` | `MongoTransferContractTest` (opt-in) | AC-14; CMP-05, CMP-07; ADR-011 | `bash scripts/db-up.sh --mongo`, then `bash scripts/run-scenario.sh S03-12`; checks C-13, C-14 | GENERATED, NOT EXECUTED; UNVERIFIED |

## 11. Open items (coverage gaps found while mapping)

| Gap | Impact on coverage | Reference |
|---|---|---|
| nothing was compiled, started or run | every row is `generated`; Boot 4, Spring 7, Hibernate 7, Hikari 7, Jackson 3 and JUnit 6 behaviour is UNVERIFIED | 17 section 8 items 22, 57, 58, 59; C-01, C-15 |
| the whole MongoDB variant is UNVERIFIED and S03-12 reports SKIPPED without the container | rows 13 of section 10, ADR-011 and CMP-05 rest on reading; the 43 inherited contract tests and the one Mongo test are not counted without `--mongo` | 17 section 8 items 16, 17, 51, 52, 53, 80; C-13, C-14 |
| the `/audit/reconciliation` blind spots (wrong account, wrong `balance_after_minor`, changed `opening_minor`) | the "auditor reconciles the ledger" requirement is met for sums and counts only | 17 section 8 item 69; `docs/12-SECURITY.md` D-8 |
| the append-only trigger is a guard: TRUNCATE and the schema owner are not blocked | "immutable ledger" is enforced against ordinary DML only | 17 section 8 item 11; pending P-16 |
| the controlled deadlock and the lost update are timing dependent | S03-03 and S03-06 report rather than assert the anomaly; only the barrier-based Java tests are deterministic | 17 section 8 items 14, 24 |
| S03-02 and S03-04 send 10 requests at a time (the pool size); S03-07 still uses 20 threads but asserts invariants only | a `db_busy` answer from pool queueing is avoided in S03-02 and S03-04 (items 71, 79, FIXED by reading, not run) | 17 section 8 items 49, 71, 79 |
| a lock timeout answers 503 `try_again`, and a database that is down answers 503 `db_busy` like a saturated pool | no scenario separates "down" from "saturated"; the brief's first text said `db_busy` for a lock timeout | 17 section 8 item 50; `docs/20-INCIDENTS-AND-RCA.md` RB-04 |
| no statement counts for JDBC versus JPA: `pg_stat_statements` is not installed and S03-10 and S03-11 do not collect the PostgreSQL log | CMP-01 round-trip claims are argued, not counted | 17 section 8 items 54, 68; pending P-05 |
| the 504 mapping (SQLSTATE 57014) and the pool timeout are not forced by any test | the 504 branch of the handler and `db_busy` are exercised only by reading and by S03-10 | pending P-04, P-09, P-15 in `docs/10-TESTING.md` |
| the lab endpoints have no token; `gapMs` 2000 can hold locks and a connection; the Host header is not validated | lab mode is for loopback only | 17 section 8 items 21, 74; `docs/12-SECURITY.md` R-14, D-5 |
| load tools have no unit tests; closed-model latency excludes timeouts | latency tables can be optimistic | 17 section 8 items 56, 64; pending P-01, P-03 |
| `jfr.sh locks` sees JVM monitors only, `db.sh` defines `waiting_sessions` twice, `jfr.sh start` writes the environment into the recording | diagnostic tooling limits for S03-06, S03-07, S03-10 | 17 section 8 items 75, 76, 77 |
| `start.sh --max-attempts` accepts 1..50, the application 1..20 | a value above 20 stops the JVM at start-up | 17 section 8 item 72; pending P-06 |
| no tracing, no alerting, no metrics beyond in-process counters | operational visibility is `/admin/stats`, actuator, `pg_stat_activity`, dumps, JFR | `docs/20-INCIDENTS-AND-RCA.md` headings "1. Observability inventory (what a responder actually has)" and "5. Illustrative alert rules (not implemented in Week 03)" |
| every number is a prediction | no row can move past `generated` before the Mac runs | `docs/17-VERIFICATION.md` heading "Ordered commands for the Mac" |
