# 01 - Requirements (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code, the shared contract suites and the design contract; nothing here was observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED. Evidence columns say where evidence will be recorded, not that it exists: every evidence cell in this file is "pending: run on the Mac". No secret, password-looking value or connection string with credentials appears in this file.

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) | [04 Concepts](04-CONCEPTS.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [12 Security](12-SECURITY.md) | [17 Verification](17-VERIFICATION.md) | [ADR index](adr/README.md) |
repository files: [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [SCENARIO_COVERAGE (repository)](../../00-foundation/SCENARIO_COVERAGE.md), [SCENARIO_COVERAGE (week)](../SCENARIO_COVERAGE.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

Identifier scheme used in this file:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-16 |
| FR-nn | Functional requirement | FR-01 .. FR-40 |
| NFR-nn | Non-functional (quality attribute) requirement | NFR-01 .. NFR-14 |
| INV-NAME | Invariant (must hold for every observable state; asserted by `/lab/reconcile`, `/lab/consistency`, a scenario or a test); named, not numbered | 14 invariants, section 6 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-24 |
| AS-nn | Assumption | AS-01 .. AS-10 |
| S08-nn | Scenario | S08-01 .. S08-12 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below use a short prefix: event-sourced code is under `apps/eventsourced/src/main/java/com/senior/coinledger/` (so `es: application/WalletCommandHandler.java` means `apps/eventsourced/src/main/java/com/senior/coinledger/application/WalletCommandHandler.java`), the baseline under `apps/crud/src/main/java/com/senior/coinledger/crud/` (`crud: LedgerService.java`); `scripts/`, `scenarios/`, `contract/`, `compose.yaml`, `db/` and `application.properties` are written in full or by name. Test classes are written by simple name; they live under `src/test/java` of their app, in the package folder that mirrors the class under test. The shared suites `LedgerContract` and `EventSourcingContract` live in `contract/src/test/java/com/senior/coinledger/contract/` and run through `EventSourcedContractTest` and `CrudContractTest`. "Known defect N" means "[17 section 8](17-VERIFICATION.md) item N" (the numbered list reproduced from the generation brief).

## 1. Business context and purpose

CoinLedger is the points ledger of a fictional loyalty programme. Member `M1` earns 100 points, then redeems 30; the wallet must say 70, and everyone who asks (support, the mobile app, an auditor, a nightly report) must be able to learn HOW it got to 70. It is built twice behind the SAME HTTP contract: as an EVENT-SOURCED, CQRS application (immutable events with a per-member aggregate version are the source of truth; a pull-based projector builds the read model asynchronously; snapshots speed up loading; old event schemas are upcast on read) and as a plain CRUD LEDGER BASELINE (one mutable balance and one mutable transaction list per member, deliberately flawed in five pinned ways). The event-sourced app runs on an in-memory store (default) or on PostgreSQL 16, where the unique constraints of the event table are the authoritative optimistic-concurrency and duplicate-command guard. The system must:

- record every change as an immutable event, keep a contiguous version per member and derive every balance by replay (balance 70 at version 2);
- ignore a retried command instead of applying it twice (idempotency key `commandId`), reject a writer that acted on a stale view (`expectedVersion`) and keep the balance non-negative when writers race;
- separate the write side from the read side: a strongly consistent `/wallet` (snapshot plus tail events) and eventually consistent `/balance` and `/history` (the read model) that SAY when they are behind (`stale`, `asOfVersion`, `headVersion`);
- make the read side rebuildable and checkable: a rebuild replays the whole store, a reconciliation compares the replay with the projection and the snapshot, a corrupted derived structure heals without touching the events;
- tolerate duplicate and out-of-order delivery at the projector (idempotent per member and version, gaps held until filled);
- let the schema of an event evolve without rewriting history (a v1 event is upcast to v2 on READ only);
- answer questions about the past (the wallet as of version N), which the CRUD baseline cannot;
- show honestly what event sourcing costs (more structure, an asynchronous read side, no deletion) and when NOT to use it, with the CRUD baseline as the measured counter-example;
- stay safe by default: loopback only, lab endpoints off unless enabled and then guarded (flag, Host, custom header), startup refusals that name the property, strict JSON, no internals in error bodies, no secret anywhere (the database password is generated per lab and travels only through an environment variable).

The week is a study of the mechanism, written by hand: no event-sourcing framework. It is not a study of throughput, of brokers (Week 11), of the transactional outbox and saga (Week 10) or of authentication. The story is fictional: every member, command and balance is invented.

| Symptom the business would notice | Planted cause (or property) in the lab | What the lab teaches |
|---|---|---|
| "The customer tapped twice and earned twice" | the CRUD baseline ignores `commandId` | the idempotency key and `Idempotent-Replay: true` (S08-03) |
| "Two support agents edited the same wallet" | the baseline ignores `expectedVersion` | optimistic concurrency, `version_conflict`, bounded retry (S08-04) |
| "The balance in the app says 100, support says 70" | an asynchronous read model | CQRS and the staleness contract: `/wallet` versus `/balance` (S08-05) |
| "Support fixed a row and now the balance and the history disagree" | `/lab/edit-transaction` on the baseline | mutable history cannot say which side is right (S08-07) |
| "The report shows an event twice" | a duplicate delivery at the projector | idempotent per member and version, counted (S08-06) |
| "Version 3 arrived before version 2" | an out-of-order delivery | held until the predecessor is applied (S08-06) |
| "The read model is wrong" | `/lab/projection/corrupt` | reconcile finds it, rebuild heals it, the events are the truth (S08-07) |
| "Loading a long wallet is slow" | replay on every command | snapshots as an optimisation, never a source of truth (S08-08) |
| "We renamed a field in the event" | schema v1 `amount` versus v2 `points` | upcasting on read, stored rows never rewritten (S08-09) |
| "We lost events when the app restarted" | the in-memory store | PostgreSQL parity and durability (S08-10) |
| "What was the balance last Tuesday?" | no history in the baseline | time travel `asOfVersion`, and the comparison table (S08-01, S08-11) |
| "It started with a typo in the config and failed at the first customer" | an unchecked mode, interval or URL | `StartupChecks` refusals, lab gating, loopback only (S08-12) |

## 2. Actors

| Actor | Kind | Goal | Interface |
|---|---|---|---|
| Member or client application (`M1`, a script) | Untrusted client (no authentication exists, known defect 5) | Earn and redeem points, read the wallet, the balance and the history | `POST /api/v1/members/{id}/earn` and `/redeem`, `GET /api/v1/members`, `/wallet`, `/balance`, `/history` |
| Support agent | Human reader of the history | See every entry with its version, event id, reason and balance after it | `GET /history` (read model), `GET /lab/events` (raw) |
| Lab operator (the learner) | Trusted human on the same machine | Start the apps and the database, pause the projector, inject events, corrupt and rebuild, take snapshots, append legacy events, reset the fixture, compare the two apps | `scripts/*.sh`, `/lab/**`, `curl` |
| Maintainer | Developer | Change the domain, an adapter or the projector and keep the dependency rule intact | `DependencyRulePlainTest`, the contract suites |
| Contract suites | Programs | Prove that the two apps answer the same and that the event-sourced app keeps its stronger guarantees | `LedgerContract` (43 tests, run in both apps), `EventSourcingContract` (32 tests, event-sourced only) |
| Projection worker | Component of the event-sourced app | Read events after the checkpoint, apply them to the read model, advance the checkpoint | `application.ProjectionWorker` (daemon thread `coinledger-projection`) |
| Event store | Port with two adapters | Append atomically (replay, conflict, store) and read in order | `application.port.EventStore`: `adapter.memory.InMemoryEventStore`, `adapter.jdbc.JdbcEventStore` |
| PostgreSQL 16 | Container on 127.0.0.1:20805 (SIMULATED production database) | Hold events, snapshots, read model, checkpoint in schema `coinledger` | JDBC, role `coinledger_app` |
| Real payment, identity, regulator, broker systems | None | Not used | not applicable (every amount is points, everything is `127.0.0.1`) |

Trust boundaries and abuse cases are in [12 Security](12-SECURITY.md).

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative and failure flows |
|---|---|---|---|---|
| UC-01 | Earn points | Member | `POST .../M1/earn` `{"commandId":"c-0001","points":100}`: 201 `EV-000001`, version 1, `PointsEarned`, balance 100; the first earn creates the stream | 415, 400 `invalid_request`, 422 `invalid_points` |
| UC-02 | Redeem points | Member | `POST .../M1/redeem` `{"commandId":"c-0002","points":30}`: 201 `EV-000002`, version 2, `PointsRedeemed`, balance 70 | 404 `member_not_found` (no events), 422 `insufficient_points`, 422 `invalid_points` |
| UC-03 | Read my own write | Member | `GET /wallet`: 200 `{"memberId":"M1","balance":70,"version":2}` from snapshot plus tail events, never the read model | 404 `member_not_found` |
| UC-04 | Read the read model | Member, support | `GET /balance` and `/history` with `asOfVersion`, `headVersion`, `stale`; poll until `stale` is false | a member with events but nothing projected: balance 0, `asOfVersion` 0, `stale` true |
| UC-05 | Retry safely | Mobile client | the same `commandId` with the same type and points: 200, the SAME body, header `Idempotent-Replay: true`, nothing appended | other points or the other command type: 409 `command_conflict` |
| UC-06 | Reject a stale writer, survive a race | Two agents | `expectedVersion` 5 on a stream at version 2: 409 `version_conflict`; the current version succeeds; 12 parallel redeems never overdraw | without `expectedVersion`, up to 3 attempts in total, then 409 |
| UC-07 | Time travel | Auditor | `GET /wallet?asOfVersion=1`: balance 100 version 1; `0` gives balance 0 version 0 | 404 `version_not_found` above the head; 400 for a non-integer; baseline 501 `not_supported` |
| UC-08 | Watch a delayed projection | Lab operator | pause the worker, earn: `/wallet` is new, `/balance` is old with `stale` true and `lagEvents` above 0; resume: it catches up | `--projection manual` and `POST /lab/projection/step` do the same by hand |
| UC-09 | Feed the projector duplicates and gaps | Lab operator | inject `EV-000003` first (held), `EV-000001` (applied), `EV-000002` (applied, the held one drains), `EV-000001` again (duplicate ignored) | 404 `event_not_found`; 400 for a malformed id |
| UC-10 | Rebuild and reconcile | Lab operator | corrupt the read-model balance, `GET /lab/reconcile` says not ok, `POST /lab/projection/rebuild`, reconcile says consistent, history unchanged | baseline: `/lab/edit-transaction` makes `/lab/consistency` report a drift that nothing can resolve |
| UC-11 | Manage snapshots | Lab operator | the fifth event creates a snapshot at version 5; deleting all snapshots changes no answer; a corrupted one is flagged and healed by deleting or retaking it | a failed save is swallowed and counted, never fails the command |
| UC-12 | Evolve the event schema | Lab operator | `append-legacy` writes v1 `{"points":50}` and `{"amount":20}`; `/lab/events` shows the raw v1 rows; wallet, history (`reason` `LEGACY`) and a rebuilt projection include them | an unknown type or a schema above 2 is rejected by the serde |
| UC-13 | Run on PostgreSQL and restart | Lab operator | `--storage jdbc`: the same story, the same bodies; stop and start: wallet, events and checkpoint intact, nothing projected twice; constraints decide parallel commands | no database: S08-10 exits 2, 30 tests are skipped |
| UC-14 | Compare the two designs | Lab operator | S08-11: the five questions asked of both apps, lines of main code per app (PREDICTED direction only) | no performance claim is made |
| UC-15 | Operate the lab | Lab operator | `build.sh`, `start.sh`, `stop.sh`, `health.sh`, `reset.sh`, `test.sh`, `db-up.sh`, `db-down.sh`, `run-scenario.sh` | `health.sh` exit 1 when started but not UP, 2 when nothing runs; a refused start prints the last 30 log lines |
| UC-16 | Refuse unsafe configuration | Operator | a bad storage, projection mode, interval, non-loopback address, missing password or non-loopback URL stops the start with a message that names the property | `start.sh` refuses bad option values even earlier |

## 4. Functional requirements

| ID | Requirement |
|---|---|
| FR-01 | The fixture is empty: there are no pre-created members and no events at start; the first `earn` for a member creates its stream. Member ids match `^M[0-9]{1,6}$`; points are integers 1..1000000 per command; a command id (idempotency key) matches `^[A-Za-z0-9_-]{1,64}$`; a reason matches `^[A-Za-z0-9 _.-]{1,40}$` and defaults to `UNSPECIFIED`. Constants in `es: domain/WalletRules.java` (`MIN_POINTS`, `MAX_POINTS`, `DEFAULT_REASON`, `LEGACY_REASON`) |
| FR-02 | Identifiers: event id `EV-` plus six digits from the GLOBAL position (`EV-000001` is position 1; a lab reset restarts the position at 1; the jdbc store may show gaps after a rolled-back transaction); baseline transaction id `TX-` plus six digits from a global counter; the shared contract checks `^(EV\|TX)-[0-9]{6}$`. The aggregate version is per member, contiguous, from 1 (version gaps are never allowed, position gaps are harmless) |
| FR-03 | Commands: `POST /api/v1/members/{memberId}/earn` and `/redeem`, body `{"commandId","points","reason","expectedVersion"}`; `commandId` and `points` are required, `reason` and `expectedVersion` optional; `expectedVersion` is an integral number >= 0, the version the client believes the stream is at (0 means "no events yet"). `es: web/CommandController.java`, `crud: web/LedgerController.java` |
| FR-04 | Order of checks (identical in both apps where the check exists in both): media type (415); JSON shape, types, id patterns, reason pattern, `expectedVersion` type (400 `invalid_request`); `points` outside 1..1000000 (422 `invalid_points`); `redeem` for a member without events (404 `member_not_found`); command replay by (member, `commandId`) (event-sourced only: same type and same points is a replay, a different type or points is 409 `command_conflict`); `expectedVersion` different from the current version (409 `version_conflict`, event-sourced only); the domain rule, `redeem` above the balance (422 `insufficient_points`) |
| FR-05 | Success: 201 `{"memberId","eventId","version","type","points","balance"}` with `type` `PointsEarned` or `PointsRedeemed` and `balance` the balance AFTER this event. Fixture result: earn M1 100 (`c-0001`) gives `EV-000001`, version 1, balance 100; redeem M1 30 (`c-0002`) gives `EV-000002`, version 2, balance 70 |
| FR-06 | Replay (event-sourced): a command already applied answers 200 with the SAME body as the original response (reconstructed from the stored event: its version, its id, the balance at that version) and the header `Idempotent-Replay: true`; nothing is appended. The dedupe key is (member, `commandId`), kept for ever in the event table (known defect 14); the same `commandId` on two members is two commands |
| FR-07 | Optimistic concurrency (event-sourced): the append carries the version that was loaded and the store refuses it when another writer got there first. With `expectedVersion` a mismatch is 409 `version_conflict` whose message names the current version and there is NO retry; without it the handler re-reads and re-decides, up to 3 attempts IN TOTAL (`WalletCommandHandler.MAX_ATTEMPTS`), and the third conflict is also 409 `version_conflict` (so a client under contention retries itself) |
| FR-08 | Domain rules (`WalletRules.decideEarn`, `decideRedeem`; pure, no Spring, no Jackson, no jdbc): points outside the range raise `InvalidPointsException`; a redeem above the balance raises `InsufficientPointsException`; `WalletState.apply` never validates, it only adds or subtracts and increments the version; `rehydrate` folds events over a starting state. The sealed `WalletEvent` permits exactly `PointsEarned` and `PointsRedeemed` |
| FR-09 | `GET /api/v1/members` answers 200 `{"members":["M1",...]}` sorted by numeric id then text: every member with at least one event |
| FR-10 | `GET /members/{id}/wallet` answers 200 `{"memberId","balance","version"}`, STRONGLY consistent: event-sourced from a usable snapshot plus the tail events (a snapshot is used only when its version is between 1 and the head of the stream, otherwise a full replay), never from the read model; baseline from the balance row (`version` is the number of transactions). 404 `member_not_found` for no events or an id that does not match the regex |
| FR-11 | Time travel: `GET /members/{id}/wallet?asOfVersion=N` (event-sourced) answers 200 with `balance` and `version` as of version N, by replay of the first N events (a snapshot is used only when its version is not above N; N = 0 gives balance 0 and version 0 for an existing member); 400 `invalid_request` when N is not a non-negative integer (at most 18 digits are accepted, known defect 25); 404 `version_not_found` above the head; 404 `member_not_found`. The baseline answers 501 `not_supported` |
| FR-12 | `GET /members/{id}/balance` answers 200 `{"memberId","balance","asOfVersion","headVersion","stale"}` from the READ MODEL: `asOfVersion` is the last version projected, `headVersion` the current event-store version, `stale` is `asOfVersion < headVersion`; a member with events but nothing projected has balance 0, `asOfVersion` 0, `stale` true. Baseline: `asOfVersion` = `headVersion` = the transaction count, `stale` false |
| FR-13 | `GET /members/{id}/history` answers 200 `{"memberId","asOfVersion","headVersion","stale","entries":[{"version","eventId","type","points","reason","recordedAt","balanceAfter"}]}` from the READ MODEL, ordered by version; upcast events show `reason` `LEGACY`. 404 `member_not_found` |
| FR-14 | Consistency contract: reads from the read model are EVENTUALLY consistent in the event-sourced app; a client that just wrote must read `/wallet` or poll `/balance` until `stale` is false (the contract suite polls with a bound of 5 s in 25 ms steps and a failed wait is a test failure with the last body). The baseline is always consistent and never stale |
| FR-15 | Every failure has the body `{"status":422,"error":"insufficient_points","message":"..."}` with exactly these three fields in this order; the message never shows an exception class or a stack trace; unknown path 404 `not_found`, wrong method 405 `method_not_allowed`, any unexpected exception or a store failure 500 `internal_error` (details go to the log only); only status and `error` are contractual (message texts are free). Property order of every JSON body is the order given in the contract, NOT alphabetical (record-based lab bodies depend on Jackson 3, known defect 23) |
| FR-16 | Strict JSON: bodies must be `application/json` (415 `unsupported_media_type` otherwise; a charset other than UTF-8 is also 415); malformed JSON, trailing tokens, unknown properties, duplicate properties, wrong types (a string `"100"` for `points`), a missing required field, a non-integral or out-of-long-range number and an id that does not match its regex answer 400 `invalid_request`; request bodies are capped at 16 KiB (at most 16 KiB plus one byte are read; a bigger or empty body is 400). Jackson 3 (`tools.jackson`), `es: web/ApiJson.java` |
| FR-17 | `GET /actuator/health` answers 200 `{"status":"UP"}` without details; only `health` is exposed; in the event-sourced app the database health indicator is off, so health never depends on PostgreSQL |
| FR-18 | `recordedAt` is a UTC ISO-8601 string with `Z` and whole seconds (`Instant` truncated to seconds, `DateTimeFormatter.ISO_INSTANT`), from an injected `java.time.Clock`; it is informational (known defect 15) and tests assert only that it parses |
| FR-19 | Event types and schema versions: `PointsEarned` and `PointsRedeemed`. Schema v1 (legacy, written ONLY through the lab): `PointsEarned {"points":N}`, `PointsRedeemed {"amount":N}`. Schema v2 (current, written by commands): `{"points":N,"reason":"..."}` for both. Upcasting v1 to v2 happens on READ only (`es: application/EventSerde.java`): `PointsEarned` gets `reason` `LEGACY`; `PointsRedeemed` gets `points` = `amount` and `reason` `LEGACY`; stored rows are never rewritten; an unknown type or a schema version above 2 raises `UnknownEventException` |
| FR-20 | Snapshots (`es: application/SnapshotService.java`): after a successful append a snapshot (member, version, balance) is saved when `coinledger.snapshot.every` is above 0 and `version % every == 0` (default 5); a failure to save is swallowed and counted and never fails the command; `take` builds the snapshot from a FULL replay and is not swallowed; a snapshot is an optimisation, never a source of truth |
| FR-21 | Projection (`es: application/ProjectionService.java`): PULL based with one checkpoint named `wallet-projection`; ONE lock serialises `step`, `deliver`, `rebuild`, `status` and `reset`. `deliver` is idempotent per (member, version): a version at or below the member's last projected version is `DUPLICATE_IGNORED`; the next version is applied (the balance after is the previous projected balance plus or minus the points, never a read of the event store) and the held events of that member that are now next are drained; a version that skips ahead is held in memory and answers `HELD_OUT_OF_ORDER`. The read model's primary key (member, version) refuses a second row, so it is the last line of defence |
| FR-22 | Worker (`es: application/ProjectionWorker.java`, started by `config/ProjectionWorkerLifecycle.java`): in mode `auto` a daemon thread runs `if (!paused) step(batch)` then sleeps `poll-ms`; `pause()` waits (at most 2 s) for a running pass and then no pass starts; in mode `manual` no thread exists and `pause` and `resume` only flip the flag; a pass that throws is counted and swallowed (known defect 20); `stop()` interrupts and joins with a bound of 2 s |
| FR-23 | Reconciliation (`es: application/ReconciliationService.java`): for every member with events, a FULL replay is compared with the projection and the snapshot; the row carries `headVersion`, `replayBalance`, `projectionVersion`, `projectionBalance`, `lagging`, `snapshotVersion`, `snapshotBalance`, `ok`, `problems`; a projection behind the head is `lagging` and not a problem; the problems are listed in [08 Runbook](08-RUNBOOK.md) section 7.2; `consistent` is true when every member is `ok`; the cost is O(total events) per call (known defect 13) |
| FR-24 | Lab flag and guard: `coinledger.lab.enabled` (default false); with the flag off EVERY method on `/lab/**` answers 404 `not_found` in the contract body BEFORE the guard; with it on, 403 `forbidden_host` unless the `Host` header is `127.0.0.1:<port>` or `localhost:<port>` (the port of the connection), then 400 `lab_header_required` for every POST without `X-CoinLedger-Lab: 1`; POST bodies are empty; no CORS configuration exists; a lab-path test that normalises encodings, path parameters, repeated slashes, dot segments and case. `es: web/LabGuard.java`, `LabGuardFilter.java` |
| FR-25 | Event-sourced lab endpoints (exact paths, parameters and answers in [08 Runbook](08-RUNBOOK.md) section 7.2): `reset`, `info`, `events`, `append-legacy`, `projection/pause`, `projection/resume`, `projection/step`, `projection/status`, `projection/inject`, `projection/rebuild`, `projection/corrupt`, `snapshot` (get), `snapshot/take`, `snapshot/corrupt`, `snapshot/delete`, `reconcile`. `append-legacy` goes through the normal append path, so it is subject to the version check, the unique constraints and the non-negative invariant |
| FR-26 | `POST /lab/reset` (event-sourced): clears events (the position restarts at 1), snapshots, read model, checkpoint, counters, held events and the paused flag, inside ONE projector critical section (the worker is paused with a bounded wait first); it does not block concurrent commands (known defect 21). In jdbc mode the tables are truncated and the sequence restarted |
| FR-27 | CRUD baseline lab endpoints: `POST /lab/reset`, `GET /lab/info`, `POST /lab/edit-transaction?member=&version=&points=` (rewrites a history row WITHOUT touching the balance), `GET /lab/consistency` (a violation for each member whose balance differs from the signed sum of its history); every other `/lab/**` path is 404 `not_found` |
| FR-28 | Ports and adapters: `EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore` are interfaces in `application.port`; `adapter.memory` (default) and `adapter.jdbc` implement them; `coinledger.storage` (`memory` default, `jdbc`) selects exactly one set of beans; every port method may throw the unchecked `StoreException`, mapped to 500 `internal_error`; in memory mode no DataSource exists |
| FR-29 | The jdbc append (`es: adapter/jdbc/JdbcEventStore.java`) runs in ONE transaction that first takes `pg_advisory_xact_lock(8008)` (serialising appenders so that commit order equals position order and the poller cannot skip a late-committing event), then looks up the command (Duplicate), compares the current version (Conflict), takes the next position from `event_position_seq` and inserts; a unique violation on (member_id, version) is translated to Conflict and on (member_id, command_id) to Duplicate, OUTSIDE the aborted transaction (the constraints are authoritative even if the lock were removed) (known defects 3 and 22) |
| FR-30 | Schema (`es: resources/coinledger-schema.sql`, applied idempotently at startup by `JdbcSchema`): `events` (position primary key, `event_id` unique, unique (member_id, version), unique (member_id, command_id)), sequence `event_position_seq`, `snapshots`, `wallet_view`, `history_view` (primary key (member_id, version)), `projector_checkpoint`; schema `coinledger` owned by the role `coinledger_app` (LOGIN, NOSUPERUSER, NOCREATEDB, NOCREATEROLE), created by `db/init/10-roles-and-schemas.sh` on the first start; the database is used ONLY by the event-sourced app in storage mode `jdbc` |
| FR-31 | Dependency rule (hexagonal-ish), enforced by `DependencyRulePlainTest` (plain JUnit, no ArchUnit): `domain` imports nothing outside the JDK; `application` imports `domain` and the JDK (Jackson only in `EventSerde`) and no Spring web or jdbc; memory adapters import only `application.port`, `domain` and the JDK; the jdbc adapters add Spring's jdbc, transaction, dao and core.io packages, `javax.sql` and, for `JdbcSchema` only, `InitializingBean` (a tested whitelist); `web` and `config` may import everything; no class outside `config` references an adapter class |
| FR-32 | The CRUD baseline implements the SAME contract for commands (without replay, version check or `asOfVersion`), `/wallet`, `/balance`, `/history`, `/members` and health, with five PINNED flaws that must never be fixed: no idempotency (a duplicate earns twice and `Idempotent-Replay` never appears); no version check (a stale `expectedVersion` is accepted); mutable history; no time travel (501); an in-place balance under a per-member `synchronized` block, so there is NO lost update in memory: the weakness is the missing history and idempotency (known defect 2). `CrudFlawTest` pins them |
| FR-33 | Startup refusals (an `IllegalStateException` whose message names the PROPERTY or the variable and never a value): event-sourced `coinledger.storage`, `coinledger.projection.mode`, `poll-ms`, `batch`, `snapshot.every` (range or not a number), `server.address`, and for storage `jdbc` an empty `CL_DB_PASSWORD` or a URL that is not loopback PostgreSQL; baseline `server.address`. The event-sourced check is a `BeanFactoryPostProcessor`, the baseline's an `InitializingBean` ([07 Configuration](07-CONFIGURATION.md) section 4) |
| FR-34 | Scripts (bash 3.2, bounded waits, no `sudo`): `lib`, `build`, `start`, `stop`, `health`, `test`, `reset`, `db-up`, `db-down`, `run-scenario`; the JVM starts with a cleaned environment; the database passwords are generated into `.run/` (mode 600) and handed over only as `CL_DB_PASSWORD` and `CL_DB_ADMIN_PASSWORD` for the single command that needs them; `start.sh` refuses a second instance, a busy foreign port, `--port`, a bad value and a bad option combination; `stop.sh` signals only a pid whose command line contains the jar name; `db-down.sh` addresses only the Compose project `coinledger-w08`; every scenario calls `require_java_major 21` (exit 2 on another major) |
| FR-35 | Scenarios S08-01 .. S08-12 (688 assertions in total per their headers), each with a header (purpose, preconditions, commands, assertion count, PREDICTED outcome, hypotheses, fix, rollback, cleanup, runtime ESTIMATE); exit 0 pass or skipped, 1 an assertion failed, 2 a precondition is missing; scenarios that start apps stop them in an `EXIT` trap; S08-10 needs PostgreSQL |
| FR-36 | Tests: plain tests end with `PlainTest` (no `org.springframework` import, no Spring context, no socket, no database; in-memory adapters allowed); the 30 PostgreSQL-gated tests (`JdbcEventStoreAdapterTest`, `JdbcReadModelStoreAdapterTest`, `JdbcSnapshotAndCheckpointAdapterTest`, `EventSourcedJdbcBehaviourTest`) are SKIPPED unless `CL_DB_PASSWORD` is set and 127.0.0.1:20805 accepts a connection; Spring-context tests (`EventSourcedBehaviourTest`, `EventSourcedLabOffTest`, `EventSourcedContractTest`, `CrudContractTest`, `CrudFlawTest`, `CrudLabOffTest`) never end with `PlainTest`; every contract test resets first and never sleeps without a bound |
| FR-37 | No secret anywhere: the properties file holds the placeholder `${CL_DB_PASSWORD:}`, never a value; `compose.yaml` uses the required form so it refuses to start without the variables; `env.example` has only `CL_HEAP`; `CoinLedgerProperties.Db.toString()` hides the password; no document contains a password, a password-looking example or a connection string with credentials |
| FR-38 | Two independent Maven builds (`apps/eventsourced/pom.xml`, `apps/crud/pom.xml`; own `target/`, own jar, no parent POM shared, no aggregation); both add `contract/src/test/java` as an extra TEST source root through `build-helper-maven-plugin` 3.6.0 (UNVERIFIED, C-02) and run `LedgerContract`; `apps/eventsourced` also runs `EventSourcingContract`; the contract package depends on JUnit, the JDK and Jackson 3 only; `apps/crud` has no database driver and no JDBC starter |
| FR-39 | Isolation and layout: everything of this week lives inside `week-08/`; nothing references another week's files at run time; earlier weeks are read-only templates for authors |
| FR-40 | Documents: the 22 documents, the generated listings 06a to 06c, the 16 ADRs and the index; every status line `GENERATED / NOT EXECUTED`; every measurement table blank; every number labelled |

## 5. Non-functional requirements (quality attributes)

| ID | Quality | Requirement and how it is judged |
|---|---|---|
| NFR-01 | Consistency model | writes and `/wallet` are strongly consistent per member (one writer wins an append at a given version); `/balance` and `/history` are eventually consistent and carry the evidence of their own staleness; judged by `EventSourcingContract` and S08-05 |
| NFR-02 | Durability | memory mode keeps nothing across a restart (by design); jdbc mode keeps events, snapshots, read model and checkpoint, and nothing is projected twice after a restart; judged by S08-10 and the jdbc tests (UNVERIFIED until run, C-15) |
| NFR-03 | Idempotency | a command applied once is applied once, however often it is sent, also in parallel (one 201, the rest 200 replays); judged by S08-03, S08-10 and the contract suite |
| NFR-04 | Concurrency safety | racing redeems never overdraw and versions stay contiguous; the store (lock plus unique constraints) decides, not the client; judged by S08-04, S08-10 and the parallel contract test |
| NFR-05 | Recoverability | every derived structure (read model, checkpoint, snapshot) is rebuildable from the events; judged by S08-07, S08-08 |
| NFR-06 | Evolvability | an old event schema is readable by the current code without rewriting the store; judged by S08-09 and `EventSerdePlainTest`; the limits (one upcast step, no downcast) are known defect 11 |
| NFR-07 | Security by default | loopback only, lab off unless enabled, then Host and header guarded, strict JSON, no stack or class name in a body, no secret in a file, a log or a command line; judged by S08-02, S08-12 and [12 Security](12-SECURITY.md); no authentication exists (known defect 5) |
| NFR-08 | Observability | the lab exposes the projector's checkpoint, head, lag, counters and held events, the stored raw events, the snapshot and the reconcile report; the worker's failures are NOT exposed (known defect 20) |
| NFR-09 | Operability | bounded waits everywhere (60 s start, 10 s stop, 5 s projection poll, 90 s database health), idempotent stop and db scripts, one-line preconditions with a hint, exit 2 for a missing precondition |
| NFR-10 | Determinism of tests | an injected `Clock`, no sleeps in the plain tests, bounded polls in the contract tests, no network or database in the plain tests, assertion counts in the scenario headers equal the executed assertions on the success path |
| NFR-11 | Resource budget (ESTIMATE) | each JVM `-Xmx256m` by default, the database container `mem_limit` 512m; the whole lab runs on a laptop |
| NFR-12 | Maintainability | the dependency rule is a test; the domain is pure; adapters are replaceable behind four ports; each adapter constructor call sits in one factory method in `config` |
| NFR-13 | Performance | NO throughput or latency claim and no difference between the two apps is claimed. PREDICTED direction: the event-sourced app does more work per command (an event append plus an asynchronous projection, in jdbc mode one advisory lock for all members); the prediction would be wrong if the blank table in [11 Performance](11-PERFORMANCE.md) shows no difference within run-to-run noise |
| NFR-14 | Documentation honesty | GENERATED / NOT EXECUTED on every document, labelled numbers, blank measurement tables, a numbered known-defects list (41 items, all OPEN), and no claim of a regulatory outcome: immutability makes an audit trail POSSIBLE and erasure HARD (known defect 6), nothing more is claimed |

## 6. Invariants

These must hold for every observable state of the event-sourced app (the baseline keeps the first and the last two in its own terms). The detectors are named; none was run.

| Name | Statement | Detector |
|---|---|---|
| INV-NONNEG | no member's balance is ever negative, including under parallel redeems and through lab-written history | `insufficient_points`, S08-04, S08-10, `EventSourcingContract` |
| INV-CONTIGUOUS | the versions of a member are exactly 1..n with no gap and no duplicate | `/lab/events`, S08-04, S08-10, the unique constraint (member_id, version) |
| INV-IMMUTABLE | a stored event row is never updated or deleted by any command; a rebuild, a snapshot or an upcast does not change it | S08-09 (the raw rows before and after a rebuild), the port has no update or delete method except the lab `reset` |
| INV-REPLAY | the balance of a member equals the fold of its events | `/lab/reconcile` `replayBalance`, `WalletStatePlainTest` |
| INV-IDEMPOTENT | one (member, `commandId`) yields at most one event | S08-03, the unique constraint (member_id, command_id), `WalletCommandHandlerPlainTest` |
| INV-PROJECTION | a projection that is not lagging has the replay balance and its history rows add up to its balance | `/lab/reconcile`, S08-06, S08-07 |
| INV-CHECKPOINT | the checkpoint only moves forward during normal operation (it goes back only on a rebuild or a reset) and never past an event that was not delivered | `ProjectionServicePlainTest`, `/lab/projection/status` |
| INV-HELD | a held event is applied exactly when its predecessors are applied and never twice | S08-06, `ProjectionServicePlainTest` |
| INV-SNAPSHOT | a snapshot never changes an answer when it is correct and is never the only copy of a fact; a wrong one is detected by reconciliation | S08-08, `SnapshotServicePlainTest`, `WalletQueryServicePlainTest` |
| INV-EVENTID | an event id is `EV-` plus six digits of its global position; a baseline id is `TX-` plus six digits | `^(EV\|TX)-[0-9]{6}$` in the contract suite |
| INV-UPCAST | a v1 event reads as a v2 event with `reason` `LEGACY`; the stored schema version stays 1 | S08-09, `EventSerdePlainTest` |
| INV-LOOPBACK | the apps bind 127.0.0.1 and the database URL is loopback | `StartupChecks`, S08-12 |
| INV-NOSECRET | no password in a file, a log, a command line or a document | S08-12 (process list and log), review |
| INV-LABGUARD | a lab request is refused unless the flag is on, the Host is loopback with the connection's port and (for POST) the header is `1` | `LabGuardPlainTest`, `EventSourcedLabOffTest`, S08-02, S08-12 |

## 7. Acceptance criteria

Each criterion is a pass/fail statement about a run on the Mac. None has been evaluated.

| ID | Criterion | Pass when | Check |
|---|---|---|---|
| AC-01 | The story gives balance 70 after replay | earn 100 (`c-0001`) answers 201 `EV-000001` version 1 balance 100; redeem 30 (`c-0002`) answers 201 `EV-000002` version 2 balance 70; `/wallet` is 70 at version 2 | C-06 |
| AC-02 | The read model catches up | after at most 5 s of polling `/balance` is 70, `asOfVersion` 2, `stale` false; `/history` has two entries with `balanceAfter` 100 and 70 in version order | C-06 |
| AC-03 | A duplicate command is ignored | the same `commandId` and points: 201 then 200 with `Idempotent-Replay: true`, the same body, ONE event, balance unchanged; other points: 409 `command_conflict`; the baseline earns twice | C-07 |
| AC-04 | A stale version is rejected | `expectedVersion` 5 on a stream at version 2: 409 `version_conflict`; the right version succeeds; the baseline accepts the stale value | C-08 |
| AC-05 | Racing redeems keep the invariant | 12 parallel redeems of 30 from 100: at most 3 succeed, the rest 422 or 409, balance never below 0, versions contiguous, the stored events replay to the reported balance | C-08 |
| AC-06 | A delayed projection is visibly stale and catches up | paused projector, earn: `/wallet` new, `/balance` old with `stale` true and `lagEvents` above 0; resume: `stale` false, lag 0; the same by hand in `--projection manual` | C-09 |
| AC-07 | Duplicate and out-of-order delivery are tolerated | the injection order 3, 1, 2, 1 gives HELD_OUT_OF_ORDER, APPLIED, APPLIED (and the held one drains), DUPLICATE_IGNORED; counters `duplicatesIgnored` 1 and `outOfOrderHeld` 1; the read model equals the replay | C-10 |
| AC-08 | Reconciliation finds a corrupted read model and a rebuild heals it | corrupt: reconcile reports the member not ok; rebuild replays every event; reconcile is consistent; history unchanged | C-11 |
| AC-09 | Snapshots are an optimisation only | with interval 5 the fifth event creates a snapshot at version 5 with the replay balance; deleting all snapshots changes no answer; a corrupted one is flagged by reconcile and healed by deleting it | C-12 |
| AC-10 | The schema evolves without losing history | after `append-legacy`, `/lab/events` shows the raw v1 payloads (`schemaVersion` 1, `amount`); wallet, history (`reason` `LEGACY`) and a rebuilt projection include them; the stored rows are unchanged after the rebuild | C-13 |
| AC-11 | Time travel works on the event-sourced app only | `asOfVersion` 0, 1, 2 answer 0, 100, 70; above the head 404 `version_not_found`; the baseline answers 501 `not_supported` | C-06 |
| AC-12 | The contract holds on both apps | `LedgerContract` (43 tests) passes in `EventSourcedContractTest` and `CrudContractTest`; `EventSourcingContract` (32 tests) passes in `EventSourcedContractTest` | C-05 |
| AC-13 | Invalid requests are refused identically | S08-02 shows the same status and `error` on both apps for every case of its table; every error body has exactly three fields | C-05 |
| AC-14 | PostgreSQL parity | S08-10: the same bodies as memory mode; the database container starts healthy, the init script created the role and schema, the unique constraints exist | C-14 |
| AC-15 | Durability across a restart | after stop and start in jdbc mode the wallet, the events and the checkpoint are intact, `applied` and `duplicatesIgnored` are 0, the history has no duplicate row | C-15 |
| AC-16 | Constraints decide the races | four parallel copies of one command give one 201 and three 200 replays; parallel redeems never duplicate a version | C-15 |
| AC-17 | The CRUD flaws are real | `CrudFlawTest` passes (duplicate earns twice, stale version accepted, edit drifts, time travel 501, no lost update in memory) | C-16 |
| AC-18 | The lab guard and the loopback rules hold | flag off: 404 for every method before the guard; Host other than loopback: 403; POST without the header: 400; startup refusals name the property and never a value; no password in the process list or the log | C-17 |
| AC-19 | Plain tests need no Spring and no database | `bash scripts/test.sh eventsourced --tests '*PlainTest'` runs with no context, no socket, no database | C-18 |
| AC-20 | The dependency rule holds | `DependencyRulePlainTest` passes (15 tests) | C-18 |
| AC-21 | Counts match | the recount of declared and skipped tests equals the documents (437 distinct declared `@Test`, 480 declared executions, 30 database-gated) | C-19 |
| AC-22 | Both apps build and start on their ports | `build.sh all`, then `start.sh` for each: `status=UP` on 20801 and 20802 | C-04 |
| AC-23 | Dependencies resolve | Boot 4.0.0 and the four starters, the build-helper plugin, the PostgreSQL driver and HikariCP resolve; the shared contract folder is added to both builds | C-01, C-02, C-03 |
| AC-24 | The documents are consistent with the code | a spot check of pattern-to-class tables names real classes (C-20); every link target exists | C-20 |

The five scenarios of spec 4A for Week 08 map as follows: "balance 70 after replay" is AC-01, AC-02, S08-01; "duplicate event ignored" is AC-03 (the command) and AC-07 (the projector), S08-03 and S08-06; "stale version rejected" is AC-04 and AC-05, S08-04; "delayed projection visibly stale then catches up" is AC-06, S08-05; "rebuild projection and evolve the event schema without losing history" is AC-08 and AC-10, S08-07 and S08-09.

## 8. Acceptance matrix (requirement -> file -> scenario -> test -> evidence)

Every evidence cell is "pending: run on the Mac" (the output of the named scenario or test, to be saved under `.run/results/`).

| Requirement | Main files | Scenario | Test classes | Evidence |
|---|---|---|---|---|
| FR-01, FR-02, FR-05, FR-08 | `es: domain/WalletRules.java`, `WalletState.java`, `WalletEvent.java`, `PointsEarned.java`, `PointsRedeemed.java` | S08-01 | `WalletRulesPlainTest`, `WalletStatePlainTest`, `LedgerContract` | pending: run on the Mac |
| FR-03, FR-04, FR-16 | `es: web/CommandController.java`, `ApiJson.java`, `ApiExceptionHandler.java`; `crud: web/LedgerController.java` | S08-01, S08-02 | `ApiJsonPlainTest` (both apps), `ApiExceptionHandlerPlainTest`, `LedgerContract` | pending: run on the Mac |
| FR-06 | `es: application/WalletCommandHandler.java`, `CommandResult.java` | S08-03 | `WalletCommandHandlerPlainTest`, `EventSourcingContract` | pending: run on the Mac |
| FR-07 | `es: application/WalletCommandHandler.java`, `VersionConflictException.java` | S08-04 | `WalletCommandHandlerPlainTest`, `EventSourcingContract`, `InMemoryEventStorePlainTest` | pending: run on the Mac |
| FR-09, FR-10, FR-11 | `es: web/QueryController.java`, `application/WalletQueryService.java` | S08-01, S08-08 | `WalletQueryServicePlainTest`, `EventSourcingContract` | pending: run on the Mac |
| FR-12, FR-13, FR-14 | `es: web/QueryController.java`, `application/ProjectionService.java` | S08-05 | `EventSourcedBehaviourTest`, `LedgerContract` | pending: run on the Mac |
| FR-15, FR-17, FR-18 | `es: web/ApiExceptionHandler.java`, `config/ClockConfig.java` | S08-02 | `ApiExceptionHandlerPlainTest`, `LedgerContract` | pending: run on the Mac |
| FR-19 | `es: application/EventSerde.java` | S08-09 | `EventSerdePlainTest`, `EventSourcingContract` | pending: run on the Mac |
| FR-20 | `es: application/SnapshotService.java`, `WalletQueryService.java` | S08-08 | `SnapshotServicePlainTest`, `WalletQueryServicePlainTest`, `InMemoryStoresMiscPlainTest` | pending: run on the Mac |
| FR-21, FR-22 | `es: application/ProjectionService.java`, `ProjectionWorker.java`, `config/ProjectionWorkerLifecycle.java` | S08-05, S08-06 | `ProjectionServicePlainTest`, `ProjectionWorkerPlainTest` | pending: run on the Mac |
| FR-23 | `es: application/ReconciliationService.java` | S08-07 | `ReconciliationServicePlainTest`, `EventSourcingContract` | pending: run on the Mac |
| FR-24, FR-25, FR-26 | `es: web/LabGuard.java`, `LabGuardFilter.java`, `LabController.java`, `LegacyAppender.java`, `ProjectionFacade.java` | S08-02, S08-12 | `LabGuardPlainTest`, `EventSourcedLabOffTest`, `EventSourcedBehaviourTest` | pending: run on the Mac |
| FR-27, FR-32 | `crud: LedgerService.java`, `MemberAccount.java`, `TransactionRecord.java`, `LedgerRepository.java`, `web/LabController.java` | S08-01, S08-03, S08-04, S08-07 | `CrudFlawTest`, `LedgerServicePlainTest`, `CrudContractTest`, `CrudLabOffTest` | pending: run on the Mac |
| FR-28, FR-29, FR-30 | `es: adapter/memory/*`, `adapter/jdbc/*`, `resources/coinledger-schema.sql`, `config/MemoryWiring.java`, `JdbcWiring.java`; `compose.yaml`, `db/init/10-roles-and-schemas.sh` | S08-10 | `InMemoryEventStorePlainTest`, `InMemoryReadModelStorePlainTest`, `JdbcEventStoreAdapterTest`, `JdbcReadModelStoreAdapterTest`, `JdbcSnapshotAndCheckpointAdapterTest`, `EventSourcedJdbcBehaviourTest` | pending: run on the Mac (database) |
| FR-31 | the package layout of `es:` | none | `DependencyRulePlainTest` | pending: run on the Mac |
| FR-33 | `es: config/StartupChecks.java`, `CoinLedgerProperties.java`; `crud: config/StartupChecks.java` | S08-12 | `StartupChecksPlainTest` (both apps) | pending: run on the Mac |
| FR-34, FR-35 | `scripts/*.sh`, `scenarios/S08-01.sh` .. `S08-12.sh` | all | none (the scripts are exercised by the scenarios) | pending: run on the Mac |
| FR-36, FR-38 | `apps/*/pom.xml`, `contract/src/test/java/...` | S08-11 | all, `bash scripts/test.sh all` | pending: run on the Mac |
| FR-37 | `application.properties`, `compose.yaml`, `env.example`, `scripts/start.sh` | S08-12 | `StartupChecksPlainTest` | pending: run on the Mac |
| FR-39, FR-40 | the folder layout, `docs/` | none | none | pending: C-20 review |

## 9. Assumptions

| ID | Assumption | If it is wrong |
|---|---|---|
| AS-01 | Spring Boot 4.0.0, `spring-boot-starter-webmvc` and the three other starters resolve on the Mac (UNVERIFIED, C-01) | pin another Boot version in both poms after reading the first Maven error; known defects 7 and 27 |
| AS-02 | `build-helper-maven-plugin` 3.6.0 adds the shared contract folder to each app's test sources (UNVERIFIED, C-02) | copy the contract package into each app (loses the single source) |
| AS-03 | The PostgreSQL driver managed by the Boot BOM and HikariCP connect to PostgreSQL 16 on the Mac's ARM64 image (UNVERIFIED, C-03) | S08-10 and 30 tests stay unrun; known defect 9 |
| AS-04 | Jackson 3 keeps record component order when alphabetical sorting is off, and the strict reading features exist under the names the code uses (UNVERIFIED, known defect 23) | field-order assertions fail; one fix in `ApiJson` |
| AS-05 | One learner on one laptop: no load, a lab reset is not racing real traffic (known defect 21) | reset can land between a command's read and write |
| AS-06 | The Mac is Apple Silicon with bash 3.2, `ps`, `lsof` and `/dev/tcp` (known defect 16) | the scripts do not work under Windows Git Bash |
| AS-07 | Docker (with Compose v2) is available only for the database lab; everything else runs without it | S08-10 exits 2, 30 tests are skipped |
| AS-08 | The wall clock is monotone enough for `recordedAt` to be informational; no rule depends on it (known defect 15) | none: the version, not the time, orders events |
| AS-09 | A lab with a handful of events per member: replay and reconciliation are cheap (known defect 13) | reconciliation is the first thing to remove under load |
| AS-10 | The learner reads the PREDICTED labels as predictions: no number in this week was measured | fill the blank tables before trusting any |

## 10. Scope and non-goals

In scope: one aggregate (`Wallet`) with two event types; command handling with idempotency and optimistic concurrency; a CQRS read side with a pull-based projector, a checkpoint, held events, rebuild and reconciliation; snapshots; schema evolution by upcasting on read; time travel by version; two event-store adapters (memory, PostgreSQL); a deliberately flawed CRUD baseline behind the same contract; a guarded lab; scripts, scenarios and tests.

Out of scope, stated so nobody assumes them: authentication and authorisation (known defect 5); erasure and crypto-shredding (known defect 6); a transactional outbox, change-data-capture or a broker (Weeks 10 and 11; the projector pulls, known defect 4); several aggregates, sagas or process managers; multi-instance deployment, consumer groups or leader election (one projector, one process); a retention window for command ids (known defect 14); a downcast for old readers or a chain of upcasters longer than one step (known defect 11); an event-sourcing framework (the mechanism is written by hand on purpose); money (points only, `long`); any claim about throughput, latency or cost; any regulatory compliance claim. The week builds on the in-process event bus and idempotent consumers of Week 07 and is followed by the outbox and saga of Week 10 and the brokers of Week 11 (named here; see the [ROADMAP](../../00-foundation/ROADMAP.md)).

## 11. Open items that change a requirement

| Item | What would change |
|---|---|
| Known defect 1 (the domain is tiny) | if a real domain were this small, FR-14 and the whole read side would not be worth their cost; [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md) states the criteria |
| Known defects 7, 8, 22, 27 (UNVERIFIED build and PostgreSQL behaviour) | AC-14, AC-15, AC-16, AC-22 and AC-23 are the first to move after the first run on the Mac |
| Known defect 20 (silent worker failures) | NFR-08 would require exposing the failure count and the last error in `/lab/projection/status` |
| Known defect 26 (lab flag string versus Boolean) | FR-24 would require one reader of the flag, so that `yes` is refused at startup |
| Known defect 25 (`asOfVersion` 18-digit cap) | FR-11 would define a 404 for a numeric value that is too large |
| Known defect 6 (no erasure) | a privacy requirement would force crypto-shredding or redaction events and change INV-IMMUTABLE |
