# 13 - Questions and answers

Status: GENERATED / NOT EXECUTED. These are study and interview questions with model answers, written from the design and the code of the CoinLedger lab (a fictional loyalty wallet built twice behind one HTTP contract: an event-sourced application with a separate read model, and a deliberately flawed CRUD baseline; every member, command and point is invented). Nothing was compiled or run, so every figure in an answer is PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION, and a sentence like "the test proves" means "the test, once run, is written to prove". Behaviour that depends on Spring Boot 4.0.0, Spring 7, Tomcat 11, Jackson 3 or PostgreSQL 16 is UNVERIFIED until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) have run (verify on the Mac). No answer claims that event sourcing is better, faster or simpler in general: the honest interview answer is always "it depends on the criterion, here is the criterion, and here is how I would check". Known defects are cited as "17 section 8 item N".

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [ADR-002](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-003](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [ADR-004](adr/ADR-004-idempotent-commands-by-command-id.md), [ADR-005](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md), [ADR-007](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md), [ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md), [ADR-009](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md), [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-012](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [ADR-013](adr/ADR-013-time-travel-queries-as-of-version.md), [ADR-014](adr/ADR-014-lab-guard-host-header-and-custom-header.md), [ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md), [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md).

## 1. How to use this document

There are 45 questions in four tiers: B (beginner: explain it to a new colleague), I (intermediate: choose and justify, read the code), A (advanced: analyse a race, a failure or a trade-off), S (senior architect defence: defend a decision in front of a sceptical audience). Each tier ends with worked examples with labelled numbers (three for B, three for I, three for A, two for S). Each answer has: a kid-friendly analogy (to make the idea stick, never as the technical answer), the model answer, a follow-up or trap an interviewer may use, and the evidence in this repository (a real class, a test, a scenario, an ADR or a document). Topic families: ESR (event sourcing and the aggregate version), CMD (commands, idempotency, optimistic concurrency), CQR (CQRS and the stale flag), PRJ (the projector, duplicates and ordering, rebuild and reconcile), SNP (snapshots), EVO (upcasting, time travel), STO (the store ports and PostgreSQL), CRD (the CRUD baseline), SEC (the lab guard and security), TST (testing), OPS (configuration, start-up, operations), PRF (performance reasoning), ARC (when and why).

Cover the answer with your hand, say it aloud in two minutes, then compare. Rules for good answers: state numbers only with a label; separate what a design promises from what this implementation does; say which failure the design survives and which it does not (the defect list is the honest part); say what you would measure before deciding and what would make you wrong; never say "better" without naming the criterion (auditability, correctness under retry, read latency, simplicity, operability). Class names are under `com.senior.coinledger` unless stated; the apps are `apps/eventsourced` (port 20801) and `apps/crud` (20802) of `week-08`, and the PostgreSQL container publishes 20805 on the loopback address; scenario IDs S08-01 to S08-12 are in [09-SCENARIOS.md](09-SCENARIOS.md); "the contract suite" is `LedgerContract` (43 tests, run once per app) and `EventSourcingContract` (32 tests, run against the event-sourced app only).

The fixture used in the answers: member `M1` (ids match `M[0-9]{1,6}`), points are integers from 1 to 1,000,000 per command, a command carries `commandId` (`[A-Za-z0-9_-]{1,64}`), `points`, an optional `reason` (`[A-Za-z0-9 _.-]{1,40}`, default `UNSPECIFIED`) and an optional `expectedVersion`. Events are `PointsEarned` and `PointsRedeemed`, stored with a per-member contiguous `version` (1, 2, 3 ...), a global event id `EV-000001` ..., the type, the schema version (current 2) and the command id. Defaults (ASSUMPTION, check `07-CONFIGURATION.md`): projector `poll-ms` 100 and batch 100, snapshot interval 5, 3 attempts in total for a command, PostgreSQL pool at most 10 with a 3000 ms connection timeout, advisory lock key 8008.

## 2. Index

| ID | Question | Family | Tier | Evidence |
|---|---|---|---|---|
| Q-01 | What is event sourcing? | ESR | B | [03-ARCHITECTURE.md](03-ARCHITECTURE.md), ADR-002 |
| Q-02 | What is the difference between a command and an event? | CMD | B | `WalletCommandHandler`, `WalletEvent` |
| Q-03 | What is the aggregate version, and who owns it? | ESR | B | `WalletState`, ADR-002 |
| Q-04 | Where does the balance come from, if it is not stored? | ESR | B | `WalletState.apply`, `WalletQueryService.currentState` |
| Q-05 | What is CQRS, and what does the `stale` flag mean? | CQR | B | `QueryController.balance`, ADR-005 |
| Q-06 | What is an idempotent command? | CMD | B | `WalletCommandHandler.replayOrConflict`, ADR-004 |
| Q-07 | What is optimistic concurrency and `expectedVersion`? | CMD | B | `VersionConflictException`, ADR-003 |
| Q-08 | What is a projector, and what is a checkpoint? | PRJ | B | `ProjectionService`, ADR-006 |
| Q-09 | What is a snapshot, and why is it never the truth? | SNP | B | `SnapshotService`, ADR-009 |
| Q-10 | What is time travel here? | EVO | B | `GET /wallet?asOfVersion`, ADR-013 |
| Q-11 | Why is the CRUD baseline flawed on purpose? | CRD | B | `CrudFlawTest`, ADR-001 |
| Q-12 | What is the lab flag, and what does the lab guard do? | SEC | B | `LabGuard`, ADR-014 |
| Q-13 | Is the event-sourced app faster than the CRUD one? | PRF | B | [11-PERFORMANCE.md](11-PERFORMANCE.md) |
| Q-14 | Walk through an earn command from HTTP to the log. | CMD | I | `CommandController`, `WalletCommandHandler` |
| Q-15 | Why three attempts, and why only without `expectedVersion`? | CMD | I | `WalletCommandHandlerPlainTest.theRetryIsBoundedAtThreeAttemptsInTotal`, ADR-003 |
| Q-16 | In which order are replay, version check and domain rule judged? | CMD | I | `WalletCommandHandler.handle`, ADR-004 |
| Q-17 | What do the store ports promise, and what are the two adapters? | STO | I | `EventStore`, ADR-011 |
| Q-18 | Why constraints plus an advisory lock in PostgreSQL? | STO | I | `JdbcEventStore`, ADR-012 |
| Q-19 | How does the pull-based projector run? | PRJ | I | `ProjectionWorker`, `ProjectionService.step`, ADR-006 |
| Q-20 | How are duplicate and out-of-order events handled? | PRJ | I | `DeliveryOutcome`, ADR-007, S08-06 |
| Q-21 | Why does `/balance` read the projection first and the head second? | CQR | I | `QueryController.balance` |
| Q-22 | When do you use `/wallet` and when `/balance`? | CQR | I | ADR-005, S08-05 |
| Q-23 | Rebuild or reconcile: which, when, and at what cost? | PRJ | I | `ReconciliationService`, ADR-008, S08-07 |
| Q-24 | How does upcasting v1 to v2 work, and why on read? | EVO | I | `EventSerde.upcastV1ToV2`, ADR-010, S08-09 |
| Q-25 | How do snapshots work here (interval, tail, trust)? | SNP | I | `SnapshotService`, `WalletQueryService`, S08-08 |
| Q-26 | What does a time-travel read cost and when does it fail? | EVO | I | `WalletQueryService.stateAsOf`, ADR-013 |
| Q-27 | Why does the lab guard check in the order 404, 403, 400? | SEC | I | `LabGuardFilter`, ADR-014, S08-02 |
| Q-28 | How do you test an event-sourced aggregate? | TST | I | ADR-015, `WalletRulesPlainTest` |
| Q-29 | Two writers use the same `expectedVersion`: who wins? | CMD | A | `EventSourcingContract.parallelWritersWithTheSameExpectedVersionLetExactlyOneWin`, S08-04 |
| Q-30 | The same command id arrives twice at the same time. | CMD | A | `concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates`, S08-03 |
| Q-31 | A snapshot has a wrong balance: what happens? | SNP | A | `WalletQueryServicePlainTest.aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`, 17 section 8 items 10 and 19 |
| Q-32 | What limits how fast the read model catches up? | PRJ | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.4 |
| Q-33 | What if the process dies after the append but before the projection or snapshot? | PRJ | A | `SnapshotService`, S08-05, ADR-006 |
| Q-34 | Events arrive with a gap: what is held and what is lost? | PRJ | A | `ProjectionServicePlainTest.theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, S08-06 |
| Q-35 | Add a third event schema safely. | EVO | A | ADR-010, S08-09 |
| Q-36 | Analyse the baseline's retry and stale-writer flaws. | CRD | A | `CrudFlawTest.flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`, S08-11 |
| Q-37 | Immutable events versus a request to erase personal data. | SEC | A | [12-SECURITY.md](12-SECURITY.md) section 4.8, ADR-016 |
| Q-38 | How do you benchmark the two apps honestly? | PRF | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 4 and 9 |
| Q-39 | The PostgreSQL pool is 10 and appends take one advisory lock: analyse it. | STO | A | [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.7, S08-10 |
| Q-40 | Defend event sourcing for a loyalty wallet to a sceptical CTO. | ARC | S | ADR-001, ADR-016 |
| Q-41 | When should you NOT use event sourcing? | ARC | S | ADR-016, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) |
| Q-42 | A colleague says CRUD plus an audit table is enough. | ARC | S | `CrudFlawTest`, ADR-001, ADR-002 |
| Q-43 | How do you present results you have not measured? | PRF | S | [17-VERIFICATION.md](17-VERIFICATION.md) |
| Q-44 | A member's `/balance` is wrong in production: find the cause. | OPS | S | S08-05, S08-07, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |
| Q-45 | Could Kafka be the event store instead of PostgreSQL? | ARC | S | ADR-011, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) |

## Part B - Beginner questions

### Q-01 What is event sourcing?

Analogy: a bank passbook. The passbook never says "you have 70" and then erases it; it only ever adds lines ("deposit 100", "withdraw 30"). To know the balance you add up the lines, and nobody can quietly change an old line without leaving a trace.

Answer: instead of storing the current state and overwriting it, the application stores every change as an immutable event and derives the state by replaying them. In CoinLedger the truth is the log of `PointsEarned` and `PointsRedeemed` events per member; the balance, the history view and the snapshots are derived, disposable copies. A command is first decided against the current state (does the member have enough points?), the decision is one new event, and only the append makes it real.

Follow-up and trap: "So it is a log, like Kafka?" Not exactly: the log here is the system of record with a per-member version and a business rule checked before each append, not only a transport. Trap: saying "it is audit logging". An audit table that sits beside an updatable balance can disagree with it; in event sourcing the log IS the balance (Q-42).

Evidence: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), `domain.WalletEvent`, `application.WalletCommandHandler`, ADR-002.

### Q-02 What is the difference between a command and an event?

Analogy: a request at a restaurant versus the receipt. "Please bring me soup" can be refused (no soup left); "soup was served" is a fact that is never refused afterwards.

Answer: a command asks the system to do something and may be rejected: `POST /api/v1/members/M1/redeem` with `points` 500 is refused with 422 `insufficient_points` when the balance is 300, and nothing is stored. An event states something that already happened, is named in the past tense (`PointsRedeemed`), is immutable and is never rejected afterwards: every consumer must cope with it. The handler turns an accepted command into exactly one event (`WalletRules.decideEarn` and `decideRedeem` are pure functions from state and request to event or exception).

Follow-up and trap: "Why does a rejected command leave no event?" Because only facts that happened are recorded; storing rejections would put noise in the log and in every replay (a rejection log is a different, optional thing). Trap: naming an event in the imperative (`RedeemPoints`).

Evidence: `domain.WalletRules`, `domain.PointsEarned`, `domain.PointsRedeemed`, `WalletRulesPlainTest`, ADR-002.

### Q-03 What is the aggregate version, and who owns it?

Analogy: page numbers in a ledger book. Every member has their own book; page 1, page 2, page 3, never a skipped or repeated page.

Answer: the aggregate is the wallet of one member; its version is the number of events in its stream, counting from 1 without gaps (an empty wallet has version 0). The version is assigned by the store at append time (`expectedVersion + 1`), not by the client, and it is the lock of the optimistic concurrency scheme (Q-07): the append succeeds only if the stream is still at the version the decision was based on. A second number, the global event id (`EV-000001` upward), orders events across all members and is what the projector's checkpoint follows.

Follow-up and trap: "Why per member and not global?" Because the invariant (the balance never goes below zero) concerns one member; a global lock would serialise every member for no benefit. Trap: confusing the version with the global position.

Evidence: `domain.WalletState`, `application.port.EventStore`, `EventSourcingContract`, ADR-002.

### Q-04 Where does the balance come from, if it is not stored?

Analogy: counting the coins in a jar by tipping them out and adding them up, but with a shortcut: a sticky note on the jar saying "at page 10 there were 700".

Answer: `WalletQueryService.currentState` loads the stream (from the snapshot when a usable one exists, otherwise from the first event), and folds each event into a `WalletState` with `apply`: an earn adds the points, a redeem subtracts them, the version becomes the event's version. The result is a pure function of the events, so the same stream always gives the same balance. The command path uses this state to decide; the strongly consistent read `GET /wallet` returns it too; the eventually consistent `GET /balance` reads the stored read model instead (Q-05).

Follow-up and trap: "Isn't replaying slow?" It grows with the stream length, which is the reason for snapshots (Q-09, Q-25) and the reason `/wallet` is not the endpoint for dashboards. Trap: forgetting that a replay must apply the same upcasting rules as a live read (Q-24).

Evidence: `domain.WalletState`, `application.WalletQueryService`, `WalletQueryServicePlainTest`, ADR-002.

### Q-05 What is CQRS, and what does the `stale` flag mean?

Analogy: a kitchen and a menu board. Orders go to the kitchen (the write side, strict and slow to change); the menu board (the read side) is updated shortly after and can lag behind for a moment, so it carries a "last updated" sticker.

Answer: CQRS separates the model that decides (commands, the event log) from the model that answers questions (a read model built from the events). Here the read model is two tables or maps: a wallet row per member and a history row per event, built by the projector. `GET /api/v1/members/M1/balance` answers `{"memberId","balance","asOfVersion","headVersion","stale"}`; `stale` is true exactly when the projection's `asOfVersion` is behind the head version of the stream, so the client is told how much to trust the number. `GET /wallet` is the strong read (it replays the log, with the snapshot shortcut) and is never stale.

Follow-up and trap: "Does stale mean wrong?" No: it means the read model has not yet caught up; it is eventually consistent and converges. A wrong projection (corruption, a bug) is detected by reconcile (Q-23), not by the flag. Trap: promising read-your-writes on `/balance`.

Evidence: `web.QueryController`, `application.ProjectionService`, `EventSourcedBehaviourTest`, S08-05, ADR-005.

### Q-06 What is an idempotent command?

Analogy: pressing the lift button ten times. The lift still comes once.

Answer: a command that can be sent more than once with the same effect as sending it once. The client supplies a `commandId`; the pair (member, commandId) is the idempotency key stored in the event row. If the key already exists with the same type and points, the server answers 200 with the header `Idempotent-Replay: true` and the ORIGINAL answer (the version, the event id and the balance at that original version), and appends nothing. If the key exists with a different type or points, the answer is 409 `command_conflict`. A network timeout followed by a client retry therefore never earns the points twice.

Follow-up and trap: "Is the key global?" No, it is scoped per member (the same id on two members is two commands). Trap: using the points or a timestamp as the key, or believing idempotency is automatic for POST.

Evidence: `application.WalletCommandHandler.replayOrConflict`, `WalletCommandHandlerPlainTest`, `EventSourcingContract`, S08-03, ADR-004.

### Q-07 What is optimistic concurrency and `expectedVersion`?

Analogy: two people editing a shared recipe card. Each notes the card's revision number when they pick it up; when you hand it back, the clerk accepts it only if the revision is still the one you started from.

Answer: no lock is held while a client thinks. A command may carry `expectedVersion`: the version of the stream the caller saw. The handler compares it with the current version and refuses with 409 `version_conflict` (the message names the current version) when they differ; independently, the append itself is conditional ("append at version N+1 only if the stream is at N"), so two writers that decided on the same state cannot both win. Without `expectedVersion` the handler reloads and decides again after a lost race, up to three attempts in total (Q-15).

Follow-up and trap: "Why not lock the member row?" Locks make a slow client block everyone and do not survive between the read and the write the client does in two calls; conflicts are rare for one member, so the optimistic approach costs nothing in the common case. Trap: treating 409 as a server error: it is information (reload and decide again).

Evidence: `application.VersionConflictException`, `WalletCommandHandlerPlainTest`, `EventSourcingContract`, S08-04, ADR-003.

### Q-08 What is a projector, and what is a checkpoint?

Analogy: a night clerk who copies the day's receipts into the shop's summary book and puts a bookmark where they stopped, so after a coffee break they continue from the bookmark instead of from the start.

Answer: the projector reads events from the log and builds the read model. It PULLS: it asks the store for "events after position P" (a batch of at most 100), applies each to the wallet and history rows, then saves the new position as the checkpoint named `wallet-projection`. A daemon thread repeats this and always sleeps `poll-ms` (100 ms) after a pass. Because the checkpoint is stored, a restart continues where it stopped; because the projector tolerates duplicates and gaps (Q-20), a crash between applying and saving the checkpoint is harmless.

Follow-up and trap: "Why pull and not push?" Pull keeps the writer independent of the reader, makes restart and replay natural (the reader owns its own position) and needs no broker; the cost is latency of up to a poll interval. Trap: assuming the read model is updated in the same transaction as the append (it is not, by design).

Evidence: `application.ProjectionService`, `application.ProjectionWorker`, `ProjectionServicePlainTest`, S08-05, S08-06, ADR-006.

### Q-09 What is a snapshot, and why is it never the truth?

Analogy: a bookmark in a long novel with a note "up to here the hero had 700 coins". Handy to skip ahead, but if the note is wrong the book is still right.

Answer: a snapshot is a saved `(member, version, balance)` so that loading a state replays only the events after it. CoinLedger keeps one snapshot per member, written best effort after an append when the version is a multiple of the interval (5), and failing to write one never fails the command. It is an optimisation: deleting every snapshot changes nothing but speed. The honest warning is that the load TRUSTS the balance in a usable snapshot (Q-31): the log is the truth, the snapshot is a cache that must be validated by a full replay (reconcile) if you doubt it.

Follow-up and trap: "Why not snapshot every event?" It would double the writes for no gain; the interval trades replay length against write cost (Q-25). Trap: calling the snapshot "the state".

Evidence: `application.SnapshotService`, `SnapshotServicePlainTest`, `WalletQueryServicePlainTest`, S08-08, ADR-009.

### Q-10 What is time travel here?

Analogy: rewinding the passbook to the line you choose and adding up only up to there.

Answer: `GET /api/v1/members/M1/wallet?asOfVersion=3` returns the balance and version as they were after the third event: the state is rebuilt from the first events only. It answers "what was the balance when the dispute started?" for any past version, something the CRUD baseline cannot do (it answers 501 `not_supported`). A malformed `asOfVersion` is 400, and a version above the head is 404 `version_not_found`. Version 0 is the empty wallet.

Follow-up and trap: "Time travel by version or by date?" By version in the lab; a date would need a timestamp on each event and a mapping from time to version (the events do carry a time in the store; the endpoint does not offer it). Trap: promising that a past balance equals what the old `/balance` showed then: that was a projection that may have been stale.

Evidence: `web.QueryController.wallet`, `WalletQueryService.stateAsOf`, `EventSourcedBehaviourTest`, ADR-013.

### Q-11 Why is the CRUD baseline flawed on purpose?

Analogy: to understand why seat belts matter, first watch the crash-test dummy without one.

Answer: the baseline stores a mutable balance and a mutable list of transactions behind the same HTTP contract, and it is written the way such code commonly drifts: no idempotency (the same `commandId` earns twice), no version check (a stale or future `expectedVersion` is accepted), a history that can be edited without touching the balance, no time travel. `CrudFlawTest` (10 tests) pins each flaw so nobody copies it, and the shared contract suite passes on both apps, which is exactly the point: both look right until a retry, a race or an edit exposes the difference. It is a teaching artefact, not a claim that every CRUD service is flawed.

Follow-up and trap: "Is the baseline a strawman?" Partly by design, and the document says so (Q-42); a careful CRUD service can add an idempotency table and a version column, at which point it re-implements pieces of the event-sourced design. Trap: using the baseline for a speed claim.

Evidence: `apps/crud`, `CrudFlawTest`, S08-11, ADR-001.

### Q-12 What is the lab flag, and what does the lab guard do?

Analogy: a fire-drill switch behind a glass cover in a locked cupboard: useful for practice, off by default, and it asks you three questions before it does anything.

Answer: the `/lab` endpoints (reset, inject a duplicate, corrupt a snapshot, pause the projector) exist for teaching and are dangerous. They are controlled by a property that defaults to off. When it is off every `/lab` path answers 404; when it is on, a request must come from an allowed Host (otherwise 403 `forbidden_host`), and a POST must carry the header `X-CoinLedger-Lab: 1` (otherwise 400). The guard is a speed bump against accidents and cross-site requests, not authentication (Q-27, and [12-SECURITY.md](12-SECURITY.md)).

Follow-up and trap: "Is it secure?" It is safe enough for a loopback-only lab, not for a network. Trap: saying the header proves who the caller is.

Evidence: `web.LabGuard`, `web.LabGuardFilter`, `LabGuardPlainTest`, S08-02, ADR-014.

### Q-13 Is the event-sourced app faster than the CRUD one?

Analogy: asking whether a notebook is faster than a calculator. It depends on what you are doing, and each is built for something else.

Answer: no measurement exists (nothing was run), and the design gives no reason to expect a general win. Writes append one event but may replay a stream first (cheap with snapshots); reads of `/balance` are cheap lookups but can be stale; the strong `/wallet` read costs a replay; the baseline's reads and writes are a map lookup under a per-member lock. The honest answer names the criterion: correctness under retry and race favours the event-sourced app by design (S08-03, S08-04 against S08-11); raw latency is unknown and workload-dependent; operational simplicity favours the baseline. [11-PERFORMANCE.md](11-PERFORMANCE.md) section 9 gives a benchmark plan with blank tables.

Follow-up and trap: "What number would convince you?" A p99 under a stated mix on the same machine, with the first-run effects removed and the database variant measured separately. Trap: quoting a number from a blog.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md), [17-VERIFICATION.md](17-VERIFICATION.md).

### Worked examples, beginner tier

All numbers below are ILLUSTRATIVE and follow the rules of the code (points 1 to 1,000,000, version from 1); they are not measurements.

**Example B1 - replay the passbook.** Member `M1` starts empty (version 0, balance 0).

| Step | Command | Result | Event stored | Version after | Balance after |
|---|---|---|---|---|---|
| 1 | earn 100, reason `WELCOME` | 201 | `PointsEarned(100, WELCOME)` | 1 | 100 |
| 2 | earn 50 | 201 | `PointsEarned(50, UNSPECIFIED)` | 2 | 150 |
| 3 | redeem 30 | 201 | `PointsRedeemed(30, UNSPECIFIED)` | 3 | 120 |
| 4 | earn 200 | 201 | `PointsEarned(200, UNSPECIFIED)` | 4 | 320 |
| 5 | redeem 400 | 422 `insufficient_points` | none | 4 | 320 |

`GET /wallet` after step 5 answers balance 320, version 4. `GET /wallet?asOfVersion=3` answers balance 120, version 3. `asOfVersion=0` answers balance 0, version 0; `asOfVersion=9` answers 404 `version_not_found`. Take-away: four stored events produce every answer; the refused command left no trace in the log.

**Example B2 - a retry after a timeout.** The client sends earn 100 with `commandId` `c-1` and loses the response, then sends the same request again.

| Call | Event-sourced app | CRUD baseline |
|---|---|---|
| first `c-1`, 100 | 201, version 1, balance 100 | 201, balance 100 |
| second `c-1`, 100 | 200 with `Idempotent-Replay: true`, version 1, balance 100 (the balance at the original version), no event appended | 201, balance 200 (credited twice) |
| third `c-1`, 200 (a different amount) | 409 `command_conflict` | 201, balance 400 |

Take-away: the retry is safe in one app and doubles the points in the other; `EventSourcingContract` and S08-03 pin the first, `flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays` and `flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither` pin the second.

**Example B3 - reading the stale flag.** Member `M1` has 5 events (head version 5). The projector has applied 3 of them.

| Moment | `/balance` answer | Reason |
|---|---|---|
| projector behind | `asOfVersion` 3, `headVersion` 5, `stale` true, balance as of event 3 | the read model has not caught up |
| after one projector pass | `asOfVersion` 5, `headVersion` 5, `stale` false | caught up |
| a new command appends event 6 | `asOfVersion` 5, `headVersion` 6, `stale` true for up to about one poll interval (ASSUMPTION: 100 ms plus the pass) | the write is ahead of the read model |

Take-away: `stale` compares two versions of the same member; it is not a clock and not a guarantee of correctness, only of freshness.

## Part I - Intermediate questions

### Q-14 Walk through an earn command from HTTP to the log.

Analogy: posting a letter: the post office checks the envelope (shape), looks in its book for a letter with the same stamp number (idempotency), checks the rules, and only then writes it into the permanent register.

Answer: (1) `CommandController.parse` checks the media type (`application/json` in UTF-8), reads at most 16 KiB, parses a strict JSON object (no duplicate keys, no trailing tokens, no unknown property), and validates `commandId`, `points`, `reason`, `expectedVersion` and the member id by pattern. (2) `WalletCommandHandler.handle` loads the current state (snapshot plus tail). (3) It looks up the (member, commandId): a hit is a replay or a conflict, judged before anything else (Q-16). (4) It checks `expectedVersion` against the state version. (5) `WalletRules.decideEarn` returns the event (range check on points). (6) `EventStore.append(member, expectedVersion = state.version, event)` writes it conditionally and answers `Appended`, `Duplicate` or `Conflict`. (7) After a durable append, `SnapshotService.maybeSnapshot` may write a snapshot (best effort). (8) The controller answers 201 with the event, version, event id and the balance after. The read model is NOT touched: the projector catches up asynchronously.

Follow-up and trap: "Where is the transaction?" In memory mode, inside the in-memory store's atomic append; in PostgreSQL mode, in one transaction with an advisory lock (Q-18). The projector is a separate step, so the command's success never depends on the read model. Trap: saying the controller validates business rules; it validates shape, the domain validates meaning.

Evidence: `web.CommandController`, `application.WalletCommandHandler`, `domain.WalletRules`, `EventSourcedBehaviourTest`, [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md).

### Q-15 Why three attempts, and why only without `expectedVersion`?

Analogy: a shop assistant whose till drawer was grabbed by a colleague a moment ago: they look again and retry, but give up after the third time rather than stand there for ever.

Answer: when the append finds the stream moved (a `Conflict`), the handler's reaction depends on the caller. With `expectedVersion` the caller said "only if the wallet is still at version N": the conflict is the answer and the handler throws 409 `version_conflict` at once, naming the current version. Without it the caller accepts "whatever the latest state is", so the handler reloads, decides again on fresh state (a redeem may now be refused, correctly) and tries again, at most `MAX_ATTEMPTS` = 3 attempts in total, with no back-off, then 409 with the last known version. The bound prevents a hot stream from keeping one request busy for ever; with no back-off the retries are cheap but can collide again under heavy contention.

Follow-up and trap: "Why re-decide instead of re-append the same event?" Because the decision depends on the state: after the other writer's redeem, this redeem may no longer be allowed. Trap: reading "3 attempts" as "3 retries" (it is 3 in total, which `theRetryIsBoundedAtThreeAttemptsInTotal` pins).

Evidence: `WalletCommandHandler.MAX_ATTEMPTS`, `WalletCommandHandlerPlainTest.theRetryIsBoundedAtThreeAttemptsInTotal`, S08-04, ADR-003.

### Q-16 In which order are replay, version check and domain rule judged?

Analogy: the clerk first asks "did I already process this exact slip?" before asking whether the slip is still valid today.

Answer: inside `handle`, per attempt: (1) a redeem for a member with no events is 404 `member_not_found`; (2) the (member, commandId) lookup, which returns a replay or a 409 `command_conflict`; (3) the `expectedVersion` check; (4) the domain decision (invalid points 422, insufficient points 422); (5) the conditional append. The point range is also checked at the very start. The consequence that interviewers like: a replay of an old command is answered even when `expectedVersion` is now stale and even when the balance has since dropped (the original answer is returned), because a retry must get the first answer, not a new judgement. A new command with the same id but other points is a conflict, not a replay.

Follow-up and trap: "What if the original was a redeem that would fail today?" It still replays, because the event already exists. Trap: putting the version check before the idempotency check, which would turn a harmless retry into a spurious 409.

Evidence: `WalletCommandHandler.handle`, `aReplayAnswersTheBalanceAtTheOriginalVersionNotTodays`, `EventSourcingContract`, ADR-004.

### Q-17 What do the store ports promise, and what are the two adapters?

Analogy: a wall socket standard. Any plug that fits can be used; the house wiring behind the wall can be replaced without changing the lamps.

Answer: the application depends on ports in `application.port` (an event store with conditional append, read by stream, read after a position, find by command, current version, head position; a snapshot store; a read-model store; a checkpoint store), and two adapters implement them: an in-memory adapter (the default, no database) and a PostgreSQL adapter using plain JDBC. The same contract suite (`EventSourcingContract`) runs against both so they behave the same: append is atomic, the version of a stream is contiguous, a duplicate command id is reported as `Duplicate` and a lost race as `Conflict`. The domain and the application classes know no framework and no JDBC; the choice is made in `MemoryWiring` or `JdbcWiring` at start.

Follow-up and trap: "Why JDBC and not JPA?" The append needs exact control of the SQL, the constraints and the lock; an ORM would hide the very behaviour the lab teaches. Trap: believing the in-memory adapter proves the PostgreSQL behaviour (the 25 gated adapter tests exist for that, and they run only when a database is configured).

Evidence: `application.port.EventStore`, `adapter.memory`, `adapter.jdbc`, `DependencyRulePlainTest`, ADR-011.

### Q-18 Why constraints plus an advisory lock in PostgreSQL?

Analogy: a bouncer at the door (the lock: one at a time) and a numbered-page ledger that physically cannot hold two page-7s (the constraints). The bouncer keeps order; the ledger is the guarantee if the bouncer ever dozes.

Answer: the append runs in one transaction: it takes `pg_advisory_xact_lock(8008)` (a database-wide lock released at commit or rollback) so the next global event id and the per-member version are assigned one append at a time, then inserts the row. The unique `(member_id, version)` makes a second event at the same version impossible, the unique `(member_id, command_id)` makes a duplicate command impossible, and the global position comes from a sequence (`event_position_seq`). A violation is translated, after the rollback (an aborted transaction cannot be queried), into `Duplicate` or `Conflict` by a fresh read of the command id and of the stream. The lock has a second job beyond ordering appends: it makes commit order equal position order, so a pull-based projector can never skip an event whose lower position commits late (ADR-012, the "ticket problem"); the constraints are the correctness guard and would still hold if the lock were removed.

Follow-up and trap: "A global lock does not scale." Correct: all appends serialise, which is why the capacity note says to measure before claiming (Q-39). Trap: forgetting that sequence values can have gaps after a rollback, so the global event id is ordered, not gap-free.

Evidence: `adapter.jdbc.JdbcEventStore`, `coinledger-schema.sql`, `theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence` and `concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict` (gated), S08-10, ADR-012.

### Q-19 How does the pull-based projector run?

Analogy: a courier on a fixed round: collect up to 100 parcels from the depot, deliver them, note the last parcel number, rest briefly, repeat.

Answer: `ProjectionWorker` is a daemon thread that calls `ProjectionService.step` in a loop and sleeps `poll-ms` (100) after EVERY pass, work or not. A `step` reads the checkpoint, reads at most `batch` (100) events after it, delivers each through `deliver` (Q-20), then advances and saves the checkpoint only if events were delivered; an idle pass does three reads (checkpoint, events after, head position) and no write. One lock serialises step, deliver, rebuild, status and reset, so the worker, the lab endpoints and the tests never interleave. A failing pass is counted and the loop continues. The drain ceiling is therefore about batch divided by (poll plus pass time): roughly 1,000 events per second at 100 per 100 ms plus the pass (ESTIMATE, UNVERIFIED), the bound that matters when a burst arrives.

Follow-up and trap: "Why always sleep, even after a full batch?" Simplicity and fairness at the price of throughput; a worker that skipped the sleep after a full batch would drain faster and is a trade-off to measure (item for [11-PERFORMANCE.md](11-PERFORMANCE.md)). Trap: assuming real-time updates.

Evidence: `application.ProjectionWorker`, `application.ProjectionService`, `config.ProjectionWorkerLifecycle`, S08-05, S08-06, ADR-006.

### Q-20 How are duplicate and out-of-order events handled?

Analogy: sorting mail into pigeonholes by page number: a page you already filed is thrown away, and a page that skips ahead waits on the side until the missing pages arrive.

Answer: `deliver` is idempotent per (member, version) and has three outcomes (`DeliveryOutcome`): `APPLIED` (the version is exactly lastVersion + 1: update the wallet row and add the history row), `DUPLICATE_IGNORED` (the version was already applied: nothing changes) and `HELD_OUT_OF_ORDER` (the version skips ahead: keep it in memory until its predecessors arrive, then drain in order). The read model's primary key is the last line of defence against a second row. The projector never reads the event store beyond the event it was given: the new balance is the previous projected balance plus or minus the event's points. S08-06 injects a duplicate and a gap through the lab and asserts the held, applied, drained and ignored outcomes.

Follow-up and trap: "What if the held event's predecessor never arrives?" It stays held (and the member shows as lagging); a rebuild from the log heals it. Held events live in memory, so a restart loses them, which is safe because the checkpoint was not advanced past them. Trap: believing the log can deliver out of order by itself; the lab injects disorder to prove the handling, as at-least-once delivery from a broker would.

Evidence: `application.DeliveryOutcome`, `ProjectionServicePlainTest.theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, S08-06, ADR-007.

### Q-21 Why does `/balance` read the projection first and the head second?

Analogy: reading the scoreboard and then asking the referee how many goals have been scored: the referee's number can only be the same or higher, never lower.

Answer: the head version only grows. If the controller read the head first and the projection second, a projector step between the two reads could make the projection newer than the head it reported (`asOfVersion` above `headVersion`, a nonsensical answer). Reading the projection first guarantees `asOfVersion <= headVersion`, so `stale = asOfVersion < headVersion` is always meaningful. The two reads are not atomic, so the flag can be true for a state that has just caught up, but it can never be false for a state that is behind.

Follow-up and trap: "Why not one transaction?" The read model and the log are different stores in PostgreSQL mode and the lab does not couple them; the ordering of the reads gives the invariant without a transaction. Trap: reversing the order "to be fresh".

Evidence: `web.QueryController.balance` (the comment names the order), `EventSourcedBehaviourTest`, ADR-005.

### Q-22 When do you use `/wallet` and when `/balance`?

Analogy: the till receipt (exact, takes a moment to print) versus the display on the shop window (instant, may be a few seconds behind).

Answer: `/wallet` is the strong read: it replays the stream (snapshot plus tail) and is exactly what a command would decide on; use it where a decision depends on the number (a checkout that must not overspend), at the price of work proportional to the tail. `/balance` and `/history` come from the read model: cheap, paginated in a real system, and eventually consistent with the `stale` flag; use them for dashboards and lists. A good client shows `/balance` fast and, for the decisive action, either calls `/wallet` or simply sends the command (which is always judged on the true state). The contract suite checks that the same data gives the same balance on both once the projector has caught up.

Follow-up and trap: "Can the client avoid the strong read?" Yes: send the redeem with `expectedVersion` from the last view; a stale view yields 409 and the client reloads. Trap: using `/balance` to decide and then being surprised by a 422.

Evidence: `web.QueryController`, `EventSourcedBehaviourTest`, S08-05, ADR-005.

### Q-23 Rebuild or reconcile: which, when, and at what cost?

Analogy: reconcile is an auditor comparing the summary book with the receipts and writing down every difference; rebuild is throwing the summary book away and copying it again from the receipts.

Answer: both are lab operations. `GET /lab/reconcile` replays EVERY stream in full and compares the replay balance with the projection (balance, version, history rows) and with the snapshot (balance at the snapshot's version), reporting problems such as `projection balance X differs from the replay balance Y`; being behind the log is reported as `lagging`, not as a problem. It changes nothing and costs O(total events). `POST /lab/projection/rebuild` clears the read model and checkpoint and re-projects from the start while holding the projector lock, so it changes the read model and blocks step, status and reset for its duration. Use reconcile to detect, rebuild to heal the read model; a corrupt snapshot is healed by `snapshot/take` or deletion, not by a rebuild (it does not touch snapshots). Cost grows with the number of events, so neither belongs in a hot path.

Follow-up and trap: "Why is the read model disposable?" Because the log can always recreate it, which is why a projection bug is a rebuild and not a data loss. Trap: running reconcile on a schedule against a large production log without bounding it.

Evidence: `application.ReconciliationService`, `ProjectionService`, `ReconciliationServicePlainTest`, `corruptThenReconcileFlagsTheMemberAndRebuildHealsIt`, S08-07, ADR-008.

### Q-24 How does upcasting v1 to v2 work, and why on read?

Analogy: a translator who reads old letters aloud in today's language without rewriting the old paper.

Answer: schema version 1 events (legacy) have the payload shape `{"points":N}` for an earn and `{"amount":N}` for a redeem, with no reason; version 2 (current) is `{"points":N,"reason":"..."}`. `EventSerde.toDomain` applies the upcast chain when it reads: a v1 earn becomes `PointsEarned(N, "LEGACY")` and a v1 redeem's `amount` is renamed to points, with the reason `LEGACY`. New events are always written in v2. The stored row is never rewritten, so history written years ago stays byte for byte as it was, replays and time travel behave the same for old and new events, and a bug in an upcaster is fixed by fixing code, not data. Reading is strict: a v2 payload with an extra or missing field is an `UnknownEventException`, not a guess.

Follow-up and trap: "Why not migrate the table?" A migration rewrites immutable history and must be right the first time; an upcaster can be corrected and re-run for free. The cost is that every reader pays the conversion and the code must keep every old shape for ever. Trap: forgetting that the projector and snapshots read through the same upcaster.

Evidence: `application.EventSerde`, `web.LegacyAppender` (the lab appends a legacy event), `EventSerdePlainTest`, S08-09, ADR-010.

### Q-25 How do snapshots work here (interval, tail, trust)?

Analogy: a library bookmark placed every fifth page: to resume you start at the last bookmark, not on page one.

Answer: after an append whose resulting version is a multiple of the interval (5), `SnapshotService.maybeSnapshot` stores `(member, version, balance)`; there is ONE snapshot per member, replaced by newer ones, and a failing store never fails the command. `currentState` loads the snapshot when its version is between 1 and the head and replays the tail after it, so the tail is at most 4 events at the default interval (the version modulo 5). A snapshot above the head or below 1 is ignored and the replay starts from event 1. Because only one snapshot exists, `asOfVersion` below its version cannot use it and replays from the beginning. The balance is trusted as stored (Q-31).

Follow-up and trap: "What interval is right?" It trades replay length against write cost and storage: an ESTIMATE, not a measurement; section 5.2 of [11-PERFORMANCE.md](11-PERFORMANCE.md) has the reasoning and a plan to measure. Trap: claiming snapshots make reads O(1); they make them O(interval).

Evidence: `application.SnapshotService`, `WalletQueryService.currentState`, `SnapshotServicePlainTest`, S08-08, ADR-009.

### Q-26 What does a time-travel read cost and when does it fail?

Analogy: asking the clerk for the balance on a past page: the clerk has to add up from the start (or from a bookmark that is early enough).

Answer: `stateAsOf(member, k)` replays events 1 to k (using no snapshot unless its version is at most k, and since there is one snapshot per member it often cannot help), so the cost is proportional to k. The endpoint validates `asOfVersion` as a non-negative integer of at most 18 digits (400 otherwise), answers 404 `member_not_found` for an unknown member and 404 `version_not_found` above the head. It is a strong read of the log, never stale, and works through the upcasters, so legacy events replay correctly. It is unbounded in cost and has no rate limit, which is why [12-SECURITY.md](12-SECURITY.md) lists it among the availability weaknesses.

Follow-up and trap: "Can I ask by timestamp?" Not in this lab (Q-10). Trap: using time travel to audit "what the user saw": the user saw a projection that may have been stale.

Evidence: `application.WalletQueryService.stateAsOf`, `web.QueryController.wallet`, `EventSourcedBehaviourTest`, ADR-013.

### Q-27 Why does the lab guard check in the order 404, 403, 400?

Analogy: a door that first pretends there is no room (404), then checks you are on the guest list (403), and only then checks you really meant to push the big red button (400).

Answer: the order gives an attacker the least information and the clearest errors. With the flag off, every `/lab` path is a 404: indistinguishable from a path that does not exist, so a scanner learns nothing. With the flag on, a foreign `Host` header (a DNS-rebinding page, a proxy) is 403 `forbidden_host` before anything else is looked at. Only then, for a POST, the custom header `X-CoinLedger-Lab: 1` is required (400 without it): a browser cannot add a custom header on a cross-site simple request without a CORS preflight the app never answers, which is the defence against cross-site request forgery. GET lab endpoints are read-only and need no header.

Follow-up and trap: "Does the header authenticate?" No: anybody with a client can send it; it only stops forms and images on other sites (Q-12). Trap: guarding `/api` the same way and breaking the contract (decision D-02 in [12-SECURITY.md](12-SECURITY.md)).

Evidence: `web.LabGuardFilter`, `web.LabGuard`, `LabGuardPlainTest`, `EventSourcedLabOffTest`, S08-02, ADR-014.

### Q-28 How do you test an event-sourced aggregate?

Analogy: a recipe test: say which ingredients are already in the bowl (given), what you add (when), and what the bowl should contain (then).

Answer: three styles. Given-when-then on the pure rules: given a list of events (the state), when a command is decided, then an exact event is produced or an exact exception is thrown (`WalletRulesPlainTest`, no framework, no I/O). Replay tests: given a stored stream, folding it yields a state, and the same stream replayed twice gives the same state (`WalletQueryServicePlainTest`). Behaviour and contract tests through HTTP and the ports: the shared `LedgerContract` and the `EventSourcingContract` run against the in-memory adapter and, when a database is configured, against PostgreSQL. Concurrency tests (parallel writers, parallel duplicates) assert that exactly one wins and the rest conflict or replay. The test counts (243 plain, 25 gated adapter tests, 46 Spring tests of which 5 are gated; CRUD 48) come from the brief, are not executed here, and a green count proves less than the list of what the tests cannot see ([10-TESTING.md](10-TESTING.md)).

Follow-up and trap: "How do you test the projector's race with the writer?" Deterministically: drive `step` by hand through the lab, as S08-05 does, instead of sleeping. Trap: testing only through the HTTP layer and never the pure rules.

Evidence: `WalletRulesPlainTest`, `WalletCommandHandlerPlainTest`, `ProjectionServicePlainTest`, `LedgerContract`, `EventSourcingContract`, [10-TESTING.md](10-TESTING.md), ADR-015.

### Worked examples, intermediate tier

**Example I1 - the retry rule with and without `expectedVersion`.** Member `M1` is at version 4, balance 320. Two clients each send redeem 200 at the same moment.

| Case | Client A | Client B | Outcome |
|---|---|---|---|
| no `expectedVersion` on either | decides at version 4, appends version 5 | its append finds head 5, reloads (balance 120), decides again: 200 > 120, throws 422 `insufficient_points` | A 201 (balance 120), B 422 after attempt 2 |
| both send `expectedVersion` 4 | wins version 5 | its append conflicts at once: 409 `version_conflict` naming version 5, no retry | A 201, B 409 (the client reloads and decides) |
| redeem 100 from both, no `expectedVersion` | wins version 5 (balance 220) | conflict, reload, decide again at version 5, append version 6 (balance 120) | both succeed: attempts 1 and 2 |

Take-away: the third row is the reason the retry exists; the second is why a careful client sends `expectedVersion`. The loser never overspends in any row.

**Example I2 - the snapshot interval arithmetic.** Interval 5. Member `M1` has 12 events.

| Quantity | Value | How |
|---|---|---|
| snapshots taken so far | at versions 5 and 10; the version 10 snapshot replaced the version 5 one | one snapshot per member |
| head version | 12 | |
| tail to replay on a command | 2 events (11 and 12) | 12 minus 10, equal to `12 mod 5` |
| `asOfVersion=7` | replays 7 events | the snapshot (version 10) is above 7, so it cannot help |
| `asOfVersion=11` | replays 1 event after the snapshot | |
| snapshot deleted | tail becomes 12 events | the full replay |

Take-away: at most 4 events after a snapshot at interval 5, and no help for past versions below the latest snapshot (all ILLUSTRATIVE; costs are not measured).

**Example I3 - projector drain arithmetic.** Assume `poll-ms` 100, batch 100, an ASSUMED pass time of 20 ms when it has work.

| Quantity | Value | How |
|---|---|---|
| time per full pass | about 120 ms | 100 ms sleep plus 20 ms of work |
| drain ceiling | about 833 events per second | 100 events per 120 ms |
| a burst of 5,000 events | about 6 seconds to drain, if no new events arrive | 5,000 divided by 833 |
| idle polling | 10 passes per second, 3 reads each, no writes | one pass per 100 ms |
| `/balance` during the burst | `stale` true until caught up | ADR-005 |

Take-away: lag is bounded by arithmetic you can do aloud, and every figure is an ESTIMATE until measured ([11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.4).

## Part A - Advanced questions

### Q-29 Two writers use the same `expectedVersion`: who wins?

Analogy: two people reach for the last seat with the same ticket number; the usher seats the first and tells the second "that seat is taken, here is the new seating plan".

Answer: both decide on version N and both attempt "append at N + 1 if the stream is at N". The store makes that append atomic: in memory by the atomic check inside the store, in PostgreSQL by the advisory lock and, as the real guarantee, the unique `(member_id, version)`. Exactly one append is `Appended`; the other is `Conflict` carrying the actual version. Because the caller sent `expectedVersion`, the handler does not retry: it answers 409 `version_conflict` naming the current version, and the client reloads and decides again. The invariant "the balance never goes below zero" holds in every interleaving, because a decision is only ever appended on top of the exact state it was made on. `EventSourcingContract.parallelWritersWithTheSameExpectedVersionLetExactlyOneWin` runs this with parallel threads, and S08-04 runs parallel redeems against the running app and checks the balance never goes negative.

Follow-up and trap: "What if the two use no `expectedVersion`?" Then the loser reloads and decides again (Q-15), so both may succeed, or the loser may now be refused with 422. Trap: believing the unique constraint alone gives you the business rule: it gives you a unique version, and the business rule holds because the decision is re-made on the new state.

Evidence: `EventSourcingContract.parallelWritersWithTheSameExpectedVersionLetExactlyOneWin`, `WalletCommandHandler.handle`, `JdbcEventStore` (gated tests), S08-04, ADR-003, ADR-012.

### Q-30 The same command id arrives twice at the same time.

Analogy: two clerks pick up photocopies of the same slip at the same moment; the register has a column that cannot hold the same slip number twice, so the second clerk is told "already filed, here is the receipt".

Answer: both requests look up (member, commandId), find nothing, decide and append. One append wins. The other hits the uniqueness of `(member_id, command_id)` and the store answers `Duplicate` with the existing event instead of an error; the handler then runs the same replay-or-conflict logic as a sequential retry: the same type and points give 200 with `Idempotent-Replay: true` and the original answer, other points give 409 `command_conflict`. So exactly one event exists and both callers get a consistent answer. In PostgreSQL the translation of the violation happens after the transaction has rolled back, by a fresh read that decides `Duplicate` or `Conflict` (in practice the advisory lock makes the lookup inside the transaction see the winner, so the violation path is the safety net).

Follow-up and trap: "Which check wins if both could apply?" The command-id lookup comes first, in the handler and in the adapter, so a duplicate command that also carries a stale version is reported as the duplicate (the answer the client needs). Trap: a lookup-then-insert without a unique constraint, which is the classic race.

Evidence: `concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates` (gated), `EventSourcingContract`, `WalletCommandHandlerPlainTest`, S08-03, ADR-004, ADR-012.

### Q-31 A snapshot has a wrong balance: what happens?

Analogy: the sticky note on the jar says 700 but the jar really holds 500; anyone who trusts the note spends coins that are not there.

Answer: the load trusts the snapshot's balance whenever its version is between 1 and the head: `aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay` documents it. Consequences: (1) commands decide on the wrong state, so a redeem that a full replay would refuse is accepted and an event is appended; the log now holds a real over-redemption that no snapshot repair can undo; (2) the next automatic snapshot is built from the state just computed, which started from the bad snapshot, so the error can be copied forward (17 section 8 item 19); (3) `/wallet` returns the wrong balance while `/balance` (projection) is right, which is a symptom to look for. Detection: `GET /lab/reconcile` replays every stream and reports `snapshot balance X differs from the replay balance Y`. Repair of the snapshot: `POST /lab/snapshot/take` (a full replay, replaces it: `takeIgnoresAndReplacesACorruptedSnapshot`) or `snapshot/delete`. Repair of the damage already done: a compensating event, never an edit.

Follow-up and trap: "So are snapshots unsafe?" They are safe while only the application writes them from replayed state; the design rule (ADR-009) is that they are never a source of truth, and the lab shows what happens when that rule is broken. A production design would add a checksum or a periodic validating replay (section 4.12 of [12-SECURITY.md](12-SECURITY.md)). Trap: saying "the snapshot is validated on load": it is not.

Evidence: `WalletQueryServicePlainTest.aSnapshotWithAWrongBalanceIsTrustedByTheLoadButNotByTheFullReplay`, `SnapshotServicePlainTest`, `ReconciliationServicePlainTest`, S08-08, 17 section 8 items 10 and 19, ADR-009.

### Q-32 What limits how fast the read model catches up?

Analogy: a conveyor belt with a worker who takes up to 100 boxes, packs them, then rests a fixed moment before the next lot, however many boxes are waiting.

Answer: the pass cycle is (work time) plus a fixed sleep of `poll-ms` after every pass, delivering at most `batch` events: the ceiling is batch divided by (poll plus pass), about 833 events per second at 100, 100 ms and an assumed 20 ms pass (ESTIMATE). If the write rate exceeds it, the lag grows without bound until the writes stop; below it the lag stays under about one cycle. Other limits: one lock serialises the worker with the lab and rebuild; in PostgreSQL mode each pass costs round trips (checkpoint, read, head) and the writes of the read model rows; a single worker means no parallelism, and the order is global. Raising `batch` raises the ceiling roughly in proportion until the pass time dominates; lowering `poll-ms` cuts idle latency but raises idle load (10 passes per second at 100 ms, 3 reads each). `start.sh` exposes only the projection mode and snapshot settings, so changing poll or batch means passing the Spring properties yourself.

Follow-up and trap: "How would you know the lag in production?" The status exposes lag in events (`lagEvents`) and the `stale` flag per member, but no alarm exists (17 section 8 item 20): an operational gap. Trap: giving a throughput number without the assumptions that produced it.

Evidence: `application.ProjectionWorker`, `ProjectionService.step`, [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 5.3 and 5.4, S08-05, ADR-006.

### Q-33 What if the process dies after the append but before the projection or snapshot?

Analogy: the shop wrote the sale in the permanent ledger, then the lights went out before the summary book was updated; in the morning the clerk resumes from the bookmark and the summary is brought up to date.

Answer: the append is the commit point. Before it, nothing happened (the client got no 2xx and may retry safely with the same `commandId`). After it, the event is durable and the command will replay as 200 on a retry. The projector is a separate step: its checkpoint is saved after a batch, so on restart it re-reads from the last saved position and re-delivers events it may already have applied; the per-version idempotency (Q-20) ignores them, so the read model converges. A snapshot that was not written is simply absent (the load replays more events); a snapshot write failure never fails the command. What can be lost: held out-of-order events (in memory), which are re-read from the log, and the in-memory adapter's whole log when the process ends: memory mode is for learning, PostgreSQL mode keeps events and the checkpoint across a restart (S08-10 asserts this).

Follow-up and trap: "Can the client see a 201 for something that is lost?" Not in PostgreSQL mode: the 201 is sent after the transaction committed. Trap: assuming the projection is part of the command's transaction.

Evidence: `WalletCommandHandler.handle`, `SnapshotService`, `ProjectionService`, `EventSourcedJdbcBehaviourTest` (gated), S08-05, S08-10, ADR-006.

### Q-34 Events arrive with a gap: what is held and what is lost?

Analogy: pages of a report arrive out of order in the post: you keep page 3 on the side until pages 1 and 2 are filed, then file all three in order.

Answer: S08-06 pauses the worker, writes three events for a member and injects them as `EV-000003`, `EV-000001`, `EV-000002`, `EV-000001` through `POST /lab/projection/inject`: version 3 is `HELD_OUT_OF_ORDER` (the version skips ahead of lastVersion + 1), version 1 is `APPLIED`, version 2 is `APPLIED` and the held version 3 drains automatically, and the second delivery of version 1 is `DUPLICATE_IGNORED`. The read model ends equal to a replay of the stream and the counters (held, duplicate, applied) show what happened. Nothing is lost: held events sit in memory and the log still has them; a restart or a rebuild clears the held set and the projector re-reads from the checkpoint. Injected events do not move the checkpoint, so the scenario never steps afterwards.

Follow-up and trap: "What if version 2 never comes?" Version 3 stays held and the member shows as lagging; because the real projector pulls in log order, a real gap cannot occur from the store (versions are contiguous per member), so a persistent gap signals a bug or a lost event upstream, found with reconcile. Trap: confusing a held event with a dropped one.

Evidence: `ProjectionServicePlainTest.theInjectScenarioHoldsAppliesDrainsAndIgnoresTheDuplicate`, `web.LabController` (`/lab/projection/inject`), S08-06, ADR-007.

### Q-35 Add a third event schema safely.

Analogy: a new edition of a form: the office keeps accepting old forms and has a clerk who copies each old form onto the new one when it is read, never editing the filed originals.

Answer: say the business wants a `channel` on each earn. Steps: (1) define the v3 payload and bump the current schema number; the writer produces v3 only. (2) Keep the v1 to v2 step and add a v2 to v3 step with an explicit default for events that have no channel (as v1 got the reason `LEGACY`), and run each old event through the whole chain on read. (3) Make the reader strict about the exact fields of each version, as it is today, so an unknown shape fails loudly. (4) Add tests: a v1, a v2 and a v3 event all replay to the same current domain event; a stream mixing all three gives the right balance; time travel across the boundary works (S08-09 does this for v1 and v2). (5) Roll out readers before writers: an old instance cannot read v3 (the lab has one reader/writer per deployment, a real fleet needs this order), and a rollback after v3 events exist needs the old code to understand them. Honest note: the current code dispatches `schema == 1 ? upcastV1ToV2 : readV2`, so a third version means turning that into a loop over steps; that is a small change but it is a change, not a configuration.

Follow-up and trap: "Why not rewrite old events?" It rewrites immutable history and removes the ability to explain what was originally recorded (Q-24). Trap: adding a field that old events cannot supply a sensible default for without deciding what that default means to the business.

Evidence: `application.EventSerde`, `EventSerdePlainTest`, S08-09, ADR-010.

### Q-36 Analyse the baseline's retry and stale-writer flaws.

Analogy: a cashier's till that adds every receipt it is handed, even the same receipt twice, and accepts a form that says "I saw version 2" when the till is at version 9.

Answer: flaw 1: no idempotency. A retried earn with the same `commandId` credits again (`flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`) and a different amount under the same id is also accepted (`flaw1TheSameCommandIdWithOtherPointsIsNotAConflictEither`); in the real world a gateway timeout plus a client retry doubles the points, with no trace of the cause. Flaw 2: `expectedVersion` is accepted but never compared (`flaw2AStaleOrFutureExpectedVersionIsAccepted`), so two clients that both read the wallet and write are not protected from each other (the business-level lost update), even though the baseline's per-member `synchronized` prevents a memory data race (`flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign`: the safety comes from the lock, not the design, and would not survive a second instance or a database). Flaw 3: the history is editable without touching the balance, and `/lab/consistency` can see drift but not say which side is right (`flaw3AnEditedHistoryRowLeavesTheBalanceAloneAndTheConsistencyCheckFlagsTheDrift`). Flaw 4: no time travel (501). Flaw 5: no projection, hence nothing is ever stale, which is a benefit the baseline really has.

Follow-up and trap: "Can CRUD be fixed?" Yes, with an idempotency table, a version column and an append-only history table; the point is the cost of re-deriving, by hand, what the event log gives by construction. Trap: forgetting to credit the baseline's genuine advantages (simplicity, immediate consistency).

Evidence: `CrudFlawTest` (10 tests), `apps/crud`, S08-03, S08-04, S08-11, ADR-001.

### Q-37 Immutable events versus a request to erase personal data.

Analogy: a stone tablet that cannot be erased: the law says a name must be removed, so either you never carve the name on it, or you carve it in a code that only a key can read and then throw away the key.

Answer: the log is immutable by design, and a right to erasure conflicts with that if the events hold personal data. CoinLedger sidesteps it: members are numbers (`M1`), the reason is a restricted pattern and the lab is fictional, so no personal data exists. For a real system the options are: keep personal data out of events (store a reference to a separate, deletable record); crypto-shredding (encrypt personal fields with a per-member key kept elsewhere and delete the key on request: the events stay, the data becomes unreadable, and the read model and snapshots must not hold clear copies); or rewrite the log (breaks the version chain, the uniqueness constraints and every derived store, so it is the last resort). Decision D-03 in [12-SECURITY.md](12-SECURITY.md) lists the options with the safest default (no personal data in the lab).

Follow-up and trap: "Is a legal decision involved?" Yes: which data must be erasable, and when retention overrides erasure, is a legal question, not an architecture one; the design just must not make either impossible. Trap: promising "we can delete events" in an event-sourced system without naming the cost.

Evidence: [12-SECURITY.md](12-SECURITY.md) section 4.8 and D-03, ADR-002, ADR-016.

### Q-38 How do you benchmark the two apps honestly?

Analogy: racing two cars: same track, same weather, same fuel, several laps, and you say which car is better at what rather than "which is faster".

Answer: first decide the question (append latency, strong read, `/balance` read, burst drain, restart time), because the apps do different work per operation and one number hides that. Then: same machine, same JVM settings, lab flag off, warm-up discarded, many iterations, report percentiles (p50, p95, p99) and the spread, not an average; run memory mode and PostgreSQL mode separately; write down the assumptions (workload mix, member count, stream length, snapshot interval, poll and batch). Stream length matters: with snapshots the tail is at most 4 events, without them a command replays the whole stream, so a benchmark on short streams flatters the event-sourced design. Never compare a stale read to a strong one. [11-PERFORMANCE.md](11-PERFORMANCE.md) section 9 has twelve experiments (P-01 to P-12) with blank result tables and the predictions written before running; the document claims no numbers.

Follow-up and trap: "What would make you doubt the result?" Run-to-run variation larger than the difference, a laptop that throttles, a database that was still starting, or a cache you did not account for. Trap: reporting a prediction as a result.

Evidence: [11-PERFORMANCE.md](11-PERFORMANCE.md) sections 4, 8 and 9, [17-VERIFICATION.md](17-VERIFICATION.md).

### Q-39 The PostgreSQL pool is 10 and appends take one advisory lock: analyse it.

Analogy: ten waiting-room chairs and one doctor's door that admits one patient at a time: the room can fill with people who only wait.

Answer: every append holds a pool connection from the start of its transaction, takes the advisory lock (key 8008) and holds it until commit, so at any moment one append works and up to nine others (the pool is at most 10) can be waiting for the lock WHILE holding connections. Reads (`/balance`, `/history`, a snapshot-based `/wallet`) and the projector worker also need connections. A request that cannot get a connection waits at most `connectionTimeout` (3000 ms) and then fails with 500 `internal_error`. Throughput of appends is bounded by the lock hold time: at an ASSUMED 5 ms per commit the ceiling is about 200 appends per second (1000 divided by 5) however many threads exist; at 20 ms it is 50 per second. The constraints, not the lock, are the safety, so a design that wants parallel appends for different members would have to change the projector as well (ADR-012: a per-member lock alone does not repair the cross-member commit-order problem; a projector that tolerates late commits does, at the price of complexity), a trade-off to measure. Raising the pool beyond what the lock allows only adds waiters.

Follow-up and trap: "Why a global lock at all?" It makes commit order equal position order, which the projector's single checkpoint relies on: without it a transaction holding a lower position could commit after a higher position was already read, and the pull-based projector would skip it for ever (ADR-012 calls this the ticket problem and lists per-member locks, no lock, serialisable isolation and a tolerant projector as alternatives with their costs). That is why the lock exists; it is not there for performance. Trap: assuming more threads or a bigger pool gives more throughput.

Evidence: `adapter.jdbc.JdbcEventStore`, `config.JdbcWiring`, [11-PERFORMANCE.md](11-PERFORMANCE.md) section 5.7, S08-10, ADR-012.

### Worked examples, advanced tier

All figures ILLUSTRATIVE (ASSUMPTION: defaults of section 1 and the stated pass and lock times); none measured.

**Example A1 - four simultaneous earners without `expectedVersion`.** Member `M1` at version 10; four clients send `earn 1` at the same instant (perfect lock-step is the worst case).

| Attempt round | Writers still trying | Winner | Losers (reload and retry) |
|---|---|---|---|
| 1 | 4 | one (version 11) | 3 |
| 2 | 3 | one (version 12) | 2 |
| 3 | 2 | one (version 13) | 1 |
| after round 3 | 1 | none: attempts exhausted | 409 `version_conflict` naming version 13 |

Result: three succeed (versions 11 to 13) and one gets 409 with the current version; the client may retry the same `commandId` safely. In real timing the rounds are not in lock-step, so fewer than this are lost. With `expectedVersion` the picture is simpler: one wins, three get an immediate 409. Take-away: the bound of three attempts is a deliberate limit, and a hot member (many writers on one wallet) is the workload where it shows.

**Example A2 - a corrupted snapshot, in numbers.** Member `M1` earns 100 five times: versions 1 to 5, balance 500, a snapshot `(5, 500)` is taken. The lab corrupts the snapshot to balance 9000.

| Step | What happens | Number |
|---|---|---|
| `GET /wallet` | the load takes the snapshot (version 5 within 1..5) and replays nothing | answers 9000, true value 500 |
| `GET /balance` | the projection is unaffected | answers 500, `stale` false |
| redeem 2000 | the state is 9000, the rule allows it, event version 6 is appended | accepted: 201 |
| true replay of the log | 500 minus 2000 | balance -1500: the invariant is broken in the log |
| `GET /lab/reconcile` | compares the snapshot at version 5 with the replay at version 5 | problem: snapshot balance 9000 differs from the replay balance 500 (reported before the redeem; after it the head moved and the replay balance shows -1500) |
| `POST /lab/snapshot/take` | full replay, replaces the snapshot | snapshot `(6, -1500)` (correct for the log) |
| repair of the business damage | an explicit compensating earn with a reason such as `CORRECTION` | a new event, never an edit |

Take-away: repairing the snapshot repairs the cache; the already-appended redeem is history, and history is repaired forward.

**Example A3 - the projector falls behind and recovers.** Ceiling about 833 events per second (100 per 120 ms). A burst writes 1,000 events per second for 60 seconds, then stops.

| Quantity | Value | How |
|---|---|---|
| backlog growth during the burst | about 167 events per second | 1,000 minus 833 |
| backlog after 60 seconds | about 10,000 events | 167 times 60 |
| `/balance` during the burst | `stale` true for most members; `lagEvents` rising | the read model is behind |
| drain after the burst | about 12 seconds | 10,000 divided by 833 |
| `/wallet` during all of this | correct, never stale | it replays the log |
| a command sent during the burst | unaffected | the append never waits for the read model |

Take-away: the write side stays correct and fast while the read side is late; the cost of CQRS is exactly this lag, and the remedy (raise batch, shorten the sleep, add alarms on `lagEvents`) is a measured decision.

## Part S - Senior architect defence questions

### Q-40 Defend event sourcing for a loyalty wallet to a sceptical CTO.

Analogy: the CTO asks why you want a ledger book instead of a whiteboard. You answer with what the whiteboard cannot do when the customer disputes last March.

Answer: start with the criterion, not the technology. A loyalty wallet is a ledger: points are earned and redeemed, corrections are new entries, disputes ask "what was the balance when" and "why did it change", and retries and races are daily facts. Event sourcing gives, by construction: an append-only history that IS the balance (no drift between a balance and a history table), idempotent commands (a retry cannot double-credit: S08-03), an explicit conflict model (a stale writer gets 409: S08-04), time travel for disputes, and read models that can be rebuilt after a bug (S08-07). Then state the costs honestly: more moving parts (a projector, snapshots, upcasters, reconcile), eventual consistency on `/balance` with a visible `stale` flag, permanent schema-evolution and erasure obligations, a heavier mental model for new engineers, and no demonstrated speed benefit. Name the cheaper alternative (option C of ADR-016: an append-only transaction table with a version column and a command-id table) and say when you would choose it: when you need idempotency and an audit trail but not multiple projections or replay into the domain. The decision is conditional on a named trigger and a passed checklist (ADR-016), not a default.

Follow-up and trap: "What would make you wrong?" If nobody ever asks about the past, if one read model suffices, if the team cannot own a projector, or if personal data in events cannot be handled (Q-37). Trap: overselling ("event sourcing scales better"); this lab claims nothing about scale.

Evidence: ADR-001, ADR-002, ADR-016, S08-03, S08-04, S08-07, S08-11, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md).

### Q-41 When should you NOT use event sourcing?

Analogy: you do not keep a ship's log for the coffee machine.

Answer: ADR-016 makes state-based storage the default (option B) and lists the triggers that justify event sourcing for one aggregate: reconstructing past states or explaining every change, many independent consumers of the same facts, a domain that is naturally a sequence of facts (a ledger), concurrent writers needing an explicit conflict model, and history as a product feature. Do NOT use it when none holds: profiles, settings and catalogues (current value is all that matters, edits are normal), data where erasure is routine and the events would carry personal data, simple CRUD admin screens, teams without the capacity to run a projector and a rebuild procedure, and systems where read-your-writes on every screen is a hard requirement (the read side is eventually consistent). Also separate three choices that are often fused: event sourcing, CQRS (option G: a separate read model without the log) and messaging. Often CQRS or an audit table is the part you need.

Follow-up and trap: "Isn't it a good fit for everything with history?" History alone is solved cheaply by an append-only table or a temporal table (options C to E); the log becomes the truth only when you want to replay it into the domain. Trap: choosing it for the CV.

Evidence: ADR-016, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), 17 section 8 item 1.

### Q-42 A colleague says CRUD plus an audit table is enough.

Analogy: a shop with a till that shows today's total and a diary where the owner writes what he remembers. Fine until the diary and the till disagree and nobody knows which to believe.

Answer: partly right, and the honest answer says when. Where they differ: an audit table beside a mutable balance can disagree with it; the baseline shows this (`/lab/consistency` finds an edited row but cannot say which side is right), whereas in the event-sourced app the history is the truth and the balance is derived from it, so they cannot drift except through a projection bug that reconcile finds and rebuild heals. What the audit table does not give by itself: idempotency, a version check, and replay of past states in the domain. What it can give with little work: all three, if you add a command-id table with a unique key, a version column and a transaction table you sum (option C of ADR-016). So the answer is "yes if you do those three things, and then you have built a lightweight event log; choose full event sourcing only when you need upcasting of stored facts, several independent projections or replay of derived state".

Follow-up and trap: "Show me." Run S08-11 (the comparison table with numbers read from both apps) and the four `CrudFlawTest` cases for idempotency, version, history and time travel. Trap: dismissing the colleague: a simple design that is operated well beats a clever one nobody can run.

Evidence: `CrudFlawTest`, S08-11, ADR-001, ADR-002, ADR-016.

### Q-43 How do you present results you have not measured?

Analogy: a weather forecast: say what you predict and how sure you are, and do not report it as yesterday's weather.

Answer: label every number: PREDICTED (derived from the design or the code), ILLUSTRATIVE (a worked example), ESTIMATE (arithmetic from stated assumptions), ASSUMPTION (an input you chose), UNVERIFIED (depends on a version or behaviour nobody has confirmed). State the assumptions next to the number, show the arithmetic (as in the drain and lock examples), and list in [17-VERIFICATION.md](17-VERIFICATION.md) the checks that turn predictions into facts and who runs them. Separate "the design promises" from "this implementation does". Where the evidence is a test, say it has not run. When asked "so is it fast?", answer "I do not know yet; here is the plan and here is what I expect, and here is what would change my mind". Never put a prediction in a table that looks like results; the benchmark tables of [11-PERFORMANCE.md](11-PERFORMANCE.md) are blank on purpose.

Follow-up and trap: "Isn't that evasive?" It is precise: a labelled estimate with its assumptions is more useful than a confident number nobody can reproduce. Trap: a screenshot of one run presented as the performance.

Evidence: [17-VERIFICATION.md](17-VERIFICATION.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), the status line at the top of every document of week 08.

### Q-44 A member's `/balance` is wrong in production: find the cause.

Analogy: a doctor works down a list from the most common and cheapest cause to the rare one before ordering the big scan.

Answer: work from the cheapest observation. (1) Read the `/balance` body: if `stale` is true (`asOfVersion` below `headVersion`) the read model is late, not wrong: check the projector (is the worker alive, lagging, paused, failing; the status shows lag in events and counters) and wait or fix throughput (S08-05). (2) If `stale` is false and the number is wrong, compare with `GET /wallet` (a strong read). If `/wallet` is right, the read model is wrong: reconcile, then rebuild (S08-07). (3) If `/wallet` is also wrong, compare with the full replay: reconcile reports a snapshot whose balance differs from the replay (S08-08); delete or retake the snapshot. (4) If the replay itself disagrees with what the business expects, the log holds a wrong fact: find the event (by member, version, command id), understand why it was accepted (a client bug, a corrupted snapshot at the time, a legacy event upcast to reason `LEGACY` S08-09) and correct forward with a compensating event; never edit. (5) Only then look at the unusual: a duplicate delivery counter, held events that never drained, a restart that lost the held set. Record the cause in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) style: symptom, evidence, cause, fix, prevention.

Follow-up and trap: "In production the lab endpoints are off: what do you use?" That is the point to raise: the lab status, reconcile and rebuild exist only with the lab flag, behind a loopback-only guard; a real service would expose the same operations on an authenticated operations interface with alarms on lag (17 section 8 item 20 and [12-SECURITY.md](12-SECURITY.md)). Trap: restarting the application first: it hides evidence and the held events.

Evidence: S08-05, S08-07, S08-08, S08-09, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), `ReconciliationService`.

### Q-45 Could Kafka be the event store instead of PostgreSQL?

Analogy: a conveyor belt is excellent at moving boxes in order, but it is not a filing cabinet where you ask "is slip number 7 already filed, and is the folder still at page 12?".

Answer: this is design reasoning, not a measurement. The event store here needs three things at once: an atomic "append at version N + 1 only if the stream is at N" (the conflict model), a lookup of (member, command id) for idempotency, and reads of one stream by version for the decision. A PostgreSQL table with unique constraints gives all three in one transaction. A distributed log is excellent for ordered delivery and fan-out to many consumers, but a conditional append per stream, a lookup by command id and a per-member read of the current state are not what it is built for, so you would add a separate store for those, and then two stores must agree. The common production pattern is the opposite split: the database is the system of record, and a transactional outbox publishes events to the broker for other services (Week 10 outbox, Week 11 brokers). Products purpose-built for event sourcing exist (option F of ADR-016) and give the append semantics natively; choosing one is a build-versus-buy decision, outside this lab. Verify the specific product behaviour you rely on (UNVERIFIED here).

Follow-up and trap: "Then why use a broker at all?" For fan-out, decoupling and buffering of consumers; the lab's projector is pull-based and in-process, and ADR-006 explains what would change when events leave the process. Trap: "Kafka is an event store" said without naming the append condition.

Evidence: ADR-011, ADR-012, ADR-016, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md).

### Worked examples, senior tier

**Example S1 - a weighted decision, with the weights stated (ILLUSTRATIVE).** The criteria and the weights are an ASSUMPTION of one imaginary team; change them and the answer changes, which is the point of showing them. Scores are 1 (poor) to 5 (strong) and are opinions, not measurements.

| Criterion | Weight | CRUD only | CRUD plus append-only table (option C) | Event sourcing with a projector |
|---|---|---|---|---|
| correctness under retry and race | 5 | 1 | 4 | 5 |
| answers about the past | 4 | 1 | 4 | 5 |
| several independent read models | 2 | 1 | 2 | 5 |
| simplicity to run and explain | 4 | 5 | 4 | 2 |
| read-your-writes everywhere | 3 | 5 | 5 | 3 |
| weighted total (weight times score, summed) | 18 | 5*1+4*1+2*1+4*5+3*5 = 46 | 5*4+4*4+2*2+4*4+3*5 = 71 | 5*5+4*5+2*5+4*2+3*3 = 72 |

Reading: with these weights option C and event sourcing are within one point (71 against 72), which says the decision hangs on the weights, not on the arithmetic; if "several independent read models" drops to weight 0 option C wins (67 against 62). The trigger list of ADR-016 does the same job without invented scores. Take-away: show the weights, show how the answer moves, never present the total as a measurement.

**Example S2 - the trigger checklist applied to three aggregates (ILLUSTRATIVE).** Using the triggers of ADR-016 (a past-state or explanation need, many consumers, a ledger of facts, concurrent writers needing a conflict model, history as a feature).

| Aggregate | Triggers that apply | Decision under ADR-016 |
|---|---|---|
| member wallet (points ledger) | past states and disputes (yes), a ledger of facts (yes), concurrent writers (yes, one member from several devices), several read models (possible) | event-source it, after the checklist (idempotency, schema evolution, erasure, rebuild, ownership) is satisfied; or option C if only the first two matter |
| member profile (name, address, preferences) | none; the current value is what matters and personal data must be erasable | state-based store; an audit trigger if a change history is needed (option D) |
| reward catalogue (names, prices) | none that outweigh the cost; edits are replacements | state-based store; optionally temporal tables (option E) if "price as of" is needed |

Take-away: the answer is per aggregate, not per system; one application can mix styles, at the price of a second style to maintain.

## Common mistakes in interviews

1. Calling the audit log "event sourcing": an audit table beside an editable balance can drift (Q-01, Q-42).
2. Saying the read model is updated in the same transaction as the append; it is not, and `/balance` can be stale (Q-05, Q-08).
3. Treating 409 as a server error instead of the conflict model working (Q-07, Q-29).
4. Putting the version check before the idempotency check (Q-16).
5. Reading "three attempts" as three retries, or forgetting that an explicit `expectedVersion` disables the retry (Q-15).
6. Claiming snapshots are validated on load, or making them the truth (Q-09, Q-31).
7. Rewriting old events instead of upcasting on read (Q-24, Q-35).
8. Promising to delete events for erasure without naming crypto-shredding or the cost of rewriting (Q-37).
9. Quoting throughput or latency numbers without labels and assumptions (Q-13, Q-38, Q-43).
10. Saying event sourcing is better; it is better at some criteria and worse at others, and ADR-016 makes state-based storage the default (Q-40, Q-41).
11. Believing the lab guard is authentication (Q-12, Q-27).
12. Forgetting what the baseline does well: simplicity and immediate consistency (Q-11, Q-36).

## Self-test

Answer aloud without looking, then check the question named in brackets.

1. State the five steps of an earn command in order and name which one is the commit point. [Q-14, Q-33]
2. What does the same `commandId` with the same points return, and with other points? [Q-06, Q-16]
3. A client sends `expectedVersion` 4 and the stream is at 6. What happens, and what if it sends no `expectedVersion` and loses a race? [Q-07, Q-15]
4. Compute the drain time of a 5,000-event backlog at the default settings, and state the assumption you used. [Q-32, Example I3]
5. What does `stale` compare, and why is the projection read before the head? [Q-05, Q-21]
6. Which operation detects a wrong read model, which heals it, and which repairs a wrong snapshot? [Q-23, Q-31]
7. What do `DUPLICATE_IGNORED` and `HELD_OUT_OF_ORDER` mean, and what happens to a held event on restart? [Q-20, Q-34]
8. Why does the PostgreSQL adapter use both unique constraints and an advisory lock? [Q-18, Q-39]
9. How would you add a third schema version without touching stored rows? [Q-24, Q-35]
10. Name two triggers for event sourcing and one case where you would choose option C of ADR-016 instead. [Q-40, Q-41, Example S2]
11. In what order does the lab guard answer 404, 403 and 400, and why is it not authentication? [Q-12, Q-27]
12. A balance is wrong: list the diagnosis steps in order. [Q-44]

If you can do items 1 to 6 without notes you can explain the mechanism; items 7 to 10 show you can analyse it; items 11 and 12 show you can run and defend it. Every figure in this document is a PREDICTION until [17-VERIFICATION.md](17-VERIFICATION.md) has been worked through on the Mac.
