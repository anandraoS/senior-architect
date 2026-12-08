# 19 - Capacity planning (Week 02, PhoneRush)

Status: GENERATED / NOT EXECUTED. Nothing was measured. Every number is ASSUMPTION (an input chosen and to be defended), ILLUSTRATIVE (arithmetic from stated assumptions), ESTIMATE (reasoned from typical behaviour) or PREDICTED. Prices are fictional units (FU) invented for this exercise and are not a quote from any provider. Measurement tables are blank; a blank row means NOT EXECUTED. Commands that depend on macOS, Docker Desktop or PostgreSQL behaviour are marked "verify on the Mac".

Week 02 is a single-node laboratory (one JVM, one PostgreSQL 16 container, `max_connections=100`), so this document does two jobs: it applies the reusable model in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) to PhoneRush (connection pool, hold time, admission lanes, one hot inventory row), and it states which parts of the model do not apply yet. The full million-user model (stress cases, sharding, queues, hot SKU worksheet) lives in Week 15 (`../../week-15/` when generated). Working directory for commands: `week-02`.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles and tuning experiments), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [17-VERIFICATION.md](17-VERIFICATION.md) (checks C-01 .. C-20, known defects in section 8), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (the measurements that replace the assumptions below), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/README.md](adr/README.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md).

Why virtual threads do not increase database capacity (Little's Law): L = lambda x W. A pool of N connections, each held W seconds per transaction, completes at most N / W transactions per second. Virtual threads remove a limit on application threads, not on connections, CPU or locks in PostgreSQL; they let more requests wait cheaply. Why a bigger pool or more threads can make saturation worse: when the database is the saturated resource, lambda is fixed by it, so extra concurrency only raises W, adds context switching and lock contention, and lengthens the wait of every request (CAPACITY_MODEL section 4.3). Every input labelled ASSUMPTION below is a guess to be replaced by a measurement; sections 15 and 16 hold the blank tables.

## 1. Applicability of the capacity model

| Capacity model section | Topic | Applies to Week 02? | How |
|---|---|---|---|
| 1 Purpose and honesty statement | local results inform, never prove | Yes | the status line above; section 15 |
| 2.1 Vocabulary | registered users, sessions, in-flight, RPS, TPS, offered, goodput, think time | Yes | section 2 separates them with one worked set of numbers |
| 2.2 Closed versus open models | `X = N / (R + Z)` | Yes | `LoadGenerator` offers both (`--users`, `--rate`); section 2.4 |
| 2.3 Coordinated omission | intended send time | Yes | `LoadGenerator` measures latency from the intended send time in the open model |
| 3.1 to 3.4 Little's Law, pool table, two bounds | pool bound and CPU bound | Yes | core of the week: section 5 and [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) CMP-01 and CMP-03 |
| 3.5 Overload and retries | why the law fails during overload, retry amplification | Partly | the lab has no retry logic; `Retry-After: 1` and idempotency keys make client retries safe; section 12 |
| 4.1 Connection budget formula | `M - A - B - K`, per-replica pool | Yes, as arithmetic | section 5 (one container, no replicas run here) |
| 4.2 Worked connection example | 200 connections, 6 replicas | Yes | re-worked for `max_connections=100` in section 5 |
| 4.3 Bigger pools and virtual threads can worsen saturation | the 8,000 per second example | Yes | CMP-01, CMP-03; section 7 |
| 5.1 to 5.5 Cache hit ratio, stampede, cold start | cache arithmetic | No | PhoneRush has no cache; reads are deliberately uncached; Week 13 hosts caches |
| 5.6 Stock correctness rule | cached stock is a hint, the atomic UPDATE is the authority | Yes | `AtomicCheckoutStrategy`, [adr/ADR-003-atomic-conditional-update.md](adr/ADR-003-atomic-conditional-update.md) |
| 5.7 Read/write mix | reads scale out, writes concentrate | Partly | section 2.3 states the mix; no replicas to scale reads |
| 6.1 to 6.3 Conversion, write amplification | rows written per checkout | Partly | 3 logical row writes are implemented (inventory UPDATE, reservation INSERT, stock event INSERT), not the 5 of the model (no order, no outbox until later weeks, 17 section 8 item 31); section 2.3 |
| 6.4 Fan-out to messages | events per checkout | No | no broker (Weeks 11 and 15) |
| 6.5 Rejections are not free | a 409 still costs a round trip | Yes | the 7 rejected buyers of S02-01 each run the conditional UPDATE; section 7 |
| 6.6 Conversion in a sale | attempts versus stock | Partly | section 2.1 (assumption) |
| 7.1 Case A, one million sessions | theoretical stress | Partly | re-scaled to 50,000 sessions as a worked traffic model, section 2; not run |
| 7.2 Case B, one million requests in one second | spike, drain, bounded admission | Partly | re-scaled in section 12; the lab-scale spike is the 100-user S02-07 profile |
| 7.3 Case C, one billion requests per minute | hypothetical | Hypothetical only | section 13, labelled assumptions, never run locally; Week 15 |
| 7.4 Hot SKU | one row serialises writers | Yes | the single SKU `PHONE-001` is exactly this case; section 7 and section 13.4 |
| 8 CPU and cores | cores = demand / target utilisation | Yes (formula) | section 6.1 with ASSUMED CPU per request; measured column blank |
| 9.1 Bandwidth | bytes per second | Partly | section 6.4 (small JSON bodies) |
| 9.2 Storage | rows per day, overhead factor | Partly | section 6.3 |
| 9.3 Replica count | read replicas | No | Week 14 |
| 9.4 Shard count | shards from write rate | Hypothetical only | section 13 |
| 10 Queue growth and drain | backlog, drain, bounded queue | Partly | admission lane queue and the expiry sweep backlog, section 12; no message broker |
| 11 Sensitivity | one assumption at a time | Yes | section 11 |
| 12 SLO and error budget | SLIs, budgets, burn rate | Yes | section 3 |
| 13 Graceful degradation | shed order, protected checkout | Partly | bounded lanes and 503 are implemented; stale-cache serving is not (no cache); section 14 |
| 14 Why laptop numbers diverge | validity limits | Yes | section 15.1 |
| 15 Blank results templates | run header, results, assumption register | Yes | sections 15 and 16 |
| 16 Use in the curriculum | week table | Yes | this file is the Week 02 row (pool bound table 3.3, 4.3, connection hold time) |

## 2. Traffic model

### 2.1 Business assumptions (ASSUMPTION, fictional)

PhoneRush is imagined as a flash-sale shop for one smartphone model. The fixture is ten shoppers and three phones; the table below imagines a larger sale only so that the sizing method can be practised. Replace every value with data when it exists.

| ID | Assumption | Value |
|---|---|---|
| A1 | Registered users | 2,000,000 |
| A2 | Active sessions at the sale peak | 50,000 (2.5 percent of registered) |
| A3 | Think time per session between requests | 10 s (0.1 requests per second per session) |
| A4 | Request mix | product view 80 percent, cart (PUT and GET, half each) 14 percent, checkout reserve 5 percent, confirm 1 percent |
| A5 | End-to-end service time W | product view 8 ms, cart 10 ms, checkout 25 ms, confirm 20 ms |
| A6 | Database connection hold H per request | product view 3 ms, cart 3 ms, checkout 10 ms, confirm 4 ms (three short autocommit statements; payment is simulated outside any transaction, ADR-015) |
| A7 | Burst | 3x the peak rate for 60 s |
| A8 | Stock for a real sale (not the lab fixture) | 10,000 units of one SKU |
| A9 | Row-lock hold time on the inventory row during checkout | 2 ms (the code holds it from the UPDATE until commit, across the reservation and stock-event inserts: measure it, section 11) |

### 2.2 The four numbers that must not be confused (ILLUSTRATIVE)

| Quantity | Calculation | Value |
|---|---|---|
| Registered users | A1 | 2,000,000 (a storage and identity number) |
| Active sessions | A2 | 50,000 (users inside a visit, mostly idle) |
| Requests per second (offered) | lambda = N / Z = 50,000 / 10 | 5,000 per second |
| Concurrent in-flight requests | L = lambda x W = 4,000 x 0.008 + 700 x 0.010 + 250 x 0.025 + 50 x 0.020 = 32 + 7 + 6.25 + 1 | 46.25 |
| Database connections busy on average | L_db = sum of rate x H = 4,000 x 0.003 + 700 x 0.003 + 250 x 0.010 + 50 x 0.004 = 12 + 2.1 + 2.5 + 0.2 | 16.8 |

So 2,000,000 registered users and 50,000 sessions produce about 46 requests in flight and about 17 busy connections. The pool is sized from the last number, not from the first two. In a 3x burst for 60 s the rate is 15,000 per second, 900,000 requests, about 139 in flight and about 50 busy connections.

Request rates by type at the peak (ILLUSTRATIVE): product views 4,000 per second, cart operations 700 (350 PUT, 350 GET), checkout reserve 250, confirm 50.

### 2.3 Read/write ratio and write amplification

| Operation | Rate (peak) | Database work | Kind |
|---|---|---|---|
| Product view (`GET /products/{sku}`) | 4,000 per second | 1 read statement (join of `products` and `inventory`) | read |
| Cart GET | 350 per second | 1 read | read |
| Cart PUT (`PUT /carts/{shopper}/items/{sku}`) | 350 per second | 1 upsert, 1 row write | write (does not touch stock, ADR-005) |
| Checkout reserve (atomic) | 250 per second | one transaction of 5 statements: key lookup, cart read, conditional UPDATE, reservation INSERT, stock event INSERT = 3 row writes | write, hot row |
| Confirm | 50 per second | findById, guarded UPDATE, findById = 1 row write | write |

Database transactions per second at the peak: 4,000 + 700 + 250 + 3 x 50 = 5,100 (confirm issues three autocommit statements). Write transactions: 350 + 250 + 50 = 650, about 13 percent of requests; logical row writes per second: 350 + 250 x 3 + 50 = 1,150. Reads are 87 percent of requests, but the writes (and above all the 250 per second on one inventory row) are what limit the data tier (CAPACITY_MODEL section 5.7). Compared with the model's 5 writes per checkout, Week 02 implements 3 because there is no order row and no outbox row yet (17 section 8 item 31); index maintenance and WAL add physical writes on top (measure with `pg_stat_statements`, enabled in `compose.yaml`).

### 2.4 From virtual users to sessions (closed model)

`LoadGenerator --users N` has no think time: each virtual user sends the next request as soon as the previous one finishes. N users are therefore N requests in flight, not N sessions. With X the completed requests per second and Z the think time of a real session, the sessions a measured throughput could serve is N_sessions = X x Z.

| Measured completed throughput X | Sessions it could serve at Z = 10 s | Status |
|---|---|---|
| (blank, from `ok_per_s` of a run) |  | NOT EXECUTED |

ILLUSTRATIVE: if a run completed 200 successful reads per second, that corresponds to 200 x 10 = 2,000 sessions at a 10 s think time, however many virtual users the generator used. Use the open model (`--rate R`, at most 2,000 per second and 1,024 in flight) when you want offered load that does not slow down with the server. Local limits: closed model at most 200 users, open model at most 2,000 requests per second, at most 120 s per run, loopback only.

### 2.5 Peak and burst

| Profile (from the brief section 8) | Local definition | Cloud analogue |
|---|---|---|
| Steady reads | `--path /products/PHONE-001 --users 10` then 50, 100 | normal browsing |
| Sudden burst | `--rate` stepped from 20 to 200 | the sale opens |
| Hot SKU | many shoppers on `PHONE-001`, `FlashSaleClient` | the whole crowd wants one product |
| Mixed checkout | cart, reserve and confirm in proportion | the sale mix of A4 |
| Recovery | stop the load, poll `GET /products/PHONE-001`, run `db.sh invariants` | after the spike |

The details of each profile are in [11-PERFORMANCE.md](11-PERFORMANCE.md). Start at 10, 50 and 100 virtual users and never exceed 200 locally; use small pools and long holds (`/lab/hold?ms=`) instead of large load.

## 3. Service level objectives and an error budget (ILLUSTRATIVE; method from CAPACITY_MODEL section 12)

The laboratory itself has no SLO. The objectives below show the method for a hypothetical production deployment of PhoneRush.

### 3.1 SLIs and SLOs (30-day window)

| Journey | SLI | SLO |
|---|---|---|
| Checkout reserve | fraction of `POST /checkout/{shopper}/reserve` that return a correct, non-5xx result; 201, 200 replay, 409 `out_of_stock`, 409 `already_reserved` and 422 count as correct; 503 `admission_rejected`, 503 `db_busy`, 504 and 500 count against the budget | 99.9 percent |
| Product view | fraction of `GET /products/{sku}` answered 200 within 300 ms | 99 percent |
| Confirm | fraction of confirms with a non-5xx result (402 and 409 are correct results) | 99.9 percent |
| Reservation expiry | fraction of due reservations released within 60 s of `expires_at` | 99.5 percent |
| Inventory correctness | fraction of reconciliation samples in which INV-STOCK holds | 100 percent (any violation is an incident, not a budget item) |

Two consequences of these definitions follow from the code. First, bounded admission turns a latency problem into a counted error: a 503 `admission_rejected` is user-visible failure, so the lane limits (4 permits, queue 8, wait 500 ms) must be sized so that the planned peak is not rejected (CMP-02, counterexample 1). Second, the read lane waits up to 500 ms (`phonerush.admission.read.max-wait-ms`), longer than the 300 ms product-view target, so a request that queues fully and is then served already misses the SLI. A wait of at most 100 ms (ASSUMPTION; try it with `PHONERUSH_ADMISSION_READ_MAX_WAIT_MS=100`, CMP-02 variant V4) keeps a served request inside 300 ms.

### 3.2 Error budget for checkout

Budget = 1 - 0.999 = 0.1 percent. A 30-day window is 30 x 24 x 60 = 43,200 minutes.

- Time view: 0.1 percent of 43,200 = 43.2 minutes of complete unavailability, if traffic were uniform.
- Request view: the sale is spiky, so use the monthly average, not the peak. ASSUMPTION: the average checkout request rate over the month is 20 percent of the 250 per second peak, 50 per second. 50 x 2,592,000 s = 129,600,000 requests in 30 days; the budget allows 129,600 failures.
- Peak-weighted view: at the peak of 250 checkout requests per second, 129,600 / 250 = 518 s, about 8.6 minutes of complete failure at the peak rate exhausts the month. A 5-minute total failure at the peak costs 75,000 failures, 57.9 percent of the budget; a 10-minute one costs 150,000, more than the whole budget.
- A controlled overload: during the 60 s burst of 750 checkout requests per second, if half are refused with 503 `admission_rejected`, that is 375 x 60 = 22,500 failures, 17.4 percent of the month's budget in one minute. This is the cost of protection: rejection is cheaper than timeouts but it is not free, and the budget policy must say whether such 503s count (here they do).
- Stock-out is not an error: with 3 phones and 10 buyers, the 7 answers of 409 `out_of_stock` are correct results by definition.

### 3.3 Burn rate

Burn rate = observed error rate / budget rate. At burn rate 14.4 the 30-day budget is exhausted in 30 / 14.4 = 2.08 days and one hour of burn consumes 14.4 / 720 = 2 percent of the monthly budget. At 14.4 times the 0.1 percent budget, the checkout error rate would be 1.44 percent. A fast-burn alert at 14.4 over one hour and a slower alert at a lower rate over a longer window are common starting points; tune them from your own incident data. Hikari pending connections above 0 for more than a few seconds, `rejectedWaitTimeout` rising in `/admin/stats` and `db_busy` counts are the leading indicators ([20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)).

## 4. Concurrency model of the process

| Layer | Limit | Source | Effect |
|---|---|---|---|
| Tomcat accept queue | 100 | `server.tomcat.accept-count` | beyond it connections are refused |
| Tomcat connections | 2,000 | `server.tomcat.max-connections` | open sockets |
| Tomcat workers (platform threads) | 200 | `server.tomcat.threads.max` | requests served at once (not applicable with `--vthreads`, UNVERIFIED for Boot 4) |
| Admission lane `checkout` | 4 permits, queue 8, wait 500 ms | `phonerush.admission.checkout.*` | at most 4 checkouts or confirms execute at once |
| Admission lane `read` | 4 permits, queue 8, wait 500 ms | `phonerush.admission.read.*` | product, cart, inventory and reservation reads, cart writes and lab holds share it |
| Hikari pool | 10 (min idle 10), connection timeout 1000 ms | `spring.datasource.hikari.*` | at most 10 statements or transactions at once |
| Statement and transaction timeouts | 2 s query timeout outside transactions; 5 s checkout and expiry transactions; 10 s read-only holds | `application.properties`, services | bound the hold time |
| PostgreSQL | `max_connections=100` | `compose.yaml` | hard limit for all clients together |
| Inventory row lock | one writer at a time | PostgreSQL | hot-row ceiling, section 7 |

Little's Law check at the lane level (ILLUSTRATIVE): the checkout lane allows 4 concurrent checkouts; with a 10 ms hold each, the lane completes at most 4 / 0.010 = 400 checkouts per second, above the 250 per second peak of section 2 (62 percent utilised) but below the 750 per second of the burst: the lane, not the pool, caps checkout in a burst. That is intended (the pool of 10 keeps 6 connections free for reads and the worker), but it must be a decision: a lane sized from the pool and the hold, not left at the default (ADR-010).

## 5. Connection budget across replicas, workers and administrative headroom

### 5.1 Formula (CAPACITY_MODEL section 4.1)

```text
total connections = replicas x pool + workers + admin headroom
application budget = max_connections - admin headroom - replication - workers
```

Every PhoneRush replica opens `pool` connections at start-up and keeps them (`minimum-idle` equals the pool size), so the total is replicas x pool at all times, not a function of load. The expiry worker (`ExpiryWorker`, `@Scheduled`) runs inside every replica and uses that replica's pool, outside the admission lanes (17 section 8 item 26); multiple replicas sweep concurrently, which is safe because each release is a guarded UPDATE (ADR-006).

### 5.2 ILLUSTRATIVE worked example (all inputs ASSUMPTIONS; read the real value with `bash scripts/db.sh psql -- -At -c "SHOW max_connections"`, verify on the Mac)

| Input | Value |
|---|---|
| M, `max_connections` | 100 (`compose.yaml`) |
| A, admin and monitoring headroom (3 reserved for the superuser by default, `superuser_reserved_connections`, plus monitoring and migration sessions) | 10 |
| B, replication and backup | 0 (single container, none configured) |
| K, a separate worker deployment: 1 instance x 5 connections | 5 (0 while the worker runs inside the replicas) |
| Application budget = 100 - 10 - 0 - 5 | 85 |
| Replicas | 4 |
| Per-replica pool, steady = floor(85 / 4) | 21 |
| Surge during a rolling update | 2 pods |
| Per-replica pool, rolling = floor(85 / (4 + 2)) | 14 |
| Chosen pool per replica (round down for margin; the need is 28 busy connections for the whole fleet, section 2.2) | 10 |
| Worst case total = (4 + 2) x 10 + 5 + 10 | 75, at most 100 |

Growth table (pool 10 unless stated; total = pods x pool + K + A with K = 5 and A = 10):

| Replicas | Surge | Pods during a roll | Pool | Total connections | At most 100? |
|---|---|---|---|---|---|
| 2 | 1 | 3 | 10 | 45 | yes |
| 4 | 2 | 6 | 10 | 75 | yes |
| 6 | 2 | 8 | 10 | 95 | yes |
| 8 | 2 | 10 | 10 | 115 | NO |
| 8 | 2 | 10 | 6 | 75 | yes |
| 12 | 2 | 14 | 4 | 71 | yes |
| 20 | 2 | 22 | 2 | 59 | yes, but a pool of 2 per replica needs a pooler to be efficient |

Autoscaling changes the replica count; the budget must be recomputed for the maximum replica count or a connection pooler (PgBouncer in transaction mode, not run here) must sit in front of PostgreSQL. Scaling out without one is a classic way to exhaust connections exactly when load peaks.

### 5.3 The laboratory's own connections

| Consumer | Connections | Note |
|---|---|---|
| App instance on 20201 | pool size (default 10; `--pool N`) | open from start-up |
| Baseline instance on 20203 (`--baseline`, flawed, S02-03) | pool size (default 10) | separate schema, same database |
| `db.sh` sessions (psql, activity, invariants, locks, plan) | 1 each, short lived | excluded from `app_connections` by the script |
| Test run (`bash scripts/test.sh`) | one cached Spring context pool of 10, plus at most one more while a class with its own properties runs (design intent of `AbstractPhoneRushTest`; the pending test "shared-context connection count" is 17 section 8 item 30) | tests run against the schema `phonerush_test` |
| Reserved for the superuser | 3 by default | ASSUMPTION; verify |

ILLUSTRATIVE total in the worst lab situation (both instances running and a test run): 10 + 10 + 2 + 20 = 42, well under 100. Verify with `bash scripts/db.sh activity` (the key `app_connections`) and `bash scripts/db.sh psql -- -At -c "SELECT count(*) FROM pg_stat_activity WHERE datname = 'phonerush'"` (verify on the Mac, check C-10).

### 5.4 Why the pool is not sized from the thread count

| Sizing rule | Result for this app | Verdict |
|---|---|---|
| One connection per Tomcat thread | 200 per replica | two replicas already exceed `max_connections` (100); wrong |
| One connection per virtual user | 50,000 | absurd |
| From the database's measured saturation point and the hold time (CAPACITY_MODEL section 4.3) | 28 busy connections for the whole fleet at the 60 percent target | right: 40 provisioned (4 x 10) gives 40 / 16.8 = 2.4 times headroom |

## 6. CPU, memory, storage and network

### 6.1 CPU (formula from CAPACITY_MODEL section 8; ASSUMED values, replace with measurements)

| Path | CPU per request, application (ASSUMPTION) | CPU per transaction, database (ASSUMPTION) | Measured |
|---|---|---|---|
| Product view | 0.6 ms | 0.3 ms |  |
| Cart | 0.8 ms | 0.5 ms |  |
| Checkout | 2.0 ms | 1.5 ms |  |
| Confirm | 1.0 ms | 0.6 ms |  |

Demand at the 5,000 per second peak (ILLUSTRATIVE):

| Tier | Calculation | Cores demanded | At 60 percent target |
|---|---|---|---|
| Application | 4,000 x 0.0006 + 700 x 0.0008 + 250 x 0.002 + 50 x 0.001 = 2.4 + 0.56 + 0.5 + 0.05 | 3.51 | 5.85, so 6 vCPU; four replicas of 2 vCPU (8 vCPU) still carry the peak with one lost (6 vCPU, 58.5 percent utilised) |
| Database | 4,000 x 0.0003 + 700 x 0.0005 + 250 x 0.0015 + 50 x 0.0006 = 1.2 + 0.35 + 0.375 + 0.03 | 1.96 | 3.26, so 4 vCPU |

Capacity per core (ILLUSTRATIVE): application 5,000 / 3.51 = 1,425 requests per second per core; database 5,000 / 1.955 = 2,558 requests per second per core. The laptop cannot reproduce these: the load generator, the JVM, Docker's VM and PostgreSQL share the same cores (CAPACITY_MODEL section 14.1); `cpu_seconds_per_request` measured on the laptop is an optimistic relative value only. Method for the real value: process CPU time divided by completed requests over a steady window (JFR `jdk.CPULoad` or `ps` over the window; container CPU from `docker stats`, verify on the Mac).

### 6.2 Memory

| Component | Estimate (ESTIMATE) | Basis |
|---|---|---|
| JVM heap per instance | 512 MB (`start.sh --heap`, default `PHONERUSH_HEAP` or 512m) | `start.sh` |
| Platform threads | up to 200 x about 1 MB reserved stack = 200 MB virtual (committed much less) | typical Linux and macOS thread stacks; not a measurement |
| Virtual threads | a few hundred bytes to a few KB each on the heap | typical; 50 requests parked is negligible |
| PostgreSQL container | `mem_limit: 512m`, `shm_size: 128m` | `compose.yaml` |
| PostgreSQL backends | roughly 5 to 10 MB resident per active backend plus `work_mem` (default 4 MB) for sorts | typical PostgreSQL behaviour, verify on the Mac |
| Shared buffers (default) | 128 MB | PostgreSQL default; not changed in `compose.yaml` |

ILLUSTRATIVE container arithmetic: 128 MB shared buffers + 42 connections x 7 MB (the worst lab situation of section 5.3) = about 420 MB, close to the 512 MB limit; 100 connections would need about 830 MB and could be killed by the container's memory limit. The lab therefore stays far below `max_connections`; Docker Desktop's VM memory is the real limit (check C-18). In production a small pool per replica is also a memory decision for the database server, not only a latency one.

### 6.3 Storage (ILLUSTRATIVE)

ASSUMPTIONS: 300,000 reservations per day (including expired ones), 300 bytes per `reservations` row and 80 bytes per `stock_events` row, overhead factor 3 for indexes (`reservations_one_active_per_shopper`, `reservations_expiry`, the unique index on `idempotency_key`), WAL and slack, retention 90 days.

| Table | Per day (raw) | Per day (x 3) | 90 days |
|---|---|---|---|
| `reservations` | 300,000 x 300 B = 90 MB | 270 MB | 24.3 GB |
| `stock_events` | 300,000 x 80 B = 24 MB | 72 MB | 6.5 GB |
| `carts` | bounded by shopper x SKU rows, upserts rewrite rows | negligible | negligible |
| Total |  | 342 MB | 30.8 GB |

Expired and confirmed rows are never deleted in Week 02 (no retention job): table growth is unbounded by design, a trigger in [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md). The lab's data is a handful of rows; the volume `phonerush-w02-pgdata` is small. The factor 3 is a placeholder: measure real sizes with `bash scripts/db.sh psql -- -c "SELECT relname, pg_size_pretty(pg_total_relation_size(oid)) FROM pg_class WHERE relnamespace = 'phonerush'::regnamespace AND relkind IN ('r','i') ORDER BY pg_total_relation_size(oid) DESC"` after loading data.

### 6.4 Network (ILLUSTRATIVE)

ASSUMPTION: average response plus headers 0.8 KB (small JSON bodies: a product is about 100 bytes of JSON, headers dominate). At the peak 5,000 x 0.8 KB = 4 MB per second = 32 Mbit per second; in the 3x burst 96 Mbit per second. Database traffic is of the order of 5,100 transactions x 1 KB = about 5 MB per second. On the laptop loopback has near-zero latency and effectively unlimited bandwidth and says nothing about real networks; every millisecond of network time per statement adds to the hold time H and, through Little's Law, to the connections needed (CAPACITY_MODEL section 14.3).

## 7. Bottleneck analysis and bottleneck migration

### 7.1 Ceilings at the sale peak (stage 2 of section 8: 4 replicas x 2 vCPU, pool 10 each, database 4 vCPU; ILLUSTRATIVE)

| Bound | Calculation | Total requests per second | Planning value |
|---|---|---|---|
| Pool bound | provisioned connections / connections demanded per unit load = 40 / 16.8 x 5,000 | 11,905 | 11,905 (a pool is not a CPU, no target) |
| Database CPU bound (4 vCPU) | 4 x 2,558 | 10,230 | 6,138 at 60 percent |
| Application CPU bound (8 vCPU) | 8 x 1,425 | 11,400 | 6,840 at 60 percent |
| Hot-row bound | 1 / A9 = 500 checkouts per second, divided by the checkout share 5 percent | 10,000 | 8,000 at 80 percent |
| Checkout lane bound | 4 permits per replica x 4 replicas / 0.010 s = 1,600 checkouts per second | 32,000 | not binding |

The planning value of the whole system is the smallest, 6,138 requests per second (database CPU at the 60 percent target); the peak is 5,000, so there is 23 percent headroom, and the 3x burst (15,000) exceeds every bound, which is why bounded admission and load shedding are part of the design rather than an optimisation. The pool is not the binding bound here; at the lab scale (pool 2 to 10, holds of 200 ms or more, no CPU load) it is, which is why Week 02 can demonstrate saturation without big hardware.

### 7.2 Hot-row demand against its ceiling

| Scenario | Checkout requests per second | Ceiling at 2 ms lock hold (500 per second) | Ceiling at 4 ms (250 per second) |
|---|---|---|---|
| Stage 1, 5,000 sessions | 25 | 5 percent | 10 percent |
| Stage 2 peak | 250 | 50 percent | 100 percent |
| Stage 2 burst (3x) | 750 | 150 percent | 300 percent |
| Stage 3 peak, 200,000 sessions | 1,000 | 200 percent | 400 percent |

The row lock is held from the conditional UPDATE to the commit, across the reservation and stock-event inserts, so the true hold time is the duration of three statements, not one; measure it (section 11). After the stock reaches 0, rejected attempts are cheap: the guarded UPDATE no longer matches a row and does not queue behind the lock, an ESTIMATE of PostgreSQL behaviour to verify (`bash scripts/db.sh plan` and S02-01 with more shoppers). Sharding or replicas do not help one row (CAPACITY_MODEL section 7.4); the mitigations are admission control before the lock, splitting stock into buckets, or shortening the transaction.

### 7.3 Bottleneck migration

```mermaid
flowchart LR
    B0["Lab: pool and hold time, pool 2 to 10"] --> B1["Stage 1: nothing binds, app CPU is below 20 percent"]
    B1 --> B2["Stage 2: database CPU, then the hot inventory row"]
    B2 --> B3["Stage 3: hot row first at 1,000 checkouts per second"]
    B3 --> B4["Stage 4: connections across replicas times shards, then the pooler"]
    B4 --> B5["Hypothetical one billion per minute: edge cache, shards, waiting room"]
```

| Stage | First bound to bind | Evidence you would watch | Move |
|---|---|---|---|
| Lab | pool / hold | `pending` above 0, `db_busy` | smaller hold, bounded admission (CMP-01 to CMP-04) |
| 1 | none | CPU, p99 | nothing |
| 2 | database CPU, close behind the hot row | database CPU above 60 percent, lock waits (`db.sh locks`) | more vCPU, shorter transactions |
| 3 | hot row | checkout p99, `UPDATE` waiting for the row lock | admission (waiting room), stock buckets (Week 15) |
| 4 | connections: replicas x shards x pool | `max_connections` per shard | pooler, fewer connections per replica |

## 8. Scaling stages

All stage inputs are ASSUMPTIONS (Z = 10 s, the mix of A4, the costs of A5 to A6 and section 6.1); arithmetic is ILLUSTRATIVE. Costs of each stage are in section 10.

| Stage | Active sessions | lambda (per second) | Busy connections L_db | At 60 percent | Application | Database | Hot-row demand | Trigger to move on (ASSUMPTION) |
|---|---|---|---|---|---|---|---|---|
| 0 Lab | not applicable | set by the generator, at most 200 users or 2,000 per second | not applicable | not applicable | 1 JVM, pool 10 | 1 container, 512 MB, `max_connections=100` | the 10-shopper fixture | not applicable |
| 1 Launch | 5,000 | 500 | 1.68 | 2.8 | 1 replica, 2 vCPU, pool 10 | 1 vCPU | 25 per second (5 percent) | availability objective of 99.9 percent, or CPU above 60 percent |
| 2 Growth, one sale | 50,000 | 5,000 | 16.8 | 28 | 4 replicas of 2 vCPU, pool 10 (40) | 4 vCPU, one primary | 250 per second (50 percent) | database CPU above 60 percent, or p99 above SLO |
| 3 Peak season | 200,000 | 20,000 | 24.0 with a 90 percent hit ratio on product views (Week 13), else 67.2 | 40 (112 without the cache) | 12 replicas of 2 vCPU (24 vCPU = 14.04 / 0.6 rounded up), pool 4 each (48) | 8 vCPU primary (3.5 cores demanded) plus read replica (Week 14) | 1,000 per second (200 percent): stock buckets or a waiting room | connections or the hot row |
| 4 Very large | see section 13 | see section 13 | see section 13 | see section 13 | many replicas, pooler | shards | split | not applicable |

Stage 3 arithmetic: reads 16,000 per second with a 90 percent hit ratio leave 1,600 per second for the database; L_db = 1,600 x 0.003 + 2,800 x 0.003 + 1,000 x 0.010 + 200 x 0.004 = 4.8 + 8.4 + 10 + 0.8 = 24.0. Without the cache: 16,000 x 0.003 = 48, so L_db = 48 + 8.4 + 10 + 0.8 = 67.2, which at 60 percent needs 112 connections: more than `max_connections`, so either the cache (Week 13) or a pooler (this document, section 5) is required before stage 3. The per-replica pool shrinks as replicas grow: ceil(40 / 12) = 4.

## 9. Availability, RPO and RTO of a single PostgreSQL container

### 9.1 What exists in Week 02

| Property | Value | Source |
|---|---|---|
| Instances | one PostgreSQL 16 container, `restart: "no"` (it does not come back after a Docker Desktop restart or a crash) | `compose.yaml` |
| Durability | named volume `phonerush-w02-pgdata`; PostgreSQL defaults (`fsync` and `synchronous_commit` on) | `compose.yaml`; defaults, verify on the Mac |
| Replication, WAL archiving, backups | none | not configured |
| Health check | `pg_isready -h 127.0.0.1` every 3 s, 20 retries, 5 s start period | `compose.yaml` |
| Application behaviour while the database is down | requests fail with 503 `db_busy` or 500 `internal_error`; Hikari reconnects when it returns (`initialization-fail-timeout=10000` only governs start-up) | `ApiExceptionHandler`; Hikari defaults, verify on the Mac |
| Fixture recreation | `bash scripts/seed.sh --stock 3` resets stock, carts, reservations and stock events of one schema | `FixtureService` |

### 9.2 Failure modes, RPO and RTO (ESTIMATE; local, not a guarantee)

| Failure | RPO (data lost) | RTO (time to serve again) | Recovery |
|---|---|---|---|
| Application crash or `stop.sh` | 0 (all state is in PostgreSQL; in-flight requests receive no answer, a retry with the same idempotency key is safe) | start-up of the JVM plus fixture check, about 10 to 30 s (ESTIMATE; `start.sh` waits up to 90 s) | `bash scripts/start.sh` |
| Database container stopped cleanly (`stop.sh --with-db`) | 0 | `bash scripts/db-up.sh` plus health check, about 10 to 30 s (ESTIMATE) | `db-up.sh`; the app reconnects, check `GET /actuator/health` |
| Docker Desktop restart or VM crash | 0 for transactions committed before the crash if the VM honours `fsync` (CAPACITY_MODEL section 14.2: verify before claiming) | until someone runs `db-up.sh`, because `restart: "no"` | `bash scripts/db-up.sh` |
| Volume lost (`reset.sh --yes`, `docker compose down -v`, Docker Desktop reset) | everything (the lab data is a fixture) | `reset.sh --yes`, `db-up.sh`, `start.sh`, `seed.sh`: about 1 to 3 minutes (ESTIMATE, image already present) | recreate; there is no backup to restore |
| First start failed half-way (17 section 8 item 32) | not applicable | until `reset.sh --yes` | the data directory is non-empty so init scripts are skipped; reset |
| Stale volume with regenerated passwords | not applicable | until `reset.sh --yes` | `db-up.sh` reports the login failure |

### 9.3 Production contrast (ASSUMPTION; Week 17, Week 18 and [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md))

| Design | RPO | RTO | Note |
|---|---|---|---|
| Single node, nightly backup | up to 24 h | hours | the closest to this lab, plus a backup |
| Primary and synchronous standby in a second zone | 0 for acknowledged commits | tens of seconds to a few minutes, automatic failover (ESTIMATE) | commits wait for the standby, adding latency to every hold time H |
| Primary and asynchronous replica | seconds of replication lag | minutes | possible loss of the last commits |
| Continuous WAL archiving, point-in-time recovery | seconds to minutes | tens of minutes | restore plus replay |

Availability arithmetic (ILLUSTRATIVE): a 99.9 percent monthly SLO allows 43.2 minutes of downtime; a single container whose RTO is 20 seconds survives about 129 such failures per month in theory, but the human step of `restart: "no"` would, in practice, dominate. The local lab proves the mechanism (the app returns 503, then recovers by itself); it proves no failover time (CAPACITY_MODEL section 14.5).

## 10. Estimated cost with an assumption register (fictional prices)

All prices are fictional units (FU), invented for the exercise; they are not a quote and carry no relation to any provider.

| ID | Price assumption | Value (FU) |
|---|---|---|
| C1 | application vCPU-hour | 0.04 |
| C2 | database vCPU-hour | 0.10 |
| C3 | memory GB-hour | 0.005 |
| C4 | storage per GB-month | 0.12 |
| C5 | egress per GB | 0.08 |
| C6 | load balancer, per month | 20 |
| C7 | monitoring and logs, per month | 30 |
| C8 | hours per month | 730 |

Stage 2 monthly cost (ILLUSTRATIVE; 4 replicas of 2 vCPU and 4 GB, a 4 vCPU and 16 GB database, 30.8 GB retained, egress at 20 percent of the peak rate over the month):

| Line | Calculation | FU per month |
|---|---|---|
| Application vCPU | 8 x 730 x 0.04 | 233.6 |
| Application memory | 16 GB x 730 x 0.005 | 58.4 |
| Database vCPU | 4 x 730 x 0.10 | 292.0 |
| Database memory | 16 GB x 730 x 0.005 | 58.4 |
| Storage | 30.8 GB x 0.12 | 3.7 |
| Egress | 0.8 MB per second x 2,592,000 s = 2,074 GB x 0.08 | 165.9 |
| Load balancer | C6 | 20.0 |
| Monitoring | C7 | 30.0 |
| Total |  | 862.0 |

Requests per month at 20 percent of the peak: 1,000 per second x 2,592,000 s = 2,592 million; cost per million requests = 862.0 / 2,592 = 0.33 FU. Adding a second database node for availability (a synchronous standby, section 9.3) adds the database vCPU and memory lines, 350.4 FU, for 1,212.4 FU per month (1.41 times). The lab itself costs nothing in FU: it runs on the laptop and costs developer time.

Assumption register (blank measured columns; CAPACITY_MODEL section 15.5 format):

| ID | Assumption | Value | Source | Sensitivity rank | Measured value | Owner |
|---|---|---|---|---|---|---|
| A2 | active sessions at the peak | 50,000 | chosen |  |  |  |
| A3 | think time | 10 s | chosen | 1 |  |  |
| A4 | request mix | 80/14/5/1 percent | chosen |  |  |  |
| A5 | service times W | 8, 10, 25, 20 ms | chosen |  | blank (from `p50_ms`) |  |
| A6 | connection hold H | 3, 3, 10, 4 ms | chosen | 2 |  |  |
| A7 | burst | 3x for 60 s | chosen | 3 |  |  |
| A9 | inventory row-lock hold | 2 ms | chosen | 4 |  |  |
| CPU | CPU per request, application and database | section 6.1 | chosen |  |  |  |
| C1 to C8 | fictional prices | section 10 | invented | not applicable | not applicable |  |

## 11. Sensitivity analysis (one assumption at a time; outputs from the section 2 model)

Base: 5,000 requests per second, 16.8 busy connections (28.0 at the 60 percent target), hot-row demand 250 per second against a ceiling of 500.

| Changed assumption | New value | lambda | Busy connections | At 60 percent | Hot-row demand / ceiling | Swing in connections |
|---|---|---|---|---|---|---|
| Think time Z | 5 s | 10,000 | 33.6 | 56.0 | 500 / 500 = 100 percent | 2.0x up |
| Think time Z | 20 s | 2,500 | 8.4 | 14.0 | 125 / 500 = 25 percent | 0.5x |
| Think time Z | 60 s | 833 | 2.8 | 4.7 | 42 / 500 = 8 percent | 0.17x |
| Read hold H | 6 ms (from 3) | 5,000 | 28.8 | 48.0 | unchanged | 1.7x up |
| Read hold H | 1.5 ms | 5,000 | 10.8 | 18.0 | unchanged | 0.64x |
| Checkout share | 10 percent (reads 75 percent) | 5,000 | 18.55 | 30.9 | 500 / 500 = 100 percent | 1.1x up |
| Row-lock hold A9 | 4 ms (from 2) | 5,000 | 16.8 | 28.0 | 250 / 250 = 100 percent | none |
| Burst | 3x | 15,000 | 50.4 | 84.0 | 750 / 500 = 150 percent | 3.0x up |
| Target utilisation | 80 percent | 5,000 | 16.8 | 21.0 | unchanged | 0.75x |

Ranking by swing in required connections: think time (12x between 5 s and 60 s), burst (3x), read hold time (1.7x up, 0.64x down), utilisation target (0.75x), checkout share (1.1x for connections, but decisive for the hot row), row-lock hold (no effect on connections, decisive for the hot row). A 12x difference in think time (5 s to 60 s) produces a 12x difference in load: scrutinise it before tuning the pool (CAPACITY_MODEL section 11.1). Halving the read hold time is worth as much as doubling the pool without the connection cost (section 5), which is why shortening transactions is the first fix. How to measure A9 locally: `bash scripts/db.sh plan` and the `EXPLAIN (ANALYZE)` timing of the conditional UPDATE, then hold-time evidence from `bash scripts/db.sh locks` under S02-01 with more shoppers.

## 12. Queue growth and drain time (CAPACITY_MODEL section 10)

### 12.1 The admission and pool queues at lab scale

| Quantity | Calculation | Value (ILLUSTRATIVE) |
|---|---|---|
| Lane queue bound | `maxQueue` | 8 requests |
| Longest lane wait | `maxWaitMs`, or the remaining deadline if smaller | 500 ms |
| Reads completed per second through a lane of 4 at a 200 ms hold | 4 / 0.2 | 20 |
| Time to fill the read queue (open model, offered rate lambda_in above the lane's 20 per second) | queue limit / (lambda_in - 20) | with lambda_in = 100 per second: 8 / 80 = 0.1 s; the excess is then rejected |
| Pool queue bound without a lane (S02-07 unbounded) | connection timeout x service rate = 1.0 s x 50 per second | at most about 50 waiters, each waiting up to 1 s |

So both queues are bounded in time, which is the point: the lane by count and wait, the pool by the 1000 ms connection timeout. Without those bounds (`Hikari` timeouts raised to minutes) the backlog is only limited by client patience.

### 12.2 A sale-opening spike at stage 2 (ILLUSTRATIVE)

ASSUMPTIONS: all 50,000 sessions send one request in the same second; sustainable capacity mu = 10,000 requests per second (the database CPU bound of section 7.1); arrivals after the spike lambda_after = 5,000 per second.

| Quantity | Calculation | Value |
|---|---|---|
| Completed during the spike second | mu | 10,000 |
| Excess if everything queues without a bound | 50,000 - 10,000 | 40,000 |
| Wait of the newest queued request | 40,000 / 10,000 | 4 s |
| Drain time after the spike | 40,000 / (10,000 - 5,000) | 8 s |
| Bounded admission, queue worth 0.5 s of work | queue limit 5,000; rejected immediately: 50,000 - 10,000 - 5,000 | 35,000 (70 percent) with 503 and `Retry-After: 1` |
| Retry storm if all 35,000 retry after exactly 1 s | arrivals in one second | 35,000, a second spike |
| Retries spread by jitter over 10 s | 35,000 / 10 | 3,500 per second, within the spare capacity of 10,000 - 5,000 = 5,000 per second |

The unbounded case turns a 1-second spike into an 8-second backlog and puts clients at the mercy of their own timeouts; bounded admission converts it into explicit rejections; `Retry-After` plus jitter on the client keeps the second wave from repeating the first.

### 12.3 The expiry sweep backlog (the one real queue in this design)

`ExpiryWorker` runs every `interval-ms` (1000 ms, `fixedDelay`, so the cycle is the interval plus the sweep duration) and releases at most `batch` (50) due reservations per sweep, each in its own transaction.

| Quantity | Calculation | Value (ILLUSTRATIVE) |
|---|---|---|
| Sweep duration | 50 x 4 ms (ASSUMPTION per release) | 0.2 s |
| Service rate mu | 50 / (1.0 + 0.2) | 41.7 per second |
| Real sale: reservations created in the first 60 s | stock 10,000, all reserved quickly, 80 percent never paid (ASSUMPTION) | 8,000 expire |
| Arrival rate of due reservations | they fall due over 60 s, TTL 120 s | 133.3 per second for 60 s |
| Backlog at the end of that window | (133.3 - 41.7) x 60 | about 5,500 |
| Drain time (lambda_after = 0) | 5,500 / 41.7 | about 132 s |
| Worst delay of a stock unit coming back | 8,000 / 41.7 | about 192 s, against a 60 s expiry SLO (section 3.1) |
| With `batch` 500 and a sweep of about 2 s | 500 / 3.0 = 166.7 per second, above 133.3 | no backlog |

So the default batch of 50 is right for the lab (small pools, deliberately small batch, worker takes pool connections outside the lanes, 17 section 8 item 26) and wrong for a sale with thousands of unpaid reservations: a larger batch or a loop that continues until no row is due is a change that belongs in an ADR and needs a re-run of S02-04. Until then, `POST /admin/expire` runs the same sweep on demand. Stock returned late is not an INV-STOCK violation (the invariant counts RESERVED rows), but it is lost sales.

## 13. The hypothetical: one billion requests per minute (theoretical only, never run locally)

1,000,000,000 / 60 = 16,666,667 requests per second, about 16.67 million per second. This is the model's Case C ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) section 7.3) re-worked with PhoneRush's implemented write path. Do NOT attempt it locally: `LoadGenerator` is capped at 2,000 requests per second and 200 closed users, which is 0.012 percent of 16.67 million per second; Week 15 hosts the worksheet and the executable lab uses 10, 50 and 100 virtual users.

### 13.1 Labelled assumptions

| ID | Assumption | Value |
|---|---|---|
| H1 | Mix | 99.0 percent browse, 0.9 percent cart, 0.1 percent checkout |
| H2 | Edge (CDN) hit ratio on browse | 99 percent |
| H3 | Application cache hit ratio on origin browse | 95 percent |
| H4 | Checkout fraction | 0.1 percent of all requests (sensitivity below) |
| H5 | Write amplification | implemented: 3 row writes per checkout (inventory, reservation, stock event); with the later order and outbox rows: 5 |
| H6 | Shard capacity | 5,000 row writes per second per shard at a 50 percent target, so 2,500 usable |
| H7 | CPU per origin request | 1 ms (blended), target utilisation 60 percent, 4 vCPU per replica |
| H8 | Hot-row lock hold | 2 ms, so 500 updates per second per SKU row |

### 13.2 The arithmetic (ILLUSTRATIVE)

| Quantity | Calculation | Value |
|---|---|---|
| Total rate | 1,000,000,000 / 60 | 16,666,667 per second |
| Browse, cart, checkout | 99.0 / 0.9 / 0.1 percent | 16,500,000 / 150,000 / 16,667 per second |
| Origin browse after the edge | 16,500,000 x 0.01 | 165,000 per second |
| Database reads after the application cache | 165,000 x 0.05 | 8,250 per second |
| Origin total | 165,000 + 150,000 + 16,667 | 331,667 per second |
| Checkout row writes, implemented (3) | 16,667 x 3 | 50,001 per second |
| Shards, implemented | 50,001 / 2,500 = 20.0004 (right at the boundary, so no margin) | 21 |
| Checkout row writes, with order and outbox (5) | 16,667 x 5 | 83,335 per second |
| Shards, with 5 writes | 83,335 / 2,500 = 33.3 | 34 |
| Origin CPU | 331,667 x 0.001 = 331.7 cores / 0.6 = 552.8 | 553 vCPU, 139 replicas of 4 vCPU |
| Cart operations on a key-value store | 150,000 per second; 50,000 usable per node | 3 nodes |

### 13.3 Sensitivity of the hypothetical (one at a time)

| Changed assumption | New value | Result |
|---|---|---|
| Checkout fraction H4 | 0.05 percent | 8,333 checkouts per second, 25,000 row writes, 10 shards |
| Checkout fraction H4 | 0.2 percent | 33,333 checkouts per second, 100,000 row writes, 40 shards |
| Edge hit ratio H2 | 99.9 percent | origin browse 16,500 per second, origin total 183,167 per second |
| Edge hit ratio H2 | 95 percent | origin browse 825,000 per second, origin total 991,667 per second (3x) |
| Application cache hit ratio H3 | 90 percent | database reads 16,500 per second (2x) |
| Shard capacity H6 | 2,500 per shard usable halved to 1,250 | 41 shards for 3 writes |
| Write amplification H5 | 3 versus 5 | 21 versus 34 shards (1.6x) |

The edge hit ratio is the dominant assumption for the origin; the checkout fraction and the write amplification dominate the data tier.

### 13.4 What the arithmetic says that the totals hide

- Hot SKU: sharding does not help one row. 16,667 checkout attempts per second at one SKU against a ceiling of 500 per second is 33 times the ceiling, so about 97 percent of attempts cannot be served by the row; they must be stopped before the lock (waiting room, admission, rejection at the edge) or the stock split into buckets (34 buckets give 17,000 per second, at the price of fairness and last-unit complexity, CAPACITY_MODEL section 7.4). The lab shows the contention shape (S02-01, S02-03 and the hot-SKU profile) and the cheap rejection, not these absolute figures.
- Connections: with 139 replicas each opening a pool to each of 21 shards, even a pool of 2 per shard gives 139 x 2 = 278 connections per shard against `max_connections` of 100 (5,838 across the fleet). A pooler tier (PgBouncer in transaction mode) or a client-to-shard routing layer is required; this is the connection budget of section 5 at scale, and the reason Week 14 and Week 15 exist.
- Rejections are not free: the 97 percent of rejected attempts are the load (CAPACITY_MODEL section 6.5).
- Retries: a 50 percent failure rate with 3 retries multiplies attempts by 1.875 (CAPACITY_MODEL section 3.5); at this rate that is a 31 million per second offered load.

Cross-reference: Week 15 (`../../week-15/`), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) sections 7.3, 7.4 and 9.4.

## 14. Graceful degradation priorities (CAPACITY_MODEL section 13)

Under overload, shed from the bottom of the list upward. Payment and inventory correctness cannot be sacrificed; browse may be stale or refused.

| Priority | Capability | Allowed degradation | Never sacrificed | What Week 02 implements |
|---|---|---|---|---|
| 1 | Payment correctness | confirm may be slower or refused | no double charge, no lost payment | payment is simulated outside any transaction (ADR-015); confirm is idempotent (a second confirm returns `replayed:true`); no real payment exists |
| 2 | Inventory correctness | a reservation may be refused (409, 503, 504) | no overselling, no negative stock; INV-STOCK | atomic conditional UPDATE (ADR-003), CHECK constraints, `db.sh invariants`, `GET /inventory/{sku}` `reconciled` |
| 3 | Order integrity | notification delayed | order, reservation and payment consistent | not applicable: no orders table or outbox yet (17 section 8 item 31) |
| 4 | Checkout availability | admit fewer shoppers; 503 with `Retry-After` | protected capacity | separate `checkout` lane (4 permits) with its own wait; reads cannot consume its permits (ADR-010) |
| 5 | Cart | may degrade | never reserves stock implicitly | the cart upsert never touches stock (ADR-005); cart operations use the read lane, so a flood of product views can shed cart updates, a design observation worth a decision |
| 6 | Browse and search | stale, cached, truncated, refused | staleness is acceptable here only | product views are uncached on purpose, so they degrade by rejection (503), not by staleness; stale-serving needs a cache (Week 13) |
| 7 | Optional extras | dropped first | nothing | no recommendations exist in PhoneRush |

Additional rules that this design already follows: shed early and explicitly (503 `admission_rejected` in milliseconds rather than a timeout); keep a protected pool of permits and connections for checkout; never use anything other than the database as the authority for stock (a cached "sold out" flag could only be a hint); deadlines (`X-Deadline-Ms`) bound waiting. Rules it does not yet follow: reservation status checks (`GET /reservations/{id}`) and cart operations share the read lane with browsing; the expiry worker takes pool connections outside the lanes (17 section 8 item 26); statement timeouts are not derived from the request deadline.

```mermaid
flowchart TD
    L["Load rising"] --> S1["Reads wait in the read lane, at most 500 ms"]
    S1 --> S2["Read lane full: 503 admission_rejected with Retry-After 1"]
    S2 --> S3["Pool exhausted: 503 db_busy after 1000 ms"]
    S3 --> S4["Checkout lane still admits its 4 permits"]
    S4 --> P["Stock decided only by the atomic UPDATE: INV-STOCK holds"]
```

## 15. Why laptop numbers diverge, and how to record a run

### 15.1 Divergence (CAPACITY_MODEL section 14, applied)

| Cause | Effect on a Week 02 result |
|---|---|
| Generator, JVM, Docker's VM and PostgreSQL share one machine | the closed generator can saturate a core with 503 answers; `percentiles_optimistic=true` flags dropped or timed-out requests |
| Docker Desktop VM CPU and memory limits (check C-18) | the database container has a 512 MB limit inside a VM of unknown size |
| Thermal throttling | long runs drift down; alternate arms and repeat |
| `pg_sleep` workload | no database CPU, so pool bounds are visible but CPU bounds are not |
| Tiny fixture (one SKU, ten shoppers) | everything is cached in memory; plans are sequential scans; no skew |
| Loopback | zero network latency, so H is smaller than in production |
| JIT warm-up | the first seconds distort short runs; `--warmup` and the scenarios' `warm_up` discard them |
| `fsync` through the VM layer | commit latency may be unrepresentative |

What local labs do prove: the invariants (exactly three reservations for ten buyers and three phones; INV-STOCK), the shape of saturation (which resource binds first, how bounded admission changes failure from timeouts into controlled rejections), relative effects of a change under the same workload, and the correctness of the failure-handling paths. Carry forward ratios and shapes, never absolute laptop numbers.

### 15.2 Run header (blank)

| Field | Value |
|---|---|
| Week and scenario ID |  |
| Date |  |
| Hardware (model, RAM) and macOS version |  |
| Docker Desktop VM CPU and memory limits |  |
| Software versions (Java, Spring Boot, PostgreSQL image digest) |  |
| `start.sh` effective lines (pool, tomcat threads, ttl, checkout wait) |  |
| Workload model (closed users or open rate), concurrency or rate |  |
| Warm-up and measured duration |  |
| Repeats |  |
| Load generator CPU during the run |  |
| Status | NOT EXECUTED |

## 16. Blank measured-results templates

### 16.1 Results

| Run | Offered load (per second) | Completed 200 per second (`ok_per_s`) | p50 (ms) | p95 (ms) | p99 (ms) | 503 `admission_rejected` | 503 `db_busy` | 504 | 409 `out_of_stock` | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 16.2 Saturation evidence

| Resource | Metric | Value | Status |
|---|---|---|---|
| Connection pool | `/admin/stats` pool `active`, `idle`, `pending`, `total`, `max` |  | NOT EXECUTED |
| Admission lanes | `inflight`, `waiting`, `peakWaiting`, `admitted`, `rejectedQueueFull`, `rejectedWaitTimeout` |  | NOT EXECUTED |
| Database | `app_connections`, `active_sessions` from `db.sh activity`; lock waits from `db.sh locks`; slow statements in the container log (250 ms threshold) |  | NOT EXECUTED |
| Application CPU | process CPU percent |  | NOT EXECUTED |
| Memory and GC | heap used after GC |  | NOT EXECUTED |
| Threads | platform and virtual thread counts, blocked threads from `thread-dump.sh` |  | NOT EXECUTED |
| Stock correctness | `db.sh invariants`: `inv_stock_ok`, `oversold` |  | NOT EXECUTED |

### 16.3 CPU per request (CAPACITY_MODEL section 8.2)

| Path | Measured CPU time per request | Source | Status |
|---|---|---|---|
| Product view |  |  | NOT EXECUTED |
| Cart |  |  | NOT EXECUTED |
| Checkout |  |  | NOT EXECUTED |
| Confirm |  |  | NOT EXECUTED |
| Database CPU per transaction |  |  | NOT EXECUTED |

### 16.4 Before and after

| Change | Metric | Before | After | Regression observed |
|---|---|---|---|---|
|  |  |  |  |  |

Report regressions as well as improvements, and state the limitations of section 15.1.
