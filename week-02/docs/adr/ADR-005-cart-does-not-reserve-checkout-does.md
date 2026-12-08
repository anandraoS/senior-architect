# ADR-005: The cart does not reserve stock; checkout does

## Status

- Decision status: ACCEPTED for Week 02.
- Evidence status: GENERATED / NOT EXECUTED. Tests and scenarios encode the intent; none has been run.
- Date: 2026-12-07 (generation date).
- Related: [ADR-003](ADR-003-atomic-conditional-update.md), [ADR-004](ADR-004-idempotency-key-with-unique-constraint.md), [ADR-006](ADR-006-expiry-by-guarded-updates-with-injected-clock.md), [ADR-015](ADR-015-payment-simulated-outside-the-transaction.md).

## Context

### Business context

In a flash sale many more shoppers browse and fill carts than there are phones. If a cart held stock, the first three people to click "add" would lock out everyone, including people who never intend to pay, and a script could hoard the whole drop by filling carts. If nothing held stock until payment, a shopper could enter card details for a phone that no longer exists. The business wants a clear moment at which a phone is promised to one person for a limited time.

### Functional requirements

- `PUT /carts/{shopperId}/items/{sku}` with `{"qty":1}` or `{"qty":2}` is an upsert that never touches `inventory` (200 `{"shopperId","sku","qty"}`).
- All ten shoppers can fill their carts although stock is 3 (S02-01: `carts_ok` is 10).
- `POST /checkout/{shopperId}/reserve` is the first point where `inventory.available` changes; exactly three of ten succeed.
- A reservation lasts `phonerush.reservation.ttl-seconds` (default 120) and is released by expiry (ADR-006) unless confirmed.
- An empty cart gives 404 `cart_empty` and touches nothing; a shopper holds at most one active reservation per SKU.

### Non-functional requirements

- Cart traffic is cheap and bursty; it must not consume the protected checkout capacity (cart work uses the `read` admission lane, ADR-010).
- No stock mutation on the cart path, so the cart path cannot break `INV-STOCK`.

### Constraints

- One SKU (`PHONE-001`), cart quantity limited to 1 or 2 by a CHECK constraint, one cart line per shopper in this lab; multi-line carts are refused at checkout with 400 (`CartLines.single`) ([17 section 8 item 31](../17-VERIFICATION.md)).
- The cart stores no price; the product price is read from `products` at display time.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. Cart is intent only; checkout reserves with a time-limited hold; payment confirms (chosen) | Yes | Stock moves only on the correctness-critical path; a TTL bounds hoarding; matches the three-state model RESERVED, CONFIRMED, EXPIRED. |
| B. Reserve on add-to-cart (cart hold with TTL) | Yes | Gives the shopper certainty early, which some retailers choose; but in a flash sale it hands the drop to the fastest clickers and bots, forces expiry traffic at cart scale, and mixes browsing with a correctness-critical write. |
| C. Reserve only at payment time (decrement on confirm) | Yes | Shortest hold, no expiry worker; but shoppers can pay and then fail, so a failed capture or an oversold unit must be refunded, and the payment provider call would sit inside or beside the decision. |
| D. Soft reservation plus oversell tolerance (sell more than stock, back-order) | Yes, for some businesses | A different business model (pre-order); contradicts the stated invariant of never promising a phone that does not exist. |
| E. Queue or waiting room in front of cart and checkout | Yes, later | Appropriate for very large drops; belongs to the admission and queue weeks, not to the first concurrency week. |

Selection criteria: protects `INV-STOCK`, bounds hoarding, keeps the money path small, lets the demonstration show ten successful intents and three successful reservations.

## Decision

The cart is a plain table `carts (shopper_id, sku, qty, updated_at)` with primary key `(shopper_id, sku)`, written with an upsert that never reads or writes `inventory`. Reservation happens in `AtomicCheckoutStrategy` (conditional decrement, reservation row with `expires_at = now + ttl`). Payment (simulated, ADR-015) happens after reservation and confirms before the deadline. Reservations that are not confirmed are released by the guarded sweep (ADR-006).

## Rejected alternatives and reasons

- B: turns the cart into a hoarding tool and puts the stock hot row on the browse path. A normal retail site with abundant stock may reasonably choose B; the flash-sale constraint (scarcity, adversarial traffic) argues against it here.
- C: late failure after the customer has paid is the worst customer experience and complicates the transaction boundary.
- D, E: different business model or a later architecture.

## Consequences

### Positive

- The carts-versus-stock asymmetry is visible: `carts_ok=10`, `reserved=3`, `out_of_stock=7` in `FlashSaleClient` output (PREDICTED).
- Cart operations cannot corrupt stock; a bug in the cart code is at worst a wrong quantity.
- The expiry worker deals with reservations (at most one per shopper and SKU), not with carts.

### Negative

- Shoppers learn about unavailability only at checkout; the product page shows `available`, which can already be stale when they click (reads are uncached and not locked).
- A cart can outlive stock; the line stays, and checkout fails with 409 `out_of_stock` (cart is not cleared on failure or success, a deliberate simplicity).
- The 120 second hold still allows short-term hoarding by a client that reserves and never pays; mitigations (per-shopper limit, one active reservation per SKU) exist, rate limiting does not ([17 section 8 item 17](../17-VERIFICATION.md)).

## Risks and failure modes

- Quantity-2 cart with one unit left: conditional update affects zero rows, 409 `out_of_stock`, stock unchanged (AtomicCheckoutTest).
- Stale cart after a fixture reset: carts are deleted by `POST /admin/fixture/reset` for this schema only.
- Unknown SKU in a cart put: 404 `unknown_sku` (the product existence check runs before the upsert).
- Price drift: the reservation stores no price, and there is no payments table ([17 section 8 item 31](../17-VERIFICATION.md)); a real shop would snapshot the price at reservation.

## Operational burden

Low. The cart table is small and carries no invariants beyond the CHECK constraints.

## Reversibility

MEDIUM-HIGH. Moving the reservation to add-to-cart means calling the same `CheckoutStrategy` from the cart path and revisiting the TTL; the schema already supports it. Moving to a decrement-on-confirm model removes the hold and the expiry worker but changes the customer promise.

## Evidence

- Tests: AtomicCheckoutTest (`tenShoppersAndStockThreeGive...`, `anEmptyCartGives404CartEmpty...`, `aCartLineOfTwoWhenOnlyOneUnitExists...`, `tenShoppersWithQuantityTwoCarts...`), SchemaConstraintsTest (`cartQuantityZeroIsRejected`, `cartQuantityThreeIsRejectedButOneAndTwoAreAccepted`), PhoneRushApiTest (cart bounds, unknown SKU, empty cart). PREDICTED, not run.
- Scenario S02-01 (ten carts, ten concurrent reserves). No dedicated check ID.

## Migration trigger

Revisit when: scarcity is lower and shoppers expect certainty at add-to-cart (then option B with a short TTL); bot hoarding becomes visible in `stock_events` (then add rate limits or a queue, option E); multi-SKU carts arrive (then ordered locking and a cart-level reservation model); a payments table with price snapshots is introduced.

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-19 admission model)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../21-MIGRATION-AND-EVOLUTION.md](../21-MIGRATION-AND-EVOLUTION.md)
- Known limitations: 17 section 8 items 17, 31 ([17-VERIFICATION.md](../17-VERIFICATION.md))
