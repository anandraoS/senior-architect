# 21 - Migration and evolution (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. This document describes how a CRUD ledger can become an event-sourced one (four migration paths and what each costs), how the event schema evolves beyond the one v1-to-v2 step the lab ships, how event types and read models are added, how stored events can later be handed to other systems (an outbox, Week 10), and what is NOT built. It was written from the code, the scripts, the scenarios and the tests; no step was performed and nothing was run. Every effort, time and count is ILLUSTRATIVE, an ASSUMPTION, an ESTIMATE or PREDICTED (derived from the code by reading). Commands that depend on macOS, Maven resolution, the PostgreSQL driver, Docker, or Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are "verify on the Mac". Known defects are cited as "17 section 8 item N". The working directory for commands is `week-08`. The members, the points, the ids and the teams are fictional. Week 08 has one secret, the generated PostgreSQL password; it is never written in a document, never on a command line (`CL_DB_PASSWORD` is the environment variable that carries it to the one process that needs it) and no migration step below needs it written anywhere.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [adr/ADR-004-idempotent-commands-by-command-id.md](adr/ADR-004-idempotent-commands-by-command-id.md), [adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [adr/ADR-006-pull-based-projector-with-checkpoint.md](adr/ADR-006-pull-based-projector-with-checkpoint.md), [adr/ADR-008-projection-rebuild-and-reconciliation.md](adr/ADR-008-projection-rebuild-and-reconciliation.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-010-event-schema-evolution-with-upcasters.md](adr/ADR-010-event-schema-evolution-with-upcasters.md), [adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [adr/ADR-013-time-travel-queries-as-of-version.md](adr/ADR-013-time-travel-queries-as-of-version.md), [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04 invariant under concurrent writers, D-15 state model, D-24 migration style), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), and the previous week [../../week-07/README.md](../../week-07/README.md) (the in-process event bus and idempotent consumers this week builds on).

## 1. Triggers: when to change the state model

Never migrate because event sourcing is fashionable. Migrate when a measurable or contractual trigger fires; ADR-016 is the long form and the first row of the table is the one most teams get wrong. All thresholds are ASSUMPTIONS to be replaced by your own.

| Trigger | Evidence to collect | Response | ADR |
|---|---|---|---|
| A requirement that can only be answered from history: "what was the balance on that day", "who changed this and why", "prove the balance equals the sum of what happened" | tickets and audit questions per quarter that the CRUD ledger answers with "we cannot know"; the lab's contrast: the baseline answers 501 `not_supported` for time travel and cannot say which side is right after an edit (flaw 3, 4) | adopt an append-only ledger for THAT aggregate: part 3 | ADR-001, ADR-002, ADR-013 |
| Lost or doubled effects from client retries | count of duplicate commands in the CRUD ledger (the baseline earns twice for one `commandId`, flaw 1) | add idempotency by command id first, which needs NO event sourcing (a unique key on a table is enough); adopt events only if history is also needed | ADR-004 |
| Concurrent writers overwrite each other on a database CRUD ledger | lost-update count; the baseline avoids it only because it is memory-only and `synchronized` (17 section 8 item 2) | a version column or a conditional update (D-04) is the cheaper answer; events give the same guard as a by-product | ADR-003 |
| Reads and writes want different shapes or different scaling | read-to-write ratio; queries that join history in ways the write model cannot serve | add a read model (CQRS) with a staleness contract: part 6 | ADR-005 |
| Other systems must react to every change | the number of consumers that poll the wallet table | an outbox over the event store: part 7 (Week 10) | ADR-006 |
| NOT a trigger | "event sourcing is more scalable" or "faster" (not measured, and the event-sourced app does MORE work per command: an append plus an asynchronous projection, PREDICTED); "microservices need it"; "we want to try it"; a small domain with no history requirement | stay CRUD, keep the contract and the idempotency key | ADR-016 |

The domain of this lab is tiny on purpose (two event types, one aggregate; 17 section 8 item 1): it shows the mechanism, not that the mechanism is the right default.

## 2. The overall path

```mermaid
flowchart LR
  C["CRUD ledger: one balance row, one mutable list (apps/crud, SIMULATED legacy)"] -->|"Part 3: a migration path, behind the shared HTTP contract"| E["Event-sourced ledger + projector (apps/eventsourced)"]
  E -->|"Part 4: schema v2 to v3 and later (upcasters on read)"| E2["Same store, new schema versions"]
  E -->|"Part 5 and 6: new event types, new projections"| E3["More event types, more read models"]
  E -->|"Part 7: outbox over the event table (NOT BUILT, Week 10)"| O["Events published to other systems"]
  O -->|"brokers, Week 11"| B["Durable asynchronous delivery"]
```

The lab builds both end states (the CRUD baseline and the event-sourced app are both in the repository, behind one HTTP contract: 43 shared tests in `LedgerContract` run in both apps) and documents the steps between them; it performs no migration. The memory adapters and the PostgreSQL adapters sit behind the same ports (`EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore`), so the storage choice is a second, independent migration (ADR-011).

## 3. From a CRUD ledger to an event-sourced ledger: four paths

### 3.1 What the safety net is, and what it is not

The shared contract (`LedgerContract`, 43 tests) pins the common behaviour: the story (earn 100, redeem 30, wallet 70 at version 2), the validation table, the error shapes, the field order of every body, the 404 and 405 shapes. It is the net for any step that keeps the HTTP contract. It does NOT cover the behaviours that CHANGE when the state model changes, and the product owner must accept them explicitly:

| Behaviour | CRUD baseline | Event-sourced app | Decision needed |
|---|---|---|---|
| a repeated `commandId` | earns twice (flaw 1) | 200 replay with `Idempotent-Replay: true`, one event | clients must send a stable key; a client that sends a new key per retry is not protected |
| a stale `expectedVersion` | accepted and ignored (flaw 2) | 409 `version_conflict` | clients must handle 409 as "reload and decide again" (20 INC-07) |
| `/balance` and `/history` right after a write | always current, never stale | may be stale by the poll interval plus the pass (PREDICTED), `stale` true | clients must use `/wallet`, the 201 body or a bounded poll (20 INC-05) |
| a past balance | 501 `not_supported` | `?asOfVersion=N` answers | new capability |
| an edit of history | possible, silent (`/lab/edit-transaction`) | impossible through the port; a correction is a new event | support procedures change (20 INC-12) |
| the id of a record | `TX-NNNNNN` from a global counter | `EV-NNNNNN` from the global position, gaps possible in jdbc | consumers must not assume gapless ids (20 INC-11) |
| a start with no database | n/a, memory only | storage `memory` by default, `jdbc` on request | operators must know which one they run (20 INC-09) |

### 3.2 The four paths at a glance

| Path | Idea | Main risk | History preserved? | Rollback after writes | Fits when |
|---|---|---|---|---|---|
| A. Opening balance (big-bang per member or for all) | write ONE event per member that carries the legacy balance, then route all traffic to the event-sourced app | the legacy history is not in the event store; "as of version 1" means "since migration" | no: the legacy table is kept as a read-only archive | reverse path needs a freeze: the balance is the replayed balance | the old history has no value or is untrustworthy (flaw 3 shows how it drifts) |
| B. Replay the legacy transactions as events | one event per legacy transaction in order, deterministic command ids, a reconcile at the end | the legacy history may not add up to the balance; the domain refuses an invalid history (a redeem larger than the balance at that time) | yes, but `recordedAt` becomes the migration time (17 section 8 item 15) unless the schema gains a business time | the same | the history is trusted and needed |
| C. Strangler by member or by route | a facade sends member X to the new app after X is migrated; ownership moves per member, never duplicated | two writers for one member during a mistaken cutover | per path A or B for each member | route the member back; the legacy balance must first be refreshed from the replayed balance | continuous service is required (D-24 strangler) |
| D. Dual write with a comparison period | write to both apps, read from one, compare | the baseline ignores `commandId`, so a retried dual write doubles on the baseline side only; partial failure leaves two truths | built over time | stop writing to the new side | almost never: prefer C; kept here to say why not |
| (E. change data capture from the legacy table) | derive events from row changes | an event "balance changed from 70 to 100" carries no intent (earn or correction? which reason?), only a delta | state changes, not domain facts | n/a | NOT built; mentioned because a team will ask |

### 3.3 Path A and B in detail (what the existing code allows)

Both paths write through the normal append path, so the version check, the idempotency key and the domain invariant apply to migrated history exactly as to live commands. What the lab already has, and what it does not:

| Need | The lab has | The lab does not have |
|---|---|---|
| a writer that creates events with a chosen command id and expected version | the HTTP commands accept `commandId` (pattern `^[A-Za-z0-9_-]{1,64}$`) and `expectedVersion`; `POST /lab/append-legacy` writes a v1 event | a bulk import tool or endpoint (NOT built); the migration writer would be a client of the HTTP contract |
| a re-runnable migration | the idempotent command: a deterministic id such as `mig-TX-000001` (letters, digits, hyphen: valid) makes a repeated batch a replay (200), not a second event (S08-03, ADR-004) | a "migration in progress" marker per member |
| detection of a concurrent live writer | `expectedVersion` equal to the number of rows already written: a live command that sneaks in makes the migration writer's next call 409 | a freeze of the legacy side (there is no freeze endpoint on the baseline; NOT built) |
| an opening-balance event | `PointsEarned` with a reason such as `MIGRATED_OPENING` (the reason pattern `^[A-Za-z0-9 _.-]{1,40}$` allows it) | a distinct event type for an opening balance or an adjustment (NOT built, part 5) |
| proof that the result is right | `GET /lab/reconcile` (replay versus read model versus snapshot), and `/wallet` versus the legacy balance per member | a reconcile against the LEGACY store (the lab compares only its own three views) |

Path B, step by step (ILLUSTRATIVE; the writer is a script that does not exist in the lab):

1. Freeze writes for the batch of members (a maintenance window or a per-member flag in the legacy app; not built).
2. For each member, read the legacy rows in order. For row i send `earn` or `redeem` with `commandId` = `mig-` plus the legacy transaction id, `points` = the row's points, `reason` = a mapped reason, and `expectedVersion` = i - 1.
3. A 422 `insufficient_points` means the legacy history is internally inconsistent (a redeem that exceeded the balance at that time, for example after a hand edit, flaw 3): the migration STOPS for that member and a person decides (use path A for that member, or fix the legacy data first). This is a feature: the domain refuses to import a history that violates its invariant.
4. When all rows are written, compare `/wallet` with the legacy balance; any difference is a defect in the data or the mapping.
5. Run `GET /lab/reconcile` after the projector has caught up (bounded poll on `/balance`): every member `ok` true.
6. Route traffic. Keep the legacy table read-only for a defined period.

Path A is the same without steps 2 and 3: one `earn` of the legacy balance per member with the opening reason, `expectedVersion` 0, `commandId` `mig-open-` plus the member id.

What migration does to time. `recordedAt` is the clock of the application at append time and is informational (17 section 8 item 15): a migrated event carries the migration time, not the date of the original transaction. If the business needs the original date, the event must carry it, which is a schema change (part 4 uses exactly this as the worked v3 example).

### 3.4 Path C: a strangler by member

The facade owns the route table (member to app); ownership moves per member, so no member ever has two writers (D-24). The lab has no facade (the two apps are two ports, 20801 and 20802); the table says what a real one must do.

| Step | Goal | What is done | Safety net | Rollback |
|---|---|---|---|---|
| E0 | the safety net | `LedgerContract` green on both apps; record S08-01 and S08-11 output | `bash scripts/test.sh all`, S08-01 | n/a |
| E1 | build the event-sourced side behind the same contract | already done in the lab | `EventSourcingContract`, S08-03..S08-09 | do not route |
| E2 | shadow reads | for a migrated member compare `/wallet` of both apps for every read the facade serves; log differences | the comparison itself; the baseline's `/wallet` has `version` = number of transactions, the event-sourced one the aggregate version: equal for a faithful path B migration | stop comparing |
| E3 | migrate a pilot group (for example 1 percent of members) | path A or B for those members while their legacy writes are frozen | per-member `/wallet` equality, `GET /lab/reconcile` | route the pilot members back after refreshing the legacy balance from the replayed balance |
| E4 | switch writes for the pilot group | route by member; clients start to see `stale`, 409 and replay answers | the contract differences of 3.1 communicated first | route back (see the rollback matrix) |
| E5 | widen in steps, watch the metrics of part 9 | repeat E3 and E4 per group | metrics | per group |
| E6 | end | the legacy ledger becomes an archive; delete the route table | all members migrated and reconciled | n/a |

What each step must NOT do. E2: never write to the new side from the comparison. E3: never migrate a member whose legacy writes are not frozen (a write between the read of the rows and the route switch is lost). E4: never run both apps as writers for one member at the same time (the baseline would accept a command that the event store never sees; the two balances then diverge and nothing can say which is right, which is the whole point of flaw 3).

Rollback after writes is NOT free: the event-sourced app accepted events the legacy ledger never saw. The legacy balance must first be refreshed from the replayed balance (`/wallet` of the event-sourced app), and the legacy history is then incomplete for the period; there is no automatic reverse migration.

## 4. Schema evolution beyond v1 (v1 to v2 to v3)

### 4.1 What the code does today

`EventSerde` writes schema 2 (`{"points":N,"reason":"..."}`, field order written by hand) and reads schemas 1 and 2. The upcast is ONE step, applied on READ only, in `toDomain`: a v1 `PointsEarned {"points":N}` becomes `PointsEarned(N, "LEGACY")`, a v1 `PointsRedeemed {"amount":N}` becomes `PointsRedeemed(N, "LEGACY")` (a field rename). The stored row is never rewritten: `GET /lab/events` shows `schemaVersion` 1 and the old field names after reads and after rebuilds (S08-09, `readingDoesNotChangeTheStoredEvent`). The code carries the instruction for the next step in a comment: add a step that turns the version-2 shape into the version-3 shape and chain it. Two properties of the current code decide everything below.

1. The reader is STRICT. `requireExactFields` demands exactly the fields of the schema: a v2 payload with an extra field, a missing field or a duplicate field is refused with `UnknownEventException`, and so is a schema above `CURRENT_SCHEMA` (`aSchemaVersionAboveTheCurrentOneIsRefused`, `aV2PayloadWithAMissingOrUnknownFieldIsRefused`). A strict reader gives no forward compatibility: even an ADDITIVE optional field needs a new schema version and every reader must know it before any writer emits it.
2. `CURRENT_SCHEMA` is both the version the code WRITES and the highest it can READ. A single constant cannot express "read 3, still write 2", which is exactly the first phase of a safe rollout. Splitting it into a read maximum and a write version is the first code change of any evolution (NOT built; PREDICTED to be small, one constant and `toNew`).

### 4.2 The compatibility matrix (PREDICTED from `EventSerde.toDomain`)

| Row written by | Instance reading it | Result |
|---|---|---|
| schema 1 (lab `append-legacy`) | current code | read through the upcast, reason `LEGACY` |
| schema 2 | current code | read as it is |
| schema 3 | current code (reads at most 2) | `UnknownEventException`: commands and `/wallet` of that member answer 500 `internal_error`, the projector stalls behind it for every member (20 INC-01 variant A) |
| schema 2 | a future reader that knows 3 | read through the v2 to v3 step |
| schema 2 with an extra optional field | current code | refused (strict reader) |

So the order of a roll-out is fixed: READERS first, WRITERS second (expand, then contract: D-24). During a rolling deploy of this single-process app every instance both writes and reads, so a window exists in which an old instance reads a row written by a new one; the two-release plan of 4.4 closes it.

### 4.3 Kinds of change and the tool for each

| Change | Example in this domain | Tool | Cost and trap |
|---|---|---|---|
| add a field with a sensible default | `occurredAt` (the business time), `channel` | a new schema version and an upcast step that supplies the default | every reader must know the version first (strict reader); decide what the default honestly means (4.4) |
| rename a field | v1 `amount` to `points` (shipped) | an upcast step | a step per rename; keep the old name only in the step |
| change a type or a unit | points as integers to a decimal | an upcast step IF the mapping is exact; otherwise a new event type | a lossy mapping is a semantic change (20 INC-04): the upcaster cannot know intent |
| change the meaning | "redeem" now includes expiry | a NEW event type, never a silent change of an old one | old events keep their old meaning; the new type needs its own rules (part 5) |
| split or merge types | split `PointsRedeemed` into reward and expiry | new types, plus an upcast that maps the old type to one of them when the mapping is unambiguous | ambiguity means a migration decision by the business, not code |
| remove a field | drop `reason` | stop writing it, keep reading it; the upcast step may drop it for the domain | history keeps the field in the stored row (it is never rewritten) |
| fix a wrong past fact | a mistaken earn | a compensating event (20 INC-12), never a schema change | the vocabulary needs an adjustment type (part 5) |

### 4.4 Worked example: schema 3 adds `occurredAt` (ILLUSTRATIVE design, NOT built)

Why this example: a migration (part 3, path B) needs the ORIGINAL date of each legacy transaction, and `recordedAt` is the append time (17 section 8 item 15). The new payload is `{"points":N,"reason":"...","occurredAt":"2026-01-05T10:00:00Z"}` (the same UTC ISO-8601 seconds format as `recordedAt`).

| Step | Change | Evidence it is safe |
|---|---|---|
| 1 | split the constant: read maximum 3, write version 2 | existing tests unchanged; new test: a v3 payload is read |
| 2 | add the v2 to v3 step: `occurredAt` defaults to the row's own `recordedAt`; this needs envelope data, and today's steps receive only the payload tree, so the step signature must receive the stored event (a small change, PREDICTED); chain v1 to v2 to v3 | golden tests: v1 to v3, v2 to v3, v3 as it is; `readingDoesNotChangeTheStoredEvent` extended |
| 3 | decide whether the DOMAIN needs the field. `PointsEarned(long points, String reason)` and `PointsRedeemed` are records used by every switch; adding a component touches every constructor and test. If only the read model needs the date, carry it in the history row and keep the domain unchanged: do not put a field on an event that no rule reads | review |
| 4 | release 1: deploy the readers (step 1 and 2), still writing v2 | S08-09 style check on a copy: legacy rows and v2 rows read correctly; no instance writes v3 yet |
| 5 | release 2: switch the write version to 3 (`toNew`); the migration writer can now send the original date | a v3 row is read by every running instance |
| 6 | update the pinned expectations on purpose: `EventSerdePlainTest.currentSchemaIsTwo`, `EventSourcingContract` (commands write the current schema, lab info `schemaVersion`), `LedgerContract` (info), `EventSourcedBehaviourTest`, the scenarios S08-01 and S08-09 (grep `schemaVersion`); the red tests are the point | the diff of the expectations is reviewed with the upcaster |
| 7 | rebuild the read model if its shape changed (a new column); delete the snapshots only if the meaning of the balance changed (snapshots hold `version` and `balance` only, so an added date does not touch them) | `GET /lab/reconcile` consistent |
| 8 | contract: a new `occurredAt` in `/history` entries is an ADDITIVE change of the HTTP contract; the shared contract pins the field order of every body, so it changes in one place and both apps follow | `LedgerContract` |

There is NO downcast: an old reader cannot read a v3 row at all, and no step turns v3 back into v2 (17 section 8 item 11). Rolling the writer back leaves the v3 rows in place; the only safe repair is rolling the READERS forward (20 INC-01).

### 4.5 Upcast on read versus rewriting the store

| Approach | What happens | For | Against |
|---|---|---|---|
| upcast on read (the lab) | old rows stay as written; the code converts each time a row is read | history is never touched; a wrong upcaster is repaired by a code rollback (20 INC-04); no downtime | the chain grows with every version and every reader pays for it; each step needs golden tests; old readers break on new rows |
| rewrite in place | an offline job updates the rows to the new schema | readers see one shape; the chain stays short | the immutability promise is broken once; a bug rewrites history for ever; needs a backup and a window; derived data must be rebuilt |
| copy and transform | read the old store, write a NEW store through the transform, switch | the old store stays as a fallback; a verified cut-over | double storage; the global positions and ids change, so everything that stored a position (the checkpoint, any consumer) must be reset; a reconcile per member is mandatory |
| weak or schemaless events | tolerant readers, optional fields everywhere | few versions | meaning drifts silently; the strictness of this lab exists to avoid exactly that |

The lab chooses the first (ADR-010) and the cost is the one in the third column: it gets heavier with age, which is why schema evolution is a long-term cost (D-15) and why ADR-016 asks whether you need history at all.

### 4.6 What a schema change does to the derived data

| Derived data | Effect | Action |
|---|---|---|
| snapshots (`version`, `balance`) | unaffected by an added field; WRONG after a change in the meaning of the balance | delete them all (`POST /lab/snapshot/delete?member=all`); they are rebuilt at the next interval; they are only an optimisation (ADR-009) |
| the read model (`wallet_view`, `history_view`) | needs a rebuild when its shape or its derivation changes | `POST /lab/projection/rebuild` on a quiet system; it pauses projection while it runs and replays through the CURRENT code (20 INC-06) |
| the HTTP contract | an additive field is compatible for tolerant clients, not for the strict shared contract | change the contract suite first, in one place |
| clients that cache history | see the new field only after a refresh | communicate |

## 5. Adding event types (for example `PointsExpired` and `PointsAdjusted`)

Today there are two types, sealed: `WalletEvent permits PointsEarned, PointsRedeemed`. Adding a type is mostly guided by the compiler, with three places it cannot guide.

| Step | What | Note |
|---|---|---|
| 1 | add the record and put it in the `permits` clause | every `switch` over `WalletEvent` without a default branch stops compiling: `WalletState.apply`, `EventSerde.typeName`, and the projection helpers `pointsOf`, `reasonOf` and the balance switch in `ProjectionService.applyLocked`; each must decide what the new type does to the balance |
| 2 | add the decision rule to `WalletRules` (for example an adjustment may be negative, an expiry may not exceed the balance) | the domain stays pure; the new rule gets its own plain tests (given, when, then: ADR-015) |
| 3 | teach `EventSerde`: a type name, a payload shape per schema version, `toDomain` | an old reader answers `UnknownEventException` for an unknown type: READERS first, as in 4.2 |
| 4 | places the compiler does NOT see, because they use strings: `ReconciliationService.checkHistory` (it knows `PointsEarned` and `PointsRedeemed` by name and reports any other type as "has an unknown type"), the type check in `LabController.appendLegacy`, and the `type` values that clients see in `/history` | grep for the type names; extend the reconcile test (`historyRowsThatDoNotAddUpAreFlaggedEvenWhenTheBalanceIsRight` is the neighbour) |
| 5 | the command: a new endpoint or a new `type` of command, with its own idempotency key and order of checks | the HTTP contract and the shared suites change first |
| 6 | an event that is not caused by a request (an expiry) needs a producer: a scheduled command with a deterministic `commandId` such as `expire-M1-2027-01`, so that a rerun is a replay (ADR-004) | the clock is injected (`java.time.Clock`), so a test can run the expiry at a chosen time |

An honest note on the vocabulary: with only earn and redeem, a correction is awkward (20 INC-12): a mistaken earn can be undone only by a redeem, which the domain refuses when the member already spent the points. A `PointsAdjusted` type with its own rule (and a mandatory reason) is the usual answer; it is a modelling decision for the business, not a technical one.

## 6. Adding a projection (a new read model)

The lab has ONE projector (`ProjectionService`, checkpoint name `wallet-projection`, one `ReentrantLock`) and ONE wallet-shaped read model. The ports already allow more: `CheckpointStore` is keyed by name, and every pass is "events after my checkpoint". A new projection, for example "points per reason per month", is added like this (ILLUSTRATIVE, NOT built).

| Step | What | Why |
|---|---|---|
| 1 | define the question and the new tables (or a new `ReadModelStore`-like port: the existing one is wallet specific: `WalletView`, `HistoryEntry`) | a read model is shaped by its query |
| 2 | give the projector its OWN checkpoint name | so it can start from position 0 without disturbing the wallet projection |
| 3 | build it from position 0 while the old projection keeps serving | a rebuild is O(total events), PREDICTED, blank measurement in 11-PERFORMANCE; the batch size is `coinledger.projection.batch` |
| 4 | make the new projection idempotent per (member, version) like the wallet one, with a primary key as the last line of defence | duplicates and re-reads happen (20 INC-08) |
| 5 | verify: a check like `ReconciliationService` for the new shape (replay versus projection), not just a look | a derived view is untrusted until compared |
| 6 | switch the reads, keep the old one for a period, then drop it | rollback is the old read path |

Three things the lab would need to change: the single lock means two projectors in one process would serialise (fine for correctness, a bound on throughput, PREDICTED), the status endpoint shows one checkpoint, and the worker failure counter is exposed nowhere (17 section 8 item 20), which matters more with two projectors.

## 7. Towards an outbox and Week 10 (NOT BUILT)

Today the stored events are consumed by ONE in-process consumer, the projector, which pulls "everything after my checkpoint" (ADR-006). Nothing is published to anyone else. Week 07 built an in-process event bus with idempotent consumers; Week 10 adds the transactional outbox and sagas; Week 11 adds brokers. The step this week prepares is "turn a STORED event into a PUBLISHED one without losing or inventing one".

| Option | Idea | Fit with this design | Problem |
|---|---|---|---|
| A. The event table is the outbox | a publisher polls `position > its own checkpoint` (a second checkpoint name), publishes each event, advances the checkpoint | natural: the events are already durable, ordered by a global position and per member by version; the projector is the same pattern with a different consumer | at-least-once: a crash between publish and checkpoint republishes; every consumer must be idempotent by event id or (member, version) (Week 07 pattern); a failing publish stops the publisher (the head-of-line trade of 20 INC-01) |
| B. A separate outbox table written in the same transaction | one more table, one more writer | redundant here: the event row IS the durable record written in the append transaction | extra storage and a second cleanup |
| C. Change data capture on the WAL | a tool reads the PostgreSQL log and emits rows | no polling load, no code in the app | an operations burden; Week 11; a tool the lab does not install |
| D. Publish from the command handler after the append | `publish(event)` after `append` returns | simplest to write | the DUAL WRITE problem: a crash between the append and the publish loses the publication for ever; never do this |

What option A needs from the store, and what the lab already provides: the commit order must equal the position order, otherwise a poller can skip an event whose transaction commits late. That is the reason for `pg_advisory_xact_lock(8008)` in `JdbcEventStore.append` (ADR-012); the memory store appends atomically under one lock. The cost is the ceiling of one writer at a time across all members (17 section 8 item 3; ILLUSTRATIVE: 2 ms per append transaction is about 500 appends per second, a measurement is BLANK in 11-PERFORMANCE). Gaps in positions are harmless to a poller that reads `position >` its checkpoint (20 INC-11). Per-member order is the version, so a consumer that needs per-member order can rely on it.

What is NOT built: the publisher, a second checkpoint, a broker, a schema registry for the published language (the schema versions of part 4 would need to travel with the message), consumer-side idempotency across processes, sagas and compensation (Week 10), retries with back-off and dead-lettering, and any security on the stream (known defect 5). Defect 4 of 17 section 8 says the same from the other side: the projector is pull based and nothing is pushed.

## 8. What is not built (the honest list)

| Missing piece | Why it matters | Related |
|---|---|---|
| a bulk import or migration tool, a freeze of the legacy side, a reconcile against the legacy store | part 3 is a description, the lab has two apps and no path between them | 17 section 8 item 1 |
| erasure: crypto-shredding or a redaction event | events are immutable and never deleted; a deletion request cannot be met by deleting rows; no compliance outcome is claimed | 17 section 8 item 6, 20 INC-12 |
| more than one upcast step, a breaking change that needs a new type, a downcast for old readers, a split of read and write schema versions | only v1 to v2 exists and is tested | 17 section 8 item 11 |
| validation of a snapshot on every load; a snapshot built from a full replay at the interval | a corrupted snapshot can be trusted and copied forward until reconciliation or a delete | 17 section 8 items 10 and 19 |
| a retention policy for the dedupe key; scoping of the key by time | (member, `commandId`) is kept for ever in the event table; the same id on two members is two commands | 17 section 8 item 14 |
| a business time on the event | `recordedAt` is the append time, informational | 17 section 8 item 15 |
| an outbox, change data capture, a broker, sagas | other systems cannot subscribe | 17 section 8 item 4, Weeks 10 and 11 |
| a second projector, per-projection status, exposed worker failure counters, a stall alarm | a bad event stalls all members and nobody is told | 17 section 8 item 20, 20 INC-01 |
| partitioning, archiving or truncating old events; snapshots by time | the event table only grows; a full replay and `reconcile` are O(total events) | 17 section 8 item 13 |
| a concurrent projector, a lock per member | one lock for every projector operation; a rebuild pauses projection | 17 section 8 item 12 |
| authentication and authorisation, per-role database access | any local process can write events; the application role owns the schema | 17 section 8 items 5 and 17 |
| a measured comparison of the two apps | every performance statement in these documents is a PREDICTED direction with a BLANK table | 11-PERFORMANCE |
| the jdbc runtime behaviour | read, never executed | 17 section 8 items 9 and 22 |

## 9. Phased rollout of an event-sourced ledger (ILLUSTRATIVE, ASSUMPTION; not built)

| Phase | Scope | Exit criteria (thresholds are ASSUMPTIONS, blank until chosen) | Rollback |
|---|---|---|---|
| P0 | the contract and the safety net in the legacy app; an idempotency key if missing | contract green; duplicate rate known | none needed |
| P1 | the event-sourced app in shadow: receives copies of commands for a pilot group, answers nobody | `/wallet` equals the legacy balance for every pilot member; reconcile ok | stop sending copies |
| P2 | pilot writes by member, legacy frozen for those members | no divergence for N days; 409 and replay rates understood; support trained on `stale` | route the pilot back after refreshing the legacy balance |
| P3 | widen by groups | the metrics below stay inside their budgets | per group |
| P4 | read model consumers move to the new reads; the legacy ledger becomes an archive | no reads of the legacy ledger for N days | keep the archive, read-only |
| P5 | outbox (Week 10) | publisher lag and duplicate rate known | stop the publisher |

What to watch (ILLUSTRATIVE; every threshold BLANK; the lab exposes some of these today and lacks others):

| Metric | Source in the lab | Gap |
|---|---|---|
| projector lag in events | `lagEvents` in `GET /lab/projection/status` | a stall alarm needs the previous reading |
| stale read rate | the `stale` flag in `/balance` and `/history` | not counted anywhere |
| 409 `version_conflict` and 200 replay rates | HTTP status of commands | not counted; no metrics endpoint (only `health` is exposed) |
| reconcile problems | `GET /lab/reconcile` | O(total events), a lab tool (17 section 8 item 13) |
| rebuild duration | the time of `POST /lab/projection/rebuild` | not recorded |
| worker failures, snapshot failures | in memory counters | exposed nowhere (20 section 6 item 2) |
| 500 rate and database errors | the log (`unexpected error`) | no metric; health ignores the database |

## 10. Rollback matrix

| Change | How to go back | What is lost or left behind |
|---|---|---|
| a reader that knows a new schema | roll the code back | nothing; rows are unchanged |
| a writer that emits a new schema | the rows stay; roll the READERS forward; rolling the writer back does not remove them | nothing is lost, but old readers stay broken for those rows (20 INC-01) |
| a bad upcaster | roll the code back; rebuild the read model again; delete the snapshots if the balance meaning changed | decisions taken on the wrong balance during the window (20 INC-04) |
| a new projection | stop it and drop its tables; the old read path was never removed | the effort |
| a rebuild | run it again | the read model is empty or partial while it runs |
| a new event type | rows of that type stay; old readers refuse them | readers must be rolled forward |
| migration path A or B, after writes | refresh the legacy balance from `/wallet` and route back | the legacy history is incomplete for the period |
| the outbox publisher | stop it | republished duplicates are possible when it restarts (at-least-once) |
| the storage switch memory to jdbc | start with `--storage memory` | the events written to PostgreSQL are not visible in memory mode (20 INC-09); they are not deleted |

## 11. Risks of the migration

| Risk | Mitigation |
|---|---|
| clients treat `stale`, 409 or a 200 replay as errors | communicate the contract differences of 3.1 before the first pilot; client tests for each |
| a migrated history that does not add up | path B stops at the first 422 and a person decides; path A drops the history on purpose |
| two writers for one member | ownership per member, one route table, a freeze on the legacy side |
| the original dates are lost | schema 3 with a business time before migrating, or accept the migration time |
| an upcaster changes the meaning of old events | golden tests, a second reviewer, a copy-store comparison before deploy (20 INC-04) |
| a poison event stalls the projector | readers before writers; an alarm on a stalled checkpoint (20 INC-01) |
| the team cannot maintain event schemas | ADR-016: do not adopt (D-15: highest skills cost) |
| the advisory lock becomes the ceiling | measure first; the alternative is a per-member scheme that must keep the commit order for any poller (17 section 8 item 3) |
| erasure obligations | decide the design (crypto-shredding or redaction) BEFORE the first production event (17 section 8 item 6) |

## 12. A drill built only from existing scripts and endpoints (verify on the Mac)

The scenarios are the proven-by-design part: they start and stop the apps themselves, so ports 20801 and 20802 must be free (a running instance of either app is stopped first by the scenario).

```bash
# working directory: week-08; Java 21, Maven and curl on the Mac; no database needed for these
bash scripts/build.sh all
bash scripts/test.sh all                     # prints app=NAME tests_run=N failures=N errors=N skipped=N per app (verify on the Mac)
bash scripts/run-scenario.sh S08-01          # the story on both apps: parity of the common contract
bash scripts/run-scenario.sh S08-11          # the comparison table CRUD versus event sourcing (numbers read from both apps)
bash scripts/run-scenario.sh S08-09          # schema evolution without losing history (the v1 to v2 step)
bash scripts/run-scenario.sh S08-07          # rebuild and reconciliation, with the baseline drift as the contrast
```

A path B migration in miniature, by hand, from the existing HTTP endpoints only (PREDICTED outputs; both apps running with the lab on: `bash scripts/start.sh --app eventsourced --lab` and `bash scripts/start.sh --app crud --lab`). The ledger of the CRUD app plays the legacy system; the event-sourced app is the target.

```bash
# working directory: week-08
B=http://127.0.0.1:20801 ; C=http://127.0.0.1:20802 ; H='X-CoinLedger-Lab: 1' ; J='Content-Type: application/json'
curl -sS -X POST -H "$H" "$B/lab/reset" ; echo ; curl -sS -X POST -H "$H" "$C/lab/reset" ; echo     # PREDICTED: {"status":"reset"} twice

# 1. the legacy ledger gets three transactions
curl -sS -X POST "$C/api/v1/members/M1/earn"   -H "$J" --data '{"commandId":"leg-1","points":100}' ; echo   # PREDICTED: 201, TX-000001
curl -sS -X POST "$C/api/v1/members/M1/redeem" -H "$J" --data '{"commandId":"leg-2","points":30}'  ; echo   # PREDICTED: 201, TX-000002, balance 70
curl -sS -X POST "$C/api/v1/members/M1/earn"   -H "$J" --data '{"commandId":"leg-3","points":50}'  ; echo   # PREDICTED: 201, TX-000003, balance 120
curl -sS "$C/api/v1/members/M1/history" ; echo        # PREDICTED: three entries, versions 1..3, eventId TX-000001..3

# 2. replay them into the event-sourced app: deterministic command ids, expectedVersion = rows already written
curl -sS -X POST "$B/api/v1/members/M1/earn"   -H "$J" --data '{"commandId":"mig-TX-000001","points":100,"reason":"MIGRATED","expectedVersion":0}' ; echo   # PREDICTED: 201, EV-000001, version 1
curl -sS -X POST "$B/api/v1/members/M1/redeem" -H "$J" --data '{"commandId":"mig-TX-000002","points":30,"reason":"MIGRATED","expectedVersion":1}'  ; echo   # PREDICTED: 201, version 2, balance 70
curl -sS -X POST "$B/api/v1/members/M1/earn"   -H "$J" --data '{"commandId":"mig-TX-000003","points":50,"reason":"MIGRATED","expectedVersion":2}'  ; echo   # PREDICTED: 201, version 3, balance 120

# 3. compare
curl -sS "$C/api/v1/members/M1/wallet" ; echo         # PREDICTED: {"memberId":"M1","balance":120,"version":3}
curl -sS "$B/api/v1/members/M1/wallet" ; echo         # PREDICTED: {"memberId":"M1","balance":120,"version":3}   (equal: the migration is faithful)
curl -sS "$B/lab/reconcile" ; echo                    # PREDICTED, once the projector caught up: "consistent":true

# 4. re-run step 2: the migration is idempotent
curl -sS -i -X POST "$B/api/v1/members/M1/earn" -H "$J" --data '{"commandId":"mig-TX-000001","points":100,"reason":"MIGRATED","expectedVersion":0}'
                                                      # PREDICTED: 200 and the header Idempotent-Replay: true (the replay is judged BEFORE the stale expectedVersion), no new event
curl -sS "$B/lab/events?member=M1" ; echo             # PREDICTED: still three events; recordedAt is the time of this drill, not of the legacy rows
```

What the drill proves and what it does not: it shows that a faithful path B migration is possible with the current contract, that a re-run is a replay, and that a concurrent writer would be detected by `expectedVersion`. It does not show a freeze, a bulk tool, original dates, or a migration of a history that does not add up. It is a drill, not one of the 12 scenarios, and no assertion counts apply.

## 13. What this document does not claim

No migration was performed; no effort, duration or count is a measurement; no claim is made that event sourcing is better, faster or simpler than the CRUD ledger: the criterion that would show an advantage is a requirement for history, audit or replay, and the event-sourced app does more work per command (an append and an asynchronous projection, PREDICTED), so the PREDICTED direction of throughput and latency is "not better", with a BLANK measurement table in 11-PERFORMANCE and the reasoning that would be wrong if the append path were cheaper than the baseline's lock and list update. The paths of part 3, the schema 3 design, the new event types, the new projection and the outbox are designs, not code. Nothing here is a statement about legal erasure or audit requirements; the design makes certain approaches possible and the lab does not build them (17 section 8 item 6). Predicted behaviour of PostgreSQL, Hikari and Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 is UNVERIFIED until checks C-01, C-03, C-14 and C-15 have run.

## 14. One-minute summary

Adopt event sourcing only when history, audit or replay is a requirement (ADR-016); for idempotency or a version guard alone, a key and a version column on a CRUD ledger are cheaper. Migrate per member behind the shared contract: an opening balance (history dropped) or a replay of the legacy rows (history kept, dates lost unless the schema gains a business time), with deterministic command ids so a re-run is a replay, `expectedVersion` to detect a concurrent writer, a freeze on the legacy side and a reconcile at the end. Evolve schemas with upcasters on read: readers first, writers second, golden tests for every step, never rewrite the store, and know that a strict reader and a single schema constant make even an additive field a two-release change. Add event types with the compiler and a grep for the strings; add projections with their own checkpoint and a rebuild. Treat an outbox over the event table as the next step (Week 10) and list what is not built before anyone says "done".
