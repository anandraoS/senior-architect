# 05 - Study Notes (Week 07, OrderTown Modular Shop)

Status: GENERATED / NOT EXECUTED. Nothing in this document was compiled, started, tested or measured. Every number is labelled PREDICTED (derived from stated assumptions or from reading the
code), ILLUSTRATIVE (a worked example), ASSUMPTION, ESTIMATE or UNVERIFIED. There are no measurements anywhere in this document, and the measurement tables are BLANK. Wherever a sentence depends on
Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3, ArchUnit 1.4.1, the `build-helper-maven-plugin`, Maven resolution or the macOS tools it is marked "verify on the Mac" and points at a check id
(C-01 .. C-20, defined in [17-VERIFICATION.md](17-VERIFICATION.md)). Tests named here are PREDICTED to pass; none was executed. No sentence says that the modular design is better, faster or simpler
without a stated criterion, and none claims a throughput or latency difference between the modular app and the baseline; the remote fulfilment mode adds a network call (PREDICTED direction, blank
measurement table).

These notes are for revision. They do not repeat the diagrams of [03-ARCHITECTURE.md](03-ARCHITECTURE.md), the long-form theory of [04-CONCEPTS.md](04-CONCEPTS.md) or the file-by-file tour of
[06-CODE-WALKTHROUGH.md](06-CODE-WALKTHROUGH.md). They give compact mental models with kid-friendly analogies, cheat sheets, decision tables, formulas you can recompute by hand, worked examples at
three difficulty tiers (beginner, intermediate, advanced; three of each), a review checklist, anti-patterns, a failure-mode cheat sheet, common mistakes, one-page summaries, a revision summary and a
glossary. Pattern and style catalogues live in [ARCHITECTURE_CATALOG.md](../../00-foundation/ARCHITECTURE_CATALOG.md); technology choices in
[TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md); the ADR index is [adr/README.md](adr/README.md).

Contents: 1 Mental models, 2 Cheat sheets, 3 Decision tables, 4 Formulas and invariants, 5 Worked examples (5.1 beginner, 5.2 intermediate, 5.3 advanced), 6 Architecture review checklist,
7 Anti-patterns, 8 Failure-mode cheat sheet, 9 Common mistakes, 10 One-page summaries, 11 What this week does not teach, 12 Revision summary, 13 Glossary.

Fixed facts used everywhere (read from the code and the brief): three independent Spring Boot applications on 127.0.0.1, ports 20701 modular, 20702 baseline, 20703 fulfilment service; no database,
no Docker, no Compose, no secret of any kind; five modules (catalog, ordering, inventory, billing, fulfilment) plus `shared` (kernel) and `platform` (composition root); fixture `P1` "Notebook"
25000 stock 5, `P2` "Desk Lamp" 120000 stock 1, customer `C-100`; money is `long` minor units; tax = `(subtotal*18+50)/100`; standard order 2 x `P1`: order total 50000, tax 9000, invoice `INV-000001`
total 59000, shipment `SHP-000001` tracking `TRK-000001`, final state `SHIPPED`, stock on hand 3 reserved 0 available 3; on a fresh reset the events are `EVT-000001` `OrderConfirmed`, `EVT-000002`
`InvoiceIssued`, `EVT-000003` `OrderShipped`, each with 4 delivery records; `POST /lab/redeliver` answers `deliveries` 4. Everything is fictional.

---

## 1. Mental models

### 1.1 Three ways to cut a shop: halls by job, shops with back rooms, shops in other towns

Layered (and the baseline): one hall of cashiers, one of stackers, one of drivers; every order walks through every hall. Modular monolith: five shops in one mall, each with a front counter (public API) and a
staff-only back room (`internal`), talking by notes on a notice board. Microservices: the same shops in different towns; the notes become letters and the post can be late or lose a letter.

### 1.2 The shop front is a promise, the back room is a choice

The public API (root package) is what the module promises; `internal` is how it keeps the promise today. MR1 is the locked door, MR5 is "the sign on the front must not name a back-room shelf", MR8 is "the
delivery hatch (HTTP) is in the back room too".

### 1.3 The shared kernel is the poster every shop agrees on

Words on one poster (events, error kinds, the stock line) hang in every shop. Keep the poster small. A word added to the poster changes every shop's wall.

### 1.4 The bus is a caretaker with a queue

One caretaker at a time (bus-wide lock), notes in order (FIFO), a locked door is recorded and skipped (isolated delivery), and the caretaker can re-walk a note round the shops on request (redelivery).

### 1.5 Idempotency is the lift button; the two keys are the ticket and the state

Pressing again changes nothing. Key one: have I handled this ticket (event id)? Key two: is the thing still in a state where this makes sense (order state, reservation state)? Write the ticket down only AFTER
the work is done.

### 1.6 The state machine is a board game path

CONFIRMED to INVOICED to SHIPPED, or CONFIRMED to CANCELLED. No going back. One table (`OrderStatus.canMoveTo`) answers every "may I?".

### 1.7 The reservation is the baker's bag: all cupcakes or none

Check every line first, then apply, under one lock. `0 <= reserved <= onHand` is the rule that must always hold.

### 1.8 Eventual consistency is the register tidied after the bell

Late is fine (`stuckOrders`), wrong is not (`violations`). The report tells the two apart.

### 1.9 The extraction is moving the delivery bay to another town behind the same window

The window is `FulfilmentPort`. The new problems are the road (latency), the closed shop (503), the silent shop (timeout). Posting the same letter twice must be harmless (idempotent per order id).

### 1.10 A fitness function is a guard at the door; a probe is the friend you send in without a pass

A guard never tested may be asleep (a rule over an empty selection passes). A coupling metric counts wires crossing walls; it does not say which house is nicer.

### 1.11 The lab is a magnifying glass, not a race

The modular app and the baseline answer the same contract, so the lab compares structure (edges, cycles, internal references) and failure behaviour (500 versus a healable 201). It claims no speed
difference. Every number that would need a stopwatch is BLANK.

---

## 2. Cheat sheets

### 2.1 HTTP contract in one table (modular 20701 and baseline 20702; base path `/api/v1`)

| Method and path | Success | Failures |
|---|---|---|
| `GET /products`, `GET /products/{id}` | 200 `{"products":[{"id","name","priceMinor","currency":"INR"}]}` by id; one object | 404 `product_not_found` (also for a malformed id) |
| `GET /stock`, `GET /stock/{productId}` | 200 `{"stock":[{"productId","onHand","reserved","available"}]}`; one object | 404 `product_not_found` |
| `POST /orders` `{"customerId","lines":[{"productId","quantity"}]}` | 201 order, taken AFTER synchronous event delivery (normally `SHIPPED`; `CONFIRMED` or `INVOICED` when a listener failed) | 415 `unsupported_media_type`; 400 `invalid_request`; 422 `invalid_lines` (none, more than 5, a product twice); 422 `invalid_quantity` (below 1 or above 100); 404 `product_not_found`; 422 `insufficient_stock` (first failing line, nothing reserved) |
| `GET /orders/{id}`, `GET /orders` | 200 order; `{"orders":[...]}` by orderId | 404 `order_not_found` (also for a malformed id) |
| `POST /orders/{id}/cancel` (no body) | 200 order `CANCELLED`, stock released | 404 `order_not_found`; 409 `invalid_transition` (not `CONFIRMED`) |
| `GET /invoices`, `GET /invoices/{orderId}` | 200 | 404 `invoice_not_found` |
| `GET /shipments`, `GET /shipments/{orderId}` | 200 | 404 `shipment_not_found` |
| `GET /actuator/health` | 200 `{"status":"UP"}` | |

Order of checks of `POST /orders`: media type, JSON shape and id patterns (`invalid_request`), `invalid_lines`, `invalid_quantity` (first bad line decides), product existence (line order), stock (all or
nothing). Error body for every failure: `{"status":422,"error":"insufficient_stock","message":"..."}` (exactly these three fields, in this order; tests compare status and `error` only). Unknown path 404
`not_found`; wrong method 405 `method_not_allowed`; any unexpected exception 500 `internal_error`. Field orders (not alphabetical): order `orderId, customerId, status, lines(productId, quantity, unitPriceMinor,
lineTotalMinor), totalMinor, currency, createdAt`; invoice `invoiceId, orderId, subtotalMinor, taxMinor, totalMinor, currency, issuedAt`; shipment `shipmentId, orderId, carrier, trackingCode, status, shippedAt`.
Timestamps are UTC ISO-8601 with `Z`, seconds. The JSON is read strictly (malformed, trailing tokens, unknown or duplicate properties, wrong types, a missing field, a non-integral or out-of-int-range number, an id
that fails its regex all give 400 `invalid_request`).

Fulfilment service (20703): `POST /api/v1/shipments` `{"orderId","lines"}` 201 (new), 200 with header `Idempotent-Replay: true` (same order, same lines), 409 `shipment_conflict` (same order, other lines), 415, 400
`invalid_request`, 422 `invalid_lines` (no `invalid_quantity` here); `GET /api/v1/shipments/{orderId}` 200 or 404 `shipment_not_found`; `GET /actuator/health`.

### 2.2 Module map and allowed edges (who may import whom)

| From | May use | Never |
|---|---|---|
| `ordering` | `catalog` API, `inventory` API, `shared` | billing, fulfilment, platform, any `internal` of another module |
| `catalog`, `inventory`, `billing`, `fulfilment` | `shared` | every other module, platform |
| `shared` | nothing (outside `shared.web`: no Spring, Jackson 3, Jakarta) | any module, platform |
| `platform` (composition root) | every module API, `shared` | any `internal` package |
| a module's own API package | `shared`, the same module's other API types | its own `internal` (MR5) |

Only two synchronous calls cross a module boundary: `CatalogApi.find` (price) and `InventoryApi.reserve` (stock). Everything after `OrderConfirmed` is an event. `java.net.http` appears only in
`fulfilment.internal.remote` (MR6). `@RestController` classes live in `..internal.web..` or `..platform.web..` (MR8).

### 2.3 Who handles which event (the delivery matrix; subscribers are sorted by name)

| Event (published by) | billing | fulfilment | inventory | ordering |
|---|---|---|---|---|
| `OrderConfirmed` (ordering, `place`) | issue the invoice unless id processed, invoice exists or order cancelled; publish `InvoiceIssued` | remember the lines | ignore (not its type) | ignore (not its type) |
| `OrderCancelled` (ordering, `cancel`) | remember the order as cancelled | remember the order as cancelled | release the reservation (`reserved -= q`) | ignore (not its type) |
| `InvoiceIssued` (billing) | ignore | ship through `FulfilmentPort` unless processed, cancelled or already shipped; publish `OrderShipped` | ignore | apply `INVOICED` |
| `OrderShipped` (fulfilment) | ignore | ignore (its own output) | commit the reservation (`onHand -= q`, `reserved -= q`) | apply `SHIPPED` |

A subscriber with a name on the armed `FailureSwitch` throws BEFORE its code runs, so nothing of the event is remembered; the delivery is recorded `FAILED` with the exception class name only.

### 2.4 The 21 rule factories of `ArchitectureRules` (each its own test in `ModuleBoundaryTest`; PREDICTED to pass)

| Group | Factories | Statement |
|---|---|---|
| MR1 (5) | `mr1CatalogInternalIsPrivate`, `mr1OrderingInternalIsPrivate`, `mr1InventoryInternalIsPrivate`, `mr1BillingInternalIsPrivate`, `mr1FulfilmentInternalIsPrivate` | nobody outside module `m` uses `m.internal..` |
| MR2 (1) | `mr2TopLevelSlicesAreFreeOfCycles` | modules, `shared` and `platform` form no cycle |
| MR3 (6) | `mr3CatalogDependsOnSharedOnly`, `mr3InventoryDependsOnSharedOnly`, `mr3BillingDependsOnSharedOnly`, `mr3FulfilmentDependsOnSharedOnly`, `mr3OrderingDependsOnCatalogInventoryAndSharedOnly`, `mr3SharedKernelDependsOnNoModule` | only the declared edges |
| MR4 (1) | `mr4SharedKernelIsFrameworkFree` | no `org.springframework`, `tools.jackson`, `jakarta` in `shared` outside `shared.web` |
| MR5 (5) | `mr5CatalogApi...`, `mr5OrderingApi...`, `mr5InventoryApi...`, `mr5BillingApi...`, `mr5FulfilmentApiDoesNotDependOnItsInternal` | an API does not expose its own internal |
| MR6 (1) | `mr6HttpClientOnlyInTheRemoteAdapter` | `java.net.http` only in `fulfilment.internal.remote` |
| MR7 (1) | `mr7ModulesDoNotDependOnThePlatform` | modules never depend on `platform` |
| MR8 (1) | `mr8RestControllersLiveInWebPackages` | controllers in `internal.web` or `platform.web` |

5 + 1 + 6 + 1 + 5 + 1 + 1 + 1 = 21 factories; `ModuleBoundaryTest` adds 6 guard tests (non-empty production import and no probe in it; every module has API and internal classes; every slice and the platform exist; the kernel and
`shared.web` both exist; controllers exist; the remote adapter exists and really uses the HTTP client): 27 declared tests.

### 2.5 The seven probes and what must reject them (`ModuleBoundaryViolationProbeTest`, 13 declared tests)

| Probe | Rejected by |
|---|---|
| `billing.internal.probe.BillingTouchesOrderingInternal` | MR1 (ordering), MR3 (billing) |
| `catalog.probe.CatalogDependsOnOrdering` | MR2, MR3 (catalog); MR1 accepts it (public API use) |
| `shared.probe.SharedKernelUsesSpring` | MR4 |
| `ordering.probe.OrderingApiLeaksInternal` | MR5 (ordering) |
| `ordering.probe.OrderingUsesHttpClient` | MR6 |
| `inventory.probe.InventoryDependsOnPlatform` | MR7, MR3 (inventory) |
| `fulfilment.probe.FulfilmentDependsOnBilling` | MR3 (fulfilment) |

Plus the control test (every rule passes on production without a probe) and the isolation test (no probe is in the production import): 2 + 11 = 13.

### 2.6 Coupling tool keys (reference metrics use MAIN sources only; PREDICTED values are hand estimates, UNVERIFIED; the measured column is BLANK)

| Key | Meaning | PREDICTED modular | PREDICTED baseline | Measured |
|---|---|---|---|---|
| `classes` | top-level classes in `src/main/java` | about 70 | about 37 | |
| `areas_with_classes` | business areas owning a class | 5 | 5 | |
| `area_edges` | distinct directed area pairs with a reference (`other` excluded) | 2 | about 8 | |
| `bidirectional_area_pairs` | pairs with edges both ways | 0 | about 3 | |
| `area_cycles` | strongly connected components with more than one area | 0 | 1 | |
| `fan_out_max` | most distinct classes of other areas referenced by one class | about 3 | about 7 | |
| `fan_out_avg_x100` | average of that number x 100 (integer) | not estimated | not estimated | |
| `cross_area_internal_refs` | references into another module's `internal` (package style) or to another area's `Repository` or `Record` (name style) | 0 | about 13 | |
| `main_files`, `main_lines` | size of the main sources | about 70 files | about 37 files | |
| `test_files`, `test_methods`, `tests_plain`, `tests_with_spring` | test inventory (`@Test` annotations counted) | not estimated | not estimated | |

Style: modular `package`, baseline `name`. The tool strips comments and strings, never writes files, makes no verdict; exit 0 ran, 1 unreadable source, 2 usage error (ADR-014, known defect 14).

### 2.7 Commands (working directory `week-07`; every one is "verify on the Mac"; paths with spaces must be quoted)

```bash
# working directory: week-07
bash scripts/build.sh all                       # three independent Maven builds (tests are not compiled here)
bash scripts/start.sh --app modular --lab       # 20701, in-process fulfilment
bash scripts/start.sh --app baseline --lab      # 20702
bash scripts/start.sh --app fulfilment --lab    # 20703, the extracted service
bash scripts/start.sh --app modular --lab --fulfilment-mode remote   # modular calls the service (default URL http://127.0.0.1:20703)
bash scripts/health.sh all                      # app=<n> port=<p> status=UP|DOWN mode=<..> lab=<..>
bash scripts/reset.sh all                       # POST /lab/reset with the lab header
bash scripts/test.sh modular --tests '*PlainTest'
bash scripts/test.sh modular --tests ModuleBoundaryTest
bash scripts/test.sh modular --tests ModuleBoundaryViolationProbeTest
bash scripts/compare.sh --format table          # Coupling tool on modular (package) and baseline (name)
bash scripts/run-scenario.sh S07-06             # one scenario; "all" runs S07-01..S07-12
bash scripts/stop.sh all
```

Lab endpoints (flag on, `Host` `127.0.0.1:<port>` or `localhost:<port>`, POST with header `X-OrderTown-Lab: 1`): `POST /lab/reset`, `POST /lab/fail?listener=billing|fulfilment|inventory|ordering|none`,
`POST /lab/redeliver?eventId=EVT-000001`, `POST /lab/redeliver-failed`, `GET /lab/events`, `GET /lab/info`, `GET /lab/consistency`; on the service `POST /lab/mode?name=NORMAL|FAIL|SLOW|EVOLVED`.
Guard order: flag off gives 404 `not_found` BEFORE anything else; then wrong Host 403 `forbidden_host`; then POST without the header 400 `lab_header_required`. The baseline accepts only `billing`, `fulfilment` and `none`
for `fail` (400 `invalid_request` otherwise) and answers 404 `not_found` to the redelivery and events endpoints.

### 2.8 Scenarios and assertion counts (from the headers; recount from the files; total 713)

| ID | What it proves | Assertions | Apps |
|---|---|---|---|
| S07-01 | the standard order on both apps: `SHIPPED`, 50000, invoice 59000, `SHP-000001`, stock 3/0/3, consistent | 50 | modular, baseline |
| S07-02 | validation and error parity, error body shape, lab guard | 294 | modular, baseline |
| S07-03 | inventory invariant: rejection reserves nothing, all-or-nothing, a race for the last unit | 54 | modular, baseline |
| S07-04 | lifecycle: cancel of `SHIPPED` 409, cancel twice, unknown 404, cancel releases stock | 52 | modular, baseline |
| S07-05 | module rules pass and every probe is caught (`mvn`) | 10 | needs Maven |
| S07-06 | duplicate events do not duplicate the invoice | 31 | modular |
| S07-07 | listener failure heals by redelivery; the baseline stays stuck | 50 | modular, baseline |
| S07-08 | cancelled order and late events (Part A safe, Part B the hazard, known defect 18) | 35 | modular |
| S07-09 | remote mode equals in-process mode, field by field | 30 | modular, service |
| S07-10 | FAIL and SLOW service, bounded time, recovery without a duplicate | 37 | modular, service |
| S07-11 | contract evolution: extra field tolerated and not leaked | 17 | modular, service |
| S07-12 | Coupling directions, startup refusals, lab off 404, lab guard | 53 | needs Java |

### 2.9 Test counts (reviewer recount, PREDICTED to pass, none executed; [10 Testing](10-TESTING.md) recounts them)

Own declared `@Test` methods: modular 344, baseline 56, fulfilment service 60, total 460. The shared suites sit once under `contract/`: `OrderTownContract` 60 (run in modular AND in baseline), `ShipmentContract`
20 (run in the service). Counting the suites where they run: modular 344 + 60 = 404, baseline 56 + 60 = 116, service 60 + 20 = 80; the three sum to 600 declared test executions (460 own + 60 + 60 + 20). Counting each contract suite once
gives 540. Do not quote a figure without saying which of the three you mean (own 460, once-each 540, as-run 600); [10 Testing](10-TESTING.md) and [17 Verification](17-VERIFICATION.md) recount from the files, and all of
them are PREDICTED to pass, none executed. There is no database, so nothing is skipped for lack of one.

### 2.10 Properties that matter (modular `application.properties`; the service has its own)

| Property | Default | Notes |
|---|---|---|
| `server.address` | `127.0.0.1` | `StartupChecks` refuses anything else (a missing value would bind every interface and is refused too) |
| `server.port` | 20701 (modular), 20702 (baseline), 20703 (service) | fixed by the scripts; there is no `--port` |
| `ordertown.lab.enabled` (service: `fulfilment.lab.enabled`) | `false` | on enables `/lab/**` behind the guard; off gives 404 `not_found` |
| `ordertown.fulfilment.mode` | `in-process` | `remote` swaps `LocalFulfilmentPort` for `HttpFulfilmentPort`; anything else is refused at startup, naming the property |
| `ordertown.fulfilment.url` | `http://127.0.0.1:20703` | read only in remote mode; must be `http://127.0.0.1:<port>` or `http://localhost:<port>`, no user info, no path beyond `/`, no query |
| `ordertown.fulfilment.connect-timeout-ms` | 500 | must be 100..10000 |
| `ordertown.fulfilment.read-timeout-ms` | 2000 | the request timeout of the client; must be 100..10000 |
| `fulfilment.lab.slow-ms` (service) | 4000 | range 100..30000; the delay of `SLOW` mode |
| `OT_HEAP` (env or `.env`, the only key the scripts read) | `256m` | `--heap` wins; no secret exists |

`StartupChecks` in the modular app is a `BeanFactoryPostProcessor`: it reads the Environment before any other bean exists, so a bad mode or timeout is refused with a message that names the property. (A normal bean would be created after the
`billing` and `fulfilment` beans, and the wiring would fail first with an anonymous missing-bean error.) The baseline and the service use `InitializingBean` checks. All UNVERIFIED until run (verify on the Mac).

---

## 3. Decision tables

### 3.1 Which structure, given the situation (criterion first; PREDICTED direction, not a verdict)

| Situation | Criterion | PREDICTED direction | Would be wrong when |
|---|---|---|---|
| One small team, a handful of simple screens | cost of structure | a layered app costs less than a modular monolith (known defect 1) | the code will grow fast and cross-module changes are already painful |
| One team, several business capabilities that change independently | files touched per business change | modular touches fewer modules than a tangled layered app | the capabilities share a lot of mutable state |
| Two teams collide on one capability and need different release cadence | merge conflicts, release lead time | extracting that capability behind a port helps | the capability cannot be isolated (hidden shared state) |
| One capability needs different scaling or hardware | measured load per capability | extract that one (capacity model: Week 15) | the load is similar everywhere |
| A dependency is slow or unreliable | failure isolation | a timeout, a bounded call and a recoverable `FAILED` delivery contain it | the caller cannot tolerate a late result |
| You need to prove a boundary holds | enforcement | rules as tests plus probes | the team does not run the tests |

### 3.2 Where does a change go?

| Change | Goes in | Rule that protects it |
|---|---|---|
| Tax rate | `billing.internal.InvoiceService.taxOf` (and the pinned numbers in the contract and scenarios) | none needed; contract fixes 59000 |
| A new field on `OrderConfirmed` | `shared.OrderConfirmed` plus every subscriber that reads it | MR4 keeps the kernel framework-free |
| A new module that reacts to shipping | new package with an `EventSubscriber` bean; extend `ArchitectureRules` | MR1..MR8 extended for the new module |
| A second synchronous module call | do NOT; first ask whether an event or carried data will do; else an ADR plus a rule change | MR3 fails until you decide |
| A new remote dependency | one adapter behind a port in one `internal.remote` package, bounded timeouts, idempotent operation | MR6, `StartupChecks` ranges |
| A new lab endpoint | `platform.web.LabController`, behind the guard | `LabGuardFilter`, MR8 |

### 3.3 Which test, for which question

| Question | Instrument |
|---|---|
| Does the HTTP behaviour match the contract on both apps? | `OrderTownContract` (60) via `ModularContractTest` and `BaselineContractTest`; scenarios S07-01 to S07-04 |
| Does a rule hold, and can it fail? | `ModuleBoundaryTest` (27), `ModuleBoundaryViolationProbeTest` (13), S07-05 |
| Does the bus isolate, order and redeliver? | `InProcessEventBusPlainTest` (14), `ModularBehaviourTest` (27), S07-06 to S07-08 |
| Is the consumer idempotent? | `BillingSubscriberPlainTest`, `InventorySubscriberPlainTest`, `OrderSubscriberPlainTest`, `FulfilmentSubscriberPlainTest`; S07-06 |
| Is the remote client bounded and tolerant? | `HttpFulfilmentPortAdapterTest` (20, fake JDK `HttpServer`), `ModularRemoteModeTest` (8), S07-10, S07-11 |
| Does the service honour its contract? | `ShipmentContract` (20) via `ServiceContractTest`, `LabModesTest` (8) |
| Is the baseline really tangled? | `BaselineShapeTest` (8), `BaselineFlawTest` (8), the Coupling tool, S07-12 |
| Does the lab guard work? | `LabGuardPlainTest` (9 in the service; the modular guard has its own plain test), `ModularLabOffTest` (4), S07-02, S07-12 |

### 3.4 When NOT to use each idea (one line each)

- Module boundaries by package: when a compiler-enforced boundary (separate Maven module or JPMS) matters more than a test failure can protect.
- Events between modules: when two modules always change together and a method call is clearer.
- The in-process bus: when you need durability, back-pressure or parallelism (there is no outbox here).
- Idempotent consumers with an id set: when the effect is naturally idempotent (setting a state).
- A shared kernel: when it would carry services or grow past values and ports.
- Extraction to a service: when no measured criterion (scale, cadence, failure isolation) demands it.
- A tolerant reader: when there is no contract test that fails on a REMOVED field.
- ArchUnit rules: when nobody runs them or the messages cannot be read.
- The Coupling tool: as a score to optimise.

---

## 4. Formulas and invariants (recompute by hand)

| Quantity | Formula | Standard order result |
|---|---|---|
| line total | `quantity * unitPriceMinor` (`Math.multiplyExact`) | 2 x 25000 = 50000 |
| order total | sum of line totals, no tax | 50000 |
| tax | `(subtotal * 18 + 50) / 100`, integer division | `(900000 + 50) / 100` = 9000 |
| invoice total | `subtotal + tax` | 59000 |
| available | `onHand - reserved` | before: 5 - 0 = 5; reserved: 5 - 2 = 3; shipped: 3 - 0 = 3 |
| inventory invariant | `0 <= reserved <= onHand` and `available = onHand - reserved` for every product, at every moment | holds after each step |
| reserved(product) | quantity of that product in orders `CONFIRMED` or `INVOICED` | 0 after shipping |
| onHand(product) | initial stock minus the quantity in orders `SHIPPED` | 5 - 2 = 3 |
| events of one order | 3 (`OrderConfirmed`, `InvoiceIssued`, `OrderShipped`) | `EVT-000001..3` |
| delivery records | events x subscribers | 3 x 4 = 12; `redeliver` answers `deliveries` 4 |
| ids | `ORD-%06d`, `INV-%06d`, `SHP-%06d`, `EVT-%06d`, tracking `TRK-` + the six digits of the shipment id | `ORD-000001`, `INV-000001`, `SHP-000001`, `TRK-000001` |
| remote worst case of one attempt | about connect timeout + request timeout (ESTIMATE) | 500 + 2000 = 2500 ms |
| fan-out average x 100 | sum of fan-outs of business-area classes x 100 / their count (integer) | see worked example 5.2 |
| rule factories | 5 + 1 + 6 + 1 + 5 + 1 + 1 + 1 | 21; tests 21 + 6 guards = 27 |
| scenario assertions | sum of S07-01..S07-12 | 713 |

A rejected order may burn an order id (modular), so never assert "the next id" after a rejection (known defects 16 and 19).

---

## 5. Worked examples

### 5.1 Beginner

**B-1. The money by hand (ILLUSTRATIVE).** An order has 3 x `P1` (25000) and 1 x `P2` (120000). Line totals 75000 and 120000; order total 195000; tax `(195000*18+50)/100 = (3510000+50)/100 = 35100` (integer division of 3510050 by 100); invoice total 195000 + 35100 = 230100.
But `P2` has stock 1 and `P1` stock 5, so on a fresh reset it is accepted (3 <= 5 and 1 <= 1): reserved P1 3, P2 1; after shipping on hand P1 2, P2 0.

**B-2. How many deliveries? (ILLUSTRATIVE).** Two standard orders (2 x `P1` each; the second one finds P1 on hand 3, enough for 2). Events: 3 per order = 6 (`EVT-000001..6`); delivery records: 6 x 4 = 24; after the second order stock is on hand 1, reserved 0, available 1.
A third standard order is refused with 422 `insufficient_stock` (needs 2, available 1): no event, nothing reserved, an order id may be burned.

**B-3. Which answer? (ILLUSTRATIVE).** Predict the status and error code:

| Request | Answer |
|---|---|
| `POST /api/v1/orders` with `Content-Type: text/plain` | 415 `unsupported_media_type` |
| body with a line quantity 0 | 422 `invalid_quantity` |
| body with `P1` twice | 422 `invalid_lines` (checked before quantity and stock) |
| body with `P9` | 404 `product_not_found` |
| `POST /api/v1/orders/ORD-000001/cancel` on a `SHIPPED` order | 409 `invalid_transition` |
| `GET /api/v1/orders/ORD-1` | 404 `order_not_found` (malformed id) |
| `DELETE /api/v1/orders/ORD-000001` | 405 `method_not_allowed` |

### 5.2 Intermediate

**I-1. Compute the coupling of a toy graph (ILLUSTRATIVE).** Areas A, B, C, D; classes a1, b1, b2, c1, d1; references a1 to b1, b2 and c1; b1 to a1; c1 to d1; b2 and d1 reference nothing outside their area.
Area edges: A to B, A to C, B to A, C to D = `area_edges` 4. Bidirectional pairs: {A,B} = 1. Strongly connected components with more than one area: {A,B} = `area_cycles` 1 (C and D are alone). Fan-outs: a1 3, b1 1, c1 1, b2 0, d1 0:
`fan_out_max` 3, sum 5 over 5 classes, `fan_out_avg_x100` = 500 / 5 = 100. If b1's reference to a1 is removed, the pair and the cycle disappear: `area_edges` 3, pairs 0, cycles 0, which is what the modular app is PREDICTED to show (and what MR2 enforces).

**I-2. Classify a new class (ILLUSTRATIVE).** Where does each belong, and which rule would reject a wrong placement?

| New class | Right place | Wrong place and the rule that fires |
|---|---|---|
| `DiscountPolicy` used only by billing | `billing.internal` | `ordering.internal` calling it: MR1 (billing) and MR3 (ordering) |
| `ShipmentLabelView` returned by `FulfilmentApi` | `fulfilment` (root, public) | `fulfilment.internal` while the API returns it: MR5 |
| `CarrierClient` using `java.net.http` | `fulfilment.internal.remote` | anywhere else: MR6 |
| `OrderStatsController` (`@RestController`) | `ordering.internal.web` | `ordering` (API root): MR8 |
| `CustomerId` value type used by three modules | `shared` (no Spring) | `ordering`: then billing depending on it breaks MR3 |

**I-3. The guard order (ILLUSTRATIVE).** Predict the answer with the lab flag ON, unless stated:

| Request | Answer |
|---|---|
| `GET /lab/info` with the flag OFF | 404 `not_found` (before the guard) |
| `POST /lab/reset` with the flag OFF and no header | 404 `not_found` (the flag is checked first) |
| `GET /lab/info`, `Host: evil.example:20701` | 403 `forbidden_host` |
| `POST /lab/reset`, correct Host, no `X-OrderTown-Lab` header | 400 `lab_header_required` |
| `GET /lab/events`, `Host: localhost:20701`, no header | 200 (GET needs no header) |
| `POST /lab/fail?listener=bogus` with the header | 400 `invalid_request` |
| `POST /lab/redeliver?eventId=EVT-000099` with the header | 404 `event_not_found` |
| `POST /lab/redeliver?eventId=EVT-1` with the header | 400 `invalid_request` (malformed id) |
| `POST /lab/redeliver?eventId=EVT-000001` on the baseline | 404 `not_found` (modular only) |

### 5.3 Advanced

**A-1. Triage a stuck order (ILLUSTRATIVE).** After a standard order the client sees `INVOICED`, stock reserved 2, consistency true, stuckOrders 1, and `GET /lab/events` shows `"subscriber":"fulfilment","status":"FAILED"` for `EVT-000002`. Diagnosis in three
questions: Is the mode remote? (`GET /lab/info`, `fulfilmentMode`.) Is the service up and in which mode? (`GET http://127.0.0.1:20703/lab/info`, health.) Is the listener armed? (`failingListener`.) Heal: `none` or service `NORMAL`, then
`POST /lab/redeliver-failed`; PREDICTED `{"redelivered":1,"stillFailing":0}` and the order `SHIPPED`. If `stillFailing` stays above 0 the cause persists; if the order stays `INVOICED` after a clean redelivery, suspect a 409 `shipment_conflict` (poison event; there is no dead-letter queue).

**A-2. Which instrument would have caught it? (ILLUSTRATIVE).**

| Mistake in a pull request | Caught by | Not caught by |
|---|---|---|
| `BillingSubscriber` imports `ordering.internal.Order` | MR1 (ordering), MR3 (billing) | contract tests, scenarios |
| `FulfilmentSubscriber` marks the event processed before `port.ship` | `afterTheServiceRecoversRedeliverFailedShipsTheOrderExactlyOnce`, S07-10 | the architecture rules |
| a new `@Component` in `shared` using `@Autowired` | MR4 | the contract |
| an inventory release applied twice | `InventorySubscriberPlainTest`, `/lab/consistency` (reserved below 0 would be a violation) | the architecture rules |
| the service renames `trackingCode` | `HttpFulfilmentPortAdapterTest.everyRequiredFieldIsEnforced`, `ShipmentContract` | MR6 |
| a module reads a bean by name through reflection | nothing static (known defect 6) | MR1..MR8 |

**A-3. Order of the defence of defect 18 (ILLUSTRATIVE).** A reviewer says "billing should simply ask ordering whether the order is cancelled". Answer with the rules: that is a new edge billing to ordering, forbidden by MR3 (billing) and probed by the same
mechanism as `BillingTouchesOrderingInternal`; it also re-creates the synchronous chain the lab argues against, and risks a cycle (ordering already depends on inventory and catalog). Acceptable options keep MR3 intact: a version or state in the event, per-order
causal redelivery, or a compensating void ([04 Concepts](04-CONCEPTS.md) A5). The OPEN status stays until one of them is built ([17 Verification](17-VERIFICATION.md) section 8 item 18).

---

## 6. Architecture review checklist (for a pull request that touches the structure)

1. Does a new class sit in the right package: API in the module root, implementation in `internal`, controller in `internal.web`?
2. Does the change add a module edge? If yes: is there an ADR, a changed MR3 rule and a probe or a test that proves the new edge is the only addition?
3. Does the API type mention an internal type (MR5), a Spring type, or a framework annotation?
4. Does a new event carry only values (no entity, no service)? Is it added to the sealed `DomainEvent` permits list, and does every subscriber `switch` still compile and handle it or ignore it explicitly?
5. For every new subscriber: what does it do with a duplicate, a late event (after the order moved on), a missing predecessor, and a failure after the effect but before the follow-up event (known defects 18 and 23)? Where is the event id written down (after the effect)?
6. Does a new remote call have a connect timeout, a request timeout, one failure type, a body cap, a required-field check and an idempotent operation on the other side?
7. Does the state machine table change? Are the "ignored and counted" cases still covered?
8. Does a new rule have a guard (non-empty selection), a control run (passes on production) and a probe (fails on a violation)?
9. Does a new lab endpoint pass through the lab guard (flag, Host, header) and appear only with the flag on?
10. Did a number in a document change (counts, assertions, predicted metrics)? Is it still labelled PREDICTED or UNVERIFIED and still BLANK where it is a measurement?
11. Does the change touch the baseline flaw tests? They pin behaviour that must never be copied.

## 7. Anti-patterns

| Anti-pattern | Where the lab shows it | Why it hurts |
|---|---|---|
| Reach-through repositories | baseline `OrderService` uses the product, stock, invoice and shipment repositories | one change touches every area (PREDICTED `cross_area_internal_refs` about 13) |
| Shared mutable models | baseline `OrderRecord`, `InventoryRecord`, `InvoiceRecord`, `ShipmentRecord` used by every area | any area can break any other's data |
| A synchronous chain without compensation | baseline `place` then `issueInvoice` then `ship` | failure leaves an order `CONFIRMED` with stock reserved and a 500 for the client |
| Call-backs and cycles | baseline `BillingService` calls `OrderService.markInvoiced` | areas cannot be understood or moved alone (PREDICTED `area_cycles` 1) |
| API that leaks internals | probe `OrderingApiLeaksInternal` | every caller depends on the implementation |
| "Just one more call" between modules | probes `CatalogDependsOnOrdering`, `FulfilmentDependsOnBilling` | cycles and hidden coupling; MR2 and MR3 exist to stop it |
| Mark processed, then act | `BillingSubscriber` (known defect 23) | a failure between the two makes a redelivery a no-op |
| Unbounded or unbounded-looking remote call | none in the lab on purpose | threads and the bus lock held for ever |
| Retrying a non-idempotent call | avoided: idempotent per order id on both sides | double shipment |
| A rule that has never failed | avoided: guards, control, probes | decoration |
| Strictness everywhere or tolerance everywhere | tolerant on answers, strict on requests | silent drift versus coordinated release |
| Dumping coupling into `shared` to improve a metric | warned in 04 sections 3.6 and 3.7 | the number looks good, the system is not better |
| Copying a baseline flaw test as a pattern | `BaselineFlawTest` pins a flaw | it documents what must never be copied |

## 8. Failure-mode cheat sheet

| Symptom | Likely cause | Where to look | Fix or recovery |
|---|---|---|---|
| 201 but order `CONFIRMED`, stock reserved | billing listener failed or armed | `GET /lab/info` `failingListener`, `GET /lab/events` | `none`, then `POST /lab/redeliver-failed` |
| 201 but order `INVOICED` | fulfilment failed (armed, or the service down, slow, 503) | `GET /lab/info`, service `GET /lab/info`, log | the cause removed, then `redeliver-failed` |
| order `SHIPPED` but stock still reserved 2, consistent false | inventory listener failed on `OrderShipped` | consistency violation text | disarm, `redeliver-failed` (commit is idempotent) |
| invoice exists for a `CANCELLED` order | known defect 18 (redelivery in log order) | consistency violation naming the order | not self-healing; design fix (04 A5) |
| `POST /lab/*` answers 404 `not_found` | lab flag off | start with `--lab` | restart with the flag |
| `POST /lab/*` answers 403 `forbidden_host` | wrong `Host` header | the request | use `127.0.0.1:<port>` or `localhost:<port>` |
| `POST /lab/*` answers 400 `lab_header_required` | header `X-OrderTown-Lab: 1` missing | the request | add the header |
| modular refuses to start | bad `ordertown.fulfilment.mode`, non-loopback URL, timeout outside 100..10000, `server.address` not 127.0.0.1 | `.run/modular.log` names the property | fix the property |
| remote mode order stays `INVOICED` after recovery | the service still failing, or a poison 409 | service `GET /lab/info` mode, `GET /api/v1/shipments/{orderId}` | `NORMAL`; a 409 needs a data fix |
| `ModuleBoundaryTest` red | a boundary was crossed | the rule text in `as(...)` and the `because(...)` | remove the dependency or change the design deliberately |
| a probe test red | a rule no longer rejects its probe, or the probe leaked into production | the message names the probe | repair the rule or the import |
| 409 `invalid_transition` on cancel | the order is not `CONFIRMED` | `GET /api/v1/orders/{id}` | none; the rule is correct |
| transient mismatch in a consistency report | a concurrent order was between reserve and store (known defect 20) | repeat the report when idle | none |
| a Maven or ArchUnit step fails to resolve | Boot 4.0.0, ArchUnit 1.4.1 or the build-helper plugin could not be resolved (C-01..C-03, UNVERIFIED) | the first Maven error | check the coordinates and the network (verify on the Mac) |

## 9. Common mistakes

1. Reading "modular" as "packages with nicer names": the rules and the two-edge discipline are the point.
2. Believing events remove coupling: they move it to the published language.
3. Writing the event id down before the work is done.
4. Treating a timeout as proof the work failed.
5. Making the tolerant reader tolerant about required fields.
6. Quoting a test count without saying whether the contract suites are included (460, 540 or 600).
7. Asserting the id of the next order after a rejection (it may be burned; known defects 16 and 19).
8. Forgetting the header on a lab POST, or sending a lab request with another `Host`.
9. Trusting a rule that never failed; or a green coupling table when coupling moved into `shared`.
10. Claiming the modular app is faster or simpler: the lab says neither, and every measurement table is BLANK.
11. Running `bash scripts/run-scenario.sh all` and expecting it to build or start things: it only runs what each scenario starts itself and counts a missing precondition as FAIL.
12. Using Windows Git Bash for the scripts: they target macOS (known defect 15).

## 10. One-page summaries

### 10.1 Modular app (port 20701)

Five modules with public root packages and private `internal` packages, a framework-free shared kernel, and a platform composition root with the in-process bus. Two synchronous edges (ordering to catalog and inventory), everything else by events with
four idempotent subscribers. An order answers 201 with the state reached; a failed listener leaves a recorded `FAILED` delivery that `redeliver-failed` heals. 21 rule factories and 7 probes guard the boundaries. The fulfilment module can run remote
behind `FulfilmentPort`. Own tests: 344 declared (PREDICTED to pass, none executed).

### 10.2 Baseline (port 20702)

Packages by technical layer; `OrderService.place` touches five areas' repositories and runs one synchronous chain; services call back into the order service; shared mutable record classes. Same contract, so the shared suite passes on both (PREDICTED).
An injected billing failure gives 500 `order_failed`, an order stuck `CONFIRMED` and stock reserved; there is no redelivery. `BaselineFlawTest` pins that; `BaselineShapeTest` asserts the tangle exists. Own tests: 56 declared.

### 10.3 Fulfilment service (port 20703)

A small independent app with its own copy of the shipment rules, strict request reading, idempotency by order id (201 new, 200 replay with `Idempotent-Replay: true`, 409 on other lines) and lab modes `NORMAL`, `FAIL`, `SLOW`, `EVOLVED`. Own tests: 60 declared plus
`ShipmentContract` (20).

### 10.4 The comparison in four sentences

The same HTTP behaviour is built twice and measured with one tool, so the difference is structure: PREDICTED zero cycles and zero internal references in the modular app against above zero in the baseline. The failure behaviour differs: a healable 201 versus a 500
and a stuck order. Extraction costs a network hop, three failure modes and a duplicated copy of the rules, and is made cheap by the explicit port. None of this proves a speed or simplicity advantage: those tables are BLANK.

## 11. What this week does not teach

A database, schema-per-module and cross-module transactions (the documented next step, ADR-015), a durable broker or outbox, event sourcing (Week 08), multi-service ownership and degraded responses (Week 09), authentication (known defect 5), load and capacity
numbers ([CAPACITY_MODEL.md](../../00-foundation/CAPACITY_MODEL.md) for the model; Week 15 holds the full capacity model and Week 12 the resilience practice: timeouts, retry, circuit breaker), cloud equivalents ([CLOUD_EQUIVALENCE.md](../../00-foundation/CLOUD_EQUIVALENCE.md) and [14 Cloud mapping](14-CLOUD-MAPPING.md)), and Spring Modulith (not used).

## 12. Revision summary (ten sentences)

1. A modular monolith groups code by business capability, with a public API in the module root and a private `internal` package, deployed as one jar.
2. The boundary is enforced by ArchUnit rules MR1 to MR8 (21 factories) that run as tests, with 6 guards and 7 probes proving the rules can fail.
3. The only synchronous module calls are ordering to catalog and inventory; everything after `OrderConfirmed` travels as an event through the shared kernel.
4. The in-process bus is FIFO, runs on the caller's thread under one lock, isolates every delivery, records `FAILED`, and can redeliver; it has no persistence.
5. Every subscriber is an idempotent consumer with two keys, the event id and the state, and writes the id down only after the effect (billing deviates: known defect 23).
6. The order is a state machine, `CONFIRMED` to `INVOICED` to `SHIPPED` or `CONFIRMED` to `CANCELLED`, and refused events are ignored and counted.
7. The reservation is all-or-nothing under one lock and keeps `0 <= reserved <= onHand`; ten parallel orders for one unit give one winner (PREDICTED).
8. Eventual consistency is safe when intermediate states respect the invariants and recovery is idempotent; redelivery in log order is not causal (known defect 18).
9. Extracting fulfilment changes one adapter (`HttpFulfilmentPort`), adds bounded timeouts, a tolerant reader and three failure modes, and relies on idempotency per order id.
10. The Coupling tool and the contract suites compare structure and behaviour, never speed; every measurement table is BLANK until you fill it.

## 13. Glossary

| Term | Meaning here |
|---|---|
| Modular monolith | one deployable whose parts are modules with enforced boundaries |
| Module | a business capability: `catalog`, `ordering`, `inventory`, `billing`, `fulfilment` |
| Public API | the types in the module root package |
| `internal` | the private package tree of a module |
| Shared kernel | `com.senior.ordertown.shared`, the small common model (events, errors, ports) |
| Published language | the agreed shape of events and errors that modules use to talk |
| Composition root | `platform`: wires modules, owns the bus, the lab and the config |
| Domain event | an immutable past-tense fact: `OrderConfirmed`, `OrderCancelled`, `InvoiceIssued`, `OrderShipped` |
| Envelope | `EventEnvelope`: event id (`EVT-000001`), time, payload |
| Event bus | `InProcessEventBus`, the synchronous FIFO carrier |
| Subscriber | an `EventSubscriber` bean with a `name()`; receives every envelope |
| Delivery record | one (event, subscriber, `DELIVERED` or `FAILED`) entry in the log |
| Redelivery | the lab re-sending an event (`redeliver`) or all failed deliveries (`redeliver-failed`) |
| Idempotent consumer | a subscriber that turns a repeat into a no-op |
| Eventual consistency | state converges after recovery; intermediate states respect the invariants |
| `stuckOrders` | orders waiting in `CONFIRMED` or `INVOICED` (informational) |
| Violation | a broken invariant in `GET /lab/consistency` (`consistent` false) |
| State machine | the table of allowed order transitions in `OrderStatus.canMoveTo` |
| Reservation | stock held for an order: `ACTIVE`, `COMMITTED`, `RELEASED` |
| Invariant | `0 <= reserved <= onHand`, `available = onHand - reserved` |
| Port | an interface a module owns: `FulfilmentPort`, `EventPublisher`, `EventSubscriber` |
| Adapter | an implementation of a port: `LocalFulfilmentPort`, `HttpFulfilmentPort` |
| Strangler | replacing a part behind a stable interface step by step |
| Extraction | running a module as its own service (`fulfilment-service`) |
| Tolerant reader | a client that ignores unknown fields and requires the fields it needs |
| Backward-compatible change | adding an optional element; never removing, renaming or retyping |
| Connect and request timeout | the bounds of `HttpFulfilmentPort`: 500 ms and 2000 ms by default |
| Fitness function | an automated check of an architectural property |
| Probe | a deliberately violating test-only class that proves a rule can fail |
| Guard test | a test that a rule's selection is not empty |
| Coupling metric | a count from `tools/Coupling.java`: edges, cycles, fan-out, internal references |
| Area | the module (package style) or the keyword group (name style) a class belongs to |
| Lab guard | flag, `Host` check and `X-OrderTown-Lab: 1` header on `/lab/**` |
| Baseline | the deliberately tightly coupled implementation of the same contract |
| Contract suite | `OrderTownContract` (60) and `ShipmentContract` (20), black-box tests shared by the apps |
| PREDICTED | derived from stated assumptions or from reading the code, not measured |
| BLANK | a measurement cell to be filled after a real run |
