# ADR-005: The hexagonal variant: input and output ports, adapters on both sides, the transaction as a decorator in the composition root

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The hexagonal tests named below (132 declared own tests, recounted from the files; the earlier review summary's 122 was an arithmetic slip, see ADR-001 Evidence) are PREDICTED to pass, not run; the ArchUnit 1.4.1 API names are UNVERIFIED (C-02). Limits: 17 section 8 items 1, 2, 7, 10 and 20 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-006](ADR-006-onion-variant.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-011](ADR-011-fault-point-seam-for-failure-injection.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

## Context

### Business context

The transfer rules are the asset; the web framework, the database and the failure-injection lab are things that attach to them. Hexagonal architecture (ports and adapters) says: the application core declares what it offers (input ports) and what it needs (output ports); adapters on the driving side call the first, adapters on the driven side implement the second; the core never names an adapter. The lab builds that style from the shared contract and uses it to show a third way of placing the transaction: outside the core, as a decorator applied where the objects are assembled.

### Functional requirements

- The shared contract (48 declared tests) passes on `memory` (default) and on `jdbc` with the same `application` and `domain` classes.
- Atomicity of a transfer without any transaction word in `domain` or `application`.
- `/lab/info` reports `variant` `hexagonal` and `transactionPlacement` exactly `decorator on the input port, applied in the composition root`.
- A concurrent same-key duplicate is a replay, not `insufficient_funds`: the service re-checks the idempotency key after taking the account locks.

### Non-functional requirements

- The core (`domain` plus `application`) is tested with plain JUnit and in-memory port fakes (`FakePorts`), no Spring.
- Driving adapters see only input ports; driven adapters see only output ports and the domain.
- The persistence adapter is chosen by property; the decorator must match the adapter (a JDBC transaction manager for JDBC, the store's lock and snapshot for memory).

### Constraints

- Same four-build structure and identical dependencies as the other variants ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)); the compiler does not enforce the hexagon, ArchUnit does.
- No transaction port in the core (`application.port.out` has none): the brief fixes the placement.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Input ports (`port.in`), output ports (`port.out`), plain application services, driven adapters per technology, the transaction as a decorator on the input port applied in `bootstrap` (chosen) | Yes | The core stays free of any transaction concept; adapters are swappable; the decorator is testable with a counting executor. Cost: a second kind of seam (the `TransactionExecutor` is not a port) and a decorator per transactional use case. |
| B. Same hexagon with a `TransactionPort` in `port.out` called by the service | Yes | Simple and explicit; it is what the clean and onion variants do with `TransactionBoundary` and `UnitOfWork`. Rejected here so that the lab shows three different placements ([ADR-007](ADR-007-transaction-placement-per-variant.md)). |
| C. `@Transactional` on `TransferMoneyService` | Yes | Least code. Puts Spring in the application ring and violates rule R3; ties rollback to a Spring transaction manager, which is the layered limitation again. Rejected. |
| D. Controllers call `application.service` classes directly, no input ports | Yes | Fewer interfaces. There would be nothing to decorate and the adapters would depend on service classes (rule R4 forbids it). Rejected. |
| E. One `AccountRepository` port instead of `LoadAccountsPort` and `SaveAccountsPort` | Yes | Fewer interfaces. The query services never need to save, so the split keeps their fakes read-only (interface segregation); the same adapter class implements both. |

Selection criteria, in order: (1) no framework or transaction vocabulary in `domain` and `application`, (2) a driving adapter cannot reach anything but an input port, (3) adapters of different technologies do not know each other, (4) the placement of the transaction is different from the other three variants and visible, (5) one set of core classes over `memory` and `jdbc`.

## Decision

Option A. Package map (`variants/hexagonal`, root `com.senior.pocketbank`, port 20603):

| Package | Classes (real names) | Role |
|---|---|---|
| `domain` | `Account`, `Transfer`, `LedgerEntry`, `TransferPolicy` (static rules: key, amount, distinct accounts, funds, debit, credit, request hash), `Fixture`, sealed `DomainException` with nested `InvalidAmount`, `SameAccount`, `AccountNotFound`, `InsufficientFunds`, `IdempotencyKeyReused` and others, `InjectedFailureException` | the model and its rules |
| `application.port.in` | `TransferMoneyUseCase` (with records `Command` and `Result`), `QueryAccountsUseCase`, `QueryTransferUseCase`, `AuditUseCase`, `TransferView` | driving side |
| `application.port.out` | `LoadAccountsPort` (`loadPairForUpdate` locks in ascending id order), `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`, `FaultPort`, `FixturePort`, `FailurePoint`, `IdempotencyRaceException`; no transaction port | driven side |
| `application.service` | `TransferMoneyService`, `QueryAccountsService`, `QueryTransferService`, `AuditService`, `Views`; plain classes, no annotation | use-case logic |
| `adapter.in.web` | `TransferController`, `AccountController`, `AuditController`, `ApiExceptionHandler`, `ApiError`, `ApiException`, `JsonResponses`, `StrictJsonMapper`, `TransferRequestParser` | driving adapter |
| `adapter.out.persistence.jdbc` | `JdbcAccountAdapter` (implements `LoadAccountsPort` and `SaveAccountsPort`), `JdbcTransferStoreAdapter`, `JdbcLedgerAdapter`, `JdbcFixtureAdapter`, `SchemaInitializer` | driven adapter, PostgreSQL |
| `adapter.out.persistence.memory` | `MemoryAccountAdapter`, `MemoryTransferStoreAdapter`, `MemoryLedgerAdapter`, `MemoryFixtureAdapter`, `MemoryStore`, `MemoryState` | driven adapter, in process |
| `adapter.out.fault` | `LabFaultAdapter implements FaultPort` | driven adapter, failure injection |
| `bootstrap` | `UseCaseConfig`, `PersistenceConfig`, `TransactionalTransferUseCase`, `TransactionalAuditUseCase`, `TransactionExecutor`, `SpringTransactionExecutor`, `MemoryTransactionExecutor`, `StartupChecks`, `LabController`, `LabDisabledController`, `PocketBankProperties`, `WebConfig` | composition root and lab driving adapter |

- Transaction placement: `UseCaseConfig.transferMoneyUseCase` builds `new TransferMoneyService(...)` and returns `new TransactionalTransferUseCase(plain, executor)`; the audit gets `TransactionalAuditUseCase` (read-only, `inReadOnlyTransaction`). `TransactionalTransferUseCase.transfer` runs `executor.inTransaction(() -> delegate.transfer(command))` and, when a driven adapter reports `IdempotencyRaceException` (the failed transaction has already been rolled back by the executor), runs the use case ONCE more in a new transaction, which finds the winner and answers a replay or a key reuse; a second race propagates. `PersistenceConfig` selects both the adapters and the matching `TransactionExecutor`: `JdbcPersistence` (`@ConditionalOnProperty(jdbc)`, `SpringTransactionExecutor` over `TransactionTemplate`, write timeout 10 s, read-only REPEATABLE READ) or `MemoryPersistence` (every value except `jdbc`, so an unknown value still reaches `StartupChecks` for its message; `MemoryTransactionExecutor` over `MemoryStore.atomically` and `consistently`).
- Order inside `TransferMoneyService.transfer`: key present then valid, amount range, distinct accounts (the policy), idempotency lookup, `loadPairForUpdate`, a SECOND idempotency lookup under the locks, source then target existence, funds, `transfers.saveTransfer` FIRST (a concurrent duplicate key fails before any balance is touched), debit save, `faults.reach(AFTER_DEBIT)`, credit save, two ledger lines, `faults.reach(AFTER_CREDIT)`.
- Eleven rule factories (`ArchitectureRules`, `ArchitectureTest` 11 tests) and fifteen probe tests (`ArchitectureViolationProbeTest`; each asserts that the report names the probe class, except the cycle probe, which only asserts that the rule fails):

| Rule | What it says | Probe classes (test-only) |
|---|---|---|
| R1 `domainDependsOnlyOnJava` | `domain` depends only on `java..` and itself | `domain.probe.DomainUsesApplication` |
| R2 `applicationDependsOnlyOnDomainAndJava` | `application` depends on `domain`, itself and `java..` | `application.probe.ApplicationUsesAdapter` |
| R3 `coreHasNoFrameworkJakartaOrSqlImports` | no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in `domain` and `application` | `domain.probe.DomainUsesSql`, `application.probe.ApplicationUsesSpring` |
| R4 `inputAdaptersUseOnlyInputPorts` | `adapter.in` never depends on `port.out`, `application.service`, `adapter.out`, `bootstrap` | `WebUsesOutputPort`, `WebUsesService`, `WebUsesPersistenceAdapter`, `WebUsesBootstrap` |
| R5 `outputAdaptersDependOnlyOnOutputPortsAndDomain` | `adapter.out` depends only on `port.out`, `domain`, `java`, `javax`, `org.springframework`, itself | `JdbcUsesService` |
| R6a, R6b | `persistence.jdbc` and `persistence.memory` do not depend on each other | `JdbcUsesMemory`, `MemoryUsesJdbc` |
| R7 `faultAdapterIsIndependent` | `adapter.out.fault` depends on no persistence adapter, no driving adapter, not on `bootstrap` | `FaultUsesPersistence` |
| R8 `persistenceAdaptersDoNotUseOtherAdapters` | `adapter.out.persistence` depends on no fault adapter, no driving adapter, not on `bootstrap` | `PersistenceUsesFault` |
| R9 `onlyBootstrapDependsOnBootstrap` | nothing outside `bootstrap` and the root class depends on `bootstrap` | `FaultUsesBootstrap` (`WebUsesBootstrap` serves R4) |
| R10 `noCyclesBetweenTopLevelPackages` | `domain`, `application`, `adapter`, `bootstrap` form no cycle | `domain.probe.CycleDomainSide` with `application.probe.CycleApplicationSide` |

Worked examples:

1. A second driving adapter (a batch importer). It calls the bean of type `TransferMoneyUseCase`, which is the DECORATED port, so it gets the transaction and the one-time race retry without knowing either; R4 forbids it from reaching `TransferMoneyService`, a `*Port` or an adapter.
2. Swap persistence. `pocketbank.persistence=jdbc` activates `PersistenceConfig.JdbcPersistence` (and `SchemaInitializer`, `@DependsOn("startupChecks")`); `application` and `domain` do not change a line (C-15). `TransactionalDecoratorPlainTest.theDelegateRunsInsideExactlyOneWriteTransaction` proves the decorator with a counting executor and no database.
3. A violation. A controller imports `TransferMoneyService` "to skip the interface": R4 fails and names the class (the probe `WebUsesService` proves the rule reports exactly that).

## Rejected alternatives and reasons

- B (transaction port in the core): right when the core must decide the transaction scope for part of a use case (clean and onion do exactly that); rejected here to show the decorator.
- C (annotation): right only when Spring in the core is acceptable.
- D (no input ports): right for a core with one caller and no decorators.
- E (one repository port): right when a single adapter implements everything and fakes are cheap.

## Consequences

### Positive

- The core has no transaction code and no framework import: predicted Compare `inner_spring_imports` 0, `inner_jdbc_imports` 0, `inner_files` 25 (recount), and predicted `transactional_sites` `4:bootstrap/SpringTransactionExecutor.java` (four code lines that mention `TransactionTemplate`).
- `TransferMoneyService` is tested in milliseconds with `FakePorts`: 15 tests in `TransferMoneyServicePlainTest`, including `sameKeyRaceWithADrainedBalanceIsAReplayNotInsufficientFunds` and `stepsRunInTheDocumentedOrder`.
- The decorator is tested separately (8 tests in `TransactionalDecoratorPlainTest`: one transaction per call, a failure is rethrown and not retried, a race is retried once, a second race is not).
- Any adapter that follows R4 gets the transaction for free; a new driven adapter needs only an executor that fits it.

### Negative

- The most seams to explain: input ports, output ports, decorators, an executor that is NOT a port, and a composition root that must be read to learn where the transaction is. The transaction is invisible from the use-case code (the same hidden-boundary cost as an annotation, but explicit and testable).
- The decorator opens a transaction around the WHOLE call, including the cheap validation that runs before any port call, so a rejected request still takes a database connection (jdbc) or the global lock and a snapshot (memory); clean and onion validate before they open the unit (ASSUMPTION about cost, not measured; no throughput claim is made).
- The core still leaks transaction ideas through two contracts: `LoadAccountsPort.loadPairForUpdate` promises a lock "until the surrounding unit of work ends", and `IdempotencyRaceException` lives in `port.out` so that the decorator in `bootstrap` can catch it.
- `PersistenceConfig` couples the choice of adapter with the choice of executor; mixing a JDBC adapter with the memory executor would compile and fail at run time.
- Parity differences the contract does not test (item 20): other framework 4xx statuses (406, 413) answer `invalid_request` here where the other variants answer `not_acceptable` or `request_error`; unexpected errors on `POST /transfers` are mapped by a URI check in `ApiExceptionHandler`.

## Risks and failure modes

- A new driving adapter is wired to the plain `TransferMoneyService` bean instead of the decorated port: money would move without a transaction. `UseCaseConfig` exposes only the decorated beans and the plain services carry no annotation, so scanning cannot find them; the contract tests (`failureAfterDebitRollsEverythingBack`, `failureAfterCreditRollsEverythingBack`) would fail.
- The race retry runs the whole use case twice: if a future step were not idempotent, the second run would repeat it. `aSecondRaceIsNotRetriedAgain` pins the one-retry limit.
- ArchUnit sees class files only (item 7): a decorator that is never applied, or applied to the wrong bean, is invisible to it.
- The four jdbc locking statements are four copies. Hexagonal's `JdbcAccountAdapter.loadPairForUpdate` initially lacked `COLLATE "C"`; it was added in the final consistency pass (brief section 9 item 24), so all four variants now lock with `ORDER BY id COLLATE "C" FOR UPDATE` (byte order, independent of the database locale; UNVERIFIED until run, verify on the Mac). The read-only listing query `findAllAccounts` of this adapter still writes a plain `ORDER BY id` (no lock involved; its order follows the database default collation).

## Operational burden

One JVM on 127.0.0.1:20603, `memory` by default, `jdbc` (schema `pb_hexagonal`) on demand. The memory snapshot copies all state under one global lock per transfer, O(state) (item 2). No throughput difference between variants is claimed.

## Reversibility

MEDIUM-HIGH. Replacing the decorator by a `TransactionPort` called from `TransferMoneyService` is a local change (service, one port, two adapters, `UseCaseConfig`); the domain, the ports and the adapters stay.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run), hexagonal recount 132 = 75 in eight `*PlainTest` classes + `MemoryAdapterTest` 19 + `JdbcAdapterTest` 12 + `ArchitectureTest` 11 + `ArchitectureViolationProbeTest` 15:
  - plain: `TransferMoneyServicePlainTest` (15), `TransferPolicyPlainTest` (10), `TransactionalDecoratorPlainTest` (8: `anIdempotencyRaceIsRetriedOnceInANewTransaction`, `theAuditRunsInsideOneReadOnlyTransaction`), `TransferRequestParserPlainTest` (15), `StartupChecksPlainTest` (7), `QueryServicesPlainTest`, `FaultAdapterPlainTest`, `SchemaStatementsPlainTest`;
  - memory adapter: `MemoryAdapterTest` (19, for example `aFailureAfterTheDebitRollsBackBalancesTransferLedgerAndKey`, `writesOutsideAUnitOfWorkAreRefused`, `twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock`, `parallelRequestsWithTheSameKeyCreateExactlyOneTransfer`);
  - database (skipped without `PB_DB_PASSWORD`): `JdbcAdapterTest` (12, for example `aFailureAfterTheDebitIsRolledBackByTheRealTransaction`, `thePairIsLockedAndReturnedInAscendingIdOrderWhateverTheArgumentOrder`, `aUniqueViolationOnTheKeyBecomesAnIdempotencyRaceAndNothingIsKept`);
  - architecture: `ArchitectureTest` (`r1DomainDependsOnlyOnJava` to `r10NoCyclesBetweenTopLevelPackages`) and the 15 probe methods (`r4WebToServiceIsReported`, `r10CycleBetweenDomainAndApplicationIsReported` and the rest);
  - shared contract: `VariantContractTest` on `memory`.
- Scenarios: S06-01 to S06-07, S06-08 (rules and probes), S06-09 (plain tests, `inner_spring_imports` 0), S06-10 (placement text, `transactional_sites`), S06-11, S06-12.
- Checks: C-05, C-07, C-11, C-13, C-14, C-15, C-17, C-20. All pending.

## Migration trigger

Reconsider if: a use case needs to decide a smaller transaction scope than a whole call (introduce a transaction port as in clean and onion); a second transactional cross-cutting concern appears (retry, audit, metrics: a chain of decorators is then the natural shape and deserves its own record); the decorator is bypassed once in review (make the plain services package-private to `bootstrap`); the team never adds a second adapter (the ports are then only ceremony, item 1).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (hexagonal style, Decorator), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [TransferMoneyUseCase](../../variants/hexagonal/src/main/java/com/senior/pocketbank/application/port/in/TransferMoneyUseCase.java), [TransferMoneyService](../../variants/hexagonal/src/main/java/com/senior/pocketbank/application/service/TransferMoneyService.java), [TransactionalTransferUseCase](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/TransactionalTransferUseCase.java), [UseCaseConfig](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/UseCaseConfig.java), [PersistenceConfig](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/PersistenceConfig.java), [ArchitectureRules](../../variants/hexagonal/src/test/java/com/senior/pocketbank/architecture/ArchitectureRules.java)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 2](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
