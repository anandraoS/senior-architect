# ADR-003: A module's public API is its root package, everything else lives in `internal`

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Rules and tests cited here are PREDICTED to pass and none was run. ArchUnit 1.4.1 behaviour is UNVERIFIED (check C-02). Verify on the Mac.
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md) (the rules that enforce this convention), [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md) (what modules may share), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md) (the convention is what made extraction cheap).

## Context

Five business modules share one JVM, one Spring context and one class path. Java gives no module privacy at that granularity: a class is `public` or package-private, and a package-private class cannot be reached from a subpackage. The question is how a reader, a compiler and a test can tell "this is what the module offers" from "this is how it does it", cheaply enough that nobody stops following it.

### Functional requirements

- Every module `m` in `catalog`, `ordering`, `inventory`, `billing`, `fulfilment` has a PUBLIC API that other modules and the platform may call, and a PRIVATE implementation nobody else may touch.
- Cross-module calls are only the two declared synchronous edges (`ordering` to `catalog`, `ordering` to `inventory`); everything else is a domain event ([ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md)). The platform (composition root and lab) may use every module API, never an `internal` package. Modules never use the platform.
- HTTP controllers belong to the module that owns the data, but must not become part of the published API.

### Non-functional requirements

- The convention must be checkable from class files without a Spring context (ADR-002).
- It must keep a module extractable: the fulfilment module became a separate process by replacing one adapter ([ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md)); that works only if nobody reached past the port.
- No framework type in the published API, so a caller needs no web or Spring knowledge to use a module (reading: no `org.springframework` import exists in the root packages of the five modules).

### Constraints

- A package-private implementation is impossible: the controller sits in `internal.web` and the implementation in `internal`, different packages, so the implementation classes are `public` and privacy rests on the package name plus the rules, not on the compiler.
- Spring component scanning covers the whole tree from `OrderTownApplication` in the root package.

## Decision

For every module `m`:

- The ROOT package `com.senior.ordertown.m` is the PUBLIC API: interfaces, immutable view and command records, and public exceptions. Nothing else.
- `com.senior.ordertown.m.internal` and its subpackages are PRIVATE: implementation, in-memory store, event subscriber, adapters, controller (`internal.web`), configuration.
- `shared` is the only package every module may use ([ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md)); `platform` is the composition root.

### The package map, by real class names

| Module | Public API (root package) | Private (`internal`, subpackages) |
|---|---|---|
| `catalog` | `CatalogApi`, `ProductView` | `InMemoryCatalog`; `web.CatalogController` |
| `inventory` | `InventoryApi`, `StockView` | `InMemoryInventory`, `InventorySubscriber`, `InventoryErrors`; `web.InventoryController` |
| `ordering` | `OrderingApi`, `OrderView`, `OrderLineView`, `PlaceOrderCommand` | `Order`, `OrderStatus`, `OrderService`, `InMemoryOrderStore`, `OrderIdSequence`, `OrderSubscriber`, `OrderErrors`; `web.OrderController`, `web.OrderRequestParser` |
| `billing` | `BillingApi`, `InvoiceView` | `InvoiceService`, `InMemoryInvoiceStore`, `BillingSubscriber`; `web.BillingController` |
| `fulfilment` | `FulfilmentPort`, `FulfilmentApi`, `ShipmentRequest`, `ShipmentReceipt`, `ShipmentView`, `FulfilmentUnavailableException` | `ShipmentService`, `InMemoryShipmentStore`, `FulfilmentSubscriber`, `PortSelection`; `local.LocalFulfilmentPort`, `local.LocalShipmentLedger`; `remote.HttpFulfilmentPort`; `web.ShipmentController` |

Reading rules that follow from the map:

- The aggregate `Order` is a mutable class with a state machine ([ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md)); it never leaves `InMemoryOrderStore`. Outside the store only immutable `OrderView` snapshots travel, and the API exposes only views.
- Internal classes may use each other freely inside one module (`OrderSubscriber` takes the concrete `InMemoryOrderStore`; `FulfilmentSubscriber` takes `InMemoryShipmentStore` and `ShipmentService`), which is why `internal` classes are `public`.
- A module's controller uses its own API and internals (`OrderController` imports `OrderingApi` and `OrderErrors`), plus `shared` and `shared.web.ApiJson`.
- The platform uses APIs only: `LabController` and `ConsistencyReport` import `OrderingApi`, `BillingApi`, `FulfilmentApi`, `InventoryApi` and their views, plus `shared`. The platform bus class `InProcessEventBus` implements the shared port `EventPublisher`, so modules depend on the port and not on the bus.
- `FulfilmentPort` is deliberately in the public root package: it is the contract of the one module that may later live in another process, and `FulfilmentUnavailableException` is its failure type.
- The module-level `PortSelection` reads its own properties with `@Value` and defaults and uses no platform class; validation of the values is the platform's `StartupChecks` (a `BeanFactoryPostProcessor`, UNVERIFIED Boot 4 behaviour), which therefore knows property names, not module classes.

### What enforces it

| Convention | Rule | Where |
|---|---|---|
| Nobody outside `m` uses `m.internal..` | MR1 (five factories) | `ArchitectureRules` |
| API classes do not mention their own internals (no leaking) | MR5 (five factories) | same |
| Only the declared edges exist | MR3 | same |
| A controller is a private detail, not a published type | MR8 | same |
| No module knows the composition root | MR7 | same |
| API types carry no Spring annotation | NOT a rule (gap, see ADR-002) | convention only |

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Root package is the API, `internal` is private (chosen) | Yes | Matches the default reading of Spring Modulith (module root public, subpackages internal; my reading, UNVERIFIED), so a later move to Modulith needs no renaming. The root package is short to read: a module's whole offer is a handful of files. Risk: nothing stops a wrong class landing in the root package except MR5 and MR8 (and no rule against `@Service` there). |
| B. An explicit `api` subpackage plus `impl` | Yes | Clearer in the file tree. One more package per module and a rule set that names `api` instead of the root; no behavioural gain. Right when a module's root package must also hold package-private helpers. |
| C. Package-private implementation | No here | Impossible with `internal.web` as a separate package; flattening everything into one package gives up the web/store/subscriber split. |
| D. Maven submodules or JPMS modules per business module | Yes | The compiler enforces privacy. Rejected for this lab: three independent builds already exist (ADR-001), component scanning across modules and a fifth-times-five pom cost more than they teach at this size. Right when the boundary must resist people who ignore tests. |
| E. No convention, rely on reviews | Yes | The baseline is the evidence of what happens (`OrderService` uses four foreign repositories). |

Selection criteria, in order: (1) a violation fails a test, (2) the API is readable in one directory listing, (3) a later Modulith move is mechanical, (4) extraction needs no rename.

## Consequences

### Positive

- A module's offer is its root directory: four to six small files, mostly records and one interface. A reviewer sees an API change as a diff in that directory.
- The platform and the lab never need an internal class, so a module can reorganise its internals without touching anything outside. Only MR1 and MR5 have to hold for that to be true.
- `FulfilmentPort` in the public package made the extraction a configuration switch ([ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md)): `FulfilmentSubscriber` depends on the interface, never on `LocalFulfilmentPort` or `HttpFulfilmentPort`.
- Immutable views and commands (records) at the edge prevent the shared-mutable-record problem of the baseline (`OrderRecord`, `InventoryRecord` used by every area).

### Negative

- Privacy is a convention checked by tests, not a compile error (known defect 6): reflection, wiring by bean name and proxies are invisible to ArchUnit.
- Internal classes are `public`, so an IDE offers them everywhere; only the test run tells you that a use is forbidden.
- The root package can collect the wrong things. Rules MR5 and MR8 catch an API type that depends on its internals and a controller in the root; they do not catch an implementation class or a Spring-annotated class placed in the root package.
- The API of one module necessarily mentions shared-kernel types (`StockLine` in `InventoryApi.reserve` and `PlaceOrderCommand`, `DomainException` in the Javadoc and the thrown contract). That is allowed and is the cost of ADR-004.
- Known defect 1: at this size an interface plus a record plus an implementation for each of five tiny modules is more structure than the code needs.

## Validation

All PREDICTED, none run.

- Enforcement: `ModuleBoundaryTest` (`mr1...`, `mr5...`, `mr8RestControllersLiveInWebPackages`, `guardEveryModuleHasApiAndInternalClasses`), probes `BillingTouchesOrderingInternal` (MR1), `OrderingApiLeaksInternal` (MR5), `FulfilmentDependsOnBilling` (MR3). Check C-08.
- Behaviour behind the API: plain tests of the module internals that need no Spring (`OrderServicePlainTest` with 22 tests, `InMemoryCatalogPlainTest`, `InvoiceServicePlainTest`), proving the modules are usable without the web stack. Check C-17.
- Swapping an implementation behind a public interface: `PortSelectionPlainTest`, `LocalFulfilmentPortPlainTest`, `HttpFulfilmentPortAdapterTest`; scenario S07-09 (same results in-process and remote). Check C-12.
- Reading check: the pattern-to-class table above names real classes (check C-20).
- Coupling direction: package-style `cross_area_internal_refs` PREDICTED 0 for modular (S07-12, check C-15); the baseline cannot be measured this way by package, only by class-name keywords.

## Related known defects

17 section 8 items [1](../17-VERIFICATION.md), [6](../17-VERIFICATION.md), [7](../17-VERIFICATION.md), [25](../17-VERIFICATION.md) (the extra `ApiJson` helpers sit in `shared.web`, a framework-using part of the otherwise framework-free kernel), all OPEN.

## Links

- Foundation: [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [README.md](README.md).
- Source (public APIs): [OrderingApi](../../apps/modular/src/main/java/com/senior/ordertown/ordering/OrderingApi.java), [InventoryApi](../../apps/modular/src/main/java/com/senior/ordertown/inventory/InventoryApi.java), [CatalogApi](../../apps/modular/src/main/java/com/senior/ordertown/catalog/CatalogApi.java), [BillingApi](../../apps/modular/src/main/java/com/senior/ordertown/billing/BillingApi.java), [FulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java), [FulfilmentApi](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentApi.java).
- Source (private): [OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java), [InMemoryOrderStore](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/InMemoryOrderStore.java), [PortSelection](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/PortSelection.java), [LabController](../../apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java).
- Rules: [ArchitectureRules](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java), [ModuleBoundaryTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryTest.java).
