# ADR-004: A framework-free shared kernel holds the published language: four sealed events, the envelope, two ports and one business exception

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Tests and rules cited are PREDICTED to pass and none was run. The ArchUnit rule MR4 and its probe depend on ArchUnit 1.4.1 (UNVERIFIED, check C-02). Verify on the Mac.
- Date: 2026-12-08 (generation date).
- Related: [ADR-002](ADR-002-module-boundaries-with-archunit-instead-of-spring-modulith.md), [ADR-003](ADR-003-module-public-api-and-internal-package-convention.md), [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md), [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-011](ADR-011-tolerant-reader-and-backward-compatible-contract-evolution.md).

## Context

Modules cooperate through domain events ([ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md)). For a billing class to react to "an order was confirmed", billing and ordering must agree on the event, its name and its fields, without billing depending on ordering. Somewhere there must be a vocabulary every module may use. Domain-driven design calls this a shared kernel: a small model that several bounded contexts share on purpose, by agreement, and change only together.

The risk is the usual one: a shared package grows into a dumping ground and every module ends up coupled to everything. The rule that keeps it small here is that the kernel is plain Java and holds only what the modules must agree on.

### Functional requirements

- One closed set of events: `OrderConfirmed`, `OrderCancelled`, `InvoiceIssued`, `OrderShipped`.
- An envelope that gives each event an id and a time, so consumers can remember what they handled ([ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md)) and the lab can redeliver by id ([ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)).
- Ports so that a module can publish and subscribe without knowing the bus: `EventPublisher` and `EventSubscriber`.
- One business exception with a kind and a stable code, so modules can say "not found" or "insufficient stock" without an HTTP type.
- A way for the lab to reset every module without knowing its internals (`Resettable`) and the constants every module agrees on (`Fixture`).

### Non-functional requirements

- The kernel outside `shared.web` must have no `org.springframework`, `tools.jackson` or `jakarta` dependency (MR4), so every module can be tested and extracted without a web stack.
- The kernel depends on no module and not on the platform (MR3 for `shared`); modules may depend on it.
- Events are immutable, so a logged event cannot change after it was published.

### Constraints

- Java 21: sealed interfaces and records with pattern matching in `switch` give an exhaustive, compile-checked event vocabulary; a subscriber that handles only some types ends with `default -> {}`.
- The strict JSON helper `ApiJson` and the lab guard helper need Spring and Jackson 3; they cannot live in the framework-free part (see Decision, `shared.web`).

## Decision

Package `com.senior.ordertown.shared` is the shared kernel; subpackage `shared.web` is its web support and the only part allowed to use Spring and Jackson.

### What is in the kernel

| Type | Role | Notes |
|---|---|---|
| `DomainEvent` (sealed interface, permits the four events) | The closed set | `String orderId()`. A fifth event is a deliberate change visible to every module and to every exhaustive `switch`. |
| `OrderConfirmed(orderId, customerId, lines, subtotalMinor)` | Published by ordering after reservation and storing | Carries the lines and the subtotal so billing can compute tax and fulfilment can remember the lines |
| `OrderCancelled(orderId, lines)` | Published by ordering on a successful cancel | Consumed by billing, fulfilment, inventory |
| `InvoiceIssued(orderId, invoiceId, totalMinor)` | Published by billing | Does NOT carry the lines: fulfilment must have remembered them from `OrderConfirmed` ([ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md)) |
| `OrderShipped(orderId, shipmentId, trackingCode, lines)` | Published by fulfilment | Consumed by inventory (commit) and ordering (to `SHIPPED`) |
| `StockLine(productId, quantity)` | A value record used in events, in `InventoryApi.reserve` and in `PlaceOrderCommand` | |
| `EventEnvelope(eventId, occurredAt, payload)` with `type()` | What a subscriber receives, never the bare event | `type()` is the payload's simple class name; the compact constructor refuses nulls |
| `EventPublisher.publish(DomainEvent)` | Outbound port | Implemented by `platform.bus.InProcessEventBus` |
| `EventSubscriber` (`name()`, `on(EventEnvelope)`) | Inbound port | Receives EVERY envelope and ignores the types it does not handle |
| `Resettable.reset()` | Lab reset hook | The platform resets every bean of this type; stores and stateful subscribers implement it |
| `Fixture` | Currency `INR`, initial stock `P1` 5 and `P2` 1 in a `LinkedHashMap` made unmodifiable | Only what inventory and the consistency report need |
| `ErrorKind` (`INVALID`, `NOT_FOUND`, `CONFLICT`, `UNPROCESSABLE`) and `DomainException(kind, code, message)` | The one business failure | The platform maps the kind to 400, 404, 409, 422; the kernel knows no HTTP type |

Immutability: the events with a `lines` list copy it in the compact constructor (`List.copyOf`), so a logged event cannot be changed by whoever still holds the original list.

### Why subscribers receive the envelope

A subscriber that wants to be idempotent needs a key. The event id is assigned by the bus at publication, so it exists only in the envelope. Giving subscribers the bare event would force each of them to invent a key, and redelivery by id ([ADR-006](ADR-006-in-process-event-bus-fifo-isolated-delivery-and-redelivery.md)) would have nothing to refer to.

### `shared.web`

`ApiJson` (strict Jackson 3 reading and writing in declaration order) and `LabGuard` (the Host and header check helper) are in `shared.web`, which MR4 exempts. They carry more helper methods than the pinned list of the brief (byte-array parsing, required array, field whitelist, body size limit, media type check): known defect 25. They are framework code inside the kernel package tree; the rule is "framework-free except `shared.web`", not "framework-free".

### What enforces it

- MR4 `mr4SharedKernelIsFrameworkFree`: no `org.springframework..`, `tools.jackson..`, `jakarta..` from `shared..` outside `shared.web..`. Probe `SharedKernelUsesSpring` (calls Spring's `StringUtils`) proves the rule can fail.
- MR3 `mr3SharedKernelDependsOnNoModule`: the kernel depends on no module and not on the platform.
- Guard `guardSharedKernelAndItsWebSupportBothExist`: both parts exist, so MR4's selection is non-empty.

## Alternatives considered

| Option | Viable? | Assessment |
|---|---|---|
| A. Shared kernel with sealed events and an envelope (chosen) | Yes | One vocabulary, compile-checked exhaustiveness, no module-to-module dependency. Cost: every module depends on the kernel, so a change there reaches all of them, and the kernel is an allowed dependency of everyone, so ArchUnit cannot say "billing should not know about order lines" (known defect 6). |
| B. Each module publishes its own event types in its API package | Yes | Looks more modular; but a subscriber would then depend on the publisher's API package (billing on ordering), which MR3 forbids and which recreates the module dependency graph through the back door. Right if modules were owned by different teams with separate release cycles (then add translation, an anti-corruption layer). |
| C. Events as untyped maps or JSON strings | Yes | No shared types at all. Loses compile checking, exhaustiveness and refactoring; the payload becomes a string contract that no rule can see (defect 6). Right across process boundaries, with a schema. |
| D. Spring `ApplicationEvent` types | Yes | Tied to Spring, so MR4 could not hold and the kernel could not be used in a plain test or a separate process. |
| E. Duplicate the event classes per module with mapping | Yes | Maximum decoupling, maximum boilerplate; heavy for a lab of four events. Right at the first real service split with independent deployment (Week 09). |

Selection criteria, in order: (1) no module depends on another module for the events, (2) the kernel stays plain Java and testable without Spring, (3) the vocabulary is closed and compile-checked, (4) idempotent consumers have a stable key.

## Consequences

### Positive

- A subscriber is a plain class with a `switch` over a sealed type: billing, inventory, ordering and fulfilment can be unit-tested with hand-built envelopes and no Spring (`BillingSubscriberPlainTest` 11 tests, `OrderSubscriberPlainTest` 8, `InventorySubscriberPlainTest` 8, `FulfilmentSubscriberPlainTest` 15).
- Modules know the bus only through `EventPublisher`; the bus class lives in the platform and is invisible to modules (MR7).
- Events and the envelope are the natural unit for the next steps: an outbox table, a message broker, an event-sourced aggregate (Week 08 builds on this vocabulary).
- Fulfilment's extraction needed no event change; only the port implementation changed ([ADR-010](ADR-010-fulfilment-extraction-behind-fulfilmentport.md)).

### Negative

- Temporal coupling hidden in the vocabulary: `InvoiceIssued` has no lines, so `FulfilmentSubscriber` must have seen `OrderConfirmed` first and throws `IllegalStateException` otherwise (the delivery is recorded `FAILED` and recovers when the confirmation arrives; test `invoiceBeforeConfirmationFailsUntilTheConfirmationArrives`).
- The kernel is an allowed dependency of everyone: the module map says nothing about which modules read which event types. A consumer reading a field it should not need is invisible to the rules.
- No event version and no schema evolution mechanism: adding a field to a record changes constructors for every producer; known defect 18 notes that event versions or a per-order sequence are the real fix for causal ordering.
- `shared.web` weakens the "framework-free" headline (known defect 25).
- The events carry `lines` in `OrderCancelled` and `OrderShipped`, but the current inventory subscriber looks the reservation up by order id (`inventory.commit(shipped.orderId())`) and does not read them (my reading of the code); the extra data is redundant today.

## Validation

All PREDICTED, none run.

- Plain tests of the kernel: `SharedKernelPlainTest` (5 declared tests: `domainExceptionCarriesKindCodeAndMessageAndRejectsNulls`, `envelopeTypeIsThePayloadSimpleNameForAllFourEvents`, `eventsCopyTheirLinesSoALoggedEventCannotChange`, `fixtureHasTheTwoProductsInOrderAndIsUnmodifiable`, `stockLineIsAValueRecord`). Check C-17.
- Rules: `ModuleBoundaryTest.mr4SharedKernelIsFrameworkFree`, `mr3SharedKernelDependsOnNoModule`; probe `ModuleBoundaryViolationProbeTest.mr4FailsWhenTheSharedKernelUsesSpring`. Check C-08 and C-02.
- Event vocabulary in action: scenario S07-06 (asserts the three events `EVT-000001` `OrderConfirmed`, `EVT-000002` `InvoiceIssued`, `EVT-000003` `OrderShipped` and four deliveries per event), `ModularBehaviourTest.standardOrderLeavesThreeEventsInCausalOrderAllDelivered`. Checks C-06, C-09.
- Error vocabulary: the contract error body is mapped from `ErrorKind` by `ApiExceptionHandler` (`ApiExceptionHandlerPlainTest`); the contract suite compares status and `error` only (check C-05).

## Related known defects

17 section 8 items [6](../17-VERIFICATION.md), [18](../17-VERIFICATION.md), [25](../17-VERIFICATION.md) (all OPEN).

## Links

- Foundation: [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-06 messaging, D-15 state model).
- Documents: [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../17-VERIFICATION.md](../17-VERIFICATION.md), [README.md](README.md).
- Source: [DomainEvent](../../apps/modular/src/main/java/com/senior/ordertown/shared/DomainEvent.java), [OrderConfirmed](../../apps/modular/src/main/java/com/senior/ordertown/shared/OrderConfirmed.java), [OrderCancelled](../../apps/modular/src/main/java/com/senior/ordertown/shared/OrderCancelled.java), [InvoiceIssued](../../apps/modular/src/main/java/com/senior/ordertown/shared/InvoiceIssued.java), [OrderShipped](../../apps/modular/src/main/java/com/senior/ordertown/shared/OrderShipped.java), [EventEnvelope](../../apps/modular/src/main/java/com/senior/ordertown/shared/EventEnvelope.java), [EventPublisher](../../apps/modular/src/main/java/com/senior/ordertown/shared/EventPublisher.java), [EventSubscriber](../../apps/modular/src/main/java/com/senior/ordertown/shared/EventSubscriber.java), [Resettable](../../apps/modular/src/main/java/com/senior/ordertown/shared/Resettable.java), [Fixture](../../apps/modular/src/main/java/com/senior/ordertown/shared/Fixture.java), [DomainException](../../apps/modular/src/main/java/com/senior/ordertown/shared/DomainException.java), [ApiJson](../../apps/modular/src/main/java/com/senior/ordertown/shared/web/ApiJson.java).
- Tests: [SharedKernelPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/shared/SharedKernelPlainTest.java), [SharedKernelUsesSpring probe](../../apps/modular/src/test/java/com/senior/ordertown/shared/probe/SharedKernelUsesSpring.java).
