# 19 - Capacity planning (Week 04, ParcelPath)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started or measured. Every number is ILLUSTRATIVE (computed from the stated assumptions), an ASSUMPTION (an input you must defend and replace by a measurement), an ESTIMATE, PREDICTED or UNVERIFIED. No benchmark result exists; every results table is blank and a blank row means NOT EXECUTED. Commands that depend on macOS, the JDK, Maven resolution, or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 / grpc-java behaviour are marked "verify on the Mac". The fictional courier company, its parcels, partners and volumes are invented; no real carrier is represented. The working directory for every command is `week-04`.

Related: [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) (the model this document applies; sections are cited by heading text), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md) (CMP-03 thread models, CMP-08 deadline budget), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [09-SCENARIOS.md](09-SCENARIOS.md), [11-PERFORMANCE.md](11-PERFORMANCE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [17-VERIFICATION.md](17-VERIFICATION.md) (known defects in its section 8), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

Units: KB = 1,000 bytes, MB = 1,000,000 bytes, KiB and MiB = 1,024-based (used for JVM memory). 1 Mbit/s = 125 KB/s.

## 1. Applicability of the capacity model

Week 04 is NOT one of the weeks that hosts a full capacity exercise; Week 15 does ([../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md)). This document applies the parts of the model that ParcelPath can illustrate and says plainly which parts it cannot.

| Model part (heading in CAPACITY_MODEL.md) | Applies to ParcelPath? | Where used here |
|---|---|---|
| Little's Law | YES, central: Tomcat threads, courier concurrency, connection counts | sections 4, 6, 7 |
| Connection budget across replicas, workers and administrative headroom | YES, adapted: the scarce shared resource is the courier planner's concurrency, not a database | section 7 |
| Why bigger pools or virtual threads can worsen saturation | YES: S04-10 is its miniature | sections 4.6, 11 |
| Retry amplification | YES: the retry and timeout storm | section 9 |
| Bounded admission and load shedding | YES in design; NOT implemented in code (no bulkhead, no 429) | sections 7, 15 |
| Closed versus open workload models, coordinated omission | YES for reading the lab tools (all closed or sequential) | section 17 |
| Cache hit ratio, checkout conversion, hot SKU, shards | NO: no cache, no database, no checkout | none |
| CPU and core estimates, bandwidth | YES, formula level | sections 5, 10 |
| Queue growth and drain time | YES for the accept queue and a retry backlog | section 14 |
| SLO and error-budget example | YES, method | section 12 |
| Graceful degradation priorities | YES: the ETA is the first thing to shed | section 15 |
| Why laptop numbers diverge from production | YES | section 16 |
| Blank measured-results templates | YES | section 17 |

### 1.1 The million-user lab (specification 7A.D) for Week 04

Week 04 is not a listed week of the million-user lab. It applies in MINIATURE, exactly as the generation brief states: item 3 (bounded admission, deadlines, cancellation, protected capacity) through scenarios S04-05 (a delayed courier triggers a bounded timeout; the unbounded baseline hangs), S04-06 (deadlines propagate and cancellation reaches the courier) and S04-10 (thread models under a slow courier); and item 1 (platform versus virtual threads do not add downstream capacity) through S04-10, where the courier simulator receives all 60 calls in every runtime. Nothing is run at a million users. Section 11 contains a THEORETICAL million-user arithmetic for ParcelPath that is never executed, to show which resource saturates first; the full model (admission, waiting room, shards, cost) belongs to Week 15.

### 1.2 What the laptop can and cannot say

It can say: relative effects under the same workload (platform against virtual against reactive at 60 concurrent requests), the shape of saturation (waves of `ceil(60 / threads)`), and whether the deadline budget bounds the wait. It cannot say: how many requests per second a production instance serves, how the courier planner behaves under real overload, TLS cost over a real network, or anything about multiple replicas. All load generators of this week are closed or sequential models running on the same cores as the application (see the table in section 17.1).

## 2. Assumptions A1 .. A26 (every one labelled ASSUMPTION unless stated)

Replace each by a measured value when you have one and record it in the register of section 17.5.

| ID | Assumption | Value | Basis |
|---|---|---|---|
| A1 | Parcels in transit at any time (stage 2 scale) | 1,000,000 | ASSUMPTION: a regional courier; the laboratory fixture has 100 |
| A2 | Customer tracking views per parcel per day | 4 | ASSUMPTION |
| A3 | Share of daily views inside the 12-hour day window | 80 percent | ASSUMPTION |
| A4 | Peak-to-average factor inside the window | 3 | ASSUMPTION |
| A5 | Partner systems and their steady read rate | 20 partners x 5 requests/s = 100 requests/s | ASSUMPTION |
| A6 | Share of tracking views and partner reads that also ask for an ETA | 10 percent | ASSUMPTION |
| A7 | New parcels per day and courier events per parcel life | 1,000,000 and 6 | ASSUMPTION: 6,000,000 events/day |
| A8 | Service time of a read (tracking, history) on one thread | 3 ms | ASSUMPTION: in-memory lookup, per-parcel lock, JSON encode, dispatch |
| A9 | Service time of a courier event POST | 4 ms | ASSUMPTION: strict parse, validation, transition check, append |
| A10 | Healthy courier latency | 120 ms | ASSUMPTION: the planner's typical answer; ETA handler adds 5 ms of overhead (ETA W = 125 ms) |
| A11 | Degraded courier latency (slow, not down) | 2,000 ms | ASSUMPTION |
| A12 | Hung courier (no answer until its own limit) | 10,000 ms | ASSUMPTION: the simulator's own cap of `MAX_DELAY_MS` is 10,000 ms |
| A13 | Tomcat worker pool | 200 (`server.tomcat.threads.max`); lab runs use 20 | the file `application.properties`; S04-10 |
| A14 | Courier budget per request | default 1000 ms, maximum 5000 ms, reserve 50 ms, wait margin 25 ms | `Limits`, `CourierClient` |
| A15 | CPU per request, blended | 0.5 ms | ASSUMPTION: replace with measured process CPU time divided by completed requests |
| A16 | CPU of one new TLS handshake (RSA 2048 server key, TLS 1.3) | 1.0 ms | ASSUMPTION; ECDSA and session resumption lower it |
| A17 | Target utilisation of threads and cores | 50 percent threads, 60 percent cores | ASSUMPTION |
| A18 | Replicas of the tracking service (HA) | 3 | ASSUMPTION |
| A19 | Courier planner concurrency capacity (all consumers) | 150 concurrent requests | ASSUMPTION: a dependency with a finite limit (the lab simulator has none) |
| A20 | Courier planner headroom reserved for others and operations | 50 concurrent requests | ASSUMPTION |
| A21 | Response sizes | tracking about 320 bytes of JSON body, history page of 20 events about 2,400 bytes (CMP-01 arithmetic), headers about 250 bytes on HTTP/1.1 | ESTIMATE from the field texts |
| A22 | Memory per stored event (record plus strings plus list slot) | 250 bytes | ESTIMATE |
| A23 | Heap | 512 MiB default (`--heap 512m` in `start.sh`), about 150 MiB assumed already used by the runtime | ASSUMPTION |
| A24 | Reserved stack per platform thread | 1 MiB | ESTIMATE: typical 64-bit JVM default; committed memory is much smaller |
| A25 | Heap per parked virtual thread | 2 KiB | ESTIMATE |
| A26 | Client retries on 504 | up to 2 retries (3 attempts), no jitter, in the storm scenario | ASSUMPTION |

## 3. Traffic model

### 3.1 The numbers that must not be confused (ILLUSTRATIVE, stage 2: 1,000,000 parcels in transit)

| Quantity | Calculation | Value | Label |
|---|---|---|---|
| Customer views per day | 1,000,000 x 4 | 4,000,000 | ILLUSTRATIVE |
| Views inside the 12-hour window | 4,000,000 x 0.8 = 3,200,000 over 43,200 s | 74.1 per second on average | ILLUSTRATIVE |
| Peak customer read rate | 74.1 x 3 | 222.2 per second | ILLUSTRATIVE |
| Partner read rate | 20 x 5 | 100 per second | ILLUSTRATIVE |
| Courier events per day | 1,000,000 x 6 | 6,000,000 | ILLUSTRATIVE |
| Event rate, average and peak | 6,000,000 / 86,400 = 69.4; x 3 | 69.4 and 208.3 per second | ILLUSTRATIVE |
| ETA requests at the peak | 10 percent of (222.2 + 100) | 32.2 per second | ILLUSTRATIVE |
| Total offered rate at the peak | 222.2 + 100 + 208.3 + 32.2 | 562.7 requests per second | ILLUSTRATIVE |

Offered load is not completed throughput: offered >= admitted >= completed >= goodput (CAPACITY_MODEL, vocabulary). The ParcelPath code admits everything the connector accepts and has no rate limit; during an incident the completed rate falls below the offered rate and the difference is queueing, 503 from the OS accept queue, client timeouts or 504 answers.

### 3.2 What one request costs (SOURCE: the code)

| Endpoint | What runs | Touches the courier? | Thread held for |
|---|---|---|---|
| `GET /api/v1/parcels/{id}/tracking` | `RequestIdFilter`, stats filter, per-parcel lock, one snapshot, Jackson 3 encode | no | about A8 (3 ms) |
| `GET /api/v1/parcels/{id}/history?limit&cursor` | decode cursor, lock, slice of at most 100 events | no | about 3 ms for 20 events (grows with the page) |
| `GET /api/v1/parcels?status&limit&cursor` | scan of the parcel array from the cursor position; with a status filter the scan skips non-matching parcels | no | O(parcels scanned): with 100 parcels negligible; at 1,000,000 parcels a sparse filter scans most of the array (ILLUSTRATIVE: a scan of 1,000,000 entries at 10 ns each = 10 ms) |
| `POST /api/v1/parcels/{id}/events` | token check (constant-time compare), body limit filter (411 without Content-Length, 413 above 16384 bytes), strict parse, field rules, transition, append under the parcel lock | no | about A9 (4 ms) |
| `GET /api/v1/parcels/{id}/eta` | validation, budget, one courier call (`sendAsync` plus `future.get`, or a `Mono`), strict reply check | YES: one call per request | the courier latency (bounded by the budget) |
| gRPC `GetTracking`, `ListHistory`, `GetEta` | the same core; `GetEta` blocks like the REST handler | `GetEta` only | like REST |

The decisive structural fact: tracking, history and the list never call the courier, so they are not slowed by a slow courier in terms of the work they do. They ARE slowed when they must share a bounded thread pool with ETA requests that hold threads for a long time (section 4.5).

### 3.3 Read and write mix at the peak (ILLUSTRATIVE)

| Class | Rate | Share of total |
|---|---|---|
| Customer and partner reads (tracking, history) | 322.2 per second | 57.3 percent |
| Courier event writes | 208.3 per second | 37.0 percent |
| ETA calls | 32.2 per second | 5.7 percent |
| Total | 562.7 per second | 100 percent |

The ETA is 5.7 percent of the requests but it is the only class whose service time is set by a dependency; section 4 shows it dominating thread demand whenever the courier degrades.

### 3.4 From a closed generator to customers

`slowload` is a closed model (CAPACITY_MODEL, "Closed versus open workload models"): with concurrency N and response time R it offers N / (R + Z) requests per second where the think time Z is 0. At concurrency 60 and a response time of 0.5 s it offers 120 requests per second; if the response time degrades to 3 s it offers only 20 per second, so a closed generator under-reports overload. A real partner polling at a fixed rate is an open source: it keeps offering the same rate while the system slows. Use `slowload` for the wave shape and invariants (S04-10), never for capacity statements.

## 4. Sizing the Tomcat thread pool with Little's Law

### 4.1 Formula and the project's numbers

L = lambda x W: the average number of threads busy equals the arrival rate times the time each request holds a thread. For a blocking runtime (`mvc-platform`) threads busy = requests in the handler; the throughput bound of a pool of T threads against a request that holds a thread for W seconds is T / W.

| Pool T | W = 3 ms | W = 125 ms (healthy ETA) | W = 500 ms (S04-10) | W = 2,000 ms | W = 10,000 ms |
|---|---|---|---|---|---|
| 20 (lab) | 6,667 per second | 160 per second | 40 per second | 10 per second | 2 per second |
| 50 | 16,667 | 400 | 100 | 25 | 5 |
| 200 (default) | 66,667 | 1,600 | 400 | 100 | 20 |

These are ideal upper bounds before any overhead (CPU, queueing variance, GC pauses): a bound, not a prediction. The 3 ms column is far above what the CPU supports (section 5), so threads do not bound the cheap endpoints; the right-hand columns show where the pool bounds the ETA.

### 4.2 Healthy peak, stage 2 (ILLUSTRATIVE)

| Class | lambda (per second) | W (s) | L = lambda x W |
|---|---|---|---|
| Customer and partner reads | 322.2 | 0.003 | 0.97 |
| Courier events | 208.3 | 0.004 | 0.83 |
| ETA (healthy courier, W = 0.125) | 32.2 | 0.125 | 4.03 |
| Total threads busy on average | | | 5.83 |

At 50 percent target utilisation (A17) the healthy steady state needs 5.83 / 0.5 = 11.7, so 12 threads. The 200 configured threads are not sized from the healthy case; they are the margin that has to absorb the degraded cases below. A pool is correctly sized when the DEGRADED bounded case still fits, not when the healthy case does.

### 4.3 The courier degrades: the ETA holds threads (ILLUSTRATIVE)

Per-request hold of an ETA is the courier time, capped by the budget: with a budget D the bounded handler holds a thread for at most about D + 25 ms (the courier timeout `max(1, remaining - 50)` plus the 25 ms wait margin plus a few milliseconds of handling; the budget starts when the handler starts, so waiting for a thread before it is NOT counted).

| Situation | ETA hold W | L of the ETA class = 32.2 x W | Total L (other classes 1.80) | Fraction of 200 threads |
|---|---|---|---|---|
| Healthy courier | 0.125 s | 4.0 | 5.8 | 2.9 percent |
| Slow courier, bounded D = 1000 ms: the call takes 2,000 ms but is cut at the budget | 0.975 s | 31.4 | 33.2 | 16.6 percent |
| Slow courier, UNBOUNDED (`--unbounded-courier`, the flawed baseline) | 2.0 s | 64.4 | 66.2 | 33.1 percent |
| Hung courier, bounded D = 1000 ms | 0.975 s | 31.4 | 33.2 | 16.6 percent |
| Hung courier, bounded, clients ask the maximum D = 5000 ms | 4.975 s | 160.2 | 162.0 | 81.0 percent |
| Hung courier, UNBOUNDED, courier cap 10 s | 10 s | 322 | 323.8 | 161.9 percent: EXHAUSTED |

In the last row demand exceeds supply: 200 threads / 10 s = 20 ETA requests per second complete, against 32.2 offered. The surplus waits for a worker (queued connections up to `max-connections` 2000, then the OS accept queue of 100, then connection failures), every tracking, history and event request queues behind the stuck ETAs, and the response time of ALL endpoints becomes the queue wait. This is the incident of [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md) (slow courier exhausting threads) and S04-05 in miniature. A queued connection waits for a thread; the 504 budget does not start until a handler runs, so the CLIENT sees queue wait plus budget (queueing behaviour of Tomcat 11 is UNVERIFIED: verify on the Mac).

### 4.4 The maximum budget as a capacity parameter

The maximum accepted `X-Deadline-Ms` (5000) is a capacity decision, not only a validation rule. The worst threads the ETA class can hold is lambda_ETA x D_max. To let the ETA use at most a share s of the T threads:

```text
D_max <= s x T / lambda_ETA
```

ILLUSTRATIVE: s = 50 percent, T = 200, lambda_ETA = 32.2 per second: D_max <= 0.5 x 200 / 32.2 = 3.1 s, so the configured 5000 ms is too generous for this load unless the ETA is capped some other way; with s = 25 percent, D_max <= 1.55 s. With client retries (section 9), lambda_ETA triples and the same rule gives D_max <= 1.04 s at s = 50 percent. The default budget of 1000 ms satisfies the rule in both cases (L = 31.4 and 94.2 threads, 15.7 and 47.1 percent of 200).

### 4.5 One pool, two kinds of work

On `mvc-platform` the same pool serves cheap tracking requests and slow ETA requests. Isolating them is the bulkhead pattern: a separate executor, a semaphore around the ETA handler, or a separate port or instance for ETA. NOT implemented in the code (the ETA acquires the shared Tomcat threads; the gRPC `GetEta` runs on grpc-java's own unbounded executor in `mvc-platform` and a virtual-thread-per-task executor in `mvc-virtual`, so `--tomcat-threads` bounds REST only: 18-TECHNOLOGY-COMPARISONS.md, CMP-03). The design target is in section 7.

### 4.6 What virtual threads and WebFlux change in the sizing

| Quantity | mvc-platform | mvc-virtual | reactive |
|---|---|---|---|
| Limit on in-flight ETA requests | T (200, or 20 in the lab) | none from threads; memory and file descriptors | the Netty pool towards the courier: 512 connections, 1024 pending |
| Memory per waiting request | one platform thread: about 1 MiB reserved stack (A24) | about 2 KiB of heap (A25) | a subscription object, a few KiB (ESTIMATE) |
| Threads for 322 ETA waiting (hung courier, unbounded) | 322 platform threads, about 322 MiB reserved | 322 virtual threads, about 0.6 MiB | a handful of event-loop threads |
| Capacity of the courier | unchanged | unchanged | unchanged |
| New risk | pool exhaustion | the courier is hit by every caller at once (no natural throttle) | pool queueing eats the budget (the `Mono.timeout` includes the acquire wait) |

The foundation rule (CAPACITY_MODEL, "Why bigger pools or virtual threads can worsen saturation"): virtual threads remove the limit on application threads, not on the dependency's capacity; with a saturated dependency, adding concurrency only increases W. ILLUSTRATIVE with this project's numbers: the courier planner can serve at most C_courier = 100 concurrent requests for ParcelPath (A19 minus A20); at W = 2 s its throughput is 100 / 2 = 50 requests per second. If 322 ETA requests per second arrive (a stress case) with virtual threads, 322 x 2 = 644 concurrent calls are offered to a dependency that holds 100: the surplus queues or fails at the dependency, W grows beyond 2 s, and the budget turns those into 504 answers; threads were never the limit, the courier was.

### 4.7 Lab predictions derived from the model (PREDICTED, blank measured column)

| Scenario input (S04-10: 60 requests, concurrency 60, courier 500 ms, deadline 2000 ms) | Model | PREDICTED | Measured |
|---|---|---|---|
| mvc-platform, T = 20 | waves = ceil(60 / 20) = 3; bound 20 / 0.5 = 40 per second | `maxInFlight` about 20, `elapsed_ms` about 1500 to 2000 |  |
| mvc-virtual | one wave | `maxInFlight` about 60, `elapsed_ms` about 600 to 1000 |  |
| reactive | one wave | `maxInFlight` about 60, `elapsed_ms` about 600 to 1000, threads at most `max(4, CPU cores)` |  |
| Courier simulator `requests` | every call reaches it | 60 per run in all three |  |
| Sweep T = 10, 20, 50, 200 | `ceil(60 / T) x 0.5 s` idealised | 3.0, 1.5, 1.0, 0.5 s plus overhead |  |

## 5. Bandwidth and payload size

### 5.1 Formula

```text
bandwidth (bytes/s) = lambda x average_response_bytes     Mbit/s = bytes/s x 8 / 10^6
```

### 5.2 ILLUSTRATIVE at the stage-2 peak (A21)

| Class | Rate | Bytes per exchange (body + headers) | Bandwidth |
|---|---|---|---|
| Tracking reads | 225 per second (70 percent of 322.2) | 320 + 250 = 570 | 128 KB/s = 1.0 Mbit/s |
| History reads (20 events) | 97 per second (30 percent of 322.2) | 2,400 + 250 = 2,650 | 257 KB/s = 2.1 Mbit/s |
| Event POST (request about 150 bytes, response about 250 bytes, headers both ways about 500) | 208.3 per second | about 900 | 187 KB/s = 1.5 Mbit/s |
| ETA | 32.2 per second | about 70 + 250 = 320 | 10 KB/s |
| Total | | | about 582 KB/s, about 4.7 Mbit/s |

At this scale bandwidth is irrelevant to the sizing: it is three orders of magnitude below a 1 Gbit/s link (125 MB/s). The protobuf saving of CMP-01 (about 1.2 KB on a 20-event page, ESTIMATE) becomes a cost question only at much higher call rates: ILLUSTRATIVE, 10,000 history reads per second at 1.2 KB saved is 12 MB/s = 96 Mbit/s, which is material on a metered link and irrelevant on a LAN. Headers matter on HTTP/1.1: 250 bytes of headers is about 10 percent of a 2.65 KB history exchange and 44 percent of a 570-byte tracking exchange; HTTP/2 header compression and gRPC's smaller headers shift that ratio (not measured). Loopback bandwidth on a laptop is effectively unlimited and says nothing about a real network.

## 6. Connection counts and the cost of connection churn

### 6.1 Server-side connection budget (ILLUSTRATIVE)

| Source of connections | Count | Basis |
|---|---|---|
| Ingress or proxy upstream pool to each replica | 50 | ASSUMPTION |
| Partner systems over REST keep-alive | 20 partners x 4 pooled connections = 80 | ASSUMPTION |
| Partner systems over gRPC (one HTTP/2 channel each) | 20 | one channel is one connection |
| Total per replica, steady | 150 | |
| Configured `server.tomcat.max-connections` | 2,000 | `application.properties`; the headroom is 13 times |
| Keep-alive limits | 5 s idle, 100 requests per connection | `application.properties` |

The 100-requests-per-connection limit forces a client to reconnect every 100 requests: at 5 requests per second per partner connection that is one reconnect per 20 s per connection, negligible; for a hot proxy connection at 200 requests per second it is two reconnects per second. Set the idle timeout of every client pool BELOW the server's (5 s here) and below any load balancer's, or the first request after an idle period lands on a connection the server has just closed.

### 6.2 Connection churn is a CPU multiplier (ILLUSTRATIVE; CAPACITY_MODEL, "Why bigger pools ..." logic applied to TLS)

If every request used a new TLS connection (a client that builds a new client per call; `connbench --mode tls-h1-new`):

| Quantity | Calculation | Value |
|---|---|---|
| Handshakes per second | the whole peak rate, one per request | 562.7 |
| Handshake CPU | 562.7 x 1.0 ms (A16) | 0.56 cores |
| Request CPU (A15) | 562.7 x 0.5 ms | 0.28 cores |
| Total CPU | | 0.84 cores, three times the request CPU alone |

With pooling the handshake count is a few per second, so TLS cost becomes the record-layer encryption only. The structural cost of churn is bigger than the CPU: sockets in TIME_WAIT on the closing side (ephemeral port exhaustion: a client with about 16,000 ephemeral ports, the size of the macOS default range 49152 to 65535, and a TIME_WAIT of about 30 s can open about 550 new connections per second to ONE destination before it runs out, ESTIMATE; verify the range with `sysctl net.inet.ip.portrange.first` and `net.inet.ip.portrange.last` on the Mac), file descriptors, and on real networks one or two extra round trips per request (18-TECHNOLOGY-COMPARISONS.md, CMP-02). `connections.distinctRemotePorts` is the lab's proxy for this (17 section 8 item 8).

### 6.3 Client-side connections towards the courier

| Client | Bound | Consequence |
|---|---|---|
| MVC JDK `HttpClient` | no explicit connection limit configured; concurrency is bounded only by the Tomcat threads in `mvc-platform` (and by nothing in `mvc-virtual`); defaults of the `jdk.httpclient.*` properties are UNVERIFIED | In `mvc-virtual`, a hung courier with 322 concurrent ETA calls means 322 open sockets to the courier, one per call |
| Reactive `WebClient` | 512 connections, 1024 pending, 10 s acquire timeout, 10 s idle | bounded; beyond 512 concurrent calls the surplus waits and the wait consumes the budget |

An unbounded client turns a slow dependency into thread, connection and memory exhaustion. Little's Law gives the connections: L = lambda_ETA x W. At W = 2 s and 32.2 per second that is 64 open connections to the courier; in the stress case of 322 ETA requests per second against a hung courier (W = 10 s) it is 3,220 open connections, each holding a socket, a file descriptor and buffers on both sides. The point is that nothing in the MVC client limits that number; only the Tomcat threads do in `mvc-platform`, and nothing does in `mvc-virtual`.

## 7. The courier as a shared finite resource: concurrency budget and bulkhead

The foundation connection budget (CAPACITY_MODEL, "Connection budget across replicas, workers and administrative headroom") is: budget = M - A - B - K, split across replicas with a surge allowance for rolling updates. Applied to the courier planner as the shared resource:

```text
courier planner concurrency capacity           = M      = 150   (A19)
reserved for other consumers and operations    = A + B  = 50    (A20)
budget for ParcelPath                          = 100
per-replica cap, steady   = floor(100 / replicas)        = floor(100 / 3) = 33
per-replica cap, rolling  = floor(100 / (replicas + 1))  = floor(100 / 4) = 25
chosen per-replica bulkhead (rounded down for margin)    = 25
```

The rolling-update line governs because old and new replicas coexist during a deployment. Autoscaling changes the replica count: recompute for the MAXIMUM replica count, or the poolless scale-out exhausts the dependency exactly when load peaks.

### 7.1 Does a cap of 25 per replica serve the load? (ILLUSTRATIVE)

Per-replica ETA rate at the peak: 32.2 / 3 = 10.7 per second.

| Courier latency W | Capacity per replica = 25 / W | Demand 10.7 per second | Verdict |
|---|---|---|---|
| 0.125 s (healthy) | 200 per second | 10.7 | 5 percent utilised |
| 1.0 s | 25 per second | 10.7 | 43 percent |
| 2.0 s (degraded) | 12.5 per second | 10.7 | 86 percent: at the edge, no room for retries |
| 2.0 s with clients retrying twice (demand x 3 = 32.2) | 12.5 per second | 32.2 | OVERLOADED: 61 percent of attempts must be shed |
| 10 s (hung) | 2.5 per second | 10.7 | OVERLOADED: 77 percent shed |

A bulkhead does not create capacity; it converts the overload into fast, explicit rejections (503 with `Retry-After`, or a fast 504) instead of slow ones, and keeps the cheap endpoints alive. NOT IMPLEMENTED in ParcelPath: the closest controls are the budget (bounds the wait per request) and the reactive pool bound (bounds concurrency in that runtime only). The week 12 resilience material adds the bulkhead and a circuit breaker.

### 7.2 Courier capacity at the lab scale

The simulator has no concurrency limit (virtual-thread executor), so the lab cannot reproduce a saturated dependency (17 section 8 item 15). It reproduces the DELAY of one: `bash scripts/courier.sh delay 500` sets a latency that, together with a pool of 20 threads, shows the thread-bound shape (S04-10).

## 8. Deadline budgets: arithmetic across hops

### 8.1 What the code does

A budget starts when the handler starts, runs on the monotonic clock (`System.nanoTime`), and the courier call receives what is left:

```text
courier timeout = max(1, remaining - 50) ms
the handler waits at most courier timeout + 25 ms (REST via CourierClient; the client's own timeout normally fires first)
the courier receives  X-Deadline-Ms: max(1, remaining)   (the simulator records it and never obeys it)
gRPC budget = max(1, min(5000, context deadline remaining)); default 1000 when the client set no deadline
REST budget = X-Deadline-Ms in 1..5000, default 1000; anything else is 400 invalid_deadline
```

### 8.2 One hop (ILLUSTRATIVE)

| Header | Courier timeout | Answer if the courier needs 3,000 ms | Time to the answer (PREDICTED) |
|---|---|---|---|
| 500 | 450 ms | 504 `deadline_exceeded` | about 500 ms (within budget plus 150 ms, check C-20) |
| 1000 (default) | 950 ms | 504 | about 1000 ms |
| 5000 | 4950 ms | 200, `etaMinutes` 35 for PP-000050 | about 3000 ms |
| 51 | 1 ms (the reserve exceeds the budget) | 504 | at most a few ms |
| 50 or lower | 1 ms | 504 (almost surely) | a few ms |

Below a budget of about 51 ms the courier call is given 1 ms: the reserve (50 ms) is bigger than the budget. The minimum USEFUL budget is the courier's typical latency plus the reserve plus a margin for its tail: ILLUSTRATIVE, with a healthy courier p99 of 300 ms (ASSUMPTION), a useful minimum is 300 + 50 + 50 = 400 ms; a client that sends 100 ms turns every slow-tail answer into a 504 even though the courier is healthy.

### 8.3 Several hops (ILLUSTRATIVE; the courier planner in the lab does not obey the header, a production one should)

| Hop | Budget received | Time spent before the next call | Budget passed on |
|---|---|---|---|
| Mobile app | gives itself 2,000 ms | 20 ms (DNS, TLS reuse, request) | gateway receives 1,980 ms |
| Gateway | sets `X-Deadline-Ms: 1900` (keeps 80 ms for its own work and the reply) | 10 ms | ParcelPath budget 1,900 ms (within 1..5000) |
| ParcelPath handler | 1,900 ms | validation about 2 ms | courier timeout `max(1, 1898 - 50)` = 1,848 ms; header `X-Deadline-Ms: 1898` |
| Courier planner | 1,898 ms | its own database call gets its remaining minus its own reserve | (a real planner) |

The caller must hold a client timeout LARGER than the server budget plus the reserve and the margin (here at least 1,900 + 25 + handling, the PREDICTED answer by about 1,930 ms), or the client gives up first and the server keeps working (the cancelled-client incident). The rule: each hop's budget is smaller than its caller's, by at least that hop's own work, so that the failure is reported by the hop closest to the slow dependency rather than discovered at the edge.

### 8.4 Why a timeout alone is not enough

A timeout that returns without cancellation leaks work (CMP-09): on MVC REST a disconnect is not propagated (17 section 8 item 7), so a request abandoned by its client still holds a thread until the courier answers or the budget ends. In gRPC and WebFlux the cancel reaches the courier call. The wasted-thread arithmetic for the REST baseline: abandoned requests per second x remaining hold time = threads wasted. ILLUSTRATIVE: 10 percent of ETA callers give up at 300 ms during a degradation with D = 1000 ms: 3.2 per second abandoned x 0.675 s remaining = 2.2 threads wasted; with D = 5000 ms: 3.2 x 4.675 = 15 threads; the budget bounds the waste.

## 9. Retry amplification and the timeout storm (ILLUSTRATIVE; CAPACITY_MODEL, "Little's Law" retry-amplification formula)

Expected attempts per logical request with per-attempt failure probability p and up to r retries: 1 + p + p^2 + ... + p^r. During a hung courier p = 1, so attempts = r + 1.

| Case | p | r | Attempts per logical ETA | Attempt rate (32.2 logical per second) | Threads held at 0.975 s (D = 1000) | at 4.975 s (D = 5000) |
|---|---|---|---|---|---|---|
| Healthy (calls return in 0.125 s, nothing retries) | 0 | 2 | 1 | 32.2 | 4.0 (W = 0.125 s) | 4.0 |
| Half the calls fail | 0.5 | 2 | 1.75 | 56.4 | 55.0 | 280.3 |
| Hung courier | 1 | 2 | 3 | 96.6 | 94.2 | 480.6: EXHAUSTED (200 threads) |
| Hung courier | 1 | 3 | 4 | 128.8 | 125.6 | 640.8: EXHAUSTED |

The thread columns are an upper bound: they assume every attempt holds a thread for the full budget (true for a hung courier, pessimistic for "half fail", where the successful half returns after the healthy 0.125 s). A retry without jitter, without a retry budget (retries as a fraction of original requests) and without a circuit breaker converts a partial failure into a cascade: the retries arrive exactly when the courier is slowest, the courier's own queue lengthens, W grows, more calls time out, more retries follow. The ParcelPath ETA call is idempotent (a read), so a retry is safe; the problem is only the load. The server has no retry of its own (the courier client does not retry); retries are a client decision, which is why `Retry-After` and an explicit client retry budget belong in the API documentation (UNVERIFIED: the server does not send `Retry-After` today).

## 10. CPU, memory and GC

### 10.1 CPU (formula from CAPACITY_MODEL, "CPU and core estimates")

```text
CPU demand (cores) = lambda x cpu_seconds_per_request       cores = demand / target_utilisation
```

ILLUSTRATIVE with the blended 0.5 ms (A15, replace by a measurement), 60 percent target (A17):

| Scenario | Rate | CPU demand | Cores at 60 percent |
|---|---|---|---|
| Stage 2 peak (3.1) | 562.7 per second | 0.28 cores | 0.47, so 1 core |
| Stage 2 with TLS churn (6.2) | 562.7 per second | 0.84 cores | 1.4, so 2 cores |
| THEORETICAL million-user case (section 11) | 18,334 per second | 9.2 cores | 15.3, so 16 cores |

The laptop's cores are shared with the load generator and the courier simulator; a laptop-derived `cpu_seconds_per_request` is an optimistic relative value. Measure it as process CPU time divided by completed requests over a steady window (JFR or the OS process counters; verify on the Mac), once per path (tracking, history, event POST, ETA).

### 10.2 Memory

| Item | Value | Basis |
|---|---|---|
| Default heap | 512 MiB (`start.sh --heap 512m`, `PARCELPATH_HEAP`) | the script |
| Thread stacks | 200 threads x 1 MiB reserved = 200 MiB virtual (A24); committed memory far smaller; OFF the heap | ESTIMATE |
| Parked virtual threads | 322 x 2 KiB = about 0.6 MiB (A25) | ESTIMATE |
| Courier HTTP exchanges in flight | a few KiB each | ESTIMATE |
| Fixture | 100 parcels and 383 events: negligible | brief section 4 |

### 10.3 The in-memory store has a finite life (ILLUSTRATIVE; ADR-002)

State lives only in memory (17 section 8 item 1). At stage 2 the event stream is 69.4 events per second on average. At A22 (250 bytes per event):

| Quantity | Calculation | Value |
|---|---|---|
| Growth | 69.4 x 250 B | 17,361 bytes per second = 1.5 GB per day |
| Usable heap | 512 MiB = 536,870,912 B minus about 150 MiB runtime = 379,584,512 B | |
| Time to exhaustion | 379,584,512 / 17,361 | about 21,864 s, about 6.1 hours |

Even before the heap fills, a restart forgets every accepted event (S04-12, second half). The in-memory model is a laboratory simplification that cannot reach stage 2; persistence is the first scaling trigger (21-MIGRATION-AND-EVOLUTION.md, heading "Persistence for the in-memory store"). The parcel list with a status filter scans the parcel array (3.2): at 1,000,000 parcels that is a per-request cost proportional to parcels, another reason a real store needs an index.

### 10.4 GC

Allocation rate is proportional to the response sizes and the per-request objects; the 512 MiB default with G1 (the Java 21 default) is generous for a service with a few hundred requests per second and no cache. Treat any GC pause that approaches the 50 ms reserve as a budget problem: a pause inside the courier wait window can turn a healthy 120 ms call into a late answer. Measure with the GC log or JFR on the Mac (not run here).

## 11. THEORETICAL million-user arithmetic (NEVER executed; ILLUSTRATIVE; CAPACITY_MODEL "Case A" method)

Assumptions: 1,000,000 customers each with the tracking page open and a refresh every 60 s (ASSUMPTION), so lambda = N / Z = 1,000,000 / 60 = 16,667 reads per second; 10 percent also ask the ETA: 1,667 per second; reads W = 3 ms; ETA healthy W = 125 ms.

| Quantity | Calculation | Value |
|---|---|---|
| Read concurrency L | 16,667 x 0.003 | 50 |
| ETA concurrency, healthy | 1,667 x 0.125 | 208 (more than one 200-thread pool on its own) |
| ETA concurrency, degraded W = 2 s, bounded D = 1000 ms | 1,667 x 0.975 | 1,625 |
| ETA concurrency, degraded W = 2 s, unbounded | 1,667 x 2.0 | 3,334 (about 3.3 GiB of reserved stack at 1 MiB per thread, A24) |
| Bandwidth of reads | 16,667 x about 570 B | 9.5 MB/s = 76 Mbit/s |
| CPU | 18,334 x 0.5 ms = 9.2 cores; at 60 percent | 15.3, so 16 cores |
| ETA load on the courier at the bounded degraded case | 1,625 concurrent calls offered to a planner that serves 100 | 16 times its budget |

Interpretation: at this scale the first thing that saturates on a healthy day is not CPU or bandwidth but the ETA's thread demand on a platform-thread server; on a degraded day the courier saturates regardless of the thread model. Virtual threads and WebFlux make the thread count disappear and make the courier overload worse unless a bulkhead sheds the surplus (section 7). Three replicas divide the healthy ETA concurrency to about 69 each. A waiting-room style admission model and shedding priorities belong to Week 15.

## 12. SLOs and an error budget (ILLUSTRATIVE; method from CAPACITY_MODEL, "SLO and error-budget example")

### 12.1 SLIs and SLOs (30-day window)

| Journey | SLI | SLO |
|---|---|---|
| Tracking and history reads | fraction of requests answering a non-5xx result (a controlled 400 or 404 counts as correct) within 300 ms | 99.9 percent |
| Courier event POST | fraction answering a correct result (201, 200 replay, or a controlled 4xx) | 99.9 percent |
| ETA | fraction answering 200 within the caller's budget | 98 percent (looser: it depends on the courier) |

Composite availability of the ETA is at most the product of its parts: 0.999 (ParcelPath) x 0.995 (a courier planner at 99.5 percent, ASSUMPTION) = 0.994. An SLO of 99.9 percent for the ETA would be unachievable without caching or a fallback.

### 12.2 Error budget for tracking reads

Budget = 1 - 0.999 = 0.1 percent. 30 days = 43,200 minutes, so 43.2 minutes of complete unavailability. Request view at the stage-2 read rate of 322.2 per second average-peak (use the average for the window in practice; here the peak for simplicity): 322.2 x 2,592,000 s = 835,142,400 requests; the budget allows 835,142 failures.

### 12.3 Burn rate

Burn rate = observed error rate / budget rate. At burn rate 14.4 the budget is exhausted in 30 / 14.4 = 2.08 days; one hour consumes 14.4 / 720 = 2 percent of the month; the read error rate at 14.4x is 1.44 percent. A 504 storm from the ETA does not count against the read SLO as long as tracking and history stay isolated from the ETA threads (section 4.5): the isolation is what protects the budget.

### 12.4 Latency budget check

Reads: 3 ms service time against a 300 ms SLO leaves a factor of 100 of headroom for queueing, GC and the network. ETA: with a 1000 ms budget and a healthy courier at 120 ms the SLO leaves 880 ms; a courier p99 of 300 ms (ASSUMPTION) still fits.

## 13. Scaling stages

| Stage | Setup | Trigger to move on | What changes |
|---|---|---|---|
| 0 Laboratory | one JVM, 100 parcels, 383 events, in memory, courier simulator, loopback, closed generators | the story needs durable events or more than one instance | nothing to size |
| 1 Single instance, persistent | one runtime plus a database; thread pool 200; budget 1000 ms; ETA isolated by a semaphore | sustained peak above about half of the thread or CPU bound, or an availability target above one instance | persistence (ADR-002 reversal), pagination indexes, health checks |
| 2 Three replicas behind a proxy | 3 replicas, TLS at the proxy, per-replica courier cap 25 (section 7), rolling deploys with graceful shutdown | the courier budget or a replica's CPU becomes the limit; partners need regional latency | forwarded headers, connection draining, an explicit pool towards the courier |
| 3 Regional, cached reads | read replicas or a cache for tracking, event ingest through a log | read rate beyond what the data tier serves | caching, asynchronous event ingest (messaging, D-06) |
| 4 Multi-region | active-active or active-passive | regional availability targets | consistency decisions, out of scope here |

At every stage keep the order of the model: derive rates, then concurrency (Little), then budgets (threads, connections, the courier), then CPU, memory and bandwidth, then find the bottleneck, then experiment.

## 14. Queue growth and drain time (ILLUSTRATIVE; CAPACITY_MODEL, "Queue growth and drain time")

### 14.1 The accept queue and a stuck pool

When all T threads are busy the next requests wait. Backlog growth = (lambda_in - mu) x t, where mu is the pool's completion capacity.

| Quantity | Calculation | Value |
|---|---|---|
| Hung courier, unbounded, 200 threads | mu = 200 / 10 s | 20 ETA completions per second |
| ETA arrival | | 32.2 per second |
| Backlog growth of ETA requests | 32.2 - 20 | 12.2 per second |
| Other classes (reads, events) | each needs a thread for 3 to 4 ms | they queue behind the stuck ETAs: their wait is the backlog divided by the pool's cheap-request throughput |
| Time to fill `max-connections` (2,000) at the combined arrival 562.7 per second | the pool serves only the free threads: once the 200 threads are stuck, every new request waits; 2,000 / 562.7 | about 3.6 s |
| Then the OS accept backlog (`accept-count` 100, UNVERIFIED for Tomcat 11) | 100 / 562.7 | about 0.18 s, after which new connections are refused or time out |

A bounded budget changes the picture: the stuck ETA threads are released every 0.975 s, so the pool is never fully stuck at 32.2 per second (31.4 busy), and the backlog does not form. The queue is the incident; the budget is what keeps it from forming.

### 14.2 Draining after the courier recovers

After the courier recovers, a backlog drains at (mu - lambda_after). With the pool free again mu for the cheap classes is far above their rate; the ETA drains at 200 / 0.125 = 1,600 per second against 32.2 per second arriving, so a backlog of ETA requests of size B drains in B / (1,600 - 32.2) seconds: 2,000 queued requests drain in about 1.3 s. The visible tail after recovery is therefore the clients' own retries, not the server's queue (section 9).

## 15. Graceful degradation priorities (CAPACITY_MODEL, "Graceful degradation priorities")

Order of protection, highest first, for ParcelPath; shed from the bottom upward.

| Priority | Capability | Degraded behaviour allowed | Never sacrificed |
|---|---|---|---|
| 1 | Courier event ingest correctness | slower acceptance, a fast 503 | no lost accepted event, no duplicate (idempotent by `eventId`), no invalid transition accepted |
| 2 | Tracking and history reads | stale or slower within the SLO | correct status and ordered history; keyset pages never skip or duplicate |
| 3 | Partner contract | the same status and error codes | additive-only shape |
| 4 | Parcel list | may be rate limited first among the reads | none |
| 5 | ETA | the FIRST feature shed: a fast 504 or 503, or a cached estimate; never allowed to take threads from priorities 1 and 2 | none |

The code already isolates the ETA from the reads at the data level (tracking never calls the courier), but not at the thread level on `mvc-platform`; the missing piece is the bulkhead of section 7.

## 16. Why laptop numbers diverge, and how to record a run

### 16.1 Divergence (CAPACITY_MODEL, "Why laptop numbers diverge from production", applied)

| Divergence | Effect on Week 04 results |
|---|---|
| Load generator, tracking runtime, courier simulator and the JVMs of the lab tools share one CPU and one memory pool | A saturated generator under-reports; `slowload` with 60 platform threads competes with the server |
| Loopback has no round trip, no loss and effectively unlimited bandwidth | TLS handshake, connection set-up and payload size effects are understated; `connbench` differences are small and noisy |
| One passively cooled laptop | Thermal throttling drifts long runs; alternate arms (A B B A A B) |
| Closed and sequential generators | No queue growth at a fixed offered rate (coordinated omission) |
| The courier simulator has unlimited concurrency, no partial responses, no resets | A saturated or flaky dependency is not reproduced |
| Single instance, in memory | No replicas, no rolling deploys, no persistence effects |
| JIT warm-up and microbenchmark limits (17 section 8 item 9) | `serbench`, `connbench`, `grpcbench` are indicative after execution only |

What the lab DOES prove (CAPACITY_MODEL, "What local labs do prove"): invariants (60 of 60 requests are 200 in every runtime; the same bytes through both protocols), the SHAPE of saturation (waves), and the relative effect of one change under the same workload (bounded versus unbounded). Report ratios and shapes, never an absolute laptop number as a capacity statement.

### 16.2 Run header (blank)

| Field | Value |
|---|---|
| Week and scenario ID |  |
| Date |  |
| Hardware (model, RAM) and macOS version |  |
| JDK full version; Boot, grpc-java, protobuf versions resolved |  |
| `start.sh` `effective ...` lines |  |
| Workload model (closed `slowload`, sequential `connbench`) |  |
| Concurrency, requests, courier delay, deadline |  |
| Warm-up and measured duration |  |
| Repeats and order |  |
| Load generator CPU during the run |  |
| Status | NOT EXECUTED |

## 17. Blank measured-results templates and assumption register

### 17.1 What each Week 04 generator models

| Tool | Model | Can show | Cannot show |
|---|---|---|---|
| `slowload` | closed, `--concurrency` workers, no think time | thread waves, `maxInFlight`, 504 shape | offered rate under overload |
| `connbench` | sequential | connection and handshake cost | multiplexing |
| `grpcbench` | sequential | channel reuse versus rebuild | concurrent streams |
| `serbench` | one thread, encode only | payload bytes, encode cost | decode, framing, network |
| `abort` | closed, raw sockets | whether a disconnect propagates | load |

### 17.2 Results

| Run | Scenario or tool | Offered load (req/s) | Completed throughput (req/s) | p50 (ms) | p95 (ms) | p99 (ms) | Error rate | Timeout rate | 503 or 504 count | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| 1 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 2 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |
| 3 |  |  |  |  |  |  |  |  |  | NOT EXECUTED |

### 17.3 Saturation evidence

| Resource | Metric | Value | Status |
|---|---|---|---|
| Tomcat threads | busy, `threads.distinctHandlerThreads` (lab), thread dump | | NOT EXECUTED |
| In-flight requests | `requests.maxInFlight` (lab) | | NOT EXECUTED |
| Courier concurrency | simulator `maxInFlight`, `inFlight` | | NOT EXECUTED |
| Connections | `connections.distinctRemotePorts` (lab proxy) | | NOT EXECUTED |
| Application CPU | process CPU percent | | NOT EXECUTED |
| Memory and GC | heap used, GC pause p99 | | NOT EXECUTED |
| Courier outcomes | `courier.ok`, `timeouts`, `unavailable`, `cancelled` | | NOT EXECUTED |

### 17.4 CPU per request (CAPACITY_MODEL, "CPU and core estimates")

| Path | Measured CPU time per request | Source of measurement | Status |
|---|---|---|---|
| Tracking |  |  | NOT EXECUTED |
| History (20 events) |  |  | NOT EXECUTED |
| Event POST |  |  | NOT EXECUTED |
| ETA (healthy courier) |  |  | NOT EXECUTED |

### 17.5 Assumption register

| ID | Assumption | Value | Source (measured or chosen) | Sensitivity rank | Owner |
|---|---|---|---|---|---|
| A8 | read service time | 3 ms |  |  |  |
| A10 | healthy courier latency | 120 ms |  |  |  |
| A11 | degraded courier latency | 2,000 ms |  |  |  |
| A14 | maximum deadline | 5,000 ms |  |  |  |
| A19 | courier planner capacity | 150 concurrent |  |  |  |
| A26 | client retries | 2 |  |  |  |

## 18. Sensitivity analysis (one assumption at a time; base: stage 2 healthy and degraded)

| Assumption changed | From | To | Effect on the output | Rank |
|---|---|---|---|---|
| Courier latency W (A11) | 0.125 s | 2.0 s unbounded | ETA threads 4.0 to 64.4 (16 times) | 1 |
| Courier hang with no timeout | bounded 0.975 s | 10 s | ETA threads 31.4 to 322 (10 times); exceeds the pool | 1 |
| Maximum deadline (A14) | 1000 ms | 5000 ms | worst ETA threads 31.4 to 160.2 (5 times) | 2 |
| Client retries (A26) | 0 | 2 | attempt rate 32.2 to 96.6 (3 times) | 2 |
| ETA share of requests (A6) | 10 percent | 20 percent | ETA rate 32.2 to 64.4; threads double at every W | 3 |
| Replicas (A18) | 3 | 6 | per-replica ETA threads halve; per-replica courier cap falls from 25 to floor(100 / 7) = 14 | 3 |
| Pool size T | 200 | 20 | the bound T / W falls tenfold: at W = 0.5 s from 400 to 40 per second | 3 |
| Read service time (A8) | 3 ms | 30 ms | read threads 0.97 to 9.7: still small | 5 |
| Peak factor (A4) | 3 | 10 | every rate scales 3.3 times; threads stay small in the healthy case | 4 |

The order of the ranking is the lesson: the dependency's latency and the absence of a bound dominate everything else; the thread pool size is a consequence, not a lever, until the courier is bounded.

## 19. Before and after (blank)

| Change | Metric | Before | After | Regression observed |
|---|---|---|---|---|
| unbounded to bounded courier call (S04-05) | ETA time to answer, `courier.timeouts` |  |  |  |
| platform to virtual threads (S04-10) | `elapsed_ms`, `maxInFlight` |  |  |  |
| platform to reactive (S04-10) | `elapsed_ms`, thread names |  |  |  |

Report regressions as well as improvements and state the limitations of section 16.
