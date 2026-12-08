# ADR-006: A pull-based projector: a polling worker reads "everything after my checkpoint", applies it under one lock and stores how far it got

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `ProjectionServicePlainTest` 23, `ProjectionWorkerPlainTest` 13, `InMemoryStoresMiscPlainTest` 5, the PostgreSQL-gated `JdbcSnapshotAndCheckpointAdapterTest` 7, `EventSourcedBehaviourTest` 36, and scenarios S08-05 (43 assertions), S08-06 (31) and S08-10 (51, needs PostgreSQL).
- Date: 2026-12-08 (generation date).
- Dependencies that could not be verified: the PostgreSQL commit-order guarantee that makes a checkpoint on `position` safe (checks C-14, C-15; 17 section 8 items 9 and 22). Verify on the Mac.
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md).

## Context

After a command appends an event, something must update the read model ([ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md)). That something is the projector. Three questions decide its design: who starts the work (the writer pushes, or the projector pulls), how does it remember how far it got, and what happens when it stops in the middle.

Kid-friendly picture: the helper who updates the class poster does not wait to be called after every line the teacher writes. Every now and then she walks to the notebook, opens it at her bookmark (the checkpoint), copies every new line onto the poster, and moves the bookmark to the last line she copied. If she falls asleep halfway, she wakes up at the old bookmark and copies a few lines twice; so copying a line must be harmless the second time ([ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md)).

### Functional requirements

- The projector reads events in global position order, at most `coinledger.projection.batch` (default 100, range 1..1000) per pass, applies them to the read model, and records the position of the last event it delivered in a named checkpoint (`wallet-projection`).
- The automatic worker polls every `coinledger.projection.poll-ms` (default 100, range 10..5000) in mode `auto`; in mode `manual` no worker thread exists and only `POST /lab/projection/step?max=N` (default 1000, range 1..1000) projects. `step` is allowed in every mode, also while paused, and answers `{"applied","heldOutOfOrder","duplicatesIgnored","checkpoint","headPosition"}` for THAT pass only.
- `pause` and `resume` stop and restart applying events (the read model becomes visibly stale while paused); in `manual` mode they only flip the flag.
- The checkpoint survives a restart in jdbc mode (table `projector_checkpoint`): after a stop and start no event is projected twice and the history has no duplicates (scenario S08-10).

### Non-functional requirements

- Every projector operation (step, deliver, rebuild, status, reset) takes ONE `ReentrantLock` in `ProjectionService`, so the worker thread, the lab endpoints and the tests never interleave.
- A pass that fails halfway must keep the checkpoint of the events already delivered; a re-delivery would only be ignored as a duplicate.
- The thread is started and stopped by the composition root, never in a constructor; it is a daemon; `stop()` interrupts and joins with a bound of 2000 ms.
- `pause()` is exact: once it has returned, no pass is running and no later pass can start, so a write that follows the pause cannot be projected by a pass that had already passed the flag check (bounded wait of 2000 ms so a long rebuild cannot hang the caller).

### Constraints

- The projector never reads the event store beyond the event it was given and the checkpoint: the balance after an event is the previous projected balance plus or minus its points.
- No broker, no outbox, no change-data-capture in this week (17 section 8 item 4; the transactional outbox is Week 10, brokers Week 11).

## Decision

1. PULL, not push. `ProjectionService.step(max)` takes the lock, reads the checkpoint, calls `EventStore.readAfter(checkpoint, max)`, delivers each event in order (`deliverLocked`, [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md)) and, in a `finally` block, sets the checkpoint to the position of the last event delivered, so a delivery that throws still leaves the checkpoint at the delivered prefix.
2. The loop is `ProjectionWorker.loop`: a daemon thread named `coinledger-projection` that runs `runOnce()` (not paused: `service.step(batch)`; a `RuntimeException` is counted in `failures()` and swallowed), calls an optional iteration hook (for tests; a throwing hook never kills the loop), and sleeps `pollMillis`. `runOnce()` holds `passLock` for the length of one pass, which is what makes `pause()` exact.
3. Wiring. `ServiceWiring.projectionWorker` builds the worker in BOTH modes (so the lab can pause and resume it); `ProjectionWorkerLifecycle` (a `SmartLifecycle`) starts the thread only when `coinledger.projection.mode` is `auto` and stops it on shutdown, so the web server already answers when the projector starts and the projector is gone before the stores are released.
4. Checkpoint store port: `CheckpointStore.get(name)` (0 when unknown), `set(name, position)`, `reset()`; adapters `InMemoryCheckpointStore` and `JdbcCheckpointStore` (table `projector_checkpoint(name text primary key, position bigint not null)`).
5. The order of writes inside a pass is: read-model row (atomic per event) first, checkpoint after the pass. A crash between them leaves the read model AHEAD of the checkpoint; the next pass re-reads those events and counts them as `DUPLICATE_IGNORED`. At-least-once delivery with an idempotent receiver, not exactly-once.
6. Why a position checkpoint is safe in PostgreSQL: appends are serialised by an advisory lock so the order of commits equals the order of positions; otherwise a projector polling `position > checkpoint` could skip an event whose transaction commits late ([ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md)). Gaps in positions are harmless to the poll.
7. `ProjectionService.status` reports `lagEvents = max(0, headPosition - checkpoint)`; `GET /lab/projection/status` adds mode, paused, the cumulative counters (`applied`, `duplicatesIgnored`, `outOfOrderHeld`, `heldNow`, `rebuilds`). The worker's `failures()` counter exists but is NOT part of that body (17 section 8 item 20).

### What the loop looks like in time (ILLUSTRATIVE)

Checkpoint 0, head 2 (the story). Pass 1 reads positions 1 and 2, applies `EV-000001` (version 1, balance 100) and `EV-000002` (version 2, balance 70), sets the checkpoint to 2. Pass 2 reads nothing and changes nothing. `/lab/projection/status` then shows checkpoint 2, `headPosition` 2, `lagEvents` 0, `applied` 2. If the process dies after the read-model row of `EV-000002` was written but before the checkpoint was set to 2, the next pass re-reads position 2, finds version 2 not above the last projected version, and ignores it.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Pull: poll after a checkpoint (chosen) | Yes | The projector owns its pace and its position; trivially restartable; no event can be lost between "append" and "notify" because the log is the queue. Cost: latency up to the poll interval, idle polling, and a lag that is not a guarantee. |
| B. Push: the command handler publishes the event to the projector after the append | Yes | Lower latency, no polling. If the process dies between the append and the publish, the read model never learns of the event unless a catch-up pull also exists. Right as an optimisation on top of a pull (not built). |
| C. Transactional outbox or change-data-capture feeding a broker | Yes | The production pattern for several consumers and several services; atomic with the append, replayable. Needs a broker and an outbox relay (Weeks 10 and 11). Not built (17 section 8 item 4). |
| D. Synchronous projection in the append transaction | Yes | No lag, no checkpoint at all. Couples the write latency and failure to the read model ([ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md) option C). Right when read-your-writes is required everywhere. |
| E. PostgreSQL `LISTEN/NOTIFY` as a wake-up with the pull as the fallback | Yes | Cuts idle polling and latency; the notification is only a hint and a lost one costs one poll interval. Not built; a natural next step. |
| F. One projector per member or per partition, in parallel | Yes | Scales the read side. One member's events must stay in order, so partitioning by member is natural. Not built; a single worker and one lock are enough for a lab and keep the lab commands exact. |

Selection criteria, in order: (1) no event can be missed, (2) restart-safe, (3) a bounded, testable loop with no sleep-based test, (4) simple enough to read in one sitting, (5) latency is visible and tunable, not promised.

## Consequences

### Positive

- The checkpoint is the only state the loop needs to restart; nothing in the writer knows the projector exists.
- Testability without timing: one iteration is `runOnce()` (no thread, no sleep) and `step(max)` is available over HTTP, so the stale-then-catch-up scenario never depends on a sleep (`runOnceProjectsWithoutAThread`, `runOnceWhilePausedDoesNothingUntilResumed`, `pauseAndResumeOnlyFlipTheFlagWhenNoThreadExists`).
- Pause is exact (`pauseWaitsForAPassThatIsAlreadyRunningAndNoLaterPassStarts`) and the loop survives a failing pass and a throwing hook (`aFailingPassDoesNotKillTheLoop`, `aThrowingHookDoesNotKillTheLoop`).
- The prefix rule keeps progress on failure (`aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix`).

### Negative

- Known defect 4 (17 section 8 item 4): the read model lags by up to the poll interval plus processing time and nothing is pushed. PREDICTED direction: lower `poll-ms` lowers the typical lag and raises idle load; a larger batch raises catch-up throughput and the time the projector lock is held. BLANK measurement.
- Known defect 20 (item 20): a worker pass that throws is counted and swallowed, the failure count is not exposed in the lab status, and `rebuild()` increments `applied`, so the counter is not a count of distinct events.
- A POISON EVENT (one that cannot be applied, for example one `EventSerde` refuses) stalls the projector for everything behind it: `step` throws before moving past it, the checkpoint stays at the delivered prefix, and the next pass reads the same event again, for ever. There is no dead-letter, no skip and no alarm except `lagEvents` growing. This follows from the code and the test above; it is not in the brief's defect list (reported).
- Known defect 12 (item 12): held out-of-order events live in memory only; after a restart they are re-read from the checkpoint, which is correct for the poller but not for events that were only injected. A rebuild takes the projector lock for the whole replay, so projection pauses during it.
- Injected events do not move the checkpoint: a later `step` re-reads them and counts them as `DUPLICATE_IGNORED` (known, the tests account for it).
- Known defect 21 (item 21): `resetAll` runs the store resets under the projector lock so no pass can write an old checkpoint into a new world, but it does not block concurrent commands.
- PostgreSQL commit order: the argument that a position checkpoint is safe rests on the advisory lock, never executed here (items 9, 22).

## Validation

All PREDICTED, none run.

- `ProjectionServicePlainTest` (`stepAppliesEventsInOrderAndAdvancesTheCheckpoint`, `stepOnAnEmptyStoreDoesNothing`, `stepRespectsMaxAndContinuesFromTheCheckpoint`, `interleavedMembersAreProjectedIndependently`, `deliverDoesNotMoveTheCheckpoint`, `aNewProjectorResumesFromTheStoredCheckpointWithoutReapplying`, `statusReportsLagAndPassesModeAndPausedThrough`, `lagIsNeverNegative`, `aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix`, `concurrentStepsNeverInterleaveBecauseOfTheSingleLock`, `resetAllHoldsTheProjectorLockWhileTheStoresAreCleared`, `resetAllClearsTheStoresAndTheProjectorStateAndTheNewWorldProjectsFromPositionOne`). Check C-18.
- `ProjectionWorkerPlainTest` (`theThreadProjectsEventsAndStopEndsIt`, `pauseKeepsTheReadModelStaleUntilResume`, `startingTwiceKeepsOneThreadAndOneStopEndsIt`, `aStoppedWorkerCanBeStartedAgain`, `stopWithoutStartReportsStopped`, `constructorRefusesNonPositiveBatchAndPollInterval`, `aFailingPassIsCountedAndTheNextOneSucceeds`).
- Checkpoint store: `InMemoryStoresMiscPlainTest` (`checkpointIsZeroWhenUnknownAndSetReplacesIt`, `checkpointNamesAreIndependentAndResetClearsAll`); PostgreSQL-gated `JdbcSnapshotAndCheckpointAdapterTest` (`checkpointIsZeroWhenUnknownAndSetReplacesIt`, `checkpointNamesAreIndependentAndResetClearsThem`; skipped without PostgreSQL, verify on the Mac, C-14).
- Through HTTP: `EventSourcedBehaviourTest` (`pausedProjectionIsVisiblyStaleAndTheStepCatchesUp`, `pauseAndResumeFlipTheFlagAndTheInfoShowsIt`, `stepWithAMaxAppliesAtMostThatManyEvents`, `stepRejectsAMalformedMaxAndAppliesNothing`); contract `EventSourcingContract` (`pauseAndResumeShowInInfoAndStatusAndAResetClearsThePause`, `stepWhilePausedCatchesUpAndReportsTheNumbersOfThatPassOnly`, `projectionStatusHasThePinnedShapeAndStartsAtZero`). Checks C-05, C-09.
- Scenario S08-05: automatic worker paused then resumed with a bounded wait, and `--projection manual` driven by `step` (also `step?max=1`); S08-10 (PostgreSQL, exits 2 without it): events and the checkpoint survive a stop and start, no event is projected twice (UNVERIFIED, C-15).

| Measurement (BLANK until run) | Value |
|---|---|
| Lag (append to projected) at `poll-ms` 100, 10 and 1000 for one write | blank |
| Events per second the projector applies with `batch` 100 on memory storage | blank |
| Events per second the projector applies on PostgreSQL | blank |

## Related known defects

17 section 8 items 3, 4, 9, 12, 20, 21, 22 (all OPEN). Item 3 (the single advisory lock) is the price of a safe position checkpoint.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15, D-06 messaging approach), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md). Week 10 (transactional outbox) and Week 11 (brokers) are the next lessons; Week 07 built the in-process event bus this week builds on ([../../../week-07/README.md](../../../week-07/README.md)).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [ProjectionWorker](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionWorker.java), [ProjectionWorkerLifecycle](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/ProjectionWorkerLifecycle.java), [ServiceWiring](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/ServiceWiring.java), [CheckpointStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/CheckpointStore.java), [InMemoryCheckpointStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryCheckpointStore.java), [JdbcCheckpointStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcCheckpointStore.java), [StepResult](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/StepResult.java), [ProjectionStatus](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionStatus.java).
- Tests and scenarios: [ProjectionServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java), [ProjectionWorkerPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionWorkerPlainTest.java), [InMemoryStoresMiscPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryStoresMiscPlainTest.java), [JdbcSnapshotAndCheckpointAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [S08-05](../../scenarios/S08-05.sh), [S08-06](../../scenarios/S08-06.sh), [S08-10](../../scenarios/S08-10.sh).
