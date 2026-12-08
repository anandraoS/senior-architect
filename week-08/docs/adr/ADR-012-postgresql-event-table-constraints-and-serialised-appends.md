# ADR-012: In PostgreSQL the unique constraints are the authoritative guards, and appends are serialised by one advisory lock so that commit order equals position order

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Checks C-03, C-14 (PostgreSQL starts healthy, the init script creates the role and schema, the unique constraints exist) and C-15 (durability across a restart) are open (UNVERIFIED). The transaction, advisory-lock, sequence and unique-violation translation behaviour was only read, never executed (17 section 8 item 22): verify on the Mac with Docker and the `postgres:16` ARM64 image.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 3, 6, 9, 17, 22 and 24 (OPEN).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-003](ADR-003-optimistic-concurrency-expected-version-and-bounded-retry.md), [ADR-004](ADR-004-idempotent-commands-by-command-id.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-011](ADR-011-event-store-ports-memory-and-postgresql-adapters.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

### Business context

In memory mode one lock makes "check the command, check the version, append" atomic (ADR-011). A real database has many connections, so the same three steps need a guard that the DATABASE enforces, not only the application. Two different problems must be solved, and they are easy to confuse:

1. Correctness of one stream (ADR-003 and ADR-004): two writers must not both append version 3 for M1, and one command id must not be stored twice. Unique constraints answer this: the database refuses the second row.
2. Order across streams (ADR-006): the projector is pull-based and remembers one number, the checkpoint, the highest position it has processed. It asks for "events with position greater than the checkpoint". If a row with a LOWER position becomes visible AFTER a row with a higher position, the projector has already moved past it and will never see it. Think of a numbered queue ticket: if ticket 5 is handed to the counter after ticket 6 was served and the clerk only ever asks "who is above 6", ticket 5 is lost.

### Functional requirements (brief sections 4.4 and 3.1)

- Table `events(position bigint primary key, event_id text not null unique, member_id text not null, version integer not null, schema_version integer not null, type text not null, payload text not null, command_id text not null, recorded_at text not null, unique (member_id, version), unique (member_id, command_id))` and sequence `event_position_seq`, in the schema `coinledger` owned by the role `coinledger_app`.
- `append` answers `Duplicate` (same member and command id exists), else `Conflict(actual)` (current version differs from the expected one), else `Appended` at `expectedVersion + 1` with the next global position; the event id is `EV-` plus the six-digit position.
- Positions may have gaps; versions per member are contiguous; recorded time comes from the injected clock.
- `reset()` empties every table and restarts the position at 1 (lab only).

### Non-functional requirements and constraints

- The unique violation of a concurrent writer must surface as `Conflict` or `Duplicate`, never as a 500.
- The statements must not need a driver-specific type mapping (payload and time are plain `text`).
- Simplicity over throughput: the lab teaches the mechanism and records the throughput ceiling as a known limit (item 3).

## Alternatives considered

The safest default is A: two independent defences (a lock for ordering, constraints for correctness). Trade-off stated: the lock buys a simple, correct projector and costs write throughput across ALL members.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. One transaction per append: `pg_advisory_xact_lock(8008)`, then command lookup, version compare, `nextval`, insert; unique constraints as the second line; a unique violation translated AFTER the rollback by a fresh read (chosen, SAFEST DEFAULT) | Yes | Commit order equals position order, so the poller never skips an event; the constraint still protects correctness if the lock were removed. Cost: one writer at a time for the whole store (item 3); a waiting appender holds a pooled connection; gaps in positions. |
| B. Unique constraints only, no lock (pure optimistic) | Yes | Correct for ADR-003 and ADR-004 and fully parallel across members; but a late-committing lower position can be skipped by a checkpoint-polling projector (the ticket problem). Needs a mitigation (F or G). |
| C. Per-member advisory lock (`hashtext` of the member id) | Yes | More parallelism, still correct per stream; does NOT repair the cross-member commit-order problem of the poller. |
| D. `SERIALIZABLE` isolation and retry on serialisation failure | Yes | The database proves the order; adds retry logic and failure modes the lab would have to explain. |
| E. A gap-free counter row updated inside the transaction | Yes | Serialises through a hot row (same ceiling as A) but gives gap-free positions; adds a table and a failure mode on rollback paths. |
| F. Let the projector tolerate late commits (re-read a window behind the checkpoint, or only trust positions below the oldest in-flight transaction) | Yes | Highest write throughput; the production answer in many systems; more complex projector and harder to reason about. Not built. |
| G. Change data capture or a transactional outbox instead of polling | Yes | Removes the polling problem; belongs to Week 10 (named only). |
| H. Catch the unique violation inside the transaction and keep querying | No | A PostgreSQL transaction that hit an error is aborted: every later statement fails until rollback. The read after a violation must happen outside it. |

## Decision

Option A.

### The append (`JdbcEventStore.append`), in order

1. `TransactionTemplate.execute`: one transaction on one connection.
2. `SELECT pg_advisory_xact_lock(8008)`: waits until no other transaction holds key 8008; the lock is released automatically at commit or rollback, so it can never leak. The same key is taken by `reset()`.
3. Look up `(member_id, command_id)`: found means `Duplicate(existing)` (the transaction ends with nothing written).
4. `SELECT COALESCE(MAX(version), 0)` for the member; different from `expectedVersion` means `Conflict(actual)`.
5. `SELECT nextval('event_position_seq')`, build the event id from it, `INSERT` the row (the clock is truncated to seconds).
6. Commit. Because step 5 happens while the lock is held and the lock is released only at commit, a transaction with a higher position can only start after every lower position has committed.
7. If any unique constraint fires despite the lock (a bypass, a second application instance with a different key, a bug), Spring raises `DuplicateKeyException`; the transaction has already rolled back, so `resolveViolation` runs fresh reads OUTSIDE it: command exists gives `Duplicate`; version differs gives `Conflict`; otherwise a `StoreException` ("refused by a unique constraint that no read can explain", for example the position or event id key). Other data-access errors become a `StoreException` whose message holds only the operation, the exception class and the SQLSTATE.

### The ordering problem and what the lock prevents (ILLUSTRATIVE)

```mermaid
sequenceDiagram
    participant A as Appender A
    participant B as Appender B
    participant DB as PostgreSQL (simulated lab database)
    participant P as Projector (polls position above checkpoint)
    Note over A,P: WITHOUT the lock (the failure the lock prevents)
    A->>DB: nextval gives 5, insert, not committed yet
    B->>DB: nextval gives 6, insert, commit
    P->>DB: read position above 4
    DB-->>P: only position 6 is visible
    Note over P: checkpoint moves to 6
    A->>DB: commit position 5
    Note over P: position 5 is never read again (until a rebuild)
```

With the lock, B waits at step 2 until A has committed position 5, so position 6 can never be visible before position 5.

### What the schema guarantees and what it does not

| Property | Enforced by | Notes |
|---|---|---|
| No two events with the same member and version | `UNIQUE (member_id, version)` | optimistic concurrency, authoritative |
| One event per command id per member | `UNIQUE (member_id, command_id)` | the same id on two members is two commands (item 14); no retention window |
| One row per position and event id | primary key `position`, `UNIQUE (event_id)` | |
| Version and schema version at least 1 | `CHECK` constraints | |
| Contiguous versions (no gap) | the code only (`expectedVersion` equals the loaded version, new version is that plus one, under the lock); replay raises a `StoreException` on a gap | the unique constraint alone does not forbid version 3 after version 1 |
| Immutability of the log | NOT enforced by the database | `coinledger_app` owns the schema, so it could `UPDATE` or `DELETE`; only the code never does, and the lab `reset` truncates. A separate owner role and a writer role with `INSERT` and `SELECT` on `events` only, or a trigger, is not built (item 6 for erasure, item 17 for secrets) |
| Payload validity | the application (`EventSerde`) | `payload` is plain text |

### Worked examples (ILLUSTRATIVE; values from the header of S08-10 and the adapter tests)

1. Same command, four copies at once. Four parallel `earn` requests with the same `commandId` `c-0009`: the first takes the lock and appends; the other three each wait, find the command at step 3 and answer `Duplicate`, which the handler turns into 200 with `Idempotent-Replay: true`. Expected: exactly one 201 and three 200, one stored event with that command id.
2. Eight appends at the same expected version. Exactly one wins; the other seven find at step 4 a current version of 1 and answer `Conflict(1)`; without an `expectedVersion` the handler re-reads and retries (ADR-003).
3. The last line of defence. A test inserts a second row with member `M1`, version 1 and another command id straight through `JdbcClient`, bypassing the store: PostgreSQL refuses it; the same for version 2 with the existing command id `c-1`. The store's own checks and lock are not involved.
4. A gap. A unique violation after `nextval` consumes a sequence value; the next event can be `EV-000008` after `EV-000006`. The projector reads `position > checkpoint` and never needs contiguity, so a gap is harmless to it; it is visible in event ids (item 3), and `append-legacy` can guess a wrong `legacy-` command id (item 24).

## Consequences

### Positive

- Two independent defences: the constraints decide correctness even without the lock; the lock decides order so the pull-based projector needs no cleverness.
- A concurrent unique violation is a normal outcome (`Conflict` or `Duplicate`), not an error page.
- The `xact` flavour of the advisory lock cannot be forgotten: commit and rollback release it.
- The schema script is idempotent, so a restart keeps the data and the same script serves every start.

### Negative

- Throughput ceiling: ALL members share one lock, so appends are one at a time (item 3). By reading, nothing within one transaction waits except the lock.
- A waiting appender holds one of at most 10 pooled connections (`connectionTimeout` 3000 ms applies to checkout only). By reading, no `lock_timeout` or `statement_timeout` is set, so a stalled lock holder can park every other appender; the 11th concurrent request fails to get a connection and answers 500 `internal_error`. UNVERIFIED.
- The lock key 8008 is global to the database: another program using the same number would interfere (a collision is harmless to correctness but slows appends).
- Gaps in positions and event ids; contiguity of versions is code-enforced, not constraint-enforced; immutability is code-enforced, not privilege-enforced.
- `coinledger_app` owning the schema is convenient for the lab and wrong for production (grant minimum rights, separate the migration role).
- The runtime behaviour (the translation to `DuplicateKeyException`, the lock, the sequence grammar) was never executed (item 22); 25 adapter tests and 5 Spring tests exist but are skipped without a database.
- The database password reaches the container through environment variables and is visible to `docker inspect` (item 17): acceptable for a local lab, not for production.

## PREDICTED effects

All PREDICTED; no measurement exists and the table is BLANK. No throughput or latency claim is made between the two apps or between memory and jdbc.

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Append throughput ceiling | About 1 divided by the transaction time while holding the lock. ASSUMPTION for illustration: 2 ms inside the lock gives about 500 appends per second for the whole store | the transaction time is far larger (disk flush at commit dominates) or smaller than assumed |
| Latency under contention | Rises with the queue length at the lock; the p95 grows faster than p50 | PostgreSQL grants advisory locks in an order that starves some waiters |
| Pool pressure | With at most 10 connections, about 8 parallel commands plus the projector and reads approach the limit | a waiting appender does not in fact hold a connection (by reading, the append transaction does hold one while it waits for the lock; the reads before it use separate checkouts) |
| Projector correctness | No skipped event, ever, in normal operation | S08-10 shows a read model that differs from the replay |

| Concurrent writers | Appends per second | p50 / p95 | Pool timeouts | Result |
|---|---|---|---|---|
| (blank) | (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run; the PostgreSQL-gated tests are skipped without `CL_DB_PASSWORD` and an open `127.0.0.1:20805`.

| Evidence | Where | Check ID |
|---|---|---|
| Append rules on PostgreSQL (11 tests): `duplicateIsReportedBeforeConflict`, `conflictCarriesTheActualVersionAndStoresNothing`, `theUniqueConstraintOnMemberAndVersionIsTheLastLineOfDefence`, `concurrentAppendsAtTheSameVersionHaveExactlyOneWinnerAndTheRestConflict`, `concurrentAppendsOfTheSameCommandEndAsOneEventAndDuplicates`, `resetEmptiesAllTablesAndRestartsThePositionSequenceAtOne`, `aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage` | [JdbcEventStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java) | C-08, C-14 |
| The schema script and the constraints exist: `theSchemaScriptCreatedTheFiveTablesAndTheSequence`, `theEventTableHasTheUniqueConstraintsThatGuardVersionsAndCommands` | [JdbcSnapshotAndCheckpointAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest.java) | C-14 |
| Read model PK as last defence: `aSecondRowForTheSameVersionIsRefusedAndTheWalletRowIsRolledBack`, `concurrentAppendsOfTheSameVersionHaveExactlyOneWinner` | [JdbcReadModelStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStoreAdapterTest.java) | C-14 |
| On the Spring stack (5 tests): `theUniqueConstraintLetsExactlyOneOfManyConcurrentWritersWinAVersion`, `aDuplicateCommandIdSentTwiceAtOnceIsStoredOnce`, `resetEmptiesTheTablesAndRestartsThePositionAtOne` | [EventSourcedJdbcBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java) | C-08, C-15 |
| The same rules in memory (the oracle for the behaviour): `concurrentWritersOnOneMemberProduceContiguousVersionsAndGapFreePositions` | [InMemoryEventStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java) | C-08, C-18 |
| Scenario S08-10: 51 assertions (4 parallel copies of one command give exactly one 201 and three 200; 8 parallel redeems never overdraw and leave versions 1..(4 + successes); reset restarts the position at 1) | [S08-10](../../scenarios/S08-10.sh) | C-14, C-15 |
| Schema and stack | [coinledger-schema.sql](../../apps/eventsourced/src/main/resources/coinledger-schema.sql), [compose.yaml](../../compose.yaml), [10-roles-and-schemas.sh](../../db/init/10-roles-and-schemas.sh) | C-14 |

Not covered by any test (by reading): the behaviour with the lock REMOVED (only a bypass insert is tested), a skipped event under concurrent commit order, a stalled lock holder, and pool exhaustion.

What would make the prediction wrong: two 201 for one command id (a unique constraint or its translation is wrong), a duplicated version in `/lab/events`, an `applied` counter above 0 after a restart, a read model that differs from the replay after concurrent writes (the ticket problem is real: the lock is not taking effect, for example the lock and the insert ran in different transactions), or HTTP 500 under moderate parallelism (pool exhaustion).

## Reversibility

HIGH for the lock (one statement; removing it leaves a correct store with a projector that may skip a late commit, so remove it only together with option F or G); MEDIUM for the constraints (they are part of the schema and the data); the position scheme is visible in event ids, so changing it is a data decision.

## Migration trigger

Reconsider when the measured append ceiling is below the real write rate (record it in the blank table; then option F or an outbox or change data capture, Week 10), when more than one application instance writes (the lock still works across instances because it lives in the database, but the ceiling is shared), when a blocked lock holder or pool exhaustion is observed (set `lock_timeout`, size the pool, shorten the transaction), when immutability must be guaranteed by the database (separate owner and writer roles, `INSERT` and `SELECT` only on `events`, or a trigger that rejects `UPDATE` and `DELETE`), or when the log must be partitioned for size.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../12-SECURITY.md](../12-SECURITY.md), [../19-CAPACITY-PLANNING.md](../19-CAPACITY-PLANNING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Source: [JdbcEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java), [JdbcReadModelStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStore.java), [JdbcSupport](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSupport.java), [JdbcWiring](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/JdbcWiring.java), [coinledger-schema.sql](../../apps/eventsourced/src/main/resources/coinledger-schema.sql), [compose.yaml](../../compose.yaml), [10-roles-and-schemas.sh](../../db/init/10-roles-and-schemas.sh), [env.example](../../env.example)
- Known limitations: 17 section 8 [item 3](../17-VERIFICATION.md), [item 6](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md)
