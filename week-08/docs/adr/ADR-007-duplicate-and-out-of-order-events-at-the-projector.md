# ADR-007: The projector decides by aggregate version: a version already applied is a duplicate, a version that skips ahead is held, the next version is applied

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `ProjectionServicePlainTest` 23, `InMemoryReadModelStorePlainTest` 7, `EventSourcedBehaviourTest` 36, the contract suite `EventSourcingContract` 32, the PostgreSQL-gated `JdbcReadModelStoreAdapterTest` 7, and scenario S08-06 (31 assertions).
- Date: 2026-12-08 (generation date).
- Dependencies that could not be verified: the PostgreSQL primary key `(member_id, version)` of `history_view` as the last line of defence (checks C-14, C-15; 17 section 8 item 22). Verify on the Mac.
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-004](ADR-004-idempotent-commands-by-command-id.md), [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md).

## Context

A projector that is fed by a poll, a retry after a crash, an operator or (in a later week) a broker can see an event twice, or see version 3 of a member before version 2. The read model must still end up equal to a replay of the stream. If it applied a repeated "earned 100" it would show 200; if it applied "redeemed 30" before "earned 100" it would pass through a negative balance, or compute a wrong `balanceAfter`.

Week 07 solved the consumer side with a set of processed event ids plus a state check. The event-sourced app has a better key: the per-member aggregate version is contiguous ([ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md)), so one number tells the projector both "have I seen this" and "am I missing something before it".

Kid-friendly picture: the helper copies lines onto the poster and keeps, for each child, the number of the last line she copied. A line numbered 3 for a child whose last copied line is 3 or more is a repeat: skip it. A line numbered 4 is the next one: copy it. A line numbered 6 when she is at 4 means lines 5 is missing: put line 6 in her pocket and wait. As soon as line 5 arrives she copies 5 and then pulls 6 out of her pocket.

### Functional requirements

- Spec scenario "duplicate event ignored": delivering the same stored event twice leaves the read model unchanged and increments `duplicatesIgnored` once.
- An event whose version is not above the member's last projected version is `DUPLICATE_IGNORED`; an event at `lastVersion + 1` is `APPLIED` and then every held event that has become next is applied; an event that skips ahead is kept in an in-memory `held` map (by member and version) and answered `HELD_OUT_OF_ORDER`, counted in `outOfOrderHeld`. Holding the same version twice counts the second as a duplicate.
- The lab can reproduce all three: `POST /lab/projection/inject?eventId=EV-000003` delivers that stored event directly, ignoring the checkpoint order, and answers `{"eventId","outcome":"APPLIED|DUPLICATE_IGNORED|HELD_OUT_OF_ORDER"}`; `event_not_found` (404) for an unknown id; 400 `invalid_request` for a malformed id.
- Scenario S08-06: with the projector paused and three events written, inject `EV-000003` (held), `EV-000001` (applied), `EV-000002` (applied, and the held one drains), `EV-000001` again (duplicate): counters `duplicatesIgnored` 1, `outOfOrderHeld` 1, read model equal to the replay, reconcile consistent.

### Non-functional requirements

- The decision uses only the event it was given and the read model's last version for that member; it never reads the event store beyond them. The balance after an event is the previous projected balance (the wallet row) plus or minus the event's points.
- Delivery is serialised by the one projector lock ([ADR-006](ADR-006-pull-based-projector-with-checkpoint.md)); `deliver` is available to the lab and takes the same lock.
- The read model's primary key `(member_id, version)` is the last line of defence: a second row with the same member and version is refused with `StoreException` in both adapters, never silently overwritten.

### Constraints

- Held events are in memory only (17 section 8 item 12). They are not durable and are dropped by a rebuild, which re-reads everything from the store.
- Injected events do not move the projector's checkpoint, so a later pass re-reads them and counts them as `DUPLICATE_IGNORED` (known; the tests account for it).

## Decision

`ProjectionService.deliverLocked(event)` implements one rule per `(member, version)`:

| Situation | Condition | Outcome | Effect |
|---|---|---|---|
| Already applied | `event.version() <= readModel.lastVersion(member)` | `DUPLICATE_IGNORED` | counter `duplicatesIgnored` +1, nothing written |
| Next in line | `event.version() == lastVersion + 1` | `APPLIED` | upcast (`EventSerde.toDomain`), compute `balanceAfter`, `ReadModelStore.append`, counter `applied` +1, then `drainHeld(member)` |
| Skips ahead, new | `event.version() > lastVersion + 1` and not yet held | `HELD_OUT_OF_ORDER` | stored in `held` (a `TreeMap` per member, by version), counter `outOfOrderHeld` +1 |
| Skips ahead, already held | `event.version() > lastVersion + 1` and held | `DUPLICATE_IGNORED` | counter `duplicatesIgnored` +1 |

`drainHeld(member)` removes held events that are already applied (a held event whose version was applied meanwhile, for example by the poller, is stale and dropped) and applies the next held version repeatedly until the next version is missing; an empty per-member map is removed. `status` reports `heldNow` (the total number held) next to the cumulative counters.

Two sources of order, two jobs:

- The POLLER reads in global position order. Within one member, version v+1 always has a higher position than v, so a poll alone never delivers version 3 before version 2. A duplicate can still reach the projector after a crash between the read-model write and the checkpoint write ([ADR-006](ADR-006-pull-based-projector-with-checkpoint.md)); the version rule absorbs it.
- The LAB and, in a later week, a broker deliver in any order. The hold-and-drain rule exists for them: with the poller alone in this lab, a held event can only be produced through `inject`. This is stated so the rule is not mistaken for something the lab's normal path exercises.

### Worked examples (ILLUSTRATIVE)

Example 1, the lab sequence of S08-06: stream `M1`: `EV-000001` (earn 100, version 1), `EV-000002` (earn 50, version 2), `EV-000003` (redeem 30, version 3). Inject `EV-000003` into an empty read model: version 3 skips ahead of 0, held, `/balance` shows `asOfVersion` 0, `stale` true. Inject `EV-000001`: applied, balance 100. Inject `EV-000002`: applied (balance 150), then the held version 3 drains (balance 120), `asOfVersion` 3. Inject `EV-000001` again: 1 is not above 3, duplicate ignored.

Example 2, a crash replay: the projector applied version 2 and died before saving the checkpoint. After restart it re-reads version 2, sees `lastVersion` 2, counts one duplicate and goes on to version 3.

Example 3, the injected event and the poller: `EV-000002` was injected and applied; the next `step` reads it again from the checkpoint and counts it as a duplicate; the read model is unchanged (`aStepAfterInjectionIgnoresTheEventsThatWereAlreadyApplied`).

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Compare the event's version with the last projected version (chosen) | Yes | One integer per member, exact for duplicates and gaps, restart-safe because the last version lives in the read model itself. Cost: relies on the contiguous version of [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md); a hole in the stream would hold every later event for ever. |
| B. A set of processed event ids (the Week 07 style) | Yes | Needs no version, works for any event. Unbounded memory or a table, no gap detection: it cannot tell "late" from "never coming". Right for events without a version. |
| C. Apply blindly and make the write idempotent (an upsert of the balance computed from the event) | Partly | An upsert of an absolute value is idempotent but needs the balance AFTER the event, which the projector would have to read from the store, breaking "never read beyond the event". Not chosen. |
| D. Reject an out-of-order event with an error and let the sender retry | Yes | Simple; relies on a sender that retries, which a poller does but an operator or broker may not. Right when the transport guarantees order. |
| E. Drop an out-of-order event and rely on the poller to re-deliver it | Yes | Correct for the poller (it will read the missing event and every later one). Wrong for an injected or pushed event that will not be re-sent. The lab injects, so the event is held. |
| F. Buffer with a timeout and a dead-letter queue | Yes | Production answer when a gap may never fill. Not built: a held event waits until its predecessors arrive; there is no timeout, no alarm and no dead letter. |

Selection criteria, in order: (1) a duplicate never changes the read model, (2) an event is never applied before its predecessor, (3) no extra state beyond the read model and the held map, (4) the rule is the same for the poller, the lab and a future broker.

## Consequences

### Positive

- The three outcomes are separate, counted and visible in `/lab/projection/status` (`duplicatesIgnored`, `outOfOrderHeld`, `heldNow`) and in the `inject` answer.
- The rule needs no processed-id set: the read model's own `lastVersion` is the memory, and it is rebuilt together with the read model ([ADR-008](ADR-008-projection-rebuild-and-reconciliation.md)).
- Defence in depth: even if the version rule had a bug, the primary key `(member_id, version)` refuses a second row (`aSecondRowForTheSameMemberAndVersionIsRefusedAndNothingChanges`; PostgreSQL twin `aSecondRowForTheSameVersionIsRefusedAndTheWalletRowIsRolledBack`).
- Members are independent: held and duplicate handling for `M1` never affects `M2` (`interleavedMembersAreProjectedIndependently`).

### Negative

- Known defect 12 (17 section 8 item 12): held events live in memory only; after a restart they are re-read from the store through the checkpoint, which is correct for the poller and wrong for events that were only injected. A rebuild also pauses projection while it holds the lock.
- A permanent gap (an event that never arrives) holds every later event of that member for ever: there is no timeout and no dead letter (option F). In the lab a gap can only be made on purpose.
- Known defect 20 (item 20): `applied` is incremented by `rebuild()` as well, so it is not a count of distinct events; the duplicate counter likewise counts every re-delivery, not distinct duplicates (the same event injected three times counts three).
- Injected events do not move the checkpoint: a later `step` re-reads and counts them as duplicates; scenarios therefore never step or resume after injecting (S08-06 says so in its header).
- Known defect 22 (item 22) and 9: the PostgreSQL primary-key refusal was only read, never executed.
- `held` has no size bound: a hostile or buggy feeder of high versions could grow it. Reported; not in the brief's defect list.

## Validation

All PREDICTED, none run.

- `ProjectionServicePlainTest`: `deliveringTheSameEventTwiceIsIgnoredTheSecondTime`, `anEventThatSkipsAheadIsHeldAndAppliedWhenItsPredecessorsArrive`, `theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, `holdingTheSameEventTwiceCountsTheSecondTimeAsDuplicate`, `aHeldEventDrainedByTheInjectIsIgnoredWhenThePollerDeliversItLater`, `deliverDoesNotMoveTheCheckpoint`, `rebuildDropsHeldEventsBecauseTheyAreReadAgainFromTheStore`, `legacyEventsAreUpcastWhileProjecting`. Check C-10, C-18.
- Read model guard: `InMemoryReadModelStorePlainTest.aSecondRowForTheSameMemberAndVersionIsRefusedAndNothingChanges`; PostgreSQL-gated `JdbcReadModelStoreAdapterTest` (`aSecondRowForTheSameVersionIsRefusedAndTheWalletRowIsRolledBack`, `concurrentAppendsOfTheSameVersionHaveExactlyOneWinner`; skipped without PostgreSQL, verify on the Mac, C-14).
- Through HTTP: `EventSourcedBehaviourTest` (`injectedOutOfOrderAndDuplicateEventsEndWithTheReplayState`, `aStepAfterInjectionIgnoresTheEventsThatWereAlreadyApplied`, `injectRejectsAnUnknownAndAMalformedEventId`); contract `EventSourcingContract` (`injectedDuplicateAndOutOfOrderEventsAreHandledAndTheReadModelEqualsTheReplay`, `injectRejectsBadAndUnknownEventIds`).
- Scenario S08-06 (31 assertions): hostile order `EV-000003`, `EV-000001`, `EV-000002`, `EV-000001`; unknown id `EV-000099` answers 404 and `EV-1` answers 400; `/balance`, `/history`, `/wallet` and `/lab/reconcile` agree at the end.

| Measurement (BLANK until run) | Value |
|---|---|
| S08-06: status counters after the sequence (`duplicatesIgnored`, `outOfOrderHeld`, `heldNow`, `applied`) | blank |

## Related known defects

17 section 8 items 4, 9, 12, 20, 22 (all OPEN).

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15, D-06), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md). Week 07 (idempotent consumers keyed by event id) is the contrast: [../../../week-07/README.md](../../../week-07/README.md).
- Documents: [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [DeliveryOutcome](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/DeliveryOutcome.java), [ReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/ReadModelStore.java), [InMemoryReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStore.java), [JdbcReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStore.java), [LabController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LabController.java).
- Tests and scenario: [ProjectionServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java), [InMemoryReadModelStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStorePlainTest.java), [JdbcReadModelStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStoreAdapterTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [S08-06](../../scenarios/S08-06.sh).
