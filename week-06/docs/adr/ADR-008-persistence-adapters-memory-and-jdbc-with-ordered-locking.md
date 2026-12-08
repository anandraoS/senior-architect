# ADR-008: Two persistence adapters per ring variant (memory and PostgreSQL), both locking the two accounts in ascending id order

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The adapter, ordering and concurrency tests named below are PREDICTED to pass, not run; the database ones need PostgreSQL 16 from Compose (C-10, C-11) and are UNVERIFIED. Limits: 17 section 8 items 2, 4, 9, 10, 12, 15 and 18 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-002](ADR-002-money-as-long-minor-units-inr-only.md), [ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-007](ADR-007-transaction-placement-per-variant.md), [ADR-012](ADR-012-idempotency-fingerprint-and-replay.md), [ADR-014](ADR-014-lab-endpoints-loopback-and-db-secret-handling.md).

## Context

### Business context

A team starts a service on an in-memory store and moves to a database later, or runs its fast tests against a fake and its release against PostgreSQL. In a ring architecture that must be a plug-in change: the property `pocketbank.persistence` selects the adapter and no inner ring changes (check C-15). Two concurrent transfers in opposite directions (`ACC-A` to `ACC-B` and `ACC-B` to `ACC-A`) must neither deadlock nor create or destroy money, whichever adapter runs.

### Functional requirements

- `pocketbank.persistence` is `jdbc` or `memory`. Clean, hexagonal and onion support both; layered supports only `jdbc` ([ADR-003](ADR-003-layered-variant-and-its-honest-weaknesses.md)). Unknown values are refused at startup.
- Locking rule of every adapter: the two accounts of a transfer are locked in ASCENDING account id order, whatever the direction of the transfer (jdbc: one statement `SELECT ... WHERE id IN (?, ?) ORDER BY id FOR UPDATE`; memory: one global `ReentrantLock` around the whole unit of work).
- All-or-nothing: an exception inside a unit undoes balances, the transfer row, both ledger lines, the idempotency key and (memory) the id sequence ([ADR-007](ADR-007-transaction-placement-per-variant.md)).
- The database: PostgreSQL 16 on 127.0.0.1:20605 (Compose project `pocketbank-w06`, container `pocketbank-w06-db`, volume `pocketbank-w06-pgdata`), database `pocketbank`, ONE schema per variant (`pb_layered`, `pb_clean`, `pb_hexagonal`, `pb_onion`), role `pocketbank_app` (not a superuser, owner of the four schemas), the password only through the environment variable `PB_DB_PASSWORD` ([ADR-014](ADR-014-lab-endpoints-loopback-and-db-secret-handling.md)).
- Schema: `accounts`, `transfers` (unique `idempotency_key`), `ledger_entries` (unique `(transfer_id, direction)`), sequence `transfer_seq`, created idempotently (`CREATE TABLE IF NOT EXISTS`) by each variant's own `SchemaInitializer` from its own `db/schema.sql` in the schema chosen by the URL parameter `currentSchema`; a restart keeps the data; fixture seeding uses `ON CONFLICT (id) DO NOTHING`, the lab reset `ON CONFLICT (id) DO UPDATE`.
- `GET /accounts` and the ledger read return ids ascending and ledger lines oldest first.

### Non-functional requirements

- The same SQL shape and the same lock order in all four jdbc adapters, so no performance difference can be blamed on architecture (no throughput claim is made, brief section 8).
- The memory adapter needs no secret, no container and no Maven resolution beyond the build: it is what lets the unit suite run offline.
- Passwords never on a command line, in a URL or in a log.

### Constraints

- No JPA, no Spring Data, no H2: plain SQL through `JdbcClient` (Spring's `spring-boot-starter-jdbc`).
- The four variants share no main code ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)): each writes its own adapters, schema script and memory store.
- One PostgreSQL instance hosts four schemas; this is not four independent databases (item 9).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Per variant: hand-written JDBC adapters over `JdbcClient` with one ordered `FOR UPDATE` statement, plus hand-written memory adapters over one store with a global lock and snapshot rollback (chosen) | Yes | Explicit, same SQL everywhere, the memory adapter doubles as an offline test double and a real runtime mode; both can be tested for the same behaviour. Cost: two implementations per port to keep equal, and no shared code. |
| B. Spring Data JPA or JDBC repositories | Yes | Less code. Entity annotations or repository base types enter the model or the adapter contract, hide the SQL and the lock statement, and the brief excludes them. Rejected. |
| C. H2 (in-memory SQL) as the "memory" mode | Yes | One adapter instead of two. Different SQL dialect behaviour (`COLLATE "C"`, `ON CONFLICT`, `setval`, `FOR UPDATE` semantics) means the offline tests would prove a different engine; extra dependency UNVERIFIED. Rejected. |
| D. One shared persistence module for all variants | Yes | Removes the duplicate adapters. Breaks the independent builds and hides the very adapter code the lab compares ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)). Rejected. |
| E. A single global lock (an advisory lock or a mutex) for jdbc as well | Yes | Trivially deadlock-free and easy. It would serialise every transfer across the whole table and differs from the contract of row-level locking; also an advisory lock is another mechanism to explain. Rejected for jdbc, used (as the global `ReentrantLock`) for memory where there is no row. |
| F. Optimistic locking with a version column and retries, or SERIALIZABLE with retries | Yes | Avoids holding locks. Needs retry logic in every variant and a retry policy (Week 03 covers it); the variants deliberately do not retry serialization failures (item 10). Rejected for this week. |
| G. Lock the accounts in argument order, or one statement per account without an order | No | T1 (`A` to `B`) locks `A` then `B`; T2 (`B` to `A`) locks `B` then `A`: a deadlock that PostgreSQL resolves by aborting one transaction after `deadlock_timeout` (default 1 s, UNVERIFIED), which the client sees as a 500. Rejected outright. |

Selection criteria, in order: (1) no deadlock between opposite transfers, (2) identical behaviour behind the same port on memory and on jdbc, (3) the SQL and the lock are visible, (4) an offline mode for fast tests, (5) the variants stay independent.

## Decision

Option A. Each variant's persistence classes, by the port they implement:

| Variant | Port or interface | jdbc adapter | memory adapter | Memory store and transaction |
|---|---|---|---|---|
| layered | none (concrete classes) | `AccountRepository`, `TransferRepository`, `LedgerRepository`, `SchemaInitializer` | none | Boot's JDBC transaction manager |
| clean | `AccountGateway`, `TransferGateway`, `LedgerGateway`, `FixtureGateway`, `TransactionBoundary` | `JdbcAccountGateway`, `JdbcTransferGateway`, `JdbcLedgerGateway`, `JdbcFixtureGateway`, `SchemaInitializer`, `SpringTransactionBoundary` | `MemoryAccountGateway`, `MemoryTransferGateway`, `MemoryLedgerGateway`, `MemoryFixtureGateway` | `MemoryStore.inUnit`, `MemoryState`, `MemoryTransactionBoundary` |
| hexagonal | `LoadAccountsPort`, `SaveAccountsPort`, `TransferStorePort`, `LedgerPort`, `FixturePort` | `JdbcAccountAdapter`, `JdbcTransferStoreAdapter`, `JdbcLedgerAdapter`, `JdbcFixtureAdapter`, `SchemaInitializer`, `SpringTransactionExecutor` | `MemoryAccountAdapter`, `MemoryTransferStoreAdapter`, `MemoryLedgerAdapter`, `MemoryFixtureAdapter` | `MemoryStore.atomically` and `consistently`, `MemoryState`, `MemoryTransactionExecutor` |
| onion | `AccountRepository`, `TransferRepository`, `LedgerRepository`, `FixtureRepository`, `UnitOfWork` | `JdbcAccountRepository`, `JdbcTransferRepository`, `JdbcLedgerRepository`, `JdbcFixtureRepository`, `JdbcSql`, `SchemaInitializer`, `SpringUnitOfWork` | `MemoryAccountRepository`, `MemoryTransferRepository`, `MemoryLedgerRepository`, `MemoryFixtureRepository` | `MemoryStore`, `MemoryState`, `MemoryUnitOfWork` |

- Selection by property: clean `WiringConfig.MemoryPersistence` (`matchIfMissing = true`) or `JdbcPersistence`; hexagonal `PersistenceConfig.MemoryPersistence` (every value except `jdbc`) or `JdbcPersistence`; onion adapters register themselves with `@ConditionalOnProperty` ([ADR-006](ADR-006-onion-variant.md)); layered has only the jdbc set. In each ring variant `StartupChecks` (in the outer ring) refuses unknown values and `jdbc` without a password; the beans that need a persistence adapter are `@DependsOn("startupChecks")` so the refusal message wins over a missing-bean error.
- jdbc locking: one statement returns the existing rows of the two ids in ascending id order and locks them: layered `AccountRepository.lockForUpdate`, clean `JdbcAccountGateway.lockForUpdate`, onion `JdbcAccountRepository.lockForTransfer` (SQL in `JdbcSql`) and hexagonal `JdbcAccountAdapter.loadPairForUpdate` all use `WHERE id IN (...) ORDER BY id COLLATE "C" FOR UPDATE` (hexagonal initially lacked the `COLLATE "C"` clause; it was added in the final consistency pass, recorded in brief section 9 item 24; see Risks). A missing account is simply absent from the result and becomes `account_not_found` in the service. `COLLATE "C"` makes the order the byte order of the ASCII ids.
- Other jdbc behaviour: the transfer id is `TRF-` plus the six-digit `nextval('transfer_seq')`; the lab reset deletes ledger lines then transfers, upserts both fixture accounts to 100000 and runs `setval('transfer_seq', 1, false)`; the idempotency unique violation is translated by each adapter into the variant's race exception (layered `UniqueViolations.isIdempotencyKey` raises `model.IdempotencyRaceException`; clean `DuplicateIdempotencyKeyException`; hexagonal `IdempotencyRaceException`; onion `DuplicateIdempotencyKeyException`) so the inner ring needs no SQL state.
- memory semantics (brief 4.5): all mutable state in one `MemoryState` (accounts in a `TreeMap` so the natural string order is the ascending id order, transfers by id and by key, the ledger list, the sequence); one global `ReentrantLock`; a unit takes the lock, copies the state (the entities are immutable records, so copying the containers is a deep copy), runs, and on any `RuntimeException` or `Error` replaces the state with the snapshot and rethrows; nested units are refused; reads outside a unit take the same lock briefly; the memory `lockForUpdate` still returns the pair in ascending order, although the global lock makes the order irrelevant for deadlocks.
- Secret handling: `scripts/db-up.sh` generates the passwords into `.run/` (mode 600); Compose and `db/init/10-roles-and-schemas.sh` read `PB_DB_ADMIN_PASSWORD` and `PB_DB_PASSWORD` from the environment; each variant's `application.properties` reads `spring.datasource.password=${PB_DB_PASSWORD:}` and `StartupChecks` refuses a blank value without printing it.

Worked examples:

1. Opposite transfers. T1 moves 1000 from `ACC-A` to `ACC-B`, T2 moves 1000 from `ACC-B` to `ACC-A`, started together (`twentyParallelOppositeTransfersKeepTheTotalAndBalance` does 10 and 10 through HTTP). Both execute `... WHERE id IN ('ACC-A','ACC-B') ORDER BY id COLLATE "C" FOR UPDATE`; whichever arrives second waits for the first on `ACC-A` and no cycle forms. On memory the second waits for the global lock. Final balances are 100000 and 100000 and `balanced` stays true (PREDICTED, S06-07).
2. Swap clean to PostgreSQL. `bash scripts/db-up.sh`, then `bash scripts/start.sh --variant clean --persistence jdbc --lab` (the script reads `.run/db-password` and passes it only through the environment; verify on the Mac): `WiringConfig.JdbcPersistence` becomes active, `SchemaInitializer` creates the tables in `pb_clean` if they are missing, `/lab/info` reports `persistence` `jdbc`; `entity` and `usecase` are untouched and S06-06 expects the same answers as on `memory`.
3. Rollback difference. `AFTER_CREDIT` on memory: the snapshot comes back, so the next transfer is `TRF-000001` again; on jdbc the rolled-back transaction has consumed a sequence value, so the next id can be `TRF-000002` (item 18). The contract suite never asserts the id after a rollback, so both pass.

## Rejected alternatives and reasons

- B (JPA or Spring Data): right for a CRUD-heavy domain with moderate query complexity; wrong where the lock statement must stay visible.
- C (H2): right when the production engine is H2 or the SQL is portable; here the SQL is PostgreSQL-specific on purpose.
- D (shared module): right when the adapters are identical product code; here they are the experiment.
- E (global lock for jdbc): right for a tiny table with a handful of writers; rejected because the lab claims row locks.
- F (optimistic or SERIALIZABLE): right with a retry policy and contention that is rare (Week 03).
- G: wrong in every case.

## Consequences

### Positive

- The persistence choice is a property for three variants, and the inner rings do not change (C-15); the same behaviour is asserted against both adapters (`MemoryRollbackAdapterTest` and `JdbcAdapterTest` in clean prove the same rollback with the same tests' vocabulary).
- Deadlock between opposite transfers is excluded by construction in both modes, and there is a test for it in every variant.
- The offline suite needs no database: the memory adapter tests and the memory contract run run anywhere ([../10-TESTING.md](../10-TESTING.md)).
- The schema is created by the variant itself and is idempotent, so a restart keeps the data (S06-05) and no external migration tool is needed.

### Negative

- `memory` is volatile and single-process; its snapshot copies all state under one global lock, O(state) per transfer: fine for a lab, wrong for load (item 2).
- Four copies of the adapters and of the schema script; they must be kept equal by review and by the shared contract suite (the hexagonal copy once differed in the collation and was aligned in the final consistency pass, see Risks).
- Idempotency keys and request hashes live with the transfer row or map: no expiry, no size bound, no scoping by caller (item 4).
- One PostgreSQL instance hosts four schemas, so a schema mistake (`currentSchema`) could cross variants (item 9).
- The default isolation is READ COMMITTED with ordered row locks and no retry of serialization failures (item 10); the ledger is not protected against updates at database level (item 12; Week 03 has the immutability trigger).
- Transfer ids can have gaps after a rolled-back transfer on jdbc and not on memory (item 18).

## Risks and failure modes

- The deadlock guarantee relies on PostgreSQL locking rows in the order of the `ORDER BY` (the `LockRows` node runs after the sort): UNVERIFIED (C-12, verify on the Mac); `twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock` and S06-07 are the evidence, not a proof.
- Hexagonal's jdbc adapter initially locked with `ORDER BY id FOR UPDATE` and no `COLLATE "C"`, which would have made its lock order follow the database default collation instead of the byte order of the other three. This was fixed in the final consistency pass (recorded in brief section 9 item 24): all four variants now write `ORDER BY id COLLATE "C" FOR UPDATE`, so the lock order does not depend on the collation in any variant (still PREDICTED; verify on the Mac). The four statements remain four copies, and the two fixture ids sort the same way under any common collation, so the contract could not detect a future drift. The one remaining difference is the read-only listing query `findAllAccounts` of the hexagonal adapter, which has a plain `ORDER BY id` and takes no lock.
- The schema is picked by `currentSchema` in the JDBC URL: a typo creates tables in `public` or fails with a permission error because `pocketbank_app` owns only the four schemas; there is no test that two variants cannot see each other's tables beyond the per-variant `JdbcAdapterTest` runs.
- The database tests are guarded only by the variable `PB_DB_PASSWORD`: when it is set but nothing answers on 127.0.0.1:20605 they fail at context start instead of skipping, and the skipped counts of `test.sh` and S06-12 are not predictable (item 15).
- A write outside a unit is refused by the hexagonal memory store (`requireUnitOfWork`) but not by the jdbc adapters; nested units are refused by the memory stores and joined by Spring on jdbc ([ADR-007](ADR-007-transaction-placement-per-variant.md)).
- The init script uses psql features (`\getenv`, `\if`) of psql 15 and later and Compose volume behaviour that were not executed (C-10, item 21).

## Operational burden

PostgreSQL 16 container with `mem_limit` 512 MiB and `shm_size` 128 MiB (as set in `compose.yaml`; actual use UNVERIFIED), bound to 127.0.0.1 only; four schemas in one database; data persists in the volume `pocketbank-w06-pgdata`: `bash scripts/db-down.sh` removes only the container and network and keeps the volume and the generated passwords, `bash scripts/db-down.sh --volumes` also removes the volume and all data of the four schemas ([../08-RUNBOOK.md](../08-RUNBOOK.md)). The memory mode has no operations at all and loses everything on restart (a restart of a jdbc variant keeps the data).

## Reversibility

HIGH. A fifth adapter (another database, a file store) is a new set of classes behind the same ports and one more configuration branch; removing the memory mode is deleting a package and a configuration class. Replacing the global lock by row-level structures in memory is local to `MemoryStore`.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run):
  - shared `ContractSuite` through `VariantContractTest` (memory for clean, hexagonal, onion; jdbc for layered): `twentyParallelOppositeTransfersKeepTheTotalAndBalance`, `failureAfterDebitRollsEverythingBack`, `failureAfterCreditRollsEverythingBack`, `labResetRestoresFixtureAndRestartsTheSequence`, `ledgerHoldsDebitAndCreditWithBalanceAfterOldestFirst`, `auditSummaryStaysBalancedAfterSeveralTransfers`;
  - layered (database): `JdbcAdapterTest.theSchemaIsAppliedAndTheFixtureIsSeeded`, `lockForUpdateReturnsTheRowsInAscendingIdOrderWhicheverWayTheArgumentsAreGiven`, `lockForUpdateOmitsAccountsThatDoNotExist`, `theSecondInsertWithTheSameIdempotencyKeyRaisesTheRaceException`, `theTableRefusesANegativeBalance`; `TransferServiceJdbcAdapterTest.twoThreadsTransferringInOppositeDirectionsLockInTheSameOrderAndNeverDeadlock`;
  - clean memory (no database): `MemoryOrderingAdapterTest.lockForUpdateReturnsTheLowerIdFirstWhateverTheArgumentOrder`, `insertingASecondTransferWithTheSameKeyIsReportedAsADuplicate`; `MemoryLockAdapterTest.oppositeTransfersCannotDeadlockAndKeepTheMoney`, `concurrentRequestsWithOneKeyProduceOneTransferAndTheRestAreReplays`, `theLockIsFreeAgainAfterAFailedUnitSoAnotherThreadCanRun`; `MemoryRollbackAdapterTest` (10 tests); `SchemaScriptAdapterTest.shippedScriptNamesTheIdempotencyConstraintAndSplitsIntoSevenStatements` (no database); clean database: `JdbcAdapterTest.schemaScriptCanBeAppliedTwiceAndTheFixtureSurvives`, `oppositeTransfersInParallelDoNotDeadlockBecauseRowsAreLockedInIdOrder`;
  - hexagonal: `MemoryAdapterTest` (19, for example `thePairIsReturnedInAscendingIdOrderWhateverTheArgumentOrder`, `theSequenceIsPartOfTheSnapshotSoTheNextIdIsTheOneNeverUsed`, `twentyParallelOppositeTransfersLoseNoMoneyAndNeverDeadlock`); database: `JdbcAdapterTest` (12, for example `initializingTwiceKeepsTheSchemaAndTheFixture`, `thePairIsLockedAndReturnedInAscendingIdOrderWhateverTheArgumentOrder`, `theDatabaseItselfRefusesANegativeBalance`);
  - onion: `MemoryRepositoriesAdapterTest.lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder`, `aDuplicateIdempotencyKeyIsRefusedAndStoresNothing`; `MemoryConcurrencyAdapterTest` (3); `MemoryUnitOfWorkAdapterTest` (8); database: `JdbcAdapterTest.schemaInitializationIsIdempotentAndKeepsExistingData`, `lockForTransferReturnsAscendingIdOrderWhateverTheArgumentOrder`, `theRepositoryTranslatesAUniqueKeyViolationIntoItsOwnException`, `twentyParallelOppositeTransfersNeitherDeadlockNorUnbalanceTheBooks`.
- Scenarios: S06-05 (all four on PostgreSQL: transfer, rollback on both failure points, restart keeps the data, balanced audit), S06-06 (clean, hexagonal and onion swap `memory` to `jdbc` with identical results; layered refuses `memory`), S06-07 (20 parallel transfers over jdbc: no 5xx, `balanced` true, 100000 each), S06-02 (rollback on all four), S06-11 (startup refusals).
- Checks: C-10 (PostgreSQL 16 via Compose on 20605, init script creates the role and the four schemas), C-11 (jdbc adapters pass the contract on a real database in all four variants), C-12 (concurrency), C-15 (swap needs no change in an inner ring), C-18 (the password only in the environment and `.run/db-password`). All pending.

## Migration trigger

Reconsider if: contention appears on a few hot accounts (measure first; then consider an atomic conditional update or optimistic locking with retries, Week 03); the memory mode is wanted for load (replace the snapshot by finer structures or drop the mode); a second schema owner or real tenants appear (separate databases or roles per variant); the ledger must become immutable (a trigger, as in Week 03); the four copies of an adapter drift (extract a shared module and accept the coupling, [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)); the PostgreSQL major version changes (re-check the `ORDER BY ... FOR UPDATE` lock order).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-03 JDBC or JPA, D-04 protecting an invariant, D-05 isolation level, D-13 in-process structure), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../08-RUNBOOK.md](../08-RUNBOOK.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../12-SECURITY.md](../12-SECURITY.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md)
- Source: [layered AccountRepository](../../variants/layered/src/main/java/com/senior/pocketbank/repository/AccountRepository.java), [clean JdbcAccountGateway](../../variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/jdbc/JdbcAccountGateway.java), [clean MemoryStore](../../variants/clean/src/main/java/com/senior/pocketbank/adapter/persistence/memory/MemoryStore.java), [hexagonal JdbcAccountAdapter](../../variants/hexagonal/src/main/java/com/senior/pocketbank/adapter/out/persistence/jdbc/JdbcAccountAdapter.java), [hexagonal PersistenceConfig](../../variants/hexagonal/src/main/java/com/senior/pocketbank/bootstrap/PersistenceConfig.java), [onion MemoryUnitOfWork](../../variants/onion/src/main/java/com/senior/pocketbank/infrastructure/persistence/memory/MemoryUnitOfWork.java), [layered schema.sql](../../variants/layered/src/main/resources/db/schema.sql), [compose.yaml](../../compose.yaml), [db init script](../../db/init/10-roles-and-schemas.sh)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 4](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 15](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md)
