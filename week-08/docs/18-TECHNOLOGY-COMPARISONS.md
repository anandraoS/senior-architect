# 18 - Technology comparisons (Week 08, CoinLedger event-sourced loyalty wallet)

Status: GENERATED / NOT EXECUTED. Nine comparisons, each with a question, criteria, exact commands (where the lab can run them), a PREDICTED observation with its reasoning, the counterexample that would prove the prediction wrong, and a BLANK result table. Nothing here was compiled, started, run or measured. Where a statement concerns a product the lab does not use (an event-sourcing framework such as Axon, a dedicated event-store database such as EventStoreDB, Kafka, a change-data-capture tool, a cloud service), it is an ASSUMPTION built from general knowledge at generation time and is UNVERIFIED: none of these products was resolved, started or read on the generation machine, names, versions, licences and feature sets change, and the Spring Boot 4 compatibility of any framework is unknown. Commands that depend on macOS, Maven resolution, build-helper-maven-plugin, the PostgreSQL driver, Docker, Spring Boot 4.0.0, Spring 7, Tomcat 11 or Jackson 3 are "verify on the Mac". Labels: PREDICTED (derived from the code by reading, with the reasoning), ASSUMPTION, UNVERIFIED, ILLUSTRATIVE, ESTIMATE, COUNTED BY READING (a line or file count taken with `find` and `wc` on the generated sources; indicative, includes comments and blank lines). The data is invented (member `M1`, commands `c-0001` and `c-0002`); the only secret of Week 08 is the per-run database password of the jdbc mode, which travels only through the environment variable `CL_DB_PASSWORD` and is never written in a document or on a command line.

Rule of this document (brief section 10 and the common rule of the week): no comparison claims that event sourcing, CQRS or this hand-built store is better, faster or simpler without stating the criterion. Where a direction is predicted it comes with the reasoning and with the observation that would falsify it. No comparison claims a throughput or latency difference between the event-sourced app and the CRUD baseline; the event-sourced app does more work per command (an append in a transaction that first takes an advisory lock, plus an asynchronous projection of the same event), which is stated as a PREDICTED direction, and every measurement table is blank.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md](adr/ADR-001-crud-ledger-baseline-versus-event-sourced-ledger.md), [adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md](adr/ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md](adr/ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md](adr/ADR-005-cqrs-separate-read-model-and-its-staleness-contract.md), [adr/ADR-006-pull-based-projector-with-checkpoint.md](adr/ADR-006-pull-based-projector-with-checkpoint.md), [adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md](adr/ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [adr/ADR-010-event-schema-evolution-with-upcasters.md](adr/ADR-010-event-schema-evolution-with-upcasters.md), [adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md](adr/ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md](adr/ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04, D-06, D-15), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

Index: CMP-01 this hand-built store versus an event-sourcing framework (Axon); CMP-02 versus a dedicated event-store database (EventStoreDB); CMP-03 versus Kafka used as the log; CMP-04 versus a plain table with an audit trail (and the CRUD baseline of the lab); CMP-05 poll-based projector versus transactional outbox or change-data-capture; CMP-06 snapshots versus replaying the whole stream; CMP-07 upcasting on read versus rewriting stored events versus a new event type; CMP-08 append concurrency: optimistic version plus advisory lock (the lab) versus per-stream pessimistic locking versus constraints alone; CMP-09 a strong read from the stream versus an eventual read from the read model.

Decision matrix context: [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) decision D-15 (CRUD, CQRS or event sourcing) says "Choose when: history and replay have business value; do NOT choose when: the team cannot maintain event schemas or the domain is simple CRUD". Every comparison below is conditional on the access pattern, the invariants and the team, never universal.

## CMP-01 This hand-built store versus an event-sourcing framework (Axon Framework, with Axon Server or a relational event store)

Question. What does a framework give that the lab writes by hand, and what does writing it by hand teach that a framework hides?

Criteria: code to write and own, concurrency and idempotency model, projection and checkpoint handling, snapshots, schema evolution, testing support, infrastructure, learning curve, version and compatibility risk, lock-in.

Counted where the lab spends its code (COUNTED BY READING, main sources of `apps/eventsourced`, 64 files and 5,674 lines in total, comments and blanks included):

| Package | Role | Files | Lines |
|---|---|---|---|
| `domain` | the aggregate: events, state, rules, exceptions | 8 | 320 |
| `application` | command handler, query service, projector service and worker, snapshot service, reconciliation, serde and the small result types | 17 | 1,499 |
| `application.port` | the four store interfaces and their value types | 11 | 398 |
| `adapter.memory` | in-memory stores | 4 | 393 |
| `adapter.jdbc` | PostgreSQL stores and schema applier | 6 | 699 |
| `web` | controllers, strict JSON, error handler, lab guard and lab controller | 10 | 1,583 |
| `config` | properties, startup checks, wiring | 7 | 744 |
| root | the application class | 1 | 38 |

Reading of the count: the pure business rule of the whole app (`domain`) is 320 lines of which the rules and the state are a small part; everything else is mechanism (stores, projector loop, serde, retry, snapshots, reconciliation) and web or lab surface. That mechanism is what a framework would supply. The count is indicative: comments are generous, and the lab surface (`LabController` alone is 395 lines, the lab guard 216, `LegacyAppender` 64) exists to make the mechanism observable, not to run a loyalty programme.

| Capability | Lab (hand-built, from the code) | Axon Framework (ASSUMPTION, UNVERIFIED for Spring Boot 4) |
|---|---|---|
| Aggregate and command handling | `WalletRules.decideEarn` and `decideRedeem` (static, pure), `WalletState.apply`, `WalletCommandHandler` (order of checks, replay, retry) | annotated aggregate classes with command-handler and event-sourcing-handler methods; a command bus routes commands |
| Concurrency on append | `EventStore.append(memberId, expectedVersion, event)` returns `Appended`, `Duplicate` or `Conflict`; the handler retries up to 3 attempts in total when the client sent no expected version | the aggregate's sequence number is checked by the event store, and a conflict is raised as an exception; retry behaviour is a configurable concern (verify) |
| Idempotent commands | `(member_id, command_id)` unique constraint, replay answers the original result | not a built-in default for an HTTP client's retry (a deduplication mechanism has to be configured or written; verify) |
| Event store | the `EventStore` port with two adapters (memory, PostgreSQL) | an event store of its own product (Axon Server) or a relational or document store through its storage engine (verify) |
| Projection delivery | `ProjectionService` plus `ProjectionWorker`: pull, checkpoint row, held events, rebuild by clearing the read model and replaying | event processors, usually tracking processors with a stored token, with replay by resetting the token (verify) |
| Snapshots | `SnapshotService`, every `coinledger.snapshot.every` events, best effort, failure counted and swallowed | a snapshot trigger definition configured per aggregate (verify) |
| Schema evolution | `EventSerde.toDomain` with one upcast step from schema 1 to 2, on read | a revision annotation and upcaster chains (verify) |
| Testing | `*PlainTest` classes in a given-when-then style over the memory store or fakes (ADR-015) | an aggregate test fixture with given, when and then phases (verify) |
| Sagas and process managers | none (Week 10) | a saga facility (verify) |
| Operability | one JVM, one optional PostgreSQL; the lab status and reconcile endpoints | an additional server or its tables, its dashboard, its own upgrade path |
| Risk in this lab | the hand-built code is read, tested by 314 declared tests of the event-sourced app, and never executed | the whole dependency: no framework version was resolved or checked for Boot 4 and Java 21 on the generation machine (17 section 8 item 7 covers Boot 4.0.0 itself) |

PREDICTED observation. A framework would let a team write the wallet in far fewer lines than 5,674, because the stores, the projector loop, the retry and the plumbing of snapshots and upcasting are supplied. The price is a vocabulary and a set of conventions to learn, a dependency whose upgrade path the team does not control, and some behaviour (retry policy, what happens when a handler throws, how a replay is triggered) that must be read in the framework instead of in 100 lines of your own code. Reasoning: the lab's `WalletCommandHandler` is 141 lines and its retry is a bounded loop you can read; the same decision in a framework lives in configuration and documentation. This prediction would be wrong if the framework's defaults for idempotency, replay and upcasting turn out to need as much glue code as the lab contains, which only a prototype on the Mac can show; the lab does not contain one.

Counterexample. For ONE aggregate type, a small team and a requirement to keep dependencies minimal (a regulator-facing service with a short list of approved libraries), the hand-built store is cheaper to approve and to understand, and the 5,674 lines are a fixed cost that does not grow with the second aggregate as fast as the first. For ten aggregate types, sagas and subscription queries, the framework wins on every criterion above except lock-in.

Experiment (the lab can count its own mechanism; it cannot run a framework). Working directory: `week-08`.

```bash
# lines of main source per package of the event-sourced app (COUNTED BY READING method; paths contain no space inside week-08)
for d in domain application application/port adapter/memory adapter/jdbc web config; do
  printf '%s ' "$d"; cat apps/eventsourced/src/main/java/com/senior/coinledger/$d/*.java | wc -l
done
```

Blank result table.

| Check | Command | Predicted | Observed | Date |
|---|---|---|---|---|
| lines per package | the loop above | domain 320, application 1,499, port 398, memory 393, jdbc 699, web 1,583, config 744 (the `application` line counts only the files directly in that folder, so `port` is counted on its own line) | | |
| prototype of the same wallet in a framework | not run (dependency not available) | not applicable | not applicable | |

## CMP-02 This hand-built store versus a dedicated event-store database (EventStoreDB and similar products)

Question. What does a database designed for events give that a relational table with two unique constraints does not, and what does it cost to run?

Criteria: the append contract (expected version, idempotency), reading a stream, subscriptions and the global order, projections inside the store, retention and deletion, backup and recovery, operations, ARM64 and licence, team skills.

| Criterion | Lab: PostgreSQL `events` table (jdbc mode) | Dedicated event-store database (ASSUMPTION, UNVERIFIED: the product name, licence, image and feature set must be checked) |
|---|---|---|
| Append with an expected version | unique `(member_id, version)` plus the comparison under `pg_advisory_xact_lock(8008)`; a unique violation is translated to `Conflict` after the transaction rolled back | an expected-revision argument on the append call is the native model |
| Idempotency per command | unique `(member_id, command_id)`, replay answered with the original body | usually an event id supplied by the client and de-duplicated by the server (verify the window) |
| Read one stream in order | `WHERE member_id = :m AND version > :v ORDER BY version` | a stream read |
| All events in a global order for a projector | `position` from `event_position_seq`, `readAfter(position, limit)`, a checkpoint row; commit order equals position order because appends are serialised | an all-events stream or position plus catch-up subscriptions that push to the consumer; a persistent subscription keeps the checkpoint in the server (verify) |
| Push versus pull | pull only (poll-ms 100 by default) | push subscriptions (ASSUMPTION), lower latency, an extra component to monitor |
| Projections inside the store | none: the projector is application code | some products offer server-side projections; whether to use them is itself a debated choice (verify) |
| Deleting or archiving a stream | not built; the table grows for ever (17 section 8 items 6 and 14) | stream-level soft and hard delete and a reclaim of space exist in some products (verify); the privacy question remains yours |
| Backup and point-in-time recovery | the PostgreSQL ecosystem (managed services, dumps, WAL archiving) | the product's own tools |
| Operations in this lab | one container in Compose (512 MB limit) | one more server to run, upgrade and learn; ARM64 image availability UNVERIFIED |
| Where the lab's design would change | n/a | the port stays; the adapter would be new; the projector contract (position-based) fits only if the product exposes a global position |

PREDICTED observation. For one aggregate type and a modest write rate, the relational table gives all four things the lab needs (atomic conditional append, idempotency key, ordered stream read, an ordered global read) with tools a team already operates; a dedicated product gives push subscriptions and stream-level features that matter when there are many consumers, many streams and a team that wants event sourcing to be the platform. The relational design pays with one global lock (a throughput ceiling by construction, 17 section 8 item 3) and with polling. Reasoning: the lock serialises ALL appends so the pull projector cannot skip a late commit; a store that numbers events at commit time does not need it. This prediction would be wrong if the product's guarantee for a global order under concurrent appends is weaker than assumed, or if the relational lock is not the bottleneck at the actual write rate, which depends on the append time (19 section "Where the serialisation points are").

Counterexample. If the roadmap has many event-sourced aggregate types, many consumers and a need for low-latency push, the dedicated product moves the cost from "build and operate a projector, a lock and a checkpoint" to "operate one more database"; the break-even is a team decision, not a code property. If the organisation already runs PostgreSQL well and has one aggregate type, the table wins.

Experiment: none can run (the product is not part of the lab and no image was verified). What the lab CAN show is the append contract on PostgreSQL: `bash scripts/run-scenario.sh S08-10` (jdbc parity and concurrency, needs the database: `bash scripts/db-up.sh`, verify on the Mac) and the three adapter tests with `bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest'`.

Blank result table.

| Check | Command | Predicted | Observed | Date |
|---|---|---|---|---|
| jdbc append contract | `bash scripts/test.sh eventsourced --with-db --tests '*AdapterTest'` | 25 declared tests pass (30 database-gated tests with `EventSourcedJdbcBehaviourTest`) | | |
| scenario S08-10 | `bash scripts/run-scenario.sh S08-10` | 51 assertions pass; exits 2 without the database | | |
| dedicated product | not run | not applicable | not applicable | |

## CMP-03 This hand-built store versus Kafka used as the log

Question. Can a Kafka topic be the event store of this wallet, and where does Kafka belong in the design instead?

Criteria: conditional append per stream, per-member ordering, idempotent commands, reading one stream, retention and compaction, replay by consumers, throughput, operations.

| Criterion | Lab: PostgreSQL events table | Kafka topic keyed by member id (ASSUMPTION; [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) section "Streaming": partitioned append-only log, offsets, consumer groups, retention-based replay, ordering per partition only) |
|---|---|---|
| "Append only if the stream is at version n" | yes: the store compares and the constraint refuses a stale writer (409 `version_conflict`) | no per-key conditional append; a producer cannot say "only if the last event for this key is n"; two writers can both publish version n+1 and the conflict is discovered by a consumer afterwards |
| Idempotent command | `(member_id, command_id)` unique; a replay is answered immediately with the original result | an idempotent producer protects the producer's own retries; the same command arriving from a second client is a second record; dedup has to be built in a consumer |
| Synchronous answer with the balance after the event | the 201 carries `balance` computed by the handler from the stream before the append | the answer would have to wait for a consumer to fold the new record, or the handler would read a separate store: the response contract changes |
| Read the history of one member | an indexed query | a scan of a partition or a state store built by a stream processor |
| Retention and compaction | rows stay for ever | retention drops old records; log compaction keeps only the latest record per key, which destroys history (wrong for an event store), so retention would have to be unlimited |
| Replay by a new consumer | `rebuild` reads the table from position 0 | a new consumer group reads from the beginning if the data is retained |
| Fan-out to many consumers | none (Week 11) | the strength of the technology: many consumer groups, each with its own offset |
| Operations in this lab | one optional container | a broker (single-node KRaft locally per the foundation mapping); heavier in memory; not part of Week 08's Compose file |

PREDICTED observation. Kafka is a good TRANSPORT for events after the store has decided and committed them (an outbox or change-data-capture relay publishes the stored events to a topic keyed by member id, and other services consume them), and a poor STORE for the per-aggregate optimistic append and the synchronous answer this wallet needs. Reasoning: the wallet's invariants ("redeem at most the balance", "one event per command") are decided before the write, from the stream, and require a conditional append that a log does not have. This prediction would be wrong if the decision were moved out of the request path (an asynchronous command model where a processor consumes a command topic, owns the stream's state and publishes events: a different architecture with a different response contract, 202 instead of 201).

Counterexample. A stream-processing architecture in which a single consumer per partition owns the state of its members (an actor-like model) can get per-member serialisation from the log itself, with Kafka Streams state stores as the read model. It trades the synchronous 201 with the balance for an asynchronous answer and moves complexity to rebalancing and exactly-once configuration (UNVERIFIED).

Experiment: none can run in Week 08 (no broker in the lab). The comparison is also the topic of the week named in prose, Week 11 (brokers), and of the outbox in Week 10.

Blank result table (for the later experiment).

| Run | Design | Concurrent writers on one member | Both appended the same version | Lost or duplicated commands | Observed |
|---|---|---|---|---|---|
| 1 | PostgreSQL events table (S08-04 parallel redeems) | | | | |
| 2 | Kafka topic as store (not built) | | | | |

## CMP-04 This hand-built store versus a plain table with an audit trail (and the CRUD baseline of the lab)

Question. If a plain relational ledger is given an audit table, a unique command key and a version column, what does event sourcing still add, and what does it cost on top? This is the comparison that most often decides whether event sourcing is worth it, and the one the week's scenario S08-11 is built around.

Three designs are compared. (A) THE CRUD BASELINE of the lab (`apps/crud`): one mutable balance and one mutable transaction list per member, memory only, deliberately flawed and pinned by `CrudFlawTest`. (B) A PLAIN TABLE WITH AN AUDIT TRAIL (NOT BUILT, an improved CRUD ledger described here for the comparison): a current-state table plus an append-only audit table written in the same transaction, a unique `(member_id, command_id)` and a version column. (C) THE EVENT-SOURCED APP of the lab.

Criteria: the five questions of S08-11 (balance as of a past version; duplicate command; stale writer; history equals balance and repair after drift; code size), plus consistency of reads, write work per command, new views over old data, erasure, and what the database can enforce.

ILLUSTRATIVE sketch of design B (NOT part of the lab, never executed; one transaction per command):

```sql
-- ILLUSTRATIVE sketch for the comparison only
CREATE TABLE wallet       (member_id text PRIMARY KEY, balance bigint NOT NULL CHECK (balance >= 0), version integer NOT NULL);
CREATE TABLE wallet_audit (member_id text NOT NULL, version integer NOT NULL, command_id text NOT NULL, delta bigint NOT NULL,
                           balance_after bigint NOT NULL, recorded_at timestamptz NOT NULL,
                           PRIMARY KEY (member_id, version), UNIQUE (member_id, command_id));
-- per command, in one transaction:
--   UPDATE wallet SET balance = balance + :delta, version = version + 1
--    WHERE member_id = :m AND version = :expectedVersion AND balance + :delta >= 0   (0 rows updated = conflict or insufficient)
--   INSERT INTO wallet_audit (...) VALUES (...)                                       (unique violation = duplicate command)
```

| Question or criterion | A: CRUD baseline (lab, from the code) | B: plain table plus audit trail (NOT BUILT, ASSUMPTION) | C: event-sourced app (lab, from the code) |
|---|---|---|---|
| Balance as of version 1 | no: only the present is stored; `asOfVersion` answers 501 `not_supported` | yes, if every row of the audit table carries `balance_after` and no code path forgets to write it | yes: replay of the first N events (`stateAsOf`), also `asOfVersion=0` gives balance 0 |
| Duplicate command | no: `commandId` is validated and ignored; the same earn twice earns twice (balance 200 after two earns of 100 with the same id) | yes, with the unique `(member_id, command_id)` constraint; the REPLAY answer (200 with the original body) must be coded by hand | yes: constraint plus replay answered from the stored event (200, `Idempotent-Replay: true`, same body, one event); a different command with the same id is 409 `command_conflict` |
| Stale writer | no: `expectedVersion` is validated and ignored | yes, with the version column in the `WHERE` clause | yes: `expectedVersion` compared with the stream, 409 `version_conflict`; the unique `(member_id, version)` constraint is the authority |
| History equals balance | detectable (`/lab/consistency`: balance differs from the signed sum of rows) but NOT repairable: nothing says which side is right | detectable by summing the audit table; repairable only if the audit table is declared the authority, which makes it the source of truth | detectable (`/lab/reconcile`: full replay versus the projection) and repairable (`POST /lab/projection/rebuild`): the stream is the authority by construction |
| Can application code edit history | yes: `/lab/edit-transaction` rewrites a row without touching the balance | yes, unless update and delete are forbidden for the application role | the application has no edit path; the database does not prevent an administrator from editing a row (a property of the code path, not tamper evidence) |
| Reads | always consistent, never stale | always consistent | `/wallet` strong; `/balance` and `/history` eventually consistent with `stale` (a projector lag by design, ADR-005) |
| Write work per command | one in-memory update under a per-member lock | one transaction with two statements (update plus insert) | PREDICTED more: a read of the current version and the stream tail, a command lookup, an append transaction that first takes the advisory lock, then asynchronously the projector's statements per event (19 section "Counted inputs") |
| A NEW view over old data | needs history that was not kept: impossible for past events | possible if the audit rows carry enough detail, as a query or a new table filled from the audit | the intended use: a new projection replays the stream from position 0 |
| Erasure of personal data | delete or update the row | delete or anonymise rows (and decide what the audit trail means) | no deletion path; crypto-shredding or a redaction event is not built (17 section 8 item 6) |
| Code size (main `.java` lines, COUNTED BY READING; S08-11 prints them at run time) | 1,777 in 14 files | not built; expected between the two (ASSUMPTION) | 5,674 in 64 files |
| Concepts a reader must hold | few | few plus the audit discipline | many: events, version, commands versus events, projector, checkpoint, staleness, snapshots, upcasting |

PREDICTED observation. Measured by the criterion "how many of the five questions the system can answer and repair", the order is A (none answered, drift detected but not repairable), B (the first three answered, drift repairable only by promoting the audit table to the authority) and C (all answered and repairable by design). Measured by "simplicity" and "read-your-writes", the order reverses. Reasoning: design B converges on event sourcing as soon as the audit table becomes the authority from which the balance row can be recomputed: at that point it is a small event store with a current-state cache. What C adds over a careful B is mostly (1) that the history is the PRIMARY record written by one code path, not a by-product that every path must remember to write, (2) cheap new read shapes by replay, and (3) a vocabulary (replay, rebuild, reconcile) for the repairs. What B has over C is a simpler system with immediate consistency. This prediction would be wrong if the audit discipline of B proves to be as reliable as the single write path of C in practice (no unaudited writer ever exists), or if the business never asks the new-view or temporal questions: then B is the better design.

Counterexample. A domain where the business asks only for the current balance, the writes are idempotent by nature and read-your-writes is required on every screen: design A or B is simpler and the staleness contract of C is pure cost. This is the position of known defect 1 (the domain here is tiny) and of [adr/ADR-016-when-not-to-use-event-sourcing.md](adr/ADR-016-when-not-to-use-event-sourcing.md).

Experiment (the lab runs A and C; B is described, not built). Working directory: `week-08`; verify on the Mac; builds the jars if they are missing.

```bash
bash scripts/build.sh all
bash scripts/run-scenario.sh S08-11      # the comparison table: time travel, duplicate, stale writer, drift and repair, main lines (23 declared assertions)
bash scripts/run-scenario.sh S08-03      # duplicate command: replay on the event-sourced app, double earn on the baseline
bash scripts/run-scenario.sh S08-04      # stale version and 12 parallel redeems (22 declared assertions)
bash scripts/run-scenario.sh S08-07      # corrupt, reconcile, rebuild; baseline edit-transaction and consistency
```

PREDICTED output of the S08-11 table (from the scenario header and the code; not measured): balance as of version 1: baseline no (HTTP 501 `not_supported`), event-sourced yes (balance 100); duplicate detected: baseline no (HTTP 201, balance 170 after the second earn), event-sourced yes (HTTP 200, balance 70); stale writer detected: baseline no (HTTP 201), event-sourced yes (HTTP 409 `version_conflict`); history equals balance: baseline detected but not repairable (rebuild answers 404), event-sourced detected (`consistent` false) and repaired by rebuild (`consistent` true); main Java lines: baseline 1,777, event-sourced 5,674 (the scenario asserts only that the event-sourced app has at least as many).

Blank result table.

| Question | Baseline observed | Event-sourced observed | Predicted (baseline / event-sourced) | Date |
|---|---|---|---|---|
| balance as of version 1 | | | 501 / 100 | |
| the same earn again (status, balance) | | | 201, 170 / 200, 70 | |
| stale `expectedVersion` | | | 201 / 409 `version_conflict` | |
| drift detected, repairable | | | detected, not repairable / detected, repaired | |
| main Java lines | | | 1,777 / 5,674 | |
| design B | not built | not applicable | not applicable | |

## CMP-05 Poll-based projector (this lab) versus transactional outbox, change-data-capture and an inline projection

Question. How should a stored event reach the read model (and later other services), and what does the pull-and-checkpoint design of the lab give up?

Criteria: staleness window, ordering and the late-commit hazard, load on the primary database, operational burden, failure and recovery, replay, coupling to the table shape, portability.

The four options: (1) THE LAB: a thread asks the `events` table for everything after its checkpoint every `poll-ms` (default 100) in batches of `batch` (default 100); (2) A TRANSACTIONAL OUTBOX (NOT BUILT, Week 10): the event is also written to an outbox table in the same transaction and a relay publishes it; (3) CHANGE-DATA-CAPTURE (NOT BUILT): the database log is decoded after commit and published; (4) AN INLINE PROJECTION (NOT BUILT): the read model is updated inside the append transaction. The foundation mapping of the transports is in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), section "How a stored event reaches a reader".

| Criterion | 1: poll the events table (lab, from the code) | 2: outbox plus relay (ASSUMPTION) | 3: CDC (ASSUMPTION, UNVERIFIED) | 4: inline projection (ASSUMPTION) |
|---|---|---|---|---|
| Staleness window | up to `poll-ms` plus the duration of a pass (PREDICTED); mean about half the interval plus the pass; the worker sleeps `poll-ms` after EVERY pass, also with a backlog | relay interval plus its own latency; the same shape as option 1 if the relay polls | typically lower; depends on the connector (ASSUMPTION) | none: the read model is updated with the append, `stale` would always be false |
| Late-commit hazard (a lower position committing after a higher one) | removed by `pg_advisory_xact_lock(8008)`: appends are serialised, commit order equals position order (ADR-012) | the same hazard if the relay polls by id, unless writers are serialised or the relay waits for in-flight transactions | none: the log is read in commit order | not applicable |
| Load on the primary database | per pass: the checkpoint read, one range read and the head read (three statements even when idle, COUNTED BY READING, 19 section "Counted inputs"); about 30 statements per second idle at the default interval (PREDICTED) | polling plus deletes or flags on the outbox | a replication slot; an unconsumed slot keeps log files on disk (ASSUMPTION) | extra statements inside every append transaction, lengthening the advisory lock hold time |
| Operational burden | one thread and one checkpoint row; no extra component | a relay process and outbox clean-up | a connector platform and its monitoring | none extra, but write latency now includes the read model |
| Failure and recovery | the consumer stops, the read model goes stale, the events are safe, catch-up is automatic | the relay stops, the outbox grows | the slot retains log; the consumer must keep up | a read-model failure fails the command or must be swallowed (a design decision with no good answer) |
| Replay and rebuild | `POST /lab/projection/rebuild`: clear, checkpoint 0, replay in batches (holds the projector lock for the whole replay, 17 section 8 item 12) | needs the outbox rows or the source table | snapshot plus log, or re-read the table | a separate rebuild job is still needed |
| Coupling to the table shape | the projector reads the port (`StoredEvent`), not columns | consumers see the outbox contract, which can differ from the table | consumers see database rows unless an outbox table is the captured source | n/a |
| External consumers | none (the lab has none) | the standard way to publish with the outbox pattern | an alternative way to publish | none |
| Portability | works on any store that can be read by position | works on any transactional store | needs a log-capable database and a connector | works on any transactional store |
| What the lab proves about it | S08-05 (stale then catches up), S08-06 (duplicate and out-of-order delivery), S08-07 (rebuild), S08-10 (checkpoint survives a restart) | nothing | nothing | nothing |

PREDICTED observation. For one in-process projector and a modest event rate, polling a table with a checkpoint is the simplest design that works: no extra component and a staleness window bounded by the poll interval and the pass time. It becomes the wrong choice when (a) an external consumer needs the events, (b) a freshness requirement is tighter than the poll interval at an acceptable idle cost, or (c) the global append lock that makes it safe has become the throughput ceiling (17 section 8 item 3): CDC removes the need for that lock because it reads commit order. Reasoning: the lab's three statements per idle pass are a constant tax per database, and the lock is the price paid for a projector that polls `position > checkpoint` without ever skipping an event. This prediction would be wrong if the per-pass cost or the lock hold time is negligible against the traffic of the programme, in which case polling remains sufficient far beyond what the lab suggests.

Counterexample. If the business requires that a member sees the points on the history page the instant the earn answers, an inline projection (option 4) removes staleness and the projector, at the cost of coupling write latency to the read model and losing the independence of the read side; for a small programme it may be the better design, and it would make `stale` always false.

Experiment (coarse; the interval is polled in 25 ms steps, so the count is an upper bound with that resolution; verify on the Mac). Working directory: `week-08`, one event-sourced instance, memory mode.

```bash
bash scripts/start.sh --app eventsourced --lab
BASE=http://127.0.0.1:20801
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/reset"
curl -s -X POST -H 'Content-Type: application/json' -d '{"commandId":"p-0001","points":10}' "$BASE/api/v1/members/M1/earn"
i=0
while curl -s "$BASE/api/v1/members/M1/balance" | grep -q '"stale":true'; do
  i=$((i + 1)); [ "$i" -lt 400 ] || break; sleep 0.025
done
echo "polls_until_fresh=$i (each poll waited about 25 ms plus the request time)"
curl -s "$BASE/lab/projection/status"
bash scripts/stop.sh eventsourced
```

To vary the interval the scripts offer no option (`start.sh` passes only storage, projection mode, snapshot interval, lab flag and heap), so start the jar by hand in memory mode in a shell WITHOUT `CL_DB_PASSWORD`, stop it with Ctrl-C (it is not tracked by `stop.sh`), and never run it next to a script-started instance (same port):

```bash
java -jar apps/eventsourced/target/coinledger-eventsourced.jar --coinledger.lab.enabled=true --coinledger.projection.poll-ms=1000
```

Blank result table.

| poll-ms | batch | Runs | polls_until_fresh (min, median, max) | `lagEvents` after the run | Observed | Date |
|---|---|---|---|---|---|---|
| 100 (default) | 100 | 5 | | | | |
| 1000 | 100 | 5 | | | | |
| 10 | 100 | 5 | | | | |
| manual mode with a lab step | not applicable | 5 | not applicable | | | |

## CMP-06 Snapshots versus replaying the whole stream

Question. When does a snapshot pay for its complexity, and what does it risk?

Criteria: statements and rows per command and per `/wallet` read, write cost of the snapshot, correctness risk, operational burden.

Formulas (PREDICTED, derived from `WalletQueryService` and `SnapshotService`). With interval k and a stream at version v, the tail replayed after the latest usable snapshot has `v mod k` events when snapshots are on (at most k - 1, mean about (k - 1) / 2 over uniformly spread versions), and `v` events when snapshots are off (`coinledger.snapshot.every=0`). Every command and every `/wallet` read loads the state this way; the snapshot costs one extra read per load and one upsert per k events (about 1 / k extra statements per command). A snapshot is saved best effort: a failure is counted and swallowed, never fails the command (17 section 8 item 10), and a snapshot corrupted through the lab can be copied forward at the next interval until reconciliation or a delete notices it (17 section 8 item 19).

| Criterion | No snapshots (`every=0`) | Interval 5 (the default) | Interval 1000 |
|---|---|---|---|
| Rows loaded per command or `/wallet` read at version 1,000 | 1,000 | at most 4 (v mod 5 for v = 1,000 is 0) | 0 at version 1,000, up to 999 just before |
| Extra work | none | one snapshot read per load, one upsert per 5 events | one snapshot read per load, one upsert per 1,000 events |
| Correctness risk | none from snapshots | a wrong snapshot gives a wrong balance until reconciliation catches it | the same risk, with a longer exposure per snapshot |
| Worth it for the lab's story (2 events) | simplest | pure overhead | pure overhead |

PREDICTED observation. For streams of a few events, snapshots add statements and risk for no benefit; for a stream that grows into the thousands the per-command and per-read cost without snapshots grows linearly with the version, while with an interval it stays bounded by k. Reasoning: the state is a fold over events, so its cost is the number of events folded. This prediction would be wrong if the cost per replayed row is so small relative to a round trip that even thousands of events do not matter at the actual rate, or if a member's stream never grows beyond the interval.

Counterexample. A programme whose members earn and redeem a handful of times a year never needs snapshots; the feature is then complexity and a copy-forward risk with no payback. The decision belongs with the measured length of the longest stream.

Experiment (needs a started app; verify on the Mac; the first loop writes 300 events to one member). Working directory: `week-08`.

```bash
bash scripts/start.sh --app eventsourced --lab --snapshot-every 0
BASE=http://127.0.0.1:20801
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/reset"
for i in $(seq 1 300); do
  curl -s -o /dev/null -X POST -H 'Content-Type: application/json' -d "{\"commandId\":\"s-$i\",\"points\":1}" "$BASE/api/v1/members/M1/earn"
done
for i in 1 2 3 4 5; do curl -s -o /dev/null -w '%{time_total}\n' "$BASE/api/v1/members/M1/wallet"; done
curl -s "$BASE/api/v1/members/M1/wallet"
bash scripts/stop.sh eventsourced
# repeat with --snapshot-every 5 and with --snapshot-every 1000; the wallet balance must be 300 and the version 300 in every run
```

Blank result table.

| Interval | Events written | `/wallet` time_total (5 reads) | Balance and version | Snapshot present (`GET /lab/snapshot?member=M1`) | Observed | Date |
|---|---|---|---|---|---|---|
| 0 | 300 | | PREDICTED 300 and 300 | PREDICTED 404 `snapshot_not_found` | | |
| 5 | 300 | | PREDICTED 300 and 300 | PREDICTED version 300 | | |
| 1000 | 300 | | PREDICTED 300 and 300 | PREDICTED 404 `snapshot_not_found` | | |

## CMP-07 Upcasting on read versus rewriting stored events versus a new event type

Question. When an event's shape must change, do you change the stored rows, change the reader, or introduce a new type?

Criteria: history preserved, risk of the change, cost per read, long-term accumulation, behaviour for a breaking change, rollback.

| Criterion | Upcast on read (lab: `EventSerde.toDomain`, schema 1 to 2) | Rewrite the stored rows (a one-off migration, NOT done) | A new event type (copy-and-transform or write both) |
|---|---|---|---|
| Stored history | unchanged byte for byte: `/lab/events` shows the raw v1 payloads (`{"points":50}`, `{"amount":20}`, `schemaVersion` 1) after upcasting and after a rebuild | changed: the evidence is the migrated copy, not what was recorded | the old rows stay; new rows use the new type |
| Risk at change time | low: deploy a reader that understands both; no data movement | high: a bulk update of an append-only table, needs a backup, a plan for a half-finished run and usually a maintenance window | medium: writers and readers must agree on which type is written when |
| Cost per read | one transformation per legacy event per load (cheap, repeated; snapshots and the read model amortise it) | none after the migration | none after the migration; readers handle both types until the old one is gone |
| Accumulation | an upcaster per old version for as long as old events exist, which is for ever; one step exists and a chain is not built (17 section 8 item 11) | none: the code only knows the new shape | two types forever, or a one-off copy into a new stream |
| A breaking change (the meaning changes) | cannot be expressed as an upcast of the same type without lying | possible, and destroys the old meaning | the right tool: the new fact gets a new name |
| Old readers during a rolling deploy | an old binary refuses a schema above its own (`UnknownEventException`); a downcast is not built | all readers must be upgraded at once | old readers ignore the type they do not know (if they are written to) |
| Rollback | redeploy the old reader before any new-schema event is written; after that it cannot read them | restore the backup | stop writing the new type |

PREDICTED observation (S08-09): after a legacy `PointsEarned` of 50 and a legacy `PointsRedeemed` of 20 are appended after one current-schema earn of 100, the wallet is 130 at version 3, the history shows `reason` `LEGACY` for versions 2 and 3 with `balanceAfter` 150 and 130, a REBUILT projection gives the same, and `/lab/events` still shows the two legacy rows with `schemaVersion` 1 and the old field names. Reasoning: the upcast is applied only when a stored event is turned into a domain event and never written back. This would be wrong if some code path wrote the upcast form back to the table or if the rebuild read raw payloads.

Counterexample. If the legacy population is large and the per-read transformation shows up in a profile, or if an upcast chain of many steps has become a maintenance cost, a one-off copy into a new stream (transform once, keep the old stream as an archive) pays for itself; that is a migration project, not a free change ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

Experiment (verify on the Mac; the app is started in memory mode with the lab flag). Working directory: `week-08`.

```bash
bash scripts/start.sh --app eventsourced --lab
BASE=http://127.0.0.1:20801
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/reset"
curl -s -X POST -H 'Content-Type: application/json' -d '{"commandId":"c-0001","points":100}' "$BASE/api/v1/members/M1/earn"
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/append-legacy?member=M1&type=PointsEarned&amount=50"
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/append-legacy?member=M1&type=PointsRedeemed&amount=20"
curl -s "$BASE/lab/events?member=M1"
curl -s "$BASE/api/v1/members/M1/wallet"
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/projection/rebuild"
curl -s "$BASE/api/v1/members/M1/history"
curl -s "$BASE/lab/events?member=M1"
bash scripts/stop.sh eventsourced
# or the scripted version with assertions:  bash scripts/run-scenario.sh S08-09   (30 declared assertions)
```

Blank result table.

| Check | Predicted | Observed | Date |
|---|---|---|---|
| wallet after the three events | balance 130, version 3 | | |
| raw rows 2 and 3 in `/lab/events` | `schemaVersion` 1, payloads `{"points":50}` and `{"amount":20}` | | |
| history after the rebuild | `reason` `LEGACY` for versions 2 and 3, `balanceAfter` 150 and 130 | | |
| raw rows after the rebuild | identical to before | | |
| scenario S08-09 | 30 assertions pass | | |

## CMP-08 Append concurrency: optimistic version plus advisory lock (the lab) versus per-stream pessimistic locking versus constraints alone

Question. How should two writers on the same member be kept from both appending the next version, and what does that choice do to the projector and to throughput?

Criteria: invariant safety, throughput ceiling, hazards for a polling projector, failure behaviour under overload, complexity.

Options. (1) THE LAB (jdbc): the handler compares the client's `expectedVersion` (or retries without one, up to 3 attempts in total), and the store, inside one transaction, takes `pg_advisory_xact_lock(8008)` (ONE lock for all members), looks up the command, compares the version, takes the next position from `event_position_seq` and inserts; unique constraints on `(member_id, version)` and `(member_id, command_id)` remain the authority even if the lock were removed. (2) CONSTRAINTS ALONE: no lock; a concurrent loser gets a unique violation, which the store translates to `Conflict` after the aborted transaction. (3) PER-STREAM PESSIMISTIC LOCKING: a row lock or a per-member advisory lock around load, decide and append. (4) A SINGLE WRITER PER STREAM: commands for a member are routed to one worker (a partitioned queue or an actor), so there are no conflicts to resolve.

| Criterion | 1: global advisory lock plus constraints (lab) | 2: constraints alone | 3: per-stream lock | 4: single writer per stream |
|---|---|---|---|---|
| Invariant safety (one event per version, one per command) | yes: two independent guards | yes: the constraint is authoritative | yes for the version if every writer takes the lock; the constraint still backs it | yes by routing; a duplicate router breaks it |
| Throughput ceiling | one append at a time across ALL members: 1 / H_append (19 section "Where the serialisation points are"); a known limit (17 section 8 item 3) | no artificial ceiling; conflicts cost retries and aborted transactions | per member; different members in parallel | per worker, scaled by partitions |
| Hazard for a projector that polls `position > checkpoint` | none: commit order equals position order | yes: `nextval` is taken before commit, so a lower position can commit after a higher one and be skipped by the poller (the reason the lab has the lock, ADR-012) | the same hazard as option 2 | depends on how positions are assigned |
| Behaviour when the pool is exhausted | an appender waits for the lock while HOLDING a connection; ten waiters use all ten pool connections, and the next request waits up to 3000 ms for a connection then fails (PREDICTED, verify) | no lock waits; contention shows as aborted transactions | waits per member only | queue depth instead of lock waits |
| Complexity | low: two statements and a constant | lowest code, but the projector must be redesigned (CDC or a per-stream catch-up) | medium: lock lifetime and ordering rules | highest: a router, rebalancing and failover |
| Tested in the lab | `JdbcEventStoreAdapterTest` (11 declared, database-gated), S08-04 on the memory store, S08-10 on PostgreSQL | not built | not built | not built |

PREDICTED observation. At the lab's scale option 1 is the simplest safe choice: the bounded retry resolves most races, the constraints make the guard independent of the lock, and the lock makes the polling projector correct. It sets a ceiling, and the lab does not know where it is (blank table below and in 19 section "Where the serialisation points are"). Reasoning: with append transaction time H the ceiling is 1 / H appends per second for the whole database, and the retry is bounded so under overload clients see 409 or a pool timeout instead of an unbounded queue. This prediction would be wrong if the lock wait itself dominates H under concurrency, in which case the ceiling is lower than the arithmetic of a single append suggests.

Counterexample. A programme with a very high write rate across millions of members needs option 3 or 4 for the writes AND a projector that does not rely on commit order (change-data-capture or per-stream catch-up); the lab's lock would be removed first.

Experiment. The existing scenarios check the invariant, not the ceiling. Working directory: `week-08`; verify on the Mac.

```bash
bash scripts/run-scenario.sh S08-04     # memory store: stale version rejected, 12 parallel redeems of 30 from balance 100
bash scripts/db-up.sh                   # PostgreSQL 16 on 127.0.0.1:20805, generates the passwords into .run/ (mode 600)
bash scripts/run-scenario.sh S08-10     # jdbc parity, durability across a restart, constraints under concurrent commands
bash scripts/db-down.sh                 # stops the container, keeps the data volume
```

PREDICTED: in S08-04 between one and three of the twelve redeems succeed (exactly three when no retry budget is exhausted), every other answer is 422 `insufficient_points` or 409 `version_conflict`, the balance is 100 minus 30 per success and never negative, and the stored versions are contiguous. Measuring the append ceiling needs a load tool that Week 08 does not contain (see [11-PERFORMANCE.md](11-PERFORMANCE.md) for the procedure and the blank tables); the removal of the lock is a PENDING design experiment that needs a scratch copy, its own database and the CDC or catch-up alternative, and is not specified as a command here.

Blank result table.

| Run | Store | Parallel writers | 201 count | 422 count | 409 count | Versions contiguous | Balance never below 0 | Observed |
|---|---|---|---|---|---|---|---|---|
| S08-04 | memory | 12 | PREDICTED 1 to 3 | | | PREDICTED yes | PREDICTED yes | |
| S08-10 | PostgreSQL | scripted | | | | PREDICTED yes | PREDICTED yes | |
| ceiling (pending) | PostgreSQL | stepped | | | | | | |

## CMP-09 A strong read from the stream versus an eventual read from the read model

Question. What does the separate read model buy in this lab, in statements, consistency and independence, and what does it not buy?

Criteria: consistency promise, statements per request, load on the event table, cost growth with stream length, failure behaviour.

Statements per request in jdbc mode (COUNTED BY READING from `QueryController`, `WalletQueryService` and the jdbc adapters; each `requireMember` check is one `SELECT MAX(version)` on the `events` table; a member with events assumed):

| Request | Statements | Which tables | Consistency |
|---|---|---|---|
| `GET /wallet` | 4: existence (events), current version (events), snapshot lookup (snapshots), tail of the stream (events) | events, snapshots | strong: always includes the event just appended |
| `GET /wallet?asOfVersion=N` | 5 for N of at least 1 (2 for N = 0): existence, head version for the range check, then the state as of N (head version again, snapshot lookup, stream tail up to N) | events, snapshots | strong; replays at most N events |
| `GET /balance` | 3: existence (events), wallet row (wallet_view), head version (events) | events, wallet_view | eventual: `asOfVersion` is the last projected version and `stale` is `asOfVersion < headVersion` |
| `GET /history` | 3: existence (events), history rows (history_view), head version (events) | events, history_view | eventual, with the same flags |

PREDICTED observation. In this lab the read model does not take the read load off the event table: even `/balance` and `/history` spend two of their three statements on the `events` table (the existence check and the head version that make `stale` honest), and everything is in ONE PostgreSQL database. What the separation buys here is independence of shape (history rows carry `balanceAfter`, the wallet row carries the last version), a read whose cost does not grow with the stream length (a `/wallet` tail is bounded by the snapshot interval only if snapshots are on, while `/balance` reads one row), and a staleness contract that makes the lag visible. It does not buy offloading, or isolation from a failure of the event table. Reasoning: the head version is a property of the event store; a real physical separation (another database, a replica, a cache) would need `headVersion` from somewhere, for example a cheap head counter or the checkpoint, which is a design decision the lab does not make. This prediction would be wrong if the extra two statements are negligible and the benefit shows up only in a different measure (for example tail cost with snapshots off), which the experiment below can show.

Counterexample. For a read model on a different store (a replica or a cache), `headVersion` could be taken from the same store as the balance (the read model could record the head position it saw), at the price of a different meaning of `stale` (stale relative to what the read model knows, not to the event store). The lab chose the stronger, more honest meaning at the cost of coupling.

Experiment (reuses the 300-event setup of CMP-06; verify on the Mac). Working directory: `week-08`.

```bash
bash scripts/start.sh --app eventsourced --lab --snapshot-every 0
BASE=http://127.0.0.1:20801
curl -s -X POST -H 'X-CoinLedger-Lab: 1' "$BASE/lab/reset"
for i in $(seq 1 300); do
  curl -s -o /dev/null -X POST -H 'Content-Type: application/json' -d "{\"commandId\":\"r-$i\",\"points\":1}" "$BASE/api/v1/members/M1/earn"
done
for path in wallet balance history; do
  for i in 1 2 3 4 5; do curl -s -o /dev/null -w "$path %{time_total}\n" "$BASE/api/v1/members/M1/$path"; done
done
bash scripts/stop.sh eventsourced
```

PREDICTED direction (not a claim about speed in general): with snapshots off and 300 events, `/wallet` reads about 300 rows and `/balance` one wallet row, so `/wallet` is the slower of the two; with `--snapshot-every 5` the gap narrows because the tail is at most 4 events; `/history` returns 300 rows and its time is dominated by the size of the response. The measurement is blank.

Blank result table.

| Snapshot interval | Request | time_total (5 reads, seconds) | Response size | Observed | Date |
|---|---|---|---|---|---|
| 0 | `/wallet` | | | | |
| 0 | `/balance` | | | | |
| 0 | `/history` | | | | |
| 5 | `/wallet` | | | | |
| 5 | `/balance` | | | | |

## Summary: which comparison answers which question

| Question | Comparison | Honest one-line answer |
|---|---|---|
| Should we use a framework for event sourcing? | CMP-01 | A framework removes the mechanism code (5,674 lines here, mostly mechanism) at the price of a vocabulary and a dependency; for one aggregate type and a small team the hand-built store is defensible; a prototype is the only way to know |
| Should we use a dedicated event-store database? | CMP-02 | When there are many event-sourced types, many consumers and a need for push subscriptions; for one type on a team that runs PostgreSQL well, the table with two unique constraints is the smaller thing |
| Can Kafka be the event store? | CMP-03 | It is the transport after the store, not the store: it has no conditional append per key and no synchronous answer with the balance |
| Why not just a table with an audit trail? | CMP-04 | A careful audit table answers three of the five questions; the gap is repair, new views and a single write path; if simplicity and read-your-writes dominate, take the audit table |
| Should the projector poll, use an outbox, use CDC, or run inline? | CMP-05 | Poll for one in-process consumer at a modest rate; outbox or CDC when external consumers exist or the global lock becomes the ceiling; inline when staleness is unacceptable and volume is small |
| Do we need snapshots? | CMP-06 | When streams grow into the thousands; not for streams of a few events |
| How do we change an event's shape? | CMP-07 | Upcast on read for compatible changes, a new type for breaking ones, rewrite almost never |
| How do we serialise writers on one member? | CMP-08 | Optimistic version plus constraints, plus a global lock if a polling projector must not skip events; the lock is the ceiling to measure |
| What does the read model buy? | CMP-09 | Independence of shape and a visible staleness contract, not offloading, in this lab |
