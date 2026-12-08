# 19 - Capacity planning (Week 05, PayPlay)

Status: GENERATED / NOT EXECUTED. Nothing here was measured. Every number in this document is ILLUSTRATIVE (a worked example built from stated assumptions), an ASSUMPTION (an input chosen by the author), PREDICTED (derived by arithmetic from constants in the code) or an ESTIMATE. None of it is a benchmark, a price or a service level that any system achieved. The shop, its traffic and its providers are fictional. Results tables are blank. Where a figure depends on Spring Boot 4, Tomcat 11, the JDK or the hardware it is marked UNVERIFIED. The purpose of the document is the method: how to turn the code's constants (an 800 ms provider budget, a 3000 ms duplicate wait, a `waitMs` of up to 5000 ms, in-memory unbounded stores) into capacity questions that a person can answer after measuring.

Related: [11-PERFORMANCE.md](11-PERFORMANCE.md) (load profiles and blank result tables), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [17-VERIFICATION.md](17-VERIFICATION.md) (known defects, section 8), and the foundation model [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. Applicability of the capacity model

[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) is the reusable model (heading "Little's Law", "Closed versus open workload models", "Queue growth and drain time", "Why laptop numbers diverge from production", "Blank measured-results templates"). PayPlay uses these parts:

| Model part | Used for in PayPlay |
|---|---|
| Little's Law (threads = rate times time in system) | request threads held by provider calls, `waitMs`, duplicate waits, refund lock queues |
| Closed versus open workload models | the lab `duplicates` command is a latch-released burst, not an arrival rate; it cannot show queue growth |
| Retry amplification | the reason a gateway retry layer is dangerous (ADR-013) |
| Queue growth and drain time | PENDING and UNKNOWN payments that accumulate when callbacks stop; reconciliation drain time |
| Why laptop numbers diverge from production | one JVM, loopback, in-process vendors, no database |
| Graceful degradation priorities | which endpoint gives way first (section 9) |

Week 05 does not run a load test. There is no PayPlay load tool: the lab tool `duplicates` checks correctness under a burst, and its `elapsed_ms` is REPORT ONLY. Section 12 gives blank templates for the day somebody measures.

## 2. Workload model (ILLUSTRATIVE shop, ASSUMPTIONS)

| ID | Quantity | Value | Label |
|---|---|---|---|
| W1 | Orders per day | 50,000 | ASSUMPTION |
| W2 | Average order rate | 50,000 / 86,400 = 0.58 per second | PREDICTED arithmetic |
| W3 | Peak order rate in a sale | 12 per second (about 20 times the average) | ASSUMPTION |
| W4 | Extreme peak (promotion spike) | 120 per second (10 times W3) | ASSUMPTION |
| W5 | Payment attempts per order | 1.3 (declines and abandoned attempts add 30 percent) | ASSUMPTION |
| W6 | Payment request rate | peak 12 x 1.3 = 15.6 per second; extreme peak 156 per second; average 0.58 x 1.3 = 0.75 per second | PREDICTED arithmetic |
| W7 | Method mix | CARD 60 percent, UPI 30 percent, WALLET 10 percent | ASSUMPTION |
| W8 | Share of requests that are client retries (same key) | 5 percent | ASSUMPTION |
| W9 | Provider latency for a synchronous call when healthy | 300 ms | ASSUMPTION (the lab's `slow` card is 300 ms) |
| W10 | UPI confirmation time | 1500 ms (the lab's `slow`) in the heavy case, 200 ms in the light case | ASSUMPTION (real approvals depend on a person: UNVERIFIED) |
| W11 | Webhooks | one per UPI payment plus 10 percent duplicate deliveries | ASSUMPTION |
| W12 | Refund rate | 3 percent of paid orders | ASSUMPTION |
| W13 | Default Tomcat request thread limit | 200 | ASSUMPTION (Spring Boot's default; `application.properties` does not set it; UNVERIFIED for Boot 4) |

Derived rates at the peak (W6 x W7): card 9.4 per second, UPI 4.7 per second, wallet 1.6 per second; webhooks about 4.7 x 1.1 = 5.2 per second; refunds 12 x 0.03 = 0.36 per second.

## 3. Service level objectives (ILLUSTRATIVE)

| SLO | Target | Why |
|---|---|---|
| Payment creation availability (non-5xx for valid requests) | 99.9 percent per month | a payment path that is down loses orders; 502 `provider_unavailable` on refunds and `provider_down` failures are provider-caused and reported separately |
| Payment creation latency (card, p99) | below 1500 ms | the provider budget is 800 ms, so the gateway's own share should be small |
| Percentage of payments that end in UNKNOWN | below 0.2 percent | a high UNKNOWN rate means the timeout budget is too tight or the provider is unhealthy |
| Time from UNKNOWN to resolved | p99 below 15 minutes | needs scheduled reconciliation (not built: 17 section 8 item 4) |
| Callback processing latency (p99) | below 500 ms | providers retry on slow answers |
| Duplicate charge rate | 0 | the one number that must never be non-zero; measured by the ledger comparison |
| Ledger mismatches per day | 0 after reconciliation | a mismatch is an investigation item, not noise |

These values are examples of the form of an objective; none was measured and none was agreed with a business.

## 4. Concurrency per mechanism (Little's Law)

threads in the system = arrival rate x time in system. The mechanisms that hold a request thread in PayPlay, read from the code:

| Mechanism | Time a thread is held | Source |
|---|---|---|
| Synchronous card or wallet payment | the provider call, at most the guard budget 800 ms (default), then UNKNOWN | `TimeoutGuardProvider` |
| Synchronous call with FAILOVER routing | NOT_PROCESSED returns at once, so failover adds almost nothing; an UNKNOWN never moves to the next provider, so the worst case is one budget | `PaymentService.charge` |
| UPI payment without wait | a few milliseconds: ACCEPTED_PENDING returns at once | `UpiNetAdapter` |
| UPI payment with `waitMs` = W | until the confirmation arrives or W ms pass | `PaymentService.awaitConfirmation` |
| A duplicate of a request in flight | until the original completes its claim (the charge call, at most about the guard budget), at most 3000 ms, then 503 `request_in_progress` | `IdempotencyRegistry.Claim.awaitResourceId` |
| A refund | the provider refund call (at most 800 ms) while holding the per-payment refund lock; a second refund of the same payment queues behind it (17 section 8 item 18) | `PaymentService.refund` |
| The reconcile endpoint | one provider status query per open payment plus one per settled payment (ledger check), each up to 800 ms, sequentially in the calling thread | `Reconciler.run` |
| A webhook | verification, parse, apply, listeners: microseconds to milliseconds | `WebhookProcessor` |
| A listener | added to every state change of the payment that triggers it (17 section 8 item 11) | `PaymentEventBus.publish` |

### 4.1 Worked example: thread occupancy at the peak (ILLUSTRATIVE, healthy providers)

| Flow | Rate (per second) | Time held | Threads busy (rate x time) |
|---|---|---|---|
| card | 9.4 | 0.3 s | 2.8 |
| wallet | 1.6 | 0.3 s | 0.5 |
| UPI with `waitMs=2000`, confirmation 1.5 s | 4.7 | 1.5 s | 7.1 |
| duplicates (5 percent of 15.6 = 0.8 per second) waiting about 0.3 s | 0.8 | 0.3 s | 0.2 |
| refunds | 0.36 | 0.3 s | 0.1 |
| total | | | about 10.7 |

Against the default of 200 threads that is about 5 percent utilisation (PREDICTED arithmetic, W13 is an ASSUMPTION). At the extreme peak (156 per second, ten times) the total is about 107 threads: 53 percent.

### 4.2 Worked example: a degraded provider and the guard

The guard caps every provider call at 800 ms. If every card call hits the cap (a brown-out), card threads are 94 x 0.8 = 75 at the extreme peak, not unbounded; the cost of the cap is that every such payment becomes UNKNOWN and blocks its order (409 `payment_in_progress` for the next attempt). Without a guard (the unbounded baseline of Week 04's style, not present here) the same brown-out would hold threads for the provider's full latency. The trade is deliberate: a bounded thread cost in exchange for an unknown outcome that reconciliation must resolve (ADR-012). Reconciliation load after the brown-out: the number of UNKNOWN payments times one status query, which can itself fail if the provider is still degraded (status query on a down vendor is UNKNOWN `provider_down`, so the payment stays UNKNOWN).

### 4.3 Worked example: `waitMs` as the capacity lever (ILLUSTRATIVE)

| Setting | UPI rate (per second) | Confirmation time | Threads held by waiting UPI requests |
|---|---|---|---|
| `waitMs=0` | 47 | n/a | about 0 |
| `waitMs=2000`, confirmation 1.5 s | 47 | 1.5 s | 47 x 1.5 = 70 |
| `waitMs=5000`, confirmation 5 s (a person is slow) | 47 | 5 s | 47 x 5 = 235, above 200: saturation |

At the extreme peak with long confirmations, `waitMs` alone can exhaust the request threads while the CPU is idle. The first capacity action is therefore to lower `waitMs` or return to `waitMs=0` for UPI and let the shop poll (CMP-05 in [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md)). Confidence MEDIUM: depends on W13 and on how Tomcat queues excess requests (accept queue and connection limits, UNVERIFIED).

### 4.4 Duplicate waits and the idempotency timeout

The default wait for a duplicate is 3000 ms (range 100 to 30000). Because the original completes its claim before it waits for a confirmation, the duplicate's wait is bounded by the original's charge call, about the guard budget of 800 ms (a failover adds a second call only for a NOT_PROCESSED answer, which returns at once). A duplicate that waits the full 3000 ms and receives 503 `request_in_progress` therefore indicates that the original is stuck for another reason (a very slow listener, a lock), which is a diagnosable signal (INC-05 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)). If `payplay.provider.timeout-ms` is raised to 10000 (the maximum), the idempotency wait must be raised with it, or duplicates of slow payments will fail with 503 while the original is still correct. Rule: idempotency wait is at least the provider budget times the number of candidates plus a margin (PREDICTED rule, not a measured one).

## 5. Pools, threads and limits

| Resource | Size | Notes |
|---|---|---|
| Tomcat request threads | 200 default (ASSUMPTION, UNVERIFIED for Boot 4) | the resource that `waitMs`, duplicate waits and the reconcile endpoint consume |
| Provider guard executor | virtual-thread-per-task, no bound | each guarded call takes a virtual thread for its duration; a cancelled call is interrupted; the number of concurrent calls is unlimited (17 section 8 item 8) |
| Async simulator scheduler | one thread | UPI confirmations and the in-process webhook calls run on it; a slow listener on `webhook.applied` or `payment.state_changed` delays every later confirmation (check C-06) |
| Legacy vendor-call pool | cached thread pool, unbounded, daemon threads | lab only |
| Per-order locks, per-payment refund locks | one monitor per order, one `ReentrantLock` per payment, created on demand and never removed until reset | memory grows with orders and payments |
| Heap | `--heap` default `512m` (`PAYPLAY_HEAP`) | all state is on the heap |

## 6. Memory budget (ILLUSTRATIVE; measure with a heap histogram on the Mac)

PayPlay holds everything in memory and removes nothing until a restart or a lab reset. The unbounded structures are:

| Structure | Grows with | Unit cost (ASSUMPTION) | Source |
|---|---|---|---|
| `PaymentStore` (payments, per-order lists, locks, refund references) | every payment | about 1 KB for the aggregate plus its events (3 or more `PaymentEvent` records) | `PaymentStore`, `Payment` |
| `IdempotencyRegistry` entries | every request with a new key, never removed after completion | about 0.3 KB (key string up to 64 characters, entry, future) | 17 section 8 item 7 |
| `AuditTrailListener` trails | every domain event, including `webhook.duplicate` and `webhook.ignored` | about 0.2 KB per event, three or more per payment | `AuditTrailListener` |
| `ReceiptListener` receipts | every successful payment | about 0.3 KB | `ReceiptListener` |
| `seenEventIds` per provider | every verified webhook | about 0.1 KB per id | 17 section 8 item 3 |
| `PaymentEventBus.byType` | number of event types (8) | constant | |

Per payment all-in (payment, events, audit copies, receipt, idempotency entry, refund bookkeeping) PREDICTED at roughly 2 to 2.5 KB (ASSUMPTION; a heap histogram on the Mac replaces it).

Time to fill a heap (ILLUSTRATIVE arithmetic). Take a 512 MB heap with 60 percent usable for retained data, about 300 MB (ASSUMPTION), and 2.3 KB per payment:

| Sustained payment rate | Bytes per second | Time to fill about 300 MB |
|---|---|---|
| 0.75 per second (daily average) | 1.7 KB/s | about 2 days |
| 15.6 per second (peak) | 36 KB/s | about 2.3 hours |
| 156 per second (extreme peak) | 360 KB/s | about 14 minutes |

The in-memory design is a laboratory property, not a capacity plan: any deployment needs a durable store, a retention rule for idempotency keys and event ids, and a bounded audit trail (17 section 8 items 1, 3 and 7; [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md)).

### 6.1 A subtle growth path: the audit trail under a callback storm

Each valid but duplicate webhook publishes a `webhook.duplicate` event (and an inapplicable one publishes `webhook.ignored`); the audit listener appends it to the payment's trail, a `CopyOnWriteArrayList`, whose `add` copies the whole array. A provider that replays one event id 100,000 times against one payment therefore causes about 100,000 appends of an average 50,000-element array (about 5 billion element copies, PREDICTED arithmetic), plus the growth of the trail itself (about 20 MB at 0.2 KB per event). The signature check protects against unauthenticated traffic, not against an authenticated retry storm (INC-02 in [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md)). No scenario exercises this; it is a prediction from reading `AuditTrailListener` and `WebhookProcessor`.

## 7. CPU and cryptography (ESTIMATE, UNVERIFIED)

Per request the gateway does: a strict JSON parse of a body of at most 4096 bytes, a SHA-256 of the fingerprint string, a few map operations, a handful of event publishes, and for webhooks an HMAC-SHA256 over a body of a few hundred bytes plus a constant-time comparison. Each of these is in the microsecond range on a modern core (ESTIMATE); the provider call and the thread waiting dominate by three orders of magnitude. The CPU is therefore expected to be nearly idle while threads are exhausted by waiting, which is why CPU is a poor autoscaling signal for this service (in-flight requests are better) and why a thread dump, not a CPU profile, is the first diagnostic for a slow gateway.

## 8. Reconciliation cost

`Reconciler.run` makes one status query for each PENDING or UNKNOWN payment that is old enough (`payplay.reconcile.min-age-ms`, default 0), then, to build `ledgerMismatches`, makes one more status query for every payment that has a provider and a settled state. Everything runs sequentially in the calling thread, each query bounded by the guard budget (800 ms). So the duration of one run is bounded by (open payments + settled payments) x 800 ms in the worst case, and by (open + settled) x the provider's normal status latency in the usual case.

| Payments held | Provider status latency | Duration of one run (PREDICTED arithmetic) |
|---|---|---|
| 1,000 | 10 ms | about 10 s |
| 1,000 | 800 ms (every query hits the guard) | about 800 s |
| 100,000 | 10 ms | about 1,000 s (about 17 minutes) |

Consequences (the first two are observations from reading the code, not items of 17 section 8): the endpoint's duration grows with the total number of payments, not with the number of open ones; a production reconciliation must separate "resolve open payments" (frequent, small) from "ledger comparison" (periodic, batched, against the provider's settlement report); and a degraded vendor makes the ledger part report false mismatches (17 section 8 item 16). The admin endpoint also holds a request thread for the whole run.

## 9. Graceful degradation priorities

Order of protection when capacity is short (the model's heading "Graceful degradation priorities" in [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) gives the general method):

1. Webhooks (they resolve open payments and cost little).
2. Payment creation with idempotent replays (revenue).
3. Payment reads (`GET /api/v1/payments/{id}`, events).
4. Refunds.
5. `waitMs` greater than 0 (a convenience: shed first by lowering the maximum or forcing 0).
6. The reconcile endpoint and the lab endpoints (operator tools).

What to shed first, concretely: cap `waitMs`, then reduce the provider budget only with care (a shorter budget creates more UNKNOWN payments), never reduce the idempotency wait below the provider budget.

## 10. Scaling stages (ILLUSTRATIVE; each stage names the first thing that breaks)

| Stage | Description | Throughput the design can plausibly hold (ESTIMATE) | First thing that breaks | What changes next |
|---|---|---|---|---|
| 0. Laboratory | one JVM, in-memory state, simulated providers | tens of payments per second on a laptop, limited by the heap and the lab's single scheduler thread | heap fill (section 6), `waitMs` thread occupancy | add a durable store |
| 1. One instance with a durable store | relational store for payments, events, refunds, idempotency keys and event ids | limited by provider latency and Tomcat threads, not by the store, at the illustrative peak (section 4.1) | idempotency key retention, audit growth, restart recovery of in-flight payments (UNKNOWN is now a real state) | outbox for events, scheduled reconciliation |
| 2. Two or more instances | shared store, constraints for the order guard and idempotency, load balancer | roughly linear in instances while the store keeps up | any remaining in-memory guard (order lock, refund lock, event-id set, listener counters) | move every guard into the store |
| 3. Broker and consumers | outbox relay, topics, idempotent consumers for receipts, notifications, ledger export | the broker's limits (UNVERIFIED), the slowest consumer's lag | consumer lag, poison events | dead-letter handling, consumer scaling |
| 4. Provider scale | several real providers, routing by cost and health, breakers and bulkheads | limited by each provider's rate limits | one provider saturating the shared pool (17 section 8 item 8) | bulkhead per provider, breaker, load-based routing |
| 5. Regions | active-passive or active-active gateways | beyond Week 05 | idempotency across regions, data residency | out of scope here |

The decisive observation: nothing in stages 0 to 2 is limited by CPU; the limits are waiting (threads), memory (retention) and shared state (correctness across instances). A capacity plan that only looks at requests per second misses all three.

## 11. Estimated cost model (structure and ILLUSTRATIVE units, no prices)

| Line | Unit | Driver | Quantity (ILLUSTRATIVE, at W3) | How to turn it into money |
|---|---|---|---|---|
| Payment service instances | instance-hours | in-flight requests divided by threads per instance, with a minimum of two for availability | 2 instances (10.7 busy threads is far below one instance; the second is for availability) | the provider's price per instance-hour (look up, do not guess) |
| Relational store | storage GB-months and provisioned capacity | payments per month (50,000 x 30 x 1.3 = about 1.95 million) times 2.5 KB plus indexes | about 5 GB of rows per month before indexes and retention (PREDICTED arithmetic) | storage and capacity price lists |
| Idempotency and event-id retention | rows or keys retained | requests per month times retention days | 1.95 million keys per month, retention policy decides | TTL or purge job cost |
| Broker | messages per month | events per payment times consumers | about 4 events per payment times 1.95 million = about 7.8 million events, times consumers | the broker's price per million messages (look up) |
| Gateway and load balancer | requests per month and bytes | payment requests plus reads plus webhooks plus polls | payments 1.95 million, webhooks about 0.64 million (30 percent UPI times 1.1), client polling the largest unknown | pricing per request and per byte (look up) |
| Provider fees | per payment | the provider's fee policy times volume | the lab's fictional rules: CardCo 200 basis points, Walletly 100, ZenPay flat 1000 minor units, UpiNet 0 | the contract with each real provider; failover and `LOWEST_FEE` change the mix |
| Observability | log, metric and trace volume | lines per payment, audit retention | measure before estimating | the platform's price per GB |
| Reconciliation | worker run time and provider API calls | open plus settled payments per run (section 8) | measure | compute plus provider call charges, if any |

Rules for filling this table honestly: replace every quantity with a measured one once available; never copy a price from this document (there is none); record the date of each price you look up; include the cost of being wrong: one duplicate charge costs the refund, the support time and the shopper's trust, which no line above captures.

## 12. Blank templates for the day someone measures

### 12.1 Run header

| Field | Value |
|---|---|
| Date |  |
| Machine, macOS, JDK |  |
| Spring Boot version resolved |  |
| `start.sh` effective settings (engine, routing, providers, timeout, heap) |  |
| Workload description (open or closed model, tool, rate or concurrency) |  |
| Status | NOT EXECUTED |

### 12.2 Results

| Measure | Value | Unit | Notes |
|---|---|---|---|
| Peak request threads busy (thread dump or metrics) |  | threads |  |
| `requests.maxInFlight` from `GET /lab/stats` |  | requests |  |
| p50, p95, p99 payment latency, card |  | ms |  |
| p50, p95, p99 payment latency, UPI with `waitMs=0` |  | ms |  |
| p50, p95, p99 payment latency, UPI with `waitMs=2000` |  | ms |  |
| Heap after N payments (histogram) |  | MB |  |
| Bytes retained per payment |  | bytes |  |
| Duration of one reconcile run at N payments |  | s |  |
| UNKNOWN share |  | percent |  |

### 12.3 Saturation evidence

| Evidence | Observed | Notes |
|---|---|---|
| threads parked in `Payment.awaitSettled` |  |  |
| threads parked in the guard's `Future.get` |  |  |
| requests answered 503 `request_in_progress` |  |  |
| GC time share |  |  |

### 12.4 Before and after (for a tuning experiment)

| Experiment | Setting before | Setting after | Effect on threads busy | Effect on UNKNOWN share | Notes |
|---|---|---|---|---|---|
| lower `waitMs` |  |  |  |  |  |
| raise provider budget |  |  |  |  |  |
| enable FAILOVER |  |  |  |  |  |

## 13. Assumption register

| ID | Assumption | Where used | How to replace it |
|---|---|---|---|
| A-01 | Spring Boot's default of 200 request threads applies | sections 4, 5 | read `server.tomcat.threads.max` from the effective configuration; verify on the Mac |
| A-02 | provider latency 300 ms healthy | section 4.1 | measure against the real provider sandbox, then production |
| A-03 | UPI confirmation 1500 ms | sections 4.1, 4.3 | measure real approval times |
| A-04 | 2.3 KB retained per payment | section 6 | heap histogram after a controlled run |
| A-05 | 60 percent of the heap usable for retained data | section 6 | GC logs under load |
| A-06 | peak 12 orders per second, spike 120 | section 2 | business forecast and past sale data |
| A-07 | 1.3 attempts per order | section 2 | payment data |
| A-08 | status query latency 10 ms healthy | section 8 | provider documentation and measurement |
| A-09 | microsecond cost of HMAC, SHA-256 and JSON parse | section 7 | a microbenchmark if it ever matters (it should not) |

Nothing in this document is a measurement. If a number here is quoted, quote its label.
