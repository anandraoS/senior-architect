# ADR-010: JDBC (JdbcClient and TransactionTemplate) as the primary adapter, JPA as a comparison variant

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. The JPA path on Spring Boot 4 / Hibernate 7 is UNVERIFIED: native `UPDATE ... RETURNING` through `getResultList()`, binding of an `Instant` in a native query, the exact exceptions of a stale-version flush, and `HibernateJpaDialect` isolation handling (checks C-05, C-12; 17 section 8 items 58 and 59, OPEN).
- Date: 2026-12-07 (generation date).
- Related: [ADR-001](ADR-001-java-21-and-boot-4-with-spring-mvc.md), [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-006](ADR-006-optimistic-versus-pessimistic-locking.md), [ADR-009](ADR-009-idempotency-key-with-unique-constraint.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md).

## Context

### Business context

Choosing between explicit SQL and an ORM is a recurring architecture argument. The lab can answer it with evidence rather than opinion: the same transfer contract, implemented twice against the same tables, run through the same 43 contract tests, with statement counts and lock behaviour compared (S03-11).

### Functional requirements

- One port, `TransferEngine`, with exactly ONE attempt in ONE transaction and no retry inside; the shared `TransferService` retries (ADR-008).
- JDBC adapter: `JdbcClient` with named parameters and `TransactionTemplate` per isolation level; all SQL text in one class, `JdbcSql`.
- JPA adapter: a plain `EntityManager` (no Spring Data repositories), entities `AccountEntity` (with `@Version long version`), `TransferEntity`, `LedgerEntryEntity`; supports `CONDITIONAL_UPDATE` (native guarded `UPDATE ... RETURNING`), `PESSIMISTIC` (`em.find(..., LockModeType.PESSIMISTIC_WRITE)` in lock order) and `OPTIMISTIC` (`@Version`, stale flush mapped to `VERSION_CONFLICT`); `UNSAFE_READ_MODIFY_WRITE` and non-transactional mode are refused before anything is written (400 `unsupported_option`).
- The reads used by the auditor (`accounts`, `ledger`, `reconciliation`) and the fixture reset are plain SQL for both adapters (`JdbcAuditEngine`, `JdbcFixtureEngine`, selected for `jdbc` and `jpa`).

### Non-functional requirements

- Same observable behaviour: the abstract `TransferContractTest` (43 tests) runs unchanged against `jdbc` and `jpa`.
- `spring.jpa.hibernate.ddl-auto=none` (Hibernate never changes the schema) and `spring.jpa.open-in-view=false` (no connection held after the controller returns).

### Constraints

- Both starters are on the class path in every mode, so exactly one `PlatformTransactionManager` exists and must be the `JpaTransactionManager` (17 section 8 item 59); isolation, read-only and timeout come from it.
- `JdbcClient.param("name", <int>)` hits the positional `param(Object, int sqlType)` overload; every int is boxed (item 1).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. JDBC primary, JPA as a tested comparison variant (chosen) | Yes | Hot path SQL is visible and countable; the JPA variant shows what an ORM adds and costs on the same contract. Two code paths to keep equal. |
| B. JPA only (Spring Data JPA repositories) | Yes | Fastest to write for CRUD; locking semantics are hidden behind lock modes and flush timing, the conditional update becomes a `@Modifying` query, and the lock hold time is harder to see. The lesson would be less visible. |
| C. JDBC only | Yes | Smallest; no answer to "what would JPA do here". |
| D. jOOQ or MyBatis | Yes | Type-safe or mapped SQL without a persistence context; a third dependency for no new concurrency lesson. |
| E. Spring Data JDBC | Yes | Aggregate-oriented, no lazy loading; still hides the statement order that matters here. |

Selection criteria, in order: (1) the contention-sensitive statements must be explicit and countable, (2) a faithful ORM comparison on the same tests, (3) one transaction boundary, (4) honesty about what is unverified.

## Decision

JDBC is primary: [JdbcTransferEngine](../../src/main/java/com/senior/pocketbank/engine/jdbc/JdbcTransferEngine.java) (`@ConditionalOnProperty(name = "pocketbank.persistence", havingValue = "jdbc", matchIfMissing = true)`) runs `JdbcSql` statements inside `TransactionTemplate.execute`. JPA is the comparison: [JpaTransferEngine](../../src/main/java/com/senior/pocketbank/engine/jpa/JpaTransferEngine.java) (`havingValue = "jpa"`) with an injected `@PersistenceContext EntityManager`. The adapter is chosen at start (`bash scripts/start.sh --persistence jdbc|jpa|mongo`); only one application instance runs at a time. The transfer service, retry loop, exception mapping and controllers are shared. What the JPA variant does differently, on purpose:

- `CONDITIONAL_UPDATE` is not an entity update: it runs native SQL (`SQL_DEBIT`, `SQL_CREDIT`) because a dirty-checked entity update cannot express the guard in the `WHERE`. This is the hot path for the default strategy, so JPA adds nothing there and costs a native-query round trip through Hibernate.
- `PESSIMISTIC` is `em.find(AccountEntity.class, id, PESSIMISTIC_WRITE)` once per account in `firstId` order (two statements; JDBC uses one ordered `SELECT ... FOR UPDATE`).
- `OPTIMISTIC` loads both entities, mutates fields, `em.flush()` writes `UPDATE ... WHERE id = ? AND version = ?`, and a stale write is translated by `translate`/`isOptimisticFailure` (jakarta `OptimisticLockException`, Spring's `OptimisticLockingFailureException`, or Hibernate's stale-state exceptions matched by simple name) into `VERSION_CONFLICT`.
- The ledger id is `IDENTITY`, so `em.flush()` runs after the `TransferEntity` persist and again after the two ledger entities; the idempotency pre-check runs in a separate read-only transaction.
- Unique violations are detected by SQLSTATE 23505 anywhere in the cause chain, not by constraint name (`hasSqlState`), which is slightly looser than the JDBC check and is harmless because a non-idempotency unique violation finds no stored key and is rethrown.

## Rejected alternatives and reasons

- B and E: they would hide the exact statements and the lock order that the week measures.
- C: the comparison is part of the curriculum (decision matrix D-03).
- D: no new lesson; extra dependency.

## Consequences

### Positive

- The contract is proved once (43 abstract tests) and exercised twice; a divergence between the adapters is a failing test, not an opinion.
- JDBC makes the statement count and order explicit: the default transfer is a pre-check read, `requireBothExist`, two guarded updates, one `transfers` insert and two ledger inserts (statement counts PREDICTED, S03-11 only reports them; no `pg_stat_statements` is available, 17 section 8 item 54).

### Negative

- What JPA adds: entity mapping and `@Version` for free on the optimistic path; automatic dirty checking; a persistence context. What it costs here: hidden flush timing (the code flushes explicitly to keep the failure point deterministic), a persistence context per transaction, extra loads for pessimistic and optimistic paths, a larger exception-translation surface, and a second place where the lock order must be right.
- The JPA core path is UNVERIFIED on Hibernate 7 (item 58); if native `RETURNING` through `getResultList()` does not work, the adapter fails while JDBC is unaffected; the planned fallback is `Session.doReturningWork`.
- Two adapters double the maintenance of every future behaviour change (a new strategy needs both).
- JPA classes are on the class path and initialised in `jdbc` and `mongo` modes too (start-up time, one transaction manager that must be the JPA one).
- JPA cannot run `UNSAFE_READ_MODIFY_WRITE`, so the lost-update demonstration is JDBC only. `/lab/isolation-probe` talks plain JDBC through the shared DataSource and `LabController` refuses it only for `mongo` (the brief says "JDBC only"; the code also allows `jpa`).

## Risks and failure modes

- `failAt` hooks fire after the physical write they name; with lock order `ID` the credit leg can run first, so `AFTER_DEBIT` then fires after both legs (documented in the class Javadoc); every variant still rolls back completely.
- `OptimisticLockException` surfacing as a wrapped `RollbackException` at commit: handled by scanning the cause chain (16 levels).
- A mapped entity column that differs from the schema (`ddl-auto=none`): the failure is at first query, not at start-up.
- Hikari 7 or Hibernate 7 default changes for statement batching or `Instant` binding could alter statement counts; S03-11 is report only.

## Operational burden

Low. The adapter is a start flag; a restart is required to switch (the scenario S03-11 restarts the application). Both adapters write the same tables, so switching never needs a data migration.

## Reversibility

HIGH. Removing JPA deletes one package and one starter; the shared service, controllers and tests keep working (the contract class would lose a subclass).

## Evidence

- Tests: [JdbcTransferContractTest](../../src/test/java/com/senior/pocketbank/JdbcTransferContractTest.java) and [JpaTransferContractTest](../../src/test/java/com/senior/pocketbank/JpaTransferContractTest.java) each declare no test of their own and run the 43 inherited tests of [TransferContractTest](../../src/test/java/com/senior/pocketbank/TransferContractTest.java) (86 executions); `labPersistenceAdvertisesTheNameAndTheSupportedStrategies` and `unsupportedStrategiesAreRefusedWith400UnsupportedOptionAndWriteNothing` check the capability differences; [SecureDefaultsTest](../../src/test/java/com/senior/pocketbank/SecureDefaultsTest.java) `anInvalidPersistenceValueFailsStartup`. PREDICTED to pass, not run.
- Scenarios: S03-11 (restart with `--persistence jpa`, same contract checks and the same optimistic and pessimistic workload; compare statement counts in logs).
- Pending checks: C-01, C-05 (`JpaTransactionManager` with `HibernateJpaDialect` reaches the server), C-12 (Hibernate SQL for `@Version` and `PESSIMISTIC_WRITE`).

## Migration trigger

Reconsider if: C-12 shows the JPA path cannot be made correct on Hibernate 7 (drop the JPA variant or pin a working API); the domain grows entities with real graphs and moderate query complexity (JPA becomes the productive choice for the non-hot paths, JDBC remains for the transfer); an N+1 defect lab (Week 23) needs this module as the example.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-03 JDBC or JPA, D-04)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../10-TESTING.md](../10-TESTING.md)
- Known limitations: [17 section 8 item 1](../17-VERIFICATION.md), [item 54](../17-VERIFICATION.md), [item 58](../17-VERIFICATION.md), [item 59](../17-VERIFICATION.md)
