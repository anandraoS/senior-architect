# 19 - Capacity planning (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. Nothing here was measured. Every number is ESTIMATE (a reasoned guess), ASSUMPTION (an input chosen by the author), ILLUSTRATIVE (a worked example built from stated assumptions), PREDICTED (derived by arithmetic from constants or counts read from the code) or COUNTED BY READING (a file or line count taken with `find`, `wc` and `grep` on the generated sources; indicative, includes comments and blank lines). None of it is a benchmark, a price, a staffing recommendation or a service level that any team or system achieved. The shop, the team and the orders are fictional. Result tables are BLANK. Where a figure depends on Spring Boot 4.0.0, Tomcat 11, the JDK, Maven or the hardware it is UNVERIFIED and "verify on the Mac". This document makes NO claim that the modular app is faster or slower than the baseline: neither was measured and the two share the same single-process, in-memory shape. Its subject is (1) the capacity that structure actually changes (people, files, tests, feedback time), and (2) the one runtime capacity fact the code makes derivable, the serialisation of every order behind one bus lock and what the remote fulfilment mode does to it. Known defects are cited as "17 section 8 item N".

Related: [10-TESTING.md](10-TESTING.md) (recounts the declared tests), [11-PERFORMANCE.md](11-PERFORMANCE.md) (load procedures and blank result tables), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [21-MIGRATION-AND-EVOLUTION.md](21-MIGRATION-AND-EVOLUTION.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [07-CONFIGURATION.md](07-CONFIGURATION.md), [adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), and the foundation model [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md).

## 1. Applicability of the capacity model

[../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) is the reusable model (headings "Little's Law", "Connection budget across replicas, workers and administrative headroom", "Queue growth and drain time", "Sensitivity analysis", "Why laptop numbers diverge from production", "Blank measured-results templates"). Week 07 uses these parts:

| Model part | Used for in Week 07 |
|---|---|
| Little's Law (work in the system = arrival rate times time in the system) | requests waiting behind the bus lock (section 6); pull requests in flight for a team (section 8) |
| Connection budget across replicas, workers and administrative headroom | calls from monolith replicas to the fulfilment service (section 7) |
| Queue growth and drain time | the backlog that builds while the remote service is slow, and how long it takes to drain (section 6.3) |
| Sensitivity analysis (change one input at a time) | the read timeout versus the sustainable order rate (section 6.4); the effect of events per order |
| Why laptop numbers diverge from production | every test-time and latency number here is a one-machine guess |
| Blank measured-results templates | section 12 |

Week 07 runs no load test. There is no Week 07 load tool; S07-03 checks correctness under 10 parallel orders and asserts no rate. Week 06 holds the transaction and lock work, Week 09 the real multi-service capacity, and Week 15 the full capacity model.

## 2. What structure changes in capacity terms

```mermaid
flowchart TD
  A["Structure: baseline, modular monolith, extracted service"] --> B["Files and classes per change"]
  A --> C["Tests that need a Spring context"]
  A --> D["Concepts a new engineer must learn"]
  A --> E["Number of processes and failure modes"]
  B --> F["Time to make a change"]
  C --> G["Time to learn a change is wrong"]
  D --> H["Time to first useful pull request"]
  E --> I["Runtime capacity: serialisation point, remote calls, connections"]
  F --> J["Team throughput"]
  G --> J
  H --> J
```

Runtime capacity (orders per second) is NOT decided by the choice between the modular and the baseline app in this lab: both are one process with in-memory state, the modular app with one serialising bus lock and one inventory lock, the baseline with its own synchronisation (for example `synchronized (order)` in its `cancel`; its other locks were not analysed for this document). What the extraction adds to runtime capacity planning is a new term: the duration of the remote call, held inside the serialised section (section 6).

## 3. Counted inputs (COUNTED BY READING with `find`, `wc` and `grep`; indicative)

| Quantity | modular | baseline | fulfilment service |
|---|---|---|---|
| main source files (`*.java` under `src/main/java`) | 70 | 37 | 18 |
| main source lines (all lines, with comments and blank lines) | 5,087 | 2,904 | 1,331 |
| test source files | 47 | 16 | 9 |
| own declared `@Test` methods (as declared in the common brief; [10-TESTING.md](10-TESTING.md) recounts, PREDICTED to pass, none executed) | 344 | 56 | 60 |
| tests run including the shared contract suites (`OrderTownContract` 60 per OrderTown app, `ShipmentContract` 20 for the service) | 404 | 116 | 80 |
| Spring-context test methods among the own tests | 39 (`ModularBehaviourTest` 27, `ModularLabOffTest` 4, `ModularRemoteModeTest` 8) plus the 60 contract tests inherited by `ModularContractTest` | BaselineFlawTest 8 plus the 60 inherited by `BaselineContractTest` (BaselineShapeTest 8 is plain ArchUnit) | `LabModesTest` 8, `LabOffTest` 4 plus the 20 inherited by `ServiceContractTest` |
| ArchUnit test methods | 40 (`ModuleBoundaryTest` 27, `ModuleBoundaryViolationProbeTest` 13) | 8 (`BaselineShapeTest`) | 0 |

Modular main files by package (COUNTED BY READING): `catalog` 4, `ordering` 13, `inventory` 6, `billing` 6, `fulfilment` 14, `shared` 15, `platform` 11, root `OrderTownApplication` 1; total 70. The modular app has more code than the baseline for the same contract because it carries the public APIs (`*Api`, view and command records), the event types and envelope, the bus, the lab tooling and the rule-checked boundaries; at this size structure costs more than it saves (17 section 8 item 1).

Counted dependency facts that bear on change cost (COUNTED BY READING with `grep`): the record `OrderConfirmed` is constructed in 1 main file (`OrderService`) and in 7 test files; the name `OrderConfirmed` is mentioned in 22 files across main and test (some only in comments), because it is the published language that several modules, the shared kernel and the platform consult. In the baseline the name `ShipmentService` is mentioned in 9 files (`FailureSwitch`, `ShipmentController`, `OrderRecord`, `OrderStatus`, `InventoryRepository`, `OrderRepository`, `ShipmentRepository`, `OrderService`, `ShipmentService` itself; the text search includes comments, whereas the Coupling tool strips comments and string literals before it counts references, so its figure will be lower).

## 4. Workload model for a notional shop (ILLUSTRATIVE, ASSUMPTIONS)

The lab has no traffic. To make the capacity questions concrete, assume a fictional shop that the lab's structure could grow into.

| ID | Quantity | Value | Label |
|---|---|---|---|
| W1 | Orders per day | 20,000 | ASSUMPTION |
| W2 | Share of the day's orders in the busiest hour | 10 percent | ASSUMPTION |
| W3 | Peak-minute factor over the busiest-hour average | 3 | ASSUMPTION |
| W4 | Lines per order (mean) | 1.5 | ASSUMPTION |
| W5 | Share of orders cancelled while `CONFIRMED` | 3 percent | ASSUMPTION |
| W6 | Reads (`GET`) per order placed | 10 | ASSUMPTION |

Derived (PREDICTED arithmetic): busiest-hour orders = 20,000 x 0.10 = 2,000, which is 2,000 / 3,600 = 0.556 orders per second; peak-minute rate = 0.556 x 3 = 1.67 orders per second, rounded up to lambda_peak = 2 orders per second for the sections below. Events per successful order = 3 (`OrderConfirmed`, `InvoiceIssued`, `OrderShipped`), per cancelled order = 2 (`OrderConfirmed`, `OrderCancelled`); deliveries per event = 4 (one per subscriber: billing, fulfilment, inventory, ordering). So a successful order is 12 deliveries and a cancelled order is 8. Mean events per order = 0.97 x 3 + 0.03 x 2 = 2.97; mean deliveries per order = 4 x 2.97 = 11.88. Daily events = 20,000 x 2.97 = 59,400; daily deliveries = 237,600.

## 5. Where the serialisation points are (READ FROM THE CODE)

| Point | Where | What it serialises | Held while |
|---|---|---|---|
| bus-wide `ReentrantLock` | `InProcessEventBus.publish`, `redeliver`, `redeliverFailed`, `callExclusively` | every publish and every delivery: two requests never interleave deliveries; the lab also reads or resets consistent state under it | the whole drain: every subscriber for every queued event, including the call to `FulfilmentPort.ship` |
| inventory lock | `InMemoryInventory` (one `synchronized` on one lock object) | every stock read, `reserve`, `commit`, `release` | a few map operations, no I/O |
| per-service `synchronized` | `InvoiceService.issueFor`, `orderCancelled`; subscriber methods in ordering and inventory | one invoice decision at a time | memory operations |
| Tomcat request threads | the servlet container (default pool size UNVERIFIED, commonly 200) | concurrent requests | the request duration |

Reads (`GET /products`, `/orders`, `/stock`, ...) do not take the bus lock in the paths read here (`OrderService.find` and `list` go to the store); a `POST /orders` and a `POST /orders/{id}/cancel` do, and so does `GET /lab/consistency` (it reads under `callExclusively`). PREDICTED; verify on the Mac by timing a `GET` while a slow order is in flight (S07-10 asserts only that the health endpoint still answers in a sequential run).

## 6. The bus lock and the remote call

### 6.1 The model

An order placement holds the bus lock from the first `publish` until the queue is empty. In-process mode, the held work is memory operations: H_local. Remote mode, the held work includes one HTTP call to the fulfilment service (the `InvoiceIssued` delivery to `FulfilmentSubscriber`), so H_remote = H_local + the call duration, and the call duration is bounded by the client timeouts: at most the connect timeout (500 ms) when the host does not answer connections, at most the read timeout (2000 ms) when it accepts and does not answer, roughly the service time when healthy, near zero when it refuses fast (connection refused or an immediate 503). Because the lock serialises orders, the maximum sustainable order rate of ONE monolith process is bounded by 1 / H, and the utilisation of the lock is rho = lambda x H (Little's Law applied to a single server; [../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) heading "Little's Law").

### 6.2 Worked table (ILLUSTRATIVE; every H is an ASSUMPTION except the two timeouts, which are the lab defaults; lambda = 2 orders per second from section 4)

| Case | H (seconds) | Maximum order rate 1 / H | rho = 2 x H | Reading |
|---|---|---|---|---|
| in-process | 0.003 (ASSUMPTION) | 333 per second | 0.006 | the lock is irrelevant at this load |
| remote, service healthy, loopback | 0.015 (ASSUMPTION) | 66.7 per second | 0.03 | still comfortable; the cost is the extra latency, not the capacity |
| remote, service healthy, other zone | 0.060 (ASSUMPTION) | 16.7 per second | 0.12 | comfortable at 2 per second, a hard ceiling at 17 per second per process |
| remote, host does not answer connections (blackholed) | 0.500 (the connect timeout) | 2 per second | 1.00 | saturated: the arrival rate equals the service rate; any burst grows a queue |
| remote, service accepts and never answers (hung, or SLOW mode with `fulfilment.lab.slow-ms` above the read timeout) | 2.000 (the read timeout) | 0.5 per second | 4.00 | overloaded: every order takes 2 seconds in the critical section |
| remote, service refuses fast (FAIL mode answers 503 at once) | 0.015 (ASSUMPTION) | 66.7 per second | 0.03 | cheap failure: the order is `INVOICED` at once, no queue |

The surprising row is the second to last. A slow dependency is worse than a dead one: failing fast costs nothing, hanging costs the full timeout inside a global lock. This is the capacity version of the lesson of S07-10 ("SLOW triggers the bounded timeout"), and the bound it shows (about 2 seconds for the one order that is being timed) is correct but is not the whole story under concurrency (17 section 8 item 17 names the serialisation; item 10 names the missing retry and breaker; the combination is PREDICTED here from reading `InProcessEventBus.publish` and `HttpFulfilmentPort.ship` and is also reported as an additional doubt).

### 6.3 Queue growth and drain time (ILLUSTRATIVE arithmetic for the hung-service row)

With lambda = 2 per second and a service rate of 0.5 per second the backlog grows at 2 - 0.5 = 1.5 requests per second. Each waiting request holds one servlet thread. With a thread pool of 200 (UNVERIFIED default) the pool is exhausted after about 200 / 1.5 = 133 seconds (about 2.2 minutes); after that, new connections wait in the accept backlog or are refused, and endpoints that never touch the lock (reads, health) also stop answering because there is no free thread. The k-th waiting order sees a latency of about k x 2 seconds, so the 100th waiting order would wait 200 seconds, long past any client timeout. After the service recovers, draining the backlog at the healthy rate of 66.7 per second takes B / (66.7 - 2) seconds for a backlog of B requests (B = 200 gives about 3.1 seconds). The same arithmetic is the template of the foundation heading "Queue growth and drain time".

### 6.4 Sensitivity (one input at a time, ILLUSTRATIVE)

| Change | Effect on the ceiling 1 / H | Effect on the thread-exhaustion time (lambda = 2) |
|---|---|---|
| halve the read timeout to 1000 ms (`ordertown.fulfilment.read-timeout-ms=1000`) | 0.5 to 1.0 per second | backlog growth 1.0 per second, exhaustion after about 200 seconds |
| raise the read timeout to 10000 ms (the upper limit `StartupChecks` accepts) | 0.5 to 0.1 per second | backlog growth 1.9 per second, exhaustion after about 105 seconds |
| halve the arrival rate to 1 per second | unchanged | backlog growth 0.5 per second, exhaustion after about 400 seconds |
| two monolith replicas (needs shared state, see section 11) | the ceiling doubles only if each replica has its own lock AND its own store; with in-memory state the replicas disagree | not applicable: the lab has no replicated mode |
| make the remote call asynchronous (an event to a broker) | H returns to about H_local | no thread is held: the effect moves to queue depth and event age |

Mitigations that change the model (none is built): shorter timeouts for the connect and read phases of an idempotent call; a circuit breaker so that a failing service costs nothing after a few failures; a bulkhead (bounded number of concurrent remote calls, immediate failure when full); moving delivery out of the request thread (a worker thread per subscriber or a broker). Each is a Week 09 topic. The measuring experiment is blank in section 12.

## 7. Connection budget between the monolith and the service

`HttpFulfilmentPort` builds one `java.net.http.HttpClient` (HTTP/1.1, no proxy, no redirects, connect timeout 500 ms) and calls `send` synchronously from the thread that holds the bus lock. Because of the lock, ONE monolith process makes at most ONE concurrent call to the service (PREDICTED by reading). So the connection budget from a fleet is: concurrent calls to the service <= number of monolith replicas, and the service's own thread pool is irrelevant at this load ([../../00-foundation/CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) heading "Connection budget across replicas, workers and administrative headroom"). If a later design removes the lock (broker consumers in parallel), the budget becomes replicas x consumer threads and the service's pool and database pool must be sized for it.

## 8. People capacity

### 8.1 Team and change assumptions (ILLUSTRATIVE team, ASSUMPTIONS)

| ID | Quantity | Value | Label |
|---|---|---|---|
| T1 | Engineers on the shop | 6 | ASSUMPTION |
| T2 | Working weeks per year | 46 | ASSUMPTION |
| T3 | Changes to business rules per week | 4 | ASSUMPTION |
| T4 | New subscribers or capabilities per quarter | 1 | ASSUMPTION |
| T5 | Pull requests per engineer per working day | 1 | ASSUMPTION |
| T6 | Median pull request review time (opening to merge) | 0.5 working day | ASSUMPTION |
| T7 | Minutes per file touched in a change (read, edit, adjust the test) | 25 | ASSUMPTION |
| T8 | New hires per year | 2 | ASSUMPTION |

### 8.2 Files touched per change type (PREDICTED by reading the code, not performed; criterion: number of files, NOT defect risk, which is not measured)

| Change | Modular files touched | Baseline files touched | Reading |
|---|---|---|---|
| C1 change the tax rate (18 percent) | 2: `InvoiceService.taxOf` and `InvoiceServicePlainTest`; plus the shared `OrderTownContract` expectations (59000) | 2: `BillingService` and `BillingServicePlainTest`; plus the same contract | no difference: structure does not help a change that lives in one place |
| C2 a second carrier in `LocalFulfilmentPort` | 2: the port class and its plain test | about 3: `ShipmentService`, `ShipmentRecord` if a field is added, the plain test | small difference in files; the modular change cannot leak into another module (MR1, MR3) |
| C3 add a field to `OrderConfirmed` | about 9: the record in `shared`, its one construction site in `OrderService`, 7 test files that construct it (COUNTED), plus the consumers that use the field | about 3: the `OrderService.place` call chain and `BillingService.issueInvoice` signature | the MODULAR change costs MORE: a published-language change touches every constructor call; this is the price of the contract between modules |
| C4 a new subscriber (loyalty points on `OrderShipped`) | about 6: 4 new files (subscriber, service, store, plain test) plus about 2 for the architecture rules and probes (the rules are per module: MR1, MR3, MR5 and a probe) and 0 edits in other modules | about 3: edits to `ShipmentService`, `OrderService` and their tests, and a new failure mode in the order chain (a failing loyalty call becomes 500 `order_failed`) | the modular change is larger in files and safer in blast radius: the bus collects subscribers automatically and isolates their failures (PREDICTED) |
| C5 move fulfilment to a separate service | 1 configuration switch plus a service that already exists (`--fulfilment-mode remote`) | not feasible without first removing the cycles: `ShipmentService` calls back into order classes (PREDICTED by reading the baseline class headers) | the largest structural difference; also the one most affected by the criteria of ADR-016 (do you need it?) |

### 8.3 Time per change (formula and results; ILLUSTRATIVE)

Person-minutes per change = files touched x T7 (25 minutes). C1: 2 x 25 = 50 for both apps. C2: modular 2 x 25 = 50, baseline 3 x 25 = 75. C3: modular 9 x 25 = 225, baseline 3 x 25 = 75. C4: modular 6 x 25 = 150, baseline 3 x 25 = 75. At 4 rule changes per week (T3), a rule change that lives in one place costs about 50 person-minutes either way, so 4 x 46 = 184 changes a year x 50 = 9,200 person-minutes, about 153 person-hours (PREDICTED arithmetic, no structural saving). The structure's claimed benefit is therefore NOT in the cost of a single-place change; it is in the cost of a change that would otherwise ripple (C4 and C5) and in the cost of discovering that something rippled (the build fails in seconds instead of a defect surfacing later), and the lab measures neither. The sign of the verdict flips with the mix of changes: if most changes are C3-like (event contract changes), the baseline is cheaper on this criterion.

### 8.4 Sensitivity: when the verdict flips (one input at a time)

| Input changed | From | To | Effect on the modular-versus-baseline difference |
|---|---|---|---|
| share of changes that are event-contract changes (C3) | 10 percent | 50 percent | the mean extra cost of the modular app per change is share x 150 person-minutes (a C3 change costs 225 - 75 = 150 more): 15 at 10 percent, 75 at 50 percent, so the baseline looks cheaper on the files criterion when the mix is dominated by event-contract changes (ILLUSTRATIVE, other change types ignored) |
| number of subscribers per quarter (T4) | 1 | 6 | the per-module rule overhead (about 2 files each) becomes visible in the quarter; the isolation benefit also grows |
| team size (T1) | 6 | 15 | pairs of engineers editing the same code unit: see 8.5; the benefit of ownership grows with team size |
| minutes per file (T7) | 25 | 40 | every figure scales, the ranking does not change |

### 8.5 Where engineers collide (ILLUSTRATIVE, uniform assignment is an ASSUMPTION and is unrealistic)

Pull requests in flight (Little's Law): arrival rate = 6 engineers x 1 pull request per day = 6 per day; time in system = 0.5 day; in flight = 6 x 0.5 = 3 pull requests open on average (PREDICTED arithmetic; foundation heading "Little's Law"). If each of the 6 engineers works on a random one of 5 modules, the expected number of engineer pairs in the same module is C(6,2) x 1/5 = 15 x 0.2 = 3 pairs; if the same 6 work on the baseline, whose changes concentrate in the order chain (`OrderService.place`), every pair can touch the same class: 15 pairs. The real distribution is far from uniform; the point is the direction of the formula, not the numbers: ownership by module caps the pairs that share a file.

### 8.6 Onboarding (ILLUSTRATIVE)

A new engineer who must change the billing module reads: the six billing files, the shared kernel's event and port types (up to 15 files, about 8 of which matter for billing), and the module map: about 21 files at most, bounded by the module rule (PREDICTED). In the baseline there is no bound by construction, but the whole codebase is 37 main files, so reading everything is feasible; the bound matters only as the code grows (section 11). Month-one measure to record: time to first merged pull request per hire, blank in section 12.

## 9. Test-suite time (ILLUSTRATIVE; every parameter is an ASSUMPTION and none was measured)

Declared test counts (section 3): modular 344 own plus 60 inherited contract tests. By kind: Spring-context tests 39 own plus 60 inherited; ArchUnit tests 40; the rest (344 - 39 - 40 = 265) run without a Spring context (they include the 20 tests of `HttpFulfilmentPortAdapterTest` that use a fake JDK `HttpServer`).

| Parameter | Value | Label |
|---|---|---|
| P1 mean time of a test without Spring | 5 ms | ASSUMPTION |
| P2 time to start one Spring context | 8 s | ASSUMPTION |
| P3 distinct Spring contexts in the modular tests (`ModularBehaviourTest`, `ModularLabOffTest`, `ModularRemoteModeTest`, `ModularContractTest`; different properties mean different contexts) | up to 4 | ASSUMPTION from the test class list (different properties mean different contexts); the annotations were not analysed for each class, verify on the Mac |
| P4 mean time of a Spring HTTP test method | 30 ms | ASSUMPTION |
| P5 time to import the production classes for ArchUnit | 3 s per import | ASSUMPTION; whether each test imports again or shares one import was not analysed |
| P6 Maven and JVM start, test compilation | 10 s | ASSUMPTION |

Model: time = P6 + 265 x P1 + P3 x P2 + (39 + 60) x P4 + (imports) x P5. With one shared import per ArchUnit class (2 imports): 10 + 1.3 + 32 + 3.0 + 6 = about 52 seconds (ILLUSTRATIVE). If each of the 40 ArchUnit tests imports the classes again: 10 + 1.3 + 32 + 3.0 + 120 = about 166 seconds, which would make the architecture tests the slowest part of the build and a reason to share the import. Whichever it is, the fast tests (265 plain, 1.3 seconds) are the developer's inner loop; the rest belongs to the pipeline (FF-01..FF-03 of [15-LEADERSHIP.md](15-LEADERSHIP.md)). The scenarios (`S07-01..S07-12`, 713 assertions) are a separate, slower tier that starts JVMs: S07-12 alone is estimated by its own header at 2 to 5 minutes and S07-10 at 1 to 2 minutes (ESTIMATE from the scenario headers).

## 10. Memory and state growth (ILLUSTRATIVE, ESTIMATE)

| Item | Bound | Source |
|---|---|---|
| heap of each JVM started by `scripts/start.sh` | `-Xmx256m` by default (`OT_HEAP`, flag `--heap`) | `env.example`, `start.sh` |
| `EventLog` | at most 1000 envelopes (`EventLog.MAX_EVENTS`); older events are dropped and `redeliver?eventId=` answers 404 `event_not_found` for them | code |
| orders, invoices, shipments, remembered order lines, processed-event id sets of the subscribers | unbounded: no eviction was found while reading the stores and the subscribers' sets (verify on the Mac) | code, by reading |
| state after a restart | empty: everything is lost (17 section 8 item 2) | design |

Per-order memory (ESTIMATE, unmeasured, uncertain by a factor of two): order with 1.5 lines about 0.6 KB, invoice about 0.3 KB, shipment about 0.3 KB, remembered lines about 0.2 KB, processed event ids (about 8 set entries per successful order at about 90 bytes each) about 0.7 KB; total about 2.1 KB, rounded to 2.5 KB. If half of the 256 MB heap is available for this state (ASSUMPTION), the lab app could hold about 128 MB / 2.5 KB = about 51,000 orders (ILLUSTRATIVE arithmetic), which is about 2.5 days at the 20,000 orders per day of section 4. The conclusion is not a sizing: it is that the lab app is a lab, a system of record needs a database (ADR-015), and the redelivery window (1000 events, which is about 333 successful orders at 3 events each) is much smaller than the order history.

## 11. Scaling stages for the shop (ILLUSTRATIVE; each stage names the first thing that breaks)

| Stage | Shape | First thing that breaks | Next move |
|---|---|---|---|
| 0 | the lab: one JVM, memory state, in-process bus | restart loses everything; no authentication | a database per module schema (ADR-015) |
| 1 | one JVM, database with a schema per module, same in-process bus | the transaction boundary between the order insert and the publish (lost event, 17 section 8 item 3) | the outbox and a relay |
| 2 | two or more monolith replicas, shared database, outbox, in-process bus per replica | the bus lock is per process: it no longer serialises across replicas, so the inventory invariant must be enforced by the database (a conditional update or a lock), not by the in-memory lock | per-product reservation in the database (Week 03 teaches the technique) |
| 3 | broker between modules, parallel consumers | per-order ordering and duplicate delivery (defect 18) | ordering key by `orderId`, version check in consumers |
| 4 | `fulfilment` extracted with its own database | timeouts, retries, circuit breaker, contract evolution between two release cadences | consumer-driven or registry-checked contracts; alarms on event age |
| 5 | further extraction by ADR-016 criteria | operational cost of many services | platform capability, Weeks 09 and 24 |

## 12. Blank templates for the day someone measures

### 12.1 Run header

| Field | Value |
|---|---|
| Date and time (UTC) | |
| Machine, OS, JDK (`java -version`) | |
| Commit or archive id of week-07 | |
| Maven, ArchUnit, Spring Boot versions as resolved | |
| Heap (`--heap`) and any JVM flags | |
| Apps running (ports) and fulfilment mode | |
| Lab flag state | |

### 12.2 The bus lock and the remote call (experiment: sequential background orders with a timed concurrent probe)

Procedure outline (verify on the Mac; `scripts/` does not contain a load tool for this week, so the procedure uses the same `curl` pattern as 18 section "CMP-08"): start the service and the modular app in remote mode with the lab on; set the service to `SLOW` (`POST /lab/mode?name=SLOW` with the header `X-OrderTown-Lab: 1`); place one order in the background; while it is in flight, time a second `POST /api/v1/orders`, a `GET /api/v1/orders` and a `GET /actuator/health`; restore the mode with `NORMAL`. PREDICTED: the second POST waits for the first (latency about two read timeouts), the two GETs answer at once.

| Probe | Predicted | Observed latency (s) | Status |
|---|---|---|---|
| second `POST /orders` while the first is in the remote call | about 2 to 4 s | | |
| `GET /api/v1/orders` while the first is in the remote call | immediate (small fraction of a second) | | |
| `GET /actuator/health` while the first is in the remote call | immediate | | |
| `GET /lab/consistency` while the first is in the remote call | waits for the lock (about 2 s) | | |

### 12.3 Results of a timed run

| Run | Mode | Orders | Median s | Largest s | Failures | Notes |
|---|---|---|---|---|---|---|
| 1 | in-process | | | | | |
| 2 | remote, NORMAL | | | | | |
| 3 | remote, FAIL | | | | | |
| 4 | remote, SLOW | | | | | |

### 12.4 Before and after (for a mitigation such as a shorter read timeout)

| Change | Ceiling 1/H before | Ceiling after | Thread exhaustion time before | after | Observed |
|---|---|---|---|---|---|
| read timeout 2000 ms to 1000 ms | 0.5 per second (PREDICTED) | 1.0 per second (PREDICTED) | about 133 s at lambda 2 | about 200 s | |

### 12.5 People measures to record

| Measure | Source | Value |
|---|---|---|
| pull requests per week touching more than one module | repository history | |
| defects per quarter that crossed a module boundary | issue tracker | |
| time to first merged pull request per hire | onboarding log | |
| median time from pull request open to merge | repository history | |
| default test stage duration | CI | |

## 13. Cost model structure (units only, no prices)

No price appears here. The quantity drivers come from the assumptions of section 4; fill each unit price from the provider's current price list on the day of the estimate and mark the total ESTIMATE. The full worksheet with the lines is in [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md) section "Cost worksheet (structure only; no prices)".

| Unit | Quantity driver | Value from section 4 (ILLUSTRATIVE) |
|---|---|---|
| orders per month | W1 x 30 | 600,000 |
| events published per month | 2.97 x orders | 1,782,000 |
| event deliveries per month | 4 x events | 7,128,000 |
| remote calls to the fulfilment service per month (if extracted) | one per successful order | about 582,000 (0.97 x 600,000) |
| stored orders (growth) | orders per month | 600,000 per month, about 2.5 KB each (ESTIMATE) = about 1.5 GB per month before indexes |
| engineers | T1 | 6 |

## 14. Assumption register

| ID | Assumption | Where used | How to replace it with a measurement |
|---|---|---|---|
| W1..W6 | order volume, peak shape, lines, cancels, reads | sections 4, 6, 13 | take them from real traffic logs |
| H_local, H_remote | hold time of the bus lock | section 6 | time many orders with the in-process and the remote adapter (12.3) |
| thread pool size 200 | thread exhaustion time | 6.3 | read the Tomcat setting of the running app (verify on the Mac) |
| T1..T8 | team and change rates | section 8 | count from the repository history |
| P1..P6 | test-time parameters | section 9 | read the surefire report times of a real `mvn test` |
| 2.5 KB per order | memory model | section 10 | take a heap histogram after a known number of orders (`jcmd <pid> GC.class_histogram`, verify on the Mac; a heap dump may contain the environment, none holds a secret in this week) |

