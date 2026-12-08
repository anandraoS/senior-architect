# 11 - Performance

Status: GENERATED / NOT EXECUTED. Nothing in this document was measured: no application was built, started or timed, no test was run, no request was sent. Every number is labelled PREDICTED (a direction or an order of magnitude derived from reading the code), ILLUSTRATIVE (arithmetic with invented inputs, to teach a formula), ESTIMATE, ASSUMPTION or UNVERIFIED. Every result table is BLANK on purpose: fill it only from a run on your own Mac, together with the machine notes of section 14. Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, build-helper-maven-plugin or the behaviour of Spring Boot 4.0.0, Spring 7, Tomcat 11 and Jackson 3 are marked "verify on the Mac". No sentence here claims that the modular design is faster, slower, simpler or better than the tightly coupled baseline, and none claims a throughput or latency difference between the two: the only claims are about what the laboratory can and cannot show, which direction the reasoning predicts for THIS code (the remote fulfilment mode adds a network call), and which result would contradict the prediction.

Related: [01-REQUIREMENTS.md](01-REQUIREMENTS.md), [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [04-CONCEPTS.md](04-CONCEPTS.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md) (S07-03, S07-06, S07-07, S07-10, S07-12), [10-TESTING.md](10-TESTING.md), [12-SECURITY.md](12-SECURITY.md), [17-VERIFICATION.md](17-VERIFICATION.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md), [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md), [../../00-foundation/ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md), [adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-014-coupling-tool-metrics-and-their-limits.md](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md). Known defects are cited only as "17 section 8 item N".

## 1. Purpose and what is deliberately not claimed

Week 07 builds the SAME small online shop twice behind ONE HTTP contract: a MODULAR MONOLITH (five modules with enforced boundaries, `apps/modular`, port 20701) and a deliberately TIGHTLY COUPLED BASELINE (`apps/baseline`, port 20702), and it can EXTRACT the fulfilment module into a separate process (`apps/fulfilment-service`, port 20703) behind `FulfilmentPort`. The lesson is structural: boundaries decide how cheaply a team can change, test and extract. It is NOT a throughput comparison, and this document exists to say why, to name the costs that the modular structure really has (a bus-wide lock, one inventory lock, event delivery, a network call in remote mode), and to give you a way to find out for yourself without fooling yourself.

What the experiments of this document can show:

- how long one order takes on one machine for the modular app in-process, the baseline and the modular app in remote mode, as a sample of your own runs (section 9, P-02);
- what a burst of parallel orders does to the order of completion and to correctness, which is what the locks of section 5 predict (P-03; correctness is asserted by S07-03);
- how the remote mode behaves under a SLOW downstream when several orders arrive together: a queue behind the bus-wide lock (P-04), which scenario S07-10 deliberately does NOT show because it places one order at a time;
- the cost of the read endpoints that return whole lists (P-05) and of an unbounded history (P-06);
- start-up time, resident memory and class count (P-01), and the static proxies of the Coupling tool (P-07);
- the feedback-loop cost of a plain test against a Spring-context test and of the architecture tests (P-08), which is where the two structures differ most in daily life;
- whether the measured direction matches the prediction written BEFORE the run.

What they cannot show, and what this document refuses to claim:

- production capacity: one Mac, one JDK, and the load generator, up to three JVMs and the shell share one CPU and one memory (see [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md), especially the section on why laptop numbers diverge from production, and [../../00-foundation/LOCAL_ENVIRONMENT.md](../../00-foundation/LOCAL_ENVIRONMENT.md));
- that the modular app is "faster" or "slower" than the baseline: both use the same web stack, the same strict JSON reading (each with its own copy of the helper), the same error mapping rules, the same fixture and the same in-memory data model; a difference would come from configuration, warm-up, noise or one of the small code differences of section 4, not from the style;
- any percentile of a few dozen samples: the lab prints no histogram, and `curl -w` prints one number per request;
- anything about Spring Boot 4.0.0, Tomcat 11, Jackson 3 or the JDK `HttpClient` behaviour that was not run (checks C-01 to C-20 of [17-VERIFICATION.md](17-VERIFICATION.md); the ones that matter here are C-04, C-05, C-07, C-12, C-13 and C-19);
- anything about a database: there is none (ADR-015). A real shop's first bottleneck is almost always its database, and this lab cannot show it;
- anything about the volume a real shop sees: the fixture stock is P1 5 and P2 1 and there is no endpoint that changes it, so the write path cannot be driven continuously (section 3, A-03).

Tests ([10-TESTING.md](10-TESTING.md)) never assert throughput or latency. The only timing-flavoured assertions are bounds that prove a mechanism, not a speed: S07-10 asserts that a SLOW downstream makes ONE order return after at least 1500 ms (the delay was real) and within 9999 ms (the timeout bound holds), and `aSlowServerBeyondTheReadTimeoutIsGivenUpOnWithinABound` of `HttpFulfilmentPortAdapterTest` asserts the same bound against a fake server. The concurrency assertions (S07-03: ten parallel orders for the single P2 unit give exactly one 201 and nine 422 `insufficient_stock`) assert outcomes, never speed. This document is the only place where numbers are meant to be read, and only after they exist.

## 2. What is and is not measured

| Quantity | Measured by the lab? | Where | Note |
|---|---|---|---|
| Correctness under parallel load: ten parallel orders for the last P2 unit, eight parallel orders against a P1 stock of 5, `/lab/consistency` stays true | yes (pass or fail, 54 assertions over both apps) | scenario S07-03 (`bash scripts/run-scenario.sh S07-03`) | asserts outcomes, prints no timing |
| Bounded remote failure: FAIL mode and SLOW mode leave ONE order `INVOICED` within a bound | yes (pass or fail, 37 assertions) | scenario S07-10 (modular in remote mode plus the fulfilment service) | the only elapsed-time assertion of the week: at least 1500 ms and at most 9999 ms for one order |
| Wall time of one request | by you | `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' ...` (verify on the Mac: `time_total` includes connection set-up on a fresh connection) | the applications keep no latency recorder; `management.endpoints.web.exposure.include=health` exposes no metrics endpoint |
| Wall time of a burst | by you | the shell `time` builtin around `xargs -P` (section 9, P-03) | closed burst of a fixed size, not a rate |
| Start-up time | by you | the Spring line `Started OrderTownApplication in N seconds` in `.run/modular.log` after `start.sh`, and the wait of `start.sh` itself (at most 60 s until `/actuator/health` is UP) | log wording UNVERIFIED for Boot 4 (verify on the Mac) |
| Resident memory | by you | `ps -o rss= -p "$(cat .run/modular.pid)"` (kilobytes on macOS; verify on the Mac) | the pid file is written by `start.sh`; heap is `-Xmx256m` unless `--heap` or `OT_HEAP` says otherwise |
| Class and line counts of the two code bases | yes (static text scan) | `bash scripts/compare.sh` keys `classes`, `main_files`, `main_lines`, `test_files`, `test_methods`, `tests_plain`, `tests_with_spring` | indicative: counts imports and word matches after stripping comments and strings (17 section 8 item 14); not a performance measurement |
| Test counts and test run time | counts: yes; time: by you | `bash scripts/test.sh all` prints `tests_run`, `failures`, `errors`, `skipped` per app; the time is the shell `time` of that command | no test is skipped for lack of a database: there is none |
| Throughput, p50, p95, p99 | NO | no load generator with a percentile report ships in this week | any rate you compute from section 9 is a closed burst, not capacity |
| CPU profile, allocation profile, GC pauses | NO (by you, with care) | none shipped | a JFR file or heap dump of a lab JVM holds its environment and the whole in-memory shop: do not share it (no secret exists this week, but the habit is the point) |
| Behaviour over hours, memory growth | NO | | orders, invoices, shipments and the processed-event sets are never evicted; only the event log is capped at 1000 (17 section 8 items 2 and 3) |
| Cost of one method call, one event delivery, one lock acquisition | NO | no JMH | section 5 gives ESTIMATE values by reading the code |

What the lab can therefore answer: "does the structure change what the application computes, and what does it cost to learn, change, test and extract". What it cannot answer: "how many orders per second can it take".

## 3. Workload assumptions

| ID | Assumption | Value | Where it comes from |
|---|---|---|---|
| A-01 | Data set | products P1 "Notebook" price 25000 stock 5, P2 "Desk Lamp" price 120000 stock 1; customer `C-100`; currency INR; money is `long` minor units | `shared.Fixture` of the modular app, the same constants in the baseline, `POST /lab/reset` |
| A-02 | Standard order | `POST /api/v1/orders` with 2 x P1: order total 50000, tax 9000, invoice `INV-000001` total 59000, shipment `SHP-000001`, final state `SHIPPED`; on a fresh reset the modular app publishes 3 events (`EVT-000001` OrderConfirmed, `EVT-000002` InvoiceIssued, `EVT-000003` OrderShipped), each delivered to 4 subscribers, so 12 deliveries per order | brief section 3; `OrderService.place`; `InProcessEventBus` |
| A-03 | The write path is stock-limited | the only stock is P1 5 and P2 1; a shipped order commits its reservation (`onHand` falls for good), so the fixture accepts at most 5 one-unit orders of P1 and 1 of P2 per reset; there is no endpoint that sets the stock; a rejected order (422 `insufficient_stock`) costs one id and reserves nothing | `InMemoryInventory`, `InventorySubscriber`; the experiments therefore reset between small batches (section 9) |
| A-04 | Read paths are unbounded | `GET /api/v1/orders`, `/invoices`, `/shipments`, `/lab/events` (last 1000 only) return every stored object; there is no pagination | `OrderController.list`, `LabController.events` |
| A-05 | Request threads | the Spring Boot default embedded Tomcat pool: ASSUMED 200 platform threads; none of the `application.properties` files sets a `server.tomcat.*` or virtual-thread property (UNVERIFIED for Boot 4 and Tomcat 11: verify on the Mac) | the three `application.properties` |
| A-06 | Heap | `-Xmx256m` unless `--heap` or `OT_HEAP` (the only key of `env.example`) says otherwise | `scripts/start.sh`, `env.example` |
| A-07 | Host | one Apple-silicon Mac (assumed M1 class, 16 GB), power connected, nothing else heavy running | ASSUMPTION; record the real one in section 14 |
| A-08 | Network | none for the monolith alone; remote mode adds one loopback HTTP hop per shipment (127.0.0.1 only, no TLS, no proxy: the client is built with `NO_PROXY`) | `HttpFulfilmentPort`, `StartupChecks` |
| A-09 | Remote client | connect timeout 500 ms, request timeout 2000 ms, HTTP/1.1, no redirects, no retry, no circuit breaker; response body cap 64 KiB | `HttpFulfilmentPort` (17 section 8 items 10 and 22) |
| A-10 | Service SLOW delay | `fulfilment.lab.slow-ms` default 4000, range 100 to 30000; the delay is a `Thread.sleep` on the request thread of the service | `ShipmentController.applyLabMode`, `StartupChecks` of the service |

The application code does no CPU-heavy work: an order is a handful of comparisons, a few map operations, one strict JSON parse of a body under 1 KiB, a few small record copies, twelve event deliveries and one JSON write. Any time you see is almost entirely HTTP parsing, JSON, the framework's request handling and, in remote mode, the second HTTP hop.

## 4. Why the structure is not a throughput lever here

The modular app and the baseline are two ways to arrange the same code and the same behaviour, not two algorithms. What is identical, read from the code, and therefore cannot explain a speed difference:

| Shared element | Evidence |
|---|---|
| the web stack: Spring MVC on embedded Tomcat, the body read by hand (at most 16 KiB, one extra byte read to detect an excess), media type checked by hand, parsed by one strict Jackson 3 mapper into a `JsonNode`, the reply written as a pre-built JSON `String` | `OrderController`, `OrderRequestParser.readBody`, `shared.web.ApiJson` (modular); `JsonSupport` with `MAX_BODY_BYTES = 16 * 1024` (baseline) |
| the validation order and the pure rules: lines, quantity, product, stock; tax `(subtotal*18+50)/100` | `OrderService.validateLines` (both apps), `InvoiceService.taxOf` |
| the data model: `long` minor units, in-memory maps guarded by monitors, no database | `InMemoryInventory`, `InMemoryOrderStore`, `InMemoryInvoiceStore` (modular), the five `*Repository` classes (baseline) |
| the JVM, the heap default, the logging level, the port rule | `scripts/start.sh`, the `application.properties` files |
| the error mapping to the three-field body and the generic 500 | `platform.web.ApiExceptionHandler`, `config.ApiExceptionHandler` |

A throughput claim about a structure needs a mechanism: something the structure changes that sits on the critical path. The critical path of one order is: Tomcat accepts and parses (a tenth to a few tenths of a millisecond, ESTIMATE), the body is read and parsed (tens to a couple of hundred microseconds, ESTIMATE), the rules and the reservation (microseconds), the delivery chain (section 5.3), the reply is written (tens of microseconds). The structure rearranges the CALLS in the middle: the baseline makes direct method calls down one chain, the modular app publishes events through an in-process queue and lets four subscribers look at each. Each hop is nanoseconds to a few microseconds; the noise of a laptop (section 11) is orders of magnitude larger.

PREDICTED (reasoning, not a measurement): for the same fixture and the same sequential client, the per-order times of the modular app (in-process) and of the baseline lie within the run-to-run noise of one another; the remote fulfilment mode is the only configuration in this week with a predicted visible step, because it adds a network call (section 5.7). The order of magnitude of the whole request is set by the HTTP stack, not by the arrangement of the code behind it. Would be wrong when: one app is consistently slower or faster than the other by more than about a factor of two after warm-up with the same heap. That would NOT be evidence for a structure; it would be a reason to look for a configuration or code difference (a debug log line, a different JSON setting, a lock held across more work than section 5 says). A difference smaller than the spread of your own repeated runs is noise.

Small real differences, read from the code, none of them a verdict on either structure:

| Difference | Where | Direction of the effect (PREDICTED, tiny) |
|---|---|---|
| the modular app takes ONE bus-wide lock for the whole delivery chain of an order (3 events, 12 deliveries); the baseline takes one monitor per repository operation and a monitor per order object for a state change, and holds no lock across the chain | `InProcessEventBus.publish` (a `ReentrantLock` held while the queue drains); baseline `OrderService.place`, `*Repository` methods | at lab loads the hold time (microseconds) is far below the request handling time, so no visible effect is predicted; the lock matters when its hold time grows (remote mode, section 5.7) |
| the modular app records every delivery in an `EventLog` (synchronized, capped at 1000 events) and counts ignored deliveries; the baseline has no log | `EventLog.append`, `EventLog.record` | a few map operations per delivery: microseconds per order |
| the modular `place` builds the aggregate and then reserves, so no failure after the reservation can leave stock held; the baseline reserves and stores in separate steps and has no compensation | `OrderService.place` (comments) | none on the success path |
| the modular app re-reads the order after delivery to return the state reached; the baseline returns the object it mutated | `store.find(orderId)` at the end of `place` | one map lookup |
| lab endpoints: `/lab/consistency` and `/lab/reset` take the bus lock in the modular app (`callExclusively`); the baseline has no bus | `LabController.reset`, `consistency` | a consistency report waits behind an order in flight; not a business path |
| order id burn: a rejected order burns an id in the modular app, not in the baseline | 17 section 8 items 16 and 19 | none on speed |

## 5. The real costs of the modular structure

Structure has costs. They are small per request and larger per developer-day, and at this scale none of them is a throughput lever. Each subsection says what the cost is, reads it from the code, gives an ESTIMATE, and says when the estimate is wrong.

### 5.1 Where the locks are, read from the code

```mermaid
flowchart TD
  A["HTTP request thread (Tomcat, ASSUMED pool of 200)"] --> B["Parse and shape-check the body: no lock"]
  B --> C["OrderService.place: validate lines, price via CatalogApi: no shared lock (immutable fixture)"]
  C --> D["InventoryApi.reserve: INVENTORY LOCK, held for one check-then-apply, microseconds"]
  D --> E["InMemoryOrderStore.add: ORDER STORE LOCK, microseconds"]
  E --> F["EventPublisher.publish: BUS-WIDE LOCK taken here"]
  F --> G["drain: OrderConfirmed to 4 subscribers, then InvoiceIssued, then OrderShipped (12 deliveries)"]
  G --> H["handlers take their own store monitors briefly: invoice store, shipment store, inventory commit, order store"]
  G --> I["fulfilment subscriber calls FulfilmentPort.ship: in-process ledger call, OR a SIMULATED remote HTTP call inside the lock"]
  G --> J["BUS-WIDE LOCK released"]
  J --> K["store.find: ORDER STORE LOCK briefly, then write the reply"]
```

Facts read from `InProcessEventBus`, `InMemoryInventory`, `InMemoryOrderStore`, `OrderService` and the subscribers:

- ONE `ReentrantLock` guards `publish`, `redeliver`, `redeliverFailed`, `reset` and `callExclusively`. The outermost `publish` takes it and drains the queue on the calling thread; a handler that publishes (billing publishes `InvoiceIssued`, fulfilment publishes `OrderShipped`) re-enters the same lock and only enqueues, so one order costs ONE lock hold that covers all three events and all twelve deliveries (the cancel of an order is one event, four deliveries). Two orders therefore never interleave deliveries (ADR-006), and every order is serialised through this section (17 section 8 item 17).
- The work BEFORE the publish (body parsing, rule checks, pricing, the reservation, the storing of the order) and the final `store.find` are outside the bus lock: several requests can be in that part at once. They meet only at the short monitors of the inventory and the order store.
- `InMemoryInventory` has ONE monitor for every read and every write. `reserve` checks every line against the stock (also counting a product that appears twice) and only then applies all lines, so it is atomic and all-or-nothing; the hold time is a few map operations (ADR-009). `commit` and `release` take the same monitor from inside the subscriber.
- Lock nesting, as read: the bus lock is taken first; inside it a subscriber's own monitor (`InventorySubscriber`, `OrderSubscriber`, `InvoiceService`) and then a store monitor. No store monitor is held while calling `publish` (`OrderService.cancel` calls `moveTo`, which returns before `publish`; `place` calls `reserve` and `add`, which return before `publish`), and no code path takes the bus lock while holding a store monitor. So the nesting is always bus lock, then subscriber monitor, then store monitor, and an inversion (a deadlock) is not found by reading. Whether that reading is complete is exactly what S07-03 and `ModularBehaviourTest` exercise; nothing was run (17 section 8 item 17).
- The window between `reserve` and `store.add` is outside every lock that `/lab/consistency` takes, so a report taken during a concurrent order can show a transient mismatch (17 section 8 item 20).

### 5.2 The bus-wide lock: Little's law ceiling

Little's law (L = lambda x W) with one server (the lock): the ceiling for orders per second is 1 / W, where W is the hold time of the lock per order. All W values below are ASSUMPTIONS or ESTIMATES, chosen to make the proportions visible.

| Case (ILLUSTRATIVE) | W (bus lock hold per order) | Ceiling from the lock alone (1 / W) | Reading |
|---|---|---|---|
| in-process, delivery only | ASSUMED 50 to 200 microseconds (12 deliveries, each a failure-switch read, a handler and an `EventLog.record`, plus a few small records) | about 5000 to 20000 orders per second | far above what one JVM serves over HTTP on a laptop (a request needs a connection, a parse and a reply: ESTIMATE of a few thousand per second at most); the lock is not the first limit |
| remote, healthy service | the in-process part plus one loopback HTTP round trip, ASSUMED 2 to 10 ms (JSON write, send, service parse and store, JSON read) | about 100 to 500 orders per second | the lock now sets the ceiling, because the network call is inside it |
| remote, FAIL mode (503) | ASSUMED 1 to 5 ms (an immediate answer with a status that becomes `FulfilmentUnavailableException`) | about 200 to 1000 per second | failures are fast; the delivery is recorded `FAILED` and the order stays `INVOICED` |
| remote, SLOW mode, default timeouts | up to the request timeout of 2000 ms (the service answers after 4000 ms; the client gives up at 2000 ms) | about 0.5 order per second | every order that reaches fulfilment holds the lock for the full timeout; see section 5.7 |

PREDICTED: in-process, the bus lock does not limit the lab on the Mac (the ceiling is far above the HTTP path); in remote mode it is the first limit. Would be wrong when: a parallel burst on the in-process app completes in about N times the sequential time of one order (the lock hold is then larger than assumed: look for a handler that does more than the code says, or a slow log line inside a delivery), or when the remote healthy case shows a ceiling far below the ESTIMATE (a slow loopback connection set-up on each call: connection reuse of the JDK client is UNVERIFIED, verify on the Mac).

What the lock buys in return: a deterministic order of events, a log that equals the order of publication, and handlers that need no ordering logic of their own. A real system would pay for that determinism with a queue per consumer or a partition per order (Week 08 and Week 09 treat the real versions); here one lock is the simplest correct design for a lab and the wrong design for load.

### 5.3 What one order costs inside the lock (ILLUSTRATIVE budget)

A budget, not a measurement; every term is an ASSUMPTION or ESTIMATE.

| Step of one standard order (modular, in-process) | ILLUSTRATIVE cost | Inside the bus lock? |
|---|---|---|
| Tomcat accepts and parses, finds the controller | 0.1 to 0.3 ms | no |
| body read (one `readNBytes`), strict UTF-8 decode, strict JSON tree, shape check | 0.05 to 0.2 ms | no |
| `validateLines`, `priceLines` (catalog lookups), `Order.confirmed`, `reserve`, `store.add` | a few to tens of microseconds | no |
| `publish(OrderConfirmed)`: envelope, `EventLog.append`, enqueue | microseconds | yes |
| 4 deliveries of `OrderConfirmed` (billing issues `INV-000001` and publishes `InvoiceIssued`; fulfilment remembers the lines; inventory and ordering ignore the type) | tens of microseconds | yes |
| 4 deliveries of `InvoiceIssued` (fulfilment ships through the port and publishes `OrderShipped`; ordering moves to `INVOICED`) | tens of microseconds in-process | yes |
| 4 deliveries of `OrderShipped` (inventory commits the reservation; ordering moves to `SHIPPED`) | tens of microseconds | yes |
| re-read the order, write the reply | 0.05 ms | no |
| TOTAL (ILLUSTRATIVE) | about 0.4 to 1 ms, of which the locked part is well under a tenth | |

Reading: the event machinery (envelopes, a bounded log, twelve deliveries, a few synchronized sections) is microseconds in a total of a fraction of a millisecond to a millisecond; it is below the variance of one measurement. It is a COGNITIVE and a design cost (more concepts to learn: an envelope, a subscriber, idempotent consumers) long before it is a CPU cost. The measurable cost is paid in the failure modes: a failed delivery is recorded and healed by redelivery, not rolled back (17 section 8 items 3 and 4).

### 5.4 The inventory lock and the hot SKU

`InMemoryInventory` serialises every stock read and write through one monitor, whatever the product. In the fixture there are two products and only one unit of P2, so everything contends on the same lock anyway, and the interesting limit is the stock itself: the ten parallel orders of S07-03 for the single P2 unit give exactly one winner because `reserve` is check-then-apply under one lock (ADR-009), not because the lock is fast. PREDICTED: the hold time is a few map operations (below 10 microseconds, ESTIMATE), so even a hot SKU does not make this lock the first limit at lab loads. A real shop shards by product and uses a database row lock or an atomic decrement; one hot row (a flash sale on one SKU) serialises all buyers of that SKU at the database, whatever the module structure. Would be wrong when: the burst P-03 shows the 422 answers of a sold-out product taking as long as the 201 answers (a rejected order should return before the bus lock; if it does not, the rejection path holds a lock longer than section 5.1 says).

### 5.5 Serialisation of requests: what is and is not serialised

| Path | Locks it takes (read from the code) | Serialised with |
|---|---|---|
| `GET /api/v1/products`, `/products/{id}` | none that is shared (immutable fixture in `InMemoryCatalog`) | nothing |
| `GET /api/v1/stock`, `/stock/{productId}` | the inventory monitor, briefly | reserve, commit, release |
| `GET /api/v1/orders`, `/orders/{id}` | the order store monitor; `list` copies every order to a view while holding it | order writes and other order reads |
| `POST /api/v1/orders` | inventory monitor, then order store monitor, then the BUS LOCK for the whole delivery chain | every other order, cancel and lab call in the delivery part |
| `POST /api/v1/orders/{id}/cancel` | order store monitor (the decision), then the bus lock for one event and four deliveries | the same |
| `GET /api/v1/invoices`, `/shipments` (and `/{orderId}`) | the invoice store or shipment store monitor, briefly | the handlers of that module |
| `GET /actuator/health` | none of the above (no custom indicator) | nothing: stays answerable while the bus lock is held (asserted for SLOW mode by S07-10: the health answers 200) |
| `POST /lab/reset`, `GET /lab/consistency` | the bus lock through `callExclusively` | every order in flight: a lab call waits behind the delivery chain |
| `POST /lab/redeliver`, `/lab/redeliver-failed` | the bus lock for the whole redelivery (a remote call inside it in remote mode) | every order |

The baseline holds no lock across its chain: `OrderService.place` calls the repositories (each method synchronized) and then `BillingService.issueInvoice` and `ShipmentService.ship` directly, and only a state change takes the order object's monitor. That is a structural FACT about the two code bases, not a throughput claim: whether it shows up in a measurement depends on the hold times of section 5.2, which at lab loads are far below the request handling time. Do not read it as "the baseline scales better"; read it as "the two apps serialise different amounts of work, and only a measurement with a stated criterion can say whether that matters" (P-03 measures both, with a blank table).

### 5.6 Strict JSON, read endpoints and growth

- Writing: every response is built from records or `LinkedHashMap` and written by one static strict Jackson 3 mapper (`ApiJson.write`) to a `String`; reading parses a tree and checks each type by hand. Costs are proportional to the size of the object. A standard order body is a few hundred bytes (ESTIMATE).
- List endpoints return everything: `GET /api/v1/orders` maps every stored order to a view while holding the order store monitor. With N orders the cost is O(N) per call and it blocks order writes while it runs. In the normal (lab-off) flow N is small: each shipped order commits its reservation, so the stock caps the shipped units at 6 in total per reset (A-03). In the lab, arming a failing listener keeps an order `CONFIRMED`, and `POST /orders/{id}/cancel` releases its stock again, so a place-then-cancel loop grows the order list without limit (P-06). PREDICTED: `GET /orders` time grows linearly with N, invisible below a few thousand orders next to HTTP handling. Would be wrong when: the time is flat across N (the copy is cheaper than assumed) or grows much faster than linear (garbage collection of the large view lists dominates: look at heap use under the 256 MB default).
- The event log is the only bounded structure: 1000 envelopes (`EventLog.MAX_EVENTS`), the oldest dropped first. Redelivery of an event that has left the log answers 404 `event_not_found`. The processed-event sets in the four subscribers and the cancelled-order sets are plain `HashSet`s that only a lab reset clears; each entry is one short string, so growth is slow but unbounded (ILLUSTRATIVE: 12 deliveries and about 3 event ids per order, a few hundred bytes per order for the sets, kilobytes per order for the order, invoice and shipment objects together: a million orders is on the order of gigabytes against a 256 MB heap; the lab can never reach it because of the stock, which is itself a finding).
- Body and header limits: request bodies are capped at 16 KiB in the modular app, the baseline and the service (read with one extra byte, so the cap bounds what is read); the remote client rejects a response body larger than 64 KiB, but only after buffering it (17 section 8 item 22).

### 5.7 The remote fulfilment call: PREDICTED direction, no measurement

Switching `ordertown.fulfilment.mode=remote` replaces `LocalFulfilmentPort` (a ledger lookup under one monitor, never fails) by `HttpFulfilmentPort` (a JDK `HttpClient`, `POST /api/v1/shipments`, JSON both ways). Nothing in `FulfilmentSubscriber`, the events or any other module changes (ADR-010). What changes operationally is the cost of one more process:

| Aspect | In-process | Remote | PREDICTED direction |
|---|---|---|---|
| work per shipment | a map lookup and a counter, microseconds | JSON write, a loopback TCP connection (reused or not: UNVERIFIED), HTTP request, the service's strict parse, its own store, JSON read, tolerant field checks | the order latency rises by at least one loopback HTTP round trip, ESTIMATE hundreds of microseconds to a few milliseconds on a warm connection; a cold first call is slower (class loading of the client, connection set-up) |
| failure modes | none (the port never fails) | connect refusal, connect timeout (500 ms), request timeout (2000 ms), non-2xx, malformed body, wrong order id: all become `FulfilmentUnavailableException` | a new failure class appears; the delivery is recorded `FAILED`, the client still gets 201 with the order `INVOICED` |
| lock behaviour | the call is part of the short bus lock hold | the call is INSIDE the bus lock | the lock hold becomes the remote round trip; the ceiling of section 5.2 drops to hundreds per second (healthy) and to about one order per two seconds (SLOW) |
| tail latency | none added | bounded per call: connect at most 500 ms, then the request at most 2000 ms, so at most about 2.5 s for one order in the worst case (a refused loopback connection answers at once) | the bound is per call; there is no retry, so one order costs one bound |
| recovery | none needed | `POST /lab/redeliver-failed` after the service is healthy again (the service is idempotent per `orderId`, so a request that timed out on the client but completed on the service creates no second shipment) | redelivery adds a second remote call for each stuck order |

Queueing behind a slow downstream, ILLUSTRATIVE arithmetic. S07-10 places ONE order in SLOW mode and asserts it returns after about the read timeout (PREDICTED about 2 s). With several orders in flight the bus lock turns the bound into a queue: the first order holds the lock for up to 2000 ms (the service sleeps 4000 ms; the client gives up at 2000 ms), the next order waits for the lock and then also reaches fulfilment, and so on.

```mermaid
sequenceDiagram
  participant C1 as "Client 1"
  participant C2 as "Client 2"
  participant C3 as "Client 3"
  participant M as "Modular app (127.0.0.1:20701)"
  participant S as "Fulfilment service (SIMULATED, 127.0.0.1:20703, SLOW mode)"
  C1->>M: POST /orders
  C2->>M: POST /orders
  C3->>M: POST /orders
  M->>S: ship order 1 (bus lock held)
  Note over C2,C3: Orders 2 and 3 wait for the bus lock, each holding a Tomcat thread
  S-->>M: no answer within 2000 ms, client gives up
  M-->>C1: 201 INVOICED after about 2 s (PREDICTED)
  M->>S: ship order 2 (bus lock held)
  S-->>M: no answer within 2000 ms
  M-->>C2: 201 INVOICED after about 4 s (PREDICTED)
  M->>S: ship order 3 (bus lock held)
  M-->>C3: 201 INVOICED after about 6 s (PREDICTED)
```

With k orders arriving together in SLOW mode the last client waits about k x 2000 ms (ILLUSTRATIVE; the S07-10 bound of 9999 ms covers ONE order only). Three more consequences of the same reading:

- every waiting request holds a Tomcat thread for the whole wait; with an ASSUMED pool of 200 threads, 200 simultaneous orders would exhaust it and later requests, reads included, would queue at the connector (UNVERIFIED for Tomcat 11);
- `GET /api/v1/orders`, `/stock` and `/actuator/health` do not take the bus lock, so they stay responsive while orders queue; `GET /lab/consistency` and `POST /lab/reset` do take it and wait;
- the service parks one of its own request threads in `Thread.sleep` for `slow-ms` per request, and a request that the client abandoned at 2000 ms still occupies that thread until 4000 ms and may still complete on the service (the reason the service is idempotent per `orderId`, and the reason `redeliver-failed` after recovery creates no second shipment: S07-10 asserts exactly one shipment per order).

PREDICTED: in remote mode the per-order latency is higher than in-process by at least one HTTP round trip, the parallel-burst elapsed time grows with the number of orders (the lock serialises the remote calls), and in SLOW mode the k-th order of a burst waits about k x 2000 ms. Would be wrong when: parallel orders in remote mode overlap their remote calls (the elapsed time of a burst of five stays near one order's time: the lock does not cover the call as read here), or the SLOW-mode order returns after about 4000 ms (the request timeout is not applied: S07-10 diagnostic hypotheses) or after much less than 2000 ms (the client gave up early).

What stays unmeasurable in this lab: the cost of TLS, of a real network (loopback has no loss, no latency, no bandwidth limit), of DNS, of a connection pool shared by many callers, and of a retry or circuit breaker (none exists; 17 section 8 item 10). Week 09 covers real multi-service ownership and degraded responses.

### 5.8 Start-up time, class count and size

The Coupling tool counts the two code bases (the reviewers' hand estimates below are PREDICTED and UNVERIFIED until `bash scripts/compare.sh` has run; its numbers are the ones to cite once run, 17 section 8 item 14):

| Key | Modular (PREDICTED) | Baseline (PREDICTED) | Reading |
|---|---|---|---|
| `classes` and `main_files` | about 70 | about 37 | the modular app has more files: module APIs, view records, the shared kernel (events, envelope, ports), the bus, the platform web and config, per module a store, a service, a subscriber and a controller |
| `area_edges` | 2 | about 8 | a count of coupling, not of speed |
| `cross_area_internal_refs` | 0 | about 13 | |

More classes mean more to load, but a Spring Boot application of this size loads thousands of framework classes at start; a difference of tens of application classes is about a millisecond (ESTIMATE: class loading from a jar costs on the order of tens of microseconds per class). Where start-up time really goes (ESTIMATE, UNVERIFIED): the JVM and Spring Boot itself (a plain Boot web application starts in roughly one to three seconds on an Apple-silicon laptop), component scanning and auto-configuration. The modular `StartupChecks` is a `BeanFactoryPostProcessor` that reads five properties from the `Environment` before any other bean exists: negligible. The modular app also builds the event bus lazily (the subscriber list is looked up on the first publish, which avoids a constructor cycle), so the first order after a start pays a one-off sort of four subscribers: microseconds.

PREDICTED: start-up time to a UP health check of the modular app and the baseline is within about one second of each other with the same heap; the fulfilment service (fewer beans) starts no slower than either. Would be wrong when: one app takes a multiple of the other's time (look at the 60-second wait of `start.sh`, a cold Maven jar, or a slow DNS lookup; not a style effect). The first request after a start is slower than later ones in both apps (class loading, JIT): discard it.

## 6. The compile and test feedback loop (where the structure differs in daily life)

This is the cost that structure actually moves. How much of the logic can be tested without Spring decides the loop time, and a plain JUnit test and a Spring-context test sit orders of magnitude apart. All time figures are ESTIMATE; counts come from the brief and are recounted by [10-TESTING.md](10-TESTING.md) (all PREDICTED to pass, none executed).

| Item | Modular app | Baseline | Reading |
|---|---|---|---|
| own declared test methods (brief count) | 344 (plus the shared 60 `OrderTownContract` tests run through `ModularContractTest`) | 56 (plus the same 60 through `BaselineContractTest`) | the modular app has more tests because it has more parts with their own rules |
| Spring-context test classes | 4: `ModularContractTest`, `ModularBehaviourTest`, `ModularLabOffTest`, `ModularRemoteModeTest` (each is a `@SpringBootTest` with a server on a random port) | `BaselineContractTest`, `BaselineFlawTest` | each context start is seconds (ESTIMATE 3 to 8 s: Boot start, Tomcat on a random port), then HTTP round trips at milliseconds each |
| plain tests (no `org.springframework` import) | the bus, the subscribers, the stores, the order state machine, the strict JSON helper, the lab guard decision, `StartupChecks.check`, the HTTP client against a fake JDK `HttpServer`, the controllers' request parsing | 40 plain tests; the tangle makes some services testable only with the whole chain wired (the class headers say so) | the modular rules run against in-memory fakes in milliseconds each |
| architecture tests | `ModuleBoundaryTest` (27 tests) and `ModuleBoundaryViolationProbeTest` (13 tests): the production classes are imported once in a `@BeforeAll`, then every rule is a cheap check | `BaselineShapeTest` (8) asserts that the tangle exists | the class-file import of the whole root package costs one to a few seconds once per test class (ESTIMATE) |

Cost model for the loop (ESTIMATE; all values are yours to measure in P-08):

| Step | What it costs | Why |
|---|---|---|
| compile one app's main and test sources with Maven | tens of seconds on a warm repository (about 10 to 40 s, ESTIMATE); the first run downloads dependencies and needs internet access (UNVERIFIED, C-01 to C-03) | `mvn -f apps/modular/pom.xml test`; `build.sh` skips test compilation (`-Dmaven.test.skip=true`, 17 section 8 item 15) |
| a plain JUnit test method | microseconds to a few milliseconds each; the class load and JUnit start-up dominate: all plain tests of one app run in about a second after the build (ESTIMATE) | no container, no sockets, no framework start |
| the HTTP client adapter test (20 tests) | a fake JDK `HttpServer` on a random loopback port; the slow-server test waits for the timeout once (about the read timeout set in the test) | `HttpFulfilmentPortAdapterTest` |
| an ArchUnit test class | one to a few seconds per class (ESTIMATE) | `ClassFileImporter` over `com.senior.ordertown`, `DoNotIncludeTests` |
| the Spring-context contract run of one app | one context start plus 60 HTTP round trips | `ModularContractTest extends OrderTownContract` |
| the extraction exercise | two more JVMs and a shell script (S07-09 to S07-11) | each scenario starts and stops its own apps |

The ratio is the point: a developer who changes the tax rule or the invoice-once rule in the modular app gets a verdict from a plain test in about the time Maven needs to compile and start surefire (ESTIMATE: well under a minute, mostly Maven), while the same rule in the baseline is mostly checked through the contract suite with a Spring context. Structure here buys a faster and more local feedback loop for the rules that live inside a module; it does not buy a faster request. The cost on the other side is the extra files and the discipline of keeping the boundary honest, which the architecture tests and the seven violation probes enforce (S07-05).

PREDICTED: `bash scripts/test.sh modular --tests '*PlainTest'` is much faster in test time than the full modular run (an order of magnitude or more of surefire-reported test time, not of Maven start-up), `bash scripts/test.sh modular --tests ModuleBoundaryTest` takes a few seconds of test time, and a Spring-context class dominates the remaining time. Would be wrong when: the plain subset is not much faster than the whole run (Maven's own start-up and compile hide the difference: compare the surefire-reported test time, not the wall time of Maven) or when a `*PlainTest` starts Spring (a `*PlainTest` that imports `org.springframework` would be a defect of the test; the Coupling keys `tests_plain` and `tests_with_spring` would show it).

## 7. Metrics and where each is read

| Metric | Source | Command or key | Notes |
|---|---|---|---|
| time of one request | client | `curl -s -o /dev/null -w '%{http_code} %{time_total}\n' ...` | status next to time: a 5xx is a failure to investigate, not a performance result (verify on the Mac: `-w` variables) |
| burst elapsed | client | the slowest `time_total` of the burst, and the shell `time` builtin around `xargs -P` | the status histogram printed with the burst must show only the expected statuses |
| correctness after a run | server | `GET /lab/consistency` keys `consistent`, `violations`, `stuckOrders`, `duplicateEventsIgnored` | after N successful standard orders: consistent true, violations empty, stuckOrders 0 |
| queue behind the bus lock | client | the sorted `time_total` values of a parallel burst in remote SLOW mode | steps of about the request timeout (P-04) |
| deliveries per order | server | `GET /lab/events`, count of `deliveries` entries | 12 for the standard order on the modular app (3 events x 4 subscribers) |
| start-up time | server log | `grep "Started OrderTownApplication" .run/modular.log` | wording UNVERIFIED (Boot 4): verify on the Mac |
| resident memory | OS | `ps -o rss= -p "$(cat .run/modular.pid)"` (kilobytes on macOS; verify) | the pid file is written by `start.sh` |
| loaded classes | JVM | `jcmd <pid> PerfCounter.print` and the line `java.cls.loadedClasses` (verify on the Mac; no heap dump, no JFR) | for P-01 only |
| code size and coupling | static | `bash scripts/compare.sh` | indicative (17 section 8 item 14) |
| test counts and time | Maven and surefire | `bash scripts/test.sh APP` with the shell `time` | no skipped tests for lack of a database |

Quote paths with spaces. Working directory for every command in this document: `week-07`. The measuring commands touch only 127.0.0.1, send no secret (none exists this week) and the only header they add is the lab header on `/lab` POSTs.

## 8. Capacity reasoning at a glance (ILLUSTRATIVE; see the CAPACITY_MODEL for the method)

The method of [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) applies at small scale too: choose the resource, estimate the hold time, compute utilisation, and look at where the queue forms. Every input here is an ASSUMPTION.

Utilisation of the bus lock: rho = lambda x W_bus, where lambda is orders per second and W_bus the hold time per order. A queue in front of one server grows sharply as rho approaches 1. For a single-server queue with random arrivals and random service times, the mean wait in the queue is about rho / (1 - rho) times the service time (ILLUSTRATIVE; real arrivals are bursty and service times are not exponential, so treat this as the shape, not a forecast):

| rho | Mean wait in front of the lock, in units of W_bus (ILLUSTRATIVE) | Reading |
|---|---|---|
| 0.3 | about 0.43 | the lock is mostly free |
| 0.5 | 1 | a request waits about one hold time |
| 0.7 | about 2.3 | |
| 0.9 | 9 | the knee: a small increase of lambda doubles the wait |
| 0.95 | 19 | in practice the Tomcat pool fills with waiting threads |

Worked examples with invented inputs (ASSUMPTION for every W and lambda):

| Case | lambda | W_bus | rho | Reading |
|---|---|---|---|---|
| in-process, a busy small shop | 50 orders per second | 0.15 ms | 0.0075 | the lock is idle 99 percent of the time; the HTTP stack is the limit |
| remote, healthy service | 50 orders per second | 5 ms | 0.25 | fine; the order latency is dominated by the second hop |
| remote, healthy service, a sale starts | 180 orders per second | 5 ms | 0.9 | at the knee: each order waits about nine hold times (45 ms) on average |
| remote, SLOW mode, default timeouts | 1 order per second | 2000 ms | 2 | utilisation above 1: the queue grows without bound until clients give up; the lock cannot keep up |

The same arithmetic for the other resources: the Tomcat pool (ASSUMED 200 threads) holds L = lambda x W_request requests in flight, and a request blocked on the bus lock counts its wait in W_request, so the threads fill exactly when the lock saturates; the heap (256 MB default) fills with orders only if the stock allows them (A-03), which in this lab it never does; the service's request threads fill when SLOW mode parks them for `slow-ms` each. See [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for this week's planning arithmetic and [../../00-foundation/CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) for what a laptop can never validate.

## 9. Benchmark plan: experiments with BLANK tables

Method for every experiment: write the PREDICTION in your notes BEFORE the run, run, fill the table, then read the "would be wrong when" paragraph. A result that contradicts the prediction is the useful outcome: check the diagnostic hypotheses of the scenario headers ([09-SCENARIOS.md](09-SCENARIOS.md)) before changing anything. Start from a fresh runtime (`bash scripts/stop.sh all`, then the start command shown), reset between batches, discard the first 25 requests after a start (class loading and the JIT make them slow: ESTIMATE tens to hundreds of milliseconds for the first few), repeat each measurement at least three times and compare medians, not maxima. Close other heavy applications, keep the laptop on power, run ONE experiment at a time. All experiments are LOOPBACK ONLY and use the fictional fixture only.

Because the fixture stock is P1 5 (A-03), the write path is measured in small batches: reset, then at most 5 one-unit orders, repeat. Build once, then paste the helpers once per terminal (bash 3.2 compatible; no secret is involved; the lab header is needed only for `/lab` POSTs):

```bash
# working directory: week-07  (verify on the Mac: Maven resolution, Boot 4, ArchUnit 1.4.1, Tomcat 11, JDK HttpClient)
bash scripts/build.sh all
umask 077 ; mkdir -p .run/perf

ordr()     { curl -s -o /dev/null -w '%{http_code} %{time_total}\n' -X POST "http://127.0.0.1:$1/api/v1/orders" \
               -H 'Content-Type: application/json' -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1}]}'; }
labreset() { curl -s -o /dev/null -X POST -H 'X-OrderTown-Lab: 1' "http://127.0.0.1:$1/lab/reset"; }
labpost()  { curl -s -X POST -H 'X-OrderTown-Lab: 1' "http://127.0.0.1:$1$2" ; echo ; }       # PORT PATH_AND_QUERY
burst()    { seq 1 "$2" | xargs -P "$2" -I@ curl -s -o /dev/null -w '%{http_code} %{time_total}\n' --max-time 60 \
               -X POST "http://127.0.0.1:$1/api/v1/orders" -H 'Content-Type: application/json' \
               -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":1}]}'; }       # PORT COUNT (xargs -I@ because the curl format contains %)
stats()    { awk -v ok="${1:-201}" '$1==ok {print $2}' | sort -n | awk '{a[NR]=$1} END {if (NR==0) print "no answers with the expected status"; else printf "n=%d median=%s max=%s\n", NR, a[int((NR+1)/2)], a[NR]}'; }     # optional argument: the expected status, default 201
```

### P-01 Start-up time, resident memory and loaded classes

Question: do the modular app, the baseline and the fulfilment service start in about the same time, and how large are they in memory? Related: section 5.8.

```bash
# working directory: week-07 ; one app at a time, nothing else running
for APP in modular baseline fulfilment; do
  bash scripts/stop.sh all
  bash scripts/start.sh --app "$APP"                        # no --lab: the default posture
  grep -m1 "Started" ".run/$APP.log"                        # wording UNVERIFIED (Boot 4)
  ps -o rss= -p "$(cat ".run/$APP.pid")"                    # kilobytes on macOS (verify)
  jcmd "$(cat ".run/$APP.pid")" PerfCounter.print | grep loadedClasses      # verify on the Mac
done
bash scripts/stop.sh all
```

PREDICTED: the three start within about a second of one another; resident memory after start is of the same order for the two OrderTown apps (tens to a couple of hundred megabytes, ESTIMATE, bounded by the 256 MB heap plus JVM overhead); the loaded-class counts differ by tens to hundreds, not thousands. Would be wrong when: one app starts in a multiple of the others' time, or class counts differ by thousands.

| App | "Started in" seconds, run 1 | run 2 | run 3 | RSS KB | `loadedClasses` | Notes |
|---|---|---|---|---|---|---|
| modular | | | | | | |
| baseline | | | | | | |
| fulfilment service | | | | | | |

### P-02 One order at a time: latency per configuration

Question: is the per-order time of the modular app (in-process) and of the baseline the same within noise, and how large is the step to the remote fulfilment mode? Related: sections 4 and 5.7. This experiment makes NO claim of a difference between the two apps; it records the samples.

```bash
# working directory: week-07 ; 60 resets x 5 one-unit orders = 300 samples per configuration; repeat the block per configuration
APP=modular ; PORT=20701                                   # configuration A: modular, in-process
bash scripts/stop.sh all
bash scripts/start.sh --app "$APP" --lab
: > ".run/perf/p02-$APP.txt"
r=0 ; while [ "$r" -lt 60 ]; do r=$((r+1)); labreset "$PORT"; i=0; while [ "$i" -lt 5 ]; do i=$((i+1)); ordr "$PORT" >> ".run/perf/p02-$APP.txt"; done; done
tail -n +26 ".run/perf/p02-$APP.txt" | stats               # drops the first 25 samples
curl -s "http://127.0.0.1:$PORT/lab/consistency"           # expect "consistent":true after the last reset batch
# configuration B: set APP=baseline PORT=20702 and repeat
# configuration C: remote mode (also reset the service inside the loop, or the monolith's order ids repeat and the service answers a replay):
bash scripts/stop.sh all
bash scripts/start.sh --app fulfilment --lab
bash scripts/start.sh --app modular --lab --fulfilment-mode remote
: > .run/perf/p02-remote.txt
r=0 ; while [ "$r" -lt 60 ]; do r=$((r+1)); labreset 20703; labreset 20701; i=0; while [ "$i" -lt 5 ]; do i=$((i+1)); ordr 20701 >> .run/perf/p02-remote.txt; done; done
tail -n +26 .run/perf/p02-remote.txt | stats
bash scripts/stop.sh all
```

PREDICTED: configurations A and B have medians within the run-to-run variation of one configuration (ESTIMATE: about 1 to 5 ms per order on loopback with `curl` opening a new connection each time); configuration C is higher than A by at least one HTTP round trip (ESTIMATE: a few milliseconds more), with a larger spread because of the second hop. Would be wrong when: the medians of A and B differ by more than the spread of the repeated runs of either one, consistently over three runs (compare the effective configuration, the heap and any logging before blaming a structure); or C is not higher than A (the remote mode did not call the service: `GET /lab/info` must say `"fulfilmentMode":"remote"`, and the service must hold the shipments).

| Configuration | Median seconds, run 1 | run 2 | run 3 | Max (run 1) | n of 201 | `consistent` after the run | Notes |
|---|---|---|---|---|---|---|---|
| A modular, in-process | | | | | | | |
| B baseline | | | | | | | |
| C modular, remote, healthy service | | | | | | | |

### P-03 A burst of parallel orders: completion times and correctness

Question: what do five parallel one-unit orders look like in each configuration, and does the outcome stay correct? Related: sections 5.1, 5.2 and 5.4; scenario S07-03 asserts the correctness part (8 parallel orders against stock 5: five 201 and three 422).

```bash
# working directory: week-07 ; 40 resets x one burst of 5 parallel orders per configuration
APP=modular ; PORT=20701
bash scripts/stop.sh all ; bash scripts/start.sh --app "$APP" --lab
: > ".run/perf/p03-$APP.txt"
r=0 ; while [ "$r" -lt 40 ]; do r=$((r+1)); labreset "$PORT"; burst "$PORT" 5 | sort -k2 -n >> ".run/perf/p03-$APP.txt"; echo "--" >> ".run/perf/p03-$APP.txt"; done
cut -d' ' -f1 ".run/perf/p03-$APP.txt" | sort | uniq -c          # expect only 201 (and the -- separators)
curl -s "http://127.0.0.1:$PORT/lab/consistency"
# repeat with APP=baseline PORT=20702, and with the remote configuration of P-02 (reset both apps in the loop)
bash scripts/stop.sh all
```

PREDICTED: every answer is 201 (five one-unit orders fit the stock of 5), `consistent` is true, and the five completion times of a burst are spread (the bus lock serialises the delivery part of the modular app, so the last completion is later than the first by several hold times, microseconds in-process: below what `curl` resolves). For the remote configuration the spread is wider: the completion times step by about one remote round trip per order (ILLUSTRATIVE: 2 to 10 ms steps). No difference between modular and baseline is predicted beyond noise. Would be wrong when: any answer is not 201 (a 5xx points to an unhandled exception or a lock problem: read `.run/modular.log`), `consistent` is false (a lost update: a real defect, stop and report it), or the in-process modular burst completes in about five times the single-order time while the baseline does not (the lock hold is longer than section 5.1 says: that would contradict the reading, and is the useful outcome).

| Configuration | Statuses seen | Fastest completion (median over bursts) | Slowest completion (median) | Spread slowest minus fastest | `consistent` | Notes |
|---|---|---|---|---|---|---|
| A modular, in-process | | | | | | |
| B baseline | | | | | | |
| C modular, remote | | | | | | |

### P-04 A slow downstream: the queue behind the bus lock

Question: with the fulfilment service in SLOW mode, do parallel orders queue behind one another in steps of about the request timeout? Related: section 5.7 and scenario S07-10 (which places ONE order). The default service delay is 4000 ms and the client request timeout 2000 ms.

```bash
# working directory: week-07 ; three parallel orders in remote SLOW mode (about 6 s for the slowest, PREDICTED)
bash scripts/stop.sh all
bash scripts/start.sh --app fulfilment --lab
bash scripts/start.sh --app modular --lab --fulfilment-mode remote
labreset 20703 ; labreset 20701
labpost 20703 '/lab/mode?name=SLOW'                         # expect {"mode":"SLOW"}
burst 20701 3 | sort -k2 -n                                  # expect three 201, times near 2, 4 and 6 seconds (PREDICTED)
curl -s http://127.0.0.1:20701/api/v1/orders                 # expect three orders, status INVOICED
curl -s -o /dev/null -w 'health %{http_code} %{time_total}\n' http://127.0.0.1:20701/actuator/health      # a read does not wait for the lock
labpost 20703 '/lab/mode?name=NORMAL'
labpost 20701 '/lab/redeliver-failed'                       # expect redelivered 3, stillFailing 0
curl -s http://127.0.0.1:20701/lab/consistency              # expect consistent true, stuckOrders 0
bash scripts/stop.sh all
```

PREDICTED: three 201 answers with the orders `INVOICED`, completion times stepping by about 2 s (the request timeout), the health check answering at once while the orders queue, and after `NORMAL` plus `redeliver-failed` all three orders `SHIPPED` with exactly one shipment each. Would be wrong when: the three times are all about 2 s (the remote calls overlap: the lock does not cover the call), they are about 4 s (the request timeout is not applied), the health check waits (the health endpoint shares a lock with the orders), or a shipment exists twice (the service is not idempotent per `orderId`: S07-10 diagnostics).

| Run | Completion 1 (s) | Completion 2 (s) | Completion 3 (s) | Order statuses | Health seconds during the burst | After recovery: statuses, `stuckOrders` | Notes |
|---|---|---|---|---|---|---|---|
| 1 | | | | | | | |
| 2 | | | | | | | |
| 3 | | | | | | | |

### P-05 Read endpoints

Question: what do the read endpoints cost on a warm app with no orders? Related: section 5.5.

```bash
# working directory: week-07 ; 300 sequential reads per path on the modular app (repeat on the baseline with port 20702)
bash scripts/stop.sh all ; bash scripts/start.sh --app modular --lab
for P in /api/v1/products /api/v1/stock /api/v1/orders /actuator/health; do
  i=0 ; while [ "$i" -lt 300 ]; do i=$((i+1)); curl -s -o /dev/null -w '%{http_code} %{time_total}\n' "http://127.0.0.1:20701$P"; done > ".run/perf/p05.txt"
  awk '$1==200 {print $2}' .run/perf/p05.txt | sort -n | awk -v p="$P" '{a[NR]=$1} END {printf "%s n=%d median=%s max=%s\n", p, NR, a[int((NR+1)/2)], a[NR]}'
done
bash scripts/stop.sh all
```

PREDICTED: all four paths have medians of the same order (a fraction of a millisecond to a few milliseconds, dominated by the new connection of each `curl`), within noise of one another on the empty shop. Would be wrong when: `/api/v1/orders` is much slower than `/api/v1/products` on an empty shop (the empty list should be trivial) or `/actuator/health` is much slower than the others (the health endpoint is doing more than the configuration says).

| Path | App | Median seconds, run 1 | run 2 | run 3 | Max | Notes |
|---|---|---|---|---|---|---|
| `/api/v1/products` | modular | | | | | |
| `/api/v1/stock` | modular | | | | | |
| `/api/v1/orders` | modular | | | | | |
| `/actuator/health` | modular | | | | | |
| `/api/v1/orders` | baseline | | | | | |

### P-06 A growing order list

Question: does `GET /api/v1/orders` grow linearly with the number of stored orders, as section 5.6 reads? Related: 17 section 8 items 2 and 3. The place-then-cancel loop works only with a failing listener armed (the order stays `CONFIRMED` and its reservation is released again by the cancel).

```bash
# working directory: week-07 ; modular only; 5 batches of 1000 place-then-cancel pairs
bash scripts/stop.sh all ; bash scripts/start.sh --app modular --lab
labreset 20701 ; labpost 20701 '/lab/fail?listener=billing'
b=0 ; while [ "$b" -lt 5 ]; do
  b=$((b+1)) ; i=0
  while [ "$i" -lt 1000 ]; do i=$((i+1))
    ordr 20701 > /dev/null
    curl -s -o /dev/null -X POST "http://127.0.0.1:20701/api/v1/orders/ORD-$(printf '%06d' $(( (b-1)*1000 + i )))/cancel"
  done
  echo "orders stored: $((b*1000))"
  j=0 ; while [ "$j" -lt 20 ]; do j=$((j+1)); curl -s -o /dev/null -w '%{http_code} %{time_total}\n' http://127.0.0.1:20701/api/v1/orders; done | stats 200
  curl -s http://127.0.0.1:20701/api/v1/orders | wc -c        # response bytes
  ps -o rss= -p "$(cat .run/modular.pid)"
done
curl -s http://127.0.0.1:20701/lab/consistency | head -c 400 ; echo
bash scripts/stop.sh all
```

Note: the loop of 5000 place-then-cancel pairs is 10000 `curl` calls and takes minutes (ESTIMATE); the batch sizes are yours to change. The event log stays at 1000 entries throughout (`GET /lab/events`), which is the bounded structure of the design. PREDICTED: the median time of `GET /api/v1/orders` and its byte count grow roughly linearly across the batches, the resident memory rises with the order count, the consistency report stays true (every order `CANCELLED`, no invoice, no shipment), and the first batches are inside the noise. Would be wrong when: the time is flat across the batches, grows much faster than linearly, or the resident memory is flat (the stores do not keep what section 5.6 says).

| Orders stored | Median seconds of `GET /api/v1/orders` | Response bytes | RSS KB | Notes |
|---|---|---|---|---|
| 1000 | | | | |
| 2000 | | | | |
| 3000 | | | | |
| 4000 | | | | |
| 5000 | | | | |

### P-07 The static proxies of the Coupling tool

Question: do the Coupling keys point in the predicted direction? Related: section 5.8, S07-12 and ADR-014. The tool reads text only (no compile) and its numbers are indicative (17 section 8 item 14).

```bash
# working directory: week-07 ; needs only a JDK 21 (verify on the Mac)
bash scripts/compare.sh --format table
bash scripts/compare.sh --format flat
```

| Key | Modular PREDICTED (hand estimate, UNVERIFIED) | Modular measured | Baseline PREDICTED (hand estimate, UNVERIFIED) | Baseline measured |
|---|---|---|---|---|
| `classes` and `main_files` | about 70 | | about 37 | |
| `area_edges` | 2 | | about 8 | |
| `bidirectional_area_pairs` | 0 | | about 3 | |
| `area_cycles` | 0 | | 1 | |
| `fan_out_max` | about 3 | | about 7 | |
| `cross_area_internal_refs` | 0 | | about 13 | |
| `main_lines`, `fan_out_avg_x100`, `test_files`, `test_methods`, `tests_plain`, `tests_with_spring` | | | | |

PREDICTED: the directions of the table (cycles and internal references 0 for the modular app, above 0 for the baseline). Would be wrong when: a modular key that is predicted 0 is above 0 (read the tool's flat output and the class names of the reported references: a real boundary leak, or a limit of a text scan that the ADR describes), or a baseline key is 0 (the tool did not read the tangle: check the name-style keywords). These are coupling numbers, not speed numbers.

### P-08 The feedback loop: plain, architecture and Spring-context tests

Question: how do the test classes of the modular app differ in time? Related: section 6.

```bash
# working directory: week-07 ; offline only when every dependency is already in ~/.m2 (add --offline then); each command prints tests_run per app
time bash scripts/test.sh modular --tests '*PlainTest'
time bash scripts/test.sh modular --tests ModuleBoundaryTest
time bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest
time bash scripts/test.sh modular --tests ModularContractTest
time bash scripts/test.sh modular
time bash scripts/test.sh baseline
```

PREDICTED: the plain subset and the two architecture classes need a few seconds of test time each after Maven has compiled; each Spring-context class costs seconds more (a context start); the full modular run is dominated by Maven's start-up, the compile and the four Spring-context classes. Would be wrong when: the plain subset is not much faster than the full run in surefire-reported time, or an architecture class takes as long as a Spring-context class (the class-file import is repeated per test method: check the `@BeforeAll` in `ModuleBoundaryTest`).

| Command | `tests_run` | Wall seconds (`real`), run 1 | run 2 | run 3 | Surefire-reported test time | Notes |
|---|---|---|---|---|---|---|
| `--tests '*PlainTest'` (modular) | | | | | | |
| `--tests ModuleBoundaryTest` | | | | | | |
| `--tests ModuleBoundaryViolationProbeTest` | | | | | | |
| `--tests ModularContractTest` | | | | | | |
| all modular tests | | | | | | |
| all baseline tests | | | | | | |

## 10. The million-user note (brief section 10)

Week 07 is not a million-user week. The lesson is structural: boundaries decide how cheaply a team can change and extract. Do not read any number of this document as a capacity figure. The pointers instead:

- the four architecture styles and ArchUnit as a fitness function belong to Week 06 (see [../../week-06/README.md](../../week-06/README.md)); this week applies the same idea one level up, to module boundaries inside one deployable;
- event sourcing builds on the event vocabulary of this week (the sealed event types of the shared kernel, the envelope, the log and redelivery) in Week 08: there the log becomes the source of truth instead of a bounded diagnostic list;
- real multi-service ownership, owned schemas, degraded responses and the data-ownership rule enforced by a database (this lab shows it only with module-private in-memory stores, ADR-015) belong to Week 09;
- what a million users would change first, in order, ASSUMED for a real shop and unmeasurable here: the database (this lab has none), the single hot SKU row, the serialisation point (the bus-wide lock becomes a queue or a partition per order, and the outbox of 17 section 8 item 3), the synchronous remote call (timeouts, retries with idempotency, a circuit breaker and a degraded answer: 17 section 8 item 10), and stateless horizontal scaling behind a load balancer (the lab keeps all state in one JVM, so a second instance would be a different shop). See [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) for the planning method and [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md) for this week's arithmetic;
- the modular app and the baseline share their web stack, data model and rules, so any measured difference between them should be traced to configuration (heap, logging, warm-up) or to one of the small code differences of section 4 before it is attributed to a structure. The honest way to compare structures is the criterion list of ADR-001 and ADR-016: coupling counted by the tool, boundaries enforced by the architecture tests, the cost of extracting a module (S07-09 to S07-11), and only then speed, with the blank tables above.

When to extract, in performance terms (the decision belongs to [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md) and ADR-016): extract a module when it needs a different scaling profile, a different release cadence, a different failure domain or a different team, not because a modular monolith is "slow". The remote mode of this week shows the price in one sentence: the call that was a method invocation inside the lock is now a network call inside the lock, with a failure mode that did not exist.

## 11. Laptop limits, warm-up, GC and clocks

- One machine runs the JVM(s), the shell and the load generator. CPU time, the thermal state and background tasks move results by tens of percent between runs (ESTIMATE). Compare medians of at least three runs; ignore a single maximum.
- Warm-up: the first requests after a start run interpreted or lightly compiled code and load classes; discard at least 25 (the helpers of section 9 do) and, for a careful measurement, 500. The first remote call also loads the JDK HTTP client classes and opens the connection.
- Garbage collection: the default heap here is 256 MB (`OT_HEAP`); the list endpoints allocate a view per stored order on every call (section 5.6). A larger heap changes the pauses, not the design: change one thing at a time (`--heap 512m`) and record it.
- Clocks: `curl -w '%{time_total}'` is the client's wall clock including connection set-up on a fresh connection (a new connection per invocation: microseconds on loopback, ESTIMATE). A keep-alive load tool would not; do not compare numbers from different tools. Remember that in remote mode the monolith's client is a different thing (a JDK `HttpClient`), so its connection reuse is not the connection reuse of `curl`.
- Timer granularity: sleeping and timeouts are quantised by the operating system; the SLOW-mode steps of P-04 will not be exactly 2000 ms.
- Run the apps one experiment at a time: when the modular app, the baseline and the service all run, they compete for the same CPU, and the burst of P-03 is a competition test, not a structure test. P-04 needs exactly two (the service and the modular app).
- Do not record JFR files or take heap dumps of a lab JVM and share them: a dump holds the whole in-memory shop and the process environment. No secret exists this week, but the habit is the point.

## 12. Checklist before believing a number

1. The prediction was written before the run.
2. Exactly the apps the experiment names were running, with the stated mode and heap, and `--lab` only for the experiments that need a reset.
3. The first 25 requests were discarded and the run was repeated at least three times.
4. Every answer in the sample had the stated status: the status histogram is part of the result, and `GET /lab/consistency` says `consistent` true after the run.
5. The same tool, the same machine state (power, nothing else heavy) and the same data (after a reset, the service reset too in remote mode) were used for every row of one table.
6. For a comparison between the apps: the code differences of section 4 were considered, the effective configuration was the same, and the difference exceeds the run-to-run variation of one app. Even then it says nothing about a structure without a stated criterion.
7. For a remote-mode measurement: `GET /lab/info` said `"fulfilmentMode":"remote"`, the service held the shipments, and the service was reset together with the monolith (otherwise repeated order ids become replays).
8. The machine notes of section 14 are filled in.
9. No environment dump or recording was copied into the notes.

## 13. Summary of predictions (all PREDICTED, none measured)

| ID | Prediction | Would be wrong when |
|---|---|---|
| P-01 | the three apps start within about a second of one another; class counts differ by tens to hundreds | one app is a multiple of the others, or counts differ by thousands |
| P-02 | in-process modular and baseline medians agree within run-to-run noise; remote mode is higher by at least one HTTP round trip | A and B differ by more than their own spread over three runs, or C is not higher than A |
| P-03 | five parallel one-unit orders all answer 201 and stay consistent; in remote mode the completion times step by about one round trip per order; no modular-versus-baseline difference beyond noise | any non-201, `consistent` false, or an in-process modular burst that takes about five single-order times |
| P-04 | in remote SLOW mode the k-th parallel order completes after about k x 2000 ms, reads and health stay responsive, recovery ships each order exactly once | overlapping remote calls, steps of 4000 ms, a waiting health check, or a duplicate shipment |
| P-05 | the four read paths are within noise of one another on an empty shop | the empty order list or the health check is much slower than the products list |
| P-06 | `GET /api/v1/orders` time, size and resident memory grow roughly linearly with stored orders | flat or much faster than linear growth |
| P-07 | modular cycles and internal references 0, baseline above 0 (hand estimates of section 5.8) | a modular zero is above 0, or a baseline key is 0 |
| P-08 | plain and architecture tests cost seconds; Spring-context classes dominate; the plain subset is an order of magnitude faster in test time | the plain subset is not faster, or the architecture class is as slow as a context test |

The headline, restated: the modular structure costs files, concepts and discipline, and repays them in the feedback loop, in the cost of change and in the ability to extract a module; it is not predicted to move the request time at this scale, and the one configuration with a predicted visible cost (remote fulfilment) pays it for a network call inside a lock.

## 14. Machine notes and results log (BLANK: fill from your own runs)

| Item | Value |
|---|---|
| Date | |
| Mac model, chip, RAM | |
| macOS version | |
| JDK (`java -version`) | |
| Maven (`mvn -v`) | |
| Heap (`OT_HEAP` or `--heap`) | |
| Power, other applications running | |
| Effective Tomcat thread settings seen (A-05) | |
| Which apps ran together in each experiment | |
| Experiments run (P-01 .. P-08) and anything that deviated | |
| Prediction that was wrong and the hypothesis that explained it | |
