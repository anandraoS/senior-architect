# ADR-004: The clean architecture variant: entities, use cases with input and output boundaries, gateways, a framework ring

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The clean tests named below (161 declared own tests, reviewers' recount) are PREDICTED to pass, not run; the ArchUnit 1.4.1 API names are UNVERIFIED (C-02). Limits: 17 section 8 items 1, 7, 16, 19 and 20 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

## Context

### Business context

The business rules of a transfer (amount range, distinct accounts, funds, idempotent replay, ledger lines) should survive a change of web framework, of database and of delivery mechanism. Clean architecture (concentric circles) puts the enterprise rules in the middle, the application rules around them, adapters around those and the framework outermost, with one rule: source-code dependencies point inward only. The lab builds that style from the same contract as the other three and measures what it costs.

### Functional requirements

- The shared contract (48 declared tests) passes on `memory` (default) and on `jdbc`, with the same use-case classes in both modes.
- The inner two rings (`entity`, `usecase`) compile and test without Spring, JDBC, Jakarta or HTTP types.
- The use case, not the framework, decides what is atomic.
- `/lab/info` reports `variant` `clean` and `transactionPlacement` exactly `use case calls the TransactionBoundary port (owned by the use-case ring)`.

### Non-functional requirements

- The dependency rule is executable: ArchUnit rules R1 to R6 pass on production classes and each fails on a deliberately violating probe ([ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md)).
- Interactors are tested in milliseconds with hand-written fakes.
- Swapping `pocketbank.persistence` changes only the composition root and the adapters (C-15).

### Constraints

- No Mockito, no Spring Data, no JPA. Fakes are hand-written (`FakeBank`, `RecordingTransferOutput`, `ScriptedFaultPoint`).
- Four independent builds with identical dependencies, so the compiler does not stop an illegal import ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Four rings, input boundary `TransferMoney`, output boundary `TransferOutputBoundary` implemented by a web presenter, gateways and `TransactionBoundary` owned by the use-case ring, composition root in `framework` (chosen) | Yes | The textbook shape. Inner rings are framework-free and testable with fakes; the transaction scope is decided by the interactor and implemented outside. Cost: the most files and mapping of the four. |
| B. Same rings, but `TransferResponse execute(TransferRequest)` returns the result and failures are exceptions (the brief's first sketch) | Yes | Less ceremony, no per-request presenter, easier to call from a test. The usual pragmatic form. Not chosen because the output boundary is the part of clean architecture that distinguishes it from a service with a return value; recorded as a deviation from the brief (item 16). |
| C. Interactors annotated `@Service` and `@Transactional` | Yes | Saves the composition root. Puts Spring in the use-case ring, which violates rules R2 and R6 and ends the claim of a framework-free centre. Rejected. |
| D. Entities as active records that load and save themselves | Yes | Fewer gateway interfaces; entities depend on storage. Rejected: it inverts the rule the style exists for. |
| E. One gateway interface per aggregate instead of four (`AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`) | Yes | Fewer interfaces, a fatter fake. Interface segregation preferred here: each interactor receives only what it needs. |

Selection criteria, in order: (1) inner rings free of framework and storage types, (2) the use case owns the decision about the transaction scope, (3) fakes can replace every outer collaborator, (4) the rule is checked by a test, (5) the same code runs over `memory` and `jdbc`.

## Decision

Option A. Package map (`variants/clean`, root `com.senior.pocketbank`, port 20602):

| Ring | Package | Classes (real names) |
|---|---|---|
| 1 entities | `entity` | `Account`, `TransferRecord`, `LedgerEntry`, `Direction`, `Identifiers`, `RequestFingerprint`, `TransferRules`, `Fixture`, `DomainException` and `AccountNotFoundException`, `IdempotencyKeyReusedException`, `InsufficientFundsException`, `InvalidAccountIdException`, `InvalidAmountException`, `InvalidIdempotencyKeyException`, `SameAccountException`, `TransferNotFoundException` |
| 2 use cases | `usecase` | input boundary `TransferMoney`, interactor `TransferMoneyInteractor`, `GetAccounts`, `GetAccount`, `GetLedger`, `GetTransfer`, `GetAuditSummary`; output boundary `TransferOutputBoundary` (`presentSuccess`, `presentReplay`, `presentFailure`); models `TransferRequest`, `TransferResponse`, `TransferFailure`, `FailureKind`, `AccountResponse`, `LedgerResponse`, `AuditResponse`; ports `AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`, `TransactionBoundary` (`<T> T execute(Supplier<T> work)`), `FaultPoint`, `FailurePoint`; `DuplicateIdempotencyKeyException` |
| 3 interface adapters | `adapter.web` | controllers, `TransferPresenter implements TransferOutputBoundary`, `ApiError`, `ApiErrors`, `ApiExceptionHandler`, `RequestBodies`, `Views`, `WebJson`, `WebReply` |
| 3 interface adapters | `adapter.persistence.jdbc` | `JdbcAccountGateway`, `JdbcTransferGateway`, `JdbcLedgerGateway`, `JdbcFixtureGateway`, `SchemaInitializer` |
| 3 interface adapters | `adapter.persistence.memory` | `MemoryStore`, `MemoryState`, `MemoryAccountGateway`, `MemoryTransferGateway`, `MemoryLedgerGateway`, `MemoryFixtureGateway`, `MemoryTransactionBoundary` |
| 4 frameworks and drivers | `framework.config` | `WiringConfig` (composition root, nested `MemoryPersistence` and `JdbcPersistence` configurations chosen by `@ConditionalOnProperty`), `SpringTransactionBoundary` (`TransactionTemplate`), `LabFaultPoint`, `LabController`, `StartupChecks`, `PocketBankProperties`, `InjectedFailureException` |

How the pieces work together:

- `TransferMoneyInteractor.execute(TransferRequest, TransferOutputBoundary)` returns `void` and delivers exactly one of three outcomes to the output boundary the controller passes per call. `adapter.web.TransferController` creates a fresh `TransferPresenter`, calls the use case, and turns `presenter.reply()` into the HTTP answer. This differs from the brief's sketch `TransferResponse execute(TransferRequest)` (17 section 8 item 16); the interface Javadoc says why: the presenter is a per-request object that collects the HTTP reply.
- Order inside the interactor: key format, amount range, distinct accounts (all before any unit of work), then `transactions.execute(() -> applyOnce(request))`: lock both accounts (`AccountGateway.lockForUpdate`, ascending id inside the adapter), idempotency lookup, existence, funds (`TransferRules.plan`), `accounts.save`, `faults.reach(AFTER_DEBIT)`, second save, transfer row and two ledger lines, `faults.reach(AFTER_CREDIT)`. A `DuplicateIdempotencyKeyException` from a gateway makes the interactor run the unit once more, which then finds the stored transfer.
- Failure handling: any `RuntimeException` from the unit is classified by `FailureKind.of` (a domain exception gets its own kind, everything else is `TRANSFER_FAILED`) and presented AFTER the boundary has rolled back; the presenter logs the cause and answers a body without it.
- Transaction placement: the interactor decides the scope, `TransactionBoundary` implements the mechanism: `framework.config.SpringTransactionBoundary` over `TransactionTemplate` for `jdbc`, `adapter.persistence.memory.MemoryTransactionBoundary` over `MemoryStore.inUnit` (global lock, snapshot, restore) for `memory`. `GetAuditSummary` uses the same boundary, so the audit reads inside one unit at the database default READ COMMITTED on jdbc (item 19: a transfer committing mid-read could make `balanced` flicker; hexagonal and onion use a read-only REPEATABLE READ unit).
- The nine rule factories R1, R2, R3, R4a to R4d, R5 and R6 (`ArchitectureRules`, checked by `ArchitectureTest`, 10 tests: nine rules plus one guard test) and the probes that prove each can fail (`ArchitectureViolationProbeTest`, 15 tests):

| Rule | What it says | Probe classes (test-only) |
|---|---|---|
| R1 `entityDependsOnlyOnJava` | `entity` depends only on `entity` and `java..` | `entity.probe.usecasedep.EntityDependsOnUsecaseProbe`, `entity.probe.jakartause.EntityUsesJakartaProbe` |
| R2 `usecaseDependsOnlyOnEntityAndJava` | `usecase` depends only on `usecase`, `entity`, `java..` | `usecase.probe.adapterdep.UsecaseDependsOnAdapterProbe`, `usecase.probe.springuse.UsecaseUsesSpringProbe` |
| R3 `adaptersDependInwardOrOnLibraries` | `adapter..` depends on `adapter`, `usecase`, `entity`, `java`, `javax`, `jakarta`, `org.springframework`, `org.slf4j`, `tools.jackson`, `com.fasterxml.jackson` only | `adapter.web.probe.applicationdep.WebDependsOnApplicationProbe` (names the root application class) |
| R4a to R4d | `adapter.web` and `adapter.persistence` do not depend on each other; `jdbc` and `memory` do not depend on each other | `WebDependsOnPersistenceProbe`, `PersistenceDependsOnWebProbe`, `JdbcDependsOnMemoryProbe`, `MemoryDependsOnJdbcProbe` |
| R5 `frameworkIsReferencedOnlyFromFrameworkAndRoot` | nothing outside `framework` and the root class depends on `framework` | `adapter.web.probe.frameworkdep.WebUsesFrameworkProbe` |
| R6 `innerRingsHaveNoFrameworkImports` | no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in `entity` and `usecase` | `usecase.probe.springuse.UsecaseUsesSpringProbe`, `usecase.probe.sqluse.UsecaseUsesJavaSqlProbe`, `entity.probe.jakartause.EntityUsesJakartaProbe` |

  The guard `r2AcceptsTheJavaSqlProbeBecauseOnlyR6CatchesIt` documents that rules R2 and R6 are complementary: R2 allows `java..`, so only R6 catches `java.sql`.

Worked examples:

1. A second delivery mechanism. A command-line or queue adapter implements `TransferOutputBoundary` and calls `TransferMoney.execute`; `entity` and `usecase` are untouched, and R3 and R4a keep it from reaching the persistence adapters.
2. Rollback after the debit. With `AFTER_DEBIT` armed, `LabFaultPoint.reach` throws inside `applyOnce` after the first `accounts.save`; `TransactionBoundary` undoes it (a database rollback, or `MemoryStore` restoring the snapshot including the sequence); the interactor then calls `output.presentFailure(TRANSFER_FAILED)`; the presenter answers 500 `transfer_failed` with no cause in the body (`TransferMoneyInteractorPlainTest.faultAfterDebitRollsEverythingBack`, `TransferPresenterPlainTest.transferFailedNeverRevealsTheCause`).
3. A violation. A developer adds `@Service` to `TransferMoneyInteractor` to avoid the wiring class: R2 (`usecase` may not depend on `org.springframework`) and R6 both fail with the offending class named; the build fails.

## Rejected alternatives and reasons

- B (return value): right for most teams; choose it when the boundary has one caller and no alternative presentation. Rejected here to show the output boundary.
- C and D: they remove the framework-free centre or the inward direction; right only for a throw-away prototype.
- E (one fat gateway): right when one adapter always implements all of it and fakes are cheap; here interface segregation keeps each fake small.

## Consequences

### Positive

- The two inner rings run with plain JUnit and no Spring: predicted `inner_spring_imports` 0, `inner_jdbc_imports` 0, `inner_files` 40 (recount) in the Compare tool, and 100 of the 161 declared own tests are `*PlainTest` classes.
- The rollback logic (what must be undone, what happens after) is tested without a database: `MemoryRollbackAdapterTest` (10 tests) for the memory unit and `TransferMoneyInteractorPlainTest` (29 tests) with `FakeBank`.
- Persistence is a property: `WiringConfig.MemoryPersistence` or `JdbcPersistence`, no change in `entity` or `usecase` (C-15).
- Transaction mechanisms appear in two files only (`SpringTransactionBoundary`, `MemoryTransactionBoundary`); predicted Compare `transactional_sites` `2:framework/config/SpringTransactionBoundary.java` (two code lines that mention `TransactionTemplate`).

### Negative

- The most ceremony: 40 inner files for a transfer, mirrored request, response and view types, four thin read use cases (`GetAccounts`, `GetAccount`, `GetLedger`, `GetTransfer`) that mostly forward to a gateway, and an interface per collaborator. At this size the extra layers cost more than they give (item 1).
- The boundary signature deviates from the brief (item 16) and a per-request presenter makes the controller flow less obvious than a return value.
- `AccountGateway.lockForUpdate` puts the idea of a pessimistic lock into the use-case ring's vocabulary: the "inner" ring knows that a unit holds locks until it ends, although it knows nothing about SQL.
- The audit is not isolated from a concurrent commit on jdbc (item 19) because `TransactionBoundary` has only one method.
- Parity gap the contract does not test: unexpected errors on `POST /transfers` are mapped in the presenter here and by a URI check or in the controller elsewhere (item 20); the status and code are the same.

## Risks and failure modes

- A probe test only asserts that the rule throws an `AssertionError` (`ArchitectureViolationProbeTest.assertRuleFails` does not check that the message names the probe, unlike the layered, hexagonal and onion probe tests), so a mistyped probe package that imports nothing would make a rule seem to fail for the wrong reason. ArchUnit's behaviour on an empty selection is UNVERIFIED (C-02, item 17). The guard `probesAreTestOnlyAndAbsentFromTheProductionImport` covers the production side only.
- ArchUnit checks static class-file dependencies, so reflection, Spring wiring by name and SQL text are invisible to it (item 7).
- A new `adapter` sub-package that is not listed in R4 can depend on a sibling without a rule noticing; the rules enumerate packages, they do not default to deny.
- Boundary misuse: calling `TransactionBoundary.execute` nested throws `IllegalStateException` in the memory implementation (`MemoryStore.inUnit` refuses nesting), while the Spring template would join; a nested call that works on jdbc could fail on memory (not tested through HTTP).

## Operational burden

None at run time beyond the other variants: one JVM on 127.0.0.1:20602, `memory` by default, `jdbc` (schema `pb_clean`) on demand. The memory snapshot costs O(state) per transfer (item 2); no throughput difference between variants is claimed.

## Reversibility

MEDIUM. Dropping the output boundary for a return value (option B) is a local change in `TransferMoney`, the interactor, the presenter and the controller. Collapsing the rings into a layered service is possible but loses the ArchUnit-enforced inner rings and the framework-free tests.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run), clean recount 161 = 100 in `*PlainTest` classes + `ArchitectureTest` 10 + `ArchitectureViolationProbeTest` 15 + memory adapter tests 23 + `SchemaScriptAdapterTest` 7 + `JdbcAdapterTest` 6:
  - plain: `TransferMoneyInteractorPlainTest` (29, for example `replayWinsOverInsufficientFundsOfTheLaterState`, `checksRunInTheContractOrder`, `validationFailuresDoNotEvenStartAUnitOfWork`, `duplicateKeyRaceIsAnsweredAsAReplayNotAnError`, `retryOfTheSameKeyAfterTheRollbackSucceedsAndNumbersFromOne`), `QueryInteractorsPlainTest` (15), `TransferPresenterPlainTest` (8), `TransferRulesPlainTest` (10), `AccountPlainTest` (9), `RequestFingerprintPlainTest` (4), `FailureKindPlainTest` (2), `StartupChecksPlainTest` (7), `RequestBodiesPlainTest` (16);
  - adapter (memory, no Spring): `MemoryRollbackAdapterTest`, `MemoryLockAdapterTest`, `MemoryOrderingAdapterTest`; schema: `SchemaScriptAdapterTest`; database (skipped without `PB_DB_PASSWORD`): `JdbcAdapterTest.failureAfterDebitIsRolledBackByTheDatabase`, `failureAfterCreditIsRolledBackByTheDatabaseIncludingTheLedgerRows`;
  - architecture: the ten `ArchitectureTest` methods (`entityDependsOnlyOnJava` to `innerRingsHaveNoFrameworkImports`) and the fifteen probe methods (`r1FailsForAnEntityThatDependsOnAUseCase`, `r2FailsForAUseCaseThatUsesSpring`, `r6FailsForJavaSqlInTheUseCaseRing` and the rest);
  - shared contract: `VariantContractTest` on `memory`.
- Scenarios: S06-01, S06-02, S06-03, S06-04, S06-05 (jdbc), S06-06 (swap), S06-07, S06-08 (architecture rules and probes), S06-09 (`inner_spring_imports` 0 and plain tests), S06-10 (placement text and `transactional_sites`), S06-11, S06-12.
- Checks: C-05, C-07, C-11, C-13, C-14, C-15, C-17, C-20. All pending.

## Migration trigger

Reconsider if: the output boundary is used by only one caller for a year (collapse to option B); the read use cases stay pure forwards (give the controller a thin query port instead); a read model needs a different isolation level (add a read-only method to `TransactionBoundary`, as hexagonal and onion have); the ring rules start to be bypassed (split the rings into Maven modules so the compiler refuses the import, [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (clean architecture), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [TransferMoney](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoney.java), [TransferMoneyInteractor](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/TransferMoneyInteractor.java), [TransactionBoundary](../../variants/clean/src/main/java/com/senior/pocketbank/usecase/TransactionBoundary.java), [TransferPresenter](../../variants/clean/src/main/java/com/senior/pocketbank/adapter/web/TransferPresenter.java), [WiringConfig](../../variants/clean/src/main/java/com/senior/pocketbank/framework/config/WiringConfig.java), [ArchitectureRules](../../variants/clean/src/test/java/com/senior/pocketbank/ArchitectureRules.java)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 16](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
