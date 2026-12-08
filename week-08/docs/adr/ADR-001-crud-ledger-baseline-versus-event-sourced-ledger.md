# ADR-001: An event-sourced ledger, set against a deliberately flawed CRUD ledger that implements the same HTTP contract

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was compiled, started, tested or measured. Every number below is PREDICTED, ILLUSTRATIVE or UNVERIFIED; the measurement tables are BLANK.
- Date: 2026-12-08 (generation date).
- Dependencies that could not be verified: Spring Boot 4.0.0 and its starters (check C-01), `build-helper-maven-plugin` 3.6.0 that compiles the shared `contract/` sources into both apps (C-02), the PostgreSQL driver and PostgreSQL 16 for the optional jdbc storage of the event-sourced app (C-03, C-14). Verify on the Mac.
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [ADR-004](ADR-004-idempotent-commands-by-command-id.md), [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md), [ADR-013](ADR-013-time-travel-queries-as-of-version.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

CoinLedger is an invented loyalty wallet. A member earns and redeems points; support looks at the transaction history; a projection worker builds the read model. Everything is simulated: member `M1`, every command id and every balance is fictional.

The story used everywhere in this week: `M1` earns 100 points with command `c-0001` (event `EV-000001`, aggregate version 1, balance 100), then redeems 30 with command `c-0002` (event `EV-000002`, version 2, balance 70). Replaying the stream gives balance 70 at version 2, and the read model catches up to balance 70, `asOfVersion` 2.

The claim "event sourcing gives you history, audit and replay" is a slogan until the same question is put to a plain implementation. The lab therefore builds two applications that answer the SAME HTTP contract and compares them by criteria that are fixed before anything is measured.

Kid-friendly picture: a CRUD ledger is a whiteboard with one number on it per child; you wipe the number and write the new one, and nobody can say what it was last Tuesday. An event-sourced ledger is a notebook where you only ever add lines ("Mia earned 100", "Mia spent 30"); the whiteboard is just somebody's quick copy of the notebook, and if the copy looks wrong you read the notebook again and rewrite the copy.

### Functional requirements

- Two independent applications with the identical contract of the design brief (commands `earn` and `redeem`, queries `/wallet`, `/balance`, `/history`, `/members`, health): `apps/eventsourced` on 127.0.0.1:20801 and `apps/crud` on 127.0.0.1:20802. The shared suite `LedgerContract` (43 declared tests) runs in both; `EventSourcingContract` (32 declared tests) runs in the event-sourced app only.
- The story gives the same business result in both: wallet balance 70, version 2, a history of two entries with `balanceAfter` 100 and 70, and `/balance` 70 after the event-sourced read model has caught up (scenario S08-01).
- The differences must be VISIBLE in five places: time travel (`asOfVersion`), duplicate commands, stale writers, proof that history equals balance (and a way to repair a difference), and the amount of code (scenario S08-11).

### Non-functional requirements

- The comparison must not be rigged: the baseline is flawed on purpose and every flaw is pinned by a test (`CrudFlawTest`, 10 declared tests) and labelled `BASELINE FLAW` in the code. A flaw must never be "fixed".
- No claim that one app is faster, simpler or better in general: the criteria below are narrow and stated. No throughput or latency comparison is made anywhere (the event-sourced app does more work per command: an event append plus an asynchronous projection, see the PREDICTED direction below).
- Both apps bind 127.0.0.1; the baseline is memory only; the event-sourced app runs on memory (default) or PostgreSQL 16 (storage mode `jdbc`).

### Constraints

- Two independent Maven builds, no shared parent. The only shared input is `contract/src/test/java`, added as a test source root by `build-helper-maven-plugin` (UNVERIFIED, C-02; known defect 8: 17 section 8 item 8).
- Java 21, Spring Boot 4.0.0 (UNVERIFIED), Jackson 3, JUnit, no Mockito, no JPA, no Axon or any other event-sourcing framework: the lesson is the mechanism, written by hand.
- The domain is tiny (two event types, one aggregate). That is honest and it matters: see the negative consequences and [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Decision

Build both applications, keep them contract-identical, and compare them by five criteria plus one honest cost line.

| Aspect | Event-sourced app (`com.senior.coinledger`) | CRUD baseline (`com.senior.coinledger.crud`) |
|---|---|---|
| Source of truth | Append-only events per member, each with a per-member aggregate version (`StoredEvent`, `EventStore.append`) | One mutable `MemberAccount`: a balance and a list of mutable `TransactionRecord` rows (`LedgerRepository`) |
| Write path | `WalletCommandHandler`: load state (snapshot plus tail), decide (`WalletRules`), append with the loaded version | `LedgerService.earn` and `redeem`: `synchronized (account)` then `balance = balance + points` and add a row |
| Read path | `/wallet` by replay (strong); `/balance` and `/history` from a read model built by `ProjectionService` (eventually consistent, `stale` flag) | One row, always current, never stale (`stale` is always false) |
| Duplicate command | Same `(memberId, commandId)`: 200 with `Idempotent-Replay: true`, one event; other points or type: 409 `command_conflict` | `commandId` validated and ignored: the same command earns twice |
| Stale writer | `expectedVersion` differs from the stream version: 409 `version_conflict` | `expectedVersion` validated and ignored |
| Past balance | `?asOfVersion=N`: replay of the first N events | 501 `not_supported` |
| History and balance disagree | `/lab/reconcile` finds it, the events are the designated truth, `/lab/projection/rebuild` repairs the read model | `/lab/consistency` finds it, nothing says which side is right, no rebuild exists (`POST /lab/projection/rebuild` answers 404) |
| Event ids | `EV-` plus six digits from the global position | `TX-` plus six digits from a counter (the shared contract accepts either prefix followed by six digits) |

Selection criteria for "better", fixed BEFORE any measurement (a claim without its criterion is not made anywhere in this repository):

1. Can the system answer "what was the balance as of version N" (time travel).
2. Can it recognise a duplicate command and answer it without a second effect.
3. Can it recognise a stale writer.
4. Can it PROVE that history equals balance, and can it repair a difference, with a designated source of truth.
5. How many lines of main source each app needs for the same contract (`wc -l`, a PREDICTED direction, S08-11).

PREDICTED direction, never a measurement: the event-sourced app needs MORE main code than the baseline for the same contract (it has a domain, ports, two adapter sets, a serde with upcasting, a projector, a worker, reconciliation, snapshots), and does MORE work per command (read the stream or snapshot plus tail, append, then asynchronous projection). The prediction would be wrong if the baseline grew the missing features (idempotency table, version column, audit table, as-of queries) until it needed as much code: then the comparison is between two structures that both pay for the features, not between "simple" and "complex".

### What is deliberately flawed in the baseline (pinned by `CrudFlawTest`)

1. No idempotency (`flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`, `flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither`): balance 200 after two earns of 100 with the same command id, `TX-000001` then `TX-000002`, no `Idempotent-Replay` header.
2. No version check (`flaw2AStaleOrFutureExpectedVersionIsAccepted`): `expectedVersion` 5 on an empty ledger and 0 on a ledger at version 1 are both accepted; a malformed value is still refused by the shape check (validated, then ignored).
3. Mutable history (`flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`): `/lab/edit-transaction` rewrites a row without touching the balance; `/lab/consistency` reports the drift.
4. No time travel (`flaw4TimeTravelIsNotSupported`): `asOfVersion` 0, 1, 2 and 99 all answer 501 `not_supported`.
5. In-place balance (`flaw5TheBalanceIsUpdatedInPlaceSoThereIsNoProjectionAndNothingIsEverStale`, `flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign`): under the per-member `synchronized` there is NO lost update in memory (12 threads x 5 earns of 1 give balance 60 and version 60). The weakness is the missing history and idempotency, not a data race (17 section 8 item 2). A database CRUD ledger without a lock, a conditional update or a version column WOULD lose updates; that variant is not built.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. CRUD only, no event-sourced app | Yes | Smallest, easiest to operate, enough when only the current state matters (matrix D-15: choose CRUD when current state is all that matters). Rejected as the whole lab because Week 08 exists to examine the mechanism; right for a real wallet whose only needs are current balance and a simple audit log. |
| B. CRUD plus an append-only audit table written in the same transaction | Yes | Gives history and a basic proof, with far less structure; history is a by-product, not the truth, so replay and time travel need extra queries and the two can still drift if a code path skips the audit write. Not built as a third app (scope); it is the honest rival of this ADR and the reason [ADR-016](ADR-016-when-not-to-use-event-sourcing.md) exists. Right when audit is the only need. |
| C. CQRS without event sourcing (state-stored write model, separate read model fed by change records) | Yes | Separates reads from writes without making the log the truth. Keeps the "two models to align" cost and drops replay and time travel. Not built; the CQRS part is studied inside the event-sourced app ([ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md)). Right when read and write shapes differ but history has no business value. |
| D. Event sourcing through a framework (Axon, EventStoreDB client) | Yes | Production-grade snapshots, upcasters, subscription management. Rejected for the lab: the framework hides exactly the mechanisms this week teaches (version check, dedupe key, checkpoint, upcast). Right for a team that needs the features and not the lesson. |
| E. Both apps behind one contract (chosen) | Yes | The comparison is only fair when the observable behaviour is identical except where the design differs; the contract suites make that checkable. Cost: two code bases, and a baseline that must be kept flawed. |

Selection criteria for the options, in order: (1) the lesson is the mechanism, (2) the comparison is checkable against one contract, (3) every flaw is pinned and honest, (4) the extra code is kept small.

## Consequences

### Positive

- One black-box suite (`LedgerContract`) proves the two apps agree on everything they should agree on; the exceptions are named (time travel, idempotency, version check) and pinned in `CrudFlawTest` and in `EventSourcingContract`.
- Each criterion has a scenario: S08-01 (the story on both), S08-03 (duplicate), S08-04 (stale writer), S08-07 (drift: reconcile and rebuild versus consistency and nothing), S08-11 (the five-question table with numbers read from the running apps).
- The flaws are teaching material that stays correct: because they are pinned, a future "improvement" of the baseline fails a test instead of silently removing the contrast.

### Negative

- Known defect 1 (17 section 8 item 1): the domain is two event types and one aggregate. Event sourcing costs more structure here than a CRUD ledger needs; the lab shows the mechanism, not that event sourcing is the right default.
- Known defect 2 (item 2): the baseline is memory-only and locked per member; it demonstrates missing history, not a database lost update.
- Known defect 7 and 8 (items 7, 8): Spring Boot 4.0.0 and the PostgreSQL driver could not be resolved here; the shared contract sources are a coupling point between two otherwise independent builds.
- Two code bases to keep in step: a change to the contract must be made in both apps and in `contract/`.
- The measured question "is the event-sourced app slower" is deliberately NOT answered. A reader may over-read the code-size table as a quality ranking; it is a cost indicator only.

## Validation

All PREDICTED, none run.

- Black-box: `LedgerContract` (43 declared, both apps) through `CrudContractTest` and `EventSourcedContractTest`; `EventSourcingContract` (32 declared) through `EventSourcedContractTest`. Check C-05.
- The pinned flaws: `CrudFlawTest` (10 declared). Check C-16.
- Parity of the story: S08-01 (38 assertions) on both apps; parity of validation and error bodies: S08-02 (284 assertions).
- The five-question table: S08-11 (23 assertions: 2 apps x 10 plus 3 for code size; the code-size assertions only check that the event-sourced app has at least as many lines as the baseline, the PREDICTED direction).
- Behaviour contrast: S08-03, S08-04 and S08-07 each carry a CRUD contrast section.

| Measurement (BLANK until run) | Event-sourced | CRUD baseline |
|---|---|---|
| Lines of main Java source (`wc -l`, S08-11) | blank | blank |
| Past balance as of version 1 answered (S08-11) | blank | blank |
| Duplicate command detected (S08-11) | blank | blank |
| Stale writer detected (S08-11) | blank | blank |
| Drift detected and repaired (S08-11) | blank | blank |

## Related known defects

17 section 8 items 1, 2, 7, 8 (all OPEN); item 18 for the read-after-write behaviour that only the event-sourced app has.

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-15 state model: CRUD, CQRS or event sourcing; D-04 protecting an invariant), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md).
- Documents: [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md), [README.md](README.md). Week 07 (in-process events and idempotent consumers) is the lab this one builds on: [../../../week-07/README.md](../../../week-07/README.md).
- Source: [LedgerService](../../apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java), [MemberAccount](../../apps/crud/src/main/java/com/senior/coinledger/crud/MemberAccount.java), [TransactionRecord](../../apps/crud/src/main/java/com/senior/coinledger/crud/TransactionRecord.java), [WalletCommandHandler](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java), [WalletQueryService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletQueryService.java), [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java), [QueryController](../../apps/eventsourced/src/main/java/com/senior/coinledger/web/QueryController.java).
- Tests and scenarios: [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java), [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java), [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [S08-01](../../scenarios/S08-01.sh), [S08-03](../../scenarios/S08-03.sh), [S08-04](../../scenarios/S08-04.sh), [S08-07](../../scenarios/S08-07.sh), [S08-11](../../scenarios/S08-11.sh).
