# 01 - Requirements (Week 07, OrderTown Modular Shop Lab)

Status: GENERATED / NOT EXECUTED. Requirements describe intended behaviour read from the generated code, the shared contract suites and the design contract; nothing here was observed at run time. Labels: PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION, UNVERIFIED. Evidence columns say where evidence will be recorded, not that it exists:
every evidence cell in this file is "pending: run on the Mac".

Navigation: [README](../README.md) | [02 Setup](02-SETUP.md) | [03 Architecture](03-ARCHITECTURE.md) | [04 Concepts](04-CONCEPTS.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) | [17 Verification](17-VERIFICATION.md) | [ADR index](adr/README.md) |
repository files: [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [SCENARIO_COVERAGE (repository)](../../00-foundation/SCENARIO_COVERAGE.md), [SCENARIO_COVERAGE (week)](../SCENARIO_COVERAGE.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md)

Identifier scheme used in this file:

| Prefix | Meaning | Range |
|---|---|---|
| UC-nn | Use case | UC-01 .. UC-14 |
| FR-nn | Functional requirement | FR-01 .. FR-40 |
| NFR-nn | Non-functional (quality attribute) requirement | NFR-01 .. NFR-14 |
| INV-NAME | Invariant (must hold for every observable state of the modular app and the baseline, asserted by `/lab/consistency` or a test); named, not numbered | 13 invariants, section 6 |
| AC-nn | Acceptance criterion (a pass/fail statement) | AC-01 .. AC-24 |
| AS-nn | Assumption | AS-01 .. AS-10 |
| S07-nn | Scenario | S07-01 .. S07-12 |
| C-nn | Verification check, defined in [17 section 4](17-VERIFICATION.md) | C-01 .. C-20 |

Source paths below use a short prefix: modular code is under `apps/modular/src/main/java/com/senior/ordertown/` (so `modular: ordering/internal/OrderService.java` means `apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java`), the baseline under `apps/baseline/src/main/java/com/senior/ordertown/baseline/`, the service under `apps/fulfilment-service/src/main/java/com/senior/fulfilment/`; `scripts/`, `scenarios/`, `contract/` and `application.properties` are written in full or by name.
Test classes are written by simple name; they live under `src/test/java` of their app, in the package folder that mirrors the class under test. The shared suites `OrderTownContract` and `ShipmentContract` live in `contract/src/test/java/com/senior/ordertown/contract/` and run through `ModularContractTest`, `BaselineContractTest` and `ServiceContractTest`.
"Known defect N" means "[17 section 8](17-VERIFICATION.md) item N" (the numbered list reproduced from the generation brief).

## 1. Business context and purpose

OrderTown is the order-to-shipment core of a fictional online shop. Customer `C-100` orders 2 x `P1` "Notebook"; the shop reserves the stock, issues a simulated invoice and ships. It is built three times: as a modular monolith, as a deliberately tightly coupled baseline behind the SAME HTTP contract, and as an extracted fulfilment service. The system must:

- take an order exactly once, reserve stock all or nothing, invoice it with the pinned tax rule and ship it, ending in `SHIPPED` with the pinned numbers (total 50000, tax 9000, invoice 59000, stock 3/0/3);
- keep the five modules apart by rules a machine checks: a module's `internal` package is invisible to the others, only two synchronous API edges exist (`ordering` -> `catalog`, `ordering` -> `inventory`), everything else travels as domain events through the shared kernel;
- survive a failing listener without losing the customer's order (`201` with the state reached) and heal by redelivery, while the baseline shows what happens without events (`500 order_failed`, a stuck order);
- ignore a duplicate or a late event instead of acting on it twice (idempotent consumers, a state machine that never moves backwards), and say honestly that redelivery is not causally ordered (known defect 18);
- let the fulfilment module be extracted behind `FulfilmentPort` without any change to the event subscriber or any other module, and show what the extraction costs: a network call with bounded timeouts, a new failure mode, one more process, and a contract that must evolve backward-compatibly (a tolerant reader);
- let the learner COMPARE the two structures with a tool (the Coupling tool) and a contract suite, without any claim about speed;
- stay safe by default: loopback only, lab endpoints off unless enabled and then guarded (flag, Host, custom header), startup refusals that name the property, strict JSON, no internals in error bodies.

The week is a study of modular-monolith structure under a fixed behaviour: module boundaries (public root package versus `internal`), ArchUnit as a fitness function with violation probes, a shared kernel and the published language of events, an in-process event bus (FIFO, isolated delivery, sticky failure switch, redelivery), idempotent consumers, the order state machine and late events, the all-or-nothing stock reservation and its concurrency invariant, extraction of a module into a service, and a measured tightly coupled baseline.
It is not a study of throughput, of databases or of transactions (Week 03), of the four architecture styles (Week 06), of event sourcing (Week 08) or of real multi-service ownership (Week 09). There is no database, no Docker and no secret in this week; every product, customer, invoice and shipment is invented.

| Symptom the business would notice | Planted cause (or property) in the lab | What the lab teaches |
|---|---|---|
| "We sold the last lamp twice" | ten parallel orders for one lamp | one lock around check-and-apply, all-or-nothing reservation, `reserved <= onHand` (S07-03) |
| "An order with two lines was half reserved" | the second line fails after the first was reserved | the reservation checks every line before it applies any (S07-03) |
| "Billing was down and we lost the order" | a failing listener | events isolate the failure; `201` with `CONFIRMED`; redelivery heals it (S07-07) |
| "The same event arrived twice and we invoiced twice" | redelivery of `OrderConfirmed` | idempotent consumers: processed-event set plus state checks, ignored and counted (S07-06) |
| "A cancelled order got an invoice" | redelivery in event order after a cancellation | late events, the state machine, and the OPEN hazard of known defect 18 (S07-08) |
| "Someone imported the other team's internals" | a package that is only a convention | ArchUnit rules and violation probes (S07-05) |
| "Everything depends on everything" | the tangled baseline | the Coupling tool: cycles, bidirectional pairs, references into internals (S07-12) |
| "We moved shipping to a service and orders hung" | a remote call without bounds | connect 500 ms and request 2000 ms, `INVOICED` instead of a hang, redelivery (S07-10) |
| "The service added a field and the shop broke" | a strict client | a tolerant reader and the EVOLVED mode (S07-11) |
| "It started with a typo in the config and failed at the first customer" | an unchecked mode, URL or timeout | `StartupChecks` refusals, lab gating, loopback only (S07-12) |

## 2. Actors

| Actor | Kind | Goal | Interface |
|---|---|---|---|
| Customer or client application (`C-100`, a script) | Untrusted client (no authentication exists, known defect 5) | Browse products and stock, place an order, read it, cancel a `CONFIRMED` order, read the invoice and the shipment | `GET /api/v1/products`, `/stock`, `POST /api/v1/orders`, `GET /orders`, `POST /orders/{id}/cancel`, `GET /invoices`, `/shipments` |
| Lab operator (the learner) | Trusted human on the same machine | Start the apps, break a listener or the service on purpose, redeliver, reset the fixture, compare the structures | `scripts/*.sh`, `/lab/**`, `curl`, the Coupling tool |
| Maintainer | Developer | Change a module and keep the boundaries intact | the five modules, `ArchitectureRules`, the contract suites |
| Contract suites | Programs | Prove that the modular app and the baseline answer the same, and that the service keeps its contract | `OrderTownContract` (60 tests, run twice), `ShipmentContract` (20 tests) |
| Coupling tool | Program | Count structure metrics | `java tools/Coupling.java --app NAME=PATH:STYLE` |
| In-process event bus | Component of the modular app | Deliver domain events to every subscriber, FIFO, isolated | `platform.bus.InProcessEventBus` |
| Fulfilment service | Second process, port 20703 (the extracted module) | Create and replay shipments by order id | `POST /api/v1/shipments`, `GET /api/v1/shipments/{orderId}` |
| Real payment, tax, carrier, warehouse or identity systems | None | Not used | not applicable (the invoice is simulated, `SIMPOST` is invented, everything is `127.0.0.1`) |

Trust boundaries and abuse cases are in [12 Security](12-SECURITY.md).

## 3. Use cases

| ID | Use case | Actor | Main flow | Alternative and failure flows |
|---|---|---|---|---|
| UC-01 | Place the standard order | Customer | `POST /api/v1/orders`, `C-100`, 2 x `P1`; 201 `SHIPPED`, total 50000; invoice `INV-000001` 59000; shipment `SHP-000001`; stock 3/0/3 | 415, 400, 422, 404 (UC-04) |
| UC-02 | Be refused clearly | Customer | every invalid request gets the three-field error body with the right status and code | media type 415; malformed JSON 400 `invalid_request`; no lines or more than 5 or a repeated product 422 `invalid_lines`; quantity outside 1..100 422 `invalid_quantity`; unknown product 404 `product_not_found`; stock 422 `insufficient_stock` |
| UC-03 | Compete for the last unit | Many customers | ten parallel orders for the one lamp: exactly one 201, nine 422 `insufficient_stock`, stock never below 0 | none |
| UC-04 | Cancel an order | Customer | `POST /api/v1/orders/{id}/cancel` on a `CONFIRMED` order: 200 `CANCELLED`, stock released | 404 `order_not_found`; 409 `invalid_transition` for `INVOICED`, `SHIPPED` or `CANCELLED` |
| UC-05 | Read the shop | Customer, auditor | products, stock, one order and the lists, invoices, shipments | 404 with the specific code for an unknown or malformed id |
| UC-06 | Survive a failing listener | Lab operator | `POST /lab/fail?listener=billing`, place an order: 201 `CONFIRMED`; disarm; `POST /lab/redeliver-failed` moves it to `INVOICED` then `SHIPPED` | baseline: 500 `order_failed`, the order stays `CONFIRMED` with its stock reserved; heal by cancel |
| UC-07 | Redeliver a duplicate | Lab operator | `POST /lab/redeliver?eventId=EVT-000001`: 200 `deliveries` 4, invoices stay 1, duplicate counters grow | 404 `event_not_found`; 400 `invalid_request` for a malformed id |
| UC-08 | Cancel while billing is down | Lab operator | cancellation first, then the late `OrderConfirmed`: no invoice, no shipment (S07-08 Part A) | redelivery in event order invoices a cancelled order and `/lab/consistency` reports it (Part B, known defect 18) |
| UC-09 | Extract fulfilment | Lab operator | start the service, start the modular app with `--fulfilment-mode remote`; the same order gives the same result, the shipment exists in both processes | non-loopback URL, a path in the URL, a timeout outside 100..10000 ms: the app refuses to start |
| UC-10 | Run with a failing or slow service | Lab operator | service `FAIL` or `SLOW`: order 201 `INVOICED` within a bound; `NORMAL` then `redeliver-failed` ships it once | the service is idempotent per `orderId`: no duplicate shipment |
| UC-11 | Evolve the contract | Lab operator | service `EVOLVED` adds `estimatedDeliveryDays`; the monolith keeps working and does not show the field | none |
| UC-12 | Prove a boundary rule | Maintainer | `ModuleBoundaryTest` passes on the production classes; `ModuleBoundaryViolationProbeTest` shows each rule failing on a violating test-only class | a rule that silently checks nothing is caught by the non-empty-selection guards and the probes |
| UC-13 | Compare the two structures | Lab operator | `bash scripts/compare.sh`: cycles, bidirectional pairs, references into internals | the tool counts text, so its numbers are indicative (known defect 14) |
| UC-14 | Operate the lab | Lab operator | `build.sh`, `start.sh`, `health.sh`, `reset.sh`, `stop.sh`, `test.sh`, `compare.sh`, `run-scenario.sh` | `health.sh` exit 1 when started but not UP, 2 when nothing runs; a refused start prints the last 30 log lines |

## 4. Functional requirements

| ID | Requirement |
|---|---|
| FR-01 | The fixture is deterministic: `P1` "Notebook" priceMinor 25000, stock 5; `P2` "Desk Lamp" priceMinor 120000, stock 1; no orders, invoices or shipments; currency constant `INR`. It is created at startup (modular: `shared.Fixture`; baseline: its own `Fixture`; the service starts with no shipments) and restored by `POST /lab/reset` |
| FR-02 | Money is a `long` in minor units, never `double`. Tax is 18 percent of the subtotal rounded half up with integer arithmetic, `(subtotal * 18 + 50) / 100`; the order `totalMinor` is the sum of the line totals WITHOUT tax; the invoice `totalMinor` is subtotal plus tax (standard order: 50000 + 9000 = 59000) |
| FR-03 | Identifiers: order `ORD-` plus six digits (`^ORD-[0-9]{6}$`, from `ORD-000001`, restarting after a lab reset); invoice `INV-` plus six digits; shipment `SHP-` plus six digits; event `EVT-` plus six digits (modular only); tracking code `TRK-` plus the six digits of the shipment id; product id and customer id `^[A-Za-z0-9-]{1,32}$`. A rejected order may burn an order id; no contract test asserts the next id after a rejection (known defects 16 and 19) |
| FR-04 | `GET /api/v1/products` answers 200 `{"products":[{"id","name","priceMinor","currency":"INR"}]}` ordered by id; `GET /api/v1/products/{id}` answers one product with the same fields; an unknown id, or an id that does not match the id regex, is 404 `product_not_found` |
| FR-05 | `GET /api/v1/stock` answers 200 `{"stock":[{"productId","onHand","reserved","available"}]}` ordered by productId; `GET /api/v1/stock/{productId}` answers one object; 404 `product_not_found`. `available = onHand - reserved` |
| FR-06 | `POST /api/v1/orders` takes `{"customerId","lines":[{"productId","quantity"}]}` and answers 201 with `orderId`, `customerId`, `status`, `lines` (each `productId`, `quantity`, `unitPriceMinor`, `lineTotalMinor`, in request order), `totalMinor`, `currency` `INR`, `createdAt` (fields in exactly this order, not alphabetical). The order is read AFTER all synchronous event delivery finished, so `status` is the state reached |
| FR-07 | Order of checks of `POST /orders` (identical in both OrderTown apps): media type (415), JSON shape and id patterns (400 `invalid_request`), `invalid_lines`, `invalid_quantity` (lines in order, the first bad line decides), product existence (line order, the first unknown product), stock (the first line in line order that cannot be reserved). Id patterns are judged before the line rules |
| FR-08 | Line rules: 1 to 5 lines (none or more than 5: 422 `invalid_lines`), no repeated `productId` (422 `invalid_lines`), quantity 1..100 per line (422 `invalid_quantity`) |
| FR-09 | Reservation is ALL OR NOTHING and atomic: every line is checked before any is applied; on 422 `insufficient_stock` nothing is reserved, so a later order still succeeds; the reservation is idempotent per `orderId` (a second call for the same order changes nothing); `reserved <= onHand` always |
| FR-10 | `GET /api/v1/orders/{id}` answers 200 the order (equal to the one created) or 404 `order_not_found` (also for an id that does not match `^ORD-[0-9]{6}$`); `GET /api/v1/orders` answers 200 `{"orders":[...]}` ordered by orderId |
| FR-11 | `POST /api/v1/orders/{id}/cancel` (no body) answers 200 with `CANCELLED` for a `CONFIRMED` order and releases its stock (by the `OrderCancelled` event in the modular app); 404 `order_not_found`; 409 `invalid_transition` when the status is not `CONFIRMED` (`INVOICED`, `SHIPPED`, `CANCELLED`) |
| FR-12 | `GET /api/v1/invoices` answers 200 `{"invoices":[...]}` ordered by invoiceId; `GET /api/v1/invoices/{orderId}` answers one invoice (`invoiceId`, `orderId`, `subtotalMinor`, `taxMinor`, `totalMinor`, `currency`, `issuedAt`) or 404 `invoice_not_found` |
| FR-13 | `GET /api/v1/shipments` answers 200 `{"shipments":[...]}` ordered by shipmentId; `GET /api/v1/shipments/{orderId}` answers one shipment (`shipmentId`, `orderId`, `carrier` `SIMPOST`, `trackingCode`, `status` `SHIPPED`, `shippedAt`) or 404 `shipment_not_found` |
| FR-14 | Lifecycle: `CONFIRMED` (stock reserved, event published) -> `INVOICED` -> `SHIPPED`; `CONFIRMED` -> `CANCELLED`; every other transition is rejected with 409 `invalid_transition`; an EVENT that would move an order backwards or out of `CANCELLED` is ignored and counted in `duplicateEventsIgnored`, never applied. No `PENDING` state is visible to clients |
| FR-15 | Every failure has the body `{"status":422,"error":"insufficient_stock","message":"..."}` with exactly these three fields in this order; the message never shows an exception class or a stack trace; unknown path 404 `not_found`, wrong method 405 `method_not_allowed`, any unexpected exception 500 `internal_error`; only status and `error` are contractual (message texts are free). Protocol-level errors that never reach a controller and a direct `GET /error` are answered in Boot's JSON shape (known defect 26) |
| FR-16 | Strict JSON: bodies must be `application/json` (415 `unsupported_media_type` otherwise; a charset other than UTF-8 is also 415); malformed JSON, trailing tokens, unknown properties, duplicate properties, wrong types, a missing field, an empty or non-object body, a body larger than 16 KiB, a non-integral or out-of-int-range quantity, and an id that does not match its regex all answer 400 `invalid_request` (Jackson 3 `tools.jackson`) |
| FR-17 | `GET /actuator/health` answers 200 `{"status":"UP"}` without details; only `health` is exposed (`management.endpoints.web.exposure.include=health`, `show-details=never`); the lab mode of the service does not affect it |
| FR-18 | Timestamps are UTC ISO-8601 strings with `Z` and whole seconds (`Instant` truncated to seconds, `DateTimeFormatter.ISO_INSTANT`), from an injected `java.time.Clock` |
| FR-19 | Lab endpoints exist only with the lab flag on (`ordertown.lab.enabled` for modular and baseline, `fulfilment.lab.enabled` for the service; default false); with the flag off EVERY method on `/lab/**` answers 404 `not_found` in the contract body, BEFORE the guard. With the flag on, the guard answers 403 `forbidden_host` unless the `Host` header is `127.0.0.1:<port>` or `localhost:<port>` (the port of the connection), then 400 `lab_header_required` for every POST without `X-OrderTown-Lab: 1`; POST bodies are empty; no CORS configuration exists |
| FR-20 | `POST /lab/reset` answers 200 `{"status":"reset"}`: fixture restored, orders, invoices, shipments, the event log, the processed-event and cancelled-order sets deleted, every sequence restarted, the failing listener cleared (service: shipments and sequence cleared, mode `NORMAL`) |
| FR-21 | `POST /lab/fail?listener=billing\|fulfilment\|inventory\|ordering\|none` answers 200 `{"failingListener":"..."}`, 400 `invalid_request` for another value (the setting unchanged). STICKY: while armed every delivery to that subscriber fails (recorded `FAILED`) until `none` or a reset. The baseline accepts only `billing`, `fulfilment`, `none` (its named service call throws instead) |
| FR-22 | `POST /lab/redeliver?eventId=EVT-000001` (modular only) answers 200 `{"eventId","deliveries":N}` and re-delivers the recorded event to EVERY subscriber that handles its type, including those that already processed it (they must ignore it): N is 4 on a fresh reset; 404 `event_not_found`; 400 `invalid_request` for a malformed id. `POST /lab/redeliver-failed` answers 200 `{"redelivered":N,"stillFailing":M}`: every delivery recorded `FAILED` again, only to its subscriber, oldest event first; a delivery that now succeeds becomes `DELIVERED`. The baseline answers 404 `not_found` for both |
| FR-23 | `GET /lab/events` (modular only) answers 200 `{"events":[{"eventId","type","orderId","occurredAt","deliveries":[{"subscriber","status":"DELIVERED\|FAILED"}]}]}` oldest first, at most the last 1000. On a fresh reset the standard order produces `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped`, each with 4 delivery records (billing, fulfilment, inventory, ordering) |
| FR-24 | `GET /lab/info` answers 200 `{"application":"modular\|baseline","fulfilmentMode":"in-process\|remote","failingListener":"none\|...","labEnabled":true}` (baseline: `fulfilmentMode` is always `in-process`); the service answers `{"service":"fulfilment","mode":"NORMAL","labEnabled":true}` |

| FR-25 | `GET /lab/consistency` answers 200 `{"consistent","violations":[],"products":[{"productId","onHand","reserved","available"}],"orders","invoices","shipments","stuckOrders","duplicateEventsIgnored":{"billing","fulfilment","inventory","ordering"}}`. A violation adds one text to `violations` and sets `consistent` false (the invariants are in section 6); `stuckOrders` counts orders in `CONFIRMED` or `INVOICED` and is informational, not a violation. The baseline answers the same shape with all counters 0 |
| FR-26 | The fulfilment service: `POST /api/v1/shipments` body `{"orderId","lines":[{"productId","quantity"}]}` (`orderId` matches `^ORD-[0-9]{6}$`, 1..5 lines, quantity 1..100, no repeated productId) answers 201 `{"shipmentId","orderId","carrier":"SIMPOST","trackingCode","status":"SHIPPED"}`; the same `orderId` with the SAME lines is a replay: 200, the same body, header `Idempotent-Replay: true`, no new shipment (decided by the lines, not by the text of the request); same `orderId` with different lines 409 `shipment_conflict`. Failures: 415, 400 `invalid_request`, 422 `invalid_lines` (the service has no `invalid_quantity`). `GET /api/v1/shipments/{orderId}` answers 200 or 404 `shipment_not_found`. Shipment ids run from `SHP-000001` per process |
| FR-27 | Service lab modes (sticky, `POST /lab/mode?name=NORMAL\|FAIL\|SLOW\|EVOLVED`, exact upper-case spelling, 400 `invalid_request` otherwise): `FAIL` answers every `/api/v1/shipments` request 503 `service_unavailable`; `SLOW` delays every answer by `fulfilment.lab.slow-ms` (default 4000, accepted range 100..30000) and then answers normally; `EVOLVED` appends `"estimatedDeliveryDays":2` after `status` to every shipment object. The mode never changes `/actuator/health`. Known defect 21: in `FAIL` mode a wrong method answers 405, not 503 |
| FR-28 | The module `fulfilment` hides behind `FulfilmentPort.ship(ShipmentRequest)` (idempotent per `orderId`; throws `FulfilmentUnavailableException` when no shipment can be created). `ordertown.fulfilment.mode=in-process` (default) wires `LocalFulfilmentPort`; `remote` wires `HttpFulfilmentPort`; switching changes `internal.PortSelection` and nothing else: not `FulfilmentSubscriber`, not the events, not another module |
| FR-29 | Remote client rules (`HttpFulfilmentPort`, the ONLY class that uses `java.net.http`): `POST {url}/api/v1/shipments`, JSON body, connect timeout 500 ms and request timeout 2000 ms by default, no retry, no redirect, no proxy; status 200 and 201 are accepted; TOLERANT READER: unknown JSON fields are ignored, `shipmentId`, `orderId`, `carrier`, `trackingCode`, `status` are required strings, a receipt for another order is refused; any I/O error, timeout, other status, malformed or oversized (more than 64 KiB) body becomes `FulfilmentUnavailableException` whose message never contains a response body. A retry happens only through lab redelivery (known defects 10 and 22) |
| FR-30 | Module rule of the modular app: `com.senior.ordertown.<m>` (root) is the public API (interfaces, view and command records, exceptions); `<m>.internal..` is private; no class outside module `m` may use a class of `m.internal..`. Allowed edges: `ordering` -> `catalog`, `inventory`, `shared`; `catalog`, `inventory`, `billing`, `fulfilment` -> `shared` only; `shared` -> nothing; `platform` -> every module API and `shared`; modules never -> `platform` (nor `platform` -> any `internal` package) |
| FR-31 | The shared kernel `com.senior.ordertown.shared` (outside `shared.web`) is framework-free (no `org.springframework`, `tools.jackson`, `jakarta`) and holds the published language: `ErrorKind`, `DomainException`, `StockLine`, the sealed `DomainEvent` (`OrderConfirmed`, `OrderCancelled`, `InvoiceIssued`, `OrderShipped`), `EventEnvelope`, `EventPublisher`, `EventSubscriber`, `Resettable`, `Fixture`. `shared.web.ApiJson` carries more helpers than the pinned list and is exempted by rule MR4 (known defect 25) |
| FR-32 | The in-process bus `platform.bus.InProcessEventBus` assigns `EVT-` ids and the clock time, logs the envelope, ENQUEUES it, and drains the queue FIFO on the caller's thread under one bus-wide lock (events published by handlers are delivered after the current event finished); subscribers are sorted by `name()` (billing, fulfilment, inventory, ordering); every delivery is isolated: an exception (or the injected failure) is caught, recorded `FAILED` with the exception class name only, and never reaches the publisher or the HTTP client. `EventLog` keeps at most 1000 envelopes with their per-subscriber delivery records |
| FR-33 | Consumers are idempotent: each subscriber keeps its own processed-event set (not the bus) and checks the state of the order; `billing` issues one invoice unless the eventId was processed OR the order already has an invoice OR the order was cancelled; `fulfilment` ships on `InvoiceIssued` unless processed, cancelled or already shipped; `inventory` commits the reservation on `OrderShipped` and releases it on `OrderCancelled`; `ordering` moves to `INVOICED` and `SHIPPED`; an ignored event is counted in `duplicateEventsIgnored`. Known defects 18 and 23 are OPEN |
| FR-34 | Architecture rules are executable (ArchUnit core library 1.4.1 called from plain JUnit tests; production classes imported with `ImportOption.DoNotIncludeTests`): MR1 `internal` is private per module, MR2 no cycles between top-level slices, MR3 only the declared dependencies, MR4 the kernel is framework-free, MR5 an API package does not depend on its own `internal`, MR6 `java.net.http` only in `fulfilment.internal.remote`, MR7 modules do not depend on `platform`, MR8 `@RestController` classes live in `..internal.web..` or `..platform.web..`. `ArchitectureRules` has 21 rule factories; `ModuleBoundaryTest` has one test per rule plus non-empty guards (27 tests); `ModuleBoundaryViolationProbeTest` (13 tests) imports the seven test-only probe classes together with the production classes and requires the matching rule to fail |
| FR-35 | The baseline implements the SAME contract (parity proven by `OrderTownContract`) with pinned flaws, each marked "BASELINE FLAW" in the code: packages by technical layer, `OrderService.place` calling other areas' repositories directly, `BillingService` and `ShipmentService` calling back into the order side, shared mutable model classes, no events, no redelivery. An armed `billing` or `fulfilment` failure answers 500 `order_failed` (not part of the shared suite) and leaves the order `CONFIRMED` or `INVOICED`. `BaselineFlawTest` pins it, `BaselineShapeTest` asserts the tangle exists |
| FR-36 | The Coupling tool (`tools/Coupling.java`, JDK only, single-file source program) prints per app `classes`, `areas_with_classes`, `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `fan_out_max`, `fan_out_avg_x100`, `cross_area_internal_refs`, `main_files`, `main_lines`, `test_files`, `test_methods`, `tests_plain`, `tests_with_spring` (flat `app.<name>.<key>=<value>` or table); reference metrics use MAIN sources only; area style `package` (modular) or `name` (baseline); exit 0 ran, 1 an unreadable source file, 2 usage error; it never writes a file and gives no verdict ([ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md)) |
| FR-37 | Startup refusals (an `IllegalStateException` whose message names the PROPERTY and never a value; Spring Boot then exits non-zero). Modular: `ordertown.fulfilment.mode` other than `in-process` or `remote`; mode `remote` without `ordertown.fulfilment.url`, or a URL that is not `http://127.0.0.1:<port>` or `http://localhost:<port>` (no user info, path empty or `/`, no query, no fragment, port 1..65535); `ordertown.fulfilment.connect-timeout-ms` or `read-timeout-ms` missing, non-numeric or outside 100..10000; `server.address` other than `127.0.0.1`. Baseline: `server.address`. Service: `server.address`, and `fulfilment.lab.slow-ms` outside 100..30000. The modular check is a `BeanFactoryPostProcessor` so the refusal that names the property is reached before any other bean is created; `PortSelection` has a fourth bean that refuses an unknown mode with the same message |
| FR-38 | Scripts (bash 3.2, bounded waits, no `sudo`): `lib`, `build`, `start`, `stop`, `health`, `test`, `reset`, `compare`, `run-scenario`, `tool`; the JVM starts with a cleaned environment (only `PATH`, `HOME`, `LANG`, `TMPDIR`); `start.sh` refuses a second instance, a busy foreign port, `--port`, a bad heap and a bad option combination; `stop.sh` signals only a pid whose command line contains the jar name; `test.sh` needs no running app; `build.sh` skips test compilation (known defect 15) |
| FR-39 | Scenarios S07-01 .. S07-12 (713 assertions in total), each with a header (business impact, prerequisites, commands, assertions, PREDICTED outcome, hypotheses, fix, rollback, cleanup, runtime ESTIMATE, production adaptation); exit 0 pass or skipped, 1 an assertion failed, 2 a precondition is missing; scenarios that start apps stop them in an `EXIT` trap |
| FR-40 | Three independent builds: `apps/<name>/pom.xml` (own `target/`, own jar, no parent POM shared, no aggregation); `apps/modular` and `apps/baseline` share ONLY `contract/src/test/java` as an extra TEST source root through `build-helper-maven-plugin` 3.6.0 (UNVERIFIED, C-03) and run `OrderTownContract`; `apps/fulfilment-service` does the same for `ShipmentContract`. The contract package therefore depends on JUnit, the JDK and Jackson 3 only (known defect 8) |

## 5. Non-functional requirements (quality attributes)

| ID | Quality attribute | Requirement | How it is met |
|---|---|---|---|
| NFR-01 | Security: network exposure | Loopback only: every listener is bound to `127.0.0.1`; the monolith never calls a non-loopback address | `server.address=127.0.0.1` in the three `application.properties` and the startup check that refuses any other value; the remote URL check; [ADR-013](adr/ADR-013-lab-guard-host-header-and-custom-header.md) |
| NFR-02 | Security: secure defaults | Lab mode off (404 for `/lab/**`), actuator `health` only with `show-details=never`, strict request reader, no internals in bodies, Boot problem details and static resources off, no CORS | `ordertown.lab.enabled=false`, `fulfilment.lab.enabled=false`, `spring.mvc.problemdetails.enabled=false`, `spring.web.resources.add-mappings=false` |
| NFR-03 | Security: no secrets | No secret exists: no database, no token, no password; none appears in a file, command line, URL, log or response | there is nothing to leak; `env.example` has the single key `OT_HEAP`; `StartupChecks` messages name the property and never a value |
| NFR-04 | Reliability: bounded waits | Every wait is bounded | `start.sh` waits at most 60 s for health; `stop.sh` waits 10 s before SIGKILL of that pid tree only; remote client connect 500 ms and request 2000 ms; the SLOW delay is bounded to 100..30000 ms; scenario refusal cases are bounded at 60 s |
| NFR-05 | Correctness under concurrency | N parallel orders never oversell and never leave a half reservation | one lock in `InMemoryInventory` around check-and-apply, one bus-wide lock for delivery; `tenParallelOrdersForTheOnlyLampYieldExactlyOneSuccess` and `eightParallelOrdersForFiveNotebooksYieldExactlyFiveSuccesses` in the shared suite; S07-03. Known defect 17: every order is serialised |
| NFR-06 | Resilience | A failing listener or a failing or slow service never reaches the customer as a 5xx and never hangs the request | isolated delivery; bounded remote timeouts; `201` with the state reached; recovery by redelivery (S07-07, S07-10) |
| NFR-07 | Modifiability | A module can be extracted without touching the others | the explicit `FulfilmentPort`, events as the only coupling, the module rule; proven by switching one property (S07-09) |
| NFR-08 | Testability | Business rules run without Spring | `*PlainTest` classes (no `org.springframework` import), hand-written fakes instead of a mocking library, a fake JDK `HttpServer` for the remote client |
| NFR-09 | Determinism of tests | Tests do not depend on time, order or the network | injected `Clock`, random-port Spring tests, no sleeps deciding a result (the parallel scenario releases its bursts through a barrier file) |
| NFR-10 | Independence of builds | Three builds that stay independent | no parent POM, no aggregation, own `target/` and jar; the one shared source folder `contract/` is a named coupling point (known defect 8) |
| NFR-11 | Observability for the learner | The state of a running app can be read | `/lab/info`, `/lab/events`, `/lab/consistency`, `health.sh`, one log per app under `.run/` |
| NFR-12 | Recoverability | The lab can always return to a known state | `stop.sh` is idempotent; `POST /lab/reset` or a restart restores the fixture (all state is in memory); scenarios leave nothing running |
| NFR-13 | Portability (limited on purpose) | Scripts target macOS and bash 3.2 | `ps -p`, `lsof`, `/dev/tcp`; not expected to work under Windows Git Bash (known defect 15); Java code has no OS dependency |
| NFR-14 | Honesty of documentation | Every document says GENERATED / NOT EXECUTED; measurement tables are blank; predictions are labelled; no claim that the modular design is faster, simpler or better without a stated criterion | review rule of this week; [11 Performance](11-PERFORMANCE.md) |

Performance is deliberately NOT a requirement of this week: no throughput or latency target exists, and no document claims a difference between the modular app and the baseline. The only stated direction is that the remote fulfilment mode adds a network call (PREDICTED slower per order; blank measurement table).

## 6. Invariants

The first eight are the checks of `GET /lab/consistency` (a violation adds one text to `violations` and sets `consistent` to false); the others are asserted by tests or by the structure.

| Invariant | Statement | Where it is checked |
|---|---|---|
| INV-STOCK-BOUNDS | for every product `onHand >= 0`, `reserved >= 0`, `reserved <= onHand`, `available = onHand - reserved` | `ConsistencyReport` (modular and baseline); the contract tests after parallel orders; S07-03 |
| INV-RESERVED | `reserved(product)` equals the quantity of that product in orders `CONFIRMED` or `INVOICED` | `ConsistencyReport`; S07-01, S07-03, S07-07 |
| INV-ONHAND | `onHand(product)` equals the initial stock minus the quantity in orders `SHIPPED` | `ConsistencyReport`; S07-01 |
| INV-ONE-INVOICE | no order has two invoices | `ConsistencyReport`; S07-06 (duplicate events) |
| INV-INVOICED-HAS-INVOICE | every `INVOICED` or `SHIPPED` order has exactly one invoice | `ConsistencyReport`; S07-01, S07-07 |
| INV-SHIPPED-HAS-SHIPMENT | every `SHIPPED` order has exactly one shipment | `ConsistencyReport`; S07-01, S07-09, S07-10 |
| INV-CANCELLED-HAS-NOTHING | no `CANCELLED` order has an invoice or a shipment (this one detects the out-of-order redelivery hazard of known defect 18) | `ConsistencyReport`; S07-08 (Part A holds, Part B shows the violation) |
| INV-NO-BACKWARDS | an order never moves backwards or out of `CANCELLED`; an event that would is ignored and counted | `OrderStatusPlainTest`, `OrderPlainTest`, `OrderSubscriberPlainTest`; S07-06, S07-08 |
| INV-ONE-SHIPMENT-PER-ORDER | the service holds at most one shipment per `orderId`; a replay returns the same shipment | `InMemoryShipmentStorePlainTest`, `ShipmentContract`; S07-10 |
| INV-MONEY | money is `long` minor units; tax is `(subtotal * 18 + 50) / 100`; order total is the sum of the line totals | `OrderTownContract` tax tests; `InvoiceServicePlainTest` |
| INV-MODULE-BOUNDARY | no class uses the `internal` package of another module; only the declared edges exist; the kernel is framework-free | `ModuleBoundaryTest` (27 tests); the Coupling tool (`cross_area_internal_refs` 0) |
| INV-FIFO | events are delivered in publish order, one dispatch loop, never interleaved between two requests | `InProcessEventBusPlainTest`; `ModularBehaviourTest` |
| INV-LOOPBACK | every listener and every remote call stays on loopback | `StartupChecks` (three apps), `StartupChecksPlainTest` in each app; S07-12 |

## 7. Acceptance criteria

| ID | Criterion (pass/fail statement) | Evidence (all pending: run on the Mac) |
|---|---|---|
| AC-01 | `bash scripts/build.sh all` exits 0 and the three jars exist (C-04) | build output |
| AC-02 | `bash scripts/test.sh all` ends with `failures=0 errors=0` and a `total tests_run` equal to the recount in [10 Testing](10-TESTING.md) (C-05, C-17, C-19) | test output |
| AC-03 | The standard order on both apps: `201`, `SHIPPED`, total 50000, invoice `INV-000001` 59000 with tax 9000, shipment `SHP-000001` with tracking `TRK-000001`, stock P1 3/0/3, consistent (C-06) | S07-01 |
| AC-04 | Every invalid request gets the same status and `error` on both apps; the error body has exactly `status`, `error`, `message` (C-05) | S07-02 |
| AC-05 | A rejected order reserves nothing; two lines are all or nothing; ten parallel orders for the lamp give exactly one 201 and nine 422, stock never below 0 (C-07) | S07-03 |
| AC-06 | Cancel of a `SHIPPED` order is 409 `invalid_transition`; cancel twice is 409; an unknown order 404; a cancel of a `CONFIRMED` order releases its stock (C-07) | S07-04 |
| AC-07 | `ModuleBoundaryTest` passes on the production classes with its declared count, and every one of the seven probes makes its rule fail (C-08) | S07-05 |
| AC-08 | Redelivery of `OrderConfirmed` twice and of the whole log leaves invoices at 1; the duplicate counters grow; consistent (C-09) | S07-06 |
| AC-09 | With `billing` armed the order answers 201 `CONFIRMED`, consistency reports one stuck order and no violation; after disarm `redeliver-failed` ends `SHIPPED`; the baseline answers 500 `order_failed` and sticks (C-10, C-18) | S07-07 |
| AC-10 | With the cancellation delivered first, the late `OrderConfirmed` is ignored: no invoice, no shipment, stock released; the hazard of Part B is reproduced and flagged by `/lab/consistency` (C-11, known defect 18) | S07-08 |
| AC-11 | Remote mode gives the same order, invoice and shipment as in-process mode field by field, and the shipment exists in both processes with the same id (C-12) | S07-09 |
| AC-12 | With the service in `FAIL` or `SLOW` mode the order answers 201 `INVOICED` within a bound (under 10 s); after `NORMAL` one `redeliver-failed` ships it; a replay creates no second shipment (C-13) | S07-10 |
| AC-13 | With the service in `EVOLVED` mode the monolith keeps working and its own shipment view lacks `estimatedDeliveryDays` (C-14) | S07-11 |
| AC-14 | The Coupling tool exits 0 and reports for the modular app `area_cycles` 0, `bidirectional_area_pairs` 0, `cross_area_internal_refs` 0 and above 0 for each on the baseline (PREDICTED; C-15) | S07-12 |
| AC-15 | Startup refuses `ordertown.fulfilment.mode=bogus`, a remote URL that is not loopback or has a path, `read-timeout-ms=5` and `server.address=0.0.0.0`, each with a non-zero exit and a message that names the property (C-16) | S07-12 |
| AC-16 | With the lab flag off every `/lab/**` request answers 404 `not_found` (also with a hostile Host); with it on, a wrong Host is 403 `forbidden_host` and a POST without the header 400 `lab_header_required` (C-16) | S07-02, S07-12, `ModularLabOffTest`, `LabGuardPlainTest` |
| AC-17 | The plain tests run without a Spring context and the modular `*PlainTest` classes contain no `org.springframework` import (C-17) | `scripts/test.sh modular --tests '*PlainTest'`; the Coupling `tests_plain` count |
| AC-18 | `BaselineFlawTest` passes: after the injected billing failure the answer is 500 `order_failed`, one `CONFIRMED` order, stock reserved 2 (C-18) | S07-07, `BaselineFlawTest` |
| AC-19 | The shared contract suites pass: `OrderTownContract` on modular and baseline, `ShipmentContract` on the service (C-05) | `ModularContractTest`, `BaselineContractTest`, `ServiceContractTest` |
| AC-20 | The documented test counts and skipped counts match the recount; nothing is skipped (C-19) | [10 Testing](10-TESTING.md), `test.sh` totals |
| AC-21 | Pattern-to-class tables in the documents name real classes (C-20) | spot check |
| AC-22 | `bash scripts/stop.sh all` leaves nothing running; `bash scripts/health.sh` then exits 2 | stop and health output |
| AC-23 | `bash scripts/run-scenario.sh all` ends with `total=12` and a pass count the learner records; exit status 2 counts as FAIL | `all` summary |
| AC-24 | No secret appears in any file, command line, log or response (NFR-03) | review; `grep` of the repository |

## 8. Acceptance matrix (requirement -> file -> scenario -> test -> evidence)

| Requirement | Implemented in | Scenario | Test (class) | Check | Evidence |
|---|---|---|---|---|---|
| FR-01, FR-20 fixture and reset | modular: `shared/Fixture.java`, `platform/web/LabController.java`; baseline: `config/Fixture.java`, `controller/LabController.java`; service: `api/LabController.java` | S07-01 | `OrderTownContract#labResetRestoresTheFixtureAndClearsEverything`, `InMemoryCatalogPlainTest` | C-05 | pending: run on the Mac |
| FR-02, FR-12 money and tax | modular: `billing/internal/InvoiceService.java`; baseline: `service/BillingService.java` | S07-01 | `OrderTownContract` tax tests, `InvoiceServicePlainTest`, `BillingServicePlainTest` | C-06 | pending: run on the Mac |
| FR-03, FR-18 ids and timestamps | `ordering/internal/OrderIdSequence.java`, `platform/config/ClockConfig.java` | S07-01 | `OrderTownContract#idsFollowTheDocumentedFormats`, `OrderIdSequencePlainTest` | C-05 | pending: run on the Mac |
| FR-04, FR-05, FR-10, FR-13 reads | `catalog/internal/web/CatalogController.java`, `inventory/internal/web/InventoryController.java`, `ordering/internal/web/OrderController.java`, `fulfilment/internal/web/ShipmentController.java` | S07-01, S07-02 | `OrderTownContract` list and read tests, `*ControllerPlainTest` | C-05 | pending: run on the Mac |
| FR-06, FR-07, FR-08 place an order | `ordering/internal/OrderService.java`, `ordering/internal/web/OrderRequestParser.java` | S07-01, S07-02 | `OrderTownContract` validation tests, `OrderServicePlainTest`, `OrderRequestParserPlainTest` | C-05, C-06 | pending: run on the Mac |
| FR-09 all-or-nothing reservation | `inventory/internal/InMemoryInventory.java` | S07-03 | `OrderTownContract#allOrNothingWhenAnyLineFails`, `InMemoryInventoryPlainTest` | C-07 | pending: run on the Mac |
| FR-11, FR-14 cancel and lifecycle | `ordering/internal/Order.java`, `OrderStatus.java`, `OrderSubscriber.java` | S07-04, S07-08 | `OrderPlainTest`, `OrderStatusPlainTest`, `OrderSubscriberPlainTest`, `OrderTownContract` cancel tests | C-07, C-11 | pending: run on the Mac |
| FR-15, FR-16 error body and strict JSON | `platform/web/ApiExceptionHandler.java`, `shared/web/ApiJson.java`; baseline `config/ApiExceptionHandler.java`, `JsonSupport.java` | S07-02 | `ApiJsonPlainTest`, `ApiExceptionHandlerPlainTest`, `JsonSupportPlainTest`, `OrderTownContract#everyErrorBodyHasExactlyStatusErrorMessageInOrder`, `OrderTownContract#malformedJsonAnswers400InvalidRequest` | C-05 | pending: run on the Mac |
| FR-19 lab flag and guard | modular: `shared/web/LabGuard.java`, `platform/web/LabGuardFilter.java`; service: `api/LabGuard.java`, `api/LabGuardFilter.java`; baseline: `config/LabGuardFilter.java` | S07-02, S07-12 | `LabGuardPlainTest` (modular 7, service 9), `LabGuardFilterPlainTest`, `ModularLabOffTest`, `LabOffTest` | C-16 | pending: run on the Mac |
| FR-21, FR-22, FR-23, FR-24 lab endpoints | `platform/web/LabController.java`, `platform/bus/*` | S07-06, S07-07, S07-08 | `ModularBehaviourTest`, `InProcessEventBusPlainTest`, `FailureSwitchPlainTest`, `EventLogPlainTest` | C-09, C-10 | pending: run on the Mac |
| FR-25 consistency | `platform/consistency/ConsistencyReport.java`; baseline `config/ConsistencyReport.java` | S07-01, S07-07, S07-08 | `ConsistencyReportPlainTest` (modular 11, baseline 4), `OrderTownContract#labConsistencyHasThePinnedShapeAndIsConsistentAfterTheStandardOrder` | C-05, C-11 | pending: run on the Mac |
| FR-26, FR-27 the service and its modes | service: `api/ShipmentController.java`, `domain/ShipmentRules.java`, `store/InMemoryShipmentStore.java`, `config/LabMode.java` | S07-10, S07-11 | `ShipmentContract`, `ShipmentRulesPlainTest`, `InMemoryShipmentStorePlainTest`, `LabModesTest` | C-13, C-14 | pending: run on the Mac |
| FR-28, FR-29 extraction and remote client | modular: `fulfilment/FulfilmentPort.java`, `fulfilment/internal/PortSelection.java`, `internal/local/LocalFulfilmentPort.java`, `internal/remote/HttpFulfilmentPort.java` | S07-09, S07-10, S07-11 | `HttpFulfilmentPortAdapterTest` (20), `PortSelectionPlainTest`, `LocalFulfilmentPortPlainTest`, `ModularRemoteModeTest` | C-12, C-13, C-14 | pending: run on the Mac |
| FR-30, FR-31, FR-34 module rule, kernel, rules | `apps/modular/src/test/.../architecture/ArchitectureRules.java`; the module packages | S07-05 | `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest`, `SharedKernelPlainTest` | C-08 | pending: run on the Mac |
| FR-32, FR-33 bus and idempotent consumers | `platform/bus/InProcessEventBus.java`, the four `*Subscriber.java` | S07-06, S07-07, S07-08 | `InProcessEventBusPlainTest`, `BillingSubscriberPlainTest`, `FulfilmentSubscriberPlainTest`, `InventorySubscriberPlainTest`, `OrderSubscriberPlainTest`, `ModularBehaviourTest` | C-09, C-10, C-11 | pending: run on the Mac |
| FR-35 baseline flaws | `apps/baseline/src/main/java/.../baseline/**` | S07-07, S07-12 | `BaselineFlawTest`, `BaselineShapeTest`, `BaselineContractTest` | C-18 | pending: run on the Mac |
| FR-36 Coupling tool | `tools/Coupling.java`, `scripts/compare.sh`, `scripts/tool.sh` | S07-12 | none (checked by S07-12 and by hand) | C-15 | pending: run on the Mac |
| FR-37 startup refusals | `platform/config/StartupChecks.java`, `fulfilment/internal/PortSelection.java`; baseline and service `StartupChecks.java` | S07-12 | `StartupChecksPlainTest` (modular 9, baseline 2, service 5), `PortSelectionPlainTest` | C-16 | pending: run on the Mac |
| FR-38, FR-39 scripts and scenarios | `scripts/*.sh`, `scenarios/S07-*.sh` | all | none (the scenarios are the tests of the scripts) | C-04, C-19 | pending: run on the Mac |
| FR-40 independent builds and shared contract | `apps/*/pom.xml`, `contract/` | S07-01 | `ModularContractTest`, `BaselineContractTest`, `ServiceContractTest` | C-03, C-05 | pending: run on the Mac |

## 9. Assumptions

| ID | Assumption (label ASSUMPTION unless stated) |
|---|---|
| AS-01 | One learner, one machine, loopback only; no concurrent users other than the scripted bursts of S07-03 |
| AS-02 | Java 21 and Maven 3.9.x are installed; the first build has internet access to download dependencies (UNVERIFIED, C-01, C-02, C-03) |
| AS-03 | Spring Boot 4.0.0 resolves with the starters `spring-boot-starter-webmvc`, `-actuator`, `-test`, and its APIs (Spring 7, Tomcat 11, Jackson 3 `tools.jackson`) behave as the code assumes (UNVERIFIED, C-01, C-04) |
| AS-04 | ArchUnit 1.4.1 resolves, its API names exist and it reads Java 21 class files; its behaviour on empty selections is as the guard tests assume (UNVERIFIED, C-02, known defect 7) |
| AS-05 | `build-helper-maven-plugin` 3.6.0 adds the shared `contract/src/test/java` folder to each build (UNVERIFIED, C-03) |
| AS-06 | Process memory is volatile: a restart of an app loses all state; the lab reset is the supported way to return to the fixture |
| AS-07 | All events are small and the log keeps at most 1000 envelopes; the order volume of the lab is far below that |
| AS-08 | The clock is monotonic enough that two events of one request carry non-decreasing times; only the ids define the event order |
| AS-09 | Stock is shared by all customers (one warehouse); a reservation is released only by an event (`OrderCancelled`) or committed by `OrderShipped` |
| AS-10 | Nothing in the lab is production advice: there is no authentication, no retry policy, no outbox; the documents say where each belongs (known defects 3, 5, 10) |

## 10. Scope and non-goals

In scope: the HTTP contract of section 4 on two OrderTown apps and the service, the module rule with executable rules and probes, the event vocabulary and the in-process bus, idempotent consumers, the order state machine, the all-or-nothing reservation, the extraction behind `FulfilmentPort`, bounded remote calls with recovery by redelivery, a backward-compatible contract evolution, a measured tightly coupled baseline, the Coupling tool and the lab guard.

Non-goals (named so nobody looks for them):

- No database, no schema-per-module, no transactions across modules: data ownership is shown by module-private in-memory stores ([ADR-015](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md)); the next step is documented, not built.
- No outbox, no persistence of undelivered events, no message broker: the bus is in-process and synchronous (known defect 3); a broker belongs to a later week.
- No retry, no circuit breaker, no connection-pool tuning for the remote client (known defect 10).
- No authentication, authorisation, TLS or rate limiting (known defect 5); the lab guard is not authentication.
- No Spring Modulith dependency: the same boundary checks are written with ArchUnit ([ADR-002](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), known defect 9).
- No throughput or latency claim and no claim that the modular design is better than the baseline: the criterion is stated per metric and the measurement tables are blank.
- No causal ordering of redelivery (known defect 18, OPEN); no event versioning.
- No real payment, tax, carrier or warehouse; no personal data; no user interface.
- No Docker, no Compose, no container, no Node.js.

## 11. Open items that change a requirement

The 40 known defects (items 1 to 40) are listed in [17 section 8](17-VERIFICATION.md) (all OPEN). Those that qualify a requirement of this file: defect 4 (FR-06, FR-14: `201` can carry `CONFIRMED` or `INVOICED`), 16 and 19 (FR-03: ids after a rejection), 18 (FR-14, FR-22, INV-CANCELLED-HAS-NOTHING: redelivery is not causally ordered), 20 (FR-25: a transient window in the consistency report during a concurrent order), 21 (FR-27: a wrong method in `FAIL` mode answers 405), 22 (FR-29: the 64 KiB cap and the request timeout limits), 23 (FR-33: `BillingSubscriber` marks the event processed before it publishes), 24 (FR-26, FR-28: the in-process port and the service differ on the same `orderId` with different lines), 26 (FR-15: Boot's JSON shape for protocol-level errors).
