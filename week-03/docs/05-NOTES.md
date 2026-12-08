# 05 - Study Notes (Week 03, PocketBank)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is labelled PREDICTED
(derived from stated assumptions or from reading the code), ILLUSTRATIVE (a worked example), ASSUMPTION (an input you must defend and
replace by a measured value), ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document; the measurement tables of
[11-PERFORMANCE.md](11-PERFORMANCE.md) and the blank tables of [07-CONFIGURATION.md](07-CONFIGURATION.md) are blank on purpose. The
whole MongoDB variant (`--persistence mongo`) is UNVERIFIED wherever it is mentioned.

These notes are for revision. They do not repeat the diagrams of [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of
[04-CONCEPTS.md](04-CONCEPTS.md) or the file-by-file tour of [06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give you compact mental
models, formulas you can recompute by hand, worked examples with the PocketBank numbers, decision rules, a production checklist,
anti-patterns, a failure-mode cheat sheet, a revision summary and a glossary. The reusable capacity formulas live in
[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (Little's Law, connection budget, hot SKU, hold time versus
pool bound); this document applies them to one small bank. Week 02 did admission lanes, deadlines and virtual threads: this week deliberately
runs on platform threads (`spring.threads.virtual.enabled=false`) so that the pool and the row lock are the only things being compared.

Contents: 1 Mental models, 2 Formulas, 3 Worked examples, 4 Decision rules for concurrency control, 5 Timeouts and retries as a system,
6 Production checklist, 7 Anti-patterns, 8 Failure-mode cheat sheet, 9 What this week does not teach, 10 Revision summary, 11 Glossary.

Every input marked ASSUMPTION is an assumption of this curriculum, not a fact about any real bank, database or laptop. Money is a `long` of
minor units (paise): INR 10,000.00 = `1000000`, the standard transfer INR 500.00 = `50000`, the total over the two fixture accounts is
`2000000` and never changes (INV-TOTAL).

---

## 1. Mental models

### 1.1 The database is a turnstile with N arms

The Hikari pool (10 connections by default) is a turnstile with 10 arms. A transfer pushes through an arm, stays inside for its whole
transaction (hold time W) and only then lets the next person in. Threads, retries, browser tabs and the isolation probe (which takes two
arms for its whole run) all queue at the same arms. Database-side capacity is therefore N / W transactions per second whatever the number of
Tomcat threads (200 platform threads by default). A request that waits more than 1000 ms (`connection-timeout`) for an arm is told 503
`db_busy`: a fast no instead of an unbounded queue.

### 1.2 Little's Law is a bathtub

The water level (L, transfers inside the system) equals the tap rate (lambda) times the time a drop stays in the tub (W). With a fixed drain
(the pool, or the row lock) a higher tap rate does not raise throughput; it raises the level, and a rising level is latency. Measure any two
of L, lambda and W and the third follows in a stable system.

### 1.3 The conditional UPDATE is a vending-machine slot

The machine does not let you look at the shelf and take a can a moment later: check and take are one motion.
`UPDATE accounts SET balance_minor = balance_minor - :amount, version = version + 1, updated_at = :now WHERE id = :id AND balance_minor >= :amount RETURNING balance_minor`
takes the row lock, tests the condition against the current committed value and writes, as one statement. Zero rows back means "not enough
money" (or "no such account"), and the second leg never runs. The flawed baseline (`UNSAFE_READ_MODIFY_WRITE`) reads the shelf, thinks in
Java and writes an ABSOLUTE number later; between the look and the write another transfer can change the row, and a stale number is still a
legal number, so no CHECK constraint can catch it. Only reconciliation notices.

### 1.4 A transfer is two keys on a hook: always pick them up in alphabetical order

A transfer needs the row lock of the source and of the target for its whole transaction. If everybody picks up the smaller account id first
(`LockOrder.ID`, the default), nobody can hold one key while waiting for the other that somebody holds while waiting for the first: the
wait-for graph cannot contain a cycle. The cost is none; the benefit is that the deadlock of two opposite transfers (A to B and B to A)
cannot happen. In SQL the order is made explicit with `ORDER BY id COLLATE "C"` so that SQL and Java (`String.compareTo`) agree on "smaller".

### 1.5 A deadlock is two people each holding one key and reaching for the other's

With `LockOrder.REQUEST` (lab only) the transfer locks `from` first, then `to`. Two opposite transfers started together each hold one row
and wait for the other. PostgreSQL does not notice at once: a backend that waits for a lock sleeps for `deadlock_timeout` (500 ms in this
Compose file, 1 s by default) and only then looks for a cycle. It then aborts ONE victim with SQLSTATE 40P01; the other proceeds. The
service maps 40P01 to `RetryableTransferException(DEADLOCK)`, sleeps a jittered backoff and runs the victim again; this time nobody holds
the other key, so both transfers end committed, the victim with `attempts` of at least 2.

### 1.6 Optimistic locking is a notice board with a version number

The optimistic strategy takes no lock while it reads. It remembers the version, decides in Java and writes with
`WHERE id = :id AND version = :v`. Zero rows means "somebody else wrote since I looked": the transaction rolls back and the service tries
again from the start. It is cheap when conflicts are rare (no lock held while reading and thinking) and a retry storm when they are common:
on one hot row every round lets exactly one writer win and sends all the others around again (section 2.10).

### 1.7 MVCC is a photograph; the isolation level says when it is taken

PostgreSQL readers never block writers: each statement or transaction sees a snapshot. At `READ_COMMITTED` (default) a NEW snapshot is taken
for every statement, so two reads in one transaction can differ (non-repeatable read). At `REPEATABLE_READ` one snapshot is taken at the
first statement and kept (PostgreSQL's REPEATABLE READ is snapshot isolation, so it prevents the non-repeatable read and, as a bonus, makes a
second writer of a row that changed since the snapshot fail with 40001). At `SERIALIZABLE` PostgreSQL additionally tracks read-write
dependencies and aborts a transaction (40001) when it detects a dangerous structure. Higher levels buy fewer anomalies and pay with aborts
that the application MUST retry: that is why the retry loop exists in `TransferService` and not inside any engine.

### 1.8 Write skew is two doctors going off call at the same time

Rule: "at least one doctor on call" (here: the SUM of `lab_joint` must stay >= 0). Both read the sum (200), both see that taking 150 is safe,
each updates a DIFFERENT row, both commit: the sum is -100. No row was updated twice, so snapshot isolation (REPEATABLE READ) sees no
conflict. Only SERIALIZABLE notices that each transaction read what the other wrote and aborts one. A conditional UPDATE on ONE row cannot
help, because the rule spans two rows; the remedies are SERIALIZABLE plus retry, or locking both rows (`SELECT ... FOR UPDATE` on the set).

### 1.9 The ledger is the receipt roll; the balance is the running total

`ledger_entries` is the source of truth: append-only lines (DEBIT then CREDIT per transfer, each with `balance_after_minor`).
`accounts.balance_minor` is a projection of it, maintained in the same transaction. They must agree: `opening + sum(CREDIT) - sum(DEBIT) =
balance` (INV-LEDGER). Nothing in the schema enforces that agreement (item 12): a code path that forgets the ledger insert breaks it and only
the reconciliation endpoint (or `db.sh invariants`) notices. The append-only trigger is a guard (UPDATE and DELETE raise P0001), not an
audit-grade control: TRUNCATE is not blocked and the owner role can drop the trigger (item 11).

### 1.10 The idempotency key is a cloakroom ticket

The ticket proves "this is the same coat" however many times it is handed in. The first presentation creates the transfer; every later
presentation with the SAME from, to and amount returns the same transfer (`replayed:true`, HTTP 200) without moving money again; another
person's ticket (same key, different from, to or amount) is refused with 422 `idempotency_key_reused`. The unique constraint
`transfers_idempotency_key_key` is the single hook: two requests hanging the same key at the same instant cannot both succeed, and the
loser is turned into a replay by re-reading in a NEW transaction (the failed one is aborted). A client retry after a timeout or `503 try_again`
is safe only with the same key (item 18).

### 1.11 Full jitter is a crowd leaving a door at random moments

If every loser of a conflict waits the same time, they collide again together. Full jitter waits a uniform random time in
`[0, min(max, base * 2^(attempt-1))]`: the whole interval is randomised, which spreads the retries apart and is what breaks a retry storm on
a hot row. Only `RetryableTransferException` is retried (serialization failure, deadlock victim, stale version, lock timeout, Mongo transient
label); a business error (422, 404), an injected failure and an unknown exception are final.

### 1.12 Reconciliation is the auditor's recount

The total alone is not enough. A silent move of money between two balances without a ledger line keeps INV-TOTAL but breaks INV-LEDGER for
both accounts; a lost update on a same-direction pair can keep the total and still break both accounts (section 3.2). The auditor recounts
four things: the grand total (INV-TOTAL), every account against its ledger lines (INV-LEDGER), every transfer against exactly one DEBIT and one
CREDIT of its amount (INV-PAIRED) and the non-negative balance (INV-NONNEG, also a CHECK). The endpoint runs in ONE read-only REPEATABLE READ
transaction so that all its statements share one snapshot: at READ COMMITTED the auditor could report a false mismatch while transfers run.

### 1.13 JDBC versus JPA: the same SQL, a different amount of hidden work

The primary adapter writes every statement by hand through `JdbcClient` inside a `TransactionTemplate` (seven statements per uncontended CONDITIONAL_UPDATE transfer plus the commit).
The comparison adapter uses a plain `EntityManager`: the conditional update is a native statement, but the pessimistic path is two
`em.find(..., PESSIMISTIC_WRITE)` calls (two statements instead of one ordered statement), the optimistic path is Hibernate's own
`version` predicate and `flush`, and the idempotency pre-check runs in its own short read-only transaction (a second connection checkout)
before the main transaction. The contract (status codes, invariants) is identical; the statement count is the difference S03-11 reports.

### 1.14 The MongoDB variant: the comparison is about transaction scope, retries and modelling cost (UNVERIFIED)

MongoDB 7 has multi-document transactions (on a replica set). Nothing here claims otherwise. What changes is the shape: no row locks and no
per-transaction isolation choice (snapshot read concern, majority write concern), conflicts are detected by the server as WriteConflict and
surface as a transient error, there is no foreign key or CHECK constraint to lean on (reconciliation computes the invariants in Java), and the
ledger id comes from ONE counter document that every transaction increments: a global hot spot that makes concurrent Mongo transfers retry
heavily (item 51). The deliberately non-transactional lab mode (two independent writes, no session) shows what a partial failure leaves
behind. All of it is UNVERIFIED until checks C-13 and C-14 run.

### 1.15 Layered limits are nested funnels

A request passes Tomcat (200 threads, accept queue 100), Hikari (10 connections, 1 s wait), PostgreSQL's row locks (`lock_timeout` 3 s) and
statements (`statement_timeout` 5 s), and the Spring transaction timeout (5 s). The narrowest funnel sets throughput; the others decide where
the queue forms and how it is cut. The pool also bounds the lock queue: at most N sessions can wait on one row lock because a session that
waits on a lock is a session holding a connection (section 2.4).

### 1.16 One wall clock

Timestamps (`created_at`, `updated_at`, ledger times) come from the injected `Clock` (`Clock.systemUTC()`), not from SQL `now()`. One clock
makes tests controllable; the price is that several application instances with skewed clocks would stamp rows inconsistently. Only one
instance runs in this lab.

---

## 2. Formulas

Units: lambda and X in transfers per second, W, T and S in seconds (milliseconds in the tables), N dimensionless. Every table value is
ILLUSTRATIVE and derived by hand from the stated ASSUMPTION; none was measured.

### 2.1 Little's Law

```
L = lambda * W
```

L is the average number of transfers in the system, lambda the average arrival (= throughput) rate in a stable system, W the average time in
the system. It holds for the whole system and for any part: the pool (L = active connections), the row-lock queue (L = sessions waiting), the
waiting room before the pool (L = threads waiting for a connection). For a closed test with N virtual users and zero think time
(`LoadGenerator --users N`, `TransferClient --concurrency C`): X = N / R. With N = 100 and a ceiling of X = 250 transfers per second,
R = 100 / 250 = 0.4 s (ILLUSTRATIVE). When the server sheds, R falls and the generator's `throughput_rps` is dominated by fast 503 answers,
because it counts any HTTP status.

### 2.2 Pool throughput bound

```
X_max = N / W            (N connections, each busy W seconds per transfer)
```

W is the time a connection is checked out for one transfer: the transaction plus the client round trips inside it, INCLUDING any time spent
waiting for a row lock. ILLUSTRATIVE table (ASSUMPTION: W is the whole checkout time):

| Pool N | W = 5 ms | W = 10 ms | W = 20 ms | W = 50 ms | W = 200 ms (`gapMs=200`) |
|---|---|---|---|---|---|
| 3 (S03-10 part B) | 600 / s | 300 / s | 150 / s | 60 / s | 15 / s |
| 10 (default) | 2000 / s | 1000 / s | 500 / s | 200 / s | 50 / s |
| 50 (largest `--pool`) | 10000 / s | 5000 / s | 2500 / s | 1000 / s | 250 / s |

Rows above a few hundred per second on a laptop are theoretical: PostgreSQL CPU, the WAL flush at every commit and the single-process load
generator limit first (ESTIMATE; measure before believing any of them).

### 2.3 Pool size needed for a target rate

```
N >= X_target * W          (round up; add headroom for bursts)
```

ILLUSTRATIVE: X = 800 / s with W = 10 ms gives N >= 8 (10 gives 20 percent headroom). X = 2000 / s with W = 5 ms gives N >= 10. A pool larger
than this does not add capacity; it adds sessions that can queue on the same row lock (section 2.4) and connections the server must serve
(section 2.6).

### 2.4 Hot-row ceiling (why a bigger pool or more threads does not help one account)

A transfer takes the row lock of an account with its first UPDATE (or FOR UPDATE) and holds it until COMMIT. For one account the
transactions therefore run one after another on that row:

```
X_hot <= 1 / T_lock          T_lock = time from the first lock of the row to the commit (the lock hold)
W_lock_wait_max ~ (N_pool - 1) * T_lock          at most N-1 other sessions can be queued on the row
```

ILLUSTRATIVE (ASSUMPTION: the transfer is five statements after the first lock plus a commit with a WAL flush):

| T_lock | X_hot = 1 / T_lock | Max lock wait with pool 10 | Max lock wait with pool 50 |
|---|---|---|---|
| 2 ms | 500 / s | 18 ms | 98 ms |
| 4 ms | 250 / s | 36 ms | 196 ms |
| 12 ms | 83 / s | 108 ms | 588 ms |
| 50 ms | 20 / s | 450 ms | 2450 ms |
| 200 ms (`gapMs=200`, locks held during the gap) | 5 / s | 1800 ms | 9800 ms |

Two transfers on the same two accounts (`ACC-A`, `ACC-B`) serialise on BOTH rows: the whole two-account system is limited to about 1 / T_lock.
A transfer holds TWO locks, so a "hot" merchant or fee account that receives every transfer is the worst case: every transfer in the bank
serialises on its row, whatever the pool size or the number of accounts. With many accounts and random pairs, disjoint pairs run in
parallel and the pool bound (section 2.2) dominates instead (S03-07 low contention).

The last column shows the mechanism by which a bigger pool makes saturation WORSE: with pool 50 and a 200 ms hold, the 50th session waits
49 x 200 ms = 9.8 s, longer than `lock_timeout` (3 s), so waiters start failing with 55P03 (retried, then 503 `try_again`) while the same load
on pool 10 waits at most 1.8 s. Every session that waits on a lock is a connection the pool cannot lend to a reader that never touches the hot
row (it is "active"), so unrelated requests start to see `db_busy`. Mitigations are design changes, not tuning (design text only, not built here):
split the hot balance into sub-accounts, append to the ledger only and project the balance asynchronously, batch many credits into one update,
or queue in front of the hot account. Replicas and sharding do not help one row (CAPACITY_MODEL, hot SKU case).

### 2.5 Capacity is the minimum of the layers

```
X_max = min( threads_tomcat / W_total,          Tomcat (200 platform threads)
             N_pool / W_db,                     Hikari pool (10)
             1 / T_lock   (per hot account),    row lock
             CPU_db / cpu_per_transfer )        database CPU and WAL flush
```

With the defaults and W_db = 10 ms, T_lock = 4 ms: pool 10 / 0.010 = 1000 / s, hot row 250 / s. For ONE hot account the row lock is the
narrowest funnel; for random pairs over 20 accounts the pool is (or the CPU, which is not modelled). Always compute all of them before
tuning one.

### 2.6 Connection budget

```
replicas * pool_per_replica + admin_headroom <= max_connections - superuser_reserved
```

`max_connections = 100` (`compose.yaml`); PostgreSQL keeps 3 for superusers by default (`superuser_reserved_connections`, UNVERIFIED on the
image), so 97 are usable. ASSUMPTION for this laptop: one application (pool 10, `minimum-idle` equals the maximum so 10 stay open even when
idle), the automated tests (the shared context pool of 10 plus one `@DirtiesContext` class pool of 10; the startup tests open and close more),
two or three `psql` sessions from `db.sh` and the isolation probe (2 connections taken out of the pool, not extra ones). 10 + 20 + 3 = 33 of 97.
`start.sh --pool` is limited to 1..50 for exactly this reason. In `--persistence mongo` mode the PostgreSQL pool still exists (the schema is
initialised and the datasource starts), so 10 PostgreSQL connections stay open next to the Mongo driver's own pool (driver default, not tuned
here, UNVERIFIED). Ten replicas of pool 10 would use the whole budget; put a pooler in front before adding replicas (later weeks).

### 2.7 Lock wait versus lock_timeout versus deadlock_timeout versus statement_timeout versus transaction timeout

Five different clocks run on one transfer. They are easy to confuse because all of them end in "timeout" and some end in the same HTTP status.

| Name | Where it is set | Default here | What it limits | What it does when it fires | Result at the API |
|---|---|---|---|---|---|
| Lock wait | not a setting: the phenomenon of a statement blocked behind another transaction's row lock | unbounded by itself | time a statement waits for a row lock | nothing, until one of the limits below or the holder commits | none (latency grows) |
| `deadlock_timeout` | PostgreSQL server (`compose.yaml`: `-c deadlock_timeout=500ms`; image default 1 s) | 500 ms | how long a blocked backend waits BEFORE it checks for a deadlock cycle; with `log_lock_waits=on` also the threshold for logging a lock wait | if a cycle exists: abort one victim with 40P01; if not: keep waiting | 40P01 is retried (`deadlocks` counter); exhausted: 503 `try_again` |
| `lock_timeout` | connection init SQL: `SET lock_timeout = 3000` | 3000 ms | the maximum wait for ONE lock (no cycle needed) | ERROR 55P03 `lock_not_available` | retried as `LOCK_TIMEOUT`; exhausted: 503 `try_again` |
| `statement_timeout` | connection init SQL: `SET statement_timeout = 5000` | 5000 ms | the run time of ONE statement, lock waits inside it included | cancels the statement: 57014 | 504 `deadline_exceeded` (not retried) |
| Transaction timeout | `TransactionTemplate.setTimeout(5)` from `pocketbank.transaction-timeout-seconds` | 5 s | one transfer ATTEMPT (all statements together) | Spring marks the transaction timed out; it also hands the REMAINING time to each statement as its query timeout, which overrides the session's `statement_timeout` (item 3) | `TransactionTimedOutException` or 57014: 504 `deadline_exceeded` |
| Hikari `connection-timeout` | `spring.datasource.hikari.connection-timeout` | 1000 ms | the wait for a free pooled connection | `SQLTransientConnectionException` | 503 `db_busy` (not retried), `Retry-After: 1` |

Ordering rules that follow (all PREDICTED from the settings; the interplay with Spring's query-timeout handoff is check C-20):

1. `deadlock_timeout` (0.5 s) < `lock_timeout` (3 s) < `statement_timeout` (5 s) = transaction timeout (5 s). A pure lock wait therefore ends in 55P03 at 3 s
   (retried), well before the 5 s limits; a true deadlock ends at about 0.5 s with 40P01 (retried). A runaway statement ends at 5 s with 504.
2. `deadlock_timeout` is NOT a cap on lock waits. Without a cycle a waiter simply keeps waiting (and, with `log_lock_waits=on`, one log line
   is written after 0.5 s in `docker logs pocketbank-w03-db`).
3. `gapMs` (0..2000) holds locks for at most 2 s, which is shorter than `lock_timeout`; the FIRST waiter behind a 2 s gap waits about 2 s and
   succeeds, the second waiter would wait about 4 s and hit 55P03 (S03-10).
4. 503 comes from three different causes with three different meanings: `try_again` (retry budget used up, nothing moved, same key may be
   retried), `db_busy` (no connection in 1 s, or the Mongo server unreachable, or a lock failure that escaped the retry loop) and
   `admin_disabled` (no token configured). Clients must read the `error` field, not only the status (17 section 8 item 50).

### 2.8 Retry arithmetic

If every attempt fails independently with probability p and at most 5 attempts are made:

```
E[attempts]          = 1 + p + p^2 + p^3 + p^4 = (1 - p^5) / (1 - p)
P[request exhausted] = p^5        (the request answers 503 try_again, money did NOT move)
```

ILLUSTRATIVE (independence is an assumption; real conflicts are correlated):

| p (retryable failure per attempt) | E[attempts] | P[exhausted] = p^5 | Load multiplier on the database |
|---|---|---|---|
| 0.01 | 1.01 | 0.00000000 | 1.01 |
| 0.10 | 1.11 | 0.00001 | 1.11 |
| 0.30 | 1.43 | 0.00243 | 1.43 |
| 0.50 | 1.94 | 0.03125 | 1.94 |
| 0.70 | 2.77 | 0.16807 | 2.77 |
| 0.90 | 4.10 | 0.59049 | 4.10 |
| 1.00 (every attempt fails) | 5.00 | 1.00000 | 5.00 |

Consequences. (1) Retries add load exactly when the database is least able to take it; the multiplier is the argument for backoff with full
jitter and a bounded budget (5 attempts). (2) Retries multiply across layers: a client that retries 3 times on top of this service's 5 attempts can
reach the database 15 times for one click. (3) The idempotency key makes a retry SAFE but not CHEAP: every attempt still costs a connection and a
lock wait. (4) A client timeout leaves the outcome UNKNOWN (the server may still be executing the first attempt): the retry must reuse the same key.

### 2.9 Backoff ceilings and the worst-case time of one request

```
ceiling(a) = min(max_backoff, base * 2^(a-1))          a = the attempt that just failed, a = 1..4
wait(a)    = uniform random in [0, ceiling(a)]          (full jitter, inclusive)
```

With the defaults (base 10 ms, max 200 ms, 5 attempts so 4 waits):

| After failed attempt | 1 | 2 | 3 | 4 | (5: no wait, 503) | Sum of ceilings | Expected total wait (half of each) |
|---|---|---|---|---|---|---|---|
| ceiling | 10 ms | 20 ms | 40 ms | 80 ms | - | 150 ms | 75 ms |

(Attempt 5 would give 160 ms and attempt 6 onwards the 200 ms cap (320 ms capped); they are not reachable with 5 attempts because there is no wait after the last one, but the pure function is tested up to attempt 200.)
Worst case of one request, PREDICTED from the settings and not measured:

```
T_worst ~ max_attempts * T_attempt_max + sum(ceilings)
        = 5 * 5 s + 0.150 s ~ 25.2 s        if every attempt runs to the 5 s transaction timeout (but a timeout is 504 and NOT retried,
                                              so the realistic retry worst case is bounded by the lock_timeout: 5 * 3 s + 0.150 s ~ 15.2 s)
```

A rejected request (503 `try_again`) costs the time of its attempts, then a `Retry-After: 1` header. The 200 ms value is the cap of ONE wait; the
cumulative backoff with the defaults is at most 150 ms (10 + 20 + 40 + 80), as the `TransferService` Javadoc now states.

### 2.10 Optimistic retry storm on one hot row

k transfers start together on the same two accounts and all read version v0. Exactly one `UPDATE ... WHERE version = v0` finds its row
unchanged; the others wait for that row lock, re-check the predicate after the winner commits and match zero rows (VERSION_CONFLICT). Each
wave commits one and retries the rest, so in lock-step waves:

```
attempts_total ~ k + (k-1) + ... + 1 = k (k + 1) / 2        versus k attempts for CONDITIONAL_UPDATE or PESSIMISTIC
committed within 5 attempts <= 5 per synchronised wave      (the others answer 503 try_again once their 5 attempts are used)
```

ILLUSTRATIVE upper bound (lock-step; jitter spreads real retries, so real numbers are lower):

| k contenders | Optimistic attempts (upper bound) | Conditional update attempts | Ratio | Committed with max 5 attempts (lock-step) | 503 `try_again` (lock-step) |
|---|---|---|---|---|---|
| 5 | 15 | 5 | 3 | 5 | 0 |
| 10 | 55 | 10 | 5.5 | 5 | 5 |
| 50 | 1275 | 50 | 25.5 | 5 | 45 |

The conditional update and the pessimistic strategy never retry on a version: the row lock queues the writers and each waits its turn. That is why
`CONDITIONAL_UPDATE` is the default (ADR-005) and why S03-07 reports `retries`, `versionConflicts` and `exhausted` for the optimistic strategy
under low and high contention and puts no numeric limit on them.

### 2.11 Deadlock detection time

```
T_detect ~ gapMs + deadlock_timeout          (each side holds its first lock for gapMs, then waits for the other's)
```

ILLUSTRATIVE for S03-06 (`lockOrder=REQUEST`, `gapMs=200`): detection about 200 + 500 = 700 ms after the two requests start (1200 ms with the PostgreSQL
default of 1 s); the victim sleeps 0..10 ms and runs again (its second attempt again holds locks for the 200 ms gap, but the winner has committed, so there
is no cycle): total for the victim about 0.9 to 1.0 s with `attempts` of 2 (PREDICTED). With `--max-attempts 1` the victim answers 503 `try_again` at about
0.7 s and the same key succeeds afterwards (S03-06 part C). With `lockOrder=ID` there is no cycle, the `deadlocks` counter stays 0 and nothing is retried.

### 2.12 Lost update and money drift

For the flawed baseline (absolute writes computed from an earlier read):

```
same-direction pair (A to B twice, both read before either writes):
    expected balance(A) = opening - 2 * amount ; stored balance(A) = opening - amount ; one debit and one credit are lost
    INV-LEDGER broken for A and for B, INV-TOTAL still holds (the lost debit and the lost credit have the same size)
fan-out (B to A and B to C, both read B first):
    both write B = opening - amount, A = opening + amount, C = opening + amount
    total = 3 * opening + amount : money is CREATED, INV-TOTAL broken
fan-in (A to B and C to B):
    both write B = opening + amount: total = 3 * opening - amount : money is DESTROYED
```

Which of these happens depends on the interleaving, so the lost update is probabilistic without `gapMs` (item 14); the deterministic proof is the
barrier-based test (`UnsafeAndIsolationTest`), and `gapMs` widens the window until the loss is practically certain (label PREDICTED).

### 2.13 Reconciliation arithmetic

```
expected(account) = opening + sum(CREDIT amounts) - sum(DEBIT amounts)       ok(account) = (expected == balance)
INV-TOTAL         : sum(balance) == sum(opening)                             2000000 for the default fixture
INV-PAIRED        : every transfer has exactly one DEBIT and one CREDIT entry of its amount and exactly two entries
ledgerEntries     = 2 * committed transfers (replays write nothing)
```

ILLUSTRATIVE: after S03-01 (one transfer of 50000 from `ACC-A` to `ACC-B`): `ACC-A` balance 950000, credits 0, debits 50000, expected 950000;
`ACC-B` 1050000, credits 50000, debits 0, expected 1050000; `ledgerEntries` 2, `unpairedTransfers` 0, `ok` true. After S03-04 (30 concurrent
transfers of 50000 from an account holding 100000): exactly 2 commit (2 * 50000 = 100000), 28 answer 422, `ledgerEntries` 4.

### 2.14 Minor-unit arithmetic

`long` minor units: INR 1.00 = 100 paise. Maximum transfer `100000000` = INR 1,000,000.00. Maximum balance of a fixture account `100000000`;
20 accounts of that size sum to `2000000000`, far below the `long` limit (about 9.22 x 10^18), so no overflow can occur in the totals the
reconciliation computes. Floating point is forbidden because 0.1 + 0.2 is not 0.3 in binary: ADR-003.

### 2.15 Plan arithmetic (S03-09)

`plan_entries_*` hold 100000 rows over 1000 account ids (100 rows each, interleaved). For `WHERE account_id = 'PL-0007' ORDER BY id DESC LIMIT 20`:

| Table | Plan PREDICTED | Rows examined | Pages touched (ESTIMATE) |
|---|---|---|---|
| `plan_entries_noidx` | Seq Scan, top-N sort | all 100000; about 99900 removed by the filter | all heap pages: about 800 (a 64-byte row, about 120 rows per 8 KB page) |
| `plan_entries_idx` (index on `account_id, id DESC`) | Index Scan (or a Bitmap plan; the planner decides, check C-10) | about 20 index entries, 20 heap rows, no sort | about 20 heap pages plus a few index pages |

The ratio of pages is about 20 to 40 times in favour of the index (ESTIMATE). On this connection-bound system the cost that matters is W: every
millisecond a statement runs is a millisecond a pooled connection is not available, so a missing index lowers N / W for everybody.

### 2.16 Percentiles and the generator

`p95` and `p99` of `LoadGenerator` are nearest-rank percentiles over requests that received a response. The closed model (`--users`) hides overload
(offered load falls as the server slows); the open model (`--rate`) schedules arrivals regardless and measures from the INTENDED send time.
`percentiles_optimistic=true` is printed when drops, timeouts, connection errors or discarded samples exist (item 64). For a transfer workload prefer
`TransferClient`, which builds unique keys and the direction mix itself.

---

## 3. Worked examples

### 3.1 One healthy transfer, statement by statement (CONDITIONAL_UPDATE, ID order, READ COMMITTED)

`POST /transfers`, key `demo-key-0001`, `ACC-B` to `ACC-A`, 50000. `ACC-A` < `ACC-B`, so the lock order is A first, whatever the direction.

| Step | Statement (JDBC engine) | Row locks held afterwards |
|---|---|---|
| 0 | `BEGIN` (isolation READ COMMITTED, 5 s timeout) | - |
| 1 | `SELECT id, from_account, to_account, amount_minor FROM transfers WHERE idempotency_key = :key` (empty: new key) | - |
| 2 | `SELECT id FROM accounts WHERE id IN (:a, :b)` (both exist, else 404) | - |
| 3 | credit `ACC-A`: `UPDATE accounts SET balance_minor = balance_minor + :delta ... WHERE id = 'ACC-A' RETURNING balance_minor` (smaller id first, so the CREDIT leg runs first) | ACC-A |
| 4 | guarded debit `ACC-B`: `UPDATE ... balance_minor - :amount ... WHERE id = 'ACC-B' AND balance_minor >= :amount RETURNING balance_minor` | ACC-A, ACC-B |
| 5 | `INSERT INTO transfers ...` (unique index on `idempotency_key`; foreign keys check both accounts) | + the new transfer row |
| 6 | `INSERT INTO ledger_entries` DEBIT for `ACC-B`, then CREDIT for `ACC-A` | + two ledger rows |
| 7 | `COMMIT` (WAL flush) | all released |

T_lock is the time from step 3 to step 7: five statements and a commit. That interval, not the whole request, is what 1 / T_lock bounds. The response is 201 with
`replayed:false`, `attempts:1`, `fromBalanceMinor` and `toBalanceMinor` from the two `RETURNING` clauses.

### 3.2 Lost update at READ COMMITTED (S03-03 part A, UNSAFE_READ_MODIFY_WRITE, `gapMs` 200)

Two transfers A to B of 50000 with different keys, start together; both accounts at 1000000.

| Time | T1 | T2 |
|---|---|---|
| 0 ms | reads A = 1000000, B = 1000000 (no lock) | reads A = 1000000, B = 1000000 (no lock) |
| 0..200 ms | sleeps (gap) | sleeps (gap) |
| 200 ms | `SET balance_minor = 950000` on A (row locked), then B = 1050000, inserts transfer and ledger, COMMIT | `UPDATE A SET balance_minor = 950000` waits for T1's row lock |
| 201 ms | | lock released; the UPDATE re-checks `WHERE id = 'ACC-A'` (still true) and writes the ABSOLUTE 950000; B = 1050000; inserts; COMMIT |

Result: two committed transfers, two DEBIT lines of 50000 on `ACC-A`, but the balance fell only once: `ACC-A` stored 950000 versus expected 900000, `ACC-B`
stored 1050000 versus expected 1100000. The total is still 2000000 (`totalOk` true) but `ok` is false: the reconciliation points at both accounts.
At `REPEATABLE_READ` the second writer is aborted with 40001 when it tries to update a row that changed after its snapshot; the retry reads 950000/1050000 and
ends correct (`attempts` 2, retried by the service). At `SERIALIZABLE` the same.

### 3.3 Fan-out creates money

`ACC-A`, `ACC-B`, `ACC-C` at 1000000 each (`accounts=3`). T1 is B to A, T2 is B to C, 50000 each, both read B = 1000000 before either writes (unsafe strategy, gap 200).
Both write B = 950000 (absolute), A = 1050000, C = 1050000. Total = 950000 + 1050000 + 1050000 = 3050000 versus 3000000: 50000 created from nothing, INV-TOTAL and
INV-LEDGER broken. With `CONDITIONAL_UPDATE` the second debit waits for the first, re-reads 950000, writes 900000: total 3000000, `ok` true.

### 3.4 Opposite-direction deadlock (S03-06, `lockOrder=REQUEST`, `gapMs=200`)

| Time | T1: A to B | T2: B to A |
|---|---|---|
| 0 ms | UPDATE `ACC-A` (locks A) | UPDATE `ACC-B` (locks B) |
| 0..200 ms | gap | gap |
| 200 ms | UPDATE `ACC-B` waits for T2 | UPDATE `ACC-A` waits for T1 |
| about 700 ms | the first waiter's `deadlock_timeout` fires, it finds the cycle and aborts itself or the peer: one transaction gets 40P01 | the other proceeds, inserts, COMMIT |
| about 705 ms | the victim: `deadlocks` +1, `retries` +1, sleeps 0..10 ms, runs again | |
| about 0.9 to 1.0 s | the victim commits on attempt 2 | |

Evidence: `GET /admin/stats` shows `deadlocks` at least 1 and `retries` at least 1; one of the two responses reports `attempts` of 2; with `log_lock_waits=on` the
database log has a lock-wait line; both balances end at 1000000 and four ledger entries exist. With `lockOrder=ID` the same pair completes with `deadlocks` 0. Timing
dependent: a lucky schedule may not deadlock, so the scenario asserts the deterministic outcomes and only reports the deadlock (item 24).

### 3.5 One hot account at 10, 50, 100 and 200 virtual users (ILLUSTRATIVE, closed model, zero think time)

`X_hot = 1 / T_lock`, `R = N_users / X`, `W_db = N_pool / X` (while users >= pool), `connection wait = R - W_db`; `db_busy` appears when the connection wait exceeds the 1000 ms
`connection-timeout`. Pool 10.

| Users | T_lock = 4 ms: X = 250 / s: R | connection wait | T_lock = 12 ms: X = 83 / s: R | connection wait | Predicted outcome |
|---|---|---|---|---|---|
| 10 | 40 ms | 0 ms | 120 ms | 0 ms | all committed |
| 50 | 200 ms | 160 ms | 600 ms | 480 ms | all committed, latency grows |
| 100 | 400 ms | 360 ms | 1200 ms | 1080 ms | T = 12 ms: `db_busy` starts |
| 200 | 800 ms | 760 ms | 2400 ms | 2280 ms | T = 12 ms: most waiters `db_busy` |

Doubling the users never doubled the throughput; it only moved the queue from the row lock to the connection pool and then to `db_busy`. Never start above 200 users
locally (brief section 8).

### 3.6 A duplicate click versus a concurrent duplicate (INV-ONCE)

Sequential duplicate: the second request finds the key in step 1 and answers 200 `replayed:true` with the stored balances, writing nothing (`ledgerEntries` unchanged).
Concurrent duplicate: eight threads send the same key and body at the same instant. All pass step 1 (the key is not committed yet). They all run their updates; the unique index on
`idempotency_key` lets one INSERT win and makes the others wait for its commit and then fail with 23505. Because PostgreSQL has aborted that transaction, the engine
catches the violation OUTSIDE the template and re-reads the key in a NEW short transaction: the winner's transfer is returned as a replay (200). One more case: if the account
holds EXACTLY the amount (S03-04 style), a loser's guarded debit can match zero rows because the winner already spent it; the engine then also re-reads the key and answers
200 instead of 422 (17 section 8 item 25). Result: one 201, seven 200, money moved once.

### 3.7 Write skew (S03-08, `lab_joint` J1 = J2 = 100, rule sum >= 0)

T1 and T2 each read the sum (200), each sees 200 - 150 = 50 >= 0, T1 updates J1 to -50, T2 updates J2 to -50, both commit: sum -100. At READ COMMITTED and REPEATABLE READ the anomaly is
observed (different rows, no write-write conflict). At SERIALIZABLE one transaction is aborted with 40001 (`secondTransaction: aborted_40001`) and the final sum stays at 50 or above.
Non-repeatable read: T1 reads `ACC-A` twice while T2 commits 1 minor unit from `ACC-B` to `ACC-A`: the reads differ at READ COMMITTED, agree at REPEATABLE READ and SERIALIZABLE
(and every run leaves one extra 1-unit transfer behind, item 63).

### 3.8 Pool saturation with a tiny pool (S03-10 part B, pool 3, `gapMs` 2000)

Pool 3 and 8 concurrent transfers each holding connection and locks for the 2 s gap on the same accounts. Three connections are active, five requests wait for a connection. They wait at most
1 s and then answer 503 `db_busy` with `Retry-After: 1`; the transfer that holds the locks commits after about 2 s, then the next waiter gets a connection (PREDICTED). Of the three
connected sessions one holds the locks and two wait on the lock for about 2 s and 4 s: the second waiter exceeds the 3 s `lock_timeout` (55P03, retried). The point: with the pool exhausted by
transactions that wait on locks, even a read of `/accounts` can see `db_busy`. Recovery: when the load stops the pool returns to idle; check with `GET /admin/stats` (`pool.active` 0).

---

## 4. Decision rules for concurrency control

| Situation | Choose | Why | Watch for |
|---|---|---|---|
| Normal transfer, any contention | `CONDITIONAL_UPDATE` with `LockOrder.ID` (the default) | check and write are one statement under the row lock; no read-then-write window; no deadlock; no version retry | hot row ceiling 1 / T_lock |
| The decision needs several rows or complex Java logic | `PESSIMISTIC` (`SELECT ... ORDER BY id FOR UPDATE`) | take every lock first in id order, decide, then write | locks held while the code thinks; FOR UPDATE is stronger than the update needs (it also blocks other sessions' foreign-key checks on the row, UNVERIFIED depth: look at `db.sh locks` on the Mac) |
| Conflicts are rare and holding locks while thinking is expensive | `OPTIMISTIC` | no lock during the read phase | retry storm on a hot row (section 2.10); needs the retry loop |
| A rule spans rows that are not updated together (write skew) | `SERIALIZABLE` plus retry, or lock the whole set | snapshot isolation cannot see the dependency | 40001 aborts are normal and must be retried |
| A multi-statement read that must be consistent (reports, reconciliation) | one read-only `REPEATABLE_READ` transaction | one snapshot for all statements | long snapshots hold back vacuum; keep them short |
| Duplicate submissions possible | idempotency key + unique constraint + re-read on 23505 | exactly-once effect from at-least-once delivery | the key store never expires (item 18) |
| `READ_COMMITTED` versus higher for transfers | `READ_COMMITTED` for the correct strategies | the row lock and the guarded update already prevent lost updates | only the unsafe baseline needs higher levels to be safe |
| One account receives most transfers | redesign (split balances, ledger-only append plus asynchronous projection, batching) | no tuning removes a single-row ceiling | reconciliation complexity grows with the projection delay |
| JDBC versus JPA | JDBC for the money path (explicit SQL, one statement per decision); JPA for comparison | fewer hidden statements and clearer lock behaviour | ORM defaults (flush order, IDENTITY ids) change the statement count |
| MongoDB variant | only as a comparison (UNVERIFIED) | shows transaction scope, retries and the cost of modelling invariants without constraints | one counter document is a global hot spot (item 51) |

---

## 5. Timeouts and retries as a system

The numbers must nest, from the inside out:

```
deadlock_timeout 0.5 s  <  lock_timeout 3 s  <  statement_timeout 5 s  =  transaction timeout 5 s  <  Tomcat connection-timeout 10 s (reading the request)
Hikari connection-timeout 1 s (waiting for a connection, separate and not retried)
retry: 5 attempts, full-jitter backoff 10..200 ms between them, only retryable kinds
```

Rules that follow: (1) the innermost wait must be the shortest so that the layer that knows most (PostgreSQL) reports first. (2) A timeout is not retried (504), because a
statement that ran 5 s is unlikely to run faster the next time; a lock timeout IS retried because the other transaction will have finished. (3) The client retry budget sits
outside: same Idempotency-Key, `Retry-After: 1`, jitter, a cap. (4) A retried request must never run longer in total than the caller is willing to wait: with these settings the
worst realistic case is about 15 s (PREDICTED, section 2.9), which is long for a person and fine for a batch; a deadline header (Week 02) would bound it, and is deliberately not
part of this week. (5) The Hikari timeout is deliberately short: a request that cannot get a connection in 1 s is rejected with `db_busy` instead of queueing without bound.

---

## 6. Production checklist

Items marked (lab) are things this laboratory does on purpose that a real system would not.

- [ ] Money is an integer in minor units end to end (`long`, `bigint`, JSON number); a currency column with a CHECK; amounts validated 1..100000000 before SQL.
- [ ] Every balance has a CHECK (`balance_minor >= 0`); the debit is one conditional statement, never read-then-write.
- [ ] A fixed lock order (smaller id first) is enforced in SQL and in Java and tested with opposite-direction transfers; `LockOrder.REQUEST` is lab only (EngineConfig refuses it otherwise).
- [ ] The ledger is append-only (trigger plus privileges); TRUNCATE and DDL rights are held by a role the application does not use in production (lab: the application role owns the schema, item 11).
- [ ] Balance and ledger are written in ONE transaction; a reconciliation job (INV-TOTAL, INV-LEDGER, INV-PAIRED, INV-NONNEG) runs on a schedule and alerts (lab: on demand).
- [ ] Idempotency keys are mandatory on every money-moving call, bound to the request parameters, stored with a unique constraint, and expired by a policy (lab: never expire, item 18).
- [ ] Retry only retryable failures (40001, 40P01, 55P03, version conflict), bounded (5), with full jitter, counted by kind; business errors are never retried.
- [ ] Timeouts nest: lock_timeout below statement and transaction timeouts; a pool wait limit; every limit visible in `/admin/stats` or the logs.
- [ ] Connection budget computed (replicas x pool + headroom <= max_connections - reserved); a pooler before adding replicas.
- [ ] Isolation level chosen per use case and documented; SERIALIZABLE paths always run inside the retry loop.
- [ ] No secret in code, `env.example`, logs, JFR files or a command line (lab: passwords and the admin token are generated per run into `.run/` and travel through the environment and curl stdin; they are visible to the same OS user through `docker inspect` and `ps eww`, item 62).
- [ ] Error bodies never expose SQL, constraint names, class names or stack traces; one error shape with a stable machine code.
- [ ] Admin and lab endpoints are off by default, loopback only, token-protected with a constant-time compare (lab: no rate limit on guesses, item 21).
- [ ] Query plans reviewed with `EXPLAIN (ANALYZE, BUFFERS)` for every statement on the money path; indexes match the access path (ledger by `account_id, id DESC`).
- [ ] Schema changes through versioned migrations (lab: an idempotent `schema.sql`, ADR-016).
- [ ] Backups restored in a test before they are trusted (runbook section on backup and restore, marked verify on the Mac).

---

## 7. Anti-patterns

| Anti-pattern | Why it hurts | What PocketBank does instead |
|---|---|---|
| `SELECT balance` then `UPDATE ... SET balance = :computed` | lost update: a stale absolute value overwrites a concurrent change; the CHECK cannot see it | one conditional `UPDATE ... SET balance = balance - :a WHERE balance >= :a` |
| Locking `from` then `to` in request order | opposite transfers deadlock | smaller id first, always |
| Storing money in `double` or `numeric` of unknown scale | rounding drift | `bigint` minor units |
| Updating the balance without writing the ledger line (or the reverse) | projection and source of truth diverge silently | one transaction, reconciliation to prove it |
| `UPDATE` or `DELETE` of ledger rows to "fix" a mistake | destroys the audit trail | a compensating pair of new entries (design text; the trigger rejects the edit) |
| Retrying every exception | duplicate money moves, hides bugs, multiplies load | only `RetryableTransferException`, bounded, jittered |
| Retrying without a key, or with a new key after a timeout | double charge | same Idempotency-Key, unique constraint |
| Retry without backoff or without jitter | synchronised retry storm on the hot row | full jitter `[0, min(200, 10 * 2^(a-1))]` |
| Raising the pool size to "fix" slowness | more sessions queue on the same row lock and on the CPU; exceeds the connection budget | measure W and T_lock first; a smaller pool can be faster |
| Holding a transaction open across a network call or a sleep | lock hold time (and connection hold time) become unbounded | keep transactions short; `gapMs` exists only in the lab for exactly this lesson |
| Optimistic locking on a hot row | retry storm (k (k+1) / 2 attempts) | conditional update or pessimistic lock, or redesign |
| `SERIALIZABLE` without retry | users see 40001 as errors | retry loop in the service for every adapter |
| Treating `lock_timeout` as `deadlock_timeout` | wrong tuning: one caps waits, the other delays cycle detection | section 2.7 |
| Checking the total only | misses lost updates that cancel out and silent moves | all four invariants |
| Reading the reconciliation at READ COMMITTED while writes run | false alarms from statements that see different moments | one read-only REPEATABLE READ snapshot |
| Using H2 or an in-memory mock for locking tests | no real MVCC, row locks, SQLSTATEs or plans | a real PostgreSQL in Compose (ADR-002, ADR-013) |
| Putting a secret on a command line or in `env.example` | visible in `ps`, history and git | generated per run into `.run/`, environment and stdin only |
| Claiming a number from a laptop run as a capacity figure | a laptop is not production | every table here is blank or labelled PREDICTED |

---

## 8. Failure-mode cheat sheet

| Symptom | First hypothesis | Where to look | Likely fix |
|---|---|---|---|
| 503 `db_busy`, `pool.active` equals `pool.max`, `pool.pending` above 0 | pool exhausted by slow or lock-waiting transactions | `GET /admin/stats`, `db.sh activity` (waiting sessions), `db.sh locks` | find the lock holder; shorten T_lock; do not just enlarge the pool |
| 503 `try_again`, `exhausted` above 0 | retry budget used up (deadlock victims, version conflicts, lock timeouts) | `/admin/stats` counters by kind | lock order ID; avoid OPTIMISTIC on hot rows; same key retry later |
| `deadlocks` above 0 | a lab run with `lockOrder=REQUEST` or code that locks in another order | `/admin/stats`, database log | use `LockOrder.ID`; in code, lock in one global order |
| `versionConflicts` large, `exhausted` above 0 | optimistic strategy on a hot row | counters | switch strategy; split the hot balance |
| `lockTimeouts` above 0 | a transaction held row locks for more than 3 s (a gap or a stuck client) | `db.sh locks`, `db.sh activity` | find the holder; keep transactions short |
| 504 `deadline_exceeded` | a statement exceeded `statement_timeout` or the transaction exceeded 5 s | application log (57014, TransactionTimedOutException), `EXPLAIN ANALYZE` | add the index; shorten the transaction |
| 422 `insufficient_funds` where money should be enough | concurrent debits; or the wrong account | ledger of the account | working as designed; check balances |
| 422 `idempotency_key_reused` | same key with another from, to or amount | client code | new key per logical transfer |
| 404 `unknown_account` | the id does not exist (e.g. `ACC-C` before `accounts=3`) | `GET /accounts` | seed with `bash scripts/seed.sh --accounts N` |
| `reconciliation.ok` false | lost update (lab), manual tampering, a code path without ledger lines | per-account `ok`, `db.sh invariants` | `bash scripts/seed.sh` to reset; investigate the cause |
| 400 `unsupported_option` | a strategy or option the active adapter cannot run | `GET /lab/persistence` | choose a supported strategy or another adapter |
| 404 `not_found` on `/lab/...` | lab mode off | `bash scripts/start.sh --lab` | start with `--lab` |
| 503 `admin_disabled` | admin token not configured (app not started through `start.sh`) | start log | start through `start.sh` |
| application exits at start with IllegalStateException | unsafe or unbounded configuration refused, unsupported default strategy for the adapter, bad `persistence` | the first lines of `.run/logs/pocketbank.log` | fix the setting (07-CONFIGURATION.md) |
| db-up fails the login check | stale volume initialised with older passwords | message of `db-up.sh` | `bash scripts/reset.sh --yes` (destructive) |
| Mongo health never PRIMARY | UNVERIFIED stack: keyfile, replica-set init, image | `docker logs pocketbank-w03-mongo` | see 08-RUNBOOK.md troubleshooting; check C-13 |

---

## 9. What this week does not teach

- Replicas, read/write splitting, sharding and partitioning (Week 14); a cache in front of the database (Week 13); a message broker, outbox pattern and event-driven balance
  projection (Weeks 11 and 15); the capacity model as a whole (Week 15); admission lanes and deadlines (Week 02, not repeated here).
- Distributed transactions across services, sagas and two-phase commit; foreign exchange, fees, interest, holds, overdraft, account closing and multiple currencies (item 19).
- Real banking compliance: regulatory ledger controls, audit-grade immutability (item 11), segregation of duties, encryption at rest, PCI or PSD2.
- Production authentication and authorisation: this lab has a loopback-only admin token and no user identity (items 20 and 21).
- PostgreSQL internals beyond what the lab shows: vacuum, bloat, WAL tuning, `fillfactor`, HOT updates on the hot row, logical replication.
- Flyway or Liquibase migrations (ADR-016 explains the trade-off); connection poolers such as PgBouncer.
- Performance numbers: nothing was measured; the blank tables are for your Mac.

---

## 10. Revision summary

1. A transfer is ONE transaction: validate, move money, insert the transfer and two ledger lines (DEBIT then CREDIT), commit. Money is `long` minor units; the total is 2000000 and never changes.
2. The default is `CONDITIONAL_UPDATE` with lock order `ID`: one guarded UPDATE per leg, the smaller id first, no deadlock, no version retry.
3. `PESSIMISTIC` takes both row locks first in id order (one ordered `FOR UPDATE` statement on JDBC); `OPTIMISTIC` reads without locks and writes with a version predicate; `UNSAFE_READ_MODIFY_WRITE` (lab only) writes absolute values and loses updates.
4. Isolation: `READ_COMMITTED` (default) new snapshot per statement; `REPEATABLE_READ` one snapshot and 40001 for a conflicting second writer; `SERIALIZABLE` adds dependency tracking (write skew gets 40001).
5. Throughput: pool bound N / W; hot-row ceiling 1 / T_lock; lock wait at most (N - 1) x T_lock; a bigger pool can make contention worse.
6. Retry: at most 5 attempts, full jitter `[0, min(200, 10 x 2^(a-1))]`, only `RetryableTransferException` (SERIALIZATION, DEADLOCK, VERSION_CONFLICT, LOCK_TIMEOUT, MONGO_TRANSIENT); exhausted gives 503 `try_again` + `Retry-After: 1`; same key is safe to retry.
7. Timeouts: `deadlock_timeout` 500 ms (cycle check delay), `lock_timeout` 3 s (55P03, retried), `statement_timeout` 5 s (57014, 504), transaction timeout 5 s (504), Hikari 1 s (503 `db_busy`).
8. Idempotency: unique constraint on the key; replay = 200 `replayed:true`; conflict = 422 `idempotency_key_reused`; a racing duplicate re-reads in a NEW transaction.
9. Reconciliation (`GET /audit/reconciliation`, one read-only REPEATABLE READ snapshot) checks INV-TOTAL, INV-LEDGER, INV-PAIRED; `db.sh invariants` adds INV-NONNEG with SQL; the append-only trigger is a guard, not an audit-grade control.
10. JDBC is primary; JPA is a comparison with more hidden statements; the MongoDB variant (UNVERIFIED) compares transaction scope, retry behaviour and modelling cost (one counter document is a hot spot), never "no transactions".
11. Everything here is GENERATED / NOT EXECUTED; the measurement tables are blank; mark every Mac-dependent step "verify on the Mac".

---

## 11. Glossary

| Term | Meaning in this project |
|---|---|
| Account | Row of `accounts`: id (`ACC-A`...), holder, balance projection, opening balance, version |
| Admin token | Header `X-Admin-Token`; value generated per start into `.run/admin-token`; 503 `admin_disabled` while empty, 401 when wrong |
| Append-only trigger | `pb_ledger_immutable()`: raises P0001 on UPDATE or DELETE of `ledger_entries` and `transfers`; does not stop TRUNCATE |
| Attempt | One call of `TransferEngine.transfer` in one transaction; `attempts` in the response counts them |
| Backoff | Sleep between attempts: full jitter, `random(0, min(max, base x 2^(a-1)))` |
| Balance projection | `accounts.balance_minor`, kept equal to opening + credits - debits by the same transaction that writes the ledger |
| Conditional update | `UPDATE ... SET balance = balance - :a WHERE id = :id AND balance >= :a`: check and write in one statement |
| Connection budget | replicas x pool + headroom <= `max_connections` - reserved |
| Deadlock | A cycle of transactions each waiting for a lock the next holds; PostgreSQL aborts one victim (40P01) |
| `deadlock_timeout` | Server wait before a blocked backend checks for a cycle (500 ms here); also the threshold for `log_lock_waits` |
| Dirty/non-repeatable/phantom read | Anomalies of weak isolation; PostgreSQL never shows dirty reads; non-repeatable reads occur at READ COMMITTED |
| Fixture | `ACC-A` ("Asha Rao") and `ACC-B` ("Bala Iyer") at 1000000 each (more accounts up to 20 via the admin reset) |
| Full jitter | Randomising the whole backoff interval, not just adding noise |
| Hot row / hot account | A row that most transactions must lock; its throughput ceiling is 1 / lock hold time |
| Idempotency key | Header `Idempotency-Key` (8..64 of `[A-Za-z0-9_-]`); unique per logical transfer; replay-safe |
| INV-TOTAL, INV-NONNEG, INV-LEDGER, INV-PAIRED, INV-IMMUTABLE, INV-ONCE | The six named invariants of the brief (total, no negative balance, ledger agrees, paired entries, ledger immutable, one key moves money once) |
| Isolation level | `READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` (PostgreSQL has no real READ UNCOMMITTED) |
| Lab mode | `pocketbank.lab.enabled=true` (`start.sh --lab`): `/lab/**` endpoints and lab-only options; loopback only, no token |
| Ledger entry | Immutable line: transfer id, account, direction, amount, balance after, time |
| Little's Law | L = lambda x W |
| `lock_timeout` | Per-lock wait cap (3 s here); on expiry SQLSTATE 55P03 |
| Lock order | `ID` (smaller id first, default) or `REQUEST` (source first, lab only; can deadlock) |
| MVCC | Multi-version concurrency control: readers see snapshots, writers create new row versions |
| Optimistic locking | Version-checked write; a stale version means retry |
| Pessimistic locking | `SELECT ... FOR UPDATE` row locks first |
| Persistence adapter | `jdbc` (primary), `jpa` (comparison), `mongo` (comparison, UNVERIFIED), chosen at start |
| Reconciliation | The auditor's recount (`GET /audit/reconciliation`) |
| Replay | A repeated request with a known key and the same parameters: 200, `replayed:true`, nothing written |
| Retry storm | Many conflicting transactions retrying together; amplified by missing jitter and optimistic locking on a hot row |
| Retryable | `RetryableTransferException` with a `Kind`; the only exception type the service retries |
| SQLSTATE | Five-character error class: 40001 serialization failure, 40P01 deadlock, 55P03 lock not available, 57014 query canceled, 23505 unique violation, P0001 raised exception |
| `statement_timeout` | Per-statement run-time cap (5 s here); on expiry 57014 |
| Strategy | `CONDITIONAL_UPDATE` (default), `PESSIMISTIC`, `OPTIMISTIC`, `UNSAFE_READ_MODIFY_WRITE` (lab only) |
| Transaction timeout | Spring `TransactionTemplate` timeout (5 s) for one attempt |
| Write skew | Two transactions each read overlapping data, write different rows, and together break a rule neither broke alone |
