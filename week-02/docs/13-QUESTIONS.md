# 13 - Interview Questions (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Nothing in this repository was compiled, tested, started or measured when this file was written. Every number below is labelled PREDICTED (derived from the code and stated assumptions), ILLUSTRATIVE (worked arithmetic), ESTIMATE, ASSUMPTION or UNVERIFIED. No measurement is claimed, and no answer says that anything passed.

Scope: 32 numbered questions (Q1 to Q32) in four groups (debugging, design, coding, scenario), then five senior-architect defence questions (D1 to D5). Every question is tied to files that really exist in this project. Facts used throughout: Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on platform threads by default with a `--vthreads` switch, `JdbcClient` over HikariCP (pool 10, connection timeout 1000 ms), PostgreSQL 16 in Docker Compose (real database, never H2), ports 20201 (app), 20202 (PostgreSQL), 20203 (flawed baseline instance), fixture `PHONE-001` with stock 3 and shoppers `S001` to `S010`, 118 `@Test` methods in 14 classes (recounted from the source), scenarios S02-01 to S02-10, ADR-001 to ADR-016.

Related documents: [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [12-SECURITY.md](12-SECURITY.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [17-VERIFICATION.md](17-VERIFICATION.md) (check list in section 4, known defects in section 8), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## How to use this file

1. Cover the answer, say yours aloud for two minutes, then compare. A strong answer names the mechanism, the evidence you would collect, the trade-off, and what you would not claim.
2. "Follow-ups" are what a good interviewer asks next. "Trade-offs and traps" are the places candidates lose points.
3. "Evidence here" points to the file, test or scenario in this repository that demonstrates the point. Predicted numbers must be replaced by your own measurements once you run the lab; the result tables in [11-PERFORMANCE.md](11-PERFORMANCE.md) and [17-VERIFICATION.md](17-VERIFICATION.md) are blank on purpose.
4. Difficulty marks: (S) solid mid-level, (T) technical lead, (A) architect.
5. Every ASSUMPTION value (a hold time, a round-trip cost, a request rate) is a stated guess used to show the arithmetic. Replace it with a measured value before you use the conclusion.

## Index

| Q | Group | Topic | Level | Evidence here |
|---|---|---|---|---|
| Q1 | Debugging | Ten buyers, three phones, five or more reservations: the lost update | T | S02-03, `UnsafeCheckoutStrategy` |
| Q2 | Debugging | Latency up, CPU low, 503 `db_busy`: pool saturation | T | S02-08, `/lab/hold`, `db.sh activity` |
| Q3 | Debugging | "We enabled virtual threads and it did not help" | A | S02-05, `LittleLaw` |
| Q4 | Debugging | The client left but the database is still busy: cancellation | T | S02-10, `/lab/slow` |
| Q5 | Debugging | The request id is missing from the logs of async work | T | S02-10, `RequestContext.wrap` |
| Q6 | Debugging | Latency with idle CPU after switching to virtual threads: pinning | A | S02-09, `/lab/pin` |
| Q7 | Debugging | A retry fails with `db_busy` although the pool is idle: lock order | A | 17 section 8 item 18 |
| Q8 | Debugging | Spring named parameters and the `int` overload | T | 17 section 8 item 1 |
| Q9 | Design | Atomic conditional UPDATE, `SELECT FOR UPDATE` or a version column | A | ADR-003, `AtomicCheckoutStrategy` |
| Q10 | Design | Idempotency semantics and the replay of rejections | A | ADR-004, S02-02 |
| Q11 | Design | Transaction scope: no connection held during a payment call | T | ADR-015, `ConfirmService` |
| Q12 | Design | READ COMMITTED, REPEATABLE READ or SERIALIZABLE for this workload | A | ADR-003, `AtomicCheckoutTest` |
| Q13 | Design | Sizing the pool from the hold time | A | ADR-008, S02-06 |
| Q14 | Design | Why a larger pool or more threads can make saturation worse | A | ADR-008, ADR-010 |
| Q15 | Design | Bounded admission, 503 versus 429, protected checkout capacity | A | ADR-010, S02-07 |
| Q16 | Design | Expiry races: confirm against the sweep | A | ADR-006, S02-04 |
| Q17 | Design | Clock choice: injected application clock or database time | A | ADR-006, `ClockConfig` |
| Q18 | Design | What a fairness claim may and may not say | A | `AdmissionGate` |
| Q19 | Coding | Write the conditional decrement and read the affected rows | S | `InventoryRepository.tryDecrement` |
| Q20 | Coding | Write an idempotent insert that survives concurrent duplicates | T | `AtomicCheckoutStrategy.reserve` |
| Q21 | Coding | Write a bounded admission gate with a Semaphore | T | `AdmissionGate.execute` |
| Q22 | Coding | Test a race deterministically without sleeps | T | `AtomicCheckoutTest`, `Concurrent` |
| Q23 | Coding | Carry a thread-local across threads | T | `RequestContext.wrap` |
| Q24 | Coding | Spot the bug: an expiry that is not guarded | T | `ReservationRepository.expireOne` |
| Q25 | Scenario | "Use H2, it is faster" for the lock tests | T | ADR-002 |
| Q26 | Scenario | Compose against Testcontainers | T | ADR-012, `scripts/test.sh` |
| Q27 | Scenario | "Product wants no sold-out errors" | A | S02-01, 15 section 2 |
| Q28 | Scenario | The hot SKU | A | S02-01, `db.sh locks` |
| Q29 | Scenario | A billion requests per minute | A | 19-CAPACITY-PLANNING |
| Q30 | Scenario | "The customer paid but the reservation expired" | A | `ConfirmService`, 17 section 8 item 31 |
| Q31 | Scenario | Going to twelve replicas: the connection budget | A | [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) |
| Q32 | Scenario | "Raise the Tomcat threads and the pool, the database is slow" | T | S02-06, S02-07 |
| D1 | Defence | PostgreSQL only: no Redis counter and no Kafka queue in front | A | ADR-003, 22 sections 3.3 and 3.4 |
| D2 | Defence | A deliberately flawed class in the repository | A | ADR-003 |
| D3 | Defence | Application clock instead of database time | A | ADR-006 |
| D4 | Defence | Rejecting paying customers on purpose | A | ADR-010 |
| D5 | Defence | Static admin token, lab endpoints, passwords in container environment | A | ADR-013, ADR-014 |

---

## Part A - Debugging questions

### Q1. A flash sale of three phones produced five reservations and `available` shows 1. Diagnose it. (T)

Answer.
1. State the invariant first. `INV-STOCK`: `available + sum(qty of RESERVED) + sum(qty of CONFIRMED) = total` and `0 <= available <= total`. `bash scripts/db.sh invariants` computes it in SQL and prints `inv_stock_ok` and `oversold`. `GET /inventory/PHONE-001` prints `reconciled`.
2. Check which strategy ran. `GET /admin/stats` or the start log shows the mode; `phonerush.reservation.mode=unsafe` is the flawed baseline and the application refuses to start with it unless `phonerush.lab.enabled=true` (`StrategyConfig`).
3. Read the stock events. Rows with reason `UNSAFE_RESERVE` prove the unsafe path. The audit trail disagrees with the stock row because each buyer wrote an ABSOLUTE value.
4. Explain the mechanism. `UnsafeCheckoutStrategy` does `SELECT available`, decides in Java, optionally sleeps `unsafe-gap-ms`, then `UPDATE inventory SET available = :value` with `value = read - qty`, each statement in its own auto-commit transaction. Two buyers that both read 3 both write 2 (a lost update) and both insert a reservation. The CHECK constraints (`available >= 0`, `available <= total`) are satisfied by every intermediate state, so the database never objects: that is the lesson.
5. Fix: one statement that checks and changes under the row lock, `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty`, affected rows 0 means `out_of_stock` (`AtomicCheckoutStrategy`, ADR-003).
6. PREDICTED for S02-03 with ten buyers and `--gap-ms 50`: on the baseline instance (20203) reserved is usually above 3 or `inv_stock_ok=false`; on the atomic instance (20201) reserved is exactly 3 and `inv_stock_ok=true`.

Follow-ups.
- Does the race need the gap? No. The gap (`--gap-ms`) only widens the window between read and write so the scenario shows it reliably; the race exists without it (17 section 8 item 25 records that the baseline race is probabilistic and the scenario reports `baseline_race_observed` instead of failing).
- Why did the test `UnsafeCheckoutTest.withoutConcurrencyTheBaselineLooksCorrectSoTheFlawIsARace` exist? To show that a sequential test passes, which is exactly why this bug reaches production.
- Could a CHECK constraint have caught it? Only the weaker symptom (negative stock). Here stock never went negative: five reservations were created against three units while `available` stayed at 1 or 2.

Trade-offs and traps. Do not answer "add `synchronized`": it serialises one JVM, not two replicas, and does nothing for a second application instance. Do not answer "raise the isolation level" without saying what error the client then gets (Q12). The honest statement of limits: the unsafe path demonstrates the flaw probabilistically; a run that does not oversell proves nothing about safety. Evidence here: [09-SCENARIOS.md](09-SCENARIOS.md) S02-03, `UnsafeCheckoutTest.theBaselineOversellsMoreReservationsThanStockAndBreaksReconciliation`, `theCheckConstraintsDidNotStopTheOversell`.

### Q2. Latency is climbing, CPU on the application is low, and the API returns `503 db_busy`. What do you check? (T)

Answer. Low CPU with rising latency means threads are waiting, not working. Candidates are waiting for a connection, waiting for a lock, or waiting in an admission queue. Separate them:
1. The application side: `GET /admin/stats` (token from `.run/admin-token`, sent by the scripts through curl stdin, never on a command line) shows pool `active`, `idle`, `pending`, `total`, `max`, and per lane `inflight`, `waiting`, `rejectedQueueFull`, `rejectedWaitTimeout`. `pending > 0` with `active = max` is pool saturation. `rejectedQueueFull` rising is the lane shedding before the pool is reached.
2. The database side: `bash scripts/db.sh activity` lists `pg_stat_activity` rows with state, wait event and runtime plus `app_connections`, `active_sessions` and `pg_sleep_sessions`. If every connection is `active` running the same slow statement (S02-08 uses `pg_sleep`), the pool is full of slow work. If sessions are `idle in transaction`, some code holds a transaction open while doing something else (Q11). `bash scripts/db.sh locks` shows `pg_locks` joined with activity: sessions with `granted = false` are waiting on a lock, a different disease (hot row, Q28).
3. The thread side: `bash scripts/thread-dump.sh` (outputs `blocked_threads`, `runnable_threads`, `waiting_threads`) shows many threads parked in the Hikari acquire path.
4. Cause versus symptom: HikariCP waited `connection-timeout` (1000 ms) and gave up, so `db_busy` is a symptom of connection demand above `pool / hold time` (Little's Law, Q13). Find why hold time rose (slow SQL, lock wait, a transaction wrapped around a slow call) or why demand rose (a retry storm, a cache that went away, a bot).

PREDICTED for S02-08 with pool 2 and `/lab/hold?ms=1500`: at most 2 / 1.5 = 1.33 holds complete per second; other callers wait up to 1 s and get 503 `db_busy` (or `admission_rejected` from the read lane); `pg_stat_activity` shows one or two application sessions running `pg_sleep` and never more than two; a checkout during the saturation either succeeds or gets `db_busy`, never `admission_rejected`, because the checkout lane is a separate bulkhead.

Follow-ups.
- Why is `db_busy` 503 and not 500? Nothing is broken; capacity is exhausted and a retry later is safe (`Retry-After: 1`). The handler `ApiExceptionHandler.handleNoConnection` maps `CannotGetJdbcConnectionException`, `CannotCreateTransactionException` and `DataAccessResourceFailureException`.
- How do you recover? Remove the cause (end the slow work, which the lab does by letting the 1.5 s holds finish), not by restarting: the pool self-heals when connections return. `PoolExhaustionTest.afterTheHoldsFinishTheProductReadSucceedsAgainAndThePoolIsIdle` states that recovery property.
- What alert would have caught it earlier? Pool `pending` above 0 for more than a few seconds, and p99 of connection acquire time (Micrometer metric names UNVERIFIED, check C-05).

Trade-offs and traps. Restarting hides the evidence. Doubling the pool moves the bottleneck to the database CPU or to a lock (Q14). Evidence here: S02-08, `PoolExhaustionTest.aThirdReadGets503DbBusyWithinAboutTheConnectionTimeoutWhileTwoHoldsPinTheWholePool`, `PoolExhaustionTest.aReserveWhileThePoolIsExhaustedGets503DbBusyLeavesStockUntouchedAndWorksAfterwards`.

### Q3. "We switched on virtual threads and the database timeouts did not go away." Why? (A)

Answer. Virtual threads make waiting cheap for the JVM. They do not make the database faster and they do not add connections. Little's Law: `L = lambda * W`. A pool of N connections, each held for W seconds per transaction, can complete at most `N / W` transactions per second, whatever the thread model. With pool 2 and a 200 ms hold the ceiling is 2 / 0.2 = 10 per second (ILLUSTRATIVE, S02-05). Platform threads and virtual threads both hit that ceiling. The difference is only where the excess waits: platform threads park inside a Tomcat thread pool (bounded at 200 by `server.tomcat.threads.max`), virtual threads are unbounded in number and so can create an even larger queue of waiters, each holding memory, a socket and a deadline. More concurrency in front of a fixed-capacity resource increases average response time (`W = L / lambda`) rather than throughput.

What virtual threads do help: workloads that block on many slow remote calls while holding no scarce resource (a thread per request for a gateway fanning out to slow HTTP services). A request that needs a pooled connection is not that workload once the pool is the bottleneck.

Evidence to collect, S02-05: run `bash scripts/start.sh --lab --pool 2` then again with `--vthreads` under `bash scripts/load.sh --name s0205-LABEL -- --base http://127.0.0.1:20201 --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label s0205-LABEL`. PREDICTED: successful holds per second are at or under 10 in both phases; most of the 50 users get fast 503 (`admission_rejected` from the read lane or `db_busy`); the virtual-thread phase does not beat the platform phase by a meaningful factor. `java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool 2 --hold-ms 200` prints the ideal bound, labelled ILLUSTRATIVE.

Follow-ups.
- What does `/admin/stats` `virtualThreads` mean? It reports whether the admin request itself ran on a virtual thread (`Thread.currentThread().isVirtual()`), a check that the switch took effect (check C-06).
- Are there cases where virtual threads make things worse? Yes: `synchronized` around blocking calls pins carriers on Java 21 (Q6), thread-locals multiply memory when many virtual threads exist, and unbounded concurrency in front of a bounded resource removes the natural brake that a small platform thread pool provided.

Trade-offs and traps. Never say "virtual threads scale the database". Say "they scale the number of waiting requests". Evidence here: S02-05, [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), ADR-009, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 3.

### Q4. A mobile client timed out and went away, but `pg_stat_activity` still shows its query running. How do you cancel work properly? (T)

Answer. Three different things get called "timeout" and only some cancel anything:
1. Client disconnect. Closing the socket does not cancel the server-side work. Tomcat does not interrupt the request thread when the peer leaves, the JDBC call is already blocked inside the driver, and PostgreSQL keeps executing until it finishes or is cancelled. S02-10 predicts that a `pg_sleep` session is still active shortly after a 1 s client disconnect.
2. JDBC query timeout (client side). `spring.jdbc.template.query-timeout=2s` makes the driver arm a timer and, when it fires, ask PostgreSQL to cancel (a cancel request on a second connection). The statement ends with SQLSTATE 57014 `query_canceled`. Inside a `TransactionTemplate` with a timeout (checkout and expiry use 5 s, read-only product reads 10 s) Spring applies the remaining transaction time as the statement timeout and it overrides the 2 s default (17 section 8 item 3).
3. Server-side `statement_timeout`. The server enforces it even if the client dies. The lab endpoint `/lab/slow?ms=3000&deadlineMs=300` runs `SET LOCAL statement_timeout = 300`, so PostgreSQL cancels the statement itself; `LabController.runSlow` sees 57014 and answers 504 `deadline_exceeded`. `DeadlineCancellationTest` asserts the 504 arrives long before 3 s, that the connection is back in the pool, and that more cancellations than the pool size never leak a connection.

The request deadline header `X-Deadline-Ms` (1..30000, `RequestContextFilter`) is cooperative: `RequestContext.requireTime()` is checked at the entry of each service call and `AdmissionGate.execute` caps its wait by the remaining time. It does not set a statement timeout for ordinary endpoints: after admission, checkout and expiry run under the fixed 5 s transaction timeout and a shorter caller deadline does not cancel the running statement (17 section 8 items 33 and 41). A production design pushes the remaining budget down as `statement_timeout` or `lock_timeout` per transaction (`SET LOCAL`), and sets role-level defaults so no statement is unbounded.

Follow-ups.
- Why `SET LOCAL` and not `SET`? `LOCAL` lasts until the end of the transaction, so the setting cannot leak onto the next borrower of a pooled connection. A plain `SET` would persist on that physical connection.
- What about `idle_in_transaction_session_timeout`? It kills sessions that opened a transaction and went quiet, the failure mode that Q11 describes.
- Is cancelling safe? A cancelled statement inside a transaction aborts the transaction; the code rolls back, so `available` is not left half-changed (the atomic design has nothing to compensate).

Trade-offs and traps. A deadline that is only checked in Java cannot interrupt a long query. A cancel request is best effort: PostgreSQL honours it at the next interrupt check. Evidence here: S02-10, `DeadlineCancellationTest`, `ApiExceptionHandler.handleDataAccess` (cause-chain check for 57014, 17 section 8 item 7), ADR-011. A pending test (17 section 8 item 30) covers the non-lab 57014 mapping.

### Q5. The request id appears in the controller log but not in the log lines written by the helper that runs asynchronously. Why, and what is the fix? (T)

Answer. `RequestContext` stores the request id and deadline in a `ThreadLocal`. A thread-local is per thread. It works on platform and virtual threads alike, but it is not inherited by threads that the application starts itself, and pool threads are reused so an `InheritableThreadLocal` would copy a stale value at thread creation, not per task. `GET /lab/context` shows the effect: the request thread prints the id, a naively submitted `CompletableFuture.supplyAsync(..., executor)` prints `none` on both a platform pool and a virtual-thread-per-task executor, and a task wrapped with `RequestContext.wrapSupplier` prints the id again.

Fix: capture explicitly at the hand-off. `RequestContext.wrap(Runnable)` and `wrapSupplier(Supplier)` read the context on the calling thread and re-bind it on whichever thread runs the task, restoring the previous binding in a `finally`. The method is deliberately named `wrapSupplier` because `RequestContext::currentRequestId` fits both functional interfaces and an overloaded `wrap` would be ambiguous.

Follow-ups.
- Why not scoped values? They are a preview feature in Java 21 (verify), so the project avoids preview APIs; they are the long-term answer because their lifetime is lexical and they are inherited by structured-concurrency child threads.
- Does the filter clear the context? Yes, `RequestContextFilter` clears it in `finally`, which matters on pooled platform threads; a leaked thread-local would show one user's id in the next user's log.
- What about MDC (the logging context)? Same disease: it is a thread-local map; frameworks provide task decorators or a context-propagation library (verify the version compatible with Boot 4).

Trade-offs and traps. Propagating a deadline across threads is more dangerous than propagating an id: a child task must not outlive the parent's budget. Evidence here: S02-10, `LabEndpointsTest.contextEndpointShowsTheRequestIdSurvivingOnlyOnThreadsThatUsedWrap`, `RequestContextTest.wrapPropagatesTheRequestIdToAnotherThread`, `RequestContextTest.anUnwrappedTaskOnAnotherThreadSeesNone`.

### Q6. After enabling virtual threads, latency rose and CPU is idle. What is the first hypothesis? (A)

Answer. Carrier pinning. On Java 21 a virtual thread that blocks while inside a `synchronized` block (or a native frame) cannot unmount from its carrier thread, so the carrier is blocked too. The default carrier pool is as large as the number of cores; with a few pinned requests every carrier is stuck and unrelated virtual threads queue even though no core is busy. `GET /lab/pin?ms=300` sleeps inside `synchronized` (striped monitors); `GET /lab/nopin?ms=300` waits the same time under a `ReentrantLock`, where the virtual thread unmounts.

S02-09 predicts, with two carriers (`bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded --jfr .run/s0209.jfr --trace-pinned`) and 20 simultaneous 300 ms requests: `/lab/nopin` finishes in about 0.3 to 0.6 s, `/lab/pin` needs about 20 x 0.3 / 2 = 3 s (ILLUSTRATIVE). Evidence: the JFR event `jdk.VirtualThreadPinned` (threshold defaults to 20 ms, verify) with a stack containing `LabController.pin`, found with `bash scripts/jfr.sh pinned .run/s0209.jfr`; `-Djdk.tracePinnedThreads=short` prints a line when a pinned virtual thread blocks; `bash scripts/thread-dump.sh --json` also lists virtual threads, which `Thread.print` does not.

Fix: replace `synchronized` around blocking calls with `ReentrantLock` (or restructure so no blocking happens under a monitor). Check libraries too: some JDBC drivers and libraries held monitors around blocking I/O in older versions (verify the pinned driver version, check C-01). Later JDK releases reduced `synchronized` pinning (JEP 491 in Java 24, verify); the project targets Java 21, where pinning is real.

Follow-ups.
- Can you just increase `jdk.virtualThreadScheduler.maxPoolSize`? It lets the scheduler compensate for some blocking operations but not for monitor pinning in general; it hides the symptom with more carrier threads (check C-11).
- Why striped monitors in the lab? So contention on one monitor does not mask the effect and the JIT cannot elide an uncontended lock.

Trade-offs and traps. S02-09 reports timing and the JFR event but does not assert that pinning was observed, so the scenario can pass without showing it (17 section 8 item 21). Say that openly. Evidence here: S02-09, `LabEndpointsTest.pinAndNopinReturnTheirVariantNamesAndAVirtualThreadFlag`, ADR-009.

### Q7. A shopper retries checkout and sometimes gets `503 db_busy` although `/admin/stats` shows an idle pool. What could it be? (A)

Answer. A lock failure, not pool exhaustion. `ApiExceptionHandler.handleLockFailure` maps `PessimisticLockingFailureException` (deadlock victim, SQLSTATE 40P01, or lock timeout 55P03) to the same 503 `db_busy`, so the label is the same while the cause differs. The known open risk is 17 section 8 item 18: the expiry sweep takes the reservation row (`UPDATE reservations ... status='EXPIRED'`) and then the inventory row (`UPDATE inventory SET available = available + :qty`); a re-checkout by the same shopper takes the inventory row first (conditional decrement) and then inserts a reservation row that needs the unique index entry held by the expiring row. Two transactions waiting for each other form a cycle; PostgreSQL's deadlock detector aborts one after `deadlock_timeout` (default 1 s, so about 1 s of latency) and the loser gets a retryable error.

Diagnose: PostgreSQL logs `deadlock detected` with the two statements; `bash scripts/db.sh locks` shows ungranted locks while it is happening; the database log is the evidence, the HTTP status is not.

Prevent: a global lock order. Both paths should touch `inventory` before `reservations` (the sweep would decrement-then-expire inside one transaction in the same order), or serialise per SKU with `SELECT ... FOR UPDATE` on the inventory row first. The current design maps and retries rather than prevents, an accepted OPEN limitation, because the window is narrow: a shopper must re-checkout during the exact sweep of their own expired reservation. A pending test is listed in 17 section 8 item 30.

Follow-ups. Is a retry safe? Yes: the loser's transaction rolled back, so no unit moved; with an idempotency key a retry cannot double-reserve. How would you cap the damage? `lock_timeout` so waiters give up quickly, and jittered client retries (Q15).

Trade-offs and traps. Do not hide deadlocks behind a generic 500; and do not label every `db_busy` as "increase the pool". Evidence here: `ExpiryService`, `AtomicCheckoutStrategy`, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

### Q8. Queries fail with a parameter error only for some statements: `JdbcClient.param("qty", 1)`. What is going on? (T)

Answer. Overload resolution. `JdbcClient.StatementSpec` has `param(Object value)` (positional), `param(String name, Object value)` (named) and `param(Object value, int sqlType)` (positional with a SQL type). A call `.param("qty", qty)` where `qty` is a primitive `int` matches `param(Object, int)` exactly (no boxing needed), so the library binds the String `"qty"` as a positional parameter with SQL type `qty`: named and positional parameters get mixed and the statement fails or binds the wrong thing. The fix, applied everywhere and recorded as 17 section 8 item 1, is to box: `.param("qty", Integer.valueOf(qty))`, which selects the `(String, Object)` overload. Look in `InventoryRepository.tryDecrement`, `ReservationRepository.insert`, `findDueIds` for the pattern. The finding came from a static review; it is not confirmed by a compile or a run (check C-01, C-14).

Follow-ups.
- How do you prevent it? A repository test per method, with the real database (the project has none per method; 17 section 8 item 30 lists missing tests), or a code-review checklist line ([15-LEADERSHIP.md](15-LEADERSHIP.md) section 8): "every `int` or `long` passed to `.param(name, x)` is boxed".
- Why not `MapSqlParameterSource`? It avoids the ambiguity at the cost of verbosity; ADR-007 chose `JdbcClient` and explicit SQL for readability and kept the fix as a convention.

Trade-offs and traps. This is the typical failure of a framework upgrade you have not run: Spring Boot 4.0.0 and Spring Framework 7 `JdbcClient` signatures are UNVERIFIED (17 section 8 item 29). Evidence here: ADR-007, `InventoryRepository`.

---

## Part B - Design questions

### Q9. Atomic conditional UPDATE, `SELECT ... FOR UPDATE`, or an optimistic version column: which and why? (A)

Answer. Three ways to make "take a unit only if one exists" safe:

| Approach | Statement shape | Concurrency behaviour | Cost |
|---|---|---|---|
| Atomic conditional UPDATE (chosen) | `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty`, check affected rows | Concurrent buyers queue on the row lock inside the database; each one re-evaluates the predicate on the newest committed row version | One statement; lock held from the UPDATE to the commit |
| Pessimistic | `SELECT available FROM inventory WHERE sku = :sku FOR UPDATE`, decide in Java, `UPDATE` | Same serialisation, but the lock spans a client round trip and Java code between two statements | Two statements; longer hold; deadlock risk if more than one row is locked in different orders |
| Optimistic | add `version`; `UPDATE ... SET available = :new, version = version + 1 WHERE sku = :sku AND version = :seen` | No waiting, but losers fail and must re-read and retry | With k contenders on one row, one wins per round: about k(k+1)/2 attempts in total (55 for k = 10, ILLUSTRATIVE) against 10 |

The decision (ADR-003): the invariant is a single-row inequality, so the predicate belongs inside the statement. Hold time is the smallest possible, there is no retry loop, and the rule cannot be bypassed by a caller who forgets to lock. Optimistic locking wins when conflicts are rare and the update is computed from a long read (editing a profile). A flash sale on one row has conflicts by design. Pessimistic locking wins when the decision needs several rows read together or external input between the read and the write.

The correct strategy still wraps four more steps in one transaction (key lookup, cart read, reservation insert, stock event) so the decrement and the reservation commit together; a duplicate key rolls back everything including the decrement (Q20).

Follow-ups.
- What does `available >= :qty` do for `qty = 2` when 1 unit remains? Zero rows change, the buyer gets `out_of_stock`, and the unit stays available for a `qty = 1` buyer (`AtomicCheckoutTest.aCartLineOfTwoWhenOnlyOneUnitExistsGivesOutOfStockAndStockStaysOne`).
- Why also a CHECK constraint? Defence in depth: `CHECK (available >= 0)` turns a future buggy code path into an error instead of negative stock; it did not protect the unsafe baseline (Q1).
- How does it fail under scale? The hot row is a serialisation point (Q28).

Trade-offs and traps. "Atomic" is not magic: the atomicity comes from the row lock plus the re-check of the predicate (PostgreSQL READ COMMITTED re-evaluates `WHERE` on the updated row after waiting; verify with `bash scripts/db.sh plan` and the lock views). Do not claim a lock-free design: it is a short lock. Evidence here: [adr/ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md), `AtomicCheckoutTest.tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock`, S02-01, S02-03.

### Q10. What are the semantics of your idempotency key, and are rejections replayed? (A)

Answer. The key is the `Idempotency-Key` header (8 to 64 characters of `[A-Za-z0-9_-]`) stored in `reservations.idempotency_key` with a UNIQUE constraint (ADR-004). The unique constraint, not an `if (exists)` check in Java, is the guarantee: two concurrent requests with one key cannot both insert.

Rules as implemented (`AtomicCheckoutStrategy`):
1. Known key, same shopper: replay of the stored reservation, HTTP 200 with `replayed: true` (a first success is 201 with `replayed: false`).
2. Known key, different shopper: 422 `idempotency_key_reused`; the key belongs to someone else and must never leak their reservation.
3. Concurrent duplicates: the loser hits `DuplicateKeyException`, the whole transaction (including its decrement) rolls back, the winner's row is re-read and replayed. A second ordering exists: the loser's conditional decrement waits for the row lock, finds the last unit gone when it resumes, and would answer `out_of_stock` for a request that actually succeeded; the code therefore re-reads the key after a failed decrement and replays (17 section 8 item 2, FIXED statically, NOT run).
4. Rejections are NOT stored. `out_of_stock` (409), `already_reserved` (409), `cart_empty` (404) and `admission_rejected` (503) leave no row, so the same key retried later is a fresh attempt. That is deliberate and useful for 503 and for `out_of_stock` (a later expiry may return a unit and the retry should be allowed to win) but it differs from designs that store and replay every response.
5. Replaying a key whose reservation has since EXPIRED returns 200 `replayed: true` with status `EXPIRED` (17 section 8 item 24, documented design choice): the client learns the truth about that reservation instead of silently getting a new one; to try again it must use a new key.
6. The request is not fingerprinted. The replay returns the stored reservation even if the cart changed between the two calls. A payment-grade API would store a hash of the request and answer 422 when the same key arrives with a different payload.

Follow-ups.
- How long do keys live? As long as the reservation row (no TTL job); a real service needs retention, and a key table that outlives the business row if the business row is archived.
- Why a header and not a body field? It is cross-cutting metadata; the body stays the business payload.
- Why a per-shopper index in addition? `reservations_one_active_per_shopper` (partial unique index on `(shopper_id, sku)` for RESERVED and CONFIRMED) stops a shopper holding two units with two different keys: `already_reserved`.

Trade-offs and traps. A key check without a unique constraint is a race. Returning 409 for a duplicate that is really the same request punishes the client for retrying correctly. Evidence here: [adr/ADR-004-idempotency-key-with-unique-constraint.md](adr/ADR-004-idempotency-key-with-unique-constraint.md), S02-02, `AtomicCheckoutTest.sameKeySubmittedBySixThreadsOfTheSameShopperCreatesOneReservationAndFiveReplays`, `sameKeyFromADifferentShopperIsRejectedWith422AndDoesNotChangeStock`, `sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422`.

### Q11. Where does the transaction begin and end, and why is the payment outside it? (T)

Answer. `AtomicCheckoutStrategy.reserve` runs one `TransactionTemplate` (timeout 5 s): key lookup, cart read, conditional decrement, reservation insert, stock event insert, commit. Everything that must be all or nothing is inside; nothing slow is. Confirm (`ConfirmService`) is the other path: it reads the reservation, calls `SimulatedPayment.authorise` (a pure function, no database), and only then runs one guarded UPDATE. The payment call is between two short database calls, never inside one. ADR-015.

Why: a transaction holds a pooled connection from `getConnection` to commit. If a real payment provider answers in 800 ms, a transaction wrapped around it holds a connection for 800 ms instead of 3 ms. The pool ceiling `N / W` collapses: pool 10 and W = 0.8 s gives 12.5 per second, against pool 10 and W = 0.003 s giving 3,333 per second (ILLUSTRATIVE, ASSUMPTION hold times). A slow or failing provider would then exhaust the pool and take every other endpoint down with it (`db_busy` everywhere), turning a third-party slowdown into your outage. The same reasoning is why `/lab/hold` exists: to show what that looks like.

Follow-ups.
- What does leaving the transaction cost? Atomicity across the payment and the database is gone, so you need compensation: authorise, then guarded confirm; if confirm loses to expiry the payment must be voided (Q30, a known gap).
- Can `@Transactional` hide this? Yes. An annotation on a service method that calls a remote service holds the connection for the whole call; with Open Session in View style behaviour a connection can be held even through view rendering. The project uses explicit `TransactionTemplate` scopes for visibility.
- Is the lane permit held during payment? Yes: `ConfirmService.confirm` runs the payment inside the checkout lane (4 permits by default), so a real 500 ms provider would cap confirms at 4 / 0.5 = 8 per second; a different resource than the connection, but also bounded.

Trade-offs and traps. "No connection held" is true only if the code outside the transaction does not borrow connections implicitly: each `JdbcClient` call without a transaction borrows and returns a connection per statement, which is fine. Evidence here: [adr/ADR-015-payment-simulated-outside-the-transaction.md](adr/ADR-015-payment-simulated-outside-the-transaction.md), `ConfirmService`, `SimulatedPayment`, `PhoneRushApiTest.aDeclinedPaymentGives402AndLeavesTheReservationUnchanged`.

### Q12. READ COMMITTED, REPEATABLE READ or SERIALIZABLE: which isolation level does this workload need? (A)

Answer. PostgreSQL's default READ COMMITTED is enough for the stock invariant because the invariant is protected by one statement, not by a read-then-write pair. Each statement sees data committed before it started. `UPDATE ... WHERE available >= :qty` waits for a concurrent updater of the same row, then re-evaluates the predicate on the newest version (PostgreSQL behaviour; verify), so two buyers cannot both succeed on the last unit.

| Level | What changes here | Cost for this workload |
|---|---|---|
| READ COMMITTED (used) | Correct for the conditional UPDATE; a second statement in the same transaction sees newly committed rows, which the code relies on (the re-read of the idempotency key after a failed decrement sees the winner) | None |
| REPEATABLE READ | One snapshot per transaction. A conditional UPDATE that hits a row changed after the snapshot fails with SQLSTATE 40001 (could not serialize access due to concurrent update). Under contention many buyers would get 40001 and need a retry loop. The "re-read the key" step would not see the winner's commit and would hide the replay | Retries, more code, tail latency; correctness not improved |
| SERIALIZABLE | Predicate-lock tracking (SSI); the database aborts transactions that could form a non-serialisable pattern, again with 40001 | Even more aborts under a hot row and more memory; useful when the invariant spans rows and cannot be written as one statement |

Isolation does not replace design: the unsafe baseline is wrong at any level above READ COMMITTED only by producing errors, and it is wrong at READ COMMITTED because each statement is its own transaction. Raising the level on the unsafe code would turn lost updates into 40001 errors that clients must handle; the fix is still one atomic statement.

Follow-ups.
- Which exception would 40001 produce here? Spring would translate it to a lock-failure family exception (verify the mapping), which `ApiExceptionHandler` answers with 503 `db_busy`; the client retries.
- Where would SERIALIZABLE be the right tool? Cross-row rules such as "a shopper may hold at most two units across all SKUs", where no single-row predicate exists.
- What about `inventory.view`? It computes `available`, `reserved` and `confirmed` in one SELECT, hence one snapshot, so the reconciliation numbers agree with each other even while writes continue.

Trade-offs and traps. Do not say "SERIALIZABLE is always safest": it moves correctness work into retries and costs throughput exactly where this workload is already contended. Evidence here: ADR-003, `AtomicCheckoutTest`, `InventoryRepository.view`. Behaviour of PostgreSQL under each level is database behaviour: verify on the Mac (check C-02, C-09).

### Q13. How do you size the connection pool from the hold time? (A)

Answer. Start from Little's Law, `L = lambda * W`, where lambda is the transaction rate you must sustain, W the time a connection is held per transaction, and L the average number of connections in use. The minimum pool is `ceil(lambda * W)`; add headroom for variance because arrivals are bursty, then confirm against the database's capacity, because the database also has a ceiling.

Worked example (ILLUSTRATIVE, every value an ASSUMPTION): the checkout transaction issues about five statements plus a commit; at 0.5 ms per round trip on loopback that is about 3 ms. Target 300 checkouts per second: `300 * 0.003 = 0.9` connections on average. A pool of 4 gives four times headroom; the pool of 10 in `application.properties` is generous for checkout alone and is shared with reads and the expiry worker. For reads with a 200 ms lab hold, `/lab/hold?ms=200`: pool 2 caps at 10 per second, pool 5 at 25, pool 10 at 50 (S02-06 predicts these three ceilings; `LittleLaw --pool N --hold-ms 200` prints them).

Then check from the other side: the database can usefully run only about as many concurrent statements as it has cores and I/O capacity (the HikariCP wiki's "about pool sizing" folk formula, cores times two plus spindles, is a starting point, not a law; verify). If `lambda * W` demands more connections than the database can use, the answer is to reduce W (indexes, shorter transactions, no work inside the transaction) or reduce lambda (cache, admission control), not to enlarge the pool.

Settings that go with a pool size: `connection-timeout` (1000 ms here, how long a caller waits before `db_busy`), `maximum-pool-size` equal to `minimum-idle` (a fixed-size pool, recommended by the HikariCP documentation; `start.sh --pool N` sets both, 17 section 8 item 28), `initialization-fail-timeout`, and the connection budget across replicas (Q31).

Follow-ups. How do you measure W? Hikari usage time (metric name UNVERIFIED, C-05), or `pg_stat_statements` mean execution time plus client time; for hold time include everything between borrow and release. What if W is not constant? Use the 95th percentile for sizing and watch the pending-thread gauge.

Trade-offs and traps. The formula assumes the pool, not the database, is the bottleneck and ignores variance; a pool sized to the average is saturated half the time. Evidence here: ADR-008, S02-06, `LittleLaw`, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

### Q14. Why can a bigger pool, or more threads, make saturation worse? (A)

Answer. Throughput of a database is limited by CPU, I/O and lock contention, and it is not proportional to the number of sessions. Past the knee, adding concurrent sessions adds context switching, memory per session, cache pressure, lock waiters and longer queues inside the database, so each statement takes longer (W rises) and the ceiling `N / W` does not rise as much as N did, or falls. On a hot row (one SKU) the work is serialised by the row lock anyway: 100 connections queue on one lock instead of 10 queuing in the pool, and each of them holds a connection and a PostgreSQL backend process while it waits. A slow request then holds its connection longer, which is the opposite of the intended relief.

Three amplifiers specific to this project:
1. Retry storms: callers that timed out retry, adding load while W is already high.
2. Replicas multiply pools: R replicas times P connections must stay below `max_connections` (100 in `compose.yaml`) minus the superuser reserve and administrative sessions (Q31).
3. Threads in front of the pool: more Tomcat threads or virtual threads mean more requests waiting for `connection-timeout`; the waiting is not free (each holds a socket, a deadline and memory) and answers arrive after the user has given up. Little's Law again: if the offered rate is 200 per second and W degrades from 0.05 s to 2 s, `L = 200 * 2 = 400` requests are in flight (ILLUSTRATIVE) against 10 before. A bounded admission lane (4 permits, 8 queue slots, 500 ms) caps that number and answers the excess fast with 503.

S02-06 compares pools of 2, 5 and 10 with the same hold time; PREDICTED: throughput rises with the pool up to each ceiling and the share of `db_busy` falls. The experiment shows the too-small side. It cannot show the too-large side on a laptop, where the database and load generator share cores; say that, and do not invent the knee.

Follow-ups. How do you find the right size? Load test the database alone (pgbench style) to find the throughput knee, size the pool near it, then protect it with admission control. What does an external pooler such as PgBouncer or RDS Proxy change? It multiplexes many client connections onto few server connections, helping the connection budget but not the hot-row serialisation ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)).

Trade-offs and traps. "More connections" is a reflex, not a fix. Evidence here: ADR-008, ADR-010, S02-06, S02-07.

### Q15. Why bounded admission lanes, why 503 and not 429, and why separate lanes? (A)

Answer. Admission control limits how many requests may try to use a scarce resource, so overload becomes fast explicit rejections instead of unbounded queues. `AdmissionGate` is a counting semaphore (permits `maxConcurrent`) plus a bounded waiting room (`maxQueue`) and a maximum wait (`maxWaitMs`), also capped by the request's remaining deadline. A request that finds a free permit runs; otherwise it joins the queue only if fewer than `maxQueue` already wait, waits at most `min(maxWaitMs, remaining deadline)`, and is shed with 503 `admission_rejected` and `Retry-After: 1` when either bound is hit. Defaults: checkout 4 permits, queue 8, wait 500 ms; read 4, 8, 500.

503 versus 429: 429 Too Many Requests says this client exceeded its allowance, which needs an identity and a per-client policy (a rate limiter keyed by API key or shopper). 503 Service Unavailable says the server cannot take more work right now regardless of who asks. The gate has no per-client state, so 503 is the honest code; per-shopper rate limiting would be a separate layer in front (an API gateway, Week 09 or later) and then 429 would be right.

Separate lanes (a bulkhead): the product page can saturate the `read` lane without touching a single `checkout` permit, so the money path keeps protected capacity. `ReadLaneSheddingTest.theCheckoutLaneStillServesAReserveWhileTheReadLaneIsSaturated` asserts this. The lane is a different resource from the pool: lanes of 4 + 4 permits sit under a pool of 10, leaving two connections for the expiry worker and other callers (an observation about the defaults, not a guarantee: the worker is outside the lanes, 17 section 8 item 26).

Follow-ups.
- What is wrong with `Retry-After: 1` for everyone? A synchronised herd: all shed clients return at the same second. Add client-side jitter, exponential backoff and a retry budget; the server could randomise the hint.
- Why bounded wait and not just immediate rejection? A tiny queue absorbs short bursts (smoothing) while the bound on queue and wait keeps tail latency bounded.
- Unbounded mode? Lab only (the application refuses to start with `phonerush.admission.mode=unbounded` unless lab mode is on); S02-07 predicts that without the gate, 100 users queue on the pool, many wait the full connection timeout and fail with `db_busy`, tail latency is much higher and the checkout competes for the same pool.

Trade-offs and traps. Shedding is a business decision: you are choosing to refuse some paying customers to keep the rest working (D4). A lane limit set above the pool size is not protection. Evidence here: [adr/ADR-010-bounded-admission-lanes.md](adr/ADR-010-bounded-admission-lanes.md), `AdmissionGateTest`, S02-07.

### Q16. How do confirm and the expiry sweep stay mutually exclusive without locks? (A)

Answer. Two guarded UPDATEs on the same row, each requiring `status = 'RESERVED'`:
- Confirm: `UPDATE reservations SET status='CONFIRMED', ... WHERE id = :id AND status = 'RESERVED' AND expires_at > :now`.
- Expiry: `UPDATE reservations SET status='EXPIRED', ... WHERE id = :id AND status = 'RESERVED' AND expires_at <= :now RETURNING sku, qty`, followed in the same transaction by `UPDATE inventory SET available = available + :qty`.

PostgreSQL serialises updates to one row; the second statement re-checks `status` after the first commits and matches zero rows. A reservation therefore ends CONFIRMED or EXPIRED, never both, and the unit is returned at most once, because only the sweep that wins the guarded UPDATE gets a `RETURNING` row. The sweep is per reservation in its own transaction (`ExpiryService`), so two sweepers running together each release a reservation at most once (`ExpiryTest.twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce`). At exactly the deadline the predicates `>` and `<=` leave no gap and no overlap: `confirmAndExpiryReleasedTogetherAtExactlyTheDeadlineAlwaysEndExpired`.

Order of events when a confirm arrives after the deadline but before any sweep: the guarded confirm matches zero rows, the service re-reads the row, sees RESERVED but past its deadline and answers 409 `reservation_expired` ("is past its deadline"); the next sweep still restores exactly one unit (`confirmAfterTheDeadlineButBeforeAnySweepAlsoGives409AndALaterSweepStillRestoresExactlyOneUnit`).

Follow-ups.
- Why not `SELECT ... FOR UPDATE SKIP LOCKED` batches? That is the right tool for competing workers and large batches; here the sweep first reads candidate ids (a hint) and re-guards each one, which is simpler and correct for a batch of 50.
- Is the partial index useful? `reservations_expiry` on `(expires_at) WHERE status = 'RESERVED'` keeps the sweep's range scan small.

Trade-offs and traps. The guard is only as good as every writer using it: a new code path that updates status without the predicate breaks the mutual exclusion (Q24). The payment is authorised before the guarded confirm, so a confirm that loses leaves an authorised payment with no void (Q30). Evidence here: [adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md), S02-04, `ExpiryTest`.

### Q17. Why does time come from an injected `Clock` and not from `now()` in SQL? (A)

Answer. Two reasons and one cost. Testability: `ExpiryTest` and `PhoneRushApiTest` use a `MutableClock` (`TestClockConfig`) so a test can advance time past the deadline deterministically, with no `Thread.sleep` and no flaky boundary; `POST /admin/expire` uses the same injected clock. Explicitness: the timestamp used for `expires_at` at insert and for the comparison at confirm and sweep comes from one place in the application. The cost: with several application replicas, each replica's clock differs slightly (clock skew). A reservation created by a replica running 2 s ahead appears to expire 2 s early when another replica sweeps, and a confirm on a slow-clock replica can succeed after the sweeper's clock says the deadline passed (17 section 8 item 27, ADR-006).

| Choice | Pros | Cons |
|---|---|---|
| Injected application `Clock` (chosen) | Deterministic tests; no SQL function in predicates | Skew between replicas; a bad NTP state on one host changes business outcomes |
| Database `now()` or `clock_timestamp()` | One authoritative clock for all replicas; no skew between writers | Tests need `SET` tricks or sleeps; `now()` is the transaction start time, `clock_timestamp()` the wall time, a subtle difference inside long transactions |
| Monotonic time (`System.nanoTime`) | Immune to wall-clock jumps within one JVM | Meaningless across JVMs and restarts; cannot be stored |

Mitigation when it matters: pass the database time into the statement (`now()` as a parameter source), keep the injected `Clock` only for tests behind a port, or add a safety margin (confirm may succeed up to `skew` after the deadline, sweep waits `skew` after it). A single-instance lab has no skew; do not claim the production risk is solved.

Follow-ups. What does `Instant` versus `timestamptz` give you? Absolute instants without time-zone ambiguity; the repository converts with `Sql.ts` and `Sql.instant` (check C-15 for the JDBC mapping). How would you test skew? Two `Clock` beans with an offset in the same test; a pending test (17 section 8 item 30).

Trade-offs and traps. Do not say `now()` is "always better". Say which failure you accept and why. Evidence here: ADR-006, `ClockConfig`, `ExpiryTest.confirmAndExpiryReleasedTogetherJustBeforeTheDeadlineAlwaysEndConfirmed`.

### Q18. May you promise "first come, first served" to buyers? (A)

Answer. No, and the code says so. `AdmissionGate` uses `new Semaphore(maxConcurrent, true)`, a fair semaphore, so threads blocked in a timed `tryAcquire` are served roughly in arrival order. But the first call is the untimed `permits.tryAcquire()`, which by the `Semaphore` documentation does not honour fairness: a newly arriving request that finds a free permit barges ahead of waiters. The class Javadoc therefore promises only "roughly arrival order". Beyond the gate, order is lost in other places: TCP accept and Tomcat scheduling, which request reaches Hikari first, the order in which row-lock waiters are woken by PostgreSQL (roughly queue order, not a contract), and network jitter between the shopper's phone and the server. The winner of the third phone is the one whose UPDATE commits third, not the one who clicked first.

What you can honestly promise: exactly three reservations, no overselling, idempotent retries, and that the other seven get a clear `out_of_stock`. If the business needs real fairness it needs an explicit ordering mechanism: a queue with a ticket number issued at arrival (a Kafka or Redis queue, Weeks 11 and 15), a lottery among all entrants within a time window, or per-user limits. Each is a product decision; "fair" must be defined first.

Follow-ups. Does fair mode cost anything? Lower throughput under contention than non-fair mode; here the permits are few and the work short, so the cost is small and uncontended acquires do not queue. How would you test fairness? Not at all as a guarantee; a test can only show that one waiter does not starve for a very long time.

Trade-offs and traps. Do not let documentation, support scripts or marketing copy imply FIFO. Evidence here: `AdmissionGate` Javadoc, `AdmissionGateTest.maxConcurrencyIsNeverExceededUnderSixteenThreads`.

---

## Part C - Coding questions

### Q19. Write the conditional decrement and show how the caller tells "no stock" from "no such SKU". (S)

Answer.

```java
public boolean tryDecrement(String sku, int qty) {
    int rows = jdbc.sql("UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty")
            .param("qty", Integer.valueOf(qty))
            .param("sku", sku)
            .update();
    return rows == 1;
}
```

`rows == 1` means one unit-bundle was taken. `rows == 0` means either insufficient stock or an unknown SKU. This code does not need to distinguish them at that call: the cart row has a foreign key to `products`, and `PUT /carts/{shopperId}/items/{sku}` answers 404 `unknown_sku` before any reservation is attempted, so an unknown SKU at checkout cannot occur through the API. If it could, a following `SELECT` (inside the same transaction) would tell them apart.

Points a good answer makes: the predicate is inside the statement (Q9); the quantity is boxed because the int overload would bind positionally (Q8); `available - :qty` is computed by the database on the current row, not from a value read earlier (the unsafe baseline's mistake); `Integer.valueOf` is not a performance concern; and the result `0` must be handled as a business outcome (409 `out_of_stock`), not an error.

Follow-ups. What if `qty` is negative? The cart CHECK allows only 1 or 2, `CHECK (available <= total)` stops a negative decrement from over-filling; defence in depth beats trust in the caller. What if two rows could match? The primary key on `sku` makes it impossible.

Trade-offs and traps. Do not return a boolean from a method that also writes an audit row without putting both in one transaction. Evidence here: `InventoryRepository.tryDecrement`, `SchemaConstraintsTest.negativeStockIsRejectedByTheCheckConstraint`, `AtomicCheckoutTest.stockResetToZeroGivesOutOfStockToEveryone`.

### Q20. Write an idempotent reservation insert that survives two concurrent requests with the same key. (T)

Answer. Shape (the project's `AtomicCheckoutStrategy.reserve`):

```java
try {
    return tx.execute(status -> doReserve(command));   // lookup, cart, decrement, insert, event
} catch (DuplicateKeyException e) {
    Optional<Reservation> winner = reservations.findByKey(command.idempotencyKey());
    if (winner.isPresent()) {
        return replayOrConflict(winner.get(), command);
    }
    throw new ApiException(409, "already_reserved", "shopper already holds a reservation for this product");
}
```

Why it works: the unique constraint is the arbiter. The loser's INSERT fails with a duplicate-key violation; the failed statement aborts the transaction, `TransactionTemplate` rolls it back, which also undoes that request's decrement; the next read, outside the aborted transaction, sees the winner's committed row and returns it as a replay. Two constraints can fire on the same INSERT (`idempotency_key` and `reservations_one_active_per_shopper`); the code distinguishes them by re-reading the key: found means a duplicate request, absent means the shopper already holds an active reservation under another key.

Alternative: `INSERT ... ON CONFLICT (idempotency_key) DO NOTHING RETURNING ...`. It avoids the exception and the rollback, but you must still handle the per-shopper unique index (which `ON CONFLICT (idempotency_key)` does not cover) and the decrement already done in the same transaction; a failed insert would then have to roll the decrement back explicitly. The exception route is simpler to reason about because rollback is the compensation.

Follow-ups. Why re-read in a new statement and not inside the aborted transaction? After an error PostgreSQL rejects further statements in that transaction (`current transaction is aborted`). What if the winner has not committed yet? The loser's INSERT blocks on the unique index until the winner commits or aborts; it only sees the duplicate after the winner commits.

Trade-offs and traps. Catching `DuplicateKeyException` inside the transaction lambda leaves the transaction unusable. Evidence here: `AtomicCheckoutTest.sameKeyFromTwoShoppersAtTheSameTimeLetsOneWinAndGivesTheOther422`, `SchemaConstraintsTest.secondActiveReservationForTheSameShopperAndSkuIsRejectedByThePartialIndex`, `anExpiredReservationDoesNotBlockANewReservedOne`.

### Q21. Write a bounded admission gate using `Semaphore`, and point out its subtle behaviours. (T)

Answer. Core of `AdmissionGate.execute`:

```java
if (remainingDeadlineMs <= 0) throw new ApiException(504, "deadline_exceeded", "...");
if (!permits.tryAcquire()) {
    int queued = waiting.incrementAndGet();
    try {
        if (queued > maxQueue) throw shed("queue full");          // bounded waiting room
        long waitMs = Math.min(maxWaitMs, remainingDeadlineMs);   // bounded wait, capped by the deadline
        if (!permits.tryAcquire(waitMs, TimeUnit.MILLISECONDS)) throw shed("wait timed out");
    } finally {
        waiting.decrementAndGet();
    }
}
try { return work.get(); } finally { permits.release(); }
```

Subtleties worth saying aloud:
- The permit is released in `finally`, including when the work throws (`AdmissionGateTest.thePermitIsReleasedWhenTheWorkThrows`). A leaked permit permanently shrinks capacity.
- `waiting.incrementAndGet()` happens before the check, so under a burst the counter can briefly exceed `maxQueue` and the surplus callers shed themselves; the bound on callers actually waiting is `maxQueue`.
- An interrupted wait restores the interrupt flag and sheds (503), it never swallows it.
- The untimed `tryAcquire()` barges (Q18); the timed one respects fairness.
- The gate does not hold a database connection: it limits who may try; the pool independently limits connections.
- `peakWaiting` uses `accumulateAndGet(queued, Math::max)`; counters use `LongAdder` for low contention.
- It does not cancel in-flight work: a deadline that expires while the work runs is not enforced here (Q4).

Follow-ups. Semaphore versus a bounded `ThreadPoolExecutor` queue? An executor limits threads and queues tasks (and rejects with a policy), but it changes which thread runs the work and loses the caller's thread-locals; the semaphore keeps the work on the request thread. Semaphore versus a rate limiter? Concurrency limits bound in-flight work; a rate limiter bounds arrivals per second; for a pool-bound resource concurrency is the right quantity (Little's Law).

Trade-offs and traps. Do not use an unbounded queue "just in case". Evidence here: `AdmissionGateTest` (10 tests), ADR-010.

### Q22. How do you test a concurrency race deterministically, without `Thread.sleep`? (T)

Answer. Make the interleaving the test's decision, not the scheduler's.
1. Start N threads that all block on a `CountDownLatch` (or a `CyclicBarrier`) and release them together, so the burst is genuinely simultaneous. The project's `Concurrent` helper wraps this; `AtomicCheckoutTest` fires ten reserves from ten threads and asserts exactly three 201 and seven 409.
2. Assert invariants, not interleavings: `INV-STOCK` through `GET /inventory/PHONE-001` or SQL, reservation count equals stock, stock events sum to minus three. Exact outcome per thread is unspecified; the total is not.
3. Control time with a `MutableClock` so expiry tests advance it explicitly (`ExpiryTest`).
4. Widen a race window deterministically with a test hook (the lab's `unsafe-gap-ms`), and say that a window helps observe a probabilistic race but cannot prove its absence.
5. For "never more than N at once": record the maximum with an `AtomicInteger` inside the guarded work and assert after all threads finish (`AdmissionGateTest.maxConcurrencyIsNeverExceededUnderSixteenThreads`).
6. Use bounded waits (`Waits` helper style) with a clear failure message instead of sleeping and hoping.
7. Use a real PostgreSQL: the behaviour under test is the database's row lock and constraint behaviour (Q25). An unreachable database makes these tests FAIL loudly; they never skip.

Follow-ups. A passing concurrency test proves little: repeat it many times and under load, and keep a baseline that is known to fail (the unsafe strategy) to show the test can detect the flaw; `UnsafeCheckoutTest` plays that role but is itself probabilistic (17 section 8 item 25).

Trade-offs and traps. A test that passes ten times on a fast laptop can still fail on a slow CI node; barriers remove the dependence on timing but not on thread scheduling. Never claim tests passed: they have not been compiled or run (17 section 8 item 30). Evidence here: `AtomicCheckoutTest`, `ExpiryTest`, `AdmissionGateTest`, [10-TESTING.md](10-TESTING.md).

### Q23. Write a helper that carries the request context to another thread, and say what it must not do. (T)

Answer.

```java
public static <T> Supplier<T> wrapSupplier(Supplier<T> task) {
    RequestContext captured = CURRENT.get();                 // read on the CALLING thread, now
    return () -> {
        RequestContext previous = CURRENT.get();             // whatever the worker thread had before
        if (captured == null) CURRENT.remove(); else CURRENT.set(captured);
        try {
            return task.get();
        } finally {
            if (previous == null) CURRENT.remove(); else CURRENT.set(previous);   // never leak onto the pool thread
        }
    };
}
```

It must capture at submission, not at execution (the worker has no context at that point), restore the previous value in `finally` (pool threads are reused; a leaked context shows the wrong request in the next task's logs), and not mutate the shared context object (it is immutable: request id and deadline are final fields). `RequestContextTest.wrapRestoresTheContextThatWasBoundOnTheRunningThread` checks the restore; `clearingLeavesNoContextBehind` checks removal.

Follow-ups. Why does the deadline need care? `remainingMs()` uses `System.nanoTime` against the absolute deadline, so a wrapped task sees the same budget the caller has, not a fresh one. What about a task that runs after the response was sent? It has the id but should not have time left; decide whether to drop it.

Trade-offs and traps. Capturing in a lambda created on the wrong thread silently captures `null`. Evidence here: `RequestContext`, `RequestContextTest` (8 tests), S02-10.

### Q24. Spot the bug: an expiry that finds due rows, then updates them by id without a guard. (T)

Answer. Flawed version:

```java
List<UUID> due = jdbc.sql("SELECT id FROM reservations WHERE status='RESERVED' AND expires_at <= :now").param(...).query(...).list();
for (UUID id : due) {
    jdbc.sql("UPDATE reservations SET status='EXPIRED' WHERE id = :id").param("id", id).update();
    jdbc.sql("UPDATE inventory SET available = available + 1 WHERE sku = 'PHONE-001'").update();
}
```

Problems: (1) between the SELECT and the UPDATE a confirm can win, so the code turns a CONFIRMED reservation into EXPIRED and returns the unit although the buyer paid; (2) two sweepers both read the same ids and both return the unit, so `available` exceeds `total` (the CHECK `available <= total` would fail, turning silent corruption into an error and a failed sweep); (3) the two UPDATEs are not in one transaction, so a crash between them loses a unit forever; (4) the quantity is hard-coded instead of coming from the row.

Correct version (`ReservationRepository.expireOne` plus `ExpiryService`): the guarded `UPDATE ... WHERE id = :id AND status = 'RESERVED' AND expires_at <= :now RETURNING sku, qty`, and the increment of exactly the returned quantity in the same short transaction, one transaction per reservation. The SELECT is only a hint about candidates.

Follow-ups. What if the batch is large? Use `LIMIT` (the sweep takes `phonerush.expiry.batch`, default 50; the application refuses a batch below 1 or an interval below 50 ms, 17 section 8 item 6) and, with many workers, `FOR UPDATE SKIP LOCKED`.

Trade-offs and traps. "Read, decide, write" is the unsafe pattern in a new costume. Evidence here: `ExpiryTest.aSecondSweepReleasesNothingSoNothingIsRestoredTwice`, `twoConcurrentSweepersOverThreeDueReservationsReleaseEachExactlyOnce`, ADR-006.

---

## Part D - Scenario questions

### Q25. "Use H2 in the tests, it starts faster." Respond. (T)

Answer. H2 is a different database. Properties this project depends on that H2 does not reproduce faithfully (verify against the H2 version if you doubt any):
- Locking and MVCC behaviour of concurrent `UPDATE` on one row, including PostgreSQL's re-evaluation of the `WHERE` predicate after a lock wait. The whole point of `AtomicCheckoutTest` is that behaviour.
- Partial unique indexes: `reservations_one_active_per_shopper ... WHERE status IN ('RESERVED','CONFIRMED')` (H2 does not support partial indexes).
- `UPDATE ... RETURNING` as used by `expireOne` (H2 uses a different data-change-delta syntax).
- SQLSTATE values and exception translation (57014 for a cancelled query, 40P01 deadlock, 23505 duplicate key), `pg_sleep`, `pg_stat_activity`, `pg_locks`, `statement_timeout`.
- Isolation level semantics and error behaviour (Q12), and sequence and `bigserial` behaviour.
H2's "PostgreSQL mode" imitates syntax, not concurrency semantics. A test that passes on H2 and a service that runs on PostgreSQL is the worst combination: false confidence. The cost of the real database is a container, a few seconds at start-up and the discipline of schemas (`phonerush_test`); the benefit is that the lock, constraint and cancellation tests mean something. ADR-002, and the master specification requires real PostgreSQL for locking and isolation tests ([../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)).

Follow-ups. Is H2 ever acceptable? For pure mapping tests with no concurrency or database-specific SQL, but this project has none that matter. What about running a fast subset? Unit tests with no database (`AdmissionGateTest`, `RequestContextTest`) run without it.

Trade-offs and traps. State the real limitation: tests depend on a running container (`scripts/test.sh` starts it); with no Docker the tests fail loudly, by design. Evidence here: [adr/ADR-002-real-postgresql-not-h2.md](adr/ADR-002-real-postgresql-not-h2.md), `SchemaConstraintsTest`.

### Q26. Compose-managed PostgreSQL or Testcontainers for the tests? (T)

Answer. The project chose Compose (ADR-012): `scripts/test.sh` runs `scripts/db-up.sh`, then Maven against the same database container used for the scenarios, in a separate schema (`phonerush_test`) with `PHONERUSH_TEST_JDBC_URL` and the generated password in the environment. Tests and manual scenarios share one container and one reset path; the stack is the one the learner later uses by hand.

| Aspect | Compose database (chosen) | Testcontainers |
|---|---|---|
| Lifecycle | Started by a script, long-lived, survives test runs | Started per class or per run by the test code, destroyed afterwards |
| Isolation | Schema per purpose (`phonerush`, `baseline`, `phonerush_test`); leftover state possible; test classes share the schema | Fresh database per run; no leftover state |
| Dependency | Docker plus the shell scripts | Docker API access from the JVM (socket), the library, and a reaper container |
| Speed | One start for many runs | A start per run unless the container is shared across classes |
| CI | Needs a pre-step | Self-contained in the build |
| Learning value here | The same stack as the scenarios and `db.sh` | Hides the infrastructure inside Java |
| Failure mode | Stale or half-initialised volume skips init scripts (17 section 8 item 32) | Docker socket or image-pull problems appear inside the test run |

When to switch: when tests run in CI on shared agents, in parallel, or by many developers, Testcontainers' per-run isolation wins; when schema pollution between test classes starts producing flaky tests, switch or give each class its own schema.

Follow-ups. How do you stop tests destroying a developer's data? Schema isolation plus fixture reset only touches the test schema (`FixtureService.reset` deletes THIS schema's carts, reservations and events; it is reachable only through the token-protected admin endpoint with `confirm=RESET-PHONERUSH`). How does `test.sh` avoid a leftover `PHONERUSH_*` variable changing the test? It unsets every `PHONERUSH_`, `SERVER_` and `SPRING_` variable first, then exports only the test URL and password.

Trade-offs and traps. Do not claim Compose is "more realistic": both run the same image. Be explicit that tests cannot run without Docker. Evidence here: [adr/ADR-012-compose-postgresql-with-tests-against-it.md](adr/ADR-012-compose-postgresql-with-tests-against-it.md), `scripts/test.sh`, `compose.yaml`.

### Q27. Product says: "Customers must never see a sold-out error during the drop." What do you say? (A)

Answer. Separate the three things that might be meant, then say what the system can and cannot guarantee.
1. Never oversell: a hard invariant (INV-STOCK). With three phones, seven of ten buyers will not get one. No engineering removes that fact.
2. Never show a confusing error: the wording and the experience are product work. A 409 `out_of_stock` is a correct, fast answer; the screen can say "sold out, join the waiting list" or "more may return if unpaid reservations expire".
3. Never say "sold out" too early: stock returns when reservations expire (TTL 120 s by default), so a page that says "sold out" at second 5 may be wrong at minute 3. The state is `available`, not "sold".

Options to offer: (a) a waiting list that notifies when an expiry returns a unit (needs a queue and notification, later weeks); (b) a pre-registration lottery for the three units, which removes the stampede; (c) show remaining stock (`GET /products/{sku}` returns `available`) with the caveat that it can change; (d) a shorter or longer TTL as a business trade-off (longer holds block honest buyers, shorter holds penalise slow payers); (e) backorder, which is an explicit business decision to accept oversell and is a different system (no invariant of `available >= 0`). Ask who pays when the invariant breaks: refunds, support cost, legal exposure. See [15-LEADERSHIP.md](15-LEADERSHIP.md) section 2.

Follow-ups. What do you measure? Fraction of buyers who got 201, rejections by reason (`out_of_stock`, `admission_rejected`, `db_busy` are different complaints), time-to-first-byte of the reserve call, number of reservations expired unpaid. How do you distinguish "sold out" from "busy"? By the error code: `out_of_stock` is a business answer; `admission_rejected` and `db_busy` are capacity answers with `Retry-After`, and the UI should not show them as "sold out".

Trade-offs and traps. Never agree to "no errors"; agree to "no wrong errors". Evidence here: S02-01, S02-04, `PhoneRushApiTest.tenShoppersFillCartsThenExactlyThreeReservationsSucceedAndSevenAreOutOfStock`.

### Q28. The hot SKU: every buyer wants the same row. What limits throughput and what can you do? (A)

Answer. All reserves for `PHONE-001` update one `inventory` row, so they serialise on its row lock regardless of pool size, thread model or replica count. The lock is held from the `UPDATE` to the commit: the remaining statements (reservation insert, stock event insert, commit) set the hold time. ILLUSTRATIVE, ASSUMPTION 0.5 ms per statement round trip and four statements after the update: about 2 ms per transaction, so about 1 / 0.002 = 500 transactions per second on one SKU at best. The `N / W` pool bound is a separate and usually looser limit. After sold-out the picture changes: the failed conditional update on a row whose current version has `available = 0` matches nothing and (PostgreSQL behaviour, verify with `db.sh locks`) does not wait for the lock, so rejections are cheap; the expensive window is the rush while stock remains.

Mitigations, in order of intrusiveness:
1. Shorten the lock window: do the reservation insert and event insert before the decrement where the ordering allows (the constraint on the unique key still fires first), or drop the event table write from the hot transaction (move to an outbox, Week 10). Measure first.
2. Reject early: once `available = 0`, answer from a cached or in-memory sold-out flag without touching the database (risks showing sold-out while expiries return units, Q27); a cache is a hint, the conditional UPDATE remains the authority.
3. Shard the counter: split 1,000 units across K rows (`inventory_bucket`), pick a bucket by hashing the shopper, fall back to others when empty; throughput scales roughly with K but exact stock reporting needs a sum and the invariant spans rows.
4. Serialise intentionally: one queue per SKU with a single consumer (a Kafka partition keyed by SKU, Weeks 11 and 15), turning lock contention into an explicit queue with its own admission policy.
5. Reduce the population: waiting room or lottery, so only a bounded number of buyers reach the reserve call.

Follow-ups. How do you see it? `bash scripts/db.sh locks` for ungranted row locks, `pg_stat_activity` wait events (`transactionid` or `tuple`, verify), and the pool `active` count matching the lane size while throughput is flat. What would change the design? A single SKU with 1,000,000 units and thousands of reserves per second calls for sharded counters; 3 units does not.

Trade-offs and traps. Do not propose Redis `DECR` as the answer without the loss story: a counter in a cache is not durable authority and can disagree with the database after a failure (D1). Evidence here: S02-01, `AtomicCheckoutTest.tenShoppersAndStockThreeGiveExactlyThreeReservationsAndSevenOutOfStock`, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

### Q29. "We will get a billion requests per minute during the drop." Reason about it. (A)

Answer. Convert, then find where it cannot go.
- 1,000,000,000 / 60 = about 16.7 million requests per second (ILLUSTRATIVE arithmetic).
- Edge bandwidth: at 1 KB per response, about 16.7 GB per second, about 133 gigabits per second, before TLS or headers. No single machine and no single small cluster serves that; it needs a CDN or edge tier serving cached or static content, which is the only tier that can absorb it.
- Database connections via Little's Law: if each request held a connection for 0.5 ms (a read, ASSUMPTION), `L = 16.7e6 * 0.0005 = 8,333` concurrent connections; for a 2 ms write transaction, about 33,000. PostgreSQL in this lab allows 100 (`max_connections=100` in `compose.yaml`); even a large instance with a pooler is orders of magnitude below. The database cannot see this traffic.
- Hot row: whatever arrives, at most about 1 / (lock hold) successful reserves per second on one SKU (Q28), and only `stock` of them can succeed, three here.
- Application tier: 16.7M requests per second at, say, 5,000 per second per instance (ASSUMPTION) is 3,300 instances.

So the question is not "how big a database" but "how few requests may reach it". The architecture is layers of rejection: CDN and edge cache for product pages, a sold-out flag and rate limits at the edge (429 per client, here legitimately), a waiting room or lottery that admits a bounded number of buyers, admission lanes and a small pool at the service (this week), and the conditional UPDATE as the final authority. Almost all of the billion are bots, refreshes and browsers: reads, cacheable. Week 13 (caches), Week 14 (replicas and sharding), Week 15 (capacity model) host the real solution; this week's contribution is the bottom of the stack and the arithmetic that shows why it is the bottom.

Follow-ups. What does this lab prove? Nothing about a billion; it shows the mechanism (bounded admission, small pool, atomic update) that must exist at the bottom of any such stack, with at most 200 virtual users locally. What would you ask first? Is the figure requests or unique users, how many are reads, what is the real stock, what is the acceptable rejection rate.

Trade-offs and traps. Never size a system from a headline number without a read/write split. Evidence here: [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) sections 3, 4 and 7, [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md).

### Q30. "The customer paid, but the reservation had expired. Who loses?" (A)

Answer. In the code as written the customer can lose, and that is a known gap. `ConfirmService.doConfirm` reads the reservation, calls `SimulatedPayment.authorise` (it never checks the deadline first), and only then runs the guarded confirm UPDATE (`status = 'RESERVED' AND expires_at > :now`). If the sweep or the deadline got there first, the UPDATE changes zero rows and the API answers 409 `reservation_expired`, but the simulated authorisation has already happened, and there is no void, no refund call and no payments table (17 section 8 item 31, scope; item 34 records the same hazard, and that a simulated decline can even win over 409 for an already expired reservation because only existence is checked first). With a real provider that is an authorised charge with no goods.

Better ordering and options:
1. Check the guard first, cheaply, then authorise; the check narrows the window but cannot close it.
2. Authorise (hold funds), then guarded confirm, then capture on success or void on failure. A void is an extra call that must itself be idempotent and retried until acknowledged.
3. Make the payment provider the source of truth with idempotent webhooks, a reconciliation job that finds authorised-but-expired reservations, and a refund policy.
4. Extend the reservation while a payment is in flight (a lease renewal when the payment starts), with a maximum.
5. A grace period: the confirm guard allows `expires_at + grace` and the sweep waits the same grace, so a payment started before the deadline can finish; costs holding stock longer.

Owner of the decision: product, finance and support together ([15-LEADERSHIP.md](15-LEADERSHIP.md) section 2).

Follow-ups. Does the idempotency key help? Only for the reserve call; confirm needs its own idempotency (the reservation id plays that role for state, a payment reference for the provider). How would you test it? A test that advances the `MutableClock` between authorise and confirm; the simulated payment is a pure function, so a spy can record that a void was requested.

Trade-offs and traps. Honesty: say plainly that the lab simulates payment and has this gap. Evidence here: `ConfirmService`, `ExpiryTest.confirmAfterTheSweepGives409ReservationExpired`, ADR-015, [adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md](adr/ADR-006-expiry-by-guarded-updates-with-injected-clock.md).

### Q31. You will run twelve replicas of this service. What breaks first? (A)

Answer. The connection budget. Each replica has a pool of 10 (plus the expiry worker, outside the lanes). Twelve replicas can open 120 connections against a database configured with `max_connections=100`, of which a few are reserved for superusers (`superuser_reserved_connections`, default 3, verify) and some are used by monitoring and migrations: `R * P + administrative headroom <= max_connections`. ILLUSTRATIVE: with P = 10, R <= 9 at 97 usable connections. Past that, new replicas fail to start their pool (`initialization-fail-timeout` is 10 s) or ordinary statements fail with "too many clients".

Options: (1) smaller pools per replica (the Little's Law need of a checkout path is a few connections, Q13); (2) a connection pooler between the application and PostgreSQL (PgBouncer, or RDS Proxy on AWS) in transaction pooling mode, which multiplexes many client connections onto few server connections but changes session-level behaviour (`SET LOCAL` is fine inside a transaction; session `SET`, advisory locks and prepared statement behaviour need care; verify per pooler); (3) a larger database, which raises limits and cost; (4) fewer, bigger replicas.

Other things that change with replicas: the injected clock skews between replicas (Q17); the expiry worker runs on every replica, which is safe because of the guarded updates but wasteful (leader election or a scheduled single runner, or let it be, since overlapping sweepers are safe); the admission lanes are per replica (4 permits each means 48 concurrent checkouts across twelve, not 4); in-memory counters in `/admin/stats` are per replica; rolling deployments mean old and new code run together, so the schema and the idempotency semantics must be compatible both ways ([21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

Follow-ups. How do you protect the database during a deploy? Stagger replica start, readiness gating (the pool must initialise before traffic), and a hard cap on total connections enforced at the proxy. What does RDS Proxy not fix? A hot row and a slow query: it protects connection counts, not lock contention or hold time.

Trade-offs and traps. Do not scale replicas to fix a database-bound bottleneck: each new replica adds connections and contention. Evidence here: [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 4, ADR-008.

### Q32. "The database is slow. Raise the Tomcat threads to 1000 and the pool to 100." Respond. (T)

Answer. First ask what is slow: a slow query (index, plan: `bash scripts/db.sh plan`), a lock wait (`db.sh locks`), a held connection (`db.sh activity`), or a saturated pool (`/admin/stats` `pending`). The proposal treats every slowness as "not enough capacity" and spends the safety margins.

What would happen, PREDICTED from the model: 1000 threads and a pool of 100 let ten times more requests reach a database that was already slow. If the cause is a hot row or a slow query, W rises further as concurrency rises, so `N / W` does not improve (Q14); the extra threads queue on locks instead of in the pool, each pinning memory and a PostgreSQL backend; the admission lanes (which are the real protection) are still 4 permits per lane, so the larger pool is not even used unless the lanes are widened too; `max_connections=100` means a pool of 100 on one replica consumes the entire database. S02-06 shows the safe direction (small pools, bounded waits) and S02-07 shows what unbounded queueing does to tail latency and to checkout.

The sound response: reproduce on a small scale (pool 2 and `/lab/hold` reproduce saturation without large load), find the cause, shorten W or cap demand, then resize with arithmetic and verify with the same load. If capacity is genuinely short, scale the database (vertically, or add read replicas for reads, Week 14), not the thread count.

Follow-ups. When is raising threads right? When the thread pool, not the database, is the limiting resource and the database is idle (low `pending`, low database CPU, requests parked in Tomcat's queue); verify with a thread dump and the pool gauges.

Trade-offs and traps. A change that cannot be undone quickly during an incident is a gamble; make capacity changes one at a time with a measured expectation. Evidence here: S02-06, S02-07, [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md).

---

## Part E - Senior-architect defence questions

These five are asked by a sceptical reviewer who has read the ADRs. Answer in 90 seconds, then name the evidence and the condition that would change your mind.

### D1. "Why not a Redis counter in front, or a Kafka queue, for a flash sale?" (A)

Answer. For ten buyers and three phones, PostgreSQL alone is the correct system: the invariant is a single-row inequality, the atomic conditional UPDATE enforces it durably, and one transaction commits the stock change, the reservation and the audit event together. A Redis `DECR` is faster but is not the authority: after a failover or eviction it can disagree with the database, you must reconcile, and you still need the database write. A Kafka queue in front turns a synchronous "yes or no" into an asynchronous "we got your request", which changes the product (the customer must be notified later), adds an outbox and consumer idempotency, and does not remove the single-row serialisation downstream. Both belong where the measured bottleneck says so: a Redis sold-out flag to shed reads once stock is zero, a queue when the write rate exceeds the hot-row ceiling (Q28) or when decoupling matters. Quantified: about 500 transactions per second per SKU under the stated assumptions is far above what ten buyers need. Reversal condition: sustained reserve attempts above roughly 60 percent of the measured single-row ceiling, or a requirement to accept requests while the database is down. Evidence: ADR-003, [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md) sections 3.3 and 3.4. Honest gap: the ceiling is arithmetic from ASSUMPTION values, not a measurement.

### D2. "Your repository contains a deliberately broken checkout. Why ship a bug?" (A)

Answer. A correct implementation alone teaches nothing: a sequential test passes on both versions. The flawed `UnsafeCheckoutStrategy` is a controlled baseline so that the failure mode is observable and the correct design is justified by evidence rather than by assertion. It is fenced in four ways: it cannot be selected unless `phonerush.lab.enabled=true` (the application refuses to start otherwise, `SecureDefaultsTest.theUnsafeCheckoutIsRefusedWithoutLabModeButAcceptedWithIt`); it runs only as a separate instance on port 20203 in its own schema `baseline`, never touching the main schema; its stock events carry a distinct reason `UNSAFE_RESERVE`; and its race is probabilistic, so the scenario reports `baseline_race_observed` instead of pretending determinism (17 section 8 item 25). Cost: one class and one config branch. Risk: someone enables it in production by copying a config; mitigated by the startup refusal and the loopback binding. Reversal condition: if the baseline ever shares a schema or the guard is removed, delete the class and keep only the documented failure trace. Evidence: ADR-003, S02-03, `UnsafeCheckoutTest`.

### D3. "Why an application clock instead of the database's time?" (A)

Answer. Determinism of tests and clarity of time at the price of skew risk between replicas (Q17). The lab runs one instance, where skew does not exist; the cost appears when replicas multiply. The decision is reversible cheaply: expiry and confirm take `Instant now` as a parameter, so supplying the database's `now()` is a change at the call site and the `Clock` bean. Quantified: a 2 s skew with a 120 s TTL changes the effective TTL by under 2 percent, but at the boundary it produces wrong winners for a confirm racing the sweep, which the guarded updates keep consistent (never both) but not fair (ILLUSTRATIVE). Reversal condition: a second replica, or NTP drift alarms. Evidence: ADR-006, `ExpiryTest`; known limitation 17 section 8 item 27.

### D4. "You are rejecting paying customers on purpose. Defend that." (A)

Answer. Under overload every system rejects someone; the choice is whether it rejects explicitly and early or implicitly and late. Without admission control (unbounded mode) 100 users queue on a pool whose ceiling is `N / W`; many wait the full connection timeout, answers arrive after the user gave up, and checkout competes with browsing for the same connections. With bounded lanes the excess is refused in milliseconds with `Retry-After`, the admitted work completes at normal latency, and checkout has its own protected permits, so the people trying to pay keep working while the browsers get 503. S02-07 is the experiment (PREDICTED, not run). The business question is who to shed first: reads before checkout, bots before humans (identity is not available at this layer; a gateway rate limit would do it, 429). Cost: some legitimate readers see a retry message. Reversal condition: lane limits that reject at under about 60 percent of measured database capacity (limits set too low) or a capacity upgrade that makes the lanes redundant; retune with measurement, not removal. Evidence: ADR-010, `ReadLaneSheddingTest`, S02-07.

### D5. "A static admin token, unauthenticated lab endpoints and database passwords visible in `docker inspect`: is that acceptable?" (A)

Answer. For a laptop-local, loopback-only teaching lab, with the limits stated, yes; for anything else, no. Controls actually present: everything binds to 127.0.0.1; the admin token and both database passwords are generated randomly per run into `.run/` (mode 600) and passed only through environment variables or curl's stdin configuration, never argv; the token comparison is constant time; admin answers 503 while no token is configured and 401 for a wrong one; lab endpoints return 404 unless lab mode is on and are capped at 5 s; actuator exposes only `health` and `metrics`; the application role is not a superuser. Residual risks stated, not hidden: anyone who can run `docker inspect` or `ps eww` locally can read the container environment; there is no rate limit on token guesses (17 section 8 item 17); lab endpoints have no token and can hold a Tomcat thread for up to 5 s; JSON bodies are not size-capped (item 16); JFR files and heap dumps can contain the environment. Production replacement: a secret store with workload identity, an identity-aware gateway in front of admin, network policy, and no lab code in the image ([14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md)). Reversal condition: any non-loopback exposure or any shared machine. Evidence: ADR-013, ADR-014, [12-SECURITY.md](12-SECURITY.md), `SecureDefaultsTest`, `AdminApiTest.theTokenIsNeverEchoedInAnyResponseBodyOrHeader`.
