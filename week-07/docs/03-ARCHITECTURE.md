# 03 - Architecture (Week 07, OrderTown modular monolith)

Status: GENERATED / NOT EXECUTED. The diagrams and tables describe the architecture read from the generated code and tests; nothing was compiled, started, tested or
measured. Numbers are PREDICTED, ILLUSTRATIVE, ESTIMATE or ASSUMPTION. Anything that depends on Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3, on ArchUnit 1.4.1,
on `build-helper-maven-plugin` 3.6.0 or on Maven resolution is UNVERIFIED or "verify on the Mac", with a check ID from [17 Verification](17-VERIFICATION.md). Every
component marked SIMULATED stands for something that would be a separate system in production. Where the code and the generation brief disagree, this document describes
the code and says so. Message texts of errors are free; only the HTTP status and the `error` code are contractual (the contract suites compare nothing else).

Navigation: [README](../README.md) | [01 Requirements](01-REQUIREMENTS.md) | [02 Setup](02-SETUP.md) | [04 Concepts](04-CONCEPTS.md) | [05 Notes](05-NOTES.md) |
[06 Code walkthrough](06-CODE-WALKTHROUGH.md) | [07 Configuration](07-CONFIGURATION.md) | [08 Runbook](08-RUNBOOK.md) | [09 Scenarios](09-SCENARIOS.md) | [10 Testing](10-TESTING.md) |
[12 Security](12-SECURITY.md) | [14 Cloud mapping](14-CLOUD-MAPPING.md) | [18 Technology comparisons](18-TECHNOLOGY-COMPARISONS.md) |
[21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md) | [22 Decision defense](22-DECISION-DEFENSE.md) | [ADR index](adr/README.md) | foundation:
[ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md),
[CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)

Contents: 1 Drivers, 2 System context, 3 Containers and deployment, 4 The module rule and the allowed edges, 5 Public API versus internal, 6 The shared kernel,
7 The composition root (platform), 8 The event bus, 9 The order lifecycle state machine, 10 Sequences (success, listener failure, cancel, the inventory reservation), 11 Extraction topology
(in-process versus remote through FulfilmentPort), 12 The baseline's tangle, 13 Threat and trust boundaries, 14 Honest trade-offs and when this design is the wrong
choice, 15 Predictions and when they would be wrong, 16 Where each architecture question is answered.

---

## 1. Architectural drivers

The week has one use case (place an order, reserve stock, invoice, ship), built twice behind one HTTP contract, plus one extraction exercise. The drivers are
therefore about boundaries, not about a business.

| Driver | Consequence for the design |
|---|---|
| The boundary must be enforceable, not a convention | Five modules, each with a public root package and a private `internal` package; 21 ArchUnit rule factories (`ArchitectureRules`) run as a fitness function in `ModuleBoundaryTest` (ADR-002, ADR-003) |
| A rule must be able to fail | Seven test-only probe classes violate one rule each; `ModuleBoundaryViolationProbeTest` asserts that the matching rule throws `AssertionError` on production classes plus the probe (13 tests, ADR-002) |
| Modules must cooperate without knowing each other | Two synchronous API edges only (ordering to catalog, ordering to inventory); everything else is domain events through the ports of the shared kernel (ADR-004, ADR-005) |
| One module must be extractable | `fulfilment` hides behind `FulfilmentPort`; `ordertown.fulfilment.mode=remote` swaps `LocalFulfilmentPort` for `HttpFulfilmentPort` without touching the subscriber, the events or any other module (ADR-010) |
| A failing consumer must not fail the customer | Isolated delivery: an exception in a subscriber is caught by the bus, recorded `FAILED`, and never reaches the publisher or the HTTP client; recovery is redelivery (ADR-006, ADR-012) |
| Duplicates must be harmless | Every subscriber is an idempotent consumer: event id remembered AND order or reservation state checked (ADR-007) |
| The order lifecycle must be one table | `OrderStatus.canMoveTo` is the only place that knows the legal transitions; a late or duplicate event can never move an order backwards or out of `CANCELLED` (ADR-008) |
| Stock must never go negative or over-reserve | `InMemoryInventory.reserve` checks every line, then applies, under one lock: all or nothing (ADR-009) |
| The coupling comparison must be countable | A single-file tool (`tools/Coupling.java`) counts area edges, cycles, fan-out and cross-area internal references on MAIN sources; it gives no verdict and its limits are written down (ADR-014) |
| The comparison must be fair | The modular app and the baseline answer the same HTTP contract (`OrderTownContract`, 60 declared tests, run once against each) |
| No database this week | Data ownership is shown by module-private in-memory stores; schema per module is the documented next step (ADR-015) |
| Safe by default | Loopback only, lab flag default off, Host and custom-header lab guard, strict JSON, refusing startup checks, no secret anywhere (ADR-013) |

Quality attribute ranking for this week: changeability and extractability of the modules first, then correctness of the shared behaviour (the contract and the
invariants), then operability of the lab, then speed (explicitly not measured: brief section 10). Nothing in this document claims that the modular design is
faster, simpler or better than the baseline; where a direction is stated it is PREDICTED with its criterion and the condition under which it would be wrong
(section 15).

---

## 2. System context (C4 level 1)

```mermaid
flowchart TB
    LEARNER["Learner (you) with curl, bash scripts and scenarios (SIMULATED customers)"]
    SUITES["Contract suites run by JUnit inside each build: OrderTownContract (60 tests) and ShipmentContract (20 tests), JDK HttpClient, no Spring"]
    TOOL["Coupling tool: java tools/Coupling.java (reads source text, writes nothing, gives no verdict)"]
    subgraph SHOP["OrderTown (three independent Spring Boot applications, all on 127.0.0.1)"]
        MOD["modular :20701 (five modules, event bus, lab)"]
        BASE["baseline :20702 (same contract, tangled call chain)"]
        FUL["fulfilment-service :20703 (the extracted module)"]
    end
    LEARNER -->|"HTTP /api/v1 and /lab (Host 127.0.0.1 or localhost)"| MOD
    LEARNER -->|"HTTP /api/v1 and /lab"| BASE
    LEARNER -->|"HTTP /api/v1 and /lab"| FUL
    SUITES -->|"the same 60 tests against each of the two shop apps"| MOD
    SUITES -->|"the same 60 tests"| BASE
    SUITES -->|"20 tests"| FUL
    TOOL -->|"counts imports, edges, cycles"| MOD
    TOOL -->|"counts imports, edges, cycles"| BASE
    MOD -.->|"only when ordertown.fulfilment.mode=remote: POST /api/v1/shipments"| FUL
```

There is no database, no broker, no cache and no Docker in this week. The three applications never call each other except for the one dotted edge (the modular app
calling the fulfilment service in remote mode). The things they share are the HTTP contract (executable as `OrderTownContract` and `ShipmentContract`) and the contract
test sources, which are compiled into each build through the `build-helper-maven-plugin` (UNVERIFIED, C-03; 17 section 8 item 8): the builds are independent, but that
source folder is a coupling point.

| Actor | Role in the lab | Simulated by |
|---|---|---|
| Customer `C-100` | Orders 2 x `P1` "Notebook" (INR 250.00 each) | `curl` and the `place_order` helper of `scripts/lib.sh` |
| Shop operator | Resets state, arms a failing listener, redelivers, reads the consistency report (only with the lab flag) | `scripts/reset.sh`, `scripts/start.sh --lab`, `curl` |
| Invoicing, shipping carrier `SIMPOST` | SIMULATED: an invoice is a record, a shipment is a record | `billing` and `fulfilment` modules; in remote mode `fulfilment-service` |
| Architect-reviewer | Compares coupling, runs the fitness function and the probes | `tools/Coupling.java`, `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest`, this document |

---

## 3. Containers and deployment (C4 level 2)

```mermaid
flowchart TB
    subgraph MAC["One developer machine (macOS, Apple Silicon, ASSUMPTION): everything on 127.0.0.1, three JVMs at most"]
        subgraph JVM1["JVM 1: ordertown-modular.jar :20701 (Spring MVC, Jackson 3, no database)"]
            direction TB
            WEB["controllers: catalog, inventory, ordering, billing, fulfilment (internal.web), lab (platform.web)"]
            MODS["five modules: public API in the root package, private state in internal"]
            BUS["platform.bus: InProcessEventBus, EventLog, FailureSwitch"]
            PORT["fulfilment port: LocalFulfilmentPort (default) or HttpFulfilmentPort"]
        end
        subgraph JVM2["JVM 2: ordertown-baseline.jar :20702 (layers: controller, service, repository, model, config)"]
            TANGLE["OrderService calls five areas directly, BillingService calls back, shared mutable records"]
        end
        subgraph JVM3["JVM 3: fulfilment-service.jar :20703 (api, domain, store, config), started only for scenarios S07-09 to S07-11"]
            SVC["POST/GET /api/v1/shipments, own copy of the shipment rules, lab modes NORMAL FAIL SLOW EVOLVED"]
        end
    end
    WEB --> MODS
    MODS --> BUS
    BUS --> MODS
    MODS --> PORT
    PORT -.->|"remote mode only: HTTP, connect timeout 500 ms, request timeout 2000 ms"| SVC
```

Deployment facts (the code and scripts as written; behaviour UNVERIFIED until run, C-04):

| Item | Value |
|---|---|
| Ports | 20701 modular, 20702 baseline, 20703 fulfilment service (rule `20000 + week*100 + n`, loopback only) |
| Artefacts | `apps/modular/target/ordertown-modular.jar`, `apps/baseline/target/ordertown-baseline.jar`, `apps/fulfilment-service/target/fulfilment-service.jar`, built by `bash scripts/build.sh` (three independent Maven builds, no parent POM, no aggregation) |
| Root packages | `com.senior.ordertown` (modular, main class `OrderTownApplication`), `com.senior.ordertown.baseline`, `com.senior.fulfilment` |
| Main sources | modular: 70 `.java` files by a hand count of the file list (the Coupling tool's `main_files` should agree, PREDICTED about 70, UNVERIFIED); per package: billing 6, catalog 4, fulfilment 14, inventory 6, ordering 13, root 1, shared 15, platform 11 |
| State | in memory only, volatile, module-private; a restart or `POST /lab/reset` empties it (17 section 8 item 2) |
| Lab | `ordertown.lab.enabled=true` (or `fulfilment.lab.enabled=true`) exposes `/lab/**`; otherwise 404 `not_found` before any guard |
| Start order | modular and baseline start alone; the fulfilment service must be up before the modular app is used in `remote` mode (a down service is not a startup failure: it is a `FAILED` delivery at the first shipment) |
| Secrets | none exist; none may be added |

The in-memory design is part of the JVM: no network, no persistence between restarts. That is why the whole week runs, is tested and is compared with no database at all, and
why "each module owns its data" is demonstrated by private stores, not by schemas or transactions (ADR-015).

---

## 4. The module rule and the allowed edges

Five modules (`catalog`, `ordering`, `inventory`, `billing`, `fulfilment`), one shared kernel (`shared`), one composition root (`platform`), one root class
(`OrderTownApplication`). The rule has two halves:

1. **Visibility.** The ROOT package `com.senior.ordertown.m` of a module is its public API (interfaces, view and command records, exceptions; no Spring annotation on an
   API type). `com.senior.ordertown.m.internal..` is private: no class outside module `m` may use any class of it (MR1).
2. **Direction.** Only the declared edges exist; everything else is a domain event through the shared kernel (MR2, MR3, MR7).

```mermaid
flowchart LR
    subgraph PLAT["platform (composition root and cross-cutting infrastructure)"]
        BUSN["bus: InProcessEventBus, EventLog, FailureSwitch"]
        PWEB["web: ApiExceptionHandler, LabController, LabGuardFilter"]
        PCFG["config: OrderTownProperties, StartupChecks, ClockConfig"]
        PCON["consistency: ConsistencyReport"]
    end
    subgraph MODS["business modules (each: public API root package + private internal package)"]
        ORD["ordering"]
        CAT["catalog"]
        INV["inventory"]
        BIL["billing"]
        FUL["fulfilment"]
    end
    SHR["shared kernel: events, EventPublisher, EventSubscriber, Resettable, DomainException, StockLine, Fixture (shared.web: ApiJson, LabGuard)"]
    ORD -->|"CatalogApi: product and price (synchronous)"| CAT
    ORD -->|"InventoryApi.reserve (synchronous)"| INV
    ORD --> SHR
    CAT --> SHR
    INV --> SHR
    BIL --> SHR
    FUL --> SHR
    PLAT -->|"module APIs only (never an internal package)"| MODS
    PLAT --> SHR
    ORD -. "OrderConfirmed, OrderCancelled" .-> BUSN
    BIL -. "InvoiceIssued" .-> BUSN
    FUL -. "OrderShipped" .-> BUSN
    BUSN -. "every envelope to every subscriber" .-> MODS
```

Dotted lines are runtime event flow, not compile-time dependencies: the modules publish through `EventPublisher` and subscribe through `EventSubscriber`, both interfaces of
the shared kernel, so no module has a class reference to the bus. The bus, which lives in `platform`, is the only class that knows all subscribers (through
`ObjectProvider<EventSubscriber>`).

### 4.1 Allowed edges (everything else is forbidden and rule-checked)

| From \ To | catalog | ordering | inventory | billing | fulfilment | shared | platform |
|---|---|---|---|---|---|---|---|
| catalog | self | no (MR3, MR2) | no (MR3) | no (MR3) | no (MR3) | yes | no (MR7, MR3) |
| ordering | yes (API) | self | yes (API) | no (MR3) | no (MR3) | yes | no (MR7, MR3) |
| inventory | no (MR3) | no (MR3) | self | no (MR3) | no (MR3) | yes | no (MR7, MR3) |
| billing | no (MR3) | no (MR3) | no (MR3) | self | no (MR3) | yes | no (MR7, MR3) |
| fulfilment | no (MR3) | no (MR3) | no (MR3) | no (MR3) | self | yes | no (MR7, MR3) |
| shared | no (MR3) | no (MR3) | no (MR3) | no (MR3) | no (MR3) | self | no (MR3) |
| platform | API only (MR1) | API only (MR1) | API only (MR1) | API only (MR1) | API only (MR1) | yes | self |

"API" means the root package of the module. The only synchronous module-to-module calls in the whole application are the two `ordering` rows: `CatalogApi.find` (the
product and the price) and `InventoryApi.reserve` (the reservation). Both are used by one class, `ordering.internal.OrderService`. Platform is allowed to read all four
state-owning modules through their APIs (that is exactly what `ConsistencyReport` does); no rule limits platform's choice among the APIs, only MR1 keeps it out of the
internals.

How the Coupling tool sees the same picture (package style: platform and shared are area `other` and are excluded from the area graph): two area edges
(`ordering` to `catalog`, `ordering` to `inventory`), no bidirectional pair, no cycle. PREDICTED by the reviewer's hand estimate, UNVERIFIED until `bash scripts/compare.sh`
runs (C-15): `area_edges` 2, `bidirectional_area_pairs` 0, `area_cycles` 0, `fan_out_max` about 3, `cross_area_internal_refs` 0.

### 4.2 The 21 rule factories and the probes that break them

`ArchitectureRules` (test sources, a helper and not a test) offers 21 static factories, each returning an `ArchRule` with `.as(...)` and `.because(...)`. Package patterns are fully
qualified on purpose, because ArchUnit also matches dependency targets by name (a loose `..web..` would match `org.springframework.web`).

| Rule | Factories | Statement | Probe class that violates it (test-only, `probe` package) | Probe test |
|---|---|---|---|---|
| MR1 | 5 (`mr1CatalogInternalIsPrivate` .. `mr1FulfilmentInternalIsPrivate`) | No class outside module `m` uses `m.internal..` | `billing.internal.probe.BillingTouchesOrderingInternal` (uses `ordering.internal.InMemoryOrderStore`) | `mr1FailsWhenBillingTouchesTheOrderingInternal` |
| MR2 | 1 (`mr2TopLevelSlicesAreFreeOfCycles`) | The top-level slices (modules, `shared`, `platform`) have no cycle | `catalog.probe.CatalogDependsOnOrdering` (uses `OrderingApi`; closes a cycle with the real `ordering` to `catalog` edge) | `mr2FailsWhenCatalogDependsOnOrderingAndClosesACycle` |
| MR3 | 6 (catalog, inventory, billing, fulfilment: shared only; ordering: catalog, inventory, shared; shared kernel: no module, not platform) | Only the declared module dependencies | `BillingTouchesOrderingInternal`, `CatalogDependsOnOrdering`, `InventoryDependsOnPlatform`, `fulfilment.probe.FulfilmentDependsOnBilling` (uses `BillingApi`, `InvoiceView`) | four tests, one per probe |
| MR4 | 1 (`mr4SharedKernelIsFrameworkFree`) | `shared` outside `shared.web` has no `org.springframework`, `tools.jackson` or `jakarta` dependency | `shared.probe.SharedKernelUsesSpring` (uses `org.springframework.util.StringUtils`) | `mr4FailsWhenTheSharedKernelUsesSpring` |
| MR5 | 5 | The API of module `m` (root package) does not depend on `m.internal..` | `ordering.probe.OrderingApiLeaksInternal` (mentions `InMemoryOrderStore`) | `mr5FailsWhenTheOrderingApiLeaksAnInternalType` |
| MR6 | 1 (`mr6HttpClientOnlyInTheRemoteAdapter`) | `java.net.http` is used only in `fulfilment.internal.remote..` | `ordering.probe.OrderingUsesHttpClient` (uses `java.net.http.HttpClient`) | `mr6FailsWhenOrderingUsesTheHttpClient` |
| MR7 | 1 (`mr7ModulesDoNotDependOnThePlatform`) | No module depends on `platform` | `inventory.probe.InventoryDependsOnPlatform` (uses `InProcessEventBus`) | `mr7FailsWhenInventoryDependsOnThePlatform` and the MR3 test for inventory |
| MR8 | 1 (`mr8RestControllersLiveInWebPackages`) | A `@RestController` lives in `..internal.web..` or `..platform.web..` | none | none |

5 + 1 + 6 + 1 + 5 + 1 + 1 + 1 = 21. `ModuleBoundaryTest` has 27 tests: 6 guard tests (non-empty production import and no probe in it, every module has API and internal
classes, every slice and the platform exist, the shared kernel and `shared.web` both exist, controllers exist, the remote adapter exists and really uses the HTTP client) plus
21 rule tests. `ModuleBoundaryViolationProbeTest` has 13 tests: a control (every rule passes on production without a probe), an isolation check (no probe class is in the
production import), 10 rejection tests and one test (`mr1AcceptsTheCatalogProbeBecauseItUsesOnlyAnApi`) that shows why MR2 and MR3 exist beside MR1: calling another module's
PUBLIC API is no MR1 violation.

Honest reading of the coverage (a design observation, not in the brief's defect list): the probes show that 10 of the 21 factories can fail. MR8, `mr3SharedKernelDependsOnNoModule`
and `mr3OrderingDependsOnCatalogInventoryAndSharedOnly` have no probe, and the per-module MR1, MR3 and MR5 factories that no probe names (catalog, inventory, fulfilment for MR1; for
MR5 all but ordering) are the same private helper with another module name, so they are covered by construction but not by a failing example. The rule text of each factory is
checked by the control test only in the "passes" direction.

What ArchUnit cannot see (17 section 8 item 6): reflection, wiring by bean name, event payloads by string and runtime proxies; the event types of the shared kernel are an allowed
dependency of everybody, so two modules that agree on an event's meaning are coupled through the published language and no rule measures that. A probe judged by the accessed side
(MR1) needs the production classes and the probe in the same import (17 section 8 item 7, C-02); `ModuleBoundaryViolationProbeTest.productionPlus` therefore re-imports the whole
production set by class together with exactly one probe.

---

## 5. Public API versus internal

| Module | Public API (root package: what other code may use) | Internal (private: implementation, state, subscriber, controller) |
|---|---|---|
| `catalog` | `CatalogApi` (`list`, `find`), `ProductView` | `InMemoryCatalog` (implements `CatalogApi`, `Resettable`; fixture P1, P2), `internal.web.CatalogController` |
| `inventory` | `InventoryApi` (`stockAll`, `stock`, `reserve`, `duplicateEventsIgnored`), `StockView` | `InMemoryInventory` (one lock, reservations by order id, `commit` and `release` NOT on the API), `InventorySubscriber`, `InventoryErrors`, `internal.web.InventoryController` |
| `ordering` | `OrderingApi` (`place`, `find`, `list`, `cancel`, `duplicateEventsIgnored`), `PlaceOrderCommand`, `OrderView`, `OrderLineView` | `OrderService` (implements `OrderingApi`), `Order` (aggregate), `OrderStatus` (state machine table), `InMemoryOrderStore`, `OrderIdSequence`, `OrderSubscriber`, `OrderErrors`, `internal.web.OrderController`, `internal.web.OrderRequestParser` |
| `billing` | `BillingApi` (`findByOrder`, `list`, `duplicateEventsIgnored`), `InvoiceView` | `InvoiceService` (implements `BillingApi`; tax rule and idempotency), `InMemoryInvoiceStore`, `BillingSubscriber`, `internal.web.BillingController` |
| `fulfilment` | `FulfilmentPort` (`ship`), `ShipmentRequest`, `ShipmentReceipt`, `FulfilmentUnavailableException`, `FulfilmentApi` (`findByOrder`, `list`, `duplicateEventsIgnored`), `ShipmentView` | `ShipmentService` (implements `FulfilmentApi`, turns a receipt into a view), `InMemoryShipmentStore`, `FulfilmentSubscriber`, `PortSelection`, `internal.local.LocalFulfilmentPort`, `internal.local.LocalShipmentLedger`, `internal.remote.HttpFulfilmentPort`, `internal.web.ShipmentController` |

Design points that the table hides:

- **The API exposes views, never aggregates.** `OrderView` is an immutable snapshot (a record with the status as text); the mutable `Order` never leaves `InMemoryOrderStore`,
  whose single lock guards the map and every `Order` inside it. MR5 stops an API type from mentioning an internal type (probe `OrderingApiLeaksInternal`).
- **Commit and release are not API.** `InventoryApi` offers only the reservation (a call ordering needs). `InMemoryInventory.commit` and `release` are public methods of an
  internal class that only `InventorySubscriber` calls, in reaction to `OrderShipped` and `OrderCancelled`: stock is changed by events, not by a caller.
- **The port is part of the fulfilment API on purpose.** `FulfilmentPort` is public so that the contract (what the module needs from "a thing that ships") is visible and testable,
  while both adapters are internal. Only `FulfilmentSubscriber` calls it. That is also why MR6 can say "one class family uses `java.net.http`".
- **Controllers are internal.** Each module owns its HTTP adapter in `internal.web` and talks to its own module through the API interface (ordering's controller holds an
  `OrderingApi`, not an `OrderService`). MR8 keeps a controller out of an API package.
- **A module reads its own settings.** `PortSelection` reads `ordertown.fulfilment.*` with `@Value` and defaults; it does not use `platform.config.OrderTownProperties`,
  because modules must not depend on the platform (MR7). The platform validates the same property names in `StartupChecks`.
- **Subscribers may use their own module's concrete classes.** `OrderSubscriber` takes `InMemoryOrderStore`, `InventorySubscriber` takes `InMemoryInventory`: same module, so the
  concrete class is allowed (MR1 only constrains the outside).

---

## 6. The shared kernel (published language)

`com.senior.ordertown.shared` is what every module may use and what must depend on nothing: error kinds, the domain exception, the stock line, the four sealed event types, the envelope, the two
bus ports, `Resettable`, `Fixture`. It is framework-free (MR4); `shared.web` (`ApiJson`, `LabGuard`) is the exempted web support and may use Spring, Jackson 3 and Jakarta.

| Type | Kind | Purpose |
|---|---|---|
| `ErrorKind` (`INVALID`, `NOT_FOUND`, `CONFLICT`, `UNPROCESSABLE`) | enum | Mapped by `ApiExceptionHandler` to 400, 404, 409, 422 |
| `DomainException` | class | `(ErrorKind kind, String code, String message)`: the one business-failure type; controllers do not catch it |
| `StockLine(productId, quantity)` | record | What a reservation and an event carry |
| `DomainEvent` (sealed: `OrderConfirmed`, `OrderCancelled`, `InvoiceIssued`, `OrderShipped`) | sealed interface | `orderId()` common to all |
| `EventEnvelope(eventId, occurredAt, payload)` | record | `type()` is the payload's simple class name; assigned by the bus |
| `EventPublisher` | interface | `publish(DomainEvent)`; implemented by `InProcessEventBus`, used by ordering, billing, fulfilment |
| `EventSubscriber` | interface | `name()` and `on(EventEnvelope)`; receives EVERY envelope and ignores the types it does not handle |
| `Resettable` | interface | `reset()`; implemented by every module store, the stateful subscribers, the bus; the lab collects all beans of this type |
| `Fixture` | final class | `CURRENCY = "INR"`, `INITIAL_STOCK` (P1 5, P2 1) |

The event vocabulary (the published language, a coupling that is deliberate and visible):

| Event | Published by | Payload | Handled by | Effect |
|---|---|---|---|---|
| `OrderConfirmed` | ordering (`OrderService.place`) | orderId, customerId, lines, subtotalMinor | billing: issue one invoice then publish `InvoiceIssued`; fulfilment: remember the lines | invoice created |
| `InvoiceIssued` | billing (`BillingSubscriber`) | orderId, invoiceId, totalMinor | fulfilment: ship through the port then publish `OrderShipped`; ordering: move to `INVOICED` | shipment created |
| `OrderShipped` | fulfilment (`FulfilmentSubscriber`) | orderId, shipmentId, trackingCode, lines | inventory: commit the reservation; ordering: move to `SHIPPED` | stock committed |
| `OrderCancelled` | ordering (`OrderService.cancel`) | orderId, lines | billing and fulfilment: remember the order as cancelled; inventory: release the reservation | stock released |

Why the events carry what they carry: `InvoiceIssued` does not carry the lines, which is why `FulfilmentSubscriber` also subscribes to `OrderConfirmed` and remembers them (and
why a fulfilment listener that was armed for the first event still heals in event order: redelivery gives it `OrderConfirmed` first). `OrderShipped` carries the lines for
completeness; inventory identifies the reservation by order id. Events are immutable records with `List.copyOf` semantics where lists are used.

`ApiJson` carries more helpers than the brief's pinned list (byte-array parsing with a strict UTF-8 decode, `requiredArray`, `requireOnlyFields`, a body-size limit of 16 KiB,
`requireJsonUtf8`, `timestamp`, `standardMessage`): framework code inside the otherwise framework-free kernel, exempted by MR4 through the `shared.web` carve-out (17 section 8 item 25).
The kernel is the one place where a change ripples to every module: adding a field to an event is a published-language change, so the contract tests, the subscribers and the
documents all move together (see [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md)).

---

## 7. The composition root (platform)

`com.senior.ordertown.platform` is the one place that knows every module and wires them together. It uses module APIs and the shared kernel, never an `internal` package (MR1),
and no module uses it (MR7). Nothing is wired by hand: `OrderTownApplication` (`@SpringBootApplication`, `@ConfigurationPropertiesScan`) scans the whole tree and each module contributes
its own `@Component` classes; the platform collects what it needs through shared-kernel ports.

| Platform package | Classes | Job |
|---|---|---|
| `bus` | `InProcessEventBus`, `EventLog`, `Delivery`, `FailureSwitch` | The in-process synchronous bus behind `EventPublisher`, its bounded log (at most 1000 envelopes), the per-subscriber delivery record, the sticky lab failure switch (section 8) |
| `web` | `ApiExceptionHandler`, `LabController`, `LabGuardFilter` | One place that maps every failure to the three-field error body; the lab endpoints; the lab guard in front of `/lab/**` (section 13) |
| `config` | `OrderTownProperties`, `StartupChecks`, `ClockConfig` | Typed view of `ordertown.*`; refusing startup validation; the single UTC `Clock` every module injects |
| `consistency` | `ConsistencyReport` | The cross-module invariant checker behind `GET /lab/consistency`, reading four modules through `InventoryApi`, `OrderingApi`, `BillingApi`, `FulfilmentApi` |

How the wiring avoids a cycle and keeps the modules ignorant of the platform:

- **Subscribers depend on a port, the bus depends on the subscribers.** Billing, fulfilment and ordering's subscribers take an `EventPublisher` in their constructors, so the bus
  cannot take the subscriber list in its own constructor. The Spring constructor of `InProcessEventBus` receives an `ObjectProvider<EventSubscriber>` and turns it into a `Supplier`
  that is called on the FIRST publish; the list is then sorted by `name()` (billing, fulfilment, inventory, ordering) and cached. A second, plain constructor takes a
  `Supplier<List<EventSubscriber>>` so the bus is unit-testable without Spring (`InProcessEventBusPlainTest`).
- **`Resettable` collects state.** `LabController` receives `List<Resettable>`: the module stores, the stateful subscribers (`OrderSubscriber`, `InventorySubscriber`),
  `OrderIdSequence`, `LocalShipmentLedger` (only in in-process mode) and the bus itself. `POST /lab/reset` resets all of them inside `InProcessEventBus.callExclusively`, i.e. while holding the bus
  lock, so no delivery runs in the middle of a reset. In `remote` mode the service's own state is NOT reset by this call (the ledger bean does not exist); `scripts/reset.sh` resets the
  service separately.
- **Modules read their own settings.** `PortSelection` (fulfilment) chooses the port adapter from `ordertown.fulfilment.mode` with `@ConditionalOnProperty`; the platform's
  `StartupChecks` validates the same property names. Two classes read the same property for different reasons, and neither depends on the other.
- **`StartupChecks` is a `BeanFactoryPostProcessor`.** It runs after the bean definitions are loaded and before the first singleton is created, reads the `Environment` (the same property
  sources the binder uses), and throws `IllegalStateException` with a message that names the property and never a value. A plain bean would be created in registration order, after
  the billing and fulfilment beans, and a bad `ordertown.fulfilment.mode` would be reported first as an anonymous missing-bean error. `PortSelection` carries a fourth bean
  (`unsupportedFulfilmentMode`, conditional on a mode that is neither `in-process` nor `remote`) as a second line of defence. The baseline and the service use `InitializingBean` checks.
- **Lab bean, lab filter.** `LabController` exists only when `ordertown.lab.enabled=true` (`@ConditionalOnProperty`); `LabGuardFilter` (`@Order(HIGHEST_PRECEDENCE + 20)`) always exists and
  answers 404 for every `/lab/**` path when the flag is off, so the guard's messages cannot reveal that a lab exists.

```mermaid
flowchart TB
    ENV["Environment: application.properties, command line, env"] --> SC["StartupChecks (BeanFactoryPostProcessor): mode, URL, timeouts, server.address"]
    SC -->|"any violation: IllegalStateException naming the property, exit non-zero"| STOP["JVM does not start"]
    SC -->|"all ok"| BEANS["singletons created: stores, services, subscribers, PortSelection beans, bus, filter, handler"]
    BEANS --> READY["HTTP on 127.0.0.1:20701"]
    READY --> FIRST["first publish: bus asks ObjectProvider for subscribers once, sorts by name"]
```

---

## 8. The event bus

`InProcessEventBus` (implements `EventPublisher` and `Resettable`) is a simulated message broker inside the JVM. It is deliberately small and its guarantees are the architecture's
most important contract with the modules.

| Property | Behaviour | Where it is proven (PREDICTED to pass, never run) |
|---|---|---|
| Envelope | `publish` assigns `EVT-000001`.. and the clock time (UTC, seconds), appends the envelope to `EventLog`, enqueues it | `publishAssignsSequentialIdsAndSecondsTimeAndDeliversToEverySubscriber` |
| Delivery order to subscribers | Sorted by `name()`: billing, fulfilment, inventory, ordering; looked up lazily, once | `subscribersAreSortedByNameNotByLookupOrder`, `theSubscriberListIsLookedUpLazilyAndOnlyOnce` |
| FIFO, one loop | If no dispatch loop is running, the calling thread drains the queue; an event published by a handler is enqueued and delivered after the current event finished, in order | `anEventPublishedByAHandlerIsDeliveredAfterTheCurrentEventFinished`, `deliveryIsFifoAlsoForEventsPublishedByEventsPublishedByHandlers` |
| Synchronous | The publisher's thread runs the whole cascade; `OrderService.place` returns after it, which is why `POST /orders` answers with the state REACHED | `standardOrderEndsShippedWithThePinnedNumbers` (`ModularBehaviourTest`) |
| One bus-wide lock | A `ReentrantLock` around publish, redeliver, redeliver-failed and the lab's exclusive sections: two requests never interleave deliveries, a re-entrant publish by the lock holder cannot deadlock | `exclusiveSectionsAreReentrantReleaseTheLockOnFailureAndMayPublish` |
| Isolation | A `RuntimeException` from a subscriber (or the injected failure) is caught, recorded `FAILED` with the exception CLASS NAME only, and never reaches the publisher or the HTTP client; the other subscribers still receive the event | `aFailingSubscriberIsIsolatedAndRecordedFailedWithTheClassNameOnly` |
| Injected failure | `FailureSwitch.failIfArmed(name)` is called BY THE BUS before the subscriber's code runs, so the module under test is the production code with no test hook; an armed subscriber therefore misses EVERY event type, also the ones it would ignore | `theInjectedFailureIsThrownBeforeTheSubscriberCodeRuns`, `theInjectedFailureIsStickyAndTheResetClearsItTheLogAndTheSequence` |
| Redelivery | `redeliver(eventId)` delivers the logged event to EVERY subscriber again, without a new id; `redeliverFailed()` retries each `FAILED` (event, subscriber) pair, only to that subscriber, oldest event first, draining the events the retry published right after each retry | `redeliverSendsTheEventToEverySubscriberAgainWithoutANewId`, `redeliverFailedRetriesOnlyTheFailedPairsInEventOrder`, `eventsPublishedByARetriedHandlerAreDeliveredRightAfterTheRetry` |
| Log | `EventLog` keeps at most 1000 envelopes with the LATEST delivery record per subscriber; older events are dropped and can no longer be redelivered | `EventLogPlainTest` (4 tests) |
| Reset | `reset()` clears the queue, the log and the failure switch and restarts the id sequence; the processed-event sets are reset by the subscribers' own stores | `resetClearsTheLogTheSwitchTheProcessedSetsAndTheSequences` (`ModularBehaviourTest`) |

### 8.1 Who handles what (subscriber by event)

Every subscriber receives every envelope (so each of the four deliveries per event appears in `GET /lab/events`); the table shows what it DOES.

| Subscriber (name) | `OrderConfirmed` | `InvoiceIssued` | `OrderShipped` | `OrderCancelled` |
|---|---|---|---|---|
| `BillingSubscriber` (`billing`) | issue one invoice (via `InvoiceService.issueFor`), then publish `InvoiceIssued` | ignores | ignores | remember the order as cancelled |
| `FulfilmentSubscriber` (`fulfilment`) | remember the lines | `port.ship(...)`, record the view, mark processed, publish `OrderShipped` | ignores | remember the order as cancelled |
| `InventorySubscriber` (`inventory`) | ignores | ignores | commit the reservation (`onHand -= q`, `reserved -= q`) | release the reservation (`reserved -= q`) |
| `OrderSubscriber` (`ordering`) | ignores | move to `INVOICED` | move to `SHIPPED` | ignores (the cancel already moved the order) |

### 8.2 Idempotent consumers: two keys, not one

At-least-once delivery (the lab redelivers on purpose) means every subscriber must tolerate duplicates. The event id alone is not enough, because two DIFFERENT events can concern the same
order (a confirmation and a cancellation, an invoice and a shipment). Each subscriber therefore checks the event id AND the state of what it owns:

| Subscriber | Key 1: event id | Key 2: state | When the id is remembered | Where the ignored count lives |
|---|---|---|---|---|
| billing (`InvoiceService.issueFor`) | `InMemoryInvoiceStore.markProcessed` | order cancelled, or the order already has an invoice | FIRST, before the invoice is created and before `InvoiceIssued` is published (17 section 8 item 23) | `InMemoryInvoiceStore.ignoredCount` |
| fulfilment (`FulfilmentSubscriber.ship`) | `InMemoryShipmentStore.isProcessed` / `markProcessed` | order cancelled or already shipped | AFTER the port succeeded and the view was recorded, so a failed port call is retried by redelivery | `InMemoryShipmentStore` counter |
| inventory (`InventorySubscriber.apply`) | its own `processed` set | the reservation must be `ACTIVE` (`commit` and `release` change nothing otherwise) | AFTER the action reported it changed something | `InMemoryInventory.recordDuplicateIgnored` |
| ordering (`OrderSubscriber.apply`) | its own `processed` set | `OrderStatus.canMoveTo` through `InMemoryOrderStore.moveTo` | only after the transition was APPLIED, so an event that arrived too early can still take effect after its missing predecessor is redelivered | `InMemoryOrderStore.recordDuplicateIgnored` |

The four counters are what `GET /lab/consistency` reports as `duplicateEventsIgnored` (billing, fulfilment, inventory, ordering). On a normal standard order every counter stays 0
(`standardOrderGivesACleanConsistencyReportWithoutIgnoredEvents`); redelivering the whole log makes them grow while invoices stay 1, shipments stay 1, the order stays `SHIPPED` and stock stays
3/0/3 (`redeliveringTheWholeLogChangesNothingButTheIgnoredCounters`).

### 8.3 What the bus does not give you

No persistence of undelivered events and no outbox: a crash between a state change and the publish loses the event (17 section 8 item 3). No ordering guarantee across redelivery:
`redeliver-failed` replays per subscriber in event order, which is NOT causal order when a subscriber missed both a confirmation and a later cancellation (known defect 18, section 9.3,
17 section 8 item 18). Every order is serialised by the bus lock and by the inventory lock: correct and simple, wrong for load (17 section 8 item 17). A remote call made by a subscriber
is made WHILE the bus lock is held (section 11.4). Lock order, as read from the code: the bus lock is taken first and module store locks inside it, never the reverse (a module never calls
the bus while holding its own store lock; `OrderSubscriber.on` and `InventorySubscriber.on` take their own monitor and then the store's). A cycle was not found by reading; it is not proven.

---

## 9. The order lifecycle state machine

### 9.1 States and transitions

```mermaid
stateDiagram-v2
    [*] --> CONFIRMED : place order (stock reserved, OrderConfirmed published)
    CONFIRMED --> INVOICED : InvoiceIssued handled by ordering
    INVOICED --> SHIPPED : OrderShipped handled by ordering
    CONFIRMED --> CANCELLED : POST cancel (only from CONFIRMED)
    SHIPPED --> [*]
    CANCELLED --> [*]
```

`OrderStatus` is an enum with ONE transition table, `canMoveTo`: `CONFIRMED` to `INVOICED` or `CANCELLED`; `INVOICED` to `SHIPPED`; `SHIPPED` and `CANCELLED` are terminal (`isTerminal`). There
is no `PENDING` state visible to a client: an order exists only once the stock is reserved. `Order` (the aggregate) owns the invariants (customer id, id and timestamp present, at least
one line, every quantity at least 1, every line total equal to quantity times unit price, the order total computed as the sum of the line totals, no tax) and changes its status only
through `moveTo`, which asks `canMoveTo`. `InMemoryOrderStore.moveTo(orderId, target)` decides and applies atomically under the store lock and answers `APPLIED`, `REJECTED` or
`UNKNOWN_ORDER` with a snapshot: two concurrent cancels, or a cancel racing a late event, have exactly one winner among the transitions the table allows. `CONFIRMED` to `SHIPPED` is
NOT allowed: an `OrderShipped` that overtakes `InvoiceIssued` is ignored until the invoice event has been applied.

| Trigger | Who asks | Allowed from | Result | Stock effect | Error |
|---|---|---|---|---|---|
| `POST /orders` accepted | `OrderService.place` | (new) | `CONFIRMED`, `OrderConfirmed` published | `InventoryApi.reserve`: reserved up by the quantities | |
| `InvoiceIssued` | `OrderSubscriber` | `CONFIRMED` | `INVOICED` | none | |
| `OrderShipped` | `OrderSubscriber` | `INVOICED` | `SHIPPED` | `InventorySubscriber`: onHand and reserved down by the quantities | |
| `POST /orders/{id}/cancel` | `OrderService.cancel` | `CONFIRMED` | `CANCELLED`, `OrderCancelled` published | `InventorySubscriber`: reserved down, onHand unchanged | 404 `order_not_found`, 409 `invalid_transition` otherwise |

Standard order numbers (the pinned fixture): 2 x `P1` at 25000, order total 50000, tax `(50000 * 18 + 50) / 100` = 9000, invoice `INV-000001` total 59000, shipment `SHP-000001` with
tracking `TRK-000001`, final state `SHIPPED`, stock `P1` on hand 3, reserved 0, available 3; the log holds `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003`
`OrderShipped`, each with 4 delivery records, and `POST /lab/redeliver` answers `deliveries` = 4.

### 9.2 Late, duplicate and out-of-order events

An event whose transition is invalid is IGNORED and COUNTED, never applied.

| Order state when the event arrives | `InvoiceIssued` | `OrderShipped` | `POST /cancel` |
|---|---|---|---|
| `CONFIRMED` | applied: `INVOICED` | ignored and counted (the id is NOT remembered, so a redelivery after the invoice event can still apply it) | applied: `CANCELLED` |
| `INVOICED` | ignored and counted (duplicate: the id was remembered) | applied: `SHIPPED` | 409 `invalid_transition`; the reservation is kept (`cancelOfAnInvoicedOrderIsRejectedAndKeepsTheReservation`) |
| `SHIPPED` | ignored and counted | ignored and counted (duplicate) | 409 `invalid_transition` |
| `CANCELLED` | ignored and counted (nothing invoiced or shipped is applied to a cancelled order by ordering) | ignored and counted | 409 `invalid_transition` (cancel twice) |
| unknown order | ignored and counted | ignored and counted | 404 `order_not_found` |

The other modules apply the same discipline to their own data: billing does not invoice a cancelled order and never invoices an order twice; fulfilment does not ship a cancelled or an
already shipped order; inventory commits and releases only an `ACTIVE` reservation, so "ship then late cancel" and "cancel then late ship" both change nothing.

A consequence worth stating plainly: an order stuck in `INVOICED` (fulfilment failed) cannot be cancelled, because only `CONFIRMED` can. There is no compensating "void the invoice" step;
the only recovery is redelivery (`redeliver-failed`). That is a scope decision of the week, not a proof that the lifecycle is complete (section 14).

### 9.3 The hazard: redelivery is not causally ordered (known defect 18)

| | Part A (S07-08): causality respected | Part B (S07-08): hazard |
|---|---|---|
| Steps | arm `billing`, order, cancel, disarm, redeliver `EVT-000002` (`OrderCancelled`) FIRST, then `EVT-000001` (`OrderConfirmed`) | the same, but recover with `POST /lab/redeliver-failed` |
| What billing sees | the cancellation first, remembers the order as cancelled, then the late confirmation is ignored and counted | `OrderConfirmed` first (oldest failed delivery first), it knows nothing of the cancel, issues an invoice, publishes `InvoiceIssued`; then the cancel |
| Result | no invoice, no shipment, order `CANCELLED`, stock released, counters grew, `/lab/consistency` consistent | an invoice exists for a `CANCELLED` order (fulfilment, which remembered the cancel, ships nothing), `/lab/consistency` answers `consistent` false |
| Pinned by | `lateOrderConfirmedAfterTheCancelIsIgnoredAndCreatesNoInvoiceNorShipment` | `redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt` (documents a flaw, endorses nothing) |

Why it happens: the failure switch makes the bus throw before the subscriber runs, so billing missed BOTH events and both are recorded `FAILED` for billing; `redeliverFailed` walks the log
oldest first. The consistency invariant "no `CANCELLED` order has an invoice or a shipment" is the detector. A real system would carry an event version or a per-order sequence the consumer
checks, would use an outbox with ordered delivery, or would compensate with a void (17 section 8 item 18). Related and also OPEN: `BillingSubscriber` marks the event processed before it publishes
`InvoiceIssued` (17 section 8 item 23).

A second observation from reading the code, not in the brief's defect list and UNVERIFIED (no test covers it): `OrderService.cancel` calls `InMemoryOrderStore.moveTo` under the store lock only; it does
not take the bus lock until it publishes. If a cancel for an order arrives on another thread while the cascade of that same order is still running under the bus lock (the order id is
predictable in the lab), the cancel can win the transition between billing's step and ordering's `InvoiceIssued` step. Fulfilment has not yet seen the `OrderCancelled` event (it is waiting for the
bus lock), so it could still ship; ordering then ignores the later events, inventory commits an `ACTIVE` reservation, and the late release changes nothing. PREDICTED outcome: a `CANCELLED`
order that has an invoice and a shipment, flagged by `/lab/consistency`. The window is small and needs a guessed id; it is the same class of problem as defect 18 (state decided in one place,
events delivered in another).

---

## 10. Sequences

### 10.1 Success: the standard order (in-process fulfilment)

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant OC as OrderController
    participant OS as OrderService
    participant CAT as CatalogApi
    participant INV as InventoryApi
    participant BUS as InProcessEventBus
    participant BIL as BillingSubscriber
    participant FUL as FulfilmentSubscriber
    participant IVS as InventorySubscriber
    participant ORS as OrderSubscriber
    C->>OC: POST /api/v1/orders (2 x P1)
    OC->>OC: media type, strict JSON, id patterns (400 or 415)
    OC->>OS: place(PlaceOrderCommand)
    OS->>OS: invalid_lines then invalid_quantity
    OS->>CAT: find(P1) gives price 25000
    OS->>OS: draw ORD-000001 and build Order (CONFIRMED)
    OS->>INV: reserve(ORD-000001, lines) all or nothing
    OS->>OS: store the order
    OS->>BUS: publish(OrderConfirmed)
    Note over BUS: EVT-000001 logged, queue drained on this thread under the bus lock
    BUS->>BIL: EVT-000001 issues INV-000001 total 59000
    BIL->>BUS: publish(InvoiceIssued) is enqueued as EVT-000002
    BUS->>FUL: EVT-000001 remembers the lines
    BUS->>IVS: EVT-000001 ignores
    BUS->>ORS: EVT-000001 ignores
    BUS->>FUL: EVT-000002 port.ship gives SHP-000001
    FUL->>BUS: publish(OrderShipped) is enqueued as EVT-000003
    BUS->>ORS: EVT-000002 CONFIRMED to INVOICED
    BUS->>IVS: EVT-000003 commit gives on hand 3 reserved 0
    BUS->>ORS: EVT-000003 INVOICED to SHIPPED
    BUS-->>OS: publish returns, queue empty
    OS->>OS: re-read the order from the store
    OS-->>OC: OrderView with status SHIPPED
    OC-->>C: 201 order object
```

The `publish` calls made by handlers return immediately (they only enqueue); that is why the cascade is a loop and not a recursion, and why EVT-000003 is delivered after EVT-000002 finished
for all four subscribers. The response is built from a re-read of the store (`store.find(orderId)`), not from the object `place` created, because delivery may already have moved the order on.
Deliveries to billing, inventory and ordering that "ignore" an event are still logged `DELIVERED`: that is why each event shows four delivery records.

Failure answers on the way (all in the contract body, status and `error` only compared): 415 `unsupported_media_type`; 400 `invalid_request` (strict reader: trailing tokens, duplicate or unknown
properties, wrong types, a non-integral or out-of-int-range quantity, an id that does not match `[A-Za-z0-9-]{1,32}`, a body above 16 KiB); 422 `invalid_lines`; 422 `invalid_quantity`; 404
`product_not_found` (first unknown product in line order); 422 `insufficient_stock` (first line, in line order, that cannot be reserved: nothing is reserved). The order of checks is identical in the
baseline.

### 10.2 Failure: a listener fails after the order was accepted (billing armed)

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant OS as OrderService
    participant BUS as InProcessEventBus
    participant FS as FailureSwitch
    participant BIL as BillingSubscriber
    participant LAB as Lab operator
    C->>OS: POST /api/v1/orders (billing armed)
    OS->>BUS: publish(OrderConfirmed) as EVT-000001
    BUS->>FS: failIfArmed(billing)
    FS-->>BUS: InjectedFailureException
    Note over BUS: caught, recorded FAILED for billing, other subscribers still receive EVT-000001
    BUS-->>OS: publish returns normally
    OS-->>C: 201 with status CONFIRMED, stock on hand 5 reserved 2 available 3
    LAB->>BUS: POST /lab/fail?listener=none
    LAB->>BUS: POST /lab/redeliver-failed
    BUS->>BIL: EVT-000001 again, issues INV-000001, publishes InvoiceIssued
    Note over BUS: the loop continues, fulfilment ships, inventory commits, ordering reaches SHIPPED
    BUS-->>LAB: 200 redelivered 1 stillFailing 0
```

The client is not told that a listener failed: the 201 carries the state reached (`CONFIRMED`) and the truth is in `GET /lab/events` (the delivery to billing is `FAILED`) and in
`GET /lab/consistency` (`stuckOrders` 1, `consistent` true: a stuck order is eventual consistency, not an invariant violation). Disarming alone heals nothing: there is no background retry
(`billingFailureHealsStepByStepWithRedeliverFailed`). The contrast with the baseline is the point of S07-07: there the same injected failure makes the call chain throw after the stock was reserved
and the order stored, the client gets 500 `order_failed`, and the order stays `CONFIRMED` with its stock reserved until someone cancels it by hand (section 12).

Which listener leaves which state (PREDICTED from the code, pinned by `ModularBehaviourTest`): `billing` armed gives an order `CONFIRMED`, no invoice, stock 5/2/3; `fulfilment` armed gives `INVOICED`,
an invoice, no shipment, stock 5/2/3; `inventory` armed gives `SHIPPED` with the stock still reserved, so the consistency report names violations; `ordering` armed gives an order stuck `CONFIRMED`
while the invoice and the shipment exist and the stock is committed, so the report also names violations (a billing or fulfilment failure alone is a stuck order, not a violation). All four heal with `redeliver-failed` once the switch is `none`.

### 10.3 Cancel

```mermaid
sequenceDiagram
    autonumber
    participant C as Client
    participant OS as OrderService
    participant ST as InMemoryOrderStore
    participant BUS as InProcessEventBus
    participant BIL as BillingSubscriber
    participant FUL as FulfilmentSubscriber
    participant IVS as InventorySubscriber
    C->>OS: POST /api/v1/orders/ORD-000001/cancel
    OS->>ST: moveTo(ORD-000001, CANCELLED) atomically
    alt unknown order
        ST-->>OS: UNKNOWN_ORDER
        OS-->>C: 404 order_not_found
    else not CONFIRMED
        ST-->>OS: REJECTED with current view
        OS-->>C: 409 invalid_transition
    else CONFIRMED
        ST-->>OS: APPLIED with the stock lines
        OS->>BUS: publish(OrderCancelled)
        BUS->>BIL: remember the order as cancelled
        BUS->>FUL: remember the order as cancelled
        BUS->>IVS: release the ACTIVE reservation, reserved down by the quantities
        OS-->>C: 200 order object with status CANCELLED
    end
```

The state change happens BEFORE the event: the order is `CANCELLED` in the store the moment `moveTo` succeeds, and the stock is released by the inventory subscriber afterwards. If the inventory
listener is armed, the order is `CANCELLED` and the stock stays reserved until redelivery (17 section 8 item 4); `/lab/consistency` reports "reserved but orders CONFIRMED or INVOICED hold 0".

### 10.4 The inventory reservation: all or nothing, and the concurrency invariant

```mermaid
flowchart TB
    START["InventoryApi.reserve(orderId, lines)"] --> LOCK["take the ONE inventory lock"]
    LOCK --> KNOWN{"a reservation for this orderId exists (any state)?"}
    KNOWN -->|"yes"| NOOP["return, nothing changes (idempotent per orderId)"]
    KNOWN -->|"no"| PHASE1["phase 1, in line order: quantity at least 1, product known, claimed so far plus this line within available"]
    PHASE1 -->|"unknown product"| E1["DomainException NOT_FOUND product_not_found, nothing changed"]
    PHASE1 -->|"claimed exceeds available"| E2["DomainException UNPROCESSABLE insufficient_stock naming the first failing line, nothing changed"]
    PHASE1 -->|"every line fits"| PHASE2["phase 2: reserved up by each quantity, store the reservation ACTIVE"]
    PHASE2 --> UNLOCK["release the lock"]
```

The two phases under one lock are what make the operation all or nothing: the check of every line (counting a product that appears twice in the same call against what the call already claims) happens
before the first change, so a second line that cannot be satisfied never leaves the first line reserved. The invariant the lab races is `0 <= reserved <= onHand` at every moment, and `available =
onHand - reserved`. Scenario S07-03 starts 10 parallel orders for the single unit of `P2`: PREDICTED exactly one 201 and nine 422 `insufficient_stock`, `P2` never below 0, `/lab/consistency` true on both apps. The
reservation then has three states, `ACTIVE`, `COMMITTED` (by `OrderShipped`) and `RELEASED` (by `OrderCancelled`); `commit` and `release` act only on `ACTIVE`, which is what makes them idempotent and what makes
"ship then late cancel" harmless.

Two honest limits. `OrderService.place` builds and validates the `Order` aggregate BEFORE it reserves, precisely so that no failure after the reservation can leave stock held for an order that was never stored;
but between the reservation and `store.add` a short window exists in which `/lab/consistency` can see stock reserved for an order that is not yet stored (17 section 8 item 20), and a rejected order has already drawn
its id, so the id is burned (items 16 and 19). One lock serialises all stock changes: correct and simple, not scalable (item 17).

---

## 11. Extraction topology: in-process versus remote through `FulfilmentPort`

The extraction exercise is the point of the week: the `fulfilment` module already hides behind one interface, so moving it into its own process is a configuration change plus a second
application, and nothing in the subscriber, the events or any other module moves.

### 11.1 The two topologies

```mermaid
flowchart LR
    subgraph IN["mode in-process (default): one JVM"]
        direction LR
        FS1["FulfilmentSubscriber (unchanged)"] --> PORT1["FulfilmentPort"]
        PORT1 --> LOC["LocalFulfilmentPort"]
        LOC --> LED["LocalShipmentLedger: SHP and TRK sequence, receipt per order (idempotent per orderId)"]
    end
    subgraph RE["mode remote: two JVMs, both loopback"]
        direction LR
        FS2["FulfilmentSubscriber (unchanged)"] --> PORT2["FulfilmentPort"]
        PORT2 --> HTTP["HttpFulfilmentPort (the only java.net.http user)"]
        HTTP -->|"POST /api/v1/shipments, connect 500 ms, request 2000 ms"| SVC["fulfilment-service :20703: ShipmentController, ShipmentRules, InMemoryShipmentStore, LabMode"]
    end
```

| Aspect | `in-process` | `remote` |
|---|---|---|
| Selected by | `ordertown.fulfilment.mode=in-process` (default, also when absent) through `PortSelection` (`@ConditionalOnProperty`, `matchIfMissing`) | `ordertown.fulfilment.mode=remote` plus `ordertown.fulfilment.url` (loopback, validated by `StartupChecks`) |
| Port bean | `LocalFulfilmentPort` with its resettable `LocalShipmentLedger` | `HttpFulfilmentPort(url, connectTimeoutMs, readTimeoutMs)` |
| Shipment ids | the ledger's sequence, `SHP-000001`.., reset by the monolith's lab reset | the service's sequence; the monolith's reset does not touch it (reset the service separately) |
| Idempotency | per `orderId` alone, lines not compared (`LocalFulfilmentPort` class comment) | per `orderId` AND lines: same lines are a replay (200, `Idempotent-Replay: true`), different lines are 409 `shipment_conflict` |
| Can fail | never (it throws nothing) | `FulfilmentUnavailableException` for an I/O error, a timeout, an interruption, any status other than 200 or 201, an oversized or malformed body, a missing required field, a receipt for another order |
| Changes in other code | none | none (the subscriber, `ShipmentService.record`, the events, the other four modules and the contract are identical); the diff is `PortSelection` plus the existence of `HttpFulfilmentPort` |
| What the monolith still stores | its own `ShipmentView` (copies only the five known fields, `shippedAt` from its own clock) | the same: the service's extra fields never reach the monolith's view or its HTTP response (`anEvolvedShipmentWithAnUnknownFieldIsReadTolerantlyAndTheFieldDoesNotLeak`) |

### 11.2 The port as the explicit boundary

`FulfilmentPort.ship(ShipmentRequest)` returns a `ShipmentReceipt(shipmentId, orderId, carrier, trackingCode, status)` or throws `FulfilmentUnavailableException`. It is idempotent per `orderId`
by contract: that single property is what makes recovery by redelivery safe. The subscriber depends on the interface, never on an adapter, and it deliberately does not catch
`FulfilmentUnavailableException`: the exception propagates to the bus, the delivery is recorded `FAILED`, and the event id is NOT marked processed, so a later redelivery tries again. Success
marks the id processed only after the shipment is recorded. The service has its OWN copy of the shipment rules (`ShipmentRules`, `Shipment`, `InMemoryShipmentStore`): no code is shared with the
monolith, so drift is caught only by `ShipmentContract` and scenario S07-09 (17 section 8 items 11, 12, 24).

### 11.3 The tolerant reader on both sides of the evolution

The backward-compatible evolution is the service's lab mode `EVOLVED`: every shipment object gets `"estimatedDeliveryDays":2` appended AFTER `status`. An old client must keep working, so
`HttpFulfilmentPort.parse` ignores unknown fields but is strict about what it needs: the body must be a JSON object (trailing tokens refused, `FAIL_ON_TRAILING_TOKENS`), at most 64 KiB (65,536
characters), the five fields `shipmentId`, `orderId`, `carrier`, `trackingCode`, `status` must be non-blank strings, and `orderId` must equal the request's order id. A new field is an
addition; removing or renaming one of the five would be a breaking change that the client turns into `FulfilmentUnavailableException` (ADR-011). Both sides are tested separately:
`HttpFulfilmentPortAdapterTest` (20 tests against a fake JDK `HttpServer`: unknown field tolerated, each required field enforced, 500/409/503 become unavailable, malformed and trailing-garbage bodies,
the cap, a receipt for another order, a slow server given up on within a bound, a refused connection, interruption restores the flag), `ModularRemoteModeTest` (8 tests, the whole app against a fake
service), `LabModesTest` (the real service's FAIL, SLOW, EVOLVED shapes) and scenario S07-11.

### 11.4 Failure modes that the extraction adds (PREDICTED from the code; scenarios S07-10 and S07-11 are the executable form)

| Situation | What the code does | Order state afterwards | Recovery |
|---|---|---|---|
| Service in `FAIL` mode (503 `service_unavailable`) | status other than 200 or 201: `FulfilmentUnavailableException` | `INVOICED`, the `POST /orders` still answers 201, the delivery of `InvoiceIssued` to fulfilment is `FAILED`, exactly one attempt (no retry in the client) | set the mode to `NORMAL`, then `POST /lab/redeliver-failed`: ships exactly once |
| Service not running | connect refused: `IOException`, "not reachable" | the same | start the service, redeliver |
| Service in `SLOW` mode (default delay 4000 ms) | the client gives up at the request timeout (2000 ms): `HttpTimeoutException`, "did not answer in time" | the same | after `NORMAL`, redeliver |
| Malformed or evolved body | malformed: unavailable; evolved: tolerated | `INVOICED` / `SHIPPED` | n/a / none needed |
| Wrong HTTP method during `FAIL` | the failure is applied inside the controller methods, so a wrong method answers 405, not 503 (17 section 8 item 21) | no effect on the client's POST | none |

Two consequences that deserve a sentence each. First, a timeout is not a failure: the unknown outcome. In `SLOW` mode the service sleeps BEFORE it validates and creates, then still creates the
shipment after the client has gone away (reading `ShipmentController.create`: `applyLabMode()` first, then the store call; Tomcat 11 behaviour UNVERIFIED). The monolith records the delivery as
`FAILED` and the order stays `INVOICED`, yet the service may now hold a shipment the monolith does not know. The recovery is correct only because the port is idempotent per `orderId`: the redelivery
POSTs the same order and lines, the service answers 200 with the existing shipment and `Idempotent-Replay: true`, and no second shipment exists (also pinned for the fake service by
`redeliveringInvoiceIssuedAfterShippingCreatesNoSecondRemoteShipment`). Second, the remote call is made by the subscriber, which runs on the publisher's thread WHILE the bus-wide lock is held. A slow
service therefore delays every other order's event delivery and `/lab/consistency` (which takes the same lock) by up to the connect plus request timeouts per call (500 ms plus 2000 ms, PREDICTED
worst case for one call); with no retry and no circuit breaker (17 section 8 item 10) that is bounded but visible. The request timeout bounds the wait for the response, not a body that dribbles
(17 section 8 item 22).

### 11.5 What extraction costs (PREDICTED direction, no measurement)

| Cost | Direction | Reasoning | When the prediction would be wrong | Measured |
|---|---|---|---|---|
| Latency of `POST /orders` in remote mode | higher | one extra loopback HTTP round trip, JSON write and parse, inside the request thread | if loopback overhead is below the noise of the in-process path on the target machine | blank until measured ([11 Performance](11-PERFORMANCE.md)) |
| Failure modes | more | a network call can be refused, slow, malformed or evolved; in-process it cannot | never wrong in kind, only in frequency | not applicable |
| Operational surface | larger | one more process to start, health-check, reset and keep contract-compatible | if the second process is started by the same script and nobody operates it separately | not applicable |
| Independent change of fulfilment | easier | the contract is explicit, versioned by tolerant reading, tested by `ShipmentContract` | if both processes are always released together, the coupling is organisational not technical | not applicable |

Nothing here says remote is better or worse in throughput or latency than in-process or than the baseline: that comparison does not exist in this week (brief section 10); the table has no numbers on purpose.

---

## 12. The baseline's tangle

The baseline answers the same HTTP contract, so `OrderTownContract` passes on both (PREDICTED, C-05), and its structure is the opposite of the modular app: packages by technical layer (`controller`,
`service`, `repository`, `model`, `config`), no module boundary, class names that carry the area keywords so that the Coupling tool can assign areas (`Catalog`/`Product`, `Inventory`/`Stock`,
`Invoice`/`Billing`, `Shipment`/`Fulfil`, `Order`). The code marks every deliberate flaw with the comment `BASELINE FLAW`.

```mermaid
flowchart LR
    ORDS["OrderService (area order)"]
    BILS["BillingService (area billing)"]
    SHIS["ShipmentService (area fulfilment)"]
    INVS["InventoryService (area inventory)"]
    PR["ProductRepository (catalog)"]
    IR["InventoryRepository (inventory)"]
    NR["InvoiceRepository (billing)"]
    SR["ShipmentRepository (fulfilment)"]
    OR["OrderRepository (order)"]
    ORDS -->|"reaches into four other areas' repositories"| PR
    ORDS --> IR
    ORDS --> NR
    ORDS --> SR
    ORDS -->|"1 call: issueInvoice"| BILS
    ORDS -->|"2 call: ship"| SHIS
    BILS -->|"call back via @Lazy setter: markInvoiced"| ORDS
    SHIS -->|"sets SHIPPED with no state check"| OR
    SHIS -->|"commits stock"| IR
    INVS -->|"reads orders to recompute reserved and shipped"| OR
    IR -->|"stock store depends on the order area's OrderLineRecord"| ORDS
```

(The last edge is drawn to the order area as a whole: `InventoryRepository` uses `OrderLineRecord`, the order area's shared model class.)

| Flaw | Where | Modular counterpart |
|---|---|---|
| 1 Reach-through: one method touches five areas' data | `OrderService.place` uses `ProductRepository`, `InventoryRepository`, `InvoiceRepository`, `ShipmentRepository` directly | `OrderService` may call only `CatalogApi` and `InventoryApi` (MR3, MR1); everything after confirmation is an event |
| 2 One synchronous chain, no events, no compensation | `place` stores the order `CONFIRMED`, then `BillingService.issueInvoice`, then `ShipmentService.ship`; an injected failure throws `InjectedFailureException`, translated to 500 `order_failed` | isolated delivery: 201, a recorded `FAILED` delivery, redelivery |
| 3 Cycles between areas | `BillingService` calls back into `OrderService.markInvoiced` (a `@Lazy` setter, because constructor injection cannot build the cycle); `ShipmentService` uses `OrderRepository`; `InventoryService` reads `OrderRepository` while `OrderService` writes `InventoryRepository` | `ordering` to `catalog` and `inventory` only; `inventory` never looks at orders and reacts to events |
| 4 Shared mutable model classes | `OrderRecord`, `InventoryRecord`, `InvoiceRecord`, `ShipmentRecord` are mutable and used by every area; the same `OrderRecord` object is held by the order service and mutated by billing and shipment | immutable views at every boundary (`OrderView`, `InvoiceView`, `ShipmentView`, `StockView`) |
| 5 No state machine | `ShipmentService.ship` sets `SHIPPED` with no check; `markInvoiced` checks only `CONFIRMED`; cancel checks `CONFIRMED` | `OrderStatus.canMoveTo` is the one table |
| 6 No healing | an armed `billing` leaves a `CONFIRMED` order with its stock reserved (no event log, no redelivery); an armed `fulfilment` leaves an `INVOICED` order that cannot even be cancelled; only a manual cancel of a `CONFIRMED` order releases stock | `redeliver-failed`, with the ordering hazard of section 9.3 |

The baseline's lab accepts only `billing`, `fulfilment` and `none` for `/lab/fail` (there are no subscribers; the named service call throws), answers 404 `not_found` for `/lab/redeliver`,
`/lab/redeliver-failed` and `/lab/events`, and returns `duplicateEventsIgnored` with all zeros in `/lab/consistency`. The baseline does not burn an order id on a rejected order (the id is drawn after
the reservation) while the modular app does (17 section 8 items 16 and 19): every contract assertion agrees, the id that follows a rejection does not.

Tests that pin the tangle: `BaselineFlawTest` (8 tests: 500 `order_failed` in the contract body, one `CONFIRMED` order with reserved stock and no invoice, reported as a stuck order and not as a violation, the failure is sticky, only a manual cancel heals,
a fulfilment failure leaves an uncancellable `INVOICED` order, validation rejects before the chain so an armed failure does not show through, no redelivery and no event log) and `BaselineShapeTest` (8 tests:
each states a rule of the kind the modular app enforces and asserts with `assertThrows(AssertionError.class, ...)` that it IS violated, plus a guard and positive controls). They document behaviour that must
never be copied; they do not endorse it (17 section 8 item 13).

Coupling tool, PREDICTED results (the reviewer's hand estimates, UNVERIFIED until `bash scripts/compare.sh` runs, C-15; known defect 14: numbers are indicative, areas come from class-name keywords, a class
without a keyword is area `other`):

| Key | Modular (package style) | Baseline (name style) | Measured |
|---|---|---|---|
| `classes` / `main_files` | about 70 | about 37 | blank |
| `area_edges` | 2 | about 8 | blank |
| `bidirectional_area_pairs` | 0 | about 3 | blank |
| `area_cycles` | 0 | 1 | blank |
| `fan_out_max` | about 3 | about 7 | blank |
| `cross_area_internal_refs` | 0 | about 13 | blank |

The criterion is the one the tool states: distinct directed area pairs, strongly connected components with more than one area, and references into another module's `internal` package (package style) or to another area's
`*Repository` or `*Record` class (name style). A lower count means fewer places where one area's change can reach another, by THIS definition only. It does not mean fewer lines, fewer bugs or higher speed, and
the modular app has MORE files than the baseline (about 70 against about 37) and more structure than a five-class shop needs (17 section 8 item 1).

---

## 13. Threat and trust boundaries

There is no database, no token and no password in this week: the system holds fictional data and no secret. The boundaries below are about what can reach the lab (which can reset state and
inject failures) and what the monolith trusts when it calls out. Authentication does not exist (17 section 8 item 5); the guard raises the bar against browser-borne attacks, it is not authentication.

```mermaid
flowchart TB
    NET["Network peer (another machine)"]
    PAGE["Web page in the user's browser (cross-origin POST, DNS rebinding)"]
    PROC["Another local process or user"]
    CURL["Learner with curl, scripts, scenarios"]
    subgraph LOOP["Loopback boundary: server.address=127.0.0.1, StartupChecks refuses anything else"]
        subgraph APP["modular app :20701 (baseline :20702 and fulfilment-service :20703 follow the same rules)"]
            API["/api/v1/** and /actuator/health: strict JSON, 16 KiB body cap, no authentication, SIMULATED data"]
            FILTER["LabGuardFilter on /lab/**: 1 flag off gives 404, 2 Host must be 127.0.0.1:port or localhost:port else 403 forbidden_host, 3 POST needs X-OrderTown-Lab: 1 else 400 lab_header_required"]
            LAB["LabController (a bean only when ordertown.lab.enabled=true)"]
        end
        subgraph OUT["Outbound boundary"]
            CLIENT["HttpFulfilmentPort: loopback http URL only, no redirects, no proxy, 64 KiB cap, tolerant reader"]
        end
    end
    SVC["fulfilment-service :20703 (SIMULATED remote system)"]
    NET -.->|"no route: the socket is bound to 127.0.0.1"| APP
    PAGE -->|"simple POST lacks the custom header, a custom header forces a preflight that nothing answers, a foreign Host is refused"| FILTER
    PROC -->|"can connect: residual risk, no authentication"| API
    CURL --> API
    CURL --> FILTER
    FILTER --> LAB
    CLIENT --> SVC
```

| Threat or abuse case | Control (class) | Order of the checks | Residual risk |
|---|---|---|---|
| Reaching the app from another machine | `StartupChecks` refuses any `server.address` other than `127.0.0.1` (also a missing value, which would bind every interface); same rule in the baseline and the service | before any bean exists (`BeanFactoryPostProcessor`) | another local process or user can still connect (item 5) |
| Discovering that a lab exists | flag off: `LabGuardFilter` answers 404 `not_found` for EVERY method and every `/lab/**` path (also unknown ones), before the guard | flag, then Host, then header | none for the flag-off default |
| Cross-origin simple POST to `/lab/reset` (a page the user visits) | `X-OrderTown-Lab: 1` required on every lab POST (400 `lab_header_required`); a custom header forces a CORS preflight and no CORS configuration exists anywhere | Host check first, then header | a page that sets the header is not stopped by this check alone; it needs a preflight to succeed, which nothing answers |
| DNS rebinding to the lab | `Host` must equal `127.0.0.1:<port>` or `localhost:<port>` where the port is the connection's own port (`getLocalPort`), never a header value; otherwise 403 `forbidden_host` | before the header check | the Host check covers `/lab/**` ONLY (reading of `LabGuardFilter.shouldNotFilter`): a rebinding page could read and place fictional orders through `/api/v1/**`; there is no authentication (item 5) |
| A disguised lab path (`/lab;x=y`, percent-encoded letters, `//lab`, `/./lab`, `/a/../lab`, other letter case) | `LabGuard.isLabPath` normalises the way a router might, errs toward matching, and counts an undecodable URI as a lab path | at filter selection | the behaviour of Tomcat 11's own normalisation is UNVERIFIED (C-16) |
| Information leak in an error | one handler (`ApiExceptionHandler`) writes the three-field body; an unexpected exception is `500 internal_error` with a generic message and the details only in the log; the event log stores the exception CLASS NAME only | at the handler | protocol-level errors that never reach a controller (a malformed percent-encoding) and `GET /error` use Boot's error controller shape (item 26) |
| Hostile or broken remote fulfilment answer | `StartupChecks.isLoopbackHttpUrl` (scheme `http`, host `127.0.0.1` or `localhost`, explicit port 1..65535, no user info, no path beyond `/`, no query, no fragment); `HttpFulfilmentPort` uses no redirects and no proxy, accepts only 200 and 201, caps the body at 64 KiB, requires five non-blank string fields, requires the receipt's `orderId` to equal the request's, and never puts a response body in an exception message | URL at startup, the rest per call | the cap is checked after the body was buffered and the request timeout bounds the wait for headers, not a slow body (item 22) |
| Hostile request body | strict reading: 16 KiB cap read as `limit + 1` bytes, strict UTF-8, duplicate properties and trailing tokens refused, exactly the known fields, ids matching `[A-Za-z0-9-]{1,32}`, a quantity that is integral and fits an int; at most 5 lines, quantity 1..100 | media type, then shape, then the business checks | no rate limit; every order is serialised (item 17) |
| Unbounded growth | `EventLog` keeps at most 1000 envelopes; state is bounded by what the lab creates and emptied by reset or restart | n/a | not a load-tested bound |
| Secrets in code, config, logs, tests or examples | none exist in this week; property files and scripts carry no credential | n/a | none introduced; any future secret must not go in a file or a command line |
| Probe classes in production | probes live under `src/test/java` in `probe` packages; `build.sh` builds jars with `-Dmaven.test.skip=true`; `ModuleBoundaryTest` imports with `ImportOption.DoNotIncludeTests` and a guard asserts no probe is in that import | build and test time | none known |

Safe-by-default switches, all in one place for a reviewer: `ordertown.lab.enabled=false`, `server.address=127.0.0.1`, `management.endpoints.web.exposure.include=health`, `management.endpoint.health.show-details=never`,
`spring.mvc.problemdetails.enabled=false`, `spring.web.resources.add-mappings=false`, a loopback-only remote URL, bounded timeouts (100..10000 ms accepted, 500 and 2000 by default). Details and the full threat model are in
[12 Security](12-SECURITY.md) and [07 Configuration](07-CONFIGURATION.md); the decision is ADR-013.

---

## 14. Honest trade-offs and when this design is the wrong choice

| Choice | What it buys | What it costs | When it is the wrong choice |
|---|---|---|---|
| Modular monolith with enforced boundaries | one deployable, one process, one transaction scope (none here), boundaries that a build fails on | structure that a five-class shop does not need (about 70 files for what the baseline does in about 37, PREDICTED, item 1); a convention and 21 rules to keep in step | a prototype with one developer and no extraction in sight: a layered app is cheaper and the rules cost more than they save |
| ArchUnit as the boundary check instead of Spring Modulith | works with a plain JUnit test and the core library, no Boot 4 dependency risk (ADR-002) | static class-file dependencies only: reflection, bean-name wiring, event payloads by string and proxies are invisible (item 6); the rules are hand-written and 10 of 21 factories have a failing example | when the team needs runtime module verification or generated documentation: Modulith's mapping is documented, not built |
| Events for everything after confirmation | ordering never knows billing or fulfilment; a failing consumer does not fail the customer | eventual consistency (item 4), duplicate handling in every consumer, no causal order on redelivery (item 18), harder to read than a call chain | when the business needs a strong, immediate, atomic outcome across steps (a payment that must not be half applied): use a transaction or a saga with compensation |
| In-process synchronous bus under one lock | simple, deterministic, testable without a broker; FIFO and isolation are easy to prove | no outbox, no persistence, every order serialised, a remote call made while the lock is held (items 3, 17) | any load that needs concurrency, or events that must survive a crash |
| Idempotency by event id AND state | duplicates and late events are harmless | four bookkeeping places and four counters; billing marks processed before publishing (item 23) | when events carry a total order and the consumer can simply compare a version |
| Fulfilment behind a port, extractable | the extraction is a configuration plus a second app | a second process, new failure modes, a bounded timeout without retry or circuit breaker (item 10), duplicated rules checked only by contract tests (item 11), a parity gap between the adapters (items 12, 24) | when fulfilment never needs independent scaling, ownership or release: the port is still cheap, the service is overhead |
| Module-private in-memory stores instead of schemas | no database dependency, fast tests, the ownership rule is visible | volatile state, no transactions, so "data ownership" is a rule and not a physical fact (item 2) | when the question is about transactions, schema ownership or migration: that is Week 09's subject and ADR-015's next step |
| Cancel only from `CONFIRMED` | a tiny, total state table | an `INVOICED` order that fulfilment cannot ship cannot be cancelled; no void of an invoice | when the business needs to cancel after invoicing: add `CANCEL_REQUESTED` and a compensating void |
| One synchronous edge pair (catalog, inventory) | price and stock are needed before the order can be accepted; a reservation must be answered immediately | `ordering` is coupled to two modules' APIs, visible as the only 2 area edges | when catalog or inventory moves to another process: those two edges become remote calls and the order path gains their failure modes |

Criteria used for the word "better" anywhere in this week's documents: countable coupling (Coupling tool keys), a rule that can fail (probes), a recovery that is demonstrated (scenarios S07-06 to S07-10), and
a stated cost. Where a criterion is not measured the direction is PREDICTED and the measurement table is blank.

---

## 15. Predictions and when they would be wrong

| Prediction (PREDICTED, nothing executed) | Reasoning | Would be wrong if |
|---|---|---|
| The standard order ends `SHIPPED` with invoice 59000, shipment `SHP-000001`, stock 3/0/3, three events with four deliveries each | the cascade traced in section 10.1 | Boot 4 / Spring 7 changes how `ObjectProvider.orderedStream()` or filters behave; a subscriber's name changes the order |
| `ModuleBoundaryTest` passes and every probe test passes | the rules and probes were read against the import graph | ArchUnit 1.4.1 fails on an empty selection or names classes differently (C-02), or a probe class accidentally depends on something else |
| The modular app has 0 area cycles and 0 internal references; the baseline has 1 cycle and about 13 | hand count of imports | the Coupling tool's word matching finds a same-package use the author missed, or the baseline name keywords classify a class differently (item 14) |
| `redeliver-failed` after a billing failure heals the order | per-subscriber oldest-first retry, then the drain loop | the failure was armed for a different subscriber, or the event was dropped from the 1000-entry log |
| `redeliver-failed` after billing missed both a confirmation and a cancel creates the hazard (an invoice for a cancelled order) | section 9.3 | a future fix adds a per-order sequence check (then defect 18 is closed and the scenario Part B must change) |
| Remote mode gives the same order, invoice and shipment as in-process mode | the port contract and the fake-service test | the real service differs from the fake in a field or an id format (S07-09 checks field by field) |
| A `SLOW` service leaves the order `INVOICED` and later a replay, not a second shipment | section 11.4 | Tomcat 11 aborts the sleeping handler when the client disconnects (then no shipment exists and the redelivery simply creates it, which is also fine) |
| Remote mode adds latency to `POST /orders` | one more loopback round trip inside the request | the difference is below measurement noise |

---

## 16. Where each architecture question is answered

| Question | Where |
|---|---|
| Why a modular monolith and why compare it with a tangle | [ADR-001](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md) |
| Why ArchUnit and not Spring Modulith | [ADR-002](adr/ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md) |
| What is public and what is internal | [ADR-003](adr/ADR-003-module-public-api-and-internal-package-convention.md), section 5 |
| What goes in the shared kernel | [ADR-004](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md), section 6 |
| When a call and when an event | [ADR-005](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), section 4 |
| How the bus delivers, isolates and redelivers | [ADR-006](adr/ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), section 8 |
| Duplicates and idempotent consumers | [ADR-007](adr/ADR-007-idempotent-consumers-and-duplicate-events.md), section 8.2 |
| The order lifecycle and late events | [ADR-008](adr/ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), section 9 |
| Stock reservation, all or nothing | [ADR-009](adr/ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), section 10.4 |
| Extracting fulfilment | [ADR-010](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), section 11 |
| Tolerant reader and contract evolution | [ADR-011](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), section 11.3 |
| Timeouts, failure and recovery by redelivery | [ADR-012](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), section 11.4 |
| The lab guard | [ADR-013](adr/ADR-013-lab-guard-host-header-and-custom-header.md), section 13 |
| What the Coupling tool measures and where it misleads | [ADR-014](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), section 12 |
| Why no database | [ADR-015](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), section 3 |
| When to stay modular and when to extract | [ADR-016](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md), section 14 |
| Which class implements which pattern, and the request traces | [06 Code walkthrough](06-CODE-WALKTHROUGH.md) |
| The executable form of each behaviour | [09 Scenarios](09-SCENARIOS.md), [10 Testing](10-TESTING.md) |
| Cloud equivalents (broker, outbox, service split) | [14 Cloud mapping](14-CLOUD-MAPPING.md), [CLOUD_EQUIVALENCE](../../00-foundation/CLOUD_EQUIVALENCE.md) |
| Sizing and the serialisation limit | [19 Capacity planning](19-CAPACITY-PLANNING.md), [CAPACITY_MODEL](../../00-foundation/CAPACITY_MODEL.md) |
| What to do next (outbox, schemas, event sourcing) | [21 Migration and evolution](21-MIGRATION-AND-EVOLUTION.md), [22 Decision defense](22-DECISION-DEFENSE.md), [ARCHITECTURE_CATALOG](../../00-foundation/ARCHITECTURE_CATALOG.md), [TECHNOLOGY_DECISION_MATRIX](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) |

Source files named in this document, for orientation: [OrderingApi](../apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java),
[FulfilmentPort](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java),
[InProcessEventBus](../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java),
[OrderStatus](../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderStatus.java),
[HttpFulfilmentPort](../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java),
[ArchitectureRules](../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java),
[Coupling.java](../tools/Coupling.java).
