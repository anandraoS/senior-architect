# ADR-003: Money as integer minor units (long in Java, bigint in PostgreSQL), INR only

## Status

- Decision status: ACCEPTED for Week 03.
- Evidence status: GENERATED / NOT EXECUTED. That Jackson 3 delivers JSON integers as `Integer`/`Long` and decimals as `Double`/`BigDecimal` (the basis of the strict amount check) is UNVERIFIED (checks C-01, C-04; 17 section 8 items 30 and 57).
- Date: 2026-12-07 (generation date).
- Related: [ADR-004](ADR-004-immutable-ledger-with-balance-projection.md), [ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md), [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md), [ADR-012](ADR-012-reconciliation-as-a-first-class-audit.md).

## Context

### Business context

All amounts are simulated INR. A bank that is off by one paisa is wrong, and rounding differences are exactly the kind of drift a reconciliation must never have to explain. The fixture is fixed: `ACC-A` ("Asha Rao") and `ACC-B` ("Bala Iyer") each hold `1000000` minor units (INR 10,000.00), the standard transfer is `50000` (INR 500.00), the total across the two accounts is `2000000` and never changes (INV-TOTAL).

### Functional requirements

- Add and subtract exactly; compare "enough money" exactly (`balance_minor >= :amount`).
- One representation in Java, SQL, JSON and MongoDB, so that no layer converts.
- Reject non-integral input (`500.9`, `"50000"`) instead of rounding it.
- Amount range 1..100000000 minor units (INR 1,000,000.00) per transfer; balances 0..100000000 in fixtures.

### Non-functional requirements

- No floating point anywhere on the money path.
- Sums over many rows must not overflow or change type silently.
- The representation must survive a JSON round trip through clients that use IEEE doubles.

### Constraints

- INR has two decimal places, so one minor unit is one paisa (1/100 of a rupee). Single currency by specification ([17 section 8 item 19](../17-VERIFICATION.md)): no fees, interest, overdraft or conversion.
- Display formatting (rupees with two decimals) is a client concern and is not implemented.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. `long` minor units in Java, `bigint` in PostgreSQL, JSON integer, `NumberLong` in MongoDB (chosen) | Yes | Exact, fast, one representation, trivially comparable and summable. The unit is implicit (paise), so the field name carries it (`balance_minor`, `amountMinor`). Range 9.22e18 minor units is far beyond the 1e8 per-transfer cap. |
| B. `BigDecimal` in Java, `numeric(19,2)` in PostgreSQL | Yes | Exact and self-describing scale; every layer must agree on scale and rounding mode, JSON numbers become decimals, `equals` versus `compareTo` pitfalls, slower sums. The right choice when scale varies per currency or interest is computed. |
| C. `double` / `float` | No | Binary floating point cannot represent 0.10 exactly; sums drift; the reconciliation would report false mismatches. |
| D. Integer minor units plus a currency column with an exponent table | Yes | The multi-currency generalisation of A (JPY has 0 decimals, KWD has 3). Not needed for INR only; the CHECK `currency = 'INR'` documents the current limit. |
| E. A money library (JSR 354 `MonetaryAmount`) | Yes | Rich types, conversion and rounding; a dependency and a mapping layer for no gain in a single-currency lab. |

Selection criteria, in order: (1) exactness, (2) one representation across SQL, JSON, Java and MongoDB, (3) simplicity of the guard `balance_minor >= :amount`, (4) honest limits.

## Decision

Money is a `long` of minor units (paise) everywhere. `accounts.balance_minor` and `opening_minor`, `transfers.amount_minor` and `ledger_entries.amount_minor` and `balance_after_minor` are `bigint` ([schema.sql](../../src/main/resources/db/schema.sql)). The API uses JSON integers (`balanceMinor`, `amountMinor`); MongoDB stores `NumberLong`-compatible values read through `MongoDocs.num`. The currency is the constant `INR`, enforced by `CHECK (currency = 'INR')` on `accounts`. Amounts are validated by `Ids.transferCommand`: only an `Integer` or `Long` is accepted (the request records declare `amountMinor` as `Object` so the JSON mapper cannot coerce `500.9` to 500 or `"50000"` to 50000), range 1..100000000 (`Ids.MIN_AMOUNT_MINOR`, `Ids.MAX_AMOUNT_MINOR`). The schema repeats the rules as constraints: `amount_minor > 0`, `balance_minor >= 0`, `balance_after_minor >= 0`. SQL sums are cast back to `bigint` in the reconciliation query (`CAST(COALESCE(SUM(...), 0) AS bigint)`) because PostgreSQL's `SUM(bigint)` returns `numeric`.

## Rejected alternatives and reasons

- C: incorrect by construction for money.
- B and E: correct, but they solve variable scale and conversion, which this lab does not have; they would add a decimal-binding layer (and a Jackson 3 decimal question) to a week that is about concurrency.
- D: the planned generalisation, not needed while the currency is a constant.

## Consequences

### Positive

- INV-TOTAL is an integer equation: the sum of all balances equals the sum of opening balances (`2000000` for the default fixture); no tolerance is needed anywhere.
- The funds guard and the debit are one integer comparison in one statement ([ADR-005](ADR-005-conditional-update-and-ordered-locks-by-default.md)).
- A JSON double represents integers exactly up to 2^53 - 1 (about 9.0e15); the largest amount or balance the API accepts is 1e8, so a client that parses numbers as doubles still reads exact values.
- Overflow: 20 accounts of at most 1e8 each sum to at most 2e9, far below the `long` range (about 9.22e18).

### Negative

- The unit is implicit: a client that treats `amountMinor` as rupees is off by a factor of 100. Names carry the unit, the docs state it, nothing in the type system enforces it.
- Fees, interest or pro-rata calculations need a rounding rule (which minor unit gets the remainder) that does not exist here; adding them would break the "ledger pair of equal amounts" shape (INV-PAIRED) unless a fee leg is added.
- A second currency requires a migration (currency exponent, FX, per-currency totals), not a configuration change.
- Strict amount parsing depends on Jackson 3 default number handling (UNVERIFIED); if `USE_BIG_DECIMAL_FOR_FLOATS` or a coercion default differs, 500.9 might arrive as `BigDecimal` (still rejected) or as an `Integer` (which would be accepted wrongly); the test `nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney` is the check.

## Risks and failure modes

- A client sends `5e4` or `50000.0`: depending on the mapper this is a `Double` and is rejected with 400 `invalid_request`; it is never rounded.
- A future code path uses `double` for a percentage fee: the fix is a documented rounding policy and an ADR, not a cast.
- The MongoDB variant stores `int` or `long` depending on the driver value; `MongoDocs.num` reads any `Number` as `long`, so a document written as `Int32` and read as `Int64` is fine, but an accidental `Double` write would pass silently (UNVERIFIED, [ADR-011](ADR-011-mongodb-replica-set-transfer-variant.md)).

## Operational burden

None at run time. Reading the data by hand needs a divide-by-100 in the head: `1000000` is INR 10,000.00.

## Reversibility

LOW once real data exists: moving to `numeric` or to a multi-currency model changes every column, every query in `JdbcSql`, the JSON contract and the reconciliation. HIGH today because the data is throwaway (`scripts/reset.sh --yes`).

## Evidence

- Tests: `TransferContractTest` (`zeroAndNegativeAmountsGive400`, `amountAboveTheMaximumGives400`, `theMaximumAmountPassesValidationAndIsRefusedOnlyForInsufficientFunds`, `missingOrNonNumericAmountGives400`, `nonIntegralOrNonNumericAmountIsRejectedWith400AndMovesNoMoney`, `spendingTheWholeBalanceIsAllowedAndOneMoreMinorUnitIsRefused`); [SchemaConstraintsTest](../../src/test/java/com/senior/pocketbank/SchemaConstraintsTest.java) (`negativeBalanceIsRejectedByTheCheckConstraint`, `zeroAndNegativeTransferAmountsAreRejected`, `accountCurrencyMustBeInr`, `ledgerDirectionAmountAndBalanceAfterAreChecked`); [ReconciliationTest](../../src/test/java/com/senior/pocketbank/ReconciliationTest.java) (exact arithmetic 1000000 + 20000 - 150000 = 870000). PREDICTED to pass, not run.
- Scenarios: S03-01 (balances 950000 and 1050000 after one transfer), S03-02 (total stays 2000000), S03-04 (100000 funds, 30 transfers of 50000: exactly 2 commit).
- Pending checks: C-04 (JSON output shapes, `long` as number).

## Migration trigger

Reconsider if: a second currency, a fee or an interest calculation is required (then introduce an exponent table or `numeric`, plus a rounding-policy ADR and ledger legs for fees); an external client needs decimal strings; amounts above 2^53 - 1 minor units are possible (JSON doubles would lose precision, so move amounts to strings).

## Links

- [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-01, D-04), [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md)
- Known limitations: [17 section 8 item 19](../17-VERIFICATION.md), [item 30](../17-VERIFICATION.md), [item 57](../17-VERIFICATION.md)
