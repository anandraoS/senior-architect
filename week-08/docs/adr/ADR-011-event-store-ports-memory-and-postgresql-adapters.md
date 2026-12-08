# ADR-011: The stores are ports owned by the application, with an in-memory adapter by default and a PostgreSQL adapter chosen by one property

## Status

- Decision status: ACCEPTED for Week 08.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Checks C-03 (PostgreSQL driver and HikariCP resolve and connect), C-14 (PostgreSQL starts, init script, constraints), C-15 (jdbc durability across a restart) and C-18 (plain tests run without Spring and without a database) are open (UNVERIFIED). Spring Boot 4.0.0, Spring 7 and `JdbcClient` behaviour are UNVERIFIED (C-01): verify on the Mac. The jdbc adapters were only read, never run (17 section 8 item 22).
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 7, 9, 22, 24 and 27 (OPEN).
- Related: [ADR-002](ADR-002-events-as-the-source-of-truth-and-the-aggregate-version.md), [ADR-006](ADR-006-pull-based-projector-with-checkpoint.md), [ADR-009](ADR-009-snapshots-as-an-optimisation-never-a-source-of-truth.md), [ADR-012](ADR-012-postgresql-event-table-constraints-and-serialised-appends.md), [ADR-015](ADR-015-testing-event-sourced-code-given-when-then-and-replay.md), [ADR-016](ADR-016-when-not-to-use-event-sourcing.md).

## Context

### Business context

The lesson of the week is the mechanism of event sourcing: an append-only log, a version check, a projector. Whether that log sits in a Java list or in a PostgreSQL table must not change a single rule of the business code. A learner should be able to run the whole lab with nothing installed except Java (memory mode) and then repeat the story on a real database (jdbc mode) and see the same bodies, the same ids and the same balances. Think of a socket and two plugs: the application is the appliance with one socket (the port); the memory adapter and the PostgreSQL adapter are two plugs that must fit it identically.

### Functional requirements (brief sections 4.3 and 4.4)

- Four ports in `application.port`: `EventStore`, `SnapshotStore`, `ReadModelStore`, `CheckpointStore`, with their value types (`NewEvent`, `StoredEvent`, `Snapshot`, `WalletView`, `HistoryEntry`, the sealed `AppendOutcome` with `Appended`, `Duplicate`, `Conflict`) and one unchecked `StoreException` for infrastructure failures.
- Property `coinledger.storage` is `memory` (the default, also when absent) or `jdbc`; exactly one set of four store beans exists in either mode.
- Both adapters obey the same rules, written once in the port's Javadoc: global positions start at 1 and ascend; versions per member are contiguous from 1; `Duplicate` is answered before `Conflict`; the event id is `EV-` plus the position padded to six digits; `recordedAt` is the injected clock truncated to seconds; `reset()` restarts everything including the position counter.
- In memory mode no `DataSource` exists and no password is read; in jdbc mode the pool is built by hand (HikariCP, at most 10 connections, `connectionTimeout` 3000 ms), the URL and user come from `coinledger.db.*`, and the password only from the environment variable `CL_DB_PASSWORD`.

### Non-functional requirements and constraints

- The dependency rule (checked by a plain test that reads the source files, no ArchUnit): `domain` imports only the JDK; `application` imports `domain` and its ports and the JDK (Jackson only in `EventSerde`); the memory adapters import only ports, `domain` and the JDK; the jdbc adapters additionally use Spring's `jdbc`, `transaction`, `dao` and `core.io` packages, `javax.sql` and (only `JdbcSchema`) `InitializingBean`; no class outside `config` references an adapter.
- No Spring Data, no JPA, no event-sourcing framework: the SQL is short and visible on purpose (the brief forbids hiding the mechanism).
- The StoreException message is built from the operation name, the exception CLASS name and the SQLSTATE only, never from the driver's message, so a password or URL cannot reach a log line or an HTTP error.

## Alternatives considered

The safest default is marked: the in-memory adapter needs no secret and no network. Trade-off stated: the PostgreSQL adapter adds a secret (the generated `CL_DB_PASSWORD`, kept in `.run/db-password` with mode 600, never on a command line) and a Docker dependency; both are opt-in.

| Option | Viable? | Posture and cost |
|---|---|---|
| A. Ports in the application, a memory adapter (default) and a PostgreSQL adapter, selected by `coinledger.storage` and wired only in `config` (chosen, SAFEST DEFAULT: memory) | Yes | The business code is testable without a database; the two adapters can be compared; the default has no secret. Cost: two implementations of the same rules, kept equal by tests only; the PostgreSQL one is UNVERIFIED until run. |
| B. PostgreSQL only | Yes | One implementation; but nothing runs without Docker and a secret, every plain test would need a database, and the lesson would be about SQL rather than the mechanism. |
| C. Memory only | Yes | Simplest. Cannot show durability, a real unique-constraint guard, a restart with a checkpoint, or the sequence-and-commit-order problem (ADR-012). |
| D. An embedded database (H2 or similar) in place of the second adapter | Yes | No Docker, but a different SQL dialect and no `pg_advisory_xact_lock`; passing tests would say little about PostgreSQL. |
| E. Testcontainers for the database tests | Yes | Automatic lifecycle; needs a container runtime inside the test run and a network image pull. This lab generates artifacts and the user runs them elsewhere, so a separate compose stack (`scripts/db-up.sh`) and a skip gate are used instead. |
| F. Spring Data JDBC or JPA | Yes | Less SQL, but hides the append transaction, the lock and the exception translation that ADR-012 teaches; mapping annotations would leak persistence into the domain. |
| G. A dedicated event-store framework or product | Yes | The production-grade route; the lesson here is the hand-written mechanism, so it is out of scope (ADR-016 discusses when a product is warranted). |
| H. No ports: services call JDBC directly | No | The dependency rule and the plain tests become impossible. |

## Decision

Option A.

### The ports

- `EventStore`: `append(memberId, expectedVersion, event)` is atomic and answers `Duplicate` (command already stored for that member), `Conflict(actual)` (version differs) or `Appended`; plus `findByCommand`, `loadStream(member, afterVersion)`, `currentVersion`, `readAfter(position, limit)`, `headPosition`, `findByEventId`, `memberIds`, `recent` and `reset`.
- `SnapshotStore`, `ReadModelStore` (whose `append` writes the history row and the wallet row in one atomic step and refuses a second row for the same member and version), `CheckpointStore` (named, default 0).
- The ports live in `application.port` and mention no Spring and no SQL; `DependencyRulePlainTest` also fails when a port or the domain contains the word "jdbc".

### The adapters

| Concern | Memory (`adapter.memory`) | PostgreSQL (`adapter.jdbc`) |
|---|---|---|
| Atomic append | one lock per store around check-then-append | one transaction: `pg_advisory_xact_lock(8008)`, command lookup, version compare, `nextval`, insert (ADR-012) |
| Authoritative guard | the lock | the unique constraints `(member_id, version)` and `(member_id, command_id)` |
| Global position | list size + 1, gap-free | sequence `event_position_seq`, gaps possible after a rollback |
| Lifetime | the process | the volume `coinledger-w08-pgdata` |
| Reset | clear the collections | `TRUNCATE` of every table and `setval('event_position_seq', 1, false)` under the append lock |
| Failure type | none expected | Spring data and transaction exceptions translated to `StoreException` by `JdbcSupport` |

### Wiring

- `MemoryWiring` is `@ConditionalOnProperty(coinledger.storage = memory, matchIfMissing = true)`; `JdbcWiring` is `@ConditionalOnProperty(coinledger.storage = jdbc)`; `ServiceWiring` builds the plain service classes over whichever ports exist. Each constructor call sits in one private factory method.
- `CoinLedgerApplication` excludes the DataSource auto-configuration by class name (the Boot 3 and the Boot 4 names; the Boot 3 names are inert under Boot 4, item 27), so memory mode never creates a pool and never reads the password.
- One `DataSource` feeds both the `JdbcClient` and the `TransactionTemplate`, otherwise the advisory lock and the insert would not share a transaction.
- `StartupChecks` refuses a bad `coinledger.storage`, a jdbc start without `CL_DB_PASSWORD`, and a URL that is not a loopback `jdbc:postgresql` URL, naming the property or variable and never the value.
- `JdbcSchema` applies the idempotent classpath script `coinledger-schema.sql` at start, statement by statement; every statement is `CREATE ... IF NOT EXISTS`, so a restart keeps the data.

### Worked examples (ILLUSTRATIVE)

1. Same story, two plugs. In both modes `earn` M1 100 (`c-0001`) answers 201 `{"memberId":"M1","eventId":"EV-000001","version":1,"type":"PointsEarned","points":100,"balance":100}` and `redeem` 30 (`c-0002`) answers 201 `EV-000002`, version 2, balance 70. S08-10 asserts the exact bodies in jdbc mode; S08-01 does so in memory mode.
2. Where they differ and the code admits it. A rolled-back append consumes a sequence value, so the next event id can skip a number in jdbc mode and never in memory mode; `append-legacy` builds its `commandId` from `headPosition() + 1`, which then differs from the real position (item 24); the contract only checks the `legacy-` prefix.
3. A failing database. A wrong role makes the pool refuse the login; `JdbcEventStore.currentVersion` and `append` both throw `StoreException`, and the message contains the operation, the exception class and the SQLSTATE but not the password (`aConnectionFailureIsAStoreExceptionWithoutThePasswordInItsMessage`).

## Consequences

### Positive

- The domain, the application services, the web layer and the plain tests never learn which adapter runs; only `config` names an adapter class.
- The default needs no secret, no network and no Docker; the PostgreSQL adapter is opt-in with generated credentials that live only in `.run/` and one environment variable.
- The unique-constraint guard and the durability story can be shown on a real database without changing a business rule.
- Port Javadoc is the single written specification of the store rules.

### Negative

- Two implementations of the same rules, kept equal only by tests. The shared contract suites (`LedgerContract`, `EventSourcingContract`) run against the MEMORY application only (`EventSourcedContractTest`); the jdbc adapter is exercised by its own gated tests and S08-10. There is no abstract store-contract test run against both adapters, so a rule could drift in one of them unnoticed.
- The PostgreSQL behaviour (translation of unique violations, the advisory lock, the sequence, the column grammar) was only read, never executed (items 9 and 22); 30 tests are PostgreSQL-gated and are skipped without `CL_DB_PASSWORD` and an open `127.0.0.1:20805`.
- The database tests empty the real `coinledger` tables; they must not run while a jdbc-mode app serves traffic someone cares about.
- Small duplicated helpers: both event stores carry their own copy of the `EV-` formatting and the member-id sort although `StoredEvent.eventIdFor` exists; two fakes of the same port exist in the test tree (`WalletFakeEventStore`, `projectiontest.FakeEventStore`).
- Position gaps (jdbc) and `append-legacy` command-id guessing (item 24) are visible differences.
- The ports are shaped by what the projector, the lab and reconcile need (`recent`, `readAfter`, `reset`); a different store would need the same shape or a rewrite of those callers.

## PREDICTED effects

All PREDICTED; the measurement table is BLANK (no throughput or latency claim between memory and jdbc, nor between the two apps).

| Quantity | Predicted direction and reasoning | Would be wrong if |
|---|---|---|
| Command latency, jdbc against memory | Higher for jdbc: a transaction with an advisory lock, two reads and one insert, plus pool checkout, against a lock around a list | a measurement shows otherwise: record it |
| Behaviour parity of the story | Identical bodies and balances | S08-10 shows any difference other than the position gaps (item 24) |
| Startup | jdbc start fails fast (3 s connection timeout) when the database is down; memory never fails for storage reasons | the pool is created lazily and the failure appears later |

| Mode | Operation | p50 | p95 | Result |
|---|---|---|---|---|
| memory | earn (blank) | (blank) | (blank) | (blank) |
| jdbc | earn (blank) | (blank) | (blank) | (blank) |

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Memory event store rules (10 tests): `duplicateIsReportedBeforeConflict`, `conflictCarriesTheActualCurrentVersion`, `theSameCommandIdOnAnotherMemberIsAnotherCommand`, `concurrentWritersOnOneMemberProduceContiguousVersionsAndGapFreePositions`, `resetRestartsEverythingIncludingThePositionCounterAndTheDedupeIndex` | [InMemoryEventStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryEventStorePlainTest.java) | C-18 |
| Read model and misc stores, memory (7 and 5 tests) | [InMemoryReadModelStorePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryReadModelStorePlainTest.java), [InMemoryStoresMiscPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/memory/InMemoryStoresMiscPlainTest.java) | C-18 |
| The same rules on PostgreSQL (11, 7 and 7 tests, gated by `DbGate`): `appendAssignsPositionsEventIdsVersionsAndTruncatedTime`, `duplicateIsReportedBeforeConflict`, `theSchemaScriptCanBeAppliedTwiceAndTheDataSurvives`, `resetEmptiesAllTablesAndRestartsThePositionSequenceAtOne` | [JdbcEventStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcEventStoreAdapterTest.java), [JdbcReadModelStoreAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcReadModelStoreAdapterTest.java), [JdbcSnapshotAndCheckpointAdapterTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/adapter/jdbc/JdbcSnapshotAndCheckpointAdapterTest.java), [DbGate](../../apps/eventsourced/src/test/java/com/senior/coinledger/support/DbGate.java) | C-14 |
| The whole story on the Spring stack with `coinledger.storage=jdbc` (5 gated tests): `theStoryRunsOnPostgresqlLikeInMemory`, `duplicateCommandAndStaleVersionAreDecidedOnPostgresql` | [EventSourcedJdbcBehaviourTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/EventSourcedJdbcBehaviourTest.java) | C-14, C-15 |
| The dependency rule (15 tests): `domainImportsNothingOutsideTheJdkAndItself`, `memoryAdaptersImportOnlyPortsDomainAndTheJdk`, `jdbcAdaptersImportOnlyPortsDomainTheJdkAndSpringJdbcSupport`, `noClassOutsideConfigAndTheAdaptersReferencesAnAdapter` | [DependencyRulePlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/architecture/DependencyRulePlainTest.java) | C-18, C-20 |
| Startup refusals (11 tests) for storage, password variable and URL | [StartupChecksPlainTest](../../apps/eventsourced/src/test/java/com/senior/coinledger/config/StartupChecksPlainTest.java) | C-17, C-18 |
| Scenario S08-10: 51 assertions (parity, restart durability with the checkpoint, reset); S08-12: startup refusals | [S08-10](../../scenarios/S08-10.sh), [S08-12](../../scenarios/S08-12.sh) | C-14, C-15 |

What would make the prediction wrong: a jdbc story body that differs from the memory one, an `applied` counter above 0 after a restart (the checkpoint was not persisted), a start in jdbc mode that does not fail fast without the password, or a memory-mode start that opens a pool. The hypotheses are in the header of S08-10.

## Reversibility

HIGH for adding or removing an adapter (the ports and the wiring are the only touch points); MEDIUM for changing a port, because the projector, the lab, reconcile and two adapters depend on its exact semantics.

## Migration trigger

Reconsider when the same rules must hold on a third store (write one abstract store-contract test that both existing adapters and the new one extend, then delete the duplicated behaviour tests), when the two adapters are seen to drift (add that test first), when the lab must run the shared contract suites against PostgreSQL (start the app in jdbc mode and point `LedgerContract` at it), or when a production event store is needed (ADR-016, option G of this ADR).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Source: [EventStore port](../../apps/eventsourced/src/main/java/com/senior/coinledger/application/port/EventStore.java), [InMemoryEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/memory/InMemoryEventStore.java), [JdbcEventStore](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcEventStore.java), [JdbcSupport](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSupport.java), [JdbcSchema](../../apps/eventsourced/src/main/java/com/senior/coinledger/adapter/jdbc/JdbcSchema.java), [MemoryWiring](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/MemoryWiring.java), [JdbcWiring](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/JdbcWiring.java), [ServiceWiring](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/ServiceWiring.java), [StartupChecks](../../apps/eventsourced/src/main/java/com/senior/coinledger/config/StartupChecks.java), [CoinLedgerApplication](../../apps/eventsourced/src/main/java/com/senior/coinledger/CoinLedgerApplication.java), [coinledger-schema.sql](../../apps/eventsourced/src/main/resources/coinledger-schema.sql), [compose.yaml](../../compose.yaml), [env.example](../../env.example)
- Known limitations: 17 section 8 [item 7](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 22](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md), [item 27](../17-VERIFICATION.md)
