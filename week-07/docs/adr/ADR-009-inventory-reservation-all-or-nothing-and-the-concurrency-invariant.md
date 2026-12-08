# ADR-009: Inventory reservation is all-or-nothing under one lock, and the concurrency invariant is checked from outside

## Status

- Decision status: ACCEPTED for Week 07.
- Evidence status: GENERATED / NOT EXECUTED. Nothing was compiled or run. Every test, scenario and check named below is PREDICTED to pass, none was executed. Checks C-04, C-05, C-06, C-07 and C-17 are open (UNVERIFIED) until the Mac run described in 17-VERIFICATION.
- Date: 2026-12-08 (generation date).
- Limits: 17 section 8 items 1, 2, 4, 16, 17, 19 and 20 (all OPEN).
- Related: [ADR-005](ADR-005-synchronous-module-calls-versus-domain-events.md), [ADR-007](ADR-007-idempotent-consumers-and-duplicate-events.md), [ADR-008](ADR-008-order-lifecycle-state-machine-and-ignored-late-events.md), [ADR-015](ADR-015-no-database-in-week-07-and-the-data-ownership-next-step.md).

## Context

### Business context

OrderTown has two products with tiny stock: P1 "Notebook" (stock 5) and P2 "Desk Lamp" (stock 1). A shop that sells the single lamp to two customers, or that keeps stock reserved for an order it refused, loses money and trust. The rule is simple to say: an order is reserved ALL OR NOTHING, a refused order leaves no reservation and no order behind, and when many customers fire at the last unit at the same moment exactly one gets it. The interesting part of this ADR is not the rule but WHERE it lives and what proves it, because the modular app and the tightly coupled baseline (ADR-001) both satisfy the same HTTP contract and differ in who may touch the stock.

### Functional requirements (brief section 3.1)

- `POST /api/v1/orders` answers 422 `insufficient_stock` for the first line, in line order, that cannot be reserved; NOTHING is reserved (all or nothing).
- Order of checks: media type, JSON shape and id patterns, `invalid_lines`, `invalid_quantity`, product existence (line order), stock. Existence is judged before stock (contract test `productExistenceIsJudgedBeforeStock`).
- Stock numbers of the standard order (2 x P1, customer C-100): before on hand 5, reserved 0, available 5; after the reservation on hand 5, reserved 2, available 3; after the order is shipped on hand 3, reserved 0, available 3; after a cancel of a CONFIRMED order on hand 5, reserved 0, available 5.
- Ten parallel orders of one P2 yield exactly one 201 and nine 422 `insufficient_stock`; eight parallel orders of one P1 against a stock of 5 yield exactly five 201 and three 422.
- `GET /lab/consistency` recomputes the stock from the orders and must say `consistent: true` after every one of these.

### Non-functional requirements and constraints

- There is no database (ADR-015): no row lock, no conditional `UPDATE ... WHERE available >= n`, no constraint. The technology decision matrix (decision D-04, "How to protect an invariant against concurrent writers?") lists the atomic conditional update as the natural choice for a single-row inequality; this week has to express the same guarantee in memory.
- Module rule (ADR-003, ADR-005): `ordering` may call `inventory` synchronously through `InventoryApi` and nothing else in `inventory`. Commit and release of a reservation are reactions to events, not API calls.
- The class must be testable without Spring (rule: `*PlainTest`, check C-17).

## Alternatives considered

| Option | Viable? | Assessment against the criteria: (1) never oversell, never leak a reservation, (2) simple enough to read in one sitting, (3) testable without Spring, (4) a boundary the architecture tests can protect |
|---|---|---|
| A. One lock per inventory instance; reserve checks every line first (phase 1) and applies all lines second (phase 2); reservations stored by order id with a state (chosen) | Yes | One critical section covers the whole check-then-act, so no interleaving exists. Every order is serialised by that lock (acceptable for a lab, wrong for load, 17 section 8 item 17). |
| B. One lock per product, acquired in ascending product id order | Yes | Lets two orders for different products run in parallel. The ordered acquisition is needed to avoid deadlock between a P1+P2 order and a P2+P1 order; the code, the test and the explanation roughly triple for a shop whose whole stock is two rows. Pays off only with many products and real contention. |
| C. Lock-free: `AtomicInteger` per product, decrement first and undo on failure | Yes, but weak | Between the first decrement and the undo another order can see a stock that is momentarily too low and reject a customer who could have been served. All-or-nothing becomes "eventually nothing". |
| D. Optimistic version number per product with retry | Yes | Right when conflicts are rare and the data lives in a database with a version column. In memory it re-creates a lock with more code. |
| E. Reserve inside the ordering module on a shared mutable stock object | No | This is the baseline (`InventoryRepository` used by three services). It breaks module ownership and rule MR1; the whole point of the week. |
| F. Database conditional update with `CHECK (reserved <= on_hand)` | Not this week | The production answer and the documented next step (ADR-015); impossible without a database. |
| G. No reservation: decrement stock only when the order ships | No | Opens an oversell window between confirmation and shipment; the contract requires reserved stock to be visible after a 201 with a stuck order (S07-07). |

## Decision

Option A.

### The reservation algorithm (`InMemoryInventory`)

```mermaid
sequenceDiagram
    participant C as "Client (HTTP, simulated)"
    participant O as "OrderService (ordering)"
    participant K as "CatalogApi (catalog)"
    participant I as "InMemoryInventory (inventory, one lock)"
    participant B as "InProcessEventBus (platform, simulated broker)"
    C->>O: "POST /api/v1/orders"
    O->>O: "validate lines: invalid_lines, then invalid_quantity"
    O->>K: "find(productId) for each line in line order"
    K-->>O: "price or product_not_found"
    O->>O: "draw order id, build Order (validates totals)"
    O->>I: "reserve(orderId, lines)"
    I->>I: "phase 1: check every line, nothing changes"
    I->>I: "phase 2: apply every line, store reservation ACTIVE"
    I-->>O: "ok, or DomainException insufficient_stock (state untouched)"
    O->>O: "store order CONFIRMED"
    O->>B: "publish OrderConfirmed"
    B-->>O: "returns after delivery to billing, fulfilment, inventory, ordering"
    O-->>C: "201 with the state reached (normally SHIPPED)"
```

1. Phase 1 walks the lines in line order. For each line it rejects a quantity below 1 (`InventoryErrors.badQuantity`, a defensive check: `OrderService` already judged 1..100), an unknown product (`product_not_found`), and a total claimed so far for that product (`claimed.merge`) that exceeds `available = onHand - reserved` (`insufficient_stock`, naming the first failing line). The cumulative claim means that even a caller that bypassed the ordering rule and sent the same product twice cannot reserve more than is available (plain test `sameProductTwiceInOneCallIsCountedCumulatively`).
2. Phase 2 runs only if phase 1 threw nothing: it adds every quantity to `reserved` and stores the reservation under the order id with state `ACTIVE`. Both phases are in ONE `synchronized (lock)` block, which is also taken by `stock`, `stockAll`, `commit`, `release`, the counters and `reset`.
3. `reserve` is idempotent per order id in ANY state: if a reservation for that id exists (ACTIVE, COMMITTED or RELEASED) it returns without changing anything (plain tests `reserveIsIdempotentPerOrderId`, `reserveForAnOrderThatWasReleasedChangesNothing`).
4. `commit(orderId)` (on `OrderShipped`: `onHand -= q`, `reserved -= q`) and `release(orderId)` (on `OrderCancelled`: `reserved -= q`) are NOT on `InventoryApi`. Only `InventorySubscriber` calls them. Each acts only on an `ACTIVE` reservation and returns `false` otherwise, so a second call, a commit after a release and a release after a commit change nothing (plain test `commitAfterReleaseAndReleaseAfterCommitAndUnknownOrdersChangeNothing`).
5. `InventorySubscriber` adds a second key for idempotence, the event id, remembered only AFTER the action was applied (ADR-007). A delivery that failed before the subscriber ran (the injected failure is thrown by the bus) therefore stays redeliverable.

### The order of effects in `OrderService.place`

The id is drawn, the `Order` aggregate is built (and thereby validated), THEN the stock is reserved, THEN the order is stored and the event published. The comment in the code gives the reason: no failure after the reservation may leave stock held for an order that was never stored. The price of the order is a known cost: a rejection after the id was drawn burns the id (17 section 8 items 16 and 19). The baseline draws its id after the reservation and therefore does not burn one.

### The invariant is checked from outside

`ConsistencyReport` (platform, through public module APIs only) recomputes: per product `onHand >= 0`, `reserved >= 0`, `reserved <= onHand`, `available = onHand - reserved`; `reserved(product)` equals the quantity in orders CONFIRMED or INVOICED; `onHand(product)` equals the initial stock minus the quantity in orders SHIPPED. The inventory module therefore does not grade its own homework: the check uses the ordering module's view of the same facts.

### Worked examples

1. All or nothing across two lines (ILLUSTRATIVE, mirrors contract test `allOrNothingWhenAnyLineFails`). Order P1 x 2 and P2 x 2. Phase 1: P1 claims 2 of 5, fine; P2 claims 2 of 1, `insufficient_stock`. Phase 2 never runs. Stock P1 stays 5/0/5 and P2 1/0/1; `GET /api/v1/orders` is `{"orders":[]}`.
2. Race for the last lamp (mirrors `tenParallelOrdersForTheOnlyLampYieldExactlyOneSuccess`, S07-03 burst 1). Ten threads each reserve P2 x 1. The lock serialises them: the first sees available 1, the next nine see 0. One 201, nine 422. The winning order is shipped synchronously, so the final stock is P2 on hand 0, reserved 0. Because every order draws an id before reserving, the one stored order may be any of ORD-000001..ORD-000010 (17 section 8 item 16: the next id is not asserted).
3. Late and duplicate events. `OrderShipped` for ORD-000001 arrives twice (lab redelivery). The first commit moves P1 from 5/2/3 to 3/0/3; the second finds the reservation COMMITTED, changes nothing and increments `duplicateEventsIgnored` for inventory.

## Consequences

### Positive

- The invariant `0 <= reserved <= onHand` holds at every moment by construction: there is no moment outside the lock in which a half-applied reservation is visible.
- The all-or-nothing rule lives in exactly one class that only the inventory module may touch; ordering cannot bypass it (MR1, MR3 reject any other path).
- A reservation has an explicit lifecycle (ACTIVE, COMMITTED, RELEASED), which turns three hard problems (double commit, cancel after ship, redelivery) into one-line state checks.
- The class has no Spring dependency in its logic and runs in a plain test with ten real threads (`raceForTheLastUnitHasExactlyOneWinnerAndStockNeverGoesNegative`, timeout 30 s).

### Negative

- One lock serialises every stock operation and, because the order flow runs delivery on the caller's thread under one bus lock (ADR-006), every order. Fine for a lab, wrong for load (17 section 8 item 17). No throughput claim is made in either direction.
- State is volatile (17 section 8 item 2): a restart forgets reservations together with orders, which is consistent only because both vanish together.
- There is a short window in `OrderService.place` between the reservation and the storing of the order. `/lab/consistency` does not exclude it, so a report taken while an order is being placed can show a transient mismatch (17 section 8 item 20). The scenarios read it only when no order is in flight.
- Stock is released only by events: if the `inventory` listener is armed to fail, a cancelled order keeps its stock reserved until a redelivery (17 section 8 item 4; contract of `inventoryListenerFailureLeavesTheStockReservedAndTheReportNamesViolations`).
- The `claimed` map and the quantity check in phase 1 are partly redundant with `OrderService.validateLines` (defence in depth), which costs a few lines that no HTTP request can reach.

## Validation

All items are PREDICTED to pass; none was run. Run on the Mac (Maven resolution and Spring Boot 4.0.0 behaviour are UNVERIFIED, C-01).

| Evidence | Where | Check ID |
|---|---|---|
| Plain tests of the algorithm: `reserveIsAllOrNothingAcrossLines`, `firstFailingLineInLineOrderDecides`, `sameProductTwiceInOneCallIsCountedCumulatively`, `reserveIsIdempotentPerOrderId`, `commitReducesOnHandAndReservedAndIsIdempotent`, `releaseFreesReservedUnitsKeepsOnHandAndIsIdempotent`, `raceForTheLastUnitHasExactlyOneWinnerAndStockNeverGoesNegative` (14 `@Test` methods in `InMemoryInventoryPlainTest`, counted from the file) | [InMemoryInventoryPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/inventory/internal/InMemoryInventoryPlainTest.java) | C-07, C-17 |
| Subscriber idempotence: `sameEventIdTwiceIsAppliedOnceAndCounted`, `differentEventIdForTheSameShipmentIsIgnoredByReservationStateAndCounted`, `cancelAfterShipAndShipAfterCancelAreIgnoredAndCounted`, `replayOfTheWholeLogChangesNothingAndCountsEveryReplay` (8 `@Test` methods) | [InventorySubscriberPlainTest](../../apps/modular/src/test/java/com/senior/ordertown/inventory/internal/InventorySubscriberPlainTest.java) | C-07, C-09 |
| Black-box contract on both apps: `allOrNothingWhenAnyLineFails`, `rejectedOrderLeaksNoReservationSoALaterOrderStillSucceeds`, `orderOfExactlyTheStockSucceedsAndThenNothingIsLeft`, `productExistenceIsJudgedBeforeStock`, `tenParallelOrdersForTheOnlyLampYieldExactlyOneSuccess`, `eightParallelOrdersForFiveNotebooksYieldExactlyFiveSuccesses`, `consistencyStaysTrueAfterAMixOfAcceptedAndRejectedOrders` | [OrderTownContract](../../contract/src/test/java/com/senior/ordertown/contract/OrderTownContract.java), run through `ModularContractTest` and `BaselineContractTest` | C-05, C-07 |
| Scenario S07-03: 54 assertions (27 per app): one line too many, all-or-nothing, burst of 10 for P2, burst of 8 for P1, consistency | [S07-03](../../scenarios/S07-03.sh) | C-07 |
| Scenario S07-01 (standard order numbers 5/2/3 then 3/0/3) and S07-04 (cancel releases the stock) | [S07-01](../../scenarios/S07-01.sh), [S07-04](../../scenarios/S07-04.sh) | C-06, C-07 |

What would make the prediction wrong: two 201 in burst 1 (a check-then-act race outside the lock), `P1 reserved 1` after step B of S07-03 (phase 2 ran for line 1 before line 2 failed), or `consistent: false` after a burst (a lost update or a missed rollback). The diagnostic hypotheses are in the header of S07-03.

## Reversibility

MEDIUM. The lock strategy is private to `InMemoryInventory`; moving to per-product locks (option B) or to a database conditional update (option F) changes one class and its plain test, not `InventoryApi`, the subscriber contract or the HTTP contract. The reservation states and the idempotence rules would carry over unchanged.

## Migration trigger

Reconsider when a measured contention problem exists (many products, many orders per second): first per-product locks with ordered acquisition, then a database with `UPDATE stock SET reserved = reserved + :q WHERE product_id = :p AND on_hand - reserved >= :q` and a `CHECK (reserved <= on_hand)` constraint, so that the database, not a JVM lock, is the authority (see the capacity model on hot single rows). Reconsider the in-memory store as soon as inventory is extracted into its own service (ADR-016).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../17-VERIFICATION.md](../17-VERIFICATION.md)
- Source: [InMemoryInventory](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InMemoryInventory.java), [InventorySubscriber](../../apps/modular/src/main/java/com/senior/ordertown/inventory/internal/InventorySubscriber.java), [InventoryApi](../../apps/modular/src/main/java/com/senior/ordertown/inventory/InventoryApi.java), [OrderService](../../apps/modular/src/main/java/com/senior/ordertown/ordering/internal/OrderService.java), [ConsistencyReport](../../apps/modular/src/main/java/com/senior/ordertown/platform/consistency/ConsistencyReport.java), baseline contrast [InventoryRepository](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/repository/InventoryRepository.java) and [baseline OrderService](../../apps/baseline/src/main/java/com/senior/ordertown/baseline/service/OrderService.java)
- Known limitations: 17 section 8 [item 2](../17-VERIFICATION.md), [item 4](../17-VERIFICATION.md), [item 16](../17-VERIFICATION.md), [item 17](../17-VERIFICATION.md), [item 19](../17-VERIFICATION.md), [item 20](../17-VERIFICATION.md)
