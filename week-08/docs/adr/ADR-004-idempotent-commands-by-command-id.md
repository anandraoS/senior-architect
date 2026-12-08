# ADR-004: Idempotent commands: (memberId, commandId) is stored with the event, a repeat is answered from the stored event and appends nothing

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `WalletCommandHandlerPlainTest` 31, `InMemoryEventStorePlainTest` 10, `EventSourcedBehaviourTest` 36, the contract suite `EventSourcingContract` 32, the PostgreSQL-gated `JdbcEventStoreAdapterTest` 11 and `EventSourcedJdbcBehaviourTest` 5, `CrudFlawTest` 10, and scenario S08-03 (26 assertions).
- Date: 2026-12-08 (generation date).
- Dependencies that could not be verified: the translation of a PostgreSQL unique violation on `(member_id, command_id)` into `Duplicate` (checks C-14, C-15; 17 section 8 item 22). Verify on the Mac.
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md).

## Context

A mobile client sends "earn 100" and the connection drops before the answer arrives. The client cannot know whether the command was applied, so it retries. If the server treats the retry as a new command, the member earns 200. A payment-like command must be safe to repeat: sent twice must have the effect of sent once, and the second answer must be the one the first call would have received.

Kid-friendly picture: every note you hand to the teacher has a ticket number on it. If you hand in the same ticket number twice, the teacher does not write the line twice; she shows you the line she already wrote with that number. If you hand in the same ticket number with a different amount, she says "that number was used for something else".

### Functional requirements

- A command carries a required `commandId` (`^[A-Za-z0-9_-]{1,64}$`). The same command (same member, same `commandId`, same type, same points) a second time answers 200 with the header `Idempotent-Replay: true` and the SAME body as the original answer (its `eventId`, its `version`, the balance AT that version); nothing is appended (scenario S08-03).
- The same `commandId` for a different type or different points answers 409 `command_conflict`.
- A repeat is recognised even when the stream moved on meanwhile: the replay of `c-0001` after `c-0002` still answers balance 100, version 1, not today's balance.
- A command that was REFUSED (422, 404, 409 version conflict) leaves nothing behind: its `commandId` can be used again (`LedgerContract.aRejectedCommandIsNotRememberedSoItsCommandIdCanBeUsedAgain`).
- The same `commandId` on two members is two commands.

### Non-functional requirements

- Two concurrent requests with the same command id must append exactly one event: the guard must be in the store, not only in a lookup before it.
- The baseline must be able to show what happens WITHOUT the guard (pinned flaw 1).

### Constraints

- The dedupe key lives inside the event row (`command_id`), so a replay can be answered from the stored event and no second table can drift from the log.
- The check order is part of the HTTP contract: media type, JSON shape, points range (422), redeem for a member without events (404), replay or `command_conflict`, `expectedVersion` (409), domain rule (422). The replay check therefore comes BEFORE the version check and BEFORE the domain rule.

## Decision

1. The dedupe key is the pair `(memberId, commandId)`, stored with every event: `NewEvent.commandId`, `StoredEvent.commandId`, column `command_id`, a unique constraint `(member_id, command_id)` in PostgreSQL, and a per-member map in the in-memory store.
2. `WalletCommandHandler` looks the command up with `EventStore.findByCommand` on every attempt, after the member check and before the version check. If an event exists, `replayOrConflict` decides: same event type AND same points means replay; anything else throws `CommandConflictException` (409 `command_conflict`). The reason text is NOT part of the comparison: a repeat that differs only in `reason` is treated as a replay and the original reason stays.
3. The replayed answer is rebuilt from the stored event, not from current state: `query.stateAsOf(memberId, existing.version()).balance()` gives the balance at the original version, and `CommandController.respond` takes the points from the UPCAST event (`serde.toDomain`), so replaying a command that was stored in the legacy schema answers from the upcast shape (`replayOfALegacyCommandAnswersFromTheUpcastEvent`).
4. The store is the final guard. `EventStore.append` answers `Duplicate(existing)` BEFORE it answers `Conflict`, so a retry that races the original (the lookup found nothing, the append finds the other request's event) is also answered as a replay (`aRaceBetweenLookupAndAppendIsAnsweredAsAReplay`). In PostgreSQL a unique violation on `(member_id, command_id)` is translated to `Duplicate` AFTER the aborted transaction has rolled back, by a fresh read ([ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md)).
5. `CommandController` answers 201 for a new event and 200 plus `Idempotent-Replay: true` for a replay. The header never appears on a new event and never in the baseline.

### Worked examples (ILLUSTRATIVE)

Example 1, the lost answer: `earn 100` with `c-0001` returns 201 (`EV-000001`, version 1, balance 100) but the client never sees it. It sends the same body again: 200, `Idempotent-Replay: true`, the identical body, one event in `/lab/events`.

Example 2, the replay after progress: after `c-0001` the member redeems 30 (`c-0002`, balance 70). The client's delayed retry of `c-0001` answers 200 with balance 100 and version 1, the facts of that command, not the current balance 70.

Example 3, reuse of a key: `c-0001` again with `points 200` answers 409 `command_conflict`; as a `redeem` of 100 it also answers 409. The client has a bug (or a collision) and must not be told "ok".

Example 4, the contrast: the CRUD baseline given `c-dup` twice answers 201 twice, `TX-000001` then `TX-000002`, balance 100 then 200, and no replay header (`CrudFlawTest.flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`).

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Dedupe key stored in the event row with a unique constraint (chosen) | Yes | One source of truth, the guard is atomic with the append, the replay answer is derivable from the log. Cost: the key lives as long as the event (no retention window, 17 section 8 item 14), and a unique index on `(member_id, command_id)` grows with the table. |
| B. A separate "processed commands" table with a time-to-live | Yes | Bounded growth, the usual choice for high volume. Costs a second write in the same transaction, and after the window a late retry is applied twice. Right when the event table is very large and the retry window is short and known. |
| C. No key: rely on `expectedVersion` alone to make a retry fail | Partly | A retry with the same `expectedVersion` conflicts after the first command succeeded, but the client gets 409 instead of the original answer and cannot tell "applied" from "somebody else wrote". Not idempotent. |
| D. A key in an HTTP header (`Idempotency-Key`) instead of the body | Yes | Keeps business payloads clean and is the convention of several public APIs. Rejected for the lab: the contract and the baseline already validate `commandId` in the body, and the strict JSON reader makes it easy to test. Right for a public HTTP API. |
| E. Deduplicate in the client or at a gateway | No | The server cannot rely on it; any client can retry. |
| F. No idempotency (the baseline) | Yes, as the pinned flaw | Simplest; wrong for any command with a side effect that cannot be repeated. Kept on purpose in the CRUD app. |

Selection criteria, in order: (1) a repeat has no second effect even under concurrency, (2) the repeat gets the first answer, (3) a reused key with another meaning is loud, (4) no second structure that can disagree with the log.

## Consequences

### Positive

- The two guards stack: the handler's lookup answers the common case cheaply, the store's `Duplicate` and the unique constraint answer the race.
- A replayed answer is stable under later events and under schema upcasting (`aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays`, `aReplayOfARedeemAnswersTheBalanceAtItsVersion`).
- Because the replay check precedes the version check and the domain rule, a client may retry with an old `expectedVersion` or after the balance dropped and still get its original answer (`aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`, contract `aReplayIsJudgedBeforeTheVersionCheckAndBeforeTheDomainRule`).
- This is the command-side twin of the consumer-side idempotency of Week 07 and of the projector's duplicate rule ([ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md)); here the key is client supplied and per member.

### Negative

- Known defect 14 (17 section 8 item 14): the key is kept for ever, with no retention window, and the same `commandId` on two members is two commands (`theSameCommandIdOnAnotherMemberIsAnotherCommand`, in the memory store, the handler, the contract and the Spring test).
- Known defect 22 (item 22) and 9 (item 9): the PostgreSQL translation of the unique violation to `Duplicate` was only read, never executed.
- The "same command" test compares type and points only: a repeat with another `reason` is accepted as a replay and its reason is ignored. This is a design choice of the lab, stated here; it is not in the brief's defect list (reported).
- A client that generates a new `commandId` on every retry gets no protection; the key must be generated once per user intention and reused on retries.
- The check costs one extra read per command (the lookup). PREDICTED direction only; BLANK measurement.

## Validation

All PREDICTED, none run.

- Handler (given-when-then over a fake store): `WalletCommandHandlerPlainTest` (`theSameCommandAgainIsAReplayAndAppendsNothing`, `aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays`, `aReplayOfARedeemAnswersTheBalanceAtItsVersion`, `theSameCommandIdWithOtherPointsIsACommandConflict`, `theSameCommandIdForAnotherCommandTypeIsACommandConflict`, `theSameCommandIdOnAnotherMemberIsAnotherCommand`, `aRaceBetweenLookupAndAppendIsAnsweredAsAReplay`, `aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`). Check C-07, C-18.
- Store: `InMemoryEventStorePlainTest` (`duplicateIsReportedBeforeConflict`, `theSameCommandIdOnAnotherMemberIsAnotherCommand`); PostgreSQL-gated `JdbcEventStoreAdapterTest` (`duplicateIsReportedBeforeConflict`, `concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates`) and `EventSourcedJdbcBehaviourTest` (`duplicateCommandAndStaleVersionAreDecidedOnPostgresql`, `aDuplicateCommandIdSentTwiceAtOnceIsStoredOnce`). Skipped without PostgreSQL; verify on the Mac, C-14.
- Through HTTP: `EventSourcedBehaviourTest` (`duplicateCommandIsReplayedWithTheSameBodyAndNothingIsAppended`, `replayOfAnEarlierCommandReportsTheBalanceAtThatVersion`, `sameCommandIdWithOtherPointsOrOtherTypeIsACommandConflict`, `sameCommandIdOnTwoMembersIsTwoCommands`); contract `EventSourcingContract` (`aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader`, `aReplayAnswersTheBalanceAtThatVersionNotTheCurrentBalance`, `theSameCommandIdWithOtherPointsOrAnotherTypeAnswers409CommandConflict`, `parallelDuplicateCommandsAppendExactlyOneEvent`).
- Baseline contrast, pinned: `CrudFlawTest` (`flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`, `flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither`). Check C-16.
- Scenario S08-03 (26 assertions: 18 event-sourced plus 8 CRUD): 201 then 200 with the replay header and an equal body, one stored event, the replay after a later redeem still equals the first answer, `command_conflict` for other points and for another type, and the CRUD contrast with balance 200.

| Measurement (BLANK until run) | Value |
|---|---|
| S08-03: events stored after two identical earns (event-sourced) | blank |
| S08-03: balance after two identical earns (CRUD) | blank |

## Related known defects

17 section 8 items 9, 14, 22 (all OPEN); item 1 (a two-event domain) applies to the whole record.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15, D-04), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md). Week 07 built idempotent consumers for in-process events: [../../../week-07/README.md](../../../week-07/README.md).
- Documents: [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [README.md](README.md).
- Source: [WalletCommandHandler](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java), [CommandController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/CommandController.java), [CommandConflictException](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/CommandConflictException.java), [CommandResult](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/CommandResult.java), [InMemoryEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java), [JdbcEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java), [coinledger-schema.sql](../../apps/eventsourced/src/main/resources/coinledger-schema.sql), [LedgerService](../../apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java).
- Tests and scenario: [WalletCommandHandlerPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java), [InMemoryEventStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java), [JdbcEventStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcedJdbcBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java), [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java), [S08-03](../../scenarios/S08-03.sh).
