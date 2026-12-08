# Week 08 architecture decision records (CoinLedger event-sourced loyalty wallet)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision whose evidence is still pending: nothing was compiled, started, tested or measured, and no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S08-01 .. S08-12 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the known-limitations list ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 8, cited as "17 section 8 item N"; items 1 to 27, all OPEN). Test counts are declared `@Test` methods read from the files, never executions; [../10-TESTING.md](../10-TESTING.md) recounts them. Numbers in the records are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. No record claims that event sourcing is better, faster or simpler than the CRUD ledger before it was measured, and none claims a throughput or latency difference between the two applications: each record states its criterion, a PREDICTED direction, the reasoning and when the prediction would be wrong. Item 1 applies to every record: a domain of two event types and one aggregate costs more structure under event sourcing than a CRUD ledger needs; the lab shows the mechanism, not that it is the right default ([ADR-016](ADR-016-when-not-to-use-event-sourcing.md)).

Everything is simulated: CoinLedger is an invented loyalty wallet, member `M1`, the command ids `c-0001` and `c-0002` and every point value are fictional. The story used by every record: `M1` earns 100 (`c-0001`, `EV-000001`, version 1, balance 100) and redeems 30 (`c-0002`, `EV-000002`, version 2, balance 70); the read model catches up to balance 70, `asOfVersion` 2. All ports bind 127.0.0.1 (20801 event-sourced application, 20802 CRUD baseline, 20805 PostgreSQL 16 used only by the event-sourced application in storage mode `jdbc`). The only secret of the week is the database password, generated per run by the scripts, kept in `.run/db-password` and handed over only through the environment variable `CL_DB_PASSWORD` for the one command that needs it; it appears in no record ([ADR-014](ADR-014-lab-guard-host-header-and-custom-header.md) and [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md) describe the surrounding rules).

Decision date of all sixteen records: 2026-12-08 (generation date).

## 1. Index

| ID | Title | Status | Decision in one line | Main evidence (tests, scenarios, items) |
|---|---|---|---|---|
| [ADR-001](ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md) | CRUD ledger baseline versus event-sourced ledger | Accepted; Boot 4.0.0 and build-helper UNVERIFIED (C-01, C-02) | Build the same HTTP contract twice, as an event-sourced CQRS application and as a deliberately flawed CRUD ledger, and compare them by five stated criteria (past balance, duplicate, stale writer, proof and repair, code size), never by speed. | `CrudFlawTest` 10, `LedgerContract` 43, `EventSourcingContract` 32; S08-01, S08-03, S08-04, S08-07, S08-11; items 1, 2, 7, 8 |
| [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md) | Events as the source of truth and the aggregate version | Accepted; items 3, 6, 14, 15 OPEN | Immutable events are the only truth, state is a fold of them (`WalletState.apply` never validates, `WalletRules` decides), the per-member version is contiguous and orders concurrency, the global position orders the projector and the event id. | `WalletStatePlainTest` 11, `WalletRulesPlainTest` 16, `InMemoryEventStorePlainTest` 10, `WalletQueryServicePlainTest` 21; S08-01, S08-09; items 3, 6, 14, 15 |
| [ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md) | Optimistic concurrency: expected version and bounded retry | Accepted; PostgreSQL behaviour UNVERIFIED (C-14, C-15); items 3, 9, 21, 22 OPEN | The store compares versions atomically; a client `expectedVersion` that differs is a 409 `version_conflict`; a command without one is re-read and re-decided up to 3 attempts in total, then 409. | `WalletCommandHandlerPlainTest` 31, `EventSourcedBehaviourTest` 36, `JdbcEventStoreAdapterTest` 11 (gated); S08-04; C-08; items 3, 9, 21, 22 |
| [ADR-004](ADR-004-idempotent-commands-by-command-id.md) | Idempotent commands by command id | Accepted; items 9, 14, 22 OPEN | The pair `(memberId, commandId)` is stored with the event under a unique constraint; a repeat is answered from the stored event (200, `Idempotent-Replay: true`, balance at the original version) and appends nothing; another type or points is 409 `command_conflict`. | `WalletCommandHandlerPlainTest`, `InMemoryEventStorePlainTest`, `EventSourcingContract`, `CrudFlawTest` flaw 1; S08-03; C-07; items 9, 14, 22 |
| [ADR-005](ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md) | CQRS: separate read model and its staleness contract | Accepted; items 4, 12, 18, 20 OPEN | `/wallet` is strongly consistent (snapshot plus tail, never the read model); `/balance` and `/history` come from the asynchronous read model and say so with `asOfVersion`, `headVersion` and `stale`. | `WalletQueryServicePlainTest` 21, `InMemoryReadModelStorePlainTest` 7, `EventSourcedBehaviourTest`; S08-05, S08-01; C-06, C-09; items 4, 12, 18, 20 |
| [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md) | Pull-based projector with checkpoint | Accepted; items 3, 4, 9, 12, 20, 21, 22 OPEN | A polling worker reads "everything after my checkpoint" under one lock, applies it and stores the last position delivered; `auto` mode has a daemon thread, `manual` mode only the lab `step`; pause is exact. | `ProjectionServicePlainTest` 23, `ProjectionWorkerPlainTest` 13, `InMemoryStoresMiscPlainTest` 5; S08-05, S08-06, S08-10; C-09, C-15; items 3, 4, 12, 20, 21 |
| [ADR-007](ADR-007-duplicate-and-out-of-order-events-at-the-projector.md) | Duplicate and out-of-order events at the projector | Accepted; items 4, 9, 12, 20, 22 OPEN | By aggregate version: a version already applied is `DUPLICATE_IGNORED`, a version that skips ahead is held in memory and drained when its predecessors arrive, the next version is applied; the read model's primary key is the last line of defence. | `ProjectionServicePlainTest`, `InMemoryReadModelStorePlainTest`, `EventSourcingContract`; S08-06; C-10; items 4, 12, 20, 22 |
| [ADR-008](ADR-008-projection-rebuild-and-reconciliation.md) | Projection rebuild and reconciliation | Accepted; items 10, 12, 13, 19, 20, 21 OPEN | Reconcile every member against a FULL replay (never through a snapshot) and report problems without repairing; heal the read model with a rebuild that replays the whole store through the live delivery path. | `ReconciliationServicePlainTest` 15, `ProjectionServicePlainTest`, `CrudFlawTest` flaw 3; S08-07, S08-09, S08-11; C-11; items 10, 12, 13, 19, 20 |
| [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md) | Snapshots as an optimisation, never a source of truth | Accepted; items 10, 19 OPEN | A snapshot every `coinledger.snapshot.every` events (default 5, 0 is off) shortens the replay; a failed save is swallowed and counted; an implausible snapshot is ignored; reconcile and a delete are the safety net. | `SnapshotServicePlainTest` 14, `WalletQueryServicePlainTest`; S08-08; C-12; items 10, 19 |
| [ADR-010](ADR-010-event-schema-evolution-with-upcasters.md) | Event schema evolution with upcasters | Accepted; item 11 OPEN | Writing is always the current schema v2; reading upcasts v1 to v2 in memory (reason `LEGACY`, `amount` renamed to `points`); stored rows are never rewritten; an unknown type or a version above 2 is refused. | `EventSerdePlainTest` 25, `EventSourcingContract`; S08-09; C-13; item 11 |
| [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md) | Event store ports with memory and PostgreSQL adapters | Accepted; items 7, 9, 22, 27 OPEN | Four ports (`EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore`) with a memory adapter set (default) and a jdbc adapter set chosen by `coinledger.storage`; the dependency rule is checked by plain tests, no ArchUnit. | `DependencyRulePlainTest` 15, `InMemoryEventStorePlainTest`, `JdbcEventStoreAdapterTest` (gated); S08-10; C-03, C-14, C-18; items 7, 9, 22, 27 |
| [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md) | PostgreSQL event table constraints and serialised appends | Accepted; PostgreSQL behaviour UNVERIFIED (C-14, C-15); items 3, 9, 22, 24 OPEN | Unique `(member_id, version)` and `(member_id, command_id)`, `event_position_seq`, and one advisory lock `pg_advisory_xact_lock(8008)` per append so commit order equals position order; a unique violation is translated after the rollback. | `JdbcEventStoreAdapterTest` 11, `JdbcSnapshotAndCheckpointAdapterTest` 7, `EventSourcedJdbcBehaviourTest` 5 (all gated); S08-10; C-14, C-15; items 3, 9, 22, 24 |
| [ADR-013](ADR-013-time-travel-queries-as-of-version.md) | Time travel queries as of version | Accepted; item 25 OPEN | `?asOfVersion=N` replays the first N events (0 gives balance 0, version 0; above the head is 404 `version_not_found`); a snapshot is used only at or below N; the CRUD baseline answers 501. | `WalletQueryServicePlainTest`, `EventSourcingContract`, `CrudFlawTest` flaw 4; S08-01, S08-08; C-06; item 25 |
| [ADR-014](ADR-014-lab-guard-host-header-and-custom-header.md) | Lab guard: flag, Host check and custom header | Accepted; items 5, 21, 26 OPEN | `/lab/**` answers 404 unless the flag is on, then needs a loopback `Host` (403 `forbidden_host`) and, for a POST, the header `X-CoinLedger-Lab: 1` (400 `lab_header_required`); no CORS; startup checks refuse bad configuration naming the property, never a value. | `LabGuardPlainTest` 7 per app, `EventSourcedLabOffTest` 5, `CrudLabOffTest` 4, `StartupChecksPlainTest` 11; S08-02, S08-12; C-17; items 5, 21, 26 |
| [ADR-015](ADR-015-testing-event-sourced-code-given-when-then-and-replay.md) | Testing event-sourced code: given-when-then and replay | Accepted; items 9, 16, 23 OPEN | Plain given-when-then tests over events and fakes for the domain and use cases, shared black-box contract suites for both apps, PostgreSQL-gated tests that skip without a database, and a replay check as the universal oracle. | whole test tree, `DependencyRulePlainTest`; C-18, C-19; items 9, 16, 23 |
| [ADR-016](ADR-016-when-not-to-use-event-sourcing.md) | When not to use event sourcing | Accepted; items 1, 2, 6, 11 OPEN | Prefer CRUD, or CRUD plus an audit table, unless history, replay or audit have business value and the team can carry event schemas and projections; decide by stated criteria, never by a speed claim. | Whole week as evidence, [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md); S08-11; items 1, 2, 6, 11 |

The "Main evidence" and item cells of ADR-009 to ADR-016 summarise the design contract; each record's own Validation section and its list of related known defects are authoritative. Status vocabulary: ACCEPTED (decided for Week 08), PROPOSED, SUPERSEDED BY ADR-nnn, DEPRECATED. All sixteen records are ACCEPTED at generation time, with the evidence status "generated / not executed".

## 2. How to read these records

1. Start with ADR-001: why there are two applications and by which criteria they are compared.
2. Read ADR-002 to ADR-004 as the write side: what an event and an aggregate version are (002), how two writers are kept apart (003) and how a repeated command is recognised (004).
3. Read ADR-005 to ADR-008 as the read side: why reads are split and how staleness is exposed (005), how the projector moves (006), how it survives duplicates and gaps (007), and how derived data is checked and rebuilt (008).
4. Read ADR-009 and ADR-010 as the two long-term costs that event sourcing adds: snapshots for speed and upcasters for old events.
5. Read ADR-011 and ADR-012 as the storage story: the ports with two adapter sets, and what PostgreSQL has to guarantee.
6. Read ADR-013 for the one new question the design can answer (what was the balance at version N), then ADR-014 and ADR-015 as the supporting decisions: the lab guard and how the code is tested.
7. Read ADR-016 last: when NOT to use any of this.
8. Every record has the same sections in the same order (section 3). The Status section says what is decided and what is only generated; Validation names tests, scenarios and check IDs and says PREDICTED wherever nothing ran.

Records by concept, for readers who start from a name:

| Concept | Records |
|---|---|
| Event sourcing versus CRUD, state model | ADR-001, ADR-002, ADR-016 |
| Immutable events, aggregate version, global position | ADR-002, ADR-012 |
| Commands versus events, decide then apply | ADR-002, ADR-003, ADR-004 |
| Optimistic concurrency, `expectedVersion`, bounded retry | ADR-003, ADR-012 |
| Idempotent commands, `commandId`, `Idempotent-Replay` | ADR-004, ADR-012 |
| CQRS, strong versus eventual reads, the `stale` flag | ADR-005, ADR-006, ADR-013 |
| Projector, checkpoint, polling worker, lag | ADR-006, ADR-005 |
| Duplicate and out-of-order events, held events | ADR-007, ADR-006 |
| Rebuild, reconciliation, corruption | ADR-008, ADR-009, ADR-010 |
| Snapshots | ADR-009, ADR-013 |
| Event schema versions, upcasting on read | ADR-010, ADR-008 |
| Ports, memory and PostgreSQL adapters, dependency rule | ADR-011, ADR-012, ADR-015 |
| Time travel, `asOfVersion` | ADR-013, ADR-009 |
| Security posture of the lab, startup checks | ADR-014 |
| Testing approach | ADR-015, ADR-011 |
| How to choose | ADR-016, ADR-001 |

## 3. Template used by every record

1. Title.
2. Status: decision status, evidence status (GENERATED / NOT EXECUTED), date, related records.
3. Context: business context (with a kid-friendly picture), functional and non-functional requirements, constraints.
4. Decision, with the real class names that implement it, and worked examples where they help.
5. Alternatives considered: a table with at least two viable options, honest trade-offs, the selection criteria and the condition under which a rejected option would be right.
6. Consequences: positive and negative, including the PREDICTED direction and when the prediction would be wrong.
7. Validation: tests, scenarios and check IDs that exercise the decision (class and method names), what is PREDICTED or UNVERIFIED, blank measurement tables where a measurement is pending.
8. Related known defects: "17 section 8 item N".
9. Links: foundation files, sibling documents, real source files, tests and scenarios.

## 4. Decision map

An arrow means "constrains or is relied on by". Dashed arrows mean "is exercised by". All nodes describe a simulated, local laboratory.

```mermaid
flowchart LR
    A1["ADR-001 CRUD baseline vs event-sourced ledger"] --> A2["ADR-002 Events and aggregate version"]
    A2 --> A3["ADR-003 Optimistic concurrency, bounded retry"]
    A2 --> A4["ADR-004 Idempotent commands"]
    A2 --> A5["ADR-005 CQRS and staleness contract"]
    A5 --> A6["ADR-006 Pull-based projector, checkpoint"]
    A6 --> A7["ADR-007 Duplicates and out-of-order"]
    A7 --> A8["ADR-008 Rebuild and reconciliation"]
    A2 --> A9["ADR-009 Snapshots"]
    A2 --> A10["ADR-010 Upcasters"]
    A2 --> A11["ADR-011 Ports, memory and PostgreSQL"]
    A11 --> A12["ADR-012 PostgreSQL constraints and advisory lock"]
    A3 --> A12
    A4 --> A12
    A6 --> A12
    A9 --> A13["ADR-013 Time travel asOfVersion"]
    A5 --> A13
    A14["ADR-014 Lab guard"] --> A6
    A11 --> A15["ADR-015 Testing: given-when-then, replay"]
    A8 --> A15
    A1 --> A16["ADR-016 When not to use event sourcing"]
    A10 --> A16
    A3 -.-> T3["WalletCommandHandlerPlainTest, S08-04"]
    A4 -.-> T4["EventSourcingContract, S08-03"]
    A6 -.-> T6["ProjectionWorkerPlainTest, S08-05"]
    A7 -.-> T7["ProjectionServicePlainTest, S08-06"]
    A8 -.-> T8["ReconciliationServicePlainTest, S08-07"]
    A9 -.-> T9["SnapshotServicePlainTest, S08-08"]
    A10 -.-> T10["EventSerdePlainTest, S08-09"]
    A12 -.-> T12["JdbcEventStoreAdapterTest, S08-10 (needs PostgreSQL)"]
    A14 -.-> T14["LabGuardPlainTest, S08-12"]
    A1 -.-> T1["CrudFlawTest, S08-11"]
```

## 5. How the records map to the scenarios and the other documents

| Scenario | What it proves | Records |
|---|---|---|
| S08-01 | The story on both apps: wallet 70 at version 2, history 100 and 70, `/balance` catches up; time travel on the event-sourced app only | ADR-001, ADR-002, ADR-005, ADR-013 |
| S08-02 | Validation and error parity table, error body, lab guard on both apps | ADR-014, ADR-001 |
| S08-03 | Duplicate command ignored (200, replay header, one event); the baseline earns twice | ADR-004, ADR-001 |
| S08-04 | Stale `expectedVersion` rejected; 12 parallel redeems keep the invariant; the baseline accepts a stale writer | ADR-003, ADR-012, ADR-001 |
| S08-05 | Delayed projection visibly stale, then catches up (automatic and manual mode) | ADR-005, ADR-006 |
| S08-06 | Duplicate and out-of-order delivery at the projector | ADR-007, ADR-006 |
| S08-07 | Corrupted read model found by reconcile and healed by rebuild; the baseline can detect drift only | ADR-008, ADR-001 |
| S08-08 | Snapshots: interval, deleting them changes nothing, a corrupted one is flagged | ADR-009, ADR-013, ADR-008 |
| S08-09 | Schema evolution without losing history; rebuild includes legacy events | ADR-010, ADR-008 |
| S08-10 | PostgreSQL parity and durability across a restart (needs PostgreSQL) | ADR-011, ADR-012, ADR-006 |
| S08-11 | The comparison table with numbers read from both apps | ADR-001, ADR-016, ADR-008 |
| S08-12 | Startup safety and lab guard | ADR-014, ADR-011 |

The five scenarios of the spec for this week and the records that carry them:

| Spec scenario | Scenario files | Records |
|---|---|---|
| Balance 70 after replay | S08-01 | ADR-002, ADR-005, ADR-013 |
| Duplicate event ignored | S08-03 (command side), S08-06 (projector side) | ADR-004, ADR-007 |
| Stale version rejected | S08-04 | ADR-003 |
| Delayed projection visibly stale, then catches up | S08-05 | ADR-005, ADR-006 |
| Rebuild projection and evolve the event schema without losing history | S08-07, S08-09 | ADR-008, ADR-010 |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 protecting an invariant, D-06 messaging approach, D-13 in-process structure, D-15 state model: CRUD, CQRS or event sourcing), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md).

Related Week 08 documents: [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../12-SECURITY.md](../12-SECURITY.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md), [../../SCENARIO_COVERAGE.md](../../SCENARIO_COVERAGE.md), [../../README.md](../../README.md). Week 07 built the in-process event bus and idempotent consumers that this week builds on ([../../../week-07/README.md](../../../week-07/README.md)); Week 10 (transactional outbox and saga) turns a stored event into a published one and Week 11 (brokers) delivers it; both are later labs, not prerequisites of these records.

## 6. How to add or change an ADR

1. Take the next free number (ADR-017, ...) and a file name `ADR-NNN-short-kebab-title.md` in this folder; one decision per record.
2. Copy the section list of section 3 and keep the order. Write the status line as `GENERATED / NOT EXECUTED` until a check has run.
3. List at least two viable options with honest trade-offs, including the option you reject and the condition under which it would be right; state the selection criteria in order.
4. Cite evidence by class and method name and by scenario and check ID. If nothing exercises the decision yet, name the pending check instead of implying coverage. Never write that something passed, ran or was measured unless a result is recorded in [../17-VERIFICATION.md](../17-VERIFICATION.md).
5. Label every number PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Mark anything that depends on macOS, Maven resolution, `build-helper-maven-plugin`, the PostgreSQL driver, Docker or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour as "verify on the Mac".
6. Keep every link valid: foundation files as `../../../00-foundation/X.md`, sibling documents as `../NN-NAME.md`, source files by a relative path that exists. Do not hard-code section numbers of other documents except "17 section 8 item N" and the check IDs.
7. Add a row to the index in section 1 and a node and arrows to the decision map in section 4.
8. Do not edit an accepted record to change its decision: add a new record that supersedes it and update the Status line of the old one (`SUPERSEDED BY ADR-nnn`). If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
9. Never write a password value, a password-looking example or a connection string with a password; name the environment variable (`CL_DB_PASSWORD`, `CL_DB_ADMIN_PASSWORD`) and nothing else. Security decisions: when the safest option and the convenient option differ, name both, label the safest, explain the trade-off and state which one the code implements (see ADR-014).
10. Do not claim a regulatory outcome (audit, erasure): state what the design makes possible and what is not built (17 section 8 item 6).
