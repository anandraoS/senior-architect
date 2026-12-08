# ADR-010: Fulfilment is extracted behind the explicit interface FulfilmentPort, selected by one property

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. All tests, scenarios and checks named below are PREDICTED to pass, none was executed. Checks C-12 (remote parity), C-08 (module rules and probes), C-16 (loopback rules) and C-17 (plain tests) are open (UNVERIFIED).
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 3, 8, 10, 11, 12, 17 and 24 (all OPEN).
- Related: [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-011](ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

### Business context

The fulfilment team wants to run its shipping capability as its own service. The customer must not notice: the same order, the same invoice, the same shipment id and tracking code, the same stock. The monolith must still start and pass its tests with no second process, because a modular monolith that cannot run alone has already stopped being one (ADR-001).

### Functional requirements (brief sections 3.2, 4.4 and 6)

- `FulfilmentPort.ship(ShipmentRequest)` is THE explicit interface: idempotent per order id, throws `FulfilmentUnavailableException` when the shipment cannot be created.
- `ordertown.fulfilment.mode=in-process` (default) uses `LocalFulfilmentPort`; `remote` uses `HttpFulfilmentPort` against the service on port 20703 (`POST /api/v1/shipments`). No change to `FulfilmentSubscriber`, the events or any other module.
- Standard order in both modes: invoice INV-000001 total 59000, shipment SHP-000001, tracking TRK-000001, order SHIPPED, stock P1 on hand 3, reserved 0, available 3.
- A bad mode, a remote mode without a loopback URL, a timeout outside 100..10000 ms and a non-loopback bind address stop the application at startup with a message that names the property (`StartupChecks`).

### Constraints

- No broker, no database, no Docker (ADR-015): the only way for two JVMs to talk is HTTP on loopback.
- The service has its own code (own `ShipmentRules`, own strict reader, own store); nothing is shared with the monolith (17 section 8 item 11).
- Only one class of the whole application may use `java.net.http` (rule MR6).

## Alternatives considered

| Option | Viable? | Assessment (criteria: (1) the subscriber and every other module stay unchanged, (2) the monolith runs alone, (3) the cost of extraction becomes visible and testable, (4) the boundary stays rule-checked) |
|---|---|---|
| A. A port interface in the module's public root package, two adapters in `internal.local` and `internal.remote`, one `@Configuration` (`PortSelection`) chooses by property (chosen) | Yes | Satisfies all four. The seam is one interface the architecture tests already protect (MR5: API does not depend on internal; MR6: HTTP client only in `internal.remote`). |
| B. Move `FulfilmentSubscriber` itself into the service and let it subscribe to the events | Not this week | The truest extraction (the service would own its subscriber and state). It needs a broker or an outbox with network delivery, which does not exist here (17 section 8 item 3). It is the Week 08/09 direction. |
| C. `ordering` calls the service directly after the invoice | No | Adds an `ordering -> fulfilment` edge that the module rule forbids and turns the event flow back into a call chain, which is the baseline's flaw 2. |
| D. Share the shipment rules in a library used by both processes | Yes | No drift, but one release train: any rule change forces both deployments, which is what the extraction is meant to remove. The lab keeps two copies on purpose and relies on `ShipmentContract` and S07-09 to catch drift (17 section 8 items 11 and 12). |
| E. Use Spring `RestClient` or `WebClient` instead of `java.net.http.HttpClient` | Yes | More framework in a module that should show its dependencies; the JDK client has explicit connect and request timeouts, no proxy and no redirect following, all visible in 30 lines. |
| F. Decide inside the subscriber (`if (remote) ... else ...`) | No | Puts the mode switch where the business rule lives and makes the subscriber untestable without both worlds. |
| G. Always remote, no in-process mode | No | The monolith could no longer be started alone and the extraction would have no "before" to compare with (S07-09). |

## Decision

Option A.

```mermaid
flowchart LR
    subgraph M["Modular monolith (one JVM, port 20701, simulated)"]
        BUS["InProcessEventBus"] -->|"InvoiceIssued"| SUB["FulfilmentSubscriber"]
        SUB --> PORT{{"FulfilmentPort (module API)"}}
        PORT -.->|"mode in-process"| LOC["LocalFulfilmentPort + LocalShipmentLedger"]
        PORT -.->|"mode remote"| HTTP["HttpFulfilmentPort (java.net.http)"]
        SUB -->|"records the receipt"| SVC["ShipmentService (FulfilmentApi views)"]
        SUB -->|"OrderShipped"| BUS
    end
    HTTP -->|"POST /api/v1/shipments, loopback only"| FS["fulfilment-service (second JVM, port 20703, simulated)"]
```

### What is behind the seam

- The port types live in the module ROOT package, with no Spring annotation: `FulfilmentPort`, `ShipmentRequest(orderId, lines)`, `ShipmentReceipt(shipmentId, orderId, carrier, trackingCode, status)`, `FulfilmentUnavailableException`. They are the published language of the port. They are deliberately different from the wire format (the service may add fields, ADR-011) and from the module's own `ShipmentView` (which adds `shippedAt` from the injected clock; `ShipmentService.record` copies only the known fields).
- `PortSelection` declares exactly one port bean per mode (`@ConditionalOnProperty`): `LocalShipmentLedger` plus `LocalFulfilmentPort` when the mode is `in-process` or absent, `HttpFulfilmentPort` when it is `remote`, and a fourth bean that throws `IllegalStateException("ordertown.fulfilment.mode must be in-process or remote")` for any other value. The ledger is a separate `Resettable` bean so that a lab reset restarts the shipment sequence, exactly like the service does on its own reset.
- `StartupChecks` in the platform is a `BeanFactoryPostProcessor` that reads the `Environment`. It runs before any other singleton exists; a plain `InitializingBean` would run after the fulfilment subscriber failed with an anonymous missing-bean error (the Javadoc of `StartupChecks` explains it). The service uses an `InitializingBean` because its refusals cannot be pre-empted by a missing bean.
- `FulfilmentSubscriber` drives the port and nothing else. When the port throws, the exception propagates to the bus (recorded FAILED) and the event id is NOT marked processed, so a redelivery tries again; on success the receipt is recorded, the id marked processed and `OrderShipped` published.

### What the extraction changes (and what it does not)

| Aspect | in-process | remote | Direction (PREDICTED, UNVERIFIED) |
|---|---|---|---|
| Call | method call, cannot fail | HTTP POST on loopback, can be refused, slow, malformed | one network call is added per order |
| Failure mode | none | `FulfilmentUnavailableException` after at most about 2.5 s (500 ms connect + 2000 ms request, ADR-012) | order ends INVOICED instead of SHIPPED, healed by redelivery |
| Shipment state | `LocalShipmentLedger` inside the JVM | `InMemoryShipmentStore` of the service AND the monolith's `ShipmentView` copy | the shipment exists in two processes with the same id (S07-09) |
| Reset | one `POST /lab/reset` | the monolith's reset does NOT reset the service: `POST /lab/reset` on port 20703 as well | forgetting it can leave a service that replays or conflicts |
| Idempotence | per order id only (`LocalFulfilmentPort` does not compare lines) | per order id AND lines: same lines replay 200, other lines 409 `shipment_conflict` | known parity gap, 17 section 8 item 24 |
| Operations | nothing to run | a second process to start, health-check and keep contract-compatible | the documented overhead |

What it does not do: this is an extraction of the shipping BACK END, not of the whole module. The module `fulfilment` (subscriber, views, `GET /shipments` controller, remembered lines) stays in the monolith, and the service is called, it does not subscribe. A full extraction (option B) would move the subscriber and its state behind a broker; the seam proven here (port, idempotent business key, tolerant reader, redelivery) is the part of that move that can be rehearsed without one.

### Worked examples

1. Standard order, both modes (mirrors S07-09). In-process: `LocalShipmentLedger.shipmentFor(ORD-000001)` creates SHP-000001 / TRK-000001. Remote: the service creates the same ids from its own sequence after `lab_reset fulfilment`, answers 201, and `HttpFulfilmentPort` maps the five fields to the same `ShipmentReceipt`. Order, invoice, shipment, stock and consistency bodies are PREDICTED equal field by field, 18 parity assertions.
2. Typo in the mode. `ordertown.fulfilment.mode=bogus`: `StartupChecks.check` throws before the first bean; the message names the property; Spring Boot exits non-zero (S07-12, refusals 1 and 3).
3. Reset hazard. In remote mode the lab resets only the monolith; the service still holds ORD-000001 from before. A new order with the same lines is a replay (200, `Idempotent-Replay: true`, same shipment) and works; a new ORD-000001 with other lines is 409, which the client maps to `FulfilmentUnavailableException`, so that order stays INVOICED. Scenarios therefore reset both processes.

## Consequences

### Positive

- The seam is one interface and one `@Configuration`; the extraction touches no subscriber, no event type and no other module (the claim of brief section 6, checked by the compile-time rules and by S07-09).
- The cost of the network is visible and bounded in one class (`HttpFulfilmentPort`), and `ModularRemoteModeTest` exercises all of it against a fake JDK `HttpServer` without the real service.
- The monolith keeps running and testing alone; the remote mode is an opt-in.

### Negative

- Two copies of the shipment rules (17 section 8 item 11) and two idempotence semantics (item 24); only `ShipmentContract` (HTTP, service only) and S07-09 (common cases) connect them. The in-process port is NOT covered by `ShipmentContract` (item 12).
- No retry, no circuit breaker, no pool tuning (item 10): a retry exists only as a lab redelivery.
- The remote call happens inside a synchronous delivery under the bus-wide lock (item 17), so a slow service delays every other order, not only the one waiting for its shipment.
- The contract sources are compiled into the service through a build-helper plugin (item 8, UNVERIFIED C-03): the builds are independent but the shared folder is a coupling point.
- An in-process crash between a state change and the publish still loses the event (item 3), in both modes.

## Validation

All items are PREDICTED to pass, none was run. Maven resolution, the Spring Boot 4.0.0 test annotations and Tomcat 11 behaviour are UNVERIFIED (C-01): verify on the Mac.

| Evidence | Where | Check ID |
|---|---|---|
| `PortSelectionPlainTest` (5): `remoteBeanMethodBuildsTheHttpAdapter`, `anUnsupportedModeIsRefusedWithAMessageThatNamesTheProperty`, `theLedgerIsResettableSoALabResetRestartsTheSequence` | [PortSelectionPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/PortSelectionPlainTest.java) | C-17 |
| `FulfilmentSubscriberPlainTest` (15): `portFailurePropagatesAndLeavesNoShipmentAndNoEvent`, `failedDeliveryIsNotMarkedProcessedSoARedeliveryShips`, `twoOrdersThroughTheRealLocalPortGetSequentialShipments` | [FulfilmentSubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriberPlainTest.java) | C-17, C-12 |
| `LocalFulfilmentPortPlainTest` (10): `idempotencyIsPerOrderIdAndDoesNotCompareLines`, `concurrentShippingOfOneOrderCreatesExactlyOneShipment` | [LocalFulfilmentPortPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/fulfilment/internal/local/LocalFulfilmentPortPlainTest.java) | C-12, C-17 |
| `ModularRemoteModeTest` (8): `standardOrderInRemoteModeGivesTheSameNumbersAsInProcess`, `labInfoReportsTheRemoteMode` | [ModularRemoteModeTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularRemoteModeTest.java) | C-12 |
| `ShipmentContract` (20 tests, run against the real service by `ServiceContractTest`) | [ShipmentContract](../../contract/src/test/java/com/senior/ordertown/contract/ShipmentContract.java), [ServiceContractTest](../../apps/fulfilment-service/src/test/java/com/senior/fulfilment/ServiceContractTest.java) | C-12 |
| Rules: MR6 `mr6HttpClientOnlyInTheRemoteAdapter` with probe `OrderingUsesHttpClient`; MR3 with probe `FulfilmentDependsOnBilling`; MR5 with probe `OrderingApiLeaksInternal` for the API-versus-internal direction | [ArchitectureRules](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ArchitectureRules.java), [ModuleBoundaryViolationProbeTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java) | C-08 |
| Scenario S07-09 (30 assertions: parity of 18 fields, shipment in both processes) and S07-12 (startup refusals 12 of 53 assertions) | [S07-09](../../scenarios/S07-09.sh), [S07-12](../../scenarios/S07-12.sh) | C-12, C-16 |

What would make the prediction wrong: a different `shipmentId` or `trackingCode` between the modes (the two numbering rules drifted), an order stuck INVOICED in the remote run with the service up (the HTTP call failed: read `GET /lab/events` and `.run/fulfilment.log`), or the modular app starting with a bad mode (the startup check ran too late).

## Reversibility

HIGH for the seam, MEDIUM for the service. Removing the remote adapter and the property restores a pure monolith by deleting two classes and one bean method; nothing else referenced them (MR6 guarantees it). Keeping the service while merging it back is harder only because of the second copy of the rules.

## Migration trigger

Reconsider (move to option B, the subscriber and its state behind a broker) when the fulfilment team needs an independent release cadence or failure isolation NOW, when a second consumer of fulfilment appears, or when the shipment views in the monolith start to diverge from the service's records. Before that, add retries with backoff and a circuit breaker only after the timeouts are right (ADR-012), and put the contract under consumer-driven tests (ADR-011). ADR-016 states the criteria for the decision.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../14-CLOUD-MAPPING.md](../14-CLOUD-MAPPING.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Source: [FulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java), [PortSelection](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/PortSelection.java), [FulfilmentSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/FulfilmentSubscriber.java), [LocalFulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalFulfilmentPort.java), [LocalShipmentLedger](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/local/LocalShipmentLedger.java), [HttpFulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java), [ShipmentService](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/ShipmentService.java), [StartupChecks](../../apps/modular/src/main/java/com/senior/ordertown/platform/config/StartupChecks.java), [service ShipmentRules](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/domain/ShipmentRules.java), [service InMemoryShipmentStore](../../apps/fulfilment-service/src/main/java/com/senior/fulfilment/store/InMemoryShipmentStore.java)
- Known limitations: 17 section 8 [item 3](../17-VERIFICATION.md), [item 8](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 12](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md)
