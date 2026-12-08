# ADR-015: Payment is simulated and runs outside any database transaction

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The confirm tests encode the intent; none has run. Every monetary value is simulated (INR minor units, fictional).
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-atomic-conditional-update.md), [ADR-004](ADR-004-idempotency-key-with-unique-constraint.md), [ADR-006](ADR-006-expiry-by-guarded-updates-with-injected-clock.md), [ADR-008](ADR-008-hikaricp-sizing-and-bounded-timeouts.md), [ADR-010](ADR-010-bounded-admission-lanes.md).

## Context

### Business context

After reserving a phone the shopper pays. A real payment provider takes hundreds of milliseconds to seconds and can fail or hang. The shop must not let a slow provider hold database connections (and therefore stop other shoppers), and must not take or keep stock for a payment that failed.

### Functional requirements

- `POST /reservations/{id}/confirm` with body `{"paymentMethod":"SIMULATED_OK"}`: 200 CONFIRMED (`replayed:true` when already confirmed).
- `SIMULATED_DECLINE`: 402 `payment_declined`, reservation state unchanged.
- Unknown or missing method: 400 `invalid_request`. Unknown reservation: 404. Expired or past deadline: 409 `reservation_expired`.
- `payment_ref` is `SIM-` plus the first eight characters of the reservation id: deterministic, so a retried confirm yields the same reference.

### Non-functional requirements

- No database connection is held while "calling the provider": hold time W of any transaction must exclude external waits (Little's Law, ADR-008).
- No real card data, no network call, no secret: the provider is a pure function (`SimulatedPayment.authorise`).
- The decision to confirm must still be race-free against expiry (ADR-006).

### Constraints

- No payments table, no outbox, no notifications in Week 02 ([17 section 8 item 31](../17-VERIFICATION.md)); those are later weeks (events and sagas).
- `ConfirmService` runs inside the `checkout` admission lane (holds a permit, not a connection).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Reserve in one short transaction; call the (simulated) provider with no transaction open; confirm with a guarded UPDATE in a second short statement (chosen) | Yes | Connections are held only for milliseconds; failure of payment needs no rollback because nothing was committed on its behalf; the guarded update decides the race with expiry. |
| B. Call the provider inside the reservation transaction | Yes, but dangerous | Simplest control flow, but holds a connection and the inventory row lock for the provider's latency: with pool 10 and a 300 ms call the ceiling is about 33 transactions per second (ASSUMPTION, ILLUSTRATIVE) and a hung provider freezes stock. |
| C. Pay first, then reserve | Yes | Avoids holding stock during payment; but the shopper can pay for a phone that is gone, requiring refunds. |
| D. Two-phase commit across database and provider | No | Providers do not take part in XA; complexity and blocking failure modes. |
| E. Saga with outbox and asynchronous provider callbacks | Yes, later | The production pattern for real providers (idempotent provider calls, webhooks, reconciliation); needs a broker or outbox (later weeks). |
| F. Authorise inside the reservation, capture later | Yes | A real-world split of authorise and capture; needs provider state and voids; later weeks. |

Selection criteria: connection hold time, honest failure semantics, race-freedom with expiry, scope.

## Decision

Option A. `ConfirmService.doConfirm` does: (1) a short read of the reservation (404 if absent); (2) `SimulatedPayment.authorise` with no transaction open (pure code, no I/O); (3) one guarded UPDATE `status='CONFIRMED' ... WHERE id=:id AND status='RESERVED' AND expires_at > :now` (clock from `ClockConfig`); (4) if zero rows changed, re-read: CONFIRMED means a replay, otherwise 409 `reservation_expired`. The reserve path (`AtomicCheckoutStrategy`) contains no payment step.

## Rejected alternatives and reasons

- B: the classic way to exhaust a pool; the lab teaches the opposite.
- C: shifts the failure to money; refunds are costlier than a released reservation.
- D: unavailable in practice. E, F: correct next steps, out of scope.

## Consequences

### Positive

- Hold time W for the reserve transaction contains only SQL; the pool bound N / W stays high.
- A decline leaves state untouched: the shopper may retry with another method until the deadline (PhoneRushApiTest `aDeclinedPaymentGives402AndLeavesTheReservationUnchanged`).
- Confirm and expiry cannot both win (ExpiryTest: exact-deadline and just-before-deadline races).
- Replays are safe: confirming twice returns 200 with `replayed:true`.

### Negative

- Gap between authorise and confirm: with a real provider, a payment could be authorised and then the guarded update could lose to expiry, giving 409 `reservation_expired` for a shopper who has been charged or authorised. A real system must void or refund; the simulation has nothing to void. The code makes this slightly wider than necessary: step (1) only checks existence, not status, so `authorise` also runs for a reservation that is already EXPIRED (a simulated decline still wins over 409 in that case). This is a modelled hazard, not solved.
- `SimulatedPayment` is instantaneous, so the lab cannot show a slow provider; a real call inside the lane would hold a checkout permit for its latency and need its own timeout and lane.
- No payment record: nothing proves what was authorised ([17 section 8 item 31](../17-VERIFICATION.md)).
- The deterministic reference is a convenience; real references come from the provider and need an idempotency key to the provider.

## Risks and failure modes

- A future contributor wraps `ConfirmService` in a transaction annotation "for safety" and thereby reintroduces connection holding; the unit of work is intentionally two statements.
- Provider timeout with unknown outcome (not simulated): the confirm must be retried with the same provider idempotency key and reconciled; documented as a next-week topic.
- Stale read in step (1): the reservation could expire between steps; the guarded update in step (3) is the arbiter.
- Lane permits held during a slow real provider: if the provider's p99 is seconds, the 4-permit checkout lane drains and reserve starts to shed; payment would need its own lane (ADR-010).

## Operational burden

Low in the lab. In production: provider timeouts, retries with idempotency keys, webhook handling, daily reconciliation, refunds and voids.

## Reversibility

HIGH. The simulated payment is one static method; replacing it with an adapter keeps the call position. Moving payment into a saga is a larger change but the guarded confirm remains the final step.

## Evidence

- Tests: PhoneRushApiTest (`confirmingWithSimulatedOkGives200ConfirmedAndAReplayIsMarkedReplayed`, `aDeclinedPaymentGives402...`, `confirmWithAnUnknownMethodOrNoMethodGives400`, `confirmingARandomUuidGives404AndANonUuidGives400`), ExpiryTest (confirm after sweep, confirm after deadline, race tests). PREDICTED, not run.
- Scenario S02-04 (confirm versus expire is mutually exclusive). The "authorised but expired" hazard has no scenario: pending experiment, no check ID.

## Migration trigger

Replace the simulation when a real provider is integrated: add provider idempotency keys, a payments table with price snapshot, void-on-expiry, asynchronous confirmation (webhook or outbox) and a payment lane or timeout. Reconsider the confirm position if the provider needs to authorise before stock is held.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-16 distributed workflow), [../../../00-foundation/CAPACITY_MODEL.md](../../../00-foundation/CAPACITY_MODEL.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitation: 17 section 8 item 31 ([17-VERIFICATION.md](../17-VERIFICATION.md))
