# Week 07 - OrderTown Modular Shop Lab: one modular monolith, one tightly coupled baseline, one extracted service

Verified locally on Apple Silicon with Java 21. All 600 Maven tests and all 12 lab scenarios passed, including all 713 scenario assertions. Some sections retain the original predictions and estimates.

Part of the Senior Architect Masterclass. Repository-wide files live in `../00-foundation/` ([README](../00-foundation/README.md), [ROADMAP](../00-foundation/ROADMAP.md), [PROGRESS](../00-foundation/PROGRESS.md), [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md),
[CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md), [CLOUD_EQUIVALENCE](../00-foundation/CLOUD_EQUIVALENCE.md), [ARCHITECTURE_CATALOG](../00-foundation/ARCHITECTURE_CATALOG.md), [TECHNOLOGY_DECISION_MATRIX](../00-foundation/TECHNOLOGY_DECISION_MATRIX.md),
[repository SCENARIO_COVERAGE](../00-foundation/SCENARIO_COVERAGE.md)). The Week 07 scenario map is [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md). The design contract of this week is [GENERATION_BRIEF.md](GENERATION_BRIEF.md). The previous week (the four architecture styles and ArchUnit as a fitness function) starts at [../week-06/README.md](../week-06/README.md); this week never reads a file of another week at run time.

## 1. What this lab is

OrderTown is a small, fictional online shop. A customer places an order; the inventory module reserves stock; the billing module issues a simulated invoice; the fulfilment module ships. The lab implements this ONE business flow three times, as three independent Spring Boot applications that share nothing at run time:

1. a **modular monolith** (`apps/modular`): five modules (`catalog`, `ordering`, `inventory`, `billing`, `fulfilment`) with enforced boundaries, a shared kernel that publishes the language of events, and an in-process event bus;
2. a deliberately **tightly coupled baseline** (`apps/baseline`): the SAME HTTP contract written the way a growing codebase drifts (packages by technical layer, one synchronous call chain, shared repositories, cycles), kept as the measured counter-example;
3. the **extracted fulfilment service** (`apps/fulfilment-service`): the module `fulfilment` moved behind the explicit interface `FulfilmentPort` into its own process, with a backward-compatible contract evolution and bounded remote calls.

The lesson is **module boundaries and what it costs to extract a module**: a public root package versus an `internal` package, ArchUnit as an executable fitness function with violation probes, a shared kernel, domain events as the only way modules talk besides two allowed API edges, idempotent consumers, an order state machine that ignores late events, an all-or-nothing stock reservation, a tolerant reader, bounded timeouts and recovery by redelivery. It is not a throughput contest: no document claims that the modular design is faster, simpler or better than the baseline without stating the criterion, and the remote fulfilment mode adds a network call (PREDICTED direction, blank measurement table in [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md)).

There is NO database and NO Docker in this week. Every module owns private in-memory state; "each module owns its data" is shown by module-private stores, and schema-per-module is the documented next step, not built ([ADR-015](docs/adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md)). A restart loses everything. Every product, customer, invoice and shipment is invented; money is `long` minor units, never `double`; no secret exists anywhere (no token, no password).

The business story (fictional): customer `C-100` orders 2 x `P1` "Notebook" (INR 250.00 each, stock 5; the second product is `P2` "Desk Lamp", INR 1,200.00, stock 1). The order total is 50000 minor units; tax is 18 percent rounded half up with integer arithmetic, `(subtotal * 18 + 50) / 100 = 9000`; the invoice `INV-000001` is 59000; the shipment `SHP-000001` carries the tracking code `TRK-000001`; the order ends `SHIPPED`; stock of `P1` ends on hand 3, reserved 0, available 3 (while the order is `CONFIRMED` it is on hand 5, reserved 2, available 3).

| Question | Where the lab answers it | Scenario |
|---|---|---|
| Do a modular monolith and a tangled baseline give the same behaviour? | one contract suite (`OrderTownContract`, 60 declared tests) run once per app; the same HTTP scripts against two JVMs | S07-01, S07-02 |
| Can the inventory invariant survive a rejection, two lines and a race for the last unit? | all-or-nothing reservation, 10 parallel orders for one lamp, `/lab/consistency` | S07-03 |
| Can a forbidden dependency be caught by a machine? | 21 ArchUnit rule factories in `ArchitectureRules`, 27 tests in `ModuleBoundaryTest`, seven violation probes | S07-05 |
| Does a duplicate or late event corrupt anything? | idempotent consumers, the order state machine, ignored-and-counted events | S07-06, S07-08 |
| What happens when a listener fails? | sticky failure switch, `201` with a stuck order, `redeliver-failed`, contrast with the baseline's `500 order_failed` | S07-07 |
| What does extraction change? | `ordertown.fulfilment.mode=remote`, `HttpFulfilmentPort`, FAIL and SLOW modes, EVOLVED contract | S07-09, S07-10, S07-11 |
| Is "less coupled" a slogan or a number? | the Coupling tool on both source trees, with its limits stated | S07-12 |
| Does it start safely? | startup refusals that name the property, lab off by default, lab guard (flag, Host, custom header) | S07-02, S07-12 |

## 2. The three applications and their ports

| App | Folder | Jar (after `build.sh`) | Port (127.0.0.1, cleartext HTTP) | Root package | Lab flag |
|---|---|---|---|---|---|
| modular | `apps/modular` | `ordertown-modular.jar` | 20701 | `com.senior.ordertown` (main class `OrderTownApplication`) | `ordertown.lab.enabled` |
| baseline | `apps/baseline` | `ordertown-baseline.jar` | 20702 | `com.senior.ordertown.baseline` (`BaselineApplication`) | `ordertown.lab.enabled` |
| fulfilment service | `apps/fulfilment-service` | `fulfilment-service.jar` | 20703 | `com.senior.fulfilment` (`FulfilmentServiceApplication`) | `fulfilment.lab.enabled` |

The ports follow the rule `20000 + week * 100 + n` and are fixed: `start.sh` has no `--port` and refuses one. All three bind `127.0.0.1` only (`server.address=127.0.0.1`; a different value is refused at startup). The three apps may run at the same time (three JVMs at `-Xmx256m` by default: about 0.8 GB of heap limits, ESTIMATE, not a measurement). The Spring tests start their OWN servers on random ports and need no running app. The three Maven builds are independent (own `pom.xml`, own `target/`, no parent POM shared, no aggregation).

```mermaid
flowchart LR
    Client["curl, scenarios, contract suites (SIMULATED clients on this Mac)"] -->|"HTTP /api/v1 on 127.0.0.1:20701"| M["modular monolith :20701 (5 modules, in-process bus, in-memory stores)"]
    Client -->|"HTTP /api/v1 on 127.0.0.1:20702"| B["tightly coupled baseline :20702 (layers, shared repositories)"]
    Client -->|"HTTP /api/v1/shipments on 127.0.0.1:20703"| F["extracted fulfilment service :20703 (in-memory shipments)"]
    M -.->|"only in remote mode: POST /api/v1/shipments, connect 500 ms, request 2000 ms, no retry"| F
    Contract["contract/ shared test sources"] -.->|"compiled into each app by build-helper-maven-plugin (UNVERIFIED, C-03)"| M
    Contract -.-> B
    Contract -.-> F
    Coupling["tools/Coupling.java (reads source text, writes nothing)"] -.-> M
    Coupling -.-> B
```

Nothing in the diagram is a real shop, payment provider or carrier: the carrier name `SIMPOST` is invented and every call stays on this machine.

## 3. Architecture summary

Java 21, Spring Boot 4.0.0 (pinned, UNVERIFIED, check C-01), Spring MVC on Tomcat, Spring Boot Actuator (health only), Jackson 3 (`tools.jackson`), ArchUnit core library `com.tngtech.archunit:archunit:1.4.1` (UNVERIFIED, check C-02; the core library only, rules are called from plain JUnit tests), `java.net.http.HttpClient` for the remote fulfilment client, Maven without a wrapper,
no Mockito, no JPA, no Spring Data, no database driver, no Spring Modulith dependency ([ADR-002](docs/adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md): Modulith 2.x for Boot 4 could not be checked; the same boundary checks are written with ArchUnit and the Modulith mapping is documented).

The module rule of the modular app (the same words in [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) and [ADR-003](docs/adr/ADR-003-module-public-api-and-internal-package-convention.md)):

| Package | Role | May use |
|---|---|---|
| `com.senior.ordertown.<m>` (module root, `m` in `catalog`, `ordering`, `inventory`, `billing`, `fulfilment`) | the PUBLIC API of module `m`: interfaces, view and command records, exceptions; no Spring annotation on an API type | see the edge table below |
| `com.senior.ordertown.<m>.internal` and its subpackages | PRIVATE: implementation, in-memory store, event subscriber, controller (`internal.web`), adapters (`fulfilment.internal.local` and `.remote`) | its own module and `shared` |
| `com.senior.ordertown.shared` | the SHARED KERNEL, the published language: error kinds, `DomainException`, `StockLine`, the sealed `DomainEvent` types, `EventEnvelope`, `EventPublisher`, `EventSubscriber`, `Resettable`, `Fixture`; framework-free | nothing |
| `com.senior.ordertown.shared.web` | web support (`ApiJson`, `LabGuard`); may use Spring and Jackson | the kernel |
| `com.senior.ordertown.platform` | the COMPOSITION ROOT: `bus` (`InProcessEventBus`, `EventLog`, `FailureSwitch`), `web` (`ApiExceptionHandler`, `LabController`, `LabGuardFilter`), `config` (`OrderTownProperties`, `StartupChecks`, `ClockConfig`), `consistency` (`ConsistencyReport`) | every module API and `shared`, never an `internal` package |

Allowed module edges (everything else is forbidden and rule-checked): `ordering` -> `catalog`, `inventory`, `shared`; `catalog`, `inventory`, `billing`, `fulfilment` -> `shared` only; `shared` -> nothing; `platform` -> every module API and `shared`; no module -> `platform`. Modules talk synchronously ONLY through the two API edges (`ordering` -> `catalog` for product and price, `ordering` -> `inventory` for the reservation); everything else is a domain event through `EventPublisher` and `EventSubscriber`.

```mermaid
flowchart TB
    subgraph PLATFORM["platform (composition root): bus, web, config, consistency"]
        BUS["InProcessEventBus: FIFO, one dispatch loop, isolated delivery"]
    end
    ORD["ordering"] -->|"API edge 1: product and price"| CAT["catalog"]
    ORD -->|"API edge 2: reserve stock"| INV["inventory"]
    ORD -.->|"publishes OrderConfirmed, OrderCancelled"| BUS
    BUS -.->|"every subscriber gets every envelope"| BIL["billing: InvoiceIssued"]
    BUS -.-> FUL["fulfilment: OrderShipped"]
    BUS -.-> INV
    BUS -.-> ORD
    FUL -->|"FulfilmentPort"| LOCAL["LocalFulfilmentPort (in-process, default)"]
    FUL -.->|"mode remote"| REMOTE["HttpFulfilmentPort -> service :20703"]
    SHARED["shared kernel: events, envelope, ports, errors"]
    ORD --> SHARED
    CAT --> SHARED
    INV --> SHARED
    BIL --> SHARED
    FUL --> SHARED
```

The standard order as the modular app runs it (a diagram of the flow, not a trace of a run):

```mermaid
sequenceDiagram
    participant C as curl or contract suite
    participant O as ordering (OrderService)
    participant CA as catalog
    participant I as inventory
    participant B as platform bus
    participant BI as billing subscriber
    participant F as fulfilment subscriber
    C->>O: POST /api/v1/orders, 2 x P1
    O->>CA: find P1 (price 25000)
    O->>I: reserve ORD-000001 (all or nothing)
    O->>B: publish OrderConfirmed (EVT-000001)
    B->>BI: deliver, billing issues INV-000001 (59000), publishes InvoiceIssued
    B->>F: deliver InvoiceIssued (EVT-000002): FulfilmentPort.ship, publishes OrderShipped
    B->>I: deliver OrderShipped (EVT-000003): commit the reservation
    B->>O: deliver InvoiceIssued then OrderShipped: INVOICED then SHIPPED
    O-->>C: 201, order read AFTER all synchronous delivery, status SHIPPED
```

Order lifecycle (every other transition is `409 invalid_transition`; an event that would move an order backwards or out of `CANCELLED` is ignored and counted, never applied): `CONFIRMED` -> `INVOICED` -> `SHIPPED`, and `CONFIRMED` -> `CANCELLED`. If a downstream listener failed, the `201` still answers with the state reached: `CONFIRMED` when billing failed, `INVOICED` when fulfilment failed; the consistency report counts such orders as `stuckOrders` (informational, not a violation) until redelivery heals them.

The baseline in one paragraph: packages `controller`, `service`, `repository`, `model`, `config`; `OrderService.place` calls the inventory, invoice, shipment and product repositories directly and then `BillingService.issueInvoice` and `ShipmentService.ship`; `BillingService` and `ShipmentService` call back into the order side; the model records are shared mutable classes. Every flaw is a documented teaching item (the code comments say "BASELINE FLAW"); a failure armed with `POST /lab/fail?listener=billing` makes the order answer `500 order_failed` while the order stays `CONFIRMED` and the stock stays reserved ([docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md), known defect 13).

## 4. Interfaces

### 4.1 REST of the modular app and the baseline (identical contract; base path `/api/v1`; bodies must be `application/json`)

| Method and path | Success | Failures (status `error`) |
|---|---|---|
| `GET /api/v1/products`, `/products/{id}` | 200 `{"products":[{"id","name","priceMinor","currency":"INR"}]}` ordered by id, or one product | 404 `product_not_found` (also for an id that does not match the id regex) |
| `GET /api/v1/stock`, `/stock/{productId}` | 200 `{"stock":[{"productId","onHand","reserved","available"}]}` ordered by productId, or one stock object | 404 `product_not_found` |
| `POST /api/v1/orders` body `{"customerId","lines":[{"productId","quantity"}]}` | 201 the order object, read AFTER all synchronous event delivery (normally `SHIPPED`; `CONFIRMED` or `INVOICED` when a downstream listener failed) | 415 `unsupported_media_type`; 400 `invalid_request`; 422 `invalid_lines`; 422 `invalid_quantity`; 404 `product_not_found`; 422 `insufficient_stock` (nothing is reserved: all or nothing) |
| `GET /api/v1/orders/{id}`, `GET /api/v1/orders` | 200 the order, or `{"orders":[...]}` ordered by orderId | 404 `order_not_found` (also for an id that does not match `^ORD-[0-9]{6}$`) |
| `POST /api/v1/orders/{id}/cancel` (no body) | 200 the order with `CANCELLED`, stock released | 404 `order_not_found`; 409 `invalid_transition` (status is not `CONFIRMED`) |
| `GET /api/v1/invoices`, `/invoices/{orderId}` | 200 `{"invoices":[...]}` or one invoice | 404 `invoice_not_found` |
| `GET /api/v1/shipments`, `/shipments/{orderId}` | 200 `{"shipments":[...]}` or one shipment | 404 `shipment_not_found` |
| `GET /actuator/health` | 200 `{"status":"UP"}` (health only, no details) | |
| unknown path, wrong method, unexpected exception | | 404 `not_found`, 405 `method_not_allowed`, 500 `internal_error` |

Every failure has the body `{"status":422,"error":"insufficient_stock","message":"..."}` (exactly these three fields, in this order; only status and `error` are contractual, message texts are free). Check order of `POST /orders`: media type, JSON shape and id patterns, `invalid_lines`, `invalid_quantity`, product existence (line order), stock. JSON is read strictly (malformed, trailing tokens, unknown or duplicate properties, wrong types, a missing field, a non-integral or out-of-range number, an id that does not match its regex: 400 `invalid_request`). The full table with field orders is in [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md).

### 4.2 REST of the fulfilment service (port 20703)

| Method and path | Success | Failures |
|---|---|---|
| `POST /api/v1/shipments` body `{"orderId","lines":[{"productId","quantity"}]}` | 201 `{"shipmentId","orderId","carrier":"SIMPOST","trackingCode","status":"SHIPPED"}`; the same `orderId` with the SAME lines is a replay: 200, the same body, header `Idempotent-Replay: true`, no new shipment | 415; 400 `invalid_request`; 422 `invalid_lines` (also a quantity outside 1..100: the service has no `invalid_quantity`); 409 `shipment_conflict` (same orderId, different lines) |
| `GET /api/v1/shipments/{orderId}` | 200 the same object | 404 `shipment_not_found` |
| `GET /actuator/health` | 200 `{"status":"UP"}` (unaffected by the lab mode) | |

### 4.3 Lab endpoints (only with the lab flag on; otherwise 404 `not_found` for every method)

The guard order is part of the contract: flag off -> 404 `not_found` (before everything, so a probe cannot tell that a guard exists); then the `Host` header must be `127.0.0.1:<port>` or `localhost:<port>` -> otherwise 403 `forbidden_host`; then every POST must carry `X-OrderTown-Lab: 1` -> otherwise 400 `lab_header_required`. The guard runs before any controller. POST bodies are empty. No CORS configuration exists anywhere. The guard is not authentication ([docs/12-SECURITY.md](docs/12-SECURITY.md), known defect 5).

| Endpoint | App | Effect |
|---|---|---|
| `POST /lab/reset` | modular, baseline, service | 200 `{"status":"reset"}`: fixture restored (P1 5, P2 1), all orders, invoices, shipments, the event log, the processed-event and cancelled-order sets deleted, every sequence restarted, the failing listener cleared (service: shipments and sequence cleared, mode `NORMAL`) |
| `POST /lab/fail?listener=billing\|fulfilment\|inventory\|ordering\|none` | modular, baseline | 200 `{"failingListener":"..."}`; STICKY until `none` or a reset; 400 `invalid_request` otherwise (the baseline accepts only `billing`, `fulfilment`, `none`) |
| `POST /lab/redeliver?eventId=EVT-000001` | modular only | 200 `{"eventId":"...","deliveries":N}` (N is 4 on a fresh reset: billing, fulfilment, inventory, ordering); 404 `event_not_found`; 400 `invalid_request` for a malformed id |
| `POST /lab/redeliver-failed` | modular only | 200 `{"redelivered":N,"stillFailing":M}`: every `FAILED` delivery again, only to its subscriber, oldest event first |
| `GET /lab/events` | modular only | 200 `{"events":[{"eventId","type","orderId","occurredAt","deliveries":[{"subscriber","status"}]}]}`, oldest first, last 1000 at most |
| `GET /lab/info` | all three | modular and baseline: `{"application","fulfilmentMode","failingListener","labEnabled"}`; service: `{"service":"fulfilment","mode":"NORMAL","labEnabled":true}` |
| `GET /lab/consistency` | modular, baseline | 200 `{"consistent","violations","products","orders","invoices","shipments","stuckOrders","duplicateEventsIgnored"}` (baseline: counters all 0) |
| `POST /lab/mode?name=NORMAL\|FAIL\|SLOW\|EVOLVED` | service only | 200 `{"mode":"..."}`; sticky: FAIL answers 503 `service_unavailable`, SLOW delays by `fulfilment.lab.slow-ms`, EVOLVED adds `"estimatedDeliveryDays":2` after `status` |

The exact guard rules, the baseline's 404 for the modular-only paths, and the recovery recipes are in [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md); every property is in [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md).

### 4.4 Tools

| Tool | What |
|---|---|
| `bash scripts/compare.sh [--format flat\|table]` | runs `java tools/Coupling.java --app modular=apps/modular:package --app baseline=apps/baseline:name`: per app `classes`, `areas_with_classes`, `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `fan_out_max`, `fan_out_avg_x100`, `cross_area_internal_refs`, `main_files`, `main_lines`, `test_files`, `test_methods`, `tests_plain`, `tests_with_spring`; reads source text, never writes a file, gives no verdict (known defect 14, [ADR-014](docs/adr/ADR-014-coupling-tool-metrics-and-their-limits.md)) |
| `bash scripts/tool.sh --app NAME=PATH:STYLE ...` | the same tool with your own arguments (`STYLE` is `package` or `name`) |

## 5. Prerequisites

| Need | Version | Why | Check |
|---|---|---|---|
| macOS on Apple Silicon (the scripts target macOS and bash 3.2; they are not expected to work under Windows Git Bash, known defect 15) | any supported release (ESTIMATE: 13 or later) | target machine | `uname -m` prints `arm64` |
| JDK | 21 (the scripts accept major version 21 only and never read or change `JAVA_HOME`) | build, tests, runtime, Coupling tool | `java -version` |
| Maven | 3.9.x | three independent builds; no wrapper | `mvn -v` |
| curl | any | requests, health, scenarios | `curl --version` |
| `lsof` | part of macOS | `start.sh` prints the owner of a busy port | `lsof -v` |
| Internet access on the first build and test run | | Maven downloads the pinned dependencies (Spring Boot 4.0.0, ArchUnit 1.4.1, `build-helper-maven-plugin` 3.6.0; UNVERIFIED, C-01, C-02, C-03) | |
| NOT needed | | no Docker, no Compose, no database, no Node.js, no sudo | |

Nothing is installed by any script. Details, versions, disk and memory: [docs/02-SETUP.md](docs/02-SETUP.md).

## 6. Quick start

All commands run from `week-07` (the folder of this README; the parent folder name contains a space, so quote paths in your own shell). Output shown is PREDICTED.

### 6.1 Check the tools, build, run the tests

```bash
# working directory: week-07
java -version
mvn -v
bash scripts/build.sh all
bash scripts/test.sh all
```

PREDICTED: `build.sh` runs three Maven builds, prints `artefact ok:` for each jar and ends with `build complete: modular baseline fulfilment`, exit 0 (tests are not compiled by the build, `-Dmaven.test.skip=true`, known defect 15). `test.sh all` runs the suites without any running app and ends with
`total tests_run=N failures=0 errors=0 skipped=0`; the declared numbers are in section 8 and [docs/10-TESTING.md](docs/10-TESTING.md). The numbers are blank until you run it.

### 6.2 Start the apps

```bash
# working directory: week-07
bash scripts/start.sh --app modular --lab
bash scripts/start.sh --app baseline --lab
bash scripts/start.sh --app fulfilment --lab
bash scripts/health.sh
```

PREDICTED output of the starts, one line each: `started app=modular mode=in-process lab=true url=http://127.0.0.1:20701`, the same for `baseline` (`url=http://127.0.0.1:20702`) and `app=fulfilment mode=service lab=true url=http://127.0.0.1:20703`. PREDICTED `health.sh` output (the mode and lab values come from the files `start.sh` wrote under `.run/`):

```text
app=modular port=20701 status=UP mode=in-process lab=true
app=baseline port=20702 status=UP mode=in-process lab=true
app=fulfilment port=20703 status=UP mode=service lab=true
HEALTHY
```

### 6.3 The standard order on both OrderTown apps

```bash
# working directory: week-07
for p in 20701 20702; do
  curl -sS -i -X POST "http://127.0.0.1:$p/api/v1/orders" \
    -H 'Content-Type: application/json' \
    -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}'
  echo
done
curl -sS http://127.0.0.1:20701/api/v1/invoices/ORD-000001; echo
curl -sS http://127.0.0.1:20701/api/v1/shipments/ORD-000001; echo
curl -sS http://127.0.0.1:20701/api/v1/stock/P1; echo
```

PREDICTED for each port: status `201`, body `{"orderId":"ORD-000001","customerId":"C-100","status":"SHIPPED","lines":[{"productId":"P1","quantity":2,"unitPriceMinor":25000,"lineTotalMinor":50000}],"totalMinor":50000,"currency":"INR","createdAt":"<UTC time with Z>"}` (the timestamp is ILLUSTRATIVE).
PREDICTED invoice `{"invoiceId":"INV-000001","orderId":"ORD-000001","subtotalMinor":50000,"taxMinor":9000,"totalMinor":59000,"currency":"INR","issuedAt":"<UTC>"}`, shipment `{"shipmentId":"SHP-000001","orderId":"ORD-000001","carrier":"SIMPOST","trackingCode":"TRK-000001","status":"SHIPPED","shippedAt":"<UTC>"}`, stock `{"productId":"P1","onHand":3,"reserved":0,"available":3}`.

### 6.4 Read the event log, break a listener, heal it (modular app)

```bash
# working directory: week-07
bash scripts/reset.sh modular
curl -sS http://127.0.0.1:20701/lab/events; echo
curl -sS -X POST -H 'X-OrderTown-Lab: 1' "http://127.0.0.1:20701/lab/fail?listener=billing"; echo
curl -sS -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}'; echo
curl -sS http://127.0.0.1:20701/lab/consistency; echo
curl -sS -X POST -H 'X-OrderTown-Lab: 1' "http://127.0.0.1:20701/lab/fail?listener=none"; echo
curl -sS -X POST -H 'X-OrderTown-Lab: 1' http://127.0.0.1:20701/lab/redeliver-failed; echo
curl -sS http://127.0.0.1:20701/api/v1/orders/ORD-000001; echo
```

PREDICTED: after the reset `GET /lab/events` answers `{"events":[]}`; `{"failingListener":"billing"}`; the order answers `201` with `"status":"CONFIRMED"` (the injected failure is recorded `FAILED` and never reaches the client); the consistency report says `"consistent":true` with `"stuckOrders":1` and P1 on hand 5, reserved 2, available 3; after `none`, `redeliver-failed` answers `{"redelivered":N,"stillFailing":0}` with N at least 1; the order is then `SHIPPED` and P1 is on hand 3, reserved 0.
On the baseline the same arming makes the order answer `500 order_failed` and the order stays `CONFIRMED` with its stock reserved: only `POST /api/v1/orders/{id}/cancel` heals it (S07-07).

### 6.5 Extract fulfilment into the service, compare, scenarios, stop

```bash
# working directory: week-07
bash scripts/stop.sh modular
bash scripts/start.sh --app modular --lab --fulfilment-mode remote
bash scripts/reset.sh all
curl -sS http://127.0.0.1:20701/lab/info; echo
curl -sS -X POST http://127.0.0.1:20701/api/v1/orders -H 'Content-Type: application/json' -d '{"customerId":"C-100","lines":[{"productId":"P1","quantity":2}]}'; echo
curl -sS http://127.0.0.1:20703/api/v1/shipments/ORD-000001; echo
bash scripts/compare.sh --format table
bash scripts/stop.sh all
```

PREDICTED: `/lab/info` shows `"fulfilmentMode":"remote"`; the order answers `201` with `SHIPPED` and the SAME shipment id `SHP-000001` exists in the service (it is created by the service, not by the monolith); the Coupling table is blank until run (the predicted directions are in section 9); `stop.sh all` prints one `stopped` line per running app and exits 0.
The monolith's remote client has a connect timeout of 500 ms, a request timeout of 2000 ms and no retry: if the service is down the order still answers `201` with `INVOICED` and `POST /lab/redeliver-failed` ships it after the service is back (S07-10).

```bash
# working directory: week-07
bash scripts/run-scenario.sh list
bash scripts/run-scenario.sh S07-08
bash scripts/run-scenario.sh all
```

Every scenario starts and stops the apps it needs itself (a scenario stops a running instance of the SAME app first, because it needs its own configuration); `all` stops every app before each scenario and after the last one, never builds anything and counts exit status 2 (precondition missing: a jar is not built) as FAIL.

## 7. Scenarios

Each scenario script has the full header (business impact, prerequisites, commands, assertions, PREDICTED outcome, hypotheses, fix, rollback, cleanup, runtime ESTIMATE, production adaptation); the narrative is in [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md).
Assertion counts are from the scenario headers; none was run. Exit status of a scenario: 0 pass (or skipped), 1 an assertion failed, 2 a precondition is missing (nothing asserted).

| ID | Title | Needs (built jars; the scenario starts the apps itself) | Assertions | What it proves |
|---|---|---|---|---|
| S07-01 | The standard order in the modular app and the baseline | modular, baseline | 50 | before 5/0, after order `SHIPPED`, total 50000, invoice 59000 (tax 9000), shipment `SHP-000001`, stock 3/0/3, consistent |
| S07-02 | Invalid requests are refused the same way, and the lab guard holds | modular, baseline | 294 | the same status and `error` for every invalid request on both apps, error body of exactly three fields, guard answers |
| S07-03 | The inventory invariant | modular, baseline | 54 | a rejection reserves nothing, two lines are all-or-nothing, a race for the last unit has one winner (1 x 201, 9 x 422), consistency stays true |
| S07-04 | The order lifecycle | modular, baseline | 52 | cancel of a `SHIPPED` order 409, cancel twice, unknown order 404, a cancel of a `CONFIRMED` order releases stock |
| S07-05 | Module boundaries are enforced by tests | Maven, JDK (no app) | 10 | `ModuleBoundaryTest` and `ModuleBoundaryViolationProbeTest` pass with their declared counts; the manual experiment |
| S07-06 | A duplicate event does not duplicate anything | modular | 31 | redelivery of `OrderConfirmed` twice and of the whole log: invoices stay 1, the duplicate counters grow, consistent |
| S07-07 | A failing listener heals by redelivery (modular) and sticks (baseline) | modular, baseline | 50 | 201 with `CONFIRMED`, a stuck order, `redeliver-failed`; baseline 500 `order_failed` and a stuck order |
| S07-08 | Late events: cancellation first, and the hazard of known defect 18 | modular | 35 | Part A: no invoice, no shipment for a cancelled order; Part B: redelivery in event order invoices a cancelled order and the report flags it |
| S07-09 | Extraction changes nothing for the customer | modular, fulfilment | 30 | remote mode equals in-process mode field by field; the shipment exists in both processes with the same id |
| S07-10 | A failing or slow service leaves the order `INVOICED` within a bound | modular, fulfilment | 37 | FAIL and SLOW modes, bounded time, `redeliver-failed` ships, no duplicate shipment |
| S07-11 | Backward-compatible contract evolution | modular, fulfilment | 17 | EVOLVED adds `estimatedDeliveryDays`; the monolith keeps working (tolerant reader) and does not show the field |
| S07-12 | The Coupling tool, startup refusals, lab off, lab guard | modular, baseline | 53 | PREDICTED directions of the tool, six refusals that name the property, 404 with the lab off, guard answers |

The total is 713 assertions (50 + 294 + 54 + 52 + 10 + 31 + 50 + 35 + 30 + 37 + 17 + 53). The scenario map by requirement is [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md).

## 8. Tests in one table

Own declared `@Test` methods, counted by reading the files while writing this README (the recount belongs to [docs/10-TESTING.md](docs/10-TESTING.md); all PREDICTED to pass, none executed). There is no database, so nothing is skipped for lack of one: the remote-mode and extraction tests use a fake JDK `HttpServer` or the real service in scenarios.

| Suite | Own declared tests | Notes |
|---|---|---|
| modular: plain tests (no Spring context) | 69 shared and platform + 91 catalog, inventory, ordering + 105 billing and fulfilment (includes `HttpFulfilmentPortAdapterTest` 20 and `PortSelectionPlainTest` 5) | `*PlainTest` classes have no `org.springframework` import; `HttpFulfilmentPortAdapterTest` runs against a fake `com.sun.net.httpserver.HttpServer` |
| modular: `ModuleBoundaryTest` / `ModuleBoundaryViolationProbeTest` | 27 / 13 | ArchUnit as a fitness function: one test per rule plus non-empty-selection guards; the probes are test-only classes that must make a rule fail |
| modular: Spring tests | `ModularBehaviourTest` 27, `ModularLabOffTest` 4, `ModularRemoteModeTest` 8 | events through HTTP, lab off, remote mode against a fake service; `ModularContractTest` has 0 own tests (it extends the shared suite) |
| modular total (own) | 344 | |
| baseline | `BaselineFlawTest` 8, `BaselineShapeTest` 8, 40 plain | `BaselineContractTest` has 0 own tests; the flaw tests PIN behaviour that must never be copied |
| baseline total (own) | 56 | |
| fulfilment service | `ShipmentRulesPlainTest` 12, `StrictBodyReaderPlainTest` 12, `InMemoryShipmentStorePlainTest` 10, `StartupChecksPlainTest` 5, `LabGuardPlainTest` 9, `LabModesTest` 8, `LabOffTest` 4 | `ServiceContractTest` has 0 own tests |
| fulfilment service total (own) | 60 | |
| shared `OrderTownContract` | 60 (run once in modular, once in baseline) | lives once under `contract/`, compiled into each app by `build-helper-maven-plugin` (UNVERIFIED, C-03) |
| shared `ShipmentContract` | 20 (run in the service) | |
| Own total / executions | 460 own; 460 + 60 + 60 + 20 = 600 declared executions (modular 404, baseline 116, service 80) | PREDICTED, UNVERIFIED; `test.sh all` prints the real total |

## 9. How to read results

- A scenario PASS proves only what it asserts: a status, an error code, a count, an equality. It does not prove that the system is fast, safe or production ready. The contract suites and the scenarios compare BEHAVIOUR; no document claims a throughput or latency difference between the modular app and the baseline, and every such number is BLANK until measured. The remote fulfilment mode adds a network call: PREDICTED direction slower per order, because an in-process method call becomes an HTTP round trip with connection setup; the prediction would be wrong if the measurement table of [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) shows no difference within its run-to-run noise.
- The Coupling table is a measurement of structure by counting text and import lines (known defect 14). PREDICTED directions with the criterion stated (hand estimates, UNVERIFIED): modular `classes` and `main_files` about 70, `area_edges` 2, `bidirectional_area_pairs` 0, `area_cycles` 0, `fan_out_max` about 3, `cross_area_internal_refs` 0; baseline about 37 files, `area_edges` about 8, `bidirectional_area_pairs` about 3, `area_cycles` 1, `fan_out_max` about 7, `cross_area_internal_refs` about 13.
  The prediction would be wrong if a modular class imported an `internal` package of another module (ArchUnit and S07-12 name it), and more files for the modular app are NOT evidence that it is worse or better (known defect 1: five modules cost more structure than they save at this size).
- A scenario that exits 2 asserted nothing: read the one line it printed and build what it names (`bash scripts/build.sh all`).
- When a result disagrees with a prediction, [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) says what to check first (the check IDs C-01 .. C-20) before blaming the code.

## 10. Safe handling of artefacts

There is no secret in Week 07: no database, no password, no token, no API key; none must ever be added to any file, command line or log. `.run/` (folder mode 700, git-ignored together with `target/`, `.env`, `*.log`, `*.hprof`, `*.jfr`) holds the pid file, the log and the small state files of each app (`<app>.pid`, `.log`, `.lab`, `.mode`) and `results/` (scenario and test output, which contains no secret).
`env.example` has one non-secret key, `OT_HEAP`; copy it to `.env` only if you want a different heap (`.env` is parsed line by line for that one key and never sourced as shell code).
The API has no authentication at all (known defect 5): anyone who reaches `127.0.0.1` can place and cancel orders, and the lab endpoints are guarded only by flag, Host and a custom header, which raises the bar against browser attacks (cross-origin POST, DNS rebinding) but is not authentication. Never enable lab mode or change `server.address` on a shared host: `server.address` other than `127.0.0.1` is refused at startup on purpose.
Heap dumps or JFR recordings you take yourself may contain request data; delete them after analysis.

## 11. Repository map

```text
week-07/
  README.md                       this file
  SCENARIO_COVERAGE.md            requirement to scenario to test map for this week
  GENERATION_BRIEF.md             design contract and known-defects list for the generation tools and authors
  env.example                     template for .env (OT_HEAP only; no secret)
  .gitignore, .gitattributes
  contract/src/test/java/com/senior/ordertown/contract/
                                  OrderTownContract (60 tests), ShipmentContract (20), ContractClient, Json: shared black-box suites, no pom of its own
  apps/
    modular/            pom.xml  src/main/java  src/main/resources  src/test/java   -> target/ordertown-modular.jar   (port 20701)
    baseline/           pom.xml  src/main/java  src/main/resources  src/test/java   -> target/ordertown-baseline.jar  (port 20702)
    fulfilment-service/ pom.xml  src/main/java  src/main/resources  src/test/java   -> target/fulfilment-service.jar  (port 20703)
  tools/Coupling.java             single-file JDK program: structure counts
  scripts/                        lib, build, start, stop, health, test, reset, compare, run-scenario, tool (10 .sh files)
  scenarios/                      S07-01.sh .. S07-12.sh
  docs/                           22 documents (06a-06c are tool-generated listings) and adr/ (index plus ADR-001..016)
  .run/                           created at run time (git-ignored): <app>.pid/.log/.lab/.mode, results/
```

Build products used by the scripts: `apps/<dir>/target/<jar>` (`java -jar`, the repackaged Spring Boot jar). There is no `compose.yaml`, no database script and no `db/` folder in this week. Static size of the code is not stated here: run `bash scripts/compare.sh` for `main_files` and `main_lines` (the Coupling tool is authoritative).

## 12. Documentation map

| Document | Contents |
|---|---|
| [docs/01-REQUIREMENTS.md](docs/01-REQUIREMENTS.md) | Actors, use cases, functional requirements read from the HTTP contract, quality attributes, invariants, acceptance matrix, assumptions, non-goals |
| [docs/02-SETUP.md](docs/02-SETUP.md) | macOS Apple Silicon setup (JDK 21 by path, Maven), `build.sh`, no Docker and no database, build-helper and Boot 4.0.0 caveats, what to verify on the Mac, troubleshooting |
| [docs/03-ARCHITECTURE.md](docs/03-ARCHITECTURE.md) | Modules, public API versus `internal`, shared kernel, event bus, state machine, extraction behind `FulfilmentPort`, the baseline, diagrams |
| [docs/04-CONCEPTS.md](docs/04-CONCEPTS.md) | Study guide: modular monolith, module boundaries, fitness functions, published language, idempotent consumers, tolerant reader, kid-friendly analogies and worked examples |
| [docs/05-NOTES.md](docs/05-NOTES.md) | Study notes, mental models, production checklist, anti-patterns, glossary |
| [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md) | File-by-file and method-by-method explanation of the three apps |
| [docs/06a-SOURCE-LISTING-MAIN.md](docs/06a-SOURCE-LISTING-MAIN.md) | Generated full listing of the main sources and resources |
| [docs/06b-SOURCE-LISTING-TEST.md](docs/06b-SOURCE-LISTING-TEST.md) | Generated full listing of the tests and the shared contract suites |
| [docs/06c-SOURCE-LISTING-SCRIPTS.md](docs/06c-SOURCE-LISTING-SCRIPTS.md) | Generated full listing of scripts, scenarios and the tool |
| [docs/07-CONFIGURATION.md](docs/07-CONFIGURATION.md) | Every property and environment variable of the three apps and the scripts, defaults, startup refusals, restart matrix |
| [docs/08-RUNBOOK.md](docs/08-RUNBOOK.md) | Start, stop, health, reset, the lab endpoints with their exact guard rules, troubleshooting table, recovery by redelivery |
| [docs/09-SCENARIOS.md](docs/09-SCENARIOS.md) | S07-01 .. S07-12 in full |
| [docs/10-TESTING.md](docs/10-TESTING.md) | Every test class and test, recount, ArchUnit rules and probes, contract suites, limitations |
| [docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md) | Why no modular-versus-baseline throughput claim is made, the PREDICTED cost of the remote call, blank result templates |
| [docs/12-SECURITY.md](docs/12-SECURITY.md) | Threat model, trust boundaries, abuse cases, the lab guard, lab-only shortcuts, residual risks |
| [docs/13-QUESTIONS.md](docs/13-QUESTIONS.md) | Interview questions with answers and senior-architect defence questions |
| [docs/14-CLOUD-MAPPING.md](docs/14-CLOUD-MAPPING.md) | Production services versus local substitutes for the bus, the modules and the extracted service |
| [docs/15-LEADERSHIP.md](docs/15-LEADERSHIP.md) | Stakeholders, ADR defence, delegation, risk register, estimation, incident communication |
| [docs/16-DAILY-LESSONS.md](docs/16-DAILY-LESSONS.md) | Daily sessions, optional revision day, mastery rubric |
| [docs/17-VERIFICATION.md](docs/17-VERIFICATION.md) | Checks C-01 .. C-20, known defects and limitations (section 8), results template |
| [docs/18-TECHNOLOGY-COMPARISONS.md](docs/18-TECHNOLOGY-COMPARISONS.md) | Architecture and technology alternatives with predicted directions and blank tables |
| [docs/19-CAPACITY-PLANNING.md](docs/19-CAPACITY-PLANNING.md) | Traffic model and budgets; see also [CAPACITY_MODEL](../00-foundation/CAPACITY_MODEL.md) |
| [docs/20-INCIDENTS-AND-RCA.md](docs/20-INCIDENTS-AND-RCA.md) | Scenario runbooks, decision trees, blameless postmortems |
| [docs/21-MIGRATION-AND-EVOLUTION.md](docs/21-MIGRATION-AND-EVOLUTION.md) | When to stay modular and when to extract, rollout, rollback, risks |
| [docs/22-DECISION-DEFENSE.md](docs/22-DECISION-DEFENSE.md) | Stakeholder challenges, competing proposals, reversal conditions |
| [docs/adr/README.md](docs/adr/README.md) | Index of the architecture decision records |
| [SCENARIO_COVERAGE.md](SCENARIO_COVERAGE.md) | Requirement to scenario to test map for this week |

Architecture decision records ([index](docs/adr/README.md)):

| ADR | Decision |
|---|---|
| [ADR-001](docs/adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md) | A modular monolith with a measured, tightly coupled baseline |
| [ADR-002](docs/adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md) | Module boundaries with ArchUnit instead of Spring Modulith |
| [ADR-003](docs/adr/ADR-003-module-public-api-and-internal-package-convention.md) | Module public API and the `internal` package convention |
| [ADR-004](docs/adr/ADR-004-shared-kernel-and-the-published-language-of-events.md) | The shared kernel and the published language of events |
| [ADR-005](docs/adr/ADR-005-synchronous-module-calls-versus-domain-events.md) | Synchronous module calls versus domain events |
| [ADR-006](docs/adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md) | The in-process event bus: FIFO, isolated delivery and redelivery |
| [ADR-007](docs/adr/ADR-007-idempotent-consumers-and-duplicate-events.md) | Idempotent consumers and duplicate events |
| [ADR-008](docs/adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md) | The order lifecycle state machine and ignored late events |
| [ADR-009](docs/adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md) | Inventory reservation: all or nothing, and the concurrency invariant |
| [ADR-010](docs/adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md) | Fulfilment extraction behind `FulfilmentPort` |
| [ADR-011](docs/adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md) | Tolerant reader and backward-compatible contract evolution |
| [ADR-012](docs/adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md) | Remote call timeouts, failure and recovery by redelivery |
| [ADR-013](docs/adr/ADR-013-lab-guard-host-header-and-custom-header.md) | The lab guard: flag, Host header and custom header |
| [ADR-014](docs/adr/ADR-014-coupling-tool-metrics-and-their-limits.md) | The Coupling tool, its metrics and their limits |
| [ADR-015](docs/adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md) | No database in Week 07 and the data-ownership next step |
| [ADR-016](docs/adr/ADR-016-when-to-stay-modular-and-when-to-extract.md) | When to stay modular and when to extract |

The complete source, scripts, scenarios and tests are printed in the generated volumes 06a, 06b and 06c, linked from [docs/06-CODE-WALKTHROUGH.md](docs/06-CODE-WALKTHROUGH.md). Week 06 (the four architecture styles and ArchUnit as a fitness function), Week 08 (event sourcing builds on the event vocabulary of this week) and Week 09 (real multi-service ownership, owned schemas and degraded responses) are the neighbours of this lesson; the order is in the [ROADMAP](../00-foundation/ROADMAP.md).

## 13. Honest status and limitations

What is verified: nothing was executed. The table separates what was only read from what only a run on the Mac can settle.

| Item | Status | Note |
|---|---|---|
| Source code of the three apps (`apps/*/src/main`) | GENERATED / NOT EXECUTED | Never compiled. Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 API shapes are UNVERIFIED (checks C-01, C-04) |
| Tests: 344 modular + 56 baseline + 60 service own declared methods, plus `OrderTownContract` (60, run twice) and `ShipmentContract` (20) | GENERATED / NOT EXECUTED | All PREDICTED to pass, none executed; 600 declared executions; [docs/10-TESTING.md](docs/10-TESTING.md) owns the recount |
| Scripts (bash 3.2 style) | GENERATED / NOT EXECUTED | Never run, not even syntax-checked by a shell (check C-04: each app builds and starts on its port) |
| Scenarios S07-01 .. S07-12 (713 assertions) | GENERATED / NOT EXECUTED | All expectations are PREDICTIONS; S07-08 Part B asserts a HAZARD on purpose (known defect 18) |
| Maven resolution (Spring Boot 4.0.0, starters, ArchUnit 1.4.1, `build-helper-maven-plugin` 3.6.0 adding `contract/`) | UNVERIFIED | Checks C-01, C-02, C-03; Boot 4.0.0 could not be resolved on the generation machine (known defect 9) |
| ArchUnit API names (`ClassFileImporter`, `ImportOption.DoNotIncludeTests`, `slices`, `noClasses`, `classes`) and their behaviour on Java 21 class files and on empty selections | UNVERIFIED | Check C-02, known defect 7 |
| Remote fulfilment (`HttpFulfilmentPort` timeouts, tolerant reader, 64 KiB cap) and the service modes | UNVERIFIED | Checks C-12, C-13, C-14 |
| Lab guard and startup refusals (Host, header, loopback-only URL) | UNVERIFIED | Check C-16 |
| Coupling tool output and the PREDICTED values of section 9 | UNVERIFIED | Check C-15 |
| Performance numbers | None exist | Every measurement table is blank; no throughput or latency difference between modular and baseline is claimed ([docs/11-PERFORMANCE.md](docs/11-PERFORMANCE.md)) |
| Static review rounds | Done by reading only | Reviewers recounted tests and assertions and changed some files after the brief was written (the files are the truth where they differ from the brief); nothing was compiled or run after the changes |
| Not demonstrated | Out of scope | A database, schema-per-module, an outbox, authentication and authorisation, retries and a circuit breaker, a real multi-instance deployment, Spring Modulith, event sourcing (Week 08), owned schemas and degraded responses (Week 09) |
| Documents (22 plus ADRs) | GENERATED | Static consistency review only |
| `.executed` marker | Absent | Create it only after your own runs, see [LOCAL_ENVIRONMENT](../00-foundation/LOCAL_ENVIRONMENT.md) |

Known limitations (the numbering is that of [17 section 8](docs/17-VERIFICATION.md), 40 items, all OPEN; the table below shows items 1 to 26, items 27 to 40 are in that document):

| # | Where | Limitation | Status |
|---|---|---|---|
| 1 | whole project | The shop is tiny: five modules cost more structure than they save at this size; the lab shows the shape of a modular monolith, not that it is always better than a simple layered app | OPEN |
| 2 | persistence | All state is in-memory and volatile; "each module owns its data" is shown by module-private stores, not by schemas or transactions; a restart loses everything | OPEN |
| 3 | events | The bus is in-process and synchronous: at-least-once only through the lab redelivery, no outbox, no persistence of undelivered events; a crash between a state change and the publish loses the event | OPEN |
| 4 | consistency | Order, invoice and shipment are eventually consistent: a client can read `CONFIRMED` after a 201; a failed `inventory` listener leaves stock reserved | OPEN |
| 5 | security | No authentication or authorisation; the lab guard raises the bar against browser attacks but is not authentication | OPEN |
| 6 | architecture tests | ArchUnit sees static class-file dependencies only: reflection, Spring wiring by name, event payloads by string and runtime proxies are invisible to it | OPEN |
| 7 | architecture tests | Rules that judge the accessed side only see imported classes: a probe must import the production classes and the probe package; ArchUnit 1.4.1 on empty selections is UNVERIFIED | OPEN |
| 8 | build | The shared contract sources are compiled into each app through a build-helper plugin (UNVERIFIED, C-03): the shared source folder is a coupling point | OPEN |
| 9 | build | Spring Boot 4.0.0 could not be resolved or verified on the generation machine; Spring Modulith is not used because Modulith 2.x for Boot 4 could not be checked | OPEN |
| 10 | remote client | `HttpFulfilmentPort` has fixed bounded timeouts and no retry, no circuit breaker, no pool tuning; a retry happens only through lab redelivery | OPEN |
| 11 | extraction | The service duplicates the shipment rules instead of sharing code (deliberate); drift is caught only by the contract tests and S07-09 | OPEN |
| 12 | contract | `ShipmentContract` covers the service over HTTP; `LocalFulfilmentPort` is covered by its own plain tests, so parity rests on S07-09 | OPEN |
| 13 | baseline | The baseline is deliberately flawed; its flaw tests pin behaviour that must never be copied; `BaselineShapeTest` asserts the tangle exists | OPEN |
| 14 | tools | The Coupling tool assigns areas by package or class-name keywords and counts imports and word matches, so its numbers are indicative | OPEN |
| 15 | scripts | The scripts target macOS (`ps -p`, `lsof`, `/dev/tcp`) and are not expected to work under Windows Git Bash; `build.sh` skips test compilation; `run-scenario.sh all` never starts anything itself | OPEN |
| 16 | ids | A rejected order may burn an order id; ids restart only on a lab reset; no contract test asserts the next id after a rejection | OPEN |
| 17 | concurrency | One bus-wide lock and one inventory lock serialise every order: fine for a lab, wrong for load | OPEN |
| 18 | events | Redelivery is not causally ordered: `redeliver-failed` replays in event order per subscriber, so billing can invoice a `CANCELLED` order; the consistency report detects it (S07-08 Part B) | OPEN |
| 19 | ids | The modular app burns an order id on a late rejection; the baseline does not | OPEN |
| 20 | consistency | A short window between the reservation and the storing of the order can show a transient mismatch in `/lab/consistency` during a concurrent order | OPEN |
| 21 | fulfilment service | In `FAIL` mode a wrong HTTP method answers 405, not 503 | OPEN |
| 22 | remote client, service | The 64 KiB cap is checked after buffering; the request timeout bounds only the wait for headers, not a slow body | OPEN |
| 23 | events | `BillingSubscriber` marks the event processed before it publishes `InvoiceIssued` | OPEN |
| 24 | extraction | The in-process port is idempotent by `orderId` alone; the service answers 409 for the same `orderId` with different lines | OPEN |
| 25 | shared kernel | `shared.web.ApiJson` carries more helper methods than the pinned list; framework code inside the otherwise framework-free kernel, exempted by rule MR4 | OPEN |
| 26 | errors | Protocol-level errors and a direct `GET /error` are answered in Boot's JSON shape, not in the three-field body; a 406 is mapped to status 406 with code `invalid_request` | OPEN |
