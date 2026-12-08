# ADR-015: There is no database in Week 07; data ownership is shown by module-private in-memory stores, and schema-per-module is the documented next step

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Checks C-04 (each app builds and starts on its port with no datasource), C-17 (plain tests run without Spring) and C-19 (recounted counts, skipped is 0) are open (UNVERIFIED).
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 1, 2, 3, 4, 17 and 20 (all OPEN).
- Related: [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md), [ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

### Business context

A modular monolith earns its name when each module owns its data: no other module reads or writes its tables, and a change to a module's storage cannot break a neighbour. The textbook form is schema-per-module in one database. This lab has to teach the rule and make a violation fail, on a machine where no database is installed, no container runtime is available and nothing may be installed to make the lab run (the generation constraint of the portfolio: generate artifacts and steps, test on another system). A database would also bring credentials, and the standing rule for this week is that no secret exists in any file.

### Functional requirements (brief section 1)

- Every module keeps module-private state: catalog (the fixture products), ordering (orders, the order id sequence, processed-event set), inventory (stock levels, reservations, processed-event set), billing (invoices, cancelled-order set, processed-event set), fulfilment (shipment views, remembered lines, cancelled and shipped sets; the local ledger in in-process mode). The bus keeps the event log (at most the last 1000 envelopes).
- `POST /lab/reset` restores the fixture (P1 5, P2 1), deletes all orders, invoices, shipments, the event log, the processed-event sets and cancelled-order sets, restarts every sequence and clears the failing listener.
- The fulfilment service keeps its own in-memory shipment store; a restart or a lab reset empties it.
- A restart loses everything, in all three apps.

### Constraints

- Java 21, Spring Boot 4.0.0, Spring MVC, actuator, ArchUnit core library; no JPA, no Spring Data, no JDBC driver, no connection pool, no migration tool (a search of the three apps for those words finds nothing, and the poms list only the web, actuator, test and ArchUnit dependencies).
- No Docker and no Compose in this week; ports 20701, 20702 and 20703 only.
- The module rule must stay checkable by a fitness function without a database (ADR-002, ADR-003).

## Alternatives considered

| Option | Viable? | Assessment (criteria: (1) runs with no install and no credential, (2) ownership is visible and a violation fails a test, (3) tests need no external process, (4) honest about what is NOT shown) |
|---|---|---|
| A. Module-private in-memory stores behind the module API, each with its own lock, resettable through the shared-kernel port `Resettable` (chosen) | Yes | Meets all four. What it cannot show: durability, transactions, schema permissions, query planning. |
| B. An embedded database (for example H2) with one schema per module | Yes, but misleading | Shows schema-per-module physically, adds a datasource, persistence annotations or SQL, and dependency versions for Boot 4 that could not be verified; its SQL dialect and locking differ from the server database a team would use, so what it "proves" would have to be re-proved. |
| C. PostgreSQL in a container | No here | No container runtime and nothing may be installed; also adds credentials. The right choice for the Week 03 to Week 09 labs on a machine that has it. |
| D. A file-based database (SQLite) | Partly | Adds durability but one file is one schema: ownership by file is weaker than by package, and it adds a native driver. |
| E. JSON files per module | Partly | Durable and inspectable; adds I/O failure modes and path handling that distract from the module rule. |
| F. One shared in-memory structure for all modules | No | That is the baseline: shared mutable records and repositories used by every area. |

## Decision

Option A, and an explicit statement of what it stands in for.

### How ownership is shown without a database

| Mechanism | Where | What it enforces |
|---|---|---|
| The store is an `internal` class and only the module API exposes it | `InMemoryCatalog`, `InMemoryInventory`, `InMemoryOrderStore`, `InMemoryInvoiceStore`, `InMemoryShipmentStore` | Rule MR1: no class outside module m may use anything in `m.internal`; a probe that violates it is part of the suite. |
| Callers get immutable view records, never the mutable object | `OrderView`, `StockView`, `InvoiceView`, `ShipmentView`, `ProductView`; `InMemoryOrderStore` keeps mutable `Order` objects private and hands out `toView()` snapshots | A neighbour cannot change another module's state by holding a reference to it. The baseline hands out live `InventoryRecord`s and shares `OrderRecord` across areas (flaw 2 of `InventoryRepository`). |
| One private lock per store | `InMemoryInventory.lock`, `InMemoryOrderStore.lock`, the bus lock | There is no cross-module transaction: placing an order is a reservation under the inventory lock followed by an order store write under the order lock followed by an event. This mirrors what schema-per-module forces (no ACID across modules) instead of hiding it. |
| Reads of other modules go through public APIs | `ConsistencyReport` in the platform reads `InventoryApi`, `OrderingApi`, `BillingApi`, `FulfilmentApi` only | What a composition root may do. A cross-module report written against `internal` classes would fail MR1. |
| Reset through a shared-kernel port | `Resettable` implemented by 10 classes (9 always, `LocalShipmentLedger` only in in-process mode): the five module stores, `OrderIdSequence`, the two stateful subscribers `InventorySubscriber` and `OrderSubscriber`, and the bus; the platform resets "every bean of this type", without knowing any internal | The lab reset works without the platform importing a single internal class. |
| Events carry the data neighbours need | the shared-kernel events `OrderConfirmed`, `InvoiceIssued`, `OrderShipped`, `OrderCancelled` carry order id, lines and totals | Fulfilment does not read the ordering store: it remembers the lines from `OrderConfirmed` (ADR-004). |

### The documented next step: schema per module

NOT built, NOT tested here. When a database is available (the Week 03 and later labs have one), the same boundaries become:

1. One database, one schema per module (`ordering`, `inventory`, `billing`, `fulfilment`, `catalog`), one database role per module with grants on its own schema only. No cross-schema foreign key, no cross-schema join, no view over another module's tables.
2. Each module's store class is replaced by an adapter on its schema; the module API and the events do not change.
3. The stock rule moves into the database as a conditional update with a check constraint (ADR-009 option F); the order id and the shipment id become sequences.
4. Each module gets an outbox table written in the SAME transaction as its state change, and a relay publishes from it in per-order order. This closes the gaps that the in-memory bus has: a crash between a state change and the publish loses the event (17 section 8 item 3), `BillingSubscriber` marks an event processed before publishing its follow-up (item 23), and redelivery is not causally ordered (item 18).
5. The ownership rule gets a second fitness function at database level: a test connects as the `billing` role and asserts it cannot read the `ordering` schema.
6. After a module is extracted into its own service (ADR-010, ADR-016) its schema becomes its own database; cross-module reads become API calls or replicated read models (Week 09).

### Worked examples

1. Ownership violation caught. A class in `billing.internal` that imports `InMemoryOrderStore` breaks MR1 and MR3; the test-only probe `BillingTouchesOrderingInternal` does exactly that, and `ModuleBoundaryViolationProbeTest` asserts that the rules report it (PREDICTED).
2. Restart. A restart empties orders, invoices, shipments, stock reservations and the event log together, so the state is consistent after it. The same restart with a durable store for some modules and a volatile one for others would not be; this is why the in-memory choice is all-or-nothing and why a half-persistent variant was not attempted.
3. No cross-module atomicity. Between `inventory.reserve` and `store.add` in `OrderService.place` another thread can read stock that is reserved for an order that does not yet exist (17 section 8 item 20). The in-memory version makes this window visible; a database would not remove it either, unless both writes were in one transaction in one schema, which is exactly what the ownership rule forbids across modules.

## Consequences

### Positive

- Nothing to install, no credential, no secret anywhere (the only environment key is the heap size); a fresh clone builds and runs with a JDK and Maven.
- Tests are deterministic and need no external process: no test is skipped for lack of a database (PREDICTED skipped count 0, C-19); remote-mode tests use a fake JDK `HttpServer` or the real service in scenarios.
- The lab reset is one interface call per store, so every scenario starts from a known fixture in milliseconds.
- The boundary is visible in the package structure and enforced by the same rules that would protect a schema boundary later.

### Negative

- State is volatile in all three apps (17 section 8 item 2): there is no durability to test, no recovery to rehearse after a crash, no backup.
- "Each module owns its data" is shown by packages and view records, not by schemas, roles or transactions; nothing prevents a developer from using reflection or from widening a visibility modifier except the rules and review (17 section 8 item 6).
- Concurrency is correct only inside one JVM: the locks of ADR-009 and ADR-006 prove nothing about row locks, isolation levels or deadlocks between database sessions (the capacity of a database is not exercised).
- The event log is an in-memory ring of 1000 envelopes: older events cannot be redelivered; undelivered events are not persisted (item 3).
- Stock is released only by events and only when the listener works (item 4); with a database one would add a reservation timeout, which is not built.
- Everything is serialised by a few locks (item 17); this is not representative of database behaviour under load, so no performance conclusion is drawn.
- The lab reset is itself a deliberate boundary crossing (every store resettable by the platform); it is guarded by the lab flag and the lab guard (ADR-013) and has no production analogue.
- The contrast with the baseline measures source coupling, not data coupling at runtime (ADR-014).

## Validation

All items are PREDICTED to pass, none was run. There is no database, so nothing is skipped for lack of one.

| Evidence | Where | Check ID |
|---|---|---|
| Stores and their private rules without Spring: `InMemoryInventoryPlainTest` (14), `InMemoryOrderStorePlainTest`, `InMemoryInvoiceStorePlainTest`, `InMemoryShipmentStorePlainTest`, `InMemoryCatalogPlainTest`, `OrderIdSequencePlainTest` | [inventory](../../apps/modular/src/test/java/com/senior/ordertown/inventory/internal/InMemoryInventoryPlainTest.java), [ordering](../../apps/modular/src/test/java/com/senior/ordertown/ordering/internal/InMemoryOrderStorePlainTest.java), [billing](../../apps/modular/src/test/java/com/senior/ordertown/billing/internal/InMemoryInvoiceStorePlainTest.java), [fulfilment](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/InMemoryShipmentStorePlainTest.java) | C-17 |
| Reset restores everything: contract `labResetRestoresTheFixtureAndClearsEverything`; `resetClearsTheLogTheSwitchTheProcessedSetsAndTheSequences`; `resetRestoresTheFixtureForgetsReservationsAndZeroesTheCounter` | [OrderTownContract](../../contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java), [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java), [InMemoryInventoryPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/inventory/internal/InMemoryInventoryPlainTest.java) | C-05, C-06 |
| Ownership by rules: MR1 per module, MR3, MR7, MR8 on production classes; probes `BillingTouchesOrderingInternal`, `InventoryDependsOnPlatform`, `FulfilmentDependsOnBilling` | [ModuleBoundaryTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryTest.java), [ModuleBoundaryViolationProbeTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java) | C-08 |
| Cross-module reads only through APIs: `ConsistencyReportPlainTest` and the consistency body in S07-01 | [ConsistencyReportPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/platform/consistency/ConsistencyReportPlainTest.java), [S07-01](../../scenarios/S07-01.sh) | C-06 |
| The apps start without any datasource, each on its port, with no secret in `application.properties` and `env.example` (static search of the poms and sources for JDBC, JPA, H2, PostgreSQL, Hibernate, datasource and Spring Data terms: no match in the apps) | [modular application.properties](../../apps/modular/src/main/resources/application.properties), [env.example](../../env.example), [modular pom](../../apps/modular/pom.xml) | C-04 |
| Counts and skipped counts match the documents (skipped 0) | [10-TESTING](../10-TESTING.md), [17-VERIFICATION](../17-VERIFICATION.md) | C-19 |

What would make the prediction wrong: a start failure that mentions a datasource (a stray dependency pulled a database auto-configuration in), a plain test that needs Spring (the store was not testable alone), or a reset that leaves state behind (a store missing from the `Resettable` beans: S07-01 and the contract suite would start from a dirty fixture).

## Reversibility

MEDIUM-HIGH per module. A store class can be replaced by a database adapter one module at a time without touching the module API, the events or the HTTP contract; the plain tests of the stores become the specification of the adapters. The cost is real work in the transaction and outbox design (step 4 above), not in the boundary.

## Migration trigger

Reconsider the moment durability matters (any data that must survive a restart), when a second instance of the monolith must run (state is per JVM), when a module is extracted into its own service (its schema becomes its database), or when concurrency must be demonstrated against real row locks. The Week 03 labs show the database mechanics, Week 08 builds on the event vocabulary, and Week 09 owns real multi-service data.

## Links

- [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md) (relational database), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04, D-14), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [Resettable](../../apps/modular/src/main/java/com/senior/ordertown/shared/Resettable.java), [InMemoryOrderStore](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/InMemoryOrderStore.java), [InMemoryInventory](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java), [InMemoryInvoiceStore](../../apps/modular/src/main/java/com/senior/ordertown/billing/internal/InMemoryInvoiceStore.java), [InMemoryShipmentStore](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/InMemoryShipmentStore.java), [InMemoryCatalog](../../apps/modular/src/main/java/com/senior/ordertown/catalog/internal/InMemoryCatalog.java), [LabController](../../apps/modular/src/main/java/com/senior/ordertown/platform/web/LabController.java), [ConsistencyReport](../../apps/modular/src/main/java/com/senior/ordertown/platform/consistency/ConsistencyReport.java), [EventLog](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/EventLog.java), [baseline InventoryRepository](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/InventoryRepository.java)
- Known limitations: 17 section 8 [item 1](../17-VERIFICATION.md), [item 2](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 4](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
