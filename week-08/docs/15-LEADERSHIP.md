# 15 - Technical leadership (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. This document turns the Week 08 laboratory (an event-sourced, CQRS loyalty wallet with a pull-based projector, snapshots and event upcasting, built beside a deliberately flawed CRUD ledger behind the same HTTP contract) into leadership material: who needs what from the design, what is a rule and what is a judgment, ownership of an event schema that can never be edited, fitness functions, the decision of whether to use event sourcing at all, how to communicate that decision and its costs (including the uncomfortable ones: an eventually consistent balance, no erasure), delegation, estimation, review, risks and incident communication. Nothing was run. The team, the loyalty programme, the people and every number of effort, time or cost below are FICTIONAL and labelled ILLUSTRATIVE or ASSUMPTION; PREDICTED means derived from the code by reading; nothing is a benchmark, a staffing recommendation or a promise. Commands or behaviour that depend on macOS, Maven resolution, build-helper-maven-plugin, the PostgreSQL driver, Docker, Spring Boot 4.0.0, Spring 7, Tomcat 11 or Jackson 3 are "verify on the Mac". Known defects are cited as "17 section 8 item N". Test counts quoted here are the DECLARED counts of the week's brief (own `@Test` methods; [10-TESTING.md](10-TESTING.md) recounts them; all PREDICTED to pass, none executed). The data is invented (member `M1`, commands `c-0001` and `c-0002`); the only secret of Week 08 is the per-run database password of the jdbc mode, which travels only through the environment variable `CL_DB_PASSWORD` and is never written in a document.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [05-NOTES.md](05-NOTES.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [13-QUESTIONS.md](13-QUESTIONS.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [adr/ADR-004-idempotent-commands-by-command-id.md](adr/ADR-004-idempotent-commands-by-command-id.md), [adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-010-event-schema-evolution-with-upcasters.md](adr/ADR-010-event-schema-evolution-with-upcasters.md), [adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md](adr/ADR-015-testing-event-sourced-code-given-when-then-and-replay.md), [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md).

## 1. The cast and what each person needs

| Person (fictional) | Role | What they need from the architecture | The honest answer the lab supports |
|---|---|---|---|
| Priya | Product owner of the loyalty programme | a date for the next feature, a reason to pay for the structure of event sourcing, and an answer to "will a member see a wrong balance?" | the balance on `/wallet` is always right (strong); `/balance` and `/history` may lag and say so with `stale`; the cost is real code and real concepts (the event-sourced app has more main code than the baseline, COUNTED BY READING in 19 section "Counted inputs"); that it makes the programme better is a prediction with a criterion (section 5), not a result |
| Arjun | Engineering manager | how many people can work in parallel, what to review, how new people become useful | ownership by layer and by event schema (section 3), fitness functions (section 4); the lab proves that rules fail when violated by a test of the checker (`DependencyRulePlainTest`), not that velocity improves |
| Kavya | Staff engineer, architect of record | rules that survive without her, decisions that can be reversed, honesty about what is not built | ADRs with reversal conditions, a pinned CRUD baseline that shows what is lost without events, and a list of 41 known defects, all OPEN |
| Ravi | New engineer in week 2 | where a change goes, what must never be edited, how to add an event | the layer map, the "events are never edited" rule, the upcast-on-read recipe of section 3.4 |
| Sana | SRE | what fails, how it looks, how to recover | INC entries in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md); `GET /lab/projection/status` (`lagEvents`, `heldNow`), `GET /lab/reconcile`; the worker failure count is NOT exposed (17 section 8 item 20) |
| Imran | Security engineer | the lab surface closed by default and guarded when open; no secret in files or logs | `coinledger.lab.enabled=false` gives 404; Host and `X-CoinLedger-Lab: 1` guard; no authentication anywhere (17 section 8 item 5) |
| Divya | CTO | whether to adopt Kafka, an event-store product or a framework | a hand-built store to learn the mechanism; [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) states criteria and falsifiers; no throughput claim |
| Lena | Finance partner | the cost of the structure | people-time and infrastructure units, no prices (19 section "Cost model structure") |
| Nisha | Support lead | the history a customer sees, and why it sometimes lags | `/history` is the read model and carries `stale`; `/wallet` is the authoritative balance; support can see the raw events in the lab only |
| Tomas | Data protection officer | what happens to personal data in an immutable log | events are never deleted; a right-to-erasure request cannot be met by deleting rows; crypto-shredding or a redaction event is NOT built (17 section 8 item 6); this document makes no compliance claim |
| Omar | Internal audit | whether the history can be trusted | the stream plus the aggregate version make history append-only BY DESIGN; there is no signature, no tamper evidence and no access control, so "append-only" is a property of the code path, not a proof (see section 7.6) |

## 2. What is a rule, what is a convention, what is a judgment

| Kind | Example in Week 08 | Enforced by | Who may change it |
|---|---|---|---|
| Rule (machine-checked, build fails) | `domain` imports nothing outside the JDK; `application` imports only `domain`, its ports and the JDK, with Jackson only in `EventSerde`; memory adapters import only ports, domain and the JDK; jdbc adapters add Spring's `jdbc`, `transaction`, `dao`, `core.io` packages and `javax.sql`; no class outside `config` and the adapters references an adapter; inner layers never import `web` or `config` | `DependencyRulePlainTest` (15 declared tests: 1 guard that the tree holds every layer and the one Jackson class, 1 test that every file declares the package of its directory, 5 layer rules, 1 test that the inner layers do not import web or config, 6 tests that exercise the checker itself on small fragments, and 1 test of the path-to-layer mapping) | the owners of the rule, by a pull request that cites an ADR; never "to make the build green" |
| Contract (black box, build fails) | the HTTP contract: statuses, `error` codes, field order, order of checks; the event-sourcing behaviour (replay answers 200 with `Idempotent-Replay: true`, 409 `version_conflict`, time travel, rebuild equals replay) | `LedgerContract` (43 declared tests, run in BOTH apps) and `EventSourcingContract` (32 declared tests, event-sourced app only) | the product owner and the owners of the side; a change is a versioned contract change |
| Pinned flaw (a test that must keep passing because the app is wrong on purpose) | no idempotency, no version check, mutable history, no time travel, in-place balance under a per-member lock in the CRUD baseline | `CrudFlawTest` (10 declared tests) | nobody: "fixing" the baseline destroys the comparison (brief section 5) |
| Convention (reviewed, not machine-checked) | events are facts in the past tense with the minimum fields; a stored event is never edited; every new event shape gets a new `schemaVersion` plus an upcaster plus a test with an old payload; the decider takes no clock and no I/O; a projector never reads the event store beyond the event it was given; a snapshot is never read as a source of truth | code review and the checklist of section 8 | the team, by agreement |
| Judgment | whether a requirement needs a new event type or a new version of an old one; whether a new query is a new projection or a read of the event store; whether an external consumer justifies an outbox | the architect of record, with an ADR | the architect with the owners |

A rule worth having can be seen failing: `DependencyRulePlainTest` contains six tests that feed the checker small fragments and assert its verdict (an illegal domain import is flagged with its line; comments and string literals are ignored; a fully qualified use, SQL and the word jdbc are flagged; Jackson is allowed only in `EventSerde`; config may reference an adapter but not web nor the root class; the adapters stay apart and limited to ports and domain). A checker that nobody has seen fail can silently check nothing; this is the Week 06 and Week 07 lesson applied without ArchUnit (the lab uses no ArchUnit).

## 3. Team topology, ownership and the governance of an event schema

### 3.1 Topology by team size (ILLUSTRATIVE; every threshold is an ASSUMPTION)

| Team size | Topology | What the architecture must provide | First thing that breaks |
|---|---|---|---|
| 1 to 6 engineers, one team | one team owns the whole write and read side; the layers are a thinking and testing structure | the layer map, `DependencyRulePlainTest` in the default `mvn test`, the replay-equals-projection check run in CI | an engineer edits a stored event "to fix a typo" in a database console (the stream no longer matches the snapshot and the read model; section 7.6) |
| 6 to 15, two or three stream-aligned teams | one team owns the event store, the command side and the event schemas; another owns projections and read APIs | CODEOWNERS per package and per event type, a schema-change protocol (section 3.4), contract tests as the handshake | a projection team asks for a field in an old event: the answer "we cannot change history" has to be an agreed reflex, not a surprise |
| 15 to 40, several teams | several consumers of the event stream (notifications, fraud, analytics); an outbox or CDC relay becomes necessary (Week 10) | a published event catalogue, versioning rules for consumers, a reconciliation job | cross-team coordination on every event field; "one more consumer" turns every schema change into a negotiation |
| above 40 | a platform team runs the event backbone; domain teams own their streams | the material of Week 11 and Week 24 | governance cost and the cost of a replay at scale, not the code |

### 3.2 Ownership by package (ILLUSTRATIVE team of three squads)

| Package (`com.senior.coinledger...`) | Owner role | Surface the owner promises | Never owned by | Typical changes |
|---|---|---|---|---|
| `domain` | Wallet squad | `WalletEvent` (sealed: `PointsEarned`, `PointsRedeemed`), `WalletState`, `WalletRules`; pure Java, no Spring, no Jackson, no jdbc | any adapter owner | a new rule, a new event type |
| `application` (services, `EventSerde`) | Wallet squad | command handler (order of checks, replay, bounded retry), query service (snapshot plus tail, time travel), projector, reconciliation, snapshot service | web owners | a new check, a new projection, an upcaster |
| `application.port` | Platform group with the Wallet squad | the four store interfaces and their value types: the seam between the application and any store | a single adapter owner | a new method only with every adapter updated in the same pull request |
| `adapter.memory`, `adapter.jdbc` | Platform group (jdbc: with a database-aware engineer) | the append contract (`Appended`, `Duplicate`, `Conflict`), unique constraints, advisory lock, position sequence | feature squads | an index, a pool setting, a new adapter |
| `web` | API squad | controllers, strict JSON, error handler, lab guard | domain owners | a new endpoint with its error code |
| `config` | Platform group | properties, `StartupChecks`, the wiring of memory or jdbc beans | feature squads | a new property with a range check |
| `contract/` | the squad of each side with the product owner | `LedgerContract`, `EventSourcingContract` | whoever is in a hurry to go green | a deliberate, versioned contract change |
| `db/`, `compose.yaml`, `scripts/` | Platform group | the database stack and lab scripts | feature squads | image pin, a new script |

Squads are an ILLUSTRATIVE assumption; the lab has one author. The point of the table is that "who may change this" has an answer for every package, and the dependency test makes "who may call this" an enforced answer.

### 3.3 CODEOWNERS sketch (ILLUSTRATIVE; not part of the lab, the folder names are real)

```text
# ILLUSTRATIVE: path pattern, then owners (teams are fictional)
/apps/eventsourced/src/main/java/com/senior/coinledger/domain/          @loyalty/wallet-squad
/apps/eventsourced/src/main/java/com/senior/coinledger/application/     @loyalty/wallet-squad
/apps/eventsourced/src/main/java/com/senior/coinledger/application/port/ @loyalty/platform-group @loyalty/wallet-squad
/apps/eventsourced/src/main/java/com/senior/coinledger/adapter/         @loyalty/platform-group
/apps/eventsourced/src/main/java/com/senior/coinledger/web/             @loyalty/api-squad
/apps/eventsourced/src/main/java/com/senior/coinledger/config/          @loyalty/platform-group
/apps/eventsourced/src/main/resources/coinledger-schema.sql             @loyalty/platform-group @loyalty/architects
/apps/eventsourced/src/test/java/com/senior/coinledger/architecture/    @loyalty/platform-group
/apps/crud/                                                              @loyalty/architects
/contract/                                                               @loyalty/wallet-squad @loyalty/api-squad
/docs/adr/                                                               @loyalty/architects
```

The CRUD baseline is owned by the architects on purpose: it is a pinned teaching device, and a squad that "improves" it breaks `CrudFlawTest` and the comparison scenario S08-11.

### 3.4 Governing the event schema (the highest-leverage and highest-risk files)

Stored events live for ever (17 section 8 item 6), so the event classes and their serialised form are a contract with the past. Rules of the road, ILLUSTRATIVE:

1. A stored event is NEVER edited or deleted. The write path produces the CURRENT schema (`EventSerde.CURRENT_SCHEMA`, 2: `{"points":N,"reason":"..."}`); old rows keep their old shape (schema 1: `PointsEarned {"points":N}`, `PointsRedeemed {"amount":N}`) and are brought forward ON READ by the upcaster (`PointsEarned` gets `reason` `LEGACY`; `PointsRedeemed` renames `amount` to `points` and gets `reason` `LEGACY`). The lab can write a legacy row only through `POST /lab/append-legacy`, which exists to prove the upcaster on real stored bytes (S08-09).
2. A compatible change (a new optional field, a default for an old row) is a new `schemaVersion` plus one upcast step plus a unit test with a captured old payload. A breaking change (a different meaning, a split of one event into two) needs a NEW event type, not a new version, and a plan for the old type (17 section 8 item 11: a chain of several steps and a breaking change are not built).
3. Unknown types and schema versions above the current one are refused (`UnknownEventException`), not guessed: an old binary reading new events must fail loudly. This is the downcast question the lab does not answer (17 section 8 item 11): a rolling deployment where old and new versions coexist needs the new version to write the OLD shape until every reader is upgraded, or a deploy order (readers first, writers second).
4. A pull request that touches an event class, `EventSerde` or the schema script needs the owners of the event schema AND the projection owner, a description that names the events and fields, a test with an old payload, and a line in the ADR log if the meaning of an event changes (ADR-010).
5. Events carry facts ("points were earned, with this reason"), not commands ("add points") and not derived values the reader can compute (the balance after the event is derived by the projector from the previous balance, so a wrong balance can never be baked into history).
6. Every event carries its `commandId` (in the stored row), its member and its per-member version; never reuse a `commandId` for a different command (the answer is 409 `command_conflict`) and never reorder or renumber versions (a gap or a duplicate version makes `WalletQueryService` throw `StoreException`, "the event stream of a member is not contiguous").
7. Nobody reads the read model to DECIDE a command. The command side decides from the stream (snapshot plus tail); the read model is for display. A decision taken on the read model re-introduces the lost update the version check prevents.

## 4. Fitness functions in CI

A fitness function is an automated check of an architectural property. Week 08 already contains eight; the table says what each one guards and what it cannot see. Commands are run from `week-08` (the scripts take an app selector and `--tests PATTERN`); all of them are "verify on the Mac" (Maven resolution of Spring Boot 4.0.0, the build-helper plugin and the PostgreSQL driver is UNVERIFIED, checks C-01 to C-03).

| ID | Property | Mechanism | Command | Blind spot |
|---|---|---|---|---|
| FF-01 | the layer rule holds (domain pure, application plus ports, adapters, web, config) | `DependencyRulePlainTest` (15 declared tests), a plain-JUnit text checker of the source imports | `bash scripts/test.sh eventsourced --tests DependencyRulePlainTest` | static text only: reflection, bean names in strings and behaviour are invisible; no ArchUnit |
| FF-02 | both apps still answer the same contract | `LedgerContract` (43 declared) through `EventSourcedContractTest` and `CrudContractTest`; `EventSourcingContract` (32 declared) through `EventSourcedContractTest` | `bash scripts/test.sh all --tests 'EventSourcedContractTest,CrudContractTest'` | compares status, `error` and shape, not message texts, not timing; the contract sources reach each app through build-helper-maven-plugin (17 section 8 item 8, C-02) |
| FF-03 | the read model equals a full replay of the events | `GET /lab/reconcile` asserted in S08-06, S08-07, S08-08 and S08-11 | `bash scripts/run-scenario.sh S08-07` | lab only; replays EVERY stream per call, O(total events) (17 section 8 item 13); checks balances and history sums, not the content of each event |
| FF-04 | the logic needs no Spring and no database | the `*PlainTest` classes (243 declared in the event-sourced app, 34 in the baseline) | `bash scripts/test.sh eventsourced --tests '*PlainTest'` | no wiring, no HTTP, no real PostgreSQL |
| FF-05 | the CRUD flaws stay real | `CrudFlawTest` (10 declared) and S08-03, S08-04, S08-07, S08-11 | `bash scripts/test.sh crud --tests CrudFlawTest` | it proves the baseline is flawed, not that event sourcing fixes the flaw in production |
| FF-06 | unsafe configuration is refused before any bean exists | `StartupChecksPlainTest` (11 declared in the event-sourced app, 2 in the baseline) and S08-12 | `bash scripts/run-scenario.sh S08-12` | checks properties, not network policy; values are never printed |
| FF-07 | PostgreSQL behaves like the memory store | 30 database-gated tests (25 adapter tests and 5 in `EventSourcedJdbcBehaviourTest`) and S08-10 | `bash scripts/db-up.sh` then `bash scripts/test.sh eventsourced --with-db` | skipped without the database and the password file; the jdbc runtime was never executed (17 section 8 items 9 and 22) |
| FF-08 | old stored events still read correctly | `EventSerdePlainTest` (25 declared) and S08-09 (a legacy row, a rebuilt projection, unchanged stored rows) | `bash scripts/test.sh eventsourced --tests EventSerdePlainTest` | one upcast step only (17 section 8 item 11); a golden-file test per released schema version is a recommended addition and is NOT built |

### 4.1 A pipeline shape (ILLUSTRATIVE, not built)

```text
stage 1  build            mvn -f apps/eventsourced/pom.xml package  (CI must compile the tests; the lab script build.sh skips test compilation on purpose: 17 section 8 item 16)
stage 2  fast tests       FF-01, FF-04, FF-06, FF-08: 243 plain tests (event-sourced) plus 34 (baseline) by the declared counts, no Spring, no database
stage 3  contract         FF-02 on both apps (Spring tests start their own server on a random port)
stage 4  database tests   FF-07 on a throw-away PostgreSQL 16 service container; 30 declared tests that are otherwise skipped
stage 5  scenarios        S08-01..S08-12 in a nightly job on a runner with the jars built; FF-03 and FF-05 live here
stage 6  reconcile        a scheduled job that compares the read model with a replay on a copy of production data (NOT BUILT; the lab endpoint is O(total events))
```

### 4.2 Rules for the rules

1. A rule starts as a report, then becomes a gate; a rule that is red on day one is switched off by day three.
2. Every new rule ships with a test of the checker that shows it flags a violation (the pattern of `DependencyRulePlainTest`).
3. A rule is never loosened to make a build pass; the pull request that loosens a rule cites an ADR and is reviewed by the platform group.
4. The replay-equals-projection check (FF-03) is the most valuable one for an event-sourced system and the easiest to forget: without it a corrupted projection (lab: `POST /lab/projection/corrupt`) can sit unnoticed until a customer complains.
5. A scenario that exits 2 (a precondition is missing, for example no database) counts as FAIL in `run-scenario.sh all`; "skipped" is never reported as "passed".

## 5. Deciding whether to use event sourcing at all (the criteria, ILLUSTRATIVE thresholds)

Event sourcing is a business and operations decision with a code mechanism, not a modernisation reward. The lab shows the mechanism and also its price: the event-sourced app is expected to need more main code than the baseline for the same HTTP contract (COUNTED BY READING in 19 section "Counted inputs", also the PREDICTED direction asserted by S08-11), and the domain here is tiny (two event types, one aggregate), so for this domain the CRUD baseline is simpler (17 section 8 item 1, ADR-016). What the lab lets you COUNT is what the baseline cannot answer; whether those answers are worth the code is the product question.

| Criterion | Choose event sourcing when (ASSUMPTION thresholds) | Do NOT choose it when |
|---|---|---|
| History has business value | auditors, support or analysts have asked, in the last quarter, questions of the form "what was the balance on that day" or "what exactly happened and in which order" that the CRUD system could not answer (count them) | nobody asks, or an audit table answers the questions that are asked (see the CRUD plus audit comparison in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)) |
| New views over old data | new read models are requested regularly and each one needs history that was not kept in a current-state table | read shapes are stable and few |
| Lost updates and duplicates are costly | duplicate commands or stale writers have caused real money or trust incidents; an idempotency key and a version check per aggregate are worth their cost | the writes are naturally idempotent (set a value) or the aggregate has a single writer |
| Contention per aggregate | one member (one stream) is written rarely, so optimistic conflicts are rare | one hot stream receives frequent writes: every conflict is a retry or a 409 (the lab's bounded retry is 3 attempts in total) |
| The team can maintain schemas for ever | there is an owner of the event catalogue and a habit of upcasters and old-payload tests (section 3.4) | no capacity for schema governance; a field rename in a stored event is a long-term cost |
| Consistency tolerance | the product accepts a lagging `/balance` with an explicit `stale` flag, and uses `/wallet` or the command answer where it must be exact | read-your-writes is required everywhere and any lag is unacceptable |
| Privacy and erasure | a retention and erasure design exists (crypto-shredding or redaction events) and has been agreed with the data protection officer | erasure by deletion is a hard requirement and no design exists: the lab has none (17 section 8 item 6) |
| Operations can carry it | someone owns the lag alarm, the rebuild runbook, the reconciliation job and the PostgreSQL | no platform capability |

Decision worksheet (BLANK; fill during a real decision, never from this file):

| Question | Answer | Evidence (a ticket, a log line, a measured value) | Owner |
|---|---|---|---|
| Which questions did the business ask last quarter that current state could not answer? | | | |
| What did a duplicate or stale write cost last year? | | | |
| Who owns the event catalogue? | | | |
| What is the agreed worst staleness of a read model? | | | |
| What is the erasure design? | | | |
| What is the cheaper alternative we rejected and under which condition would we take it? | | | |

The ADR is [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md); the first ADR of the week records the baseline decision ([adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md)). A decision to adopt is recorded as a one-page proposal: criterion met, evidence, owner, the stream that goes first (one aggregate, not the whole system), the rollback (stop writing events and keep reading them, which only works if a current-state copy exists: see [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)), and an exit date for the review.

## 6. Communicating architecture decisions

### 6.1 The decision record, in four lines first

Before the ADR, write four lines the product owner can read in a minute:

1. The question ("should the wallet keep its balance as a row or as a stream of events?").
2. The options (a row with an audit table; event sourcing with a read model; event sourcing with a dedicated product; stay as is).
3. The criterion that decides it, stated so that it can be measured (for example "audit questions per quarter that the current system cannot answer", an ASSUMPTION that needs real data).
4. The reversal condition and the cost of reversing (for event sourcing: a current-state projection can be promoted to the source of truth, but history after that point is no longer recorded; the cost is a migration).

Then write the ADR in the repository format: status, context, options with rejected alternatives and why, decision, consequences, reversibility, evidence or pending experiment, migration trigger (the sixteen ADRs of this week are indexed in [adr/README.md](adr/README.md)).

### 6.2 How a decision travels

| Audience | Medium | What they need | Cadence |
|---|---|---|---|
| The team | the ADR pull request, 2 working days open for comments (ASSUMPTION) | the context and the rejected options | per decision |
| Other squads | a post with the four lines and a link | which of their code, projections or consumers is affected, and by when | per decision that touches an event or a read API |
| Product | a one-page trade-off note: cost in people-days, effect on dates, effect on risk, effect on what a member sees (stale reads) | the cost of doing it and the cost of not doing it | per decision with schedule or UX impact |
| Operations | a runbook delta | new alarms (lag, held events, worker failures), new procedures (rebuild, reconcile, restore) | before the rollout |
| Data protection and audit | a short note on what immutability means for them | what the design makes possible and what is not built | per decision touching personal data |
| Leadership | a quarterly review: open known defects, rebuild count, conflict and replay rates, lag percentiles (once measured) | trend, not detail | quarterly |

## 7. Dialogues (practice them)

### 7.1 With the product owner: why pay for event sourcing

Priya: "Members see a balance and a list. Why is the second app three times bigger?"

Kavya: "It is a bit more than three times the main code (COUNTED BY READING, 19 section 'Counted inputs'), and for a domain this small the plain ledger is the simpler choice; that is known defect 1. What the bigger app gives you is four things the plain ledger cannot do: tell you the balance as of any version, recognise a retried command and answer it identically instead of paying twice, refuse a writer who read stale state, and repair the read model from the history. I cannot tell you today that this makes the programme better; that is a prediction with a criterion: the number of audit and support questions per quarter that the plain ledger could not answer. If that number is zero, we should keep the plain ledger and add an audit table."

### 7.2 With the product owner: the balance that can be old

Priya: "If a member earns points and opens the app, do they see them?"

Kavya: "On `/wallet`, yes, at once: it is computed from the stored events (a snapshot plus the events after it), and the command answer itself carries the new balance. On `/balance` and `/history` they may see the old value for a short moment, and the response says so with `stale` true and the two versions. By default the projector looks every 100 ms, so we PREDICT a gap of well under a second normally and longer if the projector is paused or behind; that prediction would be wrong if a pass is slower than we think, and we will measure it. The product decision is which screens use which read. The screen right before a redemption should not use the lagging one."

### 7.3 With the CTO: Kafka, an event-store product, or the hand-built store

Divya: "Everybody uses Kafka for events. Why do we have a Postgres table?"

Kavya: "Because the thing we need first is not transport, it is a safe append per member: 'store this event at version n+1 only if the stream is at n, and only if this command was not applied before'. A table with two unique constraints gives exactly that. Kafka is a very good log to move events to other services, and that is the next step with an outbox; it is not designed to refuse a write because of the stream's current version. A dedicated event-store product gives the append and the subscriptions out of the box, at the price of learning and running one more server; a framework gives the whole programming model at the price of its conventions and its version risk. We built it by hand to learn the mechanism. I would not claim the table is better; I claim it is the smallest thing that holds the invariants for one aggregate type, and the comparison document names the observation that would change my mind."

### 7.4 With support: the history that lags

Nisha: "A member says the history page does not show the points from a minute ago."

Kavya: "Check the two numbers at the top of the response: `asOfVersion` and `headVersion`. If `stale` is true the page is behind by the difference; the balance on `/wallet` is the authority. If the gap does not close within a few seconds, the projector is behind or stuck: open the status view (`lagEvents`) and tell the on-call engineer. Do not edit anything; there is nothing to edit, the read model is rebuilt from the events."

### 7.5 With data protection: erasure

Tomas: "A member asks us to erase their data. Do we delete the events?"

Kavya: "No. A stored event is never deleted or edited, and deleting rows would also break the stream (versions must be contiguous) and every balance computed from it. What the design makes POSSIBLE is to keep personal data out of the events (store a member id and facts, keep names elsewhere), or to encrypt personal fields per member and destroy the key, or to append a redaction event that readers honour. None of these is built in the lab (known defect 6), and I will not tell you that the design is compliant. That needs your analysis of the regulation that applies and a decision before the first real event is stored."

### 7.6 With internal audit: is the history trustworthy

Omar: "Can someone change a past transaction?"

Kavya: "Through the application, no: the application only appends. In the plain ledger the lab shows the opposite: one call rewrites a history row without touching the balance, and the consistency check can see the drift but cannot say which side is right. In the event-sourced app the stream is the authority, so after a manual edit of an event in the database the reconciliation would flag the member (the balance from a full replay differs from the projection) and the answer to 'which is right' is the stream. But nothing signs the events and nothing prevents a database administrator from editing them; append-only is a property of our code path, not a tamper-evident guarantee. If you need that, we need access controls, row-level permissions that forbid update and delete for the application role, and possibly hash chaining. None of that is built."

### 7.7 With a new engineer: where does this change go

Ravi: "I need to give double points on weekends."

Mentor: "Is it a new fact or a new rule? A rule about HOW MANY points an earn is worth belongs in the code that decides, which today is `WalletRules.decideEarn`, and the result is still a `PointsEarned` event with the points already decided: history must not change meaning when the rule changes next year. If you need to record WHY, use the `reason` field (the pattern allows letters, digits, space, underscore, dot and dash, 1 to 40 characters). A new event type is only for a new fact. What you must not do is compute the bonus in the projector or read the read model to decide: the decision uses the stream."

### 7.8 With security: the lab surface

Imran: "I see `/lab/reset` and `/lab/projection/corrupt`."

Kavya: "Off by default: with `coinledger.lab.enabled=false` every `/lab/**` request answers 404 before anything else. When it is on, the Host must be `127.0.0.1:<port>` or `localhost:<port>` and a POST needs `X-CoinLedger-Lab: 1`, which forces a CORS preflight no endpoint answers. It is not authentication (17 section 8 item 5), the app refuses to start on any other bind address, and the startup refusal names a property, never a value. In a shared environment these endpoints do not exist."

### 7.9 With SRE: how do I see a stuck projection

Sana: "How do I know the read model is not catching up?"

Kavya: "`GET /lab/projection/status` gives the checkpoint, the head position and `lagEvents`; `heldNow` above zero for a long time means a version is missing. In production those become metrics: lag in events, age of the oldest unprojected event, held events. Be aware of two honest gaps: a worker pass that throws is counted and swallowed and the failure count is not in the status (17 section 8 item 20), and `rebuild()` increments the `applied` counter, so the counter is not a count of distinct events."

### 7.10 Communicating uncertainty

Say which of three things you are stating: measured (none in Week 08 until the scenarios have run on the Mac), predicted (derived from the code by reading; give the reasoning and when it would be wrong) or assumed (an input chosen by you). Example: "PREDICTED: under 12 parallel redeems from a balance of 100 between one and three succeed and the balance never goes negative; it would be wrong if the append were not atomic with the version check, and S08-04 asserts it."

## 8. Code review for event-sourcing-sensitive changes

### 8.1 Checklist

1. Does a new import cross the layer rule? `domain` imports only the JDK; `application` imports `domain`, its ports and the JDK (Jackson only in `EventSerde`); adapters import only ports, domain and the JDK (jdbc adds Spring's jdbc support); nothing outside `config` references an adapter class. (FF-01.)
2. Does the change edit, delete or renumber a stored event, or assume it can? It must not. A fix is a new event, never an update.
3. Does a change to an event's shape add a `schemaVersion`, an upcast step on READ and a test with an old captured payload? Is the deploy order of readers and writers written down?
4. Does a command carry a `commandId` and an optional `expectedVersion`, and does the handler keep the order of checks of the contract: media type, shape, points range, redeem for an unknown member, replay or `command_conflict`, `version_conflict`, then the domain rule?
5. Is the decision taken from the stream (snapshot plus tail), never from the read model? Is a replay answered with the balance AT the original version?
6. Is the retry bounded (3 attempts in total) and only when the client sent no `expectedVersion`? Does a conflict with an `expectedVersion` go back to the client?
7. Does the projector stay idempotent per `(member, version)`, ignore a version already applied, hold a version that skips ahead, and never read the event store beyond the event it was given?
8. Is there any side effect (an email, a call to another system) inside a projector or a decider? It would run again on every rebuild and every redelivery.
9. Is a snapshot only an optimisation? Does anything read it as a source of truth, or fail a command because a snapshot could not be saved?
10. Does a new query say which consistency it promises (strong from the stream, or eventual from the read model with the `stale` flag)?
11. Is time taken from the injected `Clock` and ids from the position or the version, never from `Instant.now()` or a random value in business code?
12. Does a new `/lab/**` endpoint sit behind the flag and the guard, need the header for a POST, and have a test that it answers 404 with the flag off?
13. Does a new configuration property have a range check in `StartupChecks`, a message that names the property and no value, and a default that is safe?
14. Does the change touch `contract/`? Then the product owner reviews it as a contract change.
15. Does the pull request description say which fitness functions ran and show their output?

### 8.2 Exercises (find the defect in each fragment; the answers follow)

E1. A pull request makes `redeem` check the balance with a read of `/balance` ("it is cheaper than loading the stream").

E2. A developer renames the field `points` to `amount` in the current event payload, "for consistency with the legacy redeem".

E3. A developer changes the projector so that the balance after an event is computed by loading the member's stream from the event store.

E4. A client library retries every 409 `version_conflict` with the same `expectedVersion`, up to 10 times.

E5. A developer makes `WalletQueryService.currentState` return the snapshot alone when one exists, "because the snapshot is the latest state".

E6. An operator edits the `reason` of a stored event in the database to fix a typo, then restarts the app.

E7. A developer sends an email "you earned points" from inside `ProjectionService.applyLocked`.

E8. A developer answers a replayed command with the CURRENT balance of the member, "because it is simpler than computing the balance at the old version".

Answers.

- E1: the read model lags; with the projector paused or behind, two redeems that both see the old balance are both accepted, and the member is overdrawn. The decision must come from the stream, where the append is guarded by the version check (and the retry re-decides on fresh state). Regression: S08-04 (parallel redeems cannot overdraw) and the `EventSourcingContract` parallel test.
- E2: every existing schema 2 row has `points`; reading them with the new name fails. A changed shape needs a new schema version (3), an upcaster from 2 to 3, and a test with a captured schema 2 payload; stored rows stay as they are. The lab has exactly one upcast step (1 to 2) and `PointsRedeemed` v1 already shows a rename done correctly: `amount` to `points` on read.
- E3: the projector would read beyond the event it was given, hide the lag it is meant to expose, cost one more query per event, and could produce a balance that disagrees with the history rows it writes. The real projector adds the points to the previously PROJECTED balance, so the read model is a function of the events it has seen; reconciliation compares it with a full replay.
- E4: if the stream does not move back to that version, every retry gets 409 again: the belief is stale and must be refreshed (read `/wallet`, decide again, send the new version). Retrying the same stale belief is a loop that only adds load (retry amplification, `../../00-foundation/CAPACITY_MODEL.md`). Without an `expectedVersion` the SERVER re-reads and re-decides, bounded at 3 attempts in total.
- E5: the snapshot is only a prefix of history. After version 5 the member earns two more events; a state that stops at the snapshot is wrong by those events. The real code starts from a usable snapshot (version not above the head) and folds the tail, and a lab-corrupted snapshot is caught by reconciliation, not by the read path (17 section 8 items 10 and 19).
- E6: the stored event no longer matches what was projected. The read model already applied the old text; a rebuild would apply the new one; a snapshot, if it holds a balance, would not change at all. If the edit touched points, balances now disagree between the stream, the snapshot and the read model, and reconciliation will flag the member. Immutability is a convention of the code path and a rule for operators; nothing in the database prevents the edit (section 7.6). A correction is a new event, and the app has no adjustment event type: adding one is an event-schema decision.
- E7: a projector runs again on every rebuild and again after a crash for the events between the checkpoint and the last applied event, so members would be emailed once per replay. Side effects belong to a separate consumer with its own idempotency record, fed by an outbox (Week 10).
- E8: the 200 replay must be byte-for-byte the first answer. After more events the current balance differs, so a client that retries late would see a different `balance` for the same command. The real handler calls `stateAsOf(member, version of the stored event)` to reconstruct the balance at that version.

## 9. Delegation and estimation

### 9.1 Work packages for a team of four (ILLUSTRATIVE; each with an owner role, an input, an output and an acceptance check)

| WP | Owner role | Input | Output | Acceptance check |
|---|---|---|---|---|
| WP-1 domain and rules | domain engineer | the story: M1 earns 100, redeems 30, balance 70 | `WalletEvent`, `WalletState`, `WalletRules` with no framework import | `WalletStatePlainTest` and `WalletRulesPlainTest` (27 declared) green; FF-01 green |
| WP-2 command side | feature engineer | the order of checks of the contract | handler with replay, `command_conflict`, `version_conflict`, bounded retry, snapshot hook | `WalletCommandHandlerPlainTest` (31 declared) green; S08-03 and S08-04 green |
| WP-3 stores | platform engineer | the four port interfaces | memory adapters and PostgreSQL adapters, schema script, advisory lock | memory adapter plain tests (22 declared) green; the 25 gated adapter tests green on the Mac with a database |
| WP-4 projector | feature engineer | `readAfter`, checkpoint, held events | worker, service, rebuild, reconciliation | `ProjectionServicePlainTest`, `ProjectionWorkerPlainTest`, `ReconciliationServicePlainTest`; scenarios S08-05, S08-06 and S08-07 green |
| WP-5 schema evolution | senior engineer | v1 and v2 payload shapes | `EventSerde` upcaster, `append-legacy` lab path | `EventSerdePlainTest` (25 declared); S08-09 green |
| WP-6 operations notes | SRE | the failure modes of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) | alarms (lag, held events, worker failures), a rebuild runbook | a game-day drill runs the stale-projection steps |

### 9.2 Estimation (ILLUSTRATIVE person-days; ASSUMPTION: one engineer who knows the code, no external dependencies)

Files touched is PREDICTED by reading: eleven main files of the event-sourced app mention `PointsRedeemed` (`EventSerde`, `NewEvent`, `ProjectionService`, `ReconciliationService`, `PointsRedeemed`, `WalletEvent`, `WalletRules`, `WalletState`, `CommandController`, `LabController`, `LegacyAppender`), and five main files of the baseline mention redeem (`LedgerException`, `LedgerService`, `TransactionRecord`, `ApiJson`, `LedgerController`); the criterion is the number of main files, NOT defect risk, which is not measured.

| Task | Estimate (person-days) | Main uncertainty |
|---|---|---|
| Add a new event type with its command, decider rule, serde, projection and tests | 4 | the number of switches over the sealed `WalletEvent` (the compiler lists them) and the contract change |
| Add a field to an existing event with an upcast step and an old-payload test | 2 | whether the old rows carry enough information for a sensible default |
| Add a second read model (a new projection) with rebuild and reconcile support | 5 | how much of the projector's idempotence and held-event logic can be shared |
| Introduce snapshots into an existing event-sourced store | 2 | the interval and how a wrong snapshot is detected |
| Write a new `EventStore` adapter for another database and run the adapter tests against it | 10 | whether the store gives a conditional append and a global position |
| Make the projector highly available (a lease or leader election, an alarm on worker failures) | 8 | the platform's lease primitive |
| Replace the global advisory lock by a per-stream guard and a projector that does not depend on commit order | 15 | proving that no event is skipped under concurrency (needs the database experiment of 19 section "Blank templates") |
| Add an outbox and a relay to a broker for external consumers | 15 | the transaction boundary and the response contract of the consumers (Week 10 and Week 11) |
| A privacy design: crypto-shredding or redaction events with a reader that honours them | 15 to 25 | the legal requirement and the key management platform |
| Take the service to production-ready (database operations, pipeline, alarms, authentication, rollout, rebuild runbook) | 15 to 25 | platform maturity |
| Replace the hand-built store by a framework or a dedicated product | 20 to 40 | the conventions of the product and the migration of existing streams |

A range is quoted when platform maturity or a legal question dominates; the estimate is a conversation starter, not a commitment.

## 10. Risk register (ILLUSTRATIVE; likelihood and impact are ASSUMPTIONS on a 1..5 scale)

| ID | Risk | L | I | Mitigation | Early signal |
|---|---|---|---|---|---|
| R1 | event sourcing is adopted for a domain that does not need it (known defect 1) | 3 | 3 | the criteria of section 5; the CRUD baseline plus audit table as the rejected option with a reversal condition | proposals without a countable business question |
| R2 | an event shape changes without an upcaster and an old-payload test | 3 | 5 | section 3.4; FF-08; review checklist item 3 | a deserialisation error in the projector or the query path |
| R3 | a stored event is edited or deleted by an operator | 2 | 5 | permissions that forbid update and delete for the application role (not built), reconciliation as detection | reconciliation reports a member as not ok with no matching incident |
| R4 | read-model staleness surprises the product or support | 4 | 3 | the `stale` flag in every read, `/wallet` for exact reads, a stated worst staleness | support tickets that mention missing points |
| R5 | the projector is silently failing (the worker counts failures and swallows them, 17 section 8 item 20) | 3 | 4 | export and alarm on the failure count; alarm on `lagEvents` growth | `lagEvents` growing while the worker is alive |
| R6 | two instances project at the same time (no leader election; see [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "What breaks first when the lab application is scaled out") | 3 | 3 | exactly one instance in `auto` mode; a lease before scaling out | duplicate-key errors in the projector log |
| R7 | the global append lock becomes the throughput ceiling (17 section 8 item 3) | 2 | 4 | measure the ceiling; plan the per-stream guard before the load, not after | append latency percentile rises with traffic |
| R8 | an unbounded table: events are never deleted and the dedupe key lives for ever (17 section 8 items 6 and 14) | 3 | 3 | storage estimate (19 section "Storage"), archival and retention design | table size growth against the estimate |
| R9 | a right-to-erasure request arrives with no design (17 section 8 item 6) | 2 | 5 | decide the privacy design before storing personal data | a data protection request in the queue |
| R10 | a snapshot is wrong and gets copied forward (17 section 8 items 10 and 19) | 2 | 3 | reconciliation compares the snapshot with the replay at its version; delete and rebuild | `/lab/reconcile` problem text about a snapshot |
| R11 | the lab surface reaches a shared environment | 2 | 5 | flag default false, guard, startup checks, no lab in images | `/lab/info` answers 200 outside a laptop |
| R12 | the build skips test compilation and hides a broken test (`-Dmaven.test.skip=true`, 17 section 8 item 16) | 3 | 3 | CI compiles tests; the lab script is for lab jars only | green package, red `mvn test` |
| R13 | the PostgreSQL behaviour is trusted without having been executed (17 section 8 items 9 and 22) | 4 | 4 | run FF-07 and S08-10 before relying on the adapter | the 30 gated tests still skipped |
| R14 | a result from the laptop is quoted as a capacity or a speed claim | 3 | 4 | every claim names its criterion and says PREDICTED until measured; blank tables stay blank | a number in a slide with no run header |

## 11. Incident communication for an architecture-caused incident

### 11.1 Structure of a status message

What is affected (member-visible effect first), since when, what we know, what we do next, when the next update comes. Never speculate on cause in the first message.

### 11.2 Example, internal update (fictional, ILLUSTRATIVE times)

"14:05 UTC. Some members who earned points since 13:40 do not see them on the history page or in the balance shown on the home screen. The authoritative balance is intact: the events are stored and the strongly consistent wallet read returns the correct balance. We have not deleted or edited anything. The projector that builds the read model is behind: lag is growing. Cause under investigation. We will restart nothing until the on-call engineer has captured the projection status. Next update at 14:25 or earlier. Support: tell members their points are safe and visible within minutes; do not issue manual adjustments, they would be counted twice once the projection catches up."

### 11.3 After the incident

Blameless review within five working days (ASSUMPTION): timeline, detection (how long until someone knew, and whether lag was alarmed), root cause, what made it hard to see, fix, prevention with an owner and a date. Add the incident to the runbook ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)); if a check would have caught it, add it as a fitness function.

## 12. Mentoring prompts

1. "Walk the story: M1 earns 100 with `c-0001`, redeems 30 with `c-0002`. Which rows exist in the events table, what are their versions and event ids, and what does each read return?"
2. "A client sends the same earn twice, the second time because it did not see the first answer. What does the first call return, what does the second return, how many events exist, and which constraint is the last line of defence?"
3. "Two redeems of 60 arrive together for a balance of 100. Describe, step by step, what the store does, who gets 201, who gets what else, and what the balance is afterwards."
4. "The projector sees version 3 before version 2. What happens, where is the event kept, and what happens to it when version 2 arrives?"
5. "The read model says 999 and a full replay says 70. Which one is right, how do you find out, and how do you repair it?"
6. "State a PREDICTED difference between the event-sourced app and the baseline, give the reasoning, and say what result would prove you wrong."
7. "Which of our fitness functions would still pass if someone edited a stored event by hand? Which would not?"

## 13. Team working agreement (template)

1. A change to the domain or the application is reviewed by the Wallet squad; a change to a port, an adapter or the schema script by the platform group as well.
2. A change to an event class, `EventSerde` or the schema script is reviewed by the owners of the event schema and the projection owner, with an old-payload test.
3. The dependency test is never skipped, never loosened to go green and never marked flaky.
4. A stored event is never edited or deleted; a correction is a new event.
5. Every command has a `commandId`; every read says which consistency it promises.
6. Every projector side effect goes through an idempotent consumer, not through the projector.
7. Every lab-only shortcut says so in its name or its guard.
8. Every claim of "better" names its criterion and its measurement; until then it says PREDICTED.

## 14. One-line defences (practice aloud)

- "The stream is the truth; the balance is a fold of it, and every read model is a view we can rebuild."
- "The stale flag is the honest part of the design: it says how far behind a read is instead of hiding it."
- "A retry is safe because the command carries its own identity; a stale writer is refused because the command carries the version it believed."
- "A snapshot is a shortcut, not a witness: reconciliation always replays in full."
- "We chose event sourcing for what it lets us answer, not for speed; I do not claim it is faster, and for a domain this small the plain ledger is simpler."
- "Immutable does not mean erasable-by-design: we have not built the privacy answer, and I will not call it compliant."
