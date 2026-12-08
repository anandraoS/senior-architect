# 05 - Study Notes (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started, tested or measured. Every number is labelled PREDICTED (derived from stated assumptions or from reading the code), ILLUSTRATIVE
(a worked example), ASSUMPTION, ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document and the measurement tables are BLANK. Wherever a sentence depends on Spring Boot 4.0.0 / Spring 7 / Tomcat 11 /
Jackson 3, the `build-helper-maven-plugin`, the PostgreSQL JDBC driver, Docker, Maven resolution or macOS tools it is marked "verify on the Mac" and points at a check id (C-01 .. C-20, defined in
[17-VERIFICATION.md](17-VERIFICATION.md)). Tests named here are PREDICTED to pass; none was executed. No sentence says that event sourcing is better, faster or simpler without a stated criterion, and none claims a throughput
or latency difference between the event-sourced app and the CRUD baseline: the event-sourced app does more work per command (an event append plus an asynchronous projection), a PREDICTED direction with a blank table in
[11-PERFORMANCE.md](11-PERFORMANCE.md). Known defects are cited as "17 section 8 item N" ([17-VERIFICATION.md](17-VERIFICATION.md)).

These notes are for revision. They do not repeat the diagrams of [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory and worked examples of [04-CONCEPTS.md](04-CONCEPTS.md) or the file-by-file tour of
[06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give compact mental models with kid-friendly analogies, cheat sheets, decision tables, formulas you can recompute by hand, worked examples at three difficulty tiers
(beginner, intermediate, advanced; three of each, with numbers different from those of 04), a review checklist, anti-patterns, a failure-mode cheat sheet, common mistakes, one-page summaries, a revision summary and a glossary.
Pattern catalogues live in [ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md); technology choices in [TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md); the ADR index is
[adr/README.md](adr/README.md).

Contents: 1 Mental models, 2 Cheat sheets, 3 Decision tables, 4 Formulas and invariants, 5 Worked examples (5.1 beginner, 5.2 intermediate, 5.3 advanced), 6 Architecture review checklist, 7 Anti-patterns,
8 Failure-mode cheat sheet, 9 Common mistakes, 10 One-page summaries, 11 What this week does not teach, 12 Revision summary, 13 Glossary.

Fixed facts used everywhere (read from the code and the brief): two independent Spring Boot applications on 127.0.0.1, ports 20801 event-sourced and 20802 CRUD baseline, plus PostgreSQL 16 on 20805 (Compose project
`coinledger-w08`, container `coinledger-w08-db`, database `coinledger`, roles `coinledger_admin` for init only and `coinledger_app`, one schema `coinledger`) used only by the event-sourced app in storage mode `jdbc`; fixture member `M1`
earns 100 (`c-0001`) giving `EV-000001` at version 1 and redeems 30 (`c-0002`) giving `EV-000002` at version 2, balance 70, and the read model catches up to balance 70 `asOfVersion` 2; points are integers 1..1000000; member ids
`^M[0-9]{1,6}$`; command ids `^[A-Za-z0-9_-]{1,64}$`; reasons `^[A-Za-z0-9 _.-]{1,40}$` (default `UNSPECIFIED`). The database password is generated per run into `.run/db-password` and travels only as the environment variable
`CL_DB_PASSWORD`; this document never contains a password value. Everything is fictional.

---

## 1. Mental models

### 1.1 The notebook you never erase

A stored balance is a sticky note that you scratch out and rewrite. The event log is a notebook with only new lines: "+100", "-30". The balance is what you get by adding the lines. You can answer any past question; nobody can quietly
change Monday's line. (04 section 1.1.)

### 1.2 The page numbers never skip

Each member has a page; lines on it are numbered 1, 2, 3 (the aggregate version, per member, contiguous). The line numbers on the whole book (the global position) are a different counter that gives the event id `EV-%06d`.
Version protects the page; position drives the helper that copies to the notice board.

### 1.3 A request is not a fact

"Spend 30 stars" is a command and may be refused (422, 404, 409). "Spent 30 stars" is an event and cannot be un-written. Replaying never re-checks the rules; deciding does, once, before the line is written.

### 1.4 The counter and the notice board

Ask at the counter (`/wallet`) and you get the true answer now. Look at the board (`/balance`, `/history`) and you get the answer as of the last copy, and the board says how old it is (`asOfVersion`, `headVersion`, `stale`).

### 1.5 The cloakroom ticket

The command id is the ticket. Same ticket, same coat: a replay (200, `Idempotent-Replay: true`, original body). Same ticket, different coat: a conflict (409 `command_conflict`). The ticket is per member.

### 1.6 The helper with a bookmark

The projector pulls "everything after my bookmark", copies, moves the bookmark. If it sleeps the board gets old but nothing is lost. The bookmark may lag the board (a repeat is ignored) but must never run ahead of it.

### 1.7 The pocket for lines that arrive too early

Version 5 arrives before 4: pocket it (held, in memory), copy 4, then take 5 out of the pocket. A repeat of a line already copied is ignored and counted.

### 1.8 The sticky note that says "after line 5 the total was 50"

A snapshot is a shortcut, not the notebook. Lose it: nothing changes. Get it wrong: answers built on it are wrong until a full replay catches it.

### 1.9 The reader who translates old handwriting

Old lines are never rewritten; the reader (upcaster) translates v1 into the current v2 shape while reading. A line the reader does not understand is refused, never guessed.

### 1.10 The finger on the line

Time travel is putting your finger on line N and adding from the top to there (`?asOfVersion=N`). No extra storage.

### 1.11 The auditor and the wipe-and-copy

Reconciliation compares the board and the sticky note with a full re-addition of the notebook. A rebuild wipes the board and copies the notebook again. The auditor says "behind" without alarm and "wrong" with one.

### 1.12 The standard socket

`EventStore` is a socket on the side of the notebook; memory and PostgreSQL are two plugs. The teacher (application) writes to the socket and does not care which plug is in.

### 1.13 The lab is a magnifying glass, not a race

The two apps answer the same contract on the happy path, so the lab compares structure and failure behaviour (duplicate earns twice versus a replay; a stale writer accepted versus a 409). It claims no speed difference. Every number that
would need a stopwatch is BLANK.

---

## 2. Cheat sheets

### 2.1 HTTP contract in one table (event-sourced 20801 and CRUD baseline 20802; base path `/api/v1`)

| Method and path | Success | Failures |
|---|---|---|
| `POST /members/{id}/earn`, `POST /members/{id}/redeem` body `{"commandId","points",["reason"],["expectedVersion"]}` | 201 `{"memberId","eventId","version","type","points","balance"}` (`type` `PointsEarned` or `PointsRedeemed`, `balance` AFTER the event); event-sourced replay: 200 same body plus header `Idempotent-Replay: true` | 415 `unsupported_media_type`; 400 `invalid_request`; 422 `invalid_points`; 404 `member_not_found` (redeem); 409 `command_conflict`; 409 `version_conflict`; 422 `insufficient_points` |
| `GET /members` | 200 `{"members":["M1",...]}` sorted by numeric id | |
| `GET /members/{id}/wallet` | 200 `{"memberId","balance","version"}` strongly consistent | 404 `member_not_found` (also for a malformed id) |
| `GET /members/{id}/wallet?asOfVersion=N` | event-sourced: 200 same shape as of version N (0 gives balance 0, version 0); baseline: 501 `not_supported` | 400 `invalid_request` (not 1..18 digits); 404 `version_not_found` (N above head); 404 `member_not_found` |
| `GET /members/{id}/balance` | 200 `{"memberId","balance","asOfVersion","headVersion","stale"}` from the read model; baseline: `stale` always false | 404 `member_not_found` |
| `GET /members/{id}/history` | 200 `{"memberId","asOfVersion","headVersion","stale","entries":[{"version","eventId","type","points","reason","recordedAt","balanceAfter"}]}` | 404 `member_not_found` |
| `GET /actuator/health` | 200 `{"status":"UP"}` | |

Order of checks of a command: media type (415), JSON shape and patterns (400), points range (422), unknown member on redeem (404), replay by (member, commandId) (200, or 409 `command_conflict`), `expectedVersion` (409 `version_conflict`),
domain rule (422 `insufficient_points`). Retry without `expectedVersion`: up to 3 attempts IN TOTAL, none with it. Error body for EVERY failure: `{"status":422,"error":"insufficient_points","message":"..."}` (exactly these three fields, in this
order; the contract compares status and `error` only). Unknown path 404 `not_found`; wrong method 405 `method_not_allowed`; any unexpected exception 500 `internal_error`. JSON is read strictly and a request body is capped at 16 KiB.
Property order of every body is the declaration order, not alphabetical (Jackson 3 behaviour: verify on the Mac, check C-05). The CRUD baseline ignores `commandId` and `expectedVersion` after validating them, and sends `TX-000001` style ids in the `eventId` field.

### 2.2 Lab endpoints (flag `coinledger.lab.enabled`, header `X-CoinLedger-Lab: 1` on every POST, `Host` `127.0.0.1:<port>` or `localhost:<port>`)

| Endpoint | Answer | Notes |
|---|---|---|
| `POST /lab/reset` | 200 `{"status":"reset"}` | clears events (position restarts at 1), snapshots, read model, checkpoint, held events, counters, the paused flag; one projector critical section, does not block concurrent commands (item 21) |
| `GET /lab/info` | 200 `{"application","storage","projectionMode","projectionPaused","snapshotEvery","schemaVersion","labEnabled"}` | `schemaVersion` 2 |
| `GET /lab/events[?member=M1]` | 200 `{"events":[{"position","eventId","memberId","version","type","schemaVersion","commandId","recordedAt","payload":{raw}}]}` | oldest first, at most the last 1000; legacy rows keep schema 1 and old field names |
| `POST /lab/append-legacy?member=M1&type=PointsEarned\|PointsRedeemed&amount=N` | 201 `{"eventId","version","schemaVersion":1}` | 422 `invalid_points`, 422 `insufficient_points`, 400 `invalid_request`; command id `legacy-<head+1>` (item 24) |
| `POST /lab/projection/pause`, `.../resume` | 200 `{"paused":true\|false}` | pause waits (bounded 2 s) for a running pass |
| `POST /lab/projection/step?max=N` | 200 `{"applied","heldOutOfOrder","duplicatesIgnored","checkpoint","headPosition"}` | N 1..1000, default 1000; works in every mode and while paused; numbers of THIS pass |
| `GET /lab/projection/status` | 200 `{"mode","paused","checkpoint","headPosition","lagEvents","applied","duplicatesIgnored","outOfOrderHeld","heldNow","rebuilds"}` | cumulative since the last reset; `rebuild` increments `applied` (item 20) |
| `POST /lab/projection/inject?eventId=EV-000003` | 200 `{"eventId","outcome"}` outcome `APPLIED`, `DUPLICATE_IGNORED` or `HELD_OUT_OF_ORDER` | 404 `event_not_found`; does NOT move the checkpoint |
| `POST /lab/projection/rebuild` | 200 `{"replayed":N,"members":M}` | holds the projector lock for the whole replay |
| `POST /lab/projection/corrupt?member=M1&balance=999` | 200 `{"memberId","balance"}` | 404 `member_not_found` without a wallet row |
| `GET /lab/snapshot?member=M1`; `POST /lab/snapshot/take`, `/corrupt`, `/delete?member=M1\|all` | snapshot `{"memberId","version","balance"}`; delete `{"deleted":n}` | 404 `snapshot_not_found`, `member_not_found` |
| `GET /lab/reconcile` | 200 `{"consistent","members":[{"memberId","headVersion","replayBalance","projectionVersion","projectionBalance","lagging","snapshotVersion","snapshotBalance","ok","problems"}]}` | replays every stream in full (item 13) |

Guard order: flag off answers 404 `not_found` for every method on `/lab/**` BEFORE the guard; then a wrong `Host` is 403 `forbidden_host`; then a POST without the header is 400 `lab_header_required`. The controller class exists only when the flag
property is exactly the string `true` (item 26). CRUD baseline lab: `reset`, `info`, `edit-transaction?member=M1&version=1&points=500`, `consistency`; every other `/lab/**` path is 404 `not_found`.

### 2.3 Properties and defaults (event-sourced app; `config.CoinLedgerProperties`, checked by `config.StartupChecks`)

| Property | Default | Allowed | Refused startup names |
|---|---|---|---|
| `coinledger.storage` | `memory` | `memory`, `jdbc` | the property (never its value) |
| `coinledger.projection.mode` | `auto` | `auto`, `manual` (no worker thread) | the property |
| `coinledger.projection.poll-ms` | 100 | 10..5000 | the property |
| `coinledger.projection.batch` | 100 | 1..1000 | the property |
| `coinledger.snapshot.every` | 5 | 0..1000 (0 = off) | the property |
| `coinledger.lab.enabled` | false | `true` / `false` | |
| `server.address` | `127.0.0.1` | only `127.0.0.1` | the property |
| `coinledger.db.url` / `.user` / `.password` | `jdbc:postgresql://127.0.0.1:20805/coinledger?currentSchema=coinledger` / `coinledger_app` / from the environment variable `CL_DB_PASSWORD` only | loopback URL, no user info, port 1..65535; a non-empty `CL_DB_PASSWORD` in jdbc mode | the variable or the property by NAME |

`StartupChecks` is a `BeanFactoryPostProcessor` in the event-sourced app (an `InitializingBean` in the CRUD app): it refuses bad configuration before any other bean exists. Full detail: [07-CONFIGURATION.md](07-CONFIGURATION.md).

### 2.4 Who may import whom (layer rule, `DependencyRulePlainTest`, 15 declared tests)

| Layer (package under `com.senior.coinledger`) | May import | Never |
|---|---|---|
| `domain` | the JDK only | Spring, Jackson, jdbc, any other layer |
| `application` (and `application.port`) | `domain`, the JDK; Jackson only in `EventSerde` | Spring, jdbc, web, config, adapters |
| `adapter.memory` | ports, `domain`, the JDK | Spring, web, config |
| `adapter.jdbc` | ports, `domain`, the JDK, Spring `jdbc`, `transaction`, `dao`, `core.io`; `javax.sql`; only `JdbcSchema` also `InitializingBean` | web, config |
| `web`, `config` | everything | (no class outside `config` references an adapter class) |

### 2.5 The outcome vocabulary

| Where | Values | Meaning |
|---|---|---|
| `AppendOutcome` (store port) | `Appended(event)`, `Duplicate(existing)`, `Conflict(actualVersion)` | duplicate is answered BEFORE conflict, in both adapters |
| `DeliveryOutcome` (projector) | `APPLIED`, `DUPLICATE_IGNORED`, `HELD_OUT_OF_ORDER` | decided per member and version against `readModel.lastVersion(member)` |
| `CommandResult` | `replay` flag, event, `balanceAfter` | replay answers the balance AT the original version |
| Reconcile member | `lagging`, `ok`, `problems` | lagging is NOT a problem |
| HTTP | 201 new, 200 replay | replay header `Idempotent-Replay: true` |

### 2.6 Where each pattern lives (the classes are real; check C-20)

| Pattern | Class (package `com.senior.coinledger...`) |
|---|---|
| Event, sealed hierarchy | `domain.WalletEvent`, `PointsEarned`, `PointsRedeemed` |
| Aggregate state and fold | `domain.WalletState` (`apply`, `rehydrate`) |
| Decision rules | `domain.WalletRules` |
| Command handler with optimistic concurrency | `application.WalletCommandHandler` |
| Strong query, time travel, snapshot choice | `application.WalletQueryService` |
| Snapshot policy | `application.SnapshotService` |
| Serde and upcasting | `application.EventSerde` |
| Projector, held events, rebuild | `application.ProjectionService`; loop: `ProjectionWorker` |
| Reconciliation | `application.ReconciliationService` |
| Ports | `application.port.EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore` |
| Adapters | `adapter.memory.InMemory*`, `adapter.jdbc.Jdbc*` |
| Lab guard | `web.LabGuard` (plain logic), `web.LabGuardFilter` |
| Baseline flaws | `crud.LedgerService`, `crud.MemberAccount`, `crud.TransactionRecord` |

### 2.7 Test inventory (own declared `@Test` methods, to be RECOUNTED by [10-TESTING.md](10-TESTING.md); PREDICTED to pass, none executed)

| Group | Classes (count) | Total |
|---|---|---|
| eventsourced domain | `WalletStatePlainTest` 11, `WalletRulesPlainTest` 16 | 27 |
| eventsourced application | `EventSerdePlainTest` 25, `WalletCommandHandlerPlainTest` 31, `WalletQueryServicePlainTest` 21, `SnapshotServicePlainTest` 14, `ProjectionServicePlainTest` 23, `ProjectionWorkerPlainTest` 13, `ReconciliationServicePlainTest` 15 | 142 |
| eventsourced adapters, memory | `InMemoryEventStorePlainTest` 10, `InMemoryReadModelStorePlainTest` 7, `InMemoryStoresMiscPlainTest` 5 | 22 |
| eventsourced adapters, jdbc (PostgreSQL-gated) | `JdbcEventStoreAdapterTest` 11, `JdbcReadModelStoreAdapterTest` 7, `JdbcSnapshotAndCheckpointAdapterTest` 7 | 25 |
| eventsourced web, config, architecture | web 26 (`ApiJsonPlainTest` 13, `LabGuardPlainTest` 7, `ApiExceptionHandlerPlainTest` 6), config 11, architecture 15 | 52 |
| eventsourced Spring tests | `EventSourcedBehaviourTest` 36, `EventSourcedLabOffTest` 5, `EventSourcedJdbcBehaviourTest` 5 (gated) | 46 |
| crud | `LedgerServicePlainTest` 16, `StartupChecksPlainTest` 2, `LabGuardPlainTest` 7, `ApiJsonPlainTest` 9, `CrudFlawTest` 10, `CrudLabOffTest` 4 | 48 |
| shared suites (contract folder) | `LedgerContract` 43 (both apps), `EventSourcingContract` 32 (event-sourced only) | 75 declared once |

Eventsourced own 314, crud own 48; including the suites that run: eventsourced 389, crud 91; 437 distinct declared. 30 tests are PostgreSQL-gated (25 adapter tests plus 5 `EventSourcedJdbcBehaviourTest`) and are skipped without `CL_DB_PASSWORD` and an
open 127.0.0.1:20805. Scenario assertion counts (688 in total, from the headers; recount): S08-01 38, S08-02 284, S08-03 26, S08-04 22, S08-05 43, S08-06 31, S08-07 31, S08-08 37, S08-09 30, S08-10 51 (needs PostgreSQL, exit 2 without it), S08-11 23, S08-12 72.

---

## 3. Decision tables

### 3.1 Which read do I use?

| I need | Use | Why | Cost |
|---|---|---|---|
| to see my own write right now | the balance in the command answer, or `GET /wallet` | the command answer is the balance AFTER the event; `/wallet` replays (snapshot plus tail) and never touches the read model | `/wallet` replays on every call (PREDICTED more work than a table read; BLANK in [11-PERFORMANCE.md](11-PERFORMANCE.md)) |
| a screen that tolerates "a moment ago" | `GET /balance` | cheap row read; says how old it is with `stale` | may be stale by up to poll interval plus processing time (PREDICTED, ASSUMPTION) |
| the list of movements for support | `GET /history` | read model rows with `balanceAfter` and `reason` | same staleness as `/balance` |
| a past balance | `GET /wallet?asOfVersion=N` | replay of the first N events | 501 on the CRUD baseline; O(N) without a usable snapshot |
| the raw truth, for an operator | `GET /lab/events[?member=]` (lab only) | raw payload and schema version | lab only, last 1000 |

### 3.2 expectedVersion or not?

| Client situation | Send `expectedVersion`? | On 409 `version_conflict` the client | On a timeout the client |
|---|---|---|---|
| User edits something shown from a read (read-modify-write) | yes, the `version` it read from `/wallet` | re-reads `/wallet`, shows the user, sends a NEW command with a NEW `commandId` | resends the SAME command id and the SAME `expectedVersion` |
| Fire-and-forget producer (a till earning points) | no, `commandId` only | may retry later with a NEW command id if the business still wants it (the server already retried 3 attempts in total) | resends the SAME command id: a replay or the first success |
| Batch job that must not interleave with other writers | yes | stops and alerts | same command id |

A replay (200 with `Idempotent-Replay: true`) is a success to the client. 409 `command_conflict` means the client reused an id for a different command: a client bug, never retried.

### 3.3 Which lab tool for which symptom

| Symptom | First look | Tool | Expected cure |
|---|---|---|---|
| `/balance` shows an old number | `GET /lab/projection/status`: `paused`, `mode`, `lagEvents` | `POST /lab/projection/resume` or `step` | `stale` false after catch-up |
| `/balance` shows a wrong number and is not stale | `GET /lab/reconcile`: `ok` false, `problems` | `POST /lab/projection/rebuild` | `consistent` true |
| `/wallet` wrong after a lab snapshot corruption | `GET /lab/reconcile`: snapshot problem | `POST /lab/snapshot/delete?member=all` (or `take`) | replay answer |
| a duplicate delivery or gap to be understood | `POST /lab/projection/inject?eventId=...` | read `outcome` and `status` counters | n/a (diagnostic) |
| an old schema row | `GET /lab/events?member=M1`: `schemaVersion` 1 | none needed: reads upcast | `/history` shows `LEGACY` |
| the baseline drifted | `GET /lab/consistency` on 20802 | nothing repairs it | a guess (flaw 3) |

### 3.4 Memory or PostgreSQL storage

| | `memory` (default) | `jdbc` |
|---|---|---|
| State survives a restart | no | yes (events, read model, checkpoint) |
| Append guard | one lock around check-then-append | one transaction with `pg_advisory_xact_lock(8008)` plus unique constraints |
| Needs | Java 21 | Docker, `bash scripts/db-up.sh`, `CL_DB_PASSWORD` for the app JVM only |
| Evidence status | plain tests PREDICTED to pass | PostgreSQL-gated tests and S08-10 UNVERIFIED (items 9, 22) |

### 3.5 Projection mode and snapshot interval

| Choice | Value | Use it when |
|---|---|---|
| `coinledger.projection.mode` | `auto` (worker thread, poll default 100 ms) | normal running; the contract suites poll with a bound |
| | `manual` (no thread; `POST /lab/projection/step`) | a deterministic lesson of lag and catch-up (S08-05 part B) |
| `coinledger.snapshot.every` | 0 | prove that snapshots change no answer; compare timing yourself |
| | 5 (default) | exhibition: a snapshot appears after five events (S08-08) |
| | larger | a real value is an ASSUMPTION until you measure replay cost for your stream length |

---

## 4. Formulas and invariants

All recomputable by hand; every number in the table is ILLUSTRATIVE.

| # | Formula or invariant | Worked value |
|---|---|---|
| F1 | `state(N) = fold(apply, empty, first N events)`; `balance(N) = sum of signed points` (earned plus, redeemed minus) | story: 100 then 100 - 30 = 70 at N = 2; at N = 1 balance 100; at N = 0 balance 0 |
| F2 | event id = `EV-` + position padded to 6 digits; positions start at 1 and (memory) have no gaps; a jdbc rollback can leave a gap; versions per member start at 1 and never have a gap | position 7 gives `EV-000007` |
| F3 | `stale = (asOfVersion < headVersion)` (per member, in versions) | asOf 1, head 2 gives true |
| F4 | `lagEvents = max(0, headPosition - checkpoint)` (global, in positions) | head 11, checkpoint 8 gives 3 |
| F5 | snapshot saved after a command iff `every > 0` and `version > 0` and `version mod every = 0` | every 5: at versions 5, 10, 15 |
| F6 | with a usable snapshot at version s and head h: events loaded for `currentState` = `h - s`; usable iff `1 <= s <= limit` where `limit` is h (current) or `min(h, requested)` (as-of) | s 5, h 7 gives 2 events |
| F7 | attempts per command without `expectedVersion` <= 3 (the first try plus two retries); with it, 1 | `MAX_ATTEMPTS = 3` |
| F8 | most successful parallel redeems of p from balance B (no earns meanwhile) = `floor(B / p)`; final balance = `B - p*k` for k successes, and `B - p*k >= 0` | B 100, p 30: at most 3, final 10 |
| F9 | a replay returns the balance AT the original version: `stateAsOf(member, originalVersion).balance`, not today's | `c-0001` replayed after `c-0002` answers balance 100 |
| F10 | history identity: for the wallet at version v, the signed sum of the history rows with version <= v equals the wallet balance (checked by reconcile) | rows +100, -30 sum to 70 |
| F11 | projector rule per (member, version): `v <= last` duplicate; `v = last + 1` apply (then drain held); else hold | last 3: v 3 duplicate, v 4 apply, v 6 hold |
| F12 | poll bound of the contract suites: at most `5000 ms / 25 ms = 200` polls of `/balance` | |
| F13 | PREDICTED read-model freshness bound under auto mode: about `poll-ms` plus the time to project the pending batch (ASSUMPTION; default 100 ms; no measurement exists) | BLANK until measured |
| F14 | reconcile cost = sum over members of stream length (full replay); rebuild cost = number of events, holding the projector lock | O(total events) (items 12, 13) |
| F15 | `applied` after a rebuild of N events = `applied` before + N (the counter is not a count of distinct events, item 20) | 3 before + 3 = 6 |

Invariants the code is built to keep: the balance is never below 0 (decided against fresh state, re-decided on every retry); versions of one member are contiguous; the event rows are never updated by the application; (member, commandId) is unique;
(member, version) is unique; the read model never holds two rows for the same (member, version); the checkpoint never runs ahead of the read model; a snapshot never makes the log wrong (it can only make an answer wrong, which reconcile detects).

---

## 5. Worked examples (ILLUSTRATIVE; numbers differ from 04-CONCEPTS)

### 5.1 Beginner

**N1. Ids and versions with two members interleaved.** After the story (positions 1 and 2 belong to `M1`), these commands arrive in this order on a fresh store. Fill the table, then check.

| Order | Member, command | Position, event id | Version | Balance after |
|---|---|---|---|---|
| 1 | M1 earn 100 (`c-0001`) | 1, `EV-000001` | 1 | 100 |
| 2 | M1 redeem 30 (`c-0002`) | 2, `EV-000002` | 2 | 70 |
| 3 | M2 earn 40 (`d-1`) | 3, `EV-000003` | 1 | 40 |
| 4 | M2 earn 60 (`d-2`) | 4, `EV-000004` | 2 | 100 |
| 5 | M2 redeem 25 (`d-3`) | 5, `EV-000005` | 3 | 75 |
| 6 | M1 earn 5 (`c-0003`) | 6, `EV-000006` | 3 | 75 |

Check: M1's versions are 1, 2, 3 and M2's are 1, 2, 3 (per member, contiguous) while the ids climb 1 to 6 (global). Both members end at balance 75 by coincidence; `/members` answers `{"members":["M1","M2"]}`.

**N2. Status and error code of nine requests, in the order of the checks.** Fresh store, member `M5` has no events. Predict before reading the right column.

| # | Request | Answer |
|---|---|---|
| 1 | `POST /api/v1/members/M5/earn` with `Content-Type: text/plain` | 415 `unsupported_media_type` |
| 2 | earn body `{"commandId":"x1","points":10,"extra":1}` | 400 `invalid_request` (unknown property) |
| 3 | earn `{"commandId":"x1","points":0}` | 422 `invalid_points` |
| 4 | redeem `{"commandId":"x2","points":5}` | 404 `member_not_found` (no events) |
| 5 | earn `{"commandId":"x3","points":10}` | 201, version 1, balance 10 |
| 6 | redeem `{"commandId":"x4","points":11}` | 422 `insufficient_points` |
| 7 | `GET /api/v1/members/M9/wallet` | 404 `member_not_found` |
| 8 | `GET /api/v1/members/M5/wallet?asOfVersion=9` | 404 `version_not_found` (head is 1) |
| 9 | `DELETE /api/v1/members/M5/earn` | 405 `method_not_allowed` |

Every body has exactly the fields `status`, `error`, `message`. PREDICTED; the contract suite checks the table (verify on the Mac, check C-05).

**N3. Read the status numbers.** For each line say whether `/balance` is stale and how big the lag is.

| `checkpoint` | `headPosition` | `lagEvents` | M1 `asOfVersion` | M1 `headVersion` | M1 `stale` |
|---|---|---|---|---|---|
| 8 | 11 | 3 | 2 | 4 | true |
| 11 | 11 | 0 | 4 | 4 | false |
| 0 | 3 | 3 | 0 (nothing projected) | 3 | true, balance 0 |

Units differ: lag is in global positions, staleness in per-member versions. A projector at checkpoint 8 can be fully caught up for M1 (its events are all at positions up to 8) while still behind for M2.

### 5.2 Intermediate

**N4. Replay, conflict or version conflict?** State: `M1` at version 2, balance 70, from the story (`c-0001` earn 100, `c-0002` redeem 30). Judge each command in the order of the checks.

| # | Command | Answer | Deciding check |
|---|---|---|---|
| 1 | earn `c-0001` 100 | 200 replay, body `EV-000001`, version 1, balance 100 | replay: same type and points |
| 2 | earn `c-0001` 90 | 409 `command_conflict` | replay check: same id, other points |
| 3 | redeem `c-0001` 100 | 409 `command_conflict` | same id, other type |
| 4 | redeem `c-0002` 30 with `expectedVersion` 1 | 200 replay, balance 70 | replay BEFORE the version check |
| 5 | redeem `c-0003` 30 with `expectedVersion` 1 | 409 `version_conflict`, current version 2 | version check |
| 6 | redeem `c-0003` 80 with `expectedVersion` 2 | 422 `insufficient_points` | version matches, domain rule: 80 > 70 |
| 7 | redeem `c-0004` 70 with no `expectedVersion` | 201, version 3, balance 0 | all checks pass; the whole balance may be redeemed |
| 8 | earn `c-0001` 100 on `M2` (no events yet) | 201, version 1, balance 100 | the key is per member: another stream, another command |

Rows 4, 5 and 6 pin the order replay, version, domain (`EventSourcingContract.aReplayIsJudgedBeforeTheVersionCheckAndBeforeTheDomainRule`, `expectedVersionIsJudgedAfterTheMemberLookupAndBeforeTheDomainRule`; PREDICTED). Row 8: an earn on a member with no events is accepted
(the first earn creates the stream); a redeem on `M2` would be 404 `member_not_found`.

**N5. Inject then step: the counters of a held event drained twice.** Member `M7` has four earns of 10 (`EV-000001`..`EV-000004`, versions 1..4); the projector is paused and the read model is empty.

| Step | Call | Outcome | Read-model version | Counters afterwards |
|---|---|---|---|---|
| 1 | inject `EV-000002` | `HELD_OUT_OF_ORDER` | 0 | `outOfOrderHeld` 1, `heldNow` 1 |
| 2 | inject `EV-000004` | `HELD_OUT_OF_ORDER` | 0 | `outOfOrderHeld` 2, `heldNow` 2 |
| 3 | inject `EV-000001` | `APPLIED`; drain applies the held version 2; version 3 is missing so version 4 stays held | 2 | `applied` 2, `heldNow` 1 |
| 4 | resume, one pass reads positions 1..4 from checkpoint 0 | `EV-000001` duplicate, `EV-000002` duplicate, `EV-000003` applied and drains the held version 4, `EV-000004` duplicate | 4 | `applied` 4, `duplicatesIgnored` 3, `outOfOrderHeld` 2, `heldNow` 0, checkpoint 4 |

Balance 40, version 4, and the read model equals the replay. This is the situation of `ProjectionServicePlainTest.aHeldEventDrainedByTheInjectIsIgnoredWhenThePollerDeliversItLater`. The duplicates counted in step 4 are the known side effect of injected events not moving the checkpoint.

**N6. Snapshot interval 3, eight events.** `M8` earns 5 eight times; `coinledger.snapshot.every` is 3. Snapshots are saved at versions 3 and 6; the one at 6 replaced the one at 3, so the store holds (6, 30).

| Query | Snapshot usable? | Rows fetched by `loadStream` | Events folded | Answer |
|---|---|---|---|---|
| `currentState` (head 8) | yes, 6 <= 8 | versions 7, 8 | 2 | (40, 8) |
| `stateAsOf(4)` | no, 6 > min(8, 4) = 4 | versions 1..8 (all rows after version 0) | 4 (the loop stops at version 5) | (20, 4) |
| `stateAsOf(6)` | yes, 6 <= 6 | versions 7, 8 | 0 (the loop stops at version 7) | (30, 6) |
| `stateAsOf(7)` | yes, 6 <= 7 | versions 7, 8 | 1 | (35, 7) |
| `every` 0 | no snapshot is ever saved | all rows | 8 | (40, 8): the same answer |

`replayFrom` fetches the stored tail first and then stops folding at the requested version, so fetched rows can exceed folded events: an optimisation of the fold, not of the fetch (a design remark, not a defect; it is read from the code, UNVERIFIED by run).

### 5.3 Advanced

**N7. A projector bug is fixed: the rebuild runbook (PREDICTED, by reading the code).** A deployment wrote wrong `balanceAfter` values into `history_view` for all members. The events are right.

1. Stop the harm: `POST /lab/projection/pause` (or stop the app); writes keep working because the write side does not depend on the read model.
2. Fix and deploy the projector code.
3. `GET /lab/reconcile`: members show `ok` false only where the bad data shows up in a check (a wrong `balanceAfter` in the middle of a history is NOT found by the checks listed in 04 section 2.8, which compare the wallet balance, the sum of the rows and the snapshot: the sum of signed points is unaffected by a wrong `balanceAfter`). Lesson: reconcile is not a proof, only a set of checks.
4. `POST /lab/projection/rebuild`: answer `{"replayed":N,"members":M}` with N equal to the number of events. While it runs the projector lock is held and `readModel.clear()` has run, so `/balance` for an existing member is predicted to answer balance 0, `asOfVersion` 0, `stale` true until the replay reaches it, and `/history` an empty list (the reads do not take the projector lock). That is a visible downtime of the read side.
5. Re-run `GET /lab/reconcile` (expect `consistent` true) and compare a sample of `/history` entries against `/lab/events`.
6. Record: `rebuilds` is now 1 and `applied` grew by N (item 20). Criterion to decide between rebuild in place and a shadow table: how long the read side may show zero balances.

**N8. A stale-read ticket: triage order.** A client complains that `/balance` is old.

| Check (in this order) | Evidence | Meaning | Next step |
|---|---|---|---|
| `GET /lab/projection/status`: `mode` | `manual` | no worker thread: nothing projects until a `step` | `POST /lab/projection/step`, or restart in `auto` |
| `paused` | true | an operator or a lab paused it | `POST /lab/projection/resume` |
| `lagEvents` falling between two calls | falling | normal lag, catching up | wait; the freshness bound is an ASSUMPTION (F13) |
| `lagEvents` constant above 0, not paused, `auto` | constant | the worker may be failing silently (a failing pass is counted and swallowed, the count is not in the status: item 20) | read the application log; reconcile; rebuild if data is wrong |
| `lagEvents` 0 but the member is `stale` true | contradiction between units | a write that arrived between your two calls (benign), a lab-injected held event, or a reset race (item 21) | repeat both calls; if it persists `GET /lab/reconcile`, then rebuild |
| `lagEvents` 0 and `stale` false but the number looks wrong | a wrong value, not a lag | read-model corruption or a bug | reconcile, then rebuild |

None of these is a throughput statement; the table orders the checks from cheapest to most invasive.

**N9. Design the client: read-modify-write versus till.** Two clients write to the same wallet.

| Client | Sends | After a network timeout | After 409 `version_conflict` | After 200 replay | After 409 `command_conflict` |
|---|---|---|---|---|---|
| Support console that edits after a read | `commandId` plus `expectedVersion` from `/wallet` | resend the SAME body | re-read `/wallet`, show it, new decision, NEW `commandId` | treat as success | bug: stop and alert |
| Till that earns points per sale | a NEW `commandId` per sale, no `expectedVersion` | resend the SAME `commandId` | the server already tried 3 attempts in total: back off and resend the SAME `commandId` (it is safe: a replay if it had succeeded) | success | bug: the sale id collided |

Why the till resends the same id after a 409: the earlier 409 means the append lost its races; nothing was stored, so the retry is a fresh command. If the earlier request had in fact succeeded, the retry is a replay. Either way the member gets the points once.

---

## 6. Architecture review checklist (for an event-sourced service)

Answer each with evidence (a class, a test, a scenario) or write "not built".

| # | Question | CoinLedger evidence |
|---|---|---|
| 1 | Is each event a past-tense fact, immutable, validated before it exists? | `WalletEvent` records; `WalletRules` decides; `WalletState.apply` never validates |
| 2 | Is there a per-aggregate version, contiguous, enforced by the store? | `unique (member_id, version)`; `replayFrom` refuses a gap |
| 3 | How are concurrent writers handled, and is the retry bounded and re-deciding? | `expectedVersion`, `MAX_ATTEMPTS = 3`, S08-04 |
| 4 | Is every command idempotent and is the key's scope stated? | `commandId` per member, `unique (member_id, command_id)`, replay judged first; no retention window (item 14) |
| 5 | Is the staleness of the read side visible to clients? | `asOfVersion`, `headVersion`, `stale`; `/wallet` strong |
| 6 | Does the projector tolerate duplicates, gaps and restarts, and where does it keep its position? | `deliverLocked`, held map, `CheckpointStore`; held events lost on restart but re-read (item 12) |
| 7 | Can the read model be rebuilt, and is there a way to detect damage? | `rebuild`, `reconcile`; cost and the lock (items 12, 13) |
| 8 | Is any cache (snapshot) verified independently of itself? | full replay in `take` and `reconcile`; not on every load (items 10, 19) |
| 9 | How do old events stay readable and what happens to unknown ones? | `EventSerde` upcast, `UnknownEventException`; one step only (item 11) |
| 10 | Is ordering between commit and read guaranteed for the poller? | advisory lock in jdbc mode; UNVERIFIED (items 3, 22) |
| 11 | Who can write events and how is that controlled? | nobody is authenticated (item 5); lab guard is not authentication |
| 12 | Can personal data be erased? | no (item 6); keep it out of payloads |
| 13 | Is the dependency rule enforced by a test? | `DependencyRulePlainTest` |
| 14 | Is there a baseline to compare with, and is it honest about its strengths? | `apps/crud`, `CrudFlawTest`, no lost update in memory (item 2) |
| 15 | Is a claim about speed or simplicity made without a measurement? | none; tables BLANK |

## 7. Anti-patterns (and where this lab avoids or shows them)

| Anti-pattern | Why it hurts | In CoinLedger |
|---|---|---|
| CRUD events: `WalletUpdated` with before and after | no meaning, every reader diffs | two meaningful events |
| Validating inside `apply` | old history becomes unloadable under new rules | `apply` never validates |
| Retrying the write instead of the decision | breaks the invariant | the retry reloads and re-decides |
| Unbounded retry loop | hot streams spin | 3 attempts in total, then 409 |
| Read model updated in the command transaction | a slow or broken read side blocks or corrupts writes | pull projector, separate store |
| Reading your own write from the read model | "my write vanished" | strong `/wallet`, command answer carries the balance |
| Mutating stored events to change the schema | breaks immutability, can fail half way | upcast on read |
| Trusting a snapshot without a check | a cache becomes a second truth | reconcile, delete, take from replay |
| Idempotency key that is global and forgotten | memory leak or collisions | per member; retention window not built (item 14) |
| Logging or echoing a secret or a rejected configuration value | leaks | `StartupChecks` names the property, never a value; password only in `CL_DB_PASSWORD` |
| A worker that swallows failures with no signal | silent staleness | the failure count exists but is not exposed (item 20): a known gap |
| "Event sourcing everywhere" | cost without benefit | [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md), item 1 |

## 8. Failure-mode cheat sheet

| Failure | What the client or operator sees | Detection | Design response | Residual risk |
|---|---|---|---|---|
| Duplicate command from a retry | 200 with `Idempotent-Replay: true` | response header; one event in `/lab/events` | replay by (member, commandId) | key kept for ever (item 14) |
| Two writers, one stream | 409 `version_conflict` naming the current version | the status code | optimistic check; bounded re-decide | clients must retry (409 after 3 attempts) |
| Read model behind | `stale` true, `lagEvents` above 0 | `/balance`, `/lab/projection/status` | by design; strong read available | lag bound is an ASSUMPTION |
| Projector worker throws | `lagEvents` stuck | application log; `failures()` exists but is not exposed | the loop survives and retries | silent failure (item 20) |
| Duplicate or out-of-order delivery | `DUPLICATE_IGNORED`, `HELD_OUT_OF_ORDER` | status counters | per-version rule, held map | held events lost on restart but re-read (item 12) |
| Read model corrupted | wrong `/balance` | `GET /lab/reconcile` | `POST /lab/projection/rebuild` | reconcile is a set of checks, not a proof (N7) |
| Snapshot corrupted | wrong `/wallet` and command answers | reconcile (snapshot problem) | delete or take from replay | copy-forward before detection (item 19) |
| Unknown or future event schema | a stored event cannot be read: 500 for the request that needs it | `UnknownEventException` mapped to `internal_error` | strict refusal, never a guess | no downcast, one upcast step (item 11) |
| PostgreSQL unavailable | 500 `internal_error` (a `StoreException`) | health and logs | the write is not acknowledged | jdbc behaviour UNVERIFIED (items 9, 22) |
| Position gap after a rolled-back jdbc transaction | an event id skips a number | `/lab/events` | harmless to the poller | visible in ids (item 3) |
| Lab misuse: reset during commands | events on either side of the reset | none | lab is for one operator | item 21 |
| Wrong `Host` or missing lab header | 403 `forbidden_host` or 400 `lab_header_required` | status code | the guard | not authentication (item 5) |

## 9. Common mistakes

1. Confusing version and position: the event id comes from the position; `expectedVersion` is a version.
2. Sending a NEW `commandId` on a retry: the server cannot recognise it and a second event may be stored.
3. Reusing a `commandId` for a different command: 409 `command_conflict`, by design.
4. Reading `/balance` right after a write and treating `stale` true as an error.
5. Expecting `asOfVersion` to mean a date: it is a per-member version.
6. Expecting rebuild to change `/wallet`: the strong read never uses the read model, so only `/balance` and `/history` are repaired.
7. Stepping or resuming after injecting events and being surprised by `duplicatesIgnored`: injected events do not move the checkpoint.
8. Believing the CRUD baseline loses updates: in memory it does not (item 2); its flaws are history, idempotency, version check.
9. Putting a password on a command line or in a note: only the environment variable `CL_DB_PASSWORD`, set for the single command that needs it; never `cat` the password file into a terminal log.
10. Forgetting the header `X-CoinLedger-Lab: 1` on a lab POST (400 `lab_header_required`), or running lab calls without `--lab` (404 `not_found`).
11. Treating generated output in these documents as a measurement: everything here is PREDICTED or ILLUSTRATIVE.
12. Running the scripts on Windows Git Bash: they target macOS (`ps -p`, `lsof`, `/dev/tcp`; item 16).

## 10. One-page summaries

**Event sourcing in ten lines.** Store facts, not state. Decide with a pure function over state loaded by replay. Append the event with the version you read. A conflict means somebody else won: re-decide (bounded) or tell the client. Give every
command a key so retries are harmless. Derive read models with a projector that pulls from a checkpoint and tolerates duplicates and gaps. Make staleness visible. Use snapshots only as an optimisation and verify them by replay. Evolve events by
upcasting on read. Keep personal data out of immutable payloads. Use the pattern when history, idempotency, conflicts and rebuildability are daily needs, not otherwise.

**The write path in one line.** media type, shape, points range, member, replay or conflict, version, domain rule, append at the loaded version, snapshot if `version mod every = 0`, answer 201 (or 200 replay).

**The read path in one line.** `/wallet` is replay (snapshot plus tail) and is current; `/balance` and `/history` are read-model rows with `asOfVersion`, `headVersion` and `stale`; `?asOfVersion=N` is replay of the first N events.

**The projector in one line.** `step`: read after the checkpoint, deliver in order (apply, ignore, or hold), move the checkpoint to the last event delivered; a lock serialises step, deliver, rebuild, status and reset.

**The repair path in one line.** `reconcile` (full replay against read model and snapshot), then `rebuild` (clear and replay everything) or delete the snapshot.

## 11. What this week does not teach

Authentication and authorisation; erasure from an immutable log; pushing events to other systems (outbox: Week 10; brokers: Week 11; the in-process bus and idempotent consumers of Week 07 are the earlier step); multi-step upcast chains and downcasts;
multi-instance writers; a measured comparison of throughput or latency (BLANK tables); a managed cloud event store ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)). The database is PostgreSQL 16 on 127.0.0.1:20805, a lab, not an operations lesson.

## 12. Revision summary (read this the night before)

1. The log is the truth; the balance is a fold; snapshots and the read model are copies.
2. Version is per member and guards concurrency; position is global and feeds the projector and the event id.
3. Commands can be refused; events cannot be undone.
4. The order of checks is a contract; a replay is judged before the version check and the domain rule.
5. `expectedVersion` present: conflict goes to the client; absent: 3 attempts in total, re-deciding each time.
6. `/wallet` is strong, `/balance` and `/history` are eventually consistent and carry `stale`.
7. The projector rule: duplicate if `v <= last`, apply if `v = last + 1`, hold otherwise; injected events do not move the checkpoint.
8. Snapshots: saved when `version mod every = 0`, used only when not above the limit, never trusted blindly (items 10, 19).
9. Upcast v1 to v2 on read: reason `LEGACY`, `amount` becomes `points`; rows never change.
10. Reconcile then rebuild; lagging is not a problem.
11. PostgreSQL: one transaction, advisory lock 8008, two unique constraints, violations translated outside the aborted transaction; UNVERIFIED until run.
12. The CRUD baseline's flaws are pinned: no idempotency, no version check, mutable history, no time travel; no lost update in memory.
13. Never claim a speed difference; every measurement table is BLANK.

## 13. Glossary

| Term | Meaning here |
|---|---|
| Aggregate | The unit of consistency; here one member's wallet (`WalletState`) |
| Append-only | Stored events are never updated or deleted by the application |
| `AppendOutcome` | Sealed result of `EventStore.append`: `Appended`, `Duplicate`, `Conflict` |
| Checkpoint | The global position of the last event the projector delivered (`wallet-projection`) |
| Command | A request that can be refused (`earn`, `redeem`) |
| Command id | Client-chosen idempotency key, per member (`^[A-Za-z0-9_-]{1,64}$`) |
| CQRS | Separate models for writing and reading |
| Dedupe | Recognising a repeated command or event and doing nothing |
| `DeliveryOutcome` | `APPLIED`, `DUPLICATE_IGNORED`, `HELD_OUT_OF_ORDER` |
| Event | An immutable fact in the past tense (`PointsEarned`, `PointsRedeemed`) |
| Event id | `EV-` plus the global position padded to six digits (`TX-` in the baseline) |
| `expectedVersion` | The version the client believes the stream is at; 0 means no events yet |
| Fold | Applying events one by one to a start state |
| Held event | An event that arrived before its predecessors, kept in memory until they are applied |
| Idempotent | Repeating has the same effect as doing once |
| `Idempotent-Replay` | Response header `true` on a replayed command |
| Lag (`lagEvents`) | `max(0, headPosition - checkpoint)` |
| Lab guard | Flag, Host and custom header checks on `/lab/**`; not authentication |
| Optimistic concurrency | Check the version at write time instead of locking while deciding |
| Port / adapter | An interface owned by the inner code / its implementation for one technology |
| Position | Global order of events; the source of the event id |
| Projection | The read model built from the events |
| Projector | The consumer that builds the projection (`ProjectionService`, driven by `ProjectionWorker`) |
| Read model | `wallet_view` and `history_view` (or their memory twins) |
| Reconciliation | Comparing derived data with a full replay (`/lab/reconcile`) |
| Rebuild | Clearing the read model and the checkpoint and replaying the whole log |
| Replay (of a stream) | Folding a member's events to get state |
| Replay (of a command) | The original answer returned for a repeated command id |
| Schema version | Version of an event's payload shape (v1 legacy, v2 current) |
| Snapshot | (member, version, balance) saved every N events as a shortcut |
| Stale | `asOfVersion < headVersion` |
| Strong read | `/wallet`: snapshot plus tail events, never the read model |
| Time travel | `?asOfVersion=N`: the state after the first N events |
| Upcasting | Converting an old stored event shape to the current one on read |
| Version | Per-member, contiguous, starts at 1 |

Further reading: [04-CONCEPTS.md](04-CONCEPTS.md) for the long explanations, [13-QUESTIONS.md](13-QUESTIONS.md) for interview practice, [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md) for the six-day plan, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) for defending the choices.
