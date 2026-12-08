# 04 - Concepts (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. This document explains the ideas behind the Week 02 code. Statements about PostgreSQL, HikariCP,
pgjdbc, the JDK and Spring describe documented behaviour as best known; anything that depends on the exact version Spring Boot
4.0.0 brings (PostgreSQL JDBC driver, HikariCP 7, Spring Framework 7) or on macOS and Docker Desktop is marked UNVERIFIED and
belongs to the checks in [17 Verification](17-VERIFICATION.md). Every number is ILLUSTRATIVE, an ASSUMPTION or an ESTIMATE;
nothing was measured.

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [03 Architecture](03-ARCHITECTURE.md) |
[05 Notes](05-NOTES.md) | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [11 Performance](11-PERFORMANCE.md) |
[18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) | [ADR index](adr/README.md) | repository files:
[CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)

## 1. How to read this document

Each section follows the same pattern: what the concept is, how it works inside, how this project uses it, misconceptions, and
when to use or avoid it. Every concept carries one of three project statuses, because the specification asks for each
technology to be explained beyond the subset implemented:

| Status | Meaning |
|---|---|
| DEMONSTRATED | Implemented in the code and exercised by a test or scenario |
| PARTLY | Used, but only one facet is exercised |
| NOT DEMONSTRATED | Explained here for understanding only; no code, test or scenario runs it. Section 16 lists them all in one place |

Source paths are relative to `src/main/java/com/senior/phonerush/`. Sections 2 to 6 are about the database, 7 and 8 about the
pool and its arithmetic, 9 to 13 about threads, queues, deadlines and cancellation, 14 about the Java memory model, 15 about
layering.

Prerequisites: Week 01 ([04 Concepts of Week 01](../../week-01/docs/04-CONCEPTS.md): threads, heap, `volatile`, `synchronized`,
Little's Law introduction in its section 16.4) and basic SQL.

## 2. Transactions and isolation

Project status: DEMONSTRATED for READ COMMITTED with a conditional `UPDATE`; NOT DEMONSTRATED for REPEATABLE READ, SERIALIZABLE,
savepoints and two-phase commit.

### 2.1 What a transaction promises

A transaction groups statements so that they are applied all or nothing (atomicity), move the database from one valid state to
another (consistency: constraints hold), do not see each other's half-finished work to the degree the isolation level allows
(isolation), and survive a crash once committed (durability: PostgreSQL writes the commit record to the write-ahead log before it
acknowledges the commit, with `synchronous_commit` on by default). In this project the unit of atomicity is the reserve
transaction: the stock decrement, the reservation row and the stock event either all exist or none does.

Spring's `TransactionTemplate` (used by `AtomicCheckoutStrategy`, `ExpiryService`, `FixtureService`, `ProductService` for lab holds)
borrows a connection from the pool, switches it to manual commit, binds it to the thread, runs the callback, and commits or rolls
back. Repositories that use `JdbcClient` inside the callback find the bound connection and reuse it. Rollback rule: a
`RuntimeException` (including `ApiException`, which extends it, and `DuplicateKeyException`) rolls back; a checked exception
would not by default. That is why throwing `ApiException(409, "out_of_stock")` from inside the callback is a correct way to abort.
Outside a template each `JdbcClient` call borrows a connection, runs one statement in auto-commit and returns it, so a
two-statement sequence outside a transaction is two independent transactions (this is exactly the flawed baseline).

### 2.2 The anomalies and the levels

An isolation level defines which anomalies a transaction may observe.

| Anomaly | Description | Example here |
|---|---|---|
| Dirty read | Reading another transaction's uncommitted change | A buyer sees `available = 2` that is later rolled back |
| Non-repeatable read | Reading the same row twice and getting different committed values | `available` is 3, then 2 within one transaction |
| Phantom read | A repeated query returns a different set of rows | `count(*)` of reservations changes |
| Lost update | Two transactions read a value and each writes a result based on it; one write overwrites the other | The unsafe checkout (section 6) |
| Write skew | Two transactions read overlapping data and update disjoint rows, each valid alone, together violating a rule | Two sweepers deciding from the same snapshot (not present here) |

PostgreSQL implements three real levels (READ UNCOMMITTED behaves as READ COMMITTED):

| Level | Snapshot taken | Dirty read | Non-repeatable read | Phantom | Lost update on a contended row | What the second writer of a row experiences |
|---|---|---|---|---|---|---|
| READ COMMITTED (default, used by this project) | At the start of each STATEMENT | No | Possible | Possible | Prevented only if the write is relative or the row is locked; plain read-then-write loses updates | Waits for the first writer; if it commits, re-evaluates the statement's `WHERE` on the new row version and proceeds or skips the row |
| REPEATABLE READ | At the first statement of the transaction | No | No | No in PostgreSQL | Prevented by an error | Waits; if the first writer commits, fails with `ERROR: could not serialize access due to concurrent update` (SQLSTATE 40001); the application must retry the whole transaction |
| SERIALIZABLE (SSI) | As REPEATABLE READ, plus dependency tracking | No | No | No | Prevented | Serialization failures (SQLSTATE 40001) can also arise without any row conflict; retry loops are mandatory |

Project decisions: no code sets an isolation level, so every transaction here is READ COMMITTED (assumption AS-08 in
[01](01-REQUIREMENTS.md)). The design needs nothing stronger because every contended decision is a single conditional statement
(section 2.3) and every lifecycle change is a guarded `UPDATE` (section 6). Choosing REPEATABLE READ would convert the waits into
40001 errors that this code does not retry; the 40001 would surface as a 500 (or fall through the generic handler), which is a
reason to treat isolation changes as a design change, not a configuration tweak. Week 03 compares isolation levels directly.

### 2.3 The conditional UPDATE under READ COMMITTED: why the row lock serialises

The heart of the week is one statement (`InventoryRepository#tryDecrement`):

```sql
UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty
```

What PostgreSQL does, per the documented READ COMMITTED behaviour for `UPDATE`:

1. The statement takes its snapshot when it starts and finds the row version that is visible in it and matches the `WHERE`.
2. To change the row it must lock that row version. If no other transaction has changed or locked it, the lock is granted at once
   and held until the end of THIS transaction (commit or rollback); the new row version is written.
3. If another transaction has already updated or locked the row and has not finished, this statement WAITS for that transaction
   to end. This wait is the serialisation: ten buyers form a queue on one row lock.
4. If the other transaction rolls back, the statement proceeds with the original row version. If it commits, PostgreSQL does not
   fail the statement (that is what REPEATABLE READ does). It fetches the newest committed version of the row and re-evaluates
   the `WHERE` clause against it (the mechanism is called EvalPlanQual). If the new version still satisfies
   `available >= :qty`, the update is applied on top of it (`available - :qty` is computed from the NEW value); if not, the row is
   skipped and the statement reports 0 rows.
5. The caller turns affected rows 1 into success and 0 into `409 out_of_stock`.

ILLUSTRATIVE timeline, stock 3, buyers B1 to B10 arriving together (the order among them is arbitrary):

| Step | Event | `available` committed |
|---|---|---|
| 1 | B1 `UPDATE` locks the row, 3 becomes 2 in its transaction; B2..B10 wait | 3 |
| 2 | B1 inserts its reservation and event, commits; lock released | 2 |
| 3 | B2 resumes: row re-read as 2, `2 >= 1` holds, becomes 1, B2 holds the lock now; B3..B10 wait | 2 |
| 4 | B2 commits | 1 |
| 5 | B3 resumes: 1 becomes 0, commits | 0 |
| 6 | B4 resumes: re-read 0, `0 >= 1` is false, 0 rows, `out_of_stock`, rolls back; B5..B10 do the same one after another | 0 |

Exactly three succeed and seven fail, in any arrival order, without the application ever reading the stock. No timing
assumption is involved: the outcome follows from the lock and the re-check, which is why `AtomicCheckoutTest` can release ten
threads together with a latch and assert 3 and 7. The price of the design is also visible: the row lock is held from the
`UPDATE` to the commit, so all checkouts for a SKU run one after another through that window. The throughput of ONE hot SKU is
bounded by `1 / (lock hold time)`, independent of the pool size: with an ASSUMED hold of 3 ms per reserve transaction the bound
is about 333 reservations per second per SKU (ILLUSTRATIVE; one reason the specification asks for later weeks to shard or queue
hot SKUs).

The same re-check is why the reserve code re-reads the idempotency key after a failed decrement (section 5.3): the statement may
have waited for a concurrent request with the same key that just committed.

Misconceptions:

- "`SELECT` the stock inside the transaction, then `UPDATE`, and READ COMMITTED protects me." It does not: the `SELECT` takes no
  lock, so two transactions read 3 and both write (section 6).
- "A transaction serialises everything it touches." Only locks, conflicts and the isolation level order transactions. A plain
  `SELECT` neither blocks nor is blocked in PostgreSQL.
- "`available >= :qty` in the `WHERE` is just an optimisation." It is the correctness condition; remove it and the `CHECK
  (available >= 0)` constraint would raise an error for the over-buyer instead of a clean rejection, and with no constraint the
  stock would go negative.

When to use: any counter where the decision is "subtract if enough". When not to: decisions that depend on several rows or on
data read earlier in the transaction (use a lock, an explicit version check, or SERIALIZABLE with retries).

### 2.4 Transaction scope, timeouts and the connection

A transaction holds a connection and its locks until it ends. Keep it short and put nothing slow or remote inside: the simulated
payment is deliberately outside (ADR-015), because 200 ms of payment inside a transaction would hold a pooled connection and the
inventory row lock for 200 ms and cap the whole sale at `1 / 0.2 = 5` reservations per second. Timeouts: `TransactionTemplate`
`setTimeout(5)` makes Spring give the statements the REMAINING transaction time as their statement timeout, which overrides the
global `spring.jdbc.template.query-timeout` inside the transaction (known defect 3). PostgreSQL has its own server-side limits
that this project does not set: `statement_timeout`, `lock_timeout` (SQLSTATE 55P03), `idle_in_transaction_session_timeout` and
`deadlock_timeout` (about 1 s before a cycle is checked; the victim gets SQLSTATE 40P01).

Deadlock. Two transactions that each hold a lock the other needs form a cycle; PostgreSQL aborts one. The standard cure is one
global lock order. This project has one known possible cycle (sweep versus re-checkout, known defect 18, mapped to a 503 retry,
not prevented): see [03 Architecture](03-ARCHITECTURE.md) section 11.

Not demonstrated: savepoints (partial rollback inside a transaction), `SELECT ... FOR UPDATE`, two-phase commit, long-running
transactions and their effect on vacuum.

## 3. MVCC: how PostgreSQL lets readers and writers coexist

Project status: PARTLY (the behaviour is relied on and visible in `pg_locks` and `db.sh locks`; bloat and vacuum are not
exercised).

Multi-version concurrency control keeps several versions of a row. Each row version (tuple) carries the id of the transaction
that created it (`xmin`) and, when it has been updated, deleted or locked, the id of the transaction that did so (`xmax`). A
snapshot is the set of transaction ids that were committed when the snapshot was taken; a tuple is visible to a snapshot if its
`xmin` committed before it and its `xmax` did not (or is not committed in it). Consequences:

- Readers never block writers and writers never block readers: a `SELECT` just sees the version that is visible to its snapshot.
  That is why `GET /inventory` and `GET /products` stay answerable while a checkout holds the row lock. The read lane exists
  because reads compete for CONNECTIONS, not for row locks.
- An `UPDATE` does not change a row in place: it writes a new row version and marks the old one with its `xmax`. The old version
  is dead once no snapshot can see it. The single `inventory` row is rewritten for every checkout and every expiry, so a busy sale
  produces many dead versions of one row. Autovacuum removes them in the background, and PostgreSQL can prune dead versions of a
  page opportunistically and reuse the space when an update touches no indexed column (a heap-only tuple, HOT, which applies
  to `available` because it is not indexed). On a 10-row table this is invisible; on a hot row under sustained load it is the
  reason a counter row is a poor place to put a million updates per hour and a reason to use buckets or a queue
  (UNVERIFIED here, not measured).
- Row-level locks are recorded in the tuple (`xmax` plus lock bits), not in a shared lock table, so locking many rows costs no
  lock-table memory. A transaction that must wait for a row lock waits for the locking transaction's id (visible in `pg_locks` as
  a `transactionid` lock with `granted = false`, and a `tuple` lock for the queue head). `bash scripts/db.sh locks` prints these.
- Because an uncommitted update is invisible to others but still holds the row, two concurrent `INSERT`s of the same unique key
  conflict even though neither is visible: the second waits for the first transaction to end (section 4.3).
- A transaction left open ("idle in transaction") pins old versions and holds its locks and connection: the usual cause of mystery
  stalls.

Misconceptions: "MVCC means no locks" (writers still lock rows and block each other); "a long read-only transaction is free"
(it holds a snapshot that stops vacuum); "READ COMMITTED sees a consistent picture of the database" (each statement does, the
transaction as a whole does not: this is why `view` computes `available`, `reserved` and `confirmed` in ONE SQL statement).

Not demonstrated: VACUUM and autovacuum tuning, bloat, `pg_stat_user_tables.n_dead_tup`, transaction id wraparound, tuple
freezing.

## 4. Constraints and partial unique indexes

Project status: DEMONSTRATED (`SchemaConstraintsTest`, 11 tests).

### 4.1 Constraint kinds

| Constraint | Enforced when | Violation (SQLSTATE) | Spring exception here |
|---|---|---|---|
| `NOT NULL` | Every write | not_null_violation 23502 | `DataIntegrityViolationException` |
| `CHECK (expr)` | Every insert or update of the row | check_violation 23514 | `DataIntegrityViolationException` |
| `UNIQUE`, `PRIMARY KEY`, unique index | Every insert or update touching the key | unique_violation 23505 | `DuplicateKeyException` |
| `FOREIGN KEY ... REFERENCES` | Insert of the child, delete or key change of the parent | foreign_key_violation 23503 | `DataIntegrityViolationException` |
| Exclusion constraint, deferrable constraints, triggers | Not used | 23P01 and others | n/a |

Constraints are the database's last line of defence: they hold whatever the application bug, restart or manual `psql` session. They are
complementary to transactions, not a replacement: a CHECK sees one row and cannot express `available + reserved + confirmed =
total` (it spans tables) nor stop the lost update (an absolute write of 2 is a perfectly valid row). In this schema:

- `CHECK (available >= 0)` and `CHECK (available <= total)` make a negative or inflated stock impossible to commit. Under the
  atomic design they never fire (the `WHERE` clause rejects first); under the flawed baseline they cannot fire either, because
  the baseline computes an in-range absolute value. That asymmetry is the lesson of `UnsafeCheckoutTest#theCheckConstraintsDidNotStopTheOversell`.
- `CHECK (qty BETWEEN 1 AND 2)` on carts and `CHECK (qty > 0)` on reservations enforce the "validate positive quantities" rule
  at the lowest layer, in addition to the controller check.
- `CHECK (status IN (...))` and `CHECK (reason IN (...))` make the lifecycle and the audit vocabulary closed sets.
- `REFERENCES products (sku)` stops a reservation for a non-existent product. `stock_events` deliberately has no foreign key so
  the audit survives anything done to the other tables.

### 4.2 `ON CONFLICT`

`INSERT ... ON CONFLICT (cols) DO UPDATE SET ...` (cart upsert) and `DO NOTHING` (seed) are atomic insert-or-update statements
that rely on a unique index as the conflict arbiter; they replace the race-prone "select, then insert or update". They are
idempotent by construction. They are not used for reservations because the reservation insert must FAIL on a duplicate key: the
failure triggers the rollback of the decrement and the replay path.

### 4.3 Unique indexes, waits and the winner

When a transaction inserts a row, PostgreSQL checks the unique index for a conflicting key. If the conflicting entry belongs to a
transaction that is still in progress, the inserter waits for that transaction to commit or abort: if it committed, the insert
fails with 23505; if it aborted, the insert goes ahead. So a unique index is a serialisation point for concurrent inserts of
equal keys, and exactly one of them can win. The loser's whole transaction is then aborted (any statement error aborts a
PostgreSQL transaction unless a savepoint is used), which is precisely what returns the unit it had decremented
([03 Architecture](03-ARCHITECTURE.md) section 7.4).

### 4.4 Partial indexes

A partial index is built on the rows that satisfy a predicate. Two uses here:

- `UNIQUE ... (shopper_id, sku) WHERE status IN ('RESERVED', 'CONFIRMED')` enforces "one live reservation per shopper and SKU" while
  letting expired rows pile up: uniqueness is evaluated only among the indexed rows, and a row enters or leaves the index when
  an update changes whether it satisfies the predicate.
- `(expires_at) WHERE status = 'RESERVED'` is small and answers the sweep's query, which carries the same predicate (the planner
  can use a partial index only when the query's `WHERE` implies the index predicate).

Trade-offs: the predicate is part of the invariant (insert a row with a status outside the predicate and the uniqueness is not
checked); the index is useless for queries that do not imply the predicate; and with tiny tables the planner prefers a
sequential scan regardless (that is why `db.sh plan` carries a warning). Alternatives: a plain unique constraint (cannot express
the exception), a trigger (slower, easy to get wrong), a separate "active reservations" table (more moving parts).

Misconceptions: "a unique constraint prevents the second request" (it prevents the second ROW; the second request also needs its
other side effects undone, here by the transaction rolling back); "`NULL`s conflict in unique indexes" (they do not, not used here).

## 5. Idempotency keys

Project status: DEMONSTRATED for the key as a unique constraint with replay and cross-shopper rejection; NOT DEMONSTRATED for
payload fingerprints, key expiry and response caching.

### 5.1 The problem and the idea

`POST` is not idempotent by definition: repeating it may repeat its effect. Networks lose responses, mobile apps retry, users
double-click. The client cannot tell "the server never got it" from "the server did it and the answer was lost", so it must be
allowed to retry safely. An idempotency key is a client-chosen token (here a header, 8 to 64 characters of `[A-Za-z0-9_-]`)
that names ONE logical operation; the server guarantees the effect happens at most once per key and that repeats get the
original result.

### 5.2 How the project implements it

- The key is a column with a `UNIQUE` constraint on `reservations`. Every other defence is an optimisation; the constraint is the
  arbiter.
- Sequential retry: the first lookup finds the row; if the same shopper made it, the original reservation comes back with 200 and
  `replayed:true` and nothing is written. If another shopper presents the key, it is a client error: 422
  `idempotency_key_reused`. The key is therefore bound to the shopper that created it, so one shopper cannot learn or hijack
  another's reservation through a guessed key.
- Concurrent retry: both requests miss the lookup, one commits first, the other fails at the insert (or, when the last unit was
  taken, at the decrement, see below), rolls back (returning its unit) and replays the winner's row. One `201`, the rest `200`.
- Re-read after a failed decrement: the conditional `UPDATE` waits for the row lock; a same-key request may have taken the last
  unit and committed in the meantime, so a 0-row result is followed by a second key lookup before answering `out_of_stock`
  (known defect 2, fixed statically). Without it the retry of a SUCCESSFUL request would be told "sold out".
- What is not stored: a rejected attempt (`out_of_stock`, `already_reserved`) leaves no row, so the key stays free and a later
  retry is evaluated afresh (the answer may differ if stock was released). A key whose reservation has since EXPIRED replays as
  200 with status `EXPIRED` (documented choice, ADR-004, known defect 24): the client must read `status`.

### 5.3 Design dimensions (what a production system decides)

| Dimension | This project | Production choices |
|---|---|---|
| Key scope | Global across all shoppers, bound to the first shopper | Per customer or per tenant namespace |
| Key lifetime | Kept as long as the reservation row | A retention window (for example 24 hours) then purge |
| Request fingerprint | None: the same key with a different cart replays the old reservation | Store a hash of the request and answer 422 when it differs |
| Stored response | The reservation row is re-read and re-serialised | Store the exact response body and status for replay |
| In-flight duplicates | Resolved by the unique constraint and rollback | Return 409 or wait while the first is processing |
| Failures | Not memoised | Sometimes memoised for deterministic failures |
| Client key generation | Client supplied, validated by pattern | UUIDv4 or a derived value (order id) |

Misconceptions: "idempotency means exactly-once processing" (it makes the EFFECT happen at most once and retries safe; delivery
is still at-least-once); "the unique constraint alone suffices" (without the rollback of the decrement, a losing duplicate
would keep the stock it took); "PUT is idempotent so I need no key" (true for the cart upsert, which is naturally idempotent, but
a reservation is a `POST` with a side effect); "an idempotency key replaces authentication" (it does not; it is bound to the
shopper only as a safety net).

When to use: any non-idempotent operation that a client may retry (payments, orders, reservations). When not to: naturally
idempotent operations (a guarded `UPDATE` to a target state, a cart upsert), where a key adds state for no benefit.

## 6. Lost update, read-modify-write and the three ways to protect a counter

Project status: DEMONSTRATED for the lost update (the flawed baseline, `UnsafeCheckoutTest`, S02-03) and for the atomic
conditional update. NOT DEMONSTRATED for optimistic locking with a version column, pessimistic `SELECT ... FOR UPDATE`,
SERIALIZABLE retries, advisory locks and `SKIP LOCKED`.

### 6.1 The lost update

A read-modify-write cycle reads a value, computes a new one in the application and writes it back. If two cycles interleave,
one write overwrites the other. `UnsafeCheckoutStrategy` does exactly that, in auto-commit, with one statement per step:

| Step | Buyer A | Buyer B | `available` in the database |
|---|---|---|---|
| 1 | `SELECT available` returns 3 | `SELECT available` returns 3 | 3 |
| 2 | (optional gap, `phonerush.lab.unsafe-gap-ms`, an amplifier only) | (gap) | 3 |
| 3 | `UPDATE SET available = 2` (absolute) | `UPDATE SET available = 2` (absolute) | 2 |
| 4 | inserts a reservation | inserts a reservation | 2 |

Two phones were reserved but only one unit was subtracted: `available + reserved + confirmed = 2 + 2 = 4`, not 3 (INV-STOCK
broken); with ten buyers and stock 3 more than three reservations typically exist (INV-NOOVERSELL broken). No constraint fires:
`2` satisfies `0 <= available <= total`. Wrapping steps 1 to 3 in a READ COMMITTED transaction does not help: the `SELECT`
takes no lock, so both transactions still read 3. The race exists without the gap; the gap only makes it reliably visible
(known defect 25: the baseline race is probabilistic, so the scenario reports whether it was observed and never fails on its
absence). A second flaw: a duplicate key fails at the `INSERT` AFTER the stock was already written, and nothing rolls it back.

The root cause is writing an ABSOLUTE value derived from a stale read. The fix is to write a RELATIVE change that the database
applies to the current value, or to make the read lock the row.

### 6.2 Three strategies

| | Atomic conditional update (this project) | Pessimistic: `SELECT ... FOR UPDATE` then `UPDATE` | Optimistic: version column and compare-and-set |
|---|---|---|---|
| Idea | One statement checks and changes under the row lock | Lock the row on read, decide in the application, write, commit | Read value and version, write `WHERE version = :v`, retry when 0 rows |
| SQL sketch (NOT IMPLEMENTED for the last two) | `UPDATE inventory SET available = available - :q WHERE sku = :s AND available >= :q` | `SELECT available FROM inventory WHERE sku = :s FOR UPDATE` then `UPDATE inventory SET available = :new WHERE sku = :s` | `UPDATE inventory SET available = :new, version = version + 1 WHERE sku = :s AND version = :v` |
| Round trips | 1 | 2 or more, lock held across them | 2 per attempt, repeated on conflict |
| Lock hold | Until the transaction ends (a few statements) | Until the transaction ends, including the application's think time between the statements | None while thinking; a short lock only inside the final `UPDATE` |
| Behaviour under heavy contention (10 buyers, 1 row) | Waiters queue on the row lock; no retries; throughput bound `1 / hold` | The same queue, with longer holds | Conflicts are frequent: about N-1 of N attempts fail per round and must retry; wasted work, possible retry storm |
| Failure to handle | None for the decision itself | Deadlocks if several rows are locked in different orders | A retry loop with a limit and backoff |
| Works for | "Subtract if enough", any single-statement guard | Decisions that need data read first, several statements | Low contention, long think time (a user editing a form), no row lock across user time |
| ORM fit | Native SQL or a `@Modifying` query | `LockModeType.PESSIMISTIC_WRITE` | `@Version` (JPA) |

When contention is high and the decision is simple (a counter), the atomic statement wins: no retries, no extra round trips,
no lock held across application code. When the decision needs several reads (price rules, per-customer limits), `FOR UPDATE`
or SERIALIZABLE with retries is the honest tool. Optimistic locking shines when conflicts are rare and the "transaction" spans
user think time, where holding a database lock would be unacceptable: it is the wrong choice for a ten-buyers-one-row flash sale.

Other tools, also NOT demonstrated: `FOR UPDATE SKIP LOCKED` (work queues: each worker takes different rows without waiting),
advisory locks (`pg_advisory_xact_lock`, application-defined mutexes), SERIALIZABLE isolation (the database detects the
dependency and aborts one side; the application retries), and a single-writer queue (serialise in the application; capacity
bound moves to the queue). Week 03 compares isolation levels, optimistic and pessimistic locking with real tests.

Misconceptions: "optimistic locking is faster" (only when conflicts are rare); "pessimistic locking is always slow" (a lock held
for 3 ms is cheap, held across a user's think time it is a bug); "the application can check availability first to be safe"
(that is the unsafe baseline); "use SERIALIZABLE and forget about it" (you must retry 40001 and the abort rate under contention is
high).

## 7. JDBC and connection pooling (HikariCP)

Project status: PARTLY. Pool exhaustion, `db_busy`, gauges and the pool-size sweep are demonstrated; leak detection, `maxLifetime`
rotation, keep-alive and validation are NOT DEMONSTRATED. Library versions (HikariCP 7, driver) are UNVERIFIED (known defect 29).

### 7.1 JDBC in one page

JDBC is the standard Java API for relational databases: a `DataSource` yields a `Connection`; a connection creates
`Statement`/`PreparedStatement` objects; statements return `ResultSet`s or update counts. A connection is a stateful session:
it carries the transaction (auto-commit on or off), the current schema (`currentSchema=phonerush` in the URL, a PostgreSQL
`search_path`), prepared statements and session settings such as `SET LOCAL statement_timeout`. A PostgreSQL connection is an
operating-system process on the server (process-per-connection), costing memory (several MiB each, ESTIMATE) and a slot of
`max_connections` (100 in `compose.yaml`).

Spring's `JdbcClient` (a fluent facade over `JdbcTemplate`, used by every repository with named parameters) borrows a
connection for each call, or uses the one bound to the thread by a transaction, applies the query timeout, maps rows and
translates `SQLException`s into Spring's `DataAccessException` hierarchy by SQLSTATE (23505 becomes `DuplicateKeyException`,
a timeout `QueryTimeoutException`, a lock failure `PessimisticLockingFailureException`). Not every SQLSTATE is mapped, notably
57014 (query_canceled) may arrive as a generic exception, so the handler also inspects the cause chain (known defect 7).
`JdbcClient.param("name", <int>)` once bound to a positional overload and mixed parameter styles; every int is now boxed with
`Integer.valueOf` (known defect 1).

pgjdbc facts worth knowing (all UNVERIFIED for the managed version): a prepared statement is switched to a server-side prepared
statement after `prepareThreshold` (5) executions; `socketTimeout` defaults to 0 (infinite), so a network read never times out
on its own: the query timeout, implemented by a client-side timer that sends a CANCEL to the server (section 13), is the only
protection against a slow statement, and a database that is frozen and cannot accept the cancel connection would still hang the
thread. This project sets no `socketTimeout`; a production system should (as a backstop above all other timeouts).

### 7.2 Why a pool

Opening a connection means a TCP handshake, authentication (SCRAM here), a server process start and session setup: milliseconds
to tens of milliseconds, far more than a 3 ms transaction. A pool keeps connections open and lends them. More importantly a
pool is a CONCURRENCY LIMIT: at most `maximumPoolSize` statements run at once from this application. That limit protects the
database (section 8) and makes waiting visible and bounded.

### 7.3 HikariCP internals

- **Structure.** The core is a `ConcurrentBag`: a per-thread cache of the connections a thread used last, a shared list, and a
  hand-off queue (`SynchronousQueue`) through which a returned connection goes directly to a waiting thread. `getConnection()`
  first tries the thread's cache, then scans the shared list claiming an idle connection with a compare-and-set on its state
  (`NOT_IN_USE` to `IN_USE`), and otherwise waits on the hand-off queue up to `connectionTimeout`. Connection creation runs on a
  separate thread so a slow database login never blocks the borrower's fast path. A background housekeeper (every 30 seconds)
  retires connections for age and idleness and tops the pool up.
- **Borrow-time validation.** A connection that was used in the last 500 ms is trusted; an older one is checked with
  `Connection.isValid` (bounded by `validationTimeout`, 5 s) before it is lent (UNVERIFIED for the version).
- **Connection proxy.** The caller gets a proxy; `close()` returns it to the pool and resets autocommit, read-only, isolation and
  schema state. This is why a forgotten `close` leaks a connection (the bag still counts it as in use).
- **Fixed-size pool.** With `minimum-idle` equal to `maximum-pool-size` (10 and 10 here) the pool never shrinks or grows, which
  is HikariCP's recommended setting for steady throughput and quick response to spikes. When `minimum-idle` exceeds the maximum
  (the `--pool 2` case, known defect 28) HikariCP caps it at the maximum (UNVERIFIED), and `start.sh --pool` sets both.

| Property (here) | Meaning | Default in HikariCP | Effect and trade-off |
|---|---|---|---|
| `maximumPoolSize` (10) | Maximum connections, idle plus in use | 10 | The concurrency limit and, by Little's Law, the throughput ceiling `N / W` |
| `minimumIdle` (10) | Idle connections kept | same as maximum | Fixed-size pool; if lower, idle connections beyond it are retired after `idleTimeout` |
| `connectionTimeout` (1000 ms) | How long a borrower waits for a connection; then `SQLTransientConnectionException` | 30,000 ms (minimum 250) | Bounds the wait: 1 s turns exhaustion into a fast 503 `db_busy`; the 30 s default would hold request threads for half a minute |
| `initializationFailTimeout` (10,000 ms) | How long to try to start the pool; then fail startup | 1 (fail fast on the first attempt) | 10 s lets the application ride out a database that is still starting |
| `idleTimeout` | Retire idle connections beyond `minimumIdle` | 600,000 ms | Irrelevant for a fixed-size pool |
| `maxLifetime` (not set) | Retire a connection after this age (with a few percent random variance), even when idle | 1,800,000 ms | Must be shorter than any server, proxy or firewall limit that kills idle or old connections; avoids a synchronised mass reconnect |
| `keepaliveTime` (not set) | Periodic validation of idle connections | disabled in older releases, newer ones enable a periodic check (UNVERIFIED which) | Keeps idle connections alive through NAT or proxies |
| `validationTimeout` (not set) | Limit of one validation | 5,000 ms | Bounded by `connectionTimeout` |
| `leakDetectionThreshold` (not set) | Log the borrower's stack trace when a connection stays out longer | 0 (off); minimum 2,000 ms | Finds forgotten `close`; a long legitimate hold looks like a leak (the lab's `/lab/hold` would trigger it) |
| `poolName` (`phonerush`) | Name in logs and metrics | generated | Observability |
| `autoCommit` | State of connections lent out | true | Spring sets it false inside a transaction |

Pool metrics: active, idle, pending (threads awaiting a connection) and total, from the pool's MXBean; `/admin/stats` prints
them and actuator publishes `hikaricp.*` meters (names UNVERIFIED, check C-05). Pending above 0 is the signature of
saturation: demand exceeds the pool.

### 7.4 Sizing heuristics (starting points, not laws)

- Size from the DATABASE, not from the callers: more connections than the database can run in parallel only add queueing
  inside PostgreSQL plus context switching and lock contention (section 8.4).
- A widely quoted starting point from the PostgreSQL community is `connections = (cores x 2) + effective spindle count`
  (a heuristic, ESTIMATE): with the 4 CPUs Docker Desktop is told to use, that is about 8 to 9, close to this lab's 10.
- Then measure: raise the pool while throughput rises and latency stays flat; stop when latency climbs. S02-06 uses pools 2, 5
  and 10 to make the effect visible, with the ILLUSTRATIVE ceilings `pool / hold`.
- Budget across all clients: total `maximumPoolSize` of every replica and worker plus administrative headroom must stay
  below `max_connections` (formula in [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) section 4.1).
- A pooler in front of the database (PgBouncer) multiplexes many client connections over few server connections; it changes
  prepared-statement and session-state semantics (NOT DEMONSTRATED; Weeks 13 and 15).

Misconceptions: "a bigger pool is faster" (only until the database saturates, then latency grows); "the pool size equals the
number of users" (it is the number of simultaneous statements); "timeouts in the pool can be generous" (a long
`connectionTimeout` converts overload into a queue of blocked threads); "virtual threads need a bigger pool" (section 9).

## 8. Little's Law and pool sizing

Project status: DEMONSTRATED as arithmetic (`LittleLaw`, scenario S02-06) and as observation (S02-05, S02-08); every figure is
ILLUSTRATIVE.

### 8.1 The law

For a stable system in steady state, `L = lambda x W`: the average number of items inside the system (L) equals the average arrival
rate (lambda, equal to the completion rate) times the average time each item spends in the system (W). It needs no distribution
assumption and applies to any boundary you draw: a whole service, a queue, or just the connections that are checked out.

### 8.2 Applied to a connection pool

Draw the boundary around the checked-out connections. The number of them in use is at most the pool size `N`; the time each is
held is the hold time `W` (the transaction duration, including time inside PostgreSQL). Therefore the completion rate cannot
exceed

```text
lambda_max = N / W
```

before overhead. The specification's worked example (ILLUSTRATIVE, not measured): a pool of 5 connections each held 200 ms
sustains at most `5 / 0.2 s = 25` transactions per second. `LittleLaw --pool 5 --hold-ms 200` prints `ideal_max_tps=25.00`.

| Pool N | Hold 10 ms | Hold 50 ms | Hold 200 ms |
|---|---|---|---|
| 2 | 200 | 40 | 10 |
| 5 | 500 | 100 | 25 |
| 10 | 1,000 | 200 | 50 |

(transactions per second, upper bounds, ILLUSTRATIVE). S02-06 expects ceilings 10, 25 and 50 for pools 2, 5 and 10 at 200 ms.

### 8.3 Several limits in series: the smallest wins

A request passes through layers, each with its own concurrency limit and its own `lambda_max`: Tomcat threads (200), the
admission lane (4 permits), the Hikari pool (10), PostgreSQL's CPU, and the row lock of the hot row. Capacity is the MINIMUM.
Examples with the lab's settings (ILLUSTRATIVE): a `/lab/hold?ms=200` workload through the default read lane is limited by the
lane to `4 / 0.2 = 20` per second although the pool of 10 would allow 50, which is why S02-06 starts with `--unbounded` (otherwise
pools of 5 and 10 could never be used: a lesson in layered limits); a pool of 2 gives `2 / 0.2 = 10` per second whatever the lane
or the thread model. Reserve transactions hold the connection and the row lock for the same few milliseconds (ASSUMPTION 3 ms):
the pool bound `10 / 0.003` is about 3,333 per second but the row lock serialises them to about `1 / 0.003 = 333` per second per
SKU, so the HOT ROW, not the pool, is the limit for a single-SKU flash sale (ILLUSTRATIVE).

### 8.4 Why a bigger pool or more threads can make saturation worse

Rearrange: `W = L / lambda`. When a resource is saturated, `lambda` is fixed by the resource (the database cannot complete more
than it can). Adding concurrency (a bigger pool, more threads, virtual threads) only raises `L`, so `W` rises by the same factor:
latency, not throughput, grows. Worse, `W` is not constant: more concurrent statements mean more context switching, more CPU
cache pressure, more lock contention and longer lock holds, which feed back into `W` and can lower `lambda` itself.
ILLUSTRATIVE: a database that can finish 8,000 short transactions per second (ASSUMPTION) finishes the same 8,000 whether 20
or 100 connections are active, but each transaction spends 2.5 ms in the system with 20 and 12.5 ms with 100 (CAPACITY_MODEL
section 4.3).

### 8.5 Burst arithmetic and utilisation

If 10,000 requests arrive at once to a pool of 10 with a 50 ms hold, the bound is `10 / 0.05 = 200` per second and the last request
waits about `10,000 / 200 = 50` s (ILLUSTRATIVE). With a 1 s `connectionTimeout` nearly all of them fail rather than wait, which
is the point of bounding. `LittleLaw --pool N --hold-ms M --concurrency C` prints the same wave arithmetic: C requests in waves
of N, average wait, worst wait, last completion. Utilisation `rho = lambda x W / N` near 1 means queues form and tail latency
grows steeply even though the average still looks fine; plan to run well below 1.

### 8.6 Where Little's Law stops helping

It describes long-run averages of a stable system. During overload no steady state exists, `W` includes queueing it itself
causes, retries add arrivals when capacity is lowest, timeouts remove items without completion, and averages hide tails
(CAPACITY_MODEL section 3.5). The closed model (N users, think time Z) gives `lambda = N / (W + Z)`: offered load falls when
the server slows, so a closed test can hide overload ("coordinated omission", [11 Performance](11-PERFORMANCE.md)); the open
model schedules arrivals regardless.

Misconceptions: "Little's Law predicts latency under overload" (it does not); "it only applies to queues" (any boundary);
"if average hold is 5 ms the pool can serve 200 per connection per second at p99" (the tail of the hold time sets the tail of
waiting).

## 9. Platform threads versus virtual threads on Java 21

Project status: PARTLY. The switch `--vthreads` and the comparison under pool size 2 (S02-05) and pinning (S02-09) are
scenarios; whether Spring Boot 4 wires everything as described below is UNVERIFIED (check C-06).

### 9.1 Platform threads

A platform thread is a thin wrapper over an operating-system thread: about 1 MiB of reserved stack address space (committed
lazily; ESTIMATE), scheduled by the OS, expensive to create, so servers keep a pool. Tomcat's classic model is a thread per
request with up to `server.tomcat.threads.max` (200 here) threads; a thread blocked on a database call is idle but still
occupies one of the 200. Capacity is bounded by the thread count AND by what the threads wait for.

### 9.2 Virtual threads

A virtual thread (final in Java 21) is a `Thread` scheduled by the JVM, not the OS. When it runs it is MOUNTED on a carrier (a
platform thread from a dedicated ForkJoinPool whose size defaults to the number of CPUs, with a maximum of 256; flags
`-Djdk.virtualThreadScheduler.parallelism` and `-Djdk.virtualThreadScheduler.maxPoolSize`, wired by `start.sh --carriers N`,
check C-11). When it performs a blocking operation that the JDK knows how to suspend (`java.util.concurrent` locks, `Semaphore`,
`Thread.sleep`, socket I/O) it UNMOUNTS: its stack is copied to the heap as a continuation and the carrier runs another virtual
thread. Memory per waiting virtual thread is small (kilobytes), creation is cheap, and there is no need to pool them (pooling
them defeats the purpose; limit concurrency with a `Semaphore` instead). `spring.threads.virtual.enabled=true` asks Boot to run
Tomcat's request handling, the application task executor and the scheduler on virtual threads (UNVERIFIED for Boot 4, and
whether the `@Scheduled` expiry worker then also runs virtually is not asserted anywhere).

### 9.3 Why virtual threads do not add database capacity

Little's Law again. Virtual threads remove the limit on the number of in-flight REQUESTS the application can hold cheaply; they
do not change how many statements the database can run, nor how many connections exist. With a pool of N and hold time W the
database-bound capacity is still `N / W`. Ten thousand virtual threads blocked on `getConnection()` simply wait in a queue of
10,000 where platform threads would have waited in a queue of at most 200 (the others sitting in Tomcat's accept queue). The
wait for the last of them is the same `L / lambda`, and without a bound it can exceed every client timeout. In scenario S02-05
(pool 2, `/lab/hold?ms=200`, 50 users) the successful holds per second are predicted to be at most `2 / 0.2 = 10` under both
thread models; virtual threads change what the waiting costs in memory, and what the server must reject, not what the database
completes. Therefore the rule that makes virtual threads safe is the same as before: bound concurrency in front of the scarce
resource (admission lanes, a pool, `Semaphore`) and shed the rest.

What virtual threads DO improve: the number of simultaneously waiting requests (memory), simpler blocking code instead of
callbacks, and throughput of services that wait on many slow remote calls with no fixed small bottleneck. What they do not:
CPU-bound work (a carrier is a CPU), a saturated database, a slow downstream.

### 9.4 Pinning on Java 21

A virtual thread is PINNED when it cannot unmount: while it holds a monitor (inside a `synchronized` block or method) or while a
native frame is on its stack. If it blocks while pinned it blocks its carrier. With few carriers a handful of pinned waiters
stalls every other virtual thread, and the symptom is latency with idle CPU. `LabController#pin` sleeps inside `synchronized`;
`#nopin` sleeps while holding a `ReentrantLock` (which a virtual thread can release the carrier for). With 2 carriers and 20
requests of 300 ms, the `nopin` variant is predicted to finish in about 0.3 to 0.6 s and the `pin` variant in about
`20 x 0.3 / 2 = 3` s (ILLUSTRATIVE, S02-09). Detection: `-Djdk.tracePinnedThreads=short` prints a line when a virtual thread
blocks while pinned, JFR records `jdk.VirtualThreadPinned` (default threshold 20 ms), and a JSON thread dump
(`jcmd PID Thread.dump_to_file -format=json`) lists virtual threads that `Thread.print` omits.

Which libraries pin is an empirical question: older JDBC drivers and pools used `synchronized` around I/O; newer releases replace
it with locks (UNVERIFIED for the versions here: check with `jfr.sh pinned` while running real queries under `--vthreads`).
Later JDK releases removed monitor pinning (JEP 491, JDK 24), which does not apply to this Java 21 project. Pinning on a long
`synchronized` is also a lock-contention problem for platform threads (Week 01 thread dumps).

### 9.5 Thread-per-request cost and the comparison

| Aspect | Platform threads (Tomcat 200) | Virtual threads |
|---|---|---|
| Max in-flight requests held | about 200 (plus accept queue 100, connections 2,000) | Millions of virtual threads possible; memory per waiter small |
| Cost while blocked on a pool | One of 200 threads idle (about 1 MiB stack each, ESTIMATE) | A few KiB on the heap |
| Database capacity | `pool / hold` | `pool / hold`, unchanged |
| Behaviour at overload without bounds | Thread exhaustion at 200, then the accept queue, then refused connections: an implicit, accidental bound | No implicit bound: the queue is as long as the load, so an EXPLICIT bound (lane, pool timeout) is mandatory |
| Blocking inside `synchronized` | A blocked thread, as always | Pins the carrier on Java 21 |
| `ThreadLocal` | Per thread, reused across requests (must be cleared) | Per virtual thread, so many more copies possible: keep values small, clear them |
| CPU-bound work | Limited by cores | Limited by cores (carriers) |
| Best for | CPU-bound or small, fixed concurrency | Many concurrent blocking I/O waits behind an explicit limit |

Misconceptions: "virtual threads make the service faster" (only if the bottleneck was thread count); "virtual threads need no
limits" (the opposite); "`synchronized` is fine with virtual threads" (not around blocking calls on Java 21); "I should pool
virtual threads" (never).

## 10. Bounded queues, admission control, bulkheads, backpressure and load shedding

Project status: DEMONSTRATED (`AdmissionGate`, `Admission`, `AdmissionGateTest` 10 tests, `ReadLaneSheddingTest`, S02-07, S02-08).

### 10.1 Why bound a queue

Every queue is a latency amplifier: a request that waits behind `Q` others waits about `Q / lambda` (Little's Law), so an
unbounded queue under overload gives unbounded waits, memory growth, and work done for clients that have already given up.
A bounded queue turns the excess into immediate, explicit rejections the client can act on (retry later, back off), which keeps
the latency of the admitted requests bounded. Hidden queues exist everywhere: Tomcat's `accept-count` (100) and
`max-connections` (2,000), the kernel's listen backlog, Hikari's wait for a connection, a database lock queue. A sound design
knows each and bounds the one it controls.

### 10.2 The `AdmissionGate`

One gate per class of work (a lane): a fair counting `Semaphore` with `maxConcurrent` permits, a waiting room limited by
`maxQueue`, and a maximum wait `maxWaitMs`. `execute(remainingDeadlineMs, work)`:

1. An already spent deadline is 504 `deadline_exceeded` and the work never runs.
2. In unbounded mode (lab only) everyone is admitted immediately.
3. Otherwise `tryAcquire()` takes a free permit at once. If none is free the request increments `waiting` atomically and is
   shed with 503 `admission_rejected` (`Retry-After: 1`) if the new value exceeds `maxQueue` (queue full); otherwise it waits at
   most `min(maxWaitMs, remaining deadline)` for a permit and is shed (wait timeout) if it gets none.
4. The permit is released in a `finally` after the work, whatever happens.

Properties and subtleties: the semaphore is created fair, so threads blocked in the timed `tryAcquire` are served roughly in
arrival order, but the untimed `tryAcquire()` BARGES (it takes a free permit even when others wait), so no strict FIFO is
promised to clients (the Javadoc says the same; the specification forbids promising FIFO from locking). The gate holds no
database connection: it limits how many requests may TRY to use one. Queued requests occupy a Tomcat thread while they wait. The
counters (`admitted`, `rejectedQueueFull`, `rejectedWaitTimeout`, `peakWaiting`) are `LongAdder`/`AtomicInteger`, so a stats
snapshot is approximate, not atomic.

Sizing sketch (ASSUMPTIONS): a lane of 4 permits and a typical hold of 5 ms handles up to about `4 / 0.005 = 800` requests per
second; a queue of 8 and a wait of 500 ms means a burst of 12 concurrent requests is absorbed and the 13th is shed in
microseconds. Tune from measurement: a queue deeper than the number of requests that can finish within the maximum wait only
adds waiting that will end in rejection anyway (`maxQueue <= maxWaitMs x lambda_service`).

### 10.3 Bulkheads

A bulkhead isolates failure domains so a flood in one cannot sink the others, as watertight compartments do in a ship. Here the
`checkout` lane and the `read` lane are separate semaphores: saturating reads (S02-07) cannot consume a checkout permit
(INV-LANE-ISOLATION, `ReadLaneSheddingTest#theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated`). The isolation is
partial and the documentation must say so: both lanes feed the same connection pool, so a read flood that exhausts the pool can
still make a checkout fail with `db_busy` (never with `admission_rejected`: S02-08). A stronger bulkhead would give checkout its
own pool (the permits alone cannot protect a shared pool). Thread-pool bulkheads (a pool per dependency) isolate harder but cost
threads; semaphore bulkheads cost almost nothing, which suits virtual threads.

### 10.4 Backpressure, load shedding, rate limiting

| Mechanism | What it does | In this project |
|---|---|---|
| Backpressure | Slowness is signalled upstream so producers slow down instead of piling up work | The bounded lane plus `503` and `Retry-After: 1` tell the client to back off; TCP backlog and Tomcat limits are the implicit layer; reactive demand signalling is not used |
| Load shedding | Drop work deliberately and early, cheaply, preferring the important kind | Reads are shed before checkout; shedding costs microseconds, no database call |
| Rate limiting | Cap the rate per client or per key (token bucket, leaky bucket) | Not implemented; known defect 17 (no limit on admin token guesses) |
| Concurrency limiting | Cap in-flight work (what the lanes do) | Fixed limits; adaptive limits (AIMD style) NOT DEMONSTRATED |
| Circuit breaker, retry with jitter | Stop calling a failing dependency; spread retries | Not here: Week 12 |
| Queueing with a ticket (waiting room) | Accept the work, answer later, with an explicit fairness rule | Not here: Week 15 |

Retry hygiene: a rejection is useful only if clients back off. Unbounded immediate retries after a 503 multiply the arrival rate
exactly when capacity is lowest (retry amplification, CAPACITY_MODEL section 3.5); `Retry-After` is a hint, jitter and a cap on
retries make it a policy.

Misconceptions: "queues absorb bursts, so a bigger queue is safer" (only if it drains within the clients' patience); "503 means
the server is broken" (here it is a designed, healthy answer); "fair semaphore means FIFO" (see the barging note); "separate
lanes make checkout independent of reads" (not while they share the pool).

When to use bounded admission: always in front of a scarce downstream; when not: where the work is free (a static page) and a
bound would only reject.

## 11. Context propagation: `ThreadLocal`, explicit hand-off and scoped values

Project status: DEMONSTRATED for `ThreadLocal` and explicit `wrap` (`RequestContext`, S02-10, `RequestContextTest`); scoped values
are NOT DEMONSTRATED.

`RequestContext` carries a request id and an absolute deadline in a `ThreadLocal` set by `RequestContextFilter` and cleared in
a `finally`. A `ThreadLocal` is per thread: it follows the request while the whole request runs on one thread (platform or
virtual; each virtual thread has its own copy). It does NOT follow work handed to another thread: a task submitted to an executor
runs on a different thread whose `ThreadLocal` is empty, so `currentRequestId()` returns `"none"` (the lost request id of S02-10,
and the reason log lines of async work cannot be correlated). The fix used here is explicit: `RequestContext.wrap(Runnable)` and
`wrapSupplier(Supplier)` capture the context on the calling thread and re-bind it on whichever thread runs the task, restoring
the previous binding afterwards. The supplier flavour has its own name because a method reference such as
`RequestContext::currentRequestId` fits both functional interfaces and an overloaded `wrap` would be ambiguous.

Alternatives and trade-offs:

| Mechanism | Propagation | Cost and risks |
|---|---|---|
| `ThreadLocal` plus explicit wrap (this project) | Manual, per hand-off | Easy to forget (the bug the scenario shows); must clear on pooled threads; each virtual thread holds its own copy |
| `InheritableThreadLocal` | Copied to threads created BY the thread, at creation | Does not help pooled executors whose threads were created earlier; copies cost memory per virtual thread |
| Scoped values (`ScopedValue`, JEP 446) | Immutable binding visible to the code run inside `ScopedValue.where(...).run(...)` and to child threads in structured concurrency | A PREVIEW API in Java 21 (needs `--enable-preview`, not used here); finalised in a later release (not applicable on 21) |
| Framework context propagation (Micrometer context-propagation, MDC with decorators) | Automatic wrappers for executors | An extra library; later weeks |
| Passing the context as a parameter | Always correct | Noisy signatures |

Deadline propagation uses the same mechanism: the remaining time is computed from an absolute `System.nanoTime()` deadline
(monotonic, immune to wall-clock changes), so any thread that has the context can compute what is left.

Misconceptions: "`ThreadLocal` works with virtual threads, so nothing changes" (it works, but memory scales with the number of
virtual threads and hand-offs still lose it); "the request id is global" (it exists per thread only).

## 12. The timeout stack: which limit fires first

Project status: DEMONSTRATED in parts (`PoolExhaustionTest`, `DeadlineCancellationTest`, `AdmissionGateTest`).

Every layer has its own bound; the SMALLEST relevant one fires, and the design rule is that inner timeouts are shorter than outer
ones so each layer fails first and cleanly.

| Layer | Setting (here) | Fires when | Result |
|---|---|---|---|
| Client | The caller's own timeout, `curl --max-time` | Client gives up | Client sees a timeout; the server work continues (section 13) |
| Request deadline | `X-Deadline-Ms` (1..30000), absolute `nanoTime` deadline | Checked by `requireTime` between steps; caps the admission wait | 504 `deadline_exceeded` |
| Admission lane | `maxWaitMs` 500, `maxQueue` 8 | No permit in time, or queue full | 503 `admission_rejected`, `Retry-After: 1` |
| Hikari acquisition | `connection-timeout` 1000 ms | No free connection | 503 `db_busy`, `Retry-After: 1` |
| JDBC statement | `spring.jdbc.template.query-timeout` 2 s (outside a transaction) | Statement runs too long | pgjdbc sends a cancel; SQLSTATE 57014; 504 |
| Transaction | `TransactionTemplate` 5 s (product read hold 10 s) | Remaining transaction time is the statement timeout inside it | 504 |
| PostgreSQL server | `statement_timeout`, `lock_timeout`, `idle_in_transaction_session_timeout` (not set; `SET LOCAL statement_timeout` in `/lab/slow`) | Server-side limit | 57014, 55P03, session terminated |
| Tomcat | `connection-timeout` 10 s, `accept-count` 100, `max-connections` 2000 | Slow client, backlog full | Dropped or refused connection |
| Socket | pgjdbc `socketTimeout` (0, not set) | Network read stalls | Never fires by default: the gap noted in section 7.1 |

An outer timeout that is SHORTER than the work behind it creates orphaned work (the client has gone, the server continues);
an outer timeout LONGER than inner ones is harmless. A timeout is also an ambiguous outcome: the operation may have
committed (section 13.3).

## 13. Deadlines, cancellation, and what a client disconnect does not cancel

Project status: DEMONSTRATED (`DeadlineCancellationTest` 5 tests, S02-10, `/lab/slow`); the non-lab statement-timeout mapping is a
pending test (known defect 30).

### 13.1 Timeout versus deadline

A TIMEOUT is a duration for one step ("wait at most 500 ms"). A DEADLINE is an absolute point in time for the whole request;
each step gets whatever remains. Deadlines compose across layers and services (a request that has 300 ms left must not start
a 2 s statement); timeouts do not, so a chain of three 1 s timeouts can take 3 s. `RequestContext` stores the deadline and
the admission gate uses `min(maxWaitMs, remaining)`; the controllers and services call `requireTime()` between steps. That is
COOPERATIVE cancellation: nothing interrupts a running statement unless a database-level limit exists.

### 13.2 Real cancellation in PostgreSQL

Java cannot stop a statement that the server is executing by interrupting the thread: the thread is blocked reading a socket. A
statement is cancelled in PostgreSQL by a CANCEL REQUEST: the client opens a NEW connection to the server and sends the target
backend's process id and a secret key; the postmaster signals that backend, which aborts the running statement and reports
SQLSTATE 57014 (`query_canceled`: "canceling statement due to statement timeout" or "due to user request"). pgjdbc implements
`Statement.setQueryTimeout` with a client-side timer that sends such a request; the server-side alternative is
`statement_timeout`. `/lab/slow` runs `SET LOCAL statement_timeout = N` inside a transaction, so PostgreSQL cancels
`pg_sleep(3)` after the deadline and the connection returns clean to the pool: the demonstration that a deadline that REACHES the
database frees the connection (AC-11). The handler maps `QueryTimeoutException`, `TransactionTimedOutException` and a 57014 found
by walking the cause chain (Spring does not translate every code, known defect 7) to 504 `deadline_exceeded`; lock failures
(`PessimisticLockingFailureException`, SQLSTATE 40P01 or 55P03) become 503 `db_busy`: the work did not happen, a retry is safe.

### 13.3 A client disconnect cancels nothing

When a client closes its connection (curl `--max-time 1`), the HTTP layer does not interrupt the servlet thread: Tomcat's blocking
model learns of the disconnect only when the application writes the response (an I/O error such as a client-abort exception).
The request thread is still inside `pg_sleep` or the query; PostgreSQL does not notice the client is gone either, unless the
backend happens to try to send something (PostgreSQL 14 added `client_connection_check_interval`, default off, which makes the
server poll the socket during a query; not set here, UNVERIFIED). So the statement, the connection and the thread stay busy until
the statement ends, and the result is discarded. Consequences: abandoned requests keep consuming capacity and a retrying client
doubles the load; therefore server-side deadlines and statement timeouts, not client patience, must bound work. S02-10 shows it
with a soft timing check: the `pg_sleep` session is still visible in `pg_stat_activity` after the client left.

Unknown outcome. After a timeout the client does not know whether the operation committed (the commit may have happened just
before the response was lost). Retrying a non-idempotent operation then risks doing it twice; the idempotency key (section 5)
is what makes the retry safe: a `201` lost on the wire becomes a `200 replayed:true` on retry.

Not demonstrated: `lock_timeout`, `idle_in_transaction_session_timeout`, `client_connection_check_interval`, request hedging,
`Thread.interrupt`-based cancellation of in-JVM work, structured concurrency.

## 14. Java memory model basics relevant to the project

Project status: DEMONSTRATED in `AdmissionGate`, `ExpiryService`, `Admission` and `RequestContext`; Week 01
([04 Concepts of Week 01](../../week-01/docs/04-CONCEPTS.md) section 12) introduces the model.

### 14.1 Three guarantees

Concurrent Java code needs three things from the memory model: atomicity (an action is indivisible), visibility (a write by one
thread becomes visible to another) and ordering (the compiler, the JIT and the CPU may reorder independent operations; without
synchronisation another thread can observe them out of program order). The model defines a HAPPENS-BEFORE relation: if action A
happens-before action B, then A's effects are visible to B and ordered before it. Without a happens-before edge between a write
and a read of a shared variable there is a data race and the read may see a stale or reordered value.

### 14.2 Happens-before sources used here

| Source | Edge | Used by |
|---|---|---|
| `volatile` write then read of the same variable | Write happens-before the later read | `ExpiryService#lastRunAt` (an immutable `Instant`, safely published by one volatile write) |
| `Semaphore.release()` then a successful `acquire()` or `tryAcquire()` | Everything before the release is visible after the acquire | `AdmissionGate` (permits) |
| `AtomicInteger`, `AtomicLong`, `LongAdder` operations | Atomic read-modify-write with volatile semantics (`LongAdder.sum()` is not an atomic snapshot) | `waiting`, `inflight`, `peakWaiting`, counters |
| `synchronized` exit then entry on the same monitor; `Lock` unlock then lock | Mutual exclusion plus visibility | `LabController` striped monitors and `ReentrantLock`s |
| `final` fields | Visible fully initialised to any thread that obtains the object after its constructor (no reference leaked from the constructor) | `Admission`, `AdmissionGate`, the service classes (Spring publishes singletons safely) |
| `Thread.start()` / `join()`, executor submit, `CompletableFuture` completion | Actions before the hand-off are visible after it | `LabController#context`, the tests' latches |
| `ThreadLocal` | No sharing at all: each thread has its own value | `RequestContext` |

### 14.3 Why these primitives, not others

- **`Semaphore` for permits.** A counting semaphore is exactly "at most N holders" with a timed wait, a fairness option, and the
  happens-before edge between release and acquire built in. A hand-rolled counter plus `wait/notify` would repeat that
  machinery and its bugs. The permit is released in a `finally` so an exception cannot leak a permit and starve the lane
  (`AdmissionGateTest#thePermitIsReleasedWhenTheWorkThrows`).
- **`AtomicInteger waiting` for the waiting room.** The bound check must be atomic with the claim of a slot. The pattern
  `incrementAndGet()` then reject when the result exceeds `maxQueue` (and decrement in `finally`) is a single atomic step. The
  check-then-act alternative, `if (waiting.get() < maxQueue) { waiting.incrementAndGet(); ... }`, lets two threads both see
  `maxQueue - 1` and both enter: the queue exceeds its bound under contention. `accumulateAndGet(queued, Math::max)` keeps the
  peak monotone without a lock.
- **`LongAdder` for the counters.** Counters incremented by many threads and read rarely are cheaper in a `LongAdder` (cells
  per thread, summed on read) than in a single contended `AtomicLong`; the cost is that `sum()` is a moving total, which is fine
  for statistics (`/admin/stats` is approximate by design).
- **`volatile Instant lastRunAt` and `AtomicLong expiredTotal`.** One writer publishes an immutable value (the volatile write
  makes the `Instant` and everything it references visible); the total needs an atomic add because two sweepers may add at once.
- **No shared mutable domain state.** `Reservation`, `Product`, `CartLine` and `StockView` are records: immutable after
  construction, safe to pass between threads. The shared mutable state of the application is deliberately small: the gate
  counters, the expiry counters, the thread context. Everything contended lives in PostgreSQL, where MVCC and locks (not the Java
  memory model) provide isolation.

Striped monitors in `LabController`: `pin` uses `synchronized (monitors[i])` over 64 distinct objects so contention is low and
the JIT cannot elide the lock (a lock on a never-shared object may be removed by escape analysis), which would erase the pinning
the experiment needs.

Misconceptions: "`volatile` makes `x++` safe" (it does not: read and write are separate); "`synchronized` is only for mutual
exclusion" (it is also a visibility fence); "the database transaction makes my in-memory counter safe" (it does not; the JMM
and the database isolation are separate worlds); "reading a `LongAdder` gives a consistent total" (it gives an
approximation under concurrent updates).

## 15. Layered architecture

Project status: DEMONSTRATED (the package structure); the comparison with other styles belongs to Week 06.

The code is arranged in layers with one dependency direction: `api` (controllers, request context, error handling) calls
`service` (use cases, admission, transaction choice, strategies) which calls `repo` (SQL), which calls the `DataSource`. The
`domain` records are shared by all layers and depend on nothing. `config` wires beans and enforces start-up rules (unsafe and
unbounded modes refused without lab mode), `admin` and `lab` are separate entry points that reuse the same services.

| Layer | Owns | Must not |
|---|---|---|
| `api` | HTTP shape, validation of identifiers, status mapping | Contain business rules or SQL |
| `service` | The meaning of an operation: admission, deadline checks, which strategy, transaction boundaries (the `TransactionTemplate` lives in the strategy), replay semantics | Know about HTTP types |
| `repo` | One SQL statement per method, mapping, named parameters | Hold business decisions or open transactions |
| `domain` | Immutable records and enums | Depend on Spring or JDBC |
| `config` | Bean wiring, property validation | Contain request-time logic |

Design choices worth defending: the transaction boundary is in the service layer (the strategy), not in the repository, so one
business operation can span several repository calls atomically; `CheckoutStrategy` is an interface so the correct and the
flawed implementation can be compared under the same contract and database schema (a Strategy pattern used as a teaching device);
the error vocabulary is centralised in `ApiException` plus one handler; the repository SQL is explicit (ADR-007).

Limits of layering: it organises code but does not stop a controller from calling a repository, and it makes the database
shape leak upward (a schema change ripples through all layers). Hexagonal, clean and onion variants (Week 06) invert the dependency
so the domain does not depend on persistence. Misconceptions: "layers equal tiers" (they are a code structure, deployed in
one JVM); "each layer needs an interface" (not unless there are two implementations: here only the strategy has one).

## 16. What the project does not demonstrate

| Topic | Why not here | Where |
|---|---|---|
| REPEATABLE READ and SERIALIZABLE, serialization failures and retry loops | One decision is one statement; isolation levels are compared directly in Week 03 | Week 03 |
| Optimistic locking with a version column, `SELECT ... FOR UPDATE`, `SKIP LOCKED`, advisory locks | Explained in section 6, not coded; the atomic update is enough | Week 03 |
| Savepoints, two-phase commit, long transactions and vacuum, bloat, wraparound | Not exercised by ten rows | Week 03 and later |
| HikariCP `maxLifetime`, keep-alive, validation, leak detection, failover; PgBouncer | Local single database, short runs | Weeks 13, 15, 20 |
| `socketTimeout`, `lock_timeout`, `idle_in_transaction_session_timeout`, `client_connection_check_interval` | Not configured | Week 12 (timeouts), Week 20 |
| Adaptive concurrency limits, rate limiters, circuit breakers, retry with jitter, waiting rooms | Fixed lanes are enough to show the principle | Weeks 12, 15 |
| Scoped values and structured concurrency | Preview in Java 21 | Not applicable on Java 21 |
| Payload fingerprints, key retention, response caching for idempotency | Not needed for the lab | Weeks 05, 10 |
| Caches, read replicas, sharding, brokers, outbox | Out of scope (spec 7A.D items 4, 5, 6) | Weeks 08, 11, 13, 14 |
| Compensation, refunds, payment reconciliation | Later stages | Weeks 05, 10, 15 |
| Strict fairness (FIFO) among buyers | Not promised by locking | Week 15 |
| Production capacity | Laptop numbers only inform design | [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) |

## 17. Common misconceptions (collected)

| Misconception | Reality |
|---|---|
| "I check the stock, then decrement, in a transaction, so it is safe" | A plain `SELECT` takes no lock; both transactions read 3. Make the decrement conditional and atomic (section 2.3, 6) |
| "CHECK constraints protect against overselling" | They reject out-of-range rows only; an in-range absolute write (the lost update) passes (section 4.1) |
| "A unique key on the idempotency key is enough" | The losing duplicate must also undo its other writes: here its whole transaction rolls back (section 5.2) |
| "READ COMMITTED means my transaction sees one consistent snapshot" | Each statement sees its own snapshot (section 2.2); use one statement for consistent numbers (`view`) |
| "MVCC means no locks" | Writers lock rows and wait for each other; only readers are free (section 3) |
| "Virtual threads raise database throughput" | The capacity is `pool / hold` whatever the thread model (section 9.3) |
| "A bigger pool is faster" | Past the database's saturation point it only raises latency (section 8.4) |
| "Queues absorb overload" | Bounded queues bound latency; unbounded ones hide overload until clients time out (section 10.1) |
| "503 means broken" | Here it is the designed, healthy overload answer (section 10) |
| "A timeout cancels the work" | Only a database-level cancel stops a statement; a client disconnect cancels nothing (section 13) |
| "A timeout means the operation failed" | Its outcome is unknown; use idempotency keys (section 13.3) |
| "The request id is available everywhere" | A `ThreadLocal` stays on its thread; hand-offs must wrap (section 11) |
| "`synchronized` and virtual threads mix fine" | A blocking call inside `synchronized` pins the carrier on Java 21 (section 9.4) |
| "Separate lanes isolate checkout completely" | They share the connection pool (section 10.3) |
| "Little's Law predicts overload behaviour" | It describes stable averages only (section 8.6) |
| "Optimistic locking is the fast option" | Under ten-to-one contention it retries almost every attempt (section 6.2) |
| "The fair semaphore gives FIFO" | The untimed `tryAcquire()` barges; no FIFO promise (section 10.2) |
| "Layers are tiers" | A code structure, not a deployment unit (section 15) |

## 18. Comparison matrices

### 18.1 Concurrency control for a contended counter

| Approach | Correct under concurrency | Retries | Lock hold | Extra component | Best when |
|---|---|---|---|---|---|
| Plain read then write (unsafe baseline) | No (lost update) | n/a | none | none | never |
| Atomic conditional `UPDATE` (this project) | Yes | none | statement and rest of transaction | none | single-row guard such as stock |
| `SELECT FOR UPDATE` then `UPDATE` | Yes | none, deadlock risk with several rows | across the application's think time inside the transaction | none | decision needs data read first |
| Optimistic version column | Yes | frequent under contention | none while thinking | none | rare conflicts, user think time |
| SERIALIZABLE with retry | Yes | on 40001, can be frequent | managed by the database | retry loop | complex invariants, low contention |
| Advisory lock | Yes if all code uses it | none | as long as held | none | cross-row or cross-table mutex |
| Queue in front, single consumer | Yes | none | none (serial) | broker or queue | very hot key, ordering wanted |
| Redis counter or Lua script | Yes for the counter, separate from the database | none | none | Redis (durability caveats) | extreme rates, then reconcile (Week 13) |

### 18.2 Where limits live

| Layer | Limit here | Failure mode when exceeded | Cheap to reject? |
|---|---|---|---|
| Client / kernel backlog | Tomcat `accept-count` 100, `max-connections` 2000 | Connection refused or reset | Yes, before the application |
| Tomcat threads | 200 | Requests wait in the accept queue | Moderately |
| Admission lane | 4 permits, queue 8, wait 500 ms | 503 `admission_rejected` | Yes (microseconds) |
| Connection pool | 10, wait 1000 ms | 503 `db_busy` | Costs a blocked thread for up to 1 s |
| Statement | 2 s query, 5 s transaction | 504 `deadline_exceeded` | No: the work was done until then |
| Row lock | one SKU row | Waiters queue behind it | Not rejectable: part of the transaction |
| Database CPU | cores of the container VM | Latency grows | n/a |

### 18.3 Timeouts, deadlines, limits and what each protects

| Tool | Protects | Weakness |
|---|---|---|
| Timeout | One step from waiting for ever | Does not compose; may orphan work |
| Deadline | The whole request budget | Needs propagation; cooperative unless it reaches the database |
| Concurrency limit (lane) | The scarce resource from too many callers | Fixed numbers need tuning |
| Rate limit | A resource from one noisy caller | Needs identity; not implemented |
| Circuit breaker | A caller from a failing dependency | Needs state and tuning; Week 12 |
| Idempotency key | Correctness under retries | Needs storage; does not limit load |

## 19. When to use and when not to (summary matrix)

| Technique | Use when | Avoid when |
|---|---|---|
| Atomic conditional `UPDATE` | A guarded counter or state change decided by one row | The decision spans several rows or earlier reads |
| Unique constraint as the arbiter | Any rule that must hold under races | The rule depends on more than the indexed columns (use a trigger or SERIALIZABLE) |
| Partial unique index | Uniqueness among a subset of rows (live ones) | The predicate changes often in meaning, or the database lacks partial indexes |
| Idempotency key | A client may retry a non-idempotent write | The operation is already idempotent |
| Small fixed connection pool | The database is the bottleneck | You cannot size it from measurements |
| Bounded admission lanes | A scarce downstream with mixed traffic | The work is free, or a lane would add a hot semaphore for nothing |
| Virtual threads | Many blocking waits behind an explicit limit | CPU-bound work, code that blocks inside `synchronized` on Java 21 |
| Deadline propagation | Multi-step or multi-service requests | A single fast statement |
| `ThreadLocal` context | One thread per request | Frequent hand-offs between threads (prefer explicit passing or scoped values on a JDK that has them) |
| Injected `Clock` | Anything time-dependent that must be tested | A single clock authority is needed across replicas (use database time) |
| `schema.sql` with idempotent DDL | A tiny schema in a lab | A schema that evolves in production (use versioned migrations) |

## 20. Concept to project map

| Concept | Section | Where in the project |
|---|---|---|
| Row lock plus conditional update | 2.3 | `repo/InventoryRepository#tryDecrement`, `service/AtomicCheckoutStrategy` |
| Transaction scope | 2.4 | `AtomicCheckoutStrategy` (5 s), `ExpiryService` (5 s per reservation), `ConfirmService` (none) |
| MVCC visibility | 3 | `repo/InventoryRepository#view` (one snapshot), `db.sh locks` |
| Constraints | 4.1 | `db/schema.sql`, `SchemaConstraintsTest` |
| Partial indexes | 4.4 | `reservations_one_active_per_shopper`, `reservations_expiry` |
| Idempotency | 5 | `AtomicCheckoutStrategy#reserve`, `#replayOrConflict`, S02-02 |
| Lost update | 6.1 | `UnsafeCheckoutStrategy`, `UnsafeCheckoutTest`, S02-03 |
| Pool internals | 7.3 | `application.properties` (Hikari keys), `/admin/stats` pool block |
| Little's Law | 8 | `lab/LittleLaw`, S02-05, S02-06 |
| Virtual threads and pinning | 9 | `--vthreads`, `LabController#pin`, `#nopin`, S02-05, S02-09 |
| Admission and bulkheads | 10 | `admission/AdmissionGate`, `admission/Admission`, S02-07, S02-08 |
| Context propagation | 11 | `api/RequestContext`, `api/RequestContextFilter`, S02-10 |
| Timeout stack | 12 | `application.properties`, `api/ApiExceptionHandler` |
| Cancellation | 13 | `LabController#slow`, `DeadlineCancellationTest`, S02-10 |
| Memory model | 14 | `AdmissionGate`, `ExpiryService`, `Admission` |
| Layering | 15 | package structure |

## 21. Self-check questions

1. Three buyers race for one unit with the conditional `UPDATE` under READ COMMITTED. Describe exactly what the second and the
   third statement do, and why the outcome does not depend on arrival order.
2. Why does wrapping the unsafe `SELECT` and `UPDATE` in one READ COMMITTED transaction not fix the lost update? Name two fixes.
3. Two requests share an idempotency key and arrive together. Walk through every statement of both, including the rollback, and
   state what each client receives. What changes when the last unit has just been taken?
4. A pool has 5 connections and each transaction holds one for 200 ms. What is the throughput bound? What happens to the latency
   of a burst of 100 simultaneous requests, and what does a 1 s `connection-timeout` do to them?
5. Why do ten thousand virtual threads not raise the bound of question 4? What do they change?
6. Explain pinning on Java 21 with an example from this project, and name three ways to detect it.
7. Why must `waiting.incrementAndGet()` come before the comparison with `maxQueue` in `AdmissionGate`?
8. A client times out after 1 s on `/lab/slow?ms=3000`. What is still running, where can you see it, and what stops it?
9. A reservation is confirmed at the instant its deadline passes while the sweep runs. Which operation wins at `now = expires_at`,
   and why can neither both win nor both lose?
10. Which of the three locking strategies would you pick for a counter with ten buyers on one row, and which for a profile page that
    a user edits for five minutes? Why?
11. The read lane is saturated. Why can a checkout still fail, and with which status? What would give checkout stronger
    protection?
12. Why is the hot `inventory` row, not the pool, the capacity limit of a single-SKU flash sale, and what are the next steps when
    it is?
