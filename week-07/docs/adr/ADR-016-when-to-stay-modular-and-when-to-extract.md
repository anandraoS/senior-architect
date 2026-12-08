# ADR-016: Stay a modular monolith by default; extract a module only for a named trigger and only when the readiness checklist holds

## Status

- Decision status: ACCEPTED for Week 07 as a decision framework (a rule for future choices, not a change to the code).
- Evidence status: GENERATED / NOT EXECUTED. Nothing was compiled or run. The directions stated here are PREDICTED from the structure of the code and from the cost lists of ADR-010 and ADR-012; no throughput, latency or productivity difference between the structures is claimed, and every measurement table is BLANK. The checklist items map to checks C-08, C-12, C-13, C-14, C-15 and C-18, all open (UNVERIFIED).
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 1, 2, 3, 10, 11, 17, 18 and 24 (all OPEN).
- Related: [ADR-001](ADR-001-modular-monolith-with-a-measured-tightly-coupled-baseline.md), [ADR-002](ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md), [ADR-011](ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md), [ADR-012](ADR-012-remote-call-timeouts-failure-and-recovery-by-redelivery.md), [ADR-014](ADR-014-coupling-tool-metrics-and-their-limits.md), [ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md).

## Context

### Business context

OrderTown has one team's worth of code, five modules and a fulfilment team that would like to ship on its own schedule. Three positions will be heard in any review: "the tangled version works and is cheapest to write" (the baseline), "microservices are where everybody is going", and "keep it in one deployable and keep the modules honest". Week 07 builds the evidence for the third without pretending that evidence is a proof: the lab shows how a boundary is enforced, how one module is extracted behind an interface, what that costs operationally, and where it is still incomplete. This ADR turns the lab into a rule that a team can apply to the NEXT module.

### What the lab does show, and what it does not

| Shown (PREDICTED, not run) | Evidence | Not shown |
|---|---|---|
| A boundary can be enforced by tests, and a violation fails one | `ModuleBoundaryTest`, `ModuleBoundaryViolationProbeTest` (ADR-002, ADR-003) | A boundary kept honest over years of change and several teams |
| A tangled structure can be counted | Coupling tool, `BaselineShapeTest` (ADR-014) | That coupling counts predict change cost or defect rate |
| Modules can talk through events and stay consistent eventually | `ModularBehaviourTest`, S07-06, S07-07 (ADR-006, ADR-007) | Durable delivery, ordered delivery, a broker (17 section 8 items 3 and 18) |
| One module can move behind a port and a second process with no change to its callers | S07-09, `ModularRemoteModeTest` (ADR-010) | Moving the module's DATA (there is no database, ADR-015) and its SUBSCRIPTION |
| The network adds failure modes that are boundable | S07-10 (ADR-012) | Real latency, packet loss, partial partitions, retries, circuit breaking |
| An additive contract change is survivable | S07-11 (ADR-011) | Breaking changes, several consumers, version negotiation |
| Independent deployment, scaling, ownership | not shown | Everything about running two services in production: deployment pipelines, service discovery, observability, authentication between services (12-SECURITY) |

### Constraints

- Criteria must be stated, never implied: "better" without a criterion is not a claim this repository makes.
- The framework must be usable by a reader who has not run the lab, so each item names the artifact that demonstrates it.

## Alternatives considered

| Option | Consistency and transaction boundaries | Change cost | Failure modes | Operations and skills | Verdict for a small team with one release cadence |
|---|---|---|---|---|---|
| A. Tightly coupled monolith (the baseline) | one process, hidden dependencies, no compensation (baseline flaw 2) | PREDICTED to grow with every feature: the tangle (cycles, shared mutable records) makes a change in one area touch others | a failure in the chain leaves a half-applied order (500 `order_failed`, order stuck CONFIRMED) | cheapest to start | acceptable only as a measured baseline (decision matrix D-14) |
| B. Modular monolith, boundaries enforced (the lab's default, chosen) | one process, cross-module work by events with eventual consistency, one local transaction scope in a real system | PREDICTED lower than A once boundaries hold, because a change stays inside a module; a criterion and a way to be wrong are in ADR-014 | a listener failure leaves a recorded FAILED delivery, healed by redelivery; the client still gets 201 | one deployable, one release; needs boundary discipline and tooling | default |
| C. Modular monolith plus one extracted service (the lab's remote mode) | two processes, idempotent calls, recovery by redelivery | extraction cost is one adapter and a contract, PREDICTED small WHEN B holds | adds timeouts, refusals, slow answers, contract drift (ADR-012, ADR-011) | a second process to run, monitor and keep compatible | only for a named trigger |
| D. Full microservices | no cross-service ACID, database per service, sagas | independent change per service once contracts hold | every call is a network call; partial failure everywhere | highest platform and skills cost | only when independent deployment, scaling or ownership is a proven need (decision matrix D-14) |
| E. Extract first, untangle later | distributed transactions that never existed | highest: the tangle is now over a network | the baseline's flaws become partial failures between processes | high | never |

## Decision

Option B is the default. Option C is allowed for a module that has a named trigger AND passes the readiness checklist. Options D and E are not recommended for OrderTown at its current size.

### Triggers (at least one, named, with the person who owns it)

1. Independent release cadence is needed NOW (a team that cannot wait for the shared release train, with a measured cost of waiting).
2. Failure isolation: a module's crash, memory growth or slowness must not stop checkout, and the in-process isolation of ADR-006 is not enough.
3. A different scaling profile that was MEASURED (not assumed): the module needs different capacity from the rest.
4. Security or compliance isolation: the module's data or privileges must be separated by a process and network boundary.
5. A different technology need (runtime, language, licence) that cannot live in the same JVM.
6. Organisational ownership: one team owns the module end to end and must be able to change its storage and release it alone.

NOT triggers: fashion; the expectation that it will be faster (no measurement supports it, and the remote mode adds a call by construction); a wish to clean up a tangled codebase (extracting a tangle yields a distributed tangle, option E); the size of the module alone.

### Readiness checklist (all must hold before extracting; each item names its demonstration)

| # | Condition | Demonstration in this repository | Check ID |
|---|---|---|---|
| 1 | The module's boundary is enforced, no cycles, no reach into its internals | MR1 to MR8 pass, every probe fails its rule, Coupling shows 0 area cycles and 0 internal references for the modular app (PREDICTED) | C-08, C-15 |
| 2 | One explicit port is the only way in or out, with an idempotent business key | `FulfilmentPort`, idempotent per `orderId` | C-12 |
| 3 | The contract is executable and shared, the reader is tolerant, evolution is additive | `ShipmentContract`, `OrderTownContract`, tolerant reader | C-14 |
| 4 | Calls are bounded, failures map to one exception, recovery is rehearsed | timeouts, `FulfilmentUnavailableException`, `redeliver-failed` | C-13 |
| 5 | The module's data is private and could move with it | module-private stores; schema per module is the next step | C-04, C-17 |
| 6 | Event ordering and loss are understood (an outbox with ordered delivery exists, or the gap is accepted in writing) | known defects 3 and 18 are OPEN in this lab: an explicit RISK ACCEPTANCE is required | C-10, C-11 |
| 7 | Someone can see and heal a stuck order | `GET /lab/events`, `GET /lab/consistency`, health; in production an alert on the age of the oldest INVOICED order and an automatic redelivery | C-10 |
| 8 | The second process can be built, started, health-checked, monitored and secured | scripts and health endpoint exist for the lab; production pipelines, discovery and service-to-service authentication are NOT in this repository | not covered |

Item 6 and item 8 are why the lab's extraction is an exercise and not a template for production: two conditions are known not to hold.

```mermaid
flowchart TD
    Q["Someone proposes extracting module X"] --> T{"A named trigger with an owner?"}
    T -->|"no"| S["Stay modular: strengthen the boundary instead"]
    T -->|"yes"| R{"Readiness checklist items 1 to 5 hold?"}
    R -->|"no"| U["Untangle first: enforce the boundary, add the port and the contract tests"]
    R -->|"yes"| E{"Items 6 to 8 hold or accepted in writing?"}
    E -->|"no"| O["Build the outbox, the alert and the pipeline first"]
    E -->|"yes"| X["Extract behind the port; run the parity and failure scenarios in staging before switching"]
    X --> V["Measure, then review the trigger"]
```

### Worked examples (ILLUSTRATIVE)

1. Fulfilment (the lab). Trigger 1 or 6 is claimed (a separate team). Items 1 to 5 are demonstrated; item 6 is OPEN (defects 3 and 18), item 7 is manual, item 8 is not covered. Verdict: extract in the LAB to learn the costs (this repository), and in production first build an outbox with ordered delivery, automatic redelivery and an age alert. Switching `ordertown.fulfilment.mode` is the cheap part.
2. Billing. The tax rule changes a few times a year, the same team owns billing and ordering, one release cadence suffices. No trigger. Stay modular; the module boundary already isolates the tax rule (the invoice computes `(subtotal * 18 + 50) / 100` in one place).
3. "Extract billing from the baseline." Items 1 and 2 fail on sight: `OrderService` calls `BillingService` directly and `BillingService` calls back into `OrderService.markInvoiced` (a cycle, baseline flaw 3), and there is no port. Moving it behind HTTP would turn flaw 2 (no compensation) into partial failure over a network. Verdict: untangle first (events, a port, the contract), measure with the Coupling tool, then reconsider.

## Consequences

### Positive

- Extraction becomes an engineering step with a checklist and a rehearsal, not a belief.
- The default protects a small team from the platform cost of distribution; the boundaries it requires are the same ones that make a later extraction cheap, so the default does not foreclose the option.
- Each checklist item is traceable to a test, a scenario or an explicit statement that it is not covered.

### Negative

- The triggers are qualitative: no team-size or request-rate threshold is given, because none was measured here. A reader who needs numbers must produce them (the capacity model describes how) and record them as ESTIMATE until measured.
- "Stay modular" can become inertia. The mitigation is the fitness functions (ADR-002, ADR-014) and a review of triggers on a schedule.
- The checklist cannot see social facts (ownership disputes, release politics); it supports a conversation, it does not replace one.
- The lab's own extraction is partial (the shipping back end behind a port; the subscriber and the shipment views stay in the monolith, ADR-010) and incomplete on items 6 to 8; copying it unchanged into production would import its known defects: no outbox, no automatic redelivery, no retry, no authentication between services, one lock under every order (17 section 8 items 3, 10 and 17), two copies of the shipment rules and two idempotence semantics (items 11 and 24).
- The comparison between structures is structural; it cannot support a statement that either is faster, simpler or cheaper to operate before it is measured. The tool and the tests describe coupling and behaviour only (item 1 also reminds the reader that five modules cost more structure than they save at this size).

## Validation

All items are PREDICTED to pass, none was run.

| Evidence | Where | Check ID |
|---|---|---|
| Boundary rules and probes (checklist item 1) | [ModuleBoundaryTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryTest.java), [ModuleBoundaryViolationProbeTest](../../apps/modular/src/test/java/com/senior/ordertown/architecture/ModuleBoundaryViolationProbeTest.java) | C-08 |
| Coupling directions modular versus baseline (item 1), S07-12 first block | [S07-12](../../scenarios/S07-12.sh), [Coupling.java](../../tools/Coupling.java) | C-15 |
| The baseline tangle is real and pinned (the reason option E is rejected) | [BaselineShapeTest](../../apps/baseline/src/test/java/com/senior/ordertown/baseline/BaselineShapeTest.java), [BaselineFlawTest](../../apps/baseline/src/test/java/com/senior/ordertown/baseline/BaselineFlawTest.java) | C-18 |
| Port, parity, failure, evolution (items 2 to 4) | [S07-09](../../scenarios/S07-09.sh), [S07-10](../../scenarios/S07-10.sh), [S07-11](../../scenarios/S07-11.sh), [ModularRemoteModeTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularRemoteModeTest.java), [ShipmentContract](../../contract/src/test/java/com/senior/ordertown/contract/ShipmentContract.java) | C-12, C-13, C-14 |
| Event delivery, redelivery and the ordering hazard behind item 6 | [ModularBehaviourTest](../../apps/modular/src/test/java/com/senior/ordertown/ModularBehaviourTest.java) (`redeliverFailedInLogOrderIssuesAnInvoiceForACancelledOrderAndTheReportDetectsIt`), [S07-07](../../scenarios/S07-07.sh), [S07-08](../../scenarios/S07-08.sh) | C-10, C-11 |
| Data privacy (item 5) | [ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md) | C-04, C-17 |

What would make the decision wrong: a measurement showing that a boundary-enforced module costs more to change than the tangled equivalent (the criterion and the counter-evidence belong in 11-PERFORMANCE and 22-DECISION-DEFENSE), or a real incident in which the in-process isolation of ADR-006 was not enough while an extracted module would have survived (that is trigger 2, and it reopens the question for that module).

## Reversibility

HIGH in both directions while the boundary holds. Moving a module back into the monolith removes an adapter and the service; the port stays. Extracting the next module reuses the same seam. Reversibility is lost only when data has moved (schemas per service) without a migration path back, which is a reason for the checklist, not an argument against it.

## Migration trigger

Re-run the checklist when a trigger is raised, when the Coupling numbers or a boundary rule regress, when a second consumer of a module appears, after the first production incident that involves an event or a remote call, and before every switch of a module's mode in staging (run the parity and failure scenarios first). The next labs apply it: Week 08 (event sourcing builds on the event vocabulary), Week 09 (real multi-service ownership, owned schemas, degraded responses) and the capstone comparison of modular and distributed deployment.

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-14), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/CLOUD_EQUIVALENCE.md](../../../00-foundation/CLOUD_EQUIVALENCE.md), [../../../00-foundation/ROADMAP.md](../../../00-foundation/ROADMAP.md)
- Week 06 (the four architecture styles and ArchUnit as a fitness function): [../../../week-06/README.md](../../../week-06/README.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../15-LEADERSHIP.md](../15-LEADERSHIP.md), [../18-TECHNOLOGY-COMPARISONS.md](../18-TECHNOLOGY-COMPARISONS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md), [../22-DECISION-DEFENSE.md](../22-DECISION-DEFENSE.md)
- Source: [FulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/FulfilmentPort.java), [HttpFulfilmentPort](../../apps/modular/src/main/java/com/senior/ordertown/fulfilment/internal/remote/HttpFulfilmentPort.java), [modular OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java), [baseline OrderService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java), [baseline BillingService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/BillingService.java)
- Known limitations: 17 section 8 [item 1](../17-VERIFICATION.md), [item 2](../17-VERIFICATION.md), [item 3](../17-VERIFICATION.md), [item 10](../17-VERIFICATION.md), [item 11](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md), [item 24](../17-VERIFICATION.md)
