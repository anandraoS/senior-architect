# 11 - Performance

Status: GENERATED / NOT EXECUTED. No load was ever generated and nothing was measured. Every number in this document is PREDICTED (derived from code and stated assumptions), ILLUSTRATIVE (a worked example), ESTIMATE (a rough range) or an ASSUMPTION (an input value that is labelled as such).
All measurement tables are blank and must be filled on the Mac. Commands that depend on macOS, Docker Desktop, PostgreSQL behaviour, JDK output formats or Spring Boot 4 / Hibernate 7 behaviour are marked "verify on the Mac". Defects are cited as "17 section 8 item N". The MongoDB variant is UNVERIFIED wherever it appears.

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (S03-02, S03-06, S03-07, S03-09, S03-10, S03-11 are the scripted forms of experiments here), [10-TESTING.md](10-TESTING.md) (tests are correctness only; P-03 and P-15 are pending performance-flavoured tests), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md),
[18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [04-CONCEPTS.md](04-CONCEPTS.md),
[adr/ADR-005-conditional-update-and-ordered-locks-by-default.md](adr/ADR-005-conditional-update-and-ordered-locks-by-default.md), [adr/ADR-006-optimistic-versus-pessimistic-locking.md](adr/ADR-006-optimistic-versus-pessimistic-locking.md),
[adr/ADR-007-isolation-level-and-retry.md](adr/ADR-007-isolation-level-and-retry.md), [adr/ADR-008-deadlock-avoidance-and-bounded-retry.md](adr/ADR-008-deadlock-avoidance-and-bounded-retry.md),
[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (the reusable model; Week 15 hosts the full million-user case), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md).

## 1. Purpose and the rule about numbers

Week 03 performance work answers five questions, all for a money-moving service whose bottleneck is row locks and a small PostgreSQL connection pool: (1) what does the pool allow (Little's Law: N / W), (2) what does ONE hot account allow (at most 1 / lock hold time, whatever the pool), (3) what do the locking strategies cost under low and high contention
(conditional update, pessimistic, optimistic: S03-07), (4) what does a slow or unindexed statement do to everybody else (hold time, S03-09 and S03-10), (5) does the service degrade by saying "busy, try again" instead of losing or duplicating money (S03-10, correctness gates in section 14). It is NOT a benchmark of Spring Boot, PostgreSQL or the laptop.

Rules: no number may be copied into a decision unless it came from a recorded run (section 9 header filled in) on the same machine and configuration. Predictions are written next to blank cells so that a wrong prediction is visible. Correctness gates (section 14) must hold in every run: a fast run that loses or creates money is a failed run.
Performance experiments never replace correctness assertions ([10-TESTING.md](10-TESTING.md) heading "1. Test strategy"); the scenarios assert safety properties and physical bounds, never speed-ups.

Million-user laboratory (spec 7A.D) applicability for Week 03 (brief section 8): item 2 (slow query, transaction scope and lock hold time: a transfer holds two row locks for its whole transaction, and an unindexed statement query wastes connection time), item 5 (connection budget as arithmetic: transfers per second per pool = pool size / transaction time, hot-account ceiling = 1 / lock hold per account row),
and item 7 as an analogue (the hot account: a merchant or fee account receiving every transfer serialises on one row lock; the ceiling, the optimistic retry storm and the mitigations as design text: split balances, ledger-only append with asynchronous balance projection, batching). Not applicable here, with reasons, and hosted later: caches, stampede, hot key, stale data (Week 13);
read replicas, sharding, hot partition (Week 14); brokers and the outbox (Weeks 11 and 15); the full capacity model (Week 15); admission lanes (Week 02 already did them, see [../../week-02/docs/11-PERFORMANCE.md](../../week-02/docs/11-PERFORMANCE.md); Week 03 deliberately has none, so the pool and the 1 s connection timeout are the only admission control). Load profiles defined here:
steady transfers across many accounts, burst on one hot account, mixed read and transfer, opposite-direction storm, recovery after pool saturation (section 8). The "cache cold start" profile of 7A.D belongs to Week 13.

## 2. Workload assumptions and the connection budget

Every input value is labelled. ASSUMPTION means "chosen for the worked examples, not measured".

| ID | Assumption | Value | Label | Where it comes from |
|---|---|---|---|---|
| A-01 | fixture | two accounts ACC-A and ACC-B at 1000000 minor units (INR 10,000.00) each, total 2000000; `seed.sh --accounts N --balance MINOR` makes 2..20 accounts, balance 0..100000000; standard transfer 50000 (INR 500.00) | fact | `application.properties`, `AdminController` |
| A-02 | pool | `maximum-pool-size=10`, `minimum-idle=10`, `connection-timeout=1000 ms` (`start.sh --pool N` changes both size and minimum idle, 1..50) | fact (defaults) | `application.properties`, `start.sh` |
| A-03 | admission | none: no lanes, no semaphores; a request that cannot get a connection within 1 s answers 503 `db_busy` | fact | `application.properties`; Week 02 had lanes |
| A-04 | threads | Tomcat `threads.max=200`, `accept-count=100`, `max-connections=2000`, platform threads (`spring.threads.virtual.enabled=false`) | fact | `application.properties` |
| A-05 | JVM | heap 512m by default (`start.sh --heap`), one JVM per instance | fact | `start.sh` |
| A-06 | database | PostgreSQL 16 container limited to 512 MiB (`mem_limit`), `shm_size=128m`, `max_connections=100`, `deadlock_timeout=500ms`, `log_lock_waits=on`; no slow-statement log, no `pg_stat_statements` | fact | `compose.yaml`; 17 section 8 item 68 |
| A-07 | per-connection limits | `statement_timeout` 5 s and `lock_timeout` 3 s set by `connection-init-sql`; transaction timeout 5 s per attempt | fact | `application.properties` |
| A-08 | retry | at most 5 attempts; full-jitter backoff, base 10 ms, cap 200 ms; the waits after attempts 1 to 4 are at most 10, 20, 40, 80 ms (150 ms in total); no sleep after attempt 5; the 200 ms cap is first reached by attempt 6 and is never waited with the defaults | fact (defaults) | `RetryPolicy`, `TransferService` |
| A-09 | statements of one conditional-update transfer | about seven round trips: replay lookup, existence check, guarded debit UPDATE, credit UPDATE, INSERT transfer, two INSERT ledger entries, then COMMIT | ESTIMATE (counted by reading `JdbcTransferEngine`) | `engine/jdbc` |
| A-10 | transaction hold time W of a healthy conditional-update transfer (connection checked out to commit) | 6-15 ms | ASSUMPTION (ESTIMATE; local loopback; Docker Desktop disk makes the commit flush the largest and least predictable part) | none measured |
| A-11 | row-lock hold on the FIRST locked row (from its UPDATE to COMMIT: second UPDATE, three INSERTs, commit) | 3-8 ms | ASSUMPTION (ESTIMATE) | none measured |
| A-12 | `synchronous_commit` | default (on): not set in `compose.yaml` | UNVERIFIED (verify on the Mac with `show synchronous_commit` through `bash scripts/db.sh psql -- -c 'show synchronous_commit'`) | PostgreSQL default |
| A-13 | hold of the lab gap | `gapMs` 0..2000 is exactly that many ms of `Thread.sleep` between the first and the second write, with the first row lock and the connection held | fact by construction | `LabController`, `JdbcTransferEngine.pause` |
| A-14 | unindexed statement query (plan lab, 100000 rows, 1000 accounts `PL-0001..PL-1000`) | sequential scan 5-30 ms versus index scan 0.1-1 ms | ASSUMPTION (ESTIMATE) | S03-09, none measured |
| A-15 | usable connections | `max_connections` 100 minus `superuser_reserved_connections` (default 3) = about 97 | ASSUMPTION (default UNVERIFIED) | PostgreSQL defaults |
| A-16 | memory per idle PostgreSQL backend | 5-10 MiB | ASSUMPTION (ESTIMATE) | typical, not measured here |
| A-17 | laptop | 8-10 performance and efficiency cores, 16 GiB, Docker Desktop with 4 GiB | ASSUMPTION | check C-18 (Docker Desktop memory) |

### 2.1 Connection budget (arithmetic only, ILLUSTRATIVE)

Rule: replicas x pool + workers + administrative headroom must stay below the usable connections of the database ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)).

| Component | Connections | Note |
|---|---|---|
| normal instance (schema `pocketbank`) | up to 10 | `minimum-idle=10` keeps all 10 open once warmed |
| Mongo variant instance (UNVERIFIED) | up to 10 | the datasource still starts when `--persistence mongo`, so PostgreSQL connections exist even though transfers go to MongoDB |
| test run (`scripts/test.sh`) | about 30 to 40 at the peak | shared context pool 10, one own context up to 10, short-lived web-less contexts of `SecureDefaultsTest` ([10-TESTING.md](10-TESTING.md) heading "2. Inventory and count") |
| the isolation probe | 2 held for its whole run | refuses to run when the pool can hold fewer than 3 |
| `db.sh` psql sessions, `docker compose exec` | 1 each, short | one per call |
| total worst case here (instance + tests, never run together) | about 50 | below A-15 (97) |

A scale-out example (ILLUSTRATIVE): usable 97 minus 10 headroom = 87. With pool 10 per replica at most 8 replicas (80); with pool 20 only 4. The hot account makes this worse than it looks: extra replicas add connections that queue on the SAME row lock, so they raise waiting, not throughput (section 4).
`--pool 50` (the upper limit of `start.sh`) with 97 usable backends x A-16 (5-10 MiB) = 485-970 MiB is above the 512 MiB container limit before real work starts (ESTIMATE): connection count has a memory cost, not only a count limit.

## 3. Metrics and how to read them

| Metric | Source | Meaning | Caution |
|---|---|---|---|
| offered load | the generator's configuration (`--users`, `--rate` of `LoadGenerator`; `--transfers` and `--concurrency` of `TransferClient`) | what clients TRY to send | in the closed model it falls when the server slows down |
| completed throughput | `throughput_rps` (all measured responses) and `status_201` per second | what finished | `throughput_rps` counts 422 and 503 responses; use `status_201 / measured_seconds` (or `committed / (elapsed_ms / 1000)` from `TransferClient`) for useful work |
| concurrent users versus concurrent requests | `--users` / `--concurrency` versus `pool.active` and `pool.pending` of `GET /admin/stats` | users think, requests are in flight | 100 users against a pool of 10 means at most 10 requests inside PostgreSQL and the rest waiting for a connection |
| latency p50, p95, p99, max | `p50_ms` etc. of `LoadGenerator` | completed measured responses only | timeouts and connection errors have no sample in those keys: `percentiles_optimistic=true` (17 section 8 item 64); `p95_incl_timeouts_ms` and `p99_incl_timeouts_ms` add timeouts as censored lower bounds |
| error and timeout rates | `status_422`, `status_503`, `status_504`, `timeouts`, `connection_errors`, `dropped`, `unexpected`; `TransferClient`: `insufficient`, `try_again`, `db_busy`, `deadline`, `other`, `errors_by_code` | refused, shed, failed, abandoned | a 503 is a CONTROLLED response, not a crash; a 422 is a business answer |
| attempts | `attempts_total` and `attempts_max` of `TransferClient` (committed transfers only); the `attempts` field of each 201 response | retries paid by the winners | replays and failures carry no attempt count |
| the 12 transfer counters | `GET /admin/stats` `transfers` section (token required): `attempts`, `committed`, `replayed`, `retries`, `insufficientFunds`, `serializationFailures`, `deadlocks`, `versionConflicts`, `lockTimeouts`, `mongoTransient`, `exhausted`, `injectedFailures` | see the counters table below | in-process, reset by `POST /admin/stats/reset` and on restart |
| pool gauges | `GET /admin/stats` `pool` (`active`, `idle`, `pending`, `total`, `max`) | Hikari state; `pending` is requests waiting for a connection | `-1` or 0 before the pool starts |
| Hikari metrics | `/actuator/metrics/hikaricp.connections.pending?tag=pool:pocketbank`, `.active`, `.acquire`, `.usage`, `.timeout` | acquisition wait and usage time | metric names UNVERIFIED (verify on the Mac) |
| database sessions and waits | `bash scripts/db.sh activity` (`app_connections`, `active_sessions`, `waiting_sessions` = sessions with `wait_event_type = 'Lock'`) | what PostgreSQL really runs | sampled, not continuous; `db.sh locks` defines `waiting_sessions` differently (17 section 8 item 76) |
| row-lock waits | `bash scripts/db.sh locks` (blocked sessions, `pg_blocking_pids`, `pg_locks` joined with `pg_stat_activity`; keys `waiting_sessions`, `blocking_pids`) and the container log lines of `log_lock_waits` (`docker logs pocketbank-w03-db`) | who waits for whom and for how long | `pg_stat_statements` is NOT available (17 section 8 items 68 and 54): there is no per-statement ranking, no statement counts |
| query plans | `bash scripts/db.sh plan` and `GET /lab/statement?account=PL-0007&variant=indexed\|unindexed` | `EXPLAIN (ANALYZE, BUFFERS)` of the statement query | plan shape is the planner's choice: UNVERIFIED |
| CPU, memory, GC | `top -pid "$(cat .run/pocketbank.pid)"` (macOS; the pid file name is as written by `start.sh`: verify on the Mac), `docker stats --no-stream pocketbank-w03-db`, `/actuator/metrics/jvm.memory.used`, `jvm.gc.pause`, `process.cpu.usage` | resource pressure | the generator shares the CPU (section 6) |
| thread state | `bash scripts/thread-dump.sh` (`blocked_threads`, `runnable_threads`, `waiting_threads`) and `jcmd PID Thread.print` | where request threads wait | a thread waiting on a row lock sits in a socket read inside the JDBC driver, NOT in a monitor |
| JVM events | JFR: `bash scripts/start.sh --jfr .run/pb.jfr`, `bash scripts/jfr.sh dump|summary FILE`, `jcmd PID JFR.check` | allocation, GC, CPU, socket reads | `jfr.sh locks` counts `jdk.JavaMonitorEnter` events only: JVM monitor contention. PostgreSQL row-lock waits never appear there, so it cannot diagnose S03-06, S03-07 or S03-10 (17 section 8 item 77); use `db.sh locks`. A recording may contain the environment, hence secrets (17 section 8 item 75): see section 11 |

Meaning of the 12 counters (all PREDICTED shapes, nothing measured):

| Counter | Counts | Healthy uncontended | Rises when |
|---|---|---|---|
| `attempts` | every engine call, retries included | equals `committed` + `replayed` + refusals | contention causes retries |
| `committed` | transfers that moved money | number of 201 answers | - |
| `replayed` | answers from a known idempotency key | 0 unless clients repeat keys | duplicate flood, client retries |
| `retries` | attempts scheduled again after a retryable failure | 0 | deadlocks, 40001, 55P03, optimistic version conflicts |
| `insufficientFunds` | 422 business refusals | 0 | an account is drained (S03-04) |
| `serializationFailures` | SQLSTATE 40001 | 0 at READ COMMITTED with the conditional update | REPEATABLE READ or SERIALIZABLE with overlapping writers (S03-03) |
| `deadlocks` | SQLSTATE 40P01 | 0 with lock order ID | lock order REQUEST with opposite directions (S03-06) |
| `versionConflicts` | optimistic `version` predicate matched 0 rows | 0 | OPTIMISTIC on a hot row |
| `lockTimeouts` | SQLSTATE 55P03 (waited longer than `lock_timeout` 3 s) | 0 | a lock holder keeps a row more than 3 s (long gap, stuck session) |
| `mongoTransient` | Mongo transient transaction labels (UNVERIFIED variant) | 0 | WriteConflict on the ledger id counter or an election |
| `exhausted` | requests that used all attempts and answered 503 `try_again` | 0 | retry storm |
| `injectedFailures` | lab `failAt` failures | 0 | scenario S03-05 only |

Dashboards: none exist in Week 03 (Prometheus and Grafana arrive in Week 20); the table above is the metric query set, used by hand.

## 4. Little's Law and related laws

**Little's Law.** In a stable system, L = lambda x W: the average number in the system equals the arrival (equal to completion) rate times the average time in the system. Applied to the connection pool as the "system": L is the number of busy connections (at most N), W is the transaction hold time, so the completion rate is at most lambda_max = N / W.
The law is an identity for stable averages; it is not a guarantee during overload (when arrivals exceed N / W the queue grows, W includes waiting, and averages are not stable).

**Two ceilings, and the lower one wins.** A transfer needs a connection (pool bound N / W) AND two row locks held until commit (row bound 1 / W_lock per account row). Many accounts: the pool bound dominates. One hot account: the row bound dominates and is independent of N.

Worked examples (all ILLUSTRATIVE, upper bounds before overhead, from A-10 and A-11):

| Case | N | W | Bound | Source of W |
|---|---|---|---|---|
| many accounts, default pool | 10 | 6-15 ms | 667-1,667 transfers per second (the laptop CPU, the JVM and the generator will bind first: ESTIMATE hundreds per second) | A-10 |
| pool `--pool 3` (S03-10 part B) | 3 | 1,500 ms lab gap | 2 per second | A-13 |
| lab gap 200 ms, pool 10 | 10 | 200 ms | 50 per second | A-13 |
| S03-04 and S03-02 style load | 10 | 6-15 ms | the same 667-1,667 | A-10 |
| one hot account (row lock) | 1 (row) | 3-8 ms | 125-333 transfers per second, whatever the pool or the thread count | A-11 |
| one hot account with a 200 ms lab gap | 1 (row) | 200 ms | 5 per second | A-13 |
| unindexed statement query, pool 10 | 10 | 5-30 ms | 333-2,000 per second, and every second of it spends connections that transfers needed | A-14 |
| indexed statement query, pool 10 | 10 | 0.1-1 ms | 10,000-100,000 per second (the JVM binds first) | A-14 |

**Why the first locked row matters (from the code).** The lock order is ID by default: the row with the smaller id is locked first and kept to the commit. When every transfer goes TO ACC-A (the `hot-account` mode: from a random other account to ACC-A), ACC-A has the smallest id, so every transfer locks the hot row FIRST (the credit runs first because the source id is larger) and holds it for the whole rest of the transaction (A-11). With a hot account whose id is the LARGEST, every transfer
locks the random account first and the hot row last, so the hot row is held for one UPDATE round trip less (its own UPDATE, the three INSERTs and the commit are inside the hold, the other account's UPDATE is not). The difference is about one statement of the seven (ESTIMATE: well under a millisecond to about one millisecond), so it moves the ceiling by a modest factor only; the point is that the ORDER of the locks, which the id naming decides, is a performance parameter
as well as a deadlock parameter (ILLUSTRATIVE, not measured).

**Hot-account ceiling.** If each transfer holds the hot row for W_lock seconds, at most one transfer can be inside that section at any instant, so throughput on that row is at most 1 / W_lock. A pool of 10 does not raise it; it only lets up to 10 transfers sit waiting inside the database (each holding a connection), so the 11th request waits up to 1 s for a connection and then answers 503 `db_busy`.
Expected wait of the last of k queued transfers: k x W_lock (for example 9 x 5 ms = 45 ms), far below `lock_timeout` 3 s, so a plain hot account shows high latency but no lock timeouts; add the lab gap (A-13) and the waits stack up: a second request waits about 2 s behind one gap of 2000 ms, a third request would wait about 4 s and reach `lock_timeout` 3 s (SQLSTATE 55P03, retried, then 503 `try_again`).

**Optimistic locking turns a hot row into a retry storm (ILLUSTRATIVE model).** With OPTIMISTIC every writer reads the version, writes only if it is unchanged and retries on a miss. With k writers in lockstep on one row exactly one wins each round. With at most 5 attempts, k = 20 writers produce 20 + 19 + 18 + 17 + 16 = 90 attempts for 5 commits and 15 requests that end as 503 `try_again` (exhausted); that is 18 attempts per commit, 17 of them wasted.
The full-jitter backoff (ceilings 10, 20, 40, 80 ms) spreads the retries, so real runs should do better than lockstep, but the shape (attempts grow roughly with k squared, commits per unit time do not grow) is the point. CONDITIONAL_UPDATE and PESSIMISTIC queue on the row lock instead: waiting, no wasted attempts, no version conflicts.
Optimistic locking is cheap when conflicts are rare and expensive when they are not: it is a bet on low contention (S03-07 shows both profiles).

**Why a bigger pool or more threads can make saturation worse.**

1. More concurrent sessions than cores: PostgreSQL backends compete for CPU and cache; each statement takes longer (hold time W grows), so N / W may fall as N rises past the knee of the curve.
2. Lock convoys: all transfers on a hot account need the same row; extra connections only add waiters on one lock (A-11); the row serialises at 1 / W_lock whatever N is, and sharding the database does not help one row ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)).
3. Waiting holds a connection: a transfer blocked on a row lock owns a pooled connection while it waits, so one slow transaction (a lab gap, an unindexed scan, a stuck client) removes capacity from every other transfer; with a pool of 3 and eight 1.5 s holders, five requests find no connection and answer 503 `db_busy` after 1 s (S03-10 part B).
4. Deadlock probability rises with concurrency: with lock order REQUEST and opposite directions, the more transfers in flight the more cycles; each costs `deadlock_timeout` (500 ms in Compose, 1 s by default) before PostgreSQL picks a victim, and a retry. Lock order ID removes the cycles (S03-06 part B).
5. Higher isolation levels add aborts: REPEATABLE READ and SERIALIZABLE answer a concurrent update with 40001, which is retried, so the same load costs more attempts (S03-03).
6. Timeouts after work started: a request that waited and then times out wastes the work already done; retries multiply offered load, and a client that retries without the same Idempotency-Key risks duplicates (17 section 8 item 18).
7. Latency tails: with a fixed arrival rate, queueing delay grows sharply as utilisation approaches 100 percent; averages hide it.

Utilisation view (ILLUSTRATIVE): utilisation rho = lambda x W / N. At rho = 0.5 queueing is small; at rho = 0.9 waits are several times W; at rho above 1 the queue is unbounded (here: 503 `db_busy` after 1 s).

**Backoff and worst case of one request (facts from the code, PREDICTED arithmetic).** The wait after failed attempt n is a uniform random value in [0, ceiling(n)] with ceiling(n) = min(200, 10 x 2^(n-1)): 10, 20, 40, 80 ms after attempts 1 to 4; the policy would give 160 ms after attempt 5 and 200 ms from attempt 6, but with `max-attempts` 5 there is no sleep after attempt 5 and the cap is never waited.
So the backoff adds at most 150 ms in total (10 + 20 + 40 + 80), mean about 75 ms. Each attempt is bounded by the 5 s transaction timeout (a lock wait by `lock_timeout` 3 s, a statement by `statement_timeout` 5 s), and each attempt may first wait up to 1 s for a pooled connection. The worst case of one request is therefore about 5 x 5 s + 150 ms = 25.15 s plus connection waits (up to 5 x 1 s: about 30 s, ESTIMATE).
This is a bound, not a typical value: a client with a 10 s timeout can give up while the server is still retrying, and the transfer may still commit afterwards (17 section 8 item 18: the same Idempotency-Key makes the client's retry safe). `start.sh --max-attempts N` (1..50; the application refuses above 20, 17 section 8 item 72) changes the bound.

## 5. Open versus closed workload models

| | Closed (`LoadGenerator --users N`, and `TransferClient` workers) | Open (`LoadGenerator --rate R`) |
|---|---|---|
| model | N virtual users each send the next request when the previous finishes | requests are scheduled at R per second whatever the server does |
| offered load | falls when the server slows down (self-throttling) | constant |
| overload shape | hidden: latency rises, throughput stalls, but arrivals shrink | visible: queue and latency grow, `dropped` appears when more than `--max-inflight` are outstanding (default 256) |
| latency measured from | the actual send time | the INTENDED send time (queueing inside the generator is counted) |
| good for | capacity of a bounded user population, pool and row-lock bound experiments | what happens when the world does not wait (a payday burst) |

Both exist in `LoadGenerator` (`--users 1..200`, `--rate 1..2000`; neither means 4 closed users). `TransferClient` is a closed single wave: C worker threads (1..100) start together on a latch and each sends its next transfer when the previous answers, until N transfers (1..2000) are done; it reports `elapsed_ms` for the whole wave, not a latency distribution.
The scenarios use the closed model because their question is "how many succeed and are the books right with N users"; the payday burst of section 8 uses the open model through `LoadGenerator`.

## 6. Coordinated omission and generator saturation

Coordinated omission: a generator that waits for each response before sending the next one under-counts the slow period, because the requests that SHOULD have been sent during the stall are never sent and never timed. In the closed model this is the model itself (the user is blocked), so read closed-model latency as "latency seen by a user who waits", not "latency of a given arrival rate".
The open model counters it by timing from the intended send time. `generator_max_lag_ms` reports the largest delay between the intended and actual send of any request: if it is large (hundreds of ms) the generator, not the server, was the bottleneck; discard or redo the run. `dropped > 0` means the arrival schedule could not be kept within `--max-inflight`.
`TransferClient` does not time individual transfers at all, so it cannot show coordinated omission; its `elapsed_ms` includes the slowest request, so it is a wave duration, not a percentile.
Generator saturation on a laptop: the generator JVM, the application JVM, PostgreSQL in Docker and the Docker VM share the CPU; at 100 to 200 users the generator itself may use a core; watch `top` and the thermal throttling notes of [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md). A run with `percentiles_optimistic=true` is flagged: quote `p95_incl_timeouts_ms` and `p99_incl_timeouts_ms` as lower bounds instead.

## 7. Laptop limits and a safe ramp

- Start at 10 virtual users, then 50, then 100 (spec 7A.D); never above 200 locally (`LoadGenerator --users` is capped at 200 and `TransferClient --concurrency` at 100; `--rate` at 2000 but stay at or below 200 per second here). Never target anything but loopback (both tools refuse other hosts).
- Money safety: a load run spends simulated money; with transfers of 50000 against 1000000 a single account pair runs dry after 20 net transfers in one direction, which turns later requests into 422 `insufficient_funds` and hides the contention you wanted to see. Use `opposite` or `mixed` modes, a small `--amount` (for example 1000) or reseed with a larger balance (`bash scripts/seed.sh --balance 100000000`, the maximum).
- Prefer a small pool and a long gap to reproduce saturation (pool 3 and 1.5 s holds saturate with eight requests) instead of large load: saturation is a ratio, not an absolute.
- Keep duration short (`--duration` 1..120 s, default 10; the scenarios use 12 to 15 s plus a 1 to 2 s warm-up).
- One experiment at a time; wait for `pool.active` and `pool.pending` to return to 0 and `waiting_sessions=0` between runs; restart the instance when changing the pool, the persistence adapter or the retry limit. Never start a second application instance against the same database during a run.
- Watch Docker memory and thermals; repeat each cell at least three times, five for a decision, and report the spread (min, median, max), not one number.
- macOS file descriptors: see [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) if you raise users or rates and see `connection_errors`.

Safe ramp table (PREDICTED expectations, not asserted):

| Step | Profile | Users or concurrency | Expected on defaults (ILLUSTRATIVE) |
|---|---|---|---|
| 1 | LP-01 steady transfers, 20 accounts | 10 | all 201; `retries` 0 with lock order ID; waits only when two transfers share an account |
| 2 | LP-01 | 50 | mostly 201; a few 503 `db_busy` when more than 10 requests are inside the database for more than 1 s each |
| 3 | LP-01 | 100 | a visible share of 503 `db_busy`; p95 of the 201s stays moderate; every committed transfer still reconciles |
| 4 | LP-02 hot account | 10, 50, 100 | throughput flat near the row bound while latency grows with concurrency; `db_busy` appears first at 50 to 100 |
| 5 | LP-04 opposite storm with lock order REQUEST | 10 | `deadlocks` rise, every deadlock costs about 500 ms; never above 20 here (a storm of cycles) |

## 8. Load commands

Working directory `week-03`. Start the application first (`bash scripts/start.sh`, or with `--lab` where a lab option is used; flags are named per command). The load tools are plain Java programs compiled by the scripts (`target/classes`; verify on the Mac that the first script call compiles them): `LoadGenerator` is called through `scripts/load.sh` (it saves the output under `.run/results/`),
and `TransferClient` through `java -cp target/classes com.senior.pocketbank.lab.TransferClient`. `--expect-statuses` makes `LoadGenerator` count anything else as `unexpected`. The application answers overload with 503 (`db_busy`, `try_again`) and never with 429. Neither tool ever takes a secret on its command line (`--token-env NAME` names an environment variable; the transfer endpoints need no token).

Define a run id once per shell so that idempotency keys are unique per run (a repeated key replays the earlier transfer instead of moving money; `{n}` restarts at 0 on every `LoadGenerator` run):

```bash
# working directory: week-03
RUN_ID="$(date +%H%M%S)"
```

| ID | Profile | Command (after `bash scripts/start.sh`; seed first where stated) | Expected statuses | Notes |
|---|---|---|---|---|
| L-01 | LP-01 steady transfers, 10 users, many accounts | `bash scripts/seed.sh --accounts 20 --balance 100000000`, then `java -cp target/classes com.senior.pocketbank.lab.TransferClient --transfers 500 --concurrency 10 --mode random-pairs --accounts 20 --amount 1000 --seed 1 --expected-total 2000000000` | 201 (503 `db_busy` rare) | prints `committed`, `try_again`, `db_busy`, `elapsed_ms`, `total_ok` |
| L-02 | LP-01, 50 users | same with `--transfers 1000 --concurrency 50` | 201, some 503 | |
| L-03 | LP-01, 100 users | same with `--transfers 2000 --concurrency 100` | 201 and 503 | `--concurrency` maximum is 100 |
| L-04 | LP-01 as a timed closed run on one fixed pair | `bash scripts/load.sh --name l04 -- --base http://127.0.0.1:20301 --method POST --path /transfers --header "Idempotency-Key=l04-$RUN_ID-{n}" --body '{"from":"ACC-A","to":"ACC-B","amountMinor":100}' --users 10 --duration 30 --warmup 5 --expect-statuses 201,422,503 --label l04` | 201, 503 | gives latency percentiles (the fixed pair makes it a hot pair: it measures the row bound of two accounts, not many accounts) |
| L-05 | LP-02 burst on a hot account | `bash scripts/seed.sh --accounts 10 --balance 100000000`, then `... TransferClient --transfers 500 --concurrency 20 --mode hot-account --accounts 10 --amount 1000 --expected-total 1000000000` | 201, 503 | every transfer goes TO ACC-A: the hot row is locked FIRST (section 4); compare `elapsed_ms` with L-01 at the same concurrency |
| L-06 | LP-02, hot account with each strategy (lab) | `bash scripts/start.sh --lab`, then L-05 three times adding `--lab-json '"strategy":"CONDITIONAL_UPDATE"'`, `'"strategy":"PESSIMISTIC"'`, `'"strategy":"OPTIMISTIC"'`; `stats/reset` and reseed before each | 201, optimistic 503 `try_again` | this is S03-07 high contention; read `retries`, `versionConflicts`, `exhausted` |
| L-07 | LP-03 mixed read and transfer | terminal 1: `bash scripts/load.sh --name l07-reads -- --base http://127.0.0.1:20301 --path /accounts --users 40 --duration 20 --warmup 2 --expect-statuses 200,503 --label l07-reads`; terminal 2 at the same time: L-01 with `--transfers 1000 --concurrency 10` | 200 / 201, 503 | reads are short; a read on `/audit/reconciliation` is heavier (L-08) |
| L-08 | LP-03 with the audit read in the mix | like L-07 but terminal 1 uses `--path /audit/reconciliation --users 5` | 200, 503 | reconciliation reads in ONE read-only REPEATABLE READ transaction and scans the ledger: its hold time grows with the ledger size (it never takes row locks, so it does not block transfers, but it holds a connection) |
| L-09 | LP-04 opposite-direction storm, lock order ID (default) | `... TransferClient --transfers 200 --concurrency 20 --mode opposite --amount 1000 --expected-total 2000000` | 201 | PREDICTED `deadlocks` 0 |
| L-10 | LP-04 opposite-direction storm, lock order REQUEST (lab) | `bash scripts/start.sh --lab`, then `... TransferClient --transfers 40 --concurrency 10 --mode opposite --amount 1000 --lab-json '"lockOrder":"REQUEST","gapMs":200' --expected-total 2000000` | 201 (some after retries), possibly 503 `try_again` | PREDICTED `deadlocks` > 0, `retries` > 0; keep concurrency at 10 (S03-06 form) |
| L-11 | LP-05 recovery after pool saturation | `bash scripts/start.sh --lab --pool 3`, then `... TransferClient --transfers 8 --concurrency 8 --mode same-direction --amount 1000 --lab-json '"gapMs":1500'`, then poll `GET /admin/stats` until `pool.pending` is 0 and send one normal transfer | 201, 503 `db_busy` | S03-10 part B |
| L-12 | slow statement versus fast statement | `bash scripts/seed-plan-lab.sh`, then `bash scripts/load.sh --name l12-noidx -- --base http://127.0.0.1:20301 --path '/lab/statement?account=PL-0007&variant=unindexed' --users 20 --duration 15 --warmup 2 --label l12-noidx` and the same with `variant=indexed` (lab mode on) | 200 | S03-09 form; compare `throughput_rps` and p95, and read `bash scripts/db.sh plan` |
| L-13 | JDBC versus JPA | `bash scripts/start.sh --persistence jpa`, then L-01 and L-05 again | 201 | S03-11; compare `elapsed_ms`; statement counts are NOT collected (no `pg_stat_statements`, 17 section 8 items 54 and 68) |
| L-14 | PostgreSQL versus MongoDB (UNVERIFIED) | `bash scripts/start.sh --persistence mongo` after `bash scripts/db-up.sh --mongo`, then L-05 | 201, 503 `try_again` | S03-12; the ledger id counter is one hot document (17 section 8 item 51): expect `mongoTransient` and `exhausted` to rise even with many accounts |

The correctness check after each transfer run (never skip it, see section 14):

```bash
# working directory: week-03
bash scripts/db.sh invariants
```

Sampling the counters during a run without putting the admin token on a command line (curl reads its configuration, including the header, from standard input; `printf` is a shell builtin, so the token is not in any process listing):

```bash
# working directory: week-03; a second terminal while a load runs
printf 'header = "X-Admin-Token: %s"\n' "$(cat .run/admin-token)" | curl -sS -K - http://127.0.0.1:20301/admin/stats
```

Seeding changes the fixture that the running application serves (the admin reset is performed by `seed.sh`), and `GET /admin/stats` counters are cumulative since the last reset: call `POST /admin/stats/reset` (through the same stdin-header technique) between runs so that each run's counters start at zero.

## 9. Blank result templates

Run header (one per run; copy, fill, never leave out):

| Field | Value |
|---|---|
| Run id, date | |
| Hardware (model, chip, cores, RAM), Docker Desktop memory and CPUs | |
| OS, JDK (`java -version`), Spring Boot, HikariCP, PostgreSQL versions | |
| Start flags and effective values (printed by `start.sh`: persistence, pool, max attempts, strategy, isolation, lock order) | |
| Dataset: accounts, balance per account, total | |
| Profile and command line (copy from section 8) | |
| Warm-up s, duration s or transfers, users or concurrency or rate | |
| Repeat number (of at least 3) | |

Results:

| Metric | Value |
|---|---|
| `committed`, `replayed`, `insufficient`, `try_again`, `db_busy`, `deadline`, `other` (`TransferClient`) | |
| `errors_by_code`, `attempts_total`, `attempts_max`, `elapsed_ms` | |
| `sent`, `measured_completed`, `measured_seconds`, `throughput_rps` (`LoadGenerator`) | |
| `status_201` per second (useful throughput) | |
| `status_200`, `status_422`, `status_503`, `status_504` | |
| `timeouts`, `connection_errors`, `dropped`, `unexpected` | |
| p50, p95, p99, max (ms); `percentiles_optimistic`; `p95_incl_timeouts_ms`, `p99_incl_timeouts_ms` | |
| `generator_max_lag_ms` | |
| `total_balance_minor`, `total_ok` | |

The 12 transfer counters after the run (after a reset before it):

| attempts | committed | replayed | retries | insufficientFunds | serializationFailures | deadlocks | versionConflicts | lockTimeouts | mongoTransient | exhausted | injectedFailures |
|---|---|---|---|---|---|---|---|---|---|---|---|
| | | | | | | | | | | | |

Saturation evidence:

| Evidence | Value |
|---|---|
| max `pool.active`, max `pool.pending` (`/admin/stats`) | |
| max `app_connections`, `active_sessions`, `waiting_sessions` (`db.sh activity`) | |
| `db.sh locks`: `waiting_sessions`, `blocking_pids` at the peak | |
| lock-wait and deadlock lines in `docker logs pocketbank-w03-db` (count, longest wait) | |
| CPU of app JVM, database container; heap used; GC pauses | |
| plan of the statement under test (`db.sh plan`) | |

Before and after (same workload, same machine):

| Metric | Before (config A) | After (config B) | Change | Regression? |
|---|---|---|---|---|
| | | | | |

Assumption register (every ASSUMPTION used in a calculation, with the measured replacement once known):

| ID | Assumed | Measured | Date |
|---|---|---|---|
| A-10 | 6-15 ms | | |
| A-11 | 3-8 ms | | |
| A-12 | `synchronous_commit` on | | |
| A-14 | 5-30 ms versus 0.1-1 ms | | |
| A-15 | 97 usable | | |
| A-16 | 5-10 MiB per backend | | |

## 10. Predicted behaviour (from the code, not measured)

| Situation | PREDICTED behaviour | Why |
|---|---|---|
| healthy transfer A to B 50000 | 201 in a few to a few tens of milliseconds; `attempts` 1 | seven round trips (A-09) |
| 200 mixed transfers, 10 threads (the pool size), default strategy (S03-02) | all committed or a few `db_busy`; total unchanged; `deadlocks` 0 | lock order ID; both rows locked in id order |
| 30 transfers of 50000 from an account holding 100000, 10 at a time (S03-04) | exactly 2 commit, 28 answer 422; `try_again` 0, no `db_busy` at concurrency 10 | the funds check and the debit are one conditional UPDATE; 10 = pool size |
| hot account, 20 threads, conditional update | throughput bounded by 1 / W_lock (125-333 per second); latency grows with concurrency; no lock timeouts; no retries | row lock queue (section 4) |
| hot account, 100 threads | many 503 `db_busy` after 1 s: the 11th request waits for a connection that never frees in time | 10 connections all waiting on one row |
| hot account, OPTIMISTIC, 20 threads | many `versionConflicts` and `retries`; some `exhausted` (503 `try_again`); committed money is still correct | retry storm model, section 4 |
| hot account, PESSIMISTIC | like conditional update, slightly longer lock hold (an extra `SELECT ... FOR UPDATE` round trip) | one more statement inside the lock |
| low contention (10 accounts, random pairs) | still frequent short waits: two concurrent transfers share an account with probability about 38 percent (1 - C(8,2) / C(10,2) = 17/45) | birthday-style overlap; "low contention" is relative |
| opposite storm, lock order ID | `deadlocks` 0, `retries` 0 | no lock cycle can form |
| opposite storm, lock order REQUEST with a 200 ms gap | `deadlocks` > 0; each costs about `deadlock_timeout` 500 ms, then a retry; typically all commit, `exhausted` rare | the victim is retried up to 5 times |
| REPEATABLE READ or SERIALIZABLE with the unsafe strategy | `serializationFailures` > 0, retries, consistent end state | 40001 is retryable |
| pool 3, eight 1.5 s holders | the first holders run, the rest wait; about five requests wait 1 s and answer 503 `db_busy`; recovery as soon as holders finish | 8 requests, 3 connections |
| lab gap 2000 ms, then a second transfer on the same account | the second waits about 2 s on the row lock, then commits; no lock timeout (3 s) | S03-10 part A |
| unindexed versus indexed statement endpoint under 20 users | the unindexed variant is slower by a large factor (ESTIMATE one to two orders of magnitude) and uses more connection time | sequential scan of 100000 rows versus an index range scan |
| JPA instead of JDBC | same invariants; roughly the same throughput, more statements per transfer possible (flushes); not measured | S03-11 reports counters only |
| Mongo variant under hot-account load (UNVERIFIED) | frequent transient errors on the ledger id counter, `mongoTransient` and `exhausted` rise, 503 `try_again` | one counter document written by every transaction |
| statement over `statement_timeout` 5 s | SQLSTATE 57014 -> 504 `deadline_exceeded`, not retried | the mapping is unit-tested at the classifier only (10 P-04) |

## 11. Resource constraints

- Application JVM: `--heap 512m` default (A-05); the workloads allocate little. Heap pressure is a Week 01 topic; here GC is a sanity check only. A JFR recording is useful for allocation rate and socket-read time: start it with `bash scripts/start.sh --jfr .run/pb.jfr` (that script disables the environment event; the exact option syntax is UNVERIFIED on the Mac), then `bash scripts/jfr.sh summary .run/pb.jfr` after `bash scripts/jfr.sh dump .run/pb.jfr`.
  `bash scripts/jfr.sh start` on a running JVM now switches the environment event off like `start.sh --jfr` (17 section 8 item 75, FIXED by reading; the option syntax is UNVERIFIED, check C-20: `jfr summary FILE` should list no `jdk.InitialEnvironmentVariable` events). Treat every `.jfr` as sensitive anyway, never share or commit it, and delete `.run/` afterwards.
- `jcmd PID Thread.print` (via `bash scripts/thread-dump.sh`) shows request threads parked in socket reads while they wait for PostgreSQL row locks: many such threads with a small `pool.active` means the wait is in the database, not in the JVM.
- Database container: 512 MiB memory limit, 128 MiB shared memory, `max_connections=100` (A-06). `docker stats --no-stream pocketbank-w03-db` should stay below the limit; an OOM-killed container shows `OOMKilled=true` in `docker inspect`. The Mongo container has a 1 GiB limit (UNVERIFIED).
- PostgreSQL tools used for diagnosis: `pg_stat_activity` (through `db.sh activity`), `pg_locks` and `pg_blocking_pids` (through `db.sh locks`), `EXPLAIN (ANALYZE, BUFFERS)` (through `db.sh plan` or `GET /lab/statement`), and the container log for `log_lock_waits` and deadlock reports. `pg_stat_statements` is NOT available: do not look for it (17 section 8 item 68).
- CPU: generator JVM, app JVM and the database VM share the machine; a laptop on battery or hot throttles.
- Disk: JFR files and thread dumps under `.run/` (delete with `bash scripts/reset.sh --yes`); the database volume grows with the ledger (one transfer adds one `transfers` row and two `ledger_entries` rows; the idempotency keys never expire, 17 section 8 item 18).
- Ports and fds: loopback only; Tomcat `max-connections=2000` is far above the 200-user cap.

## 12. Tuning experiments

Run one at a time; fill the section 9 tables; compare before and after under the same workload; report regressions. Every result table below is BLANK.

| ID | Question | Change | Workload | PREDICTED direction | Scenario |
|---|---|---|---|---|---|
| E-01 | does the pool bound track pool / hold? | `--pool 2`, `5`, `10`, `20` | L-11-like holds, then L-01 | with long holds successes per second rise with the pool (bound N / gap); with fast transfers the pool stops mattering above a few connections | S03-10 (pool 3) |
| E-02 | does a bigger pool help a hot account? | L-05 at `--pool 5` versus `--pool 10` versus `--pool 30` | L-05 | no gain in committed per second (the row is the limit); more `pool.active` all waiting on one row; possibly worse latency | extends S03-07 high contention |
| E-03 | conditional update versus pessimistic versus optimistic, low contention | `--lab-json` strategy per run | L-01 shape on 10 accounts | all three near each other; optimistic has a few `versionConflicts` | S03-07 |
| E-04 | the same, high contention | strategy per run | L-05 / L-06 | conditional update and pessimistic queue (no conflicts); optimistic shows the retry storm and `exhausted` | S03-07 |
| E-05 | retry budget | `--max-attempts 1`, `3`, `5`, `10` with OPTIMISTIC on the hot account | L-06 optimistic | `exhausted` falls as attempts rise, wasted `attempts` rise; `try_again` share is the price of a small budget | S03-07 (budget via `start.sh`) |
| E-06 | isolation level cost | `--isolation READ_COMMITTED`, `REPEATABLE_READ`, `SERIALIZABLE` as the default with the correct strategy | L-01 and L-05 | READ COMMITTED: no `serializationFailures`; higher levels: `serializationFailures` > 0 under overlap and more `attempts`; same money | S03-03, S03-08 |
| E-07 | lock order | `--lock-order ID` versus `REQUEST` (lab) | L-09 / L-10 | ID: `deadlocks` 0; REQUEST: `deadlocks` > 0 and extra latency of about 500 ms per victim | S03-06 |
| E-08 | `deadlock_timeout` | not a flag: edit `compose.yaml` temporarily to 100ms and 1s, recreate the container, repeat L-10 (verify on the Mac; revert afterwards) | L-10 | victim latency follows `deadlock_timeout`; a short value runs the deadlock check sooner (a little more CPU when many sessions wait) and also writes more `log_lock_waits` lines; it never turns a plain lock wait into a false deadlock | S03-06 |
| E-09 | indexed versus unindexed statement query | `variant=indexed` versus `unindexed` | L-12 | indexed several times to orders of magnitude faster; transfers sharing the pool are slower while the unindexed load runs | S03-09 |
| E-10 | JDBC versus JPA | `--persistence jpa` | L-01, L-05 | same invariants; similar or slightly slower; statement counts not collected | S03-11 |
| E-11 | PostgreSQL versus MongoDB (UNVERIFIED) | `--persistence mongo` | L-05 | Mongo shows transient retries from the single ledger id counter even with many accounts | S03-12 |
| E-12 | cost of a long transaction | `gapMs` 0, 50, 200, 1000 on the hot account | L-05 with `--lab-json '"gapMs":N'` | hot-account ceiling falls to about 1 / (gap + W_lock): 5 per second at 200 ms | S03-10 |
| E-13 | unbounded wait versus fail fast | `connection-timeout` is fixed at 1000 ms (no flag): observe `db_busy` share at 50 and 100 users with pool 10 | L-02, L-03 | `db_busy` appears when the queue wait exceeds 1 s; shortening it (by editing the property, verify on the Mac) sheds sooner, lengthening it raises tail latency | none (manual) |

## 13. Interpretation guide

| Symptom | Likely cause | Check | Action |
|---|---|---|---|
| many 503 `db_busy`, `pool.pending > 0`, sessions equal the pool | pool too small or holders slow | `db.sh activity`, `db.sh locks` | shorten transactions first, then size the pool; keep the timeout short |
| `pool.active` equals the pool and `waiting_sessions` high | lock queue (hot row or a long holder) | `db.sh locks`: `blocking_pids` | find the holder; remove the hot row or the long transaction; a bigger pool will not help |
| high p95 with idle CPU | waiting: pool queue, row locks | `pool.pending`, `db.sh locks`, thread dump (threads in socket reads) | remove the wait source |
| throughput flat while users grow | the bound N / W or a single row | Little's Law arithmetic; hot-row run | raise N only if the database has head-room and the row is not the limit; else reduce W or split the row |
| throughput falls when the pool grows | database contention (CPU, locks) | `active_sessions` far above cores; statement times grow | lower the pool |
| `deadlocks` > 0 under the default configuration | lock order REQUEST or a code path that locks in another order | `start.sh` printed lock order; container log "deadlock detected" | restore lock order ID (never default to REQUEST outside lab mode) |
| `retries` and `exhausted` rise on one account | optimistic strategy on a hot row | strategy in the request or the default | switch to conditional update or pessimistic; or remove the hot row |
| `lockTimeouts` > 0 | a holder kept a row longer than 3 s | `db.sh locks`, lab gap, a stuck client transaction | shorten the holder; do not raise `lock_timeout` to hide it |
| 504 `deadline_exceeded` | statement over 5 s | container log; the slow statement | find the slow statement (`db.sh plan`); an unindexed scan |
| `serializationFailures` > 0 | isolation REPEATABLE READ or SERIALIZABLE with overlap | `start.sh` printed isolation | expected there; retry is the design; keep the budget in mind |
| 503 `try_again` with the same Idempotency-Key succeeding later | retry budget exhausted by contention | `exhausted` counter | client retries with the SAME key (safe); reduce contention |
| `total_ok=false` or `inv_*_ok=false` after a run | a correctness defect, or the UNSAFE strategy was used on purpose | which strategy and flags | stop; this is not a performance result |
| `dropped > 0` or large `generator_max_lag_ms` | the generator is saturated | `top` | lower the rate or users; discard the run |
| many 422 `insufficient_funds` in a run that should not see them | the fixture ran dry (section 7) | balances | reseed with a larger balance or use `opposite` mode |

## 14. Correctness gates for every performance run

After EVERY run, before recording numbers:

```bash
# working directory: week-03
bash scripts/db.sh invariants
# required: inv_total_ok=true, inv_ledger_ok=true, inv_paired_ok=true, inv_nonneg_ok=true (and a zero exit status)
```

Also required: `total_ok=true` in the `TransferClient` output when `--expected-total` was given (its exit status 3 means false), `GET /audit/reconciliation` with `"ok":true`, `unexpected=0` for `LoadGenerator` (every status was in `--expect-statuses`), `connection_errors=0`, no `5xx` other than the controlled 503 and 504, and no `internal_error` line in the application log.
For hot-account runs compare `committed` with the number of ledger entries divided by two (`ledgerEntries` in the reconciliation). A run that fails a gate is discarded and investigated; the only exception is a run that deliberately uses `UNSAFE_READ_MODIFY_WRITE` (S03-03), where a broken invariant is the finding and must be labelled as such. Note the reconciliation blind spots (17 section 8 item 69): it cannot see a ledger line posted to the wrong account or a wrong `balance_after_minor`, so the gates prove the total and the per-account arithmetic, not every property of the ledger.

## 15. Known measurement defects and limitations

- `LoadGenerator`: closed-model latency is measured from the actual send time, timeouts are reported as censored samples (`p95_incl_timeouts_ms`, `p99_incl_timeouts_ms`) and connection errors have no sample (17 section 8 item 64); `percentiles_optimistic=true` marks affected runs. `Idempotency-Key` must carry a run-unique token and be 8 to 64 characters.
- `LoadGenerator` posts one fixed body, so it cannot vary account pairs; `TransferClient` varies pairs but records no latencies. Neither measures what the other does; combine them (L-07) rather than comparing across them.
- The lab gap is `Thread.sleep` while holding the row lock and the connection: it models a slow transaction, not CPU cost; pool-size effects with real work are likely to differ (contention raises hold time as the pool grows).
- Scenarios use fixed polling offsets where a poll was not possible; deadlock and lost-update outcomes are timing dependent (17 section 8 item 24). S03-02 used to fail on a cold machine because a 503 `db_busy` counted as `other` there; it now sends 10 requests at a time, the pool size (17 section 8 item 79, FIXED by reading, not run).
- No statement-level statistics: no `pg_stat_statements`, no per-statement counts for JDBC versus JPA (17 section 8 items 54 and 68). The only database-side evidence is `pg_stat_activity`, `pg_locks`, `EXPLAIN` and the log.
- `jfr.sh locks` sees JVM monitor contention only (17 section 8 item 77); `db.sh activity` and `db.sh locks` print different `waiting_sessions` values (17 section 8 item 76).
- The `isolation-probe` adds a transfer of 1 minor unit each run (17 section 8 item 63); a long performance session that runs probes changes ledger counts slightly.
- The retry counters, the pool gauges and the transfer counters are in-process and reset on restart; a second replica would have its own.
- `synchronous_commit` and the Docker Desktop disk are not controlled (A-12): commit latency, which sits inside the lock hold, can dominate and vary between runs.
- Local results inform but cannot prove production capacity: no multi-AZ, no network latency, no real payment rails, a Docker VM in between ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)).
- The MongoDB variant is UNVERIFIED: every Mongo number in this document is a prediction about an unmeasured system.
