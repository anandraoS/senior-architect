# ADR-002: Immutable events are the source of truth, state is a fold of them, and the per-member aggregate version orders them

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Declared tests read from the files (PREDICTED to pass, none run): `WalletStatePlainTest` 11, `WalletRulesPlainTest` 16, `InMemoryEventStorePlainTest` 10, `WalletQueryServicePlainTest` 21, `EventSerdePlainTest` 25, plus the contract suites and scenarios S08-01 (38 assertions) and S08-09 (30 assertions).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [ADR-004](ADR-004-idempotent-commands-by-command-id.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [ADR-013](ADR-013-time-travel-queries-as-of-version.md).

## Context

A wallet balance is a number that changes. There are two ways to keep it: keep the number and overwrite it, or keep the FACTS that changed it ("M1 earned 100", "M1 redeemed 30") and compute the number when somebody asks. The first is a CRUD ledger ([ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md)); the second is the event-sourced design of this week.

Kid-friendly picture: a notebook where every line starts with a page number for that child (the version) and, in a second column, a running line number for the whole class (the position). You may only add lines at the bottom. The child's balance is "add up my lines"; the page number tells you how many lines are mine, and the class line number tells the projector where it stopped reading.

### Functional requirements

- The story: `M1` earns 100 (`c-0001`): `EV-000001`, version 1, balance 100; redeems 30 (`c-0002`): `EV-000002`, version 2, balance 70. Replaying the stream gives balance 70 at version 2 (spec scenario "balance 70 after replay").
- The version of a member's stream is contiguous from 1: no gaps, no repeats.
- Business rules (points 1..1000000; a redeem must not exceed the balance) are checked BEFORE an event exists. Once an event is stored it is a fact and is replayed as it was written, even if the rules change later.
- History that was written under an older event schema must still replay ([ADR-010](ADR-010-event-schema-evolution-with-upcasters.md)).

### Non-functional requirements

- The domain is pure Java: no Spring, no Jackson, no jdbc (`DependencyRulePlainTest`, [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md)). That is what makes the rules testable without a framework.
- Nothing in the application overwrites or deletes an event: the event store port offers `append` and reads, and a lab-only `reset()`.
- `recordedAt` is a UTC ISO-8601 string with seconds, from an injected `java.time.Clock`; no rule depends on it (known defect 15).

### Constraints

- Two numbers order events and they must not be confused: the per-member `version` (contiguous, used for concurrency and as-of reads) and the global `position` (one counter across all members, used for the event id `EV-%06d` and for the projector's checkpoint). The jdbc store may show gaps in the position (rolled-back transactions) but never in a member's version.
- Events are stored as text payloads (`payload text`) with a `schema_version`; the application parses them through `EventSerde` only.

## Decision

1. The only source of truth is the append-only event store. Every other structure (the read model, snapshots, the checkpoint) is derived and can be thrown away and rebuilt ([ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md)).
2. Commands are requests and may be refused; events are facts and are never refused. The split is in code: `WalletRules.decideEarn` and `decideRedeem` take the current `WalletState` and a request and return a `WalletEvent` (`PointsEarned` or `PointsRedeemed`) or throw `InvalidPointsException` or `InsufficientPointsException`. No I/O, no clock, no ids: the same inputs always give the same answer.
3. `WalletState(memberId, balance, version)` is an immutable record, the fold of the events. `apply(event)` adds for earned, subtracts for redeemed, bumps the version and NEVER validates (`applyNeverValidatesSoHistoryCanBeReplayedAsItWas`). `rehydrate(memberId, from, events)` folds events onto a starting state, which is the empty state or a snapshot.
4. The sealed interface `WalletEvent permits PointsEarned, PointsRedeemed` makes every `switch` over events exhaustive at compile time: a new event type cannot be forgotten in `WalletState.apply`, `ProjectionService` or `EventSerde`.
5. The aggregate version is assigned by the store at append time as `expectedVersion + 1`, after the store has compared the current version with the caller's `expectedVersion` ([ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md)). `WalletQueryService.replayFrom` re-checks contiguity on every load and throws `StoreException("the event stream of a member is not contiguous")` instead of computing a wrong balance silently (`aStreamWithAGapIsAStoreFailureNotASilentWrongBalance`).
6. The global position is assigned by the store (`log.size() + 1` in memory, `event_position_seq` in PostgreSQL) and produces the event id `EV-` plus six digits (`Locale.ROOT`, so a locale cannot print non-ASCII digits). A lab reset restarts the position at 1.
7. `StoredEvent(position, eventId, memberId, version, schemaVersion, type, payload, commandId, recordedAt)` is the stored shape. Reads upcast to the current schema in memory; the stored row is never rewritten.

### Event, command and state in the code

| Concept | Class | Mutable? | Notes |
|---|---|---|---|
| Fact | `PointsEarned(points, reason)`, `PointsRedeemed(points, reason)` | No (records) | Current schema v2; `reason` defaults to `UNSPECIFIED`, `LEGACY` for upcast v1 events |
| Decision | `WalletRules` (static functions) | n/a | Throws `DomainException` subclasses; the web layer maps them to 422 |
| Aggregate state | `WalletState` | No (record) | Version is the number of events applied |
| Stored fact | `StoredEvent` | No (record) | Carries position, version, schema version, command id |
| Append contract | `EventStore.append(memberId, expectedVersion, NewEvent)` returning `Appended`, `Duplicate` or `Conflict` | n/a | Atomic in both adapters ([ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md)) |

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Current state as the truth, history as a copy (CRUD plus audit rows) | Yes | Simplest; history can drift from state (the baseline flaw 3, `/lab/consistency` can only detect it). Right when audit is a by-product and nobody replays. |
| B. Events as the truth, state as a fold (chosen) | Yes | One truth, replay and as-of reads for free, derived data rebuildable. Cost: every read of the current state needs a fold (shortened by snapshots), schema evolution is a permanent duty ([ADR-010](ADR-010-event-schema-evolution-with-upcasters.md)), and a mistake in an event cannot be edited away. |
| C. State as the truth plus events as notifications (event-carried state transfer, outbox) | Yes | The common compromise; events can be lost or disagree with state unless an outbox is used (Week 10). Rejected here: it would not show replay. Right when other systems need to react and nobody needs to replay. |
| D. Temporal tables (a database keeps row versions) | Yes | History without application events, queryable with `AS OF`; PostgreSQL has no built-in system-versioned tables, extensions or triggers are needed, and the business meaning of a change ("earned" versus "redeemed") is lost. Right when only "what did this row look like" matters. |
| E. A single global version instead of a per-member version | Yes | One total order for all members. Rejected for the command side: every writer would conflict with every other writer, a throughput cliff for no business reason (the invariant is per wallet). The global position still exists, but only for the projector and the event id. |

Selection criteria, in order: (1) one authoritative record from which everything else can be rebuilt, (2) the invariant (balance not below zero) is checked per member and cheaply, (3) replay without special cases, (4) the domain stays testable without a framework.

## Consequences

### Positive

- The story is verifiable three ways: fold of the events (`theStoryGivesBalance70AtVersion2`), through the handler (`theStoryEarn100ThenRedeem30`), and over HTTP (`storyCommandsReturnThePinnedBodies`, contract `theStoryGetsTheFixtureEventIdsOfTheEventStore`).
- The domain classes have no dependency to mock: given-when-then tests are one-liners ([ADR-015](ADR-015-testing-event-sourced-code-given-when-then-and-replay.md)).
- `GET /lab/events` shows the raw stored rows with `schemaVersion` and the original field names: the proof that history was not rewritten (`labEventsShowTheRawStoredPayloadsWithSchemaVersions`, `legacyEventsAreUpcastOnReadAndStayRawInTheStore`).
- Because `apply` never validates, a rule that tightens later (for example a lower maximum points value) does not make old history unreplayable.

### Negative

- Known defect 6 (17 section 8 item 6): events are immutable and never deleted, so a right-to-erasure request cannot be met by deleting rows. Crypto-shredding or a redaction event is NOT built. This ADR makes immutability possible; it does not claim any regulatory outcome.
- Known defect 3 (item 3): positions can have gaps in jdbc mode; event ids show them. Harmless to the projector, visible to a reader.
- Known defect 15 (item 15): `recordedAt` is the application's wall clock at append time, not a property of the fact; informational only.
- Known defect 14 (item 14): the command id is kept for ever in the event row, so the table grows with every command and the idempotency key has no retention window ([ADR-004](ADR-004-idempotent-commands-by-command-id.md)).
- Immutability is by convention and by the port, not by cryptography: a person with database access can still edit a row, and reconciliation cannot detect an edited event because the events ARE the reference (a hash chain is not built).
- A fold per read costs work proportional to the events since the last snapshot. PREDICTED direction: the cost of `/wallet` and of every command grows with the tail length, bounded by the snapshot interval (default 5) only while snapshots work ([ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md)). BLANK measurement.

## Validation

All PREDICTED, none run.

- Domain (no Spring): `WalletStatePlainTest` (`applyEarnedAddsPointsAndBumpsTheVersion`, `applyRedeemedSubtractsPointsAndBumpsTheVersion`, `applyNeverValidatesSoHistoryCanBeReplayedAsItWas`, `applyReturnsANewStateAndLeavesTheOldOneUnchanged`, `rehydrateFromEmptyEqualsApplyingOneByOne`, `rehydrateFromASnapshotStateAddsOnlyTheTail`, `rehydrateRefusesAStartStateOfAnotherMember`, `theStoryGivesBalance70AtVersion2`); `WalletRulesPlainTest` (`earnAcceptsBothBoundaries`, `redeemOfOnePointTooManyIsInsufficient`, `redeemOfTheWholeBalanceIsAllowed`, `redeemChecksTheRangeBeforeTheBalance`). Check C-18.
- Store semantics: `InMemoryEventStorePlainTest` (`appendAssignsGlobalPositionsEventIdsAndPerMemberVersions`, `concurrentWritersOnOneMemberProduceContiguousVersionsAndGapFreePositions`, `resetRestartsEverythingIncludingThePositionCounterAndTheDedupeIndex`); the PostgreSQL twin `JdbcEventStoreAdapterTest.appendAssignsPositionsEventIdsVersionsAndTruncatedTime` (PostgreSQL-gated, skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805; verify on the Mac, C-14).
- Replay: `WalletQueryServicePlainTest` (`withoutASnapshotTheWholeStreamIsReplayed`, `stateAsOfEachVersionIsTheFoldOfThoseEvents`, `aStreamWithAGapIsAStoreFailureNotASilentWrongBalance`).
- Through HTTP: `EventSourcedBehaviourTest.eventsHoldTheCurrentSchemaPayloadsInStoredOrder`, the contract suites. Check C-06.
- Scenario S08-01 (event ids, `/lab/events` holds exactly two v2 events) and S08-09 (legacy rows stay raw after a rebuild).

| Measurement (BLANK until run) | Value |
|---|---|
| `/wallet` latency with tail of 4 events versus full replay of 1000 events | blank |
| Size of one stored event row in PostgreSQL | blank |

## Related known defects

17 section 8 items 3, 6, 14, 15 (all OPEN); item 1 applies to the whole record: a two-event domain does not justify the structure by itself.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15, D-13), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md).
- Documents: [../04-CONCEPTS.md](../04-CONCEPTS.md), [../05-NOTES.md](../05-NOTES.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [README.md](README.md).
- Source: [WalletEvent](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletEvent.java), [PointsEarned](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/PointsEarned.java), [PointsRedeemed](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/PointsRedeemed.java), [WalletState](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletState.java), [WalletRules](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletRules.java), [StoredEvent](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/StoredEvent.java), [EventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/EventStore.java), [InMemoryEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java), [WalletQueryService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java), [EventSerde](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/EventSerde.java).
- Tests and scenarios: [WalletStatePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletStatePlainTest.java), [WalletRulesPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/domain/WalletRulesPlainTest.java), [InMemoryEventStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java), [WalletQueryServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java), [EventSerdePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/EventSerdePlainTest.java), [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [S08-01](../../scenarios/S08-01.sh), [S08-09](../../scenarios/S08-09.sh).
