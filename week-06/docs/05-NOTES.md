# 05 - Study Notes (Week 06, PocketBank Architecture Lab)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started, tested or measured. Every number is labelled PREDICTED (derived from stated
assumptions or from reading the code), ILLUSTRATIVE (a worked example), ASSUMPTION, ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document,
and the measurement tables are BLANK. Wherever a sentence depends on Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3, ArchUnit 1.4.1, PostgreSQL 16, Docker or the
macOS tools it is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)). Tests named here are
PREDICTED to pass; none was executed. No sentence says that one architecture is better, faster or simpler without a stated criterion, and none claims a throughput or
latency difference between the four variants.

These notes are for revision. They do not repeat the diagrams of [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of [04-CONCEPTS.md](04-CONCEPTS.md)
or the file-by-file tour of [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give compact mental models with kid-friendly analogies, cheat sheets, decision tables,
formulas you can recompute by hand, worked examples at three difficulty tiers (beginner, intermediate, advanced; three of each), a review checklist, anti-patterns, a
failure-mode cheat sheet, common mistakes, one-page summaries, a revision summary and a glossary. Pattern and style catalogues live in
[ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md); technology choices in [TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md).

Contents: 1 Mental models, 2 Cheat sheets, 3 Decision tables, 4 Formulas and invariants, 5 Worked examples (5.1 beginner, 5.2 intermediate, 5.3 advanced),
6 Architecture review checklist, 7 Anti-patterns, 8 Failure-mode cheat sheet, 9 Common mistakes, 10 One-page summaries, 11 What this week does not teach,
12 Revision summary, 13 Glossary.

Fixed facts used everywhere (read from the code and the brief): four independent Spring Boot applications on 127.0.0.1, ports 20601 layered, 20602 clean, 20603
hexagonal, 20604 onion, PostgreSQL 16 on 20605 (Compose project `pocketbank-w06`); `layered` runs only on `jdbc`; `clean`, `hexagonal`, `onion` run on `memory` (default)
or `jdbc`; fixture `ACC-A` "Asha Rao" and `ACC-B` "Bala Iyer", 100000 minor units each (INR 1,000.00), total 200000; standard transfer 10000 (INR 100.00) giving 90000 and
110000; valid amounts 1..100000000; money is `long` minor units; transfer ids `TRF-000001`..; idempotency key `^[A-Za-z0-9._-]{8,64}$`; lab endpoints only with
`pocketbank.lab.enabled=true` (else 404 `not_found`). The database password is generated per run into `.run/db-password` and passed only through the environment variable
`PB_DB_PASSWORD`; no document contains a password. Everything is fictional.

---

## 1. Mental models

### 1.1 Layers are floors; the dependency rule is "the lift only goes where the arrows point"

Layered: web (front desk), service (teachers' room), repository (library). Clean, hexagonal, onion: the same school, but the head teacher's rules are in a vault in the middle
that has never heard of the front desk. You pay with more files; you get a core you can test in milliseconds.

### 1.2 Entity = recipe, use case = tonight's cooking order, adapter = waiter or rider

The recipe (`TransferRules`, `TransferPolicy`, `TransferDomainService`) says what a valid transfer is. The cook (`TransferMoneyInteractor`, `TransferMoneyService`,
`TransferApplicationService`) decides the order of work. The waiter and the delivery rider (controllers, JDBC classes) are replaceable.

### 1.3 A port is a USB socket the laptop owns; an adapter is the plug on someone else's cable

`LoadAccountsPort` belongs to the hexagon; `JdbcAccountAdapter` and `MemoryAccountAdapter` are plugs made to fit.

### 1.4 IoC is the waiter, DI is handing over the plates, DIP is who owns the plug standard

Spring gives you the first two for free. The third is decided by the package in which you put the interface.

### 1.5 The transaction is the camera before tidying

Take a photo (snapshot, or `BEGIN`), tidy (write), and on trouble restore the photo (`state = snapshot`, `ROLLBACK`). Four architectures differ only in who holds the camera: the annotation
(layered), a port the use case owns (clean), a security door built around the kitchen (hexagonal decorator), a basket the domain ring defines (onion unit of work).

### 1.6 Idempotency is a cloakroom ticket; the fingerprint is the coat's description

Same ticket and coat: you get the same coat (200, `Idempotent-Replay: true`). Same ticket, other coat: refused (422 `idempotency_key_reused`). New ticket: new coat (201).

### 1.7 A fitness function is the pencil mark on the door frame

ArchUnit measures what the class files show. A probe is a toy deliberately held up to the mark to prove the mark can ring the alarm.

### 1.8 A contract test is one exam given to four students

Only the answers on the page count (status and error code). It cannot say who studied better, only that the answers agree.

### 1.9 The lab is a magnifying glass, not a race

The four variants share lock order and SQL shape, so the lab measures structure (imports, files, seams), not speed. Any speed number is BLANK until measured.

---

## 2. Cheat sheets

### 2.1 HTTP contract in one table

Base path `/api/v1`. Error body for every failure: `{"status":422,"error":"insufficient_funds","message":"..."}` (three fields, in this order). Request bodies must be
`application/json` (415 `unsupported_media_type` otherwise). JSON is read strictly (400 `invalid_request` for malformed, trailing, unknown or duplicate properties, wrong types,
missing fields, non-integer `amountMinor`).

| Endpoint | Success | Failures |
|---|---|---|
| `GET /accounts` | 200 `{"accounts":[{"id","holder","currency":"INR","balanceMinor"}]}` ordered by id | |
| `GET /accounts/{id}` | 200 one account | 400 `invalid_account_id`, 404 `account_not_found` |
| `GET /accounts/{id}/ledger` | 200 `{"accountId","entries":[{"transferId","direction","amountMinor","balanceAfterMinor"}]}` oldest first | 400 `invalid_account_id`, 404 `account_not_found` |
| `POST /transfers` (header `Idempotency-Key`) | 201 `{"transferId","fromAccount","toAccount","amountMinor","status":"COMPLETED","fromBalanceMinor","toBalanceMinor","createdAt"}`; replay 200 same body plus `Idempotent-Replay: true` | 400 `idempotency_key_required`, 400 `invalid_idempotency_key`, 400 `invalid_request`, 415, 422 `invalid_amount`, 422 `same_account`, 404 `account_not_found`, 422 `insufficient_funds`, 422 `idempotency_key_reused`, 500 `transfer_failed` |
| `GET /transfers/{id}` | 200 transfer | 404 `transfer_not_found` |
| `GET /audit/summary` | 200 `{"accounts","totalMinor":200000,"openingTotalMinor":200000,"balanced","transfers","ledgerEntries"}` | |
| `GET /actuator/health` | 200 `{"status":"UP"}` | |
| unknown path or method | | 404 `not_found` or 405 `method_not_allowed` |

Order of checks for `POST /transfers`: media type, JSON shape (a malformed body wins over a bad key), header present then valid, amount range, same account, then inside the
transaction: idempotency lookup (replay or reuse), account existence (from first, then to), funds, apply. A transfer of EXACTLY the balance succeeds.

Lab endpoints (only with `pocketbank.lab.enabled=true`): `POST /lab/reset` (200 `{"status":"reset","accounts":2}`), `POST /lab/failure?at=NONE|AFTER_DEBIT|AFTER_CREDIT`
(200 `{"failureAt":"..."}`, 400 `invalid_request` for another value), `GET /lab/info` (variant, persistence, `transactionPlacement`, failureAt, labEnabled).

### 2.2 Package maps and the allowed dependencies (who may import whom)

| Variant | Rings and packages (outer to inner) | Allowed arrows | Forbidden arrows (checked by the rules) |
|---|---|---|---|
| layered | `web` > `service` > `repository`; `model` visible to all; `config` at the edge | web to service, service to repository, anyone to model, config to service and model | web to repository; repository or model to web; cycles between layer packages; model to `org.springframework` |
| clean | `framework.config` > `adapter.web`, `adapter.persistence.jdbc`, `adapter.persistence.memory` > `usecase` > `entity` | adapters to usecase and entity and libraries; usecase to entity; framework to all | entity to anything but `java..`; usecase to anything but entity and `java..`; web to persistence and back; jdbc to memory and back; anyone but `framework` and the root to `framework`; Spring, jakarta, `java.sql` in the inner rings |
| hexagonal | `bootstrap` > `adapter.in.web`, `adapter.out.persistence.{jdbc,memory}`, `adapter.out.fault` > `application.service` > `application.port.{in,out}` > `domain` | adapter.in to port.in only; adapter.out to port.out and domain and libraries; service to ports and domain | domain to anything but `java..`; application to anything but domain and `java..`; adapter.in to port.out, service, adapter.out, bootstrap; adapters of other technologies to each other; anyone but `bootstrap` and the root to `bootstrap`; cycles |
| onion | `infrastructure.{web,persistence.jdbc,persistence.memory,config}` > `application` > `core.service`, `core.repository` > `core.model` | each ring to rings inside it; config sees only interfaces | model to anything but `java..` and itself; core or application to Spring, jakarta, `java.sql`, `javax.sql`; adapters to each other; ring cycles |

### 2.3 Transaction placement (exact `/lab/info` texts)

| Variant | `transactionPlacement` text | The code that opens the scope | Retry on duplicate-key race | Read-only audit |
|---|---|---|---|---|
| layered | `declarative @Transactional on the service layer` | `@Transactional` on `TransferService.transfer` (proxy) | `TransferController.executeWithRaceRecovery` then `TransferService.replayAfterRace` | `@Transactional(readOnly = true, isolation = REPEATABLE_READ)` on `AuditService.summary` |
| clean | `use case calls the TransactionBoundary port (owned by the use-case ring)` | `transactions.execute(() -> applyOnce(request))` in `TransferMoneyInteractor.attempt` | `attempt` catches `DuplicateIdempotencyKeyException`, runs once more | `GetAuditSummary` uses the boundary at READ COMMITTED (known defect 19) |
| hexagonal | `decorator on the input port, applied in the composition root` | `TransactionalTransferUseCase.transfer` via `TransactionExecutor.inTransaction` | the decorator catches `IdempotencyRaceException`, runs once more | `TransactionalAuditUseCase` via `inReadOnlyTransaction` (REPEATABLE READ) |
| onion | `application service uses the UnitOfWork interface owned by the domain ring` | `unitOfWork.inTransaction(...)` in `TransferApplicationService.execute` | catches `DuplicateIdempotencyKeyException`, `replayAfterRace` in a fresh unit | `inReadOnlyTransaction` (REPEATABLE READ) |

Exceptions: a `RuntimeException` or `Error` inside the scope rolls it back and propagates unchanged (jdbc: `TransactionTemplate`; memory: `MemoryStore.inUnit`, restoring the snapshot).
Nested units are refused in memory. After a rollback jdbc transfer ids may skip a number (defect 18); memory restores the sequence.

### 2.4 ArchUnit rules by variant (declared tests PREDICTED to pass; the exact recount is in [10 Testing](10-TESTING.md))

| Variant | Rule factories | `ArchitectureTest` | Probe tests |
|---|---|---|---|
| layered | `layeredDependenciesPointDownward`, `webMustNotDependOnRepository`, `repositoryAndModelMustNotDependOnWeb`, `layerPackagesAreFreeOfCycles`, `modelMustNotDependOnSpring` | 7 (two guards) | 5 |
| clean | R1 `entityDependsOnlyOnJava`, R2 `usecaseDependsOnlyOnEntityAndJava`, R3 `adaptersDependInwardOrOnLibraries`, R4a `webDoesNotDependOnPersistence`, R4b `persistenceDoesNotDependOnWeb`, R4c `jdbcDoesNotDependOnMemory`, R4d `memoryDoesNotDependOnJdbc`, R5 `frameworkIsReferencedOnlyFromFrameworkAndRoot`, R6 `innerRingsHaveNoFrameworkImports` | 10 (one guard) | 15 |
| hexagonal | R1 `domainDependsOnlyOnJava`, R2 `applicationDependsOnlyOnDomainAndJava`, R3 `coreHasNoFrameworkJakartaOrSqlImports`, R4 `inputAdaptersUseOnlyInputPorts`, R5 `outputAdaptersDependOnlyOnOutputPortsAndDomain`, R6a, R6b (jdbc and memory independence), R7 `faultAdapterIsIndependent`, R8 `persistenceAdaptersDoNotUseOtherAdapters`, R9 `onlyBootstrapDependsOnBootstrap`, R10 `noCyclesBetweenTopLevelPackages` | 11 | 15 |
| onion | `onionRings` (ArchUnit `onionArchitecture`, four adapters), `innerRingsAreFrameworkFree`, `modelIsSelfContained`, `noRingCycles` | 5 (one guard: every ring populated) | 6 |

Run: `bash scripts/test.sh all -- -Dtest='Architecture*Test'` (offline; verify on the Mac, C-02, C-13). Probes are test-only classes in `probe` subpackages, and the production rules import
with `ImportOption.DoNotIncludeTests`. Blind spots: reflection, wiring by name, SQL text, runtime proxies, unused imports (not in the class file), empty selections (guard tests).

### 2.5 Compare tool keys

Run `bash scripts/compare.sh [--format flat|table]` (JDK only; verify on the Mac, C-17). The tool counts by text, so the numbers are indicative (known defect 14).

| Key | Meaning | PREDICTED reviewer value |
|---|---|---|
| `main_files`, `main_lines`, `main_packages` | size of `src/main/java` (lines are raw lines) | BLANK |
| `inner_files` | files in the inner rings (layered `service`, `model`; clean `entity`, `usecase`; hexagonal `domain`, `application`; onion `core`, `application`) | layered 26, clean 40, hexagonal 25, onion 38 (recount) |
| `inner_spring_imports` | `org.springframework` import lines in inner files | layered 10, clean 0, hexagonal 0, onion 0 |
| `inner_jdbc_imports` | `java.sql`, `javax.sql`, `jakarta`, `org.springframework.jdbc` import lines in inner files | BLANK |
| `framework_imports_total` | `org.springframework`, `jakarta`, `tools.jackson`, `com.fasterxml.jackson` import lines in all main files | BLANK |
| `transactional_sites` | `<uses>:<file>;<file>` (paths relative to `src/main/java`) or `0:none`; comments, strings and text blocks stripped | layered: service package; the others: one outer-ring file |
| `ports_or_interfaces` | interface declarations in main | BLANK |
| `test_files`, `test_methods` | test files and `@Test` lines | BLANK (own `@Test` methods recounted from the files: 92, 161, 132, 112) |
| `tests_with_spring`, `tests_plain` | test files that import / do not import `org.springframework` | BLANK |

### 2.6 Commands (working directory `week-06`; every one is "verify on the Mac")

```bash
bash scripts/build.sh all                                  # builds the four jars (tests are not compiled: -Dmaven.test.skip=true)
bash scripts/db-up.sh                                      # PostgreSQL 16 on 127.0.0.1:20605 (needs Docker); creates .run/db-password
bash scripts/start.sh --variant clean --lab                # memory by default; layered needs jdbc
bash scripts/start.sh --variant onion --persistence jdbc --lab
bash scripts/start.sh --variant layered --lab              # jdbc only; --persistence memory is REFUSED
bash scripts/health.sh all
bash scripts/reset.sh all                                  # POST /lab/reset on running variants
bash scripts/test.sh clean -- -Dtest='*PlainTest'          # offline: PB_DB_PASSWORD is removed unless --with-db
bash scripts/test.sh all -- -Dtest='Architecture*Test'
bash scripts/compare.sh --format table
bash scripts/run-scenario.sh S06-08                        # scenarios: S06-01 .. S06-12
bash scripts/stop.sh all
bash scripts/db-down.sh
```

### 2.7 Scenarios and assertion counts (from the headers; recount from the files)

| ID | Proves | Needs | Assertions |
|---|---|---|---|
| S06-01 | standard transfer on all four, balanced audit, one DEBIT and one CREDIT | 4 JVMs, PostgreSQL (layered) | 58 |
| S06-02 | rollback at AFTER_DEBIT and AFTER_CREDIT on all four, retry succeeds | PostgreSQL (layered) | 88 |
| S06-03 | idempotency parity (replay, reuse) | PostgreSQL (layered) | 55 |
| S06-04 | validation and error parity, three-field error body | PostgreSQL (layered) | 419 |
| S06-05 | jdbc on all four, real database rollback, restart keeps data | PostgreSQL | 72 |
| S06-06 | persistence swap; layered refuses memory | PostgreSQL for the jdbc half | 15 |
| S06-07 | 20 parallel opposite transfers, no deadlock, balanced | PostgreSQL | 56 |
| S06-08 | architecture rules and probes | mvn | 40 |
| S06-09 | plain tests; Compare `inner_spring_imports` | mvn, java | 25 |
| S06-10 | transaction placement texts and `transactional_sites` | PostgreSQL (layered) | 30 |
| S06-11 | startup refusal, lab gating, loopback | | 40 |
| S06-12 | the full unit suite per variant offline | mvn | 17 |

The assertions add up to 915 (58 + 88 + 55 + 419 + 72 + 15 + 56 + 40 + 25 + 30 + 40 + 17). A scenario with a missing precondition exits 2 and asserts nothing; `run-scenario.sh all` never
starts a variant or the database and counts exit 2 as FAIL (known defect 21).

### 2.8 Test counts (reviewer recount, PREDICTED to pass, none executed; [10 Testing](10-TESTING.md) recounts them)

| | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| `*PlainTest` | 57 (8 classes) | 100 | 75 | 68 |
| Architecture (rules / probes) | 7 / 5 | 10 / 15 | 11 / 15 | 5 / 6 |
| Memory adapter tests | none | 23 | 19 | 19 |
| Other adapter tests | `JdbcAdapterTest` 9, `TransferServiceJdbcAdapterTest` 14 (database) | `SchemaScriptAdapterTest` 7, `JdbcAdapterTest` 6 (database) | `JdbcAdapterTest` 12 (database) | `StartupChecksTest` 5, `JdbcAdapterTest` 9 (database) |
| Own total | 92 | 161 | 132 | 112 |

Own total 497 (recounted from the files; the earlier review summary's 122, 124 and 499 were arithmetic slips). The shared `ContractSuite` (48 declared tests, in `contract/`) runs once per variant through `VariantContractTest`. ESTIMATE of executions: 497 + 4 x 48 = 689 declared with a
database; offline the layered contract run (48) and the database adapter tests (23 + 6 + 12 + 9 = 50 in the four variants) are skipped (about 98 skipped), leaving about 591 executed (Reading B; Surefire may instead report 597 run with 6 skipped, see [10-TESTING.md](10-TESTING.md); known defect 15: the skipped
numbers `test.sh` prints are not predictable, because a class-level skip may count as one container).

---

## 3. Decision tables

### 3.1 Which architecture, given the situation (criterion first; PREDICTED direction, not a verdict)

| Situation | Leaning (PREDICTED) | Reason | Wrong when |
|---|---|---|---|
| Thin CRUD, few rules, one team, short life | layered | fewest files; the framework is allowed to know the business code | the rules multiply and every test needs a database |
| Rich or fast-changing rules that must be tested in milliseconds | clean, hexagonal or onion | inner rings free of the framework; plain tests with fakes | the inner ring is hollow (pass-through methods) |
| Several delivery mechanisms (REST, messages, batch) for the same use cases | hexagonal or clean | named input ports; presenters | there is only one HTTP adapter and no plan for another |
| Storage technology likely to change or to be doubled (memory and SQL) | clean, hexagonal, onion | the storage is behind an inner-owned interface | the interface leaks lock or SQL concepts |
| Team new to ports and rings, deadline tight | layered with ArchUnit downward rules | lowest learning cost; rules still enforced | the team never adds the plain-testable rule class |
| Need an explicit, visible, per-use-case transaction policy | clean or onion (explicit scope), hexagonal (decorator) | the boundary is a call or a class | the annotation is well understood and enough |
| You do not yet understand the problem | none of the four: start layered and small, measure, then move | structure follows understanding | n/a |

### 3.2 Where does a change go?

| Change | layered | clean | hexagonal | onion |
|---|---|---|---|---|
| A new business rule (for example a ceiling on the amount) | `TransferService.validate` | `entity.TransferRules` | `domain.TransferPolicy` | `core.service.TransferDomainService` |
| A new request field | `web.TransferRequest`, `StrictBodyReader`, `TransferCommand` | `adapter.web.RequestBodies`, `usecase.TransferRequest` | `adapter.in.web.TransferRequestParser`, `TransferMoneyUseCase.Command` | `infrastructure.web.BodyReader`, `application.TransferCommand` |
| A new storage technology | rewrite the three repository classes (the service calls their methods) | a new gateway package under `adapter.persistence` and a conditional config in `WiringConfig` | a new package under `adapter.out.persistence` and `PersistenceConfig` | a new package under `infrastructure.persistence` with `@ConditionalOnProperty` |
| A transaction timeout or isolation | annotation attributes on the service method | `SpringTransactionBoundary` | `SpringTransactionExecutor` (10-second timeout today) | `SpringUnitOfWork` |
| A new failure injection point | `FaultPoint`, `FailurePoint` in `service`, `LabFaultPoint` | `usecase.FaultPoint`, `FailurePoint`, `LabFaultPoint` | `port.out.FaultPort`, `FailurePoint`, `LabFaultAdapter` | `core.repository.FaultPoint`, `FailurePoint`, `LabFaultPoint` |
| A new HTTP error code | `ApiExceptionHandler` and `PocketBankException` subclass | `FailureKind`, `ApiErrors` | `DomainException` subclass, `ApiExceptionHandler` | `ApplicationException` subclass, `ApiExceptionHandler` |

Any change that alters the HTTP contract changes the shared `ContractSuite` first (it is the executable definition, [ADR-010](adr/ADR-010-shared-black-box-contract-suite.md)).

### 3.3 Which test, for which question

| Question | Test | Speed class (ESTIMATE) |
|---|---|---|
| Is the money rule right? | clean `TransferRulesPlainTest`, `TransferMoneyInteractorPlainTest`; hexagonal `TransferPolicyPlainTest`, `TransferMoneyServicePlainTest`; onion `TransferDomainServicePlainTest`, `TransferApplicationServicePlainTest`; layered `TransferValidationPlainTest` (static part only) | milliseconds, no Spring |
| Is the transaction scope right? | hexagonal `TransactionalDecoratorPlainTest`; onion `oneTransferOpensExactlyOneReadWriteUnitOfWork`; clean `validationFailuresDoNotEvenStartAUnitOfWork`; layered `transferServiceIsADeclarativeTransactionProxy` (database) | milliseconds, except layered |
| Does memory rollback work? | clean `MemoryRollbackAdapterTest`, hexagonal `MemoryAdapterTest`, onion `MemoryUnitOfWorkAdapterTest` | milliseconds |
| Does PostgreSQL rollback work? | every `JdbcAdapterTest`, layered `TransferServiceJdbcAdapterTest`, scenario S06-05 | needs the database |
| Is the HTTP shape the same? | `ContractSuite` through `VariantContractTest`; scenarios S06-03, S06-04 | seconds per variant |
| Did someone break the architecture? | `ArchitectureTest`, `ArchitectureViolationProbeTest`, Compare `inner_spring_imports` | seconds |

### 3.4 When NOT to use each style (one line each)

Layered: when the rules are the product. Clean: for CRUD or prototypes. Hexagonal: with one driver and one store and no need for fakes. Onion: when the domain-services ring has no real job.
All: before the problem is understood (known defect 1).

---

## 4. Formulas and invariants (recompute by hand)

| Quantity | Formula | Worked value (ILLUSTRATIVE) |
|---|---|---|
| Money in minor units | INR x 100 | INR 100.00 = 10000 |
| Balances after one transfer | `from - amount`, `to + amount` | 100000 - 10000 = 90000; 100000 + 10000 = 110000 |
| Conservation | `sum(balances) == openingTotal` | 90000 + 110000 = 200000 |
| `balanced` (audit) | `total == openingTotal` AND `ledgerEntries == 2 x transfers` AND for every account `opening + credits - debits == balance` | after one transfer: ledger 2 = 2 x 1; ACC-A 100000 + 0 - 10000 = 90000; ACC-B 100000 + 10000 - 0 = 110000 |
| Fingerprint | lower-case hex SHA-256 of the text `from\|to\|amount` | input text for the standard transfer: `ACC-A\|ACC-B\|10000` (the digest is not hand-computed here) |
| Parallel test (S06-07) | 10 transfers A to B and 10 B to A of 1000 | net 0, final 100000 and 100000 |
| Coupling indicator | `inner_spring_imports / inner_files` | layered 10 / 26 = 0.38 PREDICTED; clean, hexagonal, onion 0 / 40, 0 / 25, 0 / 38 = 0 |
| Ring cost indicator | `inner_files` | 26, 40, 25, 38 PREDICTED: more rings, more files (a cost, not a score) |
| Snapshot cost (memory) | one `state.copy()` per unit, O(accounts + transfers + ledger entries) | grows with history; fine for a lab (known defect 2) |
| Error budget of the ids | `TRF-` + 6 digits | at most 999999 transfers per variant and persistence before the format overflows (ASSUMPTION: never reached in the lab) |

Never use a throughput formula to compare the variants: there is no measured number, and the structural cause of any difference would be configuration, not architecture. The
capacity model for the real thing lives in [CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

---

## 5. Worked examples

### 5.1 Beginner

**N-B1. Name the ring.** Where do `Account`, `TransferRules` and `JdbcAccountGateway` live in clean? `entity`, `entity`, `adapter.persistence.jdbc`. Which one knows SQL? Only the third. Which imports
point outward? None of the first two.

**N-B2. The ticket.** Key `notes-key-0001` sends 10000 from `ACC-A` to `ACC-B`: 201. Repeat identically: 200 plus `Idempotent-Replay: true`, same `transferId`. Repeat with 5000: 422
`idempotency_key_reused`. Write the balances after each call: 90000/110000, 90000/110000, 90000/110000.

**N-B3. Spot the annotation.** In which variant can you find `@Transactional` in a business class? Only layered (`TransferService`, `AccountService`, `AuditService`). In the other three there is no `@Transactional`
annotation; `TransactionTemplate` appears in exactly one outer-ring class each (`SpringTransactionBoundary`, `SpringTransactionExecutor`, `SpringUnitOfWork`), and `TransactionalTransferUseCase` is a plain class
whose name only sounds like the annotation. The Compare key `transactional_sites` states this in one line.

### 5.2 Intermediate

**N-I1. Add a persistence adapter.** Sketch a `file` adapter for hexagonal. PREDICTED: new package `adapter.out.persistence.file` implementing `LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`; a
conditional section in `PersistenceConfig`; a new `TransactionExecutor` implementation; the value `file` accepted by `StartupChecks`; zero changes in `domain` or `application`. New ArchUnit rules R6c, R6d
(file vs jdbc, file vs memory) keep the adapters independent. Wrong if the file adapter needs a new method on a port (then the port leaked something).

**N-I2. Move the transaction.** Suppose you want the audit read to be REPEATABLE READ in clean. Where? Add a read-only variant to `TransactionBoundary` (as onion has `inReadOnlyTransaction`) and use it
in `GetAuditSummary`; implement in `SpringTransactionBoundary` (`setReadOnly(true)`, `setIsolationLevel(ISOLATION_REPEATABLE_READ)`) and in `MemoryTransactionBoundary`. Closes known defect 19 for clean
(ILLUSTRATIVE; not done in the code).

**N-I3. Write the probe first.** To add a rule "hexagonal `adapter.in` must not use `domain` classes directly", write the violating test class `WebUsesDomain` in the web `probe` package, add the rule factory,
run `ArchitectureViolationProbeTest` and watch the new probe test pass (the rule fails on the probe), THEN run `ArchitectureTest` on the production classes. PREDICTED: it fails, because `TransferController`
uses `DomainException` types for mapping (the rule should then allow the domain exceptions, as R4's wording "and the domain exceptions" says).

### 5.3 Advanced

**N-A1. Why the second lookup exists.** Two same-key requests wait on the same rows. Without the lookup after the locks the loser may see "insufficient funds" (drained balance) instead of the replay. The fix
is in layered, clean (lock first), hexagonal, onion; the plain tests with a fake port that commits "while waiting" pin it.

**N-A2. A proxy that is not there.** A developer calls `this.replayAfterRace(command)` inside `TransferService.transfer`. PREDICTED: the new transaction does not start (the call bypasses the proxy), and the read
happens in the aborted transaction of the failed insert, which on PostgreSQL answers "current transaction is aborted". This is why the retry sits in the controller in layered.

**N-A3. Defend, then attack.** Defend "hexagonal" for a team of six with two delivery mechanisms: ports are named, the decorator keeps transactions out of the core, plain tests exist. Attack it: the decorator can be
forgotten (the controller injects the plain service), the ports multiply, the style costs 25 inner files for a 3-endpoint API. State what evidence would flip you (a measured time to add a rule, a count of review
comments about imports, `inner_spring_imports` over time).

---

## 6. Architecture review checklist (for a pull request that touches the structure)

- [ ] Does any inner-ring file gain an import from an outer ring or from `org.springframework`, `jakarta`, `java.sql`? (rules R1/R2/R6, R3, `innerRingsAreFrameworkFree`)
- [ ] Is a new interface declared in the ring that USES it, not next to its implementation?
- [ ] Is the new class registered in the composition root only (`WiringConfig`, `UseCaseConfig`, `AppConfig`) and not referenced by anyone else?
- [ ] Does a new adapter depend only inward and not on a sibling adapter (web, jdbc, memory, fault)?
- [ ] Is the transaction scope still around the WHOLE use case, and does it still contain no slow external call?
- [ ] Does a failure inside the scope still propagate unchanged, so the web layer maps it once to `transfer_failed`?
- [ ] Is the idempotency key still stored in the same transaction as the money movement, and re-checked after the locks?
- [ ] Are locks still taken in ascending account id order, in one statement for jdbc?
- [ ] Did the shared `ContractSuite` change when the HTTP behaviour changed, and did all four variants get the change?
- [ ] Do the probes still prove the rules (every new rule has a violating probe class that imports both ends)?
- [ ] Is the number you quote labelled PREDICTED, ESTIMATE or measured, and is the claim tied to a criterion?

---

## 7. Anti-patterns

| Anti-pattern | Where it shows up | Symptom | Cure |
|---|---|---|---|
| Anemic service over concrete repositories | layered `TransferService` | cannot be built without `JdbcClient`; rules only tested through the database | keep rules in plain classes and test them; or move to an inner-ring variant |
| Framework annotation in the core | `@Service` or `@Transactional` in `usecase`, `application`, `core` | `inner_spring_imports` above 0; R2/R6 red | create beans in the composition root; open transactions in the outer ring |
| Interface next to its implementation | `adapter.persistence.jdbc.AccountGateway` declared beside `JdbcAccountGateway` | usecase imports an adapter package; R2 red | declare the interface in `usecase` |
| Port per method | hexagonal with one port per SQL statement | dozens of one-method interfaces | group by collaboration (the lab splits only read and write of accounts) |
| Pass-through ring | an application service that only forwards to a domain service | two classes, one method each | merge, or give the ring a job |
| Forgotten decorator | controller injects the plain `TransferMoneyService` | no transaction, half-applied transfers | expose only the decorated bean (as `UseCaseConfig` does) |
| Self-invocation of a proxied method | `this.method()` of a `@Transactional` method | the second transaction never starts | call through another bean or restructure |
| Repository commits | `commit()` inside each repository | half a transfer after a failure | the scope belongs around the use case |
| Test that starts Spring to test a rule | a `PlainTest` with `@SpringBootTest` | slow, and `tests_with_spring` rises | build the class by hand with fakes |
| Rule without a probe | an ArchUnit rule that never failed | passes on an empty selection | add a violating test-only class that imports both ends |
| Reading the pyramid as a score | "161 tests beat 92" | test count as vanity metric | ask what each test proves and how fast |

---

## 8. Failure-mode cheat sheet

| Symptom | Likely cause | Where to look | Check |
|---|---|---|---|
| Balances changed after a 500 | exception swallowed inside the scope, or snapshot not restored | the retry/catch around the unit; `MemoryStore.inUnit` | S06-02 diagnostic |
| `ledgerEntries` above 0, balances unchanged | ledger write outside the unit | which repository call sits outside `inTransaction` | S06-02 |
| A retry with the same key answers 200 or 422 | key survived the rollback | the transfer row must roll back with the money | S06-02 |
| `insufficient_funds` where a replay was expected | key re-check missing after the locks | `earlierResult` / second `findByIdempotencyKey` | the race tests (A1) |
| Deadlock under opposite transfers | locks not in ascending id order | `lockForUpdate`, `loadPairForUpdate`, `lockForTransfer` | S06-07, C-12 |
| `ArchitectureTest` red after an innocent change | an inner class gained an outer import or annotation | the rule message names the class and the target | rule `because` text |
| `ArchitectureViolationProbeTest` red | a rule stopped catching its probe | the probe class header, the rule's package patterns | defect 17 |
| `tests_run=0` in `test.sh` | the `-Dtest` filter matched nothing, or a class was renamed | the class names `*PlainTest`, `ArchitectureTest` | S06-08/09 diagnostics |
| Layered refuses to start with `memory` | by design | `StartupChecks`; ADR-003 | S06-06, C-16 |
| Start fails for jdbc with a missing password | `PB_DB_PASSWORD` not set | `bash scripts/db-up.sh`, then `start.sh` reads `.run/db-password` | S06-11 |
| Transfer ids skip a number after a rollback on jdbc | PostgreSQL sequence is not transactional | known defect 18 | A2 in [04-CONCEPTS.md](04-CONCEPTS.md) |
| `/lab/*` answers 404 | the variant was started without `--lab` | `start.sh --lab` | S06-11 |

---

## 9. Common mistakes

1. Treating "we use Spring DI" as "we invert the dependency". The package that declares the interface decides.
2. Putting the key FORMAT check in the wrong ring. The lab shows four answers: layered web controller (`checkKey`) and `model.Ids`; clean `entity.TransferRules`; hexagonal `domain.TransferPolicy`; onion the application
   service (`KEY_PATTERN`). Decide whether the rule is about the request or about money, and write the answer down.
3. Reading a green `ArchitectureTest` as proof. It covers the imported classes and static dependencies; an unused import is invisible, reflection is invisible.
4. Using `-Dtest=ArchitectureTest` and forgetting `ArchitectureViolationProbeTest`. The second class proves the first has teeth.
5. Starting layered without the database. It supports `jdbc` only; run `bash scripts/db-up.sh` first (known defect 23).
6. Reusing an idempotency key across experiments. Keys live with the transfer row; use a new key or `POST /lab/reset` (clean, hexagonal, onion on memory also reset on restart).
7. Comparing ids across persistence modes after a rollback (defect 18).
8. Calling the unit test "plain" and then importing Spring into it. S06-09 and `tests_with_spring` exist to catch that.
9. Quoting a Compare number as a measurement of quality. It counts text; defect 14.
10. Claiming a speed advantage for a variant. The lab proves no such thing.
11. Editing the shared `contract/` sources to make one variant pass. The contract is the shared promise; change it for all or for none.
12. Putting a secret on a command line. The password goes only through `PB_DB_PASSWORD`; `start.sh` and `test.sh --with-db` read `.run/db-password` themselves.

---

## 10. One-page summaries

### 10.1 Layered (port 20601, jdbc only)

Idea: floors, calls go down. Packages `web`, `service`, `repository`, `model`, `config`. Business rules in `TransferService` (`@Service`, `@Transactional`), concrete `@Repository` classes over `JdbcClient`, passive model records.
Transaction: declarative annotation on the service; the idempotency retry sits in `TransferController` because the proxy ends the transaction. Rules: downward layers, web must not use repository, no cycles, model free of Spring.
Strength (criterion: fewest concepts): cheapest to read and write for thin rules. Weakness (criterion: testable rules without infrastructure): the service needs a `JdbcClient`; PREDICTED `inner_spring_imports` 10; no memory adapter by design ([ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md)).

### 10.2 Clean (port 20602, jdbc and memory)

Idea: rings, arrows inward. Packages `entity`, `usecase`, `adapter.web`, `adapter.persistence.{jdbc,memory}`, `framework.config`. Rules in `TransferRules` (what) and `TransferMoneyInteractor` (when); gateways, `TransactionBoundary`,
`FaultPoint`, `TransferOutputBoundary` are inner-owned interfaces; `TransferPresenter` builds the HTTP reply. Transaction: the interactor calls the port. Rules R1..R6. Strength (testability): `inner_spring_imports` 0, 100 plain tests PREDICTED. Cost
(file count): PREDICTED 40 inner files, a presenter per response ([ADR-004](adr/ADR-004-clean-architecture-variant.md)).

### 10.3 Hexagonal (port 20603, jdbc and memory)

Idea: the core with ports, adapters plug in. Packages `domain`, `application.{port.in,port.out,service}`, `adapter.in.web`, `adapter.out.{persistence.jdbc,persistence.memory,fault}`, `bootstrap`. Transaction: a decorator
(`TransactionalTransferUseCase`) applied in `UseCaseConfig`; the core knows no transactions. Rules R1..R10. Strength (core without transaction concept): PREDICTED 25 inner files, `inner_spring_imports` 0. Risk: the forgotten decorator,
port proliferation ([ADR-005](adr/ADR-005-hexagonal-variant-ports-and-adapters.md)).

### 10.4 Onion (port 20604, jdbc and memory)

Idea: rings of domain model, domain services, application services, infrastructure. Packages `core.model`, `core.repository`, `core.service`, `application`, `infrastructure.*`. Transaction: the application service uses the
`UnitOfWork` that the domain ring owns. Rules: `onionArchitecture()` plus framework-free and self-contained model. Strength: a vocabulary for the layers between the centre and the outside; the domain ring owns the transaction
interface and the failure seam. Cost: PREDICTED 38 inner files, the most rings ([ADR-006](adr/ADR-006-onion-variant.md)).

### 10.5 The comparison in four sentences

All four satisfy the same 48 contract tests. They differ in what the business code is allowed to import (PREDICTED: Spring in layered, nothing in the other three), in where the transaction lives (four answers), in how many files and rings
that costs (PREDICTED 26, 40, 25, 38 inner files), and in how much of the rules can be tested without infrastructure. No variant is predicted to be faster; no throughput difference is claimed.

---

## 11. What this week does not teach

Domain-driven design aggregates and bounded contexts, event sourcing and CQRS, distributed transactions and sagas, authentication and authorisation (known defect 5), schema migrations, retry on serialization failure (Week 03), module
boundaries inside one deployable (Week 07), cloud deployment (see [CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) and [14 Cloud mapping](14-CLOUD-MAPPING.md)), and any speed measurement.

---

## 12. Revision summary (ten sentences)

1. Same behaviour, four structures, one shared contract (48 declared tests, once per variant).
2. The dependency rule: source dependencies point inward; inner rings declare interfaces, outer rings implement them.
3. IoC and DI come from Spring; DIP is about which package owns the interface.
4. Layered: floors; the service uses concrete repositories and Spring; PREDICTED 10 Spring imports in the inner files.
5. Clean: entity, use case, adapters, framework; presenter behind an output boundary; the interactor calls `TransactionBoundary`.
6. Hexagonal: ports in and out; the transaction is a decorator in the composition root.
7. Onion: model, domain services, application services, infrastructure; `UnitOfWork` is owned by the domain ring.
8. Rollback means memory snapshot or database transaction; the key and the transfer roll back together.
9. ArchUnit rules plus violation probes are fitness functions; they see class files only (known defects 7 and 17).
10. The honest conclusion is conditional: choose by criterion, state the PREDICTED direction and when it would be wrong; at this size the extra layers cost more than they give (known defect 1).

---

## 13. Glossary

| Term | Meaning in this project |
|---|---|
| Adapter | Code that translates between a port and a technology (a controller, a JDBC class, the lab fault class) |
| Application service | The class that orchestrates one use case (`TransferApplicationService`, `TransferMoneyService`) |
| ArchUnit | Library that checks class-file dependencies from JUnit; here the core library 1.4.1 only (UNVERIFIED, C-02) |
| Black-box test | A test that uses only the public interface (HTTP), as `ContractSuite` does |
| Bootstrap | The hexagonal package of the composition root |
| Composition root | The one place that creates and wires the objects (`WiringConfig`, `UseCaseConfig`, `AppConfig`) |
| Contract suite | `ContractSuite` in `contract/`: 48 declared tests, shared by the four variants |
| Decorator | A class that implements the same interface as the one it wraps and adds behaviour (`TransactionalTransferUseCase`) |
| Dependency inversion | The design rule that policy owns the abstraction detail implements |
| Dependency rule | Source dependencies point only inward |
| Entity | Innermost-ring business object or rule holder (`entity.Account`, `entity.TransferRules`) |
| Fault point | A framework-free seam (`FaultPoint.reach(FailurePoint)`) where the lab injects `AFTER_DEBIT` or `AFTER_CREDIT` |
| Fingerprint | Lower-case hex SHA-256 of `from\|to\|amount` stored with the idempotency key |
| Fitness function | An automated check of an architectural property (ArchUnit rule, Compare metric) |
| Gateway | Clean-architecture name for an output interface to storage |
| Hexagon | The core: domain plus application |
| Idempotency key | Client-chosen header value that makes a repeated POST safe |
| Inner ring | Compare's notion: layered `service`+`model`; clean `entity`+`usecase`; hexagonal `domain`+`application`; onion `core`+`application` |
| Input port | Interface that the outside calls to use the core (`TransferMoneyUseCase`) |
| Interactor | Clean-architecture name for a use-case implementation |
| IoC | The framework calls your code and controls its lifecycle |
| Ledger | The list of DEBIT and CREDIT lines; two per transfer |
| Memory adapter | In-process maps with a global lock and snapshot rollback; volatile, single-process |
| Onion architecture | Rings: domain model, domain services, application services, infrastructure |
| Output boundary | Interface the clean use case calls to deliver a result (`TransferOutputBoundary`) |
| Output port | Interface the core calls to reach the outside (`LoadAccountsPort`) |
| Presenter | Clean adapter that implements the output boundary and builds the HTTP reply |
| Probe | A test-only class that deliberately violates a rule to prove the rule fails |
| Replay | A repeated identical request answered 200 with the stored body and `Idempotent-Replay: true` |
| Repository | Collection-like storage interface (onion interface; layered concrete class) |
| Rollback | Undoing all writes of a unit: database `ROLLBACK` or memory snapshot restore |
| TransactionBoundary / TransactionExecutor / UnitOfWork | The clean / hexagonal / onion names for "run this lambda in one transaction" |
| Unit of work | A scope that commits or undoes all the changes of one use case together |
