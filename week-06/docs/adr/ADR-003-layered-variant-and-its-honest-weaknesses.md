# ADR-003: The layered variant, kept in its classic form, with its weaknesses stated

## Status

- Decision status: ACCEPTED for Week 06 (as the baseline of the comparison, not as a recommendation).
- Evidence status: GENERATED / NOT EXECUTED. The layered tests named below (92 declared own tests, reviewers' recount) are PREDICTED to pass, not run; 23 of them and the whole shared contract run need PostgreSQL. Limits: 17 section 8 items 1, 3, 7, 15, 20 and 23 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-014](ADR-014-lab-endpoints-loopback-and-db-secret-handling.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

## Context

### Business context

Most Spring Boot services are built layered: controllers call services, services call repositories, a `@Transactional` annotation makes the service method atomic. It is the style the team already knows and the cheapest to start. The lab needs that style built honestly, with the SAME transfer rules as the other three, so the cost of its shortcuts is visible in numbers and in test structure instead of in an opinion. The point is not that layered is bad (it is the right choice for small CRUD systems with stable infrastructure, D-13), but that its coupling is real and its testability story is different.

### Functional requirements

- The shared HTTP contract of all four variants (`ContractSuite`, 48 declared tests) must pass, including idempotent replay, rollback on `AFTER_DEBIT` and `AFTER_CREDIT`, ordered locking and the audit.
- Rollback on an injected failure must undo balances, the transfer row, both ledger lines and the idempotency key.
- `/lab/info` must report `variant` `layered` and `transactionPlacement` exactly `declarative @Transactional on the service layer`.

### Non-functional requirements

- Classic dependency direction: web calls service, service calls repository, nothing calls upward; the model package is passive.
- The code must look like what a team would really write (Spring stereotypes, a declarative transaction), not a layered variant dressed up as something cleaner.
- Honesty in the tests: the class headers must say what cannot be tested without a database and why.

### Constraints

- No memory adapter and no repository interfaces in this variant (the brief fixes this; it is the finding).
- Spring Boot 4.0.0 `spring-boot-starter-jdbc` provides the JDBC transaction manager that the `@Transactional` proxy uses (UNVERIFIED, C-01).
- Same SQL shape and the same ordered locking as the other variants (no throughput claim is made, brief section 8).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Classic layered: concrete `@Repository` classes over `JdbcClient`, `@Service` business class with a declarative `@Transactional`, JDBC only (chosen) | Yes | What most teams ship. Fewest concepts. Honest contrast for the comparison. Cost: the service cannot exist without a `JdbcClient`, no fake is possible, and the rollback mechanism is the JDBC transaction manager. |
| B. Layered with repository INTERFACES in the service package (dependency inversion at the data boundary), still `@Transactional` | Yes | The most common "improved" layered style. It would allow an in-memory fake and plain service tests. Rejected as the baseline because it is already half of the onion variant (interfaces owned by the inner layer), which would blur the comparison; also `@Transactional` would still tie rollback to a Spring transaction manager. |
| C. Layered plus a memory `PlatformTransactionManager` so that `@Transactional` also works over a map | Yes (in theory) | Would give the layered variant a `memory` mode. A custom transaction manager that snapshots and restores state is infrastructure code of the kind the other variants write behind a tiny interface; it would be more machinery than the style is meant to need and was not verified. Rejected. |
| D. Layered with the transaction opened programmatically in the controller | Yes | Moves the boundary to the web layer and mixes HTTP and transactions. A known anti-pattern; rejected. |
| E. Leave layered out of the lab | Yes | Removes the most common style from the comparison, so the other three could not be measured against what readers actually know. Rejected. |

Selection criteria, in order: (1) it must be the style readers actually write, (2) it must satisfy the same contract, (3) its weaknesses must be observable in code, tests and the Compare tool, (4) it must not pretend to be cleaner than it is.

## Decision

Option A. Package map (`variants/layered`, root `com.senior.pocketbank`, port 20601, `jdbc` only):

| Package | Classes (real names) | Role |
|---|---|---|
| `web` | `AccountController`, `TransferController`, `AuditController`, `LabController`, `LabDisabledController`, `ApiExceptionHandler`, `ApiError`, `ApiException`, `Responses`, `StrictBodyReader`, `TransferRequest` | thin HTTP layer |
| `service` | `TransferService` (`@Service`, `@Transactional`), `AccountService`, `AuditService`, `IdempotencyHasher`, `StartupChecks` (`@Component`), `FaultPoint` (the ONE interface), `FailurePoint` | business layer |
| `repository` | `AccountRepository`, `TransferRepository`, `LedgerRepository` (concrete `@Repository` classes over `JdbcClient`), `SchemaInitializer`, `UniqueViolations` | data layer, no interfaces |
| `model` | anemic records `Account`, `TransferRecord`, `LedgerEntry`, `TransferCommand`, `TransferResult`, `AuditSummary`, `LedgerTotals`, `Ids`, `Direction` and the exceptions (`PocketBankException` and subclasses, `IdempotencyRaceException`) | passive data, free of Spring |
| `config` | `AppConfig`, `LabFaultPoint` (implements `service.FaultPoint`), `PocketBankProperties` | wiring |

The layered weaknesses, stated as plainly as the code shows them:

1. NO MEMORY ADAPTER. `TransferService`'s constructor takes `AccountRepository`, `TransferRepository`, `LedgerRepository` (classes, not interfaces), `FaultPoint` and a `Clock`; each repository's constructor takes a `JdbcClient`. There is nothing to swap. `service.StartupChecks.check` therefore refuses `pocketbank.persistence=memory` with the text "the layered variant does not support pocketbank.persistence=memory: its @Transactional service layer is tied to the JDBC transaction manager (ADR-003); use pocketbank.persistence=jdbc or run the clean, hexagonal or onion variant" There are two lines of defence: `scripts/start.sh` refuses `--persistence memory` for layered before any JVM starts (scenario S06-06 asserts the non-zero exit, a message that names memory, and that nothing answers on port 20601), and `StartupChecks` inside the jar is the second line, covered by the plain test `StartupChecksPlainTest.memoryPersistenceIsRefusedWithAClearMessage`; S06-11 starts every jar directly only with an unknown value and with `jdbc` and no password, so the layered `memory` refusal inside the jar is not started through `java -jar` by any scenario.
2. THE SERVICE NEEDS A `JdbcClient`. The business rules (order of checks, ordered locking, the idempotency lookup repeated under the locks, funds, the two fault points) live in `TransferService.transfer` and can only be exercised through a database. Plain tests reach only the static pieces: `TransferService.validate`, `IdempotencyHasher`, `Ids`, `StrictBodyReader`, `ApiError`, `PocketBankProperties` defaults, `StartupChecks.check`, `UniqueViolations`, the schema script splitter. The rules themselves are tested by `TransferServiceJdbcAdapterTest` (14 tests, skipped unless `PB_DB_PASSWORD` is set) and by the shared contract through `VariantContractTest` (also skipped without `PB_DB_PASSWORD`). The class headers say so.
3. RACE RECOVERY LIVES IN THE CONTROLLER. `TransferService.transfer` is a declarative transaction. When the idempotency unique constraint is violated, `TransferRepository.insert` raises `IdempotencyRaceException`; the exception leaves the `@Transactional` proxy, which has ALREADY rolled back and finished the transaction. Re-reading the winner's row needs a NEW transaction, and a new transaction can only be started from outside the proxy (a call from inside `transfer` would be self-invocation and would bypass the proxy). So `web.TransferController.executeWithRaceRecovery` catches `IdempotencyRaceException` and calls `TransferService.replayAfterRace` (`@Transactional(readOnly = true)`). The same controller's `guarded` method wraps any unexpected `RuntimeException` as `TransferFailedException` (500 `transfer_failed`). Business flow control therefore sits in the web layer here; clean, hexagonal and onion keep the same step inside the use case or its decorator, because their transaction is an explicit call.
4. SPRING INSIDE THE BUSINESS LAYER. `service` imports `org.springframework` in four files (`@Service`, `@Transactional`, `Isolation`, `InitializingBean`, `Environment`, `@Component`): the Compare tool is PREDICTED to report `inner_spring_imports` 10 for layered (service plus model, none in model) against 0 for the other three, and `inner_files` 26 (recount). `inner_jdbc_imports` is PREDICTED 0 for layered because the JDBC types sit in `repository`, which is outside the layered inner rings; the real coupling to JDBC is transitive and the metric cannot see it (item 7 and [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md)).
5. THE RULES ARE PERMISSIVE ON PURPOSE. `ArchitectureRules.layeredDependenciesPointDownward` forbids upward access and `modelMustNotDependOnSpring` keeps the model passive, but nothing forbids `service` from importing Spring or the concrete repositories: that absence is the finding. `web` also depends on `config` (`LabController` imports `LabFaultPoint` and `PocketBankProperties`), which the rule allows.
6. TWO PARITY DIFFERENCES the contract does not test (item 20): layered adds a `Location` header on 201, and it inserts the transfer row after the balance updates (hexagonal and onion store the transfer row first), so its unique-key race surfaces late and is cleaned up by the rollback.

Architecture rules (ArchUnit, [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md)), `ArchitectureRules` factories checked by `ArchitectureTest` (7 tests) and each proved able to fail by `ArchitectureViolationProbeTest` (5 tests):

| Rule | Probe class (test-only, `src/test/java/.../probe/`) |
|---|---|
| `layeredDependenciesPointDownward` (layers Web, Service, Repository, Model, Config) | `service.probe.ServiceUsesWebProbe` (imported together with the accessed `web.ApiError`, item 17) |
| `webMustNotDependOnRepository` | `web.probe.WebUsesRepositoryProbe` |
| `repositoryAndModelMustNotDependOnWeb` | `repository.probe.RepositoryUsesWebProbe` |
| `layerPackagesAreFreeOfCycles` | `service.probe.CycleServiceProbe` with `repository.probe.CycleRepositoryProbe` |
| `modelMustNotDependOnSpring` | `model.probe.ModelUsesSpringProbe` |

Worked examples:

1. Start layered with `--persistence memory`: `bash scripts/start.sh --variant layered --persistence memory` exits 1 before building or starting anything and names memory. If the jar is started directly with `--pocketbank.persistence=memory`, the bean `startupChecks` throws before the schema initializer runs (`@DependsOn`), the process exits non-zero with the message above and no port is opened (verify on the Mac). With `jdbc` and a blank `PB_DB_PASSWORD` the refusal names the environment variable and never a value.
2. The race path. With the two fixture accounts every transfer locks the same two rows, so a same-key duplicate waits for the lock and the SECOND lookup in `TransferService.transfer` (taken under the locks) already finds the winner: replay or `idempotency_key_reused` without any exception. The unique-constraint path is the last line of defence for requests that do not share account rows (a design with more accounts, or another process): `TransferRepository.insert` raises `IdempotencyRaceException`, the proxy rolls that request back, `TransferController` calls `replayAfterRace`, which reads the winner in a new read-only transaction, compares the SHA-256 fingerprints and answers a replay (same request) or 422 `idempotency_key_reused` (another request). The two fixture accounts cannot reach this path through HTTP; `TransferServiceJdbcAdapterTest.replayAfterRaceReturnsTheWinnersTransferAndRefusesAnotherRequest` and `JdbcAdapterTest.theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException` exercise the pieces directly.
3. Run the unit suite offline: the 57 declared tests of the eight `*PlainTest` classes plus 7 architecture and 5 probe tests (69, PREDICTED) execute; `JdbcAdapterTest` (9), `TransferServiceJdbcAdapterTest` (14) and the 48-test contract run are skipped, which is why the layered column of `test.sh` shows skipped containers (their count depends on the Surefire version, item 15).

## Rejected alternatives and reasons

- B (interfaces plus `@Transactional`): right for a team that wants service tests without a database and is not ready for a full ring structure; rejected as the baseline because it hides the finding.
- C (memory transaction manager): right only if memory mode is a hard requirement of a layered codebase; here it is more infrastructure than the style should need.
- D (transaction in the controller): wrong in every case where a service can be reused by a second caller.
- E (omit layered): right if the audience already has a layered baseline from its own code.

## Consequences

### Positive

- Fewest concepts: three layers, concrete classes, one annotation for the transaction. A new developer can follow `TransferController.create` to `TransferService.transfer` to `AccountRepository.lockForUpdate` in three files.
- The declarative annotation keeps `TransferService.transfer` short: no try/finally, no template.
- Rollback needs no code: any `RuntimeException` leaving `transfer` (a business error, an injected failure, a unique violation) rolls back everything (`aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger`).

### Negative

- Business rules cannot be unit-tested without PostgreSQL, so the fast feedback of the other three variants is absent; the layered column of the test counts is dominated by database-dependent classes (23 of 92 declared own tests plus the 48-test contract run).
- A `@Transactional` proxy hides three things: the boundary is invisible in the method body, a self-invocation silently has no transaction, and the race recovery has to be written by the caller.
- The transaction mechanism is Spring's JDBC manager only: `memory` mode is impossible by construction (item 3).
- The scenarios S06-01 to S06-07 and S06-10 need `bash scripts/db-up.sh` because layered cannot run without PostgreSQL (item 23).

## Risks and failure modes

- `@Transactional` is removed or moved to a private or self-invoked method: the contract suite and `TransferServiceJdbcAdapterTest.transferServiceIsADeclarativeTransactionProxy` (asserts `AopUtils.isAopProxy`) would fail; no architecture rule would notice (ArchUnit sees class files, not proxies, item 7).
- A new controller calls a repository: caught by `webMustNotDependOnRepository`; a new service importing `JdbcClient` directly is NOT caught.
- `PB_DB_PASSWORD` is set but PostgreSQL is not running: database-backed classes fail at context start instead of skipping (item 15).
- The audit (`AuditService.summary`, `@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)`) is expected not to raise a serialization failure, because a read-only snapshot transaction in PostgreSQL does not (ASSUMPTION, verify on the Mac); the variants do not retry serialization failures (item 10).

## Operational burden

Needs the PostgreSQL container of `bash scripts/db-up.sh` for every meaningful run, one JVM on 127.0.0.1:20601, schema `pb_layered`. No other operational difference from the other variants is predicted; no throughput difference is claimed (all four share the lock order and the SQL shape).

## Reversibility

MEDIUM-HIGH. Extracting interfaces from the three repositories and moving them into `service` is a mechanical refactor that turns this variant into option B; moving the race recovery from `TransferController` into a non-transactional facade service is a small change. Going further to a memory mode means writing a transaction mechanism, which is what the other variants do.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run), layered recount 92 = 57 in eight `*PlainTest` classes + `ArchitectureTest` 7 + `ArchitectureViolationProbeTest` 5 + `JdbcAdapterTest` 9 + `TransferServiceJdbcAdapterTest` 14:
  - plain: `StartupChecksPlainTest.memoryPersistenceIsRefusedWithAClearMessage`, `TransferValidationPlainTest.theAmountIsJudgedBeforeTheSameAccountRule`, `IdempotencyHasherPlainTest`, `StrictBodyReaderPlainTest`, `ApiErrorPlainTest`, `PocketBankPropertiesPlainTest`, `SchemaScriptPlainTest`, `UniqueViolationsPlainTest`;
  - architecture: `ArchitectureTest.layersDependDownwardOnly`, `webDoesNotDependOnRepository`, `repositoryAndModelDoNotDependOnWeb`, `layerPackagesHaveNoCycles`, `modelDoesNotDependOnSpring` (plus two guard tests); probes `layeredRuleFailsWhenServiceUsesWeb`, `webToRepositoryRuleFailsWhenWebUsesARepository`, `repositoryAndModelToWebRuleFailsWhenRepositoryUsesWeb`, `cycleRuleFailsWhenServiceAndRepositoryDependOnEachOther`, `modelSpringRuleFailsWhenModelUsesSpring`;
  - database (skipped without `PB_DB_PASSWORD`): `TransferServiceJdbcAdapterTest.transferServiceIsADeclarativeTransactionProxy`, `aFailureAfterTheDebitRollsEverythingBackAndTheSameKeyWorksAfterwards`, `twoThreadsTransferringInOppositeDirectionsLockInTheSameOrderAndNeverDeadlock`, `parallelRequestsWithTheSameKeyExecuteExactlyOnceAndTheRestAreReplays`; `JdbcAdapterTest.theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException`, `lockForUpdateReturnsTheRowsInAscendingIdOrderWhicheverWayTheArgumentsAreGiven`;
  - shared contract: `VariantContractTest` (layered, jdbc, only with `PB_DB_PASSWORD`).
- Scenarios: S06-01 to S06-05 and S06-07 (layered on PostgreSQL), S06-06 (`start.sh` refuses `memory`), S06-08 (architecture tests), S06-09 (`inner_spring_imports` above 0: PREDICTED 10), S06-10 (`transactional_sites`: PREDICTED 8 annotation lines in `AccountService`, `AuditService` and `TransferService`), S06-11 (unknown value and missing password refused at startup; the lab-off check of layered is not covered because layered starts only with jdbc), S06-12 (offline totals).
- Checks: C-05, C-11, C-13, C-14, C-16 (layered refuses `memory` with a clear startup error), C-17. All pending.

## Migration trigger

Reconsider if: a second persistence technology or a fast domain test suite is wanted (extract repository interfaces: option B, then consider [ADR-006](ADR-006-onion-variant.md)); the race recovery or another cross-cutting rule needs a second caller (move it into a facade); the business layer grows rules that deserve tests without a database; the team standardises on a ring style (use the Compare numbers and the ArchUnit probes as the migration checklist, [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (layered style), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure, D-05 isolation level)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [TransferService](../../variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java), [TransferController](../../variants/layered/src/main/java/com/senior/pocketbank/web/TransferController.java), [AccountRepository](../../variants/layered/src/main/java/com/senior/pocketbank/repository/AccountRepository.java), [StartupChecks](../../variants/layered/src/main/java/com/senior/pocketbank/service/StartupChecks.java), [ArchitectureRules](../../variants/layered/src/test/java/com/senior/pocketbank/ArchitectureRules.java)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
