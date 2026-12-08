# ADR-007: Four transaction placements, one per variant: declarative annotation, use-case port, decorator in the composition root, unit of work owned by the domain ring

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The rollback, placement and race tests named below are PREDICTED to pass, not run; real PostgreSQL rollback is UNVERIFIED (C-07, C-11) and Spring Boot 4 / Spring 7 transaction behaviour is UNVERIFIED (C-01, verify on the Mac). Limits: 17 section 8 items 2, 3, 10, 18, 19 and 20 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md), [ADR-012](ADR-012-idempotency-fingerprint-and-replay.md).

## Context

### Business context

A transfer is several writes (debit, credit, transfer row, two ledger lines). If it fails in the middle, both balances must be unchanged: that is the whole story of the lab ("a failure injected in the middle of a transfer must leave both balances unchanged"). WHERE the transaction boundary lives is the most visible difference between the four architectures, because it decides what each ring may import, where the idempotency-race retry can be written, what can be tested without a database, and how easy it is to forget.

### Functional requirements

- On `AFTER_DEBIT` and `AFTER_CREDIT` (lab endpoint `/lab/failure`) every variant answers 500 `transfer_failed` and persists nothing: balances, ledger, the transfer row and the idempotency key are all rolled back; a retry of the same key after `NONE` succeeds.
- `/lab/info` reports exactly one of: `declarative @Transactional on the service layer` (layered), `use case calls the TransactionBoundary port (owned by the use-case ring)` (clean), `decorator on the input port, applied in the composition root` (hexagonal), `application service uses the UnitOfWork interface owned by the domain ring` (onion); `ContractSuite.labInfoDescribesTheVariantAndFollowsTheFailureSetting` asserts the text.
- A same-key duplicate that lost the race must answer a replay (or 422 `idempotency_key_reused`), never a 500.
- The audit must read one consistent state.
- Clean, hexagonal and onion run on `memory` and `jdbc`; the transaction mechanism must therefore have a memory implementation with the same all-or-nothing meaning.

### Non-functional requirements

- The placement must follow the architecture's own rule (what the style says an inner ring may know), so the four are comparable by what they cost, not by accident.
- Failure must be loud: a missing transaction must be caught by a test, ideally offline.
- No claim of a throughput or latency difference: all four use the same lock order and SQL shape.

### Constraints

- Isolation level is the PostgreSQL default (READ COMMITTED) with ordered row locks and no retry of serialization failures (item 10); the read-only audit is the exception (REPEATABLE READ) except in clean (item 19).
- All domain and application exceptions extend `RuntimeException`, so Spring's default rollback rule covers them.
- Same four-build structure and dependencies ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Declarative `@Transactional` on the service method (layered) | Yes | Least code, idiomatic Spring, boundary invisible in the body. Ties the business class to Spring and the JDBC transaction manager (no memory mode); a self-invocation silently has no transaction; the code that must start a NEW transaction after a rollback has to live in the caller. |
| B. A transaction port owned by the use-case ring, called by the interactor (clean: `TransactionBoundary.execute(Supplier)`) | Yes | The inner ring decides the scope (it can leave validation and presentation outside) and never imports a transaction API; fakes make the boundary countable. Cost: an interface plus two implementations; the use case now contains transaction code (a call), which a purist hexagon would avoid. |
| C. A decorator on the input port applied in the composition root (hexagonal: `TransactionalTransferUseCase` over `TransactionExecutor`) | Yes | The core contains no transaction word at all; any driving adapter gets the transaction for free; the decorator is trivially unit-tested. Cost: the scope is always the whole call (validation included), the placement lives in a wiring class that only a Spring test exercises, and the core cannot choose a smaller scope. |
| D. A unit of work interface owned by the domain ring, opened by the application service (onion: `UnitOfWork.inTransaction`) | Yes | Like B but the interface belongs to the innermost group of rings; the application service reads as orchestration. Cost: a technical concept in `core.repository`; same code as B in effect. |
| E. Transaction opened in the controller | Yes | Works; mixes HTTP and persistence, and a second caller must repeat it. Rejected everywhere. |
| F. AOP pointcut or `@Transactional` on an interface in the application ring, applied by Spring's proxy | Yes | Keeps business code annotation-light but still needs Spring annotations or advice on the core types (`org.springframework` in the ring), or a pointcut that nobody can read in the class. Rejected: it fails the framework-free rules of three variants. |
| G. The same placement in all four variants | Yes | Fairer on one axis, but then the lab would not show the architectural difference it is about. Rejected. |

Selection criteria, in order: (1) the placement is the idiomatic one of the architecture, (2) a missing transaction is caught by a test, (3) the same inner code runs over `memory` and `jdbc` where the style allows, (4) the race recovery has a natural home, (5) no framework type crosses a ring the rules protect.

## Decision

Options A, B, C and D, one per variant (E, F and G rejected). The four implementations with their real class names:

| | Layered (A) | Clean (B) | Hexagonal (C) | Onion (D) |
|---|---|---|---|---|
| Boundary declared in | `service.TransferService.transfer` (`@Transactional`) | `usecase.TransferMoneyInteractor.attempt` calls `usecase.TransactionBoundary.execute` | `bootstrap.UseCaseConfig.transferMoneyUseCase` wraps with `bootstrap.TransactionalTransferUseCase` | `application.TransferApplicationService.execute` calls `core.repository.UnitOfWork.inTransaction` |
| Interface owned by | none (Spring's `@Transactional` and the JDBC transaction manager) | use-case ring | composition root (`bootstrap.TransactionExecutor`, deliberately not a port of the core) | domain ring |
| Implementations | none for memory; Boot's JDBC manager through the proxy | `framework.config.SpringTransactionBoundary` (`TransactionTemplate`); `adapter.persistence.memory.MemoryTransactionBoundary` | `bootstrap.SpringTransactionExecutor`; `bootstrap.MemoryTransactionExecutor` | `infrastructure.config.SpringUnitOfWork`; `infrastructure.persistence.memory.MemoryUnitOfWork` |
| Scope | the whole method, validation included | the lookup/lock/apply step; key, amount and same-account checks run before it | the whole call, validation included | the stateful step (`applyOrReplay`); key, amount and same-account checks run before it |
| Boundary visible in the method body | no | yes | no (in another class) | yes |
| Idempotency-race recovery written in | `web.TransferController.executeWithRaceRecovery` (calls `TransferService.replayAfterRace` through the proxy, a NEW transaction) | `TransferMoneyInteractor.attempt` (runs `applyOnce` once more) | `TransactionalTransferUseCase.transfer` (runs the delegate once more) | `TransferApplicationService.execute` (`replayAfterRace` in a fresh unit) |
| Where the unexpected failure becomes 500 `transfer_failed` | `TransferController.guarded` | interactor catch, then `TransferPresenter.presentFailure` | `ApiExceptionHandler` (URI check on `POST /transfers`) | `TransferApplicationService.transfer` (`TransferFailedException`) |
| Audit isolation | `@Transactional(readOnly = true, isolation = REPEATABLE_READ)` on `AuditService.summary` | the same single `execute` (READ COMMITTED on jdbc, item 19) | `TransactionalAuditUseCase` with `inReadOnlyTransaction` (REPEATABLE READ) | `inReadOnlyTransaction` (REPEATABLE READ) |
| Memory mode | impossible by construction | yes | yes | yes |
| Predicted Compare `transactional_sites` (ESTIMATE, code lines that mention `@Transactional` or `TransactionTemplate`, imports excluded) | `8:` three files (`AccountService`, `AuditService`, `TransferService`) | `2:framework/config/SpringTransactionBoundary.java` | `4:bootstrap/SpringTransactionExecutor.java` | `4:infrastructure/config/SpringUnitOfWork.java` |

The "uses" count is a count of code lines, not of boundaries (layered has eight annotation lines but the transfer is ONE write boundary); read it together with the file list.

How rollback works in each mechanism:

- jdbc: Spring rolls back on any `RuntimeException` or `Error` leaving the boundary (the `@Transactional` interceptor for layered, `TransactionTemplate.execute` for the other three, which rethrows the SAME exception) and the row locks end with the transaction. `SpringTransactionExecutor` also sets a 10-second timeout on its write and read templates, which the other three do not; under heavy contention that is a configuration difference, not an architectural one, and S06-07 must not be read as proof of an architectural effect (UNVERIFIED).
- memory: `MemoryStore` (clean `inUnit`, hexagonal `atomically`, onion via `MemoryUnitOfWork`) takes one global `ReentrantLock`, snapshots ALL state, runs the work and on any `RuntimeException` or `Error` replaces the state by the snapshot before rethrowing; nested units are refused with an `IllegalStateException`.
- Sequence numbers: a PostgreSQL sequence is not transactional, so jdbc leaves a gap in transfer ids after a rollback while memory restores its counter (item 18); the contract suite never asserts the next id after a rollback.

Worked examples (the same injected failure, `AFTER_CREDIT`):

1. Layered: `TransferService.transfer` has written both balances, the transfer row and both ledger lines when `faultPoint.reach(AFTER_CREDIT)` throws `InjectedFailureException`; the `@Transactional` proxy rolls back; `TransferController.guarded` wraps it as `TransferFailedException`; the client sees 500 `transfer_failed`.
2. Clean: `LabFaultPoint` throws inside `applyOnce`; `SpringTransactionBoundary` (or `MemoryStore.inUnit`) undoes everything; `TransferMoneyInteractor.execute` catches the exception and calls `output.presentFailure(TRANSFER_FAILED)`; `TransferPresenter` logs the cause and answers 500.
3. Hexagonal: `LabFaultAdapter` throws inside `TransferMoneyService`; `SpringTransactionExecutor` undoes everything; the exception passes `TransactionalTransferUseCase` (it is not an `IdempotencyRaceException`, so no retry) and `ApiExceptionHandler` answers 500.
4. Onion: `LabFaultPoint` throws inside `applyOrReplay`; `SpringUnitOfWork` undoes everything; `TransferApplicationService.transfer` wraps it as `TransferFailedException`.
5. Forgetting the transaction. Remove `@Transactional` from `TransferService.transfer`: it still compiles and ArchUnit stays silent; the first failing test is `TransferServiceJdbcAdapterTest.transferServiceIsADeclarativeTransactionProxy` or `aFailureAfterTheDebitRollsEverythingBackAndTheSameKeyWorksAfterwards`, both skipped without PostgreSQL. Remove `transactions.execute` in the clean interactor: `TransferMoneyInteractorPlainTest.faultAfterDebitRollsEverythingBack` fails offline. Remove the decorator from `UseCaseConfig`: `TransactionalDecoratorPlainTest` still passes (it tests the decorator class, not the wiring), and the first failing test is the memory contract run (`ContractSuite.failureAfterDebitRollsEverythingBack` through `VariantContractTest`), which is also offline. Remove `inTransaction` in the onion service: `TransferApplicationServicePlainTest.oneTransferOpensExactlyOneReadWriteUnitOfWork` fails offline.

PREDICTED direction (criterion: how quickly a missing or misplaced transaction is noticed, and what an inner ring must import): clean and onion notice it in a plain unit test with a counting fake; hexagonal notices a missing decorator only through a Spring-context test (the wiring has no plain test); layered notices it only against a database. The direction would be wrong if the layered variant gained a memory-backed transaction manager or the hexagonal composition root gained a plain wiring test.

## Rejected alternatives and reasons

- E (controller): right only for a script with one entry point.
- F (pointcut or annotation on the core): right when Spring in the core is acceptable and the team wants no explicit boundary; it is option A with extra indirection.
- G (one placement everywhere): right for a product, wrong for a comparison.
- Within B and D, a single method pair instead of two (`execute` only): clean did that and paid with the audit isolation (item 19); hexagonal and onion have a separate read-only method, named differently from the write method on purpose so two lambda overloads are not ambiguous.

## Consequences

### Positive

- Each style shows its idiomatic cost: layered the shortest code, clean and onion explicit scope, hexagonal a core without any transaction word.
- Failure-injection is the same everywhere (`FaultPoint` seam, [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md)), so differences in the outcome of the same scenario are differences of placement.
- The memory implementation gives the three ring variants an offline rollback proof (`MemoryRollbackAdapterTest` 10 tests, hexagonal `MemoryAdapterTest.aFailureAfterTheDebitRollsBackBalancesTransferLedgerAndKey`, onion `MemoryUnitOfWorkAdapterTest.anExceptionRestoresAccountsTransfersLedgerAndSequence`).

### Negative

- Four ways to do one thing: a reader moving between variants must learn four boundaries and four places for the race retry.
- Layered: the boundary is invisible, memory mode is impossible, and the retry sits in the web layer ([ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md)).
- Clean and onion: a transaction-shaped call in the inner ring (`TransactionBoundary`, `UnitOfWork`), plus `lockForUpdate` and `lockForTransfer` that speak of held locks.
- Hexagonal: the whole call is the scope, a rejected request still opens a transaction (ASSUMPTION about cost, not measured), and `IdempotencyRaceException` lives in `port.out` so that `bootstrap` can catch it.
- Clean: the audit can flicker under a concurrent commit on jdbc (item 19).
- Parity differences the contract does not test (item 20): with a failure armed, a replay returns before the injection point (the replay lookup precedes the fault points); unexpected errors on `POST /transfers` are mapped at four different places.

## Risks and failure modes

- A new entry point calls a repository or gateway outside any boundary: layered would run statements in autocommit mode with locks that end with each statement; the memory stores refuse a write outside a unit (hexagonal `MemoryStore.requireUnitOfWork`), the jdbc adapters do not.
- A nested boundary: a use case that calls another transactional use case joins the outer transaction under Spring (default propagation) but is refused by the memory stores with `nested units of work are not supported`; a case that works on jdbc could fail on memory.
- The race retry runs the whole step twice: a future non-idempotent step would repeat (`aSecondRaceIsNotRetriedAgain` pins the limit in hexagonal).
- Rollback of the audit and read paths is not exercised against a real concurrent commit in any plain test (item 19); `ContractSuite.auditSummaryStaysBalancedAfterSeveralTransfers` is sequential, and the audit-under-load tests exist only for memory (`theAuditSeesOnlyStatesBetweenTransfersWhileTransfersRun`, `anAuditRunningDuringTransfersAlwaysSeesBalancedBooks`, `MemoryLockAdapterTest`).
- Spring 7 and Boot 4 transaction defaults (timeout and read-only behaviour on `TransactionTemplate`) are UNVERIFIED (C-01, verify on the Mac).

## Operational burden

None at run time beyond the connection held for the duration of a transfer (jdbc) or the global lock (memory). To see the placement of a running variant: `GET /lab/info` (lab mode) shows `transactionPlacement`; `bash scripts/compare.sh` lists `transactional_sites` per variant (scenario S06-10).

## Reversibility

HIGH for each variant individually: switching clean to a decorator, or layered to a programmatic template, is a local change in one or two classes; the contract suite proves the observable behaviour is unchanged. Changing the lab to a single placement removes the comparison.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run):
  - shared `ContractSuite` (run in each variant): `failureAfterDebitRollsEverythingBack`, `failureAfterCreditRollsEverythingBack`, `armedFailureDoesNotMaskValidationErrors`, `labInfoDescribesTheVariantAndFollowsTheFailureSetting`, `replayAnswers200WithTheStoredBodyAndMovesNoMoney`, `auditSummaryStaysBalancedAfterSeveralTransfers`, `twentyParallelOppositeTransfersKeepTheTotalAndBalance`;
  - layered (database, skipped without `PB_DB_PASSWORD`): `TransferServiceJdbcAdapterTest.transferServiceIsADeclarativeTransactionProxy`, `aFailureAfterTheDebitRollsEverythingBackAndTheSameKeyWorksAfterwards`, `aFailureAfterTheCreditRollsEverythingBackIncludingTheTransferRowAndTheLedger`, `validationErrorsStillWinOverAnArmedFailure`, `replayAfterRaceReturnsTheWinnersTransferAndRefusesAnotherRequest`;
  - clean: `TransferMoneyInteractorPlainTest.faultAfterDebitRollsEverythingBack`, `faultAfterCreditRollsEverythingBackIncludingTheLedger`, `validationFailuresDoNotEvenStartAUnitOfWork`, `duplicateKeyRaceIsAnsweredAsAReplayNotAnError`, `unexpectedStorageErrorBecomesTransferFailedAfterRollback`; `MemoryRollbackAdapterTest` (`failedUnitRestoresTheAccountsAndRethrowsTheSameException`, `failedUnitGivesTheSequenceNumberBack`, `nestedUnitOfWorkIsRejectedAndTheOuterOneRollsBack`); `JdbcAdapterTest.failureAfterDebitIsRolledBackByTheDatabase`;
  - hexagonal: `TransactionalDecoratorPlainTest` (`theDelegateRunsInsideExactlyOneWriteTransaction`, `aDelegateFailureIsRethrownAndNotRetried`, `anIdempotencyRaceIsRetriedOnceInANewTransaction`, `aSecondRaceIsNotRetriedAgain`, `theAuditRunsInsideOneReadOnlyTransaction`); `TransferMoneyServicePlainTest.failureAfterDebitPropagatesAfterTheDebitWasApplied`; `MemoryAdapterTest.writesOutsideAUnitOfWorkAreRefused`, `nestedUnitsOfWorkAreRefused`; `JdbcAdapterTest.aFailureAfterTheDebitIsRolledBackByTheRealTransaction`;
  - onion: `TransferApplicationServicePlainTest.oneTransferOpensExactlyOneReadWriteUnitOfWork`, `failureAfterDebitRollsBackEverythingAndTheRetrySucceeds`, `anyUnexpectedFailureBecomesTransferFailedWithItsCause`, `loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay`; `MemoryUnitOfWorkAdapterTest` (`theLockIsReleasedAfterAFailure`, `aReadOnlyUnitOfWorkHoldsTheLockAndReleasesIt`); `JdbcAdapterTest.failureAfterCreditIsRolledBackByTheDatabase`.
- Scenarios: S06-02 (rollback on both failure points on all four), S06-05 (real PostgreSQL rollback, restart keeps data), S06-07 (20 parallel opposite transfers), S06-10 (placement report: `/lab/info` text and `transactional_sites` per variant).
- Checks: C-07 (memory snapshot rollback and real PostgreSQL rollback), C-12 (concurrency), C-13, C-17. All pending; the placement texts are asserted by the contract suite once it runs.

## Migration trigger

Reconsider if: a use case needs two transactions or an outbox (decide the boundary per step, and then the placement choice per style matters more); a read replica or a different isolation level is introduced (give every variant a read-only boundary and retry serialization failures, item 10); a second transactional cross-cutting concern appears (a decorator chain for hexagonal, an interceptor for layered); one variant is chosen for production (keep its placement, delete the other three, keep the contract suite); a throughput measurement ever shows a difference (first check the timeout and isolation settings that differ, only then the architecture).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (layered, clean, hexagonal, onion; Decorator), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 protecting an invariant under concurrent writers, D-05 isolation level, D-13 in-process structure)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [layered TransferService](../../variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java), [clean TransferMoneyInteractor](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java), [clean TransactionBoundary](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/TransactionBoundary.java), [hexagonal TransactionalTransferUseCase](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalTransferUseCase.java), [hexagonal UseCaseConfig](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/UseCaseConfig.java), [onion TransferApplicationService](../../variants/onion/src/main/java/com/senior/pocketbank/application/TransferApplicationService.java), [onion UnitOfWork](../../variants/onion/src/main/java/com/senior/pocketbank/core/repository/UnitOfWork.java)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
