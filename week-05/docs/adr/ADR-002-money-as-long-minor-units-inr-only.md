# ADR-002: Money as `long` minor units, INR only

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The fee, amount-validation and refund-arithmetic tests are PREDICTED to pass, not run. Limit: 17 section 8 item 5 (one currency, one capture; OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-java-21-boot-4-mvc-single-module-in-memory.md), [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md), [ADR-005](ADR-005-adapter-per-vendor-with-template-method.md), [ADR-009](ADR-009-builder-for-immutable-requests.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md).

## Context

### Business context

A payment gateway moves money; the cheapest bug to ship is a rounding bug. A shopper pays order O1 for INR 999.00. The gateway charges a provider fee (CardCo 2 percent, Walletly 1 percent, ZenPay a flat INR 10, UpiNet nothing), compares the paid amount with the order total, and refunds part or all of a payment. Three arithmetic questions must have one answer everywhere: how an amount is represented, how a fee is rounded, and how a refund total is compared with the captured amount.

### Functional requirements

- Orders: O1 = 99900, O2 = 250000, O3 = 4950 minor units of INR (1 INR = 100 minor units), all INR (`OrderCatalog`).
- A payment request is valid only when `amount` is an integer from 1 to 10000000 (INR 100000.00), `currency` is `INR` (else 400 `invalid_currency`) and `amount` equals the order total (else 422 `amount_mismatch`).
- Fee at creation: `feeFor(amount)` of the first routing candidate; integer arithmetic, rounded down; a fee must be reproducible to the minor unit (CardCo 2 percent of 99900 = 1998, Walletly 1 percent = 999, ZenPay flat 1000, UpiNet 0).
- Refunds: amount integer at least 1 (400 `invalid_refund_amount`), never above `amount - refundedAmount` (422 `refund_exceeds_captured`); the refund that reaches the captured amount moves the payment to REFUNDED.
- Every vendor receives the amount in its own field and name ([ADR-005](ADR-005-adapter-per-vendor-with-template-method.md)).

### Non-functional requirements

- No floating point anywhere in a money path; no locale-dependent formatting of a value that is compared or asserted (`Locale.ROOT` in `PercentFee.description()` and `PaymentStore` id formatting).
- Overflow must be impossible or loud: the largest product is `10000000 * 10000 = 10^11`, far below `Long.MAX_VALUE`, and `PercentFee` still multiplies with `Math.multiplyExact`.
- The JSON number must survive any client: amounts up to 10^7 are exact in an IEEE double (2^53 is about 9 x 10^15), so even a JavaScript client cannot corrupt them.

### Constraints

- One currency (item 5): no multi-currency, no currency exponent table, no conversion, no authorisation-then-capture.
- No extra library: no JSR-354 Money API, no Joda-Money.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. `long` in minor units plus a `String currency` next to it (chosen) | Yes | Exact, fast, trivially comparable (`amount != order.amount()`), serialises as a JSON integer, and is how most payment APIs express amounts. Weakness: the pair travels as two primitives (primitive obsession) and the exponent 2 is an unwritten convention. |
| B. `BigDecimal` in major units (`999.00`) | Yes | Exact if used with `String` constructors and an explicit `RoundingMode`; every comparison needs `compareTo`, not `equals` (`999.0` versus `999.00`), and JSON would carry a decimal that a client may parse as a double. More ceremony for no extra safety in a one-currency lab. |
| C. `double` | No | `0.1 + 0.2 != 0.3`; a 2 percent fee on 999.00 could differ by a paisa between two code paths. Rejected outright. |
| D. `int` minor units | Yes | Enough for INR 21,474,836.47 and half the memory; one multiplication by basis points (`amount * 10000`) overflows an `int` above 214748 minor units (INR 2,147.48), so even order O2 (250000) would overflow, while `MAX_AMOUNT * 10000 = 10^11` fits a `long`. A silent overflow in a fee is the exact bug to avoid. |
| E. A `Money(long minor, Currency c)` value class with arithmetic | Yes | The right production shape the moment a second currency appears (it can refuse `INR + JPY`). Here it would add a type to every record, port and test for one currency. Deferred. |
| F. Amount as a decimal string on the wire | Yes | Avoids float parsing, but a string where the contract says "integer minor units" invites `"99900"` versus `99900` ambiguity; the strict reader rejects the string on purpose. |

Selection criteria, in order: (1) exactness and a reproducible fee, (2) loud failure instead of silent overflow, (3) a contract a client cannot misread, (4) least code for the lab, (5) a clear path to E.

## Decision

Option A.

- `Order(String orderId, long amount, String currency)`, `Payment.amount()` (long), `PaymentRequest(... long amount ...)`, `ProviderCharge(... long amount, String currency ...)`, `ProviderRefund(... long amount)`, `PaymentView.amount` (long). The same unit and the same name (`amount`) in the gateway's own vocabulary, in the API and in the port.
- Range: `RequestValidation.MIN_AMOUNT = 1`, `MAX_AMOUNT = 10_000_000`; `PaymentRequest.Builder.build()` and `RequestValidation.requireAmountInRange` use the same text `amount must be between 1 and 10000000` (400 `invalid_request`). The range check runs before the method check; equality with the order total runs next (`PaymentService.validate`).
- Wire: `BodyReader.requiredInteger` accepts only a JSON integer that fits a `long` (`isIntegralNumber()` and `canConvertToLong()`), so `"99900"`, `99900.5`, `null` and `99900000000000000000000` are all 400 `invalid_request`; a refund amount that is an integer below 1 is 400 `invalid_refund_amount`.
- Fees ([ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md)): `FlatFee(long minor)` and `PercentFee(int basisPoints)` with `Math.multiplyExact(amount, basisPoints) / 10_000` (integer division rounds toward zero, so down for positive amounts); `basisPoints` is limited to 0..10000. `PercentFee.description()` formats with `Locale.ROOT` ("2.00 percent of the amount").
- Refunds: `Payment.refundable()`, `Payment.addRefund` compares `refundAmount > amount - refundedAmount` and applies `REFUND_FULL` exactly when `total == amount`, all under one monitor, so two concurrent refunds cannot exceed the captured amount together.
- Vendors: each adaptee names the same quantity differently (`CardCoRequest.amountMinor`, `WalletDebit.amountMinor`, `UpiCollectRequest.amountMinor`, `ZenPayOrder.amountInPaise`); in the simulators all are minor units, so the adapters copy the number. A real vendor that wants major units or a decimal string would be converted inside its adapter and nowhere else (ASSUMPTION: no real vendor is simulated).
- The legacy baseline repeats the arithmetic inline (`fee = amount * 200 / 10000`, `amount * 100 / 10000`); the same formula, copied three times, is part of the lesson ([ADR-015](ADR-015-coupled-legacy-baseline-kept-lab-only.md)).

Worked examples (arithmetic computed from the formulas above, not measured):

| Order | Amount | CardCo (200 bp) | Walletly (100 bp) | ZenPay (flat) | UpiNet (flat 0) |
|---|---|---|---|---|---|
| O1 | 99900 | 1998 | 999 | 1000 | 0 |
| O2 | 250000 | 5000 | 2500 | 1000 | 0 |
| O3 | 4950 | 99 | 49 (49.5 rounded down) | 1000 | 0 |

## Rejected alternatives and reasons

- B: right for a system that must display and parse decimal prices; the boundary conversion (`BigDecimal` to minor units with an explicit rounding mode) belongs in a price service, not in a payment gateway that receives a settled total.
- C: never right for money.
- D: right only if no intermediate product can exceed `int`; the fee multiplication does.
- E: right as soon as a second currency or a per-currency exponent appears (JPY has 0 minor digits, KWD has 3). It is the migration target, not a Week 05 need.
- F: ambiguous contract; the strict reader already rejects every non-integer.

## Consequences

### Positive

- One representation from HTTP body to vendor request: no conversion, no rounding drift. The fee column above is reproducible by hand.
- `amount != order.amount()` is a plain `long` comparison; `amount_mismatch` cannot be defeated by `999.0` versus `999.00`.
- JSON `amount` is an integer a client cannot misparse; the strict reader makes every other shape a 400 before any side effect.
- Overflow cannot occur within the range; `multiplyExact` would throw if the range were ever widened carelessly.

### Negative

- `long amount` and `String currency` travel as a pair through `Order`, `Payment`, `ProviderCharge` and the views; nothing stops a future change from passing an amount with the wrong currency (item 5).
- The minor-unit exponent 2 is a convention written in documents and in `OrderCatalog` comments, not in a type; a second currency would need an exponent table.
- Rounding down means a fee is never above the exact value: the provider could bill more than the gateway computes (the fee is informational in `PaymentView.fee`; no ledger settles it).
- The recorded `fee` is the first routing candidate's fee at creation and is not updated after a failover (documented simplification in `PaymentService.validate`).

## Risks and failure modes

- A new `FeePolicy` that uses `double` or `Math.round` silently breaks the contract; `FeePolicyTest` pins the three existing values and `percentFeeRoundsDown`, but a new policy needs its own table test (see [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md)).
- A client that sends `amount` as a decimal gets 400 `invalid_request` with a message naming the field; an integrator who "fixes" it by sending a string gets the same 400. Intentional.
- Someone widens `MAX_AMOUNT` beyond `Long.MAX_VALUE / 10000` (about 9.2 x 10^14) and `multiplyExact` starts throwing `ArithmeticException`, which `PaymentService.pay` would turn into 500 `internal_error`; the range constant and the policy must change together.
- The refund path trusts the provider's APPROVED answer for the amount asked; reconciliation checks only whether money moved, not the refunded total (item 9).

## Operational burden

None. There is no currency configuration; the only knobs are the constants in `RequestValidation` and `PaymentRequest`.

## Reversibility

MEDIUM. Introducing a `Money` type (option E) touches every record that carries `amount` and `currency` (`Order`, `PaymentRequest`, `ProviderCharge`, `ProviderRefund`, the views) and the adapters, but not the state machine, the idempotency registry or the observers. The wire format could stay an integer plus a currency code, so partners are not affected if the JSON is unchanged.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `FeePolicyTest` (6: `twoPercentOfOrderO1IsNineteenNinetyEight`, `onePercentOfOrderO1IsNineNinetyNine`, `percentFeeRoundsDown`, `flatFeeIgnoresTheAmount`, `invalidParametersAreRejected`, `descriptionsAreHumanReadable`), `PaymentRequestTest` (8: `amountBelowOneIsRejected`, `amountAboveTenMillionIsRejected`, `amountBoundariesAreAccepted`), `DomainBasicsTest.orderCatalogHoldsTheThreeFixtureOrders`, `ProviderChargeTest.builderRejectsANonPositiveAmount`, `PaymentValidationTest.eachValidationCodeIsRaisedWithItsStatus` and `whenSeveralThingsAreWrongTheDocumentedOrderDecidesWhichCodeWins`, `PaymentRefundTest` (`partialThenRemainderEndsRefundedAndRefundableIsZero`, `overRefundIsRejectedWith422AndChangesNothing`, `cumulativeOverRefundIsRejected`, `amountBelowOneIsRejectedWith400`, `concurrentRefundsNeverExceedTheCapturedAmount`), `InputHardeningTest.wrongShapesUnknownPropertiesAndWrongTypesAreInvalidRequest` (string, decimal, overflowing and null amounts), `RefundApiTest`, `LegacyPaymentProcessorTest` (the inline legacy fees: 1998 for the card, 999 for the wallet, 0 for UPI, and 0 for an amount of 5 because `5 * 200 / 10000` rounds down).
- Scenarios: S05-02 (fees 1998, 0, 999 for card, UPI, wallet on O1), S05-08 (refund 30000 then 69900 gives REFUNDED, a further refund is 409, over-refund is 422, amount 0 is 400), S05-12 (amount mismatch and wrong-type bodies with exact error codes), S05-06 (legacy cumulative over-refund is a lesson of the baseline).
- Checks pending: C-02 (Jackson 3 strict reader: whether an integer overflowing `long` is reported by `canConvertToLong()` as predicted) in [17-VERIFICATION](../17-VERIFICATION.md) section 4.
- No fee total or settlement was reconciled with any real system; none is claimed.

## Migration trigger

Reconsider if: a second currency is accepted (introduce `Money` with a per-currency exponent and reject mixed arithmetic); a vendor needs a decimal or major-unit amount (convert in that adapter only); authorisation-then-capture or partial capture is added (a separate captured amount per payment, item 5); amounts above INR 100000.00 are needed (change `MAX_AMOUNT` and re-check `multiplyExact`); fees need tax or tiered schedules (a new `FeePolicy` with a table test).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../07-CONFIGURATION.md](../07-CONFIGURATION.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../12-SECURITY.md](../12-SECURITY.md)
- Known limitations: [17 section 8 item 5](../17-VERIFICATION.md), [item 9](../17-VERIFICATION.md), [item 6](../17-VERIFICATION.md)
