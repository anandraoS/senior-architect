# 10 Testing strategy (PocketBank Architecture Lab)

> **Status: GENERATED / NOT EXECUTED.** Nothing in this document was compiled, run or measured. Every count was recounted by reading the test sources (see section 11 for the commands that repeat the recount on the Mac); every pass is PREDICTED; every number that depends on how Surefire counts a skipped class is an ESTIMATE. Commands that depend on macOS, Docker, PostgreSQL 16, Maven resolution, ArchUnit 1.4.1 or Spring Boot 4 behaviour are marked "verify on the Mac".
> Related: [09-SCENARIOS.md](09-SCENARIOS.md) (S06-08, S06-09 and S06-12 run the suites described here), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-05, C-11, C-13, C-14, C-19; known defects in its section 8), [08-RUNBOOK.md](08-RUNBOOK.md), [02-SETUP.md](02-SETUP.md), [04-CONCEPTS.md](04-CONCEPTS.md), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [ADR-009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-010](adr/ADR-010-shared-black-box-contract-suite.md), [ADR-001](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md), [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md).

## Contents

1. Strategy: what each kind of test is for
2. The numbers: per class, per variant, in total
3. The shared contract suite and how it is compiled into each variant
4. Test classes of the layered variant
5. Test classes of the clean variant
6. Test classes of the hexagonal variant
7. Test classes of the onion variant
8. Helper classes
9. ArchUnit rules and violation probes per variant
10. Running the tests: offline, with the database, one class, Surefire parsing, skipped counts
11. Recounting on the Mac (check C-19)
12. What is not tested
13. Results (blank)

## 1. Strategy: what each kind of test is for

The week builds ONE transfer use case four times. The tests are organised so that the same question is asked at four different distances from the architecture:

| Kind | Question it answers | Needs | Where |
|---|---|---|---|
| Plain inner-ring test (`*PlainTest`) | do the business rules work with no framework, no container and no database? | JUnit only (hand-written fakes, no Mockito) | every variant; fewest possible in layered, by design |
| Adapter test (memory) | does the memory adapter keep its promises (ordering, locking, snapshot rollback)? | JUnit only | clean, hexagonal, onion |
| Adapter test (jdbc, `JdbcAdapterTest`) | does the PostgreSQL adapter keep the same promises with a REAL rollback, real row locks and a real unique constraint? | PostgreSQL on 127.0.0.1:20605 and `PB_DB_PASSWORD` | all four variants (in layered also `TransferServiceJdbcAdapterTest`) |
| Architecture test (`ArchitectureTest`) | does the production code obey the dependency rule of its style? | ArchUnit core library 1.4.1 called from plain JUnit | all four |
| Violation probe test (`ArchitectureViolationProbeTest`) | can each rule actually fail? | the same, plus test-only classes in `probe` packages | all four |
| Contract run (`VariantContractTest` extends `ContractSuite`) | do the four variants behave identically at the HTTP boundary? | a Spring context on a random loopback port; PostgreSQL for layered only | all four; 48 shared tests each |
| Scenarios (`scenarios/S06-NN.sh`) | the same properties across real JVMs, plus things a unit test cannot see (startup refusal, loopback, Compare metrics) | see [09-SCENARIOS.md](09-SCENARIOS.md) | outside Maven |

Design decisions that follow from the week's purpose:

- **No Mockito, no mocking library anywhere.** The inner rings declare small interfaces (gateways, ports, repository interfaces, a unit of work); the tests implement them by hand (`FakeBank`, `FakePorts`, `FakeWorld`, `ScriptedFaultPoint`, a counting and a failing transaction executor). Whether a style makes this easy is the thing being compared.
- **The Spring context is started by as few classes as possible.** In clean, hexagonal and onion the only test class that starts a Spring context is `VariantContractTest` (memory adapter, no database); their `JdbcAdapterTest` classes build the adapters by hand over a `JdbcClient`. In layered the service cannot be built without a `JdbcClient` (known defect, 17 section 8 item 3), so its business tests start a Spring context against the database: `JdbcAdapterTest`, `TransferServiceJdbcAdapterTest` and `VariantContractTest` (all skipped offline).
- **Scope honesty.** The layered plain tests can only cover the static parts (`TransferValidationPlainTest`, `IdempotencyHasherPlainTest`, response shapes, startup rules). The transfer rules of layered are tested against PostgreSQL in `TransferServiceJdbcAdapterTest`. This is the finding of the layered variant, not a gap in the tests ([ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md)).
- **Probes are production-invisible.** A violating class lives under `src/test/java/.../probe` (or `probe`-named packages) and is never instantiated, never annotated, and is excluded from the production import with `ImportOption.DoNotIncludeTests`.
- **The black-box suite never imports Spring or any variant class.** It talks HTTP through `ContractClient` (JDK `HttpClient`) and parses with Jackson 3 (`tools.jackson.databind`, UNVERIFIED: verify on the Mac that the Boot 4 test classpath provides it, check C-01).
- **Timings are never asserted by a unit test** except bounded waits and timeouts that guard against a hang (`@Timeout(90)` on the concurrency contract test; latches and barriers with bounded waits in the memory concurrency tests).

## 2. The numbers: per class, per variant, in total

Counts are declared `@Test` methods recounted by reading each file (a grep for `@Test` at the start of a line gives the same per-variant totals: 92, 161, 132, 112). A review round had reported 122 for hexagonal, 124 for onion and 499 in total; those were arithmetic slips of the reviewers. The corrected figures are hexagonal 132, onion 112 and own total 497.

| Variant | Plain classes | Plain tests | Memory adapter tests | Other no-database tests | Jdbc-guarded tests | Architecture tests | Probe tests | Own total | Contract run | Declared executions |
|---|---|---|---|---|---|---|---|---|---|---|
| layered | 8 | 57 | none (no memory adapter) | 0 | 23 (`JdbcAdapterTest` 9 + `TransferServiceJdbcAdapterTest` 14) | 7 | 5 | **92** | 48 (database) | 140 |
| clean | 9 | 100 | 23 (`MemoryLockAdapterTest` 5, `MemoryOrderingAdapterTest` 8, `MemoryRollbackAdapterTest` 10) | 7 (`SchemaScriptAdapterTest`) | 6 (`JdbcAdapterTest`) | 10 | 15 | **161** | 48 (memory) | 209 |
| hexagonal | 8 | 75 | 19 (`MemoryAdapterTest`) | 0 | 12 (`JdbcAdapterTest`) | 11 | 15 | **132** | 48 (memory) | 180 |
| onion | 6 | 68 | 19 (`MemoryConcurrencyAdapterTest` 3, `MemoryRepositoriesAdapterTest` 8, `MemoryUnitOfWorkAdapterTest` 8) | 5 (`StartupChecksTest`) | 9 (`JdbcAdapterTest`) | 5 | 6 | **112** | 48 (memory) | 160 |
| **total** | 31 | 300 | 61 | 12 | 50 | 33 | 41 | **497** | 192 | **689** |

Arithmetic check of each row: layered 57 + 7 + 5 + 23 = 92; clean 100 + 23 + 7 + 6 + 10 + 15 = 161; hexagonal 75 + 19 + 12 + 11 + 15 = 132; onion 68 + 5 + 19 + 9 + 5 + 6 = 112; column totals 57 + 100 + 75 + 68 = 300, 23 + 19 + 19 = 61 memory-adapter tests (clean 23, hexagonal 19, onion 19), 7 + 5 = 12 other, 23 + 6 + 12 + 9 = 50 jdbc-guarded, 7 + 10 + 11 + 5 = 33, 5 + 15 + 15 + 6 = 41; 300 + 61 + 12 + 50 + 33 + 41 = 497.

The 48 contract tests are declared once in `contract/` and EXECUTED four times (once per `VariantContractTest`), so the PREDICTED number of test executions of a full run with the database up is 497 + 4 x 48 = 689 (ESTIMATE: it holds if JUnit reports every inherited method once per subclass, which is standard behaviour, verify on the Mac).

Offline default (`bash scripts/test.sh all`, no `PB_DB_PASSWORD`): six classes are skipped because of `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")`: layered `VariantContractTest` (48 declared tests), layered `JdbcAdapterTest` (9), layered `TransferServiceJdbcAdapterTest` (14), clean `JdbcAdapterTest` (6), hexagonal `JdbcAdapterTest` (12) and onion `JdbcAdapterTest` (9). That is 98 skipped declared tests in 6 classes. Surefire may report this as 6 skipped containers or as 98 skipped methods (17 section 8 item 15), so two readings are PREDICTED (ESTIMATE, neither measured):

| Reading | Layered | Clean | Hexagonal | Onion | Total tests_run | Total skipped |
|---|---|---|---|---|---|---|
| A: a skipped class counts as one test (class-level skip) | run 72, skipped 3 | run 204, skipped 1 | run 169, skipped 1 | run 152, skipped 1 | **597** | **6** |
| B: every method of a skipped class counts (per-method skip) | run 140, skipped 71 | run 209, skipped 6 | run 180, skipped 12 | run 160, skipped 9 | **689** | **98** |

How the numbers arise: executed declared tests offline are layered 140 - 71 = 69, clean 209 - 6 = 203, hexagonal 180 - 12 = 168, onion 160 - 9 = 151, total 591; reading A adds one per skipped class (3, 1, 1, 1), reading B counts the 98 skipped methods inside `tests_run` and `skipped`. In both readings `failures=0 errors=0` is PREDICTED. With `--with-db` and a healthy database both readings collapse to `tests_run=689 skipped=0` (PREDICTED; verify on the Mac).

## 3. The shared contract suite and how it is compiled into each variant

`contract/src/test/java/com/senior/pocketbank/contract/` holds three files and no `pom.xml`:

| File | Role |
|---|---|
| `ContractSuite.java` | the abstract suite: 48 `@Test` methods, `@BeforeEach resetToFixture()` (calls `POST /lab/reset`), `@AfterEach disarmFailure()` (sets the failure point back to `NONE`); both hooks are `protected` so a variant can override them (17 section 8 item 24); two abstract methods `baseUrl()` and `expectedVariant()` |
| `ContractClient.java` | a thin JDK `HttpClient` wrapper (HTTP/1.1): `get`, `post`, `send` with raw header support, a `Response` record (status, body, headers with a `header(name)` lookup); no Spring |
| `Json.java` | package-private helpers over Jackson 3: `tree`, `text`, `str`, `num`, `bool`, `names` (`num` and `bool` return a sentinel instead of throwing for a missing or wrongly typed node, 17 section 8 item 24) |

**Compilation.** Each variant `pom.xml` declares the `org.codehaus.mojo:build-helper-maven-plugin` 3.6.0, execution `add-shared-contract-tests`, phase `generate-test-sources`, goal `add-test-source`, source `${project.basedir}/../../contract/src/test/java`. The folder is therefore compiled INTO the variant's test classes: the four builds stay independent (no shared parent, no aggregator, no shared artifact), but the shared source folder is a coupling point (17 section 8 item 8; [ADR-001](adr/ADR-001-four-independent-builds-and-shared-contract-sources.md)). Whether the plugin version resolves and the source folder is picked up is UNVERIFIED (check C-03). `build.sh` uses `-Dmaven.test.skip=true`, which skips test COMPILATION too, so a broken test or contract source cannot block the lab jars (17 section 8 item 21).

**Binding to a variant.** Every variant has `src/test/java/com/senior/pocketbank/VariantContractTest.java`:

| Variant | Annotations | Persistence | Needs |
|---|---|---|---|
| layered | `@SpringBootTest(RANDOM_PORT, properties = {"pocketbank.persistence=jdbc", "pocketbank.lab.enabled=true"})` and `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")` | jdbc | PostgreSQL on 20605, schema `pb_layered` |
| clean | `@SpringBootTest(RANDOM_PORT, properties = {"pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})` | memory | nothing |
| hexagonal | `@SpringBootTest(RANDOM_PORT, ...)` with the memory adapters and lab mode on | memory | nothing |
| onion | `@SpringBootTest(RANDOM_PORT, properties = {"pocketbank.persistence=memory", "pocketbank.lab.enabled=true"})` | memory | nothing |

Each class overrides `baseUrl()` (`"http://127.0.0.1:" + port` from `@LocalServerPort`, whose Boot 4 package is UNVERIFIED, check C-01) and `expectedVariant()` (`layered`, `clean`, `hexagonal`, `onion`). The class name does not end with `PlainTest` because it starts a Spring context, so `-Dtest='*PlainTest'` never selects it.

**What the 48 tests assert** (names are the real method names; every test starts from the fixture because `@BeforeEach` resets the lab; only status and the `error` code are compared for failures, message texts differ on purpose, 17 section 8 item 6; field ORDER is asserted on the raw text):

| Group | Count | Tests |
|---|---|---|
| reads | 6 | `initialFixtureHasTwoAccountsInIdOrder`, `accountByIdReturnsOneAccountObject`, `invalidAccountIdAnswers400`, `unknownAccountAnswers404`, `ledgerIsEmptyBeforeAnyTransfer`, `ledgerHoldsDebitAndCreditWithBalanceAfterOldestFirst` |
| transfers | 5 | `standardTransferCreatesWithExactBodyAndMovesMoney`, `transferIdsFollowTheSequenceAndCreatedAtIsUtcSeconds`, `transferCanBeReadBackById`, `unknownTransferIdAnswers404`, `illFormedTransferIdAnswers404` |
| idempotency | 7 | `replayAnswers200WithTheStoredBodyAndMovesNoMoney`, `replayIsDecidedByTheRequestNotByItsText`, `replayWinsOverInsufficientFundsOfTheLaterState`, `keyReusedWithAnotherRequestAnswers422`, `missingIdempotencyKeyAnswers400`, `invalidIdempotencyKeyAnswers400`, `idempotencyKeyOfEightAndSixtyFourCharactersIsValid` |
| validation | 12 | `malformedJsonAnswers400InvalidRequest`, `trailingTokenAnswers400InvalidRequest`, `unknownPropertyAnswers400InvalidRequest`, `duplicatePropertyAnswers400InvalidRequest`, `wrongTypedValuesAnswer400InvalidRequest`, `missingFieldAnswers400InvalidRequest`, `emptyAndNonObjectBodiesAnswer400InvalidRequest`, `malformedBodyIsJudgedBeforeTheIdempotencyKey`, `amountOutsideOneToHundredMillionAnswers422InvalidAmount`, `amountBoundariesAreInclusive`, `sameAccountAnswers422`, `checksRunInTheDocumentedOrder` |
| business failures | 4 | `unknownFromAccountAnswers404`, `unknownToAccountAnswers404`, `insufficientFundsAnswers422AndLeavesEverythingUntouched`, `transferOfExactlyTheBalanceSucceeds` |
| http shape | 5 | `everyErrorBodyHasExactlyStatusErrorMessageInOrder`, `nonJsonMediaTypeAnswers415`, `unknownPathAnswers404NotFound`, `wrongMethodAnswers405MethodNotAllowed`, `healthAnswersUp` |
| audit | 2 | `initialAuditSummaryIsBalancedAndEmpty`, `auditSummaryStaysBalancedAfterSeveralTransfers` |
| rollback and lab | 6 | `failureAfterDebitRollsEverythingBack`, `failureAfterCreditRollsEverythingBack`, `armedFailureDoesNotMaskValidationErrors`, `failureEndpointRejectsAnUnknownValue`, `labInfoDescribesTheVariantAndFollowsTheFailureSetting`, `labResetRestoresFixtureAndRestartsTheSequence` |
| concurrency | 1 | `twentyParallelOppositeTransfersKeepTheTotalAndBalance` (`@Timeout(90)`) |
| **total** | **48** | 6 + 5 + 7 + 12 + 4 + 5 + 2 + 6 + 1 |

**What the suite does NOT do.** It does not assert the next transfer id after a rolled-back transfer (the jdbc sequence is not transactional while the memory adapter restores it, 17 section 8 item 18); it does not test the `Location` header that layered adds on 201 (item 20); it does not test other framework 4xx statuses (406, 413) that hexagonal maps differently (item 20); it requires the lab endpoints, so it cannot test the lab-off 404 (S06-11 does, for clean, hexagonal and onion). The S06-04 table (34 requests, four variants) covers the same KINDS of rows as the validation group over real JVMs but is not the same list (see [09-SCENARIOS.md](09-SCENARIOS.md)).

The suite runs on jdbc only for layered. The memory-backed contract run of clean, hexagonal and onion is NOT repeated on jdbc by Maven; those adapters are exercised by `JdbcAdapterTest` and by the scenarios S06-05, S06-06 and S06-07. Running the contract suite on every adapter an inner ring claims to support is the natural next step (section 12).

## 4. Test classes of the layered variant

Folder: `variants/layered/src/test/java/com/senior/pocketbank/`. 13 test classes (12 own plus `VariantContractTest`), `ArchitectureRules.java` and six probe classes: 20 files. Own total 92.

| Class (package) | Tests | Needs | What it proves |
|---|---|---|---|
| `PocketBankPropertiesPlainTest` (`config`) | 3 | nothing | the defaults the variant adds for absent properties (persistence, lab flag, failure point) |
| `SchemaScriptPlainTest` (`repository`) | 3 | nothing | the statement splitter that applies `db/schema.sql`, and the shipped schema file itself |
| `UniqueViolationsPlainTest` (`repository`) | 7 | nothing | unique-violation recognition on hand-made `SQLException` objects: only a violation of the idempotency key may become a replay; every other failure stays an error |
| `IdempotencyHasherPlainTest` (`service`) | 5 | nothing | the request fingerprint; honest scope: one of the few business pieces of layered testable without a database |
| `StartupChecksPlainTest` (`service`) | 10 | nothing | jdbc with a password on loopback is accepted; `memory` refused with a clear message; unknown, missing or blank persistence refused; values matched exactly; blank or missing password refused and the message names `PB_DB_PASSWORD`; a refusal message never contains the configured password (the test password is generated at test time, no literal); loopback accepted, non-loopback or missing address refused; the `isLoopback` helper |
| `TransferValidationPlainTest` (`service`) | 7 | nothing | the STATIC rules of `TransferService.validate` and the id formats: amount bounds inclusive, amount outside the range, same account, the amount is judged before the same-account rule, account id, transfer id and idempotency key formats |
| `ApiErrorPlainTest` (`web`) | 8 | nothing | exact response shapes and field order on the raw text (the application mapper switches off Jackson 3's alphabetical property order) |
| `StrictBodyReaderPlainTest` (`web`) | 14 | nothing | the strict reader: a wrong media type is 415, every body problem is 400 `invalid_request` (malformed, trailing token, unknown or duplicate property, wrong types, missing fields, empty and non-object bodies) |
| `JdbcAdapterTest` (`repository`) | 9 | database + `PB_DB_PASSWORD`, Spring context | the three concrete repositories against PostgreSQL: schema applied and fixture seeded; `lockForUpdate` returns ascending id order whichever way the arguments are given and omits unknown accounts; a transfer row stored and read back by key and id; a second insert with the same key raises the race exception, a duplicate id is not mistaken for a race; ledger lines oldest first and totalled; the reset clears tables, restores balances and restarts the sequence; the table refuses a negative balance |
| `TransferServiceJdbcAdapterTest` (`service`) | 14 | database + `PB_DB_PASSWORD`, Spring context | the transfer rules of layered, which cannot run without a `JdbcClient`: the service is a declarative transaction proxy; the standard transfer writes the stored record and two ledger lines; exact balance succeeds and one unit more is refused; unknown and ill-formed accounts; AFTER_DEBIT and AFTER_CREDIT roll everything back (including the transfer row and the ledger) and the same key works afterwards; validation errors win over an armed failure; replay moves no money, still answers after the account was emptied; the same key with another request is refused; `find` answers not found; a replay after a race returns the winner's transfer |
| `ArchitectureTest` | 7 | nothing | two guard tests (the production import is non-empty and contains no probe class) and the five layered rules (section 9) |
| `ArchitectureViolationProbeTest` | 5 | nothing | each of the five rules fails on its probe |
| `VariantContractTest` | 48 (inherited) | database + `PB_DB_PASSWORD`, Spring context | the shared contract on layered over jdbc (section 3) |

Sum of own tests: 3 + 3 + 7 + 5 + 10 + 7 + 8 + 14 = 57 plain, + 9 + 14 = 80, + 7 + 5 = 92. The `StartupChecksPlainTest` class runs offline and S06-06 and S06-11 assert the same refusals from outside.

## 5. Test classes of the clean variant

Folder: `variants/clean/src/test/java/com/senior/pocketbank/`. 17 test classes (16 own plus `VariantContractTest`), `ArchitectureRules.java`, four helper classes (section 8) and eleven probe classes: 33 files. Own total 161.

| Class (package) | Tests | Needs | What it proves |
|---|---|---|---|
| `AccountPlainTest` (`entity`) | 9 | nothing | entity behaviour: debit and credit return new immutable values and keep the rest, exact balance allowed and one more refused, an account can never be built with a negative balance, account and transfer id formats, the fixture holds two accounts worth 200000 in total |
| `RequestFingerprintPlainTest` (`entity`) | 4 | nothing | the fingerprint is 64 lower-case hex characters; the same meaning gives the same fingerprint |
| `TransferRulesPlainTest` (`entity`) | 10 | nothing | the pure transfer rules: amount bounds inclusive, same account, idempotency key length and characters, and the transfer plan (moves the amount, conserves the total, allows exactly the balance and refuses one more, does not change its inputs) |
| `StartupChecksPlainTest` (`framework`) | 7 | nothing | the startup rules and the lab failure switch of the outermost ring, which are pure Java |
| `FailureKindPlainTest` (`usecase`) | 2 | nothing | every domain exception maps to its own `FailureKind` |
| `QueryInteractorsPlainTest` (`usecase`) | 15 | nothing | `GetAccounts`, `GetAccount`, `GetLedger`, `GetTransfer`, `GetAuditSummary` against `FakeBank` |
| `TransferMoneyInteractorPlainTest` (`usecase`) | 29 | nothing | the whole transfer rule set against `FakeBank` and `RecordingTransferOutput`: success presents the stored fields; ledger gets one debit and one credit with balances after; exact balance; replay presents a replay and moves no money; replay wins over insufficient funds of the later state; key reuse in either direction; key reuse is judged before account existence; insufficient funds stores no key; unknown source or destination; existence before funds; amount, same-account and key checks; the contract order of checks; validation failures do not start a unit of work; AFTER_DEBIT and AFTER_CREDIT roll back (including the ledger); the failure carries the original cause for the log; a retry after rollback succeeds and numbers from one; an armed fault does not mask business failures; an unexpected storage error becomes `transfer_failed` after rollback; a duplicate-key race is answered as a replay |
| `RequestBodiesPlainTest` (`adapter.web`) | 16 | nothing | media type, strict JSON and field types, the rules the contract suite also checks over HTTP, in milliseconds |
| `TransferPresenterPlainTest` (`adapter.web`) | 8 | nothing | the presenter, the implementation of the use-case ring's output boundary: what the client sees for success, replay and every failure kind, with the exact field order |
| `MemoryLockAdapterTest` (`adapter.persistence.memory`) | 5 | nothing | the global lock: units of work never interleave, opposite transfers cannot deadlock, concurrent requests with one key produce one transfer (barriers and latches, bounded waits, timeouts) |
| `MemoryOrderingAdapterTest` (same) | 8 | nothing | accounts ascending by id whatever the insertion order; `lockForUpdate` returns the lower id first whatever the argument order and skips missing accounts; `findById` empty for unknown; ledger lines oldest first per account; the six-digit transfer sequence; transfers found by id and by key and counted; a second transfer with the same key is reported as a duplicate |
| `MemoryRollbackAdapterTest` (same) | 10 | nothing | the snapshot rollback of `MemoryStore`, first through the unit of work directly (what exactly is restored), then through the real interactor with an injected failure |
| `SchemaScriptAdapterTest` (`adapter.persistence.jdbc`) | 7 | nothing | the statement splitter of `SchemaInitializer`, the shipped `db/schema.sql`, and the unique-violation detection that turns a database error into the use-case ring's duplicate-key signal; runs offline |
| `JdbcAdapterTest` (same) | 6 | database + `PB_DB_PASSWORD` | real transaction rollback, real row locks, real unique constraint on schema `pb_clean`; do not run it while a clean variant is running on jdbc |
| `ArchitectureTest` | 10 | nothing | a guard test that something was imported and the nine rules R1 .. R6 (section 9) |
| `ArchitectureViolationProbeTest` | 15 | nothing | a test that the probes are test-only and absent from the production import, and 14 tests that each rule fails on its probe (one test, `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt`, documents that R2 does NOT catch `java.sql` and only R6 does) |
| `VariantContractTest` | 48 (inherited) | Spring context, memory | the shared contract on clean over the memory adapter |

Sum of own tests: 9 + 4 + 10 + 7 + 2 + 15 + 29 + 16 + 8 = 100 plain; 5 + 8 + 10 = 23 memory; + 7 + 6 = 136; + 10 + 15 = 161.

## 6. Test classes of the hexagonal variant

Folder: `variants/hexagonal/src/test/java/com/senior/pocketbank/`. 13 test classes (12 own plus `VariantContractTest`), `architecture/ArchitectureRules.java`, `application/FakePorts.java` and sixteen probe classes: 31 files. Own total 132.

| Class (package) | Tests | Needs | What it proves |
|---|---|---|---|
| `TransferRequestParserPlainTest` (`adapter.in.web`) | 15 | nothing | strict request reading and media-type check of the driving adapter: every malformed shape of the contract table is 400 `invalid_request`, a wrong media type 415 |
| `FaultAdapterPlainTest` (`adapter.out.fault`) | 4 | nothing | a fresh `LabFaultAdapter` never throws; only the armed point throws; the armed state can be changed |
| `SchemaStatementsPlainTest` (`adapter.out.persistence.jdbc`) | 4 | nothing | how the schema script is cut into statements; the shipped `db/schema.sql` |
| `QueryServicesPlainTest` (`application`) | 12 | nothing | the three read-side services (accounts, transfer, audit) against `FakePorts`; the audit tests tamper with the fake's data on purpose to show that the summary notices |
| `TransferMoneyServicePlainTest` (`application`) | 15 | nothing | the transfer service built with six constructor arguments and tested with no Spring, no transaction and no database: success writes the records, `createdAt` is UTC truncated to seconds, steps run in the documented order, replay returns the stored transfer, replay wins even when the account is emptied afterwards, a same-key race with a drained balance is a replay and not insufficient funds, key reuse, insufficient funds writes nothing and stores no key, exact balance, unknown accounts, validation before any port call, the contract order of checks, failure after debit and after credit propagate, an armed failure does not mask validation |
| `StartupChecksPlainTest` (`bootstrap`) | 7 | nothing | the static `StartupChecks.check` rules (inert placeholder values) |
| `TransactionalDecoratorPlainTest` (`bootstrap`) | 8 | nothing | the two transaction decorators with a counting and a failing executor: the transaction is opened by the decorator around the delegate, the delegate knows nothing of it, the executor's failure reaches the caller; this proves the placement claim from the outside |
| `TransferPolicyPlainTest` (`domain`) | 10 | nothing | the static, pure domain policy; the fixture has two accounts with a constant total |
| `MemoryAdapterTest` (`adapter.out.persistence.memory`) | 19 | nothing | the memory adapters wired as the composition root wires them (shared `MemoryStore`, `MemoryTransactionExecutor`, the real services and both decorators): snapshot rollback of balances, transfer, ledger and key after either failure, the id sequence is part of the snapshot, any exception restores the snapshot, writes outside a unit of work and nested units of work are refused, the reset restores the fixture; ordering contracts (accounts by id, pair in ascending id order, ledger oldest first); and three concurrency tests (twenty parallel opposite transfers lose no money and never deadlock, parallel requests with one key create exactly one transfer, the audit sees only states between transfers while transfers run; a `Thread.yield()` was added to the audit reader to avoid starving the writers, 17 section 8 item 24) |
| `JdbcAdapterTest` (`adapter.out.persistence.jdbc`) | 12 | database + `PB_DB_PASSWORD` | the jdbc adapters wired like the composition root (real services, real `SpringTransactionExecutor`, both decorators) on schema `pb_hexagonal` |
| `ArchitectureTest` (`architecture`) | 11 | nothing | one test per rule R1 .. R10, with R6 split in a and b |
| `ArchitectureViolationProbeTest` (`architecture`) | 15 | nothing | each rule fails on its probe (R3 and R4 have two to four probes) |
| `VariantContractTest` | 48 (inherited) | Spring context, memory | the shared contract on hexagonal over the memory adapters |

Sum of own tests: 15 + 4 + 4 + 12 + 15 + 7 + 8 + 10 = 75 plain; + 19 + 12 = 106; + 11 + 15 = 132.

## 7. Test classes of the onion variant

Folder: `variants/onion/src/test/java/com/senior/pocketbank/`. 14 test classes (13 own plus `VariantContractTest`), `ArchitectureRules.java`, helpers `support/FakeWorld.java` and `infrastructure/persistence/memory/MemoryWorld.java`, and five probe classes: 22 files. Own total 112.

| Class (package) | Tests | Needs | What it proves |
|---|---|---|---|
| `QueryApplicationServicesPlainTest` (`application`) | 14 | nothing | the read and lab application services (account queries, audit, lab use cases) over the in-memory fakes of the domain ring's interfaces |
| `TransferApplicationServicePlainTest` (`application`) | 23 | nothing | the application service against hand-written fakes of the domain ring's repository interfaces and a fake unit of work: the order of checks, idempotency, rollback and the single unit of work, without a server |
| `AccountModelPlainTest` (`core.model`) | 7 | nothing | the centre ring: values and invariants; the demo fixture has two accounts with INR 1,000 each |
| `IdempotencyHasherPlainTest` (`core.service`) | 4 | nothing | the fingerprint is SHA-256 of `from|to|amount` |
| `TransferDomainServicePlainTest` (`core.service`) | 9 | nothing | the business rules of a transfer as ordinary method calls on ordinary values |
| `WebJsonPlainTest` (`infrastructure.web`) | 11 | nothing | the exact JSON text of every response shape (field order is contractual), the status mapping of application errors, strict request reading |
| `StartupChecksTest` (`infrastructure.config`) | 5 | nothing (imports Spring, so not named `PlainTest`) | the startup checks (ADR-014) built by hand over a plain environment; the "password" is a throw-away number computed in the test |
| `MemoryConcurrencyAdapterTest` (`infrastructure.persistence.memory`) | 3 | nothing | the global lock serialises units of work: parallel opposite transfers neither deadlock nor create or destroy money |
| `MemoryRepositoriesAdapterTest` (same) | 8 | nothing | ordering guarantees (accounts by id, ascending lock order whatever the argument order, ledger oldest first), the sequence, the idempotency lookup, the duplicate-key contract |
| `MemoryUnitOfWorkAdapterTest` (same) | 8 | nothing | the unit of work takes the global lock, snapshots all state and restores it on any exception |
| `JdbcAdapterTest` (`infrastructure.persistence.jdbc`) | 9 | database + `PB_DB_PASSWORD` | a real rollback, ascending row-lock order and the other promises the memory adapter can only imitate, on schema `pb_onion` |
| `ArchitectureTest` | 5 | nothing | `onionRingsHold`, `innerRingsAreFrameworkFree`, `modelIsSelfContained`, `ringsFormNoCycle` and a test that every ring of the production code is populated |
| `ArchitectureViolationProbeTest` | 6 | nothing | three probes for the ring rule, one for the self-contained model, two for the framework-free rule; the cycle rule has no probe |
| `VariantContractTest` | 48 (inherited) | Spring context, memory | the shared contract on onion over the memory adapter |

Sum of own tests: 14 + 23 + 7 + 4 + 9 + 11 = 68 plain; + 5 = 73; + 3 + 8 + 8 = 92; + 9 = 101; + 5 + 6 = 112.

## 8. Helper classes

| Helper | Variant and package | Role |
|---|---|---|
| `FakeBank` | clean, `usecase` | hand-written in-memory implementation of the use-case ring's gateways and the transaction boundary; lets interactors run without Spring, a database or an adapter |
| `RecordingTransferOutput` | clean, `usecase` | implementation of `TransferOutputBoundary` that records what the use case presented (success, replay, failure kind) |
| `ScriptedFaultPoint` | clean, `usecase` | a fault point that throws at a scripted `FailurePoint` |
| `MemoryWorld` | clean `adapter.persistence.memory`; onion `infrastructure.persistence.memory` | builds the shared memory store and its gateways or repositories for the adapter tests |
| `FakePorts` | hexagonal, `application` | in-memory fake of all output ports; the audit tests tamper with its data |
| `FakeWorld` | onion, `support` | in-memory fakes of the domain ring's repository interfaces and a fake unit of work |
| `ArchitectureRules` | each variant (layered and clean and onion in the test root package; hexagonal in `architecture`) | static factories for the ArchUnit rules, used by both the architecture test and the probe test (section 9) |
| `probe` classes | each variant | deliberately violating, never instantiated, never annotated classes (eleven in clean, sixteen in hexagonal, six in layered, five in onion) |
| counting and failing executors | hexagonal `TransactionalDecoratorPlainTest` (inline) | hand-written `TransactionExecutor` implementations that count calls and that fail on demand |
| `ContractClient`, `Json` | `contract/` | HTTP and JSON helpers of the shared suite (section 3) |

## 9. ArchUnit rules and violation probes per variant

[ADR-009](adr/ADR-009-archunit-core-library-rules-and-violation-probes.md) fixes the approach: the ArchUnit CORE library (`com.tngtech.archunit:archunit` 1.4.1, test scope, UNVERIFIED, check C-02) is called from plain JUnit 5 tests, with no `archunit-junit5` engine. Each variant has one `ArchitectureRules` class (static factories returning an `ArchRule`), one `ArchitectureTest` (production classes, one test per rule) and one `ArchitectureViolationProbeTest` (one probe per rule, which must fail).

How the imports differ, and why (17 section 8 item 17):

- **Production rules** import `com.senior.pocketbank` with `ImportOption.DoNotIncludeTests`, so no probe and no test class is ever judged.
- **`noClasses()` and `classes()` rules** (they judge the ACCESSING side) need only the probe class in the import; the target of the illegal dependency is matched by name. The hexagonal probe test imports only the probe packages (`domain.probe`, `application.probe`, `adapter.in.web.probe`, the two persistence probe packages and `adapter.out.fault.probe`), and for the cycle rule both ends, and requires the report to contain the simple name of the intended probe class.
- **`layeredArchitecture()` and `onionArchitecture()` rules** judge the ACCESSED side ("this layer may only be accessed by these layers"), so a probe must be imported TOGETHER WITH the production class it accesses. The layered probe test imports class by class (the accessed `ApiError` among them); the onion probe test imports ALL production classes plus one probe package (a lambda `ImportOption` that keeps every non-test location and the one `/probe/` folder). The onion probes were fixed for this in the review round (17 section 8 item 24). Behaviour of ArchUnit 1.4.1 on an empty layer or an empty `that()` selection is UNVERIFIED (item 17); the layered and onion rules declare their layers optional so that a probe run with few classes does not fail on an empty layer, and a guard test per variant proves the production import is not empty.
- **A probe assertion** requires an `AssertionError` whose message names the probe (layered: contains "Probe"; onion: contains the probe package). The exact violation texts of ArchUnit are UNVERIFIED.

### 9.1 Layered (5 rules, `ArchitectureTest` 7, probes 5)

Layers by package under `com.senior.pocketbank`: `web`, `service`, `repository`, `model`, `config`.

| Rule factory | Test | Rule | Probe test and probe class(es) |
|---|---|---|---|
| `layeredDependenciesPointDownward` | `layersDependDownwardOnly` | Web accessed by nobody; Config only by Web; Service only by Web and Config; Repository only by Service; Model by Web, Service, Repository, Config | `layeredRuleFailsWhenServiceUsesWeb`: `ServiceUsesWebProbe` |
| `webMustNotDependOnRepository` | `webDoesNotDependOnRepository` | no class in `web` depends on `repository` | `webToRepositoryRuleFailsWhenWebUsesARepository`: `WebUsesRepositoryProbe` |
| `repositoryAndModelMustNotDependOnWeb` | `repositoryAndModelDoNotDependOnWeb` | no class in `repository` or `model` depends on `web` | `repositoryAndModelToWebRuleFailsWhenRepositoryUsesWeb`: `RepositoryUsesWebProbe` |
| `layerPackagesAreFreeOfCycles` | `layerPackagesHaveNoCycles` | slices `com.senior.pocketbank.(*)..` are free of cycles | `cycleRuleFailsWhenServiceAndRepositoryDependOnEachOther`: `CycleServiceProbe`, `CycleRepositoryProbe` |
| `modelMustNotDependOnSpring` | `modelDoesNotDependOnSpring` | no class in `model` depends on `org.springframework..` | `modelSpringRuleFailsWhenModelUsesSpring`: `ModelUsesSpringProbe` |
| (guards) | `guardProductionClassesAreImported`, `guardProbeClassesAreNotInTheProductionImport` | the production import is non-empty and holds no probe | (none) |

The layered rules deliberately do NOT forbid Spring in `service` and `repository` (the service carries `@Transactional`, the repositories use `JdbcClient`): that is the style's honest weakness ([ADR-003](adr/ADR-003-layered-variant-and-its-honest-weaknesses.md)) and the reason Compare reports a non-zero `inner_spring_imports` for layered (PREDICTED 10).

### 9.2 Clean (9 rules, `ArchitectureTest` 10, probes 15)

Rings: `entity` (innermost), `usecase`, `adapter` (`adapter.web`, `adapter.persistence.jdbc`, `adapter.persistence.memory`), `framework` (outermost, with the root application class).

| Rule factory | Rule | Probe class(es) |
|---|---|---|
| `entityDependsOnlyOnJava` (R1) | `..entity..` depends only on `java..` and itself | `EntityDependsOnUsecaseProbe`, `EntityUsesJakartaProbe` |
| `usecaseDependsOnlyOnEntityAndJava` (R2) | `..usecase..` depends only on entity, usecase and `java..` | `UsecaseDependsOnAdapterProbe`, `UsecaseUsesSpringProbe` |
| `adaptersDependInwardOrOnLibraries` (R3) | adapters depend on usecase, entity, `java..` and framework libraries only, never on the composition root | `WebDependsOnApplicationProbe` |
| `webDoesNotDependOnPersistence` (R4a) | `adapter.web` does not depend on `adapter.persistence` | `WebDependsOnPersistenceProbe` |
| `persistenceDoesNotDependOnWeb` (R4b) | `adapter.persistence` does not depend on `adapter.web` | `PersistenceDependsOnWebProbe` |
| `jdbcDoesNotDependOnMemory` (R4c) | `adapter.persistence.jdbc` does not depend on `adapter.persistence.memory` | `JdbcDependsOnMemoryProbe` |
| `memoryDoesNotDependOnJdbc` (R4d) | `adapter.persistence.memory` does not depend on `adapter.persistence.jdbc` | `MemoryDependsOnJdbcProbe` |
| `frameworkIsReferencedOnlyFromFrameworkAndRoot` (R5) | nothing outside `framework` and the root class depends on `framework` | `WebUsesFrameworkProbe` |
| `innerRingsHaveNoFrameworkImports` (R6) | no `org.springframework`, `jakarta`, `java.sql` or `javax.sql` in `entity` and `usecase` | `UsecaseUsesSpringProbe`, `UsecaseUsesJavaSqlProbe`, `EntityUsesJakartaProbe` |

Tests: `somethingWasImported` (guard) plus one test per rule in `ArchitectureTest`; in the probe test `probesAreTestOnlyAndAbsentFromTheProductionImport`, then `r1FailsForAnEntityThatDependsOnAUseCase`, `r1FailsForAnEntityThatUsesTheServletApi`, `r2FailsForAUseCaseThatDependsOnAnAdapter`, `r2FailsForAUseCaseThatUsesSpring`, `r3FailsForAnAdapterThatNamesTheRootApplication`, `r4a`, `r4b`, `r4c`, `r4d`, `r5FailsForAnAdapterThatDependsOnTheFrameworkRing`, `r6FailsForSpringInTheUseCaseRing`, `r6FailsForJavaSqlInTheUseCaseRing`, `r6FailsForJakartaInTheEntityRing` and `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt` (R2 allows what R6 forbids: the two rules overlap on purpose and the test pins which one catches `java.sql`). Eleven probe files serve fourteen failing tests (a probe can serve two rules).

### 9.3 Hexagonal (11 rules, `ArchitectureTest` 11, probes 15)

Packages: `domain`, `application` (`port.in`, `port.out`, `service`), `adapter.in.web`, `adapter.out` (`persistence.jdbc`, `persistence.memory`, `fault`), `bootstrap` (composition root).

| Test | Rule | Probe test |
|---|---|---|
| `r1DomainDependsOnlyOnJava` | `..domain..` depends only on `java..` and itself | `r1DomainToApplicationIsReported` (`DomainUsesApplication`) |
| `r2ApplicationDependsOnlyOnDomainAndJava` | `..application..` depends only on `java..`, domain and application | `r2ApplicationToAdapterIsReported` (`ApplicationUsesAdapter`) |
| `r3CoreHasNoFrameworkJakartaOrSqlImports` | domain and application have no `org.springframework`, `jakarta` or `java.sql` dependency | `r3DomainToSqlIsReported` (`DomainUsesSql`), `r3ApplicationToSpringIsReported` (`ApplicationUsesSpring`) |
| `r4InputAdaptersUseOnlyInputPorts` | `adapter.in` depends on `application.port.in` only (never port.out, service, adapter.out, bootstrap) | `r4WebToOutputPortIsReported` (`WebUsesOutputPort`), `r4WebToServiceIsReported` (`WebUsesService`), `r4WebToPersistenceAdapterIsReported` (`WebUsesPersistenceAdapter`), `r4WebToBootstrapIsReported` (`WebUsesBootstrap`) |
| `r5OutputAdaptersDependOnlyOnOutputPortsAndDomain` | `adapter.out` depends on `application.port.out`, domain, `java..` and the Spring JDBC libraries only | `r5PersistenceAdapterToServiceIsReported` (`JdbcUsesService`) |
| `r6aJdbcAdaptersDoNotUseMemoryAdapters` | `persistence.jdbc` does not depend on `persistence.memory` | `r6aJdbcToMemoryIsReported` (`JdbcUsesMemory`) |
| `r6bMemoryAdaptersDoNotUseJdbcAdapters` | `persistence.memory` does not depend on `persistence.jdbc` | `r6bMemoryToJdbcIsReported` (`MemoryUsesJdbc`) |
| `r7FaultAdapterIsIndependent` | `adapter.out.fault` depends on no persistence adapter, no driving adapter and not on bootstrap | `r7FaultToPersistenceIsReported` (`FaultUsesPersistence`) |
| `r8PersistenceAdaptersDoNotUseOtherAdapters` | `adapter.out.persistence` depends on no fault adapter, no driving adapter and not on bootstrap | `r8PersistenceToFaultIsReported` (`PersistenceUsesFault`) |
| `r9OnlyBootstrapDependsOnBootstrap` | nothing outside `bootstrap` and the root class depends on `bootstrap` | `r9AdapterToBootstrapIsReported` (`FaultUsesBootstrap`) |
| `r10NoCyclesBetweenTopLevelPackages` | no cycles between domain, application, adapter and bootstrap | `r10CycleBetweenDomainAndApplicationIsReported` (`CycleDomainSide`, `CycleApplicationSide`) |

The mapping of a probe class to a probe test beyond what the test names say (for example which probe `r9` uses) is read from the names and is ESTIMATE-level; check C-13 on the Mac is the proof. Sixteen probe files serve fifteen tests (the cycle rule needs two classes).

### 9.4 Onion (4 rules, `ArchitectureTest` 5, probes 6)

Rings: `core.model` (centre), `core.repository` and `core.service` (domain services), `application`, adapters `infrastructure.web`, `infrastructure.persistence.jdbc`, `infrastructure.persistence.memory`, `infrastructure.config`.

| Rule factory | Test | Rule | Probe test (probe class) |
|---|---|---|---|
| `onionRings` | `onionRingsHold` | ArchUnit `onionArchitecture()`: domain models, domain services, application services and four adapters that may use every inner ring but not each other; optional layers | `onionRuleReportsTheModelUsingADomainService` (`ModelUsesServiceProbe`), `onionRuleReportsADomainServiceUsingTheApplicationRing` (`ServiceUsesApplicationProbe`), `onionRuleReportsTheApplicationUsingAnAdapter` (`ApplicationUsesInfrastructureProbe`) |
| `innerRingsAreFrameworkFree` | `innerRingsAreFrameworkFree` | `..core..` and `..application..` use no `org.springframework`, `jakarta`, `java.sql` or `javax.sql` | `frameworkFreeRuleReportsSpringInTheDomainServiceRing` (`RepositoryUsesSpringProbe`), `frameworkFreeRuleReportsJavaSqlInTheApplicationRing` (`ApplicationUsesJdbcApiProbe`) |
| `modelIsSelfContained` | `modelIsSelfContained` | `core.model` depends only on `java..` and `core.model` | `selfContainedModelRuleReportsTheModelUsingADomainService` (`ModelUsesServiceProbe`) |
| `noRingCycles` | `ringsFormNoCycle` | slices `com.senior.pocketbank.(*)..` (core, application, infrastructure) are free of cycles | **none** (a gap, section 12) |
| (guard) | `everyRingOfTheProductionCodeIsPopulated` | every ring of the production code has classes | (none) |

A consequence the rule file documents: in ArchUnit's onion rule an adapter may not be accessed by any other layer, so `AppConfig` (the `config` adapter) must not reference the jdbc or memory adapter classes; the persistence adapters register themselves with `@ConditionalOnProperty` and the configuration only sees the interfaces.

## 10. Running the tests: offline, with the database, one class, Surefire parsing, skipped counts

All commands: working directory `week-06`, Java 21 (see [LOCAL_ENVIRONMENT](../../00-foundation/LOCAL_ENVIRONMENT.md); `test.sh` checks for Java 21 before it starts), Maven on the PATH, internet access for the first run (UNVERIFIED, C-01, C-02, C-03). Verify every command on the Mac.

```
bash scripts/test.sh all                                   # offline (the default); all four variants
bash scripts/test.sh clean                                 # one variant
bash scripts/test.sh clean -- -Dtest='*PlainTest'          # only the plain inner-ring tests of clean
bash scripts/test.sh all -- -Dtest='Architecture*Test'     # ArchitectureTest and ArchitectureViolationProbeTest of every variant (S06-08)
bash scripts/db-up.sh                                      # PostgreSQL 16 on 127.0.0.1:20605, writes .run/db-password
bash scripts/test.sh all --with-db                         # the same run, now including the database-backed classes
mvn -f "variants/clean/pom.xml" test                       # direct Maven, no summary parsing; same offline behaviour only if PB_DB_PASSWORD is unset
```

**What `test.sh` does** (read from `scripts/test.sh`):

- It accepts one variant selector (`layered|clean|hexagonal|onion|all`, default `all`), `--with-db`, and Maven arguments after `--` limited to `-Dname=value` (letters, digits and `. _ - * # , ! |` in the value) and the flags `-q -B -e -o`; anything else is refused with exit status 2, so nothing can point Maven at another pom or settings file. When `-Dtest` is present it adds `-Dsurefire.failIfNoSpecifiedTests=false`.
- It removes every ambient `SPRING_*`, `SERVER_*`, `MANAGEMENT_*` and `POCKETBANK_*` variable and always unsets `PB_DB_PASSWORD` and `PB_DB_ADMIN_PASSWORD` first. That is why a default run is offline and reproducible.
- With `--with-db` it requires `.run/db-password` and an answering port 20605, reads the password from the file and exports it as `PB_DB_PASSWORD` for the Maven process only (environment only, never a command line, never printed).
- It touches a marker file, sleeps one second, runs `mvn -q -f variants/V/pom.xml test` for each selected variant (output also saved under `.run/results/`, which holds no secret), and then sums only the `variants/V/target/surefire-reports/*.txt` files that are NEWER than the marker, so a stale report from an earlier run is never counted.
- It prints, per variant, `variant=V tests_run=N failures=N errors=N skipped=N` and `variant=V maven_exit_status=N`, then `total tests_run=N failures=N errors=N skipped=N`. Exit status 0 means every selected Maven run succeeded and nothing failed or errored; 1 otherwise; 2 usage error. A run in which nothing matched prints `tests_run=0` and a note.

**Surefire parsing.** Each report file has a line of the form `Tests run: N, Failures: F, Errors: E, Skipped: S, Time elapsed: ...`. `sum_reports` takes the lines that START with `Tests run:` and adds the numbers that follow the tokens `run:`, `Failures:`, `Errors:` and `Skipped:`. The format of the `.txt` reports and the way a class-level skip is written are Surefire-version dependent (UNVERIFIED, verify on the Mac): `-q` quiet mode still writes the reports.

**Skipped counts and the class-level skip caveat (17 section 8 item 15).** The database-backed classes are guarded only by `@EnabledIfEnvironmentVariable(named = "PB_DB_PASSWORD", matches = ".+")`. Consequences:

1. With the variable unset (the `test.sh` default) JUnit skips the whole class. Whether Surefire writes that as one skipped container or as one skipped test per method depends on its version, so the PREDICTED offline totals are two readings, 597 run and 6 skipped (A) or 689 run and 98 skipped (B), section 2. Do not treat either as a measurement; record the observed reading in section 13 and in [17-VERIFICATION.md](17-VERIFICATION.md).
2. With the variable set but no database on 127.0.0.1:20605 (for example `PB_DB_PASSWORD` exported in the shell and used with plain `mvn`) the guard passes and the classes FAIL at context start or connection instead of skipping. The number of errors then depends on how many methods JUnit reports for a context failure (ESTIMATE: up to the 98 declared tests). A TCP-check `ExecutionCondition` would fix this half of the problem; it is not built (item 15).
3. With `--with-db` and a healthy database nothing is skipped (PREDICTED `skipped=0`).

**Database caveats when running with `--with-db`.** The database tests use the variant schemas `pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion` with the role `pocketbank_app`. They reset and rewrite rows (`resetToFixture` calls `POST /lab/reset`, the jdbc adapter tests reset the schema), so do not run them while a variant is running on jdbc against the same schema: its data would be reset. Stop variants first (`bash scripts/stop.sh all`). Maven runs one fork (`forkCount` 1, `reuseForks` true) and classes run one after another, so two classes never use one schema at the same time. The Spring tests start their OWN server on a random port with the memory adapter (layered: jdbc), so they do not collide with ports 20601 to 20604 and do not touch a running variant.

**Related scenario assertions.** S06-08 runs `-Dtest='Architecture*Test'` per variant and asserts at least the declared rule and probe counts; S06-09 runs `-Dtest='*PlainTest'` and asserts at least the plain counts; S06-12 runs the offline full suite and reports totals and skipped (all three assert conservative MINIMUM counts, not exact counts, 17 section 8 item 22; the exact PREDICTED numbers are in this document). The `*PlainTest` selector matches 31 classes (layered 8, clean 9, hexagonal 8, onion 6) and 300 tests; onion's `StartupChecksTest` (5 tests, no Spring context but a Spring import) is outside that selector.

## 11. Recounting on the Mac (check C-19)

Run from `week-06` and compare with the numbers above. These are read-only commands (verify on the Mac; on Windows use the same patterns).

```
grep -rE '^[[:space:]]*@Test\b' variants/layered/src/test --include='*.java' | wc -l       # PREDICTED 92
grep -rE '^[[:space:]]*@Test\b' variants/clean/src/test --include='*.java' | wc -l         # PREDICTED 161
grep -rE '^[[:space:]]*@Test\b' variants/hexagonal/src/test --include='*.java' | wc -l     # PREDICTED 132
grep -rE '^[[:space:]]*@Test\b' variants/onion/src/test --include='*.java' | wc -l         # PREDICTED 112
grep -cE '^[[:space:]]*@Test\b' contract/src/test/java/com/senior/pocketbank/contract/ContractSuite.java   # PREDICTED 48
bash scripts/compare.sh --format table                                                    # keys test_files, test_methods, tests_with_spring, tests_plain
```

PREDICTED Compare test keys (ESTIMATE: the import-line rule of the tool decides, and probe classes that import Spring count as Spring files):

| Variant | `test_files` | `test_methods` | `tests_with_spring` | `tests_plain` |
|---|---|---|---|---|
| layered | 20 | 92 | 4 (`JdbcAdapterTest`, `TransferServiceJdbcAdapterTest`, `VariantContractTest`, probe `ModelUsesSpringProbe`) | 16 |
| clean | 33 | 161 | 3 (`JdbcAdapterTest`, `VariantContractTest`, probe `UsecaseUsesSpringProbe`) | 30 |
| hexagonal | 31 | 132 | 3 (`JdbcAdapterTest`, `VariantContractTest`, probe `ApplicationUsesSpring`) | 28 |
| onion | 22 | 112 | 4 (`StartupChecksTest`, `JdbcAdapterTest`, `VariantContractTest`, probe `RepositoryUsesSpringProbe`) | 18 |

`test_methods` does not include the 48 contract tests: the tool scans each variant's own `src/test/java`. The tool counts text, not semantics (17 section 8 item 14), so a disagreement of one or two with the grep above is a finding about the tool, not about the tests.

## 12. What is not tested

| Not tested | Why it matters | Where it is mentioned |
|---|---|---|
| the contract suite on jdbc for clean, hexagonal and onion | the three adapters are compared with the memory run of the suite only; the jdbc side is `JdbcAdapterTest` and the scenarios S06-05, S06-06, S06-07 | section 3; 17 section 8 item 15 |
| lab endpoints off (404 `not_found`) and the loopback bind | no unit test; S06-11 checks it from outside for clean, hexagonal and onion only; layered (jdbc only) is unchecked | [09-SCENARIOS.md](09-SCENARIOS.md) S06-11 |
| a violation probe for the onion cycle rule `noRingCycles` | one rule is not proven to bite | section 9.4 |
| the next transfer id after a rollback, and the id gaps on jdbc | the contract never asserts it; by reading the code layered and clean take the id after the `AFTER_DEBIT` point, hexagonal and onion before it, so after `AFTER_DEBIT` on jdbc hexagonal and onion burn an id and layered and clean do not, and after `AFTER_CREDIT` all four burn one (UNVERIFIED until run) | 17 section 8 item 18 |
| authentication and authorisation | none exists in the lab | 17 section 8 item 5 |
| the Compare tool and the shell scripts | no unit test; verified only through the scenarios and the checks | 17 section 8 items 14, 21 |
| the Compose file and the init script (role, four schemas, psql 15+ features `\getenv` and `\if`) | exercised only by S06-05 and check C-10 | 17 section 8 item 21 |
| ledger immutability at database level, serialization failure retries, isolation levels | out of scope for this week (Week 03) | 17 section 8 items 10, 12 |
| audit exactness while a transfer commits (clean reads inside one unit at READ COMMITTED on jdbc) | `balanced` could flicker in clean; the memory audit tests run under the global lock | 17 section 8 item 19 |
| parity details outside the contract: layered `Location` header, hexagonal 406 and 413 mapping, a replay with a failure armed | not asserted anywhere | 17 section 8 item 20 |
| anything ArchUnit cannot see: reflection, bean wiring by name, SQL text, runtime proxies | static class-file dependencies only | 17 section 8 item 7 |
| performance, load and throughput | no test or scenario compares variants by speed; only bounded waits guard against hangs | [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| code coverage and mutation testing | not measured | none |
| Windows execution of the scripts | they target macOS and bash 3.2 | 17 section 8 item 21 |

## 13. Results (blank)

Fill after running on the Mac; never fill from this document's predictions. Record the Surefire version and which skip reading (A or B) was observed.

| Run | Variant | tests_run | failures | errors | skipped | Observed skip reading | Date and machine |
|---|---|---|---|---|---|---|---|
| offline (`bash scripts/test.sh all`) | layered | | | | | | |
| offline | clean | | | | | | |
| offline | hexagonal | | | | | | |
| offline | onion | | | | | | |
| offline | total | | | | | | |
| with database (`--with-db`) | layered | | | | | | |
| with database | clean | | | | | | |
| with database | hexagonal | | | | | | |
| with database | onion | | | | | | |
| with database | total | | | | | | |
| `Architecture*Test` (S06-08) | each variant and total | | | | | | |
| `*PlainTest` (S06-09) | each variant and total | | | | | | |

PREDICTED for comparison (not measured): offline total 597 run and 6 skipped (reading A) or 689 run and 98 skipped (reading B); with the database 689 run and 0 skipped; `Architecture*Test` 33 + 41 = 74 tests; `*PlainTest` 300 tests; failures and errors 0 everywhere.

