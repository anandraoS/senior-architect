# ADR-016: Default to a state-based store; use event sourcing for one aggregate only for a named trigger and only when the readiness checklist holds

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Check C-16 (the CRUD flaws are real) and C-06 to C-13 (the event-sourced behaviours) are open (UNVERIFIED). Every statement about cost, effort or code size is a PREDICTED direction with its reasoning; the measurement tables are BLANK; no performance claim is made between the two apps.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 1, 2, 3, 4, 6, 11, 12, 13, 14, 15 and 18 (OPEN).
- Related: [ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md).

## Context

### Business context

CoinLedger's two applications answer the same HTTP contract. The CRUD baseline keeps one balance and one list of transactions per member: simple to read, simple to run (PREDICTED to need fewer moving parts), and wrong in five pinned ways (no idempotency, no version check, mutable history, no time travel; and it loses no update in memory only because of a per-member lock, not because of its design). The event-sourced app fixes each of those and pays for it with a log, a version check, a projector with a checkpoint, snapshots, upcasters, reconciliation, two storage adapters and a locking story. Buying a lorry to carry one shopping bag is a bad purchase even if the lorry is excellent; this ADR says how to tell a bag from a warehouse.

The lab shows the MECHANISM of event sourcing, not that it is the right default (17 section 8 item 1): the domain is two event types and one aggregate, and every consequence below is real for a tiny domain and larger for a real one.

### What the lab shows, and what it does not

| Question put to both apps (S08-11) | Event-sourced app | CRUD baseline | Criterion of the comparison |
|---|---|---|---|
| Balance as of version 1? | 200 with 100 (`asOfVersion=1`) | 501 `not_supported` | can the past be answered |
| Same command twice? | second answer 200 with `Idempotent-Replay: true`, one event | 201, earned twice (balance 170 after the story) | is a duplicate detected |
| Stale writer (`expectedVersion` 0 on a stream that moved on)? | 409 `version_conflict` | 201 accepted | is a stale writer detected |
| History equals balance, and can a difference be repaired? | `reconcile` finds a corrupted read model, `rebuild` heals it | `consistency` finds an edited row, nothing says which side is right and nothing repairs it | can it prove and repair |
| Lines of main source | PREDICTED larger | PREDICTED smaller | cost in code (a direction only) |

It does NOT show: that event sourcing is faster, cheaper to run or simpler (the event-sourced app does MORE work per command: an append plus an asynchronous projection), that the baseline cannot be improved, how a long-lived system behaves over years of schema changes (item 11), a multi-node deployment, security (item 5), erasure (item 6), or any regulatory outcome.

### Constraints

- This is a decision record for a learner and a reviewer: it must give a default, a trigger list and a checklist that can be applied to the next system, and say what would change the answer.
- Honest scope: event sourcing, CQRS and messaging are three separate choices. The lab uses the first two together; `/wallet` is a strongly consistent read on the write side, `/balance` and `/history` are the eventually consistent query side (ADR-005); no event is published to anyone (the transactional outbox is Week 10, brokers Week 11).

## Alternatives considered

The safest default for the TEAM is B (state-based, the simplest thing that can be operated); the safest default for the DATA is a state-based store with an append-only history table (C), which gives most of the audit value at a fraction of the cost.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. Event-source every aggregate by default | No | Pays the full mechanism for data that has no use for it (profiles, settings, catalogues); schema evolution and erasure become permanent obligations for all of it. |
| B. Default to a state-based store (CRUD); event-source one aggregate only for a named trigger and a passed checklist (chosen) | Yes | Matches cost to need. Cost: a second style in the codebase for the aggregate that needs it. |
| C. State-based with an append-only transaction table, a version column and a command-id table ("event sourcing light") | Yes | Gives idempotency (unique command id), optimistic concurrency (version column), a durable history and, by summing rows up to a number, past balances, with ordinary SQL and no projector. Does not give upcasting of stored facts, multiple independent projections, or replay of derived state. The honest competitor for a wallet. |
| D. State-based plus change-data-capture or an audit trigger | Yes | Audit trail without changing the model; the trail is derived and can be incomplete; no replay into the domain. |
| E. Temporal or bitemporal tables | Yes | Native "as of" queries and corrections with valid time; database-specific. |
| F. Event sourcing with a purpose-built product | Yes | The production route when the checklist holds and the team lacks time to own a store, projector and rebuild tooling; out of scope for a lab whose lesson is the hand-written mechanism. |
| G. CQRS without event sourcing | Yes | Separate read model fed by change events from a state-based write side; solves read scaling without the log. |

## Decision

Option B: the default is a state-based store. An aggregate may be event-sourced when AT LEAST ONE trigger is named, with a person who owns it, AND every item of the checklist holds with a demonstration.

### Triggers (at least one)

1. The business must reconstruct past states or explain every change (dispute handling, audit-style review). Event sourcing makes this possible; it does not by itself make a system compliant, and no compliance outcome is claimed (the lab builds no authentication, no tamper evidence and no erasure: items 5 and 6).
2. Many independent consumers need the same facts in different shapes, and each should be rebuildable from the log (several read models, search, analytics).
3. The domain is naturally a sequence of facts that must never be edited (a ledger), and corrections are new facts.
4. Concurrent writers to one aggregate need an explicit conflict model (the version check) rather than last-write-wins.
5. The history itself is a product feature (statements, timelines, replays).

### Readiness checklist (all must hold; each item names its demonstration in this lab)

| # | Item | Demonstration in the lab |
|---|---|---|
| 1 | The team can accept eventually consistent reads and design the client around the `stale` flag (or reads from the write side) | S08-05, `/balance` versus `/wallet` (ADR-005) |
| 2 | Every command is idempotent by a client-supplied key, with a defined conflict answer | S08-03 (ADR-004) |
| 3 | Concurrent writers are handled by a version check and a bounded retry, and an invariant (a balance never negative) is checked from outside | S08-04 (ADR-003) |
| 4 | There is a plan for schema evolution (upcasters, a rule for new event types, the deployment order readers first) | S08-09 (ADR-010; only one step exists: item 11) |
| 5 | Derived data can be rebuilt and checked against the log, and someone owns the reconciliation | S08-07 (ADR-008; reconcile is O(total events): item 13) |
| 6 | Duplicate and out-of-order delivery to every consumer is tolerated | S08-06 (ADR-007) |
| 7 | There is a stance on erasure and personal data (crypto-shredding, redaction events, or no personal data in events) | NOT built (item 6): a checklist item the lab fails on purpose |
| 8 | The write path's throughput ceiling is known (one lock, one writer at a time in the lab) and acceptable | ADR-012, blank tables (item 3) |
| 9 | The team can operate it: a projector with a checkpoint, a way to see lag and failures, a runbook | partly: the worker's failures are swallowed and not shown (item 20) |
| 10 | The cost was written down and the benefit was measured against the cheaper option C | S08-11, blank tables |

### What to do when the answer is "not yet"

Use option C (append-only table, version column, command-id table) for the wallet and keep the facts you need as rows; write the events down in the design so that a later move to a log is a migration of data, not a redesign (the Week 10 outbox and the Week 11 brokers are the steps that publish them).

### Worked examples (ILLUSTRATIVE; criteria, not measurements)

1. The loyalty wallet (this lab's domain). Triggers 1, 3 and 4 plausibly hold for a points ledger (disputes, immutable facts, concurrent redeems); checklist item 7 (erasure) and 9 (operations) are not satisfied by the lab. Decision: event sourcing is defensible for the wallet AGGREGATE, and option C is a serious alternative that gives idempotency, a version check and a durable history with far less machinery. The lab cannot say which is cheaper over the long run; it has no measurement, only the PREDICTED direction that the event-sourced app needs more code.
2. The member profile (name, address, communication preferences). No trigger: nobody reconstructs past versions, the personal data makes immutable storage a liability (item 6), and updates are last-writer-wins by nature. Decision: state-based store. Event sourcing here would turn every privacy request into an engineering project.
3. The product catalogue or the list of reward items. Reference data, read-heavy, edited rarely; history is not a feature. Decision: state-based, optionally with CDC or an audit table (option D).
4. A point-in-time statement report across all members. The per-member `asOfVersion` of ADR-013 does not answer it; a global position or a reporting store is needed. The lesson is that event sourcing does not remove the need to design the query.

## Consequences

### Positive

- The cost of the mechanism is paid only where a trigger justifies it.
- The decision is falsifiable: each checklist item has a demonstration and the lab's own failures (items 7 and 9) are listed rather than hidden.
- The comparison is made on criteria (can the past be answered, is a duplicate or a stale writer detected, can drift be proven and repaired), not on speed.
- It keeps the vocabulary straight: event sourcing, CQRS and publishing are separate decisions, so a team can take one without the others.

### Negative

- Two storage styles in one codebase for the aggregate that is event-sourced; two sets of skills to maintain.
- The checklist is a judgement aid, not a calculation; two teams can score it differently.
- The lab's evidence is thin: one tiny domain, one machine, nothing run (item 1), and no long-lived schema history (item 11).
- Option C is described but not built, so its claimed cost is reasoning, not experience.
- Once a stream is event-sourced, reversing the choice means writing the current state out and giving up history, and erasure remains hard (item 6).
- Eventual consistency (item 18), the projector's lag (item 4), the in-memory held events (item 12) and the O(total events) reconciliation (item 13) are standing costs of the chosen path; the dedupe key is kept for ever (item 14); `recordedAt` is informational (item 15).

## PREDICTED effects

All PREDICTED; no measurement exists. The tables are BLANK and are filled on the Mac with the S08-11 scenario and the measurement commands of `11-PERFORMANCE.md`.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Main source lines | Larger for the event-sourced app: it has an event model, ports and two adapters, a projector, snapshots, reconciliation and a serde, none of which the baseline has (S08-11 asserts at least as many lines, a direction only) | the baseline grew features that close the gap, or measurement shows otherwise |
| Work per command | More for the event-sourced app: a state load (snapshot plus tail), an append, a possible snapshot, and an asynchronous projection later; the baseline updates one row under a lock | the baseline is moved to a database with its own version column and command table (then the gap narrows) |
| Read latency of `/balance` | Not slower than the baseline's balance read by construction (a read-model lookup); but possibly stale | the projector falls behind (the lag is visible in `stale`) |
| Operational burden | Higher for the event-sourced app (lag, checkpoint, rebuild, reconcile, schema versions) | tooling makes these routine (runbooks, dashboards) |
| Defects it prevents | Duplicate commands and stale writers are rejected by construction; the baseline accepts both (pinned by `CrudFlawTest`) | the baseline gains an idempotency table and a version column (option C) |

| Measure | Event-sourced | CRUD baseline | Option C (if built) | Result |
|---|---|---|---|---|
| Main source lines | (blank) | (blank) | (blank) | (blank) |
| p50 / p95 command latency | (blank) | (blank) | (blank) | (blank) |
| Operational steps to recover from a bad derived value | (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| The five baseline flaws are pinned (10 tests): `flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`, `flaw2AStaleOrFutureExpectedVersionIsAccepted`, `flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`, `flaw4TimeTravelIsNotSupported`, `flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign` | [CrudFlawTest](../../apps/crud/src/test/java/com/senior/coinledger/crud/CrudFlawTest.java) | C-16 |
| The event-sourced counterparts: `aDuplicateCommandReplaysWith200TheSameBodyAndTheReplayHeader`, `staleAndFutureExpectedVersionsAnswer409VersionConflictNamingTheCurrentVersion`, `timeTravelAnswersTheWalletAsOfEveryVersion`, `aCorruptReadModelIsFlaggedByReconcileAndHealedByRebuild` | [EventSourcingContract](../../contract/src/test/java/com/senior/coinledger/contract/EventSourcingContract.java), [LedgerContract](../../contract/src/test/java/com/senior/coinledger/contract/LedgerContract.java) | C-05, C-06 to C-11 |
| The comparison table read from both running apps: 23 assertions (10 per app plus 3 on code size, the last a predicted direction) | [S08-11](../../scenarios/S08-11.sh) | C-16 |
| The same story on both apps and the contrast on duplicates, stale writers and drift | [S08-01](../../scenarios/S08-01.sh), [S08-03](../../scenarios/S08-03.sh), [S08-04](../../scenarios/S08-04.sh), [S08-07](../../scenarios/S08-07.sh) | C-06, C-07, C-08, C-11 |
| The checklist demonstrations | [S08-05](../../scenarios/S08-05.sh), [S08-06](../../scenarios/S08-06.sh), [S08-09](../../scenarios/S08-09.sh) | C-09, C-10, C-13 |

What would make the prediction wrong: a CRUD baseline answer of 200 for a repeated earn, 409 for a stale `expectedVersion`, or a time-travel body (the baseline was improved and the pinned flaw disappeared, which `CrudFlawTest` would catch); an event-sourced app that accepts a repeated `commandId` twice; or a line count where the baseline is larger. The hypotheses are in the header of S08-11.

## Reversibility

HIGH while the decision is a default and a checklist (nothing is built from it). MEDIUM to LOW once a real aggregate is event-sourced: going back means writing the current state and abandoning history, and going forward again means migrating facts into a log.

## Migration trigger

Reconsider the default when a second aggregate shows a trigger and passes the checklist (event-source it, and consider an event-store product, option F), when a measured benchmark shows that option C gives the wallet's benefits at lower cost (adopt C and keep the events as design documents), when erasure or personal-data rules reach the event data (build crypto-shredding or redaction events first, item 6), when the read side must scale separately (option G, CQRS without the log), or when the facts must leave the service (the transactional outbox of Week 10 and the brokers of Week 11; the in-process events of Week 07 are the smaller step, see [Week 07](../../../week-07/README.md)).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../15-LEADERSHIP.md](../15-LEADERSHIP.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [LedgerService](../../apps/crud/src/main/java/com/senior/coinledger/crud/LedgerService.java), [crud LabController](../../apps/crud/src/main/java/com/senior/coinledger/crud/web/LabController.java), [WalletCommandHandler](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java), [ProjectionService](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/ProjectionService.java)
- Known limitations: 17 section 8 [item 1](../17-VERIFICATION.md), [item 2](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 4](../17-VERIFICATION.md), [item 6](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 14](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md)
