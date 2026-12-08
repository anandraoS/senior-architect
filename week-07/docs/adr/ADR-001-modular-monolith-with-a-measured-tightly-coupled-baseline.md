# ADR-001: A modular monolith, set against a deliberately tightly coupled baseline that implements the same HTTP contract

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was compiled, started, tested or measured. Every number below is PREDICTED, ILLUSTRATIVE or UNVERIFIED; the measurement table is BLANK.
- Date: 2026-12-08 (generation date).
- Dependencies that could not be verified: Spring Boot 4.0.0 and its starters (check C-01), ArchUnit 1.4.1 (C-02), `build-helper-maven-plugin` 3.6.0 (C-03). Verify on the Mac.
- Related: [ADR-002](ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-014](ADR-014-coupling-tool-metrics-and-their-limits.md), [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md).

## Context

OrderTown is an invented online shop. A customer (`C-100`) places an order; inventory reserves stock, billing issues a simulated invoice, fulfilment ships. Week 06 compared four in-process styles (layered, clean, hexagonal, onion) inside one module each. Week 07 asks the next question: what happens when the application has several business areas, and the question is no longer "which layering" but "which area may use which other area, and what stops the rule from eroding".

The claim "a modular monolith is easier to change than a tangled monolith" is a slogan until something is counted. The lab therefore builds two applications that answer the SAME HTTP contract and compares them by stated criteria, and then extracts one module into a separate process (ADR-010) to see what the boundary was worth.

### Functional requirements

- Two independent applications with an identical HTTP contract: `apps/modular` on 127.0.0.1:20701 (five modules `catalog`, `ordering`, `inventory`, `billing`, `fulfilment`, a shared kernel and a composition root `platform`) and `apps/baseline` on 127.0.0.1:20702 (technical packages `controller`, `service`, `repository`, `model`, `config`).
- The standard order (`C-100`, 2 x `P1`) gives the same result in both: order total 50000, invoice `INV-000001` subtotal 50000, tax 9000, total 59000, shipment `SHP-000001` with tracking `TRK-000001`, final state `SHIPPED`, stock `P1` on hand 3, reserved 0, available 3.
- The difference must be visible in four places: static structure (the Coupling tool), enforcement (ArchUnit rules and probes in the modular app, a test that documents the tangle in the baseline), failure behaviour (an injected listener failure) and the cost of extraction.

### Non-functional requirements

- The comparison must not be rigged by behaviour differences: one shared black-box contract suite (`OrderTownContract`, 60 declared tests) is compiled into both apps and runs once per app.
- The baseline must be flawed on purpose and honestly labelled: every flaw is a code comment starting `BASELINE FLAW`, and no flaw is an accident.
- No throughput or latency claim between the two apps (brief section 10): the criterion is change cost and failure containment, not speed.
- No database, no Docker, everything binds 127.0.0.1 (ADR-015, ADR-013).

### Constraints

- Three independent Maven builds, no shared parent: `apps/modular`, `apps/baseline`, `apps/fulfilment-service`. The only shared input is `contract/src/test/java`, added as a test source root by `build-helper-maven-plugin` (the same pattern as Week 06; UNVERIFIED, C-03; known defect 8).
- Java 21, Spring Boot 4.0.0 (UNVERIFIED), JUnit through `spring-boot-starter-test`, no Mockito.

## Decision

Build both applications, keep them contract-identical, and measure the difference with ONE tool (`tools/Coupling.java`, ADR-014) plus the tests that already exist for other reasons.

What each side is, by class name:

| Aspect | Modular (`com.senior.ordertown`) | Baseline (`com.senior.ordertown.baseline`) |
|---|---|---|
| Unit of structure | Module: public root package plus private `internal` package ([ADR-003](ADR-003-module-public-api-and-internal-package-convention.md)) | Technical layer: `controller`, `service`, `repository`, `model` |
| Order placement | `OrderService` calls only `CatalogApi` and `InventoryApi`, stores the order, publishes `OrderConfirmed` | `OrderService.place` calls `ProductRepository`, `InventoryRepository`, `InvoiceRepository`, `ShipmentRepository` directly, then `BillingService.issueInvoice` and `ShipmentService.ship` in one chain |
| Cross-area notification | Domain events over `InProcessEventBus` (ADR-005, ADR-006) | None: direct calls, and call-backs (`BillingService` calls `OrderService.markInvoiced`) |
| State rule | `OrderStatus.canMoveTo` is the one table (ADR-008) | `OrderStatus` carries no rule; checks are scattered in `OrderService` |
| Models | Immutable views at module edges (`OrderView`, `InvoiceView`, ...) | Shared mutable `OrderRecord`, `InventoryRecord`, `InvoiceRecord`, `ShipmentRecord` |
| Enforcement | 21 ArchUnit rule factories, 7 probes (ADR-002) | `BaselineShapeTest` asserts the tangle exists; nothing forbids it |
| Injected billing failure | 201, order `CONFIRMED`, FAILED delivery recorded, healed by `POST /lab/redeliver-failed` | 500 `order_failed`, order stays `CONFIRMED`, stock stays reserved, only a manual cancel heals |

Selection criteria for "better", fixed BEFORE the measurement (a claim without its criterion is not made anywhere in this repository):

1. Static coupling: area edges, bidirectional area pairs, area cycles, maximum fan-out, references into another area's internals (Coupling keys, ADR-014).
2. Enforceability: can a build fail when the boundary is crossed, and can that be shown (rule plus probe).
3. Failure containment: does a failing downstream step leave the system in a state that a documented operation heals.
4. Cost of extraction: how many files change to move one area behind a network call (ADR-010).

PREDICTED Coupling results (hand estimates of the reviewer, UNVERIFIED, C-15), reference metrics on MAIN sources only:

| Key | Modular (package style) | Baseline (name style) |
|---|---|---|
| `classes` / `main_files` | about 70 | about 37 |
| `area_edges` | 2 (`ordering` to `catalog`, `ordering` to `inventory`) | about 8 |
| `bidirectional_area_pairs` | 0 | about 3 |
| `area_cycles` | 0 | 1 |
| `fan_out_max` | about 3 | about 7 |
| `cross_area_internal_refs` | 0 | about 13 |

The prediction is wrong, and the decision must then be revisited, when: the modular app shows `area_cycles` above 0 or `cross_area_internal_refs` above 0 (a rule that should fail the build did not, so the tool or the rules are broken); or the baseline shows numbers close to the modular ones (the baseline is not tangled enough, or the tool's word matching is too weak to see the tangle, ADR-014); or the modular app has MORE files for the same behaviour and the extra structure buys nothing visible (known defect 1: this is the expected cost at this size, about 70 classes against about 37).

## Alternatives considered

| Option | Viable? | Why it was not chosen, and when it would be right |
|---|---|---|
| A. Modular monolith only, no baseline | Yes | Nothing to compare against; "less coupled" would be an assertion. Right when the audience already accepts the argument and wants only the structure. |
| B. Make the baseline by deleting the rules from the modular app | Yes | It would share names, packages and the event bus, so the Coupling tool would measure the rules and not the design; also it would not show a different failure behaviour. Right as a quick experiment, not as evidence. |
| C. Use a clean layered app (Week 06 style) as the baseline | Yes | An honest and more common starting point, but Week 06 already covers layered; the tangle (cycles, shared repositories, call-backs) is what the Coupling keys are designed to expose. Right if the question were "layers or modules" instead of "tangle or modules". |
| D. Go straight to microservices | Yes | Adds a network and one database per service before the boundaries are proven; this is Week 09. The lab extracts ONE module (ADR-010) to show the next step. |
| E. Spring Modulith's own verification instead of hand-written rules | Probably | Modulith 2.x for Spring Boot 4 could not be checked here (UNVERIFIED, known defect 9); see ADR-002. |
| F. Chosen: both apps, one contract suite, one tool, one extraction | Yes | Costs about twice the code and a deliberately bad application whose flaw tests must never be copied (known defect 13). |

## Consequences

### Positive

- The same 60 contract tests run against both apps (`ModularContractTest`, `BaselineContractTest`), so "same behaviour" is one definition, not two opinions.
- The tangle is documented by tests rather than only by prose: `BaselineShapeTest` (8 declared tests) asserts that `OrderService` uses the repositories of four other areas and that cycles exist; `BaselineFlawTest` (8 declared tests) pins the half-applied order after an injected failure.
- The modular side can be attacked on purpose: seven probe classes violate seven rules and the probe test requires the rules to fail (ADR-002).
- The contrast in failure behaviour is concrete: S07-07 runs the same injected billing failure against both apps.

### Negative

- Known defect 1: a shop of five tiny modules costs more structure than it saves. Predicted about 70 main classes against about 37 for the same HTTP contract; the extra classes are views, ports, subscribers and the bus. The lab shows the shape, not that the shape always pays.
- Known defect 13: the baseline is built to lose. A reader may take its flaws as typical; they are curated. The criterion list above is the guard against a rigged comparison, not a proof of fairness.
- Known defect 14: the Coupling tool counts imports and word matches after stripping comments and strings; a baseline class without an area keyword lands in area `other` and escapes the area metrics.
- Known defects 16 and 19: the two apps agree on every contract assertion but not on the order id that follows a rejected order (the modular app draws the id before the reservation, the baseline after). No contract test asserts it, which is why the contract still passes on both.
- Known defect 8: the shared contract folder is a coupling point between otherwise independent builds.

## Validation

All of it PREDICTED, none run.

| What | Where | Check |
|---|---|---|
| Both apps build and start on their ports | `bash scripts/build.sh all`, `bash scripts/start.sh` | C-04 |
| Shared order contract passes on both apps | `ModularContractTest`, `BaselineContractTest` (0 own tests, inherited from `OrderTownContract`) | C-05 |
| Standard order gives the pinned numbers on both | Scenario S07-01 (50 assertions) | C-06 |
| Rules pass and probes fail as intended | `ModuleBoundaryTest` (27), `ModuleBoundaryViolationProbeTest` (13); scenario S07-05 (10) | C-08 |
| The baseline flaw is real | `BaselineFlawTest`, `BaselineShapeTest`; scenario S07-07 contrast part | C-18 |
| Coupling directions | Scenario S07-12 asserts modular `area_cycles` 0 and baseline at least 1, same for internal refs and bidirectional pairs | C-15 |
| Build-helper adds the contract folder | `mvn -f apps/modular/pom.xml test` finds `ModularContractTest` | C-03 |

| Measurement (BLANK until run) | Modular | Baseline |
|---|---|---|
| `classes`, `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `fan_out_max`, `cross_area_internal_refs` | blank | blank |

## Related known defects

17 section 8 items [1](../17-VERIFICATION.md), [8](../17-VERIFICATION.md), [9](../17-VERIFICATION.md), [13](../17-VERIFICATION.md), [14](../17-VERIFICATION.md), [16](../17-VERIFICATION.md), [19](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14 deployment unit: tightly coupled monolith only as a measured baseline), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (modular monolith), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md), [README.md](README.md).
- Week 06 (the four in-process styles): [../../../week-06/README.md](../../../week-06/README.md).
- Source (modular): [OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java), [InProcessEventBus](../../apps/modular/src/main/java/com/senior/ordertown/platform/bus/InProcessEventBus.java), [pom.xml](../../apps/modular/pom.xml).
- Source (baseline): [OrderService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java), [BillingService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/BillingService.java), [BaselineShapeTest](../../apps/baseline/src/test/java/com/senior/ordertown/baseline/BaselineShapeTest.java), [BaselineFlawTest](../../apps/baseline/src/test/java/com/senior/ordertown/baseline/BaselineFlawTest.java).
- Shared contract and tool: [OrderTownContract](../../contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java), [Coupling.java](../../tools/Coupling.java).
- Scenarios: [S07-01](../../scenarios/S07-01.sh), [S07-05](../../scenarios/S07-05.sh), [S07-07](../../scenarios/S07-07.sh), [S07-12](../../scenarios/S07-12.sh).
