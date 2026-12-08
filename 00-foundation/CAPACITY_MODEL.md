# CAPACITY_MODEL - Reusable Capacity Calculation Model

Status: GENERATED / NOT EXECUTED. This is a calculation model, not a set of results.

This is the root capacity model required by the specification (`spec/Senior_Architect_Claude_Master_Prompt_v3.md`, sections 7A.D and 7A.E). It is reused by every week's `19-CAPACITY-PLANNING.md`, and it is applied in full in `week-15` (MegaSale), with supporting use in `week-02`, `week-13`, `week-14`, `week-20` and `week-24`. Other documents link to section numbers in this file, so the numbering is stable. In particular, section 14 is "Why laptop numbers diverge from production".

Related: `CLOUD_EQUIVALENCE.md` (local-to-cloud mapping, section 5 lists what a laptop can never validate) and `ARCHITECTURE_CATALOG.md`.

Labelling rules used throughout:

| Label | Meaning |
|---|---|
| ILLUSTRATIVE | Computed from stated assumptions. Not a measurement, not a benchmark, not a forecast. |
| ASSUMPTION | An input you choose and must defend. Replace it with a measured value when you have one. |
| MEASURED | Only valid after you ran the lab and recorded evidence in a results table (section 15). |
| PREDICTED / NOT EXECUTED | A hypothesis written before running anything. |

Units: KB = 1,000 bytes, MB = 1,000,000 bytes, GB = 10^9 bytes, 1 Gbit/s = 125 MB/s. All data, users, SKUs and prices are fictional.

---

## 1. Purpose and honesty statement

1.1 Purpose. Give you one reusable set of formulas to reason about capacity before building, to design experiments, and to defend sizing decisions to stakeholders. Every formula is paired with the assumption it depends on.

1.2 Honesty statement.

- Local results inform; they cannot prove production capacity. The labs run on one Apple Silicon MacBook Air (M1, 16 GB unified RAM) where the load generator, the application, the database and the monitoring all share one CPU and one memory pool. See section 14.
- No number in this file is a benchmark. Every worked example is labelled ILLUSTRATIVE and derives from assumptions printed next to it.
- Multi-AZ behaviour, geographic CDN behaviour, managed failover and genuine million-user load require separate production-like validation.
- Use the model for ratios, bottleneck order and sensitivity ("what moves when this assumption changes"), not for promises.

1.3 How the model is used.

```mermaid
flowchart TD
    A["Business assumptions: users, sessions, think time"] --> B["Request rate: lambda"]
    B --> C["Split: reads, cart, checkout"]
    C --> D["Cache and edge hit ratios"]
    D --> E["Origin and database load"]
    E --> F["Pool, connection and shard budgets"]
    E --> G["CPU, memory, bandwidth, storage"]
    F --> H["Bottleneck identification"]
    G --> H
    H --> I["Experiment on laptop: measure ratios and shapes"]
    I --> J["Revise assumptions, record in results table"]
    J --> B
```

---

## 2. Vocabulary that must not be confused

### 2.1 Terms

| Term | Definition | Common mistake |
|---|---|---|
| Registered users | Accounts that exist. A storage and identity number. | Treating 1,000,000 registered users as 1,000,000 simultaneous users. |
| Active sessions | Users currently within a visit (a browser tab is open, a token is valid). Mostly idle between actions. | Equating a session with a request in flight. |
| Concurrent in-flight requests | Requests accepted and not yet completed at one instant. This is L in Little's Law. | Computing it from users instead of from rate times latency. |
| Requests per second (RPS) | Arrival or completion rate of requests. | Quoting one RPS figure without saying whether it is offered or completed. |
| Transactions per second (TPS) | Database transactions per second. One HTTP request may issue zero, one or many. | Assuming 1 request = 1 transaction. |
| Offered load | What clients try to send (lambda_offered). Exists regardless of whether the system keeps up. | Reading it off the server's access log (that is only what was accepted). |
| Completed throughput | What the system finishes successfully per second. | Counting errors and timeouts as throughput. |
| Goodput | Completed throughput of useful, successful work. | Ignoring that retries inflate raw RPS. |
| Think time (Z) | Delay between a user receiving a response and issuing the next request. | Setting it to zero and calling the result "user load". |

Relationships: offered >= admitted >= completed >= goodput. The differences are rejections, timeouts and failures. A system at overload has offered load far above completed throughput.

### 2.2 Closed versus open workload models

| Model | How load is generated | Throughput behaviour | Typical tool setting | Risk |
|---|---|---|---|---|
| Closed (virtual users) | N users; each sends a request, waits for the response, thinks for Z, repeats | X = N / (R + Z). When response time R grows, the generator slows down automatically | k6 `constant-vus` or `ramping-vus` executors; JMeter thread groups | Hides overload: the generator backs off, so the system never sees the true offered load (coordinated omission) |
| Open (arrival rate) | Requests start at a fixed rate lambda regardless of responses | Offered load is constant; queues and latency grow if the system is slower than lambda | k6 `constant-arrival-rate` or `ramping-arrival-rate` executors | Needs enough pre-allocated virtual users in the generator, otherwise the generator itself becomes the limit and drops iterations |

ILLUSTRATIVE example (closed model, interactive response time law). N = 100 virtual users, Z = 1.0 s (ASSUMPTION).

| Response time R | Throughput X = N / (R + Z) |
|---|---|
| 0.2 s | 100 / 1.2 = 83.3 requests/s |
| 1.0 s | 100 / 2.0 = 50.0 requests/s |
| 2.0 s | 100 / 3.0 = 33.3 requests/s |

As the system degrades, a closed generator offers less load. An open generator at 83 requests/s would keep offering 83 requests/s throughout and would expose the queue growth.

2.3 Coordinated omission. If a load generator waits for a slow response before sending the next request, it silently omits the requests that should have been sent during the stall, and the measured percentiles understate real latency. Prefer open arrival-rate tests for latency claims, record the intended send time, and watch generator CPU: a saturated generator on the same laptop produces optimistic numbers.

---

## 3. Little's Law

3.1 Statement. For a stable system in steady state: L = lambda x W, where L is the average number of items in the system, lambda is the average arrival (equal to completion) rate, and W is the average time each item spends in the system.

Rearrangements: lambda = L / W, and W = L / lambda.

3.2 Worked example from the specification (ILLUSTRATIVE, not a measured result).

- ASSUMPTION: a database connection pool of five connections, each connection held for 200 ms (0.2 s) per transaction.
- Maximum average concurrency L = 5.
- lambda_max = L / W = 5 / 0.2 = 25 transactions per second.

This is an ideal upper bound before any overhead: connection acquisition, network time, queueing variance, lock waits, garbage collection pauses and CPU contention all push the real figure lower. It is a bound, not a prediction.

3.3 Pool-size table (ILLUSTRATIVE): upper bound on transactions per second = pool size / hold time.

| Pool size | Hold 10 ms | Hold 50 ms | Hold 200 ms |
|---|---|---|---|
| 2 | 200 | 40 | 10 |
| 5 | 500 | 100 | 25 |
| 10 | 1,000 | 200 | 50 |
| 20 | 2,000 | 400 | 100 |

Use the same table to see why `week-02` uses pool sizes 2, 5 and 10 with a configurable hold time: small pools and delays reproduce saturation without needing million-user hardware.

3.4 Two bounds always apply. Throughput is limited by the smaller of the pool bound and the resource bound:

- Pool bound = pool size / hold time.
- CPU bound = cores / CPU time per transaction (see section 8).

ILLUSTRATIVE: an 8-core database host (ASSUMPTION), 1 ms of database CPU per transaction (ASSUMPTION): CPU bound = 8 / 0.001 = 8,000 transactions/s. A total pool of 120 connections with 10 ms hold gives a pool bound of 120 / 0.010 = 12,000. The lower bound, 8,000, is the real ceiling; the larger pool bought nothing.

3.5 Why Little's Law fails as a guarantee during overload.

- The law describes long-run averages of a stable system: arrivals must equal completions over the window. Under overload arrivals exceed completions, the backlog grows, and no steady state exists.
- W is not constant. It includes waiting time, and waiting time grows as the queue grows, so W is a consequence of load rather than an input.
- Retries add arrivals: failed or timed-out requests return as new work, raising lambda just when capacity is lowest.
- Timeouts and abandonment remove items from the system without completion, breaking the equality of arrival and completion rates.
- Averages hide tails: a pool bound computed from mean hold time says nothing about p99 when some transactions hold a lock for seconds.

Retry amplification (ILLUSTRATIVE): with per-attempt failure probability p and up to r retries, expected attempts per logical request = 1 + p + p^2 + ... + p^r. With p = 0.5 and r = 3: 1 + 0.5 + 0.25 + 0.125 = 1.875 attempts. During a full outage (p = 1) it is r + 1 = 4 attempts. A "25 requests/s capacity" system facing 10 requests/s of logical demand and failing half the time is being offered 18.75 attempts/s. Retries without jitter, budgets and circuit breakers convert a partial failure into a cascade (`week-12`).

---

## 4. Connection budget across replicas, workers and administrative headroom

4.1 Formula.

```text
max_connections (database)                      = M
reserved: administrators, monitoring, migrations = A
reserved: replication, backup, maintenance      = B
background workers (instances x pool each)      = K
application budget                              = M - A - B - K
per-replica pool size (steady)                  = floor(application budget / replicas)
per-replica pool size (rolling update)          = floor(application budget / (replicas + surge))
```

The pool size you configure must satisfy the rolling-update line, because during a deployment old and new replicas coexist (`week-17`, `week-18`).

4.2 ILLUSTRATIVE example. All inputs are ASSUMPTIONS; read the real `max_connections` from the database you use.

| Input | Value |
|---|---|
| M, `max_connections` | 200 |
| A, admin and monitoring headroom | 10 |
| B, replication and maintenance | 10 |
| K, workers: 2 instances (outbox relay, expiry worker) x 5 connections | 10 |
| Application budget = 200 - 10 - 10 - 10 | 170 |
| Replicas | 6 |
| Per-replica pool, steady = floor(170 / 6) | 28 |
| Surge during rolling update | 2 |
| Per-replica pool, rolling = floor(170 / 8) | 21 |
| Chosen pool per replica (rounded down for margin) | 20 |
| Worst case total = 8 x 20 + 10 (workers) + 20 (reserved) | 190, which is <= 200 |

Autoscaling changes the replica count; the budget must be recomputed for the maximum replica count, or a connection pooler must sit in front of the database. A poolerless autoscale-out is a classic way to exhaust connections exactly when load peaks.

4.3 Why bigger pools or virtual threads can worsen saturation.

Little's Law gives W = L / lambda. When a resource is saturated, lambda is fixed by the resource, so adding concurrency only increases W.

ILLUSTRATIVE: the database CPU bound is 8,000 transactions/s (section 3.4, ASSUMPTION).

| Total pool (L) | Throughput when saturated | Average time in system W = L / lambda |
|---|---|---|
| 20 | 8,000 / s | 2.5 ms |
| 100 | 8,000 / s | 12.5 ms |

Throughput did not change; latency is five times higher. In practice it is also worse than the table shows: more concurrent transactions mean more context switching, more lock contention, longer lock hold times (which feed back into W), and a larger share of requests that wait on the same hot rows.

Virtual threads (Java 21) remove the limit on application threads, not on database capacity. With a bounded pool, thousands of virtual threads simply park while waiting for a connection.

ILLUSTRATIVE: pool of 10 connections, hold 50 ms, so the bound is 10 / 0.05 = 200 transactions/s (ASSUMPTION). If 10,000 virtual threads arrive at once and wait for a connection, the last waits about 10,000 / 200 = 50 s. With a 30 s acquisition timeout (ASSUMPTION), roughly the last 4,000 fail with connection-timeout errors, and clients retry. Virtual threads made the waiting cheap in memory; they did not make it shorter. The fixes are bounded admission, deadlines and load shedding, not a bigger pool (`week-02`, `week-12`, `week-15`).

Rule: size pools from the database's measured saturation point, not from the number of callers.

---

## 5. Cache hit ratio and read/write mix

5.1 Formulas. Hit ratio h = hits / (hits + misses).

```text
origin read load            = lambda_read x (1 - h)
average read latency        = h x W_hit + (1 - h) x W_miss
cache-outage multiplier     = 1 / (1 - h)       (load on the database when h falls to 0)
stampede concurrency        = lambda_key x W_miss   (concurrent recomputations of one expired key)
```

5.2 ILLUSTRATIVE read-load matrix. ASSUMPTION: lambda_read = 47,500 reads/s (50,000 requests/s x 95 percent reads, from section 7).

| Hit ratio h | Database reads per second | Relative to h = 95 percent |
|---|---|---|
| 80 percent | 9,500 | 4x |
| 90 percent | 4,750 | 2x |
| 95 percent | 2,375 | 1x |
| 99 percent | 475 | 0.2x |
| 99.9 percent | 47.5 | 0.02x |

A move from 95 to 99 percent cuts database reads by a factor of five. A small change in hit ratio near 100 percent has a large effect on the origin; this is why a cache outage is so dangerous: at h = 95 percent the database suddenly receives 1 / 0.05 = 20 times its normal read load.

5.3 Latency example (ILLUSTRATIVE). W_hit = 2 ms, W_miss = 40 ms (ASSUMPTIONS), h = 0.95: average = 0.95 x 2 + 0.05 x 40 = 1.9 + 2.0 = 3.9 ms. The 5 percent of misses contribute more than half of the average and nearly all of the tail.

5.4 Stampede (ILLUSTRATIVE). A hot key at 5,000 reads/s (ASSUMPTION) expires; recomputation takes 40 ms (ASSUMPTION). Without coalescing, concurrent recomputations = 5,000 x 0.04 = 200, all hitting the database. With request coalescing, one recomputation runs and the other requests wait for it. TTL jitter prevents many keys expiring together.

5.5 Hit ratio is not uniform. Hot SKUs hit nearly always; the long tail misses. A cold start (empty cache) has h = 0 until the working set is loaded; model the cold-start period separately from the steady state (`week-13` has a cache cold-start profile).

5.6 Stock correctness rule. Cached stock counts are hints for display. They are never the authority for a reservation: the reservation must be decided by an atomic conditional update in the database (`UPDATE inventory SET available = available - :qty WHERE sku = :sku AND available >= :qty`, affected rows checked inside the transaction).

5.7 Read/write mix. State it explicitly: reads are cacheable and scale out by replication and caching; writes concentrate on the primary and on hot rows. A mix of 95 percent reads still leaves the 5 percent of writes as the scaling limit for the data tier.

---

## 6. Checkout conversion, fan-out and write amplification

6.1 Definitions.

- Checkout conversion: fraction of sessions (or requests) that attempt checkout.
- Fan-out: number of downstream operations or messages triggered by one request.
- Write amplification: number of physical row (or index) writes produced per logical business write.

6.2 Formulas.

```text
checkout_rate        = lambda_total x checkout_fraction
row_writes_per_sec   = checkout_rate x writes_per_checkout
messages_per_sec     = checkout_rate x events_per_checkout
```

6.3 ILLUSTRATIVE write amplification for one checkout (ASSUMPTION, matches the flash-sale design in the specification):

| Write | Rows |
|---|---|
| Conditional inventory update | 1 |
| Reservation insert | 1 |
| Idempotency key insert (unique constraint) | 1 |
| Order insert | 1 |
| Outbox row insert | 1 |
| Total logical row writes | 5 |

Index maintenance and WAL (write-ahead log) records add physical writes on top of these 5; measure them with the database's own statistics rather than assuming a multiplier.

6.4 Fan-out. ASSUMPTION: each successful checkout produces 4 messages (order created, inventory reserved, payment requested, notification requested). At 500 checkouts/s the message rate is 500 x 4 = 2,000 messages/s, each with at least one consumer-side write for idempotency.

6.5 Rejections are not free. When 10 buyers contend for 3 phones, 7 are rejected, but each rejection still costs a database round trip because the conditional update ran and affected zero rows. A cached "sold out" flag may short-circuit later requests, but it is a hint; the database remains authoritative. At 16,667 checkout attempts per second against a single hot SKU the rejection traffic itself becomes the load (section 7.4).

6.6 Conversion in a sale. ILLUSTRATIVE: 1,000,000 sessions (ASSUMPTION), 2 percent attempt checkout during the sale window = 20,000 attempts. With 10,000 units of stock (ASSUMPTION) at most 10,000 can succeed; at least 10,000 are rejected. Sizing for the attempt rate, not the success count, is what protects the system.

---

## 7. Theoretical stress cases

These are theoretical. They are never executed against the laptop (`week-15` produces the worksheet; its executable lab uses 10/50/100 virtual users, optionally more only if safe).

### 7.1 Case A: one million active sessions

| Quantity | Value | Basis |
|---|---|---|
| Active sessions N | 1,000,000 | ASSUMPTION |
| Think time per session (requests per session) | 1 request every 20 s, i.e. 0.05 requests/s/session | ASSUMPTION |
| Average arrival rate lambda = N / Z | 50,000 requests/s | ILLUSTRATIVE |
| Request mix | 95 percent reads, 4 percent cart, 1 percent checkout | ASSUMPTION |
| Reads, cart, checkout per second | 47,500, 2,000, 500 | ILLUSTRATIVE |
| Average latency W | 50 ms | ASSUMPTION |
| In-flight requests L = lambda x W | 50,000 x 0.05 = 2,500 | ILLUSTRATIVE |
| App cache hit ratio on reads | 95 percent | ASSUMPTION |
| Database reads per second | 47,500 x 0.05 = 2,375 | ILLUSTRATIVE |
| Checkout row writes per second | 500 x 5 = 2,500 | ILLUSTRATIVE |
| Burst factor | 3x for 60 s (ASSUMPTION): 150,000 requests/s, 9,000,000 requests in the burst | ILLUSTRATIVE |

Sensitivity of lambda to the requests-per-session assumption is in section 11.1. If latency rose to 200 ms under stress, L = 50,000 x 0.2 = 10,000 in-flight requests, four times as many, with no change in offered load: latency feeds directly into concurrency.

### 7.2 Case B: one million requests in one second

Offered load 1,000,000 requests in a single second (ASSUMPTION) against a system whose sustainable capacity is C = 50,000 requests/s (ASSUMPTION, the Case A level). After the spike the steady arrival rate returns to 20,000 requests/s (ASSUMPTION).

| Quantity | Value |
|---|---|
| Completed during the spike second | 50,000 |
| Excess if everything is queued without a bound | 1,000,000 - 50,000 = 950,000 |
| Drain time after the spike = backlog / (C - lambda_after) | 950,000 / (50,000 - 20,000) = 31.7 s |
| Wait of the last queued request at the end of the spike second | 950,000 / 50,000 = 19 s |
| In-flight at 50 ms if all admitted: L = 1,000,000 x 0.05 | 50,000 (impossible to hold on one node) |

Interpretation: an unbounded queue turns a 1-second spike into a roughly 32-second degradation, and many of the queued requests exceed client timeouts and are retried, which adds load. With bounded admission (ASSUMPTION: queue limit 50,000, worth one second of work, so maximum queue wait about 50,000 / 50,000 = 1 s), roughly 1,000,000 - 50,000 - 50,000 = 900,000 requests are rejected immediately with a controlled 429 or 503 response. Rejecting fast is the capacity-protecting behaviour; accepting everything is not.

### 7.3 Case C: one billion requests per minute

1,000,000,000 / 60 = 16,666,667 requests/s (about 16.67 million per second). Theoretical only, never run locally.

| Quantity | Value | Basis |
|---|---|---|
| Total rate | 16,666,667 requests/s | arithmetic |
| Mix | 99.0 percent browse and search, 0.9 percent cart, 0.1 percent checkout | ASSUMPTION |
| Browse, cart, checkout per second | 16,500,000, 150,000, 16,667 | ILLUSTRATIVE |
| Edge (CDN) hit ratio on browse | 99 percent | ASSUMPTION |
| Origin browse requests | 16,500,000 x 0.01 = 165,000 / s | ILLUSTRATIVE |
| App cache hit ratio on origin browse | 95 percent | ASSUMPTION |
| Database reads | 165,000 x 0.05 = 8,250 / s | ILLUSTRATIVE |
| Origin total (browse misses + cart + checkout) | 165,000 + 150,000 + 16,667 = 331,667 / s | ILLUSTRATIVE |
| Checkout row writes (5 per checkout) | 16,667 x 5 = 83,335 / s | ILLUSTRATIVE |
| Shard capacity | 5,000 row writes/s per shard at 50 percent target utilisation, i.e. 2,500 usable | ASSUMPTION |
| Shards needed | 83,335 / 2,500 = 33.3, so 34 shards | ILLUSTRATIVE |
| Cart operations on a cache store | 150,000 / s; node capacity 100,000 ops/s at 50 percent target = 50,000 usable; 150,000 / 50,000 = 3 shards | ILLUSTRATIVE |

```mermaid
flowchart LR
    T["16.67M requests/s total"] --> E["Edge cache: 99 percent of browse absorbed"]
    E --> O["Origin: about 331.7K requests/s"]
    O --> AC["App cache: 95 percent of browse misses absorbed"]
    AC --> D["Database reads: about 8.25K/s"]
    O --> CK["Checkout: 16.7K/s, 83.3K row writes/s"]
    CK --> S["34 write shards at the stated assumptions"]
```

Almost all of the 16.67 million per second is absorbed by caching in front of the origin. The part that cannot be cached (checkout writes) determines the data-tier size.

### 7.4 Hot SKU: sharding does not help one row

A single inventory row is updated serially under a row lock. ILLUSTRATIVE: lock hold time 2 ms per update (ASSUMPTION), so the ceiling is 1 / 0.002 = 500 updates/s for that row, however many shards or replicas exist. If 16,667 checkout attempts per second target one SKU (ASSUMPTION), demand is about 33 times the ceiling, and 97 percent of attempts cannot be served.

Mitigations, each with a cost: admission control before the row lock (a waiting room, `week-15`), splitting stock into N buckets (ceiling becomes N x 500, here 20 buckets give 10,000 per second, at the price of fairness and last-unit complexity), or reducing lock hold time by shrinking the transaction scope. Local labs demonstrate the contention shape (hot SKU load profile), not these absolute figures.

---

## 8. CPU and core estimates (formula only)

8.1 Formulas.

```text
CPU demand (cores)    = lambda x cpu_seconds_per_request
cores to provision    = CPU demand / target_utilisation
```

`cpu_seconds_per_request` must come from a measured value: process CPU time divided by completed requests over a steady window (for example from JFR, `/proc`-style counters, or container CPU metrics). Use different values for hit paths, miss paths and checkout paths.

8.2 Placeholders for your measurements.

| Path | Measured CPU time per request | Source of measurement | Status |
|---|---|---|---|
| Browse, cache hit |  |  | NOT EXECUTED |
| Browse, cache miss |  |  | NOT EXECUTED |
| Cart |  |  | NOT EXECUTED |
| Checkout |  |  | NOT EXECUTED |
| Database CPU per transaction |  |  | NOT EXECUTED |

8.3 ILLUSTRATIVE illustration using a single ASSUMED blended value of 1 ms (0.001 s) of CPU per origin request, target utilisation 60 percent (ASSUMPTION). Replace 1 ms with your measurement.

| Scenario | Rate | CPU demand | Cores at 60 percent |
|---|---|---|---|
| Case A (7.1) | 50,000 / s | 50 cores | 83.3, so 84 |
| Case B spike if fully served (7.2) | 1,000,000 / s | 1,000 cores | 1,667 |
| Case C origin only (7.3) | 331,667 / s | 331.7 cores | 552.8, so 553 |

Edge CPU is excluded from Case C. A laptop's eight cores cannot reproduce any of these; they only show the formula.

8.4 Caveats. Laptop CPU time per request is measured on a different CPU architecture, different clock behaviour (thermal limits), with load generator and database competing for the same cores. Treat laptop-derived cpu_seconds_per_request as an optimistic or at best relative value (section 14).

---

## 9. Bandwidth, storage, replica and shard estimates

### 9.1 Bandwidth

```text
bandwidth (bytes/s) = lambda x average_response_bytes
Gbit/s              = bytes/s x 8 / 10^9
```

ILLUSTRATIVE with ASSUMPTION average response 20 KB uncompressed, 5 KB compressed:

| Scenario | Rate | Response size | Bandwidth |
|---|---|---|---|
| Case A | 50,000 / s | 20 KB | 1,000 MB/s = 8 Gbit/s |
| Case A compressed | 50,000 / s | 5 KB | 250 MB/s = 2 Gbit/s |
| Case C edge egress | 16,666,667 / s | 20 KB | about 333 GB/s, about 2.67 Tbit/s |
| Case C origin egress (browse misses only) | 165,000 / s | 20 KB | 3.3 GB/s = 26.4 Gbit/s |

The edge-egress figure is the reason a CDN exists: no single origin network can serve it. Localhost bandwidth on a laptop is effectively unbounded and says nothing about real networks.

### 9.2 Storage

```text
storage per day   = records per day x bytes per record x overhead factor
retained storage  = storage per day x retention days
```

ILLUSTRATIVE with ASSUMPTIONS: 200,000 orders/day, 2 KB per order, overhead factor 3 for indexes, WAL and replication slack:

- Orders: 200,000 x 2 KB = 400 MB raw per day; x 3 = 1.2 GB per day; 365 days = 438 GB.
- Outbox and events: 200,000 orders x 4 events x 1 KB = 800 MB per day raw; retained 7 days = 5.6 GB raw.
- Catalogue: 10,000 products x 5 KB = 50 MB (the lab). A 10,000,000-product catalogue would be 50 GB raw.

The factor 3 is a placeholder; measure table and index sizes from the database's own catalog after loading the seed.

### 9.3 Replica count

```text
read replicas needed = ceil(database_read_qps / (replica_capacity x target_utilisation))
```

ILLUSTRATIVE: Case A reads 2,375 / s; replica capacity 5,000 read queries/s at 60 percent = 3,000 usable (ASSUMPTIONS): 2,375 / 3,000 = 0.79, so one replica suffices for capacity. At a 90 percent hit ratio, reads are 4,750 / s and 4,750 / 3,000 = 1.58, so two. Replicas are often justified by availability and failover rather than by throughput. Replica lag then adds a consistency requirement: reads that must see a user's own write cannot go to a lagging replica (`week-14`).

### 9.4 Shard count

```text
shards = ceil(peak_row_writes_per_second / (shard_write_capacity x target_utilisation))
```

ILLUSTRATIVE for Case A with the 3x burst: peak writes = 2,500 x 3 = 7,500 / s; usable shard capacity 2,500 / s (section 7.3 ASSUMPTION): shards = 7,500 / 2,500 = 3. Case C: 34 (section 7.3). Add a hot-shard check: a shard key with skewed demand makes the busiest shard the effective limit, not the average.

---

## 10. Queue growth and drain time

10.1 Formulas. Let lambda_in be the arrival rate and mu the consumer capacity (both messages/s).

```text
backlog growth during overload   = (lambda_in - mu) x t_overload
drain time                       = backlog / (mu - lambda_after)        (requires mu > lambda_after)
wait of newest message           = backlog / mu
time to fill a bounded queue     = queue_limit / (lambda_in - mu)
```

If mu <= lambda_after the backlog never drains. A queue moves load in time; it does not create capacity and does not provide global FIFO ordering across partitions or competing consumers.

10.2 ILLUSTRATIVE example. ASSUMPTIONS: lambda_in = 10,000 messages/s for 60 s, mu = 4,000 messages/s, lambda_after = 2,000 messages/s.

| Quantity | Calculation | Value |
|---|---|---|
| Backlog after burst | (10,000 - 4,000) x 60 | 360,000 messages |
| Wait of the newest message at the end of the burst | 360,000 / 4,000 | 90 s |
| Drain time after burst | 360,000 / (4,000 - 2,000) | 180 s |
| Time to fill a 50,000 message bound | 50,000 / (10,000 - 4,000) | 8.3 s |

With a bound, after 8.3 s the producers must be rejected or slowed (backpressure); without a bound the queue grows, memory or disk fills, and message age exceeds any business deadline (for example a payment expiry window). Monitor consumer lag and oldest-message age, not only depth.

10.3 Recovery after consumer failure. If a consumer group stops for T seconds while arrivals continue at lambda, backlog = lambda x T; drain needs spare capacity (mu - lambda). Size mu with headroom, for example 2x the steady rate, so recovery is not measured in hours. Consumers must be idempotent because redelivery after a crash is normal (`week-11`).

---

## 11. Sensitivity analysis

State which assumption dominates before arguing about the others.

### 11.1 Requests-per-session assumption (Case A, N = 1,000,000 sessions)

| Think time per session | Requests per second per session | lambda = N / Z | In-flight at 50 ms |
|---|---|---|---|
| 5 s | 0.2 | 200,000 | 10,000 |
| 10 s | 0.1 | 100,000 | 5,000 |
| 20 s | 0.05 | 50,000 | 2,500 |
| 60 s | 0.0167 | 16,667 | 833 |

A 12x difference in think time produces a 12x difference in load. This single assumption deserves more scrutiny than the database tuning.

### 11.2 Hit ratio versus origin database reads (reads = 47,500 / s)

See section 5.2. The sensitivity is highest above 95 percent.

### 11.3 Burst factor versus shards (Case A base 2,500 writes/s; 2,500 usable per shard)

| Burst factor | Peak writes per second | Shards |
|---|---|---|
| 1x | 2,500 | 1 |
| 2x | 5,000 | 2 |
| 3x | 7,500 | 3 |
| 5x | 12,500 | 5 |
| 10x | 25,000 | 10 |

### 11.4 Utilisation target versus cores (Case A: 50 cores of demand)

| Target utilisation | Cores |
|---|---|
| 40 percent | 125 |
| 60 percent | 83.3, so 84 |
| 80 percent | 62.5, so 63 |

Running hotter saves cores but removes headroom for bursts, GC pauses and a failed neighbour replica; queueing delay grows steeply as utilisation approaches 100 percent.

### 11.5 Hold time versus pool bound

See the table in section 3.3. Halving hold time doubles the bound; this is why shortening transactions (removing remote calls from inside a transaction, indexing) is usually the first fix before any pool change.

### 11.6 One-at-a-time method

Change one assumption at a time, record the output change in the results table (section 15), and rank assumptions by output swing. Combine two only when you suspect interaction (for example hit ratio and miss latency).

---

## 12. SLO and error-budget example

All numbers ILLUSTRATIVE; they show the method, not a recommended target.

12.1 SLIs and SLOs (30-day window).

| Journey | SLI | SLO |
|---|---|---|
| Checkout | Fraction of checkout requests that return a correct, non-5xx result (a controlled 409 stock rejection counts as a correct result) | 99.9 percent |
| Browse | Fraction of browse requests answered under 300 ms | 99 percent (95 percent of requests under 300 ms is also a common shape; choose and state one) |
| Reservation expiry | Fraction of expired reservations released within 60 s | 99.5 percent |

12.2 Error budget for checkout. Budget = 1 - 0.999 = 0.1 percent. A 30-day window is 30 x 24 x 60 = 43,200 minutes.

- Time view: 0.1 percent of 43,200 = 43.2 minutes of complete unavailability.
- Request view: at an average of 100 checkout requests/s (ASSUMPTION), 100 x 2,592,000 s = 259,200,000 requests in 30 days; the budget allows 259,200 failures.

12.3 Burn rate. Burn rate = observed error rate / budget rate. At burn rate 14.4 the window's budget is exhausted in 30 days / 14.4 = about 2.08 days, and one hour of burn consumes 14.4 / 720 = 2 percent of the monthly budget (720 hours in 30 days). A fast-burn alert at 14.4 over one hour and a slow-burn alert at a lower rate over a longer window are common starting points; tune them from your own incident data. At 14.4x the checkout error rate would be 14.4 x 0.1 percent = 1.44 percent.

12.4 Policy. When the budget is spent, stop feature releases that raise risk and spend the time on reliability work. The budget exists to make that trade-off explicit, in the language stakeholders use (`week-20`).

---

## 13. Graceful degradation priorities

Order of protection, highest first. Under overload shed from the bottom of the list upward.

| Priority | Capability | Degraded behaviour allowed | Never sacrificed |
|---|---|---|---|
| 1 | Payment correctness | Payments may be slower or temporarily unavailable | No double charge, no lost payment, unknown state reconciled |
| 2 | Inventory correctness | Reservation may be rejected or queued | No overselling, no negative stock; database is the authority |
| 3 | Order integrity | Confirmation notification may be delayed | Order, reservation and payment stay consistent (outbox) |
| 4 | Checkout availability | Admit fewer shoppers via a waiting room; bounded queue; explicit 429 or 503 | Protected capacity reserved for checkout |
| 5 | Cart | May fall back to short-lived or client-held state | Not allowed to reserve stock implicitly |
| 6 | Browse and search | May be stale, cached, truncated, or served without recommendations | Staleness is acceptable here only |
| 7 | Recommendations, optional estimates | Dropped first | Nothing |

```mermaid
flowchart TD
    L["Load rising"] --> S1["Shed recommendations and optional estimates"]
    S1 --> S2["Serve stale browse and search from cache"]
    S2 --> S3["Cart to degraded mode"]
    S3 --> S4["Waiting room limits new checkout entrants"]
    S4 --> S5["Explicit 429 or 503 with Retry-After"]
    S5 --> P["Payment and inventory correctness remain intact"]
```

Rules: shed early and explicitly; return a defined response rather than a timeout; keep a protected pool of connections and threads for checkout; never serve cached stock as reservation authority; and rehearse degradation in the labs (`week-12`, `week-15`).

---

## 14. Why laptop numbers diverge from production

Local measurements are useful for correctness, relative comparisons and bottleneck order. They diverge from production for the reasons below. Never extrapolate an absolute laptop number to production.

14.1 Shared resources on one machine.

- Load generator, application, database, cache, broker and monitoring all compete for the same CPU cores and the same unified memory. A saturated load generator under-reports latency and throughput.
- Docker on macOS runs containers inside a Linux virtual machine; memory and CPU limits apply to that VM, and file-sharing and networking add overhead that real Linux hosts do not have. Verify settings on the Mac.

14.2 Hardware behaviour.

- The MacBook Air is passively cooled: sustained load can cause thermal throttling, so throughput drifts downward during a long run. Repeat runs and record the order.
- Apple Silicon (ARM64) performance characteristics differ from typical x86 server CPUs; core types (performance versus efficiency) are scheduled differently from server cores.
- Disk durability differs: SSD latency, and how `fsync` is honoured through the virtualisation layer, can make commit latency unrepresentative of production storage. Verify before drawing conclusions about write throughput.

14.3 Network.

- Loopback has near-zero latency, no packet loss, no TLS offload, no cross-AZ hops, and effectively unlimited bandwidth. Real systems add milliseconds per hop, and those milliseconds appear in W, which Little's Law converts into concurrency.

14.4 Data and cache effects.

- Small synthetic datasets (10,000 rows, optionally 100,000) fit entirely in memory and caches, so queries look faster and hit ratios look higher than with production-sized data and skewed access.
- Real traffic has long-tail and hot-key distributions that a uniform synthetic generator does not reproduce unless you design it to.

14.5 Missing production phenomena.

- No noisy neighbours, no cross-tenant interference, no garbage-collector differences from larger heaps, no autoscaler lag, no real failover time, no operating-system limits at scale (file descriptors, ephemeral ports), no provider throttling.
- Single-node infrastructure has no replication or partition behaviour; failover observed locally is a mechanism demonstration, not a timing guarantee.

14.6 Measurement validity.

- Warm-up (JIT compilation, cache fill, connection establishment) distorts short runs; record it and discard it explicitly.
- Closed-model generators and coordinated omission understate tail latency (section 2.3).
- Single runs mislead; record repeated runs and the spread.
- Observability itself consumes CPU and memory on the same machine.

14.7 What local labs do prove.

- Invariants (exactly three reservations for ten buyers and three phones; total balance preserved; no duplicate charge).
- The shape of saturation: where latency bends, which resource saturates first, how bounded admission changes failure from timeouts to controlled rejections.
- Relative effects of a change under the same workload (before and after).
- Correct behaviour of failure handling code paths.

14.8 What requires production-like validation.

- Multi-AZ availability, managed failover timing, geographic CDN behaviour, real million-user load, and cost. See `CLOUD_EQUIVALENCE.md` section 5.

14.9 Carrying a result forward. Report ratios (for example "caching reduced database reads by a factor of N under this workload"), shapes and bottleneck order. Mark absolute numbers as laptop-only and never as a capacity statement.

---

## 15. Blank measured-results templates

Fill only from runs you actually executed. A blank row means NOT EXECUTED. Do not copy numbers from this file's illustrative examples into these tables.

### 15.1 Run header

| Field | Value |
|---|---|
| Week and scenario ID |  |
| Date |  |
| Hardware (model, RAM) and macOS version |  |
| Container VM CPU and memory limits |  |
| Software versions (Java, Spring Boot, database, cache, broker) |  |
| Dataset size and seed |  |
| Workload model (closed virtual users or open arrival rate) |  |
| Concurrency or arrival rate |  |
| Warm-up duration |  |
| Measured duration |  |
| Number of repeated runs |  |
| Load generator CPU during run |  |
| Status | NOT EXECUTED |

### 15.2 Results

| Run | Offered load (req/s) | Completed throughput (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Error rate | Timeout rate | HTTP 429 or 503 count | Status |
|---|---|---|---|---|---|---|---|---|---|
| 1 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 15.3 Saturation evidence

| Resource | Metric | Value | Status |
|---|---|---|---|
| Connection pool | Active, idle, pending, acquisition timeouts |  | NOT EXECUTED |
| Database | Active connections, lock waits, slow queries |  | NOT EXECUTED |
| Application CPU | Process CPU percent |  | NOT EXECUTED |
| Memory and GC | Heap used, GC pause p99 |  | NOT EXECUTED |
| Threads | Platform and virtual thread counts, blocked threads |  | NOT EXECUTED |
| Cache | Hit ratio, evictions, outage fallback load |  | NOT EXECUTED |
| Queue | Depth, oldest-message age, consumer lag |  | NOT EXECUTED |

### 15.4 Before and after

| Change | Metric | Before | After | Regression observed |
|---|---|---|---|---|
|  |  |  |  |  |

Report regressions as well as improvements, and state limitations (section 14).

### 15.5 Assumption register

| ID | Assumption | Value | Source (measured or chosen) | Sensitivity rank | Owner |
|---|---|---|---|---|---|
| A1 |  |  |  |  |  |

---

## 16. Using this model in the curriculum

| Week | Use of the model |
|---|---|
| `week-01` | Little's Law for request concurrency; heap and CPU time per request as inputs to section 8 |
| `week-02` | Pool bound table (3.3), virtual threads versus pool (4.3), connection hold time |
| `week-12` | Retry amplification (3.5), bounded queues (10), load shedding (13) |
| `week-13` | Hit ratio, stampede, outage multiplier (5) |
| `week-14` | Replica and shard estimates (9.3, 9.4), hot shard |
| `week-15` | Full application: stress cases (7), worksheet, queue and drain (10), fairness and admission (13); see `../week-15/` |
| `week-20` | SLO and error budget (12), measured-results discipline (15) |
| `week-22` | Per-tenant quotas as admission control; cost and capacity worksheet |
| `week-24` | End-to-end SLO and capacity review across the integrated system |

Every week's `19-CAPACITY-PLANNING.md` states which of these sections apply and which do not, and cross-references `week-15` for the full model.
