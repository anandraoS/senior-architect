# ADR-002: Money as `long` minor units, INR only, the same in all four variants

## Status

- Decision status: ACCEPTED for Week 06.
- Evidence status: GENERATED / NOT EXECUTED. The amount, boundary and negative-balance tests named below are PREDICTED to pass, not run. Limits: 17 section 8 items 11 and 18 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md), [ADR-004](ADR-004-clean-architecture-variant.md), [ADR-005](ADR-005-hexagonal-variant-ports-and-adapters.md), [ADR-006](ADR-006-onion-variant.md), [ADR-008](ADR-008-persistence-adapters-memory-and-jdbc-with-ordered-locking.md), [ADR-012](ADR-012-idempotency-fingerprint-and-replay.md), [ADR-013](ADR-013-error-mapping-parity-and-strict-json.md).

## Context

### Business context

Asha Rao (`ACC-A`) and Bala Iyer (`ACC-B`) start with INR 1,000.00 each. A standard transfer is INR 100.00, so the balances become INR 900.00 and INR 1,100.00 and the bank still holds INR 2,000.00. The same arithmetic must give the same answer in four different architectures, otherwise a difference in a response would be blamed on the architecture when it was a rounding or parsing choice. Money is therefore the one thing that is deliberately NOT varied between layered, clean, hexagonal and onion.

### Functional requirements

- Fixture: `ACC-A` 100000 and `ACC-B` 100000 minor units, total 200000 (1 INR = 100 minor units), currency constant `INR`. Standard transfer 10000, result 90000 and 110000.
- Valid transfer amount 1..100000000 inclusive (INR 0.01 to INR 1,000,000.00). Below 1 or above 100000000 answers 422 `invalid_amount`.
- A transfer of EXACTLY the balance succeeds (balance after 0); one unit more answers 422 `insufficient_funds`.
- On the wire the amount is a JSON integer. A fraction, an exponent, a string, `null` or a number beyond the `long` range answers 400 `invalid_request` (not 422).
- The amount range is judged before the same-account rule and before any account lookup, in every variant (the order of checks is part of the contract, [ADR-013](ADR-013-error-mapping-parity-and-strict-json.md)).
- The audit invariant `opening + credits - debits == balance` and `totalMinor == openingTotalMinor` (200000) must hold exactly.

### Non-functional requirements

- No floating point in any money path; no locale-dependent formatting of a value that is compared.
- Overflow must be impossible or loud.
- The representation must be identical in the HTTP body, the Java model of every variant and the database, so the four persistence adapters and the memory adapters store the same number.

### Constraints

- One currency; no conversion table, no currency exponent table, no multi-currency account.
- No money library (no JSR-354, no Joda-Money); no JPA, so no `BigDecimal` column mapping layer.
- Deliberately thin model (17 section 8 item 11): the richer models of clean, hexagonal and onion are the point of the week, but they are still thin.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. `long` minor units plus the constant currency `INR` (chosen) | Yes | Exact, trivially comparable, JSON integer, `bigint` in PostgreSQL, and identical in all four variants. Weakness: the unit (exponent 2) is a convention, and a bare `long` can be passed in the wrong argument slot (primitive obsession, item 11). |
| B. `BigDecimal` in major units (`100.00`) | Yes | Exact with string construction and an explicit scale; comparisons need `compareTo`, JSON would carry a decimal that a client may parse as a double, and each variant would need its own rounding policy, which is exactly the kind of accidental difference the lab wants to avoid. |
| C. `double` | No | `0.1 + 0.2 != 0.3`; the audit equality would be an approximate comparison. Rejected outright. |
| D. `int` minor units | Yes | Enough for INR 21,474,836.47. The largest valid amount (100000000) fits, but a future sum of balances would not; saves nothing in a lab and invites a silent overflow later. |
| E. A `Money(long minor, String currency)` value object in the domain ring of each variant | Yes | The production shape once a second currency exists (it can refuse INR plus JPY and gives the unit a name). Would add one type to every record, port, DTO and test in four variants and would change the file counts the Compare tool reports, for no behaviour in a one-currency lab. Deferred. |
| F. Amount as a decimal string on the wire | Yes | Avoids number parsing differences, but `"10000"` versus `10000` becomes an ambiguity; the strict readers reject the string on purpose. |
| G. Currency carried in every request and stored per account | Yes | Honest for a real bank; needs `invalid_currency`, conversion and per-currency totals. Out of scope, and it would add a field to a contract whose shape is the shared proof. |

Selection criteria, in order: (1) exactness and an exact audit, (2) identical behaviour in four architectures, (3) a wire contract a client cannot misread, (4) loud failure instead of silent overflow, (5) least code, (6) a path to E.

## Decision

Option A.

- Database: `balance_minor bigint NOT NULL CHECK (balance_minor >= 0)`, `opening_minor bigint NOT NULL CHECK (opening_minor >= 0)`, `amount_minor bigint NOT NULL CHECK (amount_minor > 0)`, `balance_after_minor bigint NOT NULL CHECK (balance_after_minor >= 0)` in each variant's `db/schema.sql`. The database is the last guard against a negative balance in every variant.
- Java: `Account` is a record with `long balanceMinor` and `long openingMinor` in every variant (layered `model.Account`; clean `entity.Account`; hexagonal `domain.Account`; onion `core.model.Account`). Where the rule lives is the architectural difference, not the type:
  - layered: anemic `Account` record, the arithmetic is in `service.TransferService.transfer` (`source.balanceMinor() - amount`, `target.balanceMinor() + amount` after the funds check);
  - clean: `entity.Account.debit` and `credit` (credit uses `Math.addExact`) and `entity.TransferRules.checkAmount`, `plan` (pure functions in the entity ring), applied by `usecase.TransferMoneyInteractor`;
  - hexagonal: `domain.TransferPolicy.requireAmountInRange`, `requireFunds`, `debit` (`Math.subtractExact`) and `credit` (`Math.addExact`), called by `application.service.TransferMoneyService`;
  - onion: `core.service.TransferDomainService.validateRequest` and `plan` (`Math.addExact` on the credit) and `core.model.Account.withBalance`, orchestrated by `application.TransferApplicationService`.
- Range constants: `MIN_AMOUNT_MINOR = 1`, `MAX_AMOUNT_MINOR = 100_000_000` repeated in each variant's rule class (`TransferService`, `TransferRules`, `TransferPolicy`, `TransferDomainService`). The duplication is intended: four independent builds share no main code ([ADR-001](ADR-001-four-independent-builds-and-shared-contract-sources.md)).
- Wire: each variant's strict reader accepts the amount only when the JSON node is an integral number that fits a `long` (layered `StrictBodyReader` uses `isIntegralNumber()` and `canConvertToLong()`; clean `RequestBodies`, hexagonal `TransferRequestParser` and onion `BodyReader` do the same). A value that parses but is out of range (even `Long.MIN_VALUE`) is deliberately PASSED to the rule so that the answer is 422 `invalid_amount`, not 400; the plain tests `longBoundariesAreParsedSoTheRangeRuleCanAnswerInvalidAmount` (layered) and `longMinValueIsParsedSoThatTheDomainCanRejectItAsInvalidAmount` (hexagonal) pin that split.
- Currency: the constant `INR` appears as the `currency` field of the account objects; the transfer body has no currency field and the idempotency fingerprint is `from|to|amount` ([ADR-012](ADR-012-idempotency-fingerprint-and-replay.md)).

Worked examples (arithmetic from the formulas, not measured):

| Case | Request amount | Result |
|---|---|---|
| Standard transfer | 10000 | 201; `ACC-A` 100000 - 10000 = 90000, `ACC-B` 100000 + 10000 = 110000, total 200000 |
| Exactly the balance | 100000 | 201; `ACC-A` 0 (ledger `balanceAfterMinor` 0 is allowed), `ACC-B` 200000, total 200000; the next transfer of 1 from `ACC-A` answers 422 `insufficient_funds` |
| Top of the range, more than the balance | 100000000 | passes the range check, then 422 `insufficient_funds` |
| Just above the range | 100000001 | 422 `invalid_amount` (before account lookup, so an unknown account does not turn it into 404) |
| Zero or negative | 0, -5 | 422 `invalid_amount` |
| Not an integer | `100.5`, `1e4`, `"10000"`, `null`, `9223372036854775808` | 400 `invalid_request` |

## Rejected alternatives and reasons

- B: right for a price service that parses and displays decimals; the conversion to minor units belongs at that edge, not in a transfer core.
- C: never right for money.
- D: right only for a bounded domain with no sums; saves nothing here.
- E: the correct next step when a second currency arrives; rejected now because it adds a type to every ring of four variants and shifts the comparison counts.
- F: right for clients that cannot handle 64-bit integers; here the largest valid amount (10^8) is far below 2^53 (about 9 x 10^15), so even a JavaScript client reads it exactly.
- G: right for a real bank; out of scope.

## Consequences

### Positive

- The four variants cannot differ because of money: same type, same range, same parsing split, same database checks.
- Overflow is unreachable in the lab: the total is constant at 200000 and the largest valid amount is 10^8, while `bigint` holds about 9.2 x 10^18. Three variants still use `Math.addExact` on the credit (clean, hexagonal, onion) and hexagonal also `Math.subtractExact`; layered uses plain `+`, which the same bounds make safe.
- The audit equality is exact integer arithmetic, so `balanced` has no tolerance.

### Negative

- A bare `long` carries no unit and no currency (17 section 8 item 11): `transfer(from, to, 10000)` and `transfer(from, to, 100.00)` look alike to a reader, and nothing stops a caller from passing a major-unit value.
- The range constants exist four times (once per variant); a change needs four edits and a contract-suite change.
- The model is richer in clean, hexagonal and onion than in layered but is still thin: no value objects beyond what the rules need.
- One currency: a real transfer between currencies needs a quite different model.

## Risks and failure modes

- A new variant author uses `int` or `double` for convenience: `ContractSuite.amountBoundariesAreInclusive` and the audit would not necessarily catch a `double` at these small values, which is why the rule is stated here and the Compare tool and review must watch for it (not automated).
- Jackson 3 behaviour for numbers near the `long` limit (`canConvertToLong`) is UNVERIFIED (C-09, verify on the Mac): the plain reader tests pin the intended behaviour but were not run.
- `Account` records forbid a negative balance in clean (`anAccountCanNeverBeBuiltWithANegativeBalance`) and onion (`accountRefusesANegativeBalanceOrOpening`); layered and hexagonal rely on the funds rule and the database check. A bug in the funds rule would surface as a database error in those two (a 500 `transfer_failed` after rollback), not as a wrong balance.

## Operational burden

None at run time. Reading a ledger by hand needs the convention (divide by 100); the database holds only integers.

## Reversibility

MEDIUM. Introducing `Money(long minor, String currency)` touches every record, port and test in all four variants (the Compare counts change) but not the wire contract if the JSON stays an integer plus a constant currency.

## Evidence and verification

- Tests (declared, PREDICTED to pass, none run):
  - shared `ContractSuite`: `standardTransferCreatesWithExactBodyAndMovesMoney`, `amountOutsideOneToHundredMillionAnswers422InvalidAmount`, `amountBoundariesAreInclusive`, `wrongTypedValuesAnswer400InvalidRequest`, `transferOfExactlyTheBalanceSucceeds`, `insufficientFundsAnswers422AndLeavesEverythingUntouched`, `auditSummaryStaysBalancedAfterSeveralTransfers`, `twentyParallelOppositeTransfersKeepTheTotalAndBalance`;
  - layered: `TransferValidationPlainTest.amountBoundariesAreInclusive`, `amountOutsideTheRangeIsInvalid`, `theAmountIsJudgedBeforeTheSameAccountRule`; `StrictBodyReaderPlainTest.amountsThatAreNotIntegersFittingALongAreInvalid`; `JdbcAdapterTest.theTableRefusesANegativeBalance` (needs PostgreSQL);
  - clean: `TransferRulesPlainTest.amountBoundsAreInclusive`, `planConservesTheTotal`, `planAllowsExactlyTheBalanceAndRefusesOneMore`; `AccountPlainTest.debitOfExactlyTheBalanceIsAllowedAndOneMoreIsRefused`; `RequestBodiesPlainTest.amountMustBeAnIntegralNumberThatFitsALong`;
  - hexagonal: `TransferPolicyPlainTest.amountBoundsAreInclusive`, `transferOfExactlyTheBalanceIsAllowedOneMoreIsNot`; `TransferRequestParserPlainTest.amountsThatAreNotIntegersFittingALongAreRejected`; `JdbcAdapterTest.theDatabaseItselfRefusesANegativeBalance` (needs PostgreSQL);
  - onion: `TransferDomainServicePlainTest.amountBoundariesAreInclusive`, `amountOutsideTheRangeIsRejected`, `transferOfExactlyTheBalanceIsAllowed`, `oneUnitMoreThanTheBalanceIsRefused`; `WebJsonPlainTest.amountMustBeAnIntegralNumberThatFitsALong`.
- Scenarios: S06-01 (90000/110000 and total 200000 on all four), S06-04 (the invalid-request table answers the same status and code in all four), S06-07 (20 parallel transfers of 1000, final 100000 each).
- Checks: C-06 (the standard transfer gives 90000/110000 everywhere), C-09 (error-body parity, including the amount cases). Pending.

## Migration trigger

Reconsider if: a second currency or a fee appears (introduce `Money` in the innermost ring of each variant and a currency column); amounts above 10^8 are needed (raise the constant in four places and the contract); a client needs decimals (convert at the edge, keep `long` inside); a rounding rule appears (then every variant needs the same rule, and a shared contract test for it first).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-03 JDBC or JPA, D-04 protecting an invariant)
- [../01-REQUIREMENTS.md](../01-REQUIREMENTS.md), [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../10-TESTING.md](../10-TESTING.md)
- Source: [layered TransferService](../../variants/layered/src/main/java/com/senior/pocketbank/service/TransferService.java), [clean TransferRules](../../variants/clean/src/main/java/com/senior/pocketbank/entity/TransferRules.java), [hexagonal TransferPolicy](../../variants/hexagonal/src/main/java/com/senior/pocketbank/domain/TransferPolicy.java), [onion TransferDomainService](../../variants/onion/src/main/java/com/senior/pocketbank/core/service/TransferDomainService.java)
- Known limitations: [17 section 8 item 11](../17-VERIFICATION.md), [item 18](../17-VERIFICATION.md)
