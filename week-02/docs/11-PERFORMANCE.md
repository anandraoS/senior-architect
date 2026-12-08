# 11 - Performance

Status: GENERATED / NOT EXECUTED. No load was ever generated and nothing was measured. Every number in this document is PREDICTED (derived from code and stated assumptions), ILLUSTRATIVE (a worked example), ESTIMATE (a rough range) or an ASSUMPTION (an input value that is labelled as such).
All measurement tables are blank and must be filled on the Mac. Commands that depend on macOS, Docker Desktop, PostgreSQL behaviour, JDK output formats or Spring Boot 4 behaviour are marked "verify on the Mac". Defects are cited as "17 section 8 item N".

Related: [09-SCENARIOS.md](09-SCENARIOS.md) (S02-05 .. S02-08 are the scripted forms of experiments here), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md),
[07-CONFIGURATION.md](07-CONFIGURATION.md), [adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md](adr/ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [adr/ADR-009-platform-threads-default-virtual-threads-switch.md](adr/ADR-009-platform-threads-default-virtual-threads-switch.md),
[adr/ADR-010-bounded-admission-lanes.md](adr/ADR-010-bounded-admission-lanes.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (the reusable model; Week 15 hosts the full million-user case).

## 1. Purpose and the rule about numbers

Week 02 performance work answers four questions, all for a service whose bottleneck is a small PostgreSQL connection pool: (1) what does the pool allow (Little's Law), (2) what happens when offered load exceeds that (queueing, `db_busy`, shedding), (3) do virtual threads change the answer (no),
(4) does bounded admission keep checkout alive (the design says yes; the experiments test it). It is NOT a benchmark of Spring Boot, PostgreSQL or the laptop.

Rules: no number may be copied into a decision unless it came from a recorded run (section 9 header filled in) on the same machine and configuration. Predictions are written next to blank cells so that a wrong prediction is visible. Correctness gates (section 14) must hold in every run: a fast run that oversells is a failed run.
Performance experiments never replace correctness assertions (10 section 1); scenarios assert safety properties and physical bounds, never speed-ups.

Million-user laboratory (spec 7A.D) applicability for Week 02: items 1 (uncached reads exhaust connections; platform versus virtual threads; the bottleneck stays the database), 2 (slow query and hold time, transaction scope), 3 (bounded admission, deadlines, cancellation, pool sizing, load shedding, protected checkout), 7 (ten buyers and three phones, expiry, duplicate request)
and the connection-budget arithmetic of 5 apply, with the arithmetic only for replicas. Not applicable here, with reasons, and hosted later: caches, stampede, hot key, stale data (item 4, Week 13); read replicas, sharding, hot partition (item 5 remainder, Week 14); Kafka and RabbitMQ backlog (item 6, Weeks 11 and 15);
the full billion-requests-per-minute model and fairness (Week 15, [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md)); heap pressure, retry storm and cascading failure (item 8, Weeks 01 and 12). Load profiles defined here: steady reads, sudden burst, hot SKU, mixed checkout, recovery (section 8). The "cache cold start" profile of 7A.D belongs to Week 13.

## 2. Workload assumptions and the connection budget

Every input value is labelled. ASSUMPTION means "chosen for the worked examples, not measured".

| ID | Assumption | Value | Label | Where it comes from |
|---|---|---|---|---|
| A-01 | fixture | 1 SKU, stock 3, 10 shoppers; reset allows stock 0..1000 | fact | `application.properties`, `AdminController` |
| A-02 | pool | `maximum-pool-size=10`, `minimum-idle=10`, `connection-timeout=1000 ms` | fact (defaults) | `application.properties` (items 28, 39) |
| A-03 | lanes | checkout 4 permits / queue 8 / wait 500 ms; read 4 / 8 / 500 ms | fact (defaults) | `application.properties` |
| A-04 | threads | Tomcat `threads.max=200`, `accept-count=100`, `max-connections=2000` (platform threads); `--vthreads` makes the request thread virtual | fact | `application.properties`, item 42 |
| A-05 | JVM | heap 512m by default (`PHONERUSH_HEAP`), one JVM per instance | fact | `start.sh` |
| A-06 | database | PostgreSQL 16 container limited to 512 MiB, `max_connections=100`, `shm_size=128m`, slow-statement log at 250 ms | fact | `compose.yaml` |
| A-07 | hold time of a read on `/products` or `/inventory` | 2-5 ms | ASSUMPTION (ESTIMATE, local loopback, one indexed row) | none measured |
| A-08 | hold time of a checkout transaction (key lookup, cart read, conditional update, insert, event insert, commit) | 5-15 ms | ASSUMPTION (ESTIMATE, six statements, no network) | none measured |
| A-09 | row-lock hold on the hot inventory row (from the decrement to commit: insert, event insert, commit) | 2-6 ms | ASSUMPTION | none measured |
| A-10 | lab hold | `/lab/hold?ms=200` is exactly 200 ms of `pg_sleep` plus a few ms overhead | fact by construction | `LabController` |
| A-11 | usable connections | `max_connections` 100 minus `superuser_reserved_connections` (default 3) = about 97 | ASSUMPTION (default UNVERIFIED) | PostgreSQL defaults, item 39 |
| A-12 | memory per idle PostgreSQL backend | 5-10 MiB | ASSUMPTION (ESTIMATE) | typical, not measured here |
| A-13 | laptop | 8-10 performance and efficiency cores, 16 GiB, Docker Desktop with 4 GiB | ASSUMPTION | check C-18 |

### 2.1 Connection budget (arithmetic only, ILLUSTRATIVE)

Rule: replicas x pool + workers + administrative headroom must stay below the usable connections of the database ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 4).

| Component | Connections | Note |
|---|---|---|
| normal instance (`phonerush` schema) | up to 10 | `minimum-idle=10` keeps all 10 open once warmed |
| flawed baseline instance (20203, S02-03 only) | up to 10 | separate pool, separate schema |
| test run (`scripts/test.sh`) | up to about 20 | shared context pool 10 plus one own context pool up to 10; `PoolExhaustionTest` only 2 (10 section 2) |
| `db.sh` psql sessions, `docker compose exec` | 1 each, short | the activity sampler opens one per sample |
| expiry worker | uses the instance pool | not an extra pool (item 26) |
| total worst case here | about 41 | below A-11 (97) |

A scale-out example (ILLUSTRATIVE): usable 97 minus 10 headroom = 87. With pool 10 per replica at most 8 replicas (80); with pool 20 only 4; an autoscaler that reaches 20 replicas needs pool 4 or a pooler such as PgBouncer in transaction mode. With a 20 replicas x pool 10 = 200 demand the database refuses connections ("too many clients"), which looks like an outage
rather than a slowdown. Memory: 97 backends x A-12 (5-10 MiB) = 485-970 MiB, which can exceed the 512 MiB container limit before a single query runs real work (ESTIMATE): connection count has a memory cost, not just a count limit. `--pool 100` (accepted by `start.sh`) is therefore a trap (item 39).

## 3. Metrics and how to read them

| Metric | Source | Meaning | Caution |
|---|---|---|---|
| offered load | the generator's configuration (`--rate`, or `--users` as an upper bound) | what clients TRY to send | in the closed model it falls when the server slows down |
| completed throughput | `throughput_rps` (all measured responses) and `status_200` per second | what finished | counts 503s in `throughput_rps`; use `status_200 / measured_seconds` for useful work |
| concurrent users versus concurrent requests | `--users` versus `/admin/stats` lane `inflight` | users think, requests are in flight | 50 users can mean 4 requests in flight when the lane sheds |
| latency p50, p95, p99, max | `p50_ms` etc. | completed measured responses only | timeouts and connection errors have no sample: `percentiles_optimistic=true` (item 46) |
| error and timeout rates | `status_503`, `status_504`, `timeouts`, `connection_errors`, `dropped`, `unexpected` | shed, failed, abandoned | a 503 is a CONTROLLED response, not a crash |
| lane counters | `GET /admin/stats` (`admission.checkout`, `admission.read`: `inflight`, `waiting`, `peakWaiting`, `admitted`, `rejectedQueueFull`, `rejectedWaitTimeout`) | queue and shedding evidence | in-process counters, reset on restart |
| pool gauges | `/admin/stats` `pool` (`active`, `idle`, `pending`, `total`, `max`) | Hikari state; `pending` is requests waiting for a connection | `-1` before the pool starts |
| Hikari metrics | `/actuator/metrics/hikaricp.connections.pending?tag=pool:phonerush`, `.active`, `.acquire`, `.usage`, `.timeout` | acquisition wait and usage time | names UNVERIFIED (C-05) |
| database sessions | `bash scripts/db.sh activity` (`app_connections`, `active_sessions`, `pg_sleep_sessions`) | what PostgreSQL really runs | sampled, not continuous |
| slow statements | `bash scripts/db.sh psql -- -c "select calls, round(total_exec_time::numeric,1) as total_ms, left(query,60) from pg_stat_statements order by total_exec_time desc limit 5"` | ranking by cost | needs `pg_monitor`/the extension (C-03, C-10) |
| CPU, memory, GC | `top -pid "$(cat .run/phonerush.pid)"`, `docker stats --no-stream phonerush-w02-db`, `/actuator/metrics/jvm.memory.used`, `jvm.gc.pause`, `process.cpu.usage` | resource pressure | the generator shares the CPU (section 6) |
| thread state | `bash scripts/thread-dump.sh [--json]` (`blocked_threads`, `runnable_threads`, `waiting_threads`) | pinning, blocking | `--json` lists virtual threads |

Dashboards: none exist in Week 02 (Prometheus and Grafana arrive in Week 20); the table above is the metric query set, used by hand. Tomcat thread metrics are not predicted (item 41).

## 4. Little's Law and related laws

**Little's Law.** In a stable system, L = lambda x W: the average number in the system equals the arrival (equal to completion) rate times the average time in the system. Applied to the connection pool as the "system": L is the number of busy connections (at most N), W is the hold time,
so the completion rate is at most lambda_max = N / W. The law is an identity for stable averages; it is not a guarantee during overload (when arrivals exceed N / W the queue grows, W includes waiting, and averages are not stable).

Worked examples (all ILLUSTRATIVE, upper bounds before overhead):

| Case | N | W | Bound N / W | Source of W |
|---|---|---|---|---|
| spec example | 5 | 200 ms | 25 per second | spec 7A.D |
| S02-05 and S02-08 pool | 2 | 200 ms | 10 per second | A-10 |
| S02-06 pools | 2, 5, 10 | 200 ms | 10, 25, 50 per second | A-10 |
| S02-07 bounded read lane | 4 permits | 200 ms | 20 per second (the lane, not the pool, is the cap) | A-03, A-10 |
| reads on `/products` | 10 | 2-5 ms | 2,000-5,000 per second | A-07 |
| checkout transactions | 10 | 5-15 ms | 667-2,000 per second | A-08 |
| hot inventory row | 1 (row lock) | 2-6 ms | 167-500 decrements per second, whatever the pool | A-09 |

Needed concurrency for a target (ILLUSTRATIVE): 500 checkouts per second at 10 ms each need L = 500 x 0.010 = 5 busy connections, so a pool of 10 has 2x head-room; if the hold time doubles to 20 ms under contention the same rate needs 10, and the head-room is gone: hold time is the lever.

**Why virtual threads do not increase database capacity.** A virtual thread is a cheap way to WAIT, not a way to do more database work. The number of statements PostgreSQL can run at once is set by the connections you open and by its cores, I/O and locks. With a pool of N connections and hold time W the bound is N / W
whether 200 platform threads or 50,000 virtual threads submit the work (S02-05 predicts the two phases to be within noise). What changes with virtual threads is where the excess waits: in a cheap parked virtual thread instead of a blocked platform thread, which moves the overload point from "threads exhausted" to "connections exhausted". That is an improvement only when
threads were the bottleneck (E-04). It also removes a natural brake: with platform threads the 200-thread limit capped the number of waiting requests; with virtual threads nothing does, so the admission lane and the connection timeout become the only limits (and they exist for exactly this reason, ADR-009, ADR-010).
On Java 21 a blocking call inside `synchronized` pins the carrier, so virtual threads can make things worse (S02-09).

**Why a bigger pool or more threads can make saturation worse.**

1. More concurrent sessions than cores: PostgreSQL backends compete for CPU and cache; each statement takes longer (hold time W grows), so N / W may fall as N rises past the knee of the curve (diminishing, then negative returns).
2. Lock convoys: all checkouts need the same inventory row; extra connections only add waiters on one lock (A-09); the row serialises at 1 / W_row whatever N is ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 7.4: sharding does not help one row).
3. Memory and connection limits: every connection costs memory (A-12) and counts against `max_connections`; replicas multiply it (section 2.1).
4. Queueing moves, it does not vanish: a larger pool accepts more work into the database, where the queue is harder to observe and cannot be shed; a short bounded queue in front of the pool can.
5. Timeouts after work started: a request that waited 900 ms for a connection and then times out wastes the work already done; retries multiply offered load (retry storm, Week 12).
6. Latency tails: with a fixed arrival rate, queueing delay grows sharply as utilisation approaches 100 percent; averages hide it.

Utilisation view (ILLUSTRATIVE): utilisation rho = lambda x W / N. At rho = 0.5 queueing is small; at rho = 0.9 waits are several times W; at rho above 1 the queue is unbounded. The experiments steer rho from 0.2 to far above 1 on purpose.

## 5. Open versus closed workload models

| | Closed (`--users N`) | Open (`--rate R`) |
|---|---|---|
| model | N virtual users each send the next request when the previous finishes | requests are scheduled at R per second whatever the server does |
| offered load | falls when the server slows down (self-throttling) | constant |
| overload shape | hidden: latency rises, throughput stalls, but arrivals shrink | visible: queue and latency grow, `dropped` appears when more than `--max-inflight` are outstanding (default 256) |
| latency measured from | the actual send time | the INTENDED send time (queueing inside the generator is counted) |
| good for | capacity of a bounded user population (ten shoppers), pool bound experiments | what happens when the world does not wait (a sale starts) |

Both exist in `LoadGenerator` (`--users 1..200`, `--rate 1..2000`; no `--mode` option: giving neither means 4 closed users). S02-05 .. S02-08 use the closed model because their question is "how many succeed per second with N users"; the sudden burst profile uses the open model.

## 6. Coordinated omission and generator saturation

Coordinated omission: a generator that waits for each response before sending the next one under-counts the slow period, because the requests that SHOULD have been sent during the stall are never sent and never timed. In the closed model this is the model itself (the user is blocked), so read closed-model latency as "latency seen by a user who waits", not "latency of a given arrival rate".
The open model counters it by timing from the intended send time. `generator_max_lag_ms` reports the largest delay between the intended and actual send of any request: if it is large (hundreds of ms) the generator, not the server, was the bottleneck; discard or redo the run. `dropped > 0` means the arrival schedule could not be kept within `--max-inflight`.
Generator saturation on a laptop: the generator, the application JVM, PostgreSQL in Docker and the Docker VM share the CPU; at 100-200 users the generator itself may use a core; watch `top` (generator JVM, app JVM, the Docker VM process) and the thermal throttle section of [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) (section 7.4). A run with `percentiles_optimistic=true` is flagged: do not quote its percentiles.

## 7. Laptop limits and a safe ramp

- Start at 10 virtual users, then 50, then 100 (spec 7A.D); never above 200 locally (`--users` is capped at 200; `--rate` at 2000 but stay at or below 200 per second here). Never target anything but loopback (the generator refuses other hosts).
- Prefer small pools and long holds to reproduce saturation (pool 2 and hold 200 ms saturates at 10 per second) instead of large load: saturation is a ratio, not an absolute.
- Keep duration short (`--duration` 1..120 s, default 10; the scenarios use 12-15 s plus a 1-2 s warm-up).
- One experiment at a time; wait for `pool.active` to return to 0 and `pg_sleep_sessions=0` between runs; restart the instance when changing the pool or the thread model.
- Watch Docker memory (check C-18) and thermals; repeat each cell at least three times, five for a decision, and report the spread (min, median, max), not one number.
- macOS file descriptors: see [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md) section 7.3 if you raise users or rates and see `connection_errors`.

Safe ramp table (PREDICTED expectations, not asserted):

| Step | Profile | Users or rate | Expected on defaults (ILLUSTRATIVE) |
|---|---|---|---|
| 1 | steady reads | 10 users | all 200; read lane rarely full (A-07) |
| 2 | steady reads | 50 users | mostly 200; some `admission_rejected` if bursts exceed 4 + 8 |
| 3 | steady reads | 100 users | a visible share of 503 `admission_rejected`; p95 of 200s stays low |
| 4 | burst (open) | 100 per second then 200 per second | rejections appear first at the lane; `dropped` should stay 0 |

## 8. Load commands

Working directory `week-02`; the instance is started first (`bash scripts/start.sh --lab`, or the flags named). `--expect-statuses` makes the generator count anything else as `unexpected`. The app answers shed load with 503 and `Retry-After: 1`; it never answers 429 (rejection reflects server capacity, not a per-client quota). Results are saved by `load.sh` under `.run/results/`.

| ID | Profile | Command (after `bash scripts/start.sh --lab`) | Expected statuses | Notes |
|---|---|---|---|---|
| L-01 | LP-01 steady reads, 10 users | `bash scripts/load.sh --name l01 -- --base http://127.0.0.1:20201 --path /products/PHONE-001 --users 10 --duration 30 --warmup 5 --expect-statuses 200,503 --label l01` | 200 (503 rare) | uncached read path, every call hits the database |
| L-02 | LP-01, 50 users | same with `--users 50` and `--label l02` | 200, some 503 | |
| L-03 | LP-01, 100 users | same with `--users 100` | 200 and 503 | |
| L-04 | LP-02 sudden burst, open 50 per second | `... --path /products/PHONE-001 --rate 50 --duration 15 --warmup 2 --label l04` | 200 | baseline for the burst |
| L-05 | LP-02 burst, open 200 per second | `... --rate 200 --max-inflight 256 --duration 15 --label l05` | 200, 503 | watch `dropped`, `generator_max_lag_ms` |
| L-06 | LP-02 burst on a slow query | `... --path '/lab/hold?ms=200' --users 50 --duration 15 --warmup 2 --timeout-ms 10000 --expect-statuses 200,503 --label l06` | 200, 503 | the S02-05 .. S02-07 workload |
| L-07 | LP-03 hot SKU: every request decrements the SAME row | see below | 201, 409 | needs carts first |
| L-08 | LP-04 mixed checkout: duplicates plus reads | two terminals, see below | 200, 201, 503 | duplicate-request and read mix |
| L-09 | LP-05 recovery | `... --path '/lab/hold?ms=1500' --users 8 --duration 12` then poll `/products/PHONE-001` | 200 after the load | S02-08 form |
| L-10 | slow SQL, small pool | `bash scripts/start.sh --lab --pool 2`, then `... --path '/lab/hold?ms=1500' --users 8 --duration 12 --warmup 1` | 200, 503 | S02-08 |
| L-11 | pinning | `bash scripts/start.sh --lab --vthreads --carriers 2 --unbounded`, then `... --path '/lab/pin?ms=300' --users 20 --requests 20 --warmup 0 --expect-statuses 200` and the same with `/lab/nopin` | 200 | S02-09 |

L-07, hot SKU (all requests decrement one inventory row; the row lock serialises them at 1 / A-09 whatever the pool size):

```bash
# working directory: week-02; stock 1000 (maximum), 200 carts S0..S199, then 200 distinct reservations
bash scripts/seed.sh --stock 1000
for n in $(seq 0 199); do curl -sS -o /dev/null -X PUT -H 'Content-Type: application/json' -d '{"qty":1}' "http://127.0.0.1:20201/carts/S$n/items/PHONE-001"; done
bash scripts/load.sh --name l07 -- --base http://127.0.0.1:20201 --method POST --path '/checkout/S{n}/reserve' --header 'Idempotency-Key=hotsale-key-{n}' --users 50 --requests 200 --warmup 0 --expect-statuses 201,503 --label l07
bash scripts/db.sh invariants     # PREDICTED: inv_stock_ok=true, reserved=200 minus the 503s, available accordingly
```

(`{n}` starts at 0, so shopper ids are `S0` .. `S199`; the key `hotsale-key-0` is 13 characters, within the 8-64 limit. Stock must be at least 200 so `out_of_stock` does not hide the contention. With the default checkout lane of 4 permits, most of the 50 users are expected to be shed with 503 `admission_rejected`: raise the lane for this experiment with
`PHONERUSH_ADMISSION_CHECKOUT_MAX_CONCURRENT=10 PHONERUSH_ADMISSION_CHECKOUT_MAX_QUEUE=64 bash scripts/start.sh --lab` if the environment is passed through (verify on the Mac).)

L-08, mixed checkout: terminal 1 keeps a reader load, terminal 2 replays one reservation (the duplicate-request path: key lookup returns the stored reservation, no decrement).

```bash
# terminal 0, once: S001 reserves
bash scripts/seed.sh --stock 3
curl -sS -X PUT -H 'Content-Type: application/json' -d '{"qty":1}' http://127.0.0.1:20201/carts/S001/items/PHONE-001
curl -sS -X POST -H 'Idempotency-Key: mixed-key-0001' http://127.0.0.1:20201/checkout/S001/reserve
# terminal 1: reads
bash scripts/load.sh --name l08-reads -- --base http://127.0.0.1:20201 --path /products/PHONE-001 --users 40 --duration 20 --warmup 2 --expect-statuses 200,503 --label l08-reads
# terminal 2: duplicate requests (every one replays S001's reservation: 200 with replayed true)
bash scripts/load.sh --name l08-dups -- --base http://127.0.0.1:20201 --method POST --path /checkout/S001/reserve --header 'Idempotency-Key=mixed-key-0001' --users 10 --duration 20 --warmup 2 --expect-statuses 200,503 --label l08-dups
```

Expected: every duplicate that is admitted returns 200 `replayed:true` with the same reservation id; available does not move; the checkout lane protects the duplicates from the read overload (separate permits), so their 503 share is predicted to be lower than the readers'.

## 9. Blank result templates

Run header (one per run; copy, fill, never leave out):

| Field | Value |
|---|---|
| Run id, date | |
| Hardware (model, chip, cores, RAM), Docker Desktop memory and CPUs | |
| OS, JDK (`java -version`), Spring Boot, HikariCP, PostgreSQL versions | |
| Start flags and environment effective values (printed by `start.sh`) | |
| Dataset: SKU, stock, carts created | |
| Profile and command line (copy from section 8) | |
| Warm-up s, duration s, users or rate, max in-flight | |
| Repeat number (of at least 3) | |

Results:

| Metric | Value |
|---|---|
| `sent`, `measured_completed`, `measured_seconds`, `throughput_rps` | |
| `status_200` per second (useful throughput) | |
| `status_201`, `status_409`, `status_503`, `status_504` | |
| `timeouts`, `connection_errors`, `dropped`, `unexpected` | |
| p50, p95, p99, max (ms); `percentiles_optimistic` | |
| `generator_max_lag_ms` | |

Saturation evidence:

| Evidence | Value |
|---|---|
| max `pool.active`, max `pool.pending` (`/admin/stats`) | |
| read lane: `peakWaiting`, `rejectedQueueFull`, `rejectedWaitTimeout` | |
| checkout lane: the same three | |
| max `app_connections`, `active_sessions` (`db.sh activity`) | |
| CPU of app JVM, database container; heap used; GC pauses | |
| top statement in `pg_stat_statements` | |

Before and after (same workload, same machine):

| Metric | Before (config A) | After (config B) | Change | Regression? |
|---|---|---|---|---|
| | | | | |

Assumption register (every ASSUMPTION used in a calculation, with the measured replacement once known):

| ID | Assumed | Measured | Date |
|---|---|---|---|
| A-07 | 2-5 ms | | |
| A-08 | 5-15 ms | | |
| A-09 | 2-6 ms | | |
| A-11 | 97 usable | | |
| A-12 | 5-10 MiB per backend | | |

## 10. Predicted behaviour (from the code, not measured)

| Situation | PREDICTED behaviour | Why |
|---|---|---|
| healthy ten buyers, three phones | 3 x 201, 7 x 409, completes in tens of milliseconds | one row lock, six statements per buyer (A-08) |
| pool 2, 50 users on `/lab/hold?ms=200` (platform or virtual) | at most 10 successful holds per second; about 38 of 50 users shed by the read lane; the rest wait up to 1 s for a connection | Little's Law; lane 4 + 8 |
| `--unbounded` with pool 10 and 100 users | up to 50 successes per second; many `db_busy` after 1 s; the checkout competes for the pool | wait (100/10 - 1) x 0.2 = 1.8 s > 1 s |
| bounded, pool 10, 100 users | at most 20 successes per second (lane cap); fast rejections; the checkout succeeds | lane 4 < pool 10, separate checkout lane |
| virtual threads versus platform threads at the same pool | no meaningful throughput difference; virtual threads hold more parked waiters | bottleneck is the pool |
| `/lab/pin` with 2 carriers and 20 simultaneous 300 ms requests | about 3 s total versus about 0.3-0.6 s for `/lab/nopin` | each pinned request keeps a carrier |
| hot SKU, 50 users, pool 10 | decrements serialise on one row; aggregate rate bounded by 1 / A-09 and by the checkout lane | row lock |
| duplicate flood on one key | stable, fast, no stock movement; limited by lane and pool, not by the row | the replay path reads only |
| expiry worker enabled at a pool of 2 | occasional extra connection use every 1000 ms | item 26 |

## 11. Resource constraints

- Application JVM: `--heap 512m` default (A-05); the workloads allocate little. Heap pressure is a Week 01 topic; here GC is a sanity check only.
- Database container: 512 MiB memory limit, 128 MiB shared memory, `max_connections=100` (A-06). `docker stats` should stay below the limit; an OOM-killed container shows `OOMKilled=true` in `docker inspect`.
- CPU: generator JVM, app JVM and the database VM share the machine; a laptop on battery or hot throttles (LOCAL_ENVIRONMENT section 7.4).
- Ports and fds: loopback only; Tomcat `max-connections=2000` is far above the 200-user cap.
- Disk: JFR files and thread dumps under `.run/` (delete with `bash scripts/reset.sh --yes`); the database volume is small.

## 12. Tuning experiments

Run one at a time; fill the section 9 tables; compare before and after under the same workload; report regressions.

| ID | Question | Change | Workload | PREDICTED direction | Scenario |
|---|---|---|---|---|---|
| E-01 | does the pool bound track pool / hold? | `--pool 2`, `5`, `10` with `--unbounded` | L-06 | successes per second rise with the pool and stay at or below 10, 25, 50 (x1.5 assertion); `db_busy` share falls | S02-06 |
| E-02 | do virtual threads add database capacity at pool 2? | `--pool 2` with and without `--vthreads` | L-06 | no meaningful difference | S02-05 |
| E-03 | do virtual threads help when the pool is large? | `--pool 10 --unbounded` with and without `--vthreads`, 100 users | L-06 | same ceiling (50 per second); only the waiting cost differs; no capacity gain | extends S02-05 |
| E-04 | when are threads the bottleneck? | platform threads, `--tomcat-threads 4` versus 200, `--pool 10 --unbounded` | L-06 with 50 users | at 4 threads the ceiling is 4 / 0.2 s = 20 per second (thread bound); at 200 it is the pool; virtual threads remove the thread cap (item 42) | none (manual) |
| E-05 | bounded versus unbounded admission | with and without `--unbounded` at pool 10 | L-06 with 100 users | bounded: lower throughput (lane cap), low tail, protected checkout; unbounded: higher throughput, failures after 1 s, checkout slower | S02-07 |
| E-06 | what is the right lane size? | `PHONERUSH_ADMISSION_READ_MAX_CONCURRENT` 4, 8, 10 (environment passed to `start.sh`, verify on the Mac) | L-06 with 100 users | successes per second rise with the lane up to the pool (10); beyond it nothing but waiting | none |
| E-07 | hold time sweep | `/lab/hold?ms=` 50, 200, 1000 at `--pool 5 --unbounded` | 50 users | bounds 100, 25, 5 per second | none |
| E-08 | cost of the expiry worker at pool 2 | `--pool 2` with the worker on (default) versus `--no-worker` | L-06 | worker on: occasional extra connection use; small effect (item 26) | none |
| E-09 | hot row ceiling | L-07 at `--pool 5` versus `--pool 10` | L-07 | no gain from the larger pool: the row is the limit | none |
| E-10 | retry amplification | L-08 duplicates with 5 versus 50 users | L-08 | replays stay cheap; the limit is the lane | none |

## 13. Interpretation guide

| Symptom | Likely cause | Check | Action |
|---|---|---|---|
| many 503 `admission_rejected`, `pool.active` low | lane too small for the pool | lane counters, pool gauges | raise `max-concurrent` toward the pool size (not above) |
| many 503 `db_busy`, `pool.pending > 0`, sessions equal the pool | pool too small or holders slow | `db.sh activity`, `pg_stat_statements` | shorten transactions first, then size the pool; keep the timeout short |
| high p95 with idle CPU | waiting: pool queue, locks, or pinned carriers | `pool.pending`, `locks`, thread dump | remove the wait source |
| throughput flat while users grow | the bound N / W or a single row | Little's Law arithmetic; hot row test | raise N only if the database has head-room; else reduce W |
| throughput falls when the pool grows | database contention | sessions `active` far above cores; statement times grow | lower the pool |
| 504 `deadline_exceeded` | statement timeout or caller deadline | the log line (57014 versus transaction timeout) | find the slow statement; see item 33 for the deadline gap |
| checkout 503 during a read flood | lane sizes or pool shared too tightly | which error code: `admission_rejected` for checkout would be a design violation | investigate immediately |
| `dropped > 0` or large `generator_max_lag_ms` | the generator is saturated | `top` | lower the rate or users; discard the run |

## 14. Correctness gates for every performance run

After EVERY run, before recording numbers:

```bash
bash scripts/db.sh invariants
# required: inv_stock_ok=true, oversold=false (for the fixture of this run: reserved + confirmed + available = total)
```

Also required: `unexpected=0` (every status was in `--expect-statuses`), `connection_errors=0`, no `5xx` other than the controlled 503/504, and the application log without `internal_error` lines. A run that fails a gate is discarded and investigated. For L-07 the gate compares the number of 201 answers with `reserved` in SQL.

## 15. Known measurement defects and limitations

- Fixed sleep offsets in S02-05 .. S02-08 can fall outside the load window on a slow machine (item 20). `.env` values leak into runs that do not pass a flag (item 19): read the effective-value lines printed by `start.sh`.
- `LoadGenerator`: closed-model latency is not from the intended send time and timeouts are excluded from percentiles (item 46); `percentiles_optimistic=true` marks affected runs.
- `--pool` accepts values that exceed the usable connections (item 39); `minimum-idle` is set together with the maximum by `start.sh` (item 28).
- `--tomcat-threads` has no effect with `--vthreads` (item 42); Tomcat thread metrics are not predicted (item 41).
- The pinning evidence in S02-09 is reported, not asserted (item 21).
- The lab holds are `pg_sleep`, which uses no CPU in PostgreSQL: pool-size effects with real queries are likely to differ (contention raises hold time as the pool grows).
- Admission lanes and the expiry worker are in-process: counters reset on restart; a second replica would have its own lanes (global limits need a gateway, Week 12 and Week 15).
- The checkout statement timeout is the 5 s transaction timeout and the caller deadline does not reach it (items 33, 41).
- Local results inform but cannot prove production capacity: no multi-AZ, no network latency, no real payment, no CDN, a Docker VM in between ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 14).
