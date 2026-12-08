# ADR-009: Snapshots are an optimisation, never a source of truth: saved best effort every N events, trusted only by a version check, verified by reconciliation

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-12 (snapshots are an optimisation only) is open (UNVERIFIED). The jdbc snapshot adapter was only read, never run against PostgreSQL (C-14, C-15): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 1, 10 and 19 (OPEN).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [ADR-013](ADR-013-time-travel-queries-as-of-version.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

### Business context

Every command of CoinLedger first loads the member's wallet state: the balance and the version, folded from the member's events (ADR-002). Think of a very long book and a bookmark: to know where you are you can read from page 1 every time, or you can open at the bookmark and read only the pages after it. A snapshot is the bookmark. The cost of loading grows with the stream: a member with 100,000 events would fold 100,000 payloads (each one parsed as JSON by `EventSerde`) before every single `earn` or `redeem`. The fixture stream of this week has two events, so the lab can only show the MECHANISM of a snapshot, not a speed-up (17 section 8 item 1).

The principle to protect: the events are the truth. A snapshot is a copy of a derived value (member, version, balance) kept next to the log. If the copy is lost the system must still be right; if the copy is wrong the system must be able to notice.

### Functional requirements (brief sections 3.3, 4.3 and 7)

- A snapshot is `(memberId, version, balance)`; one per member; saving replaces the previous one.
- With `coinledger.snapshot.every=N` (default 5, range 0..1000, 0 turns automatic snapshots off) a snapshot is saved when the version of the stream after an append is a multiple of N.
- Saving happens AFTER the event is stored; a failure to save never fails the command.
- Loading uses "snapshot plus the events after it" and falls back to a full replay when there is no usable snapshot; the answer must be the same either way.
- Time travel (ADR-013) may use a snapshot only when its version is not above the requested version.
- Lab endpoints (flag, header and Host guard of ADR-014): `GET /lab/snapshot?member=M1`, `POST /lab/snapshot/take`, `POST /lab/snapshot/corrupt?member=M1&balance=999`, `POST /lab/snapshot/delete?member=M1|all`, and `GET /lab/reconcile`.

### Non-functional requirements and constraints

- A snapshot store failure must not turn a durable command into an error for the client (the event is already the fact).
- Reconciliation (ADR-008) must be able to prove or disprove a snapshot, so it must never use one itself.
- Plain-testable: the interval rule and the fallback are plain classes over a fake store (`*PlainTest`, no Spring, no database).

## Alternatives considered

The option that is the safest for CORRECTNESS is B (no snapshots); it is also the one with the worst cost curve. The chosen option A buys the cost curve and pays with a derived value that can be wrong. Trade-off stated: the lab keeps B available at any time (`coinledger.snapshot.every=0`, or delete all snapshots) and proves in S08-08 that the answers do not change.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. Best-effort snapshot every N events after the append, trusted on load by a version plausibility check only, verified by `reconcile`, healed by delete or by `take` (chosen) | Yes | Cheap and simple; the load is O(events after the snapshot). Cost: a wrong balance in a snapshot at a plausible version is trusted by the load until reconcile or a delete notices it (item 10); the next automatic snapshot can copy it forward (item 19). |
| B. No snapshots, always a full replay | Yes | The simplest and the most obviously correct; O(n) per command. Fine for the lab sizes; wrong for long streams. Remains the fallback and the oracle of every test. |
| C. Validate the snapshot on every load (a checksum, or a spot replay of the last few events) | Yes | Closes the item 10 gap at the price of extra reads on the hot path; not built. A reasonable next step. |
| D. Compaction: delete the events covered by a snapshot | No | Turns the snapshot into the truth. History, time travel (ADR-013), rebuild of the read model (ADR-008) and the audit story are lost. This is exactly what the principle forbids. |
| E. Save the snapshot in the same transaction as the append (jdbc) | Yes | Atomic, no copy-forward from a failed save; but couples the optimisation to the command's latency and lets a snapshot problem fail a command. Rejected for the lab; the in-memory adapter has no transaction anyway. |
| F. A background snapshotter job (time or lag based) | Yes | Takes the work off the command path and can build every snapshot from a full replay (no copy-forward). A second moving part with its own checkpoint; the production-grade step. |
| G. An in-process cache of loaded aggregates | Yes | Fastest; lost at restart, not shared by two nodes, and a stale entry is a hidden source of truth. Not a replacement for a durable snapshot. |

## Decision

Option A, in three small classes.

### The rules (all pure, all tested)

1. When: `SnapshotService.maybeSnapshot(state)` saves `Snapshot(memberId, version, balance)` when `snapshotEvery > 0`, `version > 0` and `version % snapshotEvery == 0`. Version 0 is never snapshotted. An interval of 1 snapshots every event.
2. Where in the flow: `WalletCommandHandler.handle` calls it only on the `Appended` branch, with `state.apply(decided)`; a replay (`Duplicate`) takes no snapshot.
3. Failure: any `RuntimeException` of the save is swallowed and counted (`failures()`); the command still answers 201. An explicit `take` is NOT swallowed: the caller asked for it.
4. Load: `WalletQueryService.currentState` reads the head version, then `usableSnapshot(member, head)`: a snapshot is used when `1 <= snapshot.version <= head`; otherwise (absent, version 0 or below, version above the head, or the store throws `StoreException`) the empty state is the start and the whole stream is replayed. The tail is checked to be contiguous; a gap is a `StoreException`, never a silently wrong balance.
5. As-of: `stateAsOf(member, N)` uses a snapshot only when its version is `<= min(head, N)`; a snapshot at version 2 can never leak into the answer for version 1.
6. Trust: the load does NOT verify the snapshot balance. Only `ReconciliationService` does, against a FULL replay (never through a snapshot): it reports a problem when the snapshot balance differs from the replay balance at the snapshot's own version, or when the snapshot version is above the head.
7. Heal: `POST /lab/snapshot/delete` removes it; `SnapshotService.take` builds the new one from `fullReplay`, so it also replaces a corrupted one with the right value.

### What is deliberately not done

The automatic snapshot is built from the CURRENT state, which came from "snapshot plus tail". A snapshot corrupted at version 5 can therefore be copied forward at version 10 (item 19). The documented cure is `take` (from a full replay), reconcile, or deleting; the production cure is option C or F.

### Worked examples (ILLUSTRATIVE; values from the headers of S08-08)

1. Interval. With `--snapshot-every 5`, member M1 receives earn 100, earn 100, redeem 30, earn 50, redeem 20. No snapshot exists after four events (`GET /lab/snapshot` answers 404 `snapshot_not_found`); after the fifth, the snapshot is version 5, balance 200 and `reconcile` shows `snapshotVersion` 5 with `replayBalance` 200. Deleting all snapshots (`deleted` 1) leaves `/wallet` byte-identical (balance 200, version 5). Five more earns of 10 give version 10; the snapshot is replaced at version 10, balance 250.
2. Corruption found and healed. `take` gives version 5 balance 200; `corrupt?balance=999` stores 999 at version 5; `reconcile` answers `consistent` false, `"ok":false`, `snapshotBalance` 999 and a problem text; `delete` heals; `reconcile` is consistent. The scenario deliberately does not read `/wallet` while the corrupted snapshot sits at the head version, because by reading `usableSnapshot` the strong read WOULD trust it (item 10).
3. The dangerous consequence (by reading the code, UNVERIFIED by any test). While a corrupted snapshot (balance 999 at the head version) is in place, the next `redeem` of 900 is decided against 999 and appended as a fact. A full replay then gives a negative balance, and deleting the snapshot no longer helps: the wrong decision is in the log. Immutable events turn a wrong snapshot from a wrong READ into a possibly wrong WRITE. This is why the corruption lab exists and why the cures C and F are listed.

## Consequences

### Positive

- Load cost is bounded by the interval when saves succeed: at most `N - 1` events after the last snapshot (PREDICTED direction, reasoning below).
- Absence is always safe: no snapshot, an unreadable one, or one above the head all fall back to a full replay, so the optimisation can only be wrong by being wrong in its balance, which reconcile detects.
- The command path stays available when the snapshot store is down.
- Time travel and reconciliation stay honest: neither is allowed to trust a snapshot beyond what its version permits.

### Negative

- A snapshot with a plausible version and a wrong balance is trusted by the strong read and by the command handler (item 10), and can be copied forward (item 19), and (example 3) can cause a wrong fact to be written.
- Best effort means no guarantee about how long the tail is: failed saves are counted in memory only (`failures()`) and are not shown in `/lab/info` or the projection status.
- An older save can overwrite a newer one if two commands of the same member finish their saves out of order (by reading `save` as a replace; harmless for correctness, only a longer tail; UNVERIFIED).
- For streams shorter than the interval there is no snapshot and every load still pays one extra `find`: pure overhead (this is the case of the whole fixture).
- Another derived store to keep consistent, document and test; the jdbc snapshot table has no foreign key to the events.

## PREDICTED effects

All PREDICTED. Nothing was measured; the table of measurements is BLANK and is filled on the Mac.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Events folded per command, stream of n events | Without snapshots n; with snapshots at most `every - 1` after the last successful save, plus one snapshot lookup. Illustrative: n = 1000, every = 5 gives 1000 against at most 4 | saves keep failing (the counter rises), or the lookup costs more than folding a handful of events (small n) |
| Extra writes | One snapshot upsert per `every` successful commands of a member (at the default, about one in five) | the interval is 1 (one write per command) |
| Extra reads | One snapshot `find` per state load, including the `/wallet` and as-of paths; the load tries it even when `every` is 0 (the store is then empty) | the load were changed to skip the lookup when `every` is 0 |
| Command latency | Lower for long streams, slightly higher for very short ones; no claim about the lab fixture | measured numbers show otherwise: record them below |

| Stream length n | Interval | Events folded per load | p50 / p95 command latency | Result |
|---|---|---|---|---|
| (blank) | (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Interval rule, interval 0 and 1, version 0, swallowed and counted failure, explicit `take` from a full replay (14 tests): `aSnapshotIsSavedOnlyWhenTheVersionIsAMultipleOfTheInterval`, `aFailingSaveIsSwallowedAndCounted`, `takeIgnoresAndReplacesACorruptedSnapshot`, `aFailureOfAnExplicitTakeIsNotSwallowed` | [SnapshotServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/SnapshotServicePlainTest.java) | C-12, C-18 |
| Load and as-of rules (21 tests): `snapshotPlusTailEqualsTheFullReplay`, `aSnapshotAboveTheHeadIsIgnored`, `aSnapshotThatCannotBeReadFallsBackToTheFullReplay`, `aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay` (pins item 10), `stateAsOfIgnoresASnapshotAboveTheRequestedVersion`, `fullReplayIgnoresAnyAndEverySnapshot` | [WalletQueryServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java) | C-12 |
| The handler calls it only after a durable append: `aSnapshotIsSavedAtTheConfiguredInterval`, `aReplayDoesNotTakeASnapshot`, `aFailingSnapshotSaveNeverFailsTheCommand`, `snapshotsOffMeansNoSnapshotIsEverSaved` | [WalletCommandHandlerPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java) | C-12 |
| Reconcile compares a snapshot at its own version and flags a wrong or above-head one without using it: `anOlderCorrectSnapshotIsComparedAtItsOwnVersion`, `aWrongSnapshotBalanceIsFlaggedAndTheReplayDoesNotUseIt`, `aSnapshotAboveTheHeadIsFlagged` | [ReconciliationServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ReconciliationServicePlainTest.java) | C-11, C-12 |
| On the real stack: `snapshotIsTakenAtTheIntervalAndMatchesTheReplay`, `deletingTheSnapshotsChangesNoAnswerBecauseTheyAreOnlyAnOptimisation`, `corruptedSnapshotIsFlaggedByReconcileAndHealedByDeletingIt`; contract `aSnapshotIsTakenAtTheConfiguredIntervalAndNeverBefore`, `takingAndDeletingSnapshotsChangesNoAnswer`, `aCorruptSnapshotIsFlaggedByReconcileAndHealedByDeletingIt`, `timeTravelAnswersTheWalletAsOfEveryVersion` (a snapshot at version 2 does not leak into earlier versions) | [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java) | C-05, C-12 |
| Memory and jdbc snapshot stores: replace, delete one and all, reset (3 snapshot tests among the 5 of the memory class, which also covers the checkpoint store; the jdbc class is PostgreSQL-gated) | [InMemoryStoresMiscPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryStoresMiscPlainTest.java), [JdbcSnapshotAndCheckpointAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest.java) | C-12, C-14 |
| Scenario S08-08: 37 assertions (no snapshot before the fifth event, version 5 balance 200 after it, deletion changes nothing, corruption flagged and healed, version 10 balance 250) | [S08-08](../../scenarios/S08-08.sh) | C-12 |

What would make the prediction wrong: a `/wallet` body that differs after `snapshot/delete` (a snapshot was a hidden source of truth, for example a tail that skips events), a snapshot before the fifth event (the modulo is wrong), a reconcile that stays consistent with a snapshot of balance 999 (the comparison uses the wrong version or none), or no snapshot at version 10 (the handler does not call `maybeSnapshot` after an append). The hypotheses are in the header of S08-08.

## Reversibility

HIGH. The decision is one small service and one lookup in the query service; turning it off is a property (`coinledger.snapshot.every=0` plus `snapshot/delete?member=all`), and removing it changes no stored fact, no endpoint and no contract.

## Migration trigger

Reconsider when streams grow long enough that the measured load time matters (record it in the blank table above, then raise or lower the interval), when a snapshot has ever been found wrong in a real run (add option C, validation on load, or option F, a background snapshotter built from a full replay with its own checkpoint), or when more than one node writes the same member (then an older save overwriting a newer one and the copy-forward need a versioned compare-and-set save). Do not turn the snapshot into the truth (option D) to save storage: that is a different, irreversible decision.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md)
- Source: [SnapshotService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/SnapshotService.java), [WalletQueryService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java), [WalletCommandHandler](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java), [ReconciliationService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ReconciliationService.java), [SnapshotStore port](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/SnapshotStore.java), [InMemorySnapshotStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemorySnapshotStore.java), [JdbcSnapshotStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotStore.java), [LabController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabController.java)
- Known limitations: 17 section 8 [item 1](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md)
