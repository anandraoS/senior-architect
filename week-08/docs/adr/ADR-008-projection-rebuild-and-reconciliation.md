# ADR-008: Derived data can be thrown away: reconcile every member against a full replay, and heal the read model by rebuilding it from the events

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `ReconciliationServicePlainTest` 15, `ProjectionServicePlainTest` 23, `EventSourcedBehaviourTest` 36, the contract suite `EventSourcingContract` 32, `CrudFlawTest` 10, and scenarios S08-07 (31 assertions), S08-09 (30) and S08-11 (23).
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md).

## Context

Derived data goes wrong: a projector bug, a bad deployment, a hand edit in the database, a snapshot written from a bad state. In a CRUD ledger there is one number and one history list, and when they disagree nobody can say which one is right. In an event-sourced ledger the events are the designated truth, so a disagreement has an answer: recompute from the events and compare.

Two separate abilities are needed. DETECT: prove, or disprove, that the read model and the snapshots agree with the events (reconciliation). HEAL: rebuild the derived data from the events (rebuild). Rebuilding is also how a read model gets a new shape, and how upcasting ([ADR-010](ADR-010-event-schema-evolution-with-upcasters.md)) is exercised across the whole history.

Kid-friendly picture: the poster on the wall might have a typo. To check, you read the whole notebook for each child, add up the lines, and compare with the poster (reconcile). If the poster is wrong you do not argue with it: you erase the poster, put the bookmark back at the first page and copy the whole notebook again (rebuild). The notebook cannot be wrong in this game, because it is the one thing everybody agreed is the truth.

### Functional requirements

- `GET /lab/reconcile` answers `{"consistent":true,"members":[{"memberId","headVersion","replayBalance","projectionVersion","projectionBalance","lagging":false,"snapshotVersion":null,"snapshotBalance":null,"ok":true,"problems":[]}]}` ordered by member. `replayBalance` is the balance from a FULL replay of the stream, never through a snapshot, because the snapshot is one of the things being checked.
- Problems (each adds one text and sets `ok` false): the projection is at the head version but its balance differs from `replayBalance`; the history rows (up to the version the wallet row claims) do not add up to the projection balance; the snapshot's balance differs from the replay balance AT the snapshot's version; the snapshot's version is greater than the head version; the projection's version is ahead of the head; the stream cannot be replayed (an unreadable event is reported as a problem instead of failing the report). A projection merely BEHIND the head is `lagging` true and NOT a problem. `consistent` is true when every member is `ok`.
- `POST /lab/projection/corrupt?member=M1&balance=999` overwrites the balance of the member's wallet row in the read model (history untouched) so reconciliation has something to find (404 `member_not_found` without a wallet row). `POST /lab/snapshot/corrupt` does the same for a snapshot ([ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md)).
- `POST /lab/projection/rebuild` answers `{"replayed":N,"members":M}`: under the projector lock it clears the read model, the checkpoint and the held events, then replays the whole event store in position order in batches of `coinledger.projection.batch`, sets the checkpoint to the last position read, and counts as one rebuild.
- Spec scenario "rebuild projection and evolve the event schema without losing history": after legacy events are appended through the lab and the projection is rebuilt, the raw stored rows are unchanged, and wallet, history (`reason` `LEGACY`) and the rebuilt projection all include them (scenario S08-09).

### Non-functional requirements

- Reconcile must not raise false alarms while the projector runs. `ReconciliationService.reconcileMember` therefore reads the derived data (wallet row, history, snapshot) BEFORE it loads the stream: the projection can then only be behind the replay, never ahead of it. History rows above the wallet row's version are ignored in the sum for the same reason.
- Reconcile must be able to report a problem and still finish: an unreadable event is a problem text for that member, and one bad member makes the report inconsistent without hiding the others.
- Rebuild must not depend on previous read-model state: it clears first and replays from position 0, and it must reach the same state as the original projection (`rebuildProducesTheSameReadModelAsTheOriginalProjection`).

### Constraints

- Cost: every `reconcile` call replays every stream in full, O(total events): fine for a lab, wrong for load (17 section 8 item 13).
- A rebuild holds the one projector lock for the whole replay, so projection pauses during it, and the read model is empty or partial while it runs (17 section 8 item 12).

## Decision

1. Events are the reference. `ReconciliationService.reconcile()` takes every member that has at least one event, ordered by numeric id then text, and for each does a full replay (`serde.toDomain` and `WalletState.apply` over `EventStore.loadStream(member, 0)`), recording the balance at every version.
2. Checks per member, in this order: an event that cannot be replayed (a problem naming the version and the exception class, and the replay stops there); projection version ahead of the head (problem); projection at the head with a different balance (problem); history rows that do not sum to the projection balance, with an unknown type also a problem; snapshot version above the head (problem), a snapshot version that cannot be checked against the replay (problem), a snapshot balance different from the replay balance at the snapshot's own version (problem). `lagging` is `projectionVersion < headVersion`.
3. The report is an observation, not a repair: it changes nothing. Repair is a separate, explicit operator action: `POST /lab/projection/rebuild` for the read model; `POST /lab/snapshot/delete?member=M1` or `?member=all` for snapshots (the next interval writes a fresh one).
4. `ProjectionService.rebuild()` does, under the lock: `readModel.clear()`, `checkpoints.set(name, 0)`, `held.clear()`, then loops `events.readAfter(cursor, rebuildBatch)` delivering each event through the same `deliverLocked` as the live path, so the live path and the rebuild path cannot drift apart. In a `finally` block it sets the checkpoint to the last position read, then increments `rebuilds`. `applied` is incremented by the replayed events too (17 section 8 item 20).
5. Events are never touched by either operation: the read model is derived from the events, and the corruption endpoint only edits derived rows.

### Worked examples (ILLUSTRATIVE)

Example 1, a clean system: `M1` has three events (earn 100, redeem 30, earn 20). After the projection caught up, reconcile answers `consistent` true, `replayBalance` 90, `projectionBalance` 90, `projectionVersion` 3, `lagging` false, `problems` empty.

Example 2, corruption and cure (the S08-07 story): `POST /lab/projection/corrupt?member=M1&balance=999` sets the wallet row balance to 999 while the history rows stay as they were. `/balance` now answers 999. Reconcile flags `M1`: the projection balance 999 differs from the replay balance 90 at head version 3, and the history rows add up to 90 but the projection balance is 999 (two problems for one wound). `POST /lab/projection/rebuild` answers `{"replayed":3,"members":1}`; reconcile is consistent again and `/history` is unchanged.

Example 3, lag is not damage: the projector is paused, `M1` earned 100 and nothing is projected. Reconcile reports `projectionVersion` 0, `headVersion` 1, `lagging` true, `ok` true.

Example 4, the CRUD contrast: after `POST /lab/edit-transaction?member=M1&version=1&points=500` the baseline's `/lab/consistency` answers `consistent` false with one violation naming `M1` (balance 70 versus the signed sum of its rows 470). Nothing records which side is right and there is no rebuild: `POST /lab/projection/rebuild` answers 404 `not_found`. Any repair is a guess (S08-07, S08-11).

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Reconcile by full replay, heal by rebuild (chosen) | Yes | Simple, exact, one source of truth, and the same replay code path as the live projector. Cost: O(total events) per reconcile and a stop-the-projector rebuild. Right at lab scale and as a periodic audit job. |
| B. Trust the read model, no reconciliation | Yes | Cheapest. A damaged read model would be discovered by a customer. Right for a read model that is cheap to be wrong. |
| C. Verify continuously inside the projector (a running checksum or a per-event hash chain) | Yes | Catches damage early and also an edited EVENT, which option A cannot see (the events are the reference). Not built; a hash chain over the stream would also make immutability checkable, not only conventional. |
| D. Rebuild into a shadow read model and swap when caught up (blue-green projection) | Yes | The production answer: readers never see an empty read model and projection of new events continues. Not built (17 section 8 item 12); option A is the smaller mechanism that shows the idea. |
| E. Sample a few members instead of all | Yes | Bounded cost, probabilistic. Right for a large system between full audits. |
| F. Database constraints and triggers that keep wallet and history in step | Partly | Prevent some drift inside one store; cannot prove that the read model agrees with the events, which live in another table. |

Selection criteria, in order: (1) the answer is exact and has a designated truth, (2) the check cannot raise a false alarm on a live system, (3) healing is one explicit action that uses the live code path, (4) no state that can drift again.

## Consequences

### Positive

- "Which side is right" has an answer, which the CRUD baseline cannot give (S08-07 and S08-11 contrast it with `/lab/consistency`).
- The check covers three derived things at once: projection balance, projection history, and snapshots (a wrong snapshot is found by comparing it with the replay at its own version: `aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt`, `anOlderCorrectSnapshotIsComparedAtItsOwnVersion`).
- A corrupted balance of a lagging projection is still caught by the history check (`aCorruptedBalanceOfALaggingProjectionIsStillCaughtByTheHistoryCheck`), and history rows that disagree with a correct balance are caught too (`historyRowsThatDoNotAddUpAreFlaggedEvenWhenTheBalanceIsRight`).
- Rebuild exercises every event through the upcasters, so a broken upcast surfaces as a loud failure, not as a quiet wrong balance (`legacyEventsAreUpcastWhileProjecting`, `legacyEventsAreUpcastForTheReplay`).

### Negative

- Known defect 13 (17 section 8 item 13): O(total events) per reconcile call.
- Known defect 12 (item 12): rebuild takes the projector lock for the whole replay; the read model is cleared first, so while it runs `/balance` and `/history` of existing members are empty or partial (visibly `stale` true for members that have events) and held events are dropped. PREDICTED direction: rebuild time grows linearly with the number of events and with the batch count; BLANK measurement.
- Known defect 20 (item 20): `rebuild()` increments `applied`, so the counter is not a count of distinct events.
- Known defect 19 and 10 (items 19, 10): reconcile finds a corrupted snapshot, but the snapshot writer can copy a corrupted snapshot forward until reconcile or a delete notices it; reconcile is not run automatically.
- Reconcile cannot detect a damaged EVENT: the events are the reference. Immutability is by convention and by the port, not by a hash chain (option C).
- Reconcile reports and does not repair; an operator has to act, and nothing schedules the check (a real system would run it as a job and alarm on `ok` false).
- Known defect 21 (item 21): a lab reset racing a rebuild or a command may land on either side; the lab is meant for one operator.

## Validation

All PREDICTED, none run.

- `ReconciliationServicePlainTest` (`aFullyProjectedMemberIsOk`, `aProjectionBehindTheHeadIsLaggingButNotAProblem`, `aMemberThatWasNeverProjectedIsLaggingWithBalanceZero`, `aCorruptedBalanceAtTheHeadIsFlaggedAndARebuildHealsIt`, `aCorruptedBalanceOfALaggingProjectionIsStillCaughtByTheHistoryCheck`, `historyRowsThatDoNotAddUpAreFlaggedEvenWhenTheBalanceIsRight`, `aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt`, `aSnapshotAboveTheHeadIsFlagged`, `aStreamThatCannotBeReplayedIsReportedAsAProblemInsteadOfFailingTheReport`, `oneBadMemberMakesTheWholeReportInconsistentButNotTheOthers`). Check C-11, C-18.
- `ProjectionServicePlainTest` (`rebuildClearsTheReadModelAndReplaysEverythingInBatches`, `rebuildOfAnEmptyStoreIsHarmless`, `rebuildDropsHeldEventsBecauseTheyAreReadAgainFromTheStore`, `legacyEventsAreUpcastWhileProjecting`).
- Through HTTP: `EventSourcedBehaviourTest` (`corruptThenReconcileFlagsTheMemberAndRebuildHealsIt`, `aProjectionBehindTheHeadIsLaggingAndNotAProblem`, `corruptOfAMemberWithoutAWalletRowIsNotFound`, `rebuildOfAnEmptyStoreReplaysNothingAndCountsOneRebuild`, `reconcileDescribesAConsistentProjectionWithAllItsFields`, `legacyEventsAreUpcastOnReadAndTheStoredRowsNeverChange`); contract `EventSourcingContract` (`rebuildProducesTheSameReadModelAsTheOriginalProjection`, `aCorruptReadModelIsFlaggedByReconcileAndHealedByRebuild`, `reconcileHasThePinnedShapeForCaughtUpMembers`, `aLaggingProjectionIsNotAReconcileProblem`, `aCorruptSnapshotIsFlaggedByReconcileAndHealedByDeletingIt`). Checks C-11, C-12, C-13.
- Baseline contrast, pinned: `CrudFlawTest.flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`. Check C-16.
- Scenario S08-07 (31 assertions: 21 event-sourced, 10 CRUD): clean reconcile, corruption to 999, flagged, rebuild, consistent, history unchanged, status shows the rebuild; `corrupt` for `M9` without a wallet row answers 404; the CRUD edit, drift, and a 404 for a rebuild. Scenario S08-09 (30 assertions): the stored v1 rows are unchanged after the rebuild. Scenario S08-11: the one-line contrast in the comparison table.

| Measurement (BLANK until run) | Value |
|---|---|
| S08-07: `problems` texts reported for the corrupted member | blank |
| Rebuild duration for 10, 1000 and 100000 events (memory) | blank |
| Reconcile duration for the same numbers | blank |

## Related known defects

17 section 8 items 10, 12, 13, 19, 20, 21 (all OPEN); item 6 is related: rebuild reproduces a read model that still contains everything in the events, including data that a privacy request might want gone.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15: "recovery by replay and snapshots"), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (rebuild, lag, snapshot recovery), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md).
- Documents: [../04-CONCEPTS.md](../04-CONCEPTS.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [README.md](README.md).
- Source: [ReconciliationService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconciliationService.java), [ReconcileReport](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconcileReport.java), [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [RebuildResult](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/RebuildResult.java), [LabController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabController.java), [LedgerService](../../apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java) (the baseline's `consistency`).
- Tests and scenarios: [ReconciliationServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ReconciliationServicePlainTest.java), [ProjectionServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java), [S08-07](../../scenarios/S08-07.sh), [S08-09](../../scenarios/S08-09.sh), [S08-11](../../scenarios/S08-11.sh).
