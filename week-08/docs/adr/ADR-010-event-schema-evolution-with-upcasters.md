# ADR-010: Event schemas evolve by upcasting on read: stored rows are never rewritten, old versions are converted to the current shape in one place, unknown shapes are refused

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-13 (schema evolution keeps history) is open (UNVERIFIED). Jackson 3 (`tools.jackson.*`) behaviour under Spring Boot 4.0.0 is UNVERIFIED (C-01): verify on the Mac.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 11, 20 and 23 (OPEN).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

### Business context

An event is a fact written in a diary in ink. The shape of tomorrow's facts will change (a reason is added, a field is renamed) but yesterday's pages cannot be rewritten: that is the whole point of the log (ADR-002). CoinLedger therefore has two schema versions of its two event types:

- SCHEMA v1 (legacy, written only through the lab): `PointsEarned {"points":N}` and `PointsRedeemed {"amount":N}`.
- SCHEMA v2 (current, written by every command): `PointsEarned {"points":N,"reason":"..."}` and `PointsRedeemed {"points":N,"reason":"..."}`.

A v1 `PointsRedeemed` calls the number `amount`, a v2 one calls it `points`: a rename, the nastiest kind of change, because a reader that only adds a default would read a v1 redemption as "missing points". The lab appends v1 rows through the normal append path (`POST /lab/append-legacy`) so the lesson uses real stored rows, not a unit-test fiction.

### Functional requirements (brief sections 1 and 4.3)

- Writing always produces the current schema (version 2), with the payload field order `points`, `reason`, built by hand so it never depends on a mapper setting.
- Reading accepts every version up to the current one and presents the domain with the current shape only: v1 earned gets the reason `LEGACY`; v1 redeemed gets `points` from `amount` and the reason `LEGACY`.
- The stored row, including `schema_version` and the old field names, is never changed: not by reads, not by a projection rebuild, not by reconciliation.
- Every read path converts the same way: command handling, `/wallet` and as-of, the projector, rebuild, reconcile and the replay of a command (`replayOrConflict`).
- An unknown event type, a schema version below 1 or above the current one, or a payload that does not match its schema is refused loudly.

### Constraints

- The only application class that knows JSON is `EventSerde` (enforced by `DependencyRulePlainTest`: Jackson only in `EventSerde`); the domain never sees a payload.
- Strict Jackson 3 reading: duplicate properties, trailing tokens, a non-integral number and an out-of-range value are refused.
- The payload and `schema_version` are plain columns (`text`, `integer`) in the jdbc schema, so the table never has to change when a payload shape changes.

## Alternatives considered

The safest default for the DATA is A (nothing stored is ever modified). The cost is paid at read time and in code that must be kept for as long as old rows exist.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. Upcast on read in one chain (`EventSerde.toDomain`), strict, never write back (chosen) | Yes | History stays byte-for-byte; the domain sees one shape; one place to extend. Cost: the upcaster lives as long as the oldest row; every read parses and converts (small CPU); a new version needs a new step and a deployment order (see Negative). |
| B. Migrate in place: rewrite the old rows to the new schema | Yes | Reads become trivial. But the "immutable" log is rewritten, a half-finished migration leaves a mixed log, a bug destroys facts that cannot be recovered, and any copy already given to a consumer differs from the store. Violates the principle of ADR-002. |
| C. Copy-transform: write a new stream or table in the new schema, switch over, keep the old one | Yes | Safe and auditable; double storage, a cut-over window, and positions and event ids change for consumers. The right tool for a breaking change that upcasting cannot express; not built. |
| D. Tolerant reader: ignore unknown fields, default missing ones, no version number | Yes | The Week 07 answer for messages between services (a consumer should survive additions). For a ledger it is dangerous: reading a v1 redemption with a defaulted `points` of 0 silently corrupts every balance computed from it. Rejected for stored facts. |
| E. One reader class per schema version in the domain | Yes | Explicit, but leaks versions into the domain and every consumer; the point of the upcaster is that the domain never learns the old shapes. |
| F. New event type for a breaking change (`PointsRedeemedV2`), keep both | Yes | The usual answer when meaning (not only shape) changes. Needs the sealed `WalletEvent` and every `switch` extended; not built (item 11). |
| G. Upcast on write (convert when appending) | No | Only affects new events, so old rows still need a reader; adds nothing. |

## Decision

Option A, in one class and one rule: the upcast chain is `EventSerde.toDomain(StoredEvent)`, and nothing else in the program interprets a payload.

### The chain

1. Guard: `schemaVersion < 1` or `> CURRENT_SCHEMA` (2) is `UnknownEventException`; a type other than `PointsEarned` or `PointsRedeemed` is `UnknownEventException`.
2. Parse strictly into a tree; a payload that is missing, not valid JSON, or not a JSON object is refused.
3. Step 1 to 2 (`upcastV1ToV2`): require EXACTLY the one field of v1 (`points` for earned, `amount` for redeemed; a different or additional field is refused), read it as an integral `long`, and attach the reason `LEGACY`. A redeemed `amount` becomes `points`.
4. Version 2 (`readV2`): require exactly `points` and `reason`; `reason` must be a string matching the reason pattern.
5. Range: points outside 1..1000000 are refused even in history (an out-of-range fact is not guessed at).
6. To add schema 3: add one step that turns the v2 shape into the v3 shape and chain it here (the comment in the code says so); raise `CURRENT_SCHEMA`.

### Behaviour of the surrounding code

- An unreadable event makes the stream unreadable: `WalletQueryService` lets the exception propagate (`anUnreadableEventFailsTheRebuildLoudly`, which despite its name tests `currentState` with a hand-written schema 7 row; the HTTP answer is by reading the handler a generic 500 `internal_error`, so no payload text leaks), reconcile reports "stream cannot be replayed at version N" as a PROBLEM instead of failing the report, and the projector stops its pass with the checkpoint at the delivered prefix (`aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix`). A poison event therefore blocks that projection until it is fixed, and the worker keeps polling silently (item 20).
- The lab writes v1 through the same `append` as commands, so the legacy row obeys the version check and the unique constraints; the invariant holds for it too (a legacy redemption larger than the balance is 422 `insufficient_points`).
- `/lab/events` returns the RAW payload and the stored `schemaVersion`, which is how a reader sees that a row was not changed.

### Worked examples (ILLUSTRATIVE; values from the header of S08-09)

1. Two current events then two legacy events. M1 earns 100 (c-0001) and redeems 30 (c-0002), both stored with `schemaVersion` 2 (`{"points":100,"reason":"UNSPECIFIED"}`). `append-legacy?type=PointsEarned&amount=50` stores EV-000003, version 3, `{"points":50}`, schemaVersion 1. `append-legacy?type=PointsRedeemed&amount=25` stores version 4 `{"amount":25}`. Wallet: balance 95 at version 4 (70 + 50 - 25); `wallet?asOfVersion=3` gives 120. History reasons: UNSPECIFIED, UNSPECIFIED, LEGACY, LEGACY; points 100, 30, 50, 25; `balanceAfter` 100, 70, 120, 95.
2. Rebuild changes nothing stored. `POST /lab/projection/rebuild` replays 4 events for 1 member; the `/lab/events` body before and after is identical (the row still says `{"amount":25}`), and the history and wallet bodies are identical too.
3. Refused by the lab. `amount=5000` against a balance of 95 is 422 `insufficient_points`; `amount=0` is 422 `invalid_points`; `type=Bogus` is 400; none of them appended anything (4 events remain).
4. Strictness, by test. A v2 payload with an extra field, a v1 payload with the v2 field names, a duplicate property, trailing tokens, a `points` of `1.5` and a schema version 3 are each refused (`EventSerdePlainTest`).

## Consequences

### Positive

- The log is never modified by a software change; old facts are exactly what was recorded.
- The domain, the projector, the snapshot logic and reconcile see one shape; adding schema 3 is one step in one class.
- A malformed or future payload cannot silently change a balance: it fails loudly instead.
- The read model rebuilt from the whole log includes legacy history without a data migration (the S08-09 proof).

### Negative

- Strictness is also a cost: adding even an OPTIONAL field to v2 is a new schema version with an upcaster, unlike the tolerant reader of Week 07 for messages (that contrast is deliberate: a message may be skimmed, a ledger fact may not).
- Rolling upgrade ordering: a new node that writes v3 makes an old node throw `UnknownEventException` on read (500). Deploy readers before writers, or run one node (the lab does).
- The reason `LEGACY` is a synthesised value that also matches the reason pattern, so by reading the pattern a client could send the reason `LEGACY` itself and history could not tell the two apart (UNVERIFIED by a test).
- Only ONE upcast step exists and is tested; a chain of several steps, a breaking change that needs a new event type, and a downcast for old readers are not built (item 11).
- Upcast code and its tests must be kept for as long as any old row exists; there is no tool to find out whether the last v1 row is gone.
- A poison event stops one projection and the failure is not visible in the lab status (item 20); the field order of the lab bodies depends on Jackson 3 (item 23).

## PREDICTED effects

All PREDICTED; nothing was measured and the table is BLANK.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Read cost per event | A JSON parse per event is already paid by every replay; the v1 step adds a field lookup and a constant, which should be small against the parse | a benchmark shows the conversion dominates |
| Rebuild time with many legacy rows | Same order as without them (the same single pass) | the upcast allocates per event enough to show up |
| Operational risk of a schema change | Lower than in-place migration (nothing is rewritten) and higher than a tolerant reader (a new version is mandatory) | a future change turns out to need option C or F |

| Event count | Share of v1 rows | Replay time | Rebuild time | Result |
|---|---|---|---|---|
| (blank) | (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| The serde (25 tests): `upcastV1EarnedGetsTheReasonLegacy`, `upcastV1RedeemedRenamesAmountToPointsAndGetsTheReasonLegacy`, `readingDoesNotChangeTheStoredEvent`, `aSchemaVersionAboveTheCurrentOneIsRefused`, `aV1PayloadInTheWrongShapeIsRefused`, `aV2PayloadWithAMissingOrUnknownFieldIsRefused`, `aDuplicatePropertyIsRefused`, `trailingTokensAreRefused`, `pointsOutsideTheContractRangeAreRefused` | [EventSerdePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/EventSerdePlainTest.java) | C-13, C-18 |
| Every read path upcasts: `legacyEventsAreUpcastDuringTheReplay`, `theHandlerDecidesOnLegacyHistoryThroughTheUpcastChain`, `legacyEventsAreUpcastWhileProjecting`, `legacyEventsAreUpcastForTheReplay`, `anUnreadableEventFailsTheRebuildLoudly` (an unknown schema version in the stream makes `currentState` throw) | [WalletQueryServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletQueryServicePlainTest.java), [WalletCommandHandlerPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/WalletCommandHandlerPlainTest.java), [ProjectionServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ProjectionServicePlainTest.java), [ReconciliationServicePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/application/ReconciliationServicePlainTest.java) | C-13 |
| On the real stack: `legacyEventsAreUpcastOnReadAndTheStoredRowsNeverChange`, `appendLegacyValidatesItsParametersAndKeepsTheInvariant`; contract `legacyEventsAreUpcastOnReadAndStayRawInTheStore`, `appendLegacyValidatesItsParameters`, `replayOfALegacyCommandAnswersFromTheUpcastEvent`, `labEventsShowTheRawStoredPayloadsWithSchemaVersions` | [EventSourcedBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedBehaviourTest.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java) | C-05, C-13 |
| Jackson only in `EventSerde` | [DependencyRulePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java) (`applicationImportsOnlyTheDomainItsPortsAndTheJdkWithJacksonOnlyInEventSerde`, `checkerAllowsJacksonOnlyInEventSerde`) | C-18 |
| Scenario S08-09: 30 assertions (raw rows keep `schemaVersion` 1 and `amount`, history shows LEGACY, balance 95 at version 4 and 120 at version 3, a rebuild changes neither rows nor read side) | [S08-09](../../scenarios/S08-09.sh) | C-13 |

What would make the prediction wrong: a balance of 70 after the legacy appends (the upcaster dropped or mis-read v1, the rename of `PointsRedeemed` is the usual culprit), `schemaVersion` 2 in `/lab/events` after `append-legacy` (the legacy path wrote the current schema), a changed `/lab/events` body after the rebuild (something rewrote rows), or an unknown-event error in `.run/eventsourced.log` (an unrecognised type or version reached the serde). The hypotheses are in the header of S08-09.

## Reversibility

MEDIUM. The upcaster is one class and removing a step is easy, but once real rows of an old version exist the step can never be removed, and the stored schema version numbers are a permanent part of the data. Choosing tolerant reading instead (option D) later would be a behaviour change that risks silent wrong balances.

## Migration trigger

Reconsider when a third schema version is needed (add the step, then review whether a chain of several is still readable and tested), when a change alters MEANING rather than shape (use a new event type, option F, or a copy-transform, option C), when more than one node runs (agree the deployment order readers first, and consider recording the highest schema version each node can read), or when reads are shown to be dominated by conversion (cache the decoded stream, or run a copy-transform and retire the old rows).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [EventSerde](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/EventSerde.java), [UnknownEventException](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/UnknownEventException.java), [WalletQueryService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java), [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [LegacyAppender](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/LegacyAppender.java), [WalletRules](../../apps/eventsourced/src/main/java/com/senior/coinledger/domain/WalletRules.java)
- Known limitations: 17 section 8 [item 11](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md), [item 23](../17-VERIFICATION.md)
