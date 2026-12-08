# 04 - Concepts (Week 08, CoinLedger event-sourced loyalty wallet study guide)

Status: GENERATED / NOT EXECUTED. This is a study guide. Nothing below was compiled, started, tested or measured. Every number is hand-derived from the code or the brief,
or it is labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Anything that depends on Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3, the
`build-helper-maven-plugin`, the PostgreSQL JDBC driver, Docker, Maven resolution or a macOS tool is marked "verify on the Mac" with a check ID from
[17 Verification](17-VERIFICATION.md). Where a test class is named it is PREDICTED to pass, with the reasoning, and the text says when the prediction would be wrong. No
sentence says that event sourcing is better, faster or simpler than a CRUD ledger without stating the criterion, and no sentence claims a throughput or latency difference
between the two apps (brief section 10): the event-sourced app does more work per command (an event append plus an asynchronous projection), which is a PREDICTED direction
with a BLANK measurement table in [11 Performance](11-PERFORMANCE.md). The known defects are cited as "17 section 8 item N" ([17 Verification](17-VERIFICATION.md)).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [13 Questions](13-QUESTIONS.md) |
[16 Daily lessons](16-DAILY-LESSONS.md) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [22 Decision defence](22-DECISION-DEFENSE.md) |
[ADR index](adr/README.md) | [Architecture catalog](../../00-foundation/ARCHITECTURE_CATALOG.md) | [Week 07 README](../../week-07/README.md)

## How to use this guide

Each concept has up to five layers. Read them in order the first time; later jump to the layer you need.

| Layer | Purpose |
|---|---|
| In a kid's words | An everyday picture so the idea sticks before the vocabulary arrives |
| The pain | What goes wrong without the idea, shown in the code of the variant that lacks it (usually the CRUD baseline, `apps/crud`) |
| Precisely | The accurate technical statement, with the terms an interviewer expects |
| In CoinLedger | The exact classes, with the test or scenario that exercises them |
| When NOT to use it | The honest limit: where the idea becomes over-engineering (known defect 1, 17 section 8 item 1) |

The guide has three tiers. Each tier ends with worked examples (at least two per tier, here five or six each) that you can redo by hand. A hand-derived example is labelled
ILLUSTRATIVE; an example that needs the running system names the script to run on the Mac, and every measurement table is left BLANK for you to fill in.

| Tier | You can already | Concepts | Worked examples |
|---|---|---|---|
| Beginner | Read a Java record and call a URL with `curl` | Events and the notebook that is never erased, the aggregate and its version, state as a fold, commands versus events, CQRS in one picture, the command id as a cloakroom ticket | B1 to B5 |
| Intermediate | Read a Spring service and a SQL table | Optimistic concurrency with `expectedVersion` and the bounded retry, the order of checks, the pull-based projector and its checkpoint, duplicates and held events, snapshots, upcasting, time travel, rebuild and reconciliation, ports with two adapters, the dependency rule | I1 to I6 |
| Advanced | Reason about threads, transactions and failure | Why the PostgreSQL append takes an advisory lock, retry that re-decides, read-your-writes and staleness, the checkpoint and the held events across a restart, snapshot trust, schema chains and breaking changes, what immutability cannot do (erasure), when NOT to use event sourcing | A1 to A6 |

The story to keep in mind: member `M1` earns 100 points with command `c-0001`, which appends `EV-000001` at aggregate version 1 (`PointsEarned`), then redeems 30 with command
`c-0002`, which appends `EV-000002` at version 2 (`PointsRedeemed`). Replaying the two events gives balance 70 at version 2 (check C-06). The strongly consistent read
`GET /api/v1/members/M1/wallet` answers 70 at version 2 at once; the read model catches up asynchronously until `GET /api/v1/members/M1/balance` answers balance 70,
`asOfVersion` 2, `headVersion` 2, `stale` false. The SAME HTTP contract is built twice: an EVENT-SOURCED, CQRS application (`apps/eventsourced`, port 20801) and a deliberately
flawed CRUD LEDGER BASELINE (`apps/crud`, port 20802) whose flaws are pinned by `CrudFlawTest`. The week asks one question: what does an immutable event log buy and what
does it cost, when the visible behaviour of the happy path is identical?

All members, commands and balances are fictional. Ports (all 127.0.0.1): 20801 event-sourced app, 20802 CRUD baseline, 20805 PostgreSQL 16 (Compose project
`coinledger-w08`), used only by the event-sourced app in storage mode `jdbc` (property `coinledger.storage = memory | jdbc`, default `memory`). The only secret is the generated
database password: it lives in `.run/db-password`, travels as the environment variable `CL_DB_PASSWORD` for the single command that needs it, and is never written in a document.

## The two ledgers on one page

| | CRUD ledger baseline (`apps/crud`) | Event-sourced ledger (`apps/eventsourced`) |
|---|---|---|
| Picture | A piggy bank with a sticky note on the lid that says "70": you cross out the old number and write the new one | A receipt book glued shut page by page: "+100", "-30"; the total is what you get by adding the pages |
| What is stored | One mutable balance and one mutable list of transaction rows per member (`MemberAccount`, `TransactionRecord`) | An append-only list of immutable events with a per-member version (`StoredEvent`); everything else is derived |
| The balance is | a stored number, changed in place (`balance = balance + points`) | `fold(events)`: never stored as the truth; a snapshot or the read model are copies |
| History is | a mutable list (`/lab/edit-transaction` rewrites a row, the balance stays) | the log itself: nothing can be rewritten through the API |
| Same command twice | earns twice (no idempotency, pinned flaw 1) | second answer is a 200 replay with `Idempotent-Replay: true`, one event |
| Stale writer | `expectedVersion` validated and ignored (pinned flaw 2) | 409 `version_conflict` |
| Balance in the past | 501 `not_supported` (pinned flaw 4) | `?asOfVersion=N` replays the first N events |
| Reads | one consistent row, never stale | `/wallet` strong; `/balance` and `/history` from a read model that lags, with a `stale` flag |
| Repair after damage | detect drift (`/lab/consistency`), cannot say which side is right | reconcile against a full replay, then rebuild the read model |
| Cost | least code for this domain (known defect 1) | more structure: events, ports, serde, projector, checkpoint, snapshots, reconciliation |

The last row of each column is the honest one: for a domain this small the CRUD baseline is simpler; the lab shows the MECHANISM of event sourcing, not that it is the right
default (ADR [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md); scenario S08-11 measures lines of main code per app, PREDICTED direction only).

---

# Tier 1: Beginner

## 1.1 The notebook you never erase: events versus a stored balance

**In a kid's words.** You keep a piggy bank. One way: a sticky note on the lid with the total, and every time you add or spend you scratch out the old number and write a new
one. Another way: a notebook where you only ever add a new line: "Monday +100", "Tuesday -30". You never erase a line. To know how much you have, you add up the lines. The
notebook is slower to add up, but you can always say what you had last Monday, and nobody can quietly change Monday's line.

**The pain.** The baseline `LedgerService.append` does `account.addToBalance(signed)`; the comment in the file says "BASELINE FLAW: the balance is changed in place
(`balance = balance + points`); the old value is gone for ever". After `/lab/edit-transaction?member=M1&version=1&points=500` the history row says 500, the balance still says
70, and `/lab/consistency` reports "balance 70 differs from the signed sum of its history rows 470" (earned 500 minus redeemed 30). Nothing records which side is right.

**Precisely.** Event sourcing stores the sequence of facts that happened (events) as the source of truth and derives the current state by replaying them. The log is
append-only: existing events are never updated or deleted by the application. State is a function of the log: `state = fold(apply, empty, events)`. A stored balance (snapshot,
read model) is a cache of that fold and can always be recomputed.

**In CoinLedger.** The store port is `EventStore` (`append`, `loadStream`, `readAfter`, `currentVersion`, ...); the in-memory adapter `InMemoryEventStore` keeps a list, the
PostgreSQL adapter `JdbcEventStore` an `events` table. A stored row is the record `StoredEvent(position, eventId, memberId, version, schemaVersion, type, payload, commandId,
recordedAt)`. For the story, the two rows are: position 1, `EV-000001`, `M1`, version 1, schema 2, `PointsEarned`, payload `{"points":100,"reason":"UNSPECIFIED"}`, command
`c-0001`; position 2, `EV-000002`, `M1`, version 2, schema 2, `PointsRedeemed`, payload `{"points":30,"reason":"UNSPECIFIED"}`, command `c-0002`. Scenario S08-01 checks that
`/lab/events` holds exactly these two events.

**When NOT to use it.** If nobody will ever ask "what was it before", "who changed it" or "which event made it 70", a stored balance is cheaper and clearer (known defect 1).
The log also grows for ever (no deletion): see 3.7 for what immutability cannot do.

## 1.2 An event is a fact in the past tense

**In a kid's words.** "Ria earned 100 stars" is a fact; you cannot make it not have happened. "Please give Ria 100 stars" is a request; it may be refused (the teacher may say no).
The notebook holds only facts.

**The pain.** If you store requests, you cannot tell afterwards which ones were accepted. If you store the new balance, you lose why it changed.

**Precisely.** An event is immutable, named in the past tense, carries only what is needed to apply it, and was already validated when it was written. Applying an event must
never fail: validation belongs to the decision that produced it, not to the replay (otherwise history written under older rules could not be loaded).

**In CoinLedger.** The domain is `sealed interface WalletEvent permits PointsEarned, PointsRedeemed`; `record PointsEarned(long points, String reason)` and `record
PointsRedeemed(long points, String reason)` (the domain package imports nothing outside the JDK, enforced by `DependencyRulePlainTest.domainImportsNothingOutsideTheJdkAndItself`).
The event type on the wire and in the table is the text `PointsEarned` or `PointsRedeemed` (`EventSerde.TYPE_EARNED`, `TYPE_REDEEMED`); the payload is JSON in the schema of its
`schemaVersion` (see 2.6). `WalletState.apply` has a `switch` over the sealed type that adds or subtracts and never validates (tests: `WalletStatePlainTest`, 11 declared).

**When NOT to use it.** Do not name an event after a CRUD verb ("WalletUpdated"): it carries no meaning and forces every reader to diff the before and after. Two event types
are enough for a wallet; they would not be enough for a domain with rich rules.

## 1.3 The aggregate and its version: one page of the notebook per member

**In a kid's words.** Each child has their own page in the notebook. Lines on a page are numbered 1, 2, 3 and the numbers never skip. When a new line is written on Ria's page it
must be number 4 if the last line was number 3. That number is the version.

**The pain.** Without a version, two helpers who both looked at the page when it had three lines would both write "line 4"; there is no way to say one of them was working
from an old page.

**Precisely.** An aggregate is the unit of consistency: all events of one aggregate (here one member's wallet) are totally ordered by a version that starts at 1 and is
contiguous. The invariant of the wallet is "the balance is never below 0", and it is checked against the state of ONE aggregate, so no lock across members is needed in the
logical model. There is also a GLOBAL position over all members (the order in which events were stored); the event id `EV-` plus six digits comes from the global position,
the aggregate version is per member. Do not confuse them: positions drive the projector (2.3), versions drive concurrency control (2.1) and the read model.

**In CoinLedger.** `WalletState(memberId, balance, version)` is the aggregate state; `WalletState.empty("M1")` is balance 0 version 0. The store keeps `unique (member_id, version)`
in PostgreSQL, so a second event at the same version is impossible. `WalletQueryService.replayFrom` refuses a non-contiguous stream with a `StoreException`. In the story, M1's
events are positions 1 and 2 and versions 1 and 2; if a second member M2 earned between them, M2's first event would be position 2 (`EV-000002`) and version 1, and M1's redeem
would be position 3 (`EV-000003`) and version 2. After a rolled-back PostgreSQL transaction the position sequence can have a gap (17 section 8 item 3); versions never do.

**When NOT to use it.** A single huge aggregate becomes a bottleneck (every writer competes for one version). Make the aggregate as small as the invariant allows. Here the
invariant is per member, so the aggregate is one member.

## 1.4 State is a fold: replay the notebook

**In a kid's words.** To know how many stars Ria has, read the page from the top and keep a running total in your head: +100 (100), -30 (70). The running total after the last line
is the answer; the running total after line 1 is what she had then.

**The pain.** In the baseline, the answer "what did she have after line 1" does not exist; only the latest total does (501 `not_supported`).

**Precisely.** `fold` takes a start state and a list of events and applies them in order. Because apply is pure and total, replay is deterministic: the same events always give the
same state. That property is what makes time travel (2.7), rebuilds (2.8) and given-when-then tests easy.

**In CoinLedger.** `WalletState.rehydrate(memberId, from, events)` folds events onto `from` (an empty state or a snapshot). `WalletQueryService.currentState` loads the member's
head version, picks a usable snapshot (or the empty state) and folds the tail. The story by hand: empty (M1, 0, 0), apply `PointsEarned(100)` gives (M1, 100, 1), apply
`PointsRedeemed(30)` gives (M1, 70, 2).

**When NOT to use it.** Replay cost grows with the stream length. For a member with thousands of events add snapshots (2.5); for a stream that is queried far more than it is
written, add a read model (1.6).

## 1.5 Commands versus events: the request and the fact

**In a kid's words.** A child asks "can I spend 30 stars?" (a command). The teacher looks at the page, sees 100, says yes and writes "-30" on the page (an event). If the child asks to
spend 500, the teacher says no and writes nothing. Requests can be refused; facts cannot be un-written.

**The pain.** If the client wrote events directly there would be no place to enforce "the balance never goes below 0".

**Precisely.** A command expresses intent, is validated against the current state and is either rejected (an error, nothing stored) or accepted (one new event). The decision is a
pure function `decide(state, command) -> event | error`. The handler loads, decides, appends. The same decision function is used by both commands.

**In CoinLedger.** The commands are `POST /api/v1/members/{memberId}/earn` and `.../redeem` with body `{"commandId":"c-0002","points":30}` (plus optional `reason` and
`expectedVersion`). `WalletRules.decideEarn(state, points, reason)` returns `PointsEarned`; `WalletRules.decideRedeem` returns `PointsRedeemed` or throws
`InsufficientPointsException` when `points > balance`; both throw `InvalidPointsException` outside 1..1000000 (`WalletRulesPlainTest`, 16 declared). `WalletCommandHandler.handle`
is the loop that loads, checks, decides and appends; it returns `CommandResult(replay, event, balanceAfter)`, and `CommandController.respond` turns it into 201 or 200.

**When NOT to use it.** Splitting command and event for a form that only ever inserts rows is ceremony. It pays when decisions depend on state and must be checked atomically.

## 1.6 CQRS in one picture: the counter and the notice board

**In a kid's words.** At the bakery there is a counter where you place and pay for an order (the write side) and a big notice board in the street that shows what has been sold (the
read side). The baker updates the notice board a little after the sale. If you read the board one second after paying you may not see your order yet; if you ask at the counter you
always get the true answer. The board can be slightly out of date, and it says so ("updated up to sale number 12").

**The pain.** One model for both jobs forces a trade-off: shape the data for decisions (small, consistent) or for reading (wide, fast). A single mutable row cannot be both a write
guard and a rich, rebuildable view.

**Precisely.** CQRS (command query responsibility segregation) separates the model that handles writes from the model that serves reads. Reads of the read model are EVENTUALLY
consistent: the read model is behind the event store by the projection lag. A good API makes that visible. The question a client must ask is: "do I need to see my own write?"
If yes, use the strongly consistent read or poll until the read model has caught up.

**In CoinLedger.** `GET /wallet` (strong: snapshot plus tail events, never the read model) answers `{"memberId":"M1","balance":70,"version":2}` right after the redeem.
`GET /balance` (read model) answers `{"memberId":"M1","balance":100,"asOfVersion":1,"headVersion":2,"stale":true}` if the projector has not yet applied version 2, and
`{"memberId":"M1","balance":70,"asOfVersion":2,"headVersion":2,"stale":false}` afterwards. `/history` carries the same three fields plus the entries. `QueryController.balance`
reads the projection FIRST and the head AFTER, so `asOfVersion` can never exceed `headVersion`. The shared suites poll with a bound (`awaitProjection`, at most 5 seconds in
25 ms steps) instead of sleeping (17 section 8 item 18).

**When NOT to use it.** If every read must see every write and there is one table, CQRS adds a window of staleness for nothing. A client team must be told the contract
(`stale`); a surprise stale read is a support ticket.

## 1.7 The command id: the cloakroom ticket (idempotent commands)

**In a kid's words.** At the cloakroom you hand in your coat and get ticket 17. If you hand ticket 17 in twice by mistake you still get exactly one coat back. If a clumsy friend
tries to use ticket 17 to collect a different coat, the attendant says "that ticket belongs to something else".

**The pain.** A mobile client times out and retries `earn 100`. Without a key the server cannot tell a retry from a second earn: the baseline earns twice (S08-03: balance 200
after two earns of 100 with the same `commandId`).

**Precisely.** An idempotent command carries a client-chosen key. The server remembers (member, key) with the effect. The same key with the same content is a REPLAY: the
original answer again, nothing new stored. The same key with different content is a CONFLICT: the key was already used for another command.

**In CoinLedger.** `commandId` matches `^[A-Za-z0-9_-]{1,64}$` and is stored in the event (`StoredEvent.commandId`). `WalletCommandHandler.replayOrConflict` compares the stored event's
type and points with the new request: equal gives `CommandResult(replay=true, ...)` (HTTP 200 with header `Idempotent-Replay: true` and the SAME body, the balance AT THE ORIGINAL
VERSION, not today's), different gives `CommandConflictException` (409 `command_conflict`). The store also enforces `unique (member_id, command_id)`: a race between lookup and
append is answered `Duplicate` and handled as a replay (`WalletCommandHandlerPlainTest.aRaceBetweenLookupAndAppendIsAnsweredAsAReplay`). The key is per member: the same
`commandId` on two members is two commands (17 section 8 item 14).

**When NOT to use it.** The dedupe set grows for ever in the event table (no retention window, item 14). A non-repeatable side effect (sending a one-time code) must not be
disguised as idempotent. Never reuse a command id for a different intent.

## Beginner worked examples

### B1. Replay the story by hand (ILLUSTRATIVE)

Start `M1` with no events. Fill in the table, then check it against the code (`WalletState.apply`, `WalletRules`).

| Step | Command (member M1) | Decision | Event stored (position, id, version) | State after (balance, version) |
|---|---|---|---|---|
| 0 | none | | none | (0, 0) |
| 1 | `earn`, `c-0001`, points 100 | accepted (earn never fails on balance) | 1, `EV-000001`, 1, `PointsEarned(100, "UNSPECIFIED")` | (100, 1) |
| 2 | `redeem`, `c-0002`, points 30 | 30 <= 100, accepted | 2, `EV-000002`, 2, `PointsRedeemed(30, "UNSPECIFIED")` | (70, 2) |
| 3 | `redeem`, `c-0003`, points 500 | 500 > 70: `InsufficientPointsException`, 422 `insufficient_points` | none | (70, 2) |
| 4 | `earn`, `c-0004`, points 0 | `InvalidPointsException` before anything else, 422 `invalid_points` | none | (70, 2) |

A failed command stores nothing (`WalletCommandHandlerPlainTest.aRedeemAboveTheBalanceIsRefusedAndStoresNothing`, PREDICTED to pass): the notebook only holds accepted facts.

### B2. Read the two HTTP answers field by field (ILLUSTRATIVE)

Request 1: `POST /api/v1/members/M1/earn` with `Content-Type: application/json` and body `{"commandId":"c-0001","points":100}`. PREDICTED answer, 201:

```json
{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}
```

Request 2: `POST /api/v1/members/M1/redeem`, body `{"commandId":"c-0002","points":30}`. PREDICTED answer, 201: `{"memberId":"M1","eventId":"EV-000002","version":2,"type":"PointsRedeemed","points":30,"balance":70}`.

Questions to answer before you read on. (a) Which field is `balance` the balance of: before or after this event? (After: `CommandResult.balanceAfter`.) (b) Where does `EV-000002` come
from? (The GLOBAL position 2 padded to six digits; `String.format(Locale.ROOT, "EV-%06d", position)`.) (c) What would the order of the properties be if a JSON library sorted them
alphabetically? (Wrong: the contract fixes the declaration order, and the shared suite `LedgerContract` checks the field order of every body; the exact Jackson 3 behaviour is "verify on the Mac", check C-05.)
(d) What does a body `{"commandId":"c-0002","points":"30"}` answer? (400 `invalid_request`: a string is not a number.)

### B3. Command or event, fact or request (ILLUSTRATIVE)

Classify each item and say who may refuse it.

| Item | Command or event? | Can be refused? | Where in the code |
|---|---|---|---|
| "redeem 30 for M1, command c-0002" | command | yes (422, 404, 409) | `WalletCommandHandler.redeem` |
| `PointsRedeemed(30, "UNSPECIFIED")` | event | no, it already happened | `domain.PointsRedeemed` |
| `POST /lab/append-legacy?member=M1&type=PointsEarned&amount=50` | a lab command that stores a SCHEMA v1 event | yes (422 for too many points, 400 for a bad id) | `LegacyAppender.append` |
| `GET /wallet` | query | no, it only reads | `QueryController.wallet` |
| `POST /lab/projection/rebuild` | an operation on the read model, not on the log | no | `ProjectionService.rebuild` |
| "balance is now 70" | neither: a derived value | not applicable | `WalletState`, `WalletView` |

### B4. Stale or not: the three reads right after the redeem (ILLUSTRATIVE)

Assume the projector worker is paused (`POST /lab/projection/pause`, header `X-CoinLedger-Lab: 1`) after the earn was projected, then the redeem is written. Fill in the three reads.

| Read | balance | version fields | stale |
|---|---|---|---|
| `GET /wallet` (strong) | 70 | `version` 2 | not part of this body |
| `GET /balance` (read model) | 100 | `asOfVersion` 1, `headVersion` 2 | true |
| `GET /lab/projection/status` | n/a | `checkpoint` 1, `headPosition` 2, `lagEvents` 1 | n/a |

After `POST /lab/projection/resume` (or one `POST /lab/projection/step`) the balance read becomes 70, `asOfVersion` 2, `stale` false, and `lagEvents` 0. This is scenario S08-05
Part A in miniature (17 assertions, predicted). The prediction would be wrong if the worker was not really paused: `ProjectionWorker.pause` waits (bounded, 2 seconds) for a pass that is
already running, so once it returns no later pass can start.

### B5. The same command twice, on both apps (ILLUSTRATIVE)

Send `{"commandId":"c-0001","points":100}` to `/api/v1/members/M1/earn` twice on each app, then read `/wallet`.

| | Event-sourced (20801) | CRUD baseline (20802) |
|---|---|---|
| First answer | 201, `EV-000001`, version 1, balance 100 | 201, `TX-000001`, version 1, balance 100 |
| Second answer | 200 with header `Idempotent-Replay: true`, the SAME body (`EV-000001`, version 1, balance 100) | 201, `TX-000002`, version 2, balance 200 |
| `/wallet` afterwards | balance 100, version 1 | balance 200, version 2 |
| Events or rows stored | 1 | 2 |

The baseline sends the transaction id in the field named `eventId` (the shared contract checks the pattern `^(EV|TX)-[0-9]{6}$`). `CrudFlawTest.flaw1TheSameCommandIdTwiceEarnsTwiceAndNeverReplays`
pins the right-hand column; it must never be "fixed".

---

# Tier 2: Intermediate

## 2.1 Optimistic concurrency: expectedVersion, the conflict and the bounded retry

**In a kid's words.** Two helpers each read Ria's page when it had two lines. Both want to write line 3. The first helper writes it. The second helper's pen stops: "the page already has a
line 3, you were looking at an old page". The second helper may re-read the page and try again, but no more than three times, and if the child told the helper "write line 3 ONLY if the page has
two lines", the helper must not retry on their own: the child has to look again.

**The pain.** Without a version check two parallel redeems of 60 from a balance of 100 could both pass the check "60 <= 100" and leave -20. A lock around every member serialises
everything; no check at all breaks the invariant.

**Precisely.** Optimistic concurrency does not lock while deciding. The writer remembers the version it read and asks the store to append "at version v+1 only if the stream is still at
v". If another writer got there first the append is refused (a Conflict) and the writer re-reads and decides again. The client can state its own belief with `expectedVersion`: then a
mismatch is the CLIENT's stale knowledge and goes back to it as 409 `version_conflict`; without it the server retries on the client's behalf, a bounded number of times.

**In CoinLedger.** `WalletCommandHandler.MAX_ATTEMPTS = 3` attempts IN TOTAL (the first try plus two retries). Each attempt calls `query.currentState`, then `events.append(memberId,
state.version(), newEvent)`. `AppendOutcome` is sealed: `Appended`, `Duplicate`, `Conflict(actualVersion)`. With `expectedVersion` given and the store reporting `Conflict`, the handler
throws `VersionConflictException(actual)` at once (no retry); without it, it loops; after the third conflict it throws `VersionConflictException(lastConflictVersion)`. The 409 message
names the current version (`ApiJson.versionConflictMessage`). Tests: `WalletCommandHandlerPlainTest.theRetryIsBoundedAtThreeAttemptsInTotal`, `...withAnExpectedVersionAConflictGoesBackToTheClientWithoutRetry`,
`...aRetryDecidesAgainOnFreshStateSoTheBalanceNeverGoesNegative` (a fake store that conflicts N times); the black-box version is `EventSourcingContract.parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`
and scenario S08-04 (check C-08). All PREDICTED to pass, none executed.

**When NOT to use it.** Under heavy contention on ONE stream optimistic retries waste work and a client can still see a 409 after three attempts (so clients must retry; the contract says
so). Highly contended counters want a different design (batching, sharding the aggregate, a queue per stream).

## 2.2 The order of checks (and why replay is judged first)

The order is part of the HTTP contract and is identical for both commands; the web layer does the first two, the handler does the rest.

| # | Check | Failure | Where |
|---|---|---|---|
| 1 | media type must be `application/json` in UTF-8 | 415 `unsupported_media_type` | `ApiJson.requireJsonUtf8` in `CommandController.parse` |
| 2 | JSON shape, types, id and reason patterns, `expectedVersion` type, member id | 400 `invalid_request` | `ApiJson` helpers and `WalletRules.valid*` |
| 3 | `points` outside 1..1000000 | 422 `invalid_points` | `WalletRules.requirePointsInRange` (first line of `handle`) |
| 4 | `redeem` for a member with no events | 404 `member_not_found` | `handle` (state version 0) |
| 5 | command replay by (member, commandId): same type and points is a replay, otherwise | 200 replay, or 409 `command_conflict` | `replayOrConflict` |
| 6 | `expectedVersion` different from the current version | 409 `version_conflict` | `handle` |
| 7 | domain rule: `redeem` above the balance | 422 `insufficient_points` | `WalletRules.decideRedeem` |

Why replay (5) comes before the version check (6) and the domain rule (7): a retry of an already applied command must be recognised even if the stream has moved on since (another event) or
the balance would no longer allow it. A replay of `c-0002` after the balance dropped to 0 still answers 200 with the original body. This is pinned by
`EventSourcingContract.aReplayIsJudgedBeforeTheVersionCheckAndBeforeTheDomainRule` and `WalletCommandHandlerPlainTest.aReplayStillWorksWithAStaleExpectedVersionBecauseTheReplayCheckComesFirst`.
Check 4 (member) also comes before check 6: `theMemberCheckComesBeforeTheVersionCheck`. The retry loop repeats checks 4 to 7 on fresh state.

**When NOT to use it.** The order is a contract; changing it is a breaking API change (ADR [ADR-004](adr/ADR-004-idempotent-commands-by-command-id.md)). Do not "optimise" it.

## 2.3 The pull-based projector and its checkpoint

**In a kid's words.** The baker's helper walks to the order book every few moments and asks "what is new after the last line I copied?" He keeps a bookmark at the last line copied. He
copies the new lines onto the notice board, moves the bookmark and goes back to sleep. If he falls asleep for a minute the board is a minute old, but nothing is lost: the bookmark says
where to resume.

**The pain.** If the write path also updated the read model in the same step, a slow or broken read model would make every command slow or fail, and a bug in the read model would corrupt
the only copy of the truth. A push from the writer also loses events when the reader is down.

**Precisely.** A projector is a consumer that turns events into a read model. A PULL projector reads "everything after my checkpoint" from the store; the checkpoint (the global position
of the last event it processed) is persisted, so it resumes after a restart. Delivery is at-least-once, so the projection step must be idempotent per (member, version). The cost: lag up
to the poll interval plus processing time, and no event is pushed (17 section 8 item 4; the transactional outbox is Week 10).

**In CoinLedger.** `ProjectionWorker` is a daemon thread (`coinledger-projection`) that loops: if not paused call `ProjectionService.step(batch)`, then sleep `coinledger.projection.poll-ms`
(default 100, range 10..5000; batch default 100, range 1..1000). `step(max)` reads `events.readAfter(checkpoint, max)`, delivers each event in order and, in a `finally`, moves the
checkpoint (`CheckpointStore`, name `wallet-projection`) to the position of the last event delivered. ONE `ReentrantLock` serialises step, deliver, rebuild, status and reset, so the worker
thread, the lab endpoints and the tests never interleave. In `manual` mode no thread exists; `POST /lab/projection/step?max=N` runs one pass, also while paused. The projector never reads the
store beyond the event it was given: the balance after an event is the previous projected balance plus or minus its points. Tests: `ProjectionServicePlainTest` (23), `ProjectionWorkerPlainTest`
(13, no sleeps: `runOnce` and an iteration hook).

**When NOT to use it.** Polling latency is a floor for freshness: a use case that needs a read within a few milliseconds of the write should use the strong read, or a push design (outbox,
change-data-capture) that this week does not build. Polling an empty table is also a cost at scale.

## 2.4 Duplicates and out-of-order events at the projector, and the held map

**In a kid's words.** The helper copies line 5 of Ria's page before he has copied line 4 (somebody handed him the pages in the wrong order). He cannot write line 5 on the board yet, because the
total would be wrong. He puts line 5 in his pocket and waits. When line 4 arrives he copies 4, then takes 5 out of his pocket and copies it. If somebody hands him line 3 again he says "I already
have that" and ignores it.

**The pain.** If the projector blindly applied whatever arrives, a duplicate would double-count (balance 200) and an out-of-order event would compute a wrong running total. The primary key of the
read model is only the last line of defence (a second row at (member, version) is refused with a `StoreException`, never silently overwritten).

**Precisely.** Per member and per version: an event whose version is not above the last projected version is a DUPLICATE (ignored, counted); an event whose version is exactly last+1 is APPLIED
(then any held events that are now next are drained); an event that skips ahead is HELD in memory (counted) until its predecessors are applied. The rule makes the projection idempotent and
tolerant of any delivery order.

**In CoinLedger.** `ProjectionService.deliverLocked` implements the rule and returns `DeliveryOutcome` (`APPLIED`, `DUPLICATE_IGNORED`, `HELD_OUT_OF_ORDER`); `drainHeld` applies the next held
versions and drops stale ones. The lab endpoint `POST /lab/projection/inject?eventId=EV-000003` delivers a stored event directly, ignoring the checkpoint order, and does NOT move the
checkpoint. Therefore a later `step` re-reads the injected events and counts them as `DUPLICATE_IGNORED` (known, the tests account for it). Held events live in memory only and are dropped by
`rebuild` (they are read again from the store): 17 section 8 item 12. Scenario S08-06 (31 assertions) and `EventSourcingContract.injectedDuplicateAndOutOfOrderEventsAreHandledAndTheReadModelEqualsTheReplay`
(check C-10); see worked example I3.

**When NOT to use it.** The held map is unbounded in principle. A real projector needs a bound and an alarm for "held for too long" (a missing event is a bug, not a delay). Holding is the wrong
tool when the store itself already guarantees gapless order (a single partition read); here the PostgreSQL append lock gives that for the poller, and the hold exists for the lab and for brokers.

## 2.5 Snapshots: a bookmark in the notebook, never the notebook

**In a kid's words.** Adding up a page with 5,000 lines every time is slow. So every five lines you write on a sticky note: "after line 5 the total was 50". Next time you start from the sticky
note and add only the lines after it. If you lose the sticky note you can still add up the whole page. If the sticky note has a wrong number on it, though, every answer built on it is wrong until
somebody checks the page.

**The pain.** Replaying a long stream on every command gets slower with every event. But a snapshot that is trusted blindly turns a cache into a second, unaudited source of truth.

**Precisely.** A snapshot stores (member, version, balance). Loading is "snapshot plus the events after its version". A snapshot is an optimisation: deleting every snapshot must not change any
answer; a wrong snapshot is a defect that only a replay can find.

**In CoinLedger.** `SnapshotService.maybeSnapshot(state)` saves a snapshot when `snapshotEvery > 0` and `version % snapshotEvery == 0` (property `coinledger.snapshot.every`, default 5, range 0..1000,
0 = off). It runs AFTER the durable append and swallows any failure, only counting it (`SnapshotServicePlainTest`, `WalletCommandHandlerPlainTest.aFailingSnapshotSaveNeverFailsTheCommand`): a broken
snapshot store must not turn a stored, successful command into an error. `WalletQueryService.usableSnapshot(member, limit)` uses a snapshot only when `1 <= snapshot.version <= limit` (the head for
`currentState`; `min(head, requested)` for `stateAsOf`); an unreadable snapshot (a `StoreException`) is skipped and the stream is replayed. `SnapshotService.take` and `WalletQueryService.fullReplay`
never go through an existing snapshot. A snapshot is validated only by the version check and by reconciliation, NOT on every load (17 section 8 item 10), and a snapshot corrupted through the lab can be
copied forward at the next interval until reconciliation or a delete notices it (item 19; worked example A4). Scenario S08-08 (37 assertions, check C-12) and the lab endpoints `snapshot`, `snapshot/take`,
`snapshot/corrupt`, `snapshot/delete`.

**When NOT to use it.** A snapshot is premature when streams are short: for the wallet, an interval of 5 is an exhibition value chosen to make snapshots visible, not a recommendation. Measure replay
cost first (the table in [11 Performance](11-PERFORMANCE.md) is BLANK).

## 2.6 Event schema evolution: old notes stay as written, the reader translates

**In a kid's words.** Years ago the notebook said "gave 20 stars" in one column. Now the teacher writes "gave 20 stars, reason: homework" with a second column. The old lines are not rewritten (you do
not erase history). The reader just knows that an old line without a reason means "reason: LEGACY" and treats it that way.

**The pain.** Rewriting stored events to a new shape (a data migration) breaks the promise that the log is immutable, can fail half way and cannot be undone. Refusing to read old events would lose
history.

**Precisely.** Events are immutable but their shape changes. UPCASTING converts an old stored shape into the current shape ON READ, in a chain (v1 to v2, v2 to v3, ...). The stored row is never rewritten.
The domain sees only the current shape. A change that cannot be expressed as a conversion (a split of meaning) needs a NEW event type instead.

**In CoinLedger.** Schema v1 (only written through the lab): `PointsEarned {"points":N}`, `PointsRedeemed {"amount":N}`. Schema v2 (current, written by commands): `{"points":N,"reason":"..."}` for both.
`EventSerde.toDomain` upcasts v1 to v2: `PointsEarned` gets reason `LEGACY`; `PointsRedeemed` gets `points` = `amount` (a field rename) and reason `LEGACY`. It is strict: an unknown event type, a schema
below 1 or above `CURRENT_SCHEMA` (2), a duplicate, missing or extra field, a non-integral or out-of-range number all throw `UnknownEventException` ("guessing at an unreadable fact would corrupt every
balance computed from it"). `EventSerdePlainTest` has 25 declared tests. `POST /lab/append-legacy?member=M1&type=PointsRedeemed&amount=20` stores the v1 row through the NORMAL append path (so it obeys the
version check, the unique constraints and the invariant: a legacy redeem above the balance is 422 `insufficient_points`); `/lab/events` shows the RAW payload with `schemaVersion` 1 and the field `amount`;
`/history` shows reason `LEGACY`; a rebuilt projection includes it and the stored rows are byte-for-byte unchanged (scenario S08-09, 30 assertions, check C-13). Only ONE upcast step exists; a multi-step
chain, a breaking change and a downcast for old readers are not built (17 section 8 item 11).

**When NOT to use it.** Upcasters accumulate: every old shape must be supported for as long as its rows exist. If the history is short and can be migrated safely and verifiably offline, a one-off
migration may cost less; the cost is the loss of the promise that rows never change. ADR [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md).

## 2.7 Time travel: the balance as of version N

**In a kid's words.** "How many stars did Ria have after line 1?" Put your finger on line 1 and add up from the top to there. The notebook can answer any past question; the sticky note with only the
latest total cannot.

**The pain.** The baseline can only answer the present: `GET /wallet?asOfVersion=1` is 501 `not_supported` (`CrudFlawTest.flaw4TimeTravelIsNotSupported`).

**Precisely.** Because state is a fold, the state at version N is the fold of the first N events. No extra storage is needed. The version is per aggregate, so the question is "as of version N of THIS member",
not "as of a date" (a time-based query would need `recordedAt` to be authoritative, and it is informational only: 17 section 8 item 15).

**In CoinLedger.** `GET /api/v1/members/M1/wallet?asOfVersion=N` calls `WalletQueryService.stateAsOf`: N=0 gives balance 0 version 0 for an existing member; N above the head is 404 `version_not_found`; a value
that is not 1..18 digits is 400 `invalid_request` (a number of 19 or more digits answers 400 instead of 404: 17 section 8 item 25); an unknown member is 404 `member_not_found`. A snapshot is used only when
its version is not above the requested version. The story: `asOfVersion=1` answers balance 100 version 1; `asOfVersion=0` answers balance 0 version 0; `asOfVersion=2` answers balance 70 version 2
(scenario S08-01, `EventSourcingContract.timeTravelAnswersTheWalletAsOfEveryVersion`). ADR [ADR-013](adr/ADR-013-time-travel-queries-as-of-version.md).

**When NOT to use it.** Time travel over a very long stream replays from the nearest usable snapshot at or below N; without snapshots it is O(N). It is also not an audit trail by itself: nothing here
records WHO wrote an event (no authentication, 17 section 8 item 5).

## 2.8 Rebuild and reconciliation: prove the copy, then redo the copy

**In a kid's words.** Somebody scribbles on the notice board and writes "999" where it should say "70". The baker's helper compares the board with the notebook, finds the line that does not add up and says
"the board is wrong, not the notebook". Then he wipes the board and copies the notebook onto it again from line 1.

**The pain.** In the baseline, `/lab/consistency` can say "balance 70 differs from the rows 470" but cannot say which one is right; there is no notebook to rebuild from.

**Precisely.** Reconciliation compares derived data with the source of truth: replay every stream in full (never through a snapshot) and compare the read model and the snapshot with the replay. A read model
that is merely BEHIND is not a problem (lagging); one that disagrees at the head version is. A rebuild clears the derived data and replays the whole log, restoring it.

**In CoinLedger.** `ReconciliationService.reconcile` (lab `GET /lab/reconcile`) reports per member: `headVersion`, `replayBalance`, `projectionVersion`, `projectionBalance`, `lagging`, `snapshotVersion`,
`snapshotBalance`, `ok`, `problems`. Problems (each adds a text and sets `ok` false): projection at the head with a balance different from the replay; history rows that do not add up to the projection balance
(rows above the wallet's version are ignored); a snapshot whose balance differs from the replay at the snapshot's own version; a snapshot version above the head; a projection version above the head; a stream
that cannot be replayed. It reads the derived data BEFORE the stream so that a live projector can only be behind, never ahead, which prevents false alarms. `POST /lab/projection/rebuild` runs
`ProjectionService.rebuild`: under the projector lock it clears the read model, the checkpoint and the held events, replays the store in batches of `coinledger.projection.batch` and counts one rebuild; the
answer is `{"replayed":N,"members":M}`. Cost: reconcile replays every stream in full (O(total events), fine for a lab, wrong for load: 17 section 8 item 13) and a rebuild pauses projection because it holds the
lock (item 12). Scenario S08-07 (31 assertions, check C-11). ADR [ADR-008](adr/ADR-008-projection-rebuild-and-reconciliation.md).

**When NOT to use it.** Reconciliation is a diagnostic, not a guarantee: it is only as good as the replay logic itself. A rebuild of a big read model is an operation with downtime or a shadow copy in real
systems; here it is a lab button.

## 2.9 Ports and adapters: the same event store with two plugs

**In a kid's words.** The notebook has a standard socket on the side. You can plug in the quick pencil case (memory) or the filing cabinet in the next room (PostgreSQL). The teacher writes to the socket and
never needs to know which one is plugged in.

**The pain.** If the business code talked to PostgreSQL directly, every test would need a database and a change of store would touch the rules.

**Precisely.** A port is an interface owned by the inner code; an adapter implements it for one technology. The dependency rule points inward: the domain knows nothing, the application knows the domain and the
ports, adapters know ports, the web layer and the configuration may know everything. Wiring is the one place that names an adapter.

**In CoinLedger.** Ports in `com.senior.coinledger.application.port`: `EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore` (all may throw the unchecked `StoreException`; the web layer maps it to 500
`internal_error`). Adapters: `adapter.memory` (`InMemoryEventStore`, `InMemorySnapshotStore`, `InMemoryReadModelStore`, `InMemoryCheckpointStore`; one lock per store, no sleeps, deterministic) and
`adapter.jdbc` (`JdbcEventStore`, `JdbcSnapshotStore`, `JdbcReadModelStore`, `JdbcCheckpointStore`, `JdbcSchema`, `JdbcSupport`). `coinledger.storage` selects exactly one set (`MemoryWiring` or `JdbcWiring`);
`ServiceWiring` builds the plain service classes, which carry no Spring annotation. `DependencyRulePlainTest` (15 declared, plain JUnit reading the source files, no ArchUnit) fails when the domain imports
anything outside the JDK, when `application` imports Spring (Jackson only in `EventSerde`), when ports or domain mention jdbc, or when a class outside `config` and the adapters references an adapter. The
jdbc adapters may use Spring's `jdbc`, `transaction`, `dao` and `core.io` packages and (only `JdbcSchema`) `InitializingBean`, a deliberate whitelist. ADR [ADR-011](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md).

**When NOT to use it.** A port with one adapter is indirection. Here it earns its keep twice: plain tests run with the memory adapter and no database, and the PostgreSQL adapter must reproduce the memory
adapter's semantics (positions from 1, contiguous versions, Duplicate answered before Conflict) which the shared adapter tests check (PostgreSQL-gated, 30 tests in total skipped without `CL_DB_PASSWORD`).

## Intermediate worked examples

### I1. Two writers race (ILLUSTRATIVE, by hand)

`M1` is at version 2, balance 70. Writers A and B both read that state and each send `redeem 50`.

| Case | Request of A | Request of B | Result of B | Why |
|---|---|---|---|---|
| (a) with `expectedVersion` 2, A first | `{"commandId":"a-1","points":50,"expectedVersion":2}`: 201, version 3, balance 20 | same with `"commandId":"b-1"` | 409 `version_conflict`, message names version 3 | check 6: expected 2 differs from the current 3; checked BEFORE the domain rule |
| (b) without `expectedVersion`, B loses the append race | 201, version 3, balance 20 | `{"commandId":"b-1","points":50}`: attempt 1 gets `Conflict(3)`, reloads, attempt 2 sees balance 20 | 422 `insufficient_points` | the retry RE-DECIDES on fresh state; the invariant holds |
| (c) without `expectedVersion`, B arrives after A (no race) | 201, version 3 | sees version 3 balance 20 on its first load | 422 `insufficient_points` | same answer as (b): the race is invisible to the client |
| (d) three conflicts in a row on B | n/a | attempts 1, 2, 3 all `Conflict` | 409 `version_conflict` | `MAX_ATTEMPTS = 3`; the client may retry |

Expected facts: the stored versions are 1, 2, 3 (contiguous), the replay of the stored events gives 20. In the baseline (flaw 2) a stale `expectedVersion` is simply accepted, and (flaw 5) the per-member
`synchronized` still prevents a lost update in memory: the baseline's weakness here is the missing history and version check, not a data race (17 section 8 item 2). Scenario S08-04 runs the 12-parallel version.

### I2. A projector pass with a checkpoint (ILLUSTRATIVE)

The store holds five events (global positions 1..5): position 1 is M1 v1, 2 is M2 v1, 3 is M1 v2, 4 is M1 v3, 5 is M2 v2. The checkpoint starts at 0. Run `step(2)` repeatedly.

| Call | Reads (`readAfter(checkpoint, 2)`) | Delivered | Result (`applied`, `heldOutOfOrder`, `duplicatesIgnored`, `checkpoint`, `headPosition`) |
|---|---|---|---|
| 1 | positions 1, 2 | M1 v1 applied, M2 v1 applied | 2, 0, 0, 2, 5 |
| 2 | positions 3, 4 | M1 v2, M1 v3 applied | 2, 0, 0, 4, 5 |
| 3 | position 5 | M2 v2 applied | 1, 0, 0, 5, 5 |
| 4 | nothing | nothing | 0, 0, 0, 5, 5 |

`lagEvents` is `max(0, headPosition - checkpoint)`: 5, 3, 1, 0 before calls 1 to 4 respectively. Two members interleave without disturbing each other because the rule is per member and per version
(`ProjectionServicePlainTest.interleavedMembersAreProjectedIndependently`). A new projector object over the same checkpoint store resumes at 5 and applies nothing again
(`aNewProjectorResumesFromTheStoredCheckpointWithoutReapplying`). PREDICTED to pass.

### I3. Duplicate and out-of-order delivery by hand (ILLUSTRATIVE; scenario S08-06)

Paused projector; M1 earns 100 (`c-0001`, `EV-000001`), redeems 30 (`c-0002`, `EV-000002`), earns 50 (`c-0003`, `EV-000003`). The read model is empty and the checkpoint is 0. Then inject in a hostile order.

| Step | Call | `lastVersion` before | Rule | Outcome | Read-model balance | Counters afterwards |
|---|---|---|---|---|---|---|
| 1 | inject `EV-000003` (version 3) | 0 | 3 is neither <= 0 nor == 1: held | `HELD_OUT_OF_ORDER` | none (0) | `outOfOrderHeld` 1, `heldNow` 1 |
| 2 | inject `EV-000001` (version 1) | 0 | == 0+1: apply; drain looks for version 2: missing | `APPLIED` | 100 | `applied` 1, `heldNow` 1 |
| 3 | inject `EV-000002` (version 2) | 1 | == 1+1: apply; drain finds the held version 3 and applies it | `APPLIED` | 70, then 120 | `applied` 3, `heldNow` 0 |
| 4 | inject `EV-000001` again | 3 | 1 <= 3 | `DUPLICATE_IGNORED` | 120 | `duplicatesIgnored` 1 |

Final counters PREDICTED: `applied` 3, `duplicatesIgnored` 1, `outOfOrderHeld` 1, `heldNow` 0; the checkpoint is STILL 0 and `headPosition` 3, so `lagEvents` is 3 (injected events do not move the checkpoint). If you now
call `step`, it reads positions 1..3 and counts three more duplicates (`duplicatesIgnored` 4) and moves the checkpoint to 3. That is why S08-06 never steps or resumes afterwards. The read model equals the replay
(balance 120, version 3) and `/lab/reconcile` is consistent. Wrong if: the held event was applied before its predecessor (the rule `version == lastVersion + 1` would be broken).

### I4. Snapshot plus tail, with the interval 5 (ILLUSTRATIVE)

`M1` earns 10 points seven times (`c-1` .. `c-7`): versions 1..7, balances 10..70. `coinledger.snapshot.every` is 5.

| Question | Snapshot used? | Events loaded | Result |
|---|---|---|---|
| Which snapshots exist after the seventh command? | one: version 5, balance 50, saved when the fifth command reached `version % 5 == 0` (it REPLACES an earlier one at the next multiple) | n/a | n/a |
| `currentState` for the eighth command (head 7) | yes: 5 <= 7, start (50, 5) | versions 6 and 7 (2 events instead of 7) | (70, 7) |
| `stateAsOf(3)` (`?asOfVersion=3`) | no: snapshot 5 > min(7, 3) = 3 | versions 1..3 | (30, 3) |
| `stateAsOf(6)` | yes: 5 <= 6 | version 6 only (tail limited by the requested version) | (60, 6) |
| After `POST /lab/snapshot/delete?member=all` then `currentState` | no snapshot | all 7 | (70, 7): the same answer |

The last row is the optimisation principle: deleting every snapshot changes no answer (`EventSourcingContract.takingAndDeletingSnapshotsChangesNoAnswer`). PREDICTED to pass.

### I5. Upcast a mixed stream (ILLUSTRATIVE; scenario S08-09)

Stored stream of `M1` (the raw rows never change):

| Version | Raw `schemaVersion` | Raw payload | Upcast domain event | Balance after |
|---|---|---|---|---|
| 1 | 2 | `{"points":100,"reason":"UNSPECIFIED"}` (type `PointsEarned`) | `PointsEarned(100, "UNSPECIFIED")` | 100 |
| 2 | 2 | `{"points":30,"reason":"UNSPECIFIED"}` (`PointsRedeemed`) | `PointsRedeemed(30, "UNSPECIFIED")` | 70 |
| 3 | 1 | `{"points":50}` (`PointsEarned`, from `append-legacy ... amount=50`) | `PointsEarned(50, "LEGACY")` | 120 |
| 4 | 1 | `{"amount":20}` (`PointsRedeemed`, `amount=20`) | `PointsRedeemed(20, "LEGACY")` | 100 |

Wallet answer: balance 100, version 4. History reasons in order: `UNSPECIFIED`, `UNSPECIFIED`, `LEGACY`, `LEGACY`. `/lab/events` shows rows 3 and 4 with `schemaVersion` 1 and the old field names. After
`POST /lab/projection/rebuild` all four are in the read model and the rows are unchanged. Edge cases to predict: a legacy `PointsEarned` payload `{"points":50,"amount":5}` is refused by `requireExactFields` (unexpected set of
fields); a stored `schemaVersion` 3 is refused (`UnknownEventException`); a legacy redeem of 200 at balance 120 is refused by the lab with 422 `insufficient_points` before anything is stored.

### I6. Reconcile, corrupt, rebuild (ILLUSTRATIVE; scenario S08-07)

Story state: M1 at version 2, balance 70, projection caught up. Fill in the report for each situation.

| Situation | `lagging` | `ok` | Problems (PREDICTED) |
|---|---|---|---|
| Caught up | false | true | none; `consistent` true |
| `POST /lab/projection/corrupt?member=M1&balance=999` | false | false | "projection balance 999 differs from the replay balance 70 at head version 2" and "history rows add up to 70 but the projection balance is 999"; `consistent` false |
| After `POST /lab/projection/rebuild` (answer `{"replayed":2,"members":1}`) | false | true | none; history rows unchanged |
| Projector paused, a third event written (head 3, projection at 2) | true | true | none: a lagging projection is not a problem |
| Paused as above AND the wallet balance corrupted to 999 | true | false | only the history check fires ("history rows add up to 70 but ... 999"): the balance-at-head check does not apply while lagging |

The last row shows why the checks are layered: no single comparison catches everything. Contrast with the baseline: after `POST /lab/edit-transaction?member=M1&version=1&points=500` the `/lab/consistency`
answer lists "member M1: balance 70 differs from the signed sum of its history rows 470" but nothing can say whether 70 or 500 is the truth. PREDICTED; verify on the Mac (check C-11, C-16).

---

# Tier 3: Advanced

## 3.1 Why the PostgreSQL append takes an advisory lock (commit order versus position order)

**In a kid's words.** Two clerks write numbered tickets at the same time. Clerk 1 takes ticket number 7 but is slow to hand it in; clerk 2 takes number 8 and hands it in at once. The helper who
checks "anything new after the last ticket I saw?" sees 8, bookmarks 8 and goes away. Ticket 7 arrives later and is never looked at, because the bookmark is already past it. The fix: only one
clerk writes at a time, so tickets always arrive in number order.

**The pain.** A pull projector that polls `position > checkpoint` can skip an event whose transaction commits late. The skipped event is in the log but never reaches the read model, silently.

**Precisely.** A database sequence hands out numbers at the time of `nextval`, NOT at commit time; commit order can differ from sequence order. For a poller that uses "greater than the last position
seen" as its cursor, visible order must equal position order. Options: (1) serialise appenders so commit order equals position order (this lab); (2) read with a safety margin and re-read recent positions
(complex); (3) use a log with gapless, ordered, commit-time offsets (Week 11, brokers); (4) transactional outbox (Week 10).

**In CoinLedger.** `JdbcEventStore.appendInTransaction` first runs `SELECT pg_advisory_xact_lock(8008)` (transaction-scoped, released at commit or rollback), then looks up the command (Duplicate), compares the
current version (Conflict), takes the next position from `event_position_seq` and inserts. The constraints `unique (member_id, version)` and `unique (member_id, command_id)` remain the AUTHORITATIVE guards even if the lock
were removed: a unique violation rolls the transaction back (a PostgreSQL transaction that hit an error is aborted and cannot be queried), so the translation happens OUTSIDE it: `append` catches
`DuplicateKeyException` and calls `resolveViolation`, which reads again and answers `Duplicate` or `Conflict`. `reset()` takes the same lock, truncates every table in a fixed lock order and restarts the sequence with
`setval(..., false)`. Cost: ONE writer at a time for ALL members, a throughput ceiling and correct (17 section 8 item 3); a rolled-back transaction leaves a position gap, harmless to the projector but visible in
event ids; the runtime behaviour was only read, never executed (items 9 and 22). Tests: `JdbcEventStoreAdapterTest` (11), `EventSourcedJdbcBehaviourTest` (5), scenario S08-10 (51 assertions), checks C-14 and C-15, all
PostgreSQL-gated and UNVERIFIED. ADR [ADR-012](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md).

**When NOT to use it.** A single global lock is wrong for load. If write throughput matters, per-stream optimistic concurrency alone (no global lock) plus a projector that tolerates late commits (or an outbox) is
the direction; the cost is more complexity at the reader.

## 3.2 A retry that re-decides: invariants under contention

**In a kid's words.** If the page changed while you were writing, you do not just write your old line again. You look at the page again and ask "does my request still make sense?". If the balance is now
too small, you say no.

**The pain.** A blind retry of the append (same event, new version) would write "-50" onto a balance of 20. The invariant would be broken by the retry itself.

**Precisely.** The retry unit is the whole decision, not the write. Each attempt reloads state, re-evaluates the command against it and appends at the freshly read version. Bounded attempts make worst-case latency
finite; exhaustion is reported honestly (409) rather than looping.

**In CoinLedger.** The `for (attempt = 1; attempt <= MAX_ATTEMPTS; attempt++)` loop in `WalletCommandHandler.handle` re-reads `query.currentState` and re-runs `findByCommand` each time, so a command that was
applied by a concurrent request with the same id turns into a replay on the next pass. Twelve parallel redeems of 30 from a balance of 100 with no `expectedVersion` can therefore succeed at most `floor(100/30) = 3`
times; every other request ends 422 `insufficient_points` (it saw a balance below 30) or 409 `version_conflict` (it lost three append races); the balance never goes below 0 and the versions stay contiguous
(scenario S08-04 part 2, `EventSourcingContract.parallelRedeemsWithoutExpectedVersionKeepTheInvariantAndContiguousVersionsInTheStore`). The exact split between 422 and 409 is timing dependent and NOT asserted.
`LegacyAppender` has its own 3-attempt loop for the lab.

**When NOT to use it.** If the command is not safely re-decidable (a side effect already happened outside the store), a blind re-run is dangerous; the idempotency key is the protection. Retrying on conflict is no
substitute for a design where hot streams are avoided.

## 3.3 Read-your-writes and the staleness contract

**In a kid's words.** After you pay at the counter you look at the notice board, and it does not show your order yet. You are not angry, because the board says "updated up to sale 12" and your sale is 13.

**The pain.** A client that writes and immediately reads the read model sees its own write missing and concludes the write failed, retries (a duplicate if there is no command id) or shows the user the wrong number.

**Precisely.** Read-your-writes is a client-visible guarantee. Event-sourced CQRS gives it only on the strong path (rebuild from events) and offers `asOfVersion` / `headVersion` / `stale` so the client can
detect and handle lag. The command response already carries the balance after the event, so a client rarely needs to read at all.

**In CoinLedger.** The command answer contains `version` and `balance` after the event. `/wallet` replays (snapshot plus tail) and is strong. `/balance` and `/history` come from the read model; `stale` is `asOfVersion <
headVersion`; a member with events but nothing projected yet answers balance 0, `asOfVersion` 0, `stale` true. `history` computes `asOfVersion` from its own rows so entries and the number always describe the same
state. Known defect 18 (17 section 8) states the design decision. The black-box suites never sleep: they call `awaitProjection(member, version)` which polls `/balance` for at most 5 seconds in 25 ms steps and fails
with the last body. ADR [ADR-005](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md).

**When NOT to use it.** If the product cannot tolerate any staleness on a read that a human acts on (a balance shown right before a payment), serve that read from the strong path and accept its cost.

## 3.4 The checkpoint, held events and a restart

**In a kid's words.** If the helper goes home and a new helper arrives, the new helper opens the bookmark and carries on from there. But the sticky notes in the old helper's pocket (held lines) went home with him.
That is fine: the new helper will meet those lines again from the notebook, because they were after the bookmark.

**The pain.** If the checkpoint were kept in memory only, a restart would re-apply everything (duplicates, unless the projection is idempotent) or skip things. If held events were persisted without care, a restart
could apply them twice.

**Precisely.** At-least-once delivery plus an idempotent projection step equals effectively-once. The checkpoint can safely lag behind the read model (a re-delivery is ignored as a duplicate) but must NEVER run ahead
of it (an event would be lost). Hence `step` sets the checkpoint in a `finally` to the position of the last event DELIVERED, so a failing delivery still leaves the delivered prefix covered, and a re-delivery of the failed
event is the only thing left to do.

**In CoinLedger.** In jdbc mode the read model and the checkpoint are tables (`wallet_view`, `history_view`, `projector_checkpoint`), so after a stop and a start the wallet, the events and the checkpoint are intact and the
new process's in-memory counters start at 0 (scenario S08-10 predicts `applied` 0 and `duplicatesIgnored` 0 after the restart, and no duplicate history row; UNVERIFIED, C-15). Held events are in memory only: after a restart they
are read again from the store through the checkpoint, which is correct for the poller but NOT for events that were only injected through the lab (17 section 8 item 12). `ProjectionServicePlainTest.aFailingEventStopsThePassButTheCheckpointKeepsTheDeliveredPrefix`
and `...rebuildDropsHeldEventsBecauseTheyAreReadAgainFromTheStore` pin the two behaviours. ADR [ADR-006](adr/ADR-006-pull-based-projector-with-checkpoint.md) and
[ADR-007](adr/ADR-007-duplicate-and-out-of-order-events-at-the-projector.md).

**When NOT to use it.** With a broker that guarantees per-partition order, holding is rarely needed; with one that does not, an unbounded in-memory map is a memory leak waiting for a missing event.

## 3.5 Snapshot trust: a cache that can lie

**In a kid's words.** The sticky note says "50" but the page really adds up to 40. Every time you start from the sticky note and add the next lines, your answers are 10 too high. At the next "every fifth line" you write a
NEW sticky note starting from your wrong total, so the mistake is now written down twice.

**The pain.** Defects 10 and 19 (17 section 8): a snapshot is only validated by the version check and by reconciliation, and the automatic snapshot writer builds the next snapshot from the CURRENT state, which trusts
the existing snapshot. A snapshot corrupted through the lab can be copied forward.

**Precisely.** Any derived store that feeds decisions must have an independent check. Here the independent check is a FULL replay (`ReconciliationService`, `SnapshotService.take`, `WalletQueryService.fullReplay`), which never reads a snapshot. The automatic path (`maybeSnapshot(state)`) uses the state the command already computed, so it inherits a bad starting snapshot.

**In CoinLedger.** `SnapshotService.take` (and the lab `POST /lab/snapshot/take`) replaces a snapshot from a full replay, so it HEALS; `POST /lab/snapshot/delete` also heals; the automatic path does not. The scenario S08-08
deliberately does NOT assert the wallet while a corrupted snapshot sits at the head version, because the strong read trusts it: that is exactly why reconcile exists. See worked example A4 for the arithmetic.

**When NOT to use it.** Do not snapshot without a way to verify and drop snapshots. A production design would validate a snapshot on a schedule, checksum it, or take it from a replay only.

## 3.6 Operations: reset as a critical section, the silent worker and the cost of a rebuild

**In a kid's words.** The caretaker is allowed to wipe the notice board, but only when the helper is standing still, otherwise the helper writes an old line onto the new empty board. While the board is being rebuilt the
helper cannot copy anything new.

**The pain.** A projector pass that had already passed the pause check could read old events, write an old read model or set the checkpoint to an old position AFTER the stores were cleared; the position counter
restarts at 1, so the projector would then skip the first events of the new world.

**Precisely.** Operations that touch several stores need one critical section with the writer of derived data. A background worker that swallows its failures needs an exposed failure signal.

**In CoinLedger.** `LabController.reset` pauses the worker (a bounded wait for a running pass), then `ProjectionService.resetAll(Runnable)` clears events, snapshots, read model and checkpoint and then the held events and counters
inside the projector lock, then resumes the worker. It does NOT block concurrent commands: a command racing a reset may land on either side (17 section 8 item 21; the lab is for one operator). `ProjectionWorker.runOnce`
counts a failing pass in `failures()` and keeps polling, but the failure count is not exposed in the lab status, and `rebuild()` increments `applied`, so `applied` is not a count of distinct events (item 20). A rebuild holds the
projector lock for the whole replay, so projection pauses (item 12).

**When NOT to use it.** A reset endpoint is a lab tool; in production the equivalent is a controlled rebuild into a new table and a switch. A worker without a visible failure counter is an incident you will find from a user.

## 3.7 What immutability cannot do (and what this project does not build)

**In a kid's words.** If a line in the notebook must disappear (a family asks to forget their data), you cannot erase it: it is glued. You would have to put a black marker over the child's name inside a sealed line, or write the
name in a code only the family holds the key to and throw the key away. This notebook does neither.

**The pain / precisely.** The log is append-only. A right-to-erasure request cannot be met by deleting rows; the standard approaches (crypto-shredding of personal data in the payload, a redaction event) are not built (17 section 8 item 6).
Also not built: authentication and authorisation (item 5; the lab guard is not authentication), a retention window for command ids (item 14), `recordedAt` from the event instead of the application clock (item 15), an outbox or
change-data-capture for pushing events (item 4), multi-step upcast chains and downcasts (item 11). The design makes an immutable, replayable history POSSIBLE; whether that satisfies a particular legal requirement is not
claimed here and is not decided by code.

**In CoinLedger.** Personal data never appears in the fixture (`M1`, a points value and a reason of up to 40 characters from a restricted alphabet), but a real payload field would stay forever. [12 Security](12-SECURITY.md) lists the
threat model; [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) lists the triggers to change.

**When NOT to use it.** If the data is subject to deletion rights and you cannot keep personal data out of the payload, an immutable log is a liability. That alone can be the deciding reason for NOT using event sourcing.

## 3.8 When NOT to use event sourcing, and what the CRUD baseline honestly shows

**In a kid's words.** Do not buy a filing cabinet and hire a clerk to keep a list of three things.

**The pain.** Events, ports, an upcast chain, a projector with a checkpoint, snapshots and reconciliation are a lot of structure for a wallet with two event types (17 section 8 item 1). The baseline needs the least code for the same
HTTP contract (PREDICTED direction, measured by `wc -l` in scenario S08-11, no performance claim).

**Precisely.** Decide by criteria, not by taste.

| Criterion | Points toward CRUD | Points toward event sourcing | Where this lab shows it |
|---|---|---|---|
| Need to answer "what was it" or "why is it" | rarely or never | often, for audit-like questions or support | `asOfVersion`, `/history`, `/lab/events` |
| Retried or duplicated commands (clients, queues) | rare, side effects are naturally repeatable | common, money-like effects | S08-03 |
| Concurrent writers on one record | few, a database row lock is enough | several, conflicts must be explicit | S08-04, `expectedVersion` |
| Read shape differs from write shape, or read load dominates | no | yes | CQRS, S08-05 |
| Schema changes to stored facts over years | stored rows can be migrated | history must stay as written | S08-09 |
| Data subject to erasure | yes | needs crypto-shredding, not built | 3.7 |
| Team experience and operational capacity | small, no capacity for a projector and rebuilds | has capacity | 17 section 8 items 1, 4, 12, 13 |

The CRUD baseline is NOT a straw man about data races: in memory it has no lost update because of the per-member `synchronized` block (`CrudFlawTest.flaw5ParallelEarnsLoseNoUpdateInMemoryBecauseOfTheLockNotBecauseOfTheDesign`). A database
CRUD ledger without a row lock or a version column WOULD lose updates; the baseline cannot show that (17 section 8 item 2). What it does show is the missing history, idempotency, version check and audit. ADR
[ADR-001](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md) and [ADR-016](adr/ADR-016-when-not-to-use-event-sourcing.md).

**When NOT to use it.** (This section IS the limit.) A prediction that would be wrong: if your team never asks a history question and never retries commands, the CRUD ledger is cheaper in code, in operations and in cognitive load,
and no event-sourcing benefit appears.

## 3.9 Testing event-sourced code: given, when, then

**In a kid's words.** Tell the teacher what is already written on the page (given), tell her what the child asks (when), and check what she writes or says (then). You never need the notice board or the cabinet to test the teacher.

**Precisely.** Decisions are pure (`state + command -> event or error`), so the test fixture is a list of events: given these events, when this command, then this event (or this error and nothing stored). Replay tests prove that
folding the events gives the expected state; adapter contract tests prove that each adapter keeps the port's semantics; black-box contract suites prove that two implementations obey one HTTP contract.

**In CoinLedger.** Plain tests (no Spring, no socket, no database): `WalletRulesPlainTest` (16), `WalletStatePlainTest` (11), `WalletCommandHandlerPlainTest` (31, with a fake store that conflicts N times and one that hides a lookup to
simulate a race), `ProjectionServicePlainTest` (23). Database-gated tests end with `AdapterTest` or `JdbcBehaviourTest` and are skipped without `CL_DB_PASSWORD` and an open 127.0.0.1:20805. The shared suites `LedgerContract` (43,
both apps) and `EventSourcingContract` (32, event-sourced app only) are black-box. [10 Testing](10-TESTING.md) recounts every class; ADR
[ADR-015](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md). All tests are PREDICTED to pass, none was executed (check C-18, C-19).

**When NOT to use it.** Given-when-then of events hides integration problems (the real store, the real clock, the real HTTP layer): keep the black-box suites too.

## Advanced worked examples

### A1. The commit-order hazard, step by step (ILLUSTRATIVE, hand-derived; PostgreSQL behaviour UNVERIFIED)

Assume a version of the append WITHOUT the advisory lock, two members writing at the same time, the checkpoint at 6.

| Time | Transaction T1 (M1) | Transaction T2 (M2) | Projector |
|---|---|---|---|
| t1 | `nextval` returns 7 | | |
| t2 | | `nextval` returns 8, insert, COMMIT | |
| t3 | | | `readAfter(6, 100)` sees position 8 only; applies it; checkpoint becomes 8 |
| t4 | insert at position 7, COMMIT | | |
| t5 | | | `readAfter(8, 100)`: position 7 is not greater than 8; it is never read |

Result: M1's event 7 is in the log and never in the read model; `/balance` stays stale for ever. Reconcile would show M1 as `lagging` true but `ok` true (a lagging projection is deliberately not a problem), so the lag check and `lagEvents` are what an operator must watch; a rebuild fixes it. With the lock, T2 cannot reach `nextval` until
T1 has committed, so t2 happens after t4 and the positions commit in order. With the unique constraints but no lock, concurrent appends to ONE member are still safe (only one can insert version v+1), but the projector skip remains. Wrong if: the
projector reads with a margin or the store hands out gapless commit-time offsets.

### A2. Enumerate the outcomes of 12 parallel redeems (ILLUSTRATIVE)

Setup: `M1` has one event, an earn of 100 (version 1, balance 100). Twelve clients send `redeem 30` at once with distinct command ids and no `expectedVersion`. Let k be the number of successes.

| k | Final balance | Final version | Possible? |
|---|---|---|---|
| 0, 1 or 2 | 100, 70 or 40 | 1, 2 or 3 | PREDICTED impossible (argument below) |
| 3 | 10 | 4 | the only consistent outcome: each success is a 30-point step |
| 4 or more | negative | | impossible: after three successes the balance is 10 and a fourth redeem of 30 is refused by the domain rule |

The argument for "exactly 3" (hand-derived from `WalletCommandHandler.handle`, UNVERIFIED until run). A request ends 409 only after THREE conflicts, and every conflict means another request appended to the stream after this request loaded it.
With k successes in total a request can have at most k conflicts, so for k below 3 no request can end 409. Every request therefore ends 201 or 422. A request ends 422 only when it saw a balance below 30, and a balance below 30 needs three
successes (100 to 10). So if k is below 3 no request can end 422 either, every request would have to succeed, and twelve successes are forbidden by the invariant: hence k is 3. The scenario asserts only the weaker facts "at most 3 succeed", the balance is non-negative, the versions are
contiguous 1..n and the replay of the stored events equals the reported balance; it does NOT assert the 422/409 split among the nine others, which is timing dependent (a request that lost three races is 409, one that arrived late is 422).

Rules to verify: k never exceeds 3 (the invariant); final version = 1 + k; every non-success is 422 `insufficient_points` or 409 `version_conflict`, never 500. The prediction would be wrong if the retry did not re-read the state (a blind retry would let a
fourth success through), or if a request were refused for a reason outside the loop (for example a 500 from a store failure). PREDICTED; verify on the Mac (checks C-08, C-05).

### A3. Rebuild with a held event and the counter that lies (ILLUSTRATIVE; known defect 20)

Start from I3 after step 3: counters `applied` 3, `outOfOrderHeld` 1, `duplicatesIgnored` 1, `rebuilds` 0, `heldNow` 0, checkpoint 0. Run `POST /lab/projection/rebuild`.

| Action inside `rebuild()` | Effect |
|---|---|
| `readModel.clear()`, checkpoint set to 0, `held.clear()` | wallet and history rows gone; nothing held |
| replay batch 1 (`rebuildBatch` = `coinledger.projection.batch`, default 100) | positions 1..3 delivered in order: all three `APPLIED` |
| in the `finally`: checkpoint set to the last cursor | checkpoint 3 |
| `rebuilds++`, answer `{"replayed":3,"members":1}` | |

Counters afterwards (PREDICTED): `applied` 6 (3 from before plus 3 from the rebuild: the counter is NOT a count of distinct events), `rebuilds` 1, `duplicatesIgnored` 1, `outOfOrderHeld` 1, `heldNow` 0, `lagEvents` 0. The read model equals the replay (balance 120, version
3) and the checkpoint is repaired. Note what changed compared with I3: the checkpoint is now 3 although nothing was "stepped": the rebuild repairs the lab-induced gap between the injected events and the checkpoint.

### A4. A corrupted snapshot copied forward (ILLUSTRATIVE; known defects 10 and 19)

`M1` earns 10 points ten times (versions 1..10) with `coinledger.snapshot.every` 5. After version 5 a correct snapshot exists: (5, 50). Corrupt it: `POST /lab/snapshot/corrupt?member=M1&balance=999` makes it (5, 999) with its version kept.

| Step | What the code does | Result (PREDICTED) |
|---|---|---|
| Command 6 (earn 10) | `currentState`: snapshot version 5 <= head 5, start (999, 5), tail empty; decide; append v6; state after (1009, 6) | 201, version 6, balance 1009: WRONG (true replay: 60) |
| Commands 7 to 9 | each starts from the same snapshot (999, 5) plus the tail | balances 1019, 1029, 1039: wrong |
| Command 10 | state after (1049, 10); `maybeSnapshot` (10 % 5 == 0) SAVES snapshot (10, 1049) | the wrong total is now copied forward |
| `GET /lab/reconcile` | full replay: balance at v10 is 100; the snapshot says 1049 at version 10; the read model, built from the events (not the snapshot), says 100 | member `ok` false: "snapshot balance 1049 differs from the replay balance 100 at snapshot version 10"; `consistent` false |
| `POST /lab/snapshot/delete?member=all` | next `currentState` replays all ten | balance 100: healed (or `POST /lab/snapshot/take` which uses a full replay) |

Lessons: the strong `/wallet` and the command answer trusted the snapshot; the read model (`/balance`) was right because the projector never reads snapshots; a decision (a redeem of 1000 at the true balance 100) would have been ACCEPTED by the aggregate because it
decided on the wrong state. Reconciliation found it only by replaying. Criterion for a fix (not built): take snapshots from a full replay only, or verify a snapshot against the replay on a schedule, accepting the cost of an O(N) check.

### A5. Decide for five products (ILLUSTRATIVE; opinions with stated criteria, not measurements)

For each product choose CRUD or event sourcing using the criteria table of 3.8 and say when your answer would be wrong.

| Product | PREDICTED recommendation | Reason | Wrong if |
|---|---|---|---|
| Loyalty wallet for one coffee shop, 300 members, no complaints about missing points | CRUD | no history question, no concurrent writers worth the structure | support starts asking "which event made it 70" regularly |
| Wallet of a retailer with disputes, retried mobile commands and several back-office writers | event sourcing is worth evaluating | idempotency, history and conflicts are daily needs | the volume is tiny and disputes are rare |
| Product catalogue (name, price) edited by two people | CRUD | no invariant across edits, no history need | price history becomes a legal or analytical need |
| Order lifecycle with many consumers that react to each state change | event sourcing or CRUD plus outbox | consumers need the facts; Week 10 covers the outbox | only one consumer exists and it can poll a table |
| User profile with personal data under deletion rights | CRUD (or event sourcing only with crypto-shredding, not built here) | immutable log versus erasure (3.7) | the personal data can be kept out of the payload |

### A6. Add a schema v3 on paper (ILLUSTRATIVE)

Requirement: rename the field `reason` to `category` and add a numeric `channel`. List what changes, in order, and what must NOT change.

1. Write the v2-to-v3 step in `EventSerde.toDomain` (the comment "To add schema 3: add a step that turns the version-2 shape into the version-3 shape and chain it here" marks the place): v1 goes v1 to v2 to v3, v2 goes v2 to v3, v3 is read as it is.
2. Raise `CURRENT_SCHEMA` to 3 and change `toNew` to write v3 with a deterministic field order written by hand (the code writes `points` then `reason` without relying on a mapper setting).
3. Change the domain records (`PointsEarned`, `PointsRedeemed`) and every place that reads `reason` (`ProjectionService.reasonOf`, `HistoryEntry`, the web layer's `history` body: that is an API change, [13 Questions](13-QUESTIONS.md) asks you to defend whether to version the API too).
4. Tests: add upcast cases to `EventSerdePlainTest` for v1, v2 and v3, an unknown version 4 refused, and an `EventSourcingContract` case with a v2 row read as v3; keep every existing test of the v1-to-v2 step.
5. Must NOT change: any stored row; the event ids; the aggregate versions; the position order. A reader that is still on v2 would reject a v3 row (`schema version above current`): a downcast or a staged rollout is needed and is not built (17 section 8 item 11).
6. If the meaning splits (a redeem becomes two kinds), upcasting is not enough: introduce a NEW event type and keep old ones readable (ADR [ADR-010](adr/ADR-010-event-schema-evolution-with-upcasters.md)).

---

## Common misconceptions

| Misconception | Reality in CoinLedger |
|---|---|
| "Event sourcing means eventual consistency everywhere" | No: the write side and `/wallet` are strongly consistent; only the read model (`/balance`, `/history`) lags, and says so |
| "The event store is the read model" | The store answers "what happened" in order; the read model is a derived table that can be thrown away and rebuilt |
| "A snapshot is a backup of the state" | It is a cache; deleting every snapshot changes no answer, and a wrong one can make answers wrong (items 10, 19) |
| "Events can be edited when the schema changes" | Rows never change; the reader upcasts |
| "The version is the position" | Version is per member, contiguous; position is global and the source of the event id |
| "A duplicate command is an error" | It is a normal case: 200 with `Idempotent-Replay: true` and the original body |
| "Optimistic concurrency means no retries" | Without `expectedVersion` the server retries (3 attempts in total) and RE-DECIDES; with it the conflict goes to the client |
| "CRUD loses updates, event sourcing does not" | The baseline here has no lost update in memory (per-member lock); the real differences are history, idempotency, version check, audit |
| "Event sourcing is faster" | Not claimed anywhere: a command does MORE work (append plus asynchronous projection); the measurement table in [11 Performance](11-PERFORMANCE.md) is BLANK |
| "Immutable means compliant" | Not claimed: the design makes immutable history possible; erasure is not built (item 6) |
| "A held event is lost on restart" | It is re-read from the store through the checkpoint; only lab-injected events are not (item 12) |

## Concept-to-class map (for the documentation spot check, C-20)

| Concept | Main classes (package `com.senior.coinledger...`) | Main tests |
|---|---|---|
| Event, aggregate state, rules | `domain.WalletEvent`, `PointsEarned`, `PointsRedeemed`, `WalletState`, `WalletRules`, `InvalidPointsException`, `InsufficientPointsException` | `WalletStatePlainTest`, `WalletRulesPlainTest` |
| Command handling, idempotency, concurrency | `application.WalletCommandHandler`, `CommandResult`, `CommandConflictException`, `VersionConflictException`, `MemberNotFoundException`, `web.CommandController` | `WalletCommandHandlerPlainTest`, `EventSourcingContract` |
| Strong queries and time travel | `application.WalletQueryService`, `web.QueryController` | `WalletQueryServicePlainTest`, `EventSourcingContract` |
| Read model and projector | `application.ProjectionService`, `ProjectionWorker`, `DeliveryOutcome`, `StepResult`, `RebuildResult`, `ProjectionStatus`, `port.ReadModelStore`, `port.CheckpointStore` | `ProjectionServicePlainTest`, `ProjectionWorkerPlainTest` |
| Snapshots | `application.SnapshotService`, `port.SnapshotStore`, `port.Snapshot` | `SnapshotServicePlainTest` |
| Schema evolution | `application.EventSerde`, `UnknownEventException`, `web.LegacyAppender` | `EventSerdePlainTest` |
| Reconciliation | `application.ReconciliationService`, `ReconcileReport` | `ReconciliationServicePlainTest` |
| Ports and adapters | `application.port.EventStore` and the other ports, `adapter.memory.*`, `adapter.jdbc.*`, `config.MemoryWiring`, `JdbcWiring`, `ServiceWiring` | `InMemoryEventStorePlainTest`, `JdbcEventStoreAdapterTest`, `DependencyRulePlainTest` |
| Lab guard and startup safety | `web.LabGuard`, `LabGuardFilter`, `web.LabController`, `config.StartupChecks`, `config.CoinLedgerProperties` | `LabGuardPlainTest`, `StartupChecksPlainTest`, `EventSourcedLabOffTest` |
| CRUD baseline and its pinned flaws | `crud.LedgerService`, `MemberAccount`, `TransactionRecord`, `LedgerRepository`, `crud.web.LedgerController` | `CrudFlawTest`, `LedgerServicePlainTest` |

## What this project does not demonstrate

- Authentication, authorisation and an audit of WHO wrote an event (17 section 8 item 5).
- Erasure of personal data from an immutable log (item 6).
- A push of events to other systems: the transactional outbox is Week 10, brokers are Week 11 (the in-process event bus and idempotent consumers of Week 07 are the earlier step; see [Week 07 README](../../week-07/README.md)).
- A multi-step upcast chain, a breaking schema change and a downcast (item 11).
- A throughput or latency comparison between the two apps (brief section 10): BLANK tables only.
- Multiple writers across several application instances (the lab runs one instance per app; the PostgreSQL constraints are what would protect several, UNVERIFIED).
- Behaviour on a real cloud database, a managed event store or a broker: see [14 Cloud mapping](14-CLOUD-MAPPING.md) and [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

## Where to go next

[05 Notes](05-NOTES.md) has the cheat sheets and formulas; [06 Code walkthrough](06-CODE-WALKTHROUGH.md) the class-by-class tour; [09 Scenarios](09-SCENARIOS.md) the twelve labs; [13 Questions](13-QUESTIONS.md) the interview questions;
[16 Daily lessons](16-DAILY-LESSONS.md) the six-day plan; [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) for the sizing vocabulary used in [19 Capacity planning](19-CAPACITY-PLANNING.md).
