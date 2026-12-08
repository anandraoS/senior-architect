# 22 - Decision Defense (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Nothing was compiled, tested, started or measured when this was written. All numbers are PREDICTED, ILLUSTRATIVE, ASSUMPTION, ESTIMATE or counted by reading; line counts are `wc -l` counts of the generated files and may be off by one for files without a trailing newline. Measurement tables are blank. No claim is made that a technology is universally best, and no claim is made that anything passed. Everything about MongoDB is UNVERIFIED and labelled so wherever it appears. No sentence in this file says that MongoDB lacks ACID or transactions: the comparison is about transaction scope, retry behaviour and modelling cost.

Purpose: a senior architect is paid to make decisions that survive hostile questions. This document prepares the defence of each Week 03 decision: the stakeholder question, the 30-second answer, the quantified trade-off, the competing proposal and why it lost for now, the cost in code and complexity, the evidence status, and the measurable condition that would reverse the decision. The decisions themselves are recorded in [adr/README.md](adr/README.md) and ADR-001 to ADR-016; this file is the rehearsal room, not the record.

Related: [13-QUESTIONS.md](13-QUESTIONS.md) (defence questions D1 to D5), [15-LEADERSHIP.md](15-LEADERSHIP.md) (how to run a defence), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [16-DAILY-LESSONS.md](16-DAILY-LESSONS.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 to C-20 in the checks section, known defects and limitations in the section that lists items 1 to 83), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (decisions D-02 to D-05, D-15, D-16), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

## 1. Decision register

| ADR | Decision | Status of evidence | Cheapest alternative that lost | Reversal cost (ESTIMATE) |
|---|---|---|---|---|
| [001](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md) | Java 21 and Spring Boot 4.0.0 with Spring MVC (platform threads) | Builds UNVERIFIED (C-01, C-04); 17 section 8 items 22 and 57 | Boot 3.5.x with MVC | Medium: one POM parent line and a few framework APIs (`JdbcClient`, Jackson 3 binding) |
| [002](adr/ADR-002-real-postgresql-not-h2.md) | Real PostgreSQL 16 in tests and runtime, never H2 | Design; container start UNVERIFIED (C-02, C-03) | H2 in PostgreSQL mode | Low to switch tools, high in lost meaning (locks, SQLSTATE, `EXPLAIN`) |
| [003](adr/ADR-003-money-as-integer-minor-units.md) | Money is a `long` of minor units (`bigint`, JSON number, `NumberLong`) | `SchemaConstraintsTest`, `TransferContractTest` written, NOT EXECUTED | `numeric(19,2)` / `BigDecimal` | High: every column, DTO and test (a unit change touches the whole API) |
| [004](adr/ADR-004-immutable-ledger-with-balance-projection.md) | Immutable ledger (two entries per transfer) with the balance as a projection kept in the same transaction | `ReconciliationTest`, trigger tests NOT EXECUTED (C-11); 17 section 8 items 11 and 12 | Balance-only table; or event sourcing | High: schema, every writer, reconciliation |
| [005](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md) | `CONDITIONAL_UPDATE` default and lock order `ID` (smaller account id first) | Tests and S03-02, S03-04, S03-06 NOT EXECUTED | `SELECT FOR UPDATE` in request order | Low to medium: one strategy plus the default property |
| [006](adr/ADR-006-optimistic-versus-pessimistic-locking.md) | `OPTIMISTIC` and `PESSIMISTIC` exist as selectable comparison strategies, never the default | S03-07 NOT EXECUTED; counters report only | Optimistic only, or pessimistic only | Low: both are already code |
| [007](adr/ADR-007-isolation-level-and-retry.md) | `READ_COMMITTED` default; `REPEATABLE_READ` and `SERIALIZABLE` selectable; one retry policy for every adapter | S03-03, S03-08 NOT EXECUTED (C-05, C-06) | SERIALIZABLE everywhere | Low: a property, plus a retry-budget review |
| [008](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md) | Ordered locking prevents deadlocks; a bounded full-jitter retry (5 attempts, 10..200 ms) absorbs the rest | `DeadlockAndRetryTest` (10), `RetryExhaustionTest` (3), S03-06 NOT EXECUTED (C-07) | Unbounded retry, or no retry and a 500 | Very low: properties |
| [009](adr/ADR-009-idempotency-key-with-unique-constraint.md) | `Idempotency-Key` stored in `transfers` with a named UNIQUE constraint; replay in a fresh transaction after a race | `TransferContractTest` duplicate-key tests NOT EXECUTED; 17 section 8 items 18 and 25 | Application check, or a separate key table | Medium: schema and replay rules in three adapters |
| [010](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md) | `JdbcClient` primary adapter; JPA/Hibernate as a comparison adapter behind the same port | S03-11 NOT EXECUTED; 17 section 8 items 58 and 59 | JPA only | High if JDBC is removed; low to keep both |
| [011](adr/ADR-011-mongodb-replica-set-transfer-variant.md) | MongoDB single-node replica-set variant of the transfer path, labelled UNVERIFIED | Whole variant UNVERIFIED (C-13, C-14); S03-12 NOT EXECUTED; 17 section 8 items 16, 17, 51 to 53 | No document variant at all | Very low: delete the adapter, the profile and one scenario |
| [012](adr/ADR-012-reconciliation-as-a-first-class-audit.md) | `GET /audit/reconciliation` and `db.sh invariants` check `INV-TOTAL`, `INV-LEDGER`, `INV-PAIRED` | `ReconciliationTest` (8) NOT EXECUTED | Trust the transaction, no audit | Low: read-only code |
| [013](adr/ADR-013-compose-postgresql-with-tests-against-it.md) | Compose-managed PostgreSQL with tests against it (schema `pocketbank_test`) | Scripts NOT EXECUTED (C-09, C-16) | Testcontainers | Medium: test base class and scripts |
| [014](adr/ADR-014-loopback-token-admin-and-lab-endpoints.md) | Loopback binding, token admin, lab endpoints that do not exist unless the lab flag is on | `SecureDefaultsTest` (9), `AdminApiTest` (12), `AdminDisabledApiTest` (4), `LabEndpointsTest` (9) NOT EXECUTED (C-19) | Separate admin deployable with identity | Medium: a new component |
| [015](adr/ADR-015-per-run-random-credentials.md) | Per-run random credentials (database, Mongo, keyfile, admin token) through the environment or stdin | Scripts NOT EXECUTED (C-09, C-17); 17 section 8 item 62 | A fixed lab password in an env file | Low |
| [016](adr/ADR-016-schema-sql-initialisation-vs-flyway.md) | Idempotent `schema.sql` at every start, not Flyway | Not executed; the script-splitting constraint is stated in the file | Flyway from day one | Medium: a versioned migration set |

## 2. Shared numbers used in the defences

All values derive from reading the code or from stated ASSUMPTIONS. They are not measurements; each carries the assumption that produced it, and a measured value must replace it before any decision uses it. Other documents of this week may quote the same numbers; if a value there differs, the derivation here is the reference for this file.

| ID | Quantity | Derivation | Label |
|---|---|---|---|
| N1 | Transfer transaction shape (default path, new key) | Seven statements plus the commit: key lookup, existence check, guarded debit, credit, `transfers` insert, two `ledger_entries` inserts. A replay is two statements (key lookup, ledger balances) | counted from `JdbcTransferEngine.attempt` and `JdbcSql` |
| N2 | Transaction hold time W | 8 round trips x 0.5 ms = 4 ms | ASSUMPTION (loopback, warm; the driver may add isolation round trips, UNVERIFIED) |
| N3 | Row-lock hold of the account locked first | From its UPDATE (statement 3) to the commit: 6 round trips x 0.5 ms = 3 ms (the second account is held 2.5 ms) | ASSUMPTION |
| N4 | Hot-account ceiling | 1 / 0.003 s = 333 transfers per second on one account row, whatever the pool or the thread model | ILLUSTRATIVE |
| N5 | Pool ceilings, N / W (Little's Law) | Pool 10: 10 / 0.004 = 2,500 per second; pool 3: 750; pool 2 with a lab gap of 200 ms (W = 204 ms): about 9.8; pool 3 with `gapMs` 2000 (S03-10): 1.5 | ILLUSTRATIVE |
| N6 | Optimistic attempts, k contenders on one row, one winner per round | k(k + 1) / 2 attempts for k successes when retries are unlimited: k = 10 gives 55, k = 100 gives 5,050. With `max-attempts` 5 and contenders in lock-step at most 5 can win, so k = 10 leaves at least 5 with 503 `try_again`; jitter relaxes this, so the real split is a shape, not a number | ILLUSTRATIVE (lock-step model) |
| N7 | Retry arithmetic | Ceilings after failed attempts 1 to 4: 10, 20, 40, 80 ms (the 200 ms cap is reached only from attempt 6); mean total sleep 75 ms, maximum 150 ms; worst-case request: 5 attempts x 5 s transaction timeout + 150 ms = about 25.2 s, or about 15.2 s when every attempt ends at the 3 s `lock_timeout` | PREDICTED from `RetryPolicy` and the settings |
| N8 | Pessimistic lock hold | `SELECT ... FOR UPDATE` is statement 2, so the lock lasts 7 round trips = 3.5 ms against 3 ms: about 286 against 333 per second on one account (-14 percent) | ILLUSTRATIVE |
| N9 | Deadlock resolution time | `deadlock_timeout=500ms` (Compose): the victim is chosen after at least 500 ms of waiting; S03-06 with `gapMs` 200 predicts about 0.2 + 0.5 + 0.2 = 0.9 to 1.0 s for the victim; with the PostgreSQL default of 1 s about 1.4 to 1.5 s | ILLUSTRATIVE (check C-07) |
| N10 | Connection budget | `max_connections=100` (`compose.yaml`), 3 reserved, about 7 for administration and monitoring: about 90 for applications; 9 instances at pool 10. This lab runs ONE application instance | ILLUSTRATIVE (PostgreSQL defaults, verify) |
| N11 | Hikari wait of 1000 ms | 200 simultaneous requests, pool 10, W = 4 ms: the queue drains in about 200 / 2,500 = 80 ms, all are served. With W = 2 s: 10 are served, about 190 give up at 1 s with 503 `db_busy` | ILLUSTRATIVE |
| N12 | Little's Law with a lock queue | Offered 500 per second: W = 4 ms gives L = 2 in flight; if a hot-row queue makes W = 1 s, L = 500, fifty times the pool of 10 | ILLUSTRATIVE |
| N13 | Isolation retries | At REPEATABLE READ or SERIALIZABLE, k concurrent writers of one row: one commits per round, k - 1 abort with 40001; k = 10 gives 9 aborts in the first round | ILLUSTRATIVE (PostgreSQL behaviour, verify) |
| N14 | Statement-query rows examined (plan lab) | 100,000 rows over 1,000 accounts = 100 per account; `Seq Scan` examines 100,000, an index scan about the 20 rows asked for: 5,000 times fewer rows (rows, not time) | ILLUSTRATIVE (S03-09, check C-10) |
| N15 | Ledger growth | 2 rows per transfer; ASSUMPTION about 0.5 KB per transfer including three indexes: 10,000,000 transfers is about 5 GB | ILLUSTRATIVE |
| N16 | Reconciliation cost | `RECON_ACCOUNTS` aggregates the whole ledger on every call: O(ledger rows); at 10,000,000 transfers about 20,000,000 rows per call | ILLUSTRATIVE |
| N17 | Mongo ledger counter | One `counters` document incremented in every transaction: a global write-conflict point; at 3 ms hold the best case is about 333 transfers per second across ALL accounts, against N4 for one account in PostgreSQL | PREDICTED from design, UNVERIFIED (17 section 8 item 51) |
| N18 | Money constants | `1000000` = INR 10,000.00 per fixture account; standard transfer `50000` = INR 500.00; total `2000000`; amounts 1 to 100000000 | stated by the code |
| N19 | Test counts (recounted by reading) | 161 declared `@Test` methods in 14 classes that declare tests; 203 executions without MongoDB (117 + 43 + 43), 247 with it; `MongoTransferContractTest` is SKIPPED, never counted as passed, without `POCKETBANK_TEST_MONGO_PASSWORD` | counted |
| N20 | Code sizes (lines, counted) | `JdbcTransferEngine` 513, `JpaTransferEngine` 474, `MongoTransferEngine` 518, `JdbcSql` 163, `schema.sql` 69, `TransferService` 116, `RetryPolicy` 49, `ApiExceptionHandler` 193, `SqlStates` 112, `LabController` 187, `IsolationProbe` 488, `AdminController` 157, `EngineConfig` 93, `LoadGenerator` 623, `TransferClient` 552, `scripts/lib.sh` 867; 15 scripts 2,242 lines; 12 scenarios 1,873 lines; 61 main Java files (27 import Spring), 22 test files | counted |

Example consequence of N3 and N4: the hot account row, not the pool and not the thread model, sets the ceiling for one account; every proposal below is judged against that.

## 3. Competing proposals

The proposals a sceptical reviewer will bring. Each entry follows the same shape: who proposes it and why it is attractive, the 30-second answer, the quantified trade-off, cost and complexity, evidence status, and what would reverse the decision.

### 3.1 Serializable everywhere

Stakeholder question: "Make every transaction SERIALIZABLE and stop reasoning about races."

30-second answer: SERIALIZABLE turns races into aborts that the application must retry; it does not make a hot row faster. For this workload the correct statement is a single conditional UPDATE under READ COMMITTED, which is cheaper and was chosen in ADR-005 and ADR-007. The project keeps SERIALIZABLE as a switch, and the write-skew probe shows the one case where it is the only fix.

Quantified trade-off (N13, N6): ten concurrent writers of one account give one commit and nine 40001 aborts in the first round; every abort repeats the whole transaction (N1 says seven statements), and the 5-attempt budget (N7) means a crowd larger than 5 sheds work as `try_again`. Predicate-lock bookkeeping adds memory (verify in the PostgreSQL documentation). The idempotency code relies on seeing a concurrent winner at the next statement in a fresh READ COMMITTED transaction (`lookupReplayFresh`), which a snapshot level would hide inside the first transaction.
Cost and complexity: a retry loop around every transaction (already present: `TransferService`), a mapping of 40001 to `RetryableTransferException(SERIALIZATION)` (`SqlStates`), and tests per mapping (`UnsafeAndIsolationTest`, `RetryExhaustionTest`).
Evidence status: argument from the model plus `UnsafeAndIsolationTest.writeSkewIsPreventedAtSerializableBecauseOneTransactionAbortsWith40001` and S03-08, NOT EXECUTED.
Reversal condition: a business rule spanning several rows that cannot be written as one statement (an "at most N pending transfers per customer across accounts" rule, or the `lab_joint` sum rule). Action: SERIALIZABLE for that transaction only, with the bounded retry already in place.

### 3.2 Event-sourced ledger

Stakeholder question: "Store only immutable events and derive balances. Banks do it; you get audit for free."

30-second answer: the ledger here already is the immutable fact table (two entries per transfer, append-only trigger); the `accounts.balance_minor` column is a projection kept in the same transaction so a funds check is one indexed statement. Full event sourcing adds replay, snapshots, projection lag and upcasting, which Week 15 and Week 21 treat; it does not remove the need to serialise two debits of one account.

Quantified trade-off: with a derived-only balance the funds check becomes `SUM(credits) - SUM(debits)` over the account's entries: O(entries per account) per transfer, which grows without bound unless snapshots exist; with the projection it is O(1) on the primary key (N16 shows the same cost appears in the auditor's query, where it is acceptable because it is off the hot path). An asynchronous projection would let two debits both pass the check against a stale balance, which is the lost update of S03-03 moved into the read model.
Cost and complexity: a snapshot job, a replay tool, projection-lag handling, and an upcasting policy for old events; none exists here (17 section 8 item 19: one ledger pair per transfer, no holds, no fees).
Evidence status: design argument; the invariants `INV-LEDGER` and `INV-PAIRED` are the bridge (the projection is checked against the facts).
Reversal condition: a need to rebuild any historical state at any date, regulatory demand for replay, or many read models fed from one stream. Action: keep the ledger as the event table, add a published stream (outbox, Week 11 and Week 15) and treat the balance as a rebuildable projection.

### 3.3 Balance-only table without a ledger

Stakeholder question: "Just keep the balance. Two `UPDATE`s in a transaction. Why two more inserts per transfer?"

30-second answer: because "the balance is X" is a claim nobody can audit. The ledger lets reconciliation prove `opening + credits - debits = balance` per account and detect a code path that moved money without a record (`ReconciliationTest.moneyMovedBetweenBalancesWithoutALedgerEntryKeepsTheTotalButBreaksBothAccounts`).

Quantified trade-off (N1, N3): the ledger adds 3 of the 7 statements (the `transfers` row and two entries), about 1.5 ms of ASSUMED hold on the locked rows, so the hot-account ceiling falls from about 667 to about 333 per second (a balance-only transaction holds the first row from its UPDATE to the commit: 3 round trips x 0.5 ms = 1.5 ms, versus 3 ms; ILLUSTRATIVE). In exchange the balance can be re-derived and a corrupted balance is detected for that account and for the total (`aCorruptedBalanceIsReportedForThatAccountAndForTheTotal`). Storage: N15.
Cost and complexity: two inserts, one trigger, one index, one reconciliation query.
Evidence status: tests written, NOT EXECUTED; the ceiling difference is arithmetic.
Reversal condition: a workload where nobody reads history and money is not at stake (a points counter); then a balance-only table with a periodic snapshot is fine. For money: none.

### 3.4 NoSQL-first (MongoDB or a key-value store)

Stakeholder question: "Use a document database from day one: no schema migrations, easy horizontal scale."

30-second answer: transfers are multi-record invariants; the question is transaction scope, not a missing capability. MongoDB offers multi-document transactions on a replica set, and the repository contains a variant that uses them (UNVERIFIED). What it costs is modelling and retry behaviour: no row locks to queue on, so contention shows as WriteConflict and retries; a ledger id counter that becomes a global hot spot (N17); and no per-transaction isolation choice (snapshot).

Quantified trade-off (UNVERIFIED, PREDICTED from design): 17 section 8 items 51 to 53. The transactional variant has the same invariants as PostgreSQL if the transactions work; the non-transactional mode (`transactional=false`) with `failAt=AFTER_DEBIT` leaves the debit in place and the reconciliation reports `INV-LEDGER` and `INV-TOTAL` broken, which demonstrates why transaction scope matters, not that the product is unsafe. Horizontal scale needs a shard key; a hot account is a hot shard key (Week 14 hosts sharding).
Cost and complexity: a replica set even for one node, a keyfile, a root user (17 section 8 item 17), a second reconciliation implementation, and an unverified image and driver (C-13, C-14).
Evidence status: whole variant UNVERIFIED; S03-12 reports invariants for the transactional run and reports the rest.
Reversal condition: access patterns dominated by single-document reads and writes with no cross-document invariant (an activity feed, a profile), or a measured need for sharding that PostgreSQL cannot meet. Action: choose the store per aggregate (TECHNOLOGY_DECISION_MATRIX D-01, D-02); keep money in the system with the strongest multi-row guarantees you can operate.

### 3.5 Redis counters in front

Stakeholder question: "Keep balances in Redis, it does a hundred thousand operations a second."

30-second answer: a cache counter is a fast hint, never the authority for money. A balance held in Redis can disagree with the database after eviction, failover or a lost write, and you still need the durable ledger write, so the work is added, not replaced ([../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) entry 4.6).

Quantified trade-off (ILLUSTRATIVE): the hot-account ceiling N4 applies to the durable write anyway; a Redis `DECRBY` removes the row lock only from a pre-check. A decrement followed by a failed insert leaves the counter wrong unless compensated; small per request, certain over enough requests. If Redis is down either money stops or the system bypasses the counter and the database absorbs the load the counter was meant to absorb.
Cost and complexity: a new dependency (Weeks 13 and 16 host caches and locks), failover, a reconciliation job against the ledger, a test environment.
Evidence status: none in this repository.
Reversal condition: reads of balances dominate and a stale value is acceptable (display only): then a cache of the display value with a short TTL. For the debit decision: none.

### 3.6 Per-account actors or queues (single writer per account)

Stakeholder question: "Route every account to one worker and process its transfers one after another. No locks, no deadlocks."

30-second answer: that is the same serialisation as the row lock, moved into the application, and it only works while the routing is exact. A transfer touches two accounts, so it needs both mailboxes or a coordinator: the deadlock problem returns as a mailbox-ordering problem, and a crash loses in-memory state unless every message is durable.

Quantified trade-off: per-account throughput is still 1 / hold time (N4); an actor that waits for an I/O round trip is the lock holder. With two accounts per transfer, ordered mailbox acquisition is the `LockOrder.ID` rule rewritten. What a queue does buy: smoothing bursts and removing connection pressure (a backlog of 50,000 transfers on one account drains in 50,000 / 333 = 150 s, ILLUSTRATIVE), at the cost of an asynchronous answer (the customer sees "received", not "done") and the outbox and idempotent consumer work of Weeks 11 and 15.
Cost and complexity: routing, rebalancing on failure, durable mailboxes, a status endpoint, poison-message policy.
Evidence status: none in this repository.
Reversal condition: sustained arrivals on one account above N4 for longer than the business accepts as queueing delay, or a requirement to accept transfers while the database is unavailable. Action: a bounded queue with an explicit admission policy in front of the same transactional core.

### 3.7 Saga or distributed transaction across services

Stakeholder question: "Debit and credit are separate services: use a saga (or two-phase commit)."

30-second answer: PocketBank has one database; the debit and the credit are two rows in one ACID transaction, which is strictly simpler and stronger than a saga. A saga is the right tool the day a transfer spans a system you do not own (an external bank): Week 10 builds it with compensation and an outbox.

Quantified trade-off: a saga replaces one atomic commit with a sequence of local commits plus compensations: more states (debited-not-credited, compensating), more failure modes, and an eventually consistent view; reconciliation (ADR-012) becomes mandatory rather than a safety net. Two-phase commit across resource managers holds locks across a coordinator round trip, which multiplies the lock hold N3 by the coordinator latency (ASSUMPTION 10 ms adds 3.3 times).
Cost and complexity: state machine, compensating actions, idempotent steps, timeouts for each step.
Evidence status: out of scope here (17 section 8 item 19: no external banking integration, by spec).
Reversal condition: the first counterparty outside the database. Action: keep the internal ledger transactional, add a pending state and an outbox; never extend the local transaction over a network call.

### 3.8 Optimistic locking (`@Version`) as the default

Stakeholder question: "No locks, no blocking, retry on conflict. Scales better."

30-second answer: optimistic concurrency wins when conflicts are rare. A merchant or fee account that receives every transfer is a conflict by construction. The project ships it as a strategy so the claim is tested, and measures retries, not feelings (S03-07 low versus high contention).

Quantified trade-off (N6): k contenders on one row cost k(k + 1) / 2 attempts when retries are unlimited (55 for 10); with the bounded policy of ADR-008 a lock-step crowd above 5 is shed as `try_again`. Every failed attempt repeats statements 1 to 3 or more of N1 and its read, so wasted database work grows with the square of the crowd exactly when the pool is busiest. `versionConflicts` rising while `committed` stays flat is the signature.
Cost and complexity: a `version` column (present), a retry loop (present), bounded attempts, and the mapping of Hibernate's stale-state exception types (17 section 8 item 58; UNVERIFIED on Hibernate 7).
Evidence status: S03-07 and `DeadlockAndRetryTest.optimisticConflictsAreCountedAndTheTotalIsPreserved` NOT EXECUTED.
Reversal condition: low-contention data (customer profile edits, many accounts each rarely contended, where S03-07 shows near-zero `versionConflicts`). Action: allow OPTIMISTIC per use case; keep the conditional UPDATE for balances.

### 3.9 A bigger pool and more threads

Stakeholder question: "We saw `db_busy`. Raise the Hikari pool to 100 and the Tomcat threads to 400."

30-second answer: pool size sets how many transactions run at once; past the database's useful concurrency it adds waiting inside the database, and a hot row or a slow statement is not helped by more connections.

Quantified trade-off: a pool of 100 on one instance consumes all of `max_connections=100` (N10): nothing is left for administration, a second instance or `docker compose exec` psql. Little's Law (N5, N12): the ceiling is N / W; if W grows with N because the work serialises on one row, the ceiling does not rise. More threads in front of a locked row only lengthen the lock queue (S03-10: with `gapMs` 2000 and a pool of 3 the ceiling is 1.5 per second whatever the thread count). Each PostgreSQL backend is a process with memory cost; the lab database has `mem_limit: 512m`.
Cost and complexity: one property, but a retuned connection budget and a changed failure mode (lock timeouts at 3 s instead of fast `db_busy`).
Evidence status: S03-10 shows the saturation side; the oversized-pool side cannot be shown honestly on a laptop where the generator, JVM and database share cores.
Reversal condition: measured `pending` above 0 with low database CPU and low lock waits, and `lambda * W` demanding more connections than configured. Action: raise by the computed amount, re-run, watch lock waits.

## 4. ADR-by-ADR defence

### 4.1 ADR-001: Java 21 and Spring Boot 4.0.0 with Spring MVC ([ADR-001-java-21-and-boot-4-with-spring-mvc.md](adr/ADR-001-java-21-and-boot-4-with-spring-mvc.md))

Stakeholder questions: "Why a framework version nobody has verified?" and "Why not reactive?"
30-second answer: the curriculum targets Boot 4.x with the version pinned in `pom.xml`; the first-build risks are listed as checks (C-01 artifacts, C-04 JSON shape, C-05 isolation reaches the database, C-06 SQLSTATE translation, C-12 Hibernate behaviour, C-14 driver and transactions). JDBC and the Mongo sync driver are blocking, so a reactive stack would still block on the driver. `spring.threads.virtual.enabled=false` on purpose: Week 03 compares pool arithmetic, not thread models (Week 02 did that).
Quantified trade-off: Spring coupling: 27 of 61 main files import Spring (N20); the domain records, `RetryPolicy`, `SqlStates` and the lab tools are plain Java and keep a framework surprise contained.
Competing proposal: pin Boot 3.5.x. Case for: lower first-build risk. Case against: later weeks assume 4.x. Mitigation: verify first, record any fallback.
Cost and complexity: one POM line; the web layer is the `api` package of small controllers plus one exception handler (193 lines).
Evidence status: UNVERIFIED; the largest single unknown (17 section 8 items 22 and 57).
Reversal condition: C-01 fails, or a library drops Java 21.

### 4.2 ADR-002: real PostgreSQL, not H2 ([ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md))

Stakeholder questions: "H2 is faster and needs no Docker."
30-second answer: the behaviour under test is PostgreSQL's: row-lock waits and the re-check of the `WHERE` after a wait, SQLSTATE 40001, 40P01, 55P03 and 57014, `deadlock_timeout`, MVCC snapshots at REPEATABLE READ, `EXPLAIN (ANALYZE, BUFFERS)`, triggers raising `P0001`. H2 reproduces syntax, not concurrency semantics.
Quantified trade-off: cost is a container (512 MB limit) and a few seconds of start; benefit is that 161 declared tests (203 executions, N19) mean something. A suite that passes on H2 against a service that runs on PostgreSQL is the worst combination.
Competing proposal: H2 with a PostgreSQL smoke test. Rejected: the smoke test would not cover the races.
Cost and complexity: tests fail loudly when the database is down, so Docker is a prerequisite.
Evidence status: design; container start UNVERIFIED (C-02, C-03).
Reversal condition: none for locking tests. `RetryPolicyTest` (10) and `SqlStatesTest` (14) already need no database.

### 4.3 ADR-003: money as integer minor units ([ADR-003-money-as-integer-minor-units.md](adr/ADR-003-money-as-integer-minor-units.md))

Stakeholder questions: "Why not `BigDecimal` and `numeric`?" and "What about other currencies?"
30-second answer: a `long` of paise cannot be rounded wrongly, compares exactly, sums exactly in SQL and travels as a JSON integer; floating point is forbidden. `1000000` is INR 10,000.00 and `50000` is INR 500.00. The cost is that a fractional minor unit (interest, FX) needs a separate rule.
Quantified trade-off: the range is amounts 1..100000000 in the API (INR 1,000,000.00), well inside 9.2 x 10^18; `Ids.transferCommand` accepts only a JSON integer (500.9 and "50000" give 400, 17 section 8 item 30). Overflow is not reachable inside the stated ranges; arithmetic stays in SQL (`balance_minor + :delta`) or checked `long` Java.
Competing proposal: `numeric(19,2)` and `BigDecimal`. Safe too; more conversion code and more places to lose a scale.
Cost and complexity: display formatting is the client's job; single currency `INR` only (item 19).
Evidence status: `SchemaConstraintsTest` and `TransferContractTest.nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney` NOT EXECUTED; the strict binding relies on Jackson 3 behaviour (item 57, UNVERIFIED).
Reversal condition: multiple currencies with different exponents, or sub-minor-unit amounts. Action: carry `(amount, currency)` with an exponent table, keep integers.

### 4.4 ADR-004: immutable ledger with balance projection ([ADR-004-immutable-ledger-with-balance-projection.md](adr/ADR-004-immutable-ledger-with-balance-projection.md))

Stakeholder questions: "Why store the balance twice?" and "Is the ledger really immutable?"
30-second answer: the ledger is the fact, the balance is a cache of the sum, updated in the same transaction so a funds check is one primary-key statement. Reconciliation (ADR-012) proves they agree. Immutability is a guard: a `BEFORE UPDATE OR DELETE` trigger raises `P0001`; it does not block `TRUNCATE` and cannot stop the superuser or the owner (17 section 8 item 11), so it is not an audit-grade control.
Quantified trade-off: three more statements per transfer (N1), about 1.5 ms of lock hold (N3 versus a balance-only design, section 3.3); ledger growth N15; the balance can still be wrong if a code path forgets the ledger insert and only reconciliation notices (item 12).
Competing proposals: balance-only (3.3), event sourcing (3.2).
Cost and complexity: schema 69 lines including two triggers; two entries per transfer with `UNIQUE (transfer_id, direction)`; an index `ledger_entries_account (account_id, id DESC)` for the statement query.
Evidence status: `SchemaConstraintsTest` (16) including the trigger tests, `ReconciliationTest` (8), NOT EXECUTED (C-11).
Reversal condition: audit requirements for tamper evidence (hash chains, WORM storage, or separation of the owner role), or ledger size forcing partitioning (N15).

### 4.5 ADR-005: conditional update and ordered locks by default ([ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md))

Stakeholder questions: "Why not `FOR UPDATE`, a version column or Serializable?" and "Why lock in id order?"
30-second answer: the funds rule is a single-row inequality, so the check belongs in the statement: `UPDATE accounts SET balance_minor = balance_minor - :amount ... WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor`. Zero rows means refuse, and the credit never runs (17 section 8 item 5). Locks are taken by the two UPDATEs in ascending account id (`COLLATE "C"` where SQL sorts, `String.compareTo` in Java) so opposite-direction transfers cannot wait for each other.
Quantified trade-off: about 333 transfers per second per hot account at the ASSUMED 3 ms hold (N4) against 286 for pessimistic (N8) and the N6 shape for optimistic; sold-out refusals do not queue behind a lock they do not need (the guarded UPDATE only waits if the row version it can see still satisfies the predicate; verify with `bash scripts/db.sh locks`).
Cost and complexity: one statement, a small rule ("same order everywhere") that every future writer must follow; a second writer that ignores the order reintroduces deadlocks (the lab proves it with `LockOrder.REQUEST`).
Evidence status: S03-02, S03-04, S03-06 and `TransferContractTest` NOT EXECUTED.
Reversal condition: a rule spanning more than two rows, or one account above about 60 percent of the measured single-row ceiling. Action: batching or split balances (section 6), not a different lock style.

### 4.6 ADR-006: optimistic versus pessimistic locking ([ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md))

Stakeholder questions: "Which locking style is right?" and "Why keep three?"
30-second answer: none is right without the workload. The default is the conditional UPDATE; `PESSIMISTIC` and `OPTIMISTIC` are selectable per request in lab mode so S03-07 can report retries, version conflicts and exhaustion under low and high contention. The asserted result is invariants only; counters are reported, never asserted.
Quantified trade-off: N6 and N8 above; PESSIMISTIC adds one round trip inside the lock (3.5 ms against 3 ms); OPTIMISTIC adds retries that scale with the square of the crowd.
Cost and complexity: three code paths per adapter (JDBC all, JPA three, Mongo two); a larger test matrix (`everySupportedStrategyCompletesAHealthyTransferAndKeepsTheTotal`, three concurrency tests).
Evidence status: S03-07 NOT EXECUTED. JPA `PESSIMISTIC_WRITE` generates `FOR UPDATE`, which also blocks foreign-key checks (`FOR KEY SHARE`) from other transactions, unlike the `FOR NO KEY UPDATE` an UPDATE takes (PostgreSQL documentation, verify).
Reversal condition: measurements at the workload's real contention show another strategy winning on latency and error rate.

### 4.7 ADR-007: isolation level and retry ([ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md))

Stakeholder questions: "Why READ COMMITTED?" and "Where is the retry?"
30-second answer: READ COMMITTED with a guarded statement is correct for the single-row rule and never aborts for serialization. REPEATABLE READ and SERIALIZABLE are selectable to demonstrate non-repeatable reads, write skew and the 40001 retry; `TransferService` retries ONLY `RetryableTransferException`, at most 5 attempts, full-jitter backoff (N7). Business errors, injected failures and unknown exceptions are never retried.
Quantified trade-off: N13 aborts for stronger levels; the worst-case request is bounded (N7).
Cost and complexity: `RetryPolicy` 49 lines, `SqlStates` 112 lines, one cause-chain classifier because Spring's translation does not cover every SQLSTATE (check C-06).
Evidence status: `RetryExhaustionTest`, `UnsafeAndIsolationTest`, `RetryPolicyTest`, `SqlStatesTest` NOT EXECUTED (C-05, C-06, C-20).
Reversal condition: a multi-row rule appears (3.1), or retries of a stronger level exceed the budget. Action: raise `max-attempts` only with a measured reason; lower isolation never.

### 4.8 ADR-008: deadlock avoidance and bounded retry ([ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md))

Stakeholder questions: "Why does the lab contain a deadlock?" and "Why only five attempts?"
30-second answer: prevention (ordered locks) is the design; detection plus a bounded retry is the backstop and the thing S03-06 demonstrates, with `lockOrder=REQUEST` and a 200 ms gap. Five attempts with a 10..200 ms full-jitter ceiling bound the worst case (N7) and break retry storms; after that the client gets 503 `try_again` with `Retry-After: 1` and the same key is safe to retry.
Quantified trade-off: N9 (about 1 s for the victim with `deadlock_timeout=500ms`); `lock_timeout` 3 s and `statement_timeout` 5 s via the connection init SQL bound waits, and the 5 s transaction timeout bounds each attempt (17 section 8 item 3).
Cost and complexity: counters per retryable kind in `TransferMetrics`, a handler branch, and the item 50 wording caveat (a lock timeout is retried, then answers `try_again`).
Evidence status: `DeadlockAndRetryTest` (10), `RetryExhaustionTest` (3), S03-06 NOT EXECUTED; deadlock outcomes are timing dependent (items 24, 54).
Reversal condition: `exhausted` above a small fraction of attempts at expected load, or deadlocks observed with `LockOrder.ID` (a new writer ignores the order).

### 4.9 ADR-009: idempotency key with a unique constraint ([ADR-009-idempotency-key-with-unique-constraint.md](adr/ADR-009-idempotency-key-with-unique-constraint.md))

Stakeholder questions: "Why store the key in `transfers`?" and "Why not replay failures?"
30-second answer: the named unique constraint `transfers_idempotency_key_key` is the arbiter under concurrency; storing the key with the business row makes key and effect atomic. The same key with the same from, to and amount replays (200, `replayed:true`, the stored balances); a different body is 422 `idempotency_key_reused`. Rejections (422, 503) are not stored, so a retry is a fresh attempt.
Quantified trade-off: one extra unique index write per transfer; no key table and no cleanup, but keys never expire (item 18, growth). The race handling is real code: the losing request's transaction is aborted by PostgreSQL, so the violation is caught OUTSIDE the template and the key is re-read in a new short transaction (`replayAfterRace`); the same fresh re-read handles `insufficient_funds` when a concurrent duplicate drained an account holding exactly the amount (item 25).
Competing proposal: a key table storing the full response (replays errors too). Better for payment providers; more code and storage.
Cost and complexity: the same logic three times (JDBC, JPA, Mongo), identical by test (`concurrentDuplicateKeyCommitsOnceAndTheRestAreReplays`, `concurrentDuplicateKeyWithExactFundsReplaysInsteadOf422`).
Evidence status: NOT EXECUTED.
Reversal condition: need to replay rejections, detect a changed payload by fingerprint, or expire keys.

### 4.10 ADR-010: JDBC primary, JPA comparison variant ([ADR-010-jdbc-primary-jpa-comparison-variant.md](adr/ADR-010-jdbc-primary-jpa-comparison-variant.md))

Stakeholder questions: "Hand-written SQL in 2026?" and "Why also JPA if one is enough?"
30-second answer: the hot statements are the design; an ORM hides lock scope, statement count and hold time, which this week studies. JPA is kept as a comparison behind the same `TransferEngine` port so the two can be run through the identical contract (the 43 inherited tests) and S03-11. `UNSAFE_READ_MODIFY_WRITE` is refused by JPA with 400 `unsupported_option`.
Quantified trade-off: `JdbcSql` 163 lines of visible statements against Hibernate-generated ones; JPA `OPTIMISTIC` writes through `@Version`, `PESSIMISTIC` through `em.find(..., PESSIMISTIC_WRITE)`; the guarded debit stays a native `UPDATE ... RETURNING` in both adapters. The overload trap (`JdbcClient.param(name, int)`) is the honest cost of the JDBC side (item 1).
Competing proposal: JPA only. Lower typing, hidden statements, flush-order surprises.
Cost and complexity: two adapters to keep equivalent, UNVERIFIED APIs on Hibernate 7 (items 58, 59: native `RETURNING` through `getResultList()`, exactly one `PlatformTransactionManager`).
Evidence status: static only.
Reversal condition: a large CRUD surface where SQL repeats, or a team that needs the ORM (then JPA for the CRUD part only; the money path stays explicit).

### 4.11 ADR-011: MongoDB replica-set transfer variant ([ADR-011-mongodb-replica-set-transfer-variant.md](adr/ADR-011-mongodb-replica-set-transfer-variant.md))

Stakeholder questions: "Why is there a MongoDB adapter in a bank lab?" and "Is the document model worse?"
30-second answer: to compare transaction scope, retry behaviour and modelling cost on the same invariants, honestly labelled UNVERIFIED. The adapter uses `ClientSession` transactions (read concern snapshot, write concern majority) and drives them without the driver's `withTransaction` helper so the retries the service counts stay visible. It is a comparison, not a recommendation.
Quantified trade-off (UNVERIFIED): a single `counters` document makes ledger ids a global conflict point (N17, item 51); inside a snapshot transaction a concurrent commit appears as WriteConflict and is counted as `mongoTransient`, so `versionConflicts` stays 0 (item 52); non-transactional mode is a deliberate partial-failure demonstration (item 53).
Cost and complexity: a Compose profile `mongo`, a keyfile generated per run, a root user for the application (item 17), `db/mongo/*` helpers, one scenario and one skipped-by-default test class.
Evidence status: UNVERIFIED end to end (C-13, C-14); the opt-in test is SKIPPED, never passed, without the password variable.
Reversal condition: the variant is judged noise (delete the profile, the adapter and S03-12), or a team decides to put a document store on the money path (then re-model ids, add least-privilege roles, verify on the target version).

### 4.12 ADR-012: reconciliation as a first-class audit ([ADR-012-reconciliation-as-a-first-class-audit.md](adr/ADR-012-reconciliation-as-a-first-class-audit.md))

Stakeholder questions: "If the transaction is atomic, why audit?" and "Does the audit scale?"
30-second answer: constraints enforce rules per row; they cannot say "the ledger explains the balance". `GET /audit/reconciliation` reports `INV-TOTAL`, `INV-LEDGER` (per account), `INV-PAIRED` and the lab asserts it after every scenario. It would have caught every flaw in the lab (lost update, a path that skips the ledger, a half-written Mongo transfer).
Quantified trade-off: O(ledger rows) per call (N16): fine for a laboratory and for a nightly audit, wrong on a hot path; a production design checkpoints (a balance snapshot plus the entries since) or partitions by day.
Cost and complexity: one SQL query in `JdbcSql`, a read-only service, `bash scripts/db.sh invariants`.
Evidence status: `ReconciliationTest` (8) NOT EXECUTED.
Reversal condition: ledger size where a full scan exceeds the audit window (N16). Action: incremental reconciliation with checkpoints.

### 4.13 ADR-013: Compose PostgreSQL with tests against it ([ADR-013-compose-postgresql-with-tests-against-it.md](adr/ADR-013-compose-postgresql-with-tests-against-it.md))

Stakeholder questions: "Why not Testcontainers?"
30-second answer: one stack for tests and scenarios, visible to the learner, no extra Java dependency; isolation by schema (`pocketbank_test`), sequential tests, a shared abstract base that resets the fixture before each test, barriers instead of sleeps. The same abstract contract runs against `jdbc` and `jpa`, and against Mongo only when `POCKETBANK_TEST_MONGO_PASSWORD` is set.
Quantified trade-off: Compose pays the container start once for many runs; a failed first initialisation leaves a data volume that skips init scripts (remedy `bash scripts/reset.sh --yes`); tests must not run in parallel.
Competing proposal: Testcontainers. Better in CI with parallel jobs.
Cost and complexity: `scripts/test.sh` 65 lines, `scripts/db-up.sh` 177 lines.
Evidence status: scripts NOT EXECUTED (C-09, C-15, C-16); 17 section 8 item 23 (tests never compiled or run).
Reversal condition: CI with parallel jobs, or schema pollution producing flaky tests.

### 4.14 ADR-014: loopback token admin and lab endpoints ([ADR-014-loopback-token-admin-and-lab-endpoints.md](adr/ADR-014-loopback-token-admin-and-lab-endpoints.md))

Stakeholder questions: "Is a static token and an open lab acceptable?" (D5)
30-second answer: for a loopback-only teaching lab with stated limits; not for anything else. Controls: `server.address=127.0.0.1`, per-run random token in a mode-600 file sent through curl stdin, constant-time compare, 503 `admin_disabled` until configured, authentication before parameter binding (item 31), exact `confirm=RESET-POCKETBANK`, `LabController` absent unless `pocketbank.lab.enabled=true` and a conditional controller answering 404 for every method on `/lab/**` (item 28), the startup refusal of unsafe defaults (item 9), actuator limited to health and metrics.
Quantified trade-off: lab and admin code share the process: an attack surface that is zero while loopback holds and unacceptable if it does not; no rate limit on token guesses (item 21); JSON bodies are not size-capped (item 20).
Competing proposal: a separate admin deployable with identity. Right for production.
Cost and complexity: `AdminController` 157 lines, `LabController` 187, `AdminAuth` 36.
Evidence status: `SecureDefaultsTest`, `AdminApiTest`, `AdminDisabledApiTest`, `LabEndpointsTest` NOT EXECUTED (C-19).
Reversal condition: any non-loopback exposure.

### 4.15 ADR-015: per-run random credentials ([ADR-015-per-run-random-credentials.md](adr/ADR-015-per-run-random-credentials.md))

Stakeholder questions: "Why not a fixed lab password in `env.example`?"
30-second answer: no secret exists in any committed file or command line; database passwords, the Mongo root password, the keyfile content and the admin token are generated per run into mode-600 files under `.run/` and passed through environment variables or stdin. `compose.yaml` refuses to start without them (the `:?` form).
Quantified trade-off: the container environment, `docker inspect` and `ps eww` expose them to the same OS user (item 62, C-17); rotation is `bash scripts/reset.sh --yes`, which is destructive; the init script switches statement logging off before `CREATE ROLE ... PASSWORD` (item 7).
Competing proposal: fixed password in an env file; easier, trains a bad habit, leaks into commits.
Cost and complexity: generation logic in `db-up.sh`, `lib.sh` helpers, the Compose placeholder trick for inactive profile variables (item 61, UNVERIFIED).
Evidence status: scripts NOT EXECUTED.
Reversal condition: a shared machine or a deployment: a secret store and workload identity ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)).

### 4.16 ADR-016: `schema.sql` initialisation versus Flyway ([ADR-016-schema-sql-initialisation-vs-flyway.md](adr/ADR-016-schema-sql-initialisation-vs-flyway.md))

Stakeholder questions: "How will you migrate production?"
30-second answer: you will not with this mechanism. Idempotent `CREATE ... IF NOT EXISTS` at every start is enough for a disposable lab; the first deployment or schema change on live data needs versioned migrations (Week 21). Spring splits the script at the semicolon without dollar-quoting, so the trigger function body is a single-quoted string; the file must stay free of backslashes.
Quantified trade-off: zero extra dependency and 69 lines of DDL against Flyway's history table, checksums and tooling; no way to alter a column or backfill safely.
Competing proposal: Flyway from day one. Better habit; more setup for a lab that resets its schema.
Cost and complexity: none now; a migration set later.
Evidence status: not executed (C-15, C-03).
Reversal condition: first deployment, or any change on existing data.

## 5. Stakeholder question bank

Short answers to the questions people actually ask. Each points to where the full answer lives.

| # | Question | Short answer | Where |
|---|---|---|---|
| 1 | Can money ever be created or destroyed? | Not by the default strategy; the lab shows how it can be (`UNSAFE_READ_MODIFY_WRITE` at READ COMMITTED) and reconciliation detects it | [13-QUESTIONS.md](13-QUESTIONS.md) Q1, S03-03 |
| 2 | What if a customer taps "pay" twice? | The same key replays; money moves once | Q9, S03-01 |
| 3 | What if the phone loses signal after tapping? | Retry with the same key: 200 replay or 201, never two debits | Q9 |
| 4 | Why did I get "try again"? | Retries under contention ran out; nothing moved; the same key is safe | Q3, Q10 |
| 5 | Why is my transfer slower on a merchant account? | One row lock serialises everyone paying it | Q16, N4 |
| 6 | How many transfers per second can it do? | Unknown: nothing was measured; arithmetic bounds are 333 per account and 2,500 per pool of 10 under ASSUMED values | N4, N5, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) |
| 7 | Why not NoSQL? | Money is a multi-record invariant; see ADR-011 and section 3.4 | [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) |
| 8 | Is the ledger tamper-proof? | No: a guard against UPDATE and DELETE, not an audit-grade control | 17 section 8 item 11 |
| 9 | How do you know balances are right? | Reconciliation: `INV-TOTAL`, `INV-LEDGER`, `INV-PAIRED` | ADR-012, Q13 |
| 10 | Why integers for money? | No rounding, exact sums | ADR-003 |
| 11 | Is the admin API secure? | For loopback only; limits listed | D5, [12-SECURITY.md](12-SECURITY.md) |
| 12 | Why a deliberately wrong strategy? | A fenced baseline that shows what the right one prevents | D2 |
| 13 | What does the database cost in the cloud? | Structure only; no prices | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| 14 | How do you know it works? | Statically reviewed; nothing was run; C-01 to C-20 decide it | [17-VERIFICATION.md](17-VERIFICATION.md) |
| 15 | What is the first thing to check at 3 a.m.? | `GET /admin/stats` counters, then `bash scripts/db.sh activity`, then `locks` | [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) |
| 16 | Does a bigger pool fix `db_busy`? | Only if hold time and locks are not the cause | section 3.9, Q17 |
| 17 | Can a deploy lose a transfer? | A committed transfer is durable; an in-flight one needs a client retry with the same key | [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) |
| 18 | Why is there a MongoDB variant? | A labelled UNVERIFIED comparison of transaction scope and retries | ADR-011, D1 |
| 19 | Can we use SERIALIZABLE and relax? | It turns races into retries; see section 3.1 | Q12 |
| 20 | What breaks if two writers lock in different orders? | Deadlocks; detected after about 0.5 s in the lab, retried | Q7, S03-06 |

## 6. Hot-account mitigations (design text, not implemented)

Applies to a merchant or fee account that receives every transfer (N4). The repository demonstrates the ceiling and the optimistic retry storm (S03-07, `TransferClient --mode hot-account`); the mitigations below are design text with their cost.

| Mitigation | Idea | Ceiling after (ILLUSTRATIVE, same ASSUMPTIONS) | Cost |
|---|---|---|---|
| Shorter transaction | Fewer round trips after the first UPDATE (for example one multi-row INSERT for the two ledger entries saves one round trip; the existence check runs before the lock, so removing it would not shorten the hold) | Hold 2.5 ms: 400 per second | A less readable statement; marginal |
| Split balances | The merchant balance is N sub-accounts (`MRC-01..MRC-08`), credits pick one by hash, the visible balance is the sum | 8 x 333 = 2,664 per second, then the pool (2,500 at pool 10) is the next limit | Reads must sum; funds checks on the merchant side need care |
| Ledger-only append, asynchronous projection | The transfer inserts ledger rows only; a worker updates the merchant balance in batches | Limited by insert throughput, not by one row lock | The merchant balance lags; debits from the merchant need a different rule |
| Batching | Collect credits for a short window and apply one UPDATE per window | One lock per batch instead of per transfer | Latency of the window; partial-failure handling |
| Admission before the lock | A bounded queue or a waiting room (Week 15) | Smooths a burst; the ceiling is unchanged | An asynchronous answer |

## 7. Cost and complexity summary

| Decision | New code (lines, counted) | New concepts a newcomer must learn | Operational burden |
|---|---|---|---|
| Conditional update and lock order (ADR-005) | `JdbcTransferEngine` 513 (all four strategies), `JdbcSql` 163 | Row locks, affected-row semantics, lock order | Deadlock counter, `db.sh locks` |
| Ledger and projection (ADR-004) | `schema.sql` 69, two inserts per transfer | Immutability trigger, projection | Reconciliation |
| Retry (ADR-007, 008) | `RetryPolicy` 49, `TransferService` 116, `SqlStates` 112 | Full jitter, retryable kinds | `exhausted` and per-kind counters |
| Idempotency (ADR-009) | inside each engine, one unique constraint | Replay rules, fresh-transaction re-read | Key growth |
| JPA comparison (ADR-010) | `JpaTransferEngine` 474, three entities | `@Version`, `PESSIMISTIC_WRITE` | Two adapters to keep equal |
| Mongo variant (ADR-011) | `MongoTransferEngine` 518, `MongoConfig`, `MongoDocs`, audit and fixture engines, `db/mongo/*` | Replica set, sessions, WriteConflict | A second container, UNVERIFIED |
| Reconciliation (ADR-012) | `JdbcAuditEngine` 106, `AuditService` | Invariants | Audit window |
| Compose and scripts (ADR-013, 015) | 15 scripts, 2,242 lines (`lib.sh` is 867 of them), `compose.yaml` 117 | Compose profiles, bash 3.2 | Reset procedure |
| Lab and admin (ADR-014) | `LabController` 187, `IsolationProbe` 488, `AdminController` 157 | Lab flag | Keep lab out of production |
| Tests (ADR-013) | 22 test files, 161 `@Test` methods | Barriers, real PostgreSQL | Database must be running |

## 8. Reversal conditions (measurable)

A decision is only defended if you can say what would end it. Thresholds are ILLUSTRATIVE; set the real value from measurements.

| ADR | Decision | Reverse when | Measure | Action |
|---|---|---|---|---|
| 001 | Java 21, Boot 4.0.0, MVC | C-01 fails, or a library drops Java 21 | First build, dependency tree | Newest stable Boot line; record the fallback |
| 002 | Real PostgreSQL | Never for locking tests | n/a | Pure unit tests may run without it |
| 003 | Integer minor units | Multiple currencies or sub-minor-unit amounts | Product scope | `(amount, currency)` with an exponent table, still integers |
| 004 | Ledger plus projection | Tamper evidence required, or ledger size beyond the audit window | Audit finding, N15 and N16 | Hash chain or WORM export; partition by day; checkpoint balances |
| 005 | Conditional update, ordered locks | A rule over more than two rows, or one account above about 60 percent of its measured ceiling | Transfers per second against N4, `db.sh locks` | Split balances or batching; SERIALIZABLE for the multi-row rule only |
| 006 | Strategies stay selectable, default conditional | Another strategy wins on p99 and error rate at real contention | S03-07 on the real workload | Per-use-case strategy |
| 007 | READ COMMITTED default | A multi-row rule, or stronger-level retries over budget | `serializationFailures`, `exhausted` | SERIALIZABLE for that transaction, bounded retry |
| 008 | Ordered locks and 5 attempts | `exhausted` above about 1 percent of attempts, or any deadlock with lock order `ID` | `exhausted`, `deadlocks` counters | Find the writer that breaks the order; raise attempts only with evidence |
| 009 | Unique-constraint idempotency | Need to replay rejections, fingerprint payloads, or expire keys | Support cases, table growth | Key table with a response fingerprint and TTL |
| 010 | JDBC primary, JPA comparison | CRUD surface above about 30 percent of statements | Statement inventory | JPA for CRUD only |
| 011 | Mongo variant | Judged noise, or a team puts documents on the money path | Review | Delete the variant, or re-model ids and verify on the target version |
| 012 | Reconciliation scan | Scan time above the audit window | Seconds per `GET /audit/reconciliation` at real size | Checkpoints and partitions |
| 013 | Compose for tests | Parallel CI jobs or flaky shared schema | Flake rate | Testcontainers |
| 014 | Loopback, token admin, lab | Any non-loopback exposure | Deployment plan | Split deployables, identity, remove the lab |
| 015 | Per-run credentials | Shared machine or deployment | Environment | Secret store, workload identity |
| 016 | `schema.sql` | First deployment or change on live data | Release plan | Flyway or Liquibase, expand and contract |

## 9. Honest gaps: where the defence is thin

Every item cites [17-VERIFICATION.md](17-VERIFICATION.md) by its number (the list in `GENERATION_BRIEF.md` section 9). "FIXED" means fixed in the files by a static review round and NOT compiled or run, so it stays unverified until the Mac checks pass. The list has 83 items: 38 FIXED (items 1 to 10, 25 to 49, 71, 75 and 79) and 45 OPEN (items 11 to 24, 50 to 70, 72 to 74, 76 to 78 and 80 to 83).

| 17 s8 item | Where | Summary | Status | What it does to the defence, and what to say |
|---|---|---|---|---|
| 1 | all `JdbcClient` calls | `param(name, int)` binds to the positional overload; every int, short and byte is boxed with `Integer.valueOf` | FIXED | The fix is static; one missed call site fails on the first run. Say: "found in review, fixed by convention, not run" |
| 2 | scripts | A stray backup or copy file must never be left in the tree | FIXED | Hygiene; check the tree before packaging |
| 3 | `TransferService`, engines | The 5 s transaction timeout overrides the statement timeout inside a transaction; `lock_timeout` comes from the init SQL | FIXED | The timeout story must name which timeout applies where (N7) |
| 4 | `ApiExceptionHandler` | Every framework 400 is `invalid_request`; 40001, 40P01, 55P03 and 57014 outside the retry loop map to 503 or 504, never 500 | FIXED | The error-shape claim holds only after C-04 and C-06 |
| 5 | engines | The second write never runs when the first affected 0 rows; funds check and debit are one statement | FIXED | The core safety claim; depends on the tests running |
| 6 | `lib.sh`, scenarios | Cleanup traps inside the `tee` group; builds before timed windows; polls instead of fixed sleeps | FIXED | Leftover processes if a scenario aborts |
| 7 | `db/init`, `lib.sh` | Statement logging off before `CREATE ROLE ... PASSWORD`; psql through `sh -c` in the container | FIXED | "Password never logged" depends on server behaviour (C-03) |
| 8 | `reset.sh` | Aborts before deleting `.run` when `docker compose down -v` fails | FIXED | Destructive-script safety unverified |
| 9 | `EngineConfig` | Unsafe strategy, `LockOrder.REQUEST` as defaults refused unless lab mode is on | FIXED | The secure-default claim; `SecureDefaultsTest` not run |
| 10 | `AdminController` | Reset needs the exact confirm value and touches only this schema or database | FIXED | Destructive endpoint is guarded, not proven |
| 11 | `ledger_entries` | The append-only trigger does not block `TRUNCATE` and cannot stop the superuser or schema owner | OPEN | Never call the ledger tamper-proof; it is a guard (ADR-004) |
| 12 | `accounts.balance_minor` | The balance is a projection; a path that forgets the ledger insert is noticed only by reconciliation | OPEN | The reason reconciliation is a first-class audit (ADR-012) |
| 13 | hot account | All transfers to one account serialise on its row lock; ceiling about 1 / lock hold (PREDICTED); optimistic locking turns it into a retry storm | OPEN | The central design limit; section 6 lists mitigations, none is built |
| 14 | `UNSAFE_READ_MODIFY_WRITE` | The lost update is probabilistic without `gapMs`; deterministic proof is the barrier-based test | OPEN | S03-03 reports the race; a run that loses nothing proves nothing about safety |
| 15 | `/lab/isolation-probe` | Takes two pooled connections for its duration; refuses `pool.max < 3` | OPEN | The probe cannot run on a pool of 1 or 2 by design |
| 16 | Mongo variant | Whole variant UNVERIFIED; tests opt-in and SKIPPED without the password variable | OPEN | Never present a Mongo result as established |
| 17 | Mongo variant | The application authenticates with the root user; least privilege would use a dedicated role | OPEN | Lab shortcut; state it in the security defence |
| 18 | `TransferService` | A retry after `try_again` or a client timeout is safe only with the same key; keys never expire | OPEN | Idempotency retention is unsolved (growth) |
| 19 | scope | Single currency, no fees, interest, overdraft, holds or closing; one entry pair per transfer; no external bank | OPEN | Where event sourcing, saga and fee arguments land |
| 20 | `application.properties` | JSON bodies are not size-capped (only form posts are); loopback only | OPEN | Say it; unbounded buffering is possible |
| 21 | `AdminController` | No rate limit on token guesses; lab endpoints have no token | OPEN | The security defence is "loopback only" and nothing more |
| 22 | whole project | Boot 4.0.0, Spring 7, Hibernate 7, Jackson 3, JUnit 6, Hikari 7, driver and SQLSTATE translation UNVERIFIED | OPEN | The largest unknown; every predicted output hangs on it |
| 23 | tests | Never compiled or run; pending tests listed in `10-TESTING.md` | OPEN | No claim that tests pass |
| 24 | scenarios | Fixed sleep offsets where a poll was impossible; deadlock and lost-update outcomes are timing dependent | OPEN | Scenario evidence can be empty on a slow machine; rerun |
| 25 | the three transfer engines | A concurrent duplicate key racing a committed transfer on an account holding exactly the amount got 422 instead of a replay; fresh re-read added | FIXED | The idempotency claim depends on this fix (ADR-009) |
| 26 | JPA and Mongo engines | CONDITIONAL_UPDATE did not check that both accounts exist; `requireBothExist` added, validation order identical | FIXED | Cross-adapter parity claim is static |
| 27 | `TransferClient`, S03-07 | Key prefix limit widened to 2..58; scenario prefix shortened | FIXED | A key-length error would make S03-07 count 400s |
| 28 | `LabDisabledController` | `/lab/**` answered 405 with lab mode off; now 404 for every method | FIXED | The "lab does not exist" claim now holds for all methods (C-04) |
| 29 | `LabController`, `AccountController` | An empty `isolation`, `limit` or `variant` silently used the default; parsed explicitly, empty gives 400 | FIXED | Input strictness is static |
| 30 | `TransferController`, `LabController`, `Ids` | `amountMinor` bound as `Object`; only Integer or Long accepted | FIXED | Relies on Jackson 3 number types (item 57) |
| 31 | `AdminController` | Parameters were bound before authentication; authentication runs first now | FIXED | The 401-before-400 order is static |
| 32 | JDBC audit and fixture engines, services | Persistence condition was case sensitive; now case-insensitive with `@DependsOn("engineConfig")` | FIXED | Startup-failure messages are static |
| 33 | `TransferService` | Default strategy not checked against the adapter; checked at startup | FIXED | A bad pairing now fails at start, not on every request |
| 34 | `PocketBankProperties` | The record's `toString` would include the admin token; masked | FIXED | Token-in-logs claim is static |
| 35 | `SecureDefaultsTest` | Overrides were default properties, so refusal tests silently started the app; passed as arguments now | FIXED | The test now tests what it says; not run |
| 36 | `run-scenario.sh` | `all` ran scenarios needing a lab app without starting it; starts the right mode now | FIXED | The `all` table is static |
| 37 | `db/mongo/init-replset.js` | The catch around `replSetGetStatus` made `rs.initiate` unreachable; error object inspected | FIXED | UNVERIFIED on mongosh |
| 38 | `db.sh mongo` | Compose interpolation needed the PostgreSQL variables; branch did not load them | FIXED | UNVERIFIED (C-13) |
| 39 | `lib.sh` `dc_exec_psql`, `db-up.sh` | Loopback logins are trusted inside the image; the check connects through the service name `db` | FIXED | "Password genuinely verified" is UNVERIFIED |
| 40 | S03-10 | Lock-wait regex matched the header; only key lines match now; recovery assertion added | FIXED | Evidence depends on `db.sh locks` output format |
| 41 | S03-03, 06, 10, 11, 12 | `restart_app` exits the shell, so `if restart_app` was dead code; subshell now | FIXED | Restore-default assertions are static |
| 42 | `lib.sh` `reconcile_ok` | Printed `false` for both `ok:false` and a failed request; `reconcile_state` prints true, false or unavailable | FIXED | Negative assertions need `false` exactly |
| 43 | `db/mongo/*`, `db.sh mongo` | The Mongo root password was an argv value; mongosh authenticates from the container environment | FIXED | UNVERIFIED that mongosh exposes `process.env` |
| 44 | `IsolationProbe` | Workers could be mid-statement when connections closed; probe locked B then A; shutdown first, id order now | FIXED | The probe's own lock order matches the rule it teaches |
| 45 | `ApiExceptionHandler`, `MongoTransferEngine` | Mongo timeouts and socket errors became 500; `MongoUnavailableException` maps to 503 `db_busy` | FIXED | UNVERIFIED with a real outage |
| 46 | `MongoTransferEngine` | Replaying a key whose earlier non-transactional attempt left no ledger rows returned zero balances; now retryable | FIXED | UNVERIFIED |
| 47 | `MongoConfig` | Relied on `getCredential()` for a user-only URI; credential built explicitly | FIXED | UNVERIFIED driver behaviour |
| 48 | `Cli` | `--key=value` forms echoed text after `--`; only the key name is shown | FIXED | Secret-echo hardening is static |
| 49 | `TransferContractTest` | 40 to 60 thread tests against a pool of 10 required every response to be 201; 503 `db_busy` accepted, invariants still asserted | FIXED | The tests tolerate shedding; they do not prove none happens |
| 50 | `ApiExceptionHandler`, brief section 4 | A lock timeout (55P03) is retried and, when attempts are exhausted, answers 503 `try_again`; `db_busy` only for connection failures or a lock failure escaping the retry loop | OPEN | The class Javadoc and the first text of the brief say `db_busy` for a lock timeout; say what the code does |
| 51 | `MongoTransferEngine` | The ledger id counter is one document incremented in every transaction: a global write-conflict hot spot | OPEN | The modelling cost the comparison is meant to show (N17) |
| 52 | Mongo OPTIMISTIC | Inside a snapshot transaction a concurrent commit is WriteConflict (counted `mongoTransient`); `versionConflicts` stays 0 | OPEN | Counters are not comparable one to one across adapters |
| 53 | Mongo non-transactional | Isolation reported as `NONE` (not `SNAPSHOT`); only CONDITIONAL_UPDATE; a replay after a partial failure ends as 503 `try_again` | OPEN | The brief says SNAPSHOT for this mode; the code says NONE |
| 54 | S03-06, S03-10, S03-11 | No PostgreSQL log line is collected, the 504 mapping is not forced, no statement counts for JDBC versus JPA | OPEN | Evidence is counters and reports only |
| 55 | `db.sh mongo`, healthcheck | Takes at most one JavaScript string; the healthcheck reads the root password from the container environment | OPEN | Interactive Mongo debugging is limited |
| 56 | tests | `TransferToolsTest` was not written; tools covered only by scenarios; 161 declared `@Test` methods | OPEN | The load tools have no unit tests |
| 57 | Jackson 3 | Strict `amountMinor` binding and compact JSON rely on Jackson 3 defaults | OPEN | Substring assertions may fail on spacing (C-01, C-04) |
| 58 | `JpaTransferEngine` | Native `UPDATE ... RETURNING` through `getResultList()` and an `Instant` parameter UNVERIFIED on Hibernate 7; fallback `Session.doReturningWork` | OPEN | The JPA adapter may need a one-method change (C-12) |
| 59 | whole project | Exactly one `PlatformTransactionManager` assumed, the `JpaTransactionManager` | OPEN | Isolation, read-only and timeout handling depend on it (C-05) |
| 60 | `lib.sh` | `stat` shadows `/usr/bin/stat`; `idem_key` repeats the same key for the same arguments within one process | OPEN | A repeated call replays instead of creating a transfer |
| 61 | `compose.yaml`, `lib.sh` `dc()` | Compose assumed to interpolate `:?` variables of inactive profiles; placeholder supplied | OPEN | UNVERIFIED (C-13) |
| 62 | `compose.yaml`, `start.sh` | Passwords, keyfile and admin token visible through `docker inspect` and `ps eww` to the same OS user | OPEN | Stated in ADR-015 and D5 |
| 63 | `/lab/isolation-probe` | Every non-repeatable-read run adds one transfer of 1 minor unit from ACC-B to ACC-A; reconciliation stays ok | OPEN | Balances after S03-08 are not exactly the fixture; say so |
| 64 | `LoadGenerator` | Closed-model latency measured from the actual send time; timeouts are censored samples; keys need a run-unique token | OPEN | Never quote a closed-model p99 as user experience |
| 65 | `LabController.isolationProbe` | Refuses only `mongo`, so the probe also runs under `jpa` (the code is the truth, item 15 says JDBC only) | OPEN | Do not claim the probe is JDBC-only; say it was verified by reading only |
| 66 | `JpaTransferEngine` | Treats ANY unique violation (23505) as a possible idempotency race, while the JDBC adapter matches the constraint name | OPEN | Harmless divergence today; a new unique constraint would need a change |
| 67 | `JdbcTransferEngine` | With lock order ID and `from > to` the credit runs before the guarded debit, so a refused transfer holds both row locks before it rolls back | OPEN | A refusal is slightly more expensive than it looks; say so when defending ADR-005 |
| 68 | `compose.yaml`, S03-11 | `pg_stat_statements` is not installed, so statement counts come from logs or are not collected | OPEN | Do not promise per-statement metrics from this stack |
| 69 | `/audit/reconciliation` | Cannot see a ledger line on the wrong account, a wrong `balance_after_minor` or a changed `opening_minor` | OPEN | Reconciliation is necessary, not sufficient; D-8 of 12-SECURITY and the SQL of 20 close part of it |
| 70 | `MongoDocs.num` | Accepts any `Number`; a double would be silently truncated | OPEN | Mongo variant UNVERIFIED; money must stay integer |
| 71 | S03-04 | Concurrency was 30 against a pool of 10 with exact counts, so a pool timeout could flake it; now 10 at a time (still 30 transfers) | FIXED | Fixed by reading, not run; the same flaw in S03-02 was fixed as item 79 |
| 72 | `start.sh`, `EngineConfig` | `--max-attempts` accepts 1..50 in the script, the application refuses above 20 | OPEN | A cosmetic start-up failure, not a money issue |
| 73 | `db-up.sh`, `compose.yaml`, `start.sh` | Credentials are said to be "per run" but live until `reset.sh --yes`; only the admin token changes at each start | OPEN | Say "per `.run` lifetime" when defending ADR-015 |
| 74 | `LabController` | `gapMs` up to 2000 ms lets one lab request hold locks and a connection for 2 s with no admission limit | OPEN | Lab mode is loopback only; never enable it on a shared host |
| 75 | `jfr.sh` | `jfr.sh start` used to write the environment (token, passwords) into the recording; now passes `jdk.InitialEnvironmentVariable#enabled=false` | FIXED | Fixed by reading, option syntax UNVERIFIED (C-20); still treat every `.jfr` as sensitive |
| 76 | `db.sh` | The output key `waiting_sessions=` has two definitions (`activity` and `locks`) | OPEN | S03-10 reads only the `locks` form; do not compare the two numbers |
| 77 | `jfr.sh locks` | Counts JVM monitor waits only; PostgreSQL row-lock waits never appear | OPEN | Use `db.sh locks` for row locks |
| 78 | `S03-12.sh` | `I_RECON` is printed but not asserted | OPEN | The Mongo "books balanced" property is only printed |
| 79 | `S03-02.sh` | Was 20 client threads against a pool of 10: a 503 `db_busy` counted as `other` and failed the tally on a cold machine; now 10 threads (the pool size) | FIXED | Fixed by reading, not run; money invariants were always asserted |
| 80 | `MongoTransferEngine` | The 5 s transaction timeout bounds only the commit (`maxCommitTime`) | OPEN | Mongo variant UNVERIFIED (C-14) |
| 81 | `db/schema.sql` | No index on `transfers.from_account` or `to_account` | OPEN | Only matters if an `accounts` row is ever deleted |
| 82 | `FixtureService`, `lib.sh` | Health can be UP before the start-up seeding of an empty database | OPEN | Only a first manual request on a new volume could notice (C-15) |
| 83 | `IsolationProbe` | Error codes `probe_needs_pool` (400) and `probe_failed` (500) are outside the documented list | OPEN | Any "all error codes" list must include them |

Counts at the time of writing: 83 items, 38 FIXED (items 1 to 10, 25 to 49, 71, 75 and 79; all unverified until the Mac checks pass) and 45 OPEN. Re-check [17-VERIFICATION.md](17-VERIFICATION.md) for items appended after this document was written.

## 10. Reversal cost ordering

From cheapest to most expensive to reverse (ESTIMATE): ADR-008 (properties), ADR-007 (a property), ADR-015 (scripts), ADR-011 (delete a profile and an adapter), ADR-012 (read-only code), ADR-006 (strategies already exist), ADR-005 (one default and one rule), ADR-014, ADR-013, ADR-016, ADR-009 (schema and replay rules in three adapters), ADR-001, ADR-010 (every repository if JDBC goes), ADR-004 (schema, writers, reconciliation), ADR-003 (every column and DTO), ADR-002 (cheap to swap tools, meaning lost). Decisions on the left should be changed quickly on evidence; decisions on the right deserve more design time before they are made.

## 11. Hostile question rehearsal

Practise aloud, 60 seconds each; the pointer shows where the material is.
1. "You have not run any of this. Why should I believe it?" You should not believe it yet; it is reviewed statically, the checks C-01 to C-20 decide it, and 17 section 8 items 22 and 23 list the unknowns and the untested.
2. "Why is the conditional UPDATE safe? Show me." Section 4.5 and Q11: the row lock serialises, the predicate is re-checked after the wait, and the second write never runs after a 0-row first write.
3. "Why not SERIALIZABLE and be done?" Section 3.1: aborts instead of waits, and a budget of five.
4. "A pool of 10 is tiny. Are you serious?" N5: 2,500 per second for a 4 ms hold; the number is arithmetic on an ASSUMPTION.
5. "Your ledger can be truncated." True (item 11). It is a guard, and the document says so.
6. "Your idempotency does not store failures." Q9: deliberate; the cost is named (keys never expire, item 18).
7. "What is your p99?" None is measured; result tables are blank on purpose.
8. "Why a MongoDB adapter?" Section 4.11 and D1: a comparison, labelled UNVERIFIED.
9. "What about a merchant account that receives everything?" Section 6, N4, Q16.
10. "Why a deliberately wrong strategy?" D2.

## 12. Preparing your own defence

1. Pick the decision, write the question a hostile reviewer would ask, and answer it in 30 seconds.
2. Compute one number with its label (an N-style row) and say which assumption it hangs on.
3. Name the competing proposal in its strongest form and the condition under which it wins.
4. List what you have not run and the item numbers in 17 section 8 that apply.
5. State the measurable reversal condition and the action.
6. Rehearse with a partner who has read only the ADR; every question they ask that you cannot answer is a missing line in the ADR or a missing experiment.
