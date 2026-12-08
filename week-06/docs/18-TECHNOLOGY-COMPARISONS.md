# 18 - Technology comparisons (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is PREDICTED (derived from stated reasoning), ILLUSTRATIVE (a worked example), ESTIMATE, ASSUMPTION, UNVERIFIED, or COUNTED BY READING the generated files (a count of files or lines taken with a text tool, which is indicative and may differ from the Compare tool's own output). Every results table is blank; a blank row means NOT EXECUTED. Commands whose output depends on macOS, Docker, PostgreSQL, Maven resolution, ArchUnit 1.4.1 or on Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are marked "verify on the Mac". Each comparison states its criteria, a PREDICTED verdict with the reasoning behind it, and the observation or circumstance that would flip it. A verdict is a prediction for this project and its stated goals, never a universal ranking, and it NEVER claims a throughput or latency difference between the variants: the four share the same lock order and the same SQL shape, so a difference measured later would come from configuration, not from architecture (brief section 8). Where an arm does not exist in the project (JPA, Spring Data, jMolecules, Testcontainers, Mockito-style mocks, Spring Modulith, vertical slices) the arm is labelled NOT IMPLEMENTED and is compared by reasoning only. Nothing was installed to make a comparison possible.

Working directory for every command is `week-06` unless stated. The parent folder name of the repository contains a space, so quote any absolute path you build yourself. Ports (all 127.0.0.1): 20601 layered, 20602 clean, 20603 hexagonal, 20604 onion, 20605 PostgreSQL 16 (Compose project `pocketbank-w06`). Fixture: `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", 100000 minor units each (INR 1,000.00), standard transfer 10000 (INR 100.00), result 90000/110000, total 200000. Layered runs only on jdbc and so needs PostgreSQL; clean, hexagonal and onion run on memory (default) or jdbc. No command in this file puts a secret on a command line: the database password is generated per run into `.run/db-password` by `bash scripts/db-up.sh` and only reaches a JVM or Maven through the environment variable `PB_DB_PASSWORD`, set by the scripts.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md) (scenarios S06-01 to S06-12), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in its checks section; known defects in section 8), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), the decisions in [adr/README.md](adr/README.md), and the foundation documents [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-03 JDBC or JPA, D-13 in-process structure, D-14 deployment unit) and [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (why laptop numbers diverge from production).

This document answers the specification row for Week 06 (layered versus clean versus hexagonal versus onion with the same transfer contract; replace the persistence adapter and test the domain in isolation; compare coupling, testability and complexity, not throughput) with five comparisons:

| ID | Comparison | Arms | Implemented in the project |
|---|---|---|---|
| CMP-01 | How to structure the code of one use case | layered, clean, hexagonal, onion, modular monolith, vertical slice | the first four; modular monolith (Week 07) and vertical slice NOT IMPLEMENTED |
| CMP-02 | How the persistence adapter talks to PostgreSQL | `JdbcClient`, JPA, Spring Data | `JdbcClient` (all four jdbc adapters); JPA and Spring Data NOT IMPLEMENTED (D-03) |
| CMP-03 | Where a transaction is declared | `TransactionTemplate`, declarative `@Transactional`, a unit of work owned by the domain ring | all three (one per variant family); see the placement texts |
| CMP-04 | How an architecture rule is kept true | ArchUnit, jMolecules, module tests, code review | ArchUnit (core library, no JUnit 5 extension) and code review; jMolecules and module tests NOT IMPLEMENTED |
| CMP-05 | How the transfer rules are tested without the real thing | in-memory fakes, Testcontainers, mocks | in-memory fakes (hand-written) and a Compose PostgreSQL; Testcontainers and mocks NOT IMPLEMENTED (no Mockito) |

## 1. Method shared by all comparisons

### 1.1 What a fair comparison needs

| Rule | Why | How it is applied here |
|---|---|---|
| Same requirement | A variant that answers differently is not simpler or safer, it is a different product. | The shared black-box suite `ContractSuite` (48 declared tests) is run once per variant as `VariantContractTest`, and scenarios S06-01, S06-03, S06-04 and S06-06 compare status and error code across variants. Parity comes first; every other number is read only after parity holds. |
| Same workload | A different request mix changes the answer. | The same fixture and the same standard transfer (10000 from `ACC-A` to `ACC-B`) are used by every scenario. |
| One variable | Two changes at once cannot be attributed. | One axis per comparison: architecture style (CMP-01), data access technology (CMP-02), transaction mechanism (CMP-03), rule enforcement (CMP-04), test double kind (CMP-05). |
| Fresh state | Leftover transfers and idempotency keys distort counts. | `POST /lab/reset` (lab mode only) and `@BeforeEach` in the suite restore the fixture and restart `TRF-` ids at 1. |
| Counts before timings | A structural or correctness difference outranks a latency difference. | Verdicts here are decided by deterministic counts (Compare keys, test counts, imports) and by behaviour parity. Timings, if anyone records them, are REPORT ONLY and are not predicted. |
| Say what the tool cannot see | Static metrics hide runtime behaviour. | ArchUnit sees static class-file dependencies only (17 section 8 item 7). The Compare tool counts by text after stripping comments, string literals and text blocks (17 section 8 item 14). |
| Loopback is not a network | Round trip is about zero. | No comparison here is about a network. |

### 1.2 Run header (copy once per session; blank)

| Field | Value |
|---|---|
| Date and time |  |
| Machine (model, RAM, OS) |  |
| JDK (`java -version`) |  |
| Maven (`mvn -version`) |  |
| Docker engine and PostgreSQL image digest |  |
| ArchUnit resolved version |  |
| Spring Boot resolved version |  |
| `bash scripts/build.sh all` result |  |
| Operator |  |

### 1.3 Facts about what the project can and cannot measure (read before predicting)

1. The Compare tool (`java tools/Compare.java --variants variants --format flat`, or `bash scripts/compare.sh --format flat`) prints, per variant, `main_files`, `main_lines`, `main_packages`, `inner_files`, `inner_spring_imports`, `inner_jdbc_imports`, `framework_imports_total`, `transactional_sites`, `ports_or_interfaces`, `test_files`, `test_methods`, `tests_with_spring`, `tests_plain`. The inner rings are: layered `service` and `model`; clean `entity` and `usecase`; hexagonal `domain` and `application`; onion `core` and `application`. It never claims a verdict and never writes a file.
2. PREDICTED Compare results from the static review: `inner_spring_imports` layered 10, clean 0, hexagonal 0, onion 0; `inner_files` layered 26, clean 40, hexagonal 25, onion 38 (recounted here by reading: 26, 40, 25, 38).
3. The layered ten Spring imports are, counted by reading: `AccountService` 2 (`Service`, `Transactional`), `AuditService` 3 (`Service`, `Isolation`, `Transactional`), `StartupChecks` 3 (`InitializingBean`, `Environment`, `Component`), `TransferService` 2 (`Service`, `Transactional`).
4. `transactional_sites` is one token `<uses>:<file>;<file>` with paths relative to `src/main/java`, or `0:none`. Layered is predicted to list service files; the other three only one outer-ring class each (plus, in hexagonal, none in the decorator because the decorator calls an executor).
5. No throughput, latency, memory or startup-time measurement exists or is predicted. The lab has no load tool for Week 06; the scenarios check correctness under a burst (S06-07), not speed.
6. Own declared `@Test` methods per variant (recounted from the files, PREDICTED to pass, none executed): layered 92, clean 161, hexagonal 132, onion 112, total 497, plus the shared `ContractSuite` 48 declared tests executed through each variant's `VariantContractTest`. [10-TESTING.md](10-TESTING.md) recounts.
7. The ArchUnit test structure per variant (read from the files): layered 5 rules (7 tests with 2 guards) and 5 probe tests; clean 9 rules (10 tests with 1 guard) and 15 probe tests (14 probes and 1 guard); hexagonal 11 rules (11 tests, no explicit non-empty guard) and 15 probe tests; onion 4 rules (5 tests with the ring-population guard) and 6 probe tests.

### 1.4 Constants that every prediction below relies on (read from the files)

| Constant | Value | Source |
|---|---|---|
| Transfer rules order | media type, JSON shape, header `Idempotency-Key` present then valid, amount range, same account, then inside the transaction: idempotency lookup (replay or reuse), account existence (from then to), funds, apply | brief section 3; the four use-case classes |
| Lock order | ascending account id; jdbc `SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE` (all four add `COLLATE "C"`); memory one global `ReentrantLock` | ADR-008; `JdbcAccountGateway`, `JdbcAccountAdapter`, `AccountRepository`, `JdbcSql` |
| Transaction placement texts | layered "declarative @Transactional on the service layer"; clean "use case calls the TransactionBoundary port (owned by the use-case ring)"; hexagonal "decorator on the input port, applied in the composition root"; onion "application service uses the UnitOfWork interface owned by the domain ring" | `/lab/info`, `ContractSuite` |
| Main source size (COUNTED BY READING with `find` and `wc`, indicative) | layered 46 files, 2429 lines; clean 73 files, 3460 lines; hexagonal 59 files, 3153 lines; onion 69 files, 3279 lines | shell count of `src/main/java`; the Compare tool will print its own `main_files` and `main_lines` |
| Use-case class size (lines, COUNTED BY READING) | layered `TransferService` 193; clean `TransferMoneyInteractor` 133; hexagonal `TransferMoneyService` 124; onion `TransferApplicationService` 205 | `wc -l` |
| Test source size (COUNTED BY READING) | layered 20 test files; clean 33; hexagonal 31; onion 22 | `find src/test/java` |
| Memory adapter | one global lock, snapshot of all state per unit of work, rollback by restoring the snapshot, O(state) per transfer | 17 section 8 item 2 |
| Idempotency | fingerprint SHA-256 of `from|to|amount`; key re-checked after the account locks in all four variants | 17 section 8 item 24 |

---

## 2. CMP-01: layered versus clean versus hexagonal versus onion versus modular monolith versus vertical slice

Decision records: [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), [adr/ADR-004-clean-architecture-variant.md](adr/ADR-004-clean-architecture-variant.md), [adr/ADR-005-hexagonal-variant-ports-and-adapters.md](adr/ADR-005-hexagonal-variant-ports-and-adapters.md), [adr/ADR-006-onion-variant.md](adr/ADR-006-onion-variant.md), [adr/ADR-016-choosing-an-architecture-decision-framework.md](adr/ADR-016-choosing-an-architecture-decision-framework.md). Scenarios S06-01, S06-06, S06-08, S06-09, S06-10. Foundation: decisions D-13 and D-14 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

### 2.1 Question

For one transfer use case with strict rules (idempotent, atomic, ordered locking), where should the code live so that the rules can be tested without the framework, a store can be swapped without touching the rules, and the transaction has one clear owner: in horizontal layers, in concentric rings, behind ports and adapters, around a domain model, in business-capability modules, or in one vertical slice per feature?

### 2.2 Arms

| Arm | What it is here | Status |
|---|---|---|
| A. Layered | `web` -> `service` -> `repository` with a passive `model` and `config`; `TransferService` is `@Service` and `@Transactional`; repositories are concrete `@Repository` classes over `JdbcClient`; no interfaces; jdbc only | IMPLEMENTED (`variants/layered`) |
| B. Clean | rings `entity`, `usecase`, `adapter.*`, `framework`; interactor `TransferMoneyInteractor`; gateways and `TransactionBoundary` declared in the use-case ring; output boundary `TransferOutputBoundary` implemented by a web presenter | IMPLEMENTED (`variants/clean`) |
| C. Hexagonal | core `domain` + `application`; input ports `application.port.in`, output ports `application.port.out`; plain `TransferMoneyService`; adapters `adapter.in.web`, `adapter.out.persistence.{jdbc,memory}`, `adapter.out.fault`; `bootstrap` composition root with a transaction decorator | IMPLEMENTED (`variants/hexagonal`) |
| D. Onion | `core.model`, `core.repository` (interfaces and `UnitOfWork`), `core.service` (`TransferDomainService`), `application`, `infrastructure.*` | IMPLEMENTED (`variants/onion`) |
| E. Modular monolith | business-capability modules (accounts, transfers, ledger) with a public API per module and enforced boundaries | NOT IMPLEMENTED (Week 07); compared by reasoning |
| F. Vertical slice | one package per feature (transfer, account query, audit) holding its own controller, handler and SQL, sharing little | NOT IMPLEMENTED; compared by reasoning |

### 2.3 Criteria

| Criterion | A layered | B clean | C hexagonal | D onion | E modular monolith | F vertical slice |
|---|---|---|---|---|---|---|
| Spring imports in the inner rings (Compare `inner_spring_imports`) | 10 PREDICTED (service layer is Spring by design) | 0 PREDICTED | 0 PREDICTED | 0 PREDICTED | depends on the module's own style | depends on the slice; usually the slice imports the framework |
| Can the transfer rules run in a plain JUnit test with no Spring and no database? | no for `TransferService` (needs a `JdbcClient`); only static helpers are plain | yes, with `FakeBank` and a recording output | yes, with `FakePorts` | yes, with in-memory repositories (`FakeWorld`) | per module, as its style allows | usually no: the slice owns its SQL |
| Where is the transaction decided? | `@Transactional` on the service (declarative, framework annotation in the business layer) | the interactor calls the `TransactionBoundary` port | a decorator on the input port, applied in `bootstrap` (the core has no transaction port) | the application service opens the `UnitOfWork` the domain ring owns | inside each module; cross-module transactions are a design decision | in the slice handler |
| Swap persistence by property without changing an inner ring | not possible: no memory adapter, concrete repositories, `memory` refused at start (ADR-003) | yes (`memory` or `jdbc`) | yes | yes | per module | per slice, usually by rewriting the slice |
| Main files for the same use cases (COUNTED BY READING) | 46 | 73 | 59 | 69 | n/a | n/a |
| Interfaces in main (approximate count by text search, indicative) | 1 | 8 | 11 | 7 | n/a | n/a |
| Rules the architecture tests state (ArchUnit) | 5 | 9 | 11 | 4 (the onion rule bundles the ring order) | module rules | slice isolation rules |
| Mapping and ceremony (records between layers, presenters, views) | low | high: request, response, output boundary, presenter, view model | medium to high: commands, results, views | medium: DTO records, application exceptions | module API types | low |
| Cost of a change inside the rules (add a per-sender daily limit, ILLUSTRATIVE, section 2.5) | about 5 files (4 main, 1 test) | about 8 | about 7 | about 8 | one module plus its API | one slice |
| Cost of a change in the store (add a column) | repository plus service assumptions | gateway implementations (jdbc, memory) | adapters (jdbc, memory) | repositories (jdbc, memory) | module internals | the slice |
| Onboarding: what a new engineer must learn | n-tier | rings, boundaries, presenters, the dependency rule | ports in and out, adapters, composition root, decorator | rings by name, repository interfaces in the domain, unit of work | module contracts | the feature layout |
| Enforcement | `layeredArchitecture` plus package rules | package rules per ring | package rules per ring and direction | `onionArchitecture` plus package rules | module verification | slice isolation rules |
| Risk of a silent weakening | layers marked optional; the model rule is the only one against Spring | allow-lists in R3 may grow | allow-lists in R5 may grow | `withOptionalLayers(true)` | module tests | slices importing each other |
| Fit with Week 07 (module boundaries) | needs extraction first | rings become the inside of a module | ports are natural module APIs | rings become the inside of a module | is Week 07 | n/a |

### 2.4 Setup (working directory `week-06`; verify on the Mac)

```bash
# working directory: week-06
bash scripts/build.sh all                     # four independent Maven builds (skips test compilation: -Dmaven.test.skip=true)
bash scripts/compare.sh --format flat         # the structural metrics, one key=value per line
bash scripts/compare.sh --format table        # the same as one aligned text table
bash scripts/run-scenario.sh S06-09           # plain tests per variant and the inner_spring_imports assertions
bash scripts/run-scenario.sh S06-10           # /lab/info placement texts and transactional_sites
bash scripts/test.sh all                      # the offline unit suite of all four variants (DB tests skip without PB_DB_PASSWORD)
```

### 2.5 Semantic differences (read from the code)

1. The four use-case classes implement the same rules in the same order, but they are not line-for-line equal: layered `TransferService.transfer` is one `@Transactional` method (lookup, lock, second lookup, funds, apply); clean `TransferMoneyInteractor.execute(request, output)` returns void and hands the result to an output boundary (17 section 8 item 16), and re-runs the unit once if a gateway reports a duplicate key; hexagonal `TransferMoneyService.transfer` is a plain method wrapped by `TransactionalTransferUseCase`, which also retries once on `IdempotencyRaceException`; onion `TransferApplicationService.transfer` translates domain exceptions into application exceptions in one place (`translate`) and re-reads the winner after `DuplicateIdempotencyKeyException`.
2. The write order differs and is not observable through the contract: layered writes both balances, then the transfer row and ledger lines; hexagonal writes the transfer row first (so a concurrent duplicate fails before a balance is touched); onion writes the transfer, then the debit, then the debit ledger line, then the injection point, then the credit. All end in the same state. The injection points `AFTER_DEBIT` and `AFTER_CREDIT` are reached at slightly different moments (in onion `AFTER_DEBIT` fires after the debit ledger line); the contract only requires a rollback.
3. In layered the same-key race recovery is in `TransferController` (it must call `replayAfterRace` from outside the proxy after the declarative transaction ended); the other three own that step inside the use case or its decorator. This is the cleanest example of a business step that leaks into the web layer because the transaction is declarative.
4. Hexagonal has no transaction port at all: its application core cannot say "run this in a transaction"; atomicity is a property added by the decorator. Clean and onion declare the boundary in the inner ring (a deliberate choice that the use case knows a unit of work exists).
5. Audit read isolation differs (17 section 8 item 19): layered, hexagonal and onion read in a read-only REPEATABLE READ transaction; clean reads inside one unit at READ COMMITTED.
6. The memory adapter exists three times (clean, hexagonal, onion), each written separately with the same semantics (global lock, snapshot, no nested units). The duplication is the cost of keeping the variants independent.

Change-cost worked example (ILLUSTRATIVE, PREDICTED by reading, not performed): "a sender may move at most INR 50,000 per calendar day". Files touched:

| Variant | Files (PREDICTED) |
|---|---|
| layered | `TransferService` (rule), `LedgerRepository` or `TransferRepository` (a sum query), one model exception, `ApiExceptionHandler` mapping, a DB-backed test |
| clean | an entity rule in `TransferRules`, `LedgerGateway` (new method) or `TransferGateway`, the interactor, `JdbcLedgerGateway`, `MemoryLedgerGateway`, a `FailureKind` and the web mapping, the `FakeBank` in tests |
| hexagonal | `TransferPolicy`, `LedgerPort`, `TransferMoneyService`, `JdbcLedgerAdapter`, `MemoryLedgerAdapter`, `ApiExceptionHandler`, `FakePorts` |
| onion | a `core.model` exception, `LedgerRepository`, `TransferDomainService`, `TransferApplicationService.translate`, `JdbcLedgerRepository`, `MemoryLedgerRepository`, the web handler, `FakeWorld` |

The inner-ring variants touch more files per change and let the rule itself be tested without a database; layered touches fewer files and tests the rule only with a database. Neither number was measured.

### 2.6 PREDICTED verdict

For the goals of THIS project (rules that must be tested without the framework, a store swap by property, one clear owner of the transaction) clean, hexagonal and onion are PREDICTED to satisfy the testability and swap criteria and layered is PREDICTED not to (it has no adapter seam and its service needs a `JdbcClient`), at the cost of about 13 to 27 more main files (59 to 73 against 46, COUNTED BY READING). Among the three ring styles the PREDICTED difference is vocabulary and the transaction owner, not capability: hexagonal puts the transaction outside the core (decorator), clean and onion put a boundary interface inside it. Confidence HIGH for the structural claims (they follow from imports and class names), MEDIUM for the cost claims (they follow from experience and a counted file list, and the change-cost table is a prediction). A modular monolith or a vertical slice is not a competitor of the rings at this size; it answers a different question (how to cut by capability), and Week 07 combines it with a ring style inside each module.

### 2.7 When the verdict flips

- If the service is CRUD with trivial rules and one database for its whole life, layered is the better choice and the rings are ceremony (17 section 8 item 1). The lab's own item 1 says the extra layers cost more than they give at this size.
- If the number of features grows and teams own features end to end, vertical slices reduce cross-feature edits; add the same dependency rules inside each slice.
- If independent teams need independent release cadences, a modular monolith with enforced module APIs comes first, then services (D-14).
- If the team cannot agree on a vocabulary, pick one ring style and write the conventions (section 5 of [15-LEADERSHIP.md](15-LEADERSHIP.md)); onion and clean overlap enough that a mixed codebase is worse than either.
- If `inner_spring_imports` for a ring style is not 0 when first measured, the style was not implemented as designed: fix the code, not the metric.

### 2.8 Counterexamples and threats to validity

Four copies of one small use case exaggerate ceremony: at 124 to 205 lines per use-case class the rules fit on one screen in every style. The Compare tool counts by text; a Spring type used through a fully qualified name without an import is invisible to `inner_spring_imports` (ArchUnit would see it, the text count would not). The layered "inner" definition (`service` and `model`) deliberately includes the service layer, which is Spring by design: a different definition would change the 10. No throughput was measured; nothing here is evidence that one style is faster or slower.

### 2.9 Results (blank)

| Run | variant | `main_files` | `main_lines` | `inner_files` | `inner_spring_imports` | `inner_jdbc_imports` | `framework_imports_total` | `transactional_sites` | `ports_or_interfaces` | `test_files` | `test_methods` | `tests_with_spring` | `tests_plain` |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
|  | layered |  |  |  |  |  |  |  |  |  |  |  |  |
|  | clean |  |  |  |  |  |  |  |  |  |  |  |  |
|  | hexagonal |  |  |  |  |  |  |  |  |  |  |  |  |
|  | onion |  |  |  |  |  |  |  |  |  |  |  |  |

---

## 3. CMP-02: `JdbcClient` versus JPA versus Spring Data

Decision records: [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-002-money-as-long-minor-units-inr-only.md](adr/ADR-002-money-as-long-minor-units-inr-only.md). Scenarios S06-05 (PostgreSQL run), S06-07 (concurrency). Foundation: decision D-03 in [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md); Week 03 compares JDBC and JPA on the same transfer under real isolation.

### 3.1 Question

The four jdbc adapters need an atomic, ordered, row-locked read-modify-write of two accounts plus an insert of a transfer row (unique idempotency key) and two ledger rows. Which data access technology expresses that most visibly and most safely: plain `JdbcClient` SQL, JPA entities with a persistence context, or Spring Data repositories?

### 3.2 Arms

| Arm | What it is here | Status |
|---|---|---|
| A. `JdbcClient` | explicit SQL strings in the adapters: `SELECT ... WHERE id IN (...) ORDER BY id FOR UPDATE`, `UPDATE accounts SET balance_minor = ...`, `INSERT INTO transfers ...`, `nextval('transfer_seq')` | IMPLEMENTED (all four variants) |
| B. JPA (Hibernate) | entities `Account`, `Transfer`, `LedgerEntry` with `@Entity`, a persistence context, `LockModeType.PESSIMISTIC_WRITE` queries | NOT IMPLEMENTED (the brief forbids JPA in this week) |
| C. Spring Data (JDBC or JPA) | repository interfaces with derived queries and `@Query`, `@Lock` | NOT IMPLEMENTED (the brief forbids Spring Data) |

### 3.3 Criteria

| Criterion | A `JdbcClient` | B JPA | C Spring Data |
|---|---|---|---|
| Visibility of locking and statement order | total: the SQL is the code | partial: flush time and lock mode are annotations and queries; statement order is decided by the persistence context | lower still: derived queries hide the statement |
| Ordered locking of two rows (the deadlock defence, ADR-008) | one statement with `ORDER BY id FOR UPDATE` | a query with a pessimistic lock mode and an `ORDER BY`; the ordering must be remembered | a `@Lock` query method; the same care needed |
| Framework in the adapter | `JdbcClient` only; no mapping annotations on the domain | entity annotations push `jakarta.persistence` toward the domain unless a separate entity model and a mapper are kept | repository interface types are framework types |
| Fit with the inner rings (domain free of `jakarta`, `java.sql`) | the domain records stay plain; the adapter maps rows (`RowMapper` lambdas) | the temptation is to annotate the domain class; ArchUnit rules R6 (clean), R3 (hexagonal) and `innerRingsAreFrameworkFree` (onion) would reject that | the repository interface sits in the outer ring and implements the port by delegation |
| Boilerplate for 3 tables, 8 operations | medium (SQL strings and mappers) | low to medium (entities, queries) | low |
| Hidden round trips (N+1, lazy loading) | none | possible; irrelevant for two accounts, relevant for ledger listings | possible |
| Debuggability of a wrong balance | read the SQL | read the SQL logs and reason about the persistence context | read the SQL logs |
| Unique violation on the idempotency key | caught and translated into the duplicate-key exception (`UniqueViolations` in layered, gateway code in the others) | `DataIntegrityViolationException` at flush time, which may surface later than the statement | the same as JPA |
| Atomic conditional update (D-04) | easy: a single `UPDATE ... WHERE balance >= ?` is available (not used here: the rules are checked in Java under the row lock) | possible with a native query | possible with `@Modifying @Query` |
| Cost to learn for a new hire | SQL | JPA semantics (flush, dirty checking, detached entities) | derived query grammar plus the technology underneath |

### 3.4 Setup (working directory `week-06`; verify on the Mac)

```bash
# working directory: week-06
bash scripts/db-up.sh                       # PostgreSQL 16 on 127.0.0.1:20605, generates .run/db-password
bash scripts/run-scenario.sh S06-05         # transfer, rollback at both failure points, restart, balanced audit, on jdbc
bash scripts/run-scenario.sh S06-07         # 20 parallel opposite transfers and 10 same-key requests on jdbc
bash scripts/test.sh clean --with-db        # jdbc adapter tests (they are skipped without the database)
bash scripts/db-down.sh                     # stop and remove the container (keep the volume)
```

### 3.5 Semantic differences (read from the code)

1. All four jdbc adapters use one locking statement of the same shape, and all four write `ORDER BY id COLLATE "C"` (byte order, equal to Java's `String.compareTo` for the ASCII ids), so the lock order does not depend on the database's default collation. The four statements are still four copies; a drift between them (one copy without the clause) would stay invisible to the contract for the fixture ids, which sort the same in any collation (observation, UNVERIFIED).
2. The transfer id comes from the sequence `transfer_seq` via `nextval`; a rolled-back transfer leaves a gap on jdbc, while the memory adapters restore their counter from the snapshot (17 section 8 item 18). A JPA identity strategy would have the same property.
3. Money is a `long` in the domain and `bigint` in the schema, with check constraints; no mapping layer converts it. A `BigDecimal` mapping would be a different decision (ADR-002).
4. Each variant keeps its own `SchemaInitializer` running `db/schema.sql` at start. Schema management by an ORM would hide the DDL; here the DDL, including the checks and the unique keys, is the visible contract.

### 3.6 PREDICTED verdict

For a ledger-shaped aggregate with an invariant that depends on lock order and statement shape, `JdbcClient` is PREDICTED to be the better teaching and engineering fit because the lock and the statement order are visible and the domain stays free of mapping annotations. JPA is PREDICTED to be more productive for an entity-centred domain with many queries and weaker for the contention-sensitive path (D-03). Spring Data is PREDICTED to add the least code and hide the most. Confidence MEDIUM (follows from the code for the first claim, from experience for the other two; neither JPA nor Spring Data exists in the project).

### 3.7 When the verdict flips

- A large CRUD surface with many entity graphs: JPA or Spring Data wins on code volume, kept behind the same port so the inner rings do not change.
- A reporting query with many joins: SQL (a `JdbcClient` query or a view) wins even in a JPA codebase.
- A team with no SQL skill and a lenient invariant: JPA with optimistic versioning may be adequate; the transfer invariant here is not lenient.

### 3.8 Counterexamples and threats to validity

Two accounts and three tables do not stress an ORM; N+1 and lazy loading problems appear on listing endpoints, which this lab has in a trivial form only (ledger of one account). The comparison is by reasoning: no ORM code was written.

### 3.9 Results (blank)

| Check | Result | Notes |
|---|---|---|
| S06-05 on four variants |  |  |
| S06-07 on four variants |  |  |
| jdbc adapter tests (`--with-db`) per variant |  |  |
| JPA arm | NOT IMPLEMENTED | n/a |
| Spring Data arm | NOT IMPLEMENTED | n/a |

---

## 4. CMP-03: `TransactionTemplate` versus declarative `@Transactional` versus a unit of work

Decision records: [adr/ADR-007-transaction-placement-per-variant.md](adr/ADR-007-transaction-placement-per-variant.md), [adr/ADR-003-layered-variant-and-its-honest-weaknesses.md](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md), [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md). Scenarios S06-02 (rollback), S06-05 (real PostgreSQL rollback), S06-10 (transaction placement report).

### 4.1 Question

One transfer must be all-or-nothing. Who declares the boundary, and in which ring: an annotation on the business method, a programmatic template behind a port the use case calls, a decorator that wraps the input port, or a unit-of-work interface owned by the domain ring?

### 4.2 Arms

| Arm | What it is here | Status |
|---|---|---|
| A. Declarative `@Transactional` | `TransferService.transfer` (default propagation, rollback on `RuntimeException`); `replayAfterRace` and `find` are `@Transactional(readOnly = true)`; `AuditService` sets an isolation level | IMPLEMENTED (layered) |
| B. Programmatic template behind a port the use case calls | clean: `TransactionBoundary.execute(Supplier<T>)`, interface in `usecase`, implemented by `SpringTransactionBoundary` (a `TransactionTemplate`, default isolation) and `MemoryTransactionBoundary`; onion: `UnitOfWork.inTransaction` and `inReadOnlyTransaction`, interface in `core.repository`, implemented by `SpringUnitOfWork` and `MemoryUnitOfWork` | IMPLEMENTED (clean and onion) |
| C. Decorator applied in the composition root | hexagonal: `TransactionalTransferUseCase` wraps the input port and calls a `TransactionExecutor` (`SpringTransactionExecutor` with a 10 second timeout and a read-only REPEATABLE READ template; `MemoryTransactionExecutor`); the core has no transaction port | IMPLEMENTED (hexagonal) |
| D. A `TransactionTemplate` called directly inside the service, no port | a service that imports `TransactionTemplate` | NOT IMPLEMENTED (every template use in the project sits behind a port or a decorator) |

Terminology note: "unit of work" in onion names the interface the domain ring owns; its Spring implementation is still a `TransactionTemplate`. The comparison is about WHO OWNS THE ABSTRACTION and WHERE it is applied, not about a different mechanism underneath.

### 4.3 Criteria

| Criterion | A `@Transactional` | B template behind a boundary the inner ring owns | C decorator in the composition root | D template in the service |
|---|---|---|---|---|
| Framework import in the business class | yes (`@Transactional`, `@Service`) | none (the interface is plain Java) | none (the plain service has no annotation) | yes (`TransactionTemplate`) |
| Visibility of the scope | an annotation, easy to miss, applies to the whole method | an explicit lambda: the scope is exactly the code inside it | the scope is the whole input-port call, defined in one class | an explicit lambda |
| Can the core be built with `new` in a test and run with a fake? | no for the service (it needs repositories over `JdbcClient`) | yes: a fake boundary that just runs the supplier, or counts calls | yes: the plain service needs no executor at all; the decorator is tested with a counting executor | partly: needs a fake template |
| Works for a non-JDBC store | no: rollback is tied to the JDBC transaction manager (hence no memory adapter, ADR-003) | yes: the memory implementation snapshots and restores | yes: `MemoryTransactionExecutor` | no |
| Place where a second transaction can sneak in | any `@Transactional` method (a new service) | any code that calls a boundary or a template | a second decorator or any template use in an adapter | anywhere |
| Self-invocation and proxy pitfalls | yes: a call inside the same class bypasses the proxy; the lab's same-key recovery must be called from outside (so it lives in the controller) | none (no proxy) | none (no proxy) | none |
| Does the use case decide the scope? | the annotation decides, by method | yes, it chooses what to put inside the unit | no: the composition root decides; the use case cannot say "only these steps" | yes |
| Retry of the idempotency race (second unit after a duplicate-key rollback) | controller catches the race exception and calls `replayAfterRace` through the proxy | interactor and application service catch the duplicate exception and run a second unit | the decorator catches `IdempotencyRaceException` and runs the delegate once more in a new transaction | the service |
| Read-only audit isolation | `AuditService` annotated with an isolation (REPEATABLE READ, read-only) | clean: the audit runs inside one unit at READ COMMITTED (17 section 8 item 19); onion: read-only REPEATABLE READ | read-only REPEATABLE READ through the executor | any |
| Timeout | default (none declared) | clean default none; onion default none | hexagonal sets 10 seconds on both templates | any |
| What an architecture test can say about it | little (the annotation is a Spring type; `transactional_sites` lists the files) | rules R2/R6 (clean) and `innerRingsAreFrameworkFree` (onion) keep Spring out of the interface's ring; `transactional_sites` lists the one implementation | R2/R3 keep Spring out of `application`; the decorator lives in `bootstrap`, which only bootstrap may depend on (R9) | nothing prevents it |

### 4.4 Setup (working directory `week-06`; verify on the Mac)

```bash
# working directory: week-06
bash scripts/db-up.sh
bash scripts/run-scenario.sh S06-02        # AFTER_DEBIT and AFTER_CREDIT: 500 transfer_failed, nothing left, same key succeeds afterwards (memory for three variants, jdbc for layered)
bash scripts/run-scenario.sh S06-05        # the same on a real PostgreSQL for all four
bash scripts/run-scenario.sh S06-10        # /lab/info text per variant and the Compare transactional_sites listing
bash scripts/compare.sh --format flat | grep transactional_sites
```

Manual probe of the placement text (lab mode; the variant must be running; replace the port with 20601 to 20604):

```bash
# working directory: week-06
bash scripts/start.sh --variant clean --lab
curl -sS http://127.0.0.1:20602/lab/info
bash scripts/stop.sh clean
```

PREDICTED body (field order fixed by the contract): `{"variant":"clean","persistence":"memory","transactionPlacement":"use case calls the TransactionBoundary port (owned by the use-case ring)","failureAt":"NONE","labEnabled":true}`.

### 4.5 Semantic differences (read from the code)

1. All four rollback on any `RuntimeException` or `Error` thrown out of the unit, and rethrow it unchanged to the caller; the use case or the controller then maps it to 500 `transfer_failed`. A checked exception would NOT roll back a declarative `@Transactional` by default and cannot be thrown through the `Supplier` of the template at all; the project uses unchecked exceptions throughout.
2. The memory unit of work does not support nesting and throws on a nested unit; a declarative transaction with default propagation would join an outer one. A layered `@Transactional` method called from another `@Transactional` method would therefore behave differently from a nested memory unit, which is one reason the layered variant has no memory adapter.
3. Hexagonal's decorator wraps the whole `transfer` call including the validation steps that run before any port is used; clean and onion run request validation before opening the unit (`validationFailuresDoNotEvenStartAUnitOfWork` in the clean plain tests; `oneTransferOpensExactlyOneReadWriteUnitOfWork` in the onion plain tests). A rejected request therefore opens a transaction in hexagonal and does not in clean and onion (PREDICTED difference in database round trips for invalid requests, not observable by the contract).
4. Layered declares the transaction around business validation too (`validate` runs inside the proxy).

### 4.6 PREDICTED verdict

For code that must be tested without the framework and run on more than one store, a port or decorator that keeps the transaction mechanism in the outer ring is PREDICTED to be better than an annotation in the business layer; the cost is one more abstraction and one more place to learn. Between B and C the difference is who decides the scope: B lets the use case choose what is inside (useful when part of a use case should run outside a transaction), C makes the whole port call atomic and keeps the core free of any notion of a transaction (simpler core, less control). The declarative annotation is PREDICTED to be the cheapest to write and the hardest to test in isolation. Confidence HIGH for the structural claims, MEDIUM for the preference.

### 4.7 When the verdict flips

- A service with several writes that all belong in one transaction, one JDBC store forever and no plain-test requirement: `@Transactional` is simpler and idiomatic.
- A use case that needs two transactions on purpose (a claim in one, the effect in another, as in an outbox), or work that must run after commit: a programmatic scope (arm B) beats a decorator that wraps everything.
- Several input ports that all need the same wrapping, or cross-cutting concerns (timing, audit): a decorator (arm C) generalises; it also composes with a second decorator.

### 4.8 Counterexamples and threats to validity

The lab shows one use case: a use case with a read-modify-write and an after-commit side effect would need a different analysis. `@Transactional` on a class that the composition root creates with `new` is silently ignored because no proxy is built (exercise E2 of [15-LEADERSHIP.md](15-LEADERSHIP.md)), and a `REQUIRES_NEW` template inside an adapter commits a step that the outer rollback cannot undo (incident INC-03 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)). Whether Spring 7's proxy behaviour matches the above is UNVERIFIED (C-01).

### 4.9 Results (blank)

| Variant | `/lab/info` placement text matches | `transactional_sites` | S06-02 | S06-05 |
|---|---|---|---|---|
| layered |  |  |  |  |
| clean |  |  |  |  |
| hexagonal |  |  |  |  |
| onion |  |  |  |  |

---

## 5. CMP-04: ArchUnit versus jMolecules versus module tests versus code review

Decision records: [adr/ADR-009-archunit-core-library-rules-and-violation-probes.md](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md](adr/ADR-015-compare-tool-metrics-for-coupling-and-testability.md). Scenarios S06-08 (rules and probes), S06-09 (plain tests and `inner_spring_imports`). Related: [15-LEADERSHIP.md](15-LEADERSHIP.md) (fitness functions in CI).

### 5.1 Question

How do you keep an architecture true after the first week: a library that checks class-file dependencies, annotations that name architectural roles, a build or module system that makes a violation uncompilable or unverifiable, or a human reading every diff?

### 5.2 Arms

| Arm | What it is here | Status |
|---|---|---|
| A. ArchUnit (core library, called from plain JUnit; not `archunit-junit5`) | `ArchitectureRules` factories per variant, `ArchitectureTest` on the production classes, `ArchitectureViolationProbeTest` on test-only probe classes | IMPLEMENTED (version 1.4.1 and its API names UNVERIFIED, C-02) |
| B. jMolecules (annotations or interfaces for roles such as aggregate, repository, port, adapter, with rules derived from them) | none | NOT IMPLEMENTED |
| C. Module tests or build modules (Maven modules, Java modules, Spring Modulith verification) | none: each variant is one Maven module, the four are independent builds | NOT IMPLEMENTED (Week 07) |
| D. Code review | a checklist, not tooling | IMPLEMENTED as a practice only ([15-LEADERSHIP.md](15-LEADERSHIP.md) section 10) |
| E. The Compare tool as a metric | counts imports, sites, files; no rule | IMPLEMENTED (a complement, not a gate by itself) |

### 5.3 Criteria

| Criterion | A ArchUnit | B jMolecules | C modules or module tests | D code review |
|---|---|---|---|---|
| What it detects | forbidden static dependencies between packages or classes, cycles, a layered or onion order | the same, once roles are annotated; also role-specific rules (an aggregate may not reference another aggregate) | a compile error (build modules) or a verification failure (module tests) when an internal package is used from outside | anything a reviewer notices, including intent |
| False negatives | reflection, wiring by name, SQL text, runtime proxies (17 section 8 item 7); a rule with a wrong package pattern or an empty selection | the same as ArchUnit, plus classes nobody annotated | module internals reached through reflection; code that lives in the wrong module | tired reviewers, large diffs |
| Proof that the check can fail | the lab's probes: a test-only violating class per rule | the same technique would be needed | a deliberately violating commit | none |
| Cost to adopt | a dependency, a rule file, probes | a dependency in the domain model and discipline to annotate | restructuring into modules | none |
| Feedback speed | seconds in the unit stage; IDE feedback only through running the test | build time | compile or test time | hours to days |
| Effect on the domain model | none (rules sit in test sources) | the domain gains a small annotation dependency | none | none |
| Granularity | package or class level | role level | module level | any |
| Onboarding value | the failing message states the rule and a `because` text | roles document intent | module API documents intent | mentoring |
| Fit with this lab | direct: rules per ring | would replace package patterns with roles; not needed at this size | Week 07's subject | the complement: reviews what the tools cannot see |
| Governance | a rule change is a code change (needs an ADR by convention) | the same | module descriptors | none |

### 5.4 Setup (working directory `week-06`; verify on the Mac)

```bash
# working directory: week-06
bash scripts/run-scenario.sh S06-08                                 # per variant: ArchitectureTest and ArchitectureViolationProbeTest, asserts conservative minimum counts
mvn -f variants/clean/pom.xml test -Dtest='Architecture*Test'       # one variant by hand (needs Maven resolution: C-01, C-02, C-03)
bash scripts/compare.sh --format flat | grep -E 'inner_(spring|jdbc)_imports|transactional_sites'
```

### 5.5 Semantic differences (read from the code)

1. The same `ArchRule` object checks the production classes (`ImportOption.DoNotIncludeTests`) and the probe classes. A probe test asserts that the rule throws an `AssertionError` for the probe. This is the technique that turns a rule from a hope into a checked claim.
2. Package patterns are written fully qualified or anchored on purpose: the layered rules file says `..web..` would also match `org.springframework.web`, because ArchUnit matches dependency targets by name too; the layered constants therefore start with `com.senior.pocketbank`.
3. Allow-list versus deny-list: clean R1 and R2 are allow-lists (`resideOutsideOfPackages(...)`), which catch an unknown new dependency; but R2 allows `java..`, and `java.sql` is in `java..`, so only R6 (a deny-list of `org.springframework`, `jakarta`, `java.sql`, `javax.sql`) catches a JDBC type in the use-case ring. The probe test `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt` documents that exact blind spot, and `r6FailsForJavaSqlInTheUseCaseRing` proves R6 catches it.
4. Hexagonal R5 lets adapters depend on `org.springframework..`, so it cannot catch a transaction mechanism misused inside an adapter; only the scenarios and `transactional_sites` can (exercise E4 of [15-LEADERSHIP.md](15-LEADERSHIP.md)).
5. The layered and onion rules use optional layers so that a probe containing only some layers does not fail for an empty layer; the guard tests (`guardProductionClassesAreImported`, `everyRingOfTheProductionCodeIsPopulated`) cover the opposite risk. Clean has `somethingWasImported`. Hexagonal's `ArchitectureTest` has no explicit non-empty guard (its probes use the same package patterns, which gives indirect protection); this is an observation of the review, not a defect in 17 section 8.
6. ArchUnit rules that judge the ACCESSED side (`layeredArchitecture`, `onionArchitecture`) need both ends imported in a probe (17 section 8 item 17).
7. The count of rules differs by style: 5 (layered), 9 (clean), 11 (hexagonal), 4 (onion, whose single ring rule encodes the whole order). A larger count is not a stricter architecture; hexagonal states direction and technology independence as separate rules.

### 5.6 PREDICTED verdict

For this project ArchUnit with probes is PREDICTED to be the right base: cheap, in test sources, and provable. Code review is PREDICTED to remain necessary for everything a static check cannot see (reflection, SQL text, where a transaction is opened). jMolecules is PREDICTED to add value when many aggregates and roles need role-specific rules; at one use case it adds a dependency without a new rule. Module tests are PREDICTED to be the better tool for coarse boundaries between modules (Week 07) and ArchUnit the better tool inside a module. Confidence MEDIUM: ArchUnit 1.4.1 behaviour is UNVERIFIED (C-02), including how it treats an empty `that()` selection, which is why the guards exist.

### 5.7 When the verdict flips

- A codebase with many aggregates, owned by several teams: role annotations (jMolecules) make rules shorter and intent explicit.
- A system already split into build modules: the compiler enforces the coarse boundary and ArchUnit shrinks to fine rules.
- A very small codebase with one reviewer who reads every line: review alone is cheaper than any tool; adopt rules when the second team arrives.
- If ArchUnit 1.4.1 cannot import Java 21 class files or lacks an API used here (C-02), the rules would have to be rewritten against the available version before any claim is made.

### 5.8 Counterexamples and threats to validity

A green architecture test says only that no forbidden static dependency was found among the imported classes. A rule that silently checks nothing stays green; INC-06 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) tells that story. The probes prove a rule can fail on a violating class, not that the production code has no violation the rule cannot express.

### 5.9 Results (blank)

| Variant | `ArchitectureTest` tests run and failures | `ArchitectureViolationProbeTest` tests run and failures | S06-08 |
|---|---|---|---|
| layered |  |  |  |
| clean |  |  |  |
| hexagonal |  |  |  |
| onion |  |  |  |

---

## 6. CMP-05: in-memory fake versus Testcontainers versus mocks

Decision records: [adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md](adr/ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [adr/ADR-010-shared-black-box-contract-suite.md](adr/ADR-010-shared-black-box-contract-suite.md), [adr/ADR-001-four-independent-builds-and-shared-contract-sources.md](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md). Scenarios S06-05, S06-06, S06-09, S06-12. Foundation: [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) section 4.4 (real PostgreSQL, not H2, is mandatory for locking and isolation tests).

### 6.1 Question

How do you test the transfer rules, the adapters and the whole application cheaply and honestly: with hand-written in-memory fakes of the ports, with a real PostgreSQL started for the test, or with mocks that script the collaborators and verify calls?

### 6.2 Arms

| Arm | What it is here | Status |
|---|---|---|
| A. In-memory fakes (test doubles in test sources) | clean `FakeBank`, `RecordingTransferOutput`, `ScriptedFaultPoint`; hexagonal `FakePorts`; onion `FakeWorld`; used by the `*PlainTest` classes, no Spring on the classpath of those tests | IMPLEMENTED |
| A2. In-memory ADAPTERS (production code) tested as adapters | `MemoryRollbackAdapterTest`, `MemoryAdapterTest` (hexagonal), `MemoryRepositoriesAdapterTest`, `MemoryUnitOfWorkAdapterTest`, `MemoryConcurrencyAdapterTest` (onion): the snapshot rollback, the global lock, ordering | IMPLEMENTED |
| B. Real PostgreSQL | Docker Compose (`bash scripts/db-up.sh`), tests guarded by `PB_DB_PASSWORD` (`JdbcAdapterTest`, layered `TransferServiceJdbcAdapterTest`, layered `VariantContractTest`) | IMPLEMENTED with Compose; Testcontainers (a container started by the test) NOT IMPLEMENTED |
| C. Mocks (Mockito or similar) | none: the project has no Mockito (brief section 1) | NOT IMPLEMENTED; compared by reasoning |
| D. The shared black-box contract suite over HTTP | `ContractSuite`, 48 declared tests, run per variant on `memory` (and on jdbc for layered) | IMPLEMENTED |

### 6.3 Criteria

| Criterion | A fakes | A2 memory adapter tests | B real PostgreSQL | C mocks | D contract over HTTP |
|---|---|---|---|---|---|
| Speed | milliseconds, no context | milliseconds | seconds plus a container; skipped offline | milliseconds | seconds: a Spring context on a random port |
| What it proves | the rules and the order of steps against a stand-in | that the production in-memory adapter honours the port (rollback, lock, ordering) | locking, constraints, sequences, isolation, real rollback | that the code calls collaborators as scripted | the HTTP contract end to end |
| Fidelity to the real store | low: a fake has no lock, no constraint, no sequence gap | medium: a faithful model of its own semantics, not of PostgreSQL (item 18: ids restore on rollback, unlike jdbc) | high | none: a mock returns what the test says | depends on the adapter underneath |
| Determinism | total | total | high; depends on the container | total | high |
| Setup cost | none | none | Docker, a database, a secret passed through the environment | a library | one context |
| Brittleness under refactoring | low when the fake implements the port | low | low | high: interaction verification breaks when a ring is split or a call order changes | low |
| Finds a transaction placed in the wrong ring | no | no (the memory unit wraps everything) | yes (S06-02 and S06-05 on jdbc) | no | yes on jdbc |
| Finds a rule bug (funds, order of checks) | yes | no | slowly | yes, if scripted correctly | yes |
| Failure injection | `ScriptedFaultPoint`, a scripted fault in a fake | the `FaultPoint` seam | the lab endpoint `/lab/failure` plus the real database | scripted exception | `/lab/failure` |
| CI burden | none | none | a database service in CI | none | a context |
| Risk | a fake that agrees with the code but not with reality | the same | slow and flaky if the container is not ready (item 15: set password but no database fails instead of skipping) | tests that mirror the implementation | message texts are not compared (item 6) |

### 6.4 Setup (working directory `week-06`; verify on the Mac)

```bash
# working directory: week-06
bash scripts/test.sh clean                    # offline: fakes, memory adapter tests, architecture tests, contract on memory; jdbc tests skip
bash scripts/db-up.sh                         # PostgreSQL 16 on 127.0.0.1:20605
bash scripts/test.sh clean --with-db          # also the jdbc adapter tests (the password goes to Maven as the environment variable PB_DB_PASSWORD, set by the script)
bash scripts/test.sh layered --with-db        # layered's contract run and service tests need the database
bash scripts/run-scenario.sh S06-09           # plain tests only: -Dtest='*PlainTest' per variant, Compare inner_spring_imports
bash scripts/run-scenario.sh S06-12           # the offline unit suite: tests_run per variant and the skipped count
```

### 6.5 Semantic differences (read from the code)

1. Three different "in-memory" things exist and must not be confused: the test fakes (not production code, no locks), the memory adapters (production code, global lock, snapshot rollback, O(state) per transfer, 17 section 8 item 2) and the contract suite's HTTP view of either. A green plain test says nothing about the memory adapter, and a green memory adapter says nothing about PostgreSQL.
2. The idempotency race is reachable differently: on jdbc a unique-key violation raises the duplicate-key exception inside the transaction; the plain tests simulate it by scripting the fake (clean `duplicateKeyRaceIsAnsweredAsAReplayNotAnError`, hexagonal `anIdempotencyRaceIsRetriedOnceInANewTransaction` in `TransactionalDecoratorPlainTest`, onion `loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay`); S06-07 burst 2 exercises it for real against PostgreSQL.
3. The "re-check after the locks" behaviour (a same-key duplicate that waited on the lock must be a replay, not `insufficient_funds`) is covered by plain tests in clean (`replayWinsOverInsufficientFundsOfTheLaterState`), hexagonal (`sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds`) and onion (`aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay`); layered can test it only against a database (`TransferServiceJdbcAdapterTest`).
4. The skip rules are by environment variable only: the database tests are skipped when `PB_DB_PASSWORD` is unset; when it is set but no database answers on 127.0.0.1:20605 they fail at context start instead of skipping, and surefire's class-level skip count is not predictable (17 section 8 item 15). `bash scripts/test.sh` runs offline by default (the script unsets the variable) and `--with-db` enables the database tests.
5. A mock-based version of the plain tests would need Mockito and would verify interactions; the hand-written fakes instead keep state and answer queries, so the same fake serves several tests and survives a refactor of the call order.

### 6.6 PREDICTED verdict

A pyramid is PREDICTED to fit: many plain tests with fakes for the rules (fast, no Spring); adapter tests for the memory adapter and, with a database, for each jdbc adapter; the contract suite as the shared end-to-end net; and the PostgreSQL scenarios for what only a real database shows (rollback, locks, constraints, gaps in ids). Mocks are PREDICTED to add little here because the ports are small and fakeable, and to add brittleness when an architecture is being moved ring by ring (the migration of [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)). Testcontainers is PREDICTED to be preferable to a manually started Compose database in CI because the test owns the container lifecycle, at the price of a Docker daemon in CI; it was not added because the lab keeps its dependencies to Maven, JDK and one Compose file. Confidence MEDIUM.

### 6.7 When the verdict flips

- A port with many methods and complex behaviour (for example a search port): mocks or contract tests of the port become more attractive than a large fake.
- CI without a Docker daemon: the database arm moves to a nightly environment with a managed test database.
- If the memory adapter is used in production-like environments (it must not be), its fidelity gap to PostgreSQL becomes a risk (INC-04 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

### 6.8 Counterexamples and threats to validity

An in-memory fake that mirrors the implementation's bug passes every test. The memory adapters were written three times by different authors from one description; their differences (for example write order) are not covered by the contract. Test counts are declared `@Test` methods, not executions: a parameterised or inherited test executes more than once (the contract suite runs once per variant).

### 6.9 Results (blank)

| Variant | tests_run | failures | errors | skipped | Notes |
|---|---|---|---|---|---|
| layered (offline) |  |  |  |  |  |
| clean (offline) |  |  |  |  |  |
| hexagonal (offline) |  |  |  |  |  |
| onion (offline) |  |  |  |  |  |
| layered (`--with-db`) |  |  |  |  |  |
| clean (`--with-db`) |  |  |  |  |  |
| hexagonal (`--with-db`) |  |  |  |  |  |
| onion (`--with-db`) |  |  |  |  |  |

---

## 7. Summary of decisions and where they are defended

| Comparison | PREDICTED direction for this project | Confidence | Defended in |
|---|---|---|---|
| CMP-01 structure | clean, hexagonal and onion over layered for testability and store swap; layered cheapest in files; ring styles differ in vocabulary and transaction owner, not capability | HIGH structural, MEDIUM cost | ADR-003 to ADR-006, ADR-016, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) |
| CMP-02 data access | `JdbcClient` for the ledger-shaped aggregate; JPA or Spring Data for a large CRUD surface | MEDIUM | ADR-008, D-03 |
| CMP-03 transactions | a port or decorator in the outer ring over an annotation in the business layer, when plain tests and a second store matter | HIGH structural, MEDIUM preference | ADR-007 |
| CMP-04 enforcement | ArchUnit with probes as the base; review for what static checks cannot see; module tests for coarse boundaries (Week 07) | MEDIUM | ADR-009, ADR-015 |
| CMP-05 test doubles | fakes for rules, adapter tests, contract suite and PostgreSQL scenarios; no mocks | MEDIUM | ADR-008, ADR-010 |

Every row is a prediction. None says that an architecture is faster, and none was measured.
