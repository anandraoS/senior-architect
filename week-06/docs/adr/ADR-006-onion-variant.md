# ADR-006: The onion variant: domain model, domain services, application services, infrastructure, with ArchUnit's onion rule

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The onion tests named below (112 declared own tests, recounted from the files; the earlier review summary's 124 was an arithmetic slip, see [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md) Evidence) are PREDICTED to pass, not run; `Architectures.onionArchitecture()` and its configuration methods are UNVERIFIED API names (C-02). Limits: 17 section 8 items 1, 2, 7, 11 and 17 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md), [ADR-015](ADR-015-compare-tool-metrics-for-coupling-and-testability.md).

## Context

### Business context

Onion architecture draws the same inward-only dependency idea as clean architecture with a different vocabulary: a domain model in the centre, domain services (the repository interfaces and the rules that span entities) around it, application services around those, and infrastructure and UI outside. Teams that think in "domain first" layers often pick it. The lab builds it from the shared contract to find out how much of its structure differs from clean in code, tests and metrics, and where the ArchUnit onion rule shapes the design.

### Functional requirements

- The shared contract (48 declared tests) passes on `memory` (default) and `jdbc` with the same inner rings.
- The model, the domain service and the application services compile and run with plain JUnit and in-memory repositories.
- The application service opens the unit of work through an interface that the domain ring owns.
- `/lab/info` reports `variant` `onion` and `transactionPlacement` exactly `application service uses the UnitOfWork interface owned by the domain ring`.
- A same-key duplicate that waited for the account locks is a replay (the key is looked up again after `lockForTransfer`).

### Non-functional requirements

- The ring structure is checked by ArchUnit's `onionArchitecture()` plus three further rules, and each rule has a deliberately violating probe ([ADR-009](ADR-009-archunit-core-library-rules-and-violation-probes.md)).
- No `org.springframework`, `jakarta`, `java.sql` or `javax.sql` in `core..` or `application..`.
- Swapping `pocketbank.persistence` changes no line of `core` or `application` (C-15).

### Constraints

- Same four-build structure and dependencies as the other variants ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)); only ArchUnit enforces the rings.
- The ArchUnit onion rule treats each adapter as a layer that no other layer may access, including the `config` adapter, which shapes the wiring (see Decision).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Rings `core.model`, `core.repository` plus `core.service`, `application`, `infrastructure.*`; rules from `onionArchitecture()`; adapters register themselves by `@ConditionalOnProperty` (chosen) | Yes | Follows the ArchUnit definition literally, so one rule object states the whole structure; the unit-of-work interface sits in the domain ring. Cost: Spring annotations on every infrastructure adapter and a split wiring (see Negative). |
| B. Treat onion as clean with renamed packages (no separate variant) | Yes | Cheaper. Hides the genuine differences: repository interfaces owned by the domain ring instead of the use-case ring, rules in a domain service instead of entity functions, application-level exceptions, a different ArchUnit rule. The comparison is about those differences. Rejected. |
| C. Repository interfaces in the application ring | Yes | A common reading of onion. It would make `application` the owner of the persistence contract and the domain model testable only with an application dependency; the classic form (and the ArchUnit definition) puts the interfaces with the domain services. Rejected. |
| D. Application services annotated `@Service` and `@Transactional` | Yes | Least wiring. Puts Spring in `application`, violating `innerRingsAreFrameworkFree`. Rejected. |
| E. All rules inside the application service, a thin anemic model | Yes | Fewer classes. Makes `core.service` empty and the "domain services" ring decorative; the point of the variant is that the rules live in the centre and the orchestration (when to load, store, commit) in the second ring. Rejected. |
| F. `AppConfig` creates the persistence adapters as beans (as clean and hexagonal do) | Yes | A single readable composition root. Not possible with the onion rule as configured: the `config` adapter may not access the `jdbc` or `memory` adapter classes. Rejected for that reason; see Consequences. |

Selection criteria, in order: (1) the structure is stated by one executable rule, (2) the inner rings are framework-free, (3) the rules of a transfer live in the centre and the orchestration outside it, (4) the transaction interface belongs to the domain ring, (5) the same inner code runs over `memory` and `jdbc`.

## Decision

Option A. Package map (`variants/onion`, root `com.senior.pocketbank`, port 20604):

| Ring | Package | Classes (real names) |
|---|---|---|
| 1 domain model | `core.model` | `Account`, `Transfer`, `LedgerEntry`, `DemoAccounts`, `DomainException`, `InvalidAmountException`, `SameAccountException`, `InsufficientFundsException` |
| 2 domain services | `core.repository` | `AccountRepository`, `TransferRepository`, `LedgerRepository`, `FixtureRepository`, `UnitOfWork` (`inTransaction`, `inReadOnlyTransaction`), `FaultPoint`, `FailurePoint`, `DuplicateIdempotencyKeyException` |
| 2 domain services | `core.service` | `TransferDomainService` (`validateRequest`, `plan`, `transferOf`, `debitEntry`, `creditEntry`), `IdempotencyHasher` |
| 3 application services | `application` | `TransferApplicationService`, `AccountApplicationService`, `AuditApplicationService`, `LabApplicationService`; DTOs `TransferCommand`, `TransferResult`, `TransferView`, `AccountView`, `LedgerView`, `LedgerEntryView`, `AuditSummary`, `LabInfo`, `ResetResult`, `FailureView`; `FaultSwitch`; exceptions `ApplicationException`, `InvalidInputException`, `NotFoundException`, `RuleViolationException`, `TransferFailedException` |
| 4 infrastructure | `infrastructure.web` | `TransferController`, `AccountController`, `AuditController`, `LabController`, `LabDisabledController`, `ApiExceptionHandler`, `ApiError`, `ApiException`, `BodyReader`, `Responses`, `WebMapperConfig` |
| 4 infrastructure | `infrastructure.persistence.jdbc` | `JdbcAccountRepository`, `JdbcTransferRepository`, `JdbcLedgerRepository`, `JdbcFixtureRepository`, `JdbcSql`, `SchemaInitializer` |
| 4 infrastructure | `infrastructure.persistence.memory` | `MemoryAccountRepository`, `MemoryTransferRepository`, `MemoryLedgerRepository`, `MemoryFixtureRepository`, `MemoryStore`, `MemoryState`, `MemoryUnitOfWork` |
| 4 infrastructure | `infrastructure.config` | `AppConfig`, `SpringUnitOfWork` (`TransactionTemplate`), `LabFaultPoint`, `StartupChecks`, `PocketBankProperties`, `InjectedFailureException` |

- Division of work: `TransferDomainService` decides WHAT is allowed (amount range then distinct accounts, then the funds rule and the new balances, the transfer record and its two ledger lines); `TransferApplicationService` decides WHEN: key checks, `unitOfWork.inTransaction(() -> applyOrReplay(...))`, idempotency lookup, `lockForTransfer` (ascending id), a second lookup under the locks, `transfers.save` first, `accounts.save`, debit ledger line, `faults.reach(AFTER_DEBIT)`, credit save, credit ledger line, `faults.reach(AFTER_CREDIT)`. A `DuplicateIdempotencyKeyException` from a repository makes it read the winner in a fresh unit of work and answer a replay or a key reuse; any other `RuntimeException` leaves as `TransferFailedException` after the rollback. The one place where a domain rule violation becomes an application error is `TransferApplicationService.translate`.
- Transaction placement: the `UnitOfWork` interface is owned by the domain ring (`core.repository`); the application service uses it; `infrastructure.config.SpringUnitOfWork` (`TransactionTemplate`; read-only REPEATABLE READ for the audit) implements it for `jdbc`, `infrastructure.persistence.memory.MemoryUnitOfWork` (global lock, snapshot, restore) for `memory`. The scope covers the stateful part of the use case; the cheap validation runs before the unit opens.
- The rules (`ArchitectureRules`): `onionRings()` is `Architectures.onionArchitecture()` with `domainModels("..core.model..")`, `domainServices("..core.repository..", "..core.service..")`, `applicationServices("..application..")`, `adapter("web", "..infrastructure.web..")`, `adapter("jdbc", "..infrastructure.persistence.jdbc..")`, `adapter("memory", "..infrastructure.persistence.memory..")`, `adapter("config", "..infrastructure.config..")` and `withOptionalLayers(true)` so that probes with only some rings can run; `innerRingsAreFrameworkFree()` (no `org.springframework`, `jakarta`, `java.sql`, `javax.sql` in `..core..` and `..application..`); `modelIsSelfContained()` (`core.model` depends only on `java..` and itself); `noRingCycles()` (slices over `com.senior.pocketbank.(*)..` free of cycles). `ArchitectureTest` has 5 tests (the four rules plus `everyRingOfTheProductionCodeIsPopulated`, which closes the vacuity gap that optional layers open). `ArchitectureViolationProbeTest` has 6 tests; each imports ALL production classes plus one probe package, because the onion rule judges the ACCESSED side and the target of the illegal dependency must be imported (item 17), and asserts that the report names the probe package:

| Probe test | Rule | Probe package and class |
|---|---|---|
| `onionRuleReportsTheModelUsingADomainService` | `onionRings` | `core.model.probe.ModelUsesServiceProbe` |
| `onionRuleReportsADomainServiceUsingTheApplicationRing` | `onionRings` | `core.service.probe.ServiceUsesApplicationProbe` |
| `onionRuleReportsTheApplicationUsingAnAdapter` | `onionRings` | `application.probe.ApplicationUsesInfrastructureProbe` |
| `selfContainedModelRuleReportsTheModelUsingADomainService` | `modelIsSelfContained` | `core.model.probe.ModelUsesServiceProbe` |
| `frameworkFreeRuleReportsSpringInTheDomainServiceRing` | `innerRingsAreFrameworkFree` | `core.repository.probe.RepositoryUsesSpringProbe` |
| `frameworkFreeRuleReportsJavaSqlInTheApplicationRing` | `innerRingsAreFrameworkFree` | `application.probe.ApplicationUsesJdbcApiProbe` |

  There is no probe for `noRingCycles()`: that rule is unproven to be able to fail (the onion rule already forbids an inward ring from reaching outward, which covers most cycles, but the redundancy is unchecked).
- Self-registering adapters: because the onion rule forbids any layer from accessing an adapter, `AppConfig` (the `config` adapter) cannot name `JdbcAccountRepository` or `MemoryUnitOfWork`. Every persistence adapter is therefore an annotated class (`@Component`, `@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc")` or `"memory"` with `matchIfMissing = true`), and `AppConfig` creates only inner-ring objects (`TransferDomainService`, the four application services, `LabFaultPoint`) from the repository INTERFACES, each `@DependsOn("startupChecks")` so a refused setting is reported with its message before a missing-bean error. The only persistence-specific bean in `AppConfig` is `springUnitOfWork` in the nested `JdbcTransactionConfig`.

Worked examples:

1. Same rule, new value. The funds rule changes (a minimum balance of 100): only `TransferDomainService.plan` and `TransferDomainServicePlainTest.oneUnitMoreThanTheBalanceIsRefused` change; `TransferApplicationService`, the adapters and the controllers do not.
2. Swap persistence. `pocketbank.persistence=jdbc` activates the `@ConditionalOnProperty` classes under `infrastructure.persistence.jdbc` and `JdbcTransactionConfig`; with `memory` the `Memory*` classes and `MemoryUnitOfWork` are created. `TransferApplicationService` receives `AccountRepository`, `TransferRepository`, `LedgerRepository` and `UnitOfWork` interfaces either way (`MemoryUnitOfWorkAdapterTest.aRolledBackTransferThroughTheRealServiceLeavesNothingAndGivesTheNumberBack` runs the real application service over the memory adapters).
3. A violation. A developer lets `TransferDomainService` call `TransferApplicationService` to reuse a view builder: `onionRings` fails because a domain service may not access the application ring; the probe test `onionRuleReportsADomainServiceUsingTheApplicationRing` (class `ServiceUsesApplicationProbe`) proves the rule reports exactly that shape.

## Rejected alternatives and reasons

- B (onion is clean renamed): right for a team that wants one style and calls it either name; the lab separates them to show the real differences ([ADR-004](ADR-004-clean-architecture-variant.md) and this record differ in who owns the interfaces and where the rules live).
- C (interfaces in the application ring): right if the persistence contract is a use-case concern and no other service needs the repositories.
- D: Spring in the inner ring; right only for a prototype.
- E (thin model, fat service): right for CRUD-like rules; wrong where the rules deserve tests without any orchestration.
- F (a single wiring class that names adapters): right for clean and hexagonal; not available under this ArchUnit rule configuration (`config` adapter is a layer too), and loosening the rule just for `config` would make it weaker.

## Consequences

### Positive

- Clear division: rules in `TransferDomainService` (9 plain tests), orchestration in `TransferApplicationService` (23 plain tests with `FakeWorld`), model invariants in `AccountModelPlainTest` (7); the inner rings run in milliseconds with no Spring.
- Predicted Compare results: `inner_spring_imports` 0, `inner_jdbc_imports` 0, `inner_files` 38 (core plus application, recount), `transactional_sites` `4:infrastructure/config/SpringUnitOfWork.java` (four code lines that mention `TransactionTemplate`).
- One rule object (`onionRings()`) states the whole ring structure and the adapter isolation, which is shorter than the clean variant's nine rules.
- The domain ring owns every persistence and transaction contract (`core.repository`), so the application service reads as pure orchestration.

### Negative

- Spring annotations on every infrastructure adapter class (`@Component`, `@ConditionalOnProperty`) and `MemoryStore` as a bean: allowed (infrastructure may use Spring), but the wiring is split across `AppConfig` and component scanning, so no single file shows which repository is active, unlike `WiringConfig` (clean) or `PersistenceConfig` (hexagonal).
- Three-step error mapping: domain exceptions (`core.model`), then application exceptions (`ApplicationException` hierarchy, `translate`), then HTTP (`ApiExceptionHandler`): more types than the other variants for the same nine status codes.
- Mapping and ceremony: 38 inner files, a DTO per view, an application service per area (`AccountApplicationService`, `AuditApplicationService`, `LabApplicationService`) that mostly forwards. At this size the extra rings cost more than they give (item 1).
- The `UnitOfWork` interface carries a technical concept (a transaction) inside `core.repository`, the "domain services" ring, and `lockForTransfer` carries the idea of a held lock; both are vocabulary of the persistence mechanism in an inner ring.
- `noRingCycles()` has no probe; `StartupChecksTest` is not a `*PlainTest` and is not selected by the `-Dtest='*PlainTest'` of S06-09 (it may use `Environment`, verify on the Mac).
- Parity: `Location` and framework 4xx differences are listed in item 20; the contract does not test them.

## Risks and failure modes

- The onion rule configured with `withOptionalLayers(true)` passes when a ring is empty: the production test `everyRingOfTheProductionCodeIsPopulated` is the guard, and ArchUnit 1.4.1 behaviour on empty layers or an empty selection is UNVERIFIED (C-02, item 17).
- `SpringUnitOfWork` is built with `new DataSourceTransactionManager(dataSource)`, a second transaction manager beside the one Boot auto-configures; the JDBC adapters share the thread-bound connection through the data source, so one unit should cover all repositories (ASSUMPTION, verify on the Mac; the database tests `failureAfterDebitIsRolledBackByTheDatabase` and `failureAfterCreditIsRolledBackByTheDatabase` are the proof).
- A new adapter class forgets `@ConditionalOnProperty`: both persistence families would be created and the context would fail with duplicate beans of the same type, visible at start.
- A repository interface gains a method that only one adapter can implement: the other adapter fails to compile; the fakes in `FakeWorld` must follow too.
- ArchUnit sees class files only (item 7): a repository chosen by bean name or a transaction applied by reflection is invisible to it.

## Operational burden

One JVM on 127.0.0.1:20604, `memory` by default, `jdbc` (schema `pb_onion`) on demand. The memory snapshot copies all state per transfer, O(state) (item 2). No throughput difference between variants is claimed.

## Reversibility

MEDIUM. Moving the repository interfaces into `application` or merging `core.service` into the model changes package names and the rule configuration, not behaviour. Making the adapters plain classes created in `AppConfig` needs a looser or restructured onion rule.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run), onion recount 112 = 68 in six `*PlainTest` classes + `StartupChecksTest` 5 + memory adapter tests 19 + `JdbcAdapterTest` 9 + `ArchitectureTest` 5 + `ArchitectureViolationProbeTest` 6:
  - plain: `TransferApplicationServicePlainTest` (23, for example `oneTransferOpensExactlyOneReadWriteUnitOfWork`, `aKeyCommittedWhileTheRequestWaitedForTheLocksIsStillAnsweredAsAReplay`, `loserOfAConcurrentSameKeyRaceIsAnsweredAsAReplay`, `failureAfterCreditRollsBackEverythingAndTheRetrySucceeds`), `TransferDomainServicePlainTest` (9), `AccountModelPlainTest` (7), `IdempotencyHasherPlainTest` (4), `QueryApplicationServicesPlainTest` (14), `WebJsonPlainTest` (11); support class `FakeWorld`;
  - memory adapter: `MemoryUnitOfWorkAdapterTest` (8), `MemoryRepositoriesAdapterTest` (8), `MemoryConcurrencyAdapterTest` (3, for example `twentyParallelOppositeTransfersAllSucceedAndKeepTheBooksBalanced`); `StartupChecksTest` (5);
  - database (skipped without `PB_DB_PASSWORD`): `JdbcAdapterTest` (9, for example `failureAfterDebitIsRolledBackByTheDatabase`, `lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder`, `twentyParallelOppositeTransfersNeitherDeadlockNorUnbalanceTheBooks`);
  - architecture: `ArchitectureTest.onionRingsHold`, `innerRingsAreFrameworkFree`, `modelIsSelfContained`, `ringsFormNoCycle`, `everyRingOfTheProductionCodeIsPopulated`, and the six probe tests above;
  - shared contract: `VariantContractTest` on `memory`.
- Scenarios: S06-01 to S06-07, S06-08 (rules and probes), S06-09 (plain tests, `inner_spring_imports` 0), S06-10 (placement text, `transactional_sites`), S06-11 (startup refusal), S06-12.
- Checks: C-02, C-05, C-07, C-11, C-13, C-14, C-15, C-17, C-20. All pending.

## Migration trigger

Reconsider if: the team cannot tell clean and onion apart in review (pick one and delete the other's vocabulary); a single readable wiring file is wanted (restructure the onion rule so that `config` may access the persistence adapters, accepting a weaker isolation of `config`); the application services stay pure forwards (merge them); the domain gains real behaviour beyond one use case (the rings then pay off and a module per ring becomes worth its cost, [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (onion architecture), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-13 in-process structure)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [TransferApplicationService](../../variants/onion/src/main/java/com/senior/pocketbank/application/TransferApplicationService.java), [TransferDomainService](../../variants/onion/src/main/java/com/senior/pocketbank/core/service/TransferDomainService.java), [UnitOfWork](../../variants/onion/src/main/java/com/senior/pocketbank/core/repository/UnitOfWork.java), [AppConfig](../../variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/AppConfig.java), [SpringUnitOfWork](../../variants/onion/src/main/java/com/senior/pocketbank/infrastructure/config/SpringUnitOfWork.java), [ArchitectureRules](../../variants/onion/src/test/java/com/senior/pocketbank/ArchitectureRules.java)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 2](../17-VERIFICATION.md), [item 7](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
