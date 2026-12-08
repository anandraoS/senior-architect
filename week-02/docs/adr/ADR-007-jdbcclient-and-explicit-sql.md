# ADR-007: JdbcClient with explicit SQL in the repositories, no JPA or ORM

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The `JdbcClient` overload behaviour in Spring Framework 7 is UNVERIFIED (checks C-01, C-12; 17 section 8 items 1 and 29).
- Date: 2026-12-07 (generation date).
- Related: [ADR-001](ADR-001-java-21-and-boot-4-with-spring-mvc.md), [ADR-003](ADR-003-atomic-conditional-update.md), [ADR-006](ADR-006-expiry-by-guarded-updates-with-injected-clock.md), [ADR-016](ADR-016-schema-sql-initialisation-vs-flyway.md).

## Context

### Business context

The correctness of the sale is a handful of SQL statements: a conditional decrement, two guarded status updates, two unique indexes. The team must be able to read exactly which statement runs, how many rows it changes, and which lock it takes. This week's lessons (row locks, hold time, pool saturation) are about the SQL and the connection, so the data-access layer must not hide either.

### Functional requirements

- Conditional `UPDATE` with an affected-row count that drives the decision (`update()` returns the row count).
- `UPDATE ... RETURNING sku, qty` for the guarded expiry.
- `SELECT pg_sleep(...)` and a single-statement reconciliation view for the lab and inventory endpoints.
- Named parameters; typed row mapping for records; UUID and `timestamptz` binding.
- Constraint violations surface as Spring `DuplicateKeyException` so that the checkout can tell the idempotency key from the per-shopper index.

### Non-functional requirements

- Statement text visible in the repository class (reviewable, greppable, copyable into `psql`).
- No lazy loading, no session cache, no hidden flushes; each call is one round trip.
- Light dependencies; the existing `TransactionTemplate` model keeps transaction scope explicit (ADR-015: no connection held during payment).

### Constraints

- Spring Boot 4 / Spring Framework 7 `JdbcClient` is assumed to exist as in 6.1 and later (UNVERIFIED on 7).
- No Flyway, no JPA, no H2 (brief section 1); partial indexes and `RETURNING` are PostgreSQL features (ADR-002).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. `JdbcClient` with SQL text blocks and named parameters, `TransactionTemplate` for scope (chosen) | Yes | Smallest abstraction over JDBC with a fluent API; explicit SQL; Spring exception translation; row counts available. |
| B. `JdbcTemplate` / `NamedParameterJdbcTemplate` | Yes | Equivalent capability and older, widely known; slightly more ceremony. A fine choice; `JdbcClient` was preferred for readability. |
| C. Spring Data JPA / Hibernate | Yes | Productive for CRUD graphs, optimistic `@Version`, dirty checking. For this lab it hides the statement shape, adds flush ordering and a session, and encourages the read-modify-write that ADR-003 warns against. It can express a conditional update (`@Modifying @Query`), but the point is to see the SQL. |
| D. Spring Data JDBC | Yes | Closer to SQL, aggregate-oriented; still generates statements and conventions to learn first. |
| E. jOOQ or MyBatis | Yes | Type-safe or mapped SQL; adds a code generator or XML; reasonable in production, beyond the scope of Week 02. |
| F. Raw JDBC | Yes | Maximum clarity; far more boilerplate (resource handling, exception mapping). `LabController.runSlow` uses raw JDBC deliberately where it needs `SET LOCAL statement_timeout` on a specific connection. |

Selection criteria: SQL visibility, row-count semantics, exception translation, boilerplate, learner time.

## Decision

Repositories (`InventoryRepository`, `CartRepository`, `ReservationRepository`, `StockEventRepository`, `FixtureRepository`) hold their SQL as text blocks and call `JdbcClient` with named parameters. `Sql` converts `Instant` to `OffsetDateTime` (the PostgreSQL driver binds the latter). Services own transactions with `TransactionTemplate`; repositories do not open transactions. No entity classes are mapped to tables; records (`Reservation`, `Product`, `StockView`, `CartLine`) are built by row mappers.

## Rejected alternatives and reasons

- C: the lesson is explicit, short transactions and visible SQL; an ORM is a legitimate production choice for other workloads (rich aggregates, many reads and writes of the same graph) and is not condemned here.
- B: no technical objection; chosen against only on readability.
- D, E: more machinery than the lab needs.
- F: used where unavoidable (one lab method).

## Consequences

### Positive

- Every statement affecting stock can be found by `grep` in one package; documentation and tests quote the same text.
- Row counts decide outcomes (`rows == 1`), which is exactly how the conditional decrement is read.
- No hidden queries: the `/lab/hold` and Little's Law arithmetic apply to a known number of statements per request.

### Negative

- Manual mapping and SQL strings: typos are found at run time; the integration tests against real PostgreSQL are the safety net.
- Overload pitfall ([17 section 8 item 1](../17-VERIFICATION.md), FIXED in files, not compiled): `JdbcClient.param("name", value)` with a primitive `int` argument resolves to the positional overload `param(Object value, int sqlType)` (exact primitive match) instead of the named one, silently mixing named and positional parameters. Every int argument in the repositories is therefore boxed with `Integer.valueOf(...)`. This is a direct cost of explicit SQL with a fluent API; a compile-time check does not exist, and the rule must be kept in code review.
- The SQL is PostgreSQL-specific (partial indexes, `RETURNING`, `pg_sleep`).
- Schema and code can drift; there are no generated types (ADR-016 for the schema side).

## Risks and failure modes

- A future contributor passes a primitive `int` (or `long`, `boolean`) without boxing and gets a runtime failure or wrong binding; the first execution of any statement would expose it, but UNVERIFIED until the tests run.
- Spring 7 may have changed the overload set (C-01, C-12): then item 1 may be moot or different; compile and run the tests before trusting this ADR.
- String concatenation in SQL: only constant column lists are concatenated (`COLUMNS` in `ReservationRepository`); all values are bound parameters, so SQL injection through request data is not possible in those paths. `LabController.runSlow` concatenates an integer already range-checked to 0..5000 into `SET LOCAL statement_timeout`; it is lab-only.
- Row-mapper nulls (for example `payment_ref`) handled explicitly; a new nullable column needs the same care.

## Operational burden

Low. SQL changes are code changes reviewed with tests. `db.sh plan` and `db.sh psql` let a learner run the same text against the database.

## Reversibility

MEDIUM-HIGH. Repositories are small and isolated behind the service layer; swapping to JPA or jOOQ rewrites five classes, and the guarded-update statements would move into `@Modifying` queries or generated DSL calls.

## Evidence

- Tests: SchemaConstraintsTest (SQL against real constraints), AtomicCheckoutTest, ExpiryTest, PhoneRushApiTest. PREDICTED, not run; a green run is the first evidence that item 1 is really fixed.
- Pending checks: C-01 (dependencies resolve), C-12 (query timeout maps to `QueryTimeoutException`), C-14 (test discovery count).

## Migration trigger

Reverse or change when: the number of tables and relationships makes hand-written mapping the main source of defects; a second engine is needed; or a type-safe query tool is mandated by the organisation. Keep the guarded statements as named, tested queries whatever the tool.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-03 JDBC or JPA)
- [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../06a-SOURCE-LISTING-MAIN.md](../06a-SOURCE-LISTING-MAIN.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Known limitations: 17 section 8 items 1 and 29 ([17-VERIFICATION.md](../17-VERIFICATION.md))
