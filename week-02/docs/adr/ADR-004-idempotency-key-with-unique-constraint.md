# ADR-004: Idempotency key enforced by a unique constraint on the reservation row, with replay semantics

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. The concurrent-replay behaviour (including the fix recorded as 17 section 8 item 2) was reviewed statically and has never run.
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-atomic-conditional-update.md), [ADR-005](ADR-005-cart-does-not-reserve-checkout-does.md), [ADR-006](ADR-006-expiry-by-guarded-updates-with-injected-clock.md), [ADR-015](ADR-015-payment-simulated-outside-the-transaction.md).

## Context

### Business context

Shoppers on flaky mobile networks press the button twice, browsers retry, gateways retry on timeout. A retry must never take a second phone from the pool. The client therefore sends an `Idempotency-Key` header with `POST /checkout/{shopperId}/reserve`; the same key means "the same attempt".

### Functional requirements

- Header `Idempotency-Key`, 8 to 64 characters of `[A-Za-z0-9_-]`; otherwise 400 `invalid_request`.
- Known key from the same shopper: 200 with `replayed:true` and the original reservation; first use: 201 with `replayed:false`.
- Known key from a different shopper: 422 `idempotency_key_reused`, stock untouched.
- Concurrent requests with the same key: one decrement, one reservation, the others replay.
- A second attempt by the same shopper with a NEW key while a reservation is active: 409 `already_reserved` (partial unique index, not the key).

### Non-functional requirements

- Correct under concurrency without a lock outside the database.
- No second store to keep consistent; the replay must see the same row the business logic wrote.
- Bounded server work for a replay (one indexed read).

### Constraints

- Schema: `reservations.idempotency_key text NOT NULL UNIQUE`; `reservations_one_active_per_shopper` partial unique index over `(shopper_id, sku) WHERE status IN ('RESERVED','CONFIRMED')`.
- READ COMMITTED: a statement issued after a lock wait sees rows committed in the meantime.
- Stock must be returned if the insert fails (single transaction, ADR-003).

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Unique constraint on `idempotency_key` in the `reservations` table; catch the duplicate, roll back, re-read, replay (chosen) | Yes | One source of truth; the database arbitrates races; the rollback returns the unit automatically; no new table, no TTL machinery. |
| B. Separate `idempotency_keys` table storing the response snapshot and request fingerprint, with retention | Yes | The industry-standard shape for payment APIs: detects a key reused with a different payload and can replay the exact bytes. More schema, a retention job, and a second write in the same transaction. |
| C. Redis `SET NX` with expiry before the transaction | Yes | Fast; but a second system that can disagree with the database (key set, transaction failed), and Redis is a later week. |
| D. No key; rely on the partial unique index per shopper | Partly | Prevents a second active reservation but cannot distinguish "retry of the same attempt" from "a new attempt after expiry", and a lost response yields 409 instead of the original reservation. |
| E. Client-side de-duplication only | No | A server cannot trust it. |
| F. Reject a duplicate key with 409 instead of replaying | Yes | Simpler contract; but the retrying client cannot learn the outcome of its first attempt, which is the point of retrying. |

Selection criteria: arbitration by the database, atomicity with the stock change, contract usefulness to a retrying client, extra moving parts.

## Decision

Option A. Replay semantics, exactly as implemented by `AtomicCheckoutStrategy` and `CheckoutController`:

1. First step in the transaction: `findByKey`. Present and same shopper: replay (HTTP 200, `replayed:true`). Present and different shopper: 422.
2. Not present: cart line, conditional decrement, insert, event (ADR-003). The insert is where the unique constraint arbitrates a race: a `DuplicateKeyException` aborts the transaction (the unit returns with the rollback), then the key is re-read: found means a concurrent request won, so replay (or 422 for a different shopper); not found means the per-shopper partial index fired, so 409 `already_reserved`.
3. A failed decrement does NOT immediately mean out of stock: the conditional `UPDATE` waited for the row lock, so a concurrent request with the same key may have just taken the last unit and committed. The key is re-read first; a hit replays, a miss is 409 `out_of_stock`. This is [17 section 8 item 2](../17-VERIFICATION.md) (FIXED statically, unverified).
4. Replay of a reservation that has since EXPIRED returns 200 with `replayed:true` and `status: EXPIRED` ([17 section 8 item 24](../17-VERIFICATION.md), OPEN, a documented design choice): the key identifies the attempt and the attempt's current state is reported honestly. The shopper starts a new attempt with a NEW key, which the partial index permits because EXPIRED rows are outside it.
5. Keys are global across shoppers, never expire, and are not tied to a request fingerprint: the reserve request has no body, and a replay ignores any change to the cart since the first attempt.

## Rejected alternatives and reasons

- B: right when a payload exists and keys must be retained for days; here it would add a table and a retention job to a body-less request. Listed as the evolution path.
- C: second source of truth; deferred to caching weeks.
- D: loses the original outcome on retry.
- F: unhelpful to the retrying client.
- Replaying EXPIRED as a fresh attempt (auto-reserve again) was rejected: a retry must never create new business effects.

## Consequences

### Positive

- Duplicate and concurrent requests cannot decrement twice (PREDICTED); `AtomicCheckoutTest` covers sequential replay, six concurrent threads (one reservation, five replays), cross-shopper reuse, and two shoppers racing for one key.
- Replay costs one indexed read; no extra table.
- The contract distinguishes a retry (same key), a conflict (new key while active), and key misuse (422).

### Negative

- A replay can return an EXPIRED reservation, which a naive client might treat as success; clients must read `status`.
- Keys are retained forever with their reservation row; the table grows (retention is out of scope; the lab resets fixtures).
- Same key with a changed cart silently replays the first outcome; there is no fingerprint comparison.
- Because keys are global, a guessable key could collide with another shopper's key and produce 422; keys should be random, and the `--key-mode` options of `FlashSaleClient` (unique, same, per-shopper) exist precisely to exercise these collisions.

## Risks and failure modes

- The unsafe baseline shows the failure the design avoids: a duplicate key fails at the INSERT after the stock was already written, so the stock can be decremented twice depending on the interleaving ([17 section 8 item 25](../17-VERIFICATION.md)).
- Deadlock between the expiry sweep and a same-shopper re-checkout ([17 section 8 item 18](../17-VERIFICATION.md)) can abort a checkout; it is mapped to 503 and the client retries with the same key, which is safe.
- A duplicate-key error whose cause is neither constraint would be misreported as `already_reserved`; the schema has no other unique constraint on this table except the primary key (UUID generated server-side).

## Operational burden

Low. Support questions ("I was told EXPIRED") are answered from the reservation row and `stock_events`.

## Reversibility

MEDIUM. Moving to option B means a migration that copies keys out of `reservations` and a contract change if payload fingerprints are introduced; clients keep sending the same header.

## Evidence

- Tests: AtomicCheckoutTest (`sameKeyReplayedSequentially...`, `sameKeySubmittedBySixThreads...`, `sameKeyFromADifferentShopper...`, `sameKeyFromTwoShoppersAtTheSameTime...`, `secondReserveByTheSameShopperWithANewKey...`), UnsafeCheckoutTest (`aDuplicateKeyDecrementsTheStockTwiceInTheBaseline...`, `theAtomicStrategyLeavesTwoUnitsWhenTheSameKeyArrivesTwiceAtOnce`), SchemaConstraintsTest (`duplicateIdempotencyKeyIsRejectedAsDuplicateKey`, partial index tests), PhoneRushApiTest (200 versus 201, 422, 400 for malformed keys), ExpiryTest (`anExpiredReservationFreesTheShopperToReserveAgain`). PREDICTED, not run.
- Scenario S02-02 (sequential and concurrent duplicates, cross-shopper 422). The replay of an expired reservation (item 24) has no dedicated test: pending experiment, see [../10-TESTING.md](../10-TESTING.md).

## Migration trigger

Reverse or extend when: a request body is introduced (then add a fingerprint, option B); keys must survive longer than reservations are kept; multiple replicas or services issue keys against different stores; or an audit demands retention rules for keys.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (idempotency key pattern), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-04)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../13-QUESTIONS.md](../13-QUESTIONS.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: 17 section 8 items 2, 18, 24, 25 ([17-VERIFICATION.md](../17-VERIFICATION.md))
