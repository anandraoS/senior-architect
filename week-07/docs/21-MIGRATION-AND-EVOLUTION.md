# 21 - Migration and evolution (Week 07, OrderTown modular shop)

Status: GENERATED / NOT EXECUTED. This document describes how a tangled codebase becomes a modular monolith, how one module is then extracted into a service behind an explicit interface (a strangler-style migration), how a contract evolves without breaking readers, and what the next weeks add. It was written from the code, the scripts, the scenarios and the tests; no step was performed and nothing was run. Every effort, time and count is ILLUSTRATIVE, an ASSUMPTION, an ESTIMATE or PREDICTED (derived from the code by reading); Coupling numbers are hand estimates and UNVERIFIED until `tools/Coupling.java` has run. Commands that depend on macOS, Maven resolution, ArchUnit 1.4.1, Spring Boot 4.0.0 / Spring 7 / Tomcat 11 / Jackson 3 behaviour are "verify on the Mac". Known defects are cited as "17 section 8 item N". The working directory for commands is `week-07`. The shop, the people and the teams are fictional; no secret exists in Week 07.

Related: [03-ARCHITECTURE.md](03-ARCHITECTURE.md), [08-RUNBOOK.md](08-RUNBOOK.md), [09-SCENARIOS.md](09-SCENARIOS.md), [10-TESTING.md](10-TESTING.md), [14-CLOUD-MAPPING.md](14-CLOUD-MAPPING.md), [15-LEADERSHIP.md](15-LEADERSHIP.md), [17-VERIFICATION.md](17-VERIFICATION.md), [18-TECHNOLOGY-COMPARISONS.md](18-TECHNOLOGY-COMPARISONS.md), [19-CAPACITY-PLANNING.md](19-CAPACITY-PLANNING.md), [20-INCIDENTS-AND-RCA.md](20-INCIDENTS-AND-RCA.md), [22-DECISION-DEFENSE.md](22-DECISION-DEFENSE.md), [adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md](adr/ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [adr/ADR-003-module-public-api-and-internal-package-convention.md](adr/ADR-003-module-public-api-and-internal-package-convention.md), [adr/ADR-004-shared-kernel-and-the-published-language-of-events.md](adr/ADR-004-shared-kernel-and-the-published-language-of-events.md), [adr/ADR-005-synchronous-module-calls-versus-domain-events.md](adr/ADR-005-synchronous-module-calls-versus-domain-events.md), [adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md](adr/ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md](adr/ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md](adr/ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [adr/ADR-014-coupling-tool-metrics-and-their-limits.md](adr/ADR-014-coupling-tool-metrics-and-their-limits.md), [adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md](adr/ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md), [adr/ADR-016-when-to-stay-modular-and-when-to-extract.md](adr/ADR-016-when-to-stay-modular-and-when-to-extract.md), [../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14, D-16, D-24), [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md).

## 1. Triggers: when to change the architecture

Never migrate because a structure is fashionable. Migrate when a measurable trigger fires; the table lists the triggers this week's material can state, the evidence to collect, and the response. All thresholds are ASSUMPTIONS to be replaced by your own.

| Trigger | Evidence to collect | Response | ADR |
|---|---|---|---|
| Changes keep rippling across areas; a small change touches many files in several areas | pull requests that touch more than one area per month; Coupling keys `area_edges`, `bidirectional_area_pairs`, `area_cycles`, `cross_area_internal_refs` rising | go modular: part A of this document | ADR-001, ADR-003 |
| A failure in a downstream step breaks the customer's order | count of `500 order_failed`-like failures; orders left half applied | introduce events with isolated delivery and redelivery (A5 and A6) | ADR-005, ADR-006 |
| Two teams collide in the same code | pull requests in flight per file or area; merge conflicts per week | module ownership and rules (A1, A7) | ADR-002 |
| A module needs its own release cadence, scaling or failure isolation, measured | the criteria table of [15-LEADERSHIP.md](15-LEADERSHIP.md) section "When to extract a module" | extract that module: part B | ADR-010, ADR-016 |
| A subscriber must live outside the process or be added by another team | requests for subscribers that the monolith team cannot deploy | move the bus to a broker and add an outbox (part D) | ADR-006, ADR-015 |
| State must survive a restart, or two replicas must agree | any production requirement | a database, a schema per module (part C) | ADR-015 |
| The serialisation of every order behind the bus lock shows in latency | request latency percentile near the sum of the handler times; thread pool saturation (19 section "The bus lock and the remote call") | parallel consumers, a broker, per-product locking | ADR-006, ADR-009 |
| Event consumers multiply and a field change breaks someone | the number of consumers per event | a registry or consumer-driven contracts (18 CMP-05) | ADR-011 |
| NOT a trigger | "everyone else has microservices"; a wish to try a technology; a belief that it will be faster (not measured) | stay modular, keep the seam ready | ADR-016 |

## 2. The overall path

```mermaid
flowchart LR
  B["Baseline: layered, tangled, cycles (apps/baseline)"] -->|"Part A: refactor in place, behind the shared contract"| M["Modular monolith: five modules, events, rules (apps/modular)"]
  M -->|"Part B: strangler extraction behind FulfilmentPort"| X["Modular monolith + fulfilment-service (remote mode)"]
  M -->|"Part C: schema per module (NOT BUILT, ADR-015)"| D["Durable module data"]
  D -->|"Part D: outbox and broker (NOT BUILT, Week 10)"| E["Durable asynchronous events"]
  X --> N["Weeks 08 and 09: event-sourced ledger, multi-service marketplace"]
  E --> N
```

The lab builds A and B (the baseline and the modular app are both in the repository, so the migration is shown as two end states and the steps between them are described, not performed) and documents C and D.

## 3. Part A: from the tangled baseline to the modular monolith

### 3.1 The current state (what the baseline is, from the code)

Packages by technical layer: `controller`, `service`, `repository`, `model`, `config`. The class names carry the area words that the Coupling tool uses (`Catalog` or `Product`, `Inventory` or `Stock`, `Invoice` or `Billing`, `Shipment` or `Fulfil`, `Order`). The pinned flaws, each marked "BASELINE FLAW" in the class headers:

1. `OrderService.place` uses the `ProductRepository`, `InventoryRepository`, `InvoiceRepository` and `ShipmentRepository` directly (reach-through into four other areas).
2. One synchronous chain: after the order is stored `CONFIRMED`, `BillingService.issueInvoice` and `ShipmentService.ship` run in the request; no events, no compensation. An injected failure gives 500 `order_failed` with the order left half applied.
3. Cycles: `BillingService` calls back `OrderService.markInvoiced`, `ShipmentService` calls back into the order classes, `InventoryService` reads the `OrderRepository`.
4. Shared mutable model classes (`OrderRecord`, `InventoryRecord`, `InvoiceRecord`, `ShipmentRecord`) used by every area.

PREDICTED Coupling (hand estimates, UNVERIFIED): about 37 files, `area_edges` about 8, `bidirectional_area_pairs` about 3, `area_cycles` 1, `fan_out_max` about 7, `cross_area_internal_refs` about 13.

### 3.2 The target (what the modular app is)

Five modules with a public root package and a private `internal` package; the allowed edges `ordering` to `catalog`, `inventory`, `shared`, everything else to `shared` only, `platform` to every module API; a framework-free shared kernel with the sealed events; subscribers that are idempotent consumers; a bus with FIFO order, isolated delivery and lab redelivery. PREDICTED Coupling: about 70 files, `area_edges` 2, `bidirectional_area_pairs` 0, `area_cycles` 0, `fan_out_max` about 3, `cross_area_internal_refs` 0.

### 3.3 The steps at a glance

| Step | Goal | Files move or change | Safety net | Progress meter (Coupling key) | Rollback |
|---|---|---|---|---|---|
| A0 | the safety net | nothing in the code | `OrderTownContract` through `BaselineContractTest`; scenarios S07-01..S07-04 on the baseline; record `compare.sh` output | all baseline numbers recorded | n/a |
| A1 | name the areas | move classes into area packages (`catalog`, `ordering`, `inventory`, `billing`, `fulfilment`); no behaviour change | contract tests | `package` style now sees areas; `area_edges` unchanged | revert the move |
| A2 | public API per area | add the `*Api` interfaces and view records in the area root; implement them in `internal`; move controllers to `internal.web` | contract tests | `cross_area_internal_refs` starts to fall as callers switch to APIs | keep both paths until callers are moved |
| A3 | stop reaching through repositories | `OrderService` uses `CatalogApi` and `InventoryApi` instead of the repositories; make `reserve` all or nothing and idempotent per order id | S07-03 (all or nothing, race for the last unit), contract tests | `cross_area_internal_refs` toward 0; `fan_out_max` falls | revert the call sites |
| A4 | break the cycles with events | add the shared kernel (events, envelope, ports); billing and fulfilment stop being called by the order chain and subscribe instead; the call-backs `markInvoiced`, the order-repository use in `ShipmentService` and in `InventoryService` disappear | contract tests, S07-01 (standard order ends `SHIPPED`, invoice 59000, shipment `SHP-000001`) | `bidirectional_area_pairs` and `area_cycles` to 0 | feature flag the new chain (see 3.5) |
| A5 | idempotent consumers and the state machine | processed-event sets, an `OrderStatus.canMoveTo` table, late events ignored and counted | S07-06 (duplicates), S07-08 Part A (late events) | none (behavioural) | keep the old chain until green |
| A6 | isolated delivery and redelivery | the bus wraps each delivery, records `FAILED`, offers `redeliver` and `redeliver-failed`; consistency report | S07-07 | none (behavioural) | n/a |
| A7 | enforce the structure | add rules MR1..MR8 as a report first, then as a gate, each with a violation probe and a guard for its selection | `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest`, S07-05 | all five keys at their targets | demote a rule to a report (needs an ADR) |
| A8 | end the migration | delete the old call chain and the flaw-pinning tests; keep one baseline only as a teaching artefact if wanted | all of the above | targets reached and kept by the build | n/a |

### 3.4 What each step must NOT do

| Step | Rule |
|---|---|
| A1 | no behaviour change in the same commit as a move; a move that also edits logic cannot be reviewed |
| A2 | an API type carries no framework annotation and no internal type (MR5 will check it) |
| A3 | do not let the new API expose repository semantics; expose what the caller needs ("reserve these lines or fail") |
| A4 | an event is a fact in the past tense with only the data subscribers need; do not publish commands; introduce the sealed `DomainEvent` (a `switch` without a default branch then shows every handler; the real subscribers choose a default that ignores unknown types, which is safe but silent) |
| A5 | a subscriber ignores types it does not handle, and an event that does not apply is IGNORED and COUNTED, never thrown |
| A6 | a subscriber's failure must never reach the HTTP client; the delivery record carries a class name only (a gap: log the message too, 20 section 6) |
| A7 | add a rule only together with its violation probe; never loosen a rule to go green |

### 3.5 The behaviours that change (the migration is NOT behaviour-preserving, say so to the product owner)

The shared HTTP contract is identical in both apps and is the net for A1..A4. These behaviours are not covered by it and DO change when the chain becomes events:

| Behaviour | Baseline | Modular | Decision needed |
|---|---|---|---|
| a failure in billing or fulfilment | 500 `order_failed`, order stays `CONFIRMED` or `INVOICED`, no redelivery | 201 with the reached status, `FAILED` delivery recorded, recoverable | product accepts that a customer may see `CONFIRMED` for a while (INC-01) |
| order id after a rejected order | no id burnt (the id is drawn after the reservation) | an `insufficient_stock` rejection burns an id | consumers must not assume gapless ids (INC-09) |
| the answer shows the status | the chain ends before the answer | the bus delivers synchronously, so the answer normally shows `SHIPPED`; a broker would change that (14 section "The consequence the lab hides") | decide before moving to a broker |
| lab endpoints | `/lab/redeliver*`, `/lab/events` answer 404 | present | none |

Because the migration changes failure behaviour, A4 is the step to protect with a switch if the organisation needs one: run the old chain and the event chain side by side behind a configuration flag, one replica at a time. The lab has no such flag for the chain (the two apps are separate builds) and does not claim the technique is simple: a half-migrated chain that both calls and publishes would double invoice (two writers); a flag must select exactly one.

### 3.6 Step A0 in commands (verify on the Mac)

```bash
# working directory: week-07
bash scripts/build.sh all
bash scripts/run-scenario.sh S07-01       # standard order on both apps; the scenario starts and stops both apps itself (ports 20701 and 20702 must be free)
bash scripts/compare.sh --format flat > ".run/coupling-before.txt"     # record the numbers (the .run folder is git-ignored); create .run first if it does not exist
```

### 3.7 The Coupling picture before and after (hand estimates read from the code, UNVERIFIED until `scripts/compare.sh` runs; blank columns for the measurement)

| Key | Baseline PREDICTED | Baseline measured | Modular PREDICTED | Modular measured |
|---|---|---|---|---|
| classes / main_files | about 37 | | about 70 | |
| area_edges | about 8 | | 2 | |
| bidirectional_area_pairs | about 3 | | 0 | |
| area_cycles | 1 | | 0 | |
| fan_out_max | about 7 | | about 3 | |
| cross_area_internal_refs | about 13 | | 0 | |

The modular app has MORE code than the baseline (about 5,100 main lines against about 2,900, COUNTED BY READING, includes comments and blank lines): the migration trades lines for countable, rule-checked dependencies, and at this size that is a cost (17 section 8 item 1).

## 4. Part B: extracting `fulfilment` into a service (strangler-style, behind `FulfilmentPort`)

The extraction exercise is the point of the second half of the week: the module `fulfilment` already hides behind `FulfilmentPort`, so switching `ordertown.fulfilment.mode=remote` replaces `LocalFulfilmentPort` by `HttpFulfilmentPort` without any change to `FulfilmentSubscriber`, the events or any other module (`PortSelection` is the only class that chooses an adapter; the extraction changes that class and nothing else). What changes operationally is the documented overhead: latency, failure modes, timeouts, redelivery, contract evolution, one more process to run and monitor.

### 4.1 The steps at a glance

| Step | Goal | What is done (lab artefact) | Evidence (blank until run) | Rollback |
|---|---|---|---|---|
| B0 | confirm the seam | one outbound port method (`FulfilmentPort.ship`); only `FulfilmentSubscriber` calls it; no other module calls `fulfilment` (MR3 for `ordering`, `billing`, `inventory`, `catalog` forbids it); idempotent per `orderId`; data private (`InMemoryShipmentStore`, `LocalShipmentLedger`) | `ModuleBoundaryTest` green | n/a |
| B1 | write the provider contract first | `ShipmentContract` (20 tests) from the HTTP shape of the brief: 201, replay 200 with `Idempotent-Replay: true`, 409 `shipment_conflict`, 422 `invalid_lines`, 400 `invalid_request`, 415, 404 `shipment_not_found` | `ServiceContractTest` | delete the service |
| B2 | build the service with its OWN copy of the rules | `apps/fulfilment-service` (`ShipmentRules`, `InMemoryShipmentStore`, strict body reader, lab modes `NORMAL`, `FAIL`, `SLOW`, `EVOLVED`); no code is shared with the monolith (17 section 8 item 11) | `bash scripts/test.sh fulfilment` | stop the process |
| B3 | build the adapter | `HttpFulfilmentPort`: connect timeout 500 ms, request timeout 2000 ms, no retry, tolerant reader (five required string fields, unknown fields ignored), 64 KiB cap, every failure becomes `FulfilmentUnavailableException` | `HttpFulfilmentPortAdapterTest` (20 tests, fake JDK `HttpServer`) | do not select it |
| B4 | wire by configuration | `PortSelection` chooses by `ordertown.fulfilment.mode`; `StartupChecks` refuses a bad mode, a non-loopback URL and timeouts outside 100..10000 ms | `PortSelectionPlainTest`, S07-12 | set the mode back to `in-process` and restart |
| B5 | prove parity | the same order, invoice and shipment in both modes, field by field; the shipment exists in BOTH processes with the same id | S07-09 (30 assertions) | switch back |
| B6 | drill the new failure modes and the evolution | FAIL and SLOW leave the order `INVOICED` within a bound; redelivery ships it once; `EVOLVED` adds `estimatedDeliveryDays` and the monolith keeps working | S07-10 (37), S07-11 (17) | switch back |
| B7 | roll out | production-shaped (ILLUSTRATIVE, NOT BUILT): one replica in remote mode first, then more | metrics in 4.4 | revert the replica's configuration |
| B8 | retire the in-process adapter | at the exit date delete `LocalFulfilmentPort` and `LocalShipmentLedger`, or keep them as a test double | S07-09 re-run against the remaining adapter | restore from version control |

### 4.2 Why a strangler and why no shadow mode

A strangler migration keeps the old path alive while the new one takes over, with a way to go back at each step. Here the old path (in-process) and the new (remote) are two adapters behind one port, selected by one property; the rollback is a configuration change and a restart. A shadow mode (call both and compare answers) is NOT used for shipment: a shipment is a side effect (a parcel), and a shadow call would create it twice. The service is idempotent per `orderId`, which makes a double call a replay rather than a second parcel, but the shadow still would not prove the monolith's own state; the parity check of S07-09 compares both processes' views after the fact instead. Where a shadow is safe (a read), comparing the two answers is cheap and valuable.

### 4.3 What the extraction does to the data

Honest scope of the lab. In remote mode `FulfilmentSubscriber` still records its local `ShipmentView` from the receipt (`shipments.record(receipt)`), so the monolith keeps its own record and the service keeps its own: that is why S07-09 can assert "the same id in both". Everything is in memory in both processes, so nothing is migrated and a restart of either loses its copy (17 section 8 item 2). A real extraction moves a module's TABLES: the expand-contract sequence is (1) give the module its own schema while it is still in the monolith (Part C), (2) create the service's database and copy the module's rows, (3) dual-write or stop the writes for a short window and switch, (4) verify counts and checksums, (5) drop the old tables after a retention period. None of that is built.

Hazards that the lab shows only in outline (PREDICTED):

| Hazard | Why | Mitigation |
|---|---|---|
| shipment id collision after a rollback | both `LocalShipmentLedger` and the service issue `SHP-` plus six digits from 1 per process; with durable stores a rollback would make the in-process sequence restart or continue on its own and collide with ids already issued by the service | one id issuer per environment; or prefixes or ranges per issuer |
| behaviour difference between the adapters | the in-process port is idempotent by `orderId` alone; the service answers 409 `shipment_conflict` for the same `orderId` with different lines (17 section 8 item 24); the subscriber always sends the lines it remembered so the case cannot occur today | extend the contract comparison to that input before relying on parity |
| lost requests that completed | a client timeout does not cancel the work on the service; the shipment may exist while the monolith recorded a failure | idempotent replay (200, `Idempotent-Replay: true`) on the redelivery; reconcile by listing both sides |
| a slow service stalls other orders | the remote call is inside the bus-wide lock (19 section "The bus lock and the remote call") | breaker, bulkhead, asynchronous delivery |

### 4.4 What to watch during a rollout (ILLUSTRATIVE; thresholds are ASSUMPTIONS and are blank until chosen)

| Signal | Source in the lab | Production counterpart | Go / no-go threshold (to be set) |
|---|---|---|---|
| failed fulfilment deliveries | `GET /lab/events` | dead-letter depth, failed-delivery rate | |
| oldest order that is `INVOICED` | `GET /lab/consistency` `stuckOrders` (a count, not an age) | an age metric | |
| order latency percentile | none in the lab | request metrics | |
| agreement of the two sides | `GET /api/v1/shipments` on both | a reconciliation job | |
| timeouts hit | not exposed | client metrics | |

## 5. Contract evolution without breaking readers (expand, then contract)

The monolith's remote client is a tolerant reader: it requires `shipmentId`, `orderId`, `carrier`, `trackingCode` and `status` as non-blank strings and ignores everything else (ADR-011). The service's `EVOLVED` mode appends `"estimatedDeliveryDays":2` after `status` to every shipment object: S07-11 shows the monolith keeps working, the contract suite's required fields still hold, the unknown field is visible on the service response and absent from the monolith's own shipment view.

| Change | Safe? | Sequence |
|---|---|---|
| add an optional field | yes for tolerant readers | provider adds it; no consumer change; later a consumer may start using it |
| rename a field | not in one release | release 1 (expand): the provider emits BOTH names; release 2: every consumer reads the new name; release 3 (contract): the provider stops emitting the old name, after you have proved nobody reads it |
| change a type | not in one release | add a new field with the new type, migrate, remove the old |
| remove a required field | breaks every consumer that requires it | expand-contract as above; INC-10 is the story of skipping it |
| add a new event type to `DomainEvent` | safe by default: every subscriber's `default` branch ignores it | add the record to the `permits` list; each interested module adds a `case` |
| add a field to an existing event record | source-incompatible inside the monolith (every constructor call changes: 1 main site and 7 test files for `OrderConfirmed`, COUNTED); backward compatible across a process boundary only with a tolerant reader | decide which world the event lives in; version events when they cross processes (Week 08) |

Checklist for any provider change: the contract suite is a required check on the provider; the tolerant reader's required fields are listed in one place (`HttpFulfilmentPort.parse`); the rollback of the provider is rehearsed.

## 6. Compatibility rules during the migration

1. The HTTP contract of `/api/v1` does not change during A1..A4 and B1..B8: the same statuses, error codes, field order and order of checks (S07-02 compares modular and baseline).
2. The lab surface stays default-off and guarded at every step (INC-07).
3. `FulfilmentPort` keeps one method and its meaning (idempotent per `orderId`, throws `FulfilmentUnavailableException` when the shipment cannot be created) in both adapters.
4. The event vocabulary changes only through the change protocol of [15-LEADERSHIP.md](15-LEADERSHIP.md) section "Governing the published language".
5. A rule of the architecture tests is never loosened during a migration step; if a step needs a temporary exception, it is written as a documented, expiring exception with an owner.
6. Behaviour not covered by the shared contract (3.5) is decided explicitly, not inherited by accident.

## 7. Part C: data ownership, a schema per module (NOT BUILT, the next step of ADR-015)

Week 07 has no database: ownership is shown by module-private in-memory stores and by the rule that nobody outside a module reads its `internal` package. The steps from there (ILLUSTRATIVE, to be validated in a later week that has a database):

| Step | What | Validation |
|---|---|---|
| C1 | one database instance, one schema per module, one database role per module that can touch only its own schema | a test that a module's role cannot read another schema |
| C2 | replace each `InMemory*` store by a repository in `internal`, using only the module's schema; no foreign key crosses a schema | the module's plain tests with a real database in a container |
| C3 | a migration tool per module; the lab `Resettable` becomes test fixtures | migrations run from an empty database |
| C4 | decide the transaction: in ONE database a local transaction can still span two schemas, which would let `ordering` and `inventory` commit together; the discipline is to avoid it, because it prevents later extraction; the alternative is a compensation or a saga | the inventory invariant test under concurrent reservations (S07-03 shape) |
| C5 | a new architecture rule: only classes in `*.internal` may use the data access API | probe class and rule, as MR1..MR8 |
| C6 | `GET /lab/consistency` becomes a reconciliation that reads module APIs (it already does) | the same invariants |

Extraction after C is mechanical for a module that owns a schema: move the schema to its own database (section 4.3).

## 8. Part D: an outbox and a broker (NOT BUILT, Week 10)

| Step | What | Why |
|---|---|---|
| D1 | an outbox table in the order's schema, written in the same transaction as the order | removes the lost-event window between the state change and the publish (17 section 8 item 3) |
| D2 | a relay that publishes outbox rows to the broker and marks them sent | at-least-once publishing: duplicates are expected |
| D3 | every consumer writes its effect and its "processed" row in one transaction, and, if it publishes a follow-up, in the same transaction through its own outbox | removes the hazard of 17 section 8 item 23 |
| D4 | replace `InProcessEventBus` by a broker adapter behind the same `EventPublisher` and `EventSubscriber` ports of the shared kernel | modules do not change: this is the reason the ports live in `shared` (ADR-004) |
| D5 | change the response contract: the order answers `CONFIRMED`, later status is read or pushed | 14 section "The consequence the lab hides" |
| D6 | use `orderId` as the ordering key | narrows known defect 18 (17 section 8 item 18); consumers still need a version or state check |

## 9. What the next weeks add (names only)

- Week 08 builds on the event vocabulary of Week 07: CoinLedger, an event-sourced loyalty wallet with projections, snapshots, duplicate and out-of-order events and event schema evolution.
- Week 09 builds real multi-service ownership: MarketSquare, a multi-service online marketplace with a database per service, an API gateway, partial failure and independent deployment.
- Week 06 is the earlier prerequisite: the four architecture styles inside one application and ArchUnit as a fitness function; the Week 07 rules reuse that approach for module boundaries.

See [../../00-foundation/ROADMAP.md](../../00-foundation/ROADMAP.md) for the full curriculum order.

## 10. Phased rollout of an extraction (ILLUSTRATIVE, ASSUMPTION; not built)

| Phase | Scope | Gate to move on |
|---|---|---|
| 0 | the seam is confirmed (B0), the provider contract exists (B1) | `ModuleBoundaryTest` and `ShipmentContract` green |
| 1 | the service runs in a test environment; the monolith in remote mode in the same environment | S07-09 equivalent green; S07-10 equivalent drilled |
| 2 | one monolith replica in remote mode in production, the others in-process | failed deliveries and stuck-order age within thresholds for an agreed period (blank, to be set) |
| 3 | all replicas remote | the same gate; rollback rehearsed |
| 4 | retire the in-process adapter at the exit date | no rollback needed in the last period |

## 11. Rollback matrix

| Situation | Action | Cost |
|---|---|---|
| remote mode misbehaves right after the switch | set `ordertown.fulfilment.mode=in-process`, restart; in the lab all state is lost, in a durable system orders that were `INVOICED` need a `redeliver` after the restart | one restart; shipments created by the service remain there |
| the service contract was broken | roll back the service, `redeliver-failed` (INC-10) | none on the monolith side |
| a refactoring step (part A) breaks the contract | revert that step; each step is one reviewable change | one revert |
| an architecture rule blocks a legitimate change | change the module map by ADR together with the rule; do not loosen the rule alone | an ADR |

## 12. Risks of the migration

| Risk | L | I | Mitigation |
|---|---|---|---|
| a move that also edits behaviour cannot be reviewed | 3 | 4 | separate moves from edits (3.4) |
| the event chain double-writes while the old chain still exists | 2 | 5 | one switch selects exactly one writer (3.5) |
| the contract suite does not cover failure behaviour, so a behaviour change goes unnoticed | 4 | 4 | list uncovered behaviours (3.5) and decide them explicitly |
| the extracted service drifts from the in-process rules (duplicated code, 17 section 8 item 11) | 3 | 3 | the shared contract suites and S07-09 |
| a slow service stalls the whole shop | 2 | 5 | bounded timeouts now; breaker and asynchronous delivery before real traffic (INC-04) |
| the team extracts more than it can operate | 3 | 4 | ADR-016 criteria; one extraction at a time |
| state is lost because there is no database | 5 (lab) | 5 (prod) | Part C before any real use |

## 13. A drill built only from existing scripts (verify on the Mac)

```bash
# working directory: week-07 (needs JDK 21, Maven for S07-05, curl, ports 20701, 20702 and 20703 free)
bash scripts/build.sh all
bash scripts/compare.sh --format table          # Coupling table, modular and baseline
bash scripts/run-scenario.sh S07-05             # module rules pass and every probe is caught
bash scripts/run-scenario.sh S07-09             # in-process and remote fulfilment agree
bash scripts/run-scenario.sh S07-10             # FAIL and SLOW leave the order INVOICED; redelivery ships once
bash scripts/run-scenario.sh S07-11             # contract evolution with the tolerant reader
bash scripts/run-scenario.sh S07-12             # Coupling directions and the startup refusals
bash scripts/stop.sh all                        # idempotent cleanup
```

Blank results.

| Step | Date | Exit code | Assertions passed / total | Notes |
|---|---|---|---|---|
| S07-05 | | | / 10 | |
| S07-09 | | | / 30 | |
| S07-10 | | | / 37 | |
| S07-11 | | | / 17 | |
| S07-12 | | | / 53 | |

## 14. What this document does not claim

No step was performed. It does not claim that the modular app is faster, cheaper or simpler than the baseline (it has more code), nor that an extraction is faster or safer (it adds a hop and a failure mode). The Coupling numbers are hand estimates until the tool has run, and the tool itself is text-based and indicative (ADR-014). The migration of data, the outbox and the broker are described, not built.

## 15. One-minute summary

Move from tangled to modular in small, reviewable steps behind the shared contract, using the Coupling keys as the progress meter and the architecture rules as the gate, and decide the behaviours the contract does not cover. Extract a module only when a measured trigger says so; the seam (`FulfilmentPort`, one adapter class, idempotent callee, tolerant reader, bounded timeouts, redelivery) makes it a configuration switch with a rollback. Evolve contracts by expanding first and contracting later. The database, the outbox and the broker are the next steps, not part of this week.

