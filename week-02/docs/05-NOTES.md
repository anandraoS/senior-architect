# 05 - Study Notes (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is labelled
PREDICTED (derived from stated assumptions or from reading the code), ILLUSTRATIVE (a worked example), ASSUMPTION (an input
you must defend and replace by a measured value), ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document;
the measurement tables of [11-PERFORMANCE.md](11-PERFORMANCE.md) are blank on purpose.

These notes are for revision. They do not repeat the diagrams and component descriptions of
[03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of [04-CONCEPTS.md](04-CONCEPTS.md) or the file-by-file tour of
[06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give you compact mental models, formulas you can recompute by hand,
worked examples that use the PhoneRush numbers, a production checklist, anti-patterns, a failure-mode cheat sheet, a revision
summary and a glossary. The reusable capacity formulas live in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)
(sections 3, 4, 7.4, 10 and 11.5); this document applies them to one small system.

Contents: 1 Mental models, 2 Formulas, 3 Worked examples, 4 Decision rules for concurrency control, 5 Timeouts and retries as a
system, 6 Production checklist, 7 Anti-patterns, 8 Failure-mode cheat sheet, 9 What this week does not teach, 10 Revision
summary, 11 Glossary.

Every input marked ASSUMPTION below is an assumption of this curriculum, not a fact about any real shop, database or laptop.

---

## 1. Mental models

### 1.1 The database is a turnstile with N arms

A connection pool of N connections is a turnstile with N arms. A request that wants the database must push through an arm,
stay inside for as long as its transaction lasts (the hold time W), and only then lets the next person in. The turnstile does
not care how many people stand behind it: threads, virtual threads, browser tabs and retries all queue at the same arms.
Therefore the database-side capacity is N / W requests per second, whatever the number of threads. Everything else in this week
(admission lanes, deadlines, bounded waits) is a policy for what happens to the people who are not at an arm yet.

### 1.2 Little's Law is a bathtub

Water level (L, requests inside the system) equals the tap rate (lambda, arrivals per second) times the time a drop stays in the
tub (W). You can measure any two and derive the third, in any stable system, with no assumption about the distribution. If the
drain is fixed (the pool), a higher tap rate does not raise the throughput; it raises the level, and a rising level is latency.

### 1.3 The conditional UPDATE is a vending-machine slot

A vending machine does not let you look at the shelf and then, a moment later, take a can: the check and the take are one
mechanical motion. `UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty` is that motion.
The database takes the row lock, tests the condition on the current committed value and writes, as one step. The flawed
baseline reads the shelf (`SELECT available`), thinks in Java, and writes an absolute number later; between the look and the write
another buyer can take the can, and the write puts a stale number back (a lost update). The `CHECK` constraints cannot catch it,
because a stale number is still a legal number.

### 1.4 The idempotency key is a cloakroom ticket

The ticket proves "this is the same coat" however many times you hand it in. The first presentation creates the reservation;
every later presentation of the same ticket by the same person returns the same reservation (`replayed:true`); presenting
somebody else's ticket is refused (422). The unique constraint on `idempotency_key` is the cloakroom's single hook: two
people hanging a coat on it at the same instant cannot both succeed, and the loser is turned into a replay.

### 1.5 A reservation is a hold with a fuse

`RESERVED` is a hold on the library shelf with a note "released at 17:00". Paying (confirm) before the deadline takes the book
home (`CONFIRMED`); the librarian's sweep after the deadline puts it back (`EXPIRED`). The two guarded UPDATEs partition the
timeline at `expires_at`: confirm is legal strictly before it (`expires_at > now`), expiry is legal at it or after it
(`expires_at <= now`). At the exact boundary the tie goes to expiry, deterministically. Neither needs a lock to be exclusive,
because each one's `WHERE status = 'RESERVED'` fails once the other has won.

### 1.6 Admission control is a rope and a short queue at the door

A club that lets everyone in has a dance floor nobody can use. The gate has a fixed number of permits (people inside), a
bounded waiting line (maxQueue) and a patience limit (maxWaitMs). Anyone beyond those is told "come back in a second" at once
(503 `admission_rejected`, `Retry-After: 1`). A fast no is cheaper than a slow yes that ends in a timeout, and it keeps the
inside usable. Two doors (checkout lane, read lane) are a bulkhead: a crowd at the read door cannot take a checkout permit.

### 1.7 Layered limits are nested funnels

A request passes Tomcat's threads, then the admission lane, then Hikari's pool, then PostgreSQL's CPU and row locks. The
narrowest funnel sets the throughput; the others decide where the queue forms and how it is cut. Design rule: put the
narrowest limit as early as possible and make every inner queue shorter than the outer timeout. With the defaults
(lanes 4 + 4, pool 10) the lanes already keep the pool from filling; with pool 2 the pool is narrower than the lanes and `db_busy`
appears (S02-05, S02-08).

### 1.8 Virtual threads are cheaper waiters, not a bigger kitchen

A virtual thread makes waiting cheap (a few hundred bytes of stack on the heap instead of about one megabyte of reserved
stack per platform thread, ESTIMATE). It adds no database capacity, no CPU and no row-lock throughput. With platform threads
the excess requests queue in Tomcat (200 threads, accept queue 100); with virtual threads they queue in Hikari's wait list and
at the admission gate, or time out. That is why bounded admission matters more, not less, after the switch.

### 1.9 Pinning is a waiter who refuses to leave the kitchen

On Java 21 a virtual thread that blocks inside `synchronized` stays mounted on its carrier thread ("pinned"). With a small
carrier pool (`--carriers 2`) a few such waits stop the whole server while the CPU idles. `ReentrantLock` lets the virtual thread
unmount. JDK 24 and later remove the monitor case (JEP 491); this project targets Java 21, so the lab shows the problem.

### 1.10 A ThreadLocal is a backpack that stays on one thread

The request id and deadline are in a backpack on the serving thread. Hand the work to another thread and the new thread has no
backpack unless you copy the contents over explicitly (`RequestContext.wrap`). Virtual threads do not change this. Java 21
scoped values are a preview feature and are deliberately not used.

### 1.11 A deadline is a budget passed down the call chain

`X-Deadline-Ms` is the caller's remaining patience. Each layer spends part of it (admission wait is capped by the remainder) and
passes the rest on. A budget that is not passed to the database makes the database keep working for a caller who left. A client
that merely disconnects cancels nothing on the server (scenario S02-10).

### 1.12 One wall clock

Reservation deadlines use the injected `Clock` (application time), not SQL `now()`. One clock makes tests controllable and
makes the boundary arithmetic of section 1.5 exact; the price is that several replicas with skewed clocks disagree about
"now" (ADR-006, item 27 of the defects list). Skew changes WHEN a reservation expires, never WHETHER confirm and expiry can both
win, because exclusivity comes from the status guard, not from the clock.

---

## 2. Formulas

All formulas are in SI-like units: lambda in requests per second, W and S in seconds, N dimensionless. Milliseconds appear only
in worked examples.

### 2.1 Little's Law

```
L = lambda * W
```

L is the average number of requests in the system, lambda the average arrival (= throughput) rate in a stable system, W the
average time in the system. It holds per part as well as for the whole: apply it to the pool (L = active connections), to a lane
(L = permits in use), to the waiting room (L = waiting requests) or to a closed test with N users (below).

Closed system with N users and zero think time (`LoadGenerator --users N`): X = N / R, where X is the throughput and R the
response time. With N = 50 and a ceiling of X = 10 requests per second, R = 50 / 10 = 5 s if nobody is shed. When the server
sheds, R falls and X is dominated by fast 503 responses, which is why `throughput_rps` of the generator counts any HTTP status.

### 2.2 Pool throughput bound

```
X_max = N / W              (N connections, each busy W seconds per request)
```

ILLUSTRATIVE table for the lab endpoint `GET /lab/hold?ms=200` (W = 0.2 s, one connection held for the whole request):

| Pool N | X_max = N / 0.2 | Where used |
|---|---|---|
| 2 | 10 per second | S02-05, S02-08 |
| 5 | 25 per second | S02-06 |
| 10 | 50 per second | S02-06, S02-07 (default pool) |

The command-line tool prints this: `java -cp target/classes com.senior.phonerush.lab.LittleLaw --pool N --hold-ms M` (its output
says ILLUSTRATIVE; scenarios S02-05 and S02-06 call it through `run_tool` in `scripts/lib.sh`). The bound assumes perfect packing and zero overhead, so a real run lies below it; scenarios assert only a
tolerance of 1.5 times the bound as a sanity ceiling, never a speed claim.

Burst version printed by `LittleLaw --concurrency C`: C requests arrive at once and are served in waves of N, each wave W.
Waves = ceil(C / N); average wait = W * (sum of wave indices) / C; worst wait = (waves - 1) * W; last completion = waves * W.
For C = 50, N = 2, W = 200 ms: 25 waves, last completion 5000 ms, worst wait 4800 ms, average wait 2400 ms (ILLUSTRATIVE).

### 2.3 Pool size needed for a target rate

```
N_min = lambda_target * W
N     = ceil(N_min / rho_target)       (rho_target = planned utilisation, for example 0.7)
```

ILLUSTRATIVE: checkout transaction hold W = 8 ms (ASSUMPTION: four statements, a commit, loopback network), target 400
checkouts per second: N_min = 400 * 0.008 = 3.2; at rho 0.7, N = ceil(3.2 / 0.7) = ceil(4.57) = 5. A pool of 10 is therefore
generous for the checkout path and is not the reason for it being fast. Rule of thumb for a starting point that you then measure
(HikariCP's pool-sizing note, ESTIMATE): connections about (2 * cores) + effective spindles; for four cores given to the Docker VM
(ASSUMPTION) that is 9, close to the default 10.

### 2.4 Utilisation and queueing intuition

```
rho = lambda / mu        mu = N / W = service capacity;  rho < 1 for a stable queue
```

Single-server M/M/1 intuition (Poisson arrivals, exponential service of mean S; a pool is a multi-server system and real
service times are not exponential, so read the SHAPE, not the digits):

```
mean time in system  = S / (1 - rho)
mean wait in queue   = S * rho / (1 - rho)
p95 of time in system = ln(20) * S/(1 - rho)  ~ 3.0 * mean
p99 of time in system = ln(100) * S/(1 - rho) ~ 4.6 * mean
```

ILLUSTRATIVE with S = 8 ms:

| rho | mean wait in queue (x S) | mean time in system | approx p99 |
|---|---|---|---|
| 0.50 | 1 | 16 ms | 74 ms |
| 0.70 | 2.3 | 27 ms | 123 ms |
| 0.80 | 4 | 40 ms | 184 ms |
| 0.90 | 9 | 80 ms | 368 ms |
| 0.95 | 19 | 160 ms | 737 ms |
| 0.99 | 99 | 800 ms | 3,684 ms |

Lessons: the wait grows without bound as rho approaches 1; the last ten percent of utilisation costs more latency than the
first ninety; mean utilisation of 100 percent for one second is a one-second queue. A bounded queue turns the right-hand
part of the table into rejections: you choose between latency and refusals, you cannot choose neither. A pool of several
connections (multi-server) is better than one server of the same total speed at the same rho, but the shape is the same.

### 2.5 Hot-row ceiling (why a bigger pool does not help one SKU)

`UPDATE inventory ... WHERE sku = :sku` takes a row-level exclusive lock held until the transaction commits. For the same SKU
the transactions therefore run one after another on that row:

```
X_hot <= 1 / T_lock          T_lock = time from the UPDATE to the commit (the lock hold)
```

ILLUSTRATIVE, T_lock = 3 ms (ASSUMPTION: the reservation INSERT, the stock-event INSERT and a commit with a WAL flush): at most
about 333 reservations per second for one SKU, whatever the pool size. Extra connections beyond that only wait on the lock,
and a connection waiting on a lock is a connection the pool cannot lend to anyone else (it is "active"). That is the mechanism
by which a bigger pool or more threads can make saturation WORSE: more sessions queue on the row lock, tail latency grows, the
pool empties of free connections, readers that never touch the hot row start to see `db_busy`. Sharding by SKU does not help a
single hot SKU (CAPACITY_MODEL section 7.4); only a different design does (pre-allocated stock tokens, a queue in front,
split counters), which belongs to later weeks.

### 2.6 Capacity is the minimum of the layers

```
X_max = min( threads / W_total,                 Tomcat (platform threads only)
             permits_lane / W_lane,             admission lane
             N_pool / W_db,                     Hikari pool
             1 / T_lock  (per hot row),         row lock
             CPU_db / cpu_per_request )         database CPU
```

With the defaults and W = 200 ms on the read lane: lane 4 / 0.2 = 20 per second; pool 10 / 0.2 = 50 per second; the lane is the
narrowest funnel, so the lane, not the pool, decides. With `--pool 2`: pool 2 / 0.2 = 10 per second is narrower than the lane
(20 per second), so the pool decides and `db_busy` appears. S02-06 starts the app with `--unbounded` precisely so that only
the pool limits (otherwise pools 5 and 10 could never be used by the read lane).

### 2.7 Admission lane arithmetic

Lane with C permits, waiting room Q, patience Wmax, service time S, arrivals above capacity:

```
admitted in flight (max)      = C + Q                          (C running, Q waiting)
service rate                  = C / S
queue position k waits about  = ceil(k / C) * S                (all permits start together, ILLUSTRATIVE)
queue-full rejection happens  when waiting would exceed Q       -> immediate 503
wait-timeout rejection        when ceil(k / C) * S > min(Wmax, remaining deadline) -> 503 after the wait
steady-state shed fraction    = 1 - mu / lambda   for lambda > mu
```

Worked with the default lane (C = 4, Q = 8, Wmax = 500 ms, ILLUSTRATIVE):

| S (hold) | Positions 1..4 wait | Positions 5..8 wait | Dominant rejection | Why |
|---|---|---|---|---|
| 200 ms | up to 200 ms | up to 400 ms | queue full (the 13th concurrent request) | every waiter is served before 500 ms |
| 1500 ms | up to 1500 ms | up to 3000 ms | wait timeout after 500 ms | no waiter is served within 500 ms |

The worst latency of an ACCEPTED request is bounded by (admission wait <= 500 ms) + (connection wait <= 1000 ms,
`connection-timeout`) + (statement time <= 2 s outside a transaction, <= 5 s inside the checkout transaction). A rejected request
costs microseconds and a `Retry-After: 1` header.

### 2.8 Connection budget across replicas

```
replicas * pool_per_replica + admin_headroom <= max_connections - superuser_reserved
```

Here `max_connections = 100` (compose.yaml), and PostgreSQL keeps 3 for superusers by default (superuser_reserved_connections,
UNVERIFIED default on the image). ILLUSTRATIVE: 4 replicas * pool 20 = 80 fits (17 left for monitoring, migrations, psql,
the test pools); 10 replicas * pool 10 = 100 does not. Put a pooler (PgBouncer in transaction mode) in front before adding
replicas, and remember that transaction pooling and server-side prepared statements need care (later weeks). The automated tests
keep at most two application pools open at once (the shared context pool of 10 plus one `@DirtiesContext` pool of 10 or 2), plus
`psql` sessions, so they stay far below 100.

### 2.9 Retry arithmetic

If each attempt fails independently with probability p and a client retries up to r times, the expected number of attempts per
logical request is

```
E[attempts] = 1 + p + p^2 + ... + p^r = (1 - p^(r+1)) / (1 - p)
```

ILLUSTRATIVE offered-load multiplier:

| p (failure share) | r = 1 | r = 3 |
|---|---|---|
| 0.01 | 1.01 | 1.01 |
| 0.10 | 1.10 | 1.11 |
| 0.50 | 1.50 | 1.88 |
| 0.90 | 1.90 | 3.44 |
| 1.00 (total outage) | 2.00 | 4.00 |

Three consequences. (1) Retries add load exactly when the system is least able to take it; the multiplier is the argument for
`Retry-After`, exponential backoff with full jitter (sleep = random(0, min(cap, base * 2^attempt))) and a retry budget (for
example at most 10 percent of requests may be retries). (2) Retries multiply across layers: client, gateway and service each
allowing 2 retries means up to 3 * 3 * 3 = 27 attempts reaching the database for one click. (3) An idempotency key makes a retry
SAFE (one decrement, S02-02) but not CHEAP: every attempt still costs an admission permit, a connection and a row-lock wait.
Also note: a client timeout leaves the outcome UNKNOWN (the server may still be executing the first attempt, S02-10), so the
retry must reuse the same key; the unique constraint turns the concurrent duplicate into a replay (the six-thread test).

### 2.10 Time arithmetic of a reservation

```
expires_at = created_at + TTL                         (TTL default 120 s)
confirm legal  iff  status = RESERVED and expires_at > now
expiry  legal  iff  status = RESERVED and expires_at <= now
worst time to give an abandoned unit back  <=  TTL + interval_ms + sweep duration     (about 121 s with the defaults, PREDICTED)
stock held by abandoned reservations       =   abandoned_units * TTL   (unit-seconds of unsold inventory)
```

ILLUSTRATIVE: three phones, TTL 120 s, two of three buyers walk away: the shop shows "sold out" to later buyers while two
units idle for up to 121 s; shortening the TTL to 60 s halves the idle unit-seconds but halves the time honest buyers have to
pay (a product decision, not a technical one). `POST /admin/expire` processes at most `phonerush.expiry.batch` (50) reservations
per call, so more than 50 due rows need repeated calls.

### 2.11 Outcome arithmetic of the flash sale

For B buyers each with cart quantity q and stock S (all unique keys, one reservation each):

```
reservations = floor(S / q)            units reserved = q * floor(S / q)      (at most B)
out_of_stock = B - floor(S / q)        (when B >= floor(S / q))
```

B = 10, S = 3: q = 1 gives 3 and 7; q = 2 gives floor(3 / 2) = 1 reservation of 2 units and 9 `out_of_stock` (one unit stays
available, a known property the tests pin down). INV-STOCK: available + reserved + confirmed = total and 0 <= available <= total
at every committed instant. Each successful reservation appends exactly one `stock_events` row with delta -q; each expiry +q, so
the net of the events equals the net stock change (after a reset the net is relative to the RESET marker with delta 0).

### 2.12 Percentiles and the generator

`p95` and `p99` of the load generator are nearest-rank percentiles over requests that received a response. Closed model
(`--users`) hides overload (offered load falls as the server slows); open model (`--rate`) schedules arrivals regardless and
measures from the INTENDED send time, so queueing in the generator is counted. `percentiles_optimistic=true` means requests
without a latency sample (drops, timeouts, connection errors) exist, so the printed percentiles look better than reality.
Never compare a closed-model p99 with an open-model p99, and never read `throughput_rps` as capacity when most responses are 503.

---

## 3. Worked examples

### 3.1 Why the payment must stay outside the transaction

Assume (ASSUMPTION) a payment provider call of 300 ms and a database part of 8 ms. If the payment ran inside the transaction,
the hold time would be W = 308 ms and the pool of 10 would cap checkout at 10 / 0.308 = 32 per second. Outside the transaction
the hold stays 8 ms and the same pool allows 10 / 0.008 = 1,250 per second (ILLUSTRATIVE, upper bounds). The factor 38.5 is
the entire argument of ADR-015: the cost of external latency must be paid by the request, not by the pool.
`ConfirmService` therefore runs `findById`, then the (pure, in-memory) `SimulatedPayment.authorise`, then the guarded UPDATE as
three short autocommit statements, never one long transaction.

### 3.2 Platform versus virtual threads on a pool of 2 (S02-05)

Pool 2, hold 200 ms, 50 closed-loop users. The ceiling is 10 successful holds per second in BOTH phases. If nobody were shed,
Little gives R = 50 / 10 = 5 s. Because the read lane has 4 permits, a queue of 8 and a 500 ms patience, most requests receive
503 `admission_rejected` in milliseconds, and some that pass the lane wait for a connection and give up after the 1000 ms
`connection-timeout` (503 `db_busy`). The virtual-thread phase differs in how many requests are cheaply WAITING inside the
JVM, not in how many holds finish per second. The scenario asserts the ceiling (successful holds per second below 1.5 times
10) and reports the comparison without failing on it (PREDICTED: no meaningful gain).

### 3.3 The 10 buyers, 3 phones sequence

Ten `PUT /carts/Sxxx/items/PHONE-001` calls succeed and `available` stays 3 (a cart is a statement of intent, ADR-005). Ten
concurrent `POST /checkout/Sxxx/reserve`: the three that obtain the row lock while `available >= 1` commit; the other seven see
`available = 0` after the lock wait (READ COMMITTED re-evaluates the `WHERE` on the updated row version) and get 409
`out_of_stock`. Result: `available 0, reserved 3, confirmed 0, reconciled true`, `stock_events` net -3.

### 3.4 Duplicate click versus a retry storm

Same shopper, same key, sequentially: the second call finds the key and replays (200, `replayed:true`, same `reservationId`).
Six concurrent calls with one key: all six pass the first `findByKey` (nothing there yet), all six run the decrement; five of
them fail at the INSERT on the unique key (`DuplicateKeyException`), PostgreSQL aborts those transactions (the unit is returned),
and each re-reads the winner's row and answers a replay. A request that finds `available` already 0 after waiting for the lock
re-reads the key before it says `out_of_stock` (fix of item 2): at the moment the last unit was taken by the same key the right
answer is a replay, not a refusal.

### 3.5 Guarded UPDATEs at the deadline

At `now = expires_at` exactly, confirm needs `expires_at > now` (false) and expiry needs `expires_at <= now` (true): expiry wins
every time, whichever call arrives first. At `now = expires_at - 1 ms` the roles flip: confirm wins every time and the sweep
changes nothing. The tests run both situations twenty rounds each with both calls released together by a latch; nothing waits
for a clock.

### 3.6 The row-lock cascade, step by step (ILLUSTRATIVE)

1. 200 buyers hit one SKU; each checkout transaction needs the row lock for 3 ms, so the row serves about 333 per second.
2. The lane admits 4 at once; 1 holds the lock, 3 wait on it. Those 3 hold connections, doing nothing.
3. Waiters beyond the lane queue in the gate; after 500 ms they are shed (503). Without the gate (unbounded) they would queue for
   connections, wait the 1000 ms `connection-timeout` and fail with `db_busy`, holding connections for each other.
4. Raising the pool from 10 to 50 makes it worse: 50 sessions queue on one row, p99 grows, the database does more context
   switching, and every other query (reads, cart, expiry sweep) competes with 49 sleeping lock waiters for the same pool.

---

## 4. Decision rules for concurrency control

| Need | Technique used or compared here | Use when | Costs | Where |
|---|---|---|---|---|
| Never oversell one counter | Atomic conditional UPDATE (check and change in one statement) | one hot counter, simple invariant | row lock until commit; hot-row ceiling | `AtomicCheckoutStrategy`, ADR-003 |
| Read, decide, write with locking | `SELECT ... FOR UPDATE` then UPDATE | decision needs several rows or complex logic | extra round trip, longer lock hold, deadlock risk with inconsistent order | discussed in ADR-003 (not implemented) |
| Detect conflicting writers | Optimistic locking (version column, retry on 0 rows) | low contention, long think time | retries; useless under a flash sale | ADR-003 (not implemented) |
| Strongest guarantee | `SERIALIZABLE` with bounded retries | invariants over many rows | serialization failures (40001) must be retried | not used |
| Safe retries | Idempotency key + unique constraint | any non-idempotent create | key storage and retention; replay of an EXPIRED row (item 24) | ADR-004 |
| One live hold per buyer | Partial unique index `WHERE status IN ('RESERVED','CONFIRMED')` | rule is about state | index maintenance | `schema.sql` |
| Exclusive transition | Guarded UPDATE `WHERE status = 'RESERVED' AND ...` | state machine with competing transitions | none beyond the row lock | `ReservationRepository` |

Default isolation is READ COMMITTED (the PostgreSQL default). The atomic UPDATE is safe under it because a blocked UPDATE
re-checks its `WHERE` against the newest committed version of the row after the lock is released. The unsafe strategy is wrong
under every isolation level below SERIALIZABLE (and even REPEATABLE READ would only turn the lost update into an error).

---

## 5. Timeouts and retries as a system

Rule: every inner timeout must be shorter than the outer one that calls it, otherwise the caller gives up while the inner work
continues and holds a connection for nobody.

| Layer | Value in this project | Source | Reads as |
|---|---|---|---|
| Client deadline | `X-Deadline-Ms` 1..30000, absent = none | `RequestContextFilter` | the caller's whole budget |
| Admission wait | `min(maxWaitMs = 500, remaining deadline)` | `AdmissionGate` | patience at the door |
| Connection wait | 1000 ms | `spring.datasource.hikari.connection-timeout` | patience for an arm of the turnstile |
| Statement outside a transaction | 2 s | `spring.jdbc.template.query-timeout` | cancels the query in PostgreSQL (57014) |
| Checkout and expiry transaction | 5 s | `TransactionTemplate.setTimeout(5)` | also applied as statement timeout inside the transaction |
| Read-only transaction with hold | 10 s | `ProductService`, `LabController` | room for holds up to 5 s |
| Lab slow statement | `deadlineMs` 0..5000 | `SET LOCAL statement_timeout` | server-side cancellation |
| Tomcat | connection-timeout 10 s | `server.tomcat.connection-timeout` | idle connection patience |

Notice what is NOT here: nothing cancels a statement when the client disconnects (S02-10), and the request deadline is not
copied into `statement_timeout` except by `/lab/slow`; the production-grade design would derive the statement timeout from
the remaining deadline (ADR-011).

---

## 6. Production checklist

Database and data model
- [ ] Every invariant that matters is enforced by the database (CHECK, FOREIGN KEY, UNIQUE, partial unique index), not only by code.
- [ ] State changes are conditional UPDATEs or locked reads; no read-modify-write of an absolute value.
- [ ] Idempotency keys are unique in the database, scoped per tenant or caller, retained for a defined period, and bound to the
  request (store a hash of the body so key reuse with a different body is detected; this project only compares the shopper).
- [ ] Money and stock movements append an audit row in the SAME transaction.
- [ ] A reconciliation query (INV-STOCK) runs on a schedule and alerts on any drift.
- [ ] Slow statements are logged (`log_min_duration_statement`), `pg_stat_statements` is available, and query plans are reviewed on
  production-sized data (a handful of rows always gives a sequential scan).
- [ ] Migrations are versioned (Flyway or Liquibase) in production; `schema.sql` with `IF NOT EXISTS` is a lab shortcut (ADR-016).

Connections and threads
- [ ] Pool size derived from the database (cores, hold time, replicas), total connections across replicas under `max_connections`
  with head-room, a pooler in front when replicas grow.
- [ ] `connection-timeout` short and bounded; the failure is mapped to a retryable 503, not a 500.
- [ ] No external call (payment, email, HTTP) inside a transaction; transactions are as short as the invariant allows.
- [ ] Statement timeout and transaction timeout set; both shorter than the request deadline.
- [ ] Pool metrics (active, idle, pending, usage time, timeouts) on a dashboard; alert on `pending > 0` for more than a few seconds.
- [ ] Virtual threads are adopted knowing the database is still the bottleneck; blocking code is scanned for `synchronized`
  around I/O (Java 21), carriers are left at the default, `jdk.VirtualThreadPinned` is watched in continuous JFR.

Overload and failure
- [ ] Bounded admission with a short wait, `Retry-After`, and separate lanes (bulkheads) for the money path and for reads; the same
  limits at the gateway.
- [ ] Rejections are cheaper than the work they protect, and counted (`admitted`, `rejectedQueueFull`, `rejectedWaitTimeout`).
- [ ] Clients use exponential backoff with full jitter and a retry budget; layered retries are accounted for.
- [ ] Deadlines are propagated down to the statement; request context is propagated explicitly across thread hand-offs.
- [ ] Deadlock and lock-timeout failures (40P01, 55P03) are retried or mapped to a retryable status; lock order is documented
  (item 18 is still OPEN).
- [ ] Background sweeps are bounded (batch size), observable (counters, last run, oldest-due age) and not allowed to starve
  foreground work (item 26 is still OPEN).

Security and operations
- [ ] Admin endpoints disabled by default, token compared in constant time, never logged, never on a command line.
- [ ] Database credentials come from a secret store, not from container environment variables (ADR-014 is a lab compromise).
- [ ] Only health and a minimal set of metrics are exposed; error bodies carry no stack traces, SQL or class names.
- [ ] JSON request bodies are size-capped (item 16 is OPEN here).
- [ ] Time comes from one source or skew is bounded and monitored (ADR-006).

---

## 7. Anti-patterns

| Anti-pattern | Why it fails | Symptom | Fix | Shown here |
|---|---|---|---|---|
| Read stock, check in Java, write `stock - 1` | lost update; stale value is still a valid value | more reservations than stock, `reconciled:false` | one conditional UPDATE | `UnsafeCheckoutStrategy`, S02-03 |
| Relying on CHECK constraints to catch races | constraints see only the final row, not the lost update | oversell with `0 <= available <= total` still true | atomic statement plus reconciliation | `UnsafeCheckoutTest` |
| Reserving stock when the item goes into the cart | carts are abandoned; stock is locked by browsers | sold out with few real buyers | reserve at checkout, expire on a timer | ADR-005 |
| Retrying without an idempotency key | duplicate side effects | double decrement, double charge | key plus unique constraint | S02-02 |
| Holding a connection while calling a payment provider | W grows by the provider latency | pool exhaustion at low CPU | call outside the transaction | ADR-015 |
| "More threads or a bigger pool will fix it" | the bottleneck is the database or one row | latency rises, throughput flat, `db_busy` | size from the database, shed early | S02-05, S02-06 |
| Unbounded queues (unbounded admission, huge accept queue) | latency explodes for everyone, including checkout | tail latency, timeouts, retries | bounded lane, short wait, 503 with Retry-After | S02-07 |
| `synchronized` around blocking I/O under virtual threads (Java 21) | pins the carrier | latency with idle CPU | `ReentrantLock` (or a JDK without monitor pinning); never shrink the carrier pool to "protect" something | S02-09 |
| Assuming a ThreadLocal follows work to another thread | the new thread has no backpack | request id `none` in logs | wrap the task explicitly | S02-10 |
| Assuming disconnect cancels the query | the server never learns | connection busy for the full statement | statement timeout from the deadline | S02-10 |
| `SELECT ... WHERE` then `INSERT` for idempotency without a unique key | two concurrent requests both see nothing | duplicate rows | unique constraint, catch the violation | ADR-004 |
| Mixing named and positional JDBC parameters by accident | `param("n", <int>)` can bind positionally | startup or first-query errors | box the int | item 1 (FIXED) |
| Sleeping in tests to wait for concurrency | flaky, slow | intermittent failures | latches and barriers, bounded polls | all concurrency tests |
| Using `now()` in SQL for deadlines in tests | cannot be controlled | tests wait real seconds | injected clock | ADR-006 |
| Putting a password on a command line or in `env.example` | visible to `ps`, shell history, Git | leaked credential | environment variable or stdin config, files mode 600 | ADR-014 |

---

## 8. Failure-mode cheat sheet

| Symptom | Most likely cause | First evidence | Next step |
|---|---|---|---|
| 503 `admission_rejected` with fast responses | lane full (queue full or wait timeout) | `GET /admin/stats` lane counters `rejectedQueueFull`, `rejectedWaitTimeout` | work is slower than the lane: look at hold time, not at the lane size |
| 503 `db_busy` after about 1 s | pool exhausted (no connection within `connection-timeout`) or lock failure | `pool.pending > 0`, `pool.active == pool.max`; `bash scripts/db.sh activity` | find the holders (slow SQL, lock waits, a leak) |
| 504 `deadline_exceeded` | statement or transaction timeout (57014 or Spring timeout) or a spent `X-Deadline-Ms` | log line "statement or transaction timed out" | slow query, lock wait, deadline too small |
| 409 `out_of_stock` for the first buyer | stock was reset to 0 or already sold | `GET /inventory/PHONE-001` | `bash scripts/seed.sh --stock 3` |
| 409 `already_reserved` | the shopper already holds an active reservation | `GET /reservations/{id}` | expire it or use another shopper |
| 422 `idempotency_key_reused` | same key, different shopper | request headers | generate one key per intent |
| `reconciled:false` or `inv_stock_ok=false` | the flawed baseline (20203) or manual SQL | `db.sh invariants baseline` | expected on the baseline; a bug on the normal instance |
| `available` never returns after expiry | worker off (`--no-worker`) and no sweep call | `GET /admin/stats` expiry block | `POST /admin/expire` |
| 503 on every admin call | `admin_disabled`: token empty in the JVM | `.run/admin-token` exists? how was the app started? | restart with `bash scripts/start.sh` |
| Latency high, CPU idle, virtual threads on | pinning (`/lab/pin`) or a saturated pool | thread dump, `jdk.VirtualThreadPinned` events | `bash scripts/jfr.sh pinned FILE` |
| Request id `none` in a log line | work ran on a thread without the context | the thread name | wrap the task |
| Tests fail immediately with an AssertionError about the database | password or database missing | message names `PHONERUSH_DB_PASSWORD` or the unreachable URL | `bash scripts/test.sh` (it starts the database) |

---

## 9. What this week does not teach

| Topic | Why not here | Where |
|---|---|---|
| Caches and stampede protection | reads here are deliberately uncached to exhaust connections | Week 13 |
| Read replicas, sharding, hot-key splitting | one primary, one SKU | Week 14 |
| Message brokers, outbox, notifications | not part of this scope (item 31) | Weeks 11 and 15 |
| Full capacity model, multi-region | the formulas here are applied to one node | Week 15, `CAPACITY_MODEL.md` |
| Real payments, refunds, a payments table | payment is a pure function | later weeks |
| Schema migration tooling | `schema.sql` at start-up | ADR-016 |
| Multi-SKU carts, quantities above 2 | fixture is one SKU, one line per shopper | item 31 |
| Authentication and authorisation of shoppers | shopper id is a path variable | Week 03 and later |
| Production secret management | per-run passwords in `.run/` are a lab compromise | [12-SECURITY.md](12-SECURITY.md), ADR-014 |
| Real laptop-to-production numbers | single machine, shared CPU | `CAPACITY_MODEL.md` section 14 |

---

## 10. Revision summary

Twenty facts to be able to state without notes:

1. Throughput of a pool: N / W. Threads do not appear in the formula.
2. L = lambda * W, always, for any stable system or sub-system.
3. Virtual threads make waiting cheap; they add no database capacity.
4. A bigger pool or more threads can worsen saturation: more sessions, more lock waiters, slower everything, fewer free connections.
5. Layers: Tomcat, lane, Hikari, PostgreSQL; the narrowest sets the rate, inner queues must be shorter than outer timeouts.
6. The atomic conditional UPDATE checks and changes under the row lock in one statement; READ COMMITTED re-evaluates the WHERE after a lock wait.
7. Read-modify-write loses updates and no CHECK constraint can see it.
8. INV-STOCK: available + reserved + confirmed = total, and 0 <= available <= total.
9. A cart reserves nothing; checkout reserves; an expiry sweep releases.
10. Idempotency = unique key + replay for the same shopper (200, `replayed:true`) + 422 for another shopper + rollback of the loser's decrement.
11. Confirm needs `expires_at > now`, expiry needs `expires_at <= now`: mutually exclusive, tie goes to expiry.
12. Payment lives outside the transaction (ADR-015).
13. Bounded admission: permits + queue + max wait, shed with 503 and `Retry-After: 1`; separate lanes protect checkout.
14. `db_busy` (503) means no connection in 1 s; `deadline_exceeded` (504) means a cancelled statement or spent deadline.
15. Retries multiply load: (1 - p^(r+1)) / (1 - p); layered retries multiply again.
16. Deadlines must reach the statement; a disconnect cancels nothing.
17. A ThreadLocal does not follow work to another thread; wrap explicitly.
18. Java 21: `synchronized` + blocking pins a virtual thread; `ReentrantLock` does not; JDK 24 removes the monitor case.
19. One hot row caps throughput at 1 / T_lock whatever the pool size.
20. Everything labelled PREDICTED stays a hypothesis until the checks of [17-VERIFICATION.md](17-VERIFICATION.md) run on the Mac.

Ten self-test questions: (a) compute the pool bound for N = 5, W = 40 ms; (b) why does `/lab/hold` with pool 2 produce 503 even
though only 10 requests per second are needed? (c) which statement makes the check and the decrement atomic? (d) what happens to
the unit when the second of two same-key requests hits the unique constraint? (e) why does confirm at `expires_at` exactly
fail? (f) which lane serves `GET /reservations/{id}`, and which serves `POST /reservations/{id}/confirm`? (g) why is `db_busy`
returned with `Retry-After`? (h) what does a client disconnect cancel? (i) why can a bigger pool hurt a hot SKU? (j) which
formula bounds the number of attempts when client, gateway and service each retry twice? Answers: (a) 125 per second; (b) the
requests hold a connection 200 ms and the pool of 2 serves 10 per second, the rest wait and time out; with 50 users offered
load far exceeds 10; (c) the conditional UPDATE `available = available - :qty WHERE ... AND available >= :qty`; (d) the whole
transaction rolls back, the unit returns, the winner is re-read and replayed; (e) `expires_at > now` is false at equality, and
expiry (`<=`) is true; (f) reads: `GET /reservations/{id}` uses the read lane, confirm uses the checkout lane; (g) the failure is
transient and retrying later is safe; (h) nothing on the server; (i) more sessions queue on one row lock and consume connections
while waiting; (j) 3 * 3 * 3 = 27.

---

## 11. Glossary

| Term | Meaning in this project |
|---|---|
| Admission lane | A semaphore with a bounded waiting room and a maximum wait (`AdmissionGate`); two exist, `checkout` and `read` |
| Admission rejected | 503 `admission_rejected`, `Retry-After: 1`: the lane was full or the wait timed out |
| Atomic conditional UPDATE | `UPDATE ... SET available = available - :qty WHERE ... AND available >= :qty`; zero rows changed means out of stock |
| Baseline (flawed) | the second instance on port 20203, schema `baseline`, unsafe strategy, lab only |
| Bulkhead | separate capacity per class of work so one cannot starve another |
| Carrier thread | the platform thread a virtual thread runs on while mounted |
| Closed model | N users each send the next request after the previous completes |
| Connection timeout | how long a caller waits for a pooled connection (1000 ms); expiry gives `db_busy` |
| Coordinated omission | a closed load generator that slows down together with the server and so hides the queue |
| Deadline | the caller's remaining time budget (`X-Deadline-Ms`) |
| Deadlock victim | the transaction PostgreSQL aborts to break a lock cycle (SQLSTATE 40P01), after about `deadlock_timeout` 1 s |
| `db_busy` | 503: no connection within the timeout, or a lock failure; retryable |
| Fixture | one product `PHONE-001`, stock 3, shoppers `S001`..`S010` |
| Ghost stock | units held by reservations nobody will pay for until they expire |
| Guarded UPDATE | an UPDATE whose WHERE clause encodes the legal state transition, so only one competing writer wins |
| HikariCP | the JDBC connection pool; here fixed size (`minimum-idle` = `maximum-pool-size`) |
| Hold time (W) | how long a request keeps a connection |
| Hot row | one row updated by many transactions; serialises them |
| Idempotency key | client-chosen 8-64 character token; unique in `reservations` |
| INV-STOCK | the stock invariant: available + reserved + confirmed = total and 0 <= available <= total |
| Injected clock | the `Clock` bean; replaced by `MutableClock` in tests |
| JFR | Java Flight Recorder; event `jdk.VirtualThreadPinned` records pinning |
| Lab mode | `phonerush.lab.enabled=true`; exposes `/lab/*` and permits the flawed choices |
| Little's Law | L = lambda * W |
| Lost update | two writers read the same value and the later write erases the earlier one |
| Open model | arrivals at a fixed rate regardless of the server |
| Partial unique index | `reservations_one_active_per_shopper`: one RESERVED or CONFIRMED row per shopper and SKU |
| Pinning | a virtual thread blocked in `synchronized` keeps its carrier (Java 21) |
| Pool exhaustion | all connections are in use; new requests wait, then fail after the timeout |
| Query timeout | statement-level cancellation (here 2 s outside a transaction); PostgreSQL SQLSTATE 57014 |
| READ COMMITTED | PostgreSQL's default isolation: every statement sees the data committed before it started |
| Replay | answering a repeated idempotency key with the original reservation (200, `replayed:true`) |
| Request context | request id and deadline held in a ThreadLocal (`RequestContext`) |
| Reservation | row with status RESERVED, CONFIRMED or EXPIRED and an `expires_at` deadline |
| Retry budget | a cap on the share of requests that may be retries |
| Retry-After | response header telling the client when to retry (here 1 second) |
| Row lock | exclusive lock on an updated row until commit or rollback |
| Shedding | refusing work on purpose to protect the work already admitted |
| Simulated payment | `SimulatedPayment`: deterministic, no network, called outside transactions |
| Stock event | append-only audit row (`RESERVE`, `EXPIRE`, `RESET`, `UNSAFE_RESERVE`) written with each stock change |
| Sweep | one run of `ExpiryService.expireDue`, by the worker or by `POST /admin/expire` |
| TTL | reservation time to live, 120 s by default |
| Utilisation (rho) | arrival rate divided by service capacity |
| Virtual thread | a lightweight thread scheduled by the JVM onto carrier threads |
