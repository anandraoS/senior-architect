# Week 07 architecture decision records (OrderTown modular monolith)

Status of this folder: GENERATED / NOT EXECUTED. Every record is a design decision whose evidence is still pending: nothing was compiled, started, tested or measured, and no scenario, check or test cited here has been run. Evidence IDs refer to the scenarios S07-01 .. S07-12 ([../09-SCENARIOS.md](../09-SCENARIOS.md)), the checks C-01 .. C-20 ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 4) and the known-limitations list ([../17-VERIFICATION.md](../17-VERIFICATION.md) section 8, cited as "17 section 8 item N"; items 1 to 40, all OPEN). Test counts are declared `@Test` methods read from the files, never executions; [../10-TESTING.md](../10-TESTING.md) recounts them. Numbers in the records are labelled PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. No record claims that the modular design is better, faster or simpler than the tightly coupled baseline before it was measured, and none claims a throughput or latency difference between the two applications: each record states its criterion, a PREDICTED direction, the reasoning and when the prediction would be wrong. Item 1 applies to every record: five small modules cost more structure than they save at this size; the lab shows the shape of a modular monolith, not that it is always better than a simple layered application.

Everything is simulated: OrderTown is an invented shop, product `P1` "Notebook" and `P2` "Desk Lamp", customer `C-100` and every amount are fictional. All ports bind 127.0.0.1 (20701 modular application, 20702 tightly coupled baseline, 20703 fulfilment service). There is no database, no Docker and no secret anywhere in this week; module data ownership is shown by module-private in-memory stores ([ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md)).

Decision date of all sixteen records: 2026-12-08 (generation date).

## 1. Index

| ID | Title | Status | Decision in one line | Main evidence (tests, scenarios, items) |
|---|---|---|---|---|
| [ADR-001](ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md) | A modular monolith against a measured tightly coupled baseline | Accepted; Boot 4.0.0, ArchUnit 1.4.1 and build-helper UNVERIFIED (C-01, C-02, C-03) | Build the same HTTP contract twice, as five enforced modules and as a deliberately tangled layered app, and compare them by stated criteria (coupling keys, enforceability, failure containment, extraction cost), never by speed. | `ModularContractTest`, `BaselineContractTest`, `BaselineShapeTest`, `BaselineFlawTest`; S07-01, S07-07, S07-12; items 1, 8, 13, 14, 16, 19 |
| [ADR-002](ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md) | Module boundaries with ArchUnit instead of Spring Modulith | Accepted; ArchUnit 1.4.1 UNVERIFIED (C-02); Modulith for Boot 4 UNVERIFIED | 21 ArchUnit rule factories (MR1 to MR8) called from plain JUnit, one guard per rule group and seven test-only probes that prove the rules can fail; the Modulith mapping is documentation only. | `ModuleBoundaryTest` 27, `ModuleBoundaryViolationProbeTest` 13; S07-05; C-02, C-08; items 6, 7, 9 |
| [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md) | Module public API and `internal` package convention | Accepted; item 6 OPEN | A module's root package is its public API (interfaces, view and command records, exceptions); `internal` and its subpackages are private; modules use each other's APIs only on two declared edges, the platform uses APIs only. | MR1, MR3, MR5, MR7, MR8; `OrderServicePlainTest`, `PortSelectionPlainTest`; S07-05, S07-09; items 1, 6, 7, 25 |
| [ADR-004](ADR-004-shared-kernel-and-the-published-language-of-events.md) | Shared kernel and the published language of events | Accepted; items 6, 18, 25 OPEN | A framework-free `shared` package holds the four sealed events, the envelope, `EventPublisher`, `EventSubscriber`, `Resettable`, `Fixture`, `ErrorKind` and `DomainException`; only `shared.web` may use Spring and Jackson. | MR3 (shared), MR4 and probe `SharedKernelUsesSpring`; `SharedKernelPlainTest` 5; S07-06; items 6, 18, 25 |
| [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md) | Synchronous module calls versus domain events | Accepted; items 3, 4, 17, 20 OPEN | Exactly two synchronous module calls (ordering to catalog for price, ordering to inventory for the reservation) because the caller needs the answer; everything else (invoice, shipment, stock commit, state progress) is a domain event. | `OrderServicePlainTest` 22, `ModularBehaviourTest` 27, probe `FulfilmentDependsOnBilling`; S07-01, S07-03, S07-07; items 3, 4, 17, 18, 20 |
| [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md) | In-process event bus: FIFO, isolated delivery, redelivery | Accepted; items 3, 17, 18 OPEN | `InProcessEventBus` assigns `EVT-` ids, queues and drains FIFO on the caller's thread under one lock, isolates every delivery, logs at most 1000 envelopes, and offers lab redelivery and a sticky failure switch. | `InProcessEventBusPlainTest` 14, `EventLogPlainTest` 4, `FailureSwitchPlainTest` 4; S07-06, S07-07, S07-08; C-09, C-10; items 3, 4, 17, 18 |
| [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md) | Idempotent consumers and duplicate events | Accepted; items 18, 23, 24 OPEN | Every subscriber keeps a processed-event-id set and checks the state it acts on, so a repeated or replayed event is ignored and counted in `duplicateEventsIgnored`. | `BillingSubscriberPlainTest` 11, `InventorySubscriberPlainTest` 8, `OrderSubscriberPlainTest` 8, `FulfilmentSubscriberPlainTest` 15; S07-06; C-09; items 3, 18, 23, 24 |
| [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md) | Order lifecycle state machine and ignored late events | Accepted; items 4, 16, 18, 19 OPEN | One transition table (`OrderStatus.canMoveTo`), decided and applied atomically in `InMemoryOrderStore.moveTo`; late, duplicate and backwards events are ignored and counted, never applied and never an error. | `OrderStatusPlainTest` 4, `OrderSubscriberPlainTest` 8, `ModularBehaviourTest`; S07-04, S07-08; C-07, C-11; items 4, 16, 18, 19 |
| [ADR-009](ADR-009-inventory-reservation-all-or-nothing-and-the-concurrency-invariant.md) | Inventory reservation: all or nothing, and the concurrency invariant | Accepted; items 1, 2, 4, 16, 17, 19, 20 OPEN | `InMemoryInventory.reserve` checks every line and then applies all of them under one lock, or applies nothing; reservations are stored per order id, so reserve, commit and release are idempotent. | `InMemoryInventoryPlainTest`; contract `allOrNothingWhenAnyLineFails`; S07-03; C-07; items 1, 2, 4, 16, 17, 19, 20 |
| [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md) | Fulfilment extraction behind `FulfilmentPort` | Accepted; items 3, 8, 10, 11, 12, 17, 24 OPEN | The fulfilment module hides behind the public interface `FulfilmentPort`; `ordertown.fulfilment.mode=remote` swaps the in-process adapter for `HttpFulfilmentPort` against the separate `fulfilment-service` with no change to the subscriber or the events. | `PortSelectionPlainTest`, `LocalFulfilmentPortPlainTest`, `HttpFulfilmentPortAdapterTest`, `ShipmentContract`; S07-09; C-12; items 3, 8, 10, 11, 12, 17, 24 |
| [ADR-011](ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md) | Tolerant reader and backward-compatible contract evolution | Accepted; items 8, 10, 11, 12, 22 OPEN | The monolith's remote client ignores unknown JSON fields and checks the fields it needs, so the service can add `estimatedDeliveryDays` (mode `EVOLVED`) without breaking an older client. | `HttpFulfilmentPortAdapterTest`, `LabModesTest`, `ModularRemoteModeTest`; S07-11; C-14; items 8, 10, 11, 12, 22 |
| [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md) | Remote call timeouts, failure and recovery by redelivery | Accepted; items 3, 4, 10, 17, 21, 22, 23, 24 OPEN | The remote call has a 500 ms connect timeout and a 2000 ms request timeout, no retry; any failure becomes `FulfilmentUnavailableException`, the delivery is recorded `FAILED` and recovery is a redelivery. | `HttpFulfilmentPortAdapterTest`, `ModularRemoteModeTest`, `LabModesTest`; S07-10; C-13; items 3, 4, 10, 17, 21, 22, 23, 24 |
| [ADR-013](ADR-013-lab-guard-host-header-and-custom-header.md) | Lab guard: flag, Host check and custom header | Accepted; items 5, 26 OPEN | `/lab/**` answers 404 unless the lab flag is on, then requires a loopback `Host` (403 `forbidden_host`) and, for a POST, the header `X-OrderTown-Lab: 1` (400 `lab_header_required`); there is no CORS configuration. | `LabGuardPlainTest`, `ModularLabOffTest`, `LabOffTest`; S07-02, S07-12; C-16; items 5, 26 |
| [ADR-014](ADR-014-coupling-tool-metrics-and-their-limits.md) | Coupling tool metrics and their limits | Accepted; items 1, 6, 13, 14 OPEN | A single-file JDK program counts area edges, bidirectional pairs, cycles, fan-out and internal references from imports and word matches (main sources only for the reference metrics), with no verdict. | `tools/Coupling.java`; S07-12; C-15; items 1, 6, 13, 14 |
| [ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md) | No database in Week 07, and the data-ownership next step | Accepted; items 1, 2, 3, 4, 17, 20 OPEN | Every module owns a private in-memory store; schema-per-module, transactions and an outbox are the documented next step, not built. | `Resettable` stores, `ConsistencyReportPlainTest`; S07-01, S07-03; items 1, 2, 3, 4, 17, 20 |
| [ADR-016](ADR-016-when-to-stay-modular-and-when-to-extract.md) | When to stay modular and when to extract | Accepted; items 1, 11, 17 OPEN | Stay a modular monolith until independent deployment, scaling or ownership is a proven need; extract one module at a time behind its port, and decide by stated criteria, never by a throughput claim. | Whole week as evidence, [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md); S07-09 to S07-12; items 1, 11, 17 |

The "Main evidence" and item cells of ADR-009 to ADR-016 summarise the design contract; each record's own Validation section and its list of related known defects are authoritative. Status vocabulary: ACCEPTED (decided for Week 07), PROPOSED, SUPERSEDED BY ADR-nnn, DEPRECATED. All sixteen records are ACCEPTED at generation time, with the evidence status "generated / not executed".

## 2. How to read these records

1. Start with ADR-001: why there are two applications and by which criteria they are compared.
2. Read the structure records ADR-002 to ADR-004 together: how a boundary is enforced (rules and probes), what a module offers (root package) and what everybody shares (the kernel).
3. Read ADR-005 to ADR-008 as the behaviour chain: which calls are synchronous (005), how events travel (006), how consumers survive repeats (007), and how an order survives late events (008).
4. Read ADR-009 for the one invariant that needs a lock (stock), then ADR-010 to ADR-012 for the extraction of fulfilment: the port, the tolerant reader and the failure and recovery story.
5. Read ADR-013 to ADR-015 as the supporting decisions: the lab guard, the measuring tool and its limits, and the absence of a database.
6. Read ADR-016 last: when to stay modular and when to extract.
7. Every record has the same sections in the same order (section 3). The Status section says what is decided and what is only generated; Validation names tests, scenarios and check IDs and says PREDICTED wherever nothing ran.

Records by concept, for readers who start from a name:

| Concept | Records |
|---|---|
| Modular monolith, module map, tightly coupled baseline | ADR-001, ADR-003, ADR-016 |
| Fitness functions, ArchUnit rules and probes | ADR-002, ADR-003, ADR-004 |
| Shared kernel, published language, domain events | ADR-004, ADR-005, ADR-006 |
| Event bus, FIFO, isolation, redelivery | ADR-006, ADR-007, ADR-012 |
| Idempotent consumers, duplicates, late events | ADR-007, ADR-008 |
| State machine and cancellation | ADR-008, ADR-005 |
| Concurrency and the stock invariant | ADR-009, ADR-006 |
| Extraction, tolerant reader, timeouts, recovery | ADR-010, ADR-011, ADR-012 |
| Security posture of the lab | ADR-013 |
| Metrics for coupling | ADR-014, ADR-001 |
| Data ownership without a database | ADR-015, ADR-004 |
| How to choose | ADR-016, ADR-001, ADR-005 |

## 3. Template used by every record

1. Title.
2. Status: decision status, evidence status (GENERATED / NOT EXECUTED), date, related records.
3. Context: business context, functional and non-functional requirements, constraints.
4. Decision, with the real class names that implement it.
5. Alternatives considered: a table with at least two viable options, honest trade-offs, the selection criteria and the condition under which a rejected option would be right.
6. Consequences: positive and negative.
7. Validation: tests, scenarios and check IDs that exercise the decision (class and method names), what is PREDICTED or UNVERIFIED, blank measurement tables where a measurement is pending.
8. Related known defects: "17 section 8 item N".
9. Links: foundation files, sibling documents, real source files.

## 4. Decision map

An arrow means "constrains or is relied on by". Dashed arrows mean "is exercised by". All nodes describe a simulated, local laboratory.

```mermaid
flowchart LR
    A1["ADR-001 Modular monolith vs measured baseline"] --> A2["ADR-002 ArchUnit rules and probes"]
    A1 --> A14["ADR-014 Coupling tool"]
    A2 --> A3["ADR-003 Public API and internal packages"]
    A3 --> A4["ADR-004 Shared kernel and events"]
    A4 --> A5["ADR-005 Sync calls vs events"]
    A5 --> A6["ADR-006 In-process event bus"]
    A6 --> A7["ADR-007 Idempotent consumers"]
    A7 --> A8["ADR-008 Order state machine"]
    A5 --> A9["ADR-009 Inventory all or nothing"]
    A3 --> A10["ADR-010 Fulfilment extraction"]
    A10 --> A11["ADR-011 Tolerant reader"]
    A10 --> A12["ADR-012 Timeouts and recovery"]
    A6 --> A12
    A13["ADR-013 Lab guard"] --> A6
    A15["ADR-015 No database"] --> A9
    A1 --> A16["ADR-016 Stay modular or extract"]
    A10 --> A16
    A14 --> A16
    A2 -.-> T2["ModuleBoundaryViolationProbeTest, S07-05"]
    A6 -.-> T6["InProcessEventBusPlainTest, S07-07"]
    A7 -.-> T7["BillingSubscriberPlainTest, S07-06"]
    A8 -.-> T8["OrderStatusPlainTest, S07-08"]
    A10 -.-> T10["HttpFulfilmentPortAdapterTest, S07-09"]
    A14 -.-> T14["tools/Coupling.java, S07-12"]
```

## 5. How the records map to the scenarios and the other documents

| Scenario | What it proves | Records |
|---|---|---|
| S07-01 | The standard order on modular and baseline: same result, stock on hand 3 | ADR-001, ADR-005 |
| S07-02 | Validation and error parity, error body, lab guard | ADR-013, ADR-001 |
| S07-03 | Inventory invariant, all or nothing, 10 parallel orders for one unit | ADR-009, ADR-015 |
| S07-04 | Order lifecycle: cancel rules | ADR-008 |
| S07-05 | Rules pass, every probe is caught | ADR-002, ADR-003 |
| S07-06 | A duplicate event does not duplicate the invoice | ADR-007, ADR-006, ADR-004 |
| S07-07 | Listener failure, eventual consistency, baseline contrast | ADR-005, ADR-006, ADR-001 |
| S07-08 | Late events after a cancel; the redelivery-order hazard | ADR-008, ADR-006, ADR-007 |
| S07-09 | Remote fulfilment gives the same result as in-process | ADR-010 |
| S07-10 | Remote failure, bounded timeout, recovery | ADR-012, ADR-010 |
| S07-11 | Contract evolution with a tolerant reader | ADR-011 |
| S07-12 | Coupling tool and startup safety | ADR-014, ADR-013, ADR-001 |

Foundation references: [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-06 messaging approach, D-14 deployment unit, D-15 state model, D-16 distributed workflow), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/LOCAL_ENVIRONMENT.md](../../../00-foundation/LOCAL_ENVIRONMENT.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md).

Related Week 07 documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md), [../11-PERFORMANCE.md](../11-PERFORMANCE.md), [../12-SECURITY.md](../12-SECURITY.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md), [../../README.md](../../README.md). Week 06 holds the four in-process architecture styles and ArchUnit as a fitness function ([../../../week-06/README.md](../../../week-06/README.md)); Week 08 builds on the event vocabulary and Week 09 on real multi-service ownership, owned schemas and degraded responses. Both are later labs, not prerequisites of these records.

## 6. How to add or change an ADR

1. Take the next free number (ADR-017, ...) and a file name `ADR-NNN-short-kebab-title.md` in this folder; one decision per record.
2. Copy the section list of section 3 and keep the order. Write the status line as `GENERATED / NOT EXECUTED` until a check has run.
3. List at least two viable options with honest trade-offs, including the option you reject and the condition under which it would be right; state the selection criteria in order.
4. Cite evidence by class and method name and by scenario and check ID. If nothing exercises the decision yet, name the pending check instead of implying coverage. Never write that something passed, ran or was measured unless a result is recorded in [../17-VERIFICATION.md](../17-VERIFICATION.md).
5. Label every number PREDICTED, ILLUSTRATIVE, ESTIMATE, ASSUMPTION or UNVERIFIED. Mark anything that depends on macOS, Maven resolution, ArchUnit 1.4.1, `build-helper-maven-plugin` or Spring Boot 4 / Spring 7 / Tomcat 11 / Jackson 3 behaviour as "verify on the Mac".
6. Keep every link valid: foundation files as `../../../00-foundation/X.md`, sibling documents as `../NN-NAME.md`, source files by a relative path that exists. Do not hard-code section numbers of other documents except "17 section 8 item N" and the check IDs.
7. Add a row to the index in section 1 and a node and arrows to the decision map in section 4.
8. Do not edit an accepted record to change its decision: add a new record that supersedes it and update the Status line of the old one (`SUPERSEDED BY ADR-nnn`). If a measurement contradicts a record's reasoning, state the contradiction in [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md).
9. Security decisions: when the safest option and the convenient option differ, name both, label the safest, explain the trade-off and state which one the code implements (see ADR-013). No secret, token or credential appears in an example; Week 07 has none.
