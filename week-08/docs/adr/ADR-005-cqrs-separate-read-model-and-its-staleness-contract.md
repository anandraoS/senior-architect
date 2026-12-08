# ADR-005: CQRS: a strongly consistent wallet by replay, an eventually consistent read model, and a staleness contract the client can see

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `WalletQueryServicePlainTest` 21, `ProjectionServicePlainTest` 23, `InMemoryReadModelStorePlainTest` 7, `EventSourcedBehaviourTest` 36, the contract suites `LedgerContract` 43 and `EventSourcingContract` 32, `CrudFlawTest` 10, and scenario S08-05 (43 assertions).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-013](ADR-013-time-travel-queries-as-of-version.md).

## Context

Writing a fact and answering questions about the facts are different jobs. The command side needs the exact current state of ONE wallet to decide; the query side wants cheap, shaped answers over many wallets ("show me the history of M1 with the balance after each line"). If one model must serve both, either the writes carry the burden of every read shape, or the reads replay the log on every request.

CQRS (command query responsibility segregation) separates them: the write side is the event stream; the read side is a model built from the events by a projector, shaped for queries, and allowed to be a little behind.

Kid-friendly picture: the notebook (events) is the truth and only the teacher writes in it. The class poster on the wall (read model) is a neat copy that a helper updates after lunch. If you want to know right now, ask the teacher to add up your lines (`/wallet`). If a quick look at the poster is enough, read it, and the poster has a sticker saying how many lines it has read so far and how many exist (`asOfVersion`, `headVersion`, `stale`).

### Functional requirements

- `GET /api/v1/members/{id}/wallet` is STRONGLY consistent: snapshot plus tail events, or a full replay, never the read model; body `{"memberId","balance","version"}`.
- `GET /api/v1/members/{id}/balance` is read from the READ MODEL: `{"memberId","balance","asOfVersion","headVersion","stale"}` where `asOfVersion` is the last version projected, `headVersion` the current event-store version and `stale` is `asOfVersion < headVersion`. A member with events but nothing projected yet answers balance 0, `asOfVersion` 0, `stale` true.
- `GET /api/v1/members/{id}/history` is read from the read model: `{"memberId","asOfVersion","headVersion","stale","entries":[{"version","eventId","type","points","reason","recordedAt","balanceAfter"}]}` ordered by version; upcast events show `reason` `LEGACY`.
- `GET /api/v1/members` lists every member with at least one event, from the event store.
- Spec scenario "delayed projection visibly stale, then catches up": with the projector paused, an earn is visible at once in `/wallet` and invisible in `/balance` (`stale` true, `lagEvents` above 0 in `/lab/projection/status`); after resume the read model catches up within a bounded wait (scenario S08-05, part A automatic and part B `--projection manual` driven by `step`).
- The CRUD baseline answers the same paths from one row: `asOfVersion` equals `headVersion` equals the transaction count and `stale` is always false.

### Non-functional requirements

- The staleness must be VISIBLE in the body, not hidden: a client that cannot tolerate old data has the information to decide.
- The read model must never be the input of a decision: the command handler loads state through `WalletQueryService.currentState`, never from the read model.
- A client that needs its own write must use `/wallet` or poll `/balance` until `stale` is false; the contract suites poll with a bound (5 s, 25 ms steps).

### Constraints

- The read model has two tables: a wallet row per member (balance, last version) and history rows keyed by `(member_id, version)`. The projector never reads the event store beyond the event it was given ([ADR-006](ADR-006-pull-based-projector-with-checkpoint.md)).
- The read side is eventually consistent by construction: the lag is bounded by the poll interval plus processing time, not by a guarantee (17 section 8 items 4 and 18).

## Decision

1. Two read paths with two consistency levels, named in the code.
   - Strong: `QueryController.wallet` calls `WalletQueryService.currentState` (or `stateAsOf` for time travel, [ADR-013](ADR-013-time-travel-queries-as-of-version.md)). The same method serves the command handler. A snapshot only shortens the replay ([ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md)).
   - Eventual: `QueryController.balance` and `history` read `ReadModelStore`, filled by `ProjectionService` from the events ([ADR-006](ADR-006-pull-based-projector-with-checkpoint.md)).
2. The staleness contract. `balance` reads the projection FIRST and the head AFTER (the head only grows), so `asOfVersion` can never exceed `headVersion`. `history` takes `asOfVersion` from its own last row, so entries and `asOfVersion` always describe the same state. `stale` is the comparison `asOfVersion < headVersion`; there is no timestamp-based staleness.
3. The read model is written atomically per event: `ReadModelStore.append` inserts the history row and moves the wallet row (balance and last version) together; a second row for the same `(member, version)` is refused with `StoreException`, never silently overwritten. In PostgreSQL this is one transaction over `history_view` and `wallet_view`.
4. Members that do not exist (no events) and ids that do not match `^M[0-9]{1,6}$` answer 404 `member_not_found` on every query.
5. The lab can make the lag visible and controllable: `POST /lab/projection/pause`, `resume`, `step?max=N` (also while paused, and the only way to project in `manual` mode) and `GET /lab/projection/status` with `lagEvents = headPosition - checkpoint`, never below 0.

### Which read to use (guidance for clients)

| Need | Use | Why |
|---|---|---|
| Show the member their balance right after their own write | `/wallet` | Strong: replay of the stream; cost grows with the events since the last snapshot |
| A dashboard or a list where a few milliseconds of lag are fine | `/balance`, `/history` | Cheap read of precomputed rows; carries `stale` |
| Support wants to see the lines with the running balance | `/history` | `balanceAfter` per entry, computed by the projector |
| What was the balance at version 1 | `/wallet?asOfVersion=1` | Time travel by replay; the read model only knows the present |
| Is the read model trustworthy | `/lab/reconcile` | Full replay compared with the read model ([ADR-008](ADR-008-projection-rebuild-and-reconciliation.md)) |

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. One model, CRUD (the baseline) | Yes | Always consistent, nothing to lag, nothing to rebuild; the cost is the missing history and the other flaws of [ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md). Right when read and write shapes are the same. |
| B. Event sourcing with NO separate read model (every read replays) | Yes | No staleness, no projector. Rejected: `/history` with `balanceAfter` for every entry and any cross-member query would replay streams on every request; works for one wallet, not as a pattern. Right for a tiny system. |
| C. Synchronous projection in the same transaction as the append (read model updated before the command returns) | Yes | Removes staleness for the same store. Couples write latency and write failure to the read model; in memory it would be trivial, in PostgreSQL it enlarges the transaction held under the advisory lock. Right when read-your-writes everywhere matters more than write latency (matrix D-15: do NOT choose CQRS when read-your-writes is required everywhere and lag is unacceptable). |
| D. Asynchronous read model with a visible staleness contract (chosen) | Yes | Read side scales and changes shape separately; the lag is reported, not hidden. Cost: two models to keep aligned, clients must understand `stale`. |
| E. Read-your-writes with a version token (the client passes the version it wrote; the server waits or redirects until the read model reaches it) | Yes | Gives a precise read-after-write without making all reads strong. Not built; a natural next step using the existing `asOfVersion`. Right when clients are many and polling is wasteful. |
| F. A cache in front of replay | Yes | A cache is a read model without a contract. Rejected: no reconciliation, no stale flag. |

Selection criteria, in order: (1) a decision never uses stale data, (2) the lag is visible to the client, (3) the read model can be thrown away and rebuilt, (4) the strong read is still available for the one question that needs it.

## Consequences

### Positive

- The three behaviours are observable and tested: strong read is current while the read model waits (`walletIsStronglyConsistentWhileTheReadModelWaitsForTheProjector`), a paused projection makes `/balance` stale while `/wallet` stays strong (contract `aPausedProjectionMakesTheBalanceStaleWhileTheWalletStaysStrong`), and a step catches up (`pausedProjectionIsVisiblyStaleAndTheStepCatchesUp`).
- A projection that is merely behind is `lagging` in `/lab/reconcile` and is NOT a problem (`aProjectionBehindTheHeadIsLaggingAndNotAProblem`).
- The baseline contrast is concrete: a single balance row, `stale` always false (`CrudFlawTest.flaw5TheBalanceIsUpdatedInPlaceSoThereIsNoProjectionAndNothingIsEverStale`).
- The read-model code never makes a decision, so a wrong read model cannot corrupt the events: the worst case is a rebuild.

### Negative

- Known defect 18 (17 section 8 item 18): a client that reads `/balance` right after a write may see the old balance by design. Clients that need their own write use `/wallet` or poll.
- Known defect 4 (item 4): the projector is pull based; the lag is up to the poll interval (default 100 ms, range 10..5000 ms) plus processing time. PREDICTED direction: under a burst of writes the lag grows with the backlog, then shrinks; BLANK measurement.
- The strong `/wallet` read does more work than a row read: a fold of the snapshot's tail, or of the whole stream when no snapshot exists. PREDICTED direction, no throughput claim between the two apps.
- Known defect 12 (item 12): a rebuild empties the read model first and refills it; while it runs, `/balance` and `/history` of existing members show an empty or partial read model (visibly `stale` true) and projection of new events waits for the projector lock.
- The staleness number is a version difference, not a time: a member with no new writes can be `stale` false forever, and a member with a poison event ([ADR-006](ADR-006-pull-based-projector-with-checkpoint.md)) can be stale for ever without any alarm (known defect 20, item 20).

## Validation

All PREDICTED, none run.

- Query side without Spring: `WalletQueryServicePlainTest` (`snapshotPlusTailEqualsTheFullReplay`, `aSnapshotAboveTheHeadIsIgnored`, `stateAsOfEachVersionIsTheFoldOfThoseEvents`, `fullReplayIgnoresAnyAndEverySnapshot`); read model: `InMemoryReadModelStorePlainTest` (`appendWritesTheHistoryRowAndMovesTheWalletRowTogether`, `historyIsOrderedByVersionWhateverTheInsertionOrder`, `aSecondRowForTheSameMemberAndVersionIsRefusedAndNothingChanges`); PostgreSQL-gated twin `JdbcReadModelStoreAdapterTest.appendWritesTheHistoryRowAndMovesTheWalletRowInOneStep` (verify on the Mac, C-14). Check C-18.
- Through HTTP: `EventSourcedBehaviourTest` (`walletIsStronglyConsistentWhileTheReadModelWaitsForTheProjector`, `historyHasTwoEntriesWithTheRunningBalance`, `pausedProjectionIsVisiblyStaleAndTheStepCatchesUp`, `stepWithAMaxAppliesAtMostThatManyEvents`); contract `LedgerContract` (`walletIsStronglyConsistentWithoutWaiting`, `balanceCatchesUpToTheStoryAndIsNotStale`, `historyListsBothEntriesInVersionOrderWithBalanceAfter`, `queryBodiesKeepTheContractFieldOrderInTheRawText`) and `EventSourcingContract` (`aPausedProjectionMakesTheBalanceStaleWhileTheWalletStaysStrong`, `stepWhilePausedCatchesUpAndReportsTheNumbersOfThatPassOnly`, `projectionStatusHasThePinnedShapeAndStartsAtZero`). Checks C-05, C-06, C-09.
- Scenario S08-05 (43 assertions: 17 automatic, 26 manual): while paused `/wallet` shows balance 100 version 1 and `/balance` shows balance 0, `asOfVersion` 0, `headVersion` 1, `stale` true; after resume a bounded wait ends with `stale` false.
- Scenario S08-01: after the catch-up `/balance` is 70, `asOfVersion` 2, `stale` false on both apps.

| Measurement (BLANK until run) | Value |
|---|---|
| Time from append to `stale` false at default poll 100 ms (one write) | blank |
| Maximum `lagEvents` seen during a burst of 100 earns | blank |
| `/wallet` (strong) versus `/balance` (read model) latency, same member, snapshot interval 5 | blank |

## Related known defects

17 section 8 items 4, 12, 18, 20 (all OPEN); item 1 applies: for a two-event domain the read model is more structure than the questions need.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15 state model), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (CQRS, projection and snapshot rows), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md), [README.md](README.md).
- Source: [QueryController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/QueryController.java), [WalletQueryService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java), [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [ReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/ReadModelStore.java), [InMemoryReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStore.java), [JdbcReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStore.java), [LedgerController](../../apps/crud/src/main/java/com/senior/coinledger/crud/web/LedgerController.java).
- Tests and scenario: [WalletQueryServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java), [InMemoryReadModelStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStorePlainTest.java), [JdbcReadModelStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStoreAdapterTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java), [S08-05](../../scenarios/S08-05.sh), [S08-01](../../scenarios/S08-01.sh).
