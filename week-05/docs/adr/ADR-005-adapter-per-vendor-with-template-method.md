# ADR-005: One Adapter per vendor on a Template Method skeleton

## Status

- Decision status: ACCEPTED for Week 05.
- Evidence status: GENERATED / NOT EXECUTED. The adapter contract tests (14 inherited tests run once per adapter) and the vendor tests are PREDICTED to pass, not run. Limits: 17 section 8 items 2, 13 and 21 (OPEN).
- Date: 2026-12-08 (generation date).
- Related: [ADR-003](ADR-003-strategy-for-methods-routing-and-fees.md), [ADR-004](ADR-004-factory-and-registry-for-provider-creation.md), [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md), [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md), [ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md), [ADR-012](ADR-012-unknown-state-and-reconciliation.md), [ADR-013](ADR-013-failover-only-on-not-processed.md).

## Context

### Business context

Real payment vendors do not agree on anything: how an amount is named, how success is spelled, how a failure is signalled (a response code, a result object, a status string, an exception), whether a retry with the same reference is safe, and whether the answer comes now or later by callback. A gateway that lets those differences reach its core ends up with one `if` per vendor in every step. The shop needs the core to speak one language (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN) and each vendor's quirks to live in exactly one class.

### Functional requirements

- Four simulated vendors with deliberately incompatible APIs (all in process, all invented):

| Vendor (provider name) | Charge call and request | Answer vocabulary | Failure style | Idempotent by merchant reference |
|---|---|---|---|---|
| CardCo (`cardco`) | `CardCoClient.authorizeAndCapture(CardCoRequest(reference, amountMinor, currency, cardToken))` | `CardCoResponse(code, authId, reason)`: `00` approved, `51` declined, `14` invalid card, `25` unknown transaction, `91` issuer timeout | `CardCoUnavailableException` | yes |
| UpiNet (`upinet`) | `UpiNetGateway.collect(UpiCollectRequest(merchantRef, amountMinor, vpa))` | a `String`: `ACCEPTED` or `REJECTED` now; `status(ref)` says `PENDING`, `SUCCESS`, `FAILED`, `UNKNOWN_REF`; the confirmation arrives later through `WebhookEmitter` | `UpiNetUnreachableException` | yes |
| Walletly (`walletly`) | `WalletlyApi.debit(WalletDebit(merchantRef, amountMinor, walletId))` | `WalletDebitResult(ok, txnId, errorCode)`; `txnState(ref)` gives `STATE_DEBITED`, `STATE_REFUSED`, `STATE_NONE` | `WalletlyDownException` | NO: two calls charge twice |
| ZenPay (`zenpay`) | `ZenPayClient.pay(ZenPayOrder(orderNumber, amountInPaise, payerToken))` | `ZenPayResult(status, receiptId, reason)`: `PAID`, `REJECTED`, `REFUNDED`, `TIMEOUT`, `NOT_FOUND` | `ZenPayConnectionException` | yes |

- Every provider answers three questions in the gateway's vocabulary: charge, refund (idempotent by `refundRef`), status query from the vendor's own ledger.
- Failure translation must be identical for every adapter: a vendor "cannot connect" exception means nothing was processed (`NOT_PROCESSED provider_down`, safe to fail over); the same exception on a status query means the answer is not known (`UNKNOWN provider_down`); any other failure is ambiguous (`UNKNOWN provider_error`); a timeout is `UNKNOWN provider_timeout` (the guard, [ADR-006](ADR-006-decorators-for-timeout-and-metrics.md)).

### Non-functional requirements

- The vendor's own types never leave its adapter; the core and the tests of the core never import `provider.vendor` (enforced by `ArchitectureRulesTest`, [ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md)).
- No adapter may skip a step or invent its own failure mapping (Liskov: every adapter behaves the same way towards the core).
- Adding a vendor should mean writing only vendor-specific code.

### Constraints

- The vendors are in-process simulators (item 2): no network, no TLS, no vendor authentication, no socket-level timeouts; behaviours are keyed by fake instrument strings.
- No mocking library: contract tests run against the simulators.

## Options considered

| Option | Viable? | Selection criteria and assessment |
|---|---|---|
| A. An Adapter per vendor implementing `PaymentProvider`, sharing a `final`-method Template Method base `AbstractProviderAdapter<Q, R>` with vendor hooks (chosen) | Yes | The skeleton and the failure translation exist once; each adapter implements only translation hooks. Weaknesses: inheritance (a fragile-base-class risk), generics noise, and `UpiNetAdapter` uses `String` for its response type. |
| B. An Adapter per vendor with no shared base (each writes its own try/catch) | Yes | Plain and independent. The failure mapping would be copied four times and one copy would drift (the exact bug class this week studies). |
| C. Composition instead of inheritance: a generic `ConfiguredAdapter` built from a `VendorCall` lambda and a `Translator` object per vendor | Yes | Favour-composition purist answer; flexible. More objects to wire per vendor, and the skeleton is not enforced by `final` methods. |
| D. One generic adapter driven by mapping configuration (codes to outcomes) | Yes | Good for vendors that differ only in code tables. Fails for UpiNet (asynchronous, a callback), Walletly (exception-based timeout) and ZenPay (result objects) without code. |
| E. Vendors implement the gateway's port directly | No | A real vendor SDK cannot implement an interface it has never heard of. Only the simulators could, which would hide the lesson. |
| F. An anti-corruption service in front of each vendor (a separate process) | Yes | The production answer for isolating many vendors; a deployment and an operations topic, not a pattern demonstration. |

Selection criteria, in order: (1) one failure mapping for all vendors, (2) vendor types never reach the core, (3) vendor-specific code only in the adapter, (4) a new vendor is cheap, (5) simple enough to read.

## Decision

Option A.

- Port: `port.PaymentProvider extends ChargePort, RefundPort, StatusPort` plus `name()` and `capabilities()` ([ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md)). `ProviderResult` carries `outcome` (APPROVED, DECLINED, ACCEPTED_PENDING, NOT_PROCESSED, UNKNOWN), `vendorRef`, `code`, `message`; codes and texts live in `port.ProviderCodes` (one constant per code and per text).
- Skeleton: `provider.AbstractProviderAdapter<Q, R>` with `final` `name()`, `capabilities()`, `charge`, `refund`, `queryStatus`.
  - `charge`: `validate` (default: method not served gives `NOT_PROCESSED unsupported_method`) then `toVendorRequest`, `callVendor`, `translate`, `afterTranslate`; the whole vendor part is inside one `try`.
  - `refund` calls the hook `executeRefund`; `queryStatus` calls the hook `executeQuery`.
  - `failure(e, readOnly)`: `isConnectionFailure(e)` gives `NOT_PROCESSED provider_down` (charge, refund) or `UNKNOWN provider_down` (query); any other `RuntimeException` gives `UNKNOWN provider_error`. The direction is conservative: an unexpected failure is never reported as "nothing happened", so the core never fails over on it.
- Adapters: `CardCoAdapter` (`PercentFee(200)`, translates codes `00`, `91`, `14`, others declined with the vendor reason), `UpiNetAdapter` (`FlatFee(0)`, asynchronous: `ACCEPTED` becomes `ACCEPTED_PENDING`; status strings map to outcomes), `WalletlyAdapter` (`PercentFee(100)`, `ok` flag and error codes, `timeout` becomes UNKNOWN), `ZenPayAdapter` (`FlatFee(1000)`, status words). Each adapter declares its own `ProviderCapabilities(methods, asynchronous, fee)`.
- Walletly's missing idempotency is NOT hidden: `WalletlyAdapter` documents that it cannot deduplicate; the gateway's idempotency ([ADR-011](ADR-011-idempotency-key-and-order-level-duplicate-guard.md)) must guarantee one call per payment, and the contract test says so for that adapter.
- Liskov made executable: `ProviderContractTest` (abstract, 14 tests) runs through the real `Metered(TimeoutGuard(adapter))` chain built by `ProviderFactory`, once per adapter via `CardCoAdapterContractTest`, `UpiNetAdapterContractTest`, `WalletlyAdapterContractTest`, `ZenPayAdapterContractTest`. What legitimately differs is declared by the subclass (instruments, `asynchronous()`, `idempotentByMerchantRef()`, optional `timeout` and `late` keywords).

SOLID and GRASP mapping:

| Principle | Where |
|---|---|
| Liskov Substitution | `ProviderContractTest` and its four subclasses; every decorator and adapter is substitutable for `PaymentProvider` |
| Open/Closed | A fifth vendor is an adapter, a blueprint and a vendor simulator; nothing existing changes (`ExtensibilityTest`) |
| Interface Segregation | A caller that only charges can depend on `ChargePort`; the reconciler uses `StatusPort` semantics through `PaymentProvider` |
| Protected Variations (GRASP) | The vendor volatility is hidden behind `PaymentProvider`; the core sees five outcomes |
| Information Expert | An adapter alone knows its vendor's codes |
| Template Method | `AbstractProviderAdapter.charge`: fixed order, vendor hooks |

## Rejected alternatives and reasons

- B: the failure mapping is the most dangerous code in a gateway (a wrong `NOT_PROCESSED` allows a double charge, [ADR-013](ADR-013-failover-only-on-not-processed.md)); it must exist once.
- C: right when many vendors share a very regular shape or the team dislikes inheritance; here four adapters are few enough that the `final` skeleton is the stronger guard.
- D: right for vendors that differ only in tables; not for these four.
- E: impossible with real vendor SDKs.
- F: right in production with many vendors; out of scope for a single-process lab.

## Consequences

### Positive

- The core sees five outcomes and two kinds of failure; it contains no vendor name, code or exception ([ADR-010](ADR-010-dependency-inversion-ports-and-architecture-test.md)).
- One failure mapping, tested once per adapter: `aDownVendorIsNotProcessedBecauseNothingHappened`, `aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord`.
- Vendor quirks are visible and labelled: Walletly is not idempotent, UpiNet answers later, CardCo's `late` keyword records the charge before it answers.
- A new vendor costs one adapter (hooks only), one blueprint and, for the lab, one simulator.

### Negative

- Inheritance: a change to `AbstractProviderAdapter` affects all four adapters; the `final` methods protect the skeleton but not the hook contracts.
- Generics noise (`AbstractProviderAdapter<CardCoRequest, CardCoResponse>`); `UpiNetAdapter` instantiates `R` as `String`, so its translation is stringly typed by the vendor's own design.
- `UpiNetAdapterContractTest` skips 2 of the 14 inherited tests with `assumeTrue` (UPI has no `timeout` or `late` keyword), so `test.sh` is PREDICTED to report skipped=2, and the 14 contract tests run 4 times, so the 115 declared provider tests execute as 157 (item 21).
- The Adapter pattern shows its limit with real vendors: richer fields (3-D Secure, fees, settlement ids) have no place in `ProviderResult`; they would require widening the port (item 5).
- The simulators encode the vendors' behaviour by fake instrument keywords, not a real protocol (item 2): the translation code is proven only against our own invention.

## Risks and failure modes

- A new adapter that returns `NOT_PROCESSED` when the vendor might have processed the call opens a double-charge path: the contract test `aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded` and `theLateKeywordIsUnknownButTheVendorHoldsTheCharge` exist to catch it, but only for keywords the simulators know.
- A hook that throws an `Error` (not a `RuntimeException`) escapes the skeleton; the guard rethrows it ([ADR-006](ADR-006-decorators-for-timeout-and-metrics.md)).
- A vendor that deduplicates by a different key than `merchantRef` (the payment id) would defeat the reconciliation assumption that `queryStatus(paymentId)` finds the charge ([ADR-012](ADR-012-unknown-state-and-reconciliation.md)).
- Teaching density (item 13): a real small gateway would probably not need both an Adapter and a Template Method.

## Operational burden

None at run time. Per vendor: keep the translation table next to the adapter and the contract subclass up to date. `GET /lab/vendors` and `POST /lab/vendors/{name}/mode?mode=DOWN` drive the simulators in lab mode.

## Reversibility

MEDIUM-HIGH. The port is the stable seam; replacing the Template Method with composition (option C) is local to `provider`, and the contract test keeps its meaning.

## Evidence and verification

- Tests (PREDICTED to pass, not run; counts are declared `@Test` methods): `ProviderContractTest` (14 inherited tests: `capabilitiesDescribeTheProvider`, `anApprovedChargeIsApprovedOrAcceptedAndEndsApproved`, `aDeclinedChargeEndsDeclinedAndMovesNoMoney`, `aDownVendorIsNotProcessedBecauseNothingHappened`, `aDownVendorCannotAnswerAStatusQueryAndThatIsUnknownNotNoRecord`, `aVendorSlowerThanTheGuardIsUnknownWithinTheBoundAndNothingIsRecorded`, `theTimeoutKeywordIsUnknownAndRecordsNothing`, `theLateKeywordIsUnknownButTheVendorHoldsTheCharge`, `aStatusQueryAnswersFromTheVendorLedger`, `aChargedReferenceCanBeRefunded`, `aRefundIsIdempotentByRefundRef`, `aRefundOfAnUnknownReferenceIsDeclinedUnknownCharge`, `theSameMerchantReferenceChargedTwiceFollowsTheVendorsIdempotency`, `aPaymentMethodTheAdapterDoesNotServeIsNotProcessed`), plus the adapter-specific tests `CardCoAdapterContractTest.theDeclineCodeIsTheVendorsReasonAndTheFeeIsTwoPercent`, `UpiNetAdapterContractTest` (`theConfirmationIsDeliveredToTheEmitterAfterTheChargeWasAccepted`, `aLostCallbackLeavesTheChargePendingButTheVendorLedgerHasTheMoney`), `WalletlyAdapterContractTest.theDeclineCodeIsInsufficientBalanceAndTheFeeIsOnePercent`, `ZenPayAdapterContractTest.theFeeIsAFlatThousandMinorUnitsWhateverTheAmount`; the vendor simulator tests `CardCoClientTest`, `UpiNetGatewayTest`, `WalletlyApiTest`, `ZenPayClientTest`, `VendorSimulatorsTest` (36 vendor tests in total); `ProviderResultTest`, `ProviderChargeTest`; `ArchitectureRulesTest` (`coreDoesNotKnowVendorsLegacyTheWebLayerConfigurationOrTheLab`).
- Scenarios: S05-01 (a new provider is one blueprint plus one adapter), S05-04 (vendor DOWN is `NOT_PROCESSED provider_down` and may fail over; `tok_card_late_001` is UNKNOWN and never fails over), S05-05 (the vendor holds the charge although the gateway timed out), S05-06 (`changecost`).
- Checks pending: C-05 (`Future.cancel(true)` interrupts the vendor's sleep), C-06 (the UpiNet scheduler thread orders confirmations and stops at shutdown), C-13 (timing tolerances) in [17-VERIFICATION](../17-VERIFICATION.md) section 4. Guard timeouts in provider tests are 600 to 1000 ms (a review fix); all timing is UNVERIFIED on the Mac.

## Migration trigger

Reconsider if: a real vendor SDK is integrated (keep the adapter, add contract tests against the vendor's sandbox, put the SDK dependency in an adapter module); a vendor needs fields the port does not carry (widen `ProviderResult` or `ProviderCharge` deliberately and update every adapter); vendors multiply (option D for table-only vendors, option C if inheritance hurts); a second team owns adapters (publish the contract test as a library).

## Links

- [../../../00-foundation/ARCHITECTURE_CATALOG.md](../../../00-foundation/ARCHITECTURE_CATALOG.md) (design patterns and principles), [../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md](../../../00-foundation/TECHNOLOGY_DECISION_MATRIX.md) (D-18 resilience controls)
- [../03-ARCHITECTURE.md](../03-ARCHITECTURE.md), [../04-CONCEPTS.md](../04-CONCEPTS.md), [../06-CODE-WALKTHROUGH.md](../06-CODE-WALKTHROUGH.md), [../09-SCENARIOS.md](../09-SCENARIOS.md), [../10-TESTING.md](../10-TESTING.md), [../20-INCIDENTS-AND-RCA.md](../20-INCIDENTS-AND-RCA.md)
- Known limitations: [17 section 8 item 2](../17-VERIFICATION.md), [item 5](../17-VERIFICATION.md), [item 13](../17-VERIFICATION.md), [item 21](../17-VERIFICATION.md)
