# ADR-006: Reservation expiry and confirmation by guarded UPDATEs, with time from an injected Clock

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The mutual-exclusion argument is reasoned; ExpiryTest (10 tests) was never run. The lock-order deadlock in 17 section 8 item 18 is a static finding, not an observation.
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-atomic-conditional-update.md), [ADR-004](ADR-004-idempotency-key-with-unique-constraint.md), [ADR-005](ADR-005-cart-does-not-reserve-checkout-does.md), [ADR-010](ADR-010-bounded-admission-lanes.md), [ADR-015](ADR-015-payment-simulated-outside-the-transaction.md).

## Context

### Business context

A reservation holds a phone for a limited time (default 120 seconds). A shopper who does not pay must give the phone back so that another shopper can buy it; a shopper who pays on time must not lose the phone to a sweep that runs a moment later. The two actions race at the deadline.

### Functional requirements

- Confirm before the deadline: CONFIRMED. Confirm after the deadline or after expiry: 409 `reservation_expired`.
- Expiry returns exactly the reserved quantity exactly once, even with two sweepers running at once.
- At exactly `expires_at` the reservation is expired (confirm requires `expires_at > now`, expiry requires `expires_at <= now`).
- Deterministic expiry for scenarios and tests: `POST /admin/expire` runs one sweep with the injected clock; the background worker (`@Scheduled`, interval 1000 ms, batch 50) can be disabled (`--no-worker`).

### Non-functional requirements

- No long-held locks and no table-wide sweep transaction; each reservation in its own short transaction (5 s timeout).
- Testable time: tests move a `MutableClock` instead of sleeping.
- `INV-STOCK` holds after any interleaving.

### Constraints

- `ConfirmService` and `ExpiryService` use `Clock.systemUTC()` through the singleton bean in `ClockConfig`; SQL does not call `now()`.
- Partial index `reservations_expiry ... WHERE status = 'RESERVED'` supports the due-id scan; the one-active-per-shopper partial index excludes EXPIRED rows.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Two guarded UPDATEs on `status = 'RESERVED'` (confirm adds `expires_at > :now`, expiry adds `expires_at <= :now ... RETURNING sku, qty`), time from an injected `Clock` (chosen) | Yes | Exclusive transitions without explicit locks; at most one UPDATE wins per row; the winner returns the unit in the same transaction; controllable time. |
| B. Same guards but time from SQL `now()` or `clock_timestamp()` | Yes | One clock for all replicas, no skew between app nodes; but `now()` is frozen at transaction start, tests must sleep or manipulate the database clock, and the clock cannot be injected. |
| C. `SELECT ... FOR UPDATE` the reservation, decide in Java, then update | Yes | Correct; two round trips and held row locks; also reads the clock in Java. |
| D. Delayed jobs or a queue per reservation (broker or scheduler) | Yes, later | Precise and push-based; adds infrastructure (brokers are Weeks 11 and 15). |
| E. Lazy expiry on read only (no sweeper) | Partial | Cheap, but unpaid stock is not returned until someone looks, which defeats the flash sale. |
| F. One bulk `UPDATE ... WHERE expires_at <= now` then bulk inventory update | Yes | Fewer round trips; larger transactions, a single long lock set on many rows, harder per-reservation accounting. |

Selection criteria: exclusivity of CONFIRMED and EXPIRED, bounded transaction size, test determinism, operational simplicity, clock-skew behaviour.

## Decision

Option A. `ReservationRepository.confirm` (status RESERVED, `expires_at > :now`) and `expireOne` (status RESERVED, `expires_at <= :now`, `RETURNING sku, qty`) are the only status writers after creation; a reservation that one of them changes is no longer matched by the other. `ExpiryService.expireDue(now, batch)` reads due ids (a hint, oldest first), then runs one `TransactionTemplate` per id: win the guarded update, then `inventory.increment` and a `stock_events` row (`EXPIRE`) in the same transaction. A lost guard means "someone else won", not an error. `ClockConfig` provides one `Clock.systemUTC()` bean; tests substitute `MutableClock` through `TestClockConfig`.

## Rejected alternatives and reasons

- B (database clock): preferable when several application nodes must agree on one time source; rejected for the lab because it makes the boundary tests slow and nondeterministic. It is the recommended hardening before running several replicas (migration trigger).
- C: needs a held lock where one guarded statement is enough.
- D, E: defer infrastructure or give up timely release.
- F: a larger blast radius per transaction; the per-row transaction keeps lock sets tiny.

## Consequences

### Positive

- ExpiryTest asserts both boundaries: confirm and expiry released together at exactly the deadline always end EXPIRED, just before the deadline always CONFIRMED; two concurrent sweepers over three due reservations release each exactly once; a second sweep releases nothing.
- Expired shoppers are freed: the partial unique index ignores EXPIRED rows, so a new key can reserve again.
- No explicit locks in application code.

### Negative

- Clock skew: with several replicas, one node may expire early or accept a confirm late by up to the skew ([17 section 8 item 27](../17-VERIFICATION.md), OPEN). The exclusivity guarantee does NOT depend on the clock (the status guard does), so `INV-STOCK` still holds; what skew changes is who wins near the deadline.
- `Clock.systemUTC()` is wall-clock time: a backward step (manual change, NTP step) can extend a reservation; a forward step can expire many at once.
- The worker takes pool connections outside the admission lanes (ADR-010, [17 section 8 item 26](../17-VERIFICATION.md)).

## Risks and failure modes

- Lock-order deadlock ([17 section 8 item 18](../17-VERIFICATION.md), OPEN): the sweep updates the reservation row and then the inventory row, while a re-checkout by the same shopper (new key, ADR-004) updates the inventory row and then touches the unique index entry of the reservation being expired. PostgreSQL detects the cycle after about `deadlock_timeout` (default 1 s, ASSUMPTION: unchanged), aborts one transaction (SQLSTATE 40P01), and the API maps a checkout victim to 503 `db_busy` (retry is safe). If the sweep is the victim, `expireDue` propagates the exception, the worker logs a warning and tries again after one interval; the batch continues next time. It is mapped, not prevented. A prevention would acquire the inventory row first in both paths.
- A reservation stays RESERVED past its deadline until a sweep runs; confirm still refuses it because of the `expires_at > :now` guard, so a late sweep delays stock return, not correctness.
- Sweeper starvation when the pool is tiny (pool 1 or 2): batch is small (50) and the worker competes for connections.
- Invalid settings (`batch < 1`, `interval-ms < 50`, `ttl-seconds < 1`) stop start-up by design ([17 section 8 item 6](../17-VERIFICATION.md)).

## Operational burden

Low to moderate. Watch `/admin/stats` (`expiredTotal`, `lastRunAt`, `workerEnabled`); run `POST /admin/expire` manually after a worker outage; `db.sh locks` and the application log show deadlock victims.

## Reversibility

HIGH. Switching to the database clock changes the `:now` parameter to an SQL expression in three statements; the status guards stay.

## Evidence

- Tests: ExpiryTest (10: release once, no double release, not before the deadline, confirm after sweep 409, confirm after deadline before sweep 409 and later sweep still restores one unit, confirm before deadline survives sweeps, exact-deadline and just-before-deadline races, two concurrent sweepers, shopper freed after expiry), AdminApiTest (`expireReturnsTheNumberOfReleasedReservationsUsingTheInjectedClock`). PREDICTED, not run.
- Scenario S02-04 (short TTL, sweep restores one unit, confirm versus expire). No test for the deadlock (item 18) or for worker scheduling (pending test, [17 section 8 item 30](../17-VERIFICATION.md)).

## Migration trigger

Reverse or change when: more than one replica runs sweepers or confirms (move to the database clock or accept a documented skew budget, for example 1 s, ESTIMATE); deadlocks appear in logs under real traffic (enforce inventory-first ordering or use `SKIP LOCKED` batching); reservations number in the millions (partitioning, batch tuning, or a delayed-job design).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04, D-05), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: 17 section 8 items 6, 18, 26, 27, 30 ([17-VERIFICATION.md](../17-VERIFICATION.md))
