# ADR-003: Optimistic concurrency per stream: the store compares versions, a client expectedVersion goes back as 409, and a command without one is retried at most 3 attempts in total

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `WalletCommandHandlerPlainTest` 31, `InMemoryEventStorePlainTest` 10, `EventSourcedBehaviourTest` 36, the contract suite `EventSourcingContract` 32, the PostgreSQL-gated `JdbcEventStoreAdapterTest` 11 and `EventSourcedJdbcBehaviourTest` 5, and scenario S08-04 (22 assertions).
- Date: 2026-12-08 (generation date).
- Dependencies that could not be verified: the PostgreSQL behaviour of the unique constraint and of the advisory lock (checks C-14, C-15; 17 section 8 items 9 and 22). Verify on the Mac.
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-004](ADR-004-idempotent-commands-by-command-id.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md).

## Context

Two requests for the same member can arrive at the same time. Both load the wallet at version 2 with balance 100; both decide "redeem 30 is allowed"; if both append, the stream would claim version 3 twice, or the balance would be reduced by a decision that was based on stale information. The invariant to protect is that a balance never goes below zero and that a member's versions are contiguous.

Kid-friendly picture: two children each read "page 2 is the last page of the notebook" and both want to write on page 3. The teacher (the store) lets the first one write, then tells the second one "page 3 is taken, the last page is now 3". The second child has two choices: if she only said "write on whatever the next page is" she looks again and decides again; if she said "I am writing on page 3 because I saw page 2" the teacher sends her back with the news, because her information was stale on purpose.

### Functional requirements

- A client may send `expectedVersion` (an integral number >= 0, the version it believes the stream is at; 0 means "no events yet"). A different current version answers 409 `version_conflict` and the message names the current version. Both a stale and a future value are refused.
- A client that sends none is helped: the server re-reads and re-decides up to 3 attempts IN TOTAL when the store reports a concurrent append; when the third attempt also conflicts, the answer is 409 `version_conflict` (so under heavy contention a command without `expectedVersion` can still answer 409; clients retry).
- Twelve parallel redeems of 30 from balance 100 end with at most 3 successes (3 x 30 = 90; a fourth would need 120), every other answer is 422 `insufficient_points` or 409 `version_conflict`, the balance never goes below 0, the versions are contiguous 1..n, and the stored events replay to the reported balance (scenario S08-04, contract test `parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`).
- Order of checks in the handler (the HTTP contract): points range (422 `invalid_points`), redeem for a member without events (404 `member_not_found`), command replay ([ADR-004](ADR-004-idempotent-commands-by-command-id.md)), `expectedVersion` (409), the domain rule (422 `insufficient_points`).

### Non-functional requirements

- The retry is bounded: `WalletCommandHandler.MAX_ATTEMPTS = 3`. No loop without end, no sleep, no backoff (the retry is an immediate re-decision against fresh state).
- Correctness must not depend on the retry: the store itself must make "check version, then append" atomic ([ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md)).
- A retry must re-DECIDE, not just re-append, otherwise two racing redeems could both pass a balance check made on stale state.

### Constraints

- The check and the append must be one atomic step in the store; the handler cannot do it with a read and a later write.
- The unique constraint `(member_id, version)` of the PostgreSQL event table is the authoritative guard even if the advisory lock were removed.

## Decision

Two layers, both optimistic:

1. The STORE layer. `EventStore.append(memberId, expectedVersion, NewEvent)` is atomic: it returns `Duplicate(existing)` when the member already has an event with the same `commandId` (checked first), else `Conflict(actualVersion)` when the current version differs from `expectedVersion`, else stores the event at `expectedVersion + 1` and returns `Appended(event)`. The in-memory store does this under one lock; the jdbc store does it in one transaction after `pg_advisory_xact_lock(8008)`, with the unique constraints as the last line of defence.
2. The HANDLER layer, `WalletCommandHandler.handle`, a loop of at most `MAX_ATTEMPTS` (3) iterations:
   - load the state through `WalletQueryService.currentState` (snapshot plus tail, or a full replay);
   - redeem and version 0: 404 `member_not_found` (before any version comparison);
   - look the command id up: a replay or a conflicting reuse ends the loop ([ADR-004](ADR-004-idempotent-commands-by-command-id.md));
   - if the client sent `expectedVersion` and it differs from the loaded version: throw `VersionConflictException(loadedVersion)` (409), no retry, because the CLIENT's belief is stale;
   - decide with `WalletRules` against the loaded state (may throw 422);
   - append with `expectedVersion` = the loaded version;
   - `Appended`: build the answer, then `SnapshotService.maybeSnapshot` (after the durable append, failures swallowed);
   - `Conflict` with a client `expectedVersion`: throw `VersionConflictException(actualVersion)`;
   - `Conflict` without one: loop again, which reloads and re-decides on fresh state;
   - after the third `Conflict`: throw `VersionConflictException(lastConflictVersion)`.

The two sources of a 409 are therefore different in meaning: a conflict that the client caused by sending an outdated belief is final; a conflict that two writers caused by racing is retried because the client did not claim anything about the version.

### Worked examples (ILLUSTRATIVE)

Example 1, a client with `expectedVersion`: `M1` is at version 2 (balance 70). Writer A sends `earn 10, expectedVersion 2`; writer B sends `redeem 20, expectedVersion 2`. A appends version 3 (balance 80). B reaches the store with loaded version 2: the store answers `Conflict(3)`, B has an `expectedVersion`, so B gets 409 `version_conflict` ("the current version is 3"). B reads `/wallet` (version 3, balance 80) and decides again.

Example 2, the same race without `expectedVersion`: B's first append conflicts, the handler reloads (version 3, balance 80), re-decides (redeem 20 from 80 is allowed) and appends version 4. B gets 201. If B had asked for 90 instead, the second decision would be 422 `insufficient_points`: the retry re-decided on fresh state, so the invariant held.

Example 3, the limit of the retry: twelve writers hit one member at once. A writer can lose three races in a row and answer 409 although its redeem would have been allowed on the final balance. The bound trades a possible spurious 409 for a guaranteed end of every request.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Optimistic check with client `expectedVersion` AND bounded server retry (chosen) | Yes | No lock held while the client thinks; stale clients are told, racing writers are helped. Cost: a command can answer 409 under contention; the handler does the read-decide step more than once. Matrix D-04: choose optimistic locking when conflicts are rare and retries are cheap. |
| B. Pessimistic lock per member (an in-process lock or `SELECT ... FOR UPDATE`) | Yes | Serialises writers of one stream, no retries, no spurious 409. Rejected as the primary mechanism: a lock held across a read-decide-write needs lock management and, in a multi-instance deployment, a database lock with its hold time and deadlock discipline. Right for a hot stream with frequent conflicts and a short critical section. |
| C. Optimistic with unbounded retry | Yes | Never answers 409 for a race. Rejected: under load it can spin and starve; a request must have an end. |
| D. Optimistic, no retry at all (every conflict is a 409) | Yes | Simplest and fully honest. Rejected for friendliness: a client that does not care about the version would see needless 409s for a harmless race. Right when every writer sends `expectedVersion` anyway. |
| E. One global lock for the whole application | Yes | Trivial correctness. Rejected: it removes concurrency across members for no business reason. (The jdbc adapter does take one advisory lock for ORDERING reasons, see [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md) and 17 section 8 item 3; that is a throughput ceiling, not the concurrency design.) |
| F. Commutative merge (earn can be applied in any order) | Partly | An earn commutes, a redeem does not (it depends on the balance). A mixed stream cannot be merged without a decision. Not built. |

Selection criteria, in order: (1) the balance invariant holds under any interleaving, (2) the correctness guard lives in the store, not in the retry, (3) a request always ends, (4) a client that states a version is never silently overridden, (5) a client that states none is not punished for a harmless race.

## Consequences

### Positive

- The invariant does not depend on timing: the decision is re-made on fresh state and the store re-checks (`aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`).
- The retry bound is a tested number, not a hope (`theRetryIsBoundedAtThreeAttemptsInTotal`).
- A stale and a future `expectedVersion` are handled the same and named in the message (`aStaleExpectedVersionIsAVersionConflictNamingTheCurrentVersion`, `aFutureExpectedVersionIsAlsoAVersionConflict`).
- The baseline contrast is explicit: the CRUD app accepts a stale `expectedVersion` (`CrudFlawTest.flaw2AStaleOrFutureExpectedVersionIsAccepted`, pinned flaw 2).

### Negative

- PREDICTED direction, not measured: under high contention on ONE member the number of repeated read-decide steps rises and so does the share of 409 answers; the bound of 3 attempts caps the work per request but can refuse a command that would have fit. This prediction would be wrong if conflicts are rare in the real access pattern (a wallet rarely has twelve concurrent writers). BLANK measurement.
- The jdbc append is serialised by one advisory lock across ALL members (17 section 8 item 3): correct and simple, and a throughput ceiling. The version check therefore rarely sees a conflict inside PostgreSQL between two appends that were already inside their transactions; conflicts show up between the handler's load and the append.
- The first command of a member ("earn" on an empty stream) with `expectedVersion` other than 0 conflicts (`anEarnWithAnExpectedVersionOnAnEmptyStreamMustSayZero`): a client must know that 0 means "no events yet".
- Known defect 21 (item 21): `/lab/reset` does not block concurrent commands; a command racing a reset may land on either side of it. The lab is meant for one operator.
- The retry cannot repair a command whose client-chosen `expectedVersion` was right a moment ago; the client has to re-read and re-send (a new decision on its side).

## Validation

All PREDICTED, none run.

- Handler (over the fake `WalletFakeEventStore` and the test's nested `ContendedStore`, which can conflict N times, append a `rival` event between the handler's load and its append, and hide the next command lookup): `WalletCommandHandlerPlainTest` (`withoutAnExpectedVersionAConflictIsRetriedAndThenSucceeds`, `theRetryIsBoundedAtThreeAttemptsInTotal`, `aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`, `withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry`, `aMatchingExpectedVersionIsAccepted`, `theVersionCheckComesBeforeTheBalanceRule`, `theMemberCheckComesBeforeTheVersionCheck`). Check C-08, C-18.
- Store: `InMemoryEventStorePlainTest` (`conflictCarriesTheActualCurrentVersion`, `concurrentWritersOnOneMemberProduceContiguousVersionsAndGapFreePositions`); PostgreSQL-gated `JdbcEventStoreAdapterTest` (`conflictCarriesTheActualVersionAndStoresNothing`, `theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence`, `concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict`) and `EventSourcedJdbcBehaviourTest.theUniqueConstraintLetsExactlyOneOfManyConcurrentWritersWinAVersion` (skipped without PostgreSQL; verify on the Mac, C-14).
- Through HTTP: `EventSourcedBehaviourTest` (`staleAndFutureExpectedVersionsAreRejectedAndTheRightOneSucceeds`, `expectedVersionZeroCreatesTheStreamAndOneDoesNot`, `parallelRedeemsKeepTheBalanceNonNegativeAndTheVersionsContiguous`, `parallelCommandsWithTheSameExpectedVersionLetExactlyOneWin`); contract `EventSourcingContract` (`staleAndFutureExpectedVersionsAnswer409VersionConflictNamingTheCurrentVersion`, `expectedVersionIsJudgedAfterTheMemberLookupAndBeforeTheDomainRule`, `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin`), and `LedgerContract.twelveParallelRedeemsOfThirtyFromOneHundredKeepTheBalanceNonNegative` in both apps.
- Scenario S08-04 (22 assertions): `expectedVersion` 5 on a stream at version 2 gives 409, the right version succeeds, 12 parallel redeems satisfy the invariant, `/lab/events` shows contiguous versions, `/lab/reconcile` is consistent; the CRUD contrast accepts the stale value. The burst is released through a barrier file with a bounded wait; no sleep decides the result.

| Measurement (BLANK until run) | Value |
|---|---|
| S08-04: how many of 12 parallel redeems answered 201, 422, 409 | blank |
| Share of 409 for commands without `expectedVersion` under 12 writers on one member | blank |
| Attempts used per successful command under contention (handler counter does not exist: not measurable without code change) | blank |

## Related known defects

17 section 8 items 3, 9, 21, 22 (all OPEN). Item 2 for the baseline contrast: the CRUD app has no lost update in memory because of its lock, but also no version check at all.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 protecting an invariant: optimistic locking row, D-05 isolation levels), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md).
- Documents: [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [WalletCommandHandler](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java), [VersionConflictException](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/VersionConflictException.java), [AppendOutcome](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/AppendOutcome.java), [EventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/EventStore.java), [InMemoryEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java), [JdbcEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java), [WalletRules](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletRules.java).
- Tests and scenario: [WalletCommandHandlerPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java), [WalletFakeEventStore](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletFakeEventStore.java), [InMemoryEventStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java), [JdbcEventStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcedJdbcBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [S08-04](../../scenarios/S08-04.sh).
