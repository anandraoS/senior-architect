# 22 - Decision defense (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. This document prepares you to defend the key decisions of Week 08 in front of a skeptical reviewer AND to attack them yourself: for each decision the alternatives, the trade-offs, the questions a reviewer would ask with honest answers, the evidence that exists (and the evidence that is missing), and the measurable condition that would reverse the decision. Nothing was run. Every number is COUNTED BY READING (a file or line count of the generated sources, including comments and blank lines), declared in the brief or the test headers (10-TESTING.md recounts), PREDICTED (derived from the code by reading), ILLUSTRATIVE (a worked example), an ASSUMPTION or an ESTIMATE. No throughput or latency difference between the two apps is claimed anywhere: the event-sourced app does more work per command (an event append plus an asynchronous projection), so the PREDICTED direction is "not faster", the measurement tables are BLANK, and the prediction would be wrong if the baseline's per-member lock and list update were costlier than the append path. Statements about frameworks and products (Axon, EventStoreDB, Kafka, Debezium, PostgreSQL logical decoding, temporal tables) are UNVERIFIED background. Commands that depend on macOS, Maven resolution, the PostgreSQL driver, Docker, or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are "verify on the Mac". Known defects are cited as "17 section 8 item N". The members, the teams and the reviewers are fictional. No password or secret appears here; the only secret of Week 08 is the generated database password, carried by the environment variable `CL_DB_PASSWORD` and never written down.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [13-QUESTIONS.md](13-QUESTIONS.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [adr/README.md](adr/README.md) and the sixteen ADRs (listed with their links in section 4), [../SCENARIO_COVERAGE.md](../SCENARIO_COVERAGE.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariant under concurrent writers, D-15 state model: CRUD, CQRS or event sourcing, D-24 migration style), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. Decision register

| ID | Decision | Alternatives rejected | Why (one line) | ADR | Reversal cost |
|---|---|---|---|---|---|
| DD-01 | build the same HTTP contract twice: an event-sourced CQRS app and a deliberately flawed CRUD baseline, and compare behaviour (not speed) | event-sourced only; a CRUD app that is not flawed on purpose; a database-backed CRUD baseline | a claim about what event sourcing buys needs a counterexample whose flaws are pinned by `CrudFlawTest` | [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md) | low (the baseline is a separate app) |
| DD-02 | immutable events with a per-member aggregate version are the source of truth; balances are derived | mutable balance plus an audit table; state snapshots only | history, replay and "prove the balance" are requirements the mechanism must serve | [ADR-002](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md) | very high (everything derives from it) |
| DD-03 | optimistic concurrency with `expectedVersion`; bounded retry (3 attempts in total) when none is given | pessimistic lock per member; unbounded retry; no check | the store reports the loser; re-deciding on fresh state keeps the invariant | [ADR-003](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md) | low |
| DD-04 | idempotent commands by (member, `commandId`), replay answers 200 with `Idempotent-Replay: true` | trust clients not to retry; a separate dedupe table with expiry | a network cannot tell a lost request from a lost response | [ADR-004](adr/ADR-004-idempotent-commands-by-command-id.md) | medium (clients depend on it) |
| DD-05 | CQRS: strong `/wallet` from events, eventually consistent `/balance` and `/history` from a read model with a visible `stale` flag | one consistent model; hiding staleness; waiting for the projection in the command | the staleness is part of the contract, not a surprise | [ADR-005](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md) | high (the contract) |
| DD-06 | a pull-based projector with a checkpoint (poll, apply, advance) | push after commit; change data capture; synchronous projection in the command | pull needs no new infrastructure and survives a restart through the checkpoint | [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md) | medium |
| DD-07 | the projector is idempotent per (member, version) and holds out-of-order events in memory | trust ordered exactly-once delivery; fail on a gap | at-least-once and any order are the realistic floor | [ADR-007](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md) | low |
| DD-08 | rebuild the projection from the events and reconcile derived data against a full replay | repair the view by hand; trust the projector | derived data is disposable only if it can be proved and rebuilt | [ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md) | low |
| DD-09 | snapshots are an optimisation, best effort, never a source of truth | no snapshots; mandatory snapshots; verified on every load | a failure to snapshot must never fail a command | [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md) | low |
| DD-10 | evolve event schemas with upcasters on READ; stored rows are never rewritten | rewrite the store; weak schema; a registry | history stays byte for byte; a wrong upcaster is a code rollback | [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md) | medium |
| DD-11 | the event store is a port with a memory and a PostgreSQL adapter; the dependency rule is checked by a plain test | one concrete store; ArchUnit; JPA | the mechanism must not depend on the database; no new tool | [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md) | medium |
| DD-12 | PostgreSQL: unique constraints are the authoritative guards, one advisory lock serialises appends | lock per member; SERIALIZABLE; no lock | commit order equals position order for a polling reader, and the constraints still protect if the lock is removed | [ADR-012](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md) | medium |
| DD-13 | time travel by VERSION (`asOfVersion`), not by timestamp | by date; no time travel | the version is exact; `recordedAt` is informational | [ADR-013](adr/ADR-013-time-travel-queries-as-of-version.md) | medium |
| DD-14 | a lab guard: flag (404), Host check (403), custom header on POST (400); loopback bind enforced at startup | an admin token; no guard; CORS configuration | no secret may exist in a lab beyond the generated database password; the guard blunts browser attacks | [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md) | low |
| DD-15 | test the aggregate given-when-then and the projector by replay, with plain tests and fakes; Spring and PostgreSQL tests are separate and gated | mocks; only end-to-end tests | fast, deterministic tests for the rules that matter most | [ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md) | low |
| DD-16 | say when NOT to use event sourcing, and keep a CRUD baseline as the honest alternative | present event sourcing as the default | the lab shows a mechanism, not that it is the right default (17 section 8 item 1) | [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md) | n/a (a policy) |
| DD-17 | strict JSON on every request and on every stored event (exact fields, integral numbers, no duplicates, 16 KiB cap) | tolerant parsing | strictness at the trust boundary, and no guessing at a stored fact | (contract design, brief section 3; `EventSerdePlainTest`, `ApiJsonPlainTest`) | low |
| DD-18 | hand-written mechanism: no Axon, no event store product, no JPA, no Spring Data | a framework | the lesson is the mechanism; a framework would hide it | (brief section 1; context in [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md) and [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md)) | high (a framework changes everything) |

## 2. Shared numbers used in the defences

All values are COUNTED BY READING (lines include comments and blank lines; the generated listings 06a to 06c may differ in layout), declared in the brief and the test headers (10-TESTING.md recounts and reports differences), or PREDICTED; none is a measurement.

| Quantity | Value | Label |
|---|---|---|
| main Java files: event-sourced / CRUD baseline | 64 / 14 | COUNTED |
| main Java lines: event-sourced / CRUD baseline | 5,674 / 1,777 (about 3.2 times) | COUNTED; PREDICTED direction only: more code for more capability, no performance claim |
| event-sourced main lines by package | domain 320 (8 files), application 1,499 (17 files) plus 11 port files, adapter.memory 393 (4), adapter.jdbc 699 (6), web 1,583 (10), config 744 (7) | COUNTED (the port files and `CoinLedgerApplication` make up the 64) |
| test Java files and lines: event-sourced / CRUD / shared contract | 33 files, 6,385 lines / 7 files, 1,012 lines / 4 files, 2,230 lines | COUNTED |
| own declared `@Test` methods: event-sourced / CRUD | 314 / 48 | declared and re-counted by reading; 10-TESTING.md recounts |
| shared contract suites | `LedgerContract` 43 (run in both apps), `EventSourcingContract` 32 (event-sourced only) | declared |
| tests run including the suites: event-sourced / CRUD | 389 / 91; 437 distinct declared methods in total | declared; PREDICTED to pass, none executed |
| PostgreSQL-gated tests | 30 (25 adapter tests and 5 `EventSourcedJdbcBehaviourTest`), skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805 | declared |
| scenarios and assertions | S08-01 to S08-12, 688 assertions | per the scenario headers |
| ports (all 127.0.0.1) | 20801 event-sourced, 20802 CRUD baseline, 20805 PostgreSQL 16 | fixture |
| the story | `M1` earns 100 (`c-0001`, `EV-000001`, version 1), redeems 30 (`c-0002`, `EV-000002`, version 2): wallet 70; the read model catches up to balance 70, `asOfVersion` 2 | fixture |
| retry bound | 3 attempts IN TOTAL without `expectedVersion`; none with it | code |
| snapshot interval, projector poll, batch | 5 events, 100 ms, 100 events (poll 10..5000, batch 1..1000, snapshot 0..1000) | code defaults |
| advisory lock key and ceiling | `pg_advisory_xact_lock(8008)`, one writer at a time for the whole store; ILLUSTRATIVE: 2 ms per append transaction gives about 500 appends per second | code; the figure is ILLUSTRATIVE |
| concepts a newcomer must hold: CRUD baseline / event-sourced app | about 3 (balance, history list, member) / about 12 (event, version, command id, expected version, projector, checkpoint, read model, staleness, snapshot, upcaster, reconcile, port) | ESTIMATE |
| the three-way trade, each in one line | CRUD: simplest, no history, no idempotency; CQRS: separate read shape, stale reads; event sourcing: history and replay, schema evolution for ever | D-15 |

## 3. Competing proposals

Each entry: the proposal, what is right about it, the objection, a quantified or reasoned trade-off, the answer, and the reversal condition. Read each one twice: once as the defender, once as the attacker who uses the objection against the proposal.

### 3.1 "Use a plain CRUD ledger: this is a points wallet"

What is right: for most wallets it is the correct answer. A balance row with a version column (or a conditional update, D-04) plus a unique key on `commandId` gives idempotency and concurrency safety with a fraction of the structure. The lab's own numbers say so: 64 main files and 5,674 lines against 14 and 1,777 (COUNTED), and about twelve concepts against about three (ESTIMATE) (17 section 8 item 1).

Objection: it is the strongest objection and the defender must concede the premise. Event sourcing earns its cost only when history is a requirement: "what was the balance as of version 1", "prove the balance equals the sum of what happened", "rebuild a different view from the past". The CRUD baseline answers 501 `not_supported` to the first, cannot say which side is right after an edit (flaw 3, S08-07), and double-earns on a retried command (flaw 1, S08-03): but flaws 1 and 2 are fixed WITHOUT event sourcing by a key and a version column. Only flaws 3 and 4 (no trustworthy history, no time travel) need the event log.

Quantified: the price is more code, a second consistency model (stale reads, 20 INC-05), schema evolution for the life of the data (21 part 4), and per-command work of an append plus an asynchronous projection (PREDICTED direction: not faster than the baseline; BLANK table in 11-PERFORMANCE). The benefit is not a speed-up; it is the ability to answer questions the other design cannot.

Answer: adopt event sourcing for an aggregate only when a requirement names history, audit or replay; otherwise stay CRUD and keep the idempotency key and the version check. That sentence is ADR-016.

Reversal condition (toward CRUD): no consumer of history or time travel after a defined period (ASSUMPTION: two quarters), or the schema-evolution work exceeds the value of the history. Toward events: an audit or replay requirement appears on a CRUD ledger.

### 3.2 "CRUD plus an audit table (or database temporal tables, or triggers)"

What is right: it keeps the simple write model and still records every change; temporal tables or a trigger-fed history table give "as of" queries without an event store.

Objection: the audit table is written by the same code path as the balance, so it can drift from it for the same reason as flaw 3: a row edited or a code path forgotten, and nothing says which is right. In the event-sourced design the balance is DERIVED from the events, so there is only one truth to be wrong about. A trigger narrows the gap but records state changes, not intent: "balance 70 to 100" does not say earn or correction.

Quantified: cost is lower than the event store (no projector, no checkpoint, no upcasters); the guarantee is weaker (two truths). No performance claim.

Answer: a legitimate middle path for a team that needs audit but not replay; the lab does not build it, so the evidence for or against is missing (a gap). Reversal condition: the audit table drifts from the balance in practice, or the business needs the reason and intent per change as first-class data.

### 3.3 "Use an event sourcing framework or an event store product (Axon, EventStoreDB) instead of writing the mechanism"

What is right: a maintained product brings snapshotting, upcasting, subscription management, clustering and operations tooling, and removes whole classes of the defects of this lab (INC-01, INC-02).

Objection: the lesson of Week 08 is the mechanism; a framework would hide it behind annotations, and neither product was verified for Spring Boot 4 (UNVERIFIED). The hand-written store is behind a port (`EventStore`, ADR-011), so replacing it is possible; the domain (`WalletRules`, `WalletState`) is pure Java with no framework import (checked by `DependencyRulePlainTest`).

Quantified: the hand-written mechanism is about 2,900 lines of main code outside `web` and `config` and excluding the 11 port files (application 1,499 plus domain 320 plus adapters 1,092, COUNTED). A framework would replace part of the application and adapter code, not the domain or the contract.

Answer: for production, evaluate a product; for learning, write it. The port is the evidence that the choice can be reversed. Reversal condition: the team operates event sourcing in production and the maintenance of the hand-written parts exceeds a product's licence and learning cost.

### 3.4 "Use change data capture or logical decoding instead of a polling projector"

What is right: no polling load, lower latency, and the same mechanism feeds other consumers.

Objection: it adds infrastructure and an operations burden the lab does not have (a connector, a log reader, a broker, Weeks 10 and 11), and it hides the checkpoint, which is the concept being taught. The pull-based projector needs only the event table (ADR-006). Known cost: the read model lags by up to the poll interval plus the pass (PREDICTED), and nothing is pushed (17 section 8 item 4).

Quantified: default poll 100 ms, batch 100: ILLUSTRATIVE ceiling of one pass per poll is 1,000 events per second per worker if a pass is instant, which it is not; a measurement is BLANK in 11-PERFORMANCE.

Answer: pull first; the outbox over the event table is the documented next step (21 part 7). Reversal condition: lag above the staleness budget that cannot be met by a smaller poll interval, or more than one consumer needs the stream.

### 3.5 "Make the projection synchronous (in the command) so reads are never stale"

What is right: read-your-write for free; no `stale` flag, no INC-05.

Objection: it couples the write path to the read model: a slow or failing projection fails or slows every command, and the commands of every member serialise behind it if the projection needs a shared lock. It also hides the one honest property of CQRS (the read side scales and fails separately). The lab's answer to read-your-write is `/wallet` (strong, from the events) and the 201 body, which carries the balance after the event.

Quantified: PREDICTED direction: command latency would include the read-model write; no measurement. Answer: keep the asynchronous projection and a visible `stale` flag (ADR-005). Reversal condition: a measured requirement that every read is current and a read model that is cheap enough to update inside the command's transaction (in jdbc mode both tables are in the same database, so a transaction is possible; it is not built).

### 3.6 "Remove the advisory lock; the unique constraints are enough"

What is right: the constraints `(member_id, version)` and `(member_id, command_id)` are the authoritative guards, and the lock removes concurrency across members.

Objection: without the lock, commits of different members can happen in an order different from their positions, and a poller that reads `position > checkpoint` can skip an event whose transaction commits late (it advances past a gap that fills in afterwards). The lock makes commit order equal position order (ADR-012). The cost is a ceiling of one writer at a time across all members (17 section 8 item 3).

Quantified: ILLUSTRATIVE: 2 ms per append transaction is about 500 appends per second; the true figure is a BLANK measurement. Alternatives that keep the guarantee (a lock per member plus a poller that only reads positions below the oldest in-progress transaction) are UNVERIFIED and not built.

Answer: correctness first, a documented ceiling, and the constraints as the last line of defence if the lock is ever removed (`theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence`, PostgreSQL-gated, UNVERIFIED until C-14 and C-15). Reversal condition: a measured need above the ceiling, and a poller design that does not skip.

### 3.7 "Snapshot on every load, or never snapshot"

What is right: never snapshotting removes INC-02 entirely (a replay cannot be wrong by being cached); snapshotting every load makes the replay cost constant.

Objection: never snapshotting makes every command and every `/wallet` a full replay, O(events of the member); at the lab's stream lengths that is nothing, at real ones it is the reason snapshots exist. Snapshotting on every load multiplies writes. The lab takes the middle: a snapshot every 5 events by default, best effort, ignored when implausible, and checked only by reconciliation (known defects 10, 19).

Quantified: the claim "snapshots make loading faster" is PREDICTED (fewer events replayed per load) and not measured; S08-08 shows only that the answers do not change. Answer: snapshots are an optimisation; a command that moves points should decide on a full replay or a verified snapshot (20 INC-02). Reversal condition: INC-02 happens in practice, or a measured replay cost makes snapshots unnecessary.

### 3.8 "Rewrite the stored events when the schema changes"

What is right: readers see one shape; the upcast chain does not grow.

Objection: immutability is the promise of the design; one buggy rewrite changes history for ever, and the derived data and snapshots must be rebuilt. Upcasting on read leaves the rows alone and turns a wrong mapping into a code rollback (20 INC-04). The price is a chain that grows and strict readers (21 part 4). Answer: upcast on read; rewrite only with a verified copy-and-transform migration to a new store. Reversal condition: the chain becomes slow or unreadable (ASSUMPTION: more than about five steps).

### 3.9 "Use JPA and Spring Data for the event table and the views"

What is right: less code for the CRUD parts; familiar to the team.

Objection: the event store's value is in its few precise statements (an advisory lock, a conditional insert translated from a unique violation, `position > checkpoint`), which an ORM hides, and the brief excludes JPA and Spring Data on purpose; the adapters use `JdbcClient` and one transaction template. A first-level cache or a dirty-checking entity is the opposite of an append-only record. Answer: JDBC for the store, plain classes for the rest. Reversal condition: a large number of read-model tables where an ORM saves more than it hides (the read model, not the event table).

### 3.10 "A pessimistic lock per member instead of optimistic versions"

What is right: no retries, no 409 for hot members, a simple mental model.

Objection: it holds a lock across the decision (a database row lock or an in-memory lock) and, in memory mode, only works in one process; with `expectedVersion` the client's belief also becomes part of the protocol, which a lock cannot carry. The optimistic check detects a stale CLIENT, not only a racing server. Quantified: a bounded retry (3 attempts) is the price under contention (20 INC-07). Answer: optimistic, bounded (ADR-003); D-04 gives the general rule: optimistic when conflicts are rare. Reversal condition: a hot member with frequent conflicting writes, measured as a 409 rate above a budget.

### 3.11 "The CRUD baseline is a strawman"

What is right: it is deliberately flawed; a better CRUD ledger would have a key and a version column.

Objection and answer: the flaws are the point and each is pinned and explained: flaw 5 even says what the baseline gets RIGHT (no lost update in memory, because it is `synchronized` per member), and 17 section 8 item 2 says that a database CRUD ledger without a lock or version column would lose updates. The honest comparison is "CRUD plus a key plus a version column" against events, and 3.1 concedes that this is often enough. Reversal condition: none; if a reviewer builds that better baseline the comparison improves.

### 3.12 "Delete the events when a member asks for erasure"

What is right: a person's data may have to be removed.

Objection: deleting an event breaks the contiguous version of its stream (a hole is a 500 for that member: `aStreamWithAGapIsAStoreFailureNotASilentWrongBalance`), makes the read model ahead of the head (reconcile reports it), and destroys the audit trail. The design makes other approaches possible (crypto-shredding with a per-member key, a redaction event, keeping personal data out of the events), none built (17 section 8 item 6). No compliance outcome is claimed here. Answer: decide the erasure design BEFORE the first production event. Reversal condition: a legal or privacy owner rules the approach insufficient.

### 3.13 "Protect the lab endpoints with a token"

What is right: authentication is real security; the guard is not authentication (17 section 8 item 5).

Objection: a token needs a place to live; Week 08 keeps secrets out of files, command lines and logs, and the only secret is the generated database password. The guard (flag, Host, custom header, loopback bind) blunts browser attacks on a local lab, and the flag defaults to off. Answer: ADR-014 states the residual risk (any local process can write events). Reversal condition: the lab is exposed beyond loopback, or a shared machine hosts it; then a per-run token generated like the database password.

## 4. ADR-by-ADR defence

For each ADR: the decision, the alternatives and their trade-offs, the questions a reviewer would ask with honest answers, and the evidence that exists and is missing. Evidence is always one of: a test or scenario (PREDICTED to pass, none executed), a counted fact, or a stated gap. Section numbers of other documents are not repeated here; refer to their headings.

### 4.1 [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md): a CRUD ledger baseline versus an event-sourced ledger

Decision: build the same contract twice and compare behaviour. Alternatives: event-sourced only (no counterexample); a CRUD app that is not flawed on purpose (then the comparison is flattering to nobody and teaches nothing about the flaws); a database-backed baseline (needs Docker and a lock or version column; known defect 2).

Reviewer asks: "Why write a bad version on purpose?" Because each flaw is pinned by `CrudFlawTest` (10 tests) so nobody copies it by accident, and the contrast scenarios S08-03, S08-04, S08-07 and S08-11 use it. "Is it fair?" Partly: flaw 5 says what the baseline gets right, and 3.1 above concedes that a CRUD ledger with a key and a version column often suffices. "What does the comparison show?" Behaviour and size, never speed.

Evidence and gaps: S08-11 (23 assertions: ability to answer the balance as of version 1, to detect a duplicate, a stale writer, to prove history equals balance, and the lines of main code); gap: no measured performance, and no "better CRUD" baseline.

### 4.2 [ADR-002](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md): events as the source of truth and the aggregate version

Decision: immutable events, a per-member version that is contiguous from 1, event ids from the global position, balances derived by folding. Alternatives: a mutable balance plus an audit table (two truths); storing snapshots of state only (no history).

Reviewer asks: "What if a version is missing?" It cannot be written (unique constraint plus the expected version), and a hole found on read is a `StoreException`, never a silent wrong balance (`aStreamWithAGapIsAStoreFailureNotASilentWrongBalance`). "Why a version per member and not only a global position?" The version is the unit of concurrency and of time travel; the position orders the whole store for a poller. "What about gaps in ids?" Allowed in jdbc mode (20 INC-11).

Evidence: `WalletStatePlainTest` (11), `WalletRulesPlainTest` (16), `WalletQueryServicePlainTest` (21), S08-01; gap: the aggregate is tiny (two event types, known defect 1), so it exercises little of what makes aggregates hard.

### 4.3 [ADR-003](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md): optimistic concurrency, `expectedVersion` and bounded retry

Decision: the append carries the version that was loaded; the store reports `Conflict(actual)`; without `expectedVersion` the handler reloads and re-decides, 3 attempts in total; with it the conflict goes to the client. Alternatives: a pessimistic lock per member (3.10); unbounded retry (can spin and hides hot streams); no check (the baseline).

Reviewer asks: "A client can still get 409 without sending a version?" Yes, after three lost races, and the contract says so. "Is re-deciding safe?" It decides against fresh state, so the invariant (no negative balance) holds even when two redeems race (`aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative`). "Why 3?" A choice, not a derivation; a measured contention profile would set it.

Evidence: `WalletCommandHandlerPlainTest` retry tests with a store fake that conflicts N times, S08-04 (22 assertions, 12 parallel redeems), `EventSourcingContract` (`parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`, `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin`) and `LedgerContract` (`twelveParallelRedeemsOfThirtyFromOneHundredKeepTheBalanceNonNegative`, both apps); gap: the number of 409 answers under load is timing dependent and unmeasured.

### 4.4 [ADR-004](adr/ADR-004-idempotent-commands-by-command-id.md): idempotent commands by command id

Decision: the key is (member, `commandId`); the same type and points is a replay (200, `Idempotent-Replay: true`, the original body rebuilt from the stored event); a different type or points is 409 `command_conflict`; a replay is judged before the version check and before the domain rule. Alternatives: trust clients; a dedupe table with expiry; a key per request instead of per command.

Reviewer asks: "Does the key grow for ever?" Yes, it lives in the event table (known defect 14), and the same id on two members is two commands. "What if the client sends a new id per retry?" Then it is a new command: only a client that reuses the key is protected (20 INC-03). "Why is the replay judged first?" A retry that carries a stale `expectedVersion` must still get its original answer (`aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`). "What balance does a replay show?" The balance at the original version (`aReplayAnswersTheBalanceAtThatVersionNotTheCurrentBalance`).

Evidence: S08-03 (26), `EventSourcingContract` (including `parallelDuplicateCommandsAppendExactlyOneEvent`), `WalletCommandHandlerPlainTest`; on PostgreSQL S08-10, UNVERIFIED until run; gap: no retention policy.

### 4.5 [ADR-005](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md): CQRS with a visible staleness contract

Decision: `/wallet` replays events (strong); `/balance` and `/history` read the read model and carry `asOfVersion`, `headVersion` and `stale`. Alternatives: one model (no CQRS); a hidden eventual consistency; a synchronous projection (3.5).

Reviewer asks: "Why not just read the events for everything?" A history list and a balance for every screen at every load would replay every stream; the read model exists so reads do not. "Can `asOfVersion` exceed `headVersion`?" No: the projection is read FIRST and the head AFTER, and the head only grows. "Who owns the staleness?" The contract; the client must use `/wallet`, the 201 body, or a bounded poll (20 INC-05).

Evidence: `EventSourcedBehaviourTest` `walletIsStronglyConsistentWhileTheReadModelWaitsForTheProjector`, S08-05 (43); gap: the actual lag is unmeasured (PREDICTED at most the poll interval plus the pass).

### 4.6 [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md): a pull-based projector with a checkpoint

Decision: a daemon thread polls `readAfter(checkpoint, batch)`, applies in order and advances one global checkpoint; one lock serialises step, deliver, rebuild, status and reset. Alternatives: push after commit; change data capture (3.4); synchronous projection.

Reviewer asks: "What if one event cannot be applied?" The pass throws, the checkpoint keeps the delivered prefix, the worker counts the failure and tries again for ever: one bad row stalls every member (20 INC-01), an availability gap and a safety property at once. "Is the failure visible?" Not enough: the counter is exposed nowhere and nothing logs (17 section 8 item 20). "Why one lock?" Determinism and a simple argument against deadlock; it makes a rebuild pause projection (item 12).

Evidence: `ProjectionServicePlainTest` (23), `ProjectionWorkerPlainTest` (13, bounded and deterministic), S08-05; gap: no stall alarm, no multi-projector case.

### 4.7 [ADR-007](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md): duplicates and out-of-order events at the projector

Decision: a version at or below the last projected is `DUPLICATE_IGNORED`; one that skips ahead is held in memory and applied when its predecessors arrive; the read model's primary key is the last line of defence. Alternatives: assume ordered exactly-once delivery; fail on a gap.

Reviewer asks: "Why would events arrive out of order when you read in position order?" The poller will not, but the lab's `inject` delivers any stored event and a future consumer or a replay could; the property is idempotency under at-least-once, which a broker would require (Week 11). "Are held events durable?" No: after a restart they are re-read through the checkpoint, which is correct for the poller and wrong only for events that were merely injected (item 12). "Why is `duplicatesIgnored` high?" Often inject plus the next step (20 INC-08).

Evidence: `theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, S08-06 (31); gap: in normal operation the held map is never used, so its value is demonstrated only through the lab.

### 4.8 [ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md): rebuild and reconciliation

Decision: rebuild clears the read model and the checkpoint and replays the whole store under the projector lock; reconcile replays EVERY stream in full and compares three views (replay, projection, snapshot), reporting a lagging projection as not a problem. Alternatives: repair by hand (20 INC-06); trust the projector.

Reviewer asks: "Can reconcile be wrong?" It proves "derived equals source as interpreted today", never that the interpretation is right: it shares `EventSerde` with the projector, so after a rebuild with a bad upcaster it is green (20 INC-04). "What does it cost?" O(total events) per call (item 13): a lab tool, not a health check. "Why is the counter `applied` odd after a rebuild?" It counts rebuild work too (item 20).

Evidence: `ReconciliationServicePlainTest` (15), `corruptThenReconcileFlagsTheMemberAndRebuildHealsIt`, S08-07 (31); gap: no incremental or sampled reconcile.

### 4.9 [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md): snapshots as an optimisation

Decision: every 5 events, best effort (a failed save is swallowed and counted), used only when plausible (version between 1 and the head), ignored otherwise; the explicit `take` replays in full. Alternatives: none; mandatory; verified on every load (3.7).

Reviewer asks: "Is a snapshot ever authoritative?" Never by design, but the load TRUSTS a plausible one, so a wrong balance in a plausible snapshot gives a wrong `/wallet` and a wrong decision (20 INC-02; `aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`). "Can it be copied forward?" Yes at the next interval (item 19). "Where is it checked?" Only in reconcile.

Evidence: `SnapshotServicePlainTest` (14), S08-08 (37); gap: no self-checking snapshot; the speed-up is PREDICTED, not measured.

### 4.10 [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md): schema evolution with upcasters

Decision: write the current schema, read all older ones through an upcast chain, never rewrite a row, read strictly. Alternatives: rewrite (3.8); weak schema; a registry. Reviewer asks: "What if a writer emits a version the reader does not know?" A poison event (20 INC-01); readers first, writers second, and `CURRENT_SCHEMA` is both the write and the maximum read version, so the two-release plan needs a split. "Does the chain scale?" It grows with each version (item 11). Evidence: `EventSerdePlainTest` (25), S08-09 (30); gap: one step only, no downcast, no golden file of real payloads.

### 4.11 [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md): event store ports with memory and PostgreSQL adapters

Decision: four ports, two adapter sets chosen by `coinledger.storage`, exactly one set of beans; the dependency rule (domain imports only `java.*`, application no Spring, nobody outside `config` references an adapter) is enforced by `DependencyRulePlainTest` (15), no ArchUnit. Reviewer asks: "Does the memory adapter prove the port?" It proves the contract on one implementation; the PostgreSQL adapter is the second and its behaviour was never executed (items 9 and 22). "Why no ArchUnit?" One less unverified dependency; the plain test reads imports. Evidence: `InMemoryEventStorePlainTest` (10) and the gated `JdbcEventStoreAdapterTest` (11), S08-10; gap: the two adapters are not run against one shared port-level test suite (a possible improvement).

### 4.12 [ADR-012](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md): PostgreSQL constraints and serialised appends

Decision: `events` with unique `(member_id, version)` and `(member_id, command_id)`; append in one transaction after `pg_advisory_xact_lock(8008)`; a unique violation is translated OUTSIDE the aborted transaction by a fresh read into `Duplicate` or `Conflict`; a position sequence with possible gaps. Alternatives: no lock (3.6); SERIALIZABLE; a lock per member. Reviewer asks: "Why translate after the rollback?" A PostgreSQL transaction that hit an error is aborted and cannot be queried. "What is the ceiling?" One writer at a time (item 3). Evidence: the gated `JdbcEventStoreAdapterTest` and `EventSourcedJdbcBehaviourTest`, S08-10 (51); gap: all of it UNVERIFIED until C-14 and C-15 (items 9 and 22).

### 4.13 [ADR-013](adr/ADR-013-time-travel-queries-as-of-version.md): time travel by version

Decision: `?asOfVersion=N` replays the first N events (N = 0 gives balance 0, version 0; above the head 404 `version_not_found`; not a non-negative integer 400); a snapshot is used only when its version is not above N. Alternatives: by date; none. Reviewer asks: "As of yesterday?" Not possible: `recordedAt` is the append time and informational (item 15), so a date needs a business time in the event (21 part 4). "Why 400 for 19 digits?" An undocumented edge (item 25). Evidence: `timeTravelAnswersTheWalletAsOfEveryVersion`, `asOfVersionRejectsBadValuesAndUnknownMembers`, S08-01; gap: the baseline answers 501, by design.

### 4.14 [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md): the lab guard

Decision: flag off answers 404 before anything; Host must be `127.0.0.1:<port>` or `localhost:<port>` (403); every POST needs `X-CoinLedger-Lab: 1` (400); no CORS configuration; loopback bind enforced by `StartupChecks`. Alternatives: a token (3.13); no guard. Reviewer asks: "Is that security?" It blunts browser and DNS-rebinding style attacks on a local lab; it is not authentication and any local process can write events (item 5). "What about the flag value `yes`?" Every lab path answers 404 (item 26). Evidence: `LabGuardPlainTest` (7), `EventSourcedLabOffTest` (5), S08-12 (72); gap: no authentication anywhere.

### 4.15 [ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md): testing event-sourced code

Decision: given events, when a command, then events or an error (`WalletCommandHandlerPlainTest`, 31, over the memory store and a store fake that can conflict N times); the projector by replay (`ProjectionServicePlainTest`, 23, with a rig of fakes); every plain test is free of Spring, sockets and databases; Spring and PostgreSQL tests are separate classes and the database ones are skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805. Alternatives: mocks; end-to-end only. Reviewer asks: "Do 362 own tests prove anything?" They are PREDICTED to pass and none was executed; their value is the executable statement of each rule. Evidence: 10-TESTING.md; gap: no mutation testing, no test that both adapters satisfy the same port suite.

### 4.16 [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md): when NOT to use event sourcing

Decision: record the conditions under which the right answer is a CRUD ledger with a key and a version column (3.1): no history requirement, a small domain, a team that cannot maintain schemas, an erasure obligation with no design. Reviewer asks: "Then why build it?" To learn the mechanism and to know exactly what it costs; the baseline and 17 section 8 item 1 keep the lab honest. Evidence: the contrast scenarios; gap: the criteria are stated, the thresholds are ASSUMPTIONS, nothing was measured.

## 5. Attacking the decisions: eighteen attacks, and whether the design holds

A defence is only as good as the attacks it has survived. Use this table as a checklist when you review this design, or your own. "Verdict" is PREDICTED from the code and the tests; none was executed, and PostgreSQL behaviour is UNVERIFIED until C-14 and C-15 run. An attack that the design does NOT withstand is listed as plainly as one that it does.

| # | Attack | What the design does | Evidence | Verdict |
|---|---|---|---|---|
| 1 | four clients send the same command at once | one append, the others are replays (200, `Idempotent-Replay: true`) | `parallelDuplicateCommandsAppendExactlyOneEvent`, `aRaceBetweenLookupAndAppendIsAnsweredAsAReplay`; jdbc: S08-10 | holds in memory (PREDICTED); jdbc UNVERIFIED |
| 2 | the same `commandId` with other points or another type | 409 `command_conflict`, nothing appended | `theSameCommandIdWithOtherPointsOrAnotherTypeAnswers409CommandConflict` | holds |
| 3 | two writers with the same `expectedVersion` | exactly one wins, the other 409 | `parallelWritersWithTheSameExpectedVersionLetExactlyOneWin` | holds |
| 4 | a burst of redeems to overdraw | re-decide on fresh state; at most three of twelve succeed; versions contiguous | S08-04, `twelveParallelRedeemsOfThirtyFromOneHundredKeepTheBalanceNonNegative` | holds |
| 5 | corrupt a snapshot, then redeem | the load trusts a plausible snapshot, the wrong decision becomes a durable event; only reconcile notices | 20 INC-02, known defects 10 and 19 | DOES NOT HOLD: detected, not prevented |
| 6 | write an event the reader cannot read | the projector stops at it for every member; that member's commands answer 500 | 20 INC-01, known defect 20 | safe but unavailable; no alarm |
| 7 | change an upcaster so old events mean something else | nothing is refused; reconcile is green after a rebuild with the same code | 20 INC-04, known defect 11 | DOES NOT HOLD without golden tests and review |
| 8 | edit the read model by hand | reconcile flags it; the error is carried forward until a rebuild | 20 INC-06, `corruptThenReconcileFlagsTheMemberAndRebuildHealsIt` | holds with detection on demand |
| 9 | a web page in the browser posts to `http://127.0.0.1:20801/lab/reset` | the flag is off by default (404); with it on, a POST needs the custom header, which forces a preflight that nothing answers; a rebinding page fails the Host check (403) | `labPostNeedsTheLabHeaderAndLabGetDoesNot`, `LabGuardPlainTest`, S08-12 | holds against a browser |
| 10 | any local process calls `earn` for any member | accepted: there is no authentication or authorisation on any endpoint | known defect 5 | DOES NOT HOLD, by design for a lab |
| 11 | malformed JSON, duplicate keys, trailing tokens, an unknown property, a numeric string, a 17 KiB body | 400 `invalid_request` (or 415), no event written | `ApiJsonPlainTest` (13), S08-02 (284 assertions) | holds |
| 12 | `asOfVersion` negative, text, or 19 digits | 400 for the first two; 400 instead of 404 for 19 digits | `asOfVersionRejectsBadValuesAndUnknownMembers`, known defect 25 | holds, with one undocumented edge |
| 13 | start with a non-loopback address, a bad storage, a missing password | refused before any bean exists; the message names the property, never a value | `StartupChecksPlainTest` (11), S08-12 | holds |
| 14 | reset while commands run | a command may land on either side; one operator only | known defect 21 | thin, lab only |
| 15 | kill the app | memory mode loses everything by design; jdbc keeps events and checkpoint | S08-10, 20 INC-09 | holds for jdbc, UNVERIFIED |
| 16 | call `/lab/reconcile` in a loop | O(total events) per call, a self-inflicted load | known defect 13 | thin, lab only |
| 17 | put a person's name in the free-text `reason` | the pattern allows letters, digits, space, `_`, `.`, `-` up to 40 characters; the event is immutable for ever | known defect 6, 20 INC-12 | DOES NOT HOLD for erasure; no design built |
| 18 | replay a very old command | still a replay: the key is kept for ever (growth, no retention) | known defect 14 | holds, with unbounded growth |

How to use it: pick the attacks that scare YOU, find the evidence column, and read the test. If the evidence is a scenario, run it on the Mac and record the result in 17-VERIFICATION.md. If the verdict is "does not hold", say it in the review before someone else does.

## 6. Stakeholder question bank

| Asked by | Question | Honest answer | Where |
|---|---|---|---|
| product owner | why does my balance sometimes show the old value for a moment? | the balance list comes from a copy that is built a moment after the write; the write itself is safe and `stale` says so; use the wallet read or the answer of the command for your own write | 20 INC-05, ADR-005 |
| auditor | can you prove that the balance equals what happened? | for the event-sourced app, reconcile replays every stream and compares; it proves the derived data matches the events as interpreted today, not that the interpretation is right; the baseline cannot say which side is right after an edit | ADR-008, 20 INC-04 and INC-06 |
| privacy officer | can you erase a member? | not by deleting rows: events are immutable and deletion breaks the stream; crypto-shredding or a redaction event would make a design POSSIBLE and neither is built; no compliance statement is made | known defect 6, 20 INC-12 |
| operator | how do I know the projector is healthy? | `lagEvents` and the checkpoint in the lab status; a stall alarm and the worker failure counter are NOT exposed or logged | known defect 20, 20 INC-01 |
| security reviewer | who can write events? | any local process: there is no authentication; the lab guard blunts browser attacks only | known defect 5, ADR-014, 12-SECURITY.md |
| finance | what does this cost compared to CRUD? | more code (5,674 against 1,777 main lines, COUNTED), more concepts (ESTIMATE), an append plus an asynchronous projection per command (PREDICTED), storage that only grows; no money figure exists and none is claimed | section 2, 19-CAPACITY-PLANNING.md |
| mobile developer | how do I retry safely? | one `commandId` per user action, reused on every retry; treat 409 `version_conflict` as "reload and decide again" and 200 with `Idempotent-Replay: true` as success | ADR-003, ADR-004, 20 INC-03 and INC-07 |
| support agent | can I fix a wrong balance? | not by editing: book a compensating event; the vocabulary today is earn and redeem only, so a correction can fail with 422 when the points were spent | 20 INC-12, 21 part 5 |
| data team | can I get the stream? | not yet: the projector is the only consumer; an outbox over the event table is the documented next step | 21 part 7, known defect 4 |
| new developer | where do I add a field to an event? | in a new schema version with an upcast step, readers first, golden tests, then the writer; never edit the old shape | 21 part 4, ADR-010 |
| QA | how do I test this? | given events, when a command, then events or an error (plain tests); the projector by replay; Spring and PostgreSQL tests are separate and gated | ADR-015, 10-TESTING.md |
| CTO | should every service in the company use event sourcing? | no: only an aggregate with a history, audit or replay requirement and a team that can maintain schemas; ADR-016 | ADR-016, section 3.1 |

## 7. Cost and complexity summary (COUNTED or ESTIMATE)

| What you get | What it costs here | Label |
|---|---|---|
| a trustworthy history and a balance derived from it | 5,674 main lines against 1,777; 64 main files against 14 | COUNTED |
| idempotency and a version check by construction | the command handler, the store port and its unique constraints; clients must reuse keys and handle 409 | COUNTED / design |
| reads that scale and fail separately | a projector, a checkpoint, a read model, a staleness contract, a rebuild and a reconcile | design |
| time travel and replay | schema evolution for the life of the data; strict readers; upcasters with golden tests | design |
| a read model that can be rebuilt | O(total events) work per rebuild and per reconcile (PREDICTED, BLANK measurement) | PREDICTED |
| tests for all of it | 362 own declared methods plus 75 contract methods run through the apps (437 distinct), 30 of them PostgreSQL-gated; 33 plus 7 plus 4 test files | declared / COUNTED |
| a hand-written mechanism that teaches | the maintenance of about 2,900 lines of mechanism instead of a product | COUNTED / ESTIMATE |

No row claims a speed, throughput or latency benefit, and none may be added before a measurement exists (11-PERFORMANCE.md).

## 8. Reversal conditions (measurable; every threshold is an ASSUMPTION to replace and is BLANK until chosen)

| Decision | Reverse it when | Measured by | Threshold |
|---|---|---|---|
| DD-01, DD-02, DD-16 (event sourcing at all) | nobody queries history, time travel or replay after a defined period; or schema evolution costs more than the history is worth | consumers of `/history`-style or as-of queries; hours spent on upcasters | BLANK |
| DD-03 (bounded optimistic retry) | the 409 rate for hot members exceeds a budget | 409 per member per minute | BLANK |
| DD-04 (command id by member) | the dedupe key's storage or scope hurts: a retention window is needed, or an id must be global | rows per member; replays across members | BLANK |
| DD-05 (asynchronous read model) | a requirement says every read must be current and the read model can be updated in the command's transaction | stale read complaints, lag percentile | BLANK |
| DD-06 (pull projector) | lag above the staleness budget that a smaller poll interval cannot fix, or more than one consumer needs the stream | `lagEvents` percentile, consumers | BLANK |
| DD-09 (best-effort snapshots) | a corrupted snapshot reaches a decision in practice (20 INC-02), or replay cost makes snapshots unnecessary | reconcile findings, load time | BLANK |
| DD-10 (upcast on read) | the chain is too long or too slow to maintain | steps in the chain, read cost | BLANK (an ASSUMPTION of about five steps) |
| DD-12 (one advisory lock) | the append ceiling is reached | appends per second against the measured ceiling | BLANK |
| DD-13 (time travel by version) | a business needs "as of a date" | requests for date queries | BLANK |
| DD-14 (lab guard without a token) | the lab is exposed beyond loopback or to a shared machine | deployment topology | n/a |
| DD-17 (strict readers) | additive changes become frequent enough that two-release roll-outs are a burden | schema versions per year | BLANK |

## 9. Honest gaps: where the defence is thin

1. Nothing was executed. Every claim is PREDICTED from the code; the 437 declared test methods and the 688 scenario assertions have never run, and the PostgreSQL behaviour has never been observed (17 section 8 items 7, 9 and 22).
2. The comparison is behavioural, not quantitative: no performance, capacity or cost number for either app exists; the "more work per command" statement is a PREDICTED direction.
3. The domain is tiny, so the lab exercises few of the things that make aggregates hard (17 section 8 item 1).
4. The projector's failure policy and the missing alarm: one bad row stalls everyone and nobody is told (20 INC-01).
5. Reconcile cannot see an upcaster error; snapshots are trusted on load (20 INC-04 and INC-02).
6. No authentication, no erasure design, no outbox, no retention for the dedupe key, no business time on the event (17 section 8 items 4, 5, 6, 14 and 15).
7. The jdbc append has a ceiling of one writer at a time, and nothing measures it.

### 9.1 Defects and doubts found while writing this document set (reported, not fixed)

1. `CURRENT_SCHEMA` is one constant that is both the version written and the highest version read, so the two-release plan for any schema change (readers first, writers second) cannot be expressed without a code change (21 part 4). The strict reader (`requireExactFields`) also means that even an additive optional field breaks an older reader. Neither is a defect of the lab's scope; both are consequences a reviewer will ask about, and neither is listed in 17 section 8 (item 11 covers the missing chain and downcast).
2. The failure counters of the worker and of snapshot saving are written and never read or logged (20 section 6 item 2); items 10 and 20 describe them as counted, which is true but unobservable.
3. `GET /lab/events` parses every payload with the request-body reader; one unparseable stored payload would turn the whole endpoint into a 400 (20 section 6 item 1).
4. The test name `anUnreadableEventFailsTheRebuildLoudly` in `WalletQueryServicePlainTest` asserts that `currentState` throws; it does not exercise a rebuild (20 section 6 item 3).
5. `ReconciliationService.checkHistory` and `LabController.appendLegacy` know the event types by string, outside the compiler's exhaustive-switch protection; adding an event type needs a grep as well as a compile (21 part 5).
6. No lab endpoint can write an unreadable row or a schema above 2, so the poison-event incident and the bad-upcaster incident cannot be drilled in the lab; only their pieces are tested.

## 10. Reversal cost ordering (cheapest first)

1. The lab guard and the flag (DD-14): configuration and a filter.
2. The snapshot interval and the snapshot policy (DD-09): delete the snapshots; they are an optimisation.
3. The retry bound (DD-03): one constant.
4. Projector poll interval and batch (DD-06): configuration.
5. A projection (DD-08): drop and rebuild.
6. The upcast chain (DD-10): code, with golden tests; the rows never change.
7. The adapter or the store (DD-11, DD-12): behind the ports; the PostgreSQL adapter is a second implementation, never executed.
8. The command contract: `commandId`, `expectedVersion`, replay answers (DD-04): clients depend on it.
9. The staleness contract of `/balance` and `/history` (DD-05): every client depends on it.
10. Events as the source of truth and the aggregate version (DD-02): everything derives from it; reversing means a migration to CRUD (21 part 3 in the other direction: replay gives the balance, the history becomes an archive).

## 11. Hostile question rehearsal

Answer each in two sentences before reading the answers in the sections named.

1. "Why is this not a CRUD table with a version column?" For most wallets it should be; event sourcing is justified only by a history, audit or replay requirement (3.1, ADR-016).
2. "Your own numbers show three times the code. Where is the benefit?" In questions the baseline cannot answer (as-of balance, proof of history), not in speed; no speed claim is made (sections 2 and 7).
3. "A client got a 409 without sending a version. Is that a bug?" No: after three lost races the contract says 409; retry with the same `commandId` (ADR-003, 20 INC-07).
4. "Your read model is stale. That is a bug." It is a visible contract; use the strong read or the command's answer, or poll with a bound (ADR-005, 20 INC-05).
5. "One bad event stops all projections." Yes: a safe policy and an availability gap at once, with no alarm today (4.6, 20 INC-01).
6. "A corrupted snapshot overdrew a wallet." It can: the load trusts a plausible snapshot; reconcile detects it afterwards (4.9, 20 INC-02).
7. "Reconcile said everything is fine, yet balances are wrong." It shares the serde with the projector, so a wrong upcaster is invisible to it (4.8, 20 INC-04).
8. "Delete that event." No: compensate; deletion breaks the stream and the audit trail (3.12, 20 INC-12).
9. "Why one global advisory lock?" Commit order equals position order for a polling reader; the ceiling is real and unmeasured (3.6, ADR-012).
10. "Prove it works." Nothing was executed; every claim is PREDICTED and the scenarios and tests exist to be run on the Mac (section 9, 17-VERIFICATION.md).

## 12. Preparing your own defence

1. Read ADR-016 first, then ADR-002, ADR-004, ADR-005 and ADR-010; they carry the arguments an opponent attacks.
2. Run the scenarios that show the behaviours (verify on the Mac; each starts and stops its own apps, so ports 20801 and 20802 must be free; S08-10 also needs the database):

```bash
# working directory: week-08
bash scripts/build.sh all
bash scripts/run-scenario.sh S08-01     # the story on both apps
bash scripts/run-scenario.sh S08-03     # duplicate command ignored, the baseline double-earns
bash scripts/run-scenario.sh S08-04     # stale version rejected, parallel redeems keep the invariant
bash scripts/run-scenario.sh S08-05     # a delayed projection is visibly stale, then catches up
bash scripts/run-scenario.sh S08-07     # rebuild and reconcile; the baseline drift
bash scripts/run-scenario.sh S08-08     # snapshots are an optimisation only
bash scripts/run-scenario.sh S08-09     # schema evolution without losing history
```

3. Write down, before the meeting, the three attacks of section 5 that the design does NOT withstand (5, 7 and 10) and what you would do about each.
4. Know the numbers of section 2 and their labels; never state a speed claim.
5. For every "better" you say, state the criterion and the measurement that would show it; if no measurement exists, say "PREDICTED direction" and what would make the prediction wrong.
6. Record outcomes in 17-VERIFICATION.md and in the blank incident log of 20-INCIDENTS-AND-RCA.md after you have run the scenarios, so that the next reader sees measured facts instead of this document's predictions.
