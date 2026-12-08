# ADR-015: Event-sourced code is tested as given events, when a command, then new events or a refusal, with replay as the oracle and fakes that force the races

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed, and no test count below is a result: the counts are declared `@Test` methods, to be recounted by `10-TESTING.md` and `17-VERIFICATION.md`. Checks C-05, C-18 (plain tests run without Spring and without a database) and C-19 (recounted test counts match the docs) are open (UNVERIFIED). JUnit, Spring Boot 4.0.0 test support and the `build-helper-maven-plugin` that adds the shared contract sources are UNVERIFIED (C-01, C-02): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 8, 9, 20 and 22 (OPEN).
- Related: [ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [ADR-004](ADR-004-idempotent-commands-by-command-id.md), [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md).

## Context

### Business context

A CRUD test asks "after this call, what is in the row?". An event-sourced system has a better question, because its behaviour is a function from facts to facts: GIVEN these past events, WHEN this command arrives, THEN these new events are stored (or this refusal happens and nothing is stored). Think of a recipe: the ingredients are the past events, the cooking step is the command, and the dish is the new event; you can check each without a restaurant. The same shape tells you what to check about everything derived from the log: any projection, snapshot or time-travel answer must equal what a fresh replay of the events says.

Two things make this system hard to test without care: concurrency (two writers racing for the same version, a replay arriving between a lookup and an append) and derived data that can drift (a projection that lags, a snapshot with a wrong balance). Sleeping and hoping is not a test strategy; the lab uses fakes that force the interleaving and bounded polling for what must be real.

### Functional requirements (brief section 6)

- Plain tests (names end with `PlainTest`): plain JUnit, no `org.springframework` import, no Spring context, no socket, no database; in-memory adapters and fakes are allowed.
- Tests that need PostgreSQL end with `AdapterTest` (storage level) or `JdbcBehaviourTest` (Spring context) and are SKIPPED through a JUnit assumption unless `CL_DB_PASSWORD` is set and `127.0.0.1:20805` accepts a connection.
- Spring-context tests (`EventSourcedBehaviourTest`, `EventSourcedLabOffTest`, `EventSourcedContractTest`, `CrudContractTest`, `CrudFlawTest`, `CrudLabOffTest`) never end with `PlainTest`.
- The shared black-box suites (`LedgerContract` for both apps, `EventSourcingContract` for the event-sourced app) live in `contract/` and are compiled into each app as an extra test source root.
- The dependency rule is itself a plain test (no ArchUnit).
- Every test keeps itself independent (reset first), never sleeps without a bound, and does not assert exact timestamps, only that they parse.

### Constraints

- No Mockito, no JPA, no ArchUnit, no event-sourcing framework; the test helpers are hand-written.
- Nothing may be installed or run by the generator: every test is written to be run later on the Mac.
- A test must say what it proves in its NAME (a sentence), because the names are the specification other documents cite.

## Alternatives considered

The safest default for confidence is A: a few precise fakes plus the real stores plus black-box suites, so that each risk is caught at the cheapest layer that can see it.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. Given-when-then over hand-written fakes at the handler level, replay as the oracle, deterministic race forcing through a fake subclass, real-thread tests with bounds, black-box contract suites, and a source-reading dependency test (chosen) | Yes | Precise, fast, no database; asserts FACTS (the log), not calls. Cost: fakes can drift from the real stores; the real-concurrency and PostgreSQL tests are the least automatic. |
| B. Mock the ports (Mockito) and verify calls | Yes | Pins implementation, not behaviour: reordering two harmless calls breaks tests while a lost fact would pass. The brief excludes Mockito. |
| C. Only black-box HTTP tests | Yes | Needs a running app for everything and cannot force the lookup-then-append race or a conflict count; slow feedback. Kept as the contract suites, not as the only layer. |
| D. Real stores only, no fakes | Yes | One less thing to drift; but thread interleavings are not reproducible and PostgreSQL would be needed for the conflict paths. |
| E. Property-based tests (random command sequences checked against a replay oracle) | Yes | The strongest check of the invariants (never negative, versions contiguous, projection equals replay). A new dependency and generators; not built; a listed next step. |
| F. A framework fixture (for example an aggregate test fixture of an event-sourcing framework) | Yes | The same given-when-then shape for free; requires the framework the lab chose not to use. |
| G. Golden streams (stored JSON event streams replayed and compared byte for byte) | Yes | Good regression guard for upcasters over time; partly covered by S08-09; not built as files. |
| H. Mutation testing of the suite | Yes | Would measure whether the tests catch defects; not run. The table under Predicted effects is a hand-made forecast instead. |

## Decision

Option A. Five patterns, each tied to real files.

### 1. Given, when, then over the log (no mocks)

The domain is a pure function: `WalletRules.decideEarn/decideRedeem(state, points, reason)` returns an event or throws; `WalletState.apply` folds it and never validates, so history can be replayed exactly as written. The handler is tested over `WalletFakeEventStore`, whose `seedEarned`, `seedRedeemed` and `seedLegacy` append straight to the log (GIVEN), then `handler.earn/redeem` (WHEN), then the result and the log are inspected (THEN: event version, id, payload text, `balanceAfter`, `currentVersion`). A refusal asserts the exception AND that nothing was stored.

### 2. Replay as the oracle

Whatever is derived must equal a fresh replay: snapshot plus tail equals full replay; the read model after any delivery order equals the replay (`reconcile` consistent); a rebuilt projection equals the original; `asOfVersion` at the head equals the plain wallet; and after parallel commands the stored events, summed, equal the reported balance.

### 3. Force the race, do not hope for it

`WalletCommandHandlerPlainTest.ContendedStore` extends the fake store and, before the first N appends, lets a rival event win (`conflictTimes(n)`, `rival(event)`), counts appends, and can hide one command lookup (`hideNextLookup()`) so the append, not the lookup, reports `Duplicate`. This proves the bounded retry and the replay race deterministically, on one thread:

```java
ContendedStore contended = new ContendedStore();
wire(contended, 0);
handler.earn(M1, "c-1", 100, null, null);
contended.conflictTimes(1);
// The rival redeems 80 first; our redeem of 50 was valid against 100 but is not valid against 20.
contended.rival(new EventSerde().toNew(new PointsRedeemed(80, "RIVAL"), "rival-x"));
InsufficientPointsException e = assertThrows(InsufficientPointsException.class,
        () -> handler.redeem(M1, "c-2", 50, null, null));
assertEquals(20L, e.balance());
```

### 4. Real threads where the real thing is the point

Parallel tests (12 redeems of 30 from balance 100; parallel duplicates; parallel writers with one expected version; the memory and PostgreSQL stores under concurrent appends) use a start gate, a `@Timeout` and assertions on INVARIANTS and RANGES (between 1 and 3 successful redeems; contiguous versions from 1; stored events replay to the reported balance), never on one exact interleaving.

### 5. Architecture as a test

`DependencyRulePlainTest` reads the production source files, blanks comments and string literals, and judges imports and fully qualified names per layer; guard tests check that the tree and every layer are non-empty (a rule over an empty selection proves nothing) and self-tests show that the checker flags each kind of violation. It assembles the Spring package literal from two parts so that a text search over the plain tests (check C-18) finds no Spring reference.

### The two Spring contexts

`EventSourcedBehaviourTest` runs with the projector in `manual` mode (the test drives `step`, so staleness is deterministic); `EventSourcedContractTest` runs in `auto` mode with a 20 ms poll and the shared suite, which polls `/balance` with a bound (at most 5 s, 25 ms steps) until `stale` is false. The two modes are the two things the lesson shows.

### Worked examples (ILLUSTRATIVE)

1. The story as a test. GIVEN nothing, WHEN `earn` M1 100 `c-0001`, THEN version 1, `EV-000001`, `PointsEarned`, balance 100; WHEN `redeem` 30 `c-0002`, THEN version 2, `EV-000002`, `PointsRedeemed`, balance 70, and the query service folds the log to 70 (`theStoryEarn100ThenRedeem30`).
2. A refusal that stores nothing. GIVEN M1 at balance 100, WHEN `redeem` 101, THEN `InsufficientPointsException` carrying balance 100, and the log still has one event (`aRedeemAboveTheBalanceIsRefusedAndStoresNothing`).
3. Bounded retry. GIVEN `conflictTimes(3)`, WHEN an `earn` without `expectedVersion`, THEN `VersionConflictException` naming version 4 and exactly three append calls were made; with `conflictTimes(2)` the third attempt succeeds at version 4 and the balance is 112 (`theRetryIsBoundedAtThreeAttemptsInTotal`, `withoutAnExpectedVersionAConflictIsRetriedAndThenSucceeds`).
4. Replay oracle for the projector. GIVEN three events and the projector paused, WHEN `EV-000003` is injected, THEN `HELD_OUT_OF_ORDER`; injecting `EV-000001` then `EV-000002` applies both and drains the held one; injecting `EV-000001` again is `DUPLICATE_IGNORED`; THEN the history has three entries, no entry twice, and `reconcile` says consistent (`injectedOutOfOrderAndDuplicateEventsEndWithTheReplayState`).
5. A snapshot that must not leak. After a snapshot at version 2, the as-of answers for versions 0 and 1 are unchanged (contract `timeTravelAnswersTheWalletAsOfEveryVersion`).

## Consequences

### Positive

- Behaviour is specified as facts; refactoring the handler does not break tests unless an observable fact changes.
- The hard cases (conflict count, replay race, out-of-order delivery, poison event) are deterministic and run without a database or a socket.
- Replay gives one oracle for four different features, so a new derived view has an obvious test.
- The contract suites give black-box parity between the event-sourced app and the baseline on everything they share.
- The architecture rule is executable and tested for its own sensitivity.

### Negative

- Fakes can drift from the real stores: `WalletFakeEventStore` was written independently of `InMemoryEventStore`, there are two fakes of the event store and two of the snapshot store in the test tree (`application` and `projectiontest`), and no abstract store-contract test runs against every implementation, so only the separately written adapter tests keep them honest (ADR-011).
- The shared contract suites run against the MEMORY application; the PostgreSQL behaviour (the constraints, the lock, the translation of violations) is covered only by 30 gated tests and S08-10, skipped without a database (items 9 and 22). The strongest concurrency claims therefore have the least automatic coverage.
- Parallel tests assert ranges, so they prove invariants but not that a given interleaving was reached; the number of conflicts in a run is not controlled.
- Bounded polling in the contract suite (5 s in 25 ms steps) can fail on a very slow machine for reasons that are not a defect (UNVERIFIED).
- Two Spring contexts start per app test run and the database tests empty the real `coinledger` tables (they must not run while a jdbc app serves traffic).
- Some names say more than they test (`anUnreadableEventFailsTheRebuildLoudly` tests `currentState` with an unknown schema version, not the projector rebuild).
- A worker failure is swallowed and not shown in the lab status (item 20), so no test can observe it from outside; it is covered at class level only.
- The build depends on `build-helper-maven-plugin` adding the shared sources (item 8, C-02).

## PREDICTED effects

All PREDICTED; nothing was run, so no duration, pass rate or detection claim is a result. The results table is BLANK.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Plain suite wall time | Short and stable: no context, no socket, no database; the slowest plain tests are the concurrent store tests with bounds | a plain test starts a thread pool that is not bounded or hits the network |
| Skipped tests without a database | 30 (25 adapter tests and 5 `EventSourcedJdbcBehaviourTest`) | the gate lets them run without a database (they would fail) or skips more |
| Sensitivity (forecast, not mutation testing) | each defect below should fail the named test | the named test does not exist or passes anyway |

| If this defect were introduced | The test that should fail (PREDICTED) |
|---|---|
| The store answers `Conflict` before `Duplicate` | `duplicateIsReportedBeforeConflict` (memory and PostgreSQL) |
| The retry loop is unbounded or retries with a client `expectedVersion` | `theRetryIsBoundedAtThreeAttemptsInTotal`, `withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry` |
| The retry decides on the old state | `aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative` |
| A replay answers today's balance instead of the original | `aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays` |
| A failing snapshot save fails the command | `aFailingSnapshotSaveNeverFailsTheCommand` |
| A snapshot above the head is trusted | `aSnapshotAboveTheHeadIsIgnored` |
| The upcaster forgets the `amount` rename | `upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy` |
| The domain imports a framework class | `domainImportsNothingOutsideTheJdkAndItself` |

| Suite | Declared | Run | Skipped | Failures | Errors |
|---|---|---|---|---|---|
| eventsourced (blank) | (blank) | (blank) | (blank) | (blank) | (blank) |
| crud (blank) | (blank) | (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run. Declared per class (recounted by reading the files for this ADR): `WalletStatePlainTest` 11, `WalletRulesPlainTest` 16, `EventSerdePlainTest` 25, `WalletCommandHandlerPlainTest` 31, `WalletQueryServicePlainTest` 21, `SnapshotServicePlainTest` 14, `ReconciliationServicePlainTest` 15, `ProjectionServicePlainTest` 23, `InMemoryEventStorePlainTest` 10, `JdbcEventStoreAdapterTest` 11, `DependencyRulePlainTest` 15. The total of the module is recounted in `10-TESTING.md`.

| Evidence | Where | Check ID |
|---|---|---|
| Domain as pure functions: `rehydrateFromEmptyEqualsApplyingOneByOne`, `applyNeverValidatesSoHistoryCanBeReplayedAsItWas`, `redeemOfOnePointTooManyIsInsufficient` | [WalletStatePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletStatePlainTest.java), [WalletRulesPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletRulesPlainTest.java) | C-18 |
| Given-when-then and the race fakes | [WalletCommandHandlerPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java), [WalletFakeEventStore](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeEventStore.java), [WalletFakeSnapshotStore](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeSnapshotStore.java) | C-07, C-08, C-18 |
| Replay oracles: `snapshotPlusTailEqualsTheFullReplay`, `rebuildClearsTheReadModelAndReplaysEverythingInBatches`, `theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, `aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt` | [WalletQueryServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java), [ProjectionServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java), [ReconciliationServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ReconciliationServicePlainTest.java), [ProjectionRig](../../apps/eventsourced/src/test/java/com/senior/coinledger/projectiontest/ProjectionRig.java) | C-10, C-11, C-12 |
| Real threads with bounds: `parallelRedeemsKeepTheBalanceNonNegativeAndTheVersionsContiguous`, `parallelCommandsWithTheSameExpectedVersionLetExactlyOneWin`; contract `parallelDuplicateCommandsAppendExactlyOneEvent`, `parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore` | [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [InMemoryEventStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java) | C-08 |
| The gate for database tests | [DbGate](../../apps/eventsourced/src/test/java/com/senior/coinledger/support/DbGate.java), [JdbcEventStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java), [EventSourcedJdbcBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java) | C-14, C-19 |
| The shared contract suites and the Spring contexts | [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java), [EventSourcedContractTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedContractTest.java), [CrudContractTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudContractTest.java), [LedgerHttp](../../apps/eventsourced/src/test/java/com/senior/coinledger/support/LedgerHttp.java) | C-05 |
| The dependency rule and its self-tests | [DependencyRulePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java) | C-18, C-20 |
| The baseline flaws are pinned, never fixed | [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java) | C-16 |

What would make the prediction wrong: a plain test that needs a Spring class or a port to run (C-18 fails), a skipped count that is not 30 without a database (C-19), a parallel test that fails only sometimes (a real race, or a bound too tight; read the failure message, which carries the last body), or a defect from the forecast table that no test catches.

## Reversibility

HIGH. Tests are additive; replacing fakes by an abstract store-contract suite, adding property-based tests or turning the dependency test into ArchUnit changes no production code and no HTTP contract.

## Migration trigger

Reconsider when a store implementation is added or the two adapters are seen to diverge (write one abstract store-contract test that every adapter and the fakes extend), when invariants need stronger evidence (property-based tests with a replay oracle, option E), when upcaster history grows (golden streams, option G), when the suite is trusted to guard releases (run mutation testing, option H, and record the result), or when the PostgreSQL path must be proven in CI (a pipeline with a database service and the gated tests switched from skipped to required).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../06b-SOURCE-LISTING-TEST.md](../06b-SOURCE-LISTING-TEST.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md)
- Source: [WalletRules](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletRules.java), [WalletState](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletState.java), [WalletCommandHandler](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java), [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [ReconciliationService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconciliationService.java)
- Known limitations: 17 section 8 [item 8](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md)
